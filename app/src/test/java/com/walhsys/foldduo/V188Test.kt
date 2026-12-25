package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v188 (capsule motion audit §7.5 + §7.1):
 *  exactly one settle source owns each segment,
 *  and a non-owner report is a full no-op — the
 *  pre-v188 dual acceptance for Minimised/
 *  Expanded ran the settle side effects twice
 *  (duplicated retraction). Growth applies in
 *  the flip beat (no gate, no settle needed).
 *  v205 (Step 3): RE-POINTED at the window
 *  applier + the kind ownership table — the
 *  machine these cases drove is deleted, and
 *  the rule they pin is the applier's now.
 *  One honest difference: the Expanded -> Mini
 *  segment additionally waits for the landing
 *  (the v203 gate, inside the applier), so
 *  its settle completes only when the
 *  presented frame arrives. */
class V188Test {
    private fun key(kind: CapsuleWindowKind):
            CapsuleGeometryKey =
        CapsuleGeometryKey(kind,
            kind == CapsuleWindowKind.Expanded,
            false, 92f, 100, 400, 800, false, false)

    @Test fun settleOwnershipMatrix() {
        assertTrue(capsuleSettleAcceptedForKind(
            CapsuleWindowKind.Pancake,
            CapsuleSettleSource.Squash))
        assertFalse(capsuleSettleAcceptedForKind(
            CapsuleWindowKind.Pancake,
            CapsuleSettleSource.Morph))
        assertTrue(capsuleSettleAcceptedForKind(
            CapsuleWindowKind.Mini,
            CapsuleSettleSource.Morph))
        assertFalse(capsuleSettleAcceptedForKind(
            CapsuleWindowKind.Mini,
            CapsuleSettleSource.Squash))
        assertTrue(capsuleSettleAcceptedForKind(
            CapsuleWindowKind.Expanded,
            CapsuleSettleSource.Squash))
        assertFalse(capsuleSettleAcceptedForKind(
            CapsuleWindowKind.Expanded,
            CapsuleSettleSource.Morph))
        assertFalse(capsuleSettleAcceptedForKind(
            CapsuleWindowKind.Hidden,
            CapsuleSettleSource.Morph))
        assertFalse(capsuleSettleAcceptedForKind(
            CapsuleWindowKind.Hidden,
            CapsuleSettleSource.Squash))
    }

    @Test fun retractSettlesOnceOnMorphOnly() {
        val a = CapsuleWindowApplier()
        a.onTarget(key(CapsuleWindowKind.Expanded),
            "refresh")
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        assertTrue(a.transitioning)
        // Squash reporter does not own this
        // segment: full no-op, shrink still held.
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Squash))
        assertEquals(CapsuleWindowKind.Expanded,
            a.applied)
        assertTrue(a.transitioning)
        // Morph owns it — but the applier also
        // holds it for the landing (v203 gate):
        // the settle alone does not shrink yet.
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Morph))
        assertEquals(CapsuleWindowKind.Expanded,
            a.applied)
        // The presented frame completes it:
        // the shrink applies exactly once.
        assertNotNull(a.onLandingFramePresented())
        assertEquals(CapsuleWindowKind.Mini,
            a.applied)
        assertFalse(a.transitioning)
        // A second report changes nothing.
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Morph))
    }

    @Test fun pancakeSettlesOnSquashOnly() {
        val a = CapsuleWindowApplier()
        a.onTarget(key(CapsuleWindowKind.Mini),
            "refresh")
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Pancake), "refresh"))
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Morph))
        assertEquals(CapsuleWindowKind.Mini,
            a.applied)
        assertNotNull(a.onDriverSettled(
            CapsuleSettleSource.Squash))
        assertEquals(CapsuleWindowKind.Pancake,
            a.applied)
    }

    @Test fun growthAppliesInTheFlipBeat() {
        val a = CapsuleWindowApplier()
        a.onTarget(key(CapsuleWindowKind.Mini),
            "refresh")
        // No gate, no settle: the command is
        // issued in the same beat as the target.
        assertNotNull(a.onTarget(key(
            CapsuleWindowKind.Expanded), "refresh"))
        assertFalse(a.transitioning)
        assertEquals(CapsuleWindowKind.Expanded,
            a.applied)
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Squash))
    }

    @Test fun sameTargetCannotDoublePlay() {
        val a = CapsuleWindowApplier()
        assertNotNull(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        // Same latch again: no second command.
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        assertEquals(CapsuleWindowKind.Mini,
            a.applied)
    }

    @Test fun versionIs194() {
        assertTrue(CURRENT_VERSION_CODE >= 194)
    }
}
