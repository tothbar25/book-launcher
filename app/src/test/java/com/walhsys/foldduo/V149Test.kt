package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v149 (Barney video + verdict: no capsule
 *  pancake over Amazon, misplaced; notification
 *  capsule mid-screen cut in half). Root cause:
 *  capsule window sized/placed from
 *  maximumWindowMetrics (largest display/
 *  orientation — inner while on cover) with
 *  explicit TOP|LEFT x, so mini/pancake landed
 *  off the cover screen and expanded was
 *  inner-width with the root offset shifting
 *  the cover-width root mid-screen. Fix: current
 *  display bounds only, one source for expanded
 *  size, window x, surface and root offset.
 *  Real widths: cover 1080px @2.625 = 411.4dp,
 *  inner 1768px, slab portrait 1080x2400. */
class V149Test {

    // display px, density, label
    private val displays = listOf(
        Triple(1080, 2.625f, "cover"),
        Triple(1768, 2.625f, "inner"),
        Triple(1080, 2.75f, "slab portrait"),
        Triple(2400, 2.75f, "slab landscape"),
        Triple(2208, 2.625f, "inner landscape"))

    private fun dpPx(dp: Float, density: Float) =
        (dp * density).toInt()

    @Test fun currentBoundsWinOverFallback() {
        assertEquals(1080 to 1708,
            capsuleDisplaySizePx(1080, 1708, 1768, 2208))
        assertEquals(1768 to 2208,
            capsuleDisplaySizePx(0, 0, 1768, 2208))
        assertEquals(1080 to 2400,
            capsuleDisplaySizePx(1080, 2400, 2400, 1080))
    }

    @Test fun pancakeVisibleAtEdgeBothSides() {
        for ((display, density, label) in displays) {
            val pancake = dpPx(36f, density)
            for (left in listOf(false, true)) {
                val x = capsuleOverlayWindowXPx(
                    display, pancake, left)
                assertTrue("$label left=$left x=$x",
                    x >= 0 && x + pancake <= display)
                assertEquals(if (left) 0 else display,
                    capsuleOverlayAnchorEdgePx(
                        display, pancake, left))
                // Root dock edge = physical edge.
                val rootEdge = x +
                    capsuleOverlayRootOffsetXPx(
                        display, pancake, left) +
                    if (left) 0 else display
                assertEquals(if (left) 0 else display,
                    rootEdge)
            }
        }
    }

    @Test fun expandedFullyOnScreenNoOffset() {
        for ((display, _, _) in displays) {
            for (left in listOf(false, true)) {
                assertEquals(0, capsuleOverlayWindowXPx(
                    display, display, left))
                assertEquals(0,
                    capsuleOverlayRootOffsetXPx(
                        display, display, left))
                assertEquals(0f, capsuleRootOffsetXDp(
                    display.toFloat(), display.toFloat(),
                    left), 0.001f)
            }
        }
    }

    @Test fun miniAnchoredDockEdgeRealWidths() {
        for ((display, density, label) in displays) {
            // Intent pill 176dp, mini rail 92dp,
            // expanded container 359dp window hold.
            for (windowDp in listOf(176f, 92f, 359f)) {
                val window = dpPx(windowDp, density)
                    .coerceAtMost(display)
                for (left in listOf(false, true)) {
                    val x = capsuleOverlayWindowXPx(
                        display, window, left)
                    assertTrue("$label $windowDp $left",
                        x >= 0 && x + window <= display)
                    assertEquals(
                        if (left) 0 else display,
                        capsuleOverlayAnchorEdgePx(
                            display, window, left))
                    val rootX = x +
                        capsuleOverlayRootOffsetXPx(
                            display, window, left)
                    assertEquals(if (left) 0
                        else display - display, rootX)
                }
            }
        }
    }

    @Test fun coverRegressionMaxBoundsWouldVanish() {
        // The v148 numbers: cover 1080, inner max
        // 1768, pancake 36dp@2.625 = 94px.
        val pancake = dpPx(36f, 2.625f)
        val badX = capsuleOverlayWindowXPx(
            1768, pancake, islandLeft = false)
        assertTrue("v148 pancake off cover",
            badX >= 1080)
        val goodX = capsuleOverlayWindowXPx(
            1080, pancake, islandLeft = false)
        assertEquals(1080 - pancake, goodX)
        // Expanded v148: window 1768, root 1080,
        // offset +688px shifted card mid-screen.
        assertEquals(688,
            capsuleOverlayRootOffsetXPx(
                1080, 1768, islandLeft = false))
        assertEquals(0,
            capsuleOverlayRootOffsetXPx(
                1080, 1080, islandLeft = false))
    }

    @Test fun versionAndChangelog() {
        assertTrue(CURRENT_VERSION_CODE >= 155)
        val top = changelogEntries.first {
            it.code == 155 }
        assertEquals("0.149.0", top.version)
        assertEquals(155, top.code)
        assertTrue(top.bodyEn.contains("cover"))
        assertTrue(top.bodyHu.isNotBlank())
    }
}
