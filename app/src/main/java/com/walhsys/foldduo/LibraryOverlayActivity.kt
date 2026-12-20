package com.walhsys.foldduo

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.rememberCoroutineScope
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
}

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
    // v103: how the bar is left when this overlay
    // goes away without an explicit leave() — app
    // launch finishes us directly, so hide the bar.
    @Volatile var leaveAction: String = "hide"
    override fun onDestroy() {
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
        if (CrashGuard.safeModeArmed(this)) { finish(); return }
        RecentApps.init(this)
        val prefs = PrefsStore.get(this)
        if (prefs.setupWizardPending) { finish(); return }
        // v103 (Barney): taskbar STAYS visible alongside
        // the Library. This window excludes the dock
        // rail (92dp side / 118dp bottom band), so the
        // taskbar window beneath shows through and
        // stays touchable in the rail; the Library
        // sheet slides in beside it.
        val dockPos0 = effectiveDockPosition(
            this, prefs.dockPosition)
        try {
            val bounds = windowManager
                .currentWindowMetrics.bounds
            val density0 = resources.displayMetrics.density
            window.attributes = window.attributes.apply {
                when (dockPos0) {
                    "right" -> {
                        width = bounds.width() -
                            (92f * density0).toInt()
                        height = bounds.height()
                        gravity = android.view.Gravity.START or
                            android.view.Gravity.TOP }
                    "left" -> {
                        width = bounds.width() -
                            (92f * density0).toInt()
                        height = bounds.height()
                        gravity = android.view.Gravity.END or
                            android.view.Gravity.TOP }
                    else -> {
                        width = bounds.width()
                        height = bounds.height() -
                            (118f * density0).toInt()
                        gravity = android.view.Gravity.TOP or
                            android.view.Gravity.START }
                }
            }
        } catch (e: Exception) { }
        setContent {
            val systemDarkTheme = isSystemInDarkTheme()
            val dynamicScheme = resolveMaterialYouScheme(
                this, prefs.materialYouPalette,
                prefs.materialYouMode)
            val theme = remember(prefs.colourScheme,
                dynamicScheme, prefs.elementDarkness,
                prefs.materialYouPalette,
                prefs.materialYouMode, systemDarkTheme,
                prefs.backgroundTint) {
                duoTheme(prefs.colourScheme, dynamicScheme,
                    prefs.elementDarkness,
                    prefs.materialYouPalette,
                    materialYouDark(prefs.materialYouMode,
                        systemDarkTheme), systemDarkTheme,
                    backgroundTint = prefs.backgroundTint) }
            LaunchedEffect(theme.glass) {
                applyFrostedWindowBlur(window, theme.glass) }
            MaterialTheme(
                colorScheme = duoColorScheme(theme),
                shapes = expressiveShapes(),
                typography = expressiveTypography()) {
                CompositionLocalProvider(
                    LocalDuoTheme provides theme,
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
                    var searchExpanded by remember {
                        mutableStateOf(false) }
                    var query by remember { mutableStateOf("") }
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
                        slide.animateTo(0f, tween(280)) }
                    fun leave(action: String) {
                        if (leaving) return
                        leaving = true
                        leaveAction = action
                        Haptics.pageSnap()
                        scope.launch {
                            slide.animateTo(1f, tween(240))
                            try { startService(Intent(
                                this@LibraryOverlayActivity,
                                TaskbarOverlayService::class.java)
                                .setAction(action)) }
                            catch (e: Exception) { }
                            finish() } }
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
                    // v102: back with nothing open
                    // collapses to the taskbar (the way
                    // in), it does not strand the user
                    // back in the app with no bar. The
                    // X still closes completely.
                    BackHandler(enabled = !searchExpanded &&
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
                        .background(theme.sheet.copy(alpha = .96f))) {
                      // v102: same inset box home uses —
                      // Library frame, pill, X and handle
                      // all resolve inside it.
                      BoxWithConstraints(Modifier.fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()) {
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
                        AppLibraryPage(
                            if (showHidden) hiddenApps
                            else visibleApps,
                            prefs,
                            onLongPress = { menuApp = it },
                            bottomInsetDp = 34,
                            startInsetDp = 0,
                            endInsetDp = 0,
                            topPadDp = (outerDockTopDp - 60f)
                                .coerceAtLeast(16f),
                            searchExpanded = searchExpanded,
                            query = query,
                            onQueryChange = { query = it },
                            onSearchExpandedChange = {
                                searchExpanded = it },
                            inner = inner,
                            onHiddenApps = {
                                showHidden = !showHidden },
                            hiddenCount = if (prefs
                                .showHiddenCategory)
                                hiddenApps.size else 0,
                            onClose = { closeCompletely() })
                        // Library search pill, exact home
                        // anchor (v74: vertical pill
                        // everywhere, bottom pad 14 side
                        // rail / 6 bottom dock, side pad
                        // 19 / 8); no dock duplicated.
                        if (prefs.searchButtonStyle != "hidden")
                            FusedLibrarySearch(
                                providerId = prefs.searchProvider,
                                prefs = prefs,
                                expanded = searchExpanded,
                                query = query,
                                verticalPill = true,
                                dockOnRight = dockRight,
                                collapsedBottomPadDp =
                                    if (sideDock)
                                        SIDE_PILL_BOTTOM_DP
                                    else BOTTOM_PILL_BOTTOM_DP,
                                collapsedSidePadDp =
                                    if (sideDock) 19f else 8f,
                                onExpandedChange = {
                                    searchExpanded = it },
                                onQueryChange = { query = it },
                                onGoogleSearch = {
                                    try { startActivity(Intent(
                                        this@LibraryOverlayActivity,
                                        SearchActivity::class.java)
                                        .putExtra("search_mode",
                                            "google")
                                        .addFlags(Intent
                                            .FLAG_ACTIVITY_NEW_TASK)) }
                                    catch (e: Exception) { }
                                    finish() },
                                modifier = Modifier.fillMaxSize())
                        // v102 opposite-side handle: the
                        // taskbar handle's pair. Visible
                        // chip inset 8dp from the edge
                        // (the old 5dp pill flush in the
                        // back-gesture strip read as
                        // clipped and the system gesture
                        // ate it); generous touch strip
                        // flush to the opposite edge —
                        // bottom dock: across the top,
                        // below the status inset. Tap or
                        // swipe back toward the dock side
                        // collapses to the taskbar, same
                        // direction lock / thresholds /
                        // latch as the taskbar handle.
                        // Absolute alignment: dock side is
                        // physical, RTL must not mirror it.
                        // Its bounds are the window's
                        // gesture-exclusion rect.
                        val density = resources
                            .displayMetrics.density
                        Box(Modifier.align(when (dockPos) {
                                "right" ->
                                    AbsoluteAlignment.CenterLeft
                                "left" ->
                                    AbsoluteAlignment.CenterRight
                                else -> Alignment.TopCenter })
                            .then(if (sideDock)
                                Modifier.width(44.dp)
                                    .height(176.dp)
                                else Modifier.width(176.dp)
                                    .height(44.dp))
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
                            .semantics {
                                contentDescription = tr("Taskbar")
                                role = Role.Button
                                onClick(label = tr("Taskbar")) {
                                    backToTaskbar(); true } }
                            .pointerInput(dockPos) {
                                detectTapGestures {
                                    backToTaskbar() } }
                            .pointerInput(dockPos) {
                                var dx = 0f; var dy = 0f
                                var locked = false
                                var rejected = false
                                var fired = false
                                detectDragGestures(
                                    onDragStart = {
                                        dx = 0f; dy = 0f
                                        locked = false
                                        rejected = false
                                        fired = false },
                                    onDrag = { change, drag ->
                                        if (!fired && !rejected) {
                                            dx += drag.x
                                            dy += drag.y
                                            when (libraryHandleSwipe(
                                                dockPos,
                                                dx / density,
                                                dy / density,
                                                opening = false)) {
                                                LibraryHandleSwipe.Fire -> {
                                                    fired = true
                                                    change.consume()
                                                    backToTaskbar() }
                                                LibraryHandleSwipe.Consume -> {
                                                    locked = true
                                                    change.consume() }
                                                LibraryHandleSwipe.Reject ->
                                                    if (locked)
                                                        change.consume()
                                                    else
                                                        rejected = true
                                                LibraryHandleSwipe.Ignore ->
                                                    if (locked)
                                                        change.consume()
                                            }
                                        } else if (locked || fired)
                                            change.consume() })
                            }) {
                            Box(Modifier.align(when (dockPos) {
                                    "right" ->
                                        AbsoluteAlignment.CenterLeft
                                    "left" ->
                                        AbsoluteAlignment.CenterRight
                                    else ->
                                        Alignment.TopCenter })
                                // v103: floating pill
                                // inset from the edge,
                                // matching the taskbar
                                // handle — not on any
                                // frame, fully in bounds.
                                .padding(
                                    start = if (dockPos == "right")
                                        10.dp else 0.dp,
                                    end = if (dockPos == "left")
                                        10.dp else 0.dp,
                                    top = if (sideDock) 0.dp
                                        else 10.dp)
                                .size(if (sideDock) 28.dp
                                        else 96.dp,
                                    if (sideDock) 96.dp
                                        else 28.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(handleFillColor(theme,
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
