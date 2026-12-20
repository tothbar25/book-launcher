package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V126Test {
 @Test fun versionAndChangelog() {
  assertEquals(132, CURRENT_VERSION_CODE)
  assertEquals(132, changelogEntries.first().code)
  assertEquals("0.126.0", changelogEntries.first().version)
 }
 // Barney video/screenshot: Library open beside the
 // taskbar stretched the side dock pill to most of
 // the rail height, icons spaced down a huge
 // background. The dock surface is now requiredSize
 // to this exact intrinsic extent (home DockBar
 // wrap size), so window geometry cannot stretch it.
 @Test fun sideDockExtentIsIntrinsic() {
  // 5 pinned + 2 recents, divider, separate search:
  // height 20 + 7*54 + 3 + 6*7 gaps = 443
  val (w, h) = taskbarDockExtentDp(7, 54f,
   divider = true, fused = false, vertical = true)
  assertEquals(20f + 54f * 1.10f, w, 0.01f)
  assertEquals(443f, h, 0.01f)
  // No recents/divider: 20 + 5*58 + 6*4 = 334
  assertEquals(334f, taskbarDockExtentDp(5, 58f,
   divider = false, fused = false,
   vertical = true).second, 0.01f)
  // Fused adds divider + 78dp section + 2 gaps.
  assertEquals(334f + 3f + 78f + 12f,
   taskbarDockExtentDp(5, 58f, divider = false,
    fused = true, vertical = true).second, 0.01f)
 }
 // Retract pop: fade must run with the clipped
 // size morph, never unclipped, never absent.
 @Test fun capsuleRetractIsSmoothMorph() {
  assertTrue(CAPSULE_MORPH_CLIP)
  assertEquals(260, CAPSULE_MORPH_FADE_MS)
  assertEquals(CAPSULE_MORPH_TWEEN_MS,
   CAPSULE_MORPH_FADE_MS)
  assertFalse(CAPSULE_BUBBLE_NESTED_SIZE_ANIM)
 }
 @Test fun bottomDockExtentIsIntrinsic() {
  val (w, h) = taskbarDockExtentDp(7, 54f,
   divider = true, fused = false, vertical = false)
  assertEquals(92f, h, 0.01f)
  assertEquals(20f + 7 * 54f * 1.10f + 3f + 42f,
   w, 0.01f)
 }
}
