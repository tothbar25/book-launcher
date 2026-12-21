package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*

class V131Test {
 @Test fun versionAndChangelog() {
  assertTrue(CURRENT_VERSION_CODE >= 137)
  assertEquals(137, changelogEntries[2].code)
  assertEquals("0.131.0", changelogEntries[2].version)
  // EN + HU bodies both present and mention Play.
  assertTrue(changelogEntries[2].bodyEn
   .contains("Google Play"))
  assertTrue(changelogEntries[2].bodyHu
   .contains("Google Play"))
  // Previous entry preserved directly below.
  assertEquals(136, changelogEntries[3].code)
 }
}
