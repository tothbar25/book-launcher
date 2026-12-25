package com.walhsys.foldduo

import android.view.Gravity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v151 (Barney 23 Dec 13:02 + two videos:
 *  launcher retract perfect, overlay over
 *  Amazon glitched again). Frame-dense proof:
 *  expanded card sits in the SAME frame both
 *  videos (left ~255px, right ~1035px of
 *  1080); home pill rests inset from the right
 *  edge; overlay pill lands flush/cut at the
 *  edge only after the window shrinks to mini
 *  width, and the pancake vanishes/reappears
 *  on the next shrink to 36dp. Gravity
 *  placement inset depends on window width.
 *  Fix: gravity TOP|dockside (v150, pancake
 *  visible) + window size FIXED at expanded
 *  geometry in every state, latched per
 *  surface; touchable region = capsule area
 *  only, so the fixed window eats no taps. */
class V151Test {
    // v205 Step 5: touchableRegionIsCapsuleOnly removed with
    // the buried geometry stack (its subject
    // functions are deleted; see the tombstone
    // in IslandOverlay.kt). Live cases stand.


    @Test fun fixedSizeLatchedPerSurface() {
        // First latch: expanded full-display size.
        assertEquals(1080 to 2400,
            capsuleFixedWindowSizePx(
                1080, 2400, 0, 0,
                surfaceChanged = true))
        // State changes / metrics flips without a
        // configuration change: latched size wins
        // — the window can never resize mid-morph,
        // on settle, or on a stale inner reading.
        for (reading in listOf(1768 to 2208,
                1080 to 2400, 2400 to 1080)) {
            assertEquals(1080 to 2400,
                capsuleFixedWindowSizePx(
                    reading.first, reading.second,
                    1080, 2400,
                    surfaceChanged = false))
        }
        // Real fold/rotate: re-latch new surface.
        assertEquals(1768 to 2208,
            capsuleFixedWindowSizePx(
                1768, 2208, 1080, 2400,
                surfaceChanged = true))
        // Gravity anchoring unchanged (v150).
        assertEquals(Gravity.TOP or Gravity.RIGHT,
            capsuleOverlayGravity(islandLeft = false))
        assertEquals(Gravity.TOP or Gravity.LEFT,
            capsuleOverlayGravity(islandLeft = true))
    }

    
    @Test fun exclusionStripInFixedWindow() {
        // Fixed full-display window: pancake and
        // mini exclusion are edge strips, never
        // the full window width (v150 assumed a
        // narrow pancake/mini window).
        val pancake = capsuleExclusionRects(
            phase = 2, expanded = false,
            replying = false, islandLeft = false,
            windowWidthDp = 411f,
            windowHeightDp = 914f,
            anchorTopDp = 56f, miniWidthDp = 122f)
        assertEquals(1, pancake.size)
        assertEquals(36f, pancake[0].widthDp, 0.01f)
        assertEquals(411f, pancake[0].right, 0.01f)
        assertEquals(72f, pancake[0].heightDp, 0.01f)

        val mini = capsuleExclusionRects(
            phase = 1, expanded = false,
            replying = false, islandLeft = true,
            windowWidthDp = 411f,
            windowHeightDp = 914f,
            anchorTopDp = 56f, miniWidthDp = 122f)
        assertEquals(122f, mini[0].widthDp, 0.01f)
        assertEquals(0f, mini[0].left, 0.01f)
        assertEquals(60f, mini[0].heightDp, 0.01f)
    }

    @Test fun versionAndChangelog() {
        assertTrue(CURRENT_VERSION_CODE >= 157)
        val entry = changelogEntries.first {
            it.code == 157 }
        assertEquals("0.151.0", entry.version)
        assertTrue(entry.bodyEn.contains("never resizes"))
        assertTrue(entry.bodyHu.isNotBlank())
    }
}
