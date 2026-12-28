package com.walhsys.foldduo

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

/**
 * v137 (Barney): customisation safety net — audit
 * must-fix 7. Per-section reset, named undo snapshots
 * and a changed-from-default view, so being "as
 * customisable as possible" is safe for non-techy
 * users.
 *
 * Source of truth is the v136 export allowlist:
 * every EXPORT key belongs to exactly one
 * [ResetUnit] (finer than the import sections, so
 * resetting Clock never touches Theme), and
 * [RESET_DEFAULTS] records the fresh-install value
 * each getter uses when the key is absent (null =
 * absent is the default). V137Test source-scans the
 * getter defaults and fails if this table drifts.
 *
 * Reset = remove the unit's keys, so every getter
 * falls back to its own default — no second defaults
 * implementation. PIN, learned Intent profile,
 * search history, geometry and device state are
 * never in a unit, never in a snapshot and never
 * touched. Placed widgets stay put on a layout
 * reset (their ids are this phone's); layout
 * snapshots do carry the placedWidgets strings
 * locally so page-delete/grid undo restores widget
 * positions exactly — snapshots live in one local
 * file, are excluded from export, and Android
 * backup is off app-wide.
 *
 * Applying a reset/restore restarts the process,
 * the same proven route as import, so every
 * singleton re-reads cleanly. A pending-undo pill
 * on the home screen offers Undo after the restart;
 * snapshots also stay listed in Your data.
 */

enum class ResetUnit(val title: String,
                     val top: String, val leaf: String,
                     val keys: Set<String>) {
    THEME("Theme", "appearance", "theme", setOf(
        "appearanceExplicitV16", "backgroundTintV70",
        "colourSchemeV10", "elementDarkness",
        "materialYouModeV54", "materialYouPaletteV54",
        "searchButtonStyle",
        // v215 theme parity.
        "themeModeV215", "largeTextV215",
        "reduceMotionV215", "reduceTransparencyV215")),
    WALLPAPER("Wallpaper", "appearance", "wallpaper",
        setOf("useWallpaperV7", "wallpaperTarget")),
    ICONS("Icons", "appearance", "icons", setOf(
        "iconPackPackageV54", "iconScopeV55",
        "iconShapeV58", "iconStyleV54")),
    DOTS("Notification dots", "appearance", "dots",
        setOf("notificationDotStyle")),
    CLOCK_GLANCE("Clock & glance", "home", "clock",
        setOf("bbcWeatherLocationId",
            "bbcWeatherLocationIdV34", "clockStyle",
            "showClock", "showGlance", "showWeather")),
    HOME_LAYOUT("Layout & pages", "home", "layout",
        setOf("appFoldersV15", "bookDivider",
            "bookDividerStyle", "bookDividerV23",
            "bookMode", "bottomDockGridSizeV46",
            "clockPageV54", "clockRowV54",
            "fullLandscapeGridSizeV46",
            "fullPortraitGridSizeV46", "gridSizeV9",
            "pinnedApps", "pinnedAppsBottomDock",
            "pinnedAppsFullLandscape",
            "pinnedAppsFullPortrait", "showLabels",
            "userPageCount")),
    DOCK_TASKBAR("Dock", "home", "dock", setOf(
        "dockAppsV11", "dockCentreBias",
        "dockFrameless", "dockOnRight", "dockPosition",
        "dockRecents", "dockSizeV14", "dockSmartFill",
        "sideDockBias", "taskbarEnabled",
        "taskbarHandleEdge", "taskbarHandleOffsetDp",
        "taskbarHandleOpacity", "taskbarHandleSize",
        "taskbarHandleTapOnly", "taskbarScreens",
        "taskbarSideSwipeOnly", "taskbarSummon",
        "foldPostureAvoid")),
    LIBRARY("Categories & sorting", "library",
        "sorting", setOf("categoryOrder",
            "categoryOrderSort", "categoryOverridesV63",
            "categorySort", "customCategoriesV63")),
    HIDDEN_LOCKED("Hidden apps", "library", "hidden",
        setOf("appLockGraceV58", "hiddenApps",
            "hiddenBiometric", "hiddenLockMode",
            "lockedAppsV58", "showHiddenCategory",
            "showHiddenInEdit")),
    DISCOVER("Discover", "discover", "left", setOf(
        "customFeedsV58", "discoverPageV3",
        "discoverSourceV5", "entertainmentRedditOn",
        "entertainmentYoutubeOn", "explicitInterests",
        "hiddenNewsSources", "leftPageModeV11",
        "newsCountriesV11", "newsSourceV11",
        "newsSourcesV11", "socialRedditSubs",
        "socialYoutubeChannels")),
    CAPSULE("Live Capsule", "island", "behaviour",
        setOf("capsuleAutoExpand", "islandOn",
            "islandOverlay", "islandOverlayV35",
            "pancakeLongPress")),
    GESTURES("Gestures", "gestures", "gestures",
        setOf("doubleTap", "editGesture", "swipeDown",
            "swipeUp")),
    HAPTICS("Haptic feedback", "gestures", "haptics",
        setOf("hapticFeedback", "hapticIntensity")),
    SEARCH("Search & assistant", "search", "search",
        setOf("aiAssistant", "searchProviderV58",
            // v216 Intent Search fan-out choices.
            "intentSearchEnabledV216",
            "intentSearchOptInsV216")),
    LANGUAGE_LEARNING("Language & learning",
        "privacy", "learning", setOf(
            "intentEngineEnabled", "intentSensitivity",
            "intentShowReasons", "intentCapsuleEnabled",
            "languageChoiceV58",
            "learnFromCalendar", "learnFromInstalled",
            "learnFromLocation",
            "learnFromNotifications", "learnFromSearch",
            "learnFromUsage",
            // v215 predictive search switch.
            "predictiveSearchV215"))
}

/** Fresh-install default per EXPORT key; null means
 *  the key is absent on a fresh install. Mirrors the
 *  getter defaults — V137Test scans them. */
val RESET_DEFAULTS: Map<String, BackupValue?> = mapOf(
    "appearanceExplicitV16" to BackupValue.Bool(false),
    "backgroundTintV70" to BackupValue.FloatV(0f),
    "bbcWeatherLocationId" to null,
    "bbcWeatherLocationIdV34" to null,
    "bookDivider" to BackupValue.Bool(false),
    "bookDividerStyle" to BackupValue.Str("spine"),
    "bookDividerV23" to BackupValue.Bool(false),
    "clockStyle" to BackupValue.Str("classic"),
    "colourSchemeV10" to BackupValue.Str("duo"),
    "elementDarkness" to BackupValue.FloatV(0f),
    "iconPackPackageV54" to BackupValue.Str(""),
    "iconScopeV55" to BackupValue.Str("whole"),
    "iconShapeV58" to BackupValue.Str("squircle"),
    "iconStyleV54" to BackupValue.Str("original"),
    "materialYouModeV54" to BackupValue.Str("system"),
    "materialYouPaletteV54" to BackupValue.Str("system"),
    "notificationDotStyle" to BackupValue.Str("red"),
    "searchButtonStyle" to BackupValue.Str("separate"),
    "showClock" to BackupValue.Bool(true),
    "showGlance" to BackupValue.Bool(false),
    "showLabels" to BackupValue.Bool(true),
    "showWeather" to BackupValue.Bool(false),
    "useWallpaperV7" to BackupValue.Bool(true),
    "wallpaperTarget" to BackupValue.Str("home"),
    "appFoldersV15" to BackupValue.Str(""),
    "bookMode" to BackupValue.Bool(true),
    "bottomDockGridSizeV46" to BackupValue.Str("5x5"),
    "clockPageV54" to BackupValue.IntV(0),
    "clockRowV54" to BackupValue.IntV(0),
    "fullLandscapeGridSizeV46" to BackupValue.Str("8x6"),
    "fullPortraitGridSizeV46" to BackupValue.Str("6x8"),
    "gridSizeV9" to BackupValue.Str("auto"),
    "pinnedApps" to BackupValue.Str(""),
    "pinnedAppsBottomDock" to null,
    "pinnedAppsFullLandscape" to null,
    "pinnedAppsFullPortrait" to null,
    "userPageCount" to BackupValue.IntV(1),
    "dockAppsV11" to null,
    "dockCentreBias" to null,
    "dockFrameless" to BackupValue.Bool(false),
    "dockOnRight" to BackupValue.Bool(true),
    "dockPosition" to null,
    "dockRecents" to BackupValue.Bool(true),
    "dockSizeV14" to BackupValue.IntV(5),
    "dockSmartFill" to BackupValue.Bool(true),
    "sideDockBias" to BackupValue.FloatV(-0.35f),
    "taskbarEnabled" to BackupValue.Bool(false),
    "taskbarHandleEdge" to BackupValue.Str("dock"),
    "taskbarHandleOffsetDp" to BackupValue.IntV(0),
    "taskbarHandleOpacity" to BackupValue.FloatV(0.30f),
    "taskbarHandleSize" to BackupValue.Str("standard"),
    "taskbarHandleTapOnly" to BackupValue.Bool(false),
    "taskbarScreens" to BackupValue.Str("both"),
    "taskbarSideSwipeOnly" to BackupValue.Bool(true),
    "taskbarSummon" to BackupValue.Str("tap"),
    "foldPostureAvoid" to BackupValue.Bool(true),
    "categoryOrder" to BackupValue.Str(""),
    "categoryOrderSort" to BackupValue.Str("manual"),
    "categoryOverridesV63" to BackupValue.Str(""),
    "categorySort" to BackupValue.Str("alpha"),
    "customCategoriesV63" to BackupValue.Str(""),
    "showHiddenCategory" to BackupValue.Bool(true),
    "showHiddenInEdit" to BackupValue.Bool(false),
    "appLockGraceV58" to BackupValue.Str("screenoff"),
    "hiddenApps" to BackupValue.StrSet(emptySet()),
    "hiddenBiometric" to BackupValue.Bool(true),
    "hiddenLockMode" to BackupValue.Str("unset"),
    "lockedAppsV58" to BackupValue.StrSet(emptySet()),
    "customFeedsV58" to null,
    "discoverPageV3" to BackupValue.Bool(true),
    "discoverSourceV5" to BackupValue.Str("feed"),
    "entertainmentRedditOn" to BackupValue.Bool(true),
    "entertainmentYoutubeOn" to BackupValue.Bool(true),
    "explicitInterests" to null,
    "hiddenNewsSources" to BackupValue.StrSet(emptySet()),
    "leftPageModeV11" to null,
    "newsCountriesV11" to null,
    "newsSourceV11" to null,
    "newsSourcesV11" to null,
    "socialRedditSubs" to BackupValue.Str(""),
    "socialYoutubeChannels" to BackupValue.Str(""),
    "aiAssistant" to BackupValue.Str("system"),
    "capsuleAutoExpand" to BackupValue.Bool(false),
    "doubleTap" to BackupValue.Str("lock"),
    "editGesture" to BackupValue.Str("both"),
    "hapticFeedback" to BackupValue.Bool(true),
    "hapticIntensity" to BackupValue.Str("medium"),
    "islandOn" to BackupValue.Bool(true),
    "islandOverlay" to BackupValue.Bool(true),
    "islandOverlayV35" to BackupValue.Bool(true),
    "pancakeLongPress" to BackupValue.Str("dismiss"),
    "searchProviderV58" to BackupValue.Str("google"),
    // v215: theme parity + predictive search.
    "largeTextV215" to BackupValue.Bool(false),
    "predictiveSearchV215" to BackupValue.Bool(true),
    "reduceMotionV215" to BackupValue.Bool(false),
    "reduceTransparencyV215" to BackupValue.Bool(false),
    "themeModeV215" to BackupValue.Str("system"),
    // v216: Intent Search fan-out choices (fresh
    // install: fan-out on, no opt-ins).
    "intentSearchEnabledV216" to BackupValue.Bool(true),
    "intentSearchOptInsV216" to
        BackupValue.StrSet(emptySet()),
    "swipeDown" to BackupValue.Str("notifications"),
    "swipeUp" to BackupValue.Str("drawer"),
    "intentEngineEnabled" to BackupValue.Bool(true),
    "intentSensitivity" to BackupValue.Str("balanced"),
    "intentShowReasons" to BackupValue.Bool(true),
    "intentCapsuleEnabled" to BackupValue.Bool(true),
    "languageChoiceV58" to BackupValue.Str("system"),
    "learnFromCalendar" to BackupValue.Bool(true),
    "learnFromInstalled" to BackupValue.Bool(true),
    "learnFromLocation" to BackupValue.Bool(true),
    "learnFromNotifications" to BackupValue.Bool(true),
    "learnFromSearch" to BackupValue.Bool(true),
    "learnFromUsage" to BackupValue.Bool(true),)

/** True when [value] differs from the fresh-install
 *  default for [key]. Absent keys never differ;
 *  a stored value equal to the default (written by
 *  a migration or wizard) does not count either. */
fun settingDiffersFromDefault(key: String,
                              value: Any?): Boolean {
    if (key !in BACKUP_EXPORT_KEYS) return false
    val stored = backupValueOf(value) ?: return true
    val def = RESET_DEFAULTS[key] ?: return true
    if (stored is BackupValue.FloatV &&
        def is BackupValue.FloatV)
        return kotlin.math.abs(stored.v - def.v) >
            0.0001f
    return stored != def
}

/** Changed keys in [all], grouped by reset unit,
 *  units in declaration order, empty units omitted. */
fun changedSettingsByUnit(
    all: Map<String, *>
): Map<ResetUnit, List<String>> {
    val out = linkedMapOf<ResetUnit, List<String>>()
    for (unit in ResetUnit.values()) {
        val changed = unit.keys.filter { key ->
            key in all &&
                settingDiffersFromDefault(key, all[key])
        }.sorted()
        if (changed.isNotEmpty()) out[unit] = changed
    }
    return out
}

fun resetUnitForLeaf(top: String?,
                     leaf: String?): ResetUnit? =
    ResetUnit.values().firstOrNull {
        it.top == top && it.leaf == leaf }

/** Keys a reset of [units] removes — EXPORT keys of
 *  those units only, never anything else. */
fun resetKeysForUnits(units: Set<ResetUnit>):
    Set<String> = units.flatMap { it.keys }.toSet()

const val SAFETY_MAX_SNAPSHOTS = 8
const val SAFETY_MAX_BYTES = 2_000_000
const val SAFETY_PENDING_UNDO_MS = 10 * 60 * 1000L

/** One named undo snapshot. [prefs] holds only
 *  EXPORT values of [units]; [widgets] holds the
 *  placedWidgets strings for layout undo (local
 *  only, never exported). */
data class SafetySnapshot(
    val id: Long,
    val label: String,
    val createdMs: Long,
    val units: Set<ResetUnit>,
    val prefs: Map<String, BackupValue>,
    val widgets: Map<String, String> = emptyMap(),
    val pendingUndoUntilMs: Long = 0L)

/** Capture the current values of [units] from [all].
 *  Secret/learned/geometry/device keys in [all] are
 *  ignored by construction. */
fun captureSnapshot(all: Map<String, *>, label: String,
                    units: Set<ResetUnit>,
                    createdMs: Long,
                    includeWidgets: Boolean = false,
                    pendingUndo: Boolean = false):
    SafetySnapshot {
    val keys = resetKeysForUnits(units)
    val prefs = LinkedHashMap<String, BackupValue>()
    for ((k, v) in all) {
        if (k !in keys) continue
        backupValueOf(v)?.let { prefs[k] = it }
    }
    val widgets = if (includeWidgets)
        BACKUP_WIDGET_LAYOUTS.keys.mapNotNull { k ->
            (all[k] as? String)?.let { k to it }
        }.toMap() else emptyMap()
    return SafetySnapshot(createdMs, label, createdMs,
        units, prefs, widgets,
        if (pendingUndo)
            createdMs + SAFETY_PENDING_UNDO_MS else 0L)
}

/** Bounded stack: newest first, capped, duplicate
 *  ids (same millisecond) nudged apart. */
fun pushSnapshot(stack: List<SafetySnapshot>,
                 snapshot: SafetySnapshot):
    List<SafetySnapshot> {
    var snap = snapshot
    while (stack.any { it.id == snap.id })
        snap = snap.copy(id = snap.id + 1)
    return (listOf(snap) + stack)
        .take(SAFETY_MAX_SNAPSHOTS)
}

private fun safetyJsonEscape(s: String): String {
    val b = StringBuilder(s.length + 8)
    for (c in s) when (c) {
        '"' -> b.append("\\\"")
        '\\' -> b.append("\\\\")
        '\n' -> b.append("\\n")
        '\r' -> b.append("\\r")
        '\t' -> b.append("\\t")
        else -> if (c < ' ')
            b.append("\\u%04x".format(c.code))
        else b.append(c)
    }
    return b.toString()
}

fun encodeSnapshots(stack: List<SafetySnapshot>):
    String {
    val b = StringBuilder("{\"format\":1,\"snapshots\":[")
    stack.take(SAFETY_MAX_SNAPSHOTS)
        .forEachIndexed { i, s ->
            if (i > 0) b.append(',')
            b.append("{\"id\":").append(s.id)
            b.append(",\"label\":\"")
                .append(safetyJsonEscape(s.label))
                .append('"')
            b.append(",\"created\":").append(s.createdMs)
            b.append(",\"pendingUntil\":")
                .append(s.pendingUndoUntilMs)
            b.append(",\"units\":[")
            b.append(s.units.joinToString(",") {
                "\"" + it.name + "\"" })
            b.append("],\"backup\":")
            // Reuse the export encoder for the typed
            // prefs (allowlist-filtered again there).
            val raw = s.prefs.mapValues { (_, v) ->
                when (v) {
                    is BackupValue.Bool -> v.v
                    is BackupValue.IntV -> v.v
                    is BackupValue.LongV -> v.v
                    is BackupValue.FloatV -> v.v
                    is BackupValue.Str -> v.v
                    is BackupValue.StrSet -> v.v
                } }
            b.append('"').append(safetyJsonEscape(
                encodeBackup(raw, CURRENT_VERSION_CODE,
                    s.createdMs))).append('"')
            b.append(",\"widgets\":{")
            b.append(s.widgets.entries.joinToString(",") {
                "\"" + safetyJsonEscape(it.key) +
                    "\":\"" + safetyJsonEscape(it.value) +
                    "\"" })
            b.append("}}")
        }
    b.append("]}")
    return b.toString()
}

/** Corruption-safe: anything malformed drops that
 *  entry (or the whole stack), never throws. */
fun decodeSnapshots(text: String):
    List<SafetySnapshot> {
    if (text.length > SAFETY_MAX_BYTES) return emptyList()
    val root = try {
        BackupJsonParser(text).parse()
    } catch (e: Exception) { return emptyList() }
    val obj = root as? Map<*, *> ?: return emptyList()
    if ((obj["format"] as? Number)?.toInt() != 1)
        return emptyList()
    val list = obj["snapshots"] as? List<*>
        ?: return emptyList()
    val out = mutableListOf<SafetySnapshot>()
    for (item in list) {
        if (out.size >= SAFETY_MAX_SNAPSHOTS) break
        val m = item as? Map<*, *> ?: continue
        val id = (m["id"] as? Number)?.toLong() ?: continue
        val label = (m["label"] as? String)
            ?.take(80) ?: continue
        val units = (m["units"] as? List<*>)
            ?.mapNotNull { name ->
                ResetUnit.values().firstOrNull {
                    it.name == name } }?.toSet()
            ?: continue
        if (units.isEmpty()) continue
        val backupText = m["backup"] as? String
            ?: continue
        val parsed = decodeBackup(backupText)
            ?: continue
        // Only this snapshot's units may restore.
        val keys = resetKeysForUnits(units)
        val prefs = parsed.prefs.filterKeys {
            it in keys }
        val widgets = (m["widgets"] as? Map<*, *>)
            ?.entries?.mapNotNull { (k, v) ->
                val key = k as? String ?: return@mapNotNull null
                val value = v as? String
                    ?: return@mapNotNull null
                if (key in BACKUP_WIDGET_LAYOUTS &&
                    value.length <= BACKUP_MAX_STRING)
                    key to value else null
            }?.toMap() ?: emptyMap()
        out += SafetySnapshot(id, label,
            (m["created"] as? Number)?.toLong() ?: id,
            units, prefs, widgets,
            (m["pendingUntil"] as? Number)?.toLong()
                ?: 0L)
    }
    return out
}

private fun safetyFile(context: Context) =
    File(context.filesDir, "safety-snapshots.json")

fun loadSnapshots(context: Context):
    List<SafetySnapshot> = try {
    val f = safetyFile(context)
    if (!f.isFile || f.length() > SAFETY_MAX_BYTES)
        emptyList()
    else decodeSnapshots(f.readText())
} catch (e: Exception) { emptyList() }

private fun saveSnapshots(context: Context,
                          stack: List<SafetySnapshot>):
    Boolean = try {
    safetyFile(context).writeText(encodeSnapshots(stack))
    true
} catch (e: Exception) { false }

private fun safetyPrefs(context: Context) =
    context.getSharedPreferences("foldduo",
        Context.MODE_PRIVATE)

/** Snapshot [units] before a destructive action.
 *  Returns false when the snapshot could not be
 *  saved — callers must then not proceed silently. */
fun snapshotBefore(context: Context, label: String,
                   units: Set<ResetUnit>,
                   includeWidgets: Boolean = false,
                   pendingUndo: Boolean = false):
    Boolean {
    val now = System.currentTimeMillis()
    val stack = loadSnapshots(context)
    // Slider steps (grid shrink) share one snapshot:
    // the state before the session started.
    if (stack.firstOrNull()?.let {
            it.label == label &&
                now - it.createdMs < 30_000L } == true)
        return true
    val snap = captureSnapshot(safetyPrefs(context).all,
        label, units, now,
        includeWidgets, pendingUndo)
    return saveSnapshots(context,
        pushSnapshot(stack, snap))
}

/** Reset [units] to fresh-install defaults: snapshot
 *  first (with pending Undo), remove only the units'
 *  keys, commit. Caller restarts the process. */
fun applyResetUnits(context: Context,
                    units: Set<ResetUnit>,
                    label: String): Boolean {
    if (units.isEmpty()) return false
    if (!snapshotBefore(context, label, units,
            includeWidgets =
                ResetUnit.HOME_LAYOUT in units,
            pendingUndo = true)) return false
    return try {
        val edit = safetyPrefs(context).edit()
        for (key in resetKeysForUnits(units))
            edit.remove(key)
        edit.putBoolean("setupWizardDone", true)
        edit.commit()
    } catch (e: Exception) { false }
}

/** Restore one snapshot exactly: its units' keys are
 *  replaced by the snapshot values (absent in the
 *  snapshot = absent again), widgets restored when
 *  captured. The snapshot is consumed. Caller
 *  restarts the process. */
fun restoreSnapshot(context: Context, id: Long):
    Boolean {
    val stack = loadSnapshots(context)
    val snap = stack.firstOrNull { it.id == id }
        ?: return false
    return try {
        val edit = safetyPrefs(context).edit()
        for (key in resetKeysForUnits(snap.units))
            edit.remove(key)
        for ((key, v) in snap.prefs) when (v) {
            is BackupValue.Bool -> edit.putBoolean(key, v.v)
            is BackupValue.IntV -> edit.putInt(key, v.v)
            is BackupValue.LongV -> edit.putLong(key, v.v)
            is BackupValue.FloatV -> edit.putFloat(key, v.v)
            is BackupValue.Str -> edit.putString(key, v.v)
            is BackupValue.StrSet ->
                edit.putStringSet(key, v.v)
        }
        for (key in BACKUP_WIDGET_LAYOUTS.keys)
            if (snap.widgets.isNotEmpty()) {
                val raw = snap.widgets[key]
                if (raw == null) edit.remove(key)
                else edit.putString(key, raw)
            }
        edit.putBoolean("setupWizardDone", true)
        if (!edit.commit()) return false
        saveSnapshots(context,
            stack.filter { it.id != id })
        true
    } catch (e: Exception) { false }
}

fun deleteSnapshot(context: Context, id: Long) {
    saveSnapshots(context,
        loadSnapshots(context).filter { it.id != id })
}

fun clearPendingUndo(context: Context) {
    val stack = loadSnapshots(context)
    if (stack.any { it.pendingUndoUntilMs > 0 })
        saveSnapshots(context, stack.map {
            it.copy(pendingUndoUntilMs = 0L) })
}

fun pendingUndoSnapshot(context: Context,
                        nowMs: Long): SafetySnapshot? =
    loadSnapshots(context).firstOrNull {
        it.pendingUndoUntilMs > nowMs }

/** Bottom-of-leaf card: reset only this section. */
@Composable
fun ResetUnitCard(unit: ResetUnit) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var confirm by remember(unit) { mutableStateOf(false) }
    var failed by remember(unit) { mutableStateOf(false) }
    val changed = remember(unit) {
        changedSettingsByUnit(
            safetyPrefs(context).all)[unit]?.size ?: 0 }
    Spacer(Modifier.height(14.dp))
    Text(tr("Reset this section"),
        color = theme.onSheet,
        fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    Text(if (changed == 0)
            tr("Nothing in this section differs from the defaults.")
        else changed.toString() + " " +
            tr("settings differ from fresh-install defaults"),
        color = theme.onSheet.copy(alpha = .72f),
        fontSize = 13.sp, lineHeight = 19.sp,
        modifier = Modifier.padding(vertical = 6.dp))
    OutlinedButton(
        enabled = changed > 0,
        onClick = { confirm = true },
        shape = RoundedCornerShape(50),
        modifier = Modifier.a11yMergedButton(
            tr("Reset this section") + ": " +
                tr(unit.title)) { confirm = true }) {
        Text(tr("Reset this section"),
            color = theme.onSheet) }
    if (failed) Text(
        tr("Reset failed. Nothing was changed."),
        color = theme.onSheet.copy(alpha = .85f),
        fontSize = 13.sp,
        modifier = Modifier.padding(top = 8.dp))
    if (confirm) AlertDialog(
        onDismissRequest = { confirm = false },
        containerColor = LocalDuoTheme.current.sheetSolid,
        titleContentColor = LocalDuoTheme.current.onSheet,
        textContentColor = LocalDuoTheme.current.onSheet,
        shape = RoundedCornerShape(28.dp),
        title = { Text(tr("Reset this section") + "?") },
        text = { Text(
            tr(unit.title) + ": " + changed + " " +
            tr("settings differ from fresh-install defaults") +
            ". " + tr("This restores only this section to fresh-install defaults. Other sections, your PIN and learned behaviour stay untouched. Boo(k) restarts, and Undo appears on the home screen.")) },
        confirmButton = {
            Button(onClick = {
                confirm = false
                if (applyResetUnits(context, setOf(unit),
                        "Before reset: " + unit.title))
                    restartAfterImport(context)
                else failed = true
            }) { Text(tr("Reset")) } },
        dismissButton = {
            TextButton(onClick = { confirm = false }) {
                Text(tr("Cancel")) } })
}

/** Your data: changed-from-default view, reset all
 *  changed, and the named snapshot stack. */
@Composable
fun SafetyNetSettings(onJump: (String, String) -> Unit) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var refresh by remember { mutableStateOf(0) }
    val changed = remember(refresh) {
        changedSettingsByUnit(safetyPrefs(context).all) }
    val total = changed.values.sumOf { it.size }
    var confirmAll by remember { mutableStateOf(false) }
    var keepLayout by remember { mutableStateOf(true) }
    var restoreId by remember { mutableStateOf<Long?>(null) }
    var failed by remember { mutableStateOf(false) }
    val snapshots = remember(refresh) {
        loadSnapshots(context) }

    Spacer(Modifier.height(18.dp))
    Text(tr("Changed from default"),
        color = theme.onSheet,
        fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    Text(if (total == 0)
            tr("Nothing differs from the defaults.")
        else total.toString() + " " +
            tr("settings differ from fresh-install defaults"),
        color = theme.onSheet.copy(alpha = .72f),
        fontSize = 13.sp, lineHeight = 19.sp,
        modifier = Modifier.padding(vertical = 6.dp))
    for ((unit, keys) in changed) {
        Row(verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
                .clickable { onJump(unit.top, unit.leaf) }
                .a11yMergedButton(
                    tr(unit.title) + ", " + keys.size +
                        " " + tr("changed")) {
                    onJump(unit.top, unit.leaf) }
                .padding(vertical = 8.dp)) {
            Column(Modifier.weight(1f)) {
                Text(tr(unit.title), color = theme.onSheet,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold)
                Text(keys.size.toString() + " " +
                    tr("changed"),
                    color = theme.onSheet.copy(alpha = .65f),
                    fontSize = 12.sp)
            }
            Text("›", color = theme.onSheet.copy(alpha = .5f),
                fontSize = 20.sp)
        }
    }
    if (total > 0) {
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { confirmAll = true },
            shape = RoundedCornerShape(50),
            modifier = Modifier.a11yMergedButton(
                tr("Reset all changed")) {
                confirmAll = true }) {
            Text(tr("Reset all changed"),
                color = theme.onSheet) }
    }
    if (failed) Text(
        tr("Reset failed. Nothing was changed."),
        color = theme.onSheet.copy(alpha = .85f),
        fontSize = 13.sp,
        modifier = Modifier.padding(top = 8.dp))

    Spacer(Modifier.height(18.dp))
    Text(tr("Undo snapshots"),
        color = theme.onSheet,
        fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    Text(tr("Snapshots are saved before resets, page deletes and grid changes. They stay on this phone and are never exported."),
        color = theme.onSheet.copy(alpha = .72f),
        fontSize = 13.sp, lineHeight = 19.sp,
        modifier = Modifier.padding(vertical = 6.dp))
    if (snapshots.isEmpty()) Text(
        tr("No snapshots yet."),
        color = theme.onSheet.copy(alpha = .65f),
        fontSize = 13.sp)
    for (snap in snapshots) {
        Row(verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
                .padding(vertical = 6.dp)) {
            Column(Modifier.weight(1f)) {
                Text(tr(snap.label.substringBefore(": ")) +
                    snap.label.substringAfter(": ", "")
                        .let { if (it.isEmpty()) ""
                            else ": " + tr(it) },
                    color = theme.onSheet, fontSize = 14.sp)
                Text(snap.units.joinToString(", ") {
                        tr(it.title) },
                    color = theme.onSheet.copy(alpha = .65f),
                    fontSize = 12.sp)
            }
            TextButton(onClick = { restoreId = snap.id },
                modifier = Modifier.a11yMergedButton(
                    tr("Restore") + ": " + snap.label) {
                    restoreId = snap.id }) {
                Text(tr("Restore")) }
            TextButton(onClick = {
                deleteSnapshot(context, snap.id)
                refresh++
            }, modifier = Modifier.a11yMergedButton(
                tr("Delete") + ": " + snap.label) {
                deleteSnapshot(context, snap.id)
                refresh++ }) {
                Text(tr("Delete")) }
        }
    }

    if (confirmAll) AlertDialog(
        onDismissRequest = { confirmAll = false },
        containerColor = LocalDuoTheme.current.sheetSolid,
        titleContentColor = LocalDuoTheme.current.onSheet,
        textContentColor = LocalDuoTheme.current.onSheet,
        shape = RoundedCornerShape(28.dp),
        title = { Text(tr("Reset all changed") + "?") },
        text = {
            Column {
                Text(total.toString() + " " +
                    tr("settings differ from fresh-install defaults") +
                    ". " + tr("Your PIN and learned behaviour are always kept — reset never touches them. Boo(k) restarts, and Undo appears on the home screen."))
                Row(verticalAlignment =
                        Alignment.CenterVertically,
                    modifier = Modifier.clickable {
                        keepLayout = !keepLayout }) {
                    Checkbox(checked = keepLayout,
                        onCheckedChange = {
                            keepLayout = it })
                    Text(tr("Keep my home layout"))
                }
            } },
        confirmButton = {
            Button(onClick = {
                confirmAll = false
                val units = changed.keys.filter {
                    !(keepLayout &&
                        it == ResetUnit.HOME_LAYOUT)
                }.toSet()
                if (units.isEmpty()) failed = true
                else if (applyResetUnits(context, units,
                        "Before reset: all changed"))
                    restartAfterImport(context)
                else failed = true
            }) { Text(tr("Reset")) } },
        dismissButton = {
            TextButton(onClick = { confirmAll = false }) {
                Text(tr("Cancel")) } })

    restoreId?.let { id ->
        val snap = snapshots.firstOrNull { it.id == id }
        AlertDialog(
            onDismissRequest = { restoreId = null },
        containerColor = LocalDuoTheme.current.sheetSolid,
        titleContentColor = LocalDuoTheme.current.onSheet,
        textContentColor = LocalDuoTheme.current.onSheet,
        shape = RoundedCornerShape(28.dp),
            title = { Text(tr("Restore snapshot?")) },
            text = { Text(
                tr("This puts back the settings saved in this snapshot and restarts Boo(k). Your PIN and learned behaviour stay untouched.")) },
            confirmButton = {
                Button(onClick = {
                    restoreId = null
                    if (restoreSnapshot(context, id))
                        restartAfterImport(context)
                    else failed = true
                }) { Text(tr("Restore")) } },
            dismissButton = {
                TextButton(onClick = { restoreId = null }) {
                    Text(tr("Cancel")) } })
        if (snap == null) restoreId = null
    }
}

/** Home-screen Undo pill after a reset/restore
 *  restart. Single line, 48dp target, dismissible;
 *  the snapshot stays in Your data either way. */
@Composable
fun SafetyUndoPill() {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var dismissed by remember { mutableStateOf(false) }
    val snap = remember {
        pendingUndoSnapshot(context,
            System.currentTimeMillis()) }
    if (snap == null || dismissed) return
    Box(Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center) {
        Row(verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(theme.dockBg)
                .padding(start = 18.dp, end = 6.dp,
                    top = 6.dp, bottom = 6.dp)) {
            Text(tr("Reset done"),
                color = theme.onSheet, fontSize = 14.sp,
                maxLines = 1, softWrap = false)
            Spacer(Modifier.padding(horizontal = 6.dp))
            Box(Modifier.heightIn(min = 48.dp)
                    .clickable {
                        if (restoreSnapshot(context,
                                snap.id))
                            restartAfterImport(context)
                    }
                    .a11yMergedButton(tr("Undo reset")) {
                        if (restoreSnapshot(context,
                                snap.id))
                            restartAfterImport(context) }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center) {
                Text(tr("Undo reset"),
                    color = theme.accent, fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1, softWrap = false)
            }
            Box(Modifier.heightIn(min = 48.dp)
                    .clickable {
                        clearPendingUndo(context)
                        dismissed = true }
                    .a11yMergedButton(tr("Dismiss")) {
                        clearPendingUndo(context)
                        dismissed = true }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center) {
                Text("✕", color = theme.onSheet,
                    fontSize = 14.sp)
            }
        }
    }
}
