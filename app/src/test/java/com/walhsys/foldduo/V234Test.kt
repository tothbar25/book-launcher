package com.walhsys.foldduo

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.walhsys.bookcore.BookCore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.roundToInt

/**
 * v234 — Izzy's two traced fixes (trace:
 * launcher-izzy-my-contrast-gap-trace-2026-12-29)
 * plus the folded PlaceCard disclosure
 * strengthening and the BookCore 0.18.0
 * re-vendor.
 *
 * S1 — MY-dark contrast: in the dark register
 * the Material You card (tileBg) leaves the
 * primaryContainer family for
 * surfaceContainerHigh at the same .82 alpha;
 * plate and dock stay primaryContainer. The
 * adjacency assertions below are the ones the
 * record never had: card↔plate, dock↔card and
 * field↔card at the dark floor (MCD >= 16,
 * drawing spec §13.4), executed per palette.
 * The palettes are representative M3 dark
 * tonal steps (the baseline scheme plus four
 * hand-set seed families in the same tonal
 * positions Izzy's green occupies — her
 * measured device colours are the green row's
 * surface / primaryContainer verbatim).
 *
 * S2 — the overlay Library seam: exclusion =
 * band − 6 (dock slack), handle seat 2dp, nav
 * pad no longer double-counted on the bottom
 * dock; the stack arithmetic is executed at
 * the trace's own terms.
 *
 * S3 — the strengthened step-2 disclosure
 * sentence is the shipped text (source pin).
 */
class V234Test {

    private fun src(name: String): String {
        val roots = listOf(
            File("app/src/main/java/com/walhsys/foldduo"),
            File(System.getProperty("user.home") +
                "/workspace/fold-duo-v202/app/src/main" +
                "/java/com/walhsys/foldduo"),
            File(System.getProperty("user.home") +
                "/workspace/book-launcher/app/src/main" +
                "/java/com/walhsys/foldduo"))
        for (r in roots) {
            val f = File(r, name)
            if (f.exists()) return f.readText()
        }
        throw AssertionError("source not found: $name")
    }

    private fun mcd(a: Color, b: Color): Int {
        fun ch(x: Float) = (x * 255f).roundToInt()
        return maxOf(
            kotlin.math.abs(ch(a.red) - ch(b.red)),
            kotlin.math.abs(ch(a.green) - ch(b.green)),
            kotlin.math.abs(ch(a.blue) - ch(b.blue)))
    }

    private fun over(top: Color, base: Color): Color =
        top.compositeOver(base)

    private fun rgb(r: Int, g: Int, b: Int) =
        Color(r / 255f, g / 255f, b / 255f)

    /** Representative M3 dark palettes: baseline
     *  + green (Izzy's measured surface / PC),
     *  blue, warm, grey. surfaceContainerHigh is
     *  the neutral tonal step M3 assigns in the
     *  dark register for each family. */
    private fun palettes(): List<Pair<String, ColorScheme>> =
        listOf(
            "baseline" to darkColorScheme(),
            "green" to darkColorScheme(
                primaryContainer = rgb(53, 90, 57),
                surface = rgb(19, 24, 20),
                surfaceContainerHigh = rgb(40, 48, 41),
                background = rgb(19, 24, 20),
                onPrimaryContainer = rgb(216, 232, 210)),
            "blue" to darkColorScheme(
                primaryContainer = rgb(39, 72, 117),
                surface = rgb(16, 20, 26),
                surfaceContainerHigh = rgb(39, 44, 51),
                background = rgb(16, 20, 26),
                onPrimaryContainer = rgb(210, 226, 244)),
            "warm" to darkColorScheme(
                primaryContainer = rgb(125, 74, 56),
                surface = rgb(26, 20, 24),
                surfaceContainerHigh = rgb(51, 43, 40),
                background = rgb(26, 20, 24),
                onPrimaryContainer = rgb(244, 222, 210)),
            "grey" to darkColorScheme(
                primaryContainer = rgb(90, 90, 90),
                surface = rgb(18, 18, 18),
                surfaceContainerHigh = rgb(44, 44, 44),
                background = rgb(18, 18, 18),
                onPrimaryContainer = rgb(230, 230, 230)))

    // ---------- S1: MY-dark role step ----------

    @Test fun myDarkCardStepsOffPrimaryContainer() {
        for ((name, scheme) in palettes()) {
            val t = duoTheme("materialyou", scheme)
            assertFalse("$name is dark", t.isLight)
            assertEquals("$name card role",
                scheme.surfaceContainerHigh
                    .copy(alpha = .82f), t.tileBg)
            // Plate and dock keep the PC family.
            assertEquals("$name plate role",
                scheme.primaryContainer
                    .copy(alpha = .72f), t.iconBg)
            assertEquals("$name dock role",
                scheme.primaryContainer
                    .copy(alpha = .88f), t.dockBg)
        }
    }

    /** THE MISSING ASSERTIONS: MY-dark adjacency
     *  at the §13.4 dark floor, per palette.
     *  card = tileBg over the field (sheetSolid);
     *  plate = the icon bitmap's own PC ground
     *  AND the iconBg role composited through
     *  the cell over the card; dock over field. */
    @Test fun myDarkAdjacencyFloorsPerSeed() {
        for ((name, scheme) in palettes()) {
            val t = duoTheme("materialyou", scheme)
            val field = t.sheetSolid
            val card = over(t.tileBg, field)
            val plateBitmap = over(
                scheme.primaryContainer, card)
            val plateRole = over(t.iconBg,
                over(t.tileCellBg, card))
            val dock = over(t.dockBg, field)
            assertTrue("$name field vs card MCD " +
                mcd(field, card),
                mcd(field, card) >= 16)
            assertTrue("$name card vs plate(bitmap) " +
                "MCD " + mcd(card, plateBitmap),
                mcd(card, plateBitmap) >= 16)
            assertTrue("$name card vs plate(role) " +
                "MCD " + mcd(card, plateRole),
                mcd(card, plateRole) >= 16)
            assertTrue("$name dock vs card MCD " +
                mcd(dock, card),
                mcd(dock, card) >= 16)
        }
    }

    /** MY light must not move: card stays PC @
     *  .82; the plate keeps its v227 M-PLATE
     *  blend of PC @ .72. */
    @Test fun myLightUnchanged() {
        val scheme = lightColorScheme()
        val t = duoTheme("materialyou", scheme)
        assertTrue(t.isLight)
        assertEquals(scheme.primaryContainer
            .copy(alpha = .82f), t.tileBg)
        assertEquals(plateBlend(scheme.primaryContainer
            .copy(alpha = .72f), scheme.onSurface),
            t.iconBg)
    }

    /** Fixed schemes must not move (spot pins —
     *  the full pin set lives in V227Test C5). */
    @Test fun fixedSchemesUnchanged() {
        assertEquals(Color(0xFF454552)
            .copy(alpha = .46f), duoTheme("duo").tileBg)
        assertEquals(Color(0xFF292049)
            .copy(alpha = .92f),
            duoTheme("bookdark").tileBg)
        assertEquals(Color(0xFF2B2D33)
            .copy(alpha = .66f),
            duoTheme("glassdark").tileBg)
    }

    // ---------- S2: seam geometry ----------

    @Test fun dockSlackIsDerivedFromTheDockConstants() {
        assertEquals(6, LIBRARY_DOCK_SLACK_DP)
        assertEquals(LIBRARY_DOCK_SLACK_DP,
            (BOTTOM_BAND_TOP_DP -
                BOTTOM_DOCK_BOTTOM_DP -
                BOTTOM_DOCK_HEIGHT_DP).toInt())
    }

    /** The stack, at the trace's terms, for
     *  three frame pads: window bottom lands on
     *  the dock surface's top edge; the handle
     *  seat above it is the v111 2dp; total seam
     *  handle→dock = 2dp (was 16 + nav term). */
    @Test fun overlayStackSitsFlushOnTheDock() {
        for (pad in listOf(0f, 16f, 24f)) {
            val band = taskbarBottomBandDp(pad)
            val dockTop = (BOTTOM_DOCK_BOTTOM_DP +
                BOTTOM_DOCK_HEIGHT_DP + pad).toInt()
            val windowBottom =
                libraryBottomExclusionDp(band)
            assertEquals("pad $pad window==dockTop",
                dockTop, windowBottom)
            val seam = windowBottom +
                libraryRetractHandleBottomPadDp(false) -
                dockTop
            assertEquals("pad $pad seam", 2, seam)
        }
        assertEquals(0,
            libraryRetractHandleBottomPadDp(true))
        assertEquals(120, LIBRARY_BOTTOM_BAND_DP)
    }

    @Test fun contentReserveFollowsTheNewSeat() {
        // Pill top = seat 2 + height 28 = 30;
        // reserve = 30 + the 8dp frame gap.
        assertEquals(30 + LIBRARY_FRAME_GAP_DP,
            libraryRetractBottomInsetDp("bottom"))
        assertEquals(38,
            libraryRetractBottomInsetDp("bottom"))
        assertEquals(34,
            libraryRetractBottomInsetDp("left"))
        assertEquals(34,
            libraryRetractBottomInsetDp("right"))
    }

    /** The nav double-count is gone for the
     *  bottom dock and kept for side docks
     *  (whose window runs full height). */
    @Test fun navPadAppliesToSideDocksOnly() {
        val overlay = src("LibraryOverlayActivity.kt")
        assertTrue(overlay.contains(
            "if (sideDock)"))
        assertTrue(overlay.contains(
            "Modifier.navigationBarsPadding()"))
        assertFalse(overlay.contains(
            ".navigationBarsPadding()) {"))
        // The taskbar still publishes through the
        // one exclusion function.
        assertTrue(src("Taskbar.kt").contains(
            "libraryBottomExclusionDp(bandDp)"))
    }

    /** The search panel's press gate and DiagLog
     *  instruments are load-bearing (the
     *  dead-tap saga) — re-pinned untouched. */
    @Test fun searchInstrumentsUntouched() {
        assertTrue(src("PredictiveAdapter.kt").contains(
            "search-press-arrive kind="))
        assertTrue(src("DiagLog.kt").contains(
            "activity-down host="))
    }

    // ---------- S3: disclosure copy ----------

    @Test fun placeCardStepTwoCarriesTheStrengthenedSentence() {
        val settings = src("PlaceCardSettings.kt")
        assertTrue(settings.contains(
            "collects location data to enable " +
            "place cards to appear even when the " +
            "app is closed or not in use"))
        assertTrue(settings.contains(
            "never stored, never synced and never " +
            "leaves this phone"))
        assertFalse(settings.contains(
            "let Boo(k) use your location in the " +
            "background"))
        val i18n = src("I18n.kt")
        assertTrue(i18n.contains(
            "collects location data to enable"))
        assertTrue(i18n.contains("helyadatokat"))
    }

    // ---------- S-CORE + build pins ----------

    // v235 disclosed re-oracle: core 0.18.1
    // (Registry Amendment) — the pin follows
    // the tree in value and name, the same
    // precedent as the 0.18.0 re-oracle this
    // test was born with.
    // v238 (S-CORE-0200): re-oracled again —
    // core 0.20.0 (0.19.0 Carriage Performance
    // + 0.20.0 WeatherCore as one adoption),
    // pinned against the final freeze record
    // scratch-0200-final-md5.txt; renamed
    // coreVersionIs0181 -> coreVersionIs0200.
    @Test fun coreVersionIs0200() {
        assertEquals("0.20.0", BookCore.VERSION)
    }

    // v235: renamed from versionIs234 — same
    // current-build pin, same precedent,
    // disclosed in the v235 HANDOVER.
    // v237: renamed from versionIs236 — same
    // current-build pin, same precedent,
    // disclosed in the v237 HANDOVER.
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
