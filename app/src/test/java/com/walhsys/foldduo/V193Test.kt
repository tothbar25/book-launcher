package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v193 (Step 2d; Barney 24 Dec spec): capsule
 *  multiple Intent card types + relevance gating.
 *  - the type registry: FOR_NOW and
 *    CONTINUE_BROWSING have real producers today;
 *    WALLET_MOMENT (Intent Wallet brick) is
 *    registered but producer-less and must NEVER
 *    render — no fake content. MORNING_BRIEFING
 *    was producer-less at v193; its producer
 *    landed in v194 (Step 2e) and V194Test pins
 *    the new registry state. WALLET_MOMENT's
 *    producer (PlaceCard) landed in v232; the
 *    v232 seal updated the two pins below to the
 *    new registry state, as v194's did,
 *  - gating: a candidate below its type's
 *    relevance floor is omitted ENTIRELY,
 *  - max one card per type (strongest wins),
 *  - ordering by relevance, registry order
 *    breaks ties,
 *  - browsing relevance comes from the Browser's
 *    real visit counts (0 visits = no evidence).
 *  Android-side wiring (CapsuleIntentCard plan
 *  dispatch, card bodies byte-identical) is
 *  pinned by the code structure + the morning
 *  device tests in HANDOVER.md. */
class V193Test {

    private fun cand(type: CapsuleCardType,
                     relevance: Double) =
        CapsuleCardCandidate(type, relevance)

    // ---- registry ----

    @Test fun registryProducersAreOnlyRealSources() {
        assertTrue(capsuleCardTypeHasProducer(
            CapsuleCardType.FOR_NOW))
        assertTrue(capsuleCardTypeHasProducer(
            CapsuleCardType.CONTINUE_BROWSING))
        // WALLET_MOMENT's producer (PlaceCard)
        // landed in v232 — it renders now, fed by
        // real place-card bindings only.
        // (MORNING_BRIEFING's producer landed in
        // v194 — see V194Test.)
        assertTrue(capsuleCardTypeHasProducer(
            CapsuleCardType.WALLET_MOMENT))
        assertTrue(capsuleCardTypeHasProducer(
            CapsuleCardType.MORNING_BRIEFING))
    }

    @Test fun thresholdsPinned() {
        // FOR_NOW mirrors the capsuleIntentRelevant
        // confidence floor (0.25).
        assertEquals(0.25, capsuleCardTypeThreshold(
            CapsuleCardType.FOR_NOW), 0.0)
        assertEquals(0.1, capsuleCardTypeThreshold(
            CapsuleCardType.CONTINUE_BROWSING), 0.0)
        assertEquals(0.5, capsuleCardTypeThreshold(
            CapsuleCardType.WALLET_MOMENT), 0.0)
        assertEquals(0.5, capsuleCardTypeThreshold(
            CapsuleCardType.MORNING_BRIEFING), 0.0)
    }

    // ---- gating ----

    @Test fun producerlessTypesNeverRender() {
        // v232 supersession (disclosed at the v232
        // seal): WALLET_MOMENT was the last
        // producer-less type; its PlaceCard
        // producer landed in v232, so a maximally
        // "relevant" WALLET_MOMENT candidate now
        // RENDERS — the assertion inverts, as
        // MORNING_BRIEFING's did in v194. All four
        // registered types have real producers;
        // the producer gate itself is unchanged.
        val plan = capsuleCardPlan(listOf(
            cand(CapsuleCardType.WALLET_MOMENT, 1.0)))
        assertEquals(
            listOf(CapsuleCardType.WALLET_MOMENT),
            plan)
    }

    @Test fun weakSignalsOmittedEntirely() {
        assertTrue(capsuleCardPlan(listOf(
            cand(CapsuleCardType.FOR_NOW, 0.24)))
            .isEmpty())
        assertTrue(capsuleCardPlan(listOf(
            cand(CapsuleCardType.CONTINUE_BROWSING,
                0.09))).isEmpty())
        // Exactly at the floor renders.
        assertEquals(listOf(CapsuleCardType.FOR_NOW),
            capsuleCardPlan(listOf(
                cand(CapsuleCardType.FOR_NOW, 0.25))))
        assertEquals(
            listOf(CapsuleCardType.CONTINUE_BROWSING),
            capsuleCardPlan(listOf(
                cand(CapsuleCardType.CONTINUE_BROWSING,
                    0.1))))
    }

    @Test fun emptyCandidatesEmptyPlan() {
        assertTrue(capsuleCardPlan(emptyList())
            .isEmpty())
    }

    // ---- one per type ----

    @Test fun atMostOneCardPerTypeStrongestWins() {
        val plan = capsuleCardPlan(listOf(
            cand(CapsuleCardType.FOR_NOW, 0.3),
            cand(CapsuleCardType.FOR_NOW, 0.9),
            cand(CapsuleCardType.CONTINUE_BROWSING,
                0.5)))
        // One FOR_NOW only, and it orders by the
        // STRONGEST candidate (0.9), so it leads.
        assertEquals(listOf(CapsuleCardType.FOR_NOW,
            CapsuleCardType.CONTINUE_BROWSING), plan)
    }

    // ---- ordering ----

    @Test fun orderedByRelevanceStrongestFirst() {
        assertEquals(listOf(
            CapsuleCardType.CONTINUE_BROWSING,
            CapsuleCardType.FOR_NOW),
            capsuleCardPlan(listOf(
                cand(CapsuleCardType.FOR_NOW, 0.3),
                cand(CapsuleCardType.CONTINUE_BROWSING,
                    0.8))))
        assertEquals(listOf(CapsuleCardType.FOR_NOW,
            CapsuleCardType.CONTINUE_BROWSING),
            capsuleCardPlan(listOf(
                cand(CapsuleCardType.FOR_NOW, 0.8),
                cand(CapsuleCardType.CONTINUE_BROWSING,
                    0.3))))
    }

    @Test fun tiesBreakByRegistryOrder() {
        assertEquals(listOf(CapsuleCardType.FOR_NOW,
            CapsuleCardType.CONTINUE_BROWSING),
            capsuleCardPlan(listOf(
                cand(CapsuleCardType.CONTINUE_BROWSING,
                    0.5),
                cand(CapsuleCardType.FOR_NOW, 0.5))))
    }

    // ---- browsing relevance from real visits ----

    @Test fun browsingRelevanceFromVisits() {
        assertEquals(0.0,
            capsuleBrowsingRelevance(0), 0.0)
        assertEquals(0.5,
            capsuleBrowsingRelevance(5), 0.0)
        assertEquals(1.0,
            capsuleBrowsingRelevance(10), 0.0)
        // Saturates; never above 1.
        assertEquals(1.0,
            capsuleBrowsingRelevance(250), 0.0)
        // Defensive: negative counts are no evidence.
        assertEquals(0.0,
            capsuleBrowsingRelevance(-3), 0.0)
        // The gate consequence: a zero-visit record
        // earns NO card (below the 0.1 floor), one
        // real visit does.
        assertTrue(capsuleCardPlan(listOf(cand(
            CapsuleCardType.CONTINUE_BROWSING,
            capsuleBrowsingRelevance(0)))).isEmpty())
        assertEquals(
            listOf(CapsuleCardType.CONTINUE_BROWSING),
            capsuleCardPlan(listOf(cand(
                CapsuleCardType.CONTINUE_BROWSING,
                capsuleBrowsingRelevance(1)))))
    }
}
