package com.walhsys.foldduo
import androidx.compose.ui.geometry.Offset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class V186Test {
    @Test fun categoryGridFixedSnapshot() {
        // 4 cols, pitch 100x120, Suggested offset 1:
        // first category cell centre (150,60) -> 0,
        // cell below first column (50,180) -> abs 4 -> cat 3,
        // far below clamps to last.
        assertEquals(0, categoryGridTargetIndex(
            Offset(150f,60f),0f,0f,100f,120f,4,11,1))
        assertEquals(3, categoryGridTargetIndex(
            Offset(50f,180f),0f,0f,100f,120f,4,11,1))
        assertEquals(10, categoryGridTargetIndex(
            Offset(350f,9999f),0f,0f,100f,120f,4,11,1))
        assertEquals(-1, categoryGridTargetIndex(
            Offset(0f,0f),0f,0f,0f,120f,4,11,1))
    }
    @Test fun versionIs192() {
        assertTrue(CURRENT_VERSION_CODE >= 192)
    }
}
