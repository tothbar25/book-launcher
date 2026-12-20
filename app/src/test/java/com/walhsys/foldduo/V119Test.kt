package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V119Test {
 // David: Samsung weather minWidth spans all 10
 // dense columns; only 10-wide chips, content
 // centred with wasted sides. Explicit resize
 // must offer narrower widths, every cell.
 @Test fun axisOptionsGranularBelowProviderMinimum() {
  assertEquals(listOf(6,7,8,9,10),
      widgetAxisOptions(10, 10, 10, 10, true))
  // Brave target 4 min 3: floor 60% = 3, unchanged.
  assertEquals(listOf(3,4,5,6,7,8),
      widgetAxisOptions(4, 3, 8, 8, true))
  // Non-resizable keeps target / grows to minimum.
  assertEquals(listOf(3),
      widgetAxisOptions(2, 3, 8, 8, false))
  val opts = widgetSizeOptions(10, 5, 10, 5, 10, 9,
      10, 9, 0, true, true)
  assertTrue(opts.any { it.first == 6 })
  assertTrue(opts.contains(10 to 5))
 }
 // Partner: contents too big, cannot shrink.
 @Test fun scaleDownFreesCellsAndRestores() {
  assertEquals(listOf(50,75,100,125,150,200),
      WIDGET_SCALE_OPTIONS)
  assertEquals(3, widgetScaledSpan(4, 75))
  assertEquals(1, widgetScaledSpan(2, 50))
  assertEquals(2, widgetScaledSpan(4, 50))
  // Stored native span restores exact 100% span
  // even where footprint rounding is ambiguous.
  val w = PlacedWidget(0, 42, 2, 3, 0, 0, 50,
      false, nativeCols = 5, nativeRows = 5)
  assertEquals(5, placedNativeCols(w))
  assertEquals(5, placedNativeRows(w))
  assertEquals(listOf(w),
      parseWidgets(encodeWidgets(listOf(w))))
  // Old 8-field entries still parse, native derives.
  val old = parseWidgets("0|42|10|5|0|0|100|0")[0]
  assertEquals(10, old.cols) // was clamped to 8
  assertEquals(10, placedNativeCols(old))
 }
 @Test fun dragHandleSnapsToCells() {
  assertEquals(10, widgetDragSnapSpan(10, 0f, 35f, 6, 10))
  assertEquals(9, widgetDragSnapSpan(10, -20f, 35f, 6, 10))
  assertEquals(6, widgetDragSnapSpan(10, -500f, 35f, 6, 10))
  assertEquals(10, widgetDragSnapSpan(10, 500f, 35f, 6, 10))
  assertEquals(7, widgetDragSnapSpan(5, 70f, 35f, 3, 10))
 }
 @Test fun sideDockHeightBias() {
  assertEquals(-0.35f, SIDE_DOCK_BIAS_DEFAULT, 0.001f)
  assertEquals(0.85f, sideDockBiasClamped(2f), 0.001f)
  // Centre moves down as bias grows.
  assertTrue(sideDockCentreDp(900, 0.5f) >
      sideDockCentreDp(900, -0.35f))
  assertEquals(0f, sideDockBiasFromDrag(0f, 0f, 800f), 0.001f)
  assertTrue(sideDockBiasFromDrag(0f, 100f, 800f) > 0f)
 }
}
