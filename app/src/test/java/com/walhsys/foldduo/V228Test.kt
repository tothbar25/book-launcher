package com.walhsys.foldduo

import com.walhsys.bookcore.rendezvous.RendezvousCandidate
import com.walhsys.bookcore.rendezvous.deriveRendezvousSealKey
import com.walhsys.bookcore.rendezvous.deriveRendezvousTagSeed
import com.walhsys.bookcore.rendezvous.rendezvousTag
import com.walhsys.bookcore.rendezvous.signRendezvousBoardItem
import com.walhsys.bookcore.rendezvous.verifyRendezvousBoardItem
import com.walhsys.bookcore.security.CallerClaim
import com.walhsys.bookcore.security.CallerTrustReason
import com.walhsys.bookcore.security.DOOR_MAX_PAYLOAD_BYTES
import com.walhsys.bookcore.security.ReceiverDoorAction
import com.walhsys.bookcore.security.ReceiverDoorDecision
import com.walhsys.bookcore.security.ReceiverDoorInput
import com.walhsys.bookcore.security.receiverDoorDecision
import com.walhsys.bookcore.security.verifyFamilyCaller
import com.walhsys.bookcore.sync.BROWSER_PACKAGE
import com.walhsys.bookcore.sync.BridgePeerInput
import com.walhsys.bookcore.sync.DeviceIntegrityState
import com.walhsys.bookcore.sync.KeyRotation
import com.walhsys.bookcore.sync.SyncIdentity
import com.walhsys.bookcore.sync.SyncRecord
import com.walhsys.bookcore.sync.classifyFleetSecurity
import com.walhsys.bookcore.sync.createSyncUpdate
import com.walhsys.bookcore.sync.generateSoftwareIdentity
import com.walhsys.bookcore.sync.rotationRecordId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.KeyPair
import java.security.Signature

/**
 * v228 — THE SYNC BUILD. Three commissioned
 * sections, each pinned below in the executing
 * style of V227Test (behaviour executed wherever
 * a JVM seam exists; composition/platform glue
 * pinned on source and LABELLED as pins):
 *
 *  S-SYNC — RendezvousCore adoption (the Vault
 *    .30 pattern): adapter derivations pinned
 *    against the core itself, the postDue truth
 *    table, a full build/open round trip with
 *    software identities, and the
 *    pair-secret-not-seed pin (the exact bug the
 *    Vault's own adoption tests caught).
 *  S-NOTICE — fleet-security surfacing: the
 *    evidence merge/prune executed, the
 *    classifier run end-to-end ON THE EVIDENCE
 *    PATH (serialise -> parse -> classify),
 *    the surfacing model (ordering, seen,
 *    wording) and the integrity epoch/due rules.
 *  S-CORE-CONSUME — SecurityCore §A: the
 *    verifyFamilyCaller truth table executed
 *    across every reason; the door decision
 *    executed on fabricated inputs; F3 ordering
 *    and the receiver/round wiring pinned on
 *    source (labelled pins — binder order has
 *    no JVM seam).
 */
class V228Test {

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

    private fun updateFor(
        id: Triple<SyncIdentity, KeyPair, KeyPair>,
        at: Long, seq: Long = 1,
        recordId: String = "pw1") =
        createSyncUpdate(id.first, signerFor(id.second),
            seq, "", at,
            SyncRecord("shared.passwords", recordId, at,
                deleted = false,
                fields = mapOf("v" to "x")))

    private fun pairSecret(): ByteArray =
        ByteArray(32) { (it * 7 + 11).toByte() }

    // ---------- S-SYNC: rendezvous adapter ----------

    /** The adapter's derivations ARE the core's:
     *  tag seed, tag and seal key for a window,
     *  computed both ways and compared byte for
     *  byte. */
    @Test fun rendezvousDerivationsPinAgainstCore() {
        val secret = pairSecret()
        val w = 987_654L
        assertTrue(RendezvousAdapter.tagSeed(secret, w)
            .contentEquals(deriveRendezvousTagSeed(
                secret, RendezvousAdapter.NETWORK, w)))
        assertTrue(RendezvousAdapter.tag(secret, w)
            .contentEquals(rendezvousTag(secret,
                RendezvousAdapter.NETWORK, w)))
        assertTrue(RendezvousAdapter.sealKey(secret, w)
            .contentEquals(deriveRendezvousSealKey(
                secret, RendezvousAdapter.NETWORK, w)))
        // A different window is a different tag.
        assertFalse(RendezvousAdapter.tag(secret, w)
            .contentEquals(
                RendezvousAdapter.tag(secret, w + 1)))
    }

    /** postDue: due only when the window advanced. */
    @Test fun rendezvousPostDueTruthTable() {
        assertTrue(RendezvousAdapter.postDue(-1, 0))
        assertTrue(RendezvousAdapter.postDue(5, 6))
        assertFalse(RendezvousAdapter.postDue(5, 5))
        assertFalse(RendezvousAdapter.postDue(5, 4))
        assertFalse(RendezvousAdapter.postDue(0, 0))
    }

    /** Full round trip with software identities:
     *  build a post as device A, verify the board
     *  item, open it as device B expecting A —
     *  and the PAIR-SECRET pin: an item signed
     *  with the tag SEED (the Vault adoption bug)
     *  must NOT verify against the tag. */
    @Test fun rendezvousBuildOpenRoundTrip() {
        val a = generateSoftwareIdentity("Alpha")
        val b = generateSoftwareIdentity("Beta")
        val secret = pairSecret()
        val now = 1_700_000_000_000L
        val cands = listOf(
            RendezvousCandidate.ipv4(
                byteArrayOf(192.toByte(), 168.toByte(),
                    1, 10),
                RendezvousAdapter.HOST_PORT),
            RendezvousCandidate.hostname(
                "home.example.org",
                RendezvousAdapter.HOST_PORT))
        val post = RendezvousAdapter.buildPost(secret,
            a.first, signerFor(a.second), cands, now)
        assertNotNull(post)
        post!!
        // Board item verifies under the tag.
        assertTrue(RendezvousAdapter.verifyItem(
            post.tag, post.window, post.value,
            post.signature))
        // The pin (the Vault adoption bug, in its
        // exact shape): signRendezvousBoardItem
        // takes the PAIR SECRET and derives the
        // window tag seed itself — handing it the
        // SEED where the secret belongs
        // double-derives, and the tag rejects the
        // result.
        val seed = RendezvousAdapter.tagSeed(secret,
            post.window)
        val wrongSig = signRendezvousBoardItem(seed,
            RendezvousAdapter.NETWORK, post.window,
            post.value)
        assertFalse(verifyRendezvousBoardItem(
            post.tag, post.window, post.value,
            wrongSig))
        // Open: the expected poster is A.
        val ptr = RendezvousAdapter.openPosted(secret,
            a.first, post.value, post.window, now)
        assertNotNull(ptr)
        assertEquals(a.first.deviceId,
            ptr!!.posterDeviceId)
        assertEquals(2, ptr.candidates.size)
        assertEquals(listOf("192.168.1.10:47821",
            "home.example.org:47821"),
            RendezvousAdapter.dialTargets(ptr))
        // Open expecting B: refused, no partial data.
        assertNull(RendezvousAdapter.openPosted(secret,
            b.first, post.value, post.window, now))
        // Tampered value: refused.
        val tampered = post.value.copyOf()
        tampered[tampered.size - 1] =
            (tampered[tampered.size - 1] + 1).toByte()
        assertNull(RendezvousAdapter.openPosted(secret,
            a.first, tampered, post.window, now))
    }

    /** Bencode round trip on a KRPC-shaped map. */
    @Test fun rendezvousBencodeRoundTrip() {
        val msg = linkedMapOf<String, Any?>(
            "t" to byteArrayOf(0x62, 0x6b),
            "y" to "q", "q" to "get",
            "a" to linkedMapOf<String, Any?>(
                "id" to ByteArray(20) { it.toByte() },
                "target" to ByteArray(20) { 9 },
                "seq" to 42L))
        val decoded = RendezvousAdapter.asMap(
            RendezvousAdapter.BDec(
                RendezvousAdapter.benc(msg)).parse())
        assertNotNull(decoded)
        // Bencode byte strings decode as ByteArray
        // (the Vault BDec's shape, kept).
        assertEquals("get", String(
            decoded!!["q"] as ByteArray,
            Charsets.UTF_8))
        val a = RendezvousAdapter.asMap(decoded["a"])!!
        assertEquals(42L, a["seq"])
        assertTrue((a["target"] as ByteArray)
            .all { it == 9.toByte() })
    }

    /** Candidate factory: literals become IP
     *  candidates, names become hostnames, junk
     *  becomes null. */
    @Test fun rendezvousCandidateFactory() {
        assertEquals(
            com.walhsys.bookcore.rendezvous
                .RendezvousCandidateKind.IPV4,
            RendezvousAdapter.candidate("10.0.0.2",
                47821)?.kind)
        assertEquals(
            com.walhsys.bookcore.rendezvous
                .RendezvousCandidateKind.HOSTNAME,
            RendezvousAdapter.candidate(
                "nas.home.arpa", 47821)?.kind)
        assertNull(RendezvousAdapter.candidate(
            "not a host!", 47821))
        assertNull(RendezvousAdapter.candidate(
            "10.0.0.2", 0))
        assertNull(RendezvousAdapter.candidate(
            null, 47821))
    }

    /** Wiring pin (labelled): the round is hooked
     *  into kickSameDeviceSync AFTER the join, and
     *  the transport only rounds PAIRED peers. */
    @Test fun rendezvousRoundWiringPin() {
        val sync = src("SyncLauncher.kt")
        val kick = sync.substring(
            sync.indexOf("fun kickSameDeviceSync"))
        assertTrue(kick.indexOf("joinSameDeviceApps") <
            kick.indexOf("RendezvousTransport.round"))
        val transport = src("RendezvousLauncher.kt")
        assertTrue(transport.contains(
            "it.source == \"paired\""))
        assertTrue(transport.contains(
            "keystoreAgree("))
    }

    // ---------- S-NOTICE: evidence + surfacing -------

    /** The evidence merge, executed: rotations
     *  always kept, newest-per-origin for the
     *  rest, the cap honoured with rotations
     *  surviving it. */
    @Test fun evidenceMergePruneExecutes() {
        val at = 1_700_000_100_000L
        val a = generateSoftwareIdentity("A")
        val older = updateFor(a, at, 1, "r1")
        val newer = updateFor(a, at + 10, 2, "r2")
        val merged = mergeFleetEvidence(
            listOf(older), listOf(newer))
        assertEquals(1, merged.size)
        assertEquals("r2", merged[0].record.id)
        // A rotation update is kept alongside.
        val peer = generateSoftwareIdentity("Peer")
        val newKey = generateSoftwareIdentity("New")
        val rotation = KeyRotation(
            rotationRecordId(peer.first.deviceId,
                at + 20),
            peer.first.deviceId,
            newKey.first.signPublicKeyB64, at + 20)
        val rotUpdate = createSyncUpdate(peer.first,
            signerFor(peer.second), 1, "", at + 20,
            rotation.toRecord())
        val withRot = mergeFleetEvidence(merged,
            listOf(rotUpdate))
        assertEquals(2, withRot.size)
        // Serialise/parse round trip is lossless.
        val text = fleetEvidenceToString(withRot)
        assertEquals(withRot.size,
            fleetEvidenceFromString(text).size)
        // Cap: 300 one-update origins + the
        // rotation -> exactly the cap, rotation in.
        val many = (1..300).map { i ->
            updateFor(generateSoftwareIdentity("D$i"),
                at + 100 + i, 1, "x$i") }
        val capped = mergeFleetEvidence(
            listOf(rotUpdate), many)
        assertEquals(FLEET_EVIDENCE_CAP, capped.size)
        assertTrue(capped.any {
            it.originDeviceId ==
                peer.first.deviceId })
    }

    /** The classifier, run end-to-end ON THE
     *  EVIDENCE PATH (updates -> serialised store
     *  -> parsed -> classified): quiet fleet,
     *  one NOTICE, one WARNING, and silence for
     *  an EXPLAINED rotation. */
    @Test fun classifierEndToEndOnEvidencePath() {
        val at = 1_700_000_200_000L
        val own = generateSoftwareIdentity("Mine")
        val peer = generateSoftwareIdentity("Peer")
        val peerInput = BridgePeerInput(
            peer.first.deviceId, peer.first.fingerprint,
            "Peer", peer.first.signPublicKeyB64,
            peer.first.agreePublicKeyB64, at)
        fun classify(updates: List<
                com.walhsys.bookcore.sync.SyncUpdate>) =
            classifyFleetSecurity(
                fleetEvidenceFromString(
                    fleetEvidenceToString(updates)),
                listOf(peerInput), own.first)
        // Quiet: own + known peer only.
        assertTrue(classify(listOf(
            updateFor(own, at),
            updateFor(peer, at + 1))).isEmpty())
        // Notice: a stranger's verified update.
        val stranger =
            generateSoftwareIdentity("Stranger")
        val notice = classify(listOf(
            updateFor(stranger, at)))
        assertEquals(1, notice.size)
        assertEquals("NOTICE_NEW_DEVICE",
            notice[0].type.name)
        // Warning: the peer's agree key under a
        // new sign key, no rotation record.
        val other = generateSoftwareIdentity("Other")
        val rogueId = SyncIdentity("Rogue",
            other.first.signPublicKeyB64,
            peer.first.agreePublicKeyB64)
        val rogue = createSyncUpdate(rogueId,
            signerFor(other.second), 1, "", at + 2,
            SyncRecord("shared.passwords", "pw1",
                at + 2, deleted = false,
                fields = mapOf("v" to "x")))
        val warning = classify(listOf(rogue))
        assertEquals(1, warning.size)
        assertEquals(
            "WARNING_UNEXPLAINED_KEY_CHANGE",
            warning[0].type.name)
        // Explained: the same change WITH the
        // peer's signed rotation record is silent.
        val rotation = KeyRotation(
            rotationRecordId(peer.first.deviceId,
                at + 3),
            peer.first.deviceId,
            other.first.signPublicKeyB64, at + 3)
        val rotUpdate = createSyncUpdate(peer.first,
            signerFor(peer.second), 1, "", at + 3,
            rotation.toRecord())
        assertTrue(classify(listOf(rotUpdate, rogue))
            .isEmpty())
    }

    /** The surfacing model, executed: warnings
     *  first, freshness from the seen map, the
     *  seen round trip, and the plain-words lines
     *  (name when known, fingerprint otherwise). */
    @Test fun fleetSurfacingModelExecutes() {
        val notice = FleetEvent(FLEET_KIND_NOTICE,
            "dev-n", "Kitchen tablet", "aa-bb",
            null, null, "detail-n")
        val warning = FleetEvent(FLEET_KIND_WARNING,
            "dev-w", null, "cc-dd", "dev-x", "ee-ff",
            "detail-w")
        val entries = fleetEntries(
            listOf(notice, warning), emptyMap())
        assertEquals(2, entries.size)
        assertEquals(FLEET_KIND_WARNING,
            entries[0].event.kind)
        assertTrue(entries.all { it.fresh })
        val seen = fleetMarkSeen(emptyMap(),
            listOf(notice, warning), 1234L)
        val again = fleetEntries(
            listOf(notice, warning), seen)
        assertTrue(again.none { it.fresh })
        // The seen map survives its persisted form
        // (keys contain '|' themselves).
        assertEquals(seen, fleetSeenFromString(
            fleetSeenToString(seen)))
        assertEquals("Kitchen tablet joined your " +
            "devices. If you didn't pair it, " +
            "remove it below.",
            fleetNoticeLine(notice))
        assertTrue(fleetWarningLine(warning)
            .startsWith("Device cc-dd's sync key " +
                "changed"))
        // A stable key per (kind, device, observed).
        assertEquals("2|dev-w|dev-x", warning.key())
    }

    /** The integrity epoch/due rules, executed:
     *  due only for APPEARS_COMPROMISED in an
     *  unsurfaced, undismissed epoch; a state
     *  change starts a new epoch. */
    @Test fun integrityEpochAndDueRulesExecute() {
        val comp = INTEGRITY_APPEARS_COMPROMISED
        assertTrue(integrityNoticeDue(comp, 2, 1, 0))
        assertFalse(integrityNoticeDue(comp, 2, 2, 0))
        assertFalse(integrityNoticeDue(comp, 2, 0, 2))
        assertFalse(integrityNoticeDue(
            INTEGRITY_CLEAN, 2, 0, 0))
        assertFalse(integrityNoticeDue(
            INTEGRITY_UNKNOWN, 2, 0, 0))
        var book = IntegrityBook()
        book = integrityBookAdvance(book,
            INTEGRITY_CLEAN)
        assertEquals(1L, book.epoch)
        // Same state again: no new epoch.
        assertEquals(1L, integrityBookAdvance(book,
            INTEGRITY_CLEAN).epoch)
        // Away and back counts as a change.
        val back = integrityBookAdvance(
            integrityBookAdvance(book, comp),
            INTEGRITY_CLEAN)
        assertEquals(3L, back.epoch)
        assertEquals(back, IntegrityBook.parse(
            back.serialise()))
        assertEquals(INTEGRITY_CLEAN,
            integrityStateCode(
                DeviceIntegrityState.CLEAN))
        assertEquals(comp, integrityStateCode(
            DeviceIntegrityState.APPEARS_COMPROMISED))
    }

    // ---------- S-CORE-CONSUME: SecurityCore §A ------

    private val browserCert =
        "2136e57dae239644028ab98ead402345c800ce536998" +
            "84b8b06d3a218a6deb70"

    /** verifyFamilyCaller, executed across the
     *  whole truth table — the decision the
     *  adapter now delegates to. */
    @Test fun verifyFamilyCallerTruthTable() {
        val own = LAUNCHER_PACKAGE
        fun claim(pkg: String, uid: Int,
                  pkgs: List<String>, pkgUid: Int,
                  certs: List<String>) =
            verifyFamilyCaller(own, CallerClaim(
                pkg, uid, pkgs, pkgUid, certs))
        // Self is refused first, even with the
        // family's own certificate.
        val self = claim(own, 1000, listOf(own), 1000,
            listOf("b0421d8782db3a18c90b2b90ed657" +
                "c576c070662a61ce9ed6bd0f718adf25abc"))
        assertFalse(self.trusted)
        assertEquals(CallerTrustReason.OWN_PACKAGE,
            self.reason)
        // Not in the registry.
        val unknown = claim("com.example.nope", 1000,
            listOf("com.example.nope"), 1000,
            listOf(browserCert))
        assertEquals(CallerTrustReason
            .UNKNOWN_PACKAGE, unknown.reason)
        // Bare name: no binding, no certs.
        val bare = claim(BROWSER_PACKAGE, 1000,
            emptyList(), -1, emptyList())
        assertEquals(CallerTrustReason.NAME_ONLY,
            bare.reason)
        // Certs but no binding.
        val unbound = claim(BROWSER_PACKAGE, 1000,
            emptyList(), 2000, listOf(browserCert))
        assertEquals(CallerTrustReason
            .UID_BINDING_MISSING, unbound.reason)
        // Binding but no certs presented.
        val nocert = claim(BROWSER_PACKAGE, 1000,
            listOf(BROWSER_PACKAGE), 1000, emptyList())
        assertEquals(CallerTrustReason
            .NO_CERT_PRESENTED, nocert.reason)
        // Binding + wrong cert.
        val wrong = claim(BROWSER_PACKAGE, 1000,
            listOf(BROWSER_PACKAGE), 1000,
            listOf("00".repeat(32)))
        assertEquals(CallerTrustReason.CERT_MISMATCH,
            wrong.reason)
        assertFalse(wrong.trusted)
        // Binding via the package list + the pin.
        val good = claim(BROWSER_PACKAGE, 1000,
            listOf(BROWSER_PACKAGE), 1000,
            listOf(browserCert))
        assertTrue(good.trusted)
        assertEquals(CallerTrustReason
            .FAMILY_CERT_MATCH, good.reason)
        assertEquals(BROWSER_PACKAGE,
            good.app?.packageName)
        // Binding via the owner-UID fallback
        // (Android 11+ visibility filtering).
        val fallback = claim(BROWSER_PACKAGE, 1000,
            emptyList(), 1000, listOf(browserCert))
        assertTrue(fallback.trusted)
    }

    /** The door decision, executed on fabricated
     *  inputs: every drop reason and the one
     *  DEFER_VERIFY. */
    @Test fun receiverDoorDecisionExecutes() {
        fun door(input: ReceiverDoorInput) =
            receiverDoorDecision(input)
        val base = ReceiverDoorInput(
            ReceiverDoorAction.PACKAGE,
            payloadPresent = true, payloadBytes = 500,
            headerParses = true,
            claimedSenderKnown = true,
            attemptsInWindow = 0)
        val ok = door(base)
        assertEquals(ReceiverDoorDecision
            .DEFER_VERIFY, ok.decision)
        assertEquals("door-known-sender", ok.reason)
        val noPayload = door(base.copy(
            payloadPresent = false, payloadBytes = 0))
        assertEquals(ReceiverDoorDecision
            .DROP_SILENTLY, noPayload.decision)
        assertEquals("door-no-payload",
            noPayload.reason)
        assertEquals("door-oversized", door(base.copy(
            payloadBytes =
                DOOR_MAX_PAYLOAD_BYTES + 1)).reason)
        assertEquals("door-malformed", door(base.copy(
            payloadBytes = 8)).reason)
        assertEquals("door-malformed", door(base.copy(
            headerParses = false)).reason)
        assertEquals("door-unknown-sender",
            door(base.copy(claimedSenderKnown = false))
                .reason)
        assertEquals("door-rate-limited",
            door(base.copy(attemptsInWindow = 8))
                .reason)
        // WAKE: a known waker is served; an unknown
        // one is dropped. (This receiver serves no
        // WAKE itself — pinned below — the core
        // decision is still executed here.)
        val wake = door(ReceiverDoorInput(
            ReceiverDoorAction.WAKE,
            claimedSenderKnown = true))
        assertEquals(ReceiverDoorDecision.SERVE,
            wake.decision)
        assertEquals("door-unknown-waker",
            door(ReceiverDoorInput(
                ReceiverDoorAction.WAKE,
                claimedSenderKnown = false)).reason)
    }

    /** F3 ordering pins (labelled — binder order
     *  has no JVM seam): in hello and in prove,
     *  the caller verification now runs BEFORE
     *  the paused gate; and verifiedCaller is
     *  the thin core adapter. */
    @Test fun f3VerifyBeforePausedPins() {
        val sync = src("SyncLauncher.kt")
        val hello = sync.substring(
            sync.indexOf("fun hello(ctx"),
            sync.indexOf("fun prove(ctx"))
        assertTrue(hello.indexOf("verifiedCaller") <
            hello.indexOf("SYNC_REASON_PAUSED"))
        val prove = sync.substring(
            sync.indexOf("fun prove(ctx"))
        val proveBody = prove.substring(0,
            prove.indexOf("val pend"))
        assertTrue(proveBody.indexOf(
            "verifiedCaller") < proveBody.indexOf(
            "SYNC_REASON_PAUSED"))
        assertTrue(sync.contains(
            "verifyFamilyCaller(LAUNCHER_PACKAGE,"))
        assertTrue(sync.contains("CallerClaim("))
    }

    /** Door wiring pins (labelled): the door runs
     *  inside onReceive before goAsync, drops
     *  return before any thread, and wake-only
     *  broadcasts return silently before it. */
    @Test fun receiverDoorWiringPins() {
        val sync = src("SyncLauncher.kt")
        val recv = sync.substring(
            sync.indexOf("class SyncAppReceiver"),
            sync.indexOf("private val doorAttemptLock"))
        assertTrue(recv.indexOf("bookSyncWake") <
            recv.indexOf("receiverDoorDecision"))
        assertTrue(recv.indexOf(
            "receiverDoorDecision") <
            recv.indexOf("goAsync()"))
        assertTrue(recv.contains("DROP_SILENTLY"))
        assertTrue(recv.contains(
            "logSyncAppReject(store,"))
    }

    /** Wipe + backup pins (labelled): both
     *  level-3 paths clear the fleet/rendezvous
     *  state, and every new book_sync key is
     *  classified device-only in Backup.kt. */
    @Test fun wipeAndBackupClassificationPins() {
        val wipe = src("Wipe.kt")
        assertEquals(2, wipe.split(
            "clearFleetSecurityState(store)").size - 1)
        val backup = src("Backup.kt")
        for (key in listOf("syncFleetEvidence",
                "syncFleetNoticeSeen",
                "syncPeerEndpoints",
                "syncRendezvousStatus",
                "syncRendezvousPosted",
                "syncFleetIntegrity"))
            assertTrue("unclassified: $key",
                backup.contains("\"$key\""))
        val fleet = src("FleetSecurityLauncher.kt")
        assertTrue(fleet.contains(
            "fun clearFleetSecurityState"))
    }

    /** v229 fold (S-CORE): the pin moved
     *  0.11.0 -> 0.12.0 when ExtractionCore
     *  landed mid-build; re-oracled here and
     *  in the older pins, disclosed in the
     *  v229 HANDOVER.
     *  v238 (S-CORE-0200): renamed + re-oracled
     *  to the 0.20.0 freeze with the family. */
    @Test fun coreVersionIs0200() {
        assertEquals("0.20.0",
            com.walhsys.bookcore.BookCore.VERSION)
    }
}
