package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*

class V132Test {
 @Test fun versionAndChangelog() {
  assertEquals(138, CURRENT_VERSION_CODE)
  assertEquals(138, changelogEntries.first().code)
  assertEquals("0.132.0", changelogEntries.first().version)
  assertTrue(changelogEntries.first().bodyEn
   .contains("Intent Engine"))
  assertTrue(changelogEntries.first().bodyHu
   .contains("Szándékmotor"))
  assertEquals(137, changelogEntries[1].code)
 }
}
