package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V116Test {
 // Barney: capsule peeked through the taskbar;
 // it should be above it as a layer, tappable.
 @Test fun capsuleAboveTaskbarSummonAlways() {
  assertTrue(capsuleSummonAvailable(true, false))
  assertTrue(capsuleSummonAvailable(true, true))
  assertTrue(capsuleSummonAvailable(false, true))
  assertTrue(capsuleSummonAvailable(false, false))
 }
 @Test fun expandedScrollLoopsBothBubbles() {
  // Same pure target drives live + normal
  // bubbles (swipeCardInGroup per group).
  assertEquals(0, capsuleSwipeTarget(2, 3, 1))
  assertEquals(2, capsuleSwipeTarget(0, 3, -1))
  assertEquals(1, capsuleSwipeTarget(0, 3, 1))
  assertEquals(1, capsuleSwipeTarget(2, 3, -1))
  assertEquals(0, capsuleSwipeTarget(1, 2, 1))
  assertEquals(1, capsuleSwipeTarget(0, 2, -1))
  assertNull(capsuleSwipeTarget(0, 1, 1))
  assertNull(capsuleSwipeTarget(0, 1, -1))
  assertNull(capsuleSwipeTarget(0, 0, 1))
 }
 @Test fun raiseOnlyOnTaskbarAddAndOverlayOn() {
  assertTrue(capsuleRaiseNeeded(true, true, true))
  // No taskbar window added: nothing can have
  // covered the capsule, no recreation.
  assertFalse(capsuleRaiseNeeded(false, true, true))
  // Overlay/capsule off: never start its service.
  assertFalse(capsuleRaiseNeeded(true, false, true))
  assertFalse(capsuleRaiseNeeded(true, true, false))
  assertFalse(capsuleRaiseNeeded(false, false, false))
 }
}
