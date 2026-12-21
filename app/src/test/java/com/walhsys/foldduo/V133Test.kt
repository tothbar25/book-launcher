package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*

class V133Test {
 @Test fun versionAndChangelog() {
  assertEquals(139, CURRENT_VERSION_CODE)
  assertEquals(139, changelogEntries.first().code)
  assertEquals("0.133.0", changelogEntries.first().version)
  assertEquals(138, changelogEntries[1].code)
 }
}
