package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*

class V132Test {
 @Test fun versionAndChangelog() {
  assertTrue(CURRENT_VERSION_CODE >= 138)
  assertEquals(138, changelogEntries[1].code)
  assertEquals("0.132.0", changelogEntries[1].version)
  assertTrue(changelogEntries[1].bodyEn
   .contains("Intent Engine"))
  assertTrue(changelogEntries[1].bodyHu
   .contains("Szándékmotor"))
  assertEquals(137, changelogEntries[2].code)
 }
}
