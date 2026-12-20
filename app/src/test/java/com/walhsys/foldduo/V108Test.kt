package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v108 (Barney 3 videos): taskbar Library
 *  header/grid reflow, capsule crowding, player
 *  X resurrection while PiP kept playing, raw
 *  MediaOngoingActivity duplicate. */
class V108Test {

    @Test fun capsulePancakesOnTaskbarLibrary() {
        // Library foreground, pop-up window expired:
        // pancake beside the Library.
        assertEquals(2, overlayCapsulePhase(
            true, false, false, false, 300, 200,
            libraryForeground = true))
        // Deliberate pancake summon inside its
        // window stays out beside the Library.
        assertEquals(1, overlayCapsulePhase(
            true, false, false, false, 100, 200,
            libraryForeground = true))
        // Expanded / ringing still full.
        assertEquals(1, overlayCapsulePhase(
            true, false, true, false, 100, 200,
            libraryForeground = true))
        assertEquals(1, overlayCapsulePhase(
            true, false, false, true, 100, 200,
            libraryForeground = true))
        // Over app, no Library: window rule intact.
        assertEquals(1, overlayCapsulePhase(
            true, false, false, false, 100, 200))
    }

    @Test fun playerXWhilePlayingStaysSuppressed() {
        val d = MediaDismissal(1000L, 5000L,
            wasPlaying = true)
        // Same player still playing seconds later:
        // suppressed (stop was refused).
        assertTrue(mediaReseedSuppressed(
            d, 1000L, true, 13000L))
        // After grace, still playing: honest return.
        assertFalse(mediaReseedSuppressed(
            d, 1000L, true, 40000L))
        // Paused at X, playing again: genuinely new.
        val p = MediaDismissal(1000L, 5000L,
            wasPlaying = false)
        assertFalse(mediaReseedSuppressed(
            p, 1000L, true, 6000L))
        // Paused repost same post: suppressed.
        assertTrue(mediaReseedSuppressed(
            p, 1000L, false, 60000L))
    }

    @Test fun systemMediaSummaryExcluded() {
        assertTrue(capsuleIsSystemMediaSummary(
            "com.android.systemui",
            "MediaOngoingActivity", ""))
        assertTrue(capsuleIsSystemMediaSummary(
            "com.android.systemui",
            "1 more notification", ""))
        // Barney: no SystemUI notifications at all.
        assertTrue(capsuleIsSystemMediaSummary(
            "com.android.systemui",
            "Screenshot saved", ""))
        assertTrue(capsuleExcludedPackage(
            "com.android.systemui"))
        assertFalse(capsuleExcludedPackage(
            "com.google.android.youtube"))
        assertFalse(capsuleIsSystemMediaSummary(
            "com.amazon.mShop.android.shopping",
            "1 more notification", ""))
    }

    @Test fun dismissStaysAtSameIndex() {
        val before = listOf("a", "b", "c", "d")
        // Dismiss c: d slides into its place.
        assertEquals("d", capsuleKeyAfterRemoval(
            before, setOf("a", "b", "d"), "c"))
        // Dismiss last: previous, not first.
        assertEquals("c", capsuleKeyAfterRemoval(
            before, setOf("a", "b", "c"), "d"))
        // Dismiss first: next.
        assertEquals("b", capsuleKeyAfterRemoval(
            before, setOf("b", "c", "d"), "a"))
        // Selected survives: unchanged.
        assertEquals("b", capsuleKeyAfterRemoval(
            before, setOf("a", "b", "d"), "b"))
    }

    @Test fun overswipeReversesInSameGesture() {
        assertEquals(2, taskbarSwipeReverseStage(2, 80f))
        assertEquals(1, taskbarSwipeReverseStage(2, 40f))
        assertEquals(1, taskbarSwipeReverseStage(1, 0f))
        assertEquals(0, taskbarSwipeReverseStage(1, -30f))
        assertEquals(0, taskbarSwipeReverseStage(0, -30f))
    }

    @Test fun libraryColumnsStableWithoutCapsuleInset() {
        // Outer bottom Library content width is the
        // same whether a capsule exists or not:
        // 3 columns every open (was 2 with inset).
        assertEquals(3, libraryTileColumns(444f))
        assertEquals(2, libraryTileColumns(356f))
        // Inset is zero, so capsule state cannot
        // change the width feeding the columns.
        assertEquals(0, libraryHeaderEndInsetDp(
            "bottom", capsulePresent = true,
            rtl = false))
    }
}
