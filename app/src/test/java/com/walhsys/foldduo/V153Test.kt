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

    @Test fun alphaEncodesExpanded() {
        // Distinct values: expand/minimise flip
        // is always a real params change.
        assertNotEquals(capsuleWindowAlpha(true),
            capsuleWindowAlpha(false))
        assertEquals(1f, capsuleWindowAlpha(false),
            0f)
        // Imperceptible while expanded.
        assertTrue(capsuleWindowAlpha(true) > 0.99f)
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
        // The rect the forced dispatch applies:
        // full window expanded (catcher hears
        // outside taps), pill rect minimised
        // (taps pass to the app after retract).
        val full = capsuleTouchableRectDp(
            phase = 1, expanded = true,
            islandLeft = false, windowWidthDp = 411f,
            windowHeightDp = 914f, anchorTopDp = 56f,
            miniWidthDp = 120f)
        assertEquals(0f, full.left, 0.01f)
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
        val top = changelogEntries.first()
        assertEquals("0.153.0", top.version)
        assertEquals(159, top.code)
        assertTrue(top.bodyEn.contains("outside"))
        assertTrue(top.bodyHu.isNotBlank())
    }
}
