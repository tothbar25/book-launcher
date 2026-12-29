package com.walhsys.foldduo

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Process
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap

@Immutable
data class AppEntry(
    val label: String,
    val packageName: String,
    val className: String,
    val user: UserHandle,
    val category: String,
    val icon: ImageBitmap?,
    val installedAt: Long = 0L, // v27: recently-installed sort
    // v55: the app's own icon, always decoded alongside the
    // styled one so home-only icon scope can show originals in
    // the App Library/search while pages show chosen icons.
    // Null only when icon itself is null (or for synthetic
    // entries like folders, where displayIcon falls back).
    val originalIcon: ImageBitmap? = null,
    // v63: automatic category before any user override;
    // [category] is the effective (possibly overridden) one.
    val autoCategory: String = ""
)

/** Categories present in [apps]: built-ins in canonical
 *  order, then custom categories alphabetically. */
fun presentCategoryNames(apps: List<AppEntry>): List<String> =
    presentCategoryNamesOf(apps.map { it.category })

fun presentCategoryNamesOf(names: List<String>): List<String> {
    val present = names.toSet()
    return Categories.all.filter { it in present } +
        present.filter { it !in Categories.all }.sorted()
}

object Categories {
    // v196 (Step 5.1): the category NAME set's single home
    // is the shared core (intent-core's IntentCategories) —
    // the Intent profile's category weights and the shared
    // brain's category layer key on these names, so every
    // app must mean the same set. The categorise()
    // heuristics below stay Launcher-side.
    val all: List<String> =
        com.walhsys.bookcore.intent.IntentCategories.all

    /**
     * v4: explicit package/label rules run BEFORE ApplicationInfo.category.
     * That metadata is unreliable — Chrome and Edge both declare
     * CATEGORY_SOCIAL (they landed in Social in Barnabas's screenshot), and
     * half the Play Store declares CATEGORY_PRODUCTIVITY (78 apps in
     * Productivity, including Argos and Amex). Only CATEGORY_GAME is trusted
     * early; the rest is a late fallback.
     */
    fun categorise(pkg: String, infoCategory: Int, isSystem: Boolean, label: String = ""): String {
        val p = pkg.lowercase()
        val l = label.lowercase()
        fun has(vararg s: String) = s.any { p.contains(it) || l.contains(it) }
        fun pkgHas(vararg s: String) = s.any { p.contains(it) }

        // Browsers are Tools, never Social, whatever they declare.
        if (pkgHas("com.android.chrome","com.microsoft.emmx","org.mozilla.firefox","com.sec.android.app.sbrowser",
                "com.brave.browser","com.opera.browser","com.duckduckgo.mobile","com.vivaldi.browser",
                "com.kiwibrowser","org.torproject.torbrowser")) return "Tools"
        // Google/Samsung staples with misleading metadata.
        when (p) {
            "com.google.android.gm", "com.google.android.apps.docs", "com.google.android.apps.docs.editors.docs",
            "com.google.android.apps.docs.editors.sheets", "com.google.android.apps.docs.editors.slides",
            "com.google.android.calendar", "com.google.android.keep", "com.microsoft.office.outlook",
            "com.microsoft.teams", "com.Slack".lowercase() -> return "Productivity"
            "com.google.android.apps.photos", "com.sec.android.gallery3d", "com.sec.android.app.camera",
            "com.google.android.youtube", "com.google.android.apps.youtube.music" -> return "Media"
            "com.google.android.apps.maps", "com.samsung.android.maps" -> return "Travel"
            "com.google.android.apps.walletnfcrel", "com.samsung.android.spay" -> return "Finance"
            "com.android.vending", "com.sec.android.app.samsungapps" -> return "Shopping" // Play / Galaxy Store
            "com.android.settings" -> return "System"
            "com.google.android.apps.translate", "com.google.android.calculator",
            "com.sec.android.app.clockpackage", "com.google.android.deskclock" -> return "Tools"
            "com.samsung.android.app.notes", "com.google.android.apps.meetings",
            "com.microsoft.office.onenote", "com.microsoft.office.word",
            "com.microsoft.office.excel", "com.microsoft.office.powerpoint" -> return "Productivity"
            "com.sec.android.app.shealth", "com.google.android.apps.fitness" -> return "Health"
        }
        if (infoCategory == ApplicationInfo.CATEGORY_GAME) return "Games"

        return when {
            // Food before Travel (Uber Eats) and before Shopping (supermarket
            // takeaway apps); delivery/restaurant brands first.
            has("deliveroo","ubereats","uber eats","justeat","just eat","mcdonald","kfc","dominos","pizza",
                "greggs","starbucks","costa coffee","nando","subway","burger","fiveguys","five guys",
                "wagamama","pret a manger","caffe nero","tim hortons","krispy","foodhub","recipe","restaurant",
                "toogoodtogo","too good to go","wolt","glovo","doordash","grubhub","opentable","tastecard") -> "Food & Drink"
            has("whatsapp","messenger","instagram","facebook","telegram","signal","discord","twitter",
                "snapchat","tiktok","reddit","threads","viber","skype","linkedin","pinterest","bereal",
                "mastodon","bluesky","tinder","bumble","hinge","nextdoor","meetup","bereal") -> "Social"
            has("youtube","spotify","netflix","primevideo","prime video","disney","twitch","music","video",
                "gallery","photos","camera","podcast","bbc","iplayer","itvx","channel 4","all4","news",
                "audible","kindle","soundcloud","deezer","tidal","plex","vlc","shazam","radio","paramount",
                "discoveryplus","nowtv","sky go","appletv","apple tv","photoshop","lightroom","premiere") -> "Media"
            has("game","games","steam","xbox","playstation","nintendo","roblox","minecraft","fortnite",
                "epicgames","gog.com","itch.io") -> "Games"
            has("bank","amex","americanexpress","american express","barclays","hsbc","lloyds","natwest",
                "santander","halifax","nationwide","virginmoney","virgin money","revolut","monzo","starling",
                "paypal","wallet","finance","trading","crypto","coinbase","binance","klarna","clearpay",
                "octopus","insurance","aviva","credit","mortgage","pension","invest","stocks","hmrc",
                "gov.uk","money","budget","expenses","wise","curve","chase bank","tsb","rbs",
                "zopa","trading212","freetrade","plum","moneybox","pensionbee","tax") -> "Finance"
            has("amazon","ebay","argos","tesco","asda","sainsbury","lidl","aldi","morrisons","currys",
                "ikea","etsy","shopify","vinted","depop","shein","temu","aliexpress","boohoo","asos",
                "johnlewis","john lewis","screwfix","toolstation","halfords","b&q","wickes","very.co",
                "next plc","marksandspencer","m&s","primark","zara","h&m","nike","adidas","jd sports",
                "sportsdirect","decathlon","superdrug","boots","shop","store","shopping","marketplace") -> "Shopping"
            has("maps","travel","booking","airbnb","train","flight","uber","bolt","citymapper","waze",
                "hotel","trainline","nationalrail","national rail","expedia","skyscanner","ryanair",
                "easyjet","nationalexpress","national express","parking","ringgo","justpark","stagecoach",
                "arriva","firstbus","bus times","airline","holiday","com.tui","jet2","shell","fuel",
                "ev charging","zapmap","chargepoint","bppulse","bp pulse","freenow","addisonlee") -> "Travel"
            has("health","fitness","fitbit","strava","sleep","medical","pharmacy","nhs","garmin",
                "headspace","calm","myfitnesspal","gym","workout","running","cycling","meditation",
                "doctor","dentist","optician","specsavers","period","fertility","withings","oura",
                "whoop","peloton","zwift") -> "Health"
            has("docs","sheets","slides","office","outlook","gmail","calendar","notes","keep",
                "onedrive","google drive","dropbox","teams","slack","zoom","todo","task","notion","evernote","todoist",
                "adobe","canva","word","excel","powerpoint","pdf","scanner","printer","email","mail",
                "webex","trello","asana","monday","jira","github","gitlab","chatgpt","gemini",
                "copilot","claude","perplexity","planner","organiser","organizer") -> "Productivity"
            has("calculator","clock","files","filemanager","browser","chrome","firefox","settings",
                "tools","vpn","password","authenticator","weather","compass","translate","qr","barcode",
                "cleaner","antivirus","backup","remote","smartthings","home connect","alexa","google home",
                "philips hue","com.ring","ring doorbell","google nest","com.nest","blink","arlo","tapo","kasa",
                "1password","bitwarden","authy","nordvpn","expressvpn","surfshark") -> "Tools"
            else -> when (infoCategory) {
                ApplicationInfo.CATEGORY_SOCIAL -> "Social"
                ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_AUDIO,
                ApplicationInfo.CATEGORY_IMAGE, ApplicationInfo.CATEGORY_NEWS -> "Media"
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> "Productivity"
                ApplicationInfo.CATEGORY_MAPS -> "Travel"
                ApplicationInfo.CATEGORY_ACCESSIBILITY -> "Tools"
                else -> if (isSystem || p.startsWith("com.samsung") || p.startsWith("com.sec.") ||
                    p.startsWith("com.google.android") || p.startsWith("com.android")) "System" else "Other"
            }
        }
    }
}

/**
 * v15 perf: icon bitmaps are decoded ONCE, off the main thread (loadApps
 * is always called on IO), at the exact display size (72dp in px — the
 * largest icon the launcher draws), and cached by component+user+size.
 * v14 decoded every icon at a fixed 144px on every cold load and kept
 * full-size BitmapDrawable bitmaps (often 512px+) in memory, so scrolling
 * the library scaled huge bitmaps every frame.
 */
object IconBitmapCache {
    private val cache = object : android.util.LruCache<String, ImageBitmap>(
        32 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap): Int =
            value.width * value.height * 4
    }
    fun get(key: String): ImageBitmap? = synchronized(cache) { cache.get(key) }
    fun put(key: String, value: ImageBitmap) { synchronized(cache) { cache.put(key, value) } }
    fun clear() { synchronized(cache) { cache.evictAll() } }
    /** v219 (L5): memory-pressure shedding — the
     *  trim policy's hands. Halve under moderate
     *  pressure, empty under critical. */
    fun trimToHalf() {
        synchronized(cache) {
            cache.trimToSize(16 * 1024 * 1024) } }
    /** v62: evict one package's icons (install/update/remove)
     *  without forcing a full icon re-decode. */
    fun removePackage(pkg: String) {
        synchronized(cache) {
            cache.snapshot().keys
                .filter { it.startsWith("$pkg/") }
                .forEach { cache.remove(it) }
        }
    }
}

/**
 * v219 (L3): DISK ICON CACHE — the cold start's
 * remaining visible cost after the derived-home
 * snapshot (L1) was per-cold-start icon DECODE from
 * packages. Decoded icons are written here once,
 * keyed by package + package version + the full
 * icon-style key (variant/shape/signature/size ride
 * in the caller's key), so a cold process warms the
 * memory Lru from files instead of decoding. An app
 * update changes its version and misses cleanly; a
 * style change changes the key. Files live in
 * files/iconcache — derived cache, safe to lose.
 */
object IconDiskCache {
    private fun dir(context: Context) =
        java.io.File(context.filesDir, "iconcache")
            .apply { mkdirs() }
    private fun fileFor(context: Context, key: String):
            java.io.File {
        val safe = key.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val name = if (safe.length <= 120) safe
            else safe.take(80) + "_" +
                Integer.toHexString(key.hashCode())
        return java.io.File(dir(context), "$name.png")
    }
    fun get(context: Context, key: String):
            ImageBitmap? = try {
        val f = fileFor(context, key)
        if (!f.exists()) null else
            android.graphics.BitmapFactory.decodeFile(
                f.absolutePath)?.asImageBitmap()
    } catch (e: Throwable) { null }
    fun put(context: Context, key: String,
            bitmap: ImageBitmap) {
        try {
            val f = fileFor(context, key)
            val tmp = java.io.File(f.parentFile,
                f.name + ".tmp")
            java.io.FileOutputStream(tmp).use { out ->
                bitmap.asAndroidBitmap().compress(
                    android.graphics.Bitmap.CompressFormat
                        .PNG, 100, out) }
            tmp.renameTo(f)
        } catch (e: Throwable) { }
    }
}

/** v219 (L5): the trim policy, pure — which icon
 *  cache action a trim level earns. RUNNING_LOW and
 *  above halve; COMPLETE (and the legacy
 *  onLowMemory, level 80) empties; below that,
 *  nothing. The disk icon cache (L3) is NOT
 *  touched: shedding memory must not cost the
 *  cold start its files. */
fun iconTrimAction(level: Int): Int = when {
    level >= 80 -> 2 // empty
    level >= android.content.ComponentCallbacks2
        .TRIM_MEMORY_RUNNING_LOW -> 1 // halve
    else -> 0
}

fun applyIconTrim(level: Int) {
    when (iconTrimAction(level)) {
        2 -> IconBitmapCache.clear()
        1 -> IconBitmapCache.trimToHalf()
    }
}

fun iconTargetPx(context: Context): Int =
    (72f * context.resources.displayMetrics.density).toInt().coerceIn(96, 288)

fun loadApps(context: Context): List<AppEntry> {
    val launcherApps = context.getSystemService(LauncherApps::class.java)
    val pm = context.packageManager
    val targetPx = iconTargetPx(context)
    data class Raw(val label: String, val pkg: String, val cls: String,
                   val user: UserHandle, val category: String,
                   val info: android.content.pm.LauncherActivityInfo)
    val raw = mutableListOf<Raw>()
    for (profile in launcherApps.profiles) {
        for (info in launcherApps.getActivityList(null, profile)) {
            val pkg = info.componentName.packageName
            if (pkg == context.packageName) continue
            val appInfo = try { pm.getApplicationInfo(pkg, 0) } catch (e: Exception) { null }
            val isSystem = appInfo != null && (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val label = info.label?.toString() ?: pkg
            raw += Raw(label, pkg, info.componentName.className, profile,
                Categories.categorise(pkg,
                    appInfo?.category ?: ApplicationInfo.CATEGORY_UNDEFINED,
                    isSystem, label = label), info)
        }
    }
    val distinct = raw.distinctBy { it.pkg + "/" + it.cls + "/" + it.user.hashCode() }
    // v63: user category overrides win over automatic.
    // v231 (S2): the applied map is the local map
    // unioned with the fleet fold's corrections
    // (effectiveCategoryOverrides) — a correction
    // made on any fleet device applies here, and a
    // lifted correction stops applying, under the
    // fold's last-writer-wins.
    val overrides = effectiveCategoryOverrides(context)
    // v54 icon styles: resolved once per load (pack parsed once,
    // cached), applied per icon below. Original = untouched path.
    val iconConfig = iconStyleConfig(context)
    val tones = if (iconConfig.style == "materialyou")
        iconTones(context, iconConfig) else null
    val pack = if (iconConfig.style == "pack")
        loadIconPack(context, iconConfig.packPackage) else null
    // Decode icons in parallel (4 workers) — sequential decode of a few
    // hundred adaptive icons was the bulk of cold-start time.
    val pool = java.util.concurrent.Executors.newFixedThreadPool(4)
    try {
        val futures = distinct.map { r ->
            pool.submit<AppEntry> {
                // v55: original and styled bitmaps cached under
                // separate keys (scope/surface in the styled key
                // via signature) so Library originals and page
                // themed icons coexist with no wrong-cache hits.
                val baseKey = "${r.pkg}/${r.cls}/${r.user.hashCode()}/$targetPx"
                var originalIcon = IconBitmapCache.get(
                    "$baseKey/original/" + iconConfig.shape)
                var icon = IconBitmapCache.get(
                    "$baseKey/" + iconConfig.signature)
                // v219 (L3): warm from the disk icon
                // cache before paying a package
                // decode. The disk key carries the
                // package's version, so an updated
                // app misses and re-decodes.
                val pkgVersion = try {
                    pm.getPackageInfo(r.pkg, 0)
                        .longVersionCode } catch (e: Exception) { -1L }
                val diskBase = "${r.pkg}@$pkgVersion/$baseKey"
                if (originalIcon == null) {
                    originalIcon = IconDiskCache.get(context,
                        "$diskBase/original/" + iconConfig.shape)
                    originalIcon?.let { IconBitmapCache.put(
                        "$baseKey/original/" + iconConfig.shape, it) }
                }
                if (icon == null) {
                    icon = IconDiskCache.get(context,
                        "$diskBase/" + iconConfig.signature)
                    icon?.let { IconBitmapCache.put(
                        "$baseKey/" + iconConfig.signature, it) }
                }
                if (originalIcon == null || icon == null) try {
                    val original = r.info.getIcon(0)
                    if (originalIcon == null) {
                        originalIcon = shapedIconBitmap(
                            original, targetPx,
                            iconConfig.shape)?.asImageBitmap()
                        originalIcon?.let {
                            IconBitmapCache.put(
                                "$baseKey/original/" +
                                    iconConfig.shape, it)
                            IconDiskCache.put(context,
                                "$diskBase/original/" +
                                    iconConfig.shape, it) }
                    }
                    if (icon == null) {
                        val styled = when {
                            tones != null -> themedIconBitmap(
                                original, tones, targetPx,
                                iconConfig.shape)
                            pack != null -> iconPackBitmap(context,
                                pack, ComponentName(r.pkg, r.cls),
                                original, targetPx)
                            else -> null
                        }
                        // v60: themed bitmaps are already
                        // shape-rendered; pack bitmaps get
                        // the dominant-fill treatment.
                        icon = ((if (pack != null)
                            shapedBitmapFill(styled,
                                iconConfig.shape)
                            else styled)?.asImageBitmap()
                            ?: originalIcon)
                        icon?.let { IconBitmapCache.put(
                            "$baseKey/" + iconConfig.signature, it)
                            IconDiskCache.put(context,
                                "$diskBase/" +
                                    iconConfig.signature, it) }
                    }
                } catch (e: Exception) { }
                val installedAt = try {
                    pm.getPackageInfo(r.pkg, 0).firstInstallTime
                } catch (e: Exception) { 0L }
                AppEntry(r.label, r.pkg, r.cls, r.user,
                    overrides[r.pkg + "/" + r.cls] ?: r.category, icon,
                    installedAt, originalIcon, autoCategory = r.category)
            }
        }
        // v32: one bad icon decode must not crash launch.
        return futures.mapNotNull { f ->
            try { f.get() } catch (e: Throwable) { null }
        }.sortedBy { it.label.lowercase() }
    } finally {
        pool.shutdown()
    }
}

/** Draw [d] at exactly [sizePx] (never keep an oversized source bitmap). */
fun drawableToBitmap(d: Drawable?, sizePx: Int = 144): Bitmap? {
    if (d == null) return null
    if (d is BitmapDrawable && d.bitmap != null &&
        d.bitmap.width == sizePx && d.bitmap.height == sizePx) return d.bitmap
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    d.setBounds(0, 0, sizePx, sizePx); d.draw(canvas)
    return bmp
}

/**
 * Recently launched apps, for the dock's recents section.
 * Primary source: UsageStatsManager foreground events (needs the user to grant
 * Usage Access in system settings). Fallback / filler: apps launched from
 * within Boo(k), tracked locally in SharedPreferences. Nothing leaves device.
 */
object RecentApps {
    var localPackages by mutableStateOf<List<String>>(emptyList())
        private set
    // v94: launch timestamps so local launches merge
    // with usage recents chronologically instead of
    // stale local entries filling dock slots.
    var localTimes: Map<String, Long> = emptyMap()
        private set

    fun init(context: Context) {
        val sp = context.getSharedPreferences("foldduo", Context.MODE_PRIVATE)
        localPackages = (sp.getString("recentPackages", "") ?: "")
            .split(",").filter { it.isNotBlank() }
        localTimes = (sp.getString("recentPackageTimes", "") ?: "")
            .split(";").mapNotNull { part ->
                val i = part.lastIndexOf('=')
                if (i <= 0) null else part.substring(0, i) to
                    (part.substring(i + 1).toLongOrNull() ?: 0L)
            }.toMap()
    }

    fun record(context: Context, pkg: String) {
        if (pkg == context.packageName) return
        val updated = (listOf(pkg) + localPackages.filter { it != pkg }).take(12)
        localPackages = updated
        localTimes = (localTimes + (pkg to System.currentTimeMillis()))
            .filterKeys { it in updated }
        // v12 habit counts for smart dock fill: total launches from Fold
        // Duo + launches by hour of day (same-time-of-day boost). Local only.
        val sp = context.getSharedPreferences("foldduo", Context.MODE_PRIVATE)
        fun bumped(key: String, mapKey: String): String {
            val map = (sp.getString(key, "") ?: "").split(";").mapNotNull { part ->
                val i = part.lastIndexOf('=')
                if (i <= 0) null else part.substring(0, i) to (part.substring(i + 1).toIntOrNull() ?: 0)
            }.toMap().toMutableMap()
            map[mapKey] = (map[mapKey] ?: 0) + 1
            return map.entries.sortedByDescending { it.value }.take(80)
                .joinToString(";") { "${it.key}=${it.value}" }
        }
        // v124: one prefs edit per launch, not three.
        sp.edit()
            .putString("launchCounts", bumped("launchCounts", pkg))
            .putString("launchHours", bumped("launchHours",
                pkg + "@" + java.util.Calendar.getInstance()
                    .get(java.util.Calendar.HOUR_OF_DAY)))
            .putString("recentPackages", updated.joinToString(","))
            .putString("recentPackageTimes",
                localTimes.entries.joinToString(";") {
                    "${it.key}=${it.value}" }).apply()
    }

    fun counts(context: Context, key: String): Map<String, Int> =
        (context.getSharedPreferences("foldduo", Context.MODE_PRIVATE)
            .getString(key, "") ?: "").split(";").mapNotNull { part ->
            val i = part.lastIndexOf('=')
            if (i <= 0) null else part.substring(0, i) to (part.substring(i + 1).toIntOrNull() ?: 0)
        }.toMap()
}

fun hasUsageAccess(context: Context): Boolean {
    return try {
        val appOps = context.getSystemService(AppOpsManager::class.java)
        @Suppress("DEPRECATION")
        appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(), context.packageName
        ) == AppOpsManager.MODE_ALLOWED
    } catch (e: Exception) { false }
}

// v61 battery: usage-stats queries cached — recents
// (3-day event scan) 60s, smart-fill stats 15 min.
// They ran on every resume / search open.
private object UsageCache {
    var recents: List<Pair<String, Long>> = emptyList()
    var recentsAt: Long = 0L
    var fillScores: Map<String, Double>? = null
    var fillAt: Long = 0L
}

/** Most-recently-foregrounded packages first, from usage events. Empty without access. */
fun usageStatsRecentPackages(context: Context, max: Int = 10,
                             force: Boolean = false): List<String> =
    usageStatsRecentTimed(context, force).map { it.first }.take(max)

/** v94: timestamped usage recents, over-fetched.
 *  Foreground events are the primary source;
 *  queryUsageStats lastTimeVisible/lastTimeUsed
 *  fills packages whose events aged out. No cap
 *  is applied here before launchable/pinned
 *  filtering — that cap was cutting true recents
 *  and letting stale local launches fill slots. */
fun usageStatsRecentTimed(context: Context,
                          force: Boolean = false):
        List<Pair<String, Long>> {
    if (!force && System.currentTimeMillis() - UsageCache.recentsAt < 60_000 &&
        UsageCache.recents.isNotEmpty())
        return UsageCache.recents
    if (!hasUsageAccess(context)) return emptyList()
    return try {
        val usm = context.getSystemService(UsageStatsManager::class.java)
            ?: return emptyList()
        val end = System.currentTimeMillis()
        // v124 battery: with a cache present, only
        // scan events since the last query (5s
        // overlap) and merge — a forced refresh on
        // every resume/summon no longer re-scans
        // 7 days of events + daily stats. The stats
        // fill is already in the cached result.
        val incremental = UsageCache.recents.isNotEmpty() &&
            UsageCache.recentsAt > 0L
        val begin = if (incremental)
            UsageCache.recentsAt - 5_000L
            else end - 7L * 24 * 60 * 60 * 1000
        val seen = if (incremental)
            UsageCache.recents.toMap().toMutableMap()
            else mutableMapOf<String, Long>()
        fun note(pkg: String?, at: Long) {
            if (pkg == null || pkg == context.packageName || at <= 0) return
            if (at > (seen[pkg] ?: 0L)) seen[pkg] = at
        }
        val events = usm.queryEvents(begin, end)
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND)
                note(event.packageName, event.timeStamp)
        }
        // Stats fill only: an event timestamp always
        // wins for packages that have one. Skipped on
        // incremental refresh (already merged in).
        if (!incremental) try {
            for (st in usm.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY, begin, end)) {
                if (st.packageName !in seen)
                    note(st.packageName,
                        maxOf(st.lastTimeVisible, st.lastTimeUsed))
            }
        } catch (e: Exception) { }
        val result = seen.entries.sortedByDescending { it.value }
            .map { it.key to it.value }.take(60)
        UsageCache.recents = result
        UsageCache.recentsAt = System.currentTimeMillis()
        result
    } catch (e: Exception) { emptyList() }
}

/**
 * Recents for the dock: actual recent apps in
 * fresh order, excluding pinned [favourites] and
 * the launcher itself. Shown suggested apps are
 * skipped later by dedupeDockApps — callers must
 * NOT pass the over-fetched smart-fill pool here
 * (v94: that blocked never-shown candidates).
 */
fun dockRecents(context: Context, apps: List<AppEntry>,
                favourites: List<AppEntry>, max: Int,
                force: Boolean = false): List<AppEntry> {
    val favPkgs = favourites.map { it.packageName }.toSet()
    val byPkg = apps.groupBy { it.packageName }
    val orderedPkgs = mergeRecentPackages(
        usage = usageStatsRecentTimed(context, force = force),
        local = RecentApps.localPackages.map {
            it to (RecentApps.localTimes[it] ?: 0L) },
        excluded = favPkgs + context.packageName,
        launchable = byPkg.keys, max = max)
    return orderedPkgs.mapNotNull { byPkg[it]?.firstOrNull() }
}

/**
 * v14 app-open animation: when the caller supplies the icon's window
 * bounds + host view, the app scales up out of the icon
 * (ActivityOptions.makeScaleUpAnimation + sourceBounds to
 * LauncherApps). One UI may still substitute its own transition — the
 * launcher-side press animation covers the feel either way, and the
 * return animation is the system's. No extra work on the tap path:
 * bounds are captured during layout, options built only on tap.
 */
fun launchApp(context: Context, app: AppEntry,
              sourceView: android.view.View? = null,
              sourceBounds: android.graphics.Rect? = null) {
    // v58 per-app lock gate (every Boo(k) launch path).
    if (AppLockGate.shouldBlock(context, app)) {
        AppLockGate.pendingApp = app; return
    }
    RecentApps.record(context, app.packageName)
    IntentStore.recordLaunch(context, app)
    // v101: launching from the Library overlay
    // closes it, returning to the app underneath
    // stack once the launched app is left.
    val finishLibrary = context as? LibraryOverlayActivity
    val launcherApps = context.getSystemService(LauncherApps::class.java)
    // v101 (Barney): icon-origin open animation
    // everywhere (pages, dock, taskbar, Library,
    // taskbar Library, Suggested widget) — clip
    // reveal from the icon bounds where the
    // platform honours it, scale-up fallback.
    // Bounds are window coords; host views sit at
    // the window origin on every surface.
    val options = if (sourceView != null && sourceBounds != null &&
        sourceBounds.width() > 0 && sourceBounds.height() > 0) try {
        android.app.ActivityOptions.makeClipRevealAnimation(
            sourceView, sourceBounds.left, sourceBounds.top,
            sourceBounds.width(), sourceBounds.height()).toBundle()
    } catch (e: Exception) { try {
        android.app.ActivityOptions.makeScaleUpAnimation(sourceView,
            sourceBounds.left, sourceBounds.top,
            sourceBounds.width(), sourceBounds.height()).toBundle()
    } catch (e2: Exception) { null } } else null
    try {
        launcherApps.startMainActivity(ComponentName(app.packageName, app.className),
            app.user, sourceBounds, options)
    } catch (e: Exception) {
        val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try { context.startActivity(intent, options) }
            catch (e2: Exception) { context.startActivity(intent) }
        }
    }
    finishLibrary?.finish()
}

/** v93: system uninstall confirmation for [app].
 *  Returns false only if nothing could be opened.
 *  Inventory refresh after removal is event-driven
 *  (AppInventoryWatcher package-removed callback +
 *  broadcast, v62) — no polling needed here. */
fun uninstallApp(context: Context, app: AppEntry): Boolean {
    val isSystem = try {
        val info = context.packageManager
            .getApplicationInfo(app.packageName, 0)
        (info.flags and
            android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0 &&
            (info.flags and android.content.pm
                .ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) == 0
    } catch (e: Exception) { false }
    val route = uninstallRoute(isSystem,
        app.user == android.os.Process.myUserHandle())
    val intent = when (route) {
        UninstallRoute.DELETE -> Intent(Intent.ACTION_DELETE,
            android.net.Uri.parse("package:${app.packageName}"))
        UninstallRoute.APP_INFO -> Intent(
            android.provider.Settings
                .ACTION_APPLICATION_DETAILS_SETTINGS,
            android.net.Uri.parse("package:${app.packageName}"))
    }
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return try { context.startActivity(intent); true }
    catch (e: Exception) {
        // Never silent again: fall back to App info.
        if (route == UninstallRoute.APP_INFO) false else try {
            val info = Intent(android.provider.Settings
                .ACTION_APPLICATION_DETAILS_SETTINGS,
                android.net.Uri.parse(
                    "package:${app.packageName}"))
            info.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(info); true
        } catch (e2: Exception) { false }
    }
}

fun defaultDock(apps: List<AppEntry>): List<AppEntry> {
    val wanted = listOf(
        listOf("com.samsung.android.dialer","com.google.android.dialer","com.android.dialer"),
        listOf("com.samsung.android.messaging","com.google.android.apps.messaging","com.whatsapp"),
        listOf("com.sec.android.app.sbrowser","com.android.chrome","com.microsoft.emmx"),
        listOf("com.sec.android.gallery3d","com.google.android.apps.photos"),
        listOf("com.sec.android.app.camera","com.google.android.GoogleCamera")
    )
    val picked = mutableListOf<AppEntry>()
    for (group in wanted) {
        val found = group.firstNotNullOfOrNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
        if (found != null && picked.none { it.packageName == found.packageName }) picked += found
    }
    if (picked.size < 4) picked += apps.filter { a -> picked.none { it.packageName == a.packageName } }.take(4 - picked.size)
    return picked.take(6)
}

fun openGoogleSearch(context: Context) {
    val intents = listOf(
        Intent(Intent.ACTION_MAIN).setClassName("com.google.android.googlequicksearchbox","com.google.android.googlequicksearchbox.SearchActivity"),
        Intent("android.search.action.GLOBAL_SEARCH"),
        Intent(Intent.ACTION_WEB_SEARCH),
        Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com"))
    )
    for (i in intents) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { context.startActivity(i); return } catch (e: Exception) { /* next */ }
    }
}

fun openDiscover(context: Context): Boolean {
    // Best available third-party route: launch Google app feed/discover entry points.
    // There is no public API for embedding the Discover feed in another launcher.
    val candidates = listOf(
        Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com/discover")).setPackage("com.google.android.googlequicksearchbox"),
        Intent(Intent.ACTION_MAIN).setClassName("com.google.android.googlequicksearchbox","com.google.android.googlequicksearchbox.SearchActivity"),
        Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com/discover"))
    )
    for (i in candidates) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { context.startActivity(i); return true } catch (e: Exception) { /* next */ }
    }
    return false
}

val isMainUser: (UserHandle) -> Boolean = { it == Process.myUserHandle() }

/**
 * Smart dock fill / Suggested ranking.
 *
 * v132: when the Intent Engine is active this delegates
 * to its context-aware model (surface + time + sequence
 * + decayed habits + feedback). Usage-stats scores are
 * only queried when the user consented and the app-usage
 * learning toggle is on. When the engine is off/paused,
 * a deliberately plain most-used/recents fallback keeps
 * the dock and Suggested surfaces useful without
 * contextual learning. Pinned apps are always excluded
 * here and never move.
 */
fun smartDockFill(context: Context, apps: List<AppEntry>,
                  pinned: List<AppEntry>, maxFill: Int): List<AppEntry> {
    if (maxFill <= 0 || apps.isEmpty()) return emptyList()
    val pinnedPkgs = pinned.map { it.packageName }.toSet()
    val sp = context.getSharedPreferences(
        "foldduo", Context.MODE_PRIVATE)
    val usageAllowed = IntentStore.learningConsented(context) &&
        sp.getBoolean("learnFromUsage", true)
    var usageScores: Map<String, Double> = emptyMap()
    if (usageAllowed) {
        val cachedFill = UsageCache.fillScores?.takeIf {
            System.currentTimeMillis() - UsageCache.fillAt < 15 * 60_000 }
        if (cachedFill != null) {
            usageScores = cachedFill
        } else if (hasUsageAccess(context)) try {
            val usm = context.getSystemService(
                UsageStatsManager::class.java)
            val end = System.currentTimeMillis()
            val stats = usm?.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY,
                end - 7L * 24 * 3600_000, end) ?: emptyList()
            val maxTime = stats.maxOfOrNull {
                it.totalTimeInForeground }?.coerceAtLeast(1L) ?: 1L
            val computed = mutableMapOf<String, Double>()
            for (st in stats) {
                if (st.totalTimeInForeground <= 0) continue
                var v = 60.0 * st.totalTimeInForeground / maxTime
                val ageH = (end - st.lastTimeUsed) / 3600_000.0
                if (ageH < 48) v += 18.0 * (1.0 - ageH / 48.0)
                computed[st.packageName] = v
            }
            usageScores = computed
            UsageCache.fillScores = computed
            UsageCache.fillAt = System.currentTimeMillis()
        } catch (e: Exception) { }
    }
    if (IntentStore.active(context)) {
        return IntentStore.rankApps(context, apps,
            excludedPackages = pinnedPkgs + context.packageName,
            limit = maxFill, usageScores = usageScores)
            .map { it.first }
    }
    // Engine off/paused/not yet consented: plain fallback,
    // no time/surface/sequence inference.
    val scores = mutableMapOf<String, Double>()
    fun add(pkg: String, v: Double) {
        if (pkg == context.packageName || pkg in pinnedPkgs) return
        scores[pkg] = (scores[pkg] ?: 0.0) + v
    }
    for ((pkg, v) in usageScores) add(pkg, v)
    val counts = RecentApps.counts(context, "launchCounts")
    val maxCount = counts.values.maxOrNull()?.coerceAtLeast(1) ?: 1
    for ((pkg, c) in counts) add(pkg, 45.0 * c / maxCount)
    RecentApps.localPackages.forEachIndexed { i, pkg ->
        add(pkg, (12 - i).coerceAtLeast(0) * 0.8) }
    val byPkg = apps.groupBy { it.packageName }
    return scores.entries.sortedByDescending { it.value }
        .mapNotNull { byPkg[it.key]?.firstOrNull() }
        .distinctBy { it.packageName }.take(maxFill)
}

/** v122 (Barney): split screen removed — public
 *  APIs cannot do it reliably on Samsung (adjacent
 *  launch from a trampoline handed the wrong app
 *  back full screen and the selected app never
 *  opened). Pop-up window stays: ActivityOptions
 *  .setLaunchBounds requests freeform bounds where
 *  the OEM supports it (Samsung pop-up view honours
 *  bounds for many apps). Bubbles are
 *  notification-only, stated in UI. */
/** v89: device-level pop-up availability for menus. */
fun popupWindowAvailableHere(context: Context): Boolean =
    popupWindowAvailable(android.os.Build.MANUFACTURER,
        context.packageManager.hasSystemFeature(
            android.content.pm.PackageManager
                .FEATURE_FREEFORM_WINDOW_MANAGEMENT))

fun launchAppPopup(context: Context, app: AppEntry,
                   bounds: android.graphics.Rect? = null): Boolean {
    if (AppLockGate.shouldBlock(context, app)) {
        AppLockGate.pendingApp = app; return false }
    RecentApps.record(context, app.packageName)
    IntentStore.recordLaunch(context, app)
    val intent = context.packageManager
        .getLaunchIntentForPackage(app.packageName) ?: return false
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val dm = context.resources.displayMetrics
    val b = bounds ?: android.graphics.Rect(
        (dm.widthPixels * 0.12f).toInt(),
        (dm.heightPixels * 0.18f).toInt(),
        (dm.widthPixels * 0.88f).toInt(),
        (dm.heightPixels * 0.72f).toInt())
    val options = android.app.ActivityOptions.makeBasic()
        .setLaunchBounds(b).toBundle()
    return try { context.startActivity(intent, options); true }
        catch (e: Exception) {
            try { context.startActivity(intent); true }
            catch (e2: Exception) { false } }
}
