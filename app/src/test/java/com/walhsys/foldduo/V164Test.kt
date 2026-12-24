package com.walhsys.foldduo
import org.junit.Assert.*
import org.junit.Test
class V164Test {
 @Test fun dotsWindowed() {
  assertEquals(0..6, capsuleDotsWindow(30,0))
  assertEquals(12..18, capsuleDotsWindow(30,15))
  assertEquals(23..29, capsuleDotsWindow(30,29))
  assertEquals(0..2, capsuleDotsWindow(3,1))
  assertTrue(capsuleDotsHeightDp(30) <= 97f)
  assertEquals(capsuleDotsHeightDp(7), capsuleDotsHeightDp(30), 0.01f)
 }
 @Test fun thresholdAndVersion() {
  assertEquals(24f, CAPSULE_EXPANDED_SWIPE_THRESHOLD_DP, 0.01f)
  assertTrue(CURRENT_VERSION_CODE >= 170)
  assertTrue(changelogEntries.any { it.code==170 && it.version=="0.164.0" })
 }
}
