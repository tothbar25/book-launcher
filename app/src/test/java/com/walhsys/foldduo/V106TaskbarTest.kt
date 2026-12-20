package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v106 (Barney screenshots, outer bottom dock:
 *  taskbar squashed, icons oval, search pill
 *  clipped in the Library and after returning):
 *  the fixed 118dp bottom band could not contain
 *  the 110dp dock band plus the bottom frame
 *  pad, so Compose coerced dock + pill. The band
 *  is now band + pad, in its own never-resized
 *  window. */
class V106TaskbarTest {

    @Test fun bottomBandContainsBandPlusPad() {
        // No pad: exactly the 110dp band.
        assertEquals(110, taskbarBottomBandDp(0f))
        // Gesture nav pad (~24dp): 134, not 118.
        assertEquals(134, taskbarBottomBandDp(24f))
        // Button nav pad (~48dp): 158.
        assertEquals(158, taskbarBottomBandDp(48f))
        // Fractional pad rounds up, never under.
        assertEquals(135, taskbarBottomBandDp(24.2f))
        // Negative pad never shrinks the band.
        assertEquals(110, taskbarBottomBandDp(-5f))
    }

    @Test fun dockAndPillFitUncoerced() {
        for (pad in listOf(0f, 16f, 24f, 36f, 48f)) {
            val inner = taskbarBottomBandDp(pad) - pad
            // Band content after its 6dp bottom
            // padding must hold the full 104dp
            // search pill and 92dp dock row.
            assertTrue(inner - BOTTOM_PILL_BOTTOM_DP >=
                SEARCH_PILL_HEIGHT_DP)
            assertTrue(inner - BOTTOM_PILL_BOTTOM_DP >=
                BOTTOM_DOCK_HEIGHT_DP)
            // Dock/pill centre line stays the home
            // 58dp above the frame bottom.
            assertEquals(bottomDockCentreDp(),
                bottomPillCentreDp(), 0.01f)
        }
    }

    @Test fun railSelectionUnchanged() {
        // Library alongside: rail window.
        assertTrue(taskbarShownRailOnly(
            shown = true, libraryOpen = true,
            menuOpen = false, wasRailOnly = false,
            windowShown = true))
        // Bar alone / submenu: full window.
        assertTrue(!taskbarShownRailOnly(
            shown = true, libraryOpen = false,
            menuOpen = false, wasRailOnly = true,
            windowShown = true))
        assertTrue(!taskbarShownRailOnly(
            shown = true, libraryOpen = true,
            menuOpen = true, wasRailOnly = true,
            windowShown = true))
        // Slide-out keeps whichever window is up
        // (no swap, no resize, mid-slide).
        assertTrue(taskbarShownRailOnly(
            shown = false, libraryOpen = false,
            menuOpen = false, wasRailOnly = true,
            windowShown = true))
    }

    @Test fun capsuleAnchorCompensatesFrameOffset() {
        // Barney outer: home top 52px, overlay
        // frame inset one status bar (~88px).
        // Expanded: Y=-88, frame top physical 0,
        // internal padding 52 = home pixels.
        assertEquals(-88, capsuleOverlayWindowYPx(
            expanded = true, anchorPx = 52,
            frameOffsetPx = 88))
        // Minimised/pancake: physical top = anchor.
        assertEquals(52 - 88, capsuleOverlayWindowYPx(
            expanded = false, anchorPx = 52,
            frameOffsetPx = 88))
        // fitInsets honoured (offset 0): unchanged.
        assertEquals(0, capsuleOverlayWindowYPx(
            expanded = true, anchorPx = 52,
            frameOffsetPx = 0))
        assertEquals(52, capsuleOverlayWindowYPx(
            expanded = false, anchorPx = 52,
            frameOffsetPx = 0))
    }

    @Test fun mediaCloseActionDetection() {
        assertTrue(mediaCloseActionTitle("Close"))
        assertTrue(mediaCloseActionTitle("Stop"))
        assertTrue(mediaCloseActionTitle("Bezárás"))
        assertTrue(!mediaCloseActionTitle("Play"))
        assertTrue(!mediaCloseActionTitle("Next"))
    }

    @Test fun libraryHandleCentredEdgeToGrid() {
        val pad = libraryRetractChipEdgePadDp()
        // Chip centre exactly halfway edge->grid.
        assertEquals(LIBRARY_GRID_EDGE_DP / 2,
            pad + LIBRARY_RETRACT_CHIP_W_DP / 2)
        // Equal gaps, clear of both.
        assertEquals(pad, LIBRARY_GRID_EDGE_DP -
            pad - LIBRARY_RETRACT_CHIP_W_DP)
        assertTrue(pad > 0)
    }
}
