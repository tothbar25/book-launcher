package com.walhsys.foldduo
import android.content.pm.ActivityInfo
import org.junit.Test
import org.junit.Assert.*
class V120Test {
 // David slab: launcher rotated landscape. Slab
 // acts like foldable outer screen: portrait only.
 @Test fun slabAndCoverPortraitInnerFree() {
  // Slab (~360-430dp smallest) and Fold cover.
  for (dp in listOf(320, 360, 412, 430, 599))
   assertEquals("dp=$dp",
       ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
       launcherRequestedOrientation(dp, false, false, false))
  // Even if already landscape, home locks portrait.
  assertEquals(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
      launcherRequestedOrientation(412, false, false, true))
  // Inner foldable / tablet: free, landscape allowed.
  for (dp in listOf(600, 673, 800))
   assertEquals("dp=$dp",
       ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
       launcherRequestedOrientation(dp, false, false, true))
 }
 @Test fun overlayFreezesEntryOrientation() {
  // Search/Library from portrait home stays portrait.
  assertEquals(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT,
      launcherRequestedOrientation(412, false, true, false))
  // Over a landscape app it matches that app rather
  // than yanking the display to portrait and back.
  assertEquals(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE,
      launcherRequestedOrientation(412, false, true, true))
  // Inner overlay free either way.
  assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
      launcherRequestedOrientation(673, false, true, false))
 }
 // Barney: taskbar off while Library open;
 // swipe out retracts both at the same time.
 @Test fun taskbarLibraryStateMachineLocked() {
  // Normal flow.
  var p = TaskbarPhase.Hidden
  p = taskbarPhaseTransition(p, "show")
  assertEquals(TaskbarPhase.Taskbar, p)
  p = taskbarPhaseTransition(p, "openLibrary")
  assertEquals(TaskbarPhase.Library, p)
  // Swipe out from Library: both go, one step.
  assertEquals(TaskbarPhase.Hidden,
      taskbarPhaseTransition(p, "hideAll"))
  // Back / return handle: Library -> taskbar only.
  assertEquals(TaskbarPhase.Taskbar,
      taskbarPhaseTransition(p, "retractLibrary"))
  // No path opens Library without the taskbar,
  // and show never demotes Library to taskbar.
  assertEquals(TaskbarPhase.Hidden,
      taskbarPhaseTransition(TaskbarPhase.Hidden,
          "openLibrary"))
  assertEquals(TaskbarPhase.Library,
      taskbarPhaseTransition(TaskbarPhase.Library,
          "show"))
  assertEquals(TaskbarPhase.Hidden,
      taskbarPhaseTransition(TaskbarPhase.Taskbar,
          "hideAll"))
 }
 @Test fun suggestedAxisOptionsLikeNative() {
  val (w,h) = suggestedAxisOptions(10,6,7,2)
  assertTrue(w.contains(7)); assertTrue(h.contains(2))
  assertEquals(w.sorted(), w); assertEquals(h.sorted(), h)
  assertTrue(w.all { it in 1..10 })
  assertTrue(h.all { it in 1..6 })
 }
 @Test fun multiWindowNeverForced() {
  assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
      launcherRequestedOrientation(412, true, false, false))
  assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED,
      launcherRequestedOrientation(673, true, true, true))
 }
}
