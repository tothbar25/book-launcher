package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v136 export hardening: allowlist classification,
 * selective import, widget placeholder manifest.
 * Format stays 1 (optional "widgets" field), so
 * v130–v135 files import and older builds read new
 * files.
 */
class V136ExportTest {

    @Test fun everyKnownKeyIsClassified() {
        assertEquals(112, BACKUP_EXPORT_KEYS.size) // +5 v215 (theme parity x4, predictive switch), +2 v216 (Intent Search choices)
        assertEquals(19, BACKUP_LEARNED_KEYS.size) // +4 v215 learning snapshot + predictive scoreboard
        assertEquals(5, BACKUP_SECRET_KEYS.size) // +1 v159 profile key alias
        assertEquals(13, BACKUP_GEOMETRY_KEYS.size)
        assertEquals(96, BACKUP_DEVICE_KEYS.size) // +6 v148 weather, +14 v153 sync, +2 v155 sync, +3 v156 wipe/backoff, +2 v157 gesture stats, +5 v159 profile/link/revocation, +1 v160 link version, +4 v215 learning origin + adopted provider, +11 v216 crash ring + §15/undo sync state, +1 v223 cross-promo shown-once flag, +6 v228 sync fleet evidence/notice/integrity + rendezvous posted/status + peer endpoints, +2 v230 feedback updates + search cooldowns, +6 v232 place-card store, +1 v236 place-card reconcile outcome, +1 v237 discovery cert cache, +10 v238 weather adapter (toggle + adapter store), +3 v239 glance core-form cache (the six v148 keys stay classified — the migrated load still names them to delete them)
        assertEquals(245, BACKUP_KNOWN_KEYS.size) // +13 v215, +13 v216, +1 v223, +6 v228, +2 v230, +6 v232, +1 v236, +1 v237, +10 v238, +3 v239 glance core-form cache
        // Classes are disjoint (sizes add up).
        assertEquals(BACKUP_KNOWN_KEYS.size,
            BACKUP_EXPORT_KEYS.size +
                BACKUP_LEARNED_KEYS.size +
                BACKUP_SECRET_KEYS.size +
                BACKUP_GEOMETRY_KEYS.size +
                BACKUP_DEVICE_KEYS.size)
        for (key in BACKUP_KNOWN_KEYS)
            assertNotNull(key, classifyBackupKey(key))
        for (key in BACKUP_EXPORT_KEYS.keys) {
            assertEquals(key, BackupKeyClass.EXPORT,
                classifyBackupKey(key))
            assertTrue(key, backupKeyAllowed(key))
            assertNotNull(key, sectionForKey(key))
        }
        for (key in BACKUP_EXCLUDED_KEYS) {
            assertFalse(key, backupKeyAllowed(key))
            assertNull(key, sectionForKey(key))
        }
    }

    /**
     * Completeness guard: re-run the v136 audit scan
     * over the main sources. A new pref key that is
     * not classified in Backup.kt fails here instead
     * of silently becoming exportable.
     */
    @Test fun sourceScanFindsNoUnclassifiedPrefKey() {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        assertTrue("source dir found: " +
            dir.absolutePath, dir.isDirectory)
        // Literal first argument of a prefs access.
        val access = Regex(
            """\.(?:getBoolean|getInt|getLong|getFloat|""" +
            """getString|getStringSet|putBoolean|""" +
            """putInt|putLong|putFloat|putString|""" +
            """putStringSet|remove|contains)\(\s*""" +
            """"([A-Za-z][A-Za-z0-9_]*)"""")
        // Constant keys (IntentStore, CrashGuard).
        val constKey = Regex(
            """const val [A-Z_]*KEY[A-Z_]*\s*=\s*""" +
            """"([A-Za-z][A-Za-z0-9_]*)"""")
        // Quoted identifiers in SafeActivity.kt are
        // the PrefsGuard type sets (legacy keys).
        val quoted = Regex(
            """"([A-Za-z][A-Za-z0-9_]*)"""")
        // Scanned literals that are not pref keys:
        // Settings.Secure value, notification template,
        // weather JSON field, model/creator substrings,
        // a dismissed-notification test key, and
        // SafeActivity file/mode words.
        val notPrefKeys = setOf(
            "GestureAccessibilityService", "MediaStyle",
            "alarm", "clock", "flip", "fold", "test",
            "weather_code", "foldduo", "off",
            "quarantine", "shared_prefs", "system",
            // v152: reflective Region-field name
            // substring in IslandOverlay.kt.
            "region")
        val unclassified = sortedSetOf<String>()
        dir.listFiles { f -> f.extension == "kt" }
            ?.filter { it.name != "Backup.kt" }
            ?.forEach { f ->
                val text = f.readText()
                val found = mutableSetOf<String>()
                access.findAll(text).forEach {
                    found += it.groupValues[1] }
                constKey.findAll(text).forEach {
                    found += it.groupValues[1] }
                if (f.name == "SafeActivity.kt")
                    quoted.findAll(text).forEach {
                        found += it.groupValues[1] }
                for (key in found)
                    if (key !in notPrefKeys &&
                        classifyBackupKey(key) == null)
                        unclassified +=
                            f.name + ": " + key
            }
        assertTrue("unclassified pref keys " +
            "(classify in Backup.kt): $unclassified",
            unclassified.isEmpty())
    }

    @Test fun unknownAndFutureKeysNeverTravel() {
        assertNull(classifyBackupKey("someFutureSetting"))
        assertNull(classifyBackupKey("label"))
        assertNull(classifyBackupKey(""))
        assertNull(classifyBackupKey("has space"))
        assertNull(classifyBackupKey("placedWidgetsNew"))
        assertFalse(backupKeyAllowed("someFutureSetting"))
        // Future PIN / learned-profile keys are refused
        // by family, not just by exact name.
        assertEquals(BackupKeyClass.SECRET,
            classifyBackupKey("hiddenPinFuture"))
        assertEquals(BackupKeyClass.LEARNED,
            classifyBackupKey("intentProfileFuture"))
        assertEquals(BackupKeyClass.DEVICE,
            classifyBackupKey("placedWidgetsBottomDock"))
    }

    @Test fun exportDropsSecretLearnedGeometryUnknown() {
        val all = mapOf<String, Any>(
            "dockPosition" to "left",
            "hiddenApps" to setOf("a.b/c"),
            "hiddenPinHash" to "deadbeef",
            "hiddenPinSalt" to "cafe",
            "intentProfileV132" to "learned",
            "intentPausedUntil" to 99L,
            "launchCounts" to "x",
            "recent" to "search history",
            "capsuleFrames" to "z",
            "dockCentreDp" to 12f,
            "placedWidgets" to "0|4242|4|2|0|0|100|0|0|0",
            "setupWizardDone" to true,
            "someFutureSetting" to "nope",
            "authToken" to "secret-token")
        val text = encodeBackup(all, 142, 0L)
        for (leak in listOf("deadbeef", "cafe", "learned",
                "search history", "4242", "placedWidgets",
                "hiddenPin", "intentProfile", "launchCounts",
                "capsuleFrames", "someFutureSetting",
                "authToken", "secret-token"))
            assertFalse(leak, text.contains(leak))
        val parsed = decodeBackup(text)!!
        assertEquals(setOf("dockPosition", "hiddenApps"),
            parsed.prefs.keys)
        // The widget still appears as a placeholder,
        // without its id.
        assertEquals(1, parsed.widgets.size)
        assertEquals("book", parsed.widgets[0].layout)
        assertNull(parsed.widgets[0].provider)
    }

    @Test fun oldFormat1FileImportsUnknownIgnored() {
        // A v130–v135 file: format 1, no widgets field,
        // plus crafted/unknown keys that must be ignored.
        val text = """{"app":"book-launcher","format":1,""" +
            """"versionCode":136,"exportedAt":7,"prefs":{""" +
            """"dockPosition":{"t":"s","v":"left"},""" +
            """"hiddenPinHash":{"t":"s","v":"evil"},""" +
            """"intentProfileV132":{"t":"s","v":"evil"},""" +
            """"capsuleAnchorsPx":{"t":"s","v":"evil"},""" +
            """"placedWidgets":{"t":"s","v":"1"},""" +
            """"futureKeyV200":{"t":"b","v":true},""" +
            """"bookMode":{"t":"b","v":false}}}"""
        val parsed = decodeBackup(text)!!
        assertEquals(136, parsed.versionCode)
        assertEquals(setOf("dockPosition", "bookMode"),
            parsed.prefs.keys)
        assertTrue(parsed.widgets.isEmpty())
        // Unknown top-level fields are ignored too.
        val withExtra = text.dropLast(1) +
            ""","futureField":{"x":1}}"""
        assertNotNull(decodeBackup(withExtra))
    }

    @Test fun selectiveCountsAndFilter() {
        val backup = ParsedBackup(142, 0L, mapOf(
            "colourSchemeV10" to BackupValue.Str("duo"),
            "iconShapeV58" to BackupValue.Str("circle"),
            "pinnedApps" to BackupValue.Str("0|a.b/c|0|0"),
            "dockPosition" to BackupValue.Str("left"),
            "hiddenApps" to
                BackupValue.StrSet(setOf("a.b/c"))),
            widgets = listOf(WidgetPlaceholder(
                "book", "a.b/.Widget", 0, 0, 0, 4, 2)))
        val counts = backupSectionCounts(backup)
        assertEquals(2, counts[BackupSection.APPEARANCE])
        assertEquals(1, counts[BackupSection.HOME_LAYOUT])
        assertEquals(1, counts[BackupSection.DOCK_TASKBAR])
        assertEquals(1, counts[BackupSection.HIDDEN_LOCKED])
        assertEquals(4, counts.size)

        val onlyAppearance = filterBackup(backup,
            setOf(BackupSection.APPEARANCE))
        assertEquals(
            setOf("colourSchemeV10", "iconShapeV58"),
            onlyAppearance.prefs.keys)
        // Manifest follows the home-layout section.
        assertTrue(onlyAppearance.widgets.isEmpty())
        val withHome = filterBackup(backup,
            setOf(BackupSection.HOME_LAYOUT))
        assertEquals(setOf("pinnedApps"),
            withHome.prefs.keys)
        assertEquals(1, withHome.widgets.size)
        assertTrue(filterBackup(backup, emptySet())
            .prefs.isEmpty())
    }

    @Test fun selectiveReplaceLeavesOthersUntouched() {
        val existing = setOf(
            "colourSchemeV10", "pinnedApps",
            "dockPosition", "hiddenPinHash",
            "intentProfileV132", "capsuleFrames",
            "placedWidgets", "someFutureSetting")
        assertEquals(setOf("colourSchemeV10"),
            backupKeysToReplace(existing,
                setOf(BackupSection.APPEARANCE)))
        assertEquals(
            setOf("colourSchemeV10", "pinnedApps",
                "dockPosition"),
            backupKeysToReplace(existing,
                BackupSection.values().toSet()))
        assertTrue(backupKeysToReplace(existing,
            emptySet()).isEmpty())
    }

    @Test fun widgetManifestRoundTripNoWidgetId() {
        val all = mapOf<String, Any>(
            "placedWidgets" to
                "1|4242|4|2|1|3|125|1|3|2;" +
                "0|777|2|2|0|0|100|0|0|0",
            "placedWidgetsBottomDock" to
                "0|888|5|1|0|0|100|0|0|0",
            "placedWidgetsFullPortrait" to "garbage",
            "dockPosition" to "right")
        val providers = mapOf(
            4242 to "com.example/.ClockWidget",
            888 to "com.example/.BarWidget")
        val text = encodeBackup(all, 142, 0L, providers)
        for (id in listOf("4242", "777", "888"))
            assertFalse(id, text.contains(id))
        val parsed = decodeBackup(text)!!
        assertEquals(3, parsed.widgets.size)
        val clock = parsed.widgets[0]
        assertEquals("book", clock.layout)
        assertEquals("com.example/.ClockWidget",
            clock.provider)
        assertEquals(1, clock.page)
        assertEquals(1, clock.col)
        assertEquals(3, clock.row)
        assertEquals(4, clock.cols)
        assertEquals(2, clock.rows)
        assertEquals(125, clock.scalePct)
        assertTrue(clock.squircle)
        assertEquals(3, clock.nativeCols)
        // Unresolved provider stays null, entry kept.
        assertNull(parsed.widgets[1].provider)
        assertEquals("bottomDock",
            parsed.widgets[2].layout)
        assertEquals("com.example/.BarWidget",
            parsed.widgets[2].provider)
        // Widgets never enter prefs.
        assertEquals(setOf("dockPosition"),
            parsed.prefs.keys)
    }

    @Test fun craftedManifestIsSanitised() {
        val text = """{"app":"book-launcher","format":1,""" +
            """"versionCode":142,"exportedAt":0,"prefs":{},""" +
            """"widgets":[""" +
            """{"layout":"book","provider":"a.b/.W",""" +
            """"page":0,"col":0,"row":0,"cols":4,"rows":2,""" +
            """"appWidgetId":4242},""" +
            """{"layout":"evil","cols":4,"rows":2},""" +
            """{"layout":"book","cols":99,"rows":2},""" +
            """{"layout":"book","provider":"bad provider!",""" +
            """"cols":2,"rows":2},"notamap"]}"""
        val parsed = decodeBackup(text)!!
        assertEquals(2, parsed.widgets.size)
        assertEquals("a.b/.W", parsed.widgets[0].provider)
        // Bad provider dropped, placeholder kept.
        assertNull(parsed.widgets[1].provider)
    }

    @Test fun roundTripAllowlistedTypedValues() {
        val all = mapOf<String, Any>(
            "dockPosition" to "left",
            "bookMode" to false,
            "userPageCount" to 3,
            "sideDockBias" to -0.35f,
            "intentPausedUntil" to 1L,
            "hiddenApps" to setOf("a.b/c", "d.e/f"))
        val parsed = decodeBackup(
            encodeBackup(all, 142, 42L))!!
        assertEquals(42L, parsed.exportedAtMs)
        assertEquals(BackupValue.Str("left"),
            parsed.prefs["dockPosition"])
        assertEquals(BackupValue.Bool(false),
            parsed.prefs["bookMode"])
        assertEquals(BackupValue.IntV(3),
            parsed.prefs["userPageCount"])
        assertEquals(BackupValue.FloatV(-0.35f),
            parsed.prefs["sideDockBias"])
        assertEquals(BackupValue.StrSet(
            setOf("a.b/c", "d.e/f")),
            parsed.prefs["hiddenApps"])
        assertFalse("intentPausedUntil" in parsed.prefs)
    }
}
