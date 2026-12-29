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
 *
 * v195: slimmed to 4 steps (see WIZARD_TOTAL_STEPS).
 * The v57 steps' controls all live on in Settings —
 * nothing the old wizard offered was removed, it is
 * simply no longer asked up front.
 */

/** v195 slim wizard: 4 steps — welcome, the
 *  permissions that matter (home app + capsule),
 *  the Live Capsule intro, done. Everything else
 *  (dock, look, gestures, learning, extras) lives in
 *  Settings and asks at first use.
 *
 *  v223 (S2): 5 steps — the cross-promo step
 *  (WIZARD_PROMO_STEP) sits between the capsule
 *  intro and the summary: after Boo(k)'s own setup
 *  is complete, shown ONCE, skippable in one tap
 *  ("Not now"), never re-shown uninvited (spec
 *  §2a/§4.4). */
const val WIZARD_TOTAL_STEPS = 5

/** v223 (S2): the cross-promo step's index. The
 *  summary is always the last step. */
const val WIZARD_PROMO_STEP = 3

private fun notificationAccessGranted(context: Context): Boolean =
    IslandState.connected.value ||
        NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)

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
    // v223 (S2): promoAlreadyShown is captured at
    // THIS wizard session's start. Within the run
    // that first shows the cross-promo step, Back
    // and forward move through it normally; every
    // later run skips it in both directions, and a
    // persisted step parked on it lands on the
    // summary instead (spec §4.4).
    val promoAlreadyShown = remember { prefs.crossPromoStepShown }
    var step by remember { mutableIntStateOf(
        prefs.setupWizardStep.coerceIn(0, WIZARD_TOTAL_STEPS - 1)
            .let { if (it == WIZARD_PROMO_STEP && promoAlreadyShown)
                WIZARD_TOTAL_STEPS - 1 else it }) }
    fun stepForward(from: Int): Int {
        var n = from + 1
        if (n == WIZARD_PROMO_STEP && promoAlreadyShown) n++
        return n.coerceAtMost(WIZARD_TOTAL_STEPS - 1) }
    fun stepBack(from: Int): Int {
        var n = from - 1
        if (n == WIZARD_PROMO_STEP && promoAlreadyShown) n--
        return n.coerceAtLeast(0) }
    LaunchedEffect(step) {
        prefs.updateSetupWizardStep(step)
        // Shown = displayed: the step marks itself
        // the moment it is on screen.
        if (step == WIZARD_PROMO_STEP)
            prefs.markCrossPromoStepShown() }
    // Permission statuses refresh when returning from Android settings.
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++ }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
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
    val overlayGranted = remember(resumeTick) { Settings.canDrawOverlays(context) }
    val totalSteps = WIZARD_TOTAL_STEPS
    fun finish() { prefs.completeSetupWizard(); onFinish() }
    BackHandler { if (step > 0) step = stepBack(step) else finish() }

    @Composable
    fun StepHeader(glyph: String, title: String, body: String) {
        Surface(shape = CircleShape, color = theme.chipBg,
            modifier = Modifier.size(64.dp)
                .border(1.dp, theme.border, CircleShape)) {
            Box(contentAlignment = Alignment.Center) {
                DuoGlyph(glyph, theme.onSheet, 32.dp) }
        }
        Spacer(Modifier.height(18.dp))
        // v229 (drawing spec §11.1/§2.4):
        // step title = token headline
        // (28/700, ls -0.3, lh 34).
        Text(tr(title), color = theme.onSheet, fontSize = 28.sp,
            lineHeight = 34.sp, fontWeight = FontWeight.Bold,
            letterSpacing = (-0.3).sp)
        Spacer(Modifier.height(10.dp))
        // v229 (§11.1): body = token body
        // (16/400, lh 24).
        Text(tr(body), color = theme.onSheet.copy(alpha = .76f),
            fontSize = 16.sp, lineHeight = 24.sp)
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
        Surface(shape = RoundedCornerShape(20.dp), color = theme.chipBg,
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                .border(1.dp, theme.border, RoundedCornerShape(20.dp))
                .frostedGlass(theme, 20f)) {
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
            shadowElevation = 3.dp,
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
                        // v195 slim wizard (UX audit §13):
                        // the permissions that matter, each
                        // with its why — home app, then the
                        // two capsule permissions. Everything
                        // else asks later, at first use.
                        StepHeader("lock", "The permissions that matter",
                            tr("Three permissions do almost everything in Boo(k). Each is explained here, each is optional, and Android asks for them one at a time — Boo(k) cannot combine its prompts. Skip anything and grant it later in Settings."))
                        Spacer(Modifier.height(16.dp))
                        Text(tr("Make Boo(k) your home app"),
                            color = theme.onSheet, fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold)
                        Text(tr("Android will ask which home app to use — choose Boo(k). This is what makes the Home gesture and the cover/inner screens land here. You can change it back any time in Android Settings → Apps → Default apps → Home app."),
                            color = theme.onSheet.copy(alpha = .76f),
                            fontSize = 14.sp, lineHeight = 20.sp)
                        StatusLine(isDefaultHome,
                            "Boo(k) is your default home app.",
                            "Boo(k) is not the default home app yet.")
                        if (homeStatusMessage != null) Text(homeStatusMessage,
                            color = theme.link, fontSize = 13.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier.padding(top = 8.dp))
                        if (!isDefaultHome) {
                            Spacer(Modifier.height(14.dp))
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
                        Spacer(Modifier.height(14.dp))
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
                    2 -> {
                        // v195: capsule intro — what it is
                        // and its two essential toggles.
                        // Fine-tuning lives in Settings →
                        // Live Capsule.
                        StepHeader("island", "Meet the Live Capsule",
                            tr("When a notification arrives, the Live Capsule pops it up in the corner. Tap it to read and reply. Swipe it and it tucks into the screen edge as a thin strip — tap the strip to bring it back. The ✕ closes it. Notifications always stay first — suggestions never push in."))
                        Spacer(Modifier.height(18.dp))
                        Surface(shape = RoundedCornerShape(20.dp),
                            color = theme.chipBg,
                            shadowElevation = 3.dp,
                            modifier = Modifier.fillMaxWidth()
                                .border(1.dp, theme.border,
                                    RoundedCornerShape(20.dp))
                                .frostedGlass(theme, 20f)) {
                        Column(Modifier.padding(horizontal = 16.dp,
                            vertical = 6.dp)) {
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
                        Spacer(Modifier.height(12.dp))
                        Text(tr("Fine-tune the capsule any time in Settings → Live Capsule."),
                            color = theme.onSheet.copy(alpha = .68f),
                            fontSize = 12.sp)
                    }
                    3 -> {
                        // v223 (S2): the cross-promo
                        // step (spec §2a) — the
                        // family deck after Boo(k)'s
                        // own setup, shown once,
                        // "Not now" in the nav row
                        // skips it. The deck renders
                        // its own §5.1 intro.
                        Text(tr("Meet the family"),
                            color = theme.onSheet, fontSize = 28.sp,
                            lineHeight = 34.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp) // v229 (§11.1 headline)
                        Spacer(Modifier.height(14.dp))
                        CrossPromoSetupStep()
                    }
                    else -> {
                        StepHeader("check", "You're set up",
                            tr("That's everything essential. The dock, the look, gestures and learning all live in Settings — change anything any time, and Boo(k) will ask when a feature first needs a permission."))
                        Spacer(Modifier.height(10.dp))
                        SummaryCard("layout", "Home app",
                            if (isDefaultHome) "Boo(k) is your home app"
                            else "Not set yet", 1)
                        SummaryCard("island", "Pop-up notifications",
                            when {
                                notificationAccessGranted(context) &&
                                    Settings.canDrawOverlays(context) ->
                                    "On, including over other apps"
                                notificationAccessGranted(context) ->
                                    "On in Boo(k)"
                                else -> "Off for now" }, 1)
                        if (onOpenTutorial != null) {
                            Spacer(Modifier.height(14.dp))
                            OutlinedButton(onClick = {
                                onOpenTutorial()
                            }, shape = RoundedCornerShape(50)) {
                                Text(tr("Start tutorial"),
                                    color = theme.onSheet) }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }

            // Navigation: Back / Skip (permission + home steps) / Continue
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step > 0) OutlinedButton(onClick = { step = stepBack(step) },
                    shape = RoundedCornerShape(50)) {
                    Text(tr("Back"), color = theme.onSheet) }
                Spacer(Modifier.weight(1f))
                if (step == 0) TextButton(onClick = { finish() }) {
                    Text(tr("Skip setup"), color = theme.onSheet.copy(alpha = .8f)) }
                if (step in 1 until totalSteps - 1) TextButton(onClick = { step = stepForward(step) }) {
                    // v223 (S2): on the cross-promo
                    // step the skip is the spec's
                    // "Not now" (§5.1).
                    Text(tr(if (step == WIZARD_PROMO_STEP) "Not now"
                        else "Skip for now"),
                        color = theme.onSheet.copy(alpha = .8f)) }
                Button(onClick = {
                    if (step >= totalSteps - 1) finish() else step = stepForward(step)
                }, shape = RoundedCornerShape(50)) {
                    Text(tr(when (step) {
                        0 -> "Get started"
                        totalSteps - 1 -> "Finish"
                        else -> "Continue" })) }
            }
        }
    }
}

