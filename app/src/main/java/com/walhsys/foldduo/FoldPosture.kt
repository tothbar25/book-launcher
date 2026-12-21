package com.walhsys.foldduo

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import android.view.Surface
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlin.math.abs

/**
 * v138 (audit must-fix 10): fold-posture awareness.
 *
 * AndroidX Window (FoldingFeature / WindowInfoTracker)
 * is not in the offline dependency cache, so this uses
 * the equivalent platform signal instead: the hinge
 * angle sensor (TYPE_HINGE_ANGLE, API 30+) for the fold
 * angle plus display rotation for hinge orientation.
 * Natural rotation = hinge vertical (book); rotated
 * 90/270 = hinge horizontal (tabletop). Hinge bounds
 * are therefore ESTIMATED as a centred 24dp band —
 * the platform sensor does not report true bounds,
 * separating or occluding. That limit is disclosed in
 * Settings copy and the changelog; Samsung's Flex
 * panel cannot be detected directly either, so
 * half-opened tabletop posture is the proxy.
 *
 * Flat, cover and slab surfaces are a strict no-op:
 * every avoidance helper returns its input unchanged
 * unless posture is TABLETOP or BOOK and the user
 * left "Avoid hinge/Flex" on (the default).
 */

enum class FoldPosture { FLAT, TABLETOP, BOOK, UNKNOWN }

data class HingeBoundsDp(val left: Float, val top: Float,
                         val right: Float, val bottom: Float,
                         val horizontal: Boolean,
                         val separating: Boolean,
                         val occluding: Boolean)

/** Half-opened band, mirroring FoldingFeature.State:
 *  roughly 30..150 degrees is HALF_OPENED, beyond is
 *  FLAT, below is closed/cover (UNKNOWN here — the
 *  inner surface is not in use). Slab and cover
 *  displays (<600dp smallest width, or no hinge
 *  sensor) are always UNKNOWN so nothing moves. Pure. */
fun classifyPosture(angleDeg: Float?,
                    hingeHorizontal: Boolean,
                    hasHingeSensor: Boolean,
                    smallestWidthDp: Int): FoldPosture {
    if (!hasHingeSensor || smallestWidthDp < 600)
        return FoldPosture.UNKNOWN
    val angle = angleDeg ?: return FoldPosture.UNKNOWN
    if (angle.isNaN() || angle < 0f || angle > 180f)
        return FoldPosture.UNKNOWN
    return when {
        angle < 30f -> FoldPosture.UNKNOWN
        angle > 150f -> FoldPosture.FLAT
        hingeHorizontal -> FoldPosture.TABLETOP
        else -> FoldPosture.BOOK
    }
}

/** Estimated centred hinge band. Separating is true
 *  by construction (the band splits the surface);
 *  occluding is unknown from the sensor, reported
 *  false rather than guessed. Pure. */
fun hingeBoundsDp(posture: FoldPosture,
                  surfaceWidthDp: Float,
                  surfaceHeightDp: Float,
                  bandDp: Float = 24f): HingeBoundsDp? =
    when (posture) {
        FoldPosture.TABLETOP -> HingeBoundsDp(
            0f, surfaceHeightDp / 2f - bandDp / 2f,
            surfaceWidthDp,
            surfaceHeightDp / 2f + bandDp / 2f,
            horizontal = true, separating = true,
            occluding = false)
        FoldPosture.BOOK -> HingeBoundsDp(
            surfaceWidthDp / 2f - bandDp / 2f, 0f,
            surfaceWidthDp / 2f + bandDp / 2f,
            surfaceHeightDp,
            horizontal = false, separating = true,
            occluding = false)
        else -> null
    }

fun postureAvoidActive(posture: FoldPosture,
                       avoid: Boolean): Boolean =
    avoid && (posture == FoldPosture.TABLETOP ||
        posture == FoldPosture.BOOK)

/** Bottom inset that lifts bottom-anchored chrome
 *  (dock, search, trigger, Undo pill) out of the
 *  Flex lower half in tabletop. 0 otherwise. Pure. */
fun postureSafeBottomInsetDp(posture: FoldPosture,
                             avoid: Boolean,
                             surfaceHeightDp: Float): Float {
    if (!postureAvoidActive(posture, avoid) ||
        posture != FoldPosture.TABLETOP) return 0f
    val hinge = hingeBoundsDp(posture, 0f,
        surfaceHeightDp) ?: return 0f
    return (surfaceHeightDp - hinge.top)
        .coerceAtLeast(0f)
}

/** Clamp a top-anchored element's top so its whole
 *  height stays above the hinge in tabletop.
 *  Identity otherwise. Pure. */
fun postureClampTopDp(topDp: Float, heightDp: Float,
                      posture: FoldPosture,
                      avoid: Boolean,
                      surfaceHeightDp: Float): Float {
    if (!postureAvoidActive(posture, avoid) ||
        posture != FoldPosture.TABLETOP) return topDp
    val hinge = hingeBoundsDp(posture, 0f,
        surfaceHeightDp) ?: return topDp
    val maxTop = (hinge.top - heightDp - 8f)
        .coerceAtLeast(0f)
    return topDp.coerceAtMost(maxTop)
}

/** Extra start/end padding shifting a centred
 *  bottom dock/search into one book half so it does
 *  not straddle the vertical hinge. Returns
 *  start to end. (0,0) otherwise. Pure. */
fun postureBookShiftPaddingDp(posture: FoldPosture,
                              avoid: Boolean,
                              surfaceWidthDp: Float,
                              dockRight: Boolean):
        Pair<Float, Float> {
    if (!postureAvoidActive(posture, avoid) ||
        posture != FoldPosture.BOOK)
        return 0f to 0f
    val half = surfaceWidthDp / 2f
    return if (dockRight) half to 0f else 0f to half
}

/** Horizontal offset shifting a bottom-centred
 *  handle into one book half. 0 otherwise. Pure. */
fun postureBookHandleOffsetDp(posture: FoldPosture,
                              avoid: Boolean,
                              surfaceWidthDp: Float,
                              dockRight: Boolean): Float {
    if (!postureAvoidActive(posture, avoid) ||
        posture != FoldPosture.BOOK) return 0f
    val quarter = surfaceWidthDp / 4f
    return if (dockRight) quarter else -quarter
}

/** Book page drag pickup: a drag starting on the
 *  hinge band must travel further before it counts
 *  as a page turn, so resting/gripping the hinge
 *  never turns a page by accident. Pure. */
fun postureDragPickupDp(startXDpd: Float,
                        surfaceWidthDp: Float,
                        posture: FoldPosture,
                        avoid: Boolean,
                        basePickupDp: Float): Float {
    if (!postureAvoidActive(posture, avoid) ||
        posture != FoldPosture.BOOK)
        return basePickupDp
    val hinge = hingeBoundsDp(posture,
        surfaceWidthDp, 0f) ?: return basePickupDp
    val pad = 12f
    return if (startXDpd >= hinge.left - pad &&
        startXDpd <= hinge.right + pad)
        maxOf(basePickupDp, 72f) else basePickupDp
}

/** Debounce: a candidate posture must stay stable
 *  for [stableMs] before it is emitted, so hinge
 *  wobble while opening/closing does not flap the
 *  layout. Pure, clock injected. */
class PostureDebouncer(private val stableMs: Long = 250L) {
    private var candidate: FoldPosture? = null
    private var sinceMs: Long = 0L
    private var emitted: FoldPosture = FoldPosture.UNKNOWN
    fun offer(next: FoldPosture, nowMs: Long):
            FoldPosture? {
        if (next == emitted) {
            candidate = null; return null }
        if (next != candidate) {
            candidate = next; sinceMs = nowMs
            return null }
        if (nowMs - sinceMs >= stableMs) {
            emitted = next; candidate = null
            return next }
        return null
    }
    fun current(): FoldPosture = emitted
}

/** Shared posture state. [epoch] increments on every
 *  posture change; edge-gesture detectors key on it
 *  so an in-flight gesture is cancelled (detector
 *  restarts) and can never fire on release after a
 *  posture change. */
object FoldPostureState {
    var posture by mutableStateOf(FoldPosture.UNKNOWN)
        private set
    var epoch by mutableIntStateOf(0)
        private set
    fun update(next: FoldPosture) {
        if (next == posture) return
        posture = next
        epoch++
    }
}

/** Platform hinge tracker. Idempotent start; safe on
 *  slab (no sensor = stays UNKNOWN forever). */
object FoldPostureTracker {
    private var started = false
    private var lastAngle: Float? = null
    private val debouncer = PostureDebouncer()

    @Synchronized
    fun start(context: Context) {
        if (started) { refresh(context); return }
        started = true
        val app = context.applicationContext
        val sm = app.getSystemService(
            SensorManager::class.java) ?: return
        val sensor = sm.getDefaultSensor(
            36 /* TYPE_HINGE_ANGLE */) ?: return
        sm.registerListener(object : SensorEventListener {
            override fun onSensorChanged(
                    event: SensorEvent) {
                lastAngle = event.values
                    .firstOrNull()
                refresh(app)
            }
            override fun onAccuracyChanged(
                    sensor: Sensor?, accuracy: Int) { }
        }, sensor, SensorManager.SENSOR_DELAY_UI)
        refresh(app)
    }

    /** Recompute from last angle + current rotation.
     *  Called on sensor events and configuration
     *  changes (rotation flips hinge orientation
     *  without an angle change). */
    fun refresh(context: Context) {
        val sm = context.getSystemService(
            SensorManager::class.java)
        val hasSensor = sm?.getDefaultSensor(36) != null
        val rotation = try {
            val wm = context.getSystemService(
                WindowManager::class.java)
            @Suppress("DEPRECATION")
            wm?.defaultDisplay?.rotation
                ?: Surface.ROTATION_0
        } catch (e: Exception) { Surface.ROTATION_0 }
        val hingeHorizontal =
            rotation == Surface.ROTATION_90 ||
            rotation == Surface.ROTATION_270
        val smallest = context.resources.configuration
            .smallestScreenWidthDp
        val candidate = classifyPosture(lastAngle,
            hingeHorizontal, hasSensor, smallest)
        debouncer.offer(candidate,
            SystemClock.elapsedRealtime())?.let {
            FoldPostureState.update(it) }
        // First stable reading may need a second
        // refresh after the debounce window; sensor
        // events keep arriving while the hinge moves,
        // and layout refresh ticks call this too.
        if (abs((lastAngle ?: 180f) - 180f) < 1f &&
            candidate == FoldPosture.FLAT)
            debouncer.offer(candidate,
                SystemClock.elapsedRealtime() + 300L)
                ?.let { FoldPostureState.update(it) }
    }
}

/** Compose entry: starts the tracker and returns
 *  the current posture (recomposes on change). */
@Composable
fun rememberFoldPosture(): FoldPosture {
    val context = LocalContext.current
    DisposableEffect(context) {
        FoldPostureTracker.start(context)
        onDispose { }
    }
    return FoldPostureState.posture
}
