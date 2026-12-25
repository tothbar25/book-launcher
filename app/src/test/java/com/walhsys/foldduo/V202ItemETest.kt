package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** v202 ITEM E (separately reported): the two
 *  small fixes from the widget-page edit-model
 *  audit (D1 + D5).
 *
 *  D1 — the book-strip edit clamp keyed on
 *  SLOT occupancy (hasDiscoverPage = the left
 *  slot holds anything) while its three
 *  sibling implementations of the same v23
 *  rule key on page TYPE. With a Widgets left
 *  page, a successful drag to page 1 stranded
 *  the edit session: snap 0 (the [Widgets,
 *  page 1] spread) was clamped away for the
 *  rest of the session. bookEditMinIndex is
 *  the type-keyed decision both clamp sites
 *  (release target + drag clamp) now share.
 *
 *  D5 — ensurePlaced's overflow walk advanced
 *  target + 1, so a widget overflowing a full
 *  Widgets page (-2) walked to -1 — the App
 *  Library's code, which has no grid — and
 *  was homed there, rendering nowhere.
 *  overflowNextPage advances in pager order
 *  and never returns -1.
 */
class V202ItemETest {

    private fun src(name: String): String {
        val rel = "src/main/java/com/walhsys/" +
            "foldduo/$name"
        val a = File(rel)
        if (a.exists()) return a.readText()
        return File("app/$rel").readText()
    }

    @Test fun clampStaysZeroOnAWidgetsLeftPage() {
        // THE D1 case: editing, left slot
        // occupied, mode widgets, >= 2 user
        // pages — snap 0 must stay reachable.
        assertEquals(0, bookEditMinIndex(
            pageEdit = true, hasDiscoverPage = true,
            leftPageMode = "widgets",
            userPageCount = 2))
        assertEquals(0, bookEditMinIndex(
            pageEdit = true, hasDiscoverPage = true,
            leftPageMode = "widgets",
            userPageCount = 5))
    }

    @Test fun clampStillExcludesDiscover() {
        // The v23 rule's designed case is
        // unchanged for every Discover variant.
        for (mode in listOf("discover",
                "entertainment", "combined")) {
            assertEquals(1, bookEditMinIndex(
                pageEdit = true,
                hasDiscoverPage = true,
                leftPageMode = mode,
                userPageCount = 2))
            assertEquals(1, bookEditMinIndex(
                pageEdit = true,
                hasDiscoverPage = true,
                leftPageMode = mode,
                userPageCount = 8))
        }
    }

    @Test fun clampPreconditionsUnchanged() {
        // Not editing, empty left slot, or a
        // single user page: no clamp, as before.
        assertEquals(0, bookEditMinIndex(
            pageEdit = false, hasDiscoverPage = true,
            leftPageMode = "discover",
            userPageCount = 3))
        assertEquals(0, bookEditMinIndex(
            pageEdit = true, hasDiscoverPage = false,
            leftPageMode = "off",
            userPageCount = 3))
        assertEquals(0, bookEditMinIndex(
            pageEdit = true, hasDiscoverPage = true,
            leftPageMode = "discover",
            userPageCount = 1))
    }

    @Test fun bothClampSitesUseTheSharedDecision() {
        val h = src("HomePages.kt")
        // Definition + release target + drag
        // clamp.
        assertTrue(h.split("bookEditMinIndex(")
            .size - 1 >= 3)
    }

    @Test fun overflowWalkNeverReturnsMinusOne() {
        // From the Widgets page the walk goes
        // to user page 0, then on in order, and
        // exhausts to null — never -1.
        assertEquals(0, overflowNextPage(-2, 3))
        assertEquals(1, overflowNextPage(0, 3))
        assertEquals(2, overflowNextPage(1, 3))
        assertNull(overflowNextPage(2, 3))
        // A full walk from -2 visits only real
        // pages.
        val visited = mutableListOf<Int>()
        var t: Int? = -2
        while (t != null) {
            t = overflowNextPage(t, 4)
            if (t != null) visited += t
        }
        assertEquals(listOf(0, 1, 2, 3), visited)
        assertFalse(visited.contains(-1))
        // One user page: -2 -> 0 -> exhausted.
        assertEquals(0, overflowNextPage(-2, 1))
        assertNull(overflowNextPage(0, 1))
        // No user pages: straight to exhausted
        // (the caller creates one via
        // overflowPage()).
        assertNull(overflowNextPage(-2, 0))
    }

    @Test fun overflowWalkIsWiredIntoEnsurePlaced() {
        val m = src("MainActivity.kt")
        assertFalse(m.contains(
            "target + 1 < userPageCount"))
        assertEquals(2, m.split(
            "overflowNextPage(target,").size - 1)
    }
}
