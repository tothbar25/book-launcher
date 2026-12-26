package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v211 — the collapse build (capsule-
 *  collapse-vanish trace, 2026-12-26).
 *  Barney's slowed v210 clip of the overlay
 *  COLLAPSE (expanded stack over an app ->
 *  Mini): the stack squashes smoothly for
 *  ~43 frames, then vanishes in ONE frame,
 *  the capsule is absent ~3-4 frames, and
 *  the mini re-appears above its rest place
 *  and drops into it. The trace convicted
 *  the executor, not the motion: the shared
 *  retract squash runs in the sheet window,
 *  but the shrink that lands it executed
 *  through the v207 REBUILD executor —
 *  buildWindow births a new window at the
 *  Mini rect and wm.removeView(old) kills
 *  the sheet in the same host beat, before
 *  the new window presents a frame. The
 *  vanish is the removeView; the absent
 *  frames are the fresh composition's
 *  first-frame latency; the drop-in is a
 *  first-frames property of the re-birth.
 *  Home never re-births (its settle/landing
 *  contract outputs are no-ops).
 *
 *  C1 (the whole build): in
 *  capsuleGeometryNeedsRebuild, the
 *  settle-class vias (settle / landing /
 *  touch-end) return FALSE for the
 *  Expanded -> Mini kind change, so
 *  executeGeometry shrinks the surviving
 *  sheet window IN PLACE via
 *  syncWindowParams to the exact Mini
 *  rect. The composition that ran the
 *  squash becomes the Mini window's
 *  content: no birth, no removal, no gap.
 *  Settle ownership and the landing gate
 *  are untouched — the shrink still waits
 *  for morph + landing; only its executor
 *  changes. Same-kind settle rebuilds keep
 *  the rebuild executor; every other
 *  routing is exactly v210's.
 *
 *  These tests EXECUTE the pure routing
 *  function across its table and execute
 *  the applier journey (the V205Test
 *  sequence) to its one shrink command,
 *  asserting that command's routing. What
 *  no JVM test can execute is the
 *  presented frame stream — the vanish /
 *  drop are device-judged (§71); the log
 *  signature is checkable from DiagLog
 *  alone (no birth line via=geometry on
 *  the collapse journey).
 *
 *  v212 SUPERSESSION (capsule-v211-
 *  sidejump trace): C1's routing — the
 *  three settle-class assertions and the
 *  two journey routing assertions in this
 *  file — is SUPERSEDED. Barney's v211
 *  film falsified the in-place premise on
 *  device (vanish + longer gap + slide:
 *  the platform's presentation of the
 *  in-place full-screen -> small resize),
 *  so v212 restores the rebuild routing
 *  for this journey with the
 *  present-before-remove deferral (C2).
 *  The flipped assertions below record
 *  the restoration inline; the journey
 *  assertions that were NOT about the
 *  executor (the shrink held through the
 *  wrong settle, exactly one command,
 *  applied == Mini) are unchanged and
 *  still pinned here. V212Test pins the
 *  full post-C2 table. */
class V211Test {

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

    // ------ C1: the routing table ---------
    // v212: this section's routing values
    // are SUPERSEDED (see the file header) —
    // the assertions below state the
    // RESTORED (rebuild) routing, with the
    // C1 values recorded in the comments.

    @Test fun collapseShrinkRoutesToRebuildOnSettleClassVias() {
        // v211 C1 pinned FALSE on all three
        // (the in-place routing); v212 C2
        // restores TRUE — the rebuild, now
        // with the present-before-remove
        // deferral answering the teardown
        // fault C1 was built against.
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

    @Test fun collapseShrinkOnFlipBeatUnchanged() {
        // The refresh routing of the same
        // kind change was already in-place
        // (driver cover) and stays so.
        assertFalse(capsuleGeometryNeedsRebuild(
            key(CapsuleWindowKind.Expanded),
            key(CapsuleWindowKind.Mini),
            "refresh"))
    }

    @Test fun sameKindSettleRebuildsPreserved() {
        // NOT this journey, NOT re-routed:
        // same-kind settle-class latch steps
        // keep the rebuild executor — the
        // v207 conviction (an in-place resize
        // of a window whose content sits at
        // the window's own geometry IS
        // frame-animated into travel) stands
        // for them.
        val mini = key(CapsuleWindowKind.Mini)
        assertTrue(capsuleGeometryNeedsRebuild(
            mini, mini.copy(anchorPx = 140),
            "settle"))
        assertTrue(capsuleGeometryNeedsRebuild(
            mini, mini.copy(miniWidthDp = 120f),
            "landing"))
        val pancake = key(
            CapsuleWindowKind.Pancake)
        assertTrue(capsuleGeometryNeedsRebuild(
            pancake, pancake.copy(anchorPx = 60),
            "settle"))
        assertTrue(capsuleGeometryNeedsRebuild(
            pancake, pancake.copy(anchorPx = 60),
            "touch-end"))
    }

    @Test fun growthAndNeverRebuildsUnchanged() {
        // The carve-out is one-directional:
        // the reverse kind change on a
        // settle-class beat keeps v210's
        // routing (the applier never issues
        // it — the table is the contract).
        assertTrue(capsuleGeometryNeedsRebuild(
            key(CapsuleWindowKind.Mini),
            key(CapsuleWindowKind.Expanded),
            "settle"))
        // The reply span owns the IME target:
        // never rebuilt, in or out (the guard
        // precedes the settle-class branch).
        val mini = key(CapsuleWindowKind.Mini)
        assertFalse(capsuleGeometryNeedsRebuild(
            mini.copy(replying = true), mini,
            "settle"))
        assertFalse(capsuleGeometryNeedsRebuild(
            mini, mini.copy(replying = true),
            "settle"))
        // Hidden presents nothing: in-place,
        // as v210.
        assertFalse(capsuleGeometryNeedsRebuild(
            mini, key(CapsuleWindowKind.Hidden),
            "refresh"))
        // A birth beat never births twice.
        assertFalse(capsuleGeometryNeedsRebuild(
            key(CapsuleWindowKind.Expanded),
            mini, "raise"))
        assertFalse(capsuleGeometryNeedsRebuild(
            key(CapsuleWindowKind.Expanded),
            mini, "rebuild"))
    }

    // ------ the journey, executed ---------

    @Test fun collapseJourneyShrinkCommandRoutesToRebuild() {
        // The V205Test sequence, executed to
        // the journey's ONE shrink command:
        // the grow applies in the flip beat,
        // the shrink is held until Morph
        // settle + the landing frame, and
        // exactly one command carries it.
        // The HOLD assertions are v211's,
        // unchanged (settle ownership + the
        // landing gate were never the
        // fault). The ROUTING assertion is
        // v212's: v211 pinned this command
        // in-place (assertFalse); C2 routes
        // it to the rebuild again — a birth
        // on this journey, with the removal
        // deferred (CapsulePresentBefore
        // Remove, pinned in V212Test).
        val a = CapsuleWindowApplier()
        val first = a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh")
        assertNotNull(first)
        val grown = a.onTarget(key(
            CapsuleWindowKind.Expanded),
            "refresh")
        assertNotNull(grown)
        // Retract demanded: the shrink is
        // held (settle ownership + the
        // landing gate are untouched).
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
        // The presented-first order (the
        // V205Test either-order shape): the
        // landing frame alone applies
        // nothing; the Morph settle then
        // releases the shrink in its own
        // beat, via=settle. v211 pinned this
        // beat in-place too; v212 routes it
        // to the rebuild like the landing
        // beat — the routing assertion rides
        // the command.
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
}
