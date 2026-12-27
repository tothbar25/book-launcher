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


// v38.1: home gesture detectors extracted from HomeScreen
// (VerifyError: 306 registers). Behaviour unchanged.

/** v52: tap positions in [homeEditTapOutside] are LOCAL to
 *  the status/nav-padded home box, while DropZones grid
 *  bounds are ROOT coordinates. Comparing them directly
 *  shifted every tap up by the status-bar height, so a
 *  top-row widget's Edit pill (page 2 in Barney's video)
 *  read as above/outside the grid and the tap closed page
 *  edit instead of opening widget editing. The home-page
 *  widget sat lower, still inside the shifted bounds, so
 *  it worked there. Convert to root before comparing. */
fun editTapInsideGrid(localX: Float, localY: Float,
                      rootOffsetX: Float, rootOffsetY: Float,
                      gridLeft: Float, gridTop: Float,
                      gridWidth: Float, gridHeight: Float): Boolean {
    val x = localX + rootOffsetX
    val y = localY + rootOffsetY
    return x >= gridLeft && x <= gridLeft + gridWidth &&
        y >= gridTop && y <= gridTop + gridHeight
}

@Composable
fun Modifier.homeEditTapOutside(pageEdit: Boolean, currentUserPage: Int,
                                sideDock: Boolean,
                                onExitEdit: () -> Unit): Modifier {
    val rootOffset = remember { mutableStateOf(Offset.Zero) }
    return this
// v17 tap-outside-grid closes page editing (ancestor observer,
// Initial pass, never consumes — cannot block the page).
        .onGloballyPositioned { rootOffset.value = it.positionInRoot() }
        .then(Modifier.pointerInput(pageEdit, currentUserPage, sideDock) {
    if (!pageEdit) return@pointerInput
    awaitPointerEventScope {
        while (true) {
            val down = awaitPointerEvent(PointerEventPass.Initial)
                .changes.firstOrNull { it.changedToDown() } ?: continue
            val start = down.position; val startTime = down.uptimeMillis
            var up: Offset? = null
            while (true) {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                if (ch.changedToUp() || !ch.pressed) {
                    if (ch.uptimeMillis - startTime < 350 &&
                        hypot(ch.position.x - start.x, ch.position.y - start.y) <
                            viewConfiguration.touchSlop) up = ch.position
                    break
                }
                if (hypot(ch.position.x - start.x, ch.position.y - start.y) >
                    viewConfiguration.touchSlop * 2) break
            }
            val pos = up ?: continue
            // v52: root-convert (see editTapInsideGrid) and
            // accept ANY composed page grid containing the
            // tap — currentUserPage can lag a pager swipe,
            // and book mode shows two grids; an off-screen
            // page's bounds never contain an on-screen tap.
            val root = rootOffset.value
            val inGrid = DropZones.grids.values.any { geom ->
                editTapInsideGrid(pos.x, pos.y, root.x, root.y,
                    geom.left, geom.top,
                    geom.cellW * geom.columns,
                    geom.cellH * geom.rows) }
            // v191 (audit H2): the toolbar bands are the
            // REAL edit reserves HomePages applies
            // (editTop 86dp; editBottom 92dp side dock /
            // 186dp bottom dock). The old hard-coded
            // 110dp bottom band was SHORTER than the
            // bottom-dock edit bar (spans 108–172dp), so
            // taps on Add page / Remove / Grid / Dock /
            // Taskbar ALSO fired closePageEdit() (which
            // prunes empty pages) through this
            // never-consuming observer.
            val inToolbar = pos.y < 86.dp.toPx() ||
                pos.y > size.height -
                    (if (sideDock) 92.dp else 186.dp).toPx()
            if (!inGrid && !inToolbar && !InteractionGuard.iconDragging &&
                !InteractionGuard.widgetEditing) {
                onExitEdit()
            }
        }
    }
})
}

/** v219 (S-GATES, touch-down consumers trace):
 *  the pull detector's touch-down gate decisions,
 *  extracted pure so the decision is JVM-testable.
 *  The trace convicted two gates drawn wider than
 *  the behaviour they protect: the dock exclusion
 *  covered the full 92dp rail strip (empty rail
 *  above/below the dock swallowed pulls), and the
 *  widget gate covered tap-only built-ins (the
 *  For now / Suggested shelf) that have no drag
 *  or scroll for a pull to steal. */
data class GateRectF(val left: Float, val top: Float,
                     val right: Float, val bottom: Float) {
    fun contains(x: Float, y: Float): Boolean =
        x >= left && x <= right &&
            y >= top && y <= bottom
}

enum class PullGate { EDIT, MULTI, WIDGET, ISLAND,
                      DOCK, PAGE }

/** The gate a down dies at, or null when the down
 *  is tracked. Attribution order only — every
 *  non-null result skips the down identically. */
fun pullDownGate(pageEdit: Boolean,
                 guardBusy: Boolean,
                 multiFinger: Boolean,
                 onGatedWidget: Boolean,
                 inIsland: Boolean,
                 inDock: Boolean,
                 touchedCode: Int?): PullGate? = when {
    pageEdit || guardBusy -> PullGate.EDIT
    multiFinger -> PullGate.MULTI
    onGatedWidget -> PullGate.WIDGET
    inIsland -> PullGate.ISLAND
    inDock -> PullGate.DOCK
    touchedCode == null || touchedCode < 0 ->
        PullGate.PAGE
    else -> null
}

/** (a) The dock gate hits ONLY inside the dock's
 *  actual published bounds; empty rail misses.
 *  Before the dock has ever laid out (no bounds
 *  published), the caller's strip test stands as
 *  the conservative fallback. */
fun dockGateHit(rootX: Float, rootY: Float,
                dock: GateRectF?,
                fallbackStripHit: Boolean): Boolean =
    dock?.contains(rootX, rootY) ?: fallbackStripHit

/** (b) The widget gate hits only inside a
 *  NON-exempt widget's bounds. Tap-only built-ins
 *  publish PULL-EXEMPT (the Suggested shelf);
 *  native hosted widgets stay gated (v135: they
 *  own their touches and may scroll). */
fun widgetGateHit(rootX: Float, rootY: Float,
                  bounds: Map<Int, GateRectF>,
                  exemptIds: Set<Int>): Boolean =
    bounds.any { (id, b) ->
        id !in exemptIds && b.contains(rootX, rootY) }

/** (c) Every gate maps to a GestureStats id, so a
 *  gate-skipped down is RECORDED (as BLOCKED)
 *  instead of vanishing — the class is diagnosable
 *  from the device next time. */
fun gateStatsId(gate: PullGate): String =
    "gate-" + gate.name.lowercase()

@Composable
fun Modifier.homePullGestures(prefs: Prefs, bookSpread: Boolean,
                              sideDock: Boolean, dockRight: Boolean,
                              reservedZones: PullReservedZones =
                                  PullReservedZones(),
                              bookSnapIndex: Int, pagerCurrentPage: Int,
                              hasDiscoverPage: Boolean, pageEdit: Boolean,
                              screenWidthPx: () -> Int,
                              screenHeightPx: () -> Int,
                              codeAt: (Float, Int) -> Int?,
                              onEnterEdit: () -> Unit,
                              doSwipeDown: (Float) -> Unit,
                              doSwipeUp: () -> Unit,
                              doDoubleTap: () -> Unit): Modifier {
    // v157 gesture stats hooks (opt-in aggregate).
    val gestureCtx = LocalContext.current
    val rootOffset = remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { rootOffset.value = it.positionInRoot() }
        .then(Modifier.pointerInput(
    prefs.swipeDown, prefs.swipeUp, prefs.doubleTap, prefs.editGesture,
    reservedZones, bookSpread, sideDock, dockRight,
    // v55: bookSnapIndex/pagerCurrentPage removed from keys —
    // they change DURING a page swipe, restarting this detector
    // mid-gesture and losing the moved/swiped state that cancels
    // the long-press. Neither value is read in the body.
    prefs.userPageCount, hasDiscoverPage, pageEdit,
    // v138: posture change cancels in-flight pull.
    FoldPostureState.epoch) {
    // One detector for swipe / long-press / double-tap, observing in the
    // Initial pass so children (pager, icons) still get their touches.
    // Direction lock: once movement passes touch slop, long-press is
    // cancelled; a vertical-dominant drag past the threshold fires the
    // swipe once and consumes. Horizontal drags are left to the pager.
    // v9: gestures only for touches STARTING on a user home page.
    // v8 gated on "any user page visible", so in book view a vertical
    // scroll inside the App Library half fired pull-up (drawer/Gemini).
    // Now the touched half's page decides: Library/Discover touches
    // are left entirely to their scrollable content. Never from the
    // dock surface itself either (v219 S-GATES: its published bounds,
    // not the whole rail strip — empty rail pulls again).
    val slop = viewConfiguration.touchSlop
    val swipeThreshold = 72.dp.toPx()
    val railPx = 92.dp.toPx()
    val bottomStripPx = 110.dp.toPx()
    awaitPointerEventScope {
        var lastTapUpTime = 0L
        var lastTapPos = Offset.Zero
        while (true) {
            val downEvent = awaitPointerEvent(PointerEventPass.Initial)
            val down = downEvent.changes.firstOrNull { it.changedToDown() } ?: continue
            val start = down.position
            // v219 (S-GATES a): the strip test survives
            // ONLY as the fallback for "dock bounds not
            // published yet"; the gate itself now tests
            // the dock's actual bounds (below, once the
            // root-converted start exists).
            val stripHit = if (sideDock) {
                if (dockRight) start.x > screenWidthPx() - railPx else start.x < railPx
            } else start.y > screenHeightPx() - bottomStripPx
            val touchedCode = codeAt(start.x, screenWidthPx())
            // v11: island corner touches belong to the island only.
            val islandLeft = sideDock && !dockRight
            val inIslandZone = start.y < 150.dp.toPx() &&
                if (islandLeft) start.x < 340.dp.toPx()
                else start.x > size.width - 340.dp.toPx()
            // v135 reserved zones: a second finger at
            // the start is never a pull (pinch has its
            // own detector), and a touch starting on a
            // widget belongs to the widget — scrollable
            // widgets must scroll without also firing
            // pull-up/down. Root-convert for widget
            // bounds (see editTapInsideGrid).
            val rootStart = start + rootOffset.value
            // v219 (S-GATES a/b/c): gate decisions via
            // the pure seam. (a) dock = its published
            // bounds, not the rail strip — empty rail
            // pulls again. (b) widget = non-exempt
            // bounds only — the tap-only Suggested
            // shelf is pull-exempt; native widgets
            // stay gated. (c) a skipped down RECORDS
            // its gate in GestureStats before the
            // continue (it used to record nothing).
            val dockRect = DropZones.dockBounds?.let {
                GateRectF(it.left, it.top, it.right,
                    it.bottom) }
            val inDockZone = dockGateHit(rootStart.x,
                rootStart.y, dockRect, stripHit)
            val widgetRects = DropZones.widgetBounds
                .mapValues { (_, b) -> GateRectF(b.left,
                    b.top, b.right, b.bottom) }
            val onWidget = widgetGateHit(rootStart.x,
                rootStart.y, widgetRects,
                DropZones.widgetPullExempt)
            val gate = pullDownGate(pageEdit,
                InteractionGuard.widgetEditing ||
                    InteractionGuard.widgetResizing ||
                    InteractionGuard.iconDragging,
                downEvent.changes.count {
                    it.pressed } > 1,
                onWidget, inIslandZone, inDockZone,
                touchedCode)
            if (gate != null) {
                GestureStats.record(gestureCtx,
                    gateStatsId(gate),
                    GestureOutcome.BLOCKED)
                continue
            }
            val id = down.id
            val startTime = down.uptimeMillis
            var lastEventTime = startTime
            var moved = false
            var longPressed = false
            var swiped = false
            var pullBlocked = false
            var cancelled = false
            var upTime = 0L
            var upPos = start
            while (true) {
                val ev = if (!moved && !longPressed) {
                    val remaining = (620L - (lastEventTime - startTime)).coerceAtLeast(1L)
                    withTimeoutOrNull(remaining) { awaitPointerEvent(PointerEventPass.Initial) }
                } else awaitPointerEvent(PointerEventPass.Initial)
                if (ev == null) { longPressed = true
                    // v15: re-check the gate at fire time — this
                    // same press may have just become a widget
                    // edit (450ms) or icon pickup.
                    if (editGestureLongPressEnabled(prefs.editGesture) &&
                        !InteractionGuard.widgetEditing &&
                        !InteractionGuard.iconDragging &&
                        !InteractionGuard.longPressSuppressed() &&
                        System.currentTimeMillis() - InteractionGuard.appLongPressAt > 700) {
                        if (!pageEdit) Haptics.editMode()
                        GestureStats.record(gestureCtx,
                            "long-press-edit",
                            GestureOutcome.FIRED)
                        onEnterEdit()
                    }
                    continue }
                val change = ev.changes.firstOrNull { it.id == id } ?: continue
                // v135: a second finger cancels the pull
                // (and the pending long-press/double-tap)
                // outright — multi-finger is pinch/system.
                if (ev.changes.count { it.pressed } > 1) {
                    cancelled = true; break }
                // v14 HARD GATE mid-gesture: if this touch became
                // a widget edit / icon drag, abandon tracking so
                // pull gestures can never fire from it.
                if (InteractionGuard.widgetEditing || InteractionGuard.iconDragging) {
                    cancelled = true; break
                }
                lastEventTime = change.uptimeMillis
                if (change.changedToUp()) { upTime = change.uptimeMillis; upPos = change.position; break }
                if (!change.pressed) { cancelled = true; break }
                val dx = change.position.x - start.x
                val dy = change.position.y - start.y
                if (hypot(dx, dy) > slop) moved = true
                if (!swiped && !pullBlocked && moved && abs(dy) > swipeThreshold && abs(dy) > abs(dx) * 1.4f) {
                    // v135: Off truly off, and system
                    // zones win — status-bar guard for
                    // pull-down, mandatory bottom zone +
                    // assistant corners for pull-up. A
                    // blocked pull neither fires nor
                    // consumes, so Android/widget scroll
                    // keeps the touch.
                    val pxPerDp = 1.dp.toPx()
                    val allowed = pullStartAllowed(
                        if (dy > 0) PullDirection.Down
                        else PullDirection.Up,
                        start.x / pxPerDp, start.y / pxPerDp,
                        size.width / pxPerDp,
                        size.height / pxPerDp, reservedZones)
                    val actionEnabled = swipeGestureEnabled(
                        if (dy > 0) prefs.swipeDown
                        else prefs.swipeUp)
                    if (allowed && actionEnabled) {
                        swiped = true
                        change.consume()
                        GestureStats.record(gestureCtx,
                            if (dy > 0) "swipe-down"
                            else "swipe-up",
                            GestureOutcome.FIRED)
                        if (dy > 0) doSwipeDown(start.x)
                        else doSwipeUp()
                    } else {
                        // Blocked: do not consume (the
                        // system/widget keeps the touch),
                        // but the double-tap tail must not
                        // fire from this pull either.
                        pullBlocked = true
                        GestureStats.record(gestureCtx,
                            if (dy > 0) "swipe-down"
                            else "swipe-up",
                            GestureOutcome.BLOCKED)
                    }
                } else if (swiped) change.consume()
            }
            if (!cancelled && !longPressed && !swiped && !pullBlocked &&
                upTime - startTime < 300 &&
                hypot(upPos.x - start.x, upPos.y - start.y) < slop * 2) {
                if (upTime - lastTapUpTime < 350 &&
                    hypot(upPos.x - lastTapPos.x, upPos.y - lastTapPos.y) < 120f) {
                    GestureStats.record(gestureCtx,
                        "double-tap", GestureOutcome.FIRED)
                    doDoubleTap(); lastTapUpTime = 0L
                } else { lastTapUpTime = upTime; lastTapPos = upPos }
            }
        }
    }
})
}

@Composable
fun Modifier.homePinchEdit(editGesture: String, pageEdit: Boolean,
                           onEnterEdit: () -> Unit): Modifier {
    val gestureCtx = LocalContext.current
    return this
// v11 pinch-in to enter page edit (settings: Edit gesture).
// Two-finger only, Initial pass, consumes only once the pinch is
// clear — single-finger paging/scrolling is untouched.
        .then(Modifier.pointerInput(editGesture, pageEdit) {
    if (!editGesturePinchEnabled(editGesture) || pageEdit) return@pointerInput
    awaitPointerEventScope {
        while (true) {
            // v15: gate checked per gesture AND mid-gesture
            // (v14 checked once when the detector was created,
            // so a pinch starting during widget edit fired).
            if (InteractionGuard.widgetEditing || InteractionGuard.iconDragging) {
                awaitPointerEvent(PointerEventPass.Initial); continue }
            val first = awaitPointerEvent(PointerEventPass.Initial)
            val pressed = first.changes.filter { it.pressed }
            if (pressed.size < 2) continue
            val startDist = (pressed[0].position - pressed[1].position).getDistance()
            if (startDist < 40f) continue
            var triggered = false
            while (true) {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                if (InteractionGuard.widgetEditing ||
                    InteractionGuard.iconDragging) break
                val now = ev.changes.filter { it.pressed }
                if (now.size < 2) break
                val dist = (now[0].position - now[1].position).getDistance()
                if (!triggered && dist < startDist * 0.72f) {
                    triggered = true
                    ev.changes.forEach { it.consume() }
                    GestureStats.record(gestureCtx,
                        "pinch-edit", GestureOutcome.FIRED)
                    if (!pageEdit) Haptics.editMode(); onEnterEdit()
                    break
                }
            }
        }
    }
})
}
