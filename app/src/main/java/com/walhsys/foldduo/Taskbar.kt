package com.walhsys.foldduo

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.database.ContentObserver
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import kotlin.concurrent.thread

/**
 * v74 (Barney): optional Boo(k) Taskbar — a Samsung
 * foldable-taskbar mimic (the real Samsung taskbar
 * cannot be activated for a third-party launcher).
 * Default OFF. v76 (Barney): the trigger lives ONLY
 * in the system navigation/gesture area on the dock's
 * side — bottom strip inside the nav bar for a bottom
 * dock, slim edge strip on the dock side for a side
 * dock — so it never covers app content or the
 * keyboard (it also hides while the IME is open; the
 * old above-nav handle sat over the spacebar). Tap
 * (default), swipe, or both — configurable. Summoned,
 * it is a 100% visual copy of the launcher dock +
 * search buttons in their exact screen position.
 * The bar shows dock apps + recents + all-apps, auto-
 * hides after a few seconds or on launch, and coexists
 * with the Live Capsule (different screen edge).
 * Overlay only while enabled; event-driven, no polling.
 * Long-press an app for Open / Pop-up window.
 * Split screen was removed in v122: public APIs
 * cannot do it reliably on Samsung.
 */
/** v90 (Barney): is the phone using gesture
 *  navigation? Primary signal is the AOSP
 *  navigation_mode secure setting (Samsung writes
 *  it too: 2 = swipe gestures, 0 = buttons).
 *  Fallback: the framework config_navBarInteractionMode
 *  overlay value (same numbering). Last resort:
 *  assume gesture (modern default, and tap is the
 *  safe bottom summon — it never fights home). */
fun gestureNavigation(context: Context): Boolean {
    try {
        val mode = Settings.Secure.getInt(
            context.contentResolver, "navigation_mode", -1)
        gestureNavigationFromMode(mode)?.let { return it }
    } catch (e: Exception) { }
    try {
        val id = context.resources.getIdentifier(
            "config_navBarInteractionMode", "integer", "android")
        if (id > 0) gestureNavigationFromMode(
            context.resources.getInteger(id))?.let { return it }
    } catch (e: Exception) { }
    return true
}

/** v95 (Barney: inner portrait dock is bottom
 *  but the taskbar came from the side): resolve
 *  the chosen dock position against the surface
 *  this context is actually on — inner portrait
 *  is always bottom, outer/inner landscape use
 *  the choice. Same reading as the launcher
 *  (smallest width >= 600dp = inner, book posture
 *  from display rotation on genuine foldables). */
fun effectiveDockPosition(context: Context,
                          chosen: String): String {
    val config = context.resources.configuration
    val inner = config.smallestScreenWidthDp >= 600
    val rotation = try { context.display?.rotation ?: -1 }
        catch (e: Exception) { -1 }
    val landscape = effectiveInnerLandscape(
        inner = inner,
        genuineFoldable = DeviceForm.isGenuineFoldable(context),
        multiWindow = false,
        rotation = rotation,
        configLandscape = config.orientation ==
            android.content.res.Configuration.ORIENTATION_LANDSCAPE)
    return effectiveDockPosition(chosen, inner, landscape)
}

/** v105 ROOT CAUSE (Barney video: Library X and
 *  retract handle dead): the shown taskbar is a
 *  MATCH_PARENT TYPE_APPLICATION_OVERLAY window.
 *  Overlay windows sit ABOVE application windows,
 *  so while the Library activity was open beside
 *  it, this full-screen touchable window — root
 *  tap detector included — ate every tap meant
 *  for the Library X/handle/tiles underneath.
 *  FLAG_NOT_TOUCH_MODAL only passes touches
 *  OUTSIDE the window, and there was no outside.
 *  Fix: while the Library is open the shown
 *  window shrinks to exactly the rail/band the
 *  Library window excludes (dock stays live
 *  beside it, everything else reaches the
 *  Library). The submenu needs the full surface,
 *  so an open menu expands it again (modal while
 *  open; tap outside just closes the menu).
 *  Slide-out keeps whichever geometry it had —
 *  restoring full-screen first would squash and
 *  cover the app during the slide. Pure, tested. */
fun taskbarShownRailOnly(shown: Boolean,
                         libraryOpen: Boolean,
                         menuOpen: Boolean,
                         wasRailOnly: Boolean,
                         windowShown: Boolean): Boolean =
    when {
        menuOpen -> false
        shown && libraryOpen -> true
        !shown && windowShown -> wasRailOnly
        else -> false }

/** v107 (Barney video: dock re-slid on Library
 *  open/return, ghost handle): swap windows are
 *  fresh compositions; only a fresh summon
 *  (shown still false at build) starts off-edge.
 *  Library open/return/submenu swaps start at
 *  rest. Pure. */
fun taskbarSlideInitial(shown: Boolean,
                        libraryOpen: Boolean,
                        railWindow: Boolean): Float =
    if (shown || libraryOpen || railWindow) 0f
    else 1f

/** v145 (Barney video 22 Dec: rotate with the
 *  taskbar out — landscape dock/search/handle
 *  misplaced with a ghost rail, rotate back and
 *  the bottom dock overlays the list then
 *  retracts leaving the handle): ROOT CAUSE was
 *  stale explicit window geometry. The full shown
 *  window is built at explicit maximum-bounds
 *  pixels (portrait W x H, gravity TOP|LEFT) and
 *  was NEVER rebuilt on rotation — only the
 *  composition's dockPos flipped, inside a
 *  portrait-sized window in landscape (and a
 *  landscape-height window back in portrait, dock
 *  floating over the list). The rail key was
 *  dockPos/band only, so a same-side rotation kept
 *  a stale full-height/width rail. The trigger
 *  window was resized in place via
 *  updateViewLayout, which Android frame-animates
 *  as a slide/squash ghost. Fix: every taskbar
 *  window carries a geometry key including the
 *  surface bounds; a key change rebuilds that
 *  window fresh at the new geometry (old hidden
 *  first, exactly one copy, slide settled at rest
 *  when shown) instead of resizing or keeping
 *  stale pixels. Pure keys, unit-tested. */
fun taskbarShownGeometryKey(railOnly: Boolean,
                            dockPos: String,
                            fullWPx: Int, fullHPx: Int,
                            bandDp: Int): String =
    "shown/$railOnly/$dockPos/${fullWPx}x$fullHPx/$bandDp"
fun taskbarTriggerGeometryKey(handleEdge: String,
                              handleSize: String,
                              surfaceWPx: Int,
                              surfaceHPx: Int): String =
    "trigger/$handleEdge/$handleSize/" +
        "${surfaceWPx}x$surfaceHPx"
/** Slide state on a rotation rebuild: shown or
 *  Library alongside settles at rest (0, no
 *  re-slide, no ghost); a slide-out in flight is
 *  completed by the caller, never rebuilt. Pure. */
fun taskbarSlideInitialOnRebuild(shown: Boolean,
                                 libraryOpen: Boolean): Float =
    if (shown || libraryOpen) 0f else 1f

/** v105: trigger strip touchable only when it can
 *  summon. While the bar alone is shown it stays
 *  touchable (alpha 0) so the summon swipe can
 *  continue into the Library (v104); once the
 *  Library is open that gesture has fired and the
 *  strip must go non-touchable — it is an overlay
 *  above the Library activity at the dock edge.
 *  Launcher/keyboard zero it as before. Pure. */
/** v106 ROOT CAUSE (Barney screenshots, outer
 *  bottom dock: taskbar squashed, icons oval,
 *  search pill clipped, in the Library and after
 *  returning from it): v105 shrank the shown
 *  window to a FIXED 118dp bottom band, but the
 *  composition inside it is the 110dp dock band
 *  PLUS the recorded bottom frame pad (nav /
 *  gesture inset, ~24dp gesture, ~48dp button
 *  nav). 110 + pad > 118, so Compose coerced
 *  the band, the 92dp dock row and the 104dp
 *  pill into the leftover height — oval icons.
 *  Resizing the shown window at all also broke
 *  the v98 rule (Android/Samsung frame-animates
 *  overlay resizes as a surface squash).
 *  Fix: the rail/band is its OWN window, built
 *  at exact geometry and swapped add/remove
 *  with the full-screen shown window — neither
 *  ever resizes. Bottom band height is the
 *  110dp band plus the bottom frame pad, and
 *  the Library window excludes exactly that
 *  height (published via LibraryOverlayState),
 *  so dock + pill land on their exact home
 *  pixels with nothing coerced, any nav mode.
 *  Pure, tested. */
fun taskbarBottomBandDp(bottomPadDp: Float): Int =
    kotlin.math.ceil(BOTTOM_BAND_TOP_DP +
        bottomPadDp.coerceAtLeast(0f)).toInt()

/** v207 S7 (taskbar-library-alignment audit,
 *  Finding A): THE recorded-frame bottom pad
 *  decision — ONE decision for both consumers
 *  of the recorded home dock frame. The rail
 *  WINDOW's band (via bottomFramePadDp) and
 *  the composition's internal frame pad (the
 *  recorded branch beside taskbarPadsDp) must
 *  agree to the pixel: pre-v207 the window
 *  path demanded an EXACT screen-dims match
 *  while the composition trusted the tolerant
 *  dockSurfaceMatches (v142 — same shape,
 *  |dW|+|dH| <= 96dp), so a recording inside
 *  tolerance but not exact (the activity-vs-
 *  service Configuration rounding
 *  dockSurfaceMatches exists for) sized the
 *  window band from the system-bar fallback
 *  while the composition padded from the
 *  recording — the frame rode above the
 *  window's top edge and the platform clipped
 *  the dock icons' tops in a straight line,
 *  straddling the Library sheet's bottom edge.
 *  Both consumers now take the pad from this
 *  decision: the recorded bottom when the
 *  recording exists and its surface matches
 *  (tolerant predicate), else the caller's
 *  system-bar fallback. Pure, tested. */
fun taskbarRecordedFramePadDp(
        recordedTopDp: Float,
        recordedWDp: Int, recordedHDp: Int,
        configWDp: Int, configHDp: Int,
        recordedBottomDp: Float,
        fallbackPadDp: Float): Float =
    if (recordedTopDp >= 0f &&
            dockSurfaceMatches(recordedWDp,
                recordedHDp, configWDp, configHDp))
        recordedBottomDp.coerceAtLeast(0f)
    else fallbackPadDp.coerceAtLeast(0f)

/** v129 ROOT CAUSE (Barney video: taskbar rail
 *  background still too short beside the Library,
 *  dock pill itself fine after v128): v121 gave
 *  the rail window explicit maximum-bounds height,
 *  but this was the ONE overlay window that never
 *  got the v114 full-display combination — it had
 *  FLAG_LAYOUT_IN_SCREEN + fitInsetsTypes=0 only,
 *  no FLAG_LAYOUT_NO_LIMITS and no cutout mode.
 *  Without NO_LIMITS Android/Samsung clamps the
 *  window frame to the inset display frame
 *  (status/nav/cutout zones excluded), so the
 *  requested full height was clipped short and
 *  the rail backdrop (fillMaxHeight of that
 *  window) ended before the physical edges. The
 *  Library activity and capsule got the full
 *  combo in v114; the taskbar shown/rail windows
 *  now get exactly the same: explicit max-bounds
 *  pixels (below) + IN_SCREEN|NO_LIMITS +
 *  fitInsetsTypes=0 + cutout ALWAYS. Dock/search
 *  pixels do not move: the composition already
 *  pads by the measured window offset/gap
 *  (winOffset/frameInsets), which simply becomes
 *  0/0 once the window truly reaches the edges.
 *  Trigger window geometry is settled and does
 *  NOT get this (its strip must stay clamped
 *  clear of the capsule/nav zones). Pure. */
fun taskbarShownWindowFlags(base: Int): Int =
    fullDisplayOverlayFlags(base)

/** v129: shown-window size by construction —
 *  side rail: rail width x FULL display height;
 *  bottom rail: FULL display width x band height;
 *  full shown window: full display. Never
 *  MATCH_PARENT, never the inset frame. Pure. */
fun taskbarShownWindowSizePx(railWindow: Boolean,
                             dockPosition: String,
                             fullWPx: Int, fullHPx: Int,
                             railWPx: Int,
                             bandPx: Int): Pair<Int, Int> =
    when {
        railWindow && dockPosition != "bottom" ->
            railWPx to fullHPx
        railWindow -> fullWPx to bandPx
        else -> fullWPx to fullHPx
    }

/** v112 (capsule dead after taskbar triggered):
 *  side trigger strip top (dp). Centred as
 *  settled, but never covering the capsule
 *  pancake zone at the top corner of the same
 *  edge — in outer landscape the centred 96dp
 *  strip (top ~158dp of ~412dp) overlapped the
 *  pancake window bottom, and this window is
 *  added after the capsule, so it ate pancake
 *  taps in the overlap. Shift down only as far
 *  as clearing the zone (+8dp) requires; tall
 *  surfaces keep the exact centred position.
 *  Bottom dock trigger is bottom-centre, capsule
 *  top corner — no overlap, unchanged. Pure. */
fun taskbarSideTriggerTopDp(surfaceHeightDp: Int,
                            triggerHeightDp: Int,
                            capsuleZoneBottomDp: Int,
                            dockCentreDp: Float = -1f): Int {
    val centred = if (dockCentreDp >= 0f)
        (dockCentreDp - triggerHeightDp / 2f).toInt()
        else (surfaceHeightDp - triggerHeightDp) / 2
    val clearTop = capsuleZoneBottomDp + 8
    val maxTop = (surfaceHeightDp -
        triggerHeightDp - 8).coerceAtLeast(0)
    return centred.coerceAtLeast(clearTop)
        .coerceAtMost(maxOf(maxTop, clearTop))
}

/** v112: rail/band backdrop scrim alphas
 *  matching the Library sheet (sheetSolid +
 *  vertical scrim .16/.06/.20 in
 *  LibraryOverlayActivity). Without it the rail
 *  read as a lighter divider strip beside the
 *  sheet (measured 28,30,45 vs sheet 26,28,41
 *  side, 22,24,36 bottom). Side rail is full
 *  height: same vertical gradient. Bottom band
 *  continues the sheet's bottom stop (.20)
 *  uniformly. Pure, tested. */
fun taskbarRailScrimAlphas(
        dockPosition: String): List<Float> =
    if (dockPosition == "bottom")
        listOf(.20f, .20f)
    else listOf(.16f, .06f, .20f)

fun taskbarTriggerTouchable(hidden: Boolean,
                            libraryOpen: Boolean): Boolean =
    // v108 (Barney): the strip stays touchable
    // while the Library is open — going
    // non-touchable mid-gesture cancelled the
    // overswipe, so swiping back in the same
    // gesture could never retract. The strip sits
    // in the rail/nav zone the Library window
    // excludes, and the shown rail window above
    // it takes new touches; only the in-flight
    // gesture keeps reporting here.
    !hidden

/** v108 (Barney): reversible continuous gesture.
 *  Overswipe opened the Library (stage 2);
 *  swiping back below 48dp inward in the same
 *  gesture retracts to the taskbar (stage 1,
 *  hysteresis under the 72dp stage line so it
 *  does not flap); swiping back past the start
 *  (-18dp) hides the bar (stage 0). Pure. */
fun taskbarSwipeReverseStage(stage: Int,
                             inwardDp: Float): Int = when {
    stage >= 2 && inwardDp < 48f -> 1
    stage >= 1 && inwardDp < -18f -> 0
    else -> stage }

/** v105 (Barney: gradual background, taskbar
 *  alone unchanged): rail backdrop alpha stops,
 *  gradient start -> end. Painted only behind
 *  the dock rail/band and multiplied by the
 *  Library open fraction, so the summoned
 *  taskbar alone is still the exact dock copy
 *  with no extra background; the rail sheet
 *  fades in as the Library slides in and out
 *  as it leaves. Strongest at the dock edge,
 *  fading toward the Library sheet. Pure. */
fun taskbarRailBackdropStops(
        dockPosition: String): List<Pair<Float, Float>> =
    when (dockPosition) {
        // Horizontal, start = inner edge.
        "right" -> listOf(0f to 1f, .5f to 1f,
            1f to 1f)
        // Horizontal, start = dock edge.
        "left" -> listOf(0f to 1f, .5f to 1f,
            1f to 1f)
        // Vertical, start = top (inner) edge.
        else -> listOf(0f to 1f, .5f to 1f,
            1f to 1f)
    }

/** v105 (Barney video, outer portrait bottom
 *  dock: continuous swipe opens the Library when
 *  he only wants the taskbar, and fights him):
 *  v104's Library stage fired at 72dp of travel —
 *  inside a normal taskbar-only swipe, which
 *  easily travels that far before stopping. The
 *  Library stage now needs BOTH much longer
 *  travel (well past the dock rail/band: side
 *  rail is 92dp, bottom band 118dp) AND a
 *  deliberate pace: either the gesture has been
 *  at/after the taskbar stage for a hold
 *  (~300ms) without still flicking fast, or it
 *  travels a further 72dp (a very long swipe is
 *  deliberate however fast). A taskbar-only
 *  swipe stops at the bar; a deliberate
 *  continued swipe — slow, or long, or held at
 *  length then nudged — still opens the Library
 *  in the same gesture. Tap summon and the
 *  taskbar's own Library handle are unchanged.
 *  Pure, tested. (taskbarSwipeStage in HomeData
 *  still reports stage 2 from 72dp; this gates
 *  acting on it.) */
const val TASKBAR_LIBRARY_SWIPE_SIDE_MIN_DP = 152f
const val TASKBAR_LIBRARY_SWIPE_BOTTOM_MIN_DP = 168f
const val TASKBAR_LIBRARY_SWIPE_HOLD_MS = 300L
const val TASKBAR_LIBRARY_SWIPE_FAST_DP_PER_SEC = 1100f
const val TASKBAR_LIBRARY_SWIPE_LONG_EXTRA_DP = 72f

fun taskbarLibrarySwipeArmed(dockPosition: String,
                             inwardDp: Float,
                             msSinceSummon: Long,
                             velocityDpPerSec: Float): Boolean {
    val minDp = if (dockPosition == "bottom")
        TASKBAR_LIBRARY_SWIPE_BOTTOM_MIN_DP
        else TASKBAR_LIBRARY_SWIPE_SIDE_MIN_DP
    if (inwardDp < minDp) return false
    if (inwardDp >= minDp +
            TASKBAR_LIBRARY_SWIPE_LONG_EXTRA_DP)
        return true
    return msSinceSummon >=
        TASKBAR_LIBRARY_SWIPE_HOLD_MS &&
        velocityDpPerSec <=
            TASKBAR_LIBRARY_SWIPE_FAST_DP_PER_SEC
}

/** v105 (Barney: Back does not retract the
 *  taskbar): the shown window was
 *  FLAG_NOT_FOCUSABLE, so Back (button or
 *  gesture) went to the app underneath and
 *  navigated it / did nothing visible. While
 *  the bar alone is shown it is already modal
 *  for touch (full-screen, tap-outside hides),
 *  so it now also takes key focus — but with
 *  FLAG_ALT_FOCUSABLE_IM set while focusable,
 *  which per Android docs requests NOT to be
 *  the IME target even though focusable (the
 *  inverse of the v91 probe bug: ALT with
 *  NOT_FOCUSABLE asked TO be the IME target).
 *  No window of ours becomes an IME target, the
 *  bar still never summons over the keyboard,
 *  and focus returns to the app the moment the
 *  bar hides. While the Library is open the
 *  shown window goes back to NOT_FOCUSABLE so
 *  the Library activity owns Back (Back ->
 *  taskbar, existing); a submenu over either
 *  takes focus so Back closes it first. Pure. */
fun taskbarShownFocusable(shown: Boolean,
                          libraryOpen: Boolean,
                          menuOpen: Boolean): Boolean =
    shown && (!libraryOpen || menuOpen)

/** v105: what Back does while the taskbar is
 *  up. "menu" = close submenu only, "hide" =
 *  retract the bar (consume Back, app does not
 *  navigate), "none" = not ours (Library open:
 *  its BackHandler returns to the taskbar).
 *  Pure, tested. */
fun taskbarBackAction(shown: Boolean,
                      libraryOpen: Boolean,
                      menuOpen: Boolean): String = when {
    !shown -> "none"
    menuOpen -> "menu"
    libraryOpen -> "none"
    else -> "hide" }

/** v105: button Back can arrive as both a
 *  KEYCODE_BACK and an OnBackInvoked callback
 *  on some builds; one physical press must act
 *  once (else menu-close would also hide).
 *  Pure. */
fun taskbarBackDebounced(lastHandledMs: Long,
                         nowMs: Long): Boolean =
    lastHandledMs > 0L && nowMs - lastHandledMs < 250L

/** v120 (Barney screenshot: taskbar off while the
 *  Library stayed open; swipe-out must retract
 *  BOTH at the same time): ROOT CAUSE was two
 *  independent booleans (shown / libraryOpen) plus
 *  a separate Library activity. updateShown(false)
 *  cleared both booleans locally but never told
 *  the Library activity to close, so every
 *  swipe-out path on the bar (dock gaps, icon
 *  drag, handle) orphaned the Library on screen
 *  with no taskbar beside it.
 *  One locked phase replaces the booleans:
 *  Library implies the taskbar rail is shown, and
 *  the only way out of Library is retractLibrary
 *  (back / return handle -> taskbar alone) or
 *  hideAll (swipe out, X, launch, search, Back,
 *  auto-hide, keyboard, launcher foreground),
 *  which closes the Library activity in the same
 *  transition. No state exists where the Library
 *  is open and the taskbar is off. Pure, tested. */
enum class TaskbarPhase { Hidden, Taskbar, Library }

fun taskbarPhaseTransition(current: TaskbarPhase,
                           event: String): TaskbarPhase =
    when (event) {
        "show" -> if (current == TaskbarPhase.Hidden)
            TaskbarPhase.Taskbar else current
        "openLibrary" ->
            if (current == TaskbarPhase.Taskbar)
                TaskbarPhase.Library else current
        "retractLibrary" ->
            if (current == TaskbarPhase.Library)
                TaskbarPhase.Taskbar else current
        "hideAll" -> TaskbarPhase.Hidden
        else -> current }

/** v202 Item B (battery audit S1): the
 *  taskbar poll loop's gate, pure. The loop
 *  reposted forever — 400ms while the bar is
 *  shown / the IME is up, 1200ms otherwise,
 *  with a usage-stats query at most once per
 *  2s — and had NO screen-state check at all:
 *  it polled all night with the screen off.
 *  Stop — the bar is not live (pre-v202
 *  behaviour, unchanged). PauseScreenOff —
 *  live but the screen is off: no repost, no
 *  query; the service's SCREEN_ON receiver
 *  restarts the loop via ensureImePolling.
 *  Run — live and awake: the tick proceeds
 *  exactly as before. */
enum class TaskbarPollGate {
    Run, Stop, PauseScreenOff }

fun taskbarPollGate(live: Boolean,
        screenInteractive: Boolean):
        TaskbarPollGate = when {
    !live -> TaskbarPollGate.Stop
    !screenInteractive ->
        TaskbarPollGate.PauseScreenOff
    else -> TaskbarPollGate.Run
}

class TaskbarOverlayService : Service(), LifecycleOwner,
    ViewModelStoreOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore = ViewModelStore()
    private val savedStateController =
        SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateController.savedStateRegistry

    private lateinit var wm: WindowManager
    private var triggerRoot: ComposeView? = null
    // v98: shown bar lives in its OWN full-screen
    // window, added on summon and removed after
    // slide-out. Neither window ever resizes
    // between trigger and shown (see updateShown).
    // v106: two shown windows, never resized —
    // full-screen (bar alone / submenu) and
    // rail/band (Library alongside), swapped
    // add/remove. shownRoot is whichever is up.
    private var fullRoot: ComposeView? = null
    private var railRoot: ComposeView? = null
    private var railGeometryKey: String? = null
    // v145: geometry keys for full + trigger
    // windows (see taskbarShownGeometryKey).
    private var fullGeometryKey: String? = null
    private var triggerGeometryKey: String? = null
    private val shownRoot: ComposeView?
        get() = if (shownRailOnly) railRoot ?: fullRoot
            else fullRoot ?: railRoot
    private val handler = Handler(Looper.getMainLooper())
    // v120: one locked phase (see
    // taskbarPhaseTransition). shown/libraryOpen
    // are derived reads of it, so composition and
    // every existing guard keep working while the
    // impossible state (Library open, taskbar off)
    // cannot be represented.
    private var phase by mutableStateOf(
        TaskbarPhase.Hidden)
    private val shown: Boolean
        get() = phase != TaskbarPhase.Hidden
    // v103: Library overlay open alongside the bar —
    // no auto-hide, tap-outside does not hide, the
    // handle becomes the return handle's pair.
    private val libraryOpen: Boolean
        get() = phase == TaskbarPhase.Library
    private fun transition(event: String) {
        phase = taskbarPhaseTransition(phase, event) }
    // v105: shown window currently rail/band-sized
    // (Library alongside); composition reads it for
    // bottom-band frame padding.
    private var shownRailOnly by mutableStateOf(false)
    // v105: Back handling for the shown bar (see
    // taskbarShownFocusable). Callback stored as
    // Any: OnBackInvokedCallback is API 33+ and
    // minSdk is 31, so it is only ever touched
    // inside SDK-guarded blocks.
    private var lastBackHandledMs = 0L
    // v77: window stays full-size while the bar
    // slides back toward its edge, then shrinks.
    private var windowShown by mutableStateOf(false)
    private var dockApps by mutableStateOf<List<AppEntry>>(emptyList())
    private var recentApps by mutableStateOf<List<AppEntry>>(emptyList())
    private var menuApp by mutableStateOf<AppEntry?>(null)
    private var menuIconBounds: android.graphics.Rect? = null
    private var suggestedKeys by mutableStateOf<Set<String>>(emptySet())
    private var imeVisible by mutableStateOf(false)
    // v123: foreground app lightness for the trigger
    // handle. Package from accessibility window
    // events (GestureAccessibilityService) or, when
    // that is off, usage-stats foreground events on
    // the existing IME tick (throttled, only while
    // the trigger is live over another app).
    private var usageForegroundPackage by
        mutableStateOf<String?>(null)
    private var lastUsageForegroundCheckMs = 0L
    private val appLightCache =
        mutableMapOf<String, Boolean?>()
    // v90: live navigation mode (bottom summon).
    private var gestureNav by mutableStateOf(true)
    // v95: current surface, refreshed on fold/
    // rotate so trigger/slide/bar follow the
    // actual dock live (inner portrait = bottom).
    private var innerScreen by mutableStateOf(false)
    private var innerLandscape by mutableStateOf(false)

    private fun refreshSurface() {
        val config = resources.configuration
        val inner = config.smallestScreenWidthDp >= 600
        val rotation = try { display?.rotation ?: -1 }
            catch (e: Exception) { -1 }
        val landscape = effectiveInnerLandscape(
            inner = inner,
            genuineFoldable =
                DeviceForm.isGenuineFoldable(this),
            multiWindow = false,
            rotation = rotation,
            configLandscape = config.orientation ==
                android.content.res.Configuration
                    .ORIENTATION_LANDSCAPE)
        if (inner != innerScreen) innerScreen = inner
        if (landscape != innerLandscape)
            innerLandscape = landscape
    }

    private fun effectiveDockPos(prefs: Prefs): String =
        effectiveDockPosition(prefs.dockPosition,
            innerScreen, innerLandscape)
    private var navObserver: ContentObserver? = null
    // v91: keyboard state sampled from
    // WindowMetrics (see sampleImeOpen) — no
    // overlay window of ours is an IME target.
    private var imePolling = false
    private var dragHint by mutableStateOf<String?>(null)
    private val autoHide = Runnable { updateShown(false) }
    // v108: gesture hid the bar right after a
    // same-gesture Library retract; the Library's
    // delayed "summon" must not re-show it.
    private var suppressSummonUntilMs = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (CrashGuard.safeModeArmed(this)) { stopSelf(); return }
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        wm = getSystemService(WindowManager::class.java)
        startAsForeground()
        // v202 Item B: the shared screen-state
        // feed + this service's own poll
        // stop/start receiver.
        ScreenState.ensureRegistered(this)
        try { registerReceiver(screenReceiver,
            IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(
                    Intent.ACTION_SCREEN_OFF) })
        } catch (e: Exception) { }
        FoldPostureTracker.start(this)
        gestureNav = gestureNavigation(this)
        // v90: react live when the user switches
        // between gesture and button navigation.
        navObserver = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                gestureNav = gestureNavigation(
                    this@TaskbarOverlayService)
                layoutWindow()
            }
        }.also { obs ->
            try { contentResolver.registerContentObserver(
                Settings.Secure.getUriFor("navigation_mode"),
                false, obs) } catch (e: Exception) { }
        }
        refreshSurface()
        buildTriggerWindow()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onStartCommand(intent: Intent?, flags: Int,
                                startId: Int): Int {
        if (CrashGuard.safeModeArmed(this) ||
            !Settings.canDrawOverlays(this)) {
            stopSelf(); return START_NOT_STICKY }
        // v101: Library overlay handle swipes back
        // to the taskbar. Short delay so the overlay
        // has finished and foreground is the app
        // again (v102: 380ms read as a dead gap —
        // 150ms is enough for the fade); updateShown
        // still refuses over keyboard.
        when (intent?.action) {
            // v103: Back / return handle from the
            // Library — bar is already alongside, just
            // resume auto-hide (summon if it hid).
            "summon" -> handler.postDelayed({
                transition("retractLibrary")
                // v105: restore full-screen shown
                // window + trigger touchability now
                // the Library is gone.
                layoutWindow()
                if (shown) restartAutoHide()
                else if (System.currentTimeMillis() >=
                        suppressSummonUntilMs)
                    updateShown(true) }, 150)
            // v103: X / app launch from the Library
            // closes everything, bar included.
            "hide" -> handler.post {
                transition("retractLibrary")
                if (shown) updateShown(false) }
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(
        newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        gestureNav = gestureNavigation(this)
        // v95: fold/rotate can move the actual dock
        // (inner portrait bottom <-> side); the
        // trigger window and shown bar follow live.
        // v145: rotation while out rebuilds every
        // window at the new geometry in this same
        // beat (layoutWindow geometry keys) — no
        // stale portrait window in landscape, no
        // ghost rail, one dock copy. A slide-out in
        // flight settles cleanly (window removed,
        // handle correct for the new orientation);
        // an open submenu's icon bounds are stale,
        // so it closes. Auto-hide restarts so the
        // bar cannot retract mid-rotation.
        refreshSurface()
        menuApp = null; dragHint = null
        if (windowShown && !shown) {
            handler.removeCallbacks(removeShownWindow)
            removeShownWindow.run() }
        layoutWindow()
        if (shown && !libraryOpen) restartAutoHide()
        handler.post { layoutWindow() }
    }

    override fun onDestroy() {
        navObserver?.let { try { contentResolver.unregisterContentObserver(it) } catch (e: Exception) { } }
        navObserver = null
        // v202 Item B: the screen receiver goes
        // with the service.
        try { unregisterReceiver(screenReceiver) }
        catch (e: Exception) { }
        handler.removeCallbacks(autoHide)
        handler.removeCallbacks(imePoll)
        imePolling = false
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        handler.removeCallbacks(removeShownWindow)
        clearShownExclusion()
        removeShownWindows()
        triggerRoot?.let { try { wm.removeView(it) } catch (e: Exception) { } }
        triggerRoot = null
        viewModelStore.clear()
        super.onDestroy()
    }

    private fun startAsForeground() {
        val channelId = "taskbar_overlay"
        val nm = getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(
            channelId, tr("Taskbar"),
            NotificationManager.IMPORTANCE_MIN).apply {
            description = tr("Keeps the Boo(k) Taskbar handle available over other apps")
            setShowBadge(false)
        })
        val open = PendingIntent.getActivity(this, 8,
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(this, channelId)
            .setContentTitle(tr("Taskbar is on"))
            .setContentText(tr("Tap the handle at the edge of the screen to open the taskbar."))
            .setSmallIcon(R.drawable.ic_shortcut_search)
            .setContentIntent(open).setOngoing(true).build()
        try {
            if (Build.VERSION.SDK_INT >= 34) startForeground(
                7002, notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            else startForeground(7002, notification)
        } catch (e: Throwable) { stopSelf() }
    }

    private fun dp(v: Int): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, v.toFloat(),
        resources.displayMetrics).toInt()

    private fun navBarHeightPx(): Int {
        val id = resources.getIdentifier(
            "navigation_bar_height", "dimen", "android")
        return if (id > 0) resources.getDimensionPixelSize(id)
            else dp(24)
    }

    /** v85 (Barney video: taskbar summoned over the
     *  Messenger keyboard): single keyboard-state
     *  entry point. Opening the keyboard dismisses
     *  a shown taskbar immediately (no slide over
     *  the keys) and the trigger window shrinks to
     *  1x1 non-touchable via layoutWindow, so it
     *  cannot be summoned again until the keyboard
     *  closes. The capsule is untouched. */
    private fun onImeVisibleChanged(v: Boolean) {
        if (v == imeVisible) return
        imeVisible = v
        if (v) closeImmediately()
        // v86: apply NOW, not posted — every frame
        // the trigger stays touchable over the
        // keyboard is a frame it can eat a send tap.
        layoutWindow()
    }

    /** v91 (Barney: keyboard hides pop-up menus
     *  in other apps): ROOT CAUSE was ours. v86's
     *  invisible probe set FLAG_ALT_FOCUSABLE_IM
     *  with FLAG_NOT_FOCUSABLE, which requests to
     *  be the input-method target; a full-height
     *  overlay doing that can take keyboard insets
     *  from the foreground app, so it never resizes
     *  and its bottom pop-up menus sit behind the
     *  keyboard. The probe is deleted. Keyboard
     *  state is sampled from WindowMetrics IME
     *  inset instead — reading metrics makes no
     *  window an IME target. Sampled synchronously
     *  before any summon and on a short tick only
     *  while the trigger/bar is live over another
     *  app, so the handle still vanishes with the
     *  keyboard and returns when it closes. */
    private fun sampleImeOpen(): Boolean {
        if (Build.VERSION.SDK_INT < 30) return false
        return try {
            val insets = wm.currentWindowMetrics.windowInsets
            val density = resources.displayMetrics.density
            val imeDp = (insets.getInsets(
                android.view.WindowInsets.Type.ime())
                .bottom / density).toInt()
            val navDp = (insets.getInsets(
                android.view.WindowInsets.Type.navigationBars())
                .bottom / density).toInt()
            taskbarImeOpenFromMetrics(imeDp, navDp)
        } catch (e: Exception) { false }
    }

    /** v123: most recent foreground package from
     *  usage events (existing Usage Access grant,
     *  recents already use it). Null without the
     *  grant or with no recent switch. */
    private fun usageForegroundPackage(): String? {
        if (!hasUsageAccess(this)) return null
        return try {
            val usm = getSystemService(
                android.app.usage.UsageStatsManager::class.java)
                ?: return null
            val end = System.currentTimeMillis()
            val events = usm.queryEvents(
                end - 10L * 60 * 1000, end)
            val event =
                android.app.usage.UsageEvents.Event()
            var pkg: String? = null
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                if (event.eventType ==
                    android.app.usage.UsageEvents.Event
                        .ACTIVITY_RESUMED ||
                    event.eventType ==
                    android.app.usage.UsageEvents.Event
                        .MOVE_TO_FOREGROUND) {
                    val p = event.packageName
                    if (p != null && p != packageName &&
                        p != "com.android.systemui")
                        pkg = p
                }
            }
            pkg
        } catch (e: Exception) { null }
    }

    /** v123: is the foreground app light or dark?
     *  Resolved from its own theme background
     *  (windowBackground / colorBackground) — no
     *  screenshot, no window content. Apps with an
     *  in-app theme toggle that disagrees with
     *  their declared theme can mismatch; mid
     *  tones stay unknown and keep the theme
     *  palette. Cached per package + night mode. */
    private fun foregroundAppIsLight(
            pkg: String?): Boolean? {
        if (pkg == null || pkg == packageName)
            return null
        val night = resources.configuration.uiMode and
            android.content.res.Configuration
                .UI_MODE_NIGHT_MASK
        val key = pkg + "|" + night
        if (appLightCache.containsKey(key))
            return appLightCache[key]
        val result = try {
            val pm = packageManager
            val launch = pm.getLaunchIntentForPackage(pkg)
            val activityTheme = launch?.component?.let {
                try { pm.getActivityInfo(it, 0).theme }
                catch (e: Exception) { 0 } } ?: 0
            val themeRes = if (activityTheme != 0)
                activityTheme
            else pm.getApplicationInfo(pkg, 0).theme
            if (themeRes == 0) null else {
                val pkgCtx = createPackageContext(pkg, 0)
                val themed = android.view.ContextThemeWrapper(
                    pkgCtx, themeRes)
                val ta = themed.theme.obtainStyledAttributes(
                    intArrayOf(
                        android.R.attr.windowBackground,
                        android.R.attr.colorBackground))
                try {
                    val drawable = ta.getDrawable(0)
                    val argb = when {
                        drawable is
                            android.graphics.drawable
                                .ColorDrawable ->
                            drawable.color
                        ta.hasValue(1) -> try {
                            ta.getColor(1, 0) }
                            catch (e: Exception) { null }
                        else -> null }
                    appBackgroundIsLight(argb)
                } finally { ta.recycle() }
            }
        } catch (e: Exception) { null }
        appLightCache[key] = result
        return result
    }

    private val imePoll = object : Runnable {
        override fun run() {
            val live = !IslandState.launcherForeground.value &&
                !IslandState.settingsForeground.value &&
                allowedOnThisScreen()
            // v202 Item B: the screen-off gate
            // (taskbarPollGate). Stop is the
            // pre-v202 not-live exit;
            // PauseScreenOff parks the loop
            // without a repost until the
            // SCREEN_ON receiver restarts it.
            if (taskbarPollGate(live,
                    IslandState.screenInteractive
                        .value) !=
                    TaskbarPollGate.Run) {
                imePolling = false; return }
            onImeVisibleChanged(sampleImeOpen())
            // v123: foreground package fallback for
            // handle lightness, at most every 2s and
            // only on this already-live tick.
            val nowMs = System.currentTimeMillis()
            if (GestureAccessibilityService
                    .foregroundPackage == null &&
                nowMs - lastUsageForegroundCheckMs >=
                    2000L) {
                lastUsageForegroundCheckMs = nowMs
                usageForegroundPackage()?.let {
                    if (it != usageForegroundPackage)
                        usageForegroundPackage = it }
            }
            // v124 battery: 400ms only while the bar
            // is shown or the keyboard is open (handle
            // must vanish/return promptly); hidden
            // with no keyboard, 1.2s is plenty — summon
            // re-samples synchronously before showing.
            handler.postDelayed(this,
                if (shown || imeVisible) 400L else 1200L)
        }
    }

    private fun ensureImePolling() {
        if (imePolling) return
        // v202 Item B: never (re)start the poll
        // while the screen is off — the
        // SCREEN_ON receiver calls back in.
        if (IslandState.launcherForeground.value ||
            IslandState.settingsForeground.value ||
            !IslandState.screenInteractive.value ||
            !allowedOnThisScreen()) return
        imePolling = true
        handler.post(imePoll)
    }

    /** v202 Item B: the taskbar poll's screen
     *  lifecycle. SCREEN_OFF parks the loop
     *  immediately (it does not wait for the
     *  next tick to notice); SCREEN_ON restarts
     *  it through the normal ensure path, so a
     *  bar that was live when the screen went
     *  off polls again the moment the user is
     *  back. The shared ScreenState receiver
     *  (Island.kt) feeds IslandState; this one
     *  owns only the loop's stop/start. */
    private val screenReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                    c: Context?, i: Intent?) {
                when (i?.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        handler.removeCallbacks(
                            imePoll)
                        imePolling = false }
                    Intent.ACTION_SCREEN_ON ->
                        ensureImePolling()
                }
            }
        }

    // v98 (Barney video: closing animation looks
    // silly): frame-extracted, the bar did not
    // slide cleanly out — it squashed horizontally
    // against the edge, icons narrowing, on BOTH
    // open and close. ROOT CAUSE: one window was
    // resized between the slim trigger strip and
    // full-screen on every summon/dismiss, and
    // Android/Samsung animates an overlay window
    // frame change by scaling its surface to the
    // new bounds, anchored at the gravity edge.
    // That surface squash ran on top of the slide
    // offset. FIX: two windows that never resize
    // in that transition — the trigger strip stays
    // strip-sized (handle hidden, non-touchable
    // while shown) and the shown bar is its own
    // full-screen window added before slide-in and
    // removed only after slide-out completes.
    // Slide itself is graphicsLayer translation
    // (draw-only, no relayout), mirroring open.
    private val removeShownWindow = Runnable {
        if (!shown) {
            // v101: submenu rides the slide-out and
            // is cleared with the window — no orphan.
            menuApp = null; dragHint = null
            windowShown = false
            shownRailOnly = false
            clearShownExclusion()
                removeShownWindows()
            layoutWindow()
        }
    }

    /** v102: the shown window's gesture-exclusion
     *  rect is the Library handle's bounds (set from
     *  composition); it must not outlive the window. */
    private fun clearShownExclusion() {
        if (Build.VERSION.SDK_INT >= 29) try {
            shownRoot?.systemGestureExclusionRects =
                emptyList() } catch (e: Exception) { }
    }

    /** v102: a drag on the bar (handle, dock gaps,
     *  icon) cancels the 5s auto-hide; ending or
     *  cancelling it without launching/hiding
     *  restarts the timer instead of leaving the
     *  bar up forever or vanishing mid-drag. */
    private fun restartAutoHide() {
        handler.removeCallbacks(autoHide)
        if (shown && !libraryOpen)
            handler.postDelayed(autoHide, 5000)
    }

    /** v105: Back while the bar is up (button
     *  KEYCODE_BACK via the shown root key listener,
     *  gesture/predictive via OnBackInvoked).
     *  Consumes the press when it acts, so the
     *  app underneath never navigates. */
    private fun handleTaskbarBack(): Boolean {
        val now = android.os.SystemClock.uptimeMillis()
        if (taskbarBackDebounced(lastBackHandledMs, now))
            return true
        return when (taskbarBackAction(shown, libraryOpen,
                menuApp != null)) {
            "menu" -> {
                // v108 (Barney: submenu hard to
                // close, handle lingered): Back
                // closes the submenu AND the bar
                // in one press (Library alongside
                // keeps its rail).
                lastBackHandledMs = now
                menuApp = null; dragHint = null
                if (!libraryOpen) updateShown(false)
                else { layoutWindow(); restartAutoHide() }
                true }
            "hide" -> {
                lastBackHandledMs = now
                updateShown(false); true }
            else -> false }
    }

    private fun closeImmediately() {
        handler.removeCallbacks(autoHide)
        handler.removeCallbacks(removeShownWindow)
        // v120 state lock: keyboard/launcher closing
        // the bar closes the Library with it.
        if (libraryOpen)
            LibraryOverlayState.requestClose()
        transition("hideAll")
        windowShown = false
        shownRailOnly = false
        menuApp = null
        dragHint = null
        clearShownExclusion()
        removeShownWindows()
    }

    private fun updateShown(v: Boolean) {
        // v85: never summon over the keyboard, even
        // if a stale trigger gesture lands. v91:
        // sample the keyboard right now too, so a
        // gesture landing between poll ticks still
        // cannot summon over it.
        if (v && (imeVisible || sampleImeOpen())) {
            onImeVisibleChanged(true); return }
        handler.removeCallbacks(autoHide)
        // v119 (Dávid: open menu, flick taskbar
        // back, menu stayed orphaned over the
        // Library): submenu state must never
        // outlive a hide/show cycle. It was only
        // cleared when the shown window was
        // removed after slide-out; a flick-back
        // plus re-summon (or Library alongside)
        // resurrected it. Clear on hide AND on
        // fresh show.
        menuApp = null; dragHint = null
        if (v) {
            handler.removeCallbacks(removeShownWindow)
            if (fullRoot == null && railRoot == null)
                buildShownWindow()
            windowShown = true
            transition("show")
            loadAppsAsync()
            if (!libraryOpen)
                handler.postDelayed(autoHide, 5000)
        } else {
            // v120 state lock: hiding the taskbar
            // retracts the Library in the SAME
            // transition (swipe out = both go).
            // Clearing a local flag alone orphaned
            // the Library activity on screen.
            val wasLibrary = libraryOpen
            transition("hideAll")
            if (wasLibrary)
                LibraryOverlayState.requestClose()
            // Slide-out first in the still-full-size
            // shown window, remove it after — never
            // resize it down to the trigger strip.
            handler.removeCallbacks(removeShownWindow)
            handler.postDelayed(removeShownWindow,
                taskbarShownWindowRemovalDelayMs())
        }
        layoutWindow()
    }

    @Volatile private var loadingApps = false
    private fun loadAppsAsync() {
        // v124: single-flight — rapid summons stacked
        // full app-list loads on unbounded threads.
        if (loadingApps) return
        loadingApps = true
        thread {
            try {
                val prefs = PrefsStore.get(this)
                // v124: cached inventory (dirty-checked)
                // instead of a full reload per summon.
                val apps = refreshAppsIfStale(this)
                    .filter { appKey(it) !in prefs.hiddenApps }
                // v76: mirror the launcher dock exactly —
                // pinned (incl. folders) to dockSize,
                // smart fill, recents only if enabled.
                val keys = prefs.dockKeys
                val allPinned = if (keys == null)
                    defaultDock(apps)
                    else keys.mapNotNull { k ->
                        prefs.folderForKey(k)?.let {
                            prefs.folderEntry(it) }
                            ?: apps.firstOrNull {
                                appKey(it) == k } }
                val pinned = allPinned.take(prefs.dockSize)
                // v93: over-fetch + dedupe exactly like
                // the launcher dock — pinned > suggested
                // > recents, no duplicates, folder
                // members blocked, skip to next.
                val fill = if (!prefs.dockSmartFill ||
                    pinned.size >= prefs.dockSize) emptyList()
                    else smartDockFill(this, apps, pinned,
                        prefs.dockSize - pinned.size + 8)
                val rawRecents = if (!prefs.dockRecents)
                    emptyList()
                    else dockRecents(this, apps,
                        pinned, max = 10,
                        force = true)
                val deduped = dedupeDockApps(
                    pinned = pinned, suggested = fill,
                    recents = rawRecents,
                    suggestedSlots = (prefs.dockSize -
                        pinned.size).coerceAtLeast(0),
                    recentSlots = 2,
                    pinnedMemberKeys = allPinned.flatMap { app ->
                        if (app.packageName == "folder")
                            prefs.folderById(app.className)
                                ?.keys ?: emptyList()
                        else listOf(appKey(app)) }.toSet())
                handler.post {
                    dockApps = deduped.pinned +
                        deduped.suggested
                    recentApps = deduped.recents
                    suggestedKeys = deduped.suggested.map {
                        appKey(it) }.toSet() }
            } catch (e: Exception) { }
            finally { loadingApps = false }
        }
    }

    /** v88 (Barney): taskbar screens choice —
     *  inner = smallest width >= 600dp, same reading
     *  as the launcher; slab always allowed. */
    private fun allowedOnThisScreen(): Boolean {
        val prefs = PrefsStore.get(this)
        val inner = resources.configuration
            .smallestScreenWidthDp >= 600
        return taskbarAllowedOnScreen(prefs.taskbarScreens,
            DeviceForm.isGenuineFoldable(this), inner)
    }

    /** v106: remove both shown windows (slide-out
     *  finished / close immediately / destroy). */
    private fun removeShownWindows() {
        listOf(fullRoot, railRoot).forEach { v ->
            v?.let { try { wm.removeView(it) }
                catch (e: Exception) { } } }
        fullRoot = null; railRoot = null
        railGeometryKey = null
        fullGeometryKey = null
    }

    /** v106: bottom frame pad the composition
     *  will apply (recorded home frame for this
     *  screen, else system-bar inset) — the band
     *  window must contain it plus the 110dp
     *  dock band, or Compose coerces the dock.
     *  v207 S7: the recorded/fallback choice is
     *  taskbarRecordedFramePadDp's — the SAME
     *  decision (and the same tolerant surface
     *  predicate) the composition's frame pad
     *  takes, so window band and composition
     *  frame can never pick different pads
     *  again (Finding A). */
    private fun bottomFramePadDp(prefs: Prefs): Float {
        val config = resources.configuration
        val d = resources.displayMetrics.density
        val fallback = if (
            Build.VERSION.SDK_INT >= 30)
            wm.currentWindowMetrics.windowInsets
                .getInsetsIgnoringVisibility(
                    android.view.WindowInsets
                        .Type.systemBars()).bottom / d
            else navBarHeightPx() / d
        return taskbarRecordedFramePadDp(
            prefs.dockFrameTopDp,
            prefs.dockFrameScreenWDp,
            prefs.dockFrameScreenHDp,
            config.screenWidthDp,
            config.screenHeightDp,
            prefs.dockFrameBottomDp, fallback)
    }

    /** v106: shown-window selection (see
     *  taskbarBottomBandDp). Full-screen and
     *  rail/band are separate windows built at
     *  exact geometry; swapping is add-new then
     *  remove-old, so no shown window ever
     *  resizes (v98 squash) and the bottom band
     *  always contains band + frame pad. A
     *  fold/rotate/nav change while the Library
     *  is open rebuilds the rail window at the
     *  new geometry the same way. Flags-only
     *  updates (Back focus) do not move the
     *  frame, so they cannot squash either. */
    private fun layoutShownWindow(dockPos: String) {
        if (!windowShown) return
        val prefs = PrefsStore.get(this)
        val railOnly = taskbarShownRailOnly(shown,
            libraryOpen, menuApp != null, shownRailOnly,
            windowShown)
        if (railOnly != shownRailOnly)
            shownRailOnly = railOnly
        val bandDp = taskbarBottomBandDp(
            bottomFramePadDp(prefs))
        // Library window excludes the band less
        // the 6dp dock slack (v234 S2): its bottom
        // edge lands flush on the dock surface's
        // top edge. Content/handle keep the 8dp
        // visual frame gap inside the window's
        // own reserve (v112's backdrop reasoning
        // is answered in libraryBottomExclusionDp).
        val exclusionDp = libraryBottomExclusionDp(bandDp)
        if (LibraryOverlayState.bottomBandDp != exclusionDp)
            LibraryOverlayState.bottomBandDp = exclusionDp
        // v145: geometry key includes surface
        // bounds — rotation/fold while shown (or
        // Library alongside) rebuilds the shown
        // window fresh at the new geometry, old
        // hidden first so exactly one dock copy is
        // ever visible, slide settled at rest.
        val maxBounds = try {
            wm.maximumWindowMetrics.bounds
        } catch (e: Exception) { null }
        val key = taskbarShownGeometryKey(railOnly,
            dockPos, maxBounds?.width() ?: 0,
            maxBounds?.height() ?: 0, bandDp)
        if (railOnly) {
            if (railRoot == null ||
                    railGeometryKey != key) {
                val old = railRoot
                old?.alpha = 0f
                railRoot = null
                buildRailWindow(dockPos, bandDp, key)
                old?.let { try { wm.removeView(it) }
                    catch (e: Exception) { } }
            }
            fullRoot?.let { try { wm.removeView(it) }
                catch (e: Exception) { } }
            fullRoot = null; fullGeometryKey = null
        } else {
            if (fullRoot == null ||
                    fullGeometryKey != key) {
                val old = fullRoot
                old?.alpha = 0f
                fullRoot = null
                fullGeometryKey = key
                buildShownWindow()
                old?.let { try { wm.removeView(it) }
                    catch (e: Exception) { } }
            }
            railRoot?.let { try { wm.removeView(it) }
                catch (e: Exception) { } }
            railRoot = null; railGeometryKey = null
        }
        val view = shownRoot ?: return
        val params = view.layoutParams
            as? WindowManager.LayoutParams ?: return
        // v105: key focus for Back (see
        // taskbarShownFocusable). Focusable +
        // FLAG_ALT_FOCUSABLE_IM = focusable but
        // explicitly NOT the IME target, so the
        // app keeps its keyboard/insets (v91).
        // Library open (no submenu): back to
        // NOT_FOCUSABLE, ALT cleared with it.
        val focusable = taskbarShownFocusable(shown,
            libraryOpen, menuApp != null)
        var flags = params.flags
        flags = if (focusable)
            (flags and WindowManager.LayoutParams
                .FLAG_NOT_FOCUSABLE.inv()) or
                WindowManager.LayoutParams
                    .FLAG_ALT_FOCUSABLE_IM
            else (flags or WindowManager.LayoutParams
                .FLAG_NOT_FOCUSABLE) and
                WindowManager.LayoutParams
                    .FLAG_ALT_FOCUSABLE_IM.inv()
        // v138: bottom rail band window lifts out of
        // the Flex lower half in tabletop (compose
        // inside stays exact; full window pads).
        val railYPx = if (railOnly &&
            dockPos == "bottom") dp(
            postureSafeBottomInsetDp(
                FoldPostureState.posture,
                PrefsStore.get(this).foldPostureAvoid,
                resources.configuration
                    .screenHeightDp.toFloat()).toInt())
            else 0
        if (params.flags != flags ||
            params.y != railYPx) {
            params.flags = flags
            params.y = railYPx
            try { wm.updateViewLayout(view, params) }
            catch (e: Exception) { }
        }
        if (focusable) view.post {
            try { view.requestFocus() }
            catch (e: Exception) { } }
    }

    private fun layoutWindow() {
        FoldPostureTracker.refresh(this)
        refreshSurface()
        val prefs = PrefsStore.get(this)
        val dockPos = effectiveDockPos(prefs)
        layoutShownWindow(dockPos)
        if (triggerRoot == null) return
        // v135: handle edge may differ from the dock
        // (conflict helper); shown bar follows dockPos.
        val handleEdge = taskbarHandleEdge(
            prefs.taskbarHandleEdge, dockPos)
        val handleGeom = taskbarHandleGeometry(
            handleEdge, prefs.taskbarHandleSize)
        val side = handleEdge != "bottom"
        // v145: trigger geometry key (edge/size/
        // surface bounds). Rotation, fold or a
        // handle setting change rebuilds the trigger
        // window fresh — old hidden first, exactly
        // one handle, centred on the dock for the
        // new orientation — instead of resizing it
        // in place (frame-animated ghost slide) or
        // leaving it on the old edge. Params below
        // are applied to the fresh window in this
        // same synchronous layout, before any frame.
        val triggerBounds = try {
            wm.maximumWindowMetrics.bounds
        } catch (e: Exception) { null }
        val triggerKey = taskbarTriggerGeometryKey(
            handleEdge, prefs.taskbarHandleSize,
            triggerBounds?.width() ?: 0,
            triggerBounds?.height() ?: 0)
        if (triggerGeometryKey != null &&
                triggerGeometryKey != triggerKey) {
            val old = triggerRoot
            old?.alpha = 0f
            triggerRoot = null
            buildWindow(false, railWindow = false,
                layoutAfter = false)
            old?.let { try { wm.removeView(it) }
                catch (e: Exception) { } }
        }
        triggerGeometryKey = triggerKey
        val view = triggerRoot ?: return
        val params = view.layoutParams as? WindowManager.LayoutParams
            ?: return
        val onLauncher = IslandState.launcherForeground.value ||
            IslandState.settingsForeground.value ||
            !allowedOnThisScreen()
        // v75: never on the launcher beside the dock.
        // v76: never over the keyboard either.
        // v103 (Barney video: handle slides in/out
        // silly on keyboard open/close and app change):
        // the trigger window NEVER resizes for
        // show/hide — resizing 1x1 <-> strip made
        // Android animate the frame change as a slide
        // from the edge. It keeps its strip geometry
        // and only toggles alpha + touchable, so the
        // handle simply appears/disappears (fade) with
        // no translation. Zero trigger over the
        // keyboard: alpha 0 AND non-touchable.
        val triggerHidden = onLauncher || imeVisible
        run {
            // v98: trigger window keeps its strip size
            // while the bar is shown (handle hidden,
            // non-touchable under the shown window) —
            // resizing it was the squash. The shown
            // bar's own full-screen window (v78: drags
            // and menu need the full surface) is added
            // and removed, never resized.
            // v104 (Barney: continue the summon swipe
            // into the Library): while shown the strip
            // stays TOUCHABLE (alpha 0 below) — setting
            // FLAG_NOT_TOUCHABLE mid-gesture cancelled
            // the very swipe that summoned the bar, so
            // it could never continue. The shown
            // window sits above it, so new touches land
            // there; only the in-flight gesture that
            // started on the trigger keeps reporting
            // to it. Launcher/keyboard still zero it.
            // v105: non-touchable while the Library
            // is open too (overlay strip above the
            // Library activity); shown-alone stays
            // touchable for the continuous swipe.
            if (!taskbarTriggerTouchable(triggerHidden,
                    libraryOpen))
                params.flags = params.flags or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
            else params.flags = params.flags and
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            // v100 (Barney: vertical light line through
            // the middle of the taskbar, measured ~24dp
            // wide, dark alpha ~.18, sharp edges, above
            // the icons, full dock height, search pill
            // uniform): the trigger window kept its
            // strip under the shown bar since v98. Make
            // it fully invisible while shown (alpha, no
            // resize — the v98 squash stays fixed) so
            // no second window can seam over the bar.
            params.alpha = if (windowShown ||
                triggerHidden) 0f else 1f
            when {
                side -> {
                    // Trigger on the dock's side: slim
                    // edge strip, vertically centred,
                    // clear of the corners. Gesture-
                    // exclusion rect (below) makes the
                    // system back swipe yield over it;
                    // tap works with button nav too.
                    // v83: touch strip shrunk
                    // (36x220 ate edge buttons like
                    // chat send); handle unchanged.
                    params.width = dp(handleGeom.touchWidthDp)
                    params.height = dp(handleGeom.touchHeightDp)
                    params.gravity = Gravity.CENTER_VERTICAL or
                        if (handleEdge == "left")
                            Gravity.LEFT else Gravity.RIGHT
                    params.x = 0
                    // v112: centred, but shifted down
                    // clear of the capsule pancake
                    // zone on this same edge (outer
                    // landscape overlap ate pancake
                    // taps — see taskbarSideTriggerTopDp).
                    val bounds = try {
                        wm.currentWindowMetrics.bounds
                    } catch (e: Exception) { null }
                    val density = resources
                        .displayMetrics.density
                    val surfaceHDp = if (bounds != null &&
                            density > 0f)
                        (bounds.height() / density).toInt()
                        else resources.configuration
                            .screenHeightDp
                    val recordedAnchorPx = if (bounds != null)
                        capsuleAnchorTopPx(
                            prefs.capsuleAnchorsPx,
                            bounds.width(), bounds.height())
                        else -1
                    val anchorDp = if (recordedAnchorPx >= 0 &&
                            density > 0f)
                        (recordedAnchorPx / density).toInt()
                        else 108
                    // v123 (Barney/David): handle always
                    // vertically in the middle of the
                    // dock. Measured dock centre from
                    // home wins (same surface only);
                    // otherwise the true BiasAlignment
                    // centre with an estimated dock
                    // height. Supersedes the v121
                    // screen-centre-plus-delta anchor,
                    // whose full-rail travel overshot a
                    // moved dock by roughly 2x.
                    val config = resources.configuration
                    // v142: same shared frame as the
                    // dock copy/search (see
                    // taskbarFrameOriginDp): one
                    // surface predicate, bias-delta
                    // travel from the FRAME height
                    // (not physical/config height)
                    // with the full bottom reserve,
                    // and the unmeasured fallback
                    // centre converted to physical
                    // by adding the frame origin —
                    // it previously sat one status
                    // pad high.
                    val measuredValid =
                        prefs.dockCentreDp >= 0f &&
                        dockSurfaceMatches(
                            prefs.dockCentreScreenWDp,
                            prefs.dockCentreScreenHDp,
                            config.screenWidthDp,
                            config.screenHeightDp)
                    val frameRecorded =
                        prefs.dockFrameTopDp >= 0f &&
                        dockSurfaceMatches(
                            prefs.dockFrameScreenWDp,
                            prefs.dockFrameScreenHDp,
                            config.screenWidthDp,
                            config.screenHeightDp)
                    val frameOriginTopDp =
                        if (frameRecorded)
                            prefs.dockFrameTopDp else 0f
                    val frameOriginBottomDp =
                        if (frameRecorded)
                            prefs.dockFrameBottomDp else 0f
                    val frameHeightDp = (surfaceHDp -
                        frameOriginTopDp -
                        frameOriginBottomDp)
                        .coerceAtLeast(1f)
                    val triggerBottomReserveDp =
                        sideSearchReserveDp(
                            prefs.searchButtonStyle) +
                            postureSafeBottomInsetDp(
                                FoldPostureState.posture,
                                prefs.foldPostureAvoid,
                                surfaceHDp.toFloat())
                    val dockCentreDp =
                        if (measuredValid)
                            sideDockTriggerCentreDp(
                                frameHeightDp.toInt(),
                                sideDockBiasForSurface(
                                    prefs.sideDockBias,
                                    surfaceHDp),
                                bottomReserveDp =
                                    triggerBottomReserveDp
                                        .toInt(),
                                dockHeightDp =
                                    prefs.dockCentreHeightDp,
                                measuredCentreDp =
                                    prefs.dockCentreDp,
                                measuredBias =
                                    prefs.dockCentreBias)
                        else sideDockCentrePhysicalDp(
                            frameOriginTopDp,
                            frameHeightDp,
                            triggerBottomReserveDp,
                            400f,
                            sideDockBiasForSurface(
                                prefs.sideDockBias,
                                surfaceHDp))
                    // Dock-centred only when the handle
                    // is on the dock edge (settled v118/
                    // v123 position); a moved handle
                    // centres on the surface, then the
                    // user's along-edge offset applies,
                    // clearing the capsule zone when they
                    // share an edge.
                    val capsuleEdge =
                        if (dockPos == "left") "left" else "right"
                    val baseTopDp =
                        if (handleEdge == dockPos)
                            taskbarSideTriggerTopDp(surfaceHDp,
                                handleGeom.touchHeightDp,
                                capsuleZoneBottomDp(anchorDp),
                                dockCentreDp)
                        else (surfaceHDp -
                            handleGeom.touchHeightDp) / 2
                    val desiredTopDp = postureClampTopDp(
                        taskbarSideHandleTopDp(
                        baseTopDp, prefs.taskbarHandleOffsetDp,
                        surfaceHDp, handleGeom.touchHeightDp,
                        capsuleZoneBottomDp(anchorDp),
                        sameEdgeAsCapsule =
                            handleEdge == capsuleEdge)
                            .toFloat(),
                        handleGeom.touchHeightDp.toFloat(),
                        FoldPostureState.posture,
                        prefs.foldPostureAvoid,
                        surfaceHDp.toFloat()).toInt()
                    val centredTopDp = (surfaceHDp -
                        handleGeom.touchHeightDp) / 2
                    params.y = dp(desiredTopDp -
                        centredTopDp)
                }
                else -> {
                    // v78 (Barney): bottom trigger was
                    // unreachable inside the nav strip
                    // (system gesture area eats it).
                    // Now a capsule-pancake handle
                    // peeking from the bottom edge:
                    // 40dp tall touch area at the very
                    // edge, only a slim pill visible,
                    // hidden while the IME is open.
                    // v79: window fitInsetsTypes=0 so
                    // the pill position is ours to set;
                    // v117 it sits above the gesture/
                    // navigation bar in both nav modes.
                    // v83: touch strip shrunk
                    // 190x40 -> 140x28 (edge buttons).
                    params.width = dp(handleGeom.touchWidthDp)
                    params.height = dp(handleGeom.touchHeightDp)
                    params.gravity = Gravity.BOTTOM or
                        Gravity.CENTER_HORIZONTAL
                    // v91 (Barney: button navigation
                    // does not let the swipe engage):
                    // at the physical edge the strip
                    // sat inside the button nav bar,
                    // whose system window is above
                    // overlays and ate the swipe. With
                    // button navigation the strip sits
                    // just above the nav bar's top
                    // edge; v117 gesture navigation
                    // does the same above the gesture
                    // bar (Barney).
                    params.x = dp(taskbarBottomHandleOffsetDp(
                        prefs.taskbarHandleOffsetDp,
                        resources.configuration.screenWidthDp,
                        handleGeom.touchWidthDp) +
                        postureBookHandleOffsetDp(
                            FoldPostureState.posture,
                            prefs.foldPostureAvoid,
                            resources.configuration
                                .screenWidthDp.toFloat(),
                            dockPos != "left").toInt())
                    params.y = taskbarBottomTriggerOffsetDp(
                        gestureNav,
                        (navBarHeightPx() /
                            resources.displayMetrics.density)
                            .toInt()).let { dp(it) } +
                        dp(postureSafeBottomInsetDp(
                            FoldPostureState.posture,
                            prefs.foldPostureAvoid,
                            resources.configuration
                                .screenHeightDp.toFloat())
                            .toInt())
                }
            }
        }
        try { wm.updateViewLayout(view, params) }
        catch (e: Exception) { }
        ensureImePolling()
        // v102: exclusion rect only while the trigger
        // is actually visible — a hidden 1x1 or the
        // alpha-0 strip under the shown bar must not
        // keep swallowing the system back gesture.
        // (The shown window carries its own rect: the
        // Library handle's bounds.)
        if (Build.VERSION.SDK_INT >= 29) view.post {
            val triggerVisible =
                !IslandState.launcherForeground.value &&
                !IslandState.settingsForeground.value &&
                    allowedOnThisScreen() &&
                    !imeVisible && !windowShown
            try {
                val density = resources.displayMetrics.density
                val rects = if (triggerVisible)
                    exclusionLedger(listOf(ExclusionRectDp(
                        0f, 0f, view.width / density,
                        view.height / density)),
                        view.width / density,
                        view.height / density)
                    else emptyList()
                view.systemGestureExclusionRects = rects.map { r ->
                    android.graphics.Rect(
                        (r.left * density).toInt(),
                        (r.top * density).toInt(),
                        (r.right * density).toInt(),
                        (r.bottom * density).toInt()) } }
            catch (e: Exception) { }
        }
    }

    /** v100 (Barney: search buttons from the taskbar
     *  don't open search bars, just jump home): they
     *  launched MainActivity with no search request.
     *  Open the translucent SearchActivity overlay
     *  directly in the tapped mode, over the current
     *  app; dismissing returns to that app. */
    /** v101 (Barney): exact App Library overlay
     *  above the current app. v102: opened from the
     *  visible handle on the taskbar's inner edge
     *  (tap or inward swipe), not a whole-bar swipe
     *  the icons ate. Latched: once hiding, a second
     *  tap/swipe landing in the same gesture is a
     *  no-op. */
    private fun openLibraryOverlay() {
        if (!shown || libraryOpen) return
        Haptics.folderOpen()
        // v103 (Barney): the taskbar STAYS visible
        // alongside the Library overlay — the Library
        // window excludes the dock rail, this bar
        // remains live beside it. No auto-hide while
        // the Library is open.
        transition("openLibrary")
        handler.removeCallbacks(autoHide)
        menuApp = null
        // v105: shrink the shown window to the rail
        // and kill the trigger strip BEFORE the
        // Library activity appears, so no overlay
        // window sits over its X/handle/tiles.
        layoutWindow()
        try {
            startActivity(Intent(this,
                LibraryOverlayActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) { }
    }

    private fun openTaskbarSearch(mode: SearchMode) {
        if (libraryOpen) LibraryOverlayState.requestClose()
        updateShown(false)
        try {
            startActivity(Intent(this, SearchActivity::class.java)
                .putExtra("search_mode",
                    if (mode == SearchMode.Google) "google"
                    else "device")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) { }
    }

    @OptIn(ExperimentalFoundationApi::class)
    private fun buildTriggerWindow() =
        buildWindow(false, railWindow = false)

    private fun buildShownWindow() =
        buildWindow(true, railWindow = false)

    /** v106: rail/band window at exact geometry
     *  (see taskbarBottomBandDp). */
    private fun buildRailWindow(dockPos: String,
                                bandDp: Int,
                                key: String? = null) {
        railGeometryKey = key ?: "$dockPos/$bandDp"
        buildWindow(true, railWindow = true,
            railDockPos = dockPos, railBandDp = bandDp)
    }

    private fun buildWindow(shownWindow: Boolean,
                            railWindow: Boolean,
                            railDockPos: String = "bottom",
                            railBandDp: Int = 118,
                            layoutAfter: Boolean = true) {
        val prefs = PrefsStore.get(this)
        // v140: capture slide start NOW, before
        // updateShown flips shown (see slideAnim).
        val slideInitialAtBuild = if (shownWindow)
            // v145: rotation rebuild while shown
            // settles at rest — same reading.
            taskbarSlideInitial(shown, libraryOpen,
                railWindow) else 0f
        // v105: shown window root consumes Back
        // while focusable; trigger stays plain
        // (never focusable, never eats Back).
        val view = ComposeView(this).apply {
            if (shownWindow) {
                isFocusable = true
                isFocusableInTouchMode = true
                // v105: Back consumed while focusable
                // (ComposeView is final, so a key
                // listener on the root; predictive
                // back still delivers KEYCODE_BACK
                // to a focused overlay window).
                setOnKeyListener { _, keyCode, event ->
                    if (keyCode ==
                            android.view.KeyEvent.KEYCODE_BACK) {
                        if (event.action ==
                                android.view.KeyEvent.ACTION_DOWN &&
                                event.repeatCount == 0)
                            handleTaskbarBack()
                        true
                    } else false }
            }
            setViewCompositionStrategy(
                ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setViewTreeLifecycleOwner(this@TaskbarOverlayService)
            setViewTreeViewModelStoreOwner(this@TaskbarOverlayService)
            setViewTreeSavedStateRegistryOwner(
                this@TaskbarOverlayService)
            setContent {
                val theme = remember(prefs.colourScheme,
                    prefs.elementDarkness, prefs.materialYouPalette,
                    prefs.materialYouMode, prefs.backgroundTint, prefs.themeMode, prefs.reduceTransparency) {
                    duoTheme(prefs.colourScheme,
                        resolveMaterialYouScheme(
                            this@TaskbarOverlayService,
                            prefs.materialYouPalette,
                            prefs.materialYouMode),
                        prefs.elementDarkness,
                        prefs.materialYouPalette,
                        materialYouDark(prefs.materialYouMode,
                            systemDark(this@TaskbarOverlayService)),
                        systemDark(this@TaskbarOverlayService),
                        backgroundTint = prefs.backgroundTint, themeMode = prefs.themeMode, reduceTransparency = prefs.reduceTransparency) }
                MaterialTheme(colorScheme = duoColorScheme(theme),
                    shapes = expressiveShapes(),
                    typography = expressiveTypography()) {
                    CompositionLocalProvider(
                        LocalDuoTheme provides theme,
                        LocalIconScope provides prefs.iconScope,
                        LocalIconShape provides prefs.iconShape,
                        LocalNotificationDotStyle provides
                            prefs.notificationDotStyle) {
                        val onLauncher =
                            IslandState.launcherForeground.value ||
                                IslandState.settingsForeground.value ||
                                !allowedOnThisScreen()
                        val dockPos = effectiveDockPosition(
                            prefs.dockPosition,
                            innerScreen, innerLandscape)
                        // v105: submenu open/close while
                        // the Library is alongside
                        // expands/shrinks the shown
                        // window (see layoutShownWindow).
                        LaunchedEffect(menuApp, libraryOpen,
                            shown) {
                            if (shownWindow) layoutWindow() }
                        LaunchedEffect(onLauncher, shown,
                            dockPos, imeVisible) {
                            if ((onLauncher || imeVisible) &&
                                windowShown) {
                                closeImmediately()
                                layoutWindow()
                            } else layoutWindow() }
                        if (!shownWindow &&
                            (onLauncher || imeVisible)) {
                            // Dock is already here or the
                            // keyboard is open: no handle
                            // in the trigger window (v98:
                            // it keeps its strip size
                            // regardless). v104: while the
                            // bar is shown the trigger
                            // stays composed (invisible,
                            // alpha 0) so the summon swipe
                            // can continue into the
                            // Library in one gesture —
                            // unmounting it on summon
                            // cancelled that swipe.
                        } else if (!shownWindow) {
                            // v76 trigger: only inside the
                            // system nav/gesture area on the
                            // dock's side. Bottom dock: slim
                            // bar centred in the nav strip.
                            // Side dock: slim vertical bar on
                            // that edge. Tap and/or swipe
                            // (up / inward) per setting.
                            val sideTrigger = taskbarHandleEdge(
                                prefs.taskbarHandleEdge,
                                dockPos) != "bottom"
                            // v123: handle lightness follows
                            // the app underneath (white
                            // Google -> light handle).
                            val foregroundPkg =
                                GestureAccessibilityService
                                    .foregroundPackage
                                    ?: usageForegroundPackage
                            val appIsLight = remember(
                                foregroundPkg,
                                isSystemInDarkTheme()) {
                                foregroundAppIsLight(
                                    foregroundPkg) }
                            // v135: ONE gesture owner for
                            // tap + swipe (audit must-fix
                            // 3). Two competing
                            // pointerInputs (tap + drag)
                            // is the pattern history proved
                            // leaves handles dead. Stage,
                            // Library-arming and reverse
                            // hysteresis logic unchanged;
                            // inward is measured from the
                            // HANDLE edge, which the user
                            // may have moved off the dock.
                            val handleEdge = taskbarHandleEdge(
                                prefs.taskbarHandleEdge, dockPos)
                            val handleGeom = taskbarHandleGeometry(
                                handleEdge, prefs.taskbarHandleSize)
                            val tapOnly = prefs.taskbarHandleTapOnly
                            // v136: trigger as a labelled
                            // button — TalkBack double-tap
                            // summons, custom action opens
                            // the Library (the swipe-stage-2
                            // equivalent). While the bar is
                            // shown the node is CLEARED: the
                            // invisible trigger must never
                            // be a TalkBack trap over the
                            // app (Hide lives on the
                            // Library handle / dock).
                            // Semantics add no touch area;
                            // the v135 one-owner pointer
                            // detector below is untouched.
                            val triggerMod = Modifier.fillMaxSize()
                                .then(if (windowShown)
                                    Modifier.a11yClear()
                                    else Modifier.a11yButton(
                                        label = tr("Taskbar"),
                                        stateDescription =
                                            tr("Hidden"),
                                        onClickLabel =
                                            tr("Show taskbar"),
                                        customActions = listOf(
                                            tr("Open App Library") to {
                                                updateShown(true)
                                                openLibraryOverlay()
                                                Unit })) {
                                        updateShown(true) })
                                .pointerInput(gestureNav, dockPos,
                                    handleEdge, tapOnly,
                                    // v138 posture cancel
                                    FoldPostureState.epoch) {
                                    awaitEachGesture {
                                        val down = awaitFirstDown()
                                        down.consume()
                                        var dx = 0f; var dy = 0f
                                        var stage = 0
                                        var summonAtMs = 0L
                                        val samples =
                                            mutableListOf<Pair<Long, Float>>()
                                        while (true) {
                                            val event =
                                                awaitPointerEvent()
                                            // Multi-finger: never
                                            // a trigger gesture.
                                            if (event.changes.count {
                                                    it.pressed } > 1)
                                                break
                                            val change = event.changes
                                                .firstOrNull {
                                                    it.id == down.id }
                                                ?: break
                                            val delta =
                                                change.positionChange()
                                            dx += delta.x; dy += delta.y
                                            val density = resources
                                                .displayMetrics.density
                                            val inwardDp = when (handleEdge) {
                                                "left" -> dx / density
                                                "right" -> -dx / density
                                                else -> -dy / density }
                                            val crossDp = kotlin.math.abs(
                                                if (handleEdge == "bottom")
                                                    dx else dy) / density
                                            if (change.changedToUp()) {
                                                val travelDp =
                                                    kotlin.math.hypot(
                                                        dx, dy) / density
                                                if (!shown &&
                                                    taskbarTriggerTap(
                                                        change.uptimeMillis -
                                                            down.uptimeMillis,
                                                        travelDp, stage,
                                                        tapOnly) &&
                                                    taskbarTapSummonAllowed(
                                                        dockPos, gestureNav))
                                                    updateShown(true)
                                                break
                                            }
                                            if (!change.pressed) break
                                            if (tapOnly) {
                                                change.consume()
                                                continue
                                            }
                                            change.consume()
                                            val nowMs =
                                                change.uptimeMillis
                                            if (summonAtMs == 0L &&
                                                    inwardDp > 0f)
                                                summonAtMs = nowMs
                                            samples.add(nowMs to inwardDp)
                                            while (samples.size > 1 &&
                                                    nowMs - samples
                                                        .first().first > 120L)
                                                samples.removeAt(0)
                                            val velocity = if (
                                                    samples.size > 1 &&
                                                    nowMs > samples
                                                        .first().first)
                                                kotlin.math.abs(
                                                    inwardDp - samples
                                                        .first().second) *
                                                    1000f / (nowMs -
                                                        samples.first()
                                                            .first)
                                                else 0f
                                            val raw = taskbarSwipeStage(
                                                handleEdge, gestureNav,
                                                inwardDp, crossDp)
                                            val next = when {
                                                raw >= 2 &&
                                                    taskbarLibrarySwipeArmed(
                                                        dockPos,
                                                        inwardDp,
                                                        if (summonAtMs == 0L)
                                                            0L
                                                        else nowMs -
                                                            summonAtMs,
                                                        velocity) -> 2
                                                raw >= 1 -> 1
                                                else -> 0 }
                                            if (next > stage) {
                                                stage = next
                                                if (next >= 1 && !shown)
                                                    updateShown(true)
                                                if (next >= 2)
                                                    openLibraryOverlay()
                                            } else {
                                                val rev =
                                                    taskbarSwipeReverseStage(
                                                        stage, inwardDp)
                                                if (rev < stage) {
                                                    if (stage >= 2 &&
                                                            rev <= 1 &&
                                                            libraryOpen) {
                                                        transition(
                                                            "retractLibrary")
                                                        LibraryOverlayState
                                                            .requestRetract()
                                                        layoutWindow()
                                                        restartAutoHide() }
                                                    if (rev == 0 && shown) {
                                                        suppressSummonUntilMs =
                                                            System.currentTimeMillis() + 800L
                                                        updateShown(false) }
                                                    stage = rev
                                                }
                                            }
                                        }
                                    }
                                }
                            Box(triggerMod) {
                                if (windowShown) {
                                    // Invisible while shown
                                    // (window alpha 0 too);
                                    // detector above stays
                                    // alive for the
                                    // continuous swipe.
                                } else if (sideTrigger) Box(Modifier
                                    .align(if (handleEdge == "left")
                                        Alignment.CenterStart
                                        else Alignment.CenterEnd)
                                    .width(handleGeom.visibleWidthDp.dp)
                                    .height(handleGeom.visibleHeightDp.dp)
                                    .clip(RoundedCornerShape(
                                        topStart = if (handleEdge == "left") 0.dp else 6.dp,
                                        bottomStart = if (handleEdge == "left") 0.dp else 6.dp,
                                        topEnd = if (handleEdge == "left") 6.dp else 0.dp,
                                        bottomEnd = if (handleEdge == "left") 6.dp else 0.dp))
                                    .background(handleFillColor(theme,
                                            isSystemInDarkTheme(),
                                            appIsLight)
                                        .copy(alpha =
                                            taskbarHandleAlpha(
                                                prefs.taskbarHandleOpacity))),
                                    contentAlignment =
                                        Alignment.Center) {
                                    Column(
                                        verticalArrangement =
                                            Arrangement.spacedBy(5.dp),
                                        horizontalAlignment =
                                            Alignment.CenterHorizontally) {
                                        repeat(3) {
                                            Box(Modifier.size(2.5.dp)
                                                .clip(CircleShape)
                                                .background(handleGlyphColor(theme,
                                                        isSystemInDarkTheme(),
                                                        appIsLight)
                                                    .copy(alpha =
                                                        TASKBAR_HANDLE_DOT_ALPHA)))
                                        }
                                    }
                                }
                                else Box(Modifier
                                    .align(Alignment.BottomCenter)
                                    .width(handleGeom.visibleWidthDp.dp)
                                    .height(handleGeom.visibleHeightDp.dp)
                                    // v117: handle floats
                                    // above the gesture/
                                    // nav bar now, so all
                                    // corners round (no
                                    // longer edge-peeking).
                                    .clip(RoundedCornerShape(
                                        5.dp))
                                    .background(handleFillColor(theme,
                                            isSystemInDarkTheme(),
                                            appIsLight)
                                        .copy(alpha =
                                            taskbarHandleAlpha(
                                                prefs.taskbarHandleOpacity))),
                                    contentAlignment =
                                        Alignment.Center) {
                                    Row(
                                        horizontalArrangement =
                                            Arrangement.spacedBy(5.dp),
                                        verticalAlignment =
                                            Alignment.CenterVertically) {
                                        repeat(3) {
                                            Box(Modifier.size(2.5.dp)
                                                .clip(CircleShape)
                                                .background(handleGlyphColor(theme,
                                                        isSystemInDarkTheme(),
                                                        appIsLight)
                                                    .copy(alpha =
                                                        TASKBAR_HANDLE_DOT_ALPHA)))
                                        }
                                    }
                                }
                            }
                        } else {
                            // v75: summoned taskbar mimics the
                            // launcher dock + vertical search
                            // pill in the dock's own position,
                            // same surface/icons/divider.
                            val sideDock = dockPos != "bottom"
                            // v77: slide in from the dock's
                            // own edge (not the corner);
                            // swipe back toward that edge
                            // hides it again.
                            // v78 ROOT CAUSE (Barney:
                            // slides from corner):
                            // animateFloatAsState starts
                            // AT its target on first
                            // composition, so there was
                            // no slide-in at all — only
                            // the window resize/gravity
                            // jump read as corner entry.
                            // Animatable starts off-edge
                            // (1f) and animates in from
                            // the dock's own side/bottom.
                            // v140 ROOT CAUSE (Barney video:
                            // dock pops fully formed): this
                            // composition first runs on
                            // attach, AFTER updateShown has
                            // already flipped shown=true, so
                            // reading shown here gave
                            // initial 0 = at rest, no slide.
                            // slideInitialAtBuild was captured
                            // in buildWindow before the flip
                            // (fresh summon = off-edge 1f;
                            // Library/menu window swaps while
                            // shown = 0f, no re-slide).
                            val slideAnim = remember {
                                androidx.compose.animation
                                    .core.Animatable(
                                        slideInitialAtBuild) }
                            val animatorScale =
                                rememberAnimatorDurationScale()
                            LaunchedEffect(shown) {
                                slideAnim.animateTo(
                                    if (shown) 0f else 1f,
                                    tween(a11yAnimationDurationMs(
                                        TASKBAR_SLIDE_MS,
                                        animatorScale),
                                        easing = androidx.compose
                                            .animation.core
                                            .FastOutSlowInEasing)) }
                            val slide = slideAnim.value
                            // v102: Library handle geometry
                            // anchors to the dock's actual
                            // bounds (window coords = root
                            // Box coords, root fills the
                            // window); root size clamps the
                            // handle in bounds.
                            var dockBounds by remember {
                                mutableStateOf<androidx.compose
                                    .ui.geometry.Rect?>(null) }
                            var rootSize by remember {
                                mutableStateOf(androidx.compose
                                    .ui.unit.IntSize.Zero) }
                            val config =
                                androidx.compose.ui.platform
                                    .LocalConfiguration.current
                            // v79: reserve the fused
                            // section inside the dock
                            // surface, exactly as the
                            // launcher DockBar does, so
                            // both search dots stay
                            // fully visible in the copy.
                            val maxExtent = (if (sideDock)
                                config.screenHeightDp - 72 -
                                    sideSearchReserveDp(
                                        prefs.searchButtonStyle)
                                else config.screenWidthDp -
                                    bottomSearchReserveDp(
                                        prefs.searchButtonStyle)) -
                                if (prefs.searchButtonStyle ==
                                    "fused")
                                    fusedSearchExtraDp(sideDock)
                                else 0
                            val (favCount, recentCount) =
                                dockSlotCounts(dockApps.size,
                                    recentApps.size, maxExtent,
                                    vertical = sideDock)
                            val favs = dockApps.take(favCount)
                            val recs = recentApps.take(recentCount)
                            val iconSize = dockIconSizeDp(
                                favs.size + recs.size, maxExtent,
                                divider = recs.isNotEmpty(),
                                vertical = sideDock)
                            @Composable
                            fun TaskbarIcon(app: AppEntry) {
                                var iconBounds by remember(
                                    app.packageName, app.className) {
                                    mutableStateOf<android.graphics.Rect?>(null) }
                                val iconHost =
                                    androidx.compose.ui.platform
                                        .LocalView.current
                                // v78 ROOT CAUSE (Barney:
                                // icons cannot drag/long-
                                // press): AppIcon/FolderIcon
                                // carry their own tap +
                                // long-press-drag detectors
                                // which consumed every
                                // gesture before the outer
                                // Box saw it. The icon is
                                // visual only here; a
                                // transparent overlay on top
                                // owns tap/long-press/drag.
                                Box(Modifier.onGloballyPositioned { c ->
                                    val b = c.boundsInWindow()
                                    iconBounds = android.graphics.Rect(
                                        b.left.toInt(), b.top.toInt(),
                                        b.right.toInt(), b.bottom.toInt())
                                    if (menuApp == app)
                                        menuIconBounds = iconBounds }) {
                                    val folder =
                                        if (app.packageName == "folder")
                                            prefs.folderById(app.className)
                                        else null
                                    if (folder != null) FolderIcon(
                                        folder, dockApps, false,
                                        iconSize = iconSize,
                                        entry = app, onLongPress = {},
                                        a11yEnabled = false)
                                    else AppIcon(app, showLabel = false,
                                        onLongPress = {},
                                        iconSize = iconSize,
                                        dragManaged = true,
                                        suggested = appKey(app) in suggestedKeys,
                                        a11yEnabled = false)
                                    Box(Modifier.matchParentSize()
                                        .pointerInput(app.packageName,
                                            app.className) {
                                            var dx = 0f; var dy = 0f
                                            detectDragGestures(
                                                onDragStart = {
                                                    dx = 0f; dy = 0f
                                                    handler.removeCallbacks(autoHide) },
                                                onDrag = { change, drag ->
                                                    dx += drag.x; dy += drag.y
                                                    change.consume()
                                                    val hideSwipe = when (dockPos) {
                                                        "left" -> dx < -80f && dy > -60f
                                                        "right" -> dx > 80f && dy > -60f
                                                        else -> dy > 80f }
                                                    if (hideSwipe) {
                                                        dragHint = null
                                                        updateShown(false)
                                                    } else dragHint =
                                                        taskbarDragHint(dx, dy,
                                                            popupWindowAvailableHere(
                                                                this@TaskbarOverlayService))
                                                },
                                                onDragEnd = {
                                                    val hint = dragHint
                                                    dragHint = null
                                                    if (hint != null) {
                                                        launchAppPopup(this@TaskbarOverlayService, app)
                                                        updateShown(false)
                                                    }
                                                    // v102: no-op drag
                                                    // restarts the
                                                    // auto-hide the
                                                    // drag cancelled
                                                    // (no-op if the
                                                    // bar already hid).
                                                    restartAutoHide()
                                                },
                                                onDragCancel = {
                                                    dragHint = null
                                                    restartAutoHide() })
                                        }
                                        .combinedClickable(
                                            onClick = {
                                                menuApp = null
                                                if (libraryOpen)
                                                    LibraryOverlayState
                                                        .requestClose()
                                                launchApp(this@TaskbarOverlayService, app, iconHost, iconBounds)
                                                updateShown(false) },
                                            onLongClick = {
                                                handler.removeCallbacks(autoHide)
                                                Haptics.pickup()
                                                menuIconBounds = iconBounds
                                                menuApp = app })
                                        // v136: the overlay is
                                        // the one TalkBack stop
                                        // for this icon (inner
                                        // icon cleared above).
                                        .a11yButton(
                                            label = app.label,
                                            stateDescription =
                                                a11yJoinDescription(
                                                    listOf(
                                                        tr("Taskbar"),
                                                        if (appKey(app) in
                                                            suggestedKeys)
                                                            tr("For now")
                                                            else null,
                                                        (NotificationDots
                                                            .counts.value[
                                                            app.packageName]
                                                            ?: 0)
                                                            .takeIf {
                                                                it > 0 }
                                                            ?.let {
                                                                a11yCountDescription(
                                                                    it,
                                                                    tr("notification"),
                                                                    tr("notifications")) })),
                                            onClickLabel =
                                                tr("Open") + " " +
                                                    app.label,
                                            onLongClickLabel =
                                                tr("App options"),
                                            customActions = listOf(
                                                tr("Hide taskbar") to {
                                                    updateShown(false)
                                                    Unit }),
                                            onLongClick = {
                                                handler.removeCallbacks(autoHide)
                                                Haptics.pickup()
                                                menuIconBounds = iconBounds
                                                menuApp = app }) {
                                            menuApp = null
                                            if (libraryOpen)
                                                LibraryOverlayState
                                                    .requestClose()
                                            launchApp(this@TaskbarOverlayService, app, iconHost, iconBounds)
                                            updateShown(false) })
                                }
                            }
                            @Composable
                            fun TaskbarDock() {
                                // v128: pin the copy to the
                                // exact home extent (see
                                // taskbarDockExtentDp) —
                                // requiredSize ignores any
                                // min constraint leaking
                                // from the full-height
                                // Library rail window, so
                                // the background can never
                                // stretch beside the
                                // Library. Icons unchanged.
                                val (dockW, dockH) =
                                    taskbarDockExtentDp(
                                        favs.size + recs.size,
                                        iconSize,
                                        divider = recs.isNotEmpty(),
                                        fused = prefs.searchButtonStyle == "fused",
                                        vertical = sideDock)
                                Surface(shape = RoundedCornerShape(26.dp),
                                    color = if (prefs.dockFrameless)
                                        androidx.compose.ui.graphics.Color.Transparent
                                        else theme.dockBg,
                                    // v100: no shadow — through
                                    // the translucent dockBg the
                                    // shadow silhouette reads as
                                    // a dark column down the
                                    // middle over light apps.
                                    // Border + frosted wash
                                    // (below) match home DockBar.
                                    shadowElevation = 0.dp,
                                    modifier = Modifier
                                        .requiredSize(dockW.dp, dockH.dp)
                                        .onGloballyPositioned { c ->
                                            val b = c.boundsInWindow()
                                            if (b != dockBounds)
                                                dockBounds = b }
                                        .border(
                                        if (prefs.dockFrameless) 0.dp else 1.dp,
                                        if (prefs.dockFrameless)
                                            androidx.compose.ui.graphics.Color.Transparent
                                        else theme.border,
                                        RoundedCornerShape(26.dp))
                                        .then(if (prefs.dockFrameless) Modifier
                                            else Modifier.frostedGlass(
                                                theme, 26f))
                                        .pointerInput(dockPos) {
                                            // v102: hide-swipe
                                            // only. The v101
                                            // inward Library
                                            // swipe lived here
                                            // on the dock gaps
                                            // while icons ate
                                            // the drags — it is
                                            // now the visible
                                            // inner-edge handle
                                            // below. Dragging
                                            // cancels auto-hide;
                                            // ending without
                                            // hiding restarts it.
                                            var dx = 0f; var dy = 0f
                                            var hid = false
                                            detectDragGestures(
                                                onDragStart = {
                                                    dx = 0f; dy = 0f
                                                    hid = false
                                                    handler.removeCallbacks(autoHide) },
                                                onDrag = { change, drag ->
                                                    dx += drag.x; dy += drag.y
                                                    val hideSwipe = when (dockPos) {
                                                        "left" -> dx < -60f
                                                        "right" -> dx > 60f
                                                        else -> dy > 60f }
                                                    if (hideSwipe && !hid) {
                                                        hid = true
                                                        change.consume()
                                                        updateShown(false) }
                                                },
                                                onDragEnd = {
                                                    if (!hid)
                                                        restartAutoHide() },
                                                onDragCancel = {
                                                    if (!hid)
                                                        restartAutoHide() })
                                        }) {
                                    if (sideDock) Column(
                                        Modifier.padding(10.dp),
                                        verticalArrangement =
                                            Arrangement.spacedBy(6.dp),
                                        horizontalAlignment =
                                            Alignment.CenterHorizontally) {
                                        favs.forEach { TaskbarIcon(it) }
                                        if (recs.isNotEmpty()) {
                                            Box(Modifier.padding(vertical = 1.dp)
                                                .width(32.dp).height(1.dp)
                                                .background(theme.onSheet
                                                    .copy(alpha = DOCK_DIVIDER_ALPHA)))
                                            recs.forEach { TaskbarIcon(it) }
                                        }
                                        if (prefs.searchButtonStyle == "fused") {
                                            Box(Modifier.padding(vertical = 1.dp)
                                                .width(32.dp).height(1.dp)
                                                .background(theme.onSheet
                                                    .copy(alpha = DOCK_DIVIDER_ALPHA)))
                                            FusedSearchSection(vertical = true,
                                                providerId = prefs.searchProvider,
                                    prefs = prefs,
                                                onDeviceSearch = {
                                                    openTaskbarSearch(SearchMode.Device) },
                                                onGoogleSearch = {
                                                    openTaskbarSearch(SearchMode.Google) })
                                        }
                                    } else Row(
                                        Modifier.height(
                                            BOTTOM_DOCK_HEIGHT_DP.dp)
                                            .padding(horizontal = 10.dp),
                                        horizontalArrangement =
                                            Arrangement.spacedBy(6.dp),
                                        verticalAlignment =
                                            Alignment.CenterVertically) {
                                        favs.forEach { TaskbarIcon(it) }
                                        if (recs.isNotEmpty()) {
                                            Box(Modifier.padding(horizontal = 1.dp)
                                                .width(1.dp).height(32.dp)
                                                .background(theme.onSheet
                                                    .copy(alpha = DOCK_DIVIDER_ALPHA)))
                                            recs.forEach { TaskbarIcon(it) }
                                        }
                                        if (prefs.searchButtonStyle == "fused") {
                                            Box(Modifier.padding(horizontal = 1.dp)
                                                .width(1.dp).height(32.dp)
                                                .background(theme.onSheet
                                                    .copy(alpha = DOCK_DIVIDER_ALPHA)))
                                            FusedSearchSection(vertical = true,
                                                providerId = prefs.searchProvider,
                                    prefs = prefs,
                                                onDeviceSearch = {
                                                    openTaskbarSearch(SearchMode.Device) },
                                                onGoogleSearch = {
                                                    openTaskbarSearch(SearchMode.Google) })
                                        }
                                    }
                                }
                            }
                            @Composable
                            fun TaskbarSearch() {
                                SearchDots(vertical = true,
                                    providerId = prefs.searchProvider,
                                    prefs = prefs,
                                    onDeviceSearch = {
                                        openTaskbarSearch(SearchMode.Device) },
                                    onGoogleSearch = {
                                        openTaskbarSearch(SearchMode.Google) })
                            }
                            // v102 (Barney: Library triggers
                            // clunky/unresponsive, back
                            // gesture covering, out of
                            // bounds): visible handle
                            // straddling the dock's inner
                            // edge — tap or swipe inward
                            // opens the Library. Touch
                            // strip stops at the icon
                            // boundary (the dock's 10dp
                            // padding), so icon tap /
                            // long-press / drag-to-split
                            // are untouched; the chip
                            // half over the dock sits in
                            // that same padding zone.
                            // Rendered as a sibling in the
                            // root shown Box, inside the
                            // slide layer, clamped in
                            // bounds; its bounds are the
                            // shown window's gesture-
                            // exclusion rect. Hidden while
                            // the submenu owns that space.
                            @Composable
                            fun TaskbarLibraryHandle() {
                                val bounds = dockBounds ?: return
                                if (menuApp != null ||
                                    libraryOpen ||
                                    railWindow ||
                                    // v108: no lingering
                                    // handle pill while
                                    // the bar slides out
                                    // after submenu close.
                                    slide > 0.001f) return
                                val density = resources
                                    .displayMetrics.density
                                fun px(dp: Float) = dp * density
                                // v103 (Barney: handle sat
                                // ON the dock frame): the
                                // whole touch strip and
                                // chip now sit fully
                                // INWARD of the dock frame
                                // with a clear gap — a
                                // floating pill beside the
                                // bar, in bounds, gesture-
                                // excluded. Tap or swipe
                                // inward opens the Library
                                // alongside the bar.
                                val touchWDp =
                                    if (sideDock) 44f else 144f
                                val touchHDp =
                                    if (sideDock) 144f else 44f
                                val rawX = when (dockPos) {
                                    "left" -> bounds.right + px(6f)
                                    "right" -> bounds.left - px(50f)
                                    else -> bounds.center.x -
                                        px(72f) }
                                val rawY = if (sideDock)
                                    bounds.center.y - px(72f)
                                    else bounds.top - px(50f)
                                val x = if (rootSize.width > 0)
                                    rawX.coerceIn(0f,
                                        (rootSize.width -
                                            px(touchWDp))
                                            .coerceAtLeast(0f))
                                    else rawX
                                val y = if (rootSize.height > 0)
                                    rawY.coerceIn(0f,
                                        (rootSize.height -
                                            px(touchHDp))
                                            .coerceAtLeast(0f))
                                    else rawY
                                Box(Modifier
                                    .offset { IntOffset(
                                        x.toInt(), y.toInt()) }
                                    .size(touchWDp.dp, touchHDp.dp)
                                    .onGloballyPositioned { c ->
                                        if (Build.VERSION.SDK_INT >= 29) {
                                            val b = c.boundsInWindow()
                                            try { shownRoot
                                                ?.systemGestureExclusionRects =
                                                listOf(android.graphics
                                                    .Rect(b.left.toInt(),
                                                        b.top.toInt(),
                                                        b.right.toInt(),
                                                        b.bottom.toInt())) }
                                            catch (e: Exception) { } } }
                                    .a11yButton(
                                        label = tr("App Library"),
                                        stateDescription =
                                            tr("Taskbar shown"),
                                        onClickLabel =
                                            tr("Open App Library"),
                                        customActions = listOf(
                                            tr("Hide taskbar") to {
                                                updateShown(false)
                                                Unit })) {
                                        openLibraryOverlay() }
                                    // v104: one gesture owns
                                    // tap + swipe (see Library
                                    // back handle — two
                                    // competing detectors left
                                    // it dead on device).
                                    .pointerInput(dockPos) {
                                        awaitEachGesture {
                                            val down =
                                                awaitFirstDown()
                                            down.consume()
                                            handler.removeCallbacks(
                                                autoHide)
                                            var dx = 0f; var dy = 0f
                                            var fired = false
                                            while (true) {
                                                val event =
                                                    awaitPointerEvent()
                                                val change = event
                                                    .changes
                                                    .firstOrNull {
                                                        it.id ==
                                                            down.id }
                                                    ?: break
                                                val delta = change
                                                    .positionChange()
                                                dx += delta.x
                                                dy += delta.y
                                                // v117 (Barney):
                                                // handle works
                                                // both ways with
                                                // only the
                                                // taskbar open —
                                                // inward opens
                                                // Library, back
                                                // toward the
                                                // dock edge
                                                // closes the
                                                // taskbar.
                                                val handleAction =
                                                    if (fired)
                                                        TaskbarHandleSwipe
                                                            .None
                                                    else
                                                        taskbarHandleSwipeAction(
                                                            dockPos,
                                                            dx / density,
                                                            dy / density)
                                                if (handleAction !=
                                                    TaskbarHandleSwipe
                                                        .None) {
                                                    fired = true
                                                    change.consume()
                                                    if (handleAction ==
                                                        TaskbarHandleSwipe
                                                            .OpenLibrary)
                                                        openLibraryOverlay()
                                                    else
                                                        updateShown(false)
                                                } else if (kotlin.math
                                                        .abs(dx) >
                                                        4f * density ||
                                                    kotlin.math.abs(dy) >
                                                        4f * density)
                                                    change.consume()
                                                if (change
                                                        .changedToUp()) {
                                                    if (!fired &&
                                                        kotlin.math
                                                            .abs(dx) <
                                                            12f *
                                                                density &&
                                                        kotlin.math
                                                            .abs(dy) <
                                                            12f *
                                                                density)
                                                        openLibraryOverlay()
                                                    else if (!fired)
                                                        restartAutoHide()
                                                    break
                                                }
                                                if (!change.pressed) {
                                                    if (!fired)
                                                        restartAutoHide()
                                                    break
                                                }
                                            }
                                        }
                                    }) {
                                    Box(Modifier.align(
                                            Alignment.Center)
                                        .size(
                                            if (sideDock) 28.dp
                                                else 96.dp,
                                            if (sideDock) 96.dp
                                                else 28.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(handleFillColor(
                                            theme,
                                            isSystemInDarkTheme()))
                                        .border(1.5.dp, theme.accent
                                            .copy(alpha = .65f),
                                            RoundedCornerShape(14.dp)),
                                        contentAlignment =
                                            Alignment.Center) {
                                        if (sideDock) Column(
                                            horizontalAlignment =
                                                Alignment.CenterHorizontally,
                                            verticalArrangement =
                                                Arrangement.spacedBy(4.dp)) {
                                            DuoGlyph(
                                                if (dockPos == "left")
                                                    "chevron" else "back",
                                                handleGlyphColor(theme,
                                                    isSystemInDarkTheme()),
                                                14.dp)
                                            repeat(3) {
                                                Box(Modifier.size(3.dp)
                                                    .clip(CircleShape)
                                                    .background(handleGlyphColor(theme, isSystemInDarkTheme())
                                                        .copy(alpha = .55f)))
                                            }
                                        } else Row(
                                            verticalAlignment =
                                                Alignment.CenterVertically,
                                            horizontalArrangement =
                                                Arrangement.spacedBy(4.dp)) {
                                            DuoGlyph("chevronUp",
                                                handleGlyphColor(theme,
                                                    isSystemInDarkTheme()),
                                                14.dp)
                                            repeat(3) {
                                                Box(Modifier.size(3.dp)
                                                    .clip(CircleShape)
                                                    .background(handleGlyphColor(theme, isSystemInDarkTheme())
                                                        .copy(alpha = .55f)))
                                            }
                                        }
                                    }
                                }
                                DisposableEffect(Unit) {
                                    onDispose {
                                        clearShownExclusion() } }
                            }
                            // v76: 100% visual copy of the
                            // launcher dock + search pill in
                            // their exact screen position.
                            val (slideX, slideY) =
                                taskbarSlideOffsetDp(dockPos, slide)
                            // v87 ROOT CAUSE (Barney:
                            // side taskbar slightly lower
                            // than the dock): launcher
                            // rail sits in a frame padded
                            // by status+nav bars; this
                            // overlay is full physical
                            // height, so the copied rail
                            // geometry resolved lower.
                            // Pad by the same system bars
                            // (read from window metrics —
                            // fitInsetsTypes=0 means the
                            // view itself gets no insets)
                            // so dock + pill land on the
                            // exact launcher pixels, side
                            // and bottom alike.
                            // v88 ROOT CAUSE (Barney
                            // screenshots, still lower):
                            // v87 padded by full system-bar
                            // insets from WindowMetrics,
                            // double-counting what the
                            // overlay window placement
                            // already accounts for (~25dp
                            // too low; pill at physical
                            // edge). Now: launcher records
                            // its exact frame; we measure
                            // this window's own offset/gap
                            // on screen and pad only the
                            // remainder. Fallback (no
                            // recording for this size):
                            // metrics insets minus offset.
                            var winOffset by remember {
                                mutableStateOf(0f to 0f) }
                            // v142: ONE shared frame for
                            // dock copy, search pill and
                            // trigger (see
                            // taskbarFrameOriginDp).
                            // Recorded frame/centre use
                            // the same surface predicate;
                            // frame height comes from
                            // physical bounds, never
                            // first-composition rootSize
                            // (0 on frame one, so v140's
                            // bias fell back then jumped
                            // mid-slide).
                            val recorded = prefs.dockFrameTopDp >= 0f &&
                                dockSurfaceMatches(
                                    prefs.dockFrameScreenWDp,
                                    prefs.dockFrameScreenHDp,
                                    config.screenWidthDp,
                                    config.screenHeightDp)
                            val frameSource = if (recorded)
                                prefs.dockFrameTopDp to
                                    prefs.dockFrameBottomDp
                            else {
                                val ins = if (Build.VERSION.SDK_INT >= 30)
                                    wm.currentWindowMetrics.windowInsets
                                        .getInsetsIgnoringVisibility(
                                            android.view.WindowInsets
                                                .Type.systemBars())
                                else android.graphics.Insets.NONE
                                val d = resources.displayMetrics.density
                                (ins.top / d) to (ins.bottom / d)
                            }
                            val frameInsets = taskbarPadsDp(
                                frameSource.first,
                                frameSource.second,
                                winOffset.first,
                                winOffset.second)
                            val frameOrigin =
                                taskbarFrameOriginDp(
                                    frameSource.first,
                                    frameSource.second,
                                    winOffset.first,
                                    winOffset.second)
                            val physicalHeightDp = try {
                                wm.maximumWindowMetrics.bounds
                                    .height() /
                                    resources.displayMetrics.density
                            } catch (e: Exception) {
                                config.screenHeightDp.toFloat() }
                            val frameHeightDp =
                                (physicalHeightDp -
                                    frameOrigin.first -
                                    frameOrigin.second)
                                    .coerceAtLeast(0f)
                            val postureInsetDp =
                                postureSafeBottomInsetDp(
                                    rememberFoldPosture(),
                                    prefs.foldPostureAvoid,
                                    config.screenHeightDp
                                        .toFloat())
                            val sideBottomReserveDp =
                                sideSearchReserveDp(
                                    prefs.searchButtonStyle) +
                                    postureInsetDp
                            val measuredCentreValid =
                                prefs.dockCentreDp >= 0f &&
                                dockSurfaceMatches(
                                    prefs.dockCentreScreenWDp,
                                    prefs.dockCentreScreenHDp,
                                    config.screenWidthDp,
                                    config.screenHeightDp)
                            val taskbarDockBias =
                                taskbarDockBiasForMeasuredCentre(
                                    if (measuredCentreValid)
                                        prefs.dockCentreDp
                                    else -1f,
                                    prefs.dockCentreBias,
                                    prefs.sideDockBias,
                                    frameOrigin.first,
                                    frameHeightDp,
                                    sideBottomReserveDp,
                                    prefs.dockCentreHeightDp)
                                    ?: sideDockBiasForSurface(
                                        prefs.sideDockBias,
                                        physicalHeightDp.toInt())
                            Box(Modifier.fillMaxSize()
                                .onGloballyPositioned {
                                    if (it.size != rootSize)
                                        rootSize = it.size
                                    val loc = IntArray(2)
                                    shownRoot?.getLocationOnScreen(loc)
                                    val d = resources
                                        .displayMetrics.density
                                    val top = loc[1] / d
                                    val gap = (resources
                                        .displayMetrics.heightPixels -
                                        (loc[1] + it.size.height)) / d
                                    if (kotlin.math.abs(top -
                                            winOffset.first) > 0.5f ||
                                        kotlin.math.abs(gap -
                                            winOffset.second) > 0.5f)
                                        winOffset = top to gap
                                }
                                // v98: draw-only translation,
                                // no relayout while sliding.
                                // v100: layer only while
                                // actually sliding — at rest
                                // no full-screen hardware
                                // layer compositing the bar.
                                .then(if (slide > 0.001f)
                                    Modifier.graphicsLayer {
                                        translationX = slideX.dp.toPx()
                                        translationY = slideY.dp.toPx()
                                    } else Modifier)
                                .pointerInput(dockPos, libraryOpen) {
                                    // Tap outside dock hides
                                    // (never while the
                                    // Library is alongside;
                                    // v105: with the submenu
                                    // expanded over the
                                    // Library it only closes
                                    // the menu, shrinking
                                    // back to the rail).
                                    detectTapGestures {
                                        // v108 (Barney):
                                        // tap outside the
                                        // submenu closes it
                                        // AND the bar — no
                                        // lingering handle.
                                        // Library alongside:
                                        // menu only, rail
                                        // stays.
                                        menuApp = null
                                        dragHint = null
                                        if (!libraryOpen)
                                            updateShown(false) }
                                }) {
                              // v105 gradual rail backdrop:
                              // only as part of the
                              // Library-open state, alpha =
                              // Library open fraction
                              // (layer-phase read, no
                              // recomposition per frame).
                              // Taskbar alone: fraction 0,
                              // exact dock copy, no bg.
                              // v129: anchored to the
                              // physical top edge (side)
                              // / bottom edge (band) of
                              // the now truly full-display
                              // window, fillMaxHeight/
                              // Width — edge to edge by
                              // construction, dock pill
                              // geometry untouched.
                              Box(Modifier
                                .align(when (dockPos) {
                                    "left" ->
                                        Alignment.TopStart
                                    "right" ->
                                        Alignment.TopEnd
                                    else ->
                                        Alignment.BottomCenter })
                                .then(if (sideDock)
                                    Modifier.width(
                                        SIDE_RAIL_WIDTH_DP.dp)
                                        .fillMaxHeight()
                                else Modifier.fillMaxWidth()
                                    .height(
                                        (BOTTOM_BAND_TOP_DP +
                                            frameInsets.second)
                                            .dp))
                                .graphicsLayer {
                                    alpha = LibraryOverlayState
                                        .openFraction }
                                .background(
                                    (if (sideDock) Brush
                                        .horizontalGradient(
                                            colorStops =
                                            taskbarRailBackdropStops(
                                                dockPos).map {
                                                it.first to theme
                                                    .sheetSolid
                                                    .copy(alpha =
                                                        it.second)
                                            }.toTypedArray())
                                    else Brush.verticalGradient(
                                        colorStops =
                                        taskbarRailBackdropStops(
                                            dockPos).map {
                                            it.first to theme
                                                .sheetSolid.copy(
                                                    alpha =
                                                        it.second)
                                        }.toTypedArray())))) {
                                // v112: same scrim the
                                // Library sheet paints
                                // over sheetSolid, so
                                // rail/band matches the
                                // sheet with no divider
                                // seam (see
                                // taskbarRailScrimAlphas).
                                val scrimAlphas =
                                    taskbarRailScrimAlphas(
                                        dockPos)
                                val scrimColors = if (sideDock)
                                    listOf(theme.scrimTop,
                                        theme.scrimMid,
                                        theme.scrimBottom)
                                    else listOf(
                                        theme.scrimBottom,
                                        theme.scrimBottom)
                                Box(Modifier.fillMaxSize()
                                    .background(Brush
                                        .verticalGradient(
                                            scrimAlphas
                                                .zip(scrimColors)
                                                .map { (a, c) ->
                                                    c.copy(
                                                        alpha = a)
                                                })))
                              }
                              Box(Modifier.fillMaxSize()
                                // v105: bottom rail-only
                                // window is anchored to the
                                // physical bottom (118dp
                                // band) — the status-frame
                                // top pad no longer applies
                                // inside it; bottom pad
                                // keeps the dock on its
                                // exact pixels.
                                .padding(top = if (railWindow &&
                                        !sideDock) 0.dp
                                    else frameInsets.first.dp,
                                    bottom = frameInsets.second.dp)) {
                                if (sideDock) {
                                    // Exact 92dp rail on the
                                    // dock side, as launcher.
                                    Box(Modifier.fillMaxHeight()
                                        .width(SIDE_RAIL_WIDTH_DP.dp)
                                        .align(if (dockPos == "left")
                                            Alignment.CenterStart
                                            else Alignment.CenterEnd)) {
                                        Box(Modifier.fillMaxSize()
                                            .padding(top = 72.dp,
                                                bottom = sideBottomReserveDp.dp),
                                            contentAlignment =
                                                androidx.compose.ui
                                                    .BiasAlignment(0f,
                                                        // v142: bias
                                                        // solved in
                                                        // the shared
                                                        // physical
                                                        // frame above
                                                        // (origin +
                                                        // frame height
                                                        // + full
                                                        // reserve), so
                                                        // the copy
                                                        // lands on the
                                                        // measured home
                                                        // centre, not
                                                        // one status pad
                                                        // below it.
                                                        taskbarDockBias)) {
                                            TaskbarDock()
                                        }
                                        if (prefs.searchButtonStyle == "separate")
                                        Box(Modifier.align(
                                            Alignment.BottomCenter)
                                            .padding(bottom =
                                                (SIDE_PILL_BOTTOM_DP +
                                                postureInsetDp).dp)) {
                                            TaskbarSearch()
                                        }
                                    }
                                } else {
                                    Box(Modifier.align(
                                        Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height((BOTTOM_BAND_TOP_DP +
                                            (if (railWindow) 0f else
                                            postureSafeBottomInsetDp(
                                                rememberFoldPosture(),
                                                prefs.foldPostureAvoid,
                                                androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.toFloat()))).dp)
                                        .padding(bottom =
                                                (BOTTOM_PILL_BOTTOM_DP +
                                                (if (railWindow) 0f else
                                                postureSafeBottomInsetDp(
                                                    rememberFoldPosture(),
                                                    prefs.foldPostureAvoid,
                                                    androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp.toFloat()))).dp,
                                            start = (8f + postureBookShiftPaddingDp(
                                                rememberFoldPosture(),
                                                prefs.foldPostureAvoid,
                                                androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.toFloat(),
                                                dockPos != "left").first).dp,
                                            end = (8f + postureBookShiftPaddingDp(
                                                rememberFoldPosture(),
                                                prefs.foldPostureAvoid,
                                                androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.toFloat(),
                                                dockPos != "left").second).dp)) {
                                        Box(Modifier.fillMaxSize()) {
                                            Box(Modifier.align(
                                                Alignment.BottomStart)
                                                .fillMaxWidth()
                                                .padding(end = if (prefs.searchButtonStyle == "separate") 68.dp else 0.dp,
                                                    bottom =
                                                        (BOTTOM_DOCK_BOTTOM_DP -
                                                            BOTTOM_PILL_BOTTOM_DP).dp),
                                                contentAlignment =
                                                    Alignment.Center) {
                                                TaskbarDock()
                                            }
                                            if (prefs.searchButtonStyle == "separate")
                                            Box(Modifier.align(
                                                Alignment.BottomEnd)) {
                                                TaskbarSearch()
                                            }
                                        }
                                    }
                                }
                              }
                                // v102: Library handle sibling
                                // in the root shown Box (inside
                                // the slide layer), above the
                                // dock, below hint/submenu.
                                TaskbarLibraryHandle()
                                val hint = dragHint
                                val menu = menuApp
                                if (hint != null) Surface(
                                    shape = RoundedCornerShape(50),
                                    color = theme.accent,
                                    modifier = Modifier.align(Alignment.TopCenter)
                                        .padding(top = 72.dp)) {
                                    Text(tr(hint), color = theme.onAccent,
                                        fontSize = 13.sp,
                                        modifier = Modifier.padding(
                                            horizontal = 14.dp, vertical = 6.dp))
                                } else if (menu != null) Surface(
                                    // v80 (Barney): menu was
                                    // fairly invisible
                                    // (chipBg alpha ~.62 in
                                    // his theme, horizontal
                                    // chips over app text).
                                    // Opaque sheet, buttons
                                    // stacked vertically,
                                    // anchored beside the
                                    // dock / above bottom dock.
                                    shape = RoundedCornerShape(22.dp),
                                    color = theme.sheetSolid.copy(alpha = 1f),
                                    shadowElevation = 12.dp,
                                    modifier = Modifier
                                        // v101 (Barney video):
                                        // submenu closes with
                                        // the taskbar, same
                                        // slide + fade, never
                                        // orphaned/fading
                                        // separately.
                                        .then(if (slide > 0.001f)
                                            Modifier.graphicsLayer {
                                                // v140: root Box
                                                // already carries
                                                // the slide
                                                // translation;
                                                // applying it again
                                                // here moved the
                                                // submenu 2x.
                                                alpha = 1f - slide }
                                            else Modifier)
                                        .align(
                                        if (sideDock) {
                                            if (dockPos == "left")
                                                Alignment.CenterStart
                                            else Alignment.CenterEnd
                                        } else Alignment.BottomCenter)
                                        .padding(
                                            start = if (sideDock &&
                                                dockPos == "left") 104.dp else 0.dp,
                                            end = if (sideDock &&
                                                dockPos != "left") 104.dp else 0.dp,
                                            bottom = if (sideDock) 0.dp
                                                else 132.dp)
                                        .border(1.dp, theme.border,
                                            RoundedCornerShape(22.dp))
                                        // v108: swipe the
                                        // submenu toward its
                                        // dock edge to close
                                        // it (and the bar).
                                        .pointerInput(dockPos) {
                                            var acc = 0f
                                            detectDragGestures(
                                                onDragStart = {
                                                    acc = 0f },
                                                onDrag = { change,
                                                        drag ->
                                                    acc += when (
                                                        dockPos) {
                                                        "left" ->
                                                            -drag.x
                                                        "right" ->
                                                            drag.x
                                                        else ->
                                                            drag.y }
                                                    if (acc >
                                                            48.dp
                                                                .toPx()) {
                                                        change
                                                            .consume()
                                                        menuApp =
                                                            null
                                                        dragHint =
                                                            null
                                                        if (!libraryOpen)
                                                            updateShown(
                                                                false)
                                                    } }) }) {
                                    Column(Modifier.padding(8.dp)
                                        .width(210.dp),
                                        verticalArrangement =
                                            Arrangement.spacedBy(4.dp)) {
                                    // v101 (Barney): app
                                    // shortcuts (Edge New
                                    // tab / InPrivate) in
                                    // taskbar submenu too,
                                    // same query/launch as
                                    // dock/home AppMenu.
                                    val shortcuts = remember(
                                        menu.packageName) {
                                        try {
                                            val la = getSystemService(
                                                android.content.pm
                                                    .LauncherApps::class.java)
                                            if (la == null ||
                                                !la.hasShortcutHostPermission())
                                                emptyList()
                                            else la.getShortcuts(
                                                android.content.pm
                                                    .LauncherApps
                                                    .ShortcutQuery()
                                                    .setPackage(
                                                        menu.packageName)
                                                    .setQueryFlags(
                                                        android.content.pm
                                                            .LauncherApps
                                                            .ShortcutQuery
                                                            .FLAG_MATCH_DYNAMIC or
                                                        android.content.pm
                                                            .LauncherApps
                                                            .ShortcutQuery
                                                            .FLAG_MATCH_MANIFEST or
                                                        android.content.pm
                                                            .LauncherApps
                                                            .ShortcutQuery
                                                            .FLAG_MATCH_PINNED),
                                                menu.user)
                                                ?: emptyList()
                                        } catch (e: Exception) {
                                            emptyList() } }
                                    shortcuts.take(4).forEach { sc ->
                                        Surface(shape =
                                            RoundedCornerShape(14.dp),
                                            color = theme.chipBg
                                                .copy(alpha = 1f),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .combinedClickable(
                                                    onClick = {
                                                        menuApp = null
                                                        if (AppLockGate
                                                            .isLockedPackage(
                                                                this@TaskbarOverlayService,
                                                                sc.`package`))
                                                            AppLockGate
                                                                .pendingShortcut = sc
                                                        else try {
                                                            getSystemService(
                                                                android.content.pm
                                                                    .LauncherApps::class.java)
                                                                ?.startShortcut(
                                                                    sc, null, null)
                                                        } catch (e: Exception) { }
                                                        updateShown(false)
                                                    })) {
                                            Row(verticalAlignment =
                                                Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .padding(
                                                        horizontal = 16.dp,
                                                        vertical = 13.dp)) {
                                                DuoGlyph("ai",
                                                    theme.link, 16.dp)
                                                Spacer(Modifier
                                                    .width(10.dp))
                                                Text(sc.shortLabel
                                                    ?.toString() ?: sc.id,
                                                    color = theme.onSheet,
                                                    fontSize = 15.sp,
                                                    maxLines = 1) } }
                                    }
                                    // v102 (Barney): shortcuts
                                    // separated from the other
                                    // buttons — divider + extra
                                    // breathing room between the
                                    // app-shortcut group and the
                                    // window actions below.
                                    if (shortcuts.isNotEmpty()) {
                                        Spacer(Modifier.height(6.dp))
                                        Box(Modifier.fillMaxWidth()
                                            .height(1.dp)
                                            .padding(horizontal = 8.dp)
                                            .background(theme.border))
                                        Spacer(Modifier.height(6.dp))
                                    }
                                    listOfNotNull("Open",
                                        if (popupWindowAvailableHere(
                                                this@TaskbarOverlayService))
                                            "Pop-up window" else null,
                                        if (bubbleModeAvailable(
                                                android.os.Build.MANUFACTURER,
                                                android.os.Build.VERSION.SDK_INT))
                                            "App bubble" else null
                                        ).forEach { label ->
                                        Surface(shape = RoundedCornerShape(14.dp),
                                            color = theme.chipBg.copy(alpha = 1f),
                                            modifier = Modifier.fillMaxWidth()
                                                .combinedClickable(
                                                onClick = {
                                                    menuApp = null
                                                    // Launch before
                                                    // hiding the
                                                    // taskbar.
                                                    when (label) {
                                                        "Open" -> {
                                                            launchApp(this@TaskbarOverlayService, menu, shownRoot, menuIconBounds)
                                                            updateShown(false) }
                                                        "Pop-up window" -> {
                                                            launchAppPopup(this@TaskbarOverlayService, menu)
                                                            updateShown(false) }
                                                        else -> Toast.makeText(this@TaskbarOverlayService,
                                                            tr("Android only allows bubbles for notifications, not other apps"),
                                                            Toast.LENGTH_LONG).show()
                                                    }
                                                })) {
                                            Text(tr(label), color = theme.onSheet,
                                                fontSize = 15.sp,
                                                modifier = Modifier.padding(
                                                    horizontal = 16.dp, vertical = 13.dp))
                                        }
                                    }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        // v121 (Barney screenshot): moving the dock
        // shifted the taskbar background and it no
        // longer ran full height. MATCH_PARENT is
        // the inset parent frame on Samsung (the
        // v114 capsule/Library lesson), so the rail
        // backdrop stopped short of the physical
        // edges. Explicit maximum-bounds pixels:
        // side rail full display height, bottom
        // band full display width, shown window
        // full display — background edge to edge
        // whatever height the dock sits at.
        val maxBounds = try {
            wm.maximumWindowMetrics.bounds
        } catch (e: Exception) { null }
        val fullW = maxBounds?.width()
            ?: WindowManager.LayoutParams.MATCH_PARENT
        val fullH = maxBounds?.height()
            ?: WindowManager.LayoutParams.MATCH_PARENT
        val (shownW, shownH) = taskbarShownWindowSizePx(
            railWindow, railDockPos, fullW, fullH,
            dp(SIDE_RAIL_WIDTH_DP.toInt()), dp(railBandDp))
        val params = if (shownWindow)
            WindowManager.LayoutParams(
                shownW, shownH,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                // v129: full-display combo (see
                // taskbarShownWindowFlags) — without
                // NO_LIMITS the explicit full height
                // was clamped to the inset frame and
                // the rail background ended short.
                taskbarShownWindowFlags(
                    WindowManager.LayoutParams
                        .FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams
                        .FLAG_NOT_TOUCH_MODAL),
                PixelFormat.TRANSLUCENT).apply {
                gravity = when {
                    !railWindow -> Gravity.TOP or Gravity.LEFT
                    railDockPos == "right" ->
                        Gravity.TOP or Gravity.RIGHT
                    railDockPos == "left" ->
                        Gravity.TOP or Gravity.LEFT
                    else -> Gravity.BOTTOM or Gravity.LEFT }
                x = 0; y = 0
            }
        else WindowManager.LayoutParams(
            dp(1), dp(1),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply {
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            y = 0
        }
        // v79 ROOT CAUSE (Barney: bottom handle should
        // be at the screen very edge, not above the
        // gesture bar): LayoutParams.fitInsetsTypes
        // defaults to systemBars, so the window was
        // inset above the navigation/gesture bar and
        // the handle floated over app content. Zero =
        // window reaches the physical edge, like the
        // edge-to-edge launcher — which also puts the
        // shown taskbar dock on its exact launcher
        // pixels instead of one nav-bar higher.
        if (Build.VERSION.SDK_INT >= 30)
            params.fitInsetsTypes = 0
        // v129: shown/rail windows also lay out into
        // the display cutout (same as Library v114),
        // so the rail background covers the cutout
        // zone too instead of stopping short of it.
        // Trigger strip keeps its settled clamping.
        if (shownWindow)
            params.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams
                    .LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        // v106: shown windows never resize (rail
        // and full-screen swap add/remove); no
        // window animation on add/remove either,
        // so the dock never squashes or slides
        // when the Library opens beside it.
        params.windowAnimations = 0
        // v145: record the geometry this window was
        // built at, so layoutWindow's key check does
        // not immediately rebuild a fresh summon
        // (which would settle the slide at rest and
        // kill the v140 edge slide-in).
        if (shownWindow && !railWindow)
            fullGeometryKey = taskbarShownGeometryKey(
                railOnly = false,
                dockPos = effectiveDockPos(prefs),
                fullWPx = maxBounds?.width() ?: 0,
                fullHPx = maxBounds?.height() ?: 0,
                bandDp = taskbarBottomBandDp(
                    bottomFramePadDp(prefs)))
        when {
            railWindow -> railRoot = view
            shownWindow -> fullRoot = view
            else -> triggerRoot = view }
        var added = false
        try { wm.addView(view, params); added = true }
        catch (e: Exception) { }
        // v116 layer order (Barney: capsule peeked
        // through the taskbar, should be above it
        // as a layer): same overlay layer, so this
        // just-added window (trigger, shown bar or
        // Library rail) sits above the capsule.
        // Raise the capsule above it — fresh
        // ComposeView recreation in its service,
        // never the v112 same-view re-add that
        // left the pancake touch-dead. Capsule
        // stays tappable over the bar/Library;
        // Library/search activities are already
        // below overlay windows.
        if (added) IslandOverlayService.raiseNow(this)
        if (!shownWindow && layoutAfter) layoutWindow()
    }

    companion object {
        fun start(context: Context) {
            if (!Settings.canDrawOverlays(context)) return
            try {
                context.startForegroundService(Intent(context,
                    TaskbarOverlayService::class.java))
            } catch (e: Exception) { }
        }
        fun stop(context: Context) {
            try { context.stopService(Intent(context,
                TaskbarOverlayService::class.java)) }
            catch (e: Exception) { }
        }
    }
}

/** v77 (Barney): first-time taskbar showcase with
 *  visual overlay indicators — a phone mock with the
 *  actual trigger zone highlighted on the dock's
 *  side, not just a text pop-up. */
@Composable
fun TaskbarShowcaseDialog(dockPosition: String,
                          onDismiss: () -> Unit) {
    val theme = LocalDuoTheme.current
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.sheetSolid,
        shape = RoundedCornerShape(28.dp),
        title = { Text(tr("Taskbar is on"),
            color = theme.onSheet,
            fontWeight = androidx.compose.ui.text.font
                .FontWeight.SemiBold) },
        text = {
            Column(horizontalAlignment =
                    Alignment.CenterHorizontally) {
                // Phone mock with trigger highlighted.
                Box(Modifier.width(150.dp).height(240.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(theme.chipBg)
                    .border(2.dp, theme.border,
                        RoundedCornerShape(22.dp))) {
                    // Dock mock.
                    when (dockPosition) {
                        "left", "right" -> Box(Modifier
                            .align(if (dockPosition == "left")
                                Alignment.CenterStart
                                else Alignment.CenterEnd)
                            .padding(horizontal = 6.dp)
                            .width(26.dp).height(130.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(theme.dockBg)
                            .border(1.dp, theme.border,
                                RoundedCornerShape(13.dp)))
                        else -> Box(Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 22.dp)
                            .width(104.dp).height(30.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(theme.dockBg)
                            .border(1.dp, theme.border,
                                RoundedCornerShape(15.dp)))
                    }
                    // Trigger indicator: glowing strip in
                    // the system nav/gesture area.
                    when (dockPosition) {
                        "left" -> Box(Modifier
                            .align(Alignment.CenterStart)
                            .width(7.dp).height(74.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(theme.accent))
                        "right" -> Box(Modifier
                            .align(Alignment.CenterEnd)
                            .width(7.dp).height(74.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(theme.accent))
                        else -> Box(Modifier
                            .align(Alignment.BottomCenter)
                            .width(74.dp).height(5.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(theme.accent))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(tr("Tap or swipe here"),
                    color = theme.accent,
                    fontWeight = androidx.compose.ui.text
                        .font.FontWeight.Bold, fontSize = 15.sp)
                Text(tr(if (dockPosition != "bottom")
                        "The small handle at the edge summons your dock and search buttons over another app. Tap it or swipe it inward."
                    else
                        "Bottom taskbar: tap the handle above the navigation bar or swipe up from it to open it. Swiping up from the very edge stays the system home gesture."),
                    color = theme.onSheet.copy(alpha = .82f),
                    fontSize = 14.sp, lineHeight = 20.sp,
                    modifier = Modifier.padding(top = 6.dp))
                Text(tr("Swipe it back toward the edge to hide it."),
                    color = theme.onSheet.copy(alpha = .82f),
                    fontSize = 14.sp, lineHeight = 20.sp,
                    modifier = Modifier.padding(top = 6.dp))
            }
        },
        confirmButton = {
            androidx.compose.material3.Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(50)) {
                Text(tr("Got it")) } })
}
