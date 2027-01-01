package com.walhsys.foldduo

import com.walhsys.bookcore.sync.SIBLING_PROBE_FAILED
import com.walhsys.bookcore.sync.SIBLING_PROBE_LIVE
import com.walhsys.bookcore.sync.SIBLING_PROBE_PROBING
import com.walhsys.bookcore.sync.SYNC_EXTRA_CLAIMED
import com.walhsys.bookcore.sync.SYNC_EXTRA_CODE
import com.walhsys.bookcore.sync.SYNC_EXTRA_NONCE
import com.walhsys.bookcore.sync.SYNC_EXTRA_PAIRING
import com.walhsys.bookcore.sync.SYNC_EXTRA_PROOF
import com.walhsys.bookcore.sync.SYNC_EXTRA_REASON
import com.walhsys.bookcore.sync.SYNC_PROVIDER_HELLO
import com.walhsys.bookcore.sync.SYNC_PROVIDER_PING
import com.walhsys.bookcore.sync.SYNC_PROVIDER_PROVE
import com.walhsys.bookcore.sync.SYNC_REASON_CERT_MISMATCH
import com.walhsys.bookcore.sync.SYNC_REASON_NO_ANSWER
import com.walhsys.bookcore.sync.SYNC_REASON_PAUSED
import com.walhsys.bookcore.sync.SYNC_REASON_PROOF_FAILED
import com.walhsys.bookcore.sync.SYNC_REASON_TIMEOUT
import com.walhsys.bookcore.sync.SYNC_REVOCATION_CATEGORY
import com.walhsys.bookcore.sync.SiblingLinkStatus
import com.walhsys.bookcore.sync.autoJoinAckBytes
import com.walhsys.bookcore.sync.autoJoinChallengeBytes
import com.walhsys.bookcore.sync.ExplicitFeedback
import com.walhsys.bookcore.sync.FeedbackAction
import com.walhsys.bookcore.sync.FeedbackSubjectKind
import com.walhsys.bookcore.sync.SyncRecord
import com.walhsys.bookcore.sync.browsingSuggestionsFromRecords
import com.walhsys.bookcore.sync.clearRejectsFor
import com.walhsys.bookcore.sync.createSyncUpdate
import com.walhsys.bookcore.sync.decryptSyncPackage
import com.walhsys.bookcore.sync.dedupeRejectLog
import com.walhsys.bookcore.sync.ecPublicKey
import com.walhsys.bookcore.sync.ecosystemSiblings
import com.walhsys.bookcore.sync.encryptSyncPayload
import com.walhsys.bookcore.sync.filterSyncRecords
import com.walhsys.bookcore.sync.intentSyncStatusLabel
import com.walhsys.bookcore.sync.isForeignSyncCategory
import com.walhsys.bookcore.sync.joinBackoffActive
import com.walhsys.bookcore.sync.mergeSyncRecords
import com.walhsys.bookcore.sync.normaliseSyncReason
import com.walhsys.bookcore.sync.pairingCode
import com.walhsys.bookcore.sync.parsePairingCode
import com.walhsys.bookcore.sync.parseSiblingLink
import com.walhsys.bookcore.sync.parseSyncRecords
import com.walhsys.bookcore.sync.serialiseRecordForLog
import com.walhsys.bookcore.sync.serialiseSyncPayload
import com.walhsys.bookcore.sync.serialiseSyncRecords
import com.walhsys.bookcore.sync.suppressedSubjects
import com.walhsys.bookcore.sync.siblingHeadlineStatus
import com.walhsys.bookcore.sync.siblingLinkStatus
import com.walhsys.bookcore.sync.syncB64
import com.walhsys.bookcore.sync.syncPendingKey
import com.walhsys.bookcore.sync.syncRefusalLabel
import com.walhsys.bookcore.sync.syncSha256Hex
import com.walhsys.bookcore.sync.takePendingChallenge
import com.walhsys.bookcore.sync.verifyAutoJoinAck
import com.walhsys.bookcore.sync.verifyAutoJoinProof
import com.walhsys.bookcore.sync.verifyEcosystemAppAny
import com.walhsys.bookcore.sync.withSiblingLink
import com.walhsys.bookcore.security.CallerClaim
import com.walhsys.bookcore.security.CallerTrust
import com.walhsys.bookcore.security.DOOR_RATE_WINDOW_MS
import com.walhsys.bookcore.security.ReceiverDoorAction
import com.walhsys.bookcore.security.ReceiverDoorDecision
import com.walhsys.bookcore.security.ReceiverDoorInput
import com.walhsys.bookcore.security.receiverDoorDecision
import com.walhsys.bookcore.security.verifyFamilyCaller
import com.walhsys.bookcore.sync.parseSyncHeader

import com.walhsys.bookcore.sync.CategoryCore
import com.walhsys.bookcore.sync.EpochAction
import com.walhsys.bookcore.sync.PARCEL_BUDGET_BYTES
import com.walhsys.bookcore.sync.broadcastDue
import com.walhsys.bookcore.sync.classifyEpochLanding
import com.walhsys.bookcore.sync.epochAction
import com.walhsys.bookcore.sync.epochRetired
import com.walhsys.bookcore.sync.knownConceptIds
import com.walhsys.bookcore.sync.oversizedChunkGroups
import com.walhsys.bookcore.sync.parcelBytes
import com.walhsys.bookcore.sync.planChunks
import com.walhsys.bookcore.sync.planPull
import com.walhsys.bookcore.sync.PullRequest
import com.walhsys.bookcore.sync.snapshotFromConceptFields
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.os.Parcel
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.security.InvalidKeyException
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.SecureRandom
import java.security.Signature
import java.security.UnrecoverableKeyException
import java.security.spec.ECGenParameterSpec
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import javax.crypto.KeyAgreement

/**
 * v153 same-device ecosystem sync, launcher side
 * (HQ Barney 23 Dec 14:15 automatic at all times,
 * 14:51 no pairing between Boo(k) apps on the same
 * device). Identical protocol to the browser
 * (workspace/ecosystem/sync-protocol.md): own
 * Keystore identity, auto-recognition by pinned
 * signing certificate + bound-service signed
 * challenge, signed/encrypted packages over the
 * com.walhsys.ecosystem.SYNC broadcast, event-driven
 * publish/consume with hash gating. No pairing code,
 * QR or user step for same-device apps; cross-device
 * pairing/LAN/relay/host are parked for the launcher
 * (browser carries them; foreign namespaces are
 * stored-and-forwarded in the log when present).
 *
 * Consumed: browser.suggestions into For now
 * (host/title/reason/visits only, never private or
 * raw searches — enforced browser-side and by
 * filterSyncRecords here). Published:
 * launcher.suggestions (label/package/reason) from
 * the Intent Engine ranking, same-device only.
 * Everything lives in its own prefs file, outside
 * settings export; learned profile never travels.
 */

const val LAUNCHER_PACKAGE = "com.walhsys.foldduo"
const val SYNC_APP_ACTION = "com.walhsys.ecosystem.SYNC"
const val SYNC_SERVICE_ACTION =
    "com.walhsys.ecosystem.SYNC_SERVICE"
private const val SYNC_SIGN_ALIAS = "book-sync-sign-v1"
private const val SYNC_AGREE_ALIAS = "book-sync-agree-v1"
private const val TX_HELLO = 1
private const val TX_PROVE = 2

data class PairedDevice(
    val identity: SyncIdentity,
    val pairedAt: Long,
    var lastExportAt: Long = 0L,
    var lastImportAt: Long = 0L,
    val source: String = "paired",
    val appPackage: String = "",
    /** Last completed mutual verified exchange with
     *  this auto-app peer (one-truth live stamp).
     *  0 = joined record only, never proven live. */
    var lastVerifiedAt: Long = 0L
)

fun parsePairedDevices(json: String):
        MutableList<PairedDevice> {
    val out = mutableListOf<PairedDevice>()
    try {
        val a = JSONArray(json)
        for (i in 0 until a.length())
            a.optJSONObject(i)?.let { o ->
                val id = SyncIdentity(o.optString("name"),
                    o.optString("signKey"),
                    o.optString("agreeKey"))
                if (id.signPublicKeyB64.isNotBlank() &&
                        id.agreePublicKeyB64.isNotBlank())
                    out.add(PairedDevice(id,
                        o.optLong("pairedAt"),
                        o.optLong("lastExportAt"),
                        o.optLong("lastImportAt"),
                        o.optString("source", "paired")
                            .ifBlank { "paired" },
                        o.optString("appPackage"),
                        o.optLong("lastVerifiedAt")))
            }
    } catch (e: Exception) { }
    return out
}

fun serialisePairedDevices(
        devices: List<PairedDevice>): String {
    val a = JSONArray()
    for (d in devices) a.put(JSONObject()
        .put("name", d.identity.deviceName)
        .put("signKey", d.identity.signPublicKeyB64)
        .put("agreeKey", d.identity.agreePublicKeyB64)
        .put("pairedAt", d.pairedAt)
        .put("lastExportAt", d.lastExportAt)
        .put("lastImportAt", d.lastImportAt)
        .put("source", d.source)
        .put("appPackage", d.appPackage)
        .put("lastVerifiedAt", d.lastVerifiedAt))
    return a.toString()
}

/** Browsing For now pick shared with the capsule
 *  probe; refreshed on every consume/feedback. */
object BrowsingForNowState {
    var pick by mutableStateOf<BrowsingSuggestion?>(null)
    var tick by mutableStateOf(0)
    /** v243 (S-POOL-HONESTY): set by a dismissal
     *  that left the browsing pool empty; while
     *  it stands, the footer keeps Continue
     *  browsing in the plan and the card renders
     *  the honesty line instead of a pick.
     *  Cleared by the notice's own ✕, and by any
     *  refresh that lands a live pick (the
     *  replacement is the information). */
    var poolEmptyNotice by mutableStateOf(false)
}

class BookSyncStore(context: Context) {
    private val sp = context.applicationContext
        .getSharedPreferences("book_sync",
            Context.MODE_PRIVATE)
    var syncEnabled: Boolean
        get() = sp.getBoolean("syncEnabled", true)
        set(v) = sp.edit().putBoolean("syncEnabled", v)
            .apply()
    var autoEnabled: Boolean
        get() = sp.getBoolean("syncAppAutoEnabled", true)
        set(v) = sp.edit()
            .putBoolean("syncAppAutoEnabled", v).apply()
    var deviceName: String
        get() = sp.getString("syncDeviceName", "") ?: ""
        set(v) = sp.edit().putString("syncDeviceName", v)
            .apply()
    var pairedDevices: String
        get() = sp.getString("syncPairedDevices", "[]")
            ?: "[]"
        set(v) = sp.edit()
            .putString("syncPairedDevices", v).apply()
    var browserRecords: String
        get() = sp.getString("syncBrowserRecords", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncBrowserRecords", v).apply()
    var foreignRecords: String
        get() = sp.getString("syncForeignRecords", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncForeignRecords", v).apply()
    var suppressedHosts: Set<String>
        get() = sp.getStringSet("syncSuppressedHosts",
            emptySet()) ?: emptySet()
        set(v) = sp.edit()
            .putStringSet("syncSuppressedHosts", v).apply()
    var notNowHosts: Map<String, Long>
        get() = (sp.getStringSet("syncNotNowHosts",
            emptySet()) ?: emptySet()).mapNotNull { e ->
            val i = e.lastIndexOf('|')
            if (i <= 0) null else e.substring(0, i) to
                (e.substring(i + 1).toLongOrNull() ?: 0L)
        }.toMap()
        set(v) = sp.edit().putStringSet("syncNotNowHosts",
            v.map { "${it.key}|${it.value}" }.toSet())
            .apply()
    var lastPublishHash: String
        get() = sp.getString("syncAppLastPublishHash", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncAppLastPublishHash", v).apply()
    var lastStatus: String
        get() = sp.getString("syncAppLastStatus", "") ?: ""
        set(v) = sp.edit()
            .putString("syncAppLastStatus", v).apply()
    var lastAt: Long
        get() = sp.getLong("syncAppLastAt", 0L)
        set(v) = sp.edit().putLong("syncAppLastAt", v)
            .apply()
    var rejectLog: String
        get() = sp.getString("syncAppRejectLog", "") ?: ""
        set(v) = sp.edit()
            .putString("syncAppRejectLog", v).apply()
    // v237 (S-PERF-3, perf audit 3-A): the
    // discovery cert cache — "pkg|versionCode|
    // cert,cert" lines written ONLY by
    // certCacheWithVerified after a successful
    // pin verification, read only through
    // certCacheLookup (an exact version match
    // or nothing). A cache of public
    // certificates: operational state,
    // DEVICE-classified, never exported.
    var certCache: String
        get() = sp.getString("syncCertCache", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncCertCache", v).apply()
    // v228 (S-NOTICE): the fleet-security evidence
    // store — verified updates from consumed packages,
    // serialised by the core's own serialiseSyncUpdate,
    // bounded and pruned (FleetSecurityLauncher).
    // Local-only: never served, never exported.
    var fleetEvidence: String
        get() = sp.getString("syncFleetEvidence", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncFleetEvidence", v).apply()
    // v228 (S-NOTICE): seen-tracking for fleet
    // notices, "eventKey|seenAtMs" lines.
    var fleetNoticeSeen: String
        get() = sp.getString("syncFleetNoticeSeen", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncFleetNoticeSeen", v).apply()
    // v230 (Slice 2, S3b): verified explicit-feedback
    // updates from consumed packages, serialised by
    // the core's own serialiseSyncUpdate, folded by
    // FeedbackCore's feedbackState for the search
    // gate (FeedbackLauncher). Local-only: never
    // served from here, never exported — the acts
    // themselves travel as signed log updates.
    var feedbackUpdates: String
        get() = sp.getString("syncFeedbackUpdates", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncFeedbackUpdates", v).apply()
    // v230 (Slice 2, S3a): the Intent Search
    // cooldown deadlines, "engineId=untilMs" pairs
    // joined by ';' — the tracker's deadlines
    // carried across a process death (slice 1 kept
    // them per-process only). Operational state:
    // local-only, never exported.
    var searchCooldowns: String
        get() = sp.getString("syncSearchCooldowns", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncSearchCooldowns", v).apply()
    // v232 (PlaceCard capsule section): this
    // device's persisted copy of the fleet's
    // card↔place binding updates, serialised by the
    // core's own serialiseSyncUpdate and folded by
    // PlaceCardCore's placeCardState (the bindings
    // themselves travel as signed log updates). The
    // trigger (a placeId + an entry timestamp —
    // never coordinates from a fix), the usage map
    // (core's resolution input) and the registered
    // set are this device's operational state; the
    // capability signal is device-local election
    // state, served only through the pin-gated
    // provider, never synced. All DEVICE-classified,
    // never exported.
    var placeCardUpdates: String
        get() = sp.getString("syncPlaceCardUpdates", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncPlaceCardUpdates", v)
            .apply()
    var placeCardTrigger: String
        get() = sp.getString("syncPlaceCardTrigger", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncPlaceCardTrigger", v)
            .apply()
    var placeCardUsage: String
        get() = sp.getString("syncPlaceCardUsage", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncPlaceCardUsage", v)
            .apply()
    var placeCardSignal: String
        get() = sp.getString("syncPlaceCardSignal", "")
            ?: ""
        set(v) = sp.edit().putString("syncPlaceCardSignal", v)
            .apply()
    var placeCardRegistered: String
        get() = sp.getString("syncPlaceCardRegistered", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncPlaceCardRegistered", v)
            .apply()
    // v236: the last geofence reconcile's outcome,
    // persisted by PlaceCardGeofence in the pure
    // placeCardReconcileOutcome format
    // ("atMs|ok|registered|desired|error"). The
    // v233 fault hid behind a volatile in-memory
    // flag; the outcome now survives the process,
    // so registration health is a fact on disk,
    // not a mood. Device-local operational state,
    // never exported.
    var placeCardReconcileOutcome: String
        get() = sp.getString(
            "syncPlaceCardReconcileOutcome", "") ?: ""
        set(v) = sp.edit()
            .putString("syncPlaceCardReconcileOutcome", v)
            .apply()
    // v232: the Place cards master switch (§9.6) —
    // the user's own setting, default on. Off
    // unregisters everything and publishes
    // capable=false (PlaceCardGeofence).
    var placeCardEnabled: Boolean
        get() = sp.getBoolean("syncPlaceCardEnabled",
            true)
        set(v) = sp.edit()
            .putBoolean("syncPlaceCardEnabled", v)
            .apply()
    // v228 (S-SYNC): rendezvous-discovered peer
    // endpoints, "fingerprint=host:port" entries
    // joined by ';' — the Vault's exact shape.
    var peerEndpoints: String
        get() = sp.getString("syncPeerEndpoints", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncPeerEndpoints", v).apply()
    // v228 (S-SYNC): the last rendezvous round's
    // plain status line ("" = nothing to report).
    var rendezvousStatus: String
        get() = sp.getString("syncRendezvousStatus", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncRendezvousStatus", v)
            .apply()
    // v228 (S-SYNC): last posted rendezvous window
    // per peer, "fingerprint|window" lines — the
    // window-cadence gate's memory (postDue).
    var rendezvousPosted: String
        get() = sp.getString("syncRendezvousPosted", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncRendezvousPosted", v)
            .apply()
    // v228 (S-NOTICE): the device-integrity standing
    // verdict's surfacing bookkeeping:
    // "stateOrdinal|epoch|surfacedEpoch|dismissedEpoch".
    var fleetIntegrity: String
        get() = sp.getString("syncFleetIntegrity", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncFleetIntegrity", v).apply()
    var logSeq: Long
        get() = sp.getLong("syncLogSeq", 0L)
        set(v) = sp.edit().putLong("syncLogSeq", v)
            .apply()
    /** v191 (audit H13): persist seq + head together
     *  with commit() — the chain transaction's write.
     *  apply()'s async flush could lose the pair on a
     *  crash and let a later append reuse a seq. */
    fun commitChainState(seq: Long, head: String) {
        sp.edit().putLong("syncLogSeq", seq)
            .putString("syncLogHead", head).commit()
    }
    var shareLauncherSuggestions: Boolean
        get() = sp.getBoolean("syncShareLauncher", true)
        set(v) = sp.edit()
            .putBoolean("syncShareLauncher", v).apply()
    var receiveBrowsingSuggestions: Boolean
        get() = sp.getBoolean("syncReceiveBrowsing", true)
        set(v) = sp.edit()
            .putBoolean("syncReceiveBrowsing", v).apply()
    // v156 wipe epochs (shared.wipe records) kept
    // forever as the stale-package guard, plus the
    // plain per-app/device wipe status line.
    var wipeEpochs: String
        get() = sp.getString("syncWipeEpochs", "") ?: ""
        set(v) = sp.edit().putString("syncWipeEpochs", v)
            .apply()
    var wipeStatus: String
        get() = sp.getString("syncWipeStatus", "") ?: ""
        set(v) = sp.edit().putString("syncWipeStatus", v)
            .apply()
    // v156 handshake backoff per sibling package:
    // "pkg|failures|lastAttemptAt" lines.
    var joinBackoff: String
        get() = sp.getString("syncJoinBackoff", "") ?: ""
        set(v) = sp.edit()
            .putString("syncJoinBackoff", v).apply()
    var logHead: String
        get() = sp.getString("syncLogHead", "genesis")
            ?: "genesis"
        set(v) = sp.edit().putString("syncLogHead", v)
            .apply()
    // v159 Intent Profile: ciphertext only (Keystore
    // AES-GCM, see ProfileSecurity.kt) + its LWW
    // stamp kept outside so stale records are
    // refused without decrypting. Receive toggle
    // defaults on: the profile only ever arrives
    // encrypted from a verified Boo(k) app the user
    // set it up in; turning it off clears the copy.
    var profileCipher: String
        get() = sp.getString("syncProfileCipher", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncProfileCipher", v).apply()
    var profileUpdatedAt: Long
        get() = sp.getLong("syncProfileUpdatedAt", 0L)
        set(v) = sp.edit()
            .putLong("syncProfileUpdatedAt", v).apply()
    var receiveIntentProfile: Boolean
        get() = sp.getBoolean("syncReceiveProfile", true)
        set(v) = sp.edit()
            .putBoolean("syncReceiveProfile", v).apply()
    // v159 per-sibling communicator outcome lines
    // (see siblingLinkLine) for Connected · live /
    // Connecting… / Couldn't verify per app.
    var siblingLink: String
        get() = sp.getString("syncSiblingLink", "") ?: ""
        set(v) = sp.edit()
            .putString("syncSiblingLink", v).apply()
    // v160 one-truth: build version the link
    // outcomes/backoff/reject log belong to; a new
    // build resets stale failures (see
    // ensureLinkVersionReset).
    var linkVersion: Long
        get() = sp.getLong("syncLinkVersion", 0L)
        set(v) = sp.edit()
            .putLong("syncLinkVersion", v).apply()
    // v159 stolen-device revocations, kept forever:
    // revocation record lines (serialiseRecordForLog
    // shape — serialiseSyncRecords would drop the
    // non-namespaced category).
    var revokedRecords: String
        get() = sp.getString("syncRevokedRecords", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncRevokedRecords", v).apply()
    // v216 (§15 rule 3): per-origin last successful
    // contact, "deviceId|ms" lines — the freshness
    // evidence a received epoch is judged against.
    var lastContactByOrigin: String
        get() = sp.getString("syncLastContactByOrigin",
            "") ?: ""
        set(v) = sp.edit()
            .putString("syncLastContactByOrigin", v)
            .apply()
    // v216 (§15 rules 4–6): epochs waiting for the
    // user's decision (PendingWipeEpoch lines) and
    // the wipe status record (WipeEvent lines) —
    // kept here, outside every wiped store, so the
    // record survives the wipe it describes.
    var pendingWipeEpochs: String
        get() = sp.getString("syncPendingWipeEpochs",
            "") ?: ""
        set(v) = sp.edit()
            .putString("syncPendingWipeEpochs", v)
            .apply()
    var wipeEvents: String
        get() = sp.getString("syncWipeEvents", "") ?: ""
        set(v) = sp.edit()
            .putString("syncWipeEvents", v).apply()
    // v216 (§15): epoch ids applied / declined /
    // undone on this device. An epoch applies at
    // most once; an undone epoch never applies
    // again; a declined one stays declined.
    var appliedWipeEpochs: Set<String>
        get() = sp.getStringSet("syncAppliedWipeEpochs",
            emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet(
            "syncAppliedWipeEpochs", v).apply()
    var declinedWipeEpochs: Set<String>
        get() = sp.getStringSet("syncDeclinedWipeEpochs",
            emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet(
            "syncDeclinedWipeEpochs", v).apply()
    var undoneWipeEpochs: Set<String>
        get() = sp.getStringSet("syncUndoneWipeEpochs",
            emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet(
            "syncUndoneWipeEpochs", v).apply()
    // v216 (rule 10): the fleet recovery id recorded
    // from a verified package header — the ONLY
    // authorisation an undo accepts (the recovery
    // key itself never lands here, only its id).
    var fleetRecoveryId: String
        get() = sp.getString("syncFleetRecoveryId", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncFleetRecoveryId", v).apply()
    // v216 (rule 10): the newest observed copy of
    // THIS app's own concept-weights record served
    // back by a sibling that still holds it — the
    // restore source an undo consumes. Serialised
    // record + holder label + when it landed.
    var undoCopyRecord: String
        get() = sp.getString("syncUndoCopyRecord", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncUndoCopyRecord", v).apply()
    var undoCopyHolder: String
        get() = sp.getString("syncUndoCopyHolder", "")
            ?: ""
        set(v) = sp.edit()
            .putString("syncUndoCopyHolder", v).apply()
    var undoCopyLandedAt: Long
        get() = sp.getLong("syncUndoCopyLandedAt", 0L)
        set(v) = sp.edit()
            .putLong("syncUndoCopyLandedAt", v).apply()
}

/** v216 (crash-loop fix): the single gate every sync
 *  work entry point consults — while safe mode is
 *  armed, NO sync work runs, so safe mode can break
 *  a sync loop (v215's process-start kick and the
 *  broadcast receiver ran ungated, and the loop
 *  restarted its own workload every cycle). */
fun syncWorkAllowed(context: Context): Boolean =
    !CrashGuard.safeModeArmed(context)

/** v216 (§15 rule 3): the last successful contact
 *  with [deviceId], or null when this fleet has
 *  never successfully spoken to that origin. */
fun lastContactFor(store: BookSyncStore,
                   deviceId: String): Long? {
    for (line in store.lastContactByOrigin.lines()) {
        val i = line.lastIndexOf('|')
        if (i > 0 && line.substring(0, i) == deviceId)
            return line.substring(i + 1).toLongOrNull()
    }
    return null
}

/** v216 (§15 rule 3): record a successful contact —
 *  monotonic per origin, bounded to the most recent
 *  16 origins. */
fun noteSuccessfulContact(store: BookSyncStore,
                          deviceId: String, atMs: Long) {
    val map = LinkedHashMap<String, Long>()
    for (line in store.lastContactByOrigin.lines()) {
        val i = line.lastIndexOf('|')
        if (i > 0) line.substring(i + 1).toLongOrNull()
            ?.let { map[line.substring(0, i)] = it }
    }
    val prev = map[deviceId]
    if (prev != null && prev >= atMs) return
    map[deviceId] = atMs
    store.lastContactByOrigin = map.entries.toList()
        .takeLast(16)
        .joinToString("\n") { "${it.key}|${it.value}" }
}

/** v216 (§15 rule 6): append to the wipe status
 *  record. Written BEFORE any deletion an event
 *  describes; bounded to the last 100 events. */
fun appendWipeEvent(store: BookSyncStore,
                    event: WipeEvent) {
    val lines = store.wipeEvents.lines()
        .filter { it.isNotBlank() }
    store.wipeEvents = (lines + event.serialise())
        .takeLast(100).joinToString("\n")
}

fun wipeEventLog(store: BookSyncStore):
        List<WipeEvent> =
    store.wipeEvents.lines().filter { it.isNotBlank() }
        .mapNotNull { WipeEvent.parse(it) }

fun pendingWipeEpochList(store: BookSyncStore):
        List<PendingWipeEpoch> =
    store.pendingWipeEpochs.lines()
        .filter { it.isNotBlank() }
        .mapNotNull { PendingWipeEpoch.parse(it) }

fun addPendingWipeEpoch(store: BookSyncStore,
                        pending: PendingWipeEpoch) {
    val current = pendingWipeEpochList(store)
    if (current.any { it.epoch.id == pending.epoch.id })
        return
    store.pendingWipeEpochs =
        (current + pending).joinToString("\n") {
            it.serialise() }
}

fun removePendingWipeEpoch(store: BookSyncStore,
                           epochId: String) {
    store.pendingWipeEpochs = pendingWipeEpochList(store)
        .filter { it.epoch.id != epochId }
        .joinToString("\n") { it.serialise() }
}

/** v216 (rule 10): remember a copy of THIS app's own
 *  concept-weights record served back by a sibling —
 *  evidence that a copy of our pre-wipe profile
 *  survives, and the restore source an undo
 *  consumes. Only the newest copy is kept. */
fun recordUndoCopy(store: BookSyncStore,
                   record: SyncRecord, holderLabel: String) {
    val existing = parseSyncRecords(store.undoCopyRecord)
        ?.firstOrNull()
    if (existing != null &&
        existing.updatedAt >= record.updatedAt) return
    store.undoCopyRecord = serialiseSyncRecords(
        listOf(record))
    store.undoCopyHolder = holderLabel
    store.undoCopyLandedAt =
        System.currentTimeMillis()
}

/** v191 (audit H13): the signed log's chain state
 *  (logSeq + logHead) is process-global — several
 *  BookSyncStore instances wrap the same prefs — so
 *  appends serialise on ONE process-wide lock, never
 *  a per-instance one. */
private val syncChainLock = Any()

/** v191 (audit H13): ONE transaction for a chain
 *  append: read seq/head, sign the updates chained
 *  to that head, persist seq/head with commit() —
 *  all inside the lock. Before this, publish /
 *  revoke / wipe-epoch each did an unlocked
 *  read-modify-write with apply() setters, so two
 *  concurrent appends could reuse a seq and fork
 *  the signed chain. Timestamps come from each
 *  record's updatedAt, exactly as the old call
 *  sites passed them (revocation records carry
 *  their `at` there). */
fun appendSyncUpdates(store: BookSyncStore,
                      own: SyncIdentity,
                      records: List<SyncRecord>):
        List<SyncUpdate> =
    synchronized(syncChainLock) {
        val updates = buildSyncUpdates(store,
            own, records)
        commitSyncUpdates(store, updates)
        updates
    }

/** v218 (diversion audit §6 item 2): the
 *  BUILD half of the chain append, split
 *  out of appendSyncUpdates: sign the
 *  updates chained to the store's CURRENT
 *  head WITHOUT persisting the chain
 *  state. A caller that must know a
 *  package's size before committing —
 *  the publish path, whose cap check and
 *  chunk planning run on the built
 *  updates — builds speculatively here,
 *  and the chain state moves only in
 *  commitSyncUpdates, once the send is
 *  known to be possible. Before this
 *  split, publishSyncToBrowser appended
 *  FIRST and cap-checked after, so every
 *  over-cap trigger permanently grew the
 *  signed log with updates nothing ever
 *  carried. */
fun buildSyncUpdates(store: BookSyncStore,
                     own: SyncIdentity,
                     records: List<SyncRecord>):
        List<SyncUpdate> =
    synchronized(syncChainLock) {
        var seq = store.logSeq + 1
        var prev = store.logHead
        records.map { record ->
            createSyncUpdate(own, { keystoreSign(it) },
                seq++, prev, record.updatedAt, record)
                .also { prev = it.hash }
        }
    }

/** v218: the COMMIT half of the chain
 *  append: persist the chain state the
 *  built updates end at — but only while
 *  the store's head is still the head the
 *  updates were chained to. If another
 *  append landed in between, the built
 *  updates are stale: refuse (false) and
 *  the caller abandons them unsent; the
 *  next trigger rebuilds on the new head.
 *  An empty update list commits trivially
 *  (nothing moved). */
fun commitSyncUpdates(store: BookSyncStore,
                      updates: List<SyncUpdate>):
        Boolean =
    synchronized(syncChainLock) {
        if (updates.isEmpty()) true
        else if (store.logHead !=
                updates.first().prevHash ||
                store.logSeq !=
                updates.first().seq - 1) false
        else {
            store.commitChainState(
                updates.last().seq,
                updates.last().hash)
            true
        }
    }

fun recordSiblingLink(store: BookSyncStore,
                      pkg: String, outcome: String,
                      reason: String = "") {
    store.siblingLink = withSiblingLink(
        store.siblingLink, pkg, outcome, reason,
        System.currentTimeMillis())
}

/** Stale failures reset on app update: backoff,
 *  link outcomes and reject log from the old build
 *  never drive status in the new one. Joined peers
 *  and lastVerifiedAt (real exchanges) are kept.
 *  Vault mirror. */
fun ensureLinkVersionReset(ctx: Context,
                           store: BookSyncStore) {
    try {
        val version = ctx.packageManager
            .getPackageInfo(ctx.packageName, 0)
            .longVersionCode
        if (store.linkVersion != version) {
            store.linkVersion = version
            store.joinBackoff = ""
            store.siblingLink = ""
            store.rejectLog = ""
        }
    } catch (e: Exception) { }
}

/** A fresh verified exchange resets this sibling's
 *  stale failure state: backoff and reject lines. */
fun clearJoinFailure(store: BookSyncStore,
                     pkg: String) {
    store.joinBackoff = store.joinBackoff.lines()
        .filter { it.isNotBlank() &&
            !it.startsWith("$pkg|") }
        .joinToString("\n")
    store.rejectLog =
        clearRejectsFor(store.rejectLog, pkg)
}

/** Reject log always carries the plain reason
 *  code: "rejected: <pkg> (proof-failed)" etc. */
fun logSyncRejectCode(store: BookSyncStore,
                      pkg: String, reason: String) {
    logSyncAppReject(store, "$pkg (" +
        normaliseSyncReason(reason,
            SYNC_REASON_NO_ANSWER) + ")")
}

fun storedRevocations(store: BookSyncStore):
        Map<String, Revocation> =
    revocationsFromRecords(
        parseSyncRecords(store.revokedRecords)
            ?: emptyList())

/** Persist new revocations (earliest per target
 *  wins) and drop any pairing they revoke. */
fun recordRevocations(store: BookSyncStore,
                      records: List<SyncRecord>) {
    val incoming = records.filter {
        it.category == SYNC_REVOCATION_CATEGORY &&
            !it.deleted }
    if (incoming.isEmpty()) return
    val merged = (parseSyncRecords(store.revokedRecords)
        ?: emptyList()) + incoming
    // Keep one record per target: the earliest.
    val byTarget = merged.groupBy { it.id }
        .values.map { group ->
            group.minByOrNull {
                it.fields["revokedAt"]?.toLongOrNull()
                    ?: it.updatedAt }!! }
    store.revokedRecords = byTarget.joinToString("\n") {
        serialiseRecordForLog(it) }
    val revocations = storedRevocations(store)
    val paired = parsePairedDevices(store.pairedDevices)
    val kept = paired.filter {
        it.source == "auto-app" ||
            !isDeviceRevoked(it.identity, revocations) }
    if (kept.size != paired.size)
        store.pairedDevices =
            serialisePairedDevices(kept)
}

private fun syncKeyStore(): KeyStore =
    KeyStore.getInstance("AndroidKeyStore")
        .apply { load(null) }

/** v163 Keystore audit (Browser InvalidKey
 *  risk): launcher sync identity keys are
 *  NON-auth-bound by construction — the spec
 *  below sets userAuthenticationRequired=false
 *  explicitly and never invalidated-by-
 *  biometric-enrollment, so a fingerprint/face
 *  enrolment or lockscreen change cannot
 *  permanently invalidate them (the auth-bound
 *  failure). What remains possible is a dead/
 *  corrupt entry (alias present, cert/entry
 *  missing or wrong type, key permanently
 *  invalidated by an OS/keystore fault): use
 *  then throws InvalidKeyException (incl.
 *  KeyPermanentlyInvalidatedException and
 *  UserNotAuthenticatedException subclasses) or
 *  UnrecoverableKeyException, and v162 let that
 *  kill sync/handshake outright. Those — and
 *  only those — are recoverable by safe
 *  regeneration: the dead key can never sign/
 *  agree again, a fresh identity re-verifies
 *  with siblings by pinned app cert + signed
 *  challenge, and publish hash gating resets
 *  so records republish under the new identity.
 *  Transient/other failures never delete a key.
 *  Pure. */
fun syncKeyFailureRecoverable(e: Throwable): Boolean {
    var cur: Throwable? = e
    while (cur != null) {
        if (cur is InvalidKeyException ||
                cur is UnrecoverableKeyException)
            return true
        cur = cur.cause
    }
    return false
}

private val syncKeyLock = Any()
private var lastSyncIdentityPub = ""

private fun generateEcKey(alias: String,
                          purpose: Int): String {
    val gen = KeyPairGenerator.getInstance(
        KeyProperties.KEY_ALGORITHM_EC,
        "AndroidKeyStore")
    val spec = KeyGenParameterSpec.Builder(alias,
        purpose)
        .setAlgorithmParameterSpec(
            ECGenParameterSpec("secp256r1"))
        // v163: explicitly non-auth-bound identity
        // (see syncKeyFailureRecoverable).
        .setUserAuthenticationRequired(false)
        .setInvalidatedByBiometricEnrollment(false)
        .apply {
            if (purpose and
                    KeyProperties.PURPOSE_SIGN != 0)
                setDigests(
                    KeyProperties.DIGEST_SHA256)
        }.build()
    gen.initialize(spec)
    gen.generateKeyPair()
    val cert = syncKeyStore().getCertificate(alias)
        ?: throw IllegalStateException(
            "Keystore key missing")
    return syncB64(cert.publicKey.encoded)
}

/** Probe an existing key for structural +
 *  usability health. Init-only (no sign/agree
 *  output): an invalidated key throws here, at
 *  identity time, not mid-handshake. Returns
 *  the public key b64; throws on any fault. */
private fun probeEcKey(alias: String,
                       purpose: Int): String {
    val ks = syncKeyStore()
    val entry = ks.getEntry(alias, null)
        as? KeyStore.PrivateKeyEntry
        ?: throw IllegalStateException(
            "Keystore key missing")
    val cert = ks.getCertificate(alias)
        ?: throw IllegalStateException(
            "Keystore key missing")
    if (purpose and KeyProperties.PURPOSE_SIGN != 0)
        Signature.getInstance("SHA256withECDSA")
            .initSign(entry.privateKey)
    else KeyAgreement.getInstance("ECDH",
        "AndroidKeyStore").init(entry.privateKey)
    return syncB64(cert.publicKey.encoded)
}

private fun regenerateEcKey(alias: String,
                            purpose: Int): String =
    synchronized(syncKeyLock) {
        try {
            val ks = syncKeyStore()
            if (ks.containsAlias(alias))
                ks.deleteEntry(alias)
        } catch (e: Exception) { }
        generateEcKey(alias, purpose)
    }

private fun ensureEcKey(alias: String, purpose: Int):
        String = synchronized(syncKeyLock) {
    val ks = syncKeyStore()
    if (!ks.containsAlias(alias))
        return@synchronized generateEcKey(alias,
            purpose)
    try {
        probeEcKey(alias, purpose)
    } catch (e: Exception) {
        // Dead/corrupt entry only: structural
        // missing/wrong-type or a recoverable
        // invalid-key failure. Anything else
        // (algorithm/provider fault) rethrows —
        // regeneration cannot fix it and must not
        // destroy a possibly-live identity.
        if (e is IllegalStateException ||
                syncKeyFailureRecoverable(e))
            regenerateEcKey(alias, purpose)
        else throw e
    }
}

fun ensureSyncIdentity(store: BookSyncStore):
        SyncIdentity {
    val signPub = ensureEcKey(SYNC_SIGN_ALIAS,
        KeyProperties.PURPOSE_SIGN or
            KeyProperties.PURPOSE_VERIFY)
    val agreePub = ensureEcKey(SYNC_AGREE_ALIAS,
        KeyProperties.PURPOSE_AGREE_KEY)
    // Identity regenerated (dead key recovered):
    // republish under the new identity instead of
    // hash-gating against the old one's publish.
    val pub = signPub + "|" + agreePub
    synchronized(syncKeyLock) {
        if (lastSyncIdentityPub.isNotEmpty() &&
                lastSyncIdentityPub != pub)
            store.lastPublishHash = ""
        lastSyncIdentityPub = pub
    }
    if (store.deviceName.isBlank())
        store.deviceName =
            (Build.MODEL ?: "This device").take(60)
    return SyncIdentity("Boo(k) Launcher", signPub,
        agreePub)
}

/** v156 wipe level 3: destroy the sync identity
 *  keys (crypto-shredding). ensureSyncIdentity
 *  then mints a fresh identity; the wiped one
 *  cannot rejoin. */
fun destroySyncIdentityKeys() {
    try {
        val ks = syncKeyStore()
        for (alias in listOf(SYNC_SIGN_ALIAS,
                SYNC_AGREE_ALIAS))
            if (ks.containsAlias(alias))
                ks.deleteEntry(alias)
    } catch (e: Exception) { }
}

fun keystoreSign(data: ByteArray): ByteArray {
    fun once(): ByteArray {
        val entry = syncKeyStore()
            .getEntry(SYNC_SIGN_ALIAS, null)
            as KeyStore.PrivateKeyEntry
        return Signature.getInstance("SHA256withECDSA")
            .apply { initSign(entry.privateKey); update(data) }
            .sign()
    }
    return try { once() } catch (e: Exception) {
        // v163: dead key mid-use — regenerate once
        // and retry; the next identity read carries
        // the new public key and siblings re-verify
        // by pinned cert. Non-recoverable rethrows.
        if (!syncKeyFailureRecoverable(e)) throw e
        regenerateEcKey(SYNC_SIGN_ALIAS,
            KeyProperties.PURPOSE_SIGN or
                KeyProperties.PURPOSE_VERIFY)
        once()
    }
}

fun keystoreAgree(ephemeralPublicKeyX509: ByteArray):
        ByteArray {
    fun once(): ByteArray {
        val entry = syncKeyStore()
            .getEntry(SYNC_AGREE_ALIAS, null)
            as KeyStore.PrivateKeyEntry
        val ka = KeyAgreement.getInstance("ECDH",
            "AndroidKeyStore")
        ka.init(entry.privateKey)
        ka.doPhase(ecPublicKey(ephemeralPublicKeyX509), true)
        return ka.generateSecret()
    }
    return try { once() } catch (e: Exception) {
        if (!syncKeyFailureRecoverable(e)) throw e
        regenerateEcKey(SYNC_AGREE_ALIAS,
            KeyProperties.PURPOSE_AGREE_KEY)
        once()
    }
}

// ---- Auto-recognition (no pairing, same device) ----

fun installedCertSha256(ctx: Context,
                        packageName: String): String? =
    installedCertsSha256(ctx, packageName).firstOrNull()

/** v155: every certificate an install presents —
 *  current signers plus rotation history. Checking
 *  only the first signer rejected genuine installs
 *  whose first presented cert was not the pinned
 *  one (Barney screenshot 23 Dec 17:33). */
fun installedCertsSha256(ctx: Context,
                         packageName: String):
        List<String> = try {
    val info = ctx.packageManager.getPackageInfo(
        packageName,
        PackageManager.PackageInfoFlags.of(
            PackageManager
                .GET_SIGNING_CERTIFICATES.toLong()))
    val si = info.signingInfo
    val all = mutableListOf<String>()
    si?.apkContentsSigners?.forEach {
        all.add(syncSha256Hex(it.toByteArray())) }
    if (si?.hasMultipleSigners() == false)
        si.signingCertificateHistory?.forEach {
            all.add(syncSha256Hex(it.toByteArray())) }
    all.distinct()
} catch (e: Exception) { emptyList() }

/** The installed versionCode of a package,
 *  or -1 when PackageManager cannot answer
 *  (absent package included). One plain
 *  getPackageInfo — the cheap read the cert
 *  cache keys on. */
fun installedVersionCode(ctx: Context,
                         packageName: String):
        Long = try {
    ctx.packageManager.getPackageInfo(
        packageName, 0).longVersionCode
} catch (e: Exception) { -1L }

// ---- v237 (S-PERF-3): the discovery cert
// cache. Perf audit 3-A: discoverVerified-
// Siblings re-fetched and re-hashed EVERY
// sibling's signing certificates on EVERY
// kick, and kicks arrive at every fleet
// process start — yet a cert hash can only
// change when the sibling UPDATES, which is
// exactly when its versionCode changes. The
// cache is keyed by (package, versionCode)
// and is written ONLY from a successful pin
// verification (certCacheWithVerified with
// verified = true); a lookup serves a cert
// ONLY for the exact (package, version) it
// was verified under — a changed version
// misses and re-verifies from the install
// itself. Discovery's verdicts are computed
// from the served certs by the same core
// pin check as before; only the redundant
// PackageManager fetch + SHA-256 hashing
// goes. The live handshake's own cert check
// (the PROVE path) does NOT use this cache:
// a connecting peer is verified from its
// presented certs, every time.
// Format: "pkg|versionCode|cert,cert" lines.

/** Parse the persisted cert cache. Hostile
 *  or malformed lines are dropped, never
 *  served. Pure. */
fun parseCertCache(text: String):
        Map<String, Pair<Long, List<String>>> {
    val out = mutableMapOf<String,
        Pair<Long, List<String>>>()
    for (line in text.lines()) {
        val parts = line.split("|")
        if (parts.size != 3) continue
        val version = parts[1].toLongOrNull()
            ?: continue
        val certs = parts[2].split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (parts[0].isBlank() ||
            certs.isEmpty()) continue
        out[parts[0]] = version to certs
    }
    return out
}

/** Serialise the cert cache (sorted by
 *  package, so the persisted form is
 *  stable). Pure. */
fun serialiseCertCache(
        cache: Map<String,
            Pair<Long, List<String>>>): String =
    cache.entries.sortedBy { it.key }
        .joinToString("\n") {
            "${it.key}|${it.value.first}|" +
                it.value.second.joinToString(",") }

/** The ONLY read path: certs for a package
 *  are served solely when the cache holds
 *  an entry for that package at EXACTLY
 *  this versionCode — the (package,
 *  version) pair that was itself verified.
 *  Any other state (absent, older, newer)
 *  is a miss and the caller re-verifies
 *  from the install. Pure. */
fun certCacheLookup(
        cache: Map<String,
            Pair<Long, List<String>>>,
        packageName: String,
        versionCode: Long): List<String>? {
    val entry = cache[packageName] ?: return null
    return if (entry.first == versionCode)
        entry.second else null
}

/** The ONLY write path: an entry is
 *  recorded solely when [verified] — the
 *  pin check over THESE certs at THIS
 *  version succeeded. A failed verification
 *  REMOVES any entry for the package, so a
 *  rejected install can never leave a
 *  servable cert behind. Pure. */
fun certCacheWithVerified(
        cache: Map<String,
            Pair<Long, List<String>>>,
        packageName: String,
        versionCode: Long,
        certs: List<String>,
        verified: Boolean):
        Map<String, Pair<Long, List<String>>> {
    val out = cache.toMutableMap()
    if (verified && certs.isNotEmpty())
        out[packageName] = versionCode to certs
    else out.remove(packageName)
    return out
}

fun logSyncAppReject(store: BookSyncStore, what: String) {
    // v156: dedupe — repeated identical rejections
    // refresh one line, never spam the log.
    store.rejectLog = dedupeRejectLog(store.rejectLog,
        "rejected: $what",
        "${System.currentTimeMillis()}")
}

fun joinBackoffState(store: BookSyncStore,
                     pkg: String): Pair<Int, Long> {
    for (line in store.joinBackoff.lines()) {
        val parts = line.split("|")
        if (parts.size == 3 && parts[0] == pkg)
            return (parts[1].toIntOrNull() ?: 0) to
                (parts[2].toLongOrNull() ?: 0L)
    }
    return 0 to 0L
}

fun recordJoinOutcome(store: BookSyncStore,
                      pkg: String, joined: Boolean) {
    val lines = store.joinBackoff.lines()
        .filter { it.isNotBlank() &&
            !it.startsWith("$pkg|") }
        .toMutableList()
    if (!joined) {
        val (failures, _) = joinBackoffState(store, pkg)
        lines.add("$pkg|${failures + 1}|" +
            System.currentTimeMillis())
    }
    store.joinBackoff = lines.joinToString("\n")
}

fun discoverVerifiedSiblings(ctx: Context,
                             store: BookSyncStore? = null):
        List<EcosystemApp> {
    // v237 (S-PERF-3): the cert cache rides
    // the store when one is passed (the
    // store-less settings call keeps the
    // uncached path, exactly as before).
    var cache = if (store != null)
        parseCertCache(store.certCache)
    else emptyMap()
    var cacheDirty = false
    val result =
    ecosystemSiblings(LAUNCHER_PACKAGE)
        .mapNotNull { app ->
            val version = if (store != null)
                installedVersionCode(ctx,
                    app.packageName) else -1L
            val cached = if (version >= 0)
                certCacheLookup(cache,
                    app.packageName, version)
            else null
            val certs = cached
                ?: installedCertsSha256(ctx,
                    app.packageName)
            if (certs.isEmpty())
                return@mapNotNull null
            val verified = verifyEcosystemAppAny(
                app.packageName, certs)
            if (store != null && version >= 0 &&
                    (cached == null ||
                        verified == null)) {
                // Freshly fetched certs enter
                // the cache ONLY through a
                // successful verification of
                // this (package, version); a
                // FAILED verification — over
                // fetched OR cached certs —
                // evicts the package's entry,
                // so a rejected install never
                // leaves a servable cert behind.
                val next = certCacheWithVerified(
                    cache, app.packageName,
                    version, certs,
                    verified != null)
                if (next != cache) {
                    cache = next
                    cacheDirty = true
                }
            }
            if (verified == null && store != null) {
                logSyncRejectCode(store,
                    app.packageName,
                    SYNC_REASON_CERT_MISMATCH)
                recordSiblingLink(store,
                    app.packageName,
                    SIBLING_PROBE_FAILED,
                    SYNC_REASON_CERT_MISMATCH)
            }
            verified
        }
    if (store != null && cacheDirty)
        store.certCache = serialiseCertCache(cache)
    return result
}

fun autoAppPeers(store: BookSyncStore):
        List<PairedDevice> =
    parsePairedDevices(store.pairedDevices)
        .filter { it.source == "auto-app" }

/** Record a completed mutual verified exchange:
 *  joined + lastVerifiedAt, stale failure/backoff/
 *  reject lines for this sibling reset. Called by
 *  BOTH halves — server after PROVE verifies,
 *  client after the signed ACK verifies (or a
 *  legacy bare code 1, where the server already
 *  recorded us). This, never a ping or a stale
 *  join record, is what Connected · live means. */
fun recordAutoAppPeer(store: BookSyncStore,
                      app: EcosystemApp,
                      identity: SyncIdentity) {
    val paired = parsePairedDevices(store.pairedDevices)
    val existing = paired.firstOrNull {
        it.source == "auto-app" &&
            it.appPackage == app.packageName }
    val now = System.currentTimeMillis()
    paired.removeAll {
        it.source == "auto-app" &&
            it.appPackage == app.packageName }
    paired.add(PairedDevice(
        identity.copy(deviceName = app.displayName),
        existing?.pairedAt?.takeIf { it > 0 } ?: now,
        source = "auto-app",
        appPackage = app.packageName,
        lastVerifiedAt = now))
    store.pairedDevices = serialisePairedDevices(paired)
    // First publish to a new/changed peer must not
    // be hash-gated; a re-verified same peer keeps
    // the gate (no republication spam per probe).
    if (existing == null ||
            existing.identity.signPublicKeyB64 !=
                identity.signPublicKeyB64 ||
            existing.identity.agreePublicKeyB64 !=
                identity.agreePublicKeyB64)
        store.lastPublishHash = ""
    clearJoinFailure(store, app.packageName)
    recordSiblingLink(store, app.packageName,
        SIBLING_PROBE_LIVE)
    store.lastStatus =
        "Connected \u00b7 live \u2014 Intent Engine " +
            "sync is on with ${app.displayName} " +
            "on this device."
    store.lastAt = now
}

private fun freshNonce(): String =
    syncB64(ByteArray(24).also {
        SecureRandom().nextBytes(it) })

/** One handshake attempt outcome (one-truth
 *  contract): ONE route per attempt — provider
 *  first, binder only when the provider never
 *  answered (answered=false). An authoritative
 *  refusal is never retried on the second route:
 *  double provider+binder HELLOs were part of the
 *  pending-clobber race that rejected foldduo.
 *  Failure is recorded once, at the end, with its
 *  plain reason code. */
private data class JoinAttempt(
    val status: String,
    val joined: Boolean,
    val reason: String = "",
    val answered: Boolean = true,
    // v161 diagnostic detail for the advanced
    // reject log only (exception class etc.), so
    // a device no-answer names its exact cause
    // instead of hiding behind the reason code.
    val detail: String = "")

private fun joinFailed(app: EcosystemApp,
                       reason: String,
                       answered: Boolean = true,
                       detail: String = ""):
        JoinAttempt {
    val code = normaliseSyncReason(reason,
        SYNC_REASON_NO_ANSWER)
    return JoinAttempt(
        syncRefusalLabel(app.displayName, code),
        false, code, answered, detail)
}

/** v161 root cause, no-answer on every sibling
 *  after an install-over update: Android keeps a
 *  freshly updated app in the STOPPED state until
 *  the user launches it, and neither
 *  ContentProvider.call nor bindService starts a
 *  stopped app — the probe got silence from a
 *  genuine sibling. An explicit broadcast with
 *  FLAG_INCLUDE_STOPPED_PACKAGES is the one
 *  background route that clears stopped state
 *  and starts the process; the sibling receiver
 *  ignores a wake-only broadcast (no package
 *  extra), so nothing else happens. Wake first,
 *  give the process a beat, then handshake. */
fun wakeSiblingApp(ctx: Context, packageName: String) {
    wakeSiblingAppDelivered(ctx, packageName, 0L)
}

/** v162: wake with delivery proof. The v161
 *  fire-and-forget broadcast + fixed sleep still
 *  read no-answer on device, with nothing saying
 *  whether the wake ever landed. An ORDERED
 *  explicit broadcast reports back: if the
 *  sibling receiver ran, its process started and
 *  any stopped state is cleared; if it times
 *  out, the sibling is stopped / deep-sleeping /
 *  background-restricted and no provider or
 *  binder call can reach it until it is opened
 *  once — that exact fact goes in the reject
 *  detail instead of a bare no-answer.
 *  Background thread only. Returns delivered. */
fun wakeSiblingAppDelivered(ctx: Context,
                            packageName: String,
                            timeoutMs: Long): Boolean {
    val latch = CountDownLatch(1)
    val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context,
                               i: Intent?) {
            latch.countDown() } }
    return try {
        ctx.sendOrderedBroadcast(
            Intent(SYNC_APP_ACTION)
                .setClassName(packageName,
                    "$packageName.SyncAppReceiver")
                .putExtra("bookSyncWake", true)
                .addFlags(Intent
                    .FLAG_INCLUDE_STOPPED_PACKAGES or
                    Intent.FLAG_RECEIVER_FOREGROUND),
            null, receiver, null, 0, null, null)
        timeoutMs <= 0L || latch.await(timeoutMs,
            TimeUnit.MILLISECONDS)
    } catch (e: Exception) { false }
}

/** v162 pure: exact no-answer detail for the
 *  reject log — stopped flag, wake delivery and
 *  ping answer, so one screenshot/log line names
 *  the real cause. No user data. */
fun syncWakeDetail(stopped: Boolean,
                   wakeDelivered: Boolean,
                   pingAnswered: Boolean): String =
    "stopped=$stopped wake=" +
        (if (wakeDelivered) "delivered"
         else "timeout") +
        " ping=" +
        (if (pingAnswered) "answered" else "null")

/** Android FLAG_STOPPED on the sibling install:
 *  true = never launched since install/force-stop
 *  (or Samsung deep sleep equivalent state);
 *  components cannot run until opened once or a
 *  stopped-including broadcast lands. */
fun siblingStopped(ctx: Context,
                   packageName: String): Boolean =
    try {
        val flags = ctx.packageManager
            .getApplicationInfo(packageName, 0).flags
        flags and android.content.pm
            .ApplicationInfo.FLAG_STOPPED != 0
    } catch (e: Exception) { false }

/** Poll the sibling provider ping until it
 *  answers (process up, provider published) or
 *  the budget runs out. A cold sibling process
 *  (browser especially) can take seconds on
 *  Samsung; the fixed 700ms sleep probed into
 *  the void. Ping is presence-only; the signed
 *  handshake still decides live. Background
 *  thread only. Returns answered. */
fun awaitSiblingPing(ctx: Context,
                     app: EcosystemApp,
                     budgetMs: Long): Boolean {
    val deadline = System.currentTimeMillis() +
        budgetMs
    while (true) {
        val answered = try {
            ctx.contentResolver.call(
                app.providerAuthority,
                SYNC_PROVIDER_PING, null,
                Bundle()) != null
        } catch (e: Exception) { false }
        if (answered) return true
        if (System.currentTimeMillis() >= deadline)
            return false
        Thread.sleep(300)
    }
}

/** Verify the signed ACK in a PROVE reply. Blank
 *  ACK = older sibling's bare code 1 (accepted: its
 *  server recorded us before replying). A present
 *  ACK must verify against the HELLO identity, and
 *  a present pairing identity must be that same
 *  identity — otherwise proof-failed, never live. */
private fun ackVerified(peerIdentity: SyncIdentity,
                        nonceB: String,
                        app: EcosystemApp,
                        ack: String,
                        ackPairing: String): Boolean {
    if (ackPairing.isNotBlank()) {
        val ackIdentity = parsePairingCode(ackPairing)
            ?: return false
        if (ackIdentity.signPublicKeyB64 !=
                peerIdentity.signPublicKeyB64 ||
                ackIdentity.agreePublicKeyB64 !=
                peerIdentity.agreePublicKeyB64)
            return false
    }
    if (ack.isBlank()) return true
    return verifyAutoJoinAck(peerIdentity, nonceB,
        app.packageName, LAUNCHER_PACKAGE, ack)
}

/** Provider identity exchange: call the sibling's
 *  "<package>.provider" (sync-hello / sync-prove).
 *  answered=false = the route never replied (older
 *  build, unknown authority, exception, no code)
 *  — only then may the caller try the binder. */
private fun autoJoinViaProvider(ctx: Context,
                    store: BookSyncStore,
                    app: EcosystemApp): JoinAttempt {
    val own = ensureSyncIdentity(store)
    val nonceA = freshNonce()
    val hello = try {
        // Authority form (API 30+, minSdk 31): no
        // Uri parsing/visibility step between us
        // and the sibling provider.
        ctx.contentResolver.call(
            app.providerAuthority,
            SYNC_PROVIDER_HELLO, null, Bundle().apply {
                putString(SYNC_EXTRA_CLAIMED,
                    LAUNCHER_PACKAGE)
                putString(SYNC_EXTRA_PAIRING,
                    pairingCode(own))
                putString(SYNC_EXTRA_NONCE, nonceA)
            })
    } catch (e: Exception) {
        return joinFailed(app,
            SYNC_REASON_NO_ANSWER, answered = false,
            detail = "provider-hello " +
                e.javaClass.simpleName + " " +
                (e.message ?: "").take(40))
    } ?: return joinFailed(app,
            SYNC_REASON_NO_ANSWER, answered = false,
            detail = "provider-hello null")
    if (!hello.containsKey(SYNC_EXTRA_CODE))
        return joinFailed(app,
            SYNC_REASON_NO_ANSWER, answered = false)
    if (hello.getInt(SYNC_EXTRA_CODE) != 1)
        return joinFailed(app,
            hello.getString(SYNC_EXTRA_REASON) ?: "")
    val peerIdentity = parsePairingCode(
        hello.getString(SYNC_EXTRA_PAIRING) ?: "")
        ?: return joinFailed(app,
            SYNC_REASON_PROOF_FAILED)
    val proof = hello.getString(SYNC_EXTRA_PROOF) ?: ""
    val nonceB = hello.getString(SYNC_EXTRA_NONCE) ?: ""
    if (nonceB.isBlank() ||
            !verifyAutoJoinProof(peerIdentity, nonceA,
                LAUNCHER_PACKAGE, app.packageName,
                proof))
        return joinFailed(app,
            SYNC_REASON_PROOF_FAILED)
    val prove = try {
        ctx.contentResolver.call(
            app.providerAuthority,
            SYNC_PROVIDER_PROVE, null, Bundle().apply {
                putString(SYNC_EXTRA_CLAIMED,
                    LAUNCHER_PACKAGE)
                putString(SYNC_EXTRA_NONCE, nonceB)
                putString(SYNC_EXTRA_PROOF,
                    syncB64(keystoreSign(
                        autoJoinChallengeBytes(nonceB,
                            app.packageName,
                            LAUNCHER_PACKAGE))))
            })
    } catch (e: Exception) {
        return joinFailed(app,
            SYNC_REASON_NO_ANSWER,
            detail = "provider-prove " +
                e.javaClass.simpleName + " " +
                (e.message ?: "").take(40))
    } ?: return joinFailed(app,
            SYNC_REASON_NO_ANSWER,
            detail = "provider-prove null")
    if (!prove.containsKey(SYNC_EXTRA_CODE))
        return joinFailed(app, SYNC_REASON_NO_ANSWER)
    if (prove.getInt(SYNC_EXTRA_CODE) != 1)
        return joinFailed(app,
            prove.getString(SYNC_EXTRA_REASON) ?: "")
    // ACK in proof extra, echoed nonce in nonce
    // extra (contract): a present nonce must be
    // the challenge nonce.
    val ackNonce = prove.getString(SYNC_EXTRA_NONCE)
        ?: ""
    if (ackNonce.isNotBlank() && ackNonce != nonceB)
        return joinFailed(app,
            SYNC_REASON_PROOF_FAILED)
    if (!ackVerified(peerIdentity, nonceB, app,
            prove.getString(SYNC_EXTRA_PROOF) ?: "",
            prove.getString(SYNC_EXTRA_PAIRING) ?: ""))
        return joinFailed(app,
            SYNC_REASON_PROOF_FAILED)
    recordAutoAppPeer(store, app, peerIdentity)
    return JoinAttempt(store.lastStatus, true)
}

private fun autoJoinViaService(ctx: Context,
                    store: BookSyncStore,
                    app: EcosystemApp): JoinAttempt {
    val own = ensureSyncIdentity(store)
    val latch = CountDownLatch(1)
    var binder: IBinder? = null
    val conn = object : ServiceConnection {
        override fun onServiceConnected(
                name: ComponentName?, service: IBinder?) {
            binder = service; latch.countDown()
        }
        override fun onServiceDisconnected(
                name: ComponentName?) { }
    }
    // Bind explicitly by class so resolution can
    // never land elsewhere; action+package fallback.
    val explicit = Intent(SYNC_SERVICE_ACTION)
        .setClassName(app.packageName,
            app.packageName + ".SyncAppService")
    var bound = try {
        ctx.bindService(explicit, conn,
            Context.BIND_AUTO_CREATE or
                Context.BIND_IMPORTANT)
    } catch (e: Exception) { false }
    if (!bound) bound = try {
        ctx.bindService(Intent(SYNC_SERVICE_ACTION)
            .setPackage(app.packageName), conn,
            Context.BIND_AUTO_CREATE or
                Context.BIND_IMPORTANT)
    } catch (e: Exception) { false }
    if (!bound) {
        try { ctx.unbindService(conn) }
        catch (e: Exception) { }
        return joinFailed(app, SYNC_REASON_NO_ANSWER,
            answered = false,
            detail = "binder bind=false")
    }
    if (!latch.await(5, TimeUnit.SECONDS) ||
            binder == null) {
        try { ctx.unbindService(conn) }
        catch (e: Exception) { }
        return joinFailed(app, SYNC_REASON_TIMEOUT,
            answered = false)
    }
    try {
        val nonceA = freshNonce()
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        val peerIdentity: SyncIdentity
        val nonceB: String
        try {
            data.writeString(LAUNCHER_PACKAGE)
            data.writeString(pairingCode(own))
            data.writeString(nonceA)
            val helloOk = binder!!.transact(
                TX_HELLO, data, reply, 0)
            val helloCode = if (helloOk &&
                    reply.dataAvail() >= 4)
                reply.readInt() else 0
            if (!helloOk || helloCode != 1) {
                if (!helloOk)
                    return joinFailed(app,
                        SYNC_REASON_NO_ANSWER,
                        answered = false)
                val reason = try {
                    if (reply.dataAvail() > 0)
                        reply.readString() ?: ""
                    else ""
                } catch (e: Exception) { "" }
                return joinFailed(app, reason)
            }
            peerIdentity = parsePairingCode(
                reply.readString() ?: "")
                ?: return joinFailed(app,
                    SYNC_REASON_PROOF_FAILED)
            val proof = reply.readString() ?: ""
            nonceB = reply.readString() ?: ""
            if (nonceB.isBlank() ||
                    !verifyAutoJoinProof(peerIdentity,
                        nonceA, LAUNCHER_PACKAGE,
                        app.packageName, proof))
                return joinFailed(app,
                    SYNC_REASON_PROOF_FAILED)
        } finally { data.recycle(); reply.recycle() }
        val data2 = Parcel.obtain()
        val reply2 = Parcel.obtain()
        try {
            data2.writeString(LAUNCHER_PACKAGE)
            data2.writeString(syncB64(keystoreSign(
                autoJoinChallengeBytes(nonceB,
                    app.packageName, LAUNCHER_PACKAGE))))
            // Echo the server nonce so concurrent
            // HELLOs cannot clobber each other's
            // pending challenge. Older servers ignore
            // the extra parcel field.
            data2.writeString(nonceB)
            val proveOk = binder!!.transact(
                TX_PROVE, data2, reply2, 0)
            val proveCode = if (proveOk &&
                    reply2.dataAvail() >= 4)
                reply2.readInt() else 0
            if (!proveOk || proveCode != 1) {
                val reason = try {
                    if (reply2.dataAvail() > 0)
                        reply2.readString() ?: ""
                    else ""
                } catch (e: Exception) { "" }
                return joinFailed(app, reason)
            }
            // Signed ACK (trailing strings; absent on
            // older siblings = bare code 1).
            val ack = try {
                if (reply2.dataAvail() > 0)
                    reply2.readString() ?: "" else ""
            } catch (e: Exception) { "" }
            val ackPairing = try {
                if (reply2.dataAvail() > 0)
                    reply2.readString() ?: "" else ""
            } catch (e: Exception) { "" }
            if (!ackVerified(peerIdentity, nonceB,
                    app, ack, ackPairing))
                return joinFailed(app,
                    SYNC_REASON_PROOF_FAILED)
        } finally { data2.recycle(); reply2.recycle() }
        recordAutoAppPeer(store, app, peerIdentity)
        return JoinAttempt(store.lastStatus, true)
    } catch (e: Exception) {
        return joinFailed(app, SYNC_REASON_NO_ANSWER,
            answered = false,
            detail = "binder " +
                e.javaClass.simpleName)
    } finally {
        try { ctx.unbindService(conn) }
        catch (e: Exception) { }
    }
}

/** Record a failed probe once, with its reason
 *  code in the reject log and the per-sibling link
 *  outcome. Fresh failures drive Couldn't verify
 *  (or Paused); stale ones expire in the status
 *  derivation and reset on success/update. */
private fun recordJoinFailure(store: BookSyncStore,
                              app: EcosystemApp,
                              attempt: JoinAttempt):
        String {
    val code = normaliseSyncReason(attempt.reason,
        SYNC_REASON_NO_ANSWER)
    if (attempt.detail.isBlank())
        logSyncRejectCode(store, app.packageName,
            code)
    else logSyncAppReject(store,
        "${app.packageName} ($code: " +
            "${attempt.detail.take(60)})")
    recordSiblingLink(store, app.packageName,
        SIBLING_PROBE_FAILED, code)
    store.lastStatus = syncRefusalLabel(
        app.displayName, code)
    store.lastAt = System.currentTimeMillis()
    return store.lastStatus
}

/** One attempt, one route: provider first;
 *  binder only when the provider never answered.
 *  An authoritative refusal (paused, cert,
 *  proof) is not retried on the second route. */
private fun autoJoinSiblingOnce(ctx: Context,
                    store: BookSyncStore,
                    app: EcosystemApp): JoinAttempt {
    val viaProvider = try {
        autoJoinViaProvider(ctx, store, app)
    } catch (e: Exception) {
        joinFailed(app, SYNC_REASON_NO_ANSWER,
            answered = false)
    }
    if (viaProvider.joined || viaProvider.answered)
        return viaProvider
    val viaBinder = autoJoinViaService(ctx, store, app)
    val chosen = if (viaBinder.joined ||
            viaBinder.answered ||
            viaBinder.reason == SYNC_REASON_TIMEOUT)
        viaBinder else viaProvider
    return if (chosen.joined ||
            chosen.detail.isNotBlank()) chosen
        else chosen.copy(
            detail = viaProvider.detail.ifBlank {
                viaBinder.detail })
}

/** Probe a sibling: one fresh retry on
 *  proof-failed/timeout/no-answer only (stale
 *  challenge, process restart); never on paused
 *  or cert-mismatch. Failure recorded once. */
fun autoJoinSibling(ctx: Context, store: BookSyncStore,
                    app: EcosystemApp): String {
    // v162: wake with delivery proof, then wait
    // for the provider to actually answer ping
    // before the signed handshake — a fixed sleep
    // probed cold processes into the void and the
    // failure said nothing about why. The exact
    // stopped/wake/ping facts ride in the detail.
    val stopped = siblingStopped(ctx, app.packageName)
    var wakeDelivered = wakeSiblingAppDelivered(
        ctx, app.packageName, 1500L)
    var pingAnswered = awaitSiblingPing(ctx, app,
        if (wakeDelivered) 4000L else 1500L)
    var attempt = autoJoinSiblingOnce(ctx, store, app)
    if (!attempt.joined && attempt.reason in setOf(
            SYNC_REASON_PROOF_FAILED,
            SYNC_REASON_TIMEOUT,
            SYNC_REASON_NO_ANSWER)) {
        wakeDelivered = wakeSiblingAppDelivered(
            ctx, app.packageName, 1500L) ||
            wakeDelivered
        pingAnswered = awaitSiblingPing(ctx, app,
            2500L) || pingAnswered
        attempt = autoJoinSiblingOnce(ctx, store, app)
    }
    if (!attempt.joined &&
            attempt.reason == SYNC_REASON_NO_ANSWER) {
        val wakeDetail = syncWakeDetail(stopped,
            wakeDelivered, pingAnswered)
        attempt = attempt.copy(detail =
            listOf(attempt.detail, wakeDetail)
                .filter { it.isNotBlank() }
                .joinToString(" "))
    }
    return if (attempt.joined) attempt.status
        else recordJoinFailure(store, app, attempt)
}

/** Discover + probe verified siblings, then
 *  publish. No prompt, no UI. Background thread.
 *  force = foreground probe (Sync screen open /
 *  Sync now): every verified sibling is probed,
 *  joined or not, bypassing join backoff, so the
 *  status shown is the truth right now. Without
 *  force, unjoined (or legacy joined-but-never-
 *  verified) siblings are probed subject to
 *  backoff. */
private val syncJoinLock = Any()

fun joinSameDeviceApps(ctx: Context,
                       store: BookSyncStore,
                       force: Boolean = false): String =
    synchronized(syncJoinLock) {
        joinSameDeviceAppsLocked(ctx, store, force) }

private fun joinSameDeviceAppsLocked(ctx: Context,
                       store: BookSyncStore,
                       force: Boolean = false): String {
    ensureLinkVersionReset(ctx, store)
    if (!store.syncEnabled || !store.autoEnabled)
        return intentSyncStatusLabel(store.syncEnabled,
            store.autoEnabled, emptyList())
    val siblings = discoverVerifiedSiblings(ctx, store)
    var status = ""
    for (app in siblings) {
        if (!app.syncService) continue
        val peer = autoAppPeers(store).firstOrNull {
            it.appPackage == app.packageName }
        val needsProbe = force || peer == null ||
            peer.lastVerifiedAt == 0L
        if (!needsProbe) continue
        if (!force) {
            // Backoff: no spam retries when the other
            // app keeps refusing the handshake.
            val (failures, lastAt) =
                joinBackoffState(store, app.packageName)
            if (joinBackoffActive(failures, lastAt,
                    System.currentTimeMillis()))
                continue
        }
        recordSiblingLink(store, app.packageName,
            SIBLING_PROBE_PROBING)
        status = autoJoinSibling(ctx, store, app)
        recordJoinOutcome(store, app.packageName,
            autoAppPeers(store).any {
                it.appPackage == app.packageName &&
                    it.lastVerifiedAt > 0 &&
                    parseSiblingLink(store.siblingLink,
                        app.packageName).first ==
                        SIBLING_PROBE_LIVE })
    }
    // Headline from the one derivation over every
    // sibling: live only when every installed
    // sibling is live. Rendering/deriving status
    // never logs; only the probe above does.
    val states = ecosystemSiblings(LAUNCHER_PACKAGE)
        .map { app ->
            val peer = autoAppPeers(store)
                .firstOrNull {
                    it.appPackage == app.packageName }
            val (outcome, reason, probeAt) =
                parseSiblingLink(store.siblingLink,
                    app.packageName)
            val installed = try {
                ctx.packageManager.getPackageInfo(
                    app.packageName, 0); true
            } catch (e: Exception) { false }
            siblingLinkStatus(
                installed = installed,
                certVerified = siblings.any {
                    it.packageName == app.packageName },
                joined = peer != null,
                syncOn = true,
                lastVerifiedAt =
                    peer?.lastVerifiedAt ?: 0L,
                probeOutcome = outcome,
                probeReason = reason,
                probeAt = probeAt,
                now = System.currentTimeMillis()) }
    val headline = siblingHeadlineStatus(states, true)
    val liveNames = ecosystemSiblings(LAUNCHER_PACKAGE)
        .filterIndexed { i, _ ->
            states[i] ==
                SiblingLinkStatus.CONNECTED_LIVE }
        .map { it.displayName }
    status = when (headline) {
        SiblingLinkStatus.CONNECTED_LIVE ->
            "Connected \u00b7 live \u2014 mutual " +
                "signed exchange verified with " +
                liveNames.joinToString(", ") +
                " on this device. No pairing needed."
        SiblingLinkStatus.COULDNT_VERIFY ->
            "Couldn't verify a Boo(k) app on this " +
                "device yet \u2014 see Boo(k) apps " +
                "on this device for the plain " +
                "reason. They keep trying by " +
                "themselves."
        else -> if (states.all {
                it == SiblingLinkStatus
                    .NOT_INSTALLED })
            intentSyncStatusLabel(true, true,
                emptyList())
        else "Connecting\u2026 Boo(k) apps on " +
            "this device are recognised; the " +
            "signed exchange is being checked."
    }
    store.lastStatus = status
    store.lastAt = System.currentTimeMillis()
    publishSyncToBrowser(ctx, store)
    return status
}

/** v228 (S-CORE-CONSUME): the platform adapter over
 *  SecurityCore's ONE family-caller decision
 *  (verifyFamilyCaller, core 0.11.0 §A surface 1).
 *  This function only gathers PLATFORM facts —
 *  the claimed package, the system-supplied calling
 *  UID, the packages that UID owns, the claimed
 *  package's owner UID (the Android 11+ visibility
 *  fallback input) and the claimed package's
 *  INSTALLED signing certificates — and hands them
 *  to the core as a CallerClaim. The decision
 *  (self refused first, registry, UID binding,
 *  certificate pin) is the core's, identical in
 *  every app; the wire answer for any untrusted
 *  caller stays SYNC_REASON_CERT_MISMATCH (the
 *  frozen interop vocabulary) and the core's
 *  specific reason is recorded only in the
 *  internal reject log at the call sites that log.
 *  Input parity with the hand-rolled verifiedCaller
 *  this replaces was verified case-by-case:
 *  blank/self -> OWN_PACKAGE/UNKNOWN_PACKAGE ->
 *  null; binding via uidPackages OR claimed-uid
 *  equality; no certs -> null; any presented cert
 *  matching the pin -> the app. */
fun verifySyncCaller(ctx: Context,
                     claimed: String,
                     callerPackages: Collection<String>?,
                     callingUid: Int): CallerTrust? {
    if (claimed.isBlank()) return null
    val packages = callerPackages?.toList()
        ?: emptyList()
    // The owner-UID fallback input is only needed
    // when the UID's own package list does not
    // already bind the claim (the old code's exact
    // laziness); -1 = unknown/not installed.
    val claimedUid = if (claimed in packages) -1
        else try {
            ctx.packageManager
                .getPackageUid(claimed, 0)
        } catch (e: Exception) { -1 }
    val certs = installedCertsSha256(ctx, claimed)
    return verifyFamilyCaller(LAUNCHER_PACKAGE,
        CallerClaim(claimed, callingUid, packages,
            claimedUid, certs))
}

/** Server half, shared by the bound service and
 *  the provider communicator. Caller identity is
 *  system-supplied (Binder calling UID, or
 *  ContentProvider.getCallingPackage()) and must
 *  match the claimed package, whose installed
 *  signing certificate must match the pin (any
 *  presented cert). Pending challenges are keyed
 *  by claimed|nonce so concurrent HELLOs from the
 *  same genuine sibling never clobber each other.
 *  On PROVE success this side records joined +
 *  lastVerifiedAt and returns a signed ACK; the
 *  initiator records live only after verifying it. */
object SyncServerCore {
    private data class Pending(val nonce: String,
        val identity: SyncIdentity,
        val app: EcosystemApp)
    private val pending =
        java.util.concurrent.ConcurrentHashMap<
            String, Pair<Long, Pending>>()

    data class HelloResult(val code: Int,
        val reason: String = "",
        val pairing: String = "",
        val proof: String = "",
        val nonce: String = "")

    data class ProveResult(val code: Int,
        val reason: String = "",
        val ack: String = "",
        val pairing: String = "",
        val nonce: String = "")

    private fun verifiedCaller(ctx: Context,
            claimed: String,
            callerPackages: Collection<String>?,
            callingUid: Int): EcosystemApp? =
        verifySyncCaller(ctx, claimed, callerPackages,
            callingUid)?.app

    fun hello(ctx: Context, claimed: String,
              pairing: String, nonceA: String,
              callerPackages: Collection<String>?,
              callingUid: Int = -1): HelloResult {
        val store = BookSyncStore(ctx)
        // v228 (S-CORE-CONSUME, audit F3): verify
        // BEFORE the paused gate. An unverified
        // caller now gets CERT_MISMATCH regardless
        // of pause state — the old order leaked one
        // bit (PAUSED vs CERT_MISMATCH told a bogus
        // caller whether sync was on). A verified
        // caller while paused still gets PAUSED.
        val app = verifiedCaller(ctx, claimed,
            callerPackages, callingUid)
        if (app == null) {
            logSyncRejectCode(store, claimed,
                SYNC_REASON_CERT_MISMATCH)
            return HelloResult(0,
                SYNC_REASON_CERT_MISMATCH)
        }
        ensureLinkVersionReset(ctx, store)
        if (!store.syncEnabled || !store.autoEnabled)
            return HelloResult(0, SYNC_REASON_PAUSED)
        val identity = parsePairingCode(pairing)
            ?: return HelloResult(0,
                SYNC_REASON_PROOF_FAILED)
        if (nonceA.isBlank())
            return HelloResult(0,
                SYNC_REASON_PROOF_FAILED)
        val own = ensureSyncIdentity(store)
        val nonceB = freshNonce()
        val now = System.currentTimeMillis()
        pending[syncPendingKey(claimed, nonceB)] =
            now to Pending(nonceB, identity, app)
        // Prune stale pendings (>5 min).
        pending.entries.removeIf {
            now - it.value.first > 300_000 }
        return HelloResult(1, "",
            pairingCode(own),
            syncB64(keystoreSign(
                autoJoinChallengeBytes(nonceA,
                    claimed, LAUNCHER_PACKAGE))),
            nonceB)
    }

    /** [nonceEcho] is the server nonce from HELLO.
     *  Caller cert is checked before any pending is
     *  touched; an unknown echoed nonce answers
     *  timeout and touches nothing (never consume
     *  another HELLO's pending). Success records
     *  joined + lastVerifiedAt here and returns the
     *  signed ACK + our pairing identity for the
     *  initiator to verify. */
    fun prove(ctx: Context, claimed: String,
              proof: String, nonceEcho: String,
              callerPackages: Collection<String>?,
              callingUid: Int = -1): ProveResult {
        val store = BookSyncStore(ctx)
        // v228 (S-CORE-CONSUME, audit F3): verify
        // before the paused gate, exactly as in
        // hello — no pause-state bit leaks to an
        // unverified caller.
        if (verifiedCaller(ctx, claimed,
                callerPackages, callingUid) == null) {
            logSyncRejectCode(store, claimed,
                SYNC_REASON_CERT_MISMATCH)
            return ProveResult(0,
                SYNC_REASON_CERT_MISMATCH)
        }
        if (!store.syncEnabled || !store.autoEnabled) {
            logSyncRejectCode(store, claimed,
                SYNC_REASON_PAUSED)
            return ProveResult(0, SYNC_REASON_PAUSED)
        }
        val pend = takePendingChallenge(pending,
            claimed, nonceEcho)
        if (pend == null) {
            logSyncRejectCode(store, claimed,
                SYNC_REASON_TIMEOUT)
            return ProveResult(0, SYNC_REASON_TIMEOUT)
        }
        val ok = verifyAutoJoinProof(pend.identity,
            pend.nonce, LAUNCHER_PACKAGE,
            claimed, proof)
        if (!ok) {
            logSyncRejectCode(store, claimed,
                SYNC_REASON_PROOF_FAILED)
            return ProveResult(0,
                SYNC_REASON_PROOF_FAILED)
        }
        recordAutoAppPeer(store, pend.app,
            pend.identity)
        val own = ensureSyncIdentity(store)
        return ProveResult(1, "",
            syncB64(keystoreSign(autoJoinAckBytes(
                pend.nonce, LAUNCHER_PACKAGE,
                claimed))),
            pairingCode(own), pend.nonce)
    }
}

/** Bound-service transport (all Boo(k) apps host
 *  .SyncAppService, action SYNC_SERVICE). */
class SyncAppService : Service() {
    private fun callerPackages(): List<String> =
        packageManager.getPackagesForUid(
            Binder.getCallingUid())?.toList()
            ?: emptyList()

    private val binder = object : Binder() {
        override fun onTransact(code: Int, data: Parcel,
                                reply: Parcel?,
                                flags: Int): Boolean {
            // v161: a handshake handler exception
            // must answer code 0 + reason, never
            // silence (silence reads as no-answer
            // and hides the real fault).
            return try { when (code) {
                TX_HELLO -> {
                    val claimed = data.readString() ?: ""
                    val pairing = data.readString() ?: ""
                    val nonceA = data.readString() ?: ""
                    val r = SyncServerCore.hello(
                        this@SyncAppService, claimed,
                        pairing, nonceA, callerPackages(),
                        Binder.getCallingUid())
                    reply?.writeInt(r.code)
                    if (r.code == 1) {
                        reply?.writeString(r.pairing)
                        reply?.writeString(r.proof)
                        reply?.writeString(r.nonce)
                    } else reply?.writeString(r.reason)
                    true
                }
                TX_PROVE -> {
                    val claimed = data.readString() ?: ""
                    val proof = data.readString() ?: ""
                    // v157 nonce echo; older clients
                    // send nothing after the proof.
                    val nonceEcho = try {
                        if (data.dataAvail() > 0)
                            data.readString() ?: ""
                        else ""
                    } catch (e: Throwable) { "" }
                    val r = SyncServerCore.prove(
                        this@SyncAppService, claimed,
                        proof, nonceEcho,
                        callerPackages(),
                        Binder.getCallingUid())
                    reply?.writeInt(r.code)
                    if (r.code == 1) {
                        // Signed ACK + identity
                        // (trailing strings; older
                        // clients ignore them).
                        reply?.writeString(r.ack)
                        reply?.writeString(r.pairing)
                    } else reply?.writeString(r.reason)
                    true
                }
                else -> super.onTransact(code, data,
                    reply, flags)
            } } catch (e: Throwable) {
                // v218 (S4): Throwable, not just
                // Exception — an Error in a
                // handshake handler (the trace's
                // candidate 2 names the binder
                // frame explicitly) must still
                // answer code 0 + reason, never
                // die uncaught on the binder
                // thread.
                if (code == TX_HELLO ||
                        code == TX_PROVE) {
                    try {
                        reply?.setDataPosition(0)
                        reply?.writeInt(0)
                        reply?.writeString(
                            SYNC_REASON_NO_ANSWER)
                    } catch (ignored: Throwable) { }
                    true
                } else false
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder = binder
}

/** v157 provider communicator:
 *  content://com.walhsys.foldduo.provider
 *  call("sync-hello"|"sync-prove"|"ping").
 *  getCallingPackage() is supplied by Android
 *  itself and is NOT subject to package-visibility
 *  filtering, so a genuine sibling can never be
 *  refused here for lack of <queries> — the
 *  suspected root of the browser refusing the
 *  launcher identity. Certificate pin still
 *  checked exactly as on the service path.
 *  No data is exposed: ping returns presence +
 *  capabilities only; hello/prove exchange public
 *  identity keys with signed challenges. */
class SyncProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?,
                      extras: Bundle?): Bundle? {
        val ctx = context ?: return null
        val caller = callingPackage
        return when (method) {
            SYNC_PROVIDER_PING,
            "intent-sync-status" -> try {
                // Presence only for a verified sibling
                // (or ourselves); everyone else null.
                // v228 (S-CORE-CONSUME): the sibling
                // check routes through the core
                // decision (verifySyncCaller); the
                // self-presence policy stays explicit
                // app-side, exactly as before — this
                // app answers its own ping.
                val app = caller?.let {
                    if (it == LAUNCHER_PACKAGE) null
                    else verifySyncCaller(ctx, it,
                        listOf(it),
                        Binder.getCallingUid())?.app }
                // v162: ping always answers with a
                // reason (shared contract) — silence
                // read as no-answer and hid whether
                // the process was even reached. No
                // presence data for unverified callers.
                if (caller != LAUNCHER_PACKAGE &&
                        app == null) Bundle().apply {
                    putInt(SYNC_EXTRA_CODE, 0)
                    putString(SYNC_EXTRA_REASON,
                        SYNC_REASON_CERT_MISMATCH)
                } else Bundle().apply {
                    val store = BookSyncStore(ctx)
                    putString("app", "Boo(k) Launcher")
                    putBoolean("present", true)
                    putBoolean("intentSyncOn",
                        store.syncEnabled &&
                            store.autoEnabled)
                    putBoolean("syncService", true)
                    putString("providerAuthority",
                        "com.walhsys.foldduo.provider")
                    putString("capabilities",
                        "launcher,intent-engine," +
                        "sync-hello,sync-prove," +
                        "sync-pull,wipe-epoch," +
                        "support-tip," +
                        "intent-profile,revocation")
                }
            } catch (e: Throwable) {
                // v218 (S4): the ping branch caught
                // NOTHING — an Error here (the
                // trace's candidate 2 covers the
                // provider frame) died uncaught on
                // the caller's binder thread. It now
                // answers code 0 + reason like every
                // other branch, per the v162 shared
                // contract.
                Bundle().apply {
                    putInt(SYNC_EXTRA_CODE, 0)
                    putString(SYNC_EXTRA_REASON,
                        SYNC_REASON_NO_ANSWER)
                }
            }
            PLACECARD_CAPABILITY_METHOD -> try {
                // v232 (PlaceCard, S1): the capability
                // signal the Wallet's fire-time
                // election reads — exactly {publisher
                // id, capable, published-at}, served
                // ONLY to a pin-verified sibling
                // through the v228 core decision
                // (verifySyncCaller). Unverified
                // callers get the shared contract's
                // code 0 + SYNC_REASON_CERT_MISMATCH
                // and no data. Device-local by
                // construction: a provider answer,
                // never a sync record, never exported.
                val app = caller?.let {
                    verifySyncCaller(ctx, it,
                        listOf(it),
                        Binder.getCallingUid())?.app }
                if (app == null) Bundle().apply {
                    putInt(SYNC_EXTRA_CODE, 0)
                    putString(SYNC_EXTRA_REASON,
                        SYNC_REASON_CERT_MISMATCH)
                } else Bundle().apply {
                    // Publish before serving: the
                    // answer is recomputed from the
                    // live facts at the moment it is
                    // asked for, so a revocation
                    // observed since the last publish
                    // event can never be served stale.
                    publishPlaceCardCapability(ctx)
                    val signal = placeCardSignalFromString(
                        BookSyncStore(ctx).placeCardSignal)
                    putInt(SYNC_EXTRA_CODE, 1)
                    if (signal != null) {
                        val fields =
                            placeCardSignalFields(signal)
                        putString("publisher",
                            fields["publisher"] as String)
                        putBoolean("capable",
                            fields["capable"] as Boolean)
                        putLong("publishedAt",
                            fields["publishedAt"] as Long)
                    } else {
                        putString("publisher",
                            LAUNCHER_PACKAGE)
                        putBoolean("capable", false)
                        putLong("publishedAt", 0L)
                    }
                }
            } catch (e: Throwable) {
                Bundle().apply {
                    putInt(SYNC_EXTRA_CODE, 0)
                    putString(SYNC_EXTRA_REASON,
                        SYNC_REASON_NO_ANSWER)
                }
            }
            SYNC_PROVIDER_HELLO -> try {
                val r = SyncServerCore.hello(ctx,
                    extras?.getString(
                        SYNC_EXTRA_CLAIMED) ?: "",
                    extras?.getString(
                        SYNC_EXTRA_PAIRING) ?: "",
                    extras?.getString(
                        SYNC_EXTRA_NONCE) ?: "",
                    listOfNotNull(caller),
                    Binder.getCallingUid())
                Bundle().apply {
                    putInt(SYNC_EXTRA_CODE, r.code)
                    putString(SYNC_EXTRA_REASON, r.reason)
                    putString(SYNC_EXTRA_PAIRING, r.pairing)
                    putString(SYNC_EXTRA_PROOF, r.proof)
                    putString(SYNC_EXTRA_NONCE, r.nonce)
                }
            } catch (e: Throwable) {
                // v218 (S4): Throwable, not just
                // Exception (candidate 2's shape).
                Bundle().apply {
                    putInt(SYNC_EXTRA_CODE, 0)
                    putString(SYNC_EXTRA_REASON,
                        SYNC_REASON_NO_ANSWER)
                }
            }
            SYNC_PROVIDER_PROVE -> try {
                val r = SyncServerCore.prove(
                    ctx,
                    extras?.getString(
                        SYNC_EXTRA_CLAIMED) ?: "",
                    extras?.getString(
                        SYNC_EXTRA_PROOF) ?: "",
                    extras?.getString(
                        SYNC_EXTRA_NONCE) ?: "",
                    listOfNotNull(caller),
                    Binder.getCallingUid())
                Bundle().apply {
                    putInt(SYNC_EXTRA_CODE, r.code)
                    putString(SYNC_EXTRA_REASON, r.reason)
                    // Signed ACK + identity for the
                    // initiator to verify.
                    putString(SYNC_EXTRA_PROOF, r.ack)
                    putString(SYNC_EXTRA_NONCE, r.nonce)
                    putString(SYNC_EXTRA_PAIRING,
                        r.pairing)
                }
            } catch (e: Throwable) {
                // v218 (S4): Throwable, not just
                // Exception (candidate 2's shape).
                Bundle().apply {
                    putInt(SYNC_EXTRA_CODE, 0)
                    putString(SYNC_EXTRA_REASON,
                        SYNC_REASON_NO_ANSWER)
                }
            }
            SYNC_PROVIDER_PULL -> try {
                serveSyncPull(ctx, caller, extras)
            } catch (e: Throwable) {
                Bundle().apply {
                    putInt(SYNC_EXTRA_CODE, 0)
                    putString(SYNC_EXTRA_REASON,
                        SYNC_REASON_NO_ANSWER)
                }
            }
            SYNC_PROVIDER_WIPE_EPOCH -> try {
                serveWipeEpoch(ctx, caller, extras)
            } catch (e: Throwable) {
                Bundle().apply {
                    putInt(SYNC_EXTRA_CODE, 0)
                    putString(SYNC_EXTRA_REASON,
                        SYNC_REASON_NO_ANSWER)
                }
            }
            // v162: unknown methods answer code +
            // reason too, never silence.
            else -> Bundle().apply {
                putInt(SYNC_EXTRA_CODE, 0)
                putString(SYNC_EXTRA_REASON,
                    SYNC_REASON_NO_ANSWER)
            }
        }
    }

    override fun query(uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri,
            values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?,
            selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri,
            values: ContentValues?, selection: String?,
            selectionArgs: Array<out String>?): Int = 0
}

// ---- v222 (Commission 2, Step 5): provider pull
// serving — closes G3; D5 closed by implementing.
// Every token in the ping capabilities string now
// maps to something real: sync-pull and wipe-epoch
// are the methods below; revocation is served by
// both (the planner always serves the log's
// revocation knowledge, and the epoch method's
// store carries the revocation records);
// intent-profile is a servable category via
// sync-pull (the profile RECORD stays Vault-owned
// and Vault-served — this app holds only its own
// encrypted-at-rest copy in a form it cannot
// re-serve, and says so rather than pretending);
// support-tip is a fleet-wide capability token,
// advertised identically by the Vault's provider,
// not a call() method name. ----

const val SYNC_PROVIDER_PULL = "sync-pull"
const val SYNC_PROVIDER_WIPE_EPOCH = "wipe-epoch"

/** The Launcher's held sync state as a SyncLog
 *  for the core's pull planner. The Launcher
 *  persists record stores, not updates, so this
 *  builds a documented STATE VIEW: held records
 *  (browser suggestions, store-and-forwarded
 *  foreign records, wipe epochs, revocations)
 *  plus freshly rebuilt own records (launcher
 *  suggestions, concept weights, the portable
 *  settings record — the same set the publish
 *  path sends), wrapped as update shells. The
 *  view is a planner input only: it is never
 *  serialised as updates and its shells are never
 *  verified — planPull emits record lines, and
 *  the receiving app's consume path does its own
 *  verification and revocation checks, as with
 *  every package. */
fun pullStateLog(ctx: Context,
                 store: BookSyncStore): SyncLog {
    val records = mutableListOf<SyncRecord>()
    records += parseSyncRecords(store.browserRecords)
        ?: emptyList()
    records += parseSyncRecords(store.foreignRecords)
        ?: emptyList()
    records += parseSyncRecords(store.wipeEpochs)
        ?: emptyList()
    records += parseSyncRecords(store.revokedRecords)
        ?: emptyList()
    if (store.shareLauncherSuggestions)
        records += launcherSuggestionRecords(ctx)
    if (IntentStore.learningConsented(ctx))
        LearningStore.ownSyncFields(ctx)?.let { fields ->
            records += SyncRecord(
                SyncCategory.INTENT.id,
                "concept-weights",
                System.currentTimeMillis(),
                fields = fields) }
    val prefs = PrefsStore.get(ctx)
    if (prefs.hasExplicitSearchProvider())
        records += SyncRecord(
            SyncCategory.SETTINGS.id,
            "portable-settings",
            System.currentTimeMillis(),
            fields = mapOf("searchProviderId" to
                prefs.searchProvider))
    val own = ensureSyncIdentity(store)
    val updates = records.mapIndexed { i, r ->
        val shell = SyncUpdate(
            originDeviceId = r.originDeviceId
                .ifBlank { own.deviceId },
            originFingerprint = own.fingerprint,
            signPublicKeyB64 = own.signPublicKeyB64,
            agreePublicKeyB64 = own.agreePublicKeyB64,
            seq = (i + 1).toLong(),
            prevHash = "state-view",
            timestamp = r.updatedAt, record = r,
            hash = "", signatureB64 = "")
        shell.copy(hash = shell.computeHash())
    }
    // v231 (S1): the held explicit-feedback updates
    // ride the state view as THEMSELVES — the real
    // signed updates from the feedback store, not
    // record shells — because planPull serves the
    // fold winners by folding the log's updates
    // (feedbackState verifies each one; an unsigned
    // shell could never fold, so the user's word
    // would silently not be served). stateRecords
    // excludes the feedback category by the core's
    // own rule, so nothing here is served twice:
    // the records above are state, these updates
    // are the fold's input, and the planner keeps
    // the two apart.
    // v232 (PlaceCard, S1): the held binding updates
    // ride the state view as themselves too — the
    // same reasoning as the feedback updates above:
    // planPull serves place-card FOLD WINNERS by
    // folding the log's updates (placeCardState
    // verifies each one), and stateRecords excludes
    // the place-card category by the core's own
    // rule, so nothing is served twice.
    return SyncLog(updates +
        feedbackUpdatesFromString(store.feedbackUpdates) +
        placeCardUpdatesFromString(store.placeCardUpdates))
}

/** Caller gate shared by the pull methods: the
 *  claimed package must BE the Binder caller and
 *  must verify as an ecosystem sibling (cert pin),
 *  the same primitives the ping branch uses; a
 *  paused sync answers paused, as hello/prove do. */
private fun pullRefusal(ctx: Context,
                        caller: String?,
                        claimed: String): String? {
    // v228 (S-CORE-CONSUME): routed through the
    // same core decision as hello/prove
    // (verifySyncCaller). The provider's
    // getCallingPackage() is system-supplied, so
    // the claimed package IS the caller's package
    // list of one; the Binder UID rides along for
    // the core's fallback binding. One deliberate,
    // core-mandated tightening over the old
    // hand-rolled check: a SELF pull is now
    // refused (OWN_PACKAGE) — the old code's
    // verifyEcosystemAppAny would have served this
    // app's own package. No in-family consumer
    // calls it: outbound pulls target siblings
    // only (named in the v228 HANDOVER).
    val verified = if (caller == null ||
            claimed != caller) null
        else verifySyncCaller(ctx, claimed,
            listOf(caller),
            try { Binder.getCallingUid() }
            catch (e: Exception) { -1 })
            ?.takeIf { it.trusted }
    if (verified == null)
        return SYNC_REASON_CERT_MISMATCH
    val store = BookSyncStore(ctx)
    if (!store.syncEnabled || !store.autoEnabled)
        return SYNC_REASON_PAUSED
    return null
}

private fun refusedBundle(reason: String): Bundle =
    Bundle().apply {
        putInt(SYNC_EXTRA_CODE, 0)
        putString(SYNC_EXTRA_REASON, reason)
    }

/** sync-pull: serve this app's held state to a
 *  verified sibling, planned by the core's
 *  planPull over the state view — every category
 *  this app store-and-forwards is servable by
 *  construction, always-travel categories ride
 *  regardless of the request, retired (undone)
 *  epochs are never served as current. Extras in:
 *  claimedPackage, categories (comma list;
 *  absent = the whole canonical set), slice
 *  (Int). Extras out: code/reason, lines (the
 *  requested slice's record lines), slice,
 *  slices, categories (served, comma list),
 *  oversized (count of lines over a whole slice
 *  budget — served alone, named, never dropped). */
fun serveSyncPull(ctx: Context, caller: String?,
                  extras: Bundle?): Bundle {
    val claimed = extras?.getString(
        SYNC_EXTRA_CLAIMED) ?: ""
    pullRefusal(ctx, caller, claimed)?.let {
        return refusedBundle(it) }
    val store = BookSyncStore(ctx)
    val requested = extras?.getString("categories")
        ?.split(",")?.map { it.trim() }
        ?.filter { it.isNotEmpty() }?.toSet()
        ?.takeIf { it.isNotEmpty() }
        ?: CategoryCore.allIds
    val plan = planPull(pullStateLog(ctx, store),
        PullRequest(caller ?: "", requested),
        retiredEpochIds = store.undoneWipeEpochs)
    val slice = (extras?.getInt("slice") ?: 0)
        .coerceIn(0, maxOf(0, plan.slices.size - 1))
    return Bundle().apply {
        putInt(SYNC_EXTRA_CODE, 1)
        putString(SYNC_EXTRA_REASON, "")
        putStringArray("lines",
            (plan.slices.getOrNull(slice)
                ?: emptyList()).toTypedArray())
        putInt("slice", slice)
        putInt("slices", plan.slices.size)
        putString("categories", plan.categoriesServed
            .sorted().joinToString(","))
        putInt("oversized", plan.oversizedLines.size)
    }
}

/** wipe-epoch: the fleet shape the Vault's
 *  provider set — the newest non-retired epoch's
 *  serialised record plus the plain wipe status.
 *  Retired here means undone (this app's
 *  epochRetired inputs: no delivered-recorded or
 *  superseded sets exist in this app's store). */
fun serveWipeEpoch(ctx: Context,
                   caller: String?,
                   extras: Bundle?): Bundle {
    val claimed = extras?.getString(
        SYNC_EXTRA_CLAIMED) ?: ""
    pullRefusal(ctx, caller, claimed)?.let {
        return refusedBundle(it) }
    val store = BookSyncStore(ctx)
    val epoch = storedWipeEpochs(store)
        .filter { !epochRetired(it.id, emptySet(),
            emptySet(), store.undoneWipeEpochs) }
        .maxByOrNull { it.at }
    return Bundle().apply {
        putInt(SYNC_EXTRA_CODE, 1)
        putString(SYNC_EXTRA_REASON, "")
        putString("wipeEpochRecord", epoch?.let {
            serialiseSyncRecords(
                listOf(wipeEpochRecord(it))) } ?: "")
        putString("wipeStatus", store.wipeStatus)
    }
}

// ---- Publish / consume (automatic, event-driven) ----

/** Launcher suggestions for the browser: top Intent
 *  Engine apps, label/package/reason only. Sensitive
 *  categories and locked/hidden apps never publish. */
fun launcherSuggestionRecords(ctx: Context):
        List<SyncRecord> {
    val prefs = PrefsStore.get(ctx)
    if (!prefs.intentEngineEnabled ||
            prefs.intentPausedUntil >
                System.currentTimeMillis())
        return emptyList()
    val apps = refreshAppsIfStale(ctx).filter { app ->
        capsuleIntentEligible(app.category,
            AppLockGate.isLocked(ctx, app),
            appKey(app) in prefs.hiddenApps,
            inCapsule = false) &&
            app.packageName != ctx.packageName }
    val now = System.currentTimeMillis()
    return IntentStore.rankApps(ctx, apps, limit = 8)
        .filter { capsuleIntentRelevant(it.second) }
        .take(6)
        .map { (app, ranking) ->
            SyncRecord(
                SyncCategory.LAUNCHER_SUGGESTIONS.id,
                app.packageName, now,
                fields = mapOf(
                    "label" to app.label.take(80),
                    "package" to app.packageName,
                    "reason" to (IntentStore.reasonText(
                        ranking, apps) ?: "")
                        .take(160)))
        }
}

fun publishSyncToBrowser(ctx: Context,
                         store: BookSyncStore): String? {
    if (!store.syncEnabled || !store.autoEnabled ||
            !store.shareLauncherSuggestions)
        return null
    val peers = autoAppPeers(store)
    if (peers.isEmpty()) return null
    // v215: two more records ride this package.
    // (1) The concept-weights record (§6 publishing):
    // this device's folded concept snapshot in the
    // shared wire form (hashes + numbers only),
    // category shared.intent.concepts, id
    // "concept-weights" — the exact record the
    // Browser publishes beside describe-concepts.
    // (2) The portable-settings record (Addendum S):
    // ONLY the searchProviderId field, and only when
    // the user has an explicit provider choice to
    // publish — the Launcher never publishes Browser
    // settings it does not own. Both ride the
    // existing package and its toggles.
    val extra = mutableListOf<SyncRecord>()
    val nowMs = System.currentTimeMillis()
    if (IntentStore.learningConsented(ctx))
        LearningStore.ownSyncFields(ctx)?.let { fields ->
            extra += SyncRecord(SyncCategory.INTENT.id,
                "concept-weights", nowMs, fields = fields)
        }
    val syncPrefs = PrefsStore.get(ctx)
    if (syncPrefs.hasExplicitSearchProvider())
        extra += SyncRecord(SyncCategory.SETTINGS.id,
            "portable-settings", nowMs,
            fields = mapOf("searchProviderId" to
                syncPrefs.searchProvider))
    val records = filterSyncRecords(
        launcherSuggestionRecords(ctx) + extra)
    // v216 (crash-loop fix): the dedupe gate compares
    // CONTENT, not the stamped serialisation — v215's
    // hash covered the fresh updatedAt stamps, so it
    // never matched and every consume was answered by
    // another publish (trace §3a).
    val hash = syncRecordsContentHash(records)
    // v222 (Step 5): the gate is the core's
    // broadcastDue over the BROADCAST route's own
    // stamp — the diverted-push rule (a stamp is
    // earned only by the route that delivered;
    // see the stamp site below).
    if (!broadcastDue(store.lastPublishHash, hash))
        return null
    val own = ensureSyncIdentity(store)
    val categories = listOf(
        SyncCategory.LAUNCHER_SUGGESTIONS.id,
        SyncCategory.INTENT.id,
        SyncCategory.SETTINGS.id)
    // v218 (diversion audit §6 item 2): the cap
    // outcome is decided BEFORE the chain state
    // moves. The updates are built
    // speculatively (buildSyncUpdates — signed,
    // chained to the current head, NOT
    // committed); the single package is tried
    // first, exactly as before; only a package
    // that fits — whole, or as a planned set
    // of in-cap chunks — is committed
    // (commitSyncUpdates) and broadcast. An
    // over-cap publish that cannot be chunked
    // appends NOTHING: v217 appended first and
    // cap-checked after, so a stuck publish
    // grew its own log on every trigger.
    val updates = buildSyncUpdates(store, own,
        records)
    val fullPayload = serialiseSyncPayload(
        updates, SyncLog(updates).haveVector())
    val fullText = encryptSyncPayload(fullPayload,
        categories,
        own, sign = { keystoreSign(it) },
        deviceRecipients = peers.map { it.identity },
        recoveryKeyNormalised = null,
        createdAt = System.currentTimeMillis())
    // v222 (Step 5): chunk planning + measurement
    // are PublishCore's, in PARCEL BYTES (Brick A
    // R4 — the char-cap planner this replaces
    // parcelled to ~2x its cap on the Binder
    // wire). Single-shot when the whole package
    // measures within budget; otherwise groups of
    // WHOLE updates from the core planner, each
    // group's real text measured before anything
    // is committed or sent. A multi-update group
    // that still measures over budget is split to
    // singletons by the shell; a singleton that is
    // over travels alone and is REPORTED in the
    // status line (the core's oversized rule) —
    // where the old planner refused the whole
    // publish, nothing is silently dropped now.
    val oversizedNote: String
    val texts: List<String>
    if (parcelBytes(fullText) <= PARCEL_BUDGET_BYTES) {
        oversizedNote = ""
        texts = listOf(fullText)
    } else {
        val payloadLines = fullPayload
            .lines().filter { it.isNotEmpty() }
        val updateChars = payloadLines.drop(2)
            .map { it.length }.toIntArray()
        val fixedChars = payloadLines[0].length + 1 +
            payloadLines[1].length + 1
        val oversized = oversizedChunkGroups(
            updateChars, fixedChars)
        oversizedNote = if (oversized.isEmpty()) ""
            else " (${oversized.size} oversized " +
                "record(s) sent alone over the " +
                "size budget.)"
        val groups = planChunks(updateChars,
            fixedChars)
        val chunkTexts = mutableListOf<String>()
        for (group in groups) {
            val groupUpdates = group.map {
                updates[it] }
            val groupText = encryptSyncPayload(
                serialiseSyncPayload(groupUpdates,
                    SyncLog(groupUpdates)
                        .haveVector()),
                categories,
                own, sign = { keystoreSign(it) },
                deviceRecipients = peers.map {
                    it.identity },
                recoveryKeyNormalised = null,
                createdAt =
                    System.currentTimeMillis())
            if (parcelBytes(groupText) <=
                    PARCEL_BUDGET_BYTES ||
                group.size == 1) {
                chunkTexts += groupText
            } else {
                // Shell split: singletons, each
                // measured; an over-budget
                // singleton travels alone (it is
                // in the oversized report above).
                for (single in groupUpdates) {
                    chunkTexts += encryptSyncPayload(
                        serialiseSyncPayload(
                            listOf(single),
                            SyncLog(listOf(single))
                                .haveVector()),
                        categories,
                        own, sign = {
                            keystoreSign(it) },
                        deviceRecipients = peers.map {
                            it.identity },
                        recoveryKeyNormalised = null,
                        createdAt =
                            System.currentTimeMillis())
                }
            }
        }
        texts = chunkTexts
    }
    // The send is possible: NOW the chain
    // state moves (once, for the whole
    // publish — chunks share one chain), and
    // only then does anything leave. If
    // another append moved the head while
    // this publish was being built, the
    // commit refuses and nothing is sent;
    // the next trigger rebuilds.
    if (!commitSyncUpdates(store, updates))
        return null
    // v157: every auto-recognised peer (browser +
    // Intent Vault), not browser only. The package
    // is encrypted to exactly those peers' keys.
    for (text in texts) {
        for (peer in peers) {
            if (peer.appPackage.isBlank()) continue
            ctx.sendBroadcast(Intent(SYNC_APP_ACTION)
                .setPackage(peer.appPackage)
                .putExtra("bookSyncPackage", text)
                .putExtra("bookSyncAutomatic", true))
        }
    }
    // The stamp is written only here — after the
    // full broadcast above completed — and it is
    // the BROADCAST route's own stamp: no other
    // route writes lastPublishHash, which is the
    // stampEarnedBy(BROADCAST, BROADCAST) case of
    // the core's per-route stamp rule.
    store.lastPublishHash = hash
    store.lastAt = System.currentTimeMillis()
    store.lastStatus =
        "Synced with Boo(k) Browser on this device " +
            "just now." + oversizedNote
    return store.lastStatus
}

/** v159 stolen/lost device: revoke a paired
 *  device. Writes the signed revocation record
 *  (§6), removes the pairing here, and gossips the
 *  revocation to Boo(k) apps on this device so
 *  they reject that device's later updates too.
 *  Pre-revocation data stays; the revoked device
 *  cannot undo it and cannot rejoin with the same
 *  identity. Caller gates this behind a fresh
 *  step-up (StepUpAction.REVOKE_DEVICE). Returns
 *  true when the revocation was sent to a sibling. */
fun revokePairedDevice(ctx: Context,
                       store: BookSyncStore,
                       target: SyncIdentity): Boolean {
    val at = System.currentTimeMillis()
    val record = revocationRecord(target, at)
    recordRevocations(store, listOf(record))
    val peers = autoAppPeers(store)
    if (peers.isEmpty()) return false
    val own = ensureSyncIdentity(store)
    // v191 (audit H13): chain append via the one
    // locked transaction (record.updatedAt == at).
    val update = appendSyncUpdates(store, own,
        listOf(record)).single()
    val text = encryptSyncPayload(
        serialiseSyncPayload(listOf(update),
            SyncLog(listOf(update)).haveVector()),
        listOf(SYNC_REVOCATION_CATEGORY),
        own, sign = { keystoreSign(it) },
        deviceRecipients = peers.map { it.identity },
        recoveryKeyNormalised = null,
        createdAt = at)
    // v222 (Step 5): the canonical measure — parcel
    // bytes against the parcel budget (was the
    // 400,000-char cap; R4).
    if (parcelBytes(text) > PARCEL_BUDGET_BYTES)
        return false
    for (peer in peers) {
        if (peer.appPackage.isBlank()) continue
        ctx.sendBroadcast(Intent(SYNC_APP_ACTION)
            .setPackage(peer.appPackage)
            .putExtra("bookSyncPackage", text)
            .putExtra("bookSyncAutomatic", true))
    }
    store.lastStatus =
        "Device revoked. Boo(k) apps will reject " +
            "its later sync updates."
    store.lastAt = at
    return true
}

/** Consume a same-device package: auto-import only
 *  from an auto-recognised peer whose keys match
 *  exactly. Anything else imports nothing. */
fun consumeSyncFromApp(ctx: Context,
                       store: BookSyncStore,
                       pkg: String): String {
    // v156: an explicit wipe epoch always travels
    // and applies even while sync is paused (§15);
    // suggestion data still honours the pause.
    // v159: revocations travel the same way, and
    // the Intent Profile has its own toggle — the
    // browsing-suggestions switch no longer gates
    // either of them.
    val paused = !store.syncEnabled ||
        !store.autoEnabled
    val own = ensureSyncIdentity(store)
    return when (val opened = decryptSyncPackage(pkg,
            own.fingerprint, { keystoreAgree(it) },
            null)) {
        is com.walhsys.bookcore.sync.SyncOpenResult.Ok -> {
            val sender = autoAppPeers(store)
                .firstOrNull {
                    it.identity.fingerprint ==
                        opened.header.sender.fingerprint }
            val keysMatch = sender != null &&
                sender.identity.signPublicKeyB64 ==
                    opened.header.sender.signPublicKeyB64 &&
                sender.identity.agreePublicKeyB64 ==
                    opened.header.sender.agreePublicKeyB64
            if (!keysMatch) {
                logSyncAppReject(store,
                    "sync package from an unrecognised " +
                        "sender")
                store.lastStatus =
                    "A sync package from an " +
                        "unrecognised app was ignored. " +
                        "Nothing imported."
                store.lastAt = System.currentTimeMillis()
                store.lastStatus
            } else {
                // v216 (§15 rule 3): freshness of any
                // epoch in this package is judged
                // against the last successful contact
                // BEFORE this one — captured now, before
                // this contact is recorded.
                val senderDeviceId =
                    opened.header.sender.deviceId
                val priorContact = lastContactFor(store,
                    senderDeviceId)
                // v222 (Commission 2, Step 4): the
                // sender's pairing time — the third
                // freshness input the core's
                // classifyEpochLanding takes (an
                // epoch predating the pairing is
                // STALE). The local 2-input
                // epochFreshness could not express
                // it.
                val senderPairedAt =
                    parsePairedDevices(store.pairedDevices)
                        .firstOrNull {
                            it.identity.deviceId ==
                                senderDeviceId }
                        ?.pairedAt ?: 0L
                noteSuccessfulContact(store, senderDeviceId,
                    System.currentTimeMillis())
                // v216 (rule 10): record the fleet
                // recovery id from the verified header —
                // the only verifier an undo accepts. The
                // key itself never lands here, only its
                // id, and only from a package whose keys
                // matched exactly.
                opened.header.recoveryId
                    ?.takeIf { it.isNotBlank() }?.let {
                        if (store.fleetRecoveryId != it)
                            store.fleetRecoveryId = it }
                // BOOKLOG payloads carry records
                // inside signed updates (records list
                // is empty by protocol); verify each
                // update before applying its record.
                val verifiedUpdates = opened.updates
                    .filter { it.verify() }
                // v228 (S-NOTICE): persist the
                // verified updates as fleet-security
                // evidence (bounded, local-only) —
                // the classifier's honest input,
                // since this app keeps record stores,
                // not an update log.
                recordFleetEvidence(store,
                    verifiedUpdates)
                // v230 (Slice 2, S3b): persist the
                // verified explicit-feedback updates
                // alongside — the search gate's fold
                // input (FeedbackLauncher). Same
                // discipline: verified only, bounded,
                // local-only.
                recordFeedbackUpdates(store,
                    verifiedUpdates)
                // v232 (PlaceCard, S1): persist the
                // verified card↔place binding updates
                // alongside — the capsule section's
                // fold input (PlaceCardLauncher). Same
                // discipline: verified only, bounded,
                // local-only. A fold change re-derives
                // the registration set and refreshes
                // the capsule's place-card state.
                if (verifiedUpdates.any {
                        it.record.category ==
                            com.walhsys.bookcore.sync
                                .SYNC_PLACECARD_CATEGORY }) {
                    recordPlaceCardUpdates(store,
                        verifiedUpdates)
                    try {
                        PlaceCardGeofence.reconcile(ctx)
                        refreshPlaceCardUiState(ctx)
                    } catch (e: Throwable) { }
                }
                // v159 stolen-device: revocations in
                // this batch apply to the batch too,
                // and later updates from a revoked
                // origin are rejected (§6). Wipe and
                // revocation records always travel.
                recordRevocations(store,
                    verifiedUpdates.map { it.record } +
                        opened.records)
                val revocations =
                    storedRevocations(store)
                val incoming = opened.records.filter {
                    !revocationRejects(
                        opened.header.sender.deviceId,
                        it.updatedAt, it.category,
                        revocations) } +
                    verifiedUpdates.filter {
                        !revocationRejects(
                            it.originDeviceId,
                            it.timestamp,
                            it.record.category,
                            revocations) }
                        .map { it.record }
                // v216 (§15): recording and application
                // are separate acts. Every epoch is
                // RECORDED unconditionally (the guard
                // record — storedWipeEpochs — is what
                // rejects stale pre-wipe records), but
                // APPLICATION is freshness- and
                // consent-gated and time-scoped:
                //  - an undone epoch never applies;
                //  - an epoch applies at most once;
                //  - an epoch this app originated was
                //    already applied at creation;
                //  - a declined epoch stays declined;
                //  - a STALE epoch (rule 3) or a level-3
                //    epoch from another app waits for
                //    the user's decision in Privacy &
                //    wipe — recorded, deferred, deleted
                //    nothing;
                //  - a FRESH level 1–2 epoch applies
                //    now, scoped to its own timestamp.
                // The rule-6 status record is written
                // BEFORE any deletion it describes.
                val senderLabel = siblingAppDisplayName(
                    sender.appPackage)
                val nowMs = System.currentTimeMillis()
                for (epochId in incoming.mapNotNull {
                        parseWipeUndo(it) }) {
                    if (epochId in store.undoneWipeEpochs)
                        continue
                    store.undoneWipeEpochs =
                        store.undoneWipeEpochs + epochId
                    removePendingWipeEpoch(store, epochId)
                    appendWipeEvent(store, WipeEvent(
                        epochId, senderLabel,
                        setOf("learned"), 1, 0L, nowMs,
                        EpochFreshness.FRESH,
                        "undone — announced by " +
                            senderLabel))
                }
                val epochs = incoming
                    .mapNotNull { parseWipeEpoch(it) }
                var appliedAny = false
                var deferredAny = false
                for (epoch in epochs) {
                    val alreadyRecorded =
                        storedWipeEpochs(store)
                            .any { it.id == epoch.id }
                    recordWipeEpoch(store, epoch)
                    val originatedHere =
                        senderDeviceId == own.deviceId
                    // v222 (Step 4): the core's
                    // freshness classification +
                    // landing decision (EpochCore).
                    // The undone / applied /
                    // originated / declined branches
                    // below stay explicit ahead of
                    // the decision: undone and
                    // applied are the core's
                    // RECORD_ONLY inputs (kept as
                    // branches for their distinct
                    // rule-6 wordings), and DECLINED
                    // has no core input at all — it
                    // is this app's persisted-state
                    // gate, named as such. What the
                    // decision decides is the
                    // remaining fork: DEFER_CONSENT
                    // vs APPLY, with alreadyPending
                    // fed from the pending store so
                    // a re-delivery can never flip
                    // a deferred epoch to APPLY.
                    // recordOnlyChannel is false:
                    // this channel applies fresh
                    // epochs — its contract since
                    // v156/v216.
                    val freshness = classifyEpochLanding(
                        epoch.at, priorContact ?: 0L,
                        senderPairedAt)
                    val landingAction = epochAction(
                        freshness, epoch.level,
                        isOriginator = originatedHere,
                        alreadyApplied = epoch.id in
                            store.appliedWipeEpochs,
                        undone = epoch.id in
                            store.undoneWipeEpochs,
                        recordOnlyChannel = false,
                        alreadyPending =
                            pendingWipeEpochList(store)
                                .any { it.epoch.id ==
                                    epoch.id })
                    when {
                        epoch.id in
                            store.undoneWipeEpochs -> {
                            if (!alreadyRecorded)
                                appendWipeEvent(store,
                                    WipeEvent(epoch.id,
                                        senderLabel,
                                        epoch.categories,
                                        epoch.level, epoch.at,
                                        nowMs, freshness,
                                        "recorded only — " +
                                            "this wipe was " +
                                            "undone"))
                        }
                        originatedHere ||
                            epoch.id in
                                store.appliedWipeEpochs -> {
                            if (originatedHere)
                                store.appliedWipeEpochs =
                                    store.appliedWipeEpochs +
                                        epoch.id
                            if (!alreadyRecorded)
                                appendWipeEvent(store,
                                    WipeEvent(epoch.id,
                                        senderLabel,
                                        epoch.categories,
                                        epoch.level, epoch.at,
                                        nowMs, freshness,
                                        "recorded only — " +
                                            "already " +
                                            "applied here"))
                        }
                        epoch.id in
                            store.declinedWipeEpochs -> {
                            if (!alreadyRecorded)
                                appendWipeEvent(store,
                                    WipeEvent(epoch.id,
                                        senderLabel,
                                        epoch.categories,
                                        epoch.level, epoch.at,
                                        nowMs, freshness,
                                        "recorded only — " +
                                            "you declined " +
                                            "this wipe " +
                                            "here"))
                        }
                        landingAction ==
                            EpochAction.DEFER_CONSENT -> {
                            appendWipeEvent(store,
                                WipeEvent(epoch.id,
                                    senderLabel,
                                    epoch.categories,
                                    epoch.level, epoch.at,
                                    nowMs, freshness,
                                    "waiting for your " +
                                        "decision in " +
                                        "Privacy & wipe"))
                            addPendingWipeEpoch(store,
                                PendingWipeEpoch(epoch,
                                    senderLabel, nowMs,
                                    freshness))
                            deferredAny = true
                        }
                        else -> {
                            appendWipeEvent(store,
                                WipeEvent(epoch.id,
                                    senderLabel,
                                    epoch.categories,
                                    epoch.level, epoch.at,
                                    nowMs, freshness,
                                    "applied"))
                            applyWipeEpochScoped(ctx,
                                store, epoch)
                            store.appliedWipeEpochs =
                                store.appliedWipeEpochs +
                                    epoch.id
                            appliedAny = true
                        }
                    }
                }
                if (appliedAny)
                    store.wipeStatus =
                        "Wipe applied on this phone " +
                            "in Boo(k) Launcher."
                if (deferredAny)
                    store.wipeStatus =
                        "A wipe from another Boo(k) " +
                            "app is waiting for your " +
                            "decision in Privacy & " +
                            "wipe. Nothing was deleted."
                val guard = storedWipeEpochs(store)
                val fresh = incoming.filter {
                    !wipeRejectsRecord(it, guard) }
                // v216 (crash-loop fix): consume must
                // CONVERGE — the answer-publish at the
                // end fires only when this consume
                // actually changed local state. v215
                // answered every package, and with the
                // publish dedupe gate dead the exchange
                // had no fixed point.
                var changed = false
                if (!paused &&
                        store.receiveBrowsingSuggestions) {
                    val beforeBrowser =
                        store.browserRecords
                    val beforeForeign =
                        store.foreignRecords
                    applyBrowserSuggestions(store, fresh)
                    if (store.browserRecords !=
                            beforeBrowser ||
                        store.foreignRecords !=
                            beforeForeign)
                        changed = true
                }
                // v160 Intent Profile: canonical
                // ciphertext record (plus legacy
                // receive forms), decrypted with this
                // app's sync agree Keystore key, stored
                // encrypted (Vault owns editing). Its
                // own toggle; a newer tombstone clears
                // and keeps its LWW stamp. Values are
                // never logged or published here.
                if (!paused &&
                        store.receiveIntentProfile) {
                    val current =
                        loadIntentProfileState(store)
                    var next = current
                    for (r in fresh.filter {
                            isIntentProfileRecord(it) })
                        next = applyIntentProfileRecord(
                            next, r, own.deviceId,
                            { keystoreAgree(it) })
                    if (next != current) {
                        storeIntentProfile(store, next)
                        changed = true
                    }
                }
                // v215 (§6 consumption): a sibling's
                // concept-weights record becomes a
                // remote snapshot in LearningStore —
                // newest per origin only, recovered
                // against the local vocabulary (hashes
                // that name nothing here are dropped by
                // the adapter). The origin is the
                // update's own device id, so the merge
                // dedupes per device exactly as the
                // core specifies. Learning consent gates
                // it: no consent, no fleet profile.
                if (!paused &&
                        IntentStore.learningConsented(ctx)) {
                    for (u in verifiedUpdates) {
                        val r = u.record
                        if (r.category ==
                                SyncCategory.INTENT.id &&
                            r.id == "concept-weights" &&
                            !r.deleted) {
                            // v216 (rule 10): a sibling
                            // serving OUR OWN origin's
                            // snapshot back is holding a
                            // copy of our profile — the
                            // undo restore source.
                            if (u.originDeviceId ==
                                own.deviceId)
                                recordUndoCopy(store, r,
                                    senderLabel)
                            if (LearningStore
                                    .applyRemoteSnapshot(
                                        ctx,
                                        snapshotFromConceptFields(
                                            u.originDeviceId,
                                            r.fields,
                                            r.updatedAt,
                                            knownConceptIds())))
                                changed = true
                        }
                    }
                }
                // v215 (Addendum S): a sibling's
                // portable-settings record may carry a
                // searchProviderId — adopted as this
                // app's DEFAULT only when the user has
                // no explicit choice here (the
                // Browser-landed policy, verbatim).
                if (!paused) {
                    val prefs = PrefsStore.get(ctx)
                    val providerRecord = fresh.firstOrNull {
                        it.category ==
                            SyncCategory.SETTINGS.id &&
                            it.id == "portable-settings" &&
                            !it.deleted }
                    if (providerRecord != null) {
                        val adopted = adoptProvider(
                            prefs.searchProvider,
                            prefs.hasExplicitSearchProvider(),
                            providerRecord.fields[
                                "searchProviderId"],
                            searchProviders.map { it.id }
                                .toSet())
                        if (adopted != null &&
                            prefs.adoptSearchProvider(adopted,
                                siblingAppDisplayName(
                                    sender.appPackage)))
                            changed = true
                    }
                }
                store.lastAt = System.currentTimeMillis()
                store.lastStatus =
                    if (appliedAny || deferredAny)
                        store.wipeStatus
                    else if (paused)
                        "Intent Network is paused."
                    else "Synced with " +
                        "${sender.identity.deviceName} " +
                        "on this device just now."
                refreshBrowsingForNow(ctx, store)
                // Answer with our suggestions so both
                // sides converge in one exchange
                // (publish honours its own toggles).
                // v216: ONLY when this consume changed
                // something — an answer to an unchanged
                // package is the loop's other gear.
                if (!paused && changed)
                    publishSyncToBrowser(ctx, store)
                store.lastStatus
            }
        }
        is com.walhsys.bookcore.sync.SyncOpenResult.Failed -> {
            store.lastStatus =
                "A same-device sync package couldn't " +
                    "be opened (${opened.plainReason}). " +
                    "Nothing imported."
            store.lastAt = System.currentTimeMillis()
            store.lastStatus
        }
    }
}

// ---- v222 (Commission 2, Step 2): CategoryCore
// adoption. The canonical category set + defaults
// are the core's (CategoryCore); this app's
// enablement stays toggle-based (the plan's third
// divergence, accepted): the three BookSyncStore
// toggles below are the user's recorded choices
// for the three categories this app governs, and
// CategoryCore.enabled is the ONLY defaulting rule
// applied to them — an untouched toggle reads the
// canonical default (every category defaults ON,
// including HISTORY / INTENT / BROWSER_SUGGESTIONS,
// whose v221 enum defaults were OFF but read
// nowhere — the flip is pinned by the Step-0
// flip-table fixture, harness/fixtures/v222/
// categories.txt), and an explicit OFF wins in
// both directions. ----

/** The user's recorded per-category choices, as
 *  the core's rule consumes them. Pure form (the
 *  three toggle values) so the rule executes in
 *  tests without a store. */
fun syncCategoryUserSet(shareLauncher: Boolean,
                        receiveBrowsing: Boolean,
                        receiveProfile: Boolean):
        Map<String, Boolean> = mapOf(
    SyncCategory.LAUNCHER_SUGGESTIONS.id to
        shareLauncher,
    SyncCategory.BROWSER_SUGGESTIONS.id to
        receiveBrowsing,
    SyncCategory.INTENT_PROFILE.id to receiveProfile)

fun syncCategoryUserSet(store: BookSyncStore):
        Map<String, Boolean> =
    syncCategoryUserSet(store.shareLauncherSuggestions,
        store.receiveBrowsingSuggestions,
        store.receiveIntentProfile)

/** Effective enablement of one category here:
 *  the core's rule over this app's toggles. */
fun syncCategoryEnabled(store: BookSyncStore,
                        id: String): Boolean =
    CategoryCore.enabled(id, syncCategoryUserSet(store))

/** Store-and-forward preservation (v222 Step 2):
 *  the canonical set reclassifies four namespaces
 *  this app does not hold — passwords, cards,
 *  identities, media — from foreign (v221) to
 *  known. The Launcher's relay duty for namespaces
 *  it does not consume is unchanged by the
 *  reclassification: a record is store-and-
 *  forwarded when its namespace is foreign to the
 *  canonical set OR is one of these four
 *  canonical-but-unheld namespaces. (planPull
 *  serves the store at Step 5; the store's
 *  contents are what it serves.) */
val STORE_FORWARD_ONLY_CATEGORY_IDS: Set<String> =
    setOf(SyncCategory.PASSWORDS.id,
        SyncCategory.CARDS.id,
        SyncCategory.IDENTITIES.id,
        SyncCategory.MEDIA.id)

fun isStoreForwardOnlyCategory(category: String):
        Boolean =
    isForeignSyncCategory(category) ||
        category in STORE_FORWARD_ONLY_CATEGORY_IDS

private fun applyBrowserSuggestions(
        store: BookSyncStore,
        incoming: List<SyncRecord>) {
    val clean = filterSyncRecords(incoming)
    val browser = clean.filter {
        it.category ==
            SyncCategory.BROWSER_SUGGESTIONS.id }
    if (browser.isNotEmpty()) {
        val current = parseSyncRecords(
            store.browserRecords) ?: emptyList()
        val merged = mergeSyncRecords(current, browser,
            setOf(SyncCategory.BROWSER_SUGGESTIONS.id),
            System.currentTimeMillis())
        store.browserRecords =
            serialiseSyncRecords(merged.first)
    }
    // Foreign namespaces: store-and-forward only,
    // never applied here. Intent Profile records
    // (incl. the legacy category) are consumed
    // above and never store-and-forwarded.
    val foreign = clean.filter {
        isStoreForwardOnlyCategory(it.category) &&
            !isIntentProfileRecord(it) }
    if (foreign.isNotEmpty()) {
        val current = parseSyncRecords(
            store.foreignRecords) ?: emptyList()
        val merged = mergeSyncRecords(current, foreign,
            foreign.map { it.category }.toSet(),
            System.currentTimeMillis())
        store.foreignRecords =
            serialiseSyncRecords(merged.first)
    }
}

/** v243 (S-HOST-ALLOW-AGAIN): THE browsing
 *  suppression set — the one list the capsule
 *  filter suppresses by AND the Settings
 *  "Not suggested" websites rows list, so the
 *  two can never drift: this device's local
 *  don't-suggest hosts, its local not-now hosts
 *  still inside their seven-day window, and
 *  the fleet fold's suppressed HOST subjects.
 *  Timed vetoes are listed exactly while they
 *  are in force — an expired not-now is no
 *  longer a veto and leaves the filter and the
 *  list at the same instant, because both read
 *  this one function (the package list's parity
 *  shape: its timed entries show while they
 *  stand, with Allow again to lift one early).
 *  Pure; executed by V243Test. */
fun browsingSuppressedHosts(
        localDontSuggest: Set<String>,
        localNotNowUntil: Map<String, Long>,
        fleetState: List<ExplicitFeedback>,
        nowMs: Long): Set<String> =
    localDontSuggest +
        localNotNowUntil.filterValues { it > nowMs }.keys +
        suppressedSubjects(fleetState,
            FeedbackSubjectKind.HOST, nowMs)

/** v243: the local half of a browsing dismissal,
 *  as a pure set transform — browsingFeedback's
 *  writes and the pool predicate below run the
 *  same code the filter reads back. */
fun hostSetsAfterDismissal(
        localDontSuggest: Set<String>,
        localNotNowUntil: Map<String, Long>,
        host: String, dontSuggest: Boolean,
        nowMs: Long): Pair<Set<String>,
        Map<String, Long>> =
    if (dontSuggest)
        (localDontSuggest + host) to localNotNowUntil
    else localDontSuggest to (localNotNowUntil +
        (host to nowMs + FEEDBACK_NOT_NOW_MS))

/** v243 (S-HOST-ALLOW-AGAIN): the local half of
 *  a host allow-again — the host leaves BOTH
 *  local sets. Either half alone would leave
 *  the veto alive on one side: the authored
 *  ALLOW_AGAIN act (browsingAllowAgain)
 *  supersedes the fold's veto, and these clears
 *  retire the write-through cache of this
 *  device's own acts. Pure; executed by
 *  V243Test. */
fun hostSetsAfterAllowAgain(
        localDontSuggest: Set<String>,
        localNotNowUntil: Map<String, Long>,
        host: String): Pair<Set<String>,
        Map<String, Long>> =
    (localDontSuggest - host) to
        (localNotNowUntil - host)

/** v243 (S-POOL-HONESTY): does dismissing
 *  [host] leave the browsing pool EMPTY? The
 *  pool is the core filter over [records] with
 *  the post-dismissal suppression set — the
 *  same arithmetic refreshBrowsingForNow runs
 *  a beat later, computed at the dismissal
 *  beat itself so the card can say so when
 *  nothing is left, instead of vanishing and
 *  reading as the whole website surface dying
 *  (Barney, 1 Jan). Pure; executed by
 *  V243Test. */
fun browsingPoolEmptyAfterDismissal(
        records: List<SyncRecord>,
        localDontSuggest: Set<String>,
        localNotNowUntil: Map<String, Long>,
        fleetState: List<ExplicitFeedback>,
        host: String, dontSuggest: Boolean,
        nowMs: Long): Boolean {
    val (ds, nn) = hostSetsAfterDismissal(
        localDontSuggest, localNotNowUntil, host,
        dontSuggest, nowMs)
    return browsingSuggestionsFromRecords(records,
        browsingSuppressedHosts(ds, nn, fleetState,
            nowMs)).isEmpty()
}

fun browsingSuggestions(store: BookSyncStore):
        List<BrowsingSuggestion> {
    val now = System.currentTimeMillis()
    // v231 (S2): the fleet fold's HOST acts gate
    // here too — the founding consumer shape from
    // the FeedbackCore contract (suppressedSubjects
    // fed straight into the core filter's
    // suppressedHosts parameter). A don't-suggest
    // authored on ANY fleet app's surface is
    // honoured by this filter, not only this
    // device's own local sets; the local sets stay
    // unioned in, as v230's search gate unions
    // them — the user's word, whichever vehicle
    // carries it.
    // v243: the union itself is
    // browsingSuppressedHosts now — the Settings
    // websites list reads the same function, so
    // what is listed is exactly what is filtered.
    val suppressed = browsingSuppressedHosts(
        store.suppressedHosts, store.notNowHosts,
        fleetFeedbackStateCached(store), now)
    return browsingSuggestionsFromRecords(
        parseSyncRecords(store.browserRecords)
            ?: emptyList(), suppressed)
}

fun refreshBrowsingForNow(ctx: Context,
                          store: BookSyncStore) {
    val prefs = PrefsStore.get(ctx)
    BrowsingForNowState.pick =
        if (prefs.intentEngineEnabled &&
                prefs.intentCapsuleEnabled &&
                prefs.intentPausedUntil <=
                    System.currentTimeMillis())
            browsingSuggestions(store).firstOrNull()
        else null
    // v243 (S-POOL-HONESTY): a live pick retires
    // the pool-empty notice — when a successor
    // exists, the replacement is the information
    // and no line is owed.
    if (BrowsingForNowState.pick != null)
        BrowsingForNowState.poolEmptyNotice = false
    BrowsingForNowState.tick++
}

fun browsingFeedback(ctx: Context, host: String,
                     dontSuggest: Boolean) {
    val store = BookSyncStore(ctx)
    val now = System.currentTimeMillis()
    // v243 (S-POOL-HONESTY): the pool as THIS
    // dismissal leaves it, computed before the
    // writes from the same inputs the filter
    // reads after them (the dismissal's own
    // suppression rides the predicate's local
    // half, exactly as the filter unions it in).
    val poolEmpty = browsingPoolEmptyAfterDismissal(
        parseSyncRecords(store.browserRecords)
            ?: emptyList(),
        store.suppressedHosts, store.notNowHosts,
        fleetFeedbackStateCached(store), host,
        dontSuggest, now)
    val (ds, nn) = hostSetsAfterDismissal(
        store.suppressedHosts, store.notNowHosts,
        host, dontSuggest, now)
    store.suppressedHosts = ds
    store.notNowHosts = nn
    // v231 (S1): the act also authors a FeedbackCore
    // record into the fleet publish path — the
    // founding case of the 28 Dec trace (this tap
    // used to write ONLY the local sets above, so
    // the veto never left this app while the visit
    // data it vetoes travelled freely). One clock
    // for both forms: the record's not-now lifts at
    // the same instant the local entry does. The
    // local sets remain, as the write-through cache
    // of this device's own acts.
    authorFeedback(ctx, FeedbackSubjectKind.HOST,
        host,
        if (dontSuggest) FeedbackAction.DONT_SUGGEST
        else FeedbackAction.NOT_NOW_UNTIL,
        until = if (dontSuggest) 0L
            else now + FEEDBACK_NOT_NOW_MS,
        atMs = now)
    refreshBrowsingForNow(ctx, store)
    // v243: the honesty assignment lands AFTER
    // the refresh, so the refresh's clear-on-a-
    // live-pick cannot erase the beat this
    // dismissal just created; a dismissal that
    // leaves a successor assigns false here (and
    // the refresh already cleared it) — the two
    // agree, and the line fires iff the pool is
    // actually empty.
    BrowsingForNowState.poolEmptyNotice = poolEmpty
}

/** v243 (S-HOST-ALLOW-AGAIN): the websites
 *  rows' Allow again — the package treatment's
 *  mirror for a host (IntentStore.feedback
 *  applies the profile change AND authors the
 *  act; this does both halves for hosts). The
 *  local sets lose the host
 *  (hostSetsAfterAllowAgain), and the
 *  ALLOW_AGAIN act is authored into the fleet,
 *  superseding the veto under the core gate —
 *  a veto that arrived from another fleet app
 *  is lifted by the act alone, a local one by
 *  both halves together. The pick refresh runs
 *  in the same beat, so a re-eligible host can
 *  be offered again without a restart. */
fun browsingAllowAgain(ctx: Context, host: String) {
    val store = BookSyncStore(ctx)
    val now = System.currentTimeMillis()
    val (ds, nn) = hostSetsAfterAllowAgain(
        store.suppressedHosts, store.notNowHosts,
        host)
    store.suppressedHosts = ds
    store.notNowHosts = nn
    authorFeedback(ctx, FeedbackSubjectKind.HOST,
        host, FeedbackAction.ALLOW_AGAIN,
        until = 0L, atMs = now)
    refreshBrowsingForNow(ctx, store)
    SuggestionRefresh.tick++
}

/** Broadcast intake: exported because the sender is
 *  another app; trust comes from the auto-recognised
 *  peer keys inside the signed package, never from
 *  the intent itself. Pairing codes are not needed
 *  same-device and import nothing here. */
class SyncAppReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context,
                           intent: Intent?) {
        if (intent?.action != SYNC_APP_ACTION) return
        // v218 (S4, vault-unlock crash trace
        // candidate 2): the receiver's MAIN-THREAD
        // frame is Throwable-caught too. The
        // worker thread below has caught
        // Throwable since v216, but the frame
        // that runs HERE — unmarshalling a
        // potentially ~800 KB string extra,
        // the safe-mode gate, goAsync — had no
        // catch at all: an Error landing in it
        // (an OutOfMemoryError from the unparcel
        // is the trace's named case) was an
        // uncaught death on the main thread.
        // An Error here now drops the broadcast,
        // nothing more.
        var pending: PendingResult? = null
        try {
            // v216 (crash-loop fix): safe mode gates
            // the receiver too — while armed, a sync
            // broadcast starts no work at all.
            if (!syncWorkAllowed(ctx)) return
            // A wake-only broadcast is not a shape
            // this receiver serves (the core door's
            // WAKE action belongs to receivers that
            // run a wake handling; this one never
            // has) — it returns silently, exactly as
            // before v228. Named, not wired.
            if (intent.getStringExtra(
                    "bookSyncPackage") == null &&
                    intent.hasExtra("bookSyncWake"))
                return
            val pkg = intent
                .getStringExtra("bookSyncPackage")
            // v228 (S-CORE-CONSUME, audit F1): the
            // core DOOR runs first, before any
            // thread, parse beyond the envelope
            // header, or state touch. A broadcast
            // carries no trustworthy sender — the
            // door spends only cheap shape facts
            // and the header's CLAIM (a peer on
            // record?) to decide whether verified
            // ingest (step 2, consumeSyncFromApp —
            // unchanged, it re-verifies everything)
            // may be started at all. DROP_SILENTLY:
            // no thread, no status write; only the
            // deduped internal reject log records
            // the door's reason, which the core
            // contract expressly permits.
            if (pkg != null) {
                val store = BookSyncStore(ctx)
                val header = parseSyncHeader(pkg)
                val known = header != null &&
                    autoAppPeers(store).any {
                        it.identity.fingerprint ==
                            header.sender.fingerprint }
                val verdict = receiverDoorDecision(
                    ReceiverDoorInput(
                        ReceiverDoorAction.PACKAGE,
                        payloadPresent =
                            pkg.isNotBlank(),
                        payloadBytes = pkg.length,
                        headerParses = header != null,
                        claimedSenderKnown = known,
                        attemptsInWindow =
                            doorAttemptCount(
                                header?.sender
                                    ?.fingerprint
                                    ?: "unparseable")))
                if (verdict.decision ==
                        ReceiverDoorDecision
                            .DROP_SILENTLY) {
                    logSyncAppReject(store,
                        "sync package dropped at " +
                            "the door (" +
                            verdict.reason + ")")
                    return
                }
            }
            if (pkg.isNullOrBlank() ||
                    !pkg.startsWith("BOOKSYNC/"))
                return
            val result = goAsync()
            pending = result
            Thread {
                try {
                    consumeSyncFromApp(ctx,
                        BookSyncStore(ctx), pkg)
                } catch (e: Throwable) {
                    // Never crash the launcher for
                    // sync — v216: Throwable, not
                    // just Exception, so an Error in
                    // the sync workload drops the
                    // cycle instead of killing the
                    // process and arming the loop.
                } finally { result.finish() }
            }.start()
        } catch (e: Throwable) {
            try { pending?.finish() }
            catch (ignored: Throwable) { }
        }
    }
}

/** v228 (S-CORE-CONSUME, F1): adapter-side door
 *  attempt counting — in-memory, per claimed
 *  sender, over the core's DOOR_RATE_WINDOW_MS.
 *  Returns the count of PRIOR attempts inside the
 *  current window, then records this one. The
 *  LIMIT is core policy (receiverDoorDecision);
 *  only the bookkeeping lives here. */
private val doorAttemptLock = Any()
private val doorAttempts =
    mutableMapOf<String, MutableList<Long>>()

fun doorAttemptCount(senderKey: String): Int {
    val now = System.currentTimeMillis()
    synchronized(doorAttemptLock) {
        val list = doorAttempts.getOrPut(senderKey) {
            mutableListOf() }
        list.removeAll { now - it >= DOOR_RATE_WINDOW_MS }
        val prior = list.size
        list.add(now)
        if (doorAttempts.size > 64) {
            // Bound the map itself: drop senders
            // whose windows have fully expired.
            val it = doorAttempts.entries.iterator()
            while (it.hasNext()) {
                val e = it.next()
                e.value.removeAll {
                    now - it >= DOOR_RATE_WINDOW_MS }
                if (e.value.isEmpty()) it.remove()
            }
        }
        return prior
    }
}

/** Kick same-device sync: discover, auto-join,
 *  publish, refresh For now. Background, no UI. */
fun kickSameDeviceSync(ctx: Context) {
    if (!syncWorkAllowed(ctx)) return
    Thread {
        try {
            val store = BookSyncStore(ctx)
            joinSameDeviceApps(ctx, store)
            refreshBrowsingForNow(ctx, store)
            // v228 (S-SYNC): one rendezvous round
            // after the join — best-effort finding
            // for paired cross-device peers. Every
            // failure is swallowed inside the round;
            // LAN/same-device sync works exactly as
            // before with rendezvous entirely down.
            try {
                RendezvousTransport.round(ctx, store)
            } catch (e: Throwable) { }
        } catch (e: Throwable) {
            // Sync must never break the launcher —
            // v216: Throwable, as in the receiver.
        }
    }.start()
}
