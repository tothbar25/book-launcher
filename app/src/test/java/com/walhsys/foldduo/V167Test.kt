package com.walhsys.foldduo
import org.junit.Assert.*
import org.junit.Test
class V167Test {
 @Test fun overlayWindowTrulyOpaque() {
  assertEquals(1f, CAPSULE_OVERLAY_WINDOW_ALPHA, 0f)
  assertEquals(0, CAPSULE_OVERLAY_BLUR_BEHIND_RADIUS)
  assertEquals(0f, CAPSULE_OVERLAY_DIM_AMOUNT, 0f)
  assertEquals(1f, CAPSULE_CARD_ALPHA, 0f)
  assertEquals(1f, capsuleCardColor(duoTheme("glassdark")).alpha, 0f)
 }
 @Test fun preserveScrollPancakeAnimation() {
  assertEquals(14f, CAPSULE_EXPANDED_SWIPE_THRESHOLD_DP, 0.01f)
  assertFalse(capsuleHomePancaked(true,true,false,false,false))
  assertFalse(CAPSULE_MORPH_CROSSFADE)
 }
 @Test fun version() {
  assertTrue(CURRENT_VERSION_CODE >= 173)
  assertTrue(changelogEntries.any { it.code==173 && it.version=="0.167.0" })
 }
}
