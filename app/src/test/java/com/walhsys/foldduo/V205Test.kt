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
}
