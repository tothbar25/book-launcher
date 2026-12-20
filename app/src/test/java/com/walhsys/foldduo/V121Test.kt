package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V121Test {
 // v123 supersedes the v121 anchor: Barney wants
 // the handle always in the middle of the dock,
 // and the v121 full-rail delta overshot a moved
 // dock (David). Trigger centre = dock centre.
 @Test fun resetTriggerExactDefaultAnchor() {
  assertEquals(sideDockCentreDp(900,
      SIDE_DOCK_BIAS_DEFAULT),
      sideDockTriggerCentreDp(900,
      SIDE_DOCK_BIAS_DEFAULT), 0.001f)
 }
 @Test fun triggerFollowsDockDelta() {
  val moved = sideDockTriggerCentreDp(900, 0.5f)
  assertEquals(sideDockCentreDp(900, 0.5f),
      moved, 0.001f)
  assertTrue(moved > sideDockTriggerCentreDp(900,
      SIDE_DOCK_BIAS_DEFAULT))
  assertTrue(sideDockTriggerCentreDp(900, -0.85f) <
      sideDockTriggerCentreDp(900,
      SIDE_DOCK_BIAS_DEFAULT))
 }
 @Test fun dragSnap() {
  assertEquals(SIDE_DOCK_BIAS_DEFAULT,
      sideDockBiasSnap(-0.32f), 0.001f)
  assertEquals(0.5f, sideDockBiasSnap(0.51f), 0.001f)
  assertEquals(-0.95f, sideDockBiasSnap(-2f), 0.001f)
  assertEquals(0.95f, sideDockBiasSnap(2f), 0.001f)
 }
 @Test fun tallerPhoneBiggerRange() {
  assertEquals(0.85f, sideDockBiasLimit(700), 0.001f)
  assertEquals(0.97f, sideDockBiasLimit(1100), 0.001f)
  assertTrue(sideDockBiasLimit(900) >
      sideDockBiasLimit(800))
  assertEquals(0.85f,
      sideDockBiasForSurface(0.97f, 700), 0.001f)
  assertEquals(0.97f,
      sideDockBiasForSurface(0.97f, 1100), 0.001f)
 }
 @Test fun dragTravelContinuous() {
  // Same total travel in many small steps = one step
  var b = SIDE_DOCK_BIAS_DEFAULT
  repeat(10) { b = sideDockBiasFromDrag(b, 10f, 1000f) }
  assertEquals(sideDockBiasFromDrag(
      SIDE_DOCK_BIAS_DEFAULT, 100f, 1000f), b, 0.001f)
 }
}
