package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v161 (Barney): minimised For now capsule is
 *  icon-sized, same as a notification — container
 *  is the plain 92dp rail (not the old 176dp label
 *  pill), so home and overlay windows agree and
 *  the single-icon pill centres on the dock column
 *  exactly like a one-notification bubble. */
class V161Test {
    @Test fun intentMiniContainerIsNotificationRail() {
        assertEquals(CAPSULE_RAIL_WIDTH_DP,
            CAPSULE_INTENT_MINI_WIDTH_DP, 0f)
        assertEquals(92f,
            CAPSULE_INTENT_MINI_WIDTH_DP, 0f)
        // Same container a single notification gets.
        assertEquals(
            miniCapsuleContainerForApps(
                listOf("com.example.app"),
                shownHasCall = false,
                shownHasMedia = false),
            CAPSULE_INTENT_MINI_WIDTH_DP, 0f)
    }

    @Test fun intentMiniPillIsIconSized() {
        // Pill metrics mirror SharedMiniBubble's
        // single-icon item: 20dp horizontal padding
        // + 26dp icon row = 46dp wide, narrower
        // than the dock surface, so it centres on
        // the dock centre (offset 0) like a narrow
        // notification bubble.
        val pillWidthDp = 20f + 26f
        assertTrue(pillWidthDp < DOCK_SURFACE_WIDTH_DP)
        assertEquals(0f, miniBubbleCentreOffsetDp(
            shownCount = 1, total = 1,
            hasCall = false, hasMedia = false), 0f)
        assertEquals(pillWidthDp, miniBubbleWidthDp(
            shownCount = 1, total = 1,
            hasCall = false, hasMedia = false), 0f)
    }
}

/** v161 capsule covering search: intent dwell
 *  arms only on the phase-0 crossing, never at
 *  expiry (phase 1) — the self-extending loop. */
class V161IntentDwellTest {
    @Test fun armsOnlyOnCrossing() {
        // Crossing / first relevance: phase 0.
        assertTrue(capsuleIntentDwellArm(
            true, false, false, false, false,
            false, 0, 0L, 10_000L))
        // Dwell expiry wakeup: phase still 1,
        // deadline passed — must NOT re-arm.
        assertFalse(capsuleIntentDwellArm(
            true, false, false, false, false,
            false, 1, 9_000L, 10_000L))
        // Pancaked stays pancaked.
        assertFalse(capsuleIntentDwellArm(
            true, false, false, false, true,
            false, 2, 0L, 10_000L))
        // Notifications use their own dwell.
        assertFalse(capsuleIntentDwellArm(
            true, true, false, false, false,
            false, 0, 0L, 10_000L))
        // Foreground/expanded never arm.
        assertFalse(capsuleIntentDwellArm(
            true, false, true, false, false,
            false, 0, 0L, 10_000L))
        assertFalse(capsuleIntentDwellArm(
            true, false, false, true, false,
            false, 0, 0L, 10_000L))
        // Deadline still running: no re-arm.
        assertFalse(capsuleIntentDwellArm(
            true, false, false, false, false,
            false, 0, 20_000L, 10_000L))
    }
}
