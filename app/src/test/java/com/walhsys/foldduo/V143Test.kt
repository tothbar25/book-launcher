package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v143 (Barney video 22 Dec over Files, third
 *  failure): during extended->minimised in the
 *  overlay a minimised pill was already visible
 *  at the top while the expanded cards still
 *  showed below fading — duplicate pills/icons,
 *  double action. Root cause: the crossfade
 *  v126 reintroduced / v140 delayed co-drew
 *  incoming pill (final corner) + outgoing
 *  cards (shrinking clipped bounds still taller
 *  than the pill). Plus overlay-only second
 *  settle steps after the morph: container
 *  timer flip at 320ms, window shrink on the
 *  340ms hold timer, calibration re-moving Y on
 *  every return to a kind, and raiseAboveTaskbar
 *  drawing old+new windows in the same frame.
 *  Direct expanded->pancake also ran the inner
 *  morph and the pancake squash together.
 *  These tests pin the one-driver invariants. */
class V143Test {

    @Test fun noCrossfadeContentSwapsOnce() {
        assertFalse(CAPSULE_MORPH_CROSSFADE)
        assertTrue(CAPSULE_MORPH_CLIP)
        assertFalse(CAPSULE_BUBBLE_NESTED_SIZE_ANIM)
        // Retract: pill swaps in only at morph end,
        // cards opaque inside shrinking bounds.
        assertEquals(CAPSULE_MORPH_TWEEN_MS,
            capsuleMorphContentSwapDelayMs(true, false))
        // Expand: cards swap in at morph start,
        // revealed by growing clipped bounds (the
        // proven home path).
        assertEquals(0,
            capsuleMorphContentSwapDelayMs(false, true))
        // No state change: no swap, no replay.
        assertEquals(0,
            capsuleMorphContentSwapDelayMs(true, true))
        assertEquals(0,
            capsuleMorphContentSwapDelayMs(false, false))
    }

    @Test fun windowShrinksAtMorphEndNotOnTimer() {
        val t = 50_000L
        var s = capsuleWindowGeometryInitial(
            CapsuleWindowKind.Expanded)
        s = capsuleWindowGeometryStep(
            s, CapsuleWindowKind.Mini, t)
        // Held while the morph runs.
        assertEquals(CapsuleWindowKind.Expanded,
            s.applied)
        assertTrue(s.holdActive(t + 100))
        // Morph reports finished at 260ms: shrink
        // in that beat, well before the 340ms hold
        // timer would have fired as a second settle.
        s = capsuleWindowGeometryStep(
            s, CapsuleWindowKind.Mini,
            t + CAPSULE_MORPH_TWEEN_MS,
            morphSettled = true)
        assertEquals(CapsuleWindowKind.Mini, s.applied)
        assertTrue(s.settled)
        assertFalse(s.holdActive(
            t + CAPSULE_MORPH_TWEEN_MS))
        // Calibration may run once settled, and the
        // service keys it once per kind+surface, so
        // repeat retracts never move Y again.
        assertTrue(capsuleCalibrationAllowed(
            s, t + CAPSULE_MORPH_TWEEN_MS))
    }

    @Test fun sequencedSquashRearmsWindowHold() {
        val t = 80_000L
        // Swipe-out interrupts the retract morph:
        // visual flips to Pancake, hold armed, but
        // the squash waits for the morph (260ms).
        var s = capsuleWindowGeometryInitial(
            CapsuleWindowKind.Expanded)
        s = capsuleWindowGeometryStep(
            s, CapsuleWindowKind.Pancake, t)
        assertEquals(CapsuleWindowKind.Expanded,
            s.applied)
        // Squash actually starts at morph end:
        // hold re-arms from there, so the window
        // cannot shrink mid-squash (300ms).
        s = capsuleWindowGeometryStep(
            s, CapsuleWindowKind.Pancake,
            t + CAPSULE_MORPH_TWEEN_MS,
            extendHold = true)
        assertEquals(CapsuleWindowKind.Expanded,
            s.applied)
        assertTrue(s.holdActive(
            t + CAPSULE_MORPH_TWEEN_MS + 300))
        // After the re-armed hold, one shrink.
        s = capsuleWindowGeometryStep(
            s, CapsuleWindowKind.Pancake,
            t + CAPSULE_MORPH_TWEEN_MS +
                CAPSULE_WINDOW_HOLD_MS + 1)
        assertEquals(CapsuleWindowKind.Pancake,
            s.applied)
        assertTrue(s.settled)
    }

    @Test fun morphSettledNeverShrinksPancakeHold() {
        // Service only passes morphSettled for a
        // Mini visual; the pure step with the flag
        // unset keeps the pancake hold intact even
        // when a sequenced morph just ended.
        val t = 90_000L
        var s = capsuleWindowGeometryInitial(
            CapsuleWindowKind.Expanded)
        s = capsuleWindowGeometryStep(
            s, CapsuleWindowKind.Pancake, t)
        s = capsuleWindowGeometryStep(
            s, CapsuleWindowKind.Pancake, t + 260)
        assertEquals(CapsuleWindowKind.Expanded,
            s.applied)
        assertTrue(s.holdActive(t + 261))
    }

    @Test fun pancakeAlphasAndOrderUnchanged() {
        // Settled pancake/handle behaviour and the
        // canonical icon order are untouched.
        assertEquals(1f, capsulePancakeInAlpha(1f))
        assertEquals(0f, capsulePancakeOutAlpha(1f))
        assertEquals(0.5f, capsulePancakeScaleX(1f))
        assertEquals(-14f, PANCAKE_CENTRE_OFFSET_DP)
    }

    @Test fun versionAndChangelog() {
        assertEquals(149, CURRENT_VERSION_CODE)
        assertTrue(changelogEntries.any {
            it.code == 149 &&
                it.version == "0.143.0" })
    }
}
