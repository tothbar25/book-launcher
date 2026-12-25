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
    CATEGORY, USAGE, NEW
}

enum class IntentFeedback { NOT_NOW, DONT_SUGGEST, ALLOW_AGAIN, FORGET }

data class IntentContext(
    val surface: IntentSurface,
    val timeBucket: IntentTimeBucket,
    val weekend: Boolean,
    val previousPackage: String? = null,
    val nowMs: Long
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

data class IntentRanking(
    val packageName: String,
    val score: Double,
    val confidence: Double,
    val reason: IntentReason,
    val reasonArg: String? = null,
    val evidence: Double = 0.0
)

object IntentEngineCore {
    const val PROFILE_FORMAT = 1
    const val MAX_PROFILE_CHARS = 180_000
    private const val GLOBAL_HALF_LIFE = 35.0
    private const val CONTEXT_HALF_LIFE = 18.0
    private const val TRANSITION_HALF_LIFE = 24.0
    private const val NEGATIVE_HALF_LIFE = 45.0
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

    fun recordLaunch(profile: IntentProfile, packageName: String,
                     category: String, context: IntentContext) {
        if (packageName.isBlank()) return
        val now = context.nowMs
        bump(profile.globalApps, packageName, 1.0, now,
            GLOBAL_HALF_LIFE)
        bump(profile.surfaceApps,
            key(context.surface.key, packageName), 1.35, now,
            CONTEXT_HALF_LIFE)
        bump(profile.timeApps,
            key(context.timeBucket.key, packageName), 0.9, now,
            CONTEXT_HALF_LIFE)
        bump(profile.dayApps,
            key(if (context.weekend) "weekend" else "weekday",
                packageName), 0.38, now, CONTEXT_HALF_LIFE)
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
        return candidates.asSequence()
            .filter { it.packageName.isNotBlank() &&
                it.packageName !in excludedPackages &&
                seen.add(it.packageName) &&
                !isSuppressed(profile, it.packageName,
                    context.surface, now) }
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
                val parts = listOf(
                    IntentReason.FREQUENT to ln(global + 1.0) * 17.0,
                    IntentReason.SURFACE to ln(surface + 1.0) * 27.0 * cw,
                    IntentReason.TIME to ln(time + 1.0) * 18.0 * cw,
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
                    ln(day + 1.0) * 5.0 * cw +
                    candidate.seedScore.coerceIn(0.0, 20.0) -
                    ln(negative + 1.0) * 22.0
                val confidence = (evidence / (evidence + 5.5))
                    .coerceIn(0.0, 1.0)
                val best = parts.maxByOrNull { it.second }
                val reason = when {
                    best == null || best.second < 1.2 -> IntentReason.NEW
                    best.first == IntentReason.TRANSITION &&
                        transition < 0.35 -> IntentReason.FREQUENT
                    best.first == IntentReason.TIME && time < 0.35 ->
                        IntentReason.FREQUENT
                    best.first == IntentReason.SURFACE && surface < 0.35 ->
                        IntentReason.FREQUENT
                    else -> best.first
                }
                IntentRanking(pkg, score, confidence, reason,
                    reasonArg = when (reason) {
                        IntentReason.TRANSITION -> previous
                        IntentReason.TIME -> context.timeBucket.key
                        IntentReason.SURFACE -> context.surface.key
                        IntentReason.CATEGORY -> candidate.category
                        else -> null
                    }, evidence = evidence)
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
        weights("g", profile.globalApps)
        weights("s", profile.surfaceApps)
        weights("t", profile.timeApps)
        weights("d", profile.dayApps)
        weights("x", profile.transitions)
        weights("c", profile.globalCategories)
        weights("k", profile.surfaceCategories)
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
