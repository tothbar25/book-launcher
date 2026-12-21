package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
class V136Test {
    @Test fun versionAndChangelog() {
        assertEquals(142, CURRENT_VERSION_CODE)
        val top = changelogEntries.first()
        assertEquals("0.136.0", top.version)
        assertEquals(142, top.code)
        assertTrue(top.bodyEn.contains("allowlist"))
        assertTrue(top.bodyHu.contains("engedélylistás"))
    }
}
