package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

/** v147 (Barney: animations not fixed, exactly
 *  as v146). Geometry proof: home anchors the
 *  capsule container to a fixed full-width
 *  root edge in every state; the overlay
 *  window changes width per state and was
 *  placed gravity RIGHT, so its anchor edge
 *  was width-dependent (flight + bounce).
 *  Explicit TOP|LEFT + x keeps the dock-side
 *  edge coordinate invariant at every width,
 *  both dock sides, including every
 *  intermediate morph/squash width. */
class V147Test {

    // Fold inner / cover / slab-ish widths px.
    private val displays = listOf(1812, 1080, 1440, 720)
    // Expanded full, container 380dp, mini
    // rail widths, pancake 36dp, undo widths,
    // and intermediate morph widths (px at
    // density ~2.6 and ~3.5 mixed on purpose:
    // invariance must hold for ANY width).
    private val widths = listOf(
        1812, 1080, 988, 760, 520, 380, 343,
        286, 234, 160, 120, 94, 72, 36, 1)

    @Test fun rightDockAnchorEdgeConstantAllWidths() {
        for (display in displays) {
            for (w in widths.filter { it <= display }) {
                assertEquals(
                    "display=$display width=$w",
                    display,
                    capsuleOverlayAnchorEdgePx(
                        display, w, islandLeft = false))
                assertEquals(display - w,
                    capsuleOverlayWindowXPx(
                        display, w, islandLeft = false))
            }
        }
    }

    @Test fun leftDockAnchorEdgeConstantAllWidths() {
        for (display in displays) {
            for (w in widths.filter { it <= display }) {
                assertEquals(0,
                    capsuleOverlayAnchorEdgePx(
                        display, w, islandLeft = true))
                assertEquals(0,
                    capsuleOverlayWindowXPx(
                        display, w, islandLeft = true))
            }
        }
    }

    @Test fun morphSequenceNeverMovesAnchorEdge() {
        // Expanded -> minimised -> pancake and
        // back, sampled through the morph: the
        // window is fixed full-display during
        // the expanded morph, fixed mini width
        // during the squash, and shrinks only
        // after settling — every step's anchor
        // edge is the same coordinate.
        val display = 1812
        val sequence = listOf(
            display,        // expanded window
            display,        // morph held full
            343,            // settled mini shrink
            343,            // squash held mini
            94,             // settled pancake
            343,            // summon growth
            display)        // expand growth
        for (left in listOf(false, true)) {
            val edges = sequence.map {
                capsuleOverlayAnchorEdgePx(
                    display, it, left) }
            assertTrue(edges.all {
                it == edges.first() })
            assertEquals(if (left) 0 else display,
                edges.first())
        }
    }

    @Test fun settledShrinkRemovesOnlyInwardArea() {
        // Right dock: shrinking full -> mini ->
        // pancake moves x inward (rightwards),
        // right edge fixed; the removed area is
        // entirely on the inward (left) side.
        val display = 1440
        val xs = listOf(display, 343, 94).map {
            capsuleOverlayWindowXPx(
                display, it, islandLeft = false) }
        assertEquals(listOf(0, display - 343,
            display - 94), xs)
        assertTrue(xs.zipWithNext().all {
            (a, b) -> b > a })
        // Left dock: x stays 0, removed area is
        // entirely on the inward (right) side.
        assertTrue(listOf(display, 343, 94).all {
            capsuleOverlayWindowXPx(
                display, it, islandLeft = true) == 0 })
    }

    @Test fun motionTokensMatchExistingValues() {
        // M1 invisible: token ladder is the
        // ladder the launcher already used.
        assertEquals(180, BookMotionTokens.DURATION_FAST)
        assertEquals(220, BookMotionTokens.DURATION_FADEIN)
        assertEquals(180, BookMotionTokens.DURATION_FADEOUT)
        assertEquals(260, BookMotionTokens.DURATION_MED)
        assertEquals(320, BookMotionTokens.DURATION_SHEET)
        assertEquals(340, BookMotionTokens.DURATION_SLOW)
        assertEquals(120,
            BookMotionTokens.DURATION_REDUCEDMOTIONMAX)
        assertEquals(BookMotionTokens.DURATION_MED,
            CAPSULE_MORPH_TWEEN_MS)
    }

    @Test fun motionPolicyMatchesA11yCollapse() {
        assertEquals(0, MotionPolicy.durationMs(260, 0f))
        assertEquals(260, MotionPolicy.durationMs(260, 1f))
        assertEquals(260, MotionPolicy.durationMs(260, 0.5f))
        assertTrue(MotionPolicy.reducedMotion(0f))
        assertEquals(
            a11yAnimationDurationMs(300, 0f),
            MotionPolicy.durationMs(300, 0f))
        assertEquals(
            a11yAnimationDurationMs(300, 1f),
            MotionPolicy.durationMs(300, 1f))
    }

    @Test fun deepSettingsBrightnessFirst() {
        val matches = describeDeepSettings(
            "i need my screen to be brighter")
        assertTrue(matches.isNotEmpty())
        assertEquals("brightness",
            matches.first().setting.id)
        assertEquals(
            android.provider.Settings
                .ACTION_DISPLAY_SETTINGS,
            matches.first().setting.androidAction)
    }

    @Test fun deepSettingsWifiBluetoothAccess() {
        assertEquals("wifi", describeDeepSettings(
            "connect to wifi").first().setting.id)
        assertEquals("bluetooth",
            describeDeepSettings(
                "connect my headphones")
                .first().setting.id)
        assertEquals("accessibility",
            describeDeepSettings(
                "make text bigger")
                .first().setting.id)
    }

    @Test fun deepSettingsBookLeavesIndexed() {
        val book = bookDeepSettings()
        assertTrue(book.isNotEmpty())
        assertTrue(book.all { it.route != null &&
            resolveSettingsPath(it.route)
                .first != null })
        val dock = describeDeepSettings(
            "move the dock to the left")
        assertTrue(dock.any {
            it.setting.route == "home/dock" })
    }

    @Test fun categoryOnlyAppsFilteredDown() {
        val user = Class.forName("sun.misc.Unsafe")
            .getDeclaredField("theUnsafe")
            .apply { isAccessible = true }.get(null)
            .let { unsafe ->
                unsafe.javaClass
                    .getMethod("allocateInstance",
                        Class::class.java)
                    .invoke(unsafe,
                        android.os.UserHandle::class.java)
                    as android.os.UserHandle }
        fun app(label: String, pkg: String,
                cat: String) = AppEntry(
            label, pkg, "$pkg.Main", user, cat, null)
        val apps = listOf(
            app("Wonderland", "com.samsung.wonderland",
                "Personalisation"),
            app("BenefitHub", "com.example.benefithub",
                "System"),
            app("Display Assistant",
                "com.example.displayassistant",
                "System"),
            app("Settings", "com.android.settings",
                "System"))
        val matches = describeSearchApps(apps,
            "i need my screen to be brighter")
        val labels = matches.map { it.app.label }
        assertTrue("Wonderland" !in labels)
        assertTrue("BenefitHub" !in labels)
        assertTrue(labels.isNotEmpty())
    }

    @Test fun versionAndChangelog() {
        // Version-agnostic (v148 bump): v147 entry
        // exists in history, current code >= 153.
        assertTrue(CURRENT_VERSION_CODE >= 153)
        assertTrue(changelogEntries.any {
            it.version == "0.147.0" && it.code == 153 })
    }

    @Test fun capsuleMachineOneDriverScript() {
        // M3: one driver, no double-play, shrink
        // only on accepted settle, dwell inside.
        // v205 (Step 3): RE-POINTED — the machine
        // is deleted; the script drives its two
        // heirs, the window applier (geometry)
        // and the dwell arbiter, through the
        // same sequence the host drives them.
        fun key(kind: CapsuleWindowKind) =
            CapsuleGeometryKey(kind,
                kind == CapsuleWindowKind.Expanded,
                false, 92f, 100, 400, 800, false,
                false)
        val a = CapsuleWindowApplier()
        assertNotNull(a.onTarget(key(
            CapsuleWindowKind.Expanded), "refresh"))
        assertEquals(CapsuleWindowKind.Expanded,
            a.applied) // growth immediate
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Expanded), "refresh"))
        // no double-play
        // Retract: window held expanded through
        // the morph; the squash report cannot
        // settle a minimised segment, and the
        // morph settle itself waits for the
        // landing (the v203 gate in the applier).
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        assertTrue(a.transitioning)
        assertEquals(CapsuleWindowKind.Expanded,
            a.applied)
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Squash))
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Morph))
        assertNotNull(a.onLandingFramePresented())
        assertEquals(CapsuleWindowKind.Mini,
            a.applied)
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Morph)) // once only
        // Dwell minimised -> pancake, token-guarded.
        val arbiter = CapsuleDwellArbiter()
        val token = arbiter.arm(10_000L,
            CapsuleWindowKind.Pancake)
        assertEquals(token, arbiter.arm(10_000L,
            CapsuleWindowKind.Pancake))
        assertNull(arbiter.due(token, 9_999L))
        assertEquals(CapsuleWindowKind.Pancake,
            arbiter.due(token, 10_000L))
        assertNull(arbiter.due(token, 11_000L))
        // The dwell's ask reaches the applier as
        // a pancake target (the host's refresh):
        // squash segment — morph report rejected,
        // window held mini until squash settles.
        assertEquals(CapsuleWindowKind.Mini,
            a.applied)
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Pancake), "refresh"))
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Morph))
        assertNotNull(a.onDriverSettled(
            CapsuleSettleSource.Squash))
        assertEquals(CapsuleWindowKind.Pancake,
            a.applied)
        // Interrupt/reverse cancels dwell: the
        // target change invalidates the token,
        // so a stale wakeup can never fire
        // after a summon.
        assertNotNull(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        val stale = arbiter.arm(20_000L,
            CapsuleWindowKind.Pancake)
        arbiter.invalidate()
        assertNotNull(a.onTarget(key(
            CapsuleWindowKind.Expanded), "refresh"))
        assertNull(arbiter.due(stale, 25_000L))
        assertEquals(CapsuleWindowKind.Expanded,
            a.target)
        // Hidden shrinks at once, no held window.
        assertNotNull(a.onTarget(key(
            CapsuleWindowKind.Hidden), "refresh"))
        assertEquals(CapsuleWindowKind.Hidden,
            a.applied)
        assertFalse(a.transitioning)
    }

    @Test fun expandedContainerWidthTidy() {
        // Card max 340 + inset 19, no slack;
        // For now footer shares the same width.
        assertEquals(359f,
            CAPSULE_EXPANDED_CONTAINER_WIDTH_DP,
            0.01f)
        val g = capsuleExpandedGeometry("right", 800)
        assertEquals(
            CAPSULE_EXPANDED_CONTAINER_WIDTH_DP,
            g.maxWidthDp + g.dockSideMarginDp,
            0.01f)
    }

    @Test fun intentBoostsDescribeRanking() {
        val user = Class.forName("sun.misc.Unsafe")
            .getDeclaredField("theUnsafe")
            .apply { isAccessible = true }.get(null)
            .let { unsafe ->
                unsafe.javaClass
                    .getMethod("allocateInstance",
                        Class::class.java)
                    .invoke(unsafe,
                        android.os.UserHandle::class.java)
                    as android.os.UserHandle }
        fun app(label: String, pkg: String) =
            AppEntry(label, pkg, "$pkg.Main", user,
                "Photography", null)
        val apps = listOf(
            app("Photo Editor A", "com.example.a"),
            app("Photo Editor B", "com.example.b"))
        val plain = describeSearchApps(apps,
            "edit my photos")
        assertEquals(2, plain.size)
        val boosted = describeSearchApps(apps,
            "edit my photos",
            intentBoosts = mapOf(
                "com.example.b" to 2000))
        assertEquals("com.example.b",
            boosted.first().app.packageName)
        // Don't suggest honoured in Best matches.
        val suppressed = describeSearchApps(apps,
            "edit my photos",
            suppressed = setOf("com.example.b"))
        assertEquals(listOf("com.example.a"),
            suppressed.map { it.app.packageName })
    }
}
