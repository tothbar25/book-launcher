package com.walhsys.foldduo

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v141 (Barney video 22 Dec, retract audit):
 *  extended two-card capsule retracts — minimised
 *  icons swapped Samsung Capture / Muse and the
 *  pill jumped; minimised->pancake compressed to
 *  a tiny grey blob and vanished, no handle left.
 *  One canonical order, one anchored morph, no
 *  visibility dip, handle lands visible/tappable
 *  on every retract path. */
class V141Test {

    private fun ev(key: String, ongoing: Boolean = false,
                   isCall: Boolean = false,
                   callRinging: Boolean = false) =
        IslandEvent(
            id = key.hashCode(), appLabel = key,
            pkg = "com.test.$key", title = key, text = "",
            ongoing = ongoing, key = key, isCall = isCall,
            callRinging = callRinging)

    @After fun resetState() {
        IslandState.events.value = emptyList()
        IslandState.selectedKey.value = null
        IslandState.lastLiveKey.value = null
        IslandState.lastNormalKey.value = null
        IslandState.mode.value = CapsuleMode.Minimised
        IslandState.userPancaked.value = false
        IslandState.overlayPancaked.value = false
        IslandState.expandedByUser.value = false
    }

    @Test fun canonicalOrderMatchesExpandedSlots() {
        // Video case: Capture live (top bubble),
        // Muse normal (below). Whichever card is
        // selected, minimised reads Capture, Muse.
        val capture = ev("capture", ongoing = true)
        val muse = ev("muse")
        val events = listOf(muse, capture)
        for (selected in listOf("capture", "muse", null)) {
            val ordered = capsuleCanonicalOrder(
                events, selected, "capture", "muse")
            assertEquals(listOf("capture", "muse"),
                ordered.map { it.key })
        }
        // Shown minimised slots = the two displayed
        // expanded cards, same order.
        val (live, normal) = capsuleBubbleGroups(events)
        assertEquals(
            listOf(
                capsuleGroupDisplayed(live, "muse",
                    "capture")!!.key,
                capsuleGroupDisplayed(normal, "muse",
                    "muse")!!.key),
            capsuleCanonicalOrder(events, "muse",
                "capture", "muse").take(2)
                .map { it.key })
    }

    @Test fun selectionNeverReordersSlots() {
        // Swiping the normal bubble / a new normal
        // notification stealing selection changes
        // only the normal slot's card.
        val live = ev("live", ongoing = true)
        val n1 = ev("n1"); val n2 = ev("n2")
        val events = listOf(n2, live, n1)
        assertEquals(listOf("live", "n2", "n1"),
            capsuleCanonicalOrder(events, "n2",
                "live", "n1").map { it.key })
        assertEquals(listOf("live", "n1", "n2"),
            capsuleCanonicalOrder(events, "n1",
                "live", "n2").map { it.key })
        // Single group: displayed first, rest stable.
        assertEquals(listOf("n1", "n2"),
            capsuleCanonicalOrder(listOf(n2, n1), "n1",
                null, "n2").map { it.key })
        // Empty / single.
        assertEquals(emptyList<String>(),
            capsuleCanonicalOrder(emptyList(), null,
                null, null).map { it.key })
        assertEquals(listOf("n1"),
            capsuleCanonicalOrder(listOf(n1), null,
                null, null).map { it.key })
    }

    @Test fun pancakeMorphNeverDipsBelowHandle() {
        // At every progress, combined visibility is
        // at least the settled handle: capsule
        // opaque early, handle full-strength from
        // p=0.55, capsule gone only at p=0.9.
        var p = 0f
        while (p <= 1.001f) {
            val out = capsulePancakeOutAlpha(p)
            val into = capsulePancakeInAlpha(p)
            assertTrue("p=$p", out >= 0.99f ||
                into >= 0.99f || out + into >= 1f)
            // Squash never reaches blob width.
            assertTrue(capsulePancakeScaleX(p) >= 0.5f)
            p += 0.01f
        }
        assertEquals(1f, capsulePancakeOutAlpha(0.45f))
        assertEquals(1f, capsulePancakeInAlpha(0.55f))
        assertEquals(0f, capsulePancakeOutAlpha(0.9f))
        assertEquals(1f, capsulePancakeInAlpha(1f))
        assertEquals(0.5f, capsulePancakeScaleX(1f))
        // Settled handle unchanged: taskbar-trigger
        // width/alphas, shorter than the trigger.
        assertEquals(TASKBAR_HANDLE_SIDE_WIDTH_DP,
            PANCAKE_WIDTH_DP)
        assertEquals(TASKBAR_HANDLE_FILL_ALPHA,
            PANCAKE_FILL_ALPHA)
        assertTrue(PANCAKE_HEIGHT_DP <
            TASKBAR_HANDLE_SIDE_HEIGHT_DP)
    }

    @Test fun pancakeCentreOnBubbleCentre() {
        // Sliver centre = container top + 36 + offset
        // = bubble centre top + 22, every surface.
        assertEquals(CAPSULE_MINI_HEIGHT_DP / 2f,
            PANCAKE_TAP_HEIGHT_DP / 2f +
                PANCAKE_CENTRE_OFFSET_DP)
        // Window top never moves mini<->pancake.
        assertEquals(
            capsuleWindowTargetTopPx(false, 1, 120),
            capsuleWindowTargetTopPx(false, 2, 120))
        assertEquals(0,
            capsuleWindowTargetTopPx(true, 2, 120))
        // v205 Step 5: the hold-duration
        // assertion that stood here is removed
        // with the geometry stack it measured
        // (CAPSULE_WINDOW_HOLD_MS is deleted;
        // the shrink's timing is the applier's
        // settle/landing rule now).
    }

    @Test fun retractPathsPhaseRules() {
        val now = 100_000L
        // Auto-retract: bubble for its 3s window,
        // then pancake (never hidden) over apps.
        assertEquals(1, overlayCapsulePhase(true,
            false, false, false, now, now + 3000L))
        assertEquals(2, overlayCapsulePhase(true,
            false, false, false, now + 3000L,
            now + 3000L))
        // Expanded and ringing stay full.
        assertEquals(1, overlayCapsulePhase(true,
            false, true, false, now, 0L))
        assertEquals(1, overlayCapsulePhase(true,
            false, false, true, now, 0L))
        // Home proper never auto-pancakes.
        assertFalse(launcherLivePancaked(true, false,
            false, now + 9999L, now, homeProper = true))
        assertTrue(launcherLivePancaked(true, false,
            false, now + 9999L, now, homeProper = false))
    }

    @Test fun swipeOutOnlyPancakesNeverDismisses() {
        val capture = ev("capture", ongoing = true)
        val muse = ev("muse")
        IslandState.events.value = listOf(capture, muse)
        IslandState.selectedKey.value = "muse"
        IslandState.mode.value = CapsuleMode.Expanded
        IslandState.swipeOutToPancake()
        assertEquals(2, IslandState.events.value.size)
        assertEquals(CapsuleMode.Minimised,
            IslandState.mode.value)
        assertTrue(IslandState.userPancaked.value)
        // Ringing call: swipe-out cannot pancake it.
        IslandState.events.value = listOf(
            ev("call", isCall = true,
                callRinging = true), muse)
        IslandState.userPancaked.value = false
        IslandState.swipeOutToPancake()
        assertFalse(IslandState.userPancaked.value)
        assertEquals(2, IslandState.events.value.size)
    }
}
