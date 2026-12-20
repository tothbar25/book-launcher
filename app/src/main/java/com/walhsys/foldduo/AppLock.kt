package com.walhsys.foldduo

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * v58 (Barney): per-app lock. Opening a locked app from
 * Boo(k) (home, dock, folders, Library, search, capsule,
 * shortcuts) asks for the Boo(k) PIN / biometric first —
 * the same PIN as the hidden-apps vault. Honest limit:
 * this locks opening VIA Boo(k) only; Android gives a
 * launcher no way to block opening from system settings
 * or another launcher.
 */
object AppLockGate {
    var pendingApp by mutableStateOf<AppEntry?>(null)
    var lockedVersion by androidx.compose.runtime
        .mutableIntStateOf(0)
    var pendingCapsule by mutableStateOf<IslandEvent?>(null)
    var pendingShortcut by mutableStateOf<
        android.content.pm.ShortcutInfo?>(null)
    /** App waiting for first-time PIN setup before locking. */
    var setupForApp by mutableStateOf<AppEntry?>(null)
    private val unlockedUntil = mutableMapOf<String, Long>()
    private var bypassKey: String? = null
    private var receiverRegistered = false

    fun init(context: Context) {
        if (receiverRegistered) return
        receiverRegistered = true
        try {
            context.applicationContext.registerReceiver(
                object : BroadcastReceiver() {
                    override fun onReceive(c: Context?,
                                           i: Intent?) {
                        // Relock on screen off.
                        unlockedUntil.clear()
                    }
                }, IntentFilter(Intent.ACTION_SCREEN_OFF))
        } catch (e: Exception) { }
    }

    private fun sp(context: Context) =
        context.getSharedPreferences("foldduo",
            Context.MODE_PRIVATE)

    fun lockedKeys(context: Context): Set<String> =
        sp(context).getStringSet("lockedAppsV58", emptySet())
            ?: emptySet()

    fun isLocked(context: Context, app: AppEntry): Boolean =
        app.packageName != "folder" &&
            appKey(app) in lockedKeys(context)

    fun isLockedPackage(context: Context, pkg: String): Boolean =
        lockedKeys(context).any { it.startsWith("$pkg/") }

    /** True when this launch must ask first. */
    fun shouldBlock(context: Context, app: AppEntry): Boolean {
        init(context)
        if (!isLocked(context, app)) return false
        if (bypassKey == appKey(app)) {
            bypassKey = null; return false
        }
        val grace = sp(context)
            .getString("appLockGraceV58", "screenoff")
        if (grace == "every") return true
        val until = unlockedUntil[appKey(app)] ?: 0L
        return System.currentTimeMillis() >= until
    }

    fun noteUnlocked(context: Context, key: String) {
        val grace = sp(context)
            .getString("appLockGraceV58", "screenoff")
        when (grace) {
            "minute" -> unlockedUntil[key] =
                System.currentTimeMillis() + 60_000L
            "every" -> bypassKey = key
            else -> unlockedUntil[key] = Long.MAX_VALUE
        }
    }

    fun relockAll() { unlockedUntil.clear() }
    fun isUnlockedFor(key: String): Boolean =
        System.currentTimeMillis() < (unlockedUntil[key] ?: 0L)
}

/** Unlock / PIN-setup dialog, composed at every activity
 *  root so a locked launch from anywhere is gated. */
@Composable
fun AppLockOverlay(prefs: Prefs) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    val app = AppLockGate.pendingApp
    val capsule = AppLockGate.pendingCapsule
    val shortcut = AppLockGate.pendingShortcut
    val setupApp = AppLockGate.setupForApp
    if (app == null && capsule == null && shortcut == null &&
        setupApp == null) return
    var pin by remember(app, capsule, setupApp) {
        mutableStateOf("") }
    var confirm by remember(setupApp) { mutableStateOf("") }
    var error by remember(app, capsule, setupApp) {
        mutableStateOf<String?>(null) }
    val label = app?.label ?: capsule?.appLabel
        ?: shortcut?.shortLabel?.toString() ?: setupApp?.label
        ?: ""
    fun dismiss() {
        AppLockGate.pendingApp = null
        AppLockGate.pendingCapsule = null
        AppLockGate.pendingShortcut = null
        AppLockGate.setupForApp = null
    }
    fun unlocked() {
        when {
            app != null -> {
                AppLockGate.noteUnlocked(context, appKey(app))
                dismiss(); launchApp(context, app)
            }
            capsule != null -> {
                val key = AppLockGate.lockedKeys(context)
                    .firstOrNull {
                        it.startsWith(capsule.pkg + "/") }
                if (key != null)
                    AppLockGate.noteUnlocked(context, key)
                val ev = capsule; dismiss()
                if (!ev.ongoing) IslandState.dismiss(ev)
                openIslandEvent(context, ev)
            }
            shortcut != null -> {
                val key = AppLockGate.lockedKeys(context)
                    .firstOrNull { it.startsWith(
                        shortcut.`package` + "/") }
                if (key != null)
                    AppLockGate.noteUnlocked(context, key)
                val sc = shortcut; dismiss()
                try {
                    context.getSystemService(
                        android.content.pm.LauncherApps::class.java)
                        ?.startShortcut(sc, null, null)
                } catch (e: Exception) { }
            }
            else -> dismiss()
        }
    }
    val canBiometric = remember { biometricAvailable(context) }
    LaunchedEffect(app, capsule, shortcut) {
        if ((app != null || capsule != null ||
                shortcut != null) && prefs.hiddenBiometric &&
            canBiometric && prefs.hasHiddenPin) {
            promptBiometricUnlock(context,
                onSuccess = { unlocked() },
                onError = { })
        }
    }
    AlertDialog(onDismissRequest = { dismiss() },
        containerColor = theme.sheetSolid,
        titleContentColor = theme.onSheet,
        textContentColor = theme.onSheet,
        shape = RoundedCornerShape(28.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DuoGlyph("lock", theme.onSheet, 22.dp)
                Spacer(Modifier.size(10.dp))
                Text(if (setupApp != null) tr("Set a PIN")
                    else label, fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            Column {
                if (setupApp != null) {
                    Text(tr("One PIN for Boo(k) locks — it also ") +
                        tr("protects hidden apps. Locks apply when opening apps from Boo(k)."),
                        fontSize = 13.sp,
                        color = theme.onSheet.copy(alpha = .75f))
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(value = pin,
                        onValueChange = {
                            pin = it.filter { c -> c.isDigit() }
                                .take(6) },
                        label = { Text(tr("New PIN (4–6 digits)")) },
                        singleLine = true,
                        visualTransformation =
                            PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType =
                                KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = confirm,
                        onValueChange = {
                            confirm = it.filter { c ->
                                c.isDigit() }.take(6) },
                        label = { Text(tr("Confirm PIN")) },
                        singleLine = true,
                        visualTransformation =
                            PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType =
                                KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth())
                } else {
                    OutlinedTextField(value = pin,
                        onValueChange = {
                            pin = it.filter { c -> c.isDigit() }
                                .take(6) },
                        label = { Text(tr("PIN")) },
                        singleLine = true,
                        visualTransformation =
                            PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType =
                                KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth())
                    if (prefs.hiddenBiometric && canBiometric)
                        TextButton(onClick = {
                            promptBiometricUnlock(context,
                                onSuccess = { unlocked() },
                                onError = { error = it }) }) {
                            Text(tr("Use fingerprint / face"),
                                color = theme.link) }
                }
                error?.let {
                    Text(tr(it), color = Color(0xFFFF9D97),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 8.dp))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (setupApp != null) {
                    when {
                        pin.length < 4 ->
                            error = "PIN needs at least 4 digits."
                        pin != confirm ->
                            error = "PINs do not match."
                        else -> {
                            prefs.setHiddenPin(pin)
                            prefs.setAppLocked(setupApp, true)
                            dismiss()
                        }
                    }
                } else {
                    val wait = prefs.hiddenPinLockoutSeconds()
                    when {
                        wait > 0 -> error =
                            tr("Too many tries — wait") + " ${wait}s."
                        prefs.verifyHiddenPin(pin) -> unlocked()
                        else -> {
                            pin = ""
                            val w = prefs.hiddenPinLockoutSeconds()
                            error = if (w > 0)
                                tr("Too many tries — wait") + " ${w}s."
                                else "Wrong PIN."
                        }
                    }
                }
            }, shape = RoundedCornerShape(50)) {
                Text(if (setupApp != null) tr("Set PIN & lock")
                    else tr("Unlock")) }
        },
        dismissButton = {
            TextButton(onClick = { dismiss() }) {
                Text(tr("Cancel"), color = theme.onSheet) }
        })
}

/** Small padlock badge, bottom-end of the icon (dot owns
 *  top-end, minus badge top-start — no clash). */
@Composable
fun androidx.compose.foundation.layout.BoxScope.LockBadge(
        iconSize: Float) {
    val theme = LocalDuoTheme.current
    val d = (iconSize * 0.34f).coerceIn(16f, 22f)
    Box(Modifier.align(Alignment.BottomEnd)
        .size(d.dp).clip(CircleShape)
        .background(theme.sheetSolid),
        contentAlignment = Alignment.Center) {
        DuoGlyph("lock", theme.onSheet, (d * 0.72f).dp)
    }
}

/** Settings > Privacy & learning > Locked apps. */
@Composable
fun LockedAppsSettings(prefs: Prefs) {
    val theme = LocalDuoTheme.current
    val context = LocalContext.current
    var apps by remember {
        mutableStateOf<List<AppEntry>>(AppCache.apps ?: emptyList()) }
    var pickerOpen by remember { mutableStateOf(false) }
    LaunchedEffect(AppCache.generation) {
        apps = kotlinx.coroutines.withContext(
            kotlinx.coroutines.Dispatchers.IO) {
            refreshAppsIfStale(context) }
    }
    val locked = apps.filter { prefs.isAppLocked(it) }
        .sortedBy { it.label.lowercase() }
    Column(Modifier.fillMaxWidth()) {
        // Visual sample: icon + padlock badge.
        Row(verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(vertical = 6.dp)) {
            Box(Modifier.size(52.dp).clip(currentIconShape())
                .background(theme.iconBg),
                contentAlignment = Alignment.Center) {
                Text("B", color = theme.onSheet, fontSize = 22.sp,
                    fontWeight = FontWeight.Bold)
                LockBadge(52f)
            }
            Spacer(Modifier.size(14.dp))
            Text(tr("Locked apps ask for your PIN or fingerprint when opened from Boo(k)."),
                color = theme.onSheet.copy(alpha = .8f),
                fontSize = 13.sp)
        }
        if (locked.isEmpty())
            Text(tr("No apps locked yet."),
                color = theme.onSheet.copy(alpha = .68f),
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 8.dp))
        locked.forEach { app ->
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
                    .padding(vertical = 6.dp)) {
                val icon = displayIconOf(app)
                if (icon != null)
                    androidx.compose.foundation.Image(icon,
                        app.label, Modifier.size(40.dp)
                            .clip(currentIconShape()))
                else Box(Modifier.size(40.dp)
                    .clip(currentIconShape())
                    .background(theme.iconBg),
                    contentAlignment = Alignment.Center) {
                    Text(app.label.take(1),
                        color = theme.onSheet,
                        fontWeight = FontWeight.Bold) }
                Spacer(Modifier.size(12.dp))
                Text(app.label, color = theme.onSheet,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    prefs.setAppLocked(app, false) }) {
                    Text(tr("Unlock"), color = theme.link) }
            }
        }
        Button(onClick = { pickerOpen = true },
            shape = RoundedCornerShape(50),
            modifier = Modifier.padding(vertical = 8.dp)) {
            Text(tr("Lock an app")) }
        SegmentedChoice("Stay unlocked",
            listOf("screenoff" to "Until screen off",
                "minute" to "1 minute",
                "every" to "Ask every time"),
            prefs.appLockGrace) { prefs.updateAppLockGrace(it) }
        SettingSwitch("Fingerprint / face unlock",
            "Same PIN as hidden apps.",
            prefs.hiddenBiometric) {
            prefs.updateHiddenBiometric(it) }
        Text(tr("Locks apply when opening from Boo(k) — ") +
            tr("Android can't block opening from system settings or another launcher."),
            color = theme.onSheet.copy(alpha = .65f),
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 6.dp))
    }
    if (pickerOpen) AppPickerDialog(
        title = "Lock an app",
        subtitle = "Tap to lock or unlock",
        apps = apps.filter { it.packageName != "folder" },
        selectedKeys = prefs.lockedApps.toList(),
        maxSelected = null,
        onToggle = { app ->
            if (prefs.isAppLocked(app))
                prefs.setAppLocked(app, false)
            else if (prefs.hasHiddenPin)
                prefs.setAppLocked(app, true)
            else {
                pickerOpen = false
                AppLockGate.setupForApp = app
            }
        },
        onDismiss = { pickerOpen = false })
}
