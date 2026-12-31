package com.walhsys.foldduo

import android.app.PendingIntent
import com.walhsys.bookcore.BookCore
import com.walhsys.bookcore.weather.WEATHER_ENABLED_KEY
import com.walhsys.bookcore.weather.WEATHER_SOURCE_DEFAULT_ENABLED
import com.walhsys.bookcore.weather.WeatherCell
import com.walhsys.bookcore.weather.WeatherConditionClass
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.ZoneId

/**
 * v238: three sections, three pin groups.
 *
 * S-GEO-REMOVE — the rig convicted v237's remove
 * path: on Android S+ the lookup PendingIntent in
 * the reconcile remove branch (and in
 * unregisterAll, same construction) was built with
 * FLAG_NO_CREATE alone, and the S+ mutability
 * requirement applies to the creation call itself,
 * NO_CREATE lookups included — every remove threw,
 * the outcome line read ok=false, and the
 * persisted set never followed desired to 0. These
 * tests execute the exact constructions the
 * shipping code now uses (the helpers in
 * PlaceCardGeofence.kt) and pin the identity
 * argument: the remove lookup differs from the
 * registration only by an extra, and extras are
 * not part of PendingIntent identity
 * (Intent.filterEquals: component / action /
 * data / type / categories + requestCode) — so
 * matching the creation mutability retrieves the
 * SAME record, while FLAG_IMMUTABLE would risk a
 * null lookup the old code read as "removed",
 * silently leaving the platform alert live.
 *
 * S-CORE-0200 — the version + weather-toggle
 * contract pins against the landed core.
 *
 * S-WEATHER-ADAPTER — the adapter's pure helpers:
 * cell persistence round-trip and fail-closed
 * rejection, cache reconstruction through the
 * core's parser (tamper / wrong-cell refusal),
 * day-start + first-use arithmetic, and the
 * condition labels (incl. the "Clear sky"
 * non-collision with the dictionary's verb).
 */
class V238Test {

    // ---------- S-GEO-REMOVE ----------

    @Test fun geoRemoveFlagsCarryNoCreate() {
        assertTrue(placeCardRemovalFlags() and
            PendingIntent.FLAG_NO_CREATE != 0)
    }

    @Test fun geoRemoveFlagsNeverRewriteOrCancel() {
        // The remove side looks a record UP; it
        // must never update or cancel-and-recreate
        // one — either flag would change the very
        // record it is trying to find.
        assertTrue(placeCardRemovalFlags() and
            PendingIntent.FLAG_UPDATE_CURRENT == 0)
        assertTrue(placeCardRemovalFlags() and
            PendingIntent.FLAG_CANCEL_CURRENT == 0)
    }

    @Test fun geoRemoveMutabilityMatchesRegistration() {
        val mask = PendingIntent.FLAG_MUTABLE or
            PendingIntent.FLAG_IMMUTABLE
        assertEquals(
            placeCardRegistrationFlags() and mask,
            placeCardRemovalFlags() and mask)
        // And the shared mutability is MUTABLE —
        // the registration the platform holds was
        // created mutable (v236), so the lookup
        // must ask for it the same way.
        assertTrue(placeCardRemovalFlags() and
            PendingIntent.FLAG_MUTABLE != 0)
        assertTrue(placeCardRegistrationFlags() and
            PendingIntent.FLAG_UPDATE_CURRENT != 0)
    }

    @Test fun geoRequestCodeDerivationIsOneFunction() {
        // Both sides of the geofence derive the
        // requestCode through the one helper, and
        // the helper is the derivation the shipped
        // registrations already used (the id's own
        // hash) — so alerts registered by earlier
        // builds are found by this build's removes.
        for (id in listOf("tesco-poole", "asda-1",
                "place/with spaces", "ünïcode-ß",
                "x".repeat(64))) {
            assertEquals(id.hashCode(),
                placeCardTriggerRequestCode(id))
        }
    }

    @Test fun geoRemoveSitesUseTheHelpers() {
        // Source pin (the V237Test idiom): both
        // remove sites and the registration build
        // their PendingIntents through the helpers —
        // no inline derivation survives anywhere in
        // the file.
        val src = geofenceSource()
        assertTrue(src.contains(
            "PendingIntent.FLAG_NO_CREATE or"))
        assertTrue(src.split(
            "placeCardRemovalFlags()").size - 1 >= 3)
        // 1 definition + reconcile branch +
        // unregisterAll.
        assertTrue(src.split(
            "placeCardTriggerRequestCode(").size - 1
            >= 4)
        // 1 definition + triggerIntent + both
        // remove sites.
        assertFalse("an inline NO_CREATE call " +
            "survived", src.contains(
            "PendingIntent.FLAG_NO_CREATE)"))
        assertFalse("an inline requestCode " +
            "derivation survived", src.contains(
            "recordId.hashCode(), intent"))
        assertFalse("an inline requestCode " +
            "derivation survived", src.contains(
            "id.hashCode(), intent"))
    }

    // ---------- S-CORE-0200 ----------

    @Test fun coreVersionIs0200() {
        assertEquals("0.20.0", BookCore.VERSION)
    }

    @Test fun weatherToggleContractMatchesCore() {
        // The Prefs toggle's literal key + default
        // (MainActivity) are the core's contract —
        // pinned here so a drift on either side is
        // a test failure, not a silent fork. The
        // default is OFF: the hard term of the
        // weather source.
        assertEquals("weatherEnabled",
            WEATHER_ENABLED_KEY)
        assertFalse(WEATHER_SOURCE_DEFAULT_ENABLED)
    }

    // ---------- S-WEATHER-ADAPTER ----------

    @Test fun weatherCellTextRoundTrips() {
        for (cell in listOf(WeatherCell(507, -19),
                WeatherCell(0, 0),
                WeatherCell(-335, 1512),
                WeatherCell(900, -1800))) {
            assertEquals(cell,
                weatherCellFromText(weatherCellText(cell)))
        }
        assertEquals("507,-19",
            weatherCellText(WeatherCell(507, -19)))
    }

    @Test fun weatherCellFromTextFailsClosed() {
        assertNull(weatherCellFromText(null))
        assertNull(weatherCellFromText(""))
        assertNull(weatherCellFromText("abc"))
        assertNull(weatherCellFromText("507"))
        assertNull(weatherCellFromText("507,-19,3"))
        // Precise coordinates are NOT a cell —
        // the persisted form is integer tenths,
        // and a float text must never parse as one.
        assertNull(weatherCellFromText("50.7,-1.9"))
        assertNull(weatherCellFromText("901,0"))
        assertNull(weatherCellFromText("0,-1801"))
    }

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

    @Test fun weatherCacheRebuildsThroughCoreParser() {
        val cache = weatherCacheFromParts(
            forecastJson, "507,-19", 1767225600000L)
        assertNotNull(cache)
        assertEquals(WeatherCell(507, -19),
            cache!!.place)
        assertEquals(1767225600000L, cache.fetchedAtMs)
    }

    @Test fun weatherCacheRefusesTamperAndWrongCell() {
        // A body character changed inside the JSON
        // (the V157 lesson: tamper the payload, not
        // a check digit) — the parser refuses.
        val tampered = forecastJson.replace(
            "\"temperature_2m\":9.0",
            "\"temperature_2m\":\"hot\"")
        assertNull(weatherCacheFromParts(
            tampered, "507,-19", 1767225600000L))
        // A genuine forecast for a DIFFERENT cell
        // than it was fetched for: refused by the
        // expected-cell guard.
        assertNull(weatherCacheFromParts(
            forecastJson, "510,-19", 1767225600000L))
        assertNull(weatherCacheFromParts(
            null, "507,-19", 1767225600000L))
        assertNull(weatherCacheFromParts(
            forecastJson, null, 1767225600000L))
        assertNull(weatherCacheFromParts(
            forecastJson, "507,-19", 0L))
    }

    @Test fun weatherDayStartAndFirstUse() {
        val utc = ZoneId.of("UTC")
        // 2026-06-15T11:45Z starts at its midnight.
        assertEquals(1781481600000L,
            weatherLocalDayStartMs(1781523900000L, utc))
        assertTrue(weatherIsFirstUseOfDay(
            1781481600000L, 1781395200000L))
        assertFalse(weatherIsFirstUseOfDay(
            1781481600000L, 1781481600000L))
        assertFalse(weatherIsFirstUseOfDay(
            1781481600000L, 1781568000000L))
    }

    @Test fun weatherConditionLabels() {
        assertEquals("Clear sky", weatherConditionLabel(
            WeatherConditionClass.CLEAR))
        assertEquals("Cloudy", weatherConditionLabel(
            WeatherConditionClass.CLOUD))
        assertEquals("Fog", weatherConditionLabel(
            WeatherConditionClass.FOG))
        assertEquals("Rain", weatherConditionLabel(
            WeatherConditionClass.RAIN))
        assertEquals("Snow", weatherConditionLabel(
            WeatherConditionClass.SNOW))
        assertEquals("Thunderstorm",
            weatherConditionLabel(
                WeatherConditionClass.STORM))
        assertEquals("Weather", weatherConditionLabel(
            WeatherConditionClass.UNKNOWN))
    }

    private fun geofenceSource(): String {
        val candidates = listOf(
            File("app/src/main/java/com/walhsys/" +
                "foldduo/PlaceCardGeofence.kt"),
            File(System.getProperty("user.home") +
                "/workspace/fold-duo-v202/app/src/" +
                "main/java/com/walhsys/foldduo/" +
                "PlaceCardGeofence.kt"))
        val f = candidates.firstOrNull { it.exists() }
        assertNotNull("PlaceCardGeofence.kt not " +
            "found from the test working dir", f)
        return f!!.readText()
    }
}
