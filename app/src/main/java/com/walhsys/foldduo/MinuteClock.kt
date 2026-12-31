package com.walhsys.foldduo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** v237 (S-PERF-5, perf audit 2-B): ONE
 *  minute ticker for the whole process.
 *  Pre-v237 every composed clock ran its
 *  OWN minute-aligned loop — ClockWidget
 *  (per instance: home, left panel, wizard
 *  and settings previews) and ClockExtras'
 *  alarm tick — and none of them was
 *  lifecycle-gated, so they kept ticking
 *  and recomposing while the activity was
 *  stopped, up to ~1,440 wakeups/day per
 *  loop in a resident process. Now a single
 *  ticker loop (started lazily, once)
 *  publishes the current minute on
 *  [ticks]; every consumer collects the
 *  same flow, and the Compose consumers
 *  collect it STARTED-gated (see
 *  [rememberMinuteTick]), so a stopped
 *  activity recomposes nothing.
 *
 *  The phase is the one both old loops
 *  used: the tick lands 50 ms after the
 *  wall-clock minute boundary, so a clock
 *  reading the tick shows the new minute
 *  as it starts — minute accuracy is
 *  unchanged, pinned by V237Test. */
object MinuteClock {

    /** Milliseconds from [nowMs] until the
     *  next tick: to the minute boundary,
     *  plus the 50 ms settle both pre-v237
     *  loops added. Pure. */
    fun msUntilNextTick(nowMs: Long): Long =
        60_000L - nowMs % 60_000L + 50L

    /** The tick value for a wall-clock
     *  instant: its minute index. Pure. */
    fun minuteOf(nowMs: Long): Long =
        nowMs / 60_000L

    private val _ticks = MutableStateFlow(0L)

    /** The last crossed minute index
     *  (minuteOf of the tick instant).
     *  Seeded by [ensureStarted]; 0 until
     *  the ticker first runs. */
    val ticks: StateFlow<Long> = _ticks

    @Volatile private var started = false
    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.Default)

    /** Start the one ticker loop if it is
     *  not already running. Idempotent;
     *  called by every consumer. */
    fun ensureStarted() {
        if (started) return
        synchronized(this) {
            if (started) return
            started = true
            _ticks.value = minuteOf(
                System.currentTimeMillis())
            scope.launch {
                while (true) {
                    delay(msUntilNextTick(
                        System.currentTimeMillis()))
                    _ticks.value = minuteOf(
                        System.currentTimeMillis())
                }
            }
        }
    }
}

/** v237 (S-PERF-5): collect the shared
 *  minute tick in a composable, gated on
 *  the host activity's STARTED state, in
 *  the tree's own DisposableEffect +
 *  LifecycleEventObserver idiom (the same
 *  shape Glance.kt's ClockExtras uses):
 *  while the activity is stopped the
 *  collection is cancelled — no
 *  recompositions for a window that isn't
 *  drawing — and on start the flow replays
 *  the current minute at once. Hosts that
 *  are not a ComponentActivity (previews)
 *  collect ungated, as before. Returns the
 *  current minute index; it changes
 *  exactly when the displayed minute
 *  should. */
@Composable
fun rememberMinuteTick(): Long {
    val context = LocalContext.current
    var tick by remember {
        mutableStateOf(MinuteClock.ticks.value) }
    val lifecycle = (context as?
        androidx.activity.ComponentActivity)
        ?.lifecycle
    var started by remember { mutableStateOf(
        lifecycle?.currentState?.isAtLeast(
            androidx.lifecycle.Lifecycle.State
                .STARTED) ?: true) }
    if (lifecycle != null) {
        DisposableEffect(lifecycle) {
            val observer = androidx.lifecycle
                .LifecycleEventObserver { _, e ->
                    when (e) {
                        androidx.lifecycle
                            .Lifecycle.Event
                            .ON_START ->
                            started = true
                        androidx.lifecycle
                            .Lifecycle.Event
                            .ON_STOP ->
                            started = false
                        else -> Unit
                    }
                }
            lifecycle.addObserver(observer)
            onDispose {
                lifecycle.removeObserver(observer)
            }
        }
    }
    LaunchedEffect(started) {
        MinuteClock.ensureStarted()
        if (started) {
            MinuteClock.ticks.collect { tick = it }
        }
    }
    return tick
}
