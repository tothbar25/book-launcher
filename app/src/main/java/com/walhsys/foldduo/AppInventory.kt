package com.walhsys.foldduo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.UserHandle

/**
 * v62 (Barney: "Newly installed apps are not appearing in app
 * library nor in search"): app-inventory freshness.
 *
 * Root cause: the old package receiver in MainActivity only
 * nulled AppCache. LauncherRoot's `apps` state was loaded by a
 * LaunchedEffect keyed on icon-style prefs, so nothing ever
 * reloaded it — the library/search kept the process-start list
 * until the launcher process died. SearchActivity likewise
 * trusted a non-empty cached list forever.
 *
 * Fix, event-driven (v61 battery rules kept — no polling):
 *  - [AppInventoryWatcher] registers once per process from
 *    BookApplication: LauncherApps.Callback (install / remove /
 *    change / available / unavailable / suspended, all
 *    profiles incl. work) + a package broadcast receiver
 *    (ADDED / REMOVED / REPLACED / CHANGED, enable/disable).
 *    Either path marks the inventory dirty and bumps
 *    AppCache.generation, which every surface (launcher,
 *    search, settings, locked-apps picker) observes to reload.
 *  - Belt and braces for a missed callback (process was dead,
 *    OEM quirk): on launcher resume / home press a cheap
 *    fingerprint of the launchable set (component + label +
 *    package last-update time, no icon decode) is compared
 *    with the cached one; a mismatch reloads. One enumeration
 *    on IO per resume, nothing periodic.
 *  - The stale list stays on screen during reload (no blink /
 *    empty library), and only the changed package's icons are
 *    evicted, so an install doesn't re-decode every icon.
 */

/** Pure fingerprint of launchable-inventory entry strings. */
fun inventoryFingerprintOf(entries: Collection<String>): Int {
    var h = entries.size
    for (e in entries.sorted()) h = 31 * h + e.hashCode()
    return h
}

/** Pure reload decision, unit-tested. */
fun inventoryNeedsReload(hasCache: Boolean, dirty: Boolean,
                         cachedFingerprint: Int?,
                         currentFingerprint: Int): Boolean =
    !hasCache || dirty || cachedFingerprint != currentFingerprint

/**
 * Cheap launchable-set fingerprint: component, profile, label
 * and package last-update time. Catches install / uninstall /
 * enable / disable / update / label change without decoding
 * any icons. Call on IO.
 */
fun inventoryFingerprint(context: Context): Int {
    val launcherApps = context.getSystemService(LauncherApps::class.java)
        ?: return 0
    val pm = context.packageManager
    val updatedAt = HashMap<String, Long>()
    val entries = mutableListOf<String>()
    for (profile in launcherApps.profiles) {
        for (info in launcherApps.getActivityList(null, profile)) {
            val pkg = info.componentName.packageName
            if (pkg == context.packageName) continue
            val upd = updatedAt.getOrPut(pkg) {
                try { pm.getPackageInfo(pkg, 0).lastUpdateTime }
                catch (e: Exception) { 0L }
            }
            entries += pkg + "/" + info.componentName.className +
                "/" + profile.hashCode() + "/" +
                (info.label?.toString() ?: "") + "/" + upd
        }
    }
    return inventoryFingerprintOf(entries)
}

private val inventoryLock = Any()

/**
 * Return the current app list, reloading first if a package
 * change marked it dirty or the fingerprint moved. Serialised
 * so launcher + search refreshing together coalesce into one
 * load. Call on IO.
 */
private var lastFingerprintAtMs: Long = 0L

fun refreshAppsIfStale(context: Context): List<AppEntry> {
    synchronized(inventoryLock) {
        // v124 battery: live package callbacks mark
        // the cache dirty instantly, so the full
        // fingerprint (getPackageInfo per app) only
        // needs to heal a missed callback — at most
        // once per 5 minutes when nothing is dirty.
        val cachedNow = AppCache.apps
        if (cachedNow != null && !AppCache.dirty &&
            System.currentTimeMillis() -
                lastFingerprintAtMs < 5 * 60_000L)
            return cachedNow
        val fp = inventoryFingerprint(context)
        lastFingerprintAtMs = System.currentTimeMillis()
        val cached = AppCache.apps
        if (!inventoryNeedsReload(cached != null, AppCache.dirty,
                AppCache.fingerprint, fp))
            return cached ?: emptyList()
        val loaded = loadApps(context)
        AppCache.store(loaded, fp)
        return loaded
    }
}

/** Process-wide package-change watcher. Register once. */
object AppInventoryWatcher {
    @Volatile private var registered = false

    fun register(context: Context) {
        if (registered) return
        registered = true
        val app = context.applicationContext
        try {
            val launcherApps =
                app.getSystemService(LauncherApps::class.java)
            launcherApps?.registerCallback(
                object : LauncherApps.Callback() {
                    override fun onPackageRemoved(
                        packageName: String, user: UserHandle) =
                        AppCache.invalidatePackage(packageName)
                    override fun onPackageAdded(
                        packageName: String, user: UserHandle) =
                        AppCache.invalidatePackage(packageName)
                    override fun onPackageChanged(
                        packageName: String, user: UserHandle) =
                        AppCache.invalidatePackage(packageName)
                    override fun onPackagesAvailable(
                        packageNames: Array<out String>,
                        user: UserHandle, replacing: Boolean) {
                        packageNames.forEach {
                            AppCache.invalidatePackage(it) }
                    }
                    override fun onPackagesUnavailable(
                        packageNames: Array<out String>,
                        user: UserHandle, replacing: Boolean) {
                        packageNames.forEach {
                            AppCache.invalidatePackage(it) }
                    }
                    override fun onPackagesSuspended(
                        packageNames: Array<out String>,
                        user: UserHandle) {
                        packageNames.forEach {
                            AppCache.invalidatePackage(it) }
                    }
                    override fun onPackagesUnsuspended(
                        packageNames: Array<out String>,
                        user: UserHandle) {
                        packageNames.forEach {
                            AppCache.invalidatePackage(it) }
                    }
                }, Handler(Looper.getMainLooper()))
        } catch (e: Exception) { }
        // Broadcast path as well: PACKAGE_CHANGED covers
        // enable/disable of components the callback can miss on
        // some OEM builds. Protected system broadcasts, no new
        // permission; QUERY_ALL_PACKAGES already declared for
        // the launcher core function.
        try {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addAction(Intent.ACTION_PACKAGE_CHANGED)
                addAction(Intent.ACTION_PACKAGE_FULLY_REMOVED)
                addDataScheme("package")
            }
            app.registerReceiver(object : BroadcastReceiver() {
                override fun onReceive(c: Context?, i: Intent?) {
                    // A replace fires REMOVED(replacing=true) then
                    // ADDED; either way one dirty mark + reload.
                    val pkg = i?.data?.schemeSpecificPart
                    if (pkg.isNullOrBlank() || pkg == app.packageName)
                        return
                    // v63: a full uninstall drops the app's
                    // category override (updates/replaces keep it).
                    if (i.action ==
                        Intent.ACTION_PACKAGE_FULLY_REMOVED) {
                        val sp = app.getSharedPreferences(
                            "foldduo", Context.MODE_PRIVATE)
                        val overrides = decodeCategoryOverrides(
                            sp.getString("categoryOverridesV63", ""))
                        val kept = overrides.filterKeys {
                            !it.startsWith("$pkg/") }
                        if (kept.size != overrides.size)
                            sp.edit().putString(
                                "categoryOverridesV63",
                                encodeCategoryOverrides(kept)).apply()
                    }
                    AppCache.invalidatePackage(pkg)
                }
            }, filter)
        } catch (e: Exception) { }
    }
}
