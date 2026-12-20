package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V115Test {
 // Barney: Work square in dock/Library, squircle in
 // search; Suggested widget border, Weekend none.
 @Test fun iconImageFractionSquircleSettled() {
  assertEquals(0.86f, iconImageSizeFraction("squircle"), 0f)
  assertEquals(1f, iconImageSizeFraction("circle"), 0f)
  assertEquals(1f, iconImageSizeFraction("square"), 0f)
 }
 @Test fun oneWidgetFrameSpec() {
  assertEquals(22f, WIDGET_FRAME_RADIUS_DP, 0f)
  assertEquals(0f, WIDGET_FRAME_BORDER_DP, 0f) // v118 frameless
  assertEquals(22f, widgetFrameRadiusDp(1f), 0f)
  assertEquals(33f, widgetFrameRadiusDp(1.5f), 0.01f)
  // Degenerate scale can never collapse the frame.
  assertTrue(widgetFrameRadiusDp(0f) > 0f)
 }
}
