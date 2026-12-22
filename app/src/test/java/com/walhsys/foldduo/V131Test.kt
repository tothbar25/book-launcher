package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*

class V131Test {
 @Test fun versionAndChangelog() {
  assertTrue(CURRENT_VERSION_CODE >= 137)
  assertTrue(changelogEntries.any { it.code == 137 })
  assertEquals("0.131.0", changelogEntries.first { it.code == 137 }.version)
  // EN + HU bodies both present and mention Play.
  assertTrue(changelogEntries.first { it.code == 137 }.bodyEn
   .contains("Google Play"))
  assertTrue(changelogEntries.first { it.code == 137 }.bodyHu
   .contains("Google Play"))
  // Previous entry preserved directly below.
  assertTrue(changelogEntries.any { it.code == 136 })
 }
}
