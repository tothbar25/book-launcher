package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V118Test {
 // David: frameless weather widget gained v115 border.
 @Test fun widgetsBorderlessAtRest() {
  assertEquals(0f, WIDGET_FRAME_BORDER_DP, 0f)
 }
 // David 10x9 grid, 7x5 weather clipped: metrics
 // clamped columns to 8, inflating cells/footprint.
 @Test fun denseGridMetricsHonourTenColumns() {
  val m = pageMetrics(360f, 800f, 10, 9, false, true)
  assertEquals(10, m.columns); assertEquals(9, m.rows)
  assertTrue(m.pageWidthDp <= 361f)
  assertTrue(10 * m.cellWidthDp <= m.pageWidthDp + 0.1f)
  // 7x5 footprint fits inside page width.
  val (foot, _) = widgetFootprintDp(7, 5,
      m.cellWidthDp, m.cellHeightDp, 100,
      m.widgetPadVDp)
  assertTrue(foot.first <= 360f)
  assertTrue(foot.second <= 800f)
 }
 // David 10x6: "shouldn't take that much space,
 // not a big widget originally". 70n-30dp physical,
 // nearest span (old ceil(n*70/cell): 2x2 -> 4x4).
 @Test fun denseGridPlacementPreservesPhysicalSize() {
  val m = pageMetrics(360f, 800f, 10, 6, true, true)
  assertEquals(3, densityScaledSpan(2, m.cellWidthDp))
  assertEquals(2, densityScaledSpan(2, m.cellHeightDp))
  assertEquals(7, densityScaledSpan(4, m.cellWidthDp))
  assertEquals(2, densityScaledSpan(2, m.cellHeightDp))
  assertEquals(1, densityScaledSpan(1, m.cellWidthDp))
  // Footprint close to original 110dp / 250dp.
  val (f2, _) = widgetFootprintDp(3, 2,
      m.cellWidthDp, m.cellHeightDp, 100,
      m.widgetPadVDp)
  assertTrue(f2.first in 90f..130f)
  assertTrue(f2.second in 70f..120f)
  // Provider min dp must not re-inflate past target.
  assertEquals(7, widgetCellsForDp(250, m.cellWidthDp))
  assertEquals(3, widgetCellsForDp(110, m.cellWidthDp))
 }
 // Bottom handle above gesture bar: tap+swipe
 // both summon, edge swipe stays system home.
 @Test fun bottomHandleTapAndSwipeSummon() {
  for (g in listOf(true, false)) {
   assertTrue(taskbarTapSummonAllowed("bottom", g))
   assertTrue(taskbarSwipeSummonAllowed("bottom", g))
   assertEquals(1, taskbarSwipeStage("bottom", g, 10f, 0f))
  }
  // Handle offset = nav/gesture bar height.
  assertEquals(24, taskbarBottomTriggerOffsetDp(true, 24))
 }
 // Light scheme on dark wallpaper: handle
 // scheme-aware (theme).
 // v226 RE-ORACLE (disclosed in the v226
 // HANDOVER): the five assertions on
 // labelDarkOnSurfaceLuminance /
 // librarySheetBackdropAlpha are REMOVED with
 // the helpers themselves — v226 deletes the
 // v118 Library sheet backdrop (Barney: the
 // Library gets Home's wallpaper + whitened
 // wash, full-window) and the label colours
 // now follow the Home text family. The new
 // behaviour is executed in V226Test; the
 // v118 dark-wallpaper case is device-checked
 // in Barney's v226 acceptance.
 @Test fun lightLibraryContrastAuto() {
  assertEquals(HandlePaletteKind.Theme,
      handlePaletteKind(true, true))
 }
}
