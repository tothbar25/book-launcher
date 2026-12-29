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
 * NAMED STOP (this build): the GMS registration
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
 *
 * Radius guidance (adopted): 100 m floor, ~150 m
 * default; per-place radii clamp at 100 m at the
 * registration boundary (the record itself is
 * never rewritten). No polling, ever: lacking
 * capability means absence, not a fallback loop.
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
     *  The capability signal reads this. */
    @Volatile var lastRegistrationOk: Boolean = false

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
        return PendingIntent.getBroadcast(ctx,
            reg.recordId.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE)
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
            val registeredIds = store.placeCardRegistered
                .lines().filter { it.isNotBlank() }
                .toSet()
            val (toAdd, toRemove) =
                placeCardRegistrationPlan(desiredIds,
                    registeredIds)
            val elected = electPlaceCardBackend(
                gmsPresentAndAvailable(ctx))
            // The GMS adapter is not shipped in
            // this build (file header): the
            // registration backend is the framework
            // backend in every election state.
            activeBackend = registrationBackend(
                elected, gmsAdapterReady = false,
                gmsRegistrationFailed = false)
            var ok = lm != null
            if (lm != null) {
                val byId = desired.associateBy {
                    it.recordId }
                for (id in toRemove) {
                    // A removal needs only the intent
                    // identity: rebuild it from the id.
                    val pi = PendingIntent.getBroadcast(
                        ctx, id.hashCode(),
                        Intent(ctx,
                            PlaceCardTriggerReceiver::
                                class.java)
                            .setAction(ACTION_TRIGGER),
                        PendingIntent.FLAG_NO_CREATE or
                            PendingIntent.FLAG_IMMUTABLE)
                    if (pi != null)
                        lm.removeProximityAlert(pi)
                }
                for (id in toAdd) {
                    val reg = byId[id] ?: continue
                    try {
                        lm.addProximityAlert(
                            reg.latitude, reg.longitude,
                            reg.radiusM.toFloat(),
                            -1L, triggerIntent(ctx, reg))
                    } catch (e: Throwable) { ok = false }
                }
            }
            if (ok) store.placeCardRegistered =
                desiredIds.joinToString("\n")
            // Machinery-liveness: the reconciliation
            // completed with the folded set registered
            // (an empty fold reconciles trivially —
            // prep §2.5: capability is about the
            // surface standing ready). The switch and
            // permission legs of the capability
            // definition read their own facts, so a
            // completed reconciliation is the whole
            // of this leg.
            lastRegistrationOk = ok && lm != null
        } catch (e: Throwable) {
            lastRegistrationOk = false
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
                for (id in store.placeCardRegistered
                    .lines().filter { it.isNotBlank() }) {
                    val pi = PendingIntent.getBroadcast(
                        ctx, id.hashCode(),
                        Intent(ctx,
                            PlaceCardTriggerReceiver::
                                class.java)
                            .setAction(ACTION_TRIGGER),
                        PendingIntent.FLAG_NO_CREATE or
                            PendingIntent.FLAG_IMMUTABLE)
                    if (pi != null)
                        lm.removeProximityAlert(pi)
                }
            }
            store.placeCardRegistered = ""
            lastRegistrationOk = false
        } catch (e: Throwable) { }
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
                    if (entering) onPlaceCardEntered(
                        ctx, placeId)
                    else onPlaceCardExited(ctx, placeId)
                }
            }
        } catch (e: Throwable) { }
    }
}
