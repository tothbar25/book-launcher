package com.walhsys.foldduo

import android.content.Context

/** v146 (Barney): describe-it search — "the user can
 *  describe what he/she looking for if they don't
 *  know exactly", like Google/Samsung human-language
 *  search. Fully on-device: a concept table maps
 *  everyday words and use-case phrases ("edit my
 *  photos", "message someone", "wake me up") to the
 *  labels, categories and package words of apps,
 *  settings shortcuts and categories, with typo
 *  tolerance. Every match can explain itself.
 *  Learning stores only concept-id -> chosen package
 *  counts (never the raw query), capped, and only
 *  with the same consent as other search learning.
 *  Cross-reference: the browser gets the same
 *  describe-it treatment in its own brick (named
 *  in the changelog); this table is the shared
 *  concept source to port. */

data class DescribeConcept(
    val id: String,
    /** Words a user might type to describe it. */
    val queryWords: Set<String>,
    /** Words found in app labels/categories/packages. */
    val targetWords: Set<String>,
    /** Category names this concept points at. */
    val categories: Set<String> = emptySet())

private fun concept(id: String, query: String,
                    target: String,
                    categories: String = "") =
    DescribeConcept(id,
        query.split(' ').toSet(),
        target.split(' ').toSet(),
        categories.split('|').filter { it.isNotEmpty() }
            .toSet())

val describeConcepts: List<DescribeConcept> = listOf(
    concept("photos",
        "photo photos picture pictures image images gallery album edit editing crop filter filters selfie",
        "photo photos gallery camera image editor picsart snapseed lightroom",
        "Photography|Media"),
    concept("camera",
        "camera take picture photo video record filming selfie",
        "camera",
        "Photography"),
    concept("messages",
        "message messages text texting chat chatting talk reply write someone",
        "message messages messenger whatsapp telegram signal chat",
        "Communication|Social"),
    concept("call",
        "call calling phone ring ringing dial contact contacts",
        "phone dialer contacts call",
        "Communication"),
    concept("mail",
        "mail email emails inbox send letter",
        "mail gmail outlook email",
        "Communication|Productivity"),
    concept("music",
        "music song songs listen listening playlist album artist podcast podcasts radio",
        "music spotify youtube podcast radio player",
        "Music|Entertainment|Media"),
    concept("video",
        "video videos watch watching film films movie movies tv series stream streaming",
        "video youtube netflix player tv movies",
        "Entertainment|Media"),
    concept("maps",
        "map maps directions direction navigate navigation route routes travel journey drive driving traffic nearby where",
        "maps navigation waze",
        "Travel|Navigation"),
    concept("weather",
        "weather rain raining sunny forecast temperature outside",
        "weather forecast",
        "Weather"),
    concept("alarm",
        "alarm wake waking timer timers clock stopwatch remind reminder reminders",
        "clock alarm timer",
        "Productivity|Tools"),
    concept("calendar",
        "calendar event events schedule appointment appointments diary date dates",
        "calendar schedule",
        "Productivity"),
    concept("notes",
        "note notes write writing list lists todo remember jot",
        "notes keep notepad memo",
        "Productivity"),
    concept("files",
        "file files document documents download downloads folder folders storage pdf",
        "files documents drive folder",
        "Productivity|Tools"),
    concept("shopping",
        "shop shopping buy buying order orders store stores deal deals price prices",
        "shop shopping amazon ebay store",
        "Shopping"),
    concept("money",
        "bank banking money pay payment payments card cards balance transfer finance",
        "bank pay wallet finance",
        "Finance"),
    concept("health",
        "health fitness exercise workout workouts steps running run sleep heart weight",
        "health fitness fit workout",
        "Health|Fitness"),
    concept("news",
        "news headlines read reading articles article today",
        "news",
        "News"),
    concept("web",
        "web internet browse browsing website websites online search google",
        "browser chrome edge firefox brave",
        "Communication|Tools"),
    concept("passwords",
        "password passwords login logins vault secure security keys",
        "password vault authenticator",
        "Tools|Security"),
    concept("translate",
        "translate translation language languages dictionary meaning word words",
        "translate dictionary",
        "Education|Tools"),
    concept("calculator",
        "calculator calculate maths math numbers sum convert converter units",
        "calculator",
        "Tools|Education"),
    concept("games",
        "game games play playing gaming",
        "game games play",
        "Games"),
    concept("food",
        "food eat eating restaurant restaurants takeaway delivery hungry recipe recipes cook cooking",
        "food delivery eats restaurant",
        "Food"),
    concept("social",
        "social friends follow followers post posts story stories feed",
        "instagram facebook tiktok threads social",
        "Social"),
    concept("work",
        "work job jobs shift shifts rota schedule team meeting meetings document documents spreadsheet",
        "teams slack work docs sheets",
        "Productivity|Business"),
    concept("settings",
        "settings setting options option setup configure configuration change changes",
        "settings",
        "System|Tools"),
    concept("wifi",
        "wifi wi-fi internet connection network connect hotspot",
        "settings wifi",
        "System"),
    concept("bluetooth",
        "bluetooth headphones earbuds speaker speakers pair pairing wireless",
        "settings bluetooth",
        "System"),
    concept("battery",
        "battery charge charging power saver drain",
        "settings battery",
        "System"),
    concept("display",
        "display screen brightness bright brighter dim dimmer darker lightness dark light theme wallpaper background",
        "settings display wallpaper",
        "System|Personalisation"),
    concept("accessibility",
        "accessibility bigger text larger font fonts hearing vision talkback",
        "settings accessibility",
        "System"))

private val describeStopWords = setOf(
    "a", "an", "the", "i", "me", "my", "to", "for",
    "of", "on", "in", "with", "and", "or", "app",
    "apps", "thing", "something", "want", "need",
    "looking", "find", "open", "show", "get", "can",
    "how", "where", "is", "it", "that", "this",
    "please", "some", "any", "up", "do", "does",
    "be", "am", "are", "have", "has", "will",
    "would", "could", "should")

fun describeTokens(query: String): List<String> =
    query.lowercase()
        .split(Regex("[^a-z0-9-]+"))
        .filter { it.length >= 2 && it !in describeStopWords }

/** Concepts the query describes, best first. A query
 *  word matches a concept word exactly, as a prefix,
 *  or with one typo (edit distance 1, longer words
 *  2). Pure. */
fun describeConceptsFor(query: String): List<DescribeConcept> {
    val tokens = describeTokens(query)
    if (tokens.isEmpty()) return emptyList()
    return describeConcepts.mapNotNull { c ->
        var hits = 0
        for (t in tokens) {
            val hit = c.queryWords.any { w ->
                w == t || (t.length >= 4 &&
                    (w.startsWith(t) || t.startsWith(w))) ||
                    describeEditDistance(w, t) <=
                        if (t.length <= 5) 1 else 2 }
            if (hit) hits++
        }
        if (hits == 0) null else c to hits
    }.sortedByDescending { it.second }.map { it.first }
}

fun describeEditDistance(a: String, b: String): Int {
    if (kotlin.math.abs(a.length - b.length) > 2)
        return 99
    var prev = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        val cur = IntArray(b.length + 1); cur[0] = i
        for (j in 1..b.length) {
            cur[j] = minOf(prev[j] + 1, cur[j - 1] + 1,
                prev[j - 1] +
                    if (a[i - 1] == b[j - 1]) 0 else 1)
        }
        prev = cur
    }
    return prev[b.length]
}

data class DescribeMatch(
    val app: AppEntry,
    val concept: DescribeConcept,
    /** Lower = better, same scale as predictiveScore. */
    val score: Int)

/** Rank apps for a described need. Learned choices
 *  (concept -> package counts) lift the app the user
 *  picked last time for the same kind of need.
 *  Pure given [learned]. */
fun describeSearchApps(
        apps: List<AppEntry>, query: String,
        learned: Map<String, Int> = emptyMap(),
        // v147 standing rule: Intent Engine helps
        // searches everywhere. Live Intent boosts
        // (IntentStore.searchBoosts: time/screen/
        // habit ranking, same map plain search
        // uses) order equally-good described
        // matches; Don't-suggest/Not-now packages
        // never surface as a suggestion. Concept
        // relevance still decides inclusion — a
        // boost can never pull an irrelevant app
        // in, and suppressed apps still appear in
        // the plain name-match list below.
        intentBoosts: Map<String, Int> = emptyMap(),
        suppressed: Set<String> = emptySet()):
        List<DescribeMatch> {
    val concepts = describeConceptsFor(query)
    if (concepts.isEmpty()) return emptyList()
    val tokens = describeTokens(query)
    return apps.filter {
        it.packageName !in suppressed }
        .mapNotNull { app ->
        val labelWords = app.label.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.isNotEmpty() }.toSet()
        val pkgWords = app.packageName.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.isNotEmpty() }.toSet()
        var best: DescribeMatch? = null
        concepts.forEachIndexed { ci, c ->
            var points = 0
            if (labelWords.any { it in c.targetWords })
                points += 3
            if (pkgWords.any { it in c.targetWords })
                points += 2
            if (app.category in c.categories)
                points += 2
            // Direct token overlap with the label.
            if (tokens.any { t -> labelWords.any {
                    it == t || it.startsWith(t) } })
                points += 2
            // v147: category-only matches (points
            // 2, e.g. Wonderland/BenefitHub for
            // "screen brighter") are noise — an
            // app must share a label/package word
            // or a direct token with the need.
            if (points >= 3) {
                val learnedBoost =
                    (learned["${c.id}|${app.packageName}"]
                        ?: 0).coerceAtMost(5)
                // Band 120..240: below exact/prefix
                // name matches, above plain substring.
                // Intent boost band: searchBoosts
                // run -500..2000; cap the describe
                // effect at one relevance step so
                // habits break ties, never override
                // what was actually described.
                val intentBoost = ((intentBoosts[
                    app.packageName] ?: 0) / 200)
                    .coerceIn(-3, 7)
                val score = 240 - points * 15 +
                    ci * 10 - learnedBoost * 8 -
                    intentBoost * 2
                if (best == null || score < best!!.score)
                    best = DescribeMatch(app, c, score)
            }
        }
        best
    }.sortedWith(compareBy({ it.score },
        { it.app.label.lowercase() }))
}

/** Settings/action shortcuts a description points
 *  at, by concept id. Pure. */
fun describeSettingsIds(query: String): Set<String> =
    describeConceptsFor(query).map { it.id }.toSet()

/** Category names a description points at. Pure. */
fun describeCategoryMatches(
        categories: List<String>,
        query: String): List<String> {
    val wanted = describeConceptsFor(query)
        .flatMap { it.categories }.toSet()
    return categories.filter { it in wanted }
}

/** Learned describe choices: concept|package ->
 *  count. On-device only, capped, no raw query. */
object DescribeLearning {
    private const val PREF = "describeSearchChoices"
    private const val CAP = 60

    fun load(context: Context): Map<String, Int> {
        val sp = context.getSharedPreferences(
            "foldduo", Context.MODE_PRIVATE)
        return (sp.getStringSet(PREF, emptySet())
            ?: emptySet()).mapNotNull { e ->
            val i = e.lastIndexOf('|')
            if (i <= 0) null
            else e.substring(0, i) to
                (e.substring(i + 1).toIntOrNull() ?: 0)
        }.toMap()
    }

    fun record(context: Context, conceptId: String,
               packageName: String) {
        val prefs = PrefsStore.get(context)
        if (!prefs.learningConsented ||
            !prefs.learnFromSearch) return
        val counts = load(context).toMutableMap()
        val key = "$conceptId|$packageName"
        counts[key] = (counts[key] ?: 0) + 1
        val trimmed = counts.entries
            .sortedByDescending { it.value }
            .take(CAP)
            .map { "${it.key}|${it.value}" }.toSet()
        context.getSharedPreferences(
            "foldduo", Context.MODE_PRIVATE).edit()
            .putStringSet(PREF, trimmed).apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(
            "foldduo", Context.MODE_PRIVATE).edit()
            .remove(PREF).apply()
    }
}

/** v147 deep settings describe-it (HQ queue,
 *  Barney screenshot: "i need my screen to be
 *  brighter" returned Settings / Display
 *  Assistant / Wonderland / BenefitHub — the
 *  actual brightness setting was nowhere).
 *  Index: Android Settings deep intents plus
 *  every Boo(k) settings leaf (title, subtitle,
 *  keywords, top category). Explained best
 *  match first; app matches that only share a
 *  category with the concept are filtered out
 *  below (see describeSearchApps threshold). */
data class DeepSetting(
    val id: String,
    val title: String,
    val subtitle: String,
    /** Boo(k) settings route "top/leaf", or null. */
    val route: String? = null,
    /** Android Settings action, or null. */
    val androidAction: String? = null,
    val keywords: String = "",
    val conceptIds: Set<String> = emptySet())

data class DeepSettingMatch(
    val setting: DeepSetting,
    /** Lower = better. */
    val score: Int)

val androidDeepSettings: List<DeepSetting> = listOf(
    DeepSetting("brightness", "Brightness",
        "Android Settings · Display",
        androidAction =
            android.provider.Settings
                .ACTION_DISPLAY_SETTINGS,
        keywords = "brightness bright brighter dim dimmer darker screen display light lightness",
        conceptIds = setOf("display")),
    DeepSetting("wifi", "Wi-Fi",
        "Android Settings · Network",
        androidAction =
            android.provider.Settings
                .ACTION_WIFI_SETTINGS,
        keywords = "wifi wi-fi internet network connect connection hotspot router",
        conceptIds = setOf("wifi", "web")),
    DeepSetting("bluetooth", "Bluetooth",
        "Android Settings · Connected devices",
        androidAction =
            android.provider.Settings
                .ACTION_BLUETOOTH_SETTINGS,
        keywords = "bluetooth headphones earbuds speaker speakers pair pairing wireless connect",
        conceptIds = setOf("bluetooth")),
    DeepSetting("accessibility", "Accessibility",
        "Android Settings · Accessibility",
        androidAction =
            android.provider.Settings
                .ACTION_ACCESSIBILITY_SETTINGS,
        keywords = "accessibility bigger larger text font fonts hearing vision talkback magnify zoom",
        conceptIds = setOf("accessibility")),
    DeepSetting("sound", "Sound & vibration",
        "Android Settings · Sound",
        androidAction =
            android.provider.Settings
                .ACTION_SOUND_SETTINGS,
        keywords = "sound volume loud quiet ringtone vibration silent mute",
        conceptIds = setOf("music")),
    // v153 (Barney video: "check on my battery"
    // opened Power saving, not Battery): Battery
    // goes to the Battery screen itself
    // (ACTION_POWER_USAGE_SUMMARY); Power saving
    // is its own entry below and only wins when
    // the user actually says saving/saver.
    DeepSetting("battery", "Battery",
        "Android Settings · Battery",
        androidAction =
            android.content.Intent
                .ACTION_POWER_USAGE_SUMMARY,
        keywords = "battery charge charging drain percentage usage check",
        conceptIds = setOf("battery")),
    DeepSetting("battery-saver", "Power saving",
        "Android Settings · Power saving",
        androidAction =
            android.provider.Settings
                .ACTION_BATTERY_SAVER_SETTINGS,
        keywords = "power saving saver save battery saver mode",
        conceptIds = setOf("battery")),
    DeepSetting("notifications", "Notifications",
        "Android Settings · Notifications",
        androidAction =
            android.provider.Settings
                .ACTION_APP_NOTIFICATION_SETTINGS,
        keywords = "notifications alerts sounds badges banners",
        conceptIds = setOf("settings")),
    DeepSetting("apps", "Apps",
        "Android Settings · Apps",
        androidAction =
            android.provider.Settings
                .ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS,
        keywords = "apps applications uninstall storage permissions defaults",
        conceptIds = setOf("settings")),
    DeepSetting("security", "Security & privacy",
        "Android Settings · Security",
        androidAction =
            android.provider.Settings
                .ACTION_SECURITY_SETTINGS,
        keywords = "security privacy password pin fingerprint lock screen lock",
        conceptIds = setOf("passwords")),
    DeepSetting("wallpaper", "Wallpaper",
        "Android Settings · Wallpaper",
        androidAction =
            android.content.Intent.ACTION_SET_WALLPAPER,
        keywords = "wallpaper background photo home screen lock screen",
        conceptIds = setOf("display", "photos")),
    DeepSetting("location", "Location",
        "Android Settings · Location",
        androidAction =
            android.provider.Settings
                .ACTION_LOCATION_SOURCE_SETTINGS,
        keywords = "location gps where position tracking",
        conceptIds = setOf("maps")),
    DeepSetting("language", "Language & input",
        "Android Settings · Language",
        androidAction =
            android.provider.Settings
                .ACTION_LOCALE_SETTINGS,
        keywords = "language locale keyboard input translate",
        conceptIds = setOf("translate")),
    DeepSetting("datetime", "Date & time",
        "Android Settings · Date & time",
        androidAction =
            android.provider.Settings
                .ACTION_DATE_SETTINGS,
        keywords = "date time clock timezone automatic",
        conceptIds = setOf("alarm", "calendar")))

/** Every Boo(k) settings leaf as a deep setting,
 *  route "top/leaf" for the settings deep link. */
fun bookDeepSettings(): List<DeepSetting> =
    settingsTree.flatMap { top ->
        top.leaves.map { leaf ->
            DeepSetting(
                id = "book/${top.id}/${leaf.id}",
                title = leaf.title,
                subtitle = "Boo(k) Settings · " +
                    top.title,
                route = "${top.id}/${leaf.id}",
                keywords = (leaf.keywords + " " +
                    leaf.title + " " + leaf.subtitle +
                    " " + top.title + " " +
                    top.keywords).lowercase())
        }
    }

/** Rank deep settings for a described need.
 *  Concept-mapped Android settings first
 *  (brightness for "screen brighter"), then
 *  keyword/token matches in Boo(k) leaves and
 *  Android settings. Pure. */
fun describeDeepSettings(
        query: String,
        book: List<DeepSetting> = bookDeepSettings(),
        android: List<DeepSetting> =
            androidDeepSettings):
        List<DeepSettingMatch> {
    val tokens = describeTokens(query)
    if (tokens.isEmpty()) return emptyList()
    val concepts = describeConceptsFor(query)
    val conceptIds = concepts.map { it.id }
    return (android + book).mapNotNull { s ->
        val words = (s.title + " " + s.keywords)
            .lowercase()
            .split(Regex("[^a-z0-9-]+"))
            .filter { it.isNotEmpty() }.toSet()
        var points = 0
        val ci = conceptIds.indexOfFirst {
            it in s.conceptIds }
        if (ci >= 0) points += 6 - ci.coerceAtMost(3)
        for (t in tokens) {
            if (t in words) points += 3
            else if (t.length >= 4 && words.any {
                    it.startsWith(t) ||
                        t.startsWith(it) }) points += 2
            else if (words.any {
                    describeEditDistance(it, t) <=
                        if (t.length <= 5) 1 else 2 })
                points += 1
        }
        // v156: exact phrase in keywords ("forget
        // me", "wipe my data") is a strong signal
        // on its own — single-token scoring left
        // "forget me" under the threshold.
        val phrase = query.trim().lowercase()
        if (phrase.length >= 4 &&
                (s.title + " " + s.keywords)
                    .lowercase().contains(phrase))
            points += 4
        // Title word hit is the strongest signal.
        val titleWords = s.title.lowercase()
            .split(Regex("[^a-z0-9-]+")).toSet()
        if (tokens.any { it in titleWords })
            points += 3
        if (points < 4) null
        else DeepSettingMatch(s,
            100 - points * 10 +
                if (s.androidAction != null) 0 else 5)
    }.sortedWith(compareBy({ it.score },
        { it.setting.title.lowercase() }))
}
