package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v190 (investigation 2026-12-25, frame-
 *  measured): the overlay expand/retract is
 *  rebuilt on the pancake's technique — one
 *  Animatable driving a graphicsLayer scale
 *  of natural-size content, anchored at the
 *  dock-edge top corner. These tests pin the
 *  scale arithmetic the rebuild stands on:
 *  at progress 0 the expanded content sits at
 *  exactly the minimised content's bounds
 *  (where the pill then lands, same corner —
 *  no gap, no slide), at progress 1 it is at
 *  natural size (scale exactly 1, so settled
 *  rendering is pixel-identical to no layer),
 *  the interpolation is monotonic between,
 *  and an unmeasured axis never scales (the
 *  first-frame / first-episode guard — and
 *  the reason the v189 measured-height loop
 *  cannot recur: these sizes feed a layer
 *  transform only, never layout or window). */
class V190Test {
    @Test fun endpointsAreExact() {
        // Pill 200x44 inside a 700x400 stack.
        assertEquals(200f / 700f,
            capsuleOverlayTransformScale(200, 700, 0f),
            0.0001f)
        assertEquals(44f / 400f,
            capsuleOverlayTransformScale(44, 400, 0f),
            0.0001f)
        assertEquals(1f,
            capsuleOverlayTransformScale(200, 700, 1f),
            0f)
        assertEquals(1f,
            capsuleOverlayTransformScale(44, 400, 1f),
            0f)
    }

    @Test fun interpolationIsMonotonic() {
        var prev = 0f
        for (i in 0..20) {
            val s = capsuleOverlayTransformScale(
                200, 700, i / 20f)
            assertTrue(s >= prev)
            assertTrue(s in (200f / 700f)..1f)
            prev = s
        }
    }

    @Test fun unmeasuredAxisNeverScales() {
        assertEquals(1f,
            capsuleOverlayTransformScale(0, 700, 0f), 0f)
        assertEquals(1f,
            capsuleOverlayTransformScale(200, 0, 0f), 0f)
        assertEquals(1f,
            capsuleOverlayTransformScale(0, 0, 0.5f), 0f)
    }

    @Test fun progressIsClamped() {
        assertEquals(
            capsuleOverlayTransformScale(200, 700, 0f),
            capsuleOverlayTransformScale(200, 700, -0.5f),
            0f)
        assertEquals(1f,
            capsuleOverlayTransformScale(200, 700, 1.5f),
            0f)
    }

    @Test fun versionIs196() {
        assertTrue(CURRENT_VERSION_CODE >= 196)
    }
}
