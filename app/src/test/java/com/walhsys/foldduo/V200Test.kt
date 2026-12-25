package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v200 — the overlay transition is the HOME
 *  morph (Barney's v199 video, frame-analysed
 *  in HANDOVER: expand = hold on the pill then
 *  the full-size stack slides in from the
 *  right; retract = two intermediate frames
 *  then a cut at ~3/4; the stack clipped at
 *  the physical bottom edge with no scroll).
 *  Pins: (A) the overlay-only transform driver
 *  is GONE — no definition, no call — while
 *  its pure arithmetic survives for the v199-B
 *  HOME retract layer; the morph running
 *  report is no longer home-gated (the overlay
 *  machine's settle and the sheet->small swap
 *  key off it now). (B) the sheet<->small swap
 *  frame is identical BY CONSTRUCTION: the
 *  small window starts exactly one top-padding
 *  above the anchor and the root pads by
 *  exactly that padding, so the pill's top is
 *  the anchor in both geometries (sheet: window
 *  y = 0 + anchor padding; small: window y =
 *  anchor - slack + slack padding). (C) the
 *  stack cap binds on the PHYSICAL surface:
 *  with the cover panel's height an over-tall
 *  stack exceeds the cap (scroll engages);
 *  with the inner surface's height — the
 *  v199 fault — it does not. Pure + source
 *  scans only. */
class V200Test {

    private fun sourceDir(): java.io.File {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        return dir
    }

    // ---- A: one transition driver, the morph ----

    @Test fun overlayTransformDriverIsGone() {
        var scaleRefs = 0
        val files = sourceDir().listFiles { f ->
            f.extension == "kt" }!!
        assertTrue(files.isNotEmpty())
        for (f in files) {
            val text = f.readText()
            assertFalse(
                "CapsuleOverlayTransformContent " +
                "defined or called in ${f.name}",
                text.contains(
                    "fun CapsuleOverlayTransform" +
                    "Content") ||
                text.contains(
                    "CapsuleOverlayTransform" +
                    "Content("))
            if (text.contains(
                    "capsuleOverlayTransformScale"))
                scaleRefs++
        }
        // The pure arithmetic survives (definition
        // in IslandOverlay.kt, home-retract use in
        // MainActivity.kt) — only the overlay
        // driver died.
        assertTrue(
            "home retract arithmetic must survive",
            scaleRefs >= 2)
    }

    @Test fun morphRunningReportIsNotHomeGated() {
        val main = java.io.File(sourceDir(),
            "MainActivity.kt").readText()
        // Pre-v200 shape: the report was wrapped
        // in if (homeSurface) { ... } so the
        // overlay machine never saw morph edges.
        assertFalse(main.contains(
            "if (homeSurface)\n" +
            "                    onMorphRunning" +
            "Change(running)"))
        // v200 shape: the collect reports
        // unconditionally (both surfaces).
        assertTrue(main.contains(
            "onMorphRunningChange(running) }"))
        // The shared morph itself is the overlay
        // transition: no second AnimatedContent /
        // transform branch may exist in SideIsland.
        assertTrue(main.contains(
            "morphTransition.AnimatedContent"))
    }

    // ---- B: swap-frame identity ----

    @Test fun pillTopIsIdenticalAcrossTheSwap() {
        // The load-bearing equality: the small
        // window is placed one SLACK above the
        // anchor and the root pads by PADDING;
        // the two constants are one value.
        assertEquals(CAPSULE_OVERLAY_TOP_SLACK_DP,
            CAPSULE_OVERLAY_TOP_PADDING_DP, 0f)
        for (anchor in listOf(
                16f, 53f, 72f, 110f, 140f)) {
            val dims = capsuleExactWindowDimsDp(
                kind = CapsuleWindowKind.Mini,
                anchorTopDp = anchor,
                miniWidthDp = 120f,
                expandedWidthDp = 359f,
                expandedCardHeightDp = 0f,
                expandedMaxCardHeightDp = 400f,
                undoWidthDp = 0f,
                undoHeightDp = 0f,
                surfaceWidthDp = 412f,
                surfaceHeightDp = 915f)
            // Small-window geometry: window y
            // (third) + the root's top padding.
            // (Production computes the same
            // formula in px in touchProxyParams:
            // y = capsuleAnchorPx - dp(SLACK).)
            val smallPillTop = dims.third +
                CAPSULE_OVERLAY_TOP_PADDING_DP
            // Sheet geometry: window y = 0, the
            // root pads by the anchor itself.
            val sheetPillTop = 0f + anchor
            assertEquals(
                "pill top must agree at anchor " +
                "$anchor", sheetPillTop,
                smallPillTop, 0.001f)
        }
    }

    // ---- C: the cap reads the physical surface ----

    @Test fun physicalSurfaceWinsWhenAvailable() {
        assertEquals(412 to 915,
            capsulePhysicalSurfaceDp(
                412, 915, 800, 1100))
        assertEquals(800 to 1100,
            capsulePhysicalSurfaceDp(
                0, 0, 800, 1100))
        assertEquals(800 to 1100,
            capsulePhysicalSurfaceDp(
                412, 0, 800, 1100))
        assertEquals(800 to 1100,
            capsulePhysicalSurfaceDp(
                -1, 915, 800, 1100))
    }

    @Test fun overTallStackCapsOnPhysicalSurface() {
        // Representative dp numbers: cover panel
        // height 915, stack top (recorded anchor)
        // 53, side-dock bottom reserve 8.
        val natural = 1000f
        val capPhysical =
            capsuleExpandedMaxHeightDp(
                "right", 915, 53f)
        // The cap lands the stack's bottom
        // exactly on the reserved edge.
        assertEquals(915f - 53f - 8f,
            capPhysical, 0.001f)
        assertTrue(
            "cap must bind on the physical " +
            "surface (scroll engages)",
            natural > capPhysical)
        // The v199 fault, pinned as the
        // counterfactual: the same formula fed
        // the inner surface's height (1280) does
        // NOT bind for the same stack — the
        // column laid out past the physical
        // bottom and the screen clipped it.
        val capInner = capsuleExpandedMaxHeightDp(
            "right", 1280, 53f)
        assertTrue(
            "inner-height cap must not bind " +
            "(the v199 fault)",
            natural <= capInner)
        // Bottom-dock reserve variant: the cap
        // still lands exactly on its reserved
        // edge.
        assertEquals(915f - 53f - 118f,
            capsuleExpandedMaxHeightDp(
                "bottom", 915, 53f), 0.001f)
    }
}
