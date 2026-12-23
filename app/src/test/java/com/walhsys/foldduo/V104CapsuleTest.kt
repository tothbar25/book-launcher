package com.walhsys.foldduo

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v104 (Barney 20 Dec): ongoing call minimised bubble
 *  shows 3s then retracts to pancake, overlay AND home;
 *  tap pancake summons the bubble (timer visible),
 *  idle 3s pancakes again; swipe-out pancakes. Only a
 *  ringing call stays full (supersedes v69). */
class V104CapsuleTest {

    private fun call(ringing: Boolean) = IslandEvent(
        id = 1, appLabel = "Phone", pkg = "com.test.dialer",
        title = "Call", text = "", ongoing = true,
        key = "call1", isCall = true,
        callRinging = ringing)

    @After fun resetState() {
        IslandState.events.value = emptyList()
        IslandState.selectedKey.value = null
        IslandState.mode.value = CapsuleMode.Minimised
        IslandState.expandedByUser.value = false
        IslandState.autoMinimiseAtMs.value = 0L
        IslandState.overlayShowUntilMs.value = 0L
        IslandState.launcherLiveShowUntilMs.value = 0L
        IslandState.overlayPancaked.value = false
        IslandState.userPancaked.value = false
        IslandState.launcherForeground.value = false
    }

    @Test fun onlyRingingCallStaysFull() {
        assertTrue(capsuleCallStaysFull(true, true))
        assertFalse(capsuleCallStaysFull(true, false))
        assertFalse(capsuleCallStaysFull(false, true))
        assertFalse(capsuleCallStaysFull(false, false))
    }

    @Test fun ongoingCallPancakesOverlayAfterWindow() {
        val ongoing = capsuleCallStaysFull(true, false)
        // Inside the 3s window: full minimised bubble.
        assertEquals(1, overlayCapsulePhase(
            true, false, false, ongoing, 100, 3100))
        // At/past the deadline: edge pancake.
        assertEquals(2, overlayCapsulePhase(
            true, false, false, ongoing, 3100, 3100))
        assertEquals(2, overlayCapsulePhase(
            true, false, false, ongoing, 999_999, 3100))
        // Expanded ongoing call stays full (idle timer
        // retracts it, the phase alone does not).
        assertEquals(1, overlayCapsulePhase(
            true, false, true, ongoing, 999_999, 3100))
        // Ringing stays full long past any window.
        assertEquals(1, overlayCapsulePhase(
            true, false, false,
            capsuleCallStaysFull(true, true), 999_999, 3100))
    }

    @Test fun ongoingCallPancakesHomeAfterWindow() {
        val ongoing = capsuleCallStaysFull(true, false)
        assertFalse(launcherLivePancaked(
            true, ongoing, false, 100, 3100))
        assertTrue(launcherLivePancaked(
            true, ongoing, false, 3100, 3100))
        assertTrue(launcherLivePancaked(
            true, ongoing, false, 999_999, 3100))
        // Ringing never home-pancakes; expanded neither.
        assertFalse(launcherLivePancaked(
            true, capsuleCallStaysFull(true, true),
            false, 999_999, 3100))
        assertFalse(launcherLivePancaked(
            true, ongoing, true, 999_999, 3100))
        // Library: ongoing pancakes, ringing stays.
        assertTrue(libraryCapsulePancaked(
            true, true, false, ongoing, false))
        assertFalse(libraryCapsulePancaked(
            true, true, false,
            capsuleCallStaysFull(true, true), false))
    }

    @Test fun crossingGuardAppliesToOngoingNotRinging() {
        // Just left the launcher pancaked: an ongoing
        // call repost must not flash full; ringing may.
        assertTrue(overlayReFullSuppressed(
            1000, 500, false,
            capsuleCallStaysFull(true, false)))
        assertFalse(overlayReFullSuppressed(
            1000, 500, false,
            capsuleCallStaysFull(true, true)))
    }

    @Test fun homeCallActiveMeansRingingOnly() {
        // MainActivity passes only isCall; the shim
        // resolves ringing from live capsule state.
        IslandState.events.value = listOf(call(false))
        assertFalse(capsuleCallActive(true))
        IslandState.events.value = listOf(call(true))
        assertTrue(capsuleCallActive(true))
        assertFalse(capsuleCallActive(false))
    }

    @Test fun swipeOutPancakesOngoingCall() {
        IslandState.events.value = listOf(call(false))
        IslandState.selectedKey.value = "call1"
        IslandState.mode.value = CapsuleMode.Expanded
        IslandState.swipeOutToPancake()
        assertEquals(CapsuleMode.Minimised,
            IslandState.mode.value)
        assertTrue(IslandState.userPancaked.value)
        assertTrue(IslandState.overlayPancaked.value)
        assertEquals(0L, IslandState.overlayShowUntilMs.value)
        assertTrue(IslandState.launcherLiveShowUntilMs.value <=
            System.currentTimeMillis())
    }

    @Test fun swipeOutKeepsRingingCallFull() {
        IslandState.events.value = listOf(call(true))
        IslandState.selectedKey.value = "call1"
        IslandState.swipeOutToPancake()
        assertFalse(IslandState.userPancaked.value)
        assertFalse(IslandState.overlayPancaked.value)
        assertTrue(IslandState.overlayShowUntilMs.value >
            System.currentTimeMillis())
    }

    @Test fun idleExpandedOngoingRetractsStraightToPancake() {
        // v146 supersedes the v104 straight-to-
        // pancake: automatic retract lands on the
        // minimised bubble and dwells (Barney
        // overlay-vs-launcher videos 22 Dec).
        IslandState.events.value = listOf(call(false))
        IslandState.selectedKey.value = "call1"
        IslandState.mode.value = CapsuleMode.Expanded
        val before = System.currentTimeMillis()
        IslandState.minimise(liveRetract = true)
        assertEquals(CapsuleMode.Minimised,
            IslandState.mode.value)
        assertFalse(IslandState.overlayPancaked.value)
        assertTrue(IslandState.overlayShowUntilMs.value >=
            before + CAPSULE_MORPH_TWEEN_MS +
                OVERLAY_AFTER_MINIMISE_MS)
    }

    @Test fun plainMinimiseGivesOngoingBubbleThreeSeconds() {
        // Tap-outside / action minimise: bubble window
        // on both surfaces, then the deadlines pancake.
        IslandState.events.value = listOf(call(false))
        IslandState.selectedKey.value = "call1"
        IslandState.mode.value = CapsuleMode.Expanded
        val before = System.currentTimeMillis()
        IslandState.minimise()
        assertFalse(IslandState.overlayPancaked.value)
        assertTrue(IslandState.overlayShowUntilMs.value >=
            before + OVERLAY_SHOW_MS)
        assertTrue(
            IslandState.launcherLiveShowUntilMs.value >=
                before + OVERLAY_SHOW_MS)
        val deadline = IslandState.overlayShowUntilMs.value
        assertEquals(2, overlayCapsulePhase(
            true, false, false,
            capsuleCallStaysFull(true, false),
            deadline, deadline))
        assertTrue(launcherLivePancaked(
            true, capsuleCallStaysFull(true, false),
            false, deadline, deadline))
    }
}

/** v104: continuous taskbar swipe + Configure gating. */
class V104TaskbarTest {
    @Test fun sideSwipeSummonsThenLibrary() {
        assertEquals(0, taskbarSwipeStage("right", true, 3f, 0f))
        assertEquals(1, taskbarSwipeStage("right", true, 20f, 0f))
        assertEquals(2, taskbarSwipeStage("right", true, 72f, 0f))
        assertEquals(2, taskbarSwipeStage("left", false, 120f, 10f))
    }
    @Test fun bottomSwipeByNavMode() {
        // v118: handle above gesture bar, so swipe-up
        // from it summons in both nav modes; the
        // system home gesture starts below it.
        assertEquals(1, taskbarSwipeStage("bottom", true, 10f, 0f))
        assertEquals(2, taskbarSwipeStage("bottom", true, 120f, 0f))
        assertEquals(1, taskbarSwipeStage("bottom", false, 10f, 0f))
        assertEquals(2, taskbarSwipeStage("bottom", false, 80f, 0f))
    }
    @Test fun crossAxisSwipeDoesNotFire() {
        assertEquals(0, taskbarSwipeStage("right", true, 80f, 90f))
    }
    @Test fun configureOnlyRealLaunchable() {
        assertTrue(widgetConfigureOffered(5, true, true, true))
        // Built-in Clock / Suggested: never.
        assertFalse(widgetConfigureOffered(-777, true, true, true))
        assertFalse(widgetConfigureOffered(-100001, true, true, true))
        assertFalse(widgetConfigureOffered(5, false, true, true))
        assertFalse(widgetConfigureOffered(5, true, false, true))
        assertFalse(widgetConfigureOffered(5, true, true, false))
    }
}

class V104FolderTest {
    @Test fun centreIsFolderEdgeIsPush() {
        assertTrue(folderCentreDrop(0f, 0f))
        assertTrue(folderCentreDrop(0.3f, -0.3f))
        assertFalse(folderCentreDrop(0.4f, 0f))
        assertFalse(folderCentreDrop(0f, 0.45f))
        assertFalse(folderCentreDrop(0.5f, 0.5f))
    }
}
