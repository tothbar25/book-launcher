package com.walhsys.foldduo

import org.junit.Assert.*
import org.junit.Test

/**
 * v206: ONE surgical addition — Settings ›
 * About & access › Share diagnostics. The
 * v205 geometry log (DiagLog) existed but
 * had no door: its only share path was the
 * safe screen's Share crash log, which
 * appears only after a crash. This build
 * surfaces the same composition in Settings
 * and changes nothing else (home frozen,
 * capsule/overlay untouched, log NOT
 * cleared or reset).
 *
 * What executes here: the REAL share-text
 * composition the button sends
 * (diagnosticsShareText — the shipped pure
 * function), the REAL settings tree /
 * path resolution / search index the row
 * lives in. What does NOT execute: the
 * Android share chooser itself — that path
 * is pinned by source below.
 */
class V206Test {

    private fun sourceDir(): java.io.File {
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        return dir
    }

    private fun source(name: String): String =
        java.io.File(sourceDir(), name).readText()

    // ---- The share text (executed) ----

    @Test fun shareTextMatchesSafeScreenComposition() {
        val tail = "[2026-12-25 23:49:01.000] overlay-geometry apply via=settle 10x10@0,0 -> 20x20@0,0 target=Mini applied=Mini sheet=false\n" +
            "[2026-12-25 23:49:02.000] overlay-geometry apply via=landing 20x20@0,0 -> 10x10@0,0 target=Mini applied=Mini sheet=false"
        val text = diagnosticsShareText("INTRO", tail)
        // Same shape as SafeActivity's share:
        // a header block, the v204 heading,
        // then the tail VERBATIM.
        assertEquals(
            "INTRO\n\n--- Diagnostics (v204) ---\n" + tail,
            text)
    }

    @Test fun shareTextBlankTailReadsNoEntries() {
        assertEquals(
            "INTRO\n\n--- Diagnostics (v204) ---\n(no entries)",
            diagnosticsShareText("INTRO", ""))
        assertEquals(
            "INTRO\n\n--- Diagnostics (v204) ---\n(no entries)",
            diagnosticsShareText("INTRO", "   "))
    }

    // ---- The row lives in the real tree ----

    @Test fun diagnosticsLeafExistsInAbout() {
        val leaf = settingsLeaf("about", "diagnostics")
        assertNotNull(leaf)
        assertEquals("Share diagnostics", leaf!!.title)
        assertTrue(leaf.subtitle.isNotBlank())
        assertEquals("about", leaf.glyph)
    }

    @Test fun diagnosticsPathResolves() {
        assertEquals("about" to "diagnostics",
            resolveSettingsPath("diagnostics"))
    }

    @Test fun diagnosticsInSearchIndex() {
        assertTrue(settingsControlIndex.any {
            it.top == "about" && it.leaf == "diagnostics" })
    }

    // ---- The Settings surface (source-pinned) ----

    @Test fun settingsCardSharesDiagLogTail() {
        val main = source("MainActivity.kt")
        val block = main.substringAfter(
            "if (section == \"about\" && sub == \"diagnostics\")")
            .substringBefore("resetUnitForLeaf")
        assertTrue(block.contains("diagnosticsShareText("))
        assertTrue(block.contains("DiagLog.recent(context)"))
        assertTrue(block.contains("Intent.ACTION_SEND"))
        assertTrue(block.contains("Intent.createChooser("))
        // Never-throw discipline (DiagLog's own
        // contract): the tap handler is guarded.
        assertTrue(block.contains("catch (e: Throwable)"))
    }

    @Test fun buildDoesNotClearTheLog() {
        // v206 must NOT clear or reset the
        // on-device DiagLog: the v205 session
        // entries are the §54 evidence and
        // filesDir persists across install-over.
        // No main source may delete/truncate the
        // diag file outside DiagLog's own cap.
        val diag = source("DiagLog.kt")
        assertFalse(diag.contains(".delete()"))
        assertFalse(diag.contains("deleteRecursively"))
        val main = source("MainActivity.kt")
        assertFalse(main.contains("diag-log"))
    }
}
