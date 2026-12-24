package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class V178Test {
    @Test fun nativeBgAlphaFFEveryScheme() {
        for (id in listOf("duo","glassdark","glasslight","glass",
                "light","blue","darker","amoled","materialyou")) {
            val argb = capsuleNativeBgArgb(duoTheme(id))
            assertEquals(id, 0xFF, (argb ushr 24) and 0xFF)
            assertTrue(id, argb == CAPSULE_NATIVE_BG_DARK_ARGB ||
                argb == CAPSULE_NATIVE_BG_LIGHT_ARGB)
        }
    }
    @Test fun versionIs184() {
        assertEquals(184, CURRENT_VERSION_CODE)
    }
}
