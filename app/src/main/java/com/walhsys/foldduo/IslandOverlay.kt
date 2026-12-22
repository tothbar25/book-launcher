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
import android.os.Handler
import android.os.IBinder
import android.os.Looper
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
import androidx.compose.foundation.layout.requiredSize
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
    private val handler = Handler(Looper.getMainLooper())
    // Compose-observed phase: 0 hidden, 1 full capsule,
    // 2 edge pancake (see overlayCapsulePhase).
    private var overlayPhase by mutableStateOf(0)
    private var wasLauncherForeground = false
    // v43: while the pancake AnimatedContent is the one
    // animation, SideIsland's appearing scale/fade is
    // suppressed (it replayed on top = animation 2x).
    private var suppressAppear by mutableStateOf(false)
    // v142: THE one window-geometry driver (see
    // CapsuleWindowGeometry). Stepped only from
    // setPhase(); nothing else resizes/moves the
    // window except settled calibration.
    private var windowGeometry =
        capsuleWindowGeometryInitial(
            CapsuleWindowKind.Hidden)
    private val morphHoldRefresh = Runnable { refresh() }
    private val raiseRetry = Runnable { raiseAboveTaskbar() }
    // v142: calibration only on settled geometry
    // change, never on every refresh/setPhase.
    // v143: once per settled kind+surface for the
    // whole session — returning to a kind that
    // already calibrated (expanded->mini, every
    // retract) must not move Y again after the
    // morph as a second settle step. Cleared on
    // configuration change with the corrections.
    private val calibratedKeys = mutableSetOf<String>()
    // v144: the single overlay progress reported
    // it completed — the one moment the held
    // window may shrink (exactly once, in
    // setPhase). No morph-running edges, no
    // squash sequencing: there is one animation.
    private var morphSettledPending = false
    // v112 closed-loop self-calibration (see
    // capsuleCalibrationCorrectionPx): measured
    // correction per phase+surface, applied to
    // every window Y for that phase. v116: the
    // capsule window is recreated with a FRESH
    // ComposeView to raise it above taskbar
    // windows (see raiseAboveTaskbar); the same
    // view is never remove/re-added (v112 dead
    // raise).
    private val calibrationCorrections =
        mutableMapOf<String, Int>()
    private var calibrationSessionKey: String? = null
    private var calibrationAttempts = 0
    // v44: when the launcher was last left with a live
    // capsule. Inside OVERLAY_CROSSING_GUARD_MS of it the
    // overlay must stay pancaked (see Island.kt) — the
    // full-capsule repeat in Barney's video.
    private var leaveLauncherAtMs = 0L

    // v46: exact 2s retraction — refresh precisely when
    // the pop-up window ends, not up to 400ms late on tick.
    private val retract = Runnable { refresh() }
    // v61 battery (Barney: background usage): NO perpetual
    // 400ms poll. refresh() is event-driven (IslandState
    // .onChanged, launcher foreground flips, config
    // change) and this tick is scheduled only for the
    // next known deadline (pop-up window end / auto-
    // minimise), then stops. Idle overlay = no wakeups.
    private val tick = Runnable { refresh() }
    private fun scheduleDeadlineTick() {
        handler.removeCallbacks(tick)
        val now = System.currentTimeMillis()
        val deadlines = listOf(
            IslandState.overlayShowUntilMs.value,
            IslandState.autoMinimiseAtMs.value)
            .filter { it > now }
        val next = deadlines.minOrNull() ?: return
        handler.postDelayed(tick, next - now + 60L)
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
        IslandState.onChanged = { handler.post { refresh() } }
        handler.post { refresh() }
    }

    override fun onConfigurationChanged(
        newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        // Fold/rotate while over another app: re-anchor.
        // v112: frame behaviour can differ on the new
        // surface — drop measured corrections and
        // re-calibrate from the plain target.
        calibrationCorrections.clear()
        calibrationSessionKey = null
        calibrationAttempts = 0
        calibratedKeys.clear()
        handler.post { refresh() }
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
        handler.removeCallbacks(tick)
        handler.removeCallbacks(retract)
        handler.removeCallbacks(morphHoldRefresh)
        handler.removeCallbacks(raiseRetry)
        calibrationRetry?.let {
            handler.removeCallbacks(it) }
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

    /** Window width for the minimised container:
     *  ceil, never truncate — toInt() shaved up to
     *  1dp off a container sized to fit exactly. */
    private fun miniWindowWidthPx(): Int =
        dp(kotlin.math.ceil(miniContainerDp()).toInt())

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
        if (::wm.isInitialized && density > 0f) try {
            val bounds = wm.currentWindowMetrics.bounds
            val w = kotlin.math.round(
                bounds.width() / density).toInt()
            val h = kotlin.math.round(
                bounds.height() / density).toInt()
            if (w > 0 && h > 0) return w to h
        } catch (e: Exception) { }
        val config = resources.configuration
        return config.screenWidthDp to config.screenHeightDp
    }

    /** v114: maximum (full physical display)
     *  bounds, fallback current. Expanded window
     *  is sized EXPLICITLY from these — never
     *  MATCH_PARENT, whose inset parent frame is
     *  the 110px drop (Barney 0/2 in v113). */
    private fun maxBounds(): android.graphics.Rect? =
        try { if (::wm.isInitialized)
            wm.maximumWindowMetrics.bounds else null
        } catch (e: Exception) { try {
            wm.currentWindowMetrics.bounds
        } catch (e2: Exception) { null } }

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

    /** v112 calibration key: applied window kind +
     *  physical surface bounds. Expanded
     *  (full-screen) frame behaviour can differ
     *  from the small window, so it calibrates
     *  separately; minimised and pancake are the
     *  same small top-anchored window resized and
     *  seed each other's correction. v142: keyed by
     *  the APPLIED kind (settled only, so applied
     *  == visual whenever this runs). */
    private fun calibrationKey(
            kind: CapsuleWindowKind): String {
        val bounds = try {
            wm.currentWindowMetrics.bounds
        } catch (e: Exception) { null }
        return "${kind.name}/${bounds?.width() ?: 0}x" +
            "${bounds?.height() ?: 0}"
    }

    private fun calibrationCorrection(
            kind: CapsuleWindowKind): Int {
        calibrationCorrections[calibrationKey(kind)]
            ?.let { return it }
        if (kind == CapsuleWindowKind.Mini ||
            kind == CapsuleWindowKind.Pancake) {
            val other = if (kind ==
                    CapsuleWindowKind.Mini)
                CapsuleWindowKind.Pancake
            else CapsuleWindowKind.Mini
            calibrationCorrections[
                calibrationKey(other)]?.let { return it }
        }
        return 0
    }

    /** v142: window Y is always the physical top
     *  (target 0) plus the measured frame
     *  correction for the applied kind; the anchor
     *  is constant internal padding. */
    private fun desiredWindowYPx(
            kind: CapsuleWindowKind): Int =
        capsuleCalibratedYPx(0,
            calibrationCorrection(kind))

    /** v142: calibration runs ONLY when settled
     *  (capsuleCalibrationAllowed) and only when
     *  the settled geometry/surface changed since
     *  the last run — never on every refresh, and
     *  its 40ms layout retries stop the moment a
     *  morph starts. It can therefore never move
     *  the window mid-morph. Bounded retries, then
     *  stops; no tick loop (battery rule). */
    private var calibrationRetry: Runnable? = null
    private fun scheduleCalibration() {
        if (!capsuleCalibrationAllowed(
                windowGeometry,
                System.currentTimeMillis())) return
        val key = calibrationKey(windowGeometry.applied) +
            "/${windowGeometry.applied}"
        if (key in calibratedKeys) return
        calibratedKeys += key
        calibrationRetry?.let {
            handler.removeCallbacks(it) }
        var tries = 0
        val r = object : Runnable {
            override fun run() {
                if (calibrateOnce()) return
                if (++tries < 12)
                    handler.postDelayed(this, 40L)
            } }
        calibrationRetry = r
        handler.postDelayed(r, 40L)
    }

    /** True when settled (measured on target,
     *  attempts exhausted, morph started, or
     *  nothing to do); false to retry after
     *  layout. */
    private fun calibrateOnce(): Boolean {
        val view = root ?: return true
        val phase = overlayPhase
        if (phase == 0) return true
        if (!capsuleCalibrationAllowed(
                windowGeometry,
                System.currentTimeMillis())) return true
        if (!view.isAttachedToWindow ||
            !view.isLaidOut) return false
        val kind = windowGeometry.applied
        val bounds = try {
            wm.currentWindowMetrics.bounds
        } catch (e: Exception) { null } ?: return true
        val prefs = PrefsStore.get(this)
        val (wantW, wantH) = windowDimsPx(kind, prefs)
        if (!capsuleCalibrationSizeReady(
                kind == CapsuleWindowKind.Expanded,
                phase, view.width, view.height,
                bounds.width(), bounds.height(),
                wantW, dp(36), wantH, wantH)) {
            return false }
        val key = calibrationKey(kind)
        if (key != calibrationSessionKey) {
            calibrationSessionKey = key
            calibrationAttempts = 0
        }
        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        val current = calibrationCorrection(kind)
        val next = capsuleCalibrationCorrectionPx(
            0, loc[1], current, calibrationAttempts)
        if (next == null) return true
        calibrationAttempts++
        calibrationCorrections[key] = next
        val params = view.layoutParams
            as? WindowManager.LayoutParams ?: return true
        params.y = capsuleCalibratedYPx(0, next)
        try { wm.updateViewLayout(view, params) }
        catch (e: Exception) { return true }
        return false
    }

    /** v142: window size for an applied kind.
     *  Top-anchored at the physical top in every
     *  kind; height carries the anchor (constant
     *  internal padding) so shrink/grow never moves
     *  content. Undo pill widens/grows inward from
     *  the capsule edge while live (v136), bubble/
     *  pancake anchored exactly as before. */
    private fun windowDimsPx(kind: CapsuleWindowKind,
                             prefs: Prefs): Pair<Int, Int> {
        val anchorPx = capsuleAnchorPx(prefs)
        val undoActive = IslandState.undoDismissActive(
            System.currentTimeMillis())
        val undoW = if (undoActive &&
                kind != CapsuleWindowKind.Expanded &&
                kind != CapsuleWindowKind.Hidden)
            dp(undoPillWindowWidthDp(tr("Undo dismiss"),
                resources.configuration.fontScale,
                actualSurfaceDp().first.toFloat())) else 0
        val undoH = if (undoActive &&
                kind != CapsuleWindowKind.Expanded &&
                kind != CapsuleWindowKind.Hidden)
            anchorPx + dp(undoPillWindowHeightDp(
                resources.configuration.fontScale)) else 0
        val base = when (kind) {
            CapsuleWindowKind.Hidden -> 1 to 1
            CapsuleWindowKind.Pancake ->
                dp(36) to anchorPx + dp(72)
            CapsuleWindowKind.Mini ->
                miniWindowWidthPx() to anchorPx + dp(60)
            CapsuleWindowKind.Expanded -> {
                val mb = maxBounds()
                fullDisplayWindowSizePx(
                    mb?.width() ?: dp(380),
                    mb?.height() ?: anchorPx + dp(60)) }
        }
        return maxOf(base.first, undoW) to
            maxOf(base.second, undoH)
    }

    /** v142: the full LayoutParams for an applied
     *  kind — one place, used by buildWindow (fresh
     *  window starts at the current applied
     *  geometry) and setPhase (the driver). */
    private fun windowParams(
            kind: CapsuleWindowKind, phase: Int,
            prefs: Prefs): WindowManager.LayoutParams {
        val (w, h) = windowDimsPx(kind, prefs)
        val replying = phase == 1 &&
            IslandState.replyEditing.value
        var flags = WindowManager.LayoutParams
            .FLAG_NOT_TOUCH_MODAL
        if (phase == 0) flags = flags or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        flags = if (replying) flags and
                WindowManager.LayoutParams
                    .FLAG_NOT_FOCUSABLE.inv()
            else flags or WindowManager.LayoutParams
                .FLAG_NOT_FOCUSABLE
        // Frosted Glass blur behind the small
        // window; never full-screen (v55/v83).
        if (kind != CapsuleWindowKind.Expanded &&
            prefs.colourScheme.startsWith("glass") &&
            Build.VERSION.SDK_INT >= 31)
            flags = flags or WindowManager
                .LayoutParams.FLAG_BLUR_BEHIND
        return WindowManager.LayoutParams(
            w, h,
            WindowManager.LayoutParams
                .TYPE_APPLICATION_OVERLAY,
            fullDisplayOverlayFlags(flags),
            PixelFormat.TRANSLUCENT).apply {
            if (flags and WindowManager.LayoutParams
                    .FLAG_BLUR_BEHIND != 0)
                blurBehindRadius = 60
            gravity = Gravity.TOP or
                if (islandLeft(prefs)) Gravity.LEFT
                else Gravity.RIGHT
            fitInsetsTypes =
                CAPSULE_OVERLAY_FIT_INSETS_TYPES
            x = 0
            y = desiredWindowYPx(kind)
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
        val now = System.currentTimeMillis()
        if (windowGeometry.holdActive(now)) {
            handler.removeCallbacks(raiseRetry)
            handler.postDelayed(raiseRetry,
                windowGeometry.holdUntilMs - now + 30L)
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
                        if (overlayPhase != 0 &&
                            (IslandState.events.value.isNotEmpty() ||
                                IslandState.undoDismissActive(
                                    System.currentTimeMillis())) &&
                            !IslandState.launcherForeground.value) {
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
                            Box(Modifier.fillMaxSize(),
                                contentAlignment = if (islandLeft)
                                    Alignment.TopStart
                                else Alignment.TopEnd) {
                            // v135 undo pill below the bubble.
                            Box(Modifier.align(
                                    if (islandLeft)
                                        Alignment.TopStart
                                    else Alignment.TopEnd)
                                .padding(top = (anchorTopDp +
                                    56f).dp,
                                    start = 8.dp, end = 8.dp)) {
                                PancakeUndoPill() }
                            // v83 (Barney): tap outside
                            // the extended capsule
                            // retracts to minimised.
                            // Expanded overlay window is
                            // full-screen so the outside
                            // tap lands here, not in the
                            // app; reply typing exempt;
                            // minimise() gives the bubble
                            // 3s, then pancake over apps
                            // (v104; on home it stays, v105).
                            // v105 two bubbles: this catcher
                            // is behind both, so a tap in
                            // the gap also retracts.
                            if (IslandState.mode.value ==
                                    CapsuleMode.Expanded &&
                                !IslandState.replyEditing.value)
                                Box(Modifier.fillMaxSize()
                                    .a11yClear()
                                    .clickable(
                                        interactionSource =
                                            remember {
                                                MutableInteractionSource() },
                                        indication = null) {
                                        IslandState
                                            .tapOutsideExpanded() })
                            Box(Modifier.fillMaxSize()
                                    .padding(
                                        top = anchorTopDp.dp),
                                contentAlignment = if (islandLeft)
                                    Alignment.TopStart
                                else Alignment.TopEnd) {
                            // v144: ONE animation over
                            // other apps — a single
                            // progress Animatable
                            // (OverlayCapsuleMorph)
                            // drives expanded <->
                            // minimised <-> pancake.
                            // The home capsule keeps
                            // its proven path; this
                            // surface no longer
                            // sequences a morph and a
                            // squash.
                            OverlayCapsuleMorph(
                                pancaked = overlayPhase == 2,
                                islandLeft = islandLeft,
                                miniWidthDp = miniContainerDp(),
                                expanded = IslandState.mode.value ==
                                    CapsuleMode.Expanded,
                                animateAppear =
                                    IslandState
                                        .overlayAppearAnimated.value &&
                                        !suppressAppear &&
                                        overlayPhase != 2,
                                onSummon = {
                                    // v108 (Barney: pancake
                                    // would not come out at
                                    // all in overlay): a
                                    // deliberate tap/swipe
                                    // summon overrides the
                                    // crossing guard, and
                                    // phase flips BEFORE the
                                    // state notify so no
                                    // refresh can re-pancake
                                    // it in the same beat.
                                    leaveLauncherAtMs = 0L
                                    setPhase(1)
                                    IslandState.summonOverlay() },
                                // v144: progress completed
                                // — the fixed window may
                                // shrink exactly once.
                                onSettled = {
                                    morphSettledPending =
                                        true
                                    handler.post {
                                        refresh() } })
                                { progress, onMeasured ->
                                SideIsland(prefs,
                                    islandLeft = islandLeft,
                                    overlayProgress = progress,
                                    onExpandedMeasuredHeightDp =
                                        onMeasured,
                                    modifier =
                                        Modifier.fillMaxSize(),
                                    // Appear is the same
                                    // one progress (initial
                                    // offset in the
                                    // wrapper); SideIsland's
                                    // own appear driver is
                                    // home-only now.
                                    animateAppear = false,
                                    // v142: window geometry
                                    // is owned solely by
                                    // the setPhase driver.
                                    onExpandedChange = { })
                            }
                            }
                            }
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
            if (overlayPhase != 2) false else {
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
        root = view
        // v142: a fresh window starts at the CURRENT
        // applied geometry (service start: hidden
        // 1x1 non-touchable, v51 dead-Done guard;
        // raiseAboveTaskbar: exactly the geometry
        // the old window had), never a fixed
        // minimised size it then has to grow/shrink
        // out of on frame one.
        val params = windowParams(
            windowGeometry.applied, overlayPhase, prefs)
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
                // v142: applied geometry decides —
                // during the shrink hold the window is
                // still full-display, so only the edge
                // strip is excluded, never a full-width
                // band.
                expanded = windowGeometry.applied ==
                    CapsuleWindowKind.Expanded,
                replying = IslandState.replyEditing.value,
                islandLeft = islandLeft(prefs),
                windowWidthDp = view.width / density,
                windowHeightDp = view.height / density,
                anchorTopDp = capsuleAnchorPx(prefs) / density)
            view.systemGestureExclusionRects = rects.map { r ->
                android.graphics.Rect(
                    (r.left * density).toInt(),
                    (r.top * density).toInt(),
                    (r.right * density).toInt(),
                    (r.bottom * density).toInt()) }
        } catch (e: Exception) { }
    }

    /** v142: THE one window-geometry driver. Every
     *  refresh/summon/crossing funnels through here;
     *  the pure state machine decides applied vs
     *  visual (growth immediate, shrink held until
     *  morph end on every path), and this applies
     *  exactly that geometry — size, Y, gravity,
     *  flags, focus — in one updateViewLayout, only
     *  when something actually differs. No other
     *  code resizes or moves the window (settled
     *  calibration excepted). */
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
        val visual = capsuleWindowKind(phase, expanded)
        val now = System.currentTimeMillis()
        // v144: the one progress completed — shrink
        // the fixed window exactly once, now, for
        // any settled visual (mini or pancake).
        val morphSettled = morphSettledPending &&
            visual != CapsuleWindowKind.Hidden
        morphSettledPending = false
        windowGeometry = capsuleWindowGeometryStep(
            windowGeometry, visual, now,
            // Safety hold only: longer than the
            // longest single tween (expanded->
            // pancake, 600ms), so the timer can
            // never shrink mid-morph; normally the
            // completion callback above shrinks
            // first and the timer refresh is a
            // geometry no-op. It exists so a
            // disposed composition can never leave
            // a held full-size window behind.
            holdMs = 760L,
            morphSettled = morphSettled)
        // Shrink held for the morph: one refresh at
        // hold end applies the settled geometry.
        handler.removeCallbacks(morphHoldRefresh)
        if (windowGeometry.holdActive(now))
            handler.postDelayed(morphHoldRefresh,
                windowGeometry.holdUntilMs - now + 20L)
        val want = windowParams(
            windowGeometry.applied, phase, prefs)
        val params = view.layoutParams
            as WindowManager.LayoutParams
        if (params.flags != want.flags ||
            params.width != want.width ||
            params.height != want.height ||
            params.y != want.y || params.x != 0 ||
            params.gravity != want.gravity ||
            params.fitInsetsTypes !=
                want.fitInsetsTypes ||
            params.type != want.type ||
            params.softInputMode != want.softInputMode ||
            params.blurBehindRadius !=
                want.blurBehindRadius) {
            params.flags = want.flags
            params.softInputMode = want.softInputMode
            params.width = want.width
            params.height = want.height
            params.x = 0; params.y = want.y
            params.gravity = want.gravity
            params.fitInsetsTypes = want.fitInsetsTypes
            params.type = want.type
            params.blurBehindRadius =
                want.blurBehindRadius
            try { wm.updateViewLayout(view, params) }
            catch (e: Exception) { }
        }
        view.visibility = View.VISIBLE
        // v109 root cause: pancake flush in
        // back-gesture inset with no exclusion —
        // system pilfered tap/swipe. Mirror taskbar
        // trigger.
        view.post { applyCapsuleExclusion(view, phase) }
        scheduleCalibration()
        scheduleRetract()
    }

    /** v46 (Barney): retract to the pancake exactly 2s
     *  after the capsule opens over another app (new
     *  pop-up, pancake summon, minimise there) — schedule
     *  the refresh at the deadline instead of waiting for
     *  the next 400ms tick. */
    private fun scheduleRetract() {
        handler.removeCallbacks(retract)
        if (overlayPhase != 1) return
        if (IslandState.mode.value == CapsuleMode.Expanded) {
            // v58: expanded live activity minimises at its
            // 2s deadline, then this retract pancakes it.
            val at = IslandState.autoMinimiseAtMs.value
            if (at > 0L) handler.postDelayed(retract,
                (at - System.currentTimeMillis())
                    .coerceAtLeast(0L) + 60L)
            return
        }
        val delay = IslandState.overlayShowUntilMs.value -
            System.currentTimeMillis()
        if (delay > 0) handler.postDelayed(retract, delay)
        // v104: window already expired — refresh now so
        // an ongoing call pancakes like any live
        // activity. A ringing call stays full and must
        // not post (refresh -> setPhase -> here would
        // loop with no deadline to wait for).
        else if (IslandState.events.value.isNotEmpty() &&
            IslandState.events.value.none {
                capsuleCallStaysFull(it.isCall,
                    it.callRinging) })
            handler.post(retract)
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
        val foreground = IslandState.launcherForeground.value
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
            scheduleDeadlineTick()
            return
        }
        val nowMs = System.currentTimeMillis()
        val expandedNow = IslandState.mode.value ==
            CapsuleMode.Expanded
        // v104: only a ringing call stays full bubble;
        // ongoing follows the 3s window to pancake.
        val ringingCallNow = IslandState.events.value.any {
            capsuleCallStaysFull(it.isCall, it.callRinging) }
        var phase = overlayCapsulePhase(
            hasEvents = IslandState.events.value.isNotEmpty(),
            launcherForeground = IslandState.launcherForeground.value,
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
        scheduleDeadlineTick()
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
 *  in the launcher. v144: the OVERLAY no longer
 *  uses this — it has its own single-axis driver
 *  (OverlayCapsuleMorph above) because sequencing
 *  this squash after SideIsland's morph was the
 *  two-animations bug. Home is unchanged. The old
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
/** v144: THE overlay capsule animation — one
 *  Animatable, one axis (0 expanded, 1 minimised,
 *  2 pancake), every visual property a pure
 *  function of it (capsuleOverlayGeometryAt in
 *  Island.kt): container width/height, corner
 *  radius, content alpha, swap thresholds,
 *  pancake squash and centre translation.
 *  Exactly one content is composed at any
 *  progress — expanded cards, minimised pill or
 *  edge handle, never co-drawn, never a duplicate
 *  pill. State changes (auto deadline,
 *  tap-outside, swipe, summon, ringing) only
 *  retarget the same Animatable from its current
 *  value, so interrupt/reverse is continuous and
 *  expanded->pancake is one tween through
 *  minimised geometry with no dwell. The window
 *  stays fixed while this runs; onSettled fires
 *  once when the progress completes and the
 *  service shrinks the window in that beat.
 *  Home does not use this — it keeps
 *  CapsulePancakeTransition + SideIsland's morph,
 *  unchanged. */
@Composable
fun OverlayCapsuleMorph(pancaked: Boolean,
                        islandLeft: Boolean,
                        expanded: Boolean,
                        miniWidthDp: Float,
                        animateAppear: Boolean,
                        onSummon: () -> Unit,
                        onSettled: () -> Unit,
                        capsule: @Composable (
                            progress: Float,
                            onExpandedMeasuredHeightDp:
                                (Float) -> Unit) -> Unit) {
    val target = capsuleOverlayProgressTarget(
        pancaked, expanded)
    val animatorScale = rememberAnimatorDurationScale()
    val density = androidx.compose.ui.platform
        .LocalDensity.current.density
    // Appear is the same one progress starting a
    // half-unit towards the pancake — no separate
    // fade/scale driver stacked on the morph.
    val progress = remember {
        Animatable(if (animateAppear)
            (target + 0.49f).coerceAtMost(
                CAPSULE_PROGRESS_PANCAKE)
            else target) }
    // Endpoint sizes frozen for the whole morph:
    // a measurement arriving mid-tween (first
    // expand) can never jump the container; it
    // applies from the next settled state.
    var measuredExpandedHeightDp by remember {
        mutableStateOf<Float?>(null) }
    val bubbleGroups = capsuleBubbleGroups(
        IslandState.events.value).let {
            (if (it.first.isNotEmpty()) 1 else 0) +
            (if (it.second.isNotEmpty()) 1 else 0) }
    fun currentEndpoints() = CapsuleOverlayEndpoints(
        expandedWidthDp =
            CAPSULE_EXPANDED_CONTAINER_WIDTH_DP,
        expandedHeightDp = measuredExpandedHeightDp
            ?: capsuleExpandedHeightEstimateDp(
                bubbleGroups),
        miniWidthDp = miniWidthDp)
    var frozenEnds by remember {
        mutableStateOf(currentEndpoints()) }
    val p = progress.value
    val settled = p == target && !progress.isRunning
    androidx.compose.runtime.SideEffect {
        if (settled) {
            val ends = currentEndpoints()
            if (ends != frozenEnds) frozenEnds = ends
        }
    }
    // The one animation. A refresh/raise/
    // calibration recomposition with the same
    // target does not restart it (LaunchedEffect
    // keys on target only); a new target retargets
    // from the current value.
    LaunchedEffect(target) {
        if (progress.value != target) {
            progress.animateTo(target,
                tween(a11yAnimationDurationMs(
                    capsuleOverlayMorphDurationMs(
                        progress.value, target),
                    animatorScale),
                    easing = FastOutSlowInEasing))
            onSettled()
        }
    }
    val geo = capsuleOverlayGeometryAt(p, frozenEnds)
    val content = capsuleOverlayContentAt(p)
    // Natural (settled) size of the one composed
    // content, anchored at the settled edge inside
    // the morphing container: content never
    // reflows, the clipped container reveals it.
    val naturalWidthDp = when (content) {
        CapsuleOverlayContent.Expanded ->
            frozenEnds.expandedWidthDp
        CapsuleOverlayContent.Minimised ->
            frozenEnds.miniWidthDp
        CapsuleOverlayContent.Pancake ->
            frozenEnds.pancakeWidthDp }
    val naturalHeightDp = when (content) {
        CapsuleOverlayContent.Expanded ->
            frozenEnds.expandedHeightDp
        CapsuleOverlayContent.Minimised ->
            frozenEnds.miniHeightDp
        CapsuleOverlayContent.Pancake ->
            frozenEnds.pancakeHeightDp }
    Box(Modifier.width(geo.widthDp.dp)
            .height(geo.heightDp.dp)
            // Clip only while morphing: at rest the
            // bubble shadow must not be cut (settled
            // visuals unchanged).
            .then(if (settled) Modifier
                else Modifier.clip(RoundedCornerShape(
                    geo.cornerRadiusDp.dp)))
            .graphicsLayer {
                alpha = geo.contentAlpha
                scaleX = geo.scaleX
                translationY = geo.translationYDp *
                    density
                transformOrigin = TransformOrigin(
                    if (islandLeft) 0f else 1f, 0.5f)
            },
        contentAlignment = if (islandLeft)
            Alignment.TopStart else Alignment.TopEnd) {
        Box(Modifier.requiredSize(
                naturalWidthDp.dp, naturalHeightDp.dp),
            contentAlignment = if (islandLeft)
                Alignment.TopStart else Alignment.TopEnd) {
            if (content ==
                    CapsuleOverlayContent.Pancake)
                EdgePancake(islandLeft, onSummon)
            else capsule(p) { measured ->
                if (measured > 0f)
                    measuredExpandedHeightDp =
                        measured }
        }
    }
}

@Composable
fun CapsulePancakeTransition(pancaked: Boolean,
                             islandLeft: Boolean,
                             expanded: Boolean,
                             miniWidthDp: Float = 92f,
                             onSummon: () -> Unit,
                             onSquashStart: () -> Unit = {},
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
        if (p < 0.99f) Box(Modifier.graphicsLayer {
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
        if (p > 0.01f) Box(Modifier.graphicsLayer {
                alpha = capsulePancakeInAlpha(p)
                scaleX = 0.35f + 0.65f * p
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
