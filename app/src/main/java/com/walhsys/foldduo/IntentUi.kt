package com.walhsys.foldduo

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * v132 Intent Engine user controls and feedback.
 * Stable Boo(k) chrome, contextual intelligence: the
 * engine changes ranking/reasons, never the layout.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IntentEngineSettings(prefs: Prefs) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var snapshot by remember {
        mutableStateOf<IntentStore.Snapshot?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    val paused = prefs.intentPausedUntil >
        System.currentTimeMillis()

    LaunchedEffect(SuggestionRefresh.tick,
        prefs.intentEngineEnabled, prefs.intentSensitivity,
        prefs.hiddenApps) {
        snapshot = withContext(Dispatchers.IO) {
            val apps = refreshAppsIfStale(context)
                .filter { appKey(it) !in prefs.hiddenApps }
            IntentStore.snapshot(context, apps)
        }
    }

    Text(tr("Boo(k) learns what you are likely to do next from app launches, time of day, app order and which screen you are using. Habits are learned separately for each screen, so cover-screen behaviour does not overwrite inner-screen behaviour."),
        color = theme.onSheet.copy(alpha = .72f),
        fontSize = 13.sp, lineHeight = 19.sp)
    Text(tr("Everything stays on this phone. No account and no analytics upload. Boo(k) apps on this device can sync suggestions with each other automatically; search text, notification text, calendar titles and precise location are not stored by the Intent Engine."),
        color = theme.onSheet.copy(alpha = .72f),
        fontSize = 13.sp, lineHeight = 19.sp,
        modifier = Modifier.padding(top = 8.dp))
    Spacer(Modifier.height(8.dp))
    SettingSwitch("Intent Engine",
        "Context-aware dock, For now and search ranking.",
        prefs.intentEngineEnabled) {
        prefs.updateIntentEngineEnabled(it) }
    if (prefs.intentEngineEnabled) {
        Row(verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 6.dp)) {
            Column(Modifier.weight(1f)) {
                Text(tr(if (paused) "Learning paused"
                        else "Learning active"),
                    color = theme.onSheet, fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold)
                Text(tr(if (paused)
                    "Suggestions use the plain fallback until learning resumes."
                    else "Pause stops new learning and contextual ranking."),
                    color = theme.onSheet.copy(alpha = .68f),
                    fontSize = 12.sp, lineHeight = 17.sp)
            }
            Spacer(Modifier.width(10.dp))
            OutlinedButton(onClick = {
                prefs.updateIntentPausedUntil(
                    if (paused) 0L else System.currentTimeMillis() +
                        7L * 24 * 3600_000L)
            }, shape = RoundedCornerShape(50)) {
                Text(tr(if (paused) "Resume" else "Pause for 7 days"),
                    color = theme.onSheet)
            }
        }
        Text(tr("Sync with Boo(k) Browser and your other devices lives in Privacy & learning \u203a Sync."),
            color = theme.onSheet.copy(alpha = .65f),
            fontSize = 12.sp, lineHeight = 17.sp,
            modifier = Modifier.padding(vertical = 6.dp))
        SettingSwitch("For now in the capsule",
            "Show one smart suggestion under expanded notifications. Notifications stay first; it never expands the capsule by itself.",
            prefs.intentCapsuleEnabled) {
            prefs.updateIntentCapsuleEnabled(it) }
        // v146 describe-it search example (settings
        // surface; learning follows the same consent
        // and reset as the rest of the Intent Engine).
        Text(tr("Describe-it search"),
            color = theme.onSheet, fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 10.dp))
        Text(tr("In search, describe what you need — \"edit my photos\", \"connect my headphones\" — instead of the exact name. Boo(k) explains each match and learns your pick on this phone only; your words are never stored."),
            color = theme.onSheet.copy(alpha = .65f),
            fontSize = 12.sp, lineHeight = 17.sp,
            modifier = Modifier.padding(bottom = 6.dp))
        SettingSwitch("Show suggestion reasons",
            "Explain suggestions where there is room.",
            prefs.intentShowReasons) {
            prefs.updateIntentShowReasons(it) }
        Text(tr("Suggestion strength"), color = theme.onSheet,
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
        FlowRow(horizontalArrangement =
            androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            verticalArrangement =
            androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)) {
            listOf("gentle" to "Gentle",
                "balanced" to "Balanced",
                "strong" to "Strong").forEach { (id, label) ->
                DuoChip(label, prefs.intentSensitivity == id) {
                    prefs.updateIntentSensitivity(id) }
            }
        }
        Text(tr("Gentle changes ranking less. Strong lets time, screen and app order matter more."),
            color = theme.onSheet.copy(alpha = .68f),
            fontSize = 12.sp, lineHeight = 17.sp,
            modifier = Modifier.padding(top = 8.dp))
    }

    Spacer(Modifier.height(16.dp))
    Text(tr("Learned patterns"), color = theme.onSheet,
        fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    val snap = snapshot
    if (snap == null || !snap.hasProfile || snap.top.isEmpty()) {
        Text(tr("Still learning. Suggestions improve as you open apps from Boo(k)."),
            color = theme.onSheet.copy(alpha = .68f),
            fontSize = 13.sp, lineHeight = 18.sp,
            modifier = Modifier.padding(top = 6.dp))
    } else {
        Text(tr("Top suggestions for this screen and time:"),
            color = theme.onSheet.copy(alpha = .68f),
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp))
        snap.top.take(6).forEach { (app, ranking) ->
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
                    .padding(vertical = 5.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(app.label, color = theme.onSheet,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1)
                    IntentStore.reasonText(ranking,
                        snap.top.map { it.first })?.let { reason ->
                        Text(reason,
                            color = theme.onSheet.copy(alpha = .65f),
                            fontSize = 12.sp, maxLines = 1)
                    }
                }
                TextButton(onClick = {
                    IntentStore.feedback(context,
                        app.packageName, IntentFeedback.FORGET)
                }) {
                    Text(tr("Forget"), color = theme.onSheet,
                        fontSize = 13.sp)
                }
            }
        }
    }
    if (!snap?.suppressed.isNullOrEmpty()) {
        Spacer(Modifier.height(12.dp))
        Text(tr("Not suggested"), color = theme.onSheet,
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        snap!!.suppressed.forEach { app ->
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
                    .padding(vertical = 5.dp)) {
                Text(app.label, color = theme.onSheet,
                    fontSize = 15.sp, modifier = Modifier.weight(1f),
                    maxLines = 1)
                TextButton(onClick = {
                    IntentStore.feedback(context,
                        app.packageName,
                        IntentFeedback.ALLOW_AGAIN)
                }) {
                    Text(tr("Allow again"), color = theme.onSheet,
                        fontSize = 13.sp)
                }
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    OutlinedButton(onClick = { confirmReset = true },
        shape = RoundedCornerShape(50)) {
        Text(tr("Reset Intent Engine"), color = theme.onSheet)
    }
    Text(tr("Reset clears only Intent Engine learning and feedback. Discover interests, layout and settings stay as they are."),
        color = theme.onSheet.copy(alpha = .68f),
        fontSize = 12.sp, lineHeight = 17.sp,
        modifier = Modifier.padding(top = 8.dp))

    if (confirmReset) AlertDialog(
        onDismissRequest = { confirmReset = false },
        title = { Text(tr("Reset Intent Engine?")) },
        text = { Text(tr("Boo(k) will forget learned app patterns and suggestion feedback on this phone. This cannot be undone.")) },
        confirmButton = {
            Button(onClick = {
                confirmReset = false
                IntentStore.reset(context)
            }) { Text(tr("Reset")) }
        },
        dismissButton = {
            TextButton(onClick = { confirmReset = false }) {
                Text(tr("Cancel")) }
        })
}

/** v154 (Barney: "launcher does not have sync
 *  settings"): obvious Sync leaf under Privacy &
 *  learning. Same-device auto-recognition (no
 *  pairing), pause/off, Your devices; adding
 *  another device is parked honestly until the
 *  cross-device brick lands — no fake QR/import. */
@Composable
fun SyncSettings(prefs: Prefs) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    val store = remember { BookSyncStore(context) }
    var syncOn by remember { mutableStateOf(store.syncEnabled) }
    var autoOn by remember { mutableStateOf(store.autoEnabled) }
    var status by remember { mutableStateOf(store.lastStatus) }
    val browserInstalled = remember {
        try {
            context.packageManager
                .getPackageInfo(BROWSER_PACKAGE, 0); true
        } catch (e: Exception) { false } }
    LaunchedEffect(syncOn, autoOn) {
        status = withContext(Dispatchers.IO) {
            if (syncOn && autoOn)
                joinSameDeviceApps(context, store)
            else intentSyncStatusLabel(syncOn, autoOn,
                emptyList()) } }
    Text(tr("Intent Engine sync is on automatically between Boo(k) apps on this device — they recognise each other, no pairing and no account. Browsing suggestions can appear in For now, and app suggestions go to the browser. Nothing leaves this phone."),
        color = theme.onSheet.copy(alpha = .72f),
        fontSize = 13.sp, lineHeight = 19.sp)
    if (status.isNotBlank())
        Text(tr(status),
            color = theme.onSheet.copy(alpha = .65f),
            fontSize = 12.sp, lineHeight = 17.sp,
            modifier = Modifier.padding(top = 8.dp))
    Spacer(Modifier.height(8.dp))
    SettingSwitch("Sync",
        "Pause or turn off all Intent Engine sync.",
        syncOn) {
        syncOn = it; store.syncEnabled = it }
    if (syncOn) SettingSwitch(
        "Sync with Boo(k) apps on this device",
        "Boo(k) Browser and Launcher recognise each other automatically — no pairing. Browsing suggestions can appear in For now, and app suggestions go to the browser. Nothing leaves this phone.",
        autoOn) {
        autoOn = it; store.autoEnabled = it }
    Spacer(Modifier.height(14.dp))
    Text(tr("Your devices"), color = theme.onSheet,
        fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    Text(tr("This device") + " \u00b7 " +
            tr("Boo(k) Launcher"),
        color = theme.onSheet, fontSize = 14.sp,
        modifier = Modifier.padding(top = 8.dp))
    Text(tr(if (browserInstalled)
            "Boo(k) Browser \u00b7 recognised automatically on this device"
        else "Boo(k) Browser is not installed on this device"),
        color = theme.onSheet.copy(alpha = .68f),
        fontSize = 13.sp, lineHeight = 18.sp,
        modifier = Modifier.padding(top = 4.dp))
    Spacer(Modifier.height(14.dp))
    Text(tr("Add another device"), color = theme.onSheet,
        fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    Text(tr("Coming in a later update: add a phone or tablet with a QR code so your devices sync with each other. It is not available yet, so there is nothing to set up here today."),
        color = theme.onSheet.copy(alpha = .68f),
        fontSize = 13.sp, lineHeight = 18.sp,
        modifier = Modifier.padding(top = 6.dp))
}

@Composable
fun IntentFeedbackDialog(app: AppEntry, apps: List<AppEntry>,
                         onDismiss: () -> Unit) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var ranking by remember(app.packageName) {
        mutableStateOf<IntentRanking?>(null) }
    var loaded by remember(app.packageName) {
        mutableStateOf(false) }
    LaunchedEffect(app.packageName, SuggestionRefresh.tick) {
        ranking = withContext(Dispatchers.IO) {
            IntentStore.rankingFor(context, app, apps) }
        loaded = true
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(app.label) },
        text = {
            Column {
                Text(tr("Why this?"),
                    fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(6.dp))
                Text(if (!loaded) tr("Checking…")
                    else IntentStore.reasonText(ranking, apps)
                        ?: tr("This app is currently not suggested."),
                    color = theme.onSheet.copy(alpha = .75f),
                    lineHeight = 19.sp)
                Spacer(Modifier.height(8.dp))
                Text(tr("Feedback is stored only on this phone and changes future ranking."),
                    color = theme.onSheet.copy(alpha = .65f),
                    fontSize = 12.sp, lineHeight = 17.sp)
            }
        },
        confirmButton = {
            Column {
                TextButton(onClick = {
                    IntentStore.feedback(context, app.packageName,
                        IntentFeedback.NOT_NOW)
                    onDismiss()
                }) { Text(tr("Not now")) }
                TextButton(onClick = {
                    IntentStore.feedback(context, app.packageName,
                        IntentFeedback.DONT_SUGGEST)
                    onDismiss()
                }) { Text(tr("Don't suggest this")) }
                TextButton(onClick = {
                    IntentStore.feedback(context, app.packageName,
                        IntentFeedback.ALLOW_AGAIN)
                    onDismiss()
                }) { Text(tr("Allow again")) }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Close")) }
        })
}

/** v145: capsule smart-card eligibility. Sensitive
 *  categories, locked/hidden apps and apps already
 *  in the capsule as notifications never appear;
 *  a suggestion needs real evidence, not the
 *  still-learning fallback. Pure, tested. */
fun capsuleIntentEligible(category: String,
                          locked: Boolean,
                          hidden: Boolean,
                          inCapsule: Boolean): Boolean =
    !locked && !hidden && !inCapsule &&
        category != "Finance" && category != "Health"
fun capsuleIntentRelevant(ranking: IntentRanking): Boolean =
    ranking.reason != IntentReason.NEW &&
        ranking.evidence >= 2.0 &&
        ranking.confidence >= 0.25

/** v145 (Barney): Intent Engine in the expanded
 *  capsule — one For now / Continue smart card
 *  under the notification bubbles, identical home
 *  and overlay (same SideIsland). Notifications
 *  stay primary; the card never auto-expands the
 *  capsule, adds no minimised clutter, and only
 *  appears with real evidence while the engine is
 *  on, unpaused and the capsule toggle is on.
 *  Tap opens the app; Why this? expands inline
 *  (no dialog — this also runs in the overlay
 *  window) with the existing Not now / Don't
 *  suggest feedback, stored only on-device by
 *  IntentStore. No new permission or telemetry. */
/** v148 (Barney: For now capsule not displayed
 *  without a notification): the pick lives in
 *  shared state, probed by whichever surface is
 *  composed (home or overlay), so the capsule
 *  itself can show minimised with ZERO
 *  notifications when a relevant suggestion
 *  exists and the toggle is on. Tap expands to
 *  the card; pancake/dwell rules unchanged; it
 *  never auto-expands and adds no clutter when
 *  notifications exist (same footer card). */
object CapsuleIntentState {
    var pick by mutableStateOf<
        Pair<AppEntry, IntentRanking>?>(null)
    var pickApps by mutableStateOf<List<AppEntry>>(
        emptyList())
    var dismissedPkg: String? = null
    val shown: Boolean get() =
        (pick != null &&
            pick!!.first.packageName != dismissedPkg) ||
            BrowsingForNowState.pick != null
}

/** Capsule visible with no notifications iff a
 *  relevant For now pick exists. Pure, tested. */
fun capsuleIntentOnlyShown(hasEvents: Boolean,
                           hasPick: Boolean,
                           toggleOn: Boolean): Boolean =
    hasEvents || (hasPick && toggleOn)

@Composable
fun CapsuleIntentProbe(prefs: Prefs,
                       events: List<IslandEvent>) {
    val context = LocalContext.current
    val capsulePkgs = events.map { it.pkg }.toSet()
    val enabled = prefs.intentEngineEnabled &&
        prefs.intentCapsuleEnabled &&
        prefs.intentPausedUntil <=
            System.currentTimeMillis()
    LaunchedEffect(enabled, SuggestionRefresh.tick,
            capsulePkgs, prefs.intentSensitivity,
            prefs.hiddenApps) {
        if (!enabled) {
            CapsuleIntentState.pick = null
            return@LaunchedEffect
        }
        val loaded = withContext(Dispatchers.IO) {
            if (!IntentStore.active(context)) null
            else {
                val apps = refreshAppsIfStale(context)
                    .filter { app ->
                        capsuleIntentEligible(
                            app.category,
                            AppLockGate.isLocked(context, app),
                            appKey(app) in prefs.hiddenApps,
                            app.packageName in capsulePkgs) &&
                            app.packageName !=
                                context.packageName &&
                            app.packageName !=
                                CapsuleIntentState
                                    .dismissedPkg }
                val ranked = IntentStore.rankApps(
                    context, apps,
                    excludedPackages = capsulePkgs +
                        context.packageName, limit = 8)
                ranked.firstOrNull {
                    capsuleIntentRelevant(it.second) }
                    ?.let { it to apps }
            }
        }
        CapsuleIntentState.pick = loaded?.first
        CapsuleIntentState.pickApps =
            loaded?.second ?: emptyList()
        // v153: browsing For now from Boo(k)
        // Browser same-device sync.
        withContext(Dispatchers.IO) {
            refreshBrowsingForNow(context,
                BookSyncStore(context)) }
    }
}

@Composable
fun CapsuleIntentCard(prefs: Prefs,
                      events: List<IslandEvent>) {
    if (!prefs.intentEngineEnabled ||
            !prefs.intentCapsuleEnabled ||
            prefs.intentPausedUntil >
                System.currentTimeMillis()) return
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var whyOpen by remember { mutableStateOf(false) }
    val pickApps = CapsuleIntentState.pickApps
    val appPick = CapsuleIntentState.pick
    if (appPick == null) {
        BrowsingForNowCard(prefs)
        return
    }
    val (app, ranking) = appPick
    if (app.packageName ==
            CapsuleIntentState.dismissedPkg) return
    androidx.compose.material3.Surface(
        shape = RoundedCornerShape(24.dp),
        color = theme.islandBg,
        shadowElevation = 10.dp,
        // v146: surface/radius/frosted glass match
        // the notification bubbles, border is the
        // Suggested/For now language — BookAiPurple
        // 1.5dp like the suggested dock icon frame,
        // sparkle in the header like the Suggested
        // widget (Barney: smarter, like other
        // suggested in launcher).
        modifier = Modifier.fillMaxWidth()
            .padding(top = 2.dp)
            .border(1.5.dp,
                BookAiPurple.copy(alpha = .9f),
                RoundedCornerShape(24.dp))
            .frostedGlass(theme, 24f)) {
        // v146 layout (Barney screenshot): header
        // row (For now · Continue + close), then
        // icon + label + FULL reason wrapping,
        // then Why this? on its own row — nothing
        // cramped against the dock or clipped to
        // one line. Identical home and overlay.
        Column(Modifier.padding(
                horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DuoGlyph("sparkle", BookAiPurple, 14.dp)
                Spacer(Modifier.width(6.dp))
                Text(tr("For now") + " · " +
                        tr("Continue"),
                    color = theme.onIsland
                        .copy(alpha = .65f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    CapsuleIntentState.dismissedPkg =
                        app.packageName
                    CapsuleIntentState.pick = null
                    IntentStore.feedback(context,
                        app.packageName,
                        IntentFeedback.NOT_NOW) },
                    contentPadding =
                        androidx.compose.foundation.layout
                            .PaddingValues(
                                horizontal = 8.dp,
                                vertical = 4.dp)) {
                    Text("✕", color = theme.onIsland,
                        fontSize = 14.sp) }
            }
            Row(verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth()
                    .clickable {
                        IslandState.minimise()
                        launchApp(context, app) }
                    .padding(top = 4.dp)) {
                AppIcon(app, showLabel = false,
                    onLongPress = {},
                    iconSize = 40f,
                    dragManaged = true,
                    suggested = true,
                    a11yEnabled = false)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(app.label,
                        color = theme.onIsland,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        lineHeight = 19.sp)
                    if (prefs.intentShowReasons)
                        IntentStore.reasonText(
                            ranking, pickApps)
                            ?.let { reason ->
                            Text(reason,
                                color = theme.onIsland
                                    .copy(alpha = .65f),
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                softWrap = true,
                                modifier = Modifier
                                    .padding(top = 2.dp)) }
                }
            }
            Row(Modifier.padding(top = 6.dp)) {
                TextButton(onClick = {
                    whyOpen = !whyOpen },
                    contentPadding =
                        androidx.compose.foundation.layout
                            .PaddingValues(
                                horizontal = 8.dp,
                                vertical = 4.dp)) {
                    Text(tr("Why this?"),
                        color = theme.onIsland,
                        fontSize = 12.sp) }
            }
            if (whyOpen) {
                Text(IntentStore.reasonText(ranking, pickApps)
                        ?: tr("This app is currently not suggested."),
                    color = theme.onIsland.copy(alpha = .75f),
                    fontSize = 12.sp, lineHeight = 17.sp,
                    softWrap = true,
                    modifier = Modifier.padding(top = 6.dp))
                Row {
                    TextButton(onClick = {
                        CapsuleIntentState.dismissedPkg =
                            app.packageName
                        CapsuleIntentState.pick = null
                        IntentStore.feedback(context,
                            app.packageName,
                            IntentFeedback.NOT_NOW) }) {
                        Text(tr("Not now"),
                            color = theme.onIsland,
                            fontSize = 12.sp) }
                    TextButton(onClick = {
                        CapsuleIntentState.dismissedPkg =
                            app.packageName
                        CapsuleIntentState.pick = null
                        IntentStore.feedback(context,
                            app.packageName,
                            IntentFeedback.DONT_SUGGEST) }) {
                        Text(tr("Don't suggest this"),
                            color = theme.onIsland,
                            fontSize = 12.sp) }
                }
            }
        }
    }
    BrowsingForNowCard(prefs)
}

/** v153: browsing For now card (browser.suggestions
 *  via same-device auto-recognition sync). Same
 *  purple Suggested language, Why this? / Not now /
 *  Don't suggest, tap opens the host in Boo(k)
 *  Browser. Host/title/reason only — no private
 *  data, raw searches or full URLs ever arrive. */
@Composable
fun BrowsingForNowCard(prefs: Prefs) {
    if (!prefs.intentEngineEnabled ||
            !prefs.intentCapsuleEnabled ||
            prefs.intentPausedUntil >
                System.currentTimeMillis()) return
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var whyOpen by remember { mutableStateOf(false) }
    val pick = BrowsingForNowState.pick ?: return
    androidx.compose.material3.Surface(
        shape = RoundedCornerShape(24.dp),
        color = theme.islandBg,
        shadowElevation = 10.dp,
        modifier = Modifier.fillMaxWidth()
            .padding(top = 2.dp)
            .border(1.5.dp,
                BookAiPurple.copy(alpha = .9f),
                RoundedCornerShape(24.dp))
            .frostedGlass(theme, 24f)) {
        Column(Modifier.padding(
                horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment =
                    Alignment.CenterVertically) {
                DuoGlyph("sparkle", BookAiPurple, 14.dp)
                Spacer(Modifier.width(6.dp))
                Text(tr("For now") + " · " +
                        tr("Continue browsing"),
                    color = theme.onIsland
                        .copy(alpha = .65f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    browsingFeedback(context, pick.host,
                        dontSuggest = false) },
                    contentPadding =
                        androidx.compose.foundation.layout
                            .PaddingValues(
                                horizontal = 8.dp,
                                vertical = 4.dp)) {
                    Text("✕", color = theme.onIsland,
                        fontSize = 14.sp) }
            }
            Column(Modifier.fillMaxWidth()
                    .clickable {
                        IslandState.minimise()
                        val intent = android.content
                            .Intent(
                                android.content.Intent
                                    .ACTION_VIEW,
                                android.net.Uri.parse(
                                    "https://" + pick.host))
                            .setPackage(BROWSER_PACKAGE)
                            .addFlags(
                                android.content.Intent
                                    .FLAG_ACTIVITY_NEW_TASK)
                        try {
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            try {
                                context.startActivity(
                                    android.content.Intent(
                                        android.content
                                            .Intent
                                            .ACTION_VIEW,
                                        android.net.Uri
                                            .parse("https://" +
                                                pick.host))
                                        .addFlags(
                                            android.content
                                                .Intent
                                                .FLAG_ACTIVITY_NEW_TASK))
                            } catch (e2: Exception) { }
                        } }
                    .padding(top = 4.dp)) {
                Text(pick.title,
                    color = theme.onIsland,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2, lineHeight = 19.sp)
                Text(pick.host,
                    color = theme.onIsland
                        .copy(alpha = .65f),
                    fontSize = 12.sp, lineHeight = 17.sp,
                    modifier = Modifier.padding(top = 2.dp))
                if (prefs.intentShowReasons &&
                        pick.reason.isNotBlank())
                    Text(pick.reason,
                        color = theme.onIsland
                            .copy(alpha = .65f),
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        softWrap = true,
                        modifier = Modifier
                            .padding(top = 2.dp))
            }
            Row(Modifier.padding(top = 6.dp)) {
                TextButton(onClick = { whyOpen = !whyOpen },
                    contentPadding =
                        androidx.compose.foundation.layout
                            .PaddingValues(
                                horizontal = 8.dp,
                                vertical = 4.dp)) {
                    Text(tr("Why this?"),
                        color = theme.onIsland,
                        fontSize = 12.sp) }
            }
            if (whyOpen) {
                Text(pick.reason.ifBlank {
                        tr("From your browsing in Boo(k) Browser on this device.") },
                    color = theme.onIsland.copy(alpha = .75f),
                    fontSize = 12.sp, lineHeight = 17.sp,
                    softWrap = true,
                    modifier = Modifier.padding(top = 6.dp))
                Row {
                    TextButton(onClick = {
                        browsingFeedback(context,
                            pick.host,
                            dontSuggest = false) }) {
                        Text(tr("Not now"),
                            color = theme.onIsland,
                            fontSize = 12.sp) }
                    TextButton(onClick = {
                        browsingFeedback(context,
                            pick.host,
                            dontSuggest = true) }) {
                        Text(tr("Don't suggest this"),
                            color = theme.onIsland,
                            fontSize = 12.sp) }
                }
            }
        }
    }
}
