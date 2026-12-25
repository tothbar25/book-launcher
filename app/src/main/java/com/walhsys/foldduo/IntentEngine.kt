package com.walhsys.foldduo

import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

/**
 * v132 Intent Engine core.
 *
 * This is deliberately a small, inspectable, on-device
 * model rather than an opaque analytics SDK. It stores
 * only decayed aggregate weights: no search text,
 * notification text, calendar titles, precise location,
 * page content or raw event log. The same pure model is
 * intended to be reusable by the future browser and
 * WalhSys, where a shared user profile can sit above
 * separate device/surface habit layers. No sync exists
 * in Boo(k) yet and nothing here leaves the phone.
 */
enum class IntentSurface(val key: String) {
    SLAB("slab"),
    COVER("cover"),
    INNER_PORTRAIT("inner_portrait"),
    INNER_BOOK("inner_book"),
    INNER_FULL("inner_full"),
    LARGE("large");

    companion object {
        fun fromKey(key: String?): IntentSurface =
            entries.firstOrNull { it.key == key } ?: SLAB
    }
}

enum class IntentTimeBucket(val key: String) {
    NIGHT("night"), MORNING("morning"),
    AFTERNOON("afternoon"), EVENING("evening");

    companion object {
        fun forHour(hour: Int): IntentTimeBucket = when (hour) {
            in 5..11 -> MORNING
            in 12..16 -> AFTERNOON
            in 17..22 -> EVENING
            else -> NIGHT
        }
        /** v194 (Step 2e, audit W-S4/U4): the
         *  shift-aware assignment. [shift] is the
         *  learned day-start offset in hours
         *  (IntentEngineCore.dayStartShift): the
         *  fixed boundaries rotate by it, so a
         *  shift worker whose day starts at 17:00
         *  gets MORNING at 17:00. Shift 0 is
         *  byte-identical to forHour — the cold
         *  start and the no-data case. The bucket
         *  KEYS never change; only which bucket a
         *  clock hour maps to. CONTRACT for the
         *  Step 5 unification: bucket assignment
         *  is a per-app context concern computed
         *  from (hour, dayStartShift) with the
         *  constants in IntentEngineCore; the
         *  Browser's divergent fixed boundaries
         *  (12–17/18–23) must adopt this same
         *  function + constants when the cores
         *  unify, or the shared brain's timeApps
         *  keys will disagree across apps. */
        fun forHourShifted(hour: Int, shift: Int):
                IntentTimeBucket =
            forHour(((hour - shift) % 24 + 24) % 24)
        fun fromKey(key: String?): IntentTimeBucket =
            entries.firstOrNull { it.key == key } ?: MORNING
    }
}

enum class IntentSensitivity(val key: String, val contextWeight: Double,
                             val confidenceFloor: Double) {
    GENTLE("gentle", 0.62, 0.20),
    BALANCED("balanced", 1.0, 0.10),
    STRONG("strong", 1.38, 0.04);

    companion object {
        fun fromKey(key: String?): IntentSensitivity =
            entries.firstOrNull { it.key == key } ?: BALANCED
    }
}

enum class IntentReason {
    TRANSITION, TIME, SURFACE, RECENT, FREQUENT,
    CATEGORY, USAGE, NEW,
    // v192 (audit W-S1): the weekday/weekend signal
    // (dayApps) finally has its own reason code — it
    // used to contribute score with no way for
    // Why this? to ever name it.
    DAY
}

enum class IntentFeedback { NOT_NOW, DONT_SUGGEST, ALLOW_AGAIN, FORGET }

data class IntentContext(
    val surface: IntentSurface,
    val timeBucket: IntentTimeBucket,
    val weekend: Boolean,
    val previousPackage: String? = null,
    val nowMs: Long,
    // v194: the raw clock hour, so recordLaunch can
    // feed the shift-aware learner's per-hour
    // distribution (counts key "h|<hour>"). -1 =
    // unknown (older callers/tests): no hour signal
    // is recorded, buckets behave exactly as before.
    val hourOfDay: Int = -1
)

data class DecayedWeight(val value: Double, val updatedAtMs: Long) {
    fun at(nowMs: Long, halfLifeDays: Double): Double {
        if (!value.isFinite() || value <= 0.0) return 0.0
        val ageDays = max(0L, nowMs - updatedAtMs) / 86_400_000.0
        return value * exp(-0.6931471805599453 * ageDays / halfLifeDays)
    }
}

data class IntentProfile(
    val globalApps: MutableMap<String, DecayedWeight> = mutableMapOf(),
    val surfaceApps: MutableMap<String, DecayedWeight> = mutableMapOf(),
    val timeApps: MutableMap<String, DecayedWeight> = mutableMapOf(),
    val dayApps: MutableMap<String, DecayedWeight> = mutableMapOf(),
    val transitions: MutableMap<String, DecayedWeight> = mutableMapOf(),
    val globalCategories: MutableMap<String, DecayedWeight> = mutableMapOf(),
    val surfaceCategories: MutableMap<String, DecayedWeight> = mutableMapOf(),
    val negativeApps: MutableMap<String, DecayedWeight> = mutableMapOf(),
    // v194 (Step 2e, audit W-S6): SOFT per-context
    // negatives, keyed "<bucket>|<pkg>". Dismissing
    // or ignoring a For now pick in a time bucket
    // teaches THIS map only: the app is demoted —
    // and, while the signal is fresh, not suggested
    // at all — in that bucket, and unaffected in
    // every other bucket. It decays with the same
    // half-life as the positive time weights, and
    // it is NEVER a hard ban (dontSuggest is the
    // only hard ban, and only the user sets it).
    val contextNegativeApps: MutableMap<String, DecayedWeight> = mutableMapOf(),
    // v192 (audit W-S2): REAL launch counts beside the
    // decayed weights, keyed "g|<pkg>", "s|<surface>|<pkg>",
    // "t|<bucket>|<pkg>", "d|<weekday|weekend>|<pkg>",
    // "x|<prev>|<pkg>". Weights alone cannot support an
    // honest magnitude ("12 of your last 14 launches");
    // counts can. Counts never decay — they are lifetime
    // learned totals since the profile (or its seed), and
    // Why this? phrases them exactly that way.
    val counts: MutableMap<String, Int> = mutableMapOf(),
    val lastLaunchAt: MutableMap<String, Long> = mutableMapOf(),
    val notNowUntil: MutableMap<String, Long> = mutableMapOf(),
    val dontSuggest: MutableSet<String> = mutableSetOf(),
    var lastPackage: String? = null,
    var lastPackageAtMs: Long = 0L,
    var seededAtMs: Long = 0L,
    var signalCount: Long = 0L
) {
    fun isEmpty(): Boolean = globalApps.isEmpty() &&
        surfaceApps.isEmpty() && timeApps.isEmpty() &&
        transitions.isEmpty() && signalCount == 0L
}

data class IntentCandidate(
    val packageName: String,
    val label: String,
    val category: String,
    val usageScore: Double = 0.0,
    val recencyRank: Int = Int.MAX_VALUE,
    val seedScore: Double = 0.0
)

/** v192: the numbers behind a reason, straight from the
 *  learned counts — never estimated from weights.
 *  [count] is the launches matching the reason's context,
 *  [total] the app's total learned launches (0 = not a
 *  share-style fact, e.g. TRANSITION). */
data class IntentReasonFacts(
    val count: Int = 0,
    val total: Int = 0,
    val lastLaunchAtMs: Long = 0L
)

data class IntentRanking(
    val packageName: String,
    val score: Double,
    val confidence: Double,
    val reason: IntentReason,
    val reasonArg: String? = null,
    val evidence: Double = 0.0,
    // v192 (audit W-S2): magnitudes for the primary reason
    // plus the next-strongest contributing signal, so
    // Why this? can show the top signals with numbers
    // instead of one canned line.
    val facts: IntentReasonFacts = IntentReasonFacts(),
    val secondaryReason: IntentReason? = null,
    val secondaryArg: String? = null,
    val secondaryFacts: IntentReasonFacts = IntentReasonFacts()
)

object IntentEngineCore {
    const val PROFILE_FORMAT = 1
    const val MAX_PROFILE_CHARS = 180_000
    private const val GLOBAL_HALF_LIFE = 35.0
    private const val CONTEXT_HALF_LIFE = 18.0
    private const val TRANSITION_HALF_LIFE = 24.0
    private const val NEGATIVE_HALF_LIFE = 45.0
    // v194: soft per-context negatives (recordIgnore).
    const val IGNORE_BUMP = 1.6
    const val IGNORE_SUPPRESS_AT = 1.0
    private const val IGNORE_PENALTY = 16.0
    private const val TRANSITION_WINDOW_MS = 45L * 60_000L
    private const val NOT_NOW_MS = 7L * 24 * 3600_000L

    private fun key(vararg parts: String): String =
        parts.joinToString("|")

    private fun bump(map: MutableMap<String, DecayedWeight>,
                     key: String, amount: Double, nowMs: Long,
                     halfLifeDays: Double) {
        if (key.isBlank() || amount <= 0.0) return
        val current = map[key]?.at(nowMs, halfLifeDays) ?: 0.0
        // Diminishing returns: a very frequent app keeps
        // learning, but cannot drown every contextual
        // signal forever.
        val next = current + amount / (1.0 + current / 14.0)
        map[key] = DecayedWeight(next.coerceAtMost(40.0), nowMs)
    }

    private fun count(profile: IntentProfile, countKey: String) {
        profile.counts[countKey] =
            (profile.counts[countKey] ?: 0) + 1
    }

    fun recordLaunch(profile: IntentProfile, packageName: String,
                     category: String, context: IntentContext) {
        if (packageName.isBlank()) return
        val now = context.nowMs
        bump(profile.globalApps, packageName, 1.0, now,
            GLOBAL_HALF_LIFE)
        count(profile, "g|$packageName")
        bump(profile.surfaceApps,
            key(context.surface.key, packageName), 1.35, now,
            CONTEXT_HALF_LIFE)
        count(profile, "s|" + key(context.surface.key, packageName))
        bump(profile.timeApps,
            key(context.timeBucket.key, packageName), 0.9, now,
            CONTEXT_HALF_LIFE)
        count(profile, "t|" + key(context.timeBucket.key, packageName))
        // v194: per-hour launch distribution for the
        // shift-aware learner — an aggregate over ALL
        // apps (no package in the key), so it describes
        // the user's rhythm, never one app's habits.
        if (context.hourOfDay in 0..23)
            count(profile, "h|" + context.hourOfDay)
        bump(profile.dayApps,
            key(if (context.weekend) "weekend" else "weekday",
                packageName), 0.38, now, CONTEXT_HALF_LIFE)
        count(profile, "d|" + key(
            if (context.weekend) "weekend" else "weekday",
            packageName))
        if (category.isNotBlank()) {
            bump(profile.globalCategories, category, 0.22, now,
                GLOBAL_HALF_LIFE)
            bump(profile.surfaceCategories,
                key(context.surface.key, category), 0.30, now,
                CONTEXT_HALF_LIFE)
        }
        val previous = profile.lastPackage
        if (previous != null && previous != packageName &&
            now - profile.lastPackageAtMs in 1..TRANSITION_WINDOW_MS) {
            bump(profile.transitions, key(previous, packageName),
                1.25, now, TRANSITION_HALF_LIFE)
            count(profile, "x|" + key(previous, packageName))
        }
        profile.lastLaunchAt[packageName] = now
        profile.lastPackage = packageName
        profile.lastPackageAtMs = now
        profile.signalCount++
        prune(profile, now)
    }

    /** One-time aggregate seed from pre-v132 launch counts.
     *  Counts are capped/logged so an old favourite does
     *  not permanently outrank current context. */
    fun seed(profile: IntentProfile,
             launchCounts: Map<String, Int>,
             launchHours: Map<String, Int>, nowMs: Long) {
        if (profile.seededAtMs > 0L || !profile.isEmpty()) return
        for ((pkg, count) in launchCounts) {
            if (pkg.isBlank() || count <= 0) continue
            val weight = min(6.0, ln(count + 1.0) * 1.45)
            profile.globalApps[pkg] = DecayedWeight(weight, nowMs)
            // v192: seed counts are real system counts —
            // they seed the magnitude facts too.
            profile.counts["g|$pkg"] =
                (profile.counts["g|$pkg"] ?: 0) + count
        }
        for ((raw, count) in launchHours) {
            val at = raw.lastIndexOf('@')
            if (at <= 0 || count <= 0) continue
            val pkg = raw.substring(0, at)
            val hour = raw.substring(at + 1).toIntOrNull() ?: continue
            val bucket = IntentTimeBucket.forHour(hour)
            val k = key(bucket.key, pkg)
            val add = min(3.5, ln(count + 1.0) * 0.9)
            val current = profile.timeApps[k]?.value ?: 0.0
            profile.timeApps[k] = DecayedWeight(
                min(6.0, current + add), nowMs)
            val ck = "t|$k"
            profile.counts[ck] = (profile.counts[ck] ?: 0) + count
            // v194: the seed's real per-hour system
            // counts also feed the rhythm learner, so
            // a long-time user's day-start can be
            // learned from day one instead of after
            // weeks of fresh launches.
            val hk = "h|$hour"
            profile.counts[hk] = (profile.counts[hk] ?: 0) + count
        }
        profile.seededAtMs = nowMs
        prune(profile, nowMs)
    }

    fun applyFeedback(profile: IntentProfile, packageName: String,
                      feedback: IntentFeedback,
                      surface: IntentSurface, nowMs: Long) {
        if (packageName.isBlank()) return
        when (feedback) {
            IntentFeedback.NOT_NOW -> {
                profile.notNowUntil[key(surface.key, packageName)] =
                    nowMs + NOT_NOW_MS
                bump(profile.negativeApps, packageName, 0.7, nowMs,
                    NEGATIVE_HALF_LIFE)
            }
            IntentFeedback.DONT_SUGGEST -> {
                profile.dontSuggest += packageName
                bump(profile.negativeApps, packageName, 2.0, nowMs,
                    NEGATIVE_HALF_LIFE)
            }
            IntentFeedback.ALLOW_AGAIN -> {
                profile.dontSuggest -= packageName
                profile.notNowUntil.keys.removeAll {
                    it.endsWith("|$packageName") }
                profile.negativeApps.remove(packageName)
            }
            IntentFeedback.FORGET -> forgetApp(profile, packageName)
        }
        prune(profile, nowMs)
    }

    /** v194 (Step 2e, audit W-S6): a For now pick was
     *  dismissed/ignored in [bucket]. Records the soft
     *  per-context negative ONLY (see
     *  IntentProfile.contextNegativeApps): no global
     *  negative, no notNowUntil, never dontSuggest.
     *  One dismissal weighs [IGNORE_BUMP]; while the
     *  decayed weight is at/above
     *  [IGNORE_SUPPRESS_AT] the app is not suggested
     *  in this bucket at all; below that it is merely
     *  demoted by the rank penalty. With the context
     *  half-life (18 days — the same decay as the
     *  positive time weights) a single dismissal
     *  suppresses for ~12 days, then fades. */
    fun recordIgnore(profile: IntentProfile, packageName: String,
                     bucket: IntentTimeBucket, nowMs: Long) {
        if (packageName.isBlank()) return
        bump(profile.contextNegativeApps,
            key(bucket.key, packageName), IGNORE_BUMP, nowMs,
            CONTEXT_HALF_LIFE)
        prune(profile, nowMs)
    }

    // ---- v194 shift-aware time model (audit W-S4/U4) ----

    /** Launches needed before ANY learned shift is
     *  trusted, and before it is trusted fully. The
     *  applied shift blends linearly between the two:
     *  shift = round(targetShift x confidence). */
    const val LEARN_MIN_TOTAL = 40
    const val LEARN_FULL_TOTAL = 160

    /** Per-hour launch totals from the profile's
     *  aggregate "h|<hour>" counts (recordLaunch +
     *  seed). Index = clock hour 0..23. */
    fun hourTotals(profile: IntentProfile): IntArray {
        val out = IntArray(24)
        for ((k, v) in profile.counts) {
            if (!k.startsWith("h|")) continue
            val hour = k.substring(2).toIntOrNull() ?: continue
            if (hour in 0..23) out[hour] += v
        }
        return out
    }

    /** The learned day-start hour, or null when the
     *  rhythm is not learnable yet: fewer than
     *  [LEARN_MIN_TOTAL] counted launches, or no
     *  quiet stretch of >= 3 hours (a user active
     *  around the clock has no day-start to learn —
     *  the fixed buckets stay). The day-start is
     *  the first hour after the LONGEST quiet
     *  stretch, where quiet = no more than half
     *  the average hourly count (floor 1, so a
     *  very light user still has quiet hours).
     *  Ties: longer stretch,
     *  then the candidate whose start hour has the
     *  most launches (real wake evidence), then
     *  the smallest hour — deterministic. */
    fun learnedDayStartHour(totals: IntArray): Int? {
        if (totals.size != 24) return null
        val total = totals.sum()
        if (total < LEARN_MIN_TOTAL) return null
        val quietAt = max(1.0, total / 24.0 * 0.5)
        fun quiet(h: Int) = totals[h] <= quietAt
        var bestLen = 0
        var bestStart = -1
        for (s in 0..23) {
            if (!quiet(s) || quiet((s + 23) % 24)) continue
            var len = 0
            while (len < 24 && quiet((s + len) % 24)) len++
            if (len < 3 || len >= 24) continue
            val start = (s + len) % 24
            val better = len > bestLen ||
                (len == bestLen && (bestStart < 0 ||
                    totals[start] > totals[bestStart] ||
                    (totals[start] == totals[bestStart] &&
                        start < bestStart)))
            if (better) { bestLen = len; bestStart = start }
        }
        return if (bestStart >= 0) bestStart else null
    }

    /** The day-start shift to APPLY right now, in
     *  -12..+12 hours: 0 until [LEARN_MIN_TOTAL]
     *  counted launches, then blended toward the
     *  learned target as data grows, fully applied
     *  at [LEARN_FULL_TOTAL]. The target is the
     *  circular distance from the fixed 05:00
     *  day-start to the learned one. */
    fun dayStartShift(profile: IntentProfile): Int {
        val totals = hourTotals(profile)
        val learned = learnedDayStartHour(totals) ?: return 0
        val total = totals.sum()
        val confidence = ((total - LEARN_MIN_TOTAL).toDouble() /
            (LEARN_FULL_TOTAL - LEARN_MIN_TOTAL))
            .coerceIn(0.0, 1.0)
        var target = learned - 5
        while (target > 12) target -= 24
        while (target < -12) target += 24
        return kotlin.math.round(target * confidence).toInt()
    }

    /** v194 (Step 2e, audit E-E1): the batched-write
     *  decision for IntentStore — a dirty profile is
     *  flushed once the batch window has elapsed
     *  since the last flush; inside the window the
     *  caller schedules one delayed flush instead of
     *  encoding on every launch. Pure. */
    fun profileFlushDue(dirty: Boolean, nowMs: Long,
                        lastFlushMs: Long,
                        windowMs: Long): Boolean =
        dirty && nowMs - lastFlushMs >= windowMs

    fun forgetApp(profile: IntentProfile, packageName: String) {
        profile.globalApps.remove(packageName)
        profile.negativeApps.remove(packageName)
        profile.lastLaunchAt.remove(packageName)
        profile.dontSuggest.remove(packageName)
        fun MutableMap<String, DecayedWeight>.removeApp() {
            keys.removeAll { it == packageName ||
                it.endsWith("|$packageName") ||
                it.startsWith("$packageName|") }
        }
        profile.surfaceApps.removeApp()
        profile.timeApps.removeApp()
        profile.dayApps.removeApp()
        profile.transitions.removeApp()
        // v194: forgetting an app forgets its soft
        // context negatives too.
        profile.contextNegativeApps.removeApp()
        // v192: forget the app's counts too (every count key
        // ends with the package, or is "x|<pkg>|<other>").
        profile.counts.keys.removeAll { it == "g|$packageName" ||
            it.endsWith("|$packageName") ||
            it.startsWith("x|$packageName|") }
        profile.notNowUntil.keys.removeAll {
            it.endsWith("|$packageName") }
        if (profile.lastPackage == packageName) {
            profile.lastPackage = null
            profile.lastPackageAtMs = 0L
        }
    }

    fun isSuppressed(profile: IntentProfile, packageName: String,
                     surface: IntentSurface, nowMs: Long): Boolean =
        packageName in profile.dontSuggest ||
            (profile.notNowUntil[key(surface.key, packageName)] ?: 0L) > nowMs

    fun rank(candidates: List<IntentCandidate>,
             profile: IntentProfile, context: IntentContext,
             excludedPackages: Set<String> = emptySet(),
             limit: Int = Int.MAX_VALUE,
             sensitivity: IntentSensitivity =
                 IntentSensitivity.BALANCED): List<IntentRanking> {
        if (limit <= 0) return emptyList()
        val now = context.nowMs
        val previous = context.previousPackage
            ?: profile.lastPackage?.takeIf {
                now - profile.lastPackageAtMs in 1..TRANSITION_WINDOW_MS }
        val seen = mutableSetOf<String>()
        // v194: the soft per-context negative for THIS
        // bucket. Zero for every profile that predates
        // v194 and for every app never dismissed in
        // this bucket — in both cases ranking is
        // byte-identical to v192.
        fun contextNegative(pkg: String): Double =
            profile.contextNegativeApps[
                key(context.timeBucket.key, pkg)]
                ?.at(now, CONTEXT_HALF_LIFE) ?: 0.0
        return candidates.asSequence()
            .filter { it.packageName.isNotBlank() &&
                it.packageName !in excludedPackages &&
                seen.add(it.packageName) &&
                !isSuppressed(profile, it.packageName,
                    context.surface, now) &&
                // A fresh dismissal in this bucket
                // removes the app from THIS bucket's
                // suggestions until the signal decays
                // below the threshold (~12 days for a
                // single dismissal). Other buckets
                // are untouched; it is never a ban.
                contextNegative(it.packageName) <
                    IGNORE_SUPPRESS_AT }
            .map { candidate ->
                val pkg = candidate.packageName
                val global = profile.globalApps[pkg]
                    ?.at(now, GLOBAL_HALF_LIFE) ?: 0.0
                val surface = profile.surfaceApps[
                    key(context.surface.key, pkg)]
                    ?.at(now, CONTEXT_HALF_LIFE) ?: 0.0
                val time = profile.timeApps[
                    key(context.timeBucket.key, pkg)]
                    ?.at(now, CONTEXT_HALF_LIFE) ?: 0.0
                val day = profile.dayApps[key(
                    if (context.weekend) "weekend" else "weekday", pkg)]
                    ?.at(now, CONTEXT_HALF_LIFE) ?: 0.0
                val transition = if (previous == null ||
                    previous == pkg) 0.0 else profile.transitions[
                    key(previous, pkg)]
                    ?.at(now, TRANSITION_HALF_LIFE) ?: 0.0
                val categoryGlobal = profile.globalCategories[
                    candidate.category]?.at(now, GLOBAL_HALF_LIFE) ?: 0.0
                val categorySurface = profile.surfaceCategories[
                    key(context.surface.key, candidate.category)]
                    ?.at(now, CONTEXT_HALF_LIFE) ?: 0.0
                val negative = profile.negativeApps[pkg]
                    ?.at(now, NEGATIVE_HALF_LIFE) ?: 0.0
                val lastLaunch = profile.lastLaunchAt[pkg] ?: 0L
                val recency = when {
                    lastLaunch <= 0L -> 0.0
                    now - lastLaunch < 3600_000L -> 7.0
                    now - lastLaunch < 6 * 3600_000L -> 4.5
                    now - lastLaunch < 24 * 3600_000L -> 2.5
                    now - lastLaunch < 7 * 24 * 3600_000L -> 1.0
                    else -> 0.0
                } + if (candidate.recencyRank in 0..11)
                    (12 - candidate.recencyRank) * 0.45 else 0.0
                val cw = sensitivity.contextWeight
                // v192 (audit W-S1): the weekday/weekend term
                // is a first-class part now (same value it
                // always added to the score — ln(day+1)*5*cw —
                // just no longer invisible), so it can WIN the
                // reason and Why this? can name it.
                val parts = listOf(
                    IntentReason.FREQUENT to ln(global + 1.0) * 17.0,
                    IntentReason.SURFACE to ln(surface + 1.0) * 27.0 * cw,
                    IntentReason.TIME to ln(time + 1.0) * 18.0 * cw,
                    IntentReason.DAY to ln(day + 1.0) * 5.0 * cw,
                    IntentReason.TRANSITION to
                        ln(transition + 1.0) * 34.0 * cw,
                    IntentReason.CATEGORY to
                        (ln(categoryGlobal + 1.0) * 3.0 +
                            ln(categorySurface + 1.0) * 6.0 * cw),
                    IntentReason.USAGE to
                        candidate.usageScore.coerceIn(0.0, 90.0) * 0.52,
                    IntentReason.RECENT to recency
                )
                val evidence = global + surface + time + day +
                    transition * 1.4 + categorySurface * 0.35
                val score = parts.sumOf { it.second } +
                    candidate.seedScore.coerceIn(0.0, 20.0) -
                    ln(negative + 1.0) * 22.0 -
                    // v194: below the suppression
                    // threshold the context negative
                    // still demotes (decayed dismissals
                    // fade through this term before
                    // they vanish). Zero when the app
                    // was never dismissed in this
                    // bucket — v192 scores unchanged.
                    ln(contextNegative(pkg) + 1.0) *
                        IGNORE_PENALTY * cw
                val confidence = (evidence / (evidence + 5.5))
                    .coerceIn(0.0, 1.0)
                // Honesty guards: a contextual reason whose
                // underlying evidence is negligible is demoted
                // to FREQUENT rather than overstated.
                fun resolve(part: Pair<IntentReason, Double>):
                        IntentReason = when {
                    part.first == IntentReason.TRANSITION &&
                        transition < 0.35 -> IntentReason.FREQUENT
                    part.first == IntentReason.TIME && time < 0.35 ->
                        IntentReason.FREQUENT
                    part.first == IntentReason.SURFACE &&
                        surface < 0.35 -> IntentReason.FREQUENT
                    part.first == IntentReason.DAY && day < 0.35 ->
                        IntentReason.FREQUENT
                    else -> part.first
                }
                fun argFor(r: IntentReason): String? = when (r) {
                    IntentReason.TRANSITION -> previous
                    IntentReason.TIME -> context.timeBucket.key
                    IntentReason.SURFACE -> context.surface.key
                    IntentReason.CATEGORY -> candidate.category
                    IntentReason.DAY ->
                        if (context.weekend) "weekend" else "weekday"
                    else -> null
                }
                val totalCount = profile.counts["g|$pkg"] ?: 0
                fun factsFor(r: IntentReason): IntentReasonFacts =
                    when (r) {
                        IntentReason.FREQUENT -> IntentReasonFacts(
                            totalCount, totalCount)
                        IntentReason.TIME -> IntentReasonFacts(
                            profile.counts["t|" + key(
                                context.timeBucket.key, pkg)] ?: 0,
                            totalCount)
                        IntentReason.DAY -> IntentReasonFacts(
                            profile.counts["d|" + key(
                                if (context.weekend) "weekend"
                                else "weekday", pkg)] ?: 0,
                            totalCount)
                        IntentReason.SURFACE -> IntentReasonFacts(
                            profile.counts["s|" + key(
                                context.surface.key, pkg)] ?: 0,
                            totalCount)
                        IntentReason.TRANSITION -> IntentReasonFacts(
                            if (previous == null) 0 else
                                profile.counts["x|" + key(
                                    previous, pkg)] ?: 0, 0)
                        IntentReason.RECENT -> IntentReasonFacts(
                            lastLaunchAtMs = lastLaunch)
                        else -> IntentReasonFacts()
                    }
                val best = parts.maxByOrNull { it.second }
                val reason = when {
                    best == null || best.second < 1.2 -> IntentReason.NEW
                    else -> resolve(best)
                }
                // v192 (audit W-S2): the next-strongest signal
                // rides along when it genuinely contributed —
                // at least 3 points and at least 45% of the
                // winner — so Why this? shows the top signals,
                // not a single canned line. Never for NEW.
                var secondary: IntentReason? = null
                if (reason != IntentReason.NEW && best != null) {
                    val runner = parts
                        .filter { it.first != best.first }
                        .maxByOrNull { it.second }
                    if (runner != null && runner.second >= 3.0 &&
                        runner.second >= 0.45 * best.second) {
                        val resolved = resolve(runner)
                        if (resolved != reason) secondary = resolved
                    }
                }
                // v192 (audit W-S1): the weekday/weekend part
                // is deliberately small (5x), so it can almost
                // never out-score FREQUENT — yet "you use this
                // on weekends" is a real, nameable pattern when
                // it is DISTINCTIVE: current day-type weight
                // >= 1.0, at least 3x the other day-type's, and
                // >= 60% of the app's counted launches on this
                // kind of day. A distinctive pattern takes the
                // secondary slot over a generic FREQUENT; a
                // TOTAL pattern (every counted launch on this
                // kind of day) takes it over any secondary —
                // it is a categorical fact about the app.
                if (reason != IntentReason.NEW &&
                    reason != IntentReason.DAY) {
                    val dayFacts = factsFor(IntentReason.DAY)
                    val otherDay = profile.dayApps[key(
                        if (context.weekend) "weekday" else "weekend",
                        pkg)]?.at(now, CONTEXT_HALF_LIFE) ?: 0.0
                    val distinctive = day >= 1.0 &&
                        dayFacts.count >= 3 && totalCount > 0 &&
                        dayFacts.count * 5 >= totalCount * 3 &&
                        (otherDay < 0.35 || day >= 3.0 * otherDay)
                    if (distinctive && (secondary == null ||
                            secondary == IntentReason.FREQUENT ||
                            dayFacts.count == totalCount))
                        secondary = IntentReason.DAY
                }
                IntentRanking(pkg, score, confidence, reason,
                    reasonArg = argFor(reason),
                    evidence = evidence,
                    facts = factsFor(reason),
                    secondaryReason = secondary,
                    secondaryArg = secondary?.let { argFor(it) },
                    secondaryFacts = secondary?.let {
                        factsFor(it) } ?: IntentReasonFacts())
            }
            .sortedWith(compareByDescending<IntentRanking> { it.score }
                .thenByDescending { it.confidence }
                .thenBy { it.packageName })
            .take(limit)
            .toList()
    }

    fun prune(profile: IntentProfile, nowMs: Long,
              installedPackages: Set<String>? = null) {
        fun pruneMap(map: MutableMap<String, DecayedWeight>,
                     halfLife: Double, cap: Int) {
            val kept = map.entries.asSequence()
                .map { it.key to it.value.at(nowMs, halfLife) }
                .filter { it.second >= 0.035 }
                .filter { (k, _) ->
                    installedPackages == null ||
                        packageFromKey(k) in installedPackages ||
                        k in Categories.all
                }
                .sortedByDescending { it.second }
                .take(cap)
                .map { it.first }
                .toSet()
            map.keys.retainAll(kept)
        }
        pruneMap(profile.globalApps, GLOBAL_HALF_LIFE, 180)
        pruneMap(profile.surfaceApps, CONTEXT_HALF_LIFE, 280)
        pruneMap(profile.timeApps, CONTEXT_HALF_LIFE, 280)
        pruneMap(profile.dayApps, CONTEXT_HALF_LIFE, 220)
        pruneMap(profile.transitions, TRANSITION_HALF_LIFE, 280)
        pruneMap(profile.globalCategories, GLOBAL_HALF_LIFE, 40)
        pruneMap(profile.surfaceCategories, CONTEXT_HALF_LIFE, 80)
        pruneMap(profile.negativeApps, NEGATIVE_HALF_LIFE, 180)
        // v194: context negatives prune with the other
        // context maps, same half-life and cap.
        pruneMap(profile.contextNegativeApps,
            CONTEXT_HALF_LIFE, 280)
        // v192: counts live exactly as long as the weight
        // they annotate — a count whose weight was pruned
        // (or whose app was uninstalled) is dropped, so the
        // map stays bounded by the weight maps.
        profile.counts.keys.retainAll(profile.counts.keys.filter {
            // v194: "h|<hour>" rhythm counts are
            // aggregate (no package) and bounded at
            // 24 keys by construction — they live as
            // long as the profile does.
            if (it.startsWith("h|"))
                return@filter it.substring(2)
                    .toIntOrNull() in 0..23
            val rest = it.substring(2)
            when (it.substring(0, 2)) {
                "g|" -> rest in profile.globalApps
                "s|" -> rest in profile.surfaceApps
                "t|" -> rest in profile.timeApps
                "d|" -> rest in profile.dayApps
                "x|" -> rest in profile.transitions
                else -> false
            }
        })
        profile.lastLaunchAt.entries.removeAll {
            nowMs - it.value > 120L * 24 * 3600_000L ||
                (installedPackages != null &&
                    it.key !in installedPackages) }
        profile.notNowUntil.entries.removeAll { it.value <= nowMs }
        if (installedPackages != null) {
            profile.dontSuggest.retainAll(installedPackages)
            if (profile.lastPackage !in installedPackages) {
                profile.lastPackage = null
                profile.lastPackageAtMs = 0L
            }
        }
    }

    /** v192 (Step 2c): Discover-by-Intent. Aggregate the
     *  learned profile into per-topic weights: each app's
     *  decayed global weight flows into the topics that
     *  app implies ([topicsOf]), and the result is
     *  normalised so the strongest topic is 1.0. Apps with
     *  negligible evidence (< 0.5 decayed weight) contribute
     *  nothing. An empty profile yields an empty map, and
     *  Discover's ranking with an empty map is byte-for-byte
     *  its old ordering — the graceful degradation contract. */
    fun topicWeights(profile: IntentProfile,
                     candidates: List<IntentCandidate>,
                     nowMs: Long,
                     topicsOf: (IntentCandidate) -> List<String>):
            Map<String, Double> {
        if (profile.isEmpty()) return emptyMap()
        val raw = mutableMapOf<String, Double>()
        for (candidate in candidates) {
            val w = profile.globalApps[candidate.packageName]
                ?.at(nowMs, GLOBAL_HALF_LIFE) ?: 0.0
            if (w < 0.5) continue
            for (topic in topicsOf(candidate)) {
                if (topic.isBlank()) continue
                raw[topic] = (raw[topic] ?: 0.0) + w
            }
        }
        val max = raw.values.maxOrNull() ?: 0.0
        if (max <= 0.0) return emptyMap()
        return raw.mapValues { (_, v) ->
            (v / max).coerceIn(0.0, 1.0) }
    }

    private fun packageFromKey(key: String): String =
        key.substringAfterLast('|')

    private fun esc(raw: String): String = raw
        .replace("%", "%25").replace("\t", "%09")
        .replace("\n", "%0A").replace("\r", "%0D")
    private fun unesc(raw: String): String = raw
        .replace("%09", "\t").replace("%0A", "\n")
        .replace("%0D", "\r").replace("%25", "%")

    /** Compact, bounded, corruption-tolerant serialisation. */
    fun encode(profile: IntentProfile): String {
        val out = StringBuilder()
        out.append("book-intent\t").append(PROFILE_FORMAT)
            .append('\t').append(profile.seededAtMs)
            .append('\t').append(profile.signalCount)
            .append('\t').append(esc(profile.lastPackage ?: ""))
            .append('\t').append(profile.lastPackageAtMs)
            .append('\n')
        fun weights(tag: String,
                    map: Map<String, DecayedWeight>) {
            for ((k, v) in map.entries.sortedBy { it.key }) {
                if (!v.value.isFinite() || v.value <= 0.0) continue
                out.append(tag).append('\t').append(esc(k))
                    .append('\t').append(v.value)
                    .append('\t').append(v.updatedAtMs).append('\n')
                if (out.length > MAX_PROFILE_CHARS) return
            }
        }
        // v191 (audit H8): suppression + feedback sections
        // are written FIRST. The old order wrote weights,
        // then lastLaunchAt / notNowUntil, then dontSuggest
        // LAST, and returned take(MAX_PROFILE_CHARS) — a
        // large profile truncated mid-stream, losing the
        // user's "Don't suggest" entries first and possibly
        // cutting a line in half. Now the sections that
        // carry explicit user feedback survive any
        // truncation; weights (relearnable) truncate first.
        for (pkg in profile.dontSuggest.sorted()) {
            out.append("z\t").append(esc(pkg)).append('\n')
            if (out.length > MAX_PROFILE_CHARS) break
        }
        for ((k, until) in profile.notNowUntil.entries
            .sortedBy { it.key }) {
            out.append("p\t").append(esc(k)).append('\t')
                .append(until).append('\n')
            if (out.length > MAX_PROFILE_CHARS) break
        }
        weights("n", profile.negativeApps)
        // v194: soft context negatives (tag i) ride
        // with the other feedback sections, ahead of
        // the relearnable positive weights.
        weights("i", profile.contextNegativeApps)
        weights("g", profile.globalApps)
        weights("s", profile.surfaceApps)
        weights("t", profile.timeApps)
        weights("d", profile.dayApps)
        weights("x", profile.transitions)
        weights("c", profile.globalCategories)
        weights("k", profile.surfaceCategories)
        // v192: learned launch counts (tag C). Written after
        // the weights: if a huge profile truncates, counts
        // (a Why-this nicety) are lost before weights and
        // never before the suppression sections above.
        for ((k, v) in profile.counts.entries.sortedBy { it.key }) {
            if (v <= 0) continue
            out.append("C\t").append(esc(k))
                .append('\t').append(v).append('\n')
            if (out.length > MAX_PROFILE_CHARS) break
        }
        for ((pkg, at) in profile.lastLaunchAt.entries
            .sortedBy { it.key }) {
            out.append("l\t").append(esc(pkg)).append('\t')
                .append(at).append('\n')
            if (out.length > MAX_PROFILE_CHARS) break
        }
        // Whole-line truncation only: never cut a line in
        // half (a half line can decode as corrupt data).
        val s = out.toString()
        if (s.length <= MAX_PROFILE_CHARS) return s
        val cut = s.lastIndexOf('\n', MAX_PROFILE_CHARS - 1)
        return if (cut > 0) s.substring(0, cut + 1)
        else s.take(MAX_PROFILE_CHARS)
    }

    fun decode(raw: String?): IntentProfile {
        val profile = IntentProfile()
        if (raw.isNullOrBlank() || raw.length > MAX_PROFILE_CHARS)
            return profile
        try {
            val lines = raw.lineSequence().take(4000).toList()
            val head = lines.firstOrNull()?.split('\t')
                ?: return profile
            if (head.size < 6 || head[0] != "book-intent" ||
                head[1].toIntOrNull() != PROFILE_FORMAT)
                return IntentProfile()
            profile.seededAtMs = head[2].toLongOrNull() ?: 0L
            profile.signalCount = head[3].toLongOrNull() ?: 0L
            profile.lastPackage = unesc(head[4]).ifBlank { null }
            profile.lastPackageAtMs = head[5].toLongOrNull() ?: 0L
            fun target(tag: String) = when (tag) {
                "g" -> profile.globalApps
                "s" -> profile.surfaceApps
                "t" -> profile.timeApps
                "d" -> profile.dayApps
                "x" -> profile.transitions
                "c" -> profile.globalCategories
                "k" -> profile.surfaceCategories
                "n" -> profile.negativeApps
                "i" -> profile.contextNegativeApps
                else -> null
            }
            for (line in lines.drop(1)) {
                val p = line.split('\t')
                if (p.size < 2) continue
                val map = target(p[0])
                when {
                    map != null && p.size >= 4 -> {
                        val value = p[2].toDoubleOrNull()
                        val at = p[3].toLongOrNull()
                        if (value != null && value.isFinite() &&
                            value in 0.0..100.0 && at != null &&
                            at >= 0L && map.size < 500)
                            map[unesc(p[1])] =
                                DecayedWeight(value, at)
                    }
                    p[0] == "C" && p.size >= 3 ->
                        p[2].toIntOrNull()?.let {
                            if (it in 1..1_000_000 &&
                                profile.counts.size < 1500)
                                profile.counts[unesc(p[1])] = it }
                    p[0] == "l" && p.size >= 3 ->
                        p[2].toLongOrNull()?.let {
                            if (profile.lastLaunchAt.size < 500)
                                profile.lastLaunchAt[unesc(p[1])] = it }
                    p[0] == "p" && p.size >= 3 ->
                        p[2].toLongOrNull()?.let {
                            if (profile.notNowUntil.size < 500)
                                profile.notNowUntil[unesc(p[1])] = it }
                    p[0] == "z" -> if (profile.dontSuggest.size < 500)
                        profile.dontSuggest += unesc(p[1])
                }
            }
        } catch (e: Exception) {
            return IntentProfile()
        }
        return profile
    }
}
