package com.walhsys.foldduo

import com.walhsys.bookcore.intent.ConceptLearning
import com.walhsys.bookcore.intent.ConceptMerge
import com.walhsys.bookcore.intent.Contribution
import com.walhsys.bookcore.intent.ContributionBrain
import com.walhsys.bookcore.intent.ContributionEvidence
import com.walhsys.bookcore.intent.ContributionSnapshot
import com.walhsys.bookcore.intent.DecayedWeight
import com.walhsys.bookcore.intent.MergedConceptProfile
import java.security.MessageDigest
import kotlin.math.min

/**
 * v215 (Step 5 / Learning Programme §6, Launcher row):
 * the concept-weights WIRE ADAPTER, adopted from the
 * Browser's v0.9.42 LearningCore.kt — the flagged thin
 * adapter, byte-equivalent in its wire form so the two
 * apps read each other's records identically:
 *
 *  - a concept travels as a HASH (SHA-256 of the ID,
 *    first 16 hex chars) — a relay or package
 *    inspector sees hashes and numbers, never topics;
 *  - positives hash -> weight*1000, negatives
 *    "n:"+hash, dontSuggest "z:"+hash -> "1", notNow
 *    "u:"+hash -> untilMs;
 *  - a remote snapshot is recovered ONLY against the
 *    local vocabulary (unknown hashes dropped, never
 *    stored as free text);
 *  - passiveOnly is NOT carried on the wire (the
 *    receiving side cannot know; merge treats wire
 *    weights as strong — the Browser's shipped
 *    behaviour, kept identical here).
 *
 * This file is flagged for replacement by the Step
 * 5.4 canonical adapter, exactly as the Browser's
 * copy is. No merge logic lives here — merging is
 * ConceptMerge's, in the shared core.
 */

fun conceptHash(conceptId: String): String =
    MessageDigest.getInstance("SHA-256")
        .digest(conceptId.toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }
        .take(16)

private fun weightField(w: Double): String =
    (w * 1000.0).toLong().toString()

/** This origin's folded snapshot as sync record
 *  fields (see the file header for the encoding). */
fun conceptSyncFields(s: ContributionSnapshot):
        Map<String, String> {
    val out = LinkedHashMap<String, String>()
    for ((id, w) in s.positive)
        out[conceptHash(id)] = weightField(w.value)
    for ((id, w) in s.negative)
        out["n:" + conceptHash(id)] = weightField(w.value)
    for (id in s.dontSuggest)
        out["z:" + conceptHash(id)] = "1"
    for ((id, until) in s.notNowUntil)
        out["u:" + conceptHash(id)] = until.toString()
    return out
}

/** Inverse of [conceptSyncFields] for a REMOTE origin.
 *  Weights are stamped at the record's generation
 *  time; merge decays them. */
fun snapshotFromConceptFields(
        originDevice: String,
        fields: Map<String, String>, generatedAtMs: Long,
        knownIds: Set<String>): ContributionSnapshot {
    val byHash = knownIds.associateBy { conceptHash(it) }
    val pos = mutableMapOf<String, DecayedWeight>()
    val neg = mutableMapOf<String, DecayedWeight>()
    val dont = mutableSetOf<String>()
    val notNow = mutableMapOf<String, Long>()
    for ((k, v) in fields) {
        when {
            k.startsWith("n:") ->
                byHash[k.drop(2)]?.let { id ->
                    val w = (v.toLongOrNull() ?: 0L) / 1000.0
                    if (w > 0) neg[id] =
                        DecayedWeight(w, generatedAtMs) }
            k.startsWith("z:") ->
                byHash[k.drop(2)]?.let { dont += it }
            k.startsWith("u:") ->
                byHash[k.drop(2)]?.let { id ->
                    val u = v.toLongOrNull() ?: 0L
                    if (u > 0) notNow[id] = u }
            else -> byHash[k]?.let { id ->
                val w = (v.toLongOrNull() ?: 0L) / 1000.0
                if (w > 0) pos[id] =
                    DecayedWeight(w, generatedAtMs) }
        }
    }
    return ContributionSnapshot(
        originDevice = originDevice,
        brain = ContributionBrain.PERSONAL,
        generatedAtMs = generatedAtMs,
        positive = pos, negative = neg,
        dontSuggest = dont, notNowUntil = notNow)
}

/** v216 (crash-loop fix): a snapshot's CONTENT key —
 *  the canonical encoding with every timestamp
 *  normalised away (generatedAtMs and all weight
 *  stamps zeroed). Two deliveries of the same folded
 *  state share a key even when the wire re-stamped
 *  them (the concept-weights record carries a fresh
 *  updatedAt on every publish), which is what makes
 *  consume convergent. */
fun snapshotContentKey(s: ContributionSnapshot): String =
    ConceptMerge.encodeSnapshot(s.copy(
        generatedAtMs = 0L,
        positive = s.positive.mapValues {
            DecayedWeight(it.value.value, 0L) },
        negative = s.negative.mapValues {
            DecayedWeight(it.value.value, 0L) }))

/** v216: whether an incoming remote snapshot must
 *  replace the stored one. Identical content is
 *  ALWAYS a no-op — v215 compared generatedAtMs only,
 *  and the ever-fresh wire stamp defeated the guard,
 *  so every delivery replaced the snapshot and
 *  churned the ranking. Genuinely different content
 *  still loses to a newer-or-equal stored snapshot. */
fun remoteSnapshotReplaces(
        existing: ContributionSnapshot?,
        incoming: ContributionSnapshot): Boolean {
    if (existing == null) return true
    if (snapshotContentKey(existing) ==
        snapshotContentKey(incoming)) return false
    return incoming.generatedAtMs > existing.generatedAtMs
}

/** v216 (Undo, sync-protocol §15 rule 10): re-base a
 *  surviving copy for restoration — weights decayed
 *  to [atMs] and re-stamped there, so the restore
 *  lands as post-epoch learning and the epoch itself
 *  (whose floor is kept on the result) can never drop
 *  it again. */
fun rebasedSnapshot(s: ContributionSnapshot, atMs: Long,
                    floorMs: Long): ContributionSnapshot =
    s.copy(generatedAtMs = atMs,
        positive = s.positive.mapValues {
            DecayedWeight(it.value.at(atMs,
                ConceptLearning.GLOBAL_HALF_LIFE_DAYS),
                atMs) },
        negative = s.negative.mapValues {
            DecayedWeight(it.value.at(atMs,
                ConceptLearning.NEGATIVE_HALF_LIFE_DAYS),
                atMs) },
        learnedWipeEpochAt = maxOf(
            s.learnedWipeEpochAt, floorMs))

/** Every concept/topic ID this build's vocabulary can
 *  name — the recovery set for
 *  [snapshotFromConceptFields]. */
fun knownConceptIds(): Set<String> {
    val out = mutableSetOf<String>()
    for (c in com.walhsys.bookcore.search.describeConcepts)
        out += c.id
    for (t in com.walhsys.bookcore.search.ContentTopics.all)
        out += t.id
    return out
}

/** Parse a core-encoded snapshot ("book-contrib\t1")
 *  back — the store keeps per-origin snapshots in this
 *  exact core format so what is persisted is what the
 *  golden vectors pin. Tolerant: malformed lines are
 *  skipped, never fatal. (Adopted from the Browser's
 *  v0.9.42 adapter, unchanged.) */
fun parseContributionSnapshot(text: String):
        ContributionSnapshot? {
    val lines = text.split("\n").filter { it.isNotEmpty() }
    if (lines.isEmpty()) return null
    val head = lines.first().split("\t")
    if (head.size < 6 || head[0] != "book-contrib")
        return null
    val origin = head[2]
    val brain = try {
        ContributionBrain.valueOf(head[3])
    } catch (e: Exception) { return null }
    val generated = head[4].toLongOrNull() ?: return null
    val epoch = head[5].toLongOrNull() ?: 0L
    val pos = mutableMapOf<String, DecayedWeight>()
    val neg = mutableMapOf<String, DecayedWeight>()
    val passive = mutableSetOf<String>()
    val dont = mutableSetOf<String>()
    val notNow = mutableMapOf<String, Long>()
    for (line in lines.drop(1)) {
        val f = line.split("\t")
        when (f.firstOrNull()) {
            "p", "n" -> if (f.size >= 4) {
                val w = DecayedWeight(
                    f[2].toDoubleOrNull() ?: continue,
                    f[3].toLongOrNull() ?: continue)
                if (f[0] == "p") pos[f[1]] = w
                else neg[f[1]] = w
            }
            "o" -> if (f.size >= 2) passive += f[1]
            "z" -> if (f.size >= 2) dont += f[1]
            "u" -> if (f.size >= 3)
                notNow[f[1]] = f[2].toLongOrNull()
                    ?: continue
        }
    }
    return ContributionSnapshot(origin, brain, generated,
        pos, neg, passive, dont, notNow, epoch)
}

/** Vocabulary concept/topic ID -> Discover news labels
 *  (the Launcher's Discover label set). The merged
 *  concept profile speaks vocabulary; the Discover
 *  ranker speaks labels; this table is the only
 *  translation. Adopted from the Browser's v0.9.42
 *  adapter — the same table, so both apps translate
 *  identically. */
val CONCEPT_NEWS_LABELS: Map<String, List<String>> =
    mapOf(
        "football" to listOf("Football", "Sport"),
        "cricket" to listOf("Sport"),
        "film-reviews" to listOf("Film & TV", "Culture"),
        "cooking-recipes" to listOf("Food & Drink"),
        "personal-finance" to listOf("Money"),
        "rail-travel" to listOf("Travel"),
        "air-travel" to listOf("Travel"),
        "local-news" to listOf("UK"),
        "world-news" to listOf("World", "Politics"),
        "technology" to listOf("Technology",
            "Phones & Gadgets", "AI"),
        "science-space" to listOf("Science", "Space"),
        "health-fitness" to listOf("Health"),
        "gardening" to listOf("Weather"),
        "motoring" to listOf("Cars"),
        "property" to listOf("Property"),
        "education" to listOf("Education"),
        "books-reading" to listOf("Culture"),
        "gaming-news" to listOf("Gaming"),
        "music-news" to listOf("Music"),
        "business" to listOf("Business", "Money"),
        "news" to listOf("UK", "World"),
        "music" to listOf("Music"),
        "video" to listOf("Film & TV"),
        "games" to listOf("Gaming"),
        "food" to listOf("Food & Drink"),
        "money" to listOf("Money"),
        "health" to listOf("Health"),
        "shopping" to listOf("Money"),
        "maps" to listOf("Travel"),
        "weather" to listOf("Weather"),
        "work" to listOf("Business"))

/** Merged concept weights -> normalised news-label
 *  weights (strongest label = 1.0), the shape
 *  Discover's topic weights already use. Empty
 *  profile -> empty map -> Discover's no-profile
 *  ordering, unchanged. (Adopted from the Browser's
 *  v0.9.42 adapter, unchanged.) */
fun newsWeightsFromConcepts(
        weights: Map<String, Double>):
        Map<String, Double> {
    val raw = mutableMapOf<String, Double>()
    for ((id, w) in weights) {
        if (w <= 0.0) continue
        for (label in CONCEPT_NEWS_LABELS[id]
            ?: continue)
            raw[label] = maxOf(raw[label] ?: 0.0, w)
    }
    val max = raw.values.maxOrNull() ?: 0.0
    if (max <= 0.0) return emptyMap()
    return raw.mapValues { (_, v) ->
        (v / max).coerceIn(0.0, 1.0) }
}

/** News label -> vocabulary concept IDs: the inverse
 *  of [CONCEPT_NEWS_LABELS], derived mechanically so
 *  the two directions can never drift apart. */
val NEWS_LABEL_CONCEPTS: Map<String, List<String>> by lazy {
    val inv = mutableMapOf<String, MutableList<String>>()
    for ((concept, labels) in CONCEPT_NEWS_LABELS)
        for (label in labels)
            inv.getOrPut(label) { mutableListOf() } += concept
    inv
}

/** The vocabulary concepts an app stands for: its
 *  Discover topics (topicsForApp's labels) translated
 *  back to concept IDs through the inverse table,
 *  plus any describe-it concepts its label names
 *  directly. This is the Launcher's publishing /
 *  consumption bridge — the only place app identity
 *  becomes vocabulary. */
fun conceptsForApp(pkg: String, label: String,
                   category: String): List<String> {
    val out = LinkedHashSet<String>()
    for (topic in topicsForApp(pkg, label, category))
        NEWS_LABEL_CONCEPTS[topic]?.let { out += it }
    for (c in com.walhsys.bookcore.search
        .describeConceptsFor(label)) out += c.id
    return out.toList()
}

/**
 * Rebuild a ContributionLedger from its persisted
 * snapshot using ONLY the core's public fold path
 * (adopted from the Browser's v0.9.42 adapter; the
 * restore folds carry this app's source name). Each
 * stored weight is re-folded greedily — every fold's
 * amount is the inverse-bump of the remaining
 * distance, folds spread one day apart backwards from
 * the stamp so the per-day anti-flood cap never binds
 * a restore, and each fold is simulated against the
 * core's own decay before it is issued, making the
 * round trip exact to floating-point tolerance.
 * Passive-only concepts restore through PASSIVE folds;
 * user state restores through the setters.
 */
fun restoreLedgerFromSnapshot(
        snap: ContributionSnapshot):
        com.walhsys.bookcore.intent.ContributionLedger {
    val ledger = com.walhsys.bookcore.intent
        .ContributionLedger(snap.originDevice)
    if (snap.learnedWipeEpochAt > 0)
        ledger.applyWipeEpoch(snap.learnedWipeEpochAt)
    val sens = com.walhsys.bookcore.intent
        .IntentSensitivity.BALANCED

    fun restore(map: Map<String, DecayedWeight>,
                negative: Boolean,
                halfLife: Double) {
        for ((id, w) in map.entries.sortedBy { it.key }) {
            if (w.value <= 0.0) continue
            val passiveOnly = !negative &&
                id in snap.passiveOnly
            val cap = when {
                negative -> 1.0
                passiveOnly -> 0.25
                else -> 2.0
            }
            val evidence = when {
                negative -> ContributionEvidence.NEGATIVE
                passiveOnly -> ContributionEvidence.PASSIVE
                else -> ContributionEvidence.EXPLICIT
            }
            val dayMs = 86_400_000L
            val end = w.updatedAtMs
            var day = maxOf(
                snap.learnedWipeEpochAt + 1,
                end - 90 * dayMs)
            var cur = 0.0
            var curAt = day
            var guard = 0
            while (day <= end && guard++ < 220) {
                val decayed = DecayedWeight(cur, curAt)
                    .at(day, halfLife)
                val endValue = DecayedWeight(decayed,
                    day).at(end, halfLife)
                val remaining = w.value - endValue
                if (remaining <= 1e-9) break
                val f = if (end == day) 1.0 else
                    DecayedWeight(1.0, day)
                        .at(end, halfLife)
                val step = min(
                    cap / (1.0 + decayed / 14.0),
                    remaining / f)
                if (step <= 0.0) break
                val amount = step * (1.0 + decayed / 14.0)
                val out = ledger.fold(Contribution(
                    conceptId = id, brain = snap.brain,
                    evidence = evidence,
                    confidence = 1.0, delta = amount,
                    sourceApp = "LAUNCHER",
                    originDevice = snap.originDevice,
                    atMs = day), sens)
                if (out != com.walhsys.bookcore.intent
                        .FoldOutcome.ACCEPTED) break
                cur = minOf(decayed + step,
                    com.walhsys.bookcore.intent
                        .ConceptLearning.WEIGHT_CAP)
                if (passiveOnly) cur = minOf(cur,
                    com.walhsys.bookcore.intent
                        .ConceptLearning
                        .PASSIVE_ONLY_CEILING)
                curAt = day
                day += dayMs
            }
        }
    }
    restore(snap.positive, negative = false,
        halfLife = 35.0)
    restore(snap.negative, negative = true,
        halfLife = 45.0)
    for (id in snap.dontSuggest)
        ledger.setDontSuggest(snap.brain, id, true)
    for ((id, until) in snap.notNowUntil)
        ledger.setNotNow(snap.brain, id, until)
    return ledger
}

/** v217 (S1, lag/touch trace §1(i)): the merged
 *  fleet profile, computed ONCE per content state.
 *
 *  v215/v216 re-ran the whole computation on every
 *  read — and the predictive path reads it per
 *  KEYSTROKE: enumerating the stored remote
 *  snapshots, re-parsing every stored string and
 *  running a full ConceptMerge, on the main thread,
 *  per character typed. The profile cannot change
 *  while its inputs do not, so this cache keys the
 *  result on a CONTENT fingerprint of the inputs
 *  (the own snapshot's stamp-free content key +
 *  the raw stored remote texts): while the
 *  fingerprint holds, [merged] returns the cached
 *  profile untouched — no parse, no merge. The
 *  first read after any input actually changes
 *  (own learning folds, a remote snapshot lands or
 *  is scoped/removed) recomputes exactly once.
 *
 *  Decay stays honest across the cache: the merged
 *  profile's weights are stamped at merge time and
 *  every consumer reads them through
 *  effectiveWeight/score at ITS OWN clock, and
 *  exponential decay composes (decaying a total to
 *  T0 then to T1 equals decaying it straight to
 *  T1), so a profile merged at the session's first
 *  keystroke reads identically at the last.
 *  notNow/dontSuggest are evaluated at read time
 *  by the core, never baked in here.
 *
 *  [parseCount]/[mergeCount] count the expensive
 *  operations so tests (and only tests) can prove
 *  the once-per-content behaviour by execution. */
class MergedProfileCache(
        private val parse: (String) ->
            ContributionSnapshot? =
            ::parseContributionSnapshot) {
    private var fingerprint: String? = null
    private var cached: MergedConceptProfile? = null
    var parseCount = 0
        private set
    var mergeCount = 0
        private set

    @Synchronized
    fun merged(own: ContributionSnapshot,
               remoteTexts: List<String>,
               nowMs: Long): MergedConceptProfile {
        val fp = StringBuilder()
            .append(snapshotContentKey(own))
        for (t in remoteTexts.sorted()) {
            fp.append('\u0001')
            fp.append(t)
        }
        val key = fp.toString()
        cached?.let { if (fingerprint == key) return it }
        val all = mutableListOf(own)
        for (t in remoteTexts) {
            parseCount++
            parse(t)?.let { all += it }
        }
        val merged = ConceptMerge.merge(
            ContributionBrain.PERSONAL, all, nowMs)
        fingerprint = key
        cached = merged
        mergeCount++
        return merged
    }
}
