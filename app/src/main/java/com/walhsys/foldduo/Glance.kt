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
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.walhsys.bookcore.weather.WeatherCell
import com.walhsys.bookcore.weather.WeatherConditionClass
import com.walhsys.bookcore.weather.WeatherObservation
import com.walhsys.bookcore.weather.parseWeatherForecast
import com.walhsys.bookcore.weather.weatherCell
import com.walhsys.bookcore.weather.weatherForecastRequest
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
 *
 * v239 (S-GLANCE-MIGRATION): the weather line's ENGINE is WeatherCore's
 * now — the core's cell door (0.1° rounding), the core's pinned request,
 * the core's fail-closed parser, the core's condition classes and the
 * family's labels, with the cache held in the core's form (raw response
 * + cell, re-parsed on load). What stays the glance's own: its toggle
 * (showWeather), its coarse-permission flow, and its cadence (30-min
 * freshness, bounded retry, tap-to-retry) — presentation policy, not
 * engine. One weather engine serves the app; the legacy hand-built
 * fetch (precise coordinates in the URL, a private WMO table, a
 * JSONObject parse, a baked-text cache) is removed, not dual-run.
 */

private fun hasPermission(context: Context, permission: String): Boolean =
    context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

/** v239 (S-GLANCE-MIGRATION): the glance's glyph
 *  for a core condition class — the glance's own
 *  presentation vocabulary (DuoGlyph names),
 *  keyed by WeatherCore's classes now, not by a
 *  private WMO table. Pure, tested. */
fun glanceWeatherGlyph(
        condition: WeatherConditionClass): String =
    when (condition) {
        WeatherConditionClass.CLEAR -> "sun"
        WeatherConditionClass.CLOUD -> "cloud"
        WeatherConditionClass.FOG -> "fog"
        WeatherConditionClass.RAIN -> "rain"
        WeatherConditionClass.SNOW -> "snow"
        WeatherConditionClass.STORM -> "storm"
        WeatherConditionClass.UNKNOWN -> "cloud"
    }

/** v239: the glance's WeatherInfo from the
 *  core's observation — the SAME observation
 *  the WeatherCore adapter serves, so the
 *  clock line and the weather surfaces can
 *  never disagree about the weather: the temp
 *  is the observation's current temperature
 *  (rounded as the glance always rounded it),
 *  the label is the family's condition
 *  vocabulary (weatherConditionLabel — the
 *  adapter's labels). The legacy private table
 *  is gone, and with it its "Clear" label,
 *  which collided with the dictionary's verb
 *  (the v238 note: the glance's own table was
 *  not the adapter's to fix — the migration
 *  is the fixing occasion). Pure, tested. */
fun glanceWeatherInfoFromObservation(
        obs: WeatherObservation): WeatherInfo =
    WeatherInfo(glanceWeatherGlyph(obs.current.condition),
        Math.round(obs.current.temperatureC),
        weatherConditionLabel(obs.current.condition))

// v60: cache RAW temp+label key; format (and translate)
// at render, so a language switch never shows the old
// language's baked text for 30 minutes (Barney video).
data class WeatherInfo(val glyph: String, val tempC: Long,
                       val labelKey: String) {
    val text: String get() = "$tempC°C · ${tr(labelKey)}"
}
/** v194: read-only access to the weather
 *  glance's last known state for the morning
 *  briefing card — the same persisted cache the
 *  clock glance renders from. Loads the cache
 *  if this process has not yet; never fetches,
 *  never requests a permission or a location. */
fun glanceWeatherInfo(context: Context): WeatherInfo? {
    WeatherCache.load(context)
    return WeatherCache.info
}

private object WeatherCache {
    var info: WeatherInfo? = null
    var fetchedAt: Long = 0L
    var failedAt: Long = 0L
    // v61 battery: one fetch at a time — several
    // ClockExtras (book pages) could fetch concurrently.
    @Volatile var fetching: Boolean = false
    // v239: the CELL centre (the core's 0.1°
    // rounding) — the only coordinates this
    // object holds since the migration; the
    // weather tap's link is built from these.
    // (Pre-v239 these were the raw coarse fix:
    // precise coordinates persisted in prefs
    // and sent in the request URL.)
    var latitude: Double? = null
    var longitude: Double? = null
    // v239: the core-form cache parts — the raw
    // response + its cell, re-parsed through
    // the core's fail-closed parser on every
    // load (the adapter's weatherCacheFromParts
    // discipline): a tampered or wrong-cell
    // store reads as no cache, never as weather.
    var coreJson: String? = null
    var cell: WeatherCell? = null
    // v148 (Barney screenshot: weather loading
    // forever after phone update + clearing app
    // cache): the cache was memory-only, so a
    // process restart lost the last weather AND
    // coordinates; last-known location is also
    // empty after an update/cache clear, fetch
    // returned null without arming any retry,
    // and the UI sat on "Weather loading…"
    // forever. Last weather + coarse coords now
    // persist (shown stale immediately), a
    // timed current-location request backs up
    // last-known, failures arm a short backoff
    // with a scheduled retry, and the line shows
    // tap-to-retry instead of infinite loading.
    @Volatile var loaded: Boolean = false
    fun load(context: Context) {
        if (loaded) return
        loaded = true
        try {
            val sp = context.getSharedPreferences(
                "weather_cache", Context.MODE_PRIVATE)
            val json = sp.getString(
                "weatherCoreJson", null)
            val cache = weatherCacheFromParts(json,
                sp.getString("weatherCoreCell", null),
                sp.getLong("weatherCoreFetchedAt", 0L))
            if (cache != null) {
                info = glanceWeatherInfoFromObservation(
                    cache.observation)
                fetchedAt = cache.fetchedAtMs
                coreJson = json
                cell = cache.place
                latitude = cache.place.latTenths / 10.0
                longitude = cache.place.lngTenths / 10.0
            }
            // v239 migration: the legacy store —
            // the baked glyph/label/temp and the
            // PRECISE coordinate pair — never
            // survives this build. The precise
            // pair is deleted, not rounded-and-
            // kept; the baked line is dropped
            // rather than shown as core weather
            // it never was. The next fetch
            // re-derives both through the core.
            if (sp.contains("weatherLat") ||
                sp.contains("weatherLon") ||
                sp.contains("weatherGlyph")) {
                sp.edit().remove("weatherLat")
                    .remove("weatherLon")
                    .remove("weatherGlyph")
                    .remove("weatherLabel")
                    .remove("weatherTempC")
                    .remove("weatherFetchedAt").apply()
            }
        } catch (e: Exception) { }
    }
    fun save(context: Context) {
        try {
            val e = context.getSharedPreferences(
                "weather_cache", Context.MODE_PRIVATE).edit()
            val json = coreJson
            val c = cell
            if (json != null && c != null) {
                e.putString("weatherCoreJson", json)
                    .putString("weatherCoreCell",
                        weatherCellText(c))
                    .putLong("weatherCoreFetchedAt",
                        fetchedAt)
            }
            e.apply()
        } catch (e: Exception) { }
    }
}

/** v148 weather line state: loading only while a
 *  fetch is genuinely in flight; a failed/absent
 *  fetch is tap-to-retry, never infinite loading;
 *  stale persisted weather always wins. Pure. */
enum class WeatherUiState { AllowLocation, Loading, Ready, Retry }
fun weatherUiState(granted: Boolean, hasInfo: Boolean,
                   fetching: Boolean,
                   attempted: Boolean): WeatherUiState =
    when {
        !granted -> WeatherUiState.AllowLocation
        hasInfo -> WeatherUiState.Ready
        fetching || !attempted -> WeatherUiState.Loading
        else -> WeatherUiState.Retry
    }

/** v148: timed coarse current location (API 30+;
 *  minSdk 31) for when last-known is empty after
 *  an update/cache clear. Null on timeout/error —
 *  never hangs the fetch. */
private suspend fun currentCoarseLocation(
        context: Context): android.location.Location? {
    val lm = context.getSystemService(
        Context.LOCATION_SERVICE) as LocationManager
    val providers = listOf(
        LocationManager.FUSED_PROVIDER,
        LocationManager.NETWORK_PROVIDER,
        LocationManager.PASSIVE_PROVIDER)
    for (provider in providers) {
        try {
            lm.getLastKnownLocation(provider)
                ?.let { return it }
        } catch (e: Exception) { }
    }
    for (provider in providers) {
        val loc = withTimeoutOrNull(8_000L) {
            suspendCancellableCoroutine { cont ->
                val signal =
                    android.os.CancellationSignal()
                cont.invokeOnCancellation {
                    try { signal.cancel() }
                    catch (e: Exception) { } }
                try {
                    lm.getCurrentLocation(provider,
                        signal, context.mainExecutor) {
                        if (cont.isActive) cont.resume(it)
                    }
                } catch (e: Exception) {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
        if (loc != null) return loc
    }
    return null
}

private suspend fun fetchWeather(context: Context,
                                 force: Boolean = false):
        WeatherInfo? {
    WeatherCache.load(context)
    if (!force && WeatherCache.info != null &&
        System.currentTimeMillis() - WeatherCache.fetchedAt < 30 * 60_000)
        return WeatherCache.info
    if (WeatherCache.fetching) return WeatherCache.info
    // v148: short failure backoff (was 5 min with
    // no retry ever scheduled = infinite loading
    // after an update). Tap-to-retry forces.
    if (!force &&
        System.currentTimeMillis() - WeatherCache.failedAt < 60_000)
        return WeatherCache.info
    WeatherCache.fetching = true
    try {
        val location = currentCoarseLocation(context)
        // v239 (S-GLANCE-MIGRATION): the ONLY door
        // from a fix to a request is the core's
        // cell — the precise coordinate is rounded
        // here and never stored, never sent. With
        // no fix, the cached forecast's own cell
        // is the place (the pre-v239 fallback read
        // the persisted precise pair; that store
        // is deleted by load()).
        val cell = location?.let {
                weatherCell(it.latitude, it.longitude) }
            ?: WeatherCache.cell
        if (cell == null) {
            WeatherCache.failedAt =
                System.currentTimeMillis()
            return WeatherCache.info
        }
        WeatherCache.cell = cell
        WeatherCache.latitude = cell.latTenths / 10.0
        WeatherCache.longitude = cell.lngTenths / 10.0
        return withContext(Dispatchers.IO) {
            var conn: HttpURLConnection? = null
            try {
                // The core's pinned request (its
                // URL shape + User-Agent), and the
                // core's fail-closed parser: a
                // response the parser refuses is a
                // failed fetch, never a partial
                // line. One provider, one rounding
                // door, one parser — the glance's
                // own hand-built URL + JSONObject
                // path is removed, not dual-run.
                val request = weatherForecastRequest(cell)
                conn = URL(request.url).openConnection()
                    as HttpURLConnection
                conn.connectTimeout = 8_000
                conn.readTimeout = 8_000
                conn.setRequestProperty("User-Agent",
                    request.userAgent)
                if (conn.responseCode !in 200..299)
                    throw java.io.IOException(
                        "weather HTTP ${conn.responseCode}")
                val body = conn.inputStream
                    .bufferedReader().use { it.readText() }
                val obs = parseWeatherForecast(body,
                    System.currentTimeMillis(), cell)
                    ?: throw java.io.IOException(
                        "weather parse refused")
                val info =
                    glanceWeatherInfoFromObservation(obs)
                WeatherCache.info = info
                WeatherCache.fetchedAt = obs.fetchedAtMs
                WeatherCache.failedAt = 0L
                WeatherCache.coreJson = body
                WeatherCache.save(context)
                info
            } catch (e: Exception) {
                WeatherCache.failedAt =
                    System.currentTimeMillis()
                WeatherCache.info
            } finally {
                try { conn?.disconnect() }
                catch (e: Exception) { }
            }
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

/** v218 (S6, Barney via HQ 27 Dec 10:44): the
 *  glance clock's DATE portion opens the
 *  calendar app at the current date. The
 *  intent is described by a pure spec so the
 *  decision (action + target URI) executes
 *  in tests; the standard calendar VIEW
 *  intent on the calendar contract's time
 *  URI is what every calendar app answers. */
data class GlanceCalendarIntentSpec(
    val action: String, val dataUri: String)

fun glanceCalendarIntentSpec(nowMs: Long):
        GlanceCalendarIntentSpec =
    GlanceCalendarIntentSpec(
        Intent.ACTION_VIEW,
        "content://com.android.calendar/time/" +
            nowMs)

fun glanceCalendarIntent(nowMs: Long): Intent {
    val spec = glanceCalendarIntentSpec(nowMs)
    return Intent(spec.action)
        .setData(Uri.parse(spec.dataUri))
}

/** Opens the default calendar at [nowMs].
 *  No calendar app installed (or the intent
 *  otherwise unanswerable) is a graceful
 *  no-op: the resolve check answers first
 *  and any start failure is swallowed —
 *  returns whether the calendar opened.
 *  The date tap target is simply inert when
 *  this returns false. */
fun openCalendarAtDate(context: Context,
                       nowMs: Long): Boolean {
    val intent = glanceCalendarIntent(nowMs)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (context.packageManager
            .resolveActivity(intent, 0) == null)
        return false
    return try {
        context.startActivity(intent); true
    } catch (e: Exception) { false }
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
        // v148: permission can change across a phone
        // update / settings visit — recheck on resume,
        // not only after our own permission request.
        DisposableEffect(context) {
            val observer = androidx.lifecycle
                .LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle
                            .Lifecycle.Event.ON_RESUME)
                        permissionTick++ }
            (context as? androidx.activity
                .ComponentActivity)?.lifecycle
                ?.addObserver(observer)
            onDispose {
                (context as? androidx.activity
                    .ComponentActivity)?.lifecycle
                    ?.removeObserver(observer) }
        }
        val granted = remember(permissionTick) { hasPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) }
        var weather by remember(permissionTick, I18nState.lang) {
            WeatherCache.load(context)
            mutableStateOf(WeatherCache.info) }
        var weatherAttempted by remember(permissionTick) {
            mutableStateOf(false) }
        var weatherFetching by remember(permissionTick) {
            mutableStateOf(false) }
        var weatherRetryTick by remember {
            mutableStateOf(0) }
        LaunchedEffect(granted, permissionTick,
                weatherRetryTick) {
            if (!granted) return@LaunchedEffect
            // v148: fetch, and while no fresh weather
            // exists keep a scheduled retry (30s,
            // then 60s) instead of loading forever.
            // Stale persisted weather shows meanwhile.
            // v191 (audit H9): the retry is BOUNDED —
            // at most 3 retries after the first attempt,
            // then the loop STOPS. The old while(true)
            // polled network + location forever when
            // weather could never become fresh (offline /
            // no fix), against the event-driven rule and
            // the battery. After the bound, the glance
            // shows the Retry state; a tap (weatherRetryTick),
            // a permission change (permissionTick) or
            // recomposition restarts the effect.
            var waitMs = 30_000L
            var retries = 0
            while (true) {
                weatherFetching = true
                weather = fetchWeather(context,
                    force = weatherRetryTick > 0) ?: weather
                weatherFetching = false
                weatherAttempted = true
                val fresh = WeatherCache.info != null &&
                    System.currentTimeMillis() -
                        WeatherCache.fetchedAt < 30 * 60_000
                if (fresh) break
                if (retries >= 3) break
                retries++
                delay(waitMs)
                waitMs = 60_000L
            }
        }
        val weatherState = weatherUiState(granted,
            weather != null, weatherFetching,
            weatherAttempted)
        val weatherText = when (weatherState) {
            WeatherUiState.AllowLocation ->
                tr("Weather — tap to allow location")
            WeatherUiState.Ready -> weather!!.text
            WeatherUiState.Loading ->
                tr("Weather loading…")
            WeatherUiState.Retry ->
                tr("Weather unavailable — tap to retry")
        }
        val weatherTap: () -> Unit = {
            when (weatherState) {
                WeatherUiState.AllowLocation ->
                    permissionLauncher.launch(arrayOf(
                        Manifest.permission
                            .ACCESS_COARSE_LOCATION))
                WeatherUiState.Retry ->
                    weatherRetryTick++
                else -> scope.launch {
                    openWeatherApp(context) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = (2 * scale).dp)
                .clickable { weatherTap() }
                .padding(vertical = (3 * scale).dp)
                .a11yMergedButton(weatherText) {
                    weatherTap()
                }) {
            DuoGlyph(weather?.glyph ?: "partly", theme.homeText, (21 * scale).dp)
            Spacer(Modifier.width((8 * scale).dp))
            Text(
                weatherText,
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
    // v237 (S-PERF-5): the minute beat now
    // rides the shared process ticker
    // (MinuteClock) instead of a private loop
    // per ClockExtras instance — one ticker
    // for the process, STARTED-gated.
    val minuteTick = rememberMinuteTick()
    LaunchedEffect(minuteTick) { alarmTick++ }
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
