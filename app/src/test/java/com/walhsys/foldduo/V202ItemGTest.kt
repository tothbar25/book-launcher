package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v202 Item G — stack geometry (Barney
 *  14:49 screenshots: the expanded overlay
 *  stack ran off the bottom edge, lowest For
 *  now card cut mid-body, no internal scroll;
 *  differential audit §3: the cap's inputs
 *  mixed coordinate systems — DisplayManager
 *  physical height vs the recorded anchor
 *  from home's composition, possibly another
 *  display/posture/density). The cap now
 *  binds to the SHEET's own measured geometry
 *  (CapsuleRoot measures its real height and
 *  the stack's real top inside the sheet
 *  composition; capsuleMeasuredStackGeometry
 *  chooses). Pins: the measured pair wins
 *  when it describes the full-height sheet;
 *  the host pair survives only as the
 *  pre-layout / small-window fallback; and
 *  an over-tall stack (4+ cards: live +
 *  normal bubbles + two For now types) BINDS
 *  — cap below content height, so the column
 *  scrolls internally (CapsuleExpanded
 *  Bubbles enables scroll exactly when
 *  content exceeds the cap) — at anchor
 *  extremes, with the stack's bottom never
 *  past the sheet's visible bottom. Pure. */
class V202ItemGTest {

    // An over-tall stack: live bubble + normal
    // bubble + two For now plan cards + gaps,
    // at media/call card heights — taller than
    // the visible space below the anchor in
    // every geometry tested here (worst case:
    // side dock's 8dp reserve at a 16dp top
    // leaves 776dp).
    private val overTallContentDp = 900f

    @Test fun measuredPairWinsOnTheSheet() {
        val (h, t) = capsuleMeasuredStackGeometry(
            measuredHeightDp = 800f,
            measuredTopDp = 132f,
            hostHeightDp = 915,
            hostTopDp = 72f)
        assertEquals(800, h)
        assertEquals(132f, t!!, 0.001f)
    }

    @Test fun hostPairIsOnlyTheFallback() {
        // Before the sheet's first layout the
        // measurement is missing (0 / -1): the
        // v200 host inputs carry that frame.
        val (h1, t1) = capsuleMeasuredStackGeometry(
            measuredHeightDp = 0f,
            measuredTopDp = -1f,
            hostHeightDp = 915,
            hostTopDp = 72f)
        assertEquals(915, h1)
        assertEquals(72f, t1!!, 0.001f)
        // A stale measurement from the SMALL
        // window (root no taller than a resting
        // pill) must not shrink the cap either.
        val (h2, t2) = capsuleMeasuredStackGeometry(
            measuredHeightDp = 118f,
            measuredTopDp = 14f,
            hostHeightDp = 915,
            hostTopDp = 72f)
        assertEquals(915, h2)
        assertEquals(72f, t2!!, 0.001f)
    }

    @Test fun overTallStackBindsAtAnchorExtremes() {
        // Sheet visible height 800dp; the
        // stack's real top at its extremes
        // (hard under the status bar, and far
        // down a tall anchor). Bottom dock
        // (reserve 118) and side dock (8).
        for (dock in listOf("bottom", "left")) {
            for (top in listOf(16f, 140f, 300f)) {
                val (h, t) =
                    capsuleMeasuredStackGeometry(
                        measuredHeightDp = 800f,
                        measuredTopDp = top,
                        hostHeightDp = 915,
                        hostTopDp = 72f)
                val cap =
                    capsuleExpandedMaxHeightDp(
                        dock, h!!, t!!)
                assertTrue(
                    "cap must bind (scroll) for " +
                        "dock=$dock top=$top",
                    cap < overTallContentDp)
                assertTrue(
                    "stack bottom must stay on " +
                        "the sheet for dock=$dock " +
                        "top=$top",
                    t + cap <= 800f + 0.001f)
            }
        }
    }

    @Test fun staleHostPairOvershootsWhereMeasuredBinds() {
        // The pre-v202 fault, documented: the
        // stack actually sits at top=300 on an
        // 800dp sheet, but the cap is computed
        // from the stale host pair (inner-
        // display height 915, recorded top 72):
        // the column is allowed 725dp and its
        // bottom lands at 1025 — 225dp past
        // the visible bottom, scroll never
        // engaging on the real overflow.
        val staleCap = capsuleExpandedMaxHeightDp(
            "bottom", 915, 72f)
        assertTrue(300f + staleCap > 800f)
        // The measured pair for the same stack:
        // binds, scrolls, bottom on the sheet.
        val (h, t) = capsuleMeasuredStackGeometry(
            measuredHeightDp = 800f,
            measuredTopDp = 300f,
            hostHeightDp = 915,
            hostTopDp = 72f)
        val cap = capsuleExpandedMaxHeightDp(
            "bottom", h!!, t!!)
        assertTrue(cap < overTallContentDp)
        assertTrue(t + cap <= 800f + 0.001f)
    }
}
