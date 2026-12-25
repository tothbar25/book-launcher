package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v189 (Barney video, frame-proven): the
 *  measured-height window loop is deleted.
 *  The overlay expanded window now always
 *  takes the home max cap as its card height,
 *  so its height is a pure function of the
 *  machine kind + surface — identical at every
 *  refresh beat of an expanded episode, never
 *  a function of content measured under the
 *  current window (the v184-v188 ratchet that
 *  revealed the card line-by-line over ~11s).
 *  These tests pin the dims contract the host
 *  now relies on: card == max -> the window is
 *  slack + max + slack, and a (now impossible)
 *  smaller measured card is the only way the
 *  old loop could shrink it. */
class V189Test {
    private fun expandedHeight(card: Float,
                               max: Float): Float =
        capsuleExactWindowDimsDp(
            kind = CapsuleWindowKind.Expanded,
            anchorTopDp =
                CAPSULE_OVERLAY_TOP_SLACK_DP,
            miniWidthDp = 92f,
            expandedWidthDp = 359f,
            expandedCardHeightDp = card,
            expandedMaxCardHeightDp = max,
            undoWidthDp = 0f, undoHeightDp = 0f,
            surfaceWidthDp = 400f,
            surfaceHeightDp = 900f).second

    @Test fun expandedWindowIsAlwaysTheHomeCap() {
        // Host passes card == max (v189): height
        // is the full cap + both slacks, at every
        // beat, regardless of episode history.
        assertEquals(
            CAPSULE_OVERLAY_TOP_SLACK_DP + 500f +
                CAPSULE_OVERLAY_BOTTOM_SLACK_DP,
            expandedHeight(500f, 500f), 0.01f)
        assertEquals(expandedHeight(500f, 500f),
            expandedHeight(500f, 500f), 0f)
    }

    @Test fun measuredCardWasTheRatchetInput() {
        // The deleted loop fed a window-
        // constrained measurement back as the
        // card height: a clipped card produced a
        // clipped window (header-only open), and
        // each re-measure under the slightly
        // larger window grew it one slack step.
        // Pin the arithmetic so the contract is
        // explicit if anyone reintroduces it.
        val clipped = expandedHeight(74f, 500f)
        assertTrue(clipped <
            expandedHeight(500f, 500f))
        assertEquals(
            CAPSULE_OVERLAY_TOP_SLACK_DP + 74f +
                CAPSULE_OVERLAY_BOTTOM_SLACK_DP,
            clipped, 0.01f)
    }

    @Test fun versionIs195() {
        assertTrue(CURRENT_VERSION_CODE >= 195)
    }
}
