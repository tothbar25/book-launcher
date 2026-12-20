package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V127Test {
 @Test fun versionAndChangelog() {
  assertEquals(133, CURRENT_VERSION_CODE)
  assertEquals(133, changelogEntries.first().code)
  assertEquals("0.127.0", changelogEntries.first().version)
 }
 // Capsule retract root: container width must not
 // switch on expanded; at pancake progress 0 it is
 // the full expanded container whether expanded or
 // retracting, and only pancake progress shrinks
 // it to the 36dp strip. Height is a minimum.
 @Test fun capsuleContainerNeverCrushesMorph() {
  assertEquals(CAPSULE_EXPANDED_CONTAINER_WIDTH_DP,
   capsuleTransitionWidthDp(0f), 0.01f)
  assertEquals(36f, capsuleTransitionWidthDp(1f),
   0.01f)
  assertTrue(capsuleTransitionWidthDp(0.5f) >
   capsuleTransitionWidthDp(0.9f))
  assertEquals(44f,
   capsuleTransitionMinHeightDp(0f, 72f), 0.01f)
  assertEquals(72f,
   capsuleTransitionMinHeightDp(1f, 72f), 0.01f)
  assertTrue(CAPSULE_MORPH_CLIP)
 }
 // Side dock compact: 7 icons cap 46dp (was 54),
 // pill height 20+7*46+3+42 = 387dp (was 443);
 // 5 icons cap 52. Bottom caps unchanged.
 @Test fun sideDockCompactCap() {
  assertEquals(46f, dockIconSizeDp(7, 600,
   divider = true, vertical = true), 0.01f)
  assertEquals(52f, dockIconSizeDp(5, 600,
   divider = false, vertical = true), 0.01f)
  assertEquals(54f, dockIconSizeDp(7, 600,
   divider = true, vertical = false), 0.01f)
  val icon = dockIconSizeDp(7, 600, true, true)
  assertEquals(387f, taskbarDockExtentDp(7, icon,
   divider = true, fused = false,
   vertical = true).second, 0.01f)
 }
}
