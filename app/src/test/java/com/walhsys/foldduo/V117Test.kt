package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V117Test {
 // Partner Brave widget: 4x1 search widget landed
 // 2 wide to fit the page and rendered its compact
 // icon row, cropped. Placement must floor width
 // at 75% of target (and provider minimum).
 @Test fun placementNeverSquashesBelowThreeQuarterTarget() {
  val opts = widgetPlacementSizes(4, 1, 2, 1, true, true)
  assertEquals(listOf(3 to 1, 4 to 1), opts)
  // Provider minimum above the 75% floor wins.
  assertEquals(listOf(4 to 1),
      widgetPlacementSizes(4, 1, 4, 1, true, true))
  // Non-resizable axis keeps the target exactly.
  assertEquals(listOf(4 to 1, 4 to 2),
      widgetPlacementSizes(4, 2, 1, 1, false, true))
  // Rows keep only the provider-minimum floor.
  assertTrue(widgetPlacementSizes(4, 2, 2, 1, true, true)
      .contains(3 to 1))
 }
 @Test fun resizeOptionsNeverBelowProviderMinimum() {
  // v119 superseded: explicit resize floors at
  // 60% of target (David weather min = full grid
  // width, only 10-wide chips). Brave target 4
  // still floors at 3. Placement floor unchanged
  // (test above).
  val opts = widgetSizeOptions(4, 1, 3, 1, 8, 1,
      8, 5, 0, true, true)
  assertTrue(opts.isNotEmpty())
  assertTrue(opts.all { it.first >= 3 })
  assertTrue(opts.contains(4 to 1))
  // Non-resizable but placed below minimum: the
  // only chip grows it back to the minimum.
  assertEquals(listOf(3 to 1), widgetSizeOptions(
      2, 1, 3, 1, 8, 1, 8, 5, 0, false, false))
 }
 @Test fun shortWidgetFrameRadiusCapped() {
  // One-row ~46dp widget: radius <= height/3,
  // not the full 22dp pill curve.
  assertEquals(46f / 3f,
      widgetFrameRadiusForHeightDp(1f, 46f), 0.01f)
  // Tall widget keeps the full squircle radius.
  assertEquals(widgetFrameRadiusDp(1f),
      widgetFrameRadiusForHeightDp(1f, 200f), 0.01f)
 }
 // Barney: only taskbar open, its Library handle
 // swipe toward the edge closes the taskbar;
 // inward still opens the Library.
 @Test fun taskbarHandleSwipeBothWays() {
  assertEquals(TaskbarHandleSwipe.OpenLibrary,
      taskbarHandleSwipeAction("right", -40f, 4f))
  assertEquals(TaskbarHandleSwipe.CloseTaskbar,
      taskbarHandleSwipeAction("right", 40f, 4f))
  assertEquals(TaskbarHandleSwipe.OpenLibrary,
      taskbarHandleSwipeAction("left", 40f, 4f))
  assertEquals(TaskbarHandleSwipe.CloseTaskbar,
      taskbarHandleSwipeAction("left", -40f, 4f))
  assertEquals(TaskbarHandleSwipe.OpenLibrary,
      taskbarHandleSwipeAction("bottom", 4f, -40f))
  assertEquals(TaskbarHandleSwipe.CloseTaskbar,
      taskbarHandleSwipeAction("bottom", 4f, 40f))
  // Short / diagonal travel fires neither.
  assertEquals(TaskbarHandleSwipe.None,
      taskbarHandleSwipeAction("right", 20f, 4f))
  assertEquals(TaskbarHandleSwipe.None,
      taskbarHandleSwipeAction("right", 40f, 40f))
  assertEquals(TaskbarHandleSwipe.None,
      taskbarHandleSwipeAction("bottom", 40f, 40f))
 }
}
