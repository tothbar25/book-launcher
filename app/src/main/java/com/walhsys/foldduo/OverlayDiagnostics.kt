package com.walhsys.foldduo

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** v114 (Barney: 0/2 fixed in v113 — expanded
 *  capsule still 110px low, Library sheet still
 *  not under the nav bar): on-device diagnostics
 *  so the next report is evidence, not another
 *  guess. Bounded ring (60 lines), persisted in
 *  a private prefs file so it survives the
 *  overlay service / Library activity ending,
 *  shown in Settings > About & access > Version.
 *  Local only, never leaves the device, no
 *  notification content — window geometry only. */
object OverlayDiagnostics {
    private const val PREFS = "overlay_diag"
    private const val KEY = "lines"
    private const val MAX = 60
    private val lock = Any()
    private val lines = ArrayDeque<String>()

    fun log(context: Context, tag: String, msg: String) {
        val stamp = SimpleDateFormat("HH:mm:ss",
            Locale.US).format(Date())
        val line = "$stamp $tag $msg"
        synchronized(lock) {
            if (lines.isEmpty()) lines.addAll(
                readPersisted(context))
            // v124 battery: calibration retries logged
            // the same line every 40ms, each persisting
            // the whole ring. Collapse consecutive
            // duplicates (ignoring the timestamp).
            val last = lines.lastOrNull()
            if (last != null &&
                last.substringAfter(' ') ==
                    line.substringAfter(' '))
                return
            lines.addLast(line)
            while (lines.size > MAX) lines.removeFirst()
            try {
                context.getSharedPreferences(PREFS,
                    Context.MODE_PRIVATE).edit()
                    .putString(KEY, lines.joinToString("\n"))
                    .apply()
            } catch (e: Exception) { }
        }
    }

    fun snapshot(context: Context): List<String> =
        synchronized(lock) {
            if (lines.isEmpty()) lines.addAll(
                readPersisted(context))
            lines.toList() }

    private fun readPersisted(context: Context):
            List<String> = try {
        context.getSharedPreferences(PREFS,
            Context.MODE_PRIVATE).getString(KEY, null)
            ?.split("\n")?.filter { it.isNotBlank() }
            ?: emptyList()
    } catch (e: Exception) { emptyList() }
}

/** Pure: one diagnostics line for a window frame,
 *  so the format is unit-tested and identical in
 *  capsule/Library logs. */
fun overlayDiagFrame(tag: String, locX: Int, locY: Int,
                     viewW: Int, viewH: Int,
                     paramsX: Int, paramsY: Int,
                     paramsW: Int, paramsH: Int,
                     flags: Int, gravity: Int): String =
    "$tag loc=($locX,$locY) view=${viewW}x$viewH " +
    "params=($paramsX,$paramsY ${paramsW}x$paramsH) " +
    "flags=0x${flags.toString(16)} " +
    "gravity=0x${gravity.toString(16)}"

/** v114 pure: explicit full-display window size.
 *  MATCH_PARENT (-1) for an overlay/activity
 *  window means the INSET parent frame (below
 *  status bar, above nav bar on Samsung) — that
 *  is the 110px capsule drop and the Library
 *  nav strip. Explicit maximum-bounds pixels +
 *  LAYOUT_IN_SCREEN|LAYOUT_NO_LIMITS +
 *  fitInsetsTypes=0 + gravity TOP is the only
 *  combination that asks for the physical
 *  display. Never returns MATCH_PARENT. */
fun fullDisplayWindowSizePx(maxWPx: Int,
                            maxHPx: Int): Pair<Int, Int> =
    maxWPx.coerceAtLeast(1) to maxHPx.coerceAtLeast(1)

/** v114 pure: full-display flag bits
 *  (FLAG_LAYOUT_IN_SCREEN 0x100 |
 *  FLAG_LAYOUT_NO_LIMITS 0x200) OR-ed into any
 *  base flags, idempotent. */
fun fullDisplayOverlayFlags(base: Int): Int =
    base or 0x100 or 0x200
