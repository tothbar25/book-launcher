package com.walhsys.foldduo
import android.view.WindowManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class V183Test {
    @Test fun solidTouchableKept() {
        for (replying in listOf(false, true)) {
            val f = capsuleVisualWindowFlags(replying)
            assertEquals(0, f and WindowManager
                .LayoutParams.FLAG_NOT_TOUCHABLE)
        }
    }
    @Test fun latchedEdgePinsEveryWidth() {
        // Gravity placed pancake at x=972 w=108
        // on a 1080 display: edge = 1080.
        val edge = capsuleLatchedDockEdgePx(
            972, 108, false)
        assertEquals(1080, edge)
        for (w in listOf(108, 276, 540, 1077))
            assertEquals(edge,
                capsuleExplicitXPx(edge, w, false) + w)
        val leftEdge = capsuleLatchedDockEdgePx(
            0, 108, true)
        assertEquals(0, leftEdge)
        for (w in listOf(108, 276, 540))
            assertEquals(0,
                capsuleExplicitXPx(leftEdge, w, true))
    }
    @Test fun growthGateNeverHidesOverlay() {
        assertFalse(capsuleGrowthGateApplies(0))
        assertTrue(capsuleGrowthGateApplies(1))
        assertTrue(capsuleGrowthGateApplies(2))
    }
    @Test fun versionIs189() {
        assertTrue(CURRENT_VERSION_CODE >= 189)
    }
}
