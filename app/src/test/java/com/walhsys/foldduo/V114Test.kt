package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V114Test {
 // Barney 0/2 v113: MATCH_PARENT = inset parent.
 @Test fun expandedSizeIsExplicitMaximum() {
  assertEquals(1248 to 1736,
   fullDisplayWindowSizePx(1248, 1736))
  assertTrue(fullDisplayWindowSizePx(1248,1736)
   .second > 0)
  assertEquals(1 to 1, fullDisplayWindowSizePx(0, -5))
 }
 @Test fun fullDisplayFlagsIdempotent() {
  val f = fullDisplayOverlayFlags(0x8)
  assertEquals(0x308, f)
  assertEquals(f, fullDisplayOverlayFlags(f))
 }
 @Test fun diagFrameFormat() {
  val s = overlayDiagFrame("expand", 0, 110,
   1248, 1736, 0, 0, 1248, 1736, 0x308, 0x35)
  assertTrue(s.contains("loc=(0,110)"))
  assertTrue(s.contains("view=1248x1736"))
  assertTrue(s.contains("flags=0x308"))
 }
 @Test fun librarySideHeightIsMaximum() {
  assertEquals(1736, libraryOverlayWindowSizePx(
   "right", 1248, 1736, 253, 368).second)
 }
}
