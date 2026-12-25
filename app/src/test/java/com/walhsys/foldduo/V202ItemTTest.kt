package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v202 Item T — tap routing (Barney 14:51:
 *  with ONLY For now content and NO
 *  notifications, tapping the minimised
 *  capsule opened the suggested APP instead
 *  of expanding to the For now cards).
 *  Root cause, from code: the intent-only
 *  minimised pill renders AppIcon for the
 *  pick, and AppIcon's drag-managed tap
 *  detector consumed the tap and launched —
 *  the pill surface's expand clickable never
 *  saw it. With notifications present the
 *  SharedMiniBubble path (tapMinimised)
 *  expanded correctly, which is why v198
 *  Item 3's expansion appeared to require a
 *  notification. Pins: the routing rule for
 *  the three content mixes (For-now-only,
 *  notification-only, mixed) over the REAL
 *  candidate builder; the AppIcon override
 *  wiring (one activation decision, honoured
 *  by every tap path); and the pill passing
 *  the expand override. Pure + source scans. */
class V202ItemTTest {

    private fun mainSource(): String {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        return java.io.File(dir,
            "MainActivity.kt").readText()
    }

    // ---- the routing rule, three mixes ----

    @Test fun forNowOnlyTapExpands() {
        // The reported case: a For now app pick,
        // no browsing, no briefing, and NO
        // notifications at all.
        val candidates = capsuleCardCandidates(
            appPickConfidence = 0.9,
            appPickDismissed = false,
            browsingVisits = null,
            briefingEligible = false)
        assertEquals(1, candidates.size)
        assertTrue(capsuleMiniTapExpands(
            hasEvents = false,
            intentCandidateCount = candidates.size))
        // Same for a browsing-only pick (the
        // sparkle pill) and an eligible
        // briefing.
        val browsing = capsuleCardCandidates(
            appPickConfidence = null,
            appPickDismissed = false,
            browsingVisits = 12,
            briefingEligible = false)
        assertTrue(capsuleMiniTapExpands(
            hasEvents = false,
            intentCandidateCount = browsing.size))
        val briefing = capsuleCardCandidates(
            appPickConfidence = null,
            appPickDismissed = false,
            browsingVisits = null,
            briefingEligible = true)
        assertTrue(capsuleMiniTapExpands(
            hasEvents = false,
            intentCandidateCount = briefing.size))
    }

    @Test fun notificationOnlyTapExpands() {
        // No intent content at all: the tap
        // selects the tapped event's card, as
        // it always has.
        assertTrue(capsuleMiniTapExpands(
            hasEvents = true,
            intentCandidateCount = 0))
    }

    @Test fun mixedTapExpands() {
        val candidates = capsuleCardCandidates(
            appPickConfidence = 0.9,
            appPickDismissed = false,
            browsingVisits = 12,
            briefingEligible = false)
        assertEquals(2, candidates.size)
        assertTrue(capsuleMiniTapExpands(
            hasEvents = true,
            intentCandidateCount = candidates.size))
    }

    @Test fun nothingToShowNeverExpands() {
        // No events and every candidate gone
        // (pick dismissed): the capsule is not
        // shown in this state at all — the rule
        // must not invent an expansion.
        val candidates = capsuleCardCandidates(
            appPickConfidence = 0.9,
            appPickDismissed = true,
            browsingVisits = null,
            briefingEligible = false)
        assertTrue(candidates.isEmpty())
        assertFalse(capsuleMiniTapExpands(
            hasEvents = false,
            intentCandidateCount = candidates.size))
    }

    // ---- the wiring ----

    @Test fun appIconTapRoutesThroughOneActivation() {
        val main = mainSource()
        // The override exists and defaults off.
        assertTrue(main.contains(
            "onTapOverride: (() -> Unit)? = null"))
        // One activation decision inside AppIcon.
        assertTrue(main.contains(
            "fun activateIcon()"))
        // launchFromIcon survives only as its
        // definition and the activation's
        // fallback — no tap path may call it
        // directly any more (the drag-managed
        // detector calling it directly WAS the
        // bug: it bypassed the pill's expand).
        assertEquals(2, main.split(
            "launchFromIcon()").size - 1)
    }

    @Test fun intentMiniPillOverridesTheIconTap() {
        val main = mainSource()
        val start = main.indexOf(
            "private fun CapsuleIntentMiniPill")
        assertTrue(start >= 0)
        val pill = main.substring(start,
            minOf(start + 6000, main.length))
        // The pill's AppIcon expands instead of
        // launching; the pill body's own
        // clickable expands too — both routes
        // land on the same expansion.
        assertTrue(pill.contains(
            "onTapOverride = {"))
        assertTrue(pill.contains(
            ".expandIntentCapsule()"))
        assertTrue(pill.contains(
            "IslandState.expandIntentCapsule() }"))
    }
}
