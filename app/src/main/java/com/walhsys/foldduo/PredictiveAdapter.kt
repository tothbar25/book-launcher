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
import com.walhsys.bookcore.search.StoreTrigger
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

/** v219 (T2-B, Route B adoption): the concept's
 *  record in the shared vocabulary, resolved
 *  against BOTH tables (describe concepts first,
 *  then content topics) — the one lookup labels
 *  and execution phrases share. */
fun conceptRecord(conceptId: String):
        Pair<String, String>? {
    describeConcepts.firstOrNull { it.id == conceptId }
        ?.let { return it.displayName to it.searchPhrase }
    ContentTopics.byId(conceptId)
        ?.let { return it.displayName to it.searchPhrase }
    return null
}

/** Human label for a vocabulary concept ID.
 *  v219 (T2-B): the ID-string derivation RETIRES
 *  — labels come from the record's curated
 *  displayName (Route B: "Wi-Fi", "Science &
 *  space", "Phone calls", not "Wifi" / "Science
 *  space" / "Call"). The ID derivation survives
 *  only as the fallback for an id with no record
 *  (never in the shipped vocabulary). */
fun conceptDisplayName(conceptId: String): String {
    conceptRecord(conceptId)?.first
        ?.takeIf { it.isNotBlank() }?.let { return it }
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

/** One app as a predictive DESTINATION candidate —
 *  the single construction predictiveCandidates
 *  and the v222 B1 bypass share, so a bypassed app
 *  is scored exactly like a catalogued one. */
fun appPredictiveCandidate(
        app: AppEntry,
        counts: Map<String, Int>,
        pinnedPackages: Set<String>):
        PredictiveCandidate = PredictiveCandidate(
    id = "app:" + app.packageName,
    label = app.label,
    kind = PredictionKind.DESTINATION,
    conceptIds = conceptsForApp(app.packageName,
        app.label, app.category).take(3).toSet(),
    uses = counts[app.packageName] ?: 0,
    pinned = app.packageName in pinnedPackages,
    matchWords = app.label + " " +
        app.packageName.substringAfterLast('.'))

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
        out += appPredictiveCandidate(app, counts,
            pinnedPackages)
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
 *  (§7: reasons name real signals).
 *  v218 (S5, dead-taps trace §3): ONE phrase only —
 *  the FIRST reason the core emits. The v217
 *  renderer stacked up to three phrases, which
 *  double-named the same match ("Matches what you
 *  typed · Matches Gaming news · Yo…", truncated
 *  mid-word by the one-line ellipsis). Reason
 *  ORDER and match/concept mutual exclusion are
 *  the core's to own (HQ ruling, 27 Dec 10:11),
 *  and the amended core SHIPPED with this
 *  build (PREDICTIVE-REASONS-HANDOVER, 27 Dec):
 *  reasons arrive strongest-first in
 *  contribution order with same-match
 *  duplicates excluded, so the core's first
 *  phrase IS the strongest by construction.
 *  This renderer deliberately carries NO local
 *  priority table that would fork those
 *  semantics: it renders reasons[0], per the
 *  amended core's adapter contract.
 *  (Same rendering shape as the Browser's
 *  adapter, with Launcher wording for PINNED: a
 *  pinned app, not a bookmark.) */
fun predictiveReasonText(p: Prediction): String {
    for (r in p.reasons) {
        return when (r) {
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
    }
    return ""
}

/** v219 (T2-B, executed-term trace — ROUTE B
 *  ADOPTED, superseding the Route A interim
 *  before it ever shipped): the search text of
 *  a CONCEPT prediction is the vocabulary
 *  record's curated searchPhrase (fallback:
 *  its displayName, lowercased; then the row
 *  label). Route A — execute the row's label —
 *  was ruled interim by Barney ("A but just
 *  until B is ready to implement"); the Engine
 *  dept declared Route B ready during this
 *  build (displayName + searchPhrase on both
 *  vocabulary records, all 51 curated, golden
 *  table frozen), so NO Route A code ships.
 *  The pre-B chain — the first word of a
 *  matching-vocabulary list — is deleted, not
 *  kept as a fallback. The v218 chain executed
 *  the first word of a matching-vocabulary list
 *  (authored for recall, not as a search
 *  phrase): "Gaming news" searched "game" and
 *  landed on a retailer, and 31 of 51 concepts
 *  diverged from their labels — five settings
 *  concepts all searched "settings". Barney's
 *  principle (27 Dec 13:08): the row's label
 *  is the user's intent, so the label is what
 *  executes — Route B realises it exactly:
 *  the phrase IS the label's curated search
 *  form (sole declared divergence: "Social"
 *  searches "social media"). A concept tap
 *  EXECUTES a search for this text (Barney's
 *  decision (a) ruling), and the row's title
 *  shows the same text before the tap. */
fun conceptSearchText(p: Prediction): String {
    val cid = p.candidateId.removePrefix("concept:")
    val rec = conceptRecord(cid)
    if (rec != null) {
        if (rec.second.isNotBlank()) return rec.second
        if (rec.first.isNotBlank())
            return rec.first.lowercase()
    }
    return p.label
}

/** v219 (T1, tap-drop trace F1): the press
 *  gate between the async prediction pipeline
 *  and the visible list. A press is a down/up
 *  pair separated by human time; the pipeline
 *  lands a brand-new list per landing, and a
 *  landing mid-press DISPOSES the pressed row
 *  (candidate fell out) or DISPLACES it
 *  (re-sort moved it) — Compose cancels the
 *  press silently in both cases, which is
 *  what ate Barney's filmed concept taps.
 *  While any row press is in progress,
 *  [offer] DEFERS the incoming list; when the
 *  press ends, the deferred list is returned
 *  for application. A press then always
 *  completes against the list the user saw and
 *  touched, and resolvePredictionPress's
 *  honest cancel returns to meaning "already
 *  gone when pressed". Pure: the overlay and
 *  the tests drive exactly this.
 *
 *  v220 (S1a, dead-taps investigation §2/§5):
 *  v219's gate was FED by the per-row
 *  interaction collector — a press was
 *  protected only if that separately-scheduled
 *  coroutine had processed the Press before a
 *  landing's offer ran. Press safety was a
 *  race, not an invariant. The hold is now
 *  POINTER-COUPLED: the rows' own pointer-input
 *  observers call [pointerDown]/[pointerUp]
 *  synchronously during pointer dispatch, so
 *  by the time any landing can run on the main
 *  thread the hold already stands. The
 *  collector no longer feeds the gate at all.
 *  v220 (S1b) adds the open grace ([beginGrace]
 *  / [endGrace]) over the same pending slot. */
class PredictionListGate {
    /** v220 (S1a): the press side is a SET OF
     *  POINTER IDS, fed synchronously from the
     *  rows' own pointer-input observers during
     *  dispatch itself (Initial pass down,
     *  Final pass release) — never from the
     *  interaction collector. The legacy
     *  single-press pair (beginPress/endPress)
     *  is the same mechanism over a synthetic
     *  id, kept for the v219 tests that pin the
     *  deferral semantics. */
    private val downPointers = mutableSetOf<Long>()
    /** v220 (S1b): the open grace — landings
     *  after the panel's FIRST applied emission
     *  are held until the grace ends (first
     *  emission applied + one frame rendered),
     *  so a just-opened panel's second step
     *  cannot displace anything either. Shares
     *  the one pending slot with the press
     *  hold: a deferred list drains only when
     *  BOTH holds are clear. */
    private var grace = false
    private var pending: List<Prediction>? = null
    val isPressActive: Boolean
        get() = downPointers.isNotEmpty()
    val isHeld: Boolean get() = isPressActive || grace
    fun beginPress() { downPointers.add(-1L) }
    /** A pointer went down on a prediction row
     *  (synchronous, inside pointer dispatch). */
    fun pointerDown(id: Long) { downPointers.add(id) }
    /** A pointer was released (Final pass —
     *  after the click machinery of the same
     *  event has resolved): returns the
     *  deferred list, if any, once no hold
     *  remains. */
    fun pointerUp(id: Long): List<Prediction>? {
        downPointers.remove(id); return drain() }
    fun beginGrace() { grace = true }
    /** The open grace ended: returns the
     *  deferred list, if any, once no hold
     *  remains. */
    fun endGrace(): List<Prediction>? {
        grace = false; return drain() }
    /** Offer a landed list. Returns the list to
     *  apply NOW, or null when a hold (press or
     *  open grace) is in progress and the list
     *  was deferred. */
    fun offer(new: List<Prediction>): List<Prediction>? =
        if (isHeld) { pending = new; null }
        else new
    /** The press resolved (fired or cancelled):
     *  returns the deferred list, if any, for
     *  application after the press. */
    fun endPress(): List<Prediction>? {
        downPointers.remove(-1L); return drain() }
    private fun drain(): List<Prediction>? {
        if (isHeld) return null
        val p = pending; pending = null; return p
    }
}

/** v219 (T1, F2): one DiagLog line per press
 *  outcome — the tap path gets the v217-S3
 *  "never unmeasured" treatment. Kind and
 *  outcome only; the query is NEVER included
 *  (§8). */
fun pressOutcomeLine(kind: String, resolved: Boolean,
                     effect: String,
                     occurred: Boolean): String =
    "search-press kind=" + kind +
    " outcome=" + (if (resolved) "resolved"
        else "cancelled") +
    " effect=" + effect +
    " occurred=" + (if (occurred) "1" else "0")

/** v219 (T1-D, D2): the press-ARRIVAL line —
 *  logged when a press reaches a prediction row
 *  (PressInteraction.Press), distinct from the
 *  outcome line above. The pair separates the
 *  three worlds on one diagnostics share:
 *  arrival + cancelled + an assignment in flight
 *  (F1's class), arrival + cancelled on a frozen
 *  list (an ancestor claimed the press — D1's
 *  class), and NO arrival despite filmed taps
 *  (window-level delivery). Kind only, never
 *  the query or the id (§8). */
fun pressArrivalLine(kind: String): String =
    "search-press-arrive kind=" + kind

/** v220 (S1d, conviction trace §Q4): the
 *  SYNCHRONOUS row-down line — written by the
 *  row's own non-consuming pointer observer
 *  DURING dispatch (Initial pass), not by a
 *  collector coroutine after it. Coordinates
 *  are the down's position in the row's own
 *  bounds (px). This supersedes the v219
 *  collector-fed arrival line on the call
 *  sites (pressArrivalLine above remains as
 *  the v219 record's builder): a filmed tap
 *  with NO row-down line never reached the
 *  row's dispatch at all. Kind and position
 *  only — never the query, never the id (§8). */
fun rowDownLine(kind: String, x: Int, y: Int): String =
    "search-row-down kind=" + kind +
    " x=" + x + " y=" + y

/** v220 (S1d): the sheet-ROOT down line — the
 *  same synchronous pattern at the search
 *  sheet's root container, coordinates in the
 *  root's own bounds (px). The pair separates
 *  the conviction trace's residual fork:
 *  sheet line present + row line absent = the
 *  down died inside the composition's
 *  dispatch; both absent = it never reached
 *  the sheet. Position only (§8). */
fun sheetDownLine(x: Int, y: Int): String =
    "search-sheet-down x=" + x + " y=" + y

/** v220 (S1d): the CANCEL line — a
 *  PressInteraction.Cancel on a prediction
 *  row (an ancestor claimed the press: the
 *  scroll column past slop, a disposal) was
 *  the collector's SILENT path in v219: it
 *  ended the gate and logged nothing, so an
 *  arrived press that died there left arrival
 *  + silence. It now leaves this line, so
 *  every press in the instrumented path ends
 *  with exactly one terminal line: this, or
 *  the outcome line. Kind only (§8). */
fun pressCancelLine(kind: String): String =
    "search-press-cancel kind=" + kind

/** v220 (S1c, conviction trace §Q2/Q4): the
 *  predictive section's visible cap is
 *  ROW-QUANTISED — a row that cannot fit
 *  WHOLE in the panel's content cap is not
 *  rendered (the panel list scrolls; the
 *  unrendered predictions are this emission's
 *  lowest-ranked). v219 presented the last
 *  row half-cut inside the 54dp fade zone —
 *  a press target reduced to a fading sliver.
 *  The geometry was ACQUITTED as the 17:53
 *  window's cause (the dead taps were not
 *  confined to the clipped row); this closes
 *  the exposure, it is not that window's fix.
 *  Row height = the section's row: 38dp icon
 *  + 2×8dp padding, text column taller —
 *  54dp as established by the ghosting
 *  trace. Heading = 13sp line + 4dp padding. */
const val PREDICTION_ROW_HEIGHT_DP = 54
const val PREDICTION_HEADING_HEIGHT_DP = 22

/** How many WHOLE prediction rows fit in
 *  [availableDp] of panel content height,
 *  heading included. Never negative. Pure:
 *  the call sites and the tests drive
 *  exactly this. */
fun wholePredictionRowsThatFit(availableDp: Int): Int =
    ((availableDp - PREDICTION_HEADING_HEIGHT_DP) /
        PREDICTION_ROW_HEIGHT_DP).coerceAtLeast(0)

/** The kind token of a candidateId, for the
 *  press-outcome line (never the id itself —
 *  app ids are package names). */
fun predictionKindToken(candidateId: String): String =
    candidateId.substringBefore(':')

/** v219 (T3-1a, ghosting trace): predictions
 *  TAGGED with the query that produced them.
 *  v217's async path created a stale-state
 *  window: at the first keystroke the branch
 *  flipped instantly to "Predicted for you"
 *  while the list still held the zero-query
 *  rows for the debounce + compute (~150-250
 *  ms) — a new heading over another query's
 *  rows. The branch now follows the TAG: it
 *  flips only when the first emission FOR THE
 *  NEW QUERY lands, so a heading never sits
 *  over another query's rows. */
data class TaggedPredictions(
    val query: String,
    val items: List<Prediction>)

/** The query whose branch the panel renders:
 *  always the tagged list's own query — never
 *  the raw in-flight query. Pure contract:
 *  branch flips exactly when an emission whose
 *  tag equals the current query has landed. */
fun predictiveBranchQuery(
        tagged: TaggedPredictions): String =
    tagged.query

/** v218 (S5): what tapping a prediction DOES,
 *  decided purely — the handler executes
 *  exactly this, and the §7 acceptance count
 *  + the EXPLICIT fold run only for an
 *  effect that actually occurs (the trace's
 *  honest-learning conviction: v217 counted
 *  and folded at handler entry, so dead taps
 *  taught the engine and inflated the
 *  scoreboard). */
sealed interface PredictionPickEffect {
    /** app:/setting: — navigate there. */
    data object Navigate : PredictionPickEffect
    /** concept: — execute a search for
     *  [text] through the overlay's existing
     *  search-submit path. Fires even when
     *  [text] equals the current query —
     *  that equality was the dead tap. */
    data class ExecuteSearch(
        val text: String) : PredictionPickEffect
    /** compl: — rewrite the query to [text]
     *  (Barney: the rewrite itself is fine;
     *  it is labelled pre-tap by the row). */
    data class RewriteQuery(
        val text: String) : PredictionPickEffect
    /** No visible effect exists for this
     *  pick (a completion equal to the
     *  current query): the handler does
     *  nothing AND counts nothing. The core
     *  owns excluding such completions at
     *  emission (HQ ruling (b)); until the
     *  amended core lands, this is the
     *  handler's honest floor. */
    data object NoEffect : PredictionPickEffect
}

/** The pick decision for [p] at
 *  [currentQuery] — see [PredictionPickEffect]. */
fun predictionPickEffect(
        p: Prediction,
        currentQuery: String):
        PredictionPickEffect = when {
    p.candidateId.startsWith("app:") ||
        p.candidateId.startsWith("setting:") ->
        PredictionPickEffect.Navigate
    p.candidateId.startsWith("concept:") ->
        PredictionPickEffect.ExecuteSearch(
            conceptSearchText(p))
    p.candidateId.startsWith("compl:") -> {
        val word = p.candidateId
            .removePrefix("compl:")
        if (word == currentQuery)
            PredictionPickEffect.NoEffect
        else PredictionPickEffect.RewriteQuery(word)
    }
    else -> PredictionPickEffect.NoEffect
}

/** v218 (S5): the row's title, shaped so a
 *  rewrite/execute row says what it does
 *  BEFORE the tap (the trace's predictability
 *  conviction — v217's rows gave no signal,
 *  and a concept row and a completion row
 *  could render the identical label with
 *  opposite behaviour: "Games" x 2).
 *  - concept: "<Label> → <search text>" —
 *    the tap searches for that text.
 *  - compl: the completion word itself, in
 *    its query form — the tap makes the
 *    query exactly this.
 *  - destinations: the label, unchanged. */
fun predictionRowTitle(p: Prediction): String =
    when {
        p.candidateId.startsWith("concept:") ->
            p.label + " → " +
                conceptSearchText(p)
        p.candidateId.startsWith("compl:") ->
            p.candidateId.removePrefix("compl:")
        else -> p.label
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
/** v222 (Block B1 — candidate-cap inclusion): the
 *  apps whose FULL label, in the core's name
 *  normal form (PredictiveSearch.foldedTokens —
 *  the tier brick's one normal form: full token
 *  list, stop words kept, accent-folded), equals
 *  the typed query's, and which the usage-capped
 *  catalogue (MAX_APP_CANDIDATES) did not already
 *  include. They BYPASS the cap and join the
 *  candidate list handed to predict() for this
 *  keystroke; the cap itself is NOT raised, so the
 *  general path's per-keystroke latency shape is
 *  unchanged (the bypass set is bounded by
 *  exact-name collisions — a handful at most).
 *  B1 asserts INCLUSION only: that the exact app
 *  is scored. The crowning (tier 0, index 0) is
 *  the core tier's claim (Block B3) — the two are
 *  kept separate in the tests, as the audit ruled. */
fun exactCapBypassCandidates(
        apps: List<AppEntry>,
        counts: Map<String, Int>,
        pinnedPackages: Set<String>,
        query: String,
        base: List<PredictiveCandidate>):
        List<PredictiveCandidate> {
    val queryTokens = PredictiveSearch.foldedTokens(
        query)
    if (queryTokens.isEmpty()) return emptyList()
    val included = base.mapTo(mutableSetOf()) { it.id }
    return apps.filter { app ->
        "app:" + app.packageName !in included &&
            PredictiveSearch.foldedTokens(app.label) ==
                queryTokens
    }.map { appPredictiveCandidate(it, counts,
        pinnedPackages) }
}

/** v222 (Block B2 — Play Store search row): the
 *  row's trigger is the tier brick's core
 *  predicate and NOTHING host-local: all five
 *  audit conditions live in StoreTrigger.evaluate
 *  (typed query; no installed exact match against
 *  the FULL installed list; no installed strong
 *  name match — with the HQ-ruled single-char
 *  grid-semantics clause Engine folded in; no
 *  describe-it hit, computed here from the
 *  surface's own describeConceptsFor; 1–4
 *  tokens). The host contributes only its full
 *  installed label list and its describe verdict. */
fun playStoreRowVisible(query: String,
                        installedLabels: List<String>):
        Boolean =
    StoreTrigger.evaluate(query, installedLabels,
        hasDescribeHit = describeConceptsFor(query)
            .isNotEmpty())

/** The Play row's links: the SEARCH form for the
 *  typed name, never a details/package form (the
 *  direct-listing variant stays dropped — Barney,
 *  27 Dec 17:49). market:// first, the Play web
 *  search as fallback; the caller walks them in
 *  submitGoogle's try-chain style. */
fun playStoreSearchLink(name: String): String =
    "market://search?q=" +
        java.net.URLEncoder.encode(name, "UTF-8") +
        "&c=apps"

fun playStoreWebSearchLink(name: String): String =
    "https://play.google.com/store/search?q=" +
        java.net.URLEncoder.encode(name, "UTF-8") +
        "&c=apps"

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
