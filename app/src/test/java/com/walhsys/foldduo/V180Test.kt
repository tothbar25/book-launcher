package com.walhsys.foldduo
import android.view.WindowManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class V180Test {
    @Test fun visualWindowTouchableSoAlphaNotCapped() {
        for (replying in listOf(false, true)) {
            val f = capsuleVisualWindowFlags(replying)
            assertEquals(0, f and WindowManager
                .LayoutParams.FLAG_NOT_TOUCHABLE)
            assertTrue(f and WindowManager
                .LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH != 0)
            assertEquals(0, f and WindowManager
                .LayoutParams.FLAG_BLUR_BEHIND)
            assertEquals(0, f and WindowManager
                .LayoutParams.FLAG_DIM_BEHIND)
        }
    }
    @Test fun versionIs186() {
        org.junit.Assert.assertTrue(CURRENT_VERSION_CODE >= 186)
    }
}
