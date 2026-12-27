package com.walhsys.foldduo
import com.walhsys.bookcore.sync.UNDO_WARNING
import com.walhsys.bookcore.sync.filterSyncRecords
import com.walhsys.bookcore.sync.generateRecoveryKey
import com.walhsys.bookcore.sync.normaliseRecoveryKey
import com.walhsys.bookcore.sync.recoveryKeyId

import com.walhsys.bookcore.intent.Contribution
import com.walhsys.bookcore.intent.ContributionBrain
import com.walhsys.bookcore.intent.ContributionEvidence
import com.walhsys.bookcore.intent.ContributionLedger
import com.walhsys.bookcore.intent.ContributionSnapshot
import com.walhsys.bookcore.intent.DecayedWeight
import com.walhsys.bookcore.sync.conceptHash
import com.walhsys.bookcore.sync.conceptSyncFields
import com.walhsys.bookcore.sync.snapshotFromConceptFields
import com.walhsys.bookcore.intent.IntentProfile
import com.walhsys.bookcore.intentsearch.CooldownTracker
import com.walhsys.bookcore.intentsearch.EngineRequest
import com.walhsys.bookcore.intentsearch.EngineState
import com.walhsys.bookcore.intentsearch.EngineTransport
import com.walhsys.bookcore.intentsearch.IntentSearchCopy
import com.walhsys.bookcore.intentsearch.IntentSearchEngine
import com.walhsys.bookcore.intentsearch.IntentSearchSettings
import com.walhsys.bookcore.intentsearch.MergedResult
import com.walhsys.bookcore.intentsearch.ParseOutcome
import com.walhsys.bookcore.intentsearch.PendingThirdSeat
import com.walhsys.bookcore.intentsearch.ProfileIntentScorer
import com.walhsys.bookcore.intentsearch.ProviderAdapter
import com.walhsys.bookcore.intentsearch.RawResponse
import com.walhsys.bookcore.intentsearch.SearchFallback
import com.walhsys.bookcore.intentsearch.SearchResult
import com.walhsys.bookcore.intentsearch.EngineVerificationStatus
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v216 — crash-loop fix (lead), Intent Search
 *  integration, §15 wipe-epoch adoption, rule-10 undo.
 *  Executing tests per HANDOVER section. The three
 *  section-1 idempotence tests are the fixed
 *  counterparts of the scratch reproduction that
 *  FAILED on v215 code (ReproV216Test, run 26 Dec
 *  21:5x against the v215 tree: 3 run / 3 failures —
 *  publish hash never stable, exchange never
 *  converging, snapshot guard never skipping identical
 *  content; the file was deleted once the evidence was
 *  recorded, per the trace's §6 test design). */
class V216Test {

    private val t0 = 1_767_000_000_000L

    private fun mainSrc(name: String): String {
        val f = File("app/src/main/java/com/walhsys/" +
            "foldduo/$name")
        assertTrue("source found: $name", f.isFile)
        return f.readText()
    }

    // ---------- S1: crash-loop fix ----------

    /** The exact record shapes publishSyncToBrowser
     *  builds, stamped at two different publish times. */
    private fun publishRecords(now: Long): List<SyncRecord> =
        filterSyncRecords(listOf(
            SyncRecord(SyncCategory.LAUNCHER_SUGGESTIONS.id,
                "com.example.app", now,
                fields = mapOf(
                    "label" to "Example",
                    "package" to "com.example.app",
                    "reason" to "Suggested for you")),
            SyncRecord(SyncCategory.INTENT.id,
                "concept-weights", now,
                fields = mapOf(
                    conceptHash("weather") to "500")),
            SyncRecord(SyncCategory.SETTINGS.id,
                "portable-settings", now,
                fields = mapOf(
                    "searchProviderId" to "duckduckgo"))))

    @Test fun publishContentHashStableAcrossClock() {
        // Fails on v215's gate (serialiseSyncRecords
        // carries the fresh stamps); the content hash
        // must not care when the records were stamped.
        assertEquals(
            syncRecordsContentHash(publishRecords(t0)),
            syncRecordsContentHash(
                publishRecords(t0 + 60_000L)))
    }

    @Test fun publishContentHashChangesWithContent() {
        val changed = publishRecords(t0).map {
            if (it.id == "portable-settings")
                it.copy(fields = mapOf(
                    "searchProviderId" to "bing"))
            else it }
        assertNotEquals(
            syncRecordsContentHash(publishRecords(t0)),
            syncRecordsContentHash(changed))
    }

    @Test fun exchangeConvergesWithContentHash() {
        // The fleet exchange model from the
        // reproduction: publish, consume, answer… with
        // unchanged content must reach the fixed point
        // after ONE publish (v215: 6 publishes in 6
        // rounds, forever).
        var lastHash: String? = null
        var publishes = 0
        var clock = t0
        repeat(6) {
            clock += 5_000L
            val h = syncRecordsContentHash(
                publishRecords(clock))
            if (h != lastHash) { publishes++; lastHash = h }
        }
        assertEquals(1, publishes)
    }

    private fun snapshotAt(generatedAt: Long):
            ContributionSnapshot {
        val ledger = ContributionLedger("dev-x")
        ledger.fold(Contribution(
            conceptId = "weather",
            brain = ContributionBrain.PERSONAL,
            evidence = ContributionEvidence.ENGAGED,
            confidence = 1.0, delta = 0.5,
            sourceApp = "LAUNCHER",
            originDevice = "dev-x", atMs = t0))
        val fields = conceptSyncFields(ledger.snapshot(
            ContributionBrain.PERSONAL, t0 + 1_000L))
        return snapshotFromConceptFields("dev-x", fields,
            generatedAt, setOf("weather"))
    }

    @Test fun snapshotContentKeyIgnoresStamps() {
        assertEquals(snapshotContentKey(snapshotAt(t0)),
            snapshotContentKey(
                snapshotAt(t0 + 86_400_000L)))
    }

    @Test fun remoteSnapshotReplacesRules() {
        val a = snapshotAt(t0 + 10_000L)
        val sameContentNewerStamp =
            snapshotAt(t0 + 99_000L)
        assertTrue(remoteSnapshotReplaces(null, a))
        // Identical content, fresher wire stamp: NO-OP
        // (v215 replaced on every delivery).
        assertFalse(remoteSnapshotReplaces(a,
            sameContentNewerStamp))
        assertEquals(snapshotContentKey(a),
            snapshotContentKey(sameContentNewerStamp))
        // Genuinely different content: newer wins,
        // older loses.
        val other = ContributionSnapshot(
            originDevice = "dev-x",
            brain = ContributionBrain.PERSONAL,
            generatedAtMs = t0 + 50_000L,
            positive = mapOf("football" to
                DecayedWeight(0.7, t0 + 50_000L)),
            negative = emptyMap())
        assertTrue(remoteSnapshotReplaces(a, other))
        assertFalse(remoteSnapshotReplaces(other, a))
    }

    @Test fun syncEntryPointsConsultSafeModeGate() {
        // Structural pin (the V163 pattern — the gate
        // itself is Android-bound): both sync entry
        // points and the process-start kick must route
        // through the one gate, and consume must no
        // longer apply epochs wholesale.
        val sync = mainSrc("SyncLauncher.kt")
        assertTrue(sync.contains(
            "fun syncWorkAllowed(context: Context)"))
        assertTrue("receiver gated",
            sync.contains("if (!syncWorkAllowed(ctx)) " +
                "return"))
        assertTrue("kick gated",
            sync.contains("fun kickSameDeviceSync" +
                "(ctx: Context) {\n    if (!syncWorkAllowed(ctx)) return"))
        assertFalse("consume no longer applies epochs " +
            "wholesale",
            sync.contains("applyWipeLocally(ctx, store, epoch)"))
        val crash = mainSrc("CrashGuard.kt")
        assertTrue("process-start kick gated",
            crash.contains("if (syncWorkAllowed(this))"))
        assertTrue("crash ring recorded",
            crash.contains("orbitCrashTimes"))
    }

    // ---------- S2: Intent Search ----------

    @Test fun intentSearchDefaultPanelIsTheDuo() {
        // Option C of record (Decision 4): DuckDuckGo +
        // Bing by default; Qwant opt-in and visibly
        // SUCCESS_UNVERIFIED; the third seat pending.
        assertEquals(listOf("duckduckgo", "bing"),
            IntentSearchSettings.DEFAULT_PANEL)
        assertEquals(listOf("duckduckgo", "bing"),
            IntentSearchSettings().panelEngineIds)
        assertEquals(listOf("duckduckgo", "bing", "qwant"),
            IntentSearchSettings(
                optedInEngineIds = setOf("qwant"))
                .panelEngineIds)
        assertEquals(
            EngineVerificationStatus.SUCCESS_UNVERIFIED,
            IntentSearchSettings.verificationStatus(
                "qwant"))
        assertEquals(
            EngineVerificationStatus.CAPTURE_VERIFIED,
            IntentSearchSettings.verificationStatus(
                "duckduckgo"))
        assertTrue(PendingThirdSeat.IS_PENDING)
        assertEquals(listOf("mojeek", "qwant"),
            PendingThirdSeat.candidateEngineIds)
        assertTrue(IntentSearchCopy.DEFAULT_PANEL_LINE
            .contains("DuckDuckGo and Bing"))
        assertTrue(IntentSearchCopy.QWANT_UNVERIFIED_LINE
            .contains("not been verified"))
    }

    @Test fun intentSearchFallbackNeedsAChosenProvider() {
        // Decision 1: no chosen provider -> NO fallback
        // (and no Google default anywhere).
        assertNull(SearchFallback.url("poole",
            IntentSearchSettings()))
        val chosen = SearchFallback.url("poole",
            IntentSearchSettings(
                fallbackProviderId = "duckduckgo"))
        assertTrue(chosen!!.startsWith(
            "https://duckduckgo.com/?q="))
        assertTrue(SearchFallback.isThin(1, 10))
        assertTrue(SearchFallback.isThin(2, 2))
        assertFalse(SearchFallback.isThin(2, 3))
    }

    private class FakeAdapter(
        override val engineId: String,
        private val outcome: ParseOutcome,
    ) : ProviderAdapter {
        override val displayName = engineId
        override fun buildRequest(query: String) =
            EngineRequest(engineId,
                "https://example.invalid/?q=$query")
        override fun parse(response: RawResponse) = outcome
    }

    @Test fun intentSearchPrivateModeFetchesNothing() {
        var fetches = 0
        val engine = IntentSearchEngine(
            EngineTransport { fetches++; RawResponse(200, "") },
            CooldownTracker())
        val report = engine.search("poole",
            privateMode = true)
        assertEquals(0, fetches)
        assertTrue(report.privateMode)
        assertTrue(report.results.isEmpty())
        assertEquals(IntentSearchCopy.PRIVATE_MODE_LINE,
            report.headerLine)
    }

    @Test fun intentSearchFanOutMergesAndReports() {
        val ddg = FakeAdapter("duckduckgo",
            ParseOutcome.Results(listOf(
                SearchResult("Poole Harbour",
                    "https://example.com/poole",
                    "Boats and ferries", "duckduckgo", 1),
                SearchResult("Poole Weather",
                    "https://example.com/weather",
                    "Rain later", "duckduckgo", 2))))
        val bing = FakeAdapter("bing",
            ParseOutcome.Results(listOf(
                SearchResult("Poole Harbour",
                    "https://example.com/poole/",
                    "Harbour guide", "bing", 1))))
        val engine = IntentSearchEngine(
            EngineTransport { RawResponse(200, "") },
            CooldownTracker(),
            adapters = mapOf("duckduckgo" to ddg,
                "bing" to bing))
        val report = engine.search("poole harbour")
        assertEquals("2 of 2 engines answered",
            report.headerLine)
        assertEquals(2, report.answeredCount)
        // The page both engines rank #1 tops the merged
        // list, deduped by canonical URL.
        assertEquals("https://example.com/poole",
            report.results.first().result.canonicalUrl)
        assertEquals(2, report.results.size)
    }

    @Test fun intentSearchBlockedEngineCoolsDown() {
        val qwant = FakeAdapter("qwant",
            ParseOutcome.Blocked("HTTP 403"))
        val engine = IntentSearchEngine(
            EngineTransport { RawResponse(403, "") },
            CooldownTracker(),
            adapters = mapOf("qwant" to qwant))
        val settings = IntentSearchSettings(
            optedInEngineIds = setOf("qwant"))
        val first = engine.search("poole",
            settings = settings)
        val qwantFirst = first.outcomes.first {
            it.engineId == "qwant" }
        assertEquals(EngineState.BLOCKED,
            qwantFirst.state)
        val second = engine.search("poole",
            settings = settings)
        val qwantSecond = second.outcomes.first {
            it.engineId == "qwant" }
        assertEquals(EngineState.SKIPPED_COOLDOWN,
            qwantSecond.state)
    }

    @Test fun intentScorerBoostsClassifiedResults() {
        // The module seam the Launcher scorer composes:
        // a classified result whose concept the profile
        // carries is boosted with a plain reason; an
        // unclassified one is untouched.
        val ledger = ContributionLedger("dev-x")
        ledger.fold(Contribution(
            conceptId = "weather",
            brain = ContributionBrain.PERSONAL,
            evidence = ContributionEvidence.ENGAGED,
            confidence = 1.0, delta = 0.5,
            sourceApp = "LAUNCHER",
            originDevice = "dev-x", atMs = t0))
        val profile = com.walhsys.bookcore.intent
            .ConceptMerge.merge(
                ContributionBrain.PERSONAL,
                listOf(ledger.snapshot(
                    ContributionBrain.PERSONAL, t0)),
                t0)
        val scorer = ProfileIntentScorer(profile,
            mapOf("weather" to "the weather"))
        val classified = MergedResult(
            title = "Poole weather", url = "https://x",
            canonicalUrl = "https://x", snippet = "",
            sources = mapOf("bing" to 1), rrfScore = 0.01,
            conceptIds = setOf("weather"))
        val ev = scorer.evaluate(classified, t0)
        assertTrue(ev.boost > 0.0)
        assertTrue(ev.reason!!.contains("the weather"))
        val plain = scorer.evaluate(
            classified.copy(conceptIds = emptySet()), t0)
        assertEquals(0.0, plain.boost, 0.0)
        assertNull(plain.reason)
    }

    // ---------- S3: §15 adoption ----------

    private fun epoch(level: Int, at: Long) = WipeEpoch(
        "wipe-test-$level-$at", setOf("learned"), at,
        level)

    // v222 (Commission 2, Step 4 — pin re-oracled
    // BY THE ADOPTION, disclosed in the v222
    // HANDOVER): the local epochFreshness /
    // epochNeedsConsent functions are deleted; the
    // §15 decisions are EpochCore's. These two tests
    // keep their original EXPECTED VALUES and now
    // execute them against the core functions the
    // production landing calls: classifyEpochLanding
    // with pairedAt = 0 (the input the local form
    // lacked; 0 = no pairing constraint) and
    // epochAction, where "needs consent" is exactly
    // action == DEFER_CONSENT with no applied /
    // undone / pending / record-only inputs.
    private fun coreFreshness(epochAt: Long,
                              lastContact: Long?) =
        com.walhsys.bookcore.sync.classifyEpochLanding(
            epochAt, lastContact ?: 0L, 0L)

    private fun coreNeedsConsent(e: WipeEpoch,
            freshness: EpochFreshness,
            originatedHere: Boolean): Boolean =
        // v222: composed exactly as the production
        // landing composes it — the originator
        // exemption is the app's own branch, which
        // stays ahead of the consent branch (the
        // core's epochAction gates only its L3
        // branch on isOriginator; a stale epoch
        // from elsewhere defers, our own never
        // asks us about itself).
        !originatedHere &&
            com.walhsys.bookcore.sync.epochAction(
                freshness, e.level,
                isOriginator = originatedHere,
                alreadyApplied = false, undone = false,
                recordOnlyChannel = false,
                alreadyPending = false) ==
                com.walhsys.bookcore.sync.EpochAction
                    .DEFER_CONSENT

    @Test fun epochFreshnessRules() {
        // Rule 3: FRESH only when the origin was in
        // successful contact at or before the epoch.
        assertEquals(EpochFreshness.STALE,
            coreFreshness(t0, null))
        assertEquals(EpochFreshness.STALE,
            coreFreshness(t0, 0L))
        assertEquals(EpochFreshness.STALE,
            coreFreshness(t0 - 1, t0))
        assertEquals(EpochFreshness.FRESH,
            coreFreshness(t0, t0))
        assertEquals(EpochFreshness.FRESH,
            coreFreshness(t0 + 5_000L, t0))
    }

    @Test fun epochConsentRules() {
        assertFalse(coreNeedsConsent(epoch(1, t0),
            EpochFreshness.FRESH, originatedHere = false))
        assertFalse(coreNeedsConsent(epoch(2, t0),
            EpochFreshness.FRESH, originatedHere = false))
        // Stale always defers; level 3 from elsewhere
        // always defers; our own never does.
        assertTrue(coreNeedsConsent(epoch(1, t0),
            EpochFreshness.STALE, originatedHere = false))
        assertTrue(coreNeedsConsent(epoch(3, t0),
            EpochFreshness.FRESH, originatedHere = false))
        assertFalse(coreNeedsConsent(epoch(3, t0),
            EpochFreshness.STALE, originatedHere = true))
    }

    @Test fun timeScopedRecordsDropsOnlyPreEpochRows() {
        val ns = setOf("browser.suggestions")
        val before = SyncRecord("browser.suggestions",
            "a", t0 - 1)
        val after = SyncRecord("browser.suggestions",
            "b", t0 + 1)
        val tombstone = SyncRecord(
            "browser.suggestions", "c", t0 - 5,
            deleted = true)
        val otherNs = SyncRecord("browser.history",
            "d", t0 - 9)
        val kept = timeScopedRecords(
            listOf(before, after, tombstone, otherNs),
            ns, t0)
        assertEquals(listOf(after, tombstone, otherNs),
            kept)
    }

    @Test fun profileScopedToAfterDropsPreEpochRows() {
        val p = IntentProfile()
        p.globalApps["com.old"] =
            DecayedWeight(1.0, t0 - 1_000L)
        p.globalApps["com.new"] =
            DecayedWeight(1.0, t0 + 1_000L)
        p.lastLaunchAt["com.old"] = t0 - 1_000L
        p.lastLaunchAt["com.new"] = t0 + 1_000L
        p.counts["g|com.old"] = 7
        p.counts["g|com.new"] = 3
        p.signalCount = 10
        p.lastPackage = "com.old"
        p.lastPackageAtMs = t0 - 1_000L
        p.dontSuggest += "com.banned"
        profileScopedToAfter(p, t0)
        assertFalse(p.globalApps
            .containsKey("com.old"))
        assertTrue(p.globalApps.containsKey("com.new"))
        assertFalse(p.counts.containsKey("g|com.old"))
        assertEquals(3, p.counts["g|com.new"])
        assertEquals(3L, p.signalCount)
        assertNull(p.lastPackage)
        // Unscoped rows are treated as post-epoch.
        assertTrue("com.banned" in p.dontSuggest)
    }

    @Test fun wipeEventAndPendingRoundTrips() {
        val e = WipeEvent("wipe-1", "Boo(k) Browser",
            setOf("learned", "history"), 2, t0, t0 + 5,
            EpochFreshness.STALE, "applied")
        assertEquals(e, WipeEvent.parse(e.serialise()))
        val p = PendingWipeEpoch(epoch(3, t0),
            "Intent Vault", t0 + 9, EpochFreshness.FRESH)
        assertEquals(p, PendingWipeEpoch.parse(
            p.serialise()))
        assertNull(WipeEvent.parse("garbage"))
        assertNull(PendingWipeEpoch.parse("a|b"))
    }

    // ---------- S4: undo (rule 10) ----------

    @Test fun undoRecordRoundTripsAndValidates() {
        val rec = wipeUndoRecord("wipe-abc", t0)
        assertEquals("undo-wipe-abc", rec.id)
        assertEquals("wipe-abc", parseWipeUndo(rec))
        // Tampered forms are not undos.
        assertNull(parseWipeUndo(rec.copy(fields =
            rec.fields + ("epoch" to "wipe-other"))))
        assertNull(parseWipeUndo(rec.copy(fields =
            rec.fields + ("v" to "2"))))
        assertNull(parseWipeUndo(rec.copy(
            updatedAt = t0 + 1)))
        assertNull(parseWipeUndo(rec.copy(
            category = "browser.history")))
    }

    @Test fun undoKeyVerifiesOnlyTheRecoveryKey() {
        val key = generateRecoveryKey()
        val id = recoveryKeyId(
            normaliseRecoveryKey(key)!!)
        assertTrue(undoKeyVerifies(key, id))
        // Formatting variants of the same key verify
        // (normalisation), nothing else does.
        assertTrue(undoKeyVerifies(
            key.lowercase().replace("-", " "), id))
        assertFalse(undoKeyVerifies(
            generateRecoveryKey(), id))
        assertFalse(undoKeyVerifies("1234", id))
        assertFalse(undoKeyVerifies(key, null))
        assertFalse(undoKeyVerifies(key, ""))
    }

    @Test fun undoCopyCarriesBarneysWarningVerbatim() {
        assertEquals(
            "Undo is only possible while another of " +
                "your Boo(k) apps still holds a copy. " +
                "Once the wipe has gone through your " +
                "whole fleet, it's final.",
            UNDO_WARNING)
        assertTrue(UNDO_NO_COPY.isNotBlank())
        assertTrue(UNDO_NO_VERIFIER.isNotBlank())
    }

    @Test fun rebasedCopySurvivesItsOwnEpoch() {
        // The founding shape: a pre-wipe snapshot is
        // restored AFTER its epoch landed. Re-based to
        // the restore time over the epoch floor, the
        // restored weights must survive the epoch's own
        // applyWipeEpoch afterwards.
        val snap = snapshotAt(t0 + 10_000L)
        val epochAt = t0 + 20_000L
        val restoreAt = t0 + 30_000L
        val rebased = rebasedSnapshot(snap, restoreAt,
            epochAt)
        assertTrue(rebased.learnedWipeEpochAt >= epochAt)
        assertTrue(rebased.positive.values.all {
            it.updatedAtMs == restoreAt })
        val ledger = restoreLedgerFromSnapshot(rebased)
        ledger.applyWipeEpoch(epochAt)
        val after = ledger.snapshot(
            ContributionBrain.PERSONAL, restoreAt)
        assertTrue(after.positive.containsKey("weather"))
        assertTrue(after.positive.getValue("weather")
            .value > 0.0)
    }
}
