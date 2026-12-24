package com.walhsys.foldduo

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
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.SecureRandom
import java.security.Signature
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
    val appPackage: String = ""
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
                        o.optString("appPackage")))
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
        .put("appPackage", d.appPackage))
    return a.toString()
}

/** Browsing For now pick shared with the capsule
 *  probe; refreshed on every consume/feedback. */
object BrowsingForNowState {
    var pick by mutableStateOf<BrowsingSuggestion?>(null)
    var tick by mutableStateOf(0)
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
    var logSeq: Long
        get() = sp.getLong("syncLogSeq", 0L)
        set(v) = sp.edit().putLong("syncLogSeq", v)
            .apply()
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
}

private fun syncKeyStore(): KeyStore =
    KeyStore.getInstance("AndroidKeyStore")
        .apply { load(null) }

private fun ensureEcKey(alias: String, purpose: Int):
        String {
    val ks = syncKeyStore()
    if (!ks.containsAlias(alias)) {
        val gen = KeyPairGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_EC,
            "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(alias,
            purpose)
            .setAlgorithmParameterSpec(
                ECGenParameterSpec("secp256r1"))
            .apply {
                if (purpose ==
                        KeyProperties.PURPOSE_SIGN)
                    setDigests(
                        KeyProperties.DIGEST_SHA256)
            }.build()
        gen.initialize(spec)
        gen.generateKeyPair()
    }
    val cert = ks.getCertificate(alias)
        ?: throw IllegalStateException(
            "Keystore key missing")
    return syncB64(cert.publicKey.encoded)
}

fun ensureSyncIdentity(store: BookSyncStore):
        SyncIdentity {
    val signPub = ensureEcKey(SYNC_SIGN_ALIAS,
        KeyProperties.PURPOSE_SIGN or
            KeyProperties.PURPOSE_VERIFY)
    val agreePub = ensureEcKey(SYNC_AGREE_ALIAS,
        KeyProperties.PURPOSE_AGREE_KEY)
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
    val entry = syncKeyStore()
        .getEntry(SYNC_SIGN_ALIAS, null)
        as KeyStore.PrivateKeyEntry
    return Signature.getInstance("SHA256withECDSA")
        .apply { initSign(entry.privateKey); update(data) }
        .sign()
}

fun keystoreAgree(ephemeralPublicKeyX509: ByteArray):
        ByteArray {
    val entry = syncKeyStore()
        .getEntry(SYNC_AGREE_ALIAS, null)
        as KeyStore.PrivateKeyEntry
    val ka = KeyAgreement.getInstance("ECDH",
        "AndroidKeyStore")
    ka.init(entry.privateKey)
    ka.doPhase(ecPublicKey(ephemeralPublicKeyX509), true)
    return ka.generateSecret()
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
        List<EcosystemApp> =
    ecosystemSiblings(LAUNCHER_PACKAGE)
        .mapNotNull { app ->
            val certs = installedCertsSha256(ctx,
                app.packageName)
            if (certs.isEmpty())
                return@mapNotNull null
            val verified = verifyEcosystemAppAny(
                app.packageName, certs)
            if (verified == null && store != null) {
                val note = "${app.packageName} " +
                    "(certificate does not match the " +
                    "pinned Boo(k) certificate)"
                if (!store.rejectLog.contains(note))
                    logSyncAppReject(store, note)
            }
            verified
        }

fun autoAppPeers(store: BookSyncStore):
        List<PairedDevice> =
    parsePairedDevices(store.pairedDevices)
        .filter { it.source == "auto-app" }

fun recordAutoAppPeer(store: BookSyncStore,
                      app: EcosystemApp,
                      identity: SyncIdentity) {
    val paired = parsePairedDevices(store.pairedDevices)
    paired.removeAll {
        it.source == "auto-app" &&
            it.appPackage == app.packageName }
    paired.add(PairedDevice(
        identity.copy(deviceName = app.displayName),
        System.currentTimeMillis(),
        source = "auto-app",
        appPackage = app.packageName))
    store.pairedDevices = serialisePairedDevices(paired)
    store.lastPublishHash = ""
    store.lastStatus =
        "Intent Engine sync is on with " +
            "${app.displayName} on this device."
    store.lastAt = System.currentTimeMillis()
}

private fun freshNonce(): String =
    syncB64(ByteArray(24).also {
        SecureRandom().nextBytes(it) })

/** v157 provider-first identity exchange: call the
 *  sibling's "<package>.provider" (sync-hello /
 *  sync-prove). Returns null when the sibling does
 *  not answer the provider contract yet (older
 *  build: call returns null / no code), so the
 *  caller falls back to the bound service. A
 *  returned Bundle with a code is authoritative. */
private fun autoJoinViaProvider(ctx: Context,
                    store: BookSyncStore,
                    app: EcosystemApp): String? {
    val own = ensureSyncIdentity(store)
    val uri = Uri.parse(
        "content://${app.providerAuthority}")
    val nonceA = freshNonce()
    val hello = try {
        ctx.contentResolver.call(uri,
            SYNC_PROVIDER_HELLO, null, Bundle().apply {
                putString(SYNC_EXTRA_CLAIMED,
                    LAUNCHER_PACKAGE)
                putString(SYNC_EXTRA_PAIRING,
                    pairingCode(own))
                putString(SYNC_EXTRA_NONCE, nonceA)
            })
    } catch (e: Exception) { null } ?: return null
    if (!hello.containsKey(SYNC_EXTRA_CODE))
        return null
    if (hello.getInt(SYNC_EXTRA_CODE) != 1) {
        val reason =
            hello.getString(SYNC_EXTRA_REASON) ?: ""
        return rejected(store, app,
            "identity exchange refused" +
                if (reason.isNotBlank())
                    " ($reason)" else "", reason)
    }
    val peerIdentity = parsePairingCode(
        hello.getString(SYNC_EXTRA_PAIRING) ?: "")
        ?: return rejected(store, app,
            "unreadable identity")
    val proof = hello.getString(SYNC_EXTRA_PROOF) ?: ""
    val nonceB = hello.getString(SYNC_EXTRA_NONCE) ?: ""
    if (!verifyAutoJoinProof(peerIdentity, nonceA,
            LAUNCHER_PACKAGE, app.packageName, proof))
        return rejected(store, app,
            "identity proof did not verify")
    val prove = try {
        ctx.contentResolver.call(uri,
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
    } catch (e: Exception) { null }
    if (prove == null ||
            !prove.containsKey(SYNC_EXTRA_CODE) ||
            prove.getInt(SYNC_EXTRA_CODE) != 1) {
        val reason = prove?.getString(
            SYNC_EXTRA_REASON) ?: ""
        return rejected(store, app,
            "our identity proof was refused" +
                if (reason.isNotBlank())
                    " ($reason)" else "", reason)
    }
    recordAutoAppPeer(store, app, peerIdentity)
    return store.lastStatus
}

private fun autoJoinSiblingOnce(ctx: Context, store: BookSyncStore,
                    app: EcosystemApp): String {
    // v157: provider communicator first (immune to
    // package-visibility refusal), bound service
    // fallback for older siblings.
    try {
        autoJoinViaProvider(ctx, store, app)?.let {
            return it }
    } catch (e: Exception) { }
    return autoJoinViaService(ctx, store, app)
}

private fun autoJoinViaService(ctx: Context, store: BookSyncStore,
                    app: EcosystemApp): String {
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
    // v156 (browser v0.9.4 mirror): bind the
    // sibling service explicitly by class so
    // resolution can never land elsewhere;
    // action+package fallback.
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
    if (!bound || !latch.await(5, TimeUnit.SECONDS) ||
            binder == null) {
        try { ctx.unbindService(conn) }
        catch (e: Exception) { }
        return "${app.displayName} is on this device; " +
            "Intent Engine sync will connect by itself " +
            "when it is ready."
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
            val helloCode = if (helloOk)
                reply.readInt() else 0
            if (!helloOk || helloCode != 1) {
                val reason = try {
                    if (reply.dataAvail() > 0)
                        reply.readString() ?: ""
                    else ""
                } catch (e: Exception) { "" }
                return rejected(store, app,
                    "identity exchange refused" +
                        if (reason.isNotBlank())
                            " ($reason)" else "",
                    reason)
            }
            peerIdentity = parsePairingCode(
                reply.readString() ?: "")
                ?: return rejected(store, app,
                    "unreadable identity")
            val proof = reply.readString() ?: ""
            nonceB = reply.readString() ?: ""
            if (!verifyAutoJoinProof(peerIdentity, nonceA,
                    LAUNCHER_PACKAGE, app.packageName,
                    proof))
                return rejected(store, app,
                    "identity proof did not verify")
        } finally { data.recycle(); reply.recycle() }
        val data2 = Parcel.obtain()
        val reply2 = Parcel.obtain()
        try {
            data2.writeString(LAUNCHER_PACKAGE)
            data2.writeString(syncB64(keystoreSign(
                autoJoinChallengeBytes(nonceB,
                    app.packageName, LAUNCHER_PACKAGE))))
            // v157: echo server nonce so concurrent
            // HELLOs from this app cannot clobber
            // each other's pending challenge. Older
            // servers ignore the extra parcel field.
            data2.writeString(nonceB)
            val proveOk = binder!!.transact(
                TX_PROVE, data2, reply2, 0)
            val proveCode = if (proveOk)
                reply2.readInt() else 0
            if (!proveOk || proveCode != 1) {
                val reason = try {
                    if (reply2.dataAvail() > 0)
                        reply2.readString() ?: ""
                    else ""
                } catch (e: Exception) { "" }
                return rejected(store, app,
                    "our identity proof was refused" +
                        if (reason.isNotBlank())
                            " ($reason)" else "",
                    reason)
            }
        } finally { data2.recycle(); reply2.recycle() }
        recordAutoAppPeer(store, app, peerIdentity)
        return store.lastStatus
    } catch (e: Exception) {
        return "${app.displayName} is on this device; " +
            "Intent Engine sync will connect by itself " +
            "when it is ready."
    } finally {
        try { ctx.unbindService(conn) }
        catch (e: Exception) { }
    }
}

private fun rejected(store: BookSyncStore,
                     app: EcosystemApp,
                     why: String,
                     reason: String = ""): String {
    // Advanced log only. The app already passed the
    // pinned-certificate check, so it is genuine;
    // a transient challenge failure must never read
    // as a scary verification warning (v155).
    logSyncAppReject(store,
        "${app.packageName} ($why)")
    return syncRefusalLabel(app.displayName, reason)
}

/** v155: one retry for a verified sibling. Two
 *  joins racing (app start kick + opening Sync
 *  settings) used to overwrite the single pending
 *  challenge on the other side, so the first
 *  proof failed and Barney saw "could not be
 *  verified" for the genuine browser. */
fun autoJoinSibling(ctx: Context, store: BookSyncStore,
                    app: EcosystemApp): String {
    val first = autoJoinSiblingOnce(ctx, store, app)
    if (autoAppPeers(store).any {
            it.appPackage == app.packageName })
        return first
    Thread.sleep(400)
    return autoJoinSiblingOnce(ctx, store, app)
}

/** Discover + auto-join verified siblings, then
 *  publish. No prompt, no UI. Background thread. */
private val syncJoinLock = Any()

fun joinSameDeviceApps(ctx: Context,
                       store: BookSyncStore,
                       force: Boolean = false): String =
    synchronized(syncJoinLock) {
        joinSameDeviceAppsLocked(ctx, store, force) }

private fun joinSameDeviceAppsLocked(ctx: Context,
                       store: BookSyncStore,
                       force: Boolean = false): String {
    if (!store.syncEnabled || !store.autoEnabled)
        return intentSyncStatusLabel(store.syncEnabled,
            store.autoEnabled, emptyList())
    val siblings = discoverVerifiedSiblings(ctx, store)
    val joined = autoAppPeers(store).map { it.appPackage }
    var status = intentSyncStatusLabel(true, true,
        siblings.map { it.displayName })
    for (app in siblings)
        if (app.syncService &&
                app.packageName !in joined) {
            // v156 backoff: no spam retries when the
            // other app keeps refusing the handshake.
            // Explicit Sync now (force) always tries.
            val (failures, lastAt) =
                joinBackoffState(store, app.packageName)
            if (!force && joinBackoffActive(failures,
                    lastAt, System.currentTimeMillis()))
                continue
            status = autoJoinSibling(ctx, store, app)
            recordJoinOutcome(store, app.packageName,
                autoAppPeers(store).any {
                    it.appPackage == app.packageName })
        }
    // A stale warning from an older build must not
    // outlive a verified/joined sibling.
    if (siblings.isNotEmpty() &&
            status.contains("could not be verified"))
        status = intentSyncStatusLabel(true, true,
            siblings.map { it.displayName })
    store.lastStatus = status
    store.lastAt = System.currentTimeMillis()
    publishSyncToBrowser(ctx, store)
    return status
}

/** Server half, shared by the bound service and
 *  the v157 provider communicator. Caller identity
 *  is system-supplied (Binder UID packages, or
 *  ContentProvider.getCallingPackage()) and must
 *  match the claimed package, whose installed
 *  signing certificate must match the pin (any
 *  presented cert). Pending challenges are keyed
 *  by claimed|nonce (v157) so concurrent HELLOs
 *  from the same genuine sibling never clobber
 *  each other — that race refused the genuine
 *  browser/launcher repeatedly. */
object SyncServerCore {
    private data class Pending(val nonce: String,
        val identity: SyncIdentity,
        val app: EcosystemApp)
    private val pending =
        java.util.concurrent.ConcurrentHashMap<
            String, Pending>()
    private val latestByPackage =
        java.util.concurrent.ConcurrentHashMap<
            String, String>()

    data class HelloResult(val code: Int,
        val reason: String = "",
        val pairing: String = "",
        val proof: String = "",
        val nonce: String = "")

    private fun verifiedCaller(ctx: Context,
            claimed: String,
            callerPackages: Collection<String>?):
            EcosystemApp? {
        // System-supplied caller must be the claimed
        // package. Null/empty means Android would not
        // name the caller (package-visibility
        // filtering on getPackagesForUid) — refuse
        // here; the provider path always names it.
        if (callerPackages.isNullOrEmpty() ||
                claimed !in callerPackages) return null
        val certs = installedCertsSha256(ctx, claimed)
        if (certs.isEmpty()) return null
        return verifyEcosystemAppAny(claimed, certs)
    }

    fun hello(ctx: Context, claimed: String,
              pairing: String, nonceA: String,
              callerPackages: Collection<String>?):
            HelloResult {
        val store = BookSyncStore(ctx)
        if (!store.syncEnabled || !store.autoEnabled)
            return HelloResult(0, "paused")
        val app = verifiedCaller(ctx, claimed,
            callerPackages)
        if (app == null) {
            logSyncAppReject(store,
                "$claimed (not a verified Boo(k) app)")
            return HelloResult(0, "unverified")
        }
        val identity = parsePairingCode(pairing)
            ?: return HelloResult(0, "bad-identity")
        if (nonceA.isBlank())
            return HelloResult(0, "bad-identity")
        val own = ensureSyncIdentity(store)
        val nonceB = freshNonce()
        val key = syncPendingKey(claimed, nonceB)
        pending[key] = Pending(nonceB, identity, app)
        latestByPackage[claimed] = key
        return HelloResult(1, "",
            pairingCode(own),
            syncB64(keystoreSign(
                autoJoinChallengeBytes(nonceA,
                    claimed, LAUNCHER_PACKAGE))),
            nonceB)
    }

    /** Returns (code, reason). [nonceEcho] is the
     *  server nonce from HELLO; blank = older client,
     *  fall back to that package's latest slot. */
    fun prove(ctx: Context, claimed: String,
              proof: String, nonceEcho: String,
              callerPackages: Collection<String>?):
            Pair<Int, String> {
        val store = BookSyncStore(ctx)
        if (!store.syncEnabled || !store.autoEnabled)
            return 0 to "paused"
        val key = if (nonceEcho.isNotBlank())
            syncPendingKey(claimed, nonceEcho)
        else latestByPackage[claimed] ?: ""
        val pend = if (key.isBlank()) null
            else pending.remove(key)
        val ok = pend != null &&
            verifiedCaller(ctx, claimed,
                callerPackages) != null &&
            verifyAutoJoinProof(pend.identity,
                pend.nonce, LAUNCHER_PACKAGE,
                claimed, proof)
        if (ok) recordAutoAppPeer(
            store, pend!!.app, pend.identity)
        else logSyncAppReject(store,
            "$claimed (identity proof failed)")
        return if (ok) 1 to "" else 0 to "proof-failed"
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
            return when (code) {
                TX_HELLO -> {
                    val claimed = data.readString() ?: ""
                    val pairing = data.readString() ?: ""
                    val nonceA = data.readString() ?: ""
                    val r = SyncServerCore.hello(
                        this@SyncAppService, claimed,
                        pairing, nonceA, callerPackages())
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
                    } catch (e: Exception) { "" }
                    val (c, reason) =
                        SyncServerCore.prove(
                            this@SyncAppService, claimed,
                            proof, nonceEcho,
                            callerPackages())
                    reply?.writeInt(c)
                    if (c != 1) reply?.writeString(reason)
                    true
                }
                else -> super.onTransact(code, data,
                    reply, flags)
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
            "intent-sync-status" -> {
                // Presence only for a verified sibling
                // (or ourselves); everyone else null.
                val app = caller?.let {
                    verifyEcosystemAppAny(it,
                        installedCertsSha256(ctx, it)) }
                if (caller != LAUNCHER_PACKAGE &&
                        app == null) null
                else Bundle().apply {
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
                        "wipe-epoch,support-tip")
                }
            }
            SYNC_PROVIDER_HELLO -> {
                val r = SyncServerCore.hello(ctx,
                    extras?.getString(
                        SYNC_EXTRA_CLAIMED) ?: "",
                    extras?.getString(
                        SYNC_EXTRA_PAIRING) ?: "",
                    extras?.getString(
                        SYNC_EXTRA_NONCE) ?: "",
                    listOfNotNull(caller))
                Bundle().apply {
                    putInt(SYNC_EXTRA_CODE, r.code)
                    putString(SYNC_EXTRA_REASON, r.reason)
                    putString(SYNC_EXTRA_PAIRING, r.pairing)
                    putString(SYNC_EXTRA_PROOF, r.proof)
                    putString(SYNC_EXTRA_NONCE, r.nonce)
                }
            }
            SYNC_PROVIDER_PROVE -> {
                val (c, reason) = SyncServerCore.prove(
                    ctx,
                    extras?.getString(
                        SYNC_EXTRA_CLAIMED) ?: "",
                    extras?.getString(
                        SYNC_EXTRA_PROOF) ?: "",
                    extras?.getString(
                        SYNC_EXTRA_NONCE) ?: "",
                    listOfNotNull(caller))
                Bundle().apply {
                    putInt(SYNC_EXTRA_CODE, c)
                    putString(SYNC_EXTRA_REASON, reason)
                }
            }
            else -> null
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
    val records = filterSyncRecords(
        launcherSuggestionRecords(ctx))
    val hash = syncSha256Hex(serialiseSyncRecords(records)
        .toByteArray(Charsets.UTF_8))
    if (hash == store.lastPublishHash) return null
    val own = ensureSyncIdentity(store)
    // Signed log: one update per record, chained
    // to our persisted head (seq + prevHash).
    var seq = store.logSeq + 1
    var prev = store.logHead
    val updates = records.map { record ->
        createSyncUpdate(own, { keystoreSign(it) },
            seq++, prev, record.updatedAt, record)
            .also { prev = it.hash }
    }
    val log = SyncLog(updates)
    store.logSeq = seq - 1
    store.logHead = prev
    val text = encryptSyncPayload(
        serialiseSyncPayload(updates, log.haveVector()),
        listOf(SyncCategory.LAUNCHER_SUGGESTIONS.id),
        own, sign = { keystoreSign(it) },
        deviceRecipients = peers.map { it.identity },
        recoveryKeyNormalised = null,
        createdAt = System.currentTimeMillis())
    if (text.length > 400_000) return null
    // v157: every auto-recognised peer (browser +
    // Intent Vault), not browser only. The package
    // is encrypted to exactly those peers' keys.
    for (peer in peers) {
        if (peer.appPackage.isBlank()) continue
        ctx.sendBroadcast(Intent(SYNC_APP_ACTION)
            .setPackage(peer.appPackage)
            .putExtra("bookSyncPackage", text)
            .putExtra("bookSyncAutomatic", true))
    }
    store.lastPublishHash = hash
    store.lastAt = System.currentTimeMillis()
    store.lastStatus =
        "Synced with Boo(k) Browser on this device " +
            "just now."
    return store.lastStatus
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
    val paused = !store.syncEnabled ||
        !store.autoEnabled ||
        !store.receiveBrowsingSuggestions
    val own = ensureSyncIdentity(store)
    return when (val opened = decryptSyncPackage(pkg,
            own.fingerprint, { keystoreAgree(it) },
            null)) {
        is SyncOpenResult.Ok -> {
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
                // BOOKLOG payloads carry records
                // inside signed updates (records list
                // is empty by protocol); verify each
                // update before applying its record.
                val incoming = opened.records +
                    opened.updates
                        .filter { it.verify() }
                        .map { it.record }
                // v156 epoch first: a wipe applies
                // BEFORE any old data in the same
                // package, and the stale guard then
                // rejects pre-wipe records outright.
                val epochs = incoming
                    .mapNotNull { parseWipeEpoch(it) }
                for (epoch in epochs) {
                    recordWipeEpoch(store, epoch)
                    applyWipeLocally(ctx, store, epoch)
                }
                if (epochs.isNotEmpty())
                    store.wipeStatus =
                        "Wipe applied on this phone " +
                            "in Boo(k) Launcher."
                val guard = storedWipeEpochs(store)
                if (!paused)
                    applyBrowserSuggestions(store,
                        incoming.filter {
                            !wipeRejectsRecord(it,
                                guard) })
                store.lastAt = System.currentTimeMillis()
                store.lastStatus = if (epochs.isNotEmpty())
                    store.wipeStatus
                else if (paused)
                    "Intent Engine sync is paused."
                else "Synced with " +
                    "${sender.identity.deviceName} " +
                    "on this device just now."
                refreshBrowsingForNow(ctx, store)
                // Answer with our suggestions so both
                // sides converge in one exchange
                // (publish honours its own toggles).
                if (!paused)
                    publishSyncToBrowser(ctx, store)
                store.lastStatus
            }
        }
        is SyncOpenResult.Failed -> {
            store.lastStatus =
                "A same-device sync package couldn't " +
                    "be opened (${opened.plainReason}). " +
                    "Nothing imported."
            store.lastAt = System.currentTimeMillis()
            store.lastStatus
        }
    }
}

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
    // never applied here.
    val foreign = clean.filter {
        isForeignSyncCategory(it.category) }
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

fun browsingSuggestions(store: BookSyncStore):
        List<BrowsingSuggestion> {
    val now = System.currentTimeMillis()
    val suppressed = store.suppressedHosts +
        store.notNowHosts.filterValues { it > now }.keys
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
    BrowsingForNowState.tick++
}

fun browsingFeedback(ctx: Context, host: String,
                     dontSuggest: Boolean) {
    val store = BookSyncStore(ctx)
    if (dontSuggest)
        store.suppressedHosts =
            store.suppressedHosts + host
    else store.notNowHosts = store.notNowHosts +
        (host to System.currentTimeMillis() +
            7L * 24 * 3600_000L)
    refreshBrowsingForNow(ctx, store)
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
        val pkg = intent.getStringExtra("bookSyncPackage")
        if (pkg.isNullOrBlank() ||
                !pkg.startsWith("BOOKSYNC/")) return
        val pending = goAsync()
        Thread {
            try {
                consumeSyncFromApp(ctx,
                    BookSyncStore(ctx), pkg)
            } catch (e: Exception) {
                // Never crash the launcher for sync.
            } finally { pending.finish() }
        }.start()
    }
}

/** Kick same-device sync: discover, auto-join,
 *  publish, refresh For now. Background, no UI. */
fun kickSameDeviceSync(ctx: Context) {
    Thread {
        try {
            val store = BookSyncStore(ctx)
            joinSameDeviceApps(ctx, store)
            refreshBrowsingForNow(ctx, store)
        } catch (e: Exception) {
            // Sync must never break the launcher.
        }
    }.start()
}
