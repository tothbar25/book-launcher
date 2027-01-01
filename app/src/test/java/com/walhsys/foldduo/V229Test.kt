package com.walhsys.foldduo

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.roundToInt

/**
 * v229 — THE DRAWING-SPEC REBUILD (vc235 /
 * 0.229.0). The single source is
 * launcher-drawing-spec-2026-12-28.md; §17's
 * evidence rules govern what is proven here
 * (executing pins over the compiled theme
 * tables and pure helpers), what is pinned at
 * source level (composition geometry with no
 * JVM seam — the V225/V227 pattern), and what
 * is device-only (named in the HANDOVER, never
 * claimed here).
 *
 * Disclosed re-oracles in earlier files:
 * V225Test (SettingsCard rhythm/fill, switch
 * pin, LS-1 scrim pin, segmented padding pin,
 * book gradientBottom pin, book-light bg pin,
 * glassdark sheet alpha byte) and V227Test
 * (C5 bookdark dark pin) — each carries its
 * v229 note inline.
 */
class V229Test {

    private fun src(name: String): String {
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

    private fun flat(s: String): String =
        s.replace(Regex("\\s+"), " ")

    private fun argb(c: Color): Long =
        ((c.alpha * 255f).roundToInt().toLong() shl 24) or
        ((c.red * 255f).roundToInt().toLong() shl 16) or
        ((c.green * 255f).roundToInt().toLong() shl 8) or
        (c.blue * 255f).roundToInt().toLong()

    // ---------- §13.1a: the C-L1 DRAWN book tables ----------

    /** §17 line 44/45 evidence (executing): the
     *  book scheme's roles equal the drawn board
     *  values (spec §13.1a), role for role. */
    @Test fun bookDarkDrawnValues() {
        val t = duoTheme("bookdark")
        assertEquals(Color(0xFF201B42).copy(alpha = .82f), t.sheet)
        assertEquals(Color(0xFF201B42), t.sheetSolid)
        assertEquals(Color(0xFFF2F3FA), t.onSheet)
        assertEquals(Color(0xFFA2A8FF), t.accent)
        assertEquals(Color(0xFF16182B), t.onAccent)
        assertEquals(Color(0xFFC0C4FF), t.link)
        assertEquals(Color(0xFF3B3464).copy(alpha = .55f), t.dockBg)
        assertEquals(Color(0xFF2C2653).copy(alpha = .80f), t.searchBarBg)
        assertEquals(Color(0xFF38336B).copy(alpha = .65f), t.chipBg)
        assertEquals(Color(0xFFA2A8FF), t.chipSelectedBg)
        assertEquals(Color(0xFF16182B), t.chipSelectedFg)
        assertEquals(Color.White.copy(alpha = .30f), t.border)
        assertEquals(Color(0xFF1A1533), t.gradientTop)
        assertEquals(Color(0xFF0D0B1F), t.gradientBottom)
        assertEquals(Color(0xFFF2F3FA), t.homeText)
        assertEquals(Color(0xFFF2F3FA).copy(alpha = .72f), t.homeDim)
        assertEquals(Color(0xFF292049).copy(alpha = .92f), t.tileBg)
        assertEquals(Color(0xFF342C5E).copy(alpha = .94f), t.tileCellBg)
        assertEquals(Color(0xFF2B2452).copy(alpha = .90f), t.iconBg)
        assertEquals(Color(0xFF14112E).copy(alpha = .42f), t.scrimTop)
        assertEquals(Color(0xFF14112E).copy(alpha = .24f), t.scrimMid)
        assertEquals(Color(0xFF14112E).copy(alpha = .52f), t.scrimBottom)
    }

    @Test fun bookLightDrawnValues() {
        val t = duoThemeBase("booklight")
        assertEquals(Color(0xFFF4F5FF).copy(alpha = .94f), t.sheet)
        assertEquals(Color(0xFFEFF1FF), t.sheetSolid)
        assertEquals(Color(0xFF171A2B), t.onSheet)
        assertEquals(Color(0xFF474ED1), t.accent)
        assertEquals(Color.White, t.onAccent)
        assertEquals(Color(0xFF474ED1), t.link)
        assertEquals(Color(0xFFF2F3FF).copy(alpha = .92f), t.dockBg)
        assertEquals(Color(0xFFF5F6FF).copy(alpha = .97f), t.searchBarBg)
        assertEquals(Color(0xFFDCDEFA), t.chipBg)
        assertEquals(Color(0xFF474ED1), t.chipSelectedBg)
        assertEquals(Color.White, t.chipSelectedFg)
        assertEquals(Color(0xFF171A2B).copy(alpha = .20f), t.border)
        assertEquals(Color(0xFFE8EBFF), t.gradientTop)
        assertEquals(Color(0xFFD3D7F7), t.gradientBottom)
        assertEquals(Color(0xFF171A2B), t.homeText)
        assertEquals(Color(0xFF171A2B).copy(alpha = .66f), t.homeDim)
        assertEquals(Color(0xFFEFF1FF).copy(alpha = .90f), t.tileBg)
        assertEquals(Color(0xFFEFF1FF).copy(alpha = .94f), t.tileCellBg)
        assertEquals(Color(0xFFEFF1FF).copy(alpha = .88f), t.iconBg)
        assertEquals(Color.White.copy(alpha = .40f), t.scrimTop)
        assertEquals(Color.White.copy(alpha = .22f), t.scrimMid)
        assertEquals(Color.White.copy(alpha = .48f), t.scrimBottom)
    }

    /** §13.2: glass sheet alphas pinned as
     *  shipped (.78 glassdark / .82 glasslight,
     *  sheetSolid .94/.96) — the spec confirms
     *  them (§13.1 table, §8's "(.78/.82)").
     *  Blue and glasslight keep the v225 delta
     *  values per the §13.4 reading (named in
     *  the HANDOVER): blue sheetSolid 0A1C38,
     *  glasslight sheetSolid F4F6F9 / bg E2E8F0. */
    @Test fun glassAndDeltaRowsHeld() {
        val gd = duoTheme("glassdark")
        assertEquals(0.78f, gd.sheet.alpha, 0.001f)
        assertEquals(0.94f, gd.sheetSolid.alpha, 0.002f)
        assertEquals(0xF026282E, argb(gd.sheetSolid))
        val gl = duoTheme("glasslight")
        assertEquals(0.82f, gl.sheet.alpha, 0.001f)
        assertEquals(0.96f, gl.sheetSolid.alpha, 0.001f)
        assertEquals(0xF5F4F6F9, argb(gl.sheetSolid))
        assertEquals(0xD6E2E8F0, argb(gl.gradientBottom))
        val blue = duoTheme("blue")
        assertEquals(0xFF0A1C38, argb(blue.sheetSolid))
        assertEquals(0xFF04102A, argb(blue.gradientBottom))
    }

    /** §13.1a computed contrasts (spec's own
     *  table): book onSheet vs sheetSolid and the
     *  book-light white-icon plate floor hold on
     *  the shipped values. */
    @Test fun bookContrastComputations() {
        fun lum(c: Color): Double {
            fun f(x: Float) = if (x <= 0.03928f)
                x / 12.92 else Math.pow(
                    ((x + 0.055) / 1.055), 2.4)
            return 0.2126 * f(c.red) + 0.7152 * f(c.green) +
                0.0722 * f(c.blue)
        }
        fun ratio(a: Color, b: Color): Double {
            val hi = maxOf(lum(a), lum(b))
            val lo = minOf(lum(a), lum(b))
            return (hi + 0.05) / (lo + 0.05)
        }
        val bd = duoTheme("bookdark")
        assertTrue(ratio(bd.onSheet, bd.sheetSolid) >= 4.5)
        assertTrue(ratio(bd.onSheet, bd.gradientBottom) >= 4.5)
        val bl = duoTheme("booklight")
        assertTrue(ratio(bl.onSheet, bl.sheetSolid) >= 4.5)
        assertTrue(ratio(bl.onSheet, bl.gradientBottom) >= 4.5)
    }

    // ---------- §2 tokens ----------

    /** §2.4 (the L7 tranche): the token type
     *  scale, executed over expressiveTypography(). */
    @Test fun typeScaleIsTokenScale() {
        val t = expressiveTypography()
        assertEquals(40f, t.displayLarge.fontSize.value, 0.01f)
        assertEquals(FontWeight.Bold, t.displayLarge.fontWeight)
        assertEquals((-0.5f), t.displayLarge.letterSpacing.value, 0.01f)
        assertEquals(44f, t.displayLarge.lineHeight.value, 0.01f)
        assertEquals(28f, t.headlineMedium.fontSize.value, 0.01f)
        assertEquals(FontWeight.Bold, t.headlineMedium.fontWeight)
        assertEquals((-0.3f), t.headlineMedium.letterSpacing.value, 0.01f)
        assertEquals(20f, t.titleLarge.fontSize.value, 0.01f)
        assertEquals(FontWeight.SemiBold, t.titleLarge.fontWeight)
        assertEquals((-0.1f), t.titleLarge.letterSpacing.value, 0.01f)
        assertEquals(16f, t.bodyLarge.fontSize.value, 0.01f)
        assertEquals(FontWeight.Normal, t.bodyLarge.fontWeight)
        assertEquals(14f, t.bodySmall.fontSize.value, 0.01f)
        assertEquals(13f, t.labelLarge.fontSize.value, 0.01f)
        assertEquals(FontWeight.SemiBold, t.labelLarge.fontWeight)
        assertEquals(0.1f, t.labelLarge.letterSpacing.value, 0.01f)
        assertEquals(11f, t.labelSmall.fontSize.value, 0.01f)
        assertEquals(FontWeight.Medium, t.labelSmall.fontWeight)
        assertEquals(0.2f, t.labelSmall.letterSpacing.value, 0.01f)
    }

    /** §2.1/§14: radius + motion token values. */
    @Test fun tokenValues() {
        assertEquals(20f, DuoTokens.cardRadius.value, 0.01f)
        assertEquals(28f, DuoTokens.sheetRadius.value, 0.01f)
        assertEquals(120, DuoTokens.animFast)
        assertEquals(200, DuoTokens.animMed)
        assertEquals(320, DuoTokens.animSlow)
        assertEquals(120, DuoMotion.FAST)
        assertEquals(200, DuoMotion.STANDARD)
        assertEquals(320, DuoMotion.EMPHASIZED)
        assertEquals(480, DuoMotion.SLOW)
    }

    /** §2.2: squircle corner ratio is the token
     *  0.28 (was 0.29); artwork fraction stays
     *  0.86 (V227 C8 pin stands). */
    @Test fun squircleRatioToken() {
        val s = src("IconStyles.kt")
        assertTrue(s.contains("sizePx * 0.28f"))
        assertTrue(s.contains("roundRect(0.28f)"))
        assertFalse(s.contains("0.29f"))
        assertEquals(0.86f, iconImageSizeFraction("squircle"),
            0.001f)
    }

    // ---------- §9.3 wells (executing) ----------

    /** The well maths, executed: dark = tint
     *  blended 82% toward sheetSolid; light =
     *  tint @ .14 over the card fill; glyph =
     *  full tint (dark) / deep tone (light).
     *  The saturated raw tint is never the fill. */
    @Test fun settingsWellMaths() {
        val tint = settingsCategoryColour("wallpaper")
        assertEquals(Color(0xFFE91E63), tint)
        val darkSheet = Color(0xFF17181C)
        val fill = settingsCategoryWellFill(tint, darkSheet, false)
        assertEquals(blendToward(tint, darkSheet, .82f), fill)
        assertFalse(fill == tint)
        val lightSheet = Color(0xFFF7F7F8)
        val lightFill = settingsCategoryWellFill(tint, lightSheet, true)
        assertEquals(tint.copy(alpha = .14f)
            .compositeOverOpaque(lightSheet), lightFill)
        assertEquals(tint, settingsCategoryWellGlyph(tint, false))
        assertEquals(blendToward(tint, Color.Black, .30f),
            settingsCategoryWellGlyph(tint, true))
    }

    // ---------- §9 component forms (source pins) ----------

    /** §9.4 family switch: geometry + brand
     *  gradient + 200ms standard curve; the
     *  settled row semantics untouched; no stock
     *  Material Switch remains in the app. */
    @Test fun familySwitchForm() {
        val m = flat(src("MainActivity.kt"))
        val vis = m.substringAfter("fun DuoSwitchVisual(")
        assertTrue(vis.contains(".size(width = 48.dp, height = 28.dp)"))
        assertTrue(vis.contains("brandGradient()"))
        assertTrue(vis.contains("thumbOffset"))
        assertTrue(vis.contains("24.dp else 4.dp"))
        assertTrue(vis.contains(".size(20.dp)"))
        assertTrue(vis.contains("tween(200, easing = DuoStandardEasing)"))
        val row = m.substringAfter("fun SettingSwitch(")
            .substringBefore("fun DuoSlider(")
        assertTrue(row.contains("mergeDescendants = true"))
        assertTrue(row.contains("Role.Switch"))
        assertTrue(row.contains("tr(\"On\")"))
        assertTrue(row.contains("DuoSwitchVisual(checked)"))
        for (f in listOf("MainActivity.kt", "DiscoverFeed.kt",
            "VisualSettings.kt", "ThemeChooser.kt")) {
            val s = src(f)
            assertFalse("$f still draws a stock Switch",
                s.contains("material3.Switch(") ||
                    Regex("(?m)^\\s*Switch\\(checked").containsMatchIn(s))
        }
    }

    /** §9.4 family slider: 4dp pill track, brand
     *  gradient fill, 20dp sheetSolid thumb with
     *  1dp border outline; every former stock
     *  Slider call site routes through DuoSlider. */
    @Test fun familySliderForm() {
        val m = flat(src("MainActivity.kt"))
        val ds = m.substringAfter("fun DuoSlider(")
            .substringBefore("fun DuoSwitchVisual(")
        assertTrue(ds.contains(".height(4.dp)"))
        assertTrue(ds.contains("RoundedCornerShape(999.dp)"))
        assertTrue(ds.contains(".background(brandGradient())"))
        assertTrue(ds.contains(".size(20.dp)"))
        assertTrue(ds.contains(".background(theme.sheetSolid)"))
        assertTrue(ds.contains(".border(1.dp, theme.border, CircleShape)"))
        val tc = flat(src("ThemeChooser.kt"))
        assertTrue(tc.contains("DuoSlider("))
        assertFalse(tc.contains("SliderDefaults.colors("))
        val he = flat(src("HomeEditToolbars.kt"))
        assertEquals(2, Regex("DuoSlider\\(value =").findAll(he).count())
    }

    /** §9.4 segmented control: pill 999, 4dp
     *  track padding, selected 600 / unselected
     *  500 in the muted role. */
    @Test fun segmentedForm() {
        val vs = flat(src("VisualSettings.kt"))
        val seg = vs.substringAfter("fun SegmentedChoice(")
            .substringBefore("/** Visual choice cards")
        assertTrue(seg.contains("RoundedCornerShape(999.dp)"))
        assertTrue(seg.contains(".padding(4.dp),"))
        assertTrue(seg.contains("FontWeight.Medium"))
        assertTrue(seg.contains("theme.chipSelectedFg"))
        assertFalse(seg.contains(".padding(3.dp),"))
    }

    /** §9.1/§9.3 settings surfaces: card fill
     *  sheetSolid, group rhythm, rounded-square
     *  wells everywhere (category pane, submenu
     *  list, search results, Intent children),
     *  token header sizes, search field fill. */
    @Test fun settingsSurfacesForm() {
        val m = flat(src("MainActivity.kt"))
        val card = m.substringAfter("fun SettingsCard(")
            .substringBefore("fun AppPickerDialog")
        assertTrue(card.contains("color = theme.sheetSolid"))
        assertTrue(card.contains("padding(vertical = 12.dp)"))
        assertTrue(card.contains("RoundedCornerShape(12.dp)"))
        assertTrue(card.contains("Modifier.size(40.dp)"))
        assertTrue(card.contains("20.dp)"))
        val pane = m.substringAfter("fun CategoryPane(")
            .substringBefore("fun DetailPane(")
        assertTrue(pane.contains("color = theme.sheetSolid"))
        assertTrue(pane.contains("settingsCategoryWellFill("))
        assertTrue(pane.contains("fontSize = 20.sp"))
        assertTrue(pane.contains("focusedContainerColor = theme.searchBarBg"))
        assertTrue(pane.contains(".padding(horizontal = 16.dp, vertical = 12.dp)"))
        val tree = flat(src("SettingsTree.kt"))
        assertTrue(tree.contains("color = theme.sheetSolid"))
        assertTrue(tree.contains("settingsCategoryWellFill("))
        assertFalse(tree.contains(
            "Surface(shape = CircleShape, color = settingsCategoryColour"))
        // The §17 line 28 ABSENT form: no settings
        // surface fills a well with the raw tint.
        assertFalse(m.contains(
            "Surface(shape = CircleShape, color = settingsCategoryColour("))
    }

    /** §10 theme surfaces: 12dp grid gap, card
     *  fill = previewed scheme's sheetSolid, name
     *  14/600 in the previewed onSheet, MY
     *  circles 36dp with a 2dp selected ring. */
    @Test fun themeChooserForm() {
        val tc = flat(src("ThemeChooser.kt"))
        assertTrue(tc.contains("Arrangement.spacedBy(12.dp)"))
        assertTrue(tc.contains(".background(preview.sheetSolid)"))
        assertTrue(tc.contains("if (selected) theme.accent else preview.border"))
        assertTrue(tc.contains("fontSize = 14.sp"))
        assertTrue(tc.contains("color = preview.onSheet"))
        assertTrue(tc.contains("Modifier.size(36.dp)"))
        assertTrue(tc.contains("if (sel) 2.dp else 1.dp"))
        assertFalse(tc.contains("2.5.dp"))
        // The E2 line, verbatim (canonical wording).
        assertTrue(tc.contains("Sheets stay near-opaque under " +
            "Frosted Glass so text never bleeds through the page."))
    }

    /** §6.2/§6.4 search: scrim-role stops with
     *  the morph-tied alpha curve, sheet border
     *  1dp accentGradient (C-L3), device bar
     *  border 1dp border role; the press gate and
     *  instruments are intact. */
    @Test fun searchSurfaceForm() {
        val m = flat(src("MainActivity.kt"))
        assertTrue(m.contains("theme.scrimTop.copy(alpha = theme.scrimTop.alpha * morph)"))
        assertTrue(m.contains("theme.scrimMid.copy(alpha = theme.scrimMid.alpha * morph)"))
        assertTrue(m.contains("theme.scrimBottom.copy(alpha = theme.scrimBottom.alpha * morph)"))
        assertTrue(m.contains(".border(1.dp, accentGradient(theme), RoundedCornerShape(28.dp))"))
        assertTrue(m.contains(".border(1.dp, theme.border, RoundedCornerShape(50))"))
        // Instruments (load-bearing, unchanged):
        assertTrue(m.contains("sheetDownLine("))
        assertTrue(m.contains("gridDownLine("))
        assertTrue(flat(src("PredictiveAdapter.kt"))
            .contains("search-press-arrive"))
    }

    /** §3.1 frame + §8 dialogs: the edit frames
     *  are 1dp at the border role; every custom
     *  dialog surface is sheetSolid at 28. */
    @Test fun frameAndDialogForm() {
        val hp = flat(src("HomePages.kt"))
        assertFalse(hp.contains(
            "accent.copy(alpha = 0.65f), RoundedCornerShape(30.dp))"))
        assertTrue(hp.contains(".border(1.dp, LocalDuoTheme.current.border,"))
        val m = flat(src("MainActivity.kt"))
        assertTrue(m.contains("Surface(shape = RoundedCornerShape(28.dp), color = theme.sheetSolid"))
        assertFalse(m.contains("Surface(shape = RoundedCornerShape(30.dp), color = theme.sheet"))
        val uc = flat(src("UserCategories.kt"))
        assertFalse(uc.contains("color = theme.sheet,"))
        assertTrue(uc.contains("color = theme.sheetSolid"))
    }

    /** §11 wizard/tutorial + §9.2 group titles:
     *  headline token on wizard steps, card tier
     *  in the tutorial, label role group titles. */
    @Test fun wizardTutorialForm() {
        val w = flat(src("SetupWizard.kt"))
        assertTrue(w.contains("fontSize = 28.sp"))
        assertTrue(w.contains("letterSpacing = (-0.3).sp"))
        assertFalse(w.contains("fontSize = 27.sp"))
        assertTrue(w.contains("fontSize = 16.sp, lineHeight = 24.sp"))
        val tu = flat(src("Tutorial.kt"))
        assertTrue(tu.contains("Surface(shape = RoundedCornerShape(20.dp)"))
        val vs = flat(src("VisualSettings.kt"))
        val gt = vs.substringAfter("fun SettingsGroupTitle(")
            .substringBefore("/** Segmented control")
        assertTrue(gt.contains("fontSize = 13.sp"))
        assertTrue(gt.contains("letterSpacing = 0.1.sp"))
    }

    /** §12: no user-facing "coffee" wording in
     *  the support surfaces; the shelf's
     *  non-actionable states carry the pill
     *  (disabled button) form. */
    @Test fun supportAndShelfForm() {
        val cp = flat(src("CrossPromo.kt"))
        assertTrue(cp.contains("ShelfAction.PLANNED, ShelfAction.IN_THE_WORKS"))
        assertTrue(cp.contains("Button(onClick = {}, enabled = false)"))
        val billing = src("CoffeeBilling.kt")
        assertTrue(billing.contains("Support Boo(k)"))
        // No user-facing string carries the word:
        // every Text(tr("...")) literal is clean
        // (the coffee_* product IDs are plumbing).
        for (line in billing.lines()) {
            if (line.contains("Text(tr(" + '"'.toString()))
                assertFalse("user-facing coffee wording: $line",
                    line.lowercase().contains("coffee"))
        }
    }

    /** §1.5: the brand gradient is the fixed
     *  family pair, defined once. */
    @Test fun brandGradientDefinition() {
        val m = flat(src("MainActivity.kt"))
        assertTrue(m.contains("fun brandGradient(): Brush"))
        assertTrue(m.contains("Color(0xFF5B63E6), Color(0xFF159C88)"))
        // accentGradient stays scheme-resolved.
        assertTrue(m.contains("fun accentGradient(theme: DuoTheme, alpha: Float = 1f)"))
    }

    // ---------- Insets contract (per surface) ----------

    /** The insets contract, per surface (source
     *  pins; the device column is Barney's pass):
     *  every activity runs edge-to-edge and every
     *  top surface consumes the insets it draws
     *  under. */
    @Test fun insetsPerSurface() {
        val m = flat(src("MainActivity.kt"))
        assertTrue(m.contains("setDecorFitsSystemWindows(window, false)"))
        // Settings path: the SettingsScreen root
        // consumes status + nav + IME before the
        // panes render.
        assertTrue(m.contains(
            ".statusBarsPadding().navigationBarsPadding() .imePadding()"))
        assertTrue(m.indexOf(".statusBarsPadding().navigationBarsPadding() .imePadding()") >
            m.indexOf("fun SettingsScreen("))
        val sa = flat(src("SettingsActivity.kt"))
        assertTrue(sa.contains("setDecorFitsSystemWindows(window, false)"))
        val w = flat(src("SetupWizard.kt"))
        assertTrue(w.contains(".statusBarsPadding().navigationBarsPadding()"))
        val tu = flat(src("Tutorial.kt"))
        assertTrue(tu.contains(".statusBarsPadding().navigationBarsPadding()"))
        val lo = flat(src("LibraryOverlayActivity.kt"))
        assertTrue(lo.contains("setDecorFitsSystemWindows(window, false)"))
        assertTrue(lo.contains(".statusBarsPadding()"))
        assertTrue(lo.contains(".navigationBarsPadding()"))
        val sc = flat(src("SearchActivity.kt"))
        assertTrue(sc.contains("setDecorFitsSystemWindows(window, false)"))
    }

    // ---------- Version ----------

    // v230: renamed from versionIs229 — the same
    // current-build pin, re-oracled to the build
    // that supersedes it, disclosed in the v230
    // HANDOVER (the standing precedent).
    // v231: renamed from versionIs230 — same
    // precedent, disclosed in the v231 HANDOVER.
    // v233: renamed from versionIs232 — same
    // current-build pin, same precedent,
    // disclosed in the v233 HANDOVER.
    // v234: renamed from versionIs233 — same
    // current-build pin, same precedent,
    // disclosed in the v234 HANDOVER.
    // v235: renamed from versionIs234 — same
    // current-build pin, same precedent,
    // disclosed in the v235 HANDOVER.
    // v237: renamed from versionIs236 — same
    // current-build pin, same precedent,
    // disclosed in the v237 HANDOVER.
    // v238: renamed from versionIs237 — same
    // current-build pin, same precedent,
    // disclosed in the v238 HANDOVER.
    // v239: renamed from versionIs238 — same
    // precedent, disclosed in the v239 HANDOVER.
    // v240: renamed from versionIs239 — same
    // precedent, disclosed in the v240 HANDOVER.
    // v243: renamed from versionIs242 — same
    // precedent, disclosed in the v243 HANDOVER.
    @Test fun versionIs243() {
        val roots = listOf(File("app"),
            File(System.getProperty("user.home") +
                "/workspace/fold-duo-v202/app"))
        var gradle = ""
        for (r in roots) {
            val f = File(r, "build.gradle.kts")
            if (f.exists()) { gradle = f.readText(); break }
        }
        assertTrue(gradle.contains("versionCode = 249"))
        assertTrue(gradle.contains("versionName = \"0.243.0\""))
        assertTrue(src("Changelog.kt")
            .contains("CURRENT_VERSION_CODE = 249"))
    }
}
