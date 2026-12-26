package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v212 — the collapse build, second
 *  executor (capsule-v211-sidejump trace,
 *  2026-12-26). Barney's device verdict on
 *  v211 (26 Dec 14:15): "This has the old
 *  side jump animation." His slowed film,
 *  HQ frame-measured: the stack squashes
 *  into the pill band over ~27 frames, the
 *  capsule VANISHES in one frame, ~45
 *  frames of nothing, then the mini
 *  reappears up and to the left and slides
 *  right and down into rest over ~50
 *  frames. His v211 log proved C1 live
 *  (apply via=landing -> the exact Mini
 *  rect, NO birth line; rail single-valued;
 *  target == applied; y constant) — so the
 *  vanish + longer gap + slide are the
 *  PLATFORM's presentation of the in-place
 *  full-screen -> small resize: the
 *  remapped object is the whole buffer,
 *  whose only visible object is the pill,
 *  so the pill leaves the presented slice
 *  (the v207 S1 finding, re-exposed by C1
 *  on exactly one beat). The in-place
 *  premise has had its device trial on
 *  this journey and produced the worst
 *  film of the three executors; no second
 *  in-place variant is built.
 *
 *  C2 (this build, the trace's Q5 scope):
 *  the Expanded -> Mini shrink REBUILDS
 *  again (the routing flip is pinned
 *  below), but the rebuild defers the old
 *  sheet's removal until the NEW window's
 *  first frame has presented — present-
 *  before-remove. The temporal decision
 *  is the pure CapsulePresentBeforeRemove
 *  core, executed below; the host wiring
 *  (view identity, postOnAnimation) is
 *  pinned structurally and labelled as a
 *  pin. Companion (a): the journey's X is
 *  derived from the outgoing sheet's own
 *  measured on-screen dock edge — the
 *  derivation (capsuleLatchedDockEdgePx +
 *  capsuleExplicitXPx over synthetic sheet
 *  rects) is executed below; the host's
 *  measure/consume wiring is pinned. The
 *  witness line's formatter is executed;
 *  its host triggers are pinned.
 *
 *  What no JVM test can execute is the
 *  presented frame stream — the vanish /
 *  gap / drop are device-judged (§72); the
 *  witness line makes the next verdict
 *  log-decidable. */
class V212Test {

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

    // ------ C2: the routing table ---------

    @Test fun collapseShrinkRoutesToRebuildAgainOnSettleClassVias() {
        // THE RESTORATION: the Expanded ->
        // Mini shrink routes to the rebuild
        // executor on every settle-class
        // beat, exactly as pre-v211. v211's
        // C1 carve-out (false on all three)
        // is superseded — its device film is
        // the reason (see the file header).
        val expanded = key(
            CapsuleWindowKind.Expanded)
        val mini = key(CapsuleWindowKind.Mini)
        assertTrue(capsuleGeometryNeedsRebuild(
            expanded, mini, "settle"))
        assertTrue(capsuleGeometryNeedsRebuild(
            expanded, mini, "landing"))
        assertTrue(capsuleGeometryNeedsRebuild(
            expanded, mini, "touch-end"))
    }

    @Test fun routingAroundTheJourneyUnchanged() {
        // The flip is one cell of the table:
        // the flip-beat routing of the same
        // kind change stays in-place (driver
        // cover); same-kind settle rebuilds
        // stay rebuilds; the reply span and
        // Hidden never rebuild; a birth beat
        // never births twice.
        val expanded = key(
            CapsuleWindowKind.Expanded)
        val mini = key(CapsuleWindowKind.Mini)
        assertFalse(capsuleGeometryNeedsRebuild(
            expanded, mini, "refresh"))
        assertTrue(capsuleGeometryNeedsRebuild(
            mini, mini.copy(anchorPx = 140),
            "settle"))
        assertTrue(capsuleGeometryNeedsRebuild(
            key(CapsuleWindowKind.Pancake),
            key(CapsuleWindowKind.Pancake)
                .copy(anchorPx = 60), "settle"))
        assertFalse(capsuleGeometryNeedsRebuild(
            mini.copy(replying = true), mini,
            "settle"))
        assertFalse(capsuleGeometryNeedsRebuild(
            mini, key(CapsuleWindowKind.Hidden),
            "refresh"))
        assertFalse(capsuleGeometryNeedsRebuild(
            expanded, mini, "raise"))
        assertFalse(capsuleGeometryNeedsRebuild(
            expanded, mini, "rebuild"))
    }

    // ------ the journey, executed ---------

    @Test fun collapseJourneyShrinkCommandRoutesToRebuild() {
        // The V205Test sequence, executed to
        // the journey's ONE shrink command
        // (grow in the flip beat; the shrink
        // held through the wrong settle and
        // the Morph settle alone; the
        // landing frame releases it). The
        // applier's hold is C2-untouched —
        // settle ownership and the landing
        // gate are exactly v211's; the
        // routing assertion ON the command
        // flips back to the rebuild.
        val a = CapsuleWindowApplier()
        val first = a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh")
        assertNotNull(first)
        val grown = a.onTarget(key(
            CapsuleWindowKind.Expanded),
            "refresh")
        assertNotNull(grown)
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Squash))
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Morph))
        val cmd = a.onLandingFramePresented()
        assertNotNull(cmd)
        assertEquals("landing", cmd!!.via)
        assertEquals(CapsuleWindowKind.Mini,
            cmd.key.kind)
        assertTrue(
            "the collapse shrink must route " +
                "to the (deferring) rebuild",
            capsuleGeometryNeedsRebuild(
                grown!!.key, cmd.key, cmd.via))
        assertEquals(CapsuleWindowKind.Mini,
            a.applied)
        assertFalse(a.transitioning)
    }

    @Test fun collapseJourneySettleReleasedShrinkRoutesToRebuild() {
        // The presented-first order: the
        // Morph settle releases the shrink
        // via=settle; that beat routes to
        // the rebuild too.
        val a = CapsuleWindowApplier()
        a.onTarget(key(CapsuleWindowKind.Mini),
            "refresh")
        val grown = a.onTarget(key(
            CapsuleWindowKind.Expanded),
            "refresh")
        assertNotNull(grown)
        a.onTarget(key(CapsuleWindowKind.Mini),
            "refresh")
        assertNull(a.onLandingFramePresented())
        val cmd = a.onDriverSettled(
            CapsuleSettleSource.Morph)
        assertNotNull(cmd)
        assertEquals("settle", cmd!!.via)
        assertEquals(CapsuleWindowKind.Mini,
            cmd.key.kind)
        assertTrue(
            "the settle-released collapse " +
                "shrink must route to the " +
                "(deferring) rebuild",
            capsuleGeometryNeedsRebuild(
                grown!!.key, cmd.key, cmd.via))
        assertEquals(CapsuleWindowKind.Mini,
            a.applied)
    }

    // ------ C2: the deferral core ---------

    @Test fun removalNeverIssuesBeforeThePresentedSignal() {
        // No arm, no removal — a stray
        // presented signal or flush on an
        // unarmed core issues nothing.
        val core = CapsulePresentBeforeRemove()
        assertFalse(core.isArmed)
        assertFalse(core.onPresented())
        assertFalse(core.flush())
    }

    @Test fun presentedSignalIssuesTheRemovalExactlyOnce() {
        val core = CapsulePresentBeforeRemove()
        core.arm()
        assertTrue(core.isArmed)
        // The presented path issues it...
        assertTrue(core.onPresented())
        assertFalse(core.isArmed)
        // ...and no second beat can issue
        // it again — not a repeated signal,
        // not a late flush.
        assertFalse(core.onPresented())
        assertFalse(core.flush())
    }

    @Test fun flushIssuesAnUnpresentedRemovalExactlyOnce() {
        // A superseding beat arrives before
        // the new window ever presents: the
        // flush issues the removal (the old
        // window may not stand), and the
        // presented signal afterwards finds
        // nothing to issue.
        val core = CapsulePresentBeforeRemove()
        core.arm()
        assertTrue(core.flush())
        assertFalse(core.isArmed)
        assertFalse(core.flush())
        assertFalse(core.onPresented())
    }

    @Test fun rearmStartsAFreshCycle() {
        val core = CapsulePresentBeforeRemove()
        core.arm()
        assertTrue(core.onPresented())
        core.arm()
        assertTrue(core.isArmed)
        assertTrue(core.flush())
        assertFalse(core.onPresented())
    }

    // ------ (a): the edge derivation ------

    @Test fun measuredEdgeDerivationPreservesTheDockEdgeAcrossWidths() {
        // The (a) derivation, executed as
        // the host composes it: the sheet's
        // measured on-screen dock edge
        // (capsuleLatchedDockEdgePx over the
        // sheet's getLocationOnScreen x +
        // width) feeds the explicit-X
        // placement (capsuleExplicitXPx);
        // the Mini's dock edge must land
        // EXACTLY on the sheet's edge at
        // every Mini width — the property
        // the gravity branch could not
        // promise (v151: Samsung's gravity
        // inset is width-dependent).
        // Right dock, full-width sheet at
        // the display's left edge.
        val sheetEdge = capsuleLatchedDockEdgePx(
            locationXPx = 0, widthPx = 1080,
            islandLeft = false)
        assertEquals(1080, sheetEdge)
        for (miniW in listOf(200, 282, 325,
                400, 720)) {
            val x = capsuleExplicitXPx(
                sheetEdge, miniW, false)
            assertEquals(
                "mini width $miniW must keep " +
                    "the dock edge",
                sheetEdge, x + miniW)
        }
        // Right dock, a sheet NOT at the
        // display edge (a narrower surface):
        // the edge follows the SHEET, not
        // any display-width reading (the
        // v181 off-screen lesson).
        val offsetEdge =
            capsuleLatchedDockEdgePx(
                locationXPx = 100, widthPx = 900,
                islandLeft = false)
        assertEquals(1000, offsetEdge)
        for (miniW in listOf(282, 325)) {
            val x = capsuleExplicitXPx(
                offsetEdge, miniW, false)
            assertEquals(offsetEdge, x + miniW)
        }
        // Left dock: the edge is the sheet's
        // left edge and the placement is the
        // edge itself, at every width.
        val leftEdge = capsuleLatchedDockEdgePx(
            locationXPx = 36, widthPx = 1044,
            islandLeft = true)
        assertEquals(36, leftEdge)
        for (miniW in listOf(282, 325, 400)) {
            assertEquals(leftEdge,
                capsuleExplicitXPx(
                    leftEdge, miniW, true))
        }
    }

    // ------ the witness line --------------

    @Test fun witnessLineCarriesContentWindowAndState() {
        val witness = CapsuleBranchWitness(
            windowX = 923, windowY = 14,
            width = 325, height = 100,
            shown = true, morphTarget = false,
            landed = true, layerEngaged = false,
            appearArmed = false)
        val line = capsuleContentWitnessDiagLine(
            trigger = "branch",
            contentX = 923, contentY = 146,
            contentW = 325, contentH = 100,
            windowX = 923, windowY = 132,
            windowW = 325, windowH = 194,
            sheet = false, witness = witness)
        assertEquals(
            "capsule-witness at=branch" +
                " content=325x100@923,146" +
                " window=325x194@923,132" +
                " sheet=false" +
                " state=shown=true" +
                ",morph=minimised" +
                ",landed=true,layer=false" +
                ",appear=false",
            line)
        // Before any branch report: the
        // content reads absent and the state
        // none — the vanish's log shape (a
        // window standing with no content
        // report inside it).
        val absent = capsuleContentWitnessDiagLine(
            trigger = "apply",
            contentX = null, contentY = null,
            contentW = null, contentH = null,
            windowX = 0, windowY = 0,
            windowW = 1248, windowH = 1972,
            sheet = true, witness = null)
        assertEquals(
            "capsule-witness at=apply" +
                " content=absent" +
                " window=1248x1972@0,0" +
                " sheet=true state=none",
            absent)
    }

    // ------ host wiring pins --------------
    // PIN (structural, labelled as such):
    // the deferral's host glue — view
    // identity, the postOnAnimation beat,
    // the measured-edge arming — lives in
    // the service and cannot execute on the
    // JVM. These pins hold the wiring's
    // shape: the ordering the film judges
    // (arm at the birth, removal only from
    // the licensed beats) is the core's,
    // executed above; what is pinned here
    // is that the host actually routes
    // through it.

    private fun overlaySource(): String =
        java.io.File(
            "app/src/main/java/com/walhsys/" +
                "foldduo/IslandOverlay.kt")
            .readText()

    @Test fun pinDeferralArmsAtTheBirthAndRemovesOnlyThroughTheCore() {
        val src = overlaySource()
        val fnStart = src.indexOf(
            "fun rebuildWindowForGeometry")
        assertTrue(fnStart >= 0)
        val fn = src.substring(fnStart,
            src.indexOf("\n    private fun ",
                fnStart + 10))
        // The deferral branch arms the core
        // with the old pair stashed...
        val armAt = fn.indexOf(
            "presentBeforeRemove.arm()")
        assertTrue(armAt >= 0)
        assertTrue(fn.contains(
            "pendingRemovalView = old"))
        assertTrue(fn.contains(
            "pendingPresentedView = root"))
        // ...and returns BEFORE the immediate
        // dispose/remove block: on the
        // deferring path the old window is
        // not touched in the birth beat.
        val immediateRemove = fn.indexOf(
            "wm.removeView(old)")
        assertTrue(immediateRemove > armAt)
        val deferReturn = fn.indexOf(
            "return true", armAt)
        assertTrue(deferReturn in
            armAt until immediateRemove)
    }

    @Test fun pinPresentedSignalAndMeasuredEdgeWiring() {
        val src = overlaySource()
        // The presented signal: the branch
        // witness from the armed pair's NEW
        // window posts the removal to that
        // window's next frame beat, gated by
        // the core.
        val witnessAt = src.indexOf(
            "fun onBranchWitness")
        assertTrue(witnessAt >= 0)
        val witnessFn = src.substring(witnessAt,
            src.indexOf("\n    private fun ",
                witnessAt + 10))
        assertTrue(witnessFn.contains(
            "view === pendingPresentedView"))
        assertTrue(witnessFn.contains(
            "postOnAnimation"))
        // (The core call is line-broken in
        // the source — "presentBeforeRemove"
        // and ".onPresented()" on separate
        // lines — so the pin checks the two
        // tokens, not the joined literal.)
        assertTrue(witnessFn.contains(
            "presentBeforeRemove"))
        assertTrue(witnessFn.contains(
            ".onPresented()"))
        // The (a) arming: executeGeometry
        // measures the live sheet window's
        // own location for the journey...
        assertTrue(src.contains(
            "capsuleLatchedDockEdgePx("))
        assertTrue(src.contains(
            "measuredDockEdgePx ="))
        // ...and the derivation consumes the
        // measured edge ahead of the latch.
        val paramsAt = src.indexOf(
            "fun exactRectParams")
        assertTrue(paramsAt >= 0)
        val paramsFn = src.substring(paramsAt,
            src.indexOf("\n    private fun ",
                paramsAt + 10))
        val measuredAt = paramsFn.indexOf(
            "measuredDockEdgePx")
        val latchAt = paramsFn.indexOf(
            "latchedDockEdgePx")
        assertTrue(measuredAt >= 0)
        assertTrue(latchAt > measuredAt)
    }
}
