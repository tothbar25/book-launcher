package com.walhsys.foldduo

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

/**
 * v130 (Barney): export / import custom settings.
 *
 * Route chosen because it is the only 100%-proper one
 * available without accounts or secrets: the Android
 * Storage Access Framework document picker. The user
 * picks where the file lives — Google Drive, OneDrive,
 * Downloads, anywhere a documents provider offers —
 * and Boo(k) never sees a credential, never holds a
 * cloud token, and needs no new permission. A built-in
 * Drive/OneDrive sync would need OAuth client secrets
 * and Play verification for restricted scopes; the
 * picker gives the same cloud storage with none of
 * that, and the file is the user's to keep.
 *
 * What travels: settings, layout (pages, folders, dock,
 * grids), categories and overrides, hidden/locked app
 * lists, Discover sources/interests chosen by hand.
 * What never travels: the hidden-apps PIN (salt/hash,
 * fails, lockout), learned behaviour (launch counts,
 * recents, topic affinities, interest inbox, the
 * Intent Engine profile/feedback/pause), device
 * geometry (capsule/dock measured frames), pending
 * widget binds, and placed widgets themselves —
 * appWidgetIds are issued by one phone's widget host
 * and are meaningless on another, so widgets are
 * re-added by hand after an import. Search history
 * (separate prefs file) is not exported either.
 *
 * v136 hardening: the old exclusion list is flipped to
 * an ALLOWLIST. Every pref key in the "foldduo" file
 * is classified below; only EXPORT keys may leave or
 * enter, and an unknown key (a future feature that
 * forgot to classify, or a crafted file) is dropped
 * on both export and import. The file stays format 1
 * with one optional top-level field ("widgets", a
 * placeholder manifest with no appWidgetId), so
 * v130–v135 builds still read new files (they ignore
 * the extra field) and this build still reads theirs.
 * Import is selective: the user picks which sections
 * to apply; unselected sections stay untouched.
 */
const val BACKUP_FORMAT = 1
const val BACKUP_MAX_BYTES = 2_000_000
const val BACKUP_MAX_KEYS = 600
const val BACKUP_MAX_STRING = 200_000
const val BACKUP_MAX_WIDGETS = 200

/**
 * Classification of every known "foldduo" pref key.
 *
 * Audit method (v136, redo when adding a pref):
 *  1. grep every main source for literal first
 *     arguments of get/put/remove/contains on
 *     SharedPreferences (Prefs in MainActivity.kt is
 *     the bulk; also Apps, Island, AppLock,
 *     AppInventory, UserCategories, IconStyles,
 *     IntentStore, Tutorial, SafeActivity).
 *  2. Resolve constant keys (IntentStore *_KEY,
 *     CrashGuard orbit* legacy keys) and the
 *     PrefsGuard type sets in SafeActivity.kt, which
 *     name legacy keys no live code reads any more
 *     (islandOverlay, bbcWeatherLocationId*).
 *  3. Resolve dynamic families: pinnedKey() /
 *     widgetsKey() in Prefs return the four
 *     layout-suffixed pinnedApps/placedWidgets
 *     keys; there are no other templated pref keys
 *     (category/app overrides are values inside
 *     categoryOverridesV63, not keys).
 *  4. V136ExportTest re-runs that literal scan over
 *     the sources and fails if any scanned key is
 *     unclassified, so a new pref cannot silently
 *     become exportable — classify it here first.
 *
 * EXPORT = portable user choice. LEARNED = behaviour
 * learned on this phone. SECRET = PIN material and
 * lockout. GEOMETRY = device-measured frames.
 * DEVICE = transient/device state (widget ids,
 * pending binds, wizard/tutorial progress, crash
 * state). Only EXPORT travels.
 */
enum class BackupKeyClass {
    EXPORT, LEARNED, SECRET, GEOMETRY, DEVICE
}

/** User-facing import sections; every EXPORT key
 *  belongs to exactly one. */
enum class BackupSection {
    APPEARANCE, HOME_LAYOUT, DOCK_TASKBAR,
    LIBRARY_CATEGORIES, HIDDEN_LOCKED,
    DISCOVER_FEEDS, GESTURES_CAPSULE_SEARCH,
    LANGUAGE_LEARNING
}

/** Allowlist: EXPORT key -> its import section. */
val BACKUP_EXPORT_KEYS: Map<String, BackupSection> =
    mapOf(
    // Appearance and icons.
    "appearanceExplicitV16" to BackupSection.APPEARANCE,
    "backgroundTintV70" to BackupSection.APPEARANCE,
    "bbcWeatherLocationId" to BackupSection.APPEARANCE,
    "bbcWeatherLocationIdV34" to BackupSection.APPEARANCE,
    "bookDivider" to BackupSection.APPEARANCE,
    "bookDividerStyle" to BackupSection.APPEARANCE,
    "bookDividerV23" to BackupSection.APPEARANCE,
    "clockStyle" to BackupSection.APPEARANCE,
    "colourSchemeV10" to BackupSection.APPEARANCE,
    "elementDarkness" to BackupSection.APPEARANCE,
    // v215 theme parity (Appearance › Theme).
    "themeModeV215" to BackupSection.APPEARANCE,
    "largeTextV215" to BackupSection.APPEARANCE,
    "reduceMotionV215" to BackupSection.APPEARANCE,
    "reduceTransparencyV215" to BackupSection.APPEARANCE,
    "iconPackPackageV54" to BackupSection.APPEARANCE,
    "iconScopeV55" to BackupSection.APPEARANCE,
    "iconShapeV58" to BackupSection.APPEARANCE,
    "iconStyleV54" to BackupSection.APPEARANCE,
    "materialYouModeV54" to BackupSection.APPEARANCE,
    "materialYouPaletteV54" to BackupSection.APPEARANCE,
    "notificationDotStyle" to BackupSection.APPEARANCE,
    "searchButtonStyle" to BackupSection.APPEARANCE,
    "showClock" to BackupSection.APPEARANCE,
    "showGlance" to BackupSection.APPEARANCE,
    "showLabels" to BackupSection.APPEARANCE,
    "showWeather" to BackupSection.APPEARANCE,
    "useWallpaperV7" to BackupSection.APPEARANCE,
    "wallpaperTarget" to BackupSection.APPEARANCE,
    // Home screen and layout (pinned apps/folders;
    // placed widgets themselves never travel — see
    // the placeholder manifest below).
    "appFoldersV15" to BackupSection.HOME_LAYOUT,
    "bookMode" to BackupSection.HOME_LAYOUT,
    "bottomDockGridSizeV46" to BackupSection.HOME_LAYOUT,
    "clockPageV54" to BackupSection.HOME_LAYOUT,
    "clockRowV54" to BackupSection.HOME_LAYOUT,
    "fullLandscapeGridSizeV46" to
        BackupSection.HOME_LAYOUT,
    "fullPortraitGridSizeV46" to
        BackupSection.HOME_LAYOUT,
    "gridSizeV9" to BackupSection.HOME_LAYOUT,
    "pinnedApps" to BackupSection.HOME_LAYOUT,
    "pinnedAppsBottomDock" to BackupSection.HOME_LAYOUT,
    "pinnedAppsFullLandscape" to
        BackupSection.HOME_LAYOUT,
    "pinnedAppsFullPortrait" to
        BackupSection.HOME_LAYOUT,
    "userPageCount" to BackupSection.HOME_LAYOUT,
    // Dock and taskbar (biases are the user's chosen
    // dock position, a portable ratio — unlike the
    // measured dockCentreDp frames, GEOMETRY below).
    "dockAppsV11" to BackupSection.DOCK_TASKBAR,
    "dockCentreBias" to BackupSection.DOCK_TASKBAR,
    "dockFrameless" to BackupSection.DOCK_TASKBAR,
    "dockOnRight" to BackupSection.DOCK_TASKBAR,
    "dockPosition" to BackupSection.DOCK_TASKBAR,
    "dockRecents" to BackupSection.DOCK_TASKBAR,
    "dockSizeV14" to BackupSection.DOCK_TASKBAR,
    "dockSmartFill" to BackupSection.DOCK_TASKBAR,
    "sideDockBias" to BackupSection.DOCK_TASKBAR,
    "taskbarEnabled" to BackupSection.DOCK_TASKBAR,
    "taskbarHandleEdge" to BackupSection.DOCK_TASKBAR,
    "taskbarHandleOffsetDp" to
        BackupSection.DOCK_TASKBAR,
    "taskbarHandleOpacity" to BackupSection.DOCK_TASKBAR,
    "taskbarHandleSize" to BackupSection.DOCK_TASKBAR,
    "taskbarHandleTapOnly" to BackupSection.DOCK_TASKBAR,
    "taskbarScreens" to BackupSection.DOCK_TASKBAR,
    "taskbarSideSwipeOnly" to BackupSection.DOCK_TASKBAR,
    "taskbarSummon" to BackupSection.DOCK_TASKBAR,
    "foldPostureAvoid" to BackupSection.DOCK_TASKBAR,
    // App library and categories.
    "categoryOrder" to BackupSection.LIBRARY_CATEGORIES,
    "categoryOrderSort" to
        BackupSection.LIBRARY_CATEGORIES,
    "categoryOverridesV63" to
        BackupSection.LIBRARY_CATEGORIES,
    "categorySort" to BackupSection.LIBRARY_CATEGORIES,
    "customCategoriesV63" to
        BackupSection.LIBRARY_CATEGORIES,
    "showHiddenCategory" to
        BackupSection.LIBRARY_CATEGORIES,
    "showHiddenInEdit" to
        BackupSection.LIBRARY_CATEGORIES,
    // Hidden and locked apps (the lists travel; the
    // PIN that guards them never does).
    "appLockGraceV58" to BackupSection.HIDDEN_LOCKED,
    "hiddenApps" to BackupSection.HIDDEN_LOCKED,
    "hiddenBiometric" to BackupSection.HIDDEN_LOCKED,
    "hiddenLockMode" to BackupSection.HIDDEN_LOCKED,
    "lockedAppsV58" to BackupSection.HIDDEN_LOCKED,
    // Discover and feeds (hand-chosen sources,
    // countries, subs and explicit interests travel;
    // learned affinity/inbox do not).
    "customFeedsV58" to BackupSection.DISCOVER_FEEDS,
    "discoverPageV3" to BackupSection.DISCOVER_FEEDS,
    "discoverSourceV5" to BackupSection.DISCOVER_FEEDS,
    "entertainmentRedditOn" to
        BackupSection.DISCOVER_FEEDS,
    "entertainmentYoutubeOn" to
        BackupSection.DISCOVER_FEEDS,
    "explicitInterests" to BackupSection.DISCOVER_FEEDS,
    "hiddenNewsSources" to BackupSection.DISCOVER_FEEDS,
    "leftPageModeV11" to BackupSection.DISCOVER_FEEDS,
    "newsCountriesV11" to BackupSection.DISCOVER_FEEDS,
    "newsSourceV11" to BackupSection.DISCOVER_FEEDS,
    "newsSourcesV11" to BackupSection.DISCOVER_FEEDS,
    "socialRedditSubs" to BackupSection.DISCOVER_FEEDS,
    "socialYoutubeChannels" to
        BackupSection.DISCOVER_FEEDS,
    // Gestures, capsule and search.
    "aiAssistant" to
        BackupSection.GESTURES_CAPSULE_SEARCH,
    "capsuleAutoExpand" to
        BackupSection.GESTURES_CAPSULE_SEARCH,
    "doubleTap" to BackupSection.GESTURES_CAPSULE_SEARCH,
    "editGesture" to
        BackupSection.GESTURES_CAPSULE_SEARCH,
    "hapticFeedback" to
        BackupSection.GESTURES_CAPSULE_SEARCH,
    "hapticIntensity" to
        BackupSection.GESTURES_CAPSULE_SEARCH,
    "islandOn" to BackupSection.GESTURES_CAPSULE_SEARCH,
    "islandOverlay" to
        BackupSection.GESTURES_CAPSULE_SEARCH,
    "islandOverlayV35" to
        BackupSection.GESTURES_CAPSULE_SEARCH,
    "pancakeLongPress" to
        BackupSection.GESTURES_CAPSULE_SEARCH,
    "searchProviderV58" to
        BackupSection.GESTURES_CAPSULE_SEARCH,
    // v216: Intent Search fan-out choices.
    "intentSearchEnabledV216" to
        BackupSection.GESTURES_CAPSULE_SEARCH,
    "intentSearchOptInsV216" to
        BackupSection.GESTURES_CAPSULE_SEARCH,
    "swipeDown" to BackupSection.GESTURES_CAPSULE_SEARCH,
    "swipeUp" to BackupSection.GESTURES_CAPSULE_SEARCH,
    // Language and learning choices (the toggles and
    // Intent Engine choices travel; what was learned
    // under them does not).
    "intentEngineEnabled" to
        BackupSection.LANGUAGE_LEARNING,
    "intentSensitivity" to
        BackupSection.LANGUAGE_LEARNING,
    "intentShowReasons" to
        BackupSection.LANGUAGE_LEARNING,
    "intentCapsuleEnabled" to
        BackupSection.LANGUAGE_LEARNING,
    "languageChoiceV58" to
        BackupSection.LANGUAGE_LEARNING,
    "learnFromCalendar" to
        BackupSection.LANGUAGE_LEARNING,
    "learnFromInstalled" to
        BackupSection.LANGUAGE_LEARNING,
    "learnFromLocation" to
        BackupSection.LANGUAGE_LEARNING,
    "learnFromNotifications" to
        BackupSection.LANGUAGE_LEARNING,
    "learnFromSearch" to
        BackupSection.LANGUAGE_LEARNING,
    "learnFromUsage" to BackupSection.LANGUAGE_LEARNING,
    // v215 predictive search switch (the choice
    // travels; predictions and the profile do not).
    "predictiveSearchV215" to
        BackupSection.LANGUAGE_LEARNING)

val BACKUP_LEARNED_KEYS = setOf(
    "launchCounts", "launchHours", "recent",
    "recentPackages", "recentPackageTimes",
    "topicAffinity", "srcAffinity", "outsideInterests",
    "outsideInterestInbox", "lastLearnScanMs",
    "lastUsageLearnMs", "mixNewsScore",
    "mixEntertainmentScore",
    // Intent Engine learned profile/feedback and its
    // transient pause (explicit choices above travel).
    "intentProfileV132", "intentPausedUntil",
    // v215 shared-core learning (book_learning
    // prefs): the contribution snapshot and the
    // predictive scoreboard are learned state —
    // they travel via the Intent Network, never
    // via a settings backup.
    "ownSnapshotV215", "predictiveShownV215",
    "predictiveAcceptedV215",
    "predictiveDismissedV215")

val BACKUP_SECRET_KEYS = setOf(
    "hiddenPinHash", "hiddenPinSalt", "hiddenPinFails",
    "hiddenPinLockoutUntil",
    // v159 Intent Profile Keystore key alias: the
    // key itself never leaves the Keystore.
    "book_intent_profile_key")

val BACKUP_GEOMETRY_KEYS = setOf(
    "capsuleAnchorsPx", "capsuleFrames",
    "capsuleFrameTopDp", "capsuleFrameScreenWDp",
    "capsuleFrameScreenHDp", "dockFrameTopDp",
    "dockFrameBottomDp", "dockFrameScreenWDp",
    "dockFrameScreenHDp", "dockCentreDp",
    "dockCentreHeightDp", "dockCentreScreenWDp",
    "dockCentreScreenHDp")

val BACKUP_DEVICE_KEYS = setOf(
    // Placed widgets: appWidgetIds are per-device.
    "placedWidgets", "placedWidgetsBottomDock",
    "placedWidgetsFullLandscape",
    "placedWidgetsFullPortrait",
    // Pending widget bind, transient navigation and
    // one-off progress/prompt state.
    "pendingWidgetId", "pendingWidgetPage",
    "pendingWidgetProvider", "lastLogicalPage",
    "setupWizardStep", "setupWizardForce",
    "setupWizardDone", "tutorialStep",
    // v223 (S2): the cross-promo step's shown-once
    // flag is device state — a restored backup must
    // not resurrect (or pre-consume) the one showing.
    "crossPromoStepShownV223",
    "gesturePromptShown", "taskbarShowcaseSeen",
    // Legacy crash-guard keys (now in book_crash) and
    // the purged weather diagnostic.
    "orbitSafeMode", "orbitSafeModeVersion",
    "orbitLastCrashSummary", "weatherLinkDiagnosticV43",
    // v148 weather cache (weather_cache prefs):
    // last weather + coarse coords, per-device,
    // never exported. v239: these six are the
    // LEGACY glance store — the migrated load
    // deletes them on sight (the precise pair
    // above all), so the names stay classified
    // for exactly as long as the cleanup names
    // them.
    "weatherGlyph", "weatherLabel", "weatherTempC",
    "weatherFetchedAt", "weatherLat", "weatherLon",
    // v239 glance cache, core form (weather_cache
    // prefs): raw response + its cell + fetch
    // time, per-device, never exported.
    "weatherCoreJson", "weatherCoreCell",
    "weatherCoreFetchedAt",
    // v153 same-device sync (book_sync prefs):
    // identity peers, suggestion records, log head
    // and status are per-device, never exported.
    "syncEnabled", "syncAppAutoEnabled",
    "syncDeviceName", "syncPairedDevices",
    "syncBrowserRecords", "syncForeignRecords",
    "syncSuppressedHosts", "syncNotNowHosts",
    "syncAppLastPublishHash", "syncAppLastStatus",
    "syncAppLastAt", "syncAppRejectLog",
    "syncLogSeq", "syncLogHead",
    "syncShareLauncher", "syncReceiveBrowsing",
    // v156 wipe epoch guard + status (book_sync).
    "syncWipeEpochs", "syncWipeStatus",
    "syncJoinBackoff",
    // v159 Intent Profile ciphertext + toggle,
    // sibling link status, revocation guard
    // (book_sync): per-device, never exported. The
    // profile re-syncs encrypted from Vault instead.
    "syncProfileCipher", "syncProfileUpdatedAt",
    "syncReceiveProfile", "syncSiblingLink",
    "syncRevokedRecords",
    // v228 fleet-security evidence + surfacing
    // bookkeeping and rendezvous state (book_sync):
    // per-device, never exported — the evidence is
    // this device's verified history, the endpoints
    // are this device's network view.
    "syncFleetEvidence", "syncFleetNoticeSeen",
    "syncPeerEndpoints", "syncRendezvousStatus",
    "syncRendezvousPosted", "syncFleetIntegrity",
    // v230 Slice 2 (book_sync): this device's
    // persisted copy of the fleet's explicit
    // feedback (the acts travel as signed log
    // updates, not in backups) and the Intent
    // Search cooldown deadlines — operational
    // per-device state, never exported.
    "syncFeedbackUpdates", "syncSearchCooldowns",
    // v232 PlaceCard (book_sync): the held binding
    // updates (the acts travel as signed log
    // updates), the trigger, the usage map, the
    // registered set, the capability signal and the
    // master switch — per-device operational state,
    // never exported. v236 adds the last reconcile
    // outcome (the same class: device-local
    // operational state, never exported).
    "syncPlaceCardUpdates", "syncPlaceCardTrigger",
    "syncPlaceCardUsage", "syncPlaceCardSignal",
    "syncPlaceCardRegistered", "syncPlaceCardEnabled",
    "syncPlaceCardReconcileOutcome",
    // v237 (S-PERF-3): the sync discovery cert
    // cache — verified sibling signing-cert
    // hashes keyed by versionCode. Per-device
    // operational state (a cache of public
    // certificates, re-derivable at any time),
    // never exported.
    "syncCertCache",
    // v238 (S-WEATHER-ADAPTER): the WeatherCore
    // adapter's state — the toggle (foldduo
    // prefs; a per-device opt-in for the one
    // source whose data leaves the device, the
    // syncPlaceCardEnabled precedent) and the
    // adapter store (weather_core prefs: the
    // chosen place + its cell, the cached
    // forecast, the fetch-attempt facts, the
    // first-use day marker). The forecast is
    // device-local derived context and the
    // core gives it no sync record form, so
    // none of it exports or syncs.
    "weatherEnabled",
    "weatherCorePlaceName", "weatherCorePlaceKind",
    "weatherCorePlaceCell", "weatherCoreCacheJson",
    "weatherCoreCacheCell", "weatherCoreCacheFetchedAt",
    "weatherCoreLastAttemptAt",
    "weatherCoreLastAttemptFailed",
    "weatherCoreFirstUseDayStart",
    // v160 one-truth link-state build stamp.
    "syncLinkVersion",
    // v157 gesture stats (gesture_stats prefs):
    // opt-in aggregate counts, on-device only,
    // never exported or synced.
    "optIn", "counts",
    // v215: the learning origin id (book_learning
    // prefs) and the adopted search-provider
    // default + publish stamp (per-device
    // derivations, never exported).
    "originIdV215", "adoptedSearchProviderV215",
    "adoptedSearchProviderFromV215",
    "searchProviderPublishedAtV215",
    // v216: the crash-time ring (book_crash prefs)
    // and the §15 / rule-10 sync state (book_sync
    // prefs): per-origin contact, pending epochs,
    // the wipe status record, applied/declined/
    // undone epoch ids, the fleet recovery id and
    // the undo copy — all per-device state, never
    // exported.
    "orbitCrashTimes",
    "syncLastContactByOrigin", "syncPendingWipeEpochs",
    "syncWipeEvents", "syncAppliedWipeEpochs",
    "syncDeclinedWipeEpochs", "syncUndoneWipeEpochs",
    "syncFleetRecoveryId", "syncUndoCopyRecord",
    "syncUndoCopyHolder", "syncUndoCopyLandedAt")

/** Every exact key this build knows about. */
val BACKUP_KNOWN_KEYS: Set<String> =
    BACKUP_EXPORT_KEYS.keys + BACKUP_LEARNED_KEYS +
        BACKUP_SECRET_KEYS + BACKUP_GEOMETRY_KEYS +
        BACKUP_DEVICE_KEYS

/** Kept for callers/tests written against v130: the
 *  exact keys that must never travel. Unknown keys
 *  are refused too — see [classifyBackupKey]. */
val BACKUP_EXCLUDED_KEYS: Set<String> =
    BACKUP_LEARNED_KEYS + BACKUP_SECRET_KEYS +
        BACKUP_GEOMETRY_KEYS + BACKUP_DEVICE_KEYS

/** Families refused wholesale even for future
 *  suffixes: a new PIN or learned-profile key must
 *  never become exportable by accident. */
val BACKUP_EXCLUDED_PREFIXES = listOf(
    "placedWidgets", "hiddenPin", "intentProfile")

/**
 * Classify [key], or null if unknown. Unknown keys
 * are dropped on export and ignored on import.
 * Dynamic families are explicit patterns only:
 * hiddenPin* is always SECRET and intentProfile*
 * always LEARNED; placedWidgets* is DEVICE only for
 * the four known layout suffixes — a new layout must
 * be classified here deliberately.
 */
fun classifyBackupKey(key: String): BackupKeyClass? {
    if (key.isEmpty() || key.length > 80 ||
        !key.all { it.isLetterOrDigit() || it == '_' })
        return null
    if (key in BACKUP_EXPORT_KEYS)
        return BackupKeyClass.EXPORT
    if (key in BACKUP_SECRET_KEYS ||
        (key.startsWith("hiddenPin") &&
            key.length > "hiddenPin".length))
        return BackupKeyClass.SECRET
    if (key in BACKUP_LEARNED_KEYS ||
        key.startsWith("intentProfile"))
        return BackupKeyClass.LEARNED
    if (key in BACKUP_GEOMETRY_KEYS)
        return BackupKeyClass.GEOMETRY
    if (key in BACKUP_DEVICE_KEYS)
        return BackupKeyClass.DEVICE
    return null
}

/** True only for allowlisted EXPORT keys. */
fun backupKeyAllowed(key: String): Boolean =
    classifyBackupKey(key) == BackupKeyClass.EXPORT

/** Import section of an EXPORT key, else null. */
fun sectionForKey(key: String): BackupSection? =
    BACKUP_EXPORT_KEYS[key]

/** Typed value so Int/Float/Long survive exactly. */
sealed class BackupValue {
    data class Bool(val v: Boolean) : BackupValue()
    data class IntV(val v: Int) : BackupValue()
    data class LongV(val v: Long) : BackupValue()
    data class FloatV(val v: Float) : BackupValue()
    data class Str(val v: String) : BackupValue()
    data class StrSet(val v: Set<String>) : BackupValue()
}

fun backupValueOf(raw: Any?): BackupValue? = when (raw) {
    is Boolean -> BackupValue.Bool(raw)
    is Int -> BackupValue.IntV(raw)
    is Long -> BackupValue.LongV(raw)
    is Float -> if (raw.isFinite()) BackupValue.FloatV(raw)
        else null
    is String -> if (raw.length <= BACKUP_MAX_STRING)
        BackupValue.Str(raw) else null
    is Set<*> -> {
        val strs = raw.filterIsInstance<String>()
        if (strs.size == raw.size && strs.size <= 2000 &&
            strs.all { it.length <= 500 })
            BackupValue.StrSet(strs.toSet()) else null
    }
    else -> null
}

/**
 * One placed widget, as a re-add-by-hand placeholder.
 * The stored placedWidgets* value encodes only
 * page|appWidgetId|cols|rows|col|row|scale|squircle|
 * nativeCols|nativeRows (HomeData.parseWidgets) — no
 * provider. [provider] is resolved at export time
 * from the widget host and is null when it cannot be
 * (pure encode, widget app gone). The appWidgetId
 * itself is NEVER serialised.
 */
data class WidgetPlaceholder(
    val layout: String,
    val provider: String?,
    val page: Int,
    val col: Int,
    val row: Int,
    val cols: Int,
    val rows: Int,
    val scalePct: Int = 100,
    val squircle: Boolean = false,
    val nativeCols: Int = 0,
    val nativeRows: Int = 0)

/** Placed-widgets pref key -> manifest layout name. */
val BACKUP_WIDGET_LAYOUTS = linkedMapOf(
    "placedWidgets" to "book",
    "placedWidgetsFullLandscape" to "fullLandscape",
    "placedWidgetsFullPortrait" to "fullPortrait",
    "placedWidgetsBottomDock" to "bottomDock")

/**
 * Derive the placeholder manifest from prefs.
 * [providers] maps this phone's appWidgetId to its
 * provider component (flattened); it is used only to
 * label placeholders and never written to the file.
 */
fun widgetPlaceholdersFromPrefs(
    all: Map<String, *>,
    providers: Map<Int, String> = emptyMap()
): List<WidgetPlaceholder> {
    val out = mutableListOf<WidgetPlaceholder>()
    for ((key, layout) in BACKUP_WIDGET_LAYOUTS) {
        val raw = all[key] as? String ?: continue
        for (w in parseWidgets(raw)) {
            if (out.size >= BACKUP_MAX_WIDGETS) return out
            out += WidgetPlaceholder(
                layout = layout,
                provider = providers[w.widgetId]
                    ?.takeIf { validWidgetProvider(it) },
                page = w.page, col = w.col, row = w.row,
                cols = w.cols, rows = w.rows,
                scalePct = w.scalePct,
                squircle = w.squircle,
                nativeCols = w.nativeCols,
                nativeRows = w.nativeRows)
        }
    }
    return out
}

fun validWidgetProvider(s: String): Boolean =
    s.length in 1..200 && s.all {
        it.isLetterOrDigit() || it in "_./$" }

private fun jsonEscape(s: String): String {
    val b = StringBuilder(s.length + 8)
    for (c in s) when (c) {
        '"' -> b.append("\\\"")
        '\\' -> b.append("\\\\")
        '\n' -> b.append("\\n")
        '\r' -> b.append("\\r")
        '\t' -> b.append("\\t")
        '\b' -> b.append("\\b")
        '\u000C' -> b.append("\\f")
        else -> if (c < ' ')
            b.append("\\u%04x".format(c.code)) else b.append(c)
    }
    return b.toString()
}

/**
 * Serialise the allowlisted subset of [all] prefs,
 * plus the widget placeholder manifest. Format stays
 * 1: older builds ignore the extra "widgets" field.
 * [widgetProviders] only labels placeholders (see
 * [widgetPlaceholdersFromPrefs]); ids never serialise.
 */
fun encodeBackup(all: Map<String, *>,
                 versionCode: Int,
                 exportedAtMs: Long,
                 widgetProviders: Map<Int, String> =
                     emptyMap()): String {
    val entries = all.entries
        .filter { backupKeyAllowed(it.key) }
        .mapNotNull { e -> backupValueOf(e.value)
            ?.let { e.key to it } }
        .sortedBy { it.first }
    val b = StringBuilder()
    b.append("{\"app\":\"book-launcher\",\"format\":")
    b.append(BACKUP_FORMAT)
    b.append(",\"versionCode\":").append(versionCode)
    b.append(",\"exportedAt\":").append(exportedAtMs)
    b.append(",\"prefs\":{")
    entries.forEachIndexed { i, (key, v) ->
        if (i > 0) b.append(',')
        b.append('"').append(jsonEscape(key)).append("\":")
        when (v) {
            is BackupValue.Bool ->
                b.append("{\"t\":\"b\",\"v\":").append(v.v)
                    .append('}')
            is BackupValue.IntV ->
                b.append("{\"t\":\"i\",\"v\":").append(v.v)
                    .append('}')
            is BackupValue.LongV ->
                b.append("{\"t\":\"l\",\"v\":").append(v.v)
                    .append('}')
            is BackupValue.FloatV ->
                b.append("{\"t\":\"f\",\"v\":").append(v.v)
                    .append('}')
            is BackupValue.Str ->
                b.append("{\"t\":\"s\",\"v\":\"")
                    .append(jsonEscape(v.v)).append("\"}")
            is BackupValue.StrSet -> {
                b.append("{\"t\":\"ss\",\"v\":[")
                v.v.sorted().forEachIndexed { j, s ->
                    if (j > 0) b.append(',')
                    b.append('"').append(jsonEscape(s))
                        .append('"')
                }
                b.append("]}")
            }
        }
    }
    b.append("},\"widgets\":[")
    widgetPlaceholdersFromPrefs(all, widgetProviders)
        .forEachIndexed { i, w ->
            if (i > 0) b.append(',')
            b.append("{\"layout\":\"")
                .append(jsonEscape(w.layout)).append('"')
            if (w.provider != null) b.append(
                ",\"provider\":\"")
                .append(jsonEscape(w.provider)).append('"')
            b.append(",\"page\":").append(w.page)
            b.append(",\"col\":").append(w.col)
            b.append(",\"row\":").append(w.row)
            b.append(",\"cols\":").append(w.cols)
            b.append(",\"rows\":").append(w.rows)
            b.append(",\"scalePct\":").append(w.scalePct)
            b.append(",\"squircle\":").append(w.squircle)
            b.append(",\"nativeCols\":").append(w.nativeCols)
            b.append(",\"nativeRows\":").append(w.nativeRows)
            b.append('}')
        }
    b.append("]}")
    return b.toString()
}

/** Minimal strict JSON parser (objects, arrays, strings,
 *  numbers, booleans, null) — no new dependency, and
 *  unit-testable off-device unlike org.json stubs. */
class BackupJsonParser(private val text: String) {
    private var pos = 0
    private fun fail(): Nothing =
        throw IllegalArgumentException("bad json @$pos")
    private fun ws() {
        while (pos < text.length && text[pos] in " \t\n\r")
            pos++
    }
    private fun peek(): Char {
        ws(); if (pos >= text.length) fail()
        return text[pos]
    }
    fun parse(): Any? {
        val v = value(); ws()
        if (pos != text.length) fail()
        return v
    }
    private fun value(): Any? = when (peek()) {
        '{' -> obj()
        '[' -> arr()
        '"' -> string()
        't' -> lit("true", true)
        'f' -> lit("false", false)
        'n' -> lit("null", null)
        else -> number()
    }
    private fun lit(word: String, v: Any?): Any? {
        if (!text.startsWith(word, pos)) fail()
        pos += word.length; return v
    }
    private fun obj(): Map<String, Any?> {
        pos++; val out = LinkedHashMap<String, Any?>()
        if (peek() == '}') { pos++; return out }
        while (true) {
            if (peek() != '"') fail()
            val key = string()
            if (peek() != ':') fail(); pos++
            out[key] = value()
            when (peek()) {
                ',' -> pos++
                '}' -> { pos++; return out }
                else -> fail()
            }
        }
    }
    private fun arr(): List<Any?> {
        pos++; val out = mutableListOf<Any?>()
        if (peek() == ']') { pos++; return out }
        while (true) {
            out += value()
            when (peek()) {
                ',' -> pos++
                ']' -> { pos++; return out }
                else -> fail()
            }
        }
    }
    private fun string(): String {
        pos++; val b = StringBuilder()
        while (true) {
            if (pos >= text.length) fail()
            val c = text[pos++]
            when (c) {
                '"' -> return b.toString()
                '\\' -> {
                    if (pos >= text.length) fail()
                    when (val e = text[pos++]) {
                        '"' -> b.append('"')
                        '\\' -> b.append('\\')
                        '/' -> b.append('/')
                        'n' -> b.append('\n')
                        'r' -> b.append('\r')
                        't' -> b.append('\t')
                        'b' -> b.append('\b')
                        'f' -> b.append('\u000C')
                        'u' -> {
                            if (pos + 4 > text.length) fail()
                            val hex = text.substring(pos,
                                pos + 4)
                            val code = hex.toIntOrNull(16)
                                ?: fail()
                            pos += 4
                            b.append(code.toChar())
                        }
                        else -> fail()
                    }
                }
                else -> {
                    if (c < ' ') fail()
                    b.append(c)
                }
            }
        }
    }
    private fun number(): Any {
        val start = pos
        if (pos < text.length && text[pos] == '-') pos++
        var digits = 0
        while (pos < text.length && text[pos].isDigit()) {
            pos++; digits++
        }
        var isFloat = false
        if (pos < text.length && text[pos] == '.') {
            isFloat = true; pos++
            var frac = 0
            while (pos < text.length &&
                text[pos].isDigit()) { pos++; frac++ }
            if (frac == 0) fail()
        }
        if (pos < text.length && text[pos] in "eE") {
            isFloat = true; pos++
            if (pos < text.length && text[pos] in "+-") pos++
            var exp = 0
            while (pos < text.length &&
                text[pos].isDigit()) { pos++; exp++ }
            if (exp == 0) fail()
        }
        if (digits == 0) fail()
        val raw = text.substring(start, pos)
        return if (isFloat) raw.toDoubleOrNull() ?: fail()
        else raw.toLongOrNull() ?: fail()
    }
}


data class ParsedBackup(
    val versionCode: Int,
    val exportedAtMs: Long,
    val prefs: Map<String, BackupValue>,
    /** Placeholder manifest only — never applied. */
    val widgets: List<WidgetPlaceholder> = emptyList())

/** Sections present in [backup], with key counts,
 *  in section order. */
fun backupSectionCounts(
    backup: ParsedBackup
): Map<BackupSection, Int> {
    val counts = linkedMapOf<BackupSection, Int>()
    for (section in BackupSection.values()) {
        val n = backup.prefs.keys.count {
            sectionForKey(it) == section }
        if (n > 0) counts[section] = n
    }
    return counts
}

/**
 * The part of [backup] the user chose to import.
 * The widget manifest travels with the home-layout
 * section (it describes that layout); it is shown,
 * never applied.
 */
fun filterBackup(backup: ParsedBackup,
                 selectedSections: Set<BackupSection>
): ParsedBackup = ParsedBackup(
    backup.versionCode, backup.exportedAtMs,
    backup.prefs.filterKeys {
        sectionForKey(it) in selectedSections },
    if (BackupSection.HOME_LAYOUT in selectedSections)
        backup.widgets else emptyList())

/** Existing keys a selective import may remove:
 *  only EXPORT keys in a selected section. Learned,
 *  secret, geometry, device and unselected-section
 *  keys are never touched. */
fun backupKeysToReplace(
    existingKeys: Set<String>,
    selectedSections: Set<BackupSection>
): Set<String> = existingKeys.filter {
    sectionForKey(it) in selectedSections }.toSet()

private fun decodeWidgetPlaceholders(
    raw: Any?
): List<WidgetPlaceholder> {
    val list = raw as? List<*> ?: return emptyList()
    val layouts = BACKUP_WIDGET_LAYOUTS.values.toSet()
    fun intIn(m: Map<*, *>, k: String,
              range: IntRange, default: Int): Int? {
        val v = m[k] ?: return default
        val n = (v as? Number)?.toInt() ?: return null
        return if (n in range) n else null
    }
    val out = mutableListOf<WidgetPlaceholder>()
    for (item in list) {
        if (out.size >= BACKUP_MAX_WIDGETS) break
        val m = item as? Map<*, *> ?: continue
        val layout = m["layout"] as? String ?: continue
        if (layout !in layouts) continue
        val page = intIn(m, "page", -2..16, 0) ?: continue
        val col = intIn(m, "col", -1..32, -1) ?: continue
        val row = intIn(m, "row", -1..32, -1) ?: continue
        val cols = intIn(m, "cols", 1..12, 4) ?: continue
        val rows = intIn(m, "rows", 1..12, 2) ?: continue
        val scale = intIn(m, "scalePct", 50..200, 100)
            ?: continue
        val nativeCols = intIn(m, "nativeCols", 0..12, 0)
            ?: continue
        val nativeRows = intIn(m, "nativeRows", 0..12, 0)
            ?: continue
        val provider = (m["provider"] as? String)
            ?.takeIf { validWidgetProvider(it) }
        out += WidgetPlaceholder(layout, provider, page,
            col, row, cols, rows, scale,
            m["squircle"] == true, nativeCols, nativeRows)
    }
    return out
}

/** Validate a backup file's text. Returns null for
 *  anything that is not a well-formed Boo(k) backup of
 *  a format this build understands. Non-allowlisted
 *  keys in a crafted (or newer) file are dropped,
 *  never applied; unknown top-level fields are
 *  ignored. v130–v135 format-1 files (no "widgets")
 *  import exactly as before. */
fun decodeBackup(text: String): ParsedBackup? {
    if (text.length > BACKUP_MAX_BYTES) return null
    val root = try {
        BackupJsonParser(text).parse()
    } catch (e: Exception) { return null }
    val obj = root as? Map<*, *> ?: return null
    if (obj["app"] != "book-launcher") return null
    val format = (obj["format"] as? Number)?.toInt()
        ?: return null
    if (format < 1 || format > BACKUP_FORMAT) return null
    val prefsObj = obj["prefs"] as? Map<*, *> ?: return null
    if (prefsObj.size > BACKUP_MAX_KEYS) return null
    val out = LinkedHashMap<String, BackupValue>()
    for ((k, v) in prefsObj) {
        val key = k as? String ?: return null
        if (!backupKeyAllowed(key)) continue
        val entry = v as? Map<*, *> ?: return null
        val value: BackupValue = when (entry["t"]) {
            "b" -> BackupValue.Bool(
                entry["v"] as? Boolean ?: return null)
            "i" -> {
                val n = (entry["v"] as? Number)
                    ?: return null
                if (n.toLong() !in Int.MIN_VALUE.toLong()..
                    Int.MAX_VALUE.toLong()) return null
                BackupValue.IntV(n.toInt())
            }
            "l" -> BackupValue.LongV(
                (entry["v"] as? Number)?.toLong()
                    ?: return null)
            "f" -> {
                val d = (entry["v"] as? Number)?.toDouble()
                    ?: return null
                if (!d.isFinite()) return null
                BackupValue.FloatV(d.toFloat())
            }
            "s" -> {
                val s = entry["v"] as? String ?: return null
                if (s.length > BACKUP_MAX_STRING) return null
                BackupValue.Str(s)
            }
            "ss" -> {
                val list = entry["v"] as? List<*>
                    ?: return null
                if (list.size > 2000) return null
                val strs = list.map {
                    it as? String ?: return null }
                if (strs.any { it.length > 500 }) return null
                BackupValue.StrSet(strs.toSet())
            }
            else -> return null
        }
        out[key] = value
    }
    return ParsedBackup(
        (obj["versionCode"] as? Number)?.toInt() ?: 0,
        (obj["exportedAt"] as? Number)?.toLong() ?: 0L,
        out, decodeWidgetPlaceholders(obj["widgets"]))
}

private fun backupPrefs(context: Context) =
    context.getSharedPreferences("foldduo",
        Context.MODE_PRIVATE)

/** Resolve placed widget ids to provider components
 *  for the manifest labels. Ids stay on this phone. */
private fun widgetProviders(
    context: Context, all: Map<String, *>
): Map<Int, String> = try {
    val manager = AppWidgetManager.getInstance(context)
    val out = mutableMapOf<Int, String>()
    for (key in BACKUP_WIDGET_LAYOUTS.keys) {
        val raw = all[key] as? String ?: continue
        for (w in parseWidgets(raw)) {
            if (w.widgetId in out) continue
            val provider = manager
                .getAppWidgetInfo(w.widgetId)?.provider
            if (provider != null)
                out[w.widgetId] = provider.flattenToString()
        }
    }
    out
} catch (e: Exception) { emptyMap() }

fun exportBackupText(context: Context): String {
    val all = backupPrefs(context).all
    return encodeBackup(all, CURRENT_VERSION_CODE,
        System.currentTimeMillis(),
        widgetProviders(context, all))
}

private fun preImportFile(context: Context) =
    File(context.filesDir, "pre-import-backup.json")

fun hasPreImportBackup(context: Context): Boolean =
    try { preImportFile(context).let {
        it.isFile && it.length() in 1..BACKUP_MAX_BYTES } }
    catch (e: Exception) { false }

/**
 * Apply [backup]'s [selectedSections] (default: all).
 * Only existing EXPORT keys in a selected section are
 * removed/replaced; unselected sections and every
 * excluded key on this phone (PIN, learned data,
 * geometry, device state) are left exactly as they
 * are. The current settings are first saved
 * internally (full export) so the import can be
 * undone; undo defaults to all sections. Synchronous
 * commit: the caller restarts the process straight
 * after, and apply() could lose the write.
 */
fun applyBackup(context: Context,
                backup: ParsedBackup,
                selectedSections: Set<BackupSection> =
                    BackupSection.values().toSet()
): Boolean {
    if (selectedSections.isEmpty()) return false
    return try {
        preImportFile(context).writeText(
            exportBackupText(context))
        val filtered = filterBackup(backup,
            selectedSections)
        val sp = backupPrefs(context)
        val edit = sp.edit()
        for (key in backupKeysToReplace(
                sp.all.keys, selectedSections))
            edit.remove(key)
        for ((key, v) in filtered.prefs) when (v) {
            is BackupValue.Bool -> edit.putBoolean(key, v.v)
            is BackupValue.IntV -> edit.putInt(key, v.v)
            is BackupValue.LongV -> edit.putLong(key, v.v)
            is BackupValue.FloatV -> edit.putFloat(key, v.v)
            is BackupValue.Str -> edit.putString(key, v.v)
            is BackupValue.StrSet ->
                edit.putStringSet(key, v.v)
        }
        // An imported setup is a finished setup: never
        // drop the user into the wizard after a restore.
        edit.putBoolean("setupWizardDone", true)
        edit.putBoolean("setupWizardForce", false)
        edit.commit()
    } catch (e: Exception) { false }
}

fun readBackupFrom(context: Context,
                   uri: Uri): ParsedBackup? = try {
    context.contentResolver.openInputStream(uri)?.use {
        val bytes = it.readBytes()
        if (bytes.size > BACKUP_MAX_BYTES) null
        else decodeBackup(String(bytes, Charsets.UTF_8))
    }
} catch (e: Exception) { null }

fun readPreImportBackup(context: Context): ParsedBackup? =
    try {
        val f = preImportFile(context)
        if (!f.isFile || f.length() > BACKUP_MAX_BYTES)
            null
        else decodeBackup(f.readText())
    } catch (e: Exception) { null }

/** Restart into a clean process so every singleton
 *  (Prefs, capsule, taskbar) re-reads restored values. */
fun restartAfterImport(context: Context) {
    try {
        val intent = context.packageManager
            .getLaunchIntentForPackage(context.packageName)
        if (intent != null) {
            val restart = Intent.makeRestartActivityTask(
                intent.component)
            context.startActivity(restart)
        }
    } catch (e: Exception) { }
    Runtime.getRuntime().exit(0)
}

@Composable
private fun backupSectionLabel(
    section: BackupSection
): String = when (section) {
    BackupSection.APPEARANCE ->
        tr("Appearance and icons")
    BackupSection.HOME_LAYOUT ->
        tr("Home screen and layout")
    BackupSection.DOCK_TASKBAR ->
        tr("Dock and taskbar")
    BackupSection.LIBRARY_CATEGORIES ->
        tr("App library and categories")
    BackupSection.HIDDEN_LOCKED ->
        tr("Hidden and locked apps")
    BackupSection.DISCOVER_FEEDS ->
        tr("Discover and feeds")
    BackupSection.GESTURES_CAPSULE_SEARCH ->
        tr("Gestures, capsule and search")
    BackupSection.LANGUAGE_LEARNING ->
        tr("Language and learning choices")
}

/** Settings › Privacy & learning › Your data section. */
@Composable
fun BackupSettings() {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var status by remember { mutableStateOf<String?>(null) }
    var pending by remember {
        mutableStateOf<ParsedBackup?>(null) }
    var pendingIsUndo by remember { mutableStateOf(false) }
    var selectedSections by remember {
        mutableStateOf<Set<BackupSection>>(emptySet()) }
    var undoAvailable by remember {
        mutableStateOf(hasPreImportBackup(context)) }

    fun offerImport(backup: ParsedBackup, undo: Boolean) {
        status = null
        pendingIsUndo = undo
        // All sections present start selected, so a
        // plain import (and undo) restores everything.
        selectedSections =
            backupSectionCounts(backup).keys
        pending = backup
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument(
            "application/json")) { uri ->
        status = if (uri == null) null else try {
            context.contentResolver.openOutputStream(uri)
                ?.use { it.write(exportBackupText(context)
                    .toByteArray(Charsets.UTF_8)) }
                ?: throw IllegalStateException("no stream")
            tr("Settings exported.")
        } catch (e: Exception) {
            tr("Export failed. Try another location.")
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val parsed = readBackupFrom(context, uri)
            if (parsed == null) status = tr(
                "That file is not a Boo(k) settings backup.")
            else offerImport(parsed, undo = false)
        }
    }

    Spacer(Modifier.height(14.dp))
    Text(tr("Export / import settings"),
        color = theme.onSheet,
        fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
    Text(tr("Save your settings, layout and categories to a file, or restore them from one. The file picker can use Google Drive, OneDrive or this phone — Boo(k) never sees your account. Your PIN, learned behaviour and widgets are not included; widgets are re-added by hand after an import."),
        color = theme.onSheet.copy(alpha = .72f),
        fontSize = 13.sp, lineHeight = 19.sp,
        modifier = Modifier.padding(vertical = 6.dp))
    Text(tr("The export file is plain readable text. It contains your settings, layout and hidden/locked app lists, so keep it somewhere private. It also lists your widgets and where they were, so you can re-add them by hand."),
        color = theme.onSheet.copy(alpha = .72f),
        fontSize = 13.sp, lineHeight = 19.sp,
        modifier = Modifier.padding(bottom = 6.dp))
    Row {
        Button(onClick = {
            exportLauncher.launch("book-settings.json")
        }, shape = RoundedCornerShape(50)) {
            Text(tr("Export settings")) }
        Spacer(Modifier.padding(horizontal = 4.dp))
        OutlinedButton(onClick = {
            importLauncher.launch(arrayOf(
                "application/json", "text/plain", "*/*"))
        }, shape = RoundedCornerShape(50)) {
            Text(tr("Import settings"),
                color = theme.onSheet) }
    }
    if (undoAvailable) {
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = {
            val prev = readPreImportBackup(context)
            if (prev == null) status = tr(
                "That file is not a Boo(k) settings backup.")
            else offerImport(prev, undo = true)
        }, shape = RoundedCornerShape(50)) {
            Text(tr("Undo last import"),
                color = theme.onSheet) }
    }
    status?.let {
        Spacer(Modifier.height(8.dp))
        Text(it, color = theme.onSheet.copy(alpha = .85f),
            fontSize = 13.sp, lineHeight = 19.sp)
    }
    pending?.let { backup ->
        val counts = backupSectionCounts(backup)
        AlertDialog(
            onDismissRequest = { pending = null },
        containerColor = LocalDuoTheme.current.sheetSolid,
        titleContentColor = LocalDuoTheme.current.onSheet,
        textContentColor = LocalDuoTheme.current.onSheet,
        shape = RoundedCornerShape(28.dp),
            title = { Text(
                if (pendingIsUndo)
                    tr("Undo last import?")
                else tr("Import settings?")) },
            text = {
                Column(Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState())) {
                    Text(tr("This replaces your current settings, layout and categories with the ones in the file. Your PIN stays as it is on this phone. Boo(k) restarts to apply them, and you can undo the import afterwards in this section."))
                    Spacer(Modifier.height(8.dp))
                    Text(tr("Choose what to import. Sections you leave off stay exactly as they are on this phone."))
                    for ((section, count) in counts) {
                        val checked =
                            section in selectedSections
                        Row(
                            Modifier.clickable {
                                selectedSections =
                                    if (checked)
                                        selectedSections -
                                            section
                                    else selectedSections +
                                        section
                            },
                            verticalAlignment =
                                Alignment.CenterVertically) {
                            Checkbox(checked = checked,
                                onCheckedChange = { on ->
                                    selectedSections =
                                        if (on)
                                            selectedSections +
                                                section
                                        else selectedSections -
                                            section
                                })
                            Text(backupSectionLabel(section) +
                                " (" + count + ")")
                        }
                    }
                    if (selectedSections.isEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(tr("Select at least one section to import."))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(tr("The export file is plain readable text. It contains your settings, layout and hidden/locked app lists, so keep it somewhere private. It also lists your widgets and where they were, so you can re-add them by hand."))
                    if (backup.widgets.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(tr("Widgets are not restored automatically. This file lists widgets to re-add by hand:") +
                            " " + backup.widgets.size)
                        for (w in backup.widgets
                                .take(12)) {
                            Text("• " + (w.provider
                                ?: w.layout) +
                                " (" + w.cols + "×" +
                                w.rows + ")",
                                fontSize = 12.sp,
                                lineHeight = 16.sp)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled =
                        selectedSections.isNotEmpty(),
                    onClick = {
                        val chosen = selectedSections
                        pending = null
                        if (applyBackup(context, backup,
                                chosen)) {
                            undoAvailable = true
                            restartAfterImport(context)
                        } else status = tr(
                            "Import failed. Nothing was changed.")
                    }) { Text(tr("Import")) }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) {
                    Text(tr("Cancel")) }
            })
    }
}
