package com.walhsys.foldduo

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.hardware.SensorManager
import android.os.Build

/**
 * v26 universal polish (Barney): Boo(k) is not foldable-only.
 * Detect a foldable / large-screen device so foldable-only
 * settings and wizard choices (book mode, centre divider,
 * inner/outer-screen wording) only appear where they mean
 * something; a normal slab phone gets a clean universal setup.
 *
 * Signals, any one is enough:
 *  - hinge-angle sensor (TYPE_HINGE_ANGLE = 36) — present on
 *    Galaxy Z Fold/Flip, Pixel Fold, etc., absent on slabs;
 *  - smallestScreenWidthDp >= 600 (inner foldable screen /
 *    tablet — book spreads are meaningful there too);
 *  - model name says Fold/Flip (covers a foldable currently
 *    folded to its cover screen with no hinge sensor exposed).
 * Cached: form factor does not change at runtime.
 */
object DeviceForm {
    @Volatile private var cached: Boolean? = null

    /** v47: a genuine foldable (hinge sensor or a known
     *  foldable model), as opposed to merely a large
     *  screen. The Pixel 10 Pro Fold's inner display is
     *  near-square and slightly TALLER than wide in its
     *  natural book posture, so Android calls that posture
     *  portrait; the Z Fold's inner display is wider than
     *  tall, so natural posture is landscape. Book posture
     *  must therefore be read from the display rotation
     *  (natural = hinge vertical = book), not from the
     *  width/height ratio — but only on a real foldable,
     *  never on a tablet or slab. */
    fun isGenuineFoldable(context: Context): Boolean {
        if (hingeSensorPresent(context)) return true
        val model = (Build.MODEL ?: "").lowercase()
        return model.contains("fold") || model.contains("flip")
    }

    private fun hingeSensorPresent(context: Context): Boolean {
        val sm = context.getSystemService(SensorManager::class.java)
        return sm?.getDefaultSensor(36 /* TYPE_HINGE_ANGLE */) != null
    }

    fun isFoldableOrLarge(context: Context): Boolean {
        cached?.let { return it }
        val result = try {
            val hinge = try {
                val sm = context.getSystemService(Context.SENSOR_SERVICE)
                    as? SensorManager
                // Sensor.TYPE_HINGE_ANGLE (API 30+ constant 36).
                sm?.getDefaultSensor(36) != null
            } catch (e: Exception) { false }
            val large = context.resources.configuration
                .smallestScreenWidthDp >= 600
            val model = (Build.MANUFACTURER + " " + Build.MODEL).lowercase()
            val namedFoldable = listOf("fold", "flip", "razr", "find n",
                "magic v", "vivo x fold", "pixel fold").any { it in model }
            hinge || large || namedFoldable
        } catch (e: Exception) { false }
        cached = result
        return result
    }
}

/** v120 (David slab): orientation policy. Root cause
 *  of the slab rotating to landscape: the old lock
 *  only applied when isFoldableOrLarge() was true,
 *  so a slab (not foldable, not large) was left
 *  UNSPECIFIED and followed the sensor.
 *
 *  A slab phone must act exactly like a foldable
 *  OUTER/cover screen: portrait, never landscape.
 *  A foldable INNER screen (and a tablet) may rotate
 *  freely, landscape included.
 *
 *  The reliable signal is the CURRENT DISPLAY, not
 *  the model name or hinge sensor (makers name
 *  foldables inconsistently and some expose no hinge
 *  sensor): smallestScreenWidthDp is the smaller
 *  display dimension, so it does not change when the
 *  device rotates. Slab and cover displays are
 *  < 600dp; inner foldable displays and tablets are
 *  >= 600dp — the same reading the rest of Boo(k)
 *  already uses for inner vs outer. A flip-style
 *  inner screen is slab-sized (< 600dp) and correctly
 *  stays portrait like a slab. Multi-window is never
 *  forced (Boo(k) may sit in a split pane).
 *
 *  Overlay surfaces (taskbar Library, search) opened
 *  over another app freeze the orientation they were
 *  opened in on a < 600dp display: opened from the
 *  portrait home they stay portrait and cannot be
 *  rotated landscape; opened over a landscape app
 *  they match that app instead of yanking the whole
 *  display to portrait and back. Pure. */
fun launcherRequestedOrientation(
        smallestScreenWidthDp: Int,
        multiWindow: Boolean,
        overlay: Boolean,
        currentlyLandscape: Boolean): Int = when {
    multiWindow -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    smallestScreenWidthDp >= 600 ->
        ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    overlay && currentlyLandscape ->
        ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
    else -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
}

/** Apply [launcherRequestedOrientation] to a Boo(k)
 *  activity. Call in onCreate and again on
 *  configuration / multi-window changes so folding
 *  or unfolding re-evaluates inner vs outer. */
fun applyLauncherOrientation(activity: Activity,
                             overlay: Boolean = false) {
    val config = activity.resources.configuration
    activity.requestedOrientation =
        launcherRequestedOrientation(
            smallestScreenWidthDp =
                config.smallestScreenWidthDp,
            multiWindow = activity.isInMultiWindowMode,
            overlay = overlay,
            currentlyLandscape = config.orientation ==
                Configuration.ORIENTATION_LANDSCAPE)
}
