package com.walhsys.foldduo

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings

/**
 * v16 launcher haptics — the patterns popular launchers use:
 * long-press pickup, drag hover (cell/dock), drop success, page
 * snap, edit-mode enter, toggle, island expand, folder open,
 * search open, and error/blocked.
 *
 * Settings -> Gestures: on/off + intensity (Light/Medium/Strong).
 * Respects the system haptic-feedback setting: if the user turned
 * touch haptics off in Android Settings, Boo(k) stays silent
 * regardless of its own toggle. Uses the normal VIBRATE
 * permission (no prompt); failures are swallowed — haptics must
 * never crash the home screen.
 */
object Haptics {
    @Volatile var enabled: Boolean = true
    @Volatile var intensity: String = "medium" // light / medium / strong
    @Volatile private var appContext: Context? = null
    @Volatile private var lastHoverAt: Long = 0L
    @Volatile private var lastSnapAt: Long = 0L

    fun init(context: Context) { appContext = context.applicationContext }

    private fun systemHapticsOn(context: Context): Boolean = try {
        Settings.System.getInt(context.contentResolver,
            Settings.System.HAPTIC_FEEDBACK_ENABLED, 1) != 0
    } catch (e: Exception) { true }

    private fun vibrate(timings: LongArray, amplitudes: IntArray) {
        if (!enabled) return
        val context = appContext ?: return
        if (!systemHapticsOn(context)) return
        try {
            val vibrator: Vibrator? =
                if (Build.VERSION.SDK_INT >= 31) {
                    val vm = context.getSystemService(VibratorManager::class.java)
                    vm?.defaultVibrator
                } else {
                    @Suppress("DEPRECATION")
                    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                }
            if (vibrator == null || !vibrator.hasVibrator()) return
            val ampScale = when (intensity) {
                "light" -> 0.45f; "strong" -> 1.0f; else -> 0.75f }
            val durScale = when (intensity) {
                "light" -> 0.8f; "strong" -> 1.25f; else -> 1.0f }
            val scaledTimings = LongArray(timings.size) { i ->
                if (i % 2 == 0 && timings[i] > 0)
                    (timings[i] * durScale).toLong().coerceAtLeast(4L)
                else timings[i] }
            val scaledAmps = IntArray(amplitudes.size) { i ->
                (amplitudes[i] * ampScale).toInt().coerceIn(0, 255) }
            if (vibrator.hasAmplitudeControl()) {
                vibrator.vibrate(VibrationEffect.createWaveform(
                    scaledTimings, scaledAmps, -1))
            } else {
                vibrator.vibrate(VibrationEffect.createWaveform(
                    scaledTimings, -1))
            }
        } catch (e: Exception) { /* haptics never crash home */ }
    }

    private fun oneShot(durationMs: Long, amplitude: Int) =
        vibrate(longArrayOf(0, durationMs), intArrayOf(0, amplitude))

    /** Long-press pickup: firm single thock. */
    fun pickup() = oneShot(20, 190)
    /** Drag hover over a new cell/dock slot: tiny tick, throttled. */
    fun hover() {
        val now = System.currentTimeMillis()
        if (now - lastHoverAt < 70L) return
        lastHoverAt = now
        oneShot(8, 90)
    }
    /** Drop landed: soft double-tap confirm. */
    fun dropSuccess() = vibrate(
        longArrayOf(0, 16, 45, 22), intArrayOf(0, 170, 0, 210))
    /** Page snapped into place: light tick, throttled so fast
     *  flings through pages do not buzz continuously. */
    fun pageSnap() {
        val now = System.currentTimeMillis()
        if (now - lastSnapAt < 180L) return
        lastSnapAt = now
        oneShot(10, 110)
    }
    /** Entering page edit mode. */
    fun editMode() = oneShot(26, 200)
    /** Switch/chip toggle. */
    fun toggle() = oneShot(10, 120)
    /** Live Capsule expanding. */
    fun islandExpand() = oneShot(15, 150)
    /** Folder opening. */
    fun folderOpen() = oneShot(13, 140)
    /** Search opening. */
    fun searchOpen() = oneShot(11, 120)
    /** Blocked/error (dock full, drop rejected, wrong PIN...):
     *  two firmer buzzes, clearly different from success. */
    fun error() = vibrate(
        longArrayOf(0, 30, 55, 30), intArrayOf(0, 230, 0, 230))
}
