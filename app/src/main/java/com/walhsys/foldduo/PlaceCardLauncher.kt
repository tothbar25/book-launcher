package com.walhsys.foldduo

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.walhsys.bookcore.sync.ExplicitFeedback
import com.walhsys.bookcore.sync.FeedbackAction
import com.walhsys.bookcore.sync.FeedbackSubjectKind
import com.walhsys.bookcore.sync.PlaceCardBinding
import com.walhsys.bookcore.sync.SYNC_PLACECARD_CATEGORY
import com.walhsys.bookcore.sync.SyncUpdate
import com.walhsys.bookcore.sync.feedbackGate
import com.walhsys.bookcore.sync.isSuppressed
import com.walhsys.bookcore.sync.placeCardState
import com.walhsys.bookcore.sync.resolvePlaceCardForPlace

/**
 * v232 (PlaceCard capsule section, S1): the
 * Launcher's consumption of PlaceCardCore
 * (BookCore 0.15.0) — the card↔place binding fold,
 * the trigger + usage stores, the candidate builder
 * for the capsule's WALLET_MOMENT seat, and the
 * capability signal the Wallet's fire-time election
 * reads (prep: audits/launcher-placecard-capsule-
 * prep-2026-12-29.md; core: PLACECARD-HANDOVER.md).
 *
 * The privacy shape is core's and is not redesigned
 * here: places are user-entered on the card in
 * Intent Wallet and matched ON-DEVICE only. A live
 * location is never a record, never stored and
 * never logged in this file — the trigger store
 * holds a placeId and a timestamp, nothing else.
 * The Launcher authors NO bindings (authoring is
 * the Wallet's "Places" section); it records the
 * verified binding updates the sync consume path
 * hands over, folds them with core's own fold, and
 * resolves with core's own rule — no local pick.
 */

// ---- constants -------------------------------------

/** The dwell (drawing spec §6.6, Q4 ruled): the
 *  card surfaces only after this much CONTINUOUS
 *  presence inside the place's radius. One number
 *  for every place. */
const val PLACECARD_DWELL_MS = 60_000L

/** The staleness cap (§6.6): with no exit event
 *  within this long after entry, the trigger reads
 *  stale and the candidate omits. */
const val PLACECARD_STALE_MS = 3L * 3600_000L

/** The light dismissal (§6.6): ✕ / swipe / menu
 *  "Not now" author NOT_NOW_UNTIL at now + 4h. */
const val PLACECARD_NOT_NOW_MS = 4L * 3600_000L

/** The Wallet's freshness bound for the capability
 *  signal: a signal is fresh strictly inside 24h. */
const val PLACECARD_SIGNAL_FRESH_MS = 24L * 3600_000L

/** The generic capsule card line, used when a
 *  binding carries no cardDisplayName (a binding
 *  written before the field existed). Spec §6.6. */
const val PLACECARD_GENERIC_CARD_LINE =
    "Loyalty card — tap to open"

/** The Settings saved-place row's card line when
 *  the binding carries no name. Spec §9.6. */
const val PLACECARD_SETTINGS_CARD_LINE = "Wallet card"

/** Bounded store, the feedback store's discipline. */
const val PLACECARD_UPDATES_CAP = 512

/** The provider method the Wallet reads the
 *  capability signal through (SyncProvider.call). */
const val PLACECARD_CAPABILITY_METHOD =
    "place-card-capability"

/** The Wallet package the tap hands off to. */
const val WALLET_PACKAGE = "com.walhsys.bookwallet"

// ---- the binding store + fold ----------------------

fun placeCardUpdatesFromString(text: String):
        List<SyncUpdate> =
    text.lines().filter { it.isNotBlank() }
        .mapNotNull {
            com.walhsys.bookcore.sync.parseSyncUpdate(it) }

fun placeCardUpdatesToString(
        updates: List<SyncUpdate>): String =
    updates.joinToString("\n") {
        com.walhsys.bookcore.sync
            .serialiseSyncUpdate(it) }

/** The fold-winner order for bindings, core's own
 *  (comparePlaceCardWriters): authored-at (the
 *  record's updatedAt), then origin deviceId, then
 *  update hash — so the store keeps exactly the
 *  update [placeCardState] would elect per binding,
 *  tombstones included (a tombstone winner must be
 *  kept, or an older binding would resurrect from
 *  the store). */
private fun placeCardWriterOrder(a: SyncUpdate,
                                 b: SyncUpdate): Int {
    val byTime = a.record.updatedAt
        .compareTo(b.record.updatedAt)
    if (byTime != 0) return byTime
    val byOrigin = a.originDeviceId
        .compareTo(b.originDeviceId)
    if (byOrigin != 0) return byOrigin
    return a.hash.compareTo(b.hash)
}

/** Merge [incoming] verified updates into the
 *  binding store: only place-card category updates
 *  are kept, one per binding record id, the fold
 *  winner under [placeCardWriterOrder]; bounded at
 *  [PLACECARD_UPDATES_CAP] with the oldest dropped
 *  first. Pure; executed by V232Test. */
fun mergePlaceCardUpdates(
        existing: List<SyncUpdate>,
        incoming: List<SyncUpdate>):
        List<SyncUpdate> {
    val byId = LinkedHashMap<String, SyncUpdate>()
    fun offer(u: SyncUpdate) {
        if (u.record.category !=
            SYNC_PLACECARD_CATEGORY) return
        val key = u.record.id
        val cur = byId[key]
        if (cur == null ||
            placeCardWriterOrder(u, cur) > 0)
            byId[key] = u
    }
    existing.forEach(::offer)
    incoming.forEach(::offer)
    var out = byId.values.sortedWith(
        compareBy({ it.record.updatedAt },
            { it.originDeviceId }, { it.hash }))
    if (out.size > PLACECARD_UPDATES_CAP)
        out = out.drop(out.size - PLACECARD_UPDATES_CAP)
    return out
}

/** Persist verified place-card updates from a
 *  consumed package. Called from consumeSyncFromApp
 *  with the updates that passed verify() — never
 *  with anything else (the fold verifies again on
 *  the way out regardless). A package carrying no
 *  binding updates leaves the store untouched. */
fun recordPlaceCardUpdates(store: BookSyncStore,
                           verified: List<SyncUpdate>) {
    if (verified.none { it.record.category ==
            SYNC_PLACECARD_CATEGORY }) return
    val merged = mergePlaceCardUpdates(
        placeCardUpdatesFromString(
            store.placeCardUpdates), verified)
    store.placeCardUpdates =
        placeCardUpdatesToString(merged)
}

/** The fleet's current bindings, folded by core's
 *  own fold from this device's persisted verified
 *  updates. [placeCardState] verifies every update
 *  again — a tampered stored line never reaches
 *  the fold. */
fun launcherPlaceCardState(store: BookSyncStore):
        List<PlaceCardBinding> =
    placeCardState(placeCardUpdatesFromString(
        store.placeCardUpdates))

// ---- trigger + usage stores ------------------------

/** The currently-triggered place: a placeId and
 *  the entry timestamp. Device-local, never
 *  synced, never exported — and never coordinates:
 *  the binding's user-picked coordinates already
 *  live in the record itself. */
data class PlaceCardTrigger(val placeId: String,
                            val enteredAtMs: Long)

fun placeCardTriggerToString(
        t: PlaceCardTrigger?): String =
    if (t == null) "" else
        t.placeId + "|" + t.enteredAtMs

fun placeCardTriggerFromString(
        text: String): PlaceCardTrigger? {
    if (text.isBlank()) return null
    val i = text.lastIndexOf('|')
    if (i <= 0) return null
    val at = text.substring(i + 1).toLongOrNull()
        ?: return null
    return PlaceCardTrigger(text.substring(0, i), at)
}

/** Where a trigger stands against the dwell and
 *  staleness rules (§6.6): still dwelling (no card
 *  yet), live (the card's moment), or stale (a
 *  missed exit must not pin a card all day). */
enum class PlaceCardTriggerPhase {
    DWELLING, LIVE, STALE }

fun placeCardTriggerPhase(trigger: PlaceCardTrigger,
                          nowMs: Long):
        PlaceCardTriggerPhase {
    val inside = nowMs - trigger.enteredAtMs
    return when {
        inside >= PLACECARD_STALE_MS ->
            PlaceCardTriggerPhase.STALE
        inside >= PLACECARD_DWELL_MS ->
            PlaceCardTriggerPhase.LIVE
        else -> PlaceCardTriggerPhase.DWELLING
    }
}

/** Usage: binding record id -> last-used timestamp
 *  (a tap, a surfacing acted on). Device-local
 *  behaviour data, supplied to core's resolution
 *  rule, never synced (the core contract). */
fun placeCardUsageFromString(text: String):
        Map<String, Long> =
    text.lines().filter { it.isNotBlank() }
        .mapNotNull { line ->
            val i = line.lastIndexOf('|')
            if (i <= 0) null else
                line.substring(0, i) to
                    (line.substring(i + 1)
                        .toLongOrNull() ?: return@mapNotNull null)
        }.toMap()

fun placeCardUsageToString(
        usage: Map<String, Long>): String =
    usage.entries.sortedBy { it.key }
        .joinToString("\n") { "${it.key}|${it.value}" }

fun recordPlaceCardUsage(store: BookSyncStore,
                         recordId: String, atMs: Long) {
    val usage = placeCardUsageFromString(
        store.placeCardUsage).toMutableMap()
    usage[recordId] = atMs
    store.placeCardUsage = placeCardUsageToString(usage)
}

// ---- the candidate builder -------------------------

/** The capsule's place-card candidate (pure;
 *  executed by V232Test): the ONE binding the
 *  capsule may surface for the triggered place, or
 *  null. The chain is the consumer contract's:
 *  master switch on -> a trigger stands -> the
 *  trigger is LIVE (dwell served, not stale) ->
 *  core's resolution over the place's bindings
 *  with this device's usage -> the FeedbackCore
 *  gate on the resolved binding (PLACE_CARD kind,
 *  subject = the binding's record id). A gated
 *  binding produces NO candidate — the gate wins
 *  before relevance, and no second card for the
 *  place is picked in its stead (core's rule:
 *  consumers surface exactly the resolved result,
 *  after the gate, and no other card). */
fun placeCardCandidate(
        trigger: PlaceCardTrigger?,
        state: List<PlaceCardBinding>,
        feedbackState: List<ExplicitFeedback>,
        usage: Map<String, Long>,
        nowMs: Long,
        enabled: Boolean): PlaceCardBinding? {
    if (!enabled || trigger == null) return null
    if (placeCardTriggerPhase(trigger, nowMs) !=
        PlaceCardTriggerPhase.LIVE) return null
    val resolved = resolvePlaceCardForPlace(state,
        trigger.placeId, usage) ?: return null
    if (isSuppressed(feedbackState,
            FeedbackSubjectKind.PLACE_CARD,
            resolved.recordId(), nowMs)) return null
    return resolved
}

/** The capsule card's second line (§6.6): the
 *  binding's cardDisplayName when present, the
 *  generic line when absent. */
fun placeCardCardLine(binding: PlaceCardBinding):
        String =
    binding.cardDisplayName
        ?: PLACECARD_GENERIC_CARD_LINE

/** The Settings saved-place row's card line
 *  (§9.6): the name when present, "Wallet card"
 *  when absent. */
fun placeCardSettingsCardLine(
        binding: PlaceCardBinding): String =
    binding.cardDisplayName
        ?: PLACECARD_SETTINGS_CARD_LINE

/** A saved place's row state (§9.6), read from the
 *  same gate the capsule obeys: SHOWING, hidden
 *  for now (a NOT_NOW_UNTIL is in force), or
 *  hidden by you (a DONT_SUGGEST / HIDE stands). */
enum class PlaceCardRowState {
    SHOWING, HIDDEN_FOR_NOW, HIDDEN_BY_YOU }

fun placeCardRowState(
        feedbackState: List<ExplicitFeedback>,
        binding: PlaceCardBinding,
        nowMs: Long): PlaceCardRowState {
    val gate = feedbackGate(feedbackState,
        FeedbackSubjectKind.PLACE_CARD,
        binding.recordId(), nowMs)
    if (!gate.suppressed) return PlaceCardRowState.SHOWING
    return if (gate.suppressingAction ==
        FeedbackAction.NOT_NOW_UNTIL)
        PlaceCardRowState.HIDDEN_FOR_NOW
    else PlaceCardRowState.HIDDEN_BY_YOU
}

// ---- the capability signal -------------------------

/** The capability signal, exactly the Wallet's
 *  adopted shape (prep §1.7): publisher id, capable
 *  boolean, published-at timestamp. Nothing else.
 *  Device-local: served only through the pin-gated
 *  provider method, never a sync record, never in
 *  the fleet log, never exported. */
data class PlaceCardCapability(
    val publisherId: String,
    val capable: Boolean,
    val publishedAtMs: Long)

fun placeCardSignalToString(
        s: PlaceCardCapability): String =
    s.publisherId + "|" +
        (if (s.capable) "1" else "0") + "|" +
        s.publishedAtMs

fun placeCardSignalFromString(
        text: String): PlaceCardCapability? {
    if (text.isBlank()) return null
    val parts = text.split("|")
    if (parts.size != 3) return null
    val at = parts[2].toLongOrNull() ?: return null
    return PlaceCardCapability(parts[0],
        parts[1] == "1", at)
}

/** The signal as the provider serves it: exactly
 *  three entries — no fourth field rides along. */
fun placeCardSignalFields(
        s: PlaceCardCapability): Map<String, Any> =
    linkedMapOf(
        "publisher" to s.publisherId,
        "capable" to s.capable,
        "publishedAt" to s.publishedAtMs)

/** What "capable" honestly means (§2.5 + the Q6
 *  answer this build ships): the master switch is
 *  on, FINE location is granted, BACKGROUND
 *  location is granted (without it triggers cannot
 *  fire while the user is elsewhere — a foreground-
 *  only registration is not "registration live"),
 *  and the registration machinery is live (the
 *  persisted registered set covers the folded set
 *  on the active backend; an empty fold is live
 *  when the machinery stands ready — v236 derives
 *  this leg from the persisted sets at publish
 *  time, never from a volatile flag). Pure;
 *  executed by V232Test. */
fun placeCardCapable(enabled: Boolean,
                     fineGranted: Boolean,
                     backgroundGranted: Boolean,
                     registrationLive: Boolean):
        Boolean =
    enabled && fineGranted && backgroundGranted &&
        registrationLive

/** The Launcher-side half of the Wallet's
 *  freshness contract: fresh strictly inside the
 *  24h bound (fresh at 24h−ε, stale at 24h+ε). */
fun placeCardSignalFresh(publishedAtMs: Long,
                         nowMs: Long): Boolean =
    publishedAtMs > 0L &&
        nowMs - publishedAtMs <
            PLACECARD_SIGNAL_FRESH_MS

/** Recompute the signal from the live facts and
 *  publish it (store it for the provider to serve).
 *  Called on every capability change (permission
 *  grant/revoke as observed at reconciliation,
 *  master-switch toggle, registration failure), on
 *  every registration cycle, and on capsule
 *  service / app starts — the heartbeat that keeps
 *  published-at inside the Wallet's 24h bound
 *  piggybacks on those existing lifecycle events;
 *  no wake-up exists for the signal alone. A
 *  revocation therefore writes capable=false in
 *  the same beat it is observed — never a stale
 *  capable=true left standing. */
fun publishPlaceCardCapability(ctx: Context) {
    try {
        val store = BookSyncStore(ctx)
        val fine = placeCardFineGranted(ctx)
        val background = placeCardBackgroundGranted(ctx)
        // v236: the registration leg derives from
        // the PERSISTED sets at publish time —
        // the desired set the fold + switch +
        // FINE imply, against the registered set
        // the store actually holds. v233 read a
        // volatile flag instead: it started false
        // at every process start, one failed add
        // poisoned it, and this publish heartbeat
        // kept re-publishing the false as FRESH,
        // so the Wallet's 24h freshness check
        // could never age the wrong answer out.
        val desiredIds = if (store.placeCardEnabled &&
            fine)
            geofenceRegistrations(
                launcherPlaceCardState(store))
                .map { it.recordId }.toSet()
        else emptySet()
        val regLive = placeCardRegistrationLive(
            desiredIds, placeCardRegisteredIds(
                store.placeCardRegistered))
        val capable = placeCardCapable(
            store.placeCardEnabled, fine, background,
            regLive)
        store.placeCardSignal = placeCardSignalToString(
            PlaceCardCapability(LAUNCHER_PACKAGE,
                capable, System.currentTimeMillis()))
        // v236 instrument: the four legs, logged
        // whenever the tuple changes — a future
        // capable=0 states which leg is down.
        val legs = placeCardCapabilityDiagLine(
            store.placeCardEnabled, fine, background,
            regLive, capable)
        if (legs !=
            PlaceCardGeofence.lastCapabilityLegs) {
            PlaceCardGeofence.lastCapabilityLegs = legs
            DiagLog.log(ctx, legs)
        }
    } catch (e: Throwable) {
        // The signal is an election input, never a
        // surface's lifeline: a fault here must not
        // break the caller (a settings toggle, a
        // service start).
    }
}

fun placeCardFineGranted(ctx: Context): Boolean =
    androidx.core.content.ContextCompat
        .checkSelfPermission(ctx,
            android.Manifest.permission
                .ACCESS_FINE_LOCATION) ==
        android.content.pm.PackageManager
            .PERMISSION_GRANTED

fun placeCardBackgroundGranted(ctx: Context): Boolean =
    androidx.core.content.ContextCompat
        .checkSelfPermission(ctx,
            android.Manifest.permission
                .ACCESS_BACKGROUND_LOCATION) ==
        android.content.pm.PackageManager
            .PERMISSION_GRANTED

// ---- the Wallet tap (Q3 contract, consumed) --------

/** Percent-escape one URI path segment: everything
 *  outside the unreserved set is escaped, so the
 *  cardRef arrives exactly as it appears in the
 *  binding. Pure; executed by V232Test. */
fun escapePlaceCardRef(ref: String): String {
    val sb = StringBuilder()
    for (b in ref.toByteArray(Charsets.UTF_8)) {
        val c = b.toInt() and 0xFF
        val ch = c.toChar()
        if (ch in 'A'..'Z' || ch in 'a'..'z' ||
            ch in '0'..'9' || ch == '-' || ch == '.' ||
            ch == '_' || ch == '~')
            sb.append(ch)
        else sb.append('%').append(
            "%02X".format(c))
    }
    return sb.toString()
}

/** THE TAP CONTRACT — consumed from the Wallet's
 *  receiving end, which governs (Dept: Intent
 *  Wallet, placecard-tap-contract.md, implemented
 *  by Wallet v0.1.12): bookwallet://card/{cardRef}
 *  — scheme "bookwallet", host "card", ONE path
 *  segment carrying the cardRef exactly as it
 *  appears in the binding, URL-escaped. The link
 *  carries nothing else: no code, no payload, no
 *  place data. The Wallet guarantees the route
 *  (lock first if locked, then the card's code
 *  surface; gone card -> Home with a plain line;
 *  a dismissed binding still opens — dismissal
 *  governs unprompted surfacing only). No
 *  handshake, no return value. */
fun placeCardWalletUri(cardRef: String): String =
    "bookwallet://card/" + escapePlaceCardRef(cardRef)

fun placeCardWalletPresent(ctx: Context): Boolean =
    try {
        val intent = Intent(Intent.ACTION_VIEW,
            Uri.parse(placeCardWalletUri("probe")))
        ctx.packageManager.resolveActivity(intent, 0) !=
            null
    } catch (e: Throwable) { false }

/** Fire the tap: record usage first (device-local,
 *  the resolution rule's input), then hand off.
 *  Returns false when the Wallet cannot take the
 *  link (absent/uninstalled since the binding was
 *  authored) — the caller renders the card's
 *  non-tap state then, never a dead tap. */
fun openPlaceCardInWallet(ctx: Context,
                          binding: PlaceCardBinding):
        Boolean {
    recordPlaceCardUsage(BookSyncStore(ctx),
        binding.recordId(), System.currentTimeMillis())
    val intent = Intent(Intent.ACTION_VIEW,
        Uri.parse(placeCardWalletUri(binding.cardRef)))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try {
        if (ctx.packageManager.resolveActivity(
                intent, 0) == null) false
        else { ctx.startActivity(intent); true }
    } catch (e: Throwable) { false }
}

// ---- live UI state ---------------------------------

/** The capsule's place-card state, recomputed from
 *  the stores by [refreshPlaceCardUiState] on the
 *  capsule probe's beat, on trigger events and on
 *  settings acts — the composable renders only
 *  this, so the card on screen and the plan can
 *  never disagree about which binding stands. */
object PlaceCardUiState {
    var binding by mutableStateOf<PlaceCardBinding?>(
        null)
    var walletPresent by mutableStateOf(true)
    /** Bumped whenever the underlying stores move;
     *  the dwell wake-up and the staleness boundary
     *  ride the probe's recomposition, not a timer
     *  of their own. */
    var tick by mutableStateOf(0)
}

fun refreshPlaceCardUiState(ctx: Context) {
    try {
        val store = BookSyncStore(ctx)
        val candidate = placeCardCandidate(
            placeCardTriggerFromString(
                store.placeCardTrigger),
            launcherPlaceCardState(store),
            fleetFeedbackStateCached(store),
            placeCardUsageFromString(store.placeCardUsage),
            System.currentTimeMillis(),
            store.placeCardEnabled)
        PlaceCardUiState.binding = candidate
        if (candidate != null)
            PlaceCardUiState.walletPresent =
                placeCardWalletPresent(ctx)
        PlaceCardUiState.tick++
    } catch (e: Throwable) {
        // The capsule must never break on this
        // section's state; absence is the failure
        // shape, never a crash.
        PlaceCardUiState.binding = null
    }
}

/** A place entry, from the geofence receiver: the
 *  trigger stands from NOW; the dwell runs from
 *  here. An entry for another place replaces the
 *  standing trigger (the store holds the one
 *  currently-triggered place, prep §2.1). */
fun onPlaceCardEntered(ctx: Context, placeId: String) {
    val store = BookSyncStore(ctx)
    val current = placeCardTriggerFromString(
        store.placeCardTrigger)
    if (current == null || current.placeId != placeId)
        store.placeCardTrigger = placeCardTriggerToString(
            PlaceCardTrigger(placeId,
                System.currentTimeMillis()))
    refreshPlaceCardUiState(ctx)
}

/** A place exit: leaving early resets the dwell to
 *  zero (§6.6); leaving after surfacing clears the
 *  card. Only the standing place's exit clears it. */
fun onPlaceCardExited(ctx: Context, placeId: String) {
    val store = BookSyncStore(ctx)
    val current = placeCardTriggerFromString(
        store.placeCardTrigger)
    if (current != null && current.placeId == placeId)
        store.placeCardTrigger = ""
    refreshPlaceCardUiState(ctx)
}
