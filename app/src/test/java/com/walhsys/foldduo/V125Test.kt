package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V125Test {
 @Test fun versionAndChangelog() {
  assertTrue(CURRENT_VERSION_CODE >= 131)
  assertTrue(changelogEntries.any {
   it.code == 131 && it.version == "0.125.0" })
 }
 // Barney videos: expand ghosted because crossfade +
 // unclipped SizeTransform + nested animateContentSize
 // stacked. Exactly one clipped morph, no fade, no
 // nested size animation may come back.
 @Test fun capsuleMorphIsOneClippedAnimation() {
  assertTrue(CAPSULE_MORPH_CLIP)
  assertEquals(CAPSULE_MORPH_TWEEN_MS, CAPSULE_MORPH_FADE_MS) // v126: fade inside clipped morph
  assertEquals(260, CAPSULE_MORPH_TWEEN_MS)
  assertFalse(CAPSULE_BUBBLE_NESTED_SIZE_ANIM)
 }
 // Diagnostics removal must not take the v114
 // full-display geometry with it.
 @Test fun fullDisplayGeometrySurvives() {
  assertEquals(1248 to 1736,
   fullDisplayWindowSizePx(1248, 1736))
  assertEquals(0x308, fullDisplayOverlayFlags(0x8))
 }
 // No diagnostics leaf in Settings tree any more,
 // and About still resolves its remaining leaves.
 @Test fun diagnosticsLeafRemoved() {
  assertNull(settingsLeaf("about", "diagnostics"))
  assertNotNull(settingsLeaf("about", "version"))
  assertNotNull(settingsLeaf("about", "default"))
  assertEquals("about" to null,
   resolveSettingsPath("about/diagnostics"))
 }
}
