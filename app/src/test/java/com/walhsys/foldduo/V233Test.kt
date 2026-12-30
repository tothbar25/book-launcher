package com.walhsys.foldduo

import com.walhsys.bookcore.intent.ConceptMerge
import com.walhsys.bookcore.intent.Contribution
import com.walhsys.bookcore.intent.ContributionBrain
import com.walhsys.bookcore.intent.ContributionEvidence
import com.walhsys.bookcore.intent.ContributionLedger
import com.walhsys.bookcore.intent.ContributionSnapshot
import com.walhsys.bookcore.intentsearch.Suppression
import com.walhsys.bookcore.sync.ExplicitFeedback
import com.walhsys.bookcore.sync.FeedbackAction
import com.walhsys.bookcore.sync.FeedbackSubjectKind
import com.walhsys.bookcore.sync.SyncUpdate
import com.walhsys.bookcore.sync.buildConceptFeedbackUpdate
import com.walhsys.bookcore.sync.buildFeedbackUpdate
import com.walhsys.bookcore.sync.conceptFeedbackSubject
import com.walhsys.bookcore.sync.conceptHash
import com.walhsys.bookcore.sync.feedbackFromRecord
import com.walhsys.bookcore.sync.feedbackFromUpdate
import com.walhsys.bookcore.sync.feedbackGateForConcept
import com.walhsys.bookcore.sync.feedbackState
import com.walhsys.bookcore.sync.generateSoftwareIdentity
import com.walhsys.bookcore.sync.mergedConceptProfile
import com.walhsys.bookcore.sync.unifiedConceptFeedbackState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.KeyPair
import java.security.Signature

/**
 * v233 (BookCore 0.16.0 adoption — ONE MERGE LAW
 * for concept explicit state) — the adoption
 * prep's §2 test plan, executed.
 *
 * The defect this closes (v231's STOP): concept
 * Forget/Allow-again travelled inside the
 * concept-weights record (per-origin snapshot
 * union) while FeedbackCore folds per item by
 * cross-origin LWW — dual representation diverged,
 * and in the search gate, which read both, the
 * user's newer word would NOT win. Under the
 * core's one law: LearningStore.setDontSuggest
 * authors CONCEPT acts on the feedback road
 * (hashed subjects, via the core's helper
 * convention), the merged profile is built ONLY
 * by mergedConceptProfile over the unified fold
 * (authored acts + the legacy tier converted from
 * snapshot fields at first-appearance times), and
 * the search gate's concept leg reads that fold
 * through feedbackGateForConcept.
 *
 * Executed here, per the prep: the v231
 * divergence case re-run as the acceptance test
 * in both directions (+ republication stability);
 * the authoring shape and the §1a route-(a)
 * equivalence pin; LWW arrival-independence and
 * the real-before-synthetic tie; legacy-only
 * equivalence with the old ConceptMerge profile;
 * forgery folding to nothing; the gate's
 * specifics; cache invalidation on a feedback
 * text change; and the wipe semantics, pinned as
 * designed. Android-bound seams (the Context
 * authoring call itself) are source-pinned in the
 * standing style; everything they delegate to is
 * executed.
 */
class V233Test {

    private val t0 = 1_700_000_000_000L
    private val day = 24L * 3600_000L
    private val hour = 3600_000L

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

    /** A concept act authored the §1a way: through
     *  the core's concept helper (hashed subject). */
    private fun conceptAct(
        id: Triple<com.walhsys.bookcore.sync
            .SyncIdentity, KeyPair, KeyPair>,
        seq: Long,
        at: Long, conceptId: String,
        action: FeedbackAction, until: Long = 0L) =
        buildConceptFeedbackUpdate(id.first,
            signerFor(id.second), seq, "", at,
            conceptId, action, until)

    /** A ledger carrying a positive weight for
     *  [conceptId] plus, optionally, a legacy ban —
     *  the weights-road evidence a pre-0.16.0 (or
     *  never-adopting) device publishes. */
    private fun ledgerWith(origin: String,
        conceptId: String, banned: Boolean,
        atMs: Long): ContributionLedger {
        val ledger = ContributionLedger(origin)
        ledger.fold(Contribution(
            conceptId = conceptId,
            brain = ContributionBrain.PERSONAL,
            evidence = ContributionEvidence.ENGAGED,
            confidence = 1.0, delta = 0.5,
            sourceApp = "LAUNCHER",
            originDevice = origin, atMs = atMs))
        if (banned) ledger.setDontSuggest(
            ContributionBrain.PERSONAL, conceptId, true)
        return ledger
    }

    /** The search gate's state, assembled exactly
     *  as production assembles it (v233): the plain
     *  fold's non-CONCEPT acts plus the UNIFIED
     *  fold's concept winners — the shape
     *  FeedbackLauncher.searchFeedbackState builds. */
    private fun gateState(updates: List<SyncUpdate>,
        snapshots: List<ContributionSnapshot>):
            List<ExplicitFeedback> =
        feedbackState(updates).filter {
            it.subjectKind !=
                FeedbackSubjectKind.CONCEPT } +
            unifiedConceptFeedbackState(updates,
                snapshots)

    // ---------- §2.1 THE ACCEPTANCE TEST ----------

    /** THE v231 DIVERGENCE CASE, CLOSED: origin A's
     *  snapshot bans a concept on the weights road
     *  only (no feedback act exists). Origin B
     *  authors ALLOW_AGAIN on the feedback road,
     *  NEWER than the ban's first appearance. The
     *  update lands in A's store — and A's merged
     *  profile (through the app's own cache, the
     *  production constructor path) no longer bans
     *  the concept, and the search gate's concept
     *  leg passes a result classified to it.
     *  Republication of the same ban in a fresher
     *  snapshot changes nothing: first appearance,
     *  not last publication, is the legacy tier's
     *  timestamp. */
    @Test fun acceptanceAllowAgainWinsOverLegacyBan() {
        val b = generateSoftwareIdentity("Phone B")
        val ledgerA = ledgerWith("dev-a", "weather",
            banned = true, atMs = t0)
        val banSnap = ledgerA.snapshot(
            ContributionBrain.PERSONAL, t0)
        val lift = conceptAct(b, 1, t0 + day,
            "weather", FeedbackAction.ALLOW_AGAIN)
        val feedbackText =
            feedbackUpdatesToString(listOf(lift))
        val cache = MergedProfileCache()
        val profile = cache.merged(banSnap,
            emptyList(), feedbackText, t0 + day)
        assertFalse("weather" in profile.dontSuggest)
        assertTrue(profile.effectiveWeight("weather",
            t0 + day) > 0.0)
        // The gate leg, over the production
        // combined state.
        val state = gateState(listOf(lift),
            listOf(banSnap))
        assertNull(searchSuppression(state,
            emptySet(), emptyMap(), setOf("weather"),
            null, t0 + day))
        // Republication: A re-publishes the SAME
        // ban in a snapshot generated two days
        // later. The store's own content gate
        // (remoteSnapshotReplaces, v216) refuses
        // it — identical content under a fresh
        // stamp is a no-op, so the stored evidence
        // keeps its first-appearance stamp and the
        // outcome does not change. (The fold-level
        // half of the same rule — first appearance
        // is the minimum over the origin's
        // snapshots in the collection — is the
        // core's, pinned by its vectors.)
        val republished = ledgerA.snapshot(
            ContributionBrain.PERSONAL, t0 + 2 * day)
        assertFalse(remoteSnapshotReplaces(
            banSnap, republished))
        val profile2 = mergedConceptProfile(
            ContributionBrain.PERSONAL,
            listOf(banSnap), listOf(lift),
            t0 + 2 * day)
        assertFalse("weather" in
            profile2.dontSuggest)
        assertTrue(profile2.effectiveWeight(
            "weather", t0 + 2 * day) > 0.0)
    }

    /** The mirror: an ALLOW_AGAIN OLDER than the
     *  legacy ban's first appearance does NOT lift
     *  it — LWW is by the act's time, and the
     *  legacy tier's time is the ban's first
     *  appearance, so a genuinely older word loses
     *  exactly as a newer one wins. */
    @Test fun acceptanceOlderAllowAgainDoesNotLift() {
        val b = generateSoftwareIdentity("Phone B")
        val ledgerA = ledgerWith("dev-a", "weather",
            banned = true, atMs = t0)
        val banSnap = ledgerA.snapshot(
            ContributionBrain.PERSONAL, t0)
        val staleLift = conceptAct(b, 1, t0 - day,
            "weather", FeedbackAction.ALLOW_AGAIN)
        val profile = mergedConceptProfile(
            ContributionBrain.PERSONAL,
            listOf(banSnap), listOf(staleLift),
            t0 + day)
        assertTrue("weather" in profile.dontSuggest)
        assertEquals(0.0, profile.effectiveWeight(
            "weather", t0 + day), 0.0)
        val state = gateState(listOf(staleLift),
            listOf(banSnap))
        assertEquals(Suppression.DONT_SUGGEST,
            searchSuppression(state, emptySet(),
                emptyMap(), setOf("weather"), null,
                t0 + day))
    }

    // ---------- §2.2 authoring shape ----------

    /** The authored concept act's shape: exactly
     *  the core helper's ExplicitFeedback — CONCEPT
     *  kind, subject = the concept's HASH (never
     *  the raw id), the act's action/at/until, this
     *  device's origin. And the §1a route-(a)
     *  EQUIVALENCE PIN: the record the app's seam
     *  builds (authoredFeedbackRecord over
     *  conceptFeedbackSubject) strict-parses to the
     *  same ExplicitFeedback the core helper
     *  produces for the same inputs. */
    @Test fun authoringShapeAndRouteAEquivalence() {
        val a = generateSoftwareIdentity("Phone A")
        val update = conceptAct(a, 7, t0, "weather",
            FeedbackAction.DONT_SUGGEST)
        val act = feedbackFromUpdate(update)
        assertTrue(act != null)
        assertEquals(FeedbackSubjectKind.CONCEPT,
            act!!.subjectKind)
        assertEquals(conceptHash("weather"),
            act.subject)
        assertEquals(
            conceptFeedbackSubject("weather"),
            act.subject)
        assertFalse(act.subject == "weather")
        assertEquals(FeedbackAction.DONT_SUGGEST,
            act.action)
        assertEquals(t0, act.at)
        assertEquals(a.first.deviceId,
            act.originDeviceId)
        // Route (a): the seam's record, parsed back.
        val seam = feedbackFromRecord(
            authoredFeedbackRecord(
                FeedbackSubjectKind.CONCEPT,
                conceptFeedbackSubject("weather"),
                FeedbackAction.DONT_SUGGEST, t0,
                a.first.deviceId))
        assertEquals(act, seam)
        // No authored record anywhere carries a
        // raw concept id as its subject.
        val ids = listOf("weather", "football",
            "news", "music")
        for ((i, id) in ids.withIndex()) {
            val u = conceptAct(a, 20L + i, t0, id,
                FeedbackAction.DONT_SUGGEST)
            val subject =
                u.record.fields["subject"]
            assertEquals(conceptHash(id), subject)
            assertFalse(subject in ids)
        }
        // The seam is called exactly once in the
        // store: one act per user act, no fan-out.
        assertEquals(1, Regex("authorFeedback" +
            "\\(context,").findAll(
                src("LearningStore.kt")).count())
    }

    // ---------- §2.3 LWW ordering ----------

    /** The unified fold is a function of the
     *  update SET, not of arrival: acts delivered
     *  in reversed order fold to the newest act,
     *  in both directions. */
    @Test fun lwwOrderingArrivalIndependent() {
        val a = generateSoftwareIdentity("Phone A")
        val b = generateSoftwareIdentity("Phone B")
        val ban = conceptAct(a, 1, t0, "weather",
            FeedbackAction.DONT_SUGGEST)
        val lift = conceptAct(b, 1, t0 + day,
            "weather", FeedbackAction.ALLOW_AGAIN)
        for (updates in listOf(listOf(ban, lift),
                listOf(lift, ban))) {
            val state = unifiedConceptFeedbackState(
                updates, emptyList())
            assertEquals(1, state.size)
            assertEquals(
                FeedbackAction.ALLOW_AGAIN,
                state[0].action)
            assertFalse(feedbackGateForConcept(
                state, "weather", t0 + day)
                .suppressed)
        }
        val liftFirst = conceptAct(a, 2, t0,
            "weather", FeedbackAction.ALLOW_AGAIN)
        val banLater = conceptAct(b, 2, t0 + day,
            "weather", FeedbackAction.DONT_SUGGEST)
        for (updates in listOf(
                listOf(liftFirst, banLater),
                listOf(banLater, liftFirst))) {
            val state = unifiedConceptFeedbackState(
                updates, emptyList())
            assertEquals(
                FeedbackAction.DONT_SUGGEST,
                state[0].action)
            assertTrue(feedbackGateForConcept(
                state, "weather", t0 + day)
                .suppressed)
        }
    }

    /** The one new ordering rule: at an exact
     *  (authored-at, origin) tie between a real
     *  act and a legacy synthetic act, the REAL
     *  (signed) act wins — a synthetic timestamp
     *  is a generation-time upper bound, a real
     *  act's timestamp is exact. */
    @Test fun realActBeatsSyntheticAtExactTie() {
        val b = generateSoftwareIdentity("Phone B")
        val ledger = ledgerWith(b.first.deviceId,
            "weather", banned = true, atMs = t0)
        val snap = ledger.snapshot(
            ContributionBrain.PERSONAL, t0)
        val lift = conceptAct(b, 1, t0, "weather",
            FeedbackAction.ALLOW_AGAIN)
        val state = unifiedConceptFeedbackState(
            listOf(lift), listOf(snap))
        assertEquals(1, state.size)
        assertEquals(FeedbackAction.ALLOW_AGAIN,
            state[0].action)
        val profile = mergedConceptProfile(
            ContributionBrain.PERSONAL,
            listOf(snap), listOf(lift), t0)
        assertFalse("weather" in profile.dontSuggest)
    }

    // ---------- §2.4 migration reads ----------

    /** Legacy-only equivalence: fixture snapshots
     *  carrying z:/u: fields and ZERO feedback
     *  updates — the unified profile suppresses
     *  EXACTLY what the old ConceptMerge profile
     *  suppressed: the same dontSuggest set, the
     *  same effectiveWeight for every concept at
     *  several instants (inside and past a not-now
     *  window, and for a not-now shadowed by a
     *  dontSuggest on the same concept). */
    @Test fun migrationLegacyOnlyEquivalence() {
        val la = ContributionLedger("dev-a")
        la.fold(Contribution("weather",
            ContributionBrain.PERSONAL,
            ContributionEvidence.ENGAGED, 1.0, 0.5,
            "LAUNCHER", "dev-a", t0))
        la.fold(Contribution("football",
            ContributionBrain.PERSONAL,
            ContributionEvidence.ENGAGED, 1.0, 0.5,
            "LAUNCHER", "dev-a", t0))
        la.fold(Contribution("news",
            ContributionBrain.PERSONAL,
            ContributionEvidence.ENGAGED, 1.0, 0.5,
            "LAUNCHER", "dev-a", t0))
        la.setDontSuggest(ContributionBrain.PERSONAL,
            "football", true)
        la.setDontSuggest(ContributionBrain.PERSONAL,
            "news", true)
        // Shadowed not-now: same concept, dominated
        // by the dontSuggest above.
        la.setNotNow(ContributionBrain.PERSONAL,
            "news", t0 + day)
        val lb = ContributionLedger("dev-b")
        lb.fold(Contribution("weather",
            ContributionBrain.PERSONAL,
            ContributionEvidence.ENGAGED, 1.0, 0.5,
            "LAUNCHER", "dev-b", t0))
        lb.fold(Contribution("cricket",
            ContributionBrain.PERSONAL,
            ContributionEvidence.ENGAGED, 1.0, 0.5,
            "LAUNCHER", "dev-b", t0))
        lb.setNotNow(ContributionBrain.PERSONAL,
            "cricket", t0 + hour)
        val snaps = listOf(
            la.snapshot(ContributionBrain.PERSONAL,
                t0),
            lb.snapshot(ContributionBrain.PERSONAL,
                t0))
        val old = ConceptMerge.merge(
            ContributionBrain.PERSONAL, snaps, t0)
        val unified = mergedConceptProfile(
            ContributionBrain.PERSONAL, snaps,
            emptyList(), t0)
        assertEquals(old.dontSuggest,
            unified.dontSuggest)
        assertEquals(setOf("football", "news"),
            unified.dontSuggest)
        assertEquals(old.notNowUntil["cricket"],
            unified.notNowUntil["cricket"])
        for (now in listOf(t0, t0 + hour / 2,
                t0 + 2 * hour, t0 + 2 * day)) {
            for (id in listOf("weather", "football",
                    "cricket", "news")) {
                assertEquals(
                    "effectiveWeight($id, $now)",
                    old.effectiveWeight(id, now),
                    unified.effectiveWeight(id, now),
                    0.0)
            }
        }
    }

    // ---------- §2.5 forgery ----------

    /** Forgery folds to NOTHING in the unified
     *  state: a concept ban signed with the wrong
     *  key does not suppress; a forged ALLOW_AGAIN
     *  does not lift a real legacy ban; an honest
     *  update with a tampered subject does not
     *  verify. Through the profile AND the gate. */
    @Test fun forgedConceptActsFoldToNothing() {
        val a = generateSoftwareIdentity("Phone A")
        val b = generateSoftwareIdentity("Phone B")
        val forgedBan = buildConceptFeedbackUpdate(
            a.first, signerFor(b.second), 1, "", t0,
            "weather", FeedbackAction.DONT_SUGGEST)
        assertTrue(unifiedConceptFeedbackState(
            listOf(forgedBan), emptyList())
            .isEmpty())
        val profile = mergedConceptProfile(
            ContributionBrain.PERSONAL, emptyList(),
            listOf(forgedBan), t0)
        assertFalse("weather" in profile.dontSuggest)
        // A forged lift against a real legacy ban.
        val ledgerA = ledgerWith("dev-a", "weather",
            banned = true, atMs = t0)
        val banSnap = ledgerA.snapshot(
            ContributionBrain.PERSONAL, t0)
        val forgedLift = buildConceptFeedbackUpdate(
            a.first, signerFor(b.second), 2, "",
            t0 + day, "weather",
            FeedbackAction.ALLOW_AGAIN)
        val profile2 = mergedConceptProfile(
            ContributionBrain.PERSONAL,
            listOf(banSnap), listOf(forgedLift),
            t0 + day)
        assertTrue("weather" in
            profile2.dontSuggest)
        // Tampered subject: the honest update's
        // record no longer verifies.
        val honest = conceptAct(a, 3, t0, "weather",
            FeedbackAction.DONT_SUGGEST)
        val tampered = honest.copy(record =
            honest.record.copy(fields =
                honest.record.fields +
                    ("subject" to
                        conceptHash("news"))))
        assertTrue(unifiedConceptFeedbackState(
            listOf(tampered), emptyList())
            .isEmpty())
        assertEquals(1, unifiedConceptFeedbackState(
            listOf(honest), emptyList()).size)
    }

    // ---------- §2.6 gate specifics ----------

    /** The gate's concept leg under the new law:
     *  a legacy-only ban withholds; a legacy
     *  not-now withholds inside its window and
     *  releases after it; an authored ban on a
     *  concept with NO weights anywhere still
     *  withholds (fold verdicts precede learning);
     *  an act whose hash names no known concept is
     *  inert. */
    @Test fun gateSpecificsUnderTheUnifiedFold() {
        val a = generateSoftwareIdentity("Phone A")
        val ledger = ContributionLedger("dev-a")
        ledger.setDontSuggest(
            ContributionBrain.PERSONAL, "football",
            true)
        ledger.setNotNow(ContributionBrain.PERSONAL,
            "cricket", t0 + hour)
        val snap = ledger.snapshot(
            ContributionBrain.PERSONAL, t0)
        val legacyState = gateState(emptyList(),
            listOf(snap))
        assertEquals(Suppression.DONT_SUGGEST,
            searchSuppression(legacyState,
                emptySet(), emptyMap(),
                setOf("football"), null, t0))
        assertEquals(Suppression.NOT_NOW,
            searchSuppression(legacyState,
                emptySet(), emptyMap(),
                setOf("cricket"), null,
                t0 + hour / 2))
        assertNull(searchSuppression(legacyState,
            emptySet(), emptyMap(),
            setOf("cricket"), null, t0 + 2 * hour))
        // Authored ban, no weights anywhere.
        val ban = conceptAct(a, 1, t0, "music",
            FeedbackAction.DONT_SUGGEST)
        val authoredState = gateState(listOf(ban),
            emptyList())
        assertEquals(Suppression.DONT_SUGGEST,
            searchSuppression(authoredState,
                emptySet(), emptyMap(),
                setOf("music"), null, t0))
        val profile = mergedConceptProfile(
            ContributionBrain.PERSONAL, emptyList(),
            listOf(ban), t0)
        assertTrue("music" in profile.dontSuggest)
        // An unknown hash is inert: it names no
        // concept the vocabulary or the snapshots
        // know, so it suppresses nothing.
        val alien = buildFeedbackUpdate(a.first,
            signerFor(a.second), 2, "", t0,
            FeedbackSubjectKind.CONCEPT,
            conceptHash("not-a-real-concept-zz"),
            FeedbackAction.DONT_SUGGEST)
        val alienProfile = mergedConceptProfile(
            ContributionBrain.PERSONAL, emptyList(),
            listOf(alien), t0)
        assertTrue(alienProfile.dontSuggest
            .isEmpty())
        assertNull(searchSuppression(
            gateState(listOf(alien), emptyList()),
            emptySet(), emptyMap(),
            setOf("weather"), null, t0))
    }

    // ---------- §2.7 cache invalidation ----------

    /** The fingerprint extension, executed: with
     *  the snapshots held CONSTANT, landing a new
     *  feedback update (the persisted text changes)
     *  changes the merged profile's verdict on the
     *  next read — and landing nothing changes
     *  nothing (mergeCount does not advance on
     *  repeat reads). Without the extension this
     *  is exactly where the defect would silently
     *  re-form inside the new law. */
    @Test fun cacheInvalidationOnFeedbackTextChange() {
        val b = generateSoftwareIdentity("Phone B")
        val ledgerA = ledgerWith("dev-a", "weather",
            banned = true, atMs = t0)
        val banSnap = ledgerA.snapshot(
            ContributionBrain.PERSONAL, t0)
        val cache = MergedProfileCache()
        val first = cache.merged(banSnap,
            emptyList(), "", t0 + day)
        assertTrue("weather" in first.dontSuggest)
        assertEquals(1, cache.mergeCount)
        val again = cache.merged(banSnap,
            emptyList(), "", t0 + day)
        assertEquals(1, cache.mergeCount)
        assertTrue("weather" in again.dontSuggest)
        val lift = conceptAct(b, 1, t0 + day,
            "weather", FeedbackAction.ALLOW_AGAIN)
        val lifted = cache.merged(banSnap,
            emptyList(),
            feedbackUpdatesToString(listOf(lift)),
            t0 + day)
        assertEquals(2, cache.mergeCount)
        assertFalse("weather" in
            lifted.dontSuggest)
        val settled = cache.merged(banSnap,
            emptyList(),
            feedbackUpdatesToString(listOf(lift)),
            t0 + day)
        assertEquals(2, cache.mergeCount)
        assertFalse("weather" in
            settled.dontSuggest)
    }

    // ---------- §2.8 wipe behaviour ----------

    /** Wipe behaviour, pinned AS DESIGNED (the
     *  core's settled semantics): the level-3
     *  wipe clears this device's stored feedback
     *  updates (v230/v231 behaviour, re-pinned in
     *  V231Test) — after the wipe, no AUTHORED
     *  concept act survives locally, while the
     *  legacy tier derived from surviving snapshot
     *  evidence still applies. A learned wipe does
     *  not erase the user's explicit word as the
     *  fleet's evidence carries it. Executed at
     *  the fold: the same snapshots, the update
     *  list emptied as the wipe empties it. */
    @Test fun learnedWipeClearsAuthoredActsLegacyTierSurvives() {
        val a = generateSoftwareIdentity("Phone A")
        val ledgerA = ledgerWith("dev-a", "football",
            banned = true, atMs = t0)
        val snap = ledgerA.snapshot(
            ContributionBrain.PERSONAL, t0)
        val authoredBan = conceptAct(a, 1, t0,
            "music", FeedbackAction.DONT_SUGGEST)
        val before = mergedConceptProfile(
            ContributionBrain.PERSONAL,
            listOf(snap), listOf(authoredBan),
            t0 + day)
        assertEquals(setOf("football", "music"),
            before.dontSuggest)
        // The wipe: the stored updates text is
        // cleared; the snapshot evidence remains.
        val after = mergedConceptProfile(
            ContributionBrain.PERSONAL,
            listOf(snap), emptyList(), t0 + day)
        assertEquals(setOf("football"),
            after.dontSuggest)
    }

    // ---------- wiring pins (Android-bound seams) --

    /** The adoption's three seams are wired as
     *  specified: the cache constructs through
     *  the core's one constructor (and the old
     *  direct merge read is gone from it), the
     *  bridge assembles the combined gate state,
     *  and the gate's concept leg calls the
     *  core's per-concept gate. (The executing
     *  proof for each seam's behaviour is the
     *  tests above; these pins guard the wiring
     *  itself, in the suite's standing style.) */
    @Test fun adoptionWiringPins() {
        val core = src("LearningCore.kt")
        assertTrue(core.contains(
            "mergedConceptProfile("))
        assertTrue(core.contains(
            "feedbackUpdatesFromString(" +
                "feedbackText)"))
        val bridge = src("IntentSearchBridge.kt")
        assertTrue(bridge.contains(
            "searchFeedbackState(syncStore,"))
        assertTrue(bridge.contains(
            "LearningStore.profileSnapshots(" +
                "context)"))
        val gate = src("FeedbackLauncher.kt")
        assertTrue(gate.contains(
            "feedbackGateForConcept(state,"))
        assertTrue(gate.contains(
            "unifiedConceptFeedbackState("))
    }
}
