package com.walhsys.foldduo

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import com.walhsys.bookcore.sync.PlaceCardBinding

/**
 * v232 (PlaceCard capsule section, S2): place
 * triggering behind ONE adapter seam, with the
 * backend chosen by capability election (prep
 * Addendum B — the Q9 settlement):
 *
 *  - the FRAMEWORK backend (platform LocationManager
 *    proximity alerts) is the universal baseline —
 *    no Google Play services dependency is taken
 *    anywhere in this app, so the Launcher stays
 *    installable and fully functional on GMS-free
 *    devices and the feature is never absent;
 *  - the GMS Geofencing backend is a soft, optional
 *    enhancement, elected only where Play services
 *    is already present and available at
 *    registration time; its absence — or any
 *    failure in it — degrades to the framework
 *    backend, never to absence of the feature.
 *
 * NAMED STOP (v232): the GMS registration
 * adapter itself is NOT shipped. Wiring it without
 * a hard Play-services dependency means driving
 * the Geofencing client reflectively (Geofence
 * builder, request, Tasks) — an arrangement that
 * cannot be verified in this build environment and
 * would put unverifiable reflective calls on the
 * registration path. The election seam, the
 * detection predicate and the degrade law are
 * shipped and executed (V232Test 21–23); the
 * adapter reports not-ready, so the framework
 * backend registers in every state of the election
 * in this build, and the honesty copy names it.
 * The GMS leg slots into [registrationBackend]
 * when it can be built and verified cleanly.
 * v236's record on this stop: the framework path
 * was never blocked by the platform — it was
 * blocked by this file's own immutable trigger
 * PendingIntent (S3 below) — so the adapter
 * remains unshipped for the honest reason that
 * it is not needed, not because the framework
 * backend failed.
 *
 * Radius guidance (adopted): 100 m floor, ~150 m
 * default; per-place radii clamp at 100 m at the
 * registration boundary (the record itself is
 * never rewritten). No polling, ever: lacking
 * capability means absence, not a fallback loop.
 *
 * v236 (the registration trace,
 * audits/launcher-placecard-geofence-
 * registration-trace-2026-12-30.md): the v233
 * build's registration died silently — the
 * per-add catch swallowed every failure with no
 * log anywhere in this file, the registered set
 * persisted all-or-nothing on one ok flag, and
 * the capability read a volatile in-memory flag
 * the publish heartbeat kept re-publishing as
 * fresh. v236's S1 ends the silence: every
 * reconcile logs its plan, every add/remove its
 * outcome (failures NAMED — exception class +
 * message), each success persists immediately,
 * the cycle's outcome is persisted in the
 * store, and the capability's registration leg
 * derives from the persisted sets at publish
 * time. The registration call itself is fixed
 * by S3 of the same build, on the evidence the
 * S1 instrument names (see HANDOVER v236).
 *
 * v238 (S-GEO-REMOVE): the v236 fix was never
 * mirrored to the REMOVE side — the removal
 * lookup (reconcile branch + unregisterAll)
 * passed FLAG_NO_CREATE alone, and on Android
 * 12+ the mutability requirement applies to
 * the creation call itself, lookups included,
 * so every remove threw and tombstoned places
 * kept live platform alerts (convicted on the
 * rig in the 31 Dec combined session, named by
 * the v236 instrument in one cycle). Both
 * removal sites now build through
 * placeCardRemovalFlags() and
 * placeCardTriggerRequestCode() — the identity
 * argument lives on the flags helper.
 */

enum class PlaceCardBackend { FRAMEWORK, GMS }

/** The radius floor: finer triggering than ~100 m
 *  cannot be promised on either backend. */
const val PLACECARD_RADIUS_FLOOR_M = 100

/** The default radius where a place carries none
 *  of its own (authoring-side guidance; a binding
 *  always carries a radius — this is the number
 *  the family's copy and defaults speak of). */
const val PLACECARD_DEFAULT_RADIUS_M = 150

/** The radius a registration actually uses: the
 *  binding's own, clamped at the floor. The record
 *  itself is untouched. Pure; executed by
 *  V232Test (item 24). */
fun placeCardRadiusForRegistration(radiusM: Int): Int =
    maxOf(radiusM, PLACECARD_RADIUS_FLOOR_M)

/** The election's detection predicate, consulted
 *  AT REGISTRATION TIME (never cached from an
 *  earlier state): Play services present AND
 *  available -> the GMS backend is elected; absent
 *  or unavailable -> the framework backend. Pure;
 *  executed by V232Test (item 21). */
fun electPlaceCardBackend(gmsPresentAndAvailable:
                          Boolean): PlaceCardBackend =
    if (gmsPresentAndAvailable) PlaceCardBackend.GMS
    else PlaceCardBackend.FRAMEWORK

/** v237 (S-PERF-4, perf audit 1-A): whether
 *  a reconcile cycle needs the GMS election
 *  probe at all. The probe (two Class.forName
 *  loads + a reflective availability invoke)
 *  exists to label ADDS; a cycle whose plan
 *  adds nothing cannot be affected by its
 *  answer — the removals and the persisted
 *  sets are backend-independent, and the
 *  shipped registering backend is the
 *  framework in every election state (the
 *  GMS adapter is not shipped). Pre-v237
 *  every reconcile paid the probe on the
 *  main thread in onCreate, empty plans
 *  included. The v232 rule stands for
 *  non-empty plans: the probe is consulted
 *  at registration time, never cached.
 *  Pure. */
fun placeCardElectionProbeNeeded(
        addsPlanned: Int): Boolean = addsPlanned > 0

/** v237 (S-PERF-4, perf audit 1-A/4-B): a
 *  reconcile cycle's SIGNATURE — the full
 *  input state a cycle derives from (the
 *  master switch, the fine-permission
 *  predicate, the desired id set, the
 *  persisted registered set). Two cycles
 *  with the same signature derive the same
 *  plan; the birth dedupe keys on it, so a
 *  settings flip, a permission change or a
 *  fold change — each of which moves the
 *  signature — can never be deduped away.
 *  Pure. */
fun placeCardReconcileSignature(
        enabled: Boolean,
        fineGranted: Boolean,
        desiredIds: Set<String>,
        registeredIds: Set<String>): String =
    (if (enabled) "on" else "off") + "|" +
        (if (fineGranted) "fine" else "nofine") +
        "|" + desiredIds.sorted()
            .joinToString(",") +
        "|" + registeredIds.sorted()
            .joinToString(",")

/** The backend that actually registers: an elected
 *  GMS backend registers only when its adapter is
 *  ready AND its registration has not failed; in
 *  every other state of the election the framework
 *  backend registers the full folded set. No state
 *  yields zero backends while capability otherwise
 *  holds. Pure; executed by V232Test (item 22). */
fun registrationBackend(elected: PlaceCardBackend,
                        gmsAdapterReady: Boolean,
                        gmsRegistrationFailed: Boolean):
        PlaceCardBackend =
    if (elected == PlaceCardBackend.GMS &&
        gmsAdapterReady && !gmsRegistrationFailed)
        PlaceCardBackend.GMS
    else PlaceCardBackend.FRAMEWORK

/** The honesty copy's backend line, selected by
 *  the backend ACTUALLY registered (test 23): the
 *  framework line states plainly that place alerts
 *  on this phone can arrive a few minutes late;
 *  the GMS line does not carry the lateness line.
 *  Neither line uses machinery words the settings
 *  page forbids. */
fun placeCardBackendHonesty(backend: PlaceCardBackend):
        String = when (backend) {
    PlaceCardBackend.FRAMEWORK ->
        "Place alerts on this phone use Android's " +
            "built-in location alerts, so a card " +
            "can arrive a few minutes late."
    PlaceCardBackend.GMS ->
        "Place alerts on this phone use Google " +
            "Play services location."
}

/** One registration, derived from one binding: the
 *  user-picked coordinates and the clamped radius
 *  from the record — never a live fix. */
data class PlaceCardRegistration(
    val recordId: String,
    val placeId: String,
    val latitude: Double,
    val longitude: Double,
    val radiusM: Int)

/** The registration set derivation (pure): the
 *  folded bindings, one registration each. */
fun geofenceRegistrations(
        state: List<PlaceCardBinding>):
        List<PlaceCardRegistration> =
    state.map { b ->
        PlaceCardRegistration(b.recordId(), b.placeId,
            b.latitude, b.longitude,
            placeCardRadiusForRegistration(b.radiusM))
    }

/** The reconcile plan (pure): which registrations
 *  to add and which to remove so the registered
 *  set mirrors the fold exactly. Reconciling an
 *  unchanged fold plans nothing — no duplicate
 *  proximity alerts. Executed by V232Test
 *  (items 18–19). */
fun placeCardRegistrationPlan(
        desired: Set<String>,
        registered: Set<String>):
        Pair<Set<String>, Set<String>> =
    (desired - registered) to (registered - desired)

/** Parse the persisted registered set (pure):
 *  the store's newline-joined record ids. */
fun placeCardRegisteredIds(persisted: String):
        Set<String> =
    persisted.lines().map { it.trim() }
        .filter { it.isNotBlank() }.toSet()

/** v238 (S-GEO-REMOVE): the trigger PendingIntent's
 *  request code — derived from the record id
 *  alone, and derived IDENTICALLY on the
 *  registration side and the removal side: the
 *  request code is part of the platform identity
 *  the removal lookup must match, so the two
 *  sides may never derive it differently. Pure;
 *  executed by V238Test. */
fun placeCardTriggerRequestCode(recordId: String):
        Int = recordId.hashCode()

/** v238 (S-GEO-REMOVE): the registration
 *  construction's flags — update-in-place plus
 *  MUTABLE (v236 S3: the platform fills in the
 *  proximity-entering extra when the alert
 *  fires, so the intent must be mutable).
 *  Extracted so the removal side's mutability
 *  can be pinned EQUAL to this construction's
 *  (V238Test). Pure. */
fun placeCardRegistrationFlags(): Int =
    PendingIntent.FLAG_UPDATE_CURRENT or
        PendingIntent.FLAG_MUTABLE

/** v238 (S-GEO-REMOVE): the removal lookup's
 *  flags — NO_CREATE (an absent alert mints
 *  nothing) plus the SAME mutability the record
 *  was created with. Why the mutability bit is
 *  required at all: on Android 12+ the
 *  mutability-flag requirement applies to the
 *  PendingIntent CREATION CALL ITSELF, NO_CREATE
 *  lookups included — v237's removal branch
 *  passed FLAG_NO_CREATE alone and every remove
 *  threw IllegalArgumentException ("FLAG_IMMUTABLE
 *  or FLAG_MUTABLE must be specified"), leaving
 *  tombstoned places' platform alerts live.
 *  Why MUTABLE and not IMMUTABLE — the identity
 *  argument: a PendingIntent's identity is its
 *  Intent.filterEquals components (component,
 *  action, data, type, categories) plus the
 *  request code; EXTRAS ARE NOT IDENTITY, and
 *  the mutability flag is not part of matching
 *  either. The registration intent and this
 *  lookup agree on component, action and
 *  request code and differ only by the absent
 *  placeId extra, so the lookup retrieves the
 *  registration's record. Matching the creation
 *  mutability keeps that true under BOTH
 *  identity theories (if mutability ever were
 *  part of matching, equal mutability still
 *  matches) — while FLAG_IMMUTABLE risks a null
 *  lookup under that second theory, and a null
 *  here reads as "removed": the id would leave
 *  the persisted set while the platform alert
 *  stayed live. Pure; executed by V238Test. */
fun placeCardRemovalFlags(): Int =
    PendingIntent.FLAG_NO_CREATE or
        PendingIntent.FLAG_MUTABLE

/** Whether registration is LIVE (pure): the
 *  persisted registered set covers the whole
 *  desired set. An empty desired set is live —
 *  the machinery stands ready over an empty
 *  fold. v236 derives the capability signal's
 *  registration leg from THIS (persisted sets),
 *  never from a volatile flag: v233's
 *  lastRegistrationOk started false at every
 *  process start and one failed add poisoned
 *  both the persist and the flag in the same
 *  stroke. Executed by V236Test. */
fun placeCardRegistrationLive(
        desired: Set<String>,
        registered: Set<String>): Boolean =
    registered.containsAll(desired)

/** The persisted last-reconcile outcome
 *  (pure): "atMs|ok|registered|desired|error",
 *  error empty when the cycle was clean. The
 *  error text is flattened (no '|' or newline)
 *  so the record stays one line, five fields.
 *  Executed by V236Test. */
fun placeCardReconcileOutcome(
        atMs: Long, ok: Boolean,
        registered: Int, desired: Int,
        error: String?): String =
    listOf(atMs.toString(), if (ok) "1" else "0",
        registered.toString(), desired.toString(),
        (error ?: "").replace('|', ' ')
            .replace('\n', ' '))
        .joinToString("|")

/** One parsed reconcile outcome. */
data class PlaceCardReconcileOutcome(
    val atMs: Long, val ok: Boolean,
    val registered: Int, val desired: Int,
    val error: String)

/** Parse a persisted reconcile outcome (pure);
 *  null when the text is not one. */
fun placeCardReconcileOutcomeFromString(
        text: String): PlaceCardReconcileOutcome? {
    if (text.isBlank()) return null
    val parts = text.split("|")
    if (parts.size != 5) return null
    val at = parts[0].toLongOrNull() ?: return null
    val registered = parts[2].toIntOrNull()
        ?: return null
    val desired = parts[3].toIntOrNull()
        ?: return null
    return PlaceCardReconcileOutcome(at,
        parts[1] == "1", registered, desired,
        parts[4])
}

/** The reconcile entry diagnostics line (pure):
 *  the plan a cycle is about to execute. One of
 *  the v236 instrument lines — the v233 fault
 *  shipped with ZERO logging in this file, so a
 *  dead registration presented green on every
 *  surface; these lines exist so one rig
 *  reconcile convicts any recurrence by name. */
fun placeCardReconcileDiagLine(
        desired: Int, adds: Int, removes: Int,
        backend: PlaceCardBackend,
        lmPresent: Boolean): String =
    "placecard-reconcile desired=$desired" +
        " adds=$adds removes=$removes" +
        " backend=$backend lm=$lmPresent"

/** The per-add diagnostics line (pure): on
 *  failure it carries the exception's class and
 *  message VERBATIM — the line whose absence in
 *  v233 left a swallowed catch unnameable
 *  across three acceptance runs. */
fun placeCardAddDiagLine(recordId: String,
                         ok: Boolean,
                         error: Throwable?): String =
    if (ok) "placecard-add ok id=$recordId"
    else "placecard-add FAILED id=$recordId" +
        " ex=${error?.javaClass?.name}" +
        ": ${error?.message}"

/** The per-remove diagnostics line (pure). */
fun placeCardRemoveDiagLine(recordId: String,
                            error: Throwable?): String =
    if (error == null)
        "placecard-remove ok id=$recordId"
    else "placecard-remove FAILED id=$recordId" +
        " ex=${error.javaClass.name}" +
        ": ${error.message}"

/** The reconcile closing diagnostics line
 *  (pure): the persisted set's size against the
 *  desired size, and the first error if any. */
fun placeCardReconcileDoneDiagLine(
        ok: Boolean, persisted: Int, desired: Int,
        error: String?): String =
    "placecard-reconcile-done ok=$ok" +
        " persisted=$persisted desired=$desired" +
        (if (error.isNullOrBlank()) ""
         else " error=$error")

/** The capability publish diagnostics line
 *  (pure): the four legs' individual values, so
 *  a capable=0 states WHICH leg is down instead
 *  of reading as a live negative answer. */
fun placeCardCapabilityDiagLine(
        enabled: Boolean, fine: Boolean,
        background: Boolean, regLive: Boolean,
        capable: Boolean): String =
    "placecard-capability enabled=$enabled" +
        " fine=$fine background=$background" +
        " regLive=$regLive capable=$capable"

object PlaceCardGeofence {

    const val ACTION_TRIGGER =
        "com.walhsys.foldduo.PLACECARD_TRIGGER"
    const val EXTRA_PLACE_ID = "placeId"

    /** The backend the last reconciliation actually
     *  registered on. In this build always the
     *  framework backend (see the file header's
     *  named stop) — the settings honesty copy
     *  names THIS, never the elected one. */
    @Volatile var activeBackend: PlaceCardBackend =
        PlaceCardBackend.FRAMEWORK

    /** Whether the last reconciliation completed
     *  with the full folded set registered (or the
     *  machinery standing ready over an empty fold).
     *  v236: a MIRROR of the persisted-set
     *  derivation (placeCardRegistrationLive over
     *  the store's sets), kept for readers that
     *  already consult it — the capability signal
     *  itself derives from the persisted sets at
     *  publish time, so this flag can no longer
     *  poison it (the v233 fault: the flag started
     *  false at every process start and the
     *  publish heartbeat kept re-publishing that
     *  false as fresh). */
    @Volatile var lastRegistrationOk: Boolean = false

    /** The last capability leg tuple the publish
     *  path logged (v236 instrument dedupe): the
     *  four legs are DiagLog'd at publish whenever
     *  the tuple CHANGES, so the heartbeat's
     *  steady state doesn't flood the capped log
     *  while every transition is on the record. */
    @Volatile var lastCapabilityLegs: String = ""

    /** v237 (S-PERF-4): the birth dedupe —
     *  the signature + completion time of the
     *  last SUCCESSFUL cycle in THIS process.
     *  The audit's captured cold birth ran
     *  reconcile twice ~27 ms apart in one
     *  process (an activity recreation's
     *  second onCreate) — the second cycle
     *  re-derived the identical plan, re-paid
     *  the election probe and re-published,
     *  all ahead of the first frame. A repeat
     *  call whose signature (master switch,
     *  permission predicate, desired set,
     *  registered set) is identical inside
     *  the window skips straight to the
     *  capability publish — the heartbeat's
     *  process-start point — and does no
     *  platform work. Any real change moves
     *  the signature and runs in full, and a
     *  FAILED cycle never arms the dedupe:
     *  a failure is retried by the next
     *  trigger, not remembered as health.
     *  In-memory only, by design: a fresh
     *  process's first cycle always runs. */
    @Volatile private var lastCycleSignature:
        String? = null
    @Volatile private var lastCycleAtMs: Long = 0L
    private const val DEDUPE_WINDOW_MS = 30_000L

    /** Play services presence + availability,
     *  detected at registration time: the
     *  Geofencing client class resolves and the
     *  availability probe answers SUCCESS — all by
     *  reflection, so no Play-services dependency
     *  enters the build and a GMS-free device takes
     *  the framework path untouched. */
    fun gmsPresentAndAvailable(ctx: Context): Boolean =
        try {
            Class.forName(
                "com.google.android.gms.location" +
                    ".GeofencingClient")
            val availability = Class.forName(
                "com.google.android.gms.common" +
                    ".GoogleApiAvailability")
            val instance = availability
                .getMethod("getInstance")
                .invoke(null)
            val code = availability.getMethod(
                "isGooglePlayServicesAvailable",
                Context::class.java)
                .invoke(instance, ctx) as Int
            code == 0 // ConnectionResult.SUCCESS
        } catch (e: Throwable) { false }

    private fun triggerIntent(ctx: Context,
                              reg: PlaceCardRegistration):
            PendingIntent {
        val intent = Intent(ctx,
            PlaceCardTriggerReceiver::class.java)
            .setAction(ACTION_TRIGGER)
            .putExtra(EXTRA_PLACE_ID, reg.placeId)
        // v236 S3 — the convicted fault: this
        // PendingIntent MUST be mutable. A
        // proximity alert's whole mechanism is
        // the platform FILLING IN the
        // proximity-entering extra when the alert
        // fires, and the geofence path refuses an
        // immutable intent for it:
        // IllegalArgumentException "pending intent
        // must be mutable" — named verbatim by
        // the S1 instrument on the rig (30 Dec,
        // S2) after three acceptance runs in
        // which v232's FLAG_IMMUTABLE choice made
        // every registration throw into a
        // logging-free catch. The intent names
        // its receiver by explicit component, the
        // receiver is not exported, and the token
        // is handed only to LocationManager — the
        // platform is the only sender, and the
        // platform is exactly who must write to
        // it.
        // v238 (S-GEO-REMOVE): the request code
        // and flags come from the shared pure
        // helpers, so the removal side's lookup
        // derives them identically by
        // construction (see placeCardRemovalFlags
        // for the identity argument).
        return PendingIntent.getBroadcast(ctx,
            placeCardTriggerRequestCode(reg.recordId),
            intent, placeCardRegistrationFlags())
    }

    /** Reconcile the registered set against the
     *  fold: register/re-register on fold change,
     *  permission grant, device boot and process
     *  start; unregister on tombstone, revocation
     *  and the master switch going off. The set is
     *  reconciled, never accumulated. Publishes
     *  the capability signal at the end of every
     *  cycle. */
    fun reconcile(ctx: Context) {
        var firstError: Throwable? = null
        try {
            val store = BookSyncStore(ctx)
            val lm = ctx.getSystemService(
                Context.LOCATION_SERVICE)
                as? LocationManager
            val desired = if (store.placeCardEnabled &&
                placeCardFineGranted(ctx))
                geofenceRegistrations(
                    launcherPlaceCardState(store))
            else emptyList()
            val desiredIds = desired
                .map { it.recordId }.toSet()
            var registeredIds =
                placeCardRegisteredIds(
                    store.placeCardRegistered)
            val (toAdd, toRemove) =
                placeCardRegistrationPlan(desiredIds,
                    registeredIds)
            // v237 (S-PERF-4): the birth
            // dedupe — a repeat call whose
            // signature (every input the plan
            // derives from) is identical to
            // the last successful cycle's,
            // inside the window, skips to the
            // capability publish and does no
            // platform work. The audit's
            // captured birth ran this cycle
            // twice ~27 ms apart in one
            // process for exactly this repeat.
            val signature =
                placeCardReconcileSignature(
                    store.placeCardEnabled,
                    placeCardFineGranted(ctx),
                    desiredIds, registeredIds)
            if (signature == lastCycleSignature &&
                    System.currentTimeMillis() -
                        lastCycleAtMs <
                        DEDUPE_WINDOW_MS) {
                publishPlaceCardCapability(ctx)
                return
            }
            // v237 (S-PERF-4): the election
            // probe is paid ONLY when the
            // plan adds — an empty plan's
            // backend label cannot affect
            // anything, and the probe is two
            // reflective class loads on the
            // caller's thread (see the pure
            // helper). Non-empty plans keep
            // the v232 rule: consulted at
            // registration time, never cached.
            val elected = electPlaceCardBackend(
                placeCardElectionProbeNeeded(
                    toAdd.size) &&
                    gmsPresentAndAvailable(ctx))
            // The GMS adapter is not shipped in
            // this build (file header): the
            // registration backend is the framework
            // backend in every election state.
            activeBackend = registrationBackend(
                elected, gmsAdapterReady = false,
                gmsRegistrationFailed = false)
            // v236 instrument: the plan, on the
            // record before it executes.
            DiagLog.log(ctx, placeCardReconcileDiagLine(
                desiredIds.size, toAdd.size,
                toRemove.size, activeBackend,
                lm != null))
            var ok = lm != null
            if (lm != null) {
                val byId = desired.associateBy {
                    it.recordId }
                for (id in toRemove) {
                    // A removal needs only the intent
                    // identity: rebuild it from the id.
                    // v238 (S-GEO-REMOVE) CORRECTS the
                    // v236 note that stood here: it
                    // claimed the lookup "takes
                    // FLAG_NO_CREATE alone" because
                    // identity is flag-independent.
                    // Identity MATCHING is indeed
                    // flag- and extras-independent —
                    // but on Android 12+ the creation
                    // CALL still demands a mutability
                    // bit, NO_CREATE lookups included,
                    // so the v237 remove threw on
                    // every cycle. The flags now come
                    // from placeCardRemovalFlags():
                    // NO_CREATE + the creation
                    // construction's own mutability
                    // (the full identity argument is
                    // on that helper).
                    try {
                        val pi = PendingIntent
                            .getBroadcast(ctx,
                                placeCardTriggerRequestCode(
                                    id),
                                Intent(ctx,
                                    PlaceCardTriggerReceiver::
                                        class.java)
                                    .setAction(
                                        ACTION_TRIGGER),
                                placeCardRemovalFlags())
                        if (pi != null)
                            lm.removeProximityAlert(pi)
                        // v236: per-remove IMMEDIATE
                        // persistence — the persisted
                        // set moves with each success,
                        // never all-or-nothing at the
                        // end of the cycle.
                        registeredIds -= id
                        store.placeCardRegistered =
                            registeredIds.joinToString("\n")
                        DiagLog.log(ctx,
                            placeCardRemoveDiagLine(id,
                                null))
                    } catch (e: Throwable) {
                        ok = false
                        if (firstError == null)
                            firstError = e
                        DiagLog.log(ctx,
                            placeCardRemoveDiagLine(id, e))
                    }
                }
                for (id in toAdd) {
                    val reg = byId[id] ?: continue
                    try {
                        lm.addProximityAlert(
                            reg.latitude, reg.longitude,
                            reg.radiusM.toFloat(),
                            -1L, triggerIntent(ctx, reg))
                        // v236: per-add IMMEDIATE
                        // persistence — one binding's
                        // failure can no longer leave
                        // its successful siblings
                        // unrecorded (the v233
                        // all-or-nothing gate).
                        registeredIds += id
                        store.placeCardRegistered =
                            registeredIds.joinToString("\n")
                        DiagLog.log(ctx,
                            placeCardAddDiagLine(id,
                                true, null))
                    } catch (e: Throwable) {
                        // v236: the failure is NAMED
                        // (class + message) in the
                        // diagnostics — never again a
                        // bare ok=false.
                        ok = false
                        if (firstError == null)
                            firstError = e
                        DiagLog.log(ctx,
                            placeCardAddDiagLine(id,
                                false, e))
                    }
                }
            }
            val errorText = when {
                firstError != null ->
                    "${firstError!!.javaClass.name}: " +
                        "${firstError!!.message}"
                lm == null ->
                    "LocationManager unavailable"
                else -> null
            }
            // v236: the outcome is PERSISTED (time,
            // result, set sizes, first error), and
            // the live mirror is derived from the
            // persisted sets — the volatile-flag
            // poisoning dies here.
            store.placeCardReconcileOutcome =
                placeCardReconcileOutcome(
                    System.currentTimeMillis(), ok,
                    registeredIds.size, desiredIds.size,
                    errorText)
            DiagLog.log(ctx,
                placeCardReconcileDoneDiagLine(ok,
                    registeredIds.size, desiredIds.size,
                    errorText))
            lastRegistrationOk =
                placeCardRegistrationLive(desiredIds,
                    registeredIds) && lm != null
            // v237 (S-PERF-4): arm the birth
            // dedupe ONLY on a completed ok
            // cycle — a failure is retried by
            // the next trigger, never
            // remembered as health.
            if (ok) {
                lastCycleSignature = signature
                lastCycleAtMs =
                    System.currentTimeMillis()
            }
        } catch (e: Throwable) {
            lastRegistrationOk = false
            // v237: an outer failure disarms
            // the dedupe too — the next call
            // re-derives in full rather than
            // trusting a pre-failure signature.
            lastCycleSignature = null
            // v236: even the outer failure is named
            // and persisted — the third swallow of
            // the v233 stack is gone.
            DiagLog.log(ctx,
                "placecard-reconcile FAILED" +
                    " ex=${e.javaClass.name}" +
                    ": ${e.message}")
            try {
                val store = BookSyncStore(ctx)
                store.placeCardReconcileOutcome =
                    placeCardReconcileOutcome(
                        System.currentTimeMillis(),
                        false,
                        placeCardRegisteredIds(
                            store.placeCardRegistered)
                            .size,
                        -1,
                        "${e.javaClass.name}: " +
                            "${e.message}")
            } catch (e2: Throwable) { }
        }
        publishPlaceCardCapability(ctx)
    }

    /** The master switch's off path: every alert
     *  removed, the registered set cleared, and
     *  capable=false published in the same beat. */
    fun unregisterAll(ctx: Context) {
        try {
            val store = BookSyncStore(ctx)
            val lm = ctx.getSystemService(
                Context.LOCATION_SERVICE)
                as? LocationManager
            if (lm != null) {
                for (id in placeCardRegisteredIds(
                    store.placeCardRegistered)) {
                    // v238 (S-GEO-REMOVE): the same
                    // removal construction as the
                    // reconcile branch — this site
                    // carried the identical
                    // FLAG_NO_CREATE-alone fault
                    // (convicted by the same code,
                    // not separately exercised).
                    val pi = PendingIntent.getBroadcast(
                        ctx, placeCardTriggerRequestCode(
                            id),
                        Intent(ctx,
                            PlaceCardTriggerReceiver::
                                class.java)
                            .setAction(ACTION_TRIGGER),
                        placeCardRemovalFlags())
                    if (pi != null)
                        lm.removeProximityAlert(pi)
                }
            }
            store.placeCardRegistered = ""
            lastRegistrationOk = false
            // v236: the off path leaves an outcome
            // on the record too — a cleared set is
            // a fact, not an absence of one.
            store.placeCardReconcileOutcome =
                placeCardReconcileOutcome(
                    System.currentTimeMillis(), true,
                    0, 0, null)
            DiagLog.log(ctx,
                "placecard-unregister-all")
        } catch (e: Throwable) {
            DiagLog.log(ctx,
                "placecard-unregister-all FAILED" +
                    " ex=${e.javaClass.name}" +
                    ": ${e.message}")
        }
        publishPlaceCardCapability(ctx)
    }
}

/** The trigger receiver: proximity enter/exit from
 *  the framework backend, and device boot (the
 *  registration lifecycle's boot leg). Static,
 *  not exported — proximity PendingIntents name it
 *  by component, and nothing outside the app may
 *  fire a place trigger into it. */
class PlaceCardTriggerReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context,
                           intent: Intent) {
        try {
            when (intent.action) {
                Intent.ACTION_BOOT_COMPLETED -> {
                    PlaceCardGeofence.reconcile(ctx)
                    refreshPlaceCardUiState(ctx)
                }
                PlaceCardGeofence.ACTION_TRIGGER -> {
                    val placeId = intent.getStringExtra(
                        PlaceCardGeofence.EXTRA_PLACE_ID)
                        ?: return
                    val entering = intent.getBooleanExtra(
                        LocationManager
                            .KEY_PROXIMITY_ENTERING,
                        true)
                    // v236 instrument: an arrival is
                    // the feature's whole point — its
                    // firing (or a fault inside it)
                    // is on the record, never silent
                    // (the v233 receiver swallowed).
                    DiagLog.log(ctx,
                        "placecard-trigger place=" +
                            "$placeId entering=$entering")
                    if (entering) onPlaceCardEntered(
                        ctx, placeId)
                    else onPlaceCardExited(ctx, placeId)
                }
            }
        } catch (e: Throwable) {
            DiagLog.log(ctx,
                "placecard-receiver FAILED" +
                    " ex=${e.javaClass.name}" +
                    ": ${e.message}")
        }
    }
}
