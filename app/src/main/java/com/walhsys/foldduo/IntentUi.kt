package com.walhsys.foldduo

import com.walhsys.bookcore.sync.BROWSER_PACKAGE
import com.walhsys.bookcore.sync.FeedbackAction
import com.walhsys.bookcore.sync.FeedbackSubjectKind
import com.walhsys.bookcore.sync.SYNC_REASON_CERT_MISMATCH
import com.walhsys.bookcore.sync.SYNC_REASON_PAUSED
import com.walhsys.bookcore.sync.SiblingLinkStatus
import com.walhsys.bookcore.sync.ecosystemSiblings
import com.walhsys.bookcore.sync.intentNetworkHeadline
import com.walhsys.bookcore.sync.intentSyncStatusLabel
import com.walhsys.bookcore.sync.pairingCode
import com.walhsys.bookcore.sync.parsePairingCode
import com.walhsys.bookcore.sync.parseSiblingLink
import com.walhsys.bookcore.sync.siblingLinkLabel
import com.walhsys.bookcore.sync.siblingLinkStatus
import com.walhsys.bookcore.sync.syncRefusalLabel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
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
    // v215 (§6): the fleet-merged concept profile for
    // the Learned interests list (top concepts by
    // effective weight + the dontSuggest set).
    var fleet by remember { mutableStateOf<Pair<
        List<Pair<String, Double>>, Set<String>>?>(null) }
    // v243 (S-HOST-ALLOW-AGAIN): the vetoed hosts
    // for the Not suggested websites rows — read
    // through browsingSuppressedHosts, the same
    // set the capsule filter suppresses by, so
    // the list can never drift from the filter.
    var vetoedHosts by remember {
        mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(SuggestionRefresh.tick,
        prefs.intentEngineEnabled) {
        vetoedHosts = withContext(Dispatchers.IO) {
            val store = BookSyncStore(context)
            browsingSuppressedHosts(
                store.suppressedHosts,
                store.notNowHosts,
                fleetFeedbackStateCached(store),
                System.currentTimeMillis()).sorted()
        }
    }
    LaunchedEffect(SuggestionRefresh.tick,
        prefs.intentEngineEnabled) {
        fleet = withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val profile = LearningStore.mergedProfile(
                context, now)
            val tops = profile.positive.keys
                .map { it to profile.effectiveWeight(it, now) }
                .filter { it.second > 0.0 }
                .sortedByDescending { it.second }
                .take(8)
            tops to profile.dontSuggest
        }
    }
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
    Text(tr("No account, no analytics, no server — your learning stays yours, synced encrypted between your own devices only."),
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
        // v215 (§8 predictive search): the per-app off
        // switch + the §7 on-device scoreboard.
        Text(tr("Predictive search"),
            color = theme.onSheet, fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 10.dp))
        Text(tr("Search suggests apps, settings and topics before you finish typing, ranked by what the Intent Engine has learned across your Boo(k) apps. Predictions are worked out on this phone; what you type is never stored or sent anywhere — only the concepts of a result you actually pick are learned."),
            color = theme.onSheet.copy(alpha = .65f),
            fontSize = 12.sp, lineHeight = 17.sp,
            modifier = Modifier.padding(bottom = 6.dp))
        SettingSwitch("Predictive search",
            "Suggest as you type in Boo(k) Search.",
            prefs.predictiveSearchEnabled) {
            prefs.updatePredictiveSearchEnabled(it) }
        val board = LearningStore.scoreboard(context)
        Text(tr(predictiveScoreboardText(board.first,
                board.second, board.third)),
            color = theme.onSheet.copy(alpha = .65f),
            fontSize = 12.sp, lineHeight = 17.sp,
            modifier = Modifier.padding(top = 4.dp,
                bottom = 6.dp))
        // v216 (Intent Search, Option C of record):
        // the module's shipped settings copy, rendered
        // verbatim — the default-panel line, the
        // pending third seat, the opt-in list, Qwant's
        // unverified status and the opt-in warning all
        // live in the shared module so no Boo(k) app
        // can drift into different wording.
        Text(tr("Intent Search"),
            color = theme.onSheet, fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 10.dp))
        Text(com.walhsys.bookcore.intentsearch
                .IntentSearchCopy.DEFAULT_PANEL_LINE,
            color = theme.onSheet.copy(alpha = .65f),
            fontSize = 12.sp, lineHeight = 17.sp,
            modifier = Modifier.padding(bottom = 6.dp))
        Text(com.walhsys.bookcore.intentsearch
                .IntentSearchCopy.PENDING_SEAT_LINE,
            color = theme.onSheet.copy(alpha = .65f),
            fontSize = 12.sp, lineHeight = 17.sp,
            modifier = Modifier.padding(bottom = 6.dp))
        SettingSwitch("Intent Search",
            "Ask DuckDuckGo and Bing together in search.",
            prefs.intentSearchEnabled) {
            prefs.updateIntentSearchEnabled(it) }
        Text(com.walhsys.bookcore.intentsearch
                .IntentSearchCopy.OPT_IN_LINE,
            color = theme.onSheet.copy(alpha = .65f),
            fontSize = 12.sp, lineHeight = 17.sp,
            modifier = Modifier.padding(top = 4.dp,
                bottom = 6.dp))
        for (engineId in com.walhsys.bookcore
                .intentsearch.IntentSearchSettings
                .OPT_IN_ENGINES) {
            SettingSwitch(
                INTENT_SEARCH_OPT_IN_NAMES[engineId]
                    ?: engineId,
                if (engineId == "qwant")
                    com.walhsys.bookcore.intentsearch
                        .IntentSearchCopy
                        .QWANT_UNVERIFIED_LINE
                else
                    "No adapter for this engine yet " +
                        "in this build.",
                engineId in prefs.intentSearchOptIns) {
                    on ->
                prefs.intentSearchOptIns =
                    if (on) prefs.intentSearchOptIns +
                        engineId
                    else prefs.intentSearchOptIns -
                        engineId
            }
        }
        if (prefs.intentSearchOptIns.isNotEmpty())
            Text(com.walhsys.bookcore.intentsearch
                    .IntentSearchCopy.OPT_IN_WARNING,
                color = theme.onSheet.copy(alpha = .65f),
                fontSize = 12.sp, lineHeight = 17.sp,
                modifier = Modifier.padding(top = 4.dp,
                    bottom = 6.dp))
        Text(tr("Learning strength"), color = theme.onSheet,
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
    if (!snap?.suppressed.isNullOrEmpty() ||
            vetoedHosts.isNotEmpty()) {
        Spacer(Modifier.height(12.dp))
        Text(tr("Not suggested"), color = theme.onSheet,
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        snap?.suppressed?.forEach { app ->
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
        // v243 (S-HOST-ALLOW-AGAIN): the websites
        // rows — every host the browsing filter
        // currently suppresses (browsingSuppressed
        // Hosts: local don't-suggest, in-window
        // not-now, and the fleet fold's vetoes),
        // each with the package rows' own Allow
        // again. browsingAllowAgain clears both
        // local sets AND authors the fleet act —
        // either half alone would leave the veto
        // alive on one side.
        vetoedHosts.forEach { host ->
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
                    .padding(vertical = 5.dp)) {
                Text(host, color = theme.onSheet,
                    fontSize = 15.sp, modifier = Modifier.weight(1f),
                    maxLines = 1)
                TextButton(onClick = {
                    browsingAllowAgain(context, host)
                }) {
                    Text(tr("Allow again"), color = theme.onSheet,
                        fontSize = 13.sp)
                }
            }
        }
    }
    // v215 (§6): Learned interests — the concept
    // profile the whole fleet shares (this Launcher's
    // own signals merged with every Boo(k) app's,
    // incl. the Browser's). Visible, correctable
    // (Forget = dontSuggest, the hard ban) and erased
    // by Reset below / Wipe my data (L1).
    val fleetNow = fleet
    if (fleetNow != null &&
            (fleetNow.first.isNotEmpty() ||
                fleetNow.second.isNotEmpty())) {
        Spacer(Modifier.height(16.dp))
        Text(tr("Learned interests (all Boo(k) apps)"),
            color = theme.onSheet, fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold)
        Text(tr("Topics the Intent Engine has learned from every Boo(k) app together — launches here, reading and searching in the Browser. Only topic weights are kept, never what you typed or read. Forget removes a topic from suggestions everywhere."),
            color = theme.onSheet.copy(alpha = .68f),
            fontSize = 12.sp, lineHeight = 17.sp,
            modifier = Modifier.padding(top = 6.dp,
                bottom = 4.dp))
        fleetNow.first.forEach { (id, weight) ->
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
                    .padding(vertical = 5.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(conceptDisplayName(id),
                        color = theme.onSheet,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1)
                    Text(tr("Interest weight") +
                        " ${"%.1f".format(weight)}",
                        color = theme.onSheet
                            .copy(alpha = .65f),
                        fontSize = 12.sp, maxLines = 1)
                }
                TextButton(onClick = {
                    LearningStore.setDontSuggest(context,
                        id, true)
                    SuggestionRefresh.tick++
                }) {
                    Text(tr("Forget"), color = theme.onSheet,
                        fontSize = 13.sp)
                }
            }
        }
        fleetNow.second.forEach { id ->
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
                    .padding(vertical = 5.dp)) {
                Text(conceptDisplayName(id),
                    color = theme.onSheet, fontSize = 15.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 1)
                TextButton(onClick = {
                    LearningStore.setDontSuggest(context,
                        id, false)
                    SuggestionRefresh.tick++
                }) {
                    Text(tr("Allow again"),
                        color = theme.onSheet,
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
        containerColor = LocalDuoTheme.current.sheetSolid,
        titleContentColor = LocalDuoTheme.current.onSheet,
        textContentColor = LocalDuoTheme.current.onSheet,
        shape = RoundedCornerShape(28.dp),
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

/** v195: one sibling's link outcome, computed once
 *  per SyncSettings composition and read by both the
 *  status headline and the apps list. */
data class SiblingLinkRow(
    val app: EcosystemApp,
    val installed: Boolean,
    val recognised: Boolean,
    val link: SiblingLinkStatus,
    val reason: String)

/** v154/v155 (Barney: "launcher does not have sync
 *  settings", then "not as detailed as in the
 *  browser"): Sync leaf mirroring the browser's
 *  Sync page — status, Boo(k) apps on this device,
 *  Your devices, Add a device (QR/code + paste to
 *  trust), what syncs, export/import moved here
 *  from Your data. Same-device auto-recognition,
 *  no pairing; cross-device LAN/relay/host still
 *  parked honestly (browser carries them). */
@Composable
fun SyncSettings(prefs: Prefs) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    val store = remember { BookSyncStore(context) }
    var syncOn by remember { mutableStateOf(store.syncEnabled) }
    var autoOn by remember { mutableStateOf(store.autoEnabled) }
    var shareOn by remember {
        mutableStateOf(store.shareLauncherSuggestions) }
    var receiveOn by remember {
        mutableStateOf(store.receiveBrowsingSuggestions) }
    var status by remember { mutableStateOf(store.lastStatus) }
    var busy by remember { mutableStateOf(false) }
    var tick by remember { mutableStateOf(0) }
    var showCode by remember { mutableStateOf(false) }
    var pasted by remember { mutableStateOf("") }
    var pairNote by remember { mutableStateOf<String?>(null) }
    var revokeTarget by remember {
        mutableStateOf<PairedDevice?>(null) }
    var securityNote by remember {
        mutableStateOf<String?>(null) }
    val clipboard = LocalClipboardManager.current
    val identity = remember(tick) {
        try { ensureSyncIdentity(store) }
        catch (e: Exception) { null } }
    val siblings = remember(tick) {
        discoverVerifiedSiblings(context) }
    val autoPeers = remember(tick) {
        autoAppPeers(store) }
    val paired = remember(tick) {
        parsePairedDevices(store.pairedDevices)
            .filter { it.source != "auto-app" } }
    fun installed(pkg: String): Boolean = try {
        context.packageManager.getPackageInfo(pkg, 0); true
    } catch (e: Exception) { false }
    // v195: per-sibling link outcomes computed once —
    // the status headline and the apps list below read
    // the same outcomes (one truth, two renderings).
    val siblingLinks = remember(tick, syncOn, autoOn) {
        ecosystemSiblings(LAUNCHER_PACKAGE).map { app ->
            val recognised = siblings.any {
                it.packageName == app.packageName }
            val peer = autoPeers.firstOrNull {
                it.appPackage == app.packageName }
            val (outcome, reason, probeAt) =
                parseSiblingLink(store.siblingLink,
                    app.packageName)
            val link = siblingLinkStatus(
                installed = installed(app.packageName),
                certVerified = recognised,
                joined = peer != null,
                syncOn = syncOn && autoOn,
                lastVerifiedAt =
                    peer?.lastVerifiedAt ?: 0L,
                probeOutcome = outcome,
                probeReason = reason,
                probeAt = probeAt,
                now = System.currentTimeMillis())
            SiblingLinkRow(app, installed(app.packageName),
                recognised, link, reason)
        }
    }
    val networkHeadline = intentNetworkHeadline(
        syncOn, autoOn,
        siblingLinks.count { it.installed },
        siblingLinks.any {
            it.link == SiblingLinkStatus.COULDNT_VERIFY },
        siblingLinks.any {
            it.link == SiblingLinkStatus.CONNECTING })
    LaunchedEffect(syncOn, autoOn) {
        // v160 one-truth: opening Sync runs a fresh
        // foreground handshake probe to both
        // siblings (force bypasses join backoff and
        // re-probes joined peers); the per-app
        // status below updates in place from the
        // probe outcome, never from a ping or a
        // stale join record.
        status = withContext(Dispatchers.IO) {
            if (syncOn && autoOn)
                joinSameDeviceApps(context, store,
                    force = true)
            else intentSyncStatusLabel(syncOn, autoOn,
                emptyList()) }
        tick++
    }
    @Composable
    fun head(text: String) {
        Spacer(Modifier.height(16.dp))
        Text(tr(text), color = theme.onSheet, fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold)
    }
    @Composable
    fun body(text: String) {
        Text(tr(text),
            color = theme.onSheet.copy(alpha = .68f),
            fontSize = 13.sp, lineHeight = 18.sp,
            modifier = Modifier.padding(top = 4.dp))
    }
    Text(tr("Intent Network connects Boo(k) apps on this device automatically — no pairing, no account. Nothing leaves this phone."),
        color = theme.onSheet.copy(alpha = .72f),
        fontSize = 13.sp, lineHeight = 19.sp)
    head("Status & devices")
    // v195 status card: the one-vocabulary headline,
    // with the plain reason line underneath it.
    Text(tr(networkHeadline), color = theme.onSheet,
        fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 6.dp))
    if (status.isNotBlank()) body(status)
    if (store.lastAt > 0) body("Last updated: " +
        java.text.SimpleDateFormat("d MMM, HH:mm",
            java.util.Locale.getDefault())
            .format(java.util.Date(store.lastAt)) + ".")
    Spacer(Modifier.height(8.dp))
    SettingSwitch("Intent Network on this device",
        "Pause or turn off the Intent Network.",
        syncOn) {
        syncOn = it; store.syncEnabled = it }
    if (syncOn) SettingSwitch(
        "Connect Boo(k) apps automatically",
        "Boo(k) apps on this device recognise each other — no pairing, nothing to set up.",
        autoOn) {
        autoOn = it; store.autoEnabled = it }
    Spacer(Modifier.height(8.dp))
    Button(onClick = {
        busy = true
        Thread {
            val s = try { joinSameDeviceApps(context, store, force = true) }
                catch (e: Exception) { status }
            android.os.Handler(
                android.os.Looper.getMainLooper()).post {
                status = s; busy = false; tick++ }
        }.start()
    }, enabled = !busy && syncOn && autoOn,
        shape = RoundedCornerShape(50)) {
        Text(tr("Update now")) }
    head("Boo(k) apps on this device")
    body("Boo(k) Launcher · this app")
    for (row in siblingLinks) {
        // v160 one-truth status per sibling (v195:
        // outcomes precomputed above — same values the
        // status headline reads):
        // Connected · live only after a mutual
        // verified exchange (joined +
        // lastVerifiedAt); Couldn't verify only
        // after a fresh probe failure, with the
        // plain reason code underneath.
        val app = row.app
        val link = row.link
        body(app.displayName + " · " +
            tr(siblingLinkLabel(link)))
        when (link) {
            SiblingLinkStatus.COULDNT_VERIFY ->
                body(syncRefusalLabel(app.displayName,
                    if (row.recognised) row.reason
                    else SYNC_REASON_CERT_MISMATCH))
            SiblingLinkStatus.PAUSED ->
                if (syncOn && autoOn)
                    body(syncRefusalLabel(
                        app.displayName,
                        SYNC_REASON_PAUSED))
            SiblingLinkStatus.CONNECTING ->
                body(app.displayName +
                    " is recognised; checking the " +
                    "signed exchange now.")
            else -> { }
        }
    }
    head("Your devices")
    body("This device · " +
        (store.deviceName.ifBlank { "Boo(k) Launcher" }))
    // v228 (S-NOTICE): fleet-security surfacing.
    // The standing device-integrity line for THIS
    // device (the core's canonical wording,
    // verbatim — a quiet line on this surface,
    // never a pop-up, never blocking), then the
    // classified fleet entries: warnings first,
    // then new-device notices. Rendering this
    // surface marks the notices seen (they stay
    // listed as fleet history; the warning class
    // stands while the unexplained state persists).
    val integrity = remember(tick) {
        refreshIntegrity(context, store) }
    body(integrity.first.detail)
    if (integrity.second) {
        // The integrity notice is DUE (first
        // detection, or a state change): this
        // render is its one surfacing for this
        // epoch — recorded, so it never nags.
        LaunchedEffect(tick) {
            markIntegritySurfaced(store) }
        OutlinedButton(onClick = {
            dismissIntegrityNotice(store); tick++ },
            shape = RoundedCornerShape(50)) {
            Text(tr("Dismiss"), color = theme.onSheet) }
    }
    val fleet = remember(tick) {
        fleetSurfaceEntries(store) }
    for (entry in fleet) {
        body(if (entry.event.kind ==
                FLEET_KIND_WARNING)
            fleetWarningLine(entry.event)
        else fleetNoticeLine(entry.event))
    }
    if (paired.isEmpty())
        body("No other devices yet. Add one below with its QR code or pairing code.")
    for (d in paired) {
        body(d.identity.deviceName +
            if (d.lastImportAt > 0) " · " +
                tr("last updated") + " " +
                java.text.SimpleDateFormat(
                    "d MMM, HH:mm",
                    java.util.Locale.getDefault())
                    .format(java.util.Date(
                        d.lastImportAt))
            else "")
        // v159 stolen/lost device: revoke behind a
        // fresh step-up, plain summary first.
        OutlinedButton(onClick = { revokeTarget = d },
            shape = RoundedCornerShape(50)) {
            Text(tr("Revoke this device (stolen or lost)"),
                color = theme.onSheet) }
    }
    securityNote?.let { body(it) }
    revokeTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { revokeTarget = null },
        containerColor = LocalDuoTheme.current.sheetSolid,
        titleContentColor = LocalDuoTheme.current.onSheet,
        textContentColor = LocalDuoTheme.current.onSheet,
        shape = RoundedCornerShape(28.dp),
            title = { Text(tr("Revoke this device?")) },
            text = { Text(tr("Boo(k) apps and your other devices will reject sync updates from this device from now on, and it cannot rejoin with the same identity. Data it already synced stays. This cannot be undone — pair it again as a new device if it turns up.")) },
            confirmButton = {
                Button(onClick = {
                    revokeTarget = null
                    promptStepUpAuth(context,
                        "Revoke this device",
                        "Confirm it is you before revoking",
                        onSuccess = {
                            Thread {
                                val sent = try {
                                    revokePairedDevice(
                                        context, store,
                                        target.identity)
                                } catch (e: Exception) {
                                    false }
                                android.os.Handler(
                                    android.os.Looper
                                        .getMainLooper())
                                    .post {
                                        securityNote = tr(
                                            if (sent)
                                                "Device revoked and sent to Boo(k) apps on this device."
                                            else
                                                "Device revoked here. Boo(k) apps on this device get the revocation when they next sync.")
                                        tick++ }
                            }.start()
                        },
                        onError = { securityNote = it })
                }) { Text(tr("Revoke device")) }
            },
            dismissButton = {
                TextButton(onClick = {
                    revokeTarget = null }) {
                    Text(tr("Cancel")) }
            })
    }
    head("Add a device")
    body("Show the pairing QR or code on the other device, paste it here, and check the check-words match. Pairing is mutual.")
    if (identity != null) {
        body("Check-words for this device:")
        Text(identity.fingerprintWords, color = theme.onSheet,
            fontSize = 16.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 2.dp))
        Spacer(Modifier.height(8.dp))
        OutlinedButton(onClick = { showCode = !showCode },
            shape = RoundedCornerShape(50)) {
            Text(tr(if (showCode) "Hide pairing QR & code"
                else "Show pairing QR & code"),
                color = theme.onSheet) }
        if (showCode) {
            val code = remember(identity) {
                pairingCode(identity) }
            val matrix = remember(code) {
                QrCode.encode(code) }
            if (matrix != null) {
                Spacer(Modifier.height(10.dp))
                Box(Modifier.clip(RoundedCornerShape(16.dp))
                    .background(Color.White).padding(14.dp)) {
                    Canvas(Modifier.size(210.dp)) {
                        val n = matrix.size
                        val cell = size.minDimension / (n + 8)
                        for (y in 0 until n)
                            for (x in 0 until n)
                                if (matrix[y][x]) drawRect(
                                    Color(0xFF16182B),
                                    topLeft = androidx.compose.ui
                                        .geometry.Offset(
                                            (x + 4) * cell,
                                            (y + 4) * cell),
                                    size = androidx.compose.ui
                                        .geometry.Size(
                                            cell + 0.5f,
                                            cell + 0.5f))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(code, color = theme.onSheet.copy(alpha = .65f),
                fontSize = 11.sp, lineHeight = 15.sp)
            Spacer(Modifier.height(6.dp))
            Row {
                OutlinedButton(onClick = {
                    clipboard.setText(
                        androidx.compose.ui.text
                            .AnnotatedString(code))
                    pairNote = tr("Pairing code copied")
                }, shape = RoundedCornerShape(50)) {
                    Text(tr("Copy code"), color = theme.onSheet) }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = {
                    val i = android.content.Intent(
                        android.content.Intent.ACTION_SEND)
                        .setType("text/plain")
                        .putExtra(android.content.Intent
                            .EXTRA_TEXT, code)
                    context.startActivity(
                        android.content.Intent.createChooser(
                            i, tr("Share code")))
                }, shape = RoundedCornerShape(50)) {
                    Text(tr("Share code"), color = theme.onSheet) }
            }
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(pasted, { pasted = it },
            Modifier.fillMaxWidth(), singleLine = false,
            label = { Text(tr("Paste pairing code")) })
        Spacer(Modifier.height(6.dp))
        Button(onClick = {
            val peer = parsePairingCode(pasted)
            pairNote = if (peer == null)
                tr("That code could not be read. Check it and try again.")
            else {
                val all = parsePairedDevices(
                    store.pairedDevices)
                all.removeAll {
                    it.identity.fingerprint ==
                        peer.fingerprint }
                all.add(PairedDevice(peer,
                    System.currentTimeMillis()))
                store.pairedDevices =
                    serialisePairedDevices(all)
                pasted = ""; tick++
                tr("Device trusted. Do the same on the other device so pairing is mutual.")
            }
        }, enabled = pasted.isNotBlank(),
            shape = RoundedCornerShape(50)) {
            Text(tr("Trust this device")) }
        pairNote?.let { body(it) }
    }
    head("What the Intent Network shares")
    SettingSwitch("Browsing suggestions in For now",
        "Continue browsing suggestions from Boo(k) Browser. Only the site, title and reason travel — never private tabs, raw searches or full web addresses.",
        receiveOn) {
        receiveOn = it
        store.receiveBrowsingSuggestions = it
        if (!it) BrowsingForNowState.pick = null }
    SettingSwitch("App suggestions to Boo(k) Browser",
        "Your top app suggestions, with their reasons. Locked, hidden and sensitive apps never travel.",
        shareOn) {
        shareOn = it; store.shareLauncherSuggestions = it
        if (it) store.lastPublishHash = "" }
    body("Intent Profile has its own page in the Intent Engine menu.")
    body("Search text, notification text, calendar titles, precise location and learned habits never travel.")
    head("Backup & recovery")
    body("Save or restore your launcher settings, layout and categories as a file.")
    BackupSettings()
}

/** v195 (blueprint 4.2 child 3): Intent Profile as
 *  its own Intent Engine page. The launcher only
 *  RECEIVES the profile (Intent Vault owns editing):
 *  explainer, the receive switch with its default
 *  stated, masked fields, reveal/copy behind step-up.
 *  Moved here unchanged from SyncSettings, where it
 *  sat inside "What the network shares". */
@Composable
fun IntentProfileSettings(prefs: Prefs) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    val store = remember { BookSyncStore(context) }
    var profileOn by remember {
        mutableStateOf(store.receiveIntentProfile) }
    var profileRevealed by remember {
        mutableStateOf(false) }
    var note by remember { mutableStateOf<String?>(null) }
    var tick by remember { mutableStateOf(0) }
    val clipboard = LocalClipboardManager.current
    @Composable
    fun body(text: String) {
        Text(tr(text),
            color = theme.onSheet.copy(alpha = .68f),
            fontSize = 13.sp, lineHeight = 18.sp,
            modifier = Modifier.padding(top = 4.dp))
    }
    Text(tr("Intent Vault holds your Intent Profile. The launcher only receives an encrypted copy, for form autofill suggestions — it never edits or shares it."),
        color = theme.onSheet.copy(alpha = .72f),
        fontSize = 13.sp, lineHeight = 19.sp)
    Spacer(Modifier.height(8.dp))
    SettingSwitch("Intent Profile for autofill",
        "On by default. Your name, home and work address, phone and email from Intent Vault, for form autofill suggestions. It arrives encrypted, is stored encrypted on this phone, and is only shown after you confirm it is you. The launcher never edits or shares it.",
        profileOn) {
        profileOn = it
        store.receiveIntentProfile = it
        if (!it) {
            clearIntentProfile(store)
            profileRevealed = false
            tick++
        } }
    if (profileOn) {
        val profile = remember(tick) {
            loadIntentProfile(store) }
        if (profile == null || profile.isEmpty)
            body("No Intent Profile received yet. Set it up in Intent Vault and it will arrive here encrypted when the apps next sync.")
        else {
            for (field in profile.presentFields)
                body(tr(intentProfileFieldLabel(field)) +
                    " · " + if (profileRevealed)
                        profile.valueOf(field)
                    else maskProfileValue(field,
                        profile.valueOf(field)))
            Spacer(Modifier.height(6.dp))
            if (!profileRevealed)
                OutlinedButton(onClick = {
                    promptStepUpAuth(context,
                        "Intent Profile",
                        "Confirm it is you to view your profile",
                        onSuccess = {
                            profileRevealed = true },
                        onError = { note = it })
                }, shape = RoundedCornerShape(50)) {
                    Text(tr("View profile"),
                        color = theme.onSheet) }
            else {
                for (s in intentProfileSuggestions(
                        profile, ""))
                    OutlinedButton(onClick = {
                        clipboard.setText(
                            androidx.compose.ui.text
                                .AnnotatedString(s.value))
                        note = tr(s.label) +
                            " " + tr("copied")
                    }, shape = RoundedCornerShape(50)) {
                        Text(tr("Copy") + " " +
                            tr(s.label),
                            color = theme.onSheet) }
                OutlinedButton(onClick = {
                    profileRevealed = false },
                    shape = RoundedCornerShape(50)) {
                    Text(tr("Hide profile"),
                        color = theme.onSheet) }
            }
        }
    }
    note?.let { body(it) }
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
        containerColor = LocalDuoTheme.current.sheetSolid,
        titleContentColor = LocalDuoTheme.current.onSheet,
        textContentColor = LocalDuoTheme.current.onSheet,
        shape = RoundedCornerShape(28.dp),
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
                Text(tr("Feedback is shared across your Boo(k) apps and devices, and changes future ranking."),
                    color = theme.onSheet.copy(alpha = .65f),
                    fontSize = 12.sp, lineHeight = 17.sp)
            }
        },
        confirmButton = {
            Column {
                TextButton(onClick = {
                    IntentStore.feedback(context, app.packageName,
                        IntentFeedback.NOT_NOW)
                    // v194: a "Not now" here is the
                    // same dismissal — it teaches the
                    // soft per-context negative too.
                    IntentStore.recordIgnore(context,
                        app.packageName)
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

/** v193 (Step 2d; Barney 24 Dec): capsule card
 *  TYPE REGISTRY. The expanded capsule carries
 *  several Intent card types as ONE scrollable
 *  stack — at most ONE card per type, ordered by
 *  current relevance, and a type whose relevance
 *  signals are absent or weak is OMITTED
 *  ENTIRELY: no empty placeholder, no "nothing
 *  here" card (e.g. a loyalty moment only exists
 *  at the shop it belongs to).
 *  A type renders only when it has a real
 *  producer TODAY:
 *  - FOR_NOW: the Intent-ranked app pick
 *    (CapsuleIntentState, gated by
 *    capsuleIntentRelevant) — real.
 *  - CONTINUE_BROWSING: the top browsing
 *    suggestion from Boo(k) Browser same-device
 *    sync (BrowsingForNowState) — real.
 *  - WALLET_MOMENT: producer landed in v232 —
 *    PlaceCard: the user is at a place saved on
 *    one of their Wallet cards (the binding fold
 *    + geofence trigger + dwell, resolved by
 *    PlaceCardCore's one rule and gated by
 *    FeedbackCore; PlaceCardLauncher.kt). Real
 *    content only: no trigger, no card.
 *  - MORNING_BRIEFING: producer landed in
 *    v194 (Step 2e) — see MorningBriefingState.
 *    First expansion inside the user's learned
 *    morning window, at most once per user-day,
 *    content only from signals the launcher
 *    already holds (the day's likely apps + the
 *    weather glance state). No calendar, no new
 *    data source.
 *  - WEATHER: producer landed in v239 (U5) —
 *    the WeatherCore adapter's outlook
 *    (WeatherAdapter.kt), probed into
 *    WeatherForNowState. Its real gate is the
 *    adapter's own toggle (a standing opt-in,
 *    OFF by default): off means no candidate,
 *    so no card and no fetch. On, the card
 *    renders the outlook or the adapter's
 *    honest empty state — never a fabricated
 *    forecast. */
enum class CapsuleCardType {
    FOR_NOW, CONTINUE_BROWSING, WALLET_MOMENT,
    MORNING_BRIEFING, WEATHER
}

/** True only for types with a real backing
 *  producer in this build. Pure, tested. */
fun capsuleCardTypeHasProducer(
        type: CapsuleCardType): Boolean =
    type == CapsuleCardType.FOR_NOW ||
        type == CapsuleCardType.CONTINUE_BROWSING ||
        type == CapsuleCardType.WALLET_MOMENT ||
        type == CapsuleCardType.MORNING_BRIEFING ||
        type == CapsuleCardType.WEATHER

/** Per-type relevance floor: below it the type
 *  is omitted entirely. FOR_NOW's floor mirrors
 *  the confidence gate in capsuleIntentRelevant
 *  (a FOR_NOW candidate is only ever built from
 *  a pick that already passed that gate, so the
 *  floor can never hide a previously-shown app
 *  card). WALLET_MOMENT carries a placeholder
 *  floor for its future brick. MORNING_BRIEFING's
 *  floor sits below BRIEFING_RELEVANCE (the fixed
 *  relevance an eligible briefing carries): the
 *  briefing's real gating is its own eligibility
 *  (morning window + once per user-day + real
 *  content), not a score. Pure, tested. */
fun capsuleCardTypeThreshold(
        type: CapsuleCardType): Double =
    when (type) {
        CapsuleCardType.FOR_NOW -> 0.25
        CapsuleCardType.CONTINUE_BROWSING -> 0.1
        CapsuleCardType.WALLET_MOMENT -> 0.5
        CapsuleCardType.MORNING_BRIEFING -> 0.5
        CapsuleCardType.WEATHER -> 0.5
    }

/** Cross-type relevance of a browsing suggestion:
 *  the Browser's real visit counts, mapped to
 *  0..1 (10+ visits saturates). Zero visits =
 *  no evidence = below the floor, so a record
 *  without real visits no longer earns a card.
 *  Pure, tested. */
fun capsuleBrowsingRelevance(visits: Int): Double =
    (visits.coerceAtLeast(0) / 10.0)
        .coerceAtMost(1.0)

/** One candidate card: a type plus its current
 *  relevance score (0..1). */
data class CapsuleCardCandidate(
    val type: CapsuleCardType,
    val relevance: Double)

/** The v193 plan: which card types render, in
 *  order. Rules (Barney's spec): producer-backed
 *  types only; relevance at/above the type's
 *  floor (weak or absent signals omit the type
 *  ENTIRELY); at most ONE card per type (the
 *  strongest candidate wins); ordered by
 *  relevance, strongest first, registry order
 *  breaks ties deterministically. Pure, tested. */
fun capsuleCardPlan(
        candidates: List<CapsuleCardCandidate>):
        List<CapsuleCardType> {
    val best = LinkedHashMap<CapsuleCardType, Double>()
    for (c in candidates) {
        if (!capsuleCardTypeHasProducer(c.type))
            continue
        if (c.relevance <
                capsuleCardTypeThreshold(c.type))
            continue
        val cur = best[c.type]
        if (cur == null || c.relevance > cur)
            best[c.type] = c.relevance
    }
    return best.entries
        .sortedWith(compareByDescending<
            Map.Entry<CapsuleCardType, Double>> {
            it.value }.thenBy { it.key.ordinal })
        .map { it.key }
}

/** v198: the footer's candidate list, built from
 *  raw state by ONE pure builder so the plan is
 *  testable and the dismissal rule is scoped.
 *  Pre-v198 a dismissed app pick returned the
 *  WHOLE footer early — dismissing the For now
 *  app card also killed the Continue browsing
 *  and Morning briefing cards, so a minimised
 *  pill whose face still showed a browsing pick
 *  opened to an EMPTY footer (Barney: "when
 *  only For now is there it would be nice if it
 *  opens to cards"). Now dismissal suppresses
 *  only FOR_NOW; the other producers stand on
 *  their own evidence. [browsingVisits] null =
 *  no browsing pick; [briefingEligible] is the
 *  probe's verdict (window + once-per-day +
 *  content), carried at BRIEFING_RELEVANCE.
 *  Pure, tested. */
fun capsuleCardCandidates(
        appPickConfidence: Double?,
        appPickDismissed: Boolean,
        browsingVisits: Int?,
        briefingEligible: Boolean,
        placeCardTriggered: Boolean = false,
        weatherOn: Boolean = false,
        browsingPoolEmptyNotice: Boolean = false):
        List<CapsuleCardCandidate> {
    val out = mutableListOf<CapsuleCardCandidate>()
    if (appPickConfidence != null && !appPickDismissed)
        out += CapsuleCardCandidate(
            CapsuleCardType.FOR_NOW, appPickConfidence)
    if (browsingVisits != null)
        out += CapsuleCardCandidate(
            CapsuleCardType.CONTINUE_BROWSING,
            capsuleBrowsingRelevance(browsingVisits))
    // v243 (S-POOL-HONESTY): while the pool-empty
    // notice stands there is no pick, yet Continue
    // browsing stays a candidate — the card
    // renders the honesty line on the same
    // surface the dismissed card occupied. The
    // fixed relevance keeps the type in the plan
    // (above its floor) without inventing a score
    // for a site that is not there.
    else if (browsingPoolEmptyNotice)
        out += CapsuleCardCandidate(
            CapsuleCardType.CONTINUE_BROWSING,
            BROWSING_NOTICE_RELEVANCE)
    // v232 (PlaceCard): a place trigger is a hard
    // event, not a score — while the trigger is
    // live the candidate carries relevance 1.0
    // (above every floor, and ahead of a merely-
    // likely app pick while the user stands in the
    // shop); when the trigger clears there is no
    // candidate at all and the type omits entirely.
    if (placeCardTriggered)
        out += CapsuleCardCandidate(
            CapsuleCardType.WALLET_MOMENT, 1.0)
    if (briefingEligible)
        out += CapsuleCardCandidate(
            CapsuleCardType.MORNING_BRIEFING,
            BRIEFING_RELEVANCE)
    // v239 (U5): weather's candidacy is the
    // adapter toggle itself (WeatherForNowState
    // .candidateOn: on and not dismissed for
    // this visit) — a standing opt-in carrying
    // the fixed WEATHER_RELEVANCE, not a score.
    // Off = no candidate at all: no card, and
    // the probe never consults the fetch plan.
    if (weatherOn)
        out += CapsuleCardCandidate(
            CapsuleCardType.WEATHER,
            WEATHER_RELEVANCE)
    return out
}

/** v204 (Section 1; capsule-fornow-scroll
 *  diagnosis Part A): the plan becomes the
 *  footer's GROUP. The displayed type resolves
 *  exactly like a notification bubble's
 *  displayed card (capsuleGroupDisplayed):
 *  the selection when it is still in the
 *  plan, else the plan's first type, else
 *  null (empty plan = no footer at all).
 *  Pure, tested. */
fun capsulePlanDisplayed(
        plan: List<CapsuleCardType>,
        selected: CapsuleCardType?):
        CapsuleCardType? =
    plan.firstOrNull { it == selected }
        ?: plan.firstOrNull()

/** v204: one footer cycle step over the plan —
 *  the same looping capsuleSwipeTarget the
 *  notification bubbles advance with
 *  (swipeCardInGroup). Returns the type to
 *  select, or null for a no-op (empty plan,
 *  one-type plan, dir 0). Pure, tested. */
fun capsulePlanSwipeTarget(
        plan: List<CapsuleCardType>,
        selected: CapsuleCardType?,
        dir: Int): CapsuleCardType? {
    val displayed = capsulePlanDisplayed(
        plan, selected) ?: return null
    val next = capsuleSwipeTarget(
        plan.indexOf(displayed), plan.size, dir)
        ?: return null
    return plan[next]
}

/** v204: the footer's plan from live state —
 *  the ONE builder the composable renders
 *  from and CapsuleIntentState.swipeType
 *  cycles over, so the card on screen and
 *  the swipe's group can never disagree. */
fun capsuleFooterPlan(): List<CapsuleCardType> {
    val appPick = CapsuleIntentState.pick
    return capsuleCardPlan(capsuleCardCandidates(
        appPickConfidence =
            appPick?.second?.confidence,
        appPickDismissed = appPick != null &&
            appPick.first.packageName ==
                CapsuleIntentState.dismissedPkg,
        browsingVisits =
            BrowsingForNowState.pick?.visits,
        briefingEligible =
            MorningBriefingState.hasContent,
        placeCardTriggered =
            PlaceCardUiState.binding != null,
        weatherOn =
            WeatherForNowState.candidateOn,
        browsingPoolEmptyNotice =
            BrowsingForNowState.poolEmptyNotice))
}

/** v202 Item T (Barney 14:51): what a tap on
 *  the MINIMISED capsule must do, by content.
 *  The expanded stack is the tap's home
 *  whenever there is anything to show in it:
 *  notifications (the tap selects the tapped
 *  event's card) or ANY For now candidate
 *  (the stack's footer cards — the candidates
 *  capsuleCardCandidates builds). Pre-v202
 *  the intent-only pill broke the second
 *  case: it renders AppIcon for the pick, and
 *  AppIcon's own tap detector (drag-managed)
 *  consumed the tap and LAUNCHED the app
 *  before the pill surface's expand clickable
 *  could run — so with no notifications a tap
 *  opened the suggested app instead of the
 *  cards (with notifications present the
 *  SharedMiniBubble path expanded correctly,
 *  which is why the fault hid). The pill now
 *  passes AppIcon an onTapOverride that
 *  expands; this predicate is the rule the
 *  expansion paths share. Pure. */
fun capsuleMiniTapExpands(hasEvents: Boolean,
                          intentCandidateCount: Int):
        Boolean =
    hasEvents || intentCandidateCount > 0

/** v194 (Step 2e, audit U7): the MORNING_BRIEFING
 *  producer. The briefing is eligible only inside
 *  the user's morning window — the first
 *  [BRIEFING_WINDOW_HOURS] hours from their
 *  day-start (learned by the shift-aware model,
 *  05:00 until it learns otherwise) — at most
 *  once per USER-day, and only with real content.
 *  All pure, all tested. */
const val BRIEFING_WINDOW_HOURS = 3

/** The fixed plan relevance of an eligible
 *  briefing: strong enough to lead the morning
 *  stack, below a maximally-confident app pick.
 *  The briefing's real gates are eligibility and
 *  the once-per-day rule, not this number. */
const val BRIEFING_RELEVANCE = 0.85

/** v239 (U5): the fixed plan relevance of the
 *  weather card while its toggle is on: below
 *  the briefing's morning lead and a place
 *  trigger's hard event, above a merely-likely
 *  app pick's floor. The card's real gate is
 *  the toggle, not this number. */
const val WEATHER_RELEVANCE = 0.6

/** v243 (S-POOL-HONESTY): the fixed plan
 *  relevance of the Continue browsing card
 *  while it carries the pool-empty notice
 *  instead of a pick: above the type's floor
 *  (0.1), level with the place card's floor —
 *  the notice is a one-beat explanation on the
 *  dismissed card's own surface, not a scored
 *  suggestion. */
const val BROWSING_NOTICE_RELEVANCE = 0.5

/** True when [hour] is inside the morning window
 *  that starts at [dayStartHour]. Circular. */
fun inBriefingWindow(hour: Int, dayStartHour: Int): Boolean =
    ((hour - dayStartHour) % 24 + 24) % 24 <
        BRIEFING_WINDOW_HOURS

/** The key of the USER-day containing [nowMs]:
 *  the calendar date of (now - dayStart), so the
 *  hours between midnight and day-start still
 *  belong to the day that began yesterday at
 *  day-start. A shift worker's briefing day is
 *  their shift day, not the calendar's. */
fun briefingDayKey(nowMs: Long, dayStartHour: Int,
                   zone: java.time.ZoneId): String =
    java.time.Instant.ofEpochMilli(nowMs)
        .atZone(zone)
        .minusHours(dayStartHour.toLong())
        .toLocalDate().toString()

/** The full eligibility gate, in one place:
 *  inside the window, not shown yet today, not
 *  dismissed today, and there is honest content
 *  (at least one likely app — the weather line
 *  alone is not a briefing). */
fun morningBriefingEligible(inWindow: Boolean,
                            shownDay: String?,
                            dismissedDay: String?,
                            todayKey: String,
                            hasContent: Boolean): Boolean =
    inWindow && hasContent &&
        shownDay != todayKey && dismissedDay != todayKey

/** v194: the briefing's content, probed by
 *  CapsuleIntentProbe exactly like the For now
 *  pick: the day's likely apps (top relevant
 *  rankings for the current context) plus the
 *  weather glance state when the glance already
 *  has some. Nothing else — no calendar, no new
 *  source (the audit's U7 boundary, and Barney's
 *  instruction for this build). Empty picks =
 *  no briefing today. */
object MorningBriefingState {
    var picks by mutableStateOf<
        List<Pair<AppEntry, IntentRanking>>>(emptyList())
    var pickApps by mutableStateOf<List<AppEntry>>(
        emptyList())
    var weather by mutableStateOf<WeatherInfo?>(null)
    var dayKey: String? = null
    val hasContent: Boolean get() = picks.isNotEmpty()
    fun clear() {
        picks = emptyList()
        pickApps = emptyList()
        weather = null
        dayKey = null
    }
}

/** v194 (Step 2e consistency fix, flagged in the
 *  v193 handover): does anything earn the
 *  intent-only minimised pill? The SAME relevance
 *  floors as the expanded stack's plan
 *  (capsuleCardPlan) apply: a browsing pick whose
 *  card would be gated out of the stack (zero
 *  real visits — relevance 0.0, below the 0.1
 *  floor) must not raise the pill either. The
 *  app pick in CapsuleIntentState already passed
 *  capsuleIntentRelevant in the probe, which is
 *  the FOR_NOW side of the same gate. Pure,
 *  tested. */
fun capsulePillShown(hasAppPick: Boolean,
                     browsingVisits: Int?): Boolean =
    hasAppPick || (browsingVisits != null &&
        capsuleBrowsingRelevance(browsingVisits) >=
            capsuleCardTypeThreshold(
                CapsuleCardType.CONTINUE_BROWSING))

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
    /** v204 (Section 1): the one-card footer's
     *  selected TYPE — its group selection,
     *  kept beside the pick exactly as
     *  IslandState keeps each notification
     *  bubble's. Null = nothing chosen yet;
     *  capsulePlanDisplayed falls back to the
     *  plan's first type, and to the new
     *  first when the selected type leaves
     *  the plan. */
    var selectedType by mutableStateOf<
        CapsuleCardType?>(null)

    /** v204 (Section 1): vertical swipe on the
     *  expanded footer cycles the For now
     *  card's OWN types — swipeCardInGroup's
     *  bookkeeping (hold the expansion, clear
     *  the auto-minimise, note the live
     *  interaction, haptic) over the plan
     *  instead of a notification group. dir:
     *  +1 = next, -1 = previous, looping via
     *  capsuleSwipeTarget; a one-type plan
     *  no-ops, exactly like a lone
     *  notification bubble. Pre-v204 the
     *  footer's onVertical called
     *  swipeCardInGroup(dir, liveGroup =
     *  false) — a scroll at the stack's
     *  limit cycled the NOTIFICATION group
     *  above the card the user was dragging,
     *  and a horizontal-dominant residual
     *  pancaked: the 18:41 fault. */
    fun swipeType(dir: Int) {
        if (IslandState.mode.value !=
                CapsuleMode.Expanded) return
        val next = capsulePlanSwipeTarget(
            capsuleFooterPlan(), selectedType,
            dir) ?: return
        selectedType = next
        IslandState.expandedByUser.value = true
        IslandState.autoMinimiseAtMs.value = 0L
        IslandState.noteLiveInteraction()
        Haptics.hover()
    }
    val shown: Boolean get() =
        // v194: the browsing side goes through
        // capsulePillShown — the same relevance
        // floor as the expanded stack (see there).
        capsulePillShown(
            pick != null &&
                pick!!.first.packageName != dismissedPkg,
            BrowsingForNowState.pick?.visits)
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
            prefs.hiddenApps, prefs.weatherEnabled) {
        if (!enabled) {
            CapsuleIntentState.pick = null
            MorningBriefingState.clear()
            WeatherForNowState.clear()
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
                // v194: the relevant list rides
                // along — its head is the For now
                // pick, its top 3 are the morning
                // briefing's likely apps.
                val relevant = ranked.filter {
                    capsuleIntentRelevant(it.second) }
                Triple(relevant.firstOrNull(), apps,
                    relevant.take(3))
            }
        }
        CapsuleIntentState.pick = loaded?.first
        CapsuleIntentState.pickApps =
            loaded?.second ?: emptyList()
        // v153: browsing For now from Boo(k)
        // Browser same-device sync.
        withContext(Dispatchers.IO) {
            refreshBrowsingForNow(context,
                BookSyncStore(context))
            // v232 (PlaceCard): the place-card state
            // rides the same probe beat — fold +
            // trigger + gate recomputed from the
            // stores, so the dwell boundary and the
            // staleness cap land without a timer.
            refreshPlaceCardUiState(context)
            // v239 (U5): the weather card's state
            // rides the same beat — the adapter
            // store read, and (only when the
            // toggle is on and a place is chosen)
            // the core plan consult that is the
            // card's one fetch driver.
            WeatherForNowState.refresh(context,
                prefs.weatherEnabled)
            // v194 (Step 2e): morning briefing
            // eligibility, computed on the same
            // probe beat. Content is set only when
            // the full gate passes (window + once
            // per user-day + real picks); otherwise
            // the state is cleared so no stale
            // briefing can render.
            if (loaded == null) {
                MorningBriefingState.clear()
            } else {
                val now = System.currentTimeMillis()
                val dayStart =
                    IntentStore.dayStartHour(context)
                val key = briefingDayKey(now, dayStart,
                    java.time.ZoneId.systemDefault())
                val eligible = morningBriefingEligible(
                    inBriefingWindow(
                        IntentStore.contextNow(context, now)
                            .hourOfDay, dayStart),
                    IntentStore.briefingShownDay(context),
                    IntentStore.briefingDismissedDay(
                        context),
                    key, loaded.third.isNotEmpty())
                if (eligible) {
                    MorningBriefingState.picks =
                        loaded.third
                    MorningBriefingState.pickApps =
                        loaded.second
                    MorningBriefingState.weather =
                        glanceWeatherInfo(context)
                    MorningBriefingState.dayKey = key
                } else MorningBriefingState.clear()
            }
        }
    }
}

@Composable
fun CapsuleIntentCard(prefs: Prefs,
                      events: List<IslandEvent>,
                      islandLeft: Boolean = false) {
    if (!prefs.intentEngineEnabled ||
            !prefs.intentCapsuleEnabled ||
            prefs.intentPausedUntil >
                System.currentTimeMillis()) return
    // v193 (Step 2d): the footer is a PLAN of
    // card types (registry above), not a fixed
    // pair of cards. Candidates are built only
    // from real state; weak or absent types are
    // omitted entirely (capsuleFooterPlan is
    // the one builder — v198: a dismissed app
    // pick suppresses only its own FOR_NOW
    // card; the briefing joins only while the
    // probe holds an eligible, unshown one).
    // v204 (Section 1; diagnosis Part A): the
    // plan is now the footer's GROUP, rendered
    // exactly like a notification bubble —
    // ONE surface showing only the SELECTED
    // type's existing card body, CapsuleDots
    // beside it when the plan has 2+ types
    // (CapsuleBubbleCard's placement rule),
    // and the footer's vertical swipe cycles
    // types (CapsuleIntentState.swipeType).
    // Pre-v204 every planned type rendered as
    // its own stacked card (the v197 Column),
    // so the footer — the stack's last card,
    // the one most often dragged at the
    // column's scroll limit — had nothing of
    // its own for its swipe tracker to fire:
    // at the limit a vertical residual cycled
    // the notification group above and a
    // horizontal one pancaked (Barney 18:41).
    // An empty plan composes nothing; the
    // caller also passes a null footer then,
    // so no empty shell or stray swipe target
    // remains in the column.
    val plan = capsuleFooterPlan()
    val displayed = capsulePlanDisplayed(
        plan, CapsuleIntentState.selectedType)
        ?: return
    Row(Modifier.fillMaxWidth(),
        verticalAlignment =
            Alignment.CenterVertically) {
        if (plan.size > 1 && !islandLeft)
            CapsuleDots(plan.size,
                plan.indexOf(displayed))
        Box(Modifier.weight(1f)) {
            when (displayed) {
                CapsuleCardType.FOR_NOW ->
                    CapsuleForNowAppCard(prefs)
                CapsuleCardType.CONTINUE_BROWSING ->
                    BrowsingForNowCard(prefs)
                CapsuleCardType.WALLET_MOMENT ->
                    PlaceCardForNowCard(prefs)
                CapsuleCardType.MORNING_BRIEFING ->
                    MorningBriefingCard(prefs)
                CapsuleCardType.WEATHER ->
                    WeatherForNowCard(prefs)
                // Registered types without a producer
                // never reach the plan; no fake card.
                else -> Unit
            }
        }
        if (plan.size > 1 && islandLeft)
            CapsuleDots(plan.size,
                plan.indexOf(displayed))
    }
}

/** v193: the For now / Continue app card,
 *  extracted unchanged from CapsuleIntentCard
 *  (the v145-v192 body, incl. the v192 deeper
 *  Why this? with magnitudes). Renders only
 *  when the plan includes FOR_NOW. */
@Composable
fun CapsuleForNowAppCard(prefs: Prefs) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var whyOpen by remember { mutableStateOf(false) }
    val pickApps = CapsuleIntentState.pickApps
    val appPick = CapsuleIntentState.pick ?: return
    val (app, ranking) = appPick
    if (app.packageName ==
            CapsuleIntentState.dismissedPkg) return
    CapsuleSolidSurface(
        shape = RoundedCornerShape(24.dp),
        borderColor = BookAiPurple,
        borderWidth = 1.5.dp,
        // v165 opaque expanded card; v146: radius match
        // the notification bubbles, border is the
        // Suggested/For now language — BookAiPurple
        // 1.5dp like the suggested dock icon frame,
        // sparkle in the header like the Suggested
        // widget (Barney: smarter, like other
        // suggested in launcher).
        modifier = Modifier.fillMaxWidth()
            .padding(top = 2.dp)) {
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
                        IntentFeedback.NOT_NOW)
                    // v194: dismissing also teaches
                    // the soft per-context negative —
                    // this app stops being suggested
                    // in THIS time bucket while the
                    // signal is fresh (recordIgnore).
                    IntentStore.recordIgnore(context,
                        app.packageName) },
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
                            IntentFeedback.NOT_NOW)
                        // v194: same soft context
                        // lesson as the card's ✕.
                        IntentStore.recordIgnore(context,
                            app.packageName) }) {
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
}

/** v194 (Step 2e): the morning briefing card —
 *  the MORNING_BRIEFING producer's body. Renders
 *  only while MorningBriefingState holds an
 *  eligible briefing (probe-gated: learned
 *  morning window, not shown/dismissed today,
 *  real content). Content is ONLY what the
 *  launcher already knows: the day's likely apps
 *  (the probe's top relevant rankings) and the
 *  weather glance state when the glance has one.
 *  No calendar, no new data source. Composing
 *  the card IS the showing: it marks the
 *  user-day shown, so it can appear at most
 *  once per day; the ✕ marks it dismissed for
 *  the day instead. Same Suggested chrome as
 *  the other capsule cards. */
@Composable
fun MorningBriefingCard(prefs: Prefs) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    val picks = MorningBriefingState.picks
    val dayKey = MorningBriefingState.dayKey
    if (picks.isEmpty() || dayKey == null) return
    LaunchedEffect(dayKey) {
        IntentStore.markBriefingShown(context, dayKey)
    }
    CapsuleSolidSurface(
        shape = RoundedCornerShape(24.dp),
        borderColor = BookAiPurple,
        borderWidth = 1.5.dp,
        modifier = Modifier.fillMaxWidth()
            .padding(top = 2.dp)) {
        Column(Modifier.padding(
                horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DuoGlyph("sparkle", BookAiPurple, 14.dp)
                Spacer(Modifier.width(6.dp))
                Text(tr("Morning briefing"),
                    color = theme.onIsland
                        .copy(alpha = .65f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    IntentStore.markBriefingDismissed(
                        context, dayKey)
                    MorningBriefingState.clear() },
                    contentPadding =
                        androidx.compose.foundation.layout
                            .PaddingValues(
                                horizontal = 8.dp,
                                vertical = 4.dp)) {
                    Text("✕", color = theme.onIsland,
                        fontSize = 14.sp) }
            }
            MorningBriefingState.weather?.let { weather ->
                Text(weather.text,
                    color = theme.onIsland,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(top = 4.dp))
            }
            Text(tr("Your usual starts"),
                color = theme.onIsland.copy(alpha = .65f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp))
            for ((app, _) in picks) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .clickable {
                            IslandState.minimise()
                            launchApp(context, app) }
                        .padding(top = 6.dp)) {
                    AppIcon(app, showLabel = false,
                        onLongPress = {},
                        iconSize = 32f,
                        dragManaged = true,
                        suggested = true,
                        a11yEnabled = false)
                    Spacer(Modifier.width(10.dp))
                    Text(app.label,
                        color = theme.onIsland,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1)
                }
            }
        }
    }
}

/** v153: browsing For now card (browser.suggestions
 *  via same-device auto-recognition sync). Same
 *  purple Suggested language, Why this? / Not now /
 *  Don't suggest, tap opens the host in Boo(k)
 *  Browser. Host/title/reason only — no private
 *  data, raw searches or full URLs ever arrive.
 *  v243 (S-POOL-HONESTY): with no pick but the
 *  pool-empty notice standing, the card renders
 *  the honesty line instead — the dismissal beat
 *  explains itself. */
@Composable
fun BrowsingForNowCard(prefs: Prefs) {
    if (!prefs.intentEngineEnabled ||
            !prefs.intentCapsuleEnabled ||
            prefs.intentPausedUntil >
                System.currentTimeMillis()) return
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var whyOpen by remember { mutableStateOf(false) }
    val pick = BrowsingForNowState.pick
    if (pick == null) {
        // v243 (S-POOL-HONESTY): no pick — but if
        // a dismissal just emptied the pool, the
        // card says so on its own surface instead
        // of vanishing silently (the silence read
        // as the whole website surface dying).
        // The plan keeps this type a candidate
        // only while the notice stands
        // (capsuleCardCandidates), so this branch
        // renders exactly at the dismissal beat.
        if (!BrowsingForNowState.poolEmptyNotice)
            return
        CapsuleSolidSurface(
            shape = RoundedCornerShape(24.dp),
            borderColor = BookAiPurple,
            borderWidth = 1.5.dp,
            modifier = Modifier.fillMaxWidth()
                .padding(top = 2.dp)) {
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
                        BrowsingForNowState
                            .poolEmptyNotice = false },
                        contentPadding =
                            androidx.compose.foundation.layout
                                .PaddingValues(
                                    horizontal = 8.dp,
                                    vertical = 4.dp)) {
                        Text("✕", color = theme.onIsland,
                            fontSize = 14.sp) }
                }
                Text(tr("That was the only site Boo(k) had to offer."),
                    color = theme.onIsland
                        .copy(alpha = .85f),
                    fontSize = 13.sp, lineHeight = 18.sp,
                    softWrap = true,
                    modifier = Modifier.padding(top = 6.dp))
            }
        }
        return
    }
    CapsuleSolidSurface(
        shape = RoundedCornerShape(24.dp),
        borderColor = BookAiPurple,
        borderWidth = 1.5.dp,
        modifier = Modifier.fillMaxWidth()
            .padding(top = 2.dp)) {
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

/** v232 (PlaceCard, S3): the place card — the
 *  WALLET_MOMENT producer's card body, beside
 *  BrowsingForNowCard in the same footer path.
 *  Content from the binding only (drawing spec
 *  §6.6): line 1 = the place label; line 2 = the
 *  card line (the binding's cardDisplayName, or
 *  the generic line for a pre-amendment binding).
 *  The acts are §6.6's, verbatim: a tap opens the
 *  card in Intent Wallet (the Q3 contract,
 *  consumed from the Wallet's receiving end) and
 *  records usage — a tap NEVER dismisses; the ✕
 *  is "Not now" (NOT_NOW_UNTIL, +4h); long-press
 *  opens the menu — "Open card" · "Not now" ·
 *  "Don't show this card here" (DONT_SUGGEST on
 *  the binding) · "Why this card?" (explains,
 *  authors nothing). No place-wide or global
 *  entry exists here — the global act is the
 *  §9.6 master switch. The menu renders inline,
 *  the capsule's established expansion pattern
 *  (the same reason BrowsingForNowCard's Why
 *  this? expands inline: this also runs in the
 *  overlay window, where a dialog cannot). */
@Composable
fun PlaceCardForNowCard(prefs: Prefs) {
    if (!prefs.intentEngineEnabled ||
            !prefs.intentCapsuleEnabled ||
            prefs.intentPausedUntil >
                System.currentTimeMillis()) return
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var menuOpen by remember { mutableStateOf(false) }
    var whyOpen by remember { mutableStateOf(false) }
    val binding = PlaceCardUiState.binding ?: return
    val walletPresent = PlaceCardUiState.walletPresent
    fun notNow() {
        authorFeedback(context,
            FeedbackSubjectKind.PLACE_CARD,
            binding.recordId(),
            FeedbackAction.NOT_NOW_UNTIL,
            until = System.currentTimeMillis() +
                PLACECARD_NOT_NOW_MS)
        refreshPlaceCardUiState(context)
    }
    fun openCard() {
        if (!walletPresent) return
        IslandState.minimise()
        openPlaceCardInWallet(context, binding)
        refreshPlaceCardUiState(context)
    }
    CapsuleSolidSurface(
        shape = RoundedCornerShape(24.dp),
        borderColor = BookAiPurple,
        borderWidth = 1.5.dp,
        modifier = Modifier.fillMaxWidth()
            .padding(top = 2.dp)) {
        Column(Modifier.padding(
                horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment =
                    Alignment.CenterVertically) {
                DuoGlyph("sparkle", BookAiPurple, 14.dp)
                Spacer(Modifier.width(6.dp))
                Text(tr("For now") + " · " +
                        tr("Place card"),
                    color = theme.onIsland
                        .copy(alpha = .65f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = { notNow() },
                    contentPadding =
                        androidx.compose.foundation.layout
                            .PaddingValues(
                                horizontal = 8.dp,
                                vertical = 4.dp)) {
                    Text("✕", color = theme.onIsland,
                        fontSize = 14.sp) }
            }
            Column(Modifier.fillMaxWidth()
                    .combinedClickable(
                        onClick = { openCard() },
                        onLongClick = {
                            menuOpen = !menuOpen })
                    .padding(top = 4.dp)) {
                Text(binding.label,
                    color = theme.onIsland,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2, lineHeight = 20.sp)
                Text(if (binding.cardDisplayName != null)
                        binding.cardDisplayName!!
                    else tr(PLACECARD_GENERIC_CARD_LINE),
                    color = theme.onIsland
                        .copy(alpha = .65f),
                    fontSize = 14.sp, lineHeight = 18.sp,
                    modifier = Modifier.padding(top = 2.dp))
            }
            if (menuOpen) {
                @Composable
                fun MenuRow(title: String,
                            subtitle: String,
                            act: () -> Unit,
                            rawSubtitle: Boolean = false) {
                    Column(Modifier.fillMaxWidth()
                            .clickable { act() }
                            .padding(horizontal = 8.dp,
                                vertical = 6.dp)) {
                        Text(tr(title),
                            color = theme.onIsland,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold)
                        Text(if (rawSubtitle) subtitle
                                else tr(subtitle),
                            color = theme.onIsland
                                .copy(alpha = .65f),
                            fontSize = 11.sp,
                            lineHeight = 15.sp)
                    }
                }
                Column(Modifier.padding(top = 6.dp)) {
                    MenuRow("Open card",
                        "Opens in Intent Wallet",
                        { menuOpen = false; openCard() })
                    MenuRow("Not now",
                        "Hide for this visit",
                        { menuOpen = false; notNow() })
                    MenuRow("Don't show this card here",
                        "Until you turn it back on in Place cards settings",
                        {
                        menuOpen = false
                        authorFeedback(context,
                            FeedbackSubjectKind.PLACE_CARD,
                            binding.recordId(),
                            FeedbackAction.DONT_SUGGEST)
                        refreshPlaceCardUiState(context) })
                    MenuRow("Why this card?",
                        tr("You're at ") + binding.label +
                            tr(", saved on this card in your Wallet"),
                        { whyOpen = !whyOpen },
                        rawSubtitle = true)
                    if (whyOpen)
                        Text(tr("You're at ") +
                                binding.label +
                                tr(", saved on this card in your Wallet"),
                            color = theme.onIsland
                                .copy(alpha = .75f),
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                            softWrap = true,
                            modifier = Modifier
                                .padding(horizontal = 8.dp,
                                    vertical = 4.dp))
                }
            }
        }
    }
}
