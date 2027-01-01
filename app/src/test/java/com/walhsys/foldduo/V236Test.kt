package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v236 — the PlaceCard geofence registration
 * fix, S1: instrument + honest state.
 *
 * Governing record: the registration trace
 * (audits/launcher-placecard-geofence-
 * registration-trace-2026-12-30.md). The v233
 * fault, convicted there: reconcile's per-add
 * catch swallowed every failure with ZERO
 * logging in PlaceCardGeofence.kt; the
 * registered set persisted all-or-nothing on
 * one ok flag; the capability's registration
 * leg read a VOLATILE flag that started false
 * at every process start while the publish
 * heartbeat re-published that false as fresh.
 * A dead registration presented fully green.
 *
 * S1's pure neighbours are executed here; the
 * registration call itself is exercised on
 * the rig (S2/S3 in the HANDOVER) — the JVM
 * structurally cannot run a real
 * LocationManager, which is how the fault
 * shipped unexecuted in v232.
 */
class V236Test {

    private fun mainRoot(): File {
        val roots = listOf(
            File("app/src/main"),
            File(System.getProperty("user.home") +
                "/workspace/fold-duo-v202/app/src/main"))
        for (r in roots) if (r.exists()) return r
        throw AssertionError("app/src/main not found")
    }

    private fun src(name: String): String {
        val f = File(mainRoot(),
            "java/com/walhsys/foldduo/$name")
        if (!f.exists())
            throw AssertionError("source not found: $name")
        return f.readText()
    }

    /** Item 1: the persisted registered set
     *  parses as reconcile and the publisher
     *  read it — newline-joined ids, blanks and
     *  stray whitespace never become ids. */
    @Test fun registeredIdsParsePersistedSet() {
        assertEquals(emptySet<String>(),
            placeCardRegisteredIds(""))
        assertEquals(setOf("a"),
            placeCardRegisteredIds("a"))
        assertEquals(setOf("a", "b"),
            placeCardRegisteredIds("a\nb"))
        assertEquals(setOf("a", "b"),
            placeCardRegisteredIds("a\n\n b \n"))
    }

    /** Item 2: registration-live is persisted
     *  COVERAGE — the derivation that replaces
     *  the volatile flag. Empty desired is live
     *  (machinery ready); a partial persist is
     *  NOT live (one failed add can no longer
     *  read as health); extras don't hurt. */
    @Test fun registrationLiveIsPersistedCoverage() {
        assertTrue(placeCardRegistrationLive(
            emptySet(), emptySet()))
        assertTrue(placeCardRegistrationLive(
            emptySet(), setOf("a")))
        assertTrue(placeCardRegistrationLive(
            setOf("a", "b"), setOf("a", "b")))
        assertTrue(placeCardRegistrationLive(
            setOf("a"), setOf("a", "b")))
        assertFalse(placeCardRegistrationLive(
            setOf("a", "b"), setOf("a")))
        assertFalse(placeCardRegistrationLive(
            setOf("a"), emptySet()))
    }

    /** Item 3: the persisted reconcile outcome
     *  round-trips, and a hostile error text
     *  (pipes, newlines) is flattened so the
     *  record stays five fields on one line. */
    @Test fun reconcileOutcomeRoundTrips() {
        val clean = placeCardReconcileOutcome(
            1_700_000_000_000L, true, 2, 2, null)
        assertEquals(
            "1700000000000|1|2|2|", clean)
        val parsed =
            placeCardReconcileOutcomeFromString(clean)
        assertEquals(1_700_000_000_000L, parsed!!.atMs)
        assertTrue(parsed.ok)
        assertEquals(2, parsed.registered)
        assertEquals(2, parsed.desired)
        assertEquals("", parsed.error)
        val dirty = placeCardReconcileOutcome(
            5L, false, 1, 2,
            "java.lang.SecurityException: no|way\nout")
        val reparsed =
            placeCardReconcileOutcomeFromString(dirty)
        assertFalse(reparsed!!.ok)
        assertEquals(1, reparsed.registered)
        assertEquals(
            "java.lang.SecurityException: no way out",
            reparsed.error)
        assertNull(placeCardReconcileOutcomeFromString(""))
        assertNull(placeCardReconcileOutcomeFromString(
            "1|2|3"))
        assertNull(placeCardReconcileOutcomeFromString(
            "x|1|2|2|e"))
    }

    /** Item 4: the per-add failure line NAMES
     *  the exception — class and message
     *  verbatim. This is the line whose absence
     *  in v233 left the fault unnameable across
     *  three acceptance runs. */
    @Test fun addDiagLineNamesTheException() {
        val e = SecurityException(
            "Failed to add proximity alert")
        val line = placeCardAddDiagLine("rec1",
            false, e)
        assertTrue(line.contains("placecard-add FAILED"))
        assertTrue(line.contains("rec1"))
        assertTrue(line.contains(
            "java.lang.SecurityException"))
        assertTrue(line.contains(
            "Failed to add proximity alert"))
        assertEquals("placecard-add ok id=rec1",
            placeCardAddDiagLine("rec1", true, null))
        assertTrue(placeCardRemoveDiagLine("rec1",
            null).contains("placecard-remove ok"))
        assertTrue(placeCardRemoveDiagLine("rec1", e)
            .contains("java.lang.SecurityException"))
    }

    /** Item 5: the reconcile entry and closing
     *  lines carry the plan and the persisted
     *  result — desired/adds/removes up front,
     *  ok/persisted/desired (and the first
     *  error) at the close. */
    @Test fun reconcileDiagLinesCarryThePlan() {
        val entry = placeCardReconcileDiagLine(
            2, 2, 0, PlaceCardBackend.FRAMEWORK, true)
        assertTrue(entry.contains("desired=2"))
        assertTrue(entry.contains("adds=2"))
        assertTrue(entry.contains("removes=0"))
        assertTrue(entry.contains("lm=true"))
        val done = placeCardReconcileDoneDiagLine(
            false, 1, 2,
            "java.lang.SecurityException: denied")
        assertTrue(done.contains("ok=false"))
        assertTrue(done.contains("persisted=1"))
        assertTrue(done.contains("desired=2"))
        assertTrue(done.contains(
            "error=java.lang.SecurityException: denied"))
        assertFalse(placeCardReconcileDoneDiagLine(
            true, 2, 2, null).contains("error="))
    }

    /** Item 6: the capability line names every
     *  leg, so a capable=0 states WHICH leg is
     *  down instead of reading as a live
     *  negative answer (the trace's §4). */
    @Test fun capabilityDiagLineNamesEveryLeg() {
        val line = placeCardCapabilityDiagLine(
            enabled = true, fine = true,
            background = true, regLive = false,
            capable = false)
        assertTrue(line.contains("enabled=true"))
        assertTrue(line.contains("fine=true"))
        assertTrue(line.contains("background=true"))
        assertTrue(line.contains("regLive=false"))
        assertTrue(line.contains("capable=false"))
        assertTrue(placeCardCapabilityDiagLine(
            true, true, true, true, true)
            .contains("capable=true"))
    }

    /** Item 7 (source pin): the publisher no
     *  longer reads the volatile flag at all —
     *  the capability's registration leg is the
     *  persisted-set derivation. If a future
     *  edit reintroduces the flag read, this
     *  pin is the tripwire. */
    @Test fun publisherDerivesFromPersistedSets() {
        val launcher = src("PlaceCardLauncher.kt")
        assertFalse(launcher.contains(
            "lastRegistrationOk"))
        assertTrue(launcher.contains(
            "placeCardRegistrationLive"))
        assertTrue(launcher.contains(
            "placeCardCapabilityDiagLine"))
    }

    /** Item 8 (source pin): reconcile persists
     *  per-add (the store write sits inside the
     *  add loop's success path), names failures
     *  through the diag builders, and persists
     *  the cycle outcome. The all-or-nothing
     *  gate (`if (ok) store.placeCardRegistered`)
     *  must not return. */
    @Test fun reconcilePersistsPerAddAndNamesFailures() {
        val geo = src("PlaceCardGeofence.kt")
        assertTrue(geo.contains(
            "placeCardAddDiagLine(id,"))
        assertTrue(geo.contains(
            "placeCardReconcileOutcome("))
        assertFalse(geo.contains(
            "if (ok) store.placeCardRegistered"))
        // The instrument is DiagLog, the
        // department standard — the file that
        // shipped v233 with zero logging now
        // logs its plan, its adds and its close.
        assertTrue(geo.contains("DiagLog.log"))
        assertTrue(geo.contains(
            "placecard-trigger place="))
    }

    /** Item 9 (source pin): the Place cards
     *  page can say "not live" — the honesty
     *  state exists and is driven by the same
     *  persisted-set derivation, so a dead
     *  registration can never again present
     *  fully green behind "Showing" + "On". */
    @Test fun settingsPageCanSayNotLive() {
        val settings = src("PlaceCardSettings.kt")
        assertTrue(settings.contains(
            "placeCardRegistrationLive"))
        assertTrue(settings.contains(
            "Arrival alerts aren't on yet"))
    }

    /** Item 10 (source pin): S3 — the trigger
     *  PendingIntent is MUTABLE, and no
     *  PendingIntent.FLAG_IMMUTABLE survives in
     *  the geofence file. The rig named the
     *  fault verbatim (S2, 30 Dec):
     *  IllegalArgumentException "pending intent
     *  must be mutable" on every add — the
     *  platform fills in the proximity-entering
     *  extra, so an immutable intent is refused
     *  by construction. If a future edit
     *  "hardens" the flag back, registration
     *  dies silently again; this pin is the
     *  tripwire. */
    @Test fun triggerIntentIsMutable() {
        val geo = src("PlaceCardGeofence.kt")
        assertTrue(geo.contains(
            "PendingIntent.FLAG_MUTABLE"))
        assertFalse(geo.contains(
            "PendingIntent.FLAG_IMMUTABLE"))
    }

    /** Item 11: the standing version pin.
     *  v238: renamed from versionIs237 — same
     *  current-build pin, same precedent,
     *  disclosed in the v238 HANDOVER.
     *  v240: renamed from versionIs239 — same
     *  precedent, disclosed in the v240 HANDOVER.
     *  v243: renamed from versionIs242 — same
     *  precedent, disclosed in the v243 HANDOVER. */
    @Test fun versionIs243() {
        assertEquals(249, CURRENT_VERSION_CODE)
        assertEquals("0.243.0",
            changelogEntries.first().version)
        assertEquals(249,
            changelogEntries.first().code)
    }
}
