package com.walhsys.foldduo

import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** v203 — the three diagnosed capsule
 *  divergences (capsule-overlay-divergence
 *  audit 25 Dec), one group each. The v202
 *  composition was genuinely shared; what
 *  differed were three overlay-only
 *  mechanisms wrapped around it:
 *  RETRACT (Q1): the sheet shrink was keyed
 *  to the retract Animatable's isRunning
 *  falling edge — bookkeeping, not
 *  presentation — so the window shrank in
 *  the beat the animation completed, before
 *  the squash's final frames presented in
 *  sheet geometry (Barney's A/B video: one
 *  detached-thumbnail frame, then gone).
 *  The settle now waits for the landing: the
 *  minimised branch laid out in the sheet
 *  AND a frame carrying it presented
 *  (CapsuleLandingGate). The tests below
 *  drive the REAL intercept (the driver
 *  whose completion the falling edge
 *  reports), the REAL motion machine and
 *  the REAL gate, sequenced exactly as
 *  IslandOverlay.onDriverSettled composes
 *  them. What does NOT execute here: the
 *  Android window application itself
 *  (syncWindowParams / updateViewLayout) —
 *  the machine's `applied` is the geometry
 *  source those calls consume, and it is
 *  what the assertions read.
 *  SWIPE (Q2): minimised/pancake touches
 *  reached the detector as copies re-
 *  dispatched through the touch proxy; the
 *  copy's inner consumers left slow moves
 *  already consumed, and the detector
 *  aborts on a consumed move — slow
 *  swipe-outs died, deliberate ones
 *  survived. The proxy now parks in every
 *  kind, so the visual window (touchable,
 *  WATCH_OUTSIDE_TOUCH) takes the native
 *  stream, as the sheet already did and as
 *  home does. The tests feed the REAL
 *  CapsuleSwipeTracker (the exact class
 *  the capsuleSwipe modifier now adapts)
 *  both stream shapes.
 *  STACK (Q3): v202 Item G fed the expanded
 *  stack's height cap a MEASURED pair whose
 *  height was the latched window's — the
 *  latch can exceed the display in use, so
 *  the cap inflated, the column counted as
 *  fitting, scroll never enabled and the
 *  bottom (For now) cards sat off-screen.
 *  The measured pair is deleted; the cap is
 *  fed the host pair (display + anchor)
 *  again. The tests run the REAL cap
 *  function with both input pairs and the
 *  column's own scroll comparison. */
class V203Test {

    private fun sourceDir(): java.io.File {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        return dir
    }

    private fun source(name: String): String =
        java.io.File(sourceDir(), name).readText()

    // ---- Retract (Q1): the landing gate ----

    private fun sizedIntercept():
            CapsuleRetractIntercept {
        val intercept = CapsuleRetractIntercept(
            initialExpanded = true)
        intercept.recordSize(false,
            IntSize(120, 44))
        intercept.recordSize(true,
            IntSize(360, 400))
        return intercept
    }

    /** Drive the real retract intercept to
     *  completion under the test frame clock
     *  — the completion whose falling edge
     *  reports the Morph settle in the
     *  service. */
    private fun driveRetractToCompletion(
            intercept: CapsuleRetractIntercept) {
        val clock = BroadcastFrameClock()
        runBlocking(clock) {
            val job = launch {
                intercept.drive(false, 260) }
            yield()
            assertTrue(intercept.active)
            assertFalse(intercept.landed)
            var t = 0L
            while (!job.isCompleted &&
                t < 2_000_000_000L) {
                t += 16_666_667L
                clock.sendFrame(t)
                yield()
            }
            if (!job.isCompleted) {
                job.cancel()
                fail("retract animation did not " +
                    "complete under the test clock")
            }
            job.join()
        }
        assertTrue(intercept.landed)
    }

    // v205 (Step 3): the two cases below are
    // RE-POINTED at the window applier — the
    // machine + host-side gate composition
    // they drove is deleted; the gate lives
    // inside the applier now, and the applied
    // KIND is what executeGeometry consumes.
    // The real retract intercept still drives
    // to completion above each case: its
    // completion is the falling edge whose
    // settle the case then reports.

    private fun key(kind: CapsuleWindowKind):
            CapsuleGeometryKey =
        CapsuleGeometryKey(kind,
            kind == CapsuleWindowKind.Expanded,
            false, 92f, 100, 400, 800, false, false)

    @Test fun shrinkWaitsForThePresentedLandingFrame() {
        val a = CapsuleWindowApplier()
        a.onTarget(key(CapsuleWindowKind.Expanded),
            "refresh")
        // The retract is requested: the applier
        // holds the applied geometry at Expanded
        // (the sheet keeps its expanded size).
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        assertEquals(CapsuleWindowKind.Expanded,
            a.applied)
        // The driver runs to completion — the
        // isRunning falling edge, v202's shrink
        // trigger.
        driveRetractToCompletion(sizedIntercept())
        // The settle this edge reports IS the
        // accepted one — and the applier's
        // landing gate now holds it: no
        // presented minimised frame yet, so the
        // window must NOT shrink. The applied
        // kind is the proof: it is what
        // executeGeometry consumes.
        assertTrue(capsuleSettleAcceptedForKind(
            CapsuleWindowKind.Mini,
            CapsuleSettleSource.Morph))
        assertNull(
            "driver completion alone must not " +
                "release the shrink",
            a.onDriverSettled(
                CapsuleSettleSource.Morph))
        assertEquals(
            "window still at expanded geometry",
            CapsuleWindowKind.Expanded,
            a.applied)
        // The minimised branch lays out in the
        // sheet and a frame carrying it is
        // presented: the held settle releases
        // and applies in that beat.
        assertNotNull(a.onLandingFramePresented())
        assertEquals(CapsuleWindowKind.Mini,
            a.applied)
    }

    @Test fun presentedFirstAlsoReleasesTheSettle() {
        // The other signal order (the fallback
        // morph path can present the minimised
        // branch before the driver's edge): the
        // presented frame alone holds nothing,
        // and the driver's completion then
        // applies in its own beat — no shrink
        // is lost, none is early.
        val a = CapsuleWindowApplier()
        a.onTarget(key(CapsuleWindowKind.Expanded),
            "refresh")
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        assertNull(a.onLandingFramePresented())
        assertEquals(CapsuleWindowKind.Expanded,
            a.applied)
        assertNotNull(a.onDriverSettled(
            CapsuleSettleSource.Morph))
        assertEquals(CapsuleWindowKind.Mini,
            a.applied)
    }

    @Test fun resetClosesAStaleHold() {
        // A new transition starting (setPhase
        // resets the gate) must drop a held
        // settle's half-signals: a landing
        // frame from the OLD episode can never
        // release a later settle early.
        val gate = CapsuleLandingGate()
        assertFalse(gate.onDriverCompleted())
        assertTrue(gate.holding)
        gate.reset()
        assertFalse(gate.holding)
        assertFalse(gate.onLandingFramePresented())
    }

    // ---- Swipe (Q2): the native stream ----

    @Test fun nativeStreamSlowSwipeFires() {
        // Home's stream shape: no move arrives
        // consumed. A SLOW swipe-out (small
        // steps, minimised threshold 26dp)
        // crosses the threshold on displacement
        // alone and fires Edge (right-docked
        // island: towards the edge is +x).
        val tracker = CapsuleSwipeTracker(
            islandLeft = false, thresholdDp = 26f)
        assertNull(tracker.onMove(8f, 0f, false))
        assertNull(tracker.onMove(16f, 0f, false))
        assertNull(tracker.onMove(24f, 0f, false))
        assertEquals(CapsuleSwipeAction.Edge,
            tracker.onMove(30f, 0f, false))
        assertTrue(tracker.fired)
        assertFalse(tracker.aborted)
    }

    @Test fun proxiedStreamSlowSwipeAborts() {
        // The pre-v203 overlay stream shape:
        // the SAME slow swipe, but the moves
        // arrive already consumed (the copy's
        // inner consumers read them first).
        // The detector aborts on the first
        // consumed move and the swipe never
        // fires — the on-device fault, exactly:
        // only a fast deliberate swipe whose
        // first unconsumed move already cleared
        // the threshold could survive it.
        val tracker = CapsuleSwipeTracker(
            islandLeft = false, thresholdDp = 26f)
        assertNull(tracker.onMove(8f, 0f, true))
        assertTrue(tracker.aborted)
        assertNull(tracker.onMove(16f, 0f, false))
        assertNull(tracker.onMove(30f, 0f, false))
        assertFalse(tracker.fired)
    }

    @Test fun proxyParkedInEveryKindSoTheNativeStreamArrives() {
        // v205 (Step 4): RE-POINTED. The v203
        // rule was "the proxy parks in every
        // kind"; v205 completes it — outside
        // the reply-typing span the proxy
        // window does not EXIST at all, so
        // nothing can re-dispatch touches as
        // copies in any kind, and the parked
        // predicate is deleted with the
        // always-on window it described. The
        // sheet model itself is unchanged
        // (sheet = Expanded only). The proxy's
        // lifecycle is Android-bound (window
        // add/remove), so this case pins it by
        // source; the stream behaviour it
        // protects is the executing tracker
        // cases above.
        assertTrue(capsuleWindowIsSheet(
            CapsuleWindowKind.Expanded))
        assertFalse(capsuleWindowIsSheet(
            CapsuleWindowKind.Mini))
        assertFalse(capsuleWindowIsSheet(
            CapsuleWindowKind.Pancake))
        val overlay = source("IslandOverlay.kt")
        assertFalse(overlay.contains(
            "fun capsuleProxy" + "Parked("))
        assertTrue(overlay.contains(
            "fun buildProxyWindow("))
        assertTrue(overlay.contains(
            "fun syncProxyPresence()"))
        assertTrue(overlay.contains(
            "syncProxyPresence()"))
    }

    @Test fun tailAfterFiringIsInert() {
        // After the swipe fires, the modifier
        // consumes the gesture's tail: no
        // re-fire, and a consumed tail move
        // must not retro-abort a fired swipe.
        val tracker = CapsuleSwipeTracker(
            islandLeft = false, thresholdDp = 26f)
        assertEquals(CapsuleSwipeAction.Edge,
            tracker.onMove(30f, 0f, false))
        assertNull(tracker.onMove(44f, 0f, true))
        assertFalse(tracker.aborted)
        assertNull(tracker.onMove(60f, 0f, false))
        assertTrue(tracker.fired)
    }

    @Test fun scrollWinsAbortPreservedAtExpandedThreshold() {
        // Scroll-wins is settled: in the
        // expanded stack (threshold 14dp) a
        // move the column's scroll consumed
        // still aborts the detector — the same
        // tracker semantics the native stream
        // now feeds on the overlay, unchanged
        // from the modifier's v198 loop.
        val tracker = CapsuleSwipeTracker(
            islandLeft = false, thresholdDp = 14f)
        assertNull(tracker.onMove(6f, 2f, true))
        assertTrue(tracker.aborted)
        assertFalse(tracker.fired)
    }

    // ---- Stack (Q3): the cap's inputs ----

    @Test fun hostPairCapBindsWhereLatchedPairDidNot() {
        // The display in use: 800dp tall, the
        // stack's top at 100dp. Content: a
        // 750dp stack (notification bubbles +
        // the For now cards) — taller than the
        // space the display leaves, shorter
        // than the space an oversized latched
        // window pretends to leave.
        // Side dock (reserve 8):
        val hostCapSide = capsuleExpandedMaxHeightDp(
            "left", 800, 100f)
        assertEquals(692f, hostCapSide, 0.001f)
        val latchedCapSide =
            capsuleExpandedMaxHeightDp(
                "left", 900, 100f)
        assertEquals(792f, latchedCapSide, 0.001f)
        // The column enables its scroll exactly
        // when content exceeds the cap
        // (maxValue = content - cap > 0,
        // Island.kt CapsuleExpandedBubbles).
        assertTrue("host pair: scroll must " +
            "enable", 750f - hostCapSide > 0f)
        assertFalse("latched pair: the v202 " +
            "fault — scroll never enables",
            750f - latchedCapSide > 0f)
        // Bottom dock (reserve 118), content
        // sized between that pair of caps:
        val hostCapBottom =
            capsuleExpandedMaxHeightDp(
                "bottom", 800, 100f)
        assertEquals(582f, hostCapBottom, 0.001f)
        val latchedCapBottom =
            capsuleExpandedMaxHeightDp(
                "bottom", 900, 100f)
        assertEquals(682f, latchedCapBottom, 0.001f)
        assertTrue(650f - hostCapBottom > 0f)
        assertFalse(650f - latchedCapBottom > 0f)
        // And the capped stack's bottom stays
        // on the display with the host pair.
        assertTrue(100f + hostCapSide <= 800f)
        assertTrue(100f + hostCapBottom <= 800f)
    }

    @Test fun measuredPairSubstitutionIsDeleted() {
        val overlay = source("IslandOverlay.kt")
        val main = source("MainActivity.kt")
        assertFalse(overlay.contains(
            "fun capsuleMeasuredStackGeometry"))
        assertFalse(overlay.contains(
            "CAPSULE_MEASURED_ROOT_MIN_DP"))
        assertFalse(main.contains(
            "effectiveSurfaceHeightDp"))
        assertFalse(main.contains(
            "sheetRootHeightPx"))
        // CapsuleRoot passes the host pair
        // straight through to SideIsland.
        assertTrue(main.contains(
            "surfaceHeightDp = surfaceHeightDp,"))
        assertTrue(main.contains(
            "stackTopDp = stackTopDp)"))
    }
}
