package com.walhsys.foldduo

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * v156 Wipe my data (Barney 23 Dec 18:28-18:30,
 * spec ~/workspace/ecosystem/intent-wipe-spec.md,
 * contract sync-protocol §15). Settings > Privacy
 * & learning > Wipe my data, first row, same flow
 * and wording in every Boo(k) app: pick level /
 * categories -> plain summary + export offer ->
 * fresh stored-PIN or strong-biometric confirmation
 * (even if already unlocked) -> level 3 types WIPE,
 * levels 1-2 confirm dialog -> only then wipe.
 * Cancel/fail at any stage wipes nothing.
 *
 * A wipe writes a signed epoch record in namespace
 * shared.wipe plus a tombstone per wiped namespace.
 * Epochs always travel (sync pause/toggles cannot
 * scope them out) and are kept forever as the
 * stale-package guard: pre-wipe data can never
 * resurrect. The launcher holds learned data and
 * synced suggestion records; bookmarks, history,
 * tabs, media, passwords, 2FA and notes live in
 * the browser / Intent Locker and wipe there when
 * the epoch reaches them — stated plainly in UI,
 * never silently bundled.
 */

/** Canonical epoch category tokens (§15 order). */
val WIPE_CATEGORY_TOKENS = listOf(
    "learned", "bookmarks", "history", "tabs",
    "settings", "media", "passwords", "twofa",
    "notes")

/** Category -> sync namespaces it wipes (§15). */
fun wipeNamespacesFor(categories: Set<String>):
        Set<String> {
    val all = if ("everything" in categories)
        WIPE_CATEGORY_TOKENS.toSet() else categories
    val out = linkedSetOf<String>()
    for (c in WIPE_CATEGORY_TOKENS) {
        if (c !in all) continue
        when (c) {
            "learned" -> out += listOf(
                "shared.intent.concepts",
                "browser.suggestions",
                "launcher.suggestions")
            "bookmarks" -> out += "browser.bookmarks"
            "history" -> out += "browser.history"
            "tabs" -> out += "browser.tabs"
            "settings" -> out += listOf(
                "browser.settings", "browser.discover",
                "browser.extensions")
            "media" -> out += "browser.media"
            "passwords" -> out += "shared.passwords"
            "twofa" -> out += "shared.twofa"
            "notes" -> out += "browser.reading"
        }
    }
    return out
}

data class WipeEpoch(
    val id: String,
    val categories: Set<String>,
    val at: Long,
    val level: Int)

/** Categories a level wipes. Level 1 is learned
 *  only — passwords/2FA are never bundled into it.
 *  Level 3 is every category plus the marker. */
fun wipeLevelCategories(level: Int,
                        ticked: Set<String>):
        Set<String> = when (level) {
    1 -> setOf("learned")
    3 -> WIPE_CATEGORY_TOKENS.toSet() + "everything"
    else -> ticked.filter {
        it in WIPE_CATEGORY_TOKENS }.toSet()
}

fun newWipeEpoch(level: Int, ticked: Set<String>,
                 at: Long, randomHex: String):
        WipeEpoch = WipeEpoch(
    id = "wipe-$at-$randomHex",
    categories = wipeLevelCategories(level, ticked),
    at = at, level = level)

fun wipeEpochRecord(epoch: WipeEpoch): SyncRecord =
    SyncRecord(
        SyncCategory.WIPE.id, epoch.id, epoch.at,
        fields = mapOf(
            "v" to "1",
            "epoch" to epoch.id,
            "categories" to WIPE_CATEGORY_TOKENS
                .filter { it in epoch.categories }
                .plus(if ("everything" in
                        epoch.categories)
                    listOf("everything") else emptyList())
                .joinToString(","),
            "at" to epoch.at.toString(),
            "level" to epoch.level.toString()))

/** Validate an epoch record. Unknown category
 *  tokens or a level/marker mismatch are refused
 *  whole, never half-applied (§15). */
fun parseWipeEpoch(record: SyncRecord): WipeEpoch? {
    if (record.category != SyncCategory.WIPE.id ||
            record.deleted) return null
    val f = record.fields
    if (f["v"] != "1") return null
    val id = f["epoch"] ?: return null
    if (id != record.id || !id.startsWith("wipe-"))
        return null
    val at = f["at"]?.toLongOrNull() ?: return null
    if (at != record.updatedAt || at <= 0) return null
    val level = f["level"]?.toIntOrNull() ?: return null
    if (level !in 1..3) return null
    val cats = (f["categories"] ?: "")
        .split(",").filter { it.isNotBlank() }.toSet()
    if (cats.isEmpty()) return null
    if (cats.any { it !in WIPE_CATEGORY_TOKENS &&
            it != "everything" }) return null
    when (level) {
        1 -> if (cats != setOf("learned")) return null
        2 -> if ("everything" in cats) return null
        3 -> if ("everything" !in cats ||
                !cats.containsAll(WIPE_CATEGORY_TOKENS))
            return null
    }
    return WipeEpoch(id, cats, at, level)
}

/** One tombstone per wiped namespace, stamped at
 *  the epoch (§15). */
fun wipeTombstones(epoch: WipeEpoch):
        List<SyncRecord> =
    wipeNamespacesFor(epoch.categories).map { ns ->
        SyncRecord(ns, "wipe:${epoch.id}", epoch.at,
            deleted = true)
    }

/** Latest epoch time per wiped namespace — the
 *  guard, derived from stored epochs so a local
 *  edit cannot weaken it. */
fun wipeGuardByNamespace(epochs: List<WipeEpoch>):
        Map<String, Long> {
    val out = mutableMapOf<String, Long>()
    for (e in epochs)
        for (ns in wipeNamespacesFor(e.categories))
            if (e.at > (out[ns] ?: 0L)) out[ns] = e.at
    return out
}

/** Stale-package guard: a non-tombstone record for
 *  a wiped namespace stamped at or before the epoch
 *  is rejected wherever it arrives. Genuinely new
 *  data after the epoch lands normally. */
fun wipeRejectsRecord(record: SyncRecord,
                      epochs: List<WipeEpoch>): Boolean {
    if (record.deleted) return false
    if (record.category == SyncCategory.WIPE.id)
        return false
    val guard = wipeGuardByNamespace(epochs)[
        record.category] ?: return false
    return record.updatedAt <= guard
}

fun storedWipeEpochs(store: BookSyncStore):
        List<WipeEpoch> =
    (parseSyncRecords(store.wipeEpochs) ?: emptyList())
        .mapNotNull { parseWipeEpoch(it) }

fun recordWipeEpoch(store: BookSyncStore,
                    epoch: WipeEpoch) {
    val current = parseSyncRecords(store.wipeEpochs)
        ?: emptyList()
    if (current.any { it.id == epoch.id }) return
    store.wipeEpochs = serialiseSyncRecords(
        current + wipeEpochRecord(epoch))
}

/** Apply an epoch to everything the launcher
 *  itself holds. Categories it does not hold
 *  (bookmarks, passwords, 2FA, notes...) wipe in
 *  the app that holds them when the epoch arrives
 *  there. Level 3 also revokes pairings, destroys
 *  the sync keys (crypto-shredding) and starts a
 *  fresh identity — callers publish the signed
 *  epoch BEFORE this, with the current identity. */
fun applyWipeLocally(ctx: Context,
                     store: BookSyncStore,
                     epoch: WipeEpoch) {
    val namespaces = wipeNamespacesFor(epoch.categories)
    if ("learned" in epoch.categories ||
            "everything" in epoch.categories) {
        IntentStore.reset(ctx)
        store.suppressedHosts = emptySet()
        store.notNowHosts = emptyMap()
        BrowsingForNowState.pick = null
    }
    if ("browser.suggestions" in namespaces)
        store.browserRecords = ""
    val foreign = parseSyncRecords(store.foreignRecords)
        ?: emptyList()
    if (foreign.isNotEmpty())
        store.foreignRecords = serialiseSyncRecords(
            foreign.filter {
                it.category !in namespaces })
    store.lastPublishHash = ""
    if (epoch.level == 3) {
        store.pairedDevices = "[]"
        store.browserRecords = ""
        store.foreignRecords = ""
        destroySyncIdentityKeys()
        // Fresh random identity; the wiped one
        // cannot rejoin.
        try { ensureSyncIdentity(store) }
        catch (e: Exception) { }
    }
    // v157: gesture stats are learned data.
    GestureStats.reset(ctx)
    SuggestionRefresh.tick++
    BrowsingForNowState.tick++
}

/** Send the signed epoch + tombstones to Boo(k)
 *  apps on this device. An explicit wipe overrides
 *  a same-device sync pause for the wipe only
 *  (§15), so no toggle gates this. Returns true
 *  when a package was sent. */
fun publishWipeEpoch(ctx: Context,
                     store: BookSyncStore,
                     epoch: WipeEpoch): Boolean {
    val peers = autoAppPeers(store)
    if (peers.isEmpty()) return false
    val own = ensureSyncIdentity(store)
    val records = listOf(wipeEpochRecord(epoch)) +
        wipeTombstones(epoch)
    var seq = store.logSeq + 1
    var prev = store.logHead
    val updates = records.map { record ->
        createSyncUpdate(own, { keystoreSign(it) },
            seq++, prev, record.updatedAt, record)
            .also { prev = it.hash }
    }
    val log = SyncLog(updates)
    store.logSeq = seq - 1
    store.logHead = prev
    val text = encryptSyncPayload(
        serialiseSyncPayload(updates, log.haveVector()),
        listOf(SyncCategory.WIPE.id),
        own, sign = { keystoreSign(it) },
        deviceRecipients = peers.map { it.identity },
        recoveryKeyNormalised = null,
        createdAt = System.currentTimeMillis())
    if (text.length > 400_000) return false
    // v157: wipe epoch to every auto peer
    // (browser + Intent Vault), not browser only.
    for (peer in peers) {
        if (peer.appPackage.isBlank()) continue
        ctx.sendBroadcast(Intent(SYNC_APP_ACTION)
            .setPackage(peer.appPackage)
            .putExtra("bookSyncPackage", text)
            .putExtra("bookSyncAutomatic", true))
    }
    return true
}

/** Execute a confirmed wipe: sign + deliver the
 *  epoch with the current identity first, then
 *  wipe locally (level 3 destroys keys last).
 *  Returns the plain per-app/device status. */
fun executeWipe(ctx: Context, level: Int,
                ticked: Set<String>): String {
    val store = BookSyncStore(ctx)
    val at = System.currentTimeMillis()
    val randomHex = ByteArray(6).also {
        java.security.SecureRandom().nextBytes(it)
    }.joinToString("") { "%02x".format(it) }
    val epoch = newWipeEpoch(level, ticked, at,
        randomHex)
    recordWipeEpoch(store, epoch)
    val sent = try {
        publishWipeEpoch(ctx, store, epoch)
    } catch (e: Exception) { false }
    applyWipeLocally(ctx, store, epoch)
    val paired = parsePairedDevices(store.pairedDevices)
        .count { it.source != "auto-app" }
    val status = buildString {
        append("Done on this phone in Boo(k) Launcher. ")
        append(if (sent)
            "Sent to Boo(k) Browser on this device. "
            else
            "Boo(k) Browser has not received it yet — " +
                "it wipes when it next syncs. ")
        if (epoch.categories.any {
                it in listOf("passwords", "twofa") })
            append("Passwords and 2FA wipe in " +
                "Intent Locker when it receives " +
                "the wipe. ")
        if (paired > 0 || level == 3)
            append("Paired devices wipe on their " +
                "next sync; a device that never " +
                "reconnects keeps its local copy " +
                "until it does and cannot share it " +
                "back — uninstall and clear data " +
                "removes it there.")
    }.trim()
    store.wipeStatus = status
    store.lastStatus = status
    store.lastAt = at
    return status
}

/** Fresh step-up auth for wipe: strong biometric
 *  or device credential, prompted every time even
 *  if the app is already unlocked (§15). */
fun promptWipeAuth(context: Context,
                   onSuccess: () -> Unit,
                   onError: (String) -> Unit) {
    try {
        val activity = context as? android.app.Activity
            ?: run {
                onError(tr("Biometrics unavailable here."))
                return }
        val executor = androidx.core.content
            .ContextCompat.getMainExecutor(context)
        val prompt = android.hardware.biometrics
            .BiometricPrompt.Builder(activity)
            .setTitle(tr("Wipe my data"))
            .setSubtitle(tr(
                "Confirm it is you before anything wipes"))
            .apply {
                if (android.os.Build.VERSION.SDK_INT >= 30)
                    setAllowedAuthenticators(
                        android.hardware.biometrics
                            .BiometricManager.Authenticators
                            .BIOMETRIC_STRONG or
                        android.hardware.biometrics
                            .BiometricManager.Authenticators
                            .DEVICE_CREDENTIAL)
                else @Suppress("DEPRECATION")
                    setDeviceCredentialAllowed(true)
            }
            .build()
        prompt.authenticate(
            android.os.CancellationSignal(), executor,
            object : android.hardware.biometrics
                .BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(
                    result: android.hardware.biometrics
                        .BiometricPrompt
                        .AuthenticationResult?) {
                    onSuccess()
                }
                override fun onAuthenticationError(
                    errorCode: Int,
                    errString: CharSequence?) {
                    if (errorCode != 10 && errorCode != 13)
                        onError(errString?.toString()
                            ?: tr("Biometric unlock failed."))
                }
            })
    } catch (e: Exception) {
        onError(tr("Biometric unlock failed."))
    }
}

private val WIPE_CATEGORY_LABELS = listOf(
    "learned" to "What Intent learned",
    "bookmarks" to "Bookmarks",
    "history" to "History",
    "tabs" to "Tabs and sessions",
    "settings" to "Synced settings",
    "media" to "Media positions",
    "passwords" to "Passwords",
    "twofa" to "2FA and backup codes",
    "notes" to "Notes and reading")

@Composable
fun WipeSettings(prefs: Prefs) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var level by remember { mutableStateOf(1) }
    var ticked by remember {
        mutableStateOf(setOf<String>()) }
    // pick -> auth -> confirm -> done. Nothing
    // wipes before auth + confirm; cancel at any
    // stage keeps the choices and wipes nothing.
    var stage by remember { mutableStateOf("pick") }
    var pin by remember { mutableStateOf("") }
    var wipeText by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var showExport by remember { mutableStateOf(false) }
    var doneStatus by remember {
        mutableStateOf<String?>(null) }
    val store = remember { BookSyncStore(context) }
    val canBiometric = remember {
        biometricAvailable(context) }
    val hasPin = prefs.hasHiddenPin

    @Composable
    fun head(text: String) {
        Spacer(Modifier.height(16.dp))
        Text(tr(text), color = theme.onSheet,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold)
    }
    @Composable
    fun body(text: String) {
        Text(tr(text),
            color = theme.onSheet.copy(alpha = .68f),
            fontSize = 13.sp, lineHeight = 18.sp,
            modifier = Modifier.padding(top = 4.dp))
    }

    Text(tr("Your data stays yours. Wipe it from every Boo(k) app and device anytime here — no account, no email, no support ticket."),
        color = theme.onSheet.copy(alpha = .72f),
        fontSize = 13.sp, lineHeight = 19.sp)
    if (store.wipeStatus.isNotBlank() &&
            stage != "done")
        body(store.wipeStatus)

    if (stage == "done") {
        head("Wipe done")
        body(doneStatus ?: "")
        body("Export or backup files you saved yourself cannot be recalled — wipe covers the Boo(k) network, not your own files.")
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = {
            stage = "pick"; wipeText = ""; pin = ""
        }, shape = RoundedCornerShape(50)) {
            Text(tr("Back"), color = theme.onSheet) }
        return
    }

    head("What do you want to wipe?")
    WipeLevelRow(level == 1,
        "Forget what Intent learned",
        "Learned profile, habits, suggestions and feedback, in every Boo(k) app and on every paired device.") {
        level = 1 }
    WipeLevelRow(level == 2,
        "Wipe synced data",
        "Pick categories below. Passwords and 2FA are labelled plainly and are never bundled into forgetting.") {
        level = 2 }
    if (level == 2) {
        for ((token, label) in WIPE_CATEGORY_LABELS) {
            Row(verticalAlignment =
                    Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
                    .clickable {
                        ticked = if (token in ticked)
                            ticked - token
                        else ticked + token
                    }
                    .padding(vertical = 2.dp)) {
                Checkbox(checked = token in ticked,
                    onCheckedChange = { on ->
                        ticked = if (on)
                            ticked + token
                        else ticked - token
                    })
                Text(tr(label), color = theme.onSheet,
                    fontSize = 15.sp)
            }
        }
        body("The launcher itself holds what Intent learned and synced suggestions. Bookmarks, history, tabs, media, passwords, 2FA and notes wipe in the Boo(k) app that holds them when the wipe reaches it.")
    }
    WipeLevelRow(level == 3,
        "Wipe everything and start again",
        "Everything above, plus unpair every device and destroy the sync keys, so any encrypted copy left anywhere is unreadable. A fresh identity starts after.") {
        level = 3 }

    head("Before you wipe")
    body("You can export your launcher settings first. Files you saved yourself cannot be recalled by a wipe.")
    Spacer(Modifier.height(6.dp))
    OutlinedButton(onClick = {
        showExport = !showExport
    }, shape = RoundedCornerShape(50)) {
        Text(tr(if (showExport) "Hide export"
            else "Export first"),
            color = theme.onSheet) }
    if (showExport) BackupSettings()

    head("Summary")
    body(when (level) {
        1 -> "Boo(k) will forget what Intent learned, here and in every Boo(k) app and paired device when they next sync. Layout, settings, bookmarks and passwords stay."
        3 -> "Everything wipes: what Intent learned and all synced data in every Boo(k) app and paired device, pairings are revoked and the sync keys are destroyed. Your home layout stays on this phone. This cannot be undone."
        else -> if (ticked.isEmpty())
            "Tick at least one category above."
        else "These categories wipe in every Boo(k) app and paired device when they next sync: " +
            WIPE_CATEGORY_LABELS
                .filter { it.first in ticked }
                .joinToString(", ") { tr(it.second) } +
            ". Nothing else is touched."
    })
    body("A device that is offline wipes on its next sync, before it can share anything old back. A device that never reconnects keeps its local copy until it does; uninstall and clear data removes it there.")

    error?.let {
        Text(it, color = theme.onSheet,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 8.dp))
    }

    if (stage == "pick") {
        Spacer(Modifier.height(14.dp))
        Button(onClick = {
            error = null; stage = "auth"
        }, enabled = level != 2 || ticked.isNotEmpty(),
            shape = RoundedCornerShape(50)) {
            Text(tr("Continue")) }
    }

    if (stage == "auth") {
        head("Confirm it is you")
        body("Nothing wipes until you confirm with your fingerprint, face, device PIN or your stored Boo(k) PIN — even though the app is already open. Cancelling wipes nothing and keeps your choices.")
        if (!canBiometric && !hasPin) {
            body("No fingerprint, face or device PIN is set up, and no Boo(k) PIN is stored, so there is no safe way to confirm. Set up a screen lock in Android Settings, or a PIN under Hidden apps, then come back. Nothing has wiped.")
        }
        if (canBiometric) {
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                promptWipeAuth(context,
                    onSuccess = {
                        error = null; stage = "confirm" },
                    onError = { error = it })
            }, shape = RoundedCornerShape(50)) {
                Text(tr("Confirm with fingerprint or device PIN")) }
        }
        if (hasPin) {
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(pin, { pin = it },
                Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(tr("Stored Boo(k) PIN")) },
                visualTransformation =
                    PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.NumberPassword))
            Spacer(Modifier.height(6.dp))
            Button(onClick = {
                if (prefs.verifyHiddenPin(pin)) {
                    pin = ""; error = null
                    stage = "confirm"
                } else {
                    val wait =
                        prefs.hiddenPinLockoutSeconds()
                    error = if (wait > 0)
                        tr("Too many wrong tries. Wait a moment and try again.")
                    else tr("That PIN is not right. Nothing has wiped.")
                }
            }, enabled = pin.isNotBlank(),
                shape = RoundedCornerShape(50)) {
                Text(tr("Confirm with PIN")) }
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = {
            stage = "pick"; pin = ""; error = null
        }) { Text(tr("Cancel"), color = theme.onSheet) }
    }

    if (stage == "confirm" && level == 3) {
        head("Last step")
        body("Type WIPE to wipe everything and start again. Cancelling wipes nothing.")
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(wipeText, { wipeText = it },
            Modifier.fillMaxWidth(), singleLine = true,
            label = { Text("WIPE") })
        Spacer(Modifier.height(8.dp))
        Row {
            Button(onClick = {
                doneStatus = executeWipe(context, 3,
                    ticked)
                stage = "done"
            }, enabled = wipeText == "WIPE",
                shape = RoundedCornerShape(50)) {
                Text(tr("Wipe everything")) }
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = {
                stage = "pick"; wipeText = ""
            }) {
                Text(tr("Cancel"), color = theme.onSheet) }
        }
    }
    if (stage == "confirm" && level != 3)
        AlertDialog(
            onDismissRequest = { stage = "pick" },
            title = { Text(tr("Wipe now?")) },
            text = { Text(tr(
                "This wipes what you picked, in every Boo(k) app and paired device when they next sync. This cannot be undone.")) },
            confirmButton = {
                Button(onClick = {
                    doneStatus = executeWipe(context,
                        level, ticked)
                    stage = "done"
                }) { Text(tr("Wipe")) }
            },
            dismissButton = {
                TextButton(onClick = {
                    stage = "pick"
                }) { Text(tr("Cancel")) }
            })
}

@Composable
private fun WipeLevelRow(selected: Boolean,
                         title: String,
                         subtitle: String,
                         onPick: () -> Unit) {
    val theme = LocalDuoTheme.current
    Row(verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
            .clickable { onPick() }
            .padding(vertical = 8.dp)) {
        Checkbox(checked = selected,
            onCheckedChange = { onPick() })
        Column(Modifier.weight(1f)) {
            Text(tr(title), color = theme.onSheet,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold)
            Text(tr(subtitle),
                color = theme.onSheet.copy(alpha = .68f),
                fontSize = 12.sp, lineHeight = 17.sp)
        }
    }
}
