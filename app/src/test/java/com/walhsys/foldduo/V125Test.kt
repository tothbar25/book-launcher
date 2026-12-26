package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V125Test {
 @Test fun versionAndChangelog() {
  assertTrue(CURRENT_VERSION_CODE >= 131)
  assertTrue(changelogEntries.any { it.code == 131 })
  assertTrue(changelogEntries.any { it.version == "0.125.0" })
 }
 // Barney videos: expand ghosted because crossfade +
 // unclipped SizeTransform + nested animateContentSize
 // stacked. Exactly one clipped morph, no fade, no
 // nested size animation may come back.
 @Test fun capsuleMorphIsOneClippedAnimation() {
  assertTrue(CAPSULE_MORPH_CLIP)
  assertFalse(CAPSULE_MORPH_CROSSFADE) // v143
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
 // v125 removed the diagnostics leaf; About still
 // resolves its remaining leaves. v206 SUPERSEDES
 // the removal half of this pin: at Barney's
 // direction (25 Dec: "Where is diagnostics?") a
 // NARROW share-only diagnostics leaf is back —
 // it surfaces the v204 DiagLog tail and nothing
 // of the old v125-era diagnostics UI returns.
 // Re-pointed in v206 with this tombstone, per
 // the v205 Step 5 test-surgery precedent.
 @Test fun diagnosticsLeafRemovedInV125RestoredShareOnlyInV206() {
  assertNotNull(settingsLeaf("about", "diagnostics"))
  assertNotNull(settingsLeaf("about", "version"))
  assertNotNull(settingsLeaf("about", "default"))
  assertEquals("about" to "diagnostics",
   resolveSettingsPath("about/diagnostics"))
 }
}
