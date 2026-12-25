package com.walhsys.foldduo

import android.content.Context
import com.walhsys.bookcore.search.DescribeCandidate
import com.walhsys.bookcore.search.describeCategoryMatches as coreDescribeCategoryMatches
import com.walhsys.bookcore.search.describeConceptsFor as coreDescribeConceptsFor
import com.walhsys.bookcore.search.describeEditDistance as coreDescribeEditDistance
import com.walhsys.bookcore.search.describeSearchApps as coreDescribeSearchApps
import com.walhsys.bookcore.search.describeSettingsIds as coreDescribeSettingsIds
import com.walhsys.bookcore.search.describeTokens as coreDescribeTokens

/**
 * v196 (Step 5.1): describe-it's CONCEPT LAYER moved to
 * the shared core (module search-rank —
 * ~/workspace/ecosystem/shared-core/kotlin). What remains
 * in this file is the Launcher's adapter + its own
 * catalogue:
 *
 *  - one-line forwarders for the concept functions the
 *    rest of this app (and its tests) call by their
 *    historical names — the logic lives in the core now;
 *  - [describeSearchApps]: maps AppEntry -> the core's
 *    DescribeCandidate and the core's matches back to
 *    AppEntry, preserving entry identity per package
 *    (multi-profile duplicates keep their own entries);
 *  - [DescribeLearning]: the storage adapter for learned
 *    describe choices (SharedPreferences — storage is an
 *    adapter concern, plan §1.3);
 *  - the deep-settings catalogue + ranker: this app's
 *    OWN index of Android Settings intents and Boo(k)
 *    settings leaves. Per-app catalogues stay per-app;
 *    they rank through the core's concept layer.
 *
 * Behaviour is pinned by the frozen golden vectors
 * (shared-core/kotlin/vectors/search-vectors.txt) plus
 * V146Test/V147Test, unchanged.
 */

/** The default (English) pack's concepts, from the core. */
val describeConcepts: List<DescribeConcept> =
    com.walhsys.bookcore.search.describeConcepts

fun describeTokens(query: String): List<String> =
    coreDescribeTokens(query)

fun describeConceptsFor(query: String):
        List<DescribeConcept> = coreDescribeConceptsFor(query)

fun describeEditDistance(a: String, b: String): Int =
    coreDescribeEditDistance(a, b)

/** Settings/action shortcuts a description points
 *  at, by concept id. Pure (core). */
fun describeSettingsIds(query: String): Set<String> =
    coreDescribeSettingsIds(query)

/** Category names a description points at. Pure (core). */
fun describeCategoryMatches(
        categories: List<String>,
        query: String): List<String> =
    coreDescribeCategoryMatches(categories, query)

data class DescribeMatch(
    val app: AppEntry,
    val concept: DescribeConcept,
    /** Lower = better, same scale as predictiveScore. */
    val score: Int)


/** Rank apps for a described need — the Launcher adapter
 *  over the core's describeSearchApps (v146/v147
 *  semantics, in the core since v196). Learned choices
 *  (concept -> package counts) lift the app the user
 *  picked last time for the same kind of need; live
 *  Intent boosts order equally-good matches;
 *  Don't-suggest/Not-now packages never surface. */
fun describeSearchApps(
        apps: List<AppEntry>, query: String,
        learned: Map<String, Int> = emptyMap(),
        intentBoosts: Map<String, Int> = emptyMap(),
        suppressed: Set<String> = emptySet()):
        List<DescribeMatch> {
    // Per-package queues preserve entry identity: if the
    // same package appears twice (multi-profile), each
    // core match takes the next entry for that package.
    val queues = apps.groupBy { it.packageName }
        .mapValues { ArrayDeque(it.value) }
    return coreDescribeSearchApps(
        apps.map { DescribeCandidate(
            it.packageName, it.label, it.category) },
        query, learned, intentBoosts, suppressed)
        .mapNotNull { m ->
            queues[m.candidate.packageName]
                ?.removeFirstOrNull()
                ?.let { DescribeMatch(it, m.concept, m.score) }
        }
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
