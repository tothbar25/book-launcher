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

/** The one process-wide engine + cooldown tracker
 *  (the core's state model: cooldowns are per-process
 *  bookkeeping, not persisted). */
object IntentSearchRuntime {
    private val cooldowns = CooldownTracker()
    val engine = IntentSearchEngine(
        HttpEngineTransport(), cooldowns)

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
 *  Intent Engine does not guess. */
fun launcherIntentScorer(context: Context):
        IntentScorer {
    val profile = LearningStore.mergedProfile(context)
    val labels = knownConceptIds().associateWith {
        conceptDisplayName(it) }
    val delegate = ProfileIntentScorer(profile, labels)
    return IntentScorer { result, nowMs ->
        val classified = ContentClassifier.classify(
            PageText(title = result.title,
                bodyText = result.snippet))
            .map { it.id }.toSet()
        if (classified.isEmpty() &&
            result.conceptIds.isEmpty())
            IntentEvaluation()
        else delegate.evaluate(
            result.copy(conceptIds =
                result.conceptIds + classified), nowMs)
    }
}
