package com.walhsys.foldduo
import org.junit.Assert.*
import org.junit.Test
class V165Test {
 @Test fun scrollWinsTrueTapOnly() {
  assertTrue(capsuleTapOutsideIsTrueTap(2f,120))
  assertFalse(capsuleTapOutsideIsTrueTap(30f,120))
  assertFalse(capsuleTapOutsideIsTrueTap(2f,900))
  assertEquals(14f, CAPSULE_EXPANDED_SWIPE_THRESHOLD_DP, 0.01f)
 }
 @Test fun noPancakeHomeAndDotsFit() {
  assertFalse(capsuleHomePancaked(true,true,false,false,false))
  assertTrue(capsuleHomePancaked(true,false,false,false,false))
  assertEquals(0..4, capsuleDotsWindow(30,0))
  assertTrue(capsuleDotsHeightDp(30) <= 64f)
 }
 @Test fun proxyCoversVisual() {
  assertEquals(216f, capsuleProxyExpandedHeightDp(100f,200f,600f),0.01f)
  assertEquals(300f, capsuleProxyExpandedHeightDp(300f,200f,600f),0.01f)
 }
 @Test fun version() {
  assertTrue(CURRENT_VERSION_CODE >= 171)
  assertTrue(changelogEntries.any { it.code==171 && it.version=="0.165.0" })
 }
}
