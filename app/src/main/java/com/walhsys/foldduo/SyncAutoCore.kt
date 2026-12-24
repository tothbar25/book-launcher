package com.walhsys.foldduo

import java.security.Signature

/**
 * Same-device auto-recognition (v0.5.2, Barney 14:51:
 * "I don't see why it needs pairing with the launcher or
 * other apps on the same device, why can't it be
 * recognised automatically and sync").
 *
 * Boo(k) apps on the SAME device never pair by code/QR.
 * Each ecosystem app is pinned here by package name AND
 * signing-certificate SHA-256. Discovery checks the
 * installed app's real certificate (PackageManager);
 * identity keys are then exchanged over a bound service
 * whose calling UID Android itself authenticates, with a
 * signed challenge each way. An impostor (wrong package,
 * wrong certificate, wrong key) is rejected silently and
 * noted in advanced settings. Cross-device pairing is
 * unchanged (QR/code + check-words).
 *
 * Pure logic only — Android discovery/binding lives in
 * SyncAuto.kt. Pinned in sync-protocol.md for every
 * ecosystem app; rotating a signing key means updating
 * this registry in every app first.
 */

data class EcosystemApp(
    val packageName: String,
    val displayName: String,
    /** Signing certificate SHA-256, lower-case hex. */
    val certSha256: String,
    /** True when the app hosts the SYNC_SERVICE bound
     *  service for identity exchange. v157: all three
     *  Boo(k) apps (launcher, browser, Intent Vault)
     *  host it — the Vault joined the registry as a
     *  full sync peer, not ping-only. */
    val syncService: Boolean = true,
    /** v157 coordinated communicator: every Boo(k)
     *  app also answers identity exchange on its
     *  ContentProvider authority "<package>.provider"
     *  via call("sync-hello"/"sync-prove"/"ping").
     *  getCallingPackage() is system-supplied, so
     *  this path cannot be refused by Android 11+
     *  package-visibility filtering the way
     *  getPackagesForUid()/getPackageInfo() can when
     *  a sibling lacks <queries> for us. */
    val providerAuthority: String =
        packageName + ".provider"
)

const val BROWSER_PACKAGE = "com.walhsys.bookbrowser"
const val LOCKER_PACKAGE = "com.walhsys.intentlocker"

/** Every Boo(k) ecosystem app recognised automatically
 *  on the same device. Certificates verified against
 *  shipped APKs 23 Dec 2026 (launcher v152, browser
 *  v0.5.1). New ecosystem apps join by adding a row
 *  here and in sync-protocol.md — never by user pairing. */
val ECOSYSTEM_APPS: List<EcosystemApp> = listOf(
    EcosystemApp(
        "com.walhsys.foldduo", "Boo(k) Launcher",
        "b0421d8782db3a18c90b2b90ed657c576c070662a61ce" +
            "9ed6bd0f718adf25abc"),
    EcosystemApp(
        BROWSER_PACKAGE, "Boo(k) Browser",
        "2136e57dae239644028ab98ead402345c800ce536998" +
            "84b8b06d3a218a6deb70"),
    // Intent Vault (locker), cert verified against
    // shipped intent-locker-v010.apk 23 Dec 2026.
    // v157: syncService = true (full peer).
    EcosystemApp(
        LOCKER_PACKAGE, "Boo(k) Intent Locker",
        "983702908e7ac0d248ee0d1e199b938b4022a6644e81b" +
            "903a14a8f934946bccc", syncService = true)
)

fun normaliseCertSha256(raw: String): String =
    raw.lowercase().filter { it in '0'..'9' || it in 'a'..'f' }

/** The ecosystem app for [packageName] only when its
 *  installed signing certificate matches the pin
 *  exactly. Anything else is an impostor: null. */
fun verifyEcosystemApp(packageName: String,
                       certSha256: String): EcosystemApp? =
    verifyEcosystemAppAny(packageName, listOf(certSha256))

/** v155: genuine installs may present several
 *  certificates (multiple signers, signing-key
 *  rotation history, Play re-signing lineage).
 *  The pin matches if ANY presented certificate
 *  matches exactly; an impostor matches none. */
fun verifyEcosystemAppAny(packageName: String,
                          certsSha256: List<String>):
        EcosystemApp? {
    val app = ECOSYSTEM_APPS.firstOrNull {
        it.packageName == packageName } ?: return null
    return if (certsSha256.any {
            normaliseCertSha256(it) == app.certSha256 })
        app else null
}

/** Calm status for a verified sibling whose identity
 *  exchange has not completed yet. Never a warning:
 *  the certificate already proved it is genuine. */
fun syncConnectingLabel(displayName: String): String =
    "$displayName is recognised on this device; " +
        "Intent Engine sync will connect by itself " +
        "when it is ready."

/** Sibling apps (everyone except ourselves). */
fun ecosystemSiblings(ownPackage: String): List<EcosystemApp> =
    ECOSYSTEM_APPS.filter { it.packageName != ownPackage }

/** Bytes both sides sign to prove they hold the private
 *  key behind the identity they presented, bound to the
 *  challenger's fresh nonce and both package names so a
 *  proof can never be replayed to another app. */
fun autoJoinChallengeBytes(nonceB64: String,
                           challengerPackage: String,
                           proverPackage: String): ByteArray =
    ("BOOKAUTO1|$nonceB64|$challengerPackage|" +
        proverPackage).toByteArray(Charsets.UTF_8)

fun verifyAutoJoinProof(identity: SyncIdentity,
                        nonceB64: String,
                        challengerPackage: String,
                        proverPackage: String,
                        signatureB64: String): Boolean = try {
    val v = Signature.getInstance("SHA256withECDSA")
    v.initVerify(ecPublicKey(syncUnb64(identity.signPublicKeyB64)))
    v.update(autoJoinChallengeBytes(
        nonceB64, challengerPackage, proverPackage))
    v.verify(syncUnb64(signatureB64))
} catch (e: Exception) { false }

enum class AutoJoinDecision {
    /** Verified sibling present: join now, no prompt. */
    JOIN_INSTANTLY,
    /** Already auto-joined with a verified sibling. */
    ALREADY_ON,
    /** No sibling: first-use choice (QR/import/fresh). */
    PROMPT_FIRST_USE,
    /** User paused same-device sync or sync is off. */
    OFF
}

/** First-use rule (HQ 14:17 + Barney 14:51): another
 *  Boo(k) app active on this device means no prompt at
 *  all — join instantly. Only a device with no sibling
 *  app gets the sync-from-device / import / start-fresh
 *  choice. */
fun autoJoinDecision(syncEnabled: Boolean,
                     autoEnabled: Boolean,
                     verifiedSiblings: Int,
                     alreadyJoined: Boolean): AutoJoinDecision =
    when {
        !syncEnabled || !autoEnabled -> AutoJoinDecision.OFF
        alreadyJoined -> AutoJoinDecision.ALREADY_ON
        verifiedSiblings > 0 -> AutoJoinDecision.JOIN_INSTANTLY
        else -> AutoJoinDecision.PROMPT_FIRST_USE
    }

/** Plain status line for the Sync menu. */
fun intentSyncStatusLabel(syncEnabled: Boolean,
                          autoEnabled: Boolean,
                          siblingNames: List<String>): String =
    when {
        !syncEnabled ->
            "Intent Engine sync is off (sync is paused)."
        !autoEnabled ->
            "Intent Engine sync with apps on this device " +
                "is paused."
        siblingNames.isEmpty() ->
            "Intent Engine sync is on. No other Boo(k) " +
                "app found on this device yet — it will " +
                "connect by itself when one is installed."
        else ->
            "Intent Engine sync is on with " +
                siblingNames.joinToString(", ") +
                " on this device. No pairing needed — " +
                "recognised automatically."
    }

/** v156 reject-log dedupe (browser mirror): same
 *  note replaces its old line with a fresh
 *  timestamp, never spams copies. Pure. */
fun dedupeRejectLog(existing: String, note: String,
                    timeLabel: String): String {
    val kept = existing.lines().filter {
        it.isNotBlank() && !it.endsWith(note) }
    return (listOf("$timeLabel — $note") + kept)
        .take(12).joinToString("\n")
}

/** v156 join backoff: a sibling whose identity
 *  exchange keeps failing is retried with growing
 *  gaps (1m, 5m, 15m, 1h cap) instead of on every
 *  app start / settings open — no spam retries
 *  against the other app. Pure. */
fun joinBackoffMs(failures: Int): Long = when {
    failures <= 0 -> 0L
    failures == 1 -> 60_000L
    failures == 2 -> 300_000L
    failures == 3 -> 900_000L
    else -> 3_600_000L
}

fun joinBackoffActive(failures: Int, lastAttemptAt: Long,
                      now: Long): Boolean =
    failures > 0 && lastAttemptAt > 0 &&
        now - lastAttemptAt < joinBackoffMs(failures)

/** v156 refusal reason codes (protocol amendment
 *  23 Dec, browser v0.9.4 mirror): server reply 0
 *  may append paused/unverified/bad-identity/
 *  proof-failed. Plain status for a cert-verified
 *  sibling — never rejected/ignored wording. */
fun syncRefusalLabel(displayName: String,
                     reason: String): String =
    when (reason) {
    "paused" -> "$displayName is recognised on " +
        "this device; sync is paused in " +
        "$displayName, so they will connect by " +
        "itself when it is switched back on there."
    "unverified" -> "$displayName is recognised " +
        "on this device but could not verify this " +
        "app yet; they will keep trying by " +
        "themselves. Updating both Boo(k) apps " +
        "usually fixes this."
    else -> syncConnectingLabel(displayName)
}

/** v157 communicator contract (all Boo(k) apps):
 *  provider call methods + extra keys. Pure
 *  constants so tests pin the shared contract. */
const val SYNC_PROVIDER_HELLO = "sync-hello"
const val SYNC_PROVIDER_PROVE = "sync-prove"
const val SYNC_PROVIDER_PING = "ping"
const val SYNC_EXTRA_CLAIMED = "claimedPackage"
const val SYNC_EXTRA_PAIRING = "pairingCode"
const val SYNC_EXTRA_NONCE = "nonce"
const val SYNC_EXTRA_PROOF = "proof"
const val SYNC_EXTRA_CODE = "code"
const val SYNC_EXTRA_REASON = "reason"

/** v157 pending-challenge key: per claimed package
 *  AND per server nonce. The old per-package single
 *  slot meant two concurrent HELLOs from the same
 *  genuine sibling (app-start kick + Sync settings,
 *  or both apps joining each other at once) clobbered
 *  each other: the first PROVE was checked against
 *  the second nonce (proof-failed) and removing the
 *  slot killed the second challenge too — the
 *  genuine sibling was refused repeatedly. PROVE now
 *  echoes the server nonce; older clients that send
 *  no nonce fall back to the latest slot. Pure. */
fun syncPendingKey(claimed: String, nonce: String):
        String = "$claimed|$nonce"
