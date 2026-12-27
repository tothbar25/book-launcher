package com.walhsys.foldduo

import com.walhsys.bookcore.intent.ContributionBrain
import com.walhsys.bookcore.intent.ConceptMerge
import com.walhsys.bookcore.intent.IntentSurface
import com.walhsys.bookcore.intent.IntentTimeBucket
import com.walhsys.bookcore.search.PredictionKind
import com.walhsys.bookcore.search.PredictiveCandidate
import com.walhsys.bookcore.search.PredictiveContext
import com.walhsys.bookcore.search.PredictiveReason
import com.walhsys.bookcore.search.PredictiveSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v218 — six sections, each with its own
 *  executing tests (the build-consolidation
 *  rule: separately reported, separately
 *  tested).
 *
 *  S1 (lead) — the landing-handoff
 *  insurance, from the post-close touch-
 *  block trace (audits/launcher-capsule-
 *  postclose-touch-block-trace-2026-12-27):
 *  after the X close, executeLandingHandoff
 *  armed the full-screen sheet's retirement
 *  on the presented signal alone, with NO
 *  frame-beat fallback (its two siblings
 *  both carry one), and the incoming Mini
 *  branch's witness provokes no fresh
 *  report at that beat — so the touchable
 *  sheet stood over the app for the whole
 *  Mini dwell and only the Pancake
 *  command's flush released it. Executed
 *  below: the trace's scripted episode over
 *  the production route + the production
 *  CapsulePresentBeforeRemove core + the
 *  production CapsuleLandingFrameBeat
 *  decision the host now posts its beats
 *  through (the fake witness models the
 *  warm branch: reports once BEFORE the
 *  arm, never after). The host posting
 *  itself (a Service's postOnAnimation)
 *  cannot run in this harness and is
 *  pinned structurally, labelled as a pin.
 *  On v217 this episode cannot be stated:
 *  the landing segment of f22db88 carries
 *  no frame-beat releaser at all (verified
 *  against that source), so after the arm
 *  the core stays armed until the flush —
 *  the episode's beat-2 retirement
 *  assertion is exactly what v217 fails.
 *
 *  S2 — the shared PredictiveSearch core
 *  AS AMENDED (Dept: Intent Engine & Rust
 *  Core's 00:29 ruling: guarded reverse-
 *  prefix) adopted as shipped from the
 *  shared-core tree — the Launcher
 *  compiles those sources directly, no
 *  fork, no local edit. Executed below
 *  through the production core's predict:
 *  the filmed "xbo" -> "X" row is closed,
 *  and the ruling's genuine stems still
 *  match at prefix grade. (The core's own
 *  golden vectors, P11–P14 included, are
 *  re-run separately by run-vectors.sh.)
 *
 *  S3 — chunked sibling publish + append
 *  order (sync diversion audit §6 item 2):
 *  the pure chunk planner executed over
 *  synthetic sizes; the publish path's
 *  build -> plan -> commit -> broadcast
 *  ordering pinned on the source (the
 *  Android-bound broadcast itself cannot
 *  run here).
 *
 *  S4 — Throwable coverage (vault-unlock
 *  crash trace candidate 2): the receiver
 *  main-thread frame, SyncAppService
 *  .onTransact, and SyncProvider.call's
 *  hello/prove/ping branches are Android-
 *  bound (Parcel / Bundle / provider
 *  plumbing) and cannot execute in this
 *  harness; they are covered by
 *  construction and pinned structurally,
 *  labelled as pins — stated honestly in
 *  the HANDOVER.
 *
 *  S5 — predicted rows: no dead taps +
 *  honest reasons (dead-taps trace
 *  2026-12-27; decision (a) RULED by
 *  Barney 27 Dec 10:12 — concept tap =
 *  SEARCH EXECUTION; decision (b) ruled
 *  by HQ — the core owns the completion-
 *  equality exclusion and reason ordering,
 *  NOT duplicated here). Executed below:
 *  the production pick decision
 *  (predictionPickEffect / conceptSearch
 *  Text / predictionRowTitle /
 *  predictiveReasonText) over the filmed
 *  cases. The handler wiring is pinned,
 *  labelled. The amended core had NOT
 *  landed in the shared tree when this
 *  section was first built; the amended
 *  core then SHIPPED (PREDICTIVE-REASONS-
 *  HANDOVER, 27 Dec 11:08) and this build
 *  ADOPTS it as shipped — the same core
 *  version S2 adopts (one core in the
 *  build): contribution-order reasons,
 *  same-match mutual exclusion, equality
 *  completions excluded at emission, and
 *  the adapter contract (render
 *  reasons[0] only) that the first-phrase
 *  rendering here already implements.
 *  The handler's NoEffect floor stays as
 *  defence in depth. Engine's follow-up
 *  (proper-prefix completions excluded at
 *  emission — the backwards-rewrite case)
 *  landed at 11:10, BEFORE this adoption
 *  froze, as ONE unified rule with the
 *  equality exclusion (a completion is
 *  emitted only if it strictly extends
 *  the typed query), and is adopted with
 *  the same core (executed below).
 *  Engine froze its P20 scenario at
 *  11:25 with exactly the values this
 *  adoption verified independently
 *  (compl.gameplayvideos,app.game /
 *  3.0,2.4); the shared vector check is
 *  green at 57 predictive outputs.
 *  Decision (b) is complete in both
 *  halves; no core piece is outstanding. */
class V218Test {

    private val t0 = 1_767_000_000_000L

    // ---------- S1: the landing episode ----------

    private fun key(
            kind: CapsuleWindowKind,
            sheet: Boolean =
                kind == CapsuleWindowKind.Expanded,
            miniWidthDp: Float = 92f,
            anchorPx: Int = 100,
            islandLeft: Boolean = false):
            CapsuleGeometryKey =
        CapsuleGeometryKey(kind, sheet, false,
            miniWidthDp, anchorPx, 400, 800,
            false, islandLeft)

    /** The trace's scripted executor episode:
     *  fake warm-branch witness (reports once
     *  pre-arm, never post-arm) -> Expanded
     *  -> Mini latch -> LandingHandoff ->
     *  execute with no post-arm witness ->
     *  two frame beats -> retirement issued;
     *  then the Pancake latch's flush must
     *  find NOTHING armed (on v217 the flush
     *  was the releaser — the filmed
     *  fingerprint this test now forbids). */
    @Test fun landingFallbackRetiresTheSheetWithinTwoBeats() {
        val expanded = key(CapsuleWindowKind.Expanded)
        val mini = key(CapsuleWindowKind.Mini)
        val pancake = key(CapsuleWindowKind.Pancake)
        assertEquals(CapsuleWindowRoute.LandingHandoff,
            capsuleWindowRoute(expanded, mini,
                standingAlive = true,
                standingPresents = false))

        val core = CapsulePresentBeforeRemove()
        // The warm branch's one report lands
        // BEFORE the arm: consumed as a stored
        // witness only — it issues nothing.
        assertFalse(core.onPresented())
        assertFalse(core.isArmed)

        // The landing executes: the host arms
        // the core and posts the fallback beats
        // on the incoming standing window.
        core.arm()
        val beat = CapsuleLandingFrameBeat()
        var retiredBy: String? = null
        // Beat 1: too early — the sheet is
        // still (correctly) up, the core still
        // armed.
        assertFalse(beat.onBeat(core,
            pairMatches = true))
        assertTrue(core.isArmed)
        // Beat 2: the fallback completes the
        // handoff — the sheet retires NOW, at
        // the landing, not at the pancake.
        if (beat.onBeat(core, pairMatches = true))
            retiredBy = "framebeat"
        assertEquals("framebeat", retiredBy)
        assertFalse(core.isArmed)

        // The Mini dwell begins with the sheet
        // already retired (the fix's
        // invariant). The Pancake latch then
        // arrives (a SmallHandoff) and its
        // flush finds nothing armed.
        assertEquals(CapsuleWindowRoute.SmallHandoff,
            capsuleWindowRoute(mini, pancake,
                standingAlive = true,
                standingPresents = true))
        assertFalse(core.flush())
    }

    /** Regression row: a post-arm witness
     *  still wins at "presented", and the
     *  fallback afterwards is a no-op — the
     *  core disarms exactly once. */
    @Test fun landingPresentedSignalStillWins() {
        val core = CapsulePresentBeforeRemove()
        val beat = CapsuleLandingFrameBeat()
        core.arm()
        assertTrue(core.onPresented())
        assertFalse(core.isArmed)
        assertFalse(beat.onBeat(core,
            pairMatches = true))
        assertFalse(beat.onBeat(core,
            pairMatches = true))
        assertFalse(core.flush())
    }

    /** Beats posted for a DIFFERENT pair
     *  (a superseded landing) never touch
     *  the core: the armed handoff survives
     *  them and its own releasers still own
     *  it — here the flush, standing in for
     *  the superseding beat. */
    @Test fun landingFallbackIgnoresBeatsForAnotherPair() {
        val core = CapsulePresentBeforeRemove()
        val beat = CapsuleLandingFrameBeat()
        core.arm()
        assertFalse(beat.onBeat(core,
            pairMatches = false))
        assertFalse(beat.onBeat(core,
            pairMatches = false))
        assertFalse(beat.onBeat(core,
            pairMatches = false))
        assertTrue(core.isArmed)
        assertTrue(core.flush())
        assertFalse(core.isArmed)
    }

    private fun overlaySource(): String {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        return java.io.File(dir,
            "IslandOverlay.kt").readText()
    }

    private fun segment(
            src: String, from: String,
            to: String): String {
        val start = src.indexOf(from)
        assertTrue("missing: $from", start >= 0)
        val end = src.indexOf(to, start + 10)
        assertTrue("missing: $to", end > start)
        return src.substring(start, end)
    }

    /** PIN (labelled): the host's landing
     *  executor carries the fallback — it
     *  arms the shared core, posts the beats
     *  through the production seam, and can
     *  complete at "framebeat". (Against the
     *  v217 source at f22db88 this segment
     *  contains no postOnAnimation at all —
     *  the absence the trace convicted.) */
    @Test fun pinLandingExecutorCarriesTheFrameBeatFallback() {
        val landing = segment(overlaySource(),
            "fun executeLandingHandoff",
            "fun executeSmallHandoff")
        assertTrue(landing.contains(
            "presentBeforeRemove.arm()"))
        assertTrue(landing.contains(
            "CapsuleLandingFrameBeat()"))
        assertTrue(landing.contains(
            "postOnAnimation"))
        assertTrue(landing.contains(
            "completeHandoff(\"framebeat\")"))
        assertTrue(landing.contains(
            "handoffPresentedView ==="))
    }

    // ---------- S2: guarded reverse-prefix ----------

    private fun candidate(id: String,
                          label: String,
                          words: String) =
        PredictiveCandidate(
            id = id, label = label,
            kind = PredictionKind.DESTINATION,
            conceptIds = emptySet(),
            uses = 0, lastUsedAtMs = t0,
            matchWords = words)

    private fun predictCold(
            prefix: String,
            candidates: List<PredictiveCandidate>) =
        PredictiveSearch.predict(prefix, candidates,
            ConceptMerge.merge(
                ContributionBrain.PERSONAL,
                emptyList(), t0),
            PredictiveContext(
                surface = IntentSurface.SLAB,
                timeBucket = IntentTimeBucket.MORNING,
                weekend = false, nowMs = t0))

    /** The filmed row, closed: "xbo" no
     *  longer earns the one-letter app "X" a
     *  prefix-grade match — and the ruling's
     *  other guarded-out fragments ("go" for
     *  "google", "app" for "application")
     *  earn nothing either. */
    @Test fun reversePrefixGuardClosesTheFilmedRow() {
        assertTrue(predictCold("xbo",
            listOf(candidate("app:x", "X", "x")))
            .isEmpty())
        assertTrue(predictCold("google",
            listOf(candidate("app:go", "Go", "go")))
            .isEmpty())
        assertTrue(predictCold("application",
            listOf(candidate("app:app", "App",
                "app"))).isEmpty())
    }

    /** The genuine stems the branch exists
     *  for still match at PREFIX grade:
     *  photos -> Photo, facebook -> Face,
     *  training -> Train. */
    @Test fun genuineStemsStillMatchAtPrefix() {
        val cases = listOf(
            Triple("photos", "app:photo", "Photo"),
            Triple("facebook", "app:face", "Face"),
            Triple("training", "app:train", "Train"))
        for ((typed, id, label) in cases) {
            val out = predictCold(typed,
                listOf(candidate(id, label,
                    label.lowercase())))
            assertEquals("typed $typed", 1, out.size)
            assertEquals(id, out[0].candidateId)
            assertTrue("$typed reasons ${out[0].reasons}",
                PredictiveReason.PREFIX in
                    out[0].reasons)
        }
    }

    // ---------- S3: chunked publish + append order ----------

    /** The length model: envelope + base64
     *  of (payload + the 16-byte GCM tag),
     *  4 chars per 3 bytes rounded up.
     *  v222 RE-ORACLE (disclosed in the v222
     *  HANDOVER): the v218 local length function
     *  (syncPackageTextLength) was retired with
     *  the char-cap planner; the core's
     *  estimatePackageChars is the same model
     *  with the header allowance as a named
     *  constant (16,000) instead of a per-call
     *  envelope argument, and parcelBytes is
     *  the parcel-byte measure the adoption
     *  adds. The base64 arithmetic pinned here
     *  is byte-identical to the v218 pins. */
    @Test fun packageTextLengthMatchesEnvelopeMath() {
        assertEquals(16_000 + 24,
            com.walhsys.bookcore.sync
                .estimatePackageChars(0))
        assertEquals(16_000 + 24,
            com.walhsys.bookcore.sync
                .estimatePackageChars(2))
        assertEquals(16_000 + 28,
            com.walhsys.bookcore.sync
                .estimatePackageChars(3))
        assertEquals(2L * 3 + 2_048L,
            com.walhsys.bookcore.sync
                .parcelBytes("abc"))
    }

    /** Chunk planning over whole updates:
     *  everything that fits travels in one
     *  group; a set that does not fit splits
     *  at update boundaries, every group in
     *  cap; records are never split.
     *  v222 RE-ORACLE (disclosed in the v222
     *  HANDOVER): planSyncPublishChunks was
     *  retired with the char-cap planner; the
     *  core's planChunks plans against the
     *  parcel-byte budget (PublishCore). TWO
     *  deliberate behaviour changes ride with
     *  the adoption and are pinned here in
     *  their new form: (1) a single update too
     *  large for any package is NO LONGER a
     *  refused plan (null — the old refusal
     *  silently stranded the whole publish);
     *  it travels alone, over budget, and is
     *  REPORTED via oversizedChunkGroups;
     *  (2) an empty publish plans as ONE
     *  empty group (the have-only package),
     *  not zero groups. */
    @Test fun chunkPlannerGroupsWholeUpdatesInCap() {
        val fixed = 200
        // Small set: one group, all indices,
        // in order.
        assertEquals(listOf(listOf(0, 1, 2)),
            com.walhsys.bookcore.sync.planChunks(
                intArrayOf(1_000, 2_000, 1_500),
                fixed))
        // A set whose first two updates fit a
        // parcel but all three do not: the
        // split lands on the update boundary.
        assertEquals(listOf(listOf(0, 1),
            listOf(2)),
            com.walhsys.bookcore.sync.planChunks(
                intArrayOf(60_000, 60_000, 60_000),
                fixed))
        // A single update too large for any
        // package: its own group, travelling
        // alone over budget — and reported.
        assertEquals(listOf(listOf(0)),
            com.walhsys.bookcore.sync.planChunks(
                intArrayOf(500_000), fixed))
        assertEquals(listOf(0),
            com.walhsys.bookcore.sync
                .oversizedChunkGroups(
                    intArrayOf(500_000), fixed))
        // An empty publish plans as one empty
        // group (the have-only package).
        assertEquals(listOf(emptyList<Int>()),
            com.walhsys.bookcore.sync.planChunks(
                IntArray(0), fixed))
    }

    private fun syncSource(): String {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        return java.io.File(dir,
            "SyncLauncher.kt").readText()
    }

    /** PIN (labelled): the publish path's
     *  order — speculative build, chunk
     *  plan, commit, broadcast — and no
     *  appendSyncUpdates anywhere in it
     *  (the v217 order appended before the
     *  cap check; that is the wart the
     *  audit convicted). */
    @Test fun pinPublishDecidesCapBeforeCommit() {
        val src = syncSource()
        val start = src.indexOf(
            "fun publishSyncToBrowser")
        assertTrue(start >= 0)
        val end = src.indexOf(
            "fun revokePairedDevice", start)
        assertTrue(end > start)
        val publish = src.substring(start, end)
        assertFalse(publish.contains(
            "appendSyncUpdates"))
        // The publish body branches (single
        // package vs chunked), each branch
        // committing only after its sendable
        // outcome is known: the build comes
        // first, EVERY commit follows the
        // build, the chunk plan precedes the
        // chunked branch's commit (the last
        // commit in the body), and the
        // broadcast follows it.
        val build = publish.indexOf(
            "buildSyncUpdates")
        // v222 RE-ORACLE (disclosed in the v222
        // HANDOVER): the retired char planner's
        // name gives way to the core planner the
        // Step-5 adoption calls; the pinned ORDER
        // is unchanged — build, plan, the single
        // commit, broadcast — and the gate stamp
        // now provably follows the broadcast.
        val plan = publish.indexOf(
            "planChunks")
        val firstCommit = publish.indexOf(
            "commitSyncUpdates")
        val lastCommit = publish.lastIndexOf(
            "commitSyncUpdates")
        val send = publish.indexOf("sendBroadcast")
        val stamp = publish.indexOf(
            "store.lastPublishHash = hash")
        assertTrue(build >= 0 &&
            firstCommit > build &&
            plan > build && lastCommit > plan &&
            send > lastCommit && stamp > send)
    }

    // ---------- S4: Throwable coverage (pins) ----------

    private fun countOccurrences(
            text: String, needle: String): Int {
        var count = 0
        var at = text.indexOf(needle)
        while (at >= 0) {
            count++
            at = text.indexOf(needle, at + 1)
        }
        return count
    }

    /** PIN (labelled — the binder frame is
     *  Android-bound and cannot execute
     *  here): onTransact's catches are
     *  Throwable-wide, including the inner
     *  reply-repair catch; no Exception-only
     *  catch remains in the frame. */
    @Test fun pinOnTransactCatchesThrowable() {
        val src = syncSource()
        val seg = segment(src,
            "override fun onTransact",
            "override fun onBind")
        assertTrue(countOccurrences(seg,
            "catch (e: Throwable)") >= 1)
        assertTrue(seg.contains(
            "catch (ignored: Throwable)"))
        assertFalse(seg.contains(
            "catch (e: Exception)"))
    }

    /** PIN (labelled): SyncProvider.call —
     *  hello, prove AND ping all answer
     *  under Throwable-wide catches (ping
     *  caught nothing before v218); no
     *  Exception-only catch remains in the
     *  call body. */
    @Test fun pinProviderCallCatchesThrowable() {
        val src = syncSource()
        val seg = segment(src,
            "override fun call(method: String",
            "override fun query(")
        assertTrue(countOccurrences(seg,
            "catch (e: Throwable)") >= 3)
        assertFalse(seg.contains(
            "catch (e: Exception)"))
    }

    // ---------- S5: predicted rows — no dead taps ----------

    private fun prediction(
            candidateId: String, label: String,
            kind: PredictionKind,
            reasons: List<PredictiveReason> =
                emptyList(),
            matched: List<String> = emptyList()) =
        com.walhsys.bookcore.search.Prediction(
            candidateId = candidateId, label = label,
            kind = kind, score = 2.4, confidence = 0.5,
            reasons = reasons,
            matchedConceptIds = matched)

    /** The previously dead case, executed: a
     *  concept tap at the query EQUAL to its
     *  canonical word ("game" -> concept
     *  "Games") now EXECUTES a search for
     *  that word through the submit path —
     *  an effect that does not depend on the
     *  query changing. The same holds from
     *  "gameplay" (where v217 rewrote the
     *  query BACKWARD to "game"). */
    @Test fun conceptTapExecutesSearchEvenAtCanonicalWord() {
        val games = prediction("concept:games",
            "Games", PredictionKind.CONCEPT,
            matched = listOf("games"))
        // v219 (T2-B, Route B adopted; the Route
        // A interim never shipped): the executed
        // term is the record's curated
        // searchPhrase — "games" for the games
        // concept — not the v218 chain's first
        // vocabulary word ("game") and not the
        // bare label.
        assertEquals("games", conceptSearchText(games))
        assertEquals(
            PredictionPickEffect.ExecuteSearch("games"),
            predictionPickEffect(games, "game"))
        assertEquals(
            PredictionPickEffect.ExecuteSearch("games"),
            predictionPickEffect(games, "gameplay"))
        assertEquals(
            PredictionPickEffect.ExecuteSearch("games"),
            predictionPickEffect(games, ""))
        val gamingNews = prediction(
            "concept:gaming-news", "Gaming news",
            PredictionKind.CONCEPT,
            matched = listOf("gaming-news"))
        assertEquals(
            PredictionPickEffect.ExecuteSearch("gaming news"),
            predictionPickEffect(gamingNews, "game"))
    }

    /** Completions stay rewrites — and a
     *  completion equal to the query is a
     *  NoEffect (the handler counts nothing
     *  and folds nothing for it), never a
     *  silent counted no-op. Destinations
     *  navigate. */
    @Test fun completionAndDestinationEffects() {
        val games = prediction("compl:games",
            "Games", PredictionKind.COMPLETION)
        assertEquals(
            PredictionPickEffect.RewriteQuery("games"),
            predictionPickEffect(games, "game"))
        val game = prediction("compl:game",
            "Game", PredictionKind.COMPLETION)
        assertEquals(
            PredictionPickEffect.NoEffect,
            predictionPickEffect(game, "game"))
        assertEquals(
            PredictionPickEffect.Navigate,
            predictionPickEffect(
                prediction("app:com.x", "X",
                    PredictionKind.DESTINATION),
                "game"))
    }

    /** The duplicate-label case from
     *  Barney's screenshots cannot render
     *  as it did: the concept "Games" row
     *  shows the text its tap searches for;
     *  the completion "Games" row shows the
     *  query it completes to. Different
     *  titles, legible behaviours. */
    @Test fun duplicateLabelsRenderDifferently() {
        val concept = prediction("concept:games",
            "Games", PredictionKind.CONCEPT,
            matched = listOf("games"))
        val completion = prediction("compl:games",
            "Games", PredictionKind.COMPLETION)
        // v219 (T2-B): the title follows the
        // executed term automatically — the
        // concept row promises its searchPhrase.
        assertEquals("Games → games",
            predictionRowTitle(concept))
        assertEquals("games",
            predictionRowTitle(completion))
        assertTrue(predictionRowTitle(concept) !=
            predictionRowTitle(completion))
        // Destinations keep their plain label.
        assertEquals("X", predictionRowTitle(
            prediction("app:com.x", "X",
                PredictionKind.DESTINATION)))
    }

    /** One phrase, never a stack: the
     *  filmed stacking case (EXACT + CONCEPT
     *  + INTEREST on one row) renders
     *  exactly the core's first phrase; a
     *  concept-only row renders its one
     *  concept phrase. No local priority
     *  table exists — the renderer takes
     *  the core's emission order as-is. */
    @Test fun reasonLineIsExactlyOnePhrase() {
        val stacked = prediction("concept:gaming-news",
            "Gaming news", PredictionKind.CONCEPT,
            reasons = listOf(PredictiveReason.EXACT,
                PredictiveReason.CONCEPT,
                PredictiveReason.INTEREST),
            matched = listOf("gaming-news"))
        assertEquals("Matches what you typed",
            predictiveReasonText(stacked))
        assertFalse(predictiveReasonText(stacked)
            .contains("·"))
        val conceptOnly = prediction(
            "concept:gaming-news", "Gaming news",
            PredictionKind.CONCEPT,
            reasons = listOf(PredictiveReason.CONCEPT),
            matched = listOf("gaming-news"))
        assertEquals("Matches Gaming news",
            predictiveReasonText(conceptOnly))
    }

    /** The amended core, adopted as shipped
     *  (PREDICTIVE-REASONS-HANDOVER): at
     *  query "game" the equality completion
     *  "Game" is excluded AT EMISSION (the
     *  row is never offered), "Gameplay"
     *  still completes, and the concept
     *  candidate built the adapter's way
     *  carries the text reason ALONE —
     *  the same-match CONCEPT reason is
     *  excluded by the core, and reasons
     *  arrive in contribution order, so
     *  reasons[0] is the strongest. */
    @Test fun amendedCoreExcludesEqualityCompletionAndSameMatchReason() {
        fun cand(id: String, label: String,
                 kind: PredictionKind,
                 words: String) =
            PredictiveCandidate(
                id = id, label = label, kind = kind,
                conceptIds = setOf("games"),
                uses = 0, lastUsedAtMs = t0,
                matchWords = words)
        val out = predictCold("game", listOf(
            cand("concept:games", "Games",
                PredictionKind.CONCEPT,
                "game games play"),
            cand("compl:game", "Game",
                PredictionKind.COMPLETION, "game"),
            cand("compl:gameplay", "Gameplay",
                PredictionKind.COMPLETION,
                "gameplay")))
        val ids = out.map { it.candidateId }
        assertFalse(ids.contains("compl:game"))
        assertTrue(ids.contains("compl:gameplay"))
        val conceptRow = out.first {
            it.candidateId == "concept:games" }
        // The same-match property: the text
        // reason stands FIRST (strongest
        // contribution) and CONCEPT — the
        // same match named twice — is gone.
        // (Standing signals like RECENT may
        // legitimately follow; the core's
        // P16 vector pins the exact-list form
        // under its own fixture.)
        assertEquals(PredictiveReason.EXACT,
            conceptRow.reasons.first())
        assertFalse(PredictiveReason.CONCEPT in
            conceptRow.reasons)
    }

    /** Engine's follow-up, adopted with
     *  the same core (HQ ruling extending
     *  (b); the core's P20 scenario): at
     *  query "gameplay" the completion
     *  "Game" — a proper prefix of the
     *  query, which would rewrite the
     *  query BACKWARDS — is excluded at
     *  emission; a completion extending
     *  the query and a DESTINATION bearing
     *  the same prefix label still emit. */
    @Test fun amendedCoreExcludesProperPrefixCompletions() {
        fun cand(id: String, label: String,
                 kind: PredictionKind,
                 words: String) =
            PredictiveCandidate(
                id = id, label = label, kind = kind,
                conceptIds = emptySet(),
                uses = 0, lastUsedAtMs = t0,
                matchWords = words)
        val out = predictCold("gameplay", listOf(
            cand("compl:game", "Game",
                PredictionKind.COMPLETION, "game"),
            cand("compl:gameplayvideos",
                "Gameplay videos",
                PredictionKind.COMPLETION,
                "gameplay videos"),
            cand("app:game", "Game",
                PredictionKind.DESTINATION,
                "game")))
        val ids = out.map { it.candidateId }
        assertFalse(ids.contains("compl:game"))
        assertTrue(ids.contains(
            "compl:gameplayvideos"))
        assertTrue(ids.contains("app:game"))
    }

    /** PIN (labelled — the handler is a
     *  composable-local function and cannot
     *  execute here): in onPredictionPick the
     *  acceptance count and the fold sit
     *  BELOW the branch, inside the
     *  occurred gate; the concept branch
     *  routes through submitGoogle; the
     *  NoEffect branch exists. */
    @Test fun pinPickLearningIsGatedOnTheEffect() {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        val src = java.io.File(dir,
            "MainActivity.kt").readText()
        val seg = segment(src,
            "fun onPredictionPick",
            "PredictivePredictionsSection(")
        val decide = seg.indexOf(
            "predictionPickEffect(")
        val branch = seg.indexOf("when (effect)")
        val accepted = seg.indexOf("noteAccepted()")
        val gate = seg.indexOf("if (occurred)")
        assertTrue(decide >= 0 && branch > decide)
        assertTrue(gate >= 0 && accepted > gate)
        assertTrue(seg.contains("submitGoogle("))
        assertTrue(seg.contains("NoEffect"))
        assertTrue(seg.contains(
            "foldExplicitPick("))
        assertTrue(seg.indexOf("foldExplicitPick(") >
            gate)
    }

    // ---------- S6: glance clock date opens calendar ----------

    /** The date tap's intent, executed as
     *  the production spec: the standard
     *  calendar VIEW action on the calendar
     *  contract's time URI for the tapped
     *  moment — the intent that lands the
     *  default calendar on that date. */
    @Test fun dateTapIntentTargetsTheCurrentDate() {
        val spec = glanceCalendarIntentSpec(
            1_767_225_600_000L)
        assertEquals("android.intent.action.VIEW",
            spec.action)
        assertEquals(
            "content://com.android.calendar/" +
                "time/1767225600000",
            spec.dataUri)
    }

    /** PINS (labelled — ClockWidget is a
     *  composable): both date renderings
     *  carry the date tap; the tap routes
     *  to openCalendarAtDate; the container
     *  still routes taps to the clock app
     *  (the time portion's behaviour is
     *  unchanged — no time Text carries
     *  the calendar target); previews stay
     *  decorative (the tap exists only
     *  when prefs != null). */
    @Test fun pinClockWidgetDateTapWiring() {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        val src = java.io.File(dir,
            "MainActivity.kt").readText()
        val seg = segment(src, "fun ClockWidget",
            "fun dominantIconColour")
        assertTrue(seg.contains(
            "openCalendarAtDate(clockContext"))
        assertEquals(2, countOccurrences(seg,
            "Modifier.then(dateTap)"))
        assertTrue(seg.contains(
            "openClockApp(clockContext)"))
        assertTrue(seg.contains(
            "if (prefs == null) Modifier"))
        // The time Texts carry no modifier
        // tap: "Text(time," segments contain
        // no calendar routing.
        var at = seg.indexOf("Text(time,")
        var timeTexts = 0
        while (at >= 0) {
            val tail = seg.substring(at,
                minOf(at + 700, seg.length))
            assertFalse(tail.contains(
                "openCalendarAtDate"))
            timeTexts++
            at = seg.indexOf("Text(time,", at + 1)
        }
        assertTrue(timeTexts >= 2)
    }

    /** PIN (labelled — the opener is
     *  Android-bound): with no calendar
     *  app, openCalendarAtDate resolves
     *  first and returns false WITHOUT
     *  starting anything, and a failed
     *  start is caught — the target is
     *  inert, never a crash. */
    @Test fun pinNoCalendarAppIsAGracefulNoOp() {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        val src = java.io.File(dir,
            "Glance.kt").readText()
        val seg = segment(src,
            "fun openCalendarAtDate",
            "fun openClockApp")
        val resolve = seg.indexOf(
            "resolveActivity(intent, 0) == null")
        val start = seg.indexOf("startActivity")
        assertTrue(resolve >= 0 && start > resolve)
        assertTrue(seg.contains(
            "catch (e: Exception) { false }"))
        assertTrue(seg.contains("return false"))
    }

    /** PIN (labelled): the receiver's
     *  main-thread frame — the extra's
     *  unmarshal and the gate sit INSIDE a
     *  try whose catch is Throwable (the
     *  worker thread's own Throwable catch
     *  is the second one in the segment). */
    @Test fun pinReceiverMainFrameCatchesThrowable() {
        val src = syncSource()
        val start = src.indexOf(
            "class SyncAppReceiver")
        assertTrue(start >= 0)
        val end = src.indexOf(
            "fun kickSameDeviceSync", start)
        assertTrue(end > start)
        val seg = src.substring(start, end)
        assertTrue(countOccurrences(seg,
            "catch (e: Throwable)") >= 2)
        assertFalse(seg.contains(
            "catch (e: Exception)"))
        val tryAt = seg.indexOf("try {")
        val unmarshal = seg.indexOf(
            "getStringExtra")
        assertTrue(tryAt >= 0 && unmarshal > tryAt)
    }
}
