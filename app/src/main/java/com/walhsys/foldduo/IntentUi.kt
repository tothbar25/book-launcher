package com.walhsys.foldduo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
    Text(tr("Everything stays on this phone. No account, no analytics upload."),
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
        Text(tr("Intent Network and your data are below."),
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
    var profileOn by remember {
        mutableStateOf(store.receiveIntentProfile) }
    var profileRevealed by remember {
        mutableStateOf(false) }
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
    head("Intent Network status")
    if (status.isNotBlank() &&
            !status.contains("could not be verified"))
        body(status)
    
    if (store.lastAt > 0) body("Last sync: " +
        java.text.SimpleDateFormat("d MMM, HH:mm",
            java.util.Locale.getDefault())
            .format(java.util.Date(store.lastAt)) + ".")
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
        Text(tr("Sync now")) }
    Spacer(Modifier.height(8.dp))
    SettingSwitch("Sync",
        "Pause or turn off the Intent Network.",
        syncOn) {
        syncOn = it; store.syncEnabled = it }
    if (syncOn) SettingSwitch(
        "Intent Network on this device",
        "Boo(k) apps recognise each other automatically.",
        autoOn) {
        autoOn = it; store.autoEnabled = it }
    head("Boo(k) apps on this device")
    body("Boo(k) Launcher · this app")
    for (app in ecosystemSiblings(LAUNCHER_PACKAGE)) {
        // v160 one-truth status per sibling:
        // Connected · live only after a mutual
        // verified exchange (joined +
        // lastVerifiedAt); Couldn't verify only
        // after a fresh probe failure, with the
        // plain reason code underneath.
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
        body(app.displayName + " · " +
            tr(siblingLinkLabel(link)))
        when (link) {
            SiblingLinkStatus.COULDNT_VERIFY ->
                body(syncRefusalLabel(app.displayName,
                    if (recognised) reason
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
    if (paired.isEmpty())
        body("No other devices yet. Add one below with its QR code or pairing code.")
    for (d in paired) {
        body(d.identity.deviceName +
            if (d.lastImportAt > 0) " · " +
                tr("last sync") + " " +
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
    SettingSwitch("Intent Profile for autofill",
        "Your name, home and work address, phone and email from Intent Vault, for form autofill suggestions. It arrives encrypted, is stored encrypted on this phone, and is only shown after you confirm it is you. The launcher never edits or shares it.",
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
                        onError = {
                            securityNote = it })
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
                        securityNote = tr(s.label) +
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
    body("Search text, notification text, calendar titles, precise location and learned habits never travel.")
    head("Export / import")
    body("Save or restore your launcher settings, layout and categories as a file.")
    BackupSettings()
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
 *  - WALLET_MOMENT: Intent Wallet does not exist
 *    yet — registered so the Wallet brick plugs
 *    its moment surfacing (ticket / loyalty at
 *    the right moment) into this same stack.
 *    NO producer, NEVER renders in this build;
 *    no fake content is invented for it.
 *  - MORNING_BRIEFING: the producer lands in
 *    Step 2e (morning briefing capsule card).
 *    Registered now, NEVER renders in this build. */
enum class CapsuleCardType {
    FOR_NOW, CONTINUE_BROWSING, WALLET_MOMENT,
    MORNING_BRIEFING
}

/** True only for types with a real backing
 *  producer in this build. Pure, tested. */
fun capsuleCardTypeHasProducer(
        type: CapsuleCardType): Boolean =
    type == CapsuleCardType.FOR_NOW ||
        type == CapsuleCardType.CONTINUE_BROWSING

/** Per-type relevance floor: below it the type
 *  is omitted entirely. FOR_NOW's floor mirrors
 *  the confidence gate in capsuleIntentRelevant
 *  (a FOR_NOW candidate is only ever built from
 *  a pick that already passed that gate, so the
 *  floor can never hide a previously-shown app
 *  card). The two producer-less types carry a
 *  placeholder floor for their future bricks.
 *  Pure, tested. */
fun capsuleCardTypeThreshold(
        type: CapsuleCardType): Double =
    when (type) {
        CapsuleCardType.FOR_NOW -> 0.25
        CapsuleCardType.CONTINUE_BROWSING -> 0.1
        CapsuleCardType.WALLET_MOMENT -> 0.5
        CapsuleCardType.MORNING_BRIEFING -> 0.5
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
    // v193 (Step 2d): the footer is a PLAN of
    // card types (registry above), not a fixed
    // pair of cards. Candidates are built only
    // from real state; weak or absent types are
    // omitted entirely; surviving cards render
    // strongest-first inside the same scrollable
    // capsule column (M15), under the same v190
    // overlay transform — the plan only decides
    // WHICH cards compose, never layout, window
    // sizing or the morph.
    val appPick = CapsuleIntentState.pick
    // Pre-v193 semantics kept: a dismissed pick
    // suppresses the whole footer until the
    // probe replaces it.
    if (appPick != null &&
            appPick.first.packageName ==
                CapsuleIntentState.dismissedPkg) return
    val candidates =
        mutableListOf<CapsuleCardCandidate>()
    if (appPick != null)
        candidates += CapsuleCardCandidate(
            CapsuleCardType.FOR_NOW,
            appPick.second.confidence)
    BrowsingForNowState.pick?.let { pick ->
        candidates += CapsuleCardCandidate(
            CapsuleCardType.CONTINUE_BROWSING,
            capsuleBrowsingRelevance(pick.visits)) }
    for (type in capsuleCardPlan(candidates)) {
        when (type) {
            CapsuleCardType.FOR_NOW ->
                CapsuleForNowAppCard(prefs)
            CapsuleCardType.CONTINUE_BROWSING ->
                BrowsingForNowCard(prefs)
            // Registered types without a producer
            // never reach the plan; no fake card.
            else -> Unit
        }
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
