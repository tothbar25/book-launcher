package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v241 — S-CAPSULE-OBSERVER (the Library
 * header-band fault, Barney on v240): with the
 * capsule shown, the App Library's Edit and
 * Sort chips were dead in the launcher host in
 * every morph state. v240's 1B strip fix was
 * real but was not this cause.
 *
 * Rig conviction (built v240, placecard AVD,
 * 1 Jan): the in-window island container kills
 * the whole header band; taskbar host (no
 * container) works. Bisection inside the
 * container — observer detached / CapsuleRoot
 * root wraps width / CapsuleRoot children
 * skipped / EdgePancake skipped — convicted
 * the CapsuleSurface touch-stream observer:
 * the Initial-pass pointerInput on the surface
 * root Box (CapsuleSurface.kt), whose bounds
 * follow CapsuleRoot (full window width × the
 * capsule band in every non-expanded state).
 * Instrumented run on the fault configuration:
 * the observer logged the Edit tap's down at
 * the chip's exact coordinates (555,383) and
 * the chip's stock clickable never fired;
 * detaching the observer, or shrinking its
 * bounds off the chips, restored the chips,
 * reversibly. A "never consumes" observer is
 * not pointer-transparent in practice: its
 * gesture coroutine holding the Initial pass
 * over the band starves the Main-pass
 * clickables beneath it.
 *
 * The fix (ruling 1B generalised — the
 * container's non-content area must not hold
 * touches): the observer exists only to feed
 * onTouchStreamActive. The in-window host's
 * callback is a no-op by contract; the overlay
 * hosts consume the stream (their
 * MotionEngine gates on it) and their windows
 * are capsule-sized, which is why the fault
 * never appeared there. CapsuleSurface gains
 * hostConsumesTouchStream (default true); the
 * observer attaches only when the pure gate
 * [capsuleObserverParticipates] allows; the
 * in-window host passes false, so in that host
 * the surface contributes no hit-test node
 * outside the capsule's own content. The
 * expanded tap-outside catcher (expanded-only,
 * separately gated, acquitted on the rig),
 * CapsuleRoot, the squash and the summon are
 * untouched.
 *
 * These tests EXECUTE the gate's truth table
 * (including the recorded fault configuration)
 * and pin the wiring by source: the surface
 * gates on the gate, home passes false,
 * neither overlay call site passes false, and
 * the observer body and the catcher gate are
 * byte-identical to their pre-v241 selves.
 */
class V241Test {

    private fun src(name: String): String {
        val rel = "src/main/java/com/walhsys/" +
            "foldduo/$name"
        val a = File(rel)
        if (a.exists()) return a.readText()
        return File("app/$rel").readText()
    }

    // ---------- (1) the gate's truth table ----------

    @Test fun observerGateTruthTable() {
        // Consuming host, touch live: the
        // observer runs (the overlay hosts'
        // MotionEngine contract).
        assertTrue(capsuleObserverParticipates(
            hostConsumesTouchStream = true,
            suspendTouch = false))
        // The v222 sheet era detaches it in
        // every host, consuming or not.
        assertFalse(capsuleObserverParticipates(
            hostConsumesTouchStream = true,
            suspendTouch = true))
        assertFalse(capsuleObserverParticipates(
            hostConsumesTouchStream = false,
            suspendTouch = true))
        // The recorded fault configuration: the
        // in-window host (consumes nothing),
        // touch live, capsule shown over the
        // Library — the observer must NOT
        // participate.
        assertFalse(capsuleObserverParticipates(
            hostConsumesTouchStream = false,
            suspendTouch = false))
    }

    // ---------- (2) the wiring, pinned by source ----------

    @Test fun surfaceGatesObserverOnTheGate() {
        val s = src("CapsuleSurface.kt")
        assertTrue(s.contains(
            "fun capsuleObserverParticipates("))
        // The param exists with the consuming
        // default, so existing hosts are
        // unchanged unless they opt out.
        assertTrue(s.contains(
            "hostConsumesTouchStream: Boolean = true"))
        // The root Box's pointerInput is gated
        // on the pure gate, not on suspendTouch
        // alone (the pre-v241 shape).
        assertTrue(s.contains(
            "if (!capsuleObserverParticipates("))
        assertTrue(s.contains(
            "hostConsumesTouchStream, suspendTouch))"))
        // The observer body itself is the v221
        // one, untouched where it runs.
        assertTrue(s.contains(
            "awaitFirstDown(requireUnconsumed = false,"))
        assertTrue(s.contains("reportTouchStream(true)"))
    }

    @Test fun homeHostOptsOutOverlayHostsDoNot() {
        val main = src("MainActivity.kt")
        assertTrue(main.contains(
            "hostConsumesTouchStream = false"))
        // Home's touch-stream callback stays the
        // documented no-op — the opt-out's
        // premise.
        assertTrue(main.contains(
            "onTouchStreamActive = { },"))
        // Neither overlay call site opts out:
        // their MotionEngine consumes the
        // stream, so their observer stays.
        val overlay = src("IslandOverlay.kt")
        assertFalse(overlay.contains(
            "hostConsumesTouchStream = false"))
        assertTrue(overlay.contains(
            "onSurfaceTouchStream("))
    }

    @Test fun catcherAndCapsuleRootUntouched() {
        val main = src("MainActivity.kt")
        // The expanded-state tap-outside catcher
        // keeps its exact pre-v241 gate
        // (expanded, not reply-editing, touch
        // live) and its handler.
        assertTrue(main.contains(
            "if (expanded && !IslandState.replyEditing.value &&"))
        assertTrue(main.contains(
            "IslandState.tapOutsideExpanded()"))
        // CapsuleRoot's root sizing is NOT the
        // fix (arm 6 cured by shrinking the
        // observer's bounds, not by right —
        // the layout stays as settled).
        assertTrue(main.contains(
            "if (expanded) Modifier.fillMaxSize()"))
        assertTrue(main.contains(
            "else Modifier.fillMaxWidth())"))
    }

    // ---------- (3) the victim class, on record ----------

    @Test fun chipsAreStockClickables() {
        // The convicted victims use the stock
        // clickable — the fix removes the
        // starver, it does not re-arm the
        // victims (no chip was touched).
        val main = src("MainActivity.kt")
        assertTrue(main.contains(
            "DuoChip(\"Edit\", false)"))
        assertTrue(main.contains(
            ".clickable { onClick() }"))
        // v242: version asserts re-oracled
        // 247 -> 248 — this test carries the
        // seventh version pin, outside the six
        // standing files; the suite caught it,
        // disclosed in the v242 HANDOVER.
        // v243: re-oracled 248 -> 249 with the
        // six standing pins, disclosed in the
        // v243 HANDOVER.
        assertEquals(249, CURRENT_VERSION_CODE)
        assertEquals("0.243.0",
            changelogEntries.first().version)
        assertEquals(249, changelogEntries.first().code)
    }
}
