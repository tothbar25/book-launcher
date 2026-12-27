package com.walhsys.foldduo

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.unit.dp

/**
 * v53 (Barney): every scrollable fades before content leaves
 * its bounds — and the beginning is NOT faded until it has
 * actually scrolled out of bounds (same at the end: no fade
 * once the last item is fully in). Strength ramps with the
 * distance scrolled past each edge, so the fade grows in
 * over the fade width instead of snapping on at 1px.
 *
 * Distances are read inside the draw pass, so scrolling
 * invalidates drawing only — no recomposition per frame, and
 * no offscreen layer at all while both strengths are zero
 * (content fits / sitting at both ends).
 */
fun edgeFadeStrength(distancePx: Float, fadePx: Float): Float =
    if (distancePx <= 0f || fadePx <= 0f) 0f
    // v59 (Barney: Library bottom labels hard-clipped
    // again): ramping over the FULL fade width meant
    // that when only a label's height remained beyond
    // the edge, fade strength was ~10% — invisible, so
    // it read as a hard cut. Content that is leaving
    // the bounds must already be fading strongly at
    // the edge; reach full strength over the first
    // 30% of the fade width. Fits / at-rest still 0.
    else (distancePx / (fadePx * 0.3f)).coerceIn(0f, 1f)

private fun Modifier.edgeFade(
    vertical: Boolean,
    startDistancePx: () -> Float,
    endDistancePx: () -> Float,
    fadeDp: Float,
    endFadeDp: Float
): Modifier = drawWithContent {
    val fade = fadeDp.dp.toPx()
        .coerceAtMost((if (vertical) size.height else size.width) / 2f)
    val endFade = endFadeDp.dp.toPx()
        .coerceAtMost((if (vertical) size.height else size.width) / 2f)
    val start = edgeFadeStrength(startDistancePx(), fade)
    val end = edgeFadeStrength(endDistancePx(), endFade)
    if (start <= 0f && end <= 0f) {
        drawContent()
        return@drawWithContent
    }
    with(drawContext.canvas) {
        saveLayer(Rect(0f, 0f, size.width, size.height), Paint())
        drawContent()
        if (start > 0f) {
            val edgeAlpha = 1f - start
            if (vertical) drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = edgeAlpha),
                    1f to Color.Black, startY = 0f, endY = fade),
                size = Size(size.width, fade), blendMode = BlendMode.DstIn)
            else drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = edgeAlpha),
                    1f to Color.Black, startX = 0f, endX = fade),
                size = Size(fade, size.height), blendMode = BlendMode.DstIn)
        }
        if (end > 0f) {
            val edgeAlpha = 1f - end
            if (vertical) drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Black,
                    1f to Color.Black.copy(alpha = edgeAlpha),
                    startY = size.height - endFade, endY = size.height),
                topLeft = Offset(0f, size.height - endFade),
                size = Size(size.width, endFade), blendMode = BlendMode.DstIn)
            else drawRect(
                brush = Brush.horizontalGradient(
                    0f to Color.Black,
                    1f to Color.Black.copy(alpha = edgeAlpha),
                    startX = size.width - endFade, endX = size.width),
                topLeft = Offset(size.width - endFade, 0f),
                size = Size(endFade, size.height), blendMode = BlendMode.DstIn)
        }
        restore()
    }
}

/** Remaining scrollable distance; 0 before first layout
 *  (maxValue is Int.MAX_VALUE until measured) and whenever
 *  the content fits, so a fitting list never fades. */
private fun ScrollState.endDistancePx(): Float =
    scrollEndDistancePx(maxValue, value, false)

/** v219 (T3-cut, ghosting trace §2): the pure
 *  end-distance contract. "Fits" (measured,
 *  max <= 0) and "not yet measured"
 *  (max == Int.MAX_VALUE) were CONFLATED: both
 *  returned 0, so on the opening frames — and
 *  across every branch flip, while the new
 *  content is being measured — a straddling
 *  row was HARD-CLIPPED at full alpha instead
 *  of fading. A surface that knows its content
 *  overflows passes [armUntilMeasured] = true:
 *  unmeasured then reads as "more below"
 *  (armed), while a measured fit still reads 0
 *  and never fades. Default false everywhere:
 *  other surfaces' settled fade behaviour is
 *  NOT silently re-defaulted. */
fun scrollEndDistancePx(maxValue: Int, value: Int,
                        armUntilMeasured: Boolean):
        Float = when {
    maxValue == Int.MAX_VALUE ->
        if (armUntilMeasured) Float.MAX_VALUE else 0f
    maxValue <= 0 -> 0f
    else -> (maxValue - value).coerceAtLeast(0)
        .toFloat()
}

private fun ScrollState.endDistancePx(
        armUntilMeasured: Boolean): Float =
    scrollEndDistancePx(maxValue, value,
        armUntilMeasured)

fun Modifier.verticalScrollEdgeFade(
    state: ScrollState, fadeDp: Float = 36f,
    bottomFadeDp: Float = fadeDp,
    armEndFadeUntilMeasured: Boolean = false
): Modifier = edgeFade(true,
    { state.value.toFloat() },
    { state.endDistancePx(armEndFadeUntilMeasured) },
    fadeDp, bottomFadeDp)

fun Modifier.horizontalScrollEdgeFade(
    state: ScrollState, fadeDp: Float = 28f
): Modifier = edgeFade(false,
    { state.value.toFloat() }, { state.endDistancePx() },
    fadeDp, fadeDp)

fun Modifier.verticalScrollEdgeFade(
    state: LazyListState, fadeDp: Float = 44f,
    bottomFadeDp: Float = fadeDp, forceBottom: Boolean = false
): Modifier = edgeFade(true,
    {
        if (state.firstVisibleItemIndex > 0) Float.MAX_VALUE
        else state.firstVisibleItemScrollOffset.toFloat()
    },
    {
        when {
            forceBottom -> Float.MAX_VALUE
            !state.canScrollForward -> 0f
            else -> {
                val info = state.layoutInfo
                val last = info.visibleItemsInfo.lastOrNull()
                when {
                    last == null -> 0f
                    last.index < info.totalItemsCount - 1 ->
                        Float.MAX_VALUE
                    else -> (last.offset + last.size -
                        info.viewportEndOffset).toFloat()
                        .coerceAtLeast(1f)
                }
            }
        }
    }, fadeDp, bottomFadeDp)

fun Modifier.verticalScrollEdgeFade(
    state: LazyGridState, fadeDp: Float = 44f,
    bottomFadeDp: Float = fadeDp, forceBottom: Boolean = false
): Modifier = edgeFade(true,
    {
        if (state.firstVisibleItemIndex > 0) Float.MAX_VALUE
        else state.firstVisibleItemScrollOffset.toFloat()
    },
    {
        when {
            forceBottom -> Float.MAX_VALUE
            !state.canScrollForward -> 0f
            else -> {
                val info = state.layoutInfo
                val last = info.visibleItemsInfo.lastOrNull()
                when {
                    last == null -> 0f
                    last.index < info.totalItemsCount - 1 ->
                        Float.MAX_VALUE
                    else -> (last.offset.y + last.size.height -
                        info.viewportEndOffset).toFloat()
                        .coerceAtLeast(1f)
                }
            }
        }
    }, fadeDp, bottomFadeDp)

/** Distance-driven variant for non-Compose scrollers
 *  (Discover WebView): pass px scrolled from the top and
 *  px still below (any large value while more remains). */
fun Modifier.verticalScrollEdgeFadeDistances(
    topDistancePx: Float, bottomDistancePx: Float,
    fadeDp: Float = 44f, bottomFadeDp: Float = fadeDp
): Modifier = edgeFade(true,
    { topDistancePx }, { bottomDistancePx }, fadeDp, bottomFadeDp)

/** Drop-in replacements for verticalScroll/horizontalScroll
 *  with the edge fade wired to the same state. */
@Composable
fun Modifier.verticalScrollWithEdgeFade(
    fadeDp: Float = 36f,
    bottomFadeDp: Float = fadeDp,
    armEndFadeUntilMeasured: Boolean = false
): Modifier {
    val state = rememberScrollState()
    return verticalScrollEdgeFade(state, fadeDp,
        bottomFadeDp, armEndFadeUntilMeasured)
        .verticalScroll(state)
}

@Composable
fun Modifier.horizontalScrollWithEdgeFade(
    fadeDp: Float = 28f
): Modifier {
    val state = rememberScrollState()
    return horizontalScrollEdgeFade(state, fadeDp)
        .horizontalScroll(state)
}

/** v129 ROOT CAUSE (Barney: App Library STILL
 *  scrolled to the bottom on first open after
 *  updating, despite the v128 scrollToItem(0) on
 *  first composition): rememberLazyGridState() is
 *  rememberSaveable — the pre-update scroll index
 *  is restored from the saved-instance-state
 *  bundle into the fresh process. The v128 reset
 *  raced that restore: the Library page composes
 *  in the pager before the app inventory lands,
 *  so scrollToItem(0) ran against an empty/few-
 *  item grid and completed as a no-op, then the
 *  restored first-visible index anchored the grid
 *  once the real items arrived. No effect ordering
 *  can win that race reliably.
 *  Fix by construction: Library grids use a plain
 *  remember (NOT saveable) LazyGridState. Nothing
 *  is ever written to or restored from the bundle,
 *  so a fresh process / fresh composition starts
 *  at index 0 by construction, whenever items
 *  land. In-session behaviour is unchanged: the
 *  pager keeps the page composed while browsing,
 *  and leaving the Library still resets to top
 *  via LibraryReset. A fold/rotate recreation
 *  also starts at top, consistent with that rule. */
@Composable
fun rememberLibraryGridState(): LazyGridState =
    remember { LazyGridState() }

/** v129: same non-saveable rule for the Library
 *  sort ribbons (rememberScrollState is saveable
 *  too and restored its pre-update offset). */
@Composable
fun rememberLibraryScrollState(): ScrollState =
    remember { ScrollState(0) }
