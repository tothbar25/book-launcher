package com.walhsys.foldduo

import android.content.Context
import com.walhsys.bookcore.intent.ConceptMerge
import com.walhsys.bookcore.intent.Contribution
import com.walhsys.bookcore.intent.ContributionBrain
import com.walhsys.bookcore.intent.ContributionEvidence
import com.walhsys.bookcore.intent.ContributionLedger
import com.walhsys.bookcore.intent.ContributionSnapshot
import com.walhsys.bookcore.intent.IntentSensitivity
import com.walhsys.bookcore.intent.MergedConceptProfile
import com.walhsys.bookcore.sync.FeedbackAction
import com.walhsys.bookcore.sync.FeedbackSubjectKind
import com.walhsys.bookcore.sync.conceptFeedbackSubject
import com.walhsys.bookcore.sync.conceptSyncFields
import com.walhsys.bookcore.sync.knownConceptIds
import com.walhsys.bookcore.sync.snapshotFromConceptFields

/**
 * v215 (Learning Programme §6, Launcher row): the
 * Launcher's concept-learning store — the Android
 * adapter over the shared Contributions core.
 *
 * PUBLISHING (what the Launcher contributes): app
 * launches fold the launched app's describe-it
 * concepts at PASSIVE; a describe-it / predictive
 * pick folds the chosen result's concept IDs at
 * EXPLICIT; a For now dismissal folds a NEGATIVE for
 * the dismissed app's concepts. Contributions are
 * folded into decayed aggregate weights by the core
 * ledger and DISCARDED — no event, launch or query is
 * ever stored (spec §1.6 NEVER list: no raw text, no
 * raw queries, no event logs).
 *
 * STORAGE: the own ledger persists as its core
 * snapshot encoding ("book-contrib\t1", the format the
 * golden vectors pin); remote origins persist the
 * same way, newest snapshot per origin only.
 *
 * CONSUMPTION: [mergedProfile] merges own + remote
 * snapshots through ConceptMerge — this is the fleet
 * profile (including the Browser's concept-weights)
 * that For now / Continue / Discover / search ranking
 * and predictive search read.
 *
 * SYNC: [ownSyncFields] is the concept-weights record
 * payload (wire adapter in LearningCore.kt);
 * [applyRemoteSnapshot] consumes a sibling's.
 *
 * All access is serialised on [lock]; the ledger is
 * restored lazily from its persisted snapshot through
 * the core's public fold path only.
 */
object LearningStore {
    private const val PREFS = "book_learning"
    private const val OWN_KEY = "ownSnapshotV215"
    private const val REMOTE_PREFIX = "remoteSnapshotV215:"
    private const val ORIGIN_KEY = "originIdV215"
    private const val SHOWN_KEY = "predictiveShownV215"
    private const val ACCEPTED_KEY = "predictiveAcceptedV215"
    private const val DISMISSED_KEY = "predictiveDismissedV215"

    private val lock = Any()
    @Volatile private var ledger: ContributionLedger? = null

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(
            PREFS, Context.MODE_PRIVATE)

    /** This device's stable origin id for its own
     *  ledger (created once, never leaves the device —
     *  the wire form carries hashes and numbers only;
     *  a record's origin on the sync log is the sync
     *  identity's device id, set by the sync layer). */
    fun ownOrigin(context: Context): String {
        val sp = prefs(context)
        sp.getString(ORIGIN_KEY, null)?.let { return it }
        val id = "dev-" + java.util.UUID.randomUUID()
            .toString().take(12)
        sp.edit().putString(ORIGIN_KEY, id).apply()
        return id
    }

    private fun ledgerLocked(context: Context):
            ContributionLedger {
        ledger?.let { return it }
        val origin = ownOrigin(context)
        val text = prefs(context).getString(OWN_KEY, null)
        val restored = text?.let {
            parseContributionSnapshot(it) }
            ?.takeIf { it.originDevice == origin }
            ?.let { restoreLedgerFromSnapshot(it) }
        val l = restored ?: ContributionLedger(origin)
        ledger = l
        return l
    }

    private fun persistLocked(context: Context) {
        val l = ledger ?: return
        val snap = l.snapshot(ContributionBrain.PERSONAL,
            System.currentTimeMillis())
        prefs(context).edit().putString(OWN_KEY,
            ConceptMerge.encodeSnapshot(snap)).apply()
    }

    /** The own folded snapshot (for publishing). */
    fun ownSnapshot(context: Context): ContributionSnapshot =
        synchronized(lock) {
            ledgerLocked(context).snapshot(
                ContributionBrain.PERSONAL,
                System.currentTimeMillis())
        }

    /** The concept-weights record fields for the own
     *  snapshot, or null when there is nothing worth
     *  publishing yet (no weights, no user state). */
    fun ownSyncFields(context: Context):
            Map<String, String>? {
        val snap = ownSnapshot(context)
        if (snap.positive.isEmpty() &&
            snap.negative.isEmpty() &&
            snap.dontSuggest.isEmpty() &&
            snap.notNowUntil.isEmpty()) return null
        return conceptSyncFields(snap)
    }

    /** Fold one contribution through the core ledger
     *  and persist. The contribution is consumed and
     *  discarded; only decayed weights remain. */
    fun fold(context: Context, c: Contribution,
             sensitivity: IntentSensitivity) {
        synchronized(lock) {
            ledgerLocked(context).fold(c, sensitivity)
            persistLocked(context)
        }
    }

    /** A launch's concepts at PASSIVE (the Launcher's
     *  natural signal, §6 row). Confidence is the
     *  mapping's own certainty: a category/label-derived
     *  concept set is real but coarse, so 0.8. */
    fun foldLaunch(context: Context, app: AppEntry,
                   sensitivity: IntentSensitivity) {
        val now = System.currentTimeMillis()
        val origin = ownOrigin(context)
        for (id in conceptsForApp(app.packageName,
            app.label, app.category)) {
            fold(context, Contribution(
                conceptId = id,
                brain = ContributionBrain.PERSONAL,
                evidence = ContributionEvidence.PASSIVE,
                confidence = 0.8, delta = 0.25,
                sourceApp = "LAUNCHER",
                originDevice = origin, atMs = now),
                sensitivity)
        }
    }

    /** A chosen search/describe result's concept IDs at
     *  EXPLICIT (§8: only the CHOSEN result's concept
     *  IDs ever fold — the typed text never does). */
    fun foldExplicitPick(context: Context,
                         conceptIds: Collection<String>,
                         sensitivity: IntentSensitivity) {
        val now = System.currentTimeMillis()
        val origin = ownOrigin(context)
        for (id in conceptIds) {
            if (id.isBlank()) continue
            fold(context, Contribution(
                conceptId = id,
                brain = ContributionBrain.PERSONAL,
                evidence = ContributionEvidence.EXPLICIT,
                confidence = 0.9, delta = 1.5,
                sourceApp = "LAUNCHER",
                originDevice = origin, atMs = now),
                sensitivity)
        }
    }

    /** A dismissed For now suggestion's concepts at
     *  NEGATIVE (small: a dismissal is about this
     *  moment, not a ban — dontSuggest stays the only
     *  hard ban, and it is the user's explicit act).
     *  Takes raw identity fields: the dismissal path
     *  often holds only a package name. */
    fun foldDismissal(context: Context, packageName: String,
                      label: String, category: String,
                      sensitivity: IntentSensitivity) {
        val now = System.currentTimeMillis()
        val origin = ownOrigin(context)
        for (id in conceptsForApp(packageName,
            label, category)) {
            fold(context, Contribution(
                conceptId = id,
                brain = ContributionBrain.PERSONAL,
                evidence = ContributionEvidence.NEGATIVE,
                confidence = 0.8, delta = 0.5,
                sourceApp = "LAUNCHER",
                originDevice = origin, atMs = now),
                sensitivity)
        }
    }

    /** Explicit user state from the Intent Engine
     *  settings: dontSuggest a concept (hard ban) or
     *  lift it again.
     *
     *  v233 (0.16.0 adoption): the act is ALSO
     *  authored onto the FeedbackCore road — the
     *  one merge law's sole authoring path for
     *  concept explicit state. Order is the v231
     *  failure discipline: the local ledger write
     *  lands FIRST (the user's word stands on this
     *  device no matter what sync does, and the
     *  local snapshot keeps carrying the state as
     *  legacy-tier evidence), then the fleet act is
     *  authored through the v231 seam with the
     *  core's hashed subject — never a raw concept
     *  id. authorFeedback swallows its own faults. */
    fun setDontSuggest(context: Context, conceptId: String,
                       banned: Boolean) {
        synchronized(lock) {
            ledgerLocked(context).setDontSuggest(
                ContributionBrain.PERSONAL, conceptId, banned)
            persistLocked(context)
        }
        authorFeedback(context,
            FeedbackSubjectKind.CONCEPT,
            conceptFeedbackSubject(conceptId),
            if (banned) FeedbackAction.DONT_SUGGEST
            else FeedbackAction.ALLOW_AGAIN)
    }

    /** Consume a sibling/fleet snapshot (already
     *  recovered from its wire fields by the caller, or
     *  parsed from a stored encoding). Newest snapshot
     *  per origin replaces; snapshots at or before the
     *  own wipe epoch are rejected (the core's stale
     *  guard lives in merge/fold — the store keeps the
     *  newest only, and forgetAll clears the shelf).
     *  v216: returns true only when the stored snapshot
     *  actually changed — the decision is
     *  [remoteSnapshotReplaces], a content comparison,
     *  so re-delivering identical content is a no-op
     *  (v215's generatedAtMs-only guard was defeated by
     *  the wire's fresh stamps and churned on every
     *  delivery). */
    fun applyRemoteSnapshot(context: Context,
                            snap: ContributionSnapshot):
            Boolean {
        if (snap.originDevice == ownOrigin(context))
            return false
        synchronized(lock) {
            val sp = prefs(context)
            val key = REMOTE_PREFIX + snap.originDevice
            val existing = sp.getString(key, null)
                ?.let { parseContributionSnapshot(it) }
            if (!remoteSnapshotReplaces(existing, snap))
                return false
            sp.edit().putString(key,
                ConceptMerge.encodeSnapshot(snap)).apply()
            return true
        }
    }

    /** v216 (§15 time-scoped epoch application): apply
     *  a wipe epoch to the LEARNED store only, scoped
     *  to [epochAtMs] — the core ledger drops weights
     *  stamped at or before the epoch and keeps
     *  everything learned after it; remote snapshots
     *  are scoped the same way per origin (a snapshot
     *  left empty by the scoping is removed). The
     *  aggregate scoreboard carries no timestamps, so
     *  per §15 rule 2 it is treated as post-epoch and
     *  kept. */
    fun applyLearnedEpoch(context: Context,
                          epochAtMs: Long) {
        synchronized(lock) {
            ledgerLocked(context).applyWipeEpoch(epochAtMs)
            persistLocked(context)
            val sp = prefs(context)
            val e = sp.edit()
            for (key in sp.all.keys) {
                if (!key.startsWith(REMOTE_PREFIX)) continue
                val snap = sp.getString(key, null)
                    ?.let { parseContributionSnapshot(it) }
                    ?: continue
                val restored =
                    restoreLedgerFromSnapshot(snap)
                restored.applyWipeEpoch(epochAtMs)
                val scoped = restored.snapshot(
                    ContributionBrain.PERSONAL,
                    snap.generatedAtMs)
                if (scoped.positive.isEmpty() &&
                    scoped.negative.isEmpty() &&
                    scoped.dontSuggest.isEmpty() &&
                    scoped.notNowUntil.isEmpty())
                    e.remove(key)
                else e.putString(key,
                    ConceptMerge.encodeSnapshot(scoped))
            }
            e.apply()
        }
    }

    /** v216 (Undo, §15 rule 10): restore a surviving
     *  copy of THIS app's own pre-wipe snapshot (its
     *  concept-weights fields, served back by a sibling
     *  that still holds them). The copy is re-based to
     *  now over the epoch floor and merged with
     *  whatever was learned after the epoch, so
     *  post-epoch learning survives the undo. Returns
     *  false when the copy carries nothing restorable. */
    fun restoreUndoneCopy(context: Context,
                          fields: Map<String, String>,
                          generatedAtMs: Long,
                          epochAtMs: Long): Boolean {
        synchronized(lock) {
            val origin = ownOrigin(context)
            val snap = snapshotFromConceptFields(origin,
                fields, generatedAtMs, knownConceptIds())
            if (snap.positive.isEmpty() &&
                snap.negative.isEmpty() &&
                snap.dontSuggest.isEmpty() &&
                snap.notNowUntil.isEmpty()) return false
            val now = System.currentTimeMillis()
            val rebased = rebasedSnapshot(snap, now,
                epochAtMs)
            val current = ledgerLocked(context).snapshot(
                ContributionBrain.PERSONAL, now)
            val merged = ConceptMerge.merge(
                ContributionBrain.PERSONAL,
                listOf(current, rebased), now)
            val mergedSnap = ContributionSnapshot(
                originDevice = origin,
                brain = ContributionBrain.PERSONAL,
                generatedAtMs = now,
                positive = merged.positive,
                negative = merged.negative,
                passiveOnly = merged.passiveOnly,
                dontSuggest = merged.dontSuggest,
                notNowUntil = merged.notNowUntil,
                learnedWipeEpochAt = maxOf(
                    current.learnedWipeEpochAt, epochAtMs))
            ledger = restoreLedgerFromSnapshot(mergedSnap)
            persistLocked(context)
            return true
        }
    }

    /** v217 (S1): the RAW stored remote snapshot
     *  texts — no parsing. Parsing is the expensive
     *  half and belongs to [MergedProfileCache],
     *  which runs it only when these texts (or the
     *  own snapshot's content) actually change. */
    private fun remoteSnapshotTextsLocked(
            context: Context): List<String> {
        val sp = prefs(context)
        return sp.all.keys
            .filter { it.startsWith(REMOTE_PREFIX) }
            .mapNotNull { key -> sp.getString(key, null) }
    }

    /** v217 (S1): the once-per-content merged
     *  profile cache — see MergedProfileCache. */
    private val profileCache = MergedProfileCache()

    /** The fleet-merged concept profile: own snapshot
     *  + every remote origin's newest, merged by the
     *  core at a common clock. This is what the
     *  Launcher CONSUMES (§6 row) — including the
     *  Browser's concept-weights.
     *  v217 (S1): the parse + merge run ONCE per
     *  content state (the cache's fingerprint), not
     *  per read — the predictive path reads this per
     *  keystroke, and v215/v216 re-parsed every
     *  stored snapshot and re-merged on every one. */
    fun mergedProfile(context: Context,
                      nowMs: Long =
                          System.currentTimeMillis()):
            MergedConceptProfile = synchronized(lock) {
        val own = ledgerLocked(context).snapshot(
            ContributionBrain.PERSONAL, nowMs)
        profileCache.merged(own,
            remoteSnapshotTextsLocked(context),
            BookSyncStore(context).feedbackUpdates,
            nowMs)
    }

    /** v233 (0.16.0 adoption): the parsed snapshot
     *  list the merged profile merges (own + every
     *  remote origin's newest) — the cache's own
     *  parse, exposed so the search gate's unified
     *  fold reads the SAME snapshots instead of
     *  re-parsing behind the cache. */
    fun profileSnapshots(context: Context,
                          nowMs: Long =
                              System.currentTimeMillis()):
            List<ContributionSnapshot> =
        synchronized(lock) {
            val own = ledgerLocked(context).snapshot(
                ContributionBrain.PERSONAL, nowMs)
            profileCache.snapshots(own,
                remoteSnapshotTextsLocked(context))
        }

    /** Merged concept weights as a plain map (positive
     *  effective weights only) — the shape Discover's
     *  topic weights and the ranking bridge consume. */
    fun mergedWeights(context: Context,
                      nowMs: Long =
                          System.currentTimeMillis()):
            Map<String, Double> {
        val profile = mergedProfile(context, nowMs)
        val out = mutableMapOf<String, Double>()
        for (id in profile.positive.keys) {
            val w = profile.effectiveWeight(id, nowMs)
            if (w > 0.0) out[id] = w
        }
        return out
    }

    /** Fleet boost for one app: the summed merged
     *  weight of the app's concepts, on the merged
     *  profile's own scale. Used as a usage-score
     *  bridge into the existing ranker (For now /
     *  Continue / search) — see IntentStore.rankApps. */
    fun fleetBoost(context: Context, app: AppEntry,
                   weights: Map<String, Double>): Double {
        var sum = 0.0
        for (id in conceptsForApp(app.packageName,
            app.label, app.category))
            sum += weights[id] ?: 0.0
        return sum
    }

    // ---- §7 scoreboard (predictive search) ----
    // Aggregate counts only, on-device, never synced
    // or exported — the §7 measurement rule.

    fun scoreboard(context: Context):
            Triple<Long, Long, Long> {
        val sp = prefs(context)
        return Triple(sp.getLong(SHOWN_KEY, 0L),
            sp.getLong(ACCEPTED_KEY, 0L),
            sp.getLong(DISMISSED_KEY, 0L))
    }

    fun addScoreboard(context: Context, shown: Long,
                      accepted: Long, dismissed: Long) {
        if (shown == 0L && accepted == 0L &&
            dismissed == 0L) return
        val sp = prefs(context)
        sp.edit()
            .putLong(SHOWN_KEY,
                sp.getLong(SHOWN_KEY, 0L) + shown)
            .putLong(ACCEPTED_KEY,
                sp.getLong(ACCEPTED_KEY, 0L) + accepted)
            .putLong(DISMISSED_KEY,
                sp.getLong(DISMISSED_KEY, 0L) + dismissed)
            .apply()
    }

    /** Wipe L1 (forget learning): the own ledger is
     *  replaced by an empty one carrying the new wipe
     *  epoch (so pre-wipe snapshots arriving later are
     *  stale-guarded), remote snapshots and the
     *  scoreboard are cleared. Called from
     *  IntentStore.reset, which the wipe flow and the
     *  Reset Intent Engine button both reach. */
    fun forgetAll(context: Context) {
        synchronized(lock) {
            val now = System.currentTimeMillis()
            val fresh = ContributionLedger(
                ownOrigin(context))
            fresh.applyWipeEpoch(now)
            ledger = fresh
            val sp = prefs(context)
            val e = sp.edit()
            for (key in sp.all.keys)
                if (key.startsWith(REMOTE_PREFIX))
                    e.remove(key)
            e.remove(SHOWN_KEY).remove(ACCEPTED_KEY)
                .remove(DISMISSED_KEY)
            e.apply()
            persistLocked(context)
        }
    }
}
