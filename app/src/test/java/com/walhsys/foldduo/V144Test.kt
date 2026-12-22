package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v144 window-geometry tests that survive v145
 *  (the v144 one-progress overlay axis itself was
 *  removed in v145 at Barney's instruction to copy
 *  the launcher capsule animation; its axis tests
 *  went with it). Window fixed during the morph,
 *  exactly one shrink on completion. */
class V144Test {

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

    @Test fun versionAndChangelog() {
        assertTrue(changelogEntries.any {
            it.code == 150 &&
                it.version == "0.144.0" })
    }
}
