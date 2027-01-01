package com.walhsys.foldduo

import com.walhsys.bookcore.BookCore
import com.walhsys.bookcore.sync.ECOSYSTEM_APPS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v235 — the pin build. Two sections:
 *
 * S-CORE — BookCore 0.18.1 (Registry
 * Amendment) re-vendored under the standing
 * fold-if-safe rule: Engine's amendment flips
 * AutoCore's Wallet row to syncService = true
 * (the Wallet hosts the full sync server half
 * since its own v0.1.23; the flag now tells
 * the truth and advertises the
 * Launcher-initiated direction). Every frozen
 * vector file is md5-identical to the 0.18.0
 * baseline except the securitycore roster
 * pins the amendment deliberately re-freezes
 * (Engine's record); the safety check from
 * this side is recorded in the HANDOVER.
 * The one behaviour-visible change forces
 * exactly one disclosed re-oracle outside
 * this file (V157Test's registry pin, which
 * split by row); the executed registry truth
 * is pinned here as well.
 *
 * S-A11Y — the rig sweep's F-1 (Place cards
 * step-2 disclosure "absent from the
 * accessibility tree") was folded in and
 * REFUTED on its own evidence before any
 * edit: the two disclosure call sites are
 * the identical plain-Text shape, and the
 * sweep's cited re-dump (pc-step2b.xml,
 * parsed with a real XML parser) carries
 * the step-2 text verbatim in the tree —
 * the first dump caught the block
 * uncomposed, and the text attribute is
 * single-quoted in the dump (its value
 * contains double quotes), which a naive
 * text=" scan reads as empty. No app code
 * changes; the parity pin below guards the
 * two sites against drifting apart. Full
 * record in the HANDOVER's S-A11Y section.
 *
 * S-GHOST — the ghost-mouth queue record
 * (launcher-ghost-mouth-removal-queued-
 * 2026-12-30) inventoried the shipped tree
 * by path-data grep BEFORE any edit, and the
 * inventory is the finding: the only
 * ghost-bearing artefacts in app/src/main
 * are the two launcher ICON files — the
 * named, ruled divergence (Barney: the icon
 * stands, NOT changed, silently or
 * otherwise; the monochrome layer is his
 * approved Variant C). Every in-app surface
 * carries NO ghost at all: the capsule has
 * no ghost mark, the DuoGlyph set has no
 * "ghost" kind, empty states ship the island
 * glyph, Settings/welcome the gear, About
 * its own mark. There is no in-app mouth to
 * remove. This section therefore PINS the
 * inventoried state at source level: the
 * mouth-arc signatures may occur ONLY in
 * the two icon files, no "ghost" DuoGlyph
 * kind may appear, and both icon files must
 * still carry their smile (the divergence
 * pinned as unaltered, not silently
 * edited). Honesty class: no behavioural
 * change; JVM-pinned. The rig leg is
 * not-applicable to a no-change section and
 * is named outstanding in the HANDOVER per
 * Barney's 20:25 rule — nothing here claims
 * rig verification.
 */
class V235Test {

    private fun mainRoot(): File {
        val roots = listOf(
            File("app/src/main"),
            File(System.getProperty("user.home") +
                "/workspace/fold-duo-v202/app/src/main"),
            File(System.getProperty("user.home") +
                "/workspace/book-launcher/app/src/main"))
        for (r in roots) {
            if (File(r, "res/drawable/" +
                "ic_launcher_foreground.xml").exists())
                return r
        }
        throw AssertionError("app/src/main not found")
    }

    private fun src(name: String): String {
        val f = File(mainRoot(),
            "java/com/walhsys/foldduo/$name")
        if (!f.exists())
            throw AssertionError("source not found: $name")
        return f.readText()
    }

    /** Byte-preserving read (signatures are
     *  ASCII; ISO-8859-1 keeps bytes 1:1 so a
     *  binary neighbour can never hide or
     *  fake a match through charset loss). */
    private fun textOf(f: File): String =
        String(f.readBytes(), Charsets.ISO_8859_1)

    private fun filesUnder(root: File): List<File> =
        root.walkTopDown().filter { it.isFile }
            .toList()

    private fun rel(root: File, f: File): String =
        f.relativeTo(root).path
            .replace(File.separatorChar, '/')

    // ---------- S-GHOST ----------

    /** The mouth-arc signatures, from the
     *  inventory: the foreground smile path
     *  start, the monochrome smile band start,
     *  and the ghost-body signature both icon
     *  files share. These are path DATA — the
     *  tree-wide guard, over all of
     *  app/src/main. */
    private val signatures = listOf(
        "M49.5,53.5",
        "48.50,54.33",
        "M54,29c-11.6,0")

    private val iconFiles = setOf(
        "res/drawable/ic_launcher_foreground.xml",
        "res/drawable/ic_launcher_monochrome.xml")

    @Test fun smileSignaturesOccurOnlyInTheTwoIconFiles() {
        val root = mainRoot()
        val all = filesUnder(root)
        for (sig in signatures) {
            val hits = all.filter { textOf(it).contains(sig) }
                .map { rel(root, it) }.toSet()
            assertTrue("signature '$sig' escaped the " +
                "icon files: $hits",
                hits.all { it in iconFiles })
            assertTrue("signature '$sig' vanished — " +
                "the pin must not silently pass on " +
                "an empty inventory", hits.isNotEmpty())
        }
        // The union: any file carrying ANY
        // path-data signature is one of the two
        // icon files, and both icon files carry
        // at least one signature (the divergence
        // is present, not deleted).
        val union = all.filter { f ->
            signatures.any { textOf(f).contains(it) } }
            .map { rel(root, it) }.toSet()
        assertEquals(iconFiles, union)
        // The token "smile" is an ARTWORK
        // marker — the foreground's
        // <!-- smile --> section comment and
        // the monochrome's knockout note — so
        // it is pinned over res/ (the artwork
        // tree), where both carriers live.
        // Prose mentions in code or changelog
        // are not artwork and are not this
        // guard's subject; path data above is
        // the tree-wide guard. (First seal run:
        // the unscoped token caught this
        // build's own changelog prose —
        // 1144/13 — and the pin was scoped to
        // its honest subject rather than the
        // prose being bent to suit the test.)
        val resRoot = File(root, "res")
        val tokenHits = filesUnder(resRoot)
            .filter { textOf(it).contains("smile") }
            .map { rel(root, it) }.toSet()
        assertEquals(iconFiles, tokenHits)
    }

    @Test fun iconFilesStillCarryTheirSmile() {
        val root = mainRoot()
        val fg = textOf(File(root,
            "res/drawable/ic_launcher_foreground.xml"))
        val mono = textOf(File(root,
            "res/drawable/ic_launcher_monochrome.xml"))
        // Foreground: the full smile arc and
        // its labelled section survive.
        assertTrue(fg.contains(
            "M49.5,53.5c1.4,1.7 3,2.5 4.5,2.5" +
            "s3.1,-0.8 4.5,-2.5"))
        assertTrue(fg.contains("<!-- smile -->"))
        // Monochrome: the Variant C evenOdd
        // knockout band survives.
        assertTrue(mono.contains("M48.50,54.33"))
        assertTrue(mono.contains("evenOdd"))
    }

    @Test fun noGhostDuoGlyphKindExists() {
        val icons = src("Icons.kt")
        // The DuoGlyph kind set is string
        // literals in a when; no "ghost" kind
        // exists (the shipped empty-state mark
        // is the island glyph, asserted here so
        // this test provably reads the set).
        assertFalse(icons.contains("\"ghost\""))
        assertTrue(icons.contains("\"island\""))
        assertTrue(icons.contains("\"gear\""))
        assertTrue(icons.contains("\"about\""))
    }

    // ---------- S-A11Y ----------

    @Test fun placeCardDisclosureStepsExposeTextIdentically() {
        val s = src("PlaceCardSettings.kt")
        // Both disclosure steps are plain
        // material3 Text calls — the exposure
        // path for a Compose Text's semantics
        // text is the call site itself. Step 1
        // (whose tree presence the sweep
        // confirmed) and step 2 must keep the
        // identical shape; neither may grow a
        // semantics-suppressing modifier.
        assertTrue(s.contains(
            "Text(tr(\"Boo(k) checks your location " +
            "on this phone only"))
        assertTrue(s.contains(
            "Text(tr(\"One more step: Boo(k) collects " +
            "location data to enable place cards"))
        assertFalse(s.contains("clearAndSetSemantics"))
        assertFalse(s.contains("invisibleToUser"))
        assertFalse(s.contains(".semantics"))
        assertFalse(s.contains("mergeDescendants"))
    }

    // ---------- S-CORE ----------

    // v238 (S-CORE-0200): re-oracled — core
    // 0.20.0, pinned against the final freeze
    // record scratch-0200-final-md5.txt;
    // renamed coreVersionIs0181 ->
    // coreVersionIs0200.
    @Test fun coreVersionIs0200() {
        assertEquals("0.20.0", BookCore.VERSION)
    }

    @Test fun walletRowSyncServiceTrueKeyboardStaysFalse() {
        assertEquals(5, ECOSYSTEM_APPS.size)
        val wallet = ECOSYSTEM_APPS.first {
            it.packageName == "com.walhsys.bookwallet" }
        val keyboard = ECOSYSTEM_APPS.first {
            it.packageName == "com.walhsys.bookkeyboard" }
        // 0.18.1 Registry Amendment: the Wallet
        // hosts the sync server half (its own
        // v0.1.23), so its row's flag is true;
        // the Keyboard hosts no such half and
        // its row stays honestly false.
        assertTrue(wallet.syncService)
        assertFalse(keyboard.syncService)
        assertEquals("com.walhsys.bookwallet.provider",
            wallet.providerAuthority)
    }

    // ---------- build pin ----------

    // v238: renamed from versionIs237 — same
    // current-build pin, same precedent,
    // disclosed in the v238 HANDOVER.
    // v240: renamed from versionIs239 — same
    // precedent, disclosed in the v240 HANDOVER.
    // v243: renamed from versionIs242 — same
    // precedent, disclosed in the v243 HANDOVER.
    @Test fun versionIs243() {
        assertEquals(249, CURRENT_VERSION_CODE)
        assertEquals("0.243.0",
            changelogEntries.first().version)
        assertEquals(249, changelogEntries.first().code)
    }
}
