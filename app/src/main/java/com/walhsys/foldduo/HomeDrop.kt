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


/** v215 (Addendum T, as amended 26 Dec 17:02): the
 *  drop TAIL decision — what happens when a drop hit
 *  neither the dock nor a grid. Pure, one decision
 *  path for every orientation and layout style:
 *
 *  - an edge drop towards an EXISTING adjacent page
 *    goes there (settled behaviour);
 *  - a drop on the EMPTY trailing half of the last
 *    book spread (book mode only) opens a NEW page;
 *  - an edge drop past the LAST page opens a NEW
 *    page — the icon does not fit the existing pages
 *    in that direction (the widgets' won't-fit rule,
 *    universal across orientations and styles);
 *  - anything else cancels.
 *
 *  [canAddPage] is the widgets' own cap (the 8-page
 *  maximum): at the cap the drop cancels, exactly as
 *  a full page does. */
enum class DropTail { ADJACENT, NEW_PAGE, CANCEL }

fun dropTailDecision(edgeDir: Int, fromPage: Int,
                     pageCount: Int, emptySpread: Boolean,
                     canAddPage: Boolean): DropTail = when {
    emptySpread && canAddPage -> DropTail.NEW_PAGE
    edgeDir > 0 && fromPage < pageCount - 1 ->
        DropTail.ADJACENT
    edgeDir < 0 && fromPage > 0 -> DropTail.ADJACENT
    edgeDir > 0 && fromPage >= pageCount - 1 &&
        canAddPage -> DropTail.NEW_PAGE
    else -> DropTail.CANCEL
}

/** v215 (Addendum T): is this point on the empty
 *  trailing half of the last book spread? True only
 *  in book mode with an odd page count (>= 3), when
 *  exactly one grid — the last page's — is laid out
 *  and the point sits horizontally beyond it, within
 *  its vertical span. Pure geometry over the
 *  registered grid. */
fun dropOnEmptySpread(bookMode: Boolean,
                      pageCount: Int,
                      grids: Collection<DropZones.GridGeom>,
                      center: Offset): Boolean {
    if (!bookMode || pageCount < 3 ||
        pageCount % 2 == 0 || grids.size != 1)
        return false
    val g = grids.first()
    if (g.page != pageCount - 1) return false
    val right = g.left + g.cellW * g.columns
    val beyond = center.x > right ||
        center.x < g.left
    val bottom = g.top + g.cellH * g.rows
    val inSpan = center.y >= g.top - g.cellH * 0.35f &&
        center.y <= bottom + g.cellH * 0.35f
    return beyond && inSpan
}

// v38.1: extracted from HomeScreen (VerifyError: method
// too large / 306 registers). Behaviour unchanged.
fun handleHomeIconDrop(prefs: Prefs, apps: List<AppEntry>,
                   pinnedDock: List<AppEntry>, context: Context,
                   dropDensity: androidx.compose.ui.unit.Density, dropScreenWidthDp: Int,
                   currentUserPage: () -> Int,
                   goToUserPage: (Int) -> Unit,
                   app: AppEntry, source: DragSource, sourcePage: Int,
                   center: Offset, movedPx: Float): DropResult {
    if (movedPx < 28f) return DropResult.Menu
    val key = appKey(app)
    val dockKeysNow = pinnedDock.map { appKey(it) }
    fun toast(msg: String) = Toast.makeText(context, tr(msg), Toast.LENGTH_SHORT).show()
    fun openFolder(id: String) { FolderUi.openId = id }
    // Remove the dragged item from wherever it lived (after it has
    // been absorbed into a folder).
    fun detachDragged(shrinkDock: Boolean) {
        if (source == DragSource.Page) prefs.unpinKey(key)
        if (source == DragSource.Dock) {
            if (shrinkDock) prefs.removeKeyFromDockShrink(key, dockKeysNow)
            else prefs.updateDockKeys((prefs.dockKeys ?: dockKeysNow) - key)
        }
    }
    val inDock = DropZones.inDock(center)
    if (inDock) {
        // v21: dragged out of a dock folder and dropped back onto
        // that same folder = it stays in the folder.
        val originId = IconDragGhost.originFolderId
        if (originId != null) {
            val originCenter = DropZones.dockCenters
                .firstOrNull { it.first == folderKey(originId) }?.second
            if (originCenter != null &&
                (originCenter - center).getDistance() <
                    with(dropDensity) { 46.dp.toPx() }) {
                openFolder(originId)
                return DropResult.KeptInFolder
            }
        }
        // v15 FOLDERS on the dock: dropping ONTO a dock icon (near
        // its centre) creates/adds to a folder; dropping between
        // icons reorders/adds as before.
        val folderThresholdPx = with(dropDensity) { 30.dp.toPx() }
        val target = DropZones.dockCenters
            .filter { (k, _) -> k != key && k in dockKeysNow }
            .minByOrNull { (_, c) -> (c - center).getDistance() }
            ?.takeIf { (_, c) -> (c - center).getDistance() < folderThresholdPx }
        if (target != null) {
            val targetKey = target.first
            val targetFolder = prefs.folderForKey(targetKey)
            when {
                targetFolder != null -> {
                    prefs.addKeysToFolder(targetFolder.id, listOf(key))
                    detachDragged(shrinkDock = source == DragSource.Dock)
                    openFolder(targetFolder.id)
                }
                isFolderKey(key) -> {
                    val dragged = prefs.folderForKey(key)
                    if (dragged != null) {
                        prefs.addKeysToFolder(dragged.id, listOf(targetKey))
                        prefs.replaceDockKey(targetKey, key, dockKeysNow)
                        detachDragged(shrinkDock = false)
                        openFolder(dragged.id)
                    }
                }
                else -> {
                    val folder = prefs.createFolder(listOf(targetKey, key),
                        defaultFolderName(prefs, apps, targetKey, key))
                    prefs.replaceDockKey(targetKey, folderKey(folder.id), dockKeysNow)
                    detachDragged(shrinkDock = source == DragSource.Dock)
                    openFolder(folder.id)
                }
            }
            return DropResult.Placed
        }
        return when (source) {
            DragSource.Dock -> {
                if (key in dockKeysNow) {
                    val centers = DropZones.dockCenters
                        .filter { (k, _) -> k in dockKeysNow && k != key }
                    val along = if (DropZones.dockVertical) center.y else center.x
                    val targetIdx = centers.count { (_, c) ->
                        (if (DropZones.dockVertical) c.y else c.x) < along }
                        .coerceIn(0, dockKeysNow.lastIndex.coerceAtLeast(0))
                    val fromIdx = dockKeysNow.indexOf(key)
                    if (fromIdx >= 0 && targetIdx != fromIdx) {
                        val keys = dockKeysNow.toMutableList()
                        keys.removeAt(fromIdx); keys.add(targetIdx, key)
                        prefs.updateDockKeys(keys)
                    }
                    DropResult.Placed
                } else if (prefs.addToDockAt(app, pinnedDock,
                    DropZones.hoverDockIndex ?: pinnedDock.size)) DropResult.Placed
                else { toast("Dock is full (5) — remove one first."); DropResult.Cancelled }
            }
            DragSource.Page, DragSource.Library -> {
                if (prefs.addToDockAt(app, pinnedDock,
                    DropZones.hoverDockIndex ?: pinnedDock.size)) {
                    if (source == DragSource.Page) prefs.unpinKey(key)
                    DropResult.Placed
                } else { toast("Dock is full (5) — remove one first."); DropResult.Cancelled }
            }
        }
    }
    val gridHit = DropZones.gridAt(center)
    if (gridHit != null) {
        val (geom, cell) = gridHit
        // v15 FOLDERS on pages: dropping near the CENTRE of an
        // occupied cell creates/adds to a folder; dropping near a
        // cell edge keeps the v14 swap behaviour.
        val cellCenter = Offset(
            geom.left + (cell.first + 0.5f) * geom.cellW,
            geom.top + (cell.second + 0.5f) * geom.cellH)
        val nearCentre = folderCentreDrop(
            (center.x - cellCenter.x) / geom.cellW,
            (center.y - cellCenter.y) / geom.cellH)
        val occupantAny = prefs.occupantKey(
            geom.page, cell.first, cell.second, geom.columns, geom.rows, key)
        // v21: dropping anywhere on its own folder's cell keeps
        // the app in that folder (not just near the centre).
        val originId = IconDragGhost.originFolderId
        if (originId != null && occupantAny == folderKey(originId)) {
            openFolder(originId)
            if (geom.page != currentUserPage() &&
                geom.page !in DropZones.visiblePages) goToUserPage(geom.page)
            return DropResult.KeptInFolder
        }
        val occupant = if (nearCentre) occupantAny else null
        if (occupant != null) {
            val occupantFolder = prefs.folderForKey(occupant)
            when {
                occupantFolder != null -> {
                    prefs.addKeysToFolder(occupantFolder.id, listOf(key))
                    detachDragged(shrinkDock = source == DragSource.Dock)
                    openFolder(occupantFolder.id)
                }
                isFolderKey(key) -> {
                    val dragged = prefs.folderForKey(key)
                    if (dragged != null) {
                        prefs.addKeysToFolder(dragged.id, listOf(occupant))
                        prefs.unpinKey(occupant)
                        prefs.placePinnedKey(key, geom.page, cell.first,
                            cell.second, geom.columns, geom.rows)
                        if (source == DragSource.Dock)
                            prefs.removeKeyFromDockShrink(key, dockKeysNow)
                        openFolder(dragged.id)
                    }
                }
                else -> {
                    val folder = prefs.createFolder(listOf(occupant, key),
                        defaultFolderName(prefs, apps, occupant, key))
                    prefs.unpinKey(occupant)
                    detachDragged(shrinkDock = source == DragSource.Dock)
                    prefs.placePinnedKey(folderKey(folder.id), geom.page,
                        cell.first, cell.second, geom.columns, geom.rows)
                    openFolder(folder.id)
                }
            }
            if (geom.page != currentUserPage() &&
                geom.page !in DropZones.visiblePages) goToUserPage(geom.page)
            return DropResult.Placed
        }
        val placed = prefs.placePinnedKey(key, geom.page, cell.first,
            cell.second, geom.columns, geom.rows)
        if (!placed) { toast("That page is full."); return DropResult.Cancelled }
        if (source == DragSource.Dock)
            prefs.removeKeyFromDockShrink(key, dockKeysNow)
        if (geom.page != currentUserPage() &&
                geom.page !in DropZones.visiblePages) goToUserPage(geom.page)
        return DropResult.Placed
    }
    // Screen-edge drop: adjacent page, first free cell.
    // v215 (Addendum T): the tail is ONE decision
    // (dropTailDecision) — adjacent page, new page
    // (empty book spread / won't-fit past the last
    // page), or cancel.
    val widthPx = with(dropDensity) { dropScreenWidthDp.dp.toPx() }
    val edgePx = with(dropDensity) { 30.dp.toPx() }
    val fromPage = if (sourcePage >= 0) sourcePage else currentUserPage()
    val edgeDir = when {
        center.x > widthPx - edgePx -> 1
        center.x < edgePx -> -1
        else -> 0
    }
    val emptySpread = dropOnEmptySpread(prefs.bookMode,
        prefs.userPageCount, DropZones.grids.values, center)
    fun placeOnPage(page: Int) {
        when {
            prefs.pinnedApps.any { it.key == key } ->
                prefs.movePinnedToPageEnd(app, page)
            source == DragSource.Dock -> {
                prefs.removeKeyFromDockShrink(key, dockKeysNow)
                prefs.pinKey(key, page)
            }
            else -> prefs.pinKey(key, page)
        }
    }
    return when (dropTailDecision(edgeDir, fromPage,
        prefs.userPageCount, emptySpread,
        canAddPage = prefs.userPageCount < 8)) {
        DropTail.ADJACENT -> {
            val adjacent = fromPage + edgeDir
            placeOnPage(adjacent)
            if (adjacent !in DropZones.visiblePages)
                goToUserPage(adjacent)
            DropResult.Placed
        }
        DropTail.NEW_PAGE -> {
            val np = prefs.overflowPage()
            if (np == null) DropResult.Cancelled
            else {
                placeOnPage(np)
                goToUserPage(np)
                DropResult.Placed
            }
        }
        DropTail.CANCEL -> DropResult.Cancelled
    }
}
