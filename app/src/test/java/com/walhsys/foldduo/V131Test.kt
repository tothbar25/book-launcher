package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*

class V131Test {
 @Test fun versionAndChangelog() {
  assertTrue(CURRENT_VERSION_CODE >= 137)
  assertEquals(137, changelogEntries[1].code)
  assertEquals("0.131.0", changelogEntries[1].version)
  // EN + HU bodies both present and mention Play.
  assertTrue(changelogEntries[1].bodyEn
   .contains("Google Play"))
  assertTrue(changelogEntries[1].bodyHu
   .contains("Google Play"))
  // Previous entry preserved directly below.
  assertEquals(136, changelogEntries[2].code)
 }
}
