package com.walhsys.foldduo

import android.content.Context
import android.content.res.Configuration
import java.util.Calendar
import java.util.concurrent.Executors

/**
 * Android storage/context adapter for [IntentEngineCore].
 *
 * The learned profile is one bounded SharedPreferences
 * string on this phone. It is excluded from settings
 * export/import and Android backup. No account, endpoint,
 * telemetry or cross-device sync is involved in v132.
 */
object IntentStore {
    const val PROFILE_KEY = "intentProfileV132"
    const val ENABLED_KEY = "intentEngineEnabled"
    const val PAUSED_UNTIL_KEY = "intentPausedUntil"
    const val SHOW_REASONS_KEY = "intentShowReasons"
    const val SENSITIVITY_KEY = "intentSensitivity"
    const val CAPSULE_KEY = "intentCapsuleEnabled"

    private val lock = Any()
    private var cached: IntentProfile? = null
    @Volatile private var generation = 0L
    private var boostsCacheKey: String? = null
    private var boostsCache: Map<String, Int> = emptyMap()
    private val writer = Executors.newSingleThreadExecutor { r ->
        Thread(r, "book-intent").apply { isDaemon = true }
    }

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
        return IntentContext(
            surface = surface(context),
            timeBucket = IntentTimeBucket.forHour(
                cal.get(Calendar.HOUR_OF_DAY)),
            weekend = day == Calendar.SATURDAY ||
                day == Calendar.SUNDAY,
            nowMs = nowMs)
    }

    private fun loadLocked(context: Context): IntentProfile {
        cached?.let { return it }
        val profile = IntentEngineCore.decode(
            prefs(context).getString(PROFILE_KEY, null))
        cached = profile
        return profile
    }

    private fun saveLocked(context: Context,
                           profile: IntentProfile) {
        prefs(context).edit()
            .putString(PROFILE_KEY, IntentEngineCore.encode(profile))
            .apply()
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
                    saveLocked(appContext, profile)
                }
            } catch (e: Exception) {
                // Learning must never break launching.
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
        val candidates = byPackage.values.mapNotNull { group ->
            val app = group.firstOrNull() ?: return@mapNotNull null
            IntentCandidate(
                packageName = app.packageName,
                label = app.label,
                category = app.category,
                usageScore = usageScores[app.packageName] ?: 0.0,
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

    /** Packages the user told us not to suggest (global or
     *  on this surface right now). Filler/recents paths must
     *  honour this too, not just ranked paths. */
    fun suppressedPackages(context: Context): Set<String> {
        val now = System.currentTimeMillis()
        val surfaceKey = surface(context).key
        return synchronized(lock) {
            val profile = loadLocked(context)
            profile.dontSuggest.toSet() + profile.notNowUntil
                .filter { (k, until) ->
                    until > now &&
                        k.substringBeforeLast('|') == surfaceKey }
                .keys.map { it.substringAfterLast('|') }
        }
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
        synchronized(lock) {
            val profile = loadLocked(context)
            IntentEngineCore.applyFeedback(profile, packageName,
                feedback, surface(context),
                System.currentTimeMillis())
            saveLocked(context, profile)
        }
        SuggestionRefresh.tick++
    }

    fun reset(context: Context) {
        // v146: describe-it choices are learned
        // data too — forget them with the profile.
        DescribeLearning.clear(context)
        synchronized(lock) {
            generation++
            // Seeded marker with an empty profile: reset
            // must forget, not reseed from old launch counts.
            cached = IntentProfile().apply {
                seededAtMs = System.currentTimeMillis() }
            saveLocked(context, cached!!)
            boostsCacheKey = null
        }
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

    fun reasonText(ranking: IntentRanking?,
                   apps: List<AppEntry>): String? {
        if (ranking == null) return null
        return when (ranking.reason) {
            IntentReason.TRANSITION -> {
                val previous = apps.firstOrNull {
                    it.packageName == ranking.reasonArg }?.label
                if (previous == null) tr("Often used next")
                else tr("Usually after") + " " + previous
            }
            IntentReason.TIME -> tr(when (
                IntentTimeBucket.fromKey(ranking.reasonArg)) {
                IntentTimeBucket.MORNING ->
                    "Often used in the morning"
                IntentTimeBucket.AFTERNOON ->
                    "Often used in the afternoon"
                IntentTimeBucket.EVENING ->
                    "Often used in the evening"
                IntentTimeBucket.NIGHT ->
                    "Often used at night"
            })
            IntentReason.SURFACE -> tr("Often used on this screen")
            IntentReason.RECENT -> tr("Used recently")
            IntentReason.FREQUENT -> tr("One of your frequent apps")
            IntentReason.CATEGORY ->
                tr("Matches what you use here")
            IntentReason.USAGE -> tr("Used a lot recently")
            IntentReason.NEW -> tr("Still learning your habits")
        }
    }
}
