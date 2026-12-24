package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Test
class V185Test {
    @Test fun fixedRootDockEdgeAligned() {
        val root = capsuleFixedRootWidthDp(412f)
        assertEquals(
            CAPSULE_EXPANDED_CONTAINER_WIDTH_DP,
            root, 0.001f)
        // Right dock: root right edge = window
        // right edge in every exact-window state.
        for (w in listOf(36f, 92f, root))
            assertEquals(w,
                capsuleFixedRootOffsetDp(w, root, false) + root,
                0.001f)
        // Left dock: root left edge = window left.
        for (w in listOf(36f, 92f, root))
            assertEquals(0f,
                capsuleFixedRootOffsetDp(w, root, true),
                0.001f)
    }
    @Test fun versionIs191() {
        org.junit.Assert.assertTrue(CURRENT_VERSION_CODE >= 191)
    }
}
