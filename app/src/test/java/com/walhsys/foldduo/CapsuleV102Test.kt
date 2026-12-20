package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v102 (Barney 20 Dec): (4) expanded player capsule
 *  misplaced over apps in inner landscape; (5) X on
 *  the player capsule must close the whole player. */
class CapsuleV102Test {

    // Inner portrait top sits lower (taller content
    // centres the capsule lower); inner landscape is
    // the near-top home placement from his screenshots.
    private val portraitFirst =
        capsuleFramesWith(
            capsuleFramesWith("", 56f, 690, 840),
            20f, 840, 690)
    private val landscapeFirst =
        capsuleFramesWith(
            capsuleFramesWith("", 20f, 840, 690),
            56f, 690, 840)

    @Test fun exactLandscapeWinsOverPortraitEntry() {
        // Whichever order home recorded the surfaces
        // in, inner landscape gets the landscape top,
        // never the first/portrait entry (v101 bug).
        assertEquals(20f, capsuleFrameTopFor(
            portraitFirst, 840, 690), 0.01f)
        assertEquals(20f, capsuleFrameTopFor(
            landscapeFirst, 840, 690), 0.01f)
        assertEquals(56f, capsuleFrameTopFor(
            portraitFirst, 690, 840), 0.01f)
        assertEquals(56f, capsuleFrameTopFor(
            landscapeFirst, 690, 840), 0.01f)
    }

    @Test fun portraitEntryNotUsedForLandscape() {
        // Only the portrait surface recorded: landscape
        // lookup must miss (-1 = caller fallback maths
        // for the actual surface), not borrow the
        // swapped-dims top. And vice versa.
        val portraitOnly = capsuleFramesWith("", 56f, 690, 840)
        assertEquals(-1f, capsuleFrameTopFor(
            portraitOnly, 840, 690), 0.01f)
        val landscapeOnly = capsuleFramesWith("", 20f, 840, 690)
        assertEquals(-1f, capsuleFrameTopFor(
            landscapeOnly, 690, 840), 0.01f)
    }

    @Test fun nearSameShapeDimsMatchButFarSurfaceMisses() {
        // Activity-Configuration vs window-metrics
        // basis/rounding differences (here height off
        // by a status bar) still find the surface.
        assertEquals(20f, capsuleFrameTopFor(
            portraitFirst, 840, 654), 0.01f)
        assertEquals(20f, capsuleFrameTopFor(
            portraitFirst, 838, 692), 0.01f)
        // A far same-shape surface (outer landscape)
        // is not borrowed either.
        assertEquals(-1f, capsuleFrameTopFor(
            portraitFirst, 915, 412), 0.01f)
        // Degenerate dims miss cleanly.
        assertEquals(-1f, capsuleFrameTopFor(
            portraitFirst, 0, 690), 0.01f)
        assertEquals(-1f, capsuleFrameTopFor("", 840, 690), 0.01f)
    }

    @Test fun nearestSameShapeEntryWins() {
        var frames = capsuleFramesWith("", 30f, 800, 640)
        frames = capsuleFramesWith(frames, 20f, 840, 690)
        // 836x688 is nearer the 840x690 entry.
        assertEquals(20f, capsuleFrameTopFor(
            frames, 836, 688), 0.01f)
        // 796x644 is nearer the 800x640 entry.
        assertEquals(30f, capsuleFrameTopFor(
            frames, 796, 644), 0.01f)
    }

    @Test fun mediaXSuppressesSameNotificationReseed() {
        val x = MediaDismissal(
            postTimeMs = 1_000L, dismissedAtMs = 5_000L)
        // Same post time (the stopped notification
        // still in the shade / re-seeded after the
        // removal cleared dismissedKeys): suppressed
        // however much later the seed happens.
        assertTrue(mediaReseedSuppressed(
            x, 1_000L, eventPlaying = false, nowMs = 6_000L))
        assertTrue(mediaReseedSuppressed(
            x, 1_000L, eventPlaying = false,
            nowMs = 5_000L + 3_600_000L))
        // Older/unknown post time: still the closing
        // player, not a new one.
        assertTrue(mediaReseedSuppressed(
            x, 0L, eventPlaying = false, nowMs = 6_000L))
    }

    @Test fun mediaXChurnRepostSuppressedNewPostAllowed() {
        val x = MediaDismissal(
            postTimeMs = 1_000L, dismissedAtMs = 5_000L)
        // Stop/cancel churn: fresh post time moments
        // after X is the same player closing.
        assertTrue(mediaReseedSuppressed(
            x, 5_500L, eventPlaying = false, nowMs = 5_500L))
        assertTrue(mediaReseedSuppressed(
            x, 5_500L, eventPlaying = false,
            nowMs = 5_000L + MEDIA_DISMISS_RESEED_GRACE_MS))
        // Genuinely newer post after the grace: a new
        // notification, allowed back in.
        assertFalse(mediaReseedSuppressed(
            x, 90_000L, eventPlaying = false,
            nowMs = 5_000L + MEDIA_DISMISS_RESEED_GRACE_MS + 1L))
    }

    @Test fun mediaXPlaybackRestartAlwaysAllowed() {
        val x = MediaDismissal(
            postTimeMs = 1_000L, dismissedAtMs = 5_000L)
        // Playing again is genuinely new playback even
        // on the same notification/post time, even
        // inside the churn grace.
        assertFalse(mediaReseedSuppressed(
            x, 1_000L, eventPlaying = true, nowMs = 5_100L))
        assertFalse(mediaReseedSuppressed(
            x, 5_500L, eventPlaying = true, nowMs = 5_500L))
        // No X recorded: nothing suppressed.
        assertFalse(mediaReseedSuppressed(
            null, 1_000L, eventPlaying = false, nowMs = 5_100L))
    }
}
