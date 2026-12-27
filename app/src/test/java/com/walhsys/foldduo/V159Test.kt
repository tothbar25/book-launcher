package com.walhsys.foldduo
import com.walhsys.bookcore.sync.SIBLING_FAILURE_FRESH_MS
import com.walhsys.bookcore.sync.SYNC_REVOCATION_CATEGORY
import com.walhsys.bookcore.sync.SiblingLinkStatus
import com.walhsys.bookcore.sync.filterSyncRecords
import com.walhsys.bookcore.sync.parseSiblingLink
import com.walhsys.bookcore.sync.parseSyncRecords
import com.walhsys.bookcore.sync.serialiseRecordForLog
import com.walhsys.bookcore.sync.serialiseSyncRecords
import com.walhsys.bookcore.sync.siblingLinkLabel
import com.walhsys.bookcore.sync.siblingLinkStatus
import com.walhsys.bookcore.sync.withSiblingLink

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v159 communicator status, Intent Profile,
 *  stolen-device revoke, master-key step-up. */
class V159Test {

    // ---- Sibling link status ----

    @Test fun statusPerSibling() {
        // v160 one-truth derivation (full matrix in
        // V160Test): live only joined+lastVerifiedAt,
        // couldnt only on a fresh probe failure.
        val now = 1_000_000L
        fun st(installed: Boolean = true,
               verified: Boolean = true,
               joined: Boolean = false,
               syncOn: Boolean = true,
               lastVerifiedAt: Long = 0L,
               outcome: String = "",
               reason: String = "",
               probeAt: Long = 0L) = siblingLinkStatus(
            installed, verified, joined, syncOn,
            lastVerifiedAt, outcome, reason, probeAt,
            now)
        assertEquals(SiblingLinkStatus.NOT_INSTALLED,
            st(installed = false))
        // Installed impostor / wrong cert.
        assertEquals(SiblingLinkStatus.COULDNT_VERIFY,
            st(verified = false))
        // Joined alone (stale/legacy record, no
        // verified exchange stamp) is NOT live.
        assertEquals(SiblingLinkStatus.CONNECTING,
            st(joined = true))
        assertEquals(SiblingLinkStatus.CONNECTED_LIVE,
            st(joined = true, lastVerifiedAt = now - 1000,
                outcome = "live", probeAt = now - 1000))
        assertEquals(SiblingLinkStatus.PAUSED,
            st(joined = true, lastVerifiedAt = now,
                syncOn = false))
        assertEquals(SiblingLinkStatus.PAUSED,
            st(outcome = "failed", reason = "paused",
                probeAt = now - 1000))
        assertEquals(SiblingLinkStatus.COULDNT_VERIFY,
            st(outcome = "failed",
                reason = "proof-failed",
                probeAt = now - 1000))
        // Stale failure expires: never sticky.
        assertEquals(SiblingLinkStatus.CONNECTING,
            st(outcome = "failed",
                reason = "proof-failed",
                probeAt = now -
                    SIBLING_FAILURE_FRESH_MS - 1))
        assertEquals(SiblingLinkStatus.CONNECTING, st())
        assertEquals("Connected \u00b7 live",
            siblingLinkLabel(
                SiblingLinkStatus.CONNECTED_LIVE))
        assertEquals("Couldn't verify",
            siblingLinkLabel(
                SiblingLinkStatus.COULDNT_VERIFY))
    }

    @Test fun siblingLinkStoreRoundTrip() {
        var text = withSiblingLink("", "a.b", "live",
            "", 100)
        text = withSiblingLink(text, "c.d",
            "couldnt-verify", "unverified", 200)
        text = withSiblingLink(text, "a.b",
            "connecting", "", 300)
        assertEquals(Triple("connecting", "", 300L),
            parseSiblingLink(text, "a.b"))
        assertEquals(
            Triple("couldnt-verify", "unverified",
                200L),
            parseSiblingLink(text, "c.d"))
        assertEquals(Triple("", "", 0L),
            parseSiblingLink(text, "x.y"))
    }

    // ---- Intent Profile ----

    // v160: the v159 plaintext-field record is now
    // the legacy migration form only (id "profile");
    // canonical records are ciphertext-only and are
    // covered in V160Test.
    private fun profileRecord(at: Long,
            fields: Map<String, String>,
            deleted: Boolean = false) = SyncRecord(
        INTENT_PROFILE_CATEGORY,
        INTENT_PROFILE_LEGACY_ID,
        at, deleted, fields)

    @Test fun profileFilterAllowlist() {
        // Canonical: only v/ct/wraps survive; any
        // plaintext field is stripped by the filter.
        val clean = filterSyncRecords(listOf(
            SyncRecord(INTENT_PROFILE_CATEGORY,
                INTENT_PROFILE_ID, 10, false,
                mapOf("v" to "1", "ct" to "a.b",
                    "wraps" to "d=w", "name" to "A",
                    "email" to "a@b.c",
                    "password" to "x"))))
        assertEquals(setOf("v", "ct", "wraps"),
            clean[0].fields.keys)
        // Legacy category: ciphertext fields only.
        val legacyCat = filterSyncRecords(listOf(
            SyncRecord(INTENT_PROFILE_LEGACY_CATEGORY,
                INTENT_PROFILE_ID, 10, false,
                mapOf("v" to "1", "ct" to "a.b",
                    "wraps" to "d=w", "name" to "A"))))
        assertEquals(setOf("v", "ct", "wraps"),
            legacyCat[0].fields.keys)
        // Legacy plaintext migration record: plain
        // fields survive the receive filter (consume
        // once, never publish/store-forward).
        val legacyPlain = filterSyncRecords(listOf(
            profileRecord(10, mapOf(
                "name" to "A", "email" to "a@b.c",
                "password" to "x", "notes" to "y",
                "homeAddress" to "1 Street"))))
        assertEquals(setOf("name", "email",
            "homeAddress"), legacyPlain[0].fields.keys)
        assertEquals(INTENT_PROFILE_CATEGORY,
            SyncCategory.INTENT_PROFILE.id)
        assertEquals("intent-profile",
            INTENT_PROFILE_ID)
    }

    @Test fun profileValidationRefusesWhole() {
        assertNull(intentProfileFromRecord(
            profileRecord(10, mapOf(
                "name" to "A", "secret" to "x"))))
        assertNull(intentProfileFromRecord(
            profileRecord(10, mapOf(
                "name" to "x".repeat(301)))))
        assertNull(intentProfileFromRecord(
            SyncRecord(INTENT_PROFILE_CATEGORY,
                "other", 10, false,
                mapOf("name" to "A"))))
        // Canonical id with plaintext fields is not
        // a valid profile record any more.
        assertNull(intentProfileFromRecord(
            SyncRecord(INTENT_PROFILE_CATEGORY,
                INTENT_PROFILE_ID, 10, false,
                mapOf("name" to "A"))))
        val p = intentProfileFromRecord(
            profileRecord(10, mapOf(
                "name" to " A ", "phone" to "123")))
        assertEquals("A", p!!.name)
        assertEquals(listOf("name", "phone"),
            p.presentFields)
    }

    @Test fun profileLwwAndTombstone() {
        val v1 = applyIntentProfileRecord(
            IntentProfileState(),
            profileRecord(10, mapOf("name" to "A")))
        assertEquals("A", v1.profile!!.name)
        // Older never overwrites.
        assertEquals("A", applyIntentProfileRecord(v1,
            profileRecord(5, mapOf("name" to "B")))
            .profile!!.name)
        // Newer wins; newer tombstone clears and
        // keeps its stamp, so an older record cannot
        // resurrect the profile afterwards.
        val v2 = applyIntentProfileRecord(v1,
            profileRecord(20, mapOf("name" to "B")))
        assertEquals("B", v2.profile!!.name)
        val cleared = applyIntentProfileRecord(v2,
            SyncRecord(INTENT_PROFILE_CATEGORY,
                INTENT_PROFILE_ID, 30,
                deleted = true))
        assertNull(cleared.profile)
        assertEquals(30L, cleared.updatedAt)
        assertNull(applyIntentProfileRecord(cleared,
            profileRecord(25, mapOf("name" to "C")))
            .profile)
    }

    @Test fun profileSuggestionsAndMasking() {
        val p = AutofillProfile(name = "Barney T",
            homeAddress = "1 Street, Poole",
            phone = "+44 7000 000123",
            email = "barney@example.com",
            updatedAt = 10)
        assertEquals(4,
            intentProfileSuggestions(p, "").size)
        assertEquals(listOf("homeAddress"),
            intentProfileSuggestions(p, "home")
                .map { it.field })
        assertEquals(listOf("phone"),
            intentProfileSuggestions(p, "mobile")
                .map { it.field })
        assertEquals(listOf("email"),
            intentProfileSuggestions(p, "example")
                .map { it.field })
        assertTrue(intentProfileSuggestions(null, "")
            .isEmpty())
        assertEquals("b•••@example.com",
            maskProfileValue("email",
                "barney@example.com"))
        assertEquals("•••23",
            maskProfileValue("phone",
                "+44 7000 000123"))
        assertFalse(maskProfileValue("homeAddress",
            "1 Street").contains("Street"))
    }

    @Test fun profileSerialisationRoundTrip() {
        val p = AutofillProfile(name = "A",
            workAddress = "2 Road", updatedAt = 42)
        // Vault serialisation (inside ct / at rest):
        // empty fields are empty tokens.
        val plain = serialiseIntentProfilePlain(p)
        assertTrue(plain.startsWith("1 "))
        assertTrue(plain.contains("  "))
        assertEquals(p, parseIntentProfilePlain(plain))
        // v159 at-rest blob shape still loads: a
        // serialised legacy plaintext record.
        val legacyLine = serialiseSyncRecords(
            listOf(profileRecord(42, mapOf(
                "name" to "A",
                "workAddress" to "2 Road"))))
        val back = parseSyncRecords(legacyLine)
            ?.firstOrNull()
            ?.let { intentProfileFromLegacyRecord(it) }
        assertEquals(p, back)
    }

    // ---- Revocation / step-up ----

    @Test fun revocationRejectsLaterUpdatesOnly() {
        val target = SyncIdentity("Phone",
            "c2ln", "YWdyZWU=")
        val rec = revocationRecord(target, 1000)
        assertEquals(SYNC_REVOCATION_CATEGORY,
            rec.category)
        assertEquals(target.deviceId, rec.id)
        val revs = revocationsFromRecords(listOf(rec))
        assertTrue(isDeviceRevoked(target, revs))
        assertFalse(revocationRejects(
            target.deviceId, 999,
            "browser.bookmarks", revs))
        assertTrue(revocationRejects(
            target.deviceId, 1001,
            "browser.bookmarks", revs))
        // Revocation + wipe always travel.
        assertFalse(revocationRejects(
            target.deviceId, 2000,
            SYNC_REVOCATION_CATEGORY, revs))
        assertFalse(revocationRejects(
            target.deviceId, 2000,
            SyncCategory.WIPE.id, revs))
        // Other devices unaffected.
        assertFalse(revocationRejects(
            "someone-else", 2000,
            "browser.bookmarks", revs))
        // Earliest revocation wins.
        val later = revocationRecord(target, 5000)
        assertEquals(1000L, revocationsFromRecords(
            listOf(later, rec))[target.deviceId]!!
            .revokedAt)
    }

    @Test fun revocationLineSurvivesStoreShape() {
        val target = SyncIdentity("Phone",
            "c2ln", "YWdyZWU=")
        val line = serialiseRecordForLog(
            revocationRecord(target, 1000))
        val back = parseSyncRecords(line)!!.single()
        assertEquals(SYNC_REVOCATION_CATEGORY,
            back.category)
        assertEquals("1000", back.fields["revokedAt"])
    }

    @Test fun stepUpAlwaysFresh() {
        for (a in StepUpAction.values())
            assertTrue(stepUpRequired(a))
        assertEquals(0L, STEP_UP_FRESHNESS_MS)
    }

    // v222: RENAMED + RE-ORACLED from
    // profileWipesWithSettingsNotLearned
    // (disclosed in the v222 HANDOVER): the
    // canonical WipeCat table moves the Intent
    // Profile namespaces from SETTINGS to
    // LEARNED — a learned wipe now covers the
    // profile, a settings wipe no longer does.
    // The §15 fixture records the same delta.
    @Test fun profileWipesWithLearnedNotSettings() {
        assertTrue(INTENT_PROFILE_CATEGORY in
            wipeNamespacesFor(setOf("learned")))
        assertTrue(INTENT_PROFILE_CATEGORY in
            wipeNamespacesFor(setOf("everything")))
        assertFalse(INTENT_PROFILE_CATEGORY in
            wipeNamespacesFor(setOf("settings")))
        // Legacy category wipes with it (v160).
        assertTrue(INTENT_PROFILE_LEGACY_CATEGORY in
            wipeNamespacesFor(setOf("learned")))
        assertFalse(INTENT_PROFILE_LEGACY_CATEGORY in
            wipeNamespacesFor(setOf("settings")))
    }

    @Test fun capsuleBaselineUntouched() {
        // v158 exact-window guard still holds.
        assertEquals(Triple(1f, 1f, 0f),
            capsuleExactWindowDimsDp(
                CapsuleWindowKind.Hidden, 90f, 132f,
                359f, 0f, 700f, 0f, 0f, 411f, 900f))
    }
}
