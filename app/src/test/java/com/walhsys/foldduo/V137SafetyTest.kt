package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v137 customisation safety net: reset units,
 *  defaults, changed detection, snapshots. */
class V137SafetyTest {

    @Test fun unitsPartitionExportKeysExactlyOnce() {
        val all = ResetUnit.values().flatMap { it.keys }
        assertEquals(112, all.size) // +5 v215 (theme parity x4 in THEME, predictive switch in LANGUAGE_LEARNING), +2 v216 (Intent Search choices in SEARCH)
        assertEquals(all.size, all.toSet().size)
        assertEquals(BACKUP_EXPORT_KEYS.keys, all.toSet())
        // No secret/learned/geometry/device key in
        // any reset unit, ever.
        for (key in all)
            assertEquals(key, BackupKeyClass.EXPORT,
                classifyBackupKey(key))
        assertEquals(BACKUP_EXPORT_KEYS.keys,
            RESET_DEFAULTS.keys)
    }

    /** RESET_DEFAULTS must mirror the getter defaults
     *  in the sources; drift fails here. */
    @Test fun defaultsMatchGetterSourceScan() {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        assertTrue(dir.isDirectory)
        val access = Regex(
            """\.(getBoolean|getInt|getFloat|getString)""" +
            """\(\s*"([A-Za-z][A-Za-z0-9_]*)"\s*,\s*""" +
            """(true|false|-?\d+|-?[\d.]+f|"[^"]*"|null|""" +
            """Float\.NaN|SIDE_DOCK_BIAS_DEFAULT|""" +
            """TASKBAR_HANDLE_FILL_ALPHA)\)""")
        val seen = mutableSetOf<String>()
        dir.listFiles { f -> f.extension == "kt" }
            ?.filter { it.name != "SafetyNet.kt" }
            ?.forEach { f ->
                access.findAll(f.readText()).forEach { m ->
                    val key = m.groupValues[2]
                    if (key !in BACKUP_EXPORT_KEYS)
                        return@forEach
                    seen += key
                    val lit = m.groupValues[3]
                    val expected: BackupValue? = when {
                        lit == "null" ||
                            lit == "Float.NaN" -> null
                        lit == "SIDE_DOCK_BIAS_DEFAULT" ->
                            BackupValue.FloatV(-0.35f)
                        lit == "TASKBAR_HANDLE_FILL_ALPHA" ->
                            BackupValue.FloatV(0.30f)
                        lit == "true" ->
                            BackupValue.Bool(true)
                        lit == "false" ->
                            BackupValue.Bool(false)
                        lit.startsWith("\"") ->
                            BackupValue.Str(
                                lit.trim('"'))
                        lit.endsWith("f") ->
                            BackupValue.FloatV(
                                lit.dropLast(1).toFloat())
                        else -> BackupValue.IntV(
                            lit.toInt())
                    }
                    assertEquals(
                        f.name + ":" + key, expected,
                        RESET_DEFAULTS[key])
                }
            }
        // Every export key except the legacy/intent/
        // set ones is seen with a literal default.
        assertTrue("scanned " + seen.size,
            seen.size >= 85)
    }

    @Test fun changedDetection() {
        val all = mapOf<String, Any>(
            "showClock" to true,        // default
            "showLabels" to false,      // changed
            "colourSchemeV10" to "duo", // default
            "dockAppsV11" to "a.b/c",   // absent default
            "hiddenApps" to emptySet<String>(),
            "backgroundTintV70" to 0.5f,
            "hiddenPinHash" to "secret", // never counted
            "intentProfileV132" to "learned")
        val changed = changedSettingsByUnit(all)
        assertEquals(listOf("showLabels"),
            changed[ResetUnit.HOME_LAYOUT])
        assertEquals(listOf("dockAppsV11"),
            changed[ResetUnit.DOCK_TASKBAR])
        assertEquals(listOf("backgroundTintV70"),
            changed[ResetUnit.THEME])
        assertFalse(changed.containsKey(
            ResetUnit.HIDDEN_LOCKED))
        assertEquals(3,
            changed.values.sumOf { it.size })
        assertTrue(changedSettingsByUnit(
            emptyMap<String, Any>()).isEmpty())
    }

    @Test fun resetIsolation() {
        val keys = resetKeysForUnits(
            setOf(ResetUnit.CLOCK_GLANCE))
        assertTrue("showClock" in keys)
        assertFalse("colourSchemeV10" in keys)
        assertFalse("pinnedApps" in keys)
        assertFalse("hiddenPinHash" in keys)
        assertFalse("intentProfileV132" in keys)
        val all = resetKeysForUnits(
            ResetUnit.values().toSet())
        assertEquals(BACKUP_EXPORT_KEYS.keys, all)
    }

    @Test fun snapshotCaptureExcludesSecrets() {
        val all = mapOf<String, Any>(
            "showLabels" to false,
            "pinnedApps" to "0|a.b/c|0|0",
            "hiddenPinHash" to "secret",
            "intentProfileV132" to "learned",
            "capsuleFrames" to "geo",
            "placedWidgets" to "0|42|4|2|0|0|100|0|0|0",
            "colourSchemeV10" to "dark")
        val snap = captureSnapshot(all, "Before reset",
            setOf(ResetUnit.HOME_LAYOUT), 1000L,
            includeWidgets = true, pendingUndo = true)
        assertEquals(setOf("showLabels", "pinnedApps"),
            snap.prefs.keys)
        assertEquals(
            "0|42|4|2|0|0|100|0|0|0",
            snap.widgets["placedWidgets"])
        assertTrue(snap.pendingUndoUntilMs > 1000L)
    }

    @Test fun snapshotRoundTripCapAndCorruption() {
        var stack = emptyList<SafetySnapshot>()
        for (i in 1..12) {
            val snap = captureSnapshot(
                mapOf("showLabels" to false),
                "Before reset: Layout & pages",
                setOf(ResetUnit.HOME_LAYOUT),
                i * 1000L, includeWidgets = true)
            stack = pushSnapshot(stack, snap)
        }
        assertEquals(SAFETY_MAX_SNAPSHOTS, stack.size)
        assertEquals(12000L, stack.first().id)
        val decoded = decodeSnapshots(
            encodeSnapshots(stack))
        assertEquals(stack.size, decoded.size)
        assertEquals(stack.first().prefs,
            decoded.first().prefs)
        assertEquals(stack.first().units,
            decoded.first().units)
        // Corruption-safe.
        assertTrue(decodeSnapshots("not json").isEmpty())
        assertTrue(decodeSnapshots(
            "{\"format\":9}").isEmpty())
        assertTrue(decodeSnapshots(
            encodeSnapshots(stack).dropLast(30))
            .isEmpty())
        // Crafted secret key inside a snapshot backup
        // is dropped by the export allowlist.
        val crafted = encodeSnapshots(stack)
            .replace("showLabels", "hiddenPinHash")
        for (snap in decodeSnapshots(crafted))
            assertFalse("hiddenPinHash" in snap.prefs)
    }

    @Test fun leafMapping() {
        assertEquals(ResetUnit.HOME_LAYOUT,
            resetUnitForLeaf("home", "layout"))
        assertEquals(ResetUnit.CLOCK_GLANCE,
            resetUnitForLeaf("home", "clock"))
        assertEquals(ResetUnit.THEME,
            resetUnitForLeaf("appearance", "theme"))
        assertEquals(null,
            resetUnitForLeaf("privacy", "data"))
        assertEquals(null,
            resetUnitForLeaf("about", "version"))
    }
}
