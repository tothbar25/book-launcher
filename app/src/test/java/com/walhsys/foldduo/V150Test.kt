package com.walhsys.foldduo

import android.view.Gravity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v150 (Barney video 23 Dec 12:27: home
 *  capsule correct top-right; over Amazon only
 *  the mid-edge taskbar sliver, no pancake —
 *  v149 currentWindowMetrics fix did not land:
 *  service-context metrics still describe the
 *  larger inner surface on cover, so explicit
 *  x placed mini/pancake off-screen again).
 *  Fix: gravity-anchored window (TOP|RIGHT /
 *  TOP|LEFT, x=0, like the taskbar trigger
 *  visible in the same video), root fills the
 *  window, edge-anchored content — placement
 *  uses NO display-width reading at all. */
class V150Test {

    @Test fun gravityAnchorsDockEdge() {
        assertEquals(Gravity.TOP or Gravity.RIGHT,
            capsuleOverlayGravity(islandLeft = false))
        assertEquals(Gravity.TOP or Gravity.LEFT,
            capsuleOverlayGravity(islandLeft = true))
    }

    @Test fun dockEdgeInvariantAnyWindowWidth() {
        // Cover 1080, inner 1768, slab 1080/2400.
        // Window widths: pancake 36dp, mini rail,
        // intent pill 176dp, expanded container
        // 359dp, and a stale inner-width expanded
        // window on cover — dock edge is the
        // physical edge in every case because
        // gravity, not width maths, places it.
        for (display in listOf(1080, 1768, 2400)) {
            for (left in listOf(false, true)) {
                assertEquals(if (left) 0 else display,
                    capsuleOverlayDockEdgePx(
                        display, left))
            }
        }
        // The v149 failure numbers can no longer
        // occur: there is no x computed from a
        // metrics width to land beyond 1080.
        // (v205 Step 5: the old-maths comparison
        // assertion is removed with
        // capsuleOverlayWindowXPx, deleted with
        // the geometry stack — the invariant it
        // guarded is the gravity reading below.)
        assertEquals(1080, capsuleOverlayDockEdgePx(
            1080, islandLeft = false)) // v150: edge
        assertEquals(0, capsuleOverlayDockEdgePx(
            1080, islandLeft = true))
    }

    @Test fun pancakeHandleMatchesTaskbarTrigger() {
        // Settled v81/v82 visibility, unchanged:
        // same sliver width/alphas as the taskbar
        // handle Barney can see in the video.
        assertEquals(TASKBAR_HANDLE_SIDE_WIDTH_DP,
            PANCAKE_WIDTH_DP, 0.001f)
        assertEquals(TASKBAR_HANDLE_FILL_ALPHA,
            PANCAKE_FILL_ALPHA, 0.001f)
        assertEquals(TASKBAR_HANDLE_DOT_ALPHA,
            PANCAKE_DOT_ALPHA, 0.001f)
        assertEquals(40f, PANCAKE_HEIGHT_DP, 0.001f)
    }

    @Test fun versionAndChangelog() {
        assertTrue(CURRENT_VERSION_CODE >= 156)
        val top = changelogEntries.first {
            it.code == 156 }
        assertEquals("0.150.0", top.version)
        assertEquals(156, top.code)
        assertTrue(top.bodyEn.contains("edge"))
        assertTrue(top.bodyHu.isNotBlank())
    }
}
