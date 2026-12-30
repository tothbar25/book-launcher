package com.walhsys.foldduo

import android.content.Context
import com.walhsys.bookcore.intentsearch.CooldownTracker
import com.walhsys.bookcore.intentsearch.EngineRequest
import com.walhsys.bookcore.intentsearch.EngineTransport
import com.walhsys.bookcore.intentsearch.IntentEvaluation
import com.walhsys.bookcore.intentsearch.IntentScorer
import com.walhsys.bookcore.intentsearch.IntentSearchEngine
import com.walhsys.bookcore.intentsearch.IntentSearchSettings
import com.walhsys.bookcore.intentsearch.PROBE_USER_AGENT
import com.walhsys.bookcore.intentsearch.ProfileIntentScorer
import com.walhsys.bookcore.intentsearch.RawResponse
import com.walhsys.bookcore.search.ContentClassifier
import com.walhsys.bookcore.sync.knownConceptIds
import com.walhsys.bookcore.search.PageText
import java.net.HttpURLConnection
import java.net.URL

/**
 * v216 (Intent Search integration — Step 2, Launcher):
 * the app-side plumbing for the shared Intent Search
 * core (ecosystem/shared-core/kotlin/intent-search,
 * consumed as shipped, no fork). This file holds only
 * what the core deliberately leaves to the app: the
 * HTTP transport, the process-wide engine instance
 * (cooldown state lives here, per the core's design),
 * the settings bridge, and the Launcher's Intent
 * scorer.
 *
 * Panel per Option C of record (Decision 4): the
 * default panel is DuckDuckGo + Bing only; Qwant is
 * an opt-in whose SUCCESS_UNVERIFIED status the
 * settings surface shows from the module's own model;
 * the third seat stays [com.walhsys.bookcore
 * .intentsearch.PendingThirdSeat] — pending, filled
 * only by an on-device re-probe at verdict time.
 *
 * Private mode: the fan-out runs ONLY in the Search
 * overlay's provider mode, and the device mode never
 * calls the engine at all — zero fetches. (The core's
 * own privateMode hard gate is exercised by the
 * module's test suite.)
 *
 * Launcher flavour (Decision 3): on-device results
 * (apps, contacts, files, predictive) stay the
 * overlay's primary list — the Launcher weights
 * apps/actions higher by construction; the web list
 * itself is the module's consensus + Intent re-rank.
 */

/** Plain HttpURLConnection transport: a normal
 *  browser-like GET to the engine's own endpoint,
 *  body capped so a hostile page cannot balloon
 *  memory. Runs on the fan-out's worker threads. */
class HttpEngineTransport : EngineTransport {
    override fun fetch(request: EngineRequest):
            RawResponse {
        val conn = URL(request.url)
            .openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "GET"
            conn.connectTimeout = 6_000
            conn.readTimeout = 6_000
            conn.instanceFollowRedirects = true
            for ((k, v) in request.headers)
                conn.setRequestProperty(k, v)
            if (conn.getRequestProperty("User-Agent")
                == null)
                conn.setRequestProperty("User-Agent",
                    PROBE_USER_AGENT)
            val status = conn.responseCode
            val stream = if (status in 200..299)
                conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader(
                Charsets.UTF_8)?.use { reader ->
                val sb = StringBuilder()
                val buf = CharArray(8192)
                var total = 0
                while (true) {
                    val n = reader.read(buf)
                    if (n < 0) break
                    total += n
                    if (total > 512_000) break
                    sb.append(buf, 0, n)
                }
                sb.toString()
            } ?: ""
            return RawResponse(status, body)
        } finally {
            conn.disconnect()
        }
    }
}

/** Every engine id a cooldown can ever be recorded
 *  for: the default panel, the opt-ins, and the
 *  pending-seat candidates (harmless superset — a
 *  snapshot line for an engine that never cooled
 *  down is simply absent). */
val COOLDOWN_ENGINE_IDS: List<String> =
    IntentSearchSettings.DEFAULT_PANEL +
        IntentSearchSettings.OPT_IN_ENGINES +
        listOf("mojeek")

/** The persisted form of the cooldown deadlines:
 *  "engineId=untilMs" pairs joined by ';' — the
 *  peer-endpoints shape. Pure; executed by
 *  V230Test. */
fun cooldownSnapshotToString(
        snapshot: Map<String, Long>): String =
    snapshot.entries
        .sortedBy { it.key }
        .joinToString(";") { "${it.key}=${it.value}" }

fun cooldownSnapshotFromString(text: String):
        Map<String, Long> =
    text.split(";").filter { it.isNotBlank() }
        .mapNotNull { part ->
            val kv = part.split("=", limit = 2)
            if (kv.size != 2) null
            else kv[1].toLongOrNull()
                ?.let { kv[0] to it }
        }.toMap()

/** Read a tracker's live deadlines into a snapshot,
 *  keeping only deadlines still in the future at
 *  [nowMs]. Pure over the tracker; executed by
 *  V230Test. */
fun cooldownSnapshot(tracker: CooldownTracker,
                     engineIds: List<String>,
                     nowMs: Long): Map<String, Long> =
    engineIds.mapNotNull { id ->
        val until = tracker.cooldownUntilMs(id)
        if (until > nowMs) id to until else null
    }.toMap()

/** Restore a persisted snapshot into a tracker
 *  (the core's restoreCooldownUntil decides what
 *  still binds: past deadlines are no-ops, a
 *  restore never shortens a longer live one).
 *  Executed by V230Test. */
fun restoreCooldownSnapshot(
        tracker: CooldownTracker,
        snapshot: Map<String, Long>) {
    for ((id, until) in snapshot)
        tracker.restoreCooldownUntil(id, until)
}

/** The one process-wide engine + cooldown tracker.
 *  v216–v229 the tracker was per-process bookkeeping
 *  only (slice 1's honesty condition 2: cooldowns
 *  reset on process death). v230 (Slice 2) persists
 *  the deadlines in the sync store and restores
 *  them through [restoreCooldowns] — the tracker
 *  itself stays the single writer of what "cooling
 *  down" means; the store only carries its
 *  deadlines across a death. */
object IntentSearchRuntime {
    private val cooldowns = CooldownTracker()
    val engine = IntentSearchEngine(
        HttpEngineTransport(), cooldowns)

    @Volatile private var cooldownsRestored = false

    /** Restore the persisted cooldown deadlines
     *  once per process, before the first search.
     *  Idempotent; a later call never re-applies a
     *  stale snapshot over live state. */
    fun restoreCooldowns(store: BookSyncStore) {
        if (cooldownsRestored) return
        synchronized(this) {
            if (cooldownsRestored) return
            restoreCooldownSnapshot(cooldowns,
                cooldownSnapshotFromString(
                    store.searchCooldowns))
            cooldownsRestored = true
        }
    }

    /** Persist the tracker's live deadlines after
     *  a search settles. Cheap and total: the whole
     *  snapshot is rewritten from the tracker, so a
     *  deadline the tracker cleared (an engine
     *  answered) disappears from the store too. */
    fun persistCooldowns(store: BookSyncStore) {
        store.searchCooldowns =
            cooldownSnapshotToString(
                cooldownSnapshot(cooldowns,
                    COOLDOWN_ENGINE_IDS,
                    System.currentTimeMillis()))
    }

    /** The module settings from the user's choices.
     *  The fallback is the user's chosen provider
     *  (Addendum S: explicit choice, else the adopted
     *  sibling default) — with NO choice anywhere
     *  there is no fallback, and nothing here invents
     *  one (no Google default). */
    fun settings(prefs: Prefs): IntentSearchSettings =
        IntentSearchSettings(
            optedInEngineIds = prefs.intentSearchOptIns,
            fallbackProviderId =
                if (prefs.hasExplicitSearchProvider() ||
                    !prefs.adoptedSearchProvider
                        .isNullOrBlank())
                    prefs.searchProvider
                else null)
}

/** Display names for the opt-in engines (proper
 *  nouns, from the module's settings model). */
val INTENT_SEARCH_OPT_IN_NAMES: Map<String, String> =
    mapOf("qwant" to "Qwant", "ecosia" to "Ecosia",
        "brave" to "Brave", "yahoo" to "Yahoo")

/** The Launcher's Intent scorer: each merged result
 *  is classified on-device (title + snippet through
 *  the shared ContentClassifier — the text never
 *  leaves the phone), its concept ids filled in, and
 *  the fleet concept profile scores it via the
 *  module's own ProfileIntentScorer. Unlabelled
 *  results get no boost and no suppression — the
 *  Intent Engine does not guess.
 *
 *  v230 (Slice 2, S3b): BEFORE the learned profile
 *  is consulted, the explicit-feedback gate runs
 *  (FeedbackLauncher.searchSuppression): the
 *  fleet's folded FeedbackCore acts plus this
 *  device's local host sets. A result the user
 *  vetoed — by host or by concept, on any fleet
 *  app whose word reached this phone — is withheld
 *  no matter what the learned profile would have
 *  scored it. The profile gate inside the delegate
 *  still runs for everything the explicit gate
 *  passes: the two are unioned, never alternatives. */
fun launcherIntentScorer(context: Context):
        IntentScorer {
    val profile = LearningStore.mergedProfile(context)
    val labels = knownConceptIds().associateWith {
        conceptDisplayName(it) }
    val delegate = ProfileIntentScorer(profile, labels)
    val syncStore = BookSyncStore(context)
    // v233: the gate's state is the combined state —
    // the plain fold's non-concept acts plus the
    // UNIFIED concept fold over the merged
    // profile's own snapshot list (see
    // FeedbackLauncher.searchFeedbackState).
    val feedback = searchFeedbackState(syncStore,
        LearningStore.profileSnapshots(context))
    val localDontSuggest = syncStore.suppressedHosts
    val localNotNow = syncStore.notNowHosts
    return IntentScorer { result, nowMs ->
        val classified = ContentClassifier.classify(
            PageText(title = result.title,
                bodyText = result.snippet))
            .map { it.id }.toSet()
        val conceptIds = result.conceptIds + classified
        val veto = searchSuppression(feedback,
            localDontSuggest, localNotNow, conceptIds,
            searchHostOf(result.url), nowMs)
        if (veto != null)
            IntentEvaluation(suppression = veto)
        else if (conceptIds.isEmpty())
            IntentEvaluation()
        else delegate.evaluate(
            result.copy(conceptIds = conceptIds), nowMs)
    }
}
