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


// v38.1: widget pick -> bind -> configure flow extracted
// from HomeScreen (VerifyError: method too large).
class HomeWidgetFlow {
    var pickerPage by mutableStateOf<Int?>(null)
    var startAddWidgetOwn: (Int) -> Unit = {}
    var pickWidgetProvider: (AppWidgetProviderInfo) -> Unit = {}
    var startAddWidget: (Int) -> Unit = {}
}

@Composable
fun rememberHomeWidgetFlow(prefs: Prefs, widgetHost: AppWidgetHost,
                           currentUserPage: () -> Int,
                           goToUserPage: (Int) -> Unit): HomeWidgetFlow {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val flow = remember { HomeWidgetFlow() }
    // v6 widgets never appeared and failed silently. Causes addressed:
    //  * pending id/page were in-memory only: Samsung's picker/bind screens
    //    (and fold posture changes) can recreate the launcher, wiping them
    //    -> now persisted in Prefs.
    //  * Samsung's picker returns the chosen id in the result Intent; we
    //    ignored it and trusted our allocated id -> now read it back.
    //  * every failure path cancelled silently -> now a visible toast with
    //    the stage that failed, plus Logcat under tag Boo(k).
    fun widgetToast(msg: String) {
        Log.w("Boo(k)", "widget: $msg")
        Toast.makeText(context, tr(msg), Toast.LENGTH_LONG).show()
    }
    fun cancelPendingWidget(reason: String? = null) {
        val id = prefs.pendingWidgetId
        if (id >= 0) try { widgetHost.deleteAppWidgetId(id) } catch (e: Exception) { }
        prefs.clearPendingWidget()
        if (reason != null) widgetToast(reason)
    }
    fun commitPendingWidget() {
        val id = prefs.pendingWidgetId
        if (id < 0) { widgetToast("Widget lost before it could be placed — try adding it again."); return }
        val page = if (prefs.pendingWidgetPage == -2) -2
                   else prefs.pendingWidgetPage.coerceIn(0, prefs.userPageCount - 1)
        if (prefs.placedWidgets.none { it.widgetId == id }) {
            // v47: provider's own target size (was always
            // 4x2); ensurePlaced clamps/overflows to a new
            // page if this page has no room below the clock.
            val info = try {
                AppWidgetManager.getInstance(context)
                    .getAppWidgetInfo(id) } catch (e: Exception) { null }
            // v117 (partner Brave widget squashed/
            // cropped, tiny icons): target cells are
            // ~70dp cells, but placement used them raw
            // on every grid and shrank to whatever fit
            // the current page (Brave 4x1 landed 2 wide
            // and rendered its compact icon row). Now:
            // target span density-scaled by the real
            // estimated cell size (same pageMetrics the
            // grid draws with), provider dp minimums
            // divided by that cell size, and placement
            // options floored at 75% of target width
            // (widgetPlacementSizes) — overflow to a
            // new page rather than squash.
            val (gridCols, gridRows) = canonicalGrid(
                prefs.gridSizeFor(prefs.activeLayout))
            val metrics = pageMetrics(
                configuration.screenWidthDp.toFloat(),
                configuration.screenHeightDp.toFloat(),
                gridCols, gridRows,
                showClock = true, showLabels = true)
            val (rawWc, rawWr) = info?.let {
                widgetCells(it) } ?: (4 to 2)
            val wc = densityScaledSpan(rawWc,
                metrics.cellWidthDp)
            val wr = densityScaledSpan(rawWr,
                metrics.cellHeightDp)
            val options = info?.let { wi ->
                // v118: nearest, not ceil (see
                // widgetCellsForDp).
                fun cells(dp: Int, cellDp: Float,
                          fallback: Int) =
                    if (dp > 0 && cellDp > 0f)
                        widgetCellsForDp(dp, cellDp)
                    else fallback
                widgetPlacementSizes(wc, wr,
                    minCols = cells(maxOf(
                        wi.minResizeWidth, wi.minWidth),
                        metrics.cellWidthDp, wc),
                    minRows = cells(maxOf(
                        wi.minResizeHeight, wi.minHeight),
                        metrics.cellHeightDp, wr),
                    resizeHorizontal = wi.resizeMode and
                        AppWidgetProviderInfo
                            .RESIZE_HORIZONTAL != 0,
                    resizeVertical = wi.resizeMode and
                        AppWidgetProviderInfo
                            .RESIZE_VERTICAL != 0)
            } ?: emptyList()
            prefs.addWidget(page, id, wc, wr, options)
            // v202 Item W (first render — Izzy's
            // Beats widget placed as a black box
            // with only the logo showing): tell the
            // provider the REAL footprint size NOW,
            // at placement, before the home screen
            // first draws the widget. Until this
            // push the only options the provider had
            // were the generic bind-time ones
            // (widgetOptions: provider-declared
            // defaults), so its first RemoteViews
            // were composed for the wrong box and —
            // under the old host — re-measured,
            // scaled and clipped into this one,
            // which is how the content landed
            // outside the visible region. The push
            // is also the update request: it fires
            // the provider's onAppWidgetOptions
            // Changed, so a fresh widget composes
            // for its real box from the first
            // frame. WidgetView's own pushes keep
            // the size exact afterwards.
            val placedNow = prefs.placedWidgets
                .firstOrNull { it.widgetId == id }
            if (placedNow != null) {
                val (ow, oh) = widgetPlacementOptionsDp(
                    placedNow.cols, placedNow.rows,
                    metrics.cellWidthDp,
                    metrics.cellHeightDp,
                    placedNow.scalePct)
                val placeOptions = AndroidBundle().apply {
                    putInt(AppWidgetManager
                        .OPTION_APPWIDGET_MIN_WIDTH, ow)
                    putInt(AppWidgetManager
                        .OPTION_APPWIDGET_MAX_WIDTH, ow)
                    putInt(AppWidgetManager
                        .OPTION_APPWIDGET_MIN_HEIGHT, oh)
                    putInt(AppWidgetManager
                        .OPTION_APPWIDGET_MAX_HEIGHT, oh)
                }
                try {
                    AppWidgetManager.getInstance(context)
                        .updateAppWidgetOptions(
                            id, placeOptions)
                } catch (e: Exception) {
                    Log.w("Boo(k)",
                        "widget placement size push failed", e)
                }
            }
        }
        prefs.clearPendingWidget()
        widgetToast(if (page == -2)
            tr("Widget added. Long-press it to resize or move.")
            else tr("Widget added to page") + " ${page + 1}. " +
                tr("Long-press it to resize or move."))
        goToUserPage(page)
    }
    val widgetConfigureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()) { result ->
        Log.i("Boo(k)", "widget configure result=${result.resultCode} pending=${prefs.pendingWidgetId}")
        if (result.resultCode == android.app.Activity.RESULT_OK) commitPendingWidget()
        else cancelPendingWidget("Widget setup was cancelled, so it wasn't added.")
    }
    fun configureOrCommit() {
        val id = prefs.pendingWidgetId
        val info = try { AppWidgetManager.getInstance(context).getAppWidgetInfo(id) }
                   catch (e: Exception) { null }
        val widgetInfo = info
        if (widgetInfo == null) {
            // Bound but no provider info yet (Samsung can lag): still place
            // it — WidgetView retries info lookup on recompose and shows a
            // visible placeholder with remove option if it never resolves.
            widgetToast("Widget placed, but Android hasn't returned its details yet.")
            commitPendingWidget(); return
        }
        if (info.configure != null) {
            val i = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                .setComponent(info.configure)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            try { widgetConfigureLauncher.launch(i); return }
            catch (e: Exception) { Log.w("Boo(k)", "widget configure launch failed", e) }
        }
        commitPendingWidget()
    }
    val widgetBindLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()) { result ->
        Log.i("Boo(k)", "widget bind result=${result.resultCode} pending=${prefs.pendingWidgetId}")
        if (result.resultCode == android.app.Activity.RESULT_OK) configureOrCommit()
        else cancelPendingWidget("Widget bind permission wasn't granted — tap Allow/Create on Android's prompt to add it.")
    }
    // v8 ROOT CAUSE of "Android refused to bind that widget": the bind step
    // must carry EXTRA_APPWIDGET_OPTIONS and (for profile widgets)
    // EXTRA_APPWIDGET_PROVIDER_PROFILE, and on Samsung the system picker's
    // returned id/provider combination could not complete binding. Standard
    // flow implemented in full here: allocate id -> bindAppWidgetIdIfAllowed
    // (with options) -> if not allowed, ACTION_APPWIDGET_BIND permission
    // activity for result (id + provider + profile + options) -> configure
    // activity if the provider has one -> place. Primary entry is now our
    // own picker (installedProviders) so the provider is known exactly;
    // system picker remains a fallback in the picker sheet.
    fun widgetOptions(info: AppWidgetProviderInfo): AndroidBundle = AndroidBundle().apply {
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, info.minWidth.coerceAtLeast(110))
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, maxOf(info.minWidth, 360))
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, info.minHeight.coerceAtLeast(40))
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, maxOf(info.minHeight, 320))
    }
    fun bindWidget(info: AppWidgetProviderInfo) {
        val id = prefs.pendingWidgetId
        if (id < 0) { widgetToast("Widget lost before binding — try again."); return }
        prefs.pendingWidgetProvider = info.provider.flattenToString()
        val manager = AppWidgetManager.getInstance(context)
        val options = widgetOptions(info)
        val bound = try { manager.bindAppWidgetIdIfAllowed(id, info.provider, options) }
                    catch (e: Exception) { Log.w("Boo(k)", "bindIfAllowed threw", e); false }
        Log.i("Boo(k)", "v8 bindIfAllowed=$bound id=$id provider=${info.provider}")
        if (bound) { configureOrCommit(); return }
        val i = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_OPTIONS, options)
        try { widgetBindLauncher.launch(i) }
        catch (e: Exception) { cancelPendingWidget(tr("Couldn't open Android's widget permission screen") + ": ${e.javaClass.simpleName}") }
    }
    LaunchedEffect(HomeResetRequest.counter) {
        if (HomeResetRequest.counter > 0) flow.pickerPage = null
    }
    fun startAddWidgetOwn(page: Int) { flow.pickerPage = page }
    fun pickWidgetProvider(info: AppWidgetProviderInfo) {
        val page = flow.pickerPage ?: currentUserPage()
        flow.pickerPage = null
        val id = try { widgetHost.allocateAppWidgetId() } catch (e: Exception) { -1 }
        if (id < 0) { widgetToast("Could not allocate a widget id."); return }
        prefs.setPendingWidget(id, page)
        bindWidget(info)
    }
    val widgetPickLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()) { result ->
        val returnedId = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        Log.i("Boo(k)", "widget pick result=${result.resultCode} returnedId=$returnedId pending=${prefs.pendingWidgetId}")
        if (result.resultCode != android.app.Activity.RESULT_OK) {
            cancelPendingWidget("Widget picker cancelled — nothing added.")
            return@rememberLauncherForActivityResult
        }
        // Trust the id the picker returns (Samsung may substitute its own).
        if (returnedId != AppWidgetManager.INVALID_APPWIDGET_ID && returnedId != prefs.pendingWidgetId)
            prefs.setPendingWidget(returnedId, prefs.pendingWidgetPage)
        val id = prefs.pendingWidgetId
        if (id < 0) { widgetToast("Widget picker returned no widget id — nothing added."); return@rememberLauncherForActivityResult }
        val manager = AppWidgetManager.getInstance(context)
        val info = try { manager.getAppWidgetInfo(id) } catch (e: Exception) { null }
        if (info == null) {
            widgetToast("Picked widget has no provider info yet — placing it anyway; long-press to remove if it stays blank.")
            commitPendingWidget(); return@rememberLauncherForActivityResult
        }
        bindWidget(info)
    }
    fun startAddWidget(page: Int) {
        val id = try { widgetHost.allocateAppWidgetId() } catch (e: Exception) { -1 }
        if (id < 0) { widgetToast("Could not allocate a widget id."); return }
        prefs.setPendingWidget(id, page)
        val i = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        try { widgetPickLauncher.launch(i) } catch (e: Exception) {
            cancelPendingWidget("No widget picker available on this device.")
        }
    }
    flow.startAddWidgetOwn = { page -> startAddWidgetOwn(page) }
    flow.pickWidgetProvider = { info -> pickWidgetProvider(info) }
    flow.startAddWidget = { page -> startAddWidget(page) }
    return flow
}
