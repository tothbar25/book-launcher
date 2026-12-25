package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class V174Test {
    // v205 Step 5: visualWindowIsCapsuleStripNotFullDisplay removed with
    // the buried geometry stack (its subject
    // functions are deleted; see the tombstone
    // in IslandOverlay.kt). Live cases stand.

        @Test fun windowAlphaFull() {
        assertEquals(1f, CAPSULE_OVERLAY_WINDOW_ALPHA, 0f)
        assertEquals(0, CAPSULE_OVERLAY_BLUR_BEHIND_RADIUS)
        assertEquals(0f, CAPSULE_OVERLAY_DIM_AMOUNT, 0f)
    }
}
