package com.walhsys.foldduo

import com.walhsys.bookcore.intent.Contribution
import com.walhsys.bookcore.intent.ContributionBrain
import com.walhsys.bookcore.intent.ContributionSnapshot
import com.walhsys.bookcore.intent.ContributionEvidence
import com.walhsys.bookcore.intent.ContributionLedger
import com.walhsys.bookcore.intentsearch.CooldownTracker
import com.walhsys.bookcore.intentsearch.EngineState
import com.walhsys.bookcore.intentsearch.IntentReranker
import com.walhsys.bookcore.intentsearch.IntentSearchSettings
import com.walhsys.bookcore.intentsearch.MergedResult
import com.walhsys.bookcore.intentsearch.ParseOutcome
import com.walhsys.bookcore.intentsearch.PendingThirdSeat
import com.walhsys.bookcore.intentsearch.EngineVerificationStatus
import com.walhsys.bookcore.intentsearch.ProfileIntentScorer
import com.walhsys.bookcore.intentsearch.QwantAdapter
import com.walhsys.bookcore.intentsearch.RawResponse
import com.walhsys.bookcore.intentsearch.Suppression
import com.walhsys.bookcore.sync.FeedbackAction
import com.walhsys.bookcore.sync.FeedbackSubjectKind
import com.walhsys.bookcore.sync.SyncRecord
import com.walhsys.bookcore.sync.SYNC_FEEDBACK_CATEGORY
import com.walhsys.bookcore.sync.buildConceptFeedbackUpdate
import com.walhsys.bookcore.sync.buildFeedbackUpdate
import com.walhsys.bookcore.sync.createSyncUpdate
import com.walhsys.bookcore.sync.currentFeedback
import com.walhsys.bookcore.sync.feedbackState
import com.walhsys.bookcore.sync.unifiedConceptFeedbackState
import com.walhsys.bookcore.sync.generateSoftwareIdentity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.KeyPair
import java.security.Signature

/**
 * v230 (Slice 2) — S1 conformance audit proofs,
 * the S2 third-seat re-probe verdict, and the two
 * S3 gap closures.
 *
 * S1 (audit, executed at the seams the app calls):
 *  - re-rank wiring is the module's own
 *    ProfileIntentScorer over the merged profile
 *    (the module HANDOVER §4's prescribed app-layer
 *    shape), with suppression live;
 *  - settings hosting is full: module copy +
 *    persisted opt-in toggles honoured by the
 *    panel composition;
 *  - fallback/private-mode honesty stands
 *    (executed in V216Test/V227Test; the wiring
 *    pins are re-checked here).
 * S2: the re-probe ran from the build environment
 *  in the app's exact request shapes (evidence in
 *  the HANDOVER): Qwant refused again (HTTP 403,
 *  the Step-1 body — its adapter parses the fresh
 *  capture as Blocked, executed below); Mojeek
 *  dropped the connection without any response.
 *  Neither qualifies: the seat stays PENDING and
 *  the panel stays the duo (pinned below).
 * S3a: cooldown deadlines persist across a
 *  process death (snapshot/restore executed).
 * S3b: the search suppression path honours the
 *  fleet FeedbackCore fold (merge + fold + gate
 *  executed on real signed updates).
 */
class V230Test {

    private val t0 = 1_700_000_000_000L

    private fun src(name: String): String {
        val roots = listOf(
            File("app/src/main/java/com/walhsys/foldduo"),
            File(System.getProperty("user.home") +
                "/workspace/fold-duo-v202/app/src/main" +
                "/java/com/walhsys/foldduo"),
            File(System.getProperty("user.home") +
                "/workspace/book-launcher/app/src/main" +
                "/java/com/walhsys/foldduo"))
        for (r in roots) {
            val f = File(r, name)
            if (f.exists()) return f.readText()
        }
        throw AssertionError("source not found: $name")
    }

    private fun signerFor(kp: KeyPair):
            (ByteArray) -> ByteArray = { bytes ->
        val s = Signature.getInstance("SHA256withECDSA")
        s.initSign(kp.private); s.update(bytes); s.sign()
    }

    private fun merged(url: String,
                       concepts: Set<String>):
            MergedResult = MergedResult(
        title = "Result", url = url, canonicalUrl = url,
        snippet = "", sources = mapOf("bing" to 1),
        rrfScore = 0.01, conceptIds = concepts)

    // ---------- S1: re-rank wiring ----------

    /** The shipped re-rank IS the module contract:
     *  ProfileIntentScorer over a merged profile —
     *  boost with a reason for a carried concept,
     *  absolute withholding for Don't suggest,
     *  window withholding for Not now, release on
     *  expiry — and the reranker reports withheld
     *  results instead of dropping them silently.
     *  Executed on the exact classes the bridge
     *  composes. */
    @Test fun rerankWiringIsTheModuleContract() {
        val ledger = ContributionLedger("dev-x")
        ledger.fold(Contribution(
            conceptId = "weather",
            brain = ContributionBrain.PERSONAL,
            evidence = ContributionEvidence.ENGAGED,
            confidence = 1.0, delta = 0.5,
            sourceApp = "LAUNCHER",
            originDevice = "dev-x", atMs = t0))
        ledger.setDontSuggest(
            ContributionBrain.PERSONAL, "sport", true)
        ledger.setNotNow(ContributionBrain.PERSONAL,
            "betting", t0 + 3_600_000L)
        val profile = com.walhsys.bookcore.intent
            .ConceptMerge.merge(
                ContributionBrain.PERSONAL,
                listOf(ledger.snapshot(
                    ContributionBrain.PERSONAL, t0)),
                t0)
        val scorer = ProfileIntentScorer(profile,
            mapOf("weather" to "the weather"))
        // Boost path (as V216Test proved).
        val ev = scorer.evaluate(
            merged("https://a.example", setOf("weather")),
            t0)
        assertTrue(ev.boost > 0.0)
        assertNull(ev.suppression)
        // Don't suggest withholds absolutely.
        assertEquals(Suppression.DONT_SUGGEST,
            scorer.evaluate(merged("https://b.example",
                setOf("sport")), t0).suppression)
        // Not now on ALL concepts withholds; on one
        // of two it does not.
        assertEquals(Suppression.NOT_NOW,
            scorer.evaluate(merged("https://c.example",
                setOf("betting")), t0).suppression)
        assertNull(scorer.evaluate(
            merged("https://d.example",
                setOf("betting", "weather")),
            t0).suppression)
        // Expired Not now releases.
        assertNull(scorer.evaluate(
            merged("https://c.example", setOf("betting")),
            t0 + 3_600_001L).suppression)
        // The reranker reports the withheld, in the
        // outcome the section renders as a count.
        val outcome = IntentReranker.rerank(listOf(
            merged("https://a.example", setOf("weather")),
            merged("https://b.example", setOf("sport"))),
            scorer, t0)
        assertEquals(1, outcome.results.size)
        assertEquals(1, outcome.withheld.size)
        assertEquals(Suppression.DONT_SUGGEST,
            outcome.withheld.first().suppression)
        // The bridge composes exactly this seam, and
        // fills conceptIds by the shared classifier
        // (source pins — the delegate needs a
        // Context, so its composition is pinned and
        // its seam is executed above).
        val bridge = src("IntentSearchBridge.kt")
        assertTrue(bridge.contains(
            "ProfileIntentScorer(profile, labels)"))
        assertTrue(bridge.contains(
            "ContentClassifier.classify"))
        assertTrue(bridge.contains(
            "LearningStore.mergedProfile(context)"))
        val section = src("IntentSearchSection.kt")
        assertTrue(section.contains(
            "launcherIntentScorer(context)"))
        assertTrue(section.contains(
            "IntentSearchRuntime.engine.search("))
        assertTrue(section.contains(
            "privateMode = false"))
        // Provider mode only: the section's one call
        // site sits under the provider-mode branch
        // in MainActivity (device mode never composes
        // it) — pinned on the call-site comment the
        // v216 integration left.
        assertTrue(src("MainActivity.kt").contains(
            "Provider mode only"))
    }

    /** Settings hosting is FULL, not the slice-1
     *  read-only presence: the module copy renders,
     *  the opt-in toggles persist under the v216
     *  key, and the persisted set is what the
     *  bridge hands the engine — executed at the
     *  settings model the bridge builds. */
    @Test fun settingsHostingIsFullAndPersisted() {
        // Panel composition from persisted opt-ins:
        // an opt-in joins at the panel end; an id
        // that is not an opt-in engine (Mojeek) can
        // never join through the set.
        assertEquals(
            listOf("duckduckgo", "bing", "qwant"),
            IntentSearchSettings(
                optedInEngineIds = setOf("qwant"))
                .panelEngineIds)
        assertEquals(listOf("duckduckgo", "bing"),
            IntentSearchSettings(
                optedInEngineIds = setOf("mojeek"))
                .panelEngineIds)
        // The surface: module copy + live toggles
        // writing the persisted pref (source pins —
        // composition has no JVM seam).
        val ui = src("IntentUi.kt")
        assertTrue(ui.contains("DEFAULT_PANEL_LINE"))
        assertTrue(ui.contains("PENDING_SEAT_LINE"))
        assertTrue(ui.contains("OPT_IN_WARNING"))
        assertTrue(ui.contains(
            "prefs.intentSearchOptIns ="))
        assertTrue(ui.contains(
            "prefs.intentSearchEnabled"))
        // The pref itself: the v216 key, classified
        // for backup, and read by the bridge into
        // the module settings (pins).
        assertTrue(src("MainActivity.kt").contains(
            "\"intentSearchOptInsV216\""))
        assertTrue(BACKUP_KNOWN_KEYS.contains(
            "intentSearchOptInsV216"))
        assertTrue(src("IntentSearchBridge.kt")
            .contains(
                "optedInEngineIds = " +
                    "prefs.intentSearchOptIns"))
    }

    // ---------- S2: the re-probe verdict ----------

    /** The v230 re-probe (build environment, the
     *  app's exact request shapes, PROBE-2 method —
     *  evidence in the HANDOVER) qualified NEITHER
     *  candidate, so the seat stays PENDING and
     *  the panel stays the capture-verified duo.
     *  This pins the state the probe left: nothing
     *  was promoted on build-environment evidence. */
    @Test fun thirdSeatStaysPendingAfterReprobe() {
        assertEquals(listOf("duckduckgo", "bing"),
            IntentSearchSettings.DEFAULT_PANEL)
        assertEquals(listOf("duckduckgo", "bing"),
            IntentSearchSettings().panelEngineIds)
        assertTrue(PendingThirdSeat.IS_PENDING)
        assertEquals(listOf("mojeek", "qwant"),
            PendingThirdSeat.candidateEngineIds)
        assertEquals(
            EngineVerificationStatus.NO_CAPTURE,
            IntentSearchSettings
                .verificationStatus("mojeek"))
        assertEquals(
            EngineVerificationStatus.SUCCESS_UNVERIFIED,
            IntentSearchSettings
                .verificationStatus("qwant"))
    }

    /** The fresh Qwant capture from the v230
     *  re-probe — HTTP 403, the exact Step-1 body —
     *  parses through the shipped adapter as
     *  Blocked: the refusal is the capture-verified
     *  path, not a parse failure. */
    @Test fun qwantFreshCaptureParsesBlocked() {
        val outcome = QwantAdapter.parse(
            RawResponse(403,
                "{\"status\":\"error\",\"data\":" +
                    "{\"error_code\":50}}"))
        assertTrue(outcome is ParseOutcome.Blocked)
    }

    // ---------- S3a: cooldown persistence ----------

    /** The slice-2 closure of honesty condition 2,
     *  executed end to end: a block recorded in one
     *  tracker instance is snapshotted, serialised,
     *  parsed back and restored into a FRESH
     *  tracker (the new process), which then honours
     *  the deadline to the millisecond — where the
     *  v227 form (no restore) knew nothing. */
    @Test fun cooldownDeadlinesSurviveProcessDeath() {
        var now = 5_000_000L
        val first = CooldownTracker { now }
        first.recordOutcome("bing",
            EngineState.BLOCKED)
        first.recordOutcome("duckduckgo",
            EngineState.TIMED_OUT)
        val snapshot = cooldownSnapshot(first,
            COOLDOWN_ENGINE_IDS, now)
        assertEquals(now +
            CooldownTracker.BLOCKED_COOLDOWN_MS,
            snapshot["bing"])
        assertEquals(now +
            CooldownTracker.TIMEOUT_COOLDOWN_MS,
            snapshot["duckduckgo"])
        // Serialise + parse (the store's round trip).
        val restored = cooldownSnapshotFromString(
            cooldownSnapshotToString(snapshot))
        assertEquals(snapshot, restored)
        // A new process: fresh tracker + restore.
        val second = CooldownTracker { now }
        assertFalse(second.isCoolingDown("bing"))
        restoreCooldownSnapshot(second, restored)
        assertTrue(second.isCoolingDown("bing"))
        assertTrue(second.isCoolingDown("duckduckgo"))
        assertEquals(snapshot["bing"],
            second.cooldownUntilMs("bing"))
        // Time passes: the 2-minute timeout deadline
        // expires, the 30-minute block stands.
        now += CooldownTracker.TIMEOUT_COOLDOWN_MS + 1
        assertFalse(second.isCoolingDown("duckduckgo"))
        assertTrue(second.isCoolingDown("bing"))
        // A snapshot taken now drops the expired
        // entry — the store cannot resurrect it.
        val later = cooldownSnapshot(second,
            COOLDOWN_ENGINE_IDS, now)
        assertFalse(later.containsKey("duckduckgo"))
        assertTrue(later.containsKey("bing"))
        // Restoring a past deadline is a no-op, and
        // a restore never shortens a longer live
        // deadline.
        val third = CooldownTracker { now }
        third.restoreCooldownUntil("bing", now - 1)
        assertFalse(third.isCoolingDown("bing"))
        third.restoreCooldownUntil("bing",
            now + 60_000L)
        third.restoreCooldownUntil("bing",
            now + 30_000L)
        assertEquals(now + 60_000L,
            third.cooldownUntilMs("bing"))
    }

    /** S3a wiring pins: the store key exists and is
     *  DEVICE-classified (executed on the set), and
     *  the section restores before / persists after
     *  the fan-out. */
    @Test fun cooldownPersistenceWiring() {
        assertTrue(BACKUP_DEVICE_KEYS.contains(
            "syncSearchCooldowns"))
        assertTrue(src("SyncLauncher.kt").contains(
            "\"syncSearchCooldowns\""))
        val section = src("IntentSearchSection.kt")
        assertTrue(section.contains(
            "IntentSearchRuntime\n" +
                "                .restoreCooldowns" +
                "(syncStore)") ||
            section.contains(".restoreCooldowns" +
                "(syncStore)"))
        assertTrue(section.contains(
            ".persistCooldowns(syncStore)"))
    }

    // ---------- S3b: the feedback gate ----------

    private fun feedbackUpdate(
        id: Triple<com.walhsys.bookcore.sync
            .SyncIdentity, KeyPair, KeyPair>,
        seq: Long, at: Long,
        kind: FeedbackSubjectKind, subject: String,
        action: FeedbackAction, until: Long = 0L) =
        buildFeedbackUpdate(id.first,
            signerFor(id.second), seq, "", at,
            kind, subject, action, until)

    /** The store merge keeps exactly the update
     *  the core fold would elect per item — newest
     *  act wins regardless of arrival order — drops
     *  non-feedback updates, and the serialise /
     *  parse round trip preserves the fold. */
    @Test fun feedbackMergeKeepsTheFoldWinner() {
        val a = generateSoftwareIdentity("Phone A")
        val b = generateSoftwareIdentity("Phone B")
        val ban = feedbackUpdate(a, 1, t0,
            FeedbackSubjectKind.HOST, "example.com",
            FeedbackAction.DONT_SUGGEST)
        val lift = feedbackUpdate(b, 1, t0 + 60_000L,
            FeedbackSubjectKind.HOST, "example.com",
            FeedbackAction.ALLOW_AGAIN)
        val other = feedbackUpdate(a, 2, t0,
            FeedbackSubjectKind.CONCEPT, "weather",
            FeedbackAction.DONT_SUGGEST)
        val noise = createSyncUpdate(a.first,
            signerFor(a.second), 3, "", t0,
            SyncRecord("browser.suggestions", "x1",
                t0, deleted = false,
                fields = mapOf("v" to "1")))
        val merged = mergeFeedbackUpdates(
            listOf(ban), listOf(lift, other, noise))
        assertEquals(2, merged.size)
        assertTrue(merged.none {
            it.record.category !=
                SYNC_FEEDBACK_CATEGORY })
        // Arrival order cannot change the winner.
        val reversed = mergeFeedbackUpdates(
            listOf(lift), listOf(ban, other))
        assertEquals(merged.map { it.hash }.toSet(),
            reversed.map { it.hash }.toSet())
        // Round trip: the fold over the restored
        // store elects the Allow again.
        val restored = feedbackUpdatesFromString(
            feedbackUpdatesToString(merged))
        val state = feedbackState(restored)
        assertEquals(FeedbackAction.ALLOW_AGAIN,
            currentFeedback(state,
                FeedbackSubjectKind.HOST,
                "example.com")?.action)
        assertEquals(FeedbackAction.DONT_SUGGEST,
            currentFeedback(state,
                FeedbackSubjectKind.CONCEPT,
                "weather")?.action)
    }

    /** A concept act authored the lawful way:
     *  through the core's concept helper, so the
     *  subject is the concept's HASH (v233). */
    private fun conceptUpdate(
        id: Triple<com.walhsys.bookcore.sync
            .SyncIdentity, KeyPair, KeyPair>,
        seq: Long, at: Long, conceptId: String,
        action: FeedbackAction, until: Long = 0L) =
        buildConceptFeedbackUpdate(id.first,
            signerFor(id.second), seq, "", at,
            conceptId, action, until)

    /** The gate's state, assembled exactly as
     *  production assembles it (v233): the plain
     *  fold's non-CONCEPT acts plus the UNIFIED
     *  fold's concept winners. */
    private fun gateState(
        updates: List<com.walhsys.bookcore.sync
            .SyncUpdate>,
        snapshots: List<ContributionSnapshot>) =
        feedbackState(updates).filter {
            it.subjectKind !=
                FeedbackSubjectKind.CONCEPT } +
            unifiedConceptFeedbackState(updates,
                snapshots)

    /** The gate itself, executed over a state
     *  folded from real signed updates: host vetoes
     *  (with www-normalisation), in-window and
     *  expired Not nows, the Allow-again lift,
     *  concept vetoes under the reranker's own
     *  convention, and this device's local host
     *  sets unioned in.
     *
     *  v233 RE-ORACLE (disclosed in the v233
     *  HANDOVER): the concept fixtures are no
     *  longer raw-subject records folded by the
     *  plain fold — after the one merge law, a
     *  lawful concept act carries a HASHED subject
     *  and reaches the gate only through the
     *  unified fold. The fixtures are authored
     *  through buildConceptFeedbackUpdate and the
     *  state is the production combined state;
     *  every assertion below is unchanged. */
    @Test fun feedbackGateWithholdsInSearch() {
        val a = generateSoftwareIdentity("Phone A")
        val updates = listOf(
            feedbackUpdate(a, 1, t0,
                FeedbackSubjectKind.HOST,
                "bad.example",
                FeedbackAction.DONT_SUGGEST),
            feedbackUpdate(a, 2, t0,
                FeedbackSubjectKind.HOST,
                "later.example",
                FeedbackAction.NOT_NOW_UNTIL,
                until = t0 + 7L * 24 * 3600_000L),
            conceptUpdate(a, 3, t0, "betting",
                FeedbackAction.DONT_SUGGEST),
            conceptUpdate(a, 4, t0, "sport",
                FeedbackAction.NOT_NOW_UNTIL,
                until = t0 + 3_600_000L))
        val state = gateState(updates, emptyList())
        val none = emptySet<String>()
        val noLocal = emptyMap<String, Long>()
        // Host Don't suggest — and the www. form of
        // the same host is the same site.
        assertEquals(Suppression.DONT_SUGGEST,
            searchSuppression(state, none, noLocal,
                emptySet(), "bad.example", t0))
        assertEquals(Suppression.DONT_SUGGEST,
            searchSuppression(state, none, noLocal,
                emptySet(), "www.bad.example", t0))
        assertNull(searchSuppression(state, none,
            noLocal, emptySet(), "good.example", t0))
        // Host Not now: withheld inside the window,
        // released after it.
        assertEquals(Suppression.NOT_NOW,
            searchSuppression(state, none, noLocal,
                emptySet(), "later.example", t0))
        assertNull(searchSuppression(state, none,
            noLocal, emptySet(), "later.example",
            t0 + 8L * 24 * 3600_000L))
        // Concept Don't suggest on ANY concept.
        assertEquals(Suppression.DONT_SUGGEST,
            searchSuppression(state, none, noLocal,
                setOf("betting", "weather"), null, t0))
        // Concept Not now on ALL of the result's
        // concepts only.
        assertEquals(Suppression.NOT_NOW,
            searchSuppression(state, none, noLocal,
                setOf("sport"), null, t0))
        assertNull(searchSuppression(state, none,
            noLocal, setOf("sport", "weather"),
            null, t0))
        // A newer Allow again lifts a host veto.
        val lifted = gateState(updates +
            feedbackUpdate(a, 5, t0 + 1_000L,
                FeedbackSubjectKind.HOST,
                "bad.example",
                FeedbackAction.ALLOW_AGAIN),
            emptyList())
        assertNull(searchSuppression(lifted, none,
            noLocal, emptySet(), "bad.example",
            t0 + 2_000L))
        // Local sets union in with an EMPTY fleet
        // state: this device's own word counts.
        assertEquals(Suppression.DONT_SUGGEST,
            searchSuppression(emptyList(),
                setOf("local.example"), noLocal,
                emptySet(), "local.example", t0))
        assertEquals(Suppression.NOT_NOW,
            searchSuppression(emptyList(), none,
                mapOf("local.example" to
                    t0 + 60_000L),
                emptySet(), "local.example", t0))
        assertNull(searchSuppression(emptyList(),
            none, mapOf("local.example" to t0 - 1),
            emptySet(), "local.example", t0))
        // Host extraction + normalisation helpers.
        assertEquals("example.com",
            normalisedSearchHost(
                searchHostOf(
                    "https://www.Example.com/x")!!))
        assertEquals("example.com",
            normalisedSearchHost("WWW.Example.COM"))
    }

    /** The fold verifies: an update signed by the
     *  wrong key (a forgery in the identity's name)
     *  never reaches the state the gate reads. */
    @Test fun feedbackFoldRejectsForgedUpdates() {
        val a = generateSoftwareIdentity("Phone A")
        val b = generateSoftwareIdentity("Phone B")
        val forged = buildFeedbackUpdate(a.first,
            signerFor(b.second), 1, "", t0,
            FeedbackSubjectKind.HOST, "evil.example",
            FeedbackAction.DONT_SUGGEST)
        assertTrue(feedbackState(listOf(forged))
            .isEmpty())
        val honest = feedbackUpdate(a, 1, t0,
            FeedbackSubjectKind.HOST, "evil.example",
            FeedbackAction.DONT_SUGGEST)
        assertEquals(1,
            feedbackState(listOf(honest)).size)
    }

    /** S3b wiring pins: verified feedback updates
     *  are persisted at the consume point, the
     *  scorer runs the gate before the delegate,
     *  the store key is DEVICE-classified, and a
     *  level-3 wipe clears the local copies. */
    @Test fun feedbackGateWiring() {
        assertTrue(BACKUP_DEVICE_KEYS.contains(
            "syncFeedbackUpdates"))
        assertTrue(src("SyncLauncher.kt").contains(
            "recordFeedbackUpdates(store,"))
        val bridge = src("IntentSearchBridge.kt")
        // v233 RE-ORACLE (disclosed in the v233
        // HANDOVER): the bridge no longer reads
        // the plain fold directly — it assembles
        // the COMBINED gate state (plain non-concept
        // acts + the unified concept fold) through
        // searchFeedbackState. The pin follows the
        // wiring it guards.
        assertTrue(bridge.contains(
            "searchFeedbackState(syncStore,"))
        assertTrue(bridge.contains(
            "searchSuppression(feedback,"))
        val clearer = src("FleetSecurityLauncher.kt")
        assertTrue(clearer.contains(
            "store.feedbackUpdates = \"\""))
        assertTrue(clearer.contains(
            "store.searchCooldowns = \"\""))
    }

    // ---------- the load-bearing surface ----------

    /** The search panel's press gate and DiagLog
     *  instruments are untouched by this build:
     *  the arrival/press/cancel lines and the
     *  activity-down witness still stand in their
     *  files (this build changed no panel code —
     *  the pins keep that claim honest). */
    @Test fun panelInstrumentsUntouched() {
        val adapter = src("PredictiveAdapter.kt")
        assertTrue(adapter.contains(
            "search-press-arrive kind="))
        assertTrue(adapter.contains(
            "search-press kind="))
        assertTrue(adapter.contains(
            "search-press-cancel kind="))
        assertTrue(src("DiagLog.kt").contains(
            "activity-down host="))
    }
}
