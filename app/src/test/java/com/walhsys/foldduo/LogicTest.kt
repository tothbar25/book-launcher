package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class LogicTest {
    @Test fun canonicalGridClampsAndDefaults() {
        assertEquals(4 to 5, canonicalGrid("4x5"))
        assertEquals(3 to 9, canonicalGrid("1x99"))
        assertEquals(4 to 5, canonicalGrid("nonsense"))
    }

    @Test fun pageMetricsNeverNaN() {
        for (w in listOf(Float.NaN, 0f, -10f, 360f, 1200f)) {
            val m = pageMetrics(w, Float.NaN, 4, 5, true, true)
            assertTrue(m.cellWidthDp.isFinite() && m.cellWidthDp > 0f)
            assertTrue(m.iconSizeDp.isFinite() && m.iconSizeDp > 0f)
            assertTrue(m.pageWidthDp.isFinite())
        }
    }

    @Test fun layoutStylesFiniteAndCapped() {
        for (style in PageLayoutStyle.values()) {
            for (w in listOf(Float.NaN, 360f, 900f, 1600f)) {
                val m = pageMetrics(w, 800f, 4, 5, true, true,
                    style = style)
                assertTrue(m.cellWidthDp.isFinite())
                assertTrue(m.cellWidthDp <= style.cellCapDp)
                assertTrue(m.iconSizeDp <= style.iconCapDp)
                assertTrue(m.pageHeightDp.isFinite())
            }
        }
        // v36: v35 icon/alignment changes reverted to v34 —
        // inner styles scale up again, canonical (outer) fixed.
        assertEquals(82f, PageLayoutStyle.Canonical.cellCapDp)
        assertEquals(118f, PageLayoutStyle.Tablet.cellCapDp)
        assertEquals(110f, PageLayoutStyle.PortraitBook.cellCapDp)
        assertEquals(96f, PageLayoutStyle.PortraitFull.cellCapDp)
        val canon = pageMetrics(1400f, 900f, 4, 5, true, true)
        val tablet = pageMetrics(1400f, 900f, 8, 6, true, true,
            style = PageLayoutStyle.Tablet)
        assertTrue(tablet.iconSizeDp > canon.iconSizeDp)
    }

    @Test fun layoutSystemsAndGrids() {
        // System 1: outer / book / inner portrait (book on).
        assertEquals(HomeLayoutSystem.Canonical,
            homeLayoutSystem(inner = false, landscape = false, bookMode = false))
        assertEquals(HomeLayoutSystem.Canonical,
            homeLayoutSystem(inner = true, landscape = true, bookMode = true))
        assertEquals(HomeLayoutSystem.Canonical,
            homeLayoutSystem(inner = true, landscape = false, bookMode = true))
        // System 2: full inner, book off.
        assertEquals(HomeLayoutSystem.FullLandscape,
            homeLayoutSystem(inner = true, landscape = true, bookMode = false))
        assertEquals(HomeLayoutSystem.FullPortrait,
            homeLayoutSystem(inner = true, landscape = false, bookMode = false))
        assertEquals(8 to 6, fullInnerGrid(HomeLayoutSystem.FullLandscape))
        assertEquals(6 to 8, fullInnerGrid(HomeLayoutSystem.FullPortrait))
        assertNull( fullInnerGrid(HomeLayoutSystem.Canonical))
        // v37: bottom dock = independent 5x5. v39: bottom
        // dock CHOSEN + book on, inner portrait mirrors the
        // same 5x5 (inherits outer icons); book off stays
        // rotated full-inner.
        assertEquals(HomeLayoutSystem.BottomDock,
            homeLayoutSystem(inner = false, landscape = false,
                bookMode = false, bottomDock = true))
        assertEquals(HomeLayoutSystem.BottomDock,
            homeLayoutSystem(inner = true, landscape = true,
                bookMode = true, bottomDock = true))
        assertEquals(HomeLayoutSystem.BottomDock,
            homeLayoutSystem(inner = true, landscape = false,
                bookMode = true, bottomDock = true))
        // Side dock chosen: inner portrait book = canonical
        // (portrait only looks bottom-dock, choice is side).
        assertEquals(HomeLayoutSystem.Canonical,
            homeLayoutSystem(inner = true, landscape = false,
                bookMode = true, bottomDock = false))
        assertEquals(HomeLayoutSystem.FullPortrait,
            homeLayoutSystem(inner = true, landscape = false,
                bookMode = false, bottomDock = true))
        assertEquals(5 to 5, fullInnerGrid(HomeLayoutSystem.BottomDock))
        // v46: flexible per-system grid sizes (sliders).
        assertEquals(7 to 4, fullInnerGrid(
            HomeLayoutSystem.BottomDock, bottomDock = "7x4"))
        assertEquals(10 to 9, fullInnerGrid(
            HomeLayoutSystem.FullLandscape,
            fullLandscape = "99x99"))
        assertEquals(3 to 3, canonicalGrid("1x1"))
        val seeded = seedBottomDockPinned(
            listOf(PinnedApp(0, "a/A", 3, 4)), 4, 5)
        assertEquals(4 to 4, seeded[0].col to seeded[0].row)
        val seededW = seedBottomDockWidgets(
            listOf(PlacedWidget(0, 7, 4, 2, 0, 0)), 4, 5)
        assertEquals(5 to 2, seededW[0].cols to seededW[0].rows)
    }

    @Test fun outerDockTopAlignsFullDock() {
        // Short screen: never above the Library frame line.
        assertEquals(76f, outerDockTopInsetDp(600f))
        assertEquals(76f, outerDockTopInsetDp(Float.NaN)
            .coerceAtMost(76f))
        // Tall outer screen: dock top sits below 76, and a
        // taller screen pushes the centred dock further down.
        val a = outerDockTopInsetDp(780f)
        val b = outerDockTopInsetDp(900f)
        assertTrue(a > 76f); assertTrue(b > a)
        // 72 + (780-196-443) * 0.325
        assertEquals(117.825f, a, 0.01f)
    }

    @Test fun seedAndTransposeFullLayout() {
        val pins = listOf(
            PinnedApp(0, "a/A", 0, 1), PinnedApp(0, "b/B", 3, 4),
            PinnedApp(1, "c/C", -1, -1))
        val seeded = seedFullLandscapePinned(pins, 4, 5)
        assertEquals(0 to 1, seeded[0].col to seeded[0].row)
        assertEquals(7 to 5, seeded[1].col to seeded[1].row)
        assertEquals(-1 to -1, seeded[2].col to seeded[2].row)
        val portrait = transposePinned(seeded)
        assertEquals(1 to 0, portrait[0].col to portrait[0].row)
        assertEquals(5 to 7, portrait[1].col to portrait[1].row)
        // Transposing back restores the landscape layout.
        assertEquals(seeded, transposePinned(portrait))
        val widgets = seedFullLandscapeWidgets(
            listOf(PlacedWidget(0, 7, 4, 2, 0, 1)), 4, 5)
        assertEquals(8, widgets[0].cols)
        assertEquals(0 to 1, widgets[0].col to widgets[0].row)
        val pw = transposeWidgets(widgets)
        assertEquals(2 to 8, pw[0].cols to pw[0].rows)
        assertEquals(1 to 0, pw[0].col to pw[0].row)
    }

    @Test fun v48LibraryAndOverflowJumpLogic() {
        // Nearest page to the Library = last user page.
        assertEquals(0, nearestPageToLibrary(1))
        assertEquals(4, nearestPageToLibrary(5))
        assertEquals(0, nearestPageToLibrary(0))
        // Jump only from a visible source to a different page.
        assertTrue(overflowJumpAllowed(1, 2, listOf(1, 2)))
        assertEquals(false, overflowJumpAllowed(0, 2, listOf(1, 2)))
        assertEquals(false, overflowJumpAllowed(1, 1, listOf(1)))
        assertEquals(false, overflowJumpAllowed(1, -1, listOf(1)))
        // Category drag target clamps to the grid/list.
        assertEquals(5, categoryDragTarget(1, 1, 1, 3, 8))
        assertEquals(0, categoryDragTarget(1, -5, -5, 3, 8))
        assertEquals(8, categoryDragTarget(1, 9, 9, 3, 8))
    }

    @Test fun categoryDropIndexFromGhostCentre() {
        // 4 columns, cells 100x120 pitch from origin (50,200),
        // 11 categories (last row partial: indices 8,9,10).
        fun idx(x: Float, y: Float) =
            categoryDropIndex(x, y, 50f, 200f, 100f, 120f, 4, 11)
        assertEquals(0, idx(60f, 210f))     // first cell
        assertEquals(1, idx(160f, 210f))    // one column over
        assertEquals(5, idx(160f, 330f))    // row 2, col 2
        assertEquals(4, idx(60f, 330f))     // row wrap down-left
        assertEquals(0, idx(-500f, -500f))  // clamped top-left
        assertEquals(3, idx(5000f, 210f))   // clamped right
        assertEquals(10, idx(5000f, 5000f)) // clamped to last
        assertEquals(10, idx(260f, 5000f))  // partial last row
        assertEquals(0, categoryDropIndex(
            0f, 0f, 0f, 0f, 0f, 0f, 4, 11)) // degenerate pitch
        assertEquals(0, categoryDropIndex(
            0f, 0f, 0f, 0f, 100f, 120f, 4, 0)) // no categories
    }

    @Test fun libraryProportionsOuterEverywhere() {
        // Same target tile width on every surface (v34).
        assertEquals(2, libraryTileColumns(360f))   // outer
        assertEquals(2, libraryTileColumns(400f))   // book half
        assertEquals(4, libraryTileColumns(720f))   // inner portrait
        assertEquals(5, libraryTileColumns(800f))   // inner landscape
        assertEquals(2, libraryTileColumns(Float.NaN))
        // Frame top = 16 pad + 38 title row + 12 gap + 10 grid pad.
        assertEquals(76f, LIBRARY_FRAME_TOP_DP)
    }

    @Test fun occupiedCellsZeroGridSafe() {
        assertTrue(occupiedCells(emptyList(), emptyList(), 0, 0, 0).isEmpty())
    }

    private fun item(id: String, kind: String) = NewsItem(
        title = id, link = "https://example.com/$id", source = id,
        sourceId = id, category = "Test", published = "",
        publishedAt = 0L, imageUrl = null, topics = emptyList(),
        kind = kind)

    @Test fun mixCombinedNewsFirstAndComplete() {
        val news = (1..10).map { item("n$it", "news") }
        val ent = (1..10).map { item("e$it", "entertainment") }
        val mixed = mixCombined(news, ent, 0.35f, 42)
        assertEquals(20, mixed.size)
        assertEquals("news", mixed.first().kind)
        assertEquals(20, mixed.map { it.link }.distinct().size)
        assertEquals(ent, mixCombined(emptyList(), ent, 0.35f, 1))
        assertEquals(news, mixCombined(news, emptyList(), 0.35f, 1))
    }

    @Test fun overlayCapsulePancakesInsteadOfVanishing() {
        // No events / launcher foreground: hidden.
        // v59 capsule repost guard: ticking live activity
        // removed+reposted = update, never re-expand.
        assertTrue(capsuleRepostIsUpdate(1000, 2000, true))
        assertTrue(capsuleRepostIsUpdate(1000, 21000, true))
        assertFalse(capsuleRepostIsUpdate(1000, 21001, true))
        assertFalse(capsuleRepostIsUpdate(1000, 2000, false))
        assertFalse(capsuleRepostIsUpdate(0, 2000, true))
        assertEquals(0, overlayCapsulePhase(false, false, false, false, 100, 200))
        assertEquals(0, overlayCapsulePhase(true, true, false, false, 100, 200))
        // Inside pop-up window, expanded, ongoing call: full.
        assertEquals(1, overlayCapsulePhase(true, false, false, false, 100, 200))
        assertEquals(1, overlayCapsulePhase(true, false, true, false, 999, 200))
        assertEquals(1, overlayCapsulePhase(true, false, false, true, 999, 200))
        // Window over, minimised, over another app: pancake.
        assertEquals(2, overlayCapsulePhase(true, false, false, false, 200, 200))
        assertEquals(2, overlayCapsulePhase(true, false, false, false, 999, 200))
    }

    @Test fun overlayCrossingGuardStopsFullRepeat() {
        // v44 video: pancake -> full briefly -> pancake.
        // Inside the guard window after leaving, a
        // re-full is suppressed...
        assertTrue(overlayReFullSuppressed(
            10_000L, 9_000L, false, false))
        assertTrue(overlayReFullSuppressed(
            9_000L, 9_000L, false, false))
        // ...but expanded / ongoing call stay full, and
        // after the window a genuine pop-up shows again.
        assertEquals(false, overlayReFullSuppressed(
            10_000L, 9_000L, true, false))
        assertEquals(false, overlayReFullSuppressed(
            10_000L, 9_000L, false, true))
        assertEquals(false, overlayReFullSuppressed(
            9_000L + OVERLAY_CROSSING_GUARD_MS, 9_000L,
            false, false))
        // Never left the launcher: no guard.
        assertEquals(false, overlayReFullSuppressed(
            10_000L, 0L, false, false))
    }

    @Test fun capsuleCentredBetweenStatusBarAndDockTop() {
        // v43: bottom dock = exact right-dock location, so
        // the top maths has no dock-position branch.
        // Measured dock top 140dp below the status bar,
        // 44dp capsule: centred top = (140-44)/2 = 48.
        assertEquals(48f, capsuleTopOffsetDp(140f, 780f), 0.01f)
        // Fallback geometry (tall outer screen): dock top
        // 117.825, centred top = (117.825-44)/2.
        assertEquals(36.91f,
            capsuleTopOffsetDp(null, 780f), 0.01f)
        // Short/invalid inputs never go above the 8dp anchor
        // or off down the screen.
        assertEquals(8f, capsuleTopOffsetDp(50f, 400f), 0.01f)
        assertTrue(capsuleTopOffsetDp(Float.NaN, Float.NaN)
            in 8f..72f)
        // Fixed right-dock rail in every dock mode.
        assertEquals(92f, CAPSULE_RAIL_WIDTH_DP, 0.01f)
    }

    @Test fun capsulePancakesOnAppLibrary() {
        // Minimised on the Library: pancake (Sort uncovered).
        assertTrue(libraryCapsulePancaked(
            true, true, false, false, false))
        // Not on the Library: full capsule.
        assertEquals(false, libraryCapsulePancaked(
            true, false, false, false, false))
        // Expanded / ongoing call / summoned / no events:
        // full (or nothing), never a stray pancake.
        assertEquals(false, libraryCapsulePancaked(
            true, true, true, false, false))
        assertEquals(false, libraryCapsulePancaked(
            true, true, false, true, false))
        assertEquals(false, libraryCapsulePancaked(
            true, true, false, false, true))
        assertEquals(false, libraryCapsulePancaked(
            false, true, false, false, false))
    }

    @Test fun discoverFadesBeforeBottomDock() {
        // Book + bottom dock: viewport ends above the dock.
        assertEquals(118, discoverBottomInsetDp(false))
        // Side dock: small reserve only.
        assertEquals(28, discoverBottomInsetDp(true))
    }

    @Test fun interleaveAlternatesRedditAndOther() {
        val items = listOf(item("reddit-a", "entertainment"),
            item("reddit-b", "entertainment"),
            item("yt-a", "entertainment"))
        val out = interleaveEntertainment(items)
        assertEquals(listOf("reddit-a", "yt-a", "reddit-b"),
            out.map { it.sourceId })
    }

    @Test fun weatherLinkDirectFromCoordinates() {
        // v43 redo: no town/id chain. UK coords -> Met
        // Office geohash forecast (Poole gcn8dbsp verified
        // redirecting to the Poole forecast); elsewhere ->
        // AccuWeather coordinate search, rounded ~1km.
        assertEquals("gcn8dbsp", geohash(50.717, -1.983))
        val poole = weatherLinkFor(50.717, -1.983)
        assertEquals("Met Office", poole.provider)
        assertEquals(
            "https://weather.metoffice.gov.uk/forecast/gcn8dbsp",
            poole.url)
        assertTrue(isUkCoordinates(50.717, -1.983))
        assertEquals(false, isUkCoordinates(48.85, 2.35))
        val paris = weatherLinkFor(48.8566, 2.3522)
        assertEquals("AccuWeather", paris.provider)
        assertTrue(paris.url.startsWith(
            "https://www.accuweather.com/en/search-locations?query="))
        assertTrue(paris.url.contains("48.86"))
        assertEquals("48.86,2.35", paris.linkId)
    }

    @Test fun capsuleOverlayTimingV43() {
        // 2s only when it opens over another app; leaving
        // the launcher pancakes immediately (no grace).
        assertEquals(3000L, OVERLAY_SHOW_MS)
        assertEquals(3000L, OVERLAY_AFTER_MINIMISE_MS)
        assertEquals(0L, OVERLAY_LEAVE_LAUNCHER_MS)
    }

    @Test fun glanceEventShowsCalendarDate() {
        // Thu 24 Dec 2026 00:00 UTC-ish; format in UK locale.
        val cal = java.util.Calendar.getInstance(
            java.util.TimeZone.getTimeZone("Europe/London"))
        cal.set(2026, 11, 24, 0, 0, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        val text = glanceEventText("Christmas Eve",
            cal.timeInMillis)
        assertTrue(text.startsWith("Christmas Eve · "))
        assertTrue(text.contains("24 Dec"))
        assertTrue(text.contains("00:00"))
    }

    @Test fun pixelBookPostureNotInverted() {
        // Pixel 10 Pro Fold inner: natural rotation (0) is
        // book posture even though config says portrait
        // (taller than wide); rotated (1/3) is single-page
        // even though config says landscape.
        assertTrue(effectiveInnerLandscape(true, true, false, 0, false))
        assertTrue(effectiveInnerLandscape(true, true, false, 2, false))
        assertEquals(false,
            effectiveInnerLandscape(true, true, false, 1, true))
        assertEquals(false,
            effectiveInnerLandscape(true, true, false, 3, true))
        // Z Fold inner: natural already landscape, rotated
        // already portrait — unchanged.
        assertTrue(effectiveInnerLandscape(true, true, false, 0, true))
        assertEquals(false,
            effectiveInnerLandscape(true, true, false, 1, false))
        // Tablet / slab / cover / multi-window / unknown
        // rotation: plain configuration reading.
        assertEquals(false,
            effectiveInnerLandscape(true, false, false, 0, false))
        assertTrue(effectiveInnerLandscape(true, false, false, 1, true))
        assertEquals(false,
            effectiveInnerLandscape(false, true, false, 0, false))
        assertTrue(effectiveInnerLandscape(true, true, true, 0, true))
        assertEquals(false,
            effectiveInnerLandscape(true, true, false, -1, false))
    }

    @Test fun widgetSizeListTailoredToProvider() {
        val opts = widgetSizeOptions(
            targetCols = 4, targetRows = 2,
            minCols = 2, minRows = 1, maxCols = 4, maxRows = 3,
            gridCols = 4, gridRows = 5, reservedTopRows = 2,
            resizeHorizontal = true, resizeVertical = true)
        assertTrue(opts.contains(4 to 2))
        assertTrue(opts.all { it.first in 1..4 && it.second in 1..3 })
        assertTrue(opts.size <= 15) // v119 granular + extremes
        // Non-resizable axis keeps only its target.
        val fixed = widgetSizeOptions(2, 2, 1, 1, 4, 4, 4, 5, 0,
            resizeHorizontal = false, resizeVertical = true)
        assertTrue(fixed.all { it.first == 2 })
        // Clock rows shrink the available height.
        val belowClock = widgetSizeOptions(4, 4, 1, 1, 4, 4,
            4, 5, 2, true, true)
        assertTrue(belowClock.all { it.second <= 3 })
    }

    @Test fun searchBarFullLengthAndLibraryImePad() {
        // Pixel inner ~740dp wide: full length, no 680 cap.
        assertEquals(712f, searchBarWidthDp(740f), 0.01f)
        assertEquals(332f, searchBarWidthDp(360f), 0.01f)
        // No keyboard: morphed pill line.
        assertEquals(14f,
            librarySearchBottomPadDp(25f, 1f, 0f, 0f), 0.01f)
        // Edge-to-edge, window did not shrink: above IME.
        assertEquals(352f,
            librarySearchBottomPadDp(25f, 1f, 340f, 0f), 0.01f)
        // adjustResize, window shrank the full IME: 12dp gap.
        assertEquals(14f,
            librarySearchBottomPadDp(25f, 1f, 340f, 340f), 0.01f)
        // Partial shrink (Pixel split keyboard): pad the rest.
        assertEquals(182f,
            librarySearchBottomPadDp(25f, 1f, 340f, 170f), 0.01f)
    }

    @Test fun searchOverlaySlabGeometryV72() {
        // Dávid's slab: ~800dp tall, keyboard overlaying
        // (window did not shrink, effective IME 340),
        // status 24, 3-button nav 48. Panel content cap
        // must leave the full chrome: 800-24-340-172.
        assertEquals(264f, searchOverlayContentMaxDp(
            800f, 340f, 24f, 48f), 0.01f)
        // Column accounting: panel(content+24) + spacer
        // 10 + mode row 48 + spacer 10 + bar 58 + bottom
        // pad (340+14) fits the cap 800-24-8 exactly, so
        // the 58dp bar is never starved.
        val content = searchOverlayContentMaxDp(
            800f, 340f, 24f, 48f)
        val column = content + 24f + 10f + 48f + 10f +
            58f + searchOverlayBottomPadDp(340f, 48f)
        assertEquals(800f - 24f - 8f, column, 0.01f)
        // No keyboard: nav bar is the taller clearance.
        assertEquals(62f,
            searchOverlayBottomPadDp(0f, 48f), 0.01f)
        assertEquals(800f - 24f - 48f - 172f,
            searchOverlayContentMaxDp(800f, 0f, 24f, 48f),
            0.01f)
        // Gesture nav, window shrank fully (effective
        // IME 0, container already above keyboard at
        // 460): cap still positive and bar preserved.
        assertEquals(460f - 24f - 24f - 172f,
            searchOverlayContentMaxDp(460f, 0f, 24f, 24f),
            0.01f)
        // Very short landscape: floor, panel scrolls.
        assertEquals(72f, searchOverlayContentMaxDp(
            360f, 200f, 24f, 48f), 0.01f)
        // Tall inner screen: ceiling unchanged.
        assertEquals(560f, searchOverlayContentMaxDp(
            1200f, 0f, 24f, 24f), 0.01f)
    }

    @Test fun discoverDefaultsToNewsPlusEntertainment() {
        // v51: fresh / never-chosen -> combined; stored
        // choice wins; explicit old off stays off;
        // v23/v24 social still migrates.
        assertEquals("combined", defaultLeftPageMode(null, null))
        assertEquals("combined", defaultLeftPageMode(null, true))
        assertEquals("off", defaultLeftPageMode(null, false))
        assertEquals("news", defaultLeftPageMode("news", null))
        assertEquals("widgets",
            defaultLeftPageMode("widgets", true))
        assertEquals("off", defaultLeftPageMode("off", true))
        assertEquals("entertainment",
            defaultLeftPageMode("social", null))
    }

    @Test fun editTapTopRowWidgetInsideGridV52() {
        // Page-2 top-row widget Edit pill: local tap y=300
        // in the status-padded box, root offset y=84
        // (status bar), grid root top=340. Unconverted
        // 300 < 340 read as outside -> page edit closed.
        assertTrue(editTapInsideGrid(
            500f, 300f, 0f, 84f, 40f, 340f, 800f, 1200f))
        // Genuinely above the grid still exits.
        assertTrue(!editTapInsideGrid(
            500f, 200f, 0f, 84f, 40f, 340f, 800f, 1200f))
        // Below / beside still exits.
        assertTrue(!editTapInsideGrid(
            500f, 1600f, 0f, 84f, 40f, 340f, 800f, 1200f))
        assertTrue(!editTapInsideGrid(
            900f, 300f, 0f, 84f, 40f, 340f, 800f, 1200f))
    }

    @Test fun alarmLineShowsClosestAlarm() {
        val cal = java.util.Calendar.getInstance(
            java.util.TimeZone.getTimeZone("Europe/London"))
        cal.set(2026, 11, 18, 7, 30, 0)
        cal.set(java.util.Calendar.MILLISECOND, 0)
        val text = alarmText(cal.timeInMillis)
        assertTrue(text.startsWith("Alarm "))
        assertTrue(text.contains("18 Dec"))
        assertTrue(text.contains("07:30"))
    }


    @Test fun edgeFadeOnlyOnceScrolledOutOfBounds() {
        // v53: beginning/end unfaded at rest, ramp over
        // the fade width, full once past it.
        assertEquals(0f, edgeFadeStrength(0f, 100f), 0.001f)
        assertEquals(0f, edgeFadeStrength(-5f, 100f), 0.001f)
        assertEquals(0.5f, edgeFadeStrength(15f, 100f), 0.001f)
        // v59: a label-height beyond the edge fades fully
        assertEquals(1f, edgeFadeStrength(30f, 100f), 0.001f)
        assertEquals(1f, edgeFadeStrength(100f, 100f), 0.001f)
        assertEquals(1f, edgeFadeStrength(999f, 100f), 0.001f)
    }


    @Test fun widgetSpanFreeExactLandingV54() {
        val occ = setOf(0 to 0, 1 to 0, 2 to 2)
        // 4x2 clock-like span clear below the top row.
        assertTrue(widgetSpanFree(occ, 4, 5, 0, 3, 4, 2))
        // Overlaps an occupied cell.
        assertTrue(!widgetSpanFree(occ, 4, 5, 0, 0, 4, 2))
        assertTrue(!widgetSpanFree(occ, 4, 5, 1, 2, 2, 1))
        // Out of bounds on every side.
        assertTrue(!widgetSpanFree(occ, 4, 5, -1, 3, 2, 1))
        assertTrue(!widgetSpanFree(occ, 4, 5, 3, 3, 2, 1))
        assertTrue(!widgetSpanFree(occ, 4, 5, 0, 4, 2, 2))
        assertTrue(!widgetSpanFree(occ, 4, 5, 0, -1, 2, 1))
    }

    @Test fun appFilterComponentParsingV54() {
        assertEquals("com.a/com.a.Main",
            parseAppFilterComponent(
                "ComponentInfo{com.a/com.a.Main}"))
        assertEquals("com.a/com.a.Main",
            parseAppFilterComponent("com.a/.Main"))
        assertEquals("com.a/com.a.Main",
            parseAppFilterComponent(" com.a/com.a.Main "))
        assertNull( parseAppFilterComponent(null))
        assertNull( parseAppFilterComponent(""))
        assertNull( parseAppFilterComponent("nonsense"))
        assertNull( parseAppFilterComponent("ComponentInfo{}"))
    }

    @Test fun materialYouTonesAndModeV54() {
        val seed = 0xFF5B6CFF.toInt()
        val dark = materialYouTones(seed, dark = true)
        val light = materialYouTones(seed, dark = false)
        // Dark primary is a light tone (dot reads on dark
        // surfaces); light primary is deeper (reads on light).
        fun value(argb: Int): Float = maxOf(
            (argb shr 16) and 0xFF, (argb shr 8) and 0xFF,
            argb and 0xFF) / 255f
        assertTrue(value(dark.primary) > 0.8f)
        assertTrue(value(light.primary) < 0.8f)
        assertTrue(dark.primary != light.primary)
        assertNull( materialYouSeed("system"))
        assertEquals(seed, materialYouSeed("indigo"))
        assertTrue(materialYouDark("dark", systemDark = false))
        assertTrue(!materialYouDark("light", systemDark = true))
        assertTrue(materialYouDark("system", systemDark = true))
        assertTrue(!materialYouDark("system", systemDark = false))
    }

    @Test fun capsuleLastOneCancellableV54() {
        // v87 supersedes v54: swipe up on the only
        // card does nothing (scroll only).
        IslandState.events.value = listOf(IslandEvent(
            id = 1, appLabel = "Test", pkg = "com.test",
            title = "t", text = "", ongoing = false,
            contentIntent = null, key = "k1"))
        IslandState.selectedKey.value = "k1"
        IslandState.mode.value = CapsuleMode.Expanded
        IslandState.swipeCard(1)
        assertTrue(IslandState.events.value.size == 1)
        assertTrue(IslandState.selectedKey.value == "k1")
        assertTrue(IslandState.mode.value ==
            CapsuleMode.Expanded)
        IslandState.swipeCard(-1)
        assertTrue(IslandState.events.value.size == 1)
        assertTrue(IslandState.mode.value ==
            CapsuleMode.Expanded)
    }

    @Test fun iconScopeV55() {
        // Whole launcher: styled everywhere.
        assertEquals("styled",
            scopedIcon("whole", "home", "styled", "orig"))
        assertEquals("styled",
            scopedIcon("whole", "library", "styled", "orig"))
        assertEquals("styled",
            scopedIcon("whole", "search", "styled", "orig"))
        // Home pages only: styled at home, original elsewhere.
        assertEquals("styled",
            scopedIcon("home", "home", "styled", "orig"))
        assertEquals("orig",
            scopedIcon("home", "library", "styled", "orig"))
        assertEquals("orig",
            scopedIcon("home", "search", "styled", "orig"))
        // Missing original falls back to styled, never blank.
        assertEquals("styled",
            scopedIcon<String>("home", "library", "styled", null))
    }

    @Test fun pageSwipeSuppressesLongPressV55() {
        InteractionGuard.setPageSwiping(true)
        assertTrue(InteractionGuard.pageSwiping)
        assertTrue(InteractionGuard.longPressSuppressed())
        InteractionGuard.setPageSwiping(false)
        assertTrue(!InteractionGuard.pageSwiping)
        // 400ms tail: a timer started during the swipe that
        // fires just after release is still suppressed.
        assertTrue(InteractionGuard.longPressSuppressed())
    }

    @Test fun coffeeCombinationV55() {
        assertEquals(listOf("coffee_1"), coffeeCombination(1))
        assertEquals(listOf("coffee_5", "coffee_1", "coffee_1"),
            coffeeCombination(7))
        assertEquals(listOf("coffee_10", "coffee_5", "coffee_3",
            "coffee_1"), coffeeCombination(19))
        assertTrue(coffeeCombination(0).isEmpty())
        assertTrue(coffeeCombination(101).isEmpty())
    }

    @Test fun settingsTreePathsV55() {
        assertEquals("home" to "clock",
            resolveSettingsPath("home/clock"))
        assertEquals("home" to "layout",
            resolveSettingsPath("layout"))
        assertEquals("library" to "hidden",
            resolveSettingsPath("hidden"))
        assertEquals("about" to "support",
            resolveSettingsPath("support"))
        // v195 (blueprint L10): the "coffee" deep link
        // is gone — no user-facing coffee anywhere.
        assertEquals(null to null,
            resolveSettingsPath("coffee"))
        assertEquals(null to null, resolveSettingsPath("root"))
        // Every leaf id is unique within its top category.
        settingsTree.forEach { top ->
            assertEquals(top.leaves.size,
                top.leaves.map { it.id }.distinct().size)
        }
    }

    @Test fun widgetCrossPageEdgeTargets() {
        // v56: same one-page-at-a-time edge turn as icons,
        // never past the ends, never a silently created page.
        assertEquals(1, widgetEdgeTarget(0, 1, 3))
        assertEquals(2, widgetEdgeTarget(1, 1, 3))
        assertNull( widgetEdgeTarget(2, 1, 3))
        assertEquals(0, widgetEdgeTarget(1, -1, 3))
        assertNull( widgetEdgeTarget(0, -1, 3))
        // Widgets/Discover page steps right onto page 1.
        assertEquals(0, widgetEdgeTarget(-2, 1, 3))
        assertNull( widgetEdgeTarget(-2, -1, 3))
        assertNull( widgetEdgeTarget(0, 0, 3))
        assertNull( widgetEdgeTarget(0, 1, 0))
    }

    @Test fun widgetLandingCellClampsSpanInsideGrid() {
        // Grid at (100,200), 90px cells, 4x5, span 2x2.
        assertEquals(0 to 0, widgetLandingCell(
            100f, 200f, 100f, 200f, 90f, 90f, 4, 5, 2, 2))
        assertEquals(1 to 2, widgetLandingCell(
            195f, 385f, 100f, 200f, 90f, 90f, 4, 5, 2, 2))
        // Past the far edge: clamped so the span still fits.
        assertEquals(2 to 3, widgetLandingCell(
            900f, 900f, 100f, 200f, 90f, 90f, 4, 5, 2, 2))
        // Before the near edge clamps to zero.
        assertEquals(0 to 0, widgetLandingCell(
            -500f, -500f, 100f, 200f, 90f, 90f, 4, 5, 2, 2))
        // Degenerate geometry never crashes.
        assertEquals(0 to 0, widgetLandingCell(
            10f, 10f, 0f, 0f, 0f, 0f, 4, 5, 2, 2))
    }

    @Test fun widgetScaleUpSpansV57() {
        // Barney's example: 1x2-only widget at 200% fills 2x4.
        assertEquals(2, widgetScaledSpan(1, 200))
        assertEquals(4, widgetScaledSpan(2, 200))
        // 150%: footprint rounds up so scaled content fits.
        assertEquals(2, widgetScaledSpan(1, 150))
        assertEquals(3, widgetScaledSpan(2, 150))
        assertEquals(5, widgetScaledSpan(4, 125))
        assertEquals(4, widgetScaledSpan(4, 100))
        // Native span recovered from footprint at
        // scale-up steps; scale-down rounding is not
        // invertible, so v119 stores the native span
        // (V119Test covers exact restore).
        for (pct in WIDGET_SCALE_OPTIONS.filter { it >= 100 })
            for (native in 1..4)
                assertEquals(native, widgetNativeSpan(
                    widgetScaledSpan(native, pct), pct))
        // Persistence: 7-field round trip, old 6-field = 100%.
        val w = PlacedWidget(1, 42, 2, 4, 0, 1, 200)
        assertEquals(listOf(w), parseWidgets(encodeWidgets(listOf(w))))
        assertEquals(100, parseWidgets("1|42|2|4|0|1")[0].scalePct)
        assertEquals(100, parseWidgets("1|42|2|4")[0].scalePct)
    }

    @Test fun hiddenAppsBackNotOverriddenByStaleHomeResetV57() {
        // Fresh process: no home press yet.
        assertEquals(false, homeResetShouldRun(0, 0))
        // Home press while HomeScreen mounted: runs, handled.
        assertEquals(true, homeResetShouldRun(1, 0))
        // Return from hidden apps: remount, same counter,
        // must NOT reset to home page (Library return wins).
        assertEquals(false, homeResetShouldRun(1, 1))
        // Home press while vault open: new counter, runs.
        assertEquals(true, homeResetShouldRun(2, 1))
    }

    @Test fun liveCapsuleRetractsAfter2sV58() {
        // Ongoing (non-ringing) live activity: pancake once
        // the 2s window ends, in overlay and launcher.
        assertEquals(1, overlayCapsulePhase(
            true, false, false, false, 100, 200))
        assertEquals(2, overlayCapsulePhase(
            true, false, false, false, 200, 200))
        // Ringing call stays full past the window.
        assertEquals(1, overlayCapsulePhase(
            true, false, false, true, 999, 200))
        assertTrue(launcherLivePancaked(true, false, false, 200, 200))
        assertEquals(false,
            launcherLivePancaked(true, false, false, 100, 200))
        assertEquals(false,
            launcherLivePancaked(true, true, false, 999, 200))
        assertEquals(false,
            launcherLivePancaked(true, false, true, 999, 200))
        assertEquals(false,
            launcherLivePancaked(false, false, false, 999, 200))
        // Ringing detection: CallStyle incoming, answer/
        // decline labels (incl. Hungarian), not hang-up.
        assertTrue(callIsRinging(emptyList(), emptyList(), 1))
        assertTrue(callIsRinging(
            listOf("Answer", "Decline"), emptyList(), 0))
        assertTrue(callIsRinging(
            listOf("Fogadás", "Elutasítás"), emptyList(), 0))
        assertEquals(false, callIsRinging(
            listOf("Hang up", "Mute"), emptyList(), 2))
        assertTrue(isLiveActivity(true, false, false))
        assertTrue(isLiveActivity(false, true, false))
        assertEquals(false, isLiveActivity(false, false, false))
    }

    @Test fun languageResolveV58() {
        assertEquals("hu", resolveLanguage("system", "hu"))
        assertEquals("en", resolveLanguage("system", "xx"))
        assertEquals("de", resolveLanguage("de", "hu"))
        assertEquals("ar", resolveLanguage("ar", "en"))
        assertTrue(languageOptions.size >= 20)
        assertTrue(languageOptions.any { it.tag == "hu" })
        assertTrue(languageOptions.any { it.tag == "ar" })
        assertTrue(languageOptions.any { it.tag == "zh" })
    }

    @Test fun customFeedUrlAndEncodingV58() {
        assertEquals("https://example.com/feed.xml",
            validateFeedUrl(" https://example.com/feed.xml "))
        assertEquals("http://example.com/rss",
            validateFeedUrl("http://example.com/rss"))
        assertEquals(null, validateFeedUrl("example.com/feed"))
        assertEquals(null, validateFeedUrl("ftp://example.com/x"))
        assertEquals(null, validateFeedUrl(""))
        assertEquals(null,
            validateFeedUrl("https://exa mple.com/feed"))
        val feeds = listOf(
            CustomFeed("custom-1", "My Feed",
                "https://example.com/a?x=1&y=2", "news", true),
            CustomFeed("custom-2", "Fun",
                "https://example.com/b", "entertainment", false))
        assertEquals(feeds,
            decodeCustomFeeds(encodeCustomFeeds(feeds)))
        assertEquals(emptyList<CustomFeed>(),
            decodeCustomFeeds(null))
    }

    @Test fun discoverCountriesExpandedV58() {
        assertTrue(newsCountries.size >= 60)
        for (code in listOf("GB", "HU", "ES", "PL", "UA",
                "JP", "BR", "IN", "INT"))
            assertTrue(newsCountries.any { it.first == code })
        // Every country has a Google News edition source.
        for ((code, _) in newsCountries) {
            val id = when (code) {
                "GB" -> "google"; "INT" -> "google-int"
                else -> "google-" + code.lowercase() }
            assertTrue(newsSources.any {
                it.id == id && it.country == code })
        }
        assertEquals("🌍", countryFlag("INT"))
        assertTrue(countryFlag("HU").isNotBlank())
    }

    @Test fun iconShapesV58() {
        assertEquals("squircle", iconShapeOptions.first().first)
        for (id in listOf("circle", "rounded", "square",
                "teardrop", "hexagon", "octagon", "diamond",
                "flower"))
            assertTrue(iconShapeOptions.any { it.first == id })
        assertEquals(6, iconShapePolygon("hexagon").size)
        assertEquals(8, iconShapePolygon("octagon").size)
        assertEquals(4, iconShapePolygon("diamond").size)
        assertTrue(iconShapePolygon("hexagon").all {
            it.first in 0f..1f && it.second in 0f..1f })
        // Shape is part of the icon cache signature.
        assertTrue(IconStyleConfig(shape = "circle").signature
            .contains("circle"))
    }

    @Test fun searchProvidersV58() {
        assertEquals("google", searchProviders.first().id)
        assertEquals(8, searchProviders.size)
        val ddg = searchProviderOf("duckduckgo")
        assertEquals("https://duckduckgo.com/?q=a%20b%26c",
            providerSearchUrl(ddg, " a b&c "))
        assertEquals("google",
            searchProviderOf("nope").id)
        assertTrue(searchProviderOf("ecosia")
            .suggestUrl == null)
    }

    @Test fun hungarianChromeV59() {
        // v59 (Barney: translations did not happen): the
        // chrome strings from his Hungarian screenshots
        // must resolve in Hungarian, not fall back.
        I18nState.applyChoice("hu")
        try {
            for (key in listOf("Apps", "Arrange",
                    "Add page", "Remove", "Grid", "Dock",
                    "Partly cloudy", "Alarm",
                    "News + Entertainment", "Health",
                    "Culture", "Ask every time",
                    "Automatic dock", "Settings",
                    "App Library", "Hidden apps"))
                assertTrue(key, tr(key) != key)
        } finally {
            I18nState.applyChoice("system")
        }
    }

    @Test fun iconShapeGlyphInsetV60() {
        // v60: no 1.18x bitmap scale (it cropped glyphs).
        // Squircle unchanged; other shapes draw the
        // background full-tile and the glyph at 86%
        // (7% inset each side), its squircle proportion.
        assertEquals(0f, iconGlyphInsetFraction("squircle"),
            0.001f)
        for (id in listOf("circle", "rounded", "square",
                "teardrop", "hexagon", "octagon", "diamond",
                "flower"))
            assertEquals(id, 0.07f,
                iconGlyphInsetFraction(id), 0.001f)
    }

    @Test fun libraryFittedTileWidthV60() {
        // Inner landscape near-fit: 15 tiles, 5 cols,
        // wide content, short grid -> shrink to fit.
        val fitted = libraryFittedTileWidth(
            contentWidthDp = 980f, gridHeightDp = 520f,
            itemCount = 15, columns = 5)
        assertTrue(fitted != null && fitted > 100f)
        // Already fits -> normal grid.
        assertNull(libraryFittedTileWidth(
            980f, 900f, 15, 5))
        // Far from fitting (outer portrait, many rows)
        // -> scroll instead of tiny tiles.
        assertNull(libraryFittedTileWidth(
            360f, 600f, 30, 3))
        // Invalid inputs.
        assertNull(libraryFittedTileWidth(
            Float.NaN, 600f, 15, 5))
        assertNull(libraryFittedTileWidth(
            980f, 600f, 0, 5))
        assertNull(libraryFittedTileWidth(
            980f, 600f, 15, 0))
    }

    @Test fun appGridLayoutSideDockV71() {
        // Dávid: slab 360dp, side dock rail 92 + Library
        // 26dp padding each side = 216dp grid. Old maths:
        // 4 columns, 43.5dp cells, fixed 62dp icons.
        val side = appGridLayout(216f, 4)
        assertEquals(3, side.columns)
        assertTrue(side.cellDp >= 60f)
        assertTrue(side.iconDp <= side.cellDp - 6f + 0.01f)
        assertTrue(side.labelDp <= side.cellDp + 12f + 0.01f)
        // Bottom dock slab: full width, 4 columns kept.
        val bottom = appGridLayout(308f, 4)
        assertEquals(4, bottom.columns)
        assertTrue(bottom.iconDp <= 62f)
        // Inner landscape book Library: wide, columns kept.
        val inner = appGridLayout(656f, 7)
        assertEquals(7, inner.columns)
        assertEquals(62f, inner.iconDp, 0.01f)
        // Invalid width falls back, never zero columns.
        assertTrue(appGridLayout(Float.NaN, 4).columns >= 2)
    }

    @Test fun uninstallRouteV93() {
        assertEquals(UninstallRoute.DELETE,
            uninstallRoute(isSystemApp = false,
                isMainUser = true))
        assertEquals(UninstallRoute.APP_INFO,
            uninstallRoute(isSystemApp = true,
                isMainUser = true))
        assertEquals(UninstallRoute.APP_INFO,
            uninstallRoute(isSystemApp = false,
                isMainUser = false))
    }

    @Test fun dockNoDuplicatesV93() {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val unsafe = unsafeClass.getDeclaredField("theUnsafe")
            .apply { isAccessible = true }.get(null)
        val user = unsafeClass
            .getMethod("allocateInstance", Class::class.java)
            .invoke(unsafe, android.os.UserHandle::class.java)
            as android.os.UserHandle
        fun app(pkg: String, cls: String = "Main") =
            AppEntry(pkg, pkg, cls, user, "Other", null)
        val pinned = listOf(app("a"), app("folder", "f1"),
            app("a", "Other")) // dup pinned entry dropped
        val suggested = listOf(app("a"), app("b"),
            app("c"), app("d"))
        val recents = listOf(app("b"), app("e"),
            app("c"), app("f"), app("g"))
        val r = dedupeDockApps(pinned, suggested, recents,
            suggestedSlots = 2, recentSlots = 2,
            pinnedMemberKeys = setOf("b/Main"))
        // Pinned a + folder; b is inside the pinned
        // folder so suggested skips to c, d.
        assertEquals(listOf("a", "folder"),
            r.pinned.map { it.packageName })
        assertEquals(listOf("c", "d"),
            r.suggested.map { it.packageName })
        // Recents: b blocked (folder), e in, c already
        // suggested so skipped, f fills second slot.
        assertEquals(listOf("e", "f"),
            r.recents.map { it.packageName })
        // Over-fetched suggested past slots does not
        // block itself from recents.
        val r2 = dedupeDockApps(listOf(app("a")),
            listOf(app("b"), app("c")),
            listOf(app("c"), app("d")),
            suggestedSlots = 1, recentSlots = 2)
        assertEquals(listOf("b"),
            r2.suggested.map { it.packageName })
        assertEquals(listOf("c", "d"),
            r2.recents.map { it.packageName })
    }

    @Test fun dockSlotCountsPinnedFirstV71() {
        // Dávid: slab bottom dock extent 218dp beside the
        // search pill. Old maths: 1 pinned + 2 recents.
        assertEquals(5 to 0, dockSlotCounts(5, 2, 218))
        // v75: thickness over recents on bottom dock.
        assertEquals(3 to 0, dockSlotCounts(3, 2, 218))
        assertEquals(2 to 1, dockSlotCounts(2, 2, 218))
        // Slab 412 wide: 5 pinned big, recents yield.
        assertEquals(5 to 0, dockSlotCounts(5, 2, 320))
        assertTrue(dockIconSizeDp(5, 320, false) > 50f)
        // Tall side rail / wide inner bottom: 5 + 2 as before.
        assertEquals(5 to 2, dockSlotCounts(5, 2, 600))
        // Recents toggle off passes 0 recents: pinned only.
        assertEquals(5 to 0, dockSlotCounts(5, 0, 600))
        // Empty dock stays empty (add button path).
        assertEquals(0 to 0, dockSlotCounts(0, 0, 218))
        // Vertical rail: icon height has no padding
        // factor, 5 + 2 fits a shorter extent.
        assertEquals(5 to 2,
            dockSlotCounts(5, 2, 420, vertical = true))
    }

    @Test fun dockIconFitLastIconNotClippedV72() {
        // Barney screenshot: slab bottom dock, extent
        // 270 (412 screen - 142), 5 pinned. Old maths
        // gave 45dp icons whose real intrinsic width
        // (x1.10 AppIcon padding) overflowed the Row
        // and clipped the last icon. Fitted icon must
        // satisfy: padding + gaps + total x icon x 1.10
        // <= extent, exactly.
        val icon = dockIconFitDp(5, 270, divider = false)
        assertEquals(41.09f, icon, 0.01f)
        assertTrue(20f + 6f * 4 + 5f * icon * 1.10f <=
            270f + 0.01f)
        // With divider + recents: divider is a Row child
        // (extra gap) and 3dp wide.
        val withRecents = dockIconFitDp(4, 218,
            divider = true)
        assertTrue(20f + 6f * 4 + 3f +
            4f * withRecents * 1.10f <= 218f + 0.01f)
        // Vertical: height factor 1.0.
        assertEquals((600f - 20f - 6f * 7 - 3f) / 7f,
            dockIconFitDp(7, 600, divider = true,
                vertical = true), 0.01f)
        // Empty dock fallback.
        assertEquals(54f,
            dockIconFitDp(0, 218, divider = false), 0.01f)
    }

    @Test fun searchPillAnchorMatchesDockCentreV72() {
        // Full-size dock icons (inner): 58 + 18 padding
        // = 76 dock, pill pad 25 — the old fixed value.
        assertEquals(25f, searchPillBottomPadDp(58f), 0.01f)
        // Slab 5 pinned beside pill: icons fit to
        // ~41.09, dock ~59.09 tall, pill pad drops to
        // match home SearchDots centred on the dock.
        val slabIcon = dockIconSizeDp(5, 270,
            divider = false)
        assertEquals(41.09f, slabIcon, 0.01f)
        assertEquals(16.55f,
            searchPillBottomPadDp(slabIcon), 0.01f)
        // Pill centre == dock centre in both cases:
        // pad + 27 == 14 + (icon + 18) / 2.
        listOf(58f, slabIcon, 54f, 62f).forEach { icon ->
            assertEquals(14f + (icon + 18f) / 2f,
                searchPillBottomPadDp(icon) + 27f, 0.01f)
        }
    }

    @Test fun iconShapeInsetOnePixelV72() {
        // Dávid: ~1px flat cut at circle tangent points.
        // Mask inset is a hair over 1px at every size,
        // never enough to shrink the glyph visibly.
        assertEquals(1.25f, iconShapeInsetPx(55f), 0.01f)
        assertEquals(1.6f, iconShapeInsetPx(160f), 0.01f)
        assertEquals(2.5f, iconShapeInsetPx(400f), 0.01f)
        assertTrue(iconShapeInsetPx(160f) / 160f < 0.02f)
    }

    @Test fun wizardLanguageResolutionV60() {
        // Wizard starts in system language when supported.
        assertEquals("hu", resolveLanguage("system", "hu"))
        assertEquals("de", resolveLanguage("system", "DE"))
        // Unsupported system language -> English fallback.
        assertEquals("en", resolveLanguage("system", "xx"))
        // Chosen language wins over system, and persists
        // as the launcher choice (re-run starts there).
        assertEquals("hu", resolveLanguage("hu", "en"))
        assertEquals("en", resolveLanguage("en", "hu"))
    }

    @Test fun hungarianChromeV60() {
        I18nState.applyChoice("hu")
        try {
            for (key in listOf("Sort", "Clock", "Tools",
                    "System", "Other", "Weather loading\u2026",
                    "Grid size", "Change PIN", "Set PIN",
                    "Haptic intensity", "Step", "of",
                    "Get started", "Finish", "Continue",
                    "System language", "m ago", "h ago",
                    "d ago", "Suggested", "Social"))
                assertTrue(key, tr(key) != key)
        } finally {
            I18nState.applyChoice("system")
        }
    }

    @Test fun noUntranslatedTrKeysV60() {
        // Lint-style guard: every literal tr("...") key in
        // main sources must have a Hungarian translation,
        // so a new hardcoded chrome string cannot regress
        // silently. Allowlist: glyphs/placeholders/proper
        // nouns whose Hungarian form is identical/absent.
        val allow = setOf("Aa", "Bb",
            "android, GalaxyFold, Poole",
            "https://example.com/feed.xml",
            // Hungarian form identical to English:
            "Boo(k) Launcher 0.60.0", "Boo(k) Launcher",
            "Edge", "Maximum",
            "PIN", "Widget", "min")
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        assertTrue("source dir found: " +
            dir.absolutePath, dir.isDirectory)
        val re = Regex("""\btr\("((?:\\.|[^"\\])*)"\)""")
        val missing = sortedSetOf<String>()
        I18nState.applyChoice("hu")
        try {
            dir.listFiles { f -> f.extension == "kt" }
                ?.filter { it.name != "I18n.kt" }
                ?.forEach { f ->
                    for (m in re.findAll(f.readText())) {
                        val raw = m.groupValues[1]
                        if (raw.contains('$')) continue
                        // Decode Kotlin escapes in source.
                        val decoded = raw
                            .replace("\\\\", "\u0001")
                            .replace("\\\"", "\"")
                            .replace("\\n", "\n")
                            .replace("\\t", "\t")
                            .let { k -> Regex(
                                "\\\\u([0-9a-fA-F]{4})")
                                .replace(k) {
                                    it.groupValues[1]
                                        .toInt(16).toChar()
                                        .toString()
                                } }
                            .replace("\u0001", "\\")
                        if (decoded in allow) continue
                        if (tr(decoded) == decoded)
                            missing.add(
                                f.name + ": " + decoded)
                    }
                }
        } finally {
            I18nState.applyChoice("system")
        }
        assertTrue("untranslated tr() keys: " + missing,
            missing.isEmpty())
    }

    // v61: page-edit toolbar labels shrink to fit 56dp.
    @Test fun editLabelFontShrinksForLongLabels() {
        assertEquals(9.5f, editLabelFontSp("Grid"), 0.01f)
        assertEquals(9f, editLabelFontSp("Új oldal"), 0.01f)
        assertTrue(editLabelFontSp("Eltávolítás") < 9f)
        assertTrue(editLabelFontSp("Alkalmazások") <= 7.6f)
        assertTrue(editLabelFontSp("Seite hinzufügen") <= 7f)
        assertTrue(editLabelFontSp("Добавить страницу") <= 7f)
    }

    // v61: minimised capsule wider than rail shifts
    // inward for a 10dp edge inset; single stays centred.
    @Test fun miniBubbleEdgeShift() {
        assertEquals(0f, miniBubbleEdgeShiftDp(1, 1, false, false), 0.01f)
        // v83 refinement: 2-icon bubble (79dp) is as
        // wide as the dock surface (78dp), so it
        // takes the dock inset; single (narrower)
        // keeps centred inset above.
        assertEquals(-0.5f, miniBubbleEdgeShiftDp(2, 2, false, false), 0.01f)
        val shift = miniBubbleEdgeShiftDp(2, 3, false, false)
        assertTrue(shift > 0f)
        // v83: right edge inset after shift = the
        // dock's rendered ~6dp (was 10dp)
        val w = miniBubbleWidthDp(2, 3, false, false)
        val inset = 92f - (92f / 2f + w / 2f - shift)
        assertEquals(CAPSULE_WIDE_EDGE_INSET_DP, inset, 0.01f)
        assertEquals(6f, CAPSULE_WIDE_EDGE_INSET_DP, 0.01f)
        assertTrue(miniBubbleEdgeShiftDp(2, 3, true, false) > shift)
    }

    // v61: widget fills footprint inner+outer, all scales.
    @Test fun widgetFootprintMatrix() {
        // (cellW, cellH): outer, inner portrait,
        // inner landscape book half, inner full
        val surfaces = listOf(
            82f to 97f, 110f to 130f, 128f to 118f, 150f to 120f)
        for ((cw, ch) in surfaces) for (scale in
            listOf(100, 125, 150, 200)) {
            val (foot, native) = widgetFootprintDp(
                3, 2, cw, ch, scale)
            val f = scale / 100f
            assertEquals(foot.first, native.first * f, 0.01f)
            assertEquals(foot.second, native.second * f, 0.01f)
            assertTrue(foot.first > 0f && foot.second > 0f)
        }
        // inner footprint differs from outer (options must
        // re-push on fold, never keep outer size)
        val outer = widgetFootprintDp(3, 2, 82f, 97f, 100)
        val inner = widgetFootprintDp(3, 2, 128f, 118f, 100)
        assertTrue(inner.first.first > outer.first.first)
    }

    // v62: newly installed apps must appear in library/search.
    @Test fun inventoryFingerprintDetectsChanges() {
        val base = listOf("a/A/0/App/100", "b/B/0/Bee/200")
        // Order-insensitive, stable.
        assertEquals(inventoryFingerprintOf(base),
            inventoryFingerprintOf(base.reversed()))
        // Install / uninstall / update (lastUpdateTime) /
        // label change / work-profile entry all move it.
        assertTrue(inventoryFingerprintOf(base) !=
            inventoryFingerprintOf(base + "c/C/0/Cee/300"))
        assertTrue(inventoryFingerprintOf(base) !=
            inventoryFingerprintOf(base.drop(1)))
        assertTrue(inventoryFingerprintOf(base) !=
            inventoryFingerprintOf(
                listOf("a/A/0/App/101", "b/B/0/Bee/200")))
        assertTrue(inventoryFingerprintOf(base) !=
            inventoryFingerprintOf(
                listOf("a/A/0/Renamed/100", "b/B/0/Bee/200")))
        assertTrue(inventoryFingerprintOf(base) !=
            inventoryFingerprintOf(base + "a/A/10/App/100"))
    }

    @Test fun inventoryReloadDecision() {
        val fp = inventoryFingerprintOf(listOf("a/A/0/App/100"))
        // Fresh cache, nothing changed: no reload (battery).
        assertFalse(inventoryNeedsReload(true, false, fp, fp))
        // Dirty (package callback / icon-style change): reload.
        assertTrue(inventoryNeedsReload(true, true, fp, fp))
        // Fingerprint moved (missed callback): reload.
        assertTrue(inventoryNeedsReload(true, false, fp, fp + 1))
        // No cache / unknown fingerprint: reload.
        assertTrue(inventoryNeedsReload(false, false, fp, fp))
        assertTrue(inventoryNeedsReload(true, false, null, fp))
    }

    // v62: library search ranking stability (Barney video).
    @Test fun searchRankingPrefixAndUsage() {
        // Stub android.jar: allocate a UserHandle without
        // calling stubbed Process.myUserHandle().
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val unsafe = unsafeClass.getDeclaredField("theUnsafe")
            .apply { isAccessible = true }.get(null)
        val user = unsafeClass
            .getMethod("allocateInstance", Class::class.java)
            .invoke(unsafe, android.os.UserHandle::class.java)
            as android.os.UserHandle
        fun app(label: String, pkg: String) = AppEntry(
            label, pkg, "Main", user, "Other", null)
        val apps = listOf(
            app("Mesh", "com.mesh"),
            app("Messages", "com.messages"),
            app("Messenger", "com.messenger"),
            app("GameSir", "com.gamesir"),
            app("Camera", "com.camera"))
        val usage = mapOf("com.messages" to 50,
            "com.messenger" to 40, "com.mesh" to 1)
        val r = searchApps(apps, "mes", usage = usage)
            .map { it.label }
        // v191 (audit H5): ranking is DETERMINISTIC —
        // exact score first (Mesh 14, Messages 18,
        // Messenger 19 for "mes"); usage is only a
        // bounded tie-break among IDENTICAL scores and
        // cannot reorder score classes. (Pre-v191 this
        // asserted the usage-first band order the audit
        // struck down.)
        assertEquals(listOf("Mesh", "Messages", "Messenger"),
            r.take(3))
        assertTrue("GameSir" in r)
        assertFalse("Camera" in r)
        // Deterministic: same query, same order, every
        // time — and invariant under a wildly different
        // usage map.
        assertEquals(r, searchApps(apps, "mes", usage = usage)
            .map { it.label })
        assertEquals(r, searchApps(apps, "mes",
            usage = mapOf("com.mesh" to 100_000))
            .map { it.label })
        // Exact match beats everything.
        assertEquals("Mesh",
            searchApps(apps, "mesh", usage = usage)
                .first().label)
    }

    // v68: capsule action dispatch mapping (Barney: End
    // call button just opened the app). Semantic values:
    // REPLY=1, MARK_AS_READ=2, DELETE=4, ARCHIVE=5.
    @Test fun capsuleActionKindMapping() {
        assertEquals(CapsuleActionKind.EndCall,
            capsuleActionKind("End call", 0, false))
        assertEquals(CapsuleActionKind.EndCall,
            capsuleActionKind("Hang up", 0, false))
        assertEquals(CapsuleActionKind.EndCall,
            capsuleActionKind("Decline", 0, false))
        assertEquals(CapsuleActionKind.Answer,
            capsuleActionKind("Answer", 0, false))
        // RemoteInput wins whatever the label language.
        assertEquals(CapsuleActionKind.Reply,
            capsuleActionKind("Válasz", 0, true))
        assertEquals(CapsuleActionKind.Reply,
            capsuleActionKind("Reply", 1, false))
        assertEquals(CapsuleActionKind.Dismissive,
            capsuleActionKind("Mark as read", 2, false))
        assertEquals(CapsuleActionKind.Dismissive,
            capsuleActionKind("Archive", 5, false))
        assertEquals(CapsuleActionKind.Generic,
            capsuleActionKind("Mute", 6, false))
        assertEquals(CapsuleActionKind.Generic,
            capsuleActionKind("Snooze", 0, false))
    }

    @Test fun capsuleAfterActionMapping() {
        // v69: End call minimises pending verification —
        // dismissing hid a still-live call (Barney video).
        assertEquals(CapsuleAfterAction.Minimise,
            capsuleAfterAction(CapsuleActionKind.EndCall))
        assertEquals(CapsuleAfterAction.DismissCapsule,
            capsuleAfterAction(CapsuleActionKind.Dismissive))
        assertEquals(CapsuleAfterAction.Minimise,
            capsuleAfterAction(CapsuleActionKind.Answer))
        assertEquals(CapsuleAfterAction.Stay,
            capsuleAfterAction(CapsuleActionKind.Generic))
        assertEquals(CapsuleAfterAction.Stay,
            capsuleAfterAction(CapsuleActionKind.Reply))
    }

    @Test fun ongoingCallNeverPancakesV69() {
        // Ongoing call = callActive: full bubble in the
        // overlay and launcher long past the 2s window,
        // and on the Library/search too.
        // v104: only ringing stays full; ongoing
        // pancakes after the window (see
        // V104CapsuleTest). Pure phase helpers below
        // still take callActive = ringing.
        assertTrue(capsuleCallStaysFull(true, true))
        assertEquals(false, capsuleCallStaysFull(true, false))
        assertEquals(1, overlayCapsulePhase(
            true, false, false, true, 999_999, 200))
        assertEquals(false,
            launcherLivePancaked(true, true, false, 999_999, 200))
        assertEquals(false, libraryCapsulePancaked(
            true, true, false, true, false))
        assertEquals(false, overlayReFullSuppressed(
            1000, 500, false, true))
        // Non-call live activity keeps the 2s pancake.
        assertEquals(2, overlayCapsulePhase(
            true, false, false, false, 999_999, 200))
        assertTrue(launcherLivePancaked(
            true, false, false, 999_999, 200))
        // 2 icons + call timer: container fits the
        // bubble with the 6dp dock edge inset (timer
        // was clipped to "0" in the 92dp rail).
        val w = miniBubbleWidthDp(2, 2, true, false)
        val container = miniCapsuleContainerWidthDp(2, 2, true, false)
        assertTrue(container >= w + 12f - 0.01f)
        assertEquals(92f,
            miniCapsuleContainerWidthDp(1, 1, false, false), 0.01f)
    }

    @Test fun backgroundTintSliderV70() {
        // Null tint: scheme scrims exactly as designed.
        assertTrue(duoTheme("light").scrimTop.alpha > 0.3f)
        assertTrue(duoTheme("glasslight").scrimMid.alpha > 0.2f)
        assertEquals(0f, duoTheme("light").homeShadow.alpha,
            0.001f)
        // Clear: no scrim either direction, white home
        // text + shadow so it cannot blend in.
        val clear = duoTheme("light", backgroundTint = 0f)
        assertEquals(0f, clear.scrimTop.alpha, 0.001f)
        assertEquals(0f, clear.scrimBottom.alpha, 0.001f)
        assertTrue(clear.homeText.red > 0.95f)
        assertTrue(clear.homeShadow.alpha > 0.4f)
        assertTrue(clear.isLight)
        // Tile text stays dark on light tiles at any tint.
        assertTrue(duoTheme("light", backgroundTint = 1f)
            .tileText.red < 0.2f)
        // Strong white: dark home text, shadow gone.
        val white = duoTheme("duo", backgroundTint = -1f)
        assertTrue(white.scrimBottom.red > 0.95f)
        assertTrue(white.scrimBottom.alpha > 0.55f)
        assertTrue(white.homeText.red < 0.2f)
        assertEquals(0f, white.homeShadow.alpha, 0.001f)
        // Strong black on Light: black scrim, white text.
        val black = duoTheme("light", backgroundTint = 1f)
        assertTrue(black.scrimBottom.red < 0.05f)
        assertTrue(black.homeText.red > 0.95f)
        // Smooth factor, monotonic across the slider.
        assertEquals(0f, tintHomeTextFactor(-1f), 0.001f)
        assertEquals(1f, tintHomeTextFactor(0f), 0.001f)
        assertEquals(1f, tintHomeTextFactor(1f), 0.001f)
        assertTrue(tintHomeTextFactor(-0.3f) in 0.05f..0.95f)
        // Slider defaults reproduce scheme washes:
        // Light white-strong, Dark black, glass-light
        // whiter than Light.
        assertTrue(defaultBackgroundTint(duoTheme("light"))
            < -0.7f)
        assertTrue(defaultBackgroundTint(duoTheme("duo"))
            > 0.6f)
        assertTrue(defaultBackgroundTint(
            duoTheme("glasslight")) <
            defaultBackgroundTint(duoTheme("light")))
        // v69 ids map to base schemes (migration safety).
        assertTrue(duoTheme("lightclear").isLight)
        assertTrue(duoTheme("glasslightclear").glassLight)
        // Pill labels shrink for long translations.
        assertTrue(editPillFontSp("Einstellungen") <
            editPillFontSp("Done"))
        assertTrue(editPillFontSp("Налаштування") <= 12f)
    }

    @Test fun orphanCapsuleReconcileV70() {
        // Shade keys authoritative; test event exempt.
        assertEquals(setOf("gone"),
            orphanCapsuleKeys(
                listOf("live", "gone", "test"),
                setOf("live")))
        assertTrue(orphanCapsuleKeys(
            listOf("test"), emptySet()).isEmpty())
        assertTrue(orphanCapsuleKeys(
            listOf("a", "b"), setOf("a", "b")).isEmpty())
    }

    @Test fun assistantChoiceResolutionV70() {
        // Dávid: Gemini is default (Google-app hosted),
        // selected directly must count as default.
        assertTrue(assistantChoiceIsDefault("gemini",
            "com.google.android.googlequicksearchbox"))
        assertTrue(assistantChoiceIsDefault("gemini",
            "com.google.android.apps.bard"))
        assertTrue(assistantChoiceIsDefault("system", null))
        assertTrue(assistantChoiceIsDefault("bixby",
            "com.samsung.android.bixby.agent"))
        assertFalse(assistantChoiceIsDefault("gemini",
            "com.samsung.android.bixby.agent"))
        assertFalse(assistantChoiceIsDefault("bixby", null))
        assertFalse(assistantChoiceIsDefault("chatgpt",
            "com.google.android.googlequicksearchbox"))
    }

    @Test fun labelFitNeverBreaksMidWordV70() {
        // Homepage in a slab 4-across card (~52dp label
        // width, Barney screenshot) shrinks below 12sp;
        // in a 2x2 card it fits at full size.
        assertTrue(fitLabelFontSp("Homepage", 52f, 12f) < 12f)
        assertEquals(12f,
            fitLabelFontSp("Homepage", 140f, 12f), 0.01f)
        // Longest translations fit their longest word in a
        // 3-across slab card (~88dp) above the floor.
        for (label in listOf("Benachrichtigungen",
                "Schnelleinstellungen", "Entretenimiento",
                "Bibliotecă de aplicații",
                "Pages d'accueil uniquement")) {
            val sp = fitLabelFontSp(label, 88f, 12f)
            val longest = label.split(" ")
                .maxOf { it.length }
            assertTrue("$label at $sp",
                longest * 0.56f * sp <= 88.5f)
        }
        // Segmented: wraps at words, longest word fits.
        val seg = fitLabelFontSp(
            "Jusqu'à l'extinction de l'écran", 92f, 13f,
            minSp = 9.5f)
        assertTrue(12 * 0.56f * seg <= 92.5f)
        // CJK full-width factor.
        assertTrue(fitLabelFontSp("ネイティブフィード", 88f, 12f)
            < 10f)
        // 4-across drops to 2x2 narrow, stays wide.
        assertEquals(2, visualChoiceColumns(4, 328f))
        assertEquals(2, visualChoiceColumns(4, 360f))
        assertEquals(4, visualChoiceColumns(4, 520f))
        assertEquals(3, visualChoiceColumns(3, 328f))
        assertEquals(2, visualChoiceColumns(2, 328f))
    }

    @Test fun widgetTouchMappingScaledV73() {
        // Whole scaled footprint maps into native bounds:
        // corners/edges at every offered scale.
        for (pct in WIDGET_SCALE_OPTIONS) {
            val (foot, native) = widgetFootprintDp(
                4, 2, 82f, 97f, pct)
            val (nx, ny) = widgetTouchToNative(
                foot.first, foot.second, pct)
            assertEquals(native.first, nx, 0.01f)
            assertEquals(native.second, ny, 0.01f)
            val (cx, cy) = widgetTouchToNative(
                foot.first / 2, foot.second / 2, pct)
            assertEquals(native.first / 2, cx, 0.01f)
            assertEquals(native.second / 2, cy, 0.01f)
        }
        // 200%: tap in the far half (outside the old
        // original-size region) still lands in-widget.
        val (x, y) = widgetTouchToNative(300f, 160f, 200)
        assertEquals(150f, x, 0.01f)
        assertEquals(80f, y, 0.01f)
    }

    // v74: scaled composition is the native picture
    // uniformly bigger — native centre/edges scaled
    // about the top-start pivot land on footprint
    // centre/edges at every scale/span/surface (the
    // child is measured at native size; measuring at
    // footprint size pushed the centre to the right/
    // bottom edge and cropped, Barney's video).
    @Test fun widgetScaledCompositionCentredV74() {
        val surfaces = listOf(
            82f to 97f, 110f to 130f, 128f to 118f,
            150f to 120f)
        for ((cw, ch) in surfaces)
        for ((cols, rows) in listOf(4 to 2, 3 to 2, 2 to 1))
        for (pct in WIDGET_SCALE_OPTIONS) {
            val (foot, native) = widgetFootprintDp(
                cols, rows, cw, ch, pct)
            val f = pct / 100f
            assertEquals(foot.first / 2,
                native.first / 2 * f, 0.01f)
            assertEquals(foot.second / 2,
                native.second / 2 * f, 0.01f)
            assertEquals(foot.first, native.first * f, 0.01f)
            assertEquals(foot.second, native.second * f, 0.01f)
        }
    }

    // v75: capsule media glyph vertical centring —
    // drawn geometry symmetric about y=12 midline.
    @Test fun mediaGlyphVerticallyCentredV75() {
        val tri = mediaPlayTriangle24()
        assertEquals(12f, (tri.minOf { it.second } +
            tri.maxOf { it.second }) / 2f, 0.001f)
        assertEquals(12f, tri[1].second, 0.001f)
        mediaPauseBars24().forEach { b ->
            assertEquals(12f, b[1] + b[3] / 2f, 0.001f) }
        // minimised box 12x22dp mapping stays centred
        val u = minOf(12f / 16f, 22f / 24f)
        val y0 = (22f - 24f * u) / 2f
        assertEquals(11f, y0 + 12f * u, 0.001f)
    }

    @Test fun bottomDockBandGeometryV76() {
        // Dock and pill share one centre line on every
        // page and in the taskbar copy; band top clears
        // the page indicator.
        assertEquals(bottomDockCentreDp(),
            bottomPillCentreDp(), 0.001f)
        assertEquals(12f, BOTTOM_DOCK_BOTTOM_DP, 0.001f)
        assertEquals(6f, BOTTOM_PILL_BOTTOM_DP, 0.001f)
        assertTrue(BOTTOM_BAND_TOP_DP >=
            BOTTOM_PILL_BOTTOM_DP + SEARCH_PILL_HEIGHT_DP)
        assertTrue(BOTTOM_BAND_TOP_DP >=
            BOTTOM_DOCK_BOTTOM_DP + BOTTOM_DOCK_HEIGHT_DP)
    }

    @Test fun searchPillFormPositionV77() {
        // Library form (104dp) at home position
        // (bottom 6dp): band fits pill exactly, no
        // 98dp squeeze; styles/reserves sane.
        assertEquals(110f, BOTTOM_BAND_TOP_DP, 0.001f)
        assertEquals(SEARCH_PILL_HEIGHT_DP,
            BOTTOM_BAND_TOP_DP - BOTTOM_PILL_BOTTOM_DP,
            0.001f)
        assertTrue(searchStyleValid("separate"))
        assertTrue(searchStyleValid("fused"))
        assertTrue(searchStyleValid("hidden"))
        assertTrue(!searchStyleValid("bogus"))
        assertTrue(bottomSearchReserveDp("separate") >
            bottomSearchReserveDp("fused"))
        // v79: fused lives inside the dock surface,
        // so outside reserve = hidden's margin only.
        assertEquals(bottomSearchReserveDp("hidden"),
            bottomSearchReserveDp("fused"))
        assertTrue(sideSearchReserveDp("separate") >
            sideSearchReserveDp("hidden"))
    }

    @Test fun miniCapsuleDedupeV77() {
        assertEquals(listOf("clock" to 2),
            miniCapsuleApps(listOf("clock", "clock")))
        assertEquals(listOf("a" to 2, "b" to 1),
            miniCapsuleApps(listOf("a", "b", "a")))
        assertEquals(emptyList<Pair<String, Int>>(),
            miniCapsuleApps(emptyList()))
    }

    @Test fun taskbarAndDockV78() {
        // Slide only along the dock's own axis.
        assertEquals(-104f to 0f,
            taskbarSlideOffsetDp("left", 1f))
        assertEquals(104f to 0f,
            taskbarSlideOffsetDp("right", 1f))
        assertEquals(0f to 128f,
            taskbarSlideOffsetDp("bottom", 1f))
        assertEquals(0f to 0f,
            taskbarSlideOffsetDp("bottom", 0f))
        // v122: split removed, drag up = pop-up only.
        assertEquals(null, taskbarDragHint(160f, -80f))
        assertEquals(null, taskbarDragHint(-160f, -80f))
        assertEquals("Pop-up window",
            taskbarDragHint(0f, -340f))
        assertEquals("Pop-up window",
            taskbarDragHint(160f, -160f))
        assertEquals(null, taskbarDragHint(20f, -30f))
        assertEquals(true, popupWindowAvailable("samsung", false))
        assertEquals(true, popupWindowAvailable("Google", true))
        assertEquals(false, popupWindowAvailable("Google", false))
        assertEquals(null,
            taskbarDragHint(0f, -160f, popupAvailable = false))
        // Bubble only Pixel + Android 17+.
        assertTrue(bubbleModeAvailable("Google", 37))
        assertTrue(!bubbleModeAvailable("Google", 36))
        assertTrue(!bubbleModeAvailable("samsung", 37))
        // v79: fused section reserved INSIDE the
        // dock; outside reserve is margin only.
        assertEquals(sideSearchReserveDp("hidden"),
            sideSearchReserveDp("fused"))
        assertTrue(fusedSearchExtraDp(true) >= 90)
    }

    @Test fun fusedSearchAndHandleV79() {
        // Handle at least as invisible as the capsule
        // pancake (0.45 fill, 10dp wide, framed dots
        // 0.75): fainter fill/dots, slimmer sliver.
        assertTrue(TASKBAR_HANDLE_FILL_ALPHA < 0.45f)
        assertTrue(TASKBAR_HANDLE_DOT_ALPHA < 0.75f)
        assertTrue(TASKBAR_HANDLE_SIDE_WIDTH_DP < 10f)
        assertTrue(TASKBAR_HANDLE_BOTTOM_HEIGHT_DP < 10f)
        // Side dock + fused: whole column (icons,
        // dividers, both search dots) fits its
        // container at every plausible screen height
        // — the magnifier can never clip again.
        for (screenH in 640..960 step 40) {
            val container = screenH - 72 -
                sideSearchReserveDp("fused")
            val fit = container - fusedSearchExtraDp(true)
            val (favs, recs) = dockSlotCounts(5, 2, fit,
                vertical = true)
            val total = favs + recs
            val icon = dockIconSizeDp(total, fit,
                divider = recs > 0, vertical = true)
            val children = total +
                (if (recs > 0) 1 else 0) + 2
            val dockH = 20f + total * icon +
                (if (recs > 0) 3f else 0f) + 3f + 78f +
                6f * (children - 1)
            assertTrue("side fused H=$screenH dock=$dockH" +
                " container=$container",
                dockH <= container + 0.5f)
        }
        // Bottom dock + fused: whole row fits the
        // band width at slab and inner widths.
        for (screenW in 360..960 step 40) {
            val container = screenW - 16
            val fit = screenW -
                bottomSearchReserveDp("fused") -
                fusedSearchExtraDp(false)
            val (favs, recs) = dockSlotCounts(5, 2, fit,
                vertical = false)
            val total = favs + recs
            val icon = dockIconSizeDp(total, fit,
                divider = recs > 0, vertical = false)
            val children = total +
                (if (recs > 0) 1 else 0) + 2
            val dockW = 20f + total * icon * 1.10f +
                (if (recs > 0) 3f else 0f) + 3f + 36f +
                6f * (children - 1)
            assertTrue("bottom fused W=$screenW" +
                " dock=$dockW container=$container",
                dockW <= container + 0.5f)
        }
    }

    @Test fun taskbarSummonAutomaticV90() {
        // Side dock: tap AND swipe, either nav mode.
        for (gesture in listOf(true, false)) {
            assertTrue(taskbarTapSummonAllowed("left", gesture))
            assertTrue(taskbarTapSummonAllowed("right", gesture))
            assertTrue(taskbarSwipeSummonAllowed("left", gesture))
            assertTrue(taskbarSwipeSummonAllowed("right", gesture))
        }
        // v118: bottom tap AND swipe, either nav
        // mode (handle above gesture/nav bar).
        assertTrue(taskbarTapSummonAllowed("bottom", true))
        assertTrue(taskbarSwipeSummonAllowed("bottom", true))
        assertTrue(taskbarTapSummonAllowed("bottom", false))
        assertTrue(taskbarSwipeSummonAllowed("bottom", false))
        // navigation_mode mapping.
        assertEquals(false, gestureNavigationFromMode(0))
        assertEquals(false, gestureNavigationFromMode(1))
        assertEquals(true, gestureNavigationFromMode(2))
        assertEquals(null, gestureNavigationFromMode(-1))
        assertEquals(null, gestureNavigationFromMode(3))
        // Pancake shorter than the old 56dp sliver.
        assertTrue(PANCAKE_HEIGHT_DP < 56f)
        assertTrue(PANCAKE_TAP_HEIGHT_DP <= 72f)
        assertTrue(TASKBAR_HANDLE_SIDE_HEIGHT_DP ==
            56f)
    }

    @Test fun taskbarFollowsDockV95() {
        // Inner portrait: dock permanently bottom,
        // whatever was chosen for other surfaces.
        for (chosen in listOf("left", "right", "bottom"))
            assertEquals("bottom", effectiveDockPosition(
                chosen, inner = true, landscape = false))
        // Inner landscape + outer: choice applies.
        for (chosen in listOf("left", "right", "bottom")) {
            assertEquals(chosen, effectiveDockPosition(
                chosen, inner = true, landscape = true))
            assertEquals(chosen, effectiveDockPosition(
                chosen, inner = false, landscape = false))
            assertEquals(chosen, effectiveDockPosition(
                chosen, inner = false, landscape = true))
        }
        // Summon rules follow the effective position:
        // inner portrait = bottom rules, not side.
        val innerPortrait = effectiveDockPosition(
            "right", inner = true, landscape = false)
        assertTrue(taskbarTapSummonAllowed(innerPortrait, true))
        assertTrue(taskbarSwipeSummonAllowed(innerPortrait, true))
        assertTrue(taskbarSwipeSummonAllowed(innerPortrait, false))
        // Slide comes from the bottom there too.
        assertEquals(0f to 128f,
            taskbarSlideOffsetDp(innerPortrait, 1f))
    }

    @Test fun expandedCapsulePlacementV96() {
        // Home expanded card top = status bar +
        // capsule top offset; overlay internal padding
        // must equal it exactly (Barney: home placement
        // is the right one, Drive overlay was higher).
        assertEquals(24f + 36.91f,
            capsuleExpandedOverlayTopDp(24f, 36.91f), 0.01f)
        assertEquals(0f,
            capsuleExpandedOverlayTopDp(-5f, -1f), 0.01f)
        // Full-screen expanded window Y = 0 (offset is
        // internal); minimised/pancake anchor unchanged.
        assertEquals(0f,
            capsuleOverlayWindowYDp(true, 60.91f), 0.01f)
        assertEquals(60.91f,
            capsuleOverlayWindowYDp(false, 60.91f), 0.01f)
        // Same dock-side edge inset launcher + overlay
        // (shared SideIsland card constant).
        assertEquals(19f, CAPSULE_EXPANDED_EDGE_INSET_DP,
            0.01f)
    }

    @Test fun expandedCapsulePlacementV97() {
        // Barney 00:49 outer screenshots: card top
        // home y=60px vs over My Files y=169px at
        // density ~3 — exactly one status bar lower.
        // Overlay window must opt out of system
        // insets so its Y/padding are physical and
        // the status bar is counted once, as home.
        assertEquals(0, CAPSULE_OVERLAY_FIT_INSETS_TYPES)
        assertEquals(36f + 8f,
            capsuleExpandedOverlayTopDp(36f, 8f), 0.01f)
    }

    @Test fun taskbarSlideCleanV98() {
        // Barney video 00:55: closing bar squashed
        // against the edge instead of sliding out.
        // Slide offsets mirror open/close per edge
        // and the shown window outlives the full
        // slide-out before removal (never resized).
        assertEquals(104f to 0f,
            taskbarSlideOffsetDp("right", 1f))
        assertEquals(-104f to 0f,
            taskbarSlideOffsetDp("left", 1f))
        assertEquals(0f to 128f,
            taskbarSlideOffsetDp("bottom", 1f))
        assertEquals(0f to 0f,
            taskbarSlideOffsetDp("right", 0f))
        assertTrue(taskbarShownWindowRemovalDelayMs() >
            TASKBAR_SLIDE_MS)
    }

    @Test fun capsuleHomeAnchorV99() {
        // Barney 01:06: card top home 60px vs app
        // 169px (density ~3): home status inset 0,
        // overlay added 36dp resource. Recorded home
        // top wins on matching surface; stale/other
        // surface falls back.
        assertEquals(20f, capsuleOverlayTopDp(
            20f, 416, 608, 416, 608, 56f), 0.01f)
        assertEquals(56f, capsuleOverlayTopDp(
            20f, 416, 608, 700, 900, 56f), 0.01f)
        assertEquals(56f, capsuleOverlayTopDp(
            -1f, 0, 0, 416, 608, 56f), 0.01f)
        // v100: divider restored as it was.
        assertEquals(0.35f, DOCK_DIVIDER_ALPHA, 0.001f)
    }

    @Test fun squircleAndEmptyPagesV101() {
        // Barney 09:25: opt-in squircle widget corners
        // persist; old 7-field entries stay original.
        val w = PlacedWidget(0, 42, 2, 1, 0, 2, 150, true)
        assertEquals(listOf(w),
            parseWidgets(encodeWidgets(listOf(w))))
        val old = parseWidgets("0|42|2|1|0|2|150")
        assertEquals(1, old.size)
        assertTrue(!old[0].squircle)
        assertEquals(150, old[0].scalePct)
        // Empty pages vanish on edit close; clock page
        // and occupied pages stay; one page minimum.
        assertEquals(listOf(2, 1),
            emptyPagesToRemove(3, setOf(0), null))
        assertEquals(listOf(2),
            emptyPagesToRemove(3, setOf(0), 1))
        assertEquals(emptyList<Int>(),
            emptyPagesToRemove(1, emptySet(), null))
        assertEquals(listOf(2, 1),
            emptyPagesToRemove(3, emptySet(), null))
        assertEquals(emptyList<Int>(),
            emptyPagesToRemove(2, setOf(0, 1), null))
        // Landing page remaps sanely.
        assertEquals(0, remapPageAfterRemoval(2, listOf(2, 1), 3))
        assertEquals(1, remapPageAfterRemoval(2, listOf(1), 3))
        assertEquals(0, remapPageAfterRemoval(0, listOf(1), 3))
        assertEquals(2, remapPageAfterRemoval(2, emptyList(), 3))
        // Suggested widget ids/count.
        assertTrue(isSuggestedWidget(SUGGESTED_WIDGET_ID_BASE))
        assertTrue(!isSuggestedWidget(42))
        assertEquals(SUGGESTED_WIDGET_ID_BASE,
            nextSuggestedWidgetId(emptyList()))
        assertEquals(SUGGESTED_WIDGET_ID_BASE - 1,
            nextSuggestedWidgetId(listOf(
                PlacedWidget(0, SUGGESTED_WIDGET_ID_BASE))))
        assertEquals(8, suggestedWidgetCount(4, 2))
        // v101 capsule per-surface anchor
        var frames = capsuleFramesWith("", 20f, 412, 915)
        frames = capsuleFramesWith(frames, 24f, 840, 915)
        assertEquals(20f, capsuleFrameTopFor(frames, 412, 915), 0.01f)
        assertEquals(24f, capsuleFrameTopFor(frames, 840, 915), 0.01f)
        // v102: unknown/far surface misses (-1) so the
        // caller uses fallback maths for the actual
        // surface — v101's any-recorded-top fallback
        // applied the wrong orientation's top.
        assertEquals(-1f, capsuleFrameTopFor(frames, 360, 800), 0.01f)
        assertEquals(-1f, capsuleFrameTopFor("", 412, 915), 0.01f)
        frames = capsuleFramesWith(frames, 21f, 412, 915)
        assertEquals(21f, capsuleFrameTopFor(frames, 412, 915), 0.01f)
        assertEquals(4, suggestedWidgetCount(2, 2))
    }

    @Test fun taskbarSearchModeV100() {
        // Barney: taskbar search buttons jumped home.
        // They now open SearchActivity in tapped mode;
        // no extra (shortcut) stays device search.
        assertEquals(SearchMode.Device,
            searchModeFromExtra(null))
        assertEquals(SearchMode.Google,
            searchModeFromExtra("google"))
        assertEquals(SearchMode.Device,
            searchModeFromExtra("device"))
    }

    @Test fun brandColourV76() {
        assertTrue(isBrandColour(0xFFFF0000.toInt()))
        assertTrue(!isBrandColour(0xFF808080.toInt()))
        assertTrue(!isBrandColour(0))
        assertTrue(!isBrandColour(0xFFFFFFFF.toInt()))
        val red = IntArray(100) { 0xFFFF0000.toInt() }
        assertEquals(0xFFFF0000.toInt(),
            brandColourFromPixels(red))
        val grey = IntArray(100) { 0xFF777777.toInt() }
        assertEquals(0, brandColourFromPixels(grey))
    }

    @Test fun capsuleInsetAndTriggerTouchV83() {
        // Wide capsule as close to the edge as dock.
        assertTrue(CAPSULE_WIDE_EDGE_INSET_DP < 10f)
        // Trigger touch windows shrunk off edge
        // buttons (chat send), handle unchanged.
        assertTrue(TASKBAR_TRIGGER_SIDE_WIDTH_DP < 36)
        assertTrue(TASKBAR_TRIGGER_SIDE_HEIGHT_DP < 220)
        assertTrue(TASKBAR_TRIGGER_BOTTOM_WIDTH_DP < 190)
        assertTrue(TASKBAR_TRIGGER_BOTTOM_HEIGHT_DP < 40)
        // Still summonable: strip wider than the
        // visible handle, taller than the pancake.
        assertTrue(TASKBAR_TRIGGER_SIDE_WIDTH_DP >
            TASKBAR_HANDLE_SIDE_WIDTH_DP)
        assertTrue(TASKBAR_TRIGGER_BOTTOM_WIDTH_DP >
            TASKBAR_HANDLE_BOTTOM_WIDTH_DP)
        // Narrower-than-dock capsule: no shift,
        // existing centred inset kept.
        assertEquals(0f, miniBubbleEdgeShiftDp(
            1, 1, false, false), 0.01f)
        assertTrue(DOCK_SURFACE_WIDTH_DP == 78f)
        // Tap outside extended capsule minimises;
        // reply typing exempt, minimised unaffected.
        assertTrue(capsuleTapOutsideMinimises(true, false))
        assertTrue(!capsuleTapOutsideMinimises(true, true))
        assertTrue(!capsuleTapOutsideMinimises(false, false))
    }

    @Test fun capsuleEdgeGridTriggerV84() {
        // Wide threshold: 2 icons + "+1" and plain
        // 2-icon are wide; single is not.
        assertTrue(miniCapsuleIsWide(2, 3, false, false))
        assertTrue(miniCapsuleIsWide(2, 2, false, false))
        assertTrue(!miniCapsuleIsWide(1, 1, false, false))
        // Container always fits actual bubble + inset.
        assertTrue(miniCapsuleContainerWidthDp(
            2, 3, false, false) >=
            miniBubbleWidthDp(2, 3, false, false) +
            CAPSULE_WIDE_EDGE_INSET_DP)
        // Trigger touch = midpoint of v82/v83 sizes.
        // v103: touch window = handle strip only
        // (Messenger message field was blocked).
        assertEquals(20, TASKBAR_TRIGGER_SIDE_WIDTH_DP)
        assertEquals(96, TASKBAR_TRIGGER_SIDE_HEIGHT_DP)
        assertEquals(76, TASKBAR_TRIGGER_BOTTOM_WIDTH_DP)
        assertEquals(20, TASKBAR_TRIGGER_BOTTOM_HEIGHT_DP)
        // Grid: bottom-dock system honours 8x8,
        // canonical default unchanged.
        assertEquals(8 to 8, fullInnerGrid(
            HomeLayoutSystem.BottomDock, "8x8"))
        assertEquals(5 to 5, fullInnerGrid(
            HomeLayoutSystem.BottomDock, "5x5"))
        // Narrow capsule: full 92dp rail, centred
        // inset, never clipped — even with many
        // notifications from one app (dedupe).
        assertEquals(92f, miniCapsuleContainerWidthDp(
            1, 1, false, false), 0.01f)
        assertEquals(92f, miniCapsuleContainerForApps(
            listOf("msg", "msg", "msg"), false, false),
            0.01f)
        assertTrue(miniCapsuleContainerWidthDp(
            2, 2, false, false) >= 92f)
    }

    @Test fun pancakeVisibilityV82() {
        // Pancake only as visible as taskbar trigger.
        assertTrue(PANCAKE_WIDTH_DP ==
            TASKBAR_HANDLE_SIDE_WIDTH_DP)
        assertTrue(PANCAKE_FILL_ALPHA ==
            TASKBAR_HANDLE_FILL_ALPHA)
        assertTrue(PANCAKE_DOT_ALPHA ==
            TASKBAR_HANDLE_DOT_ALPHA)
        // v103: trigger handle visual lengthened
        // to 56dp inside its 20x96 touch strip;
        // pancake sliver stays 40dp.
        assertTrue(PANCAKE_HEIGHT_DP <=
            TASKBAR_HANDLE_SIDE_HEIGHT_DP)
    }

    @Test fun taskbarImeGateV85() {
        // Keyboard open: real IME inset is 100dp+.
        assertTrue(taskbarImeOpen(300))
        assertTrue(taskbarImeOpen(100))
        // Early open-animation frame still counts.
        assertTrue(taskbarImeOpen(
            TASKBAR_IME_OPEN_THRESHOLD_DP))
        // Closed / stray small inset: summon allowed.
        assertTrue(!taskbarImeOpen(0))
        assertTrue(!taskbarImeOpen(
            TASKBAR_IME_OPEN_THRESHOLD_DP - 1))
    }

    @Test fun taskbarImeMetricsV91() {
        // v91: keyboard from WindowMetrics IME inset
        // minus nav inset; no overlay is IME target.
        assertTrue(taskbarImeOpenFromMetrics(300, 48))
        assertTrue(taskbarImeOpenFromMetrics(100, 0))
        // Phantom nav-height IME inset (hardware
        // keyboard) does not count.
        assertTrue(!taskbarImeOpenFromMetrics(48, 48))
        assertTrue(!taskbarImeOpenFromMetrics(0, 48))
        assertTrue(!taskbarImeOpenFromMetrics(60, 48))
        // Bottom trigger: gesture nav at the edge,
        // button nav just above the nav bar.
        // v117: gesture nav too — handle above the
        // gesture bar like button nav.
        assertEquals(48,
            taskbarBottomTriggerOffsetDp(true, 48))
        assertEquals(48,
            taskbarBottomTriggerOffsetDp(false, 48))
        assertEquals(0,
            taskbarBottomTriggerOffsetDp(false, 0))
    }

    @Test fun taskbarFrameV87() {
        // v87: shown taskbar pads by the same system
        // bars as the launcher frame, so the copied
        // rail geometry lands on identical pixels.
        val f = taskbarFrameDp(900f, 36f, 24f)
        assertTrue(f.first == 36f && f.second == 24f &&
            f.third == 840f)
        // No bars (fullscreen): frame = screen.
        val g = taskbarFrameDp(900f, 0f, 0f)
        assertTrue(g.first == 0f && g.second == 0f &&
            g.third == 900f)
        // Negative/oversized insets clamp safely.
        val h = taskbarFrameDp(100f, -5f, 200f)
        assertTrue(h.first == 0f && h.third == 0f)
    }

    @Test fun taskbarAlignScreensV88() {
        // Recorded frame minus window offset = pads.
        assertTrue(taskbarPadsDp(24f, 12f, 24f, 0f) ==
            (0f to 12f))
        assertTrue(taskbarPadsDp(24f, 12f, 0f, 12f) ==
            (24f to 0f))
        assertTrue(taskbarPadsDp(24f, 12f, 30f, 20f) ==
            (0f to 0f))
        // Screens choice.
        assertTrue(taskbarAllowedOnScreen("both", true, true))
        assertTrue(taskbarAllowedOnScreen("both", true, false))
        assertTrue(taskbarAllowedOnScreen("inner", true, true))
        assertTrue(!taskbarAllowedOnScreen("inner", true, false))
        assertTrue(taskbarAllowedOnScreen("outer", true, false))
        assertTrue(!taskbarAllowedOnScreen("outer", true, true))
        assertTrue(taskbarAllowedOnScreen("inner", false, false))
        assertTrue(taskbarScreensValid("both") &&
            !taskbarScreensValid("x"))
    }

    @Test fun capsuleSwipeV87() {
        assertTrue(capsuleSwipeTarget(0, 3, 1) == 1)
        assertTrue(capsuleSwipeTarget(2, 3, -1) == 1)
        // v116: ends wrap (loop), never
        // minimise/dismiss. Single card: no-op.
        assertTrue(capsuleSwipeTarget(2, 3, 1) == 0)
        assertTrue(capsuleSwipeTarget(0, 3, -1) == 2)
        assertTrue(capsuleSwipeTarget(0, 1, 1) == null)
        assertTrue(capsuleSwipeTarget(0, 1, -1) == null)
        assertTrue(capsuleSwipeTarget(0, 0, 1) == null)
    }

    @Test fun dockRecentsMatchSystemV94() {
        // Barney screenshot shape: actual recents
        // My Files > Settings > Muse > Messenger,
        // Muse shown as suggested (skipped later by
        // dedupe, not here), Phone pinned, stale
        // local Settings/Browser launches must not
        // outrank fresh usage recents.
        val usage = listOf(
            "myfiles" to 500L, "settings" to 400L,
            "muse" to 300L, "messenger" to 200L,
            "phone" to 600L, "systemui" to 700L)
        val local = listOf("settings" to 0L,
            "browser" to 0L, "whatsapp" to 450L)
        val launchable = setOf("myfiles", "settings",
            "muse", "messenger", "phone", "browser",
            "whatsapp")
        assertEquals(
            listOf("myfiles", "whatsapp", "settings",
                "muse", "messenger", "browser"),
            mergeRecentPackages(usage, local,
                excluded = setOf("phone"),
                launchable = launchable, max = 10))
        // No usage access: local order preserved.
        assertEquals(listOf("browser", "settings"),
            mergeRecentPackages(emptyList(),
                listOf("browser" to 0L, "settings" to 0L),
                excluded = emptySet(),
                launchable = launchable, max = 10))
        // Cap applies after filtering.
        assertEquals(listOf("myfiles", "whatsapp"),
            mergeRecentPackages(usage, local,
                excluded = setOf("phone"),
                launchable = launchable, max = 2))
    }

    @Test fun libraryHandleSwipeV102() {
        // Taskbar handle, opening = inward away from
        // the dock edge. Left dock: inward is +x.
        assertEquals(LibraryHandleSwipe.Ignore,
            libraryHandleSwipe("left", 8f, 2f, true))
        assertEquals(LibraryHandleSwipe.Consume,
            libraryHandleSwipe("left", 12f, 4f, true))
        assertEquals(LibraryHandleSwipe.Fire,
            libraryHandleSwipe("left", 36f, 24f, true))
        assertEquals(LibraryHandleSwipe.Fire,
            libraryHandleSwipe("left", 60f, -10f, true))
        // Too much cross travel never fires; still
        // locked/consume while inward dominates.
        assertEquals(LibraryHandleSwipe.Consume,
            libraryHandleSwipe("left", 40f, 30f, true))
        // Cross-dominant first = rejected for the drag.
        assertEquals(LibraryHandleSwipe.Reject,
            libraryHandleSwipe("left", 10f, 20f, true))
        assertEquals(LibraryHandleSwipe.Reject,
            libraryHandleSwipe("left", 13f, 13f, true))
        // Outward (hide direction) rejects too.
        assertEquals(LibraryHandleSwipe.Reject,
            libraryHandleSwipe("left", -20f, 3f, true))
        // Right dock: inward is -x.
        assertEquals(LibraryHandleSwipe.Fire,
            libraryHandleSwipe("right", -40f, 5f, true))
        assertEquals(LibraryHandleSwipe.Reject,
            libraryHandleSwipe("right", 40f, 5f, true))
        // Bottom dock: inward is up (-y), cross is x.
        assertEquals(LibraryHandleSwipe.Consume,
            libraryHandleSwipe("bottom", 3f, -15f, true))
        assertEquals(LibraryHandleSwipe.Fire,
            libraryHandleSwipe("bottom", -20f, -36f, true))
        assertEquals(LibraryHandleSwipe.Reject,
            libraryHandleSwipe("bottom", 30f, -10f, true))
        // Library opposite handle, opening=false:
        // travel is back toward the dock side.
        // Right dock -> handle on the left, swipe +x.
        assertEquals(LibraryHandleSwipe.Fire,
            libraryHandleSwipe("right", 40f, 5f, false))
        assertEquals(LibraryHandleSwipe.Reject,
            libraryHandleSwipe("right", -40f, 5f, false))
        // Left dock -> handle on the right, swipe -x.
        assertEquals(LibraryHandleSwipe.Fire,
            libraryHandleSwipe("left", -40f, 5f, false))
        // Bottom dock -> handle on top, swipe down.
        assertEquals(LibraryHandleSwipe.Consume,
            libraryHandleSwipe("bottom", 2f, 15f, false))
        assertEquals(LibraryHandleSwipe.Fire,
            libraryHandleSwipe("bottom", 2f, 40f, false))
        assertEquals(LibraryHandleSwipe.Reject,
            libraryHandleSwipe("bottom", 2f, -40f, false))
    }

    @Test fun pushAndFitV102() {
        // Widget dropped on icons pushes them nearest-free.
        val pins = listOf(
            PinnedApp(0, "a", 1, 1), PinnedApp(0, "b", 2, 1),
            PinnedApp(0, "c", 0, 4))
        val plan = planIconPush(pins, 0, emptySet(),
            4, 5, 1, 1, 2, 2)
        assertEquals(setOf("a", "b"), plan?.keys)
        assertTrue(plan!!.values.none {
            it.first in 1..2 && it.second in 1..2 })
        assertEquals(2, plan.values.distinct().size)
        // Blocked by another widget/clock: no push.
        assertEquals(null, planIconPush(pins, 0,
            setOf(1 to 1), 4, 5, 1, 1, 2, 2))
        // Full page: nowhere to push.
        val full = (0 until 4).flatMap { c ->
            (0 until 5).map { r -> PinnedApp(0, "$c$r", c, r) } }
        assertEquals(null, planIconPush(full, 0, emptySet(),
            4, 5, 0, 0, 2, 2))
        // Icon dropped on widget pushes the widget.
        val widgets = listOf(PlacedWidget(0, 7, 4, 2, 0, 2))
        val push = planWidgetPush(pins.dropLast(1),
            widgets, 0, emptySet(), 4, 5, 1, 2)
        assertEquals(7, push?.first)
        assertTrue(push!!.second.second != 2 ||
            push.second.first != 0)
        // Largest fitting offered size on current page:
        // 4x2 blocked, 3x2 fits.
        val occ = setOf(3 to 0, 3 to 1, 0 to 4, 1 to 4,
            2 to 4, 3 to 4, 0 to 3, 1 to 3, 2 to 3, 3 to 3,
            0 to 2, 1 to 2, 2 to 2, 3 to 2)
        val fit = largestFittingWidgetSize(
            listOf(2 to 1, 2 to 2, 3 to 2, 4 to 2, 6 to 3),
            4, 2, occ, 4, 5)
        assertEquals(3 to 2, fit?.first)
        assertEquals(0 to 0, fit?.second)
        // Nothing fits -> null (new page at default).
        assertEquals(null, largestFittingWidgetSize(
            listOf(2 to 1), 4, 2,
            (0 until 4).flatMap { c -> (0 until 5).map {
                r -> c to r } }.toSet(), 4, 5))
    }
}
