package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v148 (Barney: overlay retract glitch exactly
 *  as v147; direction: carbon-copy the launcher
 *  capsule). Alignment audit exact values are
 *  recorded in Island.kt (morph/container/
 *  expanded/squash all dock-edge, no centre
 *  default anywhere in the morph path). The
 *  structural fix: ONE shared CapsuleRoot for
 *  home + overlay; overlay host requiredWidth
 *  (surface) + compensating offset, so root
 *  internal geometry = home geometry at any
 *  window width. These tests prove the anchor
 *  edge invariant across window widths, morph
 *  progress and both dock sides. */
class V148Test {

    private val surfaces = listOf(412f, 673f, 884f, 360f)
    // Expanded full, container 359, mini rails,
    // pancake 36, undo widths, intermediates.
    private val windowWidths = listOf(
        884f, 673f, 412f, 380f, 359f, 300f,
        240f, 180f, 132f, 120f, 92f, 72f, 36f, 1f)

    @Test fun rightDockRootEdgeConstantAllWindows() {
        for (surface in surfaces) {
            for (w in windowWidths.filter { it <= surface }) {
                assertEquals("surface=$surface w=$w",
                    surface,
                    capsuleRootAnchorEdgeDp(
                        surface, w, islandLeft = false),
                    0.001f)
                assertEquals(w - surface,
                    capsuleRootOffsetXDp(
                        surface, w, islandLeft = false),
                    0.001f)
            }
        }
    }

    @Test fun leftDockRootEdgeConstantAllWindows() {
        for (surface in surfaces) {
            for (w in windowWidths.filter { it <= surface }) {
                assertEquals(0f,
                    capsuleRootAnchorEdgeDp(
                        surface, w, islandLeft = true),
                    0.001f)
                assertEquals(0f,
                    capsuleRootOffsetXDp(
                        surface, w, islandLeft = true),
                    0.001f)
            }
        }
    }

    @Test fun morphProgressNeverMovesAnchorEdge() {
        // Expanded 359 -> mini rail -> pancake 36,
        // sampled through both animations: content
        // X + width keeps the dock edge fixed.
        val root = 673f
        for (left in listOf(false, true)) {
            for (step in 0..20) {
                val t = step / 20f
                val morphW = 359f + (92f - 359f) * t
                val squashW = 92f + (36f - 92f) * t
                for (w in listOf(morphW, squashW)) {
                    val x = capsuleMorphContentXDp(
                        root, w, left)
                    val edge = if (left) x else x + w
                    assertEquals(
                        if (left) 0f else root,
                        edge, 0.001f)
                }
            }
        }
    }

    @Test fun windowResizeSequenceKeepsRootGeometry() {
        // Expand growth, morph hold, settled mini
        // shrink, squash hold, pancake shrink,
        // summon growth — root edge same throughout.
        val surface = 673f
        val sequence = listOf(
            92f, surface, surface, 92f, 92f, 36f,
            92f, surface)
        for (left in listOf(false, true)) {
            val edges = sequence.map {
                capsuleRootAnchorEdgeDp(surface, it, left)
            }
            assertTrue(edges.all {
                it == edges.first() })
        }
    }

    @Test fun weatherNeverLoadsForever() {
        assertEquals(WeatherUiState.AllowLocation,
            weatherUiState(false, false, false, false))
        assertEquals(WeatherUiState.Loading,
            weatherUiState(true, false, true, false))
        assertEquals(WeatherUiState.Loading,
            weatherUiState(true, false, false, false))
        // Attempted, failed, no stale: tap retry.
        assertEquals(WeatherUiState.Retry,
            weatherUiState(true, false, false, true))
        // Stale persisted weather always shows.
        assertEquals(WeatherUiState.Ready,
            weatherUiState(true, true, false, true))
        assertEquals(WeatherUiState.Ready,
            weatherUiState(true, true, true, true))
    }

    @Test fun intentOnlyCapsuleShown() {
        // Zero notifications + relevant pick + toggle.
        assertTrue(capsuleIntentOnlyShown(false, true, true))
        assertTrue(!capsuleIntentOnlyShown(false, true, false))
        assertTrue(!capsuleIntentOnlyShown(false, false, true))
        assertTrue(capsuleIntentOnlyShown(true, false, false))
    }

    @Test fun versionAndChangelog() {
        assertEquals(154, CURRENT_VERSION_CODE)
        val top = changelogEntries.first()
        assertEquals("0.148.0", top.version)
        assertEquals(154, top.code)
        assertTrue(top.bodyEn.contains("carbon"))
        assertTrue(top.bodyHu.isNotBlank())
    }
}
