package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
class V179Test {
    @Test fun staleOnlyWhenRunningAndStampDiffersFromInstalled() {
        val f = IslandOverlayService::capsuleWindowsStale
        assertTrue(f(true, 184, 185))
        assertTrue(f(true, -1, 185))
        assertFalse(f(true, 185, 185))
        assertFalse(f(false, 184, 185))
    }
    @Test fun nativeBgStillAlphaFF() {
        for (id in listOf("duo","glassdark","glasslight",
                "light","blue","darker","amoled","materialyou")) {
            val argb = capsuleNativeBgArgb(duoTheme(id))
            assertEquals(id, 0xFF, (argb ushr 24) and 0xFF)
        }
    }
    @Test fun versionIs185() {
        assertEquals(185, CURRENT_VERSION_CODE)
    }
}
