package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v214 — the PANCAKE BOUNCE fix (§73,
 *  Barney, 26 Dec 17:50: "Look at the
 *  pancake this time, we reintroduced the
 *  pancake bouncing animation bug"). The
 *  trace (audits/capsule-v213-pancake-
 *  bounce-2026-12-26.md) convicted the
 *  settle path itself: in v213 the Mini
 *  -> Pancake step routed StandingSync —
 *  an in-place updateViewLayout resize
 *  (325x194 -> 94x189) on the PRESENTING
 *  window in the squash's settle beat,
 *  the only window operation in the
 *  journey, time-aligned with all three
 *  filmed settles. The platform frame-
 *  animates a presented resize (the v207
 *  S1 KDoc's own words, and v211's film):
 *  a replayed squash/slide of the already
 *  settled sliver after the in-composition
 *  squash finished — squash, then squash
 *  again: the bounce. The drawn sliver's
 *  rect is identical before and after the
 *  resize (both derivations pin the same
 *  latched dock edge — executed below),
 *  so a correct presentation would have
 *  been invisible; the resize's
 *  PRESENTATION is the whole fault.
 *
 *  The fix removes the window operation
 *  from the settle beat: Pancake gets its
 *  OWN standing window (one window per
 *  small kind), and Mini <-> Pancake is a
 *  present-before-remove HANDOFF between
 *  the two standing windows (route
 *  SmallHandoff) — the incoming window is
 *  already at its exact rect presenting
 *  the settled state; the outgoing
 *  retires on its presented signal. No
 *  birth, no resize, no removal at the
 *  beat.
 *
 *  Executed below: the split route table
 *  (the pure capsuleWindowRoute the host
 *  consumes) over the small-kind
 *  crossings and their neighbours; a
 *  scripted standing episode threading
 *  the host's presenter bookkeeping; and
 *  THE SETTLE GEOMETRY — the commission's
 *  executing test: for both docks and the
 *  badge-width variants, the Pancake
 *  standing window's derived rect (the
 *  rect it is shown at) equals the sliver
 *  rect the Mini window presents at p=1
 *  (the content's final rect), derived
 *  through the very pure functions the
 *  host's params derivation composes
 *  (capsuleExactWindowDimsDp +
 *  capsuleExplicitXPx over one latched
 *  edge, with the host's dp->px mirror:
 *  ceil the dp, then the density
 *  multiply, truncated — TypedValue.
 *  applyDimension's arithmetic at the
 *  §73 device's density, 2.625, which
 *  reproduces the filmed numbers exactly:
 *  36dp -> 94px, 72dp -> 189px, 74dp ->
 *  194px, 124dp -> 325px). This test
 *  FAILS on the v213 design in the only
 *  way a JVM test can state it: v213 has
 *  no second standing window and no
 *  SmallHandoff route — the crossing
 *  executed a resize (V213Test's
 *  superseded rows recorded it). The
 *  host wiring (births, the handoff
 *  executor) is pinned structurally and
 *  labelled as pins — the host is a
 *  Service and does not execute in this
 *  harness (the v208–v213 precedent).
 *
 *  What no JVM test can execute is the
 *  presented frame stream — whether the
 *  handoff's overlap is truly invisible
 *  and the pancake now settles DEAD is
 *  device-judged (§74); the witness
 *  line's new applied-rect reading makes
 *  the verdict log-decidable. */
class V214Test {

    private fun key(
            kind: CapsuleWindowKind,
            sheet: Boolean =
                kind == CapsuleWindowKind.Expanded,
            miniWidthDp: Float = 92f,
            anchorPx: Int = 100,
            islandLeft: Boolean = false):
            CapsuleGeometryKey =
        CapsuleGeometryKey(kind, sheet, false,
            miniWidthDp, anchorPx, 400, 800,
            false, islandLeft)

    private fun route(
            prev: CapsuleGeometryKey?,
            next: CapsuleGeometryKey,
            alive: Boolean = true,
            presents: Boolean = false):
            CapsuleWindowRoute =
        capsuleWindowRoute(prev, next, alive,
            presents)

    // ------ the split route table -------

    @Test fun theSmallKindCrossingIsASmallHandoff() {
        val mini = key(CapsuleWindowKind.Mini)
        val pancake = key(
            CapsuleWindowKind.Pancake)
        // THE settle (Mini -> Pancake) and
        // its reverse (Pancake -> Mini),
        // while the standing set presents:
        // a handoff between the two
        // standing windows — never an
        // in-place sync (the v213 route
        // this build removes).
        assertEquals(
            CapsuleWindowRoute.SmallHandoff,
            route(mini, pancake,
                presents = true))
        assertEquals(
            CapsuleWindowRoute.SmallHandoff,
            route(pancake, mini,
                presents = true))
    }

    @Test fun sameKindStepsStayStandingSyncs() {
        val mini = key(CapsuleWindowKind.Mini)
        val pancake = key(
            CapsuleWindowKind.Pancake)
        // A step WITHIN one kind stays an
        // in-place sync on that kind's own
        // window: anchor / badge-width /
        // undo steps at Mini, a width step
        // at Pancake.
        assertEquals(
            CapsuleWindowRoute.StandingSync,
            route(mini,
                mini.copy(anchorPx = 140),
                presents = true))
        assertEquals(
            CapsuleWindowRoute.StandingSync,
            route(mini,
                mini.copy(miniWidthDp = 104f),
                presents = true))
        assertEquals(
            CapsuleWindowRoute.StandingSync,
            route(pancake,
                pancake.copy(anchorPx = 60),
                presents = true))
    }

    @Test fun theCrossingsNeighboursAreUnchanged() {
        val mini = key(CapsuleWindowKind.Mini)
        val pancake = key(
            CapsuleWindowKind.Pancake)
        val expanded = key(
            CapsuleWindowKind.Expanded)
        val hidden = key(
            CapsuleWindowKind.Hidden)
        // Landings still land on the
        // command kind's standing window.
        assertEquals(
            CapsuleWindowRoute.LandingHandoff,
            route(expanded, mini))
        assertEquals(
            CapsuleWindowRoute.LandingHandoff,
            route(expanded, pancake))
        // Expansions still hand back to the
        // sheet from EITHER small kind.
        assertEquals(
            CapsuleWindowRoute.ExpansionHandoff,
            route(mini, expanded,
                presents = true))
        assertEquals(
            CapsuleWindowRoute.ExpansionHandoff,
            route(pancake, expanded,
                presents = true))
        // Retire and show pick the kind's
        // own window, as before.
        assertEquals(
            CapsuleWindowRoute.RetireStanding,
            route(pancake, hidden,
                presents = true))
        assertEquals(
            CapsuleWindowRoute.RetireStanding,
            route(mini, hidden,
                presents = true))
        assertEquals(
            CapsuleWindowRoute.ShowStanding,
            route(hidden, pancake))
        assertEquals(
            CapsuleWindowRoute.ShowStanding,
            route(hidden, mini))
    }

    @Test fun noStandingSetNoSmallHandoff() {
        val mini = key(CapsuleWindowKind.Mini)
        val pancake = key(
            CapsuleWindowKind.Pancake)
        // The standing set not alive (a
        // birth failed): the crossing is
        // the pre-v213 SheetPath — the
        // fallback discipline survives the
        // split intact.
        assertEquals(
            CapsuleWindowRoute.SheetPath,
            route(mini, pancake,
                alive = false, presents = false))
        // The sheet window presenting the
        // small kinds (a fallback span):
        // its SheetPath too — no mid-span
        // swap, exactly as v213 held.
        assertEquals(
            CapsuleWindowRoute.SheetPath,
            route(mini, pancake,
                presents = false))
        assertEquals(
            CapsuleWindowRoute.SheetPath,
            route(pancake, mini,
                presents = false))
    }

    @Test fun aStandingEpisodeAcrossBothWindows() {
        // One episode threading the host's
        // presenter bookkeeping (the same
        // flips completeHandoff / show /
        // retire make; a SmallHandoff
        // leaves the standing set
        // presenting — the bookkeeping the
        // single-assignment fix in
        // completeHandoff now computes).
        var presents = false
        fun step(prev: CapsuleGeometryKey?,
                next: CapsuleGeometryKey):
                CapsuleWindowRoute {
            val r = route(prev, next,
                alive = true, presents = presents)
            when (r) {
                CapsuleWindowRoute.LandingHandoff,
                CapsuleWindowRoute.ShowStanding ->
                    presents = true
                CapsuleWindowRoute.ExpansionHandoff,
                CapsuleWindowRoute.RetireStanding ->
                    presents = false
                else -> { }
            }
            return r
        }
        val hidden = key(
            CapsuleWindowKind.Hidden)
        val mini = key(CapsuleWindowKind.Mini)
        val pancake = key(
            CapsuleWindowKind.Pancake)
        val expanded = key(
            CapsuleWindowKind.Expanded)
        val seen = mutableListOf<
            CapsuleWindowRoute>()
        seen += step(hidden, pancake)  // dwell-first pop-up
        seen += step(pancake, mini)    // summon
        seen += step(mini, pancake)    // THE SETTLE
        seen += step(pancake, expanded) // tap on the sliver
        seen += step(expanded, pancake) // dwell collapse
        seen += step(pancake, hidden)  // dismissed
        assertEquals(listOf(
            CapsuleWindowRoute.ShowStanding,
            CapsuleWindowRoute.SmallHandoff,
            CapsuleWindowRoute.SmallHandoff,
            CapsuleWindowRoute.ExpansionHandoff,
            CapsuleWindowRoute.LandingHandoff,
            CapsuleWindowRoute.RetireStanding),
            seen)
        assertFalse(presents)
    }

    // ------ the settle geometry ---------
    // The commission's executing test: the
    // rect the incoming standing window is
    // SHOWN at vs the rect the outgoing
    // window's content finally presents,
    // over synthetic cases — both docks,
    // the badge-width variants. Derived
    // exactly as the host derives both
    // windows' params (exactRectParams'
    // composition of the pure functions),
    // so what is executed is the settle
    // journey's geometry itself.

    // The §73 device's density: reproduces
    // its filmed window numbers exactly
    // (36dp -> 94, 72dp -> 189, 74dp ->
    // 194, 124dp -> 325).
    private val density = 2.625f

    /** The host's dp->px mirror:
     *  exactRectParams ceils the dp dims,
     *  then dp() applies the density
     *  (TypedValue.applyDimension,
     *  truncated to Int). */
    private fun px(dpVal: Float): Int =
        (kotlin.math.ceil(dpVal).toInt() *
            density).toInt()

    /** One window's derived rect (x, w)
     *  for [kind] at [miniWidthDp] on the
     *  surface the §73 log shows, pinned
     *  to [edgePx] — the derivation
     *  standingWindowParams composes. */
    private fun windowRect(
            kind: CapsuleWindowKind,
            miniWidthDp: Float,
            edgePx: Int,
            islandLeft: Boolean):
            Pair<Int, Int> {
        val (wDp, _, _) =
            capsuleExactWindowDimsDp(
                kind = kind,
                anchorTopDp =
                    CAPSULE_OVERLAY_TOP_SLACK_DP,
                miniWidthDp = miniWidthDp,
                expandedWidthDp = 325f,
                expandedCardHeightDp = 400f,
                expandedMaxCardHeightDp = 400f,
                undoWidthDp = 0f,
                undoHeightDp = 0f,
                surfaceWidthDp = 475f,
                surfaceHeightDp = 1000f)
        val w = px(wDp)
        return capsuleExplicitXPx(edgePx, w,
            islandLeft) to w
    }

    @Test fun thePancakeWindowRectIsTheSettledSliverRect() {
        // The badge-width variants from the
        // §73 log's plan widths.
        for (miniW in listOf(101.62f, 113.12f,
                123.68f)) {
            // RIGHT dock (the filmed one):
            // the latched edge is the §73
            // witness's own — both filmed
            // windows' right edges read 1248.
            val edgeR = 1248
            val (miniXR, miniWR) = windowRect(
                CapsuleWindowKind.Mini, miniW,
                edgeR, islandLeft = false)
            val (panXR, panWR) = windowRect(
                CapsuleWindowKind.Pancake,
                miniW, edgeR, islandLeft = false)
            // Both windows pin the SAME edge.
            assertEquals(
                "mini width $miniW right edge",
                edgeR, miniXR + miniWR)
            assertEquals(
                "pancake right edge at mini " +
                    "width $miniW",
                edgeR, panXR + panWR)
            // The sliver the Mini window
            // presents at p=1 sits against
            // the dock edge inside it — its
            // rect IS the pancake window's
            // rect: the handoff shows an
            // identical frame over the
            // settled one.
            val sliverXR = miniXR + miniWR -
                panWR
            assertEquals(
                "sliver rect at mini width " +
                    "$miniW (right dock)",
                panXR, sliverXR)
            // The filmed numbers at the
            // widest plan: 325 @ 923 and
            // 94 @ 1154.
            if (miniW == 123.68f) {
                assertEquals(325, miniWR)
                assertEquals(923, miniXR)
                assertEquals(94, panWR)
                assertEquals(1154, panXR)
            }
            // LEFT dock: the edge is the
            // windows' left; the sliver sits
            // at the window's left edge.
            val edgeL = 36
            val (miniXL, miniWL) = windowRect(
                CapsuleWindowKind.Mini, miniW,
                edgeL, islandLeft = true)
            val (panXL, panWL) = windowRect(
                CapsuleWindowKind.Pancake,
                miniW, edgeL, islandLeft = true)
            assertEquals(edgeL, miniXL)
            assertEquals(edgeL, panXL)
            assertEquals(
                "sliver rect at mini width " +
                    "$miniW (left dock)",
                panXL to panWL,
                miniXL to panWL)
            assertEquals(miniWL, miniWR)
            assertEquals(panWL, panWR)
        }
    }

    @Test fun theSettleHeightsComeFromTheSameDerivation() {
        // The heights the §73 witness
        // filmed — Mini 194, Pancake 189 —
        // fall out of the same dims
        // derivation both windows use (the
        // handoff changes no height: the
        // two windows' heights differ, and
        // each window keeps its own at
        // every beat of its span).
        fun heightPx(kind: CapsuleWindowKind):
                Int {
            val (_, hDp, _) =
                capsuleExactWindowDimsDp(
                    kind = kind,
                    anchorTopDp =
                        CAPSULE_OVERLAY_TOP_SLACK_DP,
                    miniWidthDp = 123.68f,
                    expandedWidthDp = 325f,
                    expandedCardHeightDp = 400f,
                    expandedMaxCardHeightDp =
                        400f,
                    undoWidthDp = 0f,
                    undoHeightDp = 0f,
                    surfaceWidthDp = 475f,
                    surfaceHeightDp = 1000f)
            return px(hDp)
        }
        assertEquals(194, heightPx(
            CapsuleWindowKind.Mini))
        assertEquals(189, heightPx(
            CapsuleWindowKind.Pancake))
    }

    // ------ host wiring pins ------------
    // PIN (structural, labelled as such):
    // the two-standing-window host glue
    // lives in the Service and cannot
    // execute on the JVM. The DECISIONS
    // execute above (route, geometry);
    // what is pinned here is that the host
    // actually routes the crossing through
    // the handoff, births the second
    // standing window with the set, and
    // removes nothing at the settle beat.

    private fun overlaySource(): String {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        return java.io.File(dir,
            "IslandOverlay.kt").readText()
    }

    private fun segment(
            src: String, from: String,
            to: String): String {
        val start = src.indexOf(from)
        assertTrue("missing: $from", start >= 0)
        val end = src.indexOf(to, start + 10)
        assertTrue("missing: $to", end > start)
        return src.substring(start, end)
    }

    @Test fun pinTheCrossingExecutesAsAHandoffAndRemovesNothing() {
        val src = overlaySource()
        // executeGeometry routes the
        // crossing to the small handoff...
        val exec = segment(src,
            "fun executeGeometry",
            "fun executeLandingHandoff")
        assertTrue(exec.contains(
            ".SmallHandoff"))
        assertTrue(exec.contains(
            "executeSmallHandoff("))
        // ...whose executor arms the shared
        // core, carries the frame-beat
        // fallback, and — the beat this
        // build exists to keep clean —
        // removes and disposes NOTHING.
        val small = segment(src,
            "fun executeSmallHandoff",
            "fun executeExpansionHandoff")
        assertTrue(small.contains(
            "presentBeforeRemove.arm()"))
        assertTrue(small.contains("framebeat"))
        assertTrue(small.contains(
            "standingWindowFor("))
        assertFalse(small.contains("removeView"))
        assertFalse(small.contains(
            "disposeComposition"))
    }

    @Test fun pinThePancakeWindowIsBornWithTheSet() {
        val src = overlaySource()
        val onCreate = segment(src,
            "override fun onCreate",
            "override fun onConfigurationChanged")
        assertTrue(onCreate.contains(
            "buildPancakeWindow()"))
        val rebuild = segment(src,
            "fun rebuildWindows",
            "private fun buildWindow")
        assertTrue(rebuild.contains(
            "buildPancakeWindow()"))
        val onDestroy = segment(src,
            "override fun onDestroy",
            "private fun startAsForeground")
        assertTrue(onDestroy.contains(
            "pancakeRoot"))
        // The geometry path never births
        // it either.
        val exec = segment(src,
            "fun executeGeometry",
            "fun executeLandingHandoff")
        assertFalse(exec.contains(
            "buildPancakeWindow"))
    }
}
