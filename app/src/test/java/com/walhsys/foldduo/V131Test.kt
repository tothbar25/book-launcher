package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*

class V131Test {
 @Test fun versionAndChangelog() {
  assertEquals(137, CURRENT_VERSION_CODE)
  assertEquals(137, changelogEntries.first().code)
  assertEquals("0.131.0", changelogEntries.first().version)
  // EN + HU bodies both present and mention Play.
  assertTrue(changelogEntries.first().bodyEn
   .contains("Google Play"))
  assertTrue(changelogEntries.first().bodyHu
   .contains("Google Play"))
  // Previous entry preserved directly below.
  assertEquals(136, changelogEntries[1].code)
 }
}
