package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v188 (capsule motion audit §7.5 + §7.1):
 *  exactly one settle source owns each segment,
 *  and a non-owner report is a full no-op — the
 *  pre-v188 dual acceptance for Minimised/
 *  Expanded ran the settle side effects twice
 *  (duplicated retraction). Growth applies in
 *  the flip beat (no gate, no settle needed). */
class V188Test {
    @Test fun settleOwnershipMatrix() {
        assertTrue(capsuleSettleAccepted(
            CapsuleMotionState.Pancake,
            CapsuleSettleSource.Squash))
        assertFalse(capsuleSettleAccepted(
            CapsuleMotionState.Pancake,
            CapsuleSettleSource.Morph))
        assertTrue(capsuleSettleAccepted(
            CapsuleMotionState.Minimised,
            CapsuleSettleSource.Morph))
        assertFalse(capsuleSettleAccepted(
            CapsuleMotionState.Minimised,
            CapsuleSettleSource.Squash))
        assertTrue(capsuleSettleAccepted(
            CapsuleMotionState.Expanded,
            CapsuleSettleSource.Squash))
        assertFalse(capsuleSettleAccepted(
            CapsuleMotionState.Expanded,
            CapsuleSettleSource.Morph))
        assertFalse(capsuleSettleAccepted(
            CapsuleMotionState.Hidden,
            CapsuleSettleSource.Morph))
        assertFalse(capsuleSettleAccepted(
            CapsuleMotionState.Hidden,
            CapsuleSettleSource.Squash))
    }

    @Test fun retractSettlesOnceOnMorphOnly() {
        val m = CapsuleMotionMachine(
            CapsuleMotionState.Expanded)
        assertTrue(m.goTo(
            CapsuleMotionState.Minimised))
        assertTrue(m.transitioning)
        // Squash reporter does not own this
        // segment: full no-op, shrink still held.
        assertFalse(m.settle(
            CapsuleSettleSource.Squash))
        assertEquals(CapsuleMotionState.Expanded,
            m.applied)
        assertTrue(m.transitioning)
        // Morph owns it: shrink applies once.
        assertTrue(m.settle(
            CapsuleSettleSource.Morph))
        assertEquals(CapsuleMotionState.Minimised,
            m.applied)
        assertFalse(m.transitioning)
        // A second report changes nothing.
        assertFalse(m.settle(
            CapsuleSettleSource.Morph))
    }

    @Test fun pancakeSettlesOnSquashOnly() {
        val m = CapsuleMotionMachine(
            CapsuleMotionState.Minimised)
        assertTrue(m.goTo(
            CapsuleMotionState.Pancake))
        assertFalse(m.settle(
            CapsuleSettleSource.Morph))
        assertEquals(CapsuleMotionState.Minimised,
            m.applied)
        assertTrue(m.settle(
            CapsuleSettleSource.Squash))
        assertEquals(CapsuleMotionState.Pancake,
            m.applied)
    }

    @Test fun growthAppliesInTheFlipBeat() {
        val m = CapsuleMotionMachine(
            CapsuleMotionState.Minimised)
        assertTrue(m.goTo(
            CapsuleMotionState.Expanded))
        // No gate, no settle: geometry is already
        // the target in the same beat as goTo.
        assertFalse(m.transitioning)
        assertEquals(CapsuleMotionState.Expanded,
            m.applied)
        assertFalse(m.settle(
            CapsuleSettleSource.Squash))
    }

    @Test fun sameStateGoToCannotDoublePlay() {
        val m = CapsuleMotionMachine(
            CapsuleMotionState.Minimised)
        val epochBefore = m.epoch
        assertFalse(m.goTo(
            CapsuleMotionState.Minimised))
        assertEquals(epochBefore, m.epoch)
    }

    @Test fun versionIs194() {
        assertTrue(CURRENT_VERSION_CODE >= 194)
    }
}
