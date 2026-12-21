package com.walhsys.foldduo

import org.junit.Assert.*
import org.junit.Test

class IntentEngineTest {
    private val now = 1_800_000_000_000L
    private fun ctx(surface: IntentSurface = IntentSurface.COVER,
                    bucket: IntentTimeBucket =
                        IntentTimeBucket.MORNING,
                    weekend: Boolean = false,
                    at: Long = now) =
        IntentContext(surface, bucket, weekend, nowMs = at)
    private fun candidate(pkg: String, category: String = "Tools") =
        IntentCandidate(pkg, pkg, category)

    @Test fun surfaceHabitsStaySeparate() {
        val profile = IntentProfile()
        repeat(8) {
            IntentEngineCore.recordLaunch(profile, "cover.app",
                "Tools", ctx(IntentSurface.COVER,
                    at = now + it * 60_000L))
            IntentEngineCore.recordLaunch(profile, "inner.app",
                "Tools", ctx(IntentSurface.INNER_BOOK,
                    at = now + it * 60_000L + 30_000L))
        }
        val cover = IntentEngineCore.rank(
            listOf(candidate("cover.app"),
                candidate("inner.app")), profile,
            ctx(IntentSurface.COVER, at = now + 3600_000L))
        val inner = IntentEngineCore.rank(
            listOf(candidate("cover.app"),
                candidate("inner.app")), profile,
            ctx(IntentSurface.INNER_BOOK, at = now + 3600_000L))
        assertEquals("cover.app", cover.first().packageName)
        assertEquals("inner.app", inner.first().packageName)
        assertEquals(IntentReason.SURFACE, cover.first().reason)
    }

    @Test fun timeAndTransitionDriveRanking() {
        val profile = IntentProfile()
        repeat(6) { i ->
            val at = now + i * 24 * 3600_000L
            IntentEngineCore.recordLaunch(profile, "bank.app",
                "Finance", ctx(at = at))
            IntentEngineCore.recordLaunch(profile, "calc.app",
                "Tools", ctx(at = at + 5 * 60_000L))
            IntentEngineCore.recordLaunch(profile, "news.app",
                "Media", ctx(bucket = IntentTimeBucket.EVENING,
                    at = at + 12 * 3600_000L))
        }
        val afterBank = IntentEngineCore.rank(
            listOf(candidate("calc.app"),
                candidate("news.app", "Media")), profile,
            ctx(at = now + 7 * 24 * 3600_000L)
                .copy(previousPackage = "bank.app"))
        assertEquals("calc.app", afterBank.first().packageName)
        assertEquals(IntentReason.TRANSITION,
            afterBank.first().reason)
        assertEquals("bank.app", afterBank.first().reasonArg)
    }

    @Test fun decayReducesOldEvidence() {
        val profile = IntentProfile()
        repeat(10) {
            IntentEngineCore.recordLaunch(profile, "old.app",
                "Tools", ctx(at = now + it * 60_000L))
        }
        val fresh = IntentEngineCore.rank(
            listOf(candidate("old.app")), profile,
            ctx(at = now + 3600_000L)).first()
        val stale = IntentEngineCore.rank(
            listOf(candidate("old.app")), profile,
            ctx(at = now + 180L * 24 * 3600_000L)).first()
        assertTrue(fresh.score > stale.score)
        assertTrue(fresh.confidence > stale.confidence)
    }

    @Test fun feedbackSuppressesAndAllowAgainRestores() {
        val profile = IntentProfile()
        repeat(5) {
            IntentEngineCore.recordLaunch(profile, "a.app",
                "Tools", ctx(at = now + it * 60_000L))
        }
        IntentEngineCore.applyFeedback(profile, "a.app",
            IntentFeedback.NOT_NOW, IntentSurface.COVER, now)
        assertTrue(IntentEngineCore.rank(
            listOf(candidate("a.app")), profile, ctx()).isEmpty())
        // Not-now is surface-specific.
        assertEquals(1, IntentEngineCore.rank(
            listOf(candidate("a.app")), profile,
            ctx(IntentSurface.INNER_BOOK)).size)
        IntentEngineCore.applyFeedback(profile, "a.app",
            IntentFeedback.DONT_SUGGEST,
            IntentSurface.INNER_BOOK, now)
        assertTrue(IntentEngineCore.rank(
            listOf(candidate("a.app")), profile,
            ctx(IntentSurface.INNER_BOOK)).isEmpty())
        IntentEngineCore.applyFeedback(profile, "a.app",
            IntentFeedback.ALLOW_AGAIN,
            IntentSurface.COVER, now)
        assertEquals(1, IntentEngineCore.rank(
            listOf(candidate("a.app")), profile, ctx()).size)
    }

    @Test fun forgetRemovesOnlyThatApp() {
        val profile = IntentProfile()
        IntentEngineCore.recordLaunch(profile, "a.app",
            "Tools", ctx())
        IntentEngineCore.recordLaunch(profile, "b.app",
            "Tools", ctx(at = now + 60_000L))
        IntentEngineCore.applyFeedback(profile, "a.app",
            IntentFeedback.FORGET, IntentSurface.COVER, now)
        assertFalse(profile.globalApps.containsKey("a.app"))
        assertTrue(profile.globalApps.containsKey("b.app"))
        assertTrue(profile.transitions.keys.none {
            it.contains("a.app") })
    }

    @Test fun seedIsBoundedAndOneTime() {
        val profile = IntentProfile()
        IntentEngineCore.seed(profile,
            mapOf("a.app" to 10_000, "b.app" to 2),
            mapOf("a.app@8" to 500), now)
        assertTrue((profile.globalApps["a.app"]?.value ?: 99.0) <= 6.0)
        val seededAt = profile.seededAtMs
        IntentEngineCore.seed(profile,
            mapOf("c.app" to 100), emptyMap(), now + 1000L)
        assertEquals(seededAt, profile.seededAtMs)
        assertFalse(profile.globalApps.containsKey("c.app"))
    }

    @Test fun serialisationRoundTripAndCorruption() {
        val profile = IntentProfile()
        IntentEngineCore.recordLaunch(profile, "bank.app",
            "Finance", ctx())
        IntentEngineCore.recordLaunch(profile, "calc.app",
            "Tools", ctx(at = now + 60_000L))
        IntentEngineCore.applyFeedback(profile, "news.app",
            IntentFeedback.DONT_SUGGEST,
            IntentSurface.COVER, now)
        val decoded = IntentEngineCore.decode(
            IntentEngineCore.encode(profile))
        assertEquals(profile.signalCount, decoded.signalCount)
        assertTrue(decoded.globalApps.containsKey("calc.app"))
        assertTrue(decoded.transitions.keys.any {
            it == "bank.app|calc.app" })
        assertTrue("news.app" in decoded.dontSuggest)
        assertTrue(IntentEngineCore.decode("not a profile")
            .isEmpty())
        assertTrue(IntentEngineCore.decode(
            "book-intent\t99\t0\t0\t\t0").isEmpty())
        assertTrue(IntentEngineCore.decode(
            "x".repeat(IntentEngineCore.MAX_PROFILE_CHARS + 1))
            .isEmpty())
    }

    @Test fun pruningBoundsAndDropsUninstalled() {
        val profile = IntentProfile()
        for (i in 0 until 400) {
            profile.globalApps["app$i"] =
                DecayedWeight(1.0 + i / 100.0, now)
        }
        IntentEngineCore.prune(profile, now,
            (0 until 50).map { "app$it" }.toSet())
        assertTrue(profile.globalApps.size <= 50)
        assertTrue(profile.globalApps.keys.all {
            it.removePrefix("app").toInt() < 50 })
    }

    @Test fun excludedAndDuplicateCandidatesNeverRank() {
        val profile = IntentProfile()
        val ranked = IntentEngineCore.rank(
            listOf(candidate("pinned.app"),
                candidate("a.app"), candidate("a.app")),
            profile, ctx(),
            excludedPackages = setOf("pinned.app"))
        assertEquals(listOf("a.app"),
            ranked.map { it.packageName })
        assertTrue(ranked.first().confidence <
            IntentSensitivity.BALANCED.confidenceFloor)
    }

    @Test fun backupNeverExportsIntentLearning() {
        assertFalse(backupKeyAllowed("intentProfileV132"))
        assertFalse(backupKeyAllowed("intentPausedUntil"))
        assertFalse(backupKeyAllowed("intentProfileFuture"))
        assertTrue(backupKeyAllowed("intentEngineEnabled"))
        assertTrue(backupKeyAllowed("intentSensitivity"))
        val encoded = encodeBackup(mapOf(
            "intentProfileV132" to "secret-profile",
            "intentEngineEnabled" to false), 138, now)
        assertFalse(encoded.contains("secret-profile"))
        assertTrue(encoded.contains("intentEngineEnabled"))
        val decoded = decodeBackup(
            """{"app":"book-launcher","format":1,"versionCode":138,"exportedAt":1,"prefs":{"intentProfileV132":{"t":"s","v":"crafted"},"intentShowReasons":{"t":"b","v":false}}}""")
        assertNotNull(decoded)
        assertFalse(decoded!!.prefs.containsKey(
            "intentProfileV132"))
        assertTrue(decoded.prefs.containsKey(
            "intentShowReasons"))
    }
}
