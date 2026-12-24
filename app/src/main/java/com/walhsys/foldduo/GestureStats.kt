package com.walhsys.foldduo

import android.content.Context
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * v157 gesture data hooks (Barney 23 Dec: can
 * gesture user data be pulled from apps and
 * analysed for issues?). Answer built in: opt-in
 * only (default OFF), on-device only, aggregate
 * counts only — gesture id + outcome
 * (fired/blocked/cancelled), never positions,
 * timings, app names or content, never synced,
 * never exported, resettable here, wiped with
 * Wipe my data level 1+. Lets Barney/us see e.g.
 * "swipe-up blocked 40% of the time" from his
 * own phone instead of guessing.
 */

enum class GestureOutcome { FIRED, BLOCKED, CANCELLED }

data class GestureCount(val fired: Int = 0,
                        val blocked: Int = 0,
                        val cancelled: Int = 0) {
    val total: Int get() = fired + blocked + cancelled
}

/** Pure: "id|fired|blocked|cancelled" lines. */
fun parseGestureStats(raw: String):
        Map<String, GestureCount> =
    raw.lines().mapNotNull { line ->
        val p = line.split("|")
        if (p.size != 4 || p[0].isBlank()) null
        else p[0] to GestureCount(
            p[1].toIntOrNull() ?: 0,
            p[2].toIntOrNull() ?: 0,
            p[3].toIntOrNull() ?: 0)
    }.toMap()

fun serialiseGestureStats(
        stats: Map<String, GestureCount>): String =
    stats.entries.sortedBy { it.key }.joinToString("\n") {
        "${it.key}|${it.value.fired}|" +
            "${it.value.blocked}|${it.value.cancelled}" }

/** Pure record step. Unknown ids are kept (future
 *  gestures), counts cap so the file stays tiny. */
fun recordGestureCount(
        stats: Map<String, GestureCount>,
        id: String, outcome: GestureOutcome):
        Map<String, GestureCount> {
    if (id.isBlank() || id.contains('|')) return stats
    val cur = stats[id] ?: GestureCount()
    val next = when (outcome) {
        GestureOutcome.FIRED ->
            cur.copy(fired = (cur.fired + 1)
                .coerceAtMost(1_000_000))
        GestureOutcome.BLOCKED ->
            cur.copy(blocked = (cur.blocked + 1)
                .coerceAtMost(1_000_000))
        GestureOutcome.CANCELLED ->
            cur.copy(cancelled = (cur.cancelled + 1)
                .coerceAtMost(1_000_000))
    }
    return stats + (id to next)
}

/** Plain summary lines, worst blocked-rate first
 *  so issues surface. Pure. */
fun gestureStatsSummary(
        stats: Map<String, GestureCount>): List<String> =
    stats.entries.filter { it.value.total > 0 }
        .sortedByDescending {
            if (it.value.total == 0) 0.0
            else it.value.blocked.toDouble() /
                it.value.total }
        .map { (id, c) ->
            val blockedPct = if (c.total == 0) 0
                else c.blocked * 100 / c.total
            "$id: ${c.fired} fired, ${c.blocked} " +
                "blocked ($blockedPct%), " +
                "${c.cancelled} cancelled"
        }

object GestureStats {
    private const val PREFS = "gesture_stats"
    private const val KEY_ON = "optIn"
    private const val KEY_DATA = "counts"

    fun enabled(ctx: Context): Boolean =
        ctx.getSharedPreferences(PREFS,
            Context.MODE_PRIVATE)
            .getBoolean(KEY_ON, false)

    fun setEnabled(ctx: Context, on: Boolean) {
        ctx.getSharedPreferences(PREFS,
            Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ON, on).apply()
    }

    /** Hook called from gesture detectors. No-op
     *  unless Barney opted in. Aggregate only. */
    fun record(ctx: Context, id: String,
               outcome: GestureOutcome) {
        try {
            val sp = ctx.getSharedPreferences(PREFS,
                Context.MODE_PRIVATE)
            if (!sp.getBoolean(KEY_ON, false)) return
            val next = recordGestureCount(
                parseGestureStats(
                    sp.getString(KEY_DATA, "") ?: ""),
                id, outcome)
            sp.edit().putString(KEY_DATA,
                serialiseGestureStats(next)).apply()
        } catch (e: Exception) { }
    }

    fun summary(ctx: Context): List<String> =
        gestureStatsSummary(parseGestureStats(
            ctx.getSharedPreferences(PREFS,
                Context.MODE_PRIVATE)
                .getString(KEY_DATA, "") ?: ""))

    fun reset(ctx: Context) {
        ctx.getSharedPreferences(PREFS,
            Context.MODE_PRIVATE).edit()
            .remove(KEY_DATA).apply()
    }
}

/** Settings > Gestures & haptics > Gestures:
 *  opt-in switch + aggregate summary + reset. */
@Composable
fun GestureStatsSettings() {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var on by remember {
        mutableStateOf(GestureStats.enabled(context)) }
    var tick by remember { mutableStateOf(0) }
    Spacer(Modifier.height(12.dp))
    SettingSwitch("Gesture statistics",
        "Optional, off by default. Counts only how " +
            "often each gesture fired, was blocked " +
            "or was cancelled, on this phone only — " +
            "no positions, timings or app names, " +
            "never synced or shared. Helps spot " +
            "gestures that keep failing.",
        on) {
        on = it
        GestureStats.setEnabled(context, it)
        tick++
    }
    if (on) {
        val lines = remember(tick) {
            GestureStats.summary(context) }
        if (lines.isEmpty())
            Text(tr("No gestures counted yet."),
                color = theme.onSheet.copy(alpha = .68f),
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 4.dp))
        else lines.forEach { line ->
            Text(line,
                color = theme.onSheet.copy(alpha = .8f),
                fontSize = 12.sp,
                modifier = Modifier.padding(vertical = 2.dp))
        }
        OutlinedButton(onClick = {
            GestureStats.reset(context); tick++
        }) { Text(tr("Reset gesture statistics"),
            color = theme.onSheet) }
    }
}
