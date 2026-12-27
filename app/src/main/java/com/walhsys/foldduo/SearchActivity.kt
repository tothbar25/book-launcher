package com.walhsys.foldduo

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * v13: Boo(k) Search as a true overlay. Good Lock / One Hand
 * Operation+ (and the App Shortcut) launch this translucent activity in
 * its OWN task over whatever app is in front; the search sheet floats
 * over that app, and dismissing (back, tap outside, swipe down, or
 * picking an app) finishes the activity and returns to the previous
 * app. v12 instead bounced to MainActivity, so the gesture just opened
 * the launcher home screen — Barnabas reported exactly that.
 * Action: com.walhsys.foldduo.action.SEARCH
 */
class SearchActivity : ComponentActivity() {
    // v100: taskbar search buttons open this overlay
    // directly in the tapped mode (device/provider).
    private val requestedMode = mutableStateOf(SearchMode.Device)
    /** v221 (S1): the Activity-level dispatch
     *  witness — every down is logged as this
     *  window receives it, BEFORE the view
     *  hierarchy (and the Compose root, and the
     *  search sheet's own observers) sees it.
     *  See logActivityDown / activityDownLine in
     *  DiagLog.kt. Observation only: super's
     *  result is returned untouched. */
    override fun dispatchTouchEvent(
            ev: MotionEvent): Boolean {
        logActivityDown(this, "search", ev)
        return super.dispatchTouchEvent(ev)
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        requestedMode.value = searchModeFromIntent(intent)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        requestedMode.value = searchModeFromIntent(intent)
        super.onCreate(savedInstanceState)
        // v120: overlay — freeze entry orientation on
        // slab/cover (portrait from home, matching a
        // landscape app underneath); inner free.
        applyLauncherOrientation(this, overlay = true)
        // v17 fluid layer transitions: fade/slide in and out.
        if (android.os.Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(android.app.Activity.OVERRIDE_TRANSITION_OPEN,
                android.R.anim.fade_in, android.R.anim.fade_out)
            overrideActivityTransition(android.app.Activity.OVERRIDE_TRANSITION_CLOSE,
                android.R.anim.fade_in, android.R.anim.fade_out)
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.setBackgroundDrawableResource(android.R.color.transparent)
        // Dim what's behind without hiding it: the current app stays
        // visible around the floating search sheet.
        window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        window.attributes = window.attributes.apply { dimAmount = 0.35f }
        if (CrashGuard.safeModeArmed(this)) {
            try { startActivity(Intent(this, SafeActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            catch (e: Throwable) { }
            finish(); return
        }
        RecentApps.init(this)
        val prefs = PrefsStore.get(this)
        // v21 first-run routing: the package has two LAUNCHER entries
        // (Boo(k) + Boo(k) Search), so the installer's Open button
        // can land here on a fresh install. Until setup is done,
        // Boo(k) Search hands over to the launcher wizard instead.
        // v32.1: first open must land in the wizard, never Search.
        if (prefs.setupWizardPending) {
            try {
                startActivity(Intent(this, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP))
            } catch (e: Exception) { }
            finish()
            return
        }
        setContent {
            val systemDarkTheme = isSystemInDarkTheme()
            val dynamicScheme = resolveMaterialYouScheme(
                this, prefs.materialYouPalette, prefs.materialYouMode)
            val theme = remember(prefs.colourScheme, dynamicScheme,
                prefs.elementDarkness, prefs.materialYouPalette,
                prefs.materialYouMode, systemDarkTheme,
                prefs.backgroundTint, prefs.themeMode, prefs.reduceTransparency) {
                duoTheme(prefs.colourScheme, dynamicScheme,
                    prefs.elementDarkness, prefs.materialYouPalette,
                    materialYouDark(prefs.materialYouMode,
                        systemDarkTheme), systemDarkTheme,
                    backgroundTint = prefs.backgroundTint, themeMode = prefs.themeMode, reduceTransparency = prefs.reduceTransparency) }
            // v55 Frosted Glass backdrop blur (no-op otherwise).
            LaunchedEffect(theme.glass) {
                applyFrostedWindowBlur(window, theme.glass) }
            MaterialTheme(colorScheme = duoColorScheme(theme),
                shapes = expressiveShapes(),
                typography = expressiveTypography()) {
                CompositionLocalProvider(LocalDuoTheme provides theme,
                        androidx.compose.ui.platform.LocalDensity provides largeTextDensity(prefs.largeText),
                        LocalIconScope provides prefs.iconScope,
                        LocalIconShape provides prefs.iconShape,
                        LocalNotificationDotStyle provides prefs.notificationDotStyle,
                        androidx.compose.material3.LocalTextStyle
                            provides homeTextStyle(theme),
                        androidx.compose.ui.platform.LocalLayoutDirection provides
                            if (I18nState.isRtl)
                                androidx.compose.ui.unit.LayoutDirection.Rtl
                            else androidx.compose.ui.unit.LayoutDirection.Ltr) {
                    var apps by remember {
                        // v220 (S1b, dead-taps
                        // investigation §3): seed from
                        // the persisted derived-home
                        // snapshot when the process
                        // cache is cold — the same L2
                        // read LauncherRoot got in
                        // v219. Before, a cold cache
                        // seeded EMPTY: the panel's
                        // first predictive emission
                        // was computed over an empty
                        // catalogue (rows absent or
                        // partial) and the generation
                        // reload below then landed the
                        // real list as a second step
                        // inside the panel's first
                        // seconds — the structural
                        // two-step first emission.
                        // Now the first presented list
                        // is the settled (persisted)
                        // one; the reload heals it,
                        // and a heal landing mid-press
                        // is held by the pointer-
                        // coupled hold (S1a).
                        mutableStateOf<List<AppEntry>>(
                            AppCache.apps
                                ?: DerivedHomeStore
                                    .loadSeedApps(
                                        this@SearchActivity)
                                    .takeIf { it.isNotEmpty() }
                                ?: emptyList())
                    }
                    var mode by requestedMode
                    var menuApp by remember { mutableStateOf<AppEntry?>(null) }
                    // v62: always fingerprint-check on open and
                    // reload live if a package changes while
                    // search is up — a non-empty stale cache
                    // used to hide newly installed apps.
                    LaunchedEffect(AppCache.generation) {
                        apps = withContext(Dispatchers.IO) {
                            refreshAppsIfStale(this@SearchActivity)
                        }
                    }
                    // v14: hidden apps never appear in search either.
                    val visibleApps = remember(apps, prefs.hiddenApps) {
                        apps.filter { appKey(it) !in prefs.hiddenApps } }
                    val dock = remember(visibleApps, prefs.dockKeys) {
                        val keys = prefs.dockKeys
                        if (keys == null) defaultDock(visibleApps)
                        else keys.mapNotNull { k ->
                            visibleApps.firstOrNull { appKey(it) == k } }
                    }
                    var recents by remember {
                        mutableStateOf<List<AppEntry>>(emptyList()) }
                    LaunchedEffect(visibleApps, dock, RecentApps.localPackages) {
                        // Usage-stats query off the main thread.
                        recents = withContext(Dispatchers.IO) {
                            dockRecents(this@SearchActivity, visibleApps, dock, 8) }
                    }
                    // Side gesture comes from a screen edge: grow the
                    // sheet from the bottom corner on the dock side.
                    val originDockPos = effectiveDockPosition(
                        this@SearchActivity, prefs.dockPosition)
                    val sideDock = originDockPos != "bottom"
                    SearchOverlay(visibleApps, recents, dock, mode,
                        originDockPosition = originDockPos,
                        originSideDock = sideDock,
                        allApps = apps,
                        onModeChange = { mode = it },
                        onDismiss = { finish() },
                        onLongPressApp = { menuApp = it })
                    menuApp?.let { app ->
                        AppMenu(app, prefs, prefs.lastLogicalPage.coerceAtLeast(0),
                            dock) { menuApp = null }
                    }
                    AppLockOverlay(prefs)
                }
            }
        }
    }
}


/** v100: "google" = provider search, anything else
 *  (including no extra, the Good Lock shortcut) =
 *  device search, as before. */
fun searchModeFromIntent(intent: Intent?): SearchMode =
    searchModeFromExtra(intent?.getStringExtra("search_mode"))

fun searchModeFromExtra(extra: String?): SearchMode =
    if (extra == "google") SearchMode.Google
    else SearchMode.Device
