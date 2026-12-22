package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class V136Test {
    @Test fun versionAndChangelog() {
        assertTrue(CURRENT_VERSION_CODE >= 142)
        val top = changelogEntries.first { it.code == 142 }
        assertEquals("0.136.0", top.version)
        assertEquals(142, top.code)
        assertTrue(top.bodyEn.contains("allowlist"))
        assertTrue(top.bodyHu.contains("engedélylistás"))
    }
}
