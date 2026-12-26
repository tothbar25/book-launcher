package com.walhsys.foldduo

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.io.File

/** v32.1 safe mode: a SEPARATE, minimal plain-Views activity.
 *  No Compose, no Prefs, no feeds, opaque window. The v31.1/v32
 *  Compose safe screen sat on the launcher's transparent
 *  wallpaper window and never visibly opened for Barney (only
 *  the toast showed), so safe mode must not depend on any of
 *  the machinery that may have crashed. */
class SafeActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // v120: safe mode follows home orientation policy.
        try { applyLauncherOrientation(this) }
        catch (e: Throwable) { }
        // v60: honour the custom language choice even
        // without Prefs (read the one key directly).
        try { I18nState.applyChoice(
            getSharedPreferences("foldduo", MODE_PRIVATE)
                .getString("languageChoiceV58", "system")
                ?: "system") } catch (e: Throwable) { }
        try { buildUi() } catch (e: Throwable) {
            // Last resort: still show something readable.
            try {
                val tv = TextView(this)
                tv.text = tr("Boo(k) safe mode") + "\n\n" +
                    CrashGuard.lastCrashSummary(this)
                tv.setTextColor(Color.WHITE)
                tv.setBackgroundColor(Color.rgb(20, 26, 46))
                tv.setPadding(48, 48, 48, 48)
                setContentView(tv)
            } catch (e2: Throwable) { }
        }
    }

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density).toInt()

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(20, 26, 46))
            setPadding(dp(24), dp(48), dp(24), dp(24))
        }
        fun text(s: String, size: Float, bold: Boolean = false) =
            TextView(this).apply {
                text = s; textSize = size
                setTextColor(Color.WHITE)
                if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(14) }
            }
        fun button(label: String, action: () -> Unit) =
            Button(this).apply {
                text = label; isAllCaps = false; textSize = 16f
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                    bottomMargin = dp(10) }
                setOnClickListener { try { action() } catch (e: Throwable) {
                    Toast.makeText(this@SafeActivity,
                        tr("That didn't work") + ": " + e.javaClass.simpleName,
                        Toast.LENGTH_LONG).show() } }
            }
        root.addView(text(tr("Boo(k) safe mode"), 26f, bold = true))
        root.addView(text(
            tr("Boo(k) crashed, so it opened here instead of crash-looping. The crash was logged on the phone."), 16f))
        root.addView(text(CrashGuard.lastCrashSummary(this), 14f))
        // v216 (trace §6 item 5): the crash-count
        // tripwire on the diagnostics surface — a loop
        // shows up as a number, not a metronome.
        root.addView(text(
            tr("Crashes in the last hour") + ": " +
                CrashGuard.crashCountSince(this,
                    System.currentTimeMillis() - 3_600_000L) +
                " · " + tr("Total recorded") + ": " +
                CrashGuard.crashTimes(this).size, 13f))
        root.addView(button(tr("Try normal launch")) {
            CrashGuard.disarmSafeMode(this); launchMain() })
        root.addView(button(tr("Share crash log")) {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, tr("Boo(k) Launcher crash log"))
                // v204 (Section 2): the share now
                // also carries the diagnostics
                // log's tail (overlay geometry
                // entries), so the instrumentation
                // Barney's §49 pass produces can
                // actually be read off the device.
                putExtra(Intent.EXTRA_TEXT,
                    CrashGuard.lastCrashReport(this@SafeActivity) +
                        "\n\n--- Diagnostics (v204) ---\n" +
                        DiagLog.recent(this@SafeActivity)
                            .ifBlank { "(no entries)" })
            }
            startActivity(Intent.createChooser(send, tr("Share crash log"))) })
        root.addView(button(tr("Disable Discover + overlay, then launch")) {
            try {
                getSharedPreferences("foldduo", Context.MODE_PRIVATE).edit()
                    .putString("leftPageModeV11", "off")
                    .putBoolean("discoverPageV3", false)
                    .putBoolean("islandOverlayV35", false).commit()
            } catch (e: Throwable) { }
            CrashGuard.disarmSafeMode(this); launchMain() })
        root.addView(button(tr("Reset Boo(k) settings, then launch")) {
            // Quarantines (does not delete) the settings file and
            // starts from defaults + setup wizard.
            PrefsGuard.quarantinePrefs(this)
            CrashGuard.disarmSafeMode(this); launchMain() })
        root.addView(text(
            tr("If normal launch crashes again, Boo(k) returns here and the log updates. Reset keeps a quarantined copy of your old settings on the phone."), 13f))
        setContentView(ScrollView(this).apply {
            setBackgroundColor(Color.rgb(20, 26, 46)); addView(root) })
    }

    private fun launchMain() {
        startActivity(Intent(this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TASK))
        finish()
    }
}

/** v32.1 prefs corruption tolerance. A value stored under the
 *  wrong type (or a half-written file from a killed process)
 *  made SharedPreferences getters throw ClassCastException
 *  during Prefs construction — on the launch path, every
 *  launch. Sanitize removes only wrong-typed/out-of-range
 *  known keys (defaults then apply), after quarantining a
 *  copy of the file; quarantinePrefs moves the whole file
 *  aside for a clean start. Everything guarded: never throws. */
object PrefsGuard {
    private val booleans = setOf(
        "appearanceExplicitV16","bookDivider","bookDividerV23","bookMode",
        "capsuleAutoExpand","discoverPageV3","dockOnRight","dockRecents","dockSmartFill",
        "entertainmentRedditOn","entertainmentYoutubeOn","gesturePromptShown","intentEngineEnabled","intentShowReasons","intentCapsuleEnabled",
        "hapticFeedback","hiddenBiometric","islandOn","islandOverlay","islandOverlayV35",
        "learnFromCalendar","learnFromInstalled","learnFromLocation",
        "learnFromNotifications","learnFromSearch","learnFromUsage",
        "setupWizardDone","setupWizardForce","showClock","showGlance",
        "showHiddenCategory","showHiddenInEdit","showLabels","showWeather",
        "useWallpaperV7")
    private val ints = setOf("dockSizeV14","hiddenPinFails",
        "lastLogicalPage","pendingWidgetId","pendingWidgetPage",
        "setupWizardStep","userPageCount")
    private val longs = setOf("hiddenPinLockoutUntil","intentPausedUntil")
    private val floats = setOf("elementDarkness","mixEntertainmentScore",
        "mixNewsScore","backgroundTintV70")
    private val strings = setOf(
        "aiAssistant","appFoldersV15","bbcWeatherLocationId","bbcWeatherLocationIdV34","bookDividerStyle","categoryOrder",
        "categoryOrderSort","categorySort","clockStyle","colourSchemeV10",
        "discoverSourceV5","dockAppsV11","dockPosition","doubleTap",
        "editGesture","explicitInterests","gridSizeV9","hapticIntensity",
        "hiddenLockMode","hiddenPinHash","hiddenPinSalt","intentProfileV132","intentSensitivity","leftPageModeV11",
        "newsSourceV11","notificationDotStyle","pendingWidgetProvider",
        "pinnedApps","pinnedAppsFullLandscape","pinnedAppsFullPortrait",
        "placedWidgets","placedWidgetsFullLandscape",
        "placedWidgetsFullPortrait","recentPackages","socialRedditSubs",
        "socialYoutubeChannels","srcAffinity","swipeDown","swipeUp",
        "topicAffinity","wallpaperTarget")
    private val stringSets = setOf("hiddenApps","hiddenNewsSources",
        "newsCountriesV11","newsSourcesV11","outsideInterestInbox",
        "outsideInterests")

    fun sanitize(context: Context) {
        try {
            val sp = context.getSharedPreferences("foldduo",
                Context.MODE_PRIVATE)
            val all = try { sp.all } catch (e: Throwable) { return }
            val bad = mutableListOf<String>()
            for ((k, v) in all) {
                val ok = when (k) {
                    in booleans -> v is Boolean
                    in ints -> v is Int
                    in longs -> v is Long || v is Int
                    in floats -> (v is Float && v.isFinite()) ||
                        v is Int || v is Long
                    in strings -> v is String
                    in stringSets -> v is Set<*>
                    else -> true // unknown keys left alone
                }
                if (!ok) bad += k
            }
            // Out-of-range numerics that layout maths trusts.
            fun intOut(key: String, range: IntRange) {
                val v = all[key] as? Int
                if (v != null && v !in range && key !in bad) bad += key
            }
            intOut("userPageCount", 1..8)
            intOut("dockSizeV14", 1..5)
            intOut("setupWizardStep", 0..14)
            intOut("lastLogicalPage", -2..8)
            val darkness = (all["elementDarkness"] as? Float)
            if (darkness != null && darkness !in 0f..1f &&
                "elementDarkness" !in bad) bad += "elementDarkness"
            val tint = (all["backgroundTintV70"] as? Float)
            if (tint != null && tint !in -1f..1f &&
                "backgroundTintV70" !in bad)
                bad += "backgroundTintV70"
            if (bad.isEmpty()) return
            quarantineCopy(context)
            val ed = sp.edit()
            bad.forEach { ed.remove(it) }
            ed.commit()
        } catch (e: Throwable) { }
    }

    private fun prefsFile(context: Context): File =
        File(File(context.applicationInfo.dataDir, "shared_prefs"),
            "foldduo.xml")

    private fun quarantineCopy(context: Context) {
        try {
            val src = prefsFile(context)
            if (!src.exists()) return
            val dir = File(context.filesDir, "quarantine").apply { mkdirs() }
            src.copyTo(File(dir,
                "foldduo-${System.currentTimeMillis()}.xml"),
                overwrite = false)
        } catch (e: Throwable) { }
    }

    /** Move the whole settings file aside (kept, not deleted)
     *  and flag the setup wizard for the clean start. */
    fun quarantinePrefs(context: Context) {
        try {
            quarantineCopy(context)
            val src = prefsFile(context)
            if (src.exists()) {
                val dir = File(context.filesDir, "quarantine")
                    .apply { mkdirs() }
                val dest = File(dir,
                    "foldduo-reset-${System.currentTimeMillis()}.xml")
                if (!src.renameTo(dest)) src.delete()
            }
            // Also drop Android's backup copy so it cannot restore.
            try { File(src.path + ".bak").delete() } catch (e: Throwable) { }
            context.getSharedPreferences("foldduo", Context.MODE_PRIVATE)
                .edit().clear()
                .putBoolean("setupWizardForce", true)
                .putBoolean("setupWizardDone", false).commit()
        } catch (e: Throwable) { }
    }
}
