package com.walhsys.foldduo
import com.walhsys.bookcore.sync.intentNetworkHeadline
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v195 (Launcher menu step): the Intent Engine menu
 *  follows the menu-IA blueprint Part 4, settings
 *  search indexes controls, and the first-run wizard
 *  is 4 steps.
 *  - intentEngineChildren: the five canonical
 *    children, exact order and labels.
 *  - intentPageForRequest + resolveSettingsPath:
 *    legacy Sync / Your data pointers land on the
 *    right child; the "coffee" deep link is gone
 *    (blueprint L10) while "support" still resolves;
 *    every pre-v195 legacy path resolves as before.
 *  - settingsControlIndex: every entry points at a
 *    real leaf, and the audit's unfindable controls
 *    (Undo, RSS, Reset dock, Taskbar handle,
 *    Background tint, hinge) are indexed.
 *  - intentNetworkHeadline: the one status
 *    vocabulary, all five words reachable.
 *  - WIZARD_TOTAL_STEPS == 4; Support leaf carries
 *    no "coffee" keyword. */
class V195Test {

    @Test fun intentChildrenCanonicalOrder() {
        assertEquals(
            listOf("learning", "network", "profile",
                "data", "wipe"),
            intentEngineChildren.map { it.id })
        assertEquals(
            listOf("For now & learning", "Intent Network",
                "Intent Profile", "Your data",
                "Privacy & wipe"),
            intentEngineChildren.map { it.title })
    }

    @Test fun intentPageForLegacyRequests() {
        assertEquals("network", intentPageForRequest("sync"))
        assertEquals("network",
            intentPageForRequest("privacy/sync"))
        assertEquals("data", intentPageForRequest("data"))
        assertEquals("data",
            intentPageForRequest("privacy/data"))
        assertNull(intentPageForRequest("privacy/intent"))
        assertNull(intentPageForRequest("intent"))
        assertNull(intentPageForRequest(null))
        assertNull(intentPageForRequest("root"))
    }

    @Test fun legacyPathsStillResolve() {
        assertEquals("privacy" to "intent",
            resolveSettingsPath("sync"))
        assertEquals("privacy" to "intent",
            resolveSettingsPath("data"))
        assertEquals("privacy" to "intent",
            resolveSettingsPath("privacy/sync"))
        assertEquals("privacy" to "intent",
            resolveSettingsPath("privacy/data"))
        assertEquals("privacy" to "intent",
            resolveSettingsPath("intent"))
        assertEquals("privacy" to "wipe",
            resolveSettingsPath("wipe"))
        assertEquals("privacy" to "locked",
            resolveSettingsPath("locked"))
        assertEquals("home" to "dock",
            resolveSettingsPath("dock"))
        assertEquals("library" to "hidden",
            resolveSettingsPath("hidden"))
        assertEquals("about" to "support",
            resolveSettingsPath("support"))
        assertEquals(null to null,
            resolveSettingsPath(null))
        assertEquals(null to null,
            resolveSettingsPath("root"))
    }

    @Test fun coffeeDeepLinkGoneSupportStays() {
        assertEquals(null to null,
            resolveSettingsPath("coffee"))
        val support = settingsLeaf("about", "support")
        assertNotNull(support)
        assertFalse(support!!.keywords.contains("coffee"))
        assertTrue(support.keywords.contains("support"))
    }

    @Test fun controlIndexPointsAtRealLeaves() {
        assertTrue(settingsControlIndex.size >= 40)
        for (c in settingsControlIndex) {
            assertNotNull("missing leaf for ${c.label}",
                settingsLeaf(c.top, c.leaf))
        }
    }

    @Test fun controlIndexCoversAuditUnfindables() {
        fun hit(q: String) = settingsControlIndex.any {
            it.label.lowercase().contains(q) ||
                it.keywords.contains(q) }
        assertTrue(hit("undo"))
        assertTrue(hit("rss"))
        assertTrue(hit("reset dock"))
        assertTrue(hit("taskbar handle"))
        assertTrue(hit("background tint"))
        assertTrue(hit("hinge"))
        assertTrue(hit("learning strength"))
        assertTrue(hit("update now"))
    }

    @Test fun headlineVocabulary() {
        assertEquals("Paused", intentNetworkHeadline(
            syncOn = false, autoOn = true,
            installedSiblings = 2,
            anyCouldntVerify = false, anyConnecting = false))
        assertEquals("Paused", intentNetworkHeadline(
            syncOn = true, autoOn = false,
            installedSiblings = 2,
            anyCouldntVerify = false, anyConnecting = false))
        assertEquals("No devices yet", intentNetworkHeadline(
            syncOn = true, autoOn = true,
            installedSiblings = 0,
            anyCouldntVerify = false, anyConnecting = false))
        assertEquals("Couldn't verify", intentNetworkHeadline(
            syncOn = true, autoOn = true,
            installedSiblings = 2,
            anyCouldntVerify = true, anyConnecting = true))
        assertEquals("Connecting…", intentNetworkHeadline(
            syncOn = true, autoOn = true,
            installedSiblings = 2,
            anyCouldntVerify = false, anyConnecting = true))
        assertEquals("Connected · live", intentNetworkHeadline(
            syncOn = true, autoOn = true,
            installedSiblings = 2,
            anyCouldntVerify = false, anyConnecting = false))
    }

    // v223: renamed from wizardIsFourSteps — the
    // wizard gains the cross-promo step (spec
    // §2a: after the capsule intro, before the
    // summary; shown once, "Not now" skips). The
    // pin records the new shape; disclosed in
    // the v223 HANDOVER.
    @Test fun wizardIsFiveSteps() {
        assertEquals(5, WIZARD_TOTAL_STEPS)
        assertEquals(3, WIZARD_PROMO_STEP)
    }

    @Test fun everyLeafHasPlainSentenceSubtitle() {
        // Blueprint 4.3: one plain sentence per section —
        // no leaf or top may carry an empty subtitle.
        for (top in settingsTree) {
            assertTrue(top.subtitle.isNotBlank())
            for (leaf in top.leaves)
                assertTrue("${top.id}/${leaf.id} subtitle",
                    leaf.subtitle.isNotBlank())
        }
        for (child in intentEngineChildren)
            assertTrue(child.subtitle.isNotBlank())
    }
}
