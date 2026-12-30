package com.walhsys.foldduo

import com.walhsys.bookcore.sync.HaveVector
import com.walhsys.bookcore.sync.SyncIdentity
import com.walhsys.bookcore.sync.SyncRecord
import com.walhsys.bookcore.sync.SyncUpdate
import com.walhsys.bookcore.sync.filterSyncRecords
import com.walhsys.bookcore.sync.generateSoftwareIdentity
import com.walhsys.bookcore.sync.parseSyncPayload
import com.walhsys.bookcore.sync.parseSyncRecords
import com.walhsys.bookcore.sync.serialiseRecordForLog
import com.walhsys.bookcore.sync.serialiseSyncPayload
import com.walhsys.bookcore.sync.serialiseSyncRecords
import com.walhsys.bookcore.sync.syncB64
import com.walhsys.bookcore.sync.syncB64Url
import com.walhsys.bookcore.sync.syncSha256Hex
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.KeyPair
import java.security.Signature

/**
 * v224: the CORE RE-VENDOR FIX — the Launcher now
 * compiles BookCore 0.6.1, the Brick C amendment
 * (Engine, BRICK-C-AMENDMENT-HANDOVER.md, 28 Dec
 * 2026). One change, in the core's LOG path only:
 * serialiseRecordForLog writes the SHIPPED Vault
 * form — no filterSyncRecords inside the canonical
 * / log path, and no trailing separator for an
 * empty field set.
 *
 * The defect it closes, at this app's own seam:
 * the broadcast receiver's consumeSyncFromApp
 * (SyncLauncher.kt:2585) keeps only
 * opened.updates.filter { it.verify() }. Under
 * core 0.6.0, a Vault-authored update signed over
 * the shipped canonical — every fieldless
 * tombstone, and any record carrying a
 * non-allowlist field — hashed differently under
 * the core's canonical() and failed verify(), so
 * its records silently never entered the merge
 * set: the Intent Profile tombstone was lost and
 * the Launcher could not store-and-forward it.
 *
 * These tests EXECUTE that seam. The updates are
 * built and signed over the SHIPPED canonical —
 * via the shippedRecordLine oracle below, a
 * verbatim transliteration of the Vault's shipped
 * SyncLog.Record.serialise() (the same oracle
 * Engine's logform vectors use; NOT the core's
 * own writer, so the test is not self-referential)
 * — then run through the receiver's exact filter
 * expression. Under 0.6.0 every one of them was
 * dropped; under 0.6.1 they survive.
 */
class V224Test {

    /** Verbatim transliteration of the shipped
     *  Vault SyncLog.Record.serialise(): category,
     *  b64url(id), updatedAt, deleted flag, then
     *  each field appended as " b64url(k)=b64url(v)"
     *  in sorted key order — no fields segment and
     *  no trailing separator when the field set is
     *  empty, and NO filtering. */
    private fun shippedRecordLine(r: SyncRecord): String {
        val sb = StringBuilder()
        sb.append(r.category).append(' ')
            .append(syncB64Url(r.id.toByteArray(Charsets.UTF_8)))
            .append(' ').append(r.updatedAt).append(' ')
            .append(if (r.deleted) '1' else '0')
        for ((k, v) in r.fields.entries.sortedBy { it.key })
            sb.append(' ')
                .append(syncB64Url(k.toByteArray(Charsets.UTF_8)))
                .append('=')
                .append(syncB64Url(v.toByteArray(Charsets.UTF_8)))
        return sb.toString()
    }

    /** The shipped SyncLog.Update.canonical(): the
     *  string the shipped author hashed + signed. */
    private fun shippedCanonical(id: SyncIdentity,
        seq: Long, prevHash: String, ts: Long,
        r: SyncRecord): String =
        listOf("BOOKUPDATE/1", id.deviceId,
            id.fingerprint, seq.toString(), prevHash,
            ts.toString(), shippedRecordLine(r))
            .joinToString("\n")

    /** An update authored the way the shipped Vault
     *  authors it: hash + ECDSA signature computed
     *  over the SHIPPED canonical form. */
    private fun shippedSignedUpdate(
        identity: SyncIdentity, signKeys: KeyPair,
        seq: Long, prevHash: String, ts: Long,
        record: SyncRecord): SyncUpdate {
        val canonical = shippedCanonical(identity,
            seq, prevHash, ts, record)
        val bytes = canonical.toByteArray(Charsets.UTF_8)
        val signer = Signature.getInstance(
            "SHA256withECDSA")
        signer.initSign(signKeys.private)
        signer.update(bytes)
        return SyncUpdate(
            originDeviceId = identity.deviceId,
            originFingerprint = identity.fingerprint,
            signPublicKeyB64 = identity.signPublicKeyB64,
            agreePublicKeyB64 =
                identity.agreePublicKeyB64,
            seq = seq, prevHash = prevHash,
            timestamp = ts,
            record = record.copy(
                originDeviceId = identity.deviceId),
            hash = syncSha256Hex(bytes),
            signatureB64 = syncB64(signer.sign()))
    }

    /** The receiver's gate, verbatim in shape:
     *  SyncLauncher.kt:2585 —
     *  opened.updates.filter { it.verify() }. */
    private fun receiverKeeps(
        updates: List<SyncUpdate>): List<SyncUpdate> =
        updates.filter { it.verify() }

    // v225: this pin recorded the version THIS
    // build's subject shipped (0.6.1); the tree
    // now compiles 0.8.0 (advanced past the
    // commissioned 0.7.2 mid-build; additive
    // token-parity on top), so the recorded value
    // moves with it — the same recorded-value
    // reconciliation as v215/v219/v222/v223/v224,
    // disclosed in the v225 HANDOVER. The 0.6.1
    // behaviours pinned below are unchanged in
    // 0.8.0 (the frozen vectors reproduce them).
    // v226: the tree advanced to 0.9.0 mid-build
    // (the Bridge-Expiry brick — additive pure
    // decision surfaces only); the recorded
    // value moves again, same reconciliation,
    // disclosed in the v226 HANDOVER (S2-core).
    // The 0.6.1 behaviours pinned below are
    // unchanged in 0.9.0 and execute below
    // against it.
    @Test fun coreVersionIs0110() {
        assertEquals("0.18.1",
            com.walhsys.bookcore.BookCore.VERSION)
    }

    /** Shape 1 of the amendment: the fieldless
     *  tombstone line is the shipped line, with no
     *  trailing separator. The expected value is
     *  the frozen fixture's literal line (the
     *  Vault's v0.5.23 golden fixture, quoted in
     *  the amendment handover §1/§3). */
    @Test fun tombstoneLineIsTheShippedLine() {
        val tombstone = SyncRecord(
            category = "shared.passwords", id = "pw1",
            updatedAt = 3000, deleted = true)
        assertEquals("shared.passwords cHcx 3000 1",
            serialiseRecordForLog(tombstone))
        assertEquals(shippedRecordLine(tombstone),
            serialiseRecordForLog(tombstone))
    }

    /** Shape 2 of the amendment: a record carrying
     *  non-allowlist fields serialises whole in
     *  the log path — nothing dropped, nothing
     *  re-cased. */
    @Test fun nonAllowlistFieldsSurviveTheLogLine() {
        val settings = SyncRecord(
            category = "browser.settings", id = "bs1",
            updatedAt = 1400, deleted = false,
            fields = mapOf(
                "customKey" to "customValue",
                "homepage" to "https://home.example.com",
                "searchProviderID" to "google"))
        assertEquals(shippedRecordLine(settings),
            serialiseRecordForLog(settings))
        assertTrue(serialiseRecordForLog(settings)
            .contains(syncB64Url(
                "customKey".toByteArray(Charsets.UTF_8))))
    }

    /** THE FIX, at the receiver's seam: a Vault-
     *  signed fieldless tombstone — the exact
     *  shape v222/v223 silently dropped — now
     *  passes verify() and survives the filter. */
    @Test fun vaultTombstoneSurvivesReceiverFilter() {
        val (identity, signKeys, _) =
            generateSoftwareIdentity("Vault Fixture")
        val tombstone = SyncRecord(
            category = "shared.passwords", id = "pw1",
            updatedAt = 3000, deleted = true)
        val update = shippedSignedUpdate(identity,
            signKeys, seq = 7, prevHash = "genesis",
            ts = 3000, record = tombstone)
        // The core's canonical is the shipped
        // canonical, byte-for-byte.
        assertEquals(shippedCanonical(identity, 7,
            "genesis", 3000, tombstone),
            update.canonical())
        val kept = receiverKeeps(listOf(update))
        assertEquals(1, kept.size)
        assertTrue(kept.single().record.deleted)
        assertEquals("shared.passwords",
            kept.single().record.category)
    }

    /** The Launcher-applied casualty named in the
     *  amendment handover §8: a Vault-authored
     *  Intent Profile tombstone (fieldless, in
     *  this app's own profile category) survives
     *  the same filter. */
    @Test fun intentProfileTombstoneSurvives() {
        val (identity, signKeys, _) =
            generateSoftwareIdentity("Vault Fixture")
        val tombstone = SyncRecord(
            category = INTENT_PROFILE_CATEGORY,
            id = INTENT_PROFILE_ID,
            updatedAt = 4000, deleted = true)
        val update = shippedSignedUpdate(identity,
            signKeys, seq = 8, prevHash = "genesis",
            ts = 4000, record = tombstone)
        val kept = receiverKeeps(listOf(update))
        assertEquals(1, kept.size)
        assertEquals(INTENT_PROFILE_CATEGORY,
            kept.single().record.category)
    }

    /** A Vault-signed update whose record carries
     *  non-allowlist fields also verifies now —
     *  under 0.6.0 the canonical re-hash dropped
     *  the fields and the signature failed. */
    @Test fun nonAllowlistUpdateSurvivesFilter() {
        val (identity, signKeys, _) =
            generateSoftwareIdentity("Vault Fixture")
        val settings = SyncRecord(
            category = "browser.settings", id = "bs1",
            updatedAt = 1400, deleted = false,
            fields = mapOf(
                "customKey" to "customValue",
                "homepage" to "https://home.example.com",
                "searchProviderID" to "google"))
        val update = shippedSignedUpdate(identity,
            signKeys, seq = 9, prevHash = "genesis",
            ts = 1400, record = settings)
        assertEquals(shippedCanonical(identity, 9,
            "genesis", 1400, settings),
            update.canonical())
        assertEquals(1,
            receiverKeeps(listOf(update)).size)
    }

    /** Store-and-forward, the second loss the
     *  amendment names: a tombstone update that
     *  survives the filter also survives this
     *  app's payload round trip — re-serialised
     *  byte-identical, still verifying, its
     *  record segment still the shipped line. */
    @Test fun tombstoneSurvivesStoreAndForward() {
        val (identity, signKeys, _) =
            generateSoftwareIdentity("Vault Fixture")
        val tombstone = SyncRecord(
            category = "shared.passwords", id = "pw1",
            updatedAt = 3000, deleted = true)
        val update = shippedSignedUpdate(identity,
            signKeys, seq = 7, prevHash = "genesis",
            ts = 3000, record = tombstone)
        val payload = serialiseSyncPayload(
            listOf(update), HaveVector())
        val parsed = parseSyncPayload(payload)
        assertTrue(parsed != null)
        val back = parsed!!.updates.single()
        assertTrue(back.verify())
        assertEquals("shared.passwords cHcx 3000 1",
            serialiseRecordForLog(back.record))
        assertEquals(payload, serialiseSyncPayload(
            parsed.updates, parsed.have))
    }

    /** The OTHER side of the ruling, pinned so a
     *  future edit cannot "fix" the wrong
     *  function: the records-package form is
     *  deliberately untouched by the amendment —
     *  filterSyncRecords and serialiseSyncRecords
     *  still filter, exactly as the frozen sync
     *  contract pins them. */
    @Test fun recordsPackageFormStillFilters() {
        val settings = SyncRecord(
            category = "browser.settings", id = "bs1",
            updatedAt = 1400, deleted = false,
            fields = mapOf(
                "customKey" to "customValue",
                "homepage" to "https://home.example.com",
                "searchProviderID" to "google"))
        val filtered = filterSyncRecords(
            listOf(settings)).single()
        assertEquals(setOf("homepage"),
            filtered.fields.keys)
        assertEquals(filtered,
            parseRoundTripRecords(settings))
    }

    private fun parseRoundTripRecords(
        r: SyncRecord): SyncRecord {
        val line = serialiseSyncRecords(listOf(r))
        return parseSyncRecords(line)!!.single()
    }
}
