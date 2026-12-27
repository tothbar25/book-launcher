package com.walhsys.foldduo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.walhsys.bookcore.search.Prediction
import com.walhsys.bookcore.search.PredictionKind

/**
 * v215 (§8): the predictive section inside Boo(k)
 * Search — the ONLY surface predictions render on
 * (zero-query predictions appear here too, under
 * "Likely right now", never on the capsule or the
 * home screen). One ranked list from the shared
 * core; each row carries its Why-this? line from the
 * core's reason codes. Rows mirror the Best matches
 * rows' shape so the panel reads as one list.
 *
 * v217 (S2, lag/touch trace §2 R1): rows are KEYED
 * by candidateId and a press resolves BY IDENTITY
 * at release time. In v215/v216 the rows were
 * unkeyed positional children of a plain Column
 * and the list is replaced wholesale per keystroke:
 * Compose dispatched the press to the node at the
 * touch position, and clickable fired whichever
 * row's closure occupied that node at release — a
 * re-sort between finger-down and finger-up picked
 * a different prediction than the one pressed, and
 * a disposed node cancelled the press silently.
 * Keyed, a row's node (and its press) travels WITH
 * its prediction through a re-sort; at release the
 * row resolves the pressed candidateId against the
 * current list via [resolvePredictionPress] and
 * picks exactly that prediction — or nothing, when
 * that prediction itself is gone (the honest
 * cancel: the thing you pressed no longer exists).
 */

/** v217 (S2): release-time press resolution — the
 *  prediction a press lands on is the one whose
 *  candidateId was pressed, looked up in the list
 *  as it stands at release; null when that
 *  prediction is no longer in the list (the press
 *  is then honestly cancelled, never redirected to
 *  whichever row slid into its place). Pure: the
 *  rows below call exactly this. */
fun resolvePredictionPress(
        pressedCandidateId: String,
        current: List<Prediction>): Prediction? =
    current.firstOrNull {
        it.candidateId == pressedCandidateId }
@Composable
fun PredictivePredictionsSection(
        title: String,
        predictions: List<Prediction>,
        apps: List<AppEntry>,
        onPick: (Prediction) -> Unit,
        // v219 (T1, tap-drop trace F1/F2): press
        // lifecycle hooks — SUPERSEDED in v220
        // (S1a/S1d, dead-taps investigation +
        // conviction trace): the gate is no
        // longer fed by the interaction
        // collector. onPointerDown/onPointerUp
        // fire from the row's own NON-CONSUMING
        // pointer observers, synchronously
        // during dispatch (Initial pass down /
        // Final pass release — the release
        // observer runs after the click
        // machinery of the same event has
        // resolved, so a deferred list can only
        // be applied behind a completed press).
        // The overlay's hold is therefore a
        // function of pointer state itself, not
        // of a coroutine's schedule. The
        // collector survives for exactly one
        // job: PressInteraction.Cancel — an
        // ancestor claiming the press — now
        // reported via onPressCancelInteraction
        // (v219 logged nothing there: arrival +
        // silence was its signature).
        onPointerDown: (Prediction, Long, Float,
            Float) -> Unit = { _, _, _, _ -> },
        onPointerUp: (Prediction, Long) -> Unit =
            { _, _ -> },
        onPressCancelInteraction:
            (Prediction) -> Unit = {},
        onPressCancelled: (Prediction) -> Unit = {},
        // v220 (S1c): the row-quantised visible
        // cap — at most this many WHOLE rows
        // render (see wholePredictionRowsThatFit).
        maxRows: Int = Int.MAX_VALUE) {
    val shown = if (maxRows == Int.MAX_VALUE)
        predictions
        else predictions.take(maxRows.coerceAtLeast(0))
    if (shown.isEmpty()) return
    val theme = LocalDuoTheme.current
    Text(tr(title), color = theme.onSheet.copy(alpha = .75f),
        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 4.dp))
    shown.forEach { p ->
      key(p.candidateId) {
        val app = if (p.candidateId.startsWith("app:"))
            apps.firstOrNull {
                it.packageName ==
                    p.candidateId.removePrefix("app:") }
            else null
        val interactionSource = remember {
            androidx.compose.foundation.interaction
                .MutableInteractionSource() }
        // v220 (S1d): the collector's ONLY job
        // now — a PressInteraction.Cancel (an
        // ancestor claimed the press) is
        // reported, never silently swallowed.
        // It does NOT feed the hold (S1a): the
        // pointer observers below own that.
        androidx.compose.runtime.LaunchedEffect(
                interactionSource) {
            interactionSource.interactions.collect {
                if (it is androidx.compose.foundation
                        .interaction.PressInteraction
                        .Cancel)
                    onPressCancelInteraction(p) } }
        Row(verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                // v220 (S1a/S1d): NON-CONSUMING
                // down-observer — Initial pass,
                // so the callback (the overlay's
                // hold + the synchronous row-down
                // line) runs DURING the down's
                // own dispatch, before any
                // landing can interleave on the
                // main thread. Nothing here
                // consumes a change: the
                // clickable below sees the press
                // exactly as before.
                .pointerInput(p.candidateId) {
                    awaitPointerEventScope {
                        while (true) {
                            val event =
                                awaitPointerEvent(
                                    PointerEventPass
                                        .Initial)
                            if (event.type ==
                                PointerEventType
                                    .Press) {
                                for (change in
                                    event.changes) {
                                    if (change
                                        .changedToDownIgnoreConsumed())
                                        onPointerDown(p,
                                            change.id.value,
                                            change.position.x,
                                            change.position.y)
                                } } } } }
                // v220 (S1a): the release observer
                // — Final pass, so it runs AFTER
                // the click machinery of the
                // same Up event (Main pass) has
                // resolved the press by identity;
                // only then may a deferred list
                // be applied. Exit settles too
                // (a pointer leaving the window
                // mid-press), so the hold cannot
                // stick.
                .pointerInput(p.candidateId) {
                    awaitPointerEventScope {
                        while (true) {
                            val event =
                                awaitPointerEvent(
                                    PointerEventPass
                                        .Final)
                            when (event.type) {
                                PointerEventType
                                    .Release ->
                                    for (change in
                                        event.changes) {
                                        if (change
                                            .changedToUpIgnoreConsumed())
                                            onPointerUp(p,
                                                change.id
                                                    .value) }
                                PointerEventType
                                    .Exit ->
                                    for (change in
                                        event.changes)
                                        onPointerUp(p,
                                            change.id
                                                .value)
                                else -> { }
                            } } } }
                .clickable(interactionSource =
                        interactionSource,
                    indication = androidx.compose.foundation
                        .LocalIndication.current) {
                    // v217 (S2): resolve BY IDENTITY
                    // against the list as it stands
                    // at release — the pressed
                    // prediction, or an honest
                    // cancel when it is gone.
                    // v219 (T1): under the press
                    // gate the list cannot have
                    // changed mid-press, so a null
                    // here means the prediction was
                    // already gone when pressed.
                    // v220 (S1a): the list the click
                    // resolves against is still the
                    // pressed list — the deferred
                    // landing is applied by the
                    // Final-pass release observer
                    // above, behind this resolution.
                    val resolved =
                        resolvePredictionPress(
                            p.candidateId, predictions)
                    if (resolved != null)
                        onPick(resolved)
                    else onPressCancelled(p) }
                .padding(horizontal = 10.dp,
                    vertical = 8.dp)) {
            if (app != null) {
                AppIcon(app, showLabel = false,
                    onLongPress = {}, iconSize = 38f)
            } else {
                Box(Modifier.size(38.dp)
                    .clip(currentIconShape())
                    .background(theme.onSheet
                        .copy(alpha = .14f)),
                    contentAlignment = Alignment.Center) {
                    DuoGlyph(when (p.kind) {
                        PredictionKind.DESTINATION ->
                            "settings"
                        PredictionKind.CONCEPT ->
                            "sparkle"
                        else -> "search" },
                        theme.onSheet, 20.dp)
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                // v218 (S5): the title is shaped
                // by predictionRowTitle — a
                // concept row shows the text its
                // tap will search for, a
                // completion row shows the query
                // it will complete to; no two
                // rows render one label with two
                // different behaviours.
                Text(predictionRowTitle(p),
                    color = theme.onSheet,
                    fontSize = 15.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
                Text(tr(predictiveReasonText(p)),
                    color = theme.onSheet
                        .copy(alpha = .55f),
                    fontSize = 12.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            }
        }
      }
    }
}
