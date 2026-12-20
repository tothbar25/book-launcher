package com.walhsys.foldduo

import android.content.Context
import android.content.Intent
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale

/**
 * v43 weather tap, redone from scratch (Barney: BBC Weather
 * location failed through v26-v42, "redo it completely";
 * AccuWeather allowed instead if easier).
 *
 * Why every BBC attempt was fragile: the tap depended on a
 * CHAIN — coordinates -> town name (Geocoder backend may be
 * absent) -> town lookup API -> GeoNames/BBC id -> BBC page —
 * and any silent link failure landed on the BBC home page /
 * UK summary. No chain here. The link is built directly and
 * deterministically from the coarse coordinates Boo(k)
 * already has, in one step, with nothing to resolve:
 *
 *  - UK coordinates: Met Office forecast by GEOHASH.
 *    weather.metoffice.gov.uk/forecast/<geohash> redirects
 *    to the nearest forecast location (verified live from
 *    the build VM 17 Dec 2026: Poole's geohash gcn8dbsp
 *    redirects to the Poole forecast). Direct forecast
 *    page, no town name, no API, no id lookup.
 *  - Elsewhere: AccuWeather location search by rounded
 *    coordinates (search-locations?query=<lat>,<lon>),
 *    which AccuWeather's own search accepts; the
 *    AccuWeather app gets first refusal via app-link.
 *
 * Coordinates are rounded before they leave the phone
 * (3dp / geohash for the Met Office, 2dp ~1km for
 * AccuWeather) and only in the link the user tapped to
 * open — disclosed in PRIVACY_POLICY.md. The old
 * Open-Meteo geocoding + BigDataCloud endpoints are gone.
 *
 * Diagnostic (Barney could never see what the tap had
 * resolved): every tap logs town/provider/link id under
 * BooKWeather and stores a one-line summary shown in
 * Settings -> Home -> Weather under the clock. The town
 * name is best-effort decoration for that line only — it
 * never gates the link.
 */
data class WeatherLinkTarget(val provider: String,
                             val url: String,
                             val linkId: String)

/** Standard geohash encoding. Pure for tests. */
fun geohash(latitude: Double, longitude: Double,
            precision: Int = 8): String {
    val alphabet = "0123456789bcdefghjkmnpqrstuvwxyz"
    var latLo = -90.0; var latHi = 90.0
    var lonLo = -180.0; var lonHi = 180.0
    val out = StringBuilder()
    var bits = 0; var ch = 0; var even = true
    val lat = latitude.coerceIn(-90.0, 90.0)
    val lon = longitude.coerceIn(-180.0, 180.0)
    while (out.length < precision) {
        if (even) {
            val mid = (lonLo + lonHi) / 2
            if (lon >= mid) { ch = (ch shl 1) or 1; lonLo = mid }
            else { ch = ch shl 1; lonHi = mid }
        } else {
            val mid = (latLo + latHi) / 2
            if (lat >= mid) { ch = (ch shl 1) or 1; latLo = mid }
            else { ch = ch shl 1; latHi = mid }
        }
        even = !even
        if (++bits == 5) {
            out.append(alphabet[ch]); bits = 0; ch = 0
        }
    }
    return out.toString()
}

private fun rounded(value: Double, places: Int): Double {
    val factor = Math.pow(10.0, places.toDouble())
    return Math.round(value * factor) / factor
}

/** Rough UK bounding box (incl. NI + islands). Outside it
 *  the Met Office has no forecast, so AccuWeather. */
fun isUkCoordinates(latitude: Double, longitude: Double): Boolean =
    latitude in 49.0..61.5 && longitude in -8.7..2.0

fun accuWeatherSearchUrl(latitude: Double,
                         longitude: Double): String {
    val lat = String.format(Locale.UK, "%.2f",
        rounded(latitude, 2))
    val lon = String.format(Locale.UK, "%.2f",
        rounded(longitude, 2))
    return "https://www.accuweather.com/en/search-locations" +
        "?query=" + java.net.URLEncoder.encode(
            "$lat,$lon", "UTF-8").replace("+", "%20")
}

/** The one-step link for coarse coordinates. Pure. */
fun weatherLinkFor(latitude: Double,
                   longitude: Double): WeatherLinkTarget =
    if (isUkCoordinates(latitude, longitude)) {
        val hash = geohash(rounded(latitude, 3),
            rounded(longitude, 3), precision = 8)
        WeatherLinkTarget("Met Office",
            "https://weather.metoffice.gov.uk/forecast/$hash",
            hash)
    } else {
        WeatherLinkTarget("AccuWeather",
            accuWeatherSearchUrl(latitude, longitude),
            String.format(Locale.UK, "%.2f,%.2f",
                rounded(latitude, 2), rounded(longitude, 2)))
    }

/** Last weather-tap diagnostic, shown in Settings so
 *  Barney can see exactly what resolved (town, provider,
 *  link id) without logcat. Persisted across restarts. */
object WeatherLinkDiagnostic {
    var text by mutableStateOf<String?>(null)
    fun load(context: Context): String? {
        if (text == null) text = context
            .getSharedPreferences("foldduo", Context.MODE_PRIVATE)
            .getString("weatherLinkDiagnosticV43", null)
        return text
    }
    fun record(context: Context, value: String) {
        text = value
        context.getSharedPreferences("foldduo",
            Context.MODE_PRIVATE).edit()
            .putString("weatherLinkDiagnosticV43", value).apply()
        Log.i("BooKWeather", "weather tap: $value")
    }
}

/** Best-effort town for the diagnostic line only. Never
 *  blocks the link: 1.5s cap, failure = no town shown. */
private suspend fun diagnosticTown(context: Context,
                                   latitude: Double,
                                   longitude: Double): String? =
    try {
        withTimeoutOrNull(1_500L) {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                val address = Geocoder(context, Locale.UK)
                    .getFromLocation(latitude, longitude, 1)
                    ?.firstOrNull()
                address?.locality ?: address?.subAdminArea
                    ?: address?.adminArea
            }
        }?.takeIf { it.isNotBlank() }
    } catch (e: Throwable) { null }

private fun lastKnownCoords(context: Context):
        Pair<Double, Double>? = try {
    val lm = context.getSystemService(
        Context.LOCATION_SERVICE) as LocationManager
    listOf(LocationManager.NETWORK_PROVIDER,
        LocationManager.GPS_PROVIDER,
        LocationManager.PASSIVE_PROVIDER)
        .firstNotNullOfOrNull { provider ->
            try { lm.getLastKnownLocation(provider) }
            catch (e: Exception) { null }
        }?.let { it.latitude to it.longitude }
} catch (e: Exception) { null }

/** Weather tap. [cachedLat]/[cachedLon] are the coarse
 *  coordinates the forecast line already fetched with;
 *  fresh last-known is the fallback. No resolution chain:
 *  coords -> link -> open. */
suspend fun openWeatherLink(context: Context,
                            cachedLat: Double?,
                            cachedLon: Double?) {
    val coords = if (cachedLat != null && cachedLon != null)
        cachedLat to cachedLon
        else withContext(Dispatchers.IO) {
            lastKnownCoords(context) }
    val candidates = mutableListOf<Intent>()
    if (coords != null) {
        val (lat, lon) = coords
        val target = weatherLinkFor(lat, lon)
        val town = coroutineScope {
            async { diagnosticTown(context, lat, lon) }.await()
        }
        WeatherLinkDiagnostic.record(context,
            listOfNotNull(town, target.provider,
                target.linkId).joinToString(" · "))
        val page = Uri.parse(target.url)
        if (target.provider == "AccuWeather")
            candidates += Intent(Intent.ACTION_VIEW, page)
                .setPackage("com.accuweather.android")
        candidates += Intent(Intent.ACTION_VIEW, page)
    } else {
        WeatherLinkDiagnostic.record(context,
            "No location yet — opened weather app/home")
        context.packageManager
            .getLaunchIntentForPackage("com.accuweather.android")
            ?.let { candidates += it }
        candidates += Intent(Intent.ACTION_MAIN)
            .addCategory("android.intent.category.APP_WEATHER")
        for (pkg in listOf("com.samsung.android.weather",
            "com.google.android.apps.weather")) {
            context.packageManager
                .getLaunchIntentForPackage(pkg)
                ?.let { candidates += it }
        }
        candidates += Intent(Intent.ACTION_VIEW,
            Uri.parse("https://www.accuweather.com/"))
    }
    for (intent in candidates) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try { context.startActivity(intent); return }
        catch (e: Exception) { }
    }
    Log.w("BooKWeather", "weather tap: no candidate opened")
}
