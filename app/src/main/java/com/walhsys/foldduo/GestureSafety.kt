package com.walhsys.foldduo

/**
 * v135 (Brick 1.2): pure gesture-safety decisions.
 *
 * Android's own gestures always stay Android's. These
 * helpers are deliberately free of Android/Compose types
 * so the reserved-zone, exclusion-budget, handle and
 * remap rules are unit-testable off-device. Callers own
 * the actual windows and detectors; this file only
 * decides.
 */

/** A rectangle in dp, window-local coordinates. */
data class ExclusionRectDp(val left: Float, val top: Float,
                           val right: Float, val bottom: Float) {
    val widthDp: Float get() = (right - left).coerceAtLeast(0f)
    val heightDp: Float get() = (bottom - top).coerceAtLeast(0f)
}

/** Android honours at most 200dp of vertical system-
 *  gesture exclusion per edge outside the IME/Home
 *  exceptions. Boo(k) requests never exceed it. */
const val EXCLUSION_MAX_VERTICAL_DP = 200f

/** Cap one rect's vertical extent to the honoured
 *  budget, trimming symmetrically around its centre
 *  (the handle stays covered) and clamping inside the
 *  window. Pure. */
fun capExclusionRect(rect: ExclusionRectDp,
                     windowWidthDp: Float,
                     windowHeightDp: Float,
                     maxVerticalDp: Float =
                         EXCLUSION_MAX_VERTICAL_DP): ExclusionRectDp {
    val left = rect.left.coerceIn(0f, windowWidthDp)
    val right = rect.right.coerceIn(left, windowWidthDp)
    var top = rect.top
    var bottom = rect.bottom
    if (bottom - top > maxVerticalDp) {
        val centre = (top + bottom) / 2f
        top = centre - maxVerticalDp / 2f
        bottom = centre + maxVerticalDp / 2f
    }
    top = top.coerceIn(0f, windowHeightDp)
    bottom = bottom.coerceIn(top, windowHeightDp)
    return ExclusionRectDp(left, top, right, bottom)
}

/** Per-edge ledger: total honoured vertical exclusion
 *  on one edge never exceeds 200dp. Rects are kept in
 *  priority order; a rect that would bust the budget
 *  is trimmed to the remaining budget, and dropped
 *  when nothing remains. Pure. */
fun exclusionLedger(rects: List<ExclusionRectDp>,
                    windowWidthDp: Float,
                    windowHeightDp: Float,
                    maxVerticalDp: Float =
                        EXCLUSION_MAX_VERTICAL_DP): List<ExclusionRectDp> {
    var remaining = maxVerticalDp
    val out = mutableListOf<ExclusionRectDp>()
    for (rect in rects) {
        if (remaining <= 0f) break
        val capped = capExclusionRect(rect, windowWidthDp,
            windowHeightDp, remaining)
        if (capped.widthDp > 0f && capped.heightDp > 0f) {
            out += capped
            remaining -= capped.heightDp
        }
    }
    return out
}

/** Capsule exclusion rects by overlay phase.
 *  0 hidden / keyboard reply: none (clear).
 *  v142: the overlay window top is the physical
 *  screen top in every phase and the capsule sits
 *  anchorTopDp inside it, so every rect is offset
 *  by the anchor — the bubble/handle area only,
 *  never the invisible strip above it.
 *  2 pancake: the 36x72dp strip at the anchor.
 *  1 minimised: the bubble area (60dp) at the
 *  anchor.
 *  1 expanded: ONLY the edge handle strip at the
 *  capsule anchor — never the full-display window
 *  (v134 and earlier requested the whole window,
 *  which Android cannot honour past 200dp and which
 *  could steal Back unpredictably). Pure. */
fun capsuleExclusionRects(phase: Int,
                          expanded: Boolean,
                          replying: Boolean,
                          islandLeft: Boolean,
                          windowWidthDp: Float,
                          windowHeightDp: Float,
                          anchorTopDp: Float,
                          // v151: the capsule window is
                          // fixed full-display in every
                          // state, so the minimised rect
                          // is the pill width at the dock
                          // edge, never the window width.
                          // 0 = legacy narrow window
                          // (rect = whole window).
                          miniWidthDp: Float = 0f):
        List<ExclusionRectDp> {
    if (phase == 0 || replying ||
        windowWidthDp <= 0f || windowHeightDp <= 0f)
        return emptyList()
    fun edgeRect(w: Float, h: Float):
            ExclusionRectDp {
        val top = anchorTopDp.coerceIn(0f,
            (windowHeightDp - h).coerceAtLeast(0f))
        val width = w.coerceIn(0f, windowWidthDp)
        return if (islandLeft)
            ExclusionRectDp(0f, top, width, top + h)
        else ExclusionRectDp(windowWidthDp - width,
            top, windowWidthDp, top + h)
    }
    val rect = when {
        // v151: 36dp strip at the dock edge of
        // the fixed full-display window (was the
        // whole 36dp pancake window).
        phase == 2 -> edgeRect(36f, 72f)
        expanded -> edgeRect(36f, 72f)
        else -> edgeRect(
            if (miniWidthDp > 0f) miniWidthDp
            else windowWidthDp, 60f)
    }
    return exclusionLedger(listOf(rect),
        windowWidthDp, windowHeightDp)
}

/** Reserved zones for home pull gestures, in dp
 *  relative to the padded home box (which already
 *  excludes the status/nav bars themselves).
 *  [statusGuardDp] extra guard below the status bar;
 *  [mandatoryBottomDp] mandatory-gesture inset beyond
 *  the nav padding; assistant corners are squares at
 *  both bottom corners. Pure. */
data class PullReservedZones(
    val statusGuardDp: Float = 8f,
    val mandatoryBottomDp: Float = 0f,
    val assistantCornerDp: Float = 64f)

enum class PullDirection { Down, Up }

/** May a pull in [direction] starting at (xDp, yDp)
 *  in a widthDp x heightDp home box fire? System
 *  zones win: status-bar guard for pull-down,
 *  mandatory bottom zone and assistant corners for
 *  pull-up. Pure. */
fun pullStartAllowed(direction: PullDirection,
                     xDp: Float, yDp: Float,
                     widthDp: Float, heightDp: Float,
                     zones: PullReservedZones): Boolean {
    if (widthDp <= 0f || heightDp <= 0f) return false
    return when (direction) {
        PullDirection.Down -> yDp >= zones.statusGuardDp
        PullDirection.Up -> {
            val bottomLimit = heightDp -
                zones.mandatoryBottomDp.coerceAtLeast(0f)
            if (yDp > bottomLimit) false
            else {
                val c = zones.assistantCornerDp
                val inCornerY = yDp > heightDp - c
                val inCornerX = xDp < c || xDp > widthDp - c
                !(inCornerY && inCornerX)
            }
        }
    }
}

/** Gesture remap state: "none"/"off" truly off. Pure. */
fun swipeGestureEnabled(action: String): Boolean =
    action != "none" && action != "off"

fun editGestureLongPressEnabled(editGesture: String): Boolean =
    editGesture == "longpress" || editGesture == "both"

fun editGesturePinchEnabled(editGesture: String): Boolean =
    editGesture == "pinch" || editGesture == "both"

/** Taskbar handle edge: "dock" (default, follows the
 *  dock) or an explicit edge chosen by the user to
 *  avoid an OEM edge panel. The summoned taskbar
 *  itself always opens at the dock; only the handle
 *  moves. Pure. */
fun taskbarHandleEdge(choice: String,
                      dockPosition: String): String =
    when (choice) {
        "left", "right", "bottom" -> choice
        else -> dockPosition
    }

/** Handle size presets. Standard is exactly the
 *  settled v79/v83 geometry; small/large scale the
 *  visible sliver and its touch strip together.
 *  Returns (touchWidthDp, touchHeightDp,
 *  visibleWidthDp, visibleHeightDp) for a side
 *  handle; bottom handles swap width/height roles
 *  via [taskbarHandleGeometry]. Pure. */
fun taskbarHandleSizeScale(size: String): Float =
    when (size) {
        "small" -> 0.75f
        "large" -> 1.35f
        else -> 1f
    }

data class TaskbarHandleGeometry(
    val touchWidthDp: Int, val touchHeightDp: Int,
    val visibleWidthDp: Float, val visibleHeightDp: Float)

fun taskbarHandleGeometry(edge: String,
                          size: String): TaskbarHandleGeometry {
    val s = taskbarHandleSizeScale(size)
    return if (edge == "bottom") TaskbarHandleGeometry(
        touchWidthDp = (TASKBAR_TRIGGER_BOTTOM_WIDTH_DP * s)
            .toInt().coerceAtLeast(40),
        touchHeightDp = TASKBAR_TRIGGER_BOTTOM_HEIGHT_DP,
        visibleWidthDp = TASKBAR_HANDLE_BOTTOM_WIDTH_DP * s,
        visibleHeightDp = TASKBAR_HANDLE_BOTTOM_HEIGHT_DP)
    else TaskbarHandleGeometry(
        touchWidthDp = TASKBAR_TRIGGER_SIDE_WIDTH_DP,
        touchHeightDp = (TASKBAR_TRIGGER_SIDE_HEIGHT_DP * s)
            .toInt().coerceIn(48, 160),
        visibleWidthDp = TASKBAR_HANDLE_SIDE_WIDTH_DP,
        visibleHeightDp = TASKBAR_HANDLE_SIDE_HEIGHT_DP * s)
}

/** Handle opacity: user slider 0.10..0.70, default is
 *  the settled faint 0.30. Pure. */
fun taskbarHandleAlpha(opacity: Float): Float =
    if (opacity.isFinite()) opacity.coerceIn(0.10f, 0.70f)
    else TASKBAR_HANDLE_FILL_ALPHA

/** Move-along-edge offset clamp. Side handles travel
 *  vertically inside the surface, clearing the
 *  capsule zone when they share its edge; bottom
 *  handles travel horizontally from centre. Returns
 *  the clamped top (side) or centre offset (bottom).
 *  Pure. */
fun taskbarSideHandleTopDp(desiredTopDp: Int,
                           offsetDp: Int,
                           surfaceHeightDp: Int,
                           triggerHeightDp: Int,
                           capsuleZoneBottomDp: Int,
                           sameEdgeAsCapsule: Boolean): Int {
    val clearTop = if (sameEdgeAsCapsule)
        capsuleZoneBottomDp + 8 else 8
    val maxTop = (surfaceHeightDp - triggerHeightDp - 8)
        .coerceAtLeast(clearTop)
    return (desiredTopDp + offsetDp)
        .coerceIn(clearTop, maxTop)
}

fun taskbarBottomHandleOffsetDp(offsetDp: Int,
                                surfaceWidthDp: Int,
                                triggerWidthDp: Int): Int {
    val max = ((surfaceWidthDp - triggerWidthDp) / 2 - 8)
        .coerceAtLeast(0)
    return offsetDp.coerceIn(-max, max)
}

/** One-owner trigger tap decision: a short, small
 *  press that never reached a swipe stage is a tap.
 *  Pure. */
fun taskbarTriggerTap(durationMs: Long,
                      travelDp: Float,
                      stageReached: Int,
                      tapOnly: Boolean): Boolean =
    stageReached == 0 && durationMs < 400L &&
        travelDp < 16f

/** Pancake long-press remap. Default "dismiss"
 *  preserves the settled behaviour; "minimise" keeps
 *  the capsule minimised/pancaked; "none" does
 *  nothing. Pure. */
fun pancakeLongPressAction(choice: String): PancakeGesture =
    when (choice) {
        "minimise" -> PancakeGesture.Minimise
        "none", "off" -> PancakeGesture.None
        else -> PancakeGesture.Dismiss
    }
