package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v144 (Barney video 22 Dec, fourth failure):
 *  extended cards retract, then the minimised
 *  pill animates again separately. Root cause:
 *  two sequenced drivers in the overlay —
 *  SideIsland's AnimatedContent/SizeTransform
 *  morph, then CapsulePancakeTransition's squash
 *  Animatable — with the pop-up deadline already
 *  expired, so the pill landed and immediately
 *  animated again. Clean rework: ONE progress
 *  Animatable on one axis (0 expanded, 1 mini,
 *  2 pancake) drives container size, radius,
 *  alpha, swap thresholds, squash and
 *  translation; window fixed during the morph,
 *  exactly one shrink on completion. These
 *  tests pin the one-driver geometry. */
class V144Test {

    private val ends = CapsuleOverlayEndpoints(
        expandedWidthDp = 380f,
        expandedHeightDp = 258f,
        miniWidthDp = 92f)

    @Test fun oneAxisTargets() {
        assertEquals(0f, capsuleOverlayProgressTarget(
            pancaked = false, expanded = true))
        assertEquals(1f, capsuleOverlayProgressTarget(
            pancaked = false, expanded = false))
        assertEquals(2f, capsuleOverlayProgressTarget(
            pancaked = true, expanded = false))
        // Swipe-out flips mode in the same beat;
        // pancake wins, one tween to the handle.
        assertEquals(2f, capsuleOverlayProgressTarget(
            pancaked = true, expanded = true))
    }

    @Test fun exactlyOneContentAtAnyProgress() {
        var p = 0f
        while (p <= 2f) {
            val c = capsuleOverlayContentAt(p)
            assertTrue(c.name, when {
                p < 0.5f ->
                    c == CapsuleOverlayContent.Expanded
                p < 1.5f ->
                    c == CapsuleOverlayContent.Minimised
                else ->
                    c == CapsuleOverlayContent.Pancake })
            p += 0.01f
        }
        // Swaps only at the two midpoints.
        assertEquals(CapsuleOverlayContent.Expanded,
            capsuleOverlayContentAt(0.49f))
        assertEquals(CapsuleOverlayContent.Minimised,
            capsuleOverlayContentAt(0.5f))
        assertEquals(CapsuleOverlayContent.Minimised,
            capsuleOverlayContentAt(1.49f))
        assertEquals(CapsuleOverlayContent.Pancake,
            capsuleOverlayContentAt(1.5f))
    }

    @Test fun settledGeometryExact() {
        val e = capsuleOverlayGeometryAt(0f, ends)
        assertEquals(380f, e.widthDp)
        assertEquals(258f, e.heightDp)
        assertEquals(24f, e.cornerRadiusDp)
        assertEquals(1f, e.contentAlpha)
        assertEquals(1f, e.scaleX)
        assertEquals(0f, e.translationYDp)
        val m = capsuleOverlayGeometryAt(1f, ends)
        assertEquals(92f, m.widthDp)
        assertEquals(44f, m.heightDp)
        assertEquals(22f, m.cornerRadiusDp)
        assertEquals(1f, m.contentAlpha)
        assertEquals(1f, m.scaleX)
        assertEquals(0f, m.translationYDp)
        val k = capsuleOverlayGeometryAt(2f, ends)
        assertEquals(36f, k.widthDp)
        assertEquals(PANCAKE_TAP_HEIGHT_DP, k.heightDp)
        assertEquals(8f, k.cornerRadiusDp)
        assertEquals(1f, k.contentAlpha)
        assertEquals(1f, k.scaleX)
        assertEquals(PANCAKE_CENTRE_OFFSET_DP,
            k.translationYDp)
    }

    @Test fun geometryMonotonicNoBlobNoVanish() {
        var prev = capsuleOverlayGeometryAt(0f, ends)
        var p = 0.01f
        while (p <= 2f) {
            val g = capsuleOverlayGeometryAt(p, ends)
            // Container only ever shrinks towards
            // the pancake (reverse expands it back
            // along the same curve).
            assertTrue(g.widthDp <= prev.widthDp + 0.001f)
            assertTrue(g.cornerRadiusDp <=
                prev.cornerRadiusDp + 0.001f)
            // Never invisible, never a blob: alpha
            // floor at the swap thresholds, squash
            // floor at the handle swap.
            assertTrue(g.contentAlpha >= 0.6f)
            assertTrue(g.scaleX >= 0.6f)
            assertTrue(g.widthDp >= 36f)
            prev = g
            p += 0.01f
        }
        // Alpha dips exactly at the swaps only.
        assertEquals(0.6f, capsuleOverlayGeometryAt(
            0.5f, ends).contentAlpha)
        assertEquals(0.6f, capsuleOverlayGeometryAt(
            1.5f, ends).contentAlpha)
    }

    @Test fun oneTweenDurationsAndReverse() {
        assertEquals(300,
            capsuleOverlayMorphDurationMs(0f, 1f))
        assertEquals(300,
            capsuleOverlayMorphDurationMs(1f, 2f))
        // Expanded->pancake: ONE 600ms tween
        // through minimised geometry, no dwell.
        assertEquals(600,
            capsuleOverlayMorphDurationMs(0f, 2f))
        assertEquals(600,
            capsuleOverlayMorphDurationMs(2f, 0f))
        // Interrupt/reverse from current value is
        // proportional, never a restart.
        assertEquals(150,
            capsuleOverlayMorphDurationMs(1.5f, 1f))
        assertEquals(75,
            capsuleOverlayMorphDurationMs(0.75f, 1f))
    }

    @Test fun windowFixedThenOneShrinkOnCompletion() {
        val t = 200_000L
        var s = capsuleWindowGeometryInitial(
            CapsuleWindowKind.Expanded)
        // Retract straight to pancake: window held
        // at expanded for the whole single tween.
        s = capsuleWindowGeometryStep(
            s, CapsuleWindowKind.Pancake, t,
            holdMs = 760L)
        assertEquals(CapsuleWindowKind.Expanded,
            s.applied)
        assertTrue(s.holdActive(t + 600))
        // Progress completes at 600ms: exactly one
        // shrink, to the pancake window.
        s = capsuleWindowGeometryStep(
            s, CapsuleWindowKind.Pancake, t + 600,
            holdMs = 760L, morphSettled = true)
        assertEquals(CapsuleWindowKind.Pancake,
            s.applied)
        assertTrue(s.settled)
        // Later refreshes change nothing.
        val s2 = capsuleWindowGeometryStep(
            s, CapsuleWindowKind.Pancake, t + 5000,
            holdMs = 760L)
        assertEquals(s, s2)
        // Same for expanded->mini.
        var m = capsuleWindowGeometryInitial(
            CapsuleWindowKind.Expanded)
        m = capsuleWindowGeometryStep(
            m, CapsuleWindowKind.Mini, t, holdMs = 760L)
        assertEquals(CapsuleWindowKind.Expanded,
            m.applied)
        m = capsuleWindowGeometryStep(
            m, CapsuleWindowKind.Mini, t + 300,
            holdMs = 760L, morphSettled = true)
        assertEquals(CapsuleWindowKind.Mini, m.applied)
        assertTrue(m.settled)
    }

    @Test fun expandedHeightEstimate() {
        assertEquals(124f,
            capsuleExpandedHeightEstimateDp(1))
        assertEquals(124f * 2 + CAPSULE_BUBBLE_GAP_DP,
            capsuleExpandedHeightEstimateDp(2))
        assertEquals(124f,
            capsuleExpandedHeightEstimateDp(0))
    }

    @Test fun versionAndChangelog() {
        assertEquals(150, CURRENT_VERSION_CODE)
        assertTrue(changelogEntries.any {
            it.code == 150 &&
                it.version == "0.144.0" })
    }
}
