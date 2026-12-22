package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class V140Test {
    @Test fun freshSummonStartsOffEdge() {
        // Captured at build time, before shown flips.
        assertEquals(1f, taskbarSlideInitial(
            shown = false, libraryOpen = false,
            railWindow = false))
        // Window swaps while shown never re-slide.
        assertEquals(0f, taskbarSlideInitial(
            shown = true, libraryOpen = false,
            railWindow = false))
        assertEquals(0f, taskbarSlideInitial(
            shown = true, libraryOpen = true,
            railWindow = true))
    }

    @Test fun slideOffsetsMirrorPerEdge() {
        assertEquals(104f to 0f,
            taskbarSlideOffsetDp("right", 1f))
        assertEquals(-104f to 0f,
            taskbarSlideOffsetDp("left", 1f))
        assertEquals(0f to 128f,
            taskbarSlideOffsetDp("bottom", 1f))
        assertEquals(0f to 0f,
            taskbarSlideOffsetDp("right", 0f))
        assertTrue(taskbarShownWindowRemovalDelayMs() >
            TASKBAR_SLIDE_MS)
    }

    @Test fun capsuleWindowHoldCoversMorph() {
        assertTrue(CAPSULE_WINDOW_HOLD_MS >
            CAPSULE_MORPH_TWEEN_MS)
        assertTrue(capsuleWindowHoldActive(1000L, 1340L))
        assertFalse(capsuleWindowHoldActive(1340L, 1340L))
        assertFalse(capsuleWindowHoldActive(2000L, 1340L))
    }

    @Test fun morphCrossfadeInsideBounds() {
        assertTrue(CAPSULE_MORPH_CLIP)
        // v143: crossfade removed — it co-drew
        // pill + cards in Barney's v142 video.
        assertFalse(CAPSULE_MORPH_CROSSFADE)
        assertEquals(CAPSULE_MORPH_TWEEN_MS,
            capsuleMorphContentSwapDelayMs(
                true, false))
        assertEquals(0,
            capsuleMorphContentSwapDelayMs(
                false, true))
        assertFalse(CAPSULE_BUBBLE_NESTED_SIZE_ANIM)
    }

    @Test fun taskbarDockAnchorsToMeasuredCentre() {
        // v142 frame correction: measured centre is
        // PHYSICAL (status pad included); the solver
        // subtracts the frame origin. David slab:
        // origin 28, frame height 760, reserve 24.
        val origin = 28f; val frameH = 760f
        val reserve = 24f; val dockH = 340f
        val centre = sideDockCentrePhysicalDp(
            origin, frameH, reserve, dockH, 0.4f)
        val bias = taskbarDockBiasForMeasuredCentre(
            centre, 0.4f, 0.4f, origin, frameH,
            reserve, dockH)!!
        assertEquals(centre, sideDockCentrePhysicalDp(
            origin, frameH, reserve, dockH, bias),
            0.01f)
        // Bias moved since measurement: centre
        // shifts by true travel, trigger agrees.
        val moved = taskbarDockBiasForMeasuredCentre(
            centre, 0.4f, 0.6f, origin, frameH,
            reserve, dockH)!!
        assertTrue(moved > bias)
        // No measurement = fallback.
        assertEquals(null,
            taskbarDockBiasForMeasuredCentre(
                -1f, Float.NaN, 0.4f, origin, frameH,
                reserve, dockH))
    }

    @Test fun pancakeAlphasNeverGhostTogether() {
        // v141 supersedes v140's squared curves
        // (visibility dip -> blob -> vanish, Barney
        // video): handle full by p=0.55, capsule
        // opaque to p=0.45, gone by p=0.9. See
        // V141Test for the no-dip proof.
        assertEquals(1f, capsulePancakeOutAlpha(0f))
        assertEquals(0f, capsulePancakeInAlpha(0f))
        assertEquals(0f, capsulePancakeOutAlpha(1f))
        assertEquals(1f, capsulePancakeInAlpha(1f))
        assertEquals(1f, capsulePancakeInAlpha(0.55f))
        assertEquals(1f, capsulePancakeOutAlpha(0.45f))
    }
}
