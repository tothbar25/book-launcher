package com.walhsys.foldduo

/** v125: diagnostics removed (Settings UI, log
 *  producers and persisted ring all deleted for
 *  Play privacy). The v114 full-display window
 *  geometry that lived in OverlayDiagnostics.kt
 *  stays — it is load-bearing capsule/Library
 *  placement, not diagnostics. */

/** v114 pure: explicit full-display window size.
 *  MATCH_PARENT (-1) for an overlay/activity
 *  window means the INSET parent frame (below
 *  status bar, above nav bar on Samsung) — that
 *  is the 110px capsule drop and the Library
 *  nav strip. Explicit maximum-bounds pixels +
 *  LAYOUT_IN_SCREEN|LAYOUT_NO_LIMITS +
 *  fitInsetsTypes=0 + gravity TOP is the only
 *  combination that asks for the physical
 *  display. Never returns MATCH_PARENT. */
fun fullDisplayWindowSizePx(maxWPx: Int,
                            maxHPx: Int): Pair<Int, Int> =
    maxWPx.coerceAtLeast(1) to maxHPx.coerceAtLeast(1)

/** v114 pure: full-display flag bits
 *  (FLAG_LAYOUT_IN_SCREEN 0x100 |
 *  FLAG_LAYOUT_NO_LIMITS 0x200) OR-ed into any
 *  base flags, idempotent. */
fun fullDisplayOverlayFlags(base: Int): Int =
    base or 0x100 or 0x200
