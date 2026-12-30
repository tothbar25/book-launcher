package com.walhsys.foldduo

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.launch
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** v103: taskbar -> Library close request (icon
 *  launch / search from the bar while the Library is
 *  alongside it). */
object LibraryOverlayState {
    var closeTick by mutableStateOf(0)
        private set
    fun requestClose() { closeTick++ }
    // v108 (Barney): overswipe opened the Library,
    // swiping back in the SAME gesture (no lift)
    // retracts it to the taskbar.
    var retractTick by mutableStateOf(0)
        private set
    fun requestRetract() { retractTick++ }
    // v105 (Barney: gradual background): Library
    // open progress 0..1, published from the slide
    // animation so the sheet backdrop AND the
    // taskbar rail backdrop fade in/out exactly
    // with the slide. Taskbar alone (fraction 0)
    // keeps its exact dock copy, no extra bg.
    var openFraction by mutableStateOf(0f)
    // v106: exact bottom band the taskbar rail
    // window occupies (110dp dock band + bottom
    // frame pad, taskbarBottomBandDp), published
    // by the taskbar before this activity opens
    // so the exclusion matches the window —
    // the fixed 118dp band squashed the dock.
    var bottomBandDp by mutableStateOf(
        LIBRARY_BOTTOM_BAND_DP)
}

/** v105/v106: fallback bottom exclusion before
 *  the taskbar publishes the exact one (110dp
 *  dock band + bottom frame pad, less the v234
 *  dock slack — see libraryBottomExclusionDp;
 *  the fixed 118dp value squashed the bottom
 *  taskbar). */
const val LIBRARY_BOTTOM_BAND_DP = 120

/** v110 (Barney outer bottom-dock screenshot:
 *  search pill frame touching the Library sheet
 *  frame): the Library window excluded exactly
 *  the 110dp band + pad, and the 104dp pill at
 *  bottom 6dp tops out exactly at the band top —
 *  zero gap to the sheet hairline. Home Library
 *  reserves 118dp (110 band + 8 gap). Exclude
 *  band + the same 8dp gap; dock/pill pixels
 *  unchanged (rail window geometry untouched).
 *  Pure, tested. */
const val LIBRARY_FRAME_GAP_DP = 8
/** v234 (S2, Izzy trace 2026-12-29 Finding 1):
 *  the band-vs-dock-top slack. The taskbar's
 *  published band tops out at BOTTOM_BAND_TOP_DP
 *  (110) above the frame pad, but the dock
 *  SURFACE inside it is BOTTOM_DOCK_HEIGHT_DP
 *  (92) tall at BOTTOM_DOCK_BOTTOM_DP (12) up —
 *  its top edge sits at 104 above the pad, 6dp
 *  BELOW the band top. Those 6dp of band above
 *  the dock surface painted dark and read as a
 *  hole between the Library and the dock.
 *  110 − (12 + 92) = 6, pinned against the
 *  HomeData constants in V234Test. */
const val LIBRARY_DOCK_SLACK_DP = 6

/** v112 (Barney screenshot: black strip + app
 *  text "Boo(k) Launcher v109.apk" between the
 *  Library sheet and the dock band): v110/v111
 *  excluded band + 8dp gap from the Library
 *  WINDOW, so the gap strip showed the app
 *  underneath (measured ~22px black strip).
 *  The window now excludes only the band; the
 *  opaque sheet backdrop paints the full window
 *  including the gap strip, while content and
 *  handle keep their exact v111 absolute
 *  positions via +8dp insets inside the taller
 *  window (libraryRetractBottomInsetDp, handle
 *  bottom pad). Visual 8dp frame gap between
 *  sheet content frame and search pill frame is
 *  preserved; dock/pill geometry untouched.
 *  Pure, tested.
 *  v234 SUPERSESSION (S2, the same trace): the
 *  window now excludes band − LIBRARY_DOCK_
 *  SLACK_DP, so its bottom edge lands EXACTLY
 *  on the dock surface's top edge — flush. The
 *  v112 strip cannot reappear: there is no
 *  longer any band segment between the window
 *  and the dock surface for the app underneath
 *  to show through — the dock surface itself
 *  fills everything below the window's edge.
 *  The 8dp frame gap survives where it was
 *  always visual: inside the content reserve
 *  (libraryRetractBottomInsetDp). */
fun libraryBottomExclusionDp(bandDp: Int): Int =
    bandDp - LIBRARY_DOCK_SLACK_DP

/** Handle pill bottom pad: the v111 seat (2dp),
 *  now measured from the window's bottom edge
 *  directly — v234 (S2): the window's bottom
 *  edge sits on the dock surface's top edge
 *  (see libraryBottomExclusionDp), so the seat
 *  is once again 2dp above the dock surface,
 *  not 2 + the v112 window-extension inset.
 *  (v112–v233 shipped 2 + LIBRARY_FRAME_GAP_DP
 *  = 10, preserving the v111 absolute position
 *  inside the taller v112 window; with the
 *  window re-seated flush that inset term is
 *  spent.) Pure. */
fun libraryRetractHandleBottomPadDp(
        sideDock: Boolean): Int =
    if (sideDock) 0 else 2

/** v227 (S-CONTRAST, M-FIELD — Design's light
 *  contrast study 2026-12-28 §2): the overlay
 *  Library's field takes a dedicated tone step —
 *  an overlay-host-local field colour, NOT a
 *  sheetSolid re-target (sheetSolid is shared
 *  with settings sheets and dialogs and does
 *  not move). light: F7F7F8 -> EEF1F6 (the light
 *  scheme's own gradientTop token); glasslight:
 *  F4F6F9 -> E2E8F0 (the delta addendum §1.3
 *  glasslight bg). The sheet stays solid and
 *  opaque — tone only; geometry and the alpha
 *  stops are untouched. Every other scheme
 *  keeps sheetSolid exactly as shipped (MY
 *  light takes no field step — the study could
 *  not guarantee one from its dynamic roles;
 *  its separation is hairline + shadow + plate).
 *  Pure, tested (V227Test C4). */
fun overlayLibraryFieldColor(theme: DuoTheme):
        Color = when {
    theme.glassLight -> Color(0xFFE2E8F0)
    theme.sheetSolid == Color(0xFFF7F7F8) ->
        Color(0xFFEEF1F6)
    else -> theme.sheetSolid
}

/** v105 (Barney video over My Files: Library
 *  ghosted over the app, barely visible): backdrop
 *  alpha stops along the slide axis, gradient
 *  start -> end as Compose brushes read them.
 *  Strong sheet through the middle (readable over
 *  a bright app), gradually fading at the edge
 *  beside the taskbar rail so it still reads as
 *  an overlay sheet, not a slab. Pure, tested. */
fun libraryBackdropAlphaStops(
        dockPosition: String): List<Pair<Float, Float>> =
    when (dockPosition) {
        // Horizontal brush, start = far (left) edge,
        // end = dock (right) edge.
        "right" -> listOf(0f to 1f, .18f to 1f,
            .82f to 1f, 1f to 1f)
        // Start = dock (left) edge, end = far edge.
        "left" -> listOf(0f to 1f, .18f to 1f,
            .82f to 1f, 1f to 1f)
        // Vertical brush, start = top, end = dock
        // (bottom) edge.
        else -> listOf(0f to 1f, .18f to 1f,
            .82f to 1f, 1f to 1f)
    }

/** v107 (Barney video: Recent files text read
 *  through the sheet mid-slide, lone retract pill
 *  floating over the app): backdrop is opaque
 *  sheet at every slide fraction — translation
 *  alone reveals it, content and backdrop move
 *  as one layer. Pure. */
fun libraryBackdropAlpha(stopAlpha: Float,
                         openFraction: Float): Float =
    stopAlpha.coerceIn(0f, 1f)

/** v105 (Barney video: capsule crowds the Library
 *  header Edit/Sort/X): extra logical-end inset
 *  for the Library content when the capsule
 *  overlay sits on the same physical side as the
 *  header controls (X end; mirrored in RTL), so
 *  the controls shift clear of the capsule
 *  window, which is an overlay above this
 *  activity and would otherwise eat their taps.
 *  Capsule side follows the dock (left dock ->
 *  left, otherwise right). Side dock: the rail
 *  already excludes most of the capsule window,
 *  only its inward overhang needs clearing.
 *  Bottom dock: no rail exclusion at the top, the
 *  whole capsule width needs clearing. Pure. */
fun libraryHeaderEndInsetDp(dockPosition: String,
                            capsulePresent: Boolean,
                            rtl: Boolean): Int {
    if (!capsulePresent) return 0
    val capsuleSide =
        if (dockPosition == "left") "left" else "right"
    val controlsSide = if (rtl) "left" else "right"
    if (capsuleSide != controlsSide) return 0
    return 0 // v108: capsule pancakes on Library
}

/** v105 (Barney video, outer portrait bottom
 *  dock: retract handle collides with objects):
 *  the bottom-dock handle was a top-centre pill
 *  (176x56 touch, pill 14dp from the top) in the
 *  same band as the header row (title / Edit /
 *  Sort / X at 16..66dp) and the capsule overlay
 *  at the top corner — it sat over all of them.
 *  It now lives at the BOTTOM centre, just above
 *  the dock band this window excludes: tap or
 *  swipe down toward the dock to retract, clear
 *  of header, capsule and title. The Library
 *  content reserves a 72dp bottom inset (was
 *  34) so tiles end above the 56dp touch strip
 *  instead of running under it. Side docks keep
 *  the opposite-edge mid-height handle (already
 *  clear of header/capsule), with a 20dp content
 *  inset on its physical side so tiles clear
 *  its 46dp touch strip (26dp page padding +
 *  20 = 46). Pure, tested. */
fun libraryRetractHandlePlacement(
        dockPosition: String): String = when (dockPosition) {
    "right" -> "centerLeft"
    "left" -> "centerRight"
    else -> "bottomCenter" }

fun libraryRetractBottomInsetDp(
        dockPosition: String): Int =
    // v112: + frame gap — window extends that
    // much lower (backdrop covers the gap strip),
    // content keeps its exact v111 position.
    // v207 S7 (taskbar-library-alignment audit,
    // Finding C): the bottom reserve is sized
    // to the handle pill's ACTUAL seat — the
    // pill's bottom pad (2 + frame gap = 10dp)
    // plus its 28dp height tops out at 38dp —
    // plus the frame gap: 46dp. The v105-era
    // 72 + 8 = 80dp reserve cleared a 56dp touch
    // strip the visible pill never filled,
    // leaving ~42dp of dead sheet between the
    // grid's bottom edge and the pill on every
    // open (the audit's defects 3+4: cut row +
    // fade + gap reading as breakage, handle
    // floating detached). The touch strip
    // itself is unchanged; only the content
    // reserve shrinks to the pill's seat.
    // Side docks unchanged (34).
    // v234 SUPERSESSION (S2): the pill's seat is
    // now 2dp (the window sits flush on the dock
    // surface — see libraryRetractHandleBottom
    // PadDp), so the reserve follows the same
    // v207 arithmetic on the new seat: pill top
    // = 2 + 28 = 30dp, plus the 8dp frame gap
    // = 38dp.
    if (dockPosition == "bottom")
        30 + LIBRARY_FRAME_GAP_DP else 34

/** Extra (start, end) logical content insets
 *  clearing the side retract handle. Dock side
 *  is physical; logical start/end mirror in
 *  RTL, so map through it. Bottom dock: the
 *  bottom inset above does the clearing. */
/** v106 (Barney inner screenshot: side retract
 *  handle tiny and too close to the category
 *  grid): grid edge sits 26dp page padding +
 *  20dp retract inset = 46dp from the screen
 *  edge; the chip centres exactly between edge
 *  and grid (23dp) and grows 28x96 -> 32x112,
 *  equal gaps both sides. Pure, tested. */
const val LIBRARY_GRID_EDGE_DP = 46
const val LIBRARY_RETRACT_CHIP_W_DP = 32
const val LIBRARY_RETRACT_CHIP_H_DP = 112
fun libraryRetractChipEdgePadDp(): Int =
    LIBRARY_GRID_EDGE_DP / 2 -
        LIBRARY_RETRACT_CHIP_W_DP / 2

fun libraryRetractSideInsetsDp(dockPosition: String,
                               rtl: Boolean): Pair<Int, Int> =
    when (dockPosition) {
        // Handle physical left.
        "right" -> if (rtl) 0 to 20 else 20 to 0
        // Handle physical right.
        "left" -> if (rtl) 20 to 0 else 0 to 20
        else -> 0 to 0 }

/** v101 (Barney): the exact App Library opens as
 *  an overlay above the current app, any
 *  orientation. v102: opened from the taskbar's
 *  visible inner-edge handle (tap or inward
 *  swipe); a matching visible handle on the
 *  opposite side taps/swipes back to the taskbar,
 *  back with nothing open does the same, and the
 *  X closes completely. Content sits inside the
 *  status/nav insets exactly like home, so the
 *  Library frame, search pill and X land on their
 *  home pixels instead of under the status bar.
 *  No dock is duplicated here — only the Library
 *  and its search pill. Launching an app finishes
 *  this overlay (see launchApp). */
class LibraryOverlayActivity : ComponentActivity() {
    // v145: bumped on fold/rotate (configChanges in
    // the manifest, so this activity is NOT recreated
    // — the slide Animatable and scroll state survive
    // and nothing replays). Read in composition so
    // dock side / insets recompute for the new
    // orientation; window geometry re-applied below.
    private var configTick by mutableStateOf(0)
    override fun onConfigurationChanged(
            newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        configTick++
        applyLibraryWindowGeometry()
    }
    /** v145: Library window size/gravity for the
     *  CURRENT effective dock position and surface —
     *  same maths as onCreate originally, re-applied
     *  on rotation and when the taskbar publishes a
     *  new bottom band, so the sheet always excludes
     *  exactly the rail/band the taskbar occupies in
     *  this orientation (no ghost rail, no overlap). */
    private fun applyLibraryWindowGeometry() {
        val prefs = PrefsStore.get(this)
        val dockPos0 = effectiveDockPosition(
            this, prefs.dockPosition)
        try {
            val bounds = windowManager
                .maximumWindowMetrics.bounds
            val density0 = resources.displayMetrics.density
            val (winW, winH) =
                libraryOverlayWindowSizePx(
                    dockPos0, bounds.width(),
                    bounds.height(),
                    (SIDE_RAIL_WIDTH_DP * density0)
                        .toInt(),
                    (LibraryOverlayState.bottomBandDp *
                        density0).toInt())
            window.addFlags(fullDisplayOverlayFlags(0))
            window.attributes = window.attributes.apply {
                width = winW
                height = winH
                x = 0; y = 0
                flags = fullDisplayOverlayFlags(flags)
                fitInsetsTypes = 0
                layoutInDisplayCutoutMode =
                    android.view.WindowManager.LayoutParams
                        .LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                gravity = when (dockPos0) {
                    "right" -> android.view.Gravity.LEFT or
                        android.view.Gravity.TOP
                    "left" -> android.view.Gravity.RIGHT or
                        android.view.Gravity.TOP
                    else -> android.view.Gravity.TOP or
                        android.view.Gravity.START }
            }
        } catch (e: Exception) { }
    }
    // v103: how the bar is left when this overlay
    // goes away without an explicit leave() — app
    // launch finishes us directly, so hide the bar.
    @Volatile var leaveAction: String = "hide"
    override fun onDestroy() {
        // v108: Library surface gone — capsule may
        // leave the pancake over the app again.
        IslandState.libraryForeground.value = false
        // v103: rotation/fold recreation is not a
        // leave — don't hide the taskbar mid-recreate.
        if (isChangingConfigurations) {
            super.onDestroy(); return }
        try { startService(Intent(this,
            TaskbarOverlayService::class.java)
            .setAction(leaveAction)) }
        catch (e: Exception) { }
        super.onDestroy()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // v120: overlay — freeze entry orientation on
        // slab/cover (portrait from home, matching a
        // landscape app underneath); inner free.
        applyLauncherOrientation(this, overlay = true)
        // v103: no activity fade — the Library slides
        // in from the taskbar side in Compose (clean
        // translation, no squash), closing mirrors it.
        if (android.os.Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(
                android.app.Activity.OVERRIDE_TRANSITION_OPEN,
                0, 0)
            overrideActivityTransition(
                android.app.Activity.OVERRIDE_TRANSITION_CLOSE,
                0, 0)
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setBackgroundDrawableResource(
            android.R.color.transparent)
        // v105 ROOT CAUSE (Barney video: Library
        // barely visible over My Files): v104 set
        // FLAG_SHOW_WALLPAPER + the home scrim
        // gradient (alpha .16-.42). Over another app
        // the wallpaper is never what shows through
        // a transparent activity window — the app
        // underneath is — and a scrim designed to
        // tint wallpaper cannot make tiles/text
        // readable over a bright app. No wallpaper
        // flag now; Compose paints a strong scheme
        // sheet gradient (see drawBehind below),
        // fading in gradually with the slide.
        if (CrashGuard.safeModeArmed(this)) { finish(); return }
        // v108: taskbar Library is a Library surface:
        // capsule pancakes beside it (v41 rule)
        // instead of crowding header/grid.
        IslandState.libraryForeground.value = true
        RecentApps.init(this)
        val prefs = PrefsStore.get(this)
        if (prefs.setupWizardPending) { finish(); return }
        // v103 (Barney): taskbar STAYS visible alongside
        // the Library. This window excludes the dock
        // rail (92dp side / 118dp bottom band), so the
        // taskbar window beneath shows through and
        // stays touchable in the rail; the Library
        // sheet slides in beside it.
        applyLibraryWindowGeometry()
        setContent {
            val systemDarkTheme = isSystemInDarkTheme()
            val dynamicScheme = resolveMaterialYouScheme(
                this, prefs.materialYouPalette,
                prefs.materialYouMode)
            val theme = remember(prefs.colourScheme,
                dynamicScheme, prefs.elementDarkness,
                prefs.materialYouPalette,
                prefs.materialYouMode, systemDarkTheme,
                prefs.backgroundTint, prefs.themeMode, prefs.reduceTransparency) {
                duoTheme(prefs.colourScheme, dynamicScheme,
                    prefs.elementDarkness,
                    prefs.materialYouPalette,
                    materialYouDark(prefs.materialYouMode,
                        systemDarkTheme), systemDarkTheme,
                    backgroundTint = prefs.backgroundTint, themeMode = prefs.themeMode, reduceTransparency = prefs.reduceTransparency) }
            LaunchedEffect(theme.glass) {
                applyFrostedWindowBlur(window, theme.glass) }
            MaterialTheme(
                colorScheme = duoColorScheme(theme),
                shapes = expressiveShapes(),
                typography = expressiveTypography()) {
                CompositionLocalProvider(
                    LocalDuoTheme provides theme,
                        androidx.compose.ui.platform.LocalDensity provides largeTextDensity(prefs.largeText),
                    LocalIconScope provides prefs.iconScope,
                    LocalIconShape provides prefs.iconShape,
                    LocalNotificationDotStyle provides
                        prefs.notificationDotStyle,
                    androidx.compose.material3.LocalTextStyle
                        provides homeTextStyle(theme),
                    androidx.compose.ui.platform
                        .LocalLayoutDirection provides
                        if (I18nState.isRtl)
                            androidx.compose.ui.unit
                                .LayoutDirection.Rtl
                        else androidx.compose.ui.unit
                            .LayoutDirection.Ltr) {
                    var apps by remember { mutableStateOf(
                        AppCache.apps ?: emptyList()) }
                    var menuApp by remember {
                        mutableStateOf<AppEntry?>(null) }
                    var showHidden by remember {
                        mutableStateOf(false) }
                    LaunchedEffect(AppCache.generation) {
                        apps = withContext(Dispatchers.IO) {
                            refreshAppsIfStale(
                                this@LibraryOverlayActivity) } }
                    val visibleApps = remember(apps,
                        prefs.hiddenApps) {
                        apps.filter {
                            appKey(it) !in prefs.hiddenApps } }
                    val hiddenApps = remember(apps,
                        prefs.hiddenApps) {
                        apps.filter {
                            appKey(it) in prefs.hiddenApps } }
                    // v145: read so rotation recomposes
                    // dock side/insets; band republishing
                    // (taskbar rebuild) re-applies the
                    // window exclusion in the same beat.
                    val tick = configTick
                    LaunchedEffect(tick,
                            LibraryOverlayState.bottomBandDp) {
                        applyLibraryWindowGeometry() }
                    val dockPos = effectiveDockPosition(
                        this@LibraryOverlayActivity,
                        prefs.dockPosition)
                    val sideDock = dockPos != "bottom"
                    val dockRight = dockPos == "right"
                    val inner = resources.configuration
                        .smallestScreenWidthDp >= 600
                    // v102: latched — tap + swipe + back
                    // landing together act exactly once.
                    var leaving by remember {
                        mutableStateOf(false) }
                    // v103: slide in from the taskbar
                    // side; closing mirrors it. One
                    // translation, no squash.
                    val slide = remember { Animatable(1f) }
                    val scope = rememberCoroutineScope()
                    LaunchedEffect(Unit) {
                        slide.animateTo(0f, tween(320)) }
                    // v105: publish slide progress so
                    // both backdrops fade gradually
                    // with it (see LibraryOverlayState).
                    LaunchedEffect(slide) {
                        snapshotFlow { slide.value }
                            .collect {
                                LibraryOverlayState
                                    .openFraction =
                                    (1f - it)
                                        .coerceIn(0f, 1f) } }
                    DisposableEffect(Unit) {
                        onDispose {
                            LibraryOverlayState
                                .openFraction = 0f } }
                    fun leave(action: String) {
                        if (leaving) return
                        leaving = true
                        leaveAction = action
                        Haptics.pageSnap()
                        scope.launch {
                            // v107: finish+intent in
                            // finally — a cancelled
                            // slide must not strand
                            // the Library open with
                            // leaving latched.
                            try {
                                slide.animateTo(1f,
                                    tween(a11yAnimationDurationMs(300,
                                animatorDurationScale(
                                    this@LibraryOverlayActivity)))) }
                            finally {
                                try { startService(Intent(
                                    this@LibraryOverlayActivity,
                                    TaskbarOverlayService::class.java)
                                    .setAction(action)) }
                                catch (e: Exception) { }
                                finish() } } }
                    fun backToTaskbar() = leave("summon")
                    fun closeCompletely() = leave("hide")
                    // Taskbar icon/search while alongside:
                    // close instantly (app is launching).
                    val closeTick = LibraryOverlayState.closeTick
                    var seenCloseTick by remember {
                        mutableStateOf(closeTick) }
                    LaunchedEffect(closeTick) {
                        if (closeTick != seenCloseTick) {
                            seenCloseTick = closeTick
                            if (!leaving) {
                                leaving = true; finish() } } }
                    // v108: same-gesture swipe back
                    // from the trigger retracts to
                    // the taskbar (slide, not vanish).
                    val retractTick =
                        LibraryOverlayState.retractTick
                    var seenRetractTick by remember {
                        mutableStateOf(retractTick) }
                    LaunchedEffect(retractTick) {
                        if (retractTick != seenRetractTick) {
                            seenRetractTick = retractTick
                            backToTaskbar() } }
                    // v102: back with nothing open
                    // collapses to the taskbar (the way
                    // in), it does not strand the user
                    // back in the app with no bar. The
                    // X still closes completely.
                    BackHandler(enabled =
                        LibraryUiState.openCategory == null &&
                        !LibraryUiState.editing) {
                        backToTaskbar() }
                    // v102: clear the handle's gesture-
                    // exclusion rect with the window.
                    DisposableEffect(Unit) {
                        onDispose {
                            if (android.os.Build.VERSION
                                    .SDK_INT >= 29) try {
                                window.decorView
                                    .systemGestureExclusionRects =
                                    emptyList() }
                            catch (e: Exception) { } } }
                    Box(Modifier.fillMaxSize()
                        .graphicsLayer {
                            val f = slide.value
                            when (dockPos) {
                                "right" -> translationX =
                                    f * size.width
                                "left" -> translationX =
                                    -f * size.width
                                else -> translationY =
                                    f * size.height
                            } }
                        // v105 (Barney: gradual
                        // background): strong scheme
                        // sheet gradient along the slide
                        // axis (readable over any app,
                        // light/dark via sheetSolid),
                        // fading at the rail edge, plus
                        // the scheme scrim tint over it.
                        // Whole backdrop alpha follows
                        // the slide fraction — drawn in
                        // the draw phase, so no
                        // recomposition per frame and no
                        // second slide/ghost layer.
                        .drawBehind {
                            val f = libraryBackdropAlpha(
                                1f, 1f - slide.value)
                            val stops =
                                libraryBackdropAlphaStops(
                                    dockPos).map {
                                    it.first to
                                        overlayLibraryFieldColor(
                                            theme).copy(
                                            alpha = it.second)
                                }.toTypedArray()
                            drawRect(
                                brush = if (sideDock)
                                    Brush.horizontalGradient(
                                        colorStops = stops)
                                else Brush.verticalGradient(
                                    colorStops = stops),
                                alpha = f)
                            drawRect(
                                brush = Brush
                                    .verticalGradient(listOf(
                                        theme.scrimTop.copy(
                                            alpha = .16f),
                                        theme.scrimMid.copy(
                                            alpha = .06f),
                                        theme.scrimBottom.copy(
                                            alpha = .20f))),
                                alpha = f)
                        }) {
                      // v102: same inset box home uses —
                      // Library frame, pill, X and handle
                      // all resolve inside it.
                      // v234 (S2): the navigation-bars
                      // pad is applied ONLY for side
                      // docks, whose window runs the
                      // full display height. For the
                      // bottom dock the window already
                      // ends at the dock surface and the
                      // published band already carries
                      // the bottom frame pad — padding
                      // by the nav inset again counted
                      // it twice and floated the grid
                      // and handle up by the delivered
                      // inset (the trace's third term).
                      BoxWithConstraints(Modifier.fillMaxSize()
                        .statusBarsPadding()
                        .then(if (sideDock)
                            Modifier.navigationBarsPadding()
                            else Modifier)) {
                        // Home Library top pad: outer side
                        // dock aligns the frame with the
                        // full-dock top, else the frame
                        // line; measured on this padded
                        // box exactly as home measures it.
                        val outerDockTopDp =
                            if (!inner && sideDock)
                                outerDockTopInsetDp(
                                    maxHeight.value)
                            else LIBRARY_FRAME_TOP_DP
                        // v105: reserve space for the
                        // retract handle so it overlaps
                        // nothing (see
                        // libraryRetractHandlePlacement).
                        val retractInsets =
                            libraryRetractSideInsetsDp(
                                dockPos, I18nState.isRtl)
                        AppLibraryPage(
                            if (showHidden) hiddenApps
                            else visibleApps,
                            prefs,
                            onLongPress = { menuApp = it },
                            bottomInsetDp =
                                libraryRetractBottomInsetDp(
                                    dockPos),
                            startInsetDp = retractInsets.first,
                            // v105: shift header
                            // controls (and content end)
                            // clear of the capsule
                            // overlay window when it is
                            // present on their side,
                            // plus the retract handle's
                            // own side inset.
                            // v108: NO capsule header
                            // inset — the capsule
                            // pancakes on this Library
                            // surface, so header title
                            // and grid columns are
                            // identical every open
                            // (videos: "App Li..."
                            // truncated, 2<->3 column
                            // reflow between opens).
                            endInsetDp = retractInsets.second,
                            topPadDp = (outerDockTopDp - 60f)
                                .coerceAtLeast(16f),
                            // v104: no search state here —
                            // the taskbar's search buttons
                            // beside the Library are the
                            // search entry (no duplicate
                            // pill inside the Library).
                            inner = inner,
                            onHiddenApps = {
                                showHidden = !showHidden },
                            hiddenCount = if (prefs
                                .showHiddenCategory)
                                hiddenApps.size else 0,
                            onClose = { closeCompletely() })
                        // v102 retract handle: the
                        // taskbar handle's pair. v105:
                        // bottom dock moved from
                        // top-centre (over the header
                        // row + capsule) to bottom-
                        // centre just above the dock
                        // band, in the reserved 72dp
                        // bottom inset; side docks
                        // keep the opposite edge at
                        // mid-height, in the reserved
                        // side inset. Tap or swipe
                        // back toward the dock side
                        // collapses to the taskbar, same
                        // direction lock / thresholds /
                        // latch as the taskbar handle.
                        // Absolute alignment: dock side is
                        // physical, RTL must not mirror it.
                        // Its bounds are the window's
                        // gesture-exclusion rect.
                        val density = resources
                            .displayMetrics.density
                        Box(Modifier.align(when (
                                libraryRetractHandlePlacement(
                                    dockPos)) {
                                "centerLeft" ->
                                    AbsoluteAlignment.CenterLeft
                                "centerRight" ->
                                    AbsoluteAlignment.CenterRight
                                else ->
                                    Alignment.BottomCenter })
                            .then(if (sideDock)
                                Modifier.width(46.dp)
                                    .height(176.dp)
                                else Modifier.width(176.dp)
                                    .height(56.dp))
                            .onGloballyPositioned { c ->
                                if (android.os.Build.VERSION
                                        .SDK_INT >= 29) {
                                    val b = c.boundsInWindow()
                                    try { window.decorView
                                        .systemGestureExclusionRects =
                                        listOf(android.graphics
                                            .Rect(b.left.toInt(),
                                                b.top.toInt(),
                                                b.right.toInt(),
                                                b.bottom.toInt())) }
                                    catch (e: Exception) { } } }
                            // v136: labelled back handle;
                            // double-tap returns to the
                            // taskbar, custom action hides
                            // both (the X equivalent).
                            .a11yButton(
                                label = tr("Taskbar"),
                                stateDescription =
                                    tr("App Library open"),
                                onClickLabel =
                                    tr("Back to taskbar"),
                                customActions = listOf(
                                    tr("Hide taskbar") to {
                                        closeCompletely()
                                        Unit })) {
                                backToTaskbar() }
                            // v104 (Barney video: back
                            // handle not working): ONE
                            // gesture owns tap + swipe.
                            // Two competing detectors
                            // (tap + drag) on the same
                            // strip left the handle dead
                            // on device. Down -> track ->
                            // swipe toward the dock past
                            // the threshold fires at once;
                            // release with little travel
                            // is a tap and also returns.
                            .pointerInput(dockPos) {
                                awaitEachGesture {
                                    val down = awaitFirstDown()
                                    down.consume()
                                    var dx = 0f; var dy = 0f
                                    var fired = false
                                    while (true) {
                                        val event =
                                            awaitPointerEvent()
                                        val change = event.changes
                                            .firstOrNull {
                                                it.id == down.id }
                                            ?: break
                                        val delta =
                                            change.positionChange()
                                        dx += delta.x
                                        dy += delta.y
                                        if (!fired &&
                                            libraryHandleSwipe(
                                                dockPos,
                                                dx / density,
                                                dy / density,
                                                opening = false) ==
                                            LibraryHandleSwipe.Fire) {
                                            fired = true
                                            change.consume()
                                            backToTaskbar()
                                        } else if (kotlin.math.abs(dx) >
                                                4f * density ||
                                            kotlin.math.abs(dy) >
                                                4f * density)
                                            change.consume()
                                        if (change.changedToUp()) {
                                            if (!fired &&
                                                kotlin.math.abs(dx) <
                                                    12f * density &&
                                                kotlin.math.abs(dy) <
                                                    12f * density)
                                                backToTaskbar()
                                            break
                                        }
                                        if (!change.pressed) break
                                    }
                                }
                            }) {
                            Box(Modifier.align(when (
                                    libraryRetractHandlePlacement(
                                        dockPos)) {
                                    "centerLeft" ->
                                        AbsoluteAlignment.CenterLeft
                                    "centerRight" ->
                                        AbsoluteAlignment.CenterRight
                                    else ->
                                        Alignment.BottomCenter })
                                // v103: floating pill
                                // inset from the edge,
                                // matching the taskbar
                                // handle — not on any
                                // frame, fully in bounds.
                                // v105: bottom dock pill
                                // floats 10dp above the
                                // dock band.
                                // v234 (S2): 2dp above the
                                // dock SURFACE — the
                                // window now ends flush
                                // on it (see
                                // libraryRetractHandle
                                // BottomPadDp).
                                .padding(
                                    start = if (dockPos == "right")
                                        libraryRetractChipEdgePadDp()
                                            .dp else 0.dp,
                                    end = if (dockPos == "left")
                                        libraryRetractChipEdgePadDp()
                                            .dp else 0.dp,
                                    bottom =
                                        libraryRetractHandleBottomPadDp(
                                            sideDock).dp)
                                .size(if (sideDock)
                                        LIBRARY_RETRACT_CHIP_W_DP.dp
                                        else 96.dp,
                                    if (sideDock)
                                        LIBRARY_RETRACT_CHIP_H_DP.dp
                                        else 28.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(handleFillColor(theme,
                                    isSystemInDarkTheme()))
                                .border(1.5.dp, theme.accent
                                    .copy(alpha = .65f),
                                    RoundedCornerShape(16.dp)),
                                contentAlignment =
                                    Alignment.Center) {
                                if (sideDock) Column(
                                    horizontalAlignment =
                                        Alignment.CenterHorizontally,
                                    verticalArrangement =
                                        Arrangement.spacedBy(4.dp)) {
                                    DuoGlyph(
                                        if (dockPos == "right")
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
                                    DuoGlyph("chevronDown",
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
                      }
                    }
                    menuApp?.let { app ->
                        AppMenu(app, prefs,
                            prefs.lastLogicalPage
                                .coerceAtLeast(0)) {
                            menuApp = null } }
                    AppLockOverlay(prefs)
                }
            }
        }
    }
}
