package com.walhsys.foldduo
import org.junit.Assert.*
import org.junit.Test
class V170Test {
 @Test fun noFadeDriver() {
  assertFalse(CAPSULE_APPEAR_FADE)
  assertEquals(0f,CAPSULE_SURFACE_TONAL_ELEVATION_DP,0f)
  // pancake squash alpha exactly 1 at rest
  assertEquals(1f,capsulePancakeOutAlpha(0f),0f)
 }
 @Test fun solidArgbEveryTheme() {
  for (id in listOf("duo","glassdark","glasslight","amoled","light","blue","darker")) {
   val c=capsuleCardColor(duoTheme(id))
   assertEquals(id,1f,c.alpha,0f)
   assertEquals(id,duoTheme(id).islandBg.red,c.red,0.01f)
  }
 }
 @Test fun pancakeNeverHome() {
  assertFalse(capsuleHomePancakedAll(true,true,true,true,true,false,false,false,9999,1))
  assertFalse(capsuleOverlayVisible(2,true,false))
 }
 @Test fun version() { assertTrue(CURRENT_VERSION_CODE>=176)
  assertTrue(changelogEntries.any{it.code==176&&it.version=="0.170.0"}) }
}
