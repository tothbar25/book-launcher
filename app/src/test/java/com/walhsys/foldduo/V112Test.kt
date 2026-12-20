package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V112Test {
 // Bug 2: closed-loop calibration. Home bubble
 // top 46px, expanded over Downloads 156px
 // (1248x1736): frame measured 110px below the
 // intended physical target.
 @Test fun calibrationClosesStatusBarGap() {
  // Expanded: target window top 0, measured 110.
  val c1 = capsuleCalibrationCorrectionPx(0, 110, 0, 0)
  assertEquals(-110, c1)
  assertEquals(-110, capsuleCalibratedYPx(0, c1!!))
  // Re-measure lands on target: stop.
  assertNull(capsuleCalibrationCorrectionPx(0, 0, -110, 1))
  assertNull(capsuleCalibrationCorrectionPx(0, 2, -110, 1))
  // Minimised: target anchor 46, measured 156.
  val m1 = capsuleCalibrationCorrectionPx(46, 156, 0, 0)
  assertEquals(-110, m1)
  assertEquals(-64, capsuleCalibratedYPx(46, m1!!))
  assertNull(capsuleCalibrationCorrectionPx(46, 46, -110, 1))
  // Frame honoured (no inset): no correction.
  assertNull(capsuleCalibrationCorrectionPx(46, 46, 0, 0))
  assertNull(capsuleCalibrationCorrectionPx(0, 0, 0, 0))
 }
 @Test fun calibrationNeverRunsAway() {
  // Clamped frame: measured never moves. Two
  // attempts max, correction clamped +/-200.
  val c1 = capsuleCalibrationCorrectionPx(0, 110, 0, 0)!!
  val c2 = capsuleCalibrationCorrectionPx(0, 110, c1, 1)!!
  assertEquals(-200, c2)
  assertNull(capsuleCalibrationCorrectionPx(0, 110, c2, 2))
  // Wild reading clamps, never beyond 200.
  assertEquals(-200,
   capsuleCalibrationCorrectionPx(0, 9999, 0, 0))
  assertEquals(200,
   capsuleCalibrationCorrectionPx(500, 0, 0, 0))
  assertEquals(200, capsuleCalibratedYPx(0, 9999))
  assertEquals(-200, capsuleCalibratedYPx(0, -9999))
 }
 @Test fun sharedAnchorTargets() {
  val anchor = 46; val lift = 33 // 12dp at ~2.75
  assertEquals(0, capsuleWindowTargetTopPx(true, 1, anchor, lift))
  assertEquals(anchor, capsuleWindowTargetTopPx(false, 1, anchor, lift))
  assertEquals(anchor - lift,
   capsuleWindowTargetTopPx(false, 2, anchor, lift))
  // Pancake centre (target + 36dp window half)
  // matches minimised bubble centre (anchor +
  // 22dp) within the settled 2dp.
  val density = 2.75f
  val pancakeCentreDp =
   capsuleWindowTargetTopPx(false, 2, anchor, lift) / density + 36f
  val miniCentreDp = anchor / density + 22f
  assertTrue(kotlin.math.abs(pancakeCentreDp - miniCentreDp) <= 2.1f)
  // Never negative target (capsule never clipped
  // above the screen by the target itself).
  assertEquals(0, capsuleWindowTargetTopPx(false, 2, 10, 33))
 }
 // Bug 1: window ownership — no raise/re-add;
 // summon available exactly when no shown
 // taskbar/Library window sits above capsule.
 @Test fun capsuleOwnershipRule() {
  assertTrue(capsuleSummonAvailable(false, false))
  assertFalse(capsuleSummonAvailable(true, false))
  assertFalse(capsuleSummonAvailable(false, true))
  assertFalse(capsuleSummonAvailable(true, true))
 }
 @Test fun sideTriggerClearsPancakeZone() {
  // Outer landscape ~412dp tall, anchor ~17dp:
  // zone bottom 77, centred top 158 already clear.
  assertEquals(158, taskbarSideTriggerTopDp(412, 96, capsuleZoneBottomDp(17)))
  // Anchor 108 (status + max offset): zone 168,
  // centred 158 would overlap; shift to 176.
  assertEquals(176, taskbarSideTriggerTopDp(412, 96, capsuleZoneBottomDp(108)))
  // Tall inner portrait: exact centred position.
  assertEquals((800 - 96) / 2,
   taskbarSideTriggerTopDp(800, 96, capsuleZoneBottomDp(108)))
  // Trigger bottom never past surface - 8 when
  // the zone allows it.
  val top = taskbarSideTriggerTopDp(412, 96, capsuleZoneBottomDp(108))
  assertTrue(top + 96 <= 412 - 8)
  // Zone maths: anchor clamped 16..140, +60.
  assertEquals(76, capsuleZoneBottomDp(0))
  assertEquals(200, capsuleZoneBottomDp(999))
 }
 // Bug 3: bottom Library black band.
 @Test fun libraryBackdropCoversGapStrip() {
  // Window excludes band only (backdrop paints
  // the gap); visual frame gap stays 8dp via
  // insets inside the taller window.
  assertEquals(134, libraryBottomExclusionDp(134))
  assertEquals(8, LIBRARY_FRAME_GAP_DP)
  // Content inset 72+8 keeps tiles at v111 spot.
  assertEquals(80, libraryRetractBottomInsetDp("bottom"))
  assertEquals(34, libraryRetractBottomInsetDp("left"))
  assertEquals(34, libraryRetractBottomInsetDp("right"))
  // Handle seat preserved: 2+8 bottom, side 0.
  assertEquals(10, libraryRetractHandleBottomPadDp(false))
  assertEquals(0, libraryRetractHandleBottomPadDp(true))
 }
 @Test fun railScrimMatchesSheet() {
  assertEquals(listOf(.16f, .06f, .20f),
   taskbarRailScrimAlphas("right"))
  assertEquals(listOf(.16f, .06f, .20f),
   taskbarRailScrimAlphas("left"))
  assertEquals(listOf(.20f, .20f),
   taskbarRailScrimAlphas("bottom"))
 }
}
