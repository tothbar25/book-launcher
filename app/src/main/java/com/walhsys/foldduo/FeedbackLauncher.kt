package com.walhsys.foldduo

import android.content.Context
import android.content.Intent
import com.walhsys.bookcore.intent.ContributionSnapshot
import com.walhsys.bookcore.intent.IntentFeedback
import com.walhsys.bookcore.intentsearch.Suppression
import com.walhsys.bookcore.sync.ExplicitFeedback
import com.walhsys.bookcore.sync.FeedbackAction
import com.walhsys.bookcore.sync.FeedbackSubjectKind
import com.walhsys.bookcore.sync.SYNC_FEEDBACK_CATEGORY
import com.walhsys.bookcore.sync.PARCEL_BUDGET_BYTES
import com.walhsys.bookcore.sync.SyncLog
import com.walhsys.bookcore.sync.SyncRecord
import com.walhsys.bookcore.sync.SyncUpdate
import com.walhsys.bookcore.sync.encryptSyncPayload
import com.walhsys.bookcore.sync.parcelBytes
import com.walhsys.bookcore.sync.feedbackGate
import com.walhsys.bookcore.sync.feedbackGateForConcept
import com.walhsys.bookcore.sync.feedbackState
import com.walhsys.bookcore.sync.unifiedConceptFeedbackState
import com.walhsys.bookcore.sync.parseSyncUpdate
import com.walhsys.bookcore.sync.serialiseSyncPayload
import com.walhsys.bookcore.sync.serialiseSyncUpdate
import java.net.URI

/**
 * v230 (Slice 2, S3b): the Launcher's consume-side
 * adoption of FeedbackCore (BookCore 0.11.0 §B) for
 * the SEARCH suppression path.
 *
 * The founding trace (audits/launcher-dont-suggest-
 * sync-trace-2026-12-28.md) convicted the pattern:
 * explicit user feedback travelled only where it
 * could be squeezed into a vehicle built for
 * something else. FeedbackCore is the dedicated
 * vehicle — one record per item, LWW merge, a gate
 * ahead of learned weights. Until this build the
 * Launcher neither authored nor consumed it: the
 * web-search re-rank withheld only on the merged
 * concept profile (the concept-weights vehicle), so
 * an explicit act that arrived as a FeedbackCore
 * record — the fleet's canonical form since
 * 0.11.0 — was invisible to search.
 *
 * This file is the consume half, scoped to search:
 * verified explicit-feedback updates from consumed
 * packages are persisted (bounded, local-only —
 * this app keeps record stores, not an update log,
 * the same reason v228 built its evidence store),
 * folded by the core's own [feedbackState], and
 * applied in the search scorer as a gate AHEAD of
 * the learned profile. The Launcher's own local
 * host sets (the For-now card's Don't suggest /
 * Not now) are unioned into the same gate for
 * hosts: they are this device's own explicit word
 * in its pre-FeedbackCore local form, and search
 * honours the word whichever vehicle carries it.
 *
 * NOT in this build (named, not silent): authoring
 * FeedbackCore records from the Launcher's own
 * feedback surfaces (For-now cards, the Why-this?
 * dialog, Learned interests, Library corrections)
 * and consuming the fold at non-search surfaces.
 * That is the Launcher-wide FeedbackCore adoption
 * the 28 Dec placement queued as its own section;
 * this build closes the search path's bypass, as
 * commissioned, and leaves the fold accessor here
 * for that section to build on.
 *
 * v231 (FeedbackCore adoption): the section below
 * IS that Launcher-wide adoption — authoring from
 * every surface the 28 Dec audit named, and the
 * fold consumed at the non-search surfaces (the
 * browsing card filter, the app-suggestion gate,
 * the Library's applied overrides). The concept
 * sub-item was the one named exception in v231:
 * concept Forget/Allow-again kept travelling
 * inside the concept-weights record only, because
 * the two vehicles merged by different laws and
 * dual representation would diverge.
 *
 * v233 (0.16.0 adoption): the exception is CLOSED.
 * The core's one merge law (ConceptMergeLaw) makes
 * FeedbackCore the sole home of concept explicit
 * state: LearningStore.setDontSuggest authors
 * CONCEPT acts through this file's seam (hashed
 * subjects, via the core's conceptFeedbackSubject),
 * the merged profile is built by the core's
 * mergedConceptProfile over the unified fold, and
 * the search gate's concept leg reads the unified
 * fold through feedbackGateForConcept (see
 * [searchFeedbackState]).
 */

const val FEEDBACK_UPDATES_CAP = 512

// ---- the feedback store ---------------------------

fun feedbackUpdatesFromString(text: String):
        List<SyncUpdate> =
    text.lines().filter { it.isNotBlank() }
        .mapNotNull { parseSyncUpdate(it) }

fun feedbackUpdatesToString(
        updates: List<SyncUpdate>): String =
    updates.joinToString("\n") {
        serialiseSyncUpdate(it) }

/** The core fold's winner order, per item
 *  (FeedbackCore's compareFeedbackWriters):
 *  authored-at (the record's updatedAt), then
 *  origin deviceId, then update hash — a total
 *  order over updates, so the merge keeps exactly
 *  the update [feedbackState] would elect. */
private fun feedbackWriterOrder(a: SyncUpdate,
                                b: SyncUpdate): Int {
    val byTime = a.record.updatedAt
        .compareTo(b.record.updatedAt)
    if (byTime != 0) return byTime
    val byOrigin = a.originDeviceId
        .compareTo(b.originDeviceId)
    if (byOrigin != 0) return byOrigin
    return a.hash.compareTo(b.hash)
}

/** Merge [incoming] verified updates into the
 *  feedback store: only explicit-feedback category
 *  updates are kept, one per item (the record id
 *  IS the (kind, subject) key), the fold winner
 *  under [feedbackWriterOrder]; deterministic
 *  order; hard-capped at [FEEDBACK_UPDATES_CAP]
 *  with the oldest acts dropped first. Pure and
 *  executed by V230Test. */
fun mergeFeedbackUpdates(
        existing: List<SyncUpdate>,
        incoming: List<SyncUpdate>):
        List<SyncUpdate> {
    val byItem = LinkedHashMap<String, SyncUpdate>()
    fun offer(u: SyncUpdate) {
        if (u.record.category !=
            SYNC_FEEDBACK_CATEGORY) return
        val key = u.record.id
        val cur = byItem[key]
        if (cur == null ||
            feedbackWriterOrder(u, cur) > 0)
            byItem[key] = u
    }
    existing.forEach(::offer)
    incoming.forEach(::offer)
    var out = byItem.values.sortedWith(
        compareBy({ it.record.updatedAt },
            { it.originDeviceId }, { it.hash }))
    if (out.size > FEEDBACK_UPDATES_CAP)
        out = out.drop(out.size - FEEDBACK_UPDATES_CAP)
    return out
}

/** Persist verified explicit-feedback updates
 *  from a consumed package. Called from
 *  consumeSyncFromApp with the updates that
 *  passed verify() — never with anything else.
 *  A package carrying no feedback updates leaves
 *  the store untouched. */
fun recordFeedbackUpdates(store: BookSyncStore,
                          verified: List<SyncUpdate>) {
    if (verified.none { it.record.category ==
            SYNC_FEEDBACK_CATEGORY }) return
    val merged = mergeFeedbackUpdates(
        feedbackUpdatesFromString(
            store.feedbackUpdates), verified)
    store.feedbackUpdates =
        feedbackUpdatesToString(merged)
}

/** The fleet's folded explicit feedback, from
 *  this device's persisted verified updates.
 *  [feedbackState] verifies every update again
 *  on the way in — a tampered stored line can
 *  never reach the fold. */
fun fleetFeedbackState(store: BookSyncStore):
        List<ExplicitFeedback> =
    feedbackState(feedbackUpdatesFromString(
        store.feedbackUpdates))

/** Memoised [fleetFeedbackState]: the fold runs
 *  ECDSA verifies, and the search scorer is built
 *  per query change, so the fold is recomputed
 *  only when the persisted text actually changes
 *  (a consumed package landing new acts). */
private object FeedbackStateMemo {
    private var text: String? = null
    private var state: List<ExplicitFeedback> =
        emptyList()
    @Synchronized fun get(store: BookSyncStore):
            List<ExplicitFeedback> {
        val t = store.feedbackUpdates
        if (t != text) {
            state = feedbackState(
                feedbackUpdatesFromString(t))
            text = t
        }
        return state
    }
}

fun fleetFeedbackStateCached(store: BookSyncStore):
        List<ExplicitFeedback> =
    FeedbackStateMemo.get(store)

/** Memoised unified concept fold: the fold runs
 *  ECDSA verifies, and the search scorer is built
 *  per query change, so it is recomputed only when
 *  its inputs (the persisted updates text, the
 *  snapshot contents) actually change — the
 *  [FeedbackStateMemo] pattern, keyed on content. */
private object UnifiedConceptStateMemo {
    private var key: String? = null
    private var state: List<ExplicitFeedback> =
        emptyList()
    @Synchronized fun get(
            updatesText: String,
            snapshots: List<ContributionSnapshot>):
            List<ExplicitFeedback> {
        val k = StringBuilder(updatesText)
        for (s in snapshots) {
            k.append('\u0001')
            k.append(snapshotContentKey(s))
        }
        val keyNow = k.toString()
        if (keyNow != key) {
            state = unifiedConceptFeedbackState(
                feedbackUpdatesFromString(updatesText),
                snapshots)
            key = keyNow
        }
        return state
    }
}

/**
 * THE SEARCH GATE'S STATE (v233): the plain fold's
 * non-CONCEPT acts — HOST, PACKAGE and PLACE_CARD
 * winners, exactly as [fleetFeedbackState] folds
 * them — PLUS the unified fold's concept winners
 * from [unifiedConceptFeedbackState] (authored
 * CONCEPT acts under hashed subjects, and the
 * legacy tier the snapshots' weights-road fields
 * convert to). One list, two laws kept apart by
 * kind: the gate's HOST leg reads the plain half,
 * its CONCEPT leg reads the unified half, and no
 * plain-fold concept act (a raw-id subject can
 * never be a lawful concept act after 0.16.0)
 * reaches the gate. [snapshots] is the merged
 * profile's own snapshot list, exposed by
 * LearningStore — the same evidence the profile
 * constructor reads.
 */
fun searchFeedbackState(
        store: BookSyncStore,
        snapshots: List<ContributionSnapshot>):
        List<ExplicitFeedback> {
    val plain = fleetFeedbackStateCached(store)
        .filter { it.subjectKind !=
            FeedbackSubjectKind.CONCEPT }
    val unified = UnifiedConceptStateMemo.get(
        store.feedbackUpdates, snapshots)
    return plain + unified
}

// ---- the search gate ------------------------------

/** Host comparison form: case-insensitive, one
 *  leading "www." ignored — the same host named
 *  with or without it is the same site. */
fun normalisedSearchHost(host: String): String =
    host.lowercase().removePrefix("www.")

fun searchHostOf(url: String): String? =
    try { URI(url).host } catch (e: Exception) {
        null }

/**
 * THE SEARCH GATE (pure; executed by V230Test):
 * should this web result be withheld at [nowMs],
 * on explicit user word alone? Sources, in order:
 *  1. the fleet fold, HOST acts — a Don't suggest
 *     (or Hide) on the result's host withholds as
 *     DONT_SUGGEST; an in-window Not now withholds
 *     as NOT_NOW; an expired Not now or a newer
 *     Allow again lifts it (the core gate decides);
 *  2. this device's local host sets — the For-now
 *     card's own Don't suggest / Not now, unioned
 *     in (see the file header);
 *  3. the UNIFIED fold, CONCEPT acts — a Don't
 *     suggest on ANY of the result's concepts
 *     withholds absolutely; Not now on ALL of
 *     them withholds until the windows pass.
 * Learned weights are not an input: no score can
 * resurrect what the user vetoed (the FeedbackCore
 * precedence contract). The concept-profile gate
 * inside ProfileIntentScorer still runs after
 * this — the two are unioned, never alternatives.
 *
 * v233 (0.16.0 adoption, Site 2): the [state] this
 * gate reads is the COMBINED state assembled by
 * [searchFeedbackState] — the plain fold's
 * non-CONCEPT acts (the HOST leg above, unchanged)
 * plus the unified fold's concept winners
 * (FeedbackCore CONCEPT acts under their hashed
 * subjects, and the legacy tier converted from
 * the snapshots' weights-road fields). The
 * per-concept call is the core's
 * [feedbackGateForConcept] — the hash is handled
 * inside. Before this build the concept leg read
 * the plain fold with RAW ids, which could never
 * match a hashed subject: the v231 stop's second
 * half, closed here.
 */
fun searchSuppression(
        state: List<ExplicitFeedback>,
        localDontSuggestHosts: Set<String>,
        localNotNowHosts: Map<String, Long>,
        conceptIds: Set<String>,
        host: String?,
        nowMs: Long): Suppression? {
    if (host != null) {
        val hostN = normalisedSearchHost(host)
        for (act in state) {
            if (act.subjectKind !=
                FeedbackSubjectKind.HOST) continue
            if (normalisedSearchHost(act.subject) !=
                hostN) continue
            val gate = feedbackGate(state,
                FeedbackSubjectKind.HOST,
                act.subject, nowMs)
            if (gate.suppressed) return when (
                gate.suppressingAction) {
                FeedbackAction.NOT_NOW_UNTIL ->
                    Suppression.NOT_NOW
                else -> Suppression.DONT_SUGGEST
            }
        }
        if (localDontSuggestHosts.any {
                normalisedSearchHost(it) == hostN })
            return Suppression.DONT_SUGGEST
        val localUntil = localNotNowHosts.entries
            .firstOrNull {
                normalisedSearchHost(it.key) == hostN }
            ?.value
        if (localUntil != null && localUntil > nowMs)
            return Suppression.NOT_NOW
    }
    if (conceptIds.isNotEmpty()) {
        var allNotNow = true
        var anyKnown = false
        for (id in conceptIds) {
            val gate = feedbackGateForConcept(state,
                id, nowMs)
            if (gate.suppressed &&
                gate.suppressingAction !=
                    FeedbackAction.NOT_NOW_UNTIL)
                return Suppression.DONT_SUGGEST
            if (gate.current != null) anyKnown = true
            if (!gate.suppressed ||
                gate.suppressingAction !=
                    FeedbackAction.NOT_NOW_UNTIL)
                allNotNow = false
        }
        if (anyKnown && allNotNow)
            return Suppression.NOT_NOW
    }
    return null
}

// ---- authoring (v231, S1) ---------------------------

/** The family's standing not-now window: seven
 *  days — the window the local stores have always
 *  used (browsingFeedback's +7d host entries, and
 *  the intent core's own NOT_NOW_MS in
 *  applyFeedback). An authored NOT_NOW_UNTIL
 *  record carries this window so the fleet reads
 *  the same act the local store keeps. */
const val FEEDBACK_NOT_NOW_MS = 7L * 24 * 3600_000L

/**
 * The pure surface mapping for the Why-this?
 * dialog's acts (IntentStore.feedback): which
 * FeedbackCore act, and for a not-now the instant
 * it lifts. Returns null for FORGET — deliberately:
 * forgetting an app erases its LEARNED data, it is
 * not a suggestion-gate act, and the FeedbackCore
 * action set has no act for it; mapping it to a
 * ban would change what the user asked for.
 * Executed by V231Test.
 */
fun feedbackActForIntentFeedback(
        feedback: IntentFeedback, nowMs: Long):
        Pair<FeedbackAction, Long>? =
    when (feedback) {
        IntentFeedback.NOT_NOW ->
            FeedbackAction.NOT_NOW_UNTIL to
                nowMs + FEEDBACK_NOT_NOW_MS
        IntentFeedback.DONT_SUGGEST ->
            FeedbackAction.DONT_SUGGEST to 0L
        IntentFeedback.ALLOW_AGAIN ->
            FeedbackAction.ALLOW_AGAIN to 0L
        IntentFeedback.FORGET -> null
    }

/** The record one surface act authors — the core's
 *  own record shape, built here so every surface
 *  authors identically. Pure; executed by
 *  V231Test through the strict parse. */
fun authoredFeedbackRecord(
        kind: FeedbackSubjectKind, subject: String,
        action: FeedbackAction, at: Long,
        originDeviceId: String, until: Long = 0L,
        correctedCategory: String? = null):
        SyncRecord =
    ExplicitFeedback(kind, subject, action, at,
        originDeviceId, until, correctedCategory)
        .toRecord()

/**
 * Author one explicit act into the fleet: the act
 * is signed into this device's sync chain
 * (appendSyncUpdates — the same locked transaction
 * the revocation path uses), written through to
 * the local feedback store at once (so every local
 * gate honours it before any peer answers, and
 * pull serving can carry it — pullStateLog folds
 * the store's real updates), and gossiped to the
 * auto-recognised peers immediately, best-effort,
 * in the revocation path's shape. While sync is
 * paused the act is still authored and held
 * locally — it travels when sync runs (the pull
 * refusal enforces the pause on the serving side).
 *
 * Failure discipline: the caller has ALREADY
 * landed the act in its local store before calling
 * this — the user's word stands on this device no
 * matter what sync does — and any fault here is
 * swallowed whole: sync must never break the
 * surface that took the tap.
 */
fun authorFeedback(ctx: Context,
                   kind: FeedbackSubjectKind,
                   subject: String,
                   action: FeedbackAction,
                   until: Long = 0L,
                   correctedCategory: String? = null,
                   atMs: Long =
                       System.currentTimeMillis()) {
    try {
        val store = BookSyncStore(ctx)
        val own = ensureSyncIdentity(store)
        val record = authoredFeedbackRecord(kind,
            subject, action, atMs, own.deviceId,
            until, correctedCategory)
        val update = appendSyncUpdates(store, own,
            listOf(record)).single()
        // Write-through: the local fold gains the
        // act in the same beat as the local store.
        recordFeedbackUpdates(store, listOf(update))
        if (!store.syncEnabled || !store.autoEnabled)
            return
        val peers = autoAppPeers(store)
        if (peers.isEmpty()) return
        Thread {
            try {
                val text = encryptSyncPayload(
                    serialiseSyncPayload(listOf(update),
                        SyncLog(listOf(update))
                            .haveVector()),
                    listOf(SYNC_FEEDBACK_CATEGORY),
                    own, sign = { keystoreSign(it) },
                    deviceRecipients = peers.map {
                        it.identity },
                    recoveryKeyNormalised = null,
                    createdAt = atMs)
                if (parcelBytes(text) <=
                        PARCEL_BUDGET_BYTES) {
                    for (peer in peers) {
                        if (peer.appPackage.isBlank())
                            continue
                        ctx.sendBroadcast(
                            Intent(SYNC_APP_ACTION)
                                .setPackage(
                                    peer.appPackage)
                                .putExtra(
                                    "bookSyncPackage",
                                    text)
                                .putExtra(
                                    "bookSyncAutomatic",
                                    true))
                    }
                }
            } catch (e: Throwable) {
                // Best-effort gossip: the act is in
                // the chain and the local store, and
                // pull serving carries it from there.
            }
        }.start()
    } catch (e: Throwable) {
        // See the failure discipline above.
    }
}
