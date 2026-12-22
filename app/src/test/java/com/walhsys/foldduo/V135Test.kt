package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v135 Brick 1.2 gesture-safety must-fixes. */
class V135Test {

    @Test fun versionAndChangelog() {
        assertTrue(CURRENT_VERSION_CODE >= 141)
        val top = changelogEntries.first { it.code == 141 }
        assertEquals("0.135.0", top.version)
        assertEquals(141, top.code)
        assertTrue(top.bodyEn.contains("Off"))
        assertTrue(top.bodyHu.contains("Ki"))
    }

    @Test fun pullReservedZones() {
        val zones = PullReservedZones(
            statusGuardDp = 8f, mandatoryBottomDp = 24f,
            assistantCornerDp = 64f)
        // Pull-down from the status guard is reserved.
        assertFalse(pullStartAllowed(PullDirection.Down,
            200f, 4f, 400f, 800f, zones))
        assertTrue(pullStartAllowed(PullDirection.Down,
            200f, 40f, 400f, 800f, zones))
        // Pull-up from mandatory bottom zone reserved.
        assertFalse(pullStartAllowed(PullDirection.Up,
            200f, 790f, 400f, 800f, zones))
        // Assistant corners reserved for pull-up.
        assertFalse(pullStartAllowed(PullDirection.Up,
            20f, 760f, 400f, 800f, zones))
        assertFalse(pullStartAllowed(PullDirection.Up,
            380f, 760f, 400f, 800f, zones))
        // Centre-bottom (outside corners, above the
        // mandatory zone) and mid-screen are allowed.
        assertTrue(pullStartAllowed(PullDirection.Up,
            200f, 760f, 400f, 800f, zones))
        assertTrue(pullStartAllowed(PullDirection.Up,
            200f, 400f, 400f, 800f, zones))
        // Degenerate surface never fires.
        assertFalse(pullStartAllowed(PullDirection.Up,
            0f, 0f, 0f, 0f, zones))
    }

    @Test fun gestureOffTrulyOff() {
        assertFalse(swipeGestureEnabled("none"))
        assertFalse(swipeGestureEnabled("off"))
        assertTrue(swipeGestureEnabled("notifications"))
        assertTrue(swipeGestureEnabled("drawer"))
        assertFalse(editGestureLongPressEnabled("off"))
        assertFalse(editGesturePinchEnabled("off"))
        assertTrue(editGestureLongPressEnabled("both"))
        assertTrue(editGesturePinchEnabled("both"))
        assertTrue(editGestureLongPressEnabled("longpress"))
        assertFalse(editGesturePinchEnabled("longpress"))
        assertFalse(editGestureLongPressEnabled("pinch"))
        assertTrue(editGesturePinchEnabled("pinch"))
    }

    @Test fun exclusionLedgerCapsAt200() {
        // Expanded capsule: only the edge strip at the
        // anchor, never the full window.
        val expanded = capsuleExclusionRects(
            phase = 1, expanded = true, replying = false,
            islandLeft = false, windowWidthDp = 800f,
            windowHeightDp = 900f, anchorTopDp = 120f)
        assertEquals(1, expanded.size)
        assertEquals(36f, expanded[0].widthDp, 0.01f)
        assertEquals(72f, expanded[0].heightDp, 0.01f)
        assertEquals(800f, expanded[0].right, 0.01f)
        // Hidden and keyboard-reply clear exclusion.
        assertTrue(capsuleExclusionRects(0, false, false,
            false, 132f, 60f, 100f).isEmpty())
        assertTrue(capsuleExclusionRects(1, true, true,
            false, 800f, 900f, 120f).isEmpty())
        // Pancake strip is itself.
        val pancake = capsuleExclusionRects(2, false,
            false, true, 36f, 72f, 100f)
        assertEquals(72f, pancake[0].heightDp, 0.01f)
        // Ledger: two 150dp rects -> 150 + 50.
        val ledger = exclusionLedger(listOf(
            ExclusionRectDp(0f, 0f, 20f, 150f),
            ExclusionRectDp(0f, 200f, 20f, 350f),
            ExclusionRectDp(0f, 400f, 20f, 500f)),
            400f, 900f)
        assertEquals(2, ledger.size)
        assertEquals(200f,
            ledger.sumOf { it.heightDp.toDouble() }
                .toFloat(), 0.01f)
        // Single oversized rect trims around centre.
        val capped = capExclusionRect(
            ExclusionRectDp(0f, 0f, 20f, 900f), 400f, 900f)
        assertEquals(200f, capped.heightDp, 0.01f)
        assertEquals(450f,
            (capped.top + capped.bottom) / 2f, 0.01f)
    }

    @Test fun handleHelperDefaultsUnchanged() {
        // Default choice follows the dock exactly.
        assertEquals("right",
            taskbarHandleEdge("dock", "right"))
        assertEquals("bottom",
            taskbarHandleEdge("dock", "bottom"))
        assertEquals("left",
            taskbarHandleEdge("left", "right"))
        assertEquals("bottom",
            taskbarHandleEdge("bottom", "left"))
        // Standard geometry = settled v79/v83 sizes.
        val side = taskbarHandleGeometry("right", "standard")
        assertEquals(TASKBAR_TRIGGER_SIDE_WIDTH_DP,
            side.touchWidthDp)
        assertEquals(TASKBAR_TRIGGER_SIDE_HEIGHT_DP,
            side.touchHeightDp)
        assertEquals(TASKBAR_HANDLE_SIDE_HEIGHT_DP,
            side.visibleHeightDp, 0.01f)
        val bottom = taskbarHandleGeometry("bottom", "standard")
        assertEquals(TASKBAR_TRIGGER_BOTTOM_WIDTH_DP,
            bottom.touchWidthDp)
        assertEquals(TASKBAR_HANDLE_BOTTOM_WIDTH_DP,
            bottom.visibleWidthDp, 0.01f)
        // Size presets scale, touch height stays in
        // the exclusion budget.
        assertTrue(taskbarHandleGeometry("right", "large")
            .touchHeightDp <= 200)
        assertTrue(taskbarHandleGeometry("right", "small")
            .touchHeightDp <
            TASKBAR_TRIGGER_SIDE_HEIGHT_DP)
        // Opacity default/clamp.
        assertEquals(TASKBAR_HANDLE_FILL_ALPHA,
            taskbarHandleAlpha(TASKBAR_HANDLE_FILL_ALPHA),
            0.001f)
        assertEquals(0.10f, taskbarHandleAlpha(0f), 0.001f)
        assertEquals(0.70f, taskbarHandleAlpha(1f), 0.001f)
        assertEquals(TASKBAR_HANDLE_FILL_ALPHA,
            taskbarHandleAlpha(Float.NaN), 0.001f)
    }

    @Test fun handleOffsetClamps() {
        // Same edge as capsule: never into its zone.
        assertEquals(208, taskbarSideHandleTopDp(
            desiredTopDp = 300, offsetDp = -240,
            surfaceHeightDp = 800, triggerHeightDp = 96,
            capsuleZoneBottomDp = 200,
            sameEdgeAsCapsule = true))
        // Opposite edge may travel higher.
        assertEquals(60, taskbarSideHandleTopDp(
            desiredTopDp = 300, offsetDp = -240,
            surfaceHeightDp = 800, triggerHeightDp = 96,
            capsuleZoneBottomDp = 200,
            sameEdgeAsCapsule = false))
        // Bottom clamp.
        assertEquals(696, taskbarSideHandleTopDp(
            desiredTopDp = 600, offsetDp = 240,
            surfaceHeightDp = 800, triggerHeightDp = 96,
            capsuleZoneBottomDp = 200,
            sameEdgeAsCapsule = false))
        assertEquals(154, taskbarBottomHandleOffsetDp(
            240, 400, 76))
        assertEquals(-154, taskbarBottomHandleOffsetDp(
            -240, 400, 76))
        assertEquals(0, taskbarBottomHandleOffsetDp(
            240, 80, 76))
    }

    @Test fun triggerOneOwnerTapDecision() {
        assertTrue(taskbarTriggerTap(120, 4f, 0, false))
        assertTrue(taskbarTriggerTap(120, 4f, 0, true))
        // A swipe that reached a stage is not a tap.
        assertFalse(taskbarTriggerTap(120, 4f, 1, false))
        // Long or travelling presses are not taps.
        assertFalse(taskbarTriggerTap(600, 4f, 0, false))
        assertFalse(taskbarTriggerTap(120, 40f, 0, false))
    }

    @Test fun pancakeLongPressRemap() {
        assertEquals(PancakeGesture.Dismiss,
            pancakeLongPressAction("dismiss"))
        assertEquals(PancakeGesture.Minimise,
            pancakeLongPressAction("minimise"))
        assertEquals(PancakeGesture.None,
            pancakeLongPressAction("none"))
        // Default choice preserves settled dismiss.
        assertEquals(PancakeGesture.Dismiss,
            pancakeGestureAction(0f, 0f, 600, false, true))
        assertEquals(PancakeGesture.Minimise,
            pancakeGestureAction(0f, 0f, 600, false, true,
                "minimise"))
        assertEquals(PancakeGesture.None,
            pancakeGestureAction(0f, 0f, 600, false, true,
                "none"))
        // Tap/inward swipe still summon under every
        // long-press choice.
        assertEquals(PancakeGesture.Summon,
            pancakeGestureAction(0f, 0f, 100, false, true,
                "none"))
        assertEquals(PancakeGesture.Summon,
            pancakeGestureAction(-20f, 0f, 100, false,
                false, "minimise"))
    }

    @Test fun newPrefsExportableSecretsStillExcluded() {
        // v135 gesture/handle choices travel in export.
        for (key in listOf("swipeDown", "swipeUp",
                "editGesture", "pancakeLongPress",
                "taskbarHandleEdge", "taskbarHandleOffsetDp",
                "taskbarHandleTapOnly", "taskbarHandleOpacity",
                "taskbarHandleSize"))
            assertTrue(key, backupKeyAllowed(key))
        // PIN/learned/geometry still never travel.
        for (key in listOf("hiddenPinHash", "intentProfileV132",
                "dockCentreDp", "capsuleAnchorsPx",
                "launchCounts"))
            assertFalse(key, backupKeyAllowed(key))
    }
}
