package com.walhsys.foldduo

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.walhsys.bookcore.PlayState
import com.walhsys.bookcore.ReleaseStates
import com.walhsys.bookcore.ShelfAction
import com.walhsys.bookcore.SiblingRelease

/**
 * v223 (S2): the Launcher's cross-promo pass —
 * the sibling shelf (Settings › About & access ›
 * "More Boo(k) apps"), the setup-wizard cross-promo
 * step and the tutorial's "Works better together"
 * section, built to the Design Language spec
 * (cross-promo-setup-tutorial-spec-2026-12-27.md)
 * and consuming the SHARED ReleaseState config
 * (com.walhsys.bookcore.ReleaseStates, core 0.5.0+).
 *
 * NO local release table and NO local state/action
 * mapping live here: every row's state, action and
 * Play URL are derived by the core brick from the
 * one shared table, so a state/action mismatch is
 * impossible by construction. This file owns only
 * the deck COPY (spec §5, verbatim, English — the
 * spec's §8 scopes the Hungarian deck translation
 * as a separate later pass) and the surfaces.
 *
 * Spec law held by construction and by the row
 * builders below (§4): state-aware actions always
 * honest (Installed → Open; released + not
 * installed → Get it on Google Play, linking the
 * Play listing; not released → Coming soon,
 * disabled, no store link); forward entries
 * (Extension, walhsys) render ONLY in the shelf
 * and the tutorial's forward group, as plain
 * disabled text — never on setup cards, never
 * present tense, no dates, no links; Messenger
 * never appears in the sync story (§4.7 — the
 * explainer names it as separate by design, and
 * nothing here claims otherwise); no popups,
 * banners, badges or nagging anywhere.
 */

/** This app's own id in the shared table — the
 *  shelf omits the host, the spec's rule §3/§4. */
const val CROSS_PROMO_HOST_ID = "launcher"

// ---------- deck copy (spec §5, verbatim) ----------

const val CROSS_PROMO_INTRO_SETUP =
    "Boo(k) is a family of apps that work as one — " +
    "a launcher, a browser and a vault today, with " +
    "a keyboard, a wallet and a messenger on the " +
    "way. Each one is complete on its own. Together " +
    "they share one private on-device brain, so your " +
    "apps, searches and typing help each other " +
    "across the whole set."

const val CROSS_PROMO_EXPLAINER_TITLE =
    "One brain, shared by your Boo(k) apps"

const val CROSS_PROMO_EXPLAINER =
    "The Intent Engine is a small, private brain " +
    "that lives on your phone. Your Boo(k) apps " +
    "share what they learn with it — which apps " +
    "you reach for, what you search, the words you " +
    "type — and it hands that understanding back " +
    "to all of them: the Launcher knows what to " +
    "suggest, the Browser knows what you meant, " +
    "the Keyboard knows how you write.\n\n" +
    "It never leaves the phone. There is no " +
    "account, no server and nothing to sign into, " +
    "and it only ever travels between Boo(k) apps " +
    "on your own devices, encrypted. Messenger is " +
    "separate by design — it pairs with people, " +
    "not with the brain."

const val CROSS_PROMO_INTRO_TUTORIAL =
    "Boo(k) is a family. These are the other apps " +
    "in it — what each one does, and how the set " +
    "works better than any one app alone. Nothing " +
    "here is switched on for you: each app is its " +
    "own install, in its own time."

const val CROSS_PROMO_INTRO_SHELF =
    "The other apps in the Boo(k) family. Installed " +
    "ones open from here; the rest are on Google " +
    "Play, or on their way."

const val CROSS_PROMO_FOOTER =
    "Every Boo(k) app is complete on its own. " +
    "Nothing here is required, and nothing switches " +
    "on by itself — you add an app when you want " +
    "what it does."

/** Spec §5.5 deck copy per sibling id: the
 *  one-liner, and the advantage line (the line the
 *  spec designates for this host's surfaces; null
 *  where the spec gives none). Forward entries'
 *  second element is their forward-group line. */
fun crossPromoDeckCopy(id: String): Pair<String, String?> =
    when (id) {
        "browser" ->
            "The family browser — it fills your " +
            "logins from Intent Vault and searches " +
            "the way you mean it." to
            "Add the Browser and your Launcher " +
            "searches, suggestions and 'For now' " +
            "shelf get the web half of the picture " +
            "— the pages you actually visit."
        "vault" ->
            "Passwords, passkeys and two-step " +
            "codes in one encrypted vault — " +
            "revealed only after your step-up." to
            "Add the Vault and the Browser can " +
            "fill your logins — your existing " +
            "logins move across in one transfer."
        "keyboard" ->
            "Typing in English and Hungarian in " +
            "the same sentence — no switching, " +
            "with prediction that learns how you " +
            "write." to
            "When the Keyboard arrives, it will " +
            "learn from the same shared profile " +
            "as the Launcher and Browser — typing " +
            "help that already knows your words."
        "wallet" ->
            "Loyalty cards and tickets as codes " +
            "that work offline — and your card " +
            "details kept safe for reference." to
            "Your cards and tickets live here as " +
            "big, bright codes that work with no " +
            "signal at all."
        "messenger" ->
            "Messaging with no server and no " +
            "account — you pair with people " +
            "directly, and that's the whole " +
            "network." to
            "When Messenger arrives, your messages " +
            "will travel only between your own " +
            "Boo(k) apps and your contact's — " +
            "carried sealed, so an app holding a " +
            "message for you can't read it, until " +
            "Messenger is there to open it."
        "extension" ->
            "Planned: Boo(k) inside the browser " +
            "you already use — a companion to " +
            "bring Intent Vault and the Intent " +
            "Network to third-party browsers." to
            "The plan is for a third-party browser " +
            "to be able to load your Intent Vault " +
            "data, take on your settings from the " +
            "Boo(k) apps as far as possible, and " +
            "join the Intent Network as a peer."
        "walhsys" ->
            "A promise: the desktop system where " +
            "the Boo(k) ecosystem lives natively " +
            "— not apps sitting on top of a " +
            "system, but the system itself, built " +
            "around them." to
            "When walhsys arrives, the Boo(k) apps " +
            "and the Intent Engine will come " +
            "pre-installed and integrated at " +
            "system level."
        else -> "" to null
    }

// ---------- pure row logic (JVM-testable) ----------

/** One rendered sibling row: the shared-table
 *  entry, the core-resolved action for it
 *  (ReleaseStates.resolve — installed-aware), and
 *  this surface's deck copy. The Play URL stays
 *  derived on the entry itself (entry.playUrl). */
data class CrossPromoRow(
    val entry: SiblingRelease,
    val action: ShelfAction,
    val oneLiner: String,
    val advantage: String?,
)

private fun crossPromoRow(entry: SiblingRelease,
    installedPackages: Set<String>,
    suppressAdvantage: Boolean): CrossPromoRow {
    val installed = entry.packageName
        ?.let { it in installedPackages } ?: false
    val action = ReleaseStates.resolve(entry, installed)
    val (oneLiner, advantage) = crossPromoDeckCopy(entry.id)
    return CrossPromoRow(entry, action, oneLiner,
        if (suppressAdvantage) null else advantage)
}

private fun SiblingRelease.isForward(): Boolean =
    playState == PlayState.FORWARD_PLANNED ||
    playState == PlayState.FORWARD_PROMISE

/** The shelf/tutorial main group: every sibling
 *  except the host and the forward entries, in the
 *  spec's fixed sibling order (the shared table's
 *  own order). */
fun crossPromoShelfRows(
    installedPackages: Set<String>): List<CrossPromoRow> =
    ReleaseStates.ALL
        .filter { it.id != CROSS_PROMO_HOST_ID && !it.isForward() }
        .map { crossPromoRow(it, installedPackages,
            suppressAdvantage = false) }

/** The "Promised & planned" forward group — shelf
 *  and tutorial only, never the setup step. */
fun crossPromoForwardRows(
    installedPackages: Set<String>): List<CrossPromoRow> =
    ReleaseStates.ALL
        .filter { it.isForward() }
        .map { crossPromoRow(it, installedPackages,
            suppressAdvantage = false) }

/** The setup-step cards: no forward entries, and
 *  the not-yet-released siblings (Keyboard, Wallet,
 *  Messenger) show their one-liner ONLY — the spec
 *  bars their advantage lines from setup cards
 *  (§5.5), so the suppression is by state, not by
 *  a hand-kept id list. */
fun crossPromoSetupRows(
    installedPackages: Set<String>): List<CrossPromoRow> =
    ReleaseStates.ALL
        .filter { it.id != CROSS_PROMO_HOST_ID && !it.isForward() }
        .map { crossPromoRow(it, installedPackages,
            suppressAdvantage =
                it.playState != PlayState.ON_PLAY_CLOSED_ALPHA) }

/** The honest button label per derived action
 *  (spec §4.2/§4.3/§4.5). Forward states are plain
 *  text, never buttons — the label still names
 *  them here so every surface words them alike. */
fun crossPromoActionLabel(action: ShelfAction): String =
    when (action) {
        ShelfAction.OPEN -> "Open"
        ShelfAction.GET_ON_PLAY -> "Get it on Google Play"
        ShelfAction.COMING_SOON -> "Coming soon"
        ShelfAction.PLANNED -> "Planned"
        ShelfAction.IN_THE_WORKS -> "In the works"
    }

// ---------- Android glue ----------

/** Which of the family's packages are installed on
 *  this phone (the shelf's installed-awareness,
 *  spec §3). Authoritative via PackageManager —
 *  never the app list, which the user can hide
 *  apps from. */
fun installedSiblingPackages(context: Context): Set<String> =
    ReleaseStates.ALL.mapNotNull { it.packageName }
        .filter { pkg ->
            try {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(pkg, 0)
                true
            } catch (e: Exception) { false }
        }.toSet()

private fun openSibling(context: Context, row: CrossPromoRow) {
    val pkg = row.entry.packageName ?: return
    try {
        context.packageManager.getLaunchIntentForPackage(pkg)
            ?.let { context.startActivity(
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    } catch (e: Exception) { /* honest no-op */ }
}

private fun openSiblingPlayPage(context: Context, row: CrossPromoRow) {
    val url = row.entry.playUrl ?: return
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW,
            Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) { /* honest no-op */ }
}

// ---------- row + deck composables ----------

@Composable
private fun CrossPromoRowView(row: CrossPromoRow,
                              appEntry: AppEntry?) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    Row(verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
            .padding(vertical = 8.dp)) {
        if (appEntry != null) {
            AppIcon(appEntry, showLabel = false,
                onLongPress = {}, iconSize = 44f)
        } else {
            Box(Modifier.size(44.dp)
                .clip(currentIconShape())
                .background(theme.onSheet.copy(alpha = .14f)),
                contentAlignment = Alignment.Center) {
                Text(row.entry.displayName.take(1),
                    color = theme.onSheet, fontSize = 20.sp,
                    fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(row.entry.displayName, color = theme.onSheet,
                fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            Text(row.oneLiner, color = theme.onSheet.copy(alpha = .85f),
                fontSize = 13.sp)
            row.advantage?.let {
                Text(it, color = theme.onSheet.copy(alpha = .65f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp))
            }
        }
        Spacer(Modifier.width(8.dp))
        when (row.action) {
            ShelfAction.OPEN -> Button(onClick = {
                openSibling(context, row) }) {
                Text(tr("Open")) }
            ShelfAction.GET_ON_PLAY -> Button(onClick = {
                openSiblingPlayPage(context, row) }) {
                Text(tr(crossPromoActionLabel(row.action))) }
            ShelfAction.COMING_SOON -> Button(onClick = {},
                enabled = false) {
                Text(tr(crossPromoActionLabel(row.action))) }
            // v229 (drawing spec §12.2): every
            // state carries the pill action form —
            // non-actionable states as a disabled
            // pill, never a bare text row.
            ShelfAction.PLANNED, ShelfAction.IN_THE_WORKS ->
                Button(onClick = {}, enabled = false) {
                    Text(tr(crossPromoActionLabel(row.action))) }
        }
    }
}

@Composable
private fun CrossPromoDeck(installedPackages: Set<String>,
                             withForwardGroup: Boolean) {
    val theme = LocalDuoTheme.current
    val appsByPackage = remember {
        (AppCache.apps ?: emptyList()).associateBy { it.packageName } }
    val rows = remember(installedPackages) {
        crossPromoShelfRows(installedPackages) }
    rows.forEach { row ->
        CrossPromoRowView(row,
            row.entry.packageName?.let { appsByPackage[it] })
    }
    if (withForwardGroup) {
        val forward = remember(installedPackages) {
            crossPromoForwardRows(installedPackages) }
        if (forward.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(tr("Promised & planned"), color = theme.onSheet,
                fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            forward.forEach { row ->
                CrossPromoRowView(row,
                    row.entry.packageName?.let { appsByPackage[it] })
            }
        }
    }
}

// ---------- the three surfaces ----------

/** Settings › About & access › "More Boo(k) apps"
 *  (spec §3): intro, the deck, the forward group,
 *  the explainer behind its footer link, and the
 *  honest footer. */
@Composable
fun CrossPromoShelf() {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    val installed = remember { installedSiblingPackages(context) }
    var showExplainer by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Text(CROSS_PROMO_INTRO_SHELF,
            color = theme.onSheet.copy(alpha = .85f), fontSize = 13.sp)
        Spacer(Modifier.height(6.dp))
        CrossPromoDeck(installed, withForwardGroup = true)
        Spacer(Modifier.height(6.dp))
        TextButton(onClick = { showExplainer = !showExplainer }) {
            Text(CROSS_PROMO_EXPLAINER_TITLE) }
        if (showExplainer) {
            Text(CROSS_PROMO_EXPLAINER,
                color = theme.onSheet.copy(alpha = .85f),
                fontSize = 13.sp)
            Spacer(Modifier.height(6.dp))
        }
        Text(CROSS_PROMO_FOOTER,
            color = theme.onSheet.copy(alpha = .6f), fontSize = 12.sp)
    }
}

/** The setup wizard's cross-promo step content
 *  (spec §2a): intro, the released trio's cards,
 *  the explainer once under them, the
 *  not-yet-released cards (one-liner only), and
 *  the footer. No forward entries. The wizard's
 *  own chrome carries the "Not now" skip. */
@Composable
fun CrossPromoSetupStep() {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    val installed = remember { installedSiblingPackages(context) }
    val appsByPackage = remember {
        (AppCache.apps ?: emptyList()).associateBy { it.packageName } }
    val rows = remember(installed) { crossPromoSetupRows(installed) }
    val trio = rows.filter {
        it.entry.playState == PlayState.ON_PLAY_CLOSED_ALPHA }
    val coming = rows.filter {
        it.entry.playState != PlayState.ON_PLAY_CLOSED_ALPHA }
    Column(Modifier.fillMaxWidth()) {
        Text(CROSS_PROMO_INTRO_SETUP,
            color = theme.onSheet.copy(alpha = .9f), fontSize = 14.sp)
        Spacer(Modifier.height(8.dp))
        trio.forEach { row ->
            CrossPromoRowView(row,
                row.entry.packageName?.let { appsByPackage[it] })
        }
        Spacer(Modifier.height(8.dp))
        Text(CROSS_PROMO_EXPLAINER_TITLE, color = theme.onSheet,
            fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        Text(CROSS_PROMO_EXPLAINER,
            color = theme.onSheet.copy(alpha = .85f), fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        coming.forEach { row ->
            CrossPromoRowView(row,
                row.entry.packageName?.let { appsByPackage[it] })
        }
        Spacer(Modifier.height(8.dp))
        Text(CROSS_PROMO_FOOTER,
            color = theme.onSheet.copy(alpha = .6f), fontSize = 12.sp)
    }
}

/** The tutorial's "Works better together" section
 *  (spec §2b): intro, the full deck including the
 *  forward group, the explainer in full, and the
 *  footer. */
@Composable
fun CrossPromoTutorialSection() {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    val installed = remember { installedSiblingPackages(context) }
    Column(Modifier.fillMaxWidth()) {
        Text(CROSS_PROMO_INTRO_TUTORIAL,
            color = theme.onSheet.copy(alpha = .9f), fontSize = 14.sp)
        Spacer(Modifier.height(6.dp))
        CrossPromoDeck(installed, withForwardGroup = true)
        Spacer(Modifier.height(10.dp))
        Text(CROSS_PROMO_EXPLAINER_TITLE, color = theme.onSheet,
            fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Text(CROSS_PROMO_EXPLAINER,
            color = theme.onSheet.copy(alpha = .85f), fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
        Text(CROSS_PROMO_FOOTER,
            color = theme.onSheet.copy(alpha = .6f), fontSize = 12.sp)
    }
}
