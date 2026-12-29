package com.walhsys.foldduo

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.walhsys.bookcore.intentsearch.RankedResult
import com.walhsys.bookcore.intentsearch.SearchFallback
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.net.URI

/**
 * v216 (Intent Search, Step 2): the streaming web
 * results section inside the Search overlay's
 * provider mode. As engines answer, the merged list
 * re-renders (the core's onMerged stream); when the
 * search settles, the header shows the module's own
 * tally line — "N of M engines answered" — and a thin
 * panel offers the one-tap fallback to the user's
 * chosen provider (SearchFallback; no chosen provider
 * = no fallback row, never a hardwired default).
 *
 * Kept out of MainActivity.kt's giant overlay
 * composable on purpose (the v215 predictive section
 * set the same precedent): this section owns its
 * state and its IO.
 */
@Composable
fun IntentSearchSection(prefs: Prefs, query: String,
                        onOpenUrl: (String) -> Unit) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var header by remember {
        mutableStateOf<String?>(null) }
    var results by remember {
        mutableStateOf<List<RankedResult>>(emptyList()) }
    var withheld by remember {
        mutableStateOf(0) }
    var fallbackUrl by remember {
        mutableStateOf<String?>(null) }
    var fallbackName by remember {
        mutableStateOf<String?>(null) }
    var searching by remember {
        mutableStateOf(false) }
    val q = query.trim()
    LaunchedEffect(q, prefs.intentSearchEnabled,
        prefs.intentSearchOptIns) {
        header = null
        results = emptyList()
        withheld = 0
        fallbackUrl = null
        fallbackName = null
        searching = false
        if (!prefs.intentSearchEnabled || q.length < 3)
            return@LaunchedEffect
        searching = true
        delay(600)
        val settings = IntentSearchRuntime.settings(prefs)
        val scorer = withContext(Dispatchers.IO) {
            launcherIntentScorer(context) }
        val report = withContext(Dispatchers.IO) {
            // v230 (Slice 2, S3a): cooldown deadlines
            // survive the process now — restore once
            // before the fan-out, persist the settled
            // deadlines after it.
            val syncStore = BookSyncStore(context)
            IntentSearchRuntime
                .restoreCooldowns(syncStore)
            val r = IntentSearchRuntime.engine.search(
                query = q, settings = settings,
                privateMode = false,
                intentScorer = scorer,
                onMerged = { merged ->
                    results = merged })
            IntentSearchRuntime
                .persistCooldowns(syncStore)
            r
        }
        header = report.headerLine
        results = report.results
        withheld = report.withheld.size
        searching = false
        if (SearchFallback.isThin(report.answeredCount,
                report.results.size)) {
            val url = SearchFallback.url(q, settings)
            if (url != null) {
                fallbackUrl = url
                fallbackName = settings.fallbackProviderId
                    ?.let { searchProviderOf(it).name }
            }
        }
    }
    if (!prefs.intentSearchEnabled || q.length < 3)
        return
    Column(Modifier.fillMaxWidth()
        .padding(top = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Intent Search"),
                color = theme.onSheet.copy(alpha = .75f),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f))
            Text(header ?: if (searching)
                    tr("Asking the engines…") else "",
                color = theme.onSheet.copy(alpha = .55f),
                fontSize = 12.sp)
        }
        results.forEach { ranked ->
            val r = ranked.result
            Row(verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpenUrl(r.url) }
                    .padding(horizontal = 10.dp,
                        vertical = 8.dp)) {
                DuoGlyph("search",
                    bookTint(r.title), 18.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.title, color = theme.onSheet,
                        fontSize = 15.sp, maxLines = 2,
                        overflow = TextOverflow.Ellipsis)
                    Text(hostOf(r.url),
                        color = theme.link,
                        fontSize = 12.sp, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                    if (r.snippet.isNotBlank())
                        Text(r.snippet,
                            color = theme.onSheet
                                .copy(alpha = .68f),
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            maxLines = 2,
                            overflow =
                                TextOverflow.Ellipsis)
                    Text(ranked.whyThis,
                        color = theme.onSheet
                            .copy(alpha = .5f),
                        fontSize = 11.sp, maxLines = 2,
                        overflow = TextOverflow.Ellipsis)
                }
            }
        }
        if (withheld > 0)
            Text(tr("Withheld by your Intent Engine " +
                    "choices") + ": $withheld",
                color = theme.onSheet.copy(alpha = .55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(
                    horizontal = 10.dp, vertical = 4.dp))
        val url = fallbackUrl
        val name = fallbackName
        if (url != null && name != null) {
            Row(verticalAlignment =
                    Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onOpenUrl(url) }
                    .padding(horizontal = 10.dp,
                        vertical = 8.dp)) {
                DuoGlyph("search",
                    theme.onSheet.copy(alpha = .7f), 18.dp)
                Spacer(Modifier.width(12.dp))
                Text(tr("Search") + " $name " +
                        tr("for") + " \u201c$q\u201d",
                    color = theme.onSheet, fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

private fun hostOf(url: String): String =
    try { URI(url).host ?: url } catch (e: Exception) {
        url }
