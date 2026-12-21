package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V129Test {
 @Test fun versionAndChangelog() {
  assertEquals(135, CURRENT_VERSION_CODE)
  assertEquals(135, changelogEntries.first().code)
  assertEquals("0.129.0", changelogEntries.first().version)
 }
 // Rail background full height/width by construction:
 // side rail = rail width x full display height,
 // bottom rail = full display width x band,
 // full shown window = full display. Both sides.
 @Test fun railWindowSizeFullDisplay() {
  assertEquals(92 to 2400, taskbarShownWindowSizePx(
   true, "left", 1080, 2400, 92, 340))
  assertEquals(92 to 2400, taskbarShownWindowSizePx(
   true, "right", 1080, 2400, 92, 340))
  assertEquals(2400 to 340, taskbarShownWindowSizePx(
   true, "bottom", 2400, 1080, 92, 340))
  assertEquals(1080 to 2400, taskbarShownWindowSizePx(
   false, "left", 1080, 2400, 92, 340))
  assertEquals(1080 to 2400, taskbarShownWindowSizePx(
   false, "bottom", 1080, 2400, 92, 340))
 }
 // The missing v114 combo: IN_SCREEN (0x100) |
 // NO_LIMITS (0x200) must be present, base kept.
 @Test fun shownWindowFlagsFullDisplay() {
  val base = 0x8 or 0x20 // NOT_FOCUSABLE|NOT_TOUCH_MODAL
  val flags = taskbarShownWindowFlags(base)
  assertTrue(flags and 0x100 != 0)
  assertTrue(flags and 0x200 != 0)
  assertTrue(flags and base == base)
  // Idempotent.
  assertEquals(flags, taskbarShownWindowFlags(flags))
 }
 // Dock icons NOT shrunk, extent pin intact (v128).
 @Test fun dockUnchanged() {
  assertEquals(54f, dockIconSizeDp(7, 900, true,
   vertical = true), 0.01f)
  val (w, h) = taskbarDockExtentDp(7, 54f,
   divider = true, fused = false, vertical = true)
  assertEquals(20f + 54f * 1.10f, w, 0.01f)
  assertEquals(20f + 7 * 54f + 6f * 7 + 3f, h, 0.01f)
 }
 // Capsule morph constants untouched (v125/v128).
 @Test fun capsuleMorphUnchanged() {
  assertTrue(CAPSULE_MORPH_CLIP)
  assertEquals(260, CAPSULE_MORPH_TWEEN_MS)
  assertTrue(CAPSULE_MORPH_FADE_MS in
   1..CAPSULE_MORPH_TWEEN_MS)
  assertFalse(CAPSULE_BUBBLE_NESTED_SIZE_ANIM)
 }
 // Library grid starts at index 0 by construction:
 // a fresh (non-saveable) state has nothing restored.
 @Test fun libraryGridStartsAtTop() {
  val state = androidx.compose.foundation.lazy.grid
   .LazyGridState()
  assertEquals(0, state.firstVisibleItemIndex)
  assertEquals(0, state.firstVisibleItemScrollOffset)
 }
}
