package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V124Test {
 @Test fun versionAndChangelog() {
  // v124 entry remains in history (v125 superseded
  // it as current; see V125Test).
  assertTrue(changelogEntries.any {
   it.code == 130 && it.version == "0.124.0" })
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
