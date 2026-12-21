package com.walhsys.foldduo
import org.junit.Test
import org.junit.Assert.*

class V130Test {
 @Test fun versionAndChangelog() {
  assertTrue(CURRENT_VERSION_CODE >= 136)
  assertTrue(changelogEntries.any {
   it.code == 136 && it.version == "0.130.0" })
 }

 @Test fun roundTripTypedValues() {
  val all = mapOf<String, Any>(
   "dockPosition" to "left",
   "bookMode" to false,
   "gridSizeV9" to 7,
   "sideDockBias" to -0.35f,
   "someLong" to 1234567890123L,
   "hiddenApps" to setOf("a.b/c", "d.e/f"),
   "label" to "quote \" backslash \\ newline \n tab \t é")
  val parsed = decodeBackup(encodeBackup(all, 136, 42L))
  assertNotNull(parsed)
  assertEquals(136, parsed!!.versionCode)
  assertEquals(42L, parsed.exportedAtMs)
  assertEquals(BackupValue.Str("left"),
   parsed.prefs["dockPosition"])
  assertEquals(BackupValue.Bool(false),
   parsed.prefs["bookMode"])
  assertEquals(BackupValue.IntV(7),
   parsed.prefs["gridSizeV9"])
  assertEquals(BackupValue.FloatV(-0.35f),
   parsed.prefs["sideDockBias"])
  // v136 allowlist: unknown keys are dropped, even
  // well-typed ones; Long typing itself still works.
  assertEquals(null, parsed.prefs["someLong"])
  assertEquals(BackupValue.LongV(1234567890123L),
   backupValueOf(1234567890123L))
  assertEquals(BackupValue.StrSet(setOf("a.b/c", "d.e/f")),
   parsed.prefs["hiddenApps"])
  assertEquals(null, parsed.prefs["label"])
 }

 @Test fun secretsAndLearnedNeverExported() {
  val all = mapOf<String, Any>(
   "hiddenPinHash" to "deadbeef",
   "hiddenPinSalt" to "cafe",
   "hiddenPinFails" to 3,
   "launchCounts" to "x",
   "recentPackages" to "y",
   "placedWidgets" to "1,2,3",
   "placedWidgetsBottomDock" to "4,5",
   "capsuleFrames" to "z",
   "dockPosition" to "right")
  val text = encodeBackup(all, 136, 0L)
  assertFalse(text.contains("deadbeef"))
  assertFalse(text.contains("hiddenPin"))
  assertFalse(text.contains("launchCounts"))
  assertFalse(text.contains("placedWidgets"))
  val parsed = decodeBackup(text)!!
  assertEquals(setOf("dockPosition"), parsed.prefs.keys)
 }

 @Test fun craftedFileCannotSmuggleExcludedKeys() {
  val text = """{"app":"book-launcher","format":1,""" +
   """"versionCode":136,"exportedAt":0,"prefs":{""" +
   """"hiddenPinHash":{"t":"s","v":"evil"},""" +
   """"placedWidgets":{"t":"s","v":"1"},""" +
   """"dockPosition":{"t":"s","v":"left"}}}"""
  val parsed = decodeBackup(text)!!
  assertEquals(setOf("dockPosition"), parsed.prefs.keys)
 }

 @Test fun rejectsForeignAndFutureFiles() {
  assertNull(decodeBackup("not json"))
  assertNull(decodeBackup("{}"))
  assertNull(decodeBackup(
   """{"app":"other","format":1,"prefs":{}}"""))
  assertNull(decodeBackup(
   """{"app":"book-launcher","format":99,"prefs":{}}"""))
  assertNull(decodeBackup(
   """{"app":"book-launcher","format":1,"prefs":""" +
   """{"dockPosition":{"t":"x","v":1}}}"""))
  assertNull(decodeBackup(
   """{"app":"book-launcher","format":1,"prefs":""" +
   """{"dockPosition":{"t":"i","v":9999999999}}}"""))
  assertNull(decodeBackup("x".repeat(BACKUP_MAX_BYTES + 1)))
 }

 @Test fun emptyBackupIsValid() {
  val parsed = decodeBackup(encodeBackup(emptyMap<String, Any>(), 136, 0L))
  assertNotNull(parsed)
  assertTrue(parsed!!.prefs.isEmpty())
 }
}
