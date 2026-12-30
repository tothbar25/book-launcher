package com.walhsys.foldduo

import com.walhsys.bookcore.intent.ConceptMerge
import com.walhsys.bookcore.intent.Contribution
import com.walhsys.bookcore.intent.ContributionBrain
import com.walhsys.bookcore.intent.ContributionEvidence
import com.walhsys.bookcore.intent.ContributionLedger
import com.walhsys.bookcore.intent.ContributionSnapshot
import com.walhsys.bookcore.intent.DecayedWeight
import com.walhsys.bookcore.intent.MergedConceptProfile
import com.walhsys.bookcore.search.Prediction
import com.walhsys.bookcore.search.PredictionKind
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** v217 — predictive-search keystroke workload (S1),
 *  row identity (S2), search timing measurability
 *  (S3). Executing tests per HANDOVER section: each
 *  runs the production seam it names (the profile
 *  cache, the press resolver, the timed pass), not
 *  a model of it. The wiring that is Android-bound
 *  (composition, DiagLog's file) is pinned
 *  structurally in the last test, in the V216
 *  pattern. */
class V217Test {

    private val t0 = 1_767_000_000_000L

    private fun mainSrc(name: String): String {
        val f = File("app/src/main/java/com/walhsys/" +
            "foldduo/$name")
        assertTrue("source found: $name", f.isFile)
        return f.readText()
    }

    private fun ownSnapshot(delta: Double):
            ContributionSnapshot {
        val ledger = ContributionLedger("dev-x")
        ledger.fold(Contribution(
            conceptId = "weather",
            brain = ContributionBrain.PERSONAL,
            evidence = ContributionEvidence.ENGAGED,
            confidence = 1.0, delta = delta,
            sourceApp = "LAUNCHER",
            originDevice = "dev-x", atMs = t0))
        return ledger.snapshot(
            ContributionBrain.PERSONAL, t0 + 1_000L)
    }

    private fun remoteText(origin: String,
                           concept: String,
                           weight: Double,
                           atMs: Long): String =
        ConceptMerge.encodeSnapshot(
            ContributionSnapshot(
                originDevice = origin,
                brain = ContributionBrain.PERSONAL,
                generatedAtMs = atMs,
                positive = mapOf(concept to
                    DecayedWeight(weight, atMs)),
                negative = emptyMap()))

    // ---------- S1: profile parsed once ----------

    /** A simulated typing session: 8 keystrokes,
     *  clock advancing, inputs unchanged. The parse
     *  and the merge must each run exactly ONCE for
     *  the whole session (v216: 8 parses of every
     *  stored snapshot + 8 full merges); a snapshot
     *  landing, and own learning landing, must each
     *  cost exactly one recompute and then settle. */
    @Test fun profileParsedOncePerTypingSession() {
        val cache = MergedProfileCache()
        val own = ownSnapshot(0.5)
        val remotes = listOf(
            remoteText("dev-b", "football", 1.2, t0),
            remoteText("dev-c", "cooking", 0.9, t0))
        var first: MergedConceptProfile? = null
        repeat(8) { i ->
            val p = cache.merged(own, remotes, "",
                t0 + i * 120L)
            if (first == null) first = p
            else assertSame(
                "keystroke $i re-merged the profile",
                first, p)
        }
        assertEquals("one parse per stored snapshot " +
            "per session", 2, cache.parseCount)
        assertEquals("one merge per session", 1,
            cache.mergeCount)
        // The cached profile is the REAL merged
        // profile: both remote concepts are in it.
        assertTrue(first!!.effectiveWeight(
            "football", t0) > 0.0)
        assertTrue(first!!.effectiveWeight(
            "cooking", t0) > 0.0)
        assertTrue(first!!.effectiveWeight(
            "weather", t0) > 0.0)

        // A sibling snapshot lands (content changes):
        // exactly one recompute, then settled again.
        val remotes2 = listOf(
            remoteText("dev-b", "football", 2.4,
                t0 + 60_000L),
            remotes[1])
        val p2 = cache.merged(own, remotes2, "",
            t0 + 61_000L)
        assertNotSame(first, p2)
        assertEquals(4, cache.parseCount)
        assertEquals(2, cache.mergeCount)
        assertSame(p2, cache.merged(own, remotes2,
            "", t0 + 62_000L))
        assertEquals(2, cache.mergeCount)

        // Own learning lands: one more recompute.
        cache.merged(ownSnapshot(1.5), remotes2,
            "", t0 + 63_000L)
        assertEquals(3, cache.mergeCount)
        assertEquals(6, cache.parseCount)
    }

    // ---------- S2: row identity ----------

    private fun pred(id: String, score: Double) =
        Prediction(candidateId = id,
            label = id.removePrefix("app:"),
            kind = PredictionKind.DESTINATION,
            score = score, confidence = 1.0,
            reasons = emptyList(),
            matchedConceptIds = emptyList())

    /** The filmed failure, executed against the
     *  production resolver the rows call at
     *  release: finger down on app:b, the list
     *  re-sorts mid-press so app:a now occupies
     *  app:b's old position — the press must land
     *  on app:b (the pressed prediction), NOT on
     *  the row that slid into its place. When the
     *  pressed prediction is gone from the list,
     *  the press resolves to null: an honest
     *  cancel, never a redirect. */
    @Test fun rowIdentityStableAcrossResort() {
        val a = pred("app:a", 3.0)
        val b = pred("app:b", 2.0)
        val c = pred("app:c", 1.0)
        val before = listOf(a, b, c)
        val pressed = before[1]
        assertEquals("app:b", pressed.candidateId)

        val resorted = listOf(c, a, b)
        assertSame("the press follows the pressed " +
            "prediction through the re-sort",
            b, resolvePredictionPress(
                pressed.candidateId, resorted))

        assertNull("pressed prediction gone = " +
            "honest cancel",
            resolvePredictionPress(
                pressed.candidateId, listOf(c, a)))

        assertSame(b, resolvePredictionPress(
            pressed.candidateId, before))
    }

    // ---------- S3: timing line ----------

    /** The timed pass the production entry point
     *  runs, with a scripted clock: the emitted
     *  line carries the two REAL durations of the
     *  two halves (profile 5 ms, predict 7 ms on
     *  the script), the query LENGTH only — and
     *  the pass returns the predict half's list
     *  untouched, computed from the profile the
     *  profile half produced. */
    @Test fun timingLineCarriesRealDurations() {
        val lines = mutableListOf<String>()
        val times = ArrayDeque(listOf(
            0L, 5_000_000L, 12_000_000L))
        val profile = MergedConceptProfile(
            ContributionBrain.PERSONAL, t0,
            emptyMap(), emptyMap())
        val expected = listOf(pred("app:a", 1.0))
        val out = timedPredictPass(
            profile = { profile },
            predict = { p ->
                assertSame(profile, p)
                expected },
            queryLength = 7,
            emit = { lines += it },
            nanoTime = { times.removeFirst() })
        assertSame(expected, out)
        assertEquals(listOf(
            "search-predict len=7 profileMs=5 " +
                "predictMs=7"), lines)
        // The formatter itself, directly: lengths
        // and durations only, no text channel.
        assertEquals(
            "search-predict len=0 profileMs=0 " +
                "predictMs=42",
            searchPredictDiagLine(0, 0L, 42L))
    }

    // ---------- wiring pins (Android-bound) -------

    /** Structural pins, in the V216 pattern, for
     *  the parts the JVM cannot execute (Compose
     *  composition, the store's Context): the
     *  executing tests above prove the seams; these
     *  prove the seams are what the app runs. */
    @Test fun searchPathWiringPins() {
        val store = mainSrc("LearningStore.kt")
        assertTrue("mergedProfile routes through " +
            "the once-per-content cache",
            store.contains("profileCache.merged("))
        assertFalse("the per-read re-parse path " +
            "is gone",
            store.contains("remoteSnapshotsLocked"))
        val main = mainSrc("MainActivity.kt")
        assertFalse("predictions no longer compute " +
            "synchronously in composition",
            main.contains(
                "val predictions = remember(query,"))
        assertTrue("predictions are debounced",
            main.contains("delay(120)"))
        assertTrue("predictions run off the main " +
            "thread",
            main.contains("Dispatchers.Default"))
        assertTrue("the describe scan is shared " +
            "(describedScores hand-off)",
            main.contains("describedScores ="))
        val section = mainSrc("PredictiveSection.kt")
        assertTrue("rows are keyed by candidateId",
            section.contains("key(p.candidateId)"))
        // v219 (T1): the call sits one indent level
        // deeper (the click path gained the press
        // gate's end-press tail); the wiring it pins
        // — identity resolution at release — is
        // unchanged. Literal re-oracled to the
        // current formatting, disclosed in the
        // v219 HANDOVER.
        assertTrue("rows resolve the press by " +
            "identity at release",
            section.contains(
                "resolvePredictionPress(\n" +
                    "                            p.candidateId, " +
                    "predictions)"))
    }
}
