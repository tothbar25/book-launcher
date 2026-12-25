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
        LOCKER_PACKAGE, "Boo(k) Intent Vault",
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
        "Intent Network will connect by itself " +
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

/** Signed ACK closing the mutual exchange (one-truth
 *  contract, all apps): after PROVE verifies, the
 *  server signs these bytes with its identity key
 *  and returns them in the PROVE reply (proof extra
 *  / trailing parcel string, pairing identity
 *  alongside). The initiator records joined +
 *  lastVerifiedAt only after verifying this ACK
 *  against the identity from HELLO. A bare code 1
 *  from an older sibling is still accepted (its
 *  server recorded us before replying), but a
 *  present ACK that does not verify is
 *  proof-failed, never live. Domain-separated from
 *  the challenge bytes so an ACK can never be
 *  replayed as a proof. Pure. */
fun autoJoinAckBytes(nonceB64: String,
                     serverPackage: String,
                     initiatorPackage: String):
        ByteArray =
    ("BOOKAUTO1-ACK|$nonceB64|$serverPackage|" +
        initiatorPackage).toByteArray(Charsets.UTF_8)

fun verifyAutoJoinAck(identity: SyncIdentity,
                      nonceB64: String,
                      serverPackage: String,
                      initiatorPackage: String,
                      signatureB64: String): Boolean {
    if (signatureB64.isBlank()) return false
    return try {
        val v = Signature.getInstance("SHA256withECDSA")
        v.initVerify(ecPublicKey(
            syncUnb64(identity.signPublicKeyB64)))
        v.update(autoJoinAckBytes(nonceB64,
            serverPackage, initiatorPackage))
        v.verify(syncUnb64(signatureB64))
    } catch (e: Exception) { false }
}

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

/** v195 (blueprint 4.1): the ONE status vocabulary
 *  headline for the Intent Network page — Connected ·
 *  live / Connecting… / Couldn't verify / Paused /
 *  No devices yet. Pure: derived only from the master
 *  switches and the per-sibling link outcomes; the
 *  plain reason line (intentSyncStatusLabel or the
 *  per-app refusal label) renders underneath it. */
fun intentNetworkHeadline(syncOn: Boolean,
                          autoOn: Boolean,
                          installedSiblings: Int,
                          anyCouldntVerify: Boolean,
                          anyConnecting: Boolean): String =
    when {
        !syncOn || !autoOn -> "Paused"
        installedSiblings == 0 -> "No devices yet"
        anyCouldntVerify -> "Couldn't verify"
        anyConnecting -> "Connecting…"
        else -> "Connected · live"
    }

/** Plain status line for the Sync menu. */
fun intentSyncStatusLabel(syncEnabled: Boolean,
                          autoEnabled: Boolean,
                          siblingNames: List<String>): String =
    when {
        !syncEnabled ->
            "Intent Network is off (sync is paused)."
        !autoEnabled ->
            "Intent Network with apps on this device " +
                "is paused."
        siblingNames.isEmpty() ->
            "Intent Network is on. No other Boo(k) " +
                "app found on this device yet — it will " +
                "connect by itself when one is installed."
        else ->
            "Intent Network is on with " +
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

/** Handshake reason codes — one set, all apps
 *  (one-truth contract): proof-failed /
 *  cert-mismatch / paused / timeout / no-answer.
 *  Legacy wire reasons map onto it: "unverified" =
 *  pinned certificate did not match,
 *  "bad-identity" = identity could not be proven.
 *  Unknown/blank reads as the caller's fallback
 *  (what actually happened on this side). Pure. */
const val SYNC_REASON_PROOF_FAILED = "proof-failed"
const val SYNC_REASON_CERT_MISMATCH = "cert-mismatch"
const val SYNC_REASON_PAUSED = "paused"
const val SYNC_REASON_TIMEOUT = "timeout"
const val SYNC_REASON_NO_ANSWER = "no-answer"

fun normaliseSyncReason(raw: String,
                        fallback: String): String =
    when (raw.trim().lowercase()) {
        SYNC_REASON_PROOF_FAILED,
        SYNC_REASON_CERT_MISMATCH,
        SYNC_REASON_PAUSED,
        SYNC_REASON_TIMEOUT,
        SYNC_REASON_NO_ANSWER -> raw.trim().lowercase()
        "unverified" -> SYNC_REASON_CERT_MISMATCH
        "bad-identity" -> SYNC_REASON_PROOF_FAILED
        else -> fallback.ifBlank {
            SYNC_REASON_NO_ANSWER }
    }

/** Plain words for a reason code, code kept visible
 *  so it can be quoted exactly. Pure. */
fun syncReasonPlain(reason: String): String =
    when (normaliseSyncReason(reason,
            SYNC_REASON_NO_ANSWER)) {
        SYNC_REASON_PROOF_FAILED ->
            "identity proof didn't verify " +
                "(proof-failed)"
        SYNC_REASON_CERT_MISMATCH ->
            "signing certificate doesn't match the " +
                "pinned Boo(k) certificate " +
                "(cert-mismatch)"
        SYNC_REASON_PAUSED ->
            "sync is paused in that app (paused)"
        SYNC_REASON_TIMEOUT ->
            "the check timed out (timeout)"
        else -> "that app didn't answer (no-answer)"
    }

/** Plain status for a refused handshake. Paused in
 *  the sibling is calm; every other fresh refusal
 *  is Couldn't verify with the plain reason code. */
fun syncRefusalLabel(displayName: String,
                     reason: String): String =
    when (normaliseSyncReason(reason,
            SYNC_REASON_NO_ANSWER)) {
    SYNC_REASON_PAUSED ->
        "$displayName is recognised on this " +
            "device; sync is paused in " +
            "$displayName, so they will connect by " +
            "itself when it is switched back on " +
            "there. (paused)"
    else -> "Couldn't verify $displayName: " +
        syncReasonPlain(reason) + ". They will " +
        "keep trying by themselves; updating " +
        "both Boo(k) apps usually fixes this."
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

/** Take a pending challenge (one-truth contract,
 *  Vault v0.4.4): a non-blank echoed nonce takes
 *  the EXACT claimed|nonce slot — an unknown echo
 *  returns null and touches nothing (never consume
 *  another HELLO's pending; the caller answers
 *  timeout). That latest-pending fallback for an
 *  unknown echo cascaded proof-failed across
 *  racing HELLOs (rejected foldduo). Only a blank
 *  echo (older binder client that sends no nonce)
 *  falls back to that package's latest slot; the
 *  proof still must verify against it. Values are
 *  (createdAt, pending). Pure. */
fun <T> takePendingChallenge(
        pending: MutableMap<String, Pair<Long, T>>,
        claimed: String, nonceEcho: String): T? {
    if (nonceEcho.isNotBlank())
        return pending.remove(
            syncPendingKey(claimed, nonceEcho))?.second
    val best = pending.entries
        .filter { it.key.startsWith("$claimed|") }
        .maxByOrNull { it.value.first } ?: return null
    return pending.remove(best.key)?.second
}

/** ONE-TRUTH communicator status (v160, same
 *  contract in all three apps; Barney screenshots
 *  24 Dec: Browser live / Launcher couldn't verify
 *  / Vault connecting for the same reality).
 *  Connected · live ONLY after a mutual verified
 *  exchange completed: HELLO -> challenge -> PROVE
 *  verified -> signed ACK verified by the
 *  initiator; both sides record joined +
 *  lastVerifiedAt. A ping answered, a recognised
 *  certificate, or a stale join record alone is
 *  NEVER live. Couldn't verify only after a fresh
 *  probe failure (or a certificate mismatch
 *  checked just now), with the plain reason code;
 *  stale failures expire, and reset on success and
 *  on app update. Opening the Sync screen runs a
 *  fresh foreground probe to both siblings
 *  (bypassing join backoff) and the status updates
 *  in place. Pure derivation, Vault mirror. */
enum class SiblingLinkStatus {
    CONNECTED_LIVE, CONNECTING, COULDNT_VERIFY,
    PAUSED, NOT_INSTALLED
}

/** Persisted per-sibling probe outcomes. */
const val SIBLING_PROBE_NONE = ""
const val SIBLING_PROBE_PROBING = "probing"
const val SIBLING_PROBE_LIVE = "live"
const val SIBLING_PROBE_FAILED = "failed"

/** A failure only drives Couldn't verify while
 *  fresh and no older than the last verified
 *  exchange. */
const val SIBLING_FAILURE_FRESH_MS = 15 * 60_000L

fun siblingFailureFresh(probeAt: Long,
                        lastVerifiedAt: Long,
                        now: Long): Boolean =
    probeAt > 0 && probeAt >= lastVerifiedAt &&
        now - probeAt < SIBLING_FAILURE_FRESH_MS

/** The one derivation. Joined alone (legacy record
 *  with no lastVerifiedAt) is Connecting, not live:
 *  the foreground probe re-verifies and stamps it.
 *  Legacy outcomes map in: "couldnt-verify" =
 *  failed, "paused-there" = failed/paused,
 *  "connecting" = probing. Join backoff/failure
 *  counts never drive this status. Pure. */
fun siblingLinkStatus(
        installed: Boolean,
        certVerified: Boolean,
        joined: Boolean,
        syncOn: Boolean,
        lastVerifiedAt: Long,
        probeOutcome: String,
        probeReason: String,
        probeAt: Long,
        now: Long): SiblingLinkStatus {
    if (!installed)
        return SiblingLinkStatus.NOT_INSTALLED
    if (!syncOn) return SiblingLinkStatus.PAUSED
    if (!certVerified)
        return SiblingLinkStatus.COULDNT_VERIFY
    val verified = joined && lastVerifiedAt > 0
    val outcome = when (probeOutcome) {
        "couldnt-verify" -> SIBLING_PROBE_FAILED
        "paused-there" -> SIBLING_PROBE_FAILED
        "connecting" -> SIBLING_PROBE_PROBING
        else -> probeOutcome
    }
    val reason = if (probeOutcome == "paused-there")
        SYNC_REASON_PAUSED else probeReason
    if (outcome == SIBLING_PROBE_LIVE && verified)
        return SiblingLinkStatus.CONNECTED_LIVE
    if (outcome == SIBLING_PROBE_FAILED &&
            siblingFailureFresh(probeAt,
                lastVerifiedAt, now))
        return if (normaliseSyncReason(reason,
                SYNC_REASON_NO_ANSWER) ==
                SYNC_REASON_PAUSED)
            SiblingLinkStatus.PAUSED
        else SiblingLinkStatus.COULDNT_VERIFY
    if (verified)
        return SiblingLinkStatus.CONNECTED_LIVE
    return SiblingLinkStatus.CONNECTING
}

/** Short status label shown after the app name. */
fun siblingLinkLabel(status: SiblingLinkStatus):
        String = when (status) {
    SiblingLinkStatus.CONNECTED_LIVE ->
        "Connected \u00b7 live"
    SiblingLinkStatus.CONNECTING -> "Connecting\u2026"
    SiblingLinkStatus.COULDNT_VERIFY ->
        "Couldn't verify"
    SiblingLinkStatus.PAUSED -> "Paused"
    SiblingLinkStatus.NOT_INSTALLED ->
        "not installed on this device"
}

/** Headline over per-sibling states (one-truth
 *  contract): Connected · live only when EVERY
 *  installed sibling is live; any Couldn't verify
 *  makes the headline Couldn't verify; Paused
 *  when sync is off here; otherwise Connecting…
 *  (including no sibling installed yet). Pure. */
fun siblingHeadlineStatus(
        states: List<SiblingLinkStatus>,
        syncOn: Boolean): SiblingLinkStatus {
    if (!syncOn) return SiblingLinkStatus.PAUSED
    val installed = states.filter {
        it != SiblingLinkStatus.NOT_INSTALLED }
    if (installed.isNotEmpty() && installed.all {
            it == SiblingLinkStatus.CONNECTED_LIVE })
        return SiblingLinkStatus.CONNECTED_LIVE
    if (installed.any {
            it == SiblingLinkStatus.COULDNT_VERIFY })
        return SiblingLinkStatus.COULDNT_VERIFY
    return SiblingLinkStatus.CONNECTING
}

/** Persisted per-sibling probe outcome lines:
 *  "pkg|outcome|reason|at", outcome probing /
 *  live / failed (legacy connecting /
 *  couldnt-verify / paused-there still parse and
 *  map in siblingLinkStatus). Pure helpers so the
 *  store format is pinned by tests. */
fun siblingLinkLine(pkg: String, outcome: String,
                    reason: String, at: Long): String =
    "$pkg|$outcome|${reason.replace('|', '/')}|$at"

fun parseSiblingLink(text: String, pkg: String):
        Triple<String, String, Long> {
    for (line in text.lines()) {
        val p = line.split("|")
        if (p.size == 4 && p[0] == pkg)
            return Triple(p[1], p[2],
                p[3].toLongOrNull() ?: 0L)
    }
    return Triple("", "", 0L)
}

fun withSiblingLink(text: String, pkg: String,
                    outcome: String, reason: String,
                    at: Long): String =
    (listOf(siblingLinkLine(pkg, outcome, reason, at)) +
        text.lines().filter {
            it.isNotBlank() &&
                !it.startsWith("$pkg|") })
        .joinToString("\n")

/** Drop reject-log lines for one sibling (a fresh
 *  verified exchange resets its stale failures).
 *  Lines are "time — rejected: pkg (reason)".
 *  Pure. */
fun clearRejectsFor(log: String, pkg: String): String =
    log.lines().filter {
        it.isNotBlank() &&
            !it.contains("rejected: $pkg ") &&
            !it.contains("rejected: $pkg(")
    }.joinToString("\n")
