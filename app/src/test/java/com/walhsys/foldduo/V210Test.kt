package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/** v210 — the capsule content fix
 *  (capsule-v209-jump trace, 2026-12-26).
 *  Barney on v209 (26 Dec 11:10, §65): "Still
 *  see a jump" — and his cut clip of the tap
 *  moment isolated it: the pill's outer box
 *  never moves; in ONE frame at the tap its
 *  whole interior re-lays out. The trace
 *  convicted the latency asymmetry: v209
 *  unified the mini's WIDTH onto the host's
 *  published plan but left the branch
 *  deriving WHAT it renders (shown pair +
 *  counts, via capsuleCanonicalOrder over
 *  selectedKey/lastLiveKey/lastNormalKey)
 *  LIVE from IslandState — and the tap
 *  itself writes exactly those keys
 *  (tapMinimised), so the post-tap
 *  arrangement presented at rest, a beat
 *  before the asynchronous host beat could
 *  start the morph. Home is immune: it
 *  reads the mode in the same composition
 *  pass as the content change.
 *
 *  S1: the plan carries the shown keys +
 *  counts (capsuleMiniPlanForEvents, the
 *  pure snapshot derivation the host now
 *  delegates to), published through
 *  CapsuleMiniPlanPublication — the pure
 *  publish/consume core the host owns.
 *  S2: CapsuleMiniOutgoingLatch freezes
 *  the outgoing branch's plan for the
 *  morph's flight (the trace's Q3 hazard).
 *  S3: the derive witness line names the
 *  shown keys.
 *
 *  TEST SHAPE, honestly: the derivation,
 *  the publication and the latch EXECUTE
 *  below — they are the pure cores the
 *  host and the branch actually delegate
 *  to, driven over the exact tap-style
 *  writes that convicted v209. The host is
 *  a Service and the branch a composable;
 *  neither can execute in this harness
 *  (the v208/v209 probe precedent), so
 *  their WIRING carries structural pins
 *  LABELLED AS PINS at the bottom of this
 *  file. The device pass (§69) is the
 *  wiring's executing test. Home is
 *  untouched by every section. */
class V210Test {

    // ---------- fixtures --------------------

    /** Three normal notifications: two from
     *  app A (a1, a2), one from app B (b1).
     *  Pre-tap the selection sits on a1, so
     *  the canonical order shows [a1, b1]
     *  with badges [2, 1]. A tap on the b1
     *  icon writes selectedKey + lastNormalKey
     *  to b1 (tapMinimised's exact writes),
     *  and the derivation over the post-tap
     *  snapshot shows [b1, a1] with badges
     *  [1, 2] — the pair swaps in one step:
     *  the filmed interior re-layout, as a
     *  pure derivation. */
    private fun ev(id: Int, pkg: String,
            key: String) = IslandEvent(
        id = id, appLabel = pkg, title = "t$id",
        text = "x$id", pkg = pkg, key = key)

    private val events = listOf(
        ev(1, "com.a", "a1"),
        ev(2, "com.a", "a2"),
        ev(3, "com.b", "b1"))

    private fun planFor(
            selected: String?,
            lastNormal: String?) =
        capsuleMiniPlanForEvents(
            events = events,
            selectedKey = selected,
            lastLiveKey = null,
            lastNormalKey = lastNormal,
            fontScale = 1.08f,
            screenWidthDp = 0)

    private val preTap get() = planFor("a1", "a1")
    private val postTap get() = planFor("b1", "b1")

    // ---------- S1: content rides the plan --

    /** The derivation carries WHAT with the
     *  geometry: the shown keys in render
     *  order, their badge counts, the totals
     *  — and it is a pure function of the
     *  snapshot (two calls agree), wrapping
     *  the settled width maths rather than
     *  forking it. */
    @Test fun planCarriesShownContent() {
        val p = preTap
        assertEquals(listOf("a1", "b1"), p.shownKeys)
        assertEquals(listOf(2, 1), p.badgeCounts)
        assertEquals(2, p.shownCount)
        assertEquals(2, p.totalCount)
        assertEquals(preTap, p)
        val viaFor = capsuleMiniPlanFor(
            shownCount = 2, totalCount = 2,
            hasCall = false, hasMedia = false,
            badgeCounts = listOf(2, 1),
            timerText = null, fontScale = 1.08f,
            screenWidthDp = 0,
            shownKeys = listOf("a1", "b1"))
        assertEquals(viaFor, p)
        // The tap-style write moves the
        // derived content whole — the step
        // v209 presented early.
        val q = postTap
        assertEquals(listOf("b1", "a1"), q.shownKeys)
        assertEquals(listOf(1, 2), q.badgeCounts)
        // No events: the intent plan, no keys.
        val empty = capsuleMiniPlanForEvents(
            emptyList(), null, null, null, 1.08f, 0)
        assertEquals(emptyList<String>(),
            empty.shownKeys)
        assertEquals(0, empty.shownCount)
    }

    /** (a) THE CONVICTED INVARIANT, executed:
     *  a tap-style write between beats does
     *  NOT change the content the at-rest
     *  branch consumes until a refresh beat
     *  republishes. The publication below is
     *  the host's own core; current() with a
     *  throwing derive proves no re-derivation
     *  happens over an existing publication —
     *  the consumed value can only move when
     *  a beat publishes. */
    @Test fun tapWriteBetweenBeatsDoesNotStepContent() {
        val pub = CapsuleMiniPlanPublication()
        // The at-rest beat publishes the
        // pre-tap plan.
        pub.publish(preTap)
        val noDerive: () -> CapsuleMiniPlan = {
            fail("current() re-derived over a " +
                "publication")
            preTap }
        assertEquals(listOf("a1", "b1"),
            pub.current(noDerive).shownKeys)
        // The tap's writes land between beats.
        // The derivation over the post-tap
        // snapshot really does step (proven
        // above) — but nothing has published
        // it, so the consumed content is
        // still the pill as displayed.
        assertEquals(listOf("b1", "a1"),
            postTap.shownKeys)
        assertEquals(listOf("a1", "b1"),
            pub.current(noDerive).shownKeys)
        assertEquals(preTap, pub.current(noDerive))
        // The refresh beat — the same beat
        // that flips the window and starts
        // the morph — republishes, and only
        // now can the branch consume the new
        // arrangement: as the morph's first
        // frame, never as an at-rest step.
        pub.publish(postTap)
        assertEquals(listOf("b1", "a1"),
            pub.current(noDerive).shownKeys)
        assertEquals(postTap, pub.current(noDerive))
    }

    /** (c) The guard against over-freezing:
     *  at-rest TRAFFIC still reaches the mini
     *  in its own refresh beat. A new
     *  notification for app A (a3) lands; the
     *  consumed content is unchanged until
     *  the beat, and the beat's republication
     *  updates keys and counts whole. */
    @Test fun trafficRepublicationStillUpdates() {
        val pub = CapsuleMiniPlanPublication()
        pub.publish(postTap)
        val more = events + ev(4, "com.a", "a3")
        val traffic = capsuleMiniPlanForEvents(
            events = more,
            selectedKey = "b1",
            lastLiveKey = null,
            lastNormalKey = "b1",
            fontScale = 1.08f,
            screenWidthDp = 0)
        // The traffic derivation differs
        // (app A's count 2 -> 3 rides the
        // shown pair's badge).
        assertEquals(listOf("b1", "a1"),
            traffic.shownKeys)
        assertEquals(listOf(1, 3),
            traffic.badgeCounts)
        // Not before its beat...
        assertEquals(listOf(1, 2),
            pub.published!!.badgeCounts)
        // ...and in its beat, whole.
        pub.publish(traffic)
        assertEquals(traffic, pub.published)
        assertEquals(listOf(1, 3),
            pub.current { traffic }.badgeCounts)
    }

    /** current()'s first-birth shape: with no
     *  publication yet it derives once and
     *  publishes (the first window birth can
     *  precede the first applyTarget beat);
     *  after that it never derives again. */
    @Test fun publicationFirstBirthDerivesOnce() {
        val pub = CapsuleMiniPlanPublication()
        var derives = 0
        val derive = { derives++; preTap }
        assertEquals(preTap, pub.current(derive))
        assertEquals(1, derives)
        assertEquals(preTap, pub.current(derive))
        assertEquals(1, derives)
    }

    // ---------- S2: the outgoing latch ------

    /** (b) THE Q3 HAZARD, executed: a
     *  republication during the expansion
     *  flight leaves the latched (outgoing)
     *  plan untouched; the settle releases
     *  the latch and the settled state
     *  consumes the then-current plan. */
    @Test fun midMorphRepublicationCannotRebaseOutgoing() {
        val latch = CapsuleMiniOutgoingLatch()
        val a = preTap
        val b = postTap
        // At rest the branch consumes current.
        assertFalse(latch.isLatched)
        assertEquals(a, latch.consumed(a))
        // Morph start (running, target
        // expanded): the flight's plan latches.
        latch.onTransitionState(
            targetExpanded = true, running = true,
            current = a)
        assertTrue(latch.isLatched)
        // Mid-flight the host republishes b.
        // The outgoing branch still consumes
        // a — no re-render, no re-measure,
        // no re-based size animation.
        assertEquals(a, latch.consumed(b))
        // A repeated in-flight state call
        // carrying the new plan must NOT
        // replace the latch (first capture
        // holds for the flight).
        latch.onTransitionState(
            targetExpanded = true, running = true,
            current = b)
        assertEquals(a, latch.consumed(b))
        // Settle: release; the settled state
        // consumes the then-current plan.
        latch.onTransitionState(
            targetExpanded = true, running = false,
            current = b)
        assertFalse(latch.isLatched)
        assertEquals(b, latch.consumed(b))
    }

    /** The latch's other edges: a mid-flight
     *  flip back to minimised releases it
     *  (the mini becomes the INCOMING branch
     *  and must converge on the current
     *  plan), and a non-running expanded
     *  state (a composition born expanded)
     *  never latches at all. */
    @Test fun latchReleaseEdges() {
        val latch = CapsuleMiniOutgoingLatch()
        val a = preTap
        val b = postTap
        latch.onTransitionState(true, true, a)
        assertTrue(latch.isLatched)
        latch.onTransitionState(false, true, b)
        assertFalse(latch.isLatched)
        assertEquals(b, latch.consumed(b))
        // Born expanded: no flight, no latch.
        latch.onTransitionState(true, false, a)
        assertFalse(latch.isLatched)
        assertEquals(a, latch.consumed(a))
    }

    // ---------- S3: the witness -------------

    /** The derive line names the shown KEYS
     *  beside the counts — the naming gap
     *  both earlier traces hit — read from
     *  the published plan only. */
    @Test fun derivationWitnessNamesShownKeys() {
        val line =
            overlayMiniWidthDerivationDiagLine(postTap)
        assertTrue(line.startsWith(
            "overlay-miniwidth derive"))
        assertTrue(line.contains("keys=[b1,a1]"))
        assertTrue(line.contains("badges=[1,2]"))
        assertTrue(line.contains("shown=2"))
        assertTrue(line.contains("total=2"))
    }

    // ---------- PINS (labelled, not behaviour)
    // The host is a Service and the branch a
    // composable: neither can execute in this
    // harness (v208/v209 probe precedent).
    // These pins assert the WIRING the
    // executing tests above cannot reach —
    // that the host derives through the pure
    // snapshot function and delegates its
    // store to the publication core, that
    // the branch consumes the latched plan's
    // content, and that home passes no plan.
    // The device pass (§69) is their
    // executing test. Nothing below asserts
    // behaviour.

    private fun mainSource(name: String): String {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/" +
                "foldduo")
        return java.io.File(dir, name).readText()
    }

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

    @Test fun pinHostDerivesAndDelegates() {
        val src = mainSource("IslandOverlay.kt")
        // The host's derivation IS the pure
        // snapshot function the tests execute.
        assertTrue(memberBodyOf(src,
            "private fun deriveMiniPlan(")
            .contains("capsuleMiniPlanForEvents("))
        // The store is the publication core.
        assertTrue(memberBodyOf(src,
            "private fun publishMiniPlan(")
            .contains("miniPlanPublication.publish"))
        assertTrue(memberBodyOf(src,
            "private fun currentMiniPlan(")
            .contains("miniPlanPublication.current"))
        assertFalse(src.contains(
            "private var publishedMiniPlan"))
    }

    @Test fun pinBranchConsumesLatchedPlanContent() {
        val src = mainSource("MainActivity.kt")
        val side = topBodyOf(src, "fun SideIsland(")
        // The latch is fed from the morph
        // transition's edges and read into
        // the branch's consumed plan.
        assertTrue(side.contains(
            "miniOutgoingLatch.onTransitionState("))
        assertTrue(side.contains(
            "miniOutgoingLatch.consumed(it)"))
        // The bubble renders the branch's
        // plan-content values, not the live
        // derivation's.
        assertTrue(side.contains(
            "SharedMiniBubble(branchShown,"))
        assertTrue(side.contains(
            "counts = branchCounts,"))
        // Home still passes no plan.
        val home = topBodyOf(src,
            "fun LauncherCapsule(")
        assertFalse(home.contains("hostMiniPlan"))
    }

    // ---------- Addendum A PIN (labelled) --
    // The pill-body tap (capsule-mini-
    // touchregion trace §5 S1): hit coverage
    // is composable wiring and cannot execute
    // in this harness — this pin asserts the
    // wiring only: the container clickable
    // exists on the bubble surface, carries
    // the pill's own tap with the displayed
    // event's key, and has NO long-press
    // (dismiss stays per-event on the rows).
    // tapMinimised itself is covered by
    // V105CapsuleTest / V202ItemTTest; the
    // device pass (§69) is this pin's
    // executing test.

    @Test fun pinPillBodyTapTarget() {
        val src = mainSource("MainActivity.kt")
        // The surface segment of SharedMiniBubble:
        // from capsuleSwipe (on the surface
        // modifier) to the outer Row that
        // follows it.
        val bubbleStart = src.indexOf(
            "private fun SharedMiniBubble(")
        assertTrue("SharedMiniBubble missing",
            bubbleStart >= 0)
        val start = src.indexOf(
            ".capsuleSwipe(islandLeft,",
            bubbleStart)
        assertTrue("capsuleSwipe site missing",
            start >= 0)
        val end = src.indexOf(
            "Row(verticalAlignment", start)
        assertTrue("bubble Row missing", end > start)
        val surface = src.substring(start, end)
        // The container clickable is in the
        // surface's modifier chain, carries
        // the pill's tap with the displayed
        // event's key (first.key — the same
        // key capsuleSwipe uses)...
        assertTrue(surface.contains(
            ".combinedClickable("))
        assertTrue(surface.contains(
            "IslandState.tapMinimised("))
        assertTrue(surface.contains("first.key"))
        // ...and has NO long-press: dismiss
        // keeps its per-event meaning on the
        // rows alone (their handlers live
        // below the Row, outside this segment).
        assertFalse(surface.contains("onLongClick"))
    }
}
