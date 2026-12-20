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
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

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
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(
                android.app.Activity.OVERRIDE_TRANSITION_OPEN,
                android.R.anim.fade_in, android.R.anim.fade_out)
            overrideActivityTransition(
                android.app.Activity.OVERRIDE_TRANSITION_CLOSE,
                android.R.anim.fade_in, android.R.anim.fade_out)
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setBackgroundDrawableResource(
            android.R.color.transparent)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.attributes = window.attributes.apply {
            dimAmount = 0.35f }
        if (CrashGuard.safeModeArmed(this)) { finish(); return }
        RecentApps.init(this)
        val prefs = PrefsStore.get(this)
        if (prefs.setupWizardPending) { finish(); return }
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
                    fun backToTaskbar() {
                        if (leaving) return
                        leaving = true
                        Haptics.pageSnap()
                        try { startService(Intent(
                            this@LibraryOverlayActivity,
                            TaskbarOverlayService::class.java)
                            .setAction("summon")) }
                        catch (e: Exception) { }
                        finish() }
                    fun closeCompletely() {
                        if (leaving) return
                        leaving = true
                        finish() }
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
                        .background(theme.sheet.copy(alpha = .92f))) {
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
                            bottomInsetDp = if (sideDock) 34
                                else 118,
                            startInsetDp = if (sideDock &&
                                !dockRight) 92 else 0,
                            endInsetDp = if (sideDock &&
                                dockRight) 92 else 0,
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
                                hiddenApps.size else 0)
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
                                .padding(
                                    start = if (dockPos == "right")
                                        8.dp else 0.dp,
                                    end = if (dockPos == "left")
                                        8.dp else 0.dp,
                                    top = if (sideDock) 0.dp
                                        else 8.dp)
                                .size(if (sideDock) 24.dp
                                        else 84.dp,
                                    if (sideDock) 84.dp
                                        else 24.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(theme.dockBg)
                                .border(1.dp, theme.border,
                                    RoundedCornerShape(12.dp)),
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
                                        theme.onSheet, 14.dp)
                                    repeat(3) {
                                        Box(Modifier.size(3.dp)
                                            .clip(CircleShape)
                                            .background(theme.onSheet
                                                .copy(alpha = .55f)))
                                    }
                                } else Row(
                                    verticalAlignment =
                                        Alignment.CenterVertically,
                                    horizontalArrangement =
                                        Arrangement.spacedBy(4.dp)) {
                                    DuoGlyph("chevronDown",
                                        theme.onSheet, 14.dp)
                                    repeat(3) {
                                        Box(Modifier.size(3.dp)
                                            .clip(CircleShape)
                                            .background(theme.onSheet
                                                .copy(alpha = .55f)))
                                    }
                                }
                            }
                        }
                        // X closes completely. 48dp touch,
                        // 36dp visual, inside the inset
                        // box (was 36dp under the status
                        // bar). Absolute corner opposite
                        // the dock, RTL-safe.
                        Box(Modifier.align(
                                if (dockRight)
                                    AbsoluteAlignment.TopLeft
                                else AbsoluteAlignment.TopRight)
                            .padding(8.dp).size(48.dp)
                            .semantics {
                                contentDescription = tr("Close")
                                role = Role.Button }
                            .clickable { closeCompletely() },
                            contentAlignment = Alignment.Center) {
                            Box(Modifier.size(36.dp)
                                .clip(CircleShape)
                                .background(theme.onSheet
                                    .copy(alpha = .14f)),
                                contentAlignment =
                                    Alignment.Center) {
                                DuoGlyph("close", theme.onSheet,
                                    16.dp) } }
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
