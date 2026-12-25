package com.walhsys.foldduo

import org.junit.Assert.*
import org.junit.Test

/**
 * v198: swipe-out repair (both halves) + the
 * minimised capsule opening to the full card
 * stack.
 *
 * Item 1 pins capsuleSwipeDecision: recognition
 * is TOTAL DISPLACEMENT from finger-down — the
 * function takes no velocity input at all, so a
 * slow drag and a fast flick with the same
 * displacement decide identically.
 * Item 2 pins the amended home gate: a stale
 * userPancaked carried home stays vetoed
 * (v169), while the dedicated homeSwipePancaked
 * flag — armed only by an explicit on-home
 * swipe — passes.
 * Item 3 pins capsuleCardCandidates: a dismissed
 * app pick suppresses only FOR_NOW; the other
 * card types stand on their own evidence, so
 * the expanded footer is never emptied by a
 * dismissal.
 */
class V198Test {

    // ---- Item 1: displacement-based swipe ----

    @Test fun swipeBelowThresholdIsNone() {
        assertEquals(CapsuleSwipeAction.None,
            capsuleSwipeDecision(10f, 4f,
                islandLeft = false, thresholdDp = 26f))
        assertEquals(CapsuleSwipeAction.None,
            capsuleSwipeDecision(0f, 13f,
                islandLeft = false, thresholdDp = 14f))
    }

    @Test fun swipeAtThresholdIsNoneJustPastFires() {
        // Boundary: <= threshold is not a swipe.
        assertEquals(CapsuleSwipeAction.None,
            capsuleSwipeDecision(26f, 0f,
                islandLeft = false, thresholdDp = 26f))
        assertEquals(CapsuleSwipeAction.Edge,
            capsuleSwipeDecision(26.5f, 0f,
                islandLeft = false, thresholdDp = 26f))
    }

    @Test fun swipeSlowDragDisplacementDecides() {
        // The decision is a pure function of total
        // displacement: the same end displacement
        // a slow drag accumulates fires exactly
        // like a flick's. 41dp right on a right
        // dock = towards the edge at the mini
        // threshold (26dp) and the default (40dp).
        assertEquals(CapsuleSwipeAction.Edge,
            capsuleSwipeDecision(41f, 3f,
                islandLeft = false, thresholdDp = 40f))
        assertEquals(CapsuleSwipeAction.Edge,
            capsuleSwipeDecision(41f, 3f,
                islandLeft = false, thresholdDp = 26f))
        // Expanded threshold (14dp): a modest
        // 15dp drag already fires.
        assertEquals(CapsuleSwipeAction.Edge,
            capsuleSwipeDecision(15f, 2f,
                islandLeft = false,
                thresholdDp =
                    CAPSULE_EXPANDED_SWIPE_THRESHOLD_DP))
    }

    @Test fun swipeDirectionsBothDocks() {
        // Right dock: right = edge, left = away.
        assertEquals(CapsuleSwipeAction.Edge,
            capsuleSwipeDecision(50f, 0f,
                islandLeft = false, thresholdDp = 26f))
        assertEquals(CapsuleSwipeAction.Away,
            capsuleSwipeDecision(-50f, 0f,
                islandLeft = false, thresholdDp = 26f))
        // Left dock mirrors.
        assertEquals(CapsuleSwipeAction.Edge,
            capsuleSwipeDecision(-50f, 0f,
                islandLeft = true, thresholdDp = 26f))
        assertEquals(CapsuleSwipeAction.Away,
            capsuleSwipeDecision(50f, 0f,
                islandLeft = true, thresholdDp = 26f))
    }

    @Test fun swipeVerticalDominantIsVertical() {
        assertEquals(CapsuleSwipeAction.VerticalUp,
            capsuleSwipeDecision(4f, -50f,
                islandLeft = false, thresholdDp = 26f))
        assertEquals(CapsuleSwipeAction.VerticalDown,
            capsuleSwipeDecision(-4f, 50f,
                islandLeft = false, thresholdDp = 26f))
        // Diagonal: the dominant axis decides.
        assertEquals(CapsuleSwipeAction.VerticalDown,
            capsuleSwipeDecision(30f, 44f,
                islandLeft = false, thresholdDp = 26f))
        assertEquals(CapsuleSwipeAction.Edge,
            capsuleSwipeDecision(44f, 30f,
                islandLeft = false, thresholdDp = 26f))
    }

    // ---- Item 2: the home gate ----

    private fun gate(homeProper: Boolean,
                     userPancaked: Boolean = false,
                     homeSwipePancaked: Boolean = false,
                     libraryOrSearch: Boolean = false,
                     hasEvents: Boolean = true,
                     hasLive: Boolean = false,
                     expanded: Boolean = false,
                     callActive: Boolean = false,
                     summoned: Boolean = false,
                     nowMs: Long = 0L,
                     liveShowUntilMs: Long = 0L): Boolean =
        capsuleHomePancakedAll(
            homeProper = homeProper,
            userPancaked = userPancaked,
            libraryOrSearch = libraryOrSearch,
            hasEvents = hasEvents, hasLive = hasLive,
            expanded = expanded,
            callActive = callActive,
            summoned = summoned, nowMs = nowMs,
            liveShowUntilMs = liveShowUntilMs,
            homeSwipePancaked = homeSwipePancaked)

    @Test fun homeStaleUserPancakeStaysVetoed() {
        // v169: a userPancaked flag carried home
        // from an over-app swipe must NOT pancake
        // the home capsule.
        assertFalse(gate(homeProper = true,
            userPancaked = true))
    }

    @Test fun homeExplicitSwipePancakes() {
        // v198: the dedicated flag, armed only by
        // swipeOutToPancake while home-proper,
        // passes the gate.
        assertTrue(gate(homeProper = true,
            userPancaked = true,
            homeSwipePancaked = true))
        assertTrue(gate(homeProper = true,
            homeSwipePancaked = true))
    }

    @Test fun overAppBehaviourUnchanged() {
        // Over an app the classic inputs still
        // rule; the home flag alone does nothing
        // there.
        assertTrue(gate(homeProper = false,
            userPancaked = true))
        assertFalse(gate(homeProper = false,
            homeSwipePancaked = true))
        assertTrue(gate(homeProper = false,
            libraryOrSearch = true))
        assertFalse(gate(homeProper = false))
    }

    @Test fun homeSwipeStillYieldsToExpandedCallSummon() {
        assertFalse(gate(homeProper = true,
            homeSwipePancaked = true,
            expanded = true))
        assertFalse(gate(homeProper = true,
            homeSwipePancaked = true,
            callActive = true))
        assertFalse(gate(homeProper = true,
            homeSwipePancaked = true,
            summoned = true))
    }

    // ---- Item 3: open-to-cards candidates ----

    @Test fun dismissedPickSuppressesOnlyForNow() {
        val candidates = capsuleCardCandidates(
            appPickConfidence = 0.9,
            appPickDismissed = true,
            browsingVisits = 30,
            briefingEligible = false)
        assertFalse(candidates.any {
            it.type == CapsuleCardType.FOR_NOW })
        // The browsing card survives the
        // dismissal: the footer is NOT empty.
        assertEquals(
            listOf(CapsuleCardType.CONTINUE_BROWSING),
            capsuleCardPlan(candidates))
    }

    @Test fun allThreeTypesInRelevanceOrder() {
        val candidates = capsuleCardCandidates(
            appPickConfidence = 0.9,
            appPickDismissed = false,
            browsingVisits = 30,
            briefingEligible = true)
        // Browsing relevance saturates at 1.0
        // (30 visits), then For now 0.9, then the
        // briefing's fixed 0.85.
        assertEquals(listOf(
            CapsuleCardType.CONTINUE_BROWSING,
            CapsuleCardType.FOR_NOW,
            CapsuleCardType.MORNING_BRIEFING),
            capsuleCardPlan(candidates))
    }

    @Test fun zeroVisitBrowsingEarnsNoCard() {
        val candidates = capsuleCardCandidates(
            appPickConfidence = null,
            appPickDismissed = false,
            browsingVisits = 0,
            briefingEligible = false)
        assertEquals(emptyList<CapsuleCardType>(),
            capsuleCardPlan(candidates))
    }

    @Test fun noEvidenceNoCards() {
        val candidates = capsuleCardCandidates(
            appPickConfidence = null,
            appPickDismissed = false,
            browsingVisits = null,
            briefingEligible = false)
        assertTrue(candidates.isEmpty())
        assertEquals(emptyList<CapsuleCardType>(),
            capsuleCardPlan(candidates))
    }

    @Test fun dismissedPickWithBriefingKeepsBriefing() {
        val candidates = capsuleCardCandidates(
            appPickConfidence = 0.9,
            appPickDismissed = true,
            browsingVisits = null,
            briefingEligible = true)
        assertEquals(
            listOf(CapsuleCardType.MORNING_BRIEFING),
            capsuleCardPlan(candidates))
    }
}
