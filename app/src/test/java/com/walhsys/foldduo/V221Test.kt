package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v221 executing tests — the build's ONE section
 * (S1, the Activity-level dispatch instrument).
 * The pure line builder executes here; the
 * dispatchTouchEvent overrides and the
 * logActivityDown glue are Android-bound
 * (MotionEvent, Activity dispatch — no Android
 * runtime in this harness), so they are pinned
 * structurally and LABELLED as pins, not
 * executions. The dispatch-level synchrony
 * itself, and the separation the instrument
 * exists to produce, are device-proven only —
 * stated in the HANDOVER in those words, not
 * papered over here.
 */
class V221Test {

    private fun mainSource(name: String): String {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        return java.io.File(dir, name).readText()
    }

    // ---------- S1: the line shape (executes) ----------

    /** The activity-down line, exact, for both
     *  hosts — the greppable shape the acceptance
     *  paste will be read against. Coordinates
     *  are window px; t is the event's eventTime. */
    @Test fun activityDownLineShapes() {
        assertEquals("activity-down host=main " +
            "x=640 y=900 t=123456789",
            activityDownLine("main", 640, 900,
                123456789L))
        assertEquals("activity-down host=search " +
            "x=347 y=510 t=42",
            activityDownLine("search", 347, 510, 42L))
        assertEquals("activity-down host=main " +
            "x=0 y=0 t=0",
            activityDownLine("main", 0, 0, 0L))
    }

    /** The new witness must read apart from every
     *  witness below it on sight: pairwise-distinct
     *  prefixes alongside the v220 sheet/row lines,
     *  and it carries host + position + time only —
     *  never content (§8). */
    @Test fun activityDownLineDistinguishable() {
        val shapes = listOf(
            activityDownLine("main", 1, 2, 3L),
            sheetDownLine(1, 2),
            rowDownLine("app", 1, 2),
            pressCancelLine("app"))
        val prefixes = shapes.map {
            it.substringBefore(' ') }
        assertEquals(prefixes.size,
            prefixes.toSet().size)
        assertEquals("activity-down", prefixes[0])
        assertFalse(activityDownLine("search", 3, 4, 5L)
            .contains("kind="))
    }

    // ---------- S1: the glue + overrides (PINS) ----------

    /** PIN, labelled as such — the glue is
     *  Android-bound and cannot execute in this
     *  harness. What the pin holds: logActivityDown
     *  exists beside the builder, gates on
     *  ACTION_DOWN / ACTION_POINTER_DOWN, reads
     *  the landing pointer (actionIndex) and emits
     *  through DiagLog — and BOTH hosts override
     *  dispatchTouchEvent to call it with their
     *  own host token and return super's result
     *  untouched (observation only, never
     *  consuming). */
    @Test fun activityDownWiringPins() {
        val diag = mainSource("DiagLog.kt")
        val glueSeg = diag.substring(
            diag.indexOf("fun logActivityDown"),
            diag.indexOf("fun capsuleContentWitnessDiagLine"))
        assertTrue(glueSeg.contains(
            "MotionEvent.ACTION_DOWN"))
        assertTrue(glueSeg.contains(
            "MotionEvent.ACTION_POINTER_DOWN"))
        assertTrue(glueSeg.contains("ev.actionIndex"))
        assertTrue(glueSeg.contains("activityDownLine("))
        assertTrue(glueSeg.contains("DiagLog.log("))

        val main = mainSource("MainActivity.kt")
        assertTrue(main.contains(
            "override fun dispatchTouchEvent("))
        assertTrue(main.contains(
            "logActivityDown(this, \"main\", ev)"))
        assertTrue(main.contains(
            "return super.dispatchTouchEvent(ev)"))

        val search = mainSource("SearchActivity.kt")
        assertTrue(search.contains(
            "override fun dispatchTouchEvent("))
        assertTrue(search.contains(
            "logActivityDown(this, \"search\", ev)"))
        assertTrue(search.contains(
            "return super.dispatchTouchEvent(ev)"))
    }
}
