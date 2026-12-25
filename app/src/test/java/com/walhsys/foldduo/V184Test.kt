package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class V184Test {
    @Test fun retractSwapDelayApplied() {
        val delay = capsuleMorphContentSwapDelayMs(true, false)
        assertEquals(CAPSULE_MORPH_TWEEN_MS, delay)
        // Incoming pill un-drawn, outgoing cards
        // fully drawn, for the whole delay.
        assertEquals(0f,
            capsuleMorphIncomingInitialScale(delay), 0f)
        assertEquals(1f,
            capsuleMorphOutgoingTargetScale(delay), 0f)
    }
    @Test fun expandSwapsAtStart() {
        val delay = capsuleMorphContentSwapDelayMs(false, true)
        assertEquals(0, delay)
        assertEquals(1f,
            capsuleMorphIncomingInitialScale(delay), 0f)
        assertEquals(0f,
            capsuleMorphOutgoingTargetScale(delay), 0f)
    }
    // v189: measuredHeightSettledOnly removed
    // with capsuleMeasuredHeightApplies — the
    // measured-height loop it gated is deleted.
    @Test fun versionAtLeast190() {
        org.junit.Assert.assertTrue(
            CURRENT_VERSION_CODE >= 190)
    }
}
