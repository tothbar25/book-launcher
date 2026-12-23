package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v107 (Barney video + screenshots): expanded
 *  capsule mid-screen, Library show-through /
 *  squeeze-jump / abrupt return, stray handle,
 *  capsule clipped under taskbar, YouTube PiP
 *  surviving capsule X. */
class V107Test {

    @Test fun expandedCapsuleHugsDockSide() {
        for (w in listOf(360, 411, 500, 800, 900)) {
            val g = capsuleExpandedGeometry("right", w)
            // Right-edge inset always 19dp.
            assertEquals(19f, g.dockSideMarginDp, 0.01f)
            // Card + margins fit the screen.
            assertTrue(g.maxWidthDp + 38f <= w + 0.01f)
            assertTrue(g.minWidthDp <= g.maxWidthDp)
        }
        assertEquals(359f,
            CAPSULE_EXPANDED_CONTAINER_WIDTH_DP, 0.01f)
    }

    @Test fun libraryBackdropOpaqueDuringSlide() {
        for (dock in listOf("left", "right", "bottom")) {
            val stops = libraryBackdropAlphaStops(dock)
            assertTrue(stops.all { it.second >= .90f })
            for (f in listOf(0f, .25f, .5f, .75f, 1f))
                assertTrue(libraryBackdropAlpha(
                    stops.minOf { it.second }, f) >= .90f)
        }
    }

    @Test fun taskbarSwapWindowsStartAtRest() {
        // Fresh summon slides in.
        assertEquals(1f, taskbarSlideInitial(
            shown = false, libraryOpen = false,
            railWindow = false), 0.001f)
        // Library open / return / submenu swaps: rest.
        assertEquals(0f, taskbarSlideInitial(
            shown = true, libraryOpen = true,
            railWindow = true), 0.001f)
        assertEquals(0f, taskbarSlideInitial(
            shown = true, libraryOpen = false,
            railWindow = false), 0.001f)
        assertEquals(0f, taskbarSlideInitial(
            shown = true, libraryOpen = true,
            railWindow = false), 0.001f)
    }

    @Test fun mediaCloseSemanticAndCustomId() {
        // Blank title, semantic STOP (15).
        assertTrue(mediaCloseAction("", 15))
        assertTrue(mediaCloseAction("Close", 0))
        assertFalse(mediaCloseAction("Play", 0))
        assertFalse(mediaCloseAction("", 0))
        // Custom action stable ID match.
        assertTrue(mediaCloseCustomAction(
            "com.example.CLOSE", ""))
        assertTrue(mediaCloseCustomAction(null, "Stop"))
        assertFalse(mediaCloseCustomAction(
            "com.example.LIKE", "Like"))
    }

    @Test fun mediaCloseRepeatsUngated() {
        assertTrue(mediaCloseRepeatFires(false))
        assertFalse(mediaCloseRepeatFires(true))
    }
}
