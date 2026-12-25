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
    // v205 Step 5: the four explicit-X placement cases removed with
    // the buried geometry stack (its subject
    // functions are deleted; see the tombstone
    // in IslandOverlay.kt). Live cases stand.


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
