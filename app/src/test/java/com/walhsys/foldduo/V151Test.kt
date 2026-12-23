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

    @Test fun touchableRegionIsCapsuleOnly() {
        // Cover window 411x914dp, anchor 56dp,
        // mini pill 122dp wide.
        val mini = capsuleTouchableRectDp(
            phase = 1, expanded = false,
            islandLeft = false,
            windowWidthDp = 411f,
            windowHeightDp = 914f,
            anchorTopDp = 56f, miniWidthDp = 122f)
        // Pill rect flush to the window's dock
        // edge (= physical edge under gravity),
        // nothing else touchable.
        assertEquals(411f, mini.right, 0.01f)
        assertEquals(122f, mini.widthDp, 0.01f)
        assertEquals(56f, mini.top, 0.01f)
        assertEquals(60f, mini.heightDp, 0.01f)

        val miniLeft = capsuleTouchableRectDp(
            phase = 1, expanded = false,
            islandLeft = true,
            windowWidthDp = 411f,
            windowHeightDp = 914f,
            anchorTopDp = 56f, miniWidthDp = 122f)
        assertEquals(0f, miniLeft.left, 0.01f)
        assertEquals(122f, miniLeft.right, 0.01f)

        // Pancake: 36x72 strip at the edge.
        val pancake = capsuleTouchableRectDp(
            phase = 2, expanded = false,
            islandLeft = false,
            windowWidthDp = 411f,
            windowHeightDp = 914f,
            anchorTopDp = 56f, miniWidthDp = 122f)
        assertEquals(36f, pancake.widthDp, 0.01f)
        assertEquals(72f, pancake.heightDp, 0.01f)
        assertEquals(411f, pancake.right, 0.01f)

        // Expanded: visible card column only
        // (v156; tap-outside via ACTION_OUTSIDE).
        val expanded = capsuleTouchableRectDp(
            phase = 1, expanded = true,
            islandLeft = false,
            windowWidthDp = 411f,
            windowHeightDp = 914f,
            anchorTopDp = 56f, miniWidthDp = 122f)
        assertEquals(359f, expanded.widthDp, 0.01f)
        assertEquals(411f, expanded.right, 0.01f)
        assertEquals(56f, expanded.top, 0.01f)
        assertEquals(914f, expanded.bottom, 0.01f)

        // Hidden: empty — eats nothing.
        val hidden = capsuleTouchableRectDp(
            phase = 0, expanded = false,
            islandLeft = false,
            windowWidthDp = 411f,
            windowHeightDp = 914f,
            anchorTopDp = 56f, miniWidthDp = 122f)
        assertEquals(0f, hidden.widthDp, 0.01f)
        assertEquals(0f, hidden.heightDp, 0.01f)

        // Stale inner-width window on cover
        // (674dp): rect stays on the window's
        // dock edge, which gravity keeps on the
        // physical edge; excess hangs inward.
        val stale = capsuleTouchableRectDp(
            phase = 1, expanded = false,
            islandLeft = false,
            windowWidthDp = 674f,
            windowHeightDp = 914f,
            anchorTopDp = 56f, miniWidthDp = 122f)
        assertEquals(674f, stale.right, 0.01f)
        assertEquals(122f, stale.widthDp, 0.01f)

        // Undo pill widens/heightens from the
        // same edge and anchor.
        val undo = capsuleTouchableRectDp(
            phase = 2, expanded = false,
            islandLeft = false,
            windowWidthDp = 411f,
            windowHeightDp = 914f,
            anchorTopDp = 56f, miniWidthDp = 122f,
            undoWidthDp = 180f, undoHeightDp = 112f)
        assertEquals(180f, undo.widthDp, 0.01f)
        assertEquals(112f, undo.heightDp, 0.01f)
        assertEquals(411f, undo.right, 0.01f)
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
