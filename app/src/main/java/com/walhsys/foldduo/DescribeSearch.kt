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
        "display screen brightness dark light theme wallpaper background",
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
    "please", "some", "any", "up", "do", "does")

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
        learned: Map<String, Int> = emptyMap()):
        List<DescribeMatch> {
    val concepts = describeConceptsFor(query)
    if (concepts.isEmpty()) return emptyList()
    val tokens = describeTokens(query)
    return apps.mapNotNull { app ->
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
            if (points >= 2) {
                val learnedBoost =
                    (learned["${c.id}|${app.packageName}"]
                        ?: 0).coerceAtMost(5)
                // Band 120..240: below exact/prefix
                // name matches, above plain substring.
                val score = 240 - points * 15 +
                    ci * 10 - learnedBoost * 8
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
