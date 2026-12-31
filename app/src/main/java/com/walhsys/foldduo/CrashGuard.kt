package com.walhsys.foldduo

import android.app.Application
import android.content.Context
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** v31.1 crash guard + safe mode.
 *
 * v30 and v31 both crash-looped on Barney's phone with no stack
 * trace available, so each fix was guesswork. From now on an
 * uncaught exception:
 *  1. writes the full stack trace to filesDir/crash/last-crash.txt
 *     (plus a short summary in prefs),
 *  2. arms safe mode, so the NEXT launch of MainActivity shows a
 *     minimal safe screen with the summary instead of crash-looping
 *     as the home app, with copy/share of the log and a
 *     "try normal launch" button that disarms safe mode, then
 *  3. delegates to the previous handler, so the process still dies
 *     exactly as Android expects (system "keeps stopping" dialog).
 * The handler itself is fully guarded: it must never throw.
 */
object CrashGuard {
    // v32.1: crash state lives in its OWN prefs file. It used to
    // share "foldduo" with launcher settings — if those prefs
    // were the corruption crashing launch, safe mode armed/read
    // through the same broken file.
    private const val PREFS = "book_crash"
    private const val LEGACY_PREFS = "foldduo"
    private const val KEY_SAFE = "orbitSafeMode"
    private const val KEY_SUMMARY = "orbitLastCrashSummary"
    // v32: safe mode is version-scoped. A crash in an older build
    // must not trap the fixed build in safe mode on first launch
    // (v31.1 armed it; v32 must open normally).
    private const val KEY_SAFE_VERSION = "orbitSafeModeVersion"
    private const val KEY_TIMES = "orbitCrashTimes"
    @Volatile private var installed = false

    fun install(context: Context) {
        if (installed) return
        installed = true
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            try { record(appContext, thread, error) } catch (e: Throwable) { }
            // Never swallow: hand back to the system handler so the
            // process terminates normally.
            if (previous != null) previous.uncaughtException(thread, error)
            else {
                try { android.os.Process.killProcess(android.os.Process.myPid()) }
                catch (e: Throwable) { }
                System.exit(10)
            }
        }
    }

    /** Record + arm safe mode (also used by MainActivity's
     *  guarded onCreate catch). Never throws. */
    fun recordCrash(context: Context, error: Throwable) {
        try { record(context, Thread.currentThread(), error) }
        catch (e: Throwable) { }
    }

    private fun record(context: Context, thread: Thread, error: Throwable) {
        val whenText = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.UK)
            .format(Date())
        val sw = StringWriter()
        error.printStackTrace(PrintWriter(sw))
        var versionCode = -1L
        val version = try {
            val pi = context.packageManager.getPackageInfo(context.packageName, 0)
            versionCode = pi.longVersionCode
            "${pi.versionName} (${pi.longVersionCode})"
        } catch (e: Throwable) { "unknown" }
        val report = buildString {
            appendLine("Boo(k) Launcher crash")
            appendLine("When: $whenText")
            appendLine("Version: $version")
            // v196 (Step 5.1, EXTRACTION-PLAN §1.2): the
            // shared-core version rides in diagnostics
            // from the first adopting build on.
            appendLine("Core: ${com.walhsys.bookcore.BookCore.VERSION}")
            appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
            appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            appendLine("Thread: ${thread.name}")
            appendLine()
            append(sw.toString())
        }
        try {
            val dir = File(context.filesDir, "crash").apply { mkdirs() }
            File(dir, "last-crash.txt").writeText(report)
        } catch (e: Throwable) { }
        // Short summary for the safe screen: exception + first
        // Boo(k) frame, e.g. "IllegalStateException: ... at
        // MainActivity.kt:1234".
        val bookFrame = error.stackTrace.firstOrNull {
            it.className.startsWith("com.walhsys.foldduo") }
        val summary = buildString {
            append(error.javaClass.simpleName)
            error.message?.takeIf { it.isNotBlank() }?.let { append(": $it") }
            if (bookFrame != null) append(
                "\nat ${bookFrame.fileName}:${bookFrame.lineNumber}" +
                    " (${bookFrame.methodName})")
            append("\n$whenText · Boo(k) $version")
        }.take(600)
        try {
            // commit(), not apply(): the process is about to die.
            // v216 (trace §6 item 5): the crash-time ring —
            // the diagnostics tripwire. Bounded to the
            // last 50 crashes; crashCountSince reads it.
            val sp = context.getSharedPreferences(
                PREFS, Context.MODE_PRIVATE)
            val times = (sp.getString(KEY_TIMES, "")
                ?.split(",")?.mapNotNull {
                    it.toLongOrNull() } ?: emptyList()) +
                System.currentTimeMillis()
            sp.edit()
                .putBoolean(KEY_SAFE, true)
                .putLong(KEY_SAFE_VERSION, versionCode)
                .putString(KEY_SUMMARY, summary)
                .putString(KEY_TIMES, times.takeLast(50)
                    .joinToString(","))
                .commit()
        } catch (e: Throwable) { }
        // v237 (S-PERF-1): DiagLog is queued
        // behind a background writer now (the
        // perf fix) — a crash must not take the
        // undrained lines with it. Force the
        // queue onto disk here, bounded, before
        // the handler hands back to the system
        // and the process dies: the lines that
        // led to this crash are the evidence
        // the record exists to sit beside.
        try { DiagLog.flushBounded(context) }
        catch (e: Throwable) { }
    }

    /** v216: recorded crash times (epoch ms, oldest
     *  first, bounded). The tripwire the refresh-loop
     *  trace asked for: a crash loop is visible as a
     *  count, not discovered as a metronome. */
    fun crashTimes(context: Context): List<Long> = try {
        context.getSharedPreferences(PREFS,
            Context.MODE_PRIVATE)
            .getString(KEY_TIMES, null)
            ?.split(",")?.mapNotNull { it.toLongOrNull() }
            ?: emptyList()
    } catch (e: Throwable) { emptyList() }

    fun crashCountSince(context: Context,
                        sinceMs: Long): Int =
        crashTimes(context).count { it >= sinceMs }

    fun safeModeArmed(context: Context): Boolean = try {
        val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // One-time legacy read: v31.1/v32 armed in "foldduo".
        if (!sp.contains(KEY_SAFE)) try {
            val legacy = context.getSharedPreferences(
                LEGACY_PREFS, Context.MODE_PRIVATE)
            if (legacy.contains(KEY_SAFE)) {
                sp.edit().putBoolean(KEY_SAFE,
                        legacy.getBoolean(KEY_SAFE, false))
                    .putLong(KEY_SAFE_VERSION,
                        legacy.getLong(KEY_SAFE_VERSION, -1L))
                    .putString(KEY_SUMMARY,
                        legacy.getString(KEY_SUMMARY, null)).commit()
                legacy.edit().remove(KEY_SAFE)
                    .remove(KEY_SAFE_VERSION).remove(KEY_SUMMARY).apply()
            }
        } catch (e: Throwable) { }
        if (!sp.getBoolean(KEY_SAFE, false)) false
        else {
            val current = context.packageManager
                .getPackageInfo(context.packageName, 0).longVersionCode
            val armedFor = sp.getLong(KEY_SAFE_VERSION, -1L)
            if (armedFor == current) true
            else {
                // Armed by an older build (or pre-v32, no version):
                // this build gets a normal launch.
                sp.edit().putBoolean(KEY_SAFE, false).apply()
                false
            }
        }
    } catch (e: Throwable) { false }

    fun lastCrashSummary(context: Context): String = try {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_SUMMARY, null)
    } catch (e: Throwable) { null } ?: "No crash summary recorded."

    fun lastCrashReport(context: Context): String = try {
        File(File(context.filesDir, "crash"), "last-crash.txt")
            .takeIf { it.exists() }?.readText()
    } catch (e: Throwable) { null } ?: lastCrashSummary(context)

    /** Disarm safe mode (user chose "try normal launch"). The log
     *  file is kept; a fresh crash re-arms safe mode. */
    fun disarmSafeMode(context: Context) {
        try {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                .putBoolean(KEY_SAFE, false).commit()
        } catch (e: Throwable) { }
    }
}

/** v219 (L6): this process's identity token —
 *  Process.getStartUptimeMillis() is unique per
 *  process birth, so one diagnostics paste can
 *  separate whole-process death (new token) from
 *  service-only restarts and activity-only
 *  recreation (same token). */
object ProcessBirth {
    @Volatile var token: Long = -1L
}

/** Installs the crash guard before any activity/service runs. */
class BookApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // v219 (L6): the process-birth line —
        // first in onCreate, before any surface
        // can log, so its token anchors the paste.
        ProcessBirth.token = try {
            android.os.Process.getStartUptimeMillis()
        } catch (e: Throwable) { -1L }
        try { DiagLog.log(this,
            "process-birth pid=" +
                android.os.Process.myPid() +
                " startUptimeMs=" + ProcessBirth.token)
        } catch (e: Throwable) { }
        // v125: diagnostics removed — purge the
        // persisted overlay-diagnostics ring and the
        // weather-tap diagnostic from older versions
        // so nothing diagnostic remains on device.
        try { deleteSharedPreferences("overlay_diag") }
        catch (e: Throwable) { }
        try { getSharedPreferences("foldduo", MODE_PRIVATE)
            .edit().remove("weatherLinkDiagnosticV43")
            .apply() } catch (e: Throwable) { }
        CrashGuard.install(this)
        // v153: same-device Boo(k) sync auto-recognition.
        // v216 (crash-loop fix): safe mode must be able to
        // BREAK a sync loop — while safe mode is armed the
        // process-start sync kick does not run at all (the
        // same gate the listener/overlay/taskbar wear).
        // v215 kicked unconditionally on every process
        // start, so a sync-workload crash restarted its
        // own workload every cycle and safe mode changed
        // nothing.
        try { if (syncWorkAllowed(this))
            kickSameDeviceSync(this) } catch (e: Throwable) { }
        // v62: package install/remove/change watcher, once per
        // process, event-driven (no polling) so newly installed
        // apps reach the library/search without a restart.
        try { AppInventoryWatcher.register(this) } catch (e: Throwable) { }
        // v219 (L1): AppCache.store() persists the
        // derived-home snapshot; it needs a context.
        AppCache.persistContext = this
        // v60: custom language from process start, so
        // overlay/safe surfaces translate before Prefs.
        try { I18nState.applyChoice(
            getSharedPreferences("foldduo", MODE_PRIVATE)
                .getString("languageChoiceV58", "system")
                ?: "system") } catch (e: Throwable) { }
    }
    /** v219 (L5): trim manners at the process
     *  level too — the Application outlives every
     *  activity, so pressure is answered even with
     *  no activity alive. */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        applyIconTrim(level)
    }
}
