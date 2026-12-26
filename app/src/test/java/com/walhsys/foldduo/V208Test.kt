package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v208 — the slide-down fix
 *  (capsule-slide-down trace, 2026-12-26).
 *  Barney on v207 (26 Dec 06:12): flying is
 *  FIXED, "but it still just very quickly
 *  slides down from the top in place". The
 *  trace convicted the platform's default
 *  window ENTER ANIMATION: v207 S1 made
 *  every settle a window BIRTH, and the
 *  capsule's two birth params constructors
 *  never set windowAnimations — the one
 *  animation channel nothing suppresses,
 *  on a top-anchored window, presenting as
 *  a quick slide down in place. S1 zeroes
 *  the field in both constructors (the
 *  Taskbar's v106 zero, mirrored). S2 is
 *  instrumentation: one execute line per
 *  executed applier command, both branches,
 *  carrying the old -> new key delta.
 *
 *  TEST SHAPE, honestly: S2's line builders
 *  are pure and EXECUTE below. S1's
 *  constructors are Android-framework
 *  constructions on a Service (they build
 *  real WindowManager.LayoutParams from
 *  live service state); the harness's stub
 *  android.jar throws RuntimeException
 *  ("Stub!") from the LayoutParams
 *  constructor itself — probed on this
 *  build — so no JVM test can execute them.
 *  Per the trace §1.7, S1's executing test
 *  is the DEVICE PASS (§63), backed here by
 *  structural pins LABELLED AS PINS (the
 *  v207 S6 precedent), never dressed up as
 *  behaviour tests. Home is untouched by
 *  every section. */
class V208Test {

    private fun key(
            kind: CapsuleWindowKind,
            sheet: Boolean =
                kind == CapsuleWindowKind.Expanded,
            replying: Boolean = false,
            miniWidthDp: Float = 92f,
            anchorPx: Int = 100,
            surfaceWDp: Int = 400,
            surfaceHDp: Int = 800,
            undoActive: Boolean = false,
            islandLeft: Boolean = false):
            CapsuleGeometryKey =
        CapsuleGeometryKey(kind, sheet, replying,
            miniWidthDp, anchorPx, surfaceWDp,
            surfaceHDp, undoActive, islandLeft)

    private fun mainSource(name: String): String {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/" +
                "foldduo")
        return java.io.File(dir, name).readText()
    }

    /** The body of one member function: from
     *  its declaration to the next member
     *  declaration (or end of file). */
    private fun bodyOf(source: String,
            decl: String): String {
        val start = source.indexOf(decl)
        assertTrue("missing: $decl", start >= 0)
        val next = source.indexOf(
            "\n    private fun ", start + 1)
        val nextVal = source.indexOf(
            "\n    private val ", start + 1)
        val end = listOf(next, nextVal)
            .filter { it > start }
            .minOrNull() ?: source.length
        return source.substring(start, end)
    }

    // ---------- S2: the execute line --------
    // (executing tests — the builders are
    // pure and run here on the JVM.)

    @Test fun executeLineFirstCommand() {
        // A host's first executed command has
        // no previous latch: the delta reads
        // "first", so a log reader never pairs
        // it with an earlier host's apply.
        val line = overlayGeometryExecuteDiagLine(
            via = "refresh",
            oldKey = null,
            newKey = key(CapsuleWindowKind.Mini),
            phase = 1, visible = true)
        assertEquals(
            "overlay-geometry execute" +
                " via=refresh delta=first" +
                " phase=1 visible=true",
            line)
    }

    @Test fun executeLineDeltaNamesTheEarnedField() {
        // The trace §2.3 case: a mid-dwell
        // Expanded command whose only change
        // is the anchor (a scalar re-read
        // settling) must read off the line
        // directly — anchor, nothing else.
        val before = key(
            CapsuleWindowKind.Expanded)
        val after = before.copy(anchorPx = 132)
        assertEquals("anchor:100->132",
            capsuleGeometryKeyDelta(before, after))
        val line = overlayGeometryExecuteDiagLine(
            via = "refresh",
            oldKey = before, newKey = after,
            phase = 1, visible = true)
        assertTrue(line.contains(
            "delta=anchor:100->132"))
        assertTrue(line.contains("phase=1"))
        assertTrue(line.contains("visible=true"))
    }

    @Test fun executeLineDeltaKindChange() {
        // The settle itself: kind + sheet flip
        // together, named in latch order.
        val before = key(
            CapsuleWindowKind.Expanded)
        val after = key(CapsuleWindowKind.Mini)
        assertEquals(
            "kind:Expanded->Mini," +
                "sheet:true->false",
            capsuleGeometryKeyDelta(before, after))
    }

    @Test fun executeLineDeltaEveryField() {
        // Every latch field, alone and
        // combined: the delta is the complete
        // difference, in declaration order.
        val a = key(CapsuleWindowKind.Mini)
        assertEquals("replying:false->true",
            capsuleGeometryKeyDelta(a,
                a.copy(replying = true)))
        assertEquals("miniW:92.0->118.5",
            capsuleGeometryKeyDelta(a,
                a.copy(miniWidthDp = 118.5f)))
        assertEquals("surfW:400->800",
            capsuleGeometryKeyDelta(a,
                a.copy(surfaceWDp = 800)))
        assertEquals("surfH:800->400",
            capsuleGeometryKeyDelta(a,
                a.copy(surfaceHDp = 400)))
        assertEquals("undo:false->true",
            capsuleGeometryKeyDelta(a,
                a.copy(undoActive = true)))
        assertEquals("left:false->true",
            capsuleGeometryKeyDelta(a,
                a.copy(islandLeft = true)))
        val b = key(CapsuleWindowKind.Pancake,
            replying = true, miniWidthDp = 50f,
            anchorPx = 7, surfaceWDp = 900,
            surfaceHDp = 300, undoActive = true,
            islandLeft = true)
        assertEquals(
            "kind:Mini->Pancake," +
                "replying:false->true," +
                "miniW:92.0->50.0," +
                "anchor:100->7," +
                "surfW:400->900," +
                "surfH:800->300," +
                "undo:false->true," +
                "left:false->true",
            capsuleGeometryKeyDelta(a, b))
    }

    @Test fun executeLineDeltaNoneAndVisibility() {
        // An unchanged latch executes with
        // delta=none (a real, readable
        // outcome), and the phase/visibility
        // pair is on the line — the trace §3
        // settling evidence for the
        // Hidden->Mini->Hidden tail.
        val a = key(CapsuleWindowKind.Hidden)
        assertEquals("none",
            capsuleGeometryKeyDelta(a, a))
        val line = overlayGeometryExecuteDiagLine(
            via = "refresh",
            oldKey = a, newKey = a,
            phase = 0, visible = false)
        assertEquals(
            "overlay-geometry execute" +
                " via=refresh delta=none" +
                " phase=0 visible=false",
            line)
    }

    @Test fun executeLineWrittenBeforeTheBranch() {
        // Source pin (labelled): the line is
        // written inside executeGeometry
        // BEFORE the rebuild/in-place branch,
        // so BOTH executors leave it — the
        // asymmetry the trace convicted
        // (§2.2) cannot return by a future
        // branch edit that forgets to log.
        val overlay = mainSource(
            "IslandOverlay.kt")
        val body = bodyOf(overlay,
            "private fun executeGeometry(")
        val lineAt = body.indexOf(
            "overlayGeometryExecuteDiagLine(")
        val branchAt = body.indexOf(
            "capsuleGeometryNeedsRebuild(")
        assertTrue(lineAt >= 0)
        assertTrue(branchAt > lineAt)
        assertTrue(body.contains(
            "oldKey = previousKey"))
        assertTrue(body.contains(
            "newKey = cmd.key"))
    }

    // ---------- S1: the zero ----------------
    // (structural pins, LABELLED AS PINS —
    // see the class doc: the constructors
    // cannot execute on this JVM; §63's
    // device pass is the executing test.)

    @Test fun bothBirthConstructorsZeroTheAnimation() {
        val overlay = mainSource(
            "IslandOverlay.kt")
        // The exact-rect constructor — every
        // non-sheet birth, and (by derivation)
        // the visual window + touch proxy.
        val exact = bodyOf(overlay,
            "private fun exactRectParams(")
        assertTrue(exact.contains(
            "windowAnimations = 0"))
        // The sheet constructor — the
        // Expanded sheet birth.
        val sheet = bodyOf(overlay,
            "private fun sheetWindowParams(")
        assertTrue(sheet.contains(
            "windowAnimations = 0"))
        // Exactly two sites in the host: the
        // zero lives in the constructors and
        // nowhere else.
        assertEquals(2,
            overlay.split("windowAnimations = 0")
                .size - 1)
    }

    @Test fun syncWindowParamsDoesNotCarryTheField() {
        // The trace §1.7 boundary, pinned: a
        // relayout never consumes
        // windowAnimations, so the in-place
        // path must NOT grow a copy for it
        // (dead weight, and a false signal
        // that the field is managed there).
        val overlay = mainSource(
            "IslandOverlay.kt")
        val sync = bodyOf(overlay,
            "private fun syncWindowParams(")
        assertFalse(sync.contains(
            "windowAnimations"))
    }

    @Test fun everyBirthViaRoutesThroughTheConstructors() {
        // The routing pin: all four birth
        // vias (build / raise / rebuild /
        // geometry) call buildWindow;
        // buildWindow births with
        // visualWindowParams; visualWindowParams
        // returns sheetWindowParams or derives
        // from exactRectParams; touchProxyParams
        // delegates to exactRectParams. No
        // birth can reach addView around the
        // two zeroed constructors.
        val overlay = mainSource(
            "IslandOverlay.kt")
        assertTrue(overlay.contains(
            "buildWindow()"))
        assertTrue(overlay.contains(
            "buildWindow(\"raise\")"))
        assertTrue(overlay.contains(
            "buildWindow(\"rebuild\")"))
        assertTrue(overlay.contains(
            "buildWindow(\"geometry\")"))
        val birth = bodyOf(overlay,
            "private fun buildWindow(")
        assertTrue(birth.contains(
            "visualWindowParams("))
        assertTrue(birth.contains(
            "wm.addView(view, birthParams)"))
        val visual = bodyOf(overlay,
            "private fun visualWindowParams(")
        assertTrue(visual.contains(
            "sheetWindowParams(phase, prefs)"))
        assertTrue(visual.contains(
            "exactRectParams(kind, phase,"))
        val proxy = bodyOf(overlay,
            "private fun touchProxyParams(")
        assertTrue(proxy.contains(
            "exactRectParams(kind, phase, prefs)"))
    }

    @Test fun homeHasNoWindowToAnimate() {
        // HOME FROZEN, pinned: the home
        // capsule is a composable in the
        // activity window — neither home
        // source names the field, and this
        // build's zero exists only in the
        // overlay host.
        val island = mainSource("Island.kt")
        val main = mainSource("MainActivity.kt")
        assertFalse(island.contains(
            "windowAnimations"))
        assertFalse(main.contains(
            "windowAnimations"))
    }
}
