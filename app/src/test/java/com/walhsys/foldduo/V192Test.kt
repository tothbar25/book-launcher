package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.ln

/** v192 (Step 2c; full-intent-engine audit W-S1/W-S2
 *  + Discover-by-Intent):
 *  - real launch counts beside the decayed weights
 *    (recorded per context, seeded, serialised,
 *    forgotten and pruned with their weights),
 *  - Why this? magnitudes: IntentRanking carries the
 *    primary reason's facts plus the next-strongest
 *    signal; the weekday/weekend pattern (W-S1) can
 *    finally be named — as primary part and as the
 *    distinctive-pattern secondary,
 *  - score equivalence: moving the day term into the
 *    parts list must not change any score,
 *  - Discover topic weights: normalised 0..1, empty
 *    profile -> empty map (pre-v192 ordering).
 *  Android-side wiring (IntentStore cache, feed
 *  remember keys, reasonText rendering) is pinned by
 *  the code structure + the morning device tests in
 *  HANDOVER.md. */
class V192Test {

    private val now = 1_800_000_000_000L
    private fun ctx(surface: IntentSurface = IntentSurface.COVER,
                    bucket: IntentTimeBucket =
                        IntentTimeBucket.MORNING,
                    weekend: Boolean = false,
                    at: Long = now) =
        IntentContext(surface, bucket, weekend, nowMs = at)
    private fun candidate(pkg: String, category: String = "Tools") =
        IntentCandidate(pkg, pkg, category)

    // ---- counts ----

    @Test fun countsRecordedPerContext() {
        val profile = IntentProfile()
        repeat(3) { i ->
            IntentEngineCore.recordLaunch(profile, "a.app",
                "Tools", ctx(at = now + i * 60_000L))
        }
        IntentEngineCore.recordLaunch(profile, "b.app",
            "Tools", ctx(at = now + 200_000L))
        assertEquals(3, profile.counts["g|a.app"])
        assertEquals(1, profile.counts["g|b.app"])
        assertEquals(3, profile.counts["t|morning|a.app"])
        assertEquals(3, profile.counts["d|weekday|a.app"])
        assertEquals(3, profile.counts["s|cover|a.app"])
        // a -> b happened once, inside the window.
        assertEquals(1, profile.counts["x|a.app|b.app"])
    }

    @Test fun countsSurviveSerialisation() {
        val profile = IntentProfile()
        repeat(4) { i ->
            IntentEngineCore.recordLaunch(profile, "a.app",
                "Tools", ctx(at = now + i * 60_000L))
        }
        val decoded = IntentEngineCore.decode(
            IntentEngineCore.encode(profile))
        assertEquals(profile.counts, decoded.counts)
        // A pre-v192 profile (no C lines) still decodes,
        // with no counts — facts degrade to plain lines.
        val legacy = IntentEngineCore.decode(
            "book-intent\t1\t0\t4\t\t0\n" +
                "g\ta.app\t3.0\t$now\n")
        assertTrue(legacy.counts.isEmpty())
        assertTrue(legacy.globalApps.containsKey("a.app"))
    }

    @Test fun seedPopulatesCounts() {
        val profile = IntentProfile()
        IntentEngineCore.seed(profile,
            mapOf("a.app" to 10), mapOf("a.app@8" to 4), now)
        assertEquals(10, profile.counts["g|a.app"])
        assertEquals(4, profile.counts["t|morning|a.app"])
    }

    @Test fun forgetClearsCounts() {
        val profile = IntentProfile()
        IntentEngineCore.recordLaunch(profile, "a.app",
            "Tools", ctx())
        IntentEngineCore.recordLaunch(profile, "b.app",
            "Tools", ctx(at = now + 60_000L))
        IntentEngineCore.applyFeedback(profile, "a.app",
            IntentFeedback.FORGET, IntentSurface.COVER, now)
        assertTrue(profile.counts.keys.none {
            it.endsWith("|a.app") || it == "g|a.app" ||
                it.startsWith("x|a.app|") })
        assertEquals(1, profile.counts["g|b.app"])
    }

    @Test fun pruneDropsCountsWithTheirWeights() {
        val profile = IntentProfile()
        for (i in 0 until 400) {
            profile.globalApps["app$i"] =
                DecayedWeight(1.0 + i / 100.0, now)
            profile.counts["g|app$i"] = 5
        }
        IntentEngineCore.prune(profile, now,
            (0 until 50).map { "app$it" }.toSet())
        assertTrue(profile.counts.keys.all {
            it.removePrefix("g|app").toInt() < 50 })
        assertEquals(profile.globalApps.size,
            profile.counts.size)
    }

    // ---- Why this? facts + secondary ----

    @Test fun factsCarryRealCounts() {
        val profile = IntentProfile()
        repeat(12) { i ->
            IntentEngineCore.recordLaunch(profile, "a.app",
                "Tools", ctx(at = now + i * 60_000L))
        }
        val ranking = IntentEngineCore.rank(
            listOf(candidate("a.app")), profile,
            ctx(at = now + 3600_000L)).first()
        // Every context was identical, so whichever
        // contextual reason wins, its count is the total.
        assertEquals(12, ranking.facts.total)
        assertEquals(12, ranking.facts.count)
        assertNotEquals(IntentReason.NEW, ranking.reason)
    }

    @Test fun transitionFactsCount() {
        val profile = IntentProfile()
        repeat(6) { i ->
            val at = now + i * 24 * 3600_000L
            IntentEngineCore.recordLaunch(profile, "bank.app",
                "Finance", ctx(at = at))
            IntentEngineCore.recordLaunch(profile, "calc.app",
                "Tools", ctx(at = at + 5 * 60_000L))
        }
        val ranking = IntentEngineCore.rank(
            listOf(candidate("calc.app")), profile,
            ctx(at = now + 6 * 24 * 3600_000L)
                .copy(previousPackage = "bank.app")).first()
        assertEquals(IntentReason.TRANSITION, ranking.reason)
        assertEquals(6, ranking.facts.count)
    }

    @Test fun weekendPatternNamesDay() {
        val profile = IntentProfile()
        // Twelve Saturday-morning launches, nothing else.
        repeat(12) { i ->
            IntentEngineCore.recordLaunch(profile, "a.app",
                "Tools", ctx(weekend = true,
                    at = now + i * 60_000L))
        }
        val weekend = IntentEngineCore.rank(
            listOf(candidate("a.app")), profile,
            ctx(weekend = true, at = now + 3600_000L)).first()
        assertEquals(IntentReason.DAY, weekend.secondaryReason)
        assertEquals("weekend", weekend.secondaryArg)
        assertEquals(12, weekend.secondaryFacts.count)
        assertEquals(12, weekend.secondaryFacts.total)
        // On a weekday the same profile must NOT claim a
        // weekday pattern for this app.
        val weekday = IntentEngineCore.rank(
            listOf(candidate("a.app")), profile,
            ctx(weekend = false, at = now + 3600_000L)).first()
        assertNotEquals(IntentReason.DAY, weekday.secondaryReason)
        assertNotEquals(IntentReason.DAY, weekday.reason)
    }

    @Test fun noSecondaryForNew() {
        val ranking = IntentEngineCore.rank(
            listOf(candidate("a.app")), IntentProfile(),
            ctx()).first()
        assertEquals(IntentReason.NEW, ranking.reason)
        assertNull(ranking.secondaryReason)
        assertEquals(0, ranking.facts.total)
    }

    @Test fun scoreUnchangedByDayPartMove() {
        // Pin: the v192 parts list (day term inside) must
        // produce the pre-v192 score (day term added
        // separately) for the same profile.
        val profile = IntentProfile()
        repeat(5) { i ->
            IntentEngineCore.recordLaunch(profile, "a.app",
                "Tools", ctx(weekend = true,
                    at = now + i * 60_000L))
        }
        val at = now + 2 * 3600_000L
        val context = ctx(weekend = true, at = at)
        val ranking = IntentEngineCore.rank(
            listOf(candidate("a.app")), profile, context).first()
        val g = profile.globalApps["a.app"]!!.at(at, 35.0)
        val s = profile.surfaceApps["cover|a.app"]!!.at(at, 18.0)
        val t = profile.timeApps["morning|a.app"]!!.at(at, 18.0)
        val d = profile.dayApps["weekend|a.app"]!!.at(at, 18.0)
        val cg = profile.globalCategories["Tools"]!!.at(at, 35.0)
        val cs = profile.surfaceCategories["cover|Tools"]!!
            .at(at, 18.0)
        // Recency: last launch 2h ago -> 4.5, no rank bonus.
        val expected = ln(g + 1) * 17.0 + ln(s + 1) * 27.0 +
            ln(t + 1) * 18.0 + ln(d + 1) * 5.0 +
            (ln(cg + 1) * 3.0 + ln(cs + 1) * 6.0) + 4.5
        assertEquals(expected, ranking.score, 0.001)
    }

    // ---- Discover-by-Intent topic weights ----

    @Test fun topicWeightsNormalised() {
        val profile = IntentProfile()
        repeat(10) { i ->
            IntentEngineCore.recordLaunch(profile, "sport.app",
                "Media", ctx(at = now + i * 60_000L))
            if (i < 2) IntentEngineCore.recordLaunch(profile,
                "bank.app", "Finance",
                ctx(at = now + i * 60_000L + 30_000L))
        }
        val weights = IntentEngineCore.topicWeights(profile,
            listOf(candidate("sport.app", "Media"),
                candidate("bank.app", "Finance"),
                candidate("never.app")), now) {
            when (it.packageName) {
                "sport.app" -> listOf("Sport", "Football")
                "bank.app" -> listOf("Money")
                else -> listOf("Technology")
            }
        }
        assertEquals(1.0, weights["Sport"]!!, 0.001)
        assertEquals(1.0, weights["Football"]!!, 0.001)
        val money = weights["Money"]!!
        assertTrue(money > 0.0 && money < 1.0)
        // An app with no learned weight contributes nothing.
        assertFalse(weights.containsKey("Technology"))
    }

    @Test fun topicWeightsEmptyProfileDegrades() {
        assertTrue(IntentEngineCore.topicWeights(
            IntentProfile(), listOf(candidate("a.app")),
            now) { listOf("Sport") }.isEmpty())
        // A profile whose apps are all below the evidence
        // threshold also yields no topics.
        val profile = IntentProfile()
        profile.globalApps["a.app"] =
            DecayedWeight(0.4, now)
        profile.signalCount = 1
        assertTrue(IntentEngineCore.topicWeights(profile,
            listOf(candidate("a.app")), now) {
            listOf("Sport") }.isEmpty())
    }
}
