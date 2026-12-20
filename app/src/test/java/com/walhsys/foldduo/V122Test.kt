package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*
class V122Test {
 @Test fun dragOnlyPopup() {
  assertEquals("Pop-up window", taskbarDragHint(0f, -200f))
  assertEquals("Pop-up window", taskbarDragHint(-200f, -200f))
  assertEquals("Pop-up window", taskbarDragHint(200f, -200f))
  assertNull(taskbarDragHint(200f, -50f))
  assertNull(taskbarDragHint(0f, -200f, popupAvailable = false))
 }
}
