package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V111Test {
 // Barney 15:39 expanded clipped above top;
 // 15:40 capsule gone in overlay. 110px was a
 // clamp floor, not a frame offset: Y never
 // negative, anchor internal/minimised.
 @Test fun windowYNeverNegative() {
  for (off in listOf(0,88,110,300)) {
   assertEquals(0, capsuleOverlayWindowYPx(true,46,off))
   assertEquals(46, capsuleOverlayWindowYPx(false,46,off))
  }
  assertEquals(0, capsuleOverlayWindowYPx(false,-5,110))
 }
}
