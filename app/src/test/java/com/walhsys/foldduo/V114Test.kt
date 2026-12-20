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
 @Test fun librarySideHeightIsMaximum() {
  assertEquals(1736, libraryOverlayWindowSizePx(
   "right", 1248, 1736, 253, 368).second)
 }
}
