package com.walhsys.foldduo

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v105 (Barney 20 Dec): expanded live + normal =
 *  two bubbles (live top, normal below); +N back to
 *  pre-v104 rendering, timer aligned to it; no
 *  auto-pancake on home proper (overlay/Library
 *  unchanged, explicit swipe still pancakes);
 *  expanded card clears the dock rail. */
class V105CapsuleTest {

    private fun ev(key: String, ongoing: Boolean = false,
                   isCall: Boolean = false,
                   callRinging: Boolean = false,
                   isMedia: Boolean = false) = IslandEvent(
        id = key.hashCode(), appLabel = key,
        pkg = "com.test.$key", title = key, text = "",
        ongoing = ongoing, key = key, isCall = isCall,
        callRinging = callRinging, isMedia = isMedia)

    @After fun resetState() {
        IslandState.events.value = emptyList()
        IslandState.selectedKey.value = null
        IslandState.lastLiveKey.value = null
        IslandState.lastNormalKey.value = null
        IslandState.mode.value = CapsuleMode.Minimised
        IslandState.expandedByUser.value = false
        IslandState.autoMinimiseAtMs.value = 0L
        IslandState.overlayShowUntilMs.value = 0L
        IslandState.launcherLiveShowUntilMs.value = 0L
        IslandState.overlayPancaked.value = false
        IslandState.userPancaked.value = false
        IslandState.launcherForeground.value = false
        IslandState.libraryForeground.value = false
        IslandState.searchForeground.value = false
    }

    @Test fun partitionLiveTopNormalBelowStable() {
        val call = ev("call", ongoing = true, isCall = true)
        val mail = ev("mail")
        val media = ev("media", ongoing = true,
            isMedia = true)
        val chat = ev("chat")
        val timer = ev("timer", ongoing = true)
        val (live, normal) = capsuleBubbleGroups(
            listOf(call, mail, media, chat, timer))
        assertEquals(listOf(call, media, timer), live)
        assertEquals(listOf(mail, chat), normal)
        // Single-group cases stay single-bubble.
        capsuleBubbleGroups(listOf(mail)).let {
            assertTrue(it.first.isEmpty())
            assertEquals(listOf(mail), it.second) }
        capsuleBubbleGroups(listOf(call)).let {
            assertEquals(listOf(call), it.first)
            assertTrue(it.second.isEmpty()) }
        assertTrue(capsuleBubbleGroups(emptyList())
            .let { it.first.isEmpty() &&
                it.second.isEmpty() })
        assertTrue(CAPSULE_BUBBLE_GAP_DP > 0f)
    }

    @Test fun groupDisplayedSelectionLastThenFirst() {
        val a = ev("a"); val b = ev("b"); val c = ev("c")
        val group = listOf(a, b, c)
        // Global selection in group wins.
        assertEquals(b, capsuleGroupDisplayed(
            group, "b", "c"))
        // Selection in the other bubble: last in
        // this group keeps its place.
        assertEquals(c, capsuleGroupDisplayed(
            group, "call", "c"))
        // Stale last key: first card.
        assertEquals(a, capsuleGroupDisplayed(
            group, "call", "gone"))
        assertEquals(1, capsuleGroupIndex(group, b))
        assertEquals(0, capsuleGroupIndex(group, null))
    }

    @Test fun swipeCyclesWithinBubbleOnly() {
        val call = ev("call", ongoing = true, isCall = true)
        val media = ev("media", ongoing = true,
            isMedia = true)
        val mail = ev("mail"); val chat = ev("chat")
        IslandState.events.value =
            listOf(call, media, mail, chat)
        IslandState.selectedKey.value = "mail"
        IslandState.mode.value = CapsuleMode.Expanded
        // Normal bubble: mail -> chat, then v116
        // loop wraps bottom -> top (mail), never
        // crossing into the live bubble.
        IslandState.swipeCardInGroup(1, liveGroup = false)
        assertEquals("chat", IslandState.selectedKey.value)
        assertEquals("chat",
            IslandState.lastNormalKey.value)
        IslandState.swipeCardInGroup(1, liveGroup = false)
        assertEquals("mail", IslandState.selectedKey.value)
        // Previous past the top wraps to bottom.
        IslandState.swipeCardInGroup(-1, liveGroup = false)
        assertEquals("chat", IslandState.selectedKey.value)
        // Live bubble from its displayed card (first
        // live, selection is normal): call -> media.
        IslandState.swipeCardInGroup(1, liveGroup = true)
        assertEquals("media", IslandState.selectedKey.value)
        assertEquals("media", IslandState.lastLiveKey.value)
        // Normal bubble still displays chat afterwards.
        val (_, normal) = capsuleBubbleGroups(
            IslandState.events.value)
        assertEquals(chat, capsuleGroupDisplayed(normal,
            IslandState.selectedKey.value,
            IslandState.lastNormalKey.value))
        // Minimised: swipe does nothing.
        IslandState.mode.value = CapsuleMode.Minimised
        IslandState.swipeCardInGroup(-1, liveGroup = true)
        assertEquals("media", IslandState.selectedKey.value)
    }

    @Test fun homeProperTruthTable() {
        assertTrue(capsuleOnHomeProper(true, false, false))
        assertFalse(capsuleOnHomeProper(true, true, false))
        assertFalse(capsuleOnHomeProper(true, false, true))
        assertFalse(capsuleOnHomeProper(false, false, false))
    }

    @Test fun noAutoPancakeOnHomeProper() {
        // Window long expired: Library/search surface
        // pancakes, home proper never does.
        assertTrue(launcherLivePancaked(
            true, false, false, 999_999, 200,
            homeProper = false))
        assertFalse(launcherLivePancaked(
            true, false, false, 999_999, 200,
            homeProper = true))
        // Ringing / expanded never pancake anywhere.
        assertFalse(launcherLivePancaked(
            true, true, false, 999_999, 200,
            homeProper = false))
        assertFalse(launcherLivePancaked(
            true, false, true, 999_999, 200,
            homeProper = false))
        // Overlay ongoing call still pancakes after
        // its window; ringing stays full (v104 kept).
        assertEquals(2, overlayCapsulePhase(
            true, false, false,
            capsuleCallStaysFull(true, false), 3100, 3100))
        assertEquals(1, overlayCapsulePhase(
            true, false, false,
            capsuleCallStaysFull(true, true), 999_999, 3100))
        // Library still pancakes (ongoing), ringing not.
        assertTrue(libraryCapsulePancaked(
            true, true, false, false, false))
        assertFalse(libraryCapsulePancaked(
            true, true, false, true, false))
    }

    @Test fun expandedIdleOnHomeLandsOnBubbleAndStays() {
        IslandState.events.value = listOf(
            ev("call", ongoing = true, isCall = true))
        IslandState.selectedKey.value = "call"
        IslandState.mode.value = CapsuleMode.Expanded
        IslandState.launcherForeground.value = true
        // Auto-minimise deadline path (liveRetract).
        IslandState.minimise(liveRetract = true)
        assertEquals(CapsuleMode.Minimised,
            IslandState.mode.value)
        assertFalse(IslandState.overlayPancaked.value)
        assertFalse(IslandState.userPancaked.value)
        // No deadline armed: bubble stays on home.
        assertEquals(0L,
            IslandState.launcherLiveShowUntilMs.value)
        assertFalse(launcherLivePancaked(true, false,
            false, Long.MAX_VALUE / 2,
            IslandState.launcherLiveShowUntilMs.value,
            homeProper = true))
    }

    @Test fun expandedIdleOverAppsStillPancakes() {
        // v146: lands minimised first, dwells a
        // full settled period after the morph,
        // then the deadline pancakes — no chained
        // squash straight after the morph.
        IslandState.events.value = listOf(
            ev("call", ongoing = true, isCall = true))
        IslandState.selectedKey.value = "call"
        IslandState.mode.value = CapsuleMode.Expanded
        IslandState.launcherForeground.value = false
        val before = System.currentTimeMillis()
        IslandState.minimise(liveRetract = true)
        assertFalse(IslandState.overlayPancaked.value)
        assertTrue(IslandState.overlayShowUntilMs.value >=
            before + CAPSULE_MORPH_TWEEN_MS +
                OVERLAY_AFTER_MINIMISE_MS)
        assertEquals(IslandState.overlayShowUntilMs.value,
            IslandState.launcherLiveShowUntilMs.value)
        val deadline = IslandState.overlayShowUntilMs.value
        assertEquals(1, overlayCapsulePhase(
            true, false, false, false,
            deadline - 1, deadline))
        assertEquals(2, overlayCapsulePhase(
            true, false, false, false,
            deadline, deadline))
    }

    @Test fun explicitSwipeOnHomeStillPancakes() {
        IslandState.events.value = listOf(
            ev("call", ongoing = true, isCall = true))
        IslandState.selectedKey.value = "call"
        IslandState.launcherForeground.value = true
        IslandState.swipeOutToPancake()
        // Settled v103: swipe pancakes, never dismisses
        // — kept on home; only AUTO retract changed.
        assertTrue(IslandState.userPancaked.value)
        assertEquals(1, IslandState.events.value.size)
        // Ringing call: swipe keeps it full.
        IslandState.events.value = listOf(ev("ring",
            ongoing = true, isCall = true,
            callRinging = true))
        IslandState.selectedKey.value = "ring"
        IslandState.userPancaked.value = false
        IslandState.swipeOutToPancake()
        assertFalse(IslandState.userPancaked.value)
    }

    @Test fun plainMinimiseHomeArmsNoDeadlineLibraryDoes() {
        IslandState.events.value = listOf(
            ev("media", ongoing = true, isMedia = true))
        IslandState.selectedKey.value = "media"
        IslandState.launcherForeground.value = true
        IslandState.minimise()
        assertEquals(0L,
            IslandState.launcherLiveShowUntilMs.value)
        IslandState.libraryForeground.value = true
        val before = System.currentTimeMillis()
        IslandState.minimise()
        assertTrue(IslandState.launcherLiveShowUntilMs.value
            >= before + OVERLAY_SHOW_MS)
    }

    @Test fun tapMinimisedLiveOnHomeExpandedIdleToBubble() {
        IslandState.events.value = listOf(
            ev("call", ongoing = true, isCall = true))
        IslandState.launcherForeground.value = true
        IslandState.tapMinimised("call")
        assertEquals(CapsuleMode.Expanded,
            IslandState.mode.value)
        // Expanded idle timer still armed (retracts
        // to the bubble), bubble deadline is not.
        assertTrue(IslandState.autoMinimiseAtMs.value >
            System.currentTimeMillis())
        assertEquals(0L,
            IslandState.launcherLiveShowUntilMs.value)
        assertEquals("call", IslandState.lastLiveKey.value)
    }

    @Test fun expandedGeometryClearsDockRail() {
        // v107: card edge aligns with minimised
        // capsule inset (19dp), not mid-screen.
        for (dock in listOf("left", "right")) {
            val g = capsuleExpandedGeometry(dock, 900)
            assertEquals(CAPSULE_EXPANDED_EDGE_INSET_DP,
                g.dockSideMarginDp, 0.01f)
            assertEquals(340f, g.maxWidthDp, 0.01f)
            assertEquals(220f, g.minWidthDp, 0.01f)
        }
        // Narrow side-dock screen: width shrinks
        // instead of covering the dock.
        val narrow = capsuleExpandedGeometry("right", 360)
        assertEquals(360f - 38f,
            narrow.maxWidthDp, 0.01f)
        assertTrue(narrow.minWidthDp <= narrow.maxWidthDp)
        // Bottom dock: settled 19dp inset + width,
        // 118dp bottom reserve for dock/search pill.
        val bottom = capsuleExpandedGeometry("bottom", 800)
        assertEquals(CAPSULE_EXPANDED_EDGE_INSET_DP,
            bottom.dockSideMarginDp, 0.01f)
        assertEquals(340f, bottom.maxWidthDp, 0.01f)
        assertEquals(118f, bottom.bottomReserveDp, 0.01f)
        assertEquals(800f - 72f - 118f,
            capsuleExpandedMaxHeightDp("bottom", 800),
            0.01f)
        assertEquals(600f - 72f - 8f,
            capsuleExpandedMaxHeightDp("right", 600),
            0.01f)
    }

    @Test fun miniWidthCountsBadgeAndHourTimer() {
        // Barney's outer screenshot: call timer
        // 1:08:12, second app badge count 2, "+2"
        // overflow (4 apps). Old estimate: 142dp
        // bubble in a 154dp container (148 usable)
        // — "+2" wrapped. Now every rendered item
        // is counted and the container fits the
        // bubble plus the 6dp dock-edge inset.
        val w = miniBubbleWidthDp(2, 4, true, false,
            badgeCounts = listOf(1, 2),
            timerText = "1:08:12")
        val container = miniCapsuleContainerWidthDp(
            2, 4, true, false,
            badgeCounts = listOf(1, 2),
            timerText = "1:08:12")
        assertTrue(w > 142f)
        assertTrue(container >= w +
            CAPSULE_WIDE_EDGE_INSET_DP - 0.01f)
        // Badge and hour timer each add width over
        // the old mm:ss/no-badge estimate.
        val old = miniBubbleWidthDp(2, 4, true, false,
            timerText = "8:12")
        assertTrue(miniBubbleWidthDp(2, 4, true, false,
            badgeCounts = listOf(1, 2),
            timerText = "8:12") > old)
        assertTrue(w > miniBubbleWidthDp(2, 4, true,
            false, badgeCounts = listOf(1, 2),
            timerText = "8:12"))
        // No timer text passed (home caller): hour
        // timer assumed, never the mm:ss width.
        assertEquals(w, miniBubbleWidthDp(2, 4, true,
            false, badgeCounts = listOf(1, 2)), 0.01f)
        // Two-digit overflow and badge count wider.
        assertTrue(miniBubbleWidthDp(2, 14, false,
            false) > miniBubbleWidthDp(2, 4, false,
            false))
        assertTrue(miniBubbleWidthDp(2, 2, false,
            false, badgeCounts = listOf(12, 1)) >
            miniBubbleWidthDp(2, 2, false, false,
                badgeCounts = listOf(2, 1)))
        // Call + media on separate shown items both
        // take width.
        assertTrue(miniBubbleWidthDp(2, 2, true, true) >
            miniBubbleWidthDp(2, 2, true, false))
        // Larger system font widens the text parts.
        assertTrue(miniBubbleWidthDp(2, 4, true, false,
            badgeCounts = listOf(1, 2),
            timerText = "1:08:12", fontScale = 1.3f) > w)
    }

    @Test fun miniWidthLegacyCasesUnchanged() {
        // Settled widths the old tests pin: plain
        // 2-icon bubble 79dp, single icon container
        // stays the 92dp rail.
        assertEquals(79f, miniBubbleWidthDp(
            2, 2, false, false), 0.01f)
        assertEquals(92f, miniCapsuleContainerWidthDp(
            1, 1, false, false), 0.01f)
        assertEquals(92f, miniCapsuleContainerForApps(
            listOf("msg", "msg", "msg"), false, false),
            0.01f)
        // ForApps derives badge counts from pkgs:
        // screenshot shape (call, red x2, +2 more
        // apps) is wider than the same shape with
        // no duplicate notifications.
        val withBadge = miniCapsuleContainerForApps(
            listOf("call", "red", "red", "a", "b"),
            true, false)
        val noBadge = miniCapsuleContainerForApps(
            listOf("call", "red", "a", "b"), true, false)
        assertTrue(withBadge > noBadge)
    }

    @Test fun miniLayoutCapsNarrowScreenDropsOverflowFirst() {
        // Normal outer width: everything shown,
        // container fits inside the screen.
        val normal = miniCapsuleLayout(2, 4, true,
            false, badgeCounts = listOf(1, 2),
            timerText = "1:08:12", screenWidthDp = 360)
        assertTrue(normal.showOverflow)
        assertTrue(normal.showBadges)
        assertTrue(normal.containerWidthDp <= 360f)
        // Narrow: overflow dropped before badges,
        // container capped, never wrapping.
        val narrow = miniCapsuleLayout(2, 4, true,
            false, badgeCounts = listOf(1, 2),
            timerText = "1:08:12", screenWidthDp = 160)
        assertFalse(narrow.showOverflow)
        assertTrue(narrow.showBadges)
        assertTrue(narrow.containerWidthDp <= 160f)
        val narrower = miniCapsuleLayout(2, 4, true,
            false, badgeCounts = listOf(1, 2),
            timerText = "1:08:12", screenWidthDp = 140)
        assertFalse(narrower.showOverflow)
        assertFalse(narrower.showBadges)
        assertTrue(narrower.containerWidthDp <= 140f)
        // Uncapped (0) keeps everything.
        val uncapped = miniCapsuleLayout(2, 4, true,
            false, badgeCounts = listOf(1, 2),
            timerText = "1:08:12")
        assertTrue(uncapped.showOverflow &&
            uncapped.showBadges)
        assertEquals(normal.containerWidthDp,
            uncapped.containerWidthDp, 0.01f)
    }

    @Test fun miniTimerTextAndBadgeRule() {
        assertEquals("8:12",
            capsuleMiniTimerText(492_000))
        assertEquals("1:08:12",
            capsuleMiniTimerText(4_092_000))
        assertEquals("0:00", capsuleMiniTimerText(0))
        // Badge only for non-call/media shown apps
        // with >1 notification.
        val call = ev("call", ongoing = true,
            isCall = true)
        val red = ev("red")
        val counts = listOf("com.test.call" to 3,
            "com.test.red" to 2)
        assertEquals(listOf(1, 2),
            miniShownBadgeCounts(listOf(call, red),
                counts))
    }

    @Test fun miniTimerOffsetIsSmallDownwardNudge() {
        // +N is exact pre-v104 plain text (see
        // CapsuleMiniOverflowText); only the timer
        // moves, by this one tunable offset.
        // v108: timer identical to +N, zero offset.
        assertTrue(CAPSULE_MINI_TIMER_Y_OFFSET_DP == 0f)
    }
}
