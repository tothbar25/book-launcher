package com.walhsys.foldduo
import com.walhsys.bookcore.sync.dedupeRejectLog
import com.walhsys.bookcore.sync.filterSyncRecords
import com.walhsys.bookcore.sync.joinBackoffActive
import com.walhsys.bookcore.sync.joinBackoffMs
import com.walhsys.bookcore.sync.syncRefusalLabel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v156: settings taxonomy (sync + your data in
 *  the Intent Engine menu, pointers, no duplicates)
 *  + Wipe my data epoch core (sync-protocol §15). */
class V156Test {
    // v205 Step 5: expandedTouchRegionIsCardColumnOnly removed with
    // the buried geometry stack (its subject
    // functions are deleted; see the tombstone
    // in IslandOverlay.kt). Live cases stand.

    @Test fun taxonomySyncDataInIntentMenu() {
        val privacy = settingsTop("privacy")!!
        assertEquals(
            listOf("wipe", "intent", "learning",
                "locked"),
            privacy.leaves.map { it.id })
        // Old paths point at the Intent page.
        for (path in listOf("sync", "data",
                "privacy/sync", "privacy/data"))
            assertEquals(path, "privacy" to "intent",
                resolveSettingsPath(path))
        assertEquals("privacy" to "wipe",
            resolveSettingsPath("wipe"))
        assertEquals("privacy" to "wipe",
            resolveSettingsPath("privacy/wipe"))
        // No duplicate sync/data leaves anywhere.
        val all = settingsTree.flatMap { it.leaves }
        assertTrue(all.none { it.id == "sync" })
        assertTrue(all.none { it.id == "data" })
    }

    @Test fun wipeDiscoverableInDescribeSearch() {
        for (q in listOf("wipe my data",
                "delete everything", "forget me")) {
            val hits = describeDeepSettings(q)
            assertTrue(q, hits.any {
                it.setting.route == "privacy/wipe" })
        }
        val top = describeDeepSettings("wipe my data")
            .first()
        assertEquals("privacy/wipe", top.setting.route)
    }

    @Test fun levelCategoriesSelectivity() {
        // Level 1: learned only, passwords/2FA never
        // silently bundled.
        assertEquals(setOf("learned"),
            wipeLevelCategories(1,
                setOf("passwords", "twofa")))
        // Level 2: exactly the ticked known tokens.
        assertEquals(setOf("bookmarks", "notes"),
            wipeLevelCategories(2,
                setOf("bookmarks", "notes", "bogus")))
        // Level 3: all + everything marker.
        val all = wipeLevelCategories(3, emptySet())
        assertTrue(all.containsAll(WIPE_CATEGORY_TOKENS))
        assertTrue("everything" in all)
    }

    @Test fun epochRoundTripsAndValidates() {
        val epoch = newWipeEpoch(2,
            setOf("learned", "passwords"),
            1_700_000_000_000L, "aabbcc")
        val record = wipeEpochRecord(epoch)
        assertEquals("shared.wipe", record.category)
        assertEquals(epoch, parseWipeEpoch(record))
        // Filter keeps exactly the epoch fields.
        val filtered = filterSyncRecords(
            listOf(record)).single()
        assertEquals(record.fields, filtered.fields)
        // Unknown token refused whole.
        val bad = record.copy(fields = record.fields +
            ("categories" to "learned,bogus"))
        assertNull(parseWipeEpoch(bad))
        // Level/marker mismatch refused.
        val mismatch = wipeEpochRecord(
            newWipeEpoch(3, emptySet(), 5L, "x"))
            .let { it.copy(fields = it.fields +
                ("level" to "2")) }
        assertNull(parseWipeEpoch(mismatch))
        val level1Bad = wipeEpochRecord(epoch)
            .let { it.copy(fields = it.fields +
                ("level" to "1")) }
        // v222 RE-ORACLE (disclosed in the v222
        // HANDOVER): v221's local parse refused
        // this (its L1 == {learned} rule); the
        // fleet-wide core parse binds level only
        // to the everything marker (pinned above
        // by `mismatch`), so an L1 epoch naming
        // learned+passwords parses — the same
        // named delta as the §15 fixture's
        // parse.l1-extra case.
        val parsedL1 = parseWipeEpoch(level1Bad)
        assertEquals(1, parsedL1?.level)
        assertEquals(epoch.categories,
            parsedL1?.categories)
    }

    @Test fun tombstonesPerNamespace() {
        val epoch = newWipeEpoch(1, emptySet(),
            1000L, "ff")
        val tombs = wipeTombstones(epoch)
        // v222 RE-ORACLE (disclosed in the v222
        // HANDOVER): the canonical WipeCat table
        // puts the Intent Profile namespaces
        // under LEARNED (v221's local table had
        // them under SETTINGS), so a learned
        // epoch's tombstones cover the profile
        // too — the §15 fixture's named delta.
        assertEquals(
            setOf("shared.intent.concepts",
                "browser.suggestions",
                "launcher.suggestions",
                "shared.intent.profile",
                "shared.profile"),
            tombs.map { it.category }.toSet())
        assertTrue(tombs.all { it.deleted &&
            it.id == "wipe:${epoch.id}" &&
            it.updatedAt == 1000L })
    }

    @Test fun staleGuardRejectsPreWipeOnly() {
        val epoch = newWipeEpoch(1, emptySet(),
            1000L, "ff")
        fun rec(cat: String, at: Long,
                deleted: Boolean = false) =
            SyncRecord(cat, "r$at", at, deleted)
        // Pre-wipe and at-epoch data never resurrect.
        assertTrue(wipeRejectsRecord(
            rec("browser.suggestions", 999L),
            listOf(epoch)))
        assertTrue(wipeRejectsRecord(
            rec("launcher.suggestions", 1000L),
            listOf(epoch)))
        // Genuinely new data lands normally.
        assertFalse(wipeRejectsRecord(
            rec("browser.suggestions", 1001L),
            listOf(epoch)))
        // Tombstones and epochs always travel.
        assertFalse(wipeRejectsRecord(
            rec("browser.suggestions", 1L, true),
            listOf(epoch)))
        assertFalse(wipeRejectsRecord(
            wipeEpochRecord(epoch), listOf(epoch)))
        // Unwiped namespace untouched.
        assertFalse(wipeRejectsRecord(
            rec("browser.bookmarks", 1L),
            listOf(epoch)))
    }

    @Test fun namespaceMappingMatchesProtocol() {
        assertEquals(setOf("shared.passwords"),
            wipeNamespacesFor(setOf("passwords")))
        assertEquals(setOf("shared.twofa"),
            wipeNamespacesFor(setOf("twofa")))
        assertEquals(setOf("browser.reading"),
            wipeNamespacesFor(setOf("notes")))
        assertTrue(wipeNamespacesFor(
            setOf("everything")).containsAll(
            listOf("browser.bookmarks",
                "browser.history", "browser.tabs",
                "browser.settings", "browser.media",
                "shared.passwords", "shared.twofa")))
    }

    @Test fun wipeKeysClassifiedDeviceOnly() {
        for (key in listOf("syncWipeEpochs",
                "syncWipeStatus")) {
            assertEquals(BackupKeyClass.DEVICE,
                classifyBackupKey(key))
            assertFalse(backupKeyAllowed(key))
        }
    }

    @Test fun joinBackoffAndRejectDedupe() {
        assertEquals(0L, joinBackoffMs(0))
        assertEquals(60_000L, joinBackoffMs(1))
        assertEquals(3_600_000L, joinBackoffMs(9))
        assertTrue(joinBackoffActive(1, 1000L, 2000L))
        assertFalse(joinBackoffActive(1, 1000L,
            1000L + 60_000L))
        assertFalse(joinBackoffActive(0, 1000L, 2000L))
        val log = dedupeRejectLog(
            "1 — rejected: x\n2 — rejected: y",
            "rejected: x", "3")
        assertEquals(
            "3 — rejected: x\n2 — rejected: y", log)
        assertEquals(BackupKeyClass.DEVICE,
            classifyBackupKey("syncJoinBackoff"))
    }

    @Test fun refusalLabelsPlain() {
        // v160: plain reason code always visible.
        assertTrue(syncRefusalLabel("Boo(k) Browser",
            "paused").contains("paused in"))
        assertTrue(syncRefusalLabel("Boo(k) Browser",
            "paused").contains("(paused)"))
        assertTrue(syncRefusalLabel("Boo(k) Browser",
            "unverified").contains("updating both"))
        assertTrue(syncRefusalLabel("Boo(k) Browser",
            "unverified").contains("(cert-mismatch)"))
        assertTrue(syncRefusalLabel("X",
            "proof-failed").contains("(proof-failed)"))
        assertTrue(syncRefusalLabel("X", "")
            .contains("(no-answer)"))
        assertTrue(syncRefusalLabel("X", "timeout")
            .contains("(timeout)"))
    }

    
    @Test fun versionBumped() {
        // Later builds supersede the version pin;
        // >= pattern like every other version test.
        assertTrue(CURRENT_VERSION_CODE >= 163)
        assertTrue(changelogEntries.any {
            it.version == "0.157.0" && it.code == 163 })
        assertNotNull(settingsLeaf("privacy", "wipe"))
    }
}
