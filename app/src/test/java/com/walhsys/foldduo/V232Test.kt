package com.walhsys.foldduo

import com.walhsys.bookcore.sync.FeedbackAction
import com.walhsys.bookcore.sync.FeedbackSubjectKind
import com.walhsys.bookcore.sync.PlaceCardBinding
import com.walhsys.bookcore.sync.SyncUpdate
import com.walhsys.bookcore.sync.buildFeedbackUpdate
import com.walhsys.bookcore.sync.buildPlaceCardRemovalUpdate
import com.walhsys.bookcore.sync.buildPlaceCardUpdate
import com.walhsys.bookcore.sync.feedbackState
import com.walhsys.bookcore.sync.generateSoftwareIdentity
import com.walhsys.bookcore.sync.isSuppressed
import com.walhsys.bookcore.sync.placeCardState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.KeyPair
import java.security.Signature

/**
 * v232 (PlaceCard capsule section) — the prep's
 * named test plan (items 1–24) executed, plus the
 * Q3 tap-contract shape and the card-line
 * fallbacks. The plan of record:
 * audits/launcher-placecard-capsule-prep-2026-12-29.md
 * §3; the core surface: PLACECARD-HANDOVER.md
 * (BookCore 0.15.0).
 *
 * Executed here: resolution passthrough (the app
 * adds no pick of its own), the dwell/staleness
 * phases, the FeedbackCore gate on the PLACE_CARD
 * kind, the dismissal round trip through the
 * v230/v231 store merge, the capsule plan's
 * integration (one card per type, trigger
 * outranks a likely pick, dismissal scoped to its
 * own type), the capability signal's exact shape
 * and freshness maths, the registration set and
 * its reconcile plan, the backend election and
 * its degrade law, the honesty-copy selection and
 * the radius clamp. Android-bound seams (the
 * provider call, the proximity registration, the
 * Wallet intent) are source-pinned, in the
 * standing style of this suite.
 */
class V232Test {

    private val t0 = 1_700_000_000_000L
    private val hour = 3600_000L

    private fun src(name: String): String {
        val roots = listOf(
            File("app/src/main/java/com/walhsys/foldduo"),
            File(System.getProperty("user.home") +
                "/workspace/fold-duo-v202/app/src/main" +
                "/java/com/walhsys/foldduo"),
            File(System.getProperty("user.home") +
                "/workspace/book-launcher/app/src/main" +
                "/java/com/walhsys/foldduo"))
        for (r in roots) {
            val f = File(r, name)
            if (f.exists()) return f.readText()
        }
        throw AssertionError("source not found: $name")
    }

    private fun signerFor(kp: KeyPair):
            (ByteArray) -> ByteArray = { bytes ->
        val s = Signature.getInstance("SHA256withECDSA")
        s.initSign(kp.private); s.update(bytes); s.sign()
    }

    private fun bind(
        id: Triple<com.walhsys.bookcore.sync
            .SyncIdentity, KeyPair, KeyPair>,
        seq: Long, at: Long, cardRef: String,
        placeId: String, label: String = "Tesco",
        radiusM: Int = 150,
        name: String? = "Tesco Clubcard") =
        buildPlaceCardUpdate(id.first,
            signerFor(id.second), seq, "", at,
            cardRef, placeId, label, 50.7, -1.9,
            radiusM, name)

    private fun act(
        id: Triple<com.walhsys.bookcore.sync
            .SyncIdentity, KeyPair, KeyPair>,
        seq: Long, at: Long, subject: String,
        action: FeedbackAction, until: Long = 0L) =
        buildFeedbackUpdate(id.first,
            signerFor(id.second), seq, "", at,
            FeedbackSubjectKind.PLACE_CARD, subject,
            action, until)

    private fun liveTrigger(placeId: String,
                            enteredAt: Long = t0) =
        PlaceCardTrigger(placeId, enteredAt)

    private val liveNow = t0 + 61_000L

    // ---------- resolution passthrough (1–3) --------

    /** Item 1: the app resolves through core's
     *  rule and adds no pick of its own — most
     *  recently used wins over most recently
     *  authored; authored wins with no usage; the
     *  full tie is deterministic under input
     *  reordering. */
    @Test fun placeCardResolvesThroughCoreRule() {
        val alice = generateSoftwareIdentity("Alice")
        val bob = generateSoftwareIdentity("Bob")
        val older = bind(alice, 1, t0, "card-a",
            "tesco")
        val newer = bind(bob, 1, t0 + 1000, "card-b",
            "tesco")
        val state = placeCardState(listOf(older, newer))
        assertEquals(2, state.size)
        // No usage: most recently authored wins.
        var c = placeCardCandidate(liveTrigger("tesco"),
            state, emptyList(), emptyMap(), liveNow, true)
        assertEquals("card-b", c?.cardRef)
        // Usage beats authorship.
        c = placeCardCandidate(liveTrigger("tesco"),
            state, emptyList(),
            mapOf("card-a:tesco" to t0 + 5000),
            liveNow, true)
        assertEquals("card-a", c?.cardRef)
        // Determinism: the same set, reversed, folds
        // and resolves identically.
        val reversed = placeCardState(
            listOf(newer, older))
        assertEquals(state, reversed)
        assertEquals("card-a", placeCardCandidate(
            liveTrigger("tesco"), reversed, emptyList(),
            mapOf("card-a:tesco" to t0 + 5000),
            liveNow, true)?.cardRef)
    }

    /** Item 2: no binding, no card — empty state,
     *  unknown place, no trigger, master switch
     *  off, and a trigger still in its dwell all
     *  produce no candidate. */
    @Test fun placeCardNoBindingNoCard() {
        val alice = generateSoftwareIdentity("Alice")
        val state = placeCardState(listOf(
            bind(alice, 1, t0, "card-a", "tesco")))
        assertNull(placeCardCandidate(
            liveTrigger("tesco"), emptyList(),
            emptyList(), emptyMap(), liveNow, true))
        assertNull(placeCardCandidate(
            liveTrigger("elsewhere"), state,
            emptyList(), emptyMap(), liveNow, true))
        assertNull(placeCardCandidate(null, state,
            emptyList(), emptyMap(), liveNow, true))
        assertNull(placeCardCandidate(
            liveTrigger("tesco"), state, emptyList(),
            emptyMap(), liveNow, false))
        // Still dwelling (30 s in): no card.
        assertNull(placeCardCandidate(
            liveTrigger("tesco"), state, emptyList(),
            emptyMap(), t0 + 30_000L, true))
    }

    /** Item 3: a winning tombstone removes the
     *  candidate; a newer binding under the same
     *  id resurrects it (merge law at app level). */
    @Test fun placeCardTombstoneRemovesCandidate() {
        val alice = generateSoftwareIdentity("Alice")
        val b1 = bind(alice, 1, t0, "card-a", "tesco")
        val rm = buildPlaceCardRemovalUpdate(alice.first,
            signerFor(alice.second), 2, "", t0 + 1000,
            "card-a", "tesco")
        var state = placeCardState(listOf(b1, rm))
        assertTrue(state.isEmpty())
        assertNull(placeCardCandidate(
            liveTrigger("tesco"), state, emptyList(),
            emptyMap(), liveNow, true))
        val b2 = bind(alice, 3, t0 + 2000, "card-a",
            "tesco")
        state = placeCardState(listOf(b1, rm, b2))
        assertEquals(1, state.size)
        assertEquals("card-a", placeCardCandidate(
            liveTrigger("tesco"), state, emptyList(),
            emptyMap(), liveNow, true)?.cardRef)
    }

    // ---------- the gate (4–7) ----------------------

    /** Item 4: a binding under a folded
     *  DONT_SUGGEST (PLACE_CARD kind) produces no
     *  candidate — the gate wins before relevance. */
    @Test fun placeCardDismissedBindingSuppressed() {
        val alice = generateSoftwareIdentity("Alice")
        val state = placeCardState(listOf(
            bind(alice, 1, t0, "card-a", "tesco")))
        val fold = feedbackState(listOf(
            act(alice, 2, t0, "card-a:tesco",
                FeedbackAction.DONT_SUGGEST)))
        assertNull(placeCardCandidate(
            liveTrigger("tesco"), state, fold,
            emptyMap(), liveNow, true))
    }

    /** Item 5: NOT_NOW_UNTIL suppresses inside its
     *  window and not after it (the +4h light act,
     *  at the boundary). */
    @Test fun placeCardNotNowExpires() {
        val alice = generateSoftwareIdentity("Alice")
        val state = placeCardState(listOf(
            bind(alice, 1, t0, "card-a", "tesco")))
        val until = t0 + PLACECARD_NOT_NOW_MS
        val fold = feedbackState(listOf(
            act(alice, 2, t0, "card-a:tesco",
                FeedbackAction.NOT_NOW_UNTIL, until)))
        // Inside the window: suppressed.
        assertNull(placeCardCandidate(
            liveTrigger("tesco"), state, fold,
            emptyMap(), liveNow, true))
        // At the boundary the act has passed; a
        // fresh trigger (entered 61 s ago, well
        // inside the staleness cap) surfaces again.
        val fresh = PlaceCardTrigger("tesco",
            until - 30_000L)
        assertEquals("card-a", placeCardCandidate(
            fresh, state, fold, emptyMap(),
            until + 31_000L, true)?.cardRef)
    }

    /** Item 6: a newer ALLOW_AGAIN lifts the ban
     *  by timestamp — including with the acts
     *  delivered in reversed arrival order. */
    @Test fun placeCardAllowAgainLifts() {
        val alice = generateSoftwareIdentity("Alice")
        val state = placeCardState(listOf(
            bind(alice, 1, t0, "card-a", "tesco")))
        val ban = act(alice, 2, t0, "card-a:tesco",
            FeedbackAction.DONT_SUGGEST)
        val lift = act(alice, 3, t0 + 1000,
            "card-a:tesco", FeedbackAction.ALLOW_AGAIN)
        for (acts in listOf(listOf(ban, lift),
                listOf(lift, ban))) {
            val fold = feedbackState(acts)
            assertEquals("card-a", placeCardCandidate(
                liveTrigger("tesco"), state, fold,
                emptyMap(), liveNow, true)?.cardRef)
        }
    }

    /** Item 7: a forged dismissal — signed with
     *  the wrong key — folds to nothing and never
     *  suppresses; neither does a subject-tampered
     *  act (its hash no longer verifies). */
    @Test fun placeCardForgedActFoldsToNothing() {
        val alice = generateSoftwareIdentity("Alice")
        val bob = generateSoftwareIdentity("Bob")
        val state = placeCardState(listOf(
            bind(alice, 1, t0, "card-a", "tesco")))
        val forged = buildFeedbackUpdate(alice.first,
            signerFor(bob.second), 1, "", t0,
            FeedbackSubjectKind.PLACE_CARD,
            "card-a:tesco",
            FeedbackAction.DONT_SUGGEST)
        assertTrue(feedbackState(listOf(forged))
            .isEmpty())
        val genuine = act(alice, 2, t0, "card-a:tesco",
            FeedbackAction.DONT_SUGGEST)
        val tampered = genuine.copy(record =
            genuine.record.copy(fields =
                genuine.record.fields +
                    ("subject" to "card-b:tesco")))
        val fold = feedbackState(listOf(tampered))
        assertEquals("card-a", placeCardCandidate(
            liveTrigger("tesco"), state, fold,
            emptyMap(), liveNow, true)?.cardRef)
    }

    // ---------- capsule plan integration (8–11) ---

    /** Item 8: a fresh trigger joins the plan as
     *  WALLET_MOMENT exactly once, alongside the
     *  other producers (one card per type). */
    @Test fun placeCardCandidateJoinsPlan() {
        val plan = capsuleCardPlan(capsuleCardCandidates(
            appPickConfidence = 0.6,
            appPickDismissed = false,
            browsingVisits = 5,
            briefingEligible = true,
            placeCardTriggered = true))
        assertEquals(1, plan.count {
            it == CapsuleCardType.WALLET_MOMENT })
        assertTrue(plan.contains(CapsuleCardType.FOR_NOW))
        assertTrue(plan.contains(
            CapsuleCardType.CONTINUE_BROWSING))
        assertTrue(plan.contains(
            CapsuleCardType.MORNING_BRIEFING))
    }

    /** Item 9: while triggered, the place card is
     *  the plan's first (displayed) type — ahead
     *  of a strong app pick. */
    @Test fun placeCardOutranksLikelyPickWhileTriggered() {
        val plan = capsuleCardPlan(capsuleCardCandidates(
            appPickConfidence = 0.9,
            appPickDismissed = false,
            browsingVisits = null,
            briefingEligible = false,
            placeCardTriggered = true))
        assertEquals(CapsuleCardType.WALLET_MOMENT,
            plan.first())
    }

    /** Item 10: the trigger phases — dwelling,
     *  live, stale — and a stale trigger omits the
     *  type entirely, the rest of the plan
     *  unchanged. */
    @Test fun placeCardStaleTriggerOmitsType() {
        val trig = PlaceCardTrigger("tesco", t0)
        assertEquals(PlaceCardTriggerPhase.DWELLING,
            placeCardTriggerPhase(trig, t0 + 30_000L))
        assertEquals(PlaceCardTriggerPhase.LIVE,
            placeCardTriggerPhase(trig, t0 + 61_000L))
        assertEquals(PlaceCardTriggerPhase.STALE,
            placeCardTriggerPhase(trig,
                t0 + PLACECARD_STALE_MS + 1000L))
        val alice = generateSoftwareIdentity("Alice")
        val state = placeCardState(listOf(
            bind(alice, 1, t0, "card-a", "tesco")))
        assertNull(placeCardCandidate(trig, state,
            emptyList(), emptyMap(),
            t0 + PLACECARD_STALE_MS + 1000L, true))
        val withCard = capsuleCardPlan(
            capsuleCardCandidates(0.6, false, 5, true,
                placeCardTriggered = true))
        val without = capsuleCardPlan(
            capsuleCardCandidates(0.6, false, 5, true,
                placeCardTriggered = false))
        assertEquals(without,
            withCard - CapsuleCardType.WALLET_MOMENT)
    }

    /** Item 11 (the v198 scoping law): suppressing
     *  the place card suppresses only WALLET_MOMENT
     *  — the other producers stand on their own
     *  evidence. */
    @Test fun placeCardDismissalScopesToPlaceCardOnly() {
        val plan = capsuleCardPlan(capsuleCardCandidates(
            appPickConfidence = 0.6,
            appPickDismissed = false,
            browsingVisits = 5,
            briefingEligible = true,
            placeCardTriggered = false))
        assertFalse(plan.contains(
            CapsuleCardType.WALLET_MOMENT))
        assertTrue(plan.contains(CapsuleCardType.FOR_NOW))
        assertTrue(plan.contains(
            CapsuleCardType.CONTINUE_BROWSING))
        assertTrue(plan.contains(
            CapsuleCardType.MORNING_BRIEFING))
    }

    // ---------- dismissal round trip (12–13) ------

    /** Item 12: author (the v231 seam's record
     *  shape) -> the update merges into a second
     *  fleet member's store -> that member's fold
     *  honours it -> the gate suppresses on the
     *  other surface's reading of the same fold. */
    @Test fun placeCardDismissalRoundTrip() {
        val alice = generateSoftwareIdentity("Alice")
        val update = act(alice, 1, t0, "card-a:tesco",
            FeedbackAction.DONT_SUGGEST)
        val memberB = mergeFeedbackUpdates(
            emptyList(), listOf(update))
        val foldB = feedbackState(memberB)
        assertTrue(isSuppressed(foldB,
            FeedbackSubjectKind.PLACE_CARD,
            "card-a:tesco", liveNow))
        val state = placeCardState(listOf(
            bind(alice, 1, t0, "card-a", "tesco")))
        assertNull(placeCardCandidate(
            liveTrigger("tesco"), state, foldB,
            emptyMap(), liveNow, true))
    }

    /** Item 13: with sync paused the act still
     *  suppresses locally at once — the local merge
     *  IS the write-through the seam performs
     *  before any gossip. */
    @Test fun placeCardDismissalLocalFirst() {
        val alice = generateSoftwareIdentity("Alice")
        val update = act(alice, 1, t0, "card-a:tesco",
            FeedbackAction.DONT_SUGGEST)
        val local = mergeFeedbackUpdates(
            emptyList(), listOf(update))
        val fold = feedbackState(local)
        val state = placeCardState(listOf(
            bind(alice, 1, t0, "card-a", "tesco")))
        assertNull(placeCardCandidate(
            liveTrigger("tesco"), state, fold,
            emptyMap(), liveNow, true))
        // The seam itself: source-pinned — the
        // capsule card authors through authorFeedback
        // with the PLACE_CARD kind, and the settings
        // "Show again" authors ALLOW_AGAIN on it.
        val ui = src("IntentUi.kt")
        assertTrue(ui.contains(
            "FeedbackSubjectKind.PLACE_CARD"))
        assertTrue(ui.contains(
            "FeedbackAction.DONT_SUGGEST"))
        assertTrue(src("PlaceCardSettings.kt")
            .contains("FeedbackAction.ALLOW_AGAIN"))
    }

    // ---------- capability signal (14–17) ---------

    /** Item 14: the published signal carries
     *  exactly {publisher id, capable,
     *  published-at} and no fourth field; the
     *  publisher id is the Launcher's package. */
    @Test fun capabilitySignalShapeExact() {
        val s = PlaceCardCapability(LAUNCHER_PACKAGE,
            true, t0)
        val fields = placeCardSignalFields(s)
        assertEquals(setOf("publisher", "capable",
            "publishedAt"), fields.keys)
        assertEquals("com.walhsys.foldduo",
            fields["publisher"])
        assertEquals(s, placeCardSignalFromString(
            placeCardSignalToString(s)))
    }

    /** Item 15: publication follows the facts in
     *  the same beat — grant flips capable on,
     *  revocation flips it off; the stored value is
     *  recomputed from the live facts at publish
     *  time (the pure definition the publisher
     *  applies). */
    @Test fun capabilityPublishesOnChange() {
        assertTrue(placeCardCapable(enabled = true,
            fineGranted = true, backgroundGranted = true,
            registrationLive = true))
        assertFalse(placeCardCapable(enabled = true,
            fineGranted = false, backgroundGranted = true,
            registrationLive = true))
        assertTrue(placeCardCapable(enabled = true,
            fineGranted = true, backgroundGranted = true,
            registrationLive = true))
    }

    /** Item 16: the freshness maths the Wallet's
     *  table depends on — fresh at 24h−ε, stale at
     *  24h+ε (and at exactly 24h: the bound is
     *  strict). */
    @Test fun capabilityFreshnessBoundary() {
        assertTrue(placeCardSignalFresh(t0,
            t0 + PLACECARD_SIGNAL_FRESH_MS - 1))
        assertFalse(placeCardSignalFresh(t0,
            t0 + PLACECARD_SIGNAL_FRESH_MS))
        assertFalse(placeCardSignalFresh(t0,
            t0 + PLACECARD_SIGNAL_FRESH_MS + 1))
        assertFalse(placeCardSignalFresh(0L, t0))
    }

    /** Item 17: the signal never travels — every
     *  place-card pref key is DEVICE-classified
     *  (never exported); the provider method gates
     *  on the pin decision and answers unverified
     *  callers with the shared mismatch code; the
     *  pull state view carries bindings and
     *  feedback, never the signal. */
    @Test fun capabilitySignalNeverSynced() {
        for (key in listOf("syncPlaceCardUpdates",
                "syncPlaceCardTrigger",
                "syncPlaceCardUsage",
                "syncPlaceCardSignal",
                "syncPlaceCardRegistered",
                "syncPlaceCardEnabled"))
            assertEquals("key $key",
                BackupKeyClass.DEVICE,
                classifyBackupKey(key))
        val sync = src("SyncLauncher.kt")
        val call = sync.substringAfter(
            "PLACECARD_CAPABILITY_METHOD ->")
            .substringBefore("SYNC_PROVIDER_HELLO")
        assertTrue(call.contains("verifySyncCaller"))
        assertTrue(call.contains(
            "SYNC_REASON_CERT_MISMATCH"))
        assertTrue(call.contains(
            "placeCardSignalFields"))
        val pull = sync.substringAfter("fun pullStateLog")
            .substringBefore("private fun pullRefusal")
        assertFalse(pull.contains("placeCardSignal"))
        assertTrue(pull.contains(
            "placeCardUpdatesFromString"))
    }

    // ---------- registration set (18–19) ----------

    /** Item 18: the derived registration set
     *  mirrors the fold exactly (id, coordinates,
     *  clamped radius); a tombstone removes its
     *  registration; an empty fold derives an
     *  empty set. */
    @Test fun registrationSetMirrorsFold() {
        val alice = generateSoftwareIdentity("Alice")
        val b1 = bind(alice, 1, t0, "card-a", "tesco",
            radiusM = 40)
        val b2 = bind(alice, 2, t0, "card-b", "gym",
            label = "Gym", radiusM = 300)
        var regs = geofenceRegistrations(
            placeCardState(listOf(b1, b2)))
        assertEquals(2, regs.size)
        val ra = regs.first { it.recordId ==
            "card-a:tesco" }
        assertEquals(50.7, ra.latitude, 0.0)
        assertEquals(-1.9, ra.longitude, 0.0)
        assertEquals(100, ra.radiusM)
        assertEquals(300, regs.first {
            it.recordId == "card-b:gym" }.radiusM)
        val rm = buildPlaceCardRemovalUpdate(alice.first,
            signerFor(alice.second), 3, "", t0 + 1000,
            "card-a", "tesco")
        regs = geofenceRegistrations(
            placeCardState(listOf(b1, b2, rm)))
        assertEquals(listOf("card-b:gym"),
            regs.map { it.recordId })
        assertTrue(geofenceRegistrations(
            emptyList()).isEmpty())
    }

    /** Item 19: reconciling an unchanged fold
     *  plans nothing — no duplicate alerts. */
    @Test fun registrationReconcileIdempotent() {
        val desired = setOf("a:x", "b:y")
        val (add, remove) = placeCardRegistrationPlan(
            desired, desired)
        assertTrue(add.isEmpty() && remove.isEmpty())
        val (add2, remove2) =
            placeCardRegistrationPlan(desired,
                desired + "c:z")
        assertTrue(add2.isEmpty())
        assertEquals(setOf("c:z"), remove2)
    }

    // ---------- capability mapping (20) -----------

    /** Item 20: coarse-only, denied, background-
     *  missing or registration-failed states all
     *  compute capable=false; the full set computes
     *  true; the master switch off computes false. */
    @Test fun capableRequiresFineAndLiveRegistration() {
        assertFalse(placeCardCapable(true,
            fineGranted = false,
            backgroundGranted = false,
            registrationLive = true))
        assertFalse(placeCardCapable(true,
            fineGranted = true,
            backgroundGranted = false,
            registrationLive = true))
        assertFalse(placeCardCapable(true,
            fineGranted = true,
            backgroundGranted = true,
            registrationLive = false))
        assertFalse(placeCardCapable(false,
            fineGranted = true,
            backgroundGranted = true,
            registrationLive = true))
        assertTrue(placeCardCapable(true,
            fineGranted = true,
            backgroundGranted = true,
            registrationLive = true))
    }

    // ---------- backend election (21–24) ----------

    /** Item 21: the election is decided at
     *  registration time over the detection
     *  predicate: Play services present + available
     *  elects GMS; absent/unavailable elects the
     *  framework backend. */
    @Test fun geofenceBackendDetectionAtRegistration() {
        assertEquals(PlaceCardBackend.GMS,
            electPlaceCardBackend(true))
        assertEquals(PlaceCardBackend.FRAMEWORK,
            electPlaceCardBackend(false))
    }

    /** Item 22: the election degrades, never to
     *  absence — an unready or failed GMS path
     *  registers the full set on the framework
     *  backend; only a ready, unfailed GMS election
     *  registers as GMS. */
    @Test fun geofenceBackendDegradesNeverAbsent() {
        assertEquals(PlaceCardBackend.FRAMEWORK,
            registrationBackend(PlaceCardBackend.GMS,
                gmsAdapterReady = false,
                gmsRegistrationFailed = false))
        assertEquals(PlaceCardBackend.FRAMEWORK,
            registrationBackend(PlaceCardBackend.GMS,
                gmsAdapterReady = true,
                gmsRegistrationFailed = true))
        assertEquals(PlaceCardBackend.GMS,
            registrationBackend(PlaceCardBackend.GMS,
                gmsAdapterReady = true,
                gmsRegistrationFailed = false))
        assertEquals(PlaceCardBackend.FRAMEWORK,
            registrationBackend(
                PlaceCardBackend.FRAMEWORK,
                gmsAdapterReady = true,
                gmsRegistrationFailed = false))
    }

    /** Item 23: the honesty copy is selected per
     *  ACTIVE backend — the framework line carries
     *  the plain lateness sentence and names the
     *  backend; the GMS line names its backend and
     *  does not carry the lateness line. Neither
     *  uses the settings page's forbidden words. */
    @Test fun honestyCopyNamesActiveBackend() {
        val fw = placeCardBackendHonesty(
            PlaceCardBackend.FRAMEWORK)
        assertTrue(fw.contains("few minutes late"))
        assertTrue(fw.contains("Android"))
        val gms = placeCardBackendHonesty(
            PlaceCardBackend.GMS)
        assertFalse(gms.contains("few minutes late"))
        assertTrue(gms.contains("Google Play services"))
        for (copy in listOf(fw, gms))
            for (word in listOf("geofence", "radius",
                    "dwell"))
                assertFalse(copy.lowercase()
                    .contains(word))
    }

    /** Item 24: a per-place radius below 100 m
     *  clamps to 100 m at the registration
     *  boundary; the guidance numbers are the
     *  adopted ones (100 m floor, ~150 m default). */
    @Test fun radiusGuidanceClampsInUi() {
        assertEquals(100, placeCardRadiusForRegistration(1))
        assertEquals(100, placeCardRadiusForRegistration(99))
        assertEquals(100, placeCardRadiusForRegistration(100))
        assertEquals(150, placeCardRadiusForRegistration(150))
        assertEquals(100, PLACECARD_RADIUS_FLOOR_M)
        assertEquals(150, PLACECARD_DEFAULT_RADIUS_M)
    }

    // ---------- the tap contract + card lines -----

    /** The Q3 contract, consumed from the Wallet's
     *  receiving end (placecard-tap-contract.md):
     *  bookwallet://card/{cardRef} — one escaped
     *  segment, nothing else carried. */
    @Test fun placeCardTapUriContract() {
        assertEquals("bookwallet://card/tesco-clubcard",
            placeCardWalletUri("tesco-clubcard"))
        assertEquals("bookwallet://card/a%20b%2Fc%3Ad",
            placeCardWalletUri("a b/c:d"))
        val uri = placeCardWalletUri("card~1_x.y-z")
        assertEquals("bookwallet://card/card~1_x.y-z",
            uri)
        assertFalse(uri.contains("?"))
        // The sender side is source-pinned: the tap
        // records usage, then fires exactly this
        // form at the Wallet package's surface.
        val l = src("PlaceCardLauncher.kt")
        assertTrue(l.contains(
            "recordPlaceCardUsage"))
        assertTrue(l.contains("bookwallet://card/"))
    }

    /** The card lines: the binding's name when
     *  present; the generic capsule line and the
     *  settings "Wallet card" line when absent
     *  (pre-amendment bindings). */
    @Test fun placeCardCardLineFallsBack() {
        val named = PlaceCardBinding("card-a", "tesco",
            "Tesco", 50.7, -1.9, 150, t0, "dev",
            "Tesco Clubcard")
        val unnamed = named.copy(cardDisplayName = null)
        assertEquals("Tesco Clubcard",
            placeCardCardLine(named))
        assertEquals(PLACECARD_GENERIC_CARD_LINE,
            placeCardCardLine(unnamed))
        assertEquals("Loyalty card — tap to open",
            PLACECARD_GENERIC_CARD_LINE)
        assertEquals("Tesco Clubcard",
            placeCardSettingsCardLine(named))
        assertEquals("Wallet card",
            placeCardSettingsCardLine(unnamed))
    }

    /** The binding store merge: fold winners only,
     *  category-filtered, serialise/parse round
     *  trip — the consume point's discipline. */
    @Test fun placeCardStoreMergeRoundTrip() {
        val alice = generateSoftwareIdentity("Alice")
        val b1 = bind(alice, 1, t0, "card-a", "tesco")
        val b1Newer = bind(alice, 2, t0 + 5000,
            "card-a", "tesco", label = "Tesco Extra")
        val merged = mergePlaceCardUpdates(
            listOf(b1), listOf(b1Newer))
        assertEquals(1, merged.size)
        assertEquals("Tesco Extra",
            placeCardState(merged).single().label)
        val round = placeCardUpdatesFromString(
            placeCardUpdatesToString(merged))
        assertEquals(merged.map { it.hash },
            round.map { it.hash })
        // A non-place-card update is refused by the
        // merge (the feedback act rides its own
        // store).
        val fb = act(alice, 3, t0, "card-a:tesco",
            FeedbackAction.DONT_SUGGEST)
        assertTrue(mergePlaceCardUpdates(
            emptyList(), listOf(fb)).isEmpty())
    }

    /** The settings surface and menu, source-pinned
     *  to the spec's letter: the leaf exists in the
     *  Live Capsule group; the page carries the
     *  explainer's privacy sentence and none of the
     *  forbidden machinery words in its rendered
     *  copy; the menu's entries are the four ruled
     *  ones, in order. */
    @Test fun placeCardSurfacesMatchSpec() {
        val tree = src("SettingsTree.kt")
        assertTrue(tree.contains(
            "SettingsLeaf(\"placecards\""))
        assertTrue(tree.contains(
            "\"A card appears when you're at its place\""))
        val page = src("PlaceCardSettings.kt")
        assertTrue(page.contains(
            "Your location never leaves this phone " +
                "and is never synced."))
        val ui = src("IntentUi.kt")
        val menu = ui.substringAfter(
            "fun PlaceCardForNowCard")
        val order = listOf("Open card", "Not now",
            "Don't show this card here",
            "Why this card?")
        var at = -1
        for (entry in order) {
            val i = menu.indexOf("\"$entry\"", at + 1)
            assertTrue("menu entry $entry", i > at)
            at = i
        }
        assertTrue(menu.contains("+4h") ||
            menu.contains("PLACECARD_NOT_NOW_MS"))
        assertEquals(4L * hour, PLACECARD_NOT_NOW_MS)
        assertEquals(60_000L, PLACECARD_DWELL_MS)
        assertEquals(3L * hour, PLACECARD_STALE_MS)
    }

    /** The search panel's press gate and DiagLog
     *  instruments are untouched by this build
     *  (the standing pin, re-executed). */
    @Test fun panelInstrumentsUntouched() {
        assertTrue(src("PredictiveAdapter.kt").contains(
            "search-press-arrive kind="))
        assertTrue(src("DiagLog.kt").contains(
            "activity-down host="))
    }
}
