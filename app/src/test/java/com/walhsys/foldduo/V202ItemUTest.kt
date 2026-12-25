package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** v202 ITEM U (separately reported): the full
 *  Widgets-page edit unification (audit §4,
 *  Barney: "Do as it's necessary to work").
 *
 *  (3) RULE CONSOLIDATION: the v23 page-edit
 *  exclusion rule had four implementations
 *  open-coding the left slot's type at >= 5
 *  sites. leftSlotIsWidgetsPage is now the
 *  ONE predicate; the pager bounce, the
 *  edit-entry turn, the edit frame, the
 *  book-strip clamp (via bookEditMinIndex),
 *  the Discover visibility gate, the -2
 *  content selection and the toolbar's
 *  Widget target all route through it.
 *  (1) DRAG INTO THE WIDGETS PAGE (D3):
 *  widgetEdgeTarget can yield -2 (edge-dwell
 *  from page 0), and dragVisiblePages counts
 *  the on-screen Widgets page as a visible
 *  drag target, so the book-mode visible-hit
 *  retarget can land on it too.
 *  (2) EDIT CONTEXT (D4): editContextPage
 *  lets the edit session address -2; the
 *  toolbar's Arrange and the Apps dialog act
 *  on it, and Add/Remove page are disabled
 *  while it is the context instead of
 *  silently targeting a user page.
 */
class V202ItemUTest {

    private fun src(name: String): String {
        val rel = "src/main/java/com/walhsys/" +
            "foldduo/$name"
        val a = File(rel)
        if (a.exists()) return a.readText()
        return File("app/$rel").readText()
    }

    // ---------- (3) the one predicate ----------

    @Test fun leftSlotPredicateKeysOnType() {
        assertTrue(leftSlotIsWidgetsPage("widgets"))
        for (mode in listOf("discover", "news",
                "entertainment", "combined", "off"))
            assertFalse(mode,
                leftSlotIsWidgetsPage(mode))
    }

    @Test fun noSiteOpenCodesTheTypeComparison() {
        // The regression pin for the
        // consolidation: outside HomeData's
        // predicate definition, the three UI
        // files must not compare the mode
        // against "widgets" directly ever
        // again.
        for (f in listOf("MainActivity.kt",
                "HomePages.kt",
                "HomeEditToolbars.kt")) {
            val s = src(f)
            assertFalse(f, s.contains(
                "leftPageMode != \"widgets\""))
            assertFalse(f, s.contains(
                "leftPageMode == \"widgets\""))
        }
        // The two files that decide about -2
        // route through the predicate directly;
        // the toolbar reaches it via
        // editContextPage (HomeData).
        for (f in listOf("MainActivity.kt",
                "HomePages.kt"))
            assertTrue(f, src(f).contains(
                "leftSlotIsWidgetsPage("))
    }

    // ---------- (1) drag into -2 ----------

    @Test fun edgeTargetCanYieldTheWidgetsPage() {
        // Leftward from page 0 with a Widgets
        // left page: turn INTO it.
        assertEquals(-2, widgetEdgeTarget(
            0, -1, 3, leftSlotWidgets = true))
        // Without one (Discover/off): no
        // target, exactly as before.
        assertNull(widgetEdgeTarget(
            0, -1, 3, leftSlotWidgets = false))
        assertNull(widgetEdgeTarget(0, -1, 3))
        // Nothing exists left of the left slot.
        assertNull(widgetEdgeTarget(
            -2, -1, 3, leftSlotWidgets = true))
        // The pre-existing moves are unchanged.
        assertEquals(0, widgetEdgeTarget(
            -2, 1, 3, leftSlotWidgets = true))
        assertEquals(1, widgetEdgeTarget(
            0, 1, 3, leftSlotWidgets = true))
        assertEquals(2, widgetEdgeTarget(
            1, 1, 3, leftSlotWidgets = true))
        assertNull(widgetEdgeTarget(
            2, 1, 3, leftSlotWidgets = true))
        assertEquals(0, widgetEdgeTarget(
            1, -1, 3, leftSlotWidgets = true))
    }

    @Test fun visiblePagesIncludeTheWidgetsPageOnly() {
        assertEquals(setOf(-2, 0),
            dragVisiblePages(listOf(-2, 0),
                "widgets"))
        // Discover in the slot: not a target.
        assertEquals(setOf(0),
            dragVisiblePages(listOf(-2, 0),
                "discover"))
        assertEquals(setOf(0),
            dragVisiblePages(listOf(-2, 0), "off"))
        // The Library never counts, any mode.
        assertEquals(setOf(0, 1),
            dragVisiblePages(listOf(-1, 0, 1),
                "widgets"))
        assertEquals(setOf(-2, 0, 1),
            dragVisiblePages(listOf(-2, 0, 1),
                "widgets"))
    }

    @Test fun dragIntoWidgetsPageIsWired() {
        val m = src("MainActivity.kt")
        assertTrue(m.contains(
            "dragVisiblePages("))
        assertTrue(m.contains(
            "leftSlotIsWidgetsPage("))
        // The edge-dwell passes the predicate
        // into the target computation.
        val edge = m.substring(
            m.indexOf("fun onDragEdgeMove"),
            m.indexOf("fun onDragEdgeMove") + 4000)
        assertTrue(edge.contains(
            "widgetEdgeTarget(WidgetDragState.page"))
        assertTrue(edge.contains(
            "leftSlotIsWidgetsPage("))
    }

    // ---------- (2) edit context ----------

    @Test fun editContextCanBeTheWidgetsPage() {
        // Editing, Widgets page on screen:
        // the context IS -2.
        assertEquals(-2, editContextPage(
            pageEdit = true,
            visibleLogical = listOf(-2, 0),
            leftPageMode = "widgets",
            currentUserPage = 0))
        // Not editing: no edit context.
        assertEquals(1, editContextPage(
            pageEdit = false,
            visibleLogical = listOf(-2, 0),
            leftPageMode = "widgets",
            currentUserPage = 1))
        // Discover in the slot: -2 is not a
        // page, context stays the user page.
        assertEquals(1, editContextPage(
            pageEdit = true,
            visibleLogical = listOf(-2, 0),
            leftPageMode = "discover",
            currentUserPage = 1))
        // Widgets page scrolled away mid-edit:
        // context returns to the user page.
        assertEquals(2, editContextPage(
            pageEdit = true,
            visibleLogical = listOf(1, 2),
            leftPageMode = "widgets",
            currentUserPage = 2))
    }

    @Test fun toolbarActsOnTheEditContext() {
        val t = src("HomeEditToolbars.kt")
        assertTrue(t.contains("autoArrange(editPage"))
        assertTrue(t.contains(
            "DropZones.grids[editPage]"))
        assertTrue(t.contains("if (editPage == -2) -2"))
        // Add/Remove page disabled on the
        // Widgets context (two buttons).
        assertEquals(2, t.split(
            "editPage >= 0").size - 1)
        val m = src("MainActivity.kt")
        assertTrue(m.contains(
            "editContextPage(pageEdit,"))
        assertTrue(m.contains(
            "AddAppsDialog(prefs, apps, editPage)"))
        assertTrue(m.contains("editPage = editPage"))
    }
}
