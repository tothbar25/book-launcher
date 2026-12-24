package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v153: overlay tap-outside retract (Barney
 *  23 Dec 14:50). Region mode: identical-
 *  params updateViewLayout never forced the
 *  insets dispatch, region stayed pill-sized
 *  expanded. Fallback column could not see
 *  outside taps. Fix: alpha encodes expanded
 *  (real params change, geometry untouched)
 *  + FLAG_WATCH_OUTSIDE_TOUCH/ACTION_OUTSIDE
 *  guarded retract. */
class V153Test {

    @Test fun alphaFlipRemovedV160() {
        // v160: the alpha flip served the deleted
        // touchable region; geometry no longer
        // flips anything at expand/minimise —
        // window Y is the anchor in every state.
        for (kind in CapsuleWindowKind.values()) {
            if (kind == CapsuleWindowKind.Hidden)
                continue
            val (_, _, y) = capsuleExactWindowDimsDp(
                kind, 90f, 132f, 359f, 300f, 700f,
                0f, 0f, 411f, 900f)
            // v162: y = anchor - constant slack.
            assertEquals(76f, y, 0.01f)
        }
        assertEquals(CAPSULE_OVERLAY_TOP_SLACK_DP,
            CAPSULE_OVERLAY_TOP_PADDING_DP, 0f)
    }

    @Test fun outsideTouchRetractGuard() {
        assertTrue(capsuleOutsideTouchRetracts(
            phase = 1, expanded = true,
            replyEditing = false))
        // Reply typing exempt.
        assertFalse(capsuleOutsideTouchRetracts(
            1, expanded = true, replyEditing = true))
        // Minimised/pancake/hidden: outside taps
        // belong to the app, never retract.
        assertFalse(capsuleOutsideTouchRetracts(
            1, expanded = false, replyEditing = false))
        assertFalse(capsuleOutsideTouchRetracts(
            2, expanded = true, replyEditing = false))
        assertFalse(capsuleOutsideTouchRetracts(
            0, expanded = true, replyEditing = false))
    }

    @Test fun expandedRegionFullMinimisedPill() {
        // v156: card column expanded (outside
        // taps retract via ACTION_OUTSIDE and
        // reach the app), pill rect minimised.
        val full = capsuleTouchableRectDp(
            phase = 1, expanded = true,
            islandLeft = false, windowWidthDp = 411f,
            windowHeightDp = 914f, anchorTopDp = 56f,
            miniWidthDp = 120f)
        assertEquals(411f - 359f, full.left, 0.01f)
        assertEquals(411f, full.right, 0.01f)
        assertEquals(914f, full.bottom, 0.01f)
        val pill = capsuleTouchableRectDp(
            phase = 1, expanded = false,
            islandLeft = false, windowWidthDp = 411f,
            windowHeightDp = 914f, anchorTopDp = 56f,
            miniWidthDp = 120f)
        assertEquals(411f - 120f, pill.left, 0.01f)
        assertEquals(411f, pill.right, 0.01f)
        assertTrue(pill.bottom < 200f)
    }

    @Test fun versionAndChangelog() {
        assertTrue(CURRENT_VERSION_CODE >= 159)
        val top = changelogEntries.first {
            it.code == 159 }
        assertEquals("0.153.0", top.version)
        assertTrue(top.bodyEn.contains("outside"))
        assertTrue(top.bodyHu.isNotBlank())
    }
}
