package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V128Test {
 @Test fun versionAndChangelog() {
  assertEquals(134, CURRENT_VERSION_CODE)
  assertEquals(134, changelogEntries.first().code)
  assertEquals("0.128.0", changelogEntries.first().version)
 }
 // Dock icons NOT shrunk: v125 caps intact.
 @Test fun dockIconCapsAreV125() {
  assertEquals(54f, dockIconSizeDp(7, 900, true, vertical = true), 0.01f)
  assertEquals(58f, dockIconSizeDp(5, 900, false, vertical = true), 0.01f)
 }
 // Exact extent: 7 icons at 54, divider, side dock.
 @Test fun taskbarDockExtentExact() {
  val (w, h) = taskbarDockExtentDp(7, 54f, divider = true, fused = false, vertical = true)
  assertEquals(20f + 54f * 1.10f, w, 0.01f)
  assertEquals(20f + 7 * 54f + 6f * 7 + 3f, h, 0.01f)
  val (bw, bh) = taskbarDockExtentDp(5, 54f, divider = false, fused = false, vertical = false)
  assertEquals(92f, bh, 0.01f)
  assertEquals(20f + 5 * 54f * 1.10f + 24f, bw, 0.01f)
 }
 // One clipped morph; fade inside it, never longer.
 @Test fun capsuleMorphClipped() {
  assertTrue(CAPSULE_MORPH_CLIP)
  assertEquals(260, CAPSULE_MORPH_TWEEN_MS)
  assertTrue(CAPSULE_MORPH_FADE_MS in 1..CAPSULE_MORPH_TWEEN_MS)
  assertFalse(CAPSULE_BUBBLE_NESTED_SIZE_ANIM)
 }
}
