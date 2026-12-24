package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class V174Test {
    @Test fun visualWindowIsCapsuleStripNotFullDisplay() {
        // 359dp container at density 3 = 1077px, capped by display
        assertEquals(1077, capsuleVisualWindowWidthPx(2000, 3f))
        assertEquals(900, capsuleVisualWindowWidthPx(900, 3f))
        assertTrue(CAPSULE_VISUAL_WINDOW_WIDTH_DP < 400f)
    }
    @Test fun windowAlphaFull() {
        assertEquals(1f, CAPSULE_OVERLAY_WINDOW_ALPHA, 0f)
        assertEquals(0, CAPSULE_OVERLAY_BLUR_BEHIND_RADIUS)
        assertEquals(0f, CAPSULE_OVERLAY_DIM_AMOUNT, 0f)
    }
}
