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
        // lifecycle hooks. onPressStart fires when
        // a row press begins (the overlay's gate
        // then defers pipeline list landings until
        // the press resolves); the pick/cancel
        // paths below end the press AFTER the
        // resolution, and a press the scrollable
        // claims (PressInteraction.Cancel) ends
        // via the interaction collector — so the
        // gate can never stick. Defaults keep the
        // section usable on other surfaces.
        onPressStart: (Prediction) -> Unit = {},
        onPressEnd: () -> Unit = {},
        onPressCancelled: (Prediction) -> Unit = {}) {
    if (predictions.isEmpty()) return
    val theme = LocalDuoTheme.current
    Text(tr(title), color = theme.onSheet.copy(alpha = .75f),
        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 4.dp))
    predictions.forEach { p ->
      key(p.candidateId) {
        val app = if (p.candidateId.startsWith("app:"))
            apps.firstOrNull {
                it.packageName ==
                    p.candidateId.removePrefix("app:") }
            else null
        val interactionSource = remember {
            androidx.compose.foundation.interaction
                .MutableInteractionSource() }
        androidx.compose.runtime.LaunchedEffect(
                interactionSource) {
            interactionSource.interactions.collect {
                when (it) {
                    is androidx.compose.foundation
                        .interaction.PressInteraction
                        .Press -> onPressStart(p)
                    is androidx.compose.foundation
                        .interaction.PressInteraction
                        .Cancel -> onPressEnd()
                    else -> { }
                } } }
        Row(verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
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
                    val resolved =
                        resolvePredictionPress(
                            p.candidateId, predictions)
                    if (resolved != null)
                        onPick(resolved)
                    else onPressCancelled(p)
                    onPressEnd() }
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
