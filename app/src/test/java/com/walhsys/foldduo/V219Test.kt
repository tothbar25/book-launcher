package com.walhsys.foldduo

import com.walhsys.bookcore.search.ContentTopics
import com.walhsys.bookcore.search.Prediction
import com.walhsys.bookcore.search.PredictionKind
import com.walhsys.bookcore.search.describeConcepts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v219 executing tests — one block per HANDOVER
 * section. Every test drives the production seam
 * (the pure gate/codec/policy/decision functions
 * the surfaces call), never a copy of the logic.
 */
class V219Test {

    private fun prediction(candidateId: String,
            label: String, kind: PredictionKind) =
        Prediction(candidateId = candidateId,
            label = label, kind = kind, score = 2.4,
            confidence = 0.5, reasons = emptyList(),
            matchedConceptIds = emptyList())

    // ---------- L1: derived-home codecs ----------

    @Test fun appMetaCodecRoundTrips() {
        val metas = listOf(
            AppMeta("Gaming\tNews%", "com.x", "com.x.Main",
                42, "Games", "Games", 123L),
            AppMeta("Plain", "com.y", "com.y.A", -7,
                "Tools", "Tools", 0L))
        assertEquals(metas,
            decodeAppMetas(encodeAppMetas(metas)))
        assertEquals(emptyList<AppMeta>(),
            decodeAppMetas(""))
    }

    @Test fun shelfCodecRoundTrips() {
        val s = ShelfSnapshot(listOf("com.a", "com.b"),
            "Most used", 999L)
        assertEquals(s, decodeShelf(encodeShelf(s)))
        val noReason = ShelfSnapshot(listOf("com.a"),
            null, 5L)
        assertEquals(noReason,
            decodeShelf(encodeShelf(noReason)))
        assertNull(decodeShelf(""))
    }

    @Test fun feedCodecRoundTrips() {
        val item = NewsItem("Title | One", "https://x",
            "Src", "src-id", "Top", "today", 42L,
            null, listOf("a", "b"), "news")
        val snap = FeedSnapshot("k1,k2", 777L,
            listOf(item))
        assertEquals(snap, decodeFeed(encodeFeed(snap)))
        assertNull(decodeFeed(""))
    }

    @Test fun capsuleCodecRoundTrips() {
        val recs = listOf(
            CapsuleRecord("key1", "com.a", 7, "App A",
                "Title", "Text body", true, false,
                false, 100L),
            CapsuleRecord("key2", "com.b", 8, "App B",
                "Call", "", false, false, true, 200L))
        assertEquals(recs,
            decodeCapsule(encodeCapsule(recs)))
        // The event a cold birth seeds carries the
        // record's identity/content (no icon, no
        // intent — the documented fallbacks).
        val ev = capsuleEventOf(recs[0])
        assertEquals("key1", ev.key)
        assertEquals("Title", ev.title)
        assertEquals("com.a", ev.pkg)
        assertNull(ev.contentIntent)
    }

    // ---------- L5: trim policy ----------

    @Test fun trimPolicyLevels() {
        // Below TRIM_MEMORY_RUNNING_LOW (10): nothing.
        assertEquals(0, iconTrimAction(5))
        // RUNNING_LOW (10) through MODERATE (60):
        // halve. COMPLETE (80): empty.
        assertEquals(1, iconTrimAction(10))
        assertEquals(1, iconTrimAction(15))
        assertEquals(1, iconTrimAction(60))
        assertEquals(2, iconTrimAction(80))
    }

    // ---------- T1: the press gate (F1) ----------

    @Test fun gateDefersLandingsDuringPress() {
        val gate = PredictionListGate()
        val a = listOf(prediction("concept:games",
            "Games", PredictionKind.CONCEPT))
        val b = listOf(prediction("app:com.x", "X",
            PredictionKind.DESTINATION))
        // No press: landings apply immediately.
        assertEquals(a, gate.offer(a))
        // Press begins: the next landing is
        // DEFERRED, not applied — the pressed row
        // can neither be disposed nor displaced.
        gate.beginPress()
        assertNull(gate.offer(b))
        assertTrue(gate.isPressActive)
        // A second landing replaces the deferred
        // one (latest wins, still deferred).
        val c = listOf(prediction("concept:news",
            "News", PredictionKind.CONCEPT))
        assertNull(gate.offer(c))
        // Press ends: the deferred list is handed
        // back for application, exactly once.
        assertEquals(c, gate.endPress())
        assertNull(gate.endPress())
        assertFalse(gate.isPressActive)
        // And landings apply immediately again.
        assertEquals(b, gate.offer(b))
    }

    @Test fun pressOutcomeLineNeverCarriesQuery() {
        val line = pressOutcomeLine("concept", true,
            "ExecuteSearch", true)
        assertEquals("search-press kind=concept " +
            "outcome=resolved effect=ExecuteSearch " +
            "occurred=1", line)
        val cancelled = pressOutcomeLine("app", false,
            "none", false)
        assertTrue(cancelled.contains("outcome=cancelled"))
        assertTrue(cancelled.contains("occurred=0"))
        assertEquals("concept",
            predictionKindToken("concept:gaming-news"))
        assertEquals("app",
            predictionKindToken("app:com.example"))
    }

    // ---------- T2-B: Route B over the WHOLE table ----------

    /** The golden-table test (Route B adoption):
     *  for EVERY record in both vocabulary tables,
     *  the executed term is the record's curated
     *  searchPhrase, the display name is its
     *  displayName, the pick effect executes the
     *  phrase and the row title promises it. The
     *  table itself is the oracle — the Engine
     *  dept's frozen golden table, not two filmed
     *  rows. */
    @Test fun everyConceptExecutesItsSearchPhrase() {
        val ids = LinkedHashSet<String>()
        for (c in describeConcepts) {
            ids += c.id
            val p = prediction("concept:${c.id}",
                c.displayName, PredictionKind.CONCEPT)
            assertEquals("phrase for ${c.id}",
                c.searchPhrase, conceptSearchText(p))
            assertEquals("displayName for ${c.id}",
                c.displayName, conceptDisplayName(c.id))
            assertEquals(
                PredictionPickEffect.ExecuteSearch(
                    c.searchPhrase),
                predictionPickEffect(p, "anything"))
            assertEquals(
                "${c.displayName} → ${c.searchPhrase}",
                predictionRowTitle(p))
        }
        for (t in ContentTopics.all) {
            if (t.id in ids) continue
            ids += t.id
            val p = prediction("concept:${t.id}",
                t.displayName, PredictionKind.CONCEPT)
            assertEquals("phrase for ${t.id}",
                t.searchPhrase, conceptSearchText(p))
            assertEquals("displayName for ${t.id}",
                t.displayName, conceptDisplayName(t.id))
        }
        assertTrue("vocabulary must be non-trivial",
            ids.size >= 40)
        // The filmed case, pinned by name.
        val gn = prediction("concept:gaming-news",
            "Gaming news", PredictionKind.CONCEPT)
        assertEquals("gaming news",
            conceptSearchText(gn))
        assertEquals("Gaming news",
            conceptDisplayName("gaming-news"))
    }

    // ---------- S-GATES: touch-down gates ----------

    /** (a) A down on EMPTY RAIL above the dock is
     *  no longer gated: the old strip test would
     *  have caught it (x in the rail), the bounds
     *  test misses it, so the pull tracks. */
    @Test fun railAboveDockFires() {
        val dock = GateRectF(900f, 800f, 1000f, 1400f)
        assertFalse(dockGateHit(950f, 200f, dock,
            fallbackStripHit = true))
        assertNull(pullDownGate(false, false, false,
            false, false,
            dockGateHit(950f, 200f, dock, true),
            touchedCode = 0))
    }

    /** (a) A down ON the dock surface stays gated. */
    @Test fun onDockDoesNotFire() {
        val dock = GateRectF(900f, 800f, 1000f, 1400f)
        assertTrue(dockGateHit(950f, 1100f, dock,
            fallbackStripHit = true))
        assertEquals(PullGate.DOCK,
            pullDownGate(false, false, false, false,
                false, true, touchedCode = 0))
    }

    /** (a) Before the dock ever publishes bounds,
     *  the strip fallback stands. */
    @Test fun dockFallbackBeforeFirstLayout() {
        assertTrue(dockGateHit(950f, 200f, null,
            fallbackStripHit = true))
        assertFalse(dockGateHit(100f, 200f, null,
            fallbackStripHit = false))
    }

    /** (b) The Suggested shelf's bounds are
     *  pull-exempt: a down on the shelf tracks. */
    @Test fun shelfBoundsArePullExempt() {
        val shelf = GateRectF(0f, 300f, 1000f, 600f)
        assertFalse(widgetGateHit(500f, 450f,
            mapOf(7 to shelf), setOf(7)))
        assertNull(pullDownGate(false, false, false,
            widgetGateHit(500f, 450f,
                mapOf(7 to shelf), setOf(7)),
            false, false, touchedCode = 0))
    }

    /** (b) A native hosted widget's bounds stay
     *  gated (v135 protection intact). */
    @Test fun nativeWidgetStaysGated() {
        val w = GateRectF(0f, 300f, 500f, 600f)
        assertTrue(widgetGateHit(250f, 450f,
            mapOf(9 to w), emptySet()))
        assertEquals(PullGate.WIDGET,
            pullDownGate(false, false, false,
                true, false, false, touchedCode = 0))
        // Outside every bound: no gate.
        assertFalse(widgetGateHit(750f, 450f,
            mapOf(9 to w), emptySet()))
    }

    /** (c) Every gate a down can die at maps to a
     *  distinct GestureStats id — the recording
     *  contract (the record call itself is the
     *  detector's, at the skip). */
    @Test fun everyGateHasAStatsId() {
        val ids = PullGate.values().map {
            gateStatsId(it) }
        assertEquals(ids.size, ids.toSet().size)
        assertTrue(ids.all { it.startsWith("gate-") })
        assertEquals(PullGate.EDIT,
            pullDownGate(true, false, false, false,
                false, false, 0))
        assertEquals(PullGate.MULTI,
            pullDownGate(false, false, true, false,
                false, false, 0))
        assertEquals(PullGate.ISLAND,
            pullDownGate(false, false, false, false,
                true, false, 0))
        assertEquals(PullGate.PAGE,
            pullDownGate(false, false, false, false,
                false, false, -1))
        assertEquals(PullGate.PAGE,
            pullDownGate(false, false, false, false,
                false, false, null))
    }

    // ---------- T1-D (D2): the arrival line ----------

    /** The arrival line is its own shape, distinct
     *  from the outcome line, kind-only (§8): the
     *  pair brackets a press so one diagnostics
     *  share separates arrival worlds. */
    @Test fun arrivalLineIsDistinctFromOutcome() {
        assertEquals("search-press-arrive kind=app",
            pressArrivalLine("app"))
        assertEquals("search-press-arrive kind=concept",
            pressArrivalLine(
                predictionKindToken("concept:games")))
        val outcome = pressOutcomeLine("app", false,
            "none", false)
        assertTrue(outcome.startsWith("search-press "))
        assertFalse(outcome.startsWith(
            "search-press-arrive"))
    }

    // ---------- T3-1a: tagged predictions ----------

    @Test fun branchFollowsTheTaggedList() {
        val zero = TaggedPredictions("", listOf(
            prediction("app:com.g", "Gmail",
                PredictionKind.DESTINATION)))
        // At rest the branch is the zero-query one.
        assertEquals("", predictiveBranchQuery(zero))
        // The user types: until the emission FOR
        // THAT QUERY lands, the state still carries
        // the zero tag — the branch must NOT flip
        // to a "Predicted" heading over zero rows.
        assertEquals("", predictiveBranchQuery(zero))
        // The emission lands, tagged with its
        // query: NOW the branch flips, with the
        // matching list under the matching heading.
        val typed = TaggedPredictions("game", listOf(
            prediction("concept:games", "Games",
                PredictionKind.CONCEPT)))
        assertEquals("game",
            predictiveBranchQuery(typed))
        assertEquals("Games",
            typed.items.single().label)
    }

    // ---------- T3-cut: end-distance contract ----------

    @Test fun endDistanceDistinguishesUnmeasuredFromFits() {
        // Measured fit: never fades.
        assertEquals(0f, scrollEndDistancePx(0, 0, true),
            0.001f)
        assertEquals(0f, scrollEndDistancePx(-5, 0, true),
            0.001f)
        // Measured overflow: the real remaining
        // distance.
        assertEquals(120f,
            scrollEndDistancePx(300, 180, true), 0.001f)
        assertEquals(0f,
            scrollEndDistancePx(300, 300, true), 0.001f)
        // Unmeasured (Int.MAX_VALUE): the DEFAULT
        // keeps the settled behaviour (0 — no
        // fade); the ARMED surface (search panel)
        // reads "more below", so a straddling row
        // fades from the first frame instead of
        // being hard-clipped.
        assertEquals(0f, scrollEndDistancePx(
            Int.MAX_VALUE, 0, false), 0.001f)
        assertEquals(Float.MAX_VALUE,
            scrollEndDistancePx(Int.MAX_VALUE, 0, true),
            0.001f)
    }

    // ---------- S-BATT: prompt policy + row state ----------

    @Test fun batteryPromptShowsExactlyOnce() {
        // Unasked + unexempt: SHOW.
        assertEquals(BatteryPromptDecision.SHOW,
            batteryPromptDecision(asked = false,
                exempt = false))
        // After dismissal (asked persisted): never
        // again.
        assertEquals(BatteryPromptDecision.SKIP_ASKED,
            batteryPromptDecision(asked = true,
                exempt = false))
        // After a decision that granted: exempt
        // wins regardless.
        assertEquals(BatteryPromptDecision.SKIP_EXEMPT,
            batteryPromptDecision(asked = true,
                exempt = true))
        // Exempt without ever being asked (granted
        // via system settings): no prompt either.
        assertEquals(BatteryPromptDecision.SKIP_EXEMPT,
            batteryPromptDecision(asked = false,
                exempt = true))
    }

    @Test fun batteryRowStateReflectsExemption() {
        assertTrue(batteryRowStateText(true)
            .startsWith("Already exempt"))
        assertTrue(batteryRowStateText(false)
            .startsWith("Not exempt"))
    }
}
