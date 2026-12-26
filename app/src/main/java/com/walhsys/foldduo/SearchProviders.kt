package com.walhsys.foldduo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONArray

/**
 * v58 (Barney): replace Google search with another
 * provider; button + bar restyle to that provider's
 * colour cues. Names + colours only — no copied logos
 * or wordmarks, no implied endorsement. Queries and
 * suggestion requests go to the chosen provider.
 * Suggestions: Google/Bing/DuckDuckGo/Brave have public
 * keyless endpoints; Ecosia/Yahoo/Startpage/Qwant fall
 * back gracefully (recents still show).
 */
data class SearchProvider(
    val id: String, val name: String, val mark: String,
    val brand: Color, val barBg: Color, val barFg: Color,
    val searchUrl: String, val suggestUrl: String? = null,
    val suggestKind: String = "array")

val searchProviders = listOf(
    SearchProvider("google", "Google", "G",
        Color(0xFF4285F4), Color(0xFFFFFFFF), Color(0xFF202124),
        "https://www.google.com/search?q=",
        "https://suggestqueries.google.com/complete/search?client=firefox&q="),
    SearchProvider("bing", "Bing", "B",
        Color(0xFF008373), Color(0xFFFFFFFF), Color(0xFF111111),
        "https://www.bing.com/search?q=",
        "https://api.bing.com/osjson.aspx?query="),
    SearchProvider("duckduckgo", "DuckDuckGo", "D",
        Color(0xFFDE5833), Color(0xFFF7F7F7), Color(0xFF222222),
        "https://duckduckgo.com/?q=",
        "https://duckduckgo.com/ac/?q=", "duck"),
    SearchProvider("brave", "Brave Search", "B",
        Color(0xFFFB542B), Color(0xFF1E2029), Color(0xFFFFFFFF),
        "https://search.brave.com/search?q=",
        "https://search.brave.com/api/suggest?q="),
    SearchProvider("ecosia", "Ecosia", "E",
        Color(0xFF008009), Color(0xFFFFFFFF), Color(0xFF1A1A1A),
        "https://www.ecosia.org/search?q="),
    SearchProvider("yahoo", "Yahoo", "Y",
        Color(0xFF6001D2), Color(0xFFFFFFFF), Color(0xFF1D1D1F),
        "https://search.yahoo.com/search?p="),
    SearchProvider("startpage", "Startpage", "S",
        Color(0xFF6573FF), Color(0xFF17182B), Color(0xFFFFFFFF),
        "https://www.startpage.com/sp/search?query="),
    SearchProvider("qwant", "Qwant", "Q",
        Color(0xFF5C97FF), Color(0xFFFFFFFF), Color(0xFF1E1E2E),
        "https://www.qwant.com/?q="))

fun searchProviderOf(id: String): SearchProvider =
    searchProviders.firstOrNull { it.id == id }
        ?: searchProviders.first()

fun providerSearchUrl(p: SearchProvider, query: String): String =
    p.searchUrl + URLEncoder.encode(query.trim(), "UTF-8")
        .replace("+", "%20")

fun parseProviderSuggestions(p: SearchProvider,
                             body: String): List<String> = try {
    if (p.suggestKind == "duck") {
        val arr = JSONArray(body)
        (0 until arr.length()).mapNotNull {
            arr.optJSONObject(it)?.optString("phrase")
                ?.takeIf { s -> s.isNotBlank() } }
    } else {
        val arr = JSONArray(body).optJSONArray(1)
            ?: JSONArray()
        (0 until arr.length()).mapNotNull {
            arr.optString(it).takeIf { s -> s.isNotBlank() } }
    }
} catch (e: Exception) { emptyList() }

fun fetchProviderSuggestions(p: SearchProvider,
                             query: String): List<String> {
    val base = p.suggestUrl ?: return emptyList()
    return try {
        val suffix = if (p.id == "duckduckgo") "&type=list"
            else ""
        val conn = URL(base + URLEncoder.encode(query, "UTF-8")
            + suffix).openConnection() as HttpURLConnection
        conn.connectTimeout = 4000; conn.readTimeout = 4000
        conn.setRequestProperty("User-Agent", "Mozilla/5.0")
        val body = conn.inputStream.bufferedReader().readText()
        parseProviderSuggestions(p, body).take(6)
    } catch (e: Exception) { emptyList() }
}

/** Mini button + bar preview in the provider's colours. */
@Composable
fun SearchProviderPreview(p: SearchProvider) {
    Row(verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
            .padding(horizontal = 4.dp)) {
        Box(Modifier.size(30.dp).clip(CircleShape)
            .background(p.brand),
            contentAlignment = Alignment.Center) {
            Text(p.mark, color = Color.White,
                fontWeight = FontWeight.Bold, fontSize = 15.sp)
        }
        Spacer(Modifier.size(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f).height(30.dp)
                .clip(RoundedCornerShape(50))
                .background(p.barBg)
                .border(1.dp, p.brand.copy(alpha = .55f),
                    RoundedCornerShape(50))
                .padding(horizontal = 10.dp)) {
            Text(tr("Search") + " ${p.name}", color = p.barFg
                .copy(alpha = .65f), fontSize = 11.sp,
                maxLines = 1)
        }
    }
}

/** Settings + wizard picker: visual cards, tap applies. */
@Composable
fun SearchProviderSettings(prefs: Prefs) {
    val theme = LocalDuoTheme.current
    VisualChoice("Web search provider",
        searchProviders.map { it.id to it.name },
        prefs.searchProvider, columns = 2,
        preview = { id ->
            SearchProviderPreview(searchProviderOf(id)) }) {
        prefs.updateSearchProvider(it)
    }
    // v215 (Addendum S): the provenance line — shown
    // only while the effective provider is a sibling's
    // adopted default (no explicit choice here yet).
    if (!prefs.hasExplicitSearchProvider()) {
        val line = providerProvenanceLine(
            prefs.adoptedSearchProviderFrom,
            searchProviderOf(prefs.searchProvider).name)
        if (line.isNotEmpty())
            Text(tr(line),
                color = theme.onSheet.copy(alpha = .65f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp))
    }
    Text(tr("Searches and suggestions go to the chosen provider."),
        color = theme.onSheet.copy(alpha = .65f),
        fontSize = 12.sp,
        modifier = Modifier.padding(top = 6.dp))
}

/** v78 (Barney): long-pressing the search buttons
 *  area opens this pop-up — button style + provider,
 *  same controls as Settings, applied instantly. */
@Composable
fun SearchOptionsDialog(prefs: Prefs,
                        onDismiss: () -> Unit) {
    val theme = LocalDuoTheme.current
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.sheetSolid,
        shape = RoundedCornerShape(28.dp),
        title = { Text(tr("Search options"),
            color = theme.onSheet,
            fontWeight = FontWeight.SemiBold) },
        text = {
            Column(Modifier.height(430.dp)
                    .verticalScroll(rememberScrollState())) {
                VisualChoice("Search buttons",
                    listOf("separate" to "Separate",
                        "fused" to "Fused with dock",
                        "hidden" to "Hidden"),
                    prefs.searchButtonStyle, columns = 3,
                    preview = { DuoGlyph("search",
                        theme.onSheet, 24.dp) }) {
                    prefs.updateSearchButtonStyle(it) }
                if (prefs.searchButtonStyle == "hidden")
                    Text(tr("Search buttons are hidden. Open search with a swipe gesture: Settings, Gestures & haptics, set a swipe to Search."),
                        color = theme.onSheet
                            .copy(alpha = .68f),
                        fontSize = 12.sp,
                        modifier = Modifier
                            .padding(vertical = 4.dp))
                SearchProviderSettings(prefs)
            }
        },
        confirmButton = {
            androidx.compose.material3.Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(50)) {
                Text(tr("Done")) } })
}
