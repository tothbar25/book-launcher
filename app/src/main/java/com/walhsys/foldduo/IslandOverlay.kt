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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
    private var lastDockRight: Boolean? = null
    private val handler = Handler(Looper.getMainLooper())
    // Compose-observed phase: 0 hidden, 1 full capsule,
    // 2 edge pancake (see overlayCapsulePhase).
    private var overlayPhase by mutableStateOf(0)
    private var wasLauncherForeground = false
    // v43: while the pancake AnimatedContent is the one
    // animation, SideIsland's appearing scale/fade is
    // suppressed (it replayed on top = animation 2x).
    private var suppressAppear by mutableStateOf(false)
    // v96: overlay window is currently full-screen
    // (expanded, or minimising morph before shrink).
    // Internal top padding applies for exactly this
    // span so the card/bubble never jumps vertically
    // crossing expand/minimise.
    private var windowFullScreen by mutableStateOf(false)
    // v140: window-geometry hold during morphs.
    private var expandedHoldUntilMs = 0L
    private var miniHoldUntilMs = 0L
    private var lastExpandedForHold = false
    private val morphHoldRefresh = Runnable { refresh() }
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
    private fun capsuleWindowYPx(prefs: Prefs): Int {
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

    /** v112 calibration key: phase kind + physical
     *  surface bounds. Expanded (full-screen) frame
     *  behaviour can differ from the small window,
     *  so it calibrates separately; minimised and
     *  pancake are the same small window resized
     *  and seed each other's correction. */
    private fun calibrationKey(expanded: Boolean,
                               phase: Int): String {
        val bounds = try {
            wm.currentWindowMetrics.bounds
        } catch (e: Exception) { null }
        val kind = when {
            expanded -> "expanded"
            phase == 2 -> "pancake"
            else -> "mini" }
        return "$kind/${bounds?.width() ?: 0}x" +
            "${bounds?.height() ?: 0}"
    }

    private fun calibrationCorrection(
            expanded: Boolean, phase: Int): Int {
        val key = calibrationKey(expanded, phase)
        calibrationCorrections[key]?.let { return it }
        if (!expanded) {
            val other = calibrationKey(false,
                if (phase == 2) 1 else 2)
            calibrationCorrections[other]?.let {
                return it }
        }
        return 0
    }

    /** v112: window Y = intended physical target
     *  top + measured correction for this phase.
     *  Before first measurement the correction is
     *  0 (plain v111 target); calibration then
     *  closes the loop from the actual frame. */
    private fun desiredWindowYPx(expanded: Boolean,
                                 phase: Int,
                                 anchorPx: Int): Int =
        capsuleCalibratedYPx(
            capsuleWindowTargetTopPx(expanded, phase,
                anchorPx),
            calibrationCorrection(expanded, phase))

    /** v112: measure after layout and correct at
     *  most twice per phase entry (see
     *  capsuleCalibrationCorrectionPx). Runs on
     *  phase/surface change via setPhase and the
     *  expand/minimise window change — never on a
     *  refresh tick loop: a settled correction
     *  measures within tolerance and stops. The
     *  window size must already match the phase
     *  (minimise morph keeps the full-screen
     *  window for 340ms; calibrating the mini
     *  target against that frame would poison
     *  the correction). */
    // v113: calibration retries until the window
    // has actually relaid out at the phase size —
    // v112's single post ran pre-layout and its
    // bounds-4dp size guard could never pass for
    // the inset full-screen frame, so calibration
    // silently never ran (Barney v112: still
    // exactly 110px low). Bounded retries, then
    // stops; no tick loop (battery rule).
    private var calibrationRetry: Runnable? = null
    private fun scheduleCalibration() {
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
     *  attempts exhausted, or nothing to do);
     *  false to retry after layout. */
    private fun calibrateOnce(): Boolean {
        val view = root ?: return true
        val phase = overlayPhase
        if (phase == 0) return true
        if (!view.isAttachedToWindow ||
            !view.isLaidOut) return false
        val expanded = phase == 1 &&
            IslandState.mode.value ==
                CapsuleMode.Expanded
        val bounds = try {
            wm.currentWindowMetrics.bounds
        } catch (e: Exception) { null } ?: return true
        if (!capsuleCalibrationSizeReady(
                expanded, phase, view.width,
                view.height, bounds.width(),
                bounds.height(), miniWindowWidthPx(),
                dp(36), dp(72), dp(60))) {
            return false }
        val key = calibrationKey(expanded, phase)
        if (key != calibrationSessionKey) {
            calibrationSessionKey = key
            calibrationAttempts = 0
        }
        val prefs = PrefsStore.get(this)
        val target = capsuleWindowTargetTopPx(
            expanded, phase, capsuleWindowYPx(prefs))
        val loc = IntArray(2)
        view.getLocationOnScreen(loc)
        val current = calibrationCorrection(
            expanded, phase)
        val next = capsuleCalibrationCorrectionPx(
            target, loc[1], current,
            calibrationAttempts)
        if (next == null) return true
        calibrationAttempts++
        calibrationCorrections[key] = next
        val params = view.layoutParams
            as? WindowManager.LayoutParams ?: return true
        params.y = capsuleCalibratedYPx(target, next)
        try { wm.updateViewLayout(view, params) }
        catch (e: Exception) { return true }
        // Re-measure once the corrected frame lays
        // out; the pure guard stops at tolerance /
        // two attempts / clamp, never runs away.
        // Returning false re-enters via the retry
        // loop after the next layout pass.
        return false
    }

    /** v116 (Barney: capsule peeked through the
     *  taskbar, should be above it as a layer):
     *  raise above the just-added taskbar window
     *  by adding a FRESH ComposeView window, then
     *  disposing + removing the old one. Never
     *  re-add the same view: its composition is
     *  disposed on detach, which was the v112
     *  visible-but-touch-dead pancake. State all
     *  lives in IslandState + service fields, and
     *  setPhase re-syncs size/flags/Y (v114
     *  explicit full-display expanded geometry
     *  unchanged), so alignment cannot move.
     *  New-before-old means no frame without a
     *  capsule window. */
    private fun raiseAboveTaskbar() {
        val old = root ?: return
        // No appear replay on the fresh composition.
        suppressAppear = true
        if (!buildWindow()) {
            // Add failed: keep the old window as-is.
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
                            // spring back out. The full capsule
                            // slides towards its edge while
                            // scaling flat from that edge; the
                            // pancake slides in thinner still.
                            // Reverse on summon.
                            // v46 ROOT CAUSE of the overlay-only
                            // glitch (Barney video): the
                            // transition Box shrinks 92->26dp
                            // but sat at the window's TOP-START
                            // inside a wider fixed window, then
                            // the window shrank right-anchored
                            // — the pancake jumped sideways at
                            // the end. In the Library the
                            // parent Box right-aligns it, so it
                            // was smooth there. Anchor the
                            // transition to the capsule edge
                            // here too, in a fixed-size window
                            // that never resizes mid-animation.
                            // v96 (Barney: expanded capsule
                            // over Drive higher/tighter than
                            // home, home is right): expanding
                            // grows this window full-screen
                            // and Android clamps a full-height
                            // window's Y to the screen top,
                            // losing the home top offset.
                            // Carry it as internal top padding
                            // instead (window Y = 0 expanded,
                            // see setPhase/refresh), so the
                            // card top = status bar +
                            // capsuleTopOffsetDp, identical to
                            // home/Library on this surface.
                            // Minimised/pancake: no padding,
                            // window-Y anchor unchanged.
                            // v103: expanded internal
                            // padding IS the anchor px
                            // (window Y = 0 expanded),
                            // same px as minimised/
                            // pancake window Y. No
                            // status term either side.
                            val expandedTopDp =
                                capsuleWindowYPx(prefs) /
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
                                .padding(top = (if (windowFullScreen)
                                    expandedTopDp + 56f else 56f).dp,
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
                                    .then(if (windowFullScreen)
                                        Modifier.padding(
                                            top = expandedTopDp.dp)
                                        else Modifier),
                                contentAlignment = if (islandLeft)
                                    Alignment.TopStart
                                else Alignment.TopEnd) {
                            CapsulePancakeTransition(
                                pancaked = overlayPhase == 2,
                                islandLeft = islandLeft,
                                miniWidthDp = miniContainerDp(),
                                expanded = IslandState.mode.value ==
                                    CapsuleMode.Expanded,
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
                                    IslandState.summonOverlay() }) {
                                Box {
                                    SideIsland(prefs, islandLeft = islandLeft,
                                        animateAppear =
                                            IslandState
                                                .overlayAppearAnimated.value &&
                                                !suppressAppear,
                                        onExpandedChange = { expanded ->
                                            handler.post {
                                                val view = root ?: return@post
                                                val params = view.layoutParams
                                                    as WindowManager.LayoutParams
                                                if (expanded) {
                                                    // v83: full-screen
                                                    // while expanded
                                                    // so tap-outside
                                                    // retracts (card
                                                    // stays anchored
                                                    // top/dock-side).
                                                    // v114 explicit max
                                                    // bounds, not
                                                    // MATCH_PARENT.
                                                    val mb = maxBounds()
                                                    val (ew, eh) =
                                                        fullDisplayWindowSizePx(
                                                            mb?.width() ?: view.width,
                                                            mb?.height() ?: view.height)
                                                    params.width = ew
                                                    params.height = eh
                                                    params.x = 0
                                                    params.gravity =
                                                        Gravity.TOP or
                                                        if (islandLeft(prefs))
                                                            Gravity.LEFT
                                                        else Gravity.RIGHT
                                                    params.flags =
                                                        fullDisplayOverlayFlags(params.flags)
                                                    params.fitInsetsTypes =
                                                        CAPSULE_OVERLAY_FIT_INSETS_TYPES
                                                    params.type =
                                                        WindowManager.LayoutParams
                                                            .TYPE_APPLICATION_OVERLAY
                                                    // v96: full-screen
                                                    // window Y = 0;
                                                    // home top offset
                                                    // is internal
                                                    // padding now.
                                                    params.y =
                                                        desiredWindowYPx(
                                                            true, 1,
                                                            capsuleWindowYPx(prefs))
                                                    windowFullScreen = true
                                                    // No blur-behind
                                                    // full-screen.
                                                    params.flags = params.flags and
                                                        WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
                                                    try { wm.updateViewLayout(
                                                        view, params) }
                                                    catch (e: Exception) { }
                                                    scheduleCalibration()
                                                } else {
                                                    handler.postDelayed({
                                                        if (overlayPhase == 1 &&
                                                            IslandState.mode.value !=
                                                                CapsuleMode.Expanded) {
                                                            params.width = miniWindowWidthPx()
                                                            params.height = dp(60)
                                                            // v96: back
                                                            // to the
                                                            // minimised
                                                            // window-Y
                                                            // anchor.
                                                            params.y =
                                                                desiredWindowYPx(
                                                                    false, 1,
                                                                    capsuleWindowYPx(prefs))
                                                            windowFullScreen =
                                                                false
                                                            if (prefs.colourScheme.startsWith("glass") &&
                                                                android.os.Build.VERSION.SDK_INT >= 31)
                                                                params.flags = params.flags or
                                                                    WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                                                            try { wm
                                                                .updateViewLayout(
                                                                    view, params) }
                                                            catch (e: Exception) { }
                                                            scheduleCalibration()
                                                        }
                                                    }, 340)
                                                }
                                            }
                                        })
                                }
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
        // v61: minimised window 132dp wide (was 92) so a
        // wider-than-rail multi-capsule shifted inward
        // for its edge inset is not clipped by the window.
        // Pancake/hidden share it; hidden is NOT_TOUCHABLE.
        val params = WindowManager.LayoutParams(
            dp(132), dp(60),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                // v51 (Barney: page-edit Done unresponsive):
                // the window starts HIDDEN (phase 0), so it
                // must start NOT_TOUCHABLE too. It did not,
                // and refresh() only called setPhase() on a
                // phase CHANGE — a service that started
                // while the launcher was foreground stayed
                // phase 0 forever, leaving an invisible
                // touchable 92x60dp window at the top-right
                // exactly over the page-edit Done button,
                // eating its taps.
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                // v110/v111: NO_LIMITS so Y=0 expanded
                // frame is physical screen top (not
                // clamped to status-bar bottom, which
                // sat bubbles one status bar low).
                // Y itself is never negative (v111).
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply { // v114 full-display flags
            // v55 Frosted Glass: blur behind the capsule window.
            if (prefs.colourScheme.startsWith("glass") &&
                android.os.Build.VERSION.SDK_INT >= 31) {
                flags = flags or
                    WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                blurBehindRadius = 60
            }
            gravity = Gravity.TOP or Gravity.RIGHT
            // v97: physical-screen window coordinates —
            // without this Android insets the overlay
            // frame below the status bar and the
            // status-bar term in capsuleWindowYPx /
            // expanded internal padding counts twice,
            // sitting the capsule one status bar lower
            // over apps than on home (Barney 00:49).
            fitInsetsTypes = CAPSULE_OVERLAY_FIT_INSETS_TYPES
            // v40: same centred anchor as in-launcher
            // (between status bar bottom and dock top).
            x = 0; y = capsuleWindowYPx(prefs)
        }
        return try { wm.addView(view, params); true }
        catch (e: Exception) { false }
    }

    /** v46 phase change: the window NEVER resizes during
     *  the capsule<->pancake animation. Minimised, pancake
     *  and hidden all share the fixed 92x60dp window (the
     *  transition Box is edge-anchored inside it); only
     *  expanding grows the window, and minimising shrinks
     *  it back after the morph. Hidden adds
     *  FLAG_NOT_TOUCHABLE so the fixed window never blocks
     *  the app underneath. This plus the edge anchoring
     *  is the overlay-glitch fix: v45 resized the window
     *  at both ends of the animation and left the
     *  shrinking content top-start inside it. */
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
                expanded = IslandState.mode.value ==
                    CapsuleMode.Expanded && phase == 1,
                replying = IslandState.replyEditing.value,
                islandLeft = islandLeft(prefs),
                windowWidthDp = view.width / density,
                windowHeightDp = view.height / density,
                anchorTopDp = capsuleWindowYPx(prefs) / density)
            view.systemGestureExclusionRects = rects.map { r ->
                android.graphics.Rect(
                    (r.left * density).toInt(),
                    (r.top * density).toInt(),
                    (r.right * density).toInt(),
                    (r.bottom * density).toInt()) }
        } catch (e: Exception) { }
    }

    private fun setPhase(phase: Int) {
        val previous = overlayPhase
        // v51: no early return on same phase — the touch
        // flags/size are re-synced every call, so a hidden
        // window can never stay touchable over the launcher
        // (the dead Done button). scheduleRetract() below
        // still runs as before.
        if (phase != previous)
            suppressAppear = phase == 2 || previous == 2
        overlayPhase = phase
        val view = root ?: return
        val params = view.layoutParams as WindowManager.LayoutParams
        val expanded = IslandState.mode.value ==
            CapsuleMode.Expanded && phase == 1
        // v140: detect shrink transitions and hold
        // the larger window until the morph ends.
        val nowHoldMs = System.currentTimeMillis()
        // v141: hold covers EVERY shrink path —
        // expanded->minimised, expanded->pancake
        // direct (swipe-out / auto live retract,
        // previously excluded, so the window
        // collapsed full-screen -> 36dp on frame
        // one and crushed the morph into a blob),
        // and minimised->pancake. Interrupt/reverse
        // (summon, re-expand) grows immediately;
        // the hold only delays shrinking.
        if (lastExpandedForHold && !expanded &&
                phase != 0) {
            expandedHoldUntilMs =
                nowHoldMs + CAPSULE_WINDOW_HOLD_MS
            handler.removeCallbacks(morphHoldRefresh)
            handler.postDelayed(morphHoldRefresh,
                CAPSULE_WINDOW_HOLD_MS + 20L)
        }
        if (previous == 1 && phase == 2 &&
                !lastExpandedForHold) {
            miniHoldUntilMs =
                nowHoldMs + CAPSULE_WINDOW_HOLD_MS
            handler.removeCallbacks(morphHoldRefresh)
            handler.postDelayed(morphHoldRefresh,
                CAPSULE_WINDOW_HOLD_MS + 20L)
        }
        lastExpandedForHold = expanded
        val holdExpanded = phase != 0 &&
            capsuleWindowHoldActive(nowHoldMs,
                expandedHoldUntilMs)
        val holdMini = phase == 2 &&
            capsuleWindowHoldActive(nowHoldMs,
                miniHoldUntilMs)
        val windowExpanded = expanded || holdExpanded
        if (holdExpanded) windowFullScreen = true
        // v68: inline reply needs keyboard focus over
        // other apps — drop FLAG_NOT_FOCUSABLE (and ask
        // for the soft keyboard) only while replying.
        val replying = phase == 1 && IslandState.replyEditing.value
        var flags = if (phase == 0)
            params.flags or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        else params.flags and
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        flags = if (replying) flags and
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
            else flags or
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        val wantFlags = fullDisplayOverlayFlags(flags)
        val wantSoft = if (replying)
            WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE or
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
        else WindowManager.LayoutParams.SOFT_INPUT_STATE_UNSPECIFIED
        // v70: pancake touch window hugs the visible
        // strip instead of the full minimised container
        // eating taps over the app. v102 (Barney video:
        // invisible overlay ate GitHub's top-right
        // 3-dots + screen-record controller): 44x60dp
        // was still a large invisible area around an
        // ~8x40dp sliver — pancake window is now
        // 24x48dp at the edge, and the hidden phase is
        // 1x1 non-touchable, so nothing invisible eats
        // taps beyond the sliver's own neighbourhood.
        // v114: expanded = EXPLICIT maximum-bounds
        // pixels, never MATCH_PARENT (inset parent
        // frame = 110px drop, Barney 0/2 v113).
        val maxB = maxBounds()
        val (expW, expH) = fullDisplayWindowSizePx(
            maxB?.width() ?: params.width,
            maxB?.height() ?: params.height)
        // v136 (Barney screenshot): the undo pill was
        // squeezed into the minimised-bubble window, so
        // "Undo dismiss" wrapped and its second line
        // clipped. While Undo is live the window grows
        // inward from the capsule edge to the pill's
        // single-line width/height (label, font scale
        // and surface width aware); bubble/pancake stay
        // anchored to their edge exactly as before.
        val undoActive = IslandState.undoDismissActive(
            System.currentTimeMillis())
        val undoW = if (undoActive && !expanded && phase != 0)
            dp(undoPillWindowWidthDp(tr("Undo dismiss"),
                resources.configuration.fontScale,
                actualSurfaceDp().first.toFloat())) else 0
        val undoH = if (undoActive && !expanded && phase != 0)
            dp(undoPillWindowHeightDp(
                resources.configuration.fontScale)) else 0
        val wantW = maxOf(when {
            windowExpanded -> expW
            phase == 0 -> 1
            holdMini -> miniWindowWidthPx()
            phase == 2 -> dp(36)
            else -> miniWindowWidthPx() }, undoW)
        val wantH = maxOf(when {
            windowExpanded -> expH
            phase == 0 -> 1
            holdMini -> dp(60)
            phase == 2 -> dp(72)
            else -> dp(60) }, undoH)
        // v96: expanded full-screen window sits at Y=0
        // (offset internal); minimised/pancake keep the
        // centred anchor, identical to home.
        val wantY = desiredWindowYPx(windowExpanded, phase,
            capsuleWindowYPx(PrefsStore.get(this)))
        // Only touch the window when something actually
        // differs (refresh ticks every 400ms).
        val wantGravity = Gravity.TOP or
            if (islandLeft(PrefsStore.get(this)))
                Gravity.LEFT else Gravity.RIGHT
        if (params.flags != wantFlags || params.width != wantW ||
            params.height != wantH || params.y != wantY ||
            params.x != 0 || params.gravity != wantGravity ||
            params.fitInsetsTypes !=
                CAPSULE_OVERLAY_FIT_INSETS_TYPES ||
            params.type != WindowManager.LayoutParams
                .TYPE_APPLICATION_OVERLAY ||
            params.softInputMode != wantSoft) {
            params.flags = wantFlags
            params.softInputMode = wantSoft
            params.width = wantW; params.height = wantH
            params.x = 0; params.y = wantY
            params.gravity = wantGravity
            params.fitInsetsTypes =
                CAPSULE_OVERLAY_FIT_INSETS_TYPES
            params.type = WindowManager.LayoutParams
                .TYPE_APPLICATION_OVERLAY
            try { wm.updateViewLayout(view, params) }
            catch (e: Exception) { }
            }
        // v96: if this phase shrank the window back to
        // minimised height, internal expanded padding
        // must go with it (same screen position via
        // restored window Y).
        if (!windowExpanded && params.height <= dp(72))
            windowFullScreen = false
        view.visibility = View.VISIBLE
        // v109 root cause: pancake flush in back-gesture
        // inset with no exclusion — system pilfered
        // tap/swipe. Mirror taskbar trigger.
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
        val islandLeft = islandLeft(prefs)
        val dockRight = !islandLeft
        // v40: re-anchor every refresh — the centred Y
        // depends on the measured dock top / surface, which
        // can change on fold/rotate/dock edits while the
        // service lives over other apps.
        root?.let { view ->
            val params = view.layoutParams as WindowManager.LayoutParams
            val gravity = Gravity.TOP or
                if (dockRight) Gravity.RIGHT
                else Gravity.LEFT
            // v96: never re-anchor Y while expanded —
            // full-screen window stays Y=0, offset is
            // internal padding matching home.
            val y = desiredWindowYPx(
                (IslandState.mode.value ==
                    CapsuleMode.Expanded ||
                    capsuleWindowHoldActive(
                        System.currentTimeMillis(),
                        expandedHoldUntilMs)) &&
                    overlayPhase != 0,
                overlayPhase, capsuleWindowYPx(prefs))
            if (dockRight != lastDockRight || params.y != y ||
                params.gravity != gravity) {
                lastDockRight = dockRight
                params.gravity = gravity
                params.y = y
                try { wm.updateViewLayout(view, params) }
                catch (e: Exception) { }
            }
        }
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
 *  in BOTH the launcher and the overlay. The old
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
                             capsule: @Composable () -> Unit) {
    val progress = remember {
        Animatable(if (pancaked) 1f else 0f) }
    val animatorScale = rememberAnimatorDurationScale()
    val density = androidx.compose.ui.platform
        .LocalDensity.current.density
    // v141: ONE progress, every path retargets it
    // from its current value — retract, summon,
    // swipe-out, auto-retract, and interrupt/reverse
    // mid-morph (tap to expand while unsquashing
    // used to snapTo(0), jumping alpha/scale).
    // Expanded simply targets 0 like a summon.
    LaunchedEffect(pancaked, expanded) {
        progress.animateTo(
            if (pancaked && !expanded) 1f else 0f,
            tween(a11yAnimationDurationMs(300, animatorScale),
                easing = FastOutSlowInEasing))
    }
    val p = progress.value
    // v128 (Barney video: retract vanished/popped):
    // the container must keep the expanded size for
    // the whole morph. Dropping width to the mini
    // width and imposing the 44dp mini height the
    // instant expanded flipped false crushed the
    // AnimatedContent morph into the mini box on
    // frame one. Hold expanded geometry until the
    // 260ms morph has finished, then settle to the
    // mini/pancake size (invisible by then: the
    // bubble rests at its anchored corner).
    var containerExpanded by remember {
        mutableStateOf(expanded) }
    LaunchedEffect(expanded) {
        if (expanded) containerExpanded = true
        else {
            kotlinx.coroutines.delay(
                CAPSULE_MORPH_TWEEN_MS.toLong() + 60L)
            containerExpanded = false } }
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
    // container — edge-anchored throughout, so
    // the container never jumps at the
    // containerExpanded hold release.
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
            }) { capsule() }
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
