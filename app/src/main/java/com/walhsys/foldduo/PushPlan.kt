package com.walhsys.foldduo

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** v103 (Barney): ONE push planner for every drag
 *  combination — widget/clock onto icons, widget onto
 *  widget, icon/folder onto widget/clock, clock onto
 *  widgets. v102 had two half-planners (icons pushed by
 *  a widget span; a single widget pushed by an icon) and
 *  widget-onto-widget simply refused. The clock joins
 *  as a pseudo-widget with id [WidgetDragState.CLOCK_ID]
 *  (full-width x 2) constructed by the caller, so it can
 *  be pushed to another row pair and can push others.
 *
 *  Planning rules (settled): only deliberately pushed
 *  objects move, no global reflow; the dragged object
 *  does NOT hold its original place while planning, so
 *  a pushed object may land on the vacated original
 *  space (swap-space); each pushed object goes to the
 *  nearest cell/rect that fits it; if anything has
 *  nowhere to go the whole plan is null and the drop
 *  cancels home cleanly. The SAME plan drives the live
 *  preview while dragging and the drop itself, so what
 *  Barney sees gliding is exactly where things land.
 *  Pure, tested. */
data class PushPlan(
    val iconMoves: Map<String, Pair<Int, Int>>,
    val widgetMoves: Map<Int, Pair<Int, Int>>) {
    val isEmpty: Boolean
        get() = iconMoves.isEmpty() && widgetMoves.isEmpty()
}

fun planPush(pinned: List<PinnedApp>,
             widgets: List<PlacedWidget>,
             page: Int,
             columns: Int, rows: Int,
             col: Int, row: Int,
             spanCols: Int, spanRows: Int,
             exceptKey: String? = null,
             exceptWidgetId: Int? = null): PushPlan? {
    if (columns < 1 || rows < 1 || spanCols < 1 ||
        spanRows < 1 || col < 0 || row < 0 ||
        col + spanCols > columns ||
        row + spanRows > rows) return null
    fun iconCell(p: PinnedApp) =
        p.col.coerceIn(0, columns - 1) to
            p.row.coerceIn(0, rows - 1)
    fun widgetOrigin(w: PlacedWidget) =
        w.col.coerceIn(0, (columns - w.cols).coerceAtLeast(0)) to
            w.row.coerceIn(0, (rows - w.rows).coerceAtLeast(0))
    fun widgetCells(w: PlacedWidget): Set<Pair<Int, Int>> {
        val (c0, r0) = widgetOrigin(w)
        val out = mutableSetOf<Pair<Int, Int>>()
        for (c in c0 until minOf(columns, c0 + w.cols))
            for (r in r0 until minOf(rows, r0 + w.rows))
                out += c to r
        return out
    }
    val span = mutableSetOf<Pair<Int, Int>>()
    for (c in col until col + spanCols)
        for (r in row until row + spanRows) span += c to r
    val pageIcons = pinned.filter {
        it.page == page && it.key != exceptKey &&
            it.col >= 0 && it.row >= 0 }
    val pageWidgets = widgets.filter {
        it.page == page && it.widgetId != exceptWidgetId &&
            it.col >= 0 && it.row >= 0 }
    val iconBlockers = pageIcons.filter { iconCell(it) in span }
    val widgetBlockers = pageWidgets.filter { w ->
        widgetCells(w).any { it in span } }
    if (iconBlockers.isEmpty() && widgetBlockers.isEmpty())
        return PushPlan(emptyMap(), emptyMap())
    // Occupied = landing span + everything not being
    // pushed. Blockers' current cells and the dragged
    // object's vacated origin are FREE for planning.
    val occ = span.toMutableSet()
    pageIcons.filter { it !in iconBlockers }
        .forEach { occ += iconCell(it) }
    pageWidgets.filter { it !in widgetBlockers }
        .forEach { occ += widgetCells(it) }
    val widgetMoves = mutableMapOf<Int, Pair<Int, Int>>()
    // Biggest widgets first: they have the fewest
    // fitting rects, icons can use any single cell left.
    val orderedWidgets = widgetBlockers.sortedWith(
        compareByDescending<PlacedWidget> { it.cols * it.rows }
            .thenBy { it.widgetId })
    for (w in orderedWidgets) {
        val origin = widgetOrigin(w)
        val free = nearestFreeCell(occ, columns, rows,
            origin.first, origin.second,
            w.cols.coerceAtMost(columns),
            w.rows.coerceAtMost(rows)) ?: return null
        widgetMoves[w.widgetId] = free
        for (c in free.first until free.first +
            w.cols.coerceAtMost(columns))
            for (r in free.second until free.second +
                w.rows.coerceAtMost(rows)) occ += c to r
    }
    val iconMoves = mutableMapOf<String, Pair<Int, Int>>()
    for (b in iconBlockers) {
        val cell = iconCell(b)
        val free = nearestFreeCell(occ, columns, rows,
            cell.first, cell.second) ?: return null
        iconMoves[b.key] = free
        occ += free
    }
    return PushPlan(iconMoves, widgetMoves)
}

/** v103 (Barney, Suggested widget vanished): what a
 *  widget drop means. ROOT CAUSE of the vanish: remove
 *  was armed by a RELATIVE upward drag of 260px from
 *  wherever the widget started — an ordinary move from
 *  a lower row to an upper row crossed it, the ghost
 *  went red over most of the page, and releasing
 *  deleted the widget instead of placing it. Remove is
 *  now an ABSOLUTE place: the fixed remove pill at the
 *  top of the screen. Only releasing with the ghost
 *  centre inside that pill's strip removes; anywhere
 *  on the page places (or cancels home when blocked).
 *  Pure, tested. */
enum class WidgetDropDecision { Remove, Place, CancelHome }

fun widgetDropDecision(removeAware: Boolean,
                       centerYPx: Float,
                       removeZoneBottomPx: Float,
                       valid: Boolean): WidgetDropDecision = when {
    removeAware && removeZoneBottomPx > 0f &&
        centerYPx < removeZoneBottomPx ->
        WidgetDropDecision.Remove
    valid -> WidgetDropDecision.Place
    else -> WidgetDropDecision.CancelHome
}

/** Remove pill strip: ghost centre above this many dp
 *  from the physical top is inside the pill. The pill
 *  itself is drawn in that strip (root overlay), so
 *  the armed area is exactly the visible affordance. */
const val WIDGET_REMOVE_ZONE_BOTTOM_DP = 96f

/** v103: live push preview — the plan for the current
 *  landing, published while dragging so pushed icons /
 *  widgets / clock glide to their displaced cells
 *  BEFORE the drop. Cleared on drop/cancel. */
object PushPreviewState {
    var page by androidx.compose.runtime.mutableIntStateOf(-1)
        private set
    var plan by androidx.compose.runtime.mutableStateOf(
        PushPlan(emptyMap(), emptyMap()))
        private set
    fun publish(page: Int, plan: PushPlan?) {
        val next = plan ?: PushPlan(emptyMap(), emptyMap())
        if (this.page != page || this.plan != next) {
            this.page = page; this.plan = next
        }
    }
    fun clear() {
        if (page != -1 || !plan.isEmpty) {
            page = -1
            plan = PushPlan(emptyMap(), emptyMap())
        }
    }
    fun iconTarget(page: Int, key: String): Pair<Int, Int>? =
        if (this.page == page) plan.iconMoves[key] else null
    fun widgetTarget(page: Int, id: Int): Pair<Int, Int>? =
        if (this.page == page) plan.widgetMoves[id] else null
}
