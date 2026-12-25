package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v142 (Barney 22 Dec, second failure on both):
 *  (1) capsule retract bugs ONLY in the overlay,
 *  home fine — clean overlay rework, one window
 *  geometry driver, constant anchor padding;
 *  (2) taskbar dock LOWER than home dock on the
 *  Fold (top ~13% home vs ~18% overlay, search
 *  unmoved) — v140 solver double-counted the
 *  status pad. These tests prove the state
 *  machine holds every shrink path and the
 *  shared-frame maths lands centre/top/search
 *  exactly on home, Fold-like and slab-like. */
class V142Test {

    // ---- capsule window geometry driver ----
    // v205 Step 5: the geometry-DRIVER cases
    // that stood here (freshWindowStartsAt
    // VisualGeometry, everyShrinkPathHolds
    // UntilMorphEnd, interruptAndReverseNever
    // ShrinkEarly + their step helper) are
    // REMOVED with the buried geometry stack
    // (CapsuleWindowGeometry & its driver are
    // deleted; the applier sequence rules they
    // modelled are pinned in V205Test). The
    // shared-frame maths cases below survive:
    // their subjects (capsuleWindowTargetTopPx,
    // capsuleExclusionRects) are live.

    @Test fun windowTopIsPhysicalTopEveryPhase() {
        // Anchor is constant internal padding; the
        // window itself never moves vertically, so
        // shrink/grow cannot jump/clip content.
        for (phase in 0..2) for (expanded in
                listOf(false, true))
            assertEquals(0, capsuleWindowTargetTopPx(
                expanded, phase, 120))
        // Exclusion rect sits at the anchor inside
        // the taller window, bubble/handle only.
        val mini = capsuleExclusionRects(1, false,
            false, false, 92f, 40f + 60f, 40f)
        assertEquals(40f, mini[0].top, 0.01f)
        assertEquals(60f, mini[0].heightDp, 0.01f)
        val pancake = capsuleExclusionRects(2, false,
            false, false, 36f, 40f + 72f, 40f)
        assertEquals(40f, pancake[0].top, 0.01f)
        assertEquals(72f, pancake[0].heightDp, 0.01f)
    }

    // ---- taskbar shared frame ----

    /** Home centre/top/search for a surface, then
     *  the taskbar copy solved from the measured
     *  centre must land on exactly the same
     *  centre, top and search bottom. */
    private fun assertExactCopy(
            physicalHeightDp: Float,
            statusDp: Float, navDp: Float,
            bottomReserveDp: Float,
            dockHeightDp: Float, bias: Float,
            postureInsetDp: Float = 0f) {
        val origin = taskbarFrameOriginDp(
            statusDp, navDp, 0f, 0f)
        assertEquals(statusDp, origin.first, 0.01f)
        assertEquals(navDp, origin.second, 0.01f)
        val frameH = physicalHeightDp -
            origin.first - origin.second
        val reserve = bottomReserveDp + postureInsetDp
        // Home (BiasAlignment rail in status/nav
        // padded box; centre recorded physical).
        val homeCentre = sideDockCentrePhysicalDp(
            origin.first, frameH, reserve,
            dockHeightDp, bias)
        val homeTop = homeCentre - dockHeightDp / 2f
        val homeSearchBottomOffset = navDp +
            SIDE_PILL_BOTTOM_DP + postureInsetDp
        // Taskbar copy: pads from recorded frame
        // minus measured window offset (full-display
        // window: offset 0; clamped window: offset
        // = status/nav — origin must be invariant).
        for ((winTop, winGap) in listOf(
                0f to 0f, statusDp to navDp)) {
            val pads = taskbarPadsDp(statusDp, navDp,
                winTop, winGap)
            val o = taskbarFrameOriginDp(statusDp,
                navDp, winTop, winGap)
            assertEquals(origin.first, o.first, 0.01f)
            assertEquals(origin.second, o.second,
                0.01f)
            val solved = taskbarDockBiasForMeasuredCentre(
                homeCentre, bias, bias, o.first,
                frameH, reserve, dockHeightDp)!!
            val copyCentre = sideDockCentrePhysicalDp(
                o.first, frameH, reserve,
                dockHeightDp, solved)
            assertEquals(homeCentre, copyCentre, 0.01f)
            assertEquals(homeTop,
                copyCentre - dockHeightDp / 2f, 0.01f)
            // Search pill: bottom-anchored inside
            // the padded frame.
            val copySearchBottomOffset = winGap +
                pads.second + SIDE_PILL_BOTTOM_DP +
                postureInsetDp
            assertEquals(homeSearchBottomOffset,
                copySearchBottomOffset, 0.01f)
        }
        // The v140 solver landed exactly one status
        // pad low; the fixed one must not.
        if (statusDp > 0f) {
            val solved = taskbarDockBiasForMeasuredCentre(
                homeCentre, bias, bias, origin.first,
                frameH, reserve, dockHeightDp)!!
            assertTrue(kotlin.math.abs(
                sideDockCentrePhysicalDp(origin.first,
                    frameH, reserve, dockHeightDp,
                    solved) - (homeCentre + statusDp)) >
                statusDp / 2f)
        }
    }

    @Test fun foldLikeTaskbarCopyIsExact() {
        // Barney Fold inner-ish: tall surface,
        // status pad is the ~5%-of-height shift in
        // his screenshots, separate search pill.
        assertExactCopy(
            physicalHeightDp = 730f, statusDp = 40f,
            navDp = 24f, bottomReserveDp = 124f,
            dockHeightDp = 443f, bias = -0.35f)
        // Moved dock + posture reserve included.
        assertExactCopy(
            physicalHeightDp = 730f, statusDp = 40f,
            navDp = 24f, bottomReserveDp = 124f,
            dockHeightDp = 300f, bias = 0.55f,
            postureInsetDp = 80f)
    }

    @Test fun slabLikeTaskbarCopyIsExact() {
        // David slab: dock set low, fused/hidden
        // search reserve, smaller status pad.
        assertExactCopy(
            physicalHeightDp = 820f, statusDp = 28f,
            navDp = 20f, bottomReserveDp = 24f,
            dockHeightDp = 340f, bias = 0.4f)
        assertExactCopy(
            physicalHeightDp = 760f, statusDp = 24f,
            navDp = 48f, bottomReserveDp = 124f,
            dockHeightDp = 443f, bias = -0.85f)
        // Status inset reads 0 (hidden status bar):
        // still exact, no phantom pad.
        assertExactCopy(
            physicalHeightDp = 800f, statusDp = 0f,
            navDp = 24f, bottomReserveDp = 124f,
            dockHeightDp = 400f, bias = -0.35f)
    }

    @Test fun biasChangeSinceMeasurementAgrees() {
        // Settings slider moved after home recorded
        // the centre: copy and trigger shift by the
        // same true travel.
        val origin = 40f; val frameH = 666f
        val reserve = 124f; val dockH = 443f
        val measured = sideDockCentrePhysicalDp(
            origin, frameH, reserve, dockH, -0.35f)
        val solved = taskbarDockBiasForMeasuredCentre(
            measured, -0.35f, 0.2f, origin, frameH,
            reserve, dockH)!!
        val copyCentre = sideDockCentrePhysicalDp(
            origin, frameH, reserve, dockH, solved)
        val triggerCentre = sideDockTriggerCentreDp(
            frameH.toInt(), 0.2f,
            bottomReserveDp = reserve.toInt(),
            dockHeightDp = dockH,
            measuredCentreDp = measured,
            measuredBias = -0.35f)
        assertEquals(triggerCentre, copyCentre, 0.5f)
        assertEquals(sideDockCentrePhysicalDp(
            origin, frameH, reserve, dockH, 0.2f),
            copyCentre, 0.01f)
    }

    @Test fun oneSurfacePredicateForAllDependents() {
        // Exact and near (activity/service basis)
        // match; swapped and far never do.
        assertTrue(dockSurfaceMatches(800, 730,
            800, 730))
        assertTrue(dockSurfaceMatches(800, 730,
            800, 706))
        assertFalse(dockSurfaceMatches(800, 730,
            730, 800))
        assertFalse(dockSurfaceMatches(800, 730,
            400, 900))
        assertFalse(dockSurfaceMatches(0, 0, 800, 730))
    }
}
