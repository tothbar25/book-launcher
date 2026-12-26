package com.walhsys.foldduo

import android.app.role.RoleManager
import android.content.Intent
import android.os.Build
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * v15: Boo(k) Settings as its OWN activity/task (Barnabas asked for it
 * in Recents, easy home <-> settings switching). Own taskAffinity,
 * excludeFromRecents=false, label/icon "Boo(k) Settings" in the
 * manifest. Back at the root moves the task to the back instead of
 * finishing it, so it stays in Recents where he left it; the Home
 * gesture goes home and Settings remains a Recents card away.
 *
 * Changes apply LIVE to the launcher: both activities share the single
 * PrefsStore instance, so a toggle here recomposes MainActivity's home
 * screen immediately — no restart, no stale copy.
 */
class SettingsActivity : ComponentActivity() {
    private var sectionRequest by mutableStateOf<String?>(null)
    // v55: increments on EVERY relaunch, so requesting the
    // section Settings is already showing still re-scrolls
    // to it instead of being swallowed as "no change".
    private var sectionRequestNonce by mutableIntStateOf(0)

    // v120 (David slab): Settings follows the same
    // orientation policy as home — portrait on slab/
    // cover, free on inner foldable/tablet.
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        applyLauncherOrientation(this)
    }
    override fun onMultiWindowModeChanged(
            isInMultiWindowMode: Boolean,
            newConfig: Configuration) {
        super.onMultiWindowModeChanged(isInMultiWindowMode, newConfig)
        applyLauncherOrientation(this)
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyLauncherOrientation(this)
        // v60: no cross-fade — it ghosted double headers
        // over the launcher (Barney video). Opaque switch.
        if (android.os.Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(android.app.Activity.OVERRIDE_TRANSITION_OPEN,
                0, 0)
            overrideActivityTransition(android.app.Activity.OVERRIDE_TRANSITION_CLOSE,
                0, 0)
        }
        // v32: safe mode guards every entry point, not just home.
        if (CrashGuard.safeModeArmed(this)) {
            try { startActivity(Intent(this, SafeActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            catch (e: Throwable) { }
            finish(); return
        }
        sectionRequest = intent?.getStringExtra("settings_section")
        WindowCompat.setDecorFitsSystemWindows(window, false)
        RecentApps.init(this)
        val prefs = PrefsStore.get(this)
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
                        androidx.compose.ui.platform.LocalLayoutDirection provides
                            if (I18nState.isRtl)
                                androidx.compose.ui.unit.LayoutDirection.Rtl
                            else androidx.compose.ui.unit.LayoutDirection.Ltr) {
                    SettingsRoot(prefs, sectionRequest,
                        sectionRequestNonce,
                        onAllDockSettings = {
                            sectionRequest = "home/dock"
                            sectionRequestNonce++ }) {
                        moveTaskToBack(true) }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        IslandState.settingsForeground.value = true
        IslandState.notifyChanged()
    }
    override fun onPause() {
        IslandState.settingsForeground.value = false
        IslandState.notifyChanged()
        super.onPause()
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent); setIntent(intent)
        // Relaunching the existing settings task (home long-press menu,
        // Discover news settings, island test tap) deep-links the section.
        sectionRequest = intent.getStringExtra("settings_section") ?: "root"
        sectionRequestNonce++
    }
}

private enum class SettingsDest { Settings, Interests, HiddenApps, SetupWizard, Tutorial }

@androidx.compose.runtime.Composable
private fun SettingsRoot(prefs: Prefs, sectionRequest: String?,
                         sectionRequestNonce: Int = 0,
                         onAllDockSettings: () -> Unit = {},
                         onExitToBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    // Fresh install opening Settings first still gets the wizard;
    // existing users only via About -> Run setup wizard.
    var dest by remember { mutableStateOf(
        if (prefs.setupWizardPending) SettingsDest.SetupWizard
        else SettingsDest.Settings) }
    var dockPickerOpen by remember { mutableStateOf(false) }
    var apps by remember {
        mutableStateOf<List<AppEntry>>(AppCache.apps ?: emptyList()) }
    LaunchedEffect(prefs.iconStyle, prefs.iconPackPackage,
        prefs.materialYouPalette, prefs.materialYouMode,
        AppCache.generation) {
        apps = withContext(Dispatchers.IO) {
            refreshAppsIfStale(context) }
    }
    val visibleApps = remember(apps, prefs.hiddenApps) {
        apps.filter { appKey(it) !in prefs.hiddenApps } }
    val dock = remember(visibleApps, prefs.dockKeys, prefs.folders) {
        val keys = prefs.dockKeys
        if (keys == null) defaultDock(visibleApps)
        else keys.mapNotNull { k ->
            prefs.folderForKey(k)?.let { prefs.folderEntry(it) }
                ?: visibleApps.firstOrNull { appKey(it) == k } }
    }
    // A fresh deep link always lands on the settings list/detail, even if
    // Interests/Hidden was left open in this task.
    LaunchedEffect(sectionRequest, sectionRequestNonce) {
        if (sectionRequestNonce > 0 ||
            (sectionRequest != null && sectionRequest != "root")) {
            dest = SettingsDest.Settings
            dockPickerOpen = false
        }
    }
    // Root back: keep the task alive in Recents. The settings detail
    // pane's own BackHandler (single-pane) is composed later and wins
    // while a section is open there.
    BackHandler {
        when (dest) {
            SettingsDest.Interests, SettingsDest.HiddenApps,
            SettingsDest.SetupWizard, SettingsDest.Tutorial ->
                dest = SettingsDest.Settings
            SettingsDest.Settings -> onExitToBack()
        }
    }
    // Default-home role, requested for result from THIS activity (same
    // no-NEW_TASK rule as the launcher; see LauncherRoot).
    var homeRefresh by remember { mutableIntStateOf(0) }
    var homeStatusMessage by remember { mutableStateOf<String?>(null) }
    val isDefaultHome = remember(homeRefresh) { isHomeRoleHeld(context) }
    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()) { result ->
        homeRefresh++
        homeStatusMessage = tr(when {
            isHomeRoleHeld(context) -> "Boo(k) is now your default home app."
            result.resultCode == android.app.Activity.RESULT_OK ->
                "Request accepted, but Android does not report Boo(k) as default yet — check Settings → Apps → Default apps → Home app."
            else -> "Not set as default. You can also set it in Settings → Apps → Default apps → Home app → Boo(k)."
        })
    }
    val activity = context as? ComponentActivity
    DisposableEffect(activity) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) homeRefresh++ }
        activity?.lifecycle?.addObserver(observer)
        onDispose { activity?.lifecycle?.removeObserver(observer) }
    }
    fun requestHomeRole() {
        if (Build.VERSION.SDK_INT >= 29) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) &&
                !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                try {
                    roleLauncher.launch(
                        rm.createRequestRoleIntent(RoleManager.ROLE_HOME))
                    return
                } catch (e: Exception) {
                    homeStatusMessage = tr("Role request failed") +
                        " (${e.javaClass.simpleName}); " +
                        tr("opening home settings instead.")
                }
            }
        }
        openHomeSettings(context)
    }
    Box(Modifier.fillMaxSize()
        .background(LocalDuoTheme.current.sheetSolid)) {
        when (dest) {
            SettingsDest.Settings -> SettingsScreen(prefs, isDefaultHome,
                homeStatusMessage, initialSection = sectionRequest,
                sectionRequestNonce = sectionRequestNonce,
                onRequestHomeRole = { requestHomeRole() },
                onCustomiseDock = { dockPickerOpen = true },
                onInterests = { dest = SettingsDest.Interests },
                onHiddenApps = { dest = SettingsDest.HiddenApps },
                onRunSetupWizard = {
                    // v73: always start over, choices prefilled.
                    prefs.restartSetupWizard()
                    dest = SettingsDest.SetupWizard },
                onOpenTutorial = { dest = SettingsDest.Tutorial },
                onOpenSearch = {
                    // True overlay search over settings; dismiss returns here.
                    try {
                        context.startActivity(
                            Intent(context, SearchActivity::class.java)
                                .setAction("com.walhsys.foldduo.action.SEARCH"))
                    } catch (e: Exception) { }
                },
                onTestIsland = {
                    // Island lives on the home screen: bring home forward
                    // (settings task stays in Recents), then fire the test.
                    try {
                        context.startActivity(
                            Intent(context, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or
                                    Intent.FLAG_ACTIVITY_CLEAR_TOP))
                    } catch (e: Exception) { }
                    fireIslandTest(context)
                },
                onBack = onExitToBack)
            SettingsDest.Interests -> InterestsScreen(prefs,
                onBack = { dest = SettingsDest.Settings })
            SettingsDest.HiddenApps -> HiddenAppsScreen(prefs, apps,
                onBack = { dest = SettingsDest.Settings })
            SettingsDest.SetupWizard -> SetupWizard(prefs, isDefaultHome,
                homeStatusMessage,
                onRequestHomeRole = { requestHomeRole() },
                onFinish = { dest = SettingsDest.Settings },
                onOpenTutorial = { dest = SettingsDest.Tutorial })
            SettingsDest.Tutorial -> TutorialScreen {
                dest = SettingsDest.Settings }
        }
        if (dockPickerOpen)
            DockPickerDialog(prefs, visibleApps, dock,
                onAllDockSettings = {
                    // Already in Settings: deep-link in
                    // place to Home screen > Dock.
                    dockPickerOpen = false
                    onAllDockSettings() }) {
                dockPickerOpen = false }
        AppLockOverlay(prefs)
    }
}
