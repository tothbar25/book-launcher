package com.walhsys.foldduo

import android.content.Context
import android.content.res.Configuration
import com.walhsys.bookcore.sync.FeedbackSubjectKind
import com.walhsys.bookcore.sync.suppressedSubjects
import java.util.Calendar
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Android storage/context adapter for [IntentEngineCore].
 *
 * The learned profile is one bounded SharedPreferences
 * string on this phone. It is excluded from settings
 * export/import and Android backup. No account, endpoint,
 * telemetry or cross-device sync is involved in v132.
 */

/** v216 (§15 rule 2, pure): scope a learned profile to
 *  what was learned AFTER [epochAtMs]. Every
 *  DecayedWeight row stamped at or before the epoch is
 *  dropped; launch counts are scoped by their package's
 *  lastLaunchAt (their only timestamp proxy — a package
 *  with no surviving post-epoch trace loses its counts,
 *  and signalCount is re-derived from what survives);
 *  notNowUntil and dontSuggest carry no creation stamp,
 *  so per rule 2 they are treated as post-epoch and
 *  kept. Mutates and returns [p]. */
fun profileScopedToAfter(p: IntentProfile,
                         epochAtMs: Long): IntentProfile {
    fun scope(m: MutableMap<String, DecayedWeight>) {
        m.entries.removeAll {
            it.value.updatedAtMs <= epochAtMs }
    }
    scope(p.globalApps); scope(p.surfaceApps)
    scope(p.timeApps); scope(p.dayApps)
    scope(p.transitions); scope(p.globalCategories)
    scope(p.surfaceCategories); scope(p.negativeApps)
    scope(p.contextNegativeApps)
    p.lastLaunchAt.entries.removeAll {
        it.value <= epochAtMs }
    p.counts.entries.removeAll { (key, _) ->
        val pkg = key.substringAfterLast('|')
        pkg.isNotEmpty() && pkg !in p.lastLaunchAt &&
            pkg !in p.globalApps
    }
    p.signalCount = p.counts.values.sum().toLong()
    if (p.lastPackageAtMs <= epochAtMs) {
        p.lastPackage = null
        p.lastPackageAtMs = 0L
    }
    return p
}

object IntentStore {
    const val PROFILE_KEY = "intentProfileV132"
    const val ENABLED_KEY = "intentEngineEnabled"
    const val PAUSED_UNTIL_KEY = "intentPausedUntil"
    const val SHOW_REASONS_KEY = "intentShowReasons"
    const val SENSITIVITY_KEY = "intentSensitivity"
    const val CAPSULE_KEY = "intentCapsuleEnabled"

    private val lock = Any()
    private var cached: IntentProfile? = null
    // v192 (Step 2c): Intent-derived Discover topic weights,
    // refreshed on every rankApps pass (which already holds
    // the profile + the app list). Discover reads this cache
    // only — it never touches the profile itself.
    @Volatile private var topicWeightsCache: Map<String, Double> =
        emptyMap()
    @Volatile private var generation = 0L
    private var boostsCacheKey: String? = null
    private var boostsCache: Map<String, Int> = emptyMap()
    private val writer = Executors.newSingleThreadScheduledExecutor { r ->
        Thread(r, "book-intent").apply { isDaemon = true }
    }
    // v194 (Step 2e, audit E-E1): batched profile
    // writes. The launch path used to encode the
    // WHOLE profile (up to 180 KB) and write it on
    // every single launch. Now launches only mark
    // the profile dirty: the writer flushes at most
    // once per PROFILE_BATCH_WINDOW_MS (plus one
    // scheduled flush so an idle process still
    // persists), and explicit user actions
    // (feedback, ignore, reset, the one-time seed)
    // still write immediately — user intent is
    // never batched. HONEST LIMIT: if the process
    // is killed hard inside a batch window, the
    // signals from that window (<= 30 s of launches)
    // can be lost; everything older is on disk.
    const val PROFILE_BATCH_WINDOW_MS = 30_000L
    @Volatile private var profileDirty = false
    @Volatile private var lastFlushMs = 0L
    @Volatile private var flushScheduled = false
    // v194: the learned day-start shift (hours),
    // refreshed whenever the profile is loaded;
    // contextNow reads it lock-free. 0 = fixed
    // buckets (cold start / not enough data yet).
    @Volatile private var learnedShift = 0

    private fun prefs(context: Context) =
        context.getSharedPreferences("foldduo", Context.MODE_PRIVATE)

    fun learningConsented(context: Context): Boolean {
        val sp = prefs(context)
        if (sp.getBoolean("setupWizardForce", false)) return false
        if (sp.getBoolean("setupWizardDone", false)) return true
        // Existing installs are marked done by Prefs; a
        // genuinely fresh install must see the wizard
        // disclosure before outside-launcher learning.
        return try {
            val pi = context.packageManager
                .getPackageInfo(context.packageName, 0)
            pi.firstInstallTime != pi.lastUpdateTime
        } catch (e: Exception) { false }
    }

    fun enabled(context: Context): Boolean =
        prefs(context).getBoolean(ENABLED_KEY, true)

    fun paused(context: Context, nowMs: Long =
        System.currentTimeMillis()): Boolean =
        prefs(context).getLong(PAUSED_UNTIL_KEY, 0L) > nowMs

    fun active(context: Context): Boolean =
        enabled(context) && !paused(context) &&
            learningConsented(context)

    fun sensitivity(context: Context): IntentSensitivity =
        IntentSensitivity.fromKey(
            prefs(context).getString(SENSITIVITY_KEY, "balanced"))

    fun showReasons(context: Context): Boolean =
        prefs(context).getBoolean(SHOW_REASONS_KEY, true)

    fun surface(context: Context): IntentSurface {
        val config = context.resources.configuration
        val inner = config.smallestScreenWidthDp >= 600
        val landscape = config.orientation ==
            Configuration.ORIENTATION_LANDSCAPE
        return when {
            inner && landscape ->
                if (prefs(context).getBoolean("bookMode", true))
                    IntentSurface.INNER_BOOK
                else IntentSurface.INNER_FULL
            inner -> IntentSurface.INNER_PORTRAIT
            DeviceForm.isGenuineFoldable(context) ->
                IntentSurface.COVER
            else -> IntentSurface.SLAB
        }
    }

    fun contextNow(context: Context,
                   nowMs: Long = System.currentTimeMillis()):
            IntentContext {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs }
        val day = cal.get(Calendar.DAY_OF_WEEK)
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return IntentContext(
            surface = surface(context),
            // v194: bucket assignment goes through
            // the learned day-start shift. With no
            // learned shift (0) this is exactly the
            // pre-v194 fixed mapping.
            timeBucket = IntentTimeBucket.forHourShifted(
                hour, learnedShift),
            weekend = day == Calendar.SATURDAY ||
                day == Calendar.SUNDAY,
            nowMs = nowMs,
            hourOfDay = hour)
    }

    /** v194: the user's current day-start hour
     *  (learned shift applied to the fixed 05:00),
     *  for the morning-briefing window. Loads the
     *  profile first so the shift is fresh. */
    fun dayStartHour(context: Context): Int {
        synchronized(lock) { loadLocked(context) }
        return ((5 + learnedShift) % 24 + 24) % 24
    }

    private fun loadLocked(context: Context): IntentProfile {
        cached?.let { return it }
        val profile = IntentEngineCore.decode(
            prefs(context).getString(PROFILE_KEY, null))
        cached = profile
        learnedShift = IntentEngineCore.dayStartShift(profile)
        return profile
    }

    /** Immediate write (explicit user actions, the
     *  one-time seed, reset). Clears the batch state:
     *  after this call nothing is owed to disk. */
    private fun saveLocked(context: Context,
                           profile: IntentProfile) {
        prefs(context).edit()
            .putString(PROFILE_KEY, IntentEngineCore.encode(profile))
            .apply()
        profileDirty = false
        lastFlushMs = System.currentTimeMillis()
        learnedShift = IntentEngineCore.dayStartShift(profile)
    }

    /** v194: the launch path's write — mark dirty
     *  and flush only when the batch window has
     *  elapsed; otherwise arm ONE scheduled flush
     *  on the writer thread so persistence does not
     *  depend on another launch happening. Must be
     *  called under [lock], on the writer thread
     *  (the scheduled flush re-enters safely). */
    private fun markDirtyLocked(context: Context,
                                profile: IntentProfile) {
        profileDirty = true
        learnedShift = IntentEngineCore.dayStartShift(profile)
        val now = System.currentTimeMillis()
        if (IntentEngineCore.profileFlushDue(profileDirty,
                now, lastFlushMs, PROFILE_BATCH_WINDOW_MS)) {
            saveLocked(context, profile)
            return
        }
        if (!flushScheduled) {
            flushScheduled = true
            val delay = PROFILE_BATCH_WINDOW_MS -
                (now - lastFlushMs)
            try {
                writer.schedule({
                    synchronized(lock) {
                        flushScheduled = false
                        val current = cached
                        if (profileDirty && current != null)
                            saveLocked(context, current)
                    }
                }, maxOf(1L, delay), TimeUnit.MILLISECONDS)
            } catch (e: Exception) {
                flushScheduled = false
            }
        }
    }

    private fun seedLocked(context: Context,
                           profile: IntentProfile,
                           nowMs: Long) {
        if (!active(context) || profile.seededAtMs > 0L ||
            !profile.isEmpty()) return
        IntentEngineCore.seed(profile,
            RecentApps.counts(context, "launchCounts"),
            RecentApps.counts(context, "launchHours"), nowMs)
        if (profile.seededAtMs > 0L) saveLocked(context, profile)
    }

    /** Record a launch without blocking the tap path. */
    fun recordLaunch(context: Context, app: AppEntry) {
        val appContext = context.applicationContext
        if (!active(appContext)) return
        val intentContext = contextNow(appContext)
        val gen = generation
        writer.execute {
            try {
                // Recheck: a launch queued before pause/off/
                // reset must not resurrect learning after it.
                if (gen != generation || !active(appContext)) return@execute
                synchronized(lock) {
                    val profile = loadLocked(appContext)
                    seedLocked(appContext, profile,
                        intentContext.nowMs)
                    IntentEngineCore.recordLaunch(profile,
                        app.packageName, app.category,
                        intentContext)
                    // v194: batched — no full encode
                    // per launch any more (audit E-E1).
                    markDirtyLocked(appContext, profile)
                }
                // v215 (§6 publishing): the launch also
                // folds the app's concepts into the
                // shared Contributions ledger at
                // PASSIVE — folded into decayed
                // aggregate weights, never stored as
                // an event. Same gates as the profile
                // path above (active + generation).
                if (gen == generation)
                    LearningStore.foldLaunch(appContext,
                        app, sensitivity(appContext))
            } catch (e: Throwable) {
                // Learning must never break launching —
                // v216: Throwable, not just Exception, so
                // an Error in the learning path cannot
                // kill the process (trace candidate 4).
            }
        }
    }

    fun rankApps(context: Context, apps: List<AppEntry>,
                 excludedPackages: Set<String> = emptySet(),
                 limit: Int = Int.MAX_VALUE,
                 usageScores: Map<String, Double> = emptyMap()):
            List<Pair<AppEntry, IntentRanking>> {
        if (apps.isEmpty() || limit <= 0) return emptyList()
        val now = System.currentTimeMillis()
        val intentContext = contextNow(context, now)
        val recency = RecentApps.localPackages
            .withIndex().associate { it.value to it.index }
        val byPackage = apps.groupBy { it.packageName }
        // v215 (§6 consumption): the fleet concept
        // profile (own + siblings', incl. the Browser's
        // concept-weights) enters ranking as a bounded
        // usage-score bridge — an app whose concepts
        // the fleet cares about ranks as if moderately
        // used (max, never additive, so real usage is
        // never double-counted and always wins). Empty
        // profile / engine off = the pre-v215 ranking,
        // byte-identical.
        val fleetWeights = if (active(context)) {
            // v216 hardening (trace candidate 4): the
            // fleet merge runs inside ranking, which the
            // Library composition calls — an Error here
            // must degrade to the local ranking, never
            // kill the process.
            try { LearningStore.mergedWeights(context, now) }
            catch (e: Throwable) { emptyMap() }
        } else emptyMap()
        val candidates = byPackage.values.mapNotNull { group ->
            val app = group.firstOrNull() ?: return@mapNotNull null
            val fleetUsage = if (fleetWeights.isEmpty())
                0.0 else minOf(30.0,
                    LearningStore.fleetBoost(context, app,
                        fleetWeights) * 3.0)
            IntentCandidate(
                packageName = app.packageName,
                label = app.label,
                category = app.category,
                usageScore = maxOf(
                    usageScores[app.packageName] ?: 0.0,
                    fleetUsage),
                recencyRank = recency[app.packageName]
                    ?: Int.MAX_VALUE)
        }
        val rankings = synchronized(lock) {
            val profile = loadLocked(context)
            seedLocked(context, profile, now)
            // Callers pass visible apps (hidden excluded), so
            // this list is NOT the installed set: pruning
            // against it would erase hidden apps' learning.
            // Bounded caps + decay handle stale entries.
            IntentEngineCore.prune(profile, now)
            // v192: refresh the Discover topic cache from the
            // same profile snapshot this ranking used.
            topicWeightsCache = IntentEngineCore.topicWeights(
                profile, candidates, now) {
                topicsForApp(it.packageName, it.label, it.category) }
            IntentEngineCore.rank(candidates, profile,
                intentContext, excludedPackages, limit,
                sensitivity(context))
        }
        return rankings.mapNotNull { ranking ->
            byPackage[ranking.packageName]?.firstOrNull()
                ?.let { it to ranking }
        }
    }

    /** Score boosts for search ordering. Profile-only:
     *  no usage-stats query on the keystroke path. */
    fun searchBoosts(context: Context,
                     apps: List<AppEntry>): Map<String, Int> {
        if (!active(context)) return RecentApps.counts(
            context, "launchCounts")
        // Cached per refresh tick + hour bucket + app set so
        // composition never re-ranks on the main thread.
        // v191 (audit H6): the app-set term is a hash of the
        // SORTED PACKAGE NAMES, not apps.size — an
        // install+uninstall swap at the same size used to
        // reuse stale boosts (new app got none, the removed
        // app's boost lingered).
        val key = SuggestionRefresh.tick.toString() + "|" +
            (System.currentTimeMillis() / 3600_000L) + "|" +
            apps.map { it.packageName }.sorted().hashCode() +
            "|" + sensitivity(context).key
        synchronized(lock) {
            if (boostsCacheKey == key) return boostsCache }
        val boosts = rankApps(context, apps, limit = apps.size)
            .associate { (app, ranking) ->
                app.packageName to
                    (ranking.score * 10.0).toInt()
                        .coerceIn(-500, 2000)
            }
        synchronized(lock) {
            boostsCacheKey = key; boostsCache = boosts }
        return boosts
    }

    /** v192 (Step 2c): the Intent Engine's learned topics
     *  for Discover ranking. Empty when the engine is off,
     *  paused, unconsented or has no profile yet — and an
     *  empty map leaves Discover's ordering exactly as it
     *  was before this build. On-device only, like
     *  everything in this store. */
    fun intentTopicWeights(context: Context): Map<String, Double> {
        if (!active(context)) return emptyMap()
        // v215 (§6 consumption): union the fleet
        // concept profile into Discover's topic weights
        // — merged concept weights translated to news
        // labels (newsWeightsFromConcepts, the shared
        // table), combined per label by MAX so a topic
        // either source carries strongly stays strong.
        // No fleet data = the local cache, unchanged.
        val fleet = newsWeightsFromConcepts(
            try { LearningStore.mergedWeights(context) }
            catch (e: Throwable) { emptyMap() })
        if (fleet.isEmpty()) return topicWeightsCache
        val out = topicWeightsCache.toMutableMap()
        for ((label, w) in fleet)
            if (w > (out[label] ?: 0.0)) out[label] = w
        return out
    }

    /** Packages the user told us not to suggest (global or
     *  on this surface right now). Filler/recents paths must
     *  honour this too, not just ranked paths. */
    fun suppressedPackages(context: Context): Set<String> {
        val now = System.currentTimeMillis()
        val surfaceKey = surface(context).key
        val local = synchronized(lock) {
            val profile = loadLocked(context)
            profile.dontSuggest.toSet() + profile.notNowUntil
                .filter { (k, until) ->
                    until > now &&
                        k.substringBeforeLast('|') == surfaceKey }
                .keys.map { it.substringAfterLast('|') }
        }
        // v231 (S2): the fleet fold's PACKAGE acts
        // gate here too, ahead of any learned weight
        // (the FeedbackCore precedence contract): a
        // don't-suggest, hide or in-window not-now
        // authored on ANY fleet app's surface
        // suppresses the package's suggestions here,
        // and only a newer explicit act lifts it.
        // The local per-surface not-now stays as the
        // finer local refinement the record contract
        // has no dimension for. A fold fault must
        // never take suggestions down with it — the
        // local gate stands alone then.
        val fold = try {
            suppressedSubjects(
                fleetFeedbackStateCached(
                    BookSyncStore(context)),
                FeedbackSubjectKind.PACKAGE, now)
        } catch (e: Throwable) { emptySet() }
        return local + fold
    }

    fun rankingFor(context: Context, app: AppEntry,
                   apps: List<AppEntry>): IntentRanking? =
        rankApps(context, apps.ifEmpty { listOf(app) },
            limit = apps.size.coerceAtLeast(1))
            .firstOrNull { it.first.packageName == app.packageName }
            ?.second

    fun feedback(context: Context, packageName: String,
                 feedback: IntentFeedback) {
        // Explicit feedback may be stored while paused/off
        // (it applies when re-enabled), but never before
        // the wizard disclosure has been consented to.
        if (!learningConsented(context)) return
        val now = System.currentTimeMillis()
        synchronized(lock) {
            val profile = loadLocked(context)
            IntentEngineCore.applyFeedback(profile, packageName,
                feedback, surface(context), now)
            saveLocked(context, profile)
        }
        // v231 (S1): the act also authors a FeedbackCore
        // record into the fleet publish path — until
        // this build the profile above was the only
        // copy, and the 28 Dec audit named it: the
        // fleet received at most a decayed weight,
        // never the user's act. Every dismissal path
        // pairs recordIgnore with feedback(NOT_NOW),
        // so the dismissal's record is authored here,
        // once, as NOT_NOW_UNTIL with the standing
        // seven-day window; recordIgnore's per-bucket
        // soft decay stays a local refinement (the
        // record contract has no surface/bucket
        // dimension). FORGET authors nothing — it
        // erases learned data, it is not a gate act
        // (feedbackActForIntentFeedback).
        feedbackActForIntentFeedback(feedback, now)
            ?.let { (action, until) ->
                authorFeedback(context,
                    FeedbackSubjectKind.PACKAGE,
                    packageName, action,
                    until = until, atMs = now)
            }
        SuggestionRefresh.tick++
    }

    /** v194 (Step 2e): a For now pick was dismissed
     *  or ignored. Records the SOFT per-context
     *  negative in the CURRENT time bucket only
     *  (IntentEngineCore.recordIgnore) — the app
     *  stops being suggested in this context while
     *  the signal is fresh, is merely demoted as it
     *  decays, and is never hard-banned. Written
     *  immediately, like all explicit feedback. */
    fun recordIgnore(context: Context, packageName: String) {
        if (!learningConsented(context)) return
        val intentContext = contextNow(context)
        synchronized(lock) {
            val profile = loadLocked(context)
            IntentEngineCore.recordIgnore(profile, packageName,
                intentContext.timeBucket, intentContext.nowMs)
            saveLocked(context, profile)
        }
        // v215 (§6 publishing): a dismissal also folds
        // a small NEGATIVE for the app's concepts in
        // the shared ledger, so the fleet profile
        // learns "not this" too. Label/category are
        // unknown on this path; the package-keyed half
        // of conceptsForApp still applies.
        LearningStore.foldDismissal(context,
            packageName, "", "", sensitivity(context))
        SuggestionRefresh.tick++
    }

    // ---- v194 morning briefing day state ----
    // Once-per-day bookkeeping for the briefing
    // card, keyed by the USER's day (the day that
    // started at the learned day-start hour), so a
    // shift worker's "morning" briefing belongs to
    // the day their shift started, not midnight's.
    private const val BRIEFING_SHOWN_KEY = "briefingShownDay"
    private const val BRIEFING_DISMISSED_KEY =
        "briefingDismissedDay"

    fun briefingShownDay(context: Context): String? =
        prefs(context).getString(BRIEFING_SHOWN_KEY, null)

    fun briefingDismissedDay(context: Context): String? =
        prefs(context).getString(BRIEFING_DISMISSED_KEY, null)

    fun markBriefingShown(context: Context, dayKey: String) {
        prefs(context).edit()
            .putString(BRIEFING_SHOWN_KEY, dayKey).apply()
    }

    fun markBriefingDismissed(context: Context,
                              dayKey: String) {
        prefs(context).edit()
            .putString(BRIEFING_DISMISSED_KEY, dayKey).apply()
    }

    fun reset(context: Context) {
        // v146: describe-it choices are learned
        // data too — forget them with the profile.
        DescribeLearning.clear(context)
        // v215: the shared concept ledger is learned
        // data too — wipe L1 forgets it (own ledger
        // epoch-stamped empty, remote snapshots and
        // the predictive scoreboard cleared).
        LearningStore.forgetAll(context)
        synchronized(lock) {
            generation++
            // Seeded marker with an empty profile: reset
            // must forget, not reseed from old launch counts.
            cached = IntentProfile().apply {
                seededAtMs = System.currentTimeMillis() }
            saveLocked(context, cached!!)
            boostsCacheKey = null
            topicWeightsCache = emptyMap()
        }
        SuggestionRefresh.tick++
    }

    /** v216 (§15 rule 2): time-scoped learned
     *  application of a RECEIVED wipe epoch — only
     *  rows learned at or before [epochAtMs] are
     *  forgotten; everything learned after the epoch
     *  survives. (The wholesale [reset] above remains
     *  the shape of the user's OWN wipe, confirmed at
     *  creation.) Describe-it choices carry no
     *  timestamps, so per rule 2 they are treated as
     *  post-epoch and kept. */
    fun applyLearnedEpoch(context: Context,
                          epochAtMs: Long) {
        synchronized(lock) {
            val p = loadLocked(context)
            profileScopedToAfter(p, epochAtMs)
            generation++
            cached = p
            saveLocked(context, p)
            boostsCacheKey = null
            topicWeightsCache = emptyMap()
        }
        LearningStore.applyLearnedEpoch(context, epochAtMs)
        SuggestionRefresh.tick++
    }

    data class Snapshot(
        val top: List<Pair<AppEntry, IntentRanking>>,
        val suppressed: List<AppEntry>,
        val signalCount: Long,
        val hasProfile: Boolean
    )

    fun snapshot(context: Context,
                 apps: List<AppEntry>): Snapshot {
        val visible = apps.distinctBy { it.packageName }
        val profileState = synchronized(lock) {
            val profile = loadLocked(context)
            seedLocked(context, profile, System.currentTimeMillis())
            Triple(profile.dontSuggest.toSet() +
                profile.notNowUntil.keys.map {
                    it.substringAfterLast('|') },
                profile.signalCount, !profile.isEmpty())
        }
        val suppressedPkgs = profileState.first
        return Snapshot(
            top = rankApps(context, visible, limit = 8),
            suppressed = visible.filter {
                it.packageName in suppressedPkgs },
            signalCount = profileState.second,
            hasProfile = profileState.third)
    }

    /** The plain-language line for one reason, no numbers. */
    private fun reasonPhrase(reason: IntentReason,
                             reasonArg: String?,
                             apps: List<AppEntry>): String? =
        when (reason) {
            IntentReason.TRANSITION -> {
                val previous = apps.firstOrNull {
                    it.packageName == reasonArg }?.label
                if (previous == null) tr("Often used next")
                else tr("Usually after") + " " + previous
            }
            IntentReason.TIME -> tr(when (
                IntentTimeBucket.fromKey(reasonArg)) {
                IntentTimeBucket.MORNING ->
                    "Often used in the morning"
                IntentTimeBucket.AFTERNOON ->
                    "Often used in the afternoon"
                IntentTimeBucket.EVENING ->
                    "Often used in the evening"
                IntentTimeBucket.NIGHT ->
                    "Often used at night"
            })
            IntentReason.DAY -> tr(if (reasonArg == "weekend")
                "Often used on weekends"
                else "Often used on weekdays")
            IntentReason.SURFACE -> tr("Often used on this screen")
            IntentReason.RECENT -> tr("Used recently")
            IntentReason.FREQUENT -> tr("One of your frequent apps")
            IntentReason.CATEGORY ->
                tr("Matches what you use here")
            IntentReason.USAGE -> tr("Used a lot recently")
            IntentReason.NEW -> tr("Still learning your habits")
        }

    /** v192 (audit W-S2): the magnitude behind a reason,
     *  rendered from the REAL learned counts in
     *  [IntentReasonFacts] — or null when the counts are too
     *  thin to state honestly. Counts are learned totals
     *  (since the profile began or was seeded), and the
     *  phrasing says exactly that: shares of the app's
     *  launches, never "of your last N". */
    private fun factPhrase(reason: IntentReason,
                           reasonArg: String?,
                           facts: IntentReasonFacts,
                           nowMs: Long): String? {
        // Templates use {n}/{t} tokens, replaced AFTER tr()
        // so translations can order the numbers naturally
        // (and no format-specifier escapes leak into keys).
        fun fill(template: String): String = template
            .replace("{n}", facts.count.toString())
            .replace("{t}", facts.total.toString())
        return when (reason) {
        IntentReason.FREQUENT ->
            if (facts.count >= 3) fill(tr("Opened {n} times"))
            else null
        IntentReason.TIME ->
            if (facts.total >= 4 && facts.count >= 2)
                fill(tr("{n} of {t} launches at this time"))
            else null
        IntentReason.DAY ->
            if (facts.total >= 4 && facts.count >= 2)
                fill(tr(if (reasonArg == "weekend")
                    "{n} of {t} launches on weekends"
                    else "{n} of {t} launches on weekdays"))
            else null
        IntentReason.SURFACE ->
            if (facts.total >= 4 && facts.count >= 2)
                fill(tr("{n} of {t} launches on this screen"))
            else null
        IntentReason.TRANSITION ->
            if (facts.count >= 2)
                facts.count.toString() + " " + tr("times so far")
            else null
        IntentReason.RECENT -> {
            val at = facts.lastLaunchAtMs
            when {
                at <= 0L -> null
                nowMs - at < 3600_000L ->
                    tr("Opened in the last hour")
                nowMs - at < 24 * 3600_000L ->
                    tr("Last opened {n} hours ago").replace(
                        "{n}", ((nowMs - at) / 3600_000L).toInt()
                            .coerceAtLeast(1).toString())
                else -> tr("Last opened {n} days ago").replace(
                    "{n}", ((nowMs - at) / (24 * 3600_000L)).toInt()
                        .coerceAtLeast(1).toString())
            }
        }
        else -> null
        }
    }

    /** v192: Why this? = primary reason + its magnitude +
     *  the next-strongest signal with its magnitude, e.g.
     *  "Often used in the morning · 12 of 23 launches at
     *  this time · also often used on weekdays · 9 of 23
     *  launches on weekdays". Every number comes
     *  from the learned counts; a signal with no honest
     *  numbers stays a plain line. */
    fun reasonText(ranking: IntentRanking?,
                   apps: List<AppEntry>): String? {
        if (ranking == null) return null
        val now = System.currentTimeMillis()
        val out = StringBuilder(
            reasonPhrase(ranking.reason, ranking.reasonArg,
                apps) ?: return null)
        factPhrase(ranking.reason, ranking.reasonArg,
            ranking.facts, now)?.let { out.append(" · ").append(it) }
        val secondary = ranking.secondaryReason
        if (secondary != null) {
            reasonPhrase(secondary, ranking.secondaryArg, apps)
                ?.let { phrase ->
                    out.append(" · ").append(tr("Also")).append(": ")
                        .append(phrase.replaceFirstChar {
                            it.lowercase() })
                    factPhrase(secondary, ranking.secondaryArg,
                        ranking.secondaryFacts, now)
                        ?.let { out.append(" · ").append(it) }
                }
        }
        return out.toString()
    }
}
