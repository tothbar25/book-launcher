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
    // v205 Step 5: the two reflective-region cases removed with
    // the buried geometry stack (its subject
    // functions are deleted; see the tombstone
    // in IslandOverlay.kt). Live cases stand.


    private val region = "android.graphics.Region"
    private val rect = "android.graphics.Rect"

    
    
    @Test fun versionAndChangelog() {
        assertTrue(CURRENT_VERSION_CODE >= 158)
        val entry = changelogEntries.first {
            it.code == 158 }
        assertEquals("0.152.0", entry.version)
        assertTrue(entry.bodyEn.contains("crash"))
        assertTrue(entry.bodyHu.isNotBlank())
    }
}
