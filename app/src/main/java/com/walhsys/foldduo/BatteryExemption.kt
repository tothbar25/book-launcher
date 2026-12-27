package com.walhsys.foldduo

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings

/**
 * v219 (S-BATT): the Doze-whitelist exemption surface.
 * Barney's ruled shape: a ONE-TIME prompt (asked once,
 * dismissible, never repeated after dismissal or
 * decision) plus a persistent Settings row carrying the
 * same action, so the exemption can be granted or
 * reached later without the prompt.
 *
 * This is a DIFFERENT switch from Samsung's per-app
 * battery-usage setting: Barney confirmed that setting
 * is already Unrestricted for the Launcher and both
 * convicted background deaths happened anyway — the
 * app-level Samsung setting is acquitted as the killer
 * at its current setting. What remains here is the
 * platform Doze whitelist
 * (REQUEST_IGNORE_BATTERY_OPTIMIZATIONS), which the app
 * has never requested or checked.
 */

enum class BatteryPromptDecision { SHOW, SKIP_ASKED, SKIP_EXEMPT }

/** Pure prompt policy: show exactly once, only while
 *  unasked and unexempt. Dismissal and decision both
 *  persist the asked flag, so neither re-prompts. */
fun batteryPromptDecision(asked: Boolean,
                          exempt: Boolean):
        BatteryPromptDecision = when {
    exempt -> BatteryPromptDecision.SKIP_EXEMPT
    asked -> BatteryPromptDecision.SKIP_ASKED
    else -> BatteryPromptDecision.SHOW
}

/** The settings row's state line (English source for
 *  tr()): granted state reads as done, ungranted as an
 *  invitation with the reason. */
fun batteryRowStateText(exempt: Boolean): String =
    if (exempt)
        "Already exempt — Android leaves Boo(k) alone in the background."
    else
        "Not exempt — Android may stop Boo(k) in the background, so coming home can look like a reload."

object BatteryExemption {
    private const val KEY_ASKED =
        "batteryPromptAskedV219"

    fun isExempt(context: Context): Boolean = try {
        val pm = context.getSystemService(
            PowerManager::class.java)
        pm?.isIgnoringBatteryOptimizations(
            context.packageName) ?: false
    } catch (e: Throwable) { false }

    fun asked(context: Context): Boolean = try {
        context.getSharedPreferences("foldduo",
            Context.MODE_PRIVATE)
            .getBoolean(KEY_ASKED, false)
    } catch (e: Throwable) { true }

    fun markAsked(context: Context) {
        try { context.getSharedPreferences("foldduo",
            Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ASKED, true).apply()
        } catch (e: Throwable) { }
    }

    /** The system exemption request for THIS package.
     *  Falls back to the battery-optimisation settings
     *  list when the direct request cannot be built. */
    fun requestIntent(context: Context): Intent = try {
        Intent(
            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
            Uri.parse("package:" + context.packageName))
    } catch (e: Throwable) {
        Intent(Settings
            .ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    }
}
