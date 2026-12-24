package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class V176Test {
    @Test fun shellIsLiteralSolidEveryScheme() {
        for (id in listOf("duo","glassdark","glasslight","glass",
                "light","blue","darker","amoled","materialyou")) {
            val c = capsuleShellColor(duoTheme(id))
            assertEquals(id, 1f, c.alpha, 0f)
            assertTrue(id, c == CAPSULE_SHELL_DARK ||
                c == CAPSULE_SHELL_LIGHT)
        }
        assertEquals(1f, CAPSULE_SHELL_DARK.alpha, 0f)
        assertEquals(1f, CAPSULE_SHELL_LIGHT.alpha, 0f)
    }
    @Test fun staleWindowDetection() {
        // v179: predicate is persisted stamp vs
        // installed version (was tautological const).
        val f = IslandOverlayService::capsuleWindowsStale
        assertFalse(f(false, -1, CURRENT_VERSION_CODE))
        assertTrue(f(true, CURRENT_VERSION_CODE - 1,
            CURRENT_VERSION_CODE))
        assertFalse(f(true, CURRENT_VERSION_CODE,
            CURRENT_VERSION_CODE))
    }
}
