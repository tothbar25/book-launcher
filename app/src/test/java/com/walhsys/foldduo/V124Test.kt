package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V124Test {
 @Test fun versionAndChangelog() {
  assertEquals(130, CURRENT_VERSION_CODE)
  assertEquals(130, changelogEntries.first().code)
  assertEquals("0.124.0", changelogEntries.first().version)
 }
 @Test fun inventoryReloadDecisionUnchanged() {
  // v124 fingerprint throttle must not change the
  // reload decision itself: dirty always reloads.
  assertTrue(inventoryNeedsReload(true, true, 7, 7))
  assertTrue(inventoryNeedsReload(false, false, null, 7))
  assertTrue(inventoryNeedsReload(true, false, 7, 8))
  assertFalse(inventoryNeedsReload(true, false, 7, 7))
 }
}
