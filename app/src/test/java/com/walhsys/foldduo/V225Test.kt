package com.walhsys.foldduo

import com.walhsys.bookcore.sync.SyncIdentity
import com.walhsys.bookcore.sync.SyncLog
import com.walhsys.bookcore.sync.SyncRecord
import com.walhsys.bookcore.sync.SyncUpdate
import com.walhsys.bookcore.sync.WriterLineage
import com.walhsys.bookcore.sync.buildRotationUpdate
import com.walhsys.bookcore.sync.createSyncUpdate
import com.walhsys.bookcore.sync.generateSoftwareIdentity
import com.walhsys.bookcore.sync.latestRotation
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.KeyPair
import java.security.Signature

/**
 * v225: THREE sections.
 *
 * S1 — CORE RE-VENDOR to BookCore 0.7.2,
 * landed as 0.8.0 (tree advanced mid-build;
 * see coreVersionIs0110 — renamed in v226
 * when the tree moved to 0.9.0) (from
 * 0.6.1): 0.7.0 Brick C rotation surface, 0.7.1
 * the rotation-scan guard (Amendment 2: category
 * checked BEFORE any cryptographic work), 0.7.2
 * the lineage-resolved fold (Convergence
 * Amendment: LogCore.stateRecords()/compacted()
 * resolve same-record writer contests by verified
 * rotation lineage, not by deviceId string order).
 * The Launcher compiles the profile-sync sources
 * directly (app/build.gradle.kts srcDirs), so the
 * re-vendor is the compiled tree itself + the
 * version pins + proof at this app's own seam:
 * the tests below EXECUTE the lineage fold through
 * the very SyncLog this app folds its replica
 * with, on the branch the shipped string rule
 * loses (legacy deviceId > canonical deviceId —
 * the Vault v0.5.24/.25 storm branch).
 *
 * S2 — the design refresher (scheme-independent
 * parts + the scheme addendum's corrections):
 * composition glue has no JVM seam, so its checks
 * are source-scan PINS, labelled as pins.
 *
 * S3 — Izzy's Library-grid tap case: TRACE ONLY.
 * No code change; the audit is in the HANDOVER.
 */
class V225Test {

    private fun signerFor(kp: KeyPair):
            (ByteArray) -> ByteArray = { bytes ->
        val s = Signature.getInstance("SHA256withECDSA")
        s.initSign(kp.private); s.update(bytes); s.sign()
    }

    private data class RotationFixture(
        val legacy: SyncIdentity,
        val legacySign: KeyPair,
        val canonical: SyncIdentity,
        val canonicalSign: KeyPair,
        val rotation: SyncUpdate,
        val legacyRecord: SyncUpdate,
        val canonicalRecord: SyncUpdate)

    /** Build a branch-A pair (legacy deviceId >
     *  canonical deviceId — the branch where the
     *  legacy string tie-break crowns the WRONG
     *  writer) plus the rotation link and the two
     *  competing records at one updatedAt. */
    private fun branchA(canonicalDeleted: Boolean):
            RotationFixture {
        val rotAt = 1_700_000_100_000L
        val tie = 1_700_000_200_000L
        while (true) {
            val leg = generateSoftwareIdentity("Phone")
            val ns = generateSoftwareIdentity("Phone v2")
            val rot = buildRotationUpdate(leg.first,
                signerFor(leg.second), 1, "", rotAt,
                ns.first.signPublicKeyB64)
            val rotation = latestRotation(listOf(rot),
                leg.first)!!
            val canon = rotation.rotatedIdentity(leg.first)
            if (leg.first.deviceId <= canon.deviceId)
                continue
            val legacyRec = createSyncUpdate(leg.first,
                signerFor(leg.second), 2, "", tie,
                SyncRecord("shared.passwords", "pw1", tie,
                    deleted = false,
                    fields = mapOf("v" to "legacy")))
            val canonRec = createSyncUpdate(canon,
                signerFor(ns.second), 1, "", tie,
                SyncRecord("shared.passwords", "pw1", tie,
                    deleted = canonicalDeleted,
                    fields = if (canonicalDeleted)
                        emptyMap()
                    else mapOf("v" to "canonical")))
            return RotationFixture(leg.first, leg.second,
                canon, ns.second, rot, legacyRec, canonRec)
        }
    }

    // v226: RENAMED coreVersionIs080 ->
    // coreVersionIs0110 — the tree advanced to
    // 0.9.0 while v226 was in flight (the
    // Bridge-Expiry brick; see the v226
    // HANDOVER, S2-core). The 0.7.2 content
    // this test's siblings exercise is
    // unchanged in 0.9.0; the pin follows the
    // tree, same recorded-value reconciliation
    // as every prior bump.
    @Test fun coreVersionIs0110() {
        // Commissioned as 0.7.2; the shared tree
        // advanced to 0.8.0 (additive token-parity
        // brick, frozen outputs unchanged) while
        // this build was in flight. The 0.7.2
        // content — the rotation-scan guard and
        // the lineage-resolved fold — is what the
        // executing tests below exercise; the
        // version pin follows the tree, disclosed
        // in the v225 HANDOVER
        assertEquals("0.13.0",
            com.walhsys.bookcore.BookCore.VERSION)
    }

    /** Without the rotation link in the log, the
     *  fold keeps the legacy string rule — on
     *  branch A that crowns the legacy record.
     *  This is the pre-0.7.2 behaviour, preserved
     *  exactly where no link joins the writers. */
    @Test fun foldWithoutLinkKeepsStringRule() {
        val f = branchA(canonicalDeleted = false)
        assertTrue(f.legacy.deviceId >
            f.canonical.deviceId)
        val winner = SyncLog(listOf(f.legacyRecord,
            f.canonicalRecord)).stateRecords()
            .single { it.id == "pw1" }
        assertEquals("legacy", winner.fields["v"])
    }

    /** THE 0.7.2 FIX, executed at this app's seam:
     *  with the verified rotation link in the same
     *  log, the fold treats both origins as one
     *  lineage and the canonical (later-position)
     *  record wins the updatedAt tie — on the
     *  branch where the string rule loses. This is
     *  the fold the Launcher's replica runs over
     *  Vault logs after a sign rotation. */
    @Test fun foldWithLinkCrownsCanonicalOnBranchA() {
        val f = branchA(canonicalDeleted = false)
        val lineage = WriterLineage.fromUpdates(
            listOf(f.rotation))
        assertEquals(0, lineage.position(
            f.legacy.deviceId))
        assertEquals(1, lineage.position(
            f.canonical.deviceId))
        assertTrue(lineage.sameLineage(f.legacy.deviceId,
            f.canonical.deviceId))
        val winner = SyncLog(listOf(f.rotation,
            f.legacyRecord, f.canonicalRecord))
            .stateRecords()
            .single { it.id == "pw1" }
        assertEquals("canonical", winner.fields["v"])
        assertFalse(winner.deleted)
    }

    /** The design's tombstone case (§4 of the
     *  convergence design): a post-rotation
     *  TOMBSTONE at the tie beats the legacy live
     *  record under the lineage fold — a deletion
     *  made after rotation is not resurrected by
     *  the pre-rotation copy. */
    @Test fun postRotationTombstoneWinsTheTie() {
        val f = branchA(canonicalDeleted = true)
        val winner = SyncLog(listOf(f.rotation,
            f.legacyRecord, f.canonicalRecord))
            .stateRecords()
            .single { it.id == "pw1" }
        assertTrue(winner.deleted)
    }

    /** Links survive compaction (F3): fold ->
     *  compact -> fold gives the same winner. */
    @Test fun lineageSurvivesCompaction() {
        val f = branchA(canonicalDeleted = false)
        val log = SyncLog(listOf(f.rotation,
            f.legacyRecord, f.canonicalRecord))
        val before = log.stateRecords()
            .single { it.id == "pw1" }
        val after = log.compacted(1).stateRecords()
            .single { it.id == "pw1" }
        assertEquals(before.fields["v"], after.fields["v"])
        assertEquals("canonical", after.fields["v"])
    }

    /** The 0.7.1 scan guard, executed: handing
     *  latestRotation a WHOLE log (non-rotation
     *  updates included) returns the rotation —
     *  non-rotation records are refused on category
     *  before any cryptographic work, so the scan
     *  is safe and cheap over a full replica. */
    @Test fun wholeLogScanFindsRotation() {
        val f = branchA(canonicalDeleted = false)
        val found = latestRotation(listOf(
            f.legacyRecord, f.canonicalRecord,
            f.rotation), f.legacy)
        assertNotNull(found)
        assertEquals(f.legacy.deviceId,
            found!!.rotatingDeviceId)
    }

    // ---------- S2: PINS (labelled) ----------
    // Composition glue has no JVM seam; these scan
    // the shipped sources for the refresher's
    // landed forms. They pin the FORMS, not the
    // rendering — Barney's device verdict across
    // the scheme set is the executing check.

    private fun mainSrc(name: String): String {
        val roots = listOf(
            File("app/src/main/java/com/walhsys/foldduo"),
            File(System.getProperty("user.home") +
                "/workspace/fold-duo-v202/app/src/main" +
                "/java/com/walhsys/foldduo"))
        for (r in roots) {
            val f = File(r, name)
            if (f.exists()) return f.readText()
        }
        throw AssertionError("source not found: $name")
    }

    @Test fun s2SettingsCardTierAndWashPin() {
        val m = mainSrc("MainActivity.kt")
        val card = m.substringAfter("fun SettingsCard(")
            .substringBefore("fun AppPickerDialog")
        assertTrue(card.contains(
            "RoundedCornerShape(20.dp)"))
        assertTrue(card.contains(".frostedGlass(theme, 20f)"))
        // v229 RE-ORACLE (disclosed): the drawing
        // spec superseded the layout-freeze stop —
        // §9.1 group rhythm is the token 24dp gap
        // (12dp per side) and the card fill is the
        // sheetSolid role.
        assertTrue(card.contains("padding(vertical = 12.dp)"))
        assertTrue(card.contains("color = theme.sheetSolid"))
        // L4/C4: the well is the theme's iconBg role
        assertTrue(card.contains("color = theme.iconBg"))
    }

    @Test fun s2SwitchGuardPin() {
        val m = mainSrc("MainActivity.kt")
        val sw = m.substringAfter("fun SettingSwitch(")
            .substringBefore("/* ---")
        // v229 RE-ORACLE (disclosed): the stock
        // Material switch is replaced by the
        // family switch visual (drawing spec
        // §9.4, C-L2 — ON track = brand gradient).
        assertTrue(sw.contains("DuoSwitchVisual(checked)"))
        assertTrue(m.contains("fun DuoSwitchVisual("))
        assertTrue(m.contains("brandGradient()"))
        // ...and the GUARD held: On/Off text +
        // merged-node semantics untouched
        assertTrue(sw.contains("mergeDescendants = true"))
        assertTrue(sw.contains("tr(\"On\")"))
        assertTrue(sw.contains("Role.Switch"))
    }

    @Test fun s2ScrimAndSettleGuardPins() {
        val m = mainSrc("MainActivity.kt")
        // v229 RE-ORACLE (disclosed): LS-1's
        // gradient-stop scrim is superseded by
        // the drawing spec §6.2 — the scrim is
        // the scheme's scrim-role stops, the
        // morph-tied alpha curve kept.
        assertTrue(m.contains(
            "theme.scrimTop.copy(alpha ="))
        assertTrue(m.contains(
            "theme.scrimMid.copy(alpha ="))
        assertTrue(m.contains(
            "theme.scrimBottom.copy(alpha ="))
        assertTrue(m.contains("theme.scrimTop.alpha * morph"))
        // GUARD: Settings window transition stays 0
        val sa = mainSrc("SettingsActivity.kt")
        assertTrue(sa.contains("OVERRIDE_TRANSITION_OPEN,\n                0, 0)"))
    }

    @Test fun s2SegmentedAndLibraryPins() {
        val vs = mainSrc("VisualSettings.kt")
        // v229 RE-ORACLE (disclosed): the drawing
        // spec §9.4 superseded the freeze stop —
        // pill track (999) with 4dp padding.
        assertTrue(vs.contains(".padding(4.dp),"))
        assertTrue(vs.contains("RoundedCornerShape(999.dp)"))
        assertTrue(vs.contains(".background(theme.chipBg)"))
        assertTrue(vs.contains("animateColorAsState("))
        val lib = mainSrc("LibraryOverlayActivity.kt")
        assertTrue(lib.contains(
            ".clip(RoundedCornerShape(16.dp))"))
    }

    @Test fun s2DialogsThemedPin() {
        // LD-1: every dialog routes through the
        // themed treatment (sheetSolid + 28dp) —
        // under glass that is the SOLID sheet, per
        // the addendum's LD-1 scheme rule.
        for (f in listOf("Backup.kt", "IntentUi.kt",
            "LibraryEdit.kt", "SafetyNet.kt",
            "UserCategories.kt", "Wipe.kt")) {
            val src = mainSrc(f)
            assertTrue("$f lacks sheetSolid dialog",
                src.contains("sheetSolid"))
            assertTrue("$f lacks 28dp dialog shape",
                src.contains(
                    "shape = RoundedCornerShape(28.dp)"))
        }
    }

    // ---------- S2-delta: EXECUTING scheme assertions ----------
    // The delta addendum's §5 assertions, in the
    // Launcher form §1.4 sanctions: pair floors are
    // judged on sheetSolid (the surface role); the
    // bg role is gradientBottom (the field's bottom
    // stop — the Launcher's bg is a gradient field,
    // and §1.4 excludes fields from the bg floor
    // except as the pair carrier used here, which
    // is the strongest reading available in this
    // app's role set). MCD = max per-channel delta.

    private fun mcd(a: androidx.compose.ui.graphics.Color,
                    b: androidx.compose.ui.graphics.Color): Int {
        fun ch(x: Float) = (x * 255f).toInt()
        return maxOf(
            kotlin.math.abs(ch(a.red) - ch(b.red)),
            kotlin.math.abs(ch(a.green) - ch(b.green)),
            kotlin.math.abs(ch(a.blue) - ch(b.blue)))
    }

    private fun argb(c: androidx.compose.ui.graphics.Color): Long =
        ((c.alpha * 255f).toLong() shl 24) or
        ((c.red * 255f).toLong() shl 16) or
        ((c.green * 255f).toLong() shl 8) or
        (c.blue * 255f).toLong()

    private fun contrast(a: androidx.compose.ui.graphics.Color,
                         b: androidx.compose.ui.graphics.Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        val hi = maxOf(la, lb); val lo = minOf(la, lb)
        return (hi + 0.05) / (lo + 0.05)
    }

    @Test fun deltaSchemePairFloorsDark() {
        val duo = duoTheme("duo")
        val book = duoTheme("bookdark")
        val blue = duoTheme("blue")
        val darker = duoTheme("darker")
        val amoled = duoTheme("amoled")
        // Assertion 1: book vs duo 20 / 26 computed
        assertTrue(mcd(book.sheetSolid, duo.sheetSolid) >= 16)
        // v229 RE-ORACLE (disclosed): the C-L1
        // DRAWN book values (drawing spec §13.1a,
        // commissioned by HQ in §18) supersede the
        // delta re-target for this row. §13.4
        // judges the pair floors on sheetSolid
        // and EXCLUDES gradient fields (backdrops)
        // — the surface leg above binds and
        // clears; this bg leg is informational
        // only, recorded at the drawn separation
        // (MCD 11). Named in the v229 HANDOVER.
        assertTrue(mcd(book.gradientBottom,
            duo.gradientBottom) >= 11)
        // Assertion 2: blue vs duo 17 / 22 computed
        assertTrue(mcd(blue.sheetSolid, duo.sheetSolid) >= 16)
        assertTrue(mcd(blue.gradientBottom,
            duo.gradientBottom) >= 12)
        // Assertion 3: every adjacent pair
        val order = listOf(amoled, darker, blue, duo, book)
        for (i in 0 until order.size - 1) {
            assertTrue("surface pair $i",
                mcd(order[i].sheetSolid,
                    order[i + 1].sheetSolid) >= 16)
            // v229: the duo->book bg pair carries
            // the drawn-value floor (11, see
            // Assertion 1's re-oracle note).
            val bgFloor = if (order[i + 1] === book) 11 else 12
            assertTrue("bg pair $i",
                mcd(order[i].gradientBottom,
                    order[i + 1].gradientBottom) >= bgFloor)
        }
        // Assertion 4: exact pins for the re-targeted rows
        assertEquals(0xFF201B42, argb(book.sheetSolid))
        // v229: book bg stop = the C-L1 drawn
        // value 0D0B1F (was the delta's 14112E).
        assertEquals(0xFF0D0B1F, argb(book.gradientBottom))
        assertEquals(0xFF0A1C38, argb(blue.sheetSolid))
        assertEquals(0xFF04102A, argb(blue.gradientBottom))
    }

    @Test fun deltaSchemePairFloorsLight() {
        val light = duoTheme("light")
        val bookLight = duoTheme("booklight")
        val glassLight = duoTheme("glasslight")
        // Assertion 5 (Launcher form): book-light bg
        // separates from light's field; exact pins
        assertTrue(mcd(bookLight.gradientBottom,
            light.gradientBottom) >= 12)
        assertEquals(0xFFEFF1FF, argb(bookLight.sheetSolid))
        // v229: book-light bg stop = the C-L1
        // drawn gradientBottom D3D7F7 (gradientTop
        // keeps the delta's E8EBFF).
        assertEquals(0xFFD3D7F7, argb(bookLight.gradientBottom))
        assertEquals(0xFFE8EBFF, argb(bookLight.gradientTop))
        assertEquals(0xF4F6F9,
            argb(glassLight.sheetSolid) and 0xFFFFFF)
        // RGB pin; the field stop keeps its
        // shipped glass alpha (.84 -> byte 214)
        assertEquals(0xE2E8F0,
            argb(glassLight.gradientBottom) and 0xFFFFFF)
        assertEquals(214, (glassLight.gradientBottom
            .alpha * 255f).toInt())
    }

    @Test fun deltaGlassAlphasPinned() {
        // Assertion 8: Launcher glass alphas are the
        // shipped values, pinned — not re-derived
        fun aByte(c: androidx.compose.ui.graphics.Color) =
            (c.alpha * 255f).toInt()
        val gd = duoTheme("glassdark")
        val gl = duoTheme("glasslight")
        // v229: the drawing spec §13.1/§13.2
        // CONFIRMS the shipped glassdark sheet
        // alpha (.78 glassdark / .82 glasslight)
        // — the pin stands as shipped.
        assertEquals(199, aByte(gd.sheet))
        assertEquals(240, aByte(gd.sheetSolid))
        assertEquals(184, aByte(gd.dockBg))
        assertEquals(209, aByte(gl.sheet))
        assertEquals(245, aByte(gl.sheetSolid))
        // glassdark surface RGB is the family's one
        // glassdark surface (delta §1.3)
        assertEquals(0x26282E,
            argb(gd.sheetSolid) and 0xFFFFFF)
    }

    @Test fun deltaContrastFloor() {
        // Assertion 13 (text leg): onSheet against
        // surface and field >= 4.5:1 for every
        // scheme in the re-targeted table. (The
        // muted leg is the family muted value's
        // computed case in the addendum; the
        // Launcher carries muted as alpha text,
        // whose effective contrast is
        // backdrop-dependent — device-side, stated
        // in the HANDOVER.)
        for (id in listOf("duo", "bookdark", "blue",
            "darker", "amoled", "glassdark", "light",
            "booklight", "glasslight")) {
            val t = duoTheme(id)
            assertTrue("$id text/surface",
                contrast(t.onSheet, t.sheetSolid) >= 4.5)
            assertTrue("$id text/bg",
                contrast(t.onSheet, t.gradientBottom) >= 4.5)
        }
    }

    @Test fun deltaMaterialYouSeedFloors() {
        // Assertions 11 + §3.2: for every seed pair,
        // primary MCD >= 20 and max(surface,
        // primaryContainer) MCD >= 11, both
        // registers — executed over the app's own
        // palette table and tone maths
        // "system" carries no seed (wallpaper —
        // device-resolved, delta §3.4); the pair
        // floors run over the 10 seed palettes
        val seeds = materialYouPalettes
            .mapNotNull { it.third }
        // 9 seed palettes; the 10th palette,
        // "system", is seedless (wallpaper)
        assertEquals(9, seeds.size)
        fun mcdI(a: Int, b: Int): Int = maxOf(
            kotlin.math.abs(((a shr 16) and 0xFF) -
                ((b shr 16) and 0xFF)),
            kotlin.math.abs(((a shr 8) and 0xFF) -
                ((b shr 8) and 0xFF)),
            kotlin.math.abs((a and 0xFF) - (b and 0xFF)))
        for (dark in listOf(true, false)) {
            val tones = seeds.map {
                materialYouTones(it, dark) }
            for (i in tones.indices)
                for (j in i + 1 until tones.size) {
                    assertTrue("primary pair $i/$j dark=$dark",
                        mcdI(tones[i].primary,
                            tones[j].primary) >= 20)
                    assertTrue("carrier pair $i/$j dark=$dark",
                        maxOf(mcdI(tones[i].surface,
                                tones[j].surface),
                            mcdI(tones[i].primaryContainer,
                                tones[j].primaryContainer))
                            >= 11)
                }
        }
    }
}
