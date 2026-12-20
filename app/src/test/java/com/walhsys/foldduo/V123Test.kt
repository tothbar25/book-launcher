package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V123Test {
 @Test fun triggerMiddleOfDockNoOvershoot() {
  // David: 800dp slab, ~430dp dock moved down.
  // True BiasAlignment travel = rail - dock height.
  val h = 800; val dockH = 430f
  val centre = sideDockTriggerCentreDp(h, 0.5f,
      bottomReserveDp = 128, dockHeightDp = dockH)
  assertEquals(sideDockCentreDp(h, 0.5f,
      bottomReserveDp = 128, dockHeightDp = dockH),
      centre, 0.001f)
  // Dock bottom stays inside the rail reserve.
  assertTrue(centre + dockH / 2f <= h - 128 + 60)
  // Move from default is the dock's real travel,
  // far less than the old full-rail delta.
  val delta = centre - sideDockTriggerCentreDp(h,
      SIDE_DOCK_BIAS_DEFAULT, bottomReserveDp = 128,
      dockHeightDp = dockH)
  val oldDelta = (h - 72 - 128) *
      (0.5f - SIDE_DOCK_BIAS_DEFAULT) / 2f
  assertTrue(delta < oldDelta * 0.6f)
 }
 @Test fun measuredCentreWinsAndAdjusts() {
  // Measured on home at default bias; slider move
  // afterwards applies true travel only.
  val measured = 320f
  assertEquals(measured, sideDockTriggerCentreDp(
      800, SIDE_DOCK_BIAS_DEFAULT,
      bottomReserveDp = 128, dockHeightDp = 430f,
      measuredCentreDp = measured,
      measuredBias = SIDE_DOCK_BIAS_DEFAULT), 0.001f)
  val moved = sideDockTriggerCentreDp(800, 0.5f,
      bottomReserveDp = 128, dockHeightDp = 430f,
      measuredCentreDp = measured,
      measuredBias = SIDE_DOCK_BIAS_DEFAULT)
  val travel = (800 - 72 - 128 - 430f)
  assertEquals(measured +
      (0.5f - SIDE_DOCK_BIAS_DEFAULT) * travel / 2f,
      moved, 0.001f)
 }
 @Test fun handlePaletteOverApp() {
  // White app + dark theme -> light handle.
  assertEquals(HandlePaletteKind.ForcedLight,
      handlePaletteOverApp(false, true))
  // Dark app + light theme -> dark handle.
  assertEquals(HandlePaletteKind.ForcedDark,
      handlePaletteOverApp(true, false))
  // Matching / unknown -> theme palette.
  assertEquals(HandlePaletteKind.Theme,
      handlePaletteOverApp(true, true))
  assertEquals(HandlePaletteKind.Theme,
      handlePaletteOverApp(false, false))
  assertEquals(HandlePaletteKind.Theme,
      handlePaletteOverApp(false, null))
 }
 @Test fun appBackgroundLightness() {
  assertEquals(true,
      appBackgroundIsLight(0xFFFFFFFF.toInt()))
  assertEquals(false,
      appBackgroundIsLight(0xFF000000.toInt()))
  assertEquals(false,
      appBackgroundIsLight(0xFF121212.toInt()))
  assertNull(appBackgroundIsLight(0xFF808080.toInt()))
  assertNull(appBackgroundIsLight(0x00FFFFFF))
  assertNull(appBackgroundIsLight(null))
  assertTrue(colourLuminance(0xFFFFFFFF.toInt()) >
      0.99f)
  assertTrue(colourLuminance(0xFF000000.toInt()) <
      0.01f)
 }
}
