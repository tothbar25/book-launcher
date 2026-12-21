package com.walhsys.foldduo

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.BatteryManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * v11 clock-area extras: weather + "at a glance" info.
 *
 * Honest note: Google At a Glance data is not a public API — no third-party
 * launcher can read it. This is the equivalent built from public sources:
 * weather from Open-Meteo (free, no API key) using coarse location, next
 * calendar event via CalendarContract (with permission), battery and next
 * alarm from the system. Each line is independently toggleable.
 */

private fun hasPermission(context: Context, permission: String): Boolean =
    context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

private fun weatherCondition(code: Int): Pair<String, String> = when (code) {
    0 -> "sun" to "Clear"
    1, 2 -> "partly" to "Partly cloudy"
    3 -> "cloud" to "Overcast"
    45, 48 -> "fog" to "Fog"
    51, 53, 55, 56, 57 -> "drizzle" to "Drizzle"
    61, 63, 65, 66, 67, 80, 81, 82 -> "rain" to "Rain"
    71, 73, 75, 77, 85, 86 -> "snow" to "Snow"
    95, 96, 99 -> "storm" to "Thunderstorm"
    else -> "cloud" to "Weather"
}

// v60: cache RAW temp+label key; format (and translate)
// at render, so a language switch never shows the old
// language's baked text for 30 minutes (Barney video).
data class WeatherInfo(val glyph: String, val tempC: Long,
                       val labelKey: String) {
    val text: String get() = "$tempC°C · ${tr(labelKey)}"
}
private object WeatherCache {
    var info: WeatherInfo? = null
    var fetchedAt: Long = 0L
    var failedAt: Long = 0L
    // v61 battery: one fetch at a time — several
    // ClockExtras (book pages) could fetch concurrently.
    @Volatile var fetching: Boolean = false
    // v23: last known coarse location.
    var latitude: Double? = null
    var longitude: Double? = null
}

private suspend fun fetchWeather(context: Context): WeatherInfo? {
    if (WeatherCache.info != null &&
        System.currentTimeMillis() - WeatherCache.fetchedAt < 30 * 60_000)
        return WeatherCache.info
    if (WeatherCache.fetching) return WeatherCache.info
    // v124: failure backoff (was retry on every compose).
    if (System.currentTimeMillis() - WeatherCache.failedAt < 5 * 60_000)
        return WeatherCache.info
    WeatherCache.fetching = true
    try {
    return withContext(Dispatchers.IO) {
        try {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
            // v61 battery: coarse last-known only, never
            // GPS (permission is coarse; no continuous
            // location, no GPS wakeups).
            val location = listOf(LocationManager.NETWORK_PROVIDER,
                LocationManager.PASSIVE_PROVIDER)
                .firstNotNullOfOrNull { provider ->
                    try { lm.getLastKnownLocation(provider) } catch (e: Exception) { null }
                } ?: return@withContext null
            WeatherCache.latitude = location.latitude
            WeatherCache.longitude = location.longitude
            val url = "https://api.open-meteo.com/v1/forecast" +
                "?latitude=${location.latitude}&longitude=${location.longitude}" +
                "&current=temperature_2m,weather_code"
            val conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 10_000; conn.readTimeout = 10_000
            conn.setRequestProperty("User-Agent", "BooKLauncher/0.12 (Android)")
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val current = JSONObject(body).getJSONObject("current")
            val temp = current.getDouble("temperature_2m")
            val (glyph, label) = weatherCondition(current.getInt("weather_code"))
            val info = WeatherInfo(glyph, Math.round(temp), label)
            WeatherCache.info = info; WeatherCache.fetchedAt = System.currentTimeMillis()
            info
        } catch (e: Exception) {
            WeatherCache.failedAt = System.currentTimeMillis()
            null }
    }
    } finally { WeatherCache.fetching = false }
}

/** v43: weather tap redone from scratch — see
 *  WeatherLink.kt. The link is built directly from the
 *  coarse coordinates (Met Office geohash in the UK,
 *  AccuWeather coordinate search elsewhere); no town/id
 *  resolution chain to silently fail onto a home page. */
private suspend fun openWeatherApp(context: Context) =
    openWeatherLink(context, WeatherCache.latitude,
        WeatherCache.longitude)

/** v23: tapping the calendar line opens the calendar app
 *  (weather line already opened the weather app). */
fun openCalendarApp(context: Context) {
    val candidates = mutableListOf<Intent>()
    candidates += Intent(Intent.ACTION_MAIN)
        .addCategory("android.intent.category.APP_CALENDAR")
    for (pkg in listOf("com.samsung.android.calendar",
            "com.google.android.calendar")) {
        context.packageManager.getLaunchIntentForPackage(pkg)
            ?.let { candidates += it }
    }
    candidates += Intent(Intent.ACTION_VIEW,
        Uri.parse("content://com.android.calendar/time"))
    for (i in candidates) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { context.startActivity(i); return } catch (e: Exception) { }
    }
}

/** v45 (Barney): tapping the clock opens the clock
 *  app. Prefer the device clock app itself (Samsung /
 *  Google / AOSP), then the standard show-alarms
 *  intent as fallback. */
fun openClockApp(context: Context) {
    val candidates = mutableListOf<Intent>()
    for (pkg in listOf("com.sec.android.app.clockpackage",
            "com.google.android.deskclock",
            "com.android.deskclock",
            "com.samsung.android.app.clock")) {
        context.packageManager.getLaunchIntentForPackage(pkg)
            ?.let { candidates += it }
    }
    candidates += Intent(AlarmClock.ACTION_SHOW_ALARMS)
    for (i in candidates) {
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { context.startActivity(i); return }
        catch (e: Exception) { }
    }
}

/** v45: closest-alarm line. Pure for tests. */
fun alarmText(triggerMs: Long): String {
    val fmt = SimpleDateFormat("EEE d MMM HH:mm",
        I18nState.locale())
    return tr("Alarm") + " " + fmt.format(Date(triggerMs))
}

/** v42 (Barney): clock event line shows the calendar
 *  DATE, not just the weekday ("Christmas Eve · Thu
 *  24 Dec 00:00"). Pure for tests. */
fun glanceEventText(title: String, beginMs: Long): String {
    val fmt = SimpleDateFormat("EEE d MMM HH:mm",
        I18nState.locale())
    return "$title · ${fmt.format(Date(beginMs))}"
}

// v61 battery: calendar Instances query cached 5 min
// (was every minute per ClockExtras instance). Raw
// title+begin cached, formatted at render so language
// switches apply; event title is user data, unchanged.
private object CalendarCache {
    var title: String? = null
    var beginMs: Long = 0L
    var fetchedAt: Long = 0L
}
private fun nextCalendarEvent(context: Context): String? {
    if (!hasPermission(context, Manifest.permission.READ_CALENDAR)) return null
    val nowMs = System.currentTimeMillis()
    if (nowMs - CalendarCache.fetchedAt < 5 * 60_000 &&
        (CalendarCache.title == null ||
            CalendarCache.beginMs > nowMs))
        return CalendarCache.title?.let {
            glanceEventText(it, CalendarCache.beginMs) }
    val result = try {
        val now = System.currentTimeMillis()
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(now.toString())
            .appendPath((now + 7L * 24 * 3600_000).toString()).build()
        context.contentResolver.query(uri,
            arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN),
            null, null, "${CalendarContract.Instances.BEGIN} ASC")?.use { cursor ->
            if (cursor.moveToFirst()) {
                val title = cursor.getString(0) ?: "Event"
                val begin = cursor.getLong(1)
                CalendarCache.title = title
                CalendarCache.beginMs = begin
                glanceEventText(title, begin)
            } else { CalendarCache.title = null; null }
        }
    } catch (e: Exception) { null }
    CalendarCache.fetchedAt = nowMs
    return result
}

data class GlanceItem(val glyph: String, val text: String, val level: Int = 100)
private fun batteryItem(context: Context): List<GlanceItem> {
    val parts = mutableListOf<GlanceItem>()
    try {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        // v23 (Barney): battery only when it matters — low (<=20%)
        // or full (100%). Mid-range is just noise under the clock.
        if (level in 0..20 || level == 100)
            parts += GlanceItem("battery", "$level%", level)
    } catch (e: Exception) { }
    return parts
}

/** v45 (Barney): display the closest alarm if set.
 *  nextAlarmClock IS the system's closest alarm clock;
 *  v13 phantom guard kept (genuine clock apps only). */
private fun nextAlarmItem(context: Context): GlanceItem? {
    try {
        // v13 alarm fix: nextAlarmClock is NOT necessarily a user alarm —
        // calendar/reminder apps register "alarm clocks" for event
        // reminders too, which is how a phantom "Mon 08:00" appeared with
        // no alarm set. Only show it when the show-intent's creator is a
        // genuine clock app, it is in the future, and within a week.
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.nextAlarmClock?.let { alarm ->
            val creator = try {
                alarm.showIntent?.intentSender?.creatorPackage ?: ""
            } catch (e: Exception) { "" }
            val clockApps = setOf(
                "com.sec.android.app.clockpackage",      // Samsung Clock
                "com.google.android.deskclock",          // Google Clock
                "com.android.deskclock",                 // AOSP Clock
                "com.samsung.android.app.clock",
                "com.oneplus.deskclock", "com.coloros.alarmclock",
                "com.miui.clock", "com.huawei.deskclock")
            val now = System.currentTimeMillis()
            // v103 (Barney: Samsung alarm Mon 05:50 set,
            // glance still showed only Christmas Eve):
            // creator check was too strict — Samsung's
            // show-intent creator can be empty or a
            // clock package variant. Accept empty or
            // any clock/alarm creator; still reject a
            // known non-clock creator (calendar
            // reminder phantom, v13).
            val genuine = creator.isEmpty() ||
                creator in clockApps ||
                creator.contains("clock") ||
                creator.contains("alarm")
            // v45: no within-a-week cap — the closest
            // alarm may be a one-off further out.
            if (genuine && alarm.triggerTime > now) {
                return GlanceItem("alarm", alarmText(alarm.triggerTime))
            }
        }
    } catch (e: Exception) { }
    return null
}

/** Weather + at-a-glance lines under the home clock, per toggles.
 *  v12: styled vector glyphs (DuoGlyph) instead of emoji, matching the
 *  launcher design language and tinted from the colour scheme. */
@Composable
fun ClockExtras(prefs: Prefs, scale: Float = 1f) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    val scope = rememberCoroutineScope()
    var permissionTick by remember { mutableStateOf(0) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()) { permissionTick++ }

    if (prefs.showWeather) {
        val granted = remember(permissionTick) { hasPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) }
        var weather by remember(permissionTick, I18nState.lang) { mutableStateOf(WeatherCache.info) }
        LaunchedEffect(granted, permissionTick) {
            if (granted) weather = fetchWeather(context) ?: weather
        }
        Row(verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = (2 * scale).dp)
                .clickable {
                    if (!granted) permissionLauncher.launch(
                        arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION))
                    else scope.launch { openWeatherApp(context) }
                }.padding(vertical = (3 * scale).dp)
                .a11yMergedButton(when {
                    !granted ->
                        tr("Weather — tap to allow location")
                    weather != null -> weather!!.text
                    else -> tr("Weather loading…") }) {
                    if (!granted) permissionLauncher.launch(
                        arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION))
                    else scope.launch { openWeatherApp(context) }
                }) {
            DuoGlyph(weather?.glyph ?: "partly", theme.homeText, (21 * scale).dp)
            Spacer(Modifier.width((8 * scale).dp))
            Text(
                when {
                    !granted -> tr("Weather — tap to allow location")
                    weather != null -> weather!!.text
                    else -> tr("Weather loading…")
                },
                color = theme.homeText, fontSize = (16 * scale).sp,
                lineHeight = (21 * scale).sp, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                fontWeight = FontWeight.Medium)
        }
    }
    // v45: closest alarm, refreshed every minute (it
    // was remembered once and went stale), shown
    // whenever one is set, glance toggle or not.
    var alarmTick by remember { mutableStateOf(0) }
    // v61 battery: minute-aligned (was arbitrary-phase
    // 60s loop per ClockExtras instance).
    LaunchedEffect(Unit) { while (true) {
        val now = System.currentTimeMillis()
        kotlinx.coroutines.delay(60_000L - now % 60_000L + 50L)
        alarmTick++ } }
    // v103: event-driven refresh — next-alarm-changed
    // broadcast + home resume, no polling. Setting an
    // alarm in Samsung Clock updates the glance at
    // once instead of waiting for a minute tick that
    // may be suspended off-page.
    DisposableEffect(context) {
        val receiver = object :
            android.content.BroadcastReceiver() {
            override fun onReceive(c: Context?,
                i: Intent?) { alarmTick++ } }
        try {
            context.registerReceiver(receiver,
                android.content.IntentFilter(
                    AlarmManager
                        .ACTION_NEXT_ALARM_CLOCK_CHANGED))
        } catch (e: Exception) { }
        onDispose {
            try { context.unregisterReceiver(receiver) }
            catch (e: Exception) { } }
    }
    DisposableEffect(context) {
        val observer = androidx.lifecycle
            .LifecycleEventObserver { _, event ->
                if (event == androidx.lifecycle
                        .Lifecycle.Event.ON_RESUME)
                    alarmTick++ }
        (context as? androidx.activity
            .ComponentActivity)?.lifecycle
            ?.addObserver(observer)
        onDispose {
            (context as? androidx.activity
                .ComponentActivity)?.lifecycle
                ?.removeObserver(observer) }
    }
    val alarm = remember(alarmTick, permissionTick, I18nState.lang) {
        nextAlarmItem(context) }
    if (alarm != null) Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = (2 * scale).dp)
            .clickable { openClockApp(context) }
            .padding(vertical = (3 * scale).dp)
            .a11yMergedButton(alarm.text) {
                openClockApp(context) }) {
        DuoGlyph("alarm", theme.homeDim, (19 * scale).dp)
        Spacer(Modifier.width((8 * scale).dp))
        Text(alarm.text, color = theme.homeDim,
            fontSize = (15 * scale).sp,
            lineHeight = (20 * scale).sp, maxLines = 1)
    }
    if (prefs.showGlance) {
        val calendarGranted = remember(permissionTick) { hasPermission(context, Manifest.permission.READ_CALENDAR) }
        val event = remember(permissionTick, alarmTick, I18nState.lang) { nextCalendarEvent(context) }
        val items = remember(permissionTick, alarmTick) { batteryItem(context) }
        Column(Modifier.padding(top = (2 * scale).dp)) {
            if (event != null) Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable { openCalendarApp(context) }
                    .padding(vertical = (3 * scale).dp)
                    .a11yMergedButton(event) {
                        openCalendarApp(context) }) {
                DuoGlyph("calendar", theme.homeDim, (18 * scale).dp)
                Spacer(Modifier.width((8 * scale).dp))
                Text(event, color = theme.homeDim, fontSize = (15 * scale).sp,
                    lineHeight = (20 * scale).sp, maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            }
            else if (!calendarGranted) Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.clickable {
                    permissionLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR))
                }.padding(vertical = (3 * scale).dp)
                .a11yMergedButton(
                    tr("Next event — tap to allow calendar")) {
                    permissionLauncher.launch(
                        arrayOf(Manifest.permission.READ_CALENDAR))
                }) {
                DuoGlyph("calendar", theme.homeDim, (18 * scale).dp)
                Spacer(Modifier.width((8 * scale).dp))
                Text(tr("Next event — tap to allow calendar"),
                    color = theme.homeDim, fontSize = (15 * scale).sp,
                    lineHeight = (20 * scale).sp, maxLines = 1)
            }
            if (items.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(vertical = (2 * scale).dp)) {
                items.forEachIndexed { i, item ->
                    if (i > 0) Text("  ·  ", color = theme.homeDim, fontSize = (15 * scale).sp)
                    DuoGlyph(item.glyph, theme.homeDim, (19 * scale).dp, level = item.level)
                    Spacer(Modifier.width((6 * scale).dp))
                    Text(item.text, color = theme.homeDim, fontSize = (15 * scale).sp,
                        lineHeight = (20 * scale).sp, maxLines = 1)
                }
            }
        }
    }
}
