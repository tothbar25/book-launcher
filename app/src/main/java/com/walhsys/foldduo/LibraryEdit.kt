package com.walhsys.foldduo

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.hypot

/**
 * v64 (Barney): App Library edit mode, mirroring page edit.
 *
 * ROOT CAUSE of the category-drag glitch in his video: the
 * old drag reordered the LIVE category list in prefs on
 * every cell crossing while the dragged tile was also
 * graphicsLayer-translated, and its offset correction used
 * floorMod/floorDiv step maths that over-corrects on
 * row wraps (target-cur = -1 subtracted almost a whole row
 * of x). LazyGrid has no placement animation unless asked,
 * so neighbours snapped instantly into the dragged tile's
 * old cell — labels doubled/overlapped, tiles slid over
 * each other, drop snapped jumpily. The grid could also
 * scroll mid-drag and the sort flipping to Custom at
 * pickup re-laid the whole grid under the finger.
 *
 * Clean rework, same shape as page edit: categories are
 * drag-ready ONLY in Library edit mode. During a drag the
 * list order is local state, the dragged tile leaves a
 * single empty placeholder in the grid, one ghost copy
 * tracks the finger in an overlay, neighbours animate
 * placement once (animateItem), and the order persists
 * once, on drop. Cancel reverts.
 *
 * v65: no bottom edit toolbar (Barney: Sort is fine
 * outside edit, Add is the + tile last in the grid);
 * Done chip at the top remains.
 */

/**
 * Long-press observer that enters Library edit — the same
 * trigger as page edit (620ms stationary press, Initial
 * pass so children keep their touches, cancelled by
 * movement past slop, suppressed mid page-swipe and when
 * the press just became an app long-press/menu). The
 * bottom strip is excluded: the fused search pill floats
 * there and its long-press is not an edit trigger.
 */
fun Modifier.libraryEditLongPress(enabled: Boolean,
                                  onEnter: () -> Unit): Modifier =
    this.then(Modifier.pointerInput(enabled) {
        if (!enabled) return@pointerInput
        val slop = viewConfiguration.touchSlop
        val bottomExcludePx = 96.dp.toPx()
        awaitPointerEventScope {
            while (true) {
                val down = awaitFirstDown(
                    pass = PointerEventPass.Initial)
                if (down.position.y >
                    size.height - bottomExcludePx) continue
                val id = down.id
                val start = down.position
                val startTime = down.uptimeMillis
                var lastTime = startTime
                var fired = false
                var cancelled = false
                while (!cancelled) {
                    val ev = withTimeoutOrNull(
                        (620L - (lastTime - startTime))
                            .coerceAtLeast(1L)) {
                        awaitPointerEvent(PointerEventPass.Initial) }
                    if (ev == null) {
                        // Same fire-time gates as page edit:
                        // not mid-swipe, not an app pickup.
                        if (!InteractionGuard.longPressSuppressed() &&
                            !InteractionGuard.iconDragging &&
                            System.currentTimeMillis() -
                                InteractionGuard.appLongPressAt > 700) {
                            fired = true
                            onEnter()
                        }
                        break
                    }
                    val change = ev.changes
                        .firstOrNull { it.id == id } ?: continue
                    lastTime = change.uptimeMillis
                    if (change.changedToUp() || !change.pressed) {
                        cancelled = true; break
                    }
                    if (hypot(change.position.x - start.x,
                            change.position.y - start.y) > slop) {
                        cancelled = true; break
                    }
                }
                if (fired) {
                    // Swallow the rest of this press so the
                    // release cannot tap-open a category or
                    // launch an app underneath edit mode.
                    while (true) {
                        val ev = awaitPointerEvent(
                            PointerEventPass.Initial)
                        val change = ev.changes
                            .firstOrNull { it.id == id } ?: break
                        change.consume()
                        if (change.changedToUp() ||
                            !change.pressed) break
                    }
                }
            }
        }
    })

/** Edit-mode jiggle for a category tile (page-edit icons
 *  use the same phase-offset tilt; composed only in edit). */
@Composable
fun Modifier.libraryTileJiggle(editing: Boolean,
                               seed: Int): Modifier {
    if (!editing || rememberAnimationsOff()) return this
    val transition = rememberInfiniteTransition(label = "libJiggle")
    val angle by transition.animateFloat(-0.7f, 0.7f,
        infiniteRepeatable(tween(170, easing = LinearEasing),
            RepeatMode.Reverse,
            StartOffset((seed % 6) * 40)), label = "libJiggleAngle")
    return this.graphicsLayer { rotationZ = angle }
}

/**
 * v67: composite a translucent theme colour over an opaque
 * base, returning a fully opaque colour with the same
 * perceived shade. The category drag ghost needs this:
 * tileBg is 46% alpha in the default theme, so the v66
 * ghost (graphicsLayer alpha = 1, but the tile surface
 * itself translucent) showed neighbours and wallpaper
 * through the gaps between its icons — Barney's 19 Dec
 * 06:51 video, "minor glitching only". Pure; unit-tested.
 */
fun Color.compositeOverOpaque(base: Color): Color {
    val a = alpha.coerceIn(0f, 1f)
    val b = base.copy(alpha = 1f)
    return Color(
        red = red * a + b.red * (1f - a),
        green = green * a + b.green * (1f - a),
        blue = blue * a + b.blue * (1f - a),
        alpha = 1f)
}

/** Empty landing slot left in the grid while its category
 *  is being dragged: tile-shaped, label space reserved, no
 *  second copy of the tile or its label. v67: subtle —
 *  faint fill and a quiet border, no accent outline
 *  clashing with the ghost passing over it (the v66
 *  accent-bordered empty rect read as a stray frame in
 *  Barney's video). */
@Composable
fun CategoryDragPlaceholder() {
    val theme = LocalDuoTheme.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.aspectRatio(1f).fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(theme.tileBg.copy(alpha = .16f))
            .border(1.dp,
                theme.border.copy(alpha = theme.border.alpha * .45f),
                RoundedCornerShape(26.dp)))
        // Label row height (7dp pad + 20dp line), kept blank.
        Spacer(Modifier.height(27.dp))
    }
}

/** "+ Add category" tile shown at the end of the grid in
 *  Library edit mode, same proportions as a category. */
@Composable
fun AddCategoryTile(onClick: () -> Unit) {
    val theme = LocalDuoTheme.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(shape = RoundedCornerShape(26.dp),
            color = theme.tileBg,
            modifier = Modifier.aspectRatio(1f).fillMaxWidth()
                .border(1.5.dp, theme.accent.copy(alpha = .65f),
                    RoundedCornerShape(26.dp))
                .frostedGlass(theme, 26f)
                .clickable { onClick() }
                .a11yMergedButton(tr("Add category")) {
                    onClick() }) {
            Box(contentAlignment = Alignment.Center) {
                Surface(shape = CircleShape,
                    color = theme.accent.copy(alpha = .20f),
                    modifier = Modifier.size(52.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        DuoGlyph("plus", theme.accent, 26.dp)
                    }
                }
            }
        }
        Text(tr("Add category"), color = theme.homeText,
            fontSize = 15.sp, lineHeight = 20.sp,
            fontWeight = FontWeight.SemiBold, maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 7.dp))
    }
}


/**
 * v65 ROOT CAUSE of "can't drag categories" (Barney video):
 * onDragStart set dragCat, the item content switched to
 * CategoryDragPlaceholder, and the Box carrying the drag
 * detector left composition — the detector cancelled
 * itself instantly, so the tile never picked up. The edit
 * overlay (this gesture) now stays composed over BOTH the
 * tile and its placeholder for the whole drag.
 *
 * v66 ROOT CAUSE of "drag picks up but reorder never
 * sticks" (Barney video 19 Dec 02:42: Social ghost followed
 * the finger over Media/Games, Media briefly took Social's
 * slot, then drop returned everything): onDrag reported
 * DELTAS in the LOCAL coordinates of the dragged item.
 * The moment a reorder moved the placeholder to a new
 * slot (and while animateItem slid it there), the item's
 * local origin jumped by a cell, so the next delta was
 * finger movement MINUS that cell jump — the ghost centre
 * snapped back towards the origin slot, the reorder target
 * flipped back, and drop persisted the original order.
 * Same paid-for lesson as widget drag: local coordinates
 * on the moving element collapse deltas; use ROOT
 * coordinates. This gesture now reports the finger's
 * absolute root position (localToRoot at event time, which
 * accounts for wherever the placeholder currently sits),
 * and the caller derives the ghost from a fixed pickup
 * offset. Callbacks are rememberUpdatedState so a
 * pointerInput that never restarts cannot call stale
 * closures (cats/editOrder from an old composition).
 *
 * One gesture owner per press, Initial pass so app cells
 * under the overlay never launch/menu/drag in edit:
 *  - quick tap -> onTap (edit custom / explain built-in)
 *  - movement past slop before pickup -> NOT consumed,
 *    the grid scroll owns the swipe (clean scroll in edit)
 *  - stationary press (pickup haptic via onDragStart) ->
 *    drag owns the touch, consumed, until drop/cancel;
 *    onDragStart/onDrag receive root finger position
 */
@Composable
fun Modifier.categoryEditGesture(
    excludeTopStart: Boolean,
    onTap: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit
): Modifier {
    val tapNow by rememberUpdatedState(onTap)
    val startNow by rememberUpdatedState(onDragStart)
    val dragNow by rememberUpdatedState(onDrag)
    val endNow by rememberUpdatedState(onDragEnd)
    val cancelNow by rememberUpdatedState(onDragCancel)
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    fun rootOf(local: Offset): Offset =
        coords?.takeIf { it.isAttached }?.localToRoot(local) ?: local
    return this
        .onGloballyPositioned { coords = it }
        .pointerInput(excludeTopStart) {
    val slop = viewConfiguration.touchSlop
    val excludePx = 48.dp.toPx()
    awaitPointerEventScope {
        while (true) {
            val down = awaitFirstDown(pass = PointerEventPass.Initial)
            // Minus badge corner belongs to the badge.
            if (excludeTopStart && down.position.x < excludePx &&
                down.position.y < excludePx) continue
            val id = down.id
            val start = down.position
            var last = start
            var lastTime = down.uptimeMillis
            var outcome = 0 // 1 tap, 2 scroll, 3 pickup
            while (outcome == 0) {
                val ev = withTimeoutOrNull(
                    (380L - (lastTime - down.uptimeMillis))
                        .coerceAtLeast(1L)) {
                    awaitPointerEvent(PointerEventPass.Initial) }
                if (ev == null) { outcome = 3; break }
                val change = ev.changes
                    .firstOrNull { it.id == id } ?: continue
                lastTime = change.uptimeMillis
                last = change.position
                when {
                    change.changedToUp() || !change.pressed -> {
                        if (change.changedToUp() &&
                            hypot(last.x - start.x,
                                last.y - start.y) <= slop) {
                            change.consume(); outcome = 1
                        } else outcome = 2
                    }
                    hypot(last.x - start.x,
                        last.y - start.y) > slop -> outcome = 2
                }
            }
            when (outcome) {
                1 -> tapNow()
                3 -> {
                    startNow(rootOf(last))
                    var ended = false
                    while (!ended) {
                        val ev = awaitPointerEvent(
                            PointerEventPass.Initial)
                        val change = ev.changes
                            .firstOrNull { it.id == id } ?: continue
                        change.consume()
                        if (change.changedToUp() || !change.pressed) {
                            if (change.changedToUp()) endNow()
                            else cancelNow()
                            ended = true
                        } else {
                            last = change.position
                            dragNow(rootOf(last))
                        }
                    }
                }
                // 2: scroll owns it; nothing consumed.
            }
        }
    }
    }
}


/**
 * v183 (Barney video 24 Dec 21:01: category does
 * not move where he wants it - placeholder swaps
 * then flips back before drop, order unchanged):
 * the per-tile gesture derived finger root from
 * the DRAGGED tile's own coordinates. The moment
 * a reorder re-slotted that tile, its layout
 * origin jumped a cell while event positions /
 * onGloballyPositioned caught up on different
 * beats - rootOf() was off by a cell, ghost
 * centre snapped back, target flipped back.
 * Same moving-element trap as v66, one layer
 * down. Clean rework: ONE gesture on the grid
 * CONTAINER, which never moves. Hit-test the
 * category from tileBounds (root coords) at
 * down; finger root = container localToRoot,
 * stable for the whole drag however the
 * placeholder re-slots. Tap / scroll / pickup
 * rules identical to categoryEditGesture;
 * minus-badge corner and non-category tiles
 * (Suggested/Add/Hidden, not in tileBounds)
 * are ignored, never consumed.
 */
@Composable
fun Modifier.categoryContainerEditGesture(
    enabled: Boolean,
    tileBounds: () -> Map<String, Rect>,
    customNames: () -> Set<String>,
    onTap: (String) -> Unit,
    onDragStart: (String, Offset) -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit
): Modifier {
    val boundsNow by rememberUpdatedState(tileBounds)
    val customsNow by rememberUpdatedState(customNames)
    val tapNow by rememberUpdatedState(onTap)
    val startNow by rememberUpdatedState(onDragStart)
    val dragNow by rememberUpdatedState(onDrag)
    val endNow by rememberUpdatedState(onDragEnd)
    val cancelNow by rememberUpdatedState(onDragCancel)
    var coords by remember {
        mutableStateOf<LayoutCoordinates?>(null) }
    fun rootOf(local: Offset): Offset =
        coords?.takeIf { it.isAttached }
            ?.localToRoot(local) ?: local
    return this
        .onGloballyPositioned { coords = it }
        .pointerInput(enabled) {
    if (!enabled) return@pointerInput
    val slop = viewConfiguration.touchSlop
    val excludePx = 48.dp.toPx()
    awaitPointerEventScope {
        while (true) {
            val down = awaitFirstDown(
                pass = PointerEventPass.Initial)
            val downRoot = rootOf(down.position)
            val hit = boundsNow().entries
                .firstOrNull { (_, r) ->
                    downRoot.x >= r.left &&
                    downRoot.x < r.right &&
                    downRoot.y >= r.top &&
                    downRoot.y < r.bottom }
            if (hit == null) continue
            val cat = hit.key
            val rect = hit.value
            // Minus badge corner belongs to badge.
            if (cat in customsNow() &&
                    downRoot.x - rect.left < excludePx &&
                    downRoot.y - rect.top < excludePx)
                continue
            val id = down.id
            val start = down.position
            var last = start
            var lastTime = down.uptimeMillis
            var outcome = 0
            while (outcome == 0) {
                val ev = withTimeoutOrNull(
                    (380L - (lastTime -
                        down.uptimeMillis))
                        .coerceAtLeast(1L)) {
                    awaitPointerEvent(
                        PointerEventPass.Initial) }
                if (ev == null) { outcome = 3; break }
                val change = ev.changes
                    .firstOrNull { it.id == id }
                    ?: continue
                lastTime = change.uptimeMillis
                last = change.position
                when {
                    change.changedToUp() ||
                        !change.pressed -> {
                        if (change.changedToUp() &&
                            hypot(last.x - start.x,
                                last.y - start.y) <= slop) {
                            change.consume()
                            outcome = 1
                        } else outcome = 2
                    }
                    hypot(last.x - start.x,
                        last.y - start.y) > slop ->
                        outcome = 2
                }
            }
            when (outcome) {
                1 -> tapNow(cat)
                3 -> {
                    startNow(cat, rootOf(last))
                    var ended = false
                    while (!ended) {
                        val ev = awaitPointerEvent(
                            PointerEventPass.Initial)
                        val change = ev.changes
                            .firstOrNull { it.id == id }
                            ?: continue
                        change.consume()
                        if (change.changedToUp() ||
                                !change.pressed) {
                            if (change.changedToUp())
                                endNow()
                            else cancelNow()
                            ended = true
                        } else {
                            last = change.position
                            dragNow(rootOf(last))
                        }
                    }
                }
            }
        }
    }
    }
}

/**
 * Pure reorder decision while dragging a category: nearest
 * slot centre to the ghost centre wins, but only when it
 * beats the current slot by [hysteresisPx] so neighbours
 * animate once instead of oscillating. Returns the index
 * to move the dragged category to (its current index when
 * no move). Unit-tested.
 */
/**
 * v186 (Barney: copy page-edit drag): page edit
 * decides landing from FIXED grid geometry, never
 * from moving tiles. Category reorder now does
 * the same: grid origin/pitch snapshot at pickup
 * (root coords), target = cell under ghost centre
 * via categoryDropIndex on the absolute grid
 * (offsetCells = pinned Suggested cell), so
 * animateItem placement can never flip the
 * decision back. Pure.
 */
fun categoryGridTargetIndex(centre: Offset,
    originX: Float, originY: Float,
    pitchX: Float, pitchY: Float,
    columns: Int, count: Int,
    offsetCells: Int): Int {
    if (count < 1 || pitchX <= 0f || pitchY <= 0f)
        return -1
    val abs = categoryDropIndex(centre.x, centre.y,
        originX, originY, pitchX, pitchY,
        columns, count + offsetCells)
    return (abs - offsetCells).coerceIn(0, count - 1)
}

fun categoryReorderTarget(
    order: List<String>,
    dragged: String,
    slotCentres: Map<String, Offset>,
    ghostCentre: Offset,
    hysteresisPx: Float = 24f
): Int {
    val cur = order.indexOf(dragged)
    if (cur < 0) return -1
    var best = cur
    var bestDist = Float.MAX_VALUE
    order.forEachIndexed { i, name ->
        val centre = slotCentres[name] ?: return@forEachIndexed
        val d = (centre - ghostCentre).getDistance()
        if (d < bestDist) { bestDist = d; best = i }
    }
    val curDist = slotCentres[dragged]
        ?.let { (it - ghostCentre).getDistance() }
        ?: Float.MAX_VALUE
    return if (best != cur && bestDist < curDist - hysteresisPx)
        best else cur
}

/** Delete-custom-category confirmation (same wording as
 *  Settings > Categories & sorting). */
@Composable
fun DeleteCategoryDialog(custom: CustomCategory,
                         onDismiss: () -> Unit,
                         onConfirm: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LocalDuoTheme.current.sheetSolid,
        titleContentColor = LocalDuoTheme.current.onSheet,
        textContentColor = LocalDuoTheme.current.onSheet,
        shape = RoundedCornerShape(28.dp),
        title = { Text(tr("Delete category")) },
        text = { Text(custom.name + "\n" +
            tr("Apps in it go back to their automatic category.")) },
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = onConfirm) {
                Text(tr("Delete"), color = Color(0xFFFF9D97)) }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(
                onClick = onDismiss) { Text(tr("Cancel")) }
        })
}

/**
 * v187: edit-mode display order = the user's dragged
 * order for categories that still exist, then any
 * category not in it (new/custom) in derived order.
 * Pure; unit-tested. Persisting this order live (not
 * only on drop) is what makes a category stay put
 * regardless of the Categories sort setting.
 */
fun categoryDisplayOrder(editOrder: List<String>,
    cats: List<String>): List<String> =
    if (editOrder.isEmpty()) cats
    else editOrder.filter { it in cats } +
        cats.filter { it !in editOrder }
