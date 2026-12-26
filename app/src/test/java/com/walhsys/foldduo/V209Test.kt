package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v209 — the capsule width fix
 *  (capsule-expand-jump trace, 2026-12-26).
 *  Barney on v208 (26 Dec 06:52, §63): the
 *  slide is gone, "still has that jump". The
 *  trace convicted the minimised width: miniW
 *  was derived independently at multiple call
 *  sites from live state, the morph measured
 *  its start size from the composition's OWN
 *  re-derivation, and the value was unstable
 *  at the source — a shown app's notification
 *  count crossing 1<->2 toggles its badge in
 *  the width maths, worth exactly 10.56dp at
 *  fontScale 1.08 (the log's 113.12 <-> 123.68).
 *  S1: one derivation, one owner — the host
 *  derives CapsuleMiniPlan once per beat and
 *  publishes it; the latch, the params and
 *  the composition's mini branch all consume
 *  the published object. S2: miniW joins the
 *  stability class, and a miniW-only change
 *  at a kind whose window never reads the
 *  width (Pancake / Expanded / Hidden) is
 *  absorbed into the latch with no window
 *  operation. S3: the derivation witness +
 *  the branch rail witness. S4: these tests.
 *
 *  TEST SHAPE, honestly: the plan core, the
 *  diff predicates and the applier EXECUTE
 *  below — they are pure. The host is a
 *  Service and the branch a composable; the
 *  harness cannot instantiate either (the
 *  v208 probe precedent: the stub android.jar
 *  throws from framework constructors), so
 *  the host/branch WIRING carries structural
 *  pins LABELLED AS PINS at the bottom of
 *  this file, never dressed up as behaviour
 *  tests. The wiring's executing test is the
 *  device pass (§65). Home is untouched by
 *  every section. */
class V209Test {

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

    // ---------- S1/S4: the badge fixtures ---

    /** The trace §2.2 decomposition, as
     *  fixtures: two shown apps, three apps
     *  total (a "+1" overflow), no call/media,
     *  fontScale 1.08. State A (no badge):
     *  bubble 101.12, container 113.12 — the
     *  log's "Mini 299" (ceil(113.12)dp at
     *  density 2.625). State B (one shown app
     *  at count 2): +10.56 of badge, container
     *  123.68 — the log's "Mini 325". The plan
     *  over each snapshot must reproduce both
     *  numbers to the digit. */
    @Test fun badgeArithmeticFixtures() {
        val a = capsuleMiniPlanFor(
            shownCount = 2, totalCount = 3,
            hasCall = false, hasMedia = false,
            badgeCounts = listOf(1, 1),
            timerText = null, fontScale = 1.08f,
            screenWidthDp = 0)
        assertEquals(113.12f,
            a.layout.containerWidthDp, 0.01f)
        assertEquals(101.12f, a.bubbleWidthDp,
            0.01f)
        assertTrue(a.layout.showOverflow)
        assertTrue(a.layout.showBadges)
        val b = capsuleMiniPlanFor(
            shownCount = 2, totalCount = 3,
            hasCall = false, hasMedia = false,
            badgeCounts = listOf(2, 1),
            timerText = null, fontScale = 1.08f,
            screenWidthDp = 0)
        assertEquals(123.68f,
            b.layout.containerWidthDp, 0.01f)
        assertEquals(111.68f, b.bubbleWidthDp,
            0.01f)
        // The whole delta is the one badge.
        assertEquals(10.56f,
            b.layout.containerWidthDp -
                a.layout.containerWidthDp, 0.01f)
    }

    /** S4 single-derivation agreement: the
     *  plan is a pure function of ONE input
     *  snapshot — two derivations over the
     *  same snapshot return the same plan
     *  (the old world's failure was two LIVE
     *  readings disagreeing, which a snapshot
     *  function cannot do), the latch
     *  projection and the branch projection
     *  are fields of the SAME returned object,
     *  and the plan wraps the settled maths
     *  rather than forking it: its layout is
     *  miniCapsuleLayout over the snapshot,
     *  its bubble width miniBubbleWidthDp
     *  judged with the layout's own drop
     *  decisions. A badge flip between
     *  snapshots moves the plan whole. */
    @Test fun singleDerivationAgreement() {
        val inputs = { badges: List<Int> ->
            capsuleMiniPlanFor(
                shownCount = 2, totalCount = 3,
                hasCall = false, hasMedia = false,
                badgeCounts = badges,
                timerText = null,
                fontScale = 1.08f,
                screenWidthDp = 0) }
        val p1 = inputs(listOf(1, 1))
        val p2 = inputs(listOf(1, 1))
        assertEquals(p1, p2)
        // Both consumers project from the one
        // object: the latch reads
        // layout.containerWidthDp, the branch
        // reads layout + bubbleWidthDp — the
        // same instance's fields.
        val latchWidth =
            p1.layout.containerWidthDp
        val branchLayout = p1.layout
        assertEquals(latchWidth,
            branchLayout.containerWidthDp, 0f)
        assertEquals(
            miniCapsuleLayout(2, 3, false, false,
                listOf(1, 1), null, 1.08f, 0),
            p1.layout)
        assertEquals(
            miniBubbleWidthDp(2, 3, false, false,
                listOf(1, 1), null, 1.08f,
                showOverflow = p1.layout.showOverflow,
                showBadges = p1.layout.showBadges),
            p1.bubbleWidthDp, 0f)
        // The inputs ride the plan (the S3
        // witness's raw material).
        assertEquals(listOf(1, 1), p1.badgeCounts)
        assertEquals(2, p1.shownCount)
        assertEquals(3, p1.totalCount)
        assertEquals(1.08f, p1.fontScale, 0f)
        // A badge flip between snapshots moves
        // the plan whole — latch and branch
        // projections move together, by the
        // badge term, never apart.
        val flipped = inputs(listOf(2, 1))
        assertEquals(10.56f,
            flipped.layout.containerWidthDp -
                p1.layout.containerWidthDp, 0.01f)
        assertEquals(10.56f,
            flipped.bubbleWidthDp -
                p1.bubbleWidthDp, 0.01f)
    }

    // ---------- S2: the predicates ----------

    @Test fun miniWidthOnlyDiffShape() {
        val mini = key(CapsuleWindowKind.Mini)
        assertTrue(capsuleMiniWidthOnlyDiff(
            mini, mini.copy(miniWidthDp = 120f)))
        assertFalse(capsuleMiniWidthOnlyDiff(
            mini, mini))
        // Anything else moving takes it out of
        // the class: kind, sheet, reply, any
        // scalar, undo, side.
        assertFalse(capsuleMiniWidthOnlyDiff(
            mini, key(CapsuleWindowKind.Pancake,
                miniWidthDp = 120f)))
        assertFalse(capsuleMiniWidthOnlyDiff(
            mini, mini.copy(miniWidthDp = 120f,
                sheet = true)))
        assertFalse(capsuleMiniWidthOnlyDiff(
            mini, mini.copy(miniWidthDp = 120f,
                replying = true)))
        assertFalse(capsuleMiniWidthOnlyDiff(
            mini, mini.copy(miniWidthDp = 120f,
                anchorPx = 140)))
        assertFalse(capsuleMiniWidthOnlyDiff(
            mini, mini.copy(miniWidthDp = 120f,
                surfaceWDp = 800)))
        assertFalse(capsuleMiniWidthOnlyDiff(
            mini, mini.copy(miniWidthDp = 120f,
                undoActive = true)))
        assertFalse(capsuleMiniWidthOnlyDiff(
            mini, mini.copy(miniWidthDp = 120f,
                islandLeft = true)))
    }

    @Test fun stabilityClassShape() {
        val mini = key(CapsuleWindowKind.Mini)
        // Either member class qualifies.
        assertTrue(capsuleStabilityClassDiff(
            mini, mini.copy(anchorPx = 140)))
        assertTrue(capsuleStabilityClassDiff(
            mini, mini.copy(miniWidthDp = 120f)))
        // Both at once — or anything else —
        // is a real event, in neither class.
        assertFalse(capsuleStabilityClassDiff(
            mini, mini.copy(anchorPx = 140,
                miniWidthDp = 120f)))
        assertFalse(capsuleStabilityClassDiff(
            mini, mini.copy(undoActive = true)))
        assertFalse(capsuleStabilityClassDiff(
            mini, mini))
    }

    @Test fun kindConsumesMiniWidthShape() {
        // capsuleExactWindowDimsDp reads
        // miniWidthDp for Mini only (Pancake
        // fixed 36dp, Expanded the expanded
        // width, Hidden 1x1).
        assertTrue(capsuleKindConsumesMiniWidth(
            CapsuleWindowKind.Mini))
        assertFalse(capsuleKindConsumesMiniWidth(
            CapsuleWindowKind.Pancake))
        assertFalse(capsuleKindConsumesMiniWidth(
            CapsuleWindowKind.Expanded))
        assertFalse(capsuleKindConsumesMiniWidth(
            CapsuleWindowKind.Hidden))
    }

    // ---------- S2a: stability at Mini ------

    /** The trace's at-rest flap, at the one
     *  kind where the width is real: A->B->A
     *  issues NOTHING (the flap is forgotten,
     *  the latch never moved), and A->B->B
     *  issues exactly ONE command, at the
     *  second consecutive B. The final issue
     *  also pins the Mini NON-ABSORB rule:
     *  had B been silently absorbed into the
     *  latch, the second B would equal the
     *  applied latch and no command could
     *  ever issue. */
    @Test fun miniWidthFlapAtMini() {
        val a = CapsuleWindowApplier()
        val miniA = key(CapsuleWindowKind.Mini,
            miniWidthDp = 113.12f)
        val miniB = key(CapsuleWindowKind.Mini,
            miniWidthDp = 123.68f)
        assertNotNull(a.onTarget(miniA, "refresh"))
        // Flap: one B, back to A — nothing.
        assertNull(a.onTarget(miniB, "refresh"))
        assertNull(a.onTarget(miniA, "refresh"))
        // The counter restarted with the flap:
        // one more B alone still issues nothing.
        assertNull(a.onTarget(miniB, "refresh"))
        // A real step: the second consecutive
        // B applies, exactly once, carrying B.
        val cmd = a.onTarget(miniB, "refresh")
        assertNotNull(cmd)
        assertEquals(123.68f,
            cmd!!.key.miniWidthDp, 0f)
        assertNull(a.onTarget(miniB, "refresh"))
    }

    /** A kind change in the same beat as a
     *  width step derives fresh and is NEVER
     *  delayed by the width's stability
     *  counter: a single pending miniW
     *  sighting at Mini, then the flip to
     *  Expanded carrying another width —
     *  the growth command issues in the flip
     *  beat with the fresh width aboard. */
    @Test fun kindChangeDerivesFreshNeverDelayed() {
        val a = CapsuleWindowApplier()
        val miniA = key(CapsuleWindowKind.Mini,
            miniWidthDp = 113.12f)
        assertNotNull(a.onTarget(miniA, "refresh"))
        // One pending miniW sighting (held).
        assertNull(a.onTarget(
            miniA.copy(miniWidthDp = 123.68f),
            "refresh"))
        // The flip: kind change + fresh width.
        val cmd = a.onTarget(
            key(CapsuleWindowKind.Expanded,
                miniWidthDp = 123.68f), "refresh")
        assertNotNull(cmd)
        assertEquals(CapsuleWindowKind.Expanded,
            cmd!!.key.kind)
        assertEquals(123.68f,
            cmd.key.miniWidthDp, 0f)
    }

    /** The v207 config bypass covers the
     *  widened class: a miniW-only step right
     *  after a configuration change applies
     *  on its first derivation (a real
     *  surface change is evidence, not a
     *  flap). */
    @Test fun miniWidthBypassAfterConfigurationChange() {
        val a = CapsuleWindowApplier()
        val mini = key(CapsuleWindowKind.Mini)
        assertNotNull(a.onTarget(mini, "refresh"))
        a.noteConfigurationChange()
        assertNotNull(a.onTarget(
            mini.copy(miniWidthDp = 120f),
            "refresh"))
    }

    // ---------- S2b: absorb -----------------

    /** Absorb at Pancake (the trace's filmed
     *  at-rest symptom): width steps while
     *  pancaked issue NO command, ever — the
     *  pre-v209 code rebuilt the 36dp pancake
     *  window on every flap. The latch still
     *  ADVANCES, proven behaviourally: a
     *  later key differing from the absorbed
     *  latch only in a scalar is stability-
     *  class (held to its second sighting);
     *  had the latch stayed at the old width,
     *  that key would differ in width AND
     *  scalar — a real event issuing at once. */
    @Test fun absorbAtPancake() {
        val a = CapsuleWindowApplier()
        val panA = key(CapsuleWindowKind.Pancake,
            miniWidthDp = 113.12f)
        val panB = key(CapsuleWindowKind.Pancake,
            miniWidthDp = 123.68f)
        assertNotNull(a.onTarget(panA, "refresh"))
        assertNull(a.onTarget(panB, "refresh"))
        assertNull(a.onTarget(panB, "refresh"))
        // Flapping back absorbs too.
        assertNull(a.onTarget(panA, "refresh"))
        assertNull(a.onTarget(panB, "refresh"))
        // The latch sits at B: the scalar probe
        // is held, then applies at its second
        // sighting — it was measured against
        // the ABSORBED latch.
        val probe = panB.copy(anchorPx = 140)
        assertNull(a.onTarget(probe, "refresh"))
        assertNotNull(a.onTarget(probe, "refresh"))
    }

    /** Absorb at Expanded closes hazard S-H:
     *  a width step mid-episode issues no
     *  command — pre-v209 it re-birthed the
     *  sheet window and reset the morph. The
     *  episode's own beats are untouched: the
     *  shrink that follows is still held for
     *  its settle, exactly as v205 pinned. */
    @Test fun absorbAtExpanded() {
        val a = CapsuleWindowApplier()
        assertNotNull(a.onTarget(
            key(CapsuleWindowKind.Mini), "refresh"))
        val expA = key(CapsuleWindowKind.Expanded,
            miniWidthDp = 113.12f)
        assertNotNull(a.onTarget(expA, "refresh"))
        val expB = expA.copy(miniWidthDp = 123.68f)
        assertNull(a.onTarget(expB, "refresh"))
        assertNull(a.onTarget(expB, "refresh"))
        // The latch advanced (same probe as
        // Pancake's, against the absorbed B).
        val probe = expB.copy(anchorPx = 140)
        assertNull(a.onTarget(probe, "refresh"))
        assertNotNull(a.onTarget(probe, "refresh"))
        // The retract still waits for its
        // settle (v205's beat, unmoved).
        assertNull(a.onTarget(
            key(CapsuleWindowKind.Mini), "refresh"))
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Squash))
    }

    /** Absorb at Hidden: once a latch exists,
     *  width steps at Hidden advance it
     *  silently — no command, and the scalar
     *  probe proves the advance. */
    @Test fun absorbAtHidden() {
        val a = CapsuleWindowApplier()
        val hidA = key(CapsuleWindowKind.Hidden,
            sheet = false, miniWidthDp = 113.12f)
        // The first derivation establishes the
        // latch (the v205 first-key issue).
        assertNotNull(a.onTarget(hidA, "refresh"))
        val hidB = hidA.copy(miniWidthDp = 123.68f)
        assertNull(a.onTarget(hidB, "refresh"))
        assertNull(a.onTarget(hidB, "refresh"))
        val probe = hidB.copy(anchorPx = 140)
        assertNull(a.onTarget(probe, "refresh"))
        assertNotNull(a.onTarget(probe, "refresh"))
    }

    /** The touch-stream carve-outs, one per
     *  class. A miniW-only latch HELD by a
     *  stream flushes whole at stream end on
     *  one sighting — the v205 contract
     *  (V205Test's repost-storm case pins the
     *  same flush with a miniW-carrying
     *  latch); absorb never fires under a
     *  stream. A scalar-only latch held by a
     *  stream keeps the v207 gate at
     *  touch-end: no flush on one sighting,
     *  application at the next derivation. */
    @Test fun touchEndFlushCarveOuts() {
        val a = CapsuleWindowApplier()
        val miniA = key(CapsuleWindowKind.Mini,
            miniWidthDp = 113.12f)
        assertNotNull(a.onTarget(miniA, "refresh"))
        assertNull(a.onTouchStreamActive(true))
        assertNull(a.onTarget(
            miniA.copy(miniWidthDp = 123.68f),
            "refresh"))
        val flushed = a.onTouchStreamActive(false)
        assertNotNull(flushed)
        assertEquals("touch-end", flushed!!.via)
        assertEquals(123.68f,
            flushed.key.miniWidthDp, 0f)

        val b = CapsuleWindowApplier()
        val mini = key(CapsuleWindowKind.Mini)
        assertNotNull(b.onTarget(mini, "refresh"))
        assertNull(b.onTouchStreamActive(true))
        val stepped = mini.copy(anchorPx = 140)
        assertNull(b.onTarget(stepped, "refresh"))
        // Scalar: the v207 gate still holds at
        // stream end on a single sighting.
        assertNull(b.onTouchStreamActive(false))
        assertNotNull(b.onTarget(stepped, "refresh"))
    }

    // ---------- S3: witness lines -----------

    @Test fun derivationWitnessLineShape() {
        val plan = capsuleMiniPlanFor(
            shownCount = 2, totalCount = 3,
            hasCall = false, hasMedia = false,
            badgeCounts = listOf(2, 1),
            timerText = null, fontScale = 1.08f,
            screenWidthDp = 0)
        val line =
            overlayMiniWidthDerivationDiagLine(plan)
        assertTrue(line.startsWith(
            "overlay-miniwidth derive"))
        assertTrue(line.contains("miniW=123.68"))
        assertTrue(line.contains("badges=[2,1]"))
        assertTrue(line.contains("shown=2"))
        assertTrue(line.contains("total=3"))
        assertTrue(line.contains("fontScale=1.08"))
        assertTrue(line.contains("timer=-"))
        assertTrue(line.contains("overflow=true"))
        assertTrue(line.contains(
            "badgesShown=true"))
    }

    @Test fun branchRailWitnessLineShape() {
        val agree = capsuleMiniBranchRailDiagLine(
            123.68f, 123.68f, true)
        assertEquals(
            "capsule-mini-rail rail=123.68" +
                " plan=123.68 target=expanded",
            agree)
        val retract = capsuleMiniBranchRailDiagLine(
            113.12f, 123.68f, false)
        assertTrue(retract.contains(
            "target=minimised"))
        assertTrue(retract.contains("rail=113.12"))
        assertTrue(retract.contains("plan=123.68"))
    }

    // ---------- PINS (labelled, not behaviour)
    // The host is a Service and the branch a
    // composable: neither can execute in this
    // harness (v208 probe precedent). These
    // pins assert the WIRING the executing
    // tests above cannot reach — that the
    // host publishes once per beat and every
    // consumer reads the publication, that
    // home passes no plan, and that the
    // branch consumes the plan when present.
    // The device pass (§65) is their executing
    // test. Nothing below asserts behaviour.

    private fun mainSource(name: String): String {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/" +
                "foldduo")
        return java.io.File(dir, name).readText()
    }

    /** A top-level function's body: from its
     *  declaration to the next top-level
     *  declaration (or end of file). */
    private fun topBodyOf(source: String,
            decl: String): String {
        val start = source.indexOf(decl)
        assertTrue("missing: $decl", start >= 0)
        var end = source.length
        for (marker in listOf("\nfun ",
                "\n@Composable", "\nobject ",
                "\nclass ", "\nconst val ")) {
            val next = source.indexOf(marker,
                start + decl.length)
            if (next in 1 until end) end = next
        }
        return source.substring(start, end)
    }

    /** A member function's body: from its
     *  declaration to the next member
     *  declaration (or end of file). */
    private fun memberBodyOf(source: String,
            decl: String): String {
        val start = source.indexOf(decl)
        assertTrue("missing: $decl", start >= 0)
        var end = source.length
        for (marker in listOf(
                "\n    private fun ",
                "\n    private val ",
                "\n    private var ",
                "\n    override fun ")) {
            val next = source.indexOf(marker,
                start + decl.length)
            if (next in 1 until end) end = next
        }
        return source.substring(start, end)
    }

    @Test fun pinHostPublishesOncePerBeat() {
        val src = mainSource("IslandOverlay.kt")
        // The bare-width derivation is gone.
        assertFalse(src.contains(
            "fun miniContainerDp"))
        // geometryKey (the one per-beat latch
        // derivation) publishes the plan.
        val gk = memberBodyOf(src,
            "private fun geometryKey(")
        assertTrue(gk.contains("publishMiniPlan()"))
        // The params builders and the exclusion
        // pass read the publication.
        assertTrue(memberBodyOf(src,
            "private fun exactRectParams(")
            .contains("currentMiniPlan()"))
        assertTrue(memberBodyOf(src,
            "private fun applyCapsuleExclusion(")
            .contains("currentMiniPlan()"))
        // The surface call passes the one read
        // as both its width and its plan.
        assertTrue(src.contains(
            "hostMiniPlan = miniPlan"))
        assertTrue(src.contains(
            "miniWidthDp = miniPlan"))
    }

    @Test fun pinHomePassesNoPlan() {
        val src = mainSource("MainActivity.kt")
        // Home's surface call (LauncherCapsule)
        // passes no plan: its branch keeps the
        // in-composition derivation.
        val home = topBodyOf(src,
            "fun LauncherCapsule(")
        assertFalse(home.contains("hostMiniPlan"))
        // The branch consumes the plan when
        // one is present (the overlay path):
        // the layout Elvis and the bubble
        // Elvis are both in SideIsland's body.
        val side = topBodyOf(src, "fun SideIsland(")
        // v210: the branch reads the plan
        // through the S2 latch (consumedMiniPlan
        // — the published plan, frozen for a
        // morph flight); the pin's literals
        // follow the consumption point. The
        // v209 property this pin guards — the
        // branch consumes the plan when one is
        // present — is unchanged.
        assertTrue(side.contains(
            "consumedMiniPlan\n                        ?.layout ?: miniCapsuleLayout("))
        assertTrue(side.contains(
            "consumedMiniPlan?.bubbleWidthDp"))
        assertTrue(side.contains(
            "capsuleMiniBranchRailDiagLine("))
    }
}
