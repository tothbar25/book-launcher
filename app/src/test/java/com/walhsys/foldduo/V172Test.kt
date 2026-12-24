package com.walhsys.foldduo
import org.junit.Assert.*
import org.junit.Test
class V172Test {
 @Test fun hardcodedSolid() {
  assertEquals(1f,CAPSULE_CARD_DARK.alpha,0f)
  assertEquals(1f,CAPSULE_CARD_LIGHT.alpha,0f)
  for (id in listOf("duo","glassdark","glasslight","amoled","light","blue","darker")) {
   val c=capsuleCardColor(duoTheme(id))
   assertTrue(id,c==CAPSULE_CARD_DARK||c==CAPSULE_CARD_LIGHT)
   assertEquals(id,1f,c.alpha,0f)
  }
 }
 @Test fun noBlurDimFlags() {
  val blur=android.view.WindowManager.LayoutParams.FLAG_BLUR_BEHIND
  val dim=android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND
  assertEquals(0,capsuleVisualWindowFlags(false) and blur)
  assertEquals(0,capsuleVisualWindowFlags(true) and dim)
  assertEquals(0,capsuleTouchProxyFlags(1) and blur)
  assertEquals(0,capsuleTouchProxyFlags(0) and dim)
  assertEquals(0,CAPSULE_OVERLAY_BLUR_BEHIND_RADIUS)
  assertEquals(0f,CAPSULE_OVERLAY_DIM_AMOUNT,0f)
 }
 @Test fun version() { assertTrue(CURRENT_VERSION_CODE>=178)
  assertTrue(changelogEntries.any{it.code==178&&it.version=="0.172.0"}) }
}
