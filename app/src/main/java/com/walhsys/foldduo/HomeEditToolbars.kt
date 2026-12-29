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


// v38.1: page-edit toolbars extracted from HomeScreen.
@Composable
fun HomeEditToolbars(prefs: Prefs,
                     layoutSystem: HomeLayoutSystem,
                     visible: Boolean,
                     sideDock: Boolean, dockRight: Boolean,
                     dockInsetDp: Float = 10f,
                     currentUserPage: Int,
                     editPage: Int = currentUserPage,
                     visibleLogical: () -> List<Int>,
                     onAddApps: () -> Unit,
                     onAddWidget: (Int) -> Unit,
                     onDone: () -> Unit,
                     onSettings: (String?) -> Unit,
                     onCustomiseDock: () -> Unit,
                     onAddPage: () -> Unit,
                     onRemovePage: () -> Unit) {
    // v14 page-edit frame toolbars: Settings / Add / Widget / Done in
    // the top band, page management + Auto arrange in the bottom band —
    // both OUTSIDE the shrunken page frame, never overlaying icons.
    // v20: bars hide while a folder is open (folder title/dissolve
    // overlapped them in Barney's screenshot); closing the folder
    // returns to editing. Icon buttons, no page number, no Hidden
    // apps (that moved to the App Library) — bottom bar is one row.
    // v37 (Barney): edit toolbars APPEAR on screen — fade
    // only, no sliding in from the top.
    // v61 (Barney): in landscape the side dock spans
    // the toolbar bands, so both bars (and the grid
    // panel) end with the same clear gap before the
    // dock as the page frame (136dp from the edge);
    // Done/Settings can never sit under the dock.
    // Portrait: dock sits between the bands, inset
    // stays 10dp so the bars are not squashed.
    val barStart = if (sideDock && !dockRight) dockInsetDp.dp else 10.dp
    val barEnd = if (sideDock && dockRight) dockInsetDp.dp else 10.dp
    // v69 (Barney slab screenshot): on narrow/slab
    // widths 4x56dp buttons + the Settings pill exceed
    // the bar and the pill label wrapped ("Setting/s").
    // Compact buttons/pill under 410dp of bar width;
    // fold inner/landscape keeps the roomy size.
    val barWidthDp = LocalConfiguration.current.screenWidthDp -
        (if (sideDock && !dockRight) dockInsetDp else 10f) -
        (if (sideDock && dockRight) dockInsetDp else 10f)
    val compactBar = barWidthDp < 410f
    // v103 (Dávid slab): 5 buttons + Settings pill
    // clipped ("Settin...") at 47dp on narrow slab —
    // tier down so everything fits one line.
    val editBtnDp = when {
        barWidthDp < 380f -> 42f
        compactBar -> 47f
        else -> 56f }
    var gridPanelOpen by remember { mutableStateOf(false) }
    // v78 (Barney): Taskbar quick toggle in page edit,
    // synced with Settings (same pref + service),
    // showcase on first enable.
    val editContext = LocalContext.current
    var taskbarShowcase by remember { mutableStateOf(false) }
    if (taskbarShowcase) TaskbarShowcaseDialog(
        effectiveDockPosition(editContext,
            prefs.dockPosition)) {
        taskbarShowcase = false
        prefs.markTaskbarShowcaseSeen() }
    LaunchedEffect(visible) { if (!visible) gridPanelOpen = false }
    AnimatedVisibility(visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150)), modifier = Modifier.zIndex(18f)) {
        // v49 (Barney video): this toolbar layer is a
        // SIBLING of the home root Box, not a child of it,
        // so it does NOT inherit the root's status/nav
        // padding. v48 removed the padding here on that
        // wrong assumption and the top bar slid under the
        // status bar while the bottom bar sat on the nav
        // gesture area. Apply both insets once, here, so
        // the bars are fully in bounds on every device.
        Box(Modifier.fillMaxSize()
            .statusBarsPadding().navigationBarsPadding()) {
            Surface(shape = RoundedCornerShape(28.dp), color = LocalDuoTheme.current.sheet,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(top = 10.dp, start = barStart, end = barEnd)
                    .border(1.dp, LocalDuoTheme.current.border, RoundedCornerShape(28.dp))
                    .frostedGlass(LocalDuoTheme.current, 28f)) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().height(64.dp)
                        .background(bookGradient(LocalDuoTheme.current))
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    EditIconButton("apps", "Apps", widthDp = editBtnDp) { onAddApps() }
                    EditIconButton("widget", "Widget", widthDp = editBtnDp) {
                        // v202 Item U: the edit context
                        // (editPage) is the target —
                        // the Widgets page while it is
                        // being edited, the current
                        // user page otherwise. (Same
                        // rule as before, now via the
                        // shared context definition.)
                        onAddWidget(
                            if (editPage == -2) -2
                            else currentUserPage) }
                    EditIconButton("arrange", "Arrange", widthDp = editBtnDp) {
                        // v202 Item U (audit D4):
                        // Arrange acts on the page
                        // being edited — the Widgets
                        // page included — never on a
                        // stale user page.
                        val geom = DropZones.grids[editPage]
                        prefs.autoArrange(editPage,
                            geom?.columns ?: 4, geom?.rows ?: 5) }
                    Spacer(Modifier.weight(1f))
                    Surface(shape = RoundedCornerShape(50), color = Color.Transparent,
                        modifier = Modifier.clickable { onDone() }
                            .a11yMergedButton(
                                tr("Done editing")) {
                                onDone() }) {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.background(accentGradient(LocalDuoTheme.current))
                                .padding(horizontal =
                                    if (compactBar) 11.dp
                                    else 16.dp, vertical = 9.dp)) {
                            DuoGlyph("check", Color.White,
                                if (compactBar) 14.dp else 16.dp)
                            val doneLabel = tr("Done")
                            Text(doneLabel, color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1, softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                fontSize =
                                    editPillFontSp(doneLabel).sp)
                        }
                    }
                }
            }
            if (gridPanelOpen) {
                Surface(shape = RoundedCornerShape(28.dp),
                    color = LocalDuoTheme.current.sheet,
                    shadowElevation = 12.dp,
                    modifier = Modifier.align(Alignment.BottomCenter)
                        .padding(bottom = if (sideDock) 90.dp else 184.dp,
                            start = barStart, end = barEnd)
                        .widthIn(max = 420.dp).fillMaxWidth()
                        .border(1.dp, LocalDuoTheme.current.border,
                            RoundedCornerShape(28.dp))
                        .frostedGlass(LocalDuoTheme.current, 28f)) {
                    Column(Modifier.background(
                            bookGradient(LocalDuoTheme.current))
                        .padding(horizontal = 18.dp, vertical = 8.dp)) {
                        GridSizeControls(prefs, layoutSystem)
                        Text(tr("Adjusts the layout on screen now; icons reflow live behind this panel."),
                            color = LocalDuoTheme.current.onSheet
                                .copy(alpha = .68f), fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 8.dp))
                    }
                }
            }
            Surface(shape = RoundedCornerShape(28.dp), color = LocalDuoTheme.current.sheet,
                shadowElevation = 12.dp,
                modifier = Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = if (sideDock) 14.dp else 108.dp,
                        start = barStart, end = barEnd)
                    .border(1.dp, LocalDuoTheme.current.border, RoundedCornerShape(28.dp))
                    .frostedGlass(LocalDuoTheme.current, 28f)) {
                // v22: Settings pushed to the dock side, like
                // Done on the top bar (Barney).
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth().height(64.dp)
                        .background(bookGradient(LocalDuoTheme.current))
                        .padding(horizontal = 6.dp, vertical = 3.dp)) {
                    if (!dockRight) {
                        EditSettingsPill(compact = compactBar) {
                            onDone(); onSettings(null) }
                        Spacer(Modifier.weight(1f))
                    }
                    // v202 Item U: Add/Remove page are
                    // user-page management — while the
                    // Widgets page is the edit context
                    // they are DISABLED, never silently
                    // aimed at a user page behind the
                    // user's back.
                    EditIconButton("pagePlus", "Add page",
                        enabled = editPage >= 0 &&
                            prefs.userPageCount < 8,
                        widthDp = editBtnDp) { onAddPage() }
                    EditIconButton("pageMinus", "Remove",
                        enabled = editPage >= 0 &&
                            prefs.userPageCount > 1, danger = true,
                        description = "Remove page",
                        widthDp = editBtnDp) { onRemovePage() }
                    EditIconButton("layout", "Grid",
                        selected = gridPanelOpen,
                        description = "Grid size",
                        widthDp = editBtnDp) {
                        gridPanelOpen = !gridPanelOpen }
                    EditIconButton("dock", "Dock", widthDp = editBtnDp) { onCustomiseDock() }
                    EditIconButton("dock", "Taskbar",
                        selected = prefs.taskbarEnabled,
                        widthDp = editBtnDp) {
                        val on = !prefs.taskbarEnabled
                        Haptics.toggle()
                        prefs.updateTaskbarEnabled(on)
                        if (on && !prefs.taskbarShowcaseSeen)
                            taskbarShowcase = true
                        if (on) {
                            if (android.provider.Settings
                                    .canDrawOverlays(editContext))
                                TaskbarOverlayService
                                    .start(editContext)
                            else {
                                val i = Intent(
                                    android.provider.Settings
                                        .ACTION_MANAGE_OVERLAY_PERMISSION,
                                    Uri.parse("package:" +
                                        editContext.packageName))
                                i.addFlags(
                                    Intent.FLAG_ACTIVITY_NEW_TASK)
                                try { editContext
                                    .startActivity(i) }
                                catch (e: Exception) { }
                            }
                        } else TaskbarOverlayService
                            .stop(editContext)
                    }
                    if (dockRight) {
                        Spacer(Modifier.weight(1f))
                        EditSettingsPill(compact = compactBar) {
                            onDone(); onSettings(null) }
                    }
                }
            }
        }
    }
}

/** v46 (Barney): flexible grid size — column/row sliders,
 *  not presets. Shared by Settings (canonical layout) and
 *  page edit (whichever layout system is on screen).
 *  Changes apply and persist immediately. */
@Composable
fun GridSizeControls(prefs: Prefs, system: HomeLayoutSystem) {
    val (cols, rows) = canonicalGrid(prefs.gridSizeFor(system))
    val theme = LocalDuoTheme.current
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Home grid size"), color = theme.onSheet,
                fontSize = 16.sp, modifier = Modifier.weight(1f))
            Text(tr("$cols × $rows"), color = theme.onSheet,
                fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        GridPreview(cols, rows)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Columns"), color = theme.onSheet.copy(alpha = .8f),
                fontSize = 13.sp, modifier = Modifier.width(64.dp))
            DuoSlider(value = cols.toFloat(),
                onValueChange = { v ->
                    val c = v.toInt().coerceIn(3, 10)
                    if (c != cols) {
                        Haptics.toggle()
                        prefs.updateGridSizeFor(system, "${c}x$rows") } },
                valueRange = 3f..10f, steps = 6,
                modifier = Modifier.weight(1f)
                    .semantics { contentDescription =
                        tr("Grid columns") + ", $cols" })
            Text(tr("$cols"), color = theme.onSheet, fontSize = 14.sp,
                modifier = Modifier.width(24.dp),
                textAlign = TextAlign.End)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Rows"), color = theme.onSheet.copy(alpha = .8f),
                fontSize = 13.sp, modifier = Modifier.width(64.dp))
            DuoSlider(value = rows.toFloat(),
                onValueChange = { v ->
                    val r = v.toInt().coerceIn(3, 9)
                    if (r != rows) {
                        Haptics.toggle()
                        prefs.updateGridSizeFor(system, "${cols}x$r") } },
                valueRange = 3f..9f, steps = 5,
                modifier = Modifier.weight(1f)
                    .semantics { contentDescription =
                        tr("Grid rows") + ", $rows" })
            Text(tr("$rows"), color = theme.onSheet, fontSize = 14.sp,
                modifier = Modifier.width(24.dp),
                textAlign = TextAlign.End)
        }
        // v137 preview: shrinking rescale is
        // snapshot-backed, undoable in Your data.
        Text(tr("Smaller grid moves apps and widgets to free cells. A snapshot is saved first — undo in Settings › Intent Engine › Your data."),
            color = theme.onSheet.copy(alpha = .65f),
            fontSize = 12.sp, lineHeight = 16.sp,
            modifier = Modifier.padding(top = 6.dp))
    }
}
