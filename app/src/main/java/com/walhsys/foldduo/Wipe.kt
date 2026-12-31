package com.walhsys.foldduo

import com.walhsys.bookcore.sync.encryptSyncPayload
import com.walhsys.bookcore.sync.guardFromEpochs
import com.walhsys.bookcore.sync.guardNamespaces
import com.walhsys.bookcore.sync.PARCEL_BUDGET_BYTES
import com.walhsys.bookcore.sync.makeUndoRecord
import com.walhsys.bookcore.sync.parcelBytes
import com.walhsys.bookcore.sync.masterKeyVerified
import com.walhsys.bookcore.sync.normaliseRecoveryKey
import com.walhsys.bookcore.sync.parseSyncRecords
import com.walhsys.bookcore.sync.recoveryKeyId
import com.walhsys.bookcore.sync.rowSurvivesEpoch
import com.walhsys.bookcore.sync.serialiseSyncPayload
import com.walhsys.bookcore.sync.serialiseSyncRecords
import com.walhsys.bookcore.sync.undoEpochIdFromRecord
import com.walhsys.bookcore.sync.wipeEpochFromRecord
import com.walhsys.bookcore.sync.wipeStaleGuardRejects
import com.walhsys.bookcore.sync.UNDO_WARNING
import com.walhsys.bookcore.sync.WipeEpoch as CoreWipeEpoch

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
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
 * the browser / Intent Vault and wipe there when
 * the epoch reaches them — stated plainly in UI,
 * never silently bundled.
 */

/** Canonical epoch category tokens (§15 order). */
val WIPE_CATEGORY_TOKENS = listOf(
    "learned", "bookmarks", "history", "tabs",
    "settings", "media", "passwords", "twofa",
    "notes")

data class WipeEpoch(
    val id: String,
    val categories: Set<String>,
    val at: Long,
    val level: Int)

/** v222 (Commission 2, Step 4): the app-side working
 *  epoch <-> the core's epoch (EpochCore). The local
 *  WipeEpoch stays the type the flow, storage and UI
 *  use (the plan's Step-4 disposition); every §15
 *  DECISION — parse, namespaces, guard, freshness,
 *  consent, time scope, undo — is the core's, taken
 *  through these conversions. The category list is
 *  serialised in the app's canonical order (the
 *  WIPE_CATEGORY_TOKENS order, "everything" last) —
 *  the exact order the pre-adoption wipeEpochRecord
 *  wrote, so the persisted record form is byte-
 *  identical (Step-0 fixture (f) proves it). */
fun WipeEpoch.toCore(): CoreWipeEpoch =
    CoreWipeEpoch(id,
        WIPE_CATEGORY_TOKENS.filter { it in categories }
            .plus(if ("everything" in categories)
                listOf("everything") else emptyList()),
        at, level)

fun CoreWipeEpoch.toLocal(): WipeEpoch =
    WipeEpoch(epochId, categories.toSet(), at, level)

/** Category -> sync namespaces it wipes (§15) —
 *  the core's WipeCat mapping (EpochCore), v222
 *  Step 4. ADOPTION DELTA, named: the Intent
 *  Profile namespaces (shared.intent.profile +
 *  legacy shared.profile) ride the LEARNED token
 *  in the canonical mapping, not SETTINGS as the
 *  v159/v160 local table had them — a learned
 *  epoch now covers the profile, a settings epoch
 *  no longer does (the Step-0 fixture (e) records
 *  both mappings). */
fun wipeNamespacesFor(categories: Set<String>):
        Set<String> =
    CoreWipeEpoch("", WIPE_CATEGORY_TOKENS
        .filter { it in categories }
        .plus(if ("everything" in categories)
            listOf("everything") else emptyList()),
        0L, 1).namespaces()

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

/** The epoch as its signed record — the core's
 *  toRecord over the conversion above; byte-
 *  identical to the pre-adoption form (fixture
 *  (f)). */
fun wipeEpochRecord(epoch: WipeEpoch): SyncRecord =
    epoch.toCore().toRecord()

/** Validate an epoch record — the core's strict
 *  parse (wipeEpochFromRecord), v222 Step 4.
 *  ADOPTION DELTAS, named (Step-0 fixture (e)
 *  records the v221 outcomes): the canonical parse
 *  does NOT require the "wipe-" id prefix, does
 *  NOT require a level-1 epoch to name exactly
 *  {learned}, and trims category tokens — records
 *  the local parse refused on those three grounds
 *  are now accepted as the fleet-wide shape
 *  dictates. The level<->everything rule, the
 *  unknown-token refusal and the at == updatedAt
 *  rule are unchanged. */
fun parseWipeEpoch(record: SyncRecord): WipeEpoch? =
    wipeEpochFromRecord(record)?.toLocal()

/** One tombstone per wiped namespace, stamped at
 *  the epoch (§15) — the core's planner over the
 *  canonical namespace mapping. */
fun wipeTombstones(epoch: WipeEpoch):
        List<SyncRecord> =
    com.walhsys.bookcore.sync.wipeTombstones(
        epoch.toCore())

/** Latest epoch time per wiped namespace — the
 *  guard, derived from stored epochs so a local
 *  edit cannot weaken it: the core's guard fold +
 *  namespace projection (EpochCore). */
fun wipeGuardByNamespace(epochs: List<WipeEpoch>):
        Map<String, Long> =
    guardNamespaces(guardFromEpochs(
        epochs.map { it.toCore() }))

/** Stale-package guard: a non-tombstone record for
 *  a wiped namespace stamped at or before the epoch
 *  is rejected wherever it arrives — the core's
 *  wipeStaleGuardRejects over the same guard. */
fun wipeRejectsRecord(record: SyncRecord,
                      epochs: List<WipeEpoch>): Boolean =
    wipeStaleGuardRejects(record, guardFromEpochs(
        epochs.map { it.toCore() }))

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
        // v238 (S-WEATHER-ADAPTER): the weather
        // adapter's cached forecast + attempt
        // state are derived context — they clear
        // with the learned category (the §7
        // item-5 reachability rule: if a builder
        // cannot wipe it, they may not store it).
        // The place and the toggle are the user's
        // own choices and survive.
        WeatherStore.clearCache(ctx)
    }
    if ("browser.suggestions" in namespaces)
        store.browserRecords = ""
    if (INTENT_PROFILE_CATEGORY in namespaces)
        clearIntentProfile(store)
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
        clearFleetSecurityState(store)
        // v238: level 3 reaches the weather
        // adapter's whole store, the place
        // included — wipe everything means
        // everything this adapter holds.
        WeatherStore.clearAll(ctx)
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

/** v216 (§15): apply a RECEIVED epoch, time-scoped
 *  to the epoch's own timestamp (rule 2) — the
 *  recording/application split's application half.
 *  Only rows stamped at or before [WipeEpoch.at] are
 *  deleted; everything learned/written after the
 *  epoch survives. Stores that carry no per-row
 *  timestamp (suppression lists, gesture counts) are
 *  treated as post-epoch and kept. The Intent
 *  Profile is one ciphertext under one LWW stamp, so
 *  it is scoped by that stamp. Settings are never
 *  touched by a received epoch here: this app holds
 *  no epoch-scoped settings store, and an explicit
 *  post-epoch choice is untouchable (rule 7) — the
 *  adopted provider default is likewise left alone.
 *  Level 3 reaches this function ONLY after the
 *  user's unlock + confirmation in Privacy & wipe
 *  (rule 5); its identity effects are inherently
 *  unscoped. */
fun applyWipeEpochScoped(ctx: Context,
                         store: BookSyncStore,
                         epoch: WipeEpoch) {
    val namespaces = wipeNamespacesFor(epoch.categories)
    if ("learned" in epoch.categories ||
            "everything" in epoch.categories) {
        IntentStore.applyLearnedEpoch(ctx, epoch.at)
        BrowsingForNowState.pick = null
        // v238 (S-WEATHER-ADAPTER): the weather
        // cache is time-scoped like the other
        // derived stores — only a cache fetched
        // at or before the epoch's stamp clears;
        // a forecast fetched after it survives.
        WeatherStore.clearCacheIfFetchedBy(ctx,
            epoch.at)
    }
    if ("browser.suggestions" in namespaces)
        store.browserRecords = serialiseSyncRecords(
            timeScopedRecords(
                parseSyncRecords(store.browserRecords)
                    ?: emptyList(),
                namespaces, epoch.at))
    if (INTENT_PROFILE_CATEGORY in namespaces &&
            store.profileUpdatedAt in 1..epoch.at)
        clearIntentProfile(store)
    val foreign = parseSyncRecords(store.foreignRecords)
        ?: emptyList()
    if (foreign.isNotEmpty())
        store.foreignRecords = serialiseSyncRecords(
            timeScopedRecords(foreign, namespaces,
                epoch.at))
    store.lastPublishHash = ""
    if (epoch.level == 3) {
        store.pairedDevices = "[]"
        store.browserRecords = ""
        store.foreignRecords = ""
        clearFleetSecurityState(store)
        // v238: the level-3 identity effects here
        // are inherently unscoped (see the header);
        // the weather adapter's whole store goes
        // with them, as in applyWipeLocally.
        WeatherStore.clearAll(ctx)
        destroySyncIdentityKeys()
        // Fresh random identity; the wiped one
        // cannot rejoin.
        try { ensureSyncIdentity(store) }
        catch (e: Exception) { }
    }
    SuggestionRefresh.tick++
    BrowsingForNowState.tick++
}

/** v216 (rule 10): announce an undo to the fleet —
 *  the signed undo-<epochId> record rides its own
 *  package, exactly like an epoch. */
fun publishWipeUndo(ctx: Context,
                    store: BookSyncStore,
                    epochId: String): Boolean {
    val peers = autoAppPeers(store)
    if (peers.isEmpty()) return false
    val own = ensureSyncIdentity(store)
    val records = listOf(wipeUndoRecord(epochId,
        System.currentTimeMillis()))
    val updates = appendSyncUpdates(store, own, records)
    val log = SyncLog(updates)
    val text = encryptSyncPayload(
        serialiseSyncPayload(updates, log.haveVector()),
        listOf(SyncCategory.WIPE.id),
        own, sign = { keystoreSign(it) },
        deviceRecipients = peers.map { it.identity },
        recoveryKeyNormalised = null,
        createdAt = System.currentTimeMillis())
    // v222 (Step 5): the canonical measure — parcel
    // bytes against the parcel budget (was the
    // 400,000-char cap; R4).
    if (parcelBytes(text) > PARCEL_BUDGET_BYTES)
        return false
    for (peer in peers) {
        if (peer.appPackage.isBlank()) continue
        ctx.sendBroadcast(Intent(SYNC_APP_ACTION)
            .setPackage(peer.appPackage)
            .putExtra("bookSyncPackage", text)
            .putExtra("bookSyncAutomatic", true))
    }
    return true
}

/** v216 (rule 10): perform an undo the user has
 *  authorised with the fleet recovery key (the
 *  verification happens in the settings surface,
 *  before this is called). Restores the learned
 *  profile from the newest surviving copy, marks
 *  the epoch undone so it can never re-apply, and
 *  announces the undo to the fleet. Learned/profile
 *  scope only. Returns false when no copy is held. */
fun performUndo(ctx: Context, epochId: String):
        Boolean {
    val store = BookSyncStore(ctx)
    val copy = parseSyncRecords(store.undoCopyRecord)
        ?.firstOrNull() ?: return false
    val epoch = storedWipeEpochs(store)
        .firstOrNull { it.id == epochId }
    val epochAt = epoch?.at ?: copy.updatedAt
    if (!LearningStore.restoreUndoneCopy(ctx,
            copy.fields, copy.updatedAt, epochAt))
        return false
    store.undoneWipeEpochs =
        store.undoneWipeEpochs + epochId
    removePendingWipeEpoch(store, epochId)
    appendWipeEvent(store, WipeEvent(epochId,
        "This device", epoch?.categories
            ?: setOf("learned"),
        epoch?.level ?: 1, epochAt,
        System.currentTimeMillis(),
        EpochFreshness.FRESH,
        "undone — restored from the copy held by " +
            store.undoCopyHolder))
    try { publishWipeUndo(ctx, store, epochId) }
    catch (e: Exception) { }
    store.wipeStatus =
        "Wipe undone on this phone in Boo(k) " +
            "Launcher — your learned profile was " +
            "restored from the copy held by " +
            store.undoCopyHolder + "."
    store.lastStatus = store.wipeStatus
    store.lastAt = System.currentTimeMillis()
    SuggestionRefresh.tick++
    return true
}

/** v216 (§15 rules 4–5): the user confirmed a
 *  deferred epoch in Privacy & wipe — the status
 *  record is appended first, then the epoch applies
 *  (time-scoped; level 3's identity effects ride
 *  along, as confirmed). */
fun confirmPendingWipeEpoch(ctx: Context,
                            epochId: String) {
    val store = BookSyncStore(ctx)
    val pending = pendingWipeEpochList(store)
        .firstOrNull { it.epoch.id == epochId } ?: return
    removePendingWipeEpoch(store, epochId)
    appendWipeEvent(store, WipeEvent(pending.epoch.id,
        pending.originLabel, pending.epoch.categories,
        pending.epoch.level, pending.epoch.at,
        pending.landedAtMs, pending.freshness,
        "applied after your confirmation"))
    applyWipeEpochScoped(ctx, store, pending.epoch)
    store.appliedWipeEpochs =
        store.appliedWipeEpochs + epochId
    store.wipeStatus =
        "Wipe applied on this phone in Boo(k) " +
            "Launcher, as you confirmed."
    store.lastStatus = store.wipeStatus
    store.lastAt = System.currentTimeMillis()
}

/** v216 (§15 rule 4): the user declined a deferred
 *  epoch — it stays recorded (the guard still
 *  rejects pre-epoch records) but never applies
 *  here unless a NEW epoch supersedes it. */
fun declinePendingWipeEpoch(ctx: Context,
                            epochId: String) {
    val store = BookSyncStore(ctx)
    val pending = pendingWipeEpochList(store)
        .firstOrNull { it.epoch.id == epochId } ?: return
    removePendingWipeEpoch(store, epochId)
    store.declinedWipeEpochs =
        store.declinedWipeEpochs + epochId
    appendWipeEvent(store, WipeEvent(pending.epoch.id,
        pending.originLabel, pending.epoch.categories,
        pending.epoch.level, pending.epoch.at,
        pending.landedAtMs, pending.freshness,
        "declined by you — recorded only"))
    store.wipeStatus =
        "You declined that wipe here. Nothing was " +
            "deleted."
    store.lastStatus = store.wipeStatus
    store.lastAt = System.currentTimeMillis()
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
    // v191 (audit H13): chain append via the one
    // locked transaction.
    val updates = appendSyncUpdates(store, own, records)
    val log = SyncLog(updates)
    val text = encryptSyncPayload(
        serialiseSyncPayload(updates, log.haveVector()),
        listOf(SyncCategory.WIPE.id),
        own, sign = { keystoreSign(it) },
        deviceRecipients = peers.map { it.identity },
        recoveryKeyNormalised = null,
        createdAt = System.currentTimeMillis())
    // v222 (Step 5): the canonical measure — parcel
    // bytes against the parcel budget (was the
    // 400,000-char cap; R4).
    if (parcelBytes(text) > PARCEL_BUDGET_BYTES)
        return false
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
    // v216 (§15): our own epoch is applied here, at
    // creation — bookkeeping so an echo of it riding
    // back from a sibling is recorded only, and the
    // rule-6 status record carries it.
    store.appliedWipeEpochs =
        store.appliedWipeEpochs + epoch.id
    appendWipeEvent(store, WipeEvent(epoch.id,
        "This device", epoch.categories, epoch.level,
        epoch.at, at, EpochFreshness.FRESH,
        "applied — your wipe on this device"))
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
                "Intent Vault when it receives " +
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
 *  if the app is already unlocked (§15). v159:
 *  shared master-key step-up prompt
 *  (ProfileSecurity.kt, docs/MASTER_KEY_STEP_UP.md). */
fun promptWipeAuth(context: Context,
                   onSuccess: () -> Unit,
                   onError: (String) -> Unit) =
    promptStepUpAuth(context, "Wipe my data",
        "Confirm it is you before anything wipes",
        onSuccess, onError)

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

/** v216 (§15 + rule 10): the fleet wipe surface —
 *  epochs waiting for the user's decision (rules
 *  4–5), undo for applied wipes (rule 10), and the
 *  wipe history (rule 6). Rendered inside Privacy &
 *  wipe under the wipe picker. Nothing here is ever
 *  merely hidden: a wipe that cannot be undone says
 *  so, in words, with the reason. */
@Composable
fun WipeFleetSection(store: BookSyncStore) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var tick by remember { mutableStateOf(0) }
    val pending = remember(tick) {
        pendingWipeEpochList(store) }
    val applied = remember(tick) {
        store.appliedWipeEpochs }
    val events = remember(tick) { wipeEventLog(store) }
    val copy = remember(tick) {
        parseSyncRecords(store.undoCopyRecord)
            ?.firstOrNull() }
    var undoKey by remember { mutableStateOf("") }
    var undoError by remember {
        mutableStateOf<String?>(null) }

    @Composable
    fun head(text: String) {
        Spacer(Modifier.height(16.dp))
        Text(tr(text), color = theme.onSheet,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold)
    }
    @Composable
    fun body(text: String) {
        Text(text,
            color = theme.onSheet.copy(alpha = .68f),
            fontSize = 13.sp, lineHeight = 18.sp,
            modifier = Modifier.padding(top = 4.dp))
    }

    if (pending.isNotEmpty()) {
        head("Wipes waiting for your decision")
        for (p in pending) {
            body(p.originLabel + " — " +
                p.epoch.categories.sorted()
                    .joinToString(", ") + " · " +
                "Level " + p.epoch.level)
            body(if (p.freshness ==
                    EpochFreshness.STALE)
                tr("This wipe is older than your last contact with that app, so it did not apply on its own.")
                else
                    tr("This wipe needs your confirmation before it applies here."))
            Row(Modifier.padding(top = 6.dp)) {
                Button(onClick = {
                    if (p.epoch.level >= 3)
                        promptWipeAuth(context,
                            onSuccess = {
                                confirmPendingWipeEpoch(
                                    context, p.epoch.id)
                                tick++
                            },
                            onError = { })
                    else {
                        confirmPendingWipeEpoch(context,
                            p.epoch.id)
                        tick++
                    }
                }, shape = RoundedCornerShape(50)) {
                    Text(tr("Apply this wipe here")) }
                Spacer(Modifier.width(8.dp))
                OutlinedButton(onClick = {
                    declinePendingWipeEpoch(context,
                        p.epoch.id)
                    tick++
                }, shape = RoundedCornerShape(50)) {
                    Text(tr("Decline"),
                        color = theme.onSheet) }
            }
        }
    }

    // Undo (rule 10): offered for wipes that applied
    // here, in the open — with the warning, the
    // last-copy line, or the honest reason it cannot
    // be done.
    val undoable = applied.filter { epochId ->
        storedWipeEpochs(store).any {
            it.id == epochId &&
                ("learned" in it.categories ||
                    "everything" in it.categories) } }
    if (undoable.isNotEmpty()) {
        head("Undo a wipe")
        body(UNDO_WARNING)
        for (epochId in undoable) {
            val epoch = storedWipeEpochs(store)
                .firstOrNull { it.id == epochId }
                ?: continue
            val copyForEpoch = copy?.takeIf {
                it.updatedAt <= epoch.at }
            if (store.fleetRecoveryId.isBlank()) {
                body(UNDO_NO_VERIFIER)
            } else if (copyForEpoch == null) {
                body(UNDO_NO_COPY)
            } else {
                body(tr("Last copy") + ": " +
                    java.text.SimpleDateFormat(
                        "d MMM yyyy, HH:mm",
                        java.util.Locale.UK)
                        .format(java.util.Date(
                            copyForEpoch.updatedAt)) +
                    ", " + tr("held by") + " " +
                    store.undoCopyHolder)
                OutlinedTextField(undoKey,
                    { undoKey = it },
                    Modifier.fillMaxWidth()
                        .padding(top = 6.dp),
                    singleLine = true,
                    label = { Text(tr("Recovery key")) })
                undoError?.let {
                    Text(it, color = theme.onSheet,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(
                            top = 6.dp))
                }
                Button(onClick = {
                    if (undoKeyVerifies(undoKey,
                            store.fleetRecoveryId)) {
                        undoError = null
                        undoKey = ""
                        if (performUndo(context, epochId))
                            tick++
                        else undoError =
                            tr("That copy could not be restored.")
                    } else undoError =
                        tr("That recovery key is not right. Nothing was restored.")
                }, enabled = undoKey.isNotBlank(),
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.padding(top = 8.dp)) {
                    Text(tr("Undo this wipe")) }
            }
        }
    }

    if (events.isNotEmpty()) {
        head("Wipe history")
        for (e in events.takeLast(6).reversed())
            body(e.outcome + " — " +
                e.categories.sorted().joinToString(", ") +
                " · " + e.originLabel)
    }
}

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
    // v227 (S-BACKFIX — settings back-nav audit
    // 2026-12-28): the stage machine was invisible
    // to the Settings back ladder — at "auth" and
    // at level-3 "confirm", Android Back abandoned
    // the whole leaf and discarded the in-progress
    // flow. Now Back at those stages steps to
    // "pick", exactly like this flow's own Cancel
    // buttons (same landing, same field clearing:
    // pin/wipeText emptied, error cleared; the
    // level and ticked choices are KEPT). The
    // transition decision is the extracted pure
    // wipeBackStepsToPick / wipeStageAfterBack
    // (SettingsTree.kt), executed by V227Test.
    // Composed inside the page, so while enabled
    // it wins over the ladder's leaf handler.
    // ("confirm" at levels 1-2 is an AlertDialog
    // whose own dismiss already lands on "pick";
    // "done" is terminal — neither is intercepted.)
    BackHandler(enabled = wipeBackStepsToPick(stage)) {
        stage = wipeStageAfterBack(stage)
        pin = ""; wipeText = ""; error = null }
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

    // v216 (§15 + rule 10): deferred epochs, undo
    // and the wipe history live directly under the
    // status line, before the picker.
    if (stage == "pick") WipeFleetSection(store)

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
        containerColor = LocalDuoTheme.current.sheetSolid,
        titleContentColor = LocalDuoTheme.current.onSheet,
        textContentColor = LocalDuoTheme.current.onSheet,
        shape = RoundedCornerShape(28.dp),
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

// ---- v216: §15 freshness / consent / scoped ----------
// application + rule-10 undo (pure cores) --------------

/** v222 (Commission 2, Step 4): freshness and the
 *  landing decision are ADOPTED from EpochCore —
 *  the local epochFreshness / epochNeedsConsent
 *  functions and the local EpochFreshness enum are
 *  deleted. The landing in SyncLauncher's consume
 *  path calls the core's classifyEpochLanding
 *  (with the sender's pairedAt — the input the
 *  local 2-input form lacked: an epoch predating
 *  the pairing is STALE) and epochAction (with
 *  alreadyPending — a re-delivered deferred epoch
 *  can never flip to APPLY). EpochFreshness itself
 *  is the core's enum, via the SyncAliases
 *  typealias. */

/** §15 rule 2 applied to stored sync records: within
 *  the epoch's namespaces, only non-tombstone records
 *  stamped at or before the epoch are deleted; rows
 *  written after it — and tombstones, which carry the
 *  deletion itself — survive. Records in other
 *  namespaces are untouched. The survival test is
 *  the core's rowSurvivesEpoch — ADOPTION DELTA,
 *  named: a non-tombstone row stamped 0 (ambiguous)
 *  now SURVIVES (the core reads 0 as post-epoch);
 *  the local form deleted it. Tombstones always
 *  survive, as before (execution glue around the
 *  core rule). */
fun timeScopedRecords(records: List<SyncRecord>,
                      namespaces: Set<String>,
                      epochAtMs: Long): List<SyncRecord> =
    records.filter { r ->
        r.category !in namespaces || r.deleted ||
            rowSurvivesEpoch(r.updatedAt, epochAtMs) }

/** The §15 rule-6 status record: one line per epoch
 *  event, written BEFORE any deletion the event
 *  describes, and kept outside the wiped stores so it
 *  survives the wipe it describes. Fields are
 *  pipe-joined; labels never contain '|' (they are app
 *  display names / device ids, sanitised on write). */
data class WipeEvent(
    val epochId: String,
    val originLabel: String,
    val categories: Set<String>,
    val level: Int,
    val epochAtMs: Long,
    val landedAtMs: Long,
    val freshness: EpochFreshness,
    val outcome: String) {

    fun serialise(): String = listOf(
        epochId, originLabel,
        categories.sorted().joinToString(","),
        level.toString(), epochAtMs.toString(),
        landedAtMs.toString(), freshness.name, outcome)
        .joinToString("|")

    companion object {
        fun parse(line: String): WipeEvent? {
            val p = line.split("|")
            if (p.size != 8) return null
            val level = p[3].toIntOrNull() ?: return null
            val at = p[4].toLongOrNull() ?: return null
            val landed = p[5].toLongOrNull() ?: return null
            val fresh = try {
                EpochFreshness.valueOf(p[6])
            } catch (e: Exception) { return null }
            return WipeEvent(p[0], p[1],
                p[2].split(",").filter { it.isNotBlank() }
                    .toSet(),
                level, at, landed, fresh, p[7])
        }
    }
}

/** A received epoch waiting for the user's decision in
 *  Privacy & wipe (§15 rules 4–5). Persisted in the
 *  sync store in this exact line form. */
data class PendingWipeEpoch(
    val epoch: WipeEpoch,
    val originLabel: String,
    val landedAtMs: Long,
    val freshness: EpochFreshness) {

    fun serialise(): String = listOf(
        epoch.id, originLabel,
        epoch.categories.sorted().joinToString(","),
        epoch.level.toString(), epoch.at.toString(),
        landedAtMs.toString(), freshness.name)
        .joinToString("|")

    companion object {
        fun parse(line: String): PendingWipeEpoch? {
            val p = line.split("|")
            if (p.size != 7) return null
            val level = p[3].toIntOrNull() ?: return null
            val at = p[4].toLongOrNull() ?: return null
            val landed = p[5].toLongOrNull() ?: return null
            val fresh = try {
                EpochFreshness.valueOf(p[6])
            } catch (e: Exception) { return null }
            return PendingWipeEpoch(
                WipeEpoch(p[0],
                    p[2].split(",")
                        .filter { it.isNotBlank() }.toSet(),
                    at, level),
                p[1], landed, fresh)
        }
    }
}

// ---- v216: undo (sync-protocol §15 rule 10) ----------

/** The warning every undo offer carries (Barney's
 *  wording, sync-protocol §15 rule 10) is the
 *  core's UNDO_WARNING since v222 Step 4 — the
 *  Step-0 fixture proved the local and core strings
 *  byte-identical, so the import at the top of
 *  this file carries it now and the local copy is
 *  deleted. UNDO_NO_COPY and UNDO_NO_VERIFIER
 *  below STAY app-side, flagged per the plan: the
 *  core's UNDO_UNAVAILABLE_LINE covers a related
 *  state in different words, and swapping it in
 *  would silently change Barney's standing copy;
 *  UNDO_NO_VERIFIER has no core counterpart. */

/** The honest unavailable state: undo is never merely
 *  hidden — when no copy survives, the surface says
 *  so, in words. */
const val UNDO_NO_COPY =
    "No copy of the wiped data survives in any of " +
    "your Boo(k) apps, so this wipe can no longer " +
    "be undone."

/** Shown when the fleet's recovery key was never
 *  recorded here, so no undo can be authorised from
 *  this app at all. */
const val UNDO_NO_VERIFIER =
    "No recovery key is recorded for this fleet on " +
    "this device, so an undo cannot be authorised " +
    "here. Undo needs the fleet recovery key — a " +
    "PIN, fingerprint or device unlock is never " +
    "enough."

/** The signed fleet record announcing an undo:
 *  namespace shared.wipe, id "undo-<epochId>", fields
 *  {v=1, epoch, at} (rule 10) — the core's
 *  makeUndoRecord (v222 Step 4; the record carries
 *  only the epoch id and the stamp, so building it
 *  from a shell epoch is byte-identical to the
 *  local form — fixture (e) proves it). */
fun wipeUndoRecord(epochId: String, atMs: Long):
        SyncRecord = makeUndoRecord(
    CoreWipeEpoch(epochId, emptyList(), atMs, 1),
    atMs)

/** Parse + validate an undo record — the core's
 *  undoEpochIdFromRecord, strictness equivalent to
 *  the local form (fixture (e)). */
fun parseWipeUndo(record: SyncRecord): String? =
    undoEpochIdFromRecord(record)

/** Undo verification (rule 10): the typed key must
 *  normalise and hash to the fleet recovery id this
 *  app recorded from a verified fleet package —
 *  the core's masterKeyVerified over the locally
 *  derived key id. No verifier recorded -> no undo
 *  can be authorised. Nothing weaker (PIN,
 *  biometric, unlock) is ever consulted here. */
fun undoKeyVerifies(typedKey: String,
                    fleetRecoveryId: String?): Boolean =
    masterKeyVerified(
        normaliseRecoveryKey(typedKey)
            ?.let { recoveryKeyId(it) },
        fleetRecoveryId ?: "")
