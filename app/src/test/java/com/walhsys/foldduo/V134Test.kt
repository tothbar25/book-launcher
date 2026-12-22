package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*

class V134Test {
 @Test fun versionAndChangelog() {
  assertTrue(CURRENT_VERSION_CODE >= 140)
  assertTrue(changelogEntries.any { it.code == 140 })
  assertEquals("0.134.0", changelogEntries.first { it.code == 140 }.version)
  assertTrue(changelogEntries.any { it.code == 139 })
 }

 // Dávid's slab crash: the BAL opt-in method exists
 // only on API 34+, minSdk is 31.
 @Test fun balOptInNeverBelowApi34() {
  for (sdk in 31..33) {
   assertFalse(capsuleBalOptIn(sdk, isActivity = true,
       forceBalOptIn = false))
   assertFalse(capsuleBalOptIn(sdk, isActivity = false,
       forceBalOptIn = true))
   assertFalse(capsuleBalOptIn(sdk, isActivity = true,
       forceBalOptIn = true))
  }
 }

 @Test fun balOptInPreservedOnApi34Plus() {
  for (sdk in listOf(34, 35, 36)) {
   assertTrue(capsuleBalOptIn(sdk, isActivity = true,
       forceBalOptIn = false))
   // v69 call actions: forced whatever the PI kind.
   assertTrue(capsuleBalOptIn(sdk, isActivity = false,
       forceBalOptIn = true))
   // Plain broadcast/service actions stay plain.
   assertFalse(capsuleBalOptIn(sdk, isActivity = false,
       forceBalOptIn = false))
  }
 }
}
