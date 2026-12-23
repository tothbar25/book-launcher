package com.walhsys.foldduo

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v146 (Barney videos 22 Dec 23:00): launcher
 *  retract perfect — expanded morphs once to
 *  minimised and stays. Overlay retract landed
 *  minimised then almost immediately pancaked,
 *  reading as a double animation. Root cause:
 *  automatic live retract set overlayPancaked
 *  with the mode flip, and plain minimise armed
 *  the dwell at the flip so the morph ate it.
 *  Now: one morph, full dwell from landing,
 *  one squash. Explicit swipe/long-press still
 *  pancakes immediately; ringing stays full;
 *  home proper never auto-pancakes. */
class V146Test {

    private fun call(ringing: Boolean = false) =
        IslandEvent(id = 1, appLabel = "Phone",
            pkg = "com.test.dialer", title = "Call",
            text = "", ongoing = true, key = "call1",
            isCall = true, callRinging = ringing)

    @After fun resetState() {
        IslandState.events.value = emptyList()
        IslandState.selectedKey.value = null
        IslandState.mode.value = CapsuleMode.Minimised
        IslandState.expandedByUser.value = false
        IslandState.autoMinimiseAtMs.value = 0L
        IslandState.overlayShowUntilMs.value = 0L
        IslandState.launcherLiveShowUntilMs.value = 0L
        IslandState.overlayPancaked.value = false
        IslandState.userPancaked.value = false
        IslandState.launcherForeground.value = false
        IslandState.libraryForeground.value = false
        IslandState.searchForeground.value = false
    }

    @Test fun dwellDeadlineStartsAtMorphLanding() {
        assertEquals(10_000L + CAPSULE_MORPH_TWEEN_MS +
            OVERLAY_AFTER_MINIMISE_MS,
            capsuleMinimisedDwellDeadlineMs(10_000L))
        // Full dwell remains after the morph ends.
        val deadline =
            capsuleMinimisedDwellDeadlineMs(0L)
        assertEquals(OVERLAY_AFTER_MINIMISE_MS,
            deadline - CAPSULE_MORPH_TWEEN_MS)
    }

    @Test fun autoLiveRetractOverAppsDwellsMinimised() {
        IslandState.events.value = listOf(call())
        IslandState.selectedKey.value = "call1"
        IslandState.mode.value = CapsuleMode.Expanded
        IslandState.launcherForeground.value = false
        val before = System.currentTimeMillis()
        IslandState.minimise(liveRetract = true)
        assertEquals(CapsuleMode.Minimised,
            IslandState.mode.value)
        assertFalse(IslandState.overlayPancaked.value)
        assertFalse(IslandState.userPancaked.value)
        val deadline = IslandState.overlayShowUntilMs.value
        assertTrue(deadline >= before +
            CAPSULE_MORPH_TWEEN_MS +
            OVERLAY_AFTER_MINIMISE_MS)
        // Minimised for the whole dwell, pancake
        // only at the deadline — one squash.
        assertEquals(1, overlayCapsulePhase(
            true, false, false, false,
            before + CAPSULE_MORPH_TWEEN_MS, deadline))
        assertEquals(1, overlayCapsulePhase(
            true, false, false, false,
            deadline - 1, deadline))
        assertEquals(2, overlayCapsulePhase(
            true, false, false, false,
            deadline, deadline))
    }

    @Test fun tapOutsideMinimiseDwellsFromLanding() {
        IslandState.events.value = listOf(call())
        IslandState.selectedKey.value = "call1"
        IslandState.mode.value = CapsuleMode.Expanded
        IslandState.launcherForeground.value = false
        val before = System.currentTimeMillis()
        IslandState.tapOutsideExpanded()
        assertFalse(IslandState.overlayPancaked.value)
        assertTrue(IslandState.overlayShowUntilMs.value >=
            before + CAPSULE_MORPH_TWEEN_MS +
            OVERLAY_AFTER_MINIMISE_MS)
    }

    @Test fun explicitSwipeStillPancakesImmediately() {
        IslandState.events.value = listOf(call())
        IslandState.selectedKey.value = "call1"
        IslandState.mode.value = CapsuleMode.Expanded
        IslandState.launcherForeground.value = false
        IslandState.swipeOutToPancake()
        assertTrue(IslandState.userPancaked.value)
        assertTrue(IslandState.overlayPancaked.value)
        assertEquals(0L, IslandState.overlayShowUntilMs.value)
    }

    @Test fun ringingStaysFullOnEveryPath() {
        IslandState.events.value = listOf(call(true))
        IslandState.selectedKey.value = "call1"
        IslandState.mode.value = CapsuleMode.Expanded
        IslandState.launcherForeground.value = false
        IslandState.minimise(liveRetract = true)
        assertFalse(IslandState.overlayPancaked.value)
        IslandState.swipeOutToPancake()
        assertFalse(IslandState.userPancaked.value)
        assertFalse(IslandState.overlayPancaked.value)
    }

    @Test fun homeProperAutoRetractArmsNoDeadline() {
        IslandState.events.value = listOf(call())
        IslandState.selectedKey.value = "call1"
        IslandState.mode.value = CapsuleMode.Expanded
        IslandState.launcherForeground.value = true
        IslandState.minimise(liveRetract = true)
        assertFalse(IslandState.overlayPancaked.value)
        assertEquals(0L, IslandState.overlayShowUntilMs.value)
        assertEquals(0L,
            IslandState.launcherLiveShowUntilMs.value)
    }

    @Test fun versionAtLeast146() {
        // Version-agnostic: exact pins cannot
        // survive the next bump (v140 lesson).
        assertTrue(CURRENT_VERSION_CODE >= 152)
        assertEquals(CURRENT_VERSION_CODE,
            changelogEntries.first().code)
    }
}

/** v146 describe-it search. */
class V146DescribeSearchTest {
    private val user: android.os.UserHandle by lazy {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val unsafe = unsafeClass
            .getDeclaredField("theUnsafe")
            .apply { isAccessible = true }.get(null)
        unsafeClass
            .getMethod("allocateInstance", Class::class.java)
            .invoke(unsafe,
                android.os.UserHandle::class.java)
            as android.os.UserHandle }

    private fun app(label: String, pkg: String,
                    cat: String) = AppEntry(
        label, pkg, "$pkg.Main", user, cat, null)

    @Test fun describesNeedWithoutExactName() {
        val apps = listOf(
            app("Gallery", "com.test.gallery",
                "Photography"),
            app("Messages", "com.test.messages",
                "Communication"),
            app("Clock", "com.test.clock",
                "Productivity"))
        val photos = describeSearchApps(
            apps, "edit my photos")
        assertEquals("Gallery",
            photos.first().app.label)
        assertEquals("photos", photos.first().concept.id)
        val wake = describeSearchApps(
            apps, "wake me up")
        assertEquals("Clock", wake.first().app.label)
        val msg = describeSearchApps(
            apps, "message someone")
        assertEquals("Messages", msg.first().app.label)
    }

    @Test fun typoTolerantConcepts() {
        assertTrue(describeConceptsFor("edit my phots")
            .any { it.id == "photos" })
        assertTrue(describeConceptsFor(
            "connect my headphons")
            .any { it.id == "bluetooth" })
        assertTrue(describeSettingsIds(
            "connect my headphones")
            .contains("bluetooth"))
    }

    @Test fun learnedChoiceLiftsApp() {
        val apps = listOf(
            app("Gallery", "com.test.gallery",
                "Photography"),
            app("Photos Editor", "com.test.editor",
                "Photography"))
        val learned = mapOf(
            "photos|com.test.gallery" to 5)
        val ranked = describeSearchApps(
            apps, "edit photos", learned)
        assertEquals("Gallery",
            ranked.first().app.label)
    }

    @Test fun categoryMatchesAndNoQueryNoMatch() {
        assertEquals(listOf("Photography"),
            describeCategoryMatches(
                listOf("Photography", "Games"),
                "edit my pictures"))
        assertTrue(describeSearchApps(
            emptyList(), "the app thing").isEmpty())
        assertTrue(describeConceptsFor("")
            .isEmpty())
    }

    @Test fun searchAppsMergesDescribeRanking() {
        val apps = listOf(
            app("Gallery", "com.test.gallery",
                "Photography"),
            app("Zebra", "com.test.zebra", "Games"))
        val ranked = searchApps(apps, "edit my photos")
        assertEquals("Gallery", ranked.first().label)
    }
}
