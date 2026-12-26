package com.walhsys.foldduo

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** v204 (Section 2): a minimal on-device
 *  diagnostics log for the launcher. The
 *  Browser has carried one since its diag
 *  builds; the launcher's own was removed
 *  in v125 (a SharedPreferences ring, purged
 *  at startup), leaving only the crash log —
 *  so an instrumentation line like the
 *  overlay geometry entry below had nowhere
 *  to land. This is deliberately tiny:
 *  append-only lines in files/diag/, capped,
 *  never throws, no UI of its own (the safe
 *  screen's Share includes the tail). It
 *  exists to answer ONE question per entry
 *  on Barney's device, not as a general
 *  logging framework. */
object DiagLog {
    private const val DIR = "diag"
    private const val NAME = "diag-log.txt"
    private const val MAX_LINES = 200

    private fun file(context: Context): File =
        File(File(context.filesDir, DIR)
            .apply { mkdirs() }, NAME)

    /** Append one line (timestamped). Never
     *  throws — diagnostics must not be able
     *  to break the surface they observe. */
    fun log(context: Context, line: String) {
        try {
            val stamp = SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss.SSS",
                Locale.UK).format(Date())
            val f = file(context)
            f.appendText("[$stamp] $line\n")
            // Bound the file: keep the newest
            // MAX_LINES lines.
            val lines = f.readLines()
            if (lines.size > MAX_LINES)
                f.writeText(lines.takeLast(MAX_LINES)
                    .joinToString("\n", postfix = "\n"))
        } catch (e: Throwable) { }
        try {
            android.util.Log.i("BookDiag", line)
        } catch (e: Throwable) { }
    }

    /** The log's current contents ("" when
     *  nothing has been recorded). */
    fun recent(context: Context): String = try {
        file(context).takeIf { it.exists() }
            ?.readText() ?: ""
    } catch (e: Throwable) { "" }
}

/** v206: the Settings › About & access ›
 *  Share diagnostics text — the SAME
 *  composition the safe screen's Share crash
 *  log uses (a heading plus the log tail),
 *  with a plain-language intro standing in
 *  for the crash report. Until v206 the log
 *  could only leave the phone via that safe
 *  screen, which appears only after a crash,
 *  so the v205 geometry evidence had no
 *  door. Pure: the caller passes the intro
 *  (already translated) and the tail from
 *  [DiagLog.recent]. The log itself is never
 *  cleared or reset by sharing. */
fun diagnosticsShareText(
        intro: String, logTail: String): String =
    intro + "\n\n--- Diagnostics (v204) ---\n" +
        logTail.ifBlank { "(no entries)" }

/** v204 (Section 2): ONE diagnostics line for
 *  an overlay window-geometry change that
 *  syncWindowParams actually APPLIED while
 *  the capsule mode was Expanded — the
 *  geometry-flap suspect of the
 *  capsule-fornow-scroll diagnosis (Part B).
 *  v205 (Step 2): the line is RESHAPED for
 *  the window applier — it now records EVERY
 *  geometry application the applier commands
 *  (any mode), because the applier is the
 *  parity checker for the rewrite: a correct
 *  overlay shows applications ONLY at the
 *  sanctioned beats (the via field names the
 *  beat: a flip-beat target change, a settle,
 *  a landing, a touch-end flush), never
 *  mid-episode and never during a touch
 *  stream. Old -> new geometry plus the
 *  applier context: its target, the kind
 *  being applied and the sheet span. Pure,
 *  tested. */
fun overlayGeometryDiagLine(
        via: String,
        oldWidth: Int, oldHeight: Int,
        oldX: Int, oldY: Int,
        newWidth: Int, newHeight: Int,
        newX: Int, newY: Int,
        target: String,
        applied: String,
        sheet: Boolean): String =
    "overlay-geometry apply" +
        " via=$via" +
        " ${oldWidth}x${oldHeight}@$oldX,$oldY" +
        " -> ${newWidth}x${newHeight}@$newX,$newY" +
        " target=$target applied=$applied" +
        " sheet=$sheet"
