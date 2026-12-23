package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v152 hotfix: v151 crashed on Android 17 —
 *  reflective proxy read the public
 *  `touchableRegion` field by exact name,
 *  NoSuchFieldException escaped the proxy
 *  uncaught. Fix: discover the Region field
 *  by name variants/type at install, guard
 *  the callback with catch-Throwable, and
 *  fall back to a constant-width strip
 *  window (never v150 per-state widths). */
class V152Test {

    private val region = "android.graphics.Region"
    private val rect = "android.graphics.Rect"

    @Test fun regionFieldDiscovery() {
        // Pre-17 exact public name.
        assertEquals("touchableRegion",
            capsuleRegionFieldName(listOf(
                "contentInsets" to rect,
                "touchableRegion" to region,
                "touchableInsets" to "int")))
        // Android 17-style renamed field.
        assertEquals("mTouchableRegion",
            capsuleRegionFieldName(listOf(
                "contentInsets" to rect,
                "mTouchableRegion" to region)))
        // Unknown name, mentions region.
        assertEquals("mRegion",
            capsuleRegionFieldName(listOf(
                "mRegion" to region,
                "mOther" to region)))
        // Sole Region-typed field, any name.
        assertEquals("x",
            capsuleRegionFieldName(listOf(
                "x" to region,
                "y" to rect)))
        // Ambiguous / absent: null -> fallback,
        // never a guess, never a crash.
        assertNull(capsuleRegionFieldName(listOf(
            "a" to region, "b" to region)))
        assertNull(capsuleRegionFieldName(listOf(
            "touchableRegion" to rect)))
        assertNull(capsuleRegionFieldName(
            emptyList()))
    }

    @Test fun fallbackWidthConstantAllStates() {
        val kinds = CapsuleWindowKind.values()
        val widths = kinds.map { kind ->
            capsuleFallbackWindowDimsDp(
                kind, anchorTopDp = 56f,
                undoWidthDp = 150f,
                undoHeightDp = 112f,
                surfaceWidthDp = 411f,
                surfaceHeightDp = 914f).first }
        // One width every state: gravity inset
        // cannot move, no flight/bounce.
        assertEquals(1, widths.toSet().size)
        assertEquals(
            CAPSULE_EXPANDED_CONTAINER_WIDTH_DP,
            widths.first(), 0.01f)
        // Strip heights: mini == pancake (no
        // resize between them), expanded full,
        // hidden 1dp.
        fun h(kind: CapsuleWindowKind) =
            capsuleFallbackWindowDimsDp(
                kind, 56f, 150f, 112f,
                411f, 914f).second
        assertEquals(h(CapsuleWindowKind.Mini),
            h(CapsuleWindowKind.Pancake), 0.01f)
        assertEquals(914f,
            h(CapsuleWindowKind.Expanded), 0.01f)
        assertEquals(1f,
            h(CapsuleWindowKind.Hidden), 0.01f)
        // Narrow surface caps width, still
        // constant across states.
        val narrow = kinds.map { kind ->
            capsuleFallbackWindowDimsDp(
                kind, 56f, 150f, 112f,
                320f, 700f).first }
        assertEquals(1, narrow.toSet().size)
        assertEquals(320f, narrow.first(), 0.01f)
    }

    @Test fun versionAndChangelog() {
        assertTrue(CURRENT_VERSION_CODE >= 158)
        val entry = changelogEntries.first {
            it.code == 158 }
        assertEquals("0.152.0", entry.version)
        assertTrue(entry.bodyEn.contains("crash"))
        assertTrue(entry.bodyHu.isNotBlank())
    }
}
