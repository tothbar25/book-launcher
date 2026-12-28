package com.walhsys.foldduo

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** v204 — two sections, two groups.
 *  SECTION 1 (Part A, the convicted fault):
 *  the expanded capsule's For now footer was
 *  a static stack of separate cards whose
 *  swipe tracker — copied from a normal
 *  notification bubble in v164 — had nothing
 *  of its own to fire: at the column's
 *  scroll limit a vertical residual cycled
 *  the NOTIFICATION group above the card
 *  being dragged, and a horizontal-dominant
 *  one pancaked (Barney 18:41: "it try to
 *  scroll but gets retracted"). The footer
 *  is now ONE card on the notification
 *  bubbles' own group mechanism: the plan
 *  is its group, one selected type renders,
 *  dots show at 2+, and its onVertical is
 *  CapsuleIntentState.swipeType. The tests
 *  below compose the REAL tracker, the REAL
 *  plan builders and the REAL swipeType
 *  (driven over live state, the V104
 *  pattern) behind the modifier's own
 *  action mapping, and feed them the
 *  limit-residual streams of the fault.
 *  What does NOT execute here: the Compose
 *  layout itself (which card body draws) —
 *  the plan/selection state the composition
 *  reads is what the assertions read.
 *  SECTION 2 (Part B, instrumentation only):
 *  the overlay geometry entry is a pure
 *  line; the tests pin its content so the
 *  §49 device pass produces a readable,
 *  complete record if the sheet's window
 *  ever changes size while Expanded. */
class V204Test {

    // ---------- shared state harness ----------

    private var savedPick:
        Pair<AppEntry, IntentRanking>? = null
    private var savedPickApps: List<AppEntry> =
        emptyList()
    private var savedDismissed: String? = null
    private var savedSelected:
        CapsuleCardType? = null
    private var savedBrowsing:
        BrowsingSuggestion? = null
    private var savedMode: CapsuleMode =
        CapsuleMode.Minimised

    @Before fun saveState() {
        savedPick = CapsuleIntentState.pick
        savedPickApps = CapsuleIntentState.pickApps
        savedDismissed = CapsuleIntentState.dismissedPkg
        savedSelected = CapsuleIntentState.selectedType
        savedBrowsing = BrowsingForNowState.pick
        savedMode = IslandState.mode.value
    }

    @After fun restoreState() {
        CapsuleIntentState.pick = savedPick
        CapsuleIntentState.pickApps = savedPickApps
        CapsuleIntentState.dismissedPkg = savedDismissed
        CapsuleIntentState.selectedType = savedSelected
        BrowsingForNowState.pick = savedBrowsing
        IslandState.mode.value = savedMode
    }

    private fun user(): android.os.UserHandle {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val unsafe = unsafeClass
            .getDeclaredField("theUnsafe")
            .apply { isAccessible = true }.get(null)
        return unsafeClass
            .getMethod("allocateInstance",
                Class::class.java)
            .invoke(unsafe,
                android.os.UserHandle::class.java)
            as android.os.UserHandle
    }

    /** A two-type live state: a confident app
     *  pick (FOR_NOW, 0.9) and a well-visited
     *  browsing pick (CONTINUE_BROWSING,
     *  relevance 1.0) — plan order is
     *  strongest-first: [CONTINUE_BROWSING,
     *  FOR_NOW]. */
    private fun twoTypeState() {
        val app = AppEntry("Files", "com.test.files",
            "com.test.files.Main", user(), "Other",
            null)
        CapsuleIntentState.pick = app to
            IntentRanking("com.test.files", 0.9, 0.9,
                IntentReason.RECENT)
        CapsuleIntentState.dismissedPkg = null
        CapsuleIntentState.selectedType = null
        BrowsingForNowState.pick =
            BrowsingSuggestion("example.com",
                "Example", "often", 35, 1L)
        IslandState.mode.value =
            CapsuleMode.Expanded
    }

    /** The footerModifier's wiring, mirrored
     *  exactly as MainActivity composes it:
     *  Edge/Away pancake; Vertical runs the
     *  footer's own cycle. Returns the
     *  pancake counter so a test can prove
     *  which path a stream took. */
    private inner class FooterWiring {
        var pancakes = 0
        val tracker = CapsuleSwipeTracker(
            islandLeft = false,
            thresholdDp =
                CAPSULE_EXPANDED_SWIPE_THRESHOLD_DP)
        fun onMove(dx: Float, dy: Float,
                   consumed: Boolean = false):
                CapsuleSwipeAction? {
            val action = tracker.onMove(dx, dy,
                consumed) ?: return null
            when (action) {
                CapsuleSwipeAction.Edge,
                CapsuleSwipeAction.Away -> pancakes++
                CapsuleSwipeAction.VerticalUp ->
                    CapsuleIntentState.swipeType(1)
                CapsuleSwipeAction.VerticalDown ->
                    CapsuleIntentState.swipeType(-1)
                CapsuleSwipeAction.None -> { }
            }
            return action
        }
    }

    // ---------- Section 1: plan shapes ----------

    @Test fun planSizesZeroOneTwoFromLiveState() {
        // 0: nothing live -> empty plan, no
        // displayed type, footer slot is null.
        CapsuleIntentState.pick = null
        CapsuleIntentState.dismissedPkg = null
        BrowsingForNowState.pick = null
        assertEquals(emptyList<CapsuleCardType>(),
            capsuleFooterPlan())
        assertNull(capsulePlanDisplayed(
            capsuleFooterPlan(),
            CapsuleIntentState.selectedType))
        // 1: browsing only -> the lone card.
        BrowsingForNowState.pick =
            BrowsingSuggestion("example.com",
                "Example", "often", 35, 1L)
        assertEquals(
            listOf(CapsuleCardType.CONTINUE_BROWSING),
            capsuleFooterPlan())
        // 2: strongest first (browsing 1.0
        // outranks the pick's 0.9).
        twoTypeState()
        assertEquals(
            listOf(CapsuleCardType.CONTINUE_BROWSING,
                CapsuleCardType.FOR_NOW),
            capsuleFooterPlan())
        // A dismissed pick suppresses only its
        // own type (v198 rule, unchanged).
        CapsuleIntentState.dismissedPkg =
            "com.test.files"
        assertEquals(
            listOf(CapsuleCardType.CONTINUE_BROWSING),
            capsuleFooterPlan())
    }

    @Test fun displayedFallsBackToFirstWhenSelectionLeaves() {
        // capsuleGroupDisplayed's pattern over
        // the plan: selection present -> it;
        // selection gone (or never made) ->
        // the plan's first type.
        val plan = listOf(
            CapsuleCardType.CONTINUE_BROWSING,
            CapsuleCardType.FOR_NOW)
        assertEquals(CapsuleCardType.FOR_NOW,
            capsulePlanDisplayed(plan,
                CapsuleCardType.FOR_NOW))
        assertEquals(
            CapsuleCardType.CONTINUE_BROWSING,
            capsulePlanDisplayed(plan,
                CapsuleCardType.MORNING_BRIEFING))
        assertEquals(
            CapsuleCardType.CONTINUE_BROWSING,
            capsulePlanDisplayed(plan, null))
        assertNull(capsulePlanDisplayed(
            emptyList(), CapsuleCardType.FOR_NOW))
    }

    @Test fun swipeTargetLoopsAndNoOps() {
        val plan = listOf(
            CapsuleCardType.CONTINUE_BROWSING,
            CapsuleCardType.FOR_NOW)
        // From the displayed first, up = next.
        assertEquals(CapsuleCardType.FOR_NOW,
            capsulePlanSwipeTarget(plan, null, 1))
        // Bottom next wraps to top (v116 rule,
        // the bubbles' own target).
        assertEquals(
            CapsuleCardType.CONTINUE_BROWSING,
            capsulePlanSwipeTarget(plan,
                CapsuleCardType.FOR_NOW, 1))
        // Top previous wraps to bottom.
        assertEquals(CapsuleCardType.FOR_NOW,
            capsulePlanSwipeTarget(plan,
                CapsuleCardType.CONTINUE_BROWSING,
                -1))
        // One-type plan: no-op, like a lone
        // notification bubble.
        assertNull(capsulePlanSwipeTarget(
            listOf(CapsuleCardType.FOR_NOW),
            CapsuleCardType.FOR_NOW, 1))
        // Empty plan / dir 0: no-op.
        assertNull(capsulePlanSwipeTarget(
            emptyList(), null, 1))
        assertNull(capsulePlanSwipeTarget(
            plan, null, 0))
    }

    // ---------- Section 1: the fault stream ----------

    @Test fun verticalDragAtTheLimitCyclesTheFooterNotThePancake() {
        twoTypeState()
        val w = FooterWiring()
        // The 18:41 stream shape: the column
        // scrolled its remaining range (the
        // card tracked the finger, so the
        // tracker saw nothing), then the
        // limit hit and the residual drag
        // accumulated in the footer's own
        // local coordinates, purely vertical.
        assertNull(w.onMove(0f, -6f))
        assertEquals(
            CapsuleSwipeAction.VerticalUp,
            w.onMove(0f, -16f))
        // It cycled the For now card's OWN
        // type (browsing -> the app pick)...
        assertEquals(CapsuleCardType.FOR_NOW,
            CapsuleIntentState.selectedType)
        assertEquals(CapsuleCardType.FOR_NOW,
            capsulePlanDisplayed(capsuleFooterPlan(),
                CapsuleIntentState.selectedType))
        // ...and NEVER pancaked: no vertical
        // stream can reach the retract path
        // through the footer any more.
        assertEquals(0, w.pancakes)
        // Keep swiping: it loops inside the
        // footer, still never pancaking.
        val w2 = FooterWiring()
        assertEquals(
            CapsuleSwipeAction.VerticalUp,
            w2.onMove(0f, -16f))
        assertEquals(
            CapsuleCardType.CONTINUE_BROWSING,
            CapsuleIntentState.selectedType)
        assertEquals(0, w2.pancakes)
        // And back down.
        val w3 = FooterWiring()
        assertEquals(
            CapsuleSwipeAction.VerticalDown,
            w3.onMove(0f, 16f))
        assertEquals(CapsuleCardType.FOR_NOW,
            CapsuleIntentState.selectedType)
        assertEquals(0, w3.pancakes)
    }

    @Test fun horizontalDragStillPancakesLikeTheBubbles() {
        twoTypeState()
        val w = FooterWiring()
        // Horizontal-dominant residual (right-
        // docked island: +x is towards the
        // edge) fires Edge, the settled
        // swipe-out — the bubbles carry the
        // identical mapping.
        assertNull(w.onMove(6f, 2f))
        assertEquals(CapsuleSwipeAction.Edge,
            w.onMove(20f, 2f))
        assertEquals(1, w.pancakes)
        // The selection was not cycled by the
        // horizontal fire.
        assertNull(CapsuleIntentState.selectedType)
    }

    @Test fun oneTypeFooterSwipeIsANoOp() {
        // Browsing only: the lone card, dots
        // suppressed by the size>1 rule, and
        // a vertical fire changes nothing —
        // a lone notification bubble's exact
        // behaviour.
        CapsuleIntentState.pick = null
        CapsuleIntentState.dismissedPkg = null
        CapsuleIntentState.selectedType = null
        BrowsingForNowState.pick =
            BrowsingSuggestion("example.com",
                "Example", "often", 35, 1L)
        IslandState.mode.value =
            CapsuleMode.Expanded
        val w = FooterWiring()
        assertEquals(
            CapsuleSwipeAction.VerticalUp,
            w.onMove(0f, -16f))
        assertNull(CapsuleIntentState.selectedType)
        assertEquals(
            CapsuleCardType.CONTINUE_BROWSING,
            capsulePlanDisplayed(capsuleFooterPlan(),
                CapsuleIntentState.selectedType))
        assertEquals(0, w.pancakes)
    }

    @Test fun footerWiringNoLongerPointsAtTheNotificationGroup() {
        // Source pin: the v204 rewiring — the
        // footer's onVertical is swipeType,
        // and the old wrong-group call is gone
        // from the footer block.
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        val main = java.io.File(dir,
            "MainActivity.kt").readText()
        val footer = main.substringAfter(
            "footerModifier = Modifier.capsuleSwipe(")
            .substringBefore("footerContent")
        assertTrue(footer.contains(
            "CapsuleIntentState"))
        assertTrue(footer.contains("swipeType(dir)"))
        assertFalse(footer.contains(
            "swipeCardInGroup"))
        // And the dots are composed from the
        // one shared composable in the footer
        // card (IntentUi), gated on plan size.
        val intent = java.io.File(dir,
            "IntentUi.kt").readText()
        assertTrue(intent.contains(
            "if (plan.size > 1 && !islandLeft)"))
        assertTrue(intent.contains(
            "CapsuleDots(plan.size,"))
    }

    // ---------- Section 2: the diag line ----------
    // v205 (Step 2): RE-POINTED at the window
    // applier. The v204 line recorded only
    // Expanded-mode applications from the two
    // setPhase/settle funnels; the applier is
    // now the only path to the window, and the
    // line records EVERY application it
    // commands (any mode), naming the beat —
    // the parity checker for the rewrite.

    @Test fun overlayGeometryLineCarriesTheWholeRecord() {
        val line = overlayGeometryDiagLine(
            via = "settle",
            oldWidth = 1080, oldHeight = 2400,
            oldX = 0, oldY = 0,
            newWidth = 400, newHeight = 120,
            newX = 600, newY = 80,
            target = "Mini",
            applied = "Mini",
            sheet = false,
            gravity = 51, islandLeft = true,
            latchedEdgePx = 600, stale = false,
            postureEpoch = 3)
        assertTrue(line.contains(
            "overlay-geometry apply"))
        assertTrue(line.contains("via=settle"))
        assertTrue(line.contains(
            "1080x2400@0,0 -> 400x120@600,80"))
        assertTrue(line.contains(
            "target=Mini applied=Mini"))
        assertTrue(line.contains("sheet=false"))
    }

    @Test fun overlayInstrumentationIsGatedAndVisualOnly() {
        // Source pins: the entry is written
        // only past the diff (an actual apply)
        // and only for the visual window — the
        // one syncWindowParams caller is
        // executeGeometry, executing an applier
        // command; its visual sync passes the
        // command's via, the proxy sync passes
        // none. And the whole service reaches
        // updateViewLayout exactly once (inside
        // syncWindowParams): no other path to
        // the window exists.
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        val overlay = java.io.File(dir,
            "IslandOverlay.kt").readText()
        assertTrue(overlay.contains(
            "diagVia: String? = null"))
        assertTrue(overlay.contains(
            "diagVia = cmd.via"))
        assertEquals(1, overlay.split(
            "wm.updateViewLayout").size - 1)
        // v213 SUPERSESSION (recorded here,
        // per precedent): the count was 3
        // (the declaration + the one sheet
        // apply path's view/proxy pair)
        // while ONE window existed. v213's
        // standing window applies through
        // the SAME single choke point —
        // the wm.updateViewLayout count
        // above is still 1, which is the
        // discipline this pin protects —
        // from its own call sites: the
        // standing sync, the expansion's
        // sheet/proxy pair, the show and
        // the retire. 1 declaration + 2
        // sheet-path + 2 expansion + 1
        // standing sync + 1 show + 1
        // retire = 8.
        // v214 SUPERSESSION (recorded here,
        // per precedent): the SmallHandoff
        // syncs the INCOMING standing window
        // while it is still hidden, through
        // the same single choke point — one
        // more call site, the
        // wm.updateViewLayout count above
        // still 1. 8 + 1 small-handoff = 9.
        // v226 SUPERSESSION (recorded here,
        // per the same precedent): S2-capsule's
        // raise restore syncs the standing
        // window while it is still hidden,
        // through the same single choke point
        // — one more call site, the
        // wm.updateViewLayout count above
        // still 1. 9 + 1 raise-restore = 10.
        // Disclosed in the v226 HANDOVER.
        assertEquals(10, overlay.split(
            "syncWindowParams(").size - 1)
        assertTrue(overlay.contains(
            "DiagLog.log(this,"))
    }
}
