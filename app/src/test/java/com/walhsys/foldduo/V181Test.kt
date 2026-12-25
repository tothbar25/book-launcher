package com.walhsys.foldduo
import android.view.WindowManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class V181Test {
    // v205 Step 5: fixedRootWidthIndependentOfWindow removed with
    // the buried geometry stack (its subject
    // functions are deleted; see the tombstone
    // in IslandOverlay.kt). Live cases stand.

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
        @Test fun versionIs187() {
        assertTrue(CURRENT_VERSION_CODE >= 187)
    }
}
