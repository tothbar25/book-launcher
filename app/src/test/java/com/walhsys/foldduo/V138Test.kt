package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
class V138Test {
    @Test fun versionAndChangelog() {
        assertTrue(CURRENT_VERSION_CODE >= 144)
        val top = changelogEntries.first { it.code == 144 }
        assertEquals("0.138.0", top.version)
        assertEquals(144, top.code)
        assertTrue(top.bodyEn.contains("Fold posture"))
        assertTrue(top.bodyHu.contains("Hajlítási"))
    }
    @Test fun classify() {
        // Slab / cover: never a posture.
        assertEquals(FoldPosture.UNKNOWN,
            classifyPosture(90f, true, false, 800))
        assertEquals(FoldPosture.UNKNOWN,
            classifyPosture(90f, true, true, 400))
        assertEquals(FoldPosture.UNKNOWN,
            classifyPosture(null, true, true, 800))
        assertEquals(FoldPosture.UNKNOWN,
            classifyPosture(10f, false, true, 800))
        assertEquals(FoldPosture.FLAT,
            classifyPosture(175f, false, true, 800))
        assertEquals(FoldPosture.TABLETOP,
            classifyPosture(90f, true, true, 800))
        assertEquals(FoldPosture.BOOK,
            classifyPosture(90f, false, true, 800))
        assertEquals(FoldPosture.BOOK,
            classifyPosture(30f, false, true, 800))
        assertEquals(FoldPosture.TABLETOP,
            classifyPosture(150f, true, true, 800))
    }
    @Test fun hingeBounds() {
        val t = hingeBoundsDp(FoldPosture.TABLETOP,
            800f, 600f)!!
        assertTrue(t.horizontal && t.separating)
        assertEquals(288f, t.top, 0.01f)
        assertEquals(312f, t.bottom, 0.01f)
        val b = hingeBoundsDp(FoldPosture.BOOK,
            800f, 600f)!!
        assertTrue(!b.horizontal)
        assertEquals(388f, b.left, 0.01f)
        assertNull(hingeBoundsDp(FoldPosture.FLAT,
            800f, 600f))
        assertNull(hingeBoundsDp(FoldPosture.UNKNOWN,
            800f, 600f))
    }
    @Test fun avoidanceGeometry() {
        // Tabletop lifts bottom chrome above hinge.
        assertEquals(312f, postureSafeBottomInsetDp(
            FoldPosture.TABLETOP, true, 600f), 0.01f)
        assertEquals(0f, postureSafeBottomInsetDp(
            FoldPosture.TABLETOP, false, 600f), 0.01f)
        assertEquals(0f, postureSafeBottomInsetDp(
            FoldPosture.FLAT, true, 600f), 0.01f)
        assertEquals(0f, postureSafeBottomInsetDp(
            FoldPosture.UNKNOWN, true, 600f), 0.01f)
        // Top clamp keeps whole element above hinge.
        assertEquals(208f, postureClampTopDp(260f,
            72f, FoldPosture.TABLETOP, true, 600f),
            0.01f)
        assertEquals(100f, postureClampTopDp(100f,
            72f, FoldPosture.TABLETOP, true, 600f),
            0.01f)
        assertEquals(260f, postureClampTopDp(260f,
            72f, FoldPosture.FLAT, true, 600f), 0.01f)
        // Book shift into one half.
        assertEquals(400f to 0f,
            postureBookShiftPaddingDp(
                FoldPosture.BOOK, true, 800f, true))
        assertEquals(0f to 400f,
            postureBookShiftPaddingDp(
                FoldPosture.BOOK, true, 800f, false))
        assertEquals(0f to 0f,
            postureBookShiftPaddingDp(
                FoldPosture.BOOK, false, 800f, true))
        assertEquals(200f, postureBookHandleOffsetDp(
            FoldPosture.BOOK, true, 800f, true), 0.01f)
        assertEquals(-200f, postureBookHandleOffsetDp(
            FoldPosture.BOOK, true, 800f, false), 0.01f)
    }
    @Test fun hingeDragPickup() {
        assertEquals(72f, postureDragPickupDp(400f,
            800f, FoldPosture.BOOK, true, 18f), 0.01f)
        assertEquals(18f, postureDragPickupDp(100f,
            800f, FoldPosture.BOOK, true, 18f), 0.01f)
        assertEquals(18f, postureDragPickupDp(400f,
            800f, FoldPosture.BOOK, false, 18f), 0.01f)
        assertEquals(18f, postureDragPickupDp(400f,
            800f, FoldPosture.FLAT, true, 18f), 0.01f)
    }
    @Test fun debounceAndEpoch() {
        val d = PostureDebouncer(250L)
        assertNull(d.offer(FoldPosture.TABLETOP, 0L))
        assertNull(d.offer(FoldPosture.TABLETOP, 100L))
        assertEquals(FoldPosture.TABLETOP,
            d.offer(FoldPosture.TABLETOP, 300L))
        // Wobble back does not flap immediately.
        assertNull(d.offer(FoldPosture.FLAT, 350L))
        assertNull(d.offer(FoldPosture.TABLETOP, 400L))
        assertEquals(FoldPosture.TABLETOP, d.current())
        val epoch0 = FoldPostureState.epoch
        FoldPostureState.update(FoldPosture.BOOK)
        assertEquals(epoch0 + 1, FoldPostureState.epoch)
        FoldPostureState.update(FoldPosture.BOOK)
        assertEquals(epoch0 + 1, FoldPostureState.epoch)
        FoldPostureState.update(FoldPosture.UNKNOWN)
    }
    @Test fun prefClassified() {
        assertEquals(BackupSection.DOCK_TASKBAR,
            BACKUP_EXPORT_KEYS["foldPostureAvoid"])
        assertTrue(ResetUnit.DOCK_TASKBAR.keys
            .contains("foldPostureAvoid"))
        assertEquals(BackupValue.Bool(true),
            RESET_DEFAULTS["foldPostureAvoid"])
    }
}
