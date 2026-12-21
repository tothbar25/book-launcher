package com.walhsys.foldduo

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

/**
 * v130 (Barney): export / import custom settings.
 *
 * Route chosen because it is the only 100%-proper one
 * available without accounts or secrets: the Android
 * Storage Access Framework document picker. The user
 * picks where the file lives — Google Drive, OneDrive,
 * Downloads, anywhere a documents provider offers —
 * and Boo(k) never sees a credential, never holds a
 * cloud token, and needs no new permission. A built-in
 * Drive/OneDrive sync would need OAuth client secrets
 * and Play verification for restricted scopes; the
 * picker gives the same cloud storage with none of
 * that, and the file is the user's to keep.
 *
 * What travels: settings, layout (pages, folders, dock,
 * grids), categories and overrides, hidden/locked app
 * lists, Discover sources/interests chosen by hand.
 * What never travels: the hidden-apps PIN (salt/hash,
 * fails, lockout), learned behaviour (launch counts,
 * recents, topic affinities, interest inbox), device
 * geometry (capsule/dock measured frames), pending
 * widget binds, and placed widgets themselves —
 * appWidgetIds are issued by one phone's widget host
 * and are meaningless on another, so widgets are
 * re-added by hand after an import. Search history
 * (separate prefs file) is not exported either.
 */
const val BACKUP_FORMAT = 1
const val BACKUP_MAX_BYTES = 2_000_000
const val BACKUP_MAX_KEYS = 600
const val BACKUP_MAX_STRING = 200_000

/** Keys that must never leave or enter via a backup. */
val BACKUP_EXCLUDED_KEYS = setOf(
    // PIN material and lockout state.
    "hiddenPinHash", "hiddenPinSalt", "hiddenPinFails",
    "hiddenPinLockoutUntil",
    // Learned behaviour / history.
    "launchCounts", "launchHours", "recent",
    "recentPackages", "recentPackageTimes",
    "topicAffinity", "srcAffinity", "outsideInterests",
    "outsideInterestInbox", "lastLearnScanMs",
    "lastUsageLearnMs", "mixNewsScore",
    "mixEntertainmentScore",
    // v132 Intent Engine learned profile/feedback and
    // transient pause state. Explicit engine choices
    // (enabled/reasons/sensitivity) may travel; what it
    // learned on this phone may not.
    "intentProfileV132", "intentPausedUntil",
    // Device-measured geometry.
    "capsuleAnchorsPx", "capsuleFrames",
    "capsuleFrameTopDp", "capsuleFrameScreenWDp",
    "capsuleFrameScreenHDp", "dockFrameTopDp",
    "dockFrameBottomDp", "dockFrameScreenWDp",
    "dockFrameScreenHDp", "dockCentreDp",
    "dockCentreHeightDp", "dockCentreScreenWDp",
    "dockCentreScreenHDp",
    // Transient / one-off state.
    "pendingWidgetId", "pendingWidgetPage",
    "pendingWidgetProvider", "lastLogicalPage",
    "setupWizardStep", "setupWizardForce",
    "tutorialStep", "gesturePromptShown",
    "taskbarShowcaseSeen", "weather_code")

/** Prefixes excluded wholesale (widget ids, frames). */
val BACKUP_EXCLUDED_PREFIXES = listOf(
    "placedWidgets", "hiddenPin", "intentProfile")

fun backupKeyAllowed(key: String): Boolean =
    key.isNotEmpty() && key.length <= 80 &&
        key.all { it.isLetterOrDigit() || it == '_' } &&
        key !in BACKUP_EXCLUDED_KEYS &&
        BACKUP_EXCLUDED_PREFIXES.none { key.startsWith(it) }

/** Typed value so Int/Float/Long survive exactly. */
sealed class BackupValue {
    data class Bool(val v: Boolean) : BackupValue()
    data class IntV(val v: Int) : BackupValue()
    data class LongV(val v: Long) : BackupValue()
    data class FloatV(val v: Float) : BackupValue()
    data class Str(val v: String) : BackupValue()
    data class StrSet(val v: Set<String>) : BackupValue()
}

fun backupValueOf(raw: Any?): BackupValue? = when (raw) {
    is Boolean -> BackupValue.Bool(raw)
    is Int -> BackupValue.IntV(raw)
    is Long -> BackupValue.LongV(raw)
    is Float -> if (raw.isFinite()) BackupValue.FloatV(raw)
        else null
    is String -> if (raw.length <= BACKUP_MAX_STRING)
        BackupValue.Str(raw) else null
    is Set<*> -> {
        val strs = raw.filterIsInstance<String>()
        if (strs.size == raw.size && strs.size <= 2000 &&
            strs.all { it.length <= 500 })
            BackupValue.StrSet(strs.toSet()) else null
    }
    else -> null
}

private fun jsonEscape(s: String): String {
    val b = StringBuilder(s.length + 8)
    for (c in s) when (c) {
        '"' -> b.append("\\\"")
        '\\' -> b.append("\\\\")
        '\n' -> b.append("\\n")
        '\r' -> b.append("\\r")
        '\t' -> b.append("\\t")
        '\b' -> b.append("\\b")
        '' -> b.append("\\f")
        else -> if (c < ' ')
            b.append("\\u%04x".format(c.code)) else b.append(c)
    }
    return b.toString()
}

/** Serialise the exportable subset of [all] prefs. */
fun encodeBackup(all: Map<String, *>,
                 versionCode: Int,
                 exportedAtMs: Long): String {
    val entries = all.entries
        .filter { backupKeyAllowed(it.key) }
        .mapNotNull { e -> backupValueOf(e.value)
            ?.let { e.key to it } }
        .sortedBy { it.first }
    val b = StringBuilder()
    b.append("{\"app\":\"book-launcher\",\"format\":")
    b.append(BACKUP_FORMAT)
    b.append(",\"versionCode\":").append(versionCode)
    b.append(",\"exportedAt\":").append(exportedAtMs)
    b.append(",\"prefs\":{")
    entries.forEachIndexed { i, (key, v) ->
        if (i > 0) b.append(',')
        b.append('"').append(jsonEscape(key)).append("\":")
        when (v) {
            is BackupValue.Bool ->
                b.append("{\"t\":\"b\",\"v\":").append(v.v)
                    .append('}')
            is BackupValue.IntV ->
                b.append("{\"t\":\"i\",\"v\":").append(v.v)
                    .append('}')
            is BackupValue.LongV ->
                b.append("{\"t\":\"l\",\"v\":").append(v.v)
                    .append('}')
            is BackupValue.FloatV ->
                b.append("{\"t\":\"f\",\"v\":").append(v.v)
                    .append('}')
            is BackupValue.Str ->
                b.append("{\"t\":\"s\",\"v\":\"")
                    .append(jsonEscape(v.v)).append("\"}")
            is BackupValue.StrSet -> {
                b.append("{\"t\":\"ss\",\"v\":[")
                v.v.sorted().forEachIndexed { j, s ->
                    if (j > 0) b.append(',')
                    b.append('"').append(jsonEscape(s))
                        .append('"')
                }
                b.append("]}")
            }
        }
    }
    b.append("}}")
    return b.toString()
}

/** Minimal strict JSON parser (objects, arrays, strings,
 *  numbers, booleans, null) — no new dependency, and
 *  unit-testable off-device unlike org.json stubs. */
class BackupJsonParser(private val text: String) {
    private var pos = 0
    private fun fail(): Nothing =
        throw IllegalArgumentException("bad json @$pos")
    private fun ws() {
        while (pos < text.length && text[pos] in " \t\n\r")
            pos++
    }
    private fun peek(): Char {
        ws(); if (pos >= text.length) fail()
        return text[pos]
    }
    fun parse(): Any? {
        val v = value(); ws()
        if (pos != text.length) fail()
        return v
    }
    private fun value(): Any? = when (peek()) {
        '{' -> obj()
        '[' -> arr()
        '"' -> string()
        't' -> lit("true", true)
        'f' -> lit("false", false)
        'n' -> lit("null", null)
        else -> number()
    }
    private fun lit(word: String, v: Any?): Any? {
        if (!text.startsWith(word, pos)) fail()
        pos += word.length; return v
    }
    private fun obj(): Map<String, Any?> {
        pos++; val out = LinkedHashMap<String, Any?>()
        if (peek() == '}') { pos++; return out }
        while (true) {
            if (peek() != '"') fail()
            val key = string()
            if (peek() != ':') fail(); pos++
            out[key] = value()
            when (peek()) {
                ',' -> pos++
                '}' -> { pos++; return out }
                else -> fail()
            }
        }
    }
    private fun arr(): List<Any?> {
        pos++; val out = mutableListOf<Any?>()
        if (peek() == ']') { pos++; return out }
        while (true) {
            out += value()
            when (peek()) {
                ',' -> pos++
                ']' -> { pos++; return out }
                else -> fail()
            }
        }
    }
    private fun string(): String {
        pos++; val b = StringBuilder()
        while (true) {
            if (pos >= text.length) fail()
            val c = text[pos++]
            when (c) {
                '"' -> return b.toString()
                '\\' -> {
                    if (pos >= text.length) fail()
                    when (val e = text[pos++]) {
                        '"' -> b.append('"')
                        '\\' -> b.append('\\')
                        '/' -> b.append('/')
                        'n' -> b.append('\n')
                        'r' -> b.append('\r')
                        't' -> b.append('\t')
                        'b' -> b.append('\b')
                        'f' -> b.append('')
                        'u' -> {
                            if (pos + 4 > text.length) fail()
                            val hex = text.substring(pos,
                                pos + 4)
                            val code = hex.toIntOrNull(16)
                                ?: fail()
                            pos += 4
                            b.append(code.toChar())
                        }
                        else -> fail()
                    }
                }
                else -> {
                    if (c < ' ') fail()
                    b.append(c)
                }
            }
        }
    }
    private fun number(): Any {
        val start = pos
        if (pos < text.length && text[pos] == '-') pos++
        var digits = 0
        while (pos < text.length && text[pos].isDigit()) {
            pos++; digits++
        }
        var isFloat = false
        if (pos < text.length && text[pos] == '.') {
            isFloat = true; pos++
            var frac = 0
            while (pos < text.length &&
                text[pos].isDigit()) { pos++; frac++ }
            if (frac == 0) fail()
        }
        if (pos < text.length && text[pos] in "eE") {
            isFloat = true; pos++
            if (pos < text.length && text[pos] in "+-") pos++
            var exp = 0
            while (pos < text.length &&
                text[pos].isDigit()) { pos++; exp++ }
            if (exp == 0) fail()
        }
        if (digits == 0) fail()
        val raw = text.substring(start, pos)
        return if (isFloat) raw.toDoubleOrNull() ?: fail()
        else raw.toLongOrNull() ?: fail()
    }
}

data class ParsedBackup(val versionCode: Int,
                        val exportedAtMs: Long,
                        val prefs: Map<String, BackupValue>)

/** Validate a backup file's text. Returns null for
 *  anything that is not a well-formed Boo(k) backup of
 *  a format this build understands. Excluded keys in a
 *  crafted file are dropped, never applied. */
fun decodeBackup(text: String): ParsedBackup? {
    if (text.length > BACKUP_MAX_BYTES) return null
    val root = try {
        BackupJsonParser(text).parse()
    } catch (e: Exception) { return null }
    val obj = root as? Map<*, *> ?: return null
    if (obj["app"] != "book-launcher") return null
    val format = (obj["format"] as? Number)?.toInt()
        ?: return null
    if (format < 1 || format > BACKUP_FORMAT) return null
    val prefsObj = obj["prefs"] as? Map<*, *> ?: return null
    if (prefsObj.size > BACKUP_MAX_KEYS) return null
    val out = LinkedHashMap<String, BackupValue>()
    for ((k, v) in prefsObj) {
        val key = k as? String ?: return null
        if (!backupKeyAllowed(key)) continue
        val entry = v as? Map<*, *> ?: return null
        val value: BackupValue = when (entry["t"]) {
            "b" -> BackupValue.Bool(
                entry["v"] as? Boolean ?: return null)
            "i" -> {
                val n = (entry["v"] as? Number)
                    ?: return null
                if (n.toLong() !in Int.MIN_VALUE.toLong()..
                    Int.MAX_VALUE.toLong()) return null
                BackupValue.IntV(n.toInt())
            }
            "l" -> BackupValue.LongV(
                (entry["v"] as? Number)?.toLong()
                    ?: return null)
            "f" -> {
                val d = (entry["v"] as? Number)?.toDouble()
                    ?: return null
                if (!d.isFinite()) return null
                BackupValue.FloatV(d.toFloat())
            }
            "s" -> {
                val s = entry["v"] as? String ?: return null
                if (s.length > BACKUP_MAX_STRING) return null
                BackupValue.Str(s)
            }
            "ss" -> {
                val list = entry["v"] as? List<*>
                    ?: return null
                if (list.size > 2000) return null
                val strs = list.map {
                    it as? String ?: return null }
                if (strs.any { it.length > 500 }) return null
                BackupValue.StrSet(strs.toSet())
            }
            else -> return null
        }
        out[key] = value
    }
    return ParsedBackup(
        (obj["versionCode"] as? Number)?.toInt() ?: 0,
        (obj["exportedAt"] as? Number)?.toLong() ?: 0L,
        out)
}

private fun backupPrefs(context: Context) =
    context.getSharedPreferences("foldduo",
        Context.MODE_PRIVATE)

fun exportBackupText(context: Context): String =
    encodeBackup(backupPrefs(context).all,
        CURRENT_VERSION_CODE, System.currentTimeMillis())

private fun preImportFile(context: Context) =
    File(context.filesDir, "pre-import-backup.json")

fun hasPreImportBackup(context: Context): Boolean =
    try { preImportFile(context).let {
        it.isFile && it.length() in 1..BACKUP_MAX_BYTES } }
    catch (e: Exception) { false }

/**
 * Replace the exportable subset of prefs with [backup].
 * Excluded keys on this phone (PIN, learned data,
 * geometry) are left exactly as they are. The current
 * settings are first saved internally so the import
 * can be undone. Synchronous commit: the caller
 * restarts the process straight after, and apply()
 * could lose the write.
 */
fun applyBackup(context: Context,
                backup: ParsedBackup): Boolean {
    return try {
        preImportFile(context).writeText(
            exportBackupText(context))
        val sp = backupPrefs(context)
        val edit = sp.edit()
        for (key in sp.all.keys)
            if (backupKeyAllowed(key)) edit.remove(key)
        for ((key, v) in backup.prefs) when (v) {
            is BackupValue.Bool -> edit.putBoolean(key, v.v)
            is BackupValue.IntV -> edit.putInt(key, v.v)
            is BackupValue.LongV -> edit.putLong(key, v.v)
            is BackupValue.FloatV -> edit.putFloat(key, v.v)
            is BackupValue.Str -> edit.putString(key, v.v)
            is BackupValue.StrSet ->
                edit.putStringSet(key, v.v)
        }
        // An imported setup is a finished setup: never
        // drop the user into the wizard after a restore.
        edit.putBoolean("setupWizardDone", true)
        edit.putBoolean("setupWizardForce", false)
        edit.commit()
    } catch (e: Exception) { false }
}

fun readBackupFrom(context: Context,
                   uri: Uri): ParsedBackup? = try {
    context.contentResolver.openInputStream(uri)?.use {
        val bytes = it.readBytes()
        if (bytes.size > BACKUP_MAX_BYTES) null
        else decodeBackup(String(bytes, Charsets.UTF_8))
    }
} catch (e: Exception) { null }

fun readPreImportBackup(context: Context): ParsedBackup? =
    try {
        val f = preImportFile(context)
        if (!f.isFile || f.length() > BACKUP_MAX_BYTES)
            null
        else decodeBackup(f.readText())
    } catch (e: Exception) { null }

/** Restart into a clean process so every singleton
 *  (Prefs, capsule, taskbar) re-reads restored values. */
fun restartAfterImport(context: Context) {
    try {
        val intent = context.packageManager
            .getLaunchIntentForPackage(context.packageName)
        if (intent != null) {
            val restart = Intent.makeRestartActivityTask(
                intent.component)
            context.startActivity(restart)
        }
    } catch (e: Exception) { }
    Runtime.getRuntime().exit(0)
}

/** Settings › Privacy & learning › Your data section. */
@Composable
fun BackupSettings() {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var status by remember { mutableStateOf<String?>(null) }
    var pending by remember {
        mutableStateOf<ParsedBackup?>(null) }
    var undoAvailable by remember {
        mutableStateOf(hasPreImportBackup(context)) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(
            "application/json")) { uri ->
        status = if (uri == null) null else try {
            context.contentResolver.openOutputStream(uri)
                ?.use { it.write(exportBackupText(context)
                    .toByteArray(Charsets.UTF_8)) }
                ?: throw IllegalStateException("no stream")
            tr("Settings exported.")
        } catch (e: Exception) {
            tr("Export failed. Try another location.")
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val parsed = readBackupFrom(context, uri)
            if (parsed == null) status = tr(
                "That file is not a Boo(k) settings backup.")
            else { status = null; pending = parsed }
        }
    }

    Spacer(Modifier.height(14.dp))
    Text(tr("Export / import settings"),
        color = theme.onSheet,
        fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    Text(tr("Save your settings, layout and categories to a file, or restore them from one. The file picker can use Google Drive, OneDrive or this phone — Boo(k) never sees your account. Your PIN, learned behaviour and widgets are not included; widgets are re-added by hand after an import."),
        color = theme.onSheet.copy(alpha = .72f),
        fontSize = 13.sp, lineHeight = 19.sp,
        modifier = Modifier.padding(vertical = 6.dp))
    Row {
        Button(onClick = {
            exportLauncher.launch("book-settings.json")
        }, shape = RoundedCornerShape(50)) {
            Text(tr("Export settings")) }
        Spacer(Modifier.padding(horizontal = 4.dp))
        OutlinedButton(onClick = {
            importLauncher.launch(arrayOf(
                "application/json", "text/plain", "*/*"))
        }, shape = RoundedCornerShape(50)) {
            Text(tr("Import settings"),
                color = theme.onSheet) }
    }
    if (undoAvailable) {
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = {
            val prev = readPreImportBackup(context)
            if (prev == null) status = tr(
                "That file is not a Boo(k) settings backup.")
            else pending = prev
        }, shape = RoundedCornerShape(50)) {
            Text(tr("Undo last import"),
                color = theme.onSheet) }
    }
    status?.let {
        Spacer(Modifier.height(8.dp))
        Text(it, color = theme.onSheet.copy(alpha = .85f),
            fontSize = 13.sp, lineHeight = 19.sp)
    }
    pending?.let { backup ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(tr("Import settings?")) },
            text = { Text(tr("This replaces your current settings, layout and categories with the ones in the file. Your PIN stays as it is on this phone. Boo(k) restarts to apply them, and you can undo the import afterwards in this section.")) },
            confirmButton = {
                Button(onClick = {
                    pending = null
                    if (applyBackup(context, backup)) {
                        undoAvailable = true
                        restartAfterImport(context)
                    } else status = tr(
                        "Import failed. Nothing was changed.")
                }) { Text(tr("Import")) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) {
                    Text(tr("Cancel")) }
            })
    }
}
