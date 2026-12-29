package com.walhsys.foldduo

import android.content.Context
import android.os.Build
import com.walhsys.bookcore.sync.BridgePeerInput
import com.walhsys.bookcore.sync.DeviceIntegritySignal
import com.walhsys.bookcore.sync.DeviceIntegrityState
import com.walhsys.bookcore.sync.DeviceIntegrityVerdict
import com.walhsys.bookcore.sync.FleetSecurityEvent
import com.walhsys.bookcore.sync.FleetSecurityEventType
import com.walhsys.bookcore.sync.SyncIdentity
import com.walhsys.bookcore.sync.SyncUpdate
import com.walhsys.bookcore.sync.classifyFleetSecurity
import com.walhsys.bookcore.sync.deviceIntegrityVerdict
import com.walhsys.bookcore.sync.parseSyncUpdate
import com.walhsys.bookcore.sync.rotationFromRecord
import com.walhsys.bookcore.sync.serialiseSyncUpdate
import java.io.File

/**
 * v228 (S-NOTICE) — fleet-security surfacing for
 * the Launcher, the family-standard shape (the
 * Vault's v0.5.30 FleetNotice.java is the pattern;
 * the CLASSIFICATION is the core's —
 * FleetSecurityCore.classifyFleetSecurity, core
 * 0.10.0, consumed via 0.11.0): routine rotation
 * = silence, a new device = one calm NOTICE, an
 * unexplained key change = the ONE WARNING class.
 * This file owns none of that judgement — it owns
 * the evidence supply, the surfacing rules and
 * the platform integrity probe.
 *
 * THE EVIDENCE STORE. The core classifier eats a
 * list of verified updates (a log). This app
 * persists record stores, not an update log, so
 * the input is supplied honestly by a bounded
 * local evidence store (BookSyncStore
 * .fleetEvidence): every update that verify()
 * passed inside a consumed package is persisted
 * via the core's own serialiseSyncUpdate /
 * parseSyncUpdate, pruned to ALL rotation-record
 * updates (they are the lineage evidence that
 * keeps explained rotations silent) plus the
 * NEWEST update per origin, hard cap
 * [FLEET_EVIDENCE_CAP]. Local-only: never served
 * (pullStateLog is unchanged), never exported
 * (BACKUP_DEVICE_KEYS), cleared by a level-3
 * wipe.
 *
 * SURFACING (mirrors FleetNotice.java exactly):
 * notices live on the Sync page's "Your devices"
 * surface, never as pop-ups, never blocking. A
 * notice the user has SEEN stops being fresh but
 * stays listed as fleet history while the device
 * is paired. The warning class is never
 * dismissible into silence while the unexplained
 * state persists. The device-integrity verdict
 * is a STANDING property of this device, not an
 * event: surfaced once on first detection and
 * once per state change, dismissible, and it
 * never blocks, degrades or locks anything. All
 * wording is plain (P9) — the core's canonical
 * detail strings render verbatim.
 */

const val FLEET_EVIDENCE_CAP = 256

// ---- the evidence store ---------------------------

fun fleetEvidenceFromString(text: String):
        List<SyncUpdate> =
    text.lines().filter { it.isNotBlank() }
        .mapNotNull { parseSyncUpdate(it) }

fun fleetEvidenceToString(
        updates: List<SyncUpdate>): String =
    updates.joinToString("\n") {
        serialiseSyncUpdate(it) }

/** Merge [incoming] verified updates into the
 *  evidence list under the pruning rule: every
 *  rotation-record update is kept (deduplicated
 *  by its serialised line); for non-rotation
 *  updates only the newest per origin survives
 *  (by timestamp, then seq); the whole store is
 *  hard-capped at [FLEET_EVIDENCE_CAP] — when the
 *  cap binds, the oldest non-rotation updates go
 *  first, then the oldest rotations. Pure and
 *  executed by V228Test. */
fun mergeFleetEvidence(
        existing: List<SyncUpdate>,
        incoming: List<SyncUpdate>):
        List<SyncUpdate> {
    val rotations = LinkedHashMap<String,
        SyncUpdate>()
    val newestByOrigin = LinkedHashMap<String,
        SyncUpdate>()
    fun offer(u: SyncUpdate) {
        if (rotationFromRecord(u.record) != null) {
            rotations.putIfAbsent(
                serialiseSyncUpdate(u), u)
        } else {
            val cur = newestByOrigin[
                u.originDeviceId]
            if (cur == null ||
                    u.timestamp > cur.timestamp ||
                    (u.timestamp == cur.timestamp &&
                        u.seq > cur.seq))
                newestByOrigin[u.originDeviceId] = u
        }
    }
    existing.forEach(::offer)
    incoming.forEach(::offer)
    var out = (rotations.values +
        newestByOrigin.values)
        .sortedWith(compareBy({ it.timestamp },
            { it.originDeviceId }, { it.seq }))
    if (out.size > FLEET_EVIDENCE_CAP) {
        val excess = out.size - FLEET_EVIDENCE_CAP
        val nonRot = out.filter {
            rotationFromRecord(it.record) == null }
        val rot = out.filter {
            rotationFromRecord(it.record) != null }
        out = if (nonRot.size >= excess)
            (rot + nonRot.drop(excess))
                .sortedWith(compareBy({ it.timestamp },
                    { it.originDeviceId }, { it.seq }))
        else
            rot.drop(excess - nonRot.size)
    }
    return out
}

/** Persist verified updates from a consumed
 *  package into the evidence store. Called from
 *  consumeSyncFromApp with the updates that
 *  passed verify() — never with anything else. */
fun recordFleetEvidence(store: BookSyncStore,
                        verified: List<SyncUpdate>) {
    if (verified.isEmpty()) return
    val merged = mergeFleetEvidence(
        fleetEvidenceFromString(store.fleetEvidence),
        verified)
    store.fleetEvidence =
        fleetEvidenceToString(merged)
}

/** v228: a level-3 wipe clears the whole
 *  fleet-security + rendezvous local state —
 *  the evidence store, the seen-tracking, the
 *  discovered endpoints, the rendezvous status
 *  and cadence memory, and the integrity
 *  bookkeeping. Called from both level-3 paths
 *  in Wipe.kt (own wipe + received epoch).
 *  v230: the same clear also drops this device's
 *  persisted explicit-feedback copy and the
 *  search cooldown deadlines — per-device sync
 *  state of the same class. (Fleet acts still in
 *  force re-arrive from the fleet; the wipe's own
 *  semantics for learned/feedback data are the
 *  level definitions in Wipe.kt, unchanged.) */
fun clearFleetSecurityState(store: BookSyncStore) {
    store.fleetEvidence = ""
    store.fleetNoticeSeen = ""
    store.peerEndpoints = ""
    store.rendezvousStatus = ""
    store.rendezvousPosted = ""
    store.fleetIntegrity = ""
    store.feedbackUpdates = ""
    store.searchCooldowns = ""
    // v232 (PlaceCard): the same clear drops this
    // device's binding copies, trigger, usage map,
    // registered set and capability signal — the
    // section's per-device state of the same class.
    // (Bindings still in force re-arrive from the
    // fleet; registrations reconcile against the
    // emptied fold at the next start.)
    store.placeCardUpdates = ""
    store.placeCardTrigger = ""
    store.placeCardUsage = ""
    store.placeCardSignal = ""
    store.placeCardRegistered = ""
}

// ---- classification -------------------------------

/** The fleet's known-peer inputs: every paired
 *  device (any source — cross-device pairings
 *  and same-device auto-app peers alike are
 *  fleet members), as the bridge/classifier
 *  shape. */
fun fleetPeerInputs(store: BookSyncStore):
        List<BridgePeerInput> =
    parsePairedDevices(store.pairedDevices)
        .map { d ->
            BridgePeerInput(
                d.identity.deviceId,
                d.identity.fingerprint,
                d.identity.deviceName,
                d.identity.signPublicKeyB64,
                d.identity.agreePublicKeyB64,
                maxOf(d.lastImportAt,
                    d.lastExportAt,
                    d.lastVerifiedAt, d.pairedAt))
        }

/** Classify the fleet's current events from the
 *  evidence store. Names the core has not been
 *  told are attached here from the pairing
 *  record, where this device learned them. */
fun fleetSecurityEvents(store: BookSyncStore):
        List<FleetSecurityEvent> {
    val own = ensureSyncIdentity(store)
    val events = classifyFleetSecurity(
        fleetEvidenceFromString(store.fleetEvidence),
        fleetPeerInputs(store), own)
    val names = parsePairedDevices(
        store.pairedDevices)
        .associate { it.identity.deviceId to
            it.identity.deviceName }
    return events.map { e ->
        if (e.displayName.isNullOrBlank()) {
            val n = names[e.deviceId]
            if (!n.isNullOrBlank())
                e.copy(displayName = n) else e
        } else e
    }
}

// ---- the surfacing model (FleetNotice port) -------

const val FLEET_KIND_NOTICE = 1
const val FLEET_KIND_WARNING = 2

/** One classified event, as the surface carries
 *  it. Mirrors the Vault's FleetNotice.Event. */
data class FleetEvent(
    val kind: Int,
    val deviceId: String,
    val displayName: String?,
    val fingerprint: String,
    val observedDeviceId: String?,
    val observedFingerprint: String?,
    val detail: String
) {
    /** Stable identity of this event for
     *  seen-tracking: kind + concerned device +
     *  observed identity. A genuinely new change
     *  produces a new key and is news again; the
     *  same state reclassified is not. */
    fun key(): String = "$kind|$deviceId|" +
        (observedDeviceId ?: "")

    companion object {
        fun of(e: FleetSecurityEvent): FleetEvent =
            FleetEvent(
                if (e.type ==
                    FleetSecurityEventType
                        .WARNING_UNEXPLAINED_KEY_CHANGE)
                    FLEET_KIND_WARNING
                else FLEET_KIND_NOTICE,
                e.deviceId, e.displayName,
                e.fingerprint, e.observedDeviceId,
                e.observedFingerprint, e.detail)
    }
}

/** One surface entry: the event + whether it is
 *  still fresh (unseen). */
data class FleetEntry(val event: FleetEvent,
                      val fresh: Boolean)

/** The entries the devices surface renders, in
 *  order: warnings first (the one warning class
 *  outranks news), then notices. */
fun fleetEntries(events: List<FleetEvent>,
                 seen: Map<String, String>):
        List<FleetEntry> {
    val out = mutableListOf<FleetEntry>()
    for (pass in 0..1)
        for (e in events) {
            val warn = e.kind == FLEET_KIND_WARNING
            if ((pass == 0) != warn) continue
            out.add(FleetEntry(e,
                e.key() !in seen))
        }
    return out
}

/** Mark every currently-listed event seen (the
 *  surface rendered). Returns the updated map. */
fun fleetMarkSeen(seen: Map<String, String>,
                  events: List<FleetEvent>,
                  nowMs: Long):
        Map<String, String> {
    val out = LinkedHashMap(seen)
    for (e in events)
        out[e.key()] = nowMs.toString()
    return out
}

/** The seen map as persisted: "eventKey|seenAtMs"
 *  lines (the key itself contains '|' — the
 *  timestamp is split off at the LAST one). */
fun fleetSeenFromString(text: String):
        Map<String, String> {
    val out = LinkedHashMap<String, String>()
    for (line in text.lines()) {
        if (line.isBlank()) continue
        val i = line.lastIndexOf('|')
        if (i <= 0) continue
        out[line.substring(0, i)] =
            line.substring(i + 1)
    }
    return out
}

fun fleetSeenToString(seen: Map<String, String>):
        String =
    seen.entries.joinToString("\n") {
        "${it.key}|${it.value}" }

/** Plain-words line for a new-device notice: the
 *  device is named by the name learned at
 *  pairing when there is one, else by its
 *  check-words fingerprint — never a bare id
 *  alone. (The Vault's wording, verbatim.) */
fun fleetNoticeLine(e: FleetEvent): String {
    val name = e.displayName?.takeIf {
        it.isNotBlank() } ?: "Device ${e.fingerprint}"
    return name + " joined your devices. If you " +
        "didn't pair it, remove it below."
}

/** Plain-words line for the warning class. (The
 *  Vault's wording, verbatim.) */
fun fleetWarningLine(e: FleetEvent): String {
    val name = e.displayName?.takeIf {
        it.isNotBlank() } ?: "Device ${e.fingerprint}"
    return name + "'s sync key changed without " +
        "the signed record that normally explains " +
        "a change like this. If the device was " +
        "reset or replaced, remove it below and " +
        "pair it again. If you don't recognise " +
        "this, revoke it."
}

/** The surface's full model for the Sync page:
 *  classified events, ordered, with freshness —
 *  and the render marks them seen, exactly as
 *  the Vault's surface does. */
fun fleetSurfaceEntries(store: BookSyncStore):
        List<FleetEntry> {
    val events = fleetSecurityEvents(store)
        .map { FleetEvent.of(it) }
    val seen = fleetSeenFromString(
        store.fleetNoticeSeen)
    val entries = fleetEntries(events, seen)
    if (events.isNotEmpty())
        store.fleetNoticeSeen = fleetSeenToString(
            fleetMarkSeen(seen, events,
                System.currentTimeMillis()))
    return entries
}

// ---- device integrity: standing, local, quiet -----

const val INTEGRITY_CLEAN = 0
const val INTEGRITY_APPEARS_COMPROMISED = 1
const val INTEGRITY_UNKNOWN = 2

fun integrityStateCode(
        state: DeviceIntegrityState): Int =
    when (state) {
        DeviceIntegrityState.CLEAN ->
            INTEGRITY_CLEAN
        DeviceIntegrityState
            .APPEARS_COMPROMISED ->
            INTEGRITY_APPEARS_COMPROMISED
        DeviceIntegrityState.UNKNOWN ->
            INTEGRITY_UNKNOWN
    }

/** Surfacing rule for the standing integrity
 *  entry (the Vault's FleetNotice
 *  .integrityNoticeDue, verbatim semantics): due
 *  exactly when the state is APPEARS_COMPROMISED
 *  and neither the surfacing nor a dismissal
 *  belongs to the current epoch. CLEAN and
 *  UNKNOWN never raise the notice. */
fun integrityNoticeDue(state: Int, epoch: Long,
                       surfacedEpoch: Long,
                       dismissedEpoch: Long):
        Boolean {
    if (state != INTEGRITY_APPEARS_COMPROMISED)
        return false
    return surfacedEpoch < epoch &&
        dismissedEpoch < epoch
}

/** The integrity surfacing bookkeeping:
 *  (stateCode, epoch, surfacedEpoch,
 *  dismissedEpoch). The epoch bumps every time
 *  the verdict STATE changes (away and back
 *  counts), so a dismissal holds for the rest of
 *  one state and a change surfaces once more. */
data class IntegrityBook(val state: Int = -1,
                         val epoch: Long = 0L,
                         val surfaced: Long = 0L,
                         val dismissed: Long = 0L) {
    fun serialise(): String =
        "$state|$epoch|$surfaced|$dismissed"

    companion object {
        fun parse(text: String): IntegrityBook {
            val p = text.split("|")
            if (p.size != 4) return IntegrityBook()
            return IntegrityBook(
                p[0].toIntOrNull() ?: -1,
                p[1].toLongOrNull() ?: 0L,
                p[2].toLongOrNull() ?: 0L,
                p[3].toLongOrNull() ?: 0L)
        }
    }
}

/** Advance the bookkeeping for a fresh verdict:
 *  a state change starts a new epoch. Pure;
 *  executed by V228Test. */
fun integrityBookAdvance(book: IntegrityBook,
                         stateCode: Int):
        IntegrityBook =
    if (book.state == stateCode) book
    else book.copy(state = stateCode,
        epoch = book.epoch + 1)

/** The platform probe: which of the core's named
 *  signals this device shows. Reports signal
 *  NAMES only into the core verdict — the paths,
 *  packages and properties probed are this app's
 *  platform business. Returns (probeCompleted,
 *  observedSignals). */
fun probeDeviceIntegrity(ctx: Context):
        Pair<Boolean, Set<DeviceIntegritySignal>> {
    val signals = mutableSetOf<DeviceIntegritySignal>()
    return try {
        val suPaths = listOf(
            "/system/bin/su", "/system/xbin/su",
            "/sbin/su", "/system/su",
            "/system/bin/.ext/.su",
            "/system/usr/we-need-root/su",
            "/system/app/Superuser.apk",
            "/data/local/su", "/data/local/bin/su",
            "/data/local/xbin/su")
        if (suPaths.any { File(it).exists() })
            signals.add(
                DeviceIntegritySignal.SU_BINARY)
        val rootManagers = listOf(
            "com.topjohnwu.magisk",
            "eu.chainfire.supersu",
            "com.noshufou.android.su",
            "com.koushikdutta.superuser",
            "com.thirdparty.superuser",
            "com.yellowes.su", "me.phh.superuser",
            "com.kingroot.kinguser", "com.kingo.root")
        val pm = ctx.packageManager
        if (rootManagers.any { pkg ->
                try {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(pkg, 0)
                    true
                } catch (e: Exception) { false }
            })
            signals.add(DeviceIntegritySignal
                .ROOT_MANAGER_PACKAGE)
        if (Build.TAGS?.contains("test-keys") ==
                true)
            signals.add(DeviceIntegritySignal
                .TEST_KEYS_BUILD)
        fun sysProp(name: String): String? = try {
            val c = Class.forName(
                "android.os.SystemProperties")
            val m = c.getMethod("get",
                String::class.java,
                String::class.java)
            (m.invoke(null, name, "") as? String)
                ?.takeIf { it.isNotBlank() }
        } catch (e: Exception) { null }
        when (sysProp("ro.boot.verifiedbootstate")) {
            "orange" -> signals.add(
                DeviceIntegritySignal
                    .BOOTLOADER_UNLOCKED)
            "red", "yellow" -> signals.add(
                DeviceIntegritySignal
                    .VERIFIED_BOOT_FAILED)
        }
        if (sysProp("ro.boot.flash.locked") == "0")
            signals.add(DeviceIntegritySignal
                .BOOTLOADER_UNLOCKED)
        if (sysProp("ro.boot.vbmeta.device_state")
                == "unlocked")
            signals.add(DeviceIntegritySignal
                .BOOTLOADER_UNLOCKED)
        true to signals
    } catch (e: Exception) {
        false to signals
    }
}

/** Probe this device and fold the standing
 *  bookkeeping: returns the core verdict and
 *  whether its notice is DUE (first detection or
 *  a state change not yet surfaced/dismissed
 *  this epoch). */
fun refreshIntegrity(ctx: Context,
                     store: BookSyncStore):
        Pair<DeviceIntegrityVerdict, Boolean> {
    val (completed, signals) =
        probeDeviceIntegrity(ctx)
    val verdict = deviceIntegrityVerdict(completed,
        signals)
    val code = integrityStateCode(verdict.state)
    val book = integrityBookAdvance(
        IntegrityBook.parse(store.fleetIntegrity),
        code)
    store.fleetIntegrity = book.serialise()
    return verdict to integrityNoticeDue(code,
        book.epoch, book.surfaced, book.dismissed)
}

/** Record that the integrity notice was
 *  surfaced at the current epoch. */
fun markIntegritySurfaced(store: BookSyncStore) {
    val book = IntegrityBook.parse(
        store.fleetIntegrity)
    store.fleetIntegrity = book.copy(
        surfaced = book.epoch).serialise()
}

/** Record a dismissal at the current epoch: the
 *  notice holds for the rest of this state and
 *  returns only on a state change. */
fun dismissIntegrityNotice(store: BookSyncStore) {
    val book = IntegrityBook.parse(
        store.fleetIntegrity)
    store.fleetIntegrity = book.copy(
        dismissed = book.epoch).serialise()
}
