package com.walhsys.foldduo

import org.junit.Assert.*
import org.junit.Test

/**
 * v205: the overlay rewrite (design
 * capsule-overlay-rewrite-2026-12-25). Six
 * steps, one build; this file carries each
 * step's executing tests under its own section.
 *
 * Step 0 — the surface is named: one
 * CapsuleSurface behind the host contract, both
 * hosts compose it, CapsuleRoot is composed by
 * the surface ONLY (structural pin — the
 * design's harness proof (i), first half).
 * Step 1 — the phase shadow dies: the overlay
 * target is derived by ONE pure function from
 * IslandState.mode; no stored phase/expanded
 * mirror survives in the service.
 * Step 2 — the window applier: geometry is a
 * pure function of the host latch, applied at
 * exactly two beats; NO application while a
 * touch stream is active; reposts can never
 * reach the window (harness proof (ii)).
 * Step 3 — the machine is deleted; its race
 * guards (v188 double-settle, v161 dwell
 * re-arm, v44 crossing) live in the applier /
 * arbiter / derivation and are pinned here and
 * in the re-pointed V147/V160/V188/V199/V203
 * cases.
 * Step 4 — the touch proxy exists only for the
 * reply-typing span.
 * Step 5 — the dead geometry stack is buried.
 * Step 6 — a surviving window from an older
 * build can never silently render: the
 * render-time build-stamp check.
 *
 * What does NOT execute in this harness: the
 * Compose layout itself and the Android window
 * application (updateViewLayout) — the pure
 * applier's commands are what the service
 * applies, and they are what the sequence
 * tests read. Device acceptance is §50.
 */
class V205Test {

    private fun sourceDir(): java.io.File {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        return dir
    }

    private fun source(name: String): String =
        java.io.File(sourceDir(), name).readText()

    private fun occurrences(haystack: String,
                            needle: String): Int {
        var count = 0; var from = 0
        while (true) {
            val at = haystack.indexOf(needle, from)
            if (at < 0) return count
            count++; from = at + needle.length
        }
    }

    // ---- Step 0: one surface, named ----

    @Test fun bothHostsComposeTheOneSurface() {
        val surface = source("CapsuleSurface.kt")
        assertTrue(surface.contains(
            "fun CapsuleSurface("))
        assertTrue(surface.contains(
            "CapsuleRoot(prefs,"))
        assertTrue(source("MainActivity.kt")
            .contains("CapsuleSurface(prefs,"))
        assertTrue(source("IslandOverlay.kt")
            .contains("CapsuleSurface(prefs,"))
    }

    @Test fun noHostComposesCapsuleRootDirectly() {
        // The definition is "fun CapsuleRoot(" —
        // a call reads "CapsuleRoot(prefs,".
        // Exactly one call may exist in the whole
        // main source tree: inside the surface.
        var calls = 0
        sourceDir().listFiles()?.forEach { f ->
            if (f.name.endsWith(".kt"))
                calls += occurrences(f.readText(),
                    "CapsuleRoot(prefs,")
        }
        assertEquals(1, calls)
        assertEquals(1, occurrences(
            source("CapsuleSurface.kt"),
            "CapsuleRoot(prefs,"))
    }

    @Test fun settleConversionLivesInTheSurface() {
        val surface = source("CapsuleSurface.kt")
        // Squash passes through; the Morph settle
        // is the morph-running falling edge.
        assertTrue(surface.contains(
            "CapsuleSettleSource.Squash"))
        assertTrue(surface.contains(
            "CapsuleSettleSource.Morph"))
        assertTrue(surface.contains(
            "morphWasRunning && !running"))
        // The touch-stream output exists and is
        // fed by a non-consuming Initial-pass
        // observer.
        assertTrue(surface.contains(
            "onTouchStreamActive"))
        assertTrue(surface.contains(
            "PointerEventPass.Initial"))
        assertTrue(surface.contains(
            "requireUnconsumed = false"))
        // The service's own edge bookkeeping is
        // gone (it lives in the surface now).
        assertFalse(source("IslandOverlay.kt")
            .contains("morphWasRunning"))
    }

    // ---- Step 1: one representation of the mode ----

    @Test fun targetDerivationSemantics() {
        // No events / launcher foreground: hidden.
        assertEquals(CapsuleWindowKind.Hidden,
            overlayCapsuleTarget(hasEvents = false,
                launcherForeground = false,
                expanded = false, callActive = false,
                nowMs = 1_000L, showUntilMs = 0L))
        assertEquals(CapsuleWindowKind.Hidden,
            overlayCapsuleTarget(hasEvents = true,
                launcherForeground = true,
                expanded = false, callActive = false,
                nowMs = 1_000L, showUntilMs = 9_000L))
        // Expanded mode: the Expanded window.
        assertEquals(CapsuleWindowKind.Expanded,
            overlayCapsuleTarget(hasEvents = true,
                launcherForeground = false,
                expanded = true, callActive = false,
                nowMs = 1_000L, showUntilMs = 0L))
        // Ringing call, minimised mode: full
        // capsule kind (Mini — phase 1 without
        // the expanded mode).
        assertEquals(CapsuleWindowKind.Mini,
            overlayCapsuleTarget(hasEvents = true,
                launcherForeground = false,
                expanded = false, callActive = true,
                nowMs = 1_000L, showUntilMs = 0L))
        // Inside the show window: Mini; past it:
        // Pancake. On the Library surface the
        // pancake comes at the deadline too.
        assertEquals(CapsuleWindowKind.Mini,
            overlayCapsuleTarget(hasEvents = true,
                launcherForeground = false,
                expanded = false, callActive = false,
                nowMs = 1_000L, showUntilMs = 4_000L))
        assertEquals(CapsuleWindowKind.Pancake,
            overlayCapsuleTarget(hasEvents = true,
                launcherForeground = false,
                expanded = false, callActive = false,
                nowMs = 5_000L, showUntilMs = 4_000L))
        assertEquals(CapsuleWindowKind.Pancake,
            overlayCapsuleTarget(hasEvents = true,
                launcherForeground = false,
                expanded = false, callActive = false,
                nowMs = 5_000L, showUntilMs = 4_000L,
                libraryForeground = true))
    }

    @Test fun targetPhaseRoundTrip() {
        // The stored representation is the kind;
        // the legacy Int is a pure reading of it
        // and round-trips for every phase.
        for (phase in listOf(0, 1, 2))
            for (expanded in listOf(false, true))
                assertEquals(phase,
                    capsuleKindLegacyPhase(
                        capsuleWindowKindForPhase(
                            phase, expanded)))
        // And the target derivation IS the phase
        // derivation composed with the mapping —
        // one derivation, not two.
        for (expanded in listOf(false, true))
            for (call in listOf(false, true))
                assertEquals(
                    capsuleWindowKindForPhase(
                        overlayCapsulePhase(true, false,
                            expanded, call, 2_000L,
                            1_000L),
                        expanded),
                    overlayCapsuleTarget(true, false,
                        expanded, call, 2_000L, 1_000L))
    }

    @Test fun phaseShadowIsGone() {
        val overlay = source("IslandOverlay.kt")
        // No stored composition mirrors of the
        // mode, no stored phase int.
        assertFalse(overlay.contains("visual" +
            "Phase"))
        assertFalse(overlay.contains("visual" +
            "Expanded"))
        assertFalse(overlay.contains(
            "var overlayPhase"))
        // The one stored representation exists.
        assertTrue(overlay.contains(
            "var overlayTarget"))
        // The derivation lives in Island.kt.
        val island = source("Island.kt")
        assertTrue(island.contains(
            "fun overlayCapsuleTarget("))
        assertTrue(island.contains(
            "fun capsuleWindowKindForPhase("))
    }

    // ---- Step 2: the window applier ----

    private fun key(
            kind: CapsuleWindowKind,
            sheet: Boolean =
                kind == CapsuleWindowKind.Expanded,
            replying: Boolean = false,
            miniWidthDp: Float = 92f):
            CapsuleGeometryKey =
        CapsuleGeometryKey(kind, sheet, replying,
            miniWidthDp, 100, 400, 800, false, false)

    @Test fun applierExactlyTwoApplicationsPerExpandRetractCycle() {
        // Harness proof (ii), first half: an
        // expand -> retract episode issues
        // EXACTLY two geometry commands — the
        // grow in the flip beat and the shrink
        // at the earned landing — and nothing
        // in between, however the signals are
        // prodded.
        val a = CapsuleWindowApplier()
        assertNotNull(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        val vias = mutableListOf<String>()
        // Grow: applied in the flip beat itself,
        // before any driver report (the window
        // is full-size before the morph's first
        // frame).
        a.onTarget(key(CapsuleWindowKind.Expanded),
            "refresh")?.let { vias += it.via }
        // Retract demanded: the shrink is held.
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        // The wrong driver cannot settle it
        // (v188 ownership: Mini is the Morph's).
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Squash))
        // The Morph settle alone is not enough:
        // the landing gate needs the presented
        // frame too (v203, promoted).
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Morph))
        // The presented frame releases it.
        a.onLandingFramePresented()
            ?.let { vias += it.via }
        assertEquals(listOf("refresh", "landing"),
            vias)
        assertEquals(CapsuleWindowKind.Mini,
            a.applied)
        assertFalse(a.transitioning)
    }

    @Test fun applierLandingSignalsEitherOrder() {
        // Presented-first order (the born-
        // expanded fallback path): the frame
        // alone applies nothing; the settle
        // then releases in its own beat.
        val a = CapsuleWindowApplier()
        a.onTarget(key(CapsuleWindowKind.Mini),
            "refresh")
        a.onTarget(key(CapsuleWindowKind.Expanded),
            "refresh")
        a.onTarget(key(CapsuleWindowKind.Mini),
            "refresh")
        assertNull(a.onLandingFramePresented())
        val cmd = a.onDriverSettled(
            CapsuleSettleSource.Morph)
        assertNotNull(cmd)
        assertEquals("settle", cmd!!.via)
        assertEquals(CapsuleWindowKind.Mini,
            a.applied)
    }

    @Test fun applierRepostStormDuringTouchAppliesNothing() {
        // Harness proof (ii), second half: a
        // notification-repost storm re-deriving
        // the latch DURING an active touch
        // stream issues ZERO commands — the
        // Part B flap channel is closed. At
        // stream end, the current latch flushes
        // as exactly one command.
        val a = CapsuleWindowApplier()
        a.onTarget(key(CapsuleWindowKind.Mini),
            "refresh")
        a.onTarget(key(CapsuleWindowKind.Expanded),
            "refresh")
        assertNull(a.onTouchStreamActive(true))
        var issued = 0
        repeat(50) { i ->
            val kind = if (i % 2 == 0)
                CapsuleWindowKind.Expanded
            else CapsuleWindowKind.Mini
            if (a.onTarget(key(kind,
                    miniWidthDp = 92f + i),
                    "refresh") != null) issued++
            if (a.onDriverSettled(
                    CapsuleSettleSource.Morph)
                != null) issued++
            if (a.onLandingFramePresented()
                != null) issued++
        }
        assertEquals(0, issued)
        // End the storm on the Expanded latch,
        // stream still active: still nothing.
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Expanded,
                miniWidthDp = 200f), "refresh"))
        val flushed = a.onTouchStreamActive(false)
        assertNotNull(flushed)
        assertEquals("touch-end", flushed!!.via)
        assertEquals(200f, flushed.key.miniWidthDp)
        assertEquals(CapsuleWindowKind.Expanded,
            a.applied)
    }

    @Test fun applierUnearnedShrinkNeverFlushesAtTouchEnd() {
        // A shrink demanded mid-stream whose
        // driver has NOT settled must not apply
        // when the stream ends — the settle is
        // still owed; it applies when it lands.
        val a = CapsuleWindowApplier()
        a.onTarget(key(CapsuleWindowKind.Mini),
            "refresh")
        a.onTarget(key(CapsuleWindowKind.Expanded),
            "refresh")
        a.onTouchStreamActive(true)
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        assertNull(a.onTouchStreamActive(false))
        assertEquals(CapsuleWindowKind.Expanded,
            a.applied)
        // Settle + landing now earn it.
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Morph))
        assertNotNull(a.onLandingFramePresented())
        assertEquals(CapsuleWindowKind.Mini,
            a.applied)
    }

    @Test fun applierPancakeShrinkIsTheSquashsAlone() {
        // Mini -> Pancake: held for the Squash
        // settle; a Morph report is a no-op;
        // no landing gate on this segment; a
        // duplicate settle after the apply is
        // a no-op too (v188).
        val a = CapsuleWindowApplier()
        a.onTarget(key(CapsuleWindowKind.Mini),
            "refresh")
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Pancake), "refresh"))
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Morph))
        val cmd = a.onDriverSettled(
            CapsuleSettleSource.Squash)
        assertNotNull(cmd)
        assertEquals("settle", cmd!!.via)
        assertEquals(CapsuleWindowKind.Pancake,
            a.applied)
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Squash))
    }

    @Test fun applierReplySpanChangeAppliesInItsOwnBeat() {
        // The reply-typing span (sheet down,
        // same kind) is not a motion settle —
        // it applies immediately, in both
        // directions, no settle involved.
        val a = CapsuleWindowApplier()
        a.onTarget(key(CapsuleWindowKind.Mini),
            "refresh")
        a.onTarget(key(CapsuleWindowKind.Expanded),
            "refresh")
        val down = a.onTarget(key(
            CapsuleWindowKind.Expanded,
            sheet = false, replying = true),
            "refresh")
        assertNotNull(down)
        assertFalse(down!!.key.sheet)
        val up = a.onTarget(key(
            CapsuleWindowKind.Expanded), "refresh")
        assertNotNull(up)
        assertTrue(up!!.key.sheet)
        // An unchanged latch applies nothing.
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Expanded), "refresh"))
    }

    @Test fun applierTargetChangeResetsSettleAndGate() {
        // Interrupt mid-retract: a new target
        // resets the settle + gate episode, so
        // the first episode's signals can never
        // release the second episode's shrink.
        val a = CapsuleWindowApplier()
        a.onTarget(key(CapsuleWindowKind.Mini),
            "refresh")
        a.onTarget(key(CapsuleWindowKind.Expanded),
            "refresh")
        a.onTarget(key(CapsuleWindowKind.Mini),
            "refresh")
        // Driver completes for episode one...
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Morph))
        // ...but the user re-expands before the
        // landing frame. The window never
        // shrank, so there is nothing to apply —
        // and the episode change has reset the
        // gate, so the stale landing frame that
        // now arrives must not shrink anything.
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Expanded), "refresh"))
        assertNull(a.onLandingFramePresented())
        assertEquals(CapsuleWindowKind.Expanded,
            a.applied)
        // A fresh retract needs BOTH signals
        // again: the frame alone does nothing,
        // the settle then completes the gate
        // and applies in its own beat.
        a.onTarget(key(CapsuleWindowKind.Mini),
            "refresh")
        assertNull(a.onLandingFramePresented())
        assertNotNull(a.onDriverSettled(
            CapsuleSettleSource.Morph))
        assertEquals(CapsuleWindowKind.Mini,
            a.applied)
    }

    @Test fun applierIsTheOnlyWindowPath() {
        val overlay = source("IslandOverlay.kt")
        // The old funnel and the machine's
        // geometry role are gone from the host.
        assertFalse(overlay.contains(
            "fun set" + "Phase("))
        assertFalse(overlay.contains(
            "machine.goTo"))
        assertFalse(overlay.contains(
            "machine.settle"))
        assertTrue(overlay.contains(
            "windowApplier.onTarget("))
        assertTrue(overlay.contains(
            "private fun executeGeometry("))
    }

    // ---- Step 3: the machine is deleted ----

    @Test fun dwellArbiterReArmCannotPostpone() {
        // v161's guard, re-homed: re-arming the
        // same deadline+target returns the LIVE
        // token (a refresh storm cannot push
        // the deadline out); a different arm
        // supersedes it.
        val arbiter = CapsuleDwellArbiter()
        val token = arbiter.arm(5_000L,
            CapsuleWindowKind.Pancake)
        assertEquals(token, arbiter.arm(5_000L,
            CapsuleWindowKind.Pancake))
        assertTrue(arbiter.pending)
        val later = arbiter.arm(9_000L,
            CapsuleWindowKind.Pancake)
        assertTrue(later != token)
        assertNull(arbiter.due(token, 10_000L))
        assertEquals(CapsuleWindowKind.Pancake,
            arbiter.due(later, 9_000L))
    }

    @Test fun dwellArbiterInvalidationAndClear() {
        val arbiter = CapsuleDwellArbiter()
        val token = arbiter.arm(5_000L,
            CapsuleWindowKind.Pancake)
        arbiter.invalidate()
        assertNull(arbiter.due(token, 6_000L))
        assertFalse(arbiter.pending)
        val t2 = arbiter.arm(5_000L,
            CapsuleWindowKind.Pancake)
        arbiter.clear()
        assertNull(arbiter.due(t2, 6_000L))
        assertFalse(arbiter.pending)
    }

    // ---- Step 4: the proxy is reply-span only ----

    @Test fun proxyExistsOnlyForTheReplySpan() {
        // The proxy's lifecycle (window
        // add/remove) is Android-bound and does
        // NOT execute in this harness — what
        // executes here is the structural pin:
        // the parked predicate is gone, the
        // proxy is built by one function, its
        // presence is synced from refresh (the
        // reply flip's own route), and every
        // consumer treats it as optional.
        val overlay = source("IslandOverlay.kt")
        assertFalse(overlay.contains(
            "fun capsuleProxy" + "Parked("))
        assertTrue(overlay.contains(
            "fun buildProxyWindow("))
        assertTrue(overlay.contains(
            "fun syncProxyPresence()"))
        // Params are the plain exact rect now —
        // no parked branch remains in the
        // params builder.
        val params = overlay.substringAfter(
            "fun touchProxyParams(")
            .substringBefore("exactRectParams" +
                "(kind, phase, prefs)")
        assertFalse(params.contains("1, 1,"))
        // Birth: buildWindow creates the proxy
        // only when a reply is already in
        // progress.
        assertTrue(overlay.contains(
            ".replyEditing.value)\n" +
                "            buildProxyWindow" +
                "(view) else null"))
    }

    // ---- Step 5: the geometry stack is buried ----

    @Test fun geometryStackIsBuried() {
        val buried = listOf(
            "data class CapsuleWindow" +
                "Geometry",
            "fun capsuleWindowGeometry",
            "fun capsuleWindow" + "HoldActive",
            "const val CAPSULE_WINDOW" +
                "_HOLD_MS",
            "fun capsuleCalibration" + "Allowed",
            "fun capsuleFixedRoot",
            "fun capsuleVisualWindow" +
                "WidthPx",
            "fun capsuleFallbackWindow" +
                "DimsDp",
            "fun capsuleTouchable" + "RectDp",
            "fun capsuleRegion" + "FieldName",
            "fun capsuleOverlayRoot" +
                "OffsetXPx",
            "fun capsuleOverlayAnchor" +
                "EdgePx",
            "fun capsuleOverlayWindow" + "XPx",
            "fun capsuleProxyExpanded" +
                "HeightDp",
            "fun capsuleWindow" + "Kind(")
        sourceDir().listFiles()?.forEach { f ->
            if (f.name.endsWith(".kt")) {
                val text = f.readText()
                for (name in buried)
                    assertFalse(f.name + ": " + name,
                        text.contains(name))
            }
        }
        // The survivors the applier era still
        // uses — buried means the DRIVER stack,
        // not the live geometry readings.
        val overlay = source("IslandOverlay.kt")
        assertTrue(overlay.contains(
            "fun capsuleExactWindowDimsDp("))
        assertTrue(overlay.contains(
            "fun capsuleWindowIsSheet("))
        assertTrue(overlay.contains(
            "fun capsuleExplicitXPx("))
        assertTrue(overlay.contains(
            "fun capsuleVisualWindowSizePx("))
    }

    // ---- Step 6: the stale-window tooth ----

    @Test fun staleWindowsRebuildAtRenderTime() {
        // The pure predicate (pinned since
        // v176/v179): stale iff running AND the
        // persisted built stamp differs from
        // the installed version.
        assertTrue(IslandOverlayService
            .capsuleWindowsStale(true, 210, 211))
        assertFalse(IslandOverlayService
            .capsuleWindowsStale(true, 211, 211))
        assertFalse(IslandOverlayService
            .capsuleWindowsStale(false, 210, 211))
        // The tooth itself: refresh() — the
        // render-driving beat — checks BEFORE
        // any target/geometry work and rebuilds
        // in place. (The rebuild is Android-
        // bound and does not execute here; the
        // check's placement is the pin.)
        val overlay = source("IslandOverlay.kt")
        val refresh = overlay.substringAfter(
            "private fun refresh()")
            .substringBefore("val foreground =")
        assertTrue(refresh.contains(
            "if (windowsStale(this))"))
        assertTrue(refresh.contains(
            "rebuildWindows()"))
        assertTrue(refresh.indexOf(
            "windowsStale") < refresh.indexOf(
            "syncProxyPresence()"))
    }

    @Test fun machineIsDeletedEverywhere() {
        // Structural pin (design harness proof
        // (i), completed): no main source may
        // declare or instantiate the machine,
        // its state enum, or the state-based
        // settle/phase mappings.
        sourceDir().listFiles()?.forEach { f ->
            if (f.name.endsWith(".kt")) {
                val text = f.readText()
                assertFalse(f.name, text.contains(
                    "class CapsuleMotion" +
                        "Machine"))
                assertFalse(f.name, text.contains(
                    "CapsuleMotion" + "Machine("))
                assertFalse(f.name, text.contains(
                    "enum class CapsuleMotion" +
                        "State"))
                assertFalse(f.name, text.contains(
                    "fun capsuleMotion" +
                        "State("))
                assertFalse(f.name, text.contains(
                    "fun capsuleSettle" +
                        "Accepted("))
            }
        }
        // The host consumes the applier and the
        // arbiter instead.
        val overlay = source("IslandOverlay.kt")
        assertTrue(overlay.contains(
            "CapsuleDwellArbiter()"))
        assertFalse(overlay.contains(
            "armMachine" + "Dwell"))
    }
}
