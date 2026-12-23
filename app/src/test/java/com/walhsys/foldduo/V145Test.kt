package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v145 (Barney video 22 Dec 21:00 + explicit
 *  instruction "Just copy from the launcher's
 *  capsule animation those are good"):
 *  1) Capsule double-played retracts over other
 *     apps. The v144 one-progress overlay axis
 *     (own geometry/swap/appear invention,
 *     SideIsland drivers switched off via
 *     overlayProgress) is removed; overlay hosts
 *     the identical home stack —
 *     CapsulePancakeTransition + SideIsland —
 *     same drivers/state. These tests pin the
 *     shared arming/sequencing helpers.
 *  2) Rotating with the taskbar out misplaced/
 *     duplicated dock, search and handle (ghost
 *     rail; bottom dock overlaying the list on
 *     rotate-back). Root cause: explicit-pixel
 *     shown/rail windows never rebuilt on
 *     rotation, rail key without surface bounds,
 *     trigger resized in place (frame-animated
 *     ghost), Library activity recreated (slide
 *     replay). Geometry keys now include surface
 *     bounds and rebuild fresh, one copy, slide
 *     settled. */
class V145Test {

    @Test fun appearArmingSharedHomeVsOverlay() {
        // Home: appear unless pancaked.
        assertTrue(capsuleAppearAnimated(
            homeSurface = true, pancaked = false,
            overlayAppear = false,
            suppressAppear = false))
        assertFalse(capsuleAppearAnimated(
            homeSurface = true, pancaked = true,
            overlayAppear = true,
            suppressAppear = false))
        // Overlay: only a genuine new pop-up —
        // never crossing, raise, refresh, rotation
        // (suppressAppear) and never into pancake.
        assertTrue(capsuleAppearAnimated(
            homeSurface = false, pancaked = false,
            overlayAppear = true,
            suppressAppear = false))
        assertFalse(capsuleAppearAnimated(
            homeSurface = false, pancaked = false,
            overlayAppear = true,
            suppressAppear = true))
        assertFalse(capsuleAppearAnimated(
            homeSurface = false, pancaked = false,
            overlayAppear = false,
            suppressAppear = false))
        assertFalse(capsuleAppearAnimated(
            homeSurface = false, pancaked = true,
            overlayAppear = true,
            suppressAppear = false))
    }

    @Test fun squashRearmsWindowHoldFromRealStart() {
        val t = 300_000L
        var s = capsuleWindowGeometryInitial(
            CapsuleWindowKind.Expanded)
        s = capsuleWindowGeometryStep(
            s, CapsuleWindowKind.Pancake, t,
            holdMs = 760L)
        assertEquals(CapsuleWindowKind.Expanded,
            s.applied)
        // Morph ran long; squash starts at t+700 —
        // hold extends to cover the 300ms squash.
        val r = capsuleWindowGeometryRearmHold(
            s, t + 700)
        assertTrue(r.holdActive(t + 900))
        assertEquals(CapsuleWindowKind.Expanded,
            r.applied)
        // Squash completes: exactly one shrink.
        val done = capsuleWindowGeometryStep(
            r, CapsuleWindowKind.Pancake, t + 1000,
            holdMs = 760L, morphSettled = true)
        assertEquals(CapsuleWindowKind.Pancake,
            done.applied)
        assertTrue(done.settled)
        // Settled geometry untouched by rearm.
        assertEquals(done,
            capsuleWindowGeometryRearmHold(
                done, t + 2000))
        // Refresh/raise/rotation with same visual
        // never replays or re-shrinks.
        assertEquals(done, capsuleWindowGeometryStep(
            done, CapsuleWindowKind.Pancake,
            t + 5000, holdMs = 760L))
    }

    @Test fun morphSettledShrinksExpandedToMiniOnce() {
        val t = 400_000L
        var s = capsuleWindowGeometryInitial(
            CapsuleWindowKind.Expanded)
        s = capsuleWindowGeometryStep(
            s, CapsuleWindowKind.Mini, t, holdMs = 760L)
        assertTrue(s.holdActive(t + 260))
        s = capsuleWindowGeometryStep(
            s, CapsuleWindowKind.Mini, t + 260,
            holdMs = 760L, morphSettled = true)
        assertEquals(CapsuleWindowKind.Mini, s.applied)
        assertTrue(s.settled)
        // Calibration only once settled.
        assertTrue(capsuleCalibrationAllowed(s, t + 260))
    }

    @Test fun rotationChangesEveryTaskbarGeometryKey() {
        // Inner portrait (bottom dock) -> landscape
        // (side dock): full, rail and trigger keys
        // all change, so all windows rebuild fresh.
        val fullP = taskbarShownGeometryKey(
            railOnly = false, dockPos = "bottom",
            fullWPx = 2208, fullHPx = 1840, bandDp = 134)
        val fullL = taskbarShownGeometryKey(
            railOnly = false, dockPos = "right",
            fullWPx = 1840, fullHPx = 2208, bandDp = 134)
        assertNotEquals(fullP, fullL)
        // Same dock side, rotation only (slab side
        // dock): bounds swap still changes the key —
        // the v144 rail kept stale full height here.
        val railP = taskbarShownGeometryKey(
            railOnly = true, dockPos = "right",
            fullWPx = 1080, fullHPx = 2400, bandDp = 134)
        val railL = taskbarShownGeometryKey(
            railOnly = true, dockPos = "right",
            fullWPx = 2400, fullHPx = 1080, bandDp = 134)
        assertNotEquals(railP, railL)
        // Bottom band change (nav mode) rebuilds.
        assertNotEquals(fullP, taskbarShownGeometryKey(
            railOnly = false, dockPos = "bottom",
            fullWPx = 2208, fullHPx = 1840, bandDp = 158))
        // Trigger: edge flip and bounds swap.
        val trigP = taskbarTriggerGeometryKey(
            "bottom", "medium", 2208, 1840)
        val trigL = taskbarTriggerGeometryKey(
            "right", "medium", 1840, 2208)
        assertNotEquals(trigP, trigL)
        assertNotEquals(trigL, taskbarTriggerGeometryKey(
            "right", "medium", 2208, 1840))
        // No change -> same key -> no rebuild, no
        // replay on refresh.
        assertEquals(fullP, taskbarShownGeometryKey(
            railOnly = false, dockPos = "bottom",
            fullWPx = 2208, fullHPx = 1840, bandDp = 134))
        assertEquals(trigP, taskbarTriggerGeometryKey(
            "bottom", "medium", 2208, 1840))
    }

    @Test fun rotationRebuildSlideSettlesAtRest() {
        assertEquals(0f, taskbarSlideInitialOnRebuild(
            shown = true, libraryOpen = false))
        assertEquals(0f, taskbarSlideInitialOnRebuild(
            shown = true, libraryOpen = true))
        assertEquals(1f, taskbarSlideInitialOnRebuild(
            shown = false, libraryOpen = false))
        // Fresh summon still slides from the edge.
        assertEquals(1f, taskbarSlideInitial(
            shown = false, libraryOpen = false,
            railWindow = false))
        assertEquals(0f, taskbarSlideInitial(
            shown = true, libraryOpen = false,
            railWindow = false))
    }

    @Test fun expandedMaxHeightNeverSquashesCards() {
        // Portrait inner: room for both bubbles at
        // full natural height; the shared column
        // scrolls only past this cap.
        assertTrue(capsuleExpandedMaxHeightDp(
            "bottom", 900) > 600f)
        assertTrue(capsuleExpandedMaxHeightDp(
            "right", 900) > 700f)
        // Short landscape: cap floors at 160dp and
        // the column scrolls instead of squeezing
        // the second card to a strip.
        assertEquals(160f, capsuleExpandedMaxHeightDp(
            "bottom", 300))
    }

    @Test fun capsuleIntentEligibilityAndThreshold() {
        assertTrue(capsuleIntentEligible(
            "Media", locked = false, hidden = false,
            inCapsule = false))
        // Sensitive / locked / hidden / already in
        // capsule as a notification: never suggested.
        assertFalse(capsuleIntentEligible(
            "Finance", false, false, false))
        assertFalse(capsuleIntentEligible(
            "Health", false, false, false))
        assertFalse(capsuleIntentEligible(
            "Media", locked = true, hidden = false,
            inCapsule = false))
        assertFalse(capsuleIntentEligible(
            "Media", locked = false, hidden = true,
            inCapsule = false))
        assertFalse(capsuleIntentEligible(
            "Media", locked = false, hidden = false,
            inCapsule = true))
        // Real evidence only, no still-learning spam.
        assertTrue(capsuleIntentRelevant(IntentRanking(
            "a.b", 10.0, 0.5, IntentReason.TIME,
            evidence = 3.0)))
        assertFalse(capsuleIntentRelevant(IntentRanking(
            "a.b", 10.0, 0.9, IntentReason.NEW,
            evidence = 9.0)))
        assertFalse(capsuleIntentRelevant(IntentRanking(
            "a.b", 10.0, 0.2, IntentReason.TIME,
            evidence = 1.0)))
    }

    @Test fun versionAndChangelog() {
        // Version-agnostic after v145 (exact pins
        // can never pass after a bump).
        assertTrue(CURRENT_VERSION_CODE >= 151)
        assertTrue(changelogEntries.any {
            it.code == 151 &&
                it.version == "0.145.0" })
    }
}
