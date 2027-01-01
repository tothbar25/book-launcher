package com.walhsys.foldduo

import com.walhsys.bookcore.weather.WEATHER_ATTRIBUTION_LINE
import com.walhsys.bookcore.weather.WeatherCell
import com.walhsys.bookcore.weather.WeatherConditionClass
import com.walhsys.bookcore.weather.parseWeatherForecast
import com.walhsys.bookcore.weather.weatherOutlook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v239: two sections.
 *
 * S-WEATHER-CARD (U5) — the For now weather card,
 * escape-hatched out of v238. The card renders
 * only under the v238 adapter's terms, and these
 * tests execute the card's actual paths: the
 * candidacy gate (toggle off → no candidate, so
 * no card and no fetch; dismissed-for-visit →
 * no candidate), the plan (the WEATHER type
 * enters exactly once, at its fixed relevance),
 * and the pure content model (named place +
 * cached forecast → the outlook; no route taken
 * → the honest NO_PLACE empty state; a place
 * with nothing servable → NO_FORECAST — never a
 * fabricated outlook in any state).
 *
 * S-GLANCE-MIGRATION — the legacy glance weather
 * (Glance.kt: its own hand-built Open-Meteo URL
 * carrying PRECISE coordinates, a private WMO
 * table, a JSONObject parse, a baked-text cache)
 * onto WeatherCore: the core's cell door, the
 * core's pinned request, the core's fail-closed
 * parser, the core's condition classes. Parity
 * is pinned against the outlook the adapter
 * serves from the same observation, and source
 * pins prove the legacy path is removed, not
 * dual-run.
 */
class V239Test {

    // ---------- shared fixture (V238Test's) ----------

    private val forecastJson =
        """{"latitude":50.7,"longitude":-1.9,""" +
        """"utc_offset_seconds":0,""" +
        """"timezone":"Europe/London",""" +
        """"current":{"time":1767225600,""" +
        """"temperature_2m":9.0,""" +
        """"apparent_temperature":7.0,""" +
        """"weather_code":3},"hourly":{""" +
        """"time":[1767225600],""" +
        """"temperature_2m":[9.0],""" +
        """"apparent_temperature":[7.0],""" +
        """"precipitation_probability":[10],""" +
        """"weather_code":[3]}}"""

    private val fetchedAt = 1767225600000L

    private fun stateWithCache(): WeatherAdapterState {
        val cache = weatherCacheFromParts(
            forecastJson, "507,-19", fetchedAt)
        assertNotNull(cache)
        return WeatherAdapterState(
            placeName = "Poole, United Kingdom",
            placeIsDevice = false,
            place = WeatherCell(507, -19),
            cache = cache,
            lastAttemptAtMs = fetchedAt,
            lastAttemptFailed = false,
            lastSeenDayStartMs = 0L)
    }

    // ---------- S-WEATHER-CARD: the gate ----------

    @Test fun weatherCardGateIsTheToggle() {
        assertFalse(weatherCardCandidateOn(
            enabled = false, hidden = false))
        assertFalse(weatherCardCandidateOn(
            enabled = true, hidden = true))
        assertFalse(weatherCardCandidateOn(
            enabled = false, hidden = true))
        assertTrue(weatherCardCandidateOn(
            enabled = true, hidden = false))
    }

    @Test fun weatherCardAbsentFromPlanWhenOff() {
        // Toggle off → no candidate → the type is
        // not in the plan, whatever else is live.
        val plan = capsuleCardPlan(
            capsuleCardCandidates(
                appPickConfidence = 0.9,
                appPickDismissed = false,
                browsingVisits = 10,
                briefingEligible = true,
                placeCardTriggered = true,
                weatherOn = false))
        assertFalse(plan.contains(
            CapsuleCardType.WEATHER))
    }

    @Test fun weatherCardEntersPlanOnceWhenOn() {
        assertTrue(capsuleCardTypeHasProducer(
            CapsuleCardType.WEATHER))
        assertEquals(WEATHER_RELEVANCE,
            capsuleCardCandidates(
                appPickConfidence = null,
                appPickDismissed = false,
                browsingVisits = null,
                briefingEligible = false,
                weatherOn = true)
                .single().relevance, 0.0)
        // One card per type, ordered by relevance:
        // the place trigger (1.0) leads, weather
        // (0.6) follows, the app pick (0.3) last.
        val plan = capsuleCardPlan(
            capsuleCardCandidates(
                appPickConfidence = 0.3,
                appPickDismissed = false,
                browsingVisits = null,
                briefingEligible = false,
                placeCardTriggered = true,
                weatherOn = true))
        assertEquals(listOf(
            CapsuleCardType.WALLET_MOMENT,
            CapsuleCardType.WEATHER,
            CapsuleCardType.FOR_NOW), plan)
    }

    // ---------- S-WEATHER-CARD: the model ----------

    @Test fun weatherCardModelOutlookFromNamedPlace() {
        val model = weatherCardModel(
            stateWithCache(), fetchedAt)
        assertEquals(WeatherCardContent.OUTLOOK,
            model.content)
        assertEquals("Poole, United Kingdom",
            model.placeLabel)
        assertFalse(model.placeIsDevice)
        assertEquals(WeatherConditionClass.CLOUD,
            model.condition)
        assertEquals(9.0, model.temperatureC!!, 0.0)
        assertEquals(7.0,
            model.apparentTemperatureC!!, 0.0)
        assertEquals(9.0, model.temperatureMinC!!, 0.0)
        assertEquals(9.0, model.temperatureMaxC!!, 0.0)
        // 10% is below the core's window threshold:
        // no precip window is claimed.
        assertNull(model.precipStartMs)
        assertEquals(fetchedAt, model.fetchedAtMs)
        assertFalse(model.stale)
        // The attribution the card renders under
        // the outlook is the core's pinned line.
        assertEquals("Weather data by Open-Meteo.com",
            WEATHER_ATTRIBUTION_LINE)
    }

    @Test fun weatherCardModelNoRouteIsHonestEmpty() {
        // Weather on, but neither route taken:
        // the NO_PLACE state — and no weather
        // field is populated, so no outlook can
        // be rendered from it by mistake.
        val model = weatherCardModel(
            WeatherAdapterState(
                placeName = null, placeIsDevice = false,
                place = null, cache = null,
                lastAttemptAtMs = null,
                lastAttemptFailed = false,
                lastSeenDayStartMs = 0L),
            fetchedAt)
        assertEquals(WeatherCardContent.NO_PLACE,
            model.content)
        assertNull(model.condition)
        assertNull(model.temperatureC)
        assertNull(model.fetchedAtMs)
    }

    @Test fun weatherCardModelNoForecastStates() {
        // A place chosen, nothing fetched yet.
        val noCache = weatherCardModel(
            stateWithCache().copy(cache = null),
            fetchedAt)
        assertEquals(WeatherCardContent.NO_FORECAST,
            noCache.content)
        assertEquals("Poole, United Kingdom",
            noCache.placeLabel)
        // A cache aged past the core's serving
        // limit (24h) is no forecast either —
        // weatherOutlook's null is the verdict.
        val aged = weatherCardModel(stateWithCache(),
            fetchedAt + 25L * 60 * 60 * 1000)
        assertEquals(WeatherCardContent.NO_FORECAST,
            aged.content)
        assertNull(aged.temperatureC)
    }

    @Test fun weatherCardSourceGatesAndBranch() {
        // The card body gates on the probed state
        // (toggle + visit dismissal), and the
        // footer's when-branch renders it for the
        // WEATHER type.
        val adapter = mainSource("WeatherAdapter.kt")
        assertTrue(adapter.contains(
            "fun WeatherForNowCard(prefs: Prefs)"))
        assertTrue(adapter.contains(
            "if (!WeatherForNowState.enabled ||"))
        assertTrue(adapter.contains(
            "WeatherForNowState.hidden) return"))
        assertTrue(adapter.contains(
            "tr(WEATHER_ATTRIBUTION_LINE)"))
        val intentUi = mainSource("IntentUi.kt")
        assertTrue(intentUi.contains(
            "CapsuleCardType.WEATHER ->"))
        assertTrue(intentUi.contains(
            "WeatherForNowCard(prefs)"))
        assertTrue(intentUi.contains(
            "WeatherForNowState.candidateOn"))
    }

    // ---------- S-GLANCE-MIGRATION ----------

    @Test fun glanceInfoParityWithAdapterOutlook() {
        // The same observation, two surfaces: the
        // glance's WeatherInfo must carry the
        // outlook's current temperature (rounded
        // as the glance rounds) and the family's
        // label for the outlook's condition class.
        val obs = parseWeatherForecast(
            forecastJson, fetchedAt, WeatherCell(507, -19))
        assertNotNull(obs)
        val outlook = weatherOutlook(obs, fetchedAt)
        assertNotNull(outlook)
        val info = glanceWeatherInfoFromObservation(obs!!)
        assertEquals(
            Math.round(outlook!!.currentTemperatureC),
            info.tempC)
        assertEquals(weatherConditionLabel(
            outlook.currentCondition), info.labelKey)
        assertEquals("Cloudy", info.labelKey)
        assertEquals("cloud", info.glyph)
        assertEquals(9L, info.tempC)
    }

    @Test fun glanceGlyphForEveryClass() {
        assertEquals("sun", glanceWeatherGlyph(
            WeatherConditionClass.CLEAR))
        assertEquals("cloud", glanceWeatherGlyph(
            WeatherConditionClass.CLOUD))
        assertEquals("fog", glanceWeatherGlyph(
            WeatherConditionClass.FOG))
        assertEquals("rain", glanceWeatherGlyph(
            WeatherConditionClass.RAIN))
        assertEquals("snow", glanceWeatherGlyph(
            WeatherConditionClass.SNOW))
        assertEquals("storm", glanceWeatherGlyph(
            WeatherConditionClass.STORM))
        assertEquals("cloud", glanceWeatherGlyph(
            WeatherConditionClass.UNKNOWN))
    }

    @Test fun glanceLegacyFetchPathIsRemoved() {
        // Source pins: the glance's engine is the
        // core's — cell door, pinned request,
        // fail-closed parser — and the legacy
        // path (hand-built URL with the raw fix,
        // JSONObject parse, private WMO table,
        // precise-coordinate persistence) is
        // GONE, not dual-run.
        val src = mainSource("Glance.kt")
        assertTrue(src.contains(
            "weatherForecastRequest(cell)"))
        assertTrue(src.contains(
            "parseWeatherForecast(body,"))
        assertTrue(src.contains(
            "weatherCell(it.latitude, it.longitude)"))
        assertFalse("the hand-built forecast URL " +
            "survived", src.contains(
            "api.open-meteo.com/v1/forecast"))
        assertFalse("the JSONObject parse survived",
            src.contains("org.json.JSONObject"))
        assertFalse("the JSONObject parse survived",
            src.contains("JSONObject(body)"))
        assertFalse("the private WMO table survived",
            src.contains("fun weatherCondition("))
        assertFalse("precise coordinates are still " +
            "persisted", src.contains(
            "putFloat(\"weatherLat\""))
        assertFalse("precise coordinates are still " +
            "persisted", src.contains(
            "putFloat(\"weatherLon\""))
        // The cache the glance loads is the core
        // form, re-parsed fail-closed.
        assertTrue(src.contains(
            "weatherCacheFromParts(json,"))
    }

    private fun mainSource(name: String): String {
        val candidates = listOf(
            File("app/src/main/java/com/walhsys/" +
                "foldduo/$name"),
            File(System.getProperty("user.home") +
                "/workspace/fold-duo-v202/app/src/" +
                "main/java/com/walhsys/foldduo/$name"))
        val f = candidates.firstOrNull { it.exists() }
        assertNotNull("$name not found from the " +
            "test working dir", f)
        return f!!.readText()
    }
}
