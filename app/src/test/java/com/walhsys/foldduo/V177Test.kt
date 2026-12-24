package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class V177Test {
    @Test fun shellSolidLiteralEveryScheme() {
        for (id in listOf("duo","glassdark","glasslight","glass",
                "light","blue","darker","amoled","materialyou")) {
            val c = capsuleShellColor(duoTheme(id))
            assertEquals(id, 1f, c.alpha, 0f)
            assertTrue(id, c == CAPSULE_SHELL_DARK ||
                c == CAPSULE_SHELL_LIGHT)
        }
    }
    @Test fun versionIs183() {
        assertEquals(183, CURRENT_VERSION_CODE)
    }
}
