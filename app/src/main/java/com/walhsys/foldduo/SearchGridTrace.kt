package com.walhsys.foldduo

/**
 * v220 (S3, ruled by HQ under delegation 27 Dec
 * 17:30): press instrumentation for the
 * SearchAppGrid cells — the surface of Izzy's
 * filmed dead tap (C1: a clean, stationary,
 * dead-centre tap on the Reddit cell that no
 * in-code mechanism could explain; see
 * audits/launcher-izzy-library-grid-dead-taps-
 * trace-2026-12-27.md).
 *
 * This is INSTRUMENTATION, NOT A FIX, and not
 * part of the predictive conviction: in v218
 * and v219 the grid cells emitted NO DiagLog
 * line on press, click, cancel or long-click,
 * so no diagnostics paste from any phone could
 * speak to those presses. The cells now carry
 * the same SYNCHRONOUS pointer-level pattern
 * as the predictive rows' S1d observers (NOT
 * collector-based): a non-consuming down
 * observer logs arrival during dispatch
 * itself, and a Final-pass observer reports
 * the press's claim.
 *
 * Lines carry the cell's INDEX in the grid
 * and the down's position in the cell's own
 * bounds (px) — never a package name, never a
 * label (§8).
 */

/** The grid press-ARRIVAL line: a pointer went
 *  down on cell [index]. Written synchronously
 *  in the cell's Initial-pass observer. A
 *  filmed tap with no such line never reached
 *  the cell's dispatch. */
fun gridDownLine(index: Int, x: Int, y: Int): String =
    "search-grid-down i=" + index +
    " x=" + x + " y=" + y

/** The grid press-CANCEL line: the press on
 *  cell [index] was CLAIMED mid-press — a move
 *  reached the Final pass already consumed
 *  (the scroll ancestor taking the drag past
 *  slop is the consumer this surface has;
 *  the claim cancels the cell's press
 *  silently, with zero visible creep at
 *  scroll offset 0 — Izzy's C3 shape). */
fun gridCancelLine(index: Int): String =
    "search-grid-cancel i=" + index

/** The per-cell press-claim state machine the
 *  grid observers feed. Pure: the Compose
 *  observers translate pointer events into
 *  these calls; the tests drive exactly this.
 *
 *  A press is: onDown → (moves…) → onUp.
 *  [onConsumedMove] returns true EXACTLY ONCE
 *  per press — at the first move that arrives
 *  already consumed while the press is down —
 *  which is when the cancel line is written.
 *  A press that ends without a consumed move
 *  leaves only its arrival line; a press whose
 *  arrival line is missing never arrived. */
class GridPressTrace {
    private var down = false
    private var cancelReported = false
    val isDown: Boolean get() = down
    fun onDown() { down = true; cancelReported = false }
    /** A move for the tracked pointer reached
     *  the Final pass already consumed.
     *  Returns true when this is the press's
     *  first claim (log the cancel line now). */
    fun onConsumedMove(): Boolean {
        if (down && !cancelReported) {
            cancelReported = true; return true }
        return false
    }
    fun onUp() { down = false }
}
