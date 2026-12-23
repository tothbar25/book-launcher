package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v154: dead first-row Settings menus (overlay
 *  capsule over Settings eating taps) + obvious
 *  Sync settings leaf. */
class V154Test {
    @Test fun syncLeafResolves() {
        assertEquals("privacy" to "sync",
            resolveSettingsPath("sync"))
        assertEquals("privacy" to "sync",
            resolveSettingsPath("privacy/sync"))
        assertTrue(settingsLeaf("privacy", "sync") != null)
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
        assertEquals(160, CURRENT_VERSION_CODE)
        assertEquals("0.154.0",
            changelogEntries.first().version)
        assertEquals(160, changelogEntries.first().code)
    }
}
