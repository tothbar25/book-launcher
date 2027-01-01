package com.walhsys.foldduo

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.walhsys.bookcore.weather.WEATHER_ATTRIBUTION_LINE
import com.walhsys.bookcore.weather.WEATHER_DISCLOSURE_FETCH_LINE
import com.walhsys.bookcore.weather.WEATHER_DISCLOSURE_OFF_LINE
import com.walhsys.bookcore.weather.WeatherCache
import com.walhsys.bookcore.weather.WeatherCell
import com.walhsys.bookcore.weather.WeatherConditionClass
import com.walhsys.bookcore.weather.WeatherNoWeatherReason
import com.walhsys.bookcore.weather.WeatherPlaceMatch
import com.walhsys.bookcore.weather.WeatherPlan
import com.walhsys.bookcore.weather.WeatherRequest
import com.walhsys.bookcore.weather.parseWeatherForecast
import com.walhsys.bookcore.weather.parseWeatherGeocode
import com.walhsys.bookcore.weather.planWeatherFetch
import com.walhsys.bookcore.weather.weatherCell
import com.walhsys.bookcore.weather.weatherGeocodeRequest
import com.walhsys.bookcore.weather.weatherOutlook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * v239 (S-WEATHER-CARD, U5): the For now weather
 * card's content, derived purely from the
 * adapter's state. The card renders only under
 * the adapter's own terms: the toggle is the
 * master term ([weatherCardCandidateOn] — off
 * means no candidate, so no card and, through
 * the plan gate in weatherConsultAndFetch, no
 * fetch), and the content is whatever the
 * adapter honestly holds:
 *  - NO_PLACE: weather is on but no route has
 *    been taken yet (no named place, no device
 *    location) — the honest empty state, never
 *    a fabricated outlook;
 *  - NO_FORECAST: a place is chosen but no
 *    servable forecast is cached (never
 *    fetched, failed, or aged past the core's
 *    serving limit — weatherOutlook's null is
 *    the verdict, not a number to paper over);
 *  - OUTLOOK: the core's outlook for the
 *    chosen place, with the attribution line
 *    rendered under it by the card (the
 *    same-build rule, as on the settings
 *    surface).
 * Numbers and the condition CLASS cross this
 * boundary; text is formatted and translated
 * at render (the v60 lesson — a language
 * switch must never show baked text). */
enum class WeatherCardContent {
    NO_PLACE, NO_FORECAST, OUTLOOK }

data class WeatherCardModel(
    val content: WeatherCardContent,
    val placeLabel: String?,
    val placeIsDevice: Boolean,
    val condition: WeatherConditionClass?,
    val temperatureC: Double?,
    val apparentTemperatureC: Double?,
    val temperatureMinC: Double?,
    val temperatureMaxC: Double?,
    val precipStartMs: Long?,
    val precipMaxPct: Int?,
    val precipZoneId: String?,
    val fetchedAtMs: Long?,
    val stale: Boolean)

fun weatherCardModel(state: WeatherAdapterState,
        nowMs: Long): WeatherCardModel {
    val place = state.place ?: return WeatherCardModel(
        WeatherCardContent.NO_PLACE, null, false,
        null, null, null, null, null, null, null,
        null, null, false)
    val outlook = state.cache?.let {
        weatherOutlook(it.observation, nowMs) }
    if (outlook == null) return WeatherCardModel(
        WeatherCardContent.NO_FORECAST,
        state.placeName, state.placeIsDevice,
        null, null, null, null, null, null, null,
        null, null, false)
    val window = outlook.nextPrecipWindow
    return WeatherCardModel(
        WeatherCardContent.OUTLOOK,
        state.placeName, state.placeIsDevice,
        outlook.currentCondition,
        outlook.currentTemperatureC,
        outlook.currentApparentTemperatureC,
        outlook.temperatureMinC,
        outlook.temperatureMaxC,
        window?.startMs, window?.maxProbabilityPct,
        state.cache?.observation?.timezoneId,
        state.cache?.fetchedAtMs,
        outlook.stale)
}

/** The card's candidacy gate, in one place:
 *  the weather toggle is ON and the card has
 *  not been dismissed for this process (the
 *  CapsuleIntentState.dismissedPkg shape — an
 *  in-memory ✕, never a persisted veto; the
 *  standing control is the Settings toggle).
 *  Pure, tested. */
fun weatherCardCandidateOn(enabled: Boolean,
        hidden: Boolean): Boolean =
    enabled && !hidden

/**
 * v238 (S-WEATHER-ADAPTER): the Launcher's half of
 * WeatherCore (BookCore 0.20.0, WEATHER-HANDOVER).
 * The core owns the contract — provider shape, the
 * 0.1° rounding door, the disclosure text, the
 * fetch plan, fail-closed parsing, the outlook.
 * This file owns the OS: the toggle UI, the place
 * routes, the HTTP fetch, the cache store. The
 * split is the PlaceCard precedent.
 *
 * The adapter obligations, as landed:
 *  - the disclosure renders HERE, in the Intent
 *    Engine menu (For now & learning), from the
 *    core's pinned constants, before weather can
 *    be on — the toggle sits under the text, and
 *    the toggle is OFF by default (the core's
 *    WEATHER_SOURCE_DEFAULT_ENABLED, a hard term);
 *  - the attribution line renders wherever this
 *    build displays weather data — in this build
 *    that is the outlook block below, and the
 *    line sits directly under it;
 *  - route order: the NAMED PLACE (a) is offered
 *    first; device location (b) is a further,
 *    separate ask inside this flow, coarse
 *    permission requested in context at that
 *    moment, never bundled with anything (and
 *    never with PlaceCard's fine ask, §4.3);
 *  - the fetch happens only through the core's
 *    plan (planWeatherFetch consulted at
 *    surface-build time — read-at-use, no
 *    scheduling, no core clock): off means no
 *    request can be planned, so off means no
 *    fetch, structurally.
 *
 * Standalone-first: with the toggle off, no
 * place chosen, or no weather derivable, the
 * Launcher behaves exactly as before this
 * build. The forecast never syncs (the core
 * has no record form for it) and never enters
 * the learning stores.
 *
 * NOT in this build, named: U5's For now card
 * (weather-aware surfacing over the calendar /
 * PlaceCard "heading out" fact) — the outlook
 * this adapter derives is U5's input, and the
 * card itself leads v239. The legacy glance
 * weather line (Glance.kt, v23–v194: its own
 * Open-Meteo fetch for the clock line) is NOT
 * this adapter and is untouched by it.
 */

// ----------------------------------------------------------------
// Pure helpers (executed by V238Test).
// ----------------------------------------------------------------

/** The persisted form of a cell: "lat,lng" in
 *  integer tenths — the same integers the
 *  request URLs carry, so what is stored is
 *  exactly what can be sent. */
fun weatherCellText(cell: WeatherCell): String =
    "${cell.latTenths},${cell.lngTenths}"

/** Parse a persisted cell; null on anything
 *  malformed — a corrupt store reads as no
 *  place, never as a plausible wrong place. */
fun weatherCellFromText(text: String?): WeatherCell? {
    if (text.isNullOrBlank()) return null
    val parts = text.split(",")
    if (parts.size != 2) return null
    val lat = parts[0].trim().toIntOrNull()
        ?: return null
    val lng = parts[1].trim().toIntOrNull()
        ?: return null
    if (lat !in -900..900 || lng !in -1800..1800)
        return null
    return WeatherCell(lat, lng)
}

/** Local midnight at the start of the day
 *  containing [nowMs], in [zone]. */
fun weatherLocalDayStartMs(nowMs: Long,
                           zone: ZoneId): Long =
    LocalDate.ofInstant(
        java.time.Instant.ofEpochMilli(nowMs), zone)
        .atStartOfDay(zone).toInstant().toEpochMilli()

/** First use of a day: the last day-start the
 *  adapter recorded belongs to an earlier day. */
fun weatherIsFirstUseOfDay(dayStartMs: Long,
        lastSeenDayStartMs: Long): Boolean =
    lastSeenDayStartMs < dayStartMs

/** Rebuild the core's cache value from the
 *  stored parts: the raw response JSON is what
 *  persists, re-parsed through the core's
 *  fail-closed parser on every read — a stored
 *  response the parser refuses reads as no
 *  cache, never as a partial forecast. The
 *  expected-cell guard runs here too: a cache
 *  whose own re-rounded cell is not the cell it
 *  was fetched for is refused. */
fun weatherCacheFromParts(json: String?,
        cellText: String?,
        fetchedAtMs: Long): WeatherCache? {
    if (json.isNullOrBlank() || fetchedAtMs <= 0L)
        return null
    val cell = weatherCellFromText(cellText)
        ?: return null
    val obs = parseWeatherForecast(json, fetchedAtMs,
        cell) ?: return null
    return WeatherCache(cell, obs, fetchedAtMs)
}

/** The outlook's condition class as the family's
 *  weather vocabulary (the glance's label keys,
 *  rendered through tr at the surface). */
fun weatherConditionLabel(
        condition: WeatherConditionClass): String =
    when (condition) {
        // Not "Clear": that key is the verb in
        // the dictionary (clear/delete). The
        // glance's own "Clear" label predates
        // this and is not this adapter's to fix.
        WeatherConditionClass.CLEAR -> "Clear sky"
        WeatherConditionClass.CLOUD -> "Cloudy"
        WeatherConditionClass.FOG -> "Fog"
        WeatherConditionClass.RAIN -> "Rain"
        WeatherConditionClass.SNOW -> "Snow"
        WeatherConditionClass.STORM -> "Thunderstorm"
        WeatherConditionClass.UNKNOWN -> "Weather"
    }

// ----------------------------------------------------------------
// The store (the app's OS side of the cache).
// ----------------------------------------------------------------

/** The adapter's persisted state. The place NAME
 *  is display + geocoding provenance only; every
 *  fetch is built from the CELL. */
data class WeatherAdapterState(
    val placeName: String?,
    val placeIsDevice: Boolean,
    val place: WeatherCell?,
    val cache: WeatherCache?,
    val lastAttemptAtMs: Long?,
    val lastAttemptFailed: Boolean,
    val lastSeenDayStartMs: Long,
)

object WeatherStore {
    private const val FILE = "weather_core"
    // Key names — classified DEVICE in Backup.kt
    // (per-device operational state, never
    // exported): the forecast is device-local
    // derived context and the place is this
    // device's own choice; neither syncs.
    private const val K_PLACE_NAME =
        "weatherCorePlaceName"
    private const val K_PLACE_KIND =
        "weatherCorePlaceKind"
    private const val K_PLACE_CELL =
        "weatherCorePlaceCell"
    private const val K_CACHE_JSON =
        "weatherCoreCacheJson"
    private const val K_CACHE_CELL =
        "weatherCoreCacheCell"
    private const val K_CACHE_AT =
        "weatherCoreCacheFetchedAt"
    private const val K_ATTEMPT_AT =
        "weatherCoreLastAttemptAt"
    private const val K_ATTEMPT_FAILED =
        "weatherCoreLastAttemptFailed"
    private const val K_DAY_SEEN =
        "weatherCoreFirstUseDayStart"

    private fun sp(ctx: Context) =
        ctx.getSharedPreferences(FILE,
            Context.MODE_PRIVATE)

    fun load(ctx: Context): WeatherAdapterState {
        val p = sp(ctx)
        val fetchedAt = p.getLong(K_CACHE_AT, 0L)
        return WeatherAdapterState(
            placeName = p.getString(K_PLACE_NAME, null),
            placeIsDevice =
                p.getString(K_PLACE_KIND, null) ==
                    "device",
            place = weatherCellFromText(
                p.getString(K_PLACE_CELL, null)),
            cache = weatherCacheFromParts(
                p.getString(K_CACHE_JSON, null),
                p.getString(K_CACHE_CELL, null),
                fetchedAt),
            lastAttemptAtMs =
                p.getLong(K_ATTEMPT_AT, 0L)
                    .takeIf { it > 0L },
            lastAttemptFailed =
                p.getBoolean(K_ATTEMPT_FAILED, false),
            lastSeenDayStartMs =
                p.getLong(K_DAY_SEEN, 0L))
    }

    fun savePlace(ctx: Context, name: String?,
                  isDevice: Boolean, cell: WeatherCell) {
        sp(ctx).edit()
            .putString(K_PLACE_NAME, name)
            .putString(K_PLACE_KIND,
                if (isDevice) "device" else "named")
            .putString(K_PLACE_CELL, weatherCellText(cell))
            .apply()
    }

    fun clearPlace(ctx: Context) {
        sp(ctx).edit()
            .remove(K_PLACE_NAME).remove(K_PLACE_KIND)
            .remove(K_PLACE_CELL).apply()
    }

    fun saveCache(ctx: Context, cell: WeatherCell,
                  json: String, fetchedAtMs: Long) {
        sp(ctx).edit()
            .putString(K_CACHE_JSON, json)
            .putString(K_CACHE_CELL, weatherCellText(cell))
            .putLong(K_CACHE_AT, fetchedAtMs).apply()
    }

    fun recordAttempt(ctx: Context, atMs: Long,
                      failed: Boolean) {
        sp(ctx).edit().putLong(K_ATTEMPT_AT, atMs)
            .putBoolean(K_ATTEMPT_FAILED, failed)
            .apply()
    }

    fun markDaySeen(ctx: Context, dayStartMs: Long) {
        sp(ctx).edit().putLong(K_DAY_SEEN, dayStartMs)
            .apply()
    }

    /** Wipe reachability (§7 item 5): the cached
     *  forecast + attempt state are derived
     *  context — cleared with the learned
     *  category. The place and the toggle are
     *  the user's own choices and survive a
     *  learning wipe. */
    fun clearCache(ctx: Context) {
        sp(ctx).edit()
            .remove(K_CACHE_JSON).remove(K_CACHE_CELL)
            .remove(K_CACHE_AT).remove(K_ATTEMPT_AT)
            .remove(K_ATTEMPT_FAILED).apply()
    }

    /** The time-scoped form for a RECEIVED epoch:
     *  only a cache fetched at or before the
     *  epoch's stamp is cleared. */
    fun clearCacheIfFetchedBy(ctx: Context,
                              epochAtMs: Long) {
        val p = sp(ctx)
        if (p.getLong(K_CACHE_AT, 0L) in
                1..epochAtMs) clearCache(ctx)
    }

    /** Level-3 wipe: everything the adapter
     *  holds, the place included. The toggle
     *  itself is a Prefs setting and follows the
     *  settings' own wipe rules. */
    fun clearAll(ctx: Context) {
        sp(ctx).edit().clear().apply()
    }
}

// ----------------------------------------------------------------
// The For now card's probed state (v239, U5).
// ----------------------------------------------------------------

/** The weather card's view of the adapter,
 *  probed by CapsuleIntentProbe on the same
 *  beat as the other footer producers (the
 *  MorningBriefingState shape): the probe
 *  refreshes the snapshot, the plan reads the
 *  candidacy, the card renders the snapshot.
 *  [hidden] is the card's ✕ — in-memory only,
 *  like CapsuleIntentState.dismissedPkg; the
 *  standing control is the Settings toggle. */
object WeatherForNowState {
    var adapterState by mutableStateOf<
        WeatherAdapterState?>(null)
    var enabled by mutableStateOf(false)
    var hidden by mutableStateOf(false)
    @Volatile private var refreshing = false

    /** The plan's one weather input: the toggle
     *  as the probe last saw it, minus the
     *  visit dismissal. */
    val candidateOn: Boolean get() =
        weatherCardCandidateOn(enabled, hidden)

    /** Read the store; when weather is on with
     *  a place chosen, consult the core's plan
     *  first (the fetch, when the plan calls
     *  for one, happens under the plan's own
     *  cadence and failure floor — read-at-use
     *  at the capsule's surface, exactly as on
     *  the settings page) and read again, so
     *  the snapshot is what the surface would
     *  show. Off = snapshot of the bare store
     *  and no consult: off means no fetch. */
    suspend fun refresh(ctx: Context,
                        weatherEnabled: Boolean) {
        if (refreshing) return
        refreshing = true
        try {
            enabled = weatherEnabled
            if (weatherEnabled &&
                    WeatherStore.load(ctx).place !=
                        null) {
                weatherConsultAndFetch(ctx, true)
            }
            adapterState = WeatherStore.load(ctx)
        } finally { refreshing = false }
    }

    fun clear() {
        adapterState = null
        enabled = false
    }
}

// ----------------------------------------------------------------
// The fetch — executing the core's plan, nothing else.
// ----------------------------------------------------------------

private fun weatherHttpGet(request: WeatherRequest):
        String? {
    var conn: HttpURLConnection? = null
    return try {
        conn = URL(request.url).openConnection()
            as HttpURLConnection
        conn.connectTimeout = 8_000
        conn.readTimeout = 8_000
        conn.setRequestProperty("User-Agent",
            request.userAgent)
        if (conn.responseCode !in 200..299) null
        else conn.inputStream.bufferedReader()
            .use { it.readText() }
    } catch (e: Exception) {
        null
    } finally {
        try { conn?.disconnect() }
        catch (e: Exception) { }
    }
}

/** Route (a): resolve a named place through the
 *  core's pinned geocoding request. The match
 *  that comes back is already rounded to a cell
 *  inside the core's parse — the precise answer
 *  never reaches this adapter. */
suspend fun weatherGeocodePlace(ctx: Context,
        name: String): WeatherPlaceMatch? {
    val request = weatherGeocodeRequest(name)
        ?: return null
    val body = withContext(Dispatchers.IO) {
        weatherHttpGet(request) } ?: return null
    return parseWeatherGeocode(body)
}

/** Consult the core's plan for the current state
 *  and execute it: a Fetch runs (its outcome —
 *  success or failure — recorded for the plan's
 *  failure floor), a ServeCache / NoWeather
 *  changes nothing. Returns the plan decided,
 *  so the surface can speak honestly about a
 *  backoff. Read-at-use: this runs when the
 *  weather surface builds, and nowhere else —
 *  no scheduling exists. */
suspend fun weatherConsultAndFetch(ctx: Context,
        enabled: Boolean): WeatherPlan {
    val state = WeatherStore.load(ctx)
    val now = System.currentTimeMillis()
    val dayStart = weatherLocalDayStartMs(now,
        ZoneId.systemDefault())
    val firstUse = weatherIsFirstUseOfDay(dayStart,
        state.lastSeenDayStartMs)
    val plan = planWeatherFetch(
        nowMs = now,
        sourceEnabled = enabled,
        place = state.place,
        cache = state.cache,
        firstUseOfDay = firstUse,
        localDayStartMs = dayStart,
        lastAttemptMs = state.lastAttemptAtMs,
        lastAttemptFailed = state.lastAttemptFailed)
    WeatherStore.markDaySeen(ctx, dayStart)
    if (plan is WeatherPlan.Fetch) {
        val place = state.place
        val body = withContext(Dispatchers.IO) {
            weatherHttpGet(plan.request) }
        val obs = body?.let {
            parseWeatherForecast(it,
                System.currentTimeMillis(), place) }
        if (body != null && obs != null &&
                place != null) {
            WeatherStore.saveCache(ctx, place, body,
                obs.fetchedAtMs)
            WeatherStore.recordAttempt(ctx,
                System.currentTimeMillis(), false)
        } else {
            WeatherStore.recordAttempt(ctx,
                System.currentTimeMillis(), true)
        }
    }
    return plan
}

/** Route (b): this device's own coarse position,
 *  last-known only (read-at-use; no live fix is
 *  requested from a settings page), rounded
 *  through the core's door before it is stored
 *  or sent anywhere. Null when no last-known
 *  position exists yet. Caller checks the
 *  permission first. */
fun weatherDeviceCell(ctx: Context): WeatherCell? {
    val lm = ctx.getSystemService(
        Context.LOCATION_SERVICE)
        as? LocationManager ?: return null
    val providers = listOf(
        LocationManager.FUSED_PROVIDER,
        LocationManager.NETWORK_PROVIDER,
        LocationManager.GPS_PROVIDER,
        LocationManager.PASSIVE_PROVIDER)
    for (provider in providers) {
        try {
            val loc = lm.getLastKnownLocation(provider)
            if (loc != null) return weatherCell(
                loc.latitude, loc.longitude)
        } catch (e: Exception) { }
    }
    return null
}

fun weatherCoarseGranted(ctx: Context): Boolean =
    ctx.checkSelfPermission(
        Manifest.permission.ACCESS_COARSE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

// ----------------------------------------------------------------
// The surface — Intent Engine › For now & learning.
// ----------------------------------------------------------------

@Composable
fun WeatherSettingsSection(prefs: Prefs) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var state by remember {
        mutableStateOf(WeatherStore.load(context)) }
    var plan by remember {
        mutableStateOf<WeatherPlan?>(null) }
    var busy by remember { mutableStateOf(false) }
    var placeQuery by remember { mutableStateOf("") }
    var placeError by remember {
        mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    fun refresh() {
        state = WeatherStore.load(context) }

    // Read-at-use: opening this page with weather
    // on and a place chosen is what consults the
    // plan (and fetches, when the plan says so).
    LaunchedEffect(prefs.weatherEnabled,
            state.place) {
        if (prefs.weatherEnabled &&
                state.place != null) {
            busy = true
            plan = weatherConsultAndFetch(
                context, true)
            refresh()
            busy = false
        }
    }

    fun useDeviceLocation() {
        scope.launch {
            busy = true
            val cell = withContext(Dispatchers.IO) {
                weatherDeviceCell(context) }
            busy = false
            if (cell != null) {
                WeatherStore.savePlace(context, null,
                    isDevice = true, cell = cell)
                placeError = null
                refresh()
            } else {
                placeError = "No location is available yet — try again after the phone has found its position."
            }
        }
    }

    val coarseLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts
                .RequestPermission()) { granted ->
            if (granted) useDeviceLocation()
            else placeError = "Location permission was not given, so the device route stays off. The place-name route needs no permission."
        }

    Spacer(Modifier.height(20.dp))
    Text(tr("Weather"), color = theme.onSheet,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp)
    Spacer(Modifier.height(6.dp))
    // The disclosure — the core's pinned lines,
    // rendered before the toggle they govern.
    // While off, the full §4.2 line (off line +
    // fetch facts); while on, the fetch facts
    // that now apply.
    Text(
        if (prefs.weatherEnabled)
            tr(WEATHER_DISCLOSURE_FETCH_LINE)
        else tr(WEATHER_DISCLOSURE_OFF_LINE) + " " +
            tr(WEATHER_DISCLOSURE_FETCH_LINE),
        color = theme.onSheet.copy(alpha = .72f),
        fontSize = 13.sp, lineHeight = 19.sp)
    SettingSwitch("Weather",
        "Forecast by Open-Meteo, for a place you choose.",
        prefs.weatherEnabled) {
        prefs.updateWeatherEnabled(it) }

    if (prefs.weatherEnabled) {
        val place = state.place
        if (place == null) {
            // Route order (§4.1): the named place
            // is offered FIRST…
            Spacer(Modifier.height(8.dp))
            Text(tr("Choose the place the forecast is for."),
                color = theme.onSheet.copy(alpha = .72f),
                fontSize = 13.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = placeQuery,
                onValueChange = { placeQuery = it },
                placeholder = { Text(tr("Place name"),
                    color = theme.onSheet
                        .copy(alpha = .55f)) },
                shape = RoundedCornerShape(50),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults
                    .colors(
                        focusedTextColor = theme.onSheet,
                        unfocusedTextColor = theme.onSheet,
                        cursorColor = theme.onSheet,
                        focusedBorderColor =
                            theme.onSheet.copy(alpha = .35f),
                        unfocusedBorderColor =
                            Color.Transparent,
                        focusedContainerColor =
                            theme.searchBarBg,
                        unfocusedContainerColor =
                            theme.searchBarBg))
            Spacer(Modifier.height(8.dp))
            Button(onClick = {
                val q = placeQuery.trim()
                if (q.isNotEmpty() && !busy) {
                    busy = true
                    scope.launch {
                        val match =
                            weatherGeocodePlace(
                                context, q)
                        busy = false
                        if (match != null) {
                            WeatherStore.savePlace(
                                context,
                                match.name +
                                    (match.country
                                        ?.let { ", $it" }
                                        ?: ""),
                                isDevice = false,
                                cell = match.cell)
                            placeError = null
                            refresh()
                        } else {
                            placeError = "No place " +
                                "found with that name."
                        }
                    }
                }
            }, shape = RoundedCornerShape(50)) {
                Text(tr("Use this place")) }
            // …and device location is the further,
            // separate ask.
            Spacer(Modifier.height(14.dp))
            Text(tr("Or use this device's location — it is rounded to about 10 km before anything is fetched, and the permission is asked only now, only for this."),
                color = theme.onSheet.copy(alpha = .72f),
                fontSize = 13.sp, lineHeight = 19.sp)
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = {
                if (weatherCoarseGranted(context))
                    useDeviceLocation()
                else coarseLauncher.launch(
                    Manifest.permission
                        .ACCESS_COARSE_LOCATION)
            }, shape = RoundedCornerShape(50)) {
                Text(tr("Use this device's location"),
                    color = theme.onSheet) }
            if (placeError != null) {
                Spacer(Modifier.height(8.dp))
                Text(tr(placeError!!),
                    color = theme.onSheet
                        .copy(alpha = .72f),
                    fontSize = 13.sp, lineHeight = 19.sp)
            }
        } else {
            Spacer(Modifier.height(8.dp))
            Row {
                Column(Modifier.weight(1f)) {
                    Text(tr("Place"),
                        color = theme.onSheet
                            .copy(alpha = .65f),
                        fontSize = 12.sp)
                    Text(
                        if (state.placeIsDevice)
                            tr("This device's location")
                        else state.placeName
                            ?: tr("Chosen place"),
                        color = theme.onSheet,
                        fontSize = 16.sp)
                }
                OutlinedButton(onClick = {
                    WeatherStore.clearPlace(context)
                    placeQuery = ""
                    placeError = null
                    plan = null
                    refresh()
                }, shape = RoundedCornerShape(50)) {
                    Text(tr("Change"), color = theme.onSheet) }
            }
            // The outlook — the only place this
            // build displays weather data, so the
            // attribution line sits directly
            // under it (the same-build rule).
            val outlook = state.cache?.let {
                weatherOutlook(it.observation,
                    System.currentTimeMillis()) }
            Spacer(Modifier.height(10.dp))
            if (outlook != null) {
                Text(tr(weatherConditionLabel(
                        outlook.currentCondition)) +
                    " · " +
                    "${Math.round(outlook.currentTemperatureC)}°C",
                    color = theme.onSheet,
                    fontSize = 16.sp)
                val detail = StringBuilder()
                detail.append(tr("Feels like")).append(" ")
                    .append(Math.round(
                        outlook.currentApparentTemperatureC))
                    .append("°C")
                if (outlook.temperatureMinC != null &&
                        outlook.temperatureMaxC != null) {
                    detail.append(" · ")
                        .append(Math.round(
                            outlook.temperatureMinC!!))
                        .append("–")
                        .append(Math.round(
                            outlook.temperatureMaxC!!))
                        .append("°C ").append(tr("today"))
                }
                Text(detail.toString(),
                    color = theme.onSheet
                        .copy(alpha = .72f),
                    fontSize = 13.sp, lineHeight = 19.sp)
                val window = outlook.nextPrecipWindow
                if (window != null) {
                    val tz = state.cache?.observation
                        ?.timezoneId?.let {
                            try { TimeZone.getTimeZone(it) }
                            catch (e: Exception) { null } }
                        ?: TimeZone.getDefault()
                    val fmt = SimpleDateFormat(
                        "HH:mm", Locale.getDefault())
                    fmt.timeZone = tz
                    Text(tr("Rain likely from") + " " +
                        fmt.format(Date(window.startMs)) +
                        " — " + tr("up to") + " " +
                        "${window.maxProbabilityPct}%",
                        color = theme.onSheet
                            .copy(alpha = .72f),
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier
                            .padding(top = 4.dp))
                }
                val fetchedFmt = SimpleDateFormat(
                    "HH:mm", Locale.getDefault())
                Text(tr("Last fetched") + " " +
                    fetchedFmt.format(Date(
                        state.cache!!.fetchedAtMs)) +
                    if (outlook.stale)
                        " · " + tr("over 3 hours old")
                    else "",
                    color = theme.onSheet
                        .copy(alpha = .65f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp))
                Text(tr(WEATHER_ATTRIBUTION_LINE),
                    color = theme.onSheet
                        .copy(alpha = .68f),
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 2.dp))
            } else if (!busy) {
                Text(tr(
                    if (plan is WeatherPlan.NoWeather &&
                        (plan as WeatherPlan.NoWeather)
                            .reason ==
                        WeatherNoWeatherReason
                            .FETCH_BACKOFF)
                        "Couldn't fetch weather just now — it will try again later, never in a loop."
                    else
                        "No forecast yet — it fetches when this page opens."),
                    color = theme.onSheet
                        .copy(alpha = .72f),
                    fontSize = 13.sp, lineHeight = 19.sp)
            }
        }
    }
}

// ----------------------------------------------------------------
// The For now card (v239, S-WEATHER-CARD / U5).
// ----------------------------------------------------------------

/** The card's place line: the chosen place's
 *  name, or the device-route label. Rendered
 *  only when a place exists (the NO_PLACE
 *  state has no place to name). */
@Composable
private fun WeatherCardPlaceText(
        model: WeatherCardModel) {
    val theme = LocalDuoTheme.current
    Text(
        if (model.placeIsDevice)
            tr("This device's location")
        else model.placeLabel ?: tr("Chosen place"),
        color = theme.onIsland.copy(alpha = .65f),
        fontSize = 12.sp,
        modifier = Modifier.padding(top = 4.dp))
}

/** v239 (U5): the weather card in the For now
 *  footer — the adapter's outlook as a capsule
 *  card, in the family's card shape (the
 *  CapsuleSolidSurface shell, the sparkle
 *  header, the purple Suggested border) beside
 *  the sibling producers in CapsuleIntentCard.
 *  It renders only under the adapter's terms:
 *  the plan admits the WEATHER type only while
 *  WeatherForNowState.candidateOn holds (toggle
 *  on, not dismissed), and the body is the
 *  pure model's verdict — an outlook with the
 *  attribution line directly under it, or the
 *  honest empty state. No fabricated outlook
 *  exists in this composable: NO_PLACE and
 *  NO_FORECAST render words, not weather. The
 *  ✕ hides the card for this process; the
 *  standing off switch is the Settings toggle. */
@Composable
fun WeatherForNowCard(prefs: Prefs) {
    if (!prefs.intentEngineEnabled ||
            !prefs.intentCapsuleEnabled ||
            prefs.intentPausedUntil >
                System.currentTimeMillis()) return
    if (!WeatherForNowState.enabled ||
            WeatherForNowState.hidden) return
    val theme = LocalDuoTheme.current
    val state = WeatherForNowState.adapterState
        ?: return
    val model = weatherCardModel(state,
        System.currentTimeMillis())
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
                        tr("Weather"),
                    color = theme.onIsland
                        .copy(alpha = .65f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f))
                TextButton(onClick = {
                    WeatherForNowState.hidden = true },
                    contentPadding = PaddingValues(
                        horizontal = 8.dp,
                        vertical = 4.dp)) {
                    Text("✕", color = theme.onIsland,
                        fontSize = 14.sp) }
            }
            when (model.content) {
                WeatherCardContent.NO_PLACE ->
                    Text(tr("No place chosen — choose one in Settings › Intent Engine, and the forecast will show here."),
                        color = theme.onIsland
                            .copy(alpha = .72f),
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier
                            .padding(top = 4.dp))
                WeatherCardContent.NO_FORECAST -> {
                    WeatherCardPlaceText(model)
                    Text(tr("No forecast yet — it is fetched while the capsule is open, and a failed fetch never retries in a loop."),
                        color = theme.onIsland
                            .copy(alpha = .72f),
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        modifier = Modifier
                            .padding(top = 4.dp))
                }
                WeatherCardContent.OUTLOOK -> {
                    WeatherCardPlaceText(model)
                    Text(tr(weatherConditionLabel(
                            model.condition!!)) +
                        " · " +
                        "${Math.round(
                            model.temperatureC!!)}°C",
                        color = theme.onIsland,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(top = 2.dp))
                    val detail = StringBuilder()
                    detail.append(tr("Feels like"))
                        .append(" ")
                        .append(Math.round(
                            model.apparentTemperatureC!!))
                        .append("°C")
                    if (model.temperatureMinC != null &&
                            model.temperatureMaxC !=
                                null) {
                        detail.append(" · ")
                            .append(Math.round(
                                model.temperatureMinC!!))
                            .append("–")
                            .append(Math.round(
                                model.temperatureMaxC!!))
                            .append("°C ")
                            .append(tr("today"))
                    }
                    Text(detail.toString(),
                        color = theme.onIsland
                            .copy(alpha = .65f),
                        fontSize = 13.sp,
                        lineHeight = 19.sp)
                    if (model.precipStartMs != null &&
                            model.precipMaxPct != null) {
                        val tz = model.precipZoneId
                            ?.let {
                                try {
                                    TimeZone.getTimeZone(it)
                                } catch (e: Exception) {
                                    null } }
                            ?: TimeZone.getDefault()
                        val fmt = SimpleDateFormat(
                            "HH:mm",
                            Locale.getDefault())
                        fmt.timeZone = tz
                        Text(tr("Rain likely from") +
                            " " + fmt.format(Date(
                                model.precipStartMs!!)) +
                            " — " + tr("up to") + " " +
                            "${model.precipMaxPct}%",
                            color = theme.onIsland
                                .copy(alpha = .65f),
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            modifier = Modifier
                                .padding(top = 2.dp))
                    }
                    val fetchedFmt = SimpleDateFormat(
                        "HH:mm", Locale.getDefault())
                    Text(tr("Last fetched") + " " +
                        fetchedFmt.format(Date(
                            model.fetchedAtMs!!)) +
                        if (model.stale)
                            " · " + tr("over 3 hours old")
                        else "",
                        color = theme.onIsland
                            .copy(alpha = .55f),
                        fontSize = 12.sp,
                        modifier = Modifier
                            .padding(top = 4.dp))
                    // The attribution sits directly
                    // under the outlook — the
                    // same-build rule, as on the
                    // settings surface.
                    Text(tr(WEATHER_ATTRIBUTION_LINE),
                        color = theme.onIsland
                            .copy(alpha = .6f),
                        fontSize = 12.sp,
                        modifier = Modifier
                            .padding(top = 2.dp))
                }
            }
        }
    }
}
