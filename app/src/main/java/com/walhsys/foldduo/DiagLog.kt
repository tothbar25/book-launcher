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

/** v204 (Section 2): ONE diagnostics line for
 *  an overlay window-geometry change that
 *  syncWindowParams actually APPLIED while
 *  the capsule mode was Expanded — the
 *  geometry-flap suspect of the
 *  capsule-fornow-scroll diagnosis (Part B):
 *  if the sheet's window params change
 *  mid-episode (e.g. a notification repost
 *  re-deriving a non-Expanded applied state),
 *  the window shrinks under the user's
 *  finger and every in-card drag on the
 *  overlay dies. Old -> new geometry plus
 *  the trigger context the call site had:
 *  which funnel applied it (via), the
 *  machine's target/applied states and the
 *  overlay phase. Pure, tested. */
fun overlayGeometryDiagLine(
        via: String,
        oldWidth: Int, oldHeight: Int,
        oldX: Int, oldY: Int,
        newWidth: Int, newHeight: Int,
        newX: Int, newY: Int,
        machineState: String,
        machineApplied: String,
        phase: Int): String =
    "overlay-geometry applied while Expanded" +
        " via=$via" +
        " ${oldWidth}x${oldHeight}@$oldX,$oldY" +
        " -> ${newWidth}x${newHeight}@$newX,$newY" +
        " machine=$machineState/$machineApplied" +
        " phase=$phase"
