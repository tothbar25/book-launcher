package com.walhsys.foldduo

import android.content.Context
import com.walhsys.bookcore.intent.IntentTimeBucket
import com.walhsys.bookcore.intent.MergedConceptProfile
import com.walhsys.bookcore.search.ContentTopics
import com.walhsys.bookcore.search.Prediction
import com.walhsys.bookcore.search.PredictionKind
import com.walhsys.bookcore.search.PredictiveCandidate
import com.walhsys.bookcore.search.PredictiveContext
import com.walhsys.bookcore.search.PredictiveReason
import com.walhsys.bookcore.search.PredictiveSearch
import com.walhsys.bookcore.search.describeConcepts
import java.util.Calendar

/**
 * v215 (Learning Programme §8, Launcher row):
 * predictive search ADAPTER. The ranking itself is
 * the shared core's PredictiveSearch (adopted as
 * shipped, perf fix included — no fork, no local
 * scoring). This file only:
 *
 *  - builds the candidate catalogue from the
 *    Launcher's own local data (installed apps with
 *    their launch counts, the deep-settings index,
 *    the shared vocabulary);
 *  - renders the core's reason codes as plain
 *    Why-this? sentences;
 *  - counts acceptance vs dismissal on-device (§7
 *    scoreboard — aggregate counts only);
 *  - shapes the §8 privacy gates: the surface is off
 *    when the user switched it off (Intent Engine
 *    menu), when the engine is off or paused. The
 *    Launcher has no private mode; the search UI is
 *    the only surface predictions ever render on.
 *
 * The typed prefix is passed to the core for matching
 * only. Nothing here stores, logs or syncs it; raw
 * queries never fold — only a CHOSEN prediction's
 * matchedConceptIds fold, at EXPLICIT, through
 * LearningStore.
 */

/** Human label for a vocabulary concept ID:
 *  "rail-travel" -> "Rail travel". Derived from the
 *  ID itself — the vocabulary has no display names,
 *  and inventing prettier ones would fork it. (Same
 *  derivation as the Browser's adapter.) */
fun conceptDisplayName(conceptId: String): String {
    val words = conceptId.replace('-', ' ')
    return words.replaceFirstChar { it.uppercase() }
}

/** The Launcher's predictive catalogue: apps and
 *  settings as destinations, vocabulary concepts,
 *  vocabulary completions. Bounded like the
 *  Browser's (the core scores the whole catalogue
 *  per keystroke, so its size is the latency
 *  budget): destinations are the user's most-used
 *  apps first, capped; every installed app remains
 *  reachable through the ordinary search list below
 *  the predictions. */
const val MAX_APP_CANDIDATES = 120
const val MAX_COMPLETION_CANDIDATES_L = 220

fun predictiveCandidates(
        apps: List<AppEntry>,
        counts: Map<String, Int>,
        pinnedPackages: Set<String>,
        deepSettings: List<DeepSetting> =
            androidDeepSettings + bookDeepSettings()):
        List<PredictiveCandidate> {
    val out = mutableListOf<PredictiveCandidate>()
    val sorted = apps.sortedWith(
        compareByDescending<AppEntry> {
            it.packageName in pinnedPackages }
            .thenByDescending {
                counts[it.packageName] ?: 0 }
            .thenBy { it.label.lowercase() })
    for (app in sorted.take(MAX_APP_CANDIDATES)) {
        out += PredictiveCandidate(
            id = "app:" + app.packageName,
            label = app.label,
            kind = PredictionKind.DESTINATION,
            conceptIds = conceptsForApp(app.packageName,
                app.label, app.category).take(3).toSet(),
            uses = counts[app.packageName] ?: 0,
            pinned = app.packageName in pinnedPackages,
            matchWords = app.label + " " +
                app.packageName.substringAfterLast('.'))
    }
    for (s in deepSettings) {
        out += PredictiveCandidate(
            id = "setting:" + s.id,
            label = s.title,
            kind = PredictionKind.DESTINATION,
            conceptIds = s.conceptIds.take(3).toSet(),
            matchWords = s.title + " " + s.keywords)
    }
    val conceptIds = sortedSetOf<String>()
    describeConcepts.forEach { conceptIds += it.id }
    ContentTopics.all.forEach { conceptIds += it.id }
    for (id in conceptIds) {
        val words = mutableSetOf<String>()
        describeConcepts.firstOrNull { it.id == id }?.let {
            words += it.queryWords; words += it.targetWords }
        ContentTopics.byId(id)?.let { words += it.keywords }
        out += PredictiveCandidate(
            id = "concept:$id",
            label = conceptDisplayName(id),
            kind = PredictionKind.CONCEPT,
            conceptIds = setOf(id),
            matchWords = words.joinToString(" "))
    }
    val phrases = mutableListOf<Pair<String, String>>()
    val seenPhrases = mutableSetOf<String>()
    for (c in describeConcepts) {
        for (w in c.targetWords)
            if (w.length >= 3 && seenPhrases.add(w))
                phrases += w to c.id
    }
    val topicWords = mutableListOf<Pair<String, String>>()
    for (t in ContentTopics.all) {
        for (w in t.keywords)
            if (w.length >= 5 && ' ' !in w)
                topicWords += w to t.id
    }
    for ((w, id) in topicWords.sortedBy { it.first })
        if (seenPhrases.add(w)) phrases += w to id
    for ((p, id) in phrases.take(
        MAX_COMPLETION_CANDIDATES_L)) {
        out += PredictiveCandidate(
            id = "compl:$p",
            label = p.replaceFirstChar { it.uppercase() },
            kind = PredictionKind.COMPLETION,
            conceptIds = setOf(id),
            matchWords = p)
    }
    return out
}

/** Plain Why-this? sentence from the core's reason
 *  codes — the codes are the honest raw material
 *  (§7: reasons name real signals). At most three
 *  phrases, strongest first. (Same rendering as the
 *  Browser's adapter, with Launcher wording for
 *  PINNED: a pinned app, not a bookmark.) */
fun predictiveReasonText(p: Prediction): String {
    val parts = mutableListOf<String>()
    for (r in p.reasons) {
        parts += when (r) {
            PredictiveReason.EXACT ->
                "Matches what you typed"
            PredictiveReason.PREFIX ->
                "Starts with what you typed"
            PredictiveReason.TYPO ->
                "Close to what you typed"
            PredictiveReason.CONCEPT -> {
                val name = p.matchedConceptIds.firstOrNull()
                    ?.let { conceptDisplayName(it) }
                if (name != null) "Matches $name"
                else "Matches what you mean"
            }
            PredictiveReason.INTEREST -> {
                val name = p.matchedConceptIds.firstOrNull()
                    ?.let { conceptDisplayName(it) }
                    ?: p.label
                "You're interested in $name"
            }
            PredictiveReason.FREQUENT -> "You open this often"
            PredictiveReason.RECENT -> "Opened recently"
            PredictiveReason.CONTEXT -> "Often around now"
            PredictiveReason.TRANSITION ->
                "Often follows what you were doing"
            PredictiveReason.PINNED -> "Pinned by you"
            PredictiveReason.MOMENT -> "Likely right now"
        }
        if (parts.size >= 3) break
    }
    return parts.joinToString(" · ")
}

/** §8 privacy gate for the Launcher search surface.
 *  ALL must hold before the core is called at all. */
fun predictiveAllowed(engineEnabled: Boolean,
                      switchOn: Boolean,
                      paused: Boolean): Boolean =
    engineEnabled && switchOn && !paused

/**
 * §7 scoreboard session tracker for this surface.
 * Pure counting: a prediction counts as SHOWN once
 * per editing session; choosing one counts it
 * ACCEPTED; ending a session in which predictions
 * were shown but none was chosen counts the shown
 * ones DISMISSED. Aggregate counts only — no ids,
 * queries or timestamps survive the session. (Same
 * contract as the Browser's tracker.)
 */
class PredictiveSessionTracker {
    private val shownIds = mutableSetOf<String>()
    private var acceptedAny = false
    var shownTotal: Long = 0L
        private set
    var acceptedTotal: Long = 0L
        private set

    fun noteShown(ids: Collection<String>): Int {
        var fresh = 0
        for (id in ids) if (shownIds.add(id)) fresh++
        shownTotal += fresh
        return fresh
    }

    fun noteAccepted() {
        acceptedAny = true
        acceptedTotal++
    }

    fun endSession(): Long {
        val dismissed = if (!acceptedAny) shownIds.size
            .toLong() else 0L
        shownIds.clear()
        acceptedAny = false
        return dismissed
    }

    fun reset() {
        shownIds.clear()
        acceptedAny = false
    }
}

/** One-line §7 scoreboard for Settings, from the
 *  on-device aggregate counts. */
fun predictiveScoreboardText(shown: Long, accepted: Long,
                             dismissed: Long): String =
    if (shown <= 0L) "No predictions shown yet."
    else "On this device: $shown shown · $accepted " +
        "chosen · $dismissed ignored. Counts only — " +
        "never sent anywhere."

/** v217 (S1 + S3): ONE executed predictive pass,
 *  timed. The profile half and the core half are
 *  supplied as lambdas so the timing wraps the
 *  REAL work (the store's mergedProfile and the
 *  core's predict) rather than a model of it; the
 *  clock is injectable so tests pin the emitted
 *  line exactly. The emitted line is S3's
 *  [searchPredictDiagLine] — durations and the
 *  query LENGTH only, never the query (§8).
 *  Returns the core's list unchanged. */
fun timedPredictPass(
        profile: () -> MergedConceptProfile,
        predict: (MergedConceptProfile) ->
            List<Prediction>,
        queryLength: Int,
        emit: (String) -> Unit,
        nanoTime: () -> Long = System::nanoTime):
        List<Prediction> {
    val t0 = nanoTime()
    val prof = profile()
    val t1 = nanoTime()
    val out = predict(prof)
    val t2 = nanoTime()
    emit(searchPredictDiagLine(queryLength,
        (t1 - t0) / 1_000_000L,
        (t2 - t1) / 1_000_000L))
    return out
}

/** The Android-side entry point the search UI calls:
 *  gate, merged fleet profile, context, core. The
 *  prefix is used for matching only and never stored.
 *  Returns empty when the gate is closed — the core
 *  is not even called. The catalogue is built once
 *  per app set by the caller (it is the expensive
 *  half); this runs per keystroke.
 *  v217 (S1/S3): the profile comes from
 *  LearningStore's once-per-content cache, and the
 *  pass runs inside [timedPredictPass], so every
 *  executed pass leaves its timing line in
 *  DiagLog (the caller runs this off the main
 *  thread — see the search overlay). */
fun launcherPredict(context: Context, prefs: Prefs,
                    prefix: String,
                    candidates: List<PredictiveCandidate>):
        List<Prediction> {
    val paused = prefs.intentPausedUntil >
        System.currentTimeMillis()
    if (!predictiveAllowed(prefs.intentEngineEnabled,
            prefs.predictiveSearchEnabled, paused))
        return emptyList()
    val now = System.currentTimeMillis()
    val cal = Calendar.getInstance()
    cal.timeInMillis = now
    val dow = cal.get(Calendar.DAY_OF_WEEK)
    val pctx = PredictiveContext(
        surface = IntentStore.surface(context),
        timeBucket = IntentTimeBucket.forHour(
            cal.get(Calendar.HOUR_OF_DAY)),
        weekend = dow == Calendar.SATURDAY ||
            dow == Calendar.SUNDAY,
        sensitivity = IntentStore.sensitivity(context),
        nowMs = now)
    return timedPredictPass(
        profile = {
            LearningStore.mergedProfile(context, now) },
        predict = { profile ->
            PredictiveSearch.predict(prefix, candidates,
                profile, pctx, topK = 6) },
        queryLength = prefix.length,
        emit = { DiagLog.log(context, it) })
}
