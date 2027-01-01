package com.walhsys.foldduo

import com.walhsys.bookcore.intent.IntentFeedback
import com.walhsys.bookcore.sync.FeedbackAction
import com.walhsys.bookcore.sync.FeedbackSubjectKind
import com.walhsys.bookcore.sync.PullRequest
import com.walhsys.bookcore.sync.SYNC_FEEDBACK_CATEGORY
import com.walhsys.bookcore.sync.SyncCategory
import com.walhsys.bookcore.sync.SyncLog
import com.walhsys.bookcore.sync.SyncRecord
import com.walhsys.bookcore.sync.browsingSuggestionsFromRecords
import com.walhsys.bookcore.sync.buildFeedbackUpdate
import com.walhsys.bookcore.sync.correctedCategory
import com.walhsys.bookcore.sync.feedbackFromRecord
import com.walhsys.bookcore.sync.feedbackState
import com.walhsys.bookcore.sync.generateSoftwareIdentity
import com.walhsys.bookcore.sync.isSuppressed
import com.walhsys.bookcore.sync.parseSyncRecords
import com.walhsys.bookcore.sync.planPull
import com.walhsys.bookcore.sync.serialiseSyncUpdate
import com.walhsys.bookcore.sync.suppressedSubjects
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.KeyPair
import java.security.Signature

/**
 * v231 (FeedbackCore adoption) — S1 authoring,
 * S2 consumption at the non-search surfaces, S3
 * round-trip proof.
 *
 * The law (Barney, 28 Dec 19:06): all user
 * feedback goes back and forth, not just learned
 * data pushed at the user; where the two conflict,
 * the user's word wins. The founding case (the
 * 28 Dec trace): a website "Don't suggest this"
 * wrote only a Launcher-private set while the
 * visit data it vetoed travelled freely.
 *
 * Executed here: the surface mappings and record
 * shapes the surfaces author; the full round trip
 * (author with a software identity -> the update
 * in a second fleet member's store -> the fold ->
 * the gates at the browsing filter, the package
 * gate and the Library's applied overrides);
 * last-writer-wins by authored-at, never arrival
 * order; not-now expiry; forged acts folding to
 * nothing on the NEW surfaces (v230 proved the
 * search path); pull serving the fold winners.
 * Android-bound seams (keystore signing, the
 * chain append, the broadcast) are source-pinned,
 * in the standing style of this suite.
 */
class V231Test {

    private val t0 = 1_700_000_000_000L
    private val day = 24L * 3600_000L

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

    private fun authored(
        id: Triple<com.walhsys.bookcore.sync
            .SyncIdentity, KeyPair, KeyPair>,
        seq: Long, at: Long,
        kind: FeedbackSubjectKind, subject: String,
        action: FeedbackAction, until: Long = 0L,
        corrected: String? = null) =
        buildFeedbackUpdate(id.first,
            signerFor(id.second), seq, "", at,
            kind, subject, action, until, corrected)

    // ---------- S1: the surface mappings ----------

    /** The Why-this? dialog's acts map onto the
     *  core acts with the standing seven-day
     *  not-now window; FORGET maps to nothing (it
     *  erases learned data — not a gate act, and
     *  the contract has no act for it). */
    @Test fun intentFeedbackMapping() {
        assertEquals(
            FeedbackAction.NOT_NOW_UNTIL to
                t0 + FEEDBACK_NOT_NOW_MS,
            feedbackActForIntentFeedback(
                IntentFeedback.NOT_NOW, t0))
        assertEquals(FEEDBACK_NOT_NOW_MS, 7 * day)
        assertEquals(
            FeedbackAction.DONT_SUGGEST to 0L,
            feedbackActForIntentFeedback(
                IntentFeedback.DONT_SUGGEST, t0))
        assertEquals(
            FeedbackAction.ALLOW_AGAIN to 0L,
            feedbackActForIntentFeedback(
                IntentFeedback.ALLOW_AGAIN, t0))
        assertNull(feedbackActForIntentFeedback(
            IntentFeedback.FORGET, t0))
    }

    /** Every record shape a v231 surface authors
     *  parses back through the core's strict parse
     *  with its payload intact — host ban, host
     *  not-now (until carried), package ban,
     *  package hide, category correction (category
     *  carried), allow-again. */
    @Test fun authoredRecordShapesParseStrictly() {
        val origin = "device-a"
        fun roundTrip(kind: FeedbackSubjectKind,
                      subject: String,
                      action: FeedbackAction,
                      until: Long = 0L,
                      corrected: String? = null) =
            feedbackFromRecord(authoredFeedbackRecord(
                kind, subject, action, t0, origin,
                until, corrected))
        val host = roundTrip(FeedbackSubjectKind.HOST,
            "ads.example", FeedbackAction.DONT_SUGGEST)
        assertEquals(FeedbackAction.DONT_SUGGEST,
            host!!.action)
        assertEquals("host:ads.example",
            host.recordId())
        val notNow = roundTrip(
            FeedbackSubjectKind.HOST, "news.example",
            FeedbackAction.NOT_NOW_UNTIL,
            until = t0 + FEEDBACK_NOT_NOW_MS)
        assertEquals(t0 + FEEDBACK_NOT_NOW_MS,
            notNow!!.until)
        val pkg = roundTrip(
            FeedbackSubjectKind.PACKAGE,
            "com.example.app",
            FeedbackAction.DONT_SUGGEST)
        assertEquals("package:com.example.app",
            pkg!!.recordId())
        val hide = roundTrip(
            FeedbackSubjectKind.PACKAGE,
            "com.example.hidden",
            FeedbackAction.HIDE)
        assertEquals(FeedbackAction.HIDE, hide!!.action)
        val fix = roundTrip(
            FeedbackSubjectKind.PACKAGE,
            "com.example.app/.MainActivity",
            FeedbackAction.CATEGORY_CORRECTION,
            corrected = "Games")
        assertEquals("Games", fix!!.correctedCategory)
        val lift = roundTrip(
            FeedbackSubjectKind.PACKAGE,
            "com.example.app",
            FeedbackAction.ALLOW_AGAIN)
        assertEquals(FeedbackAction.ALLOW_AGAIN,
            lift!!.action)
    }

    // ---------- S3: the round trip ----------

    /** THE FOUNDING CASE, closed end to end: a
     *  host veto authored on one fleet member is
     *  honoured by a second member's browsing
     *  filter — and five more visits do not
     *  resurrect it (the gate reads no weight).
     *  Package bans and hides land in the package
     *  gate set; a category correction resolves. */
    @Test fun roundTripFleetMemberHonoursAuthoredActs() {
        val a = generateSoftwareIdentity("Phone A")
        val ban = authored(a, 1, t0,
            FeedbackSubjectKind.HOST, "ads.example",
            FeedbackAction.DONT_SUGGEST)
        val pkgBan = authored(a, 2, t0,
            FeedbackSubjectKind.PACKAGE,
            "com.example.app",
            FeedbackAction.DONT_SUGGEST)
        val hide = authored(a, 3, t0,
            FeedbackSubjectKind.PACKAGE,
            "com.example.hidden",
            FeedbackAction.HIDE)
        val fix = authored(a, 4, t0,
            FeedbackSubjectKind.PACKAGE,
            "com.example.app/.MainActivity",
            FeedbackAction.CATEGORY_CORRECTION,
            corrected = "Games")
        // Member B's store: the v230 merge is the
        // door the acts walk through.
        val storeB = mergeFeedbackUpdates(emptyList(),
            listOf(ban, pkgBan, hide, fix))
        assertEquals(4, storeB.size)
        val state = feedbackState(storeB)
        assertEquals(4, state.size)
        // The browsing filter (the core's founding
        // consumer shape): the vetoed host is gone
        // even at fifty visits; the clean host
        // survives.
        val records = listOf(
            SyncRecord(
                SyncCategory.BROWSER_SUGGESTIONS.id,
                "ads.example", t0, fields = mapOf(
                    "host" to "ads.example",
                    "title" to "Ads", "visits" to "50")),
            SyncRecord(
                SyncCategory.BROWSER_SUGGESTIONS.id,
                "good.example", t0, fields = mapOf(
                    "host" to "good.example",
                    "title" to "Good", "visits" to "3")))
        val suggestions = browsingSuggestionsFromRecords(
            records, suppressedSubjects(state,
                FeedbackSubjectKind.HOST, t0))
        assertEquals(listOf("good.example"),
            suggestions.map { it.host })
        // The package gate set.
        val pkgGate = suppressedSubjects(state,
            FeedbackSubjectKind.PACKAGE, t0)
        assertTrue("com.example.app" in pkgGate)
        assertTrue("com.example.hidden" in pkgGate)
        // The Library's applied overrides.
        assertEquals("Games", correctedCategory(state,
            FeedbackSubjectKind.PACKAGE,
            "com.example.app/.MainActivity"))
        assertEquals(
            mapOf("com.example.app/.MainActivity"
                to "Games"),
            categoryOverridesWithFold(emptyMap(),
                state))
    }

    /** Last-writer-wins is by AUTHORED-AT, never
     *  arrival order: a newer Allow again lifts an
     *  older ban even when the ban arrives second —
     *  through the store merge AND the fold. */
    @Test fun allowAgainLiftsByTimestampNotArrival() {
        val a = generateSoftwareIdentity("Phone A")
        val b = generateSoftwareIdentity("Phone B")
        val ban = authored(a, 1, t0,
            FeedbackSubjectKind.HOST, "ads.example",
            FeedbackAction.DONT_SUGGEST)
        val lift = authored(b, 1, t0 + day,
            FeedbackSubjectKind.HOST, "ads.example",
            FeedbackAction.ALLOW_AGAIN)
        // Arrival order reversed: lift first.
        val store = mergeFeedbackUpdates(emptyList(),
            listOf(lift, ban))
        assertEquals(1, store.size)
        val state = feedbackState(store)
        assertFalse(isSuppressed(state,
            FeedbackSubjectKind.HOST, "ads.example",
            t0 + 2 * day))
        // And the ban alone, before the lift's
        // timestamp, still holds at its own time.
        val banOnly = feedbackState(listOf(ban))
        assertTrue(isSuppressed(banOnly,
            FeedbackSubjectKind.HOST, "ads.example",
            t0 + 2 * day))
    }

    /** A not-now suppresses inside its window and
     *  releases after it — the dismissal's softer
     *  semantics, as a record. */
    @Test fun notNowExpiryHonoured() {
        val a = generateSoftwareIdentity("Phone A")
        val notNow = authored(a, 1, t0,
            FeedbackSubjectKind.PACKAGE,
            "com.example.app",
            FeedbackAction.NOT_NOW_UNTIL,
            until = t0 + FEEDBACK_NOT_NOW_MS)
        val state = feedbackState(listOf(notNow))
        assertTrue(isSuppressed(state,
            FeedbackSubjectKind.PACKAGE,
            "com.example.app", t0 + day))
        assertFalse(isSuppressed(state,
            FeedbackSubjectKind.PACKAGE,
            "com.example.app", t0 + 8 * day))
    }

    /** Forgery on the NEW surfaces folds to
     *  nothing: a correction and a hide signed by
     *  the WRONG key (v230 proved the host act on
     *  the search path), and an honest update with
     *  its subject tampered after signing. */
    @Test fun forgedActsFoldToNothing() {
        val a = generateSoftwareIdentity("Phone A")
        val b = generateSoftwareIdentity("Phone B")
        val forgedFix = buildFeedbackUpdate(a.first,
            signerFor(b.second), 1, "", t0,
            FeedbackSubjectKind.PACKAGE,
            "com.example.app/.MainActivity",
            FeedbackAction.CATEGORY_CORRECTION,
            correctedCategory = "Games")
        assertTrue(feedbackState(listOf(forgedFix))
            .isEmpty())
        val forgedHide = buildFeedbackUpdate(a.first,
            signerFor(b.second), 1, "", t0,
            FeedbackSubjectKind.PACKAGE,
            "com.example.hidden",
            FeedbackAction.HIDE)
        assertTrue(feedbackState(listOf(forgedHide))
            .isEmpty())
        val honest = authored(a, 1, t0,
            FeedbackSubjectKind.HOST, "ads.example",
            FeedbackAction.DONT_SUGGEST)
        val tampered = honest.copy(record =
            honest.record.copy(fields =
                honest.record.fields +
                    ("subject" to "other.example")))
        assertTrue(feedbackState(listOf(tampered))
            .isEmpty())
        assertEquals(1,
            feedbackState(listOf(honest)).size)
    }

    /** Pull serving carries the fold WINNERS, not
     *  the history: a peer recovering by pull
     *  receives the act in force per item (the
     *  allow-again, not the superseded ban) plus
     *  the standing correction — and the served
     *  lines fold back to the same state. */
    @Test fun pullServesFoldWinners() {
        val a = generateSoftwareIdentity("Phone A")
        val b = generateSoftwareIdentity("Phone B")
        val ban = authored(a, 1, t0,
            FeedbackSubjectKind.HOST, "ads.example",
            FeedbackAction.DONT_SUGGEST)
        val lift = authored(b, 1, t0 + day,
            FeedbackSubjectKind.HOST, "ads.example",
            FeedbackAction.ALLOW_AGAIN)
        val fix = authored(a, 2, t0,
            FeedbackSubjectKind.PACKAGE,
            "com.example.app/.MainActivity",
            FeedbackAction.CATEGORY_CORRECTION,
            corrected = "Games")
        val updates = listOf(ban, lift, fix)
        val plan = planPull(SyncLog(updates),
            PullRequest("com.walhsys.bookbrowser",
                emptySet()))
        assertTrue(SYNC_FEEDBACK_CATEGORY in
            plan.categoriesServed)
        // The plan's lines are RECORD lines: the
        // winners ride as their records (the fold
        // verified them before serving). Parse them
        // back the way a recovering peer does.
        val servedActs = parseSyncRecords(
            plan.lines.joinToString("\n"))!!
            .filter { it.category ==
                SYNC_FEEDBACK_CATEGORY }
            .mapNotNull { feedbackFromRecord(it) }
        assertEquals(2, servedActs.size)
        // Exactly the fold's winner set — the
        // allow-again and the correction; the
        // superseded ban is NOT served.
        val winners = feedbackState(updates)
            .map { it.recordId() to it.action }.toSet()
        assertEquals(winners, servedActs
            .map { it.recordId() to it.action }.toSet())
        assertFalse(servedActs.any {
            it.action == FeedbackAction.DONT_SUGGEST })
        val correction = servedActs.single {
            it.action ==
                FeedbackAction.CATEGORY_CORRECTION }
        assertEquals("Games",
            correction.correctedCategory)
    }

    /** The Library union: a local-only correction
     *  stands; the fold's correction wins for its
     *  item; the fold's allow-again lifts a local
     *  correction; non-correction acts never touch
     *  the map. */
    @Test fun categoryFoldUnionSemantics() {
        val a = generateSoftwareIdentity("Phone A")
        val fix = authored(a, 1, t0,
            FeedbackSubjectKind.PACKAGE,
            "com.example.app/.MainActivity",
            FeedbackAction.CATEGORY_CORRECTION,
            corrected = "Games")
        val lift = authored(a, 2, t0 + day,
            FeedbackSubjectKind.PACKAGE,
            "com.example.local/.MainActivity",
            FeedbackAction.ALLOW_AGAIN)
        val ban = authored(a, 3, t0,
            FeedbackSubjectKind.PACKAGE,
            "com.example.banned",
            FeedbackAction.DONT_SUGGEST)
        val state = feedbackState(listOf(fix, lift,
            ban))
        val local = mapOf(
            "com.example.app/.MainActivity"
                to "Media",
            "com.example.local/.MainActivity"
                to "Tools",
            "com.example.untouched/.MainActivity"
                to "Social")
        val applied = categoryOverridesWithFold(
            local, state)
        assertEquals("Games",
            applied["com.example.app/.MainActivity"])
        assertFalse(applied.containsKey(
            "com.example.local/.MainActivity"))
        assertEquals("Social",
            applied["com.example.untouched/" +
                ".MainActivity"])
        assertFalse(applied.containsKey(
            "com.example.banned"))
    }

    /** The authored update survives the store's
     *  own serialise/parse round trip — the exact
     *  text the feedback store persists — and
     *  still verifies into the fold. */
    @Test fun authoredUpdateSurvivesStoreRoundTrip() {
        val a = generateSoftwareIdentity("Phone A")
        val update = authored(a, 1, t0,
            FeedbackSubjectKind.HOST, "ads.example",
            FeedbackAction.DONT_SUGGEST)
        val text = feedbackUpdatesToString(
            listOf(update))
        val back = feedbackUpdatesFromString(text)
        assertEquals(1, back.size)
        assertEquals(update.hash, back[0].hash)
        assertEquals(1, feedbackState(back).size)
        assertEquals(serialiseSyncUpdate(update),
            text)
    }

    // ---------- wiring pins (Android-bound seams) --

    /** S1 authoring is wired at every commissioned
     *  surface. (v231: the concept sub-item stayed
     *  on the concept-weights vehicle ONLY — the
     *  named STOP, dual representation would
     *  diverge. v233 FLIPS that pin, disclosed in
     *  the v233 HANDOVER: under the core's one
     *  merge law, LearningStore now authors
     *  CONCEPT acts through the same seam.) */
    @Test fun authoringWiring() {
        val sync = src("SyncLauncher.kt")
        assertTrue(sync.contains(
            "authorFeedback(ctx, " +
                "FeedbackSubjectKind.HOST,"))
        val store = src("IntentStore.kt")
        assertTrue(store.contains(
            "feedbackActForIntentFeedback(feedback," +
                " now)"))
        assertTrue(store.contains("authorFeedback" +
            "(context,"))
        val main = src("MainActivity.kt")
        assertEquals(7, Regex("authorFeedback" +
            "\\(appContext,").findAll(main).count())
        // v233: the STOP is LIFTED (one merge law,
        // BookCore 0.16.0): LearningStore authors
        // FeedbackCore records for concept acts,
        // with the core's hashed subject.
        val learning = src("LearningStore.kt")
        assertTrue(learning.contains("authorFeedback"))
        assertTrue(learning.contains(
            "conceptFeedbackSubject(conceptId)"))
    }

    /** S2 consumption is wired at the three
     *  non-search surfaces, and pull serving
     *  carries the store's real feedback updates. */
    @Test fun consumptionWiring() {
        val sync = src("SyncLauncher.kt")
        // v243 re-pin (disclosed): the browsing
        // filter's union moved into the pure
        // browsingSuppressedHosts — the Settings
        // websites list reads the same function
        // (S-HOST-ALLOW-AGAIN's one source of
        // truth). The fold still enters through
        // suppressedSubjects, now inside that
        // function, fed by the same cached fold
        // at the browsingSuggestions call site.
        assertTrue(sync.contains(
            "suppressedSubjects(fleetState,"))
        assertTrue(sync.contains(
            "fleetFeedbackStateCached(store), now)"))
        assertTrue(sync.contains(
            "return SyncLog(updates +"))
        // v232 seal re-pin (disclosed): pullStateLog
        // now appends the place-card updates after
        // the feedback updates (v232 S1) — the
        // feedback leg's shape is unchanged, the
        // expression continues instead of closing.
        assertTrue(sync.contains(
            "feedbackUpdatesFromString(" +
                "store.feedbackUpdates) +"))
        val store = src("IntentStore.kt")
        assertTrue(store.contains(
            "suppressedSubjects("))
        assertTrue(src("Apps.kt").contains(
            "effectiveCategoryOverrides(context)"))
        assertTrue(src("UserCategories.kt").contains(
            "fun categoryOverridesWithFold("))
    }

    /** S3 hygiene: the level-3 wipe paths clear
     *  the feedback store (via the fleet-security
     *  clearer, both paths), the store key stays
     *  DEVICE-classified, and this build adds NO
     *  new BookSyncStore pref key (the authored
     *  acts persist into v230's store). */
    @Test fun wipeAndBackupHygiene() {
        assertTrue(BACKUP_DEVICE_KEYS.contains(
            "syncFeedbackUpdates"))
        val clearer = src("FleetSecurityLauncher.kt")
        assertTrue(clearer.contains(
            "store.feedbackUpdates = \"\""))
        val wipe = src("Wipe.kt")
        assertTrue(Regex("clearFleetSecurityState" +
            "\\(store\\)").findAll(wipe).count() >= 2)
        val sync = src("SyncLauncher.kt")
        assertFalse(sync.contains("syncFeedback" +
            "Authored"))
        // The host sets the wipe's learned branch
        // clears are the same sets S1 writes.
        assertTrue(wipe.contains(
            "store.suppressedHosts = emptySet()"))
        assertTrue(wipe.contains(
            "store.notNowHosts = emptyMap()"))
    }

    /** The dialog's old local-only sentence is
     *  gone; the new sentence stands in EN at the
     *  call site and in HU in the dictionary (the
     *  noUntranslatedTrKeys rule). */
    @Test fun dialogWordingCorrected() {
        val ui = src("IntentUi.kt")
        assertFalse(ui.contains(
            "Feedback is stored only on this phone"))
        assertTrue(ui.contains(
            "Feedback is shared across your " +
                "Boo(k) apps and devices"))
        I18nState.applyChoice("hu")
        try {
            assertTrue(tr("Feedback is shared " +
                "across your Boo(k) apps and " +
                "devices, and changes future " +
                "ranking.") !=
                "Feedback is shared across your " +
                    "Boo(k) apps and devices, and " +
                    "changes future ranking.")
        } finally {
            I18nState.applyChoice("system")
        }
    }

    /** The search panel's press gate and DiagLog
     *  instruments are untouched by this build
     *  (the standing guard, re-pinned). */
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
