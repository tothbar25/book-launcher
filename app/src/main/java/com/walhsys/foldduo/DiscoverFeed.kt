package com.walhsys.foldduo

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Locale

/**
 * Native Discover-style feed (v5), multi-source + on-device personalisation
 * (v11). Google offers no API for the real personalised Discover feed in a
 * third-party launcher, so this is native cards from public RSS, ranked
 * "For you" by recency + on-device affinity learned from taps/dwell and
 * explicit interests. NOTHING leaves the device: no account, no upload —
 * affinity/interests live in SharedPreferences and can be reset in
 * settings → Discover interests.
 *
 * Sources: BBC/Guardian/Sky/Independent/Telegraph/Channel 4/Al Jazeera/
 * Euronews/France 24/TechCrunch/Verge/Ars/BBC Sport/Sky Sports/FT publish
 * public RSS (verified working in Oct–Dec 2026 feed tests; direct fetch
 * from the build VM is proxy-blocked for most, so on-device is the proof).
 * Reuters, AP and ITV have no usable public RSS, so those are Google News
 * site-search feeds, labelled as such (Reuters/AP verified live from the
 * VM 16 Dec 2026, HTTP 200).
 */
data class NewsItem(
    val title: String,
    val link: String,
    val source: String,
    val sourceId: String,
    val category: String,
    val published: String,
    val publishedAt: Long,
    val imageUrl: String?,
    val topics: List<String>,
    /** "news" or "entertainment" — drives the Combined mix habits. */
    val kind: String = "news"
)

data class NewsSource(val id: String, val label: String, val category: String,
                      val url: String, val note: String = "", val country: String = "GB",
                      val kind: String = "news")

/** Countries for Discover (v11). Google News country editions
 *  (hl/gl/ceid) are the scalable backbone; native publisher RSS is added
 *  per country where a public feed is published. Default selection is the
 *  device locale country. Native feeds are the publishers' standard
 *  public RSS endpoints — the build VM's egress proxy blocks most direct
 *  fetches, so on-device loading is the proof for each. */
// v58 (Barney): substantially more countries. Google News
// country editions (hl/gl/ceid) generated per country below;
// existing native publisher feeds unchanged. Defaults are
// untouched (device locale country / saved selection).
val newsCountryEditions: List<Triple<String, String, String>> = listOf(
    Triple("GB", "United Kingdom", "en-GB"),
    Triple("US", "United States", "en-US"),
    Triple("IE", "Ireland", "en-IE"),
    Triple("HU", "Hungary", "hu"),
    Triple("DE", "Germany", "de"),
    Triple("FR", "France", "fr"),
    Triple("ES", "Spain", "es"),
    Triple("IT", "Italy", "it"),
    Triple("PT", "Portugal", "pt-PT"),
    Triple("NL", "Netherlands", "nl"),
    Triple("BE", "Belgium", "nl-BE"),
    Triple("CH", "Switzerland", "de-CH"),
    Triple("AT", "Austria", "de-AT"),
    Triple("PL", "Poland", "pl"),
    Triple("CZ", "Czechia", "cs"),
    Triple("SK", "Slovakia", "sk"),
    Triple("RO", "Romania", "ro"),
    Triple("BG", "Bulgaria", "bg"),
    Triple("HR", "Croatia", "hr"),
    Triple("SI", "Slovenia", "sl"),
    Triple("RS", "Serbia", "sr"),
    Triple("BA", "Bosnia & Herzegovina", "bs"),
    Triple("AL", "Albania", "sq"),
    Triple("MK", "North Macedonia", "mk"),
    Triple("GR", "Greece", "el"),
    Triple("TR", "Türkiye", "tr"),
    Triple("UA", "Ukraine", "uk"),
    Triple("RU", "Russia", "ru"),
    Triple("BY", "Belarus", "be"),
    Triple("LT", "Lithuania", "lt"),
    Triple("LV", "Latvia", "lv"),
    Triple("EE", "Estonia", "et"),
    Triple("FI", "Finland", "fi"),
    Triple("SE", "Sweden", "sv"),
    Triple("NO", "Norway", "no"),
    Triple("DK", "Denmark", "da"),
    Triple("IS", "Iceland", "is"),
    Triple("CA", "Canada", "en-CA"),
    Triple("MX", "Mexico", "es-MX"),
    Triple("BR", "Brazil", "pt-BR"),
    Triple("AR", "Argentina", "es-AR"),
    Triple("CL", "Chile", "es-CL"),
    Triple("CO", "Colombia", "es-CO"),
    Triple("PE", "Peru", "es-PE"),
    Triple("AU", "Australia", "en-AU"),
    Triple("NZ", "New Zealand", "en-NZ"),
    Triple("ZA", "South Africa", "en-ZA"),
    Triple("NG", "Nigeria", "en-NG"),
    Triple("KE", "Kenya", "en-KE"),
    Triple("EG", "Egypt", "ar-EG"),
    Triple("MA", "Morocco", "ar-MA"),
    Triple("DZ", "Algeria", "ar-DZ"),
    Triple("TN", "Tunisia", "ar-TN"),
    Triple("IL", "Israel", "he"),
    Triple("AE", "UAE", "ar-AE"),
    Triple("SA", "Saudi Arabia", "ar-SA"),
    Triple("QA", "Qatar", "ar-QA"),
    Triple("KW", "Kuwait", "ar-KW"),
    Triple("PK", "Pakistan", "ur"),
    Triple("IN", "India", "en-IN"),
    Triple("BD", "Bangladesh", "bn"),
    Triple("LK", "Sri Lanka", "si"),
    Triple("NP", "Nepal", "ne"),
    Triple("TH", "Thailand", "th"),
    Triple("VN", "Vietnam", "vi"),
    Triple("ID", "Indonesia", "id"),
    Triple("MY", "Malaysia", "ms"),
    Triple("PH", "Philippines", "en-PH"),
    Triple("SG", "Singapore", "en-SG"),
    Triple("JP", "Japan", "ja"),
    Triple("KR", "South Korea", "ko"),
    Triple("CN", "China", "zh-CN"),
    Triple("TW", "Taiwan", "zh-TW"),
    Triple("HK", "Hong Kong", "zh-HK"),
    Triple("INT", "International", "en"))
val newsCountries: List<Pair<String, String>> =
    newsCountryEditions.map { it.first to it.second }
fun countryFlag(code: String): String {
    if (code.length != 2) return "\uD83C\uDF0D"
    return code.uppercase().map {
        Character.toChars(0x1F1E6 + (it - 'A')).concatToString()
    }.joinToString("")
}
fun googleNewsEditionSource(code: String, label: String,
                            hl: String): NewsSource = NewsSource(
    "google-" + code.lowercase(), "Google News $label", "Top",
    "https://news.google.com/rss?hl=$hl&gl=$code" +
        "&ceid=$code:" + hl.substringBefore('-'),
    country = code)
fun newsCountryLabel(code: String): String =
    newsCountries.firstOrNull { it.first == code }?.second ?: code

val newsCategories = listOf("Top", "UK", "World", "Tech", "Sport", "Business")

val newsSources = listOf(
    // Top
    NewsSource("google", "Google News", "Top",
        "https://news.google.com/rss?hl=en-GB&gl=GB&ceid=GB:en",
        "Top stories · not personalised Discover"),
    NewsSource("bbc", "BBC News", "Top", "https://feeds.bbci.co.uk/news/rss.xml"),
    NewsSource("sky", "Sky News", "Top", "https://feeds.skynews.com/feeds/rss/home.xml"),
    NewsSource("independent", "The Independent", "Top", "https://www.independent.co.uk/rss"),
    NewsSource("telegraph", "The Telegraph", "Top", "https://www.telegraph.co.uk/rss.xml"),
    NewsSource("channel4", "Channel 4 News", "Top", "https://www.channel4.com/news/feed"),
    NewsSource("itv", "ITV News (via Google News)", "Top",
        "https://news.google.com/rss/search?q=site%3Aitv.com%20when%3A12h&hl=en-GB&gl=GB&ceid=GB:en",
        "No public ITV RSS — via Google News search"),
    // UK
    NewsSource("bbc-uk", "BBC UK", "UK", "https://feeds.bbci.co.uk/news/uk/rss.xml"),
    NewsSource("guardian-uk", "Guardian UK", "UK", "https://www.theguardian.com/uk-news/rss"),
    NewsSource("sky-uk", "Sky News UK", "UK", "https://feeds.skynews.com/feeds/rss/uk.xml"),
    NewsSource("independent-uk", "Independent UK", "UK",
        "https://www.independent.co.uk/news/uk/rss"),
    // World
    NewsSource("bbc-world", "BBC World", "World", "https://feeds.bbci.co.uk/news/world/rss.xml"),
    NewsSource("guardian-world", "Guardian World", "World", "https://www.theguardian.com/world/rss"),
    NewsSource("sky-world", "Sky News World", "World", "https://feeds.skynews.com/feeds/rss/world.xml"),
    NewsSource("aljazeera", "Al Jazeera", "World", "https://www.aljazeera.com/xml/rss/all.xml", country = "INT"),
    NewsSource("euronews", "Euronews", "World", "https://www.euronews.com/rss", country = "INT"),
    NewsSource("france24", "France 24", "World", "https://www.france24.com/en/rss", country = "INT"),
    NewsSource("reuters", "Reuters (via Google News)", "World",
        "https://news.google.com/rss/search?q=site%3Areuters.com%20when%3A12h&hl=en-GB&gl=GB&ceid=GB:en",
        "Reuters has no public RSS — via Google News search", country = "INT"),
    NewsSource("ap", "AP (via Google News)", "World",
        "https://news.google.com/rss/search?q=site%3Aapnews.com%20when%3A12h&hl=en-GB&gl=GB&ceid=GB:en",
        "AP has no public RSS — via Google News search", country = "INT"),
    // Tech
    NewsSource("techcrunch", "TechCrunch", "Tech", "https://techcrunch.com/feed/", country = "INT"),
    NewsSource("verge", "The Verge", "Tech", "https://www.theverge.com/rss/index.xml", country = "INT"),
    NewsSource("ars", "Ars Technica", "Tech", "https://feeds.arstechnica.com/arstechnica/index", country = "INT"),
    NewsSource("bbc-tech", "BBC Technology", "Tech",
        "https://feeds.bbci.co.uk/news/technology/rss.xml"),
    // Sport
    NewsSource("bbc-sport", "BBC Sport", "Sport", "https://feeds.bbci.co.uk/sport/rss.xml"),
    NewsSource("sky-sports", "Sky Sports", "Sport", "https://www.skysports.com/rss/12040"),
    NewsSource("bbc-football", "BBC Football", "Sport",
        "https://feeds.bbci.co.uk/sport/football/rss.xml"),
    // Business
    NewsSource("bbc-business", "BBC Business", "Business",
        "https://feeds.bbci.co.uk/news/business/rss.xml"),
    NewsSource("sky-business", "Sky Business", "Business",
        "https://feeds.skynews.com/feeds/rss/business.xml"),
    NewsSource("guardian-business", "Guardian Business", "Business",
        "https://www.theguardian.com/uk/business/rss"),
    NewsSource("ft", "Financial Times", "Business", "https://www.ft.com/world?format=rss", country = "INT"),
    // --- Country editions: Google News backbone + native publisher RSS ---
    NewsSource("google-us", "Google News US", "Top",
        "https://news.google.com/rss?hl=en-US&gl=US&ceid=US:en", country = "US"),
    NewsSource("npr", "NPR", "Top", "https://feeds.npr.org/1001/rss.xml", country = "US"),
    NewsSource("nyt", "New York Times", "Top",
        "https://rss.nytimes.com/services/xml/rss/nyt/HomePage.xml", country = "US"),
    NewsSource("cnn", "CNN", "World", "https://rss.cnn.com/rss/cnn_topstories.rss",
        country = "US"),
    NewsSource("google-ie", "Google News Ireland", "Top",
        "https://news.google.com/rss?hl=en-IE&gl=IE&ceid=IE:en", country = "IE"),
    NewsSource("rte", "RTÉ News", "Top", "https://www.rte.ie/rss/news.xml", country = "IE"),
    NewsSource("google-hu", "Google Hírek (Hungary)", "Top",
        "https://news.google.com/rss?hl=hu&gl=HU&ceid=HU:hu", country = "HU"),
    NewsSource("telex", "Telex", "Top", "https://telex.hu/rss", country = "HU"),
    NewsSource("index-hu", "Index.hu", "Top", "https://index.hu/24ora/rss/", country = "HU"),
    NewsSource("444", "444.hu", "Top", "https://444.hu/feed", country = "HU"),
    NewsSource("google-de", "Google News Deutschland", "Top",
        "https://news.google.com/rss?hl=de&gl=DE&ceid=DE:de", country = "DE"),
    NewsSource("tagesschau", "Tagesschau", "Top",
        "https://www.tagesschau.de/xml/rss2/", country = "DE"),
    NewsSource("dw", "DW English", "World", "https://rss.dw.com/rdf/rss-en-all",
        country = "DE"),
    NewsSource("google-fr", "Google Actualités (France)", "Top",
        "https://news.google.com/rss?hl=fr&gl=FR&ceid=FR:fr", country = "FR"),
    NewsSource("lemonde", "Le Monde", "Top", "https://www.lemonde.fr/rss/une.xml",
        country = "FR"),
    NewsSource("google-int", "Google News International", "Top",
        "https://news.google.com/rss?hl=en&gl=US&ceid=US:en", country = "INT")
) + newsCountryEditions.filter {
    it.first !in setOf("GB", "US", "IE", "HU", "DE", "FR", "INT")
}.map { googleNewsEditionSource(it.first, it.second, it.third) }
fun newsSourceById(id: String): NewsSource =
    newsSources.firstOrNull { it.id == id } ?: newsSources[0]

/** Interest topics matched against headline/description/category tags. */
val interestTopics = listOf(
    "Politics", "UK", "World", "Business", "Money", "Technology", "AI", "Sport",
    "Football", "Formula 1", "Health", "Science", "Climate", "Culture", "Film & TV",
    "Music", "Gaming", "Food & Drink", "Travel", "Crime", "Weather", "Cars",
    "Phones & Gadgets", "Space", "Education", "Property")

private val topicKeywords: Map<String, List<String>> = mapOf(
    "Politics" to listOf("parliament", "minister", "election", "labour", "conservative",
        "reform uk", "starmer", "government", "mp ", "brexit", "downing street"),
    "UK" to listOf("britain", "british", "england", "scotland", "wales", "london", "uk "),
    "World" to listOf("ukraine", "russia", "gaza", "israel", "trump", "china", "europe",
        "nato", "war", "president"),
    "Business" to listOf("business", "market", "shares", "company", "retail", "sales",
        "profit", "jobs", "economy"),
    "Money" to listOf("money", "bank", "mortgage", "interest rate", "inflation", "tax",
        "pension", "cost of living", "energy bills", "price"),
    "Technology" to listOf("tech", "software", "app ", "internet", "cyber", "data",
        "microsoft", "apple", "google", "samsung"),
    "AI" to listOf(" ai ", "artificial intelligence", "chatgpt", "gemini", "openai",
        "chatbot", "machine learning"),
    "Sport" to listOf("sport", "match", "league", "cup", "championship", "olympic",
        "tennis", "cricket", "rugby", "golf"),
    "Football" to listOf("football", "premier league", "arsenal", "liverpool", "manchester",
        "chelsea", "tottenham", "goal", "striker"),
    "Formula 1" to listOf("formula 1", "f1", "grand prix", "verstappen", "hamilton", "norris"),
    "Health" to listOf("health", "nhs", "doctor", "hospital", "cancer", "disease",
        "vaccine", "mental health"),
    "Science" to listOf("science", "research", "scientists", "study", "discovery", "physics"),
    "Climate" to listOf("climate", "emissions", "flood", "wildfire", "carbon", "heatwave"),
    "Culture" to listOf("culture", "art", "book", "theatre", "festival", "museum"),
    "Film & TV" to listOf("film", "movie", "tv ", "netflix", "bbc drama", "series", "actor"),
    "Music" to listOf("music", "album", "singer", "concert", "gig", "band"),
    "Gaming" to listOf("game", "gaming", "xbox", "playstation", "nintendo", "steam", "esports"),
    "Food & Drink" to listOf("food", "restaurant", "chef", "recipe", "coffee", "pub",
        "burger", "takeaway"),
    "Travel" to listOf("travel", "flight", "airport", "holiday", "train", "rail", "tourist"),
    "Crime" to listOf("police", "court", "jailed", "murder", "crime", "arrested", "prison"),
    "Weather" to listOf("weather", "storm", "rain", "snow", "met office", "forecast"),
    "Cars" to listOf("car ", "cars", "electric vehicle", " ev ", "driving", "motorway"),
    "Phones & Gadgets" to listOf("phone", "iphone", "android", "galaxy", "fold", "gadget",
        "smartwatch", "tablet"),
    "Space" to listOf("space", "nasa", "rocket", "moon", "mars", "astronaut", "satellite"),
    "Education" to listOf("school", "university", "students", "teachers", "education", "exams"),
    "Property" to listOf("house price", "property", "rent", "housing", "landlord", "homes")
)

fun detectTopics(title: String, description: String, category: String,
                 feedCategories: List<String>): List<String> {
    val hay = " " + (title + " " + description + " " + feedCategories.joinToString(" "))
        .lowercase().replace(Regex("<[^>]+>"), " ") + " "
    val found = mutableListOf<String>()
    // Source category itself is a topic signal (Tech/Sport/Business/UK/World).
    when (category) {
        "Tech" -> found += "Technology"
        "Sport" -> found += "Sport"
        "Business" -> found += "Business"
        "UK" -> found += "UK"
        "World" -> found += "World"
        // Entertainment sources carry their interest topic directly.
        else -> if (category in interestTopics) found += category
    }
    for ((topic, words) in topicKeywords) {
        if (topic !in found && words.any { hay.contains(it) }) found += topic
    }
    return found.take(5)
}

/** v14 outside-launcher learning: topics from a short text (a shared
 *  headline, or a notification TITLE — never a message body). */
fun topicsForText(text: String): List<String> =
    detectTopics(text, "", "", emptyList())

/** v14: interest topics implied by heavy use of an app (usage-stats
 *  affinity). Keyword rules on package + label, category as fallback.
 *  Deliberately conservative: messaging/social/browsers imply nothing. */
fun topicsForApp(pkg: String, label: String, category: String): List<String> {
    val p = pkg.lowercase(); val l = label.lowercase()
    fun has(vararg s: String) = s.any { p.contains(it) || l.contains(it) }
    val out = mutableListOf<String>()
    when {
        has("bbc.sport", "skysports", "sky sports", "espn", "fotmob", "onefootball",
            "livescore", "flashscore", "sofascore", "eurosport", "tntsports",
            "premierleague", "nba", "formula1", "f1 ") -> { out += "Sport"; out += "Football" }
        has("bbc.news", "skynews", "sky news", "guardian", "cnn", "reuters",
            "independent", "telegraph", "times", "news") -> { out += "UK"; out += "World" }
        has("revolut", "monzo", "starling", "trading212", "freetrade", "coinbase",
            "binance", "bank", "finance", "invest") -> out += "Money"
        has("spotify", "music", "soundcloud", "deezer", "tidal", "shazam") -> out += "Music"
        has("netflix", "disney", "primevideo", "prime video", "youtube", "twitch",
            "iplayer", "itvx", "channel4", "paramount") -> out += "Film & TV"
        has("deliveroo", "ubereats", "uber eats", "justeat", "just eat", "mcdonald",
            "kfc", "dominos", "greggs") -> out += "Food & Drink"
        has("trainline", "booking", "airbnb", "skyscanner", "ryanair", "easyjet",
            "nationalrail", "tfl", "citymapper") -> out += "Travel"
        has("github", "gitlab", "stackoverflow", "xda", "androidauthority",
            "theverge", "techradar", "wired") -> out += "Technology"
        has("weather", "metoffice", "met office", "accuweather") -> out += "Weather"
        has("autotrader", "auto trader", "parkers", "whatcar") -> out += "Cars"
        has("rightmove", "zoopla", "onthemarket") -> out += "Property"
        category == "Games" -> out += "Gaming"
        category == "Finance" -> out += "Money"
        category == "Health" -> out += "Health"
    }
    return out.distinct()
}

/** v58 (Barney): user-added RSS/Atom feeds. Stored only on
 *  device; fetched directly from the user's URL. */
data class CustomFeed(val id: String, val name: String,
                      val url: String, val kind: String,
                      val enabled: Boolean = true) {
    fun toSource(): NewsSource = NewsSource(
        id, name, "Top", url, country = "CUSTOM", kind = kind)
}
fun validateFeedUrl(raw: String): String? {
    val url = raw.trim()
    if (url.isBlank() || url.any { it.isWhitespace() }) return null
    val uri = try { java.net.URI(url) } catch (e: Exception) { null }
        ?: return null
    if (uri.scheme?.lowercase() !in setOf("https", "http"))
        return null
    if (uri.host.isNullOrBlank()) return null
    return url
}
fun encodeCustomFeeds(feeds: List<CustomFeed>): String =
    feeds.joinToString("\n") { f ->
        listOf(f.id, f.name, f.url, f.kind,
            if (f.enabled) "1" else "0").joinToString("\t") {
            java.net.URLEncoder.encode(it, "UTF-8") } }
fun decodeCustomFeeds(raw: String?): List<CustomFeed> =
    raw?.lines()?.mapNotNull { line ->
        val parts = line.split("\t").map {
            try { java.net.URLDecoder.decode(it, "UTF-8") }
            catch (e: Exception) { it } }
        if (parts.size < 4) null else CustomFeed(
            parts[0], parts[1], parts[2],
            if (parts[3] == "entertainment") "entertainment"
            else "news",
            parts.getOrNull(4) != "0")
    } ?: emptyList()

/** Fetch + parse a candidate feed for the add preview.
 *  Returns feed title to first headlines; throws on
 *  unreachable/non-feed URLs so Settings can show an error. */
fun fetchFeedPreview(url: String): Pair<String, List<String>> {
    val src = NewsSource("custom-preview", "Custom feed",
        "Top", url, country = "CUSTOM")
    val items = fetchSourceOnce(src, url)
    if (items.isEmpty())
        throw IllegalStateException("No stories in that feed")
    return (items.first().source to
        items.take(3).map { it.title })
}

private object FeedCache {
    var key: String = ""
    var items: List<NewsItem> = emptyList()
    var fetchedAt: Long = 0L
    // v124 battery: failed/empty fetch backoff.
    var failedAt: Long = 0L
    var failedKey: String = ""
    // v219 (L1): the disk half of this cache. The
    // memory half dies with the process; the snapshot
    // is restored once per process (restoredFromDisk)
    // and re-saved on every landed fetch, so a cold
    // start renders the last feed stale-then-refresh
    // under the same 30-minute TTL instead of a
    // spinner over nothing.
    var restoredFromDisk: Boolean = false
    fun restoreFromDisk(context: Context) {
        if (restoredFromDisk) return
        restoredFromDisk = true
        val snap = DerivedHomeStore.loadFeed(context)
            ?: return
        if (items.isEmpty()) {
            key = snap.key; items = snap.items
            fetchedAt = snap.fetchedAt
        }
    }
    fun persistToDisk(context: Context) {
        if (items.isEmpty()) return
        DerivedHomeStore.saveFeed(context,
            FeedSnapshot(key, fetchedAt, items))
    }
}

/** v219 (L6): the home-create witness's feed
 *  warmth — cold = nothing to render yet, warm =
 *  the feed has items (memory or restored disk). */
internal fun feedCacheWarm(context: Context): Boolean {
    FeedCache.restoreFromDisk(context)
    return FeedCache.items.isNotEmpty()
}

private fun parseDateMs(raw: String): Long {
    if (raw.isBlank()) return 0L
    val formats = listOf("EEE, dd MMM yyyy HH:mm:ss z", "EEE, dd MMM yyyy HH:mm:ss Z",
        "yyyy-MM-dd'T'HH:mm:ssZ", "yyyy-MM-dd'T'HH:mm:ss.SSSZ",
        "yyyy-MM-dd'T'HH:mm:ss'Z'", "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
    for (f in formats) {
        try {
            val d = SimpleDateFormat(f, Locale.US).apply {
                if (f.endsWith("'Z'")) timeZone = java.util.TimeZone.getTimeZone("UTC")
            }.parse(raw.trim())
            if (d != null) return d.time
        } catch (e: Exception) { /* try next */ }
    }
    return 0L
}

private fun relativeTime(ms: Long): String {
    if (ms <= 0L) return ""
    val mins = (System.currentTimeMillis() - ms) / 60_000
    return when {
        mins < 1 -> tr("now")
        mins < 60 -> "${mins}${tr("m ago")}"
        mins < 60 * 24 -> "${mins / 60}${tr("h ago")}"
        else -> "${mins / (60 * 24)}${tr("d ago")}"
    }
}

/** v29 Reddit fix (Barney: no Reddit in Discover without
 *  presets). www.reddit.com RSS now 403s many non-browser
 *  clients, and the generic UA made it worse — every Reddit
 *  source silently returned empty, leaving only YouTube.
 *  Reddit gets a descriptive app UA (their API rules) and a
 *  retry chain: www -> old.reddit.com -> www with limit. */
private fun fetchSource(source: NewsSource): List<NewsItem> {
    // v32.1 Reddit without setup, LAZY + guarded: RSS first,
    // then the public embed page. Callers fetch Reddit
    // sequentially (max 6 subs) after a 700ms delay, never on
    // the launch path; embed reads are capped at 768KB and
    // every failure returns empty. (v30's parallel multi-MB
    // launch fetch is explicitly not this.)
    val urls = if ("reddit.com" in source.url) listOf(
        source.url,
        source.url.replace("www.reddit.com", "old.reddit.com"),
        source.url + if ("?" in source.url) "&limit=25" else "?limit=25")
    else listOf(source.url)
    for (url in urls) {
        try {
            val items = fetchSourceOnce(source, url)
            if (items.isNotEmpty()) return items
        } catch (e: Throwable) { /* try next */ }
    }
    if ("reddit.com" in source.url) {
        return try { fetchRedditEmbed(source) }
        catch (e: Throwable) { emptyList() }
    }
    return emptyList()
}

/** Public embed fallback: embed.reddit.com/r/<sub> serves real
 *  posts without login while RSS 403/404s unauthenticated
 *  clients. Read capped, max 8 posts, fully guarded. */
private fun fetchRedditEmbed(source: NewsSource): List<NewsItem> {
    val sub = Regex("""/r/([A-Za-z0-9_]+)""")
        .find(source.url)?.groupValues?.getOrNull(1) ?: return emptyList()
    val conn = URL("https://embed.reddit.com/r/$sub")
        .openConnection() as HttpURLConnection
    conn.instanceFollowRedirects = true
    conn.connectTimeout = 10_000
    conn.readTimeout = 15_000
    conn.setRequestProperty("User-Agent",
        "android:com.walhsys.foldduo:0.32.1 (Boo(k) Launcher)")
    val html = conn.inputStream.use { input ->
        val buf = ByteArray(768 * 1024)
        var total = 0
        while (total < buf.size) {
            val n = input.read(buf, total, buf.size - total)
            if (n < 0) break
            total += n
        }
        String(buf, 0, total, Charsets.UTF_8)
    }
    val items = mutableListOf<NewsItem>()
    // Post anchors carry the title in aria-label / link text.
    val anchor = Regex(
        """<a[^>]+href="(https://www\.reddit\.com/r/[^"]+/comments/[^"]+)"[^>]*>(.*?)</a>""",
        RegexOption.DOT_MATCHES_ALL)
    for (m in anchor.findAll(html)) {
        if (items.size >= 8) break
        val link = m.groupValues[1].substringBefore('?')
        if (items.any { it.link == link }) continue
        val title = m.groupValues[2]
            .replace(Regex("<[^>]+>"), " ")
            .replace("&amp;", "&").replace("&#39;", "'")
            .replace("&quot;", "\"").replace(Regex("\\s+"), " ")
            .trim()
        if (title.length < 8) continue
        val now = System.currentTimeMillis()
        items += NewsItem(title, link, "r/$sub", source.id,
            source.category, relativeTime(now), now, null,
            detectTopics(title, "", source.category, emptyList()),
            kind = source.kind)
    }
    return items
}

private fun fetchSourceOnce(source: NewsSource,
                            url: String): List<NewsItem> {
    val conn = URL(url).openConnection() as HttpURLConnection
    conn.instanceFollowRedirects = true
    conn.connectTimeout = 10_000
    conn.readTimeout = 15_000
    conn.setRequestProperty("User-Agent",
        if ("reddit.com" in url)
            "android:com.walhsys.foldduo:0.32.0 (Boo(k) Launcher)"
        else "BooKLauncher/0.32.0 (Android)")
    conn.setRequestProperty("Accept-Language", "en-GB,en;q=0.9")
    conn.setRequestProperty("Accept", "application/rss+xml, application/atom+xml, text/xml, */*")
    conn.inputStream.use { input ->
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(input, null)
        val items = mutableListOf<NewsItem>()
        var inItem = false
        var title = ""; var link = ""; var itemSource = ""; var pubDate = ""
        var description = ""; var mediaUrl: String? = null
        var feedTitle = ""; var itemAuthor = ""
        val feedCats = mutableListOf<String>()
        var text = ""
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val name = parser.name?.substringAfter(':') ?: ""
                    when {
                        name == "item" || name == "entry" -> {
                            inItem = true; title = ""; link = ""; itemSource = ""
                            pubDate = ""; description = ""; mediaUrl = null; feedCats.clear()
                            itemAuthor = ""
                        }
                        inItem && name == "link" -> {
                            // Atom: <link href="..." rel="alternate"/>
                            val href = parser.getAttributeValue(null, "href")
                            val rel = parser.getAttributeValue(null, "rel")
                            if (!href.isNullOrBlank() && (rel == null || rel == "alternate"))
                                link = href
                        }
                        inItem && (name == "thumbnail" || name == "content" ||
                                name == "enclosure") -> {
                            val urlAttr = parser.getAttributeValue(null, "url")
                            val typeAttr = parser.getAttributeValue(null, "type") ?: ""
                            if (!urlAttr.isNullOrBlank() &&
                                (name != "enclosure" || typeAttr.startsWith("image")))
                                mediaUrl = urlAttr
                        }
                    }
                }
                XmlPullParser.TEXT -> text = parser.text ?: ""
                XmlPullParser.END_TAG -> {
                    val name = parser.name?.substringAfter(':') ?: ""
                    // Feed-level title (YouTube channel name) is parsed
                    // before the entries, so cards can show the real
                    // channel even for user-added channel IDs.
                    if (!inItem && name == "title" && feedTitle.isBlank())
                        feedTitle = text.trim()
                    if (inItem) when (name) {
                        "name" -> if (itemAuthor.isBlank())
                            itemAuthor = text.trim()
                        "title" -> if (title.isBlank()) title = text.trim()
                        "link" -> if (link.isBlank()) link = text.trim()
                        "source" -> itemSource = text.trim()
                        "pubDate", "date", "published", "updated" ->
                            if (pubDate.isBlank()) pubDate = text.trim()
                        "description", "summary" -> if (description.isBlank()) description = text
                        "category" -> if (text.isNotBlank()) feedCats += text.trim()
                        "item", "entry" -> {
                            inItem = false
                            val cleanTitle = title.replace(Regex("<[^>]+>"), "").trim()
                            if (cleanTitle.isNotBlank() && link.isNotBlank()) {
                                val noSuffix = if (itemSource.isNotBlank() &&
                                    cleanTitle.endsWith(" - $itemSource"))
                                    cleanTitle.removeSuffix(" - $itemSource") else cleanTitle
                                val img = mediaUrl ?: Regex("""<img[^>]+src="([^"]+)"""")
                                    .find(description)?.groupValues?.getOrNull(1)
                                val ms = parseDateMs(pubDate)
                                items += NewsItem(
                                    noSuffix, link,
                                    itemSource.ifBlank {
                                        when {
                                            source.id == "custom-preview" &&
                                                feedTitle.isNotBlank() ->
                                                feedTitle
                                            source.label == "YouTube" &&
                                                itemAuthor.isNotBlank() ->
                                                itemAuthor
                                            source.label == "YouTube" &&
                                                feedTitle.isNotBlank() ->
                                                feedTitle
                                            else -> source.label
                                                .removeSuffix(" (via Google News)")
                                        } },
                                    source.id, source.category,
                                    relativeTime(ms), ms, img,
                                    detectTopics(noSuffix, description, source.category, feedCats),
                                    kind = source.kind)
                            }
                        }
                    }
                }
            }
            event = parser.next()
        }
        return items.take(30)
    }
}

/** v14 perf: in-memory image cache + downsampling. News images used to
 *  re-download and decode at full size every time a card recomposed
 *  while scrolling — a major source of launcher sluggishness. */
object NewsImageCache {
    val cache = object : android.util.LruCache<String, androidx.compose.ui.graphics.ImageBitmap>(
        24 * 1024 * 1024) {
        override fun sizeOf(key: String,
            value: androidx.compose.ui.graphics.ImageBitmap): Int =
            value.width * value.height * 4
    }
}

@Composable
private fun NewsImage(url: String?) {
    if (url.isNullOrBlank()) return
    // v15: decode at the card's actual pixel width (bucketed), not a
    // fixed 720px — cover cards decode smaller, inner cards sharper,
    // and the cache key includes the bucket so sizes never thrash.
    var targetPx by remember(url) { mutableIntStateOf(0) }
    val bucket = when {
        targetPx <= 0 -> 720
        targetPx <= 480 -> 480
        targetPx <= 720 -> 720
        targetPx <= 1080 -> 1080
        else -> 1440
    }
    val cacheKey = "$url@$bucket"
    val bitmap by produceState<androidx.compose.ui.graphics.ImageBitmap?>(
        NewsImageCache.cache.get(cacheKey), cacheKey) {
        if (value == null) value = withContext(Dispatchers.IO) {
            try {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 8_000; conn.readTimeout = 8_000
                conn.setRequestProperty("User-Agent", "BooKLauncher/0.15 (Android)")
                // v32: capped read — a huge image URL must not OOM.
                val bytes = conn.inputStream.use { input ->
                    val buf = ByteArray(2 * 1024 * 1024); var total = 0
                    while (total < buf.size) {
                        val n = input.read(buf, total, buf.size - total)
                        if (n < 0) break; total += n }
                    buf.copyOf(total) }
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= bucket) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
                    ?.asImageBitmap()?.also { NewsImageCache.cache.put(cacheKey, it) }
            } catch (e: Throwable) { null }
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(bmp, contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(170.dp)
                .clip(RoundedCornerShape(16.dp))
                .onSizeChanged { targetPx = it.width })
        Spacer(Modifier.height(10.dp))
    }
}

/** Rank: recency decay + learned source/topic affinity + explicit
 *  interests (pinned/boosted/custom), minus nothing — hidden sources and
 *  blocked topics are filtered out before ranking.
 *  v192 (Step 2c): [intentTopics] adds the Intent Engine's
 *  learned topics (from app-use habits, normalised 0..1,
 *  strongest topic = 1.0) at +5.0 per matched topic — below
 *  explicit interests (+6/unit) and the user's own article
 *  affinity, above nothing when the map is empty: with no
 *  learned Intent profile the ordering is EXACTLY the
 *  pre-v192 ordering. */
fun rankNews(items: List<NewsItem>, prefs: Prefs,
             intentTopics: Map<String, Double> = emptyMap()):
        List<NewsItem> {
    val now = System.currentTimeMillis()
    return items.filter { item ->
        item.sourceId !in prefs.hiddenNewsSources &&
            item.topics.none { prefs.explicitInterests[it] ?: 0 < 0 }
    }.sortedByDescending { item ->
        val ageHours = if (item.publishedAt > 0)
            ((now - item.publishedAt) / 3_600_000.0).coerceAtLeast(0.0) else 24.0
        var score = 30.0 / (1.0 + ageHours / 6.0) // fresh stories first
        // Subreddits/channels the user added themselves rank higher
        // than interest-matched starter sources.
        if ("-user-" in item.sourceId) score += 8.0
        score += (prefs.sourceAffinity[item.sourceId] ?: 0) * 1.6
        for (topic in item.topics) {
            score += (prefs.topicAffinity[topic] ?: 0) * 2.2
            score += (prefs.explicitInterests[topic] ?: 0) * 6.0
            // v14 outside-launcher interests (opt-in): gentler than explicit.
            if (topic in prefs.outsideInterests &&
                (prefs.explicitInterests[topic] ?: 0) == 0) score += 4.0
            // v192: Intent Engine topic weight (0..1).
            score += (intentTopics[topic] ?: 0.0) * 5.0
        }
        // Custom free-text interests match headline words.
        val titleLow = item.title.lowercase()
        for ((interest, weight) in prefs.explicitInterests) {
            if (weight > 0 && interest !in interestTopics &&
                titleLow.contains(interest.lowercase())) score += weight * 6.0
        }
        for (interest in prefs.outsideInterests.keys) {
            if (interest !in interestTopics &&
                (prefs.explicitInterests[interest] ?: 0) == 0 &&
                titleLow.contains(interest.lowercase())) score += 4.0
        }
        score
    }
}

/** Dwell learning: remember what was opened and when; when the
 *  launcher resumes, a 10s–10min absence counts as reading/watching
 *  interest (and counts in the Combined mix). Shared by the News
 *  and Entertainment feeds. */
@Composable
fun DwellObserver(prefs: Prefs) {
    val context = LocalContext.current
    val activity = context as? androidx.activity.ComponentActivity
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) prefs.noteArticleReturn()
        }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }
}

/** One feed card, shared by News, Entertainment and Combined.
 *  Entertainment cards say where they came from (Reddit/YouTube). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FeedCard(item: NewsItem, prefs: Prefs, onLongClick: () -> Unit) {
    val context = LocalContext.current
    Surface(shape = RoundedCornerShape(20.dp),
        color = LocalDuoTheme.current.sheet,
        modifier = Modifier.fillMaxWidth()
            .frostedGlass(LocalDuoTheme.current, 20f)
            .combinedClickable(
            onClick = {
                prefs.noteArticleOpen(item)
                try {
                    val i = Intent(Intent.ACTION_VIEW, Uri.parse(item.link))
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(i)
                } catch (e: Exception) { }
            },
            onLongClick = onLongClick)
            .a11yButton(label = item.title,
                stateDescription = item.source,
                onClickLabel = tr("Open article"),
                onLongClickLabel = tr("Article options"),
                onLongClick = onLongClick) {
                prefs.noteArticleOpen(item)
                try {
                    val i = Intent(Intent.ACTION_VIEW,
                        Uri.parse(item.link))
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(i)
                } catch (e: Exception) { }
            }) {
        Column(Modifier.padding(14.dp)) {
            NewsImage(item.imageUrl)
            Text(item.title, color = LocalDuoTheme.current.onSheet,
                fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                maxLines = 3, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.a11yClear())
            val origin = when {
                item.sourceId.startsWith("reddit") -> "Reddit"
                item.sourceId.startsWith("yt-") -> "YouTube"
                else -> null
            }
            // v60: relative time from the raw timestamp at
            // render — item.published was baked at fetch
            // time in the then-current language.
            val meta = listOfNotNull(origin,
                item.source.replace("Reddit · ",
                    "Reddit · ").let {
                    if (it.startsWith("Reddit · "))
                        "Reddit · " + tr(it.removePrefix("Reddit · "))
                    else it },
                relativeTime(item.publishedAt)
                    .ifBlank { null })
                .filter { it.isNotBlank() }.joinToString(" · ")
            if (meta.isNotBlank()) Text(meta,
                color = LocalDuoTheme.current.onSheet.copy(alpha = .62f),
                fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            if (item.topics.isNotEmpty()) Text(
                item.topics.take(3).joinToString("  ·  ") { tr(it) },
                color = LocalDuoTheme.current.link.copy(alpha = .85f),
                fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp))
        }
    }
}

/** Long-press menu for a feed card: hide source, more/less topic. */
@Composable
fun FeedItemMenu(item: NewsItem, prefs: Prefs, onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss,
        containerColor = LocalDuoTheme.current.sheetSolid,
        titleContentColor = LocalDuoTheme.current.onSheet,
        textContentColor = LocalDuoTheme.current.onSheet,
        shape = RoundedCornerShape(28.dp),
        title = { Text(item.source, fontWeight = FontWeight.SemiBold) },
        text = {
            Column {
                Text(item.title, fontSize = 14.sp)
                Spacer(Modifier.height(14.dp))
                TextButton(onClick = {
                    prefs.hideNewsSource(item.sourceId); onDismiss()
                }) { Text(tr("Hide") + " " + item.source +
                        " " + tr("stories"),
                    color = LocalDuoTheme.current.onSheet) }
                item.topics.take(3).forEach { topic ->
                    TextButton(onClick = {
                        prefs.setExplicitInterest(topic, 3); onDismiss()
                    }) { Text(tr("More") + " " + tr(topic),
                        color = LocalDuoTheme.current.onSheet) }
                    TextButton(onClick = {
                        prefs.setExplicitInterest(topic, -1); onDismiss()
                    }) { Text(tr("Less") + " " + tr(topic) +
                            " " + tr("(block topic)"),
                        color = LocalDuoTheme.current.onSheet) }
                }
                Text(tr("Manage everything in settings → Discover interests. Personalisation is on-device only."),
                    fontSize = 12.sp,
                    color = LocalDuoTheme.current.onSheet.copy(alpha = .65f),
                    modifier = Modifier.padding(top = 8.dp))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Close"), color = LocalDuoTheme.current.onSheet) }
        })
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NativeNewsFeed(prefs: Prefs, refreshKey: Int, modifier: Modifier = Modifier,
                   compact: Boolean = false,
                   onPullRefresh: () -> Unit = {}) {
    val context = LocalContext.current
    // v219 (L1): a cold process seeds from the
    // persisted feed before the state below reads
    // FeedCache, so the first frame has the last
    // stories, not a spinner.
    FeedCache.restoreFromDisk(context)
    val selectedIds = prefs.selectedNewsSources.filter { id ->
        newsSourceById(id).country in prefs.selectedCountries
    }.toSet().ifEmpty {
        // No ticked source in the chosen countries yet: fall back to the
        // first chosen country's Google News edition.
        val code = prefs.selectedCountries.firstOrNull() ?: "INT"
        setOf(when (code) { "GB" -> "google"; "INT" -> "google-int"
            else -> "google-" + code.lowercase() })
    }
    val customNews = prefs.customFeeds.filter {
        it.enabled && it.kind == "news" }
    val cacheKey = selectedIds.sorted().joinToString(",") +
        "|" + customNews.joinToString(",") { it.id + it.url }
    var items by remember(cacheKey) {
        mutableStateOf(if (FeedCache.key == cacheKey) FeedCache.items else emptyList()) }
    var loading by remember(cacheKey) { mutableStateOf(items.isEmpty()) }
    // v26 pull-to-refresh indicator (separate from first-load).
    var refreshing by remember { mutableStateOf(false) }
    var error by remember(cacheKey) { mutableStateOf<String?>(null) }
    var menuItem by remember { mutableStateOf<NewsItem?>(null) }

    DwellObserver(prefs)

    LaunchedEffect(cacheKey, refreshKey,
            DiscoverVisibility.visible) {
        // v191 (audit H10): never fetch merely because
        // the pager composed this feed beside Home.
        // Wait until Discover is the settled page (or
        // an explicit pull-to-refresh, refreshKey > 0);
        // the effect restarts when visibility flips.
        if (refreshKey == 0 && !DiscoverVisibility.visible) {
            loading = items.isEmpty()
            return@LaunchedEffect
        }
        if (refreshKey > 0) refreshing = true
        val fresh = FeedCache.key == cacheKey &&
            System.currentTimeMillis() - FeedCache.fetchedAt < 30 * 60_000 // v61 battery: was 10 min; pull-to-refresh still forces
        // v124: don't refetch a failing feed on every
        // page revisit; pull-to-refresh still forces.
        if (refreshKey == 0 && FeedCache.failedKey == cacheKey &&
            System.currentTimeMillis() - FeedCache.failedAt < 5 * 60_000 &&
            items.isEmpty()) {
            loading = false; refreshing = false
            error = tr("No stories returned — check your connection or chosen sources in settings.")
            return@LaunchedEffect
        }
        if (refreshKey == 0 && fresh && FeedCache.items.isNotEmpty()) {
            items = FeedCache.items; loading = false; refreshing = false
            return@LaunchedEffect
        }
        loading = items.isEmpty()
        try {
            val sources = selectedIds.map { newsSourceById(it) } +
                customNews.map { it.toSource() }
            val fetched = coroutineScope {
                sources.map { src ->
                    async(Dispatchers.IO) {
                        try { fetchSource(src) } catch (e: Throwable) { emptyList() }
                    }
                }.awaitAll().flatten()
            }.distinctBy { it.link }
                .distinctBy { it.title.lowercase().take(80) }
            if (fetched.isNotEmpty()) {
                items = fetched; FeedCache.key = cacheKey; FeedCache.items = fetched
                FeedCache.fetchedAt = System.currentTimeMillis(); error = null
                FeedCache.persistToDisk(context)
            } else if (items.isEmpty()) {
                FeedCache.failedAt = System.currentTimeMillis()
                FeedCache.failedKey = cacheKey
                error =
                tr("No stories returned — check your connection or chosen sources in settings.")
            }
        } catch (e: Exception) {
            if (items.isEmpty()) error =
                tr("Couldn't load the feed") +
                    " (${e.javaClass.simpleName}). " +
                    tr("Tap refresh to retry.")
        }
        loading = false; refreshing = false
    }

    val listState = rememberLazyListState()
    // v29 (Barney): home/back scrolls Discover back to the top.
    LaunchedEffect(DiscoverReset.tick) {
        if (DiscoverReset.tick > 0)
            try { listState.animateScrollToItem(0) }
            catch (e: Exception) { }
    }
    // v36 (Barney): publish scrolled state (up-arrow + back
    // scrolls to top first) and honour the back-to-top tick.
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex > 0 ||
            listState.firstVisibleItemScrollOffset > 120 }
            .collect { DiscoverReset.scrolled = it }
    }
    LaunchedEffect(DiscoverReset.topTick) {
        if (DiscoverReset.topTick > 0)
            try { listState.animateScrollToItem(0) }
            catch (e: Exception) { }
    }
    // v192 (Step 2c): Intent Engine topic weights for this
    // ranking pass. Read from the IntentStore cache (refreshed
    // by every rankApps pass); empty = pre-v192 ordering.
    val intentTopics = remember(SuggestionRefresh.tick,
        refreshKey) { IntentStore.intentTopicWeights(context) }
    val ranked = remember(items, prefs.sourceAffinity, prefs.topicAffinity,
        prefs.explicitInterests, prefs.hiddenNewsSources,
        prefs.outsideInterests, intentTopics) {
        rankNews(items, prefs, intentTopics) }

    // v26 (Barney): pull down at the top of Discover refreshes
    // the feed — it does NOT open the shade (the home pull-down
    // gesture already excludes Discover/Library touches).
    PullToRefreshBox(isRefreshing = refreshing,
        onRefresh = onPullRefresh, modifier = modifier) {
    Box(Modifier.fillMaxSize()) {
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = LocalDuoTheme.current.homeText)
            }
            error != null && items.isEmpty() -> Box(Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center) {
                Text(error ?: "", color = LocalDuoTheme.current.homeDim, fontSize = 15.sp)
            }
            else -> LazyColumn(
                state = listState,
                // v29: fade out of bounds / covered, like the
                // Library — top once scrolled, bottom while
                // more sits below the dock/search edge.
                // v53: fade ramps with distance past each
                // edge (beginning unfaded until scrolled);
                // v40 long bottom fade before the dock.
                modifier = Modifier.fillMaxSize()
                    .verticalScrollEdgeFade(listState,
                        bottomFadeDp = 72f),
                contentPadding = PaddingValues(start = if (compact) 8.dp else 14.dp,
                    end = if (compact) 8.dp else 14.dp, top = 58.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Column {
                        Text(tr("For you"), color = LocalDuoTheme.current.homeText, fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold)
                        // v13: header kept clean — the on-device ranking
                        // explanation lives in Settings -> Discover & news.
                    }
                }
                items(ranked.take(80), key = { it.link }, contentType = { "news" }) { item ->
                    FeedCard(item, prefs) { menuItem = item }
                }
            }
        }
    }
    }

    menuItem?.let { item ->
        FeedItemMenu(item, prefs) { menuItem = null }
    }
}

/**
 * v25 Entertainment (Barney): the v23/v24 "Social Discovery" with
 * Meta/X/TikTok removed entirely — no open-app cards, no fake
 * login. What remains is Reddit + YouTube, renamed Entertainment
 * because that is all it is.
 *
 * So it is never blank, both are matched to the SAME interests as
 * the news feed (explicit interests, outside-launcher interests,
 * then sensible defaults): subreddits per interest topic, Reddit
 * search feeds for custom free-text interests, and starter
 * YouTube channels per topic. Anything the user adds themselves
 * (subreddits / channel IDs in Settings) comes first and ranks
 * higher. Public RSS/Atom only; no account is ever asked for.
 *
 * Combined mode mixes news + entertainment randomised, news
 * first and news-heavy to start (~35% entertainment), and the
 * mix ratio then shifts with habit: opens count 1, time actually
 * spent (dwell) counts another 1, per card type, on-device.
 */

/** Interest topics driving the Entertainment sources, strongest
 *  first: explicit choices, then outside-launcher interests, then
 *  learned topic affinity, then defaults so it is never blank. */
fun entertainmentTopics(prefs: Prefs): List<String> {
    val out = mutableListOf<String>()
    fun add(t: String) { if (t in interestTopics && t !in out &&
        (prefs.explicitInterests[t] ?: 0) >= 0) out += t }
    prefs.explicitInterests.entries.filter { it.value > 0 }
        .sortedByDescending { it.value }.forEach { add(it.key) }
    prefs.outsideInterests.keys.forEach { add(it) }
    prefs.topicAffinity.entries.sortedByDescending { it.value }
        .forEach { add(it.key) }
    listOf("Technology", "Film & TV", "Gaming", "Sport",
        "Food & Drink", "Phones & Gadgets", "Music", "Travel")
        .forEach { add(it) }
    return out
}

/** Custom free-text interests (not in the topic list) — these get
 *  Reddit search feeds, so even "Poole" or a football club works. */
fun entertainmentCustomInterests(prefs: Prefs): List<String> =
    (prefs.explicitInterests.entries.filter { it.value > 0 }
        .map { it.key } + prefs.outsideInterests.keys)
        .filter { it !in interestTopics &&
            (prefs.explicitInterests[it] ?: 0) >= 0 }.distinct().take(4)

private val redditTopicSubs: Map<String, List<String>> = mapOf(
    "Politics" to listOf("ukpolitics", "politics"),
    "UK" to listOf("unitedkingdom", "CasualUK"),
    "World" to listOf("worldnews"),
    "Business" to listOf("business"),
    "Money" to listOf("UKPersonalFinance", "personalfinance"),
    "Technology" to listOf("technology", "android"),
    "AI" to listOf("artificial", "ChatGPT"),
    "Sport" to listOf("sports"),
    "Football" to listOf("soccer", "PremierLeague"),
    "Formula 1" to listOf("formula1"),
    "Health" to listOf("health"),
    "Science" to listOf("science"),
    "Climate" to listOf("environment", "climate"),
    "Culture" to listOf("books", "art"),
    "Film & TV" to listOf("movies", "television"),
    "Music" to listOf("Music"),
    "Gaming" to listOf("gaming", "Games"),
    "Food & Drink" to listOf("food", "cooking"),
    "Travel" to listOf("travel"),
    "Crime" to listOf("TrueCrimeDiscussion"),
    "Weather" to listOf("weather"),
    "Cars" to listOf("cars", "electricvehicles"),
    "Phones & Gadgets" to listOf("gadgets", "GalaxyFold"),
    "Space" to listOf("space", "nasa"),
    "Education" to listOf("education"),
    "Property" to listOf("HousingUK"))

/** Starter YouTube channels per interest topic (public channel
 *  feeds). IDs verified Dec 2026 where noted in the v25 README
 *  entry; the card always shows the channel name from the feed
 *  itself, so a stale ID can never mislabel a card. */
private val youtubeTopicChannels: Map<String, List<Pair<String, String>>> =
    mapOf(
        "Technology" to listOf(
            "Marques Brownlee" to "UCBJycsmduvYEL83R_U4JriQ",
            "The Verge" to "UCddiUEpeqJcYeBxX1IVBKvQ"),
        "Phones & Gadgets" to listOf(
            "Marques Brownlee" to "UCBJycsmduvYEL83R_U4JriQ"),
        "AI" to listOf("TED" to "UCAuUUnT6oDeKwE6v1NGQxug"),
        "Science" to listOf(
            "Veritasium" to "UCHnyfMqiRRG1u-2MsSQLbXA",
            "Kurzgesagt" to "UCsXVk37bltHxD1rDPwtNM8Q"),
        "Space" to listOf(
            "Kurzgesagt" to "UCsXVk37bltHxD1rDPwtNM8Q"),
        "Education" to listOf(
            "TED" to "UCAuUUnT6oDeKwE6v1NGQxug",
            "3Blue1Brown" to "UCYO_jab_esuFRV4b17AJtAw"),
        "Formula 1" to listOf(
            "FORMULA 1" to "UCB_qr75-ydFVKSF9Dmo6izg"),
        "UK" to listOf(
            "BBC News" to "UC16niRr50-MSBwiCU6YDb3RA",
            "Sky News" to "UCoMdktPbSTixAyNGwb-UYkQ"),
        "World" to listOf(
            "BBC News" to "UC16niRr50-MSBwiCU6YDb3RA"),
        "Politics" to listOf(
            "Sky News" to "UCoMdktPbSTixAyNGwb-UYkQ"),
        "Film & TV" to listOf(
            "Netflix" to "UCWOA1ZGywLbqmigxE4Qlvuw"))

private fun youtubeSource(id: String, label: String, topic: String,
                          channelId: String) = NewsSource(
    id, label, topic,
    "https://www.youtube.com/feeds/videos.xml?channel_id=$channelId",
    kind = "entertainment")

fun entertainmentSources(prefs: Prefs): List<NewsSource> {
    val out = mutableListOf<NewsSource>()
    // v58: user's own Entertainment feeds first.
    prefs.customFeeds.filter {
        it.enabled && it.kind == "entertainment"
    }.forEach { out += it.toSource() }
    val seenUrls = mutableSetOf<String>()
    fun add(src: NewsSource) {
        if (seenUrls.add(src.url)) out += src
    }
    val topics = entertainmentTopics(prefs)
    if (prefs.entertainmentRedditOn) {
        // The user's own subreddits first.
        prefs.entertainmentRedditSubs.split(',', ' ', ';')
            .map { it.trim() }.filter { it.isNotBlank() }
            .forEach { raw ->
                val sub = raw.removePrefix("r/").removePrefix("/r/")
                    .removePrefix("@").trim('/')
                if (sub.isNotBlank()) add(NewsSource(
                    "reddit-user-$sub", "r/$sub", "",
                    "https://www.reddit.com/r/$sub/.rss",
                    kind = "entertainment"))
            }
        // Custom interests become Reddit search feeds.
        entertainmentCustomInterests(prefs).forEach { interest ->
            val q = java.net.URLEncoder.encode(interest, "UTF-8")
            add(NewsSource("reddit-search-$interest",
                "Reddit · $interest", "",
                "https://www.reddit.com/search.rss?q=$q" +
                    "&sort=hot&t=week",
                kind = "entertainment"))
        }
        // Interest-matched subreddits: first choice per topic,
        // then second choices, capped so fetching stays fast.
        var interestCount = 0
        for (round in 0..1) {
            for (topic in topics) {
                if (interestCount >= 8) break
                val sub = redditTopicSubs[topic]?.getOrNull(round)
                    ?: continue
                val before = out.size
                add(NewsSource("reddit-$sub", "r/$sub", topic,
                    "https://www.reddit.com/r/$sub/.rss",
                    kind = "entertainment"))
                if (out.size > before) interestCount++
            }
        }
        if (out.none { it.id.startsWith("reddit") }) add(NewsSource(
            "reddit-popular", "r/popular", "",
            "https://www.reddit.com/r/popular/.rss",
            kind = "entertainment"))
    }
    if (prefs.entertainmentYoutubeOn) {
        val ytBefore = out.size
        prefs.entertainmentYoutubeChannels.split(',', ';')
            .map { it.trim() }.filter { it.isNotBlank() }
            .forEach { raw ->
                val entry = raw.trim()
                val url = when {
                    entry.startsWith("http") -> entry
                    entry.startsWith("UC") && entry.length > 10 ->
                        "https://www.youtube.com/feeds/videos.xml" +
                            "?channel_id=$entry"
                    entry.startsWith("PL") && entry.length > 10 ->
                        "https://www.youtube.com/feeds/videos.xml" +
                            "?playlist_id=$entry"
                    else -> null // @handles need YouTube's API
                }
                if (url != null) add(NewsSource(
                    "yt-user-$entry", "YouTube", "", url,
                    kind = "entertainment"))
            }
        var interestCount = 0
        for (round in 0..1) {
            for (topic in topics) {
                if (interestCount >= 6) break
                val (label, channelId) =
                    youtubeTopicChannels[topic]?.getOrNull(round)
                        ?: continue
                val before = out.size
                add(youtubeSource("yt-$channelId", label, topic,
                    channelId))
                if (out.size > before) interestCount++
            }
        }
        // Never blank: starter channels if nothing matched.
        if (out.size == ytBefore) {
            add(youtubeSource("yt-UCAuUUnT6oDeKwE6v1NGQxug", "TED",
                "Education", "UCAuUUnT6oDeKwE6v1NGQxug"))
            add(youtubeSource("yt-UCBJycsmduvYEL83R_U4JriQ",
                "Marques Brownlee", "Technology",
                "UCBJycsmduvYEL83R_U4JriQ"))
        }
    }
    return out
}

/** Combined mix: randomised positions, news first (position 0 is
 *  always news when there is any), entertainment share from the
 *  habit-learned ratio. Seeded so a recomposition does not
 *  reshuffle; tapping refresh (new seed) re-randomises. */
fun mixCombined(news: List<NewsItem>, entertainment: List<NewsItem>,
                entertainmentShare: Float, seed: Int): List<NewsItem> {
    if (news.isEmpty()) return entertainment.take(80)
    if (entertainment.isEmpty()) return news.take(80)
    val total = minOf(80, news.size + entertainment.size)
    var entTarget = (total * entertainmentShare).toInt()
        .coerceIn(0, entertainment.size)
    var newsTarget = (total - entTarget).coerceAtMost(news.size)
    entTarget = (total - newsTarget).coerceAtMost(entertainment.size)
    val positions = (1 until total).shuffled(
        kotlin.random.Random(seed)).take(entTarget).toSet()
    val out = mutableListOf<NewsItem>()
    var n = 0; var e = 0
    for (i in 0 until total) {
        if (i in positions && e < entTarget) out += entertainment[e++]
        else if (n < newsTarget) out += news[n++]
        else if (e < entTarget) out += entertainment[e++]
    }
    return out
}

/** v29: Reddit and YouTube interleave 1:1 in Entertainment
 *  (ranked within each), so neither can bury the other —
 *  YouTube's fresh uploads used to fill the visible feed and
 *  Reddit looked absent even when it loaded. */
fun interleaveEntertainment(items: List<NewsItem>): List<NewsItem> {
    val reddit = items.filter { it.sourceId.startsWith("reddit") }
    val other = items.filter { !it.sourceId.startsWith("reddit") }
    if (reddit.isEmpty() || other.isEmpty()) return items
    val out = mutableListOf<NewsItem>()
    var r = 0; var o = 0
    while (r < reddit.size || o < other.size) {
        if (r < reddit.size) out += reddit[r++]
        if (o < other.size) out += other[o++]
    }
    return out
}

private object EntertainmentCache {
    var key: String = ""
    var news: List<NewsItem> = emptyList()
    var entertainment: List<NewsItem> = emptyList()
    var fetchedAt: Long = 0L
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntertainmentFeed(prefs: Prefs, refreshKey: Int,
                      modifier: Modifier = Modifier,
                      compact: Boolean = false,
                      combined: Boolean = false,
                      onPullRefresh: () -> Unit = {}) {
    val context = LocalContext.current
    val entSources = remember(prefs.entertainmentRedditOn,
        prefs.entertainmentYoutubeOn, prefs.entertainmentRedditSubs,
        prefs.entertainmentYoutubeChannels, prefs.explicitInterests,
        prefs.outsideInterests, prefs.topicAffinity,
        prefs.customFeeds) {
        entertainmentSources(prefs) }
    val newsIds = if (combined) prefs.selectedNewsSources.filter { id ->
        newsSourceById(id).country in prefs.selectedCountries }.toSet()
        .ifEmpty { setOf("google") } else emptySet()
    val customNews = if (combined) prefs.customFeeds.filter {
        it.enabled && it.kind == "news" } else emptyList()
    val cacheKey = (entSources.map { it.id } + newsIds.sorted() +
        customNews.map { it.id })
        .joinToString(",") + if (combined) "|combined" else "|ent"
    var newsItems by remember(cacheKey) { mutableStateOf(
        if (EntertainmentCache.key == cacheKey)
            EntertainmentCache.news else emptyList()) }
    var entItems by remember(cacheKey) { mutableStateOf(
        if (EntertainmentCache.key == cacheKey)
            EntertainmentCache.entertainment else emptyList()) }
    var loading by remember(cacheKey) {
        mutableStateOf(newsItems.isEmpty() && entItems.isEmpty()) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember(cacheKey) { mutableStateOf<String?>(null) }
    var menuItem by remember { mutableStateOf<NewsItem?>(null) }
    DwellObserver(prefs)

    LaunchedEffect(cacheKey, refreshKey,
            DiscoverVisibility.visible) {
        // v191 (audit H10): never fetch merely because
        // the pager composed this feed beside Home.
        // Wait until Discover is the settled page (or
        // an explicit pull-to-refresh); the effect
        // restarts when visibility flips. (Supersedes
        // the v31 700ms delay, which only guessed at
        // settledness.)
        if (refreshKey == 0 && !DiscoverVisibility.visible) {
            loading = newsItems.isEmpty() && entItems.isEmpty()
            return@LaunchedEffect
        }
        if (refreshKey > 0) refreshing = true
        val fresh = EntertainmentCache.key == cacheKey &&
            System.currentTimeMillis() - EntertainmentCache.fetchedAt <
                30 * 60_000 // v61 battery
        if (refreshKey == 0 && fresh &&
            (entItems.isNotEmpty() || newsItems.isNotEmpty())) {
            loading = false; refreshing = false; return@LaunchedEffect
        }
        loading = newsItems.isEmpty() && entItems.isEmpty()
        try {
            suspend fun fetchAll(sources: List<NewsSource>): List<NewsItem> {
                // v31: Reddit sequential + capped (max 6 subs,
                // embed reads capped in fetchRedditEmbed) —
                // never the v30 parallel multi-MB launch load.
                // Everything else stays parallel.
                val reddit = sources.filter {
                    it.id.startsWith("reddit") }.take(6)
                val rest = sources.filter {
                    !it.id.startsWith("reddit") }
                val restItems = coroutineScope {
                    rest.map { src ->
                        async(Dispatchers.IO) {
                            try { fetchSource(src) }
                            catch (e: Throwable) { emptyList() }
                        }
                    }.awaitAll().flatten()
                }
                val redditItems = mutableListOf<NewsItem>()
                for (src in reddit) {
                    redditItems += try {
                        withContext(Dispatchers.IO) { fetchSource(src) }
                    } catch (e: Throwable) { emptyList() }
                }
                return (redditItems + restItems)
                    .distinctBy { it.link }
                    .distinctBy { it.title.lowercase().take(80) }
            }
            val fetchedEnt = fetchAll(entSources)
            val fetchedNews = if (combined)
                fetchAll(newsIds.map { newsSourceById(it) } +
                    customNews.map { it.toSource() })
                else emptyList()
            if (fetchedEnt.isNotEmpty() || fetchedNews.isNotEmpty()) {
                if (fetchedEnt.isNotEmpty()) entItems = fetchedEnt
                if (fetchedNews.isNotEmpty()) newsItems = fetchedNews
                EntertainmentCache.key = cacheKey
                EntertainmentCache.entertainment = entItems
                EntertainmentCache.news = newsItems
                EntertainmentCache.fetchedAt = System.currentTimeMillis()
                error = null
            } else if (entItems.isEmpty() && newsItems.isEmpty() &&
                entSources.isNotEmpty()) error =
                tr("Nothing returned — check your connection, or your subreddits/channels in Settings → Discover → Left page.")
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Throwable) {
            if (entItems.isEmpty() && newsItems.isEmpty()) error =
                tr("Couldn't load the feed") +
                    " (${e.javaClass.simpleName}). " +
                    tr("Tap refresh to retry.")
        }
        loading = false; refreshing = false
    }

    // v192 (Step 2c): same Intent topic weights as the News
    // feed — one learned profile ranks both.
    val intentTopics = remember(SuggestionRefresh.tick,
        refreshKey) { IntentStore.intentTopicWeights(context) }
    val rankedEnt = remember(entItems, prefs.sourceAffinity,
        prefs.topicAffinity, prefs.explicitInterests,
        prefs.hiddenNewsSources, prefs.outsideInterests,
        intentTopics) {
        interleaveEntertainment(rankNews(entItems, prefs, intentTopics)) }
    val rankedNews = remember(newsItems, prefs.sourceAffinity,
        prefs.topicAffinity, prefs.explicitInterests,
        prefs.hiddenNewsSources, prefs.outsideInterests,
        intentTopics) {
        rankNews(newsItems, prefs, intentTopics) }
    // Quantised share: small habit changes do not reshuffle the
    // feed under the user's finger; refresh re-randomises.
    val shareBucket = (prefs.entertainmentShare() * 20).toInt()
    val display = remember(rankedNews, rankedEnt, shareBucket,
        refreshKey, combined) {
        if (combined) mixCombined(rankedNews, rankedEnt,
            shareBucket / 20f,
            refreshKey * 1_000_003 +
                (System.currentTimeMillis() / 86_400_000).toInt())
        else rankedEnt.take(80)
    }
    val bothOff = !prefs.entertainmentRedditOn &&
        !prefs.entertainmentYoutubeOn

    val listState = rememberLazyListState()
    LaunchedEffect(DiscoverReset.tick) {
        if (DiscoverReset.tick > 0)
            try { listState.animateScrollToItem(0) }
            catch (e: Exception) { }
    }
    // v36: see NativeNewsFeed — scrolled state + top tick.
    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex > 0 ||
            listState.firstVisibleItemScrollOffset > 120 }
            .collect { DiscoverReset.scrolled = it }
    }
    LaunchedEffect(DiscoverReset.topTick) {
        if (DiscoverReset.topTick > 0)
            try { listState.animateScrollToItem(0) }
            catch (e: Exception) { }
    }
    PullToRefreshBox(isRefreshing = refreshing,
        onRefresh = onPullRefresh, modifier = modifier) {
    LazyColumn(state = listState,
        modifier = Modifier.fillMaxSize()
            .verticalScrollEdgeFade(listState,
                bottomFadeDp = 72f),
        contentPadding = PaddingValues(
            start = if (compact) 8.dp else 14.dp,
            end = if (compact) 8.dp else 14.dp,
            top = 58.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column {
                Text(if (combined) tr("News + Entertainment")
                    else tr("Entertainment"),
                    color = LocalDuoTheme.current.homeText,
                    fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        if (loading && display.isEmpty()) item {
            Box(Modifier.fillMaxWidth().padding(24.dp),
                contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    color = LocalDuoTheme.current.homeText)
            }
        }
        if (bothOff && !combined && display.isEmpty()) item {
            Text(tr("Reddit and YouTube are both off — turn one on in Settings → Discover → Left page."),
                color = LocalDuoTheme.current.homeDim, fontSize = 14.sp)
        }
        error?.let { msg -> if (display.isEmpty()) item {
            Text(msg, color = LocalDuoTheme.current.homeDim,
                fontSize = 14.sp)
        } }
        items(display, key = { it.kind + it.link },
            contentType = { "feed" }) { item ->
            FeedCard(item, prefs) { menuItem = item }
        }
    }
    }
    menuItem?.let { item ->
        FeedItemMenu(item, prefs) { menuItem = null }
    }
}

/** v29 maximise on-device learning (Barney). Every source is
 *  opt-in, privacy-labelled, stored only as a topic + source
 *  label in outsideInterests, removable in Settings, and never
 *  leaves the phone. No screen reading, no message bodies, no
 *  browser history — Android's sandbox forbids those and Boo(k)
 *  would not use accessibility for it anyway. */
fun learnFromSearchQuery(prefs: Prefs, query: String) {
    if (!prefs.learningConsented || !prefs.learnFromSearch) return
    val q = query.trim()
    if (q.length < 3) return
    // Only matched topics are kept, never the query itself.
    topicsForText(q).forEach {
        prefs.addOutsideInterest(it, "Boo(k) search") }
}

fun learnFromInstalledApps(prefs: Prefs, apps: List<AppEntry>) {
    if (!prefs.learningConsented || !prefs.learnFromInstalled) return
    // What the user chose to install suggests topics; count
    // distinct apps per topic so one odd app cannot dominate.
    val counts = mutableMapOf<String, Int>()
    for (app in apps) for (t in topicsForApp(
        app.packageName, app.label, app.category))
        counts[t] = (counts[t] ?: 0) + 1
    counts.entries.filter { it.value >= 2 }
        .sortedByDescending { it.value }.take(6)
        .forEach { prefs.addOutsideInterest(
            it.key, "Installed apps") }
}

fun learnFromCalendarTitles(context: android.content.Context,
                            prefs: Prefs) {
    if (!prefs.learningConsented || !prefs.learnFromCalendar) return
    if (context.checkSelfPermission(
            android.Manifest.permission.READ_CALENDAR) !=
        android.content.pm.PackageManager.PERMISSION_GRANTED) return
    try {
        val now = System.currentTimeMillis()
        val uri = android.provider.CalendarContract.Instances
            .CONTENT_URI.buildUpon()
            .appendPath(now.toString())
            .appendPath((now + 30L * 24 * 3600_000).toString())
            .build()
        val titles = mutableListOf<String>()
        context.contentResolver.query(uri, arrayOf(
            android.provider.CalendarContract.Instances.TITLE),
            null, null, null)?.use { c ->
            while (c.moveToNext() && titles.size < 60)
                c.getString(0)?.let { titles += it }
        }
        // Topic keywords only; titles themselves are not stored.
        titles.flatMap { topicsForText(it) }
            .groupingBy { it }.eachCount().entries
            .sortedByDescending { it.value }.take(6)
            .forEach { prefs.addOutsideInterest(
                it.key, "Calendar titles") }
    } catch (e: Exception) { }
}

fun learnFromCoarseLocation(context: android.content.Context,
                            prefs: Prefs) {
    if (!prefs.learningConsented || !prefs.learnFromLocation) return
    if (context.checkSelfPermission(
            android.Manifest.permission.ACCESS_COARSE_LOCATION) !=
        android.content.pm.PackageManager.PERMISSION_GRANTED) return
    try {
        val lm = context.getSystemService(
            android.content.Context.LOCATION_SERVICE)
            as android.location.LocationManager
        val loc = listOf(
            android.location.LocationManager.NETWORK_PROVIDER,
            android.location.LocationManager.PASSIVE_PROVIDER)
            .firstNotNullOfOrNull { provider ->
                try { lm.getLastKnownLocation(provider) }
                catch (e: Exception) { null } } ?: return
        // Only the town/area NAME is kept as a local topic;
        // coordinates are used once here and never stored.
        @Suppress("DEPRECATION")
        val place = android.location.Geocoder(
            context, java.util.Locale.getDefault())
            .getFromLocation(loc.latitude, loc.longitude, 1)
            ?.firstOrNull()
            ?.let { it.locality ?: it.subAdminArea ?: it.adminArea }
        if (!place.isNullOrBlank())
            prefs.addOutsideInterest(place, "Coarse location")
    } catch (e: Exception) { }
}

/** v58 (Barney): searchable country picker — flags + names,
 *  multi-select, selected first, obvious check state. */
@Composable
fun CountryPicker(prefs: Prefs) {
    val theme = LocalDuoTheme.current
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    fun localCountry(code: String, fallback: String): String =
        if (code.length == 2)
            java.util.Locale.Builder().setRegion(code).build()
                .getDisplayCountry(I18nState.locale())
                .ifBlank { fallback }
        else tr(fallback)
    val shown = newsCountries.filter {
        q.isEmpty() || it.second.lowercase().contains(q) ||
            localCountry(it.first, it.second).lowercase()
                .contains(q) ||
            it.first.lowercase().contains(q)
    }.sortedByDescending { it.first in prefs.selectedCountries }
    Column(Modifier.fillMaxWidth()) {
        androidx.compose.material3.OutlinedTextField(
            value = query, onValueChange = { query = it },
            placeholder = { Text(tr("Search countries"),
                color = theme.onSheet.copy(alpha = .55f)) },
            leadingIcon = { DuoGlyph("search",
                theme.onSheet.copy(alpha = .7f), 19.dp) },
            shape = RoundedCornerShape(50), singleLine = true,
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Column(Modifier.fillMaxWidth().height(300.dp)
            .verticalScrollWithEdgeFade()) {
            shown.forEach { (code, label) ->
                val sel = code in prefs.selectedCountries
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (sel)
                            theme.accent.copy(alpha = .16f)
                            else androidx.compose.ui.graphics
                                .Color.Transparent)
                        .clickable { prefs.toggleCountry(code) }
                        .padding(horizontal = 12.dp,
                            vertical = 9.dp)
                        .a11yMergedButton(
                            localCountry(code, label),
                            selected = sel) {
                            prefs.toggleCountry(code) }) {
                    Text(countryFlag(code), fontSize = 20.sp)
                    Spacer(Modifier.width(12.dp))
                    Text(localCountry(code, label),
                        color = theme.onSheet,
                        fontSize = 15.sp,
                        fontWeight = if (sel) FontWeight.SemiBold
                            else FontWeight.Normal,
                        modifier = Modifier.weight(1f))
                    if (sel) DuoGlyph("check", theme.accent, 20.dp)
                }
            }
        }
    }
}

/** v58 (Barney): custom RSS/Atom feeds — add by URL with
 *  preview before adding, name it, News or Entertainment,
 *  enable/disable, reorder, remove. Bad feeds show an error
 *  here and never break Discover. */
@Composable
fun CustomFeedsSettings(prefs: Prefs) {
    val theme = LocalDuoTheme.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("news") }
    var preview by remember {
        mutableStateOf<Pair<String, List<String>>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Text(tr("Custom feeds"), color = theme.onSheet,
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        prefs.customFeeds.forEach { feed ->
            Surface(shape = RoundedCornerShape(18.dp),
                color = theme.chipBg,
                modifier = Modifier.fillMaxWidth()
                    .padding(vertical = 4.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment =
                        Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(feed.name, color = theme.onSheet,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                            Text(feed.url,
                                color = theme.onSheet
                                    .copy(alpha = .6f),
                                fontSize = 11.sp, maxLines = 1,
                                overflow = TextOverflow.Ellipsis)
                        }
                        // v229 (drawing spec §9.4):
                        // family switch visual (was the
                        // last stock Material switch).
                        Box(Modifier.toggleable(
                            value = feed.enabled,
                            role = androidx.compose.ui.semantics.Role.Switch) {
                                prefs.updateCustomFeed(
                                    feed.copy(enabled = it)) }) {
                            DuoSwitchVisual(feed.enabled) }
                    }
                    Row(verticalAlignment =
                        Alignment.CenterVertically,
                        horizontalArrangement =
                            Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .horizontalScrollWithEdgeFade()) {
                        DuoChip(tr("News"),
                            feed.kind == "news") {
                            prefs.updateCustomFeed(
                                feed.copy(kind = "news")) }
                        DuoChip(tr("Entertainment"),
                            feed.kind == "entertainment") {
                            prefs.updateCustomFeed(feed.copy(
                                kind = "entertainment")) }
                        TextButton(onClick = {
                            prefs.moveCustomFeed(feed.id, -1) }) {
                            Text("↑", color = theme.onSheet) }
                        TextButton(onClick = {
                            prefs.moveCustomFeed(feed.id, 1) }) {
                            Text("↓", color = theme.onSheet) }
                        TextButton(onClick = {
                            prefs.removeCustomFeed(feed.id) }) {
                            Text(tr("Remove"),
                                color = androidx.compose.ui
                                    .graphics.Color(0xFFFF9D97)) }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        androidx.compose.material3.OutlinedTextField(
            value = url, onValueChange = {
                url = it; preview = null; error = null },
            label = { Text(tr("Feed URL")) },
            placeholder = { Text(tr("https://example.com/feed.xml")) },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        Row(Modifier.padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Button(
                onClick = {
                    val valid = validateFeedUrl(url)
                    if (valid == null) {
                        error = tr("Enter a valid http(s) feed URL.")
                    } else {
                        loading = true; error = null
                        scope.launch {
                            try {
                                val result = withContext(
                                    Dispatchers.IO) {
                                    fetchFeedPreview(valid) }
                                preview = result
                                if (name.isBlank())
                                    name = result.first
                            } catch (e: Throwable) {
                                error = tr("Couldn't load that feed") +
                                    " (${e.javaClass.simpleName}). " +
                                    tr("Check the URL and try again.")
                            }
                            loading = false
                        }
                    }
                }, shape = RoundedCornerShape(50)) {
                Text(if (loading) "…" else tr("Preview")) }
            if (preview != null)
                androidx.compose.material3.Button(onClick = {
                    val valid = validateFeedUrl(url)
                    if (valid != null) {
                        prefs.addCustomFeed(name, valid, kind)
                        url = ""; name = ""; preview = null
                        error = null
                    }
                }, shape = RoundedCornerShape(50)) {
                    Text(tr("Add feed")) }
        }
        error?.let { Text(it,
            color = androidx.compose.ui.graphics.Color(0xFFFF9D97),
            fontSize = 13.sp) }
        preview?.let { (title, headlines) ->
            Surface(shape = RoundedCornerShape(18.dp),
                color = theme.chipBg,
                modifier = Modifier.fillMaxWidth()
                    .padding(vertical = 6.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text(title, color = theme.onSheet,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold)
                    headlines.forEach { h ->
                        Text("• $h",
                            color = theme.onSheet.copy(alpha = .8f),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
            androidx.compose.material3.OutlinedTextField(
                value = name, onValueChange = { name = it },
                label = { Text(tr("Name")) }, singleLine = true,
                modifier = Modifier.fillMaxWidth())
            SegmentedChoice(null,
                listOf("news" to "News",
                    "entertainment" to "Entertainment"),
                kind) { kind = it }
        }
    }
}
