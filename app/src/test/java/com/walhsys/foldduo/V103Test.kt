package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v103 (Barney 20 Dec 11:15-11:20): Library alongside
 *  taskbar, Suggested vanish, push preview +
 *  widget->widget, capsule anchor, PiP close, trigger
 *  blocking Messenger, handle slide, handle scheme. */
class V103Test {

    // --- Push planning: widget -> widget ---
    @Test fun widgetPushesWidget() {
        val widgets = listOf(
            PlacedWidget(0, 1, 2, 2, 0, 0),
            PlacedWidget(0, 2, 2, 2, 2, 0))
        // Drag widget 1 onto widget 2's cells.
        val plan = planPush(emptyList(), widgets, 0,
            6, 5, 2, 0, 2, 2, exceptWidgetId = 1)
        assertTrue(plan != null)
        assertEquals(setOf(2), plan!!.widgetMoves.keys)
        // Pushed widget may reuse the vacated origin.
        assertEquals(0 to 0, plan.widgetMoves[2])
    }

    @Test fun vacatedSpaceReusableByIcon() {
        // Widget at (0,0) 2x2 dragged onto icon at
        // (2,0); icon's nearest free is the vacated
        // origin cell (0,0)-side, not held by drag.
        val pins = listOf(PinnedApp(0, "a", 2, 0))
        val widgets = listOf(PlacedWidget(0, 1, 2, 2, 0, 0))
        val plan = planPush(pins, widgets, 0,
            4, 5, 2, 0, 2, 2, exceptWidgetId = 1)
        assertTrue(plan != null)
        val cell = plan!!.iconMoves["a"]!!
        assertTrue(cell.first < 2)
    }

    @Test fun previewPlanEqualsDropPlan() {
        // Same inputs -> identical plan (preview and
        // drop call the same planner with same state).
        val pins = listOf(PinnedApp(0, "a", 1, 1),
            PinnedApp(0, "b", 2, 1))
        val widgets = listOf(PlacedWidget(0, 1, 2, 2, 0, 3),
            PlacedWidget(0, 2, 2, 1, 2, 2))
        val preview = planPush(pins, widgets, 0,
            4, 5, 1, 1, 2, 2, exceptWidgetId = 1)
        val drop = planPush(pins, widgets, 0,
            4, 5, 1, 1, 2, 2, exceptWidgetId = 1)
        assertEquals(preview, drop)
        assertTrue(preview!!.iconMoves.isNotEmpty())
        assertTrue(preview.widgetMoves.isNotEmpty())
    }

    @Test fun blockedPushCancels() {
        // Full page: nowhere to push -> null.
        val pins = (0 until 4).flatMap { c ->
            (0 until 5).map { r -> PinnedApp(0, "$c$r", c, r) } }
        assertEquals(null, planPush(pins, emptyList(), 0,
            4, 5, 0, 0, 2, 2))
        // Out of bounds span -> null.
        assertEquals(null, planPush(emptyList(),
            emptyList(), 0, 4, 5, 3, 0, 2, 2))
        // Clear span -> empty plan (valid, no moves).
        val clear = planPush(emptyList(), emptyList(), 0,
            4, 5, 0, 0, 2, 2)
        assertTrue(clear != null && clear.isEmpty)
    }

    @Test fun clockPushableAndPushes() {
        val clock = PlacedWidget(0,
            WidgetDragState.CLOCK_ID, 4, 2, 0, 0)
        // Icon onto clock pushes clock down.
        val plan = planPush(emptyList(), listOf(clock), 0,
            4, 5, 1, 0, 1, 1, exceptKey = "x")
        assertTrue(plan != null)
        assertEquals(0 to 1,
            plan!!.widgetMoves[WidgetDragState.CLOCK_ID])
        // Clock onto widget pushes widget.
        val widgets = listOf(clock,
            PlacedWidget(0, 7, 2, 1, 0, 2))
        val plan2 = planPush(emptyList(), widgets, 0,
            4, 5, 0, 2, 4, 2,
            exceptWidgetId = WidgetDragState.CLOCK_ID)
        assertTrue(plan2 != null)
        assertEquals(setOf(7), plan2!!.widgetMoves.keys)
    }

    // --- Suggested vanish: drop decision ---
    @Test fun upwardMoveOnPageNeverRemoves() {
        // Ghost centre well down the page after a big
        // upward drag: Place, never Remove (the old
        // relative -260px rule deleted here).
        assertEquals(WidgetDropDecision.Place,
            widgetDropDecision(true, 600f, 288f, true))
        assertEquals(WidgetDropDecision.Place,
            widgetDropDecision(true, 289f, 288f, true))
        // Inside the fixed pill strip: Remove.
        assertEquals(WidgetDropDecision.Remove,
            widgetDropDecision(true, 200f, 288f, true))
        assertEquals(WidgetDropDecision.Remove,
            widgetDropDecision(true, 200f, 288f, false))
        // Not remove-aware (direct edit drag): never.
        assertEquals(WidgetDropDecision.Place,
            widgetDropDecision(false, 100f, 288f, true))
        // Blocked on page: cancel home, widget returns.
        assertEquals(WidgetDropDecision.CancelHome,
            widgetDropDecision(true, 600f, 288f, false))
    }

    // --- Capsule anchor px ---
    @Test fun capsuleAnchorExactAndOrderFree() {
        var frames = capsuleAnchorsWith("", 170, 1248, 1823)
        frames = capsuleAnchorsWith(frames, 60, 1823, 1248)
        assertEquals(170,
            capsuleAnchorTopPx(frames, 1248, 1823))
        assertEquals(60,
            capsuleAnchorTopPx(frames, 1823, 1248))
        var frames2 = capsuleAnchorsWith("", 60, 1823, 1248)
        frames2 = capsuleAnchorsWith(frames2, 170, 1248, 1823)
        assertEquals(170,
            capsuleAnchorTopPx(frames2, 1248, 1823))
    }

    @Test fun capsuleAnchorSwappedAndFarRejected() {
        val frames = capsuleAnchorsWith("", 60, 1248, 1823)
        // Swapped dims = other orientation: never.
        assertEquals(-1,
            capsuleAnchorTopPx(frames, 1823, 1248))
        // Far surface (outer screen): never.
        assertEquals(-1,
            capsuleAnchorTopPx(frames, 1080, 2400))
        // Near same-shape (rounding): accepted.
        assertEquals(60,
            capsuleAnchorTopPx(frames, 1250, 1820))
        // Stale/malformed entries ignored.
        assertEquals(-1, capsuleAnchorTopPx(
            "garbage;0x0:50;1248x1823:9999", 1248, 1823))
        assertEquals(-1, capsuleAnchorTopPx("", 1248, 1823))
    }

    // --- Media close suppression (existing rules) ---
    @Test fun mediaCloseSuppressionHolds() {
        val d = MediaDismissal(1000L, 2000L)
        // Same notification re-seed: suppressed.
        assertTrue(mediaReseedSuppressed(d, 1000L,
            false, 5000L))
        // Repost inside churn grace: suppressed.
        assertTrue(mediaReseedSuppressed(d, 3000L,
            false, 5000L))
        // Genuinely playing again: not suppressed.
        assertEquals(false, mediaReseedSuppressed(d,
            3000L, true, 5000L))
    }

    // --- Trigger touch area = handle strip ---
    @Test fun triggerTouchIsHandleStripOnly() {
        assertTrue(TASKBAR_TRIGGER_BOTTOM_WIDTH_DP <= 80)
        assertTrue(TASKBAR_TRIGGER_BOTTOM_HEIGHT_DP <= 20)
        assertTrue(TASKBAR_TRIGGER_SIDE_WIDTH_DP <= 20)
        assertTrue(TASKBAR_TRIGGER_SIDE_HEIGHT_DP <= 96)
        // Handle still visible inside the strip.
        assertTrue(TASKBAR_HANDLE_BOTTOM_WIDTH_DP <
            TASKBAR_TRIGGER_BOTTOM_WIDTH_DP)
        assertTrue(TASKBAR_HANDLE_SIDE_HEIGHT_DP <
            TASKBAR_TRIGGER_SIDE_HEIGHT_DP)
    }

    // --- Layout inheritance both ways ---
    @Test fun inheritSideToBottomNoOverlap() {
        val pins = listOf(
            PinnedApp(0, "a", 0, 2), PinnedApp(0, "b", 1, 2),
            PinnedApp(0, "folder:f1", 2, 2),
            PinnedApp(0, "c", 3, 4), PinnedApp(1, "d", 0, 0))
        val widgets = listOf(PlacedWidget(0, 5, 4, 2, 0, 0))
        val out = inheritLayout(pins, widgets,
            4, 5, 5, 5, clockPage = -1)
        assertEquals(pins.map { it.key },
            out.pinned.map { it.key })
        assertEquals(1, out.widgets.size)
        val cells = out.pinned.map {
            Triple(it.page, it.col, it.row) }
        assertEquals(cells.size, cells.distinct().size)
        val w = out.widgets.first()
        assertTrue(out.pinned.none { it.page == w.page &&
            it.col in w.col until w.col + w.cols &&
            it.row in w.row until w.row + w.rows })
        assertTrue(out.pagesNeeded >= 2)
    }

    @Test fun inheritBottomToSideSpillsPage() {
        // Dense 5x5 -> 4x5: overflow spills to a new
        // page instead of dropping/overlapping.
        val pins = (0 until 5).flatMap { c ->
            (0 until 5).map { r -> PinnedApp(0, "$c$r", c, r) } }
        val out = inheritLayout(pins, emptyList(),
            5, 5, 4, 5, clockPage = 0, clockRow = 0)
        assertEquals(25, out.pinned.size)
        val cells = out.pinned.filter { it.col >= 0 }
            .map { Triple(it.page, it.col, it.row) }
        assertEquals(cells.size, cells.distinct().size)
        assertTrue(out.pagesNeeded >= 2)
        // Clock rows on page 0 stay clear.
        assertTrue(out.pinned.none {
            it.page == 0 && it.row in 0..1 })
    }

    @Test fun inheritPreservesRelativePosition() {
        val pins = listOf(PinnedApp(0, "tl", 0, 0),
            PinnedApp(0, "br", 7, 5))
        val out = inheritLayout(pins, emptyList(),
            8, 6, 4, 5, clockPage = -1)
        assertEquals(0 to 0,
            out.pinned[0].col to out.pinned[0].row)
        assertEquals(3 to 4,
            out.pinned[1].col to out.pinned[1].row)
    }

    // --- Capsule shade inclusion ---
    @Test fun capsuleIncludesShadeVisible() {
        // Amazon dispatch: LOW importance, visible.
        assertTrue(capsuleIncludesNotification(
            2, 0, false, false, false, false))
        // Group summary alone: visible entry, in.
        assertTrue(capsuleIncludesNotification(
            3, 0, true, false, false, false))
        // Summary with children: children represent.
        assertEquals(false, capsuleIncludesNotification(
            3, 0, true, true, false, false))
        // MIN/NONE minimised/silent: out.
        assertEquals(false, capsuleIncludesNotification(
            1, 0, false, false, false, false))
        assertEquals(false, capsuleIncludesNotification(
            0, 0, false, false, false, false))
        // Suspended: out. Live: in even at LOW.
        assertEquals(false, capsuleIncludesNotification(
            3, 0, false, false, true, false))
        assertTrue(capsuleIncludesNotification(
            2, -1, false, false, false, true))
    }

    // --- Widget span density ---
    @Test fun spanScalesWithDensity() {
        // v118: 4 cells = 250dp physical (70n-30),
        // nearest span: 35dp cells -> 7, 45 -> 6.
        assertEquals(4, densityScaledSpan(4, 70f))
        assertEquals(7, densityScaledSpan(4, 35f))
        assertEquals(6, densityScaledSpan(4, 45f))
        val sug = suggestedSizeOptions(8, 8)
        assertTrue(sug.any { it.first == 8 })
        assertTrue(sug.all { it.first <= 8 &&
            it.second <= 8 })
        val opts = widgetSizeOptions(
            targetCols = 8, targetRows = 4,
            minCols = 4, minRows = 2,
            maxCols = 8, maxRows = 8,
            gridCols = 8, gridRows = 8,
            reservedTopRows = 0,
            resizeHorizontal = true,
            resizeVertical = true)
        assertTrue(opts.any { it.first == 8 })
        assertTrue(opts.size > 4)
    }

    @Test fun miniBubbleCentresOnDock() {
        // Narrow: centre = dock centre.
        assertEquals(0f, miniBubbleCentreOffsetDp(
            1, 1, false, false), 0.01f)
        // Messenger+timer (~88dp): above threshold,
        // unchanged edge rule.
        assertTrue(miniBubbleWidthDp(1, 1, true,
            false) >= DOCK_SURFACE_WIDTH_DP)
        assertTrue(miniBubbleCentreOffsetDp(
            1, 1, true, false) > 0f)
    }
    @Test fun gridDensityPreservesWidgetSize() {
        // 2x2 widget on 4x5 -> 8x8 grid: span
        // doubles-ish, never stays 2 (broken tile).
        val w = PlacedWidget(0, 7, 2, 2, 0, 2)
        val out = inheritLayout(emptyList(),
            listOf(w), 4, 5, 8, 8)
        val got = out.widgets.single()
        assertTrue(got.cols >= 4)
        assertTrue(got.rows >= 3)
    }

    @Test fun widgetNativeDpEqualsFootprint() {
        val (foot, native) = widgetFootprintDp(
            4, 2, 90f, 104f, 100)
        assertEquals(foot.first, native.first, 0.01f)
        assertEquals(foot.second, native.second, 0.01f)
        // v202 Item W: at 200% the reported size is
        // STILL the footprint (was foot/2 under the
        // removed distort layer) — changed
        // deliberately with the fix.
        val (_, native200) = widgetFootprintDp(
            4, 2, 90f, 104f, 200)
        assertEquals(foot.first, native200.first,
            0.01f)
    }

    // --- Handle scheme ---
    @Test fun handlePaletteFollowsSystem() {
        // v118: handle follows the Boo(k) scheme in
        // every combination (light scheme on a dark
        // system/wallpaper no longer gets a dark
        // handle against white tiles).
        for (sys in listOf(true, false))
            for (light in listOf(true, false))
                assertEquals(HandlePaletteKind.Theme,
                    handlePaletteKind(sys, light))
    }
}
