package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v213 — the standing-window executor for
 *  the overlay capsule collapse (Barney's
 *  choice at HQ, 26 Dec 15:40, after §72
 *  FAILED on v212: "Still jump like
 *  v210"). The three executors before this
 *  one share a single act: something is
 *  CREATED or RESIZED at the landing beat
 *  (v210 rebuild: vanish + drop-in; v211
 *  in-place: vanish + longer gap + slide —
 *  the worst film; v212 C2 present-before-
 *  remove: the jump persists). v213
 *  removes creation and resizing from the
 *  landing beat entirely: a STANDING
 *  window, born once at overlay start and
 *  kept alive and composed, already
 *  presents the minimised branch at the
 *  Mini rect; the landing is a HANDOFF —
 *  the standing window is positioned
 *  (while hidden) and shown, and only
 *  then does the sheet window retire
 *  (hide — it stays alive for the next
 *  expansion, whose composition path is
 *  untouched).
 *
 *  Executed below: the presenter table;
 *  the journey ROUTE table (the pure
 *  capsuleWindowRoute the host consumes)
 *  over every journey shape, including
 *  the fallback shapes (no standing
 *  window / the sheet window presenting
 *  the small kinds — every one routes to
 *  the pre-v213 SheetPath, so v212's
 *  behaviour survives journey for
 *  journey); two scripted EPISODES
 *  threading the route with the host's
 *  presenter bookkeeping; the applier
 *  journeys with the route asserted ON
 *  their commands; the standing window's
 *  placement derivation over synthetic
 *  sheet rects (its Mini rect coincides
 *  with the sheet's landed pill rect);
 *  and the shared present-before-remove
 *  core serving both of its consumers in
 *  sequence (its own exactly-once
 *  execution lives in V212Test and is
 *  not duplicated). The host wiring
 *  (window births, visibility, view
 *  identity) is pinned structurally and
 *  labelled as pins — the host is a
 *  Service and neither executes in this
 *  harness (the v208–v212 precedent).
 *
 *  What no JVM test can execute is the
 *  presented frame stream — whether the
 *  handoff's overlap is truly invisible
 *  is device-judged (§73); the witness
 *  line makes the verdict log-decidable. */
class V213Test {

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

    private fun route(
            prev: CapsuleGeometryKey?,
            next: CapsuleGeometryKey,
            alive: Boolean = true,
            presents: Boolean = false):
            CapsuleWindowRoute =
        capsuleWindowRoute(prev, next, alive,
            presents)

    // ------ the presenter table ---------

    @Test fun presenterTableIsTheDesign() {
        assertEquals(
            CapsuleWindowPresenter.Sheet,
            capsuleWindowPresenterFor(
                CapsuleWindowKind.Expanded))
        // v214 SUPERSESSION (recorded here,
        // per precedent): the single
        // Standing presenter split into one
        // presenter per small kind when
        // Pancake got its own standing
        // window — Mini -> StandingMini,
        // Pancake -> StandingPancake.
        assertEquals(
            CapsuleWindowPresenter.StandingMini,
            capsuleWindowPresenterFor(
                CapsuleWindowKind.Mini))
        assertEquals(
            CapsuleWindowPresenter
                .StandingPancake,
            capsuleWindowPresenterFor(
                CapsuleWindowKind.Pancake))
        assertEquals(
            CapsuleWindowPresenter.None,
            capsuleWindowPresenterFor(
                CapsuleWindowKind.Hidden))
    }

    // ------ the route table -------------

    @Test fun collapseRoutesToTheLandingHandoff() {
        // THE journey: the sheet window
        // presents Expanded, the standing
        // window (alive) takes Mini — and
        // the same shape onto Pancake (the
        // dwell-exired collapse derives it
        // directly).
        val expanded = key(
            CapsuleWindowKind.Expanded)
        assertEquals(
            CapsuleWindowRoute.LandingHandoff,
            route(expanded,
                key(CapsuleWindowKind.Mini)))
        assertEquals(
            CapsuleWindowRoute.LandingHandoff,
            route(expanded,
                key(CapsuleWindowKind.Pancake)))
        // No standing window: the journey
        // is the pre-v213 SheetPath — v212's
        // C2 runs it, verbatim.
        assertEquals(
            CapsuleWindowRoute.SheetPath,
            route(expanded,
                key(CapsuleWindowKind.Mini),
                alive = false))
    }

    @Test fun expansionRoutesToTheExpansionHandoffOnlyFromTheStandingWindow() {
        // The standing window presents the
        // small kind: the growth is the
        // reverse handoff.
        val mini = key(CapsuleWindowKind.Mini)
        val pancake = key(
            CapsuleWindowKind.Pancake)
        val expanded = key(
            CapsuleWindowKind.Expanded)
        assertEquals(
            CapsuleWindowRoute.ExpansionHandoff,
            route(mini, expanded,
                presents = true))
        assertEquals(
            CapsuleWindowRoute.ExpansionHandoff,
            route(pancake, expanded,
                presents = true))
        // The SHEET window presents Mini
        // (a fallback span): the growth is
        // the pre-v213 in-place growth on
        // it — the expansion as v212 ran
        // it, untouched.
        assertEquals(
            CapsuleWindowRoute.SheetPath,
            route(mini, expanded,
                presents = false))
    }

    @Test fun smallKindJourneysStayInsideTheStandingWindow() {
        val mini = key(CapsuleWindowKind.Mini)
        val pancake = key(
            CapsuleWindowKind.Pancake)
        // v214 SUPERSESSION (recorded here,
        // per precedent): Mini <-> Pancake
        // no longer stays inside ONE window
        // — §73 convicted the in-place
        // resize that executed it, and the
        // crossing is now the SmallHandoff
        // between the two standing windows
        // (V214Test executes the split
        // table). The at-rest steps at a
        // kind (anchor, badge width, undo
        // span) still stay inside that
        // kind's own window: StandingSync.
        assertEquals(
            CapsuleWindowRoute.SmallHandoff,
            route(mini, pancake,
                presents = true))
        assertEquals(
            CapsuleWindowRoute.SmallHandoff,
            route(pancake, mini,
                presents = true))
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
            route(mini,
                mini.copy(undoActive = true),
                presents = true))
        // The same journeys while the SHEET
        // window presents the small kinds
        // (a fallback span) are its
        // SheetPath — v212's routing
        // (capsuleGeometryNeedsRebuild)
        // decides inside it, untouched.
        assertEquals(
            CapsuleWindowRoute.SheetPath,
            route(mini, pancake,
                presents = false))
        assertEquals(
            CapsuleWindowRoute.SheetPath,
            route(mini,
                mini.copy(anchorPx = 140),
                presents = false))
    }

    @Test fun hiddenJourneysShowAndRetireTheRightWindow() {
        val hidden = key(
            CapsuleWindowKind.Hidden)
        val mini = key(CapsuleWindowKind.Mini)
        val pancake = key(
            CapsuleWindowKind.Pancake)
        val expanded = key(
            CapsuleWindowKind.Expanded)
        // In: the standing window takes a
        // small kind from nothing (and from
        // no previous latch at all).
        assertEquals(
            CapsuleWindowRoute.ShowStanding,
            route(hidden, mini))
        assertEquals(
            CapsuleWindowRoute.ShowStanding,
            route(hidden, pancake))
        assertEquals(
            CapsuleWindowRoute.ShowStanding,
            route(null, mini))
        // In, without a standing window:
        // the sheet window's path, as ever.
        assertEquals(
            CapsuleWindowRoute.SheetPath,
            route(hidden, mini, alive = false))
        assertEquals(
            CapsuleWindowRoute.SheetPath,
            route(null, mini, alive = false))
        // In to Expanded: the sheet
        // window's, whatever stands.
        assertEquals(
            CapsuleWindowRoute.SheetPath,
            route(hidden, expanded))
        // Out: the standing window retires
        // from its own kinds...
        assertEquals(
            CapsuleWindowRoute.RetireStanding,
            route(mini, hidden, presents = true))
        assertEquals(
            CapsuleWindowRoute.RetireStanding,
            route(pancake, hidden,
                presents = true))
        // ...the sheet window's retirements
        // (from Expanded, or from a fallback
        // small kind) keep its path — the
        // in-place Hidden sync whose content
        // gate closes in the same beat.
        assertEquals(
            CapsuleWindowRoute.SheetPath,
            route(expanded, hidden))
        assertEquals(
            CapsuleWindowRoute.SheetPath,
            route(mini, hidden,
                presents = false))
        // Sheet-internal journeys (sheet
        // span flips, the reply span) are
        // the sheet window's path.
        assertEquals(
            CapsuleWindowRoute.SheetPath,
            route(expanded,
                expanded.copy(sheet = false,
                    replying = true)))
        assertEquals(
            CapsuleWindowRoute.SheetPath,
            route(hidden,
                hidden.copy(anchorPx = 60)))
    }

    // ------ scripted episodes -----------

    @Test fun aFullStandingEpisodeRoutesAsDesigned() {
        // One episode of capsule life with
        // the standing window alive,
        // threading the host's presenter
        // bookkeeping (standingPresents
        // flips at handoff completions and
        // shows/retires — the simulation
        // applies the same flips the host's
        // completeHandoff / show / retire
        // beats make).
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
        seen += step(null, mini)          // pop-up
        seen += step(mini, pancake)       // dwell
        seen += step(pancake, mini)       // summon
        seen += step(mini, expanded)      // tap: expand
        seen += step(expanded, mini)      // THE LANDING
        seen += step(mini,
            mini.copy(anchorPx = 132))    // anchor step at rest
        seen += step(mini, hidden)        // events empty
        seen += step(hidden, mini)        // next pop-up
        // v214 SUPERSESSION: the dwell and
        // the summon (Mini <-> Pancake) are
        // SmallHandoffs now, not
        // StandingSyncs (see the note in
        // smallKindJourneysStayInsideThe-
        // StandingWindow). The episode's
        // bookkeeping is unchanged: a
        // SmallHandoff leaves the standing
        // set presenting.
        assertEquals(listOf(
            CapsuleWindowRoute.ShowStanding,
            CapsuleWindowRoute.SmallHandoff,
            CapsuleWindowRoute.SmallHandoff,
            CapsuleWindowRoute.ExpansionHandoff,
            CapsuleWindowRoute.LandingHandoff,
            CapsuleWindowRoute.StandingSync,
            CapsuleWindowRoute.RetireStanding,
            CapsuleWindowRoute.ShowStanding),
            seen)
        assertTrue(presents)
    }

    @Test fun aFallbackEpisodeIsSheetPathThroughout() {
        // No standing window was ever born:
        // EVERY journey is the pre-v213
        // path — the build behaves as v212
        // on a device where the standing
        // birth failed.
        val mini = key(CapsuleWindowKind.Mini)
        val pancake = key(
            CapsuleWindowKind.Pancake)
        val expanded = key(
            CapsuleWindowKind.Expanded)
        val hidden = key(
            CapsuleWindowKind.Hidden)
        val journeys = listOf(
            null to mini, mini to pancake,
            pancake to mini, mini to expanded,
            expanded to mini, mini to hidden,
            hidden to mini)
        for ((prev, next) in journeys)
            assertEquals(
                "fallback journey $prev -> $next",
                CapsuleWindowRoute.SheetPath,
                route(prev, next, alive = false,
                    presents = false))
    }

    // ------ the applier journeys --------

    @Test fun collapseCommandRoutesToTheLandingHandoff() {
        // The V205Test/V212Test collapse
        // sequence, executed to the ONE
        // shrink command; the route is
        // asserted ON that command.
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
        assertEquals(
            CapsuleWindowRoute.LandingHandoff,
            capsuleWindowRoute(grown!!.key,
                cmd.key, standingAlive = true,
                standingPresents = false))
        // And the same command on a device
        // with no standing window falls
        // back to the SheetPath (C2).
        assertEquals(
            CapsuleWindowRoute.SheetPath,
            capsuleWindowRoute(grown.key,
                cmd.key, standingAlive = false,
                standingPresents = false))
    }

    @Test fun expansionCommandRoutesToTheExpansionHandoff() {
        // The growth applies in the flip
        // beat (the applier's rule); from a
        // standing-presented Mini the route
        // on that command is the reverse
        // handoff.
        val a = CapsuleWindowApplier()
        val miniCmd = a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh")
        assertNotNull(miniCmd)
        val cmd = a.onTarget(key(
            CapsuleWindowKind.Expanded),
            "refresh")
        assertNotNull(cmd)
        assertEquals("refresh", cmd!!.via)
        assertEquals(
            CapsuleWindowRoute.ExpansionHandoff,
            capsuleWindowRoute(miniCmd!!.key,
                cmd.key, standingAlive = true,
                standingPresents = true))
        assertEquals(CapsuleWindowKind.Expanded,
            a.applied)
    }

    // ------ the placement derivation ----

    @Test fun standingPlacementCoincidesWithTheSheetsLandedEdge() {
        // The standing window's placement
        // derivation, executed as the host
        // composes it (exactRectParams'
        // pinned-edge branch over the
        // measured edge): for the sheet's
        // measured on-screen dock edge, the
        // standing Mini's explicit X puts
        // its dock edge EXACTLY on the
        // sheet's edge at every Mini width —
        // the coincidence the handoff's
        // invisible overlap is built on.
        // (The derivation's own execution
        // is V212Test's (a) case; this is
        // the standing window's property
        // stated over it.)
        val sheetEdge =
            capsuleLatchedDockEdgePx(
                locationXPx = 0, widthPx = 1080,
                islandLeft = false)
        assertEquals(1080, sheetEdge)
        for (miniW in listOf(200, 282, 325,
                400, 720)) {
            val x = capsuleExplicitXPx(
                sheetEdge, miniW, false)
            assertEquals(
                "standing width $miniW must " +
                    "share the sheet's edge",
                sheetEdge, x + miniW)
        }
        val leftEdge =
            capsuleLatchedDockEdgePx(
                locationXPx = 36, widthPx = 1044,
                islandLeft = true)
        for (miniW in listOf(282, 325, 400))
            assertEquals(leftEdge,
                capsuleExplicitXPx(
                    leftEdge, miniW, true))
    }

    // ------ the shared core -------------

    @Test fun theSharedCoreServesBothConsumersInSequence() {
        // CapsulePresentBeforeRemove is
        // REUSED by the handoff (v213) from
        // C2 (v212) — one core, one arm at a
        // time. A C2-shaped cycle followed
        // by a handoff-shaped cycle on the
        // SAME core: each issues exactly
        // once, and neither consumer's
        // completion leaks into the other's
        // cycle. (The core's own table —
        // no-arm, signal-first, flush-first,
        // re-arm — is executed in V212Test.)
        val core = CapsulePresentBeforeRemove()
        // C2's cycle: armed at a birth, the
        // presented signal issues.
        core.arm()
        assertTrue(core.onPresented())
        assertFalse(core.flush())
        // The handoff's cycle: armed at a
        // show, a superseding beat flushes.
        core.arm()
        assertTrue(core.flush())
        assertFalse(core.onPresented())
        assertFalse(core.isArmed)
    }

    // ------ host wiring pins ------------
    // PIN (structural, labelled as such):
    // the two-window host glue — births,
    // visibility ownership, the no-op
    // landing frame — lives in the Service
    // and cannot execute on the JVM. The
    // DECISIONS execute above (route,
    // presenter, core); what is pinned
    // here is that the host actually
    // routes through them, and that the
    // v212 fallback survives intact
    // beneath the route.

    private fun overlaySource(): String =
        java.io.File(
            "app/src/main/java/com/walhsys/" +
                "foldduo/IslandOverlay.kt")
            .readText()

    private fun segment(
            src: String, from: String,
            to: String): String {
        val start = src.indexOf(from)
        assertTrue("missing: $from", start >= 0)
        val end = src.indexOf(to, start + 10)
        assertTrue("missing: $to", end > start)
        return src.substring(start, end)
    }

    @Test fun pinStandingWindowBornWithTheSetAndNeverAtGeometry() {
        val src = overlaySource()
        // Born in onCreate with the set...
        val onCreate = segment(src,
            "override fun onCreate",
            "override fun onConfigurationChanged")
        assertTrue(onCreate.contains(
            "buildMiniWindow()"))
        // ...rebuilt with the set...
        val rebuild = segment(src,
            "fun rebuildWindows",
            "private fun buildWindow")
        assertTrue(rebuild.contains(
            "buildMiniWindow()"))
        // ...and torn down with the set.
        val onDestroy = segment(src,
            "override fun onDestroy",
            "private fun startAsForeground")
        assertTrue(onDestroy.contains(
            "miniRoot"))
        assertTrue(onDestroy.contains(
            "flushPendingRetirements()"))
        // The geometry path never births
        // it: executeGeometry routes, it
        // does not build.
        val exec = segment(src,
            "fun executeGeometry",
            "fun executeLandingHandoff")
        assertFalse(exec.contains(
            "buildMiniWindow"))
        assertTrue(exec.contains(
            "capsuleWindowRoute("))
    }

    @Test fun pinHandoffArmsTheSharedCoreAndRemovesNothing() {
        val src = overlaySource()
        val landing = segment(src,
            "fun executeLandingHandoff",
            "fun executeExpansionHandoff")
        // The standing window is shown and
        // the retirement armed on the
        // shared core...
        assertTrue(landing.contains(
            "View.VISIBLE"))
        assertTrue(landing.contains(
            "presentBeforeRemove.arm()"))
        assertTrue(landing.contains(
            "handoffRetireView = root"))
        // ...and NOTHING is removed or
        // disposed in the landing beat —
        // the beat this whole build exists
        // to keep free of both.
        assertFalse(landing.contains(
            "removeView"))
        assertFalse(landing.contains(
            "disposeComposition"))
        // The expansion's fallback: two
        // frame beats complete it if the
        // branch witness has not.
        val expansion = segment(src,
            "fun executeExpansionHandoff",
            "fun syncStandingWindow")
        assertTrue(expansion.contains(
            "postOnAnimation"))
        assertTrue(expansion.contains(
            "framebeat"))
        assertTrue(expansion.contains(
            "presentBeforeRemove.arm()"))
    }

    @Test fun pinStandingSurfaceNeverFeedsTheLandingGateAndC2Survives() {
        val src = overlaySource()
        // The standing surface's landing
        // frame is a no-op (its branch is
        // laid out permanently; the gate
        // belongs to the sheet's surface).
        val birth = segment(src,
            "fun buildMiniWindow",
            "fun buildProxyWindow")
        assertTrue(birth.contains(
            "onLandingFrame = { }"))
        // The v212 fallback is intact
        // beneath the route: the rebuild
        // executor still arms the core for
        // its deferral, and executeGeometry
        // still consults the v207 routing
        // on the SheetPath.
        val rebuild = segment(src,
            "fun rebuildWindowForGeometry",
            "private fun refresh")
        assertTrue(rebuild.contains(
            "presentBeforeRemove.arm()"))
        assertTrue(rebuild.contains(
            "deferRemovalUntilPresented"))
        val exec = segment(src,
            "fun executeGeometry",
            "fun executeLandingHandoff")
        assertTrue(exec.contains(
            "capsuleGeometryNeedsRebuild("))
        assertTrue(exec.contains(
            "CapsuleWindowRoute.SheetPath"))
    }
}
