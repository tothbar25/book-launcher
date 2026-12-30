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
  // v142: window top is the physical top in
  // EVERY phase; the anchor is constant internal
  // padding (like home), so no padding/Y flip can
  // jump or clip the morph. Sliver centre is
  // centred inside the container
  // (PANCAKE_CENTRE_OFFSET_DP), home and overlay.
  val anchor = 46
  assertEquals(0, capsuleWindowTargetTopPx(true, 1, anchor))
  assertEquals(0, capsuleWindowTargetTopPx(false, 1, anchor))
  assertEquals(0,
   capsuleWindowTargetTopPx(false, 2, anchor))
  // Sliver centre = anchor + 36 + offset = bubble
  // centre anchor + 22, exact.
  assertEquals(22f, 36f + PANCAKE_CENTRE_OFFSET_DP)
  // Never negative target (capsule never clipped
  // above the screen by the target itself).
  assertEquals(0, capsuleWindowTargetTopPx(false, 2, -10))
 }
 // Bug 1: window ownership — superseded v116:
 // capsule raised fresh above taskbar windows,
 // summon available in every state.
 @Test fun capsuleOwnershipRule() {
  assertTrue(capsuleSummonAvailable(false, false))
  assertTrue(capsuleSummonAvailable(true, false))
  assertTrue(capsuleSummonAvailable(false, true))
  assertTrue(capsuleSummonAvailable(true, true))
 }
 @Test fun sideTriggerClearsPancakeZone() {
  // Outer landscape ~412dp tall, anchor ~17dp:
  // zone bottom 89 (v141 anchor+72), centred top
  // 158 already clear.
  assertEquals(158, taskbarSideTriggerTopDp(412, 96, capsuleZoneBottomDp(17)))
  // Anchor 108 (status + max offset): zone 180,
  // centred 158 would overlap; shift to 188.
  assertEquals(188, taskbarSideTriggerTopDp(412, 96, capsuleZoneBottomDp(108)))
  // Tall inner portrait: exact centred position.
  assertEquals((800 - 96) / 2,
   taskbarSideTriggerTopDp(800, 96, capsuleZoneBottomDp(108)))
  // Trigger bottom never past surface - 8 when
  // the zone allows it.
  val top = taskbarSideTriggerTopDp(412, 96, capsuleZoneBottomDp(108))
  assertTrue(top + 96 <= 412 - 8)
  // Zone maths: anchor clamped 16..140, +72.
  assertEquals(88, capsuleZoneBottomDp(0))
  assertEquals(212, capsuleZoneBottomDp(999))
 }
 // Bug 3: bottom Library black band.
 @Test fun libraryBackdropCoversGapStrip() {
  // Window excludes band only (backdrop paints
  // the gap); visual frame gap stays 8dp via
  // insets inside the taller window.
  // v234 RE-ORACLE (deliberate, S2 — Izzy trace
  // Finding 1): exclusion is now band − 6 (the
  // dock slack), the reserve follows the pill's
  // new 2dp seat (30 + 8 = 38), and the handle
  // seat is the v111 2dp again — the window sits
  // flush on the dock surface, so no strip
  // remains for the backdrop to cover.
  assertEquals(128, libraryBottomExclusionDp(134))
  assertEquals(8, LIBRARY_FRAME_GAP_DP)
  // Content inset 72+8 keeps tiles at v111 spot.
  // v207 S7 RE-POINT (deliberate, Finding C):
  // the reserve is now the handle pill's real
  // seat, 38+8 = 46 — see V207Test. The v112
  // window/backdrop assertions below stand.
  // v234: seat 30+8 = 38 (see V234Test).
  assertEquals(38, libraryRetractBottomInsetDp("bottom"))
  assertEquals(34, libraryRetractBottomInsetDp("left"))
  assertEquals(34, libraryRetractBottomInsetDp("right"))
  // Handle seat: v234 — 2 bottom, side 0.
  assertEquals(2, libraryRetractHandleBottomPadDp(false))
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
