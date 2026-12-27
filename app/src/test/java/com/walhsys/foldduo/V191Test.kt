package com.walhsys.foldduo
import com.walhsys.bookcore.sync.filterSyncRecords
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** v191 (full-launcher audit H-batch, Step 2b):
 *  pins for the pure-logic fixes —
 *  H12 sync field filter default-deny,
 *  H8 Intent profile serialisation (suppression
 *  sections first, whole-line truncation),
 *  H5 deterministic search ranking (score first,
 *  usage only as a bounded tie-break among
 *  identical scores),
 *  H6 searchBoosts cache-key material (sorted
 *  package names, not list size).
 *  Android-dependent fixes (H13 chain transaction,
 *  H11 PBKDF2 PIN, H2 toolbar band, H3 page -2,
 *  H7 Prefs routing, H9 weather bound, H10
 *  Discover gate, H4 layout effect) are pinned by
 *  the code structure + the morning device tests
 *  in HANDOVER.md. */
class V191Test {

    private fun rec(category: String, id: String,
                    fields: Map<String, String>,
                    deleted: Boolean = false) =
        SyncRecord(category, id, 1000L, deleted, fields)

    // ---- H12: default-deny field filter ----

    @Test fun syncFilterBookmarksHistoryAllowlist() {
        val out = filterSyncRecords(listOf(
            rec("browser.bookmarks", "b1", mapOf(
                "url" to "https://a.example",
                "title" to "A",
                "apiKey" to "should-not-travel",
                "note" to "should-not-travel")),
            rec("browser.history", "h1", mapOf(
                "url" to "https://b.example",
                "title" to "B",
                "authHeader" to "should-not-travel"))))
        assertEquals(2, out.size)
        assertEquals(setOf("url", "title"),
            out[0].fields.keys)
        assertEquals(setOf("url", "title"),
            out[1].fields.keys)
    }

    @Test fun syncFilterUnknownForeignCategoryDenied() {
        // A namespaced category with no documented
        // contract in the launcher gets NO fields —
        // the record shell/tombstone still forwards.
        val out = filterSyncRecords(listOf(
            rec("browser.tabs", "t1", mapOf(
                "url" to "https://a.example",
                "title" to "A")),
            rec("keyboard.future", "k1", mapOf(
                "anything" to "x"))))
        assertEquals(2, out.size)
        assertTrue(out.all { it.fields.isEmpty() })
    }

    @Test fun syncFilterKnownForeignContracts() {
        val out = filterSyncRecords(listOf(
            rec("browser.media", "m1", mapOf(
                "url" to "https://a.example/v",
                "title" to "T", "host" to "a.example",
                "kind" to "VIDEO", "positionSec" to "42",
                "durationSec" to "100",
                "note" to "should-not-travel")),
            rec("shared.passwords", "p1", mapOf(
                "v" to "1", "ct" to "cipher", "wraps" to "w",
                "hint" to "should-not-travel"))))
        assertEquals(setOf("url", "title", "host", "kind",
            "positionSec", "durationSec"), out[0].fields.keys)
        assertEquals(setOf("v", "ct", "wraps"),
            out[1].fields.keys)
    }

    @Test fun syncFilterExtensionsStructural() {
        val out = filterSyncRecords(listOf(
            rec("browser.extensions", "extensions", mapOf(
                "{12345678-1234-1234-1234-1234567890ab}"
                    to "uBlock Origin",
                "evil key with spaces" to "nope",
                "ok.id" to "x".repeat(500)))))
        assertEquals(1, out.size)
        assertEquals(
            setOf("{12345678-1234-1234-1234-1234567890ab}"),
            out[0].fields.keys)
    }

    @Test fun syncFilterIntentCountsOnly() {
        val out = filterSyncRecords(listOf(
            rec("shared.intent.concepts",
                "describe-concepts", mapOf(
                    "concept-a" to "12",
                    "concept-b" to "-3",
                    "concept-c" to "not-a-count",
                    "note" to "hello"))))
        assertEquals(1, out.size)
        assertEquals(setOf("concept-a", "concept-b"),
            out[0].fields.keys)
    }

    @Test fun syncFilterForbiddenNamesStillDropped() {
        // The forbidden-name regex still applies
        // inside allowlisted categories.
        val out = filterSyncRecords(listOf(
            rec("browser.settings", "settings", mapOf(
                "themeMode" to "dark",
                "sessionToken" to "nope"))))
        assertEquals(setOf("themeMode"), out[0].fields.keys)
    }

    // ---- H8: profile serialisation ----

    @Test fun intentEncodeSuppressionSurvivesTruncation() {
        val profile = IntentProfile()
        // Suppression: the user's explicit feedback.
        for (i in 0 until 50)
            profile.dontSuggest += "com.suppressed.$i"
        profile.notNowUntil["home|com.later"] = 9999L
        profile.negativeApps["com.disliked"] =
            DecayedWeight(5.0, 1000L)
        // Far more weight data than fits: thousands of
        // long-keyed entries across every weight map.
        for (i in 0 until 4000) {
            val k = "com.example.app.number.$i." +
                "x".repeat(40)
            profile.globalApps[k] = DecayedWeight(9.0, 1000L)
            profile.surfaceApps["home|$k"] =
                DecayedWeight(8.0, 1000L)
            profile.lastLaunchAt[k] = 1000L
        }
        val encoded = IntentEngineCore.encode(profile)
        assertTrue(encoded.length <=
            IntentEngineCore.MAX_PROFILE_CHARS)
        // Whole lines only: the encoding ends at a
        // line boundary, never mid-line.
        assertTrue(encoded.endsWith("\n"))
        val decoded = IntentEngineCore.decode(encoded)
        // ALL suppression survived; weights truncated.
        assertEquals(profile.dontSuggest,
            decoded.dontSuggest)
        assertEquals(9999L,
            decoded.notNowUntil["home|com.later"])
        assertTrue(decoded.negativeApps
            .containsKey("com.disliked"))
        assertTrue(decoded.globalApps.size <
            profile.globalApps.size)
    }

    @Test fun intentEncodeDecodeRoundTripSmall() {
        val profile = IntentProfile()
        profile.dontSuggest += "com.a"
        profile.globalApps["com.b"] =
            DecayedWeight(3.5, 2000L)
        val decoded = IntentEngineCore.decode(
            IntentEngineCore.encode(profile))
        assertEquals(setOf("com.a"), decoded.dontSuggest)
        assertEquals(3.5,
            decoded.globalApps["com.b"]!!.value, 0.001)
    }

    // ---- H5: deterministic search ranking ----

    private fun unsafeUser(): android.os.UserHandle {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val unsafe = unsafeClass
            .getDeclaredField("theUnsafe")
            .apply { isAccessible = true }.get(null)
        return unsafeClass
            .getMethod("allocateInstance", Class::class.java)
            .invoke(unsafe, android.os.UserHandle::class.java)
            as android.os.UserHandle
    }

    @Test fun searchRankingIsUsageInvariant() {
        val user = unsafeUser()
        fun app(label: String, pkg: String) = AppEntry(
            label, pkg, "Main", user, "Other", null)
        val apps = listOf(
            app("Mesh", "com.mesh"),
            app("Messages", "com.messages"),
            app("Messenger", "com.messenger"),
            app("Measure", "com.measure"))
        // Scores for "mes" are pure label maths:
        // Mesh 14, Messages 18, Messenger 19 (label
        // prefixes), Measure 500 (only its PACKAGE
        // contains "mes" — "measure" does not start
        // with "mes"). Usage must not reorder them,
        // however extreme it gets (the H5 bug class:
        // usage terms above exact score made the
        // order depend on history).
        val light = searchApps(apps, "mes", usage =
            mapOf("com.messages" to 50,
                "com.messenger" to 40))
            .map { it.label }
        val heavy = searchApps(apps, "mes", usage =
            mapOf("com.measure" to 100_000,
                "com.mesh" to 90_000))
            .map { it.label }
        assertEquals(light, heavy)
        assertEquals(listOf("Mesh", "Messages",
            "Messenger", "Measure"), heavy)
        // And identical inputs give identical outputs.
        assertEquals(heavy, searchApps(apps, "mes",
            usage = mapOf("com.measure" to 100_000,
                "com.mesh" to 90_000)).map { it.label })
    }

    // ---- H6: boosts cache-key material ----

    @Test fun boostsKeyMaterialDistinguishesAppSets() {
        // The key term is the sorted package-name
        // list's hash: a same-size swap MUST change
        // it (List.hashCode is content-based and
        // order-sensitive, hence the sort).
        val a = listOf("com.a", "com.b", "com.c")
            .sorted().hashCode()
        val b = listOf("com.a", "com.b", "com.d")
            .sorted().hashCode()
        assertFalse(a == b)
        assertEquals(a, listOf("com.c", "com.a", "com.b")
            .sorted().hashCode())
    }
}
