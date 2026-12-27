package com.walhsys.foldduo

import com.walhsys.bookcore.search.Prediction
import com.walhsys.bookcore.search.PredictionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v220 executing tests — one block per HANDOVER
 * section. The S1 episodes drive the PRODUCTION
 * seams (PredictionListGate's pointer-coupled
 * hold + resolvePredictionPress + the line
 * builders) in the exact sequences the dead-taps
 * investigation filmed, at seam level: this
 * harness has no compose-test runtime, so the
 * dispatch-level synchrony itself (the observers
 * running inside pointer dispatch) is device-
 * proven only — stated in the HANDOVER, not
 * papered over here. Structural pins are labelled
 * as pins where they appear.
 */
class V220Test {

    private fun prediction(candidateId: String,
            label: String, kind: PredictionKind) =
        Prediction(candidateId = candidateId,
            label = label, kind = kind, score = 2.4,
            confidence = 0.5, reasons = emptyList(),
            matchedConceptIds = emptyList())

    private fun mainSource(name: String): String {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        return java.io.File(dir, name).readText()
    }

    // ---------- S1a: pointer-coupled hold ----------

    /** Episode 1 — the SETTLED window (the
     *  investigation's §1b film): a frozen "gami"
     *  list, ten spaced stationary taps on the
     *  completion row. Every tap must pick the
     *  pressed prediction; nothing may drain. */
    @Test fun settledWindowEpisode() {
        val gate = PredictionListGate()
        val list = listOf(
            prediction("compl:gaming", "gaming",
                PredictionKind.COMPLETION),
            prediction("app:com.gaminghub",
                "Gaming Hub",
                PredictionKind.DESTINATION),
            prediction("concept:gaming-news",
                "Gaming news", PredictionKind.CONCEPT))
        // The landing applies (no hold stands).
        assertEquals(list, gate.offer(list))
        repeat(10) { i ->
            val pid = 100L + i
            gate.pointerDown(pid)
            assertTrue(gate.isPressActive)
            // Release-time resolution against the
            // list as it stands — the production
            // function the row's click calls.
            val resolved = resolvePredictionPress(
                "compl:gaming", list)
            assertEquals("compl:gaming",
                resolved?.candidateId)
            // No landing was in flight: the
            // Final-pass settle drains nothing.
            assertNull(gate.pointerUp(pid))
            assertFalse(gate.isHeld)
        }
    }

    /** Episode 2 — the MID-PRESS LANDING (the
     *  v218 case, kept): down on a concept row,
     *  a re-sorted list lands mid-press, up.
     *  The press resolves against the list it
     *  began on; the deferred list applies
     *  behind it, exactly once. In v219 this
     *  protection depended on a collector
     *  coroutine processing the Press first;
     *  here the hold is set by pointerDown —
     *  the same call the row's Initial-pass
     *  observer makes during dispatch. */
    @Test fun midPressLandingEpisode() {
        val gate = PredictionListGate()
        val before = listOf(
            prediction("concept:games", "Games",
                PredictionKind.CONCEPT),
            prediction("app:com.x", "X",
                PredictionKind.DESTINATION))
        assertEquals(before, gate.offer(before))
        gate.pointerDown(7L)
        val reSorted = listOf(
            prediction("app:com.x", "X",
                PredictionKind.DESTINATION),
            prediction("concept:news", "News",
                PredictionKind.CONCEPT),
            prediction("concept:games", "Games",
                PredictionKind.CONCEPT))
        // The landing is DEFERRED by the pointer
        // hold itself — no collector involved.
        assertNull(gate.offer(reSorted))
        // The click resolves by identity against
        // the list as it stands at release: the
        // pre-landing list (the deferred one has
        // not been applied).
        val resolved = resolvePredictionPress(
            "concept:games", before)
        assertEquals("concept:games",
            resolved?.candidateId)
        // The Final-pass settle drains the
        // deferred list exactly once.
        assertEquals(reSorted, gate.pointerUp(7L))
        assertNull(gate.pointerUp(7L))
        assertFalse(gate.isHeld)
        // Landings apply immediately again.
        assertEquals(before, gate.offer(before))
    }

    /** The hold is a SET of pointers: with two
     *  pointers down, the first release must not
     *  drain while the second press still
     *  stands. */
    @Test fun holdSurvivesFirstOfTwoPointers() {
        val gate = PredictionListGate()
        val a = listOf(prediction("app:com.a", "A",
            PredictionKind.DESTINATION))
        val b = listOf(prediction("app:com.b", "B",
            PredictionKind.DESTINATION))
        assertEquals(a, gate.offer(a))
        gate.pointerDown(1L)
        gate.pointerDown(2L)
        assertNull(gate.offer(b))
        // First pointer settles: still held.
        assertNull(gate.pointerUp(1L))
        assertTrue(gate.isPressActive)
        // Second settles: drains, exactly once.
        assertEquals(b, gate.pointerUp(2L))
        assertNull(gate.pointerUp(2L))
        // An unknown pointer id settles nothing
        // and cannot wedge the hold.
        assertNull(gate.pointerUp(99L))
        assertFalse(gate.isHeld)
    }

    /** Episode 3 — FIRST-OPEN (the investigation's
     *  §1a/§3 case): the gate opens under grace.
     *  The first emission bypasses the holds in
     *  the overlay wiring (it IS the first
     *  presented list); the gate contract under
     *  that wiring is what executes here: a
     *  second landing during grace defers, a
     *  press settling during grace does NOT
     *  drain early, and endGrace drains exactly
     *  once. */
    @Test fun firstOpenGraceEpisode() {
        val gate = PredictionListGate()
            .also { it.beginGrace() }
        val second = listOf(
            prediction("app:com.b", "B",
                PredictionKind.DESTINATION))
        val third = listOf(
            prediction("app:com.c", "C",
                PredictionKind.DESTINATION))
        // Second step lands during grace: held.
        assertNull(gate.offer(second))
        // A press begins and settles during
        // grace: the settle must not drain —
        // the grace still stands.
        gate.pointerDown(3L)
        assertNull(gate.pointerUp(3L))
        assertTrue(gate.isHeld)
        // Grace ends (first emission applied +
        // one frame): the deferred list drains,
        // exactly once.
        assertEquals(second, gate.endGrace())
        assertNull(gate.endGrace())
        assertFalse(gate.isHeld)
        assertEquals(third, gate.offer(third))
    }

    /** The first-landing bypass and the
     *  SearchActivity seed are composition
     *  wiring (Android/Compose-bound) — pinned
     *  structurally, labelled as a pin, not an
     *  execution. */
    @Test fun firstOpenWiringPins() {
        val main = mainSource("MainActivity.kt")
        assertTrue(main.contains("firstLandingApplied"))
        assertTrue(main.contains("beginGrace()"))
        assertTrue(main.contains("endGrace()"))
        val search = mainSource("SearchActivity.kt")
        // S1b: the standalone search seeds from
        // the persisted snapshot, not emptyList.
        assertTrue(search.contains("loadSeedApps"))
    }

    // ---------- S1c: whole rows or none ----------

    @Test fun wholeRowsThatFitContract() {
        // Heading alone fits nothing.
        assertEquals(0, wholePredictionRowsThatFit(0))
        assertEquals(0, wholePredictionRowsThatFit(21))
        assertEquals(0, wholePredictionRowsThatFit(
            PREDICTION_HEADING_HEIGHT_DP +
                PREDICTION_ROW_HEIGHT_DP - 1))
        // Heading + exactly one whole row.
        assertEquals(1, wholePredictionRowsThatFit(
            PREDICTION_HEADING_HEIGHT_DP +
                PREDICTION_ROW_HEIGHT_DP))
        // The filmed panel's shape: three whole
        // rows fit; a fourth would be half-cut
        // and is not rendered.
        assertEquals(3, wholePredictionRowsThatFit(
            PREDICTION_HEADING_HEIGHT_DP +
                3 * PREDICTION_ROW_HEIGHT_DP + 40))
        assertEquals(4, wholePredictionRowsThatFit(
            PREDICTION_HEADING_HEIGHT_DP +
                4 * PREDICTION_ROW_HEIGHT_DP))
        // Never negative, however small the cap.
        assertEquals(0, wholePredictionRowsThatFit(-50))
    }

    // ---------- S1d: the synchronous lines ----------

    /** The observability assertion (the
     *  investigation's test 4): the three new
     *  line shapes are exact, pairwise
     *  distinguishable, and carry no query and
     *  no candidate id (§8) — kind + position
     *  only. Together with the v219 outcome
     *  line, every press in the instrumented
     *  path has exactly one arrival shape
     *  (row-down) and exactly one terminal
     *  shape (outcome or cancel). */
    @Test fun synchronousLineShapes() {
        assertEquals("search-row-down kind=compl " +
            "x=120 y=340", rowDownLine("compl", 120, 340))
        assertEquals("search-sheet-down x=640 y=900",
            sheetDownLine(640, 900))
        assertEquals("search-press-cancel kind=concept",
            pressCancelLine("concept"))
        val shapes = listOf(
            rowDownLine("app", 1, 2),
            sheetDownLine(1, 2),
            pressCancelLine("app"),
            pressOutcomeLine("app", true, "Navigate", true),
            pressArrivalLine("app"))
        // Pairwise distinguishable by prefix.
        val prefixes = shapes.map {
            it.substringBefore(' ') }
        assertEquals(prefixes.size,
            prefixes.toSet().size)
        // No line carries an id or a query: the
        // row-down for an app row says kind=app,
        // never the package.
        assertFalse(rowDownLine("app", 3, 4)
            .contains("com."))
    }

    // ---------- S2: snapshot soft-spot closure ----------

    @Test fun snapshotLineShapes() {
        assertEquals("snapshot-save what=apps n=216",
            snapshotSaveLine("apps", 216))
        assertEquals("snapshot-save what=capsule n=0",
            snapshotSaveLine("capsule", 0))
        assertEquals("snapshot-seed n=216",
            snapshotSeedLine(216))
        assertEquals("snapshot-seed n=0",
            snapshotSeedLine(0))
    }

    /** commit() is SharedPreferences plumbing —
     *  Android-bound, cannot execute in this
     *  harness. Pin, labelled as such: the apps
     *  and capsule saves commit; the seed read
     *  and every save leave their lines at the
     *  production call sites. */
    @Test fun snapshotCommitAndLinePins() {
        val derived = mainSource("DerivedHome.kt")
        val appsSeg = derived.substring(
            derived.indexOf("fun saveApps"),
            derived.indexOf("fun loadAppMetas"))
        assertTrue(appsSeg.contains(".commit()"))
        assertFalse(appsSeg.contains(".apply()"))
        assertTrue(appsSeg.contains("snapshotSaveLine"))
        val capsuleSeg = derived.substring(
            derived.indexOf("fun saveCapsule"),
            derived.indexOf("fun loadCapsule"))
        assertTrue(capsuleSeg.contains(".commit()"))
        assertTrue(capsuleSeg.contains("snapshotSaveLine"))
        val main = mainSource("MainActivity.kt")
        assertTrue(main.contains("snapshotSeedLine"))
    }

    // ---------- S3: SearchAppGrid instrumentation ----------

    /** The claim state machine: a clean press
     *  leaves arrival only; a claimed press
     *  reports its cancel EXACTLY once; no
     *  press, no claim; the next press re-arms. */
    @Test fun gridPressTraceClaimLifecycle() {
        val trace = GridPressTrace()
        // No down: a consumed move claims nothing.
        assertFalse(trace.onConsumedMove())
        // A clean press: down, then up, with no
        // consumed move ever fed — no claim is
        // reported for it (arrival line only).
        trace.onDown()
        assertTrue(trace.isDown)
        trace.onUp()
        assertFalse(trace.isDown)
        // After the press, a stray consumed move
        // belongs to no press and claims nothing.
        assertFalse(trace.onConsumedMove())
    }

    @Test fun gridPressTraceClaimFiresOncePerPress() {
        val trace = GridPressTrace()
        trace.onDown()
        // First consumed move: the claim — log it.
        assertTrue(trace.onConsumedMove())
        // Further consumed moves in the same
        // press: no second line.
        assertFalse(trace.onConsumedMove())
        assertFalse(trace.onConsumedMove())
        trace.onUp()
        // A new press re-arms the witness.
        trace.onDown()
        assertTrue(trace.onConsumedMove())
        trace.onUp()
        assertFalse(trace.onConsumedMove())
    }

    @Test fun gridLineShapes() {
        assertEquals("search-grid-down i=0 x=57 y=130",
            gridDownLine(0, 57, 130))
        assertEquals("search-grid-cancel i=5",
            gridCancelLine(5))
        // Index + position only — never a package.
        assertFalse(gridDownLine(2, 1, 1)
            .contains("com."))
    }
}
