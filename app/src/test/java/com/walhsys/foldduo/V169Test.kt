package com.walhsys.foldduo
import org.junit.Assert.*
import org.junit.Test
class V169Test {
 @Test fun pancakeNeverHomeProper() {
  // every input on, home proper still wins
  assertFalse(capsuleHomePancakedAll(true,true,true,true,true,false,false,false,9999,1))
  // library/search (not home proper) still pancakes
  assertTrue(capsuleHomePancakedAll(false,false,true,true,false,false,false,false,0,0))
  assertTrue(capsuleHomePancakedAll(false,true,false,true,false,false,false,false,0,0))
  assertFalse(capsuleHomePancakedAll(false,false,false,true,false,false,false,false,0,0))
  assertFalse(capsuleHomePancakedAll(false,true,true,true,true,true,false,false,9999,1))
 }
 @Test fun overlayGoneOnLauncher() {
  assertFalse(capsuleOverlayVisible(2,true,false))
  assertFalse(capsuleOverlayVisible(1,false,true))
  assertFalse(capsuleOverlayVisible(0,false,false))
  assertTrue(capsuleOverlayVisible(2,false,false))
  assertTrue(capsuleOverlayVisible(1,false,false))
 }
 @Test fun solidAndPreserve() {
  for (id in listOf("duo","glassdark","glasslight","amoled","light","blue","darker"))
   assertEquals(id,1f,capsuleCardColor(duoTheme(id)).alpha,0f)
  assertEquals(14f,CAPSULE_EXPANDED_SWIPE_THRESHOLD_DP,0.01f)
  assertTrue(capsuleTapOutsideIsTrueTap(2f,120))
  assertFalse(capsuleTapOutsideIsTrueTap(30f,120))
 }
 @Test fun version() { assertTrue(CURRENT_VERSION_CODE>=175)
  assertTrue(changelogEntries.any{it.code==175&&it.version=="0.169.0"}) }
}
