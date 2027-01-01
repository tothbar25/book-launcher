package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v242 — S-PANCAKE-TARGET: the pancake's tap
 * target is the sliver plus a bounded margin.
 *
 * The conviction (rig + Barney's device
 * verdict on v241): v240's 1B gate tested
 * exactly the visible sliver's rectangle —
 * 8x40dp, strip-local x in [28, 36] on a
 * right island, y in [16, 56]. Faithful to
 * the drawing and humanly untappable: a
 * finger's reported centroid lands inward
 * of the aim point at a bezel-flush target,
 * so Barney's real sliver taps centred
 * outside the 8dp band and the press was
 * silently discarded. Rig-measured on the
 * Fold class (1812x2176 @360): centre tap
 * summons on v240/v241; -6dp inward is DEAD
 * on v240/v241 but summoned on v239; the
 * measured boundary brackets the coded 28dp
 * edge. Effective summon area had fallen
 * from 2592dp² (v239, the whole strip) to
 * 320dp² (the sliver alone). v241's
 * observer change is cleared for this
 * fault — v240 is equally dead.
 *
 * The fix: keep the gate and the Library
 * protection; redefine the tested target as
 * the sliver PLUS a named, bounded margin,
 * stated as constants independent of the
 * sliver's own constants:
 *  - PANCAKE_TAP_REACH_DP = 20dp from the
 *    screen edge (12dp of inward margin
 *    beyond the 8dp sliver);
 *  - PANCAKE_TAP_TARGET_HEIGHT_DP = 56dp,
 *    centred on the sliver (8dp above and
 *    below its 40dp).
 * The margin is a deliberate, bounded
 * exception to "nothing invisible
 * consumes", sized by the chips constraint:
 * Sort's nearest point is 26dp from the
 * edge, so the 20dp reach keeps 6dp of
 * clearance — the target never reaches
 * the Library chips.
 *
 * INDEPENDENCE, the point of this file:
 * v240's test failed as a guard because it
 * derived the expected region from the
 * same sliver constants the gate used, so
 * it ratified the gate whatever it did.
 * Every expected number below is a LITERAL
 * stated in this file. If production
 * changes a constant, these tests fail
 * until a human re-states the intent here.
 */
class V242Test {

    private fun src(name: String): String {
        val rel = "src/main/java/com/walhsys/" +
            "foldduo/$name"
        val a = File(rel)
        if (a.exists()) return a.readText()
        return File("app/$rel").readText()
    }

    // ---------- (1) the intended constants, as literals ----------

    @Test fun targetConstantsAsRuled() {
        assertEquals(20f, PANCAKE_TAP_REACH_DP, 0.001f)
        assertEquals(56f, PANCAKE_TAP_TARGET_HEIGHT_DP,
            0.001f)
        // The target rect, strip-local: right
        // island x in [16, 36), left island
        // x in [0, 20), y in [8, 64) on both.
        assertEquals(16f, pancakeTapTargetLeftDp(false),
            0.001f)
        assertEquals(0f, pancakeTapTargetLeftDp(true),
            0.001f)
        assertEquals(8f, pancakeTapTargetTopDp(), 0.001f)
        // Summon area bookkeeping: the target
        // is 20 x 56 = 1120dp² — between v239's
        // 2592 (whole strip) and v240's 320
        // (sliver alone), and every dp² of it
        // is inside the chips clearance below.
        assertEquals(1120f, PANCAKE_TAP_REACH_DP *
            PANCAKE_TAP_TARGET_HEIGHT_DP, 0.001f)
    }

    // ---------- (2) the gate IS the intended target ----------

    @Test fun gateMatchesIntendedTargetExhaustively() {
        // Half-dp grid over the whole strip,
        // both islands; the expected region is
        // computed from literals in this file.
        for (islandLeft in listOf(true, false)) {
            val left = if (islandLeft) 0f else 16f
            val right = if (islandLeft) 20f else 36f
            var x = 0f
            while (x < 36f) {
                var y = 0f
                while (y < 72f) {
                    val expected =
                        x >= left && x < right &&
                        y >= 8f && y < 64f
                    assertEquals(
                        "gate($x, $y, left=$islandLeft)",
                        expected,
                        pancakeConsumesPress(
                            x, y, islandLeft))
                    y += 0.5f
                }
                x += 0.5f
            }
        }
    }

    @Test fun boundaryPointsBothIslands() {
        // Right island — just inside each edge:
        assertTrue(pancakeConsumesPress(
            16f, 36f, islandLeft = false))
        assertTrue(pancakeConsumesPress(
            35.9f, 36f, islandLeft = false))
        assertTrue(pancakeConsumesPress(
            32f, 8f, islandLeft = false))
        assertTrue(pancakeConsumesPress(
            32f, 63.9f, islandLeft = false))
        // Right island — just outside each edge:
        assertFalse(pancakeConsumesPress(
            15.9f, 36f, islandLeft = false))
        assertFalse(pancakeConsumesPress(
            32f, 7.9f, islandLeft = false))
        assertFalse(pancakeConsumesPress(
            32f, 64f, islandLeft = false))
        assertFalse(pancakeConsumesPress(
            0f, 36f, islandLeft = false))
        // Left island — just inside:
        assertTrue(pancakeConsumesPress(
            0f, 36f, islandLeft = true))
        assertTrue(pancakeConsumesPress(
            19.9f, 36f, islandLeft = true))
        assertTrue(pancakeConsumesPress(
            4f, 8f, islandLeft = true))
        assertTrue(pancakeConsumesPress(
            4f, 63.9f, islandLeft = true))
        // Left island — just outside:
        assertFalse(pancakeConsumesPress(
            20f, 36f, islandLeft = true))
        assertFalse(pancakeConsumesPress(
            4f, 7.9f, islandLeft = true))
        assertFalse(pancakeConsumesPress(
            4f, 64f, islandLeft = true))
        assertFalse(pancakeConsumesPress(
            35.9f, 36f, islandLeft = true))
    }

    // ---------- (3) the rig-measured points, as JVM twins ----------

    @Test fun rigMeasuredSummonPointsNowConsumed() {
        // Fold class, strip-local dp (sliver
        // centre = (32, 36) on a right island).
        // Centre tap: summoned on every build.
        assertTrue(pancakeConsumesPress(
            32f, 36f, islandLeft = false))
        // -6dp inward: DEAD on v240/v241,
        // summoned on v239 — consumed again.
        assertTrue(pancakeConsumesPress(
            26f, 36f, islandLeft = false))
        // -12dp inward: dead on v240/v241 —
        // consumed again.
        assertTrue(pancakeConsumesPress(
            20f, 36f, islandLeft = false))
        // +6dp below the sliver's bottom edge
        // (y = 56 + 6 = 62): inside the
        // target's 56dp height — consumed.
        assertTrue(pancakeConsumesPress(
            32f, 62f, islandLeft = false))
    }

    // ---------- (4) the chips clearance, arithmetically ----------

    @Test fun targetNeverReachesTheLibraryChips() {
        // Sort's nearest point sits 26dp from
        // the screen edge (v240 audit §3 — the
        // chips span [26, 88]dp from the edge
        // on the dock side). The reach is
        // 20dp. Clearance: exactly 6dp, and
        // positive — stated here as literals
        // against the production constant.
        assertTrue(PANCAKE_TAP_REACH_DP < 26f)
        assertEquals(6f, 26f - PANCAKE_TAP_REACH_DP,
            0.001f)
        // Executed at Sort's nearest coordinate
        // (strip-local: 36 - 26 = 10 on a right
        // island; 26 on a left island), across
        // the target's whole height: never
        // consumed, so the press falls to the
        // chip beneath.
        var y = 8f
        while (y < 64f) {
            assertFalse("right Sort nearest, y=$y",
                pancakeConsumesPress(
                    10f, y, islandLeft = false))
            assertFalse("left Sort nearest, y=$y",
                pancakeConsumesPress(
                    26f, y, islandLeft = true))
            y += 4f
        }
        // The Library property, the convicted
        // chip coordinates from the v240 audit:
        // Sort's in-strip tap point and the
        // strip's inward edge (36dp from the
        // edge — beyond it lies Edit's span,
        // which the strip never covered).
        assertFalse(pancakeConsumesPress(
            5f, 8f, islandLeft = false))
        assertFalse(pancakeConsumesPress(
            31f, 8f, islandLeft = true))
        assertFalse(pancakeConsumesPress(
            0f, 36f, islandLeft = false))
    }

    // ---------- (5) independence guard: the gate's own source ----------

    @Test fun gateBodyUsesTargetConstantsNotSliverConstants() {
        // The v242 gate must be written against
        // the target constants — never again
        // derived from the sliver's own
        // PANCAKE_WIDTH_DP / PANCAKE_HEIGHT_DP
        // (the derivation that made v240's
        // gate and test agree on a wrong
        // target). Pin the shipped body.
        val home = src("HomeData.kt")
        val fnStart = home.indexOf(
            "fun pancakeConsumesPress(")
        assertTrue("gate not found", fnStart >= 0)
        val body = home.substring(fnStart,
            home.indexOf("\n}", fnStart))
        assertTrue("gate must use the reach constant",
            body.contains("PANCAKE_TAP_REACH_DP"))
        assertTrue("gate must use the target " +
            "height constant",
            body.contains(
                "PANCAKE_TAP_TARGET_HEIGHT_DP"))
        assertFalse("gate must not derive from " +
            "the sliver width",
            body.contains("PANCAKE_WIDTH_DP"))
        assertFalse("gate must not derive from " +
            "the sliver height",
            body.contains("PANCAKE_HEIGHT_DP"))
    }
}
