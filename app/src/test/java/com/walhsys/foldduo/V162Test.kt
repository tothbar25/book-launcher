package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v162 (Barney furious, capsule overlay bugs for
 *  days): overlay runs the EXACT home CapsuleRoot
 *  animation; the host window must never resize
 *  or clip under it, while settled touch bounds
 *  stay the v158 visible capsule. */
class V162Test {
    private fun dims(kind: CapsuleWindowKind,
                     anchor: Float = 90f,
                     mini: Float = 92f,
                     card: Float = 300f,
                     sw: Float = 411f,
                     sh: Float = 900f) =
        capsuleExactWindowDimsDp(kind, anchor, mini,
            359f, card, 700f, 0f, 0f, sw, sh)

    @Test fun contentRestsOnAnchorLineEveryState() {
        // Window top + constant padding = anchor,
        // every state: content at home pixels,
        // shadow/strip slack inside the window.
        for (kind in listOf(
                CapsuleWindowKind.Pancake,
                CapsuleWindowKind.Mini,
                CapsuleWindowKind.Expanded)) {
            val (_, _, y) = dims(kind)
            assertEquals(90f,
                y + CAPSULE_OVERLAY_TOP_PADDING_DP,
                0.01f)
        }
        assertEquals(14f,
            CAPSULE_OVERLAY_TOP_SLACK_DP, 0f)
        // Pancake strip fully inside its window:
        // strip top = anchor-14 = window top.
        assertEquals(72f,
            dims(CapsuleWindowKind.Pancake).second,
            0.01f)
    }

    @Test fun settledWidthsExactVisibleCapsule() {
        // v158 widths unchanged; For now mini is
        // the icon-sized 92dp rail; nothing reaches
        // the middle of a cover screen settled.
        assertEquals(36f,
            dims(CapsuleWindowKind.Pancake).first,
            0.01f)
        assertEquals(92f,
            dims(CapsuleWindowKind.Mini).first,
            0.01f)
        assertEquals(359f,
            dims(CapsuleWindowKind.Expanded).first,
            0.01f)
        assertEquals(Triple(1f, 1f, 0f),
            dims(CapsuleWindowKind.Hidden))
        assertTrue(dims(CapsuleWindowKind.Mini)
            .first < 411f / 2)
        assertTrue(dims(CapsuleWindowKind.Pancake)
            .first < 411f / 2)
    }

    @Test fun dockEdgeInvariantAllWidths() {
        // Explicit physical X: dock edge identical
        // at pancake/mini/expanded widths, both
        // sides, portrait + landscape surfaces.
        for ((sw, sh) in listOf(411f to 900f,
                900f to 411f, 800f to 1100f)) {
            val density = 2.625f
            val displayPx = (sw * density).toInt()
            for (left in listOf(true, false)) {
                for (kind in listOf(
                        CapsuleWindowKind.Pancake,
                        CapsuleWindowKind.Mini,
                        CapsuleWindowKind.Expanded)) {
                    val (w, h, y) = dims(kind,
                        sw = sw, sh = sh)
                    assertTrue(w <= sw)
                    assertTrue(y + h <= sh + 0.01f)
                    val wPx = (w * density).toInt()
                    val x = capsuleWindowXPx(
                        left, displayPx, wPx)
                    if (left) assertEquals(0, x)
                    else assertEquals(displayPx,
                        x + wPx)
                }
            }
        }
    }

    @Test fun growthVisualWaitsForWindow() {
        val hidden = CapsuleMotionState.Hidden.rank
        val pancake = CapsuleMotionState.Pancake.rank
        val mini = CapsuleMotionState.Minimised.rank
        val expanded = CapsuleMotionState.Expanded.rank
        // Growth: visual must NOT flip until the
        // grown window size has landed.
        assertFalse(capsuleVisualFlipImmediate(
            pancake, mini, false))
        assertFalse(capsuleVisualFlipImmediate(
            mini, expanded, false))
        assertFalse(capsuleVisualFlipImmediate(
            pancake, expanded, false))
        assertFalse(capsuleVisualFlipImmediate(
            hidden, mini, false))
        // Landed (or already that size): flip.
        assertTrue(capsuleVisualFlipImmediate(
            pancake, mini, true))
        assertTrue(capsuleVisualFlipImmediate(
            mini, expanded, true))
        // Shrink/equal: flip immediately, animation
        // runs in the held larger window.
        assertTrue(capsuleVisualFlipImmediate(
            expanded, mini, false))
        assertTrue(capsuleVisualFlipImmediate(
            mini, pancake, false))
        assertTrue(capsuleVisualFlipImmediate(
            expanded, pancake, false))
        assertTrue(capsuleVisualFlipImmediate(
            mini, mini, false))
        assertTrue(capsuleVisualFlipImmediate(
            mini, hidden, false))
    }

    @Test fun wakeDetailNamesExactCause() {
        assertEquals(
            "stopped=true wake=timeout ping=null",
            syncWakeDetail(true, false, false))
        assertEquals(
            "stopped=false wake=delivered " +
                "ping=answered",
            syncWakeDetail(false, true, true))
        assertEquals(
            "stopped=false wake=delivered ping=null",
            syncWakeDetail(false, true, false))
    }

    @Test fun versionBumped() {
        assertTrue(CURRENT_VERSION_CODE >= 168)
        assertTrue(changelogEntries.any {
            it.code == 168 && it.version == "0.162.0" })
    }
}
