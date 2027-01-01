package com.walhsys.foldduo

import com.walhsys.bookcore.sync.ExplicitFeedback
import com.walhsys.bookcore.sync.FeedbackAction
import com.walhsys.bookcore.sync.FeedbackSubjectKind
import com.walhsys.bookcore.sync.SyncCategory
import com.walhsys.bookcore.sync.SyncIdentity
import com.walhsys.bookcore.sync.SyncRecord
import com.walhsys.bookcore.sync.browsingSuggestionsFromRecords
import com.walhsys.bookcore.sync.buildFeedbackUpdate
import com.walhsys.bookcore.sync.feedbackFromRecord
import com.walhsys.bookcore.sync.feedbackState
import com.walhsys.bookcore.sync.generateSoftwareIdentity
import com.walhsys.bookcore.sync.isSuppressed
import com.walhsys.bookcore.sync.suppressedSubjects
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.KeyPair
import java.security.Signature

/**
 * v243 — S-HOST-ALLOW-AGAIN + S-POOL-HONESTY
 * (Barney's 1B ruling, 1 Jan 21:38, on the
 * website-dismissal audit).
 *
 * The audit's findings, as law for this build:
 * a website dismissal writes a per-HOST veto
 * only (✕ / Not now = a seven-day NOT_NOW;
 * Don't suggest this = DONT_SUGGEST, fleet-
 * signed); the capsule shows ONE browsing pick
 * from a visits-ranked pool of at most six;
 * apps have a Settings "Not suggested" list
 * with Allow again, but hosts had NO allow-
 * again surface and no code path removed a
 * local suppressedHosts entry — a vetoed host
 * was effectively permanent from this app, and
 * a dismissal that emptied the one-deep pool
 * read as the whole website surface dying.
 *
 * Executed here: (i) the allow-again's two
 * halves — the authored ALLOW_AGAIN act's
 * shape and the local clears; (ii) a vetoed-
 * then-allowed host is pick-eligible again,
 * through the local sets AND through the
 * fleet fold (incl. an in-window not-now
 * lifted early); (iii) the pool-empty
 * predicate fires iff the post-dismissal pool
 * is empty, for BOTH dismissal forms; (iv)
 * the websites list's set IS the suppression
 * set — one function, both readers. The plan
 * seam (the notice keeps Continue browsing a
 * candidate with no pick behind it) executes
 * too. Android-bound wiring (the store writes,
 * the broadcast inside authorFeedback, the
 * composables) is source-pinned, in the
 * standing style of this suite.
 */
class V243Test {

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
        id: Triple<SyncIdentity, KeyPair, KeyPair>,
        seq: Long, at: Long,
        kind: FeedbackSubjectKind, subject: String,
        action: FeedbackAction, until: Long = 0L) =
        buildFeedbackUpdate(id.first,
            signerFor(id.second), seq, "", at,
            kind, subject, action, until, null)

    private fun rec(host: String, visits: Int) =
        SyncRecord(
            SyncCategory.BROWSER_SUGGESTIONS.id, host,
            t0, fields = mapOf("host" to host,
                "title" to host, "reason" to "Often",
                "visits" to visits.toString()))

    private fun poolHosts(records: List<SyncRecord>,
                          suppressed: Set<String>):
            List<String> =
        browsingSuggestionsFromRecords(records,
            suppressed).map { it.host }

    // ---- (i) allow-again: act shape + local clears ----

    /** The act browsingAllowAgain authors is a
     *  HOST ALLOW_AGAIN with no window — the
     *  exact record shape the package side's
     *  Allow again authors for packages, carried
     *  through the strict parse. */
    @Test fun allowAgainActShape() {
        val record = authoredFeedbackRecord(
            FeedbackSubjectKind.HOST, "ads.example",
            FeedbackAction.ALLOW_AGAIN, t0,
            "device-a")
        assertEquals(
            ExplicitFeedback(FeedbackSubjectKind.HOST,
                "ads.example",
                FeedbackAction.ALLOW_AGAIN, t0,
                "device-a", 0L, null),
            feedbackFromRecord(record))
    }

    /** The local half: the host leaves BOTH
     *  local sets (either alone would leave the
     *  veto alive on one side); every other
     *  entry stands untouched. */
    @Test fun allowAgainClearsBothLocalSets() {
        val (ds, nn) = hostSetsAfterAllowAgain(
            setOf("ads.example", "other.example"),
            mapOf("ads.example" to t0 + 7 * day,
                "third.example" to t0 + 3 * day),
            "ads.example")
        assertEquals(setOf("other.example"), ds)
        assertEquals(
            mapOf("third.example" to t0 + 3 * day), nn)
        // A host held by only one side still
        // clears cleanly from both.
        val (ds2, nn2) = hostSetsAfterAllowAgain(
            emptySet(),
            mapOf("ads.example" to t0 + day),
            "ads.example")
        assertTrue(ds2.isEmpty())
        assertTrue(nn2.isEmpty())
    }

    /** The wiring: browsingAllowAgain runs both
     *  halves and the refresh, in the shipped
     *  source — the store writes via the pure
     *  transform, the ALLOW_AGAIN act via
     *  authorFeedback, the pick refresh in the
     *  same beat. */
    @Test fun allowAgainWiringPinned() {
        val sync = src("SyncLauncher.kt")
        val body = sync.substringAfter(
            "fun browsingAllowAgain(")
            .substringBefore("\n}\n")
        assertTrue(body.contains(
            "hostSetsAfterAllowAgain("))
        assertTrue(body.contains(
            "store.suppressedHosts = ds"))
        assertTrue(body.contains(
            "store.notNowHosts = nn"))
        assertTrue(body.contains(
            "authorFeedback(ctx, FeedbackSubjectKind.HOST,"))
        assertTrue(body.contains(
            "FeedbackAction.ALLOW_AGAIN"))
        assertTrue(body.contains(
            "refreshBrowsingForNow(ctx, store)"))
        // And browsingFeedback's local writes run
        // the same dismissal transform the pool
        // predicate executes.
        val fb = sync.substringAfter(
            "fun browsingFeedback(")
            .substringBefore("\n}\n")
        assertTrue(fb.contains(
            "hostSetsAfterDismissal("))
        assertTrue(fb.contains(
            "store.suppressedHosts = ds"))
        assertTrue(fb.contains(
            "store.notNowHosts = nn"))
    }

    // ---- (ii) vetoed-then-allowed = eligible again ----

    /** Through the local sets: vetoed, the host
     *  is out of the pool; allowed again, it is
     *  the pool's head once more (visits order
     *  unchanged — eligibility, not amnesty for
     *  the ranking). */
    @Test fun allowedHostEligibleAgainLocally() {
        val records = listOf(rec("a.example", 9),
            rec("b.example", 3))
        val vetoed = browsingSuppressedHosts(
            setOf("a.example"), emptyMap(),
            emptyList(), t0)
        assertEquals(listOf("b.example"),
            poolHosts(records, vetoed))
        val (ds, nn) = hostSetsAfterAllowAgain(
            setOf("a.example"), emptyMap(),
            "a.example")
        val lifted = browsingSuppressedHosts(
            ds, nn, emptyList(), t0)
        assertTrue(lifted.isEmpty())
        assertEquals(listOf("a.example", "b.example"),
            poolHosts(records, lifted))
    }

    /** Through the fleet fold: a DONT_SUGGEST
     *  authored on another fleet member
     *  suppresses here; a newer ALLOW_AGAIN
     *  lifts it — and an in-window NOT_NOW is
     *  lifted EARLY by the same act (the
     *  Settings row's whole point for timed
     *  vetoes). */
    @Test fun allowedHostEligibleAgainViaFleet() {
        val a = generateSoftwareIdentity("Phone A")
        val ban = authored(a, 1, t0,
            FeedbackSubjectKind.HOST, "ads.example",
            FeedbackAction.DONT_SUGGEST)
        val lift = authored(a, 2, t0 + day,
            FeedbackSubjectKind.HOST, "ads.example",
            FeedbackAction.ALLOW_AGAIN)
        val state = feedbackState(
            mergeFeedbackUpdates(emptyList(),
                listOf(ban, lift)))
        assertFalse(isSuppressed(state,
            FeedbackSubjectKind.HOST, "ads.example",
            t0 + 2 * day))
        val records = listOf(rec("ads.example", 9),
            rec("b.example", 3))
        assertEquals(listOf("ads.example",
            "b.example"),
            poolHosts(records, browsingSuppressedHosts(
                emptySet(), emptyMap(), state,
                t0 + 2 * day)))
        // The timed form: not-now at t0 for seven
        // days, allow-again at t0+1d — at t0+2d
        // the host is back, five days early.
        val notNow = authored(a, 3, t0,
            FeedbackSubjectKind.HOST, "slow.example",
            FeedbackAction.NOT_NOW_UNTIL,
            until = t0 + 7 * day)
        val earlyLift = authored(a, 4, t0 + day,
            FeedbackSubjectKind.HOST, "slow.example",
            FeedbackAction.ALLOW_AGAIN)
        val timed = feedbackState(
            mergeFeedbackUpdates(emptyList(),
                listOf(notNow, earlyLift)))
        assertFalse(isSuppressed(timed,
            FeedbackSubjectKind.HOST, "slow.example",
            t0 + 2 * day))
        // Sanity: without the lift, the same
        // instant is still inside the window.
        val unlifted = feedbackState(listOf(notNow))
        assertTrue(isSuppressed(unlifted,
            FeedbackSubjectKind.HOST, "slow.example",
            t0 + 2 * day))
    }

    // ---- (iii) the pool-empty predicate ----

    /** Fires iff the post-dismissal pool is
     *  empty — both dismissal forms, successor
     *  present and absent, and no false positive
     *  for a dismissal outside the pool. A
     *  candidate already vetoed by the fleet
     *  counts as gone: the pool the predicate
     *  reads is the union the filter reads. */
    @Test fun poolEmptyFiresIffPoolEmpties() {
        val two = listOf(rec("a.example", 9),
            rec("b.example", 3))
        val one = listOf(rec("a.example", 9))
        // Don't-suggest the head of two: the
        // successor remains — no line.
        assertFalse(browsingPoolEmptyAfterDismissal(
            two, emptySet(), emptyMap(), emptyList(),
            "a.example", dontSuggest = true, t0))
        // Don't-suggest the only candidate: line.
        assertTrue(browsingPoolEmptyAfterDismissal(
            one, emptySet(), emptyMap(), emptyList(),
            "a.example", dontSuggest = true, t0))
        // Not-now form, same law.
        assertTrue(browsingPoolEmptyAfterDismissal(
            one, emptySet(), emptyMap(), emptyList(),
            "a.example", dontSuggest = false, t0))
        assertFalse(browsingPoolEmptyAfterDismissal(
            two, emptySet(), emptyMap(), emptyList(),
            "a.example", dontSuggest = false, t0))
        // Dismissing a host that is not in the
        // pool leaves the pool standing.
        assertFalse(browsingPoolEmptyAfterDismissal(
            one, emptySet(), emptyMap(), emptyList(),
            "zzz.example", dontSuggest = true, t0))
        // The second candidate already fleet-
        // vetoed: dismissing the visible one
        // empties the pool in truth.
        val a = generateSoftwareIdentity("Phone A")
        val fleetBan = feedbackState(listOf(
            authored(a, 1, t0,
                FeedbackSubjectKind.HOST, "b.example",
                FeedbackAction.DONT_SUGGEST)))
        assertTrue(browsingPoolEmptyAfterDismissal(
            two, emptySet(), emptyMap(), fleetBan,
            "a.example", dontSuggest = true, t0))
    }

    /** The dismissal beat's wiring: the notice
     *  state is assigned from the predicate, and
     *  assigned AFTER the refresh (so the
     *  refresh's clear-on-a-live-pick cannot
     *  erase the beat just created); the refresh
     *  itself clears the notice when a pick
     *  lands. */
    @Test fun poolEmptyWiringPinned() {
        val sync = src("SyncLauncher.kt")
        val fb = sync.substringAfter(
            "fun browsingFeedback(")
            .substringBefore("\n}\n")
        assertTrue(fb.contains(
            "browsingPoolEmptyAfterDismissal("))
        val assignAt = fb.indexOf(
            "BrowsingForNowState.poolEmptyNotice = poolEmpty")
        assertTrue(assignAt > fb.indexOf(
            "refreshBrowsingForNow(ctx, store)"))
        val refresh = sync.substringAfter(
            "fun refreshBrowsingForNow(")
            .substringBefore("\n}\n")
        assertTrue(refresh.contains(
            "BrowsingForNowState.poolEmptyNotice = false"))
    }

    // ---- (iv) the list IS the suppression set ----

    /** One function, both readers: the set is
     *  the union of local don't-suggest,
     *  in-window local not-now, and the fold's
     *  suppressed HOST subjects — expired
     *  not-now hosts and lifted hosts are in
     *  neither the set nor the filtered pool,
     *  and a PACKAGE act never leaks into the
     *  host set however its subject is spelled. */
    @Test fun websitesListEqualsSuppressionSet() {
        val a = generateSoftwareIdentity("Phone A")
        val updates = listOf(
            authored(a, 1, t0,
                FeedbackSubjectKind.HOST, "d.example",
                FeedbackAction.DONT_SUGGEST),
            authored(a, 2, t0,
                FeedbackSubjectKind.HOST, "e.example",
                FeedbackAction.NOT_NOW_UNTIL,
                until = t0 + 5 * day),
            authored(a, 3, t0,
                FeedbackSubjectKind.HOST, "f.example",
                FeedbackAction.DONT_SUGGEST),
            authored(a, 4, t0 + day,
                FeedbackSubjectKind.HOST, "f.example",
                FeedbackAction.ALLOW_AGAIN),
            authored(a, 5, t0,
                FeedbackSubjectKind.PACKAGE, "g.example",
                FeedbackAction.DONT_SUGGEST))
        val state = feedbackState(
            mergeFeedbackUpdates(emptyList(),
                updates))
        val now = t0 + 2 * day
        val set = browsingSuppressedHosts(
            setOf("a.example"),
            mapOf("b.example" to t0 + 3 * day,
                "c.example" to t0 - day),
            state, now)
        assertEquals(setOf("a.example", "b.example",
            "d.example", "e.example"), set)
        // The filter over the same set drops
        // exactly the set's members from the
        // pool: c (expired), f (lifted) and g
        // (a package act) all survive.
        val records = listOf("a.example", "b.example",
            "c.example", "d.example", "e.example",
            "f.example", "g.example")
            .map { rec(it, 5) }
        assertEquals(listOf("c.example", "f.example",
            "g.example"), poolHosts(records, set))
        // The fold half of the set is the core's
        // own suppressedSubjects — the list and
        // the filter share that too.
        assertEquals(setOf("d.example", "e.example"),
            suppressedSubjects(state,
                FeedbackSubjectKind.HOST, now))
    }

    /** Both readers call the one function: the
     *  capsule filter (browsingSuggestions) and
     *  the Settings websites load in
     *  IntentEngineSettings. */
    @Test fun oneSourceOfTruthPinned() {
        val sync = src("SyncLauncher.kt")
        val filter = sync.substringAfter(
            "fun browsingSuggestions(")
            .substringBefore("\n}\n")
        assertTrue(filter.contains(
            "browsingSuppressedHosts("))
        val ui = src("IntentUi.kt")
        assertTrue(ui.contains(
            "browsingSuppressedHosts("))
        // The rows' tap is the two-half lift.
        assertTrue(ui.contains(
            "browsingAllowAgain(context, host)"))
    }

    // ---- the plan seam + the card's honesty line ----

    /** While the notice stands, Continue
     *  browsing stays in the plan with no pick
     *  behind it; without the notice (and no
     *  pick) it is absent, exactly as before;
     *  with a pick, the pick's own candidate
     *  stands and the notice adds nothing. */
    @Test fun noticeKeepsCardInPlan() {
        val withNotice = capsuleCardCandidates(
            appPickConfidence = null,
            appPickDismissed = false,
            browsingVisits = null,
            briefingEligible = false,
            browsingPoolEmptyNotice = true)
        assertEquals(
            listOf(CapsuleCardType.CONTINUE_BROWSING),
            capsuleCardPlan(withNotice))
        val noNotice = capsuleCardCandidates(
            appPickConfidence = null,
            appPickDismissed = false,
            browsingVisits = null,
            briefingEligible = false,
            browsingPoolEmptyNotice = false)
        assertTrue(capsuleCardPlan(noNotice)
            .isEmpty())
        val withPick = capsuleCardCandidates(
            appPickConfidence = null,
            appPickDismissed = false,
            browsingVisits = 5,
            briefingEligible = false,
            browsingPoolEmptyNotice = true)
        val browsing = withPick.filter {
            it.type == CapsuleCardType.CONTINUE_BROWSING }
        assertEquals(1, browsing.size)
        assertEquals(capsuleBrowsingRelevance(5),
            browsing.single().relevance, 0.0)
    }

    /** The card renders the line: the shipped
     *  source carries the notice branch, the
     *  honesty copy through tr(), and the ✕
     *  that clears the state. */
    @Test fun honestyLinePinned() {
        val ui = src("IntentUi.kt")
        val card = ui.substringAfter(
            "fun BrowsingForNowCard(")
            .substringBefore(
                "/** v232 (PlaceCard, S3)")
        assertTrue(card.contains(
            "BrowsingForNowState.poolEmptyNotice"))
        assertTrue(card.contains(
            "tr(\"That was the only site Boo(k) " +
                "had to offer.\")"))
        assertTrue(card.contains(
            ".poolEmptyNotice = false"))
    }
}
