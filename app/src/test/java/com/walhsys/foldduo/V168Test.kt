package com.walhsys.foldduo
import org.junit.Assert.*
import org.junit.Test
class V168Test {
 @Test fun solidOpaqueEveryTheme() {
  for (id in listOf("duo","glassdark","glasslight","amoled","light","blue","darker")) {
   val c=capsuleCardColor(duoTheme(id)); assertEquals(id,1f,c.alpha,0f) }
  assertEquals(0.88f, duoTheme("duo").islandBg.alpha, 0.001f)
 }
 @Test fun preserve() { assertEquals(14f,CAPSULE_EXPANDED_SWIPE_THRESHOLD_DP,0.01f); assertFalse(CAPSULE_MORPH_CROSSFADE) }
 @Test fun version() { assertTrue(CURRENT_VERSION_CODE>=174); assertTrue(changelogEntries.any{it.code==174&&it.version=="0.168.0"}) }
}
