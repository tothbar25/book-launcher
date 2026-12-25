package com.walhsys.foldduo

import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** v202 — the overlay retract is the HOME
 *  retract, as ONE shared driver (differential
 *  audit 25 Dec, headline H1: through v200 the
 *  overlay retract ran the raw AnimatedContent
 *  morph — frame-proven hold -> cut — while
 *  home's retract was the v199-B transform
 *  intercept; v200's "same code path" held
 *  only for expand, which is why Barney's
 *  verdict survived three architectures).
 *  Pins: (A) the retract routes through the
 *  shared CapsuleRetractIntercept on both
 *  surfaces — the home-only twin state is
 *  GONE from the sources, so a surface
 *  cannot silently grow its own retract
 *  again; (B) the decision matrix; (C) the
 *  state contract against the REAL intercept:
 *  an overlay retract holds the morph target
 *  at expanded until the progress animation
 *  completes, then flips — and a mid-flight
 *  reversal never flips it; (D) the H6
 *  pancake freeze can no longer freeze a
 *  retract in flight. Source scans + pure
 *  functions + the real holder under a test
 *  frame clock. */
class V202Test {

    private fun sourceDir(): java.io.File {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        return dir
    }

    private fun mainSource(): String =
        java.io.File(sourceDir(),
            "MainActivity.kt").readText()

    private fun overlaySource(): String =
        java.io.File(sourceDir(),
            "IslandOverlay.kt").readText()

    // ---- A: one shared driver, no twin ----

    @Test fun sharedInterceptExistsAndIsDrivenOnce() {
        val overlay = overlaySource()
        assertTrue(overlay.contains(
            "class CapsuleRetractIntercept"))
        assertTrue(overlay.contains(
            "fun rememberCapsuleRetractIntercept"))
        // The intercept itself is surface-blind:
        // no homeSurface branch may exist inside
        // the driver (class + its composable,
        // sliced out of the file).
        val driverSlice = overlay.substring(
            overlay.indexOf(
                "class CapsuleRetractIntercept"),
            overlay.indexOf(
                "fun capsuleShowExpanded"))
        assertFalse(
            "the shared intercept must not know " +
                "which surface it runs on",
            driverSlice.contains("homeSurface"))
        val main = mainSource()
        // SideIsland drives it exactly once —
        // one call site, both surfaces (the
        // composable is shared by CapsuleRoot).
        assertEquals(1, main.split(
            "rememberCapsuleRetractIntercept(")
            .size - 1)
        // The morph target is the intercept's,
        // on both surfaces — not a surface
        // branch.
        assertTrue(main.contains(
            ".updateTransition(retract.morphTarget,"))
        // The transform layer reads the
        // intercept, not surface state.
        assertTrue(main.contains(
            "retract.layerEngaged"))
        assertTrue(main.contains(
            "retract.layerScaleX()"))
        // The landing swap is the intercept's.
        assertTrue(main.contains(
            "val landingSwap = retract.landed &&"))
    }

    @Test fun homeOnlyRetractStateIsGone() {
        // The v199-B home-only twin state: if
        // any of it returns, a surface-specific
        // retract has been rebuilt and the
        // divergence this build exists to kill
        // is back. Scan every main source.
        val gone = listOf(
            "homeMorphTarget", "homeRetractProgress",
            "homeRetractActive", "homeRetractLanded",
            "homeMiniSize", "homeExpSize",
            "capsuleHomeRetractUsesTransform")
        val files = sourceDir().listFiles { f ->
            f.extension == "kt" }!!
        assertTrue(files.isNotEmpty())
        for (f in files) {
            val text = f.readText()
            for (name in gone) assertFalse(
                "$name must not exist in ${f.name}",
                text.contains(name))
        }
    }

    // ---- B: the decision matrix ----

    @Test fun retractDecisionMatrix() {
        // Expand always belongs to the morph.
        assertEquals(
            CapsuleRetractDecision.Expand,
            capsuleRetractDecision(
                expanded = true,
                morphTargetExpanded = false,
                miniSizeKnown = false,
                expSizeKnown = false))
        // Retract with target held + both sizes:
        // the transform intercept.
        assertEquals(
            CapsuleRetractDecision.RetractTransform,
            capsuleRetractDecision(
                expanded = false,
                morphTargetExpanded = true,
                miniSizeKnown = true,
                expSizeKnown = true))
        // Born expanded (no minimised size):
        // the legacy morph takes that retract.
        assertEquals(
            CapsuleRetractDecision.RetractMorph,
            capsuleRetractDecision(
                expanded = false,
                morphTargetExpanded = true,
                miniSizeKnown = false,
                expSizeKnown = true))
        // Target already handed over: morph.
        assertEquals(
            CapsuleRetractDecision.RetractMorph,
            capsuleRetractDecision(
                expanded = false,
                morphTargetExpanded = false,
                miniSizeKnown = true,
                expSizeKnown = true))
    }

    // ---- C: the state contract, real holder ----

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

    @Test fun retractHoldsTargetUntilProgressCompletes() {
        val clock = BroadcastFrameClock()
        val intercept = sizedIntercept()
        runBlocking(clock) {
            val job = launch {
                intercept.drive(false, 260) }
            // Let the drive start; it suspends at
            // the first animation frame, which
            // the test clock has not sent.
            yield()
            // No frame has run: the animation
            // cannot have progressed, so the
            // morph target must still be held at
            // expanded and the layer engaged —
            // this is the overlay's new retract
            // state, read off the shared driver.
            assertTrue(intercept.active)
            assertTrue(intercept.morphTarget)
            assertTrue(intercept.layerEngaged)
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
            // Only at completion: landed + flip.
            assertFalse(intercept.morphTarget)
            assertTrue(intercept.landed)
            assertEquals(0f,
                intercept.progress.value, 0.001f)
            // Settle cleanup clears the flags.
            intercept.onMorphSettled()
            assertFalse(intercept.landed)
            assertFalse(intercept.active)
        }
    }

    @Test fun retractReversalNeverFlipsTarget() {
        val clock = BroadcastFrameClock()
        val intercept = sizedIntercept()
        runBlocking(clock) {
            val job = launch {
                intercept.drive(false, 260) }
            clock.sendFrame(0L); yield()
            clock.sendFrame(16_666_667L); yield()
            // Mid-flight reversal: the driving
            // effect relaunches (LaunchedEffect
            // cancels the old drive) — the
            // landing lines must never have run.
            job.cancel()
            job.join()
            assertTrue(intercept.morphTarget)
            assertFalse(intercept.landed)
            assertTrue(
                intercept.progress.value > 0f)
            // The expand drive restores identity.
            intercept.drive(true, 260)
            assertTrue(intercept.morphTarget)
            assertFalse(intercept.active)
            assertEquals(1f,
                intercept.progress.value, 0.001f)
        }
    }

    @Test fun bornExpandedFallsBackToMorph() {
        val intercept = CapsuleRetractIntercept(
            initialExpanded = true)
        runBlocking {
            // No sizes recorded: the RetractMorph
            // path never animates, so no frame
            // clock is needed.
            intercept.drive(false, 260)
            assertFalse(intercept.morphTarget)
            assertFalse(intercept.active)
            assertFalse(intercept.landed)
        }
    }

    // ---- D: H6 — the freeze vs the retract ----

    @Test fun pancakeFreezeCannotFreezeALiveRetract() {
        // Designed path: a direct expanded ->
        // pancake squash (nothing inner running)
        // carries the expanded content — the
        // freeze holds the target at expanded.
        assertTrue(capsuleShowExpanded(
            pancaked = true, expanded = false,
            wasExpanded = true,
            squashProgress = 0.5f,
            innerRunning = false,
            innerTargetExpanded = true))
        // The H6 route: a retract is IN FLIGHT
        // (inner driver running, target already
        // delivered minimised) and the pancake
        // lands — even with the frozen value
        // still saying expanded, the delivered
        // target must stay minimised: the
        // freeze may not cancel the retract.
        assertFalse(capsuleShowExpanded(
            pancaked = true, expanded = false,
            wasExpanded = true,
            squashProgress = 0f,
            innerRunning = true,
            innerTargetExpanded = false))
        // An expand in flight keeps the freeze
        // exactly as before (expand untouched).
        assertTrue(capsuleShowExpanded(
            pancaked = true, expanded = false,
            wasExpanded = true,
            squashProgress = 0f,
            innerRunning = true,
            innerTargetExpanded = true))
        // Non-pancaked branches unchanged:
        // settled unsquash follows the target,
        // a mid-unsquash keeps content minimised
        // until the squash settles.
        assertTrue(capsuleShowExpanded(
            pancaked = false, expanded = true,
            wasExpanded = false,
            squashProgress = 0f,
            innerRunning = false,
            innerTargetExpanded = false))
        assertFalse(capsuleShowExpanded(
            pancaked = false, expanded = true,
            wasExpanded = false,
            squashProgress = 0.5f,
            innerRunning = false,
            innerTargetExpanded = true))
        assertFalse(capsuleShowExpanded(
            pancaked = false, expanded = false,
            wasExpanded = true,
            squashProgress = 0f,
            innerRunning = false,
            innerTargetExpanded = false))
    }
}
