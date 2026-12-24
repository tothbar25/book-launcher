package com.walhsys.foldduo
import org.junit.Assert.*
import org.junit.Test
class V166Test {
 @Test fun capsuleFullyOpaque() {
  assertEquals(1f, CAPSULE_CARD_ALPHA, 0f)
  // Glass schemes are translucent by design; capsule must not be.
  assertTrue(duoTheme("glassdark").islandBg.alpha < 1f)
  assertEquals(1f, capsuleCardColor(duoTheme("glassdark")).alpha, 0f)
  assertEquals(1f, capsuleCardColor(duoTheme("glasslight")).alpha, 0f)
  assertEquals(1f, capsuleCardColor(duoTheme("dark")).alpha, 0f)
 }
 @Test fun preserveScrollPancake() {
  assertEquals(14f, CAPSULE_EXPANDED_SWIPE_THRESHOLD_DP, 0.01f)
  assertFalse(capsuleHomePancaked(true,true,false,false,false))
  assertFalse(CAPSULE_MORPH_CROSSFADE)
 }
 @Test fun version() {
  assertTrue(CURRENT_VERSION_CODE >= 172)
  assertTrue(changelogEntries.any { it.code==172 && it.version=="0.166.0" })
 }
}
