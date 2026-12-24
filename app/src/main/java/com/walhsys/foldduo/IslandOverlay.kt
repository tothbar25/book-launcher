package com.walhsys.foldduo

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * v12 optional Live Capsule overlay over other apps (default OFF).
 * v26 (Barney): the overlay capsule is now THE SAME COMPONENT as
 * the launcher capsule — this service hosts the identical
 * SideIsland composable in a ComposeView overlay window, instead
 * of the old hand-rolled View clone that drifted from it (its tap
 * worked while the launcher's didn't, precisely because they were
 * two implementations). Same look, same animated
 * extend/minimise transformation, same vertical indicator dots,
 * same tap/swipe/long-press behaviour, same open path.
 *
 * Window is wrap-content, NOT_TOUCH_MODAL: touches outside the
 * capsule pass through to the app underneath. While Boo(k) itself
 * is foreground the overlay hides and the in-launcher capsule
 * takes over, so there are never two capsules.
 *
 * v38 (Barney): when the pop-up window ends over another app the
 * capsule does NOT disappear — it slides/squashes into a thin
 * pancake on the screen edge (like the v37 clipping mistake in
 * his screenshot, only thinner and deliberate). Tapping the
 * pancake springs it back out; returning to Boo(k) brings the
 * in-launcher capsule out with the same edge animation.
 */
/** v140 (Barney video over Amazon: capsule morph
 *  abrupt/jumpy): the overlay WINDOW must hold its
 *  larger geometry until the morph finishes.
 *  onExpandedChange already delayed its shrink
 *  340ms, but refresh()/setPhase() re-synced size
 *  and Y from the flipped state immediately, so
 *  the window shrank and jumped to the anchor Y
 *  on frame one, crushing the morph the v128
 *  container hold was protecting. Same for
 *  minimised -> pancake (window 36dp instantly).
 *  Hold = morph + a frame or two; growth
 *  (pancake -> minimised, minimised -> expanded)
 *  stays immediate so nothing clips. Pure. */
const val CAPSULE_WINDOW_HOLD_MS = 340L
fun capsuleWindowHoldActive(nowMs: Long,
                            holdUntilMs: Long): Boolean =
    nowMs < holdUntilMs
/** v141 (Barney video 22 Dec: minimised->pancake
 *  compresses into a tiny grey blob, then vanishes
 *  — no visible handle remains): v140's squared
 *  alphas dipped total visibility below the
 *  settled handle. Outgoing alpha 1-p^2 with
 *  scaleX to 0.28 left a small translucent blob;
 *  incoming p^2 times the settled 0.30 fill was
 *  0.075 at mid-morph and only reached the faint
 *  settled sliver at p=1, so the eye lost the
 *  handle entirely. Curves now overlap with no
 *  dip: the handle reaches full settled strength
 *  by p=0.55, the capsule stays opaque until
 *  p=0.45 and is gone by p=0.9, and the squash
 *  stops at half width (never a blob). Combined
 *  visibility never falls below the settled
 *  handle at any progress, either direction.
 *  Settled handle geometry/alpha unchanged
 *  (8x40dp, taskbar-trigger alphas). Pure. */
fun capsulePancakeOutAlpha(p: Float): Float =
    ((0.9f - p.coerceIn(0f, 1f)) / 0.45f)
        .coerceIn(0f, 1f)
fun capsulePancakeInAlpha(p: Float): Float =
    (p.coerceIn(0f, 1f) / 0.55f).coerceIn(0f, 1f)
/** v141: capsule squash during pancake morph,
 *  edge-anchored, half width at most. Pure. */
fun capsulePancakeScaleX(p: Float): Float =
    1f - 0.5f * p.coerceIn(0f, 1f)
/** v141: sliver centre sits on the minimised
 *  bubble centre (container top + 22dp) in every
 *  state and surface. EdgePancake centres the
 *  40dp sliver in its 72dp strip (centre +36);
 *  this constant translation puts the centre at
 *  +22, so the morph never drifts vertically and
 *  home/overlay rest at the identical pixels
 *  (see capsuleWindowTargetTopPx). Pure. */
const val PANCAKE_CENTRE_OFFSET_DP = -14f

/** v142 CLEAN REWORK (Barney 22 Dec: the same
 *  capsule retract animation bugs are still there
 *  ONLY in the overlay over other apps, home is
 *  okay — second failure, so the shared-morph
 *  patching stops and the overlay window gets one
 *  clean driver). Root cause, overlay vs home:
 *  home is one persistent composition in a fixed
 *  edge-to-edge root with constant top padding;
 *  nothing resizes or moves under the morph. The
 *  overlay had THREE window-geometry drivers
 *  racing: (1) SideIsland's onExpandedChange
 *  handler.post full-screen resize /
 *  postDelayed(340) shrink — which also fired on
 *  first composition and on every fresh window
 *  (raiseAboveTaskbar), scheduling shrinks nobody
 *  asked for; (2) setPhase() re-syncing
 *  size/Y/flags on every refresh, its hold armed
 *  only if it happened to observe expanded before
 *  the flip (lastExpandedForHold could be stale
 *  when mode flipped and refresh first saw
 *  minimised); (3) refresh() re-anchoring Y/gravity
 *  before setPhase, plus calibration retries
 *  updateViewLayout-ing Y every 40ms — including
 *  mid-morph. On top of that, expanded carried
 *  the anchor as internal padding at Y=0 while
 *  minimised/pancake carried it as window Y with
 *  no padding, so every shrink/grow needed a
 *  Compose padding flip and a WindowManager
 *  resize to land in the same frame; they cannot,
 *  and the losing frame jumped by the anchor or
 *  clipped inside the mini window. The overlay
 *  also lacked home's widthIn(max=expanded
 *  container) cap on SideIsland.
 *
 *  The rework, mirroring home as far as the
 *  platform allows:
 *  - ONE driver: CapsuleWindowGeometry below,
 *    stepped only from setPhase(). onExpandedChange
 *    no longer touches the window; refresh() no
 *    longer re-anchors; calibration runs only when
 *    settled, never mid-morph.
 *  - Window top is always the physical top and
 *    the anchor is constant internal padding
 *    (capsuleWindowTargetTopPx), so window
 *    shrink/grow at morph end cannot move the
 *    top/edge-anchored content.
 *  - Growth is immediate; every shrink
 *    (expanded->mini, mini->pancake,
 *    expanded->pancake, auto/tap-outside/swipe,
 *    interrupt/reverse to a smaller visual) holds
 *    the larger geometry until morph end, then
 *    one shrink. Detection is from the driver's
 *    own previous visual state, updated on every
 *    step, so no ordering of mode flip vs refresh
 *    can miss arming the hold.
 *  - A fresh window (service start,
 *    raiseAboveTaskbar) is built at the current
 *    applied geometry with composition initial
 *    state = current visual state; raising is
 *    deferred until any morph settles, so a fresh
 *    composition never snaps a morph to its end.
 *  Pure state machine, unit-tested. */
enum class CapsuleWindowKind(val rank: Int) {
    Hidden(0), Pancake(1), Mini(2), Expanded(3)
}

fun capsuleWindowKind(phase: Int,
                      expanded: Boolean): CapsuleWindowKind =
    when {
        phase == 0 -> CapsuleWindowKind.Hidden
        phase == 2 -> CapsuleWindowKind.Pancake
        expanded -> CapsuleWindowKind.Expanded
        else -> CapsuleWindowKind.Mini
    }

data class CapsuleWindowGeometry(
    val applied: CapsuleWindowKind,
    val visual: CapsuleWindowKind,
    val holdUntilMs: Long = 0L) {
    val settled: Boolean get() = applied == visual
    fun holdActive(nowMs: Long): Boolean =
        !settled && nowMs < holdUntilMs
}

/** Fresh window/service: applied = visual, no
 *  hold — frame one is already correct. */
fun capsuleWindowGeometryInitial(
        visual: CapsuleWindowKind): CapsuleWindowGeometry =
    CapsuleWindowGeometry(visual, visual, 0L)

/** One driver step. [visual] is what the capsule
 *  is morphing to now; the returned applied kind
 *  is the window geometry to have on screen. */
fun capsuleWindowGeometryStep(
        state: CapsuleWindowGeometry,
        visual: CapsuleWindowKind,
        nowMs: Long,
        holdMs: Long = CAPSULE_WINDOW_HOLD_MS,
        // v144: the single progress reported it
        // completed — shrink in that same beat,
        // exactly once, instead of a second settle
        // step on a timer.
        morphSettled: Boolean = false):
        CapsuleWindowGeometry {
    // Hidden: nothing visible to morph (last event
    // gone / launcher foreground) — shrink at once
    // so no invisible window eats touches, and
    // never hold a full-screen window for it.
    if (visual == CapsuleWindowKind.Hidden)
        return CapsuleWindowGeometry(
            CapsuleWindowKind.Hidden, visual, 0L)
    // Growth / interrupt-reverse back to (or past)
    // the held geometry: immediate, hold cancelled.
    if (visual.rank >= state.applied.rank)
        return CapsuleWindowGeometry(visual, visual, 0L)
    // Shrink: hold the larger applied geometry
    // until morph end. A further visual change
    // while held (expanded->mini->pancake,
    // expanded->pancake->summon-mini) restarts the
    // hold from that change, so the shrink never
    // lands mid-morph on any path.
    if (morphSettled)
        return CapsuleWindowGeometry(visual, visual, 0L)
    val holdUntil = when {
        visual != state.visual -> nowMs + holdMs
        nowMs < state.holdUntilMs -> state.holdUntilMs
        else -> 0L }
    return if (nowMs < holdUntil)
        CapsuleWindowGeometry(state.applied, visual,
            holdUntil)
    else CapsuleWindowGeometry(visual, visual, 0L)
}

/** Calibration may measure/move the window only
 *  when the morph has fully settled — never
 *  mid-morph (the v112-v141 40ms retries could
 *  updateViewLayout Y during the morph). Pure. */
fun capsuleCalibrationAllowed(
        state: CapsuleWindowGeometry,
        nowMs: Long): Boolean =
    state.settled && nowMs >= state.holdUntilMs

/** v145: the home squash is about to start (it
 *  sequenced after the inner morph) — re-arm the
 *  window hold from the REAL squash start so the
 *  one shrink can never land mid-squash, however
 *  long the morph before it ran. Settled geometry
 *  is untouched. Pure. */
fun capsuleWindowGeometryRearmHold(
        state: CapsuleWindowGeometry,
        nowMs: Long,
        holdMs: Long = 400L): CapsuleWindowGeometry =
    if (state.settled) state
    else state.copy(holdUntilMs =
        maxOf(state.holdUntilMs, nowMs + holdMs))

/** v147 (Barney: animations not fixed, exactly
 *  as v146 — repeated failure, so geometry is
 *  proved, not tweaked). Frame-by-frame audit,
 *  home vs overlay:
 *  - Home: ONE persistent root Box, full width,
 *    contentAlignment TopEnd/TopStart. The
 *    transition container (380dp expanded,
 *    miniWidth minimised, 36dp pancake) is
 *    anchored to that root's edge, so the
 *    container's dock-side edge coordinate is
 *    the root edge in EVERY state and at every
 *    morph/squash progress. Nothing resizes
 *    under the animation.
 *  - Overlay (v146): the same stack, but hosted
 *    in a window whose WIDTH changes per state
 *    (full display expanded, miniWidth
 *    minimised, 36dp pancake) placed with
 *    gravity TOP|RIGHT, x=0. The content's
 *    right edge was therefore whatever the
 *    system computed for a right-gravity window
 *    of that width — and that placement is
 *    width-dependent on Samsung (full-width
 *    window flush to the physical edge, small
 *    window inset by the cutout/gesture safe
 *    area; Barney's frames: pill flush at morph
 *    landing, inset after the settled shrink,
 *    sliver shifting again after the pancake
 *    shrink). That is the left-to-right flight
 *    and the one bounce: not the morph, the
 *    window's right edge moving when its width
 *    changed. Settled calibration could also
 *    move Y after a morph, and blur-behind
 *    switched on only for the small window —
 *    two more post-settle visual steps home
 *    never has.
 *  Fix: the window is placed by explicit
 *  TOP|LEFT + x, never gravity RIGHT. x is
 *  chosen so the window's dock-side edge is
 *  the SAME display coordinate at every width
 *  (0 left dock, displayWidth right dock),
 *  during the morph/squash (window fixed:
 *  full display expanded, mini width squash)
 *  and after the one settled shrink, which
 *  removes only invisible area on the inward
 *  side. No calibration move, no blur step.
 *  Pure, unit-tested both dock sides. */
fun capsuleOverlayWindowXPx(displayWidthPx: Int,
                            windowWidthPx: Int,
                            islandLeft: Boolean): Int =
    if (islandLeft) 0
    else (displayWidthPx - windowWidthPx)
        .coerceAtLeast(0)

/** Dock-side edge coordinate of the overlay
 *  window: invariant across expanded /
 *  minimised / pancake widths and every
 *  intermediate morph width. Pure. */
fun capsuleOverlayAnchorEdgePx(displayWidthPx: Int,
                               windowWidthPx: Int,
                               islandLeft: Boolean): Int {
    val x = capsuleOverlayWindowXPx(
        displayWidthPx, windowWidthPx, islandLeft)
    return if (islandLeft) x else x + windowWidthPx
}

/** v149 (Barney video + verdict: no pancake
 *  over Amazon; a notification capsule appears
 *  mid-screen cut in half). Root cause: the
 *  capsule window was sized/placed from
 *  maximumWindowMetrics — the LARGEST display/
 *  orientation the device has (inner screen
 *  while on cover, landscape while a slab is
 *  portrait), not the display in use. With
 *  v147 explicit TOP|LEFT x = maxWidth -
 *  windowWidth, the mini/pancake window landed
 *  entirely off the cover screen (invisible
 *  pancake), and the expanded window was
 *  inner-width with the v148 root offset
 *  shifting the cover-width root right, so the
 *  card sat mid-screen cut in half. Fix: ONE
 *  source — currentWindowMetrics bounds of the
 *  display in use — for expanded size, window
 *  x, surface dp and root offset alike.
 *  Maximum bounds are never used for the
 *  capsule. Pure. */
fun capsuleDisplaySizePx(currentWidthPx: Int,
                         currentHeightPx: Int,
                         fallbackWidthPx: Int,
                         fallbackHeightPx: Int):
        Pair<Int, Int> =
    if (currentWidthPx > 0 && currentHeightPx > 0)
        currentWidthPx to currentHeightPx
    else fallbackWidthPx.coerceAtLeast(1) to
        fallbackHeightPx.coerceAtLeast(1)

/** Root offset inside the window, px: window
 *  x + this + display width = display width
 *  (right dock), so the carbon-copy root's
 *  dock edge is the physical edge at every
 *  window width. Pure. Superseded in
 *  production by v150 gravity anchoring below;
 *  kept for the v147/v149 geometry tests. */
fun capsuleOverlayRootOffsetXPx(displayWidthPx: Int,
                                windowWidthPx: Int,
                                islandLeft: Boolean): Int =
    if (islandLeft) 0
    else windowWidthPx - displayWidthPx

/** v150 (Barney video 23 Dec 12:27: home
 *  capsule correct top-right; over Amazon only
 *  the mid-edge taskbar sliver, NO pancake at
 *  the top — "You still did not fix the bug.
 *  Again"). v149's currentWindowMetrics fix
 *  did not land on device: a service-context
 *  WindowManager's metrics are not the display
 *  in use on this foldable (they still describe
 *  the larger inner surface while on cover),
 *  so explicit TOP|LEFT x = metricsWidth -
 *  windowWidth again placed mini/pancake
 *  beyond the cover edge. Every placement that
 *  computes x from a display-width reading is
 *  one wrong reading away from invisible.
 *  Clean rework, no display-width maths at
 *  all: the window is gravity-anchored to the
 *  dock edge (TOP|RIGHT or TOP|LEFT, x=0) —
 *  the exact placement the taskbar trigger
 *  uses, visibly on the edge in Barney's own
 *  video — so the SYSTEM puts the window's
 *  dock edge on the physical edge of whatever
 *  display is in use, at every window width.
 *  The shared CapsuleRoot then simply fills
 *  the window (no requiredWidth, no
 *  compensating offset): its content is
 *  edge-anchored TopEnd/TopStart exactly like
 *  home, so container/card/pill/sliver sit at
 *  the same inset from the physical edge in
 *  every state, and the one settled shrink
 *  removes only inward invisible area without
 *  moving the edge — no flight, no bounce, no
 *  resize/offset race. An expanded window
 *  sized from stale larger metrics is now
 *  harmless: gravity keeps its dock edge
 *  flush and the excess hangs off the inward
 *  side, catcher included. Pure. */
fun capsuleOverlayGravity(islandLeft: Boolean): Int =
    Gravity.TOP or
        if (islandLeft) Gravity.LEFT else Gravity.RIGHT

/** Dock-side edge coordinate under v150 gravity
 *  anchoring: the physical display edge for
 *  EVERY window width (36dp pancake, mini rail,
 *  intent pill, expanded container, stale
 *  inner-width expanded) — window width is not
 *  even an input. Pure. */
fun capsuleOverlayDockEdgePx(displayWidthPx: Int,
                             islandLeft: Boolean): Int =
    if (islandLeft) 0 else displayWidthPx

/** v151 (Barney 23 Dec 13:02: "now you managed
 *  to put back the exact same animation glitch
 *  as it was before"). v150 gravity anchoring
 *  made the pancake visible again (proven), but
 *  the window WIDTH still changed per state
 *  (full expanded, mini rail, 36dp pancake),
 *  and Samsung's gravity placement insets a
 *  small window from the edge differently from
 *  a full-width one — so the settled shrink
 *  moved the edge again: flight + bounce, the
 *  v146 glitch verbatim. Home never has this
 *  because its root NEVER resizes. Combine the
 *  two proven parts and nothing else:
 *  (1) v150 gravity TOP|dockside, x=0 — the
 *      system anchors the window's dock edge
 *      to the physical edge, no display-width
 *      maths (v147/v149 off-screen failures);
 *  (2) window size FIXED at the expanded
 *      (full-display) geometry in EVERY state —
 *      expanded, minimised, pancake, hidden —
 *      so gravity placement is computed once
 *      for one size and the edge inset cannot
 *      move when state changes. The shared
 *      CapsuleRoot fills it exactly like the
 *      home root fills the activity. The size
 *      is latched: a metrics reading that flips
 *      between surfaces without a configuration
 *      change can never resize the window; only
 *      a real fold/rotate (onConfigurationChanged)
 *      re-latches, while the composition itself
 *      already re-anchors for the new surface.
 *  Touch: a fixed full-display window must not
 *  eat taps outside the capsule. No public
 *  touchable-region API exists (LayoutParams /
 *  InsetsController expose none), so the
 *  hidden internal-insets listener
 *  (OnComputeInternalInsetsListener +
 *  TOUCHABLE_INSETS_REGION, the mechanism
 *  PiP/bubbles use) is installed reflectively
 *  and verified by its first callback; if it
 *  is unavailable the service falls back to
 *  the v152 constant-width strip window
 *  rather than eat taps or crash.
 *  The region is exactly the capsule area per
 *  state (full only while expanded, where the
 *  tap-outside catcher needs it — same as the
 *  old expanded window; pill rect minimised;
 *  36dp strip pancaked; empty hidden), so
 *  every other tap passes to the app
 *  underneath. No FLAG_NOT_TOUCHABLE toggling
 *  (pill taps keep working), no resize on
 *  settle — the Motion Engine machine still
 *  owns state/dwell, its applied geometry no
 *  longer moves any window. Pure. */
fun capsuleFixedWindowSizePx(currentWidthPx: Int,
                             currentHeightPx: Int,
                             latchedWidthPx: Int,
                             latchedHeightPx: Int,
                             surfaceChanged: Boolean):
        Pair<Int, Int> =
    if (!surfaceChanged && latchedWidthPx > 0 &&
            latchedHeightPx > 0)
        latchedWidthPx to latchedHeightPx
    else fullDisplayWindowSizePx(
        currentWidthPx, currentHeightPx)

/** v151: touchable region of the fixed
 *  full-display capsule window, dp, window-
 *  local. Anchored to the dock edge, so under
 *  gravity placement it sits on the physical
 *  edge even if the latched window is wider
 *  than the display in use (stale inner size
 *  on cover: excess hangs off the inward
 *  side, region stays on the pill). Expanded
 *  is the whole window (tap-outside catcher,
 *  as before); hidden is empty. Undo pill
 *  widens/heightens the minimised/pancake
 *  rect from the same edge/anchor. Pure. */
fun capsuleTouchableRectDp(phase: Int,
                           expanded: Boolean,
                           islandLeft: Boolean,
                           windowWidthDp: Float,
                           windowHeightDp: Float,
                           anchorTopDp: Float,
                           miniWidthDp: Float,
                           undoWidthDp: Float = 0f,
                           undoHeightDp: Float = 0f,
                           expandedWidthDp: Float =
                               CAPSULE_EXPANDED_CONTAINER_WIDTH_DP,
                           expandedHeightDp: Float = 0f):
        ExclusionRectDp {
    if (phase == 0 || windowWidthDp <= 0f ||
            windowHeightDp <= 0f)
        return ExclusionRectDp(0f, 0f, 0f, 0f)
    if (phase == 1 && expanded) {
        // v156 (HQ video: overlay hogged the Muse
        // app): expanded region is the visible card
        // column only, never the whole window.
        // v157: bounded to the card's real geometry
        // too — width from capsuleExpandedGeometry
        // for this surface (narrow cover screens get
        // a narrower card, not the 359dp container),
        // height anchor + expanded max height, not
        // the full display height. Taps below/beside
        // the card reach the app underneath AND
        // retract via FLAG_WATCH_OUTSIDE_TOUCH /
        // ACTION_OUTSIDE (v153).
        val w = expandedWidthDp
            .coerceIn(0f, windowWidthDp)
        val top = anchorTopDp.coerceIn(0f,
            windowHeightDp)
        val bottom = if (expandedHeightDp > 0f)
            (top + expandedHeightDp)
                .coerceIn(top, windowHeightDp)
        else windowHeightDp
        return if (islandLeft)
            ExclusionRectDp(0f, top, w, bottom)
        else ExclusionRectDp(windowWidthDp - w,
            top, windowWidthDp, bottom)
    }
    val baseW = if (phase == 2) 36f else miniWidthDp
    val baseH = if (phase == 2) 72f else 60f
    val w = maxOf(baseW, undoWidthDp)
        .coerceIn(0f, windowWidthDp)
    val top = anchorTopDp.coerceIn(0f,
        windowHeightDp)
    val bottom = (anchorTopDp +
        maxOf(baseH, undoHeightDp))
        .coerceIn(top, windowHeightDp)
    return if (islandLeft)
        ExclusionRectDp(0f, top, w, bottom)
    else ExclusionRectDp(windowWidthDp - w,
        top, windowWidthDp, bottom)
}

/** v152: pick the touchable-region field from
 *  (name, typeName) candidates. Android 17
 *  renamed/removed the public `touchableRegion`
 *  field v151 read by exact name — the proxy
 *  threw NoSuchFieldException uncaught and
 *  crashed the launcher. Discovery order:
 *  exact known names, then a Region-typed
 *  field whose name mentions "region", then
 *  the sole Region-typed field. Ambiguous or
 *  absent returns null (caller falls back,
 *  never crashes). Pure. */
fun capsuleRegionFieldName(
        fields: List<Pair<String, String>>):
        String? {
    val regionTyped = fields.filter {
        it.second == "android.graphics.Region" }
    for (known in listOf("touchableRegion",
            "mTouchableRegion"))
        regionTyped.firstOrNull { it.first == known }
            ?.let { return it.first }
    regionTyped.firstOrNull {
        it.first.contains("region",
            ignoreCase = true) }
        ?.let { return it.first }
    return regionTyped.singleOrNull()?.first
}

/** v152 fallback window size (dp) when the
 *  touchable region is genuinely unavailable:
 *  WIDTH IS CONSTANT in every state (the
 *  expanded container width, widened only by
 *  a deterministic Undo width), so the
 *  gravity edge inset can never move and the
 *  v150 flight/bounce cannot return. Only
 *  height varies: full expanded, capsule
 *  strip minimised/pancaked, 1dp hidden
 *  (also FLAG_NOT_TOUCHABLE). Taps outside
 *  the strip pass to the app underneath.
 *  Pure. */
fun capsuleFallbackWindowDimsDp(
        kind: CapsuleWindowKind,
        anchorTopDp: Float,
        undoWidthDp: Float,
        undoHeightDp: Float,
        surfaceWidthDp: Float,
        surfaceHeightDp: Float):
        Pair<Float, Float> {
    val width = maxOf(
        CAPSULE_EXPANDED_CONTAINER_WIDTH_DP,
        undoWidthDp)
        .coerceAtMost(maxOf(surfaceWidthDp, 1f))
    val height = when (kind) {
        CapsuleWindowKind.Hidden -> 1f
        CapsuleWindowKind.Pancake -> anchorTopDp +
            maxOf(72f, undoHeightDp)
        // Same strip height as pancake: mini <->
        // pancake never resizes at all, and the
        // squash sliver is never clipped.
        CapsuleWindowKind.Mini -> anchorTopDp +
            maxOf(72f, undoHeightDp)
        CapsuleWindowKind.Expanded ->
            surfaceHeightDp
    }.coerceIn(1f, maxOf(surfaceHeightDp, 1f))
    return width to height
}

/** v153 (Barney 23 Dec 14:50: overlay capsule
 *  extended -> minimal does not retract when
 *  clicked outside). Two holes, both in touch
 *  delivery, neither in the catcher itself
 *  (the shared CapsuleRoot catcher + tapOutside
 *  guard are the home-proven code):
 *  (1) Region mode: setPhase forced the
 *      internal-insets recompute with
 *      updateViewLayout(IDENTICAL params).
 *      Identical params are a no-op for the
 *      window manager / ViewRootImpl, so the
 *      insets dispatch that expands the
 *      touchable region to the full window
 *      may never run — the region stays
 *      pill-sized while expanded and outside
 *      taps pass to the app, never reaching
 *      the catcher. Fix: window alpha encodes
 *      expanded (0.999 vs 1.0, imperceptible,
 *      geometry untouched), so every
 *      expand/minimise flip is a REAL params
 *      change that forces the insets dispatch
 *      with the new region rect.
 *  (2) Fallback strip mode (region genuinely
 *      unavailable): the constant-width column
 *      cannot see taps outside itself at all.
 *      Fix: FLAG_WATCH_OUTSIDE_TOUCH (public
 *      API) — taps outside the column deliver
 *      ACTION_OUTSIDE to the root view, which
 *      retracts through the same guarded
 *      tapOutsideExpanded() (reply typing
 *      exempt). Inside the column the catcher
 *      already covers the full height. No
 *      resize either way, so no flight.
 *  Pure. */
fun capsuleWindowAlpha(expanded: Boolean): Float =
    if (expanded) 0.999f else 1f

/** v153: an ACTION_OUTSIDE retracts only a
 *  full-phase expanded capsule, never while
 *  reply-typing (keyboard taps outside the
 *  window bounds must not minimise mid-reply).
 *  Pure. */
fun capsuleOutsideTouchRetracts(phase: Int,
                                expanded: Boolean,
                                replyEditing: Boolean):
        Boolean =
    phase == 1 &&
        capsuleTapOutsideMinimises(expanded,
            replyEditing)

class IslandOverlayService : Service(), LifecycleOwner,
    ViewModelStoreOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    private lateinit var wm: WindowManager
    private var root: ComposeView? = null
    // v147 M3: wakeups only (dwell ask, refresh
    // post). No timer owns a transition — the
    // CapsuleMotionMachine below decides every
    // state/dwell/shrink; stale epochs no-op.
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main)
    private var dwellWakeup: Job? = null
    private var dwellWakeupToken = -1L
    // Compose-observed phase: 0 hidden, 1 full capsule,
    // 2 edge pancake (see overlayCapsulePhase).
    private var overlayPhase by mutableStateOf(0)
    private var wasLauncherForeground = false
    // v43: while the pancake AnimatedContent is the one
    // animation, SideIsland's appearing scale/fade is
    // suppressed (it replayed on top = animation 2x).
    private var suppressAppear by mutableStateOf(false)
    // v147 M3: THE one driver. State, epoch,
    // dwell and applied window geometry live in
    // the machine; setPhase() only feeds it the
    // derived visual state and applies what it
    // decides. Home capsule untouched (reference).
    private val machine = CapsuleMotionMachine()
    private var pendingRaise = false
    // v145: inner morph running edge tracking —
    // falling edge reports Morph settle to the
    // machine, which alone may shrink the window.
    private var morphWasRunning = false
    // v150: no applied-kind compose state — the
    // root fills the gravity-anchored window, so
    // a resize needs no compensating recompose.
    // v145: bumped on fold/rotate so the overlay
    // composition recomputes island side + anchor
    // for the new surface in the SAME composition
    // (drivers preserved, nothing replays).
    private var surfaceTick by mutableStateOf(0)
    // v44: when the launcher was last left with a live
    // capsule. Inside OVERLAY_CROSSING_GUARD_MS of it the
    // overlay must stay pancaked (see Island.kt) — the
    // full-capsule repeat in Barney's video.
    private var leaveLauncherAtMs = 0L
    // v151: fixed window size latch (see
    // capsuleFixedWindowSizePx). Re-latched only
    // on a real configuration change; state
    // changes never resize the window.
    private var latchedWindowDimsPx: Pair<Int, Int>? =
        null
    private var windowDimsStale = true
    // v151: last touchable-region key applied;
    // a change forces one insets recompute
    // (requestLayout + same-geometry
    // updateViewLayout — size/gravity identical,
    // so placement cannot move).
    private var lastTouchableKey: String? = null
    // v151: reflective touchable-region state.
    // Confirmed once the insets callback fires;
    // broken (install failed / never called
    // back) falls back to the v152 constant-
    // width strip window.
    @Volatile private var touchableRegionConfirmed =
        false
    @Volatile private var touchableRegionBroken =
        false
    // v152: discovered reflective members,
    // cached after the install-time probe.
    @Volatile private var regionField:
        java.lang.reflect.Field? = null
    @Volatile private var touchableInsetsMethod:
        java.lang.reflect.Method? = null
    @Volatile private var touchableInsetsField:
        java.lang.reflect.Field? = null

    /** v152: discover the Region field and the
     *  touchable-insets setter/field on the
     *  hidden InternalInsetsInfo class, walking
     *  the hierarchy, by name variants and type
     *  (see capsuleRegionFieldName). Returns
     *  false if either is absent — the caller
     *  then uses the constant-width fallback
     *  from the first frame. Never throws. */
    private fun discoverTouchableRegionMembers():
            Boolean {
        return try {
            var cls: Class<*>? = Class.forName(
                "android.view.ViewTreeObserver" +
                    "\$InternalInsetsInfo")
            val fields = mutableListOf<
                java.lang.reflect.Field>()
            val methods = mutableListOf<
                java.lang.reflect.Method>()
            while (cls != null &&
                    cls != Any::class.java) {
                fields += cls.declaredFields
                methods += cls.declaredMethods
                cls = cls.superclass
            }
            val regionName = capsuleRegionFieldName(
                fields.map { it.name to it.type.name })
                ?: return false
            val region = fields.first {
                it.name == regionName }
            region.isAccessible = true
            val setter = methods.firstOrNull {
                (it.name == "setTouchableInsets" ||
                    it.name ==
                        "setTouchableInsetsType") &&
                    it.parameterTypes.size == 1 &&
                    it.parameterTypes[0] ==
                        Int::class.javaPrimitiveType }
            setter?.isAccessible = true
            val intField = if (setter == null)
                fields.firstOrNull {
                    (it.name == "touchableInsets" ||
                        it.name ==
                            "mTouchableInsets") &&
                        it.type ==
                            Int::class.javaPrimitiveType }
            else null
            intField?.isAccessible = true
            if (setter == null && intField == null)
                return false
            regionField = region
            touchableInsetsMethod = setter
            touchableInsetsField = intField
            true
        } catch (e: Throwable) {
            false
        }
    }

    /** v151/v152: install the hidden internal-
     *  insets touchable-region listener
     *  reflectively. Returns false if the probe
     *  or any reflective step fails (caller
     *  falls back). The callback can NEVER
     *  crash the launcher: every step is
     *  guarded, the region rect is set before
     *  TOUCHABLE_INSETS_REGION (3) is declared,
     *  and any failure marks the region broken
     *  and posts a refresh into the constant-
     *  width fallback instead of throwing
     *  through the traversal (the v151
     *  Android 17 crash). */
    private fun installCapsuleTouchableRegion(
            view: View,
            rectProvider: () -> android.graphics.Rect):
            Boolean {
        return try {
            if (regionField == null &&
                    !discoverTouchableRegionMembers())
                return false
            val listenerClass = Class.forName(
                "android.view.ViewTreeObserver" +
                    "\$OnComputeInternalInsetsListener")
            val proxy = java.lang.reflect.Proxy
                .newProxyInstance(
                    listenerClass.classLoader,
                    arrayOf(listenerClass)) { _, method,
                        args ->
                    try {
                        when (method.name) {
                            "onComputeInternalInsets" ->
                                if (args != null &&
                                        args.isNotEmpty() &&
                                        !touchableRegionBroken) {
                                    val info = args[0]
                                    val region = regionField
                                        ?.get(info) as?
                                        android.graphics
                                            .Region
                                    if (region == null)
                                        throw
                                            IllegalStateException(
                                                "no region")
                                    region.set(
                                        rectProvider())
                                    val setter =
                                        touchableInsetsMethod
                                    if (setter != null)
                                        setter.invoke(
                                            info, 3)
                                    else
                                        touchableInsetsField
                                            ?.setInt(info, 3)
                                    touchableRegionConfirmed =
                                        true
                                }
                            "hashCode" ->
                                System.identityHashCode(
                                    view)
                            "equals" -> false
                            "toString" ->
                                "CapsuleTouchableRegion"
                        }
                    } catch (e: Throwable) {
                        // Never crash a traversal.
                        // Fall back once, posted so
                        // no window change happens
                        // inside the insets dispatch.
                        if (!touchableRegionBroken) {
                            touchableRegionBroken = true
                            view.post {
                                if (root === view)
                                    refresh()
                            }
                        }
                    }
                    when (method.name) {
                        "hashCode" ->
                            System.identityHashCode(view)
                        "equals" -> false
                        "toString" ->
                            "CapsuleTouchableRegion"
                        else -> null
                    }
                }
            val add = view.viewTreeObserver.javaClass
                .getDeclaredMethod(
                    "addOnComputeInternalInsetsListener",
                    listenerClass)
            add.isAccessible = true
            add.invoke(view.viewTreeObserver, proxy)
            true
        } catch (e: Throwable) {
            false
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        // v32: safe mode — do not restart behind the safe screen.
        if (CrashGuard.safeModeArmed(this)) { stopSelf(); return }
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        wm = getSystemService(WindowManager::class.java)
        startAsForeground()
        FoldPostureTracker.start(this)
        if (!buildWindow()) { stopSelf(); return }
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        IslandState.onChanged = { scope.launch { refresh() } }
        scope.launch { refresh() }
    }

    override fun onConfigurationChanged(
        newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        // Fold/rotate while over another app: re-anchor.
        // v145: recompose side/anchor for the new
        // surface now; refresh re-syncs the window
        // to the new surface dims in the same beat.
        // Same composition, same drivers — rotation
        // replays no capsule animation, and a morph
        // in flight keeps its target.
        // v151: this is the ONE moment the fixed
        // window may resize (display/orientation
        // actually changed); the latch re-reads
        // the new surface in the refresh below.
        windowDimsStale = true
        surfaceTick++
        refresh()
        scope.launch { refresh() }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (CrashGuard.safeModeArmed(this) ||
            !Settings.canDrawOverlays(this)) {
            stopSelf(); return START_NOT_STICKY }
        // v39: MainActivity onStart/onStop ask for an
        // immediate refresh so the capsule crosses between
        // launcher and app with no 400ms-tick gap/flash.
        if (intent?.action == ACTION_REFRESH) refresh()
        // v116: a taskbar window was just added
        // above us (same overlay layer, add order
        // is z-order) — recreate above it.
        if (intent?.action == ACTION_RAISE)
            raiseAboveTaskbar()
        return START_STICKY
    }

    override fun onDestroy() {
        IslandState.onChanged = null
        scope.cancel()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        root?.let { try { wm.removeView(it) } catch (e: Exception) { } }
        root = null
        viewModelStore.clear()
        super.onDestroy()
    }

    private fun startAsForeground() {
        val channelId = "island_overlay"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(
            channelId, tr("Live Capsule overlay"), NotificationManager.IMPORTANCE_MIN).apply {
            description = tr("Keeps the Live Capsule pop-up available over other apps")
            setShowBadge(false)
        })
        val openSettings = PendingIntent.getActivity(this, 7,
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(this, channelId)
            .setContentTitle(tr("Live Capsule overlay is on"))
            .setContentText(tr("Live Capsule pop-ups can appear over other apps. Tap to open Boo(k)."))
            .setSmallIcon(R.drawable.ic_shortcut_search)
            .setContentIntent(openSettings)
            .setOngoing(true)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= 34) startForeground(7001, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            else startForeground(7001, notification)
        } catch (e: Throwable) {
            // v32: a swallowed startForeground failure gets the
            // process killed by Android with no crash log, and
            // START_STICKY then loops it. Stop instead.
            stopSelf()
        }
    }

    /** v69: minimised window/container width for the
     *  current bubble (2 icons + call timer needs more
     *  than the old fixed 132dp window or the timer
     *  clips). Same maths as the launcher capsule.
     *  v105 (Barney: 1:08:12 timer + count 2, "+2"
     *  wrapped at the edge): pass everything the
     *  bubble actually renders — exact badge counts,
     *  the live timer text (hour included), the
     *  system fontScale — and cap at the actual
     *  surface width (miniCapsuleLayout drops the
     *  overflow, then badges, before anything wraps;
     *  the window grows inward from the dock edge). */
    private fun miniContainerDp(): Float {
        val events = IslandState.events.value
        // v148: intent-only pill container/window
        // width agrees with home.
        if (events.isEmpty())
            return CAPSULE_INTENT_MINI_WIDTH_DP
        // v141: one canonical order (Island.kt) —
        // window, container and bubble all size and
        // show the same two slots.
        val ordered = capsuleCanonicalOrder(events,
            IslandState.selectedKey.value,
            IslandState.lastLiveKey.value,
            IslandState.lastNormalKey.value)
        val appCounts = miniCapsuleApps(
            ordered.map { it.pkg })
        val shown = appCounts.take(2).map { (pkg, _) ->
            ordered.first { it.pkg == pkg } }
        return miniCapsuleContainerForApps(
            ordered.map { it.pkg },
            shown.any { it.isCall },
            shown.any { it.isMedia },
            badgeCounts = miniShownBadgeCounts(
                shown, appCounts),
            timerText = shown.firstOrNull { it.isCall }
                ?.let { capsuleMiniTimerText(
                    it.callElapsedMs()) },
            fontScale = resources.configuration.fontScale,
            screenWidthDp = actualSurfaceDp().first)
    }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v.toFloat(), resources.displayMetrics).toInt()

    private fun statusBarHeightPx(): Int {
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id) else dp(24)
    }

    /** v43: capsule side only. Bottom dock (chosen, or
     *  inner portrait) places the capsule in the exact
     *  right-dock location, so only a LEFT side dock
     *  mirrors it. */
    /** v105: effective dock position for this surface
     *  ("left"/"right"/"bottom") — SideIsland's
     *  expanded-bubble dock clearance
     *  (capsuleExpandedGeometry) needs the same
     *  reading islandLeft uses, so the expanded card
     *  clears the dock rail identically home and
     *  over apps. */
    private fun capsuleDockPosition(prefs: Prefs): String {
        val config = resources.configuration
        val inner = config.smallestScreenWidthDp >= 600
        // v47: same book-posture reading as the launcher
        // (Pixel inner natural posture is portrait-shaped
        // but is the book spread), so the overlay capsule
        // side agrees with the dock on both foldables.
        val rotation = try { display?.rotation ?: -1 }
                       catch (e: Exception) { -1 }
        // v102: landscape fallback from the actual
        // window-metrics shape, not the service
        // configuration's orientation (which can lag a
        // rotation); genuine-foldable posture still
        // comes from display rotation above.
        val (surfaceWDp, surfaceHDp) = actualSurfaceDp()
        val landscape = effectiveInnerLandscape(
            inner = inner,
            genuineFoldable = DeviceForm.isGenuineFoldable(this),
            multiWindow = false,
            rotation = rotation,
            configLandscape = surfaceWDp > surfaceHDp)
        return effectiveDockPosition(
            prefs.dockPosition, inner, landscape)
    }

    private fun islandLeft(prefs: Prefs): Boolean =
        capsuleDockPosition(prefs) == "left"

    /** v102: the ACTUAL current display/window size
     *  in dp, from WindowManager.currentWindowMetrics
     *  bounds — not the service's Configuration. Home
     *  records its card top keyed by the ACTIVITY's
     *  Configuration dims; this service's configuration
     *  is a different context (inset basis / rounding
     *  need not agree to the dp, and it can lag a
     *  fold/rotation), so keying the lookup by it
     *  missed the exact surface and v101 fell back to
     *  the first recorded entry — the inner-portrait
     *  top applied in inner landscape, ~one status
     *  bar too low over YouTube. Window metrics are
     *  the physical bounds the overlay window is
     *  actually placed in, in the current orientation.
     *  Configuration dims remain only as a last-resort
     *  fallback if metrics are unavailable. */
    private fun actualSurfaceDp(): Pair<Int, Int> {
        val density = resources.displayMetrics.density
        val (wPx, hPx) = currentBoundsPx()
        if (density > 0f) return kotlin.math.round(
            wPx / density).toInt() to kotlin.math.round(
            hPx / density).toInt()
        val config = resources.configuration
        return config.screenWidthDp to config.screenHeightDp
    }

    /** v149: CURRENT display bounds px — the
     *  display in use, current orientation.
     *  Never maximumWindowMetrics (largest
     *  display/orientation: inner on cover,
     *  landscape on portrait slab — see
     *  capsuleDisplaySizePx). Expanded window
     *  is sized EXPLICITLY from these — never
     *  MATCH_PARENT, whose inset parent frame
     *  is the 110px drop (Barney 0/2 in v113). */
    private fun currentBoundsPx(): Pair<Int, Int> {
        var w = 0; var h = 0
        try { if (::wm.isInitialized) {
            val bounds = wm.currentWindowMetrics.bounds
            w = bounds.width(); h = bounds.height()
        } } catch (e: Exception) { }
        val config = resources.configuration
        return capsuleDisplaySizePx(w, h,
            dp(config.screenWidthDp),
            dp(config.screenHeightDp))
    }

    /** v40: capsule window Y — centred between the bottom
     *  of the status bar and the top of the dock (side dock;
     *  Barney), identical maths to the in-launcher capsule
     *  so crossing to an app does not move it. Measured dock
     *  top when it matches this surface, else the
     *  deterministic full-dock geometry.
     *  v102: every surface key below (dock frame,
     *  recorded home top, fallback content height) uses
     *  the actual window metrics, and this one Y feeds
     *  minimised window Y, pancake Y and the expanded
     *  internal top padding alike, so all three states
     *  share the home anchor on the current surface. */
    private fun capsuleAnchorPx(prefs: Prefs): Int {
        // v103 clean rework (see capsuleAnchorTopPx):
        // the anchor is the recorded home card top in
        // physical px for these exact physical bounds.
        // No density conversion, no status-bar term, no
        // Configuration dp — the three things that made
        // placement oscillate v96-v102. This one Y feeds
        // minimised window Y, pancake Y and expanded
        // internal padding, for every capsule type
        // (media, notification, call, live).
        val bounds = try {
            if (::wm.isInitialized)
                wm.currentWindowMetrics.bounds else null
        } catch (e: Exception) { null }
        if (bounds != null) {
            val recorded = capsuleAnchorTopPx(
                prefs.capsuleAnchorsPx,
                bounds.width(), bounds.height())
            if (recorded >= 0) return dp(
                postureClampTopDp(
                    (recorded.coerceIn(dp(16), dp(140)) /
                        resources.displayMetrics.density),
                    72f, FoldPostureState.posture,
                    prefs.foldPostureAvoid,
                    actualSurfaceDp().second.toFloat())
                    .toInt())
        }
        // Fallback only until home has shown once on
        // this surface: the home offset formula alone.
        // Home's statusBars inset reads 0 in Barney's
        // screenshots, so NO status resource is added
        // (that was the one-status-bar-too-low bug).
        val (surfaceWDp, surfaceHDp) = actualSurfaceDp()
        val density = resources.displayMetrics.density
        val measured = DockFrame.topDp?.takeIf {
            DockFrame.screenWidthDp.compareTo(
                DockFrame.screenHeightDp) ==
                surfaceWDp.compareTo(surfaceHDp) &&
                kotlin.math.abs(DockFrame.screenWidthDp -
                    surfaceWDp) +
                    kotlin.math.abs(DockFrame.screenHeightDp -
                        surfaceHDp) <= CAPSULE_FRAME_NEAR_DP }
        val topDp = capsuleTopOffsetDp(
            dockTopBelowStatusDp = measured,
            contentHeightDp = surfaceHDp.toFloat())
        return dp(postureClampTopDp(
            ((topDp * density).toInt()
                .coerceIn(dp(16), dp(140)) / density),
            72f, FoldPostureState.posture,
            prefs.foldPostureAvoid,
            surfaceHDp.toFloat()).toInt())
    }

    /** v151: ONE fixed window size — the
     *  expanded (full-display) geometry — in
     *  every state, latched per surface (see
     *  capsuleFixedWindowSizePx). No per-state
     *  width/height, no settled shrink, no Undo
     *  widening: gravity placement is computed
     *  for this one size, so the dock-edge inset
     *  is constant and the morph/squash animate
     *  content inside fixed geometry exactly
     *  like home. Taps outside the capsule pass
     *  through the touchable region below. */
    private fun fixedWindowDimsPx(): Pair<Int, Int> {
        val (dw, dh) = currentBoundsPx()
        val latched = latchedWindowDimsPx
        val dims = capsuleFixedWindowSizePx(
            dw, dh, latched?.first ?: 0,
            latched?.second ?: 0, windowDimsStale)
        latchedWindowDimsPx = dims
        windowDimsStale = false
        return dims
    }

    /** v151: current touchable rect (px,
     *  window-local) for the fixed window.
     *  Empty while hidden, while the launcher
     *  is foreground, or when nothing is
     *  composed (no events, no For now pick,
     *  no Undo) — an invisible capsule never
     *  eats a tap. */
    private fun capsuleTouchableRectPx(
            view: View, prefs: Prefs):
            android.graphics.Rect {
        val density = resources.displayMetrics.density
        val nothingShown =
            IslandState.launcherForeground.value ||
            IslandState.settingsForeground.value ||
            (IslandState.events.value.isEmpty() &&
                !CapsuleIntentState.shown &&
                !IslandState.undoDismissActive(
                    System.currentTimeMillis()))
        if (nothingShown || view.width <= 0 ||
                view.height <= 0 || density <= 0f)
            return android.graphics.Rect()
        val undoActive = IslandState.undoDismissActive(
            System.currentTimeMillis())
        val rect = capsuleTouchableRectDp(
            phase = overlayPhase,
            expanded = IslandState.mode.value ==
                CapsuleMode.Expanded,
            islandLeft = islandLeft(prefs),
            windowWidthDp = view.width / density,
            windowHeightDp = view.height / density,
            anchorTopDp = capsuleAnchorPx(prefs) /
                density,
            miniWidthDp = miniContainerDp(),
            undoWidthDp = if (undoActive)
                undoPillWindowWidthDp(
                    tr("Undo dismiss"),
                    resources.configuration.fontScale,
                    actualSurfaceDp().first.toFloat())
                    .toFloat() else 0f,
            undoHeightDp = if (undoActive)
                undoPillWindowHeightDp(
                    resources.configuration.fontScale)
                    .toFloat() else 0f,
            // v157 bounded expanded region (above).
            expandedWidthDp =
                capsuleExpandedGeometry(
                    capsuleDockPosition(prefs),
                    actualSurfaceDp().first)
                    .maxWidthDp +
                    CAPSULE_EXPANDED_EDGE_INSET_DP,
            // +72dp card-top slack so the region
            // can never clip the card's own buttons.
            expandedHeightDp =
                capsuleExpandedMaxHeightDp(
                    capsuleDockPosition(prefs),
                    actualSurfaceDp().second) + 72f)
        return android.graphics.Rect(
            (rect.left * density).toInt(),
            (rect.top * density).toInt(),
            kotlin.math.ceil(rect.right * density)
                .toInt(),
            kotlin.math.ceil(rect.bottom * density)
                .toInt())
    }

    /** v142: the full LayoutParams — one place,
     *  used by buildWindow and setPhase.
     *  v151: size is the fixed latched geometry
     *  for every kind/phase; only flags/focus
     *  vary with state. */
    /** v152 fallback ONLY if the reflective
     *  touchable region is unavailable on this
     *  device: constant expanded-container
     *  WIDTH in every state (gravity inset can
     *  never move, so the v150 flight/bounce
     *  cannot return — v151's per-state-width
     *  fallback is deleted), strip height
     *  minimised/pancaked so taps below the
     *  capsule pass to the app. Undo width is
     *  included deterministically, active or
     *  not, so it can never resize the window
     *  either. */
    private fun fallbackWindowDimsPx(
            kind: CapsuleWindowKind,
            prefs: Prefs): Pair<Int, Int> {
        val density = resources.displayMetrics.density
        val (surfaceWDp, surfaceHDp) =
            actualSurfaceDp()
        val (wDp, hDp) = capsuleFallbackWindowDimsDp(
            kind = kind,
            anchorTopDp = capsuleAnchorPx(prefs) /
                density,
            undoWidthDp = undoPillWindowWidthDp(
                tr("Undo dismiss"),
                resources.configuration.fontScale,
                surfaceWDp.toFloat()).toFloat(),
            undoHeightDp = undoPillWindowHeightDp(
                resources.configuration.fontScale)
                .toFloat(),
            surfaceWidthDp = surfaceWDp.toFloat(),
            surfaceHeightDp = surfaceHDp.toFloat())
        return dp(kotlin.math.ceil(wDp).toInt()) to
            dp(kotlin.math.ceil(hDp).toInt())
    }

    private fun windowParams(
            kind: CapsuleWindowKind, phase: Int,
            prefs: Prefs): WindowManager.LayoutParams {
        val (w, h) = if (touchableRegionBroken)
            fallbackWindowDimsPx(kind, prefs)
        else fixedWindowDimsPx()
        val replying = phase == 1 &&
            IslandState.replyEditing.value
        // v153: watch outside touches so the
        // fallback column (and any stale-region
        // beat) still retracts on an outside
        // tap via ACTION_OUTSIDE; harmless in
        // region mode, where the expanded
        // window bounds are the whole display.
        var flags = WindowManager.LayoutParams
            .FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams
                .FLAG_WATCH_OUTSIDE_TOUCH
        if (phase == 0) flags = flags or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        flags = if (replying) flags and
                WindowManager.LayoutParams
                    .FLAG_NOT_FOCUSABLE.inv()
            else flags or WindowManager.LayoutParams
                .FLAG_NOT_FOCUSABLE
        // v147: no blur-behind step. It switched
        // on only for the small settled window,
        // so the pill's backdrop changed in the
        // settle beat — a visual step home never
        // has. Frosted Glass surface itself is
        // unchanged, identical to home.
        return WindowManager.LayoutParams(
            w, h,
            WindowManager.LayoutParams
                .TYPE_APPLICATION_OVERLAY,
            fullDisplayOverlayFlags(flags),
            PixelFormat.TRANSLUCENT).apply {
            // v150: gravity-anchored to the dock
            // edge, x=0 (see capsuleOverlayGravity)
            // — placement uses NO display-width
            // reading, so stale inner-surface
            // metrics can never push the window
            // off the cover edge again. v151: the
            // size above never changes per state,
            // so this gravity placement (and its
            // edge inset) is computed once. y is
            // always the physical top; anchor is
            // constant internal padding, no
            // calibration.
            gravity = capsuleOverlayGravity(
                islandLeft(prefs))
            // v153: alpha encodes expanded so the
            // expand/minimise flip is a real
            // params change forcing the internal-
            // insets dispatch that resizes the
            // touchable region (identical-params
            // updateViewLayout was a no-op and
            // the region stayed pill-sized while
            // expanded: outside taps never
            // reached the catcher). Geometry,
            // size and gravity untouched.
            alpha = capsuleWindowAlpha(
                phase == 1 && IslandState.mode.value ==
                    CapsuleMode.Expanded)
            fitInsetsTypes =
                CAPSULE_OVERLAY_FIT_INSETS_TYPES
            x = 0
            y = 0
            softInputMode = if (replying)
                WindowManager.LayoutParams
                    .SOFT_INPUT_STATE_VISIBLE or
                    WindowManager.LayoutParams
                        .SOFT_INPUT_ADJUST_RESIZE
            else WindowManager.LayoutParams
                .SOFT_INPUT_STATE_UNSPECIFIED
        }
    }

    /** v116 (Barney: capsule peeked through the
     *  taskbar, should be above it as a layer):
     *  raise above the just-added taskbar window
     *  by adding a FRESH ComposeView window, then
     *  disposing + removing the old one. Never
     *  re-add the same view: its composition is
     *  disposed on detach, which was the v112
     *  visible-but-touch-dead pancake. State all
     *  lives in IslandState + service fields.
     *  v142: the fresh window is built at the
     *  current applied geometry with composition
     *  initial state = current visual state, and
     *  raising is DEFERRED while a morph is held —
     *  a fresh composition mid-morph would snap
     *  progress/container to their targets. The
     *  capsule ends up above the taskbar once the
     *  morph settles (<=340ms), never jumping.
     *  New-before-old means no frame without a
     *  capsule window. */
    private fun raiseAboveTaskbar() {
        val old = root ?: return
        // v147 M3: raising mid-transition would
        // snap the fresh composition to its end
        // state. Queue it on the machine; the
        // settle report executes it — no timer.
        if (machine.transitioning) {
            pendingRaise = true
            return
        }
        // No appear replay on the fresh composition.
        suppressAppear = true
        // v143: hide the old window BEFORE adding
        // the fresh one above it. New-before-old
        // with both visible drew two capsules in
        // the same frame(s) — a duplicate pill if
        // the raise landed just after a morph.
        // Exactly one visible capsule at all times;
        // restored if the add fails.
        old.alpha = 0f
        if (!buildWindow()) {
            // Add failed: keep the old window as-is.
            old.alpha = 1f
            root = old
            return
        }
        setPhase(overlayPhase)
        try { old.disposeComposition() }
        catch (e: Exception) { }
        try { wm.removeView(old) } catch (e: Exception) { }
    }

    private fun buildWindow(): Boolean {
        val prefs = PrefsStore.get(this)
        val view = ComposeView(this).apply {
            // Lifecycle-destroyed, not detach: a
            // transient detach must not dispose the
            // composition. v116 raise disposes the
            // OLD view explicitly after its fresh
            // replacement is added above.
            setViewCompositionStrategy(
                ViewCompositionStrategy
                    .DisposeOnLifecycleDestroyed(
                        this@IslandOverlayService.lifecycle))
            setViewTreeLifecycleOwner(this@IslandOverlayService)
            setViewTreeViewModelStoreOwner(this@IslandOverlayService)
            setViewTreeSavedStateRegistryOwner(this@IslandOverlayService)
            // v40/v46: window stays VISIBLE at fixed
            // minimised size (touch-transparent while
            // hidden, see setPhase) so showing the capsule
            // switch is a content/size change, not a window
            // show — part of the one-second disappearance.
            visibility = View.VISIBLE
            setContent {
                val theme = remember(prefs.colourScheme,
                    prefs.elementDarkness, prefs.materialYouPalette,
                    prefs.materialYouMode, prefs.backgroundTint) {
                    duoTheme(prefs.colourScheme,
                        resolveMaterialYouScheme(
                            this@IslandOverlayService,
                            prefs.materialYouPalette,
                            prefs.materialYouMode),
                        prefs.elementDarkness,
                        prefs.materialYouPalette,
                        materialYouDark(prefs.materialYouMode,
                            systemDark(this@IslandOverlayService)),
                        systemDark(this@IslandOverlayService),
                        backgroundTint = prefs.backgroundTint) }
                MaterialTheme(colorScheme = duoColorScheme(theme),
                    shapes = expressiveShapes(),
                    typography = expressiveTypography()) {
                    CompositionLocalProvider(LocalDuoTheme provides theme,
                        LocalIconScope provides prefs.iconScope,
                        LocalIconShape provides prefs.iconShape,
                        LocalNotificationDotStyle provides prefs.notificationDotStyle,
                        androidx.compose.ui.platform.LocalLayoutDirection provides
                            if (I18nState.isRtl)
                                androidx.compose.ui.unit.LayoutDirection.Rtl
                            else androidx.compose.ui.unit.LayoutDirection.Ltr) {
                        // v69 (Barney video: two overlapping
                        // call cards on the launcher): the
                        // overlay must NEVER compose while
                        // Boo(k) is foreground, even if a
                        // phase refresh is still in flight
                        // after returning from an app — the
                        // in-launcher capsule is the one
                        // instance there.
                        // v145: read so fold/rotate
                        // recomposes side/anchor.
                        val surface = surfaceTick
                        @Suppress("UNUSED_EXPRESSION") surface
                        // v148: probe For now pick even
                        // with zero notifications / phase
                        // hidden, so the intent-only
                        // capsule can appear minimised.
                        CapsuleIntentProbe(prefs,
                            IslandState.events.value)
                        if (overlayPhase != 0 &&
                            (IslandState.events.value.isNotEmpty() ||
                                CapsuleIntentState.shown ||
                                IslandState.undoDismissActive(
                                    System.currentTimeMillis())) &&
                            !IslandState.launcherForeground.value &&
                            !IslandState.settingsForeground.value) {
                            val islandLeft = islandLeft(prefs)
                            // v38: squash to the edge pancake /
                            // spring back out, edge-anchored
                            // like home/Library.
                            // v142: anchor is CONSTANT
                            // internal top padding in
                            // every phase (window top =
                            // physical top), exactly
                            // like home. It never flips
                            // with window size, so no
                            // frame can render with the
                            // wrong padding/window-Y
                            // combination.
                            val anchorTopDp =
                                capsuleAnchorPx(prefs) /
                                    resources.displayMetrics.density
                            // v148 (Barney: carbon-copy
                            // the launcher capsule):
                            // the overlay composes the
                            // IDENTICAL CapsuleRoot home
                            // composes — same alignment/
                            // padding/order/drivers.
                            // v150: the root simply
                            // fills the gravity-anchored
                            // window (no requiredWidth,
                            // no compensating offset —
                            // both needed a display-width
                            // reading, and a wrong one
                            // put the pancake off-screen
                            // twice). Content is
                            // edge-anchored inside the
                            // root exactly like home, so
                            // at any window width the
                            // container's dock edge is
                            // the window's dock edge is
                            // the physical edge; the
                            // settled shrink removes
                            // only inward invisible area.
                            val surfaceDp = actualSurfaceDp()
                            CapsuleRoot(prefs,
                                islandLeft = islandLeft,
                                expanded =
                                    IslandState.mode.value ==
                                        CapsuleMode.Expanded,
                                pancaked =
                                    overlayPhase == 2,
                                miniWidthDp =
                                    miniContainerDp(),
                                topPaddingDp = anchorTopDp,
                                animateAppear =
                                    capsuleAppearAnimated(
                                        homeSurface = false,
                                        pancaked =
                                            overlayPhase == 2,
                                        overlayAppear =
                                            IslandState
                                                .overlayAppearAnimated
                                                .value,
                                        suppressAppear =
                                            suppressAppear),
                                homeSurface = false,
                                onSummon = {
                                    // v108: deliberate
                                    // summon overrides
                                    // the crossing guard;
                                    // phase flips BEFORE
                                    // the state notify.
                                    leaveLauncherAtMs = 0L
                                    setPhase(1)
                                    IslandState
                                        .summonOverlay() },
                                onSettled = {
                                    onDriverSettled(
                                        CapsuleSettleSource
                                            .Squash) },
                                onMorphRunningChange =
                                    { running ->
                                    if (morphWasRunning &&
                                            !running)
                                        onDriverSettled(
                                            CapsuleSettleSource
                                                .Morph)
                                    morphWasRunning =
                                        running },
                                // Window geometry is
                                // owned solely by the
                                // setPhase driver.
                                onExpandedChange = { },
                                surfaceWidthDp =
                                    surfaceDp.first,
                                surfaceHeightDp =
                                    surfaceDp.second,
                                // v150: no host modifier
                                // — root fills the
                                // gravity-anchored
                                // window, edge-anchored
                                // content like home.
                                rootModifier = Modifier)
                        }
                    }
                }
            }
        }
        // v110: root touch fallback while pancaked —
        // if Compose hit-testing misses the sliver
        // (graphicsLayer/clip), the window itself
        // still summons on tap/inward swipe.
        var pancakeDownX = 0f; var pancakeDownY = 0f
        var pancakeDownAt = 0L; var pancakeFired = false
        view.setOnTouchListener { _, ev ->
            // v153: outside tap while expanded
            // retracts to minimised (fallback
            // column taps outside itself arrive
            // only as ACTION_OUTSIDE; reply
            // typing exempt via the same guard
            // the catcher uses). The tap itself
            // still reaches the app underneath
            // in fallback mode; after the retract
            // the strip/region is pill-sized and
            // every tap passes as before.
            if (ev.actionMasked ==
                    android.view.MotionEvent
                        .ACTION_OUTSIDE) {
                if (capsuleOutsideTouchRetracts(
                        overlayPhase,
                        IslandState.mode.value ==
                            CapsuleMode.Expanded,
                        IslandState.replyEditing.value))
                    IslandState.tapOutsideExpanded()
                true
            } else if (overlayPhase != 2) false else {
                val d = resources.displayMetrics.density
                when (ev.actionMasked) {
                    android.view.MotionEvent.ACTION_DOWN -> {
                        pancakeDownX = ev.rawX
                        pancakeDownY = ev.rawY
                        pancakeDownAt = ev.eventTime
                        pancakeFired = false; true }
                    android.view.MotionEvent.ACTION_MOVE -> {
                        val act = pancakeGestureAction(
                            (ev.rawX - pancakeDownX) / d,
                            (ev.rawY - pancakeDownY) / d,
                            ev.eventTime - pancakeDownAt,
                            islandLeft(PrefsStore.get(this)),
                            released = false,
                            longPressChoice = PrefsStore.get(this)
                                .pancakeLongPress)
                        if (!pancakeFired &&
                            act == PancakeGesture.Summon) {
                            pancakeFired = true
                            leaveLauncherAtMs = 0L
                            setPhase(1)
                            IslandState.summonOverlay() }
                        true }
                    android.view.MotionEvent.ACTION_UP -> {
                        val act = pancakeGestureAction(
                            (ev.rawX - pancakeDownX) / d,
                            (ev.rawY - pancakeDownY) / d,
                            ev.eventTime - pancakeDownAt,
                            islandLeft(PrefsStore.get(this)),
                            released = true,
                            longPressChoice = PrefsStore.get(this)
                                .pancakeLongPress)
                        if (!pancakeFired) when (act) {
                            PancakeGesture.Summon -> {
                                leaveLauncherAtMs = 0L
                                setPhase(1)
                                IslandState.summonOverlay() }
                            PancakeGesture.Dismiss ->
                                IslandState.selectedEvent()
                                    ?.let { IslandState.dismiss(it,
                                        undoable = true) }
                            PancakeGesture.Minimise -> {
                                IslandState.mode.value =
                                    CapsuleMode.Minimised
                                IslandState.userPancaked.value = true
                                IslandState.overlayPancaked.value =
                                    true }
                            PancakeGesture.None -> { } }
                        true }
                    else -> true } } }
        // v110: exclusion rect on every layout with
        // real size (post could run at 0/old size and
        // leave an empty rect — system back gesture
        // then pilfered every pancake tap/swipe).
        view.addOnLayoutChangeListener { v, _, _, _, _,
                _, _, _, _ ->
            if (v.width > 0 && v.height > 0)
                applyCapsuleExclusion(v, overlayPhase) }
        // v151: touchable region of the fixed
        // full-display window (see
        // capsuleTouchableRectDp). The internal-
        // insets listener is a hidden API (no
        // public touchable-region route exists:
        // LayoutParams/InsetsController expose
        // none), so it is installed reflectively
        // and VERIFIED: the first insets dispatch
        // must call back, otherwise the fixed
        // window would eat every tap and we fall
        // back to the v152 constant-width strip
        // window (no flight, taps safe). The
        // rect is recomputed from live state at
        // every dispatch; setPhase forces one
        // when the region key changes. A fresh
        // raise window gets its own listener and
        // a cleared key; confirmation carries
        // over (same process/API surface).
        lastTouchableKey = null
        if (!touchableRegionBroken &&
                !installCapsuleTouchableRegion(view) {
                    capsuleTouchableRectPx(
                        view, PrefsStore.get(this)) }) {
            touchableRegionBroken = true
        }
        if (!touchableRegionBroken &&
                !touchableRegionConfirmed) {
            view.post {
                if (!touchableRegionConfirmed &&
                        root === view) {
                    touchableRegionBroken = true
                    refresh()
                }
            }
        }
        root = view
        // v151: a fresh window starts at the same
        // fixed latched geometry every state uses
        // (hidden = FLAG_NOT_TOUCHABLE + empty
        // touchable region, v51 dead-Done guard;
        // raiseAboveTaskbar: exactly the geometry
        // the old window had).
        val params = windowParams(
            kindOf(machine.applied), overlayPhase,
            prefs)
        return try { wm.addView(view, params); true }
        catch (e: Exception) { false }
    }

    /** v135: exclusion rect = bubble/handle area
     *  only, per-edge ledger <=200dp, cleared when
     *  hidden or while replying (keyboard up). The
     *  expanded full-display window no longer
     *  requests whole-window exclusion. */
    private fun applyCapsuleExclusion(view: View, phase: Int) {
        if (Build.VERSION.SDK_INT < 29) return
        try {
            val prefs = PrefsStore.get(this)
            val density = resources.displayMetrics.density
            val rects = capsuleExclusionRects(
                phase = phase,
                // v151: visual state decides; the
                // fixed full-display window only
                // ever excludes the edge strip /
                // pill area, never a full-width
                // band.
                expanded = phase == 1 &&
                    IslandState.mode.value ==
                        CapsuleMode.Expanded,
                replying = IslandState.replyEditing.value,
                islandLeft = islandLeft(prefs),
                windowWidthDp = view.width / density,
                windowHeightDp = view.height / density,
                anchorTopDp = capsuleAnchorPx(prefs) /
                    density,
                miniWidthDp = miniContainerDp())
            view.systemGestureExclusionRects = rects.map { r ->
                android.graphics.Rect(
                    (r.left * density).toInt(),
                    (r.top * density).toInt(),
                    (r.right * density).toInt(),
                    (r.bottom * density).toInt()) }
        } catch (e: Exception) { }
    }

    private fun kindOf(state: CapsuleMotionState):
            CapsuleWindowKind = when (state) {
        CapsuleMotionState.Hidden ->
            CapsuleWindowKind.Hidden
        CapsuleMotionState.Pancake ->
            CapsuleWindowKind.Pancake
        CapsuleMotionState.Minimised ->
            CapsuleWindowKind.Mini
        CapsuleMotionState.Expanded ->
            CapsuleWindowKind.Expanded
    }

    /** v147 M3: driver completion report from
     *  the home-identical stack. The machine
     *  accepts it only for the current segment
     *  and applies the held window shrink
     *  exactly once (refresh re-syncs params);
     *  a queued raise runs in the same beat.
     *  No timer ever shrinks the window. */
    private fun onDriverSettled(
            source: CapsuleSettleSource) {
        val changed = machine.settle(source)
        if (machine.transitioning) return
        if (pendingRaise) {
            pendingRaise = false
            raiseAboveTaskbar()
        } else if (changed)
            scope.launch { refresh() }
    }

    /** v147 M3: dwell lives inside the machine.
     *  Minimised over apps dwells to the pancake
     *  at the show-until deadline (armed at
     *  morph landing by IslandState, v146);
     *  expanded wakes at the auto-minimise
     *  deadline (the shared SideIsland effect
     *  flips the mode, exactly as home). The
     *  coroutine is a wakeup only: it presents
     *  its epoch token and the machine decides;
     *  stale wakeups no-op. Ringing stays full;
     *  Undo keeps the window alive. */
    private fun armMachineDwell(phase: Int) {
        if (phase != 1 ||
                IslandState.undoDismissActive(
                    System.currentTimeMillis()) ||
                IslandState.events.value.any {
                    capsuleCallStaysFull(it.isCall,
                        it.callRinging) }) {
            machine.clearDwell()
            dwellWakeup?.cancel()
            dwellWakeupToken = -1L
            return
        }
        val expanded = IslandState.mode.value ==
            CapsuleMode.Expanded
        val deadline = if (expanded)
            IslandState.autoMinimiseAtMs.value
        else IslandState.overlayShowUntilMs.value
        if (deadline <= 0L) {
            machine.clearDwell()
            dwellWakeup?.cancel()
            dwellWakeupToken = -1L
            return
        }
        val target = if (expanded)
            CapsuleMotionState.Expanded
        else CapsuleMotionState.Pancake
        val token = machine.armDwell(deadline, target)
        if (token == dwellWakeupToken) return
        dwellWakeupToken = token
        dwellWakeup?.cancel()
        dwellWakeup = scope.launch {
            delay((deadline -
                System.currentTimeMillis())
                .coerceAtLeast(0L) + 60L)
            if (machine.dwellDue(token,
                    System.currentTimeMillis()) != null)
                refresh()
        }
    }

    /** v147 M3: THE one driver funnel. Every
     *  refresh/summon/crossing feeds the derived
     *  visual state to the machine (same-state
     *  is a no-op, so nothing can double-play).
     *  v151: the window size/gravity never vary
     *  with state (fixed latched geometry), so
     *  this only syncs flags/focus and the
     *  touchable region — updateViewLayout runs
     *  only when flags/focus/dock-side/surface
     *  actually differ, or once with identical
     *  geometry to force an insets recompute
     *  when the touchable rect changes. */
    private fun setPhase(phase: Int) {
        val previous = overlayPhase
        // v51: no early return on same phase — the
        // touch flags/size are re-synced every call,
        // so a hidden window can never stay touchable
        // over the launcher (the dead Done button).
        if (phase != previous)
            suppressAppear = phase == 2 || previous == 2
        overlayPhase = phase
        val view = root ?: return
        val prefs = PrefsStore.get(this)
        val expanded = IslandState.mode.value ==
            CapsuleMode.Expanded && phase == 1
        machine.goTo(capsuleMotionState(
            phase, expanded))
        val want = windowParams(
            kindOf(machine.applied), phase, prefs)
        val params = view.layoutParams
            as WindowManager.LayoutParams
        if (params.flags != want.flags ||
            params.width != want.width ||
            params.height != want.height ||
            params.y != want.y || params.x != want.x ||
            params.gravity != want.gravity ||
            params.fitInsetsTypes !=
                want.fitInsetsTypes ||
            params.type != want.type ||
            params.softInputMode != want.softInputMode ||
            params.alpha != want.alpha ||
            params.blurBehindRadius !=
                want.blurBehindRadius) {
            params.flags = want.flags
            params.alpha = want.alpha
            params.softInputMode = want.softInputMode
            params.width = want.width
            params.height = want.height
            params.x = want.x; params.y = want.y
            params.gravity = want.gravity
            params.fitInsetsTypes = want.fitInsetsTypes
            params.type = want.type
            params.blurBehindRadius =
                want.blurBehindRadius
            try { wm.updateViewLayout(view, params) }
            catch (e: Exception) { }
        }
        view.visibility = View.VISIBLE
        // v151: touchable region follows state.
        // When its rect changes, force one insets
        // dispatch: requestLayout plus an
        // updateViewLayout with the SAME params
        // (identical size/gravity/flags, so the
        // window cannot move — only the region
        // the system reports for touches is
        // recomputed). Settle reports with no
        // state change produce the same key and
        // touch nothing: no post-morph step.
        val touchRect = capsuleTouchableRectPx(
            view, prefs)
        val touchKey = "$phase/$expanded/" +
            "${touchRect.left},${touchRect.top}," +
            "${touchRect.right},${touchRect.bottom}/" +
            "${view.width}x${view.height}"
        if (!touchableRegionBroken &&
                touchKey != lastTouchableKey) {
            lastTouchableKey = touchKey
            view.requestLayout()
            try { wm.updateViewLayout(view, params) }
            catch (e: Exception) { }
        }
        // v109 root cause: pancake flush in
        // back-gesture inset with no exclusion —
        // system pilfered tap/swipe. Mirror taskbar
        // trigger.
        view.post { applyCapsuleExclusion(view, phase) }
        // v147: no settled calibration — it could
        // move Y after the morph as a second
        // settle step. Window top is the physical
        // top and the anchor is internal padding,
        // exactly like home.
        armMachineDwell(phase)
    }

    private fun refresh() {
        FoldPostureTracker.refresh(this)
        val prefs = PrefsStore.get(this)
        if (!prefs.islandOverlay || !prefs.islandOn ||
            !Settings.canDrawOverlays(this)) {
            stopSelf(); return
        }
        // v142: no pre-anchor here — setPhase is the
        // one geometry driver (fold/rotate/dock-side
        // changes re-sync through it below).
        // v38 (Barney): over other apps the capsule pops up
        // full for its window (3s new / after minimise,
        // expanded and ringing calls stay), then squashes to
        // the edge pancake instead of disappearing. While
        // Boo(k) is foreground the overlay hides, the pancake
        // state clears and the window refreshes, so returning
        // to the launcher brings the capsule out (animated
        // in SideIsland) and leaving again pops it full
        // before it pancakes once more.
        val foreground = IslandState.launcherForeground.value ||
            IslandState.settingsForeground.value
        if (foreground && IslandState.events.value.isNotEmpty()) {
            if (IslandState.overlayPancaked.value)
                IslandState.pancakeReturnPending.value = true
            IslandState.overlayPancaked.value = false
            // v39: do NOT keep extending the window while on
            // the launcher (that made it linger over apps).
            // v105: returning to HOME PROPER cancels any
            // live-activity deadline armed over another
            // app — the minimised bubble stays there,
            // it must not auto-pancake seconds after
            // arriving home (Barney). Library/search
            // keep their pancake rules untouched.
            if (capsuleOnHomeProper(true,
                    IslandState.libraryForeground.value,
                    IslandState.searchForeground.value))
                IslandState.launcherLiveShowUntilMs.value = 0L
        }
        // v104: leaving the launcher pancakes an
        // ongoing call immediately, like media (v44);
        // only a ringing call crosses full.
        val justLeftLauncher = !foreground &&
            wasLauncherForeground &&
            IslandState.events.value.isNotEmpty() &&
            IslandState.mode.value != CapsuleMode.Expanded &&
            IslandState.events.value.none {
                capsuleCallStaysFull(it.isCall,
                    it.callRinging) }
        wasLauncherForeground = foreground
        if (justLeftLauncher) {
            // v44 (Barney, video): capsule already live on
            // the launcher and an app opens — pancake
            // IMMEDIATELY and ONLY. v43 showed the full
            // capsule for one 70ms beat so the squash
            // played over the transition; combined with a
            // brief foreground flip / repost during the
            // app launch re-triggering this branch, his
            // video showed pancake -> full briefly ->
            // pancake again. No beat, no second chance:
            // straight to the pancake, and the crossing
            // guard below keeps it there.
            leaveLauncherAtMs = System.currentTimeMillis()
            IslandState.overlayAppearAnimated.value = false
            IslandState.overlayShowUntilMs.value = 0L
            IslandState.overlayPancaked.value = true
            suppressAppear = true
            setPhase(2)
            root?.visibility = View.VISIBLE
            return
        }
        val nowMs = System.currentTimeMillis()
        val expandedNow = IslandState.mode.value ==
            CapsuleMode.Expanded
        // v104: only a ringing call stays full bubble;
        // ongoing follows the 3s window to pancake.
        val ringingCallNow = IslandState.events.value.any {
            capsuleCallStaysFull(it.isCall, it.callRinging) }
        // v148: intent-only capsule (zero
        // notifications, relevant For now pick,
        // toggle on) is a capsule for phase/dwell/
        // pancake purposes exactly like a
        // notification one — minimised over apps
        // for its dwell, then pancake; expanded
        // only on tap, never auto.
        val intentOnlyShown = capsuleIntentOnlyShown(
            IslandState.events.value.isNotEmpty(),
            CapsuleIntentState.shown,
            prefs.intentEngineEnabled &&
                prefs.intentCapsuleEnabled)
        if (intentOnlyShown &&
                IslandState.events.value.isEmpty() &&
                !foreground && !expandedNow &&
                !IslandState.overlayPancaked.value &&
                !IslandState.userPancaked.value &&
                IslandState.overlayShowUntilMs.value <= nowMs &&
                overlayPhase != 2) {
            // Crossing to an app / first relevance:
            // arm the normal minimised dwell once.
            // After expiry phase=2 sets
            // overlayPancaked, so this never re-arms
            // until a summon/crossing clears it.
            IslandState.overlayShowUntilMs.value =
                nowMs + OVERLAY_SHOW_MS
        }
        var phase = overlayCapsulePhase(
            hasEvents = intentOnlyShown,
            launcherForeground = IslandState.launcherForeground.value ||
                IslandState.settingsForeground.value,
            expanded = expandedNow,
            callActive = ringingCallNow,
            nowMs = nowMs,
            showUntilMs = IslandState.overlayShowUntilMs.value,
            libraryForeground =
                IslandState.libraryForeground.value)
        // v44 crossing guard: inside the guard window a
        // computed full phase (repost granting a pop-up
        // window, brief foreground flip) must not
        // un-pancake the overlay. Only a user summon —
        // which sets phase 1 directly, so overlayPhase
        // is already 1 here — expanded, or a ringing
        // call may show full this soon after leaving.
        if (phase == 1 && overlayPhase == 2 &&
            overlayReFullSuppressed(nowMs, leaveLauncherAtMs,
                expandedNow, ringingCallNow)) {
            IslandState.overlayShowUntilMs.value = 0L
            phase = 2
        }
        IslandState.overlayPancaked.value = phase == 2
        // v135: undo pill keeps the overlay alive
        // (phase 1) even if that was the last event.
        if (!foreground && IslandState.undoDismissActive(nowMs))
            phase = 1
        // v51: always setPhase (it re-syncs touch flags
        // even when the phase is unchanged — see above).
        setPhase(phase)
        root?.visibility = View.VISIBLE
    }

    companion object {
        const val ACTION_REFRESH =
            "com.walhsys.foldduo.action.CAPSULE_REFRESH"
        // v116: taskbar window added above the
        // capsule — recreate the capsule window
        // fresh above it (see raiseAboveTaskbar).
        const val ACTION_RAISE =
            "com.walhsys.foldduo.action.CAPSULE_RAISE"
        /** Raise the capsule above a just-added
         *  taskbar window. No-op unless the capsule
         *  overlay is enabled and permitted. */
        fun raiseNow(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val prefs = PrefsStore.get(context)
            if (!capsuleRaiseNeeded(true,
                    prefs.islandOverlay, prefs.islandOn))
                return
            try {
                context.startService(
                    Intent(context, IslandOverlayService::class.java)
                        .setAction(ACTION_RAISE))
            } catch (e: Exception) { }
        }
        /** Immediate phase refresh on launcher start/stop.
         *  No-op (and no service start) unless the overlay
         *  is enabled and permitted. */
        fun refreshNow(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val prefs = PrefsStore.get(context)
            if (!prefs.islandOverlay || !prefs.islandOn) return
            try {
                context.startService(
                    Intent(context, IslandOverlayService::class.java)
                        .setAction(ACTION_REFRESH))
            } catch (e: Exception) { }
        }
        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            try {
                context.startForegroundService(
                    Intent(context, IslandOverlayService::class.java))
            } catch (e: Exception) { }
        }
        fun stop(context: Context) {
            try { context.stopService(Intent(context, IslandOverlayService::class.java)) }
            catch (e: Exception) { }
        }
    }
}

/** v38 edge pancake: the squashed capsule resting on the
 *  screen edge over other apps. Visual sliver is 10dp wide
 *  (thinner than the screenshot mistake Barney liked) inside
 *  a 26dp tap strip; grip dots only, no app icon (v39) and
 *  no frame (v41) so it blends in like Samsung's sidebar
 *  handle. Tap springs the capsule back out; long-press
 *  dismisses the capsule only (notification stays). */
/** v45 (Barney: double animation, clearly — fix it
 *  everywhere, not just the Library): ONE Animatable
 *  progress drives the whole capsule<->pancake change
 *  in the launcher AND (v145, Barney's explicit
 *  instruction) identically in the overlay — the
 *  v144 overlay-only one-progress axis that replaced
 *  this over other apps is removed. The old
 *  AnimatedContent crossfade + SizeTransform, stacked
 *  with SideIsland's appearing animation and state
 *  flips during a swipe, could play the squash twice.
 *  Here both visuals stay composed, a single tween
 *  interpolates width/height/scale/alpha together,
 *  and a mid-flight flip simply retargets the same
 *  Animatable from its current value — it can never
 *  restart or repeat. Expanded snaps progress to 0 so
 *  the inner expand/minimise morph is the only motion
 *  then. No springs (v40 vibration rule). */
@Composable
fun CapsulePancakeTransition(pancaked: Boolean,
                             islandLeft: Boolean,
                             expanded: Boolean,
                             miniWidthDp: Float = 92f,
                             onSummon: () -> Unit,
                             onSquashStart: () -> Unit = {},
                             // v145: squash completed —
                             // overlay shrinks its fixed
                             // window once, in this beat.
                             // Home passes nothing.
                             onSettled: () -> Unit = {},
                             capsule: @Composable (
                                 showExpanded: Boolean,
                                 onMorphRunning:
                                     (Boolean) -> Unit)
                                 -> Unit) {
    val progress = remember {
        Animatable(if (pancaked) 1f else 0f) }
    val animatorScale = rememberAnimatorDurationScale()
    val density = androidx.compose.ui.platform
        .LocalDensity.current.density
    // v143: exactly one morph driver at a time.
    // The inner expanded<->mini morph reports
    // itself through onMorphRunning; the pancake
    // squash below never runs while it does, and
    // the content handed to the capsule is frozen
    // expanded through a direct expanded->pancake
    // squash (previously mode flipped minimised
    // in the same beat, so the inner crossfade
    // morph AND the squash ran together —
    // duplicate pill/icons). wasExpanded is the
    // last settled expanded reading; it clears
    // once the pancake has fully settled, so a
    // later summon unsquashes the minimised pill,
    // never the cards.
    var morphRunning by remember {
        mutableStateOf(false) }
    var wasExpanded by remember {
        mutableStateOf(expanded && !pancaked) }
    val p = progress.value
    androidx.compose.runtime.SideEffect {
        if (!pancaked && p < 0.01f)
            wasExpanded = expanded
        if (p > 0.99f) wasExpanded = false
    }
    // Expand is also sequenced after an unsquash:
    // content stays minimised until progress
    // settles, then the inner morph runs alone.
    val showExpanded = when {
        pancaked -> wasExpanded
        expanded -> p < 0.01f
        else -> false }
    // v141/v143: ONE progress, every path
    // retargets it from its current value. A
    // refresh/raise/calibration recomposition
    // with the same target never restarts it
    // (lastTarget guard), and a squash that
    // interrupts the inner morph waits for that
    // morph to finish, then starts (onSquashStart
    // re-arms the overlay window hold from the
    // real start). Summon/unsquash is immediate.
    var lastTarget by remember {
        mutableStateOf(if (pancaked) 1f else 0f) }
    LaunchedEffect(pancaked, expanded, morphRunning) {
        val target =
            if (pancaked && !expanded) 1f else 0f
        if (target == 1f && morphRunning)
            return@LaunchedEffect
        if (target == lastTarget &&
            (progress.isRunning ||
                progress.value == target))
            return@LaunchedEffect
        val sequenced = target == 1f &&
            progress.value < 0.01f
        lastTarget = target
        if (sequenced) onSquashStart()
        progress.animateTo(target,
            tween(a11yAnimationDurationMs(300, animatorScale),
                easing = FastOutSlowInEasing))
        if (progress.value == target) onSettled()
    }
    // v128/v143: container keeps expanded geometry
    // for the whole inner morph / squash, derived
    // from the drivers themselves — no 320ms
    // timer flipping width/height as a second
    // settle step after the 260ms morph. It
    // releases in the same frame the morph ends
    // (morphRunning falling edge), anchored at
    // the settled corner, so nothing moves.
    val containerExpanded = expanded || morphRunning ||
        (wasExpanded && (pancaked || p > 0.01f))
    // v105: expanded width must fit dock-rail margin
    // (92) + card max (340) or the dock-clear card
    // gets squeezed by this box (was 380).
    // v112: pancake rest width = the full 36dp
    // touch strip, so EdgePancake is entirely
    // inside this box's hit bounds (at 26dp it
    // overflowed 10dp and Compose hit-testing
    // could miss the overflow part). Visual
    // sliver unchanged (edge-aligned).
    // v141: width interpolates with the same
    // progress from whichever geometry the morph
    // starts in — expanded container (direct
    // expanded->pancake retract) or minimised
    // container — edge-anchored throughout.
    val widthDp = if (containerExpanded)
        CAPSULE_EXPANDED_CONTAINER_WIDTH_DP +
            (36f - CAPSULE_EXPANDED_CONTAINER_WIDTH_DP) * p
        else miniWidthDp + (36f - miniWidthDp) * p
    Box(Modifier.width(widthDp.dp)
            .then(if (containerExpanded) Modifier
                  else Modifier.height((44f + (PANCAKE_TAP_HEIGHT_DP - 44f) * p).dp)),
        contentAlignment = if (islandLeft)
            Alignment.TopStart else Alignment.TopEnd) {
        // Capsule layer: squashes flat towards its edge.
        // v108: at pancake rest the invisible
        // (alpha 0) capsule layer is not composed
        // at all — its click targets sat over the
        // pancake strip and ate the summon tap.
        if (p < 0.99f) Box(Modifier.align(
                if (islandLeft) Alignment.TopStart
                else Alignment.TopEnd)
                .graphicsLayer {
                alpha = capsulePancakeOutAlpha(p)
                scaleX = capsulePancakeScaleX(p)
                transformOrigin = TransformOrigin(
                    if (islandLeft) 0f else 1f, 0.5f)
            }) { capsule(showExpanded) { running ->
                morphRunning = running } }
        // Pancake layer: same progress, opposite alpha —
        // one motion, not a second animation. On top
        // only while pancaked, so its tap strip summons
        // and the fading capsule cannot cover Sort or
        // swallow touches meant for the page.
        if (p > 0.01f) Box(Modifier.align(
                if (islandLeft) Alignment.TopStart
                else Alignment.TopEnd)
                .graphicsLayer {
                alpha = capsulePancakeInAlpha(p)
                // v146 (Barney overlay video): NO
                // scaleX growth on the sliver. It
                // grew leftwards from the edge while
                // the capsule squashed rightwards,
                // then the window shrink landed it —
                // the pancake bounced back once
                // before settling. The sliver now
                // fades in at its final edge geometry
                // (same right edge as minimised and
                // expanded), one squash only.
                scaleX = 1f
                // v141: sliver centre on the bubble
                // centre at every progress (see
                // PANCAKE_CENTRE_OFFSET_DP) — no
                // vertical drift/jump, home or overlay.
                translationY = PANCAKE_CENTRE_OFFSET_DP *
                    density
                transformOrigin = TransformOrigin(
                    if (islandLeft) 0f else 1f, 0.5f)
            }) { EdgePancake(islandLeft, onSummon) }
    }
}

@Composable
fun EdgePancake(islandLeft: Boolean, onSummon: () -> Unit) {
    val theme = LocalDuoTheme.current
    val event = IslandState.selectedEvent()
    val pancakeChoice = PrefsStore.get(
        androidx.compose.ui.platform.LocalContext.current)
        .pancakeLongPress
    val density = androidx.compose.ui.platform
        .LocalDensity.current.density
    Box(Modifier.width(36.dp).height(PANCAKE_TAP_HEIGHT_DP.dp)
            // v136: pancake as a labelled button —
            // TalkBack double-tap summons (same as tap /
            // inward swipe); the long-press remap choice
            // is mirrored as a custom action, Off offers
            // neither, exactly like the gesture. The
            // pointer detector below stays the one touch
            // owner; semantics add no touch area.
            .a11yButton(
                label = tr("Live Capsule"),
                stateDescription = a11yJoinDescription(
                    listOf(tr("Minimised on the screen edge"),
                        event?.appLabel,
                        IslandState.events.value.size
                            .takeIf { it > 1 }?.let {
                                a11yCountDescription(it,
                                    tr("notification"),
                                    tr("notifications")) })),
                onClickLabel = tr("Show capsule"),
                customActions =
                    capsuleA11yActions(
                        CapsuleA11yState.Pancake,
                        pancakeLongPressChoice =
                            pancakeChoice)
                        .filter {
                            it != CapsuleA11yAction.Show }
                        .map { act ->
                            when (act) {
                                CapsuleA11yAction
                                    .DismissCapsule ->
                                    tr("Dismiss capsule") to {
                                        event?.let {
                                            IslandState.dismiss(
                                                it,
                                                undoable = true) }
                                        Unit }
                                else ->
                                    tr("Keep minimised") to {
                                        IslandState.mode.value =
                                            CapsuleMode.Minimised
                                        IslandState.userPancaked
                                            .value = true
                                        IslandState
                                            .overlayPancaked
                                            .value = true
                                        Unit }
                            } }) { onSummon() }
            // v110: ONE gesture owner (tap + inward
            // swipe + long-press). combinedClickable
            // plus a separate drag detector competed
            // and the pancake would not summon in
            // overlay at all (Barney video v109).
            .pointerInput(islandLeft, pancakeChoice) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    var dx = 0f; var dy = 0f
                    var fired = false
                    while (true) {
                        val ev = awaitPointerEvent()
                        val change = ev.changes
                            .firstOrNull { it.id == down.id }
                            ?: break
                        val delta = change.positionChange()
                        dx += delta.x; dy += delta.y
                        val act = pancakeGestureAction(
                            dx / density, dy / density,
                            change.uptimeMillis -
                                down.uptimeMillis,
                            islandLeft,
                            released = change.changedToUp(),
                            longPressChoice = pancakeChoice)
                        if (!fired &&
                            act == PancakeGesture.Summon) {
                            fired = true; onSummon() }
                        if (change.changedToUp()) {
                            if (!fired) when (act) {
                                PancakeGesture.Dismiss ->
                                    event?.let {
                                        IslandState.dismiss(it,
                                            undoable = true) }
                                PancakeGesture.Minimise -> {
                                    IslandState.mode.value =
                                        CapsuleMode.Minimised
                                    IslandState.userPancaked
                                        .value = true
                                    IslandState.overlayPancaked
                                        .value = true }
                                else -> { } }
                            break }
                        if (!change.pressed) break
                        change.consume()
                    }
                }
            },
        contentAlignment = if (islandLeft) Alignment.CenterStart
                           else Alignment.CenterEnd) {
        // v40 (Barney, screenshot 9048): like Samsung's
        // sidebar handle — translucent fill, grip dots
        // showing through. Size unchanged (10x56dp in the
        // 26x60dp tap strip: "size perfect").
        // v41 (Barney, screenshots 9051/9053): NO frame —
        // his sidebar handle has none either, so the
        // pancake blends in more. Fill + grip dots only.
        val handleShape = RoundedCornerShape(
            topStart = if (islandLeft) 0.dp else 8.dp,
            bottomStart = if (islandLeft) 0.dp else 8.dp,
            topEnd = if (islandLeft) 8.dp else 0.dp,
            bottomEnd = if (islandLeft) 8.dp else 0.dp)
        Box(Modifier.width(PANCAKE_WIDTH_DP.dp).height(PANCAKE_HEIGHT_DP.dp)
                .clip(handleShape)
                .background(pancakeFillColor(theme, isSystemInDarkTheme()).copy(alpha = PANCAKE_FILL_ALPHA)),
            contentAlignment = Alignment.Center) {
            // v39 (Barney): no app icon on the pancake —
            // just an indication it is there to be opened:
            // three grip dots down the sliver.
            androidx.compose.foundation.layout.Column(
                verticalArrangement =
                    androidx.compose.foundation.layout
                        .Arrangement.spacedBy(5.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                repeat(3) {
                    Box(Modifier.size(3.dp)
                        .clip(androidx.compose.foundation.shape
                            .CircleShape)
                        .background(pancakeGlyphColor(theme,
                                isSystemInDarkTheme())
                            .copy(alpha = PANCAKE_DOT_ALPHA)))
                }
            }
        }
    }
}

/** v135: Undo for pancake long-press dismiss.
 *  Capsule-only dismissal leaves the shade
 *  notification intact, so undo honestly restores
 *  the capsule entry. Shown for 8s in-launcher and
 *  over other apps; expiry clears itself. */
@Composable
fun PancakeUndoPill() {
    val until = IslandState.undoDismissUntilMs.value
    val event = IslandState.undoDismissEvent.value
    if (event == null) return
    LaunchedEffect(until) {
        val wait = until - System.currentTimeMillis()
        if (wait > 0) kotlinx.coroutines.delay(wait)
        if (IslandState.undoDismissUntilMs.value == until)
            IslandState.clearUndoDismiss()
    }
    if (System.currentTimeMillis() >= until) return
    val theme = LocalDuoTheme.current
    // v136: 48dp target around the same pill visual.
    Box(Modifier.heightIn(min = 48.dp)
            .clickable { IslandState.undoPancakeDismiss() }
            .a11yMergedButton(tr("Undo dismiss")) {
                IslandState.undoPancakeDismiss() },
        contentAlignment = Alignment.TopCenter) {
        Box(Modifier.clip(RoundedCornerShape(50))
                .background(theme.dockBg)
                .padding(horizontal = 16.dp, vertical = 10.dp)) {
            // Single line always: the overlay window is
            // sized for this label (undoPillWindowWidthDp)
            // and the launcher gives it the full width.
            Text(tr("Undo dismiss"), color = theme.onSheet,
                fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 1, softWrap = false,
                overflow = TextOverflow.Ellipsis)
        }
    }
}

/** v136: overlay window width (dp) that fits the Undo
 *  pill on ONE line: estimated 14sp semibold label
 *  width (conservative per-character factors, wide
 *  scripts double) + 32dp pill padding + 16dp edge
 *  margins + 8dp safety, font-scale aware, capped
 *  to the surface
 *  so it can never push off-screen. Pure/testable. */
fun undoPillWindowWidthDp(label: String, fontScale: Float,
                          screenWidthDp: Float): Int {
    val fs = fontScale.coerceIn(0.85f, 2f)
    var textDp = 0f
    for (ch in label) {
        textDp += when {
            ch == ' ' -> 4f
            ch in "iIlj.,'’|!" -> 4f
            ch in "mMwW" -> 12f
            ch.isUpperCase() -> 9.5f
            ch.code >= 0x1100 -> 14f // CJK/fullwidth scripts
            else -> 7.8f
        }
    }
    val needed = kotlin.math.ceil(textDp * fs + 56f).toInt()
    val cap = kotlin.math.floor(screenWidthDp)
        .toInt().coerceAtLeast(96)
    return needed.coerceIn(96, cap)
}

/** v136: overlay window height (dp) for bubble (56dp
 *  pill offset) + pill (48dp target, taller at large
 *  font) + 8dp breathing room. Pure/testable. */
fun undoPillWindowHeightDp(fontScale: Float): Int {
    val fs = fontScale.coerceIn(0.85f, 2f)
    val pill = maxOf(48, kotlin.math.ceil(20f * fs + 20f).toInt())
    return 56 + pill + 8
}
