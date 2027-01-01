package com.walhsys.foldduo

import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/** Home-screen data: user pages, pinned apps, placed widgets. Persisted in
 *  SharedPreferences as compact delimited strings (no JSON dependency needed).
 *  v14 FREE GRID PLACEMENT: every icon/widget owns grid cells.
 *  Pinned:  page|package/className|col|row   entries separated by ';'
 *           (v13 entries page|key parse with col=row=-1 = unplaced, then
 *           migrated into the first free cells in their old flow order)
 *  Widgets: page|appWidgetId|cols|rows|col|row entries separated by ';'
 *           (v13 4-field entries parse unplaced and migrate stacked)
 *  col/row are grid cells on the page (columns from the grid-size setting);
 *  a widget occupies cols x rows cells from (col,row). No sub-grids, no
 *  forced flow: gaps are allowed and stay where Barnabas puts them. */
@Immutable
data class PinnedApp(val page: Int, val key: String, val col: Int = -1, val row: Int = -1)
@Immutable
data class PlacedWidget(val page: Int, val widgetId: Int, val cols: Int = 4, val rows: Int = 2,
                        val col: Int = -1, val row: Int = -1,
                        // v57 (Barney): custom scale-up %. cols/rows
                        // stay the FOOTPRINT on the grid (occupied
                        // cells, drag span); the host is told the
                        // native span and the view is scaled up, so
                        // a 1x2-only widget can fill 2x4 at 200%
                        // without being re-laid-out at 2x4.
                        val scalePct: Int = 100,
                        // v101 (Barney): opt-in force the
                        // widget into the squircle outline
                        // shown in page edit (clip corners).
                        val squircle: Boolean = false,
                        // v119: native span stored explicitly
                        // (0 = derive from footprint). Scale
                        // down (75/50%) footprint rounding is
                        // not invertible from footprint alone;
                        // deriving grew widgets by a cell when
                        // returning to 100%.
                        val nativeCols: Int = 0,
                        val nativeRows: Int = 0)

fun appKey(app: AppEntry) = app.packageName + "/" + app.className

/** v15 FOLDERS. A folder lives wherever an icon can: its pin key /
 *  dock key is "folder/<id>" (synthetic AppEntry packageName="folder",
 *  className=id), so free-grid placement, dock order and drag/drop all
 *  work unchanged. Members are real app keys, in folder order.
 *  Persisted: id~name~key1,key2 entries separated by ';'. */
@Immutable
data class AppFolder(val id: String, val name: String, val keys: List<String>)
fun folderKey(id: String) = "folder/$id"
fun isFolderKey(key: String) = key.startsWith("folder/")
fun folderIdOf(key: String) = key.removePrefix("folder/")
fun parseFolders(raw: String?): List<AppFolder> = (raw ?: "").split(";").mapNotNull { e ->
    val p = e.split("~")
    if (p.size == 3 && p[0].isNotBlank())
        AppFolder(p[0], p[1].ifBlank { "Folder" },
            p[2].split(",").filter { it.isNotBlank() }) else null
}
fun encodeFolders(list: List<AppFolder>) = list.joinToString(";") { f ->
    val safeName = f.name.replace("~", " ").replace(";", " ").replace(",", " ")
        .trim().ifBlank { "Folder" }
    "${f.id}~$safeName~${f.keys.joinToString(",")}"
}

fun parsePinned(raw: String?): List<PinnedApp> = (raw ?: "").split(";").mapNotNull { e ->
    val p = e.split("|")
    when {
        p.size == 2 -> p[0].toIntOrNull()?.let { PinnedApp(it, p[1]) }
        p.size == 4 -> {
            val page = p[0].toIntOrNull(); val col = p[2].toIntOrNull(); val row = p[3].toIntOrNull()
            if (page != null && col != null && row != null) PinnedApp(page, p[1], col, row) else null
        }
        else -> null
    }
}
fun encodePinned(list: List<PinnedApp>) =
    list.joinToString(";") { "${it.page}|${it.key}|${it.col}|${it.row}" }

fun parseWidgets(raw: String?): List<PlacedWidget> = (raw ?: "").split(";").mapNotNull { e ->
    val p = e.split("|")
    if (p.size == 4 || p.size == 6 || p.size == 7 || p.size == 8 || p.size == 10) {
        val page = p[0].toIntOrNull(); val id = p[1].toIntOrNull()
        val cols = p[2].toIntOrNull(); val rows = p[3].toIntOrNull()
        val col = if (p.size >= 6) p[4].toIntOrNull() ?: -1 else -1
        val row = if (p.size >= 6) p[5].toIntOrNull() ?: -1 else -1
        val scalePct = if (p.size >= 7)
            (p[6].toIntOrNull() ?: 100).coerceIn(50, 200) else 100
        val squircle = p.size >= 8 && p[7] == "1"
        val nativeCols = if (p.size == 10) (p[8].toIntOrNull() ?: 0).coerceIn(0, 12) else 0
        val nativeRows = if (p.size == 10) (p[9].toIntOrNull() ?: 0).coerceIn(0, 12) else 0
        if (page != null && id != null && cols != null && rows != null)
            // v119: dense grids reach 10 cols; the old
            // 1..8 clamp shrank David's 10-wide widget
            // on every reload.
            PlacedWidget(page, id, cols.coerceIn(1, 12), rows.coerceIn(1, 12),
                col, row, scalePct, squircle, nativeCols, nativeRows) else null
    } else null
}
fun encodeWidgets(list: List<PlacedWidget>) =
    list.joinToString(";") { "${it.page}|${it.widgetId}|${it.cols}|${it.rows}|${it.col}|${it.row}|${it.scalePct}|${if (it.squircle) 1 else 0}|${it.nativeCols}|${it.nativeRows}" }

/** v57 widget scale-up maths (pure, tested). Footprint cells for a
 *  native span at [scalePct]: rounds UP so the scaled content always
 *  fits inside its footprint (1x2 at 200% = 2x4 exactly; 1x2 at
 *  150% = 2x3 footprint with the 1.5x content centred). */
fun widgetScaledSpan(native: Int, scalePct: Int): Int {
    val pct = scalePct.coerceIn(50, 200)
    val exact = native.coerceAtLeast(1) * pct / 100f
    // Scale up rounds up (content fits footprint);
    // scale down rounds nearest so 4 cells at 75%
    // really frees a cell (3), 2 at 50% frees one (1).
    return (if (pct >= 100) kotlin.math.ceil(exact)
        else kotlin.math.floor(exact + 0.5f)).toInt()
        .coerceAtLeast(1)
}

/** v119: stored native span wins; derive only for
 *  placements saved before it existed. */
fun placedNativeCols(w: PlacedWidget): Int =
    if (w.nativeCols > 0) w.nativeCols
    else widgetNativeSpan(w.cols, w.scalePct)
fun placedNativeRows(w: PlacedWidget): Int =
    if (w.nativeRows > 0) w.nativeRows
    else widgetNativeSpan(w.rows, w.scalePct)

/** Native span behind a footprint at [scalePct] (inverse of
 *  [widgetScaledSpan] for the offered 100/125/150/200 steps). */
/** v61: widget footprint + native provider size (dp) for
 *  a span on a surface. Footprint = span minus 6%-cell
 *  pads; native = footprint/scale so scaled rendering
 *  fills the footprint exactly on every surface (outer,
 *  inner portrait/landscape, book/full). Pure, tested.
 *  v202 Item W (widget-host audit, Izzy's clipped
 *  widgets): the second pair is now THE SIZE REPORTED
 *  TO THE PROVIDER, and it equals the footprint at
 *  every scale — the provider composes for exactly the
 *  box the host view occupies, and the host lays the
 *  RemoteViews out natively in that box (no divided
 *  native size, no scale transform; BookWidgetHostView
 *  lost its distort layer). scalePct no longer
 *  divides the reported size; it stays in the
 *  signature (and in PlacedWidget) so stored layouts
 *  and the span maths keep their shape. */
fun widgetFootprintDp(cols: Int, rows: Int, cellWDp: Float,
                      cellHDp: Float, scalePct: Int,
                      padVDp: Float = cellWDp * 0.06f):
    Pair<Pair<Float, Float>, Pair<Float, Float>> {
    val pad = cellWDp * 0.06f
    val fw = cols * cellWDp - pad * 2
    val fh = rows * cellHDp - padVDp * 2
    return (fw to fh) to (fw to fh)
}

/** v202 Item W (first render): the AppWidgetManager
 *  options size (whole dp, min 1) for a widget about
 *  to be placed or first drawn at [cols] x [rows] on
 *  a grid with the given cell size — the footprint
 *  from widgetFootprintDp, so the provider's FIRST
 *  composition for the widget targets its real box
 *  instead of the generic bind-time options
 *  (provider-declared defaults). Pushed at placement
 *  (HomeWidgetFlow.commitPendingWidget) and again in
 *  WidgetView's factory before createView; WidgetView's
 *  update push then keeps it exact. Pure. */
fun widgetPlacementOptionsDp(cols: Int, rows: Int,
        cellWDp: Float, cellHDp: Float,
        scalePct: Int = 100,
        padVDp: Float = cellWDp * 0.06f): Pair<Int, Int> {
    val (_, reported) = widgetFootprintDp(
        cols, rows, cellWDp, cellHDp, scalePct, padVDp)
    return reported.first.toInt().coerceAtLeast(1) to
        reported.second.toInt().coerceAtLeast(1)
}

/** v202 Item E (edit-model audit D5): the
 *  ensurePlaced overflow walk's next candidate
 *  page. Candidates advance in pager order —
 *  the left slot (-2, the Widgets/Discover
 *  page) is followed by user page 0 — and -1
 *  is NEVER a candidate: it is the App
 *  Library's code, it has no grid, and a
 *  widget homed there renders nowhere (the
 *  old +1 arithmetic walked -2 -> -1 and did
 *  exactly that to a widget overflowing a
 *  full Widgets page). Returns null when the
 *  user pages are exhausted; the caller then
 *  asks overflowPage() for a fresh page (or
 *  stops). For targets >= 0 this is exactly
 *  the old advance. Pure. */
fun overflowNextPage(target: Int,
        userPageCount: Int): Int? {
    val next = if (target == -2) 0 else target + 1
    return if (next in 0 until userPageCount)
        next else null
}

fun widgetNativeSpan(footprint: Int, scalePct: Int): Int {
    val pct = scalePct.coerceIn(50, 200)
    if (pct < 100) return kotlin.math.floor(
        footprint.coerceAtLeast(1) * 100f / pct + 0.5f)
        .toInt().coerceAtLeast(1)
    // Smallest native span whose scaled footprint reaches
    // this footprint (1 at 125% -> footprint 2 -> back to 1;
    // plain rounding gave 2 and broke the round trip).
    return (1..12).firstOrNull {
        widgetScaledSpan(it, pct) >= footprint.coerceAtLeast(1)
    } ?: 12
}

// v119 (partner: contents too big, cannot shrink):
// scale down as well as up.
val WIDGET_SCALE_OPTIONS = listOf(50, 75, 100, 125, 150, 200)

/** v101 (Barney): built-in Suggested apps widget.
 *  Negative ids far below any AppWidgetHost id; each
 *  placement gets its own id so several can coexist. */
const val SUGGESTED_WIDGET_ID_BASE = -100000
fun isSuggestedWidget(widgetId: Int) =
    widgetId <= SUGGESTED_WIDGET_ID_BASE
fun nextSuggestedWidgetId(existing: List<PlacedWidget>): Int =
    (existing.filter { isSuggestedWidget(it.widgetId) }
        .minOfOrNull { it.widgetId } ?: (SUGGESTED_WIDGET_ID_BASE + 1)) - 1
/** Icons shown for a native span: one per cell. */
fun suggestedWidgetCount(cols: Int, rows: Int): Int =
    (cols.coerceAtLeast(1) * rows.coerceAtLeast(1)).coerceAtMost(24)

/** v101 (Barney): empty pages disappear when page edit
 *  closes. Pure: which pages to remove (descending, so
 *  indices stay valid while removing), always keeping
 *  at least one page; the clock page counts as occupied.
 *  [occupied] = pages holding pinned apps/widgets in
 *  ANY layout store. */
fun emptyPagesToRemove(pageCount: Int, occupied: Set<Int>,
                       clockPage: Int?): List<Int> {
    if (pageCount <= 1) return emptyList()
    val keep = (0 until pageCount).filter {
        it in occupied || it == clockPage }
    val remove = (0 until pageCount).filter { it !in keep }
    // All empty (and no clock): keep page 0.
    val finalRemove = if (keep.isEmpty())
        remove.filter { it != 0 } else remove
    return finalRemove.sortedDescending()
}

/** v101: where [page] lands after removing [removed]
 *  pages; a removed page lands on the nearest kept
 *  page at or before it (else the first kept page). */
fun remapPageAfterRemoval(page: Int, removed: List<Int>,
                          pageCount: Int): Int {
    if (removed.isEmpty()) return page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
    val kept = (0 until pageCount).filter { it !in removed }
    if (kept.isEmpty()) return 0
    val target = kept.lastOrNull { it <= page } ?: kept.first()
    return kept.indexOf(target)
}

/* v202 Item W: widgetTouchToNative (v73) is
 * DELETED with the mechanism it modelled — the
 * scaled-child touch mapping. With no child
 * transform there is nothing to map: touches
 * land in the RemoteViews' own coordinates,
 * natively, over the whole footprint. */

/** Cells occupied on a page by placed icons (1x1) and widgets (cols x rows),
 *  clamped into a [columns] x [rows] grid. [exceptKey]/[exceptWidgetId]
 *  exclude the item being moved so it does not collide with itself. */
fun occupiedCells(pinned: List<PinnedApp>, widgets: List<PlacedWidget>, page: Int,
                  columns: Int, rows: Int,
                  exceptKey: String? = null, exceptWidgetId: Int? = null,
                  reservedTopRows: Int = 0,
                  reservedCells: Set<Pair<Int, Int>> = emptySet()):
        Set<Pair<Int, Int>> {
    if (columns < 1 || rows < 1) return emptySet()
    val out = mutableSetOf<Pair<Int, Int>>()
    // v24: the clock occupies whole grid rows on page 1 (it no
    // longer pushes the grid down), so those cells are occupied.
    // v54: the clock block is movable, so callers pass its exact
    // cells; reservedTopRows stays for the widget size options.
    for (c in 0 until columns) for (r in 0 until reservedTopRows.coerceIn(0, rows))
        out += c to r
    out += reservedCells.filter { it.first in 0 until columns &&
        it.second in 0 until rows }
    for (p in pinned) if (p.page == page && p.key != exceptKey && p.col >= 0 && p.row >= 0)
        out += p.col.coerceIn(0, columns - 1) to p.row.coerceIn(0, rows - 1)
    for (w in widgets) if (w.page == page && w.widgetId != exceptWidgetId && w.col >= 0 && w.row >= 0) {
        val c0 = w.col.coerceIn(0, (columns - w.cols).coerceAtLeast(0))
        val r0 = w.row.coerceIn(0, (rows - w.rows).coerceAtLeast(0))
        for (c in c0 until minOf(columns, c0 + w.cols))
            for (r in r0 until minOf(rows, r0 + w.rows)) out += c to r
    }
    return out
}

/** Nearest free cell to (wantCol,wantRow) for a [w]x[h] item, searching
 *  outward ring by ring; null if the page grid is full. */
fun nearestFreeCell(occupied: Set<Pair<Int, Int>>, columns: Int, rows: Int,
                    wantCol: Int, wantRow: Int, w: Int = 1, h: Int = 1): Pair<Int, Int>? {
    fun free(c: Int, r: Int): Boolean {
        if (c < 0 || r < 0 || c + w > columns || r + h > rows) return false
        for (cc in c until c + w) for (rr in r until r + h)
            if (cc to rr in occupied) return false
        return true
    }
    val wc = wantCol.coerceIn(0, (columns - w).coerceAtLeast(0))
    val wr = wantRow.coerceIn(0, (rows - h).coerceAtLeast(0))
    if (free(wc, wr)) return wc to wr
    for (ring in 1..maxOf(columns, rows)) {
        var best: Pair<Int, Int>? = null; var bestDist = Int.MAX_VALUE
        for (c in 0..columns - w) for (r in 0..rows - h) {
            val d = kotlin.math.abs(c - wc) + kotlin.math.abs(r - wr)
            if (d == ring && d < bestDist && free(c, r)) { best = c to r; bestDist = d }
        }
        if (best != null) return best
    }
    return null
}

/** v54 widget drag: is a cols x rows span at (col,row) fully inside
 *  the grid and clear of [occupied]? Pure, tested. */
fun widgetSpanFree(occupied: Set<Pair<Int, Int>>, columns: Int,
                   rows: Int, col: Int, row: Int,
                   cols: Int, spanRows: Int): Boolean {
    if (col < 0 || row < 0 || cols < 1 || spanRows < 1 ||
        col + cols > columns || row + spanRows > rows) return false
    for (c in col until col + cols)
        for (r in row until row + spanRows)
            if (c to r in occupied) return false
    return true
}

/** v102 (Barney): page-edit push. Dropping a widget (or the
 *  clock block) onto icons pushes each blocking icon to the
 *  nearest free cell instead of refusing the drop, when
 *  free cells exist. Pure plan: key -> new cell, or null
 *  when any blocker has nowhere to go (drop then cancels
 *  home as before). [occupiedOther] is everything that is
 *  NOT a movable icon (other widgets, clock, icons outside
 *  the span); the span itself is reserved. */
fun planIconPush(pinned: List<PinnedApp>, page: Int,
                 occupiedOther: Set<Pair<Int, Int>>,
                 columns: Int, rows: Int,
                 col: Int, row: Int,
                 spanCols: Int, spanRows: Int,
                 exceptKey: String? = null):
        Map<String, Pair<Int, Int>>? {
    if (col < 0 || row < 0 || col + spanCols > columns ||
        row + spanRows > rows) return null
    val span = mutableSetOf<Pair<Int, Int>>()
    for (c in col until col + spanCols)
        for (r in row until row + spanRows) span += c to r
    if (span.any { it in occupiedOther }) return null
    val blockers = pinned.filter {
        it.page == page && it.key != exceptKey &&
            it.col >= 0 && it.row >= 0 &&
            (it.col.coerceIn(0, columns - 1) to
                it.row.coerceIn(0, rows - 1)) in span }
    if (blockers.isEmpty()) return emptyMap()
    val occ = (occupiedOther + span +
        pinned.filter {
            it.page == page && it.key != exceptKey &&
                it.col >= 0 && it.row >= 0 &&
                it !in blockers }
            .map { it.col.coerceIn(0, columns - 1) to
                it.row.coerceIn(0, rows - 1) }).toMutableSet()
    val plan = mutableMapOf<String, Pair<Int, Int>>()
    for (b in blockers) {
        val free = nearestFreeCell(occ, columns, rows,
            b.col.coerceIn(0, columns - 1),
            b.row.coerceIn(0, rows - 1)) ?: return null
        plan[b.key] = free
        occ += free
    }
    return plan
}

/** v102 (Barney): the other way round — dropping an icon
 *  onto a widget pushes that widget to the nearest free
 *  rect that fits its span, when one exists. Pure:
 *  widgetId -> new top-left, or null. Only a single
 *  covering widget is pushed; clock [reservedCells]
 *  and every other item still block. */
fun planWidgetPush(pinned: List<PinnedApp>,
                   widgets: List<PlacedWidget>, page: Int,
                   reservedCells: Set<Pair<Int, Int>>,
                   columns: Int, rows: Int,
                   targetCol: Int, targetRow: Int):
        Pair<Int, Pair<Int, Int>>? {
    val covering = widgets.filter { w ->
        if (w.page != page || w.col < 0 || w.row < 0) false
        else {
            val c0 = w.col.coerceIn(0,
                (columns - w.cols).coerceAtLeast(0))
            val r0 = w.row.coerceIn(0,
                (rows - w.rows).coerceAtLeast(0))
            targetCol in c0 until minOf(columns, c0 + w.cols) &&
                targetRow in r0 until minOf(rows, r0 + w.rows)
        } }
    if (covering.size != 1) return null
    val w = covering.first()
    val occ = occupiedCells(pinned, widgets, page,
        columns, rows, exceptWidgetId = w.widgetId,
        reservedCells = reservedCells) +
        (targetCol to targetRow)
    val free = nearestFreeCell(occ, columns, rows,
        w.col.coerceAtLeast(0), w.row.coerceAtLeast(0),
        w.cols.coerceAtMost(columns),
        w.rows.coerceAtMost(rows)) ?: return null
    if (free.first == w.col && free.second == w.row)
        return null
    return w.widgetId to free
}

/** v102 (Barney): adding a widget picks the largest
 *  offered size (never larger than the default in either
 *  axis) that fits the CURRENT page's free space, before
 *  overflowing to a new page — Suggested 4x2 on a page
 *  with only a 3x2 gap lands 3x2 there, not on a new
 *  page. Pure: (size, cell) or null when nothing fits. */
fun largestFittingWidgetSize(
        options: List<Pair<Int, Int>>,
        defaultCols: Int, defaultRows: Int,
        occupied: Set<Pair<Int, Int>>,
        columns: Int, rows: Int):
        Pair<Pair<Int, Int>, Pair<Int, Int>>? {
    val candidates = (options + (defaultCols to defaultRows))
        .filter { it.first in 1..defaultCols &&
            it.second in 1..defaultRows &&
            it.first <= columns && it.second <= rows }
        .distinct()
        .sortedWith(compareByDescending<Pair<Int, Int>> {
            it.first * it.second }
            .thenByDescending { it.first })
    for (size in candidates) {
        val cell = nearestFreeCell(occupied, columns, rows,
            0, 0, size.first, size.second)
        if (cell != null) return size to cell
    }
    return null
}

/** Set when an app/widget long-press fires, so the home gesture detector does
 *  not also open the edit menu for the same press. */
object InteractionGuard {
    @Volatile var appLongPressAt: Long = 0L
    /** v14 HARD GATE: true while a widget is being edited/resized/dragged.
     *  Compose state so pager scroll-lock recomposes; every home gesture
     *  detector (pull, pinch, book strip, pager) checks it at touch-down
     *  AND mid-gesture — v13 only checked at touch-down, so the touch that
     *  long-pressed the widget was already being tracked by the home
     *  detector and fired pull gestures when the finger then moved. */
    var widgetEditing by androidx.compose.runtime.mutableStateOf(false)
        private set
    // v15 ROOT CAUSE of "widget edit still allows pull gestures": every
    // WidgetView ran LaunchedEffect(resizeMode){ update(false) } on first
    // composition, so ANY other widget composing (page turn, recompose)
    // cleared the gate for the widget actually being edited. Editing is
    // now OWNER-COUNTED: each widget owns its own flag, the gate is on
    // while any owner holds it.
    private val editingOwners = mutableSetOf<Int>()
    /** v108 (Barney video: Weekend + Suggested edit
     *  panels stacked overlapping): only ONE widget
     *  edit panel at a time. Opening a widget's
     *  panel claims this; every other widget closes
     *  its panel. Tap outside dismisses (Popup). */
    var editingWidgetId by
        androidx.compose.runtime.mutableStateOf<Int?>(null)
    fun updateWidgetEditing(v: Boolean, owner: Int = 0) {
        if (v) editingOwners += owner else editingOwners -= owner
        widgetEditing = editingOwners.isNotEmpty()
        if (widgetEditing) resizingSince = System.currentTimeMillis()
        else resizingSince = 0L
    }
    /** Any drag (icon or widget) in flight: page gestures must not fire. */
    var dragging by androidx.compose.runtime.mutableStateOf(false)
        private set
    /** v10: true while a widget resize drag mode is active — home pull
     *  gestures and book-strip drags must not fire (Barnabas: resizing
     *  triggered pull gestures). Parent detectors see touches in the
     *  Initial pass before the handles can consume them, hence the flag.
     *  v11 BUG FIX: after editing a widget, NOTHING worked (no settings,
     *  no page swipe, no gestures). Root cause: the old DisposableEffect
     *  captured the delegated `resizeMode` state, so on dispose it read
     *  the NEW value (false, already set by Done) and never cleared the
     *  flag. The flag now has explicit set/clear with a timestamp and a
     *  watchdog: any read after 90s auto-clears, and clearAll() runs on
     *  resume / home intent / page change / back. */
    @Volatile private var resizingSince: Long = 0L
    @Volatile private var draggingSince: Long = 0L
    val widgetResizing: Boolean
        get() {
            val since = resizingSince
            if (since == 0L) return false
            if (System.currentTimeMillis() - since > 90_000L) { resizingSince = 0L; return false }
            return true
        }
    val iconDragging: Boolean
        get() {
            val since = draggingSince
            if (since == 0L) return false
            if (System.currentTimeMillis() - since > 30_000L) { draggingSince = 0L; return false }
            return true
        }
    fun setWidgetResizing(v: Boolean) {
        resizingSince = if (v) System.currentTimeMillis() else 0L
        if (!v) { editingOwners.clear(); widgetEditing = false }
    }
    /** Clear only drag state (page turns must not clear widget editing). */
    fun clearDragging() { draggingSince = 0L; dragging = false }
    fun setIconDragging(v: Boolean) {
        draggingSince = if (v) System.currentTimeMillis() else 0L
        dragging = v
    }
    // v55 ROOT CAUSE (Barney video: page edit randomly triggered
    // while swiping to the App Library): during a book-strip swipe
    // the page content moves WITH the finger, so child long-press
    // detectors (widget host view timer, icon drag-after-long-press)
    // see a locally stationary touch and fire mid-swipe — their
    // local coordinates never pass touch slop because the element
    // travels under the finger. The strip/pager now raises this
    // flag the moment a horizontal page drag passes slop; every
    // long-press entry point checks it at fire time. The 400ms
    // tail covers a timer that started during the swipe but fires
    // just after release; a genuine long-press begun after the
    // swipe fires 450ms+ after its own down, past the tail.
    @Volatile private var swipingSince: Long = 0L
    @Volatile private var swipeEndedAt: Long = 0L
    val pageSwiping: Boolean
        get() {
            val since = swipingSince
            if (since != 0L &&
                System.currentTimeMillis() - since > 10_000L) {
                swipingSince = 0L; return false }
            return since != 0L
        }
    fun setPageSwiping(v: Boolean) {
        if (v) { if (swipingSince == 0L)
            swipingSince = System.currentTimeMillis() }
        else if (swipingSince != 0L) {
            swipingSince = 0L
            swipeEndedAt = System.currentTimeMillis() }
    }
    /** True when a long-press firing NOW belongs to a page swipe,
     *  not a stationary press: suppress page-edit entry. */
    fun longPressSuppressed(): Boolean = pageSwiping ||
        System.currentTimeMillis() - swipeEndedAt < 400L
    // v61 (Barney: "page edit thinks I'm swiping to
    // scroll when I drag widget sideways"): ROOT CAUSE —
    // book strip and widget drag shared the same touch
    // slop; a horizontal widget drag passed the strip's
    // threshold first/simultaneously, the strip set
    // pageSwiping, and the widget detector's
    // !pageSwiping condition then refused the drag.
    // Fix: pointer DOWN on a widget/clock in page edit
    // claims the gesture immediately (before movement);
    // strip/pager yield to the claim, drag owns the
    // touch until drop/cancel (iconDragging takes over
    // at session start). Page swipe in edit still works
    // from empty areas/icons as before.
    var editDragClaim by androidx.compose.runtime.mutableStateOf(false)
        private set
    @Volatile private var claimSince: Long = 0L
    fun claimEditDrag(v: Boolean) {
        claimSince = if (v) System.currentTimeMillis() else 0L
        editDragClaim = v
    }
    val editDragClaimed: Boolean
        get() {
            val since = claimSince
            if (since == 0L) return false
            if (System.currentTimeMillis() - since > 30_000L) {
                claimSince = 0L; editDragClaim = false; return false }
            return true
        }
    fun clearAll() {
        resizingSince = 0L; draggingSince = 0L
        claimSince = 0L; editDragClaim = false
        swipingSince = 0L
        editingOwners.clear()
        editingWidgetId = null
        widgetEditing = false; dragging = false
    }
}


/**
 * v15 canonical page geometry — Barney's clarification: ALL elements of a
 * page, ratios included, scale consistently across cover/inner,
 * portrait/landscape and book/full, so a page looks like the same page
 * everywhere.
 *
 * One logical page is defined in cell-width units: fixed side/top/bottom
 * padding, a fixed header band (same height on every user page — the
 * clock only draws on page 1, the band is reserved everywhere), fixed
 * cell aspect (width : height = 1 : 1.18), icon = 0.88 cell widths
 * (v16 Duo proportions), label type = 0.20 x icon, clock type from the same scale. The whole
 * page is then fitted UNIFORMLY (one scale factor, min of width-fit and
 * height-fit) into whatever viewport the surface offers and centred.
 * Nothing is stretched per-axis and no element has its own per-screen
 * size: cover, inner portrait, inner landscape half and book half all
 * show the identical page at a different overall scale.
 */
@Immutable
data class PageMetrics(
    val columns: Int, val rows: Int,
    val cellWidthDp: Float, val cellHeightDp: Float,
    val iconSizeDp: Float, val labelSp: Float,
    val widgetPadVDp: Float = 0f,
    val headerHeightDp: Float, val pageWidthDp: Float,
    val pageHeightDp: Float, val scale: Float,
    val sidePadDp: Float, val topPadDp: Float, val headerGapDp: Float
)

/** v32.1 layout styles (Barney 19:01): metrics only — grid
 *  dimensions/placements never change per surface, so rotating
 *  cannot re-home pins. All values sanitised finite/positive. */
enum class PageLayoutStyle(val cellCapDp: Float, val aspect: Float,
                           val iconCapDp: Float) {
    // v36 (Barney): v35's icon/alignment changes reverted to
    // v34 — inner surfaces scale up again (tablet / portrait
    // caps + aspects as v32.1-v34), outer canonical unchanged.
    Canonical(82f, 1.26f, 66f),
    Tablet(118f, 1.08f, 72f),
    PortraitBook(110f, 1.12f, 80f),
    PortraitFull(96f, 1.32f, 72f)
}

fun pageMetrics(viewportWidthDp: Float, viewportHeightDp: Float,
                columns: Int, rows: Int, showClock: Boolean,
                showLabels: Boolean, showWeather: Boolean = false,
                showGlance: Boolean = false,
                style: PageLayoutStyle = PageLayoutStyle.Canonical): PageMetrics {
    // v31.1: v31 layout-metric parameters reverted to the
    // v30.2/v29 canonical page. Finite-viewport guard kept:
    // a bad first frame must never yield NaN sizes.
    val vw = if (viewportWidthDp.isFinite() && viewportWidthDp > 0f)
        viewportWidthDp else 360f
    val vh = if (viewportHeightDp.isFinite() && viewportHeightDp > 0f)
        viewportHeightDp else 640f
    // v118 (David 10x9 grid, 7x5 weather widget
    // clipped): canonicalGrid allows 10 columns but
    // metrics clamped to 8, inflating every cell —
    // grid box and widget footprint overflowed the
    // page and the provider was told a size larger
    // than the visible host. Metrics must honour
    // the full grid range the settings offer.
    val cols = columns.coerceIn(3, 10); val rws = rows.coerceIn(3, 9)
    // v16 Duo proportions (Barney's iPhone Duo reference): the page
    // fills its viewport like Duo — slimmer page padding, a header
    // band sized to the clock lines actually shown (v15 reserved a
    // fixed 2.45 cells yet the weather+glance lines still overflowed
    // it and the battery line was clipped by the grid), tighter cell
    // aspect and a much larger icon fraction (0.72 -> 0.82 of the
    // cell). Same canonical ratios on every surface; only the
    // uniform scale changes. Cell width is capped so the inner
    // portrait page does not balloon past Duo icon sizes.
    // v21: slimmer page padding + taller cells so home icons can
    // grow again without labels clipping (icon 0.88 -> 0.94 cells).
    val sidePadCells = 0.10f
    // v23 (Barney's suggestion, evaluated): more padding above and
    // under the page. The icon/folder tile itself is already square;
    // the elongation read came from the tall 1.26 cell + empty
    // folder half. Extra top/bottom padding gives the grid air and
    // slightly shrinks icons on height-fit surfaces (landscape /
    // book halves), which softens that tall-cell look without
    // touching label fit. 0.08 -> 0.22 top, 0.06 -> 0.22 bottom.
    val topPadCells = 0f // v28: page top inset = measured dock-frame top, so no extra pad — clock/grid top exactly level with dock frame
    val headerCells = when {
        // v23 (Barney): no clock on the page = NO gap held for it;
        // the grid reclaims the whole header band.
        !showClock -> 0f
        showWeather && showGlance -> 2.15f
        showGlance -> 1.70f
        showWeather -> 1.50f
        else -> 1.10f
    }
    val gapCells = if (showClock) 0.06f else 0f
    val cellAspect = style.aspect.coerceIn(0.9f, 1.6f)
    val bottomPadCells = 0.38f
    val totalWidthCells = cols + sidePadCells * 2f
    val totalHeightCells = topPadCells + headerCells + gapCells +
        rws * cellAspect + bottomPadCells
    // v26 (Barney: icons way too huge — 5x6 inner portrait and
    // 4x5 generally): cell cap 100 -> 82dp and icon fraction
    // 0.94 -> 0.78 of the cell (0.82 without labels). Max icon is
    // now ~64dp instead of ~94dp; typical 4x5 cover icon ~62dp,
    // 5x6 inner portrait no longer balloons. Labels keep their
    // reserved line in the 1.26-aspect cell.
    // v30.2 REVERT to v29 uniform fit: v30's per-axis cell
    // sizing (and v30.1's hardening of it) is removed wholesale
    // after the v30/v30.1 launch crash-loop. One scale factor,
    // min of width-fit and height-fit, cell cap 82dp (v26).
    val cap = style.cellCapDp.coerceIn(48f, 140f)
    val base = minOf(vw / totalWidthCells,
        vh / totalHeightCells).coerceIn(24f, cap)
        .let { if (it.isFinite()) it else 64f }
    val cellW = base
    val cellH = base * cellAspect
    val icon = (base * if (showLabels) 0.78f else 0.82f)
        .coerceAtMost(style.iconCapDp.coerceIn(40f, 96f))
    // v102 (Barney): icons aligned with same-span
    // widgets at BOTH ends. Icon column content height
    // C ~ 1.278 x icon (tile + label pad + label line);
    // icons centre in their cell and the widget's
    // vertical pad is half the cell slack, so first
    // icon top = widget top and last label bottom =
    // widget bottom for any span.
    val iconContentDp = if (showLabels) icon * 1.278f
        else icon
    val widgetPadV = ((cellH - iconContentDp) / 2f)
        .coerceAtLeast(cellW * 0.06f)
    return PageMetrics(
        columns = cols, rows = rws,
        widgetPadVDp = widgetPadV,
        cellWidthDp = cellW, cellHeightDp = cellH,
        iconSizeDp = icon, labelSp = icon * 0.19f,
        headerHeightDp = base * headerCells,
        pageWidthDp = base * totalWidthCells,
        pageHeightDp = base * totalHeightCells,
        scale = base / 84f, // 84dp cell = the reference design size
        sidePadDp = base * sidePadCells,
        topPadDp = base * topPadCells,
        headerGapDp = base * gapCells)
}

/** Canonical grid for "auto": the same columns/rows on every surface.
 *  (v14 auto derived columns from the surface width, so the same page
 *  reflowed between cover, inner and book halves.) */
/** v51 (Barney): Discover defaults to News +
 *  Entertainment. A stored choice always wins; the old
 *  discoverPage boolean only still means "off" when it
 *  was explicitly stored false. Fresh installs (and
 *  installs that never chose a mode) get "combined";
 *  "social" (v23/v24) still migrates to "entertainment". */
/** v202 Item U (rule consolidation): THE
 *  left-slot page-type predicate. The left
 *  slot (page code -2) holds a PAGE only in
 *  widgets mode; in the Discover variants it
 *  holds a non-page surface, and in off mode
 *  it holds nothing. Every implementation
 *  of the v23 page-edit exclusion rule —
 *  the pager settle-bounce, the edit-entry
 *  turn, the edit frame, the book-strip
 *  clamp (bookEditMinIndex) — and every
 *  "which content lives at -2" decision
 *  (HomePage vs DiscoverPage, the Discover
 *  visibility gate, the toolbar's Widget
 *  target) routes through this ONE
 *  predicate, so the implementations can
 *  never drift apart again: the D1 edit
 *  trap was one site keying on slot
 *  occupancy while the others keyed on
 *  type. Pure. (Settings' own mode-value
 *  dispatch — the mode picker and its
 *  preview — compares the setting's value
 *  for its own UI and is deliberately not
 *  a consumer.) */
fun leftSlotIsWidgetsPage(leftPageMode: String): Boolean =
    leftPageMode == "widgets"

/** v202 Item U (audit D4): the page the
 *  page-edit session is ADDRESSING. The
 *  Widgets page (-2) when it is the left
 *  page AND on screen during the edit
 *  session (the same visibility test the
 *  toolbar's Widget button already used);
 *  otherwise the current user page. Until
 *  now the edit context was currentUserPage
 *  (coerced >= 0 by construction), so while
 *  editing the Widgets page the toolbar's
 *  Arrange quietly auto-arranged a user
 *  page the user was not looking at. Pure. */
fun editContextPage(pageEdit: Boolean,
        visibleLogical: List<Int>,
        leftPageMode: String,
        currentUserPage: Int): Int =
    if (pageEdit &&
        leftSlotIsWidgetsPage(leftPageMode) &&
        visibleLogical.contains(-2)) -2
    else currentUserPage

fun defaultLeftPageMode(stored: String?,
                        discoverPageStored: Boolean?): String =
    when (stored) {
        "social" -> "entertainment"
        null -> if (discoverPageStored == false) "off"
                else "combined"
        else -> stored
    }

fun canonicalGrid(gridSize: String): Pair<Int, Int> {
    val preset = gridSize.split("x").mapNotNull { it.toIntOrNull() }
    return if (preset.size == 2)
        preset[0].coerceIn(3, 10) to preset[1].coerceIn(3, 9)
    else 4 to 5 // v23: default grid 4x5 (Barney)
}

/** v33 (Barney): TWO independent home-layout systems.
 *  1. Canonical — outer screen, book-style halves and inner
 *     portrait (book landscape) share the exact same grid and
 *     placements; inner portrait only scales/adjusts metrics.
 *  2. Full inner — with book style OFF, inner landscape is an
 *     independent 8x6 tablet layout and inner portrait is its
 *     rotated 6x8 counterpart. Placements are stored separately
 *     from Canonical (and portrait is seeded by transposing the
 *     landscape layout, so it starts as close as possible). */
enum class HomeLayoutSystem { Canonical, FullLandscape, FullPortrait,
    BottomDock }

/** v37 (Barney): bottom dock (where it is a CHOICE — outer
 *  screen, or inner landscape) gets its own independent 5x5
 *  layout set, filling the screen more.
 *  v39 (Barney): with bottom dock CHOSEN and book style on,
 *  inner portrait mirrors that same 5x5 set too, inheriting
 *  the outer screen's icons/placements (one shared store).
 *  Inner portrait only LOOKS bottom-dock when a side dock is
 *  chosen, so callers pass the user's dock CHOICE here, not
 *  the forced portrait position. Book off + inner portrait
 *  stays the rotated 6x8 full-inner layout, untouched. */
fun homeLayoutSystem(inner: Boolean, landscape: Boolean,
                     bookMode: Boolean,
                     bottomDock: Boolean = false): HomeLayoutSystem = when {
    bottomDock && (!inner || landscape || bookMode) ->
        HomeLayoutSystem.BottomDock
    inner && !bookMode && landscape -> HomeLayoutSystem.FullLandscape
    inner && !bookMode -> HomeLayoutSystem.FullPortrait
    else -> HomeLayoutSystem.Canonical
}

/** Grid for the independent systems; null = canonical grid.
 *  v46 (Barney): sizes are flexible (sliders in Settings /
 *  page edit), not fixed — the arguments are each system's
 *  stored "CxR", defaulting to the old fixed grids. */
fun fullInnerGrid(system: HomeLayoutSystem,
                  bottomDock: String = "5x5",
                  fullLandscape: String = "8x6",
                  fullPortrait: String = "6x8"): Pair<Int, Int>? =
    when (system) {
        HomeLayoutSystem.FullLandscape -> canonicalGrid(fullLandscape)
        HomeLayoutSystem.FullPortrait -> canonicalGrid(fullPortrait)
        HomeLayoutSystem.BottomDock -> canonicalGrid(bottomDock)
        HomeLayoutSystem.Canonical -> null
    }

private fun scaleCell(v: Int, from: Int, to: Int): Int =
    if (v < 0 || from <= 1) v.coerceAtMost(to - 1)
    else kotlin.math.round(v * (to - 1f) / (from - 1f)).toInt()
        .coerceIn(0, to - 1)

/** First full-inner landscape layout: canonical placements spread
 *  across 8x6 keeping their relative positions. Collisions/clock
 *  row are resolved by Prefs.ensurePlaced on first display. */
fun seedScaledPinned(canonical: List<PinnedApp>,
                     canonicalCols: Int, canonicalRows: Int,
                     toCols: Int, toRows: Int): List<PinnedApp> =
    canonical.map { pin ->
        if (pin.col < 0 || pin.row < 0) pin
        else pin.copy(col = scaleCell(pin.col, canonicalCols, toCols),
                      row = scaleCell(pin.row, canonicalRows, toRows)) }

fun seedFullLandscapePinned(canonical: List<PinnedApp>,
                            canonicalCols: Int,
                            canonicalRows: Int): List<PinnedApp> =
    seedScaledPinned(canonical, canonicalCols, canonicalRows, 8, 6)

/** v37: first bottom-dock layout — canonical placements
 *  spread across the independent 5x5 grid. */
fun seedBottomDockPinned(canonical: List<PinnedApp>,
                         canonicalCols: Int,
                         canonicalRows: Int): List<PinnedApp> =
    seedScaledPinned(canonical, canonicalCols, canonicalRows, 5, 5)

fun seedScaledWidgets(canonical: List<PlacedWidget>,
                      canonicalCols: Int, canonicalRows: Int,
                      toCols: Int, toRows: Int,
                      scaleRows: Boolean = false): List<PlacedWidget> =
    canonical.map { w ->
        val cols = kotlin.math.round(
            w.cols * toCols.toFloat() / canonicalCols.coerceAtLeast(1))
            .toInt().coerceIn(1, toCols)
        val rows = if (scaleRows) kotlin.math.round(
            w.rows * toRows.toFloat() / canonicalRows.coerceAtLeast(1))
            .toInt().coerceIn(1, toRows) else w.rows
        if (w.col < 0 || w.row < 0) w.copy(cols = cols, rows = rows, nativeCols = 0, nativeRows = 0)
        else w.copy(cols = cols, rows = rows,
            nativeCols = 0, nativeRows = 0,
            col = scaleCell(w.col, canonicalCols, toCols)
                .coerceAtMost(toCols - cols),
            row = scaleCell(w.row, canonicalRows, toRows)
                .coerceAtMost((toRows - rows).coerceAtLeast(0))) }

fun seedFullLandscapeWidgets(canonical: List<PlacedWidget>,
                             canonicalCols: Int,
                             canonicalRows: Int): List<PlacedWidget> =
    seedScaledWidgets(canonical, canonicalCols, canonicalRows, 8, 6)

fun seedBottomDockWidgets(canonical: List<PlacedWidget>,
                          canonicalCols: Int,
                          canonicalRows: Int): List<PlacedWidget> =
    seedScaledWidgets(canonical, canonicalCols, canonicalRows, 5, 5,
        scaleRows = true)

/** Rotated counterpart: transpose cells (8x6 <-> 6x8). */
fun transposePinned(list: List<PinnedApp>): List<PinnedApp> =
    list.map { if (it.col < 0 || it.row < 0) it
               else it.copy(col = it.row, row = it.col) }

fun transposeWidgets(list: List<PlacedWidget>): List<PlacedWidget> =
    list.map { w ->
        if (w.col < 0 || w.row < 0)
            w.copy(cols = w.rows.coerceIn(1, 12),
                   rows = w.cols.coerceIn(1, 12),
                   nativeCols = w.nativeRows,
                   nativeRows = w.nativeCols)
        else w.copy(col = w.row, row = w.col,
                    cols = w.rows.coerceIn(1, 12),
                    rows = w.cols.coerceIn(1, 12),
                    nativeCols = w.nativeRows,
                    nativeRows = w.nativeCols) }

/** v103 (Barney): layout inheritance, BOTH ways.
 *  Switching to a layout system that is not set up yet
 *  (side<->bottom dock, book<->fullscreen, any grid
 *  change where the layout key differs) inherits
 *  icons/folders/widgets from whichever layout IS
 *  populated — same page, position scaled to the new
 *  grid then nearest fitting cell/span, order
 *  preserved, clock cells reserved. Items that do
 *  not fit spill to a following page (pagesNeeded
 *  grows, caller adds the page) rather than dropping
 *  or overlapping; a widget span shrinks only as a
 *  last resort before spilling unplaced. Existing
 *  set-up layouts are never touched (caller checks).
 *  Pure, tested. */
data class InheritedLayout(
    val pinned: List<PinnedApp>,
    val widgets: List<PlacedWidget>,
    val pagesNeeded: Int)

fun inheritLayout(srcPinned: List<PinnedApp>,
                  srcWidgets: List<PlacedWidget>,
                  srcCols: Int, srcRows: Int,
                  dstCols: Int, dstRows: Int,
                  clockPage: Int = -1,
                  clockRow: Int = 0,
                  maxPages: Int = 8): InheritedLayout {
    val sc = srcCols.coerceAtLeast(1)
    val sr = srcRows.coerceAtLeast(1)
    val dc = dstCols.coerceAtLeast(1)
    val dr = dstRows.coerceAtLeast(1)
    val occupied = mutableMapOf<Int,
        MutableSet<Pair<Int, Int>>>()
    fun occ(page: Int): MutableSet<Pair<Int, Int>> =
        occupied.getOrPut(page) {
            val set = mutableSetOf<Pair<Int, Int>>()
            if (page == clockPage && dr >= 2) {
                val r0 = clockRow.coerceIn(0, dr - 2)
                for (c in 0 until dc)
                    for (r in r0 until r0 + 2) set += c to r
            }
            set
        }
    fun scaled(v: Int, from: Int, to: Int): Int =
        if (v < 0) 0 else kotlin.math.round(
            v * (to - 1f) / (from - 1f).coerceAtLeast(1f))
            .toInt().coerceIn(0, to - 1)
    var pagesNeeded = 1
    // Widgets first (hardest to fit), in reading
    // order; output keeps the original list order.
    val placedWidgets = HashMap<Int, PlacedWidget>()
    val widgetOrder = srcWidgets.withIndex().sortedWith(
        compareBy({ it.value.page },
            { it.value.row }, { it.value.col }))
    for ((index, w) in widgetOrder) {
        var cols = kotlin.math.round(
            w.cols * dc.toFloat() / sc).toInt()
            .coerceIn(1, dc)
        var rows = kotlin.math.round(
            w.rows * dr.toFloat() / sr).toInt()
            .coerceIn(1, dr)
        val wantCol = scaled(w.col, sc, dc)
            .coerceAtMost(dc - cols)
        val wantRow = scaled(w.row, sr, dr)
            .coerceAtMost((dr - rows).coerceAtLeast(0))
        var placed: PlacedWidget? = null
        // Same page first, then spill forward; shrink
        // the span only if no page can take it whole.
        while (placed == null) {
            for (page in w.page.coerceAtLeast(0) until
                maxPages.coerceAtLeast(1)) {
                val cell = nearestFreeCell(occ(page),
                    dc, dr,
                    if (page == w.page) wantCol else 0,
                    if (page == w.page) wantRow else 0,
                    cols, rows)
                if (cell != null) {
                    placed = w.copy(page = page,
                        cols = cols, rows = rows,
                        nativeCols = 0, nativeRows = 0,
                        col = cell.first, row = cell.second)
                    for (c in cell.first until
                        cell.first + cols)
                        for (r in cell.second until
                            cell.second + rows)
                            occ(page) += c to r
                    pagesNeeded = maxOf(pagesNeeded,
                        page + 1)
                    break
                }
            }
            if (placed == null) {
                if (cols > 1) cols--
                else if (rows > 1) rows--
                else {
                    // Never drop: unplaced on the last
                    // page, ensurePlaced homes it.
                    val page = (maxPages - 1)
                        .coerceAtLeast(0)
                    placed = w.copy(page = page,
                        cols = 1, rows = 1,
                        col = -1, row = -1)
                    pagesNeeded = maxOf(pagesNeeded,
                        page + 1)
                }
            }
        }
        placedWidgets[index] = placed
    }
    val placedPins = HashMap<Int, PinnedApp>()
    val pinOrder = srcPinned.withIndex().sortedWith(
        compareBy({ it.value.page },
            { it.value.row }, { it.value.col }))
    for ((index, pin) in pinOrder) {
        val wantCol = scaled(pin.col, sc, dc)
        val wantRow = scaled(pin.row, sr, dr)
        var placed: PinnedApp? = null
        for (page in pin.page.coerceAtLeast(0) until
            maxPages.coerceAtLeast(1)) {
            val cell = nearestFreeCell(occ(page), dc, dr,
                if (page == pin.page) wantCol else 0,
                if (page == pin.page) wantRow else 0)
            if (cell != null) {
                placed = pin.copy(page = page,
                    col = cell.first, row = cell.second)
                occ(page) += cell
                pagesNeeded = maxOf(pagesNeeded, page + 1)
                break
            }
        }
        if (placed == null) {
            val page = (maxPages - 1).coerceAtLeast(0)
            placed = pin.copy(page = page, col = -1, row = -1)
            pagesNeeded = maxOf(pagesNeeded, page + 1)
        }
        placedPins[index] = placed
    }
    return InheritedLayout(
        pinned = srcPinned.indices.map { placedPins[it]!! },
        widgets = srcWidgets.indices.map {
            placedWidgets[it]!! },
        pagesNeeded = pagesNeeded)
}

/** v34 (Barney): App Library proportions are the OUTER screen's
 *  everywhere — same target tile width on inner/book/portrait,
 *  so category height vs the (fixed-size) dock matches the
 *  outer screen he likes. Columns derive from width only. */
fun libraryTileColumns(contentWidthDp: Float): Int {
    val w = if (contentWidthDp.isFinite() && contentWidthDp > 0f)
        contentWidthDp else 360f
    return (w / 148f).toInt().coerceIn(2, 6)
}

/** v71 (Dávid): app-grid geometry from the ACTUAL grid
 *  width. The old maths derived columns from the Library
 *  content width (before its 26dp side padding) and
 *  clamped to a minimum of 4, while AppIcon stayed a
 *  fixed 62dp with a 92dp label. On a slab with a side
 *  dock that left ~43dp cells for 62dp icons: squashed,
 *  clipped hexagon-ish icons and truncated labels.
 *  Bottom dock had the full width, so it looked fine.
 *  Now: start from the desired column count, drop
 *  columns until each cell is at least 60dp, and scale
 *  the icon/label to the cell. Layouts that already fit
 *  keep their columns. Pure, unit-tested.
 *  Grid chrome: 12dp content padding each side, 6dp
 *  column spacing (AppGrid / folder grid). */
data class AppGridLayout(val columns: Int, val cellDp: Float,
                         val iconDp: Float, val labelDp: Float)

fun appGridLayout(availableWidthDp: Float,
                  desiredColumns: Int): AppGridLayout {
    val w = if (availableWidthDp.isFinite() &&
        availableWidthDp > 0f) availableWidthDp else 360f
    var cols = desiredColumns.coerceIn(2, 9)
    fun cell(c: Int) = (w - 24f - 6f * (c - 1)) / c
    while (cols > 2 && cell(cols) < 60f) cols--
    val cellDp = cell(cols).coerceAtLeast(40f)
    return AppGridLayout(
        columns = cols,
        cellDp = cellDp,
        iconDp = minOf(62f, cellDp - 6f).coerceAtLeast(40f),
        // Labels may use the spacing either side, never
        // the old fixed 92dp that overlapped neighbours
        // in narrow cells.
        labelDp = minOf(92f, cellDp + 12f))
}

/** v71 (Dávid): dock slot priority. The old capacity
 *  maths reserved 2 slots for recents FIRST
 *  (favCount = capacity - 2), so on a slab bottom dock
 *  (maxExtent ~218dp beside the search pill, capacity
 *  3) only 1 pinned app showed and the 2 recents took
 *  the rest — "the apps set for the dock are not shown
 *  if the dock is at the bottom, only the recent apps".
 *  Now pinned/dock-set apps always show first (all of
 *  them, icons shrink to fit); recents only fill what
 *  is left, and only while icons stay >= 38dp (v72:
 *  measured against the real intrinsic icon width,
 *  see dockIconFitDp). Side dock (tall rail) normally
 *  fits 5 + 2 unchanged.
 *  Returns (favourites shown, recents shown).
 *  Pure, unit-tested. */
/** v93 (Barney): no dock duplicates, whatever the
 *  reason an app is there. Priority pinned >
 *  smart-fill/suggested > recents: a pinned app is
 *  never suggested or shown as recent, a suggested
 *  app never also shows as recent (and vice versa —
 *  suggested wins the slot). Callers over-fetch
 *  candidates so a skipped duplicate is replaced by
 *  the next app on that list, not an empty slot.
 *  Identity is the package (two launcher entries /
 *  profiles of one app still read as a duplicate);
 *  pinned folders are distinct by folder id, and
 *  apps inside a pinned folder count as pinned via
 *  [pinnedMemberKeys] (their appKeys). Also dedupes
 *  within each list and guards stale async fill /
 *  recents computed before a pin changed. Pure. */
data class DockDeduped(val pinned: List<AppEntry>,
                       val suggested: List<AppEntry>,
                       val recents: List<AppEntry>)
fun dedupeDockApps(pinned: List<AppEntry>,
                   suggested: List<AppEntry>,
                   recents: List<AppEntry>,
                   suggestedSlots: Int,
                   recentSlots: Int,
                   pinnedMemberKeys: Set<String> = emptySet()):
        DockDeduped {
    fun identity(app: AppEntry) =
        if (app.packageName == "folder") appKey(app)
        else app.packageName
    val seen = mutableSetOf<String>()
    val cleanPinned = pinned.filter { seen.add(identity(it)) }
    // Folder members are already in the dock (inside
    // the folder) — never suggest/recent them either.
    pinnedMemberKeys.forEach { seen += it.substringBefore('/') }
    // Only apps actually shown claim their identity:
    // an over-fetched suggested candidate past the
    // slot count must not block itself from recents.
    fun claim(candidates: List<AppEntry>, slots: Int):
            List<AppEntry> {
        val out = mutableListOf<AppEntry>()
        for (app in candidates) {
            if (out.size >= slots.coerceAtLeast(0)) break
            if (seen.add(identity(app))) out += app
        }
        return out
    }
    val cleanSuggested = claim(suggested, suggestedSlots)
    val cleanRecents = claim(recents, recentSlots)
    return DockDeduped(cleanPinned, cleanSuggested,
        cleanRecents)
}

/** v94 (Barney: dock recents did not match the
 *  system recents — Settings/Browser shown while
 *  My Files/Muse/Messenger were the actual recent
 *  apps). Root causes: usage recents were capped
 *  at 10 packages BEFORE pinned/suggested/
 *  non-launchable filtering, so the true recents
 *  could be cut and stale locally-tracked launches
 *  filled the slots; and callers passed the whole
 *  over-fetched smart-fill candidate pool (+8) as
 *  "favourites", blocking apps that were never
 *  actually shown as suggested. Now usage + local
 *  launches merge by real timestamp, filtering
 *  happens before the cap, and only pinned apps
 *  are excluded here (dedupeDockApps still skips
 *  shown suggested). Local entries without a
 *  timestamp (pre-v94) count as old filler after
 *  usage recents; with no usage access they keep
 *  their stored order. Pure, unit-tested. */
fun mergeRecentPackages(
    usage: List<Pair<String, Long>>,
    local: List<Pair<String, Long>>,
    excluded: Set<String>,
    launchable: Set<String>,
    max: Int): List<String> {
    val latest = mutableMapOf<String, Long>()
    for ((pkg, at) in usage + local)
        if (at > (latest[pkg] ?: Long.MIN_VALUE))
            latest[pkg] = at
    val ordered = if (usage.isEmpty())
        local.map { it.first } +
            latest.keys.sortedByDescending { latest[it] }
    else latest.keys.sortedByDescending { latest[it] }
    return ordered.distinct()
        .filter { it in launchable && it !in excluded }
        .take(max.coerceAtLeast(0))
}

/** v93 (Barney: uninstall did nothing): route for
 *  long-press Uninstall. Root cause was the missing
 *  REQUEST_DELETE_PACKAGES permission — Android
 *  silently refuses ACTION_DELETE without it and the
 *  old catch swallowed the failure. System apps and
 *  other-profile apps cannot be uninstalled this
 *  way, so they route to App info (where Android
 *  offers disable/uninstall-updates if allowed)
 *  instead of pretending. Pure, unit-tested. */
enum class UninstallRoute { DELETE, APP_INFO }
fun uninstallRoute(isSystemApp: Boolean,
                   isMainUser: Boolean): UninstallRoute =
    if (!isSystemApp && isMainUser)
        UninstallRoute.DELETE else UninstallRoute.APP_INFO

fun dockSlotCounts(favouriteCount: Int, recentCount: Int,
                   maxExtentDp: Int,
                   vertical: Boolean = false): Pair<Int, Int> {
    val favs = favouriteCount.coerceIn(0, 5)
    val extent = maxExtentDp.coerceAtLeast(80)
    var recs = 0
    while (recs < minOf(recentCount, 2) &&
        dockIconFitDp(favs + recs + 1, extent,
            divider = true, vertical = vertical) >=
            // v75 (Barney): bottom dock thickness over
            // recents — recents only when icons stay
            // big; side rail keeps the old threshold.
            if (vertical) 38f else 48f)
        recs++
    return favs to recs
}

/** v72 (Barney screenshot: last dock icon clipped/
 *  distorted, others full circles): AppIcon and
 *  FolderIcon carry 5% horizontal padding each side,
 *  so a dock icon's intrinsic width is iconSize x
 *  1.10 — but the v71 fit maths divided the extent
 *  by the bare icon size. The Row's intrinsic width
 *  overflowed its constraint by ~10% of every icon
 *  and Compose starved the LAST child, squeezing it
 *  against the dock's rounded end. Fit against the
 *  real intrinsic size. Chrome: 20dp dock padding,
 *  6dp gaps between every child (the divider is a
 *  child too), divider itself 3dp. Vertical dock:
 *  icon height has no padding factor. Pure. */
fun dockIconFitDp(total: Int, maxExtentDp: Int,
                  divider: Boolean,
                  vertical: Boolean = false): Float {
    if (total <= 0) return 54f
    val children = total + if (divider) 1 else 0
    val chrome = 20f + 6f * (children - 1) +
        if (divider) 3f else 0f
    val perIcon = if (vertical) 1f else 1.10f
    return (maxExtentDp - chrome) / (total * perIcon)
}

/** v72: the dock icon size DockBar actually renders
 *  (count cap + fit), shared with the search-pill
 *  anchor maths so home/Library pill position and
 *  dock height can never drift apart again. */
fun dockIconSizeDp(total: Int, maxExtentDp: Int,
                   divider: Boolean,
                   vertical: Boolean = false): Float {
    if (total <= 0) return 54f
    val cap = when { total <= 3 -> 62f
        total <= 5 -> if (vertical) 58f else 64f
        else -> 54f }
    return minOf(cap, dockIconFitDp(total, maxExtentDp,
        divider, vertical).coerceIn(32f,
            if (vertical) 58f else 64f))
}

/** v76 (Barney screenshots): ONE bottom dock band
 *  geometry for home/Library/Discover/category AND
 *  the taskbar overlay. Root cause of the mismatch:
 *  on home the 104dp search pill drove the container
 *  height and lifted the dock; on Library the pill is
 *  a separate overlay, so the dock sat 14dp lower
 *  (the placement Barney prefers) and the home dock
 *  covered the page indicator. Now the band is fixed:
 *  pill 104 tall, dock surface fixed 92 tall, dock
 *  bottom 12dp from the screen edge, pill lowered to
 *  bottom 6dp so both share one centre line (58dp).
 *  Band top = 110dp; page indicator sits above it. */
const val SEARCH_PILL_HEIGHT_DP = 104f
const val BOTTOM_DOCK_HEIGHT_DP = 92f
const val BOTTOM_DOCK_BOTTOM_DP = 12f
const val BOTTOM_PILL_BOTTOM_DP = 6f
const val BOTTOM_BAND_TOP_DP = 110f
const val SIDE_RAIL_WIDTH_DP = 92f
const val SIDE_PILL_BOTTOM_DP = 14f
/** v128 (Barney video/screenshot: taskbar dock
 *  background stretched beside the Library): the
 *  exact intrinsic extent home DockBar wraps to —
 *  10dp padding each side, 6dp gaps, 3dp divider,
 *  icon intrinsic width x1.10, fused section
 *  78dp tall (side) / 70dp wide (bottom) plus its
 *  divider. The taskbar copy is requiredSize()d
 *  to this, so no rail/Library window constraint
 *  can stretch its background; icon size itself
 *  is unchanged (dockIconSizeDp). Pure. */
fun taskbarDockExtentDp(total: Int, iconSizeDp: Float,
                        divider: Boolean, fused: Boolean,
                        vertical: Boolean): Pair<Float, Float> {
    val dividers = (if (divider) 1 else 0) +
        (if (fused) 1 else 0)
    val children = total + dividers +
        (if (fused) 1 else 0)
    val gaps = if (children > 1)
        6f * (children - 1) else 0f
    return if (vertical) {
        val w = 20f + maxOf(iconSizeDp * 1.10f,
            if (fused) 36f else 0f, 32f)
        val h = 20f + total * iconSizeDp + gaps +
            dividers * 3f + if (fused) 78f else 0f
        w to h
    } else {
        val w = 20f + total * iconSizeDp * 1.10f +
            gaps + dividers * 3f +
            if (fused) 70f else 0f
        w to BOTTOM_DOCK_HEIGHT_DP
    }
}

fun bottomDockCentreDp(): Float =
    BOTTOM_DOCK_BOTTOM_DP + BOTTOM_DOCK_HEIGHT_DP / 2f
fun bottomPillCentreDp(): Float =
    BOTTOM_PILL_BOTTOM_DP + SEARCH_PILL_HEIGHT_DP / 2f

/** v77 (Barney screenshots): search pill FORM from
 *  App Library (full 54x104, circular buttons),
 *  POSITION from home (bottom 6dp). Root cause of
 *  the mismatch: the home band container was 104dp
 *  tall with 6dp bottom padding, squeezing the pill
 *  into 98dp (oval buttons); the Library pill was
 *  full-size but padded 14dp from the bottom. The
 *  band is now BOTTOM_BAND_TOP_DP (110 = 6 + 104)
 *  tall everywhere, so the pill is never squeezed
 *  and sits at the home position on every page.
 *  Dávid's search-button styles: "separate" (the
 *  original pill), "fused" (search section inside
 *  the dock surface after a separator), "hidden"
 *  (no visual buttons; search via gesture). Pure. */
fun searchStyleValid(style: String): Boolean =
    style in listOf("separate", "fused", "hidden")
/** Extent the fused search section consumes INSIDE
 *  the dock surface, beyond the icon-fit chrome
 *  (20dp padding + 6dp gaps + divider) that
 *  dockIconFitDp already accounts for: one more
 *  6dp gap + 3dp divider + 6dp gap + the section
 *  itself (vertical column 2x36 dots + 6dp gap =
 *  78dp tall in a side dock; 36dp wide in a bottom
 *  dock). v79 ROOT CAUSE (Barney screenshot: half
 *  the fused search buttons disappeared in a side
 *  dock — only the G dot visible, magnifier clipped
 *  by the dock's rounded end): v78 made the fused
 *  section vertical but icon sizing never reserved
 *  its height, so icons were sized for the whole
 *  rail extent and the column overflowed its
 *  container by ~93dp, Surface clipping the last
 *  dot. The v78 side reserve (118dp UNDER the dock)
 *  was also the wrong place — fused lives inside
 *  the dock, nothing sits below it. Pure. */
fun fusedSearchExtraDp(vertical: Boolean): Int =
    if (vertical) 93 else 51
/** Width the bottom dock must leave OUTSIDE its
 *  surface for search. Fused/hidden: nothing sits
 *  beside the dock (16dp = the band's side
 *  padding); the fused section's width is reserved
 *  inside the dock via fusedSearchExtraDp. */
fun bottomSearchReserveDp(style: String): Int =
    when (style) { "separate" -> 92
        else -> 16 }
/** Bottom reserve under a side dock for search.
 *  Separate: the pill below the dock. Fused/hidden:
 *  nothing below the dock — just the bottom margin
 *  (v79: fused height is reserved inside the dock
 *  column, see fusedSearchExtraDp). */
fun sideSearchReserveDp(style: String): Int =
    when (style) { "separate" -> 124
        else -> 24 }

/** v79 (Barney screenshots: taskbar handles too
 *  visible): handle geometry/alpha, at least as
 *  invisible as the capsule pancake (10x56dp,
 *  0.45 alpha fill, no frame, 0.75 grip dots) —
 *  in fact fainter and slimmer: no border, 0.30
 *  fill, 0.40 dots. The touch strip around it
 *  stays generous; only the visible sliver
 *  shrinks. Pure constants so a test guards the
 *  alpha against creeping back up. */
/** v118 (light scheme, dark wallpaper: Library
 *  labels black/unreadable, tiles white) gave the
 *  Library a real sheet backdrop and keyed its
 *  label colours to that sheet's luminance, via
 *  two pure helpers that lived here:
 *  labelDarkOnSurfaceLuminance (dark text only on
 *  a genuinely light surface, luminance > 0.45)
 *  and librarySheetBackdropAlpha (0.94 in light
 *  schemes, 0 in dark).
 *  v226 REMOVES both helpers with the backdrop
 *  itself: Barney ruled the Library gets Home's
 *  treatment — the wallpaper with the whitened
 *  wash over it, full-window — so AppLibraryPage
 *  paints no private sheet layer, and the label
 *  colours follow the Home text family instead
 *  (MainActivity: libraryLabelColor /
 *  libraryDimColor = homeText / homeDim). The
 *  v118 assertions on these helpers are
 *  re-oracled in V118Test (disclosed in the v226
 *  HANDOVER); the new behaviour is executed in
 *  V226Test. */

const val TASKBAR_HANDLE_FILL_ALPHA = 0.30f
const val TASKBAR_HANDLE_DOT_ALPHA = 0.40f
const val TASKBAR_HANDLE_SIDE_WIDTH_DP = 8f
const val TASKBAR_HANDLE_SIDE_HEIGHT_DP = 56f
const val TASKBAR_HANDLE_BOTTOM_WIDTH_DP = 56f
const val TASKBAR_HANDLE_BOTTOM_HEIGHT_DP = 8f

/** v83/v84 trigger sizes are superseded by v103
 *  (Barney video, outer screen, button navigation,
 *  Messenger): the bottom trigger window sat ABOVE
 *  the nav bar as a 165x34dp invisible slab centred
 *  exactly over the message field — taps on
 *  "Message" did nothing. The touch window is now
 *  only the handle strip itself with a small pad:
 *  bottom 76x20dp around a 56x8 handle, side 20x96
 *  around an 8x56 handle (the old 29x185 side strip
 *  was the same invisible-slab fault rotated).
 *  Everywhere else passes through to the app.
 *  Swipe-up/inward summon still works: the drag
 *  stream is captured by the window once the finger
 *  lands on the handle, even as it leaves the strip.
 *  Gesture-nav tap and zero-trigger-over-keyboard
 *  unchanged. Pure constants, test-guarded. */
const val TASKBAR_TRIGGER_SIDE_WIDTH_DP = 20
const val TASKBAR_TRIGGER_SIDE_HEIGHT_DP = 96
const val TASKBAR_TRIGGER_BOTTOM_WIDTH_DP = 76
const val TASKBAR_TRIGGER_BOTTOM_HEIGHT_DP = 20

/** v81 (Barney): capsule pancake shorter — visible
 *  sliver height (was 56dp) and its tap strip. */
const val PANCAKE_HEIGHT_DP = 40f
const val PANCAKE_TAP_HEIGHT_DP = 72f
/** v82 (Barney): capsule pancake only as visible
 *  as the taskbar trigger — same sliver width and
 *  alphas as the v79 handle (was 10dp / 0.45 fill /
 *  0.75 dots). Tap strip unchanged. */
const val PANCAKE_WIDTH_DP = TASKBAR_HANDLE_SIDE_WIDTH_DP
const val PANCAKE_FILL_ALPHA = TASKBAR_HANDLE_FILL_ALPHA
const val PANCAKE_DOT_ALPHA = TASKBAR_HANDLE_DOT_ALPHA

/** v240 (Barney, ruling 1B): the pancake strip box
 *  is PANCAKE_STRIP_WIDTH_DP wide x
 *  PANCAKE_TAP_HEIGHT_DP tall, but the VISIBLE
 *  sliver inside it is only PANCAKE_WIDTH_DP x
 *  PANCAKE_HEIGHT_DP — edge-aligned horizontally,
 *  centred vertically. The strip used to consume
 *  every press across the whole 36x72 box, so an
 *  invisible pad around the sliver (28dp wider,
 *  16dp above and below) ate taps meant for the
 *  page beneath — on the Library it covered Sort's
 *  dock-side end and the chips' lower band, and
 *  Edit/Sort read as dead with the capsule
 *  pancaked (Barney, on-device, v239). 1B: the
 *  pancake consumes ONLY a press that begins on
 *  the sliver's own bounds; every other press in
 *  the strip passes through untouched. The strip
 *  box itself does NOT shrink (that was 1A, not
 *  ruled) — layout, motion and the exclusion
 *  rects keep the settled geometry. Pure
 *  constants + gate, test-guarded (V240Test).
 *  v242 addendum: the gate's tested target is
 *  no longer the sliver's exact rectangle —
 *  see PANCAKE_TAP_REACH_DP below for the
 *  bounded margin and why it exists. The
 *  strip box and the pass-through property
 *  outside the target are unchanged. */
const val PANCAKE_STRIP_WIDTH_DP = 36f

/** v240: the sliver's left edge inside the strip
 *  box (dp). Edge-aligned: 0 on a left island,
 *  strip width minus sliver width on a right one. */
fun pancakeSliverLeftDp(islandLeft: Boolean): Float =
    if (islandLeft) 0f
    else PANCAKE_STRIP_WIDTH_DP - PANCAKE_WIDTH_DP

/** v240: the sliver's top edge inside the strip
 *  box (dp) — centred: (72 - 40) / 2 = 16. */
fun pancakeSliverTopDp(): Float =
    (PANCAKE_TAP_HEIGHT_DP - PANCAKE_HEIGHT_DP) / 2f

/** v242: the pancake's TESTED TAP TARGET — the
 *  sliver plus a named, bounded margin. These
 *  two constants are stated INDEPENDENTLY of
 *  the sliver constants above, on purpose:
 *  v240's gate tested exactly the sliver's own
 *  rectangle (derived from PANCAKE_WIDTH_DP /
 *  PANCAKE_HEIGHT_DP), and its test derived
 *  the expected region from the same source —
 *  so the test ratified the gate whatever it
 *  did, and the shipped target was faithful
 *  to the drawing and humanly untappable: a
 *  finger's reported centroid lands inward of
 *  the aim point at a bezel-flush target, so
 *  Barney's real sliver taps centred outside
 *  the 8dp band and the press was silently
 *  discarded (rig-measured on the Fold class:
 *  centre tap summons; -6dp inward DEAD on
 *  v240/v241, summoned on v239; effective
 *  summon area had fallen 2592dp² -> 320dp²).
 *
 *  The margin is a DELIBERATE, BOUNDED
 *  EXCEPTION to "nothing invisible consumes"
 *  (ruling 1B): an invisible pad around the
 *  sliver DOES consume again — but only this
 *  much, and no more:
 *  - REACH: a press counts if it begins
 *    within 20dp of the screen edge (the
 *    sliver is 8dp wide, so 12dp of inward
 *    margin — enough for a finger centroid
 *    aimed at the sliver from the bezel).
 *  - HEIGHT: 56dp tall, centred on the
 *    sliver (the sliver is 40dp, so 8dp of
 *    margin above and below).
 *  The size is set by the Library constraint,
 *  not by comfort: Sort's nearest point sits
 *  26dp from the screen edge (v240 audit), so
 *  the 20dp reach keeps 6dp of clearance —
 *  the target can never reach the chips.
 *  V242Test pins these numbers as literals,
 *  independently of the gate's own code. */
const val PANCAKE_TAP_REACH_DP = 20f
const val PANCAKE_TAP_TARGET_HEIGHT_DP = 56f

/** v242: the tap target's left edge inside the
 *  strip box (dp). Edge-anchored like the
 *  sliver: the target hugs the screen edge —
 *  strip width minus reach on a right island,
 *  0 on a left one. */
fun pancakeTapTargetLeftDp(islandLeft: Boolean): Float =
    if (islandLeft) 0f
    else PANCAKE_STRIP_WIDTH_DP - PANCAKE_TAP_REACH_DP

/** v242: the tap target's top edge inside the
 *  strip box (dp) — centred on the strip (and
 *  so on the sliver): (72 - 56) / 2 = 8. */
fun pancakeTapTargetTopDp(): Float =
    (PANCAKE_TAP_HEIGHT_DP -
        PANCAKE_TAP_TARGET_HEIGHT_DP) / 2f

/** The pancake gate (v240, ruling 1B; target
 *  redefined v242): does a press beginning at
 *  (xDp, yDp), in strip-box coordinates, land
 *  on the pancake's tested tap target — the
 *  visible sliver plus the bounded margin
 *  above? Only then is the press the
 *  pancake's to consume; from there the
 *  settled gestures (tap / inward swipe
 *  summon, long-press choice) run exactly as
 *  before. Any other press in the strip is
 *  left unconsumed and falls through to the
 *  page — in particular the Library chips,
 *  which sit 6dp beyond the target's reach. */
fun pancakeConsumesPress(xDp: Float, yDp: Float,
                         islandLeft: Boolean): Boolean {
    val left = pancakeTapTargetLeftDp(islandLeft)
    val top = pancakeTapTargetTopDp()
    return xDp >= left && xDp < left + PANCAKE_TAP_REACH_DP &&
        yDp >= top && yDp < top + PANCAKE_TAP_TARGET_HEIGHT_DP
}

/** v95 (Barney): the dock's ACTUAL position on
 *  this surface. Inner portrait permanently uses
 *  the bottom dock (v13) whatever Left/Right/Bottom
 *  was chosen for the other surfaces, so anything
 *  copying the dock — taskbar trigger, slide,
 *  summoned bar, capsule side, search origin —
 *  must resolve through here, never read the raw
 *  chosen position. Pure. */
fun effectiveDockPosition(chosen: String,
                          inner: Boolean,
                          landscape: Boolean): String =
    if (inner && !landscape) "bottom" else chosen

/** v90 (Barney): summoning is automatic, no
 *  setting to get wrong. v118 (Barney): tap AND
 *  swipe both summon everywhere. The bottom
 *  handle sits above the gesture/navigation bar
 *  (v117), so swipe-up FROM THE HANDLE is ours;
 *  swipe-up from the very edge below it stays
 *  the system home gesture — no fight. Pure. */
fun taskbarSwipeSummonAllowed(dockPosition: String,
        gestureNavigation: Boolean): Boolean = true

fun taskbarTapSummonAllowed(dockPosition: String,
        gestureNavigation: Boolean): Boolean = true

/** v104 (Barney): one continuous swipe in from the
 *  taskbar trigger summons the bar and, if the same
 *  gesture keeps travelling inward past the dock
 *  rail, opens the App Library straight away. A tap
 *  summon never does this (no travel). v118: bottom
 *  swipe-up from the handle (above gesture bar)
 *  summons too; edge swipe stays system home.
 *  Returns 0 = nothing, 1 = summon taskbar,
 *  2 = summon + open Library. Pure. */
fun taskbarSwipeStage(dockPosition: String,
        gestureNavigation: Boolean,
        inwardDp: Float, crossDp: Float): Int {
    if (!taskbarSwipeSummonAllowed(dockPosition,
            gestureNavigation)) return 0
    if (crossDp > 24f && crossDp > inwardDp) return 0
    val summonAt = if (dockPosition == "bottom") 3f else 6f
    return when {
        inwardDp >= 72f -> 2
        inwardDp >= summonAt -> 1
        else -> 0 }
}

/** v104 (Barney screenshot): Configure showed for
 *  the built-in Clock and did nothing. Only a real
 *  AppWidget (positive host id) whose provider
 *  configure activity exists, is enabled and is
 *  exported (launchable by us) gets the button.
 *  Built-ins (Clock -777, Suggested <= -100000)
 *  never do. Pure. */
/** v104 (Barney: push/dodge amazing but folder
 *  creation lost): centre-drop vs push
 *  disambiguation. Ghost centre within the middle
 *  of an occupied cell = folder target (occupant
 *  stays put, no dodge preview); nearer the cell
 *  edge = push/swap (occupant dodges). Fractions of
 *  cell size from the cell centre. Pure. */
fun folderCentreDrop(dxFrac: Float, dyFrac: Float): Boolean =
    kotlin.math.abs(dxFrac) < 0.34f &&
        kotlin.math.abs(dyFrac) < 0.34f

fun widgetConfigureOffered(widgetId: Int,
        hasConfigureActivity: Boolean,
        activityEnabled: Boolean,
        activityExported: Boolean): Boolean =
    widgetId > 0 && hasConfigureActivity &&
        activityEnabled && activityExported

/** v90: AOSP navigation_mode values. 0 = 3-button,
 *  1 = 2-button, 2 = gesture. Anything else is
 *  unknown -> null, caller falls back. Pure. */
fun gestureNavigationFromMode(mode: Int): Boolean? =
    when (mode) { 0, 1 -> false; 2 -> true; else -> null }

/** v85 (Barney video: side taskbar summoned over
 *  the Messenger keyboard, overlapping keys and the
 *  send area): keyboard-open decision from the IME
 *  bottom inset. A real keyboard is well over
 *  100dp; 24dp catches it early in the open
 *  animation and releases it as it closes, while
 *  ignoring stray small insets. Pure. */
const val TASKBAR_IME_OPEN_THRESHOLD_DP = 24
fun taskbarImeOpen(imeBottomInsetDp: Int): Boolean =
    imeBottomInsetDp >= TASKBAR_IME_OPEN_THRESHOLD_DP

/** v91 (Barney: keyboard hides pop-up menus in
 *  other apps — was it us? Yes, likely: v86's probe
 *  set FLAG_ALT_FOCUSABLE_IM with
 *  FLAG_NOT_FOCUSABLE, which per Android docs
 *  "requests for the window to be the input method
 *  target even though the window is not focusable".
 *  A full-height overlay asking to be the IME target
 *  can take keyboard insets away from the foreground
 *  app, so that app never resizes for the keyboard
 *  and its bottom pop-up menus draw behind it. The
 *  probe window is gone. Keyboard state now comes
 *  from WindowMetrics IME inset sampled by the
 *  service (no window of ours is an IME target);
 *  the navigation-bar inset is subtracted so a
 *  phantom nav-height IME inset (hardware keyboard)
 *  does not count. Pure. */
fun taskbarImeOpenFromMetrics(imeBottomInsetDp: Int,
        navBottomInsetDp: Int): Boolean =
    imeBottomInsetDp - navBottomInsetDp >=
        TASKBAR_IME_OPEN_THRESHOLD_DP

/** v91 (Barney: button navigation does not let the
 *  bottom swipe engage): the trigger strip sat at
 *  the physical bottom edge, inside the button
 *  navigation bar — that system window is above
 *  app overlays, so the swipe never reached Boo(k).
 *  With button navigation the strip sits just
 *  above the navigation bar (offset = its height).
 *  v117 (Barney): gesture navigation gets the
 *  same — the bottom handle sits above the
 *  gesture bar like button nav, not peeking from
 *  the very edge inside the home-gesture strip.
 *  Tap summon and the system home gesture are
 *  unchanged. Pure. */
fun taskbarBottomTriggerOffsetDp(gestureNavigation: Boolean,
        navBarHeightDp: Int): Int =
    navBarHeightDp.coerceAtLeast(0)

/** v78 (Barney): taskbar slide offset in dp for a
 *  given dock position and slide fraction (1 = fully
 *  off its own edge, 0 = in place). Pure so the
 *  animation can never drift to a corner again:
 *  side docks move only in x, bottom only in y. */
/** v87 (Barney: side taskbar ever so slightly
 *  lower than the dock — exact same spot or
 *  immersion is lost): ROOT CAUSE the launcher
 *  rail lives in a content frame padded by the
 *  status bar (top) and navigation bar (bottom),
 *  while the shown taskbar overlay is full
 *  physical height (fitInsetsTypes=0 since v79).
 *  The copied rail geometry (72dp top reserve,
 *  search reserve, -0.35 bias) therefore resolved
 *  in a taller frame and the dock/search pill
 *  landed off the launcher pixels. Fix: the shown
 *  taskbar pads its content by the same system
 *  bars, so both rails share one frame. Returns
 *  (topPad, bottomPad, contentHeight) in dp.
 *  Pure. */
fun taskbarFrameDp(screenHeightDp: Float,
        statusBarDp: Float,
        navBarDp: Float): Triple<Float, Float, Float> {
    val top = statusBarDp.coerceAtLeast(0f)
    val bottom = navBarDp.coerceAtLeast(0f)
    return Triple(top, bottom,
        (screenHeightDp - top - bottom).coerceAtLeast(0f))
}

/** v88 (Barney screenshots: dock/taskbar STILL
 *  different — taskbar ~25dp lower, pill at the
 *  physical edge): v87 guessed the frame from
 *  WindowMetrics insets, but the overlay window's
 *  own placement already accounts for part of the
 *  system bars, so padding by the full insets
 *  double-counted them. Now the launcher RECORDS
 *  its exact frame (status/nav pads + screen size)
 *  and the taskbar subtracts its measured window
 *  offset/gap, so the pads are exactly what is
 *  still missing — pixel-exact side and bottom,
 *  any screen/orientation. Pure. */
fun taskbarPadsDp(recordedTopDp: Float,
        recordedBottomDp: Float,
        windowTopOffsetDp: Float,
        windowBottomGapDp: Float): Pair<Float, Float> =
    (recordedTopDp - windowTopOffsetDp).coerceAtLeast(0f) to
        (recordedBottomDp - windowBottomGapDp)
            .coerceAtLeast(0f)

/** v142: THE shared dock/taskbar coordinate frame,
 *  explicit. Home's rail lives in a box padded by
 *  statusBars (top) + navigationBars (bottom)
 *  inside the edge-to-edge activity, and the dock
 *  centre home records is positionInRoot — a
 *  PHYSICAL dp from the physical screen top,
 *  status pad included. The taskbar window is
 *  full-display; it pads its content by
 *  taskbarPadsDp(recorded, windowOffset) so its
 *  rail frame origin sits at the same physical
 *  place: originTop = windowTopOffset + topPad
 *  = max(windowTopOffset, recordedTop), and
 *  originBottom likewise from the physical
 *  bottom. Frame height = physical height -
 *  originTop - originBottom, identical to home's
 *  padded box height. Every dock/search/trigger
 *  position is then derived in this one frame:
 *  centre = originTop + 72 + dockH/2 + travel *
 *  (bias+1)/2, search bottom offset =
 *  originBottom + SIDE_PILL_BOTTOM_DP + posture.
 *  Pure. */
fun taskbarFrameOriginDp(recordedTopDp: Float,
        recordedBottomDp: Float,
        windowTopOffsetDp: Float,
        windowBottomGapDp: Float): Pair<Float, Float> =
    maxOf(windowTopOffsetDp, recordedTopDp)
        .coerceAtLeast(0f) to
        maxOf(windowBottomGapDp, recordedBottomDp)
            .coerceAtLeast(0f)

/** v142: a recorded home frame/centre belongs to
 *  this surface when the shape matches and the
 *  dims are exact or near (activity vs service
 *  Configuration basis/rounding need not agree to
 *  the dp — the v140 width-only centre match vs
 *  exact-W+H trigger/frame match meant the three
 *  dependents could disagree about whether the
 *  same recording applied). Swapped (other
 *  orientation) and far surfaces never match.
 *  One predicate for frame, dock copy and
 *  trigger. Pure. */
fun dockSurfaceMatches(recordedWDp: Int,
        recordedHDp: Int, configWDp: Int,
        configHDp: Int): Boolean {
    if (recordedWDp <= 0 || recordedHDp <= 0 ||
        configWDp <= 0 || configHDp <= 0) return false
    if (recordedWDp.compareTo(recordedHDp) !=
        configWDp.compareTo(configHDp)) return false
    return kotlin.math.abs(recordedWDp - configWDp) +
        kotlin.math.abs(recordedHDp - configHDp) <= 96
}

/** v142: side-dock centre in PHYSICAL dp (from
 *  the physical screen top) for a rail frame at
 *  [frameOriginTopDp] with height
 *  [frameHeightDp] — the exact expression home's
 *  BiasAlignment rail resolves to, and the one
 *  the taskbar copy must land on. Pure. */
fun sideDockCentrePhysicalDp(frameOriginTopDp: Float,
        frameHeightDp: Float, bottomReserveDp: Float,
        dockHeightDp: Float, bias: Float): Float {
    val travel = (frameHeightDp - 72f -
        bottomReserveDp - dockHeightDp)
        .coerceAtLeast(0f)
    return frameOriginTopDp + 72f +
        dockHeightDp / 2f +
        travel * (bias.coerceIn(-1f, 1f) + 1f) / 2f
}

/** v88 (Barney): foldable users choose where the
 *  taskbar lives — both screens, inner only, or
 *  outer only. Slab (not foldable) always allowed.
 *  Pure. */
fun taskbarScreensValid(v: String): Boolean =
    v in listOf("both", "inner", "outer")
fun taskbarAllowedOnScreen(screens: String,
        foldable: Boolean, inner: Boolean): Boolean =
    !foldable || when (screens) {
        "inner" -> inner
        "outer" -> !inner
        else -> true
    }

/** v87 (Barney): swipe up/down on the extended
 *  capsule only scrolls between notification
 *  cards — no minimise on swipe down, no
 *  dismiss on swipe up. v116 (Barney): the
 *  scroll LOOPS — next past the bottom card
 *  wraps to the top, previous past the top
 *  wraps to the bottom, in both expanded
 *  bubbles (live top / normal bottom, each
 *  wrapping within its own group via
 *  swipeCardInGroup). Single card / empty:
 *  no-op. Returns target index or null. Pure. */
fun capsuleSwipeTarget(index: Int, count: Int,
                       dir: Int): Int? {
    if (count <= 1 || dir == 0) return null
    val step = if (dir > 0) 1 else -1
    return Math.floorMod(
        index.coerceIn(0, count - 1) + step, count)
}

// v98: one slide duration for open and close;
// the shown window is removed only after the
// slide-out has fully played (plus a frame or
// two), never resized mid-animation.
const val TASKBAR_SLIDE_MS = 280
fun taskbarShownWindowRemovalDelayMs(): Long =
    TASKBAR_SLIDE_MS + 60L

fun taskbarSlideOffsetDp(dockPosition: String,
                         slide: Float): Pair<Float, Float> =
    when (dockPosition) {
        "left" -> -104f * slide to 0f
        "right" -> 104f * slide to 0f
        else -> 0f to 128f * slide
    }

/** v122 (Barney: remove split screen, keep
 *  pop-up): taskbar icon drag zone from total drag
 *  px. Split via public APIs proved unreliable on
 *  Samsung (selected app never opened, wrong app
 *  handed back full screen — v121 video), so the
 *  only drag action left is pop-up: drag up (any
 *  diagonal) where pop-up windows work. Pure. */
fun taskbarDragHint(dx: Float, dy: Float,
                    popupAvailable: Boolean = true): String? =
    if (popupAvailable && dy < -110f) "Pop-up window"
    else null

/** v102 (Barney: taskbar Library swipe clunky /
 *  unresponsive, back gesture covering it, out of
 *  bounds): the whole-taskbar swipe is replaced by
 *  a visible handle on the taskbar's inner edge
 *  (tap or swipe inward opens the Library) and a
 *  matching handle on the Library's opposite edge
 *  (tap or swipe back toward the dock side returns
 *  to the taskbar). One pure decision for both, in
 *  dp (the old detectors used raw px, so thresholds
 *  shrank on dense screens): direction-locked —
 *  consume once the travel toward the target is
 *  12dp and dominant, fire at 36dp with at most
 *  24dp of cross travel, reject (latch out for this
 *  drag) when cross or outward travel dominates
 *  first, so a diagonal scroll never fires late.
 *  opening=true: taskbar handle, travel is inward
 *  away from the dock edge. opening=false: Library
 *  handle, travel is back toward the dock side.
 *  Callers latch Fire so it acts exactly once. */
enum class LibraryHandleSwipe { Ignore, Consume, Fire, Reject }

fun libraryHandleSwipe(dockPosition: String,
                       dxDp: Float, dyDp: Float,
                       opening: Boolean): LibraryHandleSwipe {
    val toward = when (dockPosition) {
        "left" -> if (opening) dxDp else -dxDp
        "right" -> if (opening) -dxDp else dxDp
        else -> if (opening) -dyDp else dyDp }
    val cross = kotlin.math.abs(
        if (dockPosition == "bottom") dxDp else dyDp)
    return when {
        toward >= 36f && cross <= 24f ->
            LibraryHandleSwipe.Fire
        toward >= 12f && toward > cross ->
            LibraryHandleSwipe.Consume
        (cross >= 12f && cross >= toward) ||
            (toward <= -12f && -toward > cross) ->
            LibraryHandleSwipe.Reject
        else -> LibraryHandleSwipe.Ignore }
}

/** v117 (Barney): with only the taskbar open,
 *  its Library handle works both ways — swipe
 *  inward opens the Library, swipe back toward
 *  the dock edge closes the taskbar. Same
 *  direction-locked thresholds both ways. Pure. */
enum class TaskbarHandleSwipe {
    None, OpenLibrary, CloseTaskbar }
fun taskbarHandleSwipeAction(dockPosition: String,
                             dxDp: Float,
                             dyDp: Float):
        TaskbarHandleSwipe = when {
    libraryHandleSwipe(dockPosition, dxDp, dyDp,
        opening = true) == LibraryHandleSwipe.Fire ->
        TaskbarHandleSwipe.OpenLibrary
    libraryHandleSwipe(dockPosition, dxDp, dyDp,
        opening = false) == LibraryHandleSwipe.Fire ->
        TaskbarHandleSwipe.CloseTaskbar
    else -> TaskbarHandleSwipe.None }

/** v89 (Barney): only show pop-up window where it
 *  can actually work, like bubble gating. Freeform
 *  window management is the system feature for
 *  floating windows; Samsung pop-up view honours
 *  launch bounds without always declaring it
 *  (proven on Barney's Fold), so Samsung counts.
 *  Everywhere else the entry/hint is hidden. Pure. */
fun popupWindowAvailable(manufacturer: String,
                         hasFreeformFeature: Boolean): Boolean =
    hasFreeformFeature ||
        manufacturer.equals("samsung", ignoreCase = true)

/** v78 (Barney): only show bubble mode where it can
 *  actually work — Pixel devices on Android 17+
 *  (SDK 37). Everywhere else the menu entry is
 *  hidden instead of shown unavailable. Pure. */
fun bubbleModeAvailable(manufacturer: String,
                        sdkInt: Int): Boolean =
    sdkInt >= 37 &&
        manufacturer.equals("Google", ignoreCase = true)

/** v60 (Barney: App Library bottom labels still cut off
 *  "regardless of fade"): a fade cannot fix a grid that
 *  ALMOST fits — the last row's labels sat half-clipped
 *  at rest in inner landscape. When the tiles are within
 *  30% of fitting the available height, shrink the tile
 *  width so every row + label fits exactly (grid centred
 *  at the narrower width). Far-from-fitting layouts
 *  (outer portrait, many rows) keep the width-derived
 *  tile and scroll, with bottom padding so the last row
 *  is fully reachable. Returns tile width dp, or null
 *  for the normal full-width grid. Pure, unit-tested.
 *  Label block under each tile is 27dp (7 pad + 20 line),
 *  grid top padding 10, bottom 16 when fitted, row
 *  spacing 16. */
fun libraryFittedTileWidth(contentWidthDp: Float,
                           gridHeightDp: Float,
                           itemCount: Int,
                           columns: Int): Float? {
    if (itemCount <= 0 || columns <= 0 ||
        !contentWidthDp.isFinite() || !gridHeightDp.isFinite() ||
        contentWidthDp <= 0f || gridHeightDp <= 0f) return null
    val rows = (itemCount + columns - 1) / columns
    val widthTile = (contentWidthDp - 52f -
        16f * (columns - 1)) / columns
    if (widthTile <= 0f) return null
    val fitTile = (gridHeightDp - 10f - 16f -
        16f * (rows - 1)) / rows - 27f
    if (fitTile >= widthTile) return null // already fits
    if (fitTile < widthTile * 0.70f) return null // scroll instead
    return fitTile
}

/** v34: top of the first App Library category frame, below the
 *  status bar: 16dp column pad + 38dp title/Sort row + 12dp
 *  gap + 10dp grid top padding. The home icon grid top aligns
 *  to this line (Barney), not to the title. */
const val LIBRARY_FRAME_TOP_DP = 76f

/** v37 (Barney): on the OUTER screen the icon grid and the
 *  App Library category frame align with the top of the side
 *  dock when it holds all 5 favourites (+2 recents), like
 *  they already do on the inner screen (inner untouched).
 *  Deterministic full-dock geometry, mirroring the rail in
 *  HomeScreen (72dp top / 124dp bottom reserve, -0.35 bias)
 *  and DockBar (10dp padding, 7 x 54dp icons, 6dp gaps,
 *  divider) — so the anchor is the FULL dock's top and does
 *  not move when the dock currently holds fewer icons. */
fun outerDockTopInsetDp(contentHeightDp: Float): Float {
    // v39 (Barney: outer grid too low, never matching): the
    // argument MUST be the measured content height (below
    // status bar, above nav bar) — the rail lives in that
    // box. v37 passed Configuration.screenHeightDp, which
    // includes the system bars, over-estimating the rail
    // area and pushing the grid ~26dp below the dock top.
    val h = if (contentHeightDp.isFinite() && contentHeightDp > 0f)
        contentHeightDp else 780f
    val railArea = h - 72f - 124f
    val fullDockHeight = 20f + 7f * 54f + 7f * 6f + 3f // 443dp
    val top = 72f + (railArea - fullDockHeight)
        .coerceAtLeast(0f) * 0.325f // BiasAlignment(0f, -0.35f)
    return top.coerceAtLeast(LIBRARY_FRAME_TOP_DP)
}

/** v47 (Pixel 10 Pro Fold): effective "landscape" for
 *  Boo(k) layout on a foldable inner display is BOOK
 *  posture — natural display rotation (0/180, hinge
 *  vertical) — regardless of the width/height ratio.
 *  The Pixel inner display is slightly taller than wide
 *  naturally, so configuration orientation said portrait
 *  in book posture and landscape when rotated sideways:
 *  exactly inverted versus the Z Fold, whose inner
 *  display is wider than tall naturally. Rotation-based
 *  posture leaves the Z Fold unchanged (natural was
 *  already landscape/book, rotated already portrait) and
 *  makes the Pixel match: natural = book spread + side
 *  dock, rotated = single pages + bottom dock. Tablets,
 *  slabs, cover screens and multi-window keep the plain
 *  configuration/dimension reading. Pure for tests.
 *  rotation: Surface.ROTATION_* (0,1,2,3), -1 unknown. */
fun effectiveInnerLandscape(inner: Boolean,
                            genuineFoldable: Boolean,
                            multiWindow: Boolean,
                            rotation: Int,
                            configLandscape: Boolean): Boolean =
    if (inner && genuineFoldable && !multiWindow &&
        rotation in 0..3)
        rotation == 0 || rotation == 2
    else configLandscape

/** v47: tailored widget size list for the widget editor.
 *  Barney: dragging handles while fighting page gestures
 *  is clunky — offer sizes tailored to the widget itself.
 *  Widths/heights are the provider's own target, one step
 *  either side, and its min/max, clamped to the grid and
 *  to the rows actually available below the clock; a
 *  non-resizable axis keeps only its target. Sorted by
 *  closeness to the target size, capped at eight chips.
 *  Pure for tests. */
/** v103 (Dávid): span scaling with grid density.
 *  v118 (Dávid 10x6: "shouldn't take that much
 *  space, not a big widget originally"): physical
 *  size of n provider cells is 70n-30dp (Android
 *  formula), NOT 70n, and the span is the NEAREST
 *  fit, not ceil. Old ceil(n*70/cell) inflated a
 *  2x2 widget (110x110dp) to 4x4 slots on a 10x6
 *  grid (~141x178dp). Now 3x2 (~106x89dp).
 *  Pure, tested. */
fun densityScaledSpan(baseCells: Int, cellDp: Float): Int =
    if (cellDp <= 0f) baseCells.coerceAtLeast(1)
    else kotlin.math.round(
        (70f * baseCells.coerceAtLeast(1) - 30f) /
            cellDp).toInt().coerceAtLeast(1)

/** v118: provider dp (min/max) to grid cells,
 *  nearest fit. Ceil re-inflated placement past
 *  the target span (minWidth 250dp / 35.3dp cell
 *  = 8 slots for a 7-slot target), undoing the
 *  densityScaledSpan fix. Pure, tested. */
fun widgetCellsForDp(dp: Int, cellDp: Float): Int =
    if (dp <= 0 || cellDp <= 0f) 1
    else kotlin.math.round(dp / cellDp).toInt()
        .coerceAtLeast(1)

/** v103: Suggested spans scale with density too
 *  (base list is for a 4x5 grid), up to full page. */
fun suggestedSizeOptions(gridCols: Int,
                         gridRows: Int): List<Pair<Int, Int>> {
    val base = listOf(2 to 1, 2 to 2, 3 to 2, 4 to 2,
        4 to 3, 4 to 4, 6 to 3)
    val fc = gridCols / 4f
    val fr = gridRows / 5f
    return (base.map { (c, r) ->
        kotlin.math.round(c * fc).toInt()
            .coerceIn(1, gridCols) to
            kotlin.math.round(r * fr).toInt()
                .coerceIn(1, gridRows) } +
        listOf(gridCols to
            kotlin.math.round(2 * fr).toInt()
                .coerceIn(1, gridRows),
            gridCols to gridRows))
        .distinct()
        .sortedWith(compareBy({ it.first },
            { it.second }))
}

/** v120 (Barney: Suggested always like other
 *  widgets): Suggested gets the same Width /
 *  Height chip rows as native widgets, derived
 *  from its offered spans, current span always
 *  included so the selected chip exists. Pure. */
fun suggestedAxisOptions(gridCols: Int, gridRows: Int,
                         currentCols: Int,
                         currentRows: Int):
        Pair<List<Int>, List<Int>> {
    val opts = suggestedSizeOptions(gridCols, gridRows)
    val widths = (opts.map { it.first } + currentCols)
        .filter { it in 1..gridCols.coerceAtLeast(1) }
        .distinct().sorted()
    val heights = (opts.map { it.second } + currentRows)
        .filter { it in 1..gridRows.coerceAtLeast(1) }
        .distinct().sorted()
    return widths to heights
}

/** v119 (David + partner): granular per-axis resize
 *  options, every cell from a shrink floor to the
 *  grid cap. The provider minimum no longer floors
 *  explicit resize: Samsung weather declares a
 *  minWidth spanning all 10 dense columns, so David
 *  only ever got 10-wide chips while the content
 *  sat centred with wasted space both sides. The
 *  floor is 60% of target (explicit user choice;
 *  automatic placement still floors at the provider
 *  minimum / 75% target, v117, so nothing squashes
 *  by itself). Non-resizable axis keeps its target
 *  (growing to the minimum if placed below it). */
fun widgetAxisOptions(target: Int, lo: Int, hi: Int,
                      cap: Int, resizable: Boolean): List<Int> {
    val capC = cap.coerceAtLeast(1)
    val t = target.coerceIn(1, capC)
    val loBound = lo.coerceIn(1, capC)
    if (!resizable) return listOf(
        maxOf(t, loBound).coerceAtMost(capC))
    val floor = minOf(loBound, maxOf(1,
        kotlin.math.ceil(t * 0.6f).toInt()))
    return (floor..capC).toList()
}

fun widgetSizeOptions(targetCols: Int, targetRows: Int,
                      minCols: Int, minRows: Int,
                      maxCols: Int, maxRows: Int,
                      gridCols: Int, gridRows: Int,
                      reservedTopRows: Int,
                      resizeHorizontal: Boolean,
                      resizeVertical: Boolean): List<Pair<Int, Int>> {
    val availRows = (gridRows - reservedTopRows).coerceAtLeast(1)
    val tc = targetCols.coerceIn(1, gridCols.coerceAtLeast(1))
    val tr = targetRows.coerceIn(1, availRows)
    val widths = widgetAxisOptions(tc, minCols, maxCols,
        gridCols, resizeHorizontal)
    val heights = widgetAxisOptions(tr, minRows, maxRows,
        availRows, resizeVertical)
    val all = widths.flatMap { w -> heights.map { h -> w to h } }
    // Keep the extremes (smallest/largest) as well as
    // the sizes nearest the target, so shrink options
    // are never crowded out of the chip list.
    val near = all.sortedWith(compareBy(
        { kotlin.math.abs(it.first - tc) +
          kotlin.math.abs(it.second - tr) },
        { it.first * it.second })).take(10)
    // Target clamped into the offered axis range:
    // a non-resizable widget placed below its
    // minimum must only offer growing back to the
    // minimum, never re-offer the squashed size.
    val tcC = tc.coerceIn(widths.first(), widths.last())
    val trC = tr.coerceIn(heights.first(), heights.last())
    val extremes = listOf(
        widths.first() to heights.first(),
        widths.first() to trC, tcC to heights.first(),
        widths.last() to heights.last(), tcC to trC)
    return (near + extremes).distinct()
        .sortedWith(compareBy({ it.first }, { it.second }))
}

/** v119 (Barney, tall phones): side dock vertical
 *  position as a bias -1 (top) .. 1 (bottom) in the
 *  rail between the capsule reserve and the search
 *  reserve. Default -0.35 is the settled v7 bias.
 *  Dependents audited: taskbar dock copy and its
 *  trigger follow this bias; the Library handle
 *  centres on the taskbar dock bounds so it
 *  follows automatically; search pill, capsule
 *  anchor, page indicator and edit panels keep
 *  their settled anchors (reserves keep the dock
 *  clear of them at either extreme). Pure. */
const val SIDE_DOCK_BIAS_DEFAULT = -0.35f
fun sideDockBiasClamped(v: Float): Float =
    v.coerceIn(-0.97f, 0.97f)
/** v121 (Barney): taller phones get a bigger dock
 *  move range, scaled proportionally with surface
 *  height: +-0.85 up to 760dp, +-0.97 from 1040dp,
 *  linear between. Short surfaces keep the old
 *  range so the dock stays clear of the capsule
 *  and search reserves. Pure. */
fun sideDockBiasLimit(surfaceHeightDp: Int): Float {
    val t = ((surfaceHeightDp - 760) / 280f)
        .coerceIn(0f, 1f)
    return 0.85f + 0.12f * t
}
fun sideDockBiasForSurface(v: Float,
        surfaceHeightDp: Int): Float {
    val lim = sideDockBiasLimit(surfaceHeightDp)
    return v.coerceIn(-lim, lim)
}
fun sideDockCentreDp(surfaceHeightDp: Int, bias: Float,
                     topReserveDp: Int = 72,
                     bottomReserveDp: Int = 128,
                     dockHeightDp: Float = 0f): Float {
    val avail = (surfaceHeightDp - topReserveDp -
        bottomReserveDp).coerceAtLeast(1)
    // v123 (David: dock moved down, trigger went way
    // too far down): BiasAlignment travel is the
    // padded rail MINUS the dock's own height, not
    // the whole rail. Ignoring dock height (v119-
    // v122) amplified every dock move roughly 2x in
    // the trigger, so it overshot the dock badly.
    val travel = (avail - dockHeightDp)
        .coerceAtLeast(0f)
    return topReserveDp + dockHeightDp / 2f +
        travel * (sideDockBiasClamped(bias) + 1f) / 2f
}
/** v123 (Barney): the taskbar trigger handle is
 *  ALWAYS vertically in the middle of the dock.
 *  Supersedes the v121 screen-centre-plus-delta
 *  anchor (that delta used full-rail travel and
 *  overshot: David). A measured dock centre from
 *  home wins when present; a bias change since
 *  that measurement is applied with the true
 *  BiasAlignment travel (rail minus dock height),
 *  so Settings-slider moves land exactly too.
 *  Pure. */
fun sideDockTriggerCentreDp(surfaceHeightDp: Int,
        bias: Float, bottomReserveDp: Int = 128,
        dockHeightDp: Float = 0f,
        measuredCentreDp: Float = -1f,
        measuredBias: Float = Float.NaN): Float {
    if (measuredCentreDp >= 0f &&
            !measuredBias.isNaN()) {
        val avail = (surfaceHeightDp - 72 -
            bottomReserveDp).coerceAtLeast(1)
        val travel = (avail - dockHeightDp)
            .coerceAtLeast(0f)
        return measuredCentreDp +
            (sideDockBiasClamped(bias) -
             sideDockBiasClamped(measuredBias)) *
            travel / 2f
    }
    return sideDockCentreDp(surfaceHeightDp, bias,
        bottomReserveDp = bottomReserveDp,
        dockHeightDp = dockHeightDp)
}
/** v140 (David slab: taskbar dock opened higher
 *  than home) anchored the dock copy to the
 *  measured home centre — but v142 root cause
 *  (Barney Fold screenshots 22 Dec: home dock top
 *  ~13% of height, taskbar copy ~18%, search pill
 *  unmoved): the measured centre is PHYSICAL
 *  (positionInRoot, status pad included), while
 *  the v140 solver treated it as frame-relative
 *  and the caller then added the frame top pad
 *  on top of it — the status pad counted twice,
 *  pushing only the dock (search is bottom-
 *  anchored) down by exactly that pad. The v140
 *  test encoded the same wrong frame, so it
 *  passed. Fix: one shared frame (see
 *  taskbarFrameOriginDp) — the solver subtracts
 *  the frame origin, travel uses the real frame
 *  height and the FULL bottom reserve (search
 *  reserve + posture inset, which v140 omitted
 *  from the maths while including it in the
 *  padding), and the caller derives the frame
 *  from physical bounds, not first-composition
 *  rootSize. Returns the BiasAlignment bias that
 *  puts the taskbar dock centre exactly on the
 *  measured home centre (bias changes since the
 *  measurement applied with true travel, as the
 *  trigger does). Null = no usable measurement,
 *  caller falls back to the bias. Pure, inverse
 *  of sideDockCentrePhysicalDp. */
fun taskbarDockBiasForMeasuredCentre(
        measuredCentreDp: Float,
        measuredBias: Float,
        currentBias: Float,
        frameOriginTopDp: Float,
        frameHeightDp: Float,
        bottomReserveDp: Float,
        dockHeightDp: Float): Float? {
    if (measuredCentreDp < 0f ||
        measuredBias.isNaN() ||
        dockHeightDp <= 0f) return null
    val travel = frameHeightDp - 72f -
        bottomReserveDp - dockHeightDp
    if (travel <= 0f) return null
    val target = measuredCentreDp +
        (sideDockBiasClamped(currentBias) -
            sideDockBiasClamped(measuredBias)) *
            travel / 2f
    val bias = 2f * ((target - frameOriginTopDp -
        72f) - dockHeightDp / 2f) / travel - 1f
    return bias.coerceIn(-1f, 1f)
}

/** v121: release snap for the dock-height drag:
 *  magnet to the default near it, else nearest
 *  0.05 step. Pure. */
fun sideDockBiasSnap(v: Float): Float {
    val c = sideDockBiasClamped(v)
    if (kotlin.math.abs(c - SIDE_DOCK_BIAS_DEFAULT) <= 0.04f)
        return SIDE_DOCK_BIAS_DEFAULT
    return sideDockBiasClamped(
        kotlin.math.round(c / 0.05f) * 0.05f)
}
fun sideDockBiasFromDrag(current: Float, deltaYPx: Float,
                         railHeightPx: Float): Float =
    if (railHeightPx <= 0f) sideDockBiasClamped(current)
    else sideDockBiasClamped(current +
        deltaYPx / (railHeightPx / 2f))

/** v119: drag-handle snap. Span from drag travel
 *  in px, snapped to whole cells, clamped to the
 *  axis floor/cap. Pure, tested. */
fun widgetDragSnapSpan(startSpan: Int, deltaPx: Float,
                       cellPx: Float, minSpan: Int,
                       maxSpan: Int): Int {
    if (cellPx <= 0f) return startSpan
    val cells = kotlin.math.floor(
        deltaPx / cellPx + 0.5f).toInt()
    return (startSpan + cells).coerceIn(
        minSpan.coerceAtLeast(1),
        maxSpan.coerceAtLeast(minSpan.coerceAtLeast(1)))
}

/** v117 (partner Brave widget): placement size
 *  options. Width decides the provider layout
 *  bucket (search-bar widgets collapse to a tiny
 *  icon row below ~3/4 of their target width), so
 *  fitting the current page must never shrink a
 *  widget below max(provider minimum, 75% of
 *  target width) — overflow to a new page at a
 *  sane size instead. Rows keep the provider
 *  minimum floor. Pure, tested. */
fun widgetPlacementSizes(targetCols: Int,
                         targetRows: Int,
                         minCols: Int, minRows: Int,
                         resizeHorizontal: Boolean,
                         resizeVertical: Boolean):
        List<Pair<Int, Int>> {
    val tc = targetCols.coerceAtLeast(1)
    val tr = targetRows.coerceAtLeast(1)
    val floorC = if (resizeHorizontal) maxOf(
        minCols.coerceAtLeast(1),
        kotlin.math.ceil(tc * 0.75f).toInt())
        .coerceAtMost(tc) else tc
    val floorR = if (resizeVertical)
        minRows.coerceIn(1, tr) else tr
    return (floorC..tc).flatMap { c ->
        (floorR..tr).map { r -> c to r } }
}

/** v47: search bars are full length on every surface.
 *  The old 680dp portrait cap left the Pixel inner
 *  search bar starting well in from the left edge while
 *  its content card ran full width. Pure for tests. */
fun searchBarWidthDp(surfaceWidthDp: Float): Float =
    (surfaceWidthDp - 28f).coerceAtLeast(120f)

/** v47: bottom padding that keeps the expanded Library
 *  search bar directly above the keyboard on both
 *  Samsung and Pixel IME reporting. If the window itself
 *  shrank for the IME, the bar sits 12dp above the
 *  window bottom (which is already the keyboard top);
 *  if the window did not shrink (edge-to-edge, inset
 *  reported over the content), it sits 12dp above the
 *  reported IME top. Never below the collapsed pill
 *  line. Pure for tests. */
fun librarySearchBottomPadDp(collapsedPadDp: Float,
                             morph: Float,
                             imeBottomDp: Float,
                             windowShrinkDp: Float): Float {
    val morphed = collapsedPadDp +
        (14f - collapsedPadDp) * morph.coerceIn(0f, 1f)
    if (imeBottomDp <= 0f) return morphed
    // Whatever part of the IME the window did NOT shrink
    // for still overlaps the content and must be padded;
    // a full shrink needs only the 12dp gap. This covers
    // Samsung adjustResize, Pixel edge-to-edge and the
    // partial-shrink split keyboard alike.
    val remaining = (imeBottomDp - windowShrinkDp)
        .coerceAtLeast(0f)
    return maxOf(morphed, remaining + 12f)
}

/** v72 (Dávid, slab): device/provider search bar was
 *  vertically squashed to ~half height, placeholder
 *  clipped. The overlay column is height-capped and
 *  the panel content cap reserved a flat 188dp for
 *  the fixed chrome below it, but the real chrome is
 *  panel padding 24 + spacer 10 + mode row 48 (the
 *  Close TextButton's minimum height, not the 36dp
 *  chips) + spacer 10 + bar 58 + bottom gap 14 +
 *  cap margin 8 = 172dp PLUS whichever of the
 *  un-shrunk IME remainder / navigation bar the
 *  bottom padding must clear. On a slab with a
 *  3-button nav bar the reserve undercounted by
 *  ~30dp and the column starved its last child —
 *  the search bar. Pure for tests; the panel also
 *  carries a layout weight so it, never the bar,
 *  absorbs any remaining misestimate (large font
 *  scale etc). */
fun searchOverlayContentMaxDp(maxHeightDp: Float,
                              effectiveImeDp: Float,
                              statusTopDp: Float,
                              navBottomDp: Float): Float =
    (maxHeightDp - statusTopDp -
        maxOf(effectiveImeDp, navBottomDp) - 172f)
        .coerceIn(72f, 560f)

/** v72: bottom padding for the search overlay column.
 *  The IME inset already spans the navigation-bar
 *  area, so padding for both (the old
 *  effectiveIme + 14 plus navigationBarsPadding)
 *  double-counted the nav bar — visible as the
 *  dead gap between bar and keyboard in Dávid's
 *  screenshot, and part of the squeeze above. Clear
 *  whichever is taller, plus the 14dp gap. */
fun searchOverlayBottomPadDp(effectiveImeDp: Float,
                             navBottomDp: Float): Float =
    maxOf(effectiveImeDp, navBottomDp) + 14f

/** v72 (Barney: "Again different position for the
 *  search buttons in app library"): home SearchDots
 *  centre on the bottom dock's actual height, but
 *  the Library fused pill used a fixed 25dp bottom
 *  pad — correct only for a 76dp dock (58dp icons).
 *  On slab widths dock icons shrink to fit beside
 *  the pill (v71/v72 fit), the dock is ~59dp tall,
 *  and the home pill sat ~8.5dp lower than the
 *  Library pill. Anchor both to the same computed
 *  dock height: dock bottom pad 14 + half the
 *  dock/pill height difference (dock = icon + 18dp
 *  vertical padding, pill 54dp). Pure. */
fun searchPillBottomPadDp(dockIconDp: Float): Float =
    (14f + ((dockIconDp + 18f) - 54f) / 2f)
        .coerceAtLeast(8f)

/** v48: the user page nearest the App Library (the Library
 *  sits after the last user page), for Library icon drags. */
fun nearestPageToLibrary(userPageCount: Int): Int =
    (userPageCount - 1).coerceAtLeast(0)

/** v48: jump to an overflow page only when the item came
 *  from a page currently on screen — background migration
 *  on a neighbouring page must not steal the view. */
fun overflowJumpAllowed(sourcePage: Int, targetPage: Int,
                        visiblePages: List<Int>): Boolean =
    targetPage >= 0 && targetPage != sourcePage &&
        sourcePage in visiblePages

/** v48: category drag target from column/row steps. */
fun categoryDragTarget(current: Int, dCol: Int, dRow: Int,
                       columns: Int, lastIndex: Int): Int =
    (current + dRow * columns.coerceAtLeast(1) + dCol)
        .coerceIn(0, lastIndex.coerceAtLeast(0))

/**
 * v64: Library-edit category drop index from the dragged
 * ghost's centre in root coordinates. [originX]/[originY]
 * are the first category cell's top-left (root), [cellW]/
 * [cellH] the cell pitch including spacing. The index is
 * the cell the centre sits in, clamped to the category
 * range — unlike the v48 step maths it cannot over-correct
 * on row wraps, because it never derives an offset from an
 * index delta.
 */
fun categoryDropIndex(centreX: Float, centreY: Float,
                      originX: Float, originY: Float,
                      cellW: Float, cellH: Float,
                      columns: Int, count: Int): Int {
    if (count < 1 || columns < 1 || cellW <= 0f || cellH <= 0f)
        return 0
    val col = kotlin.math.floor((centreX - originX) / cellW)
        .toInt().coerceIn(0, columns - 1)
    val row = kotlin.math.floor((centreY - originY) / cellH)
        .toInt().coerceAtLeast(0)
    return (row * columns + col).coerceIn(0, count - 1)
}

/** v56 widget edge-dwell page target, same rule as icons:
 *  one page in the dwell direction, never past the ends, no
 *  silently created page. Widgets page (-2) steps to page 0. */
fun widgetEdgeTarget(current: Int, dir: Int, pageCount: Int,
                     leftSlotWidgets: Boolean = false): Int? {
    if (pageCount < 1 || dir == 0) return null
    // v202 Item U (audit D3): the Widgets page is
    // a page — a leftward edge-dwell from page 0
    // turns INTO it when the left slot holds it,
    // exactly as a rightward dwell from -2 turns
    // to page 0. Nothing exists left of the
    // left slot. Without a Widgets left page
    // (Discover/off), leftward from page 0 is
    // still no target — unchanged.
    if (current == 0 && dir < 0 && leftSlotWidgets)
        return -2
    if (current == -2 && dir < 0) return null
    val target = if (current == -2 && dir > 0) 0 else current + dir
    return target.takeIf { it in 0 until pageCount }
}

/** v202 Item U: which logical pages count as
 *  VISIBLE for drag targeting and post-drop
 *  navigation (DropZones.visiblePages). User
 *  pages always count; the left slot counts
 *  only when it holds the Widgets page (a
 *  content page with a registered grid) —
 *  never when it holds Discover (no grid,
 *  not a drop target) and never the Library
 *  (-1). Until now the filter was >= 0, which
 *  is why a widget dragged over the on-screen
 *  Widgets page in book mode could not target
 *  it (audit D3) and why post-drop checks
 *  navigated as if it were not on screen.
 *  Pure. */
fun dragVisiblePages(visibleLogical: List<Int>,
        leftPageMode: String): Set<Int> =
    visibleLogical.filter {
        it >= 0 || (it == -2 &&
            leftSlotIsWidgetsPage(leftPageMode))
    }.toSet()

/** v56 landing cell from the ghost's root top-left against a
 *  page grid's root geometry: nearest cell, clamped so the
 *  whole span stays inside the grid. */
fun widgetLandingCell(ghostLeft: Float, ghostTop: Float,
                      gridLeft: Float, gridTop: Float,
                      cellW: Float, cellH: Float,
                      columns: Int, rows: Int,
                      spanCols: Int, spanRows: Int): Pair<Int, Int> {
    if (cellW <= 0f || cellH <= 0f || columns < 1 || rows < 1)
        return 0 to 0
    val col = Math.round((ghostLeft - gridLeft) / cellW)
        .coerceIn(0, (columns - spanCols).coerceAtLeast(0))
    val row = Math.round((ghostTop - gridTop) / cellH)
        .coerceIn(0, (rows - spanRows).coerceAtLeast(0))
    return col to row
}

/** v54 widget/clock drag, v56 root-level session like icons
 *  (Barney: drag widgets to another page the same way as
 *  icons). The page-local detector only STARTS the session;
 *  the root drag tracker owns moves/release and HomeScreen
 *  owns edge-dwell page turns + landing recompute, so the
 *  ghost survives the origin page sliding away/unmounting
 *  (book half-clip and pager disposal included). Landing
 *  span: accent = will land, red = blocked, blocked drop
 *  returns to origin page+cell. widgetId -777 = clock. */
object WidgetDragState {
    const val CLOCK_ID = -777
    var widgetId by androidx.compose.runtime.mutableStateOf<Int?>(null)
    /** Destination page (changes on edge-dwell turns). */
    var page by androidx.compose.runtime.mutableIntStateOf(-1)
    var originPage by androidx.compose.runtime.mutableIntStateOf(-1)
    var col by androidx.compose.runtime.mutableIntStateOf(0)
    var row by androidx.compose.runtime.mutableIntStateOf(0)
    var cols by androidx.compose.runtime.mutableIntStateOf(1)
    var rows by androidx.compose.runtime.mutableIntStateOf(1)
    var gridCols by androidx.compose.runtime.mutableIntStateOf(4)
    var gridRows by androidx.compose.runtime.mutableIntStateOf(5)
    var valid by androidx.compose.runtime.mutableStateOf(false)
    var landingPage by androidx.compose.runtime.mutableIntStateOf(-1)
    var centerPx by androidx.compose.runtime.mutableStateOf(Offset.Zero)
    var topLeftPx by androidx.compose.runtime.mutableStateOf(Offset.Zero)
    var ghostWidthPx by androidx.compose.runtime.mutableFloatStateOf(0f)
    var ghostHeightPx by androidx.compose.runtime.mutableFloatStateOf(0f)
    var label by androidx.compose.runtime.mutableStateOf("")
    /** v59: remove-by-drag-up only in widget-edit drags;
     *  the remove pill must not show otherwise. */
    var removeAware by androidx.compose.runtime.mutableStateOf(false)
    /** v103: absolute remove-pill strip (physical top
     *  of screen) in px, set at begin; armed only while
     *  the ghost centre is inside it. See
     *  widgetDropDecision — the old relative -260px
     *  rule deleted widgets on ordinary upward moves. */
    var removeZoneBottomPx: Float = 0f
        private set
    var removeArmed by androidx.compose.runtime.mutableStateOf(false)
        private set
    var startCenter: Offset = Offset.Zero
        private set
    private var beganAt: Long = 0L
    val active: Boolean get() = widgetId != null
    fun isStale(): Boolean =
        beganAt > 0L && System.currentTimeMillis() - beganAt > 30_000L
    /** Registered by HomeScreen: edge dwell + landing. */
    var moveHandler: ((Offset) -> Unit)? = null
    private var dropHandler: (() -> Unit)? = null
    private var cancelHandler: (() -> Unit)? = null

    fun begin(id: Int, originPage: Int, originCol: Int,
              originRow: Int, cols: Int, rows: Int,
              gridCols: Int, gridRows: Int,
              center: Offset, topLeft: Offset,
              widthPx: Float, heightPx: Float, label: String,
              onDrop: () -> Unit, onCancel: () -> Unit,
              removeAware: Boolean = false,
              removeZoneBottomPx: Float = 0f) {
        this.removeAware = removeAware
        this.removeZoneBottomPx = removeZoneBottomPx
        removeArmed = removeAware &&
            removeZoneBottomPx > 0f &&
            center.y < removeZoneBottomPx
        widgetId = id; page = originPage; landingPage = originPage
        this.originPage = originPage
        col = originCol; row = originRow
        this.cols = cols; this.rows = rows
        this.gridCols = gridCols; this.gridRows = gridRows
        valid = true
        centerPx = center; topLeftPx = topLeft
        startCenter = center
        ghostWidthPx = widthPx; ghostHeightPx = heightPx
        this.label = label
        dropHandler = onDrop; cancelHandler = onCancel
        beganAt = System.currentTimeMillis()
        InteractionGuard.setIconDragging(true)
        // v61: session owns the drag now; down-claim ends.
        InteractionGuard.claimEditDrag(false)
        moveHandler?.invoke(center)
    }
    fun move(center: Offset, topLeft: Offset) {
        if (!active) return
        centerPx = center; topLeftPx = topLeft
        val armed = removeAware && removeZoneBottomPx > 0f &&
            center.y < removeZoneBottomPx
        if (armed != removeArmed) {
            removeArmed = armed
            if (armed) Haptics.hover()
        }
        moveHandler?.invoke(center)
    }
    fun updateLanding(page: Int, col: Int, row: Int,
                      valid: Boolean) {
        this.page = page; landingPage = page
        this.col = col; this.row = row
        this.valid = valid
    }
    /** Back-compat landing update from page-local code. */
    fun update(id: Int, page: Int, col: Int, row: Int,
               cols: Int, rows: Int, valid: Boolean) {
        widgetId = id; this.cols = cols; this.rows = rows
        updateLanding(page, col, row, valid)
    }
    fun finish() {
        if (!active) return
        val handler = dropHandler
        // Handler reads page/col/row/valid: run before clear.
        handler?.invoke()
        clear()
    }
    fun cancel() {
        if (!active) return
        val handler = cancelHandler
        handler?.invoke()
        clear()
    }
    fun clear() {
        widgetId = null; page = -1; originPage = -1; landingPage = -1
        valid = false; label = ""; removeAware = false
        removeArmed = false; removeZoneBottomPx = 0f
        PushPreviewState.clear()
        dropHandler = null; cancelHandler = null
        beganAt = 0L
        InteractionGuard.setIconDragging(false)
    }
}

/** v57: a home reset runs only for a NEW home press, not
 *  when HomeScreen remounts (returning from hidden apps)
 *  with the counter from an earlier press. Pure, tested. */
fun homeResetShouldRun(counter: Int, handledCounter: Int): Boolean =
    counter > handledCounter
