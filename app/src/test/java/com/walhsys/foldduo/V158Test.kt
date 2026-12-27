package com.walhsys.foldduo
import com.walhsys.bookcore.sync.ECOSYSTEM_APPS

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v158 exact visible-capsule overlay window. */
class V158Test {
    private fun dims(kind: CapsuleWindowKind,
                     anchor: Float = 90f,
                     mini: Float = 132f,
                     card: Float = 0f,
                     undoW: Float = 0f,
                     undoH: Float = 0f,
                     sw: Float = 411f,
                     sh: Float = 900f) =
        capsuleExactWindowDimsDp(kind, anchor, mini,
            359f, card, 700f, undoW, undoH, sw, sh)

    @Test fun hiddenIsOneByOne() {
        assertEquals(Triple(1f, 1f, 0f),
            dims(CapsuleWindowKind.Hidden))
    }

    @Test fun pancakeIsEdgeStripAtAnchor() {
        val (w, h, y) = dims(CapsuleWindowKind.Pancake)
        assertEquals(36f, w, 0.01f)
        assertEquals(72f, h, 0.01f)
        // v162: top = anchor - shadow slack.
        assertEquals(76f, y, 0.01f)
        // Never reaches the middle of a cover screen.
        assertTrue(w < 411f / 2)
    }

    @Test fun miniIsPillOnlyAtAnchor() {
        val (w, h, y) = dims(CapsuleWindowKind.Mini)
        assertEquals(132f, w, 0.01f)
        assertEquals(74f, h, 0.01f)
        assertEquals(76f, y, 0.01f)
        assertTrue(y + h < 900f / 2)
    }

    @Test fun expandedIsCardColumnMeasured() {
        // v160: anchor moved from internal top
        // padding into window Y (same screen
        // position, same touch bounds): height is
        // the card alone, y is the anchor.
        val (w, h, y) = dims(
            CapsuleWindowKind.Expanded, card = 300f)
        assertEquals(359f, w, 0.01f)
        // v162: card + top/bottom shadow slack.
        assertEquals(324f, h, 0.01f)
        assertEquals(76f, y, 0.01f)
        // Unmeasured falls back to the max cap.
        assertEquals(724f, dims(
            CapsuleWindowKind.Expanded).second, 0.01f)
    }

    @Test fun undoWidensOnlyWhileVisible() {
        val (w, h, _) = dims(CapsuleWindowKind.Mini,
            undoW = 180f, undoH = 116f)
        assertEquals(180f, w, 0.01f)
        assertEquals(130f, h, 0.01f)
    }

    @Test fun clampedToSurfaceBothOrientations() {
        // Inner landscape / slab portrait alike:
        // window never exceeds the surface.
        for ((sw, sh) in listOf(411f to 900f,
                900f to 411f, 800f to 1100f)) {
            for (kind in CapsuleWindowKind.values()) {
                val (w, h, y) = dims(kind,
                    card = 2000f, sw = sw, sh = sh)
                assertTrue(w <= sw)
                assertTrue(y + h <= sh + 0.01f)
            }
        }
    }

    @Test fun vaultNaming() {
        assertEquals("Boo(k) Intent Vault",
            ECOSYSTEM_APPS[2].displayName)
    }
}
