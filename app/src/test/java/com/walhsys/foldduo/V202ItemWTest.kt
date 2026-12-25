package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** v202 ITEM W (separately reported): widget
 *  host clipping (Izzy, Pixel Fold, Play v139 —
 *  photo-strip thumbnails cut top/bottom, a
 *  picture widget cropped at its box). The
 *  audit proved the host BYTE-IDENTICAL
 *  v139 -> HEAD, so no existing build fixed
 *  it. Mechanism: the host reported a divided
 *  "native" size (footprint / per-widget
 *  scale) to the provider as min=max, then
 *  BookWidgetHostView re-measured the
 *  RemoteViews child EXACTLY at that native
 *  size and scaled it to FILL the footprint
 *  — providers composing for the size they
 *  were told got stretched or sliced into a
 *  different box.
 *
 *  The fix: the provider is told the
 *  FOOTPRINT (widgetFootprintDp's reported
 *  pair now equals the footprint at every
 *  scale), the host view IS the footprint,
 *  and the child lays out natively in it —
 *  the distort layer (contentScale,
 *  nativeWidthPx/HeightPx, the EXACTLY
 *  re-measure, the native re-layout, the
 *  scale transform) is deleted from
 *  BookWidgetHostView. The rounded-corner
 *  clip (design feature) stays. Posture
 *  changes re-layout by re-telling the
 *  provider the new footprint via the
 *  existing size-key options push — never
 *  by scaling.
 */
class V202ItemWTest {

    private fun src(name: String): String {
        val rel = "src/main/java/com/walhsys/" +
            "foldduo/$name"
        val a = File(rel)
        if (a.exists()) return a.readText()
        return File("app/$rel").readText()
    }

    @Test fun footprintMathsUnchanged() {
        // Footprint = span x cell minus the 6%
        // pads (vertical pad defaults to the
        // width figure), as it has always been.
        val (foot, _) = widgetFootprintDp(
            4, 2, 100f, 100f, 100)
        assertEquals(100f * 4 - 12f,
            foot.first, 0.01f)
        assertEquals(100f * 2 - 12f,
            foot.second, 0.01f)
        val (foot2, _) = widgetFootprintDp(
            3, 1, 82f, 97f, 100, padVDp = 4f)
        assertEquals(82f * 3 - 82f * 0.06f * 2,
            foot2.first, 0.01f)
        assertEquals(97f - 8f, foot2.second, 0.01f)
    }

    @Test fun reportedSizeIsTheFootprintAtEveryScale() {
        val surfaces = listOf(
            82f to 97f, 110f to 130f,
            128f to 118f, 150f to 120f)
        for ((cw, ch) in surfaces)
        for ((cols, rows) in listOf(
                4 to 2, 3 to 2, 2 to 1, 1 to 1, 6 to 3))
        for (pct in listOf(50, 75, 100, 125, 150, 200)) {
            val (foot, reported) = widgetFootprintDp(
                cols, rows, cw, ch, pct)
            assertEquals("w $cols,$rows,$cw,$pct",
                foot.first, reported.first, 0.001f)
            assertEquals("h $cols,$rows,$ch,$pct",
                foot.second, reported.second, 0.001f)
            // THE pin: the scale factor the host
            // would have to apply to the child is
            // exactly 1.0 — no distortion exists.
            assertEquals(1.0f,
                foot.first / reported.first, 0.0f)
            assertEquals(1.0f,
                foot.second / reported.second, 0.0f)
        }
    }

    @Test fun distortLayerIsGoneFromTheHostView() {
        val w = src("WidgetHost.kt")
        assertFalse(w.contains("var contentScale"))
        assertFalse(w.contains("var nativeWidthPx"))
        assertFalse(w.contains("var nativeHeightPx"))
        assertFalse(w.contains("applyContentTransform"))
        assertFalse(w.contains("MeasureSpec.EXACTLY"))
        assertFalse(w.contains("override fun onMeasure"))
        assertFalse(w.contains("override fun onLayout"))
        // Native fill stays: the child still gets
        // the host's full bounds to lay out in.
        assertTrue(w.contains("MATCH_PARENT"))
        // The touch interception (page-edit lock +
        // long-press) is untouched.
        assertTrue(w.contains(
            "override fun onInterceptTouchEvent"))
    }

    @Test fun widgetViewReportsTheFootprint() {
        val m = src("MainActivity.kt")
        val wv = m.substring(
            m.indexOf("fun WidgetView("),
            m.indexOf("widget size update failed") +
                200)
        assertFalse(wv.contains("contentScale ="))
        assertFalse(wv.contains("nativeWidthPx ="))
        // The provider is told the reported
        // (= footprint) size, fractionally exact.
        assertTrue(wv.contains(
            "reportedWidthDp, reportedHeightDp"))
        assertTrue(wv.contains(
            "updateAppWidgetSize(options,"))
        // The rounded-corner visual clip (design
        // feature) is kept.
        assertTrue(wv.contains("clipToOutline = true"))
    }

    @Test fun touchMappingHelperIsGone() {
        val h = src("HomeData.kt")
        assertFalse(h.contains(
            "fun widgetTouchToNative"))
    }

    // ---- First render (evidence addendum:
    // Izzy's Beats widget placed as a black
    // box, logo only — the provider's first
    // RemoteViews were composed for the
    // generic bind-time options, then the old
    // host scaled/clipped them out of view).
    // The provider must be told the footprint
    // BEFORE first draw, at placement and
    // again before createView.

    @Test fun placementOptionsAreTheFootprint() {
        for ((cols, rows) in listOf(
                4 to 2, 2 to 1, 3 to 3, 1 to 1))
        for (pct in listOf(50, 100, 200)) {
            val (ow, oh) = widgetPlacementOptionsDp(
                cols, rows, 82f, 97f, pct)
            val (_, reported) = widgetFootprintDp(
                cols, rows, 82f, 97f, pct)
            assertEquals(reported.first.toInt()
                .coerceAtLeast(1), ow)
            assertEquals(reported.second.toInt()
                .coerceAtLeast(1), oh)
        }
        // Never a zero/negative option.
        val (tw, th) = widgetPlacementOptionsDp(
            1, 1, 10f, 10f, 100)
        assertTrue(tw >= 1 && th >= 1)
    }

    @Test fun providerIsToldBeforeFirstDraw() {
        val f = src("HomeWidgetFlow.kt")
        val commit = f.substring(
            f.indexOf("fun commitPendingWidget()"),
            f.indexOf("val widgetConfigureLauncher"))
        // Placement push happens after the widget
        // is placed (final span known), inside
        // the commit — i.e. before WidgetView
        // ever composes it.
        assertTrue(commit.indexOf("prefs.addWidget(") <
            commit.indexOf("updateAppWidgetOptions"))
        assertTrue(commit.contains(
            "widgetPlacementOptionsDp("))
        // And in WidgetView, the factory pushes
        // before the host view is created.
        val m = src("MainActivity.kt")
        val logAt = m.indexOf("widget createView id=")
        val factory = m.substring(logAt,
            m.indexOf("update = { view ->", logAt))
        assertTrue(factory.indexOf(
            "updateAppWidgetOptions") <
            factory.indexOf("widgetHost.createView"))
    }
}
