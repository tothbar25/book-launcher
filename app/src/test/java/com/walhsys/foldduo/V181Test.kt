package com.walhsys.foldduo
import android.view.WindowManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class V181Test {
    @Test fun solidTouchableKept() {
        for (replying in listOf(false, true)) {
            val f = capsuleVisualWindowFlags(replying)
            assertEquals(0, f and WindowManager
                .LayoutParams.FLAG_NOT_TOUCHABLE)
        }
    }
    @Test fun dockEdgePinnedEveryWidth() {
        val display = 1080
        for (px in listOf(108, 276, 540, 1077)) {
            assertEquals(display,
                capsuleWindowXPx(false, display, px) + px)
            assertEquals(0,
                capsuleWindowXPx(true, display, px))
        }
    }
    @Test fun fixedRootWidthIndependentOfWindow() {
        assertEquals(CAPSULE_EXPANDED_CONTAINER_WIDTH_DP,
            capsuleFixedRootWidthDp(800f), 0.001f)
        assertEquals(320f,
            capsuleFixedRootWidthDp(320f), 0.001f)
    }
    @Test fun growthFlipWaitsForLayout() {
        assertFalse(capsuleGrowthFlipReady(
            276, 222, 1077, 900))
        assertTrue(capsuleGrowthFlipReady(
            1077, 900, 1077, 900))
        assertTrue(capsuleGrowthFlipReady(
            1200, 1000, 1077, 900))
    }
    @Test fun versionIs187() {
        assertTrue(CURRENT_VERSION_CODE >= 187)
    }
}
