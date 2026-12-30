package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v207 — the flying capsule + double bounce
 *  build (capsule-flying-bounce trace,
 *  2026-12-26). The trace convicted the
 *  PRESENTATION layer: geometry decisions were
 *  clean (§54 log), but every in-place
 *  updateViewLayout resize is frame-animated
 *  by the platform into a slide/squash — a
 *  second squash chained after the in-window
 *  squash at the settle (the double bounce),
 *  and visible travel at driver-less anchor
 *  steps (the flying). These tests execute
 *  the exact paths the trace convicted:
 *  S1 the rebuild-vs-resize executor decision
 *  (Taskbar pattern), S2 the dock-edge latch
 *  acceptance, S3 the scalar stability
 *  hysteresis, S4 the crossing guard at
 *  phase 0, S5 the dwell witness (instrument-
 *  ation only), S6 the DiagLog completeness.
 *  Home is untouched by every section. */
class V207Test {

    private fun key(
            kind: CapsuleWindowKind,
            sheet: Boolean =
                kind == CapsuleWindowKind.Expanded,
            replying: Boolean = false,
            miniWidthDp: Float = 92f,
            anchorPx: Int = 100,
            surfaceWDp: Int = 400,
            surfaceHDp: Int = 800,
            undoActive: Boolean = false,
            islandLeft: Boolean = false):
            CapsuleGeometryKey =
        CapsuleGeometryKey(kind, sheet, replying,
            miniWidthDp, anchorPx, surfaceWDp,
            surfaceHDp, undoActive, islandLeft)

    // ---------- S1: the executor decision ----

    @Test fun rebuildDecisionSettleAndLandingRebuild() {
        // A settle that is only a latch step
        // (same kind) rebuilds: the composition
        // already presents the final state, so
        // the window must ARRIVE there, not
        // travel there.
        val mini = key(CapsuleWindowKind.Mini)
        assertTrue(capsuleGeometryNeedsRebuild(
            mini, mini.copy(anchorPx = 140),
            "settle"))
        // v212 C2 SUPERSEDES v211's C1
        // supersession of the v207 routing
        // for the Expanded -> Mini shrink
        // (the overlay collapse's landing):
        // v211 routed this ONE kind change IN
        // PLACE (the rebuild's teardown at
        // that beat was the filmed vanish +
        // absent frames + drop-in, capsule-
        // collapse-vanish trace Q6), but
        // Barney's v211 film falsified the
        // in-place premise on device — the
        // platform presents the in-place
        // full-screen -> small resize as a
        // vanish, a longer gap and a slide
        // (capsule-v211-sidejump trace). So
        // the v207 routing is RESTORED for
        // this journey: the settle-class vias
        // rebuild again, with the rebuild's
        // removal deferred until the new
        // window presents (present-before-
        // remove — the teardown fault
        // answered in the executor, not the
        // routing). The full post-C2 table
        // is pinned by execution in
        // V212Test; the three assertions
        // below record the restoration here
        // so this file never states the C1
        // routing.
        val expanded = key(
            CapsuleWindowKind.Expanded)
        assertTrue(capsuleGeometryNeedsRebuild(
            expanded, mini, "settle"))
        assertTrue(capsuleGeometryNeedsRebuild(
            expanded, mini, "landing"))
        // A touch-end flush of an earned
        // settle: same restoration.
        assertTrue(capsuleGeometryNeedsRebuild(
            expanded, mini, "touch-end"))
    }

    @Test fun rebuildDecisionDriverBeatsStayInPlace() {
        // A flip-beat kind change is covered by
        // the driver playing inside the grown
        // window (morph / reverse squash /
        // appear): a window born in that beat
        // would compose the target state
        // directly and the driver would never
        // run. In-place, exactly as v206.
        val mini = key(CapsuleWindowKind.Mini)
        val expanded = key(
            CapsuleWindowKind.Expanded)
        val pancake = key(
            CapsuleWindowKind.Pancake)
        assertFalse(capsuleGeometryNeedsRebuild(
            mini, expanded, "refresh"))
        assertFalse(capsuleGeometryNeedsRebuild(
            expanded, mini, "refresh"))
        assertFalse(capsuleGeometryNeedsRebuild(
            mini, pancake, "crossing"))
        assertFalse(capsuleGeometryNeedsRebuild(
            pancake, mini, "summon"))
        // The reply-span beat keeps its window
        // (it is the IME target there).
        assertFalse(capsuleGeometryNeedsRebuild(
            mini, mini.copy(sheet = true),
            "reply"))
        // A same-kind sheet-span flip on a flip
        // beat likewise: the sheet's own
        // in-window presentation covers its
        // span change (v199/v204, accepted).
        assertFalse(capsuleGeometryNeedsRebuild(
            key(CapsuleWindowKind.Expanded),
            key(CapsuleWindowKind.Expanded)
                .copy(sheet = false), "refresh"))
    }

    @Test fun rebuildDecisionSameKindLatchStepsRebuild() {
        // Driver-less latch steps: no settle
        // will ever come and no driver plays —
        // the in-place resize WAS the flight.
        val mini = key(CapsuleWindowKind.Mini)
        assertTrue(capsuleGeometryNeedsRebuild(
            mini, mini.copy(anchorPx = 140),
            "refresh"))
        assertTrue(capsuleGeometryNeedsRebuild(
            mini, mini.copy(islandLeft = true),
            "refresh"))
        assertTrue(capsuleGeometryNeedsRebuild(
            mini, mini.copy(surfaceWDp = 800,
                surfaceHDp = 400), "refresh"))
        assertTrue(capsuleGeometryNeedsRebuild(
            mini, mini.copy(miniWidthDp = 120f),
            "refresh"))
        assertTrue(capsuleGeometryNeedsRebuild(
            mini, mini.copy(undoActive = true),
            "refresh"))
    }

    @Test fun rebuildDecisionNeverRebuilds() {
        val mini = key(CapsuleWindowKind.Mini)
        // No change at all.
        assertFalse(capsuleGeometryNeedsRebuild(
            mini, mini, "refresh"))
        assertFalse(capsuleGeometryNeedsRebuild(
            mini, mini, "settle"))
        // The reply span owns the IME target:
        // never rebuilt, in or out.
        assertFalse(capsuleGeometryNeedsRebuild(
            mini.copy(replying = true), mini,
            "settle"))
        assertFalse(capsuleGeometryNeedsRebuild(
            mini, mini.copy(replying = true),
            "settle"))
        // A birth beat never births twice.
        assertFalse(capsuleGeometryNeedsRebuild(
            mini, mini.copy(anchorPx = 140),
            "raise"))
        assertFalse(capsuleGeometryNeedsRebuild(
            mini, mini.copy(anchorPx = 140),
            "rebuild"))
        // Hidden presents nothing: no travel
        // is possible, in-place is enough.
        assertFalse(capsuleGeometryNeedsRebuild(
            mini, key(CapsuleWindowKind.Hidden),
            "refresh"))
    }

    @Test fun executorRoutingOverAFullCycle() {
        // The applier's command stream for an
        // expand -> retract cycle is byte-for-
        // byte v206's (the decisions did not
        // change); only the EXECUTION of each
        // command routes differently: the grow
        // stays in-place (driver cover), and
        // the landing release REBUILDS — the
        // v207 routing, restored by v212 C2
        // after v211's one-build in-place
        // detour (C1) was falsified on device
        // (capsule-v211-sidejump trace); the
        // rebuild's removal is deferred until
        // the new window presents, which is
        // executor behaviour, invisible to
        // this routing pin. V212Test pins the
        // routing table and this journey's
        // assertion.
        val a = CapsuleWindowApplier()
        val routed = mutableListOf<String>()
        var prev: CapsuleGeometryKey? = null
        fun exec(cmd: CapsuleGeometryCommand?) {
            if (cmd == null) return
            val p = prev
            routed += cmd.via + ":" +
                if (p != null &&
                        capsuleGeometryNeedsRebuild(
                            p, cmd.key, cmd.via))
                    "rebuild" else "in-place"
            prev = cmd.key
        }
        exec(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        exec(a.onTarget(key(
            CapsuleWindowKind.Expanded),
            "refresh"))
        exec(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        exec(a.onDriverSettled(
            CapsuleSettleSource.Squash))
        exec(a.onDriverSettled(
            CapsuleSettleSource.Morph))
        exec(a.onLandingFramePresented())
        assertEquals(listOf(
            "refresh:in-place",
            "refresh:in-place",
            "landing:rebuild"), routed)
    }

    // ---------- S2: latch acceptance ---------

    private fun latch(
            widthPx: Int = 300,
            kind: CapsuleWindowKind =
                CapsuleWindowKind.Pancake,
            stale: Boolean = false,
            epochChanged: Boolean = false,
            sideStable: Boolean = true,
            locX: Int = 40,
            viewW: Int = 300,
            surfaceW: Int = 1080,
            // v226 S2-capsule: the acceptance
            // core gained the presenter fact.
            // Every assertion in this file was
            // written for a PRESENTING sheet,
            // so the default is true and no
            // expected outcome changes; the
            // non-presenting cases are
            // exercised in V226Test.
            sheet: Boolean = true): Boolean =
        capsuleDockEdgeLatchAccepted(widthPx,
            kind, stale, epochChanged, sideStable,
            locX, viewW, surfaceW, sheet)

    @Test fun latchAcceptsASettledReading() {
        assertTrue(latch())
        assertTrue(latch(
            kind = CapsuleWindowKind.Mini))
        assertTrue(latch(
            kind = CapsuleWindowKind.Expanded))
        // Flush against the right edge is on
        // the surface, not off it.
        assertTrue(latch(locX = 780))
    }

    @Test fun latchRejectsTheFilmedWrongEdgeSequence() {
        // The §54 sequence: mid-transition the
        // window reads at the left while the
        // surface flips — stale dims on the
        // first layout, then a fresh posture
        // epoch on the next. Both rejected;
        // the settled reading after accepts.
        assertFalse(latch(stale = true,
            locX = 0))
        assertFalse(latch(epochChanged = true,
            locX = 0))
        assertTrue(latch(locX = 0))
    }

    @Test fun latchRejectsUnsettledWitnesses() {
        assertFalse(latch(widthPx = 1))
        assertFalse(latch(widthPx = 0))
        assertFalse(latch(
            kind = CapsuleWindowKind.Hidden))
        assertFalse(latch(sideStable = false))
        // A rect hanging off the surface (or
        // before it) is a transition artefact.
        assertFalse(latch(locX = 900))
        assertFalse(latch(locX = -20))
        assertFalse(latch(surfaceW = 0))
    }

    // ---------- S3: scalar hysteresis --------

    @Test fun scalarOnlyDiffShape() {
        val mini = key(CapsuleWindowKind.Mini)
        assertTrue(capsuleScalarOnlyDiff(mini,
            mini.copy(anchorPx = 140)))
        assertTrue(capsuleScalarOnlyDiff(mini,
            mini.copy(islandLeft = true)))
        assertTrue(capsuleScalarOnlyDiff(mini,
            mini.copy(surfaceWDp = 800)))
        assertFalse(capsuleScalarOnlyDiff(mini,
            mini))
        // Not scalars: kind, sheet, reply,
        // mini width, undo — real events.
        assertFalse(capsuleScalarOnlyDiff(mini,
            key(CapsuleWindowKind.Pancake)))
        assertFalse(capsuleScalarOnlyDiff(mini,
            mini.copy(sheet = true)))
        assertFalse(capsuleScalarOnlyDiff(mini,
            mini.copy(replying = true)))
        assertFalse(capsuleScalarOnlyDiff(mini,
            mini.copy(miniWidthDp = 120f)))
        assertFalse(capsuleScalarOnlyDiff(mini,
            mini.copy(undoActive = true)))
    }

    @Test fun scalarFlapAppliesNothing() {
        // The trace's flap: one derivation with
        // a transient anchor, then the settled
        // latch again — zero commands, the
        // window never jumps.
        val a = CapsuleWindowApplier()
        val mini = key(CapsuleWindowKind.Mini)
        assertNotNull(a.onTarget(mini, "refresh"))
        assertNull(a.onTarget(
            mini.copy(anchorPx = 400), "refresh"))
        assertNull(a.onTarget(mini, "refresh"))
        // Even re-deriving the flap value once
        // more after the settled latch does not
        // apply it (the counter restarted).
        assertNull(a.onTarget(
            mini.copy(anchorPx = 400), "refresh"))
    }

    @Test fun scalarStepAppliesAtSecondDerivation() {
        // A REAL step (the reading holds):
        // exactly one command, at the second
        // consecutive derivation.
        val a = CapsuleWindowApplier()
        val mini = key(CapsuleWindowKind.Mini)
        assertNotNull(a.onTarget(mini, "refresh"))
        val stepped = mini.copy(anchorPx = 140)
        assertNull(a.onTarget(stepped, "refresh"))
        val cmd = a.onTarget(stepped, "refresh")
        assertNotNull(cmd)
        assertEquals(140, cmd!!.key.anchorPx)
        // And it does not re-issue.
        assertNull(a.onTarget(stepped, "refresh"))
    }

    @Test fun scalarBypassAfterConfigurationChange() {
        // A fold/rotate re-anchor must not wait
        // for a second derivation: the host
        // notes the configuration change and the
        // next command issues at once.
        val a = CapsuleWindowApplier()
        val mini = key(CapsuleWindowKind.Mini)
        assertNotNull(a.onTarget(mini, "refresh"))
        a.noteConfigurationChange()
        val folded = mini.copy(surfaceWDp = 800,
            surfaceHDp = 400, anchorPx = 700)
        assertNotNull(a.onTarget(folded,
            "refresh"))
    }

    @Test fun kindBeatsUnchangedByHysteresis() {
        // The v205 beats are byte-identical:
        // grow in the flip beat, shrink held
        // for its settle — the hysteresis gates
        // only same-kind scalar changes.
        val a = CapsuleWindowApplier()
        assertNotNull(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        assertNotNull(a.onTarget(key(
            CapsuleWindowKind.Expanded),
            "refresh"))
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Squash))
    }

    // ---------- S4: crossing guard, phase 0 --

    @Test fun crossingGuardSuppressesThePhase0Hide() {
        // The §54 flicker sequence: the
        // crossing zeroed showUntilMs; a refresh
        // still reading foreground-true inside
        // the guard window derived phase 0
        // (Hidden) while the level-triggered
        // reading a beat later derived Pancake.
        // With the guard fed into the
        // derivation, the foreground-true
        // refresh derives the SAME Pancake.
        assertEquals(0, overlayCapsulePhase(
            hasEvents = true,
            launcherForeground = true,
            expanded = false, callActive = false,
            nowMs = 5_000, showUntilMs = 0))
        assertEquals(2, overlayCapsulePhase(
            hasEvents = true,
            launcherForeground = true,
            expanded = false, callActive = false,
            nowMs = 5_000, showUntilMs = 0,
            crossingGuardActive = true))
        // The target composition agrees.
        assertEquals(CapsuleWindowKind.Pancake,
            overlayCapsuleTarget(
                hasEvents = true,
                launcherForeground = true,
                expanded = false,
                callActive = false,
                nowMs = 5_000, showUntilMs = 0,
                crossingGuardActive = true))
    }

    @Test fun crossingGuardExpiresAndHomeStillHides() {
        // Guard inactive (the default, and the
        // state after the guard window): home
        // hides immediately, exactly as before.
        assertEquals(0, overlayCapsulePhase(
            hasEvents = true,
            launcherForeground = true,
            expanded = false, callActive = false,
            nowMs = 60_000, showUntilMs = 0,
            crossingGuardActive = false))
        // No events hides under the guard too:
        // there is no capsule to protect.
        assertEquals(0, overlayCapsulePhase(
            hasEvents = false,
            launcherForeground = true,
            expanded = false, callActive = false,
            nowMs = 5_000, showUntilMs = 0,
            crossingGuardActive = true))
        // Over an app (not foreground) the guard
        // changes nothing.
        assertEquals(2, overlayCapsulePhase(
            hasEvents = true,
            launcherForeground = false,
            expanded = false, callActive = false,
            nowMs = 5_000, showUntilMs = 0,
            crossingGuardActive = true))
        assertEquals(1, overlayCapsulePhase(
            hasEvents = true,
            launcherForeground = false,
            expanded = false, callActive = false,
            nowMs = 5_000, showUntilMs = 9_000,
            crossingGuardActive = true))
    }

    // ---------- S5: dwell witness ------------

    @Test fun dwellArmReportsArmReplaceUnchanged() {
        // The witness sequence the §54 log
        // needed: arm, an identical re-arm
        // (unchanged — the host logs nothing),
        // a REPLACED deadline (what a busy
        // shade re-writing the show-until
        // produces — the ~70s dwell suspect),
        // then due exactly once.
        val arbiter = CapsuleDwellArbiter()
        val t1 = arbiter.arm(10_000,
            CapsuleWindowKind.Pancake)
        assertEquals(DwellArmOutcome.ARMED,
            arbiter.lastArmReport!!.outcome)
        assertEquals(10_000L,
            arbiter.lastArmReport!!.deadlineMs)
        val t2 = arbiter.arm(10_000,
            CapsuleWindowKind.Pancake)
        assertEquals(t1, t2)
        assertEquals(DwellArmOutcome.UNCHANGED,
            arbiter.lastArmReport!!.outcome)
        val t3 = arbiter.arm(13_000,
            CapsuleWindowKind.Pancake)
        assertTrue(t3 != t2)
        assertEquals(DwellArmOutcome.REPLACED,
            arbiter.lastArmReport!!.outcome)
        assertEquals(13_000L,
            arbiter.lastArmReport!!.deadlineMs)
        assertEquals(CapsuleWindowKind.Pancake,
            arbiter.lastArmReport!!.target)
        // Behaviour untouched by the witness:
        // early wakeup null, due once.
        assertNull(arbiter.due(t3, 12_000))
        assertEquals(CapsuleWindowKind.Pancake,
            arbiter.due(t3, 13_500))
        assertNull(arbiter.due(t3, 14_000))
    }

    @Test fun dwellWitnessLineShape() {
        val arm = capsuleDwellArmDiagLine(
            DwellArmOutcome.ARMED, 13_000,
            "Pancake", "overlayShowUntil")
        assertTrue(arm.contains("capsule-dwell arm"))
        assertTrue(arm.contains(
            "deadline=13000"))
        assertTrue(arm.contains(
            "target=Pancake"))
        assertTrue(arm.contains(
            "source=overlayShowUntil"))
        val replace = capsuleDwellArmDiagLine(
            DwellArmOutcome.REPLACED, 16_000,
            "Pancake", "overlayShowUntil")
        assertTrue(replace.contains(
            "capsule-dwell replace"))
    }

    // ---------- S6: DiagLog completeness -----

    @Test fun geometryLineCarriesTheNewFields() {
        val line = overlayGeometryDiagLine(
            via = "settle",
            oldWidth = 1080, oldHeight = 2400,
            oldX = 0, oldY = 0,
            newWidth = 400, newHeight = 120,
            newX = 600, newY = 80,
            target = "Mini", applied = "Mini",
            sheet = false,
            gravity = 51, islandLeft = false,
            latchedEdgePx = 1000, stale = true,
            postureEpoch = 7)
        assertTrue(line.contains("gravity=51"))
        assertTrue(line.contains("left=false"))
        assertTrue(line.contains("edge=1000"))
        assertTrue(line.contains("stale=true"))
        assertTrue(line.contains("posture=7"))
        // The v205 fields survive untouched.
        assertTrue(line.contains(
            "1080x2400@0,0 -> 400x120@600,80"))
        assertTrue(line.contains("via=settle"))
    }

    @Test fun birthAndLatchLineShapes() {
        val birth = overlayGeometryBirthDiagLine(
            via = "geometry",
            width = 400, height = 120,
            x = 600, y = 80,
            gravity = 51, applied = "Mini")
        assertTrue(birth.contains(
            "overlay-geometry birth"))
        assertTrue(birth.contains(
            "via=geometry"))
        assertTrue(birth.contains(
            "400x120@600,80"))
        assertTrue(birth.contains(
            "applied=Mini"))
        val latchLine = capsuleLatchDiagLine(
            edgePx = 1000, islandLeft = false,
            locationXPx = 700, locationYPx = 80)
        assertTrue(latchLine.contains(
            "capsule-latch write"))
        assertTrue(latchLine.contains(
            "edge=1000"))
        assertTrue(latchLine.contains(
            "loc=700,80"))
    }

    // ---------- S7: taskbar–Library ----------

    @Test fun recordedFramePadOneDecision() {
        // Finding A's pinning case: a recording
        // within the tolerant predicate but NOT
        // exact (a few dp of rounding) must
        // yield the RECORDED pad for the window
        // band — the same pad the composition
        // takes from the same recording — never
        // the system-bar fallback.
        assertEquals(24f, taskbarRecordedFramePadDp(
            recordedTopDp = 24f,
            recordedWDp = 400, recordedHDp = 800,
            configWDp = 404, configHDp = 800,
            recordedBottomDp = 24f,
            fallbackPadDp = 16f), 0.001f)
        // An exact recording, trivially.
        assertEquals(24f, taskbarRecordedFramePadDp(
            recordedTopDp = 24f,
            recordedWDp = 400, recordedHDp = 800,
            configWDp = 400, configHDp = 800,
            recordedBottomDp = 24f,
            fallbackPadDp = 16f), 0.001f)
        // No recording: the fallback, clamped.
        assertEquals(16f, taskbarRecordedFramePadDp(
            recordedTopDp = -1f,
            recordedWDp = 400, recordedHDp = 800,
            configWDp = 400, configHDp = 800,
            recordedBottomDp = 24f,
            fallbackPadDp = 16f), 0.001f)
        // A far / swapped surface never matches:
        // fallback again.
        assertEquals(16f, taskbarRecordedFramePadDp(
            recordedTopDp = 24f,
            recordedWDp = 800, recordedHDp = 400,
            configWDp = 400, configHDp = 800,
            recordedBottomDp = 24f,
            fallbackPadDp = 16f), 0.001f)
        // The window band built on the decision
        // therefore contains the composition's
        // frame: band = ceil(110 + pad).
        assertEquals(134, taskbarBottomBandDp(
            taskbarRecordedFramePadDp(
                recordedTopDp = 24f,
                recordedWDp = 400, recordedHDp = 800,
                configWDp = 404, configHDp = 800,
                recordedBottomDp = 24f,
                fallbackPadDp = 16f)))
    }

    @Test fun libraryReserveMatchesThePillSeat() {
        // Finding C: the bottom reserve is the
        // pill's seat (bottom pad 10 + height
        // 28 = top at 38) plus the frame gap.
        // v234 RE-ORACLE (deliberate, S2 — Izzy
        // trace Finding 1): the seat is 2dp now
        // (window flush on the dock surface), so
        // the same arithmetic gives top at 30
        // and a 38 reserve.
        assertEquals(2,
            libraryRetractHandleBottomPadDp(false))
        assertEquals(30 + LIBRARY_FRAME_GAP_DP,
            libraryRetractBottomInsetDp("bottom"))
        assertEquals(38,
            libraryRetractBottomInsetDp("bottom"))
        // Side docks unchanged.
        assertEquals(34,
            libraryRetractBottomInsetDp("left"))
        assertEquals(34,
            libraryRetractBottomInsetDp("right"))
    }

    @Test fun geometryCompletenessSourcePins() {
        // The FAILED line replaces the silent
        // catch; births are logged at the
        // addView; the latch write logs only
        // on acceptance (the listener's accept
        // branch). Source pins, LogicTest-style.
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/" +
                "foldduo")
        val overlay = java.io.File(dir,
            "IslandOverlay.kt").readText()
        assertTrue(overlay.contains(
            "updateViewLayout\" +\n" +
            "                    \" FAILED via=") ||
            overlay.contains("FAILED via="))
        assertTrue(overlay.contains(
            "overlayGeometryBirthDiagLine("))
        assertTrue(overlay.contains(
            "capsuleLatchDiagLine("))
        assertTrue(overlay.contains(
            "capsuleGeometryNeedsRebuild("))
        assertTrue(overlay.contains(
            "capsuleDockEdgeLatchAccepted("))
        // HOME FROZEN: the rebuild executor
        // lives only in the overlay host.
        val home = java.io.File(dir,
            "MainActivity.kt").readText()
        assertFalse(home.contains(
            "capsuleGeometryNeedsRebuild"))
        assertFalse(home.contains(
            "rebuildWindowForGeometry"))
    }
}
