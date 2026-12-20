package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v105 (Barney 20 Dec video over My Files):
 *  Library backdrop gradual + readable, X/handle
 *  taps reach the Library (shown taskbar window
 *  rail-only while it is open), capsule clears
 *  the header controls, taskbar alone unchanged. */
class V105LibraryTest {

    @Test fun shownWindowRailOnlyWhileLibraryOpen() {
        // Bar alone: full-screen (tap-outside, menu,
        // drag zones keep the whole surface).
        assertFalse(taskbarShownRailOnly(
            shown = true, libraryOpen = false,
            menuOpen = false, wasRailOnly = false,
            windowShown = true))
        // Library alongside: rail/band only, so the
        // overlay window cannot eat Library taps.
        assertTrue(taskbarShownRailOnly(
            shown = true, libraryOpen = true,
            menuOpen = false, wasRailOnly = false,
            windowShown = true))
        // Submenu over the Library expands again.
        assertFalse(taskbarShownRailOnly(
            shown = true, libraryOpen = true,
            menuOpen = true, wasRailOnly = true,
            windowShown = true))
        // Slide-out keeps its geometry either way.
        assertTrue(taskbarShownRailOnly(
            shown = false, libraryOpen = false,
            menuOpen = false, wasRailOnly = true,
            windowShown = true))
        assertFalse(taskbarShownRailOnly(
            shown = false, libraryOpen = false,
            menuOpen = false, wasRailOnly = false,
            windowShown = true))
        // Nothing shown: never rail-only.
        assertFalse(taskbarShownRailOnly(
            shown = false, libraryOpen = false,
            menuOpen = false, wasRailOnly = true,
            windowShown = false))
    }

    @Test fun triggerTouchableRules() {
        // Idle over an app: summonable.
        assertTrue(taskbarTriggerTouchable(
            hidden = false, libraryOpen = false))
        // Shown alone: still touchable so the summon
        // swipe can continue into the Library (v104).
        assertTrue(taskbarTriggerTouchable(
            hidden = false, libraryOpen = false))
        // Library open: strip must not sit touchable
        // over the Library activity.
        assertFalse(taskbarTriggerTouchable(
            hidden = false, libraryOpen = true))
        // Launcher/keyboard: zero trigger regardless.
        assertFalse(taskbarTriggerTouchable(
            hidden = true, libraryOpen = false))
        assertFalse(taskbarTriggerTouchable(
            hidden = true, libraryOpen = true))
    }

    @Test fun libraryBackdropReadableAndGradual() {
        for (dock in listOf("left", "right", "bottom")) {
            val stops = libraryBackdropAlphaStops(dock)
            // Ordered stops, strong sheet through the
            // middle, fading only at the rail edge.
            assertEquals(stops.map { it.first },
                stops.map { it.first }.sorted())
            assertTrue(stops.maxOf { it.second } >= .95f)
            assertTrue(stops.minOf { it.second } >= .90f)
            // Rail-adjacent edge is the faintest stop.
            val railEdge = when (dock) {
                "left" -> stops.first().second
                else -> stops.last().second }
            assertEquals(stops.minOf { it.second },
                railEdge, 0.001f)
        }
        // v107: opaque sheet at every slide
        // fraction (translation reveals it).
        assertEquals(.96f, libraryBackdropAlpha(.96f, 0f),
            0.001f)
        assertEquals(.96f, libraryBackdropAlpha(.96f, .5f),
            0.001f)
        assertEquals(.96f, libraryBackdropAlpha(.96f, 1f),
            0.001f)
        assertEquals(.96f, libraryBackdropAlpha(.96f, 2f),
            0.001f)
    }

    @Test fun railBackdropOnlyWithLibrary() {
        for (dock in listOf("left", "right", "bottom")) {
            val stops = taskbarRailBackdropStops(dock)
            assertTrue(stops.all { it.second in .5f..1f })
            // Strongest at the dock edge.
            val dockEdge = when (dock) {
                "left" -> stops.first().second
                else -> stops.last().second }
            assertEquals(stops.maxOf { it.second },
                dockEdge, 0.001f)
        }
        // Alpha is the Library open fraction (layer
        // alpha in Taskbar.kt): taskbar alone = 0,
        // exact dock copy with no extra background.
        // v107: rail layer alpha is openFraction
        // itself in Taskbar.kt, not this function.
        assertEquals(.88f, libraryBackdropAlpha(.88f, 0f),
            0.001f)
    }

    @Test fun headerInsetClearsCapsule() {
        // No capsule: home geometry untouched.
        for (dock in listOf("left", "right", "bottom"))
            assertEquals(0, libraryHeaderEndInsetDp(
                dock, capsulePresent = false, rtl = false))
        // Capsule on the controls' side: shift clear.
        assertTrue(libraryHeaderEndInsetDp(
            "right", capsulePresent = true,
            rtl = false) > 0)
        assertTrue(libraryHeaderEndInsetDp(
            "bottom", capsulePresent = true,
            rtl = false) >
            libraryHeaderEndInsetDp(
                "right", capsulePresent = true,
                rtl = false))
        // Left dock, LTR: capsule left, controls
        // right — no inset needed.
        assertEquals(0, libraryHeaderEndInsetDp(
            "left", capsulePresent = true, rtl = false))
        // RTL mirrors the controls to the left.
        assertTrue(libraryHeaderEndInsetDp(
            "left", capsulePresent = true, rtl = true) > 0)
        assertEquals(0, libraryHeaderEndInsetDp(
            "right", capsulePresent = true, rtl = true))
    }

    @Test fun librarySwipeNeedsDeliberateTravel() {
        // Taskbar-only swipe: even slow and held,
        // travel inside the old 72dp stage (and
        // well past it) never opens the Library,
        // side or bottom dock.
        for (dock in listOf("left", "right", "bottom")) {
            assertFalse(taskbarLibrarySwipeArmed(
                dock, 72f, 2_000L, 0f))
            assertFalse(taskbarLibrarySwipeArmed(
                dock, 120f, 2_000L, 0f))
        }
        // Fast flick through the new minimum:
        // not armed (no hold yet, still fast).
        assertFalse(taskbarLibrarySwipeArmed(
            "right", 160f, 120L, 1300f))
        assertFalse(taskbarLibrarySwipeArmed(
            "bottom", 180f, 120L, 1500f))
        // Same travel held / deliberate pace:
        // armed, same gesture.
        assertTrue(taskbarLibrarySwipeArmed(
            "right", 160f, 350L, 200f))
        assertTrue(taskbarLibrarySwipeArmed(
            "left", 152f, 300L, 0f))
        assertTrue(taskbarLibrarySwipeArmed(
            "bottom", 168f, 400L, 300f))
        // Held long enough but still flicking
        // fast past the minimum: wait for the
        // pace to drop or travel further.
        assertFalse(taskbarLibrarySwipeArmed(
            "right", 170f, 400L, 1400f))
        // Very long swipe is deliberate however
        // fast (minimum + 72dp).
        assertTrue(taskbarLibrarySwipeArmed(
            "right", 224f, 150L, 1600f))
        assertTrue(taskbarLibrarySwipeArmed(
            "bottom", 240f, 150L, 1600f))
        // Just under the minimum never arms.
        assertFalse(taskbarLibrarySwipeArmed(
            "bottom", 167f, 2_000L, 0f))
    }

    @Test fun backRetractsTaskbarAlone() {
        // Bar alone: focusable, Back hides it
        // (consumed, app does not navigate).
        assertTrue(taskbarShownFocusable(
            shown = true, libraryOpen = false,
            menuOpen = false))
        assertEquals("hide", taskbarBackAction(
            shown = true, libraryOpen = false,
            menuOpen = false))
        // Library open: not focusable (Library
        // activity owns Back -> taskbar), and
        // our handler would not act anyway.
        assertFalse(taskbarShownFocusable(
            shown = true, libraryOpen = true,
            menuOpen = false))
        assertEquals("none", taskbarBackAction(
            shown = true, libraryOpen = true,
            menuOpen = false))
        // Submenu over either: focusable, Back
        // closes the menu first.
        assertTrue(taskbarShownFocusable(
            shown = true, libraryOpen = true,
            menuOpen = true))
        assertEquals("menu", taskbarBackAction(
            shown = true, libraryOpen = true,
            menuOpen = true))
        assertEquals("menu", taskbarBackAction(
            shown = true, libraryOpen = false,
            menuOpen = true))
        // Hidden / sliding out: no focus, no act.
        assertFalse(taskbarShownFocusable(
            shown = false, libraryOpen = false,
            menuOpen = false))
        assertEquals("none", taskbarBackAction(
            shown = false, libraryOpen = false,
            menuOpen = false))
        // One press arriving twice acts once.
        assertTrue(taskbarBackDebounced(1_000L, 1_100L))
        assertFalse(taskbarBackDebounced(1_000L, 1_400L))
        assertFalse(taskbarBackDebounced(0L, 100L))
    }

    @Test fun retractHandleClearsHeaderAndTiles() {
        // Bottom dock: bottom-centre above the
        // dock band, never top-centre over the
        // header Edit/Sort/X + capsule.
        assertEquals("bottomCenter",
            libraryRetractHandlePlacement("bottom"))
        // Reserved bottom inset clears the 56dp
        // touch strip; side docks unchanged.
        assertTrue(libraryRetractBottomInsetDp(
            "bottom") > 56)
        assertEquals(34, libraryRetractBottomInsetDp(
            "left"))
        assertEquals(34, libraryRetractBottomInsetDp(
            "right"))
        // Side docks: opposite edge mid-height.
        assertEquals("centerLeft",
            libraryRetractHandlePlacement("right"))
        assertEquals("centerRight",
            libraryRetractHandlePlacement("left"))
        // Side content inset on the handle's
        // physical side: 26dp page padding + 20
        // clears the 46dp touch strip; RTL
        // mirrors logical start/end.
        assertEquals(20 to 0,
            libraryRetractSideInsetsDp("right", false))
        assertEquals(0 to 20,
            libraryRetractSideInsetsDp("right", true))
        assertEquals(0 to 20,
            libraryRetractSideInsetsDp("left", false))
        assertEquals(20 to 0,
            libraryRetractSideInsetsDp("left", true))
        assertEquals(0 to 0,
            libraryRetractSideInsetsDp("bottom", false))
        assertEquals(0 to 0,
            libraryRetractSideInsetsDp("bottom", true))
    }
}
