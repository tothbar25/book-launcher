package com.walhsys.foldduo

import com.walhsys.bookcore.sync.takePendingChallenge
import com.walhsys.bookcore.sync.BROWSER_PACKAGE
import com.walhsys.bookcore.sync.SIBLING_FAILURE_FRESH_MS
import com.walhsys.bookcore.sync.SiblingLinkStatus
import com.walhsys.bookcore.sync.aesGcmEncrypt
import com.walhsys.bookcore.sync.autoJoinAckBytes
import com.walhsys.bookcore.sync.autoJoinChallengeBytes
import com.walhsys.bookcore.sync.clearRejectsFor
import com.walhsys.bookcore.sync.ecPublicKey
import com.walhsys.bookcore.sync.ecdh
import com.walhsys.bookcore.sync.generateSoftwareIdentity
import com.walhsys.bookcore.sync.hkdfSha256
import com.walhsys.bookcore.sync.normaliseSyncReason
import com.walhsys.bookcore.sync.siblingHeadlineStatus
import com.walhsys.bookcore.sync.siblingLinkStatus
import com.walhsys.bookcore.sync.softwareAgree
import com.walhsys.bookcore.sync.softwareSign
import com.walhsys.bookcore.sync.syncB64
import com.walhsys.bookcore.sync.syncB64Url
import com.walhsys.bookcore.sync.syncPendingKey
import com.walhsys.bookcore.sync.syncReasonPlain
import com.walhsys.bookcore.sync.syncUnb64
import com.walhsys.bookcore.sync.verifyAutoJoinAck
import com.walhsys.bookcore.sync.verifyAutoJoinProof

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.security.SecureRandom

/** v160: previous launcher icon restored (resource
 *  check is the git diff, not unit-testable) and
 *  Intent Profile sync unified on the canonical
 *  ciphertext-only contract. Records here are built
 *  independently, Vault/browser style (PasswordsCore
 *  pwEncrypt + book-pw-sync-wrap/1), with software
 *  keys — production code only decrypts. */
class V160Test {

    private val recipient =
        generateSoftwareIdentity("launcher-test")
    private val ownId = recipient.first.deviceId
    private val agree =
        softwareAgree(recipient.third.private)

    private fun pwEncrypt(key: ByteArray,
            plain: ByteArray, aad: String): String {
        val nonce = ByteArray(12).also {
            SecureRandom().nextBytes(it) }
        val ct = aesGcmEncrypt(key, nonce, plain,
            aad.toByteArray(Charsets.UTF_8))
        return syncB64Url(nonce) + "." + syncB64Url(ct)
    }

    private fun wrapFor(agreePubB64: String,
            syncKey: ByteArray): String {
        val eph = generateSoftwareIdentity("ephemeral")
        val secret = ecdh(eph.third.private,
            ecPublicKey(syncUnb64(agreePubB64)))
        val wrapKey = hkdfSha256(secret, ByteArray(0),
            "book-pw-sync-wrap/1"
                .toByteArray(Charsets.UTF_8))
        val blob = pwEncrypt(wrapKey, syncKey,
            "book-pw-sync-wrap/1")
        return eph.first.agreePublicKeyB64 + "~" + blob
    }

    /** Vault serialisation, built by hand:
     *  "1 b64url(name) b64url(home) b64url(work)
     *  b64url(phone) b64url(email) updatedAt". */
    private fun vaultPlain(p: AutofillProfile): String =
        listOf("1",
            syncB64Url(p.name.toByteArray(
                Charsets.UTF_8)),
            syncB64Url(p.homeAddress.toByteArray(
                Charsets.UTF_8)),
            syncB64Url(p.workAddress.toByteArray(
                Charsets.UTF_8)),
            syncB64Url(p.phone.toByteArray(
                Charsets.UTF_8)),
            syncB64Url(p.email.toByteArray(
                Charsets.UTF_8)),
            p.updatedAt.toString()).joinToString(" ")

    private fun encryptedRecord(
            category: String, at: Long,
            profile: AutofillProfile,
            wraps: Map<String, String>,
            syncKey: ByteArray = ByteArray(32).also {
                SecureRandom().nextBytes(it) }):
            SyncRecord {
        val ct = pwEncrypt(syncKey,
            vaultPlain(profile)
                .toByteArray(Charsets.UTF_8),
            "$category/$INTENT_PROFILE_ID")
        return SyncRecord(category, INTENT_PROFILE_ID,
            at, false, mapOf(
                "v" to "1", "ct" to ct,
                "wraps" to wraps.entries
                    .sortedBy { it.key }
                    .joinToString(";") {
                        "${it.key}=${it.value}" }))
    }

    private fun canonical(at: Long,
            profile: AutofillProfile): SyncRecord {
        val syncKey = ByteArray(32).also {
            SecureRandom().nextBytes(it) }
        val other = generateSoftwareIdentity("other")
        return encryptedRecord(
            INTENT_PROFILE_CATEGORY, at, profile,
            mapOf(
                other.first.deviceId to wrapFor(
                    other.first.agreePublicKeyB64,
                    syncKey),
                ownId to wrapFor(
                    recipient.first.agreePublicKeyB64,
                    syncKey)),
            syncKey)
    }

    private val sample = AutofillProfile(
        name = "Test Person",
        homeAddress = "1 Example Street\nPoole",
        workAddress = "",
        phone = "+44 7000 000000",
        email = "test@example.com",
        updatedAt = 100)

    @Test fun canonicalRecordDecrypts() {
        val record = canonical(100, sample)
        // Ciphertext only on the wire.
        assertEquals(setOf("v", "ct", "wraps"),
            record.fields.keys)
        assertTrue(!record.fields.values.any {
            it.contains("Test Person") ||
                it.contains("example.com") })
        val back = intentProfileFromRecord(
            record, ownId, agree)
        assertEquals(sample, back)
    }

    @Test fun wrapsAreTriedUntilOneOpens() {
        // Our wrap is labelled with another device
        // id, and a wrong-recipient wrap comes first:
        // trying every wrap still lands it.
        val syncKey = ByteArray(32).also {
            SecureRandom().nextBytes(it) }
        val other = generateSoftwareIdentity("other")
        val record = encryptedRecord(
            INTENT_PROFILE_CATEGORY, 100, sample,
            mapOf(
                "aaaa" to wrapFor(
                    other.first.agreePublicKeyB64,
                    syncKey),
                "zzzz" to wrapFor(
                    recipient.first.agreePublicKeyB64,
                    syncKey)),
            syncKey)
        assertEquals(sample, intentProfileFromRecord(
            record, ownId, agree))
    }

    @Test fun legacyCategoryDecryptsWithItsOwnAad() {
        val syncKey = ByteArray(32).also {
            SecureRandom().nextBytes(it) }
        val record = encryptedRecord(
            INTENT_PROFILE_LEGACY_CATEGORY, 100,
            sample,
            mapOf(ownId to wrapFor(
                recipient.first.agreePublicKeyB64,
                syncKey)),
            syncKey)
        assertEquals(sample, intentProfileFromRecord(
            record, ownId, agree))
        // Relabelling a canonical record into the
        // legacy category breaks the AAD: refused.
        val relabelled = canonical(100, sample)
            .copy(category =
                INTENT_PROFILE_LEGACY_CATEGORY)
        assertNull(intentProfileFromRecord(
            relabelled, ownId, agree))
    }

    @Test fun tamperedOrWrongRecipientRefused() {
        val record = canonical(100, sample)
        val ct = record.fields["ct"]!!
        val tampered = record.copy(fields =
            record.fields + ("ct" to
                ct.dropLast(2) + "AA"))
        assertNull(intentProfileFromRecord(
            tampered, ownId, agree))
        // Wrapped only for someone else.
        val syncKey = ByteArray(32).also {
            SecureRandom().nextBytes(it) }
        val other = generateSoftwareIdentity("other")
        val notForUs = encryptedRecord(
            INTENT_PROFILE_CATEGORY, 100, sample,
            mapOf(other.first.deviceId to wrapFor(
                other.first.agreePublicKeyB64,
                syncKey)),
            syncKey)
        assertNull(intentProfileFromRecord(
            notForUs, ownId, agree))
        // Shape: extra field / wrong version refuse.
        assertNull(intentProfileFromRecord(
            record.copy(fields = record.fields +
                ("name" to "Test Person")),
            ownId, agree))
        assertNull(intentProfileFromRecord(
            record.copy(fields = record.fields +
                ("v" to "2")), ownId, agree))
        // A refused newer record neither replaces
        // the current profile nor advances the
        // stamp, so a re-send can still land.
        val state = IntentProfileState(sample, 100)
        val after = applyIntentProfileRecord(state,
            tampered.copy(updatedAt = 200),
            ownId, agree)
        assertEquals(state, after)
    }

    @Test fun legacyPlaintextAndCrossFormLww() {
        val legacy = SyncRecord(
            INTENT_PROFILE_CATEGORY,
            INTENT_PROFILE_LEGACY_ID, 10, false,
            mapOf("name" to "Old Name"))
        var state = applyIntentProfileRecord(
            IntentProfileState(), legacy, ownId, agree)
        assertEquals("Old Name", state.profile!!.name)
        // Canonical newer wins over legacy.
        state = applyIntentProfileRecord(state,
            canonical(100, sample), ownId, agree)
        assertEquals(sample, state.profile)
        // Older legacy never overwrites canonical.
        state = applyIntentProfileRecord(state,
            legacy.copy(updatedAt = 50,
                fields = mapOf("name" to "Stale")),
            ownId, agree)
        assertEquals(sample, state.profile)
    }

    @Test fun tombstonesClearAndKeepStamp() {
        var state = applyIntentProfileRecord(
            IntentProfileState(),
            canonical(100, sample), ownId, agree)
        assertEquals(sample, state.profile)
        // Canonical tombstone clears; older records
        // (any form) cannot resurrect.
        state = applyIntentProfileRecord(state,
            SyncRecord(INTENT_PROFILE_CATEGORY,
                INTENT_PROFILE_ID, 200,
                deleted = true), ownId, agree)
        assertNull(state.profile)
        assertEquals(200L, state.updatedAt)
        state = applyIntentProfileRecord(state,
            canonical(150, sample), ownId, agree)
        assertNull(state.profile)
        // Genuinely newer lands again; legacy-form
        // tombstones clear too.
        state = applyIntentProfileRecord(state,
            canonical(300, sample), ownId, agree)
        // Record stamp is authoritative: profile
        // carries the record updatedAt.
        assertEquals(sample.copy(updatedAt = 300),
            state.profile)
        state = applyIntentProfileRecord(state,
            SyncRecord(INTENT_PROFILE_LEGACY_CATEGORY,
                INTENT_PROFILE_ID, 400,
                deleted = true), ownId, agree)
        assertNull(state.profile)
        assertEquals(400L, state.updatedAt)
    }

    @Test fun serialisationValidation() {
        // Empty fields round-trip as empty tokens.
        val onlyEmail = AutofillProfile(
            email = "a@b.c", updatedAt = 7)
        assertEquals(onlyEmail, parseIntentProfilePlain(
            vaultPlain(onlyEmail)))
        assertEquals(onlyEmail, parseIntentProfilePlain(
            serialiseIntentProfilePlain(onlyEmail)))
        // Wrong version / token count / oversized /
        // control-char values refuse the whole.
        assertNull(parseIntentProfilePlain(
            "2 " + vaultPlain(onlyEmail)
                .substringAfter(" ")))
        assertNull(parseIntentProfilePlain("1 a b c"))
        assertNull(parseIntentProfilePlain(vaultPlain(
            AutofillProfile(name = "x".repeat(301),
                updatedAt = 1))))
        assertNull(parseIntentProfilePlain(vaultPlain(
            AutofillProfile(name = "a\u0001b",
                updatedAt = 1))))
    }

    // ---- One-truth communicator status ----

    @Test fun oneTruthStatusMatrix() {
        val now = 2_000_000L
        fun st(installed: Boolean = true,
               cert: Boolean = true,
               joined: Boolean = false,
               syncOn: Boolean = true,
               verifiedAt: Long = 0L,
               outcome: String = "",
               reason: String = "",
               probeAt: Long = 0L) = siblingLinkStatus(
            installed, cert, joined, syncOn,
            verifiedAt, outcome, reason, probeAt, now)
        // Ping/recognised alone is never live.
        assertEquals(SiblingLinkStatus.CONNECTING, st())
        assertEquals(SiblingLinkStatus.CONNECTING,
            st(outcome = "probing", probeAt = now))
        // Legacy joined record, no stamp: connecting
        // until the foreground probe re-verifies.
        assertEquals(SiblingLinkStatus.CONNECTING,
            st(joined = true))
        // Mutual verified exchange: live.
        assertEquals(SiblingLinkStatus.CONNECTED_LIVE,
            st(joined = true, verifiedAt = now - 5000,
                outcome = "live", probeAt = now - 5000))
        // Fresh probe failure overrides a previous
        // verified exchange (the screenshot case).
        assertEquals(SiblingLinkStatus.COULDNT_VERIFY,
            st(joined = true, verifiedAt = now - 60_000,
                outcome = "failed",
                reason = "proof-failed",
                probeAt = now - 1000))
        // Failure older than the last verified
        // exchange does not override live.
        assertEquals(SiblingLinkStatus.CONNECTED_LIVE,
            st(joined = true, verifiedAt = now - 1000,
                outcome = "failed",
                reason = "proof-failed",
                probeAt = now - 60_000))
        // Stale failure expires entirely.
        assertEquals(SiblingLinkStatus.CONNECTED_LIVE,
            st(joined = true, verifiedAt = now - 1000,
                outcome = "failed",
                reason = "no-answer",
                probeAt = now -
                    SIBLING_FAILURE_FRESH_MS - 1))
        // Fresh paused-there reads Paused, with code.
        assertEquals(SiblingLinkStatus.PAUSED,
            st(outcome = "failed", reason = "paused",
                probeAt = now - 1000))
        // Legacy outcomes map in.
        assertEquals(SiblingLinkStatus.PAUSED,
            st(outcome = "paused-there",
                probeAt = now - 1000))
        assertEquals(SiblingLinkStatus.COULDNT_VERIFY,
            st(outcome = "couldnt-verify",
                reason = "unverified",
                probeAt = now - 1000))
        // Cert mismatch checked now: couldnt, even
        // with an old verified stamp.
        assertEquals(SiblingLinkStatus.COULDNT_VERIFY,
            st(cert = false, joined = true,
                verifiedAt = now - 1000))
        assertEquals(SiblingLinkStatus.PAUSED,
            st(syncOn = false, joined = true,
                verifiedAt = now - 1000))
        assertEquals(SiblingLinkStatus.NOT_INSTALLED,
            st(installed = false))
    }

    @Test fun reasonCodesNormalise() {
        assertEquals("cert-mismatch",
            normaliseSyncReason("unverified", "x"))
        assertEquals("proof-failed",
            normaliseSyncReason("bad-identity", "x"))
        assertEquals("timeout",
            normaliseSyncReason("timeout", "x"))
        assertEquals("no-answer",
            normaliseSyncReason("", "no-answer"))
        assertEquals("proof-failed",
            normaliseSyncReason("nonsense",
                "proof-failed"))
        for (code in listOf("proof-failed",
                "cert-mismatch", "paused", "timeout",
                "no-answer"))
            assertTrue(syncReasonPlain(code)
                .contains("($code)"))
        // Reject-log clear for one sibling only.
        val log = "1 — rejected: a.b (proof-failed)\n" +
            "2 — rejected: c.d (timeout)"
        assertEquals("2 — rejected: c.d (timeout)",
            clearRejectsFor(log, "a.b"))
    }

    // ---- Handshake crypto (software keys) ----

    @Test fun challengeAndAckVerify() {
        val server = generateSoftwareIdentity("server")
        val sign = softwareSign(server.second.private)
        val nonceA = "bm9uY2VBLTEyMw=="
        val nonceB = "bm9uY2VCLTQ1Ng=="
        // HELLO proof: server signs challenger nonce.
        val proof = syncB64(sign(autoJoinChallengeBytes(
            nonceA, LAUNCHER_PACKAGE, BROWSER_PACKAGE)))
        assertTrue(verifyAutoJoinProof(server.first,
            nonceA, LAUNCHER_PACKAGE, BROWSER_PACKAGE,
            proof))
        // Wrong challenger/prover order refuses.
        assertTrue(!verifyAutoJoinProof(server.first,
            nonceA, BROWSER_PACKAGE, LAUNCHER_PACKAGE,
            proof))
        // Signed ACK closing the exchange.
        val ack = syncB64(sign(autoJoinAckBytes(
            nonceB, BROWSER_PACKAGE, LAUNCHER_PACKAGE)))
        assertTrue(verifyAutoJoinAck(server.first,
            nonceB, BROWSER_PACKAGE, LAUNCHER_PACKAGE,
            ack))
        // ACK is domain-separated: a challenge proof
        // is not an ACK and vice versa; blank refuses.
        assertTrue(!verifyAutoJoinAck(server.first,
            nonceB, BROWSER_PACKAGE, LAUNCHER_PACKAGE,
            proof))
        assertTrue(!verifyAutoJoinProof(server.first,
            nonceB, BROWSER_PACKAGE, LAUNCHER_PACKAGE,
            ack))
        assertTrue(!verifyAutoJoinAck(server.first,
            nonceB, BROWSER_PACKAGE, LAUNCHER_PACKAGE,
            ""))
        // Another identity cannot ACK for the server.
        val other = generateSoftwareIdentity("other")
        val forged = syncB64(softwareSign(
            other.second.private)(autoJoinAckBytes(
                nonceB, BROWSER_PACKAGE,
                LAUNCHER_PACKAGE)))
        assertTrue(!verifyAutoJoinAck(server.first,
            nonceB, BROWSER_PACKAGE, LAUNCHER_PACKAGE,
            forged))
    }

    @Test fun pendingChallengeExactEchoOnly() {
        val pending = mutableMapOf(
            syncPendingKey("a.b", "n1") to (100L to "one"),
            syncPendingKey("a.b", "n2") to (200L to "two"),
            syncPendingKey("c.d", "n3") to (300L to "three"))
        // Unknown echoed nonce: null, touches
        // nothing (caller answers timeout) — never
        // consume another HELLO's pending.
        assertNull(takePendingChallenge(
            pending, "a.b", "gone"))
        assertEquals(3, pending.size)
        // Exact nonce wins, even when not latest.
        assertEquals("one", takePendingChallenge(
            pending, "a.b", "n1"))
        // Blank echo (older binder client) only:
        // latest slot for the package.
        assertEquals("two", takePendingChallenge(
            pending, "a.b", ""))
        assertNull(takePendingChallenge(
            pending, "a.b", ""))
        // Other packages untouched.
        assertEquals("three", takePendingChallenge(
            pending, "c.d", ""))
    }

    @Test fun headlineLiveOnlyWhenEveryInstalledLive() {
        val live = SiblingLinkStatus.CONNECTED_LIVE
        val conn = SiblingLinkStatus.CONNECTING
        val couldnt = SiblingLinkStatus.COULDNT_VERIFY
        val absent = SiblingLinkStatus.NOT_INSTALLED
        assertEquals(live, siblingHeadlineStatus(
            listOf(live, live), true))
        assertEquals(live, siblingHeadlineStatus(
            listOf(live, absent), true))
        // One live + one connecting is NOT live.
        assertEquals(conn, siblingHeadlineStatus(
            listOf(live, conn), true))
        assertEquals(couldnt, siblingHeadlineStatus(
            listOf(live, couldnt), true))
        assertEquals(conn, siblingHeadlineStatus(
            listOf(absent, absent), true))
        assertEquals(SiblingLinkStatus.PAUSED,
            siblingHeadlineStatus(
                listOf(live, live), false))
    }

    @Test fun pairedDeviceLastVerifiedRoundTrip() {
        val id = generateSoftwareIdentity("peer").first
        val json = serialisePairedDevices(listOf(
            PairedDevice(id, 10, source = "auto-app",
                appPackage = BROWSER_PACKAGE,
                lastVerifiedAt = 12345)))
        val back = parsePairedDevices(json).single()
        assertEquals(12345L, back.lastVerifiedAt)
        assertEquals(BROWSER_PACKAGE, back.appPackage)
        // Legacy JSON without the field reads 0
        // (joined only, never proven live).
        val legacy = json.replace(
            ",\"lastVerifiedAt\":12345", "")
        assertEquals(0L, parsePairedDevices(legacy)
            .single().lastVerifiedAt)
    }

    @Test fun versionIs160() {
        assertTrue(CURRENT_VERSION_CODE >= 166)
        assertTrue(changelogEntries.any {
            it.code == 166 && it.version == "0.160.0" })
    }

    // ---- v160 capsule overlay rework ----

    @Test fun capsuleSequenceBothSidesOrientations() {
        // Expanded -> minimal -> pancake -> summon
        // -> expanded, both dock sides, portrait +
        // landscape surfaces: dock edge coordinate
        // and anchor Y never move; window is the
        // exact visible capsule at every rest.
        for ((sw, sh) in listOf(411f to 900f,
                900f to 411f, 800f to 1100f,
                1100f to 800f)) {
            for (left in listOf(true, false)) {
                val density = 2.625f
                val edgePx = (sw * density).toInt()
                val kinds = listOf(
                    CapsuleWindowKind.Expanded,
                    CapsuleWindowKind.Mini,
                    CapsuleWindowKind.Pancake,
                    CapsuleWindowKind.Mini,
                    CapsuleWindowKind.Expanded)
                for (kind in kinds) {
                    val (w, h, y) =
                        capsuleExactWindowDimsDp(
                            kind, 90f, 132f, 359f,
                            300f, 700f, 0f, 0f, sw, sh)
                    assertEquals(76f, y, 0.01f)
                    assertTrue(w <= sw && h <= sh)
                    val wPx = (w * density).toInt()
                    val x = capsuleWindowXPx(
                        left, edgePx, wPx)
                    // Dock edge invariant.
                    if (left) assertEquals(0, x)
                    else assertEquals(edgePx, x + wPx)
                }
            }
        }
    }

    @Test fun capsuleMachineNoDoublePlayInterruptReverse() {
        // v205 (Step 3): RE-POINTED at the
        // applier + arbiter (the machine is
        // deleted; its script survives on its
        // heirs, driven as the host drives
        // them). The Expanded -> Mini segment
        // additionally waits for the landing
        // (the v203 gate in the applier).
        fun key(kind: CapsuleWindowKind) =
            CapsuleGeometryKey(kind,
                kind == CapsuleWindowKind.Expanded,
                false, 92f, 100, 400, 800, false,
                false)
        val a = CapsuleWindowApplier()
        a.onTarget(key(CapsuleWindowKind.Expanded),
            "refresh")
        // Same target: no double play.
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Expanded), "refresh"))
        // Shrink held until settle.
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        assertEquals(CapsuleWindowKind.Expanded,
            a.applied)
        assertTrue(a.transitioning)
        // Interrupt/reverse mid-shrink: the
        // target returns to the applied kind —
        // nothing to apply, no stale shrink.
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Expanded), "refresh"))
        assertEquals(CapsuleWindowKind.Expanded,
            a.applied)
        assertFalse(a.transitioning)
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Morph))
        // Minimised -> pancake: morph settle
        // refused, squash settle applies once.
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Morph))
        assertNotNull(a.onLandingFramePresented())
        assertEquals(CapsuleWindowKind.Mini,
            a.applied)
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Pancake), "refresh"))
        assertEquals(CapsuleWindowKind.Mini,
            a.applied)
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Morph))
        assertNotNull(a.onDriverSettled(
            CapsuleSettleSource.Squash))
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Squash))
        // Summon: growth immediate.
        assertNotNull(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        assertEquals(CapsuleWindowKind.Mini,
            a.applied)
    }

    @Test fun capsuleDwellStaleEpochNoOps() {
        // v205 (Step 3): RE-POINTED at the
        // dwell arbiter (the machine's dwell
        // half, re-homed before its deletion).
        val arbiter = CapsuleDwellArbiter()
        val token = arbiter.arm(1000L,
            CapsuleWindowKind.Pancake)
        // Same arm is a no-op, same token —
        // refreshes cannot postpone (v161).
        assertEquals(token, arbiter.arm(1000L,
            CapsuleWindowKind.Pancake))
        // Early wakeup no-ops.
        assertEquals(null, arbiter.due(token, 999L))
        // A target change invalidates the token.
        arbiter.invalidate()
        assertEquals(null, arbiter.due(token, 2000L))
        // Fresh dwell fires once only.
        val t2 = arbiter.arm(3000L,
            CapsuleWindowKind.Pancake)
        assertEquals(CapsuleWindowKind.Pancake,
            arbiter.due(t2, 3000L))
        assertEquals(null, arbiter.due(t2, 3000L))
        // Clear disarms without firing.
        val t3 = arbiter.arm(4000L,
            CapsuleWindowKind.Pancake)
        arbiter.clear()
        assertEquals(null, arbiter.due(t3, 5000L))
        assertFalse(arbiter.pending)
    }

    @Test fun capsuleTouchBoundsExactV158() {
        // Same widths/heights as v158 at rest;
        // expanded anchor in Y, not padding.
        fun dims(kind: CapsuleWindowKind) =
            capsuleExactWindowDimsDp(kind, 90f,
                132f, 359f, 300f, 700f, 0f, 0f,
                411f, 900f)
        // v162: same widths; heights carry the
        // constant shadow slack, y = anchor-slack.
        assertEquals(Triple(36f, 72f, 76f),
            dims(CapsuleWindowKind.Pancake))
        assertEquals(Triple(132f, 74f, 76f),
            dims(CapsuleWindowKind.Mini))
        assertEquals(Triple(359f, 324f, 76f),
            dims(CapsuleWindowKind.Expanded))
        assertEquals(Triple(1f, 1f, 0f),
            dims(CapsuleWindowKind.Hidden))
    }
}
