package com.walhsys.foldduo
import org.junit.Assert.*
import org.junit.Test
class V171Test {
 @Test fun alphaPinnedEveryLayer() {
  assertEquals(1f,CAPSULE_CARD_ALPHA,0f)
  assertEquals(1f,CAPSULE_LAYER_ALPHA,0f)
  assertEquals(1f,CAPSULE_MORPH_FADE_ALPHA,0f)
  assertTrue(CAPSULE_SOLID_BACKING)
  assertEquals(1f,capsulePancakeOutAlpha(0f),0f)
  assertEquals(1f,CAPSULE_OVERLAY_WINDOW_ALPHA,0f)
 }
 @Test fun solidEveryTheme() {
  for (id in listOf("duo","glassdark","glasslight","amoled","light","blue","darker")) {
   val c=capsuleCardColor(duoTheme(id))
   assertEquals(id,1f,c.alpha,0f)
  }
 }
 @Test fun version() { assertTrue(CURRENT_VERSION_CODE>=177)
  assertTrue(changelogEntries.any{it.code==177&&it.version=="0.171.0"}) }
}
