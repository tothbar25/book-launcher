package com.walhsys.foldduo

import android.content.Context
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
