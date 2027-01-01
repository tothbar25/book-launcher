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
 *
 * v242 RE-ORACLE (disclosed): the gate's tested
 * target was redefined — the exact sliver
 * rectangle proved humanly untappable at the
 * bezel (Barney's device verdict on v240/v241;
 * rig-measured boundary at the coded edge).
 * The gate now tests the sliver plus a named,
 * bounded margin (PANCAKE_TAP_REACH_DP = 20dp
 * from the screen edge; PANCAKE_TAP_TARGET_
 * HEIGHT_DP = 56dp centred). Tests (2), (4)
 * and (5) below were re-oracled to the new
 * target: (2) now derives its expected region
 * from literals stated here, NOT from the
 * production constants — v240's version of
 * this test derived both sides from the same
 * sliver constants and so ratified the gate
 * whatever it did; that failure mode is the
 * reason for the change, and V242Test pins
 * the new target independently again. The
 * protected properties are unchanged: the
 * strip box does not shrink, presses outside
 * the target fall through, and the Library
 * chips are never consumed.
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

    // ---------- (2) the consuming region IS the target ----------

    @Test fun consumingRegionEqualsV242Target() {
        // Exhaustive over the strip box at half-dp
        // resolution, both islands: the gate admits
        // a press exactly on the v242 tested
        // target, whose bounds are stated here as
        // LITERALS (right island: x in [16, 36);
        // left island: x in [0, 20); y in [8, 64)
        // on both) — deliberately NOT derived from
        // the production constants, so this test
        // cannot ratify a silent change to them
        // (that was v240's failure mode: both
        // sides derived from the sliver constants
        // and agreed on an untappable target).
        for (islandLeft in listOf(true, false)) {
            val left = if (islandLeft) 0f else 16f
            val right = if (islandLeft) 20f else 36f
            val top = 8f
            val bottom = 64f
            var x = 0f
            while (x < PANCAKE_STRIP_WIDTH_DP) {
                var y = 0f
                while (y < PANCAKE_TAP_HEIGHT_DP) {
                    val onTarget =
                        x >= left && x < right &&
                        y >= top && y < bottom
                    assertEquals(
                        "gate($x, $y, left=$islandLeft)",
                        onTarget,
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
        // outside the v242 target: NOT consumed.
        assertFalse(pancakeConsumesPress(
            5f, 8f, islandLeft = false))
        // Sort's NEAREST point to the edge: 26dp
        // from it -> local x = 36 - 26 = 10, at
        // the sliver's own vertical centre. The
        // v242 target reaches 20dp from the edge,
        // so this stays 6dp clear — not consumed.
        // (v242 re-oracle: v240's (20, 36) assert
        // stood here; local x=20 is 16dp from the
        // edge, INSIDE the new reach by design —
        // it is margin, not a chip position.)
        assertFalse(pancakeConsumesPress(
            10f, 36f, islandLeft = false))
        // A hair further inward still: just
        // outside the target's reach edge.
        assertFalse(pancakeConsumesPress(
            15.9f, 36f, islandLeft = false))
        // The invisible pad below the target, at
        // the sliver's own x.
        assertFalse(pancakeConsumesPress(
            32f, 65f, islandLeft = false))
        // The pad above the target.
        assertFalse(pancakeConsumesPress(
            32f, 4f, islandLeft = false))
        // Left-island mirrors: the chip-side tap
        // point, Sort's nearest point (local
        // x = 26 on a left island), the target's
        // own edge (x = 20 is out), below-target.
        assertFalse(pancakeConsumesPress(
            31f, 8f, islandLeft = true))
        assertFalse(pancakeConsumesPress(
            26f, 36f, islandLeft = true))
        assertFalse(pancakeConsumesPress(
            20f, 36f, islandLeft = true))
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
        // Sliver corners: still consumed (the
        // target contains the sliver).
        assertTrue(pancakeConsumesPress(
            28f, 16f, islandLeft = false))
        assertTrue(pancakeConsumesPress(
            35.9f, 55.9f, islandLeft = false))
        // v242 re-oracle: the boundary is the
        // TARGET's, not the sliver's — a hair
        // inside the reach/height edges is in,
        // a hair beyond them is out. (v240's
        // asserts at the sliver's own edges —
        // 27.9 / 15.9 / 56 — are inside the
        // margin now and were moved here.)
        assertTrue(pancakeConsumesPress(
            16f, 36f, islandLeft = false))
        assertFalse(pancakeConsumesPress(
            15.9f, 36f, islandLeft = false))
        assertTrue(pancakeConsumesPress(
            32f, 8f, islandLeft = false))
        assertFalse(pancakeConsumesPress(
            32f, 7.9f, islandLeft = false))
        assertTrue(pancakeConsumesPress(
            32f, 63.9f, islandLeft = false))
        assertFalse(pancakeConsumesPress(
            32f, 64f, islandLeft = false))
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
