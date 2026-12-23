package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v154: dead first-row Settings menus (overlay
 *  capsule over Settings eating taps) + obvious
 *  Sync settings leaf. */
class V154Test {
    @Test fun syncLeafResolves() {
        // v156: Sync moved into the Intent Engine
        // page; old paths are pointers there.
        assertEquals("privacy" to "intent",
            resolveSettingsPath("sync"))
        assertEquals("privacy" to "intent",
            resolveSettingsPath("privacy/sync"))
        assertTrue(settingsLeaf("privacy", "intent")
            != null)
    }
    @Test fun everyLeafUniquePerTop() {
        for (top in settingsTree) {
            val ids = top.leaves.map { it.id }
            assertEquals(ids.size, ids.toSet().size)
        }
    }
    @Test fun overlayHiddenWhileSettingsForeground() {
        // Settings foreground is folded into the
        // launcherForeground input: phase 0 even
        // expanded with events, so no window strip
        // can eat first-row menu taps.
        assertEquals(0, overlayCapsulePhase(
            hasEvents = true, launcherForeground = true,
            expanded = true, callActive = true,
            nowMs = 0L, showUntilMs = Long.MAX_VALUE))
    }
    @Test fun versionBumped() {
        assertTrue(CURRENT_VERSION_CODE >= 160)
        assertTrue(changelogEntries.any {
            it.version == "0.154.0" && it.code == 160 })
    }
}
