package com.walhsys.foldduo

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.walhsys.bookcore.sync.FeedbackAction
import com.walhsys.bookcore.sync.FeedbackSubjectKind

/**
 * v232 (PlaceCard, S4): Settings › Live Capsule ›
 * Place cards — the feature's own surface (drawing
 * spec §9.6; the spec names the group "Pop-ups &
 * capsule behaviour" — in the shipped taxonomy that
 * group is Live Capsule, whose leaves are the
 * capsule's behaviour surfaces; the leaf joins it
 * there). Explainer, master switch, the honest
 * Location row with the two-step permission flow,
 * and the read-only Saved places list. Places are
 * saved and removed on the card in Intent Wallet;
 * this page authors nothing but feedback acts
 * ("Show again"). No machinery words appear on
 * this page — places language only.
 */
@Composable
fun PlaceCardsSettings() {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    val store = remember { BookSyncStore(context) }
    var tick by remember { mutableIntStateOf(0) }
    // Permission states are re-read on resume (the
    // background step completes in system Settings).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) tick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle
            .removeObserver(observer) }
    }
    val fine = remember(tick) {
        placeCardFineGranted(context) }
    val background = remember(tick) {
        placeCardBackgroundGranted(context) }
    var locStep by remember { mutableStateOf(0) }
    val fineLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()) {
        // The grant (or refusal) is a capability
        // change: reconcile + republish in the beat
        // it is observed.
        PlaceCardGeofence.reconcile(context)
        refreshPlaceCardUiState(context)
        tick++
    }
    val enabled = remember(tick) { store.placeCardEnabled }

    Text(tr("When you arrive at a place saved on one of your Wallet cards, that card appears in the capsule — ready at the till. Your location never leaves this phone and is never synced."),
        color = theme.onSheet, fontSize = 16.sp,
        lineHeight = 22.sp,
        modifier = Modifier.padding(vertical = 6.dp))
    SettingSwitch("Place cards",
        "Show place cards in the capsule", enabled) { on ->
        store.placeCardEnabled = on
        if (on) {
            PlaceCardGeofence.reconcile(context)
        } else {
            // Off unregisters everything and
            // publishes capable=false in the same
            // beat (PlaceCardGeofence.unregisterAll).
            PlaceCardGeofence.unregisterAll(context)
        }
        refreshPlaceCardUiState(context)
        tick++
    }
    if (enabled) {
        // The Location row: the step stated honestly,
        // a tap starts the next needed step —
        // explainer first, never a cold prompt.
        val locSubtitle = when {
            !fine -> "Needed so place cards can appear"
            !background ->
                "On — one more step lets cards appear while the app is closed"
            else -> "On"
        }
        Row(verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
                .clickable { locStep = 1 }
                .padding(vertical = 10.dp)) {
            Column(Modifier.weight(1f)) {
                Text(tr("Location"), color = theme.onSheet,
                    fontSize = 16.sp)
                Text(tr(locSubtitle),
                    color = theme.onSheet.copy(alpha = .65f),
                    fontSize = 14.sp)
            }
            DuoGlyph("chevron",
                theme.onSheet.copy(alpha = .45f), 20.dp)
        }
        if (locStep == 1 && !fine) {
            Text(tr("Boo(k) checks your location on this phone only, against the places saved on your Wallet cards. Your location is never stored, never synced and never leaves this phone."),
                color = theme.onSheet.copy(alpha = .72f),
                fontSize = 13.sp, lineHeight = 18.sp,
                modifier = Modifier.padding(vertical = 6.dp))
            Button(onClick = {
                locStep = 0
                fineLauncher.launch(
                    Manifest.permission.ACCESS_FINE_LOCATION)
            }, shape = RoundedCornerShape(50)) {
                Text(tr("Allow location")) }
        }
        if (locStep == 1 && fine && !background) {
            Text(tr("One more step: Boo(k) collects location data to enable place cards to appear even when the app is closed or not in use. Your location is checked on this phone only — it is never stored, never synced and never leaves this phone. Android asks for this in Settings — choose \"Allow all the time\" for Boo(k)."),
                color = theme.onSheet.copy(alpha = .72f),
                fontSize = 13.sp, lineHeight = 18.sp,
                modifier = Modifier.padding(vertical = 6.dp))
            Button(onClick = {
                locStep = 0
                val i = Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:" +
                        context.packageName))
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                try { context.startActivity(i) }
                catch (e: Exception) { }
            }, shape = RoundedCornerShape(50)) {
                Text(tr("Open settings")) }
        }
        // The honesty line: the backend actually
        // registered is named, in places language.
        Text(tr(placeCardBackendHonesty(
                PlaceCardGeofence.activeBackend)),
            color = theme.onSheet.copy(alpha = .72f),
            fontSize = 13.sp, lineHeight = 18.sp,
            modifier = Modifier.padding(vertical = 6.dp))
        // v236: a surface that can say "not live".
        // Until this build, a completely dead
        // registration presented as a fully green
        // page — the list said "Showing" and the
        // Location row said "On" while no alert
        // was registered at all (the v233 trace).
        // When places are saved and registration
        // is not live (the persisted registered
        // set does not cover the saved places),
        // the page says so in plain words.
        val regLive = remember(tick) {
            val desiredIds = if (fine)
                geofenceRegistrations(
                    launcherPlaceCardState(store))
                    .map { it.recordId }.toSet()
            else emptySet()
            placeCardRegistrationLive(desiredIds,
                placeCardRegisteredIds(
                    store.placeCardRegistered))
        }
        val hasPlaces = remember(tick) {
            launcherPlaceCardState(store).isNotEmpty() }
        if (hasPlaces && !regLive) {
            Text(tr("Arrival alerts aren't on yet, so a card may not appear when you arrive. Your places are saved — Boo(k) keeps trying each time the app opens."),
                color = theme.onSheet.copy(alpha = .72f),
                fontSize = 13.sp, lineHeight = 18.sp,
                modifier = Modifier.padding(vertical = 6.dp))
        }
    }
    Spacer(Modifier.height(14.dp))
    Text(tr("Saved places"), color = theme.onSheet,
        fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
    val bindings = remember(tick) {
        launcherPlaceCardState(store) }
    if (bindings.isEmpty()) {
        Column(Modifier.fillMaxWidth()
                .padding(vertical = 16.dp),
            horizontalAlignment =
                Alignment.CenterHorizontally) {
            DuoGlyph("island",
                theme.onSheet.copy(alpha = .45f), 28.dp)
            Spacer(Modifier.height(8.dp))
            Text(tr("No places yet — places are saved on cards in Intent Wallet."),
                color = theme.onSheet.copy(alpha = .72f),
                fontSize = 14.sp, lineHeight = 19.sp)
        }
    } else {
        val feedback = remember(tick) {
            fleetFeedbackStateCached(store) }
        val now = System.currentTimeMillis()
        for (b in bindings) {
            val state = placeCardRowState(feedback, b, now)
            val stateText = when (state) {
                PlaceCardRowState.SHOWING -> "Showing"
                PlaceCardRowState.HIDDEN_FOR_NOW ->
                    "Hidden for now"
                PlaceCardRowState.HIDDEN_BY_YOU ->
                    "Hidden by you"
            }
            Row(verticalAlignment =
                    Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
                    .padding(vertical = 8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(b.label, color = theme.onSheet,
                        fontSize = 16.sp)
                    Text((if (b.cardDisplayName != null)
                            b.cardDisplayName!!
                        else tr(PLACECARD_SETTINGS_CARD_LINE)) +
                            " · " + tr(stateText),
                        color = theme.onSheet
                            .copy(alpha = .65f),
                        fontSize = 14.sp)
                }
                if (state != PlaceCardRowState.SHOWING)
                    OutlinedButton(onClick = {
                        authorFeedback(context,
                            FeedbackSubjectKind.PLACE_CARD,
                            b.recordId(),
                            FeedbackAction.ALLOW_AGAIN)
                        refreshPlaceCardUiState(context)
                        tick++
                    }, shape = RoundedCornerShape(50)) {
                        Text(tr("Show again"),
                            color = theme.onSheet) }
            }
        }
    }
}
