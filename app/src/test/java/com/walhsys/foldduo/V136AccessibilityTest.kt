package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v136 audit must-fix 6: accessibility alternatives.
 *  Pure helpers behind the semantics layer. */
class V136AccessibilityTest {

    @Test fun descriptionJoinAndCounts() {
        assertEquals("Gmail, Minimised, 3 notifications",
            a11yJoinDescription(listOf("Gmail", "Minimised",
                a11yCountDescription(3, "notification",
                    "notifications"))))
        assertEquals("1 notification",
            a11yCountDescription(1, "notification",
                "notifications"))
        assertEquals("Gmail",
            a11yJoinDescription(listOf("Gmail", null, " ")))
        assertEquals("2 of 5",
            a11yPositionDescription(1, 5, "of"))
        assertEquals("", a11yPositionDescription(0, 0, "of"))
    }

    @Test fun moveActionsAtEdges() {
        assertEquals(listOf(A11yMove.Later),
            a11yMoveActions(0, 4))
        assertEquals(listOf(A11yMove.Earlier, A11yMove.Later),
            a11yMoveActions(2, 4))
        assertEquals(listOf(A11yMove.Earlier),
            a11yMoveActions(3, 4))
        assertTrue(a11yMoveActions(0, 1).isEmpty())
        assertTrue(a11yMoveActions(-1, 0).isEmpty())
    }

    @Test fun gridMoveActionsAtEdges() {
        assertEquals(listOf(A11yMove.Right, A11yMove.Down),
            a11yGridMoveActions(0, 0, 4, 5))
        assertEquals(listOf(A11yMove.Left, A11yMove.Up),
            a11yGridMoveActions(3, 4, 4, 5))
        assertEquals(4, a11yGridMoveActions(1, 1, 4, 5).size)
        assertTrue(a11yGridMoveActions(0, 0, 1, 1).isEmpty())
    }

    @Test fun movedListReordersAndClamps() {
        val cats = listOf("Social", "Media", "Games")
        assertEquals(listOf("Media", "Social", "Games"),
            a11yMovedList(cats, 0, 1))
        assertEquals(listOf("Social", "Games", "Media"),
            a11yMovedList(cats, 2, -1))
        // Edges and bad indices are no-ops, never a crash.
        assertEquals(cats, a11yMovedList(cats, 0, -1))
        assertEquals(cats, a11yMovedList(cats, 2, 1))
        assertEquals(cats, a11yMovedList(cats, 9, -1))
        assertEquals(cats, a11yMovedList(cats, -1, 1))
    }

    @Test fun capsuleActionsPerState() {
        // Pancake mirrors the long-press remap exactly.
        assertEquals(listOf(CapsuleA11yAction.Show,
            CapsuleA11yAction.DismissCapsule),
            capsuleA11yActions(CapsuleA11yState.Pancake,
                pancakeLongPressChoice = "dismiss"))
        assertEquals(listOf(CapsuleA11yAction.Show,
            CapsuleA11yAction.Pancake),
            capsuleA11yActions(CapsuleA11yState.Pancake,
                pancakeLongPressChoice = "minimise"))
        assertEquals(listOf(CapsuleA11yAction.Show),
            capsuleA11yActions(CapsuleA11yState.Pancake,
                pancakeLongPressChoice = "off"))
        assertEquals(listOf(CapsuleA11yAction.Show),
            capsuleA11yActions(CapsuleA11yState.Pancake,
                pancakeLongPressChoice = "none"))
        // Minimised: expand/open/pancake/dismiss-capsule.
        assertEquals(listOf(CapsuleA11yAction.Expand,
            CapsuleA11yAction.OpenApp,
            CapsuleA11yAction.Pancake,
            CapsuleA11yAction.DismissCapsule),
            capsuleA11yActions(CapsuleA11yState.Minimised))
        // Expanded single card: no next/previous.
        val single = capsuleA11yActions(
            CapsuleA11yState.Expanded, groupSize = 1)
        assertFalse(CapsuleA11yAction.NextNotification
            in single)
        assertTrue(CapsuleA11yAction.DismissNotification
            in single)
        // Expanded group: card cycling appears.
        val group = capsuleA11yActions(
            CapsuleA11yState.Expanded, groupSize = 3)
        assertTrue(CapsuleA11yAction.NextNotification in group)
        assertTrue(CapsuleA11yAction.PreviousNotification
            in group)
    }

    @Test fun taskbarTriggerActions() {
        assertEquals(listOf(TaskbarA11yAction.ShowTaskbar,
            TaskbarA11yAction.OpenLibrary),
            taskbarTriggerA11yActions(shown = false))
        assertEquals(listOf(TaskbarA11yAction.HideTaskbar,
            TaskbarA11yAction.OpenLibrary),
            taskbarTriggerA11yActions(shown = true))
    }

    @Test fun reducedMotionOnlyCollapsesWhenOff() {
        assertEquals(0, a11yAnimationDurationMs(300, 0f))
        assertEquals(0, a11yAnimationDurationMs(300, -1f))
        // Non-zero scales are applied by Compose itself;
        // the helper must not double-apply them.
        assertEquals(300, a11yAnimationDurationMs(300, 1f))
        assertEquals(300, a11yAnimationDurationMs(300, 0.5f))
        assertEquals(300, a11yAnimationDurationMs(300, 2f))
    }

    @Test fun pinnedCellMoveTargetBounds() {
        assertEquals(1 to 2,
            pinnedCellMoveTarget(0, 2, 1, 0, 4, 5))
        assertEquals(0 to 1,
            pinnedCellMoveTarget(0, 2, 0, -1, 4, 5))
        assertNull(pinnedCellMoveTarget(0, 2, -1, 0, 4, 5))
        assertNull(pinnedCellMoveTarget(3, 2, 1, 0, 4, 5))
        assertNull(pinnedCellMoveTarget(1, 0, 0, -1, 4, 5))
        assertNull(pinnedCellMoveTarget(1, 4, 0, 1, 4, 5))
    }

    @Test fun undoPillWindowFitsSingleLine() {
        // Barney screenshot: bubble window ~92dp wrapped
        // "Undo dismiss" and clipped line two. The pill
        // window must be comfortably wider than that.
        val en = undoPillWindowWidthDp("Undo dismiss", 1f, 412f)
        assertTrue("en=$en", en >= 140)
        // Longer translation + large font grows further.
        val hu = undoPillWindowWidthDp(
            "Elvetés visszavonása", 1f, 412f)
        assertTrue("hu=$hu", hu > en)
        val big = undoPillWindowWidthDp("Undo dismiss", 1.5f, 412f)
        assertTrue("big=$big", big > en)
        // Never wider than the surface (slab/cover safe).
        assertTrue(undoPillWindowWidthDp(
            "Undo dismiss", 2f, 320f) <= 320)
        assertEquals(200,
            undoPillWindowWidthDp("Undo dismiss", 2f, 200f))
        // Height: 56 offset + 48 target + 8 at 1x,
        // taller at 2x font, never below the old 116.
        assertTrue(undoPillWindowHeightDp(1f) >= 112)
        assertTrue(undoPillWindowHeightDp(2f) >
            undoPillWindowHeightDp(1f))
    }
}
