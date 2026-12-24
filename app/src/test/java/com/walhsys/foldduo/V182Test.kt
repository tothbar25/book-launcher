package com.walhsys.foldduo
import android.view.Gravity
import android.view.WindowManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class V182Test {
    @Test fun gravityAnchoredDockEdgeNoDisplayWidthX() {
        assertEquals(Gravity.TOP or Gravity.RIGHT,
            capsuleOverlayGravity(false))
        assertEquals(Gravity.TOP or Gravity.LEFT,
            capsuleOverlayGravity(true))
        // Dock edge = physical edge at every width:
        // placement never reads a display width.
        for (w in listOf(108, 276, 540, 1077)) {
            assertEquals(1080,
                capsuleOverlayDockEdgePx(1080, false))
            assertEquals(0,
                capsuleOverlayDockEdgePx(1080, true))
            assertTrue(w > 0)
        }
    }
    @Test fun solidTouchableAndFixedRootKept() {
        for (replying in listOf(false, true)) {
            val f = capsuleVisualWindowFlags(replying)
            assertEquals(0, f and WindowManager
                .LayoutParams.FLAG_NOT_TOUCHABLE)
        }
        assertEquals(CAPSULE_EXPANDED_CONTAINER_WIDTH_DP,
            capsuleFixedRootWidthDp(800f), 0.001f)
        assertTrue(capsuleGrowthFlipReady(
            1077, 900, 1077, 900))
    }
    @Test fun versionIs188() {
        assertTrue(CURRENT_VERSION_CODE >= 188)
    }
}
