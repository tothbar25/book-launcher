package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class V137Test {
    @Test fun versionAndChangelog() {
        assertEquals(143, CURRENT_VERSION_CODE)
        val top = changelogEntries.first()
        assertEquals("0.137.0", top.version)
        assertEquals(143, top.code)
        assertTrue(top.bodyEn.contains("Reset this section"))
        assertTrue(top.bodyHu.contains("visszaállítása"))
    }
}
