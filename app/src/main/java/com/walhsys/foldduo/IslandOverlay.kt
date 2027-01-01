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
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.TypedValue
import android.view.Display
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
import androidx.compose.foundation.layout.requiredHeight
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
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
// v205 Step 5: CAPSULE_WINDOW_HOLD_MS +
// capsuleWindowHoldActive DELETED with the
// geometry stack (see the Step 5 note at
// the CapsuleWindowGeometry tombstone).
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

// v205 Step 5: capsuleWindowKind DELETED
// (a duplicate of capsuleWindowKindForPhase,
// Island.kt — the one derivation).

// v205 Step 5: THE GEOMETRY STACK IS BURIED
// here. CapsuleWindowGeometry and its driver
// functions (capsuleWindowGeometryInitial /
// Step / RearmHold), capsuleCalibrationAllowed,
// the window hold (above) and the duplicate
// phase mapper (above) are DELETED: none had
// a production caller — the v147-v151 window
// driver they modelled was replaced in
// stages (v163 exact-rect, v188 machine,
// v199 sheet) and the last reader was the
// test suite. Window geometry now has ONE
// path: CapsuleWindowApplier (MotionEngine)
// -> executeGeometry -> syncWindowParams.
// Do not reintroduce a second geometry
// driver beside it.

// v205 Step 5: capsuleOverlayWindowXPx +
// capsuleOverlayAnchorEdgePx DELETED (the
// v147 explicit-X placement; production has
// used gravity anchoring since v150 and the
// latched-edge capsuleExplicitXPx since
// v183 — these had no production caller).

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

/** v200: surface dims for the expanded stack's
 *  height cap — the PHYSICAL display's dp size
 *  when that read is available, else the
 *  service-metrics fallback. The v150 finding
 *  stands in this file: a service-context
 *  WindowManager's currentWindowMetrics can
 *  describe the larger inner surface while the
 *  capsule is on the cover, and v199 C left
 *  the cap reading exactly that source, so on
 *  the cover the cap exceeded the stack's
 *  natural height, the scroll never engaged
 *  and the physical screen clipped the stack
 *  (Barney's v199 video: the Boo(k) card cut
 *  mid-body at the display's bottom edge).
 *  The cap is the one consumer that must
 *  describe the panel actually in use; window
 *  sizing stays on the gravity/latch path.
 *  Pure. */
fun capsulePhysicalSurfaceDp(physicalWidthDp: Int,
                             physicalHeightDp: Int,
                             fallbackWidthDp: Int,
                             fallbackHeightDp: Int):
        Pair<Int, Int> =
    if (physicalWidthDp > 0 && physicalHeightDp > 0)
        physicalWidthDp to physicalHeightDp
    else fallbackWidthDp to fallbackHeightDp

/** v203 (divergence audit Q3): v202 Item G's
 *  capsuleMeasuredStackGeometry is DELETED.
 *  It fed the expanded stack's height cap
 *  the sheet ROOT's measured height — the
 *  latched window's height — in place of the
 *  display in use. The latch can exceed the
 *  display (it keeps its previous value
 *  across surface changes), so the cap
 *  inflated, the column counted as fitting,
 *  its scroll never enabled and the bottom
 *  (For now) cards sat off-screen — Barney's
 *  17:20 screenshot. The cap is fed the
 *  host pair again (physicalSurfaceDp +
 *  recorded anchor, the v200 inputs), in
 *  CapsuleRoot, on both surfaces. Do not
 *  reintroduce a window-measured cap input:
 *  for anchoring an oversized window is
 *  harmless, for a height cap it is the
 *  fault. */

// v205 Step 5: capsuleOverlayRootOffsetXPx
// DELETED (v150 gravity anchoring superseded
// it in production; no caller remained).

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

/** v215 (capsule anchor trace,
 *  audits/capsule-v215-anchor-representation-
 *  trace-2026-12-26.md): THE standing windows'
 *  one anchor form — gravity placement at the
 *  dock edge (TOP|dock-side, x = 0), the v150
 *  anchoring every non-landing beat already
 *  used. CONVICTION (Barney's 19:38 witness
 *  log): the landing beat wrote the standing
 *  Mini in the OTHER representation exactRect-
 *  Params also produces — gravity TOP|LEFT
 *  (51) with an explicit X from the one-beat
 *  measured edge — while refresh/sync beats
 *  derived gravity 53 / x = 0 for the same
 *  window. Two representations for one window,
 *  chosen by which edge source happened to be
 *  available on that beat, and the flipped
 *  form then persisted through ordinary use
 *  (a force-stop reset it): the capsule ended
 *  up wherever the last representation said,
 *  not at the anchor. The standing windows
 *  now take THIS form on every beat — birth,
 *  landing, small handoff, sync, show — from
 *  the one derivation (standingWindowParams),
 *  so a beat can never leave the window in a
 *  form the next beat reinterprets, and a
 *  window left in the explicit-X form (an
 *  older build, a disturbed episode) is
 *  corrected by the next standing sync,
 *  whose derived want differs from it in
 *  gravity and x. The sheet and touch-proxy
 *  paths keep exactRectParams untouched,
 *  measured-edge pinning included. Pure. */
data class CapsuleAnchorForm(
    val gravity: Int, val x: Int)

fun capsuleStandingAnchorForm(
        islandLeft: Boolean): CapsuleAnchorForm =
    CapsuleAnchorForm(
        capsuleOverlayGravity(islandLeft), 0)

fun capsuleAnchorFormIsCanonical(
        gravity: Int, x: Int,
        islandLeft: Boolean): Boolean =
    capsuleStandingAnchorForm(islandLeft) ==
        CapsuleAnchorForm(gravity, x)

/** v226 S2-capsule (taskbar-pancake travel
 *  trace, audits/launcher-v225-taskbar-
 *  pancake-travel-trace-2026-12-28.md;
 *  convicted on device 28 Dec 15:11): whether
 *  a taskbar raise must hand presentation
 *  BACK to the standing window after its
 *  set rebuild. The rebuild (v213's shape)
 *  flips presentation of the small kinds to
 *  the sheet window, whose placement is the
 *  latch-derived explicit-X form — the
 *  filmed travel: born under gravity 51 at
 *  the stale latch's X (2262, 92px inward of
 *  the canonical 2354) and held there for
 *  the whole over-apps span. When the
 *  standing window was the presenter of a
 *  small kind before the raise, the raise
 *  restores it (it presents in the canonical
 *  gravity form on every beat), so the
 *  rebuild keeps only its z-order purpose.
 *  Any other state (sheet presenting, an
 *  Expanded or Hidden applied kind) takes
 *  the raise's ordinary paths untouched.
 *  Pure. */
fun capsuleRaiseRestoresStanding(
        standingPresentsBefore: Boolean,
        appliedKind: CapsuleWindowKind):
        Boolean =
    standingPresentsBefore &&
        (appliedKind ==
            CapsuleWindowKind.Mini ||
         appliedKind ==
            CapsuleWindowKind.Pancake)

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

// v205 Step 5: capsuleTouchableRectDp
// DELETED (the v151 reflective touchable-
// region model; the window itself has been
// the exact rect since v163 — no caller).

// v205 Step 5: capsuleRegionFieldName
// DELETED with the reflective-region model
// it served (no production caller).

// v205 Step 5: capsuleFallbackWindowDimsDp
// DELETED (the v152 fallback sizing for the
// reflective-region model — no caller).


/** v158 (Barney 24 Dec 00:24, PRIORITY: overlay
 *  still reaches middle of screen blocking taps):
 *  the fixed full-display window + reflective
 *  touchable region is NOT honoured on his
 *  Android 17 Samsung (callback fires, system
 *  still delivers middle taps to the window).
 *  Clean rework: the WINDOW ITSELF is exactly
 *  the visible capsule in every settled state,
 *  so pass-through needs no hidden API at all:
 *  hidden 1x1 NOT_TOUCHABLE; pancake 36x72 at
 *  the anchor; minimised pill width x 60 at the
 *  anchor (Undo widens/heightens only while its
 *  pill is visible); expanded container width x
 *  the home max-cap card height at the anchor
 *  (v189: always the cap — the measured-height
 *  loop that used to feed this is deleted).
 *  During a morph the machine's applied (larger)
 *  geometry holds and the one shrink lands at
 *  settle.
 *
 *  v160 ROOT CAUSE + REWORK (Barney video:
 *  expanded glitch + minimal->pancake retract
 *  glitch returned): v158 left THREE geometry
 *  drivers changing at different beats around
 *  the home-identical morph — (1) per-state
 *  window width placed by dock-edge GRAVITY,
 *  whose Samsung edge inset is width-dependent
 *  (v150/v151), so every settle shrink moved
 *  the dock edge; (2) internal top padding
 *  flipping anchor<->0 for Expanded while
 *  window Y flipped 0<->anchor, synchronised
 *  only by hope with the async WindowManager
 *  resize — one frame of either mismatch jumps
 *  the pill by the whole anchor; (3) window
 *  alpha flipping with expanded. The morph
 *  itself was never the bug. Rework, one
 *  geometry scheme for every state, owned by
 *  the machine's applied state alone: window
 *  Y = anchor and internal top padding = 0 in
 *  EVERY state (nothing flips); dock edge is
 *  an explicit X (see capsuleWindowXPx) so
 *  width changes grow/shrink inward only and
 *  the edge coordinate cannot move; alpha is
 *  constant. Touch bounds are byte-identical
 *  to v158 (same widths/heights at the same
 *  anchor; expanded height is the card alone
 *  because the anchor moved from internal
 *  padding into window Y). Returns
 *  (widthDp, heightDp, yDp). Pure. */
fun capsuleExactWindowDimsDp(
        kind: CapsuleWindowKind,
        anchorTopDp: Float,
        miniWidthDp: Float,
        expandedWidthDp: Float,
        expandedCardHeightDp: Float,
        expandedMaxCardHeightDp: Float,
        undoWidthDp: Float,
        undoHeightDp: Float,
        surfaceWidthDp: Float,
        surfaceHeightDp: Float):
        Triple<Float, Float, Float> {
    val sw = maxOf(surfaceWidthDp, 1f)
    val sh = maxOf(surfaceHeightDp, 1f)
    val anchor = anchorTopDp.coerceIn(0f, sh)
    // v162: window top sits CAPSULE_OVERLAY_TOP_
    // SLACK_DP above the anchor in EVERY state and
    // the internal top padding is that same
    // constant, so the capsule content rests at
    // the identical physical pixels as home while
    // its shadow (10dp elevation) and the pancake
    // strip (translated -14dp, PANCAKE_CENTRE_
    // OFFSET_DP) render INSIDE the window instead
    // of being chopped at its top edge — the
    // expanded card sat flush at the window top
    // in v158-v161, shadow clipped flat. The
    // slack strip is the capsule's own shadow
    // area; widths and the anchor line are the
    // v158 exact bounds, middle taps still pass.
    val y = (anchor - CAPSULE_OVERLAY_TOP_SLACK_DP)
        .coerceAtLeast(0f)
    val room = maxOf(sh - y, 1f)
    return when (kind) {
        CapsuleWindowKind.Hidden ->
            Triple(1f, 1f, 0f)
        CapsuleWindowKind.Pancake -> Triple(
            36f.coerceAtMost(sw),
            maxOf(72f,
                CAPSULE_OVERLAY_TOP_SLACK_DP +
                    undoHeightDp).coerceAtMost(room),
            y)
        CapsuleWindowKind.Mini -> Triple(
            maxOf(miniWidthDp, undoWidthDp)
                .coerceIn(1f, sw),
            maxOf(CAPSULE_OVERLAY_TOP_SLACK_DP + 60f,
                CAPSULE_OVERLAY_TOP_SLACK_DP +
                    undoHeightDp).coerceAtMost(room),
            y)
        CapsuleWindowKind.Expanded -> {
            val card = if (expandedCardHeightDp > 0f)
                expandedCardHeightDp
            else expandedMaxCardHeightDp
            Triple(
                expandedWidthDp.coerceIn(1f, sw),
                (CAPSULE_OVERLAY_TOP_SLACK_DP + card +
                    CAPSULE_OVERLAY_BOTTOM_SLACK_DP)
                    .coerceIn(1f, room),
                y)
        }
    }
}

/** v162: shadow/strip slack above the anchor,
 *  inside the window in every state (see
 *  capsuleExactWindowDimsDp). Equals the pancake
 *  centre offset magnitude, so the full 72dp
 *  pancake strip is inside its window too. */
const val CAPSULE_OVERLAY_TOP_SLACK_DP = 14f

/** v162: expanded card bottom shadow slack, so
 *  the card's 10dp elevation shadow is not
 *  clipped at the window's bottom edge either. */
const val CAPSULE_OVERLAY_BOTTOM_SLACK_DP = 10f

/** v160 pure: explicit window X for a FIXED
 *  dock edge. Gravity dock-edge placement made
 *  the edge inset width-dependent on Samsung
 *  (v150/v151), so v158's per-state widths
 *  moved the edge at every settle shrink — the
 *  returned retract glitch. With gravity
 *  TOP|LEFT + LAYOUT_IN_SCREEN|NO_LIMITS the
 *  X is a physical coordinate: left dock pins
 *  x=0, right dock pins x = dockEdgePx -
 *  widthPx, so the dock edge coordinate is
 *  identical at every width/progress and the
 *  window only ever grows/shrinks inward.
 *  dockEdgePx is latched once per surface from
 *  the attached window's own display (never
 *  maximumWindowMetrics, never a per-frame
 *  reading); until latched (first frame /
 *  fold-rotate beat) the caller keeps gravity
 *  placement, exactly the pre-v160 behaviour. */
fun capsuleWindowXPx(islandLeft: Boolean,
                     displayWidthPx: Int,
                     widthPx: Int): Int =
    if (islandLeft) 0
    else (displayWidthPx - widthPx).coerceAtLeast(0)

// v205 Step 5: capsuleFixedRootWidthDp
// DELETED (the v181 fixed-strip root width;
// the root has filled the exact window since
// v186 — no production caller).

// v205 Step 5: capsuleFixedRootOffsetDp
// DELETED with the fixed-strip root it
// offset (no production caller).

/** v183 (Barney: v182 overlay STILL missing):
 *  v181/v182 common delta vs visible+solid
 *  v180 was the fixed-strip root (requiredWidth
 *  359dp inside a 36dp exact window) + growth
 *  gate. Both removed: root fills the exact
 *  window exactly as v180 (visible by
 *  construction), growth gate only while the
 *  overlay is already visible. Animation edge
 *  shift is fixed by latching the dock edge
 *  from the window's REAL on-screen location
 *  (getLocationOnScreen after gravity placed
 *  it on the actual display) - never a
 *  display-width reading (v181 off-screen).
 *  Explicit X then pins that measured edge at
 *  every width, so settle shrink cannot move
 *  it. Pure. */
fun capsuleLatchedDockEdgePx(locationXPx: Int,
                             widthPx: Int,
                             islandLeft: Boolean): Int =
    if (islandLeft) locationXPx
    else locationXPx + widthPx
fun capsuleExplicitXPx(latchedEdgePx: Int,
                       widthPx: Int,
                       islandLeft: Boolean): Int =
    if (islandLeft) latchedEdgePx
    else (latchedEdgePx - widthPx).coerceAtLeast(0)

/** v207 S2 (capsule-flying-bounce trace §1.3):
 *  whether a layout may WRITE the dock-edge
 *  latch. Pre-v207 the layout listener latched
 *  whatever getLocationOnScreen returned on
 *  EVERY layout of a real-size window — no
 *  transition guard at all — so during a fold /
 *  rotate transition a transient placement (the
 *  system parking the window at the left while
 *  the surface flips) latched as the measured
 *  dock edge, explicit-X mode then pinned the
 *  pancake to that wrong edge, and the latch
 *  was self-confirming (the window really was
 *  there, so later layouts re-latched the same
 *  wrong edge) until a configuration callback
 *  or a hide/crossing cycle broke the loop —
 *  the §54 log's ~2s left-edge parking.
 *  Acceptance now requires a settled witness:
 *  a real-size window, a presented kind (never
 *  Hidden), dims latched for the CURRENT
 *  surface, a fold-posture epoch that has not
 *  advanced since the previous layout reading,
 *  a dock-side reading that agrees with the
 *  previous layout's, and a measured rect that
 *  lies fully on the current surface. A
 *  rejected write changes nothing: the latch
 *  keeps its prior value (or stays cleared
 *  after a configuration change, and
 *  exactRectParams keeps gravity placement —
 *  the v150-proven fallback — until a settled
 *  layout accepts a fresh edge). Pure.
 *  v226 S2-capsule: a layout may write the
 *  latch only while the SHEET window is the
 *  presenter (sheetPresents). The latch is
 *  the sheet window's own measured edge, for
 *  the sheet window's explicit-X placements;
 *  a layout of the sheet window while it is
 *  NOT presenting (it sits GONE behind the
 *  standing window, e.g. at a raise rebuild's
 *  birth placement) must never rewrite it —
 *  that is the travelled-position rewrite the
 *  taskbar-pancake travel trace convicted
 *  (the rebuilt sheet, born at the stale
 *  latch's explicit X, re-latched its own
 *  travelled spot). */
fun capsuleDockEdgeLatchAccepted(
        widthPx: Int,
        appliedKind: CapsuleWindowKind,
        dimsStale: Boolean,
        postureEpochChanged: Boolean,
        islandLeftStable: Boolean,
        locationXPx: Int,
        viewWidthPx: Int,
        surfaceWidthPx: Int,
        sheetPresents: Boolean): Boolean {
    if (widthPx <= 1) return false
    if (!sheetPresents) return false
    if (appliedKind ==
            CapsuleWindowKind.Hidden) return false
    if (dimsStale) return false
    if (postureEpochChanged) return false
    if (!islandLeftStable) return false
    if (surfaceWidthPx <= 0) return false
    if (locationXPx < 0) return false
    if (locationXPx + viewWidthPx >
            surfaceWidthPx) return false
    return true
}

/** v160/v162 pure: the one top padding every
 *  overlay state uses — constant in every state,
 *  paired with window Y = anchor - slack, so
 *  content rests on the anchor line and there
 *  is no pair left to desynchronise. */
const val CAPSULE_OVERLAY_TOP_PADDING_DP =
    CAPSULE_OVERLAY_TOP_SLACK_DP

/** v153 alpha-encodes-expanded is REMOVED in
 *  v160: it existed only to force the reflective
 *  touchable region's insets dispatch, which
 *  v158 deleted from the touch path. A params
 *  flip on every expand/minimise is one more
 *  driver around the morph for no benefit —
 *  window alpha is now constant 1f.
 *  v167 (Barney: overlay still too transparent):
 *  that constant is now the named contract for
 *  BOTH overlay windows, with blur/dim pinned to
 *  zero and syncWindowParams copying/comparing
 *  alpha+blur+dim+format, so no stale params from
 *  an earlier window can reintroduce translucency
 *  over the opaque capsule card. The window
 *  format stays TRANSLUCENT only so the area
 *  AROUND the capsule remains see-through; the
 *  capsule surface itself is alpha 1 (v166). Pure. */
const val CAPSULE_OVERLAY_WINDOW_ALPHA = 1f
const val CAPSULE_OVERLAY_BLUR_BEHIND_RADIUS = 0
const val CAPSULE_OVERLAY_DIM_AMOUNT = 0f
// v205 Step 5: CAPSULE_VISUAL_WINDOW_WIDTH_DP
// + capsuleVisualWindowWidthPx DELETED (the
// v174 fixed-strip window width; superseded
// by the exact rect in v180 — no caller).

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

/** v163 (Barney: expanded chopped +
 *  minimal->pancake retract glitch STILL, perfect
 *  until v157, v158 touch fix broke it): the two
 *  proven halves, combined, nothing else.
 *  (1) VISUAL window = v151-v157 fixed
 *  full-display window: CapsuleRoot drawn inside
 *  exactly like home (fillMaxSize/fillMaxWidth,
 *  dock-edge alignment, anchor top padding),
 *  size/gravity NEVER change with capsule state,
 *  so no resize/clip/inset step can land under
 *  the morph/squash — the v158-v162 exact-window
 *  scheme resized the visual window around every
 *  transition and chopped the expanded card and
 *  the retract, however carefully sequenced.
 *  (2) TOUCH = v158 exact capsule rect, by
 *  construction, no hidden API: the visual
 *  window is FLAG_NOT_TOUCHABLE in every state
 *  (the reflective touchable region v151-v157
 *  was NOT honoured on Barney's Samsung — middle
 *  taps blocked — so it is not used at all), and
 *  a separate transparent touch-proxy window of
 *  exactly the visible capsule rect (v162 exact
 *  dims, machine applied geometry so it covers
 *  the morph) receives capsule taps and forwards
 *  them into the visual CapsuleRoot at the same
 *  physical pixels. Every tap outside that rect
 *  reaches the app underneath; while expanded
 *  it also arrives at the proxy as
 *  ACTION_OUTSIDE (FLAG_WATCH_OUTSIDE_TOUCH) and
 *  retracts. The proxy is invisible, so its
 *  settle shrink can never be seen. Pure. */
fun capsuleVisualWindowFlags(replying: Boolean): Int {
    // v180 ROOT CAUSE (regression diff v153 vs
    // v163+): Android caps a FLAG_NOT_TOUCHABLE
    // TYPE_APPLICATION_OVERLAY window's drawn
    // alpha at the maximum obscuring opacity
    // for touch (0.8) regardless of the alpha
    // requested - Barney's v179 screenshot
    // measures exactly 0.80 bleed with the v179
    // label proving the solid build rendered.
    // v153's expanded window was TOUCHABLE, so
    // it rendered solid; v163 split the visual
    // window to NOT_TOUCHABLE and every solid
    // fill since was capped at 0.8 by the
    // platform. Restore v153: visual window
    // touchable (exact capsule rect, below),
    // proxy above it forwards capsule taps,
    // outside taps pass + ACTION_OUTSIDE.
    var flags = WindowManager.LayoutParams
        .FLAG_WATCH_OUTSIDE_TOUCH or
        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
    if (!replying) flags = flags or
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
    // v172: blur/dim explicitly OFF, never inherited.
    return fullDisplayOverlayFlags(flags) and
        WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv() and
        WindowManager.LayoutParams.FLAG_DIM_BEHIND.inv() or
        WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
}

/** v163: touch-proxy flags. Touchable only in
 *  the exact capsule rect; never focusable (the
 *  visual window takes focus for reply typing);
 *  watches outside touches so an expanded tap
 *  anywhere else retracts while still reaching
 *  the app underneath. Hidden = NOT_TOUCHABLE
 *  1x1. Pure. */
fun capsuleTouchProxyFlags(phase: Int): Int {
    var flags = WindowManager.LayoutParams
        .FLAG_NOT_TOUCH_MODAL or
        WindowManager.LayoutParams
            .FLAG_WATCH_OUTSIDE_TOUCH or
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
    if (phase == 0) flags = flags or
        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
    return fullDisplayOverlayFlags(flags) and
        WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv() and
        WindowManager.LayoutParams.FLAG_DIM_BEHIND.inv() or
        WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
}

/** v163: forward offset px — a touch at
 *  proxy-local (x, y) is the same physical pixel
 *  at visual-local (x + dx, y + dy), from both
 *  windows' real on-screen locations (never a
 *  display-width reading: a stale metrics width
 *  put the capsule off-screen in v147/v149).
 *  Pure. */
fun capsuleForwardOffsetPx(proxyLocX: Int,
                           proxyLocY: Int,
                           visualLocX: Int,
                           visualLocY: Int):
        Pair<Int, Int> =
    (proxyLocX - visualLocX) to
        (proxyLocY - visualLocY)

/** v163: the visual window size is the fixed
 *  full-display latch in EVERY capsule state —
 *  expanded, minimised, pancake, hidden — so
 *  state changes resize nothing visual. Pure
 *  (delegates to the v151 latch maths). */
fun capsuleVisualWindowSizePx(currentWidthPx: Int,
                              currentHeightPx: Int,
                              latchedWidthPx: Int,
                              latchedHeightPx: Int,
                              surfaceChanged: Boolean):
        Pair<Int, Int> =
    capsuleFixedWindowSizePx(currentWidthPx,
        currentHeightPx, latchedWidthPx,
        latchedHeightPx, surfaceChanged)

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
    // v163: transparent exact-capsule touch proxy
    // above the NOT_TOUCHABLE full-display visual
    // window (see capsuleVisualWindowFlags).
    private var touchRoot: View? = null
    private var lastAnchorPx = -1
    // Forward offset cached per gesture (DOWN..UP)
    // so a proxy settle-shrink mid-gesture cannot
    // shift the forwarded stream.
    private var forwardDx = 0
    private var forwardDy = 0
    // v147 M3: wakeups only (dwell ask, refresh
    // post). No timer owns a transition — the
    // CapsuleMotionMachine below decides every
    // state/dwell/shrink; stale epochs no-op.
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Main)
    private var dwellWakeup: Job? = null
    private var dwellWakeupToken = -1L
    // v205 Step 1: THE one representation of
    // IslandState.mode in this host — the window
    // TARGET kind, derived from the mode by the
    // pure derivation in Island.kt and written
    // only by the driver funnel. Pre-v205 this
    // host kept three stored shadows of the mode
    // (the phase int and two composition
    // mirrors); the mirrors are deleted and the
    // phase int survives only as this computed
    // reading for the consumers that still take
    // an Int — computed on the spot, never
    // stored, so it cannot drift.
    private var overlayTarget by mutableStateOf(
        CapsuleWindowKind.Hidden)
    private val overlayPhase: Int
        get() = capsuleKindLegacyPhase(overlayTarget)
    private var wasLauncherForeground = false
    // v43: while the pancake AnimatedContent is the one
    // animation, SideIsland's appearing scale/fade is
    // suppressed (it replayed on top = animation 2x).
    private var suppressAppear by mutableStateOf(false)
    // v205 Step 3: the motion machine is
    // DELETED. Its dwell half lives here now
    // as the arbiter; a real target change
    // invalidates its tokens from applyTarget,
    // as the machine's goTo once did.
    private val dwellArbiter = CapsuleDwellArbiter()
    private var pendingRaise = false
    // v205 Step 0: the morph running-edge
    // bookkeeping moved INTO the surface
    // (CapsuleSurface derives the Morph settle
    // from the falling edge); the service only
    // consumes onDriverSettled.
    // v205 Step 2: THE window applier — the
    // only path from this host to window
    // geometry (see CapsuleWindowApplier,
    // MotionEngine.kt). The v203 landing gate
    // lives inside it now (promoted to the
    // applier's defining shrink rule); the
    // service's own gate field is deleted.
    private val windowApplier = CapsuleWindowApplier()
    // v207 S1: the latch the last executed
    // applier command carried — the executor's
    // memory for capsuleGeometryNeedsRebuild.
    // Every applier command reaches the window
    // through executeGeometry, so this tracks
    // the applier's previously applied latch
    // exactly; window births do not change it
    // (a birth changes the window carrying the
    // geometry, never the geometry).
    private var lastExecutedKey:
        CapsuleGeometryKey? = null
    // v209 (S1, capsule-expand-jump trace
    // §2.4/§6): THE published mini plan — the
    // one derivation per beat (deriveMiniPlan,
    // published by geometryKey inside
    // applyTarget) that every overlay consumer
    // reads: the geometry latch, the params
    // builders, the gesture exclusion and the
    // composition (through CapsuleSurface's
    // hostMiniPlan). Pre-v209 each of those
    // re-derived the width from live state at
    // its own instant and the composition
    // derived it a third time inside
    // SideIsland; a badge flap between two
    // readings was the expansion jump. A plain
    // field, main-thread confined like the
    // rest of the host's beat state: beats
    // publish, consumers read the last
    // published value, and the composition
    // re-reads it on the recompositions the
    // same state changes already drive.
    // v210 (S1): the publication is the pure
    // CapsuleMiniPlanPublication core
    // (Island.kt) — the host delegates, so
    // the executing tests drive the same
    // publish/consume timing the host runs.
    private val miniPlanPublication =
        CapsuleMiniPlanPublication()
    // v210 (S3): the shown keys the last
    // derive witness line carried — the
    // content-only firing condition in
    // executeGeometry compares against it,
    // so a same-width content swap still
    // leaves its line. Witness bookkeeping
    // only.
    private var lastDeriveWitnessKeys:
        List<String>? = null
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
    // v189 (Barney video, frame-proven): the
    // measured-height feedback loop is DELETED.
    // v184-v188 sized the expanded window from
    // measuredExpandedCardDp, a scalar fed by the
    // wrapper's onSizeChanged — but the wrapper's
    // scrollable column measures at most the
    // CURRENT window height, so the measurement
    // was window-constrained, and each deferred
    // consumption (setPhase/settle, arriving at
    // the ~1s notification-refresh cadence)
    // re-derived the window as slack + measured
    // + slack, ratcheting it ~10dp per beat. On
    // device the expanded card was clipped to
    // its header and revealed line-by-line over
    // ~11s (header -> title -> reason -> Why
    // this?) — the staged reveal in his video.
    // Home has no such loop: full-surface root,
    // natural measure, one clipped morph. The
    // overlay expanded window now takes the SAME
    // height home caps its column at
    // (capsuleExpandedMaxHeightDp + slacks) at
    // every expanded beat; the column self-caps
    // and scrolls internally on overflow (M15),
    // so content renders at natural height from
    // the first morph frame and the window never
    // resizes during an expanded episode.
    // (measuredExpandedCardDp /
    // pendingMeasuredCardDp fields are gone.)
    // v162: NO dock-edge latch and NO gravity
    // placement. X is explicit TOP|LEFT physical
    // coordinates from the current window metrics
    // (the same bounds the anchor/surface already
    // read) in every state from frame one, so the
    // width-dependent Samsung gravity inset that
    // moved the dock edge at every settle shrink
    // (v150/v151, back in v158-v161 whenever the
    // latch had not landed) cannot occur.
    // v188 (M3 audit §7.1): visual state is a
    // direct read of the machine state, flipped
    // in the same setPhase beat as the window
    // sync — there is NO pending/deferred flip
    // any more. The v181-v187 growth gate (layout
    // listener + 180ms postDelayed fallback,
    // pendingVisual* fields, a local token outside
    // the machine epoch) made opening a three-beat
    // sequence home never has; it is deleted, and
    // the machine epoch is the only token in this
    // host.
    // v205 Step 1: the two composition mirrors
    // that lived here are DELETED — the
    // composition reads overlayTarget directly
    // (its Expanded kind is the old expanded
    // mirror; its Pancake kind is the old
    // phase-2 reading). One representation.
    // v199 A: the composition-side sheet flag
    // (see syncSheetActive) — the root's top
    // padding keys off it, flipping in the same
    // beat as the window geometry it mirrors.
    private var sheetActive by mutableStateOf(false)
    // v183: dock edge latched from the visual
    // window's real on-screen location.
    private var latchedDockEdgePx = -1
    private var latchedIslandLeft: Boolean? = null
    // v207 S2: the previous layout reading's
    // fold-posture epoch and dock side — the
    // latch acceptance core's stability
    // witnesses (a first reading has nothing to
    // contradict it: -1 / null read as stable).
    // Updated on every layout of the visual
    // view, accepted or not, so a transition's
    // first layout is rejected on the changed
    // witness and a settled one can accept.
    private var latchSeenPostureEpoch = -1
    private var latchSeenIslandLeft: Boolean? =
        null
    // v188: the old animation-running guard
    // fields (morphRunningNow/squashRunningNow)
    // existed only for the deleted onSizeChanged
    // immediate-apply branch; nothing resizes or
    // measures mid-morph any more, so they are
    // gone with it.
    // v212 C2: the present-before-remove state
    // for the Expanded -> Mini journey. The
    // pure core owns the ordering (removal
    // issued exactly once — by the presented
    // signal, or by a flush on a superseding
    // beat); these fields own the views: the
    // old sheet pair whose removal is deferred,
    // and the new window whose branch report
    // is the presented signal. Null outside
    // the deferral's few frames.
    private val presentBeforeRemove =
        CapsulePresentBeforeRemove()
    private var pendingRemovalView:
        ComposeView? = null
    private var pendingRemovalTouch: View? =
        null
    private var pendingPresentedView: View? =
        null
    // v212 (a): the one-beat measured dock
    // edge for the Expanded -> Mini journey.
    // executeGeometry measures the outgoing
    // SHEET window's own on-screen dock edge
    // (getLocationOnScreen + width — the
    // reading v183 trusted) in the landing
    // beat and arms this override;
    // exactRectParams consumes it for that
    // command's derivation (the C2 birth and
    // the in-place fallback alike) in place
    // of the dock-edge latch, whose six
    // acceptance witnesses may never have
    // written on a given device (the v211
    // log proved the gravity branch firing
    // at landing: @0,132 gravity 53 — and
    // Samsung's gravity inset is
    // width-dependent, the tree's v151
    // record). Cleared at the end of the
    // executing beat; -1 = no override.
    private var measuredDockEdgePx = -1
    private var measuredDockEdgeLeft = false
    // v212: the content witness's store — the
    // last minimised-branch report (payload,
    // reporting view, and its on-screen rect
    // at report time). Read by
    // emitContentWitness at the apply and
    // removal beats; written only by
    // onBranchWitness. Null until the first
    // branch report in this service's life.
    private var lastBranchWitness:
        CapsuleBranchWitness? = null
    private var lastBranchWitnessView: View? =
        null
    private var lastBranchScreenRect:
        IntArray? = null
    // v213: THE STANDING WINDOW — a second
    // visual window serving the small kinds
    // (Mini / Pancake), born ONCE when the
    // overlay's windows are built (onCreate,
    // and again only with the window set's
    // own rebuilds: rebuildWindows, the
    // taskbar raise) and kept alive, warm
    // and composed for the overlay's whole
    // lifetime. It is never born, destroyed
    // or resized at a landing beat: the
    // Expanded -> Mini landing is a HANDOFF
    // between this window and the sheet
    // window, both of which already exist
    // (see capsuleWindowRoute, MotionEngine).
    // Null only when its birth failed at
    // overlay start — every journey then
    // takes the pre-v213 SheetPath and the
    // build behaves as v212, C2 included.
    // v214: this window serves MINI only;
    // Pancake has its own standing window
    // (pancakeRoot, below) — one window per
    // small kind, so no window is ever
    // resized at a settle beat (the v213
    // single-window Mini -> Pancake
    // in-place resize is the convicted
    // pancake bounce — see the
    // capsule-v213-pancake-bounce trace).
    private var miniRoot: ComposeView? = null
    // v214: THE PANCAKE STANDING WINDOW —
    // the second standing window, serving
    // Pancake only, born, kept and rebuilt
    // exactly as miniRoot is. The Mini ->
    // Pancake settle is a handoff between
    // the two standing windows (route
    // SmallHandoff): this window is already
    // at the pancake rect and already
    // presenting the settled sliver (both
    // surfaces run the same squash drivers
    // from the same target flip), so the
    // settle shows it and retires miniRoot
    // — no birth, no resize, no removal at
    // the beat. Null only when its birth
    // failed; the standing set then counts
    // as not alive and every small-kind
    // journey takes the SheetPath, exactly
    // as a failed miniRoot birth did in
    // v213.
    private var pancakeRoot: ComposeView? =
        null
    // v213: the standing window is the
    // window actually presenting the small
    // kinds right now (set at a landing
    // handoff's completion and at a
    // Hidden -> small-kind show; cleared
    // when an expansion handoff completes,
    // when the standing window retires to
    // Hidden, and whenever the window set
    // is rebuilt — a fresh sheet window is
    // born at the applied geometry and
    // presents whatever it is, as pre-v213).
    // The route's ACTUAL-presenter input.
    // v214: the flag covers the standing
    // SET (either small-kind window);
    // which of the two presents is read
    // from the applier's applied kind
    // beside it.
    private var standingPresents = false
    // v213: a pending handoff's pair — the
    // window that must RETIRE (hide, never
    // remove: it stays alive for its next
    // span) when the incoming window's
    // presented signal arrives, and the
    // incoming window whose branch witness
    // is that signal. The ordering is the
    // CapsulePresentBeforeRemove core's —
    // REUSED from C2, deliberately (see the
    // route's KDoc): one core owns the
    // temporal contract for both of its
    // consumers, and the two can never be
    // armed at once (every geometry beat
    // flushes before it arms). Null outside
    // a handoff's few frames.
    private var handoffRetireView: View? =
        null
    private var handoffPresentedView: View? =
        null
    // v213: the standing window's own
    // witness store (the v212 store above
    // is the sheet window's) — a witness
    // line's content rect is read from the
    // store of the window the line is
    // about, so the two windows' reports
    // can never be confused for each other.
    private var lastMiniBranchWitness:
        CapsuleBranchWitness? = null
    private var lastMiniBranchScreenRect:
        IntArray? = null
    // v214: the pancake standing window's
    // own witness store, a third beside
    // the sheet's and the mini window's —
    // a witness line about one window
    // never carries another window's
    // content rect.
    private var lastPancakeBranchWitness:
        CapsuleBranchWitness? = null
    private var lastPancakeBranchScreenRect:
        IntArray? = null

    /** v214: the standing window serving
     *  [kind] (Mini -> miniRoot, Pancake ->
     *  pancakeRoot), or null for the sheet
     *  kinds and for a standing window
     *  whose birth failed. */
    private fun standingWindowFor(
            kind: CapsuleWindowKind):
            ComposeView? = when (kind) {
        CapsuleWindowKind.Mini -> miniRoot
        CapsuleWindowKind.Pancake ->
            pancakeRoot
        else -> null
    }

    /** v214: the standing set is alive
     *  only when BOTH small-kind windows
     *  were born — a half-born set serves
     *  nothing, and every small-kind
     *  journey takes the SheetPath (the
     *  v213 fallback discipline, widened
     *  to the pair). The route's
     *  INTENDED-presenter input. */
    private fun standingSetAlive(): Boolean =
        miniRoot != null && pancakeRoot != null

    /** v214: the witness window rect an
     *  apply line carries when the apply
     *  SET explicit-X params (gravity
     *  TOP|LEFT): the rect the apply wrote,
     *  in place of the frame view's live
     *  location — which in the same beat
     *  still reads the PRE-apply frame
     *  (the relayout traversal has not
     *  run), the one-beat lag the v213
     *  witness showed on every settle
     *  line. Null for gravity-placed
     *  params, whose set values are not a
     *  screen rect: those lines keep the
     *  measured reading. */
    private fun appliedRectOf(
            want: WindowManager.LayoutParams):
            IntArray? =
        if (want.gravity ==
                (android.view.Gravity.TOP or
                    android.view.Gravity.LEFT))
            intArrayOf(want.x, want.y,
                want.width, want.height)
        else null
    // v213: which window's surface opened
    // the touch stream the applier is
    // currently gated on. Two surfaces are
    // alive from this build on; a stream's
    // closing report must reach the applier
    // even if its window stopped being the
    // presenter mid-stream, or the gate
    // would wedge shut. Cleared when a
    // window set rebuild disposes the
    // source (the reset forwards the close).
    private var touchStreamSource: View? =
        null
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        // v176: a fresh service instance is a fresh
        // process/window — record which build built
        // the windows so a stale overlay surviving
        // an update can be detected and rebuilt.
        running = true
        builtVersionCode = CURRENT_VERSION_CODE
        // v32: safe mode — do not restart behind the safe screen.
        if (CrashGuard.safeModeArmed(this)) { stopSelf(); return }
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        // v219 (L4): seed the capsule's state from
        // the persisted last derivation BEFORE the
        // windows are born, so a cold birth's first
        // derive reads the real notification set —
        // not the empty-first blink the captures
        // convicted. The listener reconciles on
        // connect. (No-op in a warm process:
        // IslandState only fills while empty.)
        try { IslandState.seedPersistedDerivation(
            DerivedHomeStore.loadCapsule(this))
        } catch (e: Throwable) { }
        wm = getSystemService(WindowManager::class.java)
        startAsForeground()
        // v232 (PlaceCard): a capsule-service start
        // is a publish event for the capability
        // signal (prep §2.5 cadence).
        try { publishPlaceCardCapability(this) }
        catch (e: Throwable) { }
        FoldPostureTracker.start(this)
        if (!buildWindow()) { stopSelf(); return }
        // v213: the standing window is born
        // with the window set, once. Its
        // failure is NOT fatal (unlike the
        // sheet window's): every journey
        // falls back to the pre-v213
        // SheetPath and the overlay behaves
        // as v212 — the absence is a line,
        // so a device log can say which
        // design the overlay ran.
        if (!buildMiniWindow())
            DiagLog.log(this,
                "capsule-standing birth" +
                    " failed at overlay start" +
                    " — SheetPath fallback")
        // v214: the pancake standing window
        // is born with the set too, on the
        // same terms (its failure is not
        // fatal either — the set counts as
        // not alive and the SheetPath
        // serves the small kinds).
        if (!buildPancakeWindow())
            DiagLog.log(this,
                "capsule-standing-pancake" +
                    " birth failed at overlay" +
                    " start — SheetPath fallback")
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        IslandState.onChanged = { scope.launch { refresh() } }
        scope.launch { refresh() }
        // v199 A: reply-editing flips re-sync the
        // windows on their own beat — entering a
        // reply steps the sheet down to the exact
        // rect (keyboard clearance), leaving it
        // restores the sheet. No other mutation
        // reliably accompanies the flip.
        scope.launch {
            snapshotFlow {
                IslandState.replyEditing.value }
                .distinctUntilChanged()
                .collect { refresh() } }
        // v202 Item B: feed the shared screen
        // state the poll loops gate on.
        ScreenState.ensureRegistered(this)
        // v199 E: the Vault-foreground watch.
        scope.launch { vaultWatchLoop() }
    }

    /** v199 E (Barney's security thread): while
     *  the capsule is up — or the Vault
     *  suppression is already active — poll the
     *  foreground package from usage stats and
     *  hide the overlay for exactly Intent
     *  Vault's span in front. The watch only
     *  flips IslandState.vaultForeground and
     *  refreshes on an actual change; visibility
     *  does the rest (capsuleOverlayVisible), so
     *  leaving the Vault restores the capsule as
     *  it was. Without the usage-access grant the
     *  query returns nothing and the watch is a
     *  silent no-op — the capsule behaves
     *  exactly as before. Polling stops
     *  entirely while nothing is shown and the
     *  Vault is not up.
     *  v202 Item B (battery audit S2): the loop
     *  ran for the service's whole life with no
     *  screen-state check — a 700ms wakeup
     *  forever, and a usage-stats binder query
     *  ~1.4x/sec whenever a capsule was shown,
     *  screen off included. The tick decision
     *  is now vaultWatchTick: while the screen
     *  is off the loop suspends on the
     *  screen-state flow itself (no timer, no
     *  query, no wakeup) and resumes the moment
     *  the SCREEN_ON broadcast flips it. While
     *  the screen is on, every pre-v202 reading
     *  stands — same cadence, same gate, same
     *  query.
     *  v237 (S-PERF-2, perf audit 2-A): the
     *  Idle branch no longer POLLS. Pre-v237
     *  the loop slept 700 ms and re-read its
     *  two state flows in every state, so
     *  screen-on-with-nothing-shown — the
     *  common case, all day — cost ~5,140
     *  wakeups/hour to learn nothing had
     *  changed. Idle now suspends on a
     *  snapshot flow of the tick's own input
     *  tuple (vaultWatchInputs) and wakes
     *  only when the tuple changes — the
     *  same suspension the v202 fix proved
     *  for the screen-off branch. The 700 ms
     *  cadence survives ONLY in the Query
     *  state, and there it is unchanged in
     *  shape: sleep first, then re-decide,
     *  then query only if the state is still
     *  Query (the pre-v237 loop slept before
     *  every tick, so a state that left Query
     *  during the sleep was never queried —
     *  that reading is preserved exactly). */
    private suspend fun vaultWatchLoop() {
        while (true) {
            val entry = vaultWatchInputs(
                IslandState.screenInteractive.value,
                overlayPhase != 0,
                IslandState.vaultForeground.value)
            when (vaultWatchTick(
                    entry.screenInteractive,
                    entry.capsuleShown,
                    entry.suppressionActive)) {
                VaultWatchTick.WaitScreenOff ->
                    snapshotFlow {
                        IslandState.screenInteractive
                            .value }
                        .first { it }
                VaultWatchTick.Idle ->
                    snapshotFlow {
                        vaultWatchInputs(
                            IslandState
                                .screenInteractive.value,
                            overlayPhase != 0,
                            IslandState
                                .vaultForeground.value)
                    }.first { it != entry }
                VaultWatchTick.Query -> {
                    delay(700L)
                    if (vaultWatchTick(
                            IslandState
                                .screenInteractive.value,
                            overlayPhase != 0,
                            IslandState
                                .vaultForeground.value) ==
                        VaultWatchTick.Query) {
                        val suppressed =
                            capsuleForegroundSuppresses(
                                latestForegroundPackage())
                        if (suppressed !=
                                IslandState
                                    .vaultForeground.value) {
                            IslandState.vaultForeground
                                .value = suppressed
                            refresh() } } }
            }
        }
    }

    /** Latest MOVE_TO_FOREGROUND package in the
     *  last 15s of usage events, or null when
     *  usage access is not granted / no event is
     *  in the window. */
    private fun latestForegroundPackage(): String? {
        return try {
            val usm = getSystemService(
                android.app.usage.UsageStatsManager::class.java)
                ?: return null
            val now = System.currentTimeMillis()
            val events = usm.queryEvents(
                now - 15000L, now) ?: return null
            val ev = android.app.usage
                .UsageEvents.Event()
            var pkg: String? = null
            while (events.hasNextEvent()) {
                events.getNextEvent(ev)
                if (ev.eventType == android.app.usage
                        .UsageEvents.Event
                        .MOVE_TO_FOREGROUND)
                    pkg = ev.packageName }
            pkg
        } catch (e: Exception) { null }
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
        latchedDockEdgePx = -1
        latchedIslandLeft = null
        // v207 S3: a configuration change is
        // evidence the next derivation is the
        // new surface — the applier's scalar
        // stability counter must not delay the
        // re-anchor this callback exists for.
        windowApplier.noteConfigurationChange()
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
        // v176 (Barney: bleed through every solid
        // fix): if these windows were built by an
        // older build — overlay service/process
        // surviving an install-over update — tear
        // both windows down and rebuild them fresh
        // from THIS build before anything else.
        // ACTION_RESTART forces the same rebuild
        // unconditionally (sent after an update).
        if (intent?.action == ACTION_RESTART ||
                (root != null && windowsStale(this)))
            rebuildWindows()
        if (intent?.action == ACTION_REFRESH) refresh()
        // v116: a taskbar window was just added
        // above us (same overlay layer, add order
        // is z-order) — recreate above it.
        if (intent?.action == ACTION_RAISE)
            raiseAboveTaskbar()
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        builtVersionCode = -1
        // v212 C2: teardown flushes a
        // still-armed present-before-remove —
        // the deferred sheet is removed with
        // the rest of the window set, never
        // left standing behind a dead service.
        // v213: the one flush now completes
        // whichever retirement is armed —
        // C2's deferred removal or a
        // handoff's deferred retirement —
        // before the windows come down.
        flushPendingRetirements()
        IslandState.onChanged = null
        scope.cancel()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        touchRoot?.let { try { wm.removeView(it) } catch (e: Exception) { } }
        touchRoot = null
        root?.let { try { wm.removeView(it) } catch (e: Exception) { } }
        root = null
        // v213: the standing window comes
        // down with the set — no ghost pill
        // and no leaked window behind a
        // dead service, ever.
        miniRoot?.let {
            try { it.disposeComposition() }
            catch (e: Exception) { }
            try { wm.removeView(it) }
            catch (e: Exception) { } }
        miniRoot = null
        // v214: the pancake standing window
        // comes down with the set too.
        pancakeRoot?.let {
            try { it.disposeComposition() }
            catch (e: Exception) { }
            try { wm.removeView(it) }
            catch (e: Exception) { } }
        pancakeRoot = null
        standingPresents = false
        touchStreamSource = null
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
     *  the window grows inward from the dock edge).
     *  v209 (S1, capsule-expand-jump trace §2.4/§6):
     *  this derivation is now THE one derivation,
     *  and it produces the whole plan
     *  (CapsuleMiniPlan), not the bare width:
     *  the inputs are read from live state ONCE,
     *  here, and the pure capsuleMiniPlanFor
     *  decides everything. The two latent input
     *  divergences the trace named close by
     *  construction — the fontScale is the
     *  service configuration's (the composition
     *  no longer substitutes LocalDensity's) and
     *  the surface cap is actualSurfaceDp (the
     *  composition no longer substitutes the
     *  physical/host-passed surface). The bare-
     *  width miniContainerDp() is DELETED: its
     *  four call sites read the published plan. */
    private fun deriveMiniPlan(): CapsuleMiniPlan {
        // v210 (S1): the derivation itself is
        // the pure capsuleMiniPlanForEvents
        // (Island.kt) — this host method only
        // reads live state into its snapshot
        // arguments, once, here: the events,
        // the three selection keys, the
        // service configuration's fontScale
        // and the actual surface cap. The
        // plan it returns now carries the
        // shown KEYS with the geometry, so
        // the branch's content publishes in
        // this same beat (see the plan's
        // doc in Island.kt).
        return capsuleMiniPlanForEvents(
            events = IslandState.events.value,
            selectedKey =
                IslandState.selectedKey.value,
            lastLiveKey =
                IslandState.lastLiveKey.value,
            lastNormalKey =
                IslandState.lastNormalKey.value,
            fontScale =
                resources.configuration.fontScale,
            screenWidthDp = actualSurfaceDp().first)
    }

    /** v209 (S1): derive this beat's plan and
     *  publish it as the single value every
     *  overlay consumer reads. Called by
     *  geometryKey — once per applyTarget beat,
     *  before the applier sees the latch — so
     *  the latch, the params an executor builds
     *  from it, the exclusion rects and the
     *  composition all carry the same object.
     *  v210 (S1): the store is the pure
     *  CapsuleMiniPlanPublication core; this
     *  method and currentMiniPlan() delegate
     *  to it, so the publish/consume timing
     *  the tests execute IS the host's. */
    private fun publishMiniPlan(): CapsuleMiniPlan =
        miniPlanPublication.publish(deriveMiniPlan())

    /** v209 (S1): the last published plan,
     *  deriving + publishing only when no beat
     *  has published yet (the first window
     *  birth can precede the first applyTarget
     *  on some raise paths; the derivation is
     *  the same function over the same state,
     *  and the next beat re-publishes). Never
     *  re-derives over an existing publication:
     *  between beats the published value IS
     *  the settled mini's width, which is the
     *  whole point of the publication. */
    private fun currentMiniPlan(): CapsuleMiniPlan =
        miniPlanPublication.current {
            deriveMiniPlan() }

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

    /** v200: the PHYSICAL display's dp size —
     *  DisplayManager's default display real
     *  size, which follows the panel actually
     *  in use (cover vs inner) instead of this
     *  service's WindowManager metrics (the
     *  v150 caveat above). Used ONLY for the
     *  dims handed to CapsuleRoot — the stack
     *  cap's inputs — via the pure
     *  capsulePhysicalSurfaceDp chooser;
     *  actualSurfaceDp remains the source for
     *  the anchor clamp and window geometry,
     *  whose gravity anchoring is indifferent
     *  to an oversized reading. Any failure
     *  reads 0 and the chooser falls back. */
    private fun physicalSurfaceDp(): Pair<Int, Int> {
        val (fallbackW, fallbackH) = actualSurfaceDp()
        var pw = 0; var ph = 0
        try {
            val display = getSystemService(
                DisplayManager::class.java)
                ?.getDisplay(Display.DEFAULT_DISPLAY)
            if (display != null) {
                val size = Point()
                @Suppress("DEPRECATION")
                display.getRealSize(size)
                val density = resources
                    .displayMetrics.density
                if (density > 0f) {
                    pw = kotlin.math.round(
                        size.x / density).toInt()
                    ph = kotlin.math.round(
                        size.y / density).toInt()
                }
            }
        } catch (e: Exception) { }
        return capsulePhysicalSurfaceDp(
            pw, ph, fallbackW, fallbackH)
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
     *  like home. v163: this is the NOT_TOUCHABLE
     *  visual window; taps are the proxy's job. */
    private fun fixedWindowDimsPx(): Pair<Int, Int> {
        val (dw, dh) = currentBoundsPx()
        val latched = latchedWindowDimsPx
        val dims = capsuleVisualWindowSizePx(
            dw, dh, latched?.first ?: 0,
            latched?.second ?: 0, windowDimsStale)
        latchedWindowDimsPx = dims
        windowDimsStale = false
        return dims
    }

    /** v207 (S2 wiring): consume a stale-dims
     *  flag by re-latching the fixed dims from
     *  the current bounds — called after a window
     *  birth and after an in-place geometry
     *  application, the two moments the window
     *  provably sits on the current surface.
     *  Pre-v207 the flag was consumed ONLY inside
     *  fixedWindowDimsPx (reached on the sheet
     *  path), so on the exact-rect kinds it could
     *  stay set long past the transition; the S2
     *  latch guard reads it as a transition
     *  witness, so its lifecycle must match its
     *  meaning on every path. No-op when fresh. */
    private fun relatchDimsIfStale() {
        if (windowDimsStale) fixedWindowDimsPx()
    }

    /** v163: VISUAL window params — fixed
     *  full-display latch, gravity TOP|dock-side
     *  x=0 y=0, NOT_TOUCHABLE in every state.
     *  Dock-side gravity (v150, proven on device)
     *  keeps the capsule's dock edge on the
     *  physical edge even if the latched size is
     *  a stale larger surface: excess hangs off
     *  the inward side, CapsuleRoot alignment
     *  does the rest, exactly like home. Size
     *  re-latches only on a real configuration
     *  change; capsule state never resizes it.
     *  Focusable only while reply-typing (IME
     *  target); still NOT_TOUCHABLE then — taps
     *  arrive forwarded from the proxy. */
    private fun visualWindowParams(
            kind: CapsuleWindowKind, phase: Int,
            prefs: Prefs):
            WindowManager.LayoutParams {
        // v199 A: while the machine's applied
        // geometry is Expanded (and the user is
        // not reply-typing), the visual window is
        // the full-screen SHEET — see
        // sheetWindowParams. Reply-typing keeps
        // the exact rect: the keyboard lives
        // outside the card and the sheet would
        // cover it (the catcher is already
        // disabled while replying, so nothing is
        // lost — this is the pre-v199 reply
        // geometry for exactly that span).
        if (capsuleWindowIsSheet(kind) &&
                !IslandState.replyEditing.value)
            return sheetWindowParams(phase, prefs)
        // v180: visual window = exact capsule rect
        // (same applied geometry as the proxy), so
        // it can be TOUCHABLE like v153 and render
        // at full alpha, while taps outside the
        // rect still reach the app underneath.
        // Machine applied geometry holds the larger
        // rect through a shrink and grows at once,
        // so no resize lands under the morph.
        val replying = phase == 1 &&
            IslandState.replyEditing.value
        // v203: derive from exactRectParams,
        // never touchProxyParams — with the
        // proxy parked in every kind (Q2), the
        // proxy's params are the 1x1 parked
        // shape, and the visual window's size
        // must stay the exact capsule rect.
        // (Pre-v203 this call was safe only
        // because parking was sheet-only.)
        val params = exactRectParams(kind, phase,
            prefs)
        params.flags = capsuleVisualWindowFlags(
            replying)
        params.softInputMode = if (replying)
            WindowManager.LayoutParams
                .SOFT_INPUT_STATE_VISIBLE or
                WindowManager.LayoutParams
                    .SOFT_INPUT_ADJUST_RESIZE
        else WindowManager.LayoutParams
            .SOFT_INPUT_STATE_UNSPECIFIED
        return params
    }

    /** v199 A: SHEET window params — full display
     *  (the latched fixed dims, re-latched only on
     *  a real configuration change), y = 0, gravity
     *  TOP|dock-side x = 0 (full width: the side is
     *  immaterial to placement, and the shared
     *  CapsuleRoot aligns its content to the dock
     *  edge inside, exactly like the home root
     *  fills the activity). Touchable: every tap
     *  lands in this window; the root's tap-
     *  outside catcher consumes taps on the
     *  transparent area as a collapse and they
     *  NEVER fall through to the app beneath
     *  while expanded (Barney, settled: that is a
     *  feature — the user may just want to close
     *  the card). The window exists at this size
     *  only while applied == Expanded: it grows
     *  in the expand flip beat (while the content
     *  still reads as a pill — the transform's
     *  first frame) and the one shrink lands at
     *  the accepted settle, after the retract
     *  has completed. No other resize exists, so
     *  the settle re-placement / latch re-capture
     *  flight class (v198 Item 5 evidence) has
     *  no mechanism left: placement never changes
     *  during an expanded episode. */
    private fun sheetWindowParams(
            phase: Int, prefs: Prefs):
            WindowManager.LayoutParams {
        val (w, h) = fixedWindowDimsPx()
        val replying = phase == 1 &&
            IslandState.replyEditing.value
        return WindowManager.LayoutParams(
            w, h,
            WindowManager.LayoutParams
                .TYPE_APPLICATION_OVERLAY,
            capsuleVisualWindowFlags(replying),
            PixelFormat.TRANSLUCENT).apply {
            gravity = capsuleOverlayGravity(
                islandLeft(prefs))
            x = 0
            y = 0
            // v208 (capsule-slide-down trace
            // §1): no window animation on
            // add/remove — the same zero as
            // exactRectParams (see its note).
            // The sheet is born through
            // buildWindow like every visual
            // window; a born sheet must
            // ARRIVE, not slide in.
            windowAnimations = 0
            alpha = CAPSULE_OVERLAY_WINDOW_ALPHA
            blurBehindRadius =
                CAPSULE_OVERLAY_BLUR_BEHIND_RADIUS
            dimAmount = CAPSULE_OVERLAY_DIM_AMOUNT
            fitInsetsTypes =
                CAPSULE_OVERLAY_FIT_INSETS_TYPES
            softInputMode =
                WindowManager.LayoutParams
                    .SOFT_INPUT_STATE_UNSPECIFIED
        }
    }

    // v205 Step 2: syncSheetActive is DELETED —
    // the sheet flag is written by
    // executeGeometry from the applier's
    // command (the applied latch's sheet span),
    // in the same beat as the window it
    // mirrors. One flag, one owner.

    /** v205 Step 4: TOUCH-PROXY params. The
     *  proxy exists only for the reply-typing
     *  span now (see buildProxyWindow /
     *  syncProxyPresence), and for that span
     *  its params are the exact capsule rect —
     *  the parked 1x1 branch and the
     *  capsuleProxyParked predicate are
     *  DELETED with the always-on proxy they
     *  served. */
    private fun touchProxyParams(
            kind: CapsuleWindowKind, phase: Int,
            prefs: Prefs): WindowManager.LayoutParams =
        exactRectParams(kind, phase, prefs)

    /** The exact-rect params proper (the
     *  pre-v203 touchProxyParams body): the
     *  visible capsule rect for the machine's
     *  applied geometry. Split out in v203
     *  because visualWindowParams derives the
     *  VISUAL window's size from this — and
     *  the visual window must never inherit
     *  the parked proxy's 1x1. Before the
     *  split the derivation was safe only
     *  because parking was sheet-only and the
     *  sheet short-circuits visualWindowParams
     *  before it gets here. */
    private fun exactRectParams(
            kind: CapsuleWindowKind, phase: Int,
            prefs: Prefs): WindowManager.LayoutParams {
        val (surfaceWDp, surfaceHDp) =
            actualSurfaceDp()
        val undoActive = IslandState
            .undoDismissActive(
                System.currentTimeMillis())
        val (wDp, hDp, _) =
            capsuleExactWindowDimsDp(
                kind = kind,
                anchorTopDp =
                    CAPSULE_OVERLAY_TOP_SLACK_DP,
                // v209 (S1): the published
                // plan's width — the same value
                // the latch carries (pre-v209
                // this re-derived it live).
                miniWidthDp = currentMiniPlan()
                    .layout.containerWidthDp,
                expandedWidthDp =
                    CAPSULE_EXPANDED_CONTAINER_WIDTH_DP
                        .coerceAtMost(
                            surfaceWDp.toFloat()),
                // v189: the expanded window ALWAYS
                // takes the home max cap as its card
                // height (the measured-height loop
                // is deleted — see the field note).
                // Passing card == max makes the
                // dims function's choice unambiguous.
                expandedCardHeightDp =
                    capsuleExpandedMaxHeightDp(
                        capsuleDockPosition(prefs),
                        surfaceHDp),
                expandedMaxCardHeightDp =
                    capsuleExpandedMaxHeightDp(
                        capsuleDockPosition(prefs),
                        surfaceHDp),
                undoWidthDp = if (undoActive)
                    undoPillWindowWidthDp(
                        tr("Undo dismiss"),
                        resources.configuration
                            .fontScale,
                        surfaceWDp.toFloat())
                        .toFloat() + 16f else 0f,
                undoHeightDp = if (undoActive)
                    56f + undoPillWindowHeightDp(
                        resources.configuration
                            .fontScale).toFloat()
                    else 0f,
                surfaceWidthDp = surfaceWDp.toFloat(),
                surfaceHeightDp =
                    surfaceHDp.toFloat())
        val w = dp(kotlin.math.ceil(wDp).toInt())
        val h = dp(kotlin.math.ceil(hDp).toInt())
        return WindowManager.LayoutParams(
            w, h,
            WindowManager.LayoutParams
                .TYPE_APPLICATION_OVERLAY,
            capsuleTouchProxyFlags(phase),
            PixelFormat.TRANSLUCENT).apply {
            // v182 (Barney: v181 overlay GONE):
            // v181's explicit TOP|LEFT x computed
            // from currentBoundsPx() put both
            // windows off-screen - a service
            // WindowManager's metrics describe the
            // larger inner surface while on cover
            // (proven v147/v149/v150: every
            // display-width x is one wrong reading
            // away from invisible). Restore the
            // proven v150/v180 gravity anchoring:
            // TOP|dock-side, x=0, system puts the
            // dock edge on the physical edge of
            // whatever display is in use. The
            // v181 fixed-strip root + growth gate
            // (animation) and touchable exact
            // window (solid) are kept.
            val left = islandLeft(prefs)
            // v212 (a): the one-beat measured
            // edge (the Expanded -> Mini
            // journey's landing beat — see the
            // field) takes precedence over the
            // latch for this derivation: it was
            // measured from the outgoing sheet
            // in THIS beat, so it cannot be
            // stale, side-flipped or unwritten
            // the way the six-witness latch can
            // (the v211 log caught the gravity
            // branch firing at landing for
            // exactly that reason). The latch
            // remains the source on every other
            // beat, unchanged.
            val pinnedEdgePx =
                if (measuredDockEdgePx >= 0 &&
                        measuredDockEdgeLeft == left)
                    measuredDockEdgePx
                else if (latchedDockEdgePx >= 0 &&
                        latchedIslandLeft == left)
                    latchedDockEdgePx
                else -1
            if (pinnedEdgePx >= 0 &&
                    kind != CapsuleWindowKind.Hidden) {
                // v183: explicit X pinning the
                // measured dock edge (see
                // capsuleLatchedDockEdgePx).
                gravity = Gravity.TOP or Gravity.LEFT
                x = capsuleExplicitXPx(
                    pinnedEdgePx, w, left)
            } else {
                gravity = capsuleOverlayGravity(left)
                x = 0
            }
            alpha = CAPSULE_OVERLAY_WINDOW_ALPHA
            // v208 (capsule-slide-down trace
            // §1): no window animation on
            // add/remove. Since v207 S1 the
            // settle is a window BIRTH
            // (rebuild-instead-of-resize), and
            // a top-anchored window born with
            // the platform's default enter
            // animation presents as a quick
            // slide down in place — the
            // residual motion on the settle
            // beat (Barney, 26 Dec 06:12: the
            // capsule no longer flies, "but it
            // still just very quickly slides
            // down from the top in place").
            // The Taskbar learned this in v106
            // (Taskbar.kt: "no window animation
            // on add/remove either, so the dock
            // never squashes or slides"); the
            // capsule host never adopted it.
            // Zero, so a born window simply
            // ARRIVES, already showing the
            // settled capsule.
            windowAnimations = 0
            blurBehindRadius =
                CAPSULE_OVERLAY_BLUR_BEHIND_RADIUS
            dimAmount = CAPSULE_OVERLAY_DIM_AMOUNT
            fitInsetsTypes =
                CAPSULE_OVERLAY_FIT_INSETS_TYPES
            y = if (kind == CapsuleWindowKind.Hidden)
                0 else (capsuleAnchorPx(prefs) -
                    dp(CAPSULE_OVERLAY_TOP_SLACK_DP
                        .toInt())).coerceAtLeast(0)
        }
    }

    /** v213: the STANDING window's params —
     *  the exact capsule rect for a small
     *  kind (Mini / Pancake), derived from
     *  exactRectParams exactly as the sheet
     *  window's non-sheet span derives its
     *  own (visualWindowParams' exact-rect
     *  branch), then given the VISUAL
     *  window's flags: touchable, full alpha,
     *  no window animation. The standing
     *  window is a visual window in every
     *  respect — it is the capsule the user
     *  sees and touches at the small kinds —
     *  it simply never serves the sheet
     *  span, so it never takes the sheet
     *  params. Its SIZE and Y consume the
     *  same published plan and anchor as
     *  every other derivation. v215: its
     *  ANCHOR (gravity + x) no longer comes
     *  from exactRectParams' pinned-edge
     *  machinery — the anchor trace convicted
     *  that branch of flipping the standing
     *  windows between two representations
     *  (explicit-X at the landing beat,
     *  gravity on every other beat); the
     *  standing windows are gravity-anchored
     *  on every beat instead (see
     *  capsuleStandingAnchorForm), and the
     *  gravity edge is the physical display
     *  edge the sheet's landed pill also
     *  rests on (the v150 record), so the
     *  Mini rect still coincides with the
     *  landed pill rect. */
    private fun standingWindowParams(
            kind: CapsuleWindowKind,
            phase: Int,
            prefs: Prefs):
            WindowManager.LayoutParams {
        val params = exactRectParams(kind,
            phase, prefs)
        params.flags =
            capsuleVisualWindowFlags(false)
        params.softInputMode =
            WindowManager.LayoutParams
                .SOFT_INPUT_STATE_UNSPECIFIED
        // v215 (anchor trace): the standing
        // windows' anchor is canonicalised to
        // the ONE gravity form (see
        // capsuleStandingAnchorForm) — whatever
        // edge source exactRectParams used for
        // the sheet/proxy derivation (measured
        // edge at the landing beat, the latch,
        // or gravity), the standing window
        // itself is ALWAYS placed by gravity at
        // the dock edge, x = 0, y as derived.
        // Every beat — birth, landing, small
        // handoff, sync, show — derives the
        // identical representation, so the
        // sync's equality check compares like
        // with like and a disturbed window is
        // corrected by the next beat.
        val anchorForm = capsuleStandingAnchorForm(
            islandLeft(prefs))
        params.gravity = anchorForm.gravity
        params.x = anchorForm.x
        return params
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
        val oldTouch = touchRoot
        // v147 M3: raising mid-transition would
        // snap the fresh composition to its end
        // state. Queue it on the machine; the
        // settle report executes it — no timer.
        if (windowApplier.transitioning) {
            pendingRaise = true
            return
        }
        // v213: while the STANDING window is
        // the presenter, it is the window the
        // taskbar must not cover — and the
        // sheet window has to end up above
        // the taskbar too, or the next
        // expansion would show it underneath.
        // The set rebuild is the one beat
        // that re-adds BOTH windows above
        // everything current, in order; the
        // raise is a rare beat and the
        // rebuild's cost is the honest one.
        if (standingPresents) {
            // v226 S2-capsule: the rebuild
            // flips presentation of the small
            // kinds to the sheet window (the
            // v213 shape below), whose
            // placement is the latch-derived
            // explicit-X form — the filmed
            // taskbar travel (born under
            // gravity 51 at the stale latch's
            // X, held there for the span).
            // When the standing window was
            // the presenter, hand presentation
            // straight back after the rebuild:
            // the rebuild keeps its z-order
            // purpose, the pancake keeps its
            // canonical gravity form. The
            // pure decision is
            // capsuleRaiseRestoresStanding.
            val restore =
                capsuleRaiseRestoresStanding(
                    standingPresents,
                    windowApplier.applied)
            rebuildWindows()
            if (restore)
                restoreStandingPresenterAfterRebuild()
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
        if (!buildWindow("raise")) {
            // Add failed: keep the old windows as-is.
            old.alpha = 1f
            root = old
            touchRoot = oldTouch
            return
        }
        applyTarget(overlayTarget, "raise")
        try { old.disposeComposition() }
        catch (e: Exception) { }
        try { wm.removeView(old) } catch (e: Exception) { }
        oldTouch?.let {
            try { wm.removeView(it) } catch (e: Exception) { } }
        resetTouchStreamFrom(old)
        // v213: the fresh sheet window was
        // just added ABOVE the standing
        // window. Re-add the standing window
        // above it (it is retired — the swap
        // presents nothing), so the set's
        // order survives the raise: sheet
        // below, standing above, both above
        // the taskbar. A failed re-add keeps
        // the old standing window (below the
        // new sheet, still alive — the
        // handoffs degrade to covered
        // overlaps, never to a missing pill).
        val oldMini = miniRoot
        if (oldMini != null) {
            miniRoot = null
            if (buildMiniWindow()) {
                try { oldMini.disposeComposition() }
                catch (e: Exception) { }
                try { wm.removeView(oldMini) }
                catch (e: Exception) { }
                resetTouchStreamFrom(oldMini)
            } else {
                miniRoot = oldMini
            }
        }
        // v214: the pancake standing window
        // is re-added above the fresh sheet
        // window on the same terms.
        val oldPancake = pancakeRoot
        if (oldPancake != null) {
            pancakeRoot = null
            if (buildPancakeWindow()) {
                try { oldPancake.disposeComposition() }
                catch (e: Exception) { }
                try { wm.removeView(oldPancake) }
                catch (e: Exception) { }
                resetTouchStreamFrom(oldPancake)
            } else {
                pancakeRoot = oldPancake
            }
        }
    }

    /** v226 S2-capsule: hand presentation back
     *  to the standing window after a raise
     *  rebuild flipped it to the sheet window.
     *  The standing window is synced with
     *  standingWindowParams — the canonical
     *  gravity form (capsuleStandingAnchorForm:
     *  gravity TOP|dock-side, x = 0) — while
     *  still hidden (an invisible sync, as in
     *  showStandingWindow), then applyTarget's
     *  visibility sync names it the presenter
     *  (sheet GONE, standing VISIBLE) in the
     *  same beat, so the rebuilt sheet window
     *  never presents a small kind at its
     *  latch-derived explicit-X placement, and
     *  its layout listener — gated on the sheet
     *  presenting (capsuleDockEdgeLatchAccepted)
     *  — cannot rewrite the latch from the
     *  travelled birth position. The route
     *  executors are untouched; this is the
     *  raise path's own bookkeeping. A missing
     *  standing window (a birth that failed
     *  and kept no window) leaves the sheet
     *  presenting — the pre-v226 shape, never
     *  worse. */
    private fun
            restoreStandingPresenterAfterRebuild() {
        if (standingPresents) return
        val kind = windowApplier.applied
        if (kind != CapsuleWindowKind.Mini &&
            kind != CapsuleWindowKind.Pancake)
            return
        val win = standingWindowFor(kind)
            ?: return
        val prefs = PrefsStore.get(this)
        val want = standingWindowParams(
            kind, overlayPhase, prefs)
        syncWindowParams(win, want,
            diagVia = "raise",
            diagTarget = overlayTarget.toString(),
            diagApplied = kind.toString(),
            diagSheet = false,
            diagIslandLeft = geometryKey(
                overlayTarget, prefs).islandLeft)
        standingPresents = true
        applyTarget(overlayTarget, "raise")
        win.post {
            applyCapsuleExclusion(win,
                overlayPhase) }
        emitContentWitness("apply", win,
            appliedRectOf(want))
    }

    /** v176: force-restart the overlay windows in
     *  place: dispose the old composition, remove
     *  both windows, build brand-new ones from the
     *  current build, re-apply phase. State lives
     *  in IslandState, so nothing is lost; appear
     *  is suppressed so no animation replays. */
    private fun rebuildWindows() {
        // v212 C2: a rebuild supersedes any
        // still-armed present-before-remove —
        // flush the deferred sheet before the
        // window set is rebuilt under it.
        // v213: the one flush completes
        // whichever retirement is armed (C2's
        // removal or a handoff's retirement).
        flushPendingRetirements()
        val old = root
        val oldTouch = touchRoot
        val oldMini = miniRoot
        val priorStanding = standingPresents
        root = null; touchRoot = null
        suppressAppear = true
        windowDimsStale = true
        builtVersionCode = CURRENT_VERSION_CODE
        // v213: the fresh sheet window is
        // born at the applied geometry and
        // presents it (the pre-v213 shape) —
        // the standing window stands by
        // again, and the small kinds are the
        // sheet window's until the next
        // landing hands them over.
        standingPresents = false
        if (!buildWindow("rebuild")) {
            // Fresh build failed: restore old windows
            // rather than leave no capsule at all.
            root = old; touchRoot = oldTouch
            standingPresents = priorStanding
            return
        }
        // v213: the standing window is
        // rebuilt with the set (a fresh one
        // above the fresh sheet window) —
        // and a rebuild is also the retry
        // point for a birth that failed at
        // overlay start. A failed rebirth
        // keeps the old one: the set is
        // never left without a standing
        // window it had before.
        miniRoot = null
        if (buildMiniWindow()) {
            oldMini?.let {
                try { it.disposeComposition() }
                catch (e: Exception) { }
                try { wm.removeView(it) }
                catch (e: Exception) { } }
            resetTouchStreamFrom(oldMini)
        } else {
            miniRoot = oldMini
        }
        // v214: the pancake standing window
        // is rebuilt with the set on the
        // same terms as the mini window's.
        val oldPancake = pancakeRoot
        pancakeRoot = null
        if (buildPancakeWindow()) {
            oldPancake?.let {
                try { it.disposeComposition() }
                catch (e: Exception) { }
                try { wm.removeView(it) }
                catch (e: Exception) { } }
            resetTouchStreamFrom(oldPancake)
        } else {
            pancakeRoot = oldPancake
        }
        applyTarget(overlayTarget, "rebuild")
        old?.let {
            try { it.disposeComposition() }
            catch (e: Exception) { }
            try { wm.removeView(it) }
            catch (e: Exception) { } }
        oldTouch?.let {
            try { wm.removeView(it) }
            catch (e: Exception) { } }
        resetTouchStreamFrom(old)
        refresh()
    }

    private fun buildWindow(
            birthVia: String = "build"): Boolean {
        val prefs = PrefsStore.get(this)
        // v212: the view is a named local BEFORE
        // the apply block (not its receiver), so
        // the content lambdas can close over the
        // window's own view — the witness
        // callback must be attributable to THIS
        // window (see onMinimisedBranchWitness
        // in the content below).
        val view = ComposeView(this)
        view.apply {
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
            // v167: view alpha pinned opaque too —
            // only the raise-above-taskbar swap may
            // zero the OLD view, never the live one.
            alpha = CAPSULE_OVERLAY_WINDOW_ALPHA
            // v177 (Barney: copy the launcher one):
            // NO explicit layer type — the home
            // capsule's activity view uses the
            // default layer, so the overlay host
            // now renders identically to home.
            // (v174's LAYER_TYPE_HARDWARE was the
            // last overlay-only rendering difference.)
            setLayerType(View.LAYER_TYPE_NONE, null)
            setContent {
                val theme = remember(prefs.colourScheme,
                    prefs.elementDarkness, prefs.materialYouPalette,
                    prefs.materialYouMode, prefs.backgroundTint, prefs.themeMode, prefs.reduceTransparency) {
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
                        backgroundTint = prefs.backgroundTint, themeMode = prefs.themeMode, reduceTransparency = prefs.reduceTransparency) }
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
                        if (overlayTarget !=
                                CapsuleWindowKind.Hidden &&
                            (IslandState.events.value.isNotEmpty() ||
                                CapsuleIntentState.shown ||
                                IslandState.undoDismissActive(
                                    System.currentTimeMillis())) &&
                            !IslandState.launcherForeground.value &&
                            !IslandState.settingsForeground.value &&
                            // v199 E: never compose over
                            // Intent Vault either.
                            !IslandState.vaultForeground.value) {
                            val islandLeft = islandLeft(prefs)
                            // v38: squash to the edge pancake /
                            // spring back out, edge-anchored
                            // like home/Library.
                            // v163: full-display visual
                            // window at y=0, top padding =
                            // the recorded home anchor —
                            // content on the home anchor
                            // line, shadow/strip inside
                            // the window, nothing clips.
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
                            // v200: the dims handed to
                            // the root are the
                            // PHYSICAL display's (the
                            // stack cap's inputs) —
                            // the service-metrics
                            // reading can describe
                            // the inner surface while
                            // the capsule is on the
                            // cover (v150), which left
                            // the cap too tall to
                            // bind and the stack
                            // clipped at the physical
                            // bottom edge (v199 video).
                            val surfaceDp =
                                physicalSurfaceDp()
                            val density = resources
                                .displayMetrics.density
                            // v163: visual state flips
                            // immediately — the visual
                            // window never resizes, so
                            // the shared home morph/
                            // squash runs exactly as
                            // home, in fixed geometry.
                            // v181: fixed strip layout,
                            // dock-edge aligned inside
                            // the exact solid window
                            // (see capsuleFixedRoot
                            // WidthDp) - v179 geometry,
                            // v180 solid alpha.
                            // v186: v185 fixed-width
                            // root removed - reported
                            // size coerced to window,
                            // content outside exact
                            // window, invisible. Root
                            // fills exact window
                            // (v180/v183 visible+solid);
                            // v184 swap-delay/settled
                            // measure keep animation.
                            // v205 Step 0: the overlay
                            // composes the named
                            // surface (CapsuleSurface)
                            // — the same wrapper home
                            // composes. The settle
                            // conversion (Squash
                            // pass-through, Morph
                            // falling edge) now lives
                            // inside the surface; this
                            // host only consumes the
                            // two outputs.
                            // v209 (S1): the published
                            // plan, read once for both
                            // surface inputs — the
                            // transition's mini width
                            // and the branch's plan
                            // are the latch's own
                            // object (pre-v209 this
                            // call re-derived the
                            // width live, and the
                            // branch derived it a
                            // third time inside).
                            val miniPlan =
                                currentMiniPlan()
                            CapsuleSurface(prefs,
                                islandLeft = islandLeft,
                                expanded = overlayTarget ==
                                    CapsuleWindowKind.Expanded,
                                pancaked =
                                    overlayTarget ==
                                        CapsuleWindowKind.Pancake,
                                miniWidthDp = miniPlan
                                    .layout.containerWidthDp,
                                hostMiniPlan = miniPlan,
                                // v163: recorded home
                                // anchor, same line as
                                // home in every state.
                                // v180: window Y =
                                // anchor - slack (exact
                                // rect), so padding is
                                // the constant slack and
                                // content rests on the
                                // anchor line (v162).
                                // v199 A: with the SHEET
                                // up the window's Y is 0,
                                // so the padding IS the
                                // anchor — the stack's
                                // physical top is the
                                // anchor line in both
                                // geometries, and the
                                // flip lands in the same
                                // beat as the window's
                                // (syncSheetActive).
                                topPaddingDp =
                                    if (sheetActive)
                                        capsuleAnchorPx(prefs)
                                            .toFloat() / density
                                    else
                                        CAPSULE_OVERLAY_TOP_PADDING_DP,
                                // v199 C: the stack's
                                // real screen top for
                                // the height cap — the
                                // anchor line, identical
                                // in sheet and exact-rect
                                // geometry.
                                stackTopDp =
                                    capsuleAnchorPx(prefs)
                                        .toFloat() / density,
                                animateAppear =
                                    capsuleAppearAnimated(
                                        homeSurface = false,
                                        pancaked =
                                            overlayTarget ==
                                                CapsuleWindowKind
                                                    .Pancake,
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
                                    applyPhase(1, "summon")
                                    IslandState
                                        .summonOverlay() },
                                onSquashStart = { },
                                // v205 Step 0: the
                                // surface reports both
                                // settle sources through
                                // the one output.
                                onDriverSettled = { source ->
                                    // v213: attributed
                                    // to THIS window —
                                    // two surfaces are
                                    // alive now, and
                                    // only the
                                    // presenting one
                                    // (or a handoff
                                    // participant) may
                                    // drive the
                                    // applier.
                                    onSurfaceDriverSettled(
                                        view, source) },
                                // v203 (Q1): the
                                // minimised branch
                                // laid out in the
                                // sheet. Post a frame
                                // callback on the
                                // sheet's root view:
                                // it runs on the
                                // NEXT frame's
                                // animation beat, so
                                // the frame carrying
                                // that layout has
                                // been PRESENTED by
                                // the time it fires —
                                // only then may a
                                // held Morph settle
                                // shrink the sheet
                                // (CapsuleLandingGate).
                                // v205 Step 2: the
                                // gate lives inside
                                // the applier now; a
                                // completed landing
                                // releases the held
                                // Morph settle as an
                                // applier command,
                                // executed here.
                                onLandingFrame = {
                                    root?.postOnAnimation {
                                        windowApplier
                                            .onLandingFramePresented()
                                            ?.let { cmd ->
                                                executeGeometry(
                                                    cmd) } } },
                                // v212: this window's
                                // minimised-branch
                                // witness reports —
                                // the callback closes
                                // over THIS window's
                                // view, so a report is
                                // attributable to the
                                // window that produced
                                // it (the C2 presented
                                // signal must come
                                // from the NEW window,
                                // never the sheet it
                                // replaces).
                                onMinimisedBranchWitness =
                                    { witness ->
                                        onBranchWitness(
                                            view,
                                            witness) },
                                // v205 Step 2: the
                                // touch stream gates
                                // the applier — no
                                // geometry application
                                // while a stream is
                                // active; a held
                                // application flushes
                                // as a command at
                                // stream end.
                                onTouchStreamActive =
                                    { active ->
                                    // v213: attributed
                                    // to THIS window
                                    // (see the settle
                                    // report above).
                                    onSurfaceTouchStream(
                                        view, active) },
                                // Window geometry is
                                // owned solely by the
                                // window applier.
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
                                // v183: root fills the
                                // exact window, exactly
                                // as visible+solid v180.
                                rootModifier = Modifier,
                                // v189: NO onSizeChanged
                                // recorder here any more.
                                // It fed the measured-
                                // height window loop
                                // deleted above — the
                                // window is sized from
                                // the machine state and
                                // the home max cap only,
                                // never from content
                                // measured under the
                                // current window.
                                capsuleWrapperModifier =
                                    Modifier)
                        }
                    }
                }
            }
        }
        // v188 (M3 audit §7.1): this listener's
        // ONLY job is the v183 dock-edge latch.
        // The v181 pending-growth-flip block that
        // also lived here is deleted with the
        // growth gate — the visual state flips in
        // setPhase, in the same beat as the window
        // sync, never on layout landing.
        view.addOnLayoutChangeListener {
                v, _, _, _, _, _, _, _, _ ->
            // v183: latch dock edge from real
            // on-screen location once gravity has
            // placed a real-size window.
            // v207 S2: the write is governed by
            // the pure acceptance core — a layout
            // during a transition (stale dims, a
            // just-advanced posture epoch, a
            // flipping side reading, a rect off
            // the current surface) may NOT pin
            // the edge any more (the §54 wrong-
            // edge parking). The stability
            // witnesses update on every reading,
            // accepted or not.
            if (root === v) {
                val loc = IntArray(2)
                v.getLocationOnScreen(loc)
                val left = islandLeft(
                    PrefsStore.get(this))
                val epochNow =
                    FoldPostureState.epoch
                val epochChanged =
                    latchSeenPostureEpoch >= 0 &&
                        epochNow !=
                            latchSeenPostureEpoch
                val sideStable =
                    latchSeenIslandLeft == null ||
                        latchSeenIslandLeft == left
                latchSeenPostureEpoch = epochNow
                latchSeenIslandLeft = left
                val density = resources
                    .displayMetrics.density
                val surfaceWidthPx =
                    (actualSurfaceDp().first *
                        density).toInt()
                if (capsuleDockEdgeLatchAccepted(
                        widthPx = v.width,
                        appliedKind =
                            windowApplier.applied,
                        dimsStale = windowDimsStale,
                        postureEpochChanged =
                            epochChanged,
                        islandLeftStable = sideStable,
                        locationXPx = loc[0],
                        viewWidthPx = v.width,
                        surfaceWidthPx =
                            surfaceWidthPx,
                        // v226 S2-capsule: the
                        // latch is written only
                        // while this window is
                        // the presenter — a
                        // GONE sheet behind the
                        // standing window (e.g.
                        // at a raise rebuild's
                        // travelled birth
                        // placement) never
                        // rewrites it.
                        sheetPresents =
                            appliedPresenter() ==
                                CapsuleWindowPresenter
                                    .Sheet)) {
                    latchedDockEdgePx =
                        capsuleLatchedDockEdgePx(
                            loc[0], v.width, left)
                    latchedIslandLeft = left
                    // v207 S6: accepted writes
                    // are a line (rejected writes
                    // leave none — see DiagLog).
                    DiagLog.log(this,
                        capsuleLatchDiagLine(
                            latchedDockEdgePx, left,
                            loc[0], loc[1]))
                }
            } }
        root = view
        // v205 Step 4: the touch proxy exists
        // ONLY for the reply-typing span — it is
        // built here when a window is born
        // mid-reply, and syncProxyPresence keeps
        // its existence in step with the span
        // afterwards. Outside the span there is
        // no proxy window at all: the visual
        // window (touchable since v180, native
        // stream since v203) takes every touch.
        touchRoot = if (IslandState
                .replyEditing.value)
            buildProxyWindow(view) else null
        // v163: visual first, proxy above it. Both
        // fresh on raise (above the taskbar), old
        // pair removed by raiseAboveTaskbar.
        val birthParams = visualWindowParams(
            windowApplier.applied,
            overlayPhase, prefs)
        return try {
            wm.addView(view, birthParams)
            // v207 (S6): a birth's params never
            // passed through the logged apply path,
            // yet they become the next apply line's
            // "from" — the §54 phantom position.
            // Every birth is a line now.
            DiagLog.log(this,
                overlayGeometryBirthDiagLine(
                    via = birthVia,
                    width = birthParams.width,
                    height = birthParams.height,
                    x = birthParams.x,
                    y = birthParams.y,
                    gravity = birthParams.gravity,
                    applied = windowApplier.applied
                        .toString()))
            // v207 (S2 wiring): a birth is an
            // application on the current surface —
            // if a change left the fixed dims stale,
            // re-latch them now (the v151 promise;
            // pre-v207 only a sheet params build
            // ever consumed the flag, so on the
            // exact-rect kinds it could outlive the
            // transition it described, and the S2
            // latch guard reads it as a transition
            // witness).
            relatchDimsIfStale()
            try {
                touchRoot?.let { proxy ->
                    wm.addView(proxy,
                        touchProxyParams(
                            windowApplier.applied,
                            overlayPhase, prefs)) }
                // v179: persist which installed build
                // built these windows (stale proof).
                persistBuiltStamp(this)
                true
            } catch (e: Exception) {
                try { wm.removeView(view) }
                catch (e2: Exception) { }
                false
            }
        } catch (e: Exception) { false }
    }

    /** v213: build the STANDING window — the
     *  second visual window, born once per
     *  window-set generation (overlay start;
     *  again only inside rebuildWindows and
     *  the taskbar raise, with the set) and
     *  NEVER at a geometry beat. It composes
     *  the identical CapsuleSurface with the
     *  small-kind inputs fixed: expanded is
     *  always false (the sheet span is the
     *  other window's), pancaked follows the
     *  target, the top padding is the exact-
     *  rect slack constant (its window is
     *  always the exact rect), and its host
     *  contract is home's shape — the landing
     *  frame is a NO-OP (the v203 gate is fed
     *  only by the sheet window's surface,
     *  where the branch layout it waits for
     *  happens; this window's branch is laid
     *  out permanently and must never feed
     *  it), while its settle and touch-stream
     *  reports are attributed to its own view
     *  and reach the applier only while it
     *  presents (or hands off). Its branch
     *  witness feeds its own store and the
     *  handoff's presented signal.
     *  The window is born GONE: it presents
     *  nothing until a route or a refresh
     *  makes it the presenter. While hidden
     *  it still composes (the gate is the
     *  sheet window's own), so at a landing
     *  it is warm — composed, measured, its
     *  minimised branch settled — and only
     *  its first PRESENTED frame is new.
     *  Assigns miniRoot only on success;
     *  returns false (field untouched) when
     *  the add fails, so a caller swapping
     *  windows can restore the old one.
     *  v214: generalised to
     *  buildStandingWindow(kind) — the SAME
     *  builder births both standing windows
     *  (their surfaces are identical: both
     *  compose the small-kind surface from
     *  the shared target state; only the
     *  birth rect and the assigned field
     *  differ). buildMiniWindow /
     *  buildPancakeWindow are the two
     *  wrappers the call sites name. */
    private fun buildMiniWindow(): Boolean =
        buildStandingWindow(
            CapsuleWindowKind.Mini)

    /** v214: build the PANCAKE standing
     *  window (see buildMiniWindow). */
    private fun buildPancakeWindow():
            Boolean =
        buildStandingWindow(
            CapsuleWindowKind.Pancake)

    private fun buildStandingWindow(
            kind: CapsuleWindowKind):
            Boolean {
        val prefs = PrefsStore.get(this)
        val view = ComposeView(this)
        view.apply {
            setViewCompositionStrategy(
                ViewCompositionStrategy
                    .DisposeOnLifecycleDestroyed(
                        this@IslandOverlayService.lifecycle))
            setViewTreeLifecycleOwner(this@IslandOverlayService)
            setViewTreeViewModelStoreOwner(this@IslandOverlayService)
            setViewTreeSavedStateRegistryOwner(this@IslandOverlayService)
            // Born retired: a route or a
            // refresh shows it when it
            // becomes the presenter.
            visibility = View.GONE
            alpha = CAPSULE_OVERLAY_WINDOW_ALPHA
            setLayerType(View.LAYER_TYPE_NONE, null)
            setContent {
                val theme = remember(prefs.colourScheme,
                    prefs.elementDarkness, prefs.materialYouPalette,
                    prefs.materialYouMode, prefs.backgroundTint, prefs.themeMode, prefs.reduceTransparency) {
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
                        backgroundTint = prefs.backgroundTint, themeMode = prefs.themeMode, reduceTransparency = prefs.reduceTransparency) }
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
                        // The same recompose
                        // trigger as the sheet
                        // window's (fold/rotate
                        // re-derives side/anchor
                        // in the same
                        // composition).
                        val surface = surfaceTick
                        @Suppress("UNUSED_EXPRESSION") surface
                        // NO CapsuleIntentProbe
                        // here: the probe is the
                        // sheet window's (one
                        // derivation, one
                        // writer); this surface
                        // only READS the state
                        // it publishes, through
                        // the gate below.
                        if (overlayTarget !=
                                CapsuleWindowKind.Hidden &&
                            (IslandState.events.value.isNotEmpty() ||
                                CapsuleIntentState.shown ||
                                IslandState.undoDismissActive(
                                    System.currentTimeMillis())) &&
                            !IslandState.launcherForeground.value &&
                            !IslandState.settingsForeground.value &&
                            !IslandState.vaultForeground.value) {
                            val islandLeft = islandLeft(prefs)
                            val surfaceDp =
                                physicalSurfaceDp()
                            val density = resources
                                .displayMetrics.density
                            val miniPlan =
                                currentMiniPlan()
                            CapsuleSurface(prefs,
                                islandLeft = islandLeft,
                                // The standing
                                // window never
                                // serves the sheet
                                // span: its surface
                                // is the small
                                // capsule, always.
                                expanded = false,
                                pancaked =
                                    overlayTarget ==
                                        CapsuleWindowKind
                                            .Pancake,
                                miniWidthDp = miniPlan
                                    .layout.containerWidthDp,
                                hostMiniPlan = miniPlan,
                                // Always the exact
                                // rect: the padding
                                // is the constant
                                // slack and the
                                // content rests on
                                // the anchor line
                                // (v162/v180).
                                topPaddingDp =
                                    CAPSULE_OVERLAY_TOP_PADDING_DP,
                                stackTopDp =
                                    capsuleAnchorPx(prefs)
                                        .toFloat() / density,
                                animateAppear =
                                    capsuleAppearAnimated(
                                        homeSurface = false,
                                        pancaked =
                                            overlayTarget ==
                                                CapsuleWindowKind
                                                    .Pancake,
                                        overlayAppear =
                                            IslandState
                                                .overlayAppearAnimated
                                                .value,
                                        suppressAppear =
                                            suppressAppear),
                                homeSurface = false,
                                onSummon = {
                                    leaveLauncherAtMs = 0L
                                    applyPhase(1, "summon")
                                    IslandState
                                        .summonOverlay() },
                                onSquashStart = { },
                                onDriverSettled = { source ->
                                    onSurfaceDriverSettled(
                                        view, source) },
                                // NO-OP, deliberately:
                                // the landing gate
                                // is fed ONLY by
                                // the sheet window's
                                // surface (the
                                // branch layout in
                                // sheet geometry it
                                // exists to wait
                                // for). This
                                // window's branch
                                // is laid out
                                // permanently; its
                                // reports would
                                // complete the gate
                                // on the wrong
                                // window's frame.
                                onLandingFrame = { },
                                onMinimisedBranchWitness =
                                    { witness ->
                                        onBranchWitness(
                                            view,
                                            witness) },
                                onTouchStreamActive =
                                    { active ->
                                    onSurfaceTouchStream(
                                        view, active) },
                                onExpandedChange = { },
                                surfaceWidthDp =
                                    surfaceDp.first,
                                surfaceHeightDp =
                                    surfaceDp.second,
                                rootModifier = Modifier,
                                capsuleWrapperModifier =
                                    Modifier)
                        }
                    }
                }
            }
        }
        // v214: each standing window is born
        // at its OWN kind's rect (v213's one
        // window took the applied small
        // kind's). A rebuild during the
        // other kind's span leaves this
        // window hidden at its own rect; its
        // next route syncs it while hidden
        // before any show, exactly as the
        // landing/show paths already do, so
        // the birth rect is never presented
        // stale.
        val birthKind = kind
        val birthParams = standingWindowParams(
            birthKind, overlayPhase, prefs)
        return try {
            wm.addView(view, birthParams)
            DiagLog.log(this,
                overlayGeometryBirthDiagLine(
                    via = if (kind ==
                            CapsuleWindowKind
                                .Pancake)
                        "standing-pancake"
                    else "standing",
                    width = birthParams.width,
                    height = birthParams.height,
                    x = birthParams.x,
                    y = birthParams.y,
                    gravity = birthParams.gravity,
                    applied = birthKind.toString()))
            if (kind ==
                    CapsuleWindowKind.Pancake)
                pancakeRoot = view
            else miniRoot = view
            true
        } catch (e: Exception) { false }
    }

    /** v205 Step 4: build the reply-typing
     *  span's touch proxy. The listener is the
     *  v163/v110 one, unchanged — for the span
     *  it exists, the visual window is back on
     *  the exact rect with the keyboard up, and
     *  the proxy forwards the stream into it
     *  (plus the ACTION_OUTSIDE retract and the
     *  pancake fallback). What changed is only
     *  its LIFETIME: pre-v205 the window existed
     *  for the service's whole life, parked at
     *  1x1 outside this span. */
    private fun buildProxyWindow(view: View):
            View {
        // v163: transparent touch proxy, exactly
        // the visible capsule rect, above the
        // NOT_TOUCHABLE visual window. Capsule taps
        // land here and are forwarded into the
        // visual CapsuleRoot at the same physical
        // pixels; taps outside the rect never reach
        // either window and go to the app below.
        val proxy = View(this).apply {
            setBackgroundColor(
                android.graphics.Color.TRANSPARENT)
            isFocusable = false
            importantForAccessibility =
                View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        // v110: pancake touch fallback — if Compose
        // hit-testing misses the sliver
        // (graphicsLayer/clip), the proxy itself
        // still summons on tap/inward swipe (the
        // proven v158-v162 path, unchanged).
        var pancakeDownX = 0f; var pancakeDownY = 0f
        var pancakeDownAt = 0L; var pancakeFired = false
        proxy.setOnTouchListener { _, ev ->
            // v153/v163: outside tap while expanded
            // retracts to minimised (taps outside
            // the proxy rect arrive only as
            // ACTION_OUTSIDE; reply typing exempt
            // via the same guard the catcher uses).
            // The tap itself still reaches the app
            // underneath; after the retract the
            // proxy is pill-sized and every other
            // tap passes as before.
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
            } else if (overlayTarget !=
                    CapsuleWindowKind.Pancake) {
                // v163: forward the whole stream
                // into the visual CapsuleRoot.
                // Offset from both windows' real
                // on-screen locations, cached at
                // DOWN for the whole gesture.
                if (ev.actionMasked ==
                        android.view.MotionEvent
                            .ACTION_DOWN) {
                    val pl = IntArray(2)
                    val vl = IntArray(2)
                    proxy.getLocationOnScreen(pl)
                    view.getLocationOnScreen(vl)
                    val (dx, dy) =
                        capsuleForwardOffsetPx(
                            pl[0], pl[1], vl[0], vl[1])
                    forwardDx = dx; forwardDy = dy
                }
                val copy = android.view.MotionEvent
                    .obtain(ev)
                copy.offsetLocation(
                    forwardDx.toFloat(),
                    forwardDy.toFloat())
                try { view.dispatchTouchEvent(copy) }
                catch (e: Exception) { }
                copy.recycle()
                true
            } else {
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
                            applyPhase(1, "summon")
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
                                applyPhase(1, "summon")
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
        // v110/v163: gesture-exclusion rect on the
        // touch proxy (the window that receives
        // touches) on every layout with real size —
        // post could run at 0/old size and leave an
        // empty rect, and the system back gesture
        // then pilfered every pancake tap/swipe.
        proxy.addOnLayoutChangeListener { v, _, _, _,
                _, _, _, _, _ ->
            if (v.width > 0 && v.height > 0)
                applyCapsuleExclusion(v, overlayPhase)
        }
        return proxy
    }

    /** v205 Step 4: keep the proxy's existence
     *  in step with the reply-typing span.
     *  Called on every refresh — the reply
     *  collector in onCreate routes every
     *  replyEditing flip through refresh, so
     *  the span's edges land here on their own
     *  beat. Creating a window mid-episode is
     *  the raise/rebuild pattern this host
     *  already uses; removing it is a plain
     *  removeView. */
    private fun syncProxyPresence() {
        // v213: the proxy is the SHEET
        // window's reply-typing span, and
        // only that window's. While the
        // standing window presents, no proxy
        // may exist (a reply span cannot
        // begin at a small kind — it is
        // entered from the expanded card);
        // if one somehow outlives its span
        // into a standing span, remove it.
        if (standingPresents) {
            val proxy = touchRoot
            if (proxy != null) {
                touchRoot = null
                try { wm.removeView(proxy) }
                catch (e: Exception) { }
            }
            return
        }
        val replying = IslandState
            .replyEditing.value
        if (replying && touchRoot == null) {
            val view = root ?: return
            val prefs = PrefsStore.get(this)
            val proxy = buildProxyWindow(view)
            touchRoot = proxy
            try {
                wm.addView(proxy, touchProxyParams(
                    windowApplier.applied,
                    overlayPhase, prefs))
                proxy.visibility =
                    if (capsuleOverlayVisible(
                            overlayPhase,
                            IslandState
                                .launcherForeground
                                .value,
                            IslandState
                                .settingsForeground
                                .value,
                            IslandState
                                .vaultForeground
                                .value))
                        View.VISIBLE else View.GONE
            } catch (e: Exception) {
                touchRoot = null
            }
        } else if (!replying && touchRoot != null) {
            val proxy = touchRoot
            touchRoot = null
            try { wm.removeView(proxy) }
            catch (e: Exception) { }
        }
    }

    /** v135: exclusion rect = bubble/handle area
     *  only, per-edge ledger <=200dp, cleared when
     *  hidden or while replying (keyboard up). The
     *  expanded full-display window no longer
     *  requests whole-window exclusion. */
    private fun applyCapsuleExclusion(view: View,
            phase: Int,
            // v199 A: content top inside THIS view.
            // Proxy-local default is the constant
            // slack (v162/v163); the full-screen
            // sheet passes the real anchor.
            anchorTopDp: Float =
                CAPSULE_OVERLAY_TOP_SLACK_DP) {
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
                    overlayTarget ==
                        CapsuleWindowKind.Expanded,
                replying = IslandState.replyEditing.value,
                islandLeft = islandLeft(prefs),
                windowWidthDp = view.width / density,
                windowHeightDp = view.height / density,
                anchorTopDp = anchorTopDp,
                // v209 (S1): the published plan,
                // as at every overlay consumer.
                miniWidthDp = currentMiniPlan()
                    .layout.containerWidthDp)
            view.systemGestureExclusionRects = rects.map { r ->
                android.graphics.Rect(
                    (r.left * density).toInt(),
                    (r.top * density).toInt(),
                    (r.right * density).toInt(),
                    (r.bottom * density).toInt()) }
        } catch (e: Exception) { }
    }

    // v205 Step 2: kindOf is DELETED — the
    // applier works in window kinds end to end;
    // no machine state remains to translate.

    /** v213: the presenter of the applier's
     *  APPLIED kind, as the windows actually
     *  stand: Expanded is the sheet window's;
     *  a small kind is the standing window's
     *  only while it actually presents
     *  (standingPresents) — after a fallback
     *  landing the sheet window presents
     *  Mini, and this reading must say so;
     *  Hidden is nobody's. */
    private fun appliedPresenter():
            CapsuleWindowPresenter =
        when (windowApplier.applied) {
            CapsuleWindowKind.Expanded ->
                CapsuleWindowPresenter.Sheet
            CapsuleWindowKind.Mini ->
                if (standingPresents)
                    CapsuleWindowPresenter
                        .StandingMini
                else CapsuleWindowPresenter
                    .Sheet
            CapsuleWindowKind.Pancake ->
                if (standingPresents)
                    CapsuleWindowPresenter
                        .StandingPancake
                else CapsuleWindowPresenter
                    .Sheet
            CapsuleWindowKind.Hidden ->
                CapsuleWindowPresenter.None
        }

    /** v213: the view currently presenting
     *  the applied kind, or null at Hidden.
     *  v214: the standing presenters map to
     *  their own windows. */
    private fun presentingView(): View? =
        when (appliedPresenter()) {
            CapsuleWindowPresenter.Sheet -> root
            CapsuleWindowPresenter
                .StandingMini -> miniRoot
            CapsuleWindowPresenter
                .StandingPancake -> pancakeRoot
            CapsuleWindowPresenter.None -> null
        }

    /** v213: may [view]'s surface drive the
     *  applier (settle / touch-stream
     *  reports)? Two surfaces are alive from
     *  this build on, composing the same
     *  state; the applier's bookkeeping is
     *  single-surface (one accepted settle
     *  per episode, one landing gate), so
     *  exactly one surface may feed it at a
     *  time: the presenting window's — plus,
     *  during a handoff's overlap, BOTH
     *  participants' (the incoming window's
     *  drivers start in the show beat; its
     *  reports in the overlap frames are
     *  the presenter's own motion arriving,
     *  and the applier's duplicate rule
     *  no-ops any double report). A retired
     *  window's surface is idle by
     *  construction (its drivers' inputs
     *  are static), so the gate costs
     *  nothing and closes the one channel
     *  by which a hidden composition could
     *  release a shrink on the wrong
     *  window's evidence. */
    private fun surfaceMayDrive(
            view: View): Boolean {
        if (view === handoffPresentedView ||
                view === handoffRetireView)
            return true
        return view === presentingView()
    }

    /** v213: a surface's driver-settle
     *  report, attributed to its window.
     *  Dropped unless the window may drive
     *  (above); forwarded untouched
     *  otherwise — the applier's ownership
     *  and duplicate rules are unchanged. */
    private fun onSurfaceDriverSettled(
            view: View,
            source: CapsuleSettleSource) {
        if (!surfaceMayDrive(view)) return
        onDriverSettled(source)
    }

    /** v213: a surface's touch-stream
     *  report, attributed to its window.
     *  The OPENING report is gated like a
     *  settle's; the CLOSING report is
     *  accepted from whichever window
     *  opened the stream the applier is
     *  gated on (touchStreamSource), even
     *  if that window stopped presenting
     *  mid-stream — a swallowed close
     *  would wedge the applier's gate
     *  shut. Forwards to the applier
     *  exactly as the pre-v213 lambda did. */
    private fun onSurfaceTouchStream(
            view: View, active: Boolean) {
        if (active) {
            if (!surfaceMayDrive(view)) return
            touchStreamSource = view
        } else {
            if (touchStreamSource !== view)
                return
            touchStreamSource = null
        }
        windowApplier.onTouchStreamActive(
            active)?.let { cmd ->
                executeGeometry(cmd) }
    }

    /** v213: a window set rebuild is about
     *  to dispose [view] (or the service is
     *  being torn down): if the applier's
     *  touch gate is held by a stream from
     *  that window, the stream's close can
     *  never arrive — forward it now, so
     *  the gate cannot wedge shut behind a
     *  dead surface. Called only at beats
     *  where a geometry flush is safe (a
     *  fresh window already stands). */
    private fun resetTouchStreamFrom(
            view: View?) {
        if (view == null ||
                touchStreamSource !== view)
            return
        touchStreamSource = null
        windowApplier.onTouchStreamActive(
            false)?.let { cmd ->
                executeGeometry(cmd) }
    }

    /** v205 Step 2: driver completion report
     *  from the surface (its onDriverSettled
     *  output). The applier decides: an
     *  unaccepted or duplicate report is a
     *  full no-op (v188's ownership rule,
     *  re-homed in capsuleSettleAcceptedForKind);
     *  the Expanded -> Mini Morph settle is
     *  additionally held for the LANDING (the
     *  v203 gate, inside the applier now: the
     *  held settle is released by the
     *  presented-frame callback in the
     *  composition, not by re-entering here);
     *  and no command is issued while a touch
     *  stream is active — it flushes at
     *  stream end. An issued command applies
     *  SYNCHRONOUSLY in this beat through
     *  executeGeometry, so the shrink lands
     *  with the morph-end content swap —
     *  retraction is one act again, like
     *  home. No timer ever shrinks the
     *  window. A queued raise runs only when
     *  no further segment is owed. */
    private fun onDriverSettled(
            source: CapsuleSettleSource) {
        val cmd = windowApplier
            .onDriverSettled(source) ?: return
        executeGeometry(cmd)
        if (windowApplier.transitioning) return
        if (pendingRaise) {
            pendingRaise = false
            raiseAboveTaskbar()
        }
    }

    /** v205 Step 3: dwell lives in the
     *  arbiter (CapsuleDwellArbiter — the
     *  machine's dwell half, re-homed before
     *  its deletion). Minimised over apps
     *  dwells to the pancake at the show-until
     *  deadline (armed at morph landing by
     *  IslandState, v146); expanded wakes at
     *  the auto-minimise deadline (the shared
     *  SideIsland effect flips the mode,
     *  exactly as home). The coroutine is a
     *  wakeup only: it presents its token and
     *  the arbiter decides; stale wakeups
     *  no-op (v161: a same-arm returns the
     *  live token, so refreshes cannot
     *  postpone the dwell). Ringing stays
     *  full; Undo keeps the window alive. */
    private fun armDwell(
            target: CapsuleWindowKind) {
        if ((target != CapsuleWindowKind.Mini &&
                target !=
                    CapsuleWindowKind.Expanded) ||
                IslandState.undoDismissActive(
                    System.currentTimeMillis()) ||
                IslandState.events.value.any {
                    capsuleCallStaysFull(it.isCall,
                        it.callRinging) }) {
            dwellArbiter.clear()
            dwellWakeup?.cancel()
            dwellWakeupToken = -1L
            return
        }
        val expanded = target ==
            CapsuleWindowKind.Expanded
        val deadline = if (expanded)
            IslandState.autoMinimiseAtMs.value
        else IslandState.overlayShowUntilMs.value
        if (deadline <= 0L) {
            dwellArbiter.clear()
            dwellWakeup?.cancel()
            dwellWakeupToken = -1L
            return
        }
        val dwellTarget = if (expanded)
            CapsuleWindowKind.Expanded
        else CapsuleWindowKind.Pancake
        val token = dwellArbiter.arm(deadline,
            dwellTarget)
        // v207 S5: the dwell witness — an arm
        // or a replacement is a DiagLog line
        // (an unchanged re-arm is not: refresh
        // re-arms on every emission). IslandState
        // deadline replacements (a busy shade
        // re-writing overlayShowUntilMs) surface
        // here as REPLACED at the next refresh —
        // the evidence the §54 ~70s dwell lacked.
        // Instrumentation only: the arm above is
        // byte-identical to v206's.
        dwellArbiter.lastArmReport?.let { report ->
            if (report.outcome !=
                    DwellArmOutcome.UNCHANGED)
                DiagLog.log(this,
                    capsuleDwellArmDiagLine(
                        report.outcome,
                        report.deadlineMs,
                        report.target.toString(),
                        if (expanded) "autoMinimise"
                        else "overlayShowUntil"))
        }
        if (token == dwellWakeupToken) return
        dwellWakeupToken = token
        dwellWakeup?.cancel()
        dwellWakeup = scope.launch {
            delay((deadline -
                System.currentTimeMillis())
                .coerceAtLeast(0L) + 60L)
            if (dwellArbiter.due(token,
                    System.currentTimeMillis())
                != null)
                refresh()
        }
    }

    /** v163: apply params only when something
     *  actually differs — an identical
     *  updateViewLayout is still a window
     *  traversal step home never has.
     *  v205 (Step 2): this function is called
     *  ONLY from executeGeometry, executing a
     *  CapsuleWindowApplier command — the
     *  applier is the only path to the window.
     *  v204's DiagLog entry is extended per
     *  the rewrite design: EVERY visual-window
     *  application is recorded (any mode) with
     *  the applier's beat (via), target and
     *  applied kind — the parity checker: a
     *  correct overlay shows applications only
     *  at sanctioned beats. The proxy window
     *  passes no via and is never logged. */
    private fun syncWindowParams(
            view: View,
            want: WindowManager.LayoutParams,
            diagVia: String? = null,
            diagTarget: String = "",
            diagApplied: String = "",
            diagSheet: Boolean = false,
            diagIslandLeft: Boolean = false) {
        val params = view.layoutParams
            as? WindowManager.LayoutParams ?: return
        if (params.flags == want.flags &&
            params.width == want.width &&
            params.height == want.height &&
            params.y == want.y && params.x == want.x &&
            params.gravity == want.gravity &&
            params.fitInsetsTypes ==
                want.fitInsetsTypes &&
            params.type == want.type &&
            params.softInputMode == want.softInputMode &&
            params.alpha == want.alpha &&
            params.blurBehindRadius ==
                want.blurBehindRadius &&
            params.dimAmount == want.dimAmount &&
            params.format == want.format) return
        if (diagVia != null)
            DiagLog.log(this,
                overlayGeometryDiagLine(
                    via = diagVia,
                    oldWidth = params.width,
                    oldHeight = params.height,
                    oldX = params.x,
                    oldY = params.y,
                    newWidth = want.width,
                    newHeight = want.height,
                    newX = want.x,
                    newY = want.y,
                    target = diagTarget,
                    applied = diagApplied,
                    sheet = diagSheet,
                    gravity = want.gravity,
                    islandLeft = diagIslandLeft,
                    latchedEdgePx = latchedDockEdgePx,
                    stale = windowDimsStale,
                    postureEpoch = FoldPostureState.epoch))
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
        params.dimAmount = want.dimAmount
        params.format = want.format
        try { wm.updateViewLayout(view, params) }
        catch (e: Exception) {
            // v207 (S6): the catch stays, the
            // silence goes. A failed update left
            // the params object holding values the
            // window never took, and the next apply
            // line inherited them as its "from" —
            // one of the §54 phantom-position
            // channels. A failure is now a line.
            DiagLog.log(this,
                "overlay-geometry updateViewLayout" +
                    " FAILED via=${diagVia ?: "sync"}" +
                    " ${want.width}x${want.height}" +
                    "@${want.x},${want.y}" +
                    " error=${e.javaClass.simpleName}")
        }
    }

    /** v205 Step 2: THE one driver funnel —
     *  the setPhase funnel and the motion
     *  machine's geometry role are replaced by
     *  the window applier. Every refresh /
     *  summon / crossing derives the TARGET
     *  (Step 1's one representation) and hands
     *  the applier the geometry latch computed
     *  from the same readings the params
     *  builders consume; the applier alone
     *  decides whether geometry may be applied
     *  in this beat (growth in the flip beat, a
     *  shrink only at its earned settle /
     *  landing, nothing while a touch stream
     *  is active), and executeGeometry is the
     *  only code that touches the windows.
     *  Visibility, the anchor recompose, the
     *  gesture exclusions and the dwell arm
     *  stay host duties and run on every call,
     *  exactly as the old funnel ran them. */
    private fun applyTarget(
            target: CapsuleWindowKind,
            via: String) {
        val previous = overlayTarget
        // v51: no early return on same target —
        // visibility/flags are re-synced every
        // call, so a hidden window can never
        // stay touchable over the launcher.
        if (target != previous)
            suppressAppear = target ==
                CapsuleWindowKind.Pancake ||
                previous ==
                    CapsuleWindowKind.Pancake
        // v205 Step 3: a real target change
        // invalidates armed dwell tokens, as
        // the deleted machine's goTo did.
        if (target != previous)
            dwellArbiter.invalidate()
        overlayTarget = target
        val prefs = PrefsStore.get(this)
        val cmd = windowApplier.onTarget(
            geometryKey(target, prefs), via)
        if (cmd != null) executeGeometry(cmd)
        val view = root ?: return
        // v169: GONE on launcher/Settings —
        // empty composition alone let the
        // pancake show over home. v199 E: GONE
        // while Intent Vault is foreground too —
        // visibility only, the target/applier
        // state is untouched, so leaving the
        // Vault restores exactly what was up.
        val visible = capsuleOverlayVisible(
            overlayPhase,
            IslandState.launcherForeground.value,
            IslandState.settingsForeground.value,
            IslandState.vaultForeground.value)
        // v213: visibility follows the
        // PRESENTER of the applied kind —
        // the sheet window shows only on
        // its own span, the standing window
        // only on its own, and at Hidden
        // neither does. While a retirement
        // is armed (a C2 deferral or a
        // handoff overlap) the two windows'
        // visibility is the retirement's
        // own business — both are up by
        // design — and this sync stands
        // aside until it completes; the
        // composition gate inside each
        // window still closes over the
        // launcher / Settings / Vault, so
        // nothing can render there in the
        // overlap's frames either.
        if (!presentBeforeRemove.isArmed) {
            val presenter = appliedPresenter()
            view.visibility = if (visible &&
                    presenter ==
                        CapsuleWindowPresenter
                            .Sheet)
                View.VISIBLE else View.GONE
            miniRoot?.let { mini ->
                mini.visibility = if (visible &&
                        presenter ==
                            CapsuleWindowPresenter
                                .StandingMini)
                    View.VISIBLE else View.GONE
            }
            // v214: the pancake standing
            // window shows only on its own
            // span, on the same terms.
            pancakeRoot?.let { pancake ->
                pancake.visibility =
                    if (visible &&
                        presenter ==
                            CapsuleWindowPresenter
                                .StandingPancake)
                        View.VISIBLE
                    else View.GONE
            }
            touchRoot?.let { proxy ->
                proxy.visibility = view.visibility
            }
        }
        // Anchor moved (home recorded a new top /
        // posture clamp): recompose the padding.
        val anchorPx = capsuleAnchorPx(prefs)
        if (anchorPx != lastAnchorPx) {
            lastAnchorPx = anchorPx
            surfaceTick++
        }
        // v109 root cause: pancake flush in the
        // back-gesture inset with no exclusion —
        // system pilfered tap/swipe. Mirror the
        // taskbar trigger on the touch proxy
        // while it exists, and on the VISUAL
        // window, which takes the touches in
        // every kind now (v203 Q2) — at the real
        // anchor while the sheet is up, the
        // exact-rect slack otherwise.
        touchRoot?.let { proxy ->
            proxy.post {
                applyCapsuleExclusion(proxy,
                    overlayPhase) } }
        view.post {
            applyCapsuleExclusion(view,
                overlayPhase,
                if (sheetActive)
                    capsuleAnchorPx(prefs)
                        .toFloat() /
                        resources.displayMetrics
                            .density
                else
                    CAPSULE_OVERLAY_TOP_SLACK_DP) }
        // v213: the standing window takes
        // the touches at the small kinds —
        // its gesture exclusion is its own
        // (the exact-rect slack reading,
        // always: its content top inside the
        // window is the slack by design).
        // v214: whichever standing window
        // presents takes the exclusion (the
        // presenting view, when it is one of
        // the standing pair).
        presentingView()?.let { presenter ->
            if (presenter === miniRoot ||
                    presenter === pancakeRoot)
                presenter.post {
                    applyCapsuleExclusion(
                        presenter,
                        overlayPhase) } }
        armDwell(target)
    }

    /** The legacy Int entry points (summon,
     *  raise, rebuild) derive their target
     *  through the same mapping refresh uses. */
    private fun applyPhase(phase: Int,
            via: String) {
        applyTarget(capsuleWindowKindForPhase(
            phase, IslandState.mode.value ==
                CapsuleMode.Expanded), via)
    }

    /** The geometry latch for [target]: every
     *  input the window geometry is a function
     *  of, read in this beat from the same
     *  sources the params builders read. */
    private fun geometryKey(
            target: CapsuleWindowKind,
            prefs: Prefs): CapsuleGeometryKey {
        val replying =
            IslandState.replyEditing.value
        val (surfaceWDp, surfaceHDp) =
            actualSurfaceDp()
        return CapsuleGeometryKey(
            kind = target,
            sheet = capsuleWindowIsSheet(target) &&
                !replying,
            replying = replying,
            // v209 (S1): the beat's ONE
            // derivation, published here — the
            // latch and every other consumer
            // of this beat read the same plan.
            miniWidthDp = publishMiniPlan()
                .layout.containerWidthDp,
            anchorPx = capsuleAnchorPx(prefs),
            surfaceWDp = surfaceWDp,
            surfaceHDp = surfaceHDp,
            undoActive = IslandState
                .undoDismissActive(
                    System.currentTimeMillis()),
            islandLeft = islandLeft(prefs))
    }

    /** v212: ONE minimised-branch witness
     *  report, from the composition of the
     *  window [view] (buildWindow wires each
     *  window's own view into its callback, so
     *  a report is attributable to the window
     *  that produced it). The host converts
     *  the branch's window-coordinate rect to
     *  its on-screen rect (the reporting
     *  window's own on-screen location + the
     *  branch offset), stores the report for
     *  the apply/removal beats, leaves the
     *  witness line, and — when the report is
     *  the C2 deferral's presented signal
     *  (armed, from the pair's NEW window,
     *  non-empty rect) — posts the removal of
     *  the old sheet to the next frame beat
     *  of that same window: the v203
     *  presented-frame idiom (the frame
     *  carrying this layout has been
     *  presented by the time the beat fires),
     *  the closest honest "laid out AND
     *  drawn" signal this tree offers. Its
     *  limit, stated: postOnAnimation proves
     *  a frame beat ran on that window after
     *  the layout — the same evidence the
     *  landing gate has trusted since v203 —
     *  not a SurfaceFlinger commit receipt. */
    private fun onBranchWitness(
            view: View,
            witness: CapsuleBranchWitness) {
        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        // v213: the report is stored against
        // the window that produced it — the
        // sheet window's store (the v212
        // fields) or the standing window's
        // own — so a witness line about one
        // window can never carry the other
        // window's content rect.
        if (view === miniRoot) {
            lastMiniBranchWitness = witness
            lastMiniBranchScreenRect =
                intArrayOf(
                    loc[0] + witness.windowX,
                    loc[1] + witness.windowY,
                    witness.width, witness.height)
        } else if (view === pancakeRoot) {
            // v214: the pancake standing
            // window's own store.
            lastPancakeBranchWitness = witness
            lastPancakeBranchScreenRect =
                intArrayOf(
                    loc[0] + witness.windowX,
                    loc[1] + witness.windowY,
                    witness.width, witness.height)
        } else {
            lastBranchWitness = witness
            lastBranchWitnessView = view
            lastBranchScreenRect = intArrayOf(
                loc[0] + witness.windowX,
                loc[1] + witness.windowY,
                witness.width, witness.height)
        }
        emitContentWitness("branch", view)
        if (presentBeforeRemove.isArmed &&
                view === pendingPresentedView &&
                witness.width > 0 &&
                witness.height > 0) {
            view.postOnAnimation {
                if (presentBeforeRemove
                        .onPresented())
                    completePendingRemoval(
                        "presented") }
        } else if (presentBeforeRemove
                .isArmed &&
                view === handoffPresentedView &&
                witness.width > 0 &&
                witness.height > 0) {
            // v213: the HANDOFF's presented
            // signal — the same definition
            // as C2's (the incoming window's
            // minimised branch laid out,
            // then one frame beat on that
            // window), sourced from the
            // window that was just shown:
            // for a landing that is the
            // standing window (warm — its
            // branch has been laid out in
            // composition all along, and the
            // layout at its first presented
            // frame is the report that
            // matters); for an expansion it
            // is the sheet window, whose
            // morph composes the minimised
            // branch at the pill's bounds.
            view.postOnAnimation {
                if (presentBeforeRemove
                        .onPresented())
                    completeHandoff(
                        "presented") }
        }
    }

    /** v212: leave the content-witness line
     *  (capsuleContentWitnessDiagLine) for
     *  this beat: the last branch report's
     *  on-screen rect + state, beside the
     *  CURRENT root window's own frame rect
     *  (or [frameView]'s, when a caller names
     *  the window the beat belongs to — the
     *  branch beat itself, whose window may
     *  not be the current root during a C2
     *  overlap). Instrumentation only: reads
     *  locations, changes no decision. */
    private fun emitContentWitness(
            trigger: String,
            frameView: View? = null,
            appliedRect: IntArray? = null) {
        val frame = frameView ?: root ?: return
        val loc = IntArray(2)
        frame.getLocationOnScreen(loc)
        // v213: the content rect and state
        // are the FRAME window's own last
        // branch report (its store — see
        // onBranchWitness), never the other
        // window's. v214: three stores now
        // (sheet / mini / pancake).
        val isMini = frame === miniRoot
        val isPancake = frame === pancakeRoot
        val rect = when {
            isMini -> lastMiniBranchScreenRect
            isPancake ->
                lastPancakeBranchScreenRect
            else -> lastBranchScreenRect
        }
        // v214: an apply line carries the
        // rect the apply SET (appliedRect,
        // passed for explicit-X params)
        // instead of the frame's live
        // location/size: in the same beat
        // the live values still read the
        // PRE-apply frame (the relayout
        // traversal has not run) — the
        // one-beat lag that made every v213
        // settle line report the old
        // window. Lines without an apply
        // (branch / presented beats) keep
        // the live reading.
        DiagLog.log(this,
            capsuleContentWitnessDiagLine(
                trigger = trigger,
                contentX = rect?.get(0),
                contentY = rect?.get(1),
                contentW = rect?.get(2),
                contentH = rect?.get(3),
                windowX = appliedRect?.get(0)
                    ?: loc[0],
                windowY = appliedRect?.get(1)
                    ?: loc[1],
                windowW = appliedRect?.get(2)
                    ?: frame.width,
                windowH = appliedRect?.get(3)
                    ?: frame.height,
                sheet = sheetActive,
                witness = when {
                    isMini ->
                        lastMiniBranchWitness
                    isPancake ->
                        lastPancakeBranchWitness
                    else -> lastBranchWitness
                }))
    }

    /** v212 C2: issue the deferred removal
     *  of the old sheet pair (dispose +
     *  removeView, the rebuild executor's
     *  own order) and leave the witness line
     *  for the removal beat. Called ONLY by
     *  the beats the pure core licenses: the
     *  presented signal (at=presented) or a
     *  flush (at=flush). The core has already
     *  disarmed by the time this runs, so the
     *  removal issues exactly once. */
    private fun completePendingRemoval(
            trigger: String) {
        val old = pendingRemovalView ?: return
        val oldTouch = pendingRemovalTouch
        pendingRemovalView = null
        pendingRemovalTouch = null
        pendingPresentedView = null
        try { old.disposeComposition() }
        catch (e: Exception) { }
        try { wm.removeView(old) }
        catch (e: Exception) { }
        oldTouch?.let {
            try { wm.removeView(it) }
            catch (e: Exception) { } }
        emitContentWitness(trigger)
    }

    /** v213: complete a HANDOFF: the
     *  outgoing window RETIRES — hidden,
     *  never removed (it stays alive, warm,
     *  for its next span) — and the
     *  presenter bookkeeping flips to the
     *  incoming window. Called ONLY by the
     *  beats the pure core licenses: the
     *  incoming window's presented signal
     *  (at=presented), a handoff's
     *  frame-beat fallback (at=framebeat —
     *  the expansion's and, from v218, the
     *  landing's), or a flush (at=flush).
     *  The core has
     *  already disarmed by the time this
     *  runs, so the retirement issues
     *  exactly once. The witness line for
     *  the beat is framed on the INCOMING
     *  window: its content rect is the one
     *  that must read continuous across
     *  the handoff. */
    private fun completeHandoff(
            trigger: String) {
        val retiring = handoffRetireView
            ?: return
        val incoming = handoffPresentedView
        handoffRetireView = null
        handoffPresentedView = null
        retiring.visibility = View.GONE
        // The sheet span ends when the
        // sheet window retires (its
        // composition's padding input
        // follows — the flip is deferred
        // to this beat on a landing, so
        // the overlap's frames kept the
        // landed pill on the anchor line).
        if (retiring === root)
            sheetActive = false
        // v214: ONE assignment, computed
        // from the incoming window: the
        // standing set presents iff the
        // incoming window is one of its
        // pair. (v213's two conditional
        // writes assumed the incoming is
        // never itself a standing window
        // while the outgoing also is — a
        // standing -> standing handoff
        // (SmallHandoff) would have set
        // the flag true and then cleared
        // it again in the same beat.)
        standingPresents =
            incoming === miniRoot ||
                incoming === pancakeRoot
        emitContentWitness(trigger, incoming)
    }

    /** v212 C2: a superseding beat (a new
     *  geometry command, a window rebuild,
     *  teardown) cannot leave the deferred
     *  sheet standing: if the core still
     *  holds an unissued removal, issue it
     *  now. No-op when nothing is armed.
     *  v213: THE one flush for the shared
     *  core — it completes whichever
     *  retirement the core currently holds:
     *  C2's deferred REMOVAL (the fallback
     *  path's) or a handoff's deferred
     *  RETIREMENT. One core, one flush,
     *  every superseding beat: the two
     *  consumers can never be armed at
     *  once, and no beat can consume the
     *  flush on the wrong one's behalf. */
    private fun flushPendingRetirements() {
        if (!presentBeforeRemove.flush())
            return
        if (pendingRemovalView != null)
            completePendingRemoval("flush")
        else if (handoffRetireView != null)
            completeHandoff("flush")
    }

    /** Execute ONE applier command: the sheet
     *  flag flips in the same beat as the
     *  window it mirrors (the v199 A rule, now
     *  applier-owned), then the window is taken
     *  to the applied kind by ONE of the two
     *  executors capsuleGeometryNeedsRebuild
     *  routes between (v207 S1): a fresh birth
     *  at the new geometry, or the in-place
     *  sync. This remains the ONLY caller of
     *  syncWindowParams — the only path from
     *  this host to updateViewLayout.
     *  v213: BEFORE those executors, the pure
     *  route (capsuleWindowRoute) decides
     *  WHICH window the command belongs to.
     *  A route the standing window serves is
     *  executed on it (a handoff between the
     *  windows, an in-place sync inside its
     *  span, a show, a retire); the SheetPath
     *  — every journey the standing window
     *  cannot serve — falls through to the
     *  v212 body below, verbatim. On the one
     *  route where the sheet flag's flip is
     *  deferred (the landing handoff: the
     *  sheet window still presents its span
     *  until it retires), completeHandoff
     *  flips it at the retirement beat. */
    private fun executeGeometry(
            cmd: CapsuleGeometryCommand) {
        val view = root ?: return
        val prefs = PrefsStore.get(this)
        // v212 C2: a new command supersedes a
        // still-armed present-before-remove —
        // flush the deferred sheet first, so
        // no beat ever leaves two capsule
        // windows standing behind it.
        // v213: the flush completes whichever
        // retirement is armed (C2's removal
        // or a handoff's retirement) — see
        // flushPendingRetirements.
        flushPendingRetirements()
        val previousKey = lastExecutedKey
        // v214: the ROUTE for this command is
        // decided FIRST (capsuleWindowRoute,
        // the pure table) — before the
        // execute line below, because the
        // line's visible field reads the
        // window presenting the PREVIOUS
        // kind, which the route's inputs
        // already name. (v213 computed the
        // route after the line and read the
        // SHEET window's visibility for
        // every command: through a standing
        // span the sheet is GONE, so every
        // settle execute carried visible=
        // false while the state read
        // shown=true — the inconsistency
        // the §73 log showed. The route
        // decision itself is unchanged by
        // the move: same inputs, same
        // table.)
        val route = capsuleWindowRoute(
            previousKey, cmd.key,
            standingAlive = standingSetAlive(),
            standingPresents =
                standingPresents)
        val previousView =
            if (previousKey != null &&
                    standingPresents)
                standingWindowFor(
                    previousKey.kind) ?: view
            else view
        // v208 (S2): EVERY executed command
        // leaves this line, whichever executor
        // runs it — the rebuild branch wrote
        // no apply line pre-v208 (only the
        // in-place branch's syncWindowParams
        // logged), so a rebuild command was
        // invisible in the apply stream and
        // two distinct commands read as one
        // desynced command in the §59 log
        // (capsule-slide-down trace §2.2).
        // Instrumentation only: the line is
        // written before the branch and
        // changes no decision.
        DiagLog.log(this,
            overlayGeometryExecuteDiagLine(
                via = cmd.via,
                oldKey = previousKey,
                newKey = cmd.key,
                phase = overlayPhase,
                visible = previousView
                    .visibility ==
                    View.VISIBLE))
        // v209 (S3): when an executed command's
        // miniW steps from the last EXECUTED
        // latch's, the derivation that produced
        // it leaves its inputs beside the
        // execute line — the v208 log recorded
        // the two widths but never their
        // inputs, so the badge term was
        // convicted by arithmetic after the
        // fact. Reads the published plan only
        // (the plan geometryKey published in
        // the beat that derived this command's
        // latch): never derives, never touches
        // the geometry path. Absorbed miniW
        // steps execute nothing and log
        // nothing — their absence at Pancake /
        // Expanded / Hidden IS the S2b signal.
        if (previousKey == null ||
                previousKey.miniWidthDp !=
                    cmd.key.miniWidthDp) {
            miniPlanPublication.published?.let { plan ->
                DiagLog.log(this,
                    overlayMiniWidthDerivationDiagLine(
                        plan))
                lastDeriveWitnessKeys =
                    plan.shownKeys }
        } else {
            // v210 (S3): a CONTENT-only step —
            // the shown keys changed under an
            // unchanged width (the same-width
            // swap the v209 trace §5 named) —
            // leaves the same line beside this
            // execute, so a displayed flip is
            // attributable even when no width
            // moved. Logging only; the geometry
            // path is untouched.
            miniPlanPublication.published?.let { plan ->
                if (plan.shownKeys !=
                        lastDeriveWitnessKeys) {
                    DiagLog.log(this,
                        overlayMiniWidthDerivationDiagLine(
                            plan))
                    lastDeriveWitnessKeys =
                        plan.shownKeys } }
        }
        // (The route was decided above,
        // before the execute line — v214.)
        // v212 (a): the Expanded -> Mini
        // journey derives its X from the
        // OUTGOING sheet window's own measured
        // on-screen dock edge, in this beat —
        // the sheet is the live window and the
        // pill has landed in it, so its edge is
        // the edge the pill landed on. Arm the
        // one-beat override the params
        // derivation consumes (the C2 birth,
        // or the in-place sync if the birth
        // fails); it is cleared when this
        // execution completes, whatever path
        // it took.
        // v213: the same measured edge arms
        // for the LANDING HANDOFF (the route
        // this build takes the journey by,
        // Expanded -> Pancake included): the
        // standing window's positioning
        // consumes it in this beat, so the
        // pill it shows sits on the very
        // edge the pill landed on in the
        // sheet.
        val collapseJourney =
            previousKey?.kind ==
                CapsuleWindowKind.Expanded &&
            cmd.key.kind ==
                CapsuleWindowKind.Mini
        if (collapseJourney ||
                route == CapsuleWindowRoute
                    .LandingHandoff) {
            val loc = IntArray(2)
            view.getLocationOnScreen(loc)
            measuredDockEdgeLeft =
                islandLeft(prefs)
            measuredDockEdgePx =
                capsuleLatchedDockEdgePx(
                    loc[0], view.width,
                    measuredDockEdgeLeft)
        }
        try {
            var handled = true
            when (route) {
                CapsuleWindowRoute
                    .LandingHandoff ->
                    handled =
                        executeLandingHandoff(
                            cmd)
                CapsuleWindowRoute
                    .ExpansionHandoff ->
                    handled =
                        executeExpansionHandoff(
                            cmd, previousKey)
                CapsuleWindowRoute
                    .SmallHandoff ->
                    handled =
                        executeSmallHandoff(
                            cmd, previousKey)
                CapsuleWindowRoute
                    .StandingSync -> {
                    sheetActive = cmd.key.sheet
                    syncStandingWindow(cmd)
                }
                CapsuleWindowRoute
                    .RetireStanding -> {
                    sheetActive = cmd.key.sheet
                    retireStandingWindow(cmd,
                        previousKey)
                }
                CapsuleWindowRoute
                    .ShowStanding -> {
                    sheetActive = cmd.key.sheet
                    showStandingWindow(cmd)
                }
                CapsuleWindowRoute.SheetPath ->
                    handled = false
            }
            if (handled) {
                lastExecutedKey = cmd.key
                return
            }
            // The pre-v213 executor path on
            // the sheet window, VERBATIM —
            // the fallback for every journey
            // the standing window cannot
            // serve (capsuleWindowRoute's
            // SheetPath), and for a handoff
            // that declined (its window gone
            // mid-beat). capsuleGeometryNeeds-
            // Rebuild routes between the
            // rebuild and in-place executors
            // exactly as v212 left them, C2's
            // deferral included.
            sheetActive = cmd.key.sheet
            if (previousKey != null &&
                    capsuleGeometryNeedsRebuild(
                        previousKey, cmd.key,
                        cmd.via) &&
                    rebuildWindowForGeometry(
                        deferRemovalUntilPresented =
                            collapseJourney)) {
                emitContentWitness("apply")
                lastExecutedKey = cmd.key
                return
            }
            syncWindowParams(view,
                visualWindowParams(cmd.key.kind,
                    overlayPhase, prefs),
                diagVia = cmd.via,
                diagTarget = overlayTarget.toString(),
                diagApplied = cmd.key.kind.toString(),
                diagSheet = cmd.key.sheet,
                diagIslandLeft = cmd.key.islandLeft)
            touchRoot?.let { proxy ->
                syncWindowParams(proxy,
                    touchProxyParams(cmd.key.kind,
                        overlayPhase, prefs)) }
            relatchDimsIfStale()
            emitContentWitness("apply")
            lastExecutedKey = cmd.key
        } finally {
            measuredDockEdgePx = -1
        }
    }

    /** v213: THE LANDING HANDOFF — the
     *  Expanded -> Mini (or -> Pancake)
     *  shrink, executed as a handoff between
     *  the two windows that already exist.
     *  Nothing is born, nothing is resized,
     *  nothing is removed in this beat:
     *  1. the STANDING window is taken to
     *     the command's exact rect by a
     *     params sync while it is still
     *     HIDDEN — an invisible window's
     *     move/resize presents nothing, so
     *     the platform's resize presentation
     *     (the v211 conviction) has no
     *     audience; its size has tracked
     *     the plan at rest all along, so
     *     the sync is normally a no-op —
     *     and it consumes the measured
     *     dock edge armed for this beat, so
     *     its rect coincides with the
     *     sheet's landed pill rect by the
     *     (a) construction;
     *  2. the standing window is SHOWN.
     *     Its composition is warm — it has
     *     composed the minimised branch
     *     through the whole episode — so
     *     the frame it presents is a
     *     settled pill at the landed
     *     pill's own rect, identical
     *     content over the sheet's landed
     *     pill beneath it: the overlap is
     *     invisible by construction;
     *  3. the SHEET window's retirement is
     *     armed on the shared present-
     *     before-remove core: it hides
     *     when the standing window's
     *     presented signal arrives (its
     *     branch witness + the frame beat,
     *     onBranchWitness), when the
     *     landing's own two-frame-beat
     *     fallback completes it (v218 —
     *     the siblings' insurance, which
     *     this handoff previously lacked:
     *     the incoming branch's witness
     *     cannot be promised here either),
     *     or when a superseding beat
     *     flushes it.
     *  sheetActive is NOT flipped in this
     *  beat: the sheet window still
     *  presents the sheet span until it
     *  retires, and its composition's
     *  padding must keep the landed pill
     *  on the anchor line for exactly
     *  that long — completeHandoff flips
     *  it at the retirement.
     *  Returns false only if the standing
     *  window vanished mid-beat (it cannot
     *  — routes require it alive and no
     *  beat disposes it — but the caller
     *  falls back to the v212 executor
     *  rather than drop a command). */
    private fun executeLandingHandoff(
            cmd: CapsuleGeometryCommand):
            Boolean {
        // v214: the incoming window is the
        // standing window FOR THE COMMAND'S
        // KIND (Mini -> miniRoot, Pancake ->
        // pancakeRoot) — an Expanded ->
        // Pancake landing now hands the span
        // to the pancake window directly.
        val mini = standingWindowFor(
            cmd.key.kind) ?: return false
        val prefs = PrefsStore.get(this)
        val want = standingWindowParams(
            cmd.key.kind, overlayPhase, prefs)
        syncWindowParams(mini, want,
            diagVia = cmd.via,
            diagTarget = overlayTarget.toString(),
            diagApplied = cmd.key.kind.toString(),
            diagSheet = false,
            diagIslandLeft = cmd.key.islandLeft)
        mini.visibility = View.VISIBLE
        mini.post {
            applyCapsuleExclusion(mini,
                overlayPhase) }
        handoffRetireView = root
        handoffPresentedView = mini
        presentBeforeRemove.arm()
        // v218 (post-close touch-block trace):
        // the two-frame-beat fallback the
        // siblings already carried — the
        // landing was the ONE handoff without
        // it, and its outgoing window is the
        // only full-screen TOUCHABLE one in
        // the stack, so a stalled retirement
        // here is a total touch block for the
        // whole Mini dwell (the filmed Gboard
        // starvation: taps freed only at the
        // Pancake command's flush). The
        // incoming standing branch is laid
        // out permanently and this beat
        // changes neither its position nor
        // its size, so its witness change-
        // event cannot be promised; if it
        // does not re-fire, the second frame
        // beat completes the handoff through
        // the shared core (exactly-once is
        // the core's), and the witness line
        // records which trigger completed it.
        // The presented signal remains the
        // normal path. The beat decision is
        // the pure CapsuleLandingFrameBeat;
        // this host block only posts the
        // beats and re-posts while the core
        // stays armed for this pair.
        val landingBeat =
            CapsuleLandingFrameBeat()
        mini.postOnAnimation(object : Runnable {
            override fun run() {
                if (landingBeat.onBeat(
                        presentBeforeRemove,
                        handoffPresentedView ===
                            mini))
                    completeHandoff("framebeat")
                else if (presentBeforeRemove
                        .isArmed &&
                        handoffPresentedView ===
                            mini)
                    mini.postOnAnimation(this)
            }
        })
        emitContentWitness("apply", mini,
            appliedRectOf(want))
        return true
    }

    /** v214: THE SMALL HANDOFF — the Mini
     *  <-> Pancake crossing, executed as a
     *  handoff between the two standing
     *  windows. This is the fix for the
     *  §73 pancake bounce: v213 executed
     *  this step as an in-place params sync
     *  (an updateViewLayout resize,
     *  325x194 -> 94x189) on the presenting
     *  window in the squash's settle beat —
     *  the one window operation in the
     *  journey, and the platform frame-
     *  animates a presented resize as a
     *  replayed squash/slide of the already
     *  settled content (the v207 S1 / v211
     *  conviction, twice recorded in this
     *  tree). Here NOTHING is born, resized
     *  or removed at the beat:
     *  1. the INCOMING kind's standing
     *     window is synced to the command's
     *     exact rect while still HIDDEN —
     *     an invisible window's sync
     *     presents nothing, and its size
     *     has tracked the plan at rest all
     *     along, so the sync is normally a
     *     no-op;
     *  2. it is SHOWN. Both standing
     *     surfaces run the same squash
     *     drivers from the same target
     *     flip, so the frame it presents is
     *     the settled state at the exact
     *     rect — the sliver (or the pill)
     *     the outgoing window is showing
     *     in the same frame, at the same
     *     screen rect by the pinned-edge
     *     construction: the overlap is
     *     invisible by construction;
     *  3. the OUTGOING window retires on
     *     the incoming window's presented
     *     signal through the shared
     *     present-before-remove core. The
     *     host adds the expansion's two-
     *     frame-beat fallback for this
     *     pair: the incoming window's
     *     branch witness is not promised
     *     in both directions (the pancake
     *     window's minimised branch is not
     *     composed at rest p=1 in the
     *     reading the v213 witness
     *     supported), and an outgoing
     *     window left up would double the
     *     pill. The witness line records
     *     which trigger completed it.
     *  The settle's timing is untouched:
     *  the command still arrives at the
     *  squash's settle beat (Mini ->
     *  Pancake) and at the unsquash's flip
     *  beat (Pancake -> Mini) — only the
     *  window operation at the beat
     *  changed. Returns false only if a
     *  standing window vanished mid-beat;
     *  the caller then falls back to the
     *  v212 executor. */
    private fun executeSmallHandoff(
            cmd: CapsuleGeometryCommand,
            previousKey: CapsuleGeometryKey?):
            Boolean {
        val incoming = standingWindowFor(
            cmd.key.kind) ?: return false
        val outgoing = previousKey?.let {
            standingWindowFor(it.kind) }
            ?: return false
        val prefs = PrefsStore.get(this)
        val want = standingWindowParams(
            cmd.key.kind, overlayPhase, prefs)
        syncWindowParams(incoming, want,
            diagVia = cmd.via,
            diagTarget = overlayTarget.toString(),
            diagApplied = cmd.key.kind.toString(),
            diagSheet = false,
            diagIslandLeft = cmd.key.islandLeft)
        incoming.visibility = View.VISIBLE
        incoming.post {
            applyCapsuleExclusion(incoming,
                overlayPhase) }
        handoffRetireView = outgoing
        handoffPresentedView = incoming
        presentBeforeRemove.arm()
        incoming.postOnAnimation {
            incoming.postOnAnimation {
                if (presentBeforeRemove
                        .isArmed &&
                        handoffPresentedView ===
                            incoming &&
                        presentBeforeRemove
                            .onPresented())
                    completeHandoff(
                        "framebeat") } }
        emitContentWitness("apply", incoming,
            appliedRectOf(want))
        return true
    }

    /** v213: THE EXPANSION HANDOFF — the
     *  Mini/Pancake -> Expanded growth,
     *  executed as the reverse handoff.
     *  The expansion's COMPOSITION path is
     *  untouched: the flip already flipped
     *  the sheet window's surface inputs
     *  (overlayTarget == Expanded), and
     *  the morph runs in that window's own
     *  continuing composition — the same
     *  composition that ran the previous
     *  episode's squash, warm through the
     *  small-kind span (it composed the
     *  minimised branch, retired). Only
     *  the window's PRESENTATION changes
     *  hands:
     *  1. the SHEET window is synced to
     *     the sheet geometry while still
     *     HIDDEN (an invisible sync — the
     *     growth itself is never presented
     *     as a window operation at all);
     *  2. the sheet window is SHOWN — its
     *     first presented frame is the
     *     morph's first frame, the pill at
     *     the anchor, underneath the
     *     standing window's identical pill;
     *  3. the STANDING window retires on
     *     the sheet's presented signal
     *     (its branch witness + frame
     *     beat). For THIS direction the
     *     host adds the two-frame-beat
     *     fallback: two frame beats
     *     on the sheet complete the
     *     handoff (at=framebeat) if the
     *     branch witness has not fired —
     *     the incoming branch here lives
     *     inside a RUNNING morph, the one
     *     witness whose firing the tree
     *     cannot promise, and a standing
     *     window left up would sit over
     *     the growing card. (v218: the
     *     landing carries the same
     *     insurance now — its witness
     *     proved equally unpromised, and
     *     the price of its stall was a
     *     full-screen touchable window
     *     standing over the app for the
     *     whole Mini dwell.) The witness
     *     line records which trigger
     *     completed the handoff, so the
     *     device log says which path ran. */
    private fun executeExpansionHandoff(
            cmd: CapsuleGeometryCommand,
            previousKey: CapsuleGeometryKey?):
            Boolean {
        val sheet = root ?: return false
        // v214: the retiring window is the
        // standing window of the PREVIOUS
        // kind (the mini window after a
        // Mini span, the pancake window
        // after a Pancake span).
        val outgoing = previousKey?.let {
            standingWindowFor(it.kind) }
            ?: return false
        val prefs = PrefsStore.get(this)
        sheetActive = cmd.key.sheet
        syncWindowParams(sheet,
            visualWindowParams(cmd.key.kind,
                overlayPhase, prefs),
            diagVia = cmd.via,
            diagTarget = overlayTarget.toString(),
            diagApplied = cmd.key.kind.toString(),
            diagSheet = cmd.key.sheet,
            diagIslandLeft = cmd.key.islandLeft)
        touchRoot?.let { proxy ->
            syncWindowParams(proxy,
                touchProxyParams(cmd.key.kind,
                    overlayPhase, prefs)) }
        relatchDimsIfStale()
        sheet.visibility = View.VISIBLE
        handoffRetireView = outgoing
        handoffPresentedView = sheet
        presentBeforeRemove.arm()
        sheet.postOnAnimation {
            sheet.postOnAnimation {
                if (presentBeforeRemove
                        .isArmed &&
                        handoffPresentedView ===
                            sheet &&
                        presentBeforeRemove
                            .onPresented())
                    completeHandoff(
                        "framebeat") } }
        emitContentWitness("apply", sheet)
        return true
    }

    /** v213: a journey INSIDE one standing
     *  window's span — the at-rest steps at
     *  a small kind (badge width, anchor,
     *  undo span) — an in-place params sync
     *  on that kind's standing window.
     *  v214: the Mini <-> Pancake crossing
     *  no longer executes here. v213 routed
     *  it through this sync (a small ->
     *  small resize at the squash's settle
     *  beat) on the reasoning recorded in
     *  the v213 HANDOVER; §73 convicted
     *  exactly that step — the platform
     *  frame-animates even a small
     *  presented resize at a settle — and
     *  the crossing is now the SmallHandoff
     *  between the two standing windows
     *  (see executeSmallHandoff and the
     *  capsule-v213-pancake-bounce trace).
     *  What remains here steps a window
     *  WITHIN its own kind, where the
     *  window's content is the pill itself
     *  and the rect steps between two
     *  same-kind rects on the same anchor
     *  line. A standing window is never
     *  rebuilt by geometry. */
    private fun syncStandingWindow(
            cmd: CapsuleGeometryCommand) {
        // v214: the window FOR THE COMMAND'S
        // KIND — a same-kind step now (the
        // Mini <-> Pancake crossing is the
        // SmallHandoff, never this sync).
        val mini = standingWindowFor(
            cmd.key.kind) ?: return
        val prefs = PrefsStore.get(this)
        val want = standingWindowParams(
            cmd.key.kind, overlayPhase, prefs)
        syncWindowParams(mini, want,
            diagVia = cmd.via,
            diagTarget = overlayTarget.toString(),
            diagApplied = cmd.key.kind.toString(),
            diagSheet = false,
            diagIslandLeft = cmd.key.islandLeft)
        emitContentWitness("apply", mini,
            appliedRectOf(want))
    }

    /** v213: the standing window retires
     *  to Hidden (its kind was the last
     *  presented one): a plain hide. Its
     *  params stay at the small rect it
     *  last presented; the next show
     *  re-derives them while hidden. */
    private fun retireStandingWindow(
            cmd: CapsuleGeometryCommand,
            previousKey: CapsuleGeometryKey?) {
        // v214: the retiring window is the
        // PREVIOUS kind's (the command's own
        // kind is Hidden, which has none).
        val mini = previousKey?.let {
            standingWindowFor(it.kind) }
            ?: return
        mini.visibility = View.GONE
        standingPresents = false
        emitContentWitness("apply", mini)
    }

    /** v213: the standing window takes
     *  over from Hidden (a pop-up, a
     *  summon, the undo pill): positioned
     *  at the kind's exact rect while
     *  still hidden (an invisible sync),
     *  then shown. The appear is the
     *  composition's own, exactly as the
     *  pre-v213 window's was — the gate
     *  opens with the target flip in both
     *  designs, and the surface's appear
     *  driver runs in this window. */
    private fun showStandingWindow(
            cmd: CapsuleGeometryCommand) {
        // v214: the window FOR THE COMMAND'S
        // KIND is the one shown.
        val mini = standingWindowFor(
            cmd.key.kind) ?: return
        val prefs = PrefsStore.get(this)
        val want = standingWindowParams(
            cmd.key.kind, overlayPhase, prefs)
        syncWindowParams(mini, want,
            diagVia = cmd.via,
            diagTarget = overlayTarget.toString(),
            diagApplied = cmd.key.kind.toString(),
            diagSheet = false,
            diagIslandLeft = cmd.key.islandLeft)
        mini.visibility = View.VISIBLE
        standingPresents = true
        mini.post {
            applyCapsuleExclusion(mini,
                overlayPhase) }
        emitContentWitness("apply", mini,
            appliedRectOf(want))
    }

    /** v207 S1: the rebuild executor — the
     *  Taskbar pattern (Taskbar.kt:207-213) the
     *  capsule host never adopted: instead of
     *  resizing the live window in place (which
     *  the platform frame-animates as a second
     *  slide/squash — the double bounce at the
     *  settle, the flight at an anchor step),
     *  build the window FRESH at the applier's
     *  applied geometry, then remove the old
     *  one (new-before-old, the raiseAboveTaskbar
     *  order). The fresh composition renders the
     *  state the surface already presents —
     *  state lives in IslandState + service
     *  fields, and at the beats this executor
     *  serves (settles, landings, driver-less
     *  latch steps) that state is the FINAL
     *  state, so the window arrives at the new
     *  geometry already showing it: no travel,
     *  no second motion. The birth params are
     *  the very params the in-place sync would
     *  have written (buildWindow births at
     *  windowApplier.applied, which the applier
     *  advanced before issuing the command).
     *  No appear replay on the fresh composition
     *  (mid-episode, as raise/rebuild). Returns
     *  false when the birth failed — the caller
     *  falls back to the in-place sync on the
     *  surviving window, so a command is never
     *  dropped.
     *
     *  v212 C2: with [deferRemovalUntilPresented]
     *  (the Expanded -> Mini journey ONLY), the
     *  old window's dispose + remove are NOT
     *  issued in this beat. The old sheet —
     *  still presenting the landed pill — stays
     *  up, and its removal is armed on the
     *  present-before-remove core: it issues
     *  when the NEW window's minimised branch
     *  has laid out and the frame beat
     *  presenting that layout has run
     *  (onBranchWitness), or when a
     *  superseding beat flushes it
     *  (executeGeometry / rebuildWindows /
     *  onDestroy). No vanish and no gap have a
     *  mechanism under the deferral: a capsule
     *  window presenting the pill exists at
     *  every frame, and no in-place resize is
     *  presented at all. What the deferral
     *  does NOT answer is the re-birth's
     *  drop-in (capsule-collapse-vanish trace
     *  Q3: a first-frames property of the
     *  re-birth itself) — §72 watches for it. */
    private fun rebuildWindowForGeometry(
            deferRemovalUntilPresented:
                Boolean = false): Boolean {
        val old = root ?: return false
        val oldTouch = touchRoot
        suppressAppear = true
        if (!buildWindow("geometry")) {
            // Birth failed: buildWindow already
            // reassigned root/touchRoot to the
            // unattached pair — restore the live
            // windows (the raise path's restore).
            root = old
            touchRoot = oldTouch
            return false
        }
        if (deferRemovalUntilPresented) {
            // Defence in depth: executeGeometry
            // flushes before every command, so
            // a still-armed deferral here means
            // a caller outside that funnel —
            // never leave its pair standing.
            flushPendingRetirements()
            pendingRemovalView = old
            pendingRemovalTouch = oldTouch
            pendingPresentedView = root
            presentBeforeRemove.arm()
            return true
        }
        try { old.disposeComposition() }
        catch (e: Exception) { }
        try { wm.removeView(old) }
        catch (e: Exception) { }
        oldTouch?.let {
            try { wm.removeView(it) }
            catch (e: Exception) { } }
        return true
    }

    private fun refresh() {
        FoldPostureTracker.refresh(this)
        val prefs = PrefsStore.get(this)
        if (!prefs.islandOverlay || !prefs.islandOn ||
            !Settings.canDrawOverlays(this)) {
            stopSelf(); return
        }
        // v205 Step 6: the render-time stale
        // tooth. refresh() runs on every
        // IslandState change — the beat that
        // drives everything the windows render.
        // If these windows were built by a
        // DIFFERENT installed build (an
        // install-over update landed while this
        // service lived on), rebuild them from
        // the current build NOW, before anything
        // else renders. Pre-v205 the stale check
        // ran only inside onStartCommand (and
        // refreshNow's intent choice): a
        // surviving service that receives no
        // start command rendered the OLD build
        // indefinitely — the stale window that
        // poisoned the v204 overlay verdict (a
        // pre-v204 footer rendered through a
        // whole test pass). rebuildWindows ends
        // with its own refresh, which re-checks
        // and finds the stamp fresh (buildWindow
        // persists it), so this fires once.
        if (windowsStale(this)) {
            rebuildWindows()
            return
        }
        // v205 Step 4: the touch proxy's
        // existence follows the reply-typing
        // span (every reply flip routes through
        // here via the onCreate collector).
        syncProxyPresence()
        // v142: no pre-anchor here — the driver
        // funnel (v205: applyTarget -> the window
        // applier) is the one geometry path
        // (fold/rotate/dock-side changes re-sync
        // through it below).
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
        if (foreground) {
            if (IslandState.overlayPancaked.value)
                IslandState.pancakeReturnPending.value = true
            IslandState.overlayPancaked.value = false
            // v165: no permanent pancake on home.
            if (capsuleOnHomeProper(true,
                    IslandState.libraryForeground.value,
                    IslandState.searchForeground.value))
                IslandState.userPancaked.value = false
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
            applyTarget(CapsuleWindowKind.Pancake,
                "crossing")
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
        if (capsuleIntentDwellArm(
                intentOnlyShown,
                IslandState.events.value.isNotEmpty(),
                foreground, expandedNow,
                IslandState.overlayPancaked.value,
                IslandState.userPancaked.value,
                overlayPhase,
                IslandState.overlayShowUntilMs.value,
                nowMs)) {
            // v161: crossing to an app / first
            // relevance ONLY (phase 0): arm the
            // normal minimised dwell once. The
            // dwell wakeup refreshes at expiry
            // with phase still 1; arming there
            // extended the deadline forever and
            // the pill never pancaked (covering
            // search/top bars). At expiry the
            // phase below computes 2 and it
            // pancakes like a notification.
            IslandState.overlayShowUntilMs.value =
                nowMs + OVERLAY_SHOW_MS
        }
        // v207 S4: the crossing guard now also
        // feeds the phase derivation itself (the
        // phase-0 hide inside overlayCapsulePhase)
        // — pre-v207 the guard below rewrote only
        // a computed phase 1, so a foreground-true
        // refresh inside the guard window derived
        // Hidden while the next refresh derived
        // Pancake (the §54 flicker).
        val crossingGuardActive =
            overlayReFullSuppressed(nowMs,
                leaveLauncherAtMs, expandedNow,
                ringingCallNow)
        var phase = overlayCapsulePhase(
            hasEvents = intentOnlyShown,
            launcherForeground = IslandState.launcherForeground.value ||
                IslandState.settingsForeground.value,
            expanded = expandedNow,
            callActive = ringingCallNow,
            nowMs = nowMs,
            showUntilMs = IslandState.overlayShowUntilMs.value,
            libraryForeground =
                IslandState.libraryForeground.value,
            crossingGuardActive = crossingGuardActive)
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
        // v51: always applyTarget (it re-syncs
        // visibility/flags even when the target
        // is unchanged — see applyTarget).
        // v205 Step 1/2: the phase the policy
        // above settled becomes the TARGET
        // through the one derivation.
        applyTarget(capsuleWindowKindForPhase(
            phase, expandedNow), "refresh")
    }

    companion object {
        const val ACTION_REFRESH =
            "com.walhsys.foldduo.action.CAPSULE_REFRESH"
        // v116: taskbar window added above the
        // capsule — recreate the capsule window
        // fresh above it (see raiseAboveTaskbar).
        const val ACTION_RAISE =
            "com.walhsys.foldduo.action.CAPSULE_RAISE"
        // v176: force-rebuild both overlay windows
        // from the current build (after an update,
        // an overlay built by the previous build
        // must never keep rendering).
        const val ACTION_RESTART =
            "com.walhsys.foldduo.action.CAPSULE_RESTART"
        @Volatile var running = false
        @Volatile var builtVersionCode = -1
        /** v179 whole-code audit: the v176 stale
         *  check was tautological - CURRENT_VERSION_
         *  CODE is a const inlined into whichever
         *  build is running, so a stale process
         *  compared itself against itself and never
         *  rebuilt, and a fresh process had nothing
         *  stale to detect. Real check: the version
         *  that BUILT the windows is persisted, and
         *  compared against the INSTALLED version
         *  from PackageManager. Pure predicate. */
        fun capsuleWindowsStale(running: Boolean,
                builtStamp: Int,
                installedVersionCode: Int): Boolean =
            running && builtStamp !=
                installedVersionCode
        fun installedVersionCode(
                context: Context): Int = try {
            context.packageManager
                .getPackageInfo(context.packageName, 0)
                .longVersionCode.toInt()
        } catch (e: Exception) {
            CURRENT_VERSION_CODE }
        fun persistedBuiltStamp(
                context: Context): Int =
            context.getSharedPreferences(
                "foldduo", Context.MODE_PRIVATE)
                .getInt("capsuleBuiltVersionCode", -1)
        fun persistBuiltStamp(context: Context) {
            builtVersionCode =
                installedVersionCode(context)
            context.getSharedPreferences(
                "foldduo", Context.MODE_PRIVATE)
                .edit().putInt(
                    "capsuleBuiltVersionCode",
                    builtVersionCode).apply() }
        /** True when a live overlay's windows were
         *  built by a different build than the one
         *  installed on the device right now. */
        fun windowsStale(context: Context): Boolean =
            capsuleWindowsStale(running,
                persistedBuiltStamp(context),
                installedVersionCode(context))
        /** After an install-over update: if the
         *  overlay is running, force its windows to
         *  rebuild from the new build; if it is not
         *  running but enabled, start it fresh.
         *  Every failure is swallowed — the stale
         *  check in refreshNow/onStartCommand is
         *  the backstop on next launcher foreground. */
        fun restartAfterUpdate(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            val prefs = PrefsStore.get(context)
            if (!prefs.islandOverlay || !prefs.islandOn)
                return
            try {
                if (running)
                    context.startForegroundService(
                        Intent(context,
                            IslandOverlayService::class.java)
                            .setAction(ACTION_RESTART))
                else start(context)
            } catch (e: Exception) {
                try { start(context) }
                catch (e2: Exception) { }
            }
        }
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
                // v176: stale windows from a previous
                // build rebuild first, refresh second.
                context.startService(
                    Intent(context, IslandOverlayService::class.java)
                        .setAction(if (windowsStale(context))
                            ACTION_RESTART
                            else ACTION_REFRESH))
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

/** v190 (investigation 2026-12-25, frame-
 *  measured): the shared morph (CapsuleMorph-
 *  Transition: swapDelay hold + 1ms scale +
 *  SizeTransform) renders HOLD -> CUT on every
 *  surface — pixel counts stay constant at full
 *  size until a single-frame swap; it never
 *  visibly interpolates. Home reads clean only
 *  because its swap lands in one frame with the
 *  pill already at rest. The overlay adds its
 *  own defects on top: a ~320ms no-capsule gap
 *  after the retract cut and a ~40px positional
 *  settle slide of the pill. Barney authorised
 *  the structural rebuild for the OVERLAY ONLY
 *  (home's morph is byte-untouched; whether
 *  home adopts this is his morning decision).
 *
 *  The rebuild uses the pancake's own technique
 *  (the one motion Barney calls the smoothest
 *  in the project): the content is composed at
 *  NATURAL size and the transition is ONE
 *  Animatable driving a graphicsLayer scale,
 *  transform origin on the dock-edge top
 *  corner, so the anchor corner never moves
 *  and no translation term is needed. No
 *  SizeTransform, no swapDelay, no crossfade,
 *  no alpha (solid contract), no layout or
 *  window coupling mid-flight: the window
 *  keeps the machine's applied geometry
 *  (grown in the flip beat, one shrink at the
 *  accepted settle — the settle/window path
 *  itself is unchanged from v188/v189).
 *
 *  Content swap rule is the proven v125/v143
 *  one, restated for a transform: expanding,
 *  the expanded content is composed from the
 *  first frame (already scaled to the pill's
 *  bounds, growing out of them — complete
 *  inside every frame, no dead gap); the
 *  minimised content is composed only once
 *  the retract has fully landed, at exactly
 *  the bounds the scaled stack ended in, at
 *  the same anchored corner — so the pill is
 *  at its resting position whether the window
 *  shrink lands in the same frame or the
 *  next: no gap, no slide, by construction.
 *  A mid-flight flip retargets the same
 *  Animatable from its current value; it can
 *  never restart or double-play. The scale
 *  ratios come from the two contents' own
 *  measured sizes, read ONLY by the layer
 *  lambda (a graphicsLayer transform never
 *  feeds layout, so the v189 measured-height
 *  feedback loop cannot recur — nothing here
 *  sizes a window or a layout from them). */
fun capsuleOverlayTransformScale(fromPx: Int,
                                 toPx: Int,
                                 progress: Float): Float {
    if (fromPx <= 0 || toPx <= 0) return 1f
    val ratio = fromPx.toFloat() / toPx.toFloat()
    val p = progress.coerceIn(0f, 1f)
    return ratio + (1f - ratio) * p
}

/** v199 B: the retract uses the transform only
 *  when the morph target is still expanded
 *  (the flip has not been handed to the morph
 *  yet) and BOTH contents' settled sizes are
 *  known; otherwise the legacy morph runs that
 *  retract (a composition born expanded has no
 *  minimised measurement yet). Pure.
 *  v202: renamed from the v199-B home-only
 *  gate — it is no longer home-only; it is THE
 *  retract gate of the one shared intercept
 *  below, on both surfaces. */
fun capsuleRetractUsesTransform(
        morphTargetExpanded: Boolean,
        miniSizeKnown: Boolean,
        expSizeKnown: Boolean): Boolean =
    morphTargetExpanded && miniSizeKnown &&
        expSizeKnown

/** v202: what ONE expanded flip does to the
 *  capsule, decided in exactly one place for
 *  BOTH surfaces (the differential audit,
 *  25 Dec: through v200 the overlay retract
 *  fell through to the raw AnimatedContent
 *  morph — frame-proven hold -> cut — while
 *  home's retract was the v199-B transform
 *  intercept; the surfaces diverged because
 *  the intercept existed only inside
 *  SideIsland's home branch). Pure. */
enum class CapsuleRetractDecision {
    Expand, RetractTransform, RetractMorph }

fun capsuleRetractDecision(
        expanded: Boolean,
        morphTargetExpanded: Boolean,
        miniSizeKnown: Boolean,
        expSizeKnown: Boolean):
        CapsuleRetractDecision = when {
    expanded -> CapsuleRetractDecision.Expand
    capsuleRetractUsesTransform(
        morphTargetExpanded, miniSizeKnown,
        expSizeKnown) ->
        CapsuleRetractDecision.RetractTransform
    else -> CapsuleRetractDecision.RetractMorph
}

/** v202: THE capsule retract intercept — ONE
 *  implementation, driven identically by the
 *  home and overlay compositions (SideIsland
 *  calls rememberCapsuleRetractIntercept on
 *  both surfaces; there is no surface branch
 *  left to diverge). The mechanism is v199-B's
 *  home retract, lifted out of SideIsland's
 *  home-only gate: on an expanded -> minimised
 *  flip the morph target is HELD at expanded
 *  while [progress] scales the natural-size
 *  expanded content down into the pill's
 *  measured bounds (capsuleOverlayTransform
 *  Scale; origin on the dock-edge top corner,
 *  so the anchor corner never moves and no
 *  translation exists); only when the
 *  animation completes do [landed] set and
 *  the morph target flip — with the landing
 *  spec making that flip a 1ms no-op, so the
 *  pill is composed once, at exactly the
 *  bounds the scaled stack ended in. A
 *  reversal cancels inside animateTo, so the
 *  target can never flip early. Sizes are
 *  recorded passively from the morph's own
 *  content branches and read ONLY by the
 *  layer — nothing sizes a layout or window
 *  from them (the v189 loop cannot recur). A
 *  composition born expanded (sizes unknown)
 *  falls back to the legacy morph for that
 *  one retract, on both surfaces alike. */
class CapsuleRetractIntercept(
        initialExpanded: Boolean) {
    val progress = Animatable(1f)
    var miniSize by mutableStateOf(IntSize.Zero)
    var expSize by mutableStateOf(IntSize.Zero)
    var active by mutableStateOf(false)
    var landed by mutableStateOf(false)
    var morphTarget by mutableStateOf(
        initialExpanded)

    /** Passive size recorder for the morph's
     *  content branches (read only by the
     *  layer; sizes nothing). */
    fun recordSize(expandedBranch: Boolean,
                   size: IntSize) {
        if (expandedBranch) expSize = size
        else miniSize = size }

    fun decision(expanded: Boolean):
            CapsuleRetractDecision =
        capsuleRetractDecision(expanded,
            morphTarget,
            miniSize != IntSize.Zero,
            expSize != IntSize.Zero)

    /** The graphicsLayer applies the squash
     *  only while a retract is live and the
     *  morph target is still held at expanded. */
    val layerEngaged: Boolean
        get() = active && morphTarget

    fun layerScaleX(): Float =
        capsuleOverlayTransformScale(
            miniSize.width, expSize.width,
            progress.value)

    fun layerScaleY(): Float =
        capsuleOverlayTransformScale(
            miniSize.height, expSize.height,
            progress.value)

    /** Settle cleanup, called when the morph
     *  transition reports settled AFTER a
     *  landing: the instant swap has run, so
     *  the landed/active flags clear (the
     *  layer already reads identity from
     *  morphTarget == false — no progress snap
     *  is needed; the next retract snaps to 1
     *  at its own start). */
    fun onMorphSettled() {
        if (landed) {
            landed = false
            active = false } }

    /** Drives one expanded flip. Suspends
     *  through the retract animation; the
     *  landing lines run ONLY on completion —
     *  a reversal cancels this coroutine inside
     *  animateTo, so the morph target can
     *  never flip early. [durationMs] is the
     *  a11y-scaled morph duration, computed by
     *  the caller. */
    suspend fun drive(expanded: Boolean,
                      durationMs: Int) {
        when (decision(expanded)) {
            CapsuleRetractDecision.Expand -> {
                // Expand — or a mid-retract
                // reversal: the morph owns it
                // exactly as before; a live
                // retract is cancelled by the
                // effect relaunch and the layer
                // returns to identity.
                active = false
                landed = false
                progress.snapTo(1f)
                morphTarget = true
            }
            CapsuleRetractDecision
                .RetractTransform -> {
                active = true
                progress.snapTo(1f)
                progress.animateTo(0f,
                    tween(durationMs,
                        easing =
                            FastOutSlowInEasing))
                // Reached only when the retract
                // ran to completion.
                landed = true
                morphTarget = false
            }
            CapsuleRetractDecision
                .RetractMorph ->
                morphTarget = false
        }
    }
}

/** v202: the one retract-intercept driver,
 *  remembered + driven by SideIsland on BOTH
 *  surfaces — this composable is the only
 *  caller-facing half of the intercept, so a
 *  surface cannot grow its own retract again
 *  (V202Test pins exactly that). */
@Composable
fun rememberCapsuleRetractIntercept(
        expanded: Boolean,
        animatorScale: Float):
        CapsuleRetractIntercept {
    val intercept = remember {
        CapsuleRetractIntercept(expanded) }
    val durationMs = a11yAnimationDurationMs(
        CAPSULE_MORPH_TWEEN_MS, animatorScale)
    LaunchedEffect(expanded) {
        intercept.drive(expanded, durationMs) }
    return intercept
}

/** v202 (audit H6): the pancake transition's
 *  showExpanded, extracted pure. The freeze
 *  (pancaked -> wasExpanded) exists so a
 *  direct expanded -> pancake squash carries
 *  the expanded content to the edge. But once
 *  the inner driver has been handed a
 *  minimised target AND is running — a
 *  retract squash in flight — the freeze must
 *  not flip the target back to expanded
 *  mid-flight (it would cancel the retract
 *  and leave the stack to be squashed
 *  expanded instead). So while the inner
 *  driver runs with a minimised target, the
 *  pancaked branch follows the live target,
 *  not the frozen one. An expand in flight
 *  (inner target expanded) keeps the freeze
 *  exactly as before — expand is untouched.
 *  [innerTargetExpanded] is the last target
 *  this transition actually delivered.
 *  Pure. */
fun capsuleShowExpanded(
        pancaked: Boolean,
        expanded: Boolean,
        wasExpanded: Boolean,
        squashProgress: Float,
        innerRunning: Boolean,
        innerTargetExpanded: Boolean): Boolean =
    when {
        pancaked && innerRunning &&
            !innerTargetExpanded -> expanded
        pancaked -> wasExpanded
        expanded -> squashProgress < 0.01f
        else -> false
    }

/** v199 A (Barney's settled sheet design,
 *  25 Dec 11:35): the expanded overlay window
 *  model. Expanded = a full-screen invisible
 *  SHEET window (the visual window grows to
 *  full display once, before the expand motion,
 *  and shrinks back only after the retract
 *  completes — the machine's applied geometry
 *  already holds Expanded through the retract
 *  and shrinks once at the accepted settle, so
 *  the sheet's lifetime IS the applied-Expanded
 *  span). Every other kind keeps the exact-rect
 *  window. Pure. */
fun capsuleWindowIsSheet(
        kind: CapsuleWindowKind): Boolean =
    kind == CapsuleWindowKind.Expanded

/** v200: CapsuleOverlayTransformContent is
 *  DELETED (it lived here, v190-v199). Barney's
 *  v199 video, frame-analysed in HANDOVER,
 *  proved the overlay-only graphicsLayer scale
 *  a hold -> full-size slide -> cut at ~3/4 of
 *  the retract: a layer scale shuttling
 *  between two windows (pill in the small
 *  window, stack in the sheet) can never be
 *  the home motion, which is a layout
 *  animation inside one composition. The
 *  overlay transition is now SideIsland's
 *  morph itself (MainActivity.kt) running
 *  inside the sheet, so the pill is a layout
 *  element of the same composition through
 *  the whole flight. capsuleOverlayTransform
 *  Scale (above) survives: the v199-B HOME
 *  retract layer still uses its arithmetic,
 *  inside the home composition/window where
 *  it belongs. Do not reintroduce an
 *  overlay-only transition driver.
 *  v202: the differential audit showed the
 *  sentence above was only half the story —
 *  the overlay EXPAND ran the morph, but the
 *  overlay RETRACT also ran the morph, while
 *  home's retract is the v199-B intercept
 *  (CapsuleRetractIntercept above), never the
 *  morph. The intercept is now shared: both
 *  surfaces drive the SAME class through
 *  rememberCapsuleRetractIntercept, and the
 *  prohibition stands in its stronger form —
 *  no surface-specific retract driver of any
 *  kind; the intercept is the only one. */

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
    // v202 (audit H6): the last expanded target
    // actually delivered to the capsule — the
    // freeze in capsuleShowExpanded reads it to
    // tell a retract in flight (delivered
    // minimised, inner driver running) from an
    // expand in flight, so a pancake landing
    // mid-retract can never flip the retract's
    // target back to expanded and freeze it.
    var deliveredExpanded by remember {
        mutableStateOf(expanded) }
    val p = progress.value
    androidx.compose.runtime.SideEffect {
        if (!pancaked && p < 0.01f)
            wasExpanded = expanded
        if (p > 0.99f) wasExpanded = false
    }
    // Expand is also sequenced after an unsquash:
    // content stays minimised until progress
    // settles, then the inner morph runs alone.
    val showExpanded = capsuleShowExpanded(
        pancaked, expanded, wasExpanded, p,
        morphRunning, deliveredExpanded)
    androidx.compose.runtime.SideEffect {
        deliveredExpanded = showExpanded }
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
            (PANCAKE_STRIP_WIDTH_DP -
                CAPSULE_EXPANDED_CONTAINER_WIDTH_DP) * p
        else miniWidthDp +
            (PANCAKE_STRIP_WIDTH_DP - miniWidthDp) * p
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
                // v172: not pancaked = alpha 1 ALWAYS,
                // even if squash progress has not
                // settled to exactly 0.
                alpha = if (!pancaked)
                    CAPSULE_LAYER_ALPHA
                    else capsulePancakeOutAlpha(p)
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
    Box(Modifier.width(PANCAKE_STRIP_WIDTH_DP.dp)
            .height(PANCAKE_TAP_HEIGHT_DP.dp)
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
                    // v240 (Barney, ruling 1B): consume
                    // ONLY a press that begins on the
                    // visible sliver itself. A press
                    // anywhere else in the 36x72 strip
                    // is not ours — leave it unconsumed
                    // and it falls through to the page
                    // beneath (the invisible pad around
                    // the sliver used to eat the Library
                    // Edit/Sort taps, v239 on-device).
                    // The gestures below are unchanged;
                    // they simply start on the sliver now.
                    // v242: the gate's tested target is
                    // the sliver plus a named, bounded
                    // margin (PANCAKE_TAP_REACH_DP /
                    // PANCAKE_TAP_TARGET_HEIGHT_DP in
                    // HomeData) — the exact sliver rect
                    // proved humanly untappable at the
                    // bezel; the margin is sized to
                    // stay 6dp clear of the Library
                    // chips. Consultation unchanged.
                    if (!pancakeConsumesPress(
                            down.position.x / density,
                            down.position.y / density,
                            islandLeft))
                        return@awaitEachGesture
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
                .background(capsuleShellColor(theme))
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


/** v176: install-over update landed. The overlay
 *  service/process can outlive the update on
 *  Samsung (notification listener / accessibility
 *  rebind keeps the process warm), leaving windows
 *  composed by the PREVIOUS build on screen —
 *  every "solid" fix then appears to do nothing.
 *  On MY_PACKAGE_REPLACED, force the overlay to
 *  rebuild its windows from the new build (or
 *  start fresh if it was not running). */
class CapsuleUpdateReceiver :
        android.content.BroadcastReceiver() {
    override fun onReceive(context: Context,
                           intent: Intent?) {
        if (intent?.action ==
                Intent.ACTION_MY_PACKAGE_REPLACED)
            IslandOverlayService
                .restartAfterUpdate(context)
    }
}
