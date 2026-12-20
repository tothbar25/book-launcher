package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V113Test {
 // Barney v112, pixel-measured 1248x1736: home
 // expanded top 67, overlay 177 (110 = status bar).
 // v112 guard height>=bounds-4dp could never pass
 // for the inset MATCH_PARENT frame (~1566 tall).
 @Test fun insetExpandedWindowIsCalibrationReady() {
  assertTrue(capsuleCalibrationSizeReady(
   true, 1, 1248, 1566, 1248, 1736, 363, 99, 198, 165))
  // Old mini size must NOT calibrate as expanded.
  assertFalse(capsuleCalibrationSizeReady(
   true, 1, 363, 165, 1248, 1736, 363, 99, 198, 165))
  // Mini/pancake exact heights only.
  assertTrue(capsuleCalibrationSizeReady(
   false, 1, 363, 165, 1248, 1736, 363, 99, 198, 165))
  assertFalse(capsuleCalibrationSizeReady(
   false, 1, 1248, 1566, 1248, 1736, 363, 99, 198, 165))
  assertTrue(capsuleCalibrationSizeReady(
   false, 2, 99, 198, 1248, 1736, 363, 99, 198, 165))
  assertFalse(capsuleCalibrationSizeReady(
   false, 2, 363, 165, 1248, 1736, 363, 99, 198, 165))
 }
 @Test fun calibrationLandsBubbleOnHomeTop() {
  // Window top measured 110, target 0, internal
  // padding = anchor 67: correction -110 puts
  // frame at 0 and bubble at home top 67.
  val c = capsuleCalibrationCorrectionPx(0, 110, 0, 0)
  assertEquals(-110, c)
  assertEquals(-110, capsuleCalibratedYPx(0, c!!))
  assertEquals(67, 110 + c + 67)
  assertNull(capsuleCalibrationCorrectionPx(0, 0, c, 1))
 }
 // Library sheet under nav bar: size from maximum
 // bounds (1736 incl. nav), not current (excl.).
 @Test fun libraryWindowUsesMaximumBounds() {
  val rail = 253 // 92dp at 2.75
  assertEquals((1248 - rail) to 1736,
   libraryOverlayWindowSizePx("right", 1248, 1736, rail, 368))
  assertEquals((1248 - rail) to 1736,
   libraryOverlayWindowSizePx("left", 1248, 1736, rail, 368))
  assertEquals(1248 to (1736 - 368),
   libraryOverlayWindowSizePx("bottom", 1248, 1736, rail, 368))
 }
}
