package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*

class V132Test {
 @Test fun versionAndChangelog() {
  assertTrue(CURRENT_VERSION_CODE >= 138)
  assertEquals(138, changelogEntries.first { it.code == 138 }.code)
  assertEquals("0.132.0", changelogEntries.first { it.code == 138 }.version)
  assertTrue(changelogEntries.first { it.code == 138 }.bodyEn
   .contains("Intent Engine"))
  assertTrue(changelogEntries.first { it.code == 138 }.bodyHu
   .contains("Szándékmotor"))
  assertTrue(changelogEntries.any { it.code == 137 })
 }
}
