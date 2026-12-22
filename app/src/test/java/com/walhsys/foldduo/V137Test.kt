package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class V137Test {
    @Test fun versionAndChangelog() {
        assertTrue(CURRENT_VERSION_CODE >= 143)
        val top = changelogEntries.first { it.code == 143 }
        assertEquals("0.137.0", top.version)
        assertEquals(143, top.code)
        assertTrue(top.bodyEn.contains("Reset this section"))
        assertTrue(top.bodyHu.contains("visszaállítása"))
    }
}
