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
 */
@Composable
fun PredictivePredictionsSection(
        title: String,
        predictions: List<Prediction>,
        apps: List<AppEntry>,
        onPick: (Prediction) -> Unit) {
    if (predictions.isEmpty()) return
    val theme = LocalDuoTheme.current
    Text(tr(title), color = theme.onSheet.copy(alpha = .75f),
        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(bottom = 4.dp))
    predictions.forEach { p ->
        val app = if (p.candidateId.startsWith("app:"))
            apps.firstOrNull {
                it.packageName ==
                    p.candidateId.removePrefix("app:") }
            else null
        Row(verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable { onPick(p) }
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
                Text(p.label, color = theme.onSheet,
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
