package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
class UserCategoriesTest {
    @Test fun customCategoryEncodingRoundTrip() {
        val list = listOf(
            CustomCategory("Work stuff", "star", 3),
            CustomCategory("Család / otthon", "folder", 1))
        assertEquals(list, decodeCustomCategories(
            encodeCustomCategories(list)))
        assertEquals(emptyList<CustomCategory>(),
            decodeCustomCategories(""))
        assertEquals(emptyList<CustomCategory>(),
            decodeCustomCategories("garbage\n\t\t"))
    }
    @Test fun overrideEncodingRoundTrip() {
        val map = mapOf("com.a/.Main" to "Finance",
            "com.b/.Home" to "My Stuff")
        assertEquals(map, decodeCategoryOverrides(
            encodeCategoryOverrides(map)))
        assertEquals(emptyMap<String, String>(),
            decodeCategoryOverrides(null))
    }
    @Test fun nameValidation() {
        val existing = listOf(CustomCategory("Work"))
        assertEquals("Play", validCustomCategoryName(
            "  Play ", existing))
        assertNull(validCustomCategoryName("", existing))
        assertNull(validCustomCategoryName("Finance", existing))
        assertNull(validCustomCategoryName("finance", existing))
        assertNull(validCustomCategoryName("Work", existing))
        assertEquals("Work", validCustomCategoryName(
            "Work", existing, renamingFrom = "Work"))
        assertNull(validCustomCategoryName("Suggested", existing))
        assertNull(validCustomCategoryName("a,b", existing))
        assertNull(validCustomCategoryName(
            "x".repeat(25), existing))
    }
    @Test fun iconAndColourOptionalRoundTrip() {
        // v65: None icon/colour is the default and persists;
        // v63/v64 stored values keep decoding as chosen.
        val none = listOf(CustomCategory("Plain"))
        assertEquals(none, decodeCustomCategories(
            encodeCustomCategories(none)))
        assertEquals("", none[0].glyph)
        assertEquals(-1, none[0].colour)
        assertNull(customCategoryColourOrNull(none[0]))
        val chosen = CustomCategory("Work", "star", 3)
        assertEquals(chosen, decodeCustomCategories(
            encodeCustomCategories(listOf(chosen)))[0])
        // Legacy line with unknown glyph decodes to None,
        // never an enforced folder.
        val legacy = decodeCustomCategories(
            "bogus\t-1\t" + java.util.Base64.getUrlEncoder()
                .withoutPadding().encodeToString(
                    "Old".toByteArray(Charsets.UTF_8)))
        assertEquals("", legacy[0].glyph)
        assertEquals(-1, legacy[0].colour)
    }
    @Test fun categoryReorderTargetHysteresis() {
        val order = listOf("A", "B", "C", "D")
        val centres = mapOf(
            "A" to androidx.compose.ui.geometry.Offset(50f, 50f),
            "B" to androidx.compose.ui.geometry.Offset(150f, 50f),
            "C" to androidx.compose.ui.geometry.Offset(50f, 150f),
            "D" to androidx.compose.ui.geometry.Offset(150f, 150f))
        // Ghost over B's centre: move A -> index 1.
        assertEquals(1, categoryReorderTarget(order, "A",
            centres, androidx.compose.ui.geometry.Offset(150f, 50f)))
        // Ghost barely past midpoint: hysteresis keeps A put.
        assertEquals(0, categoryReorderTarget(order, "A",
            centres, androidx.compose.ui.geometry.Offset(105f, 50f)))
        // Ghost over D: move A -> last.
        assertEquals(3, categoryReorderTarget(order, "A",
            centres, androidx.compose.ui.geometry.Offset(150f, 150f)))
        // Unknown dragged category: no move.
        assertEquals(-1, categoryReorderTarget(order, "Z",
            centres, androidx.compose.ui.geometry.Offset(150f, 50f)))
    }
    @Test fun presentCategoryNamesOrder() {
        assertEquals(listOf("Social", "Finance", "Zebra", "apple"),
            presentCategoryNamesOf(listOf(
                "apple", "Finance", "Zebra", "Social", "Finance")))
    }

    @Test fun categoryReorderRealisticOuterWithPinnedSuggested() {
        // v66 regression (Barney video): outer 2-column grid,
        // Suggested pinned in cell (0,0) and NOT in the order,
        // so Social starts at cell (1,0). Tile 420px, gap 48px,
        // label row included in the 528px row pitch.
        fun centre(col: Int, row: Int) =
            androidx.compose.ui.geometry.Offset(
                60f + col * 468f + 210f, 150f + row * 528f + 210f)
        val order = listOf("Social", "Media", "Games", "Shopping")
        val centres = mapOf(
            "Social" to centre(1, 0), "Media" to centre(0, 1),
            "Games" to centre(1, 1), "Shopping" to centre(0, 2))
        // Drag Social down over Media -> index 1.
        assertEquals(1, categoryReorderTarget(order, "Social",
            centres, centre(0, 1)))
        // Drag Social down over Games -> index 2.
        assertEquals(2, categoryReorderTarget(order, "Social",
            centres, centre(1, 1)))
        // Drag Social below Shopping -> last index.
        assertEquals(3, categoryReorderTarget(order, "Social",
            centres, centre(0, 2) +
                androidx.compose.ui.geometry.Offset(0f, 200f)))
        // Drag Games up over Social's slot -> first index.
        assertEquals(0, categoryReorderTarget(order, "Games",
            centres, centre(1, 0)))
        // No flip-back: after Social re-slots to index 2 the
        // placeholder centre IS the old Games centre; holding
        // the ghost there must keep index 2, not bounce back.
        val moved = listOf("Media", "Games", "Social", "Shopping")
        val movedCentres = mapOf(
            "Media" to centre(1, 0), "Games" to centre(0, 1),
            "Social" to centre(1, 1), "Shopping" to centre(0, 2))
        assertEquals(2, categoryReorderTarget(moved, "Social",
            movedCentres, centre(1, 1)))
        // Inner-landscape style 4-column row: drag first to third.
        val row = listOf("Social", "Media", "Games", "Shopping")
        val rowCentres = row.mapIndexed { i, n ->
            n to androidx.compose.ui.geometry.Offset(
                200f + i * 400f, 300f) }.toMap()
        assertEquals(2, categoryReorderTarget(row, "Social",
            rowCentres,
            androidx.compose.ui.geometry.Offset(1000f, 300f)))
    }

    @Test fun compositeOverOpaqueGhostSurface() {
        // v67: default tileBg is 46% alpha; composited over
        // sheetSolid it must come out fully opaque with the
        // perceived shade preserved.
        val tileBg = androidx.compose.ui.graphics.Color(0xFF454552)
            .copy(alpha = .46f)
        val sheet = androidx.compose.ui.graphics.Color(0xFF1B1E2E)
        val out = tileBg.compositeOverOpaque(sheet)
        assertEquals(1f, out.alpha, 0.001f)
        assertEquals(.46f * 0x45 / 255f + .54f * 0x1B / 255f,
            out.red, 0.002f)
        // Already-opaque colour passes through unchanged;
        // transparent colour yields the base.
        assertEquals(sheet, sheet.compositeOverOpaque(
            androidx.compose.ui.graphics.Color.White))
        assertEquals(sheet,
            androidx.compose.ui.graphics.Color.Transparent
                .compositeOverOpaque(sheet))
    }
}
