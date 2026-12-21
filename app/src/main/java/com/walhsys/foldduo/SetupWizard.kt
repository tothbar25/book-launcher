package com.walhsys.foldduo

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver

/**
 * v16 first-start setup wizard.
 *
 * Fresh installs (no stored prefs at all) get it automatically on
 * first start; existing users are never forced into it — Prefs marks
 * it done for them and it is offered from Settings -> About & access,
 * where it can be re-run any time.
 *
 * v57: 10 steps, permissions grouped into 3 plain-language
 * card screens (pop-ups / gestures & recents / nice extras)
 * for non-technical users; visual summary with Change jumps.
 * Steps: welcome -> set default home (RoleManager, via the host
 * activity's result launcher) -> each permission explained with a
 * Skip (notification access for island/dots, accessibility for
 * gestures/lock, usage stats for recents/smart fill, display over
 * apps for the optional island overlay, coarse location for weather,
 * calendar for at-a-glance, microphone for voice search) -> main
 * choices (dock side/size, book/full, colour scheme, Discover
 * on/off, clock, search) -> finish summary. Every permission is
 * optional and can be granted later in Settings; skipping changes
 * nothing that was already set.
 */

private fun hasRuntimePermission(context: Context, permission: String): Boolean =
    context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

private fun notificationAccessGranted(context: Context): Boolean =
    IslandState.connected.value ||
        NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)

private fun accessibilityGranted(context: Context): Boolean {
    val enabled = try {
        Settings.Secure.getString(context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: ""
    } catch (e: Exception) { "" }
    return enabled.split(':').any {
        it.contains(context.packageName) &&
            it.contains("GestureAccessibilityService") }
}

@Composable
fun SetupWizard(prefs: Prefs, isDefaultHome: Boolean,
                homeStatusMessage: String?,
                onRequestHomeRole: () -> Unit,
                onFinish: () -> Unit,
                onOpenTutorial: (() -> Unit)? = null) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    // v21: resume where he left off — becoming the home app
    // relaunches the launcher, which used to refresh the wizard
    // back to step 1. The step is persisted in Prefs.
    var step by remember { mutableIntStateOf(
        prefs.setupWizardStep.coerceIn(0, 10)) }
    LaunchedEffect(step) { prefs.updateSetupWizardStep(step) }
    // Permission statuses refresh when returning from Android settings.
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++ }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val runtimePermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()) { granted ->
        resumeTick++
        // Granting location/calendar in the wizard turns the matching
        // clock extra on; skipping/denying leaves settings untouched.
        if (granted) {
            if (hasRuntimePermission(context,
                    Manifest.permission.ACCESS_COARSE_LOCATION) &&
                pendingRuntimePermission ==
                    Manifest.permission.ACCESS_COARSE_LOCATION)
                prefs.updateShowWeather(true)
            if (hasRuntimePermission(context,
                    Manifest.permission.READ_CALENDAR) &&
                pendingRuntimePermission == Manifest.permission.READ_CALENDAR)
                prefs.updateShowGlance(true)
        }
        pendingRuntimePermission = null
    }
    val multiPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()) {
        resumeTick++ }
    fun askRuntime(permission: String) {
        pendingRuntimePermission = permission
        try { runtimePermission.launch(permission) } catch (e: Exception) { }
    }
    fun openSettings(intent: Intent) {
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (e: Exception) {
            try { context.startActivity(
                Intent(Settings.ACTION_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            catch (e2: Exception) { }
        }
    }

    val notifGranted = remember(resumeTick) { notificationAccessGranted(context) }
    val a11yGranted = remember(resumeTick) { accessibilityGranted(context) }
    val usageGranted = remember(resumeTick) { hasUsageAccess(context) }
    val overlayGranted = remember(resumeTick) { Settings.canDrawOverlays(context) }
    val locationGranted = remember(resumeTick) { hasRuntimePermission(
        context, Manifest.permission.ACCESS_COARSE_LOCATION) }
    val calendarGranted = remember(resumeTick) { hasRuntimePermission(
        context, Manifest.permission.READ_CALENDAR) }
    val micGranted = remember(resumeTick) { hasRuntimePermission(
        context, Manifest.permission.RECORD_AUDIO) }
    val totalSteps = 11
    fun finish() { prefs.completeSetupWizard(); onFinish() }
    BackHandler { if (step > 0) step-- else finish() }

    @Composable
    fun StepHeader(glyph: String, title: String, body: String) {
        Surface(shape = CircleShape, color = theme.chipBg,
            modifier = Modifier.size(64.dp)
                .border(1.dp, theme.border, CircleShape)) {
            Box(contentAlignment = Alignment.Center) {
                DuoGlyph(glyph, theme.onSheet, 32.dp) }
        }
        Spacer(Modifier.height(18.dp))
        Text(tr(title), color = theme.onSheet, fontSize = 27.sp,
            lineHeight = 33.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(10.dp))
        Text(tr(body), color = theme.onSheet.copy(alpha = .76f),
            fontSize = 15.sp, lineHeight = 22.sp)
    }

    @Composable
    fun StatusLine(granted: Boolean, grantedText: String, missingText: String) {
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(
                if (granted) androidx.compose.ui.graphics.Color(0xFF34C759)
                else theme.onSheet.copy(alpha = .35f)))
            Spacer(Modifier.width(9.dp))
            Text(tr(if (granted) grantedText else missingText),
                color = theme.onSheet.copy(alpha = .85f), fontSize = 14.sp,
                lineHeight = 20.sp)
        }
    }

    @Composable
    fun PermissionStep(glyph: String, title: String, body: String,
                       granted: Boolean, grantedText: String,
                       actionLabel: String, onAction: () -> Unit) {
        StepHeader(glyph, title, body)
        StatusLine(granted, grantedText,
            tr("Not granted yet — you can skip this and grant it later in Settings whenever you like."))
        if (!granted) {
            Spacer(Modifier.height(18.dp))
            Button(onClick = onAction, shape = RoundedCornerShape(50)) {
                Text(tr(actionLabel)) }
        }
    }

    // v57 (Barney's girlfriend, non-techy tester): permissions
    // grouped into a few plain-language benefit cards instead
    // of one long screen each. One tap per permission —
    // Android shows its own prompt every time and cannot
    // batch them — and every card can be skipped and done
    // later in Settings or when the feature is first used.
    @Composable
    fun PermissionCard(glyph: String, title: String, benefit: String,
                       granted: Boolean, actionLabel: String,
                       onAction: () -> Unit) {
        Surface(shape = RoundedCornerShape(24.dp), color = theme.chipBg,
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                .border(1.dp, theme.border, RoundedCornerShape(24.dp))) {
            Row(Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = theme.sheetSolid,
                    modifier = Modifier.size(48.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        DuoGlyph(glyph, theme.onSheet, 24.dp) }
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr(title), color = theme.onSheet, fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold)
                    Text(tr(benefit), color = theme.onSheet.copy(alpha = .72f),
                        fontSize = 13.sp, lineHeight = 18.sp)
                    Spacer(Modifier.height(8.dp))
                    if (granted) Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).clip(CircleShape).background(
                            androidx.compose.ui.graphics.Color(0xFF34C759)))
                        Spacer(Modifier.width(7.dp))
                        Text(tr("On"), color = theme.onSheet, fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold)
                    } else Button(onClick = onAction,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.semantics {
                            contentDescription =
                                tr(actionLabel) + ": " +
                                    tr(title) }) {
                        Text(tr(actionLabel)) }
                }
            }
        }
    }

    @Composable
    fun SummaryCard(glyph: String, label: String, value: String,
                    editStep: Int) {
        Surface(shape = RoundedCornerShape(20.dp), color = theme.chipBg,
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                .border(1.dp, theme.border, RoundedCornerShape(20.dp))
                .clickable { step = editStep }
                .a11yMergedButton(a11yJoinDescription(
                    listOf(tr(label), tr(value),
                        tr("Change")))) {
                    step = editStep }) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically) {
                DuoGlyph(glyph, theme.onSheet.copy(alpha = .85f), 22.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr(label), color = theme.onSheet.copy(alpha = .68f),
                        fontSize = 12.sp)
                    Text(tr(value), color = theme.onSheet, fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold, lineHeight = 19.sp)
                }
                Text(tr("Change"), color = theme.link, fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold)
            }
        }
    }

    Box(Modifier.fillMaxSize().background(theme.sheetSolid)
        .statusBarsPadding().navigationBarsPadding()
        // Hit-testable modal surface: home gestures/icons underneath
        // never receive touches while the wizard is up. Children
        // (buttons, scroll, chips) still win their own touches.
        // v136: pointerInput, not clickable — a clickable root
        // is a full-screen TalkBack stop, and clearing its
        // semantics would clear every child with it.
        .pointerInput(Unit) { detectTapGestures { } }) {
        Column(Modifier.fillMaxSize().widthIn(max = 640.dp)
            .align(Alignment.Center)
            .padding(horizontal = 26.dp, vertical = 18.dp)) {
            // Progress
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Set up Boo(k) Launcher"), color = theme.onSheet.copy(alpha = .65f),
                    fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f))
                Text(tr("Step") + " ${step + 1} " + tr("of") + " $totalSteps",
                    color = theme.onSheet.copy(alpha = .65f), fontSize = 13.sp)
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50))
                .background(theme.onSheet.copy(alpha = .16f))
                .semantics {
                    contentDescription = tr("Setup progress")
                    progressBarRangeInfo =
                        androidx.compose.ui.semantics
                            .ProgressBarRangeInfo(
                                (step + 1).toFloat(),
                                1f..totalSteps.toFloat()) }) {
                Box(Modifier.fillMaxWidth((step + 1f) / totalSteps)
                    .fillMaxHeight().clip(RoundedCornerShape(50))
                    .background(theme.accent))
            }
            Spacer(Modifier.height(24.dp))

            val wizardScroll = remember(step) {
                androidx.compose.foundation.ScrollState(0) }
            Column(Modifier.weight(1f)
                .verticalScrollEdgeFade(wizardScroll)
                .verticalScroll(wizardScroll)) {
                when (step) {
                    0 -> {
                        StepHeader("island", "Welcome to Boo(k) Launcher",
                            tr("Your new home screen: a dock, pop-up notifications, news on the left page and all your apps sorted on the right.\n\nSetup takes a minute. Only the next step matters — everything after it is optional and can be skipped and done later."))
                    }
                    1 -> {
                        // v58 (Barney): language early, simple
                        // and visual — System by default.
                        // v60 (Barney): wizard starts in the
                        // system language; System card names
                        // the detected language natively, or
                        // states the English fallback.
                        val sysTag = java.util.Locale.getDefault()
                            .language.lowercase()
                        val sysOpt = languageOptions
                            .firstOrNull { it.tag == sysTag }
                        StepHeader("search", "Language",
                            if (sysOpt != null)
                                tr("System language") + " · " +
                                    sysOpt.nativeName
                            else tr("Your system language is not supported yet, so setup starts in English. Pick any language below."))
                        Spacer(Modifier.height(14.dp))
                        LanguageSettings(prefs, compact = true)
                    }
                    2 -> {
                        StepHeader("layout", "Make Boo(k) your home app",
                            tr("Android will ask which home app to use — choose Boo(k). This is what makes the Home gesture and the cover/inner screens land here. You can change it back any time in Android Settings → Apps → Default apps → Home app."))
                        StatusLine(isDefaultHome,
                            "Boo(k) is your default home app.",
                            "Boo(k) is not the default home app yet.")
                        if (homeStatusMessage != null) Text(homeStatusMessage,
                            color = theme.link, fontSize = 13.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(top = 8.dp))
                        if (!isDefaultHome) {
                            Spacer(Modifier.height(18.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(onClick = onRequestHomeRole,
                                    shape = RoundedCornerShape(50)) {
                                    Text(tr("Set as default home app")) }
                                OutlinedButton(onClick = {
                                    openSettings(Intent(Settings.ACTION_HOME_SETTINGS))
                                }, shape = RoundedCornerShape(50)) {
                                    Text(tr("Home settings"), color = theme.onSheet) }
                            }
                        }
                    }
                    3 -> {
                        StepHeader("island", "Pop-up notifications",
                            tr("Optional. Turn these on to see notifications as little pop-ups and dots on app icons. Android asks once for each — Boo(k) cannot combine its prompts. Skip and do it later in Settings if you prefer."))
                        Spacer(Modifier.height(10.dp))
                        PermissionCard("island", "See your notifications",
                            tr("Pop-ups in the corner + dots on icons. Read on this phone only, never uploaded."),
                            notifGranted, "Turn on") {
                            openSettings(Intent(
                                Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
                        PermissionCard("island", "Pop-ups over other apps",
                            tr("The same pop-up while you are in another app. It tucks into the edge after 2 seconds."),
                            overlayGranted, "Turn on") {
                            prefs.setIsland(true)
                            prefs.updateIslandOverlay(true)
                            openSettings(Intent(
                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:" + context.packageName))) }
                    }
                    4 -> {
                        StepHeader("gesture", "Gestures & recent apps",
                            tr("Optional extras. Skip either — Boo(k) still works, and both can be turned on later."))
                        Spacer(Modifier.height(10.dp))
                        PermissionCard("gesture", "Swipe gestures & double-tap lock",
                            tr("Pull down for notifications, double-tap to lock (fingerprint still works). Android calls this Accessibility; Boo(k) does not read your screen."),
                            a11yGranted, "Open Android settings") {
                            openSettings(Intent(
                                Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
                        PermissionCard("dock", "Recent apps in the dock",
                            tr("Shows apps you actually use in the dock and suggestions. Stays on this phone."),
                            usageGranted, "Open Android settings") {
                            openSettings(Intent(
                                Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                    }
                    5 -> {
                        val contactsGranted = remember(resumeTick) {
                            hasContactsPermission(context) }
                        val filesGranted = remember(resumeTick) {
                            hasFilesPermission(context) }
                        StepHeader("search", "Nice extras",
                            tr("All optional, all skippable. Boo(k) will simply ask when you first use one of these if you skip it now."))
                        Spacer(Modifier.height(10.dp))
                        PermissionCard("sun", "Weather under the clock",
                            "Rough location only, for your local forecast.",
                            locationGranted, "Allow") {
                            askRuntime(Manifest.permission
                                .ACCESS_COARSE_LOCATION) }
                        PermissionCard("calendar", "Next event under the clock",
                            "Your next calendar event, read-only.",
                            calendarGranted, "Allow") {
                            askRuntime(Manifest.permission.READ_CALENDAR) }
                        PermissionCard("mic", "Talk to search",
                            "Microphone only while you speak to search.",
                            micGranted, "Allow") {
                            askRuntime(Manifest.permission.RECORD_AUDIO) }
                        PermissionCard("search", "Search contacts & files",
                            tr("Find people and files from Boo(k) Search. Results never leave this phone."),
                            contactsGranted && filesGranted, "Allow") {
                            multiPermission.launch(arrayOf(
                                Manifest.permission.READ_CONTACTS) +
                                mediaPermissions()) }
                    }
                    6 -> {
                        StepHeader("dock", "Your dock",
                            tr("The dock holds your favourites plus smart-fill apps and 2 recents. Drag apps onto it any time to change it."))
                        VisualChoice("Dock position",
                            listOf("left" to "Left", "bottom" to "Bottom",
                                "right" to "Right"),
                            prefs.dockPosition, columns = 3,
                            preview = { DockPreview(it, prefs.dockSize) }) {
                            prefs.updateDockPosition(it) }
                        Text(tr("Dock size (total icons, incl. smart fill)"),
                            color = LocalDuoTheme.current.onSheet,
                            fontSize = 16.sp,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
                        DockSizePicker(prefs.dockSize) {
                            prefs.updateDockSize(it) }
                        SettingSwitch("Smart fill",
                            tr("Fill empty dock slots with apps you use most, by habit and time of day."),
                            prefs.dockSmartFill) { prefs.updateDockSmartFill(it) }
                        SettingSwitch("Recent apps in dock",
                            tr("Your 2 most recent apps after your dock apps. Off shows only your dock apps."),
                            prefs.dockRecents) { prefs.updateDockRecents(it) }
                        VisualChoice("Search buttons",
                            listOf("separate" to "Separate",
                                "fused" to "Fused with dock",
                                "hidden" to "Hidden"),
                            prefs.searchButtonStyle, columns = 3,
                            preview = { DuoGlyph("search",
                                LocalDuoTheme.current.onSheet,
                                24.dp) }) {
                            prefs.updateSearchButtonStyle(it) }
                        var wizardShowcase by remember {
                            mutableStateOf(false) }
                        if (wizardShowcase)
                            TaskbarShowcaseDialog(
                                effectiveDockPosition(context,
                                    prefs.dockPosition)) {
                                wizardShowcase = false
                                prefs.markTaskbarShowcaseSeen() }
                        SettingSwitch("Taskbar",
                            tr("Your dock over other apps, summoned from a faint edge handle. Needs permission to display over other apps."),
                            prefs.taskbarEnabled) { on ->
                            prefs.updateTaskbarEnabled(on)
                            if (on && !prefs.taskbarShowcaseSeen)
                                wizardShowcase = true }
                        if (prefs.taskbarEnabled &&
                            DeviceForm.isGenuineFoldable(context))
                        VisualChoice("Taskbar screens",
                            listOf("both" to "Both screens",
                                "inner" to "Inner only",
                                "outer" to "Outer only"),
                            prefs.taskbarScreens, columns = 3,
                            preview = { DuoGlyph("dock",
                                LocalDuoTheme.current.onSheet,
                                24.dp) }) {
                            prefs.updateTaskbarScreens(it) }
                    }
                    7 -> {
                        // v26: book/divider choices only on a
                        // foldable/large screen; a slab skips them.
                        val foldable = DeviceForm.isFoldableOrLarge(context)
                        StepHeader("layout", "Layout, Discover & clock",
                            if (foldable)
                                tr("Book style shows two pages side by side on the inner screen in landscape, like an open book; full-screen shows one page. Book style is on by default. Discover is the left-hand page, News + Entertainment by default — it can be a widgets page or off entirely. Nothing is forced.")
                            else
                                tr("Discover is the left-hand page, News + Entertainment by default — it can be a widgets page or off entirely. Nothing is forced."))
                        if (foldable) VisualChoice("Inner-screen layout",
                            listOf("book" to "Book", "full" to "Full screen"),
                            if (prefs.bookMode) "book" else "full",
                            columns = 2,
                            preview = { LayoutPreview(it == "book") }) {
                            prefs.setBook(it == "book") }
                        // v23: divider OFF by default; prompted
                        // here only when book style is on (Barney).
                        if (foldable && prefs.bookMode) SettingSwitch(
                            "Book centre divider",
                            tr("A soft spine line down the middle of book spreads. Off by default — turn it on here if you like the book look."),
                            prefs.bookDivider) { prefs.updateBookDivider(it) }
                        VisualChoice("Left page (Discover)",
                            listOf("news" to "News",
                                "entertainment" to "Entertainment",
                                "combined" to "News + Ent.",
                                "widgets" to "Widgets", "off" to "Off"),
                            prefs.leftPageMode, columns = 3,
                            preview = { LeftPagePreview(it) }) {
                            prefs.updateLeftPageMode(it) }
                        if (prefs.leftPageMode == "entertainment" ||
                            prefs.leftPageMode == "combined") {
                            Text(
                                tr("Add your own in Settings → Discover → Left page."),
                                color = theme.onSheet.copy(alpha = .68f),
                                fontSize = 12.sp)
                            SettingSwitch("Reddit in Entertainment",
                                "Subreddits matched to your interests.",
                                prefs.entertainmentRedditOn) {
                                prefs.updateEntertainmentRedditOn(it) }
                            SettingSwitch("YouTube in Entertainment",
                                "Channels matched to your interests.",
                                prefs.entertainmentYoutubeOn) {
                                prefs.updateEntertainmentYoutubeOn(it) }
                            if (prefs.leftPageMode == "combined") Text(
                                tr("Combined starts news-heavy, then the mix learns from what you open."),
                                color = theme.onSheet.copy(alpha = .68f),
                                fontSize = 12.sp)
                        }
                        SettingSwitch("Home clock",
                            tr("Time and date on the first page, on by default — and removable, unlike Pixel's At a Glance."),
                            prefs.showClock) { prefs.updateShowClock(it) }
                        if (prefs.showClock) {
                            ClockStylePicker(prefs)
                            SettingSwitch("Weather under the clock",
                                "Needs approximate location permission.",
                                prefs.showWeather) { prefs.updateShowWeather(it) }
                            SettingSwitch("At-a-glance info",
                                "Next event, battery and alarm.",
                                prefs.showGlance) { prefs.updateShowGlance(it) }
                        }
                        // v33 (Barney): Live Capsule visually
                        // SEPARATED from the learning toggles —
                        // its own headed card, so it is obvious
                        // it does not belong with them.
                        Spacer(Modifier.height(18.dp))
                        Surface(shape = RoundedCornerShape(24.dp),
                            color = theme.chipBg,
                            modifier = Modifier.fillMaxWidth()
                                .border(1.dp, theme.border,
                                    RoundedCornerShape(24.dp))) {
                        Column(Modifier.padding(horizontal = 16.dp,
                            vertical = 6.dp)) {
                        Text(tr("NOTIFICATIONS"),
                            color = theme.onSheet.copy(alpha = .6f),
                            fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 10.dp))
                        SettingSwitch("Live Capsule auto-extend",
                            tr("Off (default): new notifications pop up minimised only — tap to extend, tap again to open the exact conversation. On: they extend by themselves briefly. Tip: to avoid double pop-ups, turn Android's own floating notifications off in Android Settings \u2192 Notifications (Boo(k) cannot do that for other apps — Android forbids it)."),
                            prefs.capsuleAutoExpand) {
                            prefs.updateCapsuleAutoExpand(it) }
                        SettingSwitch("Live Capsule over other apps",
                            tr("On by default: pop-ups also appear over other apps, in the same corner, and linger a while before fading. Needs the pop-ups permission."),
                            prefs.islandOverlay) {
                            prefs.updateIslandOverlay(it) }
                        }
                        }
                        Spacer(Modifier.height(18.dp))
                        Text(tr("LEARNING"),
                            color = theme.onSheet.copy(alpha = .6f),
                            fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        SettingSwitch("Intent Engine",
                            tr("Learns app order, time of day and which screen you use, separately for each screen, to rank the dock, For now and search. On-device only; pause, reset or turn it off in Settings."),
                            prefs.intentEngineEnabled) {
                            prefs.updateIntentEngineEnabled(it) }
                        Text(tr("Learn from outside the launcher ") +
                            tr("(on by default — turn any off here; on-device only, every learned interest labelled + removable in Settings \u2192 Discover interests):"),
                            color = theme.onSheet.copy(alpha = .75f),
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 10.dp))
                        SettingSwitch("Learn from app usage",
                            "Apps you use a lot suggest topics.",
                            prefs.learnFromUsage) {
                            prefs.updateLearnFromUsage(it) }
                        SettingSwitch("Learn from notification titles",
                            tr("Topic keywords from titles + app name only; bodies never read, messaging/mail/social excluded."),
                            prefs.learnFromNotifications) {
                            prefs.updateLearnFromNotifications(it) }
                        SettingSwitch("Learn from Boo(k) searches",
                            tr("Topics from searches typed into Boo(k); the query itself is not stored."),
                            prefs.learnFromSearch) {
                            prefs.updateLearnFromSearch(it) }
                        SettingSwitch("Learn from installed apps",
                            "What you chose to install suggests topics.",
                            prefs.learnFromInstalled) {
                            prefs.updateLearnFromInstalled(it) }
                        SettingSwitch("Learn from calendar titles",
                            "Upcoming event-title keywords.",
                            prefs.learnFromCalendar) {
                            prefs.updateLearnFromCalendar(it) }
                        SettingSwitch("Learn from coarse location",
                            tr("Town/area name as a local topic; coordinates never stored."),
                            prefs.learnFromLocation) {
                            prefs.updateLearnFromLocation(it) }
                        Text(tr("Sharing an article to \u201cTeach Boo(k) an interest\u201d also teaches it, one deliberate item at a time."),
                            color = theme.onSheet.copy(alpha = .68f),
                            fontSize = 12.sp)
                    }
                    8 -> {
                        StepHeader("appearance", "Appearance",
                            tr("Theme, icons and notification dots. Everything can be changed later in Settings."))
                        ThemeChooser(prefs)
                        // v54: icon options + Material You palette
                        // (opt-in; defaults are the original look).
                        VisualChoice("App icons",
                            listOf("original" to "Original",
                                "materialyou" to "Material You",
                                "pack" to "Icon pack"),
                            prefs.iconStyle, columns = 3,
                            preview = { IconStylePreview(it) }) {
                            prefs.updateIconStyle(it) }
                        VisualChoice("Icon shape", iconShapeOptions,
                            prefs.iconShape, columns = 3,
                            preview = { IconShapePreview(it) }) {
                            prefs.updateIconShape(it) }
                        if (prefs.iconStyle != "original")
                            VisualChoice("Use chosen icons",
                                listOf("home" to "Home pages only",
                                    "whole" to "Whole launcher"),
                                prefs.iconScope, columns = 2,
                                preview = { ScopePreview(it) }) {
                                prefs.updateIconScope(it) }
                        if (prefs.iconStyle == "pack") Text(
                            tr("Pick the pack in Settings → Appearance → Icons."),
                            color = theme.onSheet.copy(alpha = .68f),
                            fontSize = 12.sp)
                        if (prefs.iconStyle == "materialyou")
                            Text(tr("Apps without a themed layer keep their original icon."),
                                color = theme.onSheet.copy(alpha = .68f),
                                fontSize = 12.sp)
                        VisualChoice("Notification dots",
                            listOf("off" to "Off", "red" to "Red",
                                "materialyou" to "Material You",
                                "number" to "Number",
                                "colour" to "App colour"),
                            prefs.notificationDotStyle, columns = 3,
                            preview = { DotPreview(it) }) {
                            prefs.updateNotificationDotStyle(it) }
                    }
                    9 -> {
                        StepHeader("gesture", "Gestures, search & haptics",
                            tr("How swipes behave, which web search opens, and how taps feel."))
                        VisualChoice("Swipe up opens",
                            listOf("drawer" to "App Library",
                                "search" to "Search",
                                "gemini" to "AI assistant",
                                "none" to "Off"),
                            prefs.swipeUp, columns = 4,
                            preview = { id -> GesturePreview("up", when (id) {
                                "gemini" -> "ai"; "search" -> "search"
                                else -> "apps" }) }) {
                            prefs.updateSwipeUp(it) }
                        VisualChoice("Swipe down opens",
                            listOf("notifications" to "Split 70/30",
                                "split5050" to "Split 50/50",
                                "notificationsOnly" to "Notifications",
                                "quicksettings" to "Quick settings",
                                "search" to "Search",
                                "none" to "Off"),
                            prefs.swipeDown, columns = 3,
                            preview = { id -> GesturePreview("down", when (id) {
                                "quicksettings" -> "gear"; "search" -> "search"
                                else -> "news" }) }) {
                            prefs.updateSwipeDown(it) }
                        SettingSwitch("Haptic feedback",
                            "Follows Android's touch vibration setting.",
                            prefs.hapticFeedback) { prefs.updateHapticFeedback(it) }
                        if (prefs.hapticFeedback) VisualChoice(
                            "Haptic intensity",
                            listOf("light" to "Light", "medium" to "Medium",
                                "strong" to "Strong"),
                            prefs.hapticIntensity, columns = 3,
                            preview = { HapticPreview(it) }) {
                            prefs.updateHapticIntensity(it)
                            Haptics.pickup() }
                        Spacer(Modifier.height(12.dp))
                        SearchProviderSettings(prefs)
                    }
                    else -> {
                        StepHeader("check", "You're set up",
                            tr("Tap Change on anything to redo that step. Skipped extras can be turned on later in Settings, or when you first use them."))
                        Spacer(Modifier.height(10.dp))
                        SummaryCard("search", "Language",
                            languageDisplayName(
                                prefs.languageChoice), 1)
                        SummaryCard("layout", "Home app",
                            if (isDefaultHome) "Boo(k) is your home app"
                            else "Not set yet", 2)
                        SummaryCard("island", "Pop-up notifications",
                            when {
                                notificationAccessGranted(context) &&
                                    Settings.canDrawOverlays(context) ->
                                    "On, including over other apps"
                                notificationAccessGranted(context) ->
                                    "On in Boo(k)"
                                else -> "Off for now" }, 3)
                        SummaryCard("gesture", "Gestures & recent apps",
                            listOfNotNull(
                                if (accessibilityGranted(context))
                                    "Gestures on" else null,
                                if (hasUsageAccess(context) &&
                                    prefs.dockRecents)
                                    "Recents on" else null)
                                .joinToString(" · ")
                                .ifBlank { "Off for now" }, 4)
                        SummaryCard("search", "Nice extras",
                            listOfNotNull(
                                if (locationGranted) "Weather" else null,
                                if (calendarGranted) "Calendar" else null,
                                if (micGranted) "Voice search" else null)
                                .joinToString(" · ")
                                .ifBlank { tr("None yet — Boo(k) will ask when needed") }, 5)
                        SummaryCard("dock", "Dock",
                            tr(prefs.dockPosition.replaceFirstChar {
                                it.uppercase() }) +
                                ", ${prefs.dockSize} " + tr("icons") +
                                if (prefs.dockSmartFill)
                                    ", " + tr("smart fill on") else "", 6)
                        SummaryCard("layout", "Pages",
                            tr(if (!DeviceForm.isFoldableOrLarge(context))
                                "Full-screen"
                             else if (prefs.bookMode) "Book style"
                             else "Full-screen") + " · " +
                            tr("Left page") + ": " +
                            tr(when (prefs.leftPageMode) {
                                "news" -> "News"
                                "entertainment" -> "Entertainment"
                                "combined" -> "News + Entertainment"
                                "widgets" -> "Widgets"
                                else -> "Off" }) +
                            if (prefs.showClock)
                                " · " + tr("Clock on") else "", 7)
                        SummaryCard("appearance", "Look",
                            tr(colourSchemeOptions
                                .firstOrNull { it.first == prefs.colourScheme }
                                ?.second ?: prefs.colourScheme) + " · " +
                            tr(when (prefs.iconStyle) {
                                "materialyou" -> "Material You icons"
                                "pack" -> "Icon pack"
                                else -> "Original icons" }) +
                            if (prefs.iconStyle != "original")
                                if (prefs.iconScope == "home")
                                    " (" + tr("home pages only") + ")"
                                else " (" + tr("whole launcher") + ")"
                                else "", 8)
                        SummaryCard("gesture", "Feel",
                            if (prefs.hapticFeedback)
                                tr("Haptics") + " " +
                                    tr(prefs.hapticIntensity
                                        .replaceFirstChar {
                                            it.uppercase() })
                            else tr("Haptics off"), 9)
                        SummaryCard("search", "Web search",
                            searchProviderOf(prefs.searchProvider)
                                .name, 9)
                    }
                }
                Spacer(Modifier.height(20.dp))
            }

            // Navigation: Back / Skip (permission + home steps) / Continue
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step > 0) OutlinedButton(onClick = { step-- },
                    shape = RoundedCornerShape(50)) {
                    Text(tr("Back"), color = theme.onSheet) }
                Spacer(Modifier.weight(1f))
                if (step == 0) TextButton(onClick = { finish() }) {
                    Text(tr("Skip setup"), color = theme.onSheet.copy(alpha = .8f)) }
                if (step in 2..5) TextButton(onClick = { step++ }) {
                    Text(tr("Skip for now"), color = theme.onSheet.copy(alpha = .8f)) }
                Button(onClick = {
                    if (step >= totalSteps - 1) finish() else step++
                }, shape = RoundedCornerShape(50)) {
                    Text(tr(when (step) {
                        0 -> "Get started"
                        totalSteps - 1 -> "Finish"
                        else -> "Continue" })) }
            }
        }
    }
}

private var pendingRuntimePermission: String? = null
