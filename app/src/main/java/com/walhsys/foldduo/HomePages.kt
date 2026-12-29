package com.walhsys.foldduo

import android.Manifest
import android.app.role.RoleManager
import android.content.pm.PackageManager
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.os.Bundle as AndroidBundle
import android.app.Activity
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import android.content.Intent
import android.content.res.Configuration
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.os.Handler
import android.os.Looper
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import android.view.WindowManager
import android.util.Log
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.animation.core.StartOffset
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.zIndex
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import kotlin.math.hypot
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.pager.PagerState
import kotlinx.coroutines.CoroutineScope

// v38.1: pages/dock/search area extracted from HomeScreen
// (VerifyError: 306 registers, ART rejected the class).
// One deps holder instead of ~45 parameters; values are
// snapshots from the current composition, mutations go
// through the callbacks. Behaviour unchanged.
class HomePagesDeps(
    val prefs: Prefs, val apps: List<AppEntry>,
    val dock: List<AppEntry>, val recents: List<AppEntry>,
    val inner: Boolean, val bookSpread: Boolean,
    val sideDock: Boolean, val dockRight: Boolean,
    val suggestedDockKeys: Set<String>,
    val widgetHost: AppWidgetHost,
    val pageEdit: Boolean,
    val onPageEditChange: (Boolean) -> Unit,
    val currentUserPage: Int,
    val goToUserPage: (Int) -> Unit,
    val handleIconDrop: (AppEntry, DragSource, Int, Offset, Float) -> DropResult,
    val onLongPressApp: (AppEntry) -> Unit,
    val onSettings: (String?) -> Unit,
    val onNewsSettings: () -> Unit,
    val onHiddenApps: () -> Unit,
    val onCustomiseDock: () -> Unit,
    val onSearch: () -> Unit,
    val onGoogleSearch: () -> Unit,
    val searchOverlayOpen: Boolean,
    val onLibraryPage: Boolean,
    val searchDotColour: Color,
    val librarySearchExpanded: Boolean,
    val libraryQuery: String,
    val onLibrarySearchExpandedChange: (Boolean) -> Unit,
    val onLibraryQueryChange: (String) -> Unit,
    val onLibraryDragStart: () -> Unit,
    val onLibraryDragMove: (Offset) -> Unit,
    val startAddWidgetOwn: (Int) -> Unit,
    val pageTopInsetDp: Float, val outerDockTopDp: Float,
    val pageLayoutStyle: PageLayoutStyle,
    val pageGridOverride: Pair<Int, Int>?,
    val railPad: Dp, val startPad: Dp, val endPad: Dp,
    val logicalPages: List<Int>,
    val nonLibraryPages: List<Int>,
    val unitsBeforeLibrary: Int,
    val bookSnapUnits: List<Float>,
    val bookSnapCount: Int, val bookSpreadCount: Int,
    val hasDiscoverPage: Boolean,
    val bookOffset: Animatable<Float, AnimationVector1D>,
    val bookSnapIndex: Int,
    val onBookSnapIndexChange: (Int) -> Unit,
    val goToBookSnap: (Int) -> Unit,
    val pagerState: PagerState,
    val scope: CoroutineScope,
    val visibleLogical: () -> List<Int>,
)

/** v202 Item E (edit-model audit D1): the
 *  book-strip page-edit clamp's minimum
 *  snap/offset. The v23 rule — page-edit
 *  scrolling ignores Discover and the App
 *  Library, they are not pages — keys on
 *  page TYPE, not slot occupancy: the pager
 *  bounce, the edit-entry effect and the
 *  edit frame already exempt the Widgets
 *  left page (widgets mode)
 *  because it IS a page; this clamp was the
 *  last slot-keyed holdout (it fired on
 *  hasDiscoverPage = left slot occupied,
 *  whatever occupies it), so after a
 *  successful drag off the Widgets page,
 *  snap 0 — the [Widgets, page 1] spread —
 *  was unreachable for the rest of the edit
 *  session. With the type predicate the
 *  clamp is 1 only for a genuine non-page
 *  left slot (Discover variants), in edit
 *  mode, with at least two user pages —
 *  every other case is 0, exactly as
 *  before. Pure; used by BOTH clamp sites
 *  (release target + drag clamp) so they
 *  can never disagree again. */
fun bookEditMinIndex(pageEdit: Boolean,
        hasDiscoverPage: Boolean,
        leftPageMode: String,
        userPageCount: Int): Int =
    if (pageEdit && hasDiscoverPage &&
        !leftSlotIsWidgetsPage(leftPageMode) &&
        userPageCount >= 2) 1 else 0

@Composable
fun BoxScope.HomePagesArea(deps: HomePagesDeps) { with(deps) {
        // v138 fold posture: tabletop lifts bottom
        // chrome above hinge/Flex half; book shifts
        // centred bottom dock into one half. Flat,
        // cover and slab: both values are 0.
        val foldPosture = rememberFoldPosture()
        val postureCfg =
            androidx.compose.ui.platform
                .LocalConfiguration.current
        val flexBottomDp = postureSafeBottomInsetDp(
            foldPosture, prefs.foldPostureAvoid,
            postureCfg.screenHeightDp.toFloat())
        val bookShift = postureBookShiftPaddingDp(
            foldPosture, prefs.foldPostureAvoid,
            postureCfg.screenWidthDp.toFloat(), dockRight)
        // v7 book mode: Discover left half is FIXED outside the pager; only
        // the right half (user pages + App Library) swipes. v6 put a copy of
        // Discover inside every pager page, so swiping pages scrolled it.
        // v7 inner portrait: pager fills the whole screen (Discover runs to
        // the bottom edge) and the bottom dock OVERLAYS it translucently,
        // instead of a Column pushing content up.
        // v60: entering page edit while Discover is in
        // the spread (and a user-only spread exists)
        // turns to the first user spread — Discover is
        // not a page and never sits inside the editor.
        LaunchedEffect(pageEdit) {
            if (pageEdit && bookSpread && hasDiscoverPage &&
                !leftSlotIsWidgetsPage(prefs.leftPageMode) &&
                prefs.userPageCount >= 2 && bookSnapIndex == 0)
                goToBookSnap(1)
        }
        Box(Modifier.fillMaxSize()) {
            // v14 PAGE-EDIT FRAME: entering edit mode shrinks the page
            // into a rounded frame (animated insets + border); the edit
            // toolbars sit in the bands around the frame, so nothing
            // overlays the page/icons while editing (v13 toolbar covered
            // the top-row icon in Barnabas's screenshot).
            // v15: instant insets (animated insets relaid out the whole
            // page every frame = edit-mode jank) and the frame now
            // reserves the dock rail on the dock side, so the grid and
            // guides never sit under the dock/search pill while editing.
            // v19 (Barney): v18's fat bands shrank the grid back down.
            // Slim bars pushed to the screen edges (search pill hidden
            // while editing, its space reused) = big grid again.
            // v21: real gap between the edit bars and the frame —
            // the bands exactly matched the bar heights, so the bars
            // touched the grid (Barney's screenshot).
            // v36 (Barney): bottom-dock outer edit grid was tiny
            // — the frame reserves toolbars+dock (80/178) AND the
            // page reserved them again inside (76/190). Page edit
            // reserves are now 0; the frame alone clears them.
            val editTop = if (pageEdit) 86.dp else 0.dp // v49: 10 pad + 64 bar + 12 gap (bar inside status inset)
            val editBottom = if (pageEdit) (if (sideDock) 92.dp else 186.dp) else 0.dp // v49: 14 pad + 64 bar + 14 gap side-dock; dock/search reserve bottom-dock
            // v59 (Barney): inner page-edit frame touched the
            // dock while outer had a clear gap. The dock pill
            // fills its 92dp rail, so the old 14dp frame inset
            // left almost no visible gap on the wide inner
            // screen. Dock-side frame inset is now 28dp beyond
            // the rail on EVERY screen (inner/outer, portrait/
            // landscape, book/full, dock left or right) for a
            // consistent not-touching gap. Panel geometry only:
            // the dock and other functional objects do not move
            // or resize, and grid cells keep their aspect (they
            // are derived from the frame, never stretched).
            // Bottom dock already clears toolbar+dock with the
            // same 14dp frame-to-toolbar gap (186 reserve).
            // v60: v59's 28dp beyond the rail still read as
            // touching on the inner screen (Barney). The
            // dock pill sits ~10dp inside its 92dp rail, so
            // 44dp beyond the rail gives a clear ~54dp
            // frame-to-dock gap, identical inner/outer.
            val editStart = if (pageEdit) 14.dp +
                (if (sideDock && !dockRight) 122.dp else 0.dp) else 0.dp
            val editEnd = if (pageEdit) 14.dp +
                (if (sideDock && dockRight) 122.dp else 0.dp) else 0.dp
            // v19: opened folder replaces the page (no background).
            if (FolderUi.openId == null)
            // v60: the edit frame border is drawn around
            // the USER PAGE(S) only (see overlays in the
            // book/pager branches) — the old whole-area
            // frame enclosed Discover in book style, as if
            // it were an editable page.
            Box(Modifier.fillMaxSize()
                .padding(top = editTop, bottom = editBottom,
                    start = editStart, end = editEnd)
                // v61 (Barney): clip to the padded area in
                // page edit — the App Library half used to
                // draw past the frame, peeking behind the
                // dock ("App...ary" + tiles). Nothing may
                // bleed around frame/dock in edit mode.
                .then(if (pageEdit) Modifier.clip(
                    androidx.compose.ui.graphics.RectangleShape)
                    else Modifier)) {
                if (bookSpread) {
                    // v9 continuous book strip (see snap maths above). Drag is
                    // observed in the Initial pass: horizontal-dominant drags
                    // are consumed and move the strip; vertical-dominant
                    // drags are released untouched so Library/Discover/user
                    // page scrolling works and never triggers pull-up.
                    // v138: posture change cancels any
                    // in-flight page drag and snaps the
                    // strip back — never fires on release.
                    LaunchedEffect(FoldPostureState.epoch) {
                        if (FoldPostureState.epoch > 0)
                            scope.launch {
                                bookOffset.snapTo(
                                    bookSnapUnits[
                                        bookSnapIndex
                                            .coerceIn(0,
                                                bookSnapUnits
                                                    .lastIndex)])
                            } }
                    BoxWithConstraints(Modifier.fillMaxSize()
                        .pointerInput(bookSnapCount, unitsBeforeLibrary, pageEdit,
                            FoldPostureState.epoch) {
                            val slop = viewConfiguration.touchSlop
                            awaitPointerEventScope {
                                while (true) {
                                    val down = awaitPointerEvent(PointerEventPass.Initial)
                                        .changes.firstOrNull { it.changedToDown() } ?: continue
                                    // v22: book editor strip scrolls too.
                                    if (InteractionGuard.widgetEditing ||
                                        InteractionGuard.widgetResizing ||
                                        InteractionGuard.iconDragging ||
                                        InteractionGuard.editDragClaimed) continue
                                    val startPos = down.position
                                    val halfPx = (size.width / 2f).coerceAtLeast(1f)
                                    var dragging = false
                                    var released = false
                                    var startOffset = bookOffset.value
                                    var lastX = startPos.x; var lastT = down.uptimeMillis
                                    var velocity = 0f // half-units per second
                                    while (true) {
                                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                                        val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                        if (ch.changedToUp() || !ch.pressed) {
                                            InteractionGuard.setPageSwiping(false)
                                            if (dragging) {
                                                ch.consume()
                                                val projected = bookOffset.value + velocity * 0.18f
                                                var target = bookSnapUnits.indices
                                                    .minByOrNull { abs(bookSnapUnits[it] - projected) } ?: 0
                                                if (pageEdit) {
                                                    // v23: edit scroll stays
                                                    // on user-page spreads.
                                                    // v202 Item E: type-keyed
                                                    // (bookEditMinIndex) —
                                                    // a Widgets left page
                                                    // keeps snap 0.
                                                    val minSnap = bookEditMinIndex(
                                                        pageEdit, hasDiscoverPage,
                                                        prefs.leftPageMode,
                                                        prefs.userPageCount)
                                                    target = target.coerceIn(minSnap,
                                                        (bookSpreadCount - 1).coerceAtLeast(minSnap))
                                                }
                                                goToBookSnap(target)
                                            }
                                            break
                                        }
                                        if (released || InteractionGuard.iconDragging ||
                                            InteractionGuard.editDragClaimed ||
                                            InteractionGuard.widgetEditing) {
                                            // v103 (Barney video:
                                            // page swipe peeked
                                            // Discover while
                                            // dragging Suggested
                                            // in edit): the strip
                                            // ancestor sees the
                                            // down BEFORE the
                                            // widget claim, so it
                                            // can start moving
                                            // first. The moment
                                            // the drag claims the
                                            // gesture, undo the
                                            // peek — drag is the
                                            // sole owner.
                                            if (!released && dragging &&
                                                pageEdit)
                                                scope.launch {
                                                    bookOffset.snapTo(
                                                        startOffset) }
                                            released = true; continue }
                                        val dx = ch.position.x - startPos.x
                                        val dy = ch.position.y - startPos.y
                                        if (!dragging) {
                                            if (abs(dy) > slop && abs(dy) >= abs(dx)) { released = true; continue }
                                            // v138: hinge-start drags
                                            // need real pickup travel
                                            // before turning a page.
                                            val pickupPx = postureDragPickupDp(
                                                startPos.x / density,
                                                size.width / density,
                                                FoldPostureState.posture,
                                                prefs.foldPostureAvoid,
                                                slop / density) * density
                                            if (abs(dx) > pickupPx && abs(dx) > abs(dy) * 1.2f) {
                                                dragging = true
                                                // v55: page content now
                                                // travels with the finger;
                                                // suppress child
                                                // long-presses (see
                                                // InteractionGuard).
                                                InteractionGuard.setPageSwiping(true)
                                                startOffset = bookOffset.value
                                                scope.launch { bookOffset.stop() }
                                            } else continue
                                        }
                                        ch.consume()
                                        val dt = (ch.uptimeMillis - lastT).coerceAtLeast(1L)
                                        val instVel = -((ch.position.x - lastX) / halfPx) / (dt / 1000f)
                                        velocity = velocity * 0.7f + instVel * 0.3f
                                        lastX = ch.position.x; lastT = ch.uptimeMillis
                                        val raw = startOffset - dx / halfPx
                                        // v23 edit clamp (see snap
                                        // target above). v202
                                        // Item E: same type-keyed
                                        // decision (bookEditMin
                                        // Index), so drag and
                                        // release can never
                                        // disagree.
                                        val minOff = bookEditMinIndex(
                                            pageEdit, hasDiscoverPage,
                                            prefs.leftPageMode,
                                            prefs.userPageCount).toFloat()
                                        val maxOff = if (pageEdit)
                                            (bookSpreadCount - 1).toFloat()
                                                .coerceAtLeast(minOff)
                                            else unitsBeforeLibrary.toFloat()
                                        val clamped = when {
                                            raw < minOff -> minOff + (raw - minOff) * 0.35f
                                            raw > maxOff -> maxOff + (raw - maxOff) * 0.35f
                                            else -> raw
                                        }
                                        scope.launch { bookOffset.snapTo(clamped) }
                                        onBookSnapIndexChange(bookSnapUnits.indices
                                            .minByOrNull { abs(bookSnapUnits[it] - clamped) } ?: 0)
                                    }
                                }
                            }
                        }) {
                        val fullW = maxWidth
                        val halfW = fullW / 2
                        val halfPxF = constraints.maxWidth / 2f
                        // v10 ROOT CAUSE of "book style App Library does not
                        // load" (blank wallpaper page): the strip was a Row
                        // whose children total far more than the screen, and
                        // Compose measures later Row children against the
                        // REMAINING width — so the full-width Library at the
                        // end (and any page past the first two halves) was
                        // measured 0dp wide and never drew. Pages are now
                        // absolutely positioned in a Box, each measured at
                        // its true half/full width regardless of position.
                        Box(Modifier.fillMaxHeight()) {
                            nonLibraryPages.forEachIndexed { i, code ->
                                // v14 perf: only compose pages near the
                                // visible spread (was: every page +
                                // Discover feed + Library, always).
                                // v23 perf: visibility via derivedState
                                // (notifies only when the boolean flips)
                                // and position via graphicsLayer below
                                // (draw phase). Before, bookOffset was
                                // read in composition, so EVERY page in
                                // the strip recomposed on every frame
                                // of a scroll — the choppiness Barney
                                // reported in book style.
                                val nearVisible by remember(i) { derivedStateOf {
                                    kotlin.math.abs(i - bookOffset.value) <= 2.2f } }
                                if (!nearVisible) return@forEachIndexed
                                // Dock-side content inset travels with the page:
                                // full rail inset while it is the right half,
                                // shrinking to normal padding as it slides left.
                                // Halves themselves stay exactly 50/50.
                                // Rail inset travels with the page,
                                // quantised to 0.1 steps via
                                // derivedState: ~10 recompositions
                                // per slide instead of one per frame.
                                val rightness by remember(i) { derivedStateOf {
                                    ((i - bookOffset.value).coerceIn(0f, 1f) * 10)
                                        .toInt() / 10f } }
                                val leftness by remember(i) { derivedStateOf {
                                    ((bookOffset.value - i).coerceIn(0f, 1f) * 10)
                                        .toInt() / 10f } }
                                // v26 canonical size (Barney: home page
                                // changed size paired with Discover vs
                                // page 2): the rail inset used to travel
                                // with the page (full on the right half,
                                // zero on the left), so the SAME page
                                // was measured narrower/wider depending
                                // on its partner and icons resized.
                                // User pages now ALWAYS reserve the rail
                                // on the dock side, whichever half they
                                // are on — one fixed viewport, one size.
                                // Discover (scrolling feed, no canonical
                                // grid) keeps the travelling inset.
                                // v31.1 REVERT to v30.2/v29: rail
                                // inset always reserved, edit
                                // included (v31 edit centring removed).
                                // v32.1 edit centring: the edit
                                // frame already reserves rail/
                                // toolbars; reserving again inside
                                // pushed the grid off-centre.
                                val dynStart = if (pageEdit) 0.dp
                                    else if (sideDock && !dockRight)
                                    (if (code == -2 && !leftSlotIsWidgetsPage(prefs.leftPageMode))
                                        (railPad.value * leftness).dp else railPad)
                                    else 0.dp
                                val dynEnd = if (pageEdit) 0.dp
                                    else if (sideDock && dockRight)
                                    (if (code == -2 && !leftSlotIsWidgetsPage(prefs.leftPageMode))
                                        (railPad.value * rightness).dp else railPad)
                                    else 0.dp
                                // v55: clip each book page to its
                                // half. Pages are transparent, so
                                // mid-swipe the sliding page drew
                                // OVER its neighbour and clock /
                                // headline text appeared doubled
                                // (Barney video). Clipped to the
                                // half, a page can only ever show
                                // inside its own half.
                                // v61 ROOT CAUSE (widget ghost
                                // offset from landing, Barney):
                                // graphicsLayer translation is
                                // draw-only — positionInRoot()
                                // (grid/widget/clock geometry)
                                // ignored it, so drop maths
                                // disagreed with what was drawn
                                // on the right book page. Layout
                                // offset is included in root
                                // coordinates: ghost = landing =
                                // footprint, both pages. Offset
                                // lambda reads bookOffset in the
                                // layout phase, no recomposition.
                                Box(Modifier.offset {
                                        androidx.compose.ui.unit.IntOffset(
                                            kotlin.math.round(
                                                (i - bookOffset.value) *
                                                    halfPxF).toInt(), 0) }
                                    .clip(androidx.compose.ui.graphics.RectangleShape)
                                    .width(halfW).fillMaxHeight()
                                    .padding(start = dynStart, end = dynEnd)) {
                                    when (code) {
                                        -2 -> if (leftSlotIsWidgetsPage(prefs.leftPageMode))
                                            HomePage(prefs, apps, inner, bookSpread,
                                                pageIndex = -2, widgetHost = widgetHost, bottomReserveDp = if (pageEdit) 0f else if (sideDock) 28f else 124f, topInsetDp = pageTopInsetDp, layoutStyle = pageLayoutStyle, gridOverride = pageGridOverride,
                                                onLongPressApp = onLongPressApp,
                                    onClockSettings = { onSettings("home/clock") },
                                                editMode = pageEdit,
                                                onEnterEditMode = { if (!pageEdit) Haptics.editMode(); onPageEditChange(true) },
                                                onMoveToPage = { pg -> goToUserPage(pg) },
                                                onAddWidget = { startAddWidgetOwn(-2) },
                                                onWidgetResize = { /* v50: widget editing lives INSIDE page edit; exiting page edit here closed widget editing instantly (LaunchedEffect(editMode)) so Edit tap did nothing */ },
                                                onIconDrop = { a, src, pg, c, m -> handleIconDrop(a, src, pg, c, m) })
                                            else DiscoverPage(prefs,
                                                modifier = if (pageEdit)
                                                    Modifier.alpha(.35f)
                                                    else Modifier,
                                                inner = inner,
                                                // v40 (Barney): bottom dock + book —
                                                // Discover fades before the dock,
                                                // never overlaps it (was 28 always).
                                                bottomInsetDp = discoverBottomInsetDp(sideDock),
                                                onNewsSettings = onNewsSettings)
                                        else -> HomePage(prefs, apps, inner, bookSpread,
                                            pageIndex = code, widgetHost = widgetHost, bottomReserveDp = if (pageEdit) 0f else if (sideDock) 28f else 124f, topInsetDp = pageTopInsetDp, layoutStyle = pageLayoutStyle, gridOverride = pageGridOverride,
                                            onLongPressApp = onLongPressApp,
                                    onClockSettings = { onSettings("home/clock") },
                                            editMode = pageEdit,
                                            onEnterEditMode = { if (!pageEdit) Haptics.editMode(); onPageEditChange(true) },
                                            onMoveToPage = { pg -> goToUserPage(pg) },
                                            onWidgetResize = { /* v50: widget editing lives INSIDE page edit; exiting page edit here closed widget editing instantly (LaunchedEffect(editMode)) so Edit tap did nothing */ },
                                                onIconDrop = { a, src, pg, c, m -> handleIconDrop(a, src, pg, c, m) })
                                    }
                                }
                            }
                            // Final position: Library whole screen.
                            val libraryNear by remember { derivedStateOf {
                                unitsBeforeLibrary - bookOffset.value < 2.2f } }
                            // v61: Library is never an edit
                            // target; do not compose it at all
                            // in page edit (it peeked behind
                            // the dock). Layout offset as above.
                            if (libraryNear && !pageEdit)
                            Box(Modifier.offset {
                                    androidx.compose.ui.unit.IntOffset(
                                        kotlin.math.round(
                                            (unitsBeforeLibrary -
                                                bookOffset.value) *
                                                halfPxF).toInt(), 0) }
                                .clip(androidx.compose.ui.graphics.RectangleShape)
                                .width(fullW).fillMaxHeight()) {
                                AppLibraryPage(apps, prefs, onLongPressApp,
                                    bottomInsetDp = if (sideDock) 34 else 118,
                                    startInsetDp = if (sideDock && !dockRight) 92 else 0,
                                    endInsetDp = if (sideDock && dockRight) 92 else 0,
                                    searchExpanded = librarySearchExpanded, query = libraryQuery,
                                    onQueryChange = onLibraryQueryChange,
                                    onSearchExpandedChange = { if (it && !librarySearchExpanded) Haptics.searchOpen(); onLibrarySearchExpandedChange(it) },
                                    inner = inner,
                                    onIconDrop = { a, src, pg, c, m -> handleIconDrop(a, src, pg, c, m) },
                                    onLibraryDragStart = onLibraryDragStart,
                                    onLibraryDragMove = { c -> onLibraryDragMove(c) },
                                    onHiddenApps = onHiddenApps,
                                    hiddenCount = if (prefs.showHiddenCategory)
                                        prefs.hiddenApps.size else 0)
                            }
                        }
                        // v60 edit frame: user page(s) only.
                        // Discover half (single user page)
                        // stays outside the frame, dimmed,
                        // taps blocked; frame right edge is
                        // the padded area edge, clear of dock.
                        if (pageEdit) {
                            val leftCode = nonLibraryPages
                                .getOrNull(bookSnapIndex)
                            val discoverLeft = leftCode == -2 &&
                                !leftSlotIsWidgetsPage(prefs.leftPageMode)
                            if (discoverLeft) Box(Modifier
                                .fillMaxHeight().width(halfW)
                                .pointerInput(Unit) {
                                    detectTapGestures { } })
                            Box(Modifier.fillMaxSize()
                                .padding(start = if (discoverLeft)
                                    halfW else 0.dp)
                                // v229 (drawing spec
                                // §3.1): the frame is
                                // 1dp at the border
                                // role's alpha (was
                                // 1.5dp full-accent
                                // @ .65 — the §17
                                // line 7 fault form).
                                .border(1.dp,
                                    LocalDuoTheme.current.border,
                                    RoundedCornerShape(30.dp)))
                        }
                        // Centre divider while a spread is (nearly) settled
                        // (optional + styled in Settings -> Layout).
                        if (prefs.bookDivider && bookSnapIndex < bookSnapCount - 1)
                            BookDivider(prefs.bookDividerStyle,
                                Modifier.align(Alignment.TopCenter).fillMaxHeight())
                    }
                } else {
                    // v55: same long-press suppression as the book
                    // strip for the full-screen pager.
                    LaunchedEffect(pagerState.isScrollInProgress) {
                        InteractionGuard.setPageSwiping(
                            pagerState.isScrollInProgress) }
                    HorizontalPager(state = pagerState,
                        beyondViewportPageCount = 1,
                        // v22: editor scrolls between pages just
                        // like the pages themselves (Barney).
                        userScrollEnabled = !InteractionGuard.widgetEditing &&
                            !InteractionGuard.editDragClaim &&
                            !InteractionGuard.dragging,
                        modifier = Modifier.fillMaxSize()) { page ->
                        val code = logicalPages.getOrNull(page)
                        Box(Modifier.fillMaxSize().padding(
                            start = if (pageEdit) 0.dp else startPad,
                            end = if (pageEdit) 0.dp else endPad)) {
                            when (code) {
                                -2 -> if (leftSlotIsWidgetsPage(prefs.leftPageMode))
                                    HomePage(prefs, apps, inner, bookSpread,
                                        pageIndex = -2, widgetHost = widgetHost, bottomReserveDp = if (pageEdit) 0f else if (sideDock) 28f else 124f, topInsetDp = pageTopInsetDp, layoutStyle = pageLayoutStyle, gridOverride = pageGridOverride,
                                        onLongPressApp = onLongPressApp,
                                    onClockSettings = { onSettings("home/clock") },
                                        editMode = pageEdit,
                                        onEnterEditMode = { if (!pageEdit) Haptics.editMode(); onPageEditChange(true) },
                                        onMoveToPage = { pg -> goToUserPage(pg) },
                                        onAddWidget = { startAddWidgetOwn(-2) },
                                        onWidgetResize = { /* v50: widget editing lives INSIDE page edit; exiting page edit here closed widget editing instantly (LaunchedEffect(editMode)) so Edit tap did nothing */ },
                                                onIconDrop = { a, src, pg, c, m -> handleIconDrop(a, src, pg, c, m) })
                                    else DiscoverPage(prefs,
                                        modifier = if (pageEdit)
                                            Modifier.alpha(.35f)
                                            else Modifier,
                                        inner = inner,
                                        bottomInsetDp = discoverBottomInsetDp(sideDock),
                                        onNewsSettings = onNewsSettings)
                                // v61: no Library in page edit
                                // (pager neighbour must not peek).
                                -1 -> if (!pageEdit) AppLibraryPage(apps, prefs,
                                    onLongPressApp, bottomInsetDp = if (sideDock) 34 else 118,
                                    // v37 outer: category frame top
                                    // on the full-dock top line.
                                    topPadDp = (outerDockTopDp - 60f)
                                        .coerceAtLeast(16f),
                                    searchExpanded = librarySearchExpanded, query = libraryQuery,
                                    onQueryChange = onLibraryQueryChange,
                                    onSearchExpandedChange = { if (it && !librarySearchExpanded) Haptics.searchOpen(); onLibrarySearchExpandedChange(it) },
                                    inner = inner,
                                    onIconDrop = { a, src, pg, c, m -> handleIconDrop(a, src, pg, c, m) },
                                    onLibraryDragStart = onLibraryDragStart,
                                    onLibraryDragMove = { c -> onLibraryDragMove(c) },
                                    onHiddenApps = onHiddenApps,
                                    hiddenCount = if (prefs.showHiddenCategory)
                                        prefs.hiddenApps.size else 0)
                                null -> {}
                                else -> HomePage(prefs, apps, inner, bookSpread,
                                    pageIndex = code, widgetHost = widgetHost, bottomReserveDp = if (pageEdit) 0f else if (sideDock) 28f else 124f, topInsetDp = pageTopInsetDp, layoutStyle = pageLayoutStyle, gridOverride = pageGridOverride,
                                    onLongPressApp = onLongPressApp,
                                    onClockSettings = { onSettings("home/clock") },
                                    editMode = pageEdit,
                                    onEnterEditMode = { if (!pageEdit) Haptics.editMode(); onPageEditChange(true) },
                                    onMoveToPage = { pg -> goToUserPage(pg) },
                                    onWidgetResize = { /* v50: widget editing lives INSIDE page edit; exiting page edit here closed widget editing instantly (LaunchedEffect(editMode)) so Edit tap did nothing */ },
                                                onIconDrop = { a, src, pg, c, m -> handleIconDrop(a, src, pg, c, m) })
                            }
                        }
                    }
                }
                // v60 edit frame (full-screen layouts):
                // whole padded area is the user page
                // (Discover/Library bounce out of edit).
                if (pageEdit && !bookSpread) Box(Modifier
                    .fillMaxSize()
                    // v229 (drawing spec §3.1):
                    // 1dp at the border role.
                    .border(1.dp,
                        LocalDuoTheme.current.border,
                        RoundedCornerShape(30.dp)))
                // v11 low-profile page indicator: counts ONLY user home
                // pages (not Discover/Library), hidden on Discover and
                // Library pages, small and subtle.
                val visibleCodes = visibleLogical()
                if (!pageEdit && visibleCodes.any { it >= 0 } &&
                        prefs.userPageCount == 1) {
                    // v136: no visible indicator on a
                    // single page, but TalkBack still
                    // needs a non-gesture route into page
                    // edit. Semantics-only node (no
                    // pointer input, no visual).
                    Box(Modifier.align(Alignment.BottomCenter)
                        .padding(bottom = if (sideDock) 10.dp
                            else (BOTTOM_BAND_TOP_DP + 2f).dp)
                        .size(48.dp)
                        .a11yButton(
                            label = tr("Home screen"),
                            stateDescription = tr("Page") +
                                " 1",
                            onClickLabel =
                                tr("Edit home screen"),
                            customActions = listOf(
                                tr("Edit home screen") to {
                                    Haptics.editMode()
                                    onPageEditChange(true)
                                    Unit })) {
                            Haptics.editMode()
                            onPageEditChange(true) })
                }
                if (!pageEdit && visibleCodes.any { it >= 0 } && prefs.userPageCount > 1) {
                    // v136: one 48dp-tall TalkBack stop
                    // for the indicator (dots bottom-
                    // aligned inside, visual position
                    // unchanged); double-tap = next page,
                    // custom actions go to any page or
                    // enter page edit without long-press.
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.Bottom,
                        modifier = Modifier.align(Alignment.BottomCenter)
                            .padding(bottom = (if (sideDock) 10.dp else (BOTTOM_BAND_TOP_DP + 2f).dp) +
                                if (librarySearchExpanded) with(LocalDensity.current) {
                                    WindowInsets.ime.getBottom(this).toDp() } + 66.dp else 0.dp)
                            .height(48.dp)
                            .a11yButton(
                                label = tr("Home screen"),
                                stateDescription = tr("Page") +
                                    " " + a11yPositionDescription(
                                        currentUserPage,
                                        prefs.userPageCount,
                                        tr("of")),
                                onClickLabel = tr("Next page"),
                                customActions = buildList {
                                    add(tr("Edit home screen") to {
                                        Haptics.editMode()
                                        onPageEditChange(true)
                                        Unit })
                                    if (currentUserPage > 0)
                                        add(tr("Previous page") to {
                                            goToUserPage(
                                                currentUserPage - 1)
                                            Unit })
                                    if (currentUserPage <
                                            prefs.userPageCount - 1)
                                        add(tr("Next page") to {
                                            goToUserPage(
                                                currentUserPage + 1)
                                            Unit })
                                    repeat(prefs.userPageCount) { i ->
                                        if (i != currentUserPage)
                                            add(tr("Go to page") +
                                                " ${i + 1}" to {
                                                goToUserPage(i)
                                                Unit })
                                    }
                                }) {
                                goToUserPage(
                                    (currentUserPage + 1) %
                                        prefs.userPageCount) }) {
                        repeat(prefs.userPageCount) { i ->
                            val selected = currentUserPage == i
                            Box(Modifier.size(width = if (selected) 14.dp else 5.dp, height = 5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(LocalDuoTheme.current.homeText.copy(
                                    alpha = if (selected) .75f else .28f))
                                .a11yClear()
                                .clickable { goToUserPage(i) })
                        }
                    }
                }
            }
            if (!sideDock && !searchOverlayOpen) { // v63: NO dock while a search bar is active (Barney corrected v62)
                // Inner portrait bottom dock: overlay, translucent, stable
                // (v7: explicit zIndex + key so pager recomposition/swipes
                // can never draw over or drop it — dock vanished briefly
                // after swiping/going home in v6).
                key("bottomDock") {
                    // v14 layout match (inner version Barnabas likes):
                    // dock centred, search pill on the side — same on
                    // cover and inner. The dock centres in the space
                    // left of the search pill and its icons scale to
                    // fit, instead of the stretched cover layout.
                    // v76: fixed band (see HomeData) —
                    // identical dock/pill placement on
                    // home, Library, Discover, category.
                    // v77: band 110dp = pill 104 + bottom
                    // 6, so the pill keeps its Library
                    // form (circular buttons) at the home
                    // position, never squeezed to 98dp.
                    Box(Modifier.align(Alignment.BottomCenter).zIndex(10f)
                        .fillMaxWidth()
                        .height((BOTTOM_BAND_TOP_DP +
                            flexBottomDp).dp)
                        .padding(
                            bottom = (BOTTOM_PILL_BOTTOM_DP +
                                flexBottomDp).dp,
                            start = (8f + bookShift.first).dp,
                            end = (8f + bookShift.second).dp)) {
                      AnimatedVisibility(
                        visible = !librarySearchExpanded,
                        enter = fadeIn(tween(220)),
                        exit = fadeOut(tween(180))) {
                       // v78 ROOT CAUSE (Barney: Library
                       // dock jumps up vs home; fused/
                       // hidden bottom dock too high):
                       // this Box was fillMaxWidth only,
                       // so it wrapped the dock height
                       // (98dp) and top-aligned inside
                       // the 104dp band whenever the
                       // 104dp pill was not in the band
                       // (Library overlay pill, fused,
                       // hidden) — lifting the dock 6dp.
                       // fillMaxSize + bottom alignment
                       // anchors the dock to the band
                       // bottom on every page/style.
                       Box(Modifier.fillMaxSize()) {
                        // v74 (Barney): search buttons stay
                        // VERTICAL even with a bottom dock —
                        // the freed width gives the bottom
                        // dock side-dock-sized icons and
                        // room for pinned + recents on slab.
                        // v75: dock vertically centred on
                        // the search pill centre line.
                        Box(Modifier.align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(end = if (prefs.searchButtonStyle == "separate") 68.dp else 0.dp,
                                bottom = (BOTTOM_DOCK_BOTTOM_DP -
                                    BOTTOM_PILL_BOTTOM_DP).dp),
                            contentAlignment = Alignment.Center) {
                            DockBar(dock, recents, vertical = false, prefs = prefs, allApps = apps,
                                suggestedKeys = suggestedDockKeys,
                                searchStyle = prefs.searchButtonStyle,
                                dotColour = searchDotColour,
                                onDeviceSearch = { if (onLibraryPage) onLibrarySearchExpandedChange(true) else onSearch() },
                                onGoogleSearch = onGoogleSearch,
                                maxExtentDp = LocalConfiguration.current.screenWidthDp -
                                    bottomSearchReserveDp(prefs.searchButtonStyle),
                                onAddDock = onCustomiseDock,
                                onMoveDockApp = { app, delta -> prefs.moveDockApp(app, delta, dock) },
                                onIconDrop = { a, src, pg, c, m -> handleIconDrop(a, src, pg, c, m) }) { onLongPressApp(it) }
                        }
                        if (prefs.searchButtonStyle == "separate" &&
                            !onLibraryPage && !pageEdit && !searchOverlayOpen) Box(Modifier.align(Alignment.BottomEnd)) {
                            SearchDots(vertical = true, dotColour = searchDotColour, providerId = prefs.searchProvider, prefs = prefs, onDeviceSearch = onSearch, onGoogleSearch = onGoogleSearch)
                        }
                       }
                      }
                    }
                }
            }
        }
        if (sideDock && !searchOverlayOpen) { // v63: NO dock while a search bar is active
            // Side rail overlaid on the dock edge; dock centred vertically,
            // search dots in the bottom corner.
            key("sideRail") {
            val railImeDp = 0.dp
            Box(Modifier.fillMaxHeight().width(92.dp).zIndex(10f)
                .padding(bottom = railImeDp)
                .align(if (dockRight) Alignment.CenterEnd else Alignment.CenterStart)) {
                // v7 rail spacing (Barnabas: island->dock gap too big,
                // dock->search gap too little): dock biased up towards the
                // island, with a larger reserve above the search pill.
                // Reserve is FIXED (no layout change when the island
                // expands — that relayout made the dock flicker/vanish in
                // v6); the island card overlays empty rail space instead.
                // v8: dock-search gap middle ground (v6 too little, v7 too
                // far): bottomReserve 128. Island expanded: dock ANIMATES
                // down + slightly shrinks to clear the island card (the
                // method Barnabas liked), returning on collapse — no overlap.
                val topReserve = 72
                // v138: tabletop reserve grows by the
                // Flex lower half so dock + search stay
                // in the upper usable half.
                val bottomReserve = sideSearchReserveDp(prefs.searchButtonStyle) +
                    flexBottomDp.toInt()
                // v24: expanded capsule stops before the rail,
                // so the dock no longer shifts/shrinks for it.
                val islandShift = 0.dp
                val dockScale = 1f
                // v121: transient drag bias. The dock
                // follows the finger from this state;
                // prefs (and the disk write) commit
                // once, snapped, on release.
                var dockDragBias by remember {
                    mutableStateOf<Float?>(null) }
                val railConfig = LocalConfiguration.current
                val railDensity = LocalDensity.current
                val effectiveDockBias =
                    sideDockBiasForSurface(dockDragBias
                        ?: prefs.sideDockBias,
                        railConfig.screenHeightDp)
              AnimatedVisibility(
                visible = !librarySearchExpanded,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(180)),
                modifier = Modifier.fillMaxSize()) {
               Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxSize()
                    .padding(top = topReserve.dp + islandShift, bottom = bottomReserve.dp),
                    contentAlignment = BiasAlignment(0f,
                        effectiveDockBias)) {
                    Box(Modifier.scale(dockScale)
                        // v123: record the measured dock
                        // centre/height/bias so the
                        // taskbar trigger handle sits
                        // exactly in the middle of the
                        // dock over other apps. Skipped
                        // mid-drag (transient bias); the
                        // release commit re-records.
                        .onGloballyPositioned { coords ->
                            if (dockDragBias == null) {
                                val centreDp = with(
                                    railDensity) {
                                    (coords.positionInRoot().y +
                                        coords.size.height /
                                        2f).toDp().value }
                                val heightDp = with(
                                    railDensity) {
                                    coords.size.height
                                        .toDp().value }
                                prefs.recordDockCentre(
                                    centreDp, heightDp,
                                    effectiveDockBias,
                                    railConfig
                                        .screenWidthDp,
                                    railConfig
                                        .screenHeightDp)
                            }
                        }) {
                        DockBar(dock, recents, vertical = true, prefs = prefs, allApps = apps,
                            suggestedKeys = suggestedDockKeys,
                            searchStyle = prefs.searchButtonStyle,
                            dotColour = searchDotColour,
                            onDeviceSearch = { if (onLibraryPage) onLibrarySearchExpandedChange(true) else onSearch() },
                            onGoogleSearch = onGoogleSearch,
                            maxExtentDp = LocalConfiguration.current.screenHeightDp - topReserve - bottomReserve,
                            onAddDock = onCustomiseDock,
                            onMoveDockApp = { app, delta -> prefs.moveDockApp(app, delta, dock) },
                            onIconDrop = { a, src, pg, c, m -> handleIconDrop(a, src, pg, c, m) }) { onLongPressApp(it) }
                    }
                }
                if (prefs.searchButtonStyle == "separate" &&
                    !onLibraryPage && !pageEdit && !searchOverlayOpen) Box(Modifier.align(Alignment.BottomCenter).padding(bottom = (14f + flexBottomDp).dp)) {
                    SearchDots(vertical = true, dotColour = searchDotColour, providerId = prefs.searchProvider, prefs = prefs, onDeviceSearch = onSearch, onGoogleSearch = onGoogleSearch)
                }
                // v121: drag the side dock up/down in
                // page edit. v119 keyed pointerInput
                // on the bias itself, so every drag
                // event restarted the detector and
                // the handle stuttered through the
                // dock icons; it also aligned the
                // handle in the full-height box while
                // the dock sits in the padded rail,
                // so handle and dock travelled at
                // different rates. Now: one stable
                // detector, root-accumulated travel
                // from the drag-start bias, handle
                // in the same padded geometry as the
                // dock (centred on it exactly), dock
                // follows the finger continuously,
                // snap + commit on release.
                if (pageEdit) Box(Modifier.fillMaxSize()
                    .padding(top = topReserve.dp,
                        bottom = bottomReserve.dp)
                    .zIndex(20f)
                    .pointerInput(Unit) {
                        var startBias = 0f
                        var travelPx = 0f
                        detectVerticalDragGestures(
                            onDragStart = {
                                startBias =
                                    effectiveDockBias
                                travelPx = 0f
                                dockDragBias = startBias },
                            onDragEnd = {
                                dockDragBias?.let {
                                    prefs.updateSideDockBias(
                                        sideDockBiasSnap(it)) }
                                dockDragBias = null },
                            onDragCancel = {
                                dockDragBias = null }
                        ) { change, dragAmount ->
                            change.consume()
                            travelPx += dragAmount
                            dockDragBias =
                                sideDockBiasForSurface(
                                    sideDockBiasFromDrag(
                                        startBias, travelPx,
                                        size.height.toFloat()),
                                    size.height)
                        }
                    },
                    contentAlignment = BiasAlignment(0f,
                        effectiveDockBias)) {
                    Box(Modifier.width(44.dp)
                        .height(64.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(LocalDuoTheme.current.accent
                            .copy(alpha = .85f))
                        .border(1.5.dp, LocalDuoTheme.current.onAccent,
                            RoundedCornerShape(22.dp)),
                        contentAlignment =
                            Alignment.Center) {
                        DuoGlyph("dock",
                            LocalDuoTheme.current.onAccent, 20.dp) }
                }
               }
              }
            }
            }
        }
        // v10: on the Library page the dock search icon itself morphs into
        // the library search bar, overlaying the tiles (z above dock).
        // v64: no search pill over Library edit mode (the
        // edit toolbar owns the bottom band, like page edit).
        // v72 (Barney: search buttons jump between home
        // and Library): collapsed pill anchored to the
        // bottom dock's actual height — the same centre
        // home SearchDots use — instead of a fixed pad
        // that only matched full-size dock icons.
        // v74: vertical pill everywhere, bottom pad 14
        // and side pad matching home (8 bottom dock,
        // 19 side rail) — identical anchor home/Library.
        val pillBottomPadDp = if (sideDock) SIDE_PILL_BOTTOM_DP else BOTTOM_PILL_BOTTOM_DP
        if (onLibraryPage && !searchOverlayOpen &&
            (prefs.searchButtonStyle == "separate" ||
                librarySearchExpanded) &&
            !LibraryUiState.editing) FusedLibrarySearch(
            dotColour = searchDotColour,
            providerId = prefs.searchProvider,
            prefs = prefs,
            expanded = librarySearchExpanded, query = libraryQuery,
            verticalPill = true, dockOnRight = dockRight,
            collapsedSidePadDp = if (sideDock) 19f else 8f,
            collapsedBottomPadDp = pillBottomPadDp,
            onExpandedChange = { onLibrarySearchExpandedChange(it) },
            onQueryChange = onLibraryQueryChange,
            onGoogleSearch = onGoogleSearch,
            modifier = Modifier.fillMaxSize().zIndex(15f))
} }
