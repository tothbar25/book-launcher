package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*

class V133Test {
 @Test fun versionAndChangelog() {
  assertTrue(CURRENT_VERSION_CODE >= 139)
  assertTrue(changelogEntries.any { it.code == 139 })
  assertEquals("0.133.0", changelogEntries.first { it.code == 139 }.version)
  assertTrue(changelogEntries.any { it.code == 138 })
 }
}
