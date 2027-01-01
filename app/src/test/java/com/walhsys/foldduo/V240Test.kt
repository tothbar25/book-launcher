package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v240 — S-PANCAKE-STRIP (Barney's ruling 1B,
 * 1 Jan): nothing invisible may consume a tap.
 *
 * The defect, convicted by audit with bounds
 * evidence: EdgePancake's touch strip is 36x72dp
 * while the visible sliver is 8x40dp — the v81
 * shortening shrank the sliver, never the strip.
 * The strip's pointerInput consumed every press
 * in Initial pass, so the invisible pad around
 * the sliver (28dp wider, 16dp above and below)
 * ate taps meant for page content beneath: on
 * the Library it covered Sort's dock-side end
 * and the chips' lower band, and Edit/Sort read
 * as dead on Barney's phone with the capsule
 * pancaked (v239).
 *
 * The fix: EdgePancake's detector consults the
 * pure gate [pancakeConsumesPress] on the DOWN
 * position and consumes only a press that begins
 * on the sliver's own bounds; every other press
 * in the strip is left unconsumed and falls
 * through to the page. The strip box, the
 * layout and the squash motion are untouched
 * (1A — shrinking the strip — was NOT ruled).
 *
 * These tests EXECUTE the gate over the strip's
 * whole area and over the audit's convicted
 * coordinates; the source pin proves the shipped
 * detector actually consults the gate before it
 * consumes.
 */
class V240Test {

    private fun src(name: String): String {
        val rel = "src/main/java/com/walhsys/" +
            "foldduo/$name"
        val a = File(rel)
        if (a.exists()) return a.readText()
        return File("app/$rel").readText()
    }

    // ---------- (1) the recorded fault dimensions ----------

    @Test fun stripAndSliverDimensionsOnRecord() {
        // The strip box stays 36 x 72 (1B does not
        // shrink it); the sliver stays 8 x 40.
        assertEquals(36f, PANCAKE_STRIP_WIDTH_DP)
        assertEquals(72f, PANCAKE_TAP_HEIGHT_DP)
        assertEquals(8f, PANCAKE_WIDTH_DP)
        assertEquals(40f, PANCAKE_HEIGHT_DP)
        // The fault, as numbers: 28dp of invisible
        // touch width and 32dp of invisible touch
        // height surrounded the sliver.
        assertEquals(28f, PANCAKE_STRIP_WIDTH_DP -
            PANCAKE_WIDTH_DP, 0.001f)
        assertEquals(32f, PANCAKE_TAP_HEIGHT_DP -
            PANCAKE_HEIGHT_DP, 0.001f)
        // The sliver's seat inside the strip:
        // edge-aligned horizontally, centred
        // vertically.
        assertEquals(0f, pancakeSliverLeftDp(true),
            0.001f)
        assertEquals(28f, pancakeSliverLeftDp(false),
            0.001f)
        assertEquals(16f, pancakeSliverTopDp(),
            0.001f)
    }

    // ---------- (2) the consuming region IS the sliver ----------

    @Test fun consumingRegionEqualsSliverExactly() {
        // Exhaustive over the strip box at half-dp
        // resolution, both islands: the gate admits
        // a press exactly on the sliver rectangle
        // derived independently from the settled
        // constants — any silent drift between the
        // consuming region and the visible sliver,
        // in either direction, fails here.
        for (islandLeft in listOf(true, false)) {
            val left = if (islandLeft) 0f
                else PANCAKE_STRIP_WIDTH_DP -
                    PANCAKE_WIDTH_DP
            val top = (PANCAKE_TAP_HEIGHT_DP -
                PANCAKE_HEIGHT_DP) / 2f
            var x = 0f
            while (x < PANCAKE_STRIP_WIDTH_DP) {
                var y = 0f
                while (y < PANCAKE_TAP_HEIGHT_DP) {
                    val onSliver =
                        x >= left &&
                        x < left + PANCAKE_WIDTH_DP &&
                        y >= top &&
                        y < top + PANCAKE_HEIGHT_DP
                    assertEquals(
                        "gate($x, $y, left=$islandLeft)",
                        onSliver,
                        pancakeConsumesPress(
                            x, y, islandLeft))
                    y += 0.5f
                }
                x += 0.5f
            }
        }
    }

    // ---------- (3) the audit's regression case ----------

    @Test fun stripStillOverlapsHeaderRowButConsumesNothingThere() {
        // The audit's overlap arithmetic, as the
        // regression case: on Barney's inner
        // bottom-dock surface the strip's on-screen
        // band still overlaps the Library header
        // row by ~28dp — 1B does not move the strip;
        // it removes its appetite.
        val capsuleTop = capsuleTopOffsetDp(null, 804f)
        assertEquals(40.8f, capsuleTop, 0.1f)
        val stripTop = capsuleTop +
            PANCAKE_CENTRE_OFFSET_DP
        val stripBottom = stripTop +
            PANCAKE_TAP_HEIGHT_DP
        val rowTop = 16f; val rowBottom = 54f
        val overlap = minOf(stripBottom, rowBottom) -
            maxOf(stripTop, rowTop)
        assertTrue("strip/row overlap was $overlap",
            overlap >= 25f)
        // The overlap exists for every legal
        // capsule top up to 58dp.
        var top = 8f
        while (top <= 58f) {
            val o = minOf(top + PANCAKE_CENTRE_OFFSET_DP +
                PANCAKE_TAP_HEIGHT_DP, rowBottom) -
                maxOf(top + PANCAKE_CENTRE_OFFSET_DP,
                    rowTop)
            assertTrue("no overlap at top=$top", o > 0f)
            top += 1f
        }
    }

    @Test fun chipsPositionIsNotConsumed() {
        // Sort's tap point inside the strip, in
        // strip-local coordinates (audit §3): Sort
        // spans [26, 88]dp from the right edge and
        // the strip covers the outermost 36, so the
        // shared part centres ~31dp from the edge
        // -> local x = 36 - 31 = 5; the chips'
        // vertical centre (~35dp below the status
        // bar) lands ~8dp into the strip's on-screen
        // band [26.8, 98.8]. Inside the old strip,
        // outside the sliver: NOT consumed any more.
        assertFalse(pancakeConsumesPress(
            5f, 8f, islandLeft = false))
        // The invisible side pad at chip height:
        // horizontally inside the strip, well
        // inward of the sliver, at the sliver's own
        // vertical centre — still not the sliver.
        assertFalse(pancakeConsumesPress(
            20f, 36f, islandLeft = false))
        // The invisible pad below the sliver, at
        // the sliver's own x.
        assertFalse(pancakeConsumesPress(
            32f, 65f, islandLeft = false))
        // The pad above the sliver.
        assertFalse(pancakeConsumesPress(
            32f, 4f, islandLeft = false))
        // Left-island mirrors.
        assertFalse(pancakeConsumesPress(
            31f, 8f, islandLeft = true))
        assertFalse(pancakeConsumesPress(
            16f, 36f, islandLeft = true))
        assertFalse(pancakeConsumesPress(
            4f, 65f, islandLeft = true))
    }

    // ---------- (4) the summon path is intact ----------

    @Test fun sliverPressIsConsumedAndStillSummons() {
        // Sliver centres, both islands.
        assertTrue(pancakeConsumesPress(
            32f, 36f, islandLeft = false))
        assertTrue(pancakeConsumesPress(
            4f, 36f, islandLeft = true))
        // Sliver corners: the near edges are in,
        // a hair beyond them is out.
        assertTrue(pancakeConsumesPress(
            28f, 16f, islandLeft = false))
        assertTrue(pancakeConsumesPress(
            35.9f, 55.9f, islandLeft = false))
        assertFalse(pancakeConsumesPress(
            27.9f, 36f, islandLeft = false))
        assertFalse(pancakeConsumesPress(
            32f, 15.9f, islandLeft = false))
        assertFalse(pancakeConsumesPress(
            32f, 56f, islandLeft = false))
        // And a press the gate admits runs the
        // settled gesture chain exactly as before:
        // a plain tap on the sliver summons, an
        // inward swipe from it summons, the
        // long-press choice still resolves.
        assertEquals(PancakeGesture.Summon,
            pancakeGestureAction(0f, 0f, 100,
                islandLeft = false, released = true))
        assertEquals(PancakeGesture.Summon,
            pancakeGestureAction(-20f, 0f, 100,
                islandLeft = false, released = false))
        assertEquals(PancakeGesture.Dismiss,
            pancakeGestureAction(0f, 0f, 600,
                islandLeft = false, released = true))
    }

    // ---------- (5) source pin: the detector consults the gate ----------

    @Test fun edgePancakeConsultsGateBeforeConsuming() {
        val overlay = src("IslandOverlay.kt")
        val fnStart = overlay.indexOf("fun EdgePancake(")
        assertTrue("EdgePancake not found", fnStart >= 0)
        val body = overlay.substring(fnStart)
        val gateAt = body.indexOf("pancakeConsumesPress(")
        val consumeAt = body.indexOf("down.consume()")
        assertTrue("gate not consulted in EdgePancake",
            gateAt >= 0)
        assertTrue("down.consume() not found", consumeAt >= 0)
        assertTrue("the gate must be consulted BEFORE " +
            "the first consume", gateAt < consumeAt)
        // The fall-through is an early return out of
        // the gesture, before any consume.
        val gateBlock = body.substring(gateAt, consumeAt)
        assertTrue(gateBlock.contains(
            "return@awaitEachGesture"))
        // The strip box is sized by the named
        // constant, not a bare literal, so the
        // geometry pins above govern the shipped
        // composable too.
        assertTrue(body.contains(
            "PANCAKE_STRIP_WIDTH_DP.dp"))
    }
}
