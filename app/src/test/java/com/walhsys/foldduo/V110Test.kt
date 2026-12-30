package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V110Test {
 // Barney 15:19: home bubble top 46px, over Downloads
 // 156px — exactly 110px (one status bar) lower.
 @Test fun expandedAnchorLandsOnHomePixels() {
  val anchor=46; val offset=110
  // Expanded window Y=-110 (NO_LIMITS honoured),
  // frame top physical 0, internal padding anchor.
  assertEquals(0, capsuleOverlayWindowYPx(true,anchor,offset))
  assertEquals(anchor, 0+anchor)
  // Minimised/pancake physical top = anchor.
  assertEquals(anchor, capsuleOverlayWindowYPx(false,anchor,offset))
 }
 @Test fun frameOffsetGuardNoRunaway() {
  assertEquals(110, capsuleFrameOffsetAccepted(156,46,0))
  // Clamped negative-Y reading rejected.
  assertEquals(110, capsuleFrameOffsetAccepted(110,-110,110))
  assertEquals(110, capsuleFrameOffsetAccepted(0,-110,110))
  assertEquals(0, capsuleFrameOffsetAccepted(9999,0,0))
 }
 @Test fun pancakeGesture() {
  assertEquals(PancakeGesture.Summon, pancakeGestureAction(0f,0f,100,false,true))
  assertEquals(PancakeGesture.Summon, pancakeGestureAction(-20f,0f,100,false,false))
  assertEquals(PancakeGesture.Summon, pancakeGestureAction(20f,0f,100,true,false))
  assertEquals(PancakeGesture.Dismiss, pancakeGestureAction(0f,0f,600,false,true))
  assertEquals(PancakeGesture.None, pancakeGestureAction(30f,40f,100,false,true))
 }
 @Test fun libraryGapAboveSearchPill() {
  // v112 supersedes: window excludes band only,
  // opaque backdrop covers the 8dp gap strip
  // (excluding it showed a black app strip);
  // content/handle insets keep the visual gap.
  // v234 RE-ORACLE (deliberate, S2 — Izzy trace
  // Finding 1): the window now excludes band − 6
  // (the dock slack), landing flush on the dock
  // surface's top edge; the v112 strip has no
  // band segment left to show through.
  assertEquals(104, libraryBottomExclusionDp(taskbarBottomBandDp(0f)))
  assertEquals(128, libraryBottomExclusionDp(taskbarBottomBandDp(24f)))
  assertEquals(8, LIBRARY_FRAME_GAP_DP)
 }
}
