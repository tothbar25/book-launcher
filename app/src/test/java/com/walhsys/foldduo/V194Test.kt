package com.walhsys.foldduo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId

/** v194 (Step 2e): Intent upgrades, Launcher side.
 *  - shift-aware time model (audit W-S4/U4): the
 *    day-start is learned from the aggregate
 *    per-hour launch distribution; fixed buckets
 *    are the cold start, the applied shift blends
 *    in with data volume, bucket KEYS never move.
 *  - ignore-teaches-something (W-S6): a dismissal
 *    records a SOFT per-context negative — the
 *    app is not suggested in that bucket while
 *    the signal is fresh, is demoted as it
 *    decays, and is never hard-banned.
 *  - morning briefing helpers (U7): window,
 *    user-day key, once-per-day eligibility.
 *  - the v148 pill now applies the SAME
 *    relevance floor as the v193 expanded stack.
 *  - batched profile writes (E-E1): the flush
 *    decision is pure.
 *  Score-preservation pins: with no hour data
 *  and no context negatives, ranking is exactly
 *  the v192 ranking (hour counts never feed
 *  rank; a zero context negative adds 0.0). */
class V194Test {

    private val now = 1_700_000_000_000L
    private val dayMs = 86_400_000L

    private fun ctx(bucket: IntentTimeBucket,
                    at: Long = now, hour: Int = -1) =
        IntentContext(IntentSurface.SLAB, bucket,
            weekend = false, nowMs = at,
            hourOfDay = hour)

    private fun cand(pkg: String) =
        IntentCandidate(pkg, pkg, "Social")

    private fun profileWithHours(vararg hc: Pair<Int, Int>):
            IntentProfile {
        val p = IntentProfile()
        for ((h, c) in hc) p.counts["h|$h"] = c
        return p
    }

    // ---- shift-aware time model ----

    @Test fun shiftZeroIsExactlyTheFixedBuckets() {
        for (h in 0..23)
            assertEquals(IntentTimeBucket.forHour(h),
                IntentTimeBucket.forHourShifted(h, 0))
    }

    @Test fun shiftWorkerDayStartIsLearned() {
        // A night-shift rhythm: active 17:00-01:00,
        // quiet 03:00-16:00. 213 counted launches —
        // past the full-trust volume.
        val totals = IntArray(24)
        totals[17] = 30; totals[18] = 38
        totals[19] = 38; totals[20] = 30
        totals[21] = 22; totals[22] = 18
        totals[23] = 15; totals[0] = 12
        totals[1] = 7; totals[2] = 3
        assertEquals(17,
            IntentEngineCore.learnedDayStartHour(totals))
        val p = profileWithHours(
            17 to 30, 18 to 38, 19 to 38, 20 to 30,
            21 to 22, 22 to 18, 23 to 15, 0 to 12,
            1 to 7, 2 to 3)
        assertEquals(12, IntentEngineCore.dayStartShift(p))
        // At full shift, 17:00 is this user's
        // MORNING and midday is their NIGHT.
        assertEquals(IntentTimeBucket.MORNING,
            IntentTimeBucket.forHourShifted(17, 12))
        assertEquals(IntentTimeBucket.NIGHT,
            IntentTimeBucket.forHourShifted(12, 12))
    }

    @Test fun learnedShiftBlendsInWithData() {
        // Same shape, 142 launches: confidence
        // (142-40)/120 = 0.85 -> round(12 x 0.85).
        val p = profileWithHours(
            17 to 20, 18 to 25, 19 to 25, 20 to 20,
            21 to 15, 22 to 12, 23 to 10, 0 to 8,
            1 to 5, 2 to 2)
        assertEquals(17, IntentEngineCore
            .learnedDayStartHour(
                IntentEngineCore.hourTotals(p)))
        assertEquals(10, IntentEngineCore.dayStartShift(p))
        // Barely past the minimum: 46 launches,
        // confidence 0.05 -> a single hour of shift.
        val thin = profileWithHours(
            17 to 12, 18 to 12, 19 to 10, 20 to 8,
            21 to 4)
        assertEquals(1,
            IntentEngineCore.dayStartShift(thin))
    }

    @Test fun noLearningWithoutDataOrRhythm() {
        // Too little data, however clear the shape.
        val thin = profileWithHours(17 to 20, 18 to 19)
        assertEquals(null, IntentEngineCore
            .learnedDayStartHour(
                IntentEngineCore.hourTotals(thin)))
        assertEquals(0,
            IntentEngineCore.dayStartShift(thin))
        // Plenty of data, no rhythm: active around
        // the clock — no quiet stretch, no shift.
        val flat = IntentProfile()
        for (h in 0..23) flat.counts["h|$h"] = 10
        assertEquals(null, IntentEngineCore
            .learnedDayStartHour(
                IntentEngineCore.hourTotals(flat)))
        assertEquals(0,
            IntentEngineCore.dayStartShift(flat))
        // No hour data at all (every pre-v194
        // profile): the fixed buckets rule.
        assertEquals(0, IntentEngineCore
            .dayStartShift(IntentProfile()))
    }

    @Test fun hourCountsRecordedAndSeeded() {
        val p = IntentProfile()
        IntentEngineCore.recordLaunch(p, "a.b", "Social",
            ctx(IntentTimeBucket.MORNING, hour = 9))
        assertEquals(1, p.counts["h|9"])
        // Unknown hour (older callers): no signal.
        IntentEngineCore.recordLaunch(p, "a.b", "Social",
            ctx(IntentTimeBucket.MORNING, hour = -1))
        assertEquals(1, p.counts["h|9"])
        assertEquals(setOf("h|9"),
            p.counts.keys.filter {
                it.startsWith("h|") }.toSet())
        // The seed's real system hour counts feed
        // the learner too.
        val seeded = IntentProfile()
        IntentEngineCore.seed(seeded,
            mapOf("a.b" to 50), mapOf("a.b@18" to 30),
            now)
        assertEquals(30, seeded.counts["h|18"])
    }

    // ---- score preservation (v192 pin) ----

    @Test fun hourCountsAndAbsentIgnoresChangeNoScores() {
        fun build(withHours: Boolean): IntentProfile {
            val p = IntentProfile()
            repeat(5) {
                IntentEngineCore.recordLaunch(p, "a.b",
                    "Social", ctx(IntentTimeBucket.MORNING,
                        at = now + it * 60_000L))
                IntentEngineCore.recordLaunch(p, "c.d",
                    "Social", ctx(IntentTimeBucket.MORNING,
                        at = now + it * 60_000L + 30_000L))
            }
            if (withHours) {
                p.counts["h|9"] = 500
                p.counts["h|17"] = 400
            }
            return p
        }
        val context = ctx(IntentTimeBucket.MORNING,
            at = now + 10 * 60_000L)
        val plain = IntentEngineCore.rank(
            listOf(cand("a.b"), cand("c.d")),
            build(false), context)
        val withHours = IntentEngineCore.rank(
            listOf(cand("a.b"), cand("c.d")),
            build(true), context)
        assertEquals(plain.map { it.packageName to it.score },
            withHours.map { it.packageName to it.score })
        // An ignore recorded in ANOTHER bucket is
        // equally invisible here.
        val other = build(false)
        IntentEngineCore.recordIgnore(other, "a.b",
            IntentTimeBucket.EVENING, now)
        val rankedOther = IntentEngineCore.rank(
            listOf(cand("a.b"), cand("c.d")), other,
            context)
        assertEquals(plain.map { it.packageName to it.score },
            rankedOther.map { it.packageName to it.score })
    }

    // ---- ignore-teaches-something ----

    @Test fun ignoreSuppressesInContextOnly() {
        val p = IntentProfile()
        repeat(5) {
            IntentEngineCore.recordLaunch(p, "a.b",
                "Social", ctx(IntentTimeBucket.MORNING,
                    at = now + it * 60_000L))
            IntentEngineCore.recordLaunch(p, "c.d",
                "Social", ctx(IntentTimeBucket.MORNING,
                    at = now + it * 60_000L + 30_000L))
        }
        val morning = ctx(IntentTimeBucket.MORNING,
            at = now + 10 * 60_000L)
        val evening = ctx(IntentTimeBucket.EVENING,
            at = now + 10 * 60_000L)
        assertEquals(setOf("a.b", "c.d"),
            IntentEngineCore.rank(listOf(cand("a.b"),
                cand("c.d")), p, morning)
                .map { it.packageName }.toSet())
        IntentEngineCore.recordIgnore(p, "a.b",
            IntentTimeBucket.MORNING, now + 10 * 60_000L)
        // Gone from THIS bucket's suggestions...
        assertEquals(listOf("c.d"),
            IntentEngineCore.rank(listOf(cand("a.b"),
                cand("c.d")), p, morning)
                .map { it.packageName })
        // ...untouched in every other bucket...
        assertTrue(IntentEngineCore.rank(
            listOf(cand("a.b"), cand("c.d")), p, evening)
            .any { it.packageName == "a.b" })
        // ...and never hard-banned.
        assertFalse("a.b" in p.dontSuggest)
        assertTrue(p.notNowUntil.isEmpty())
    }

    @Test fun ignoreDecaysBackToADemotion() {
        val p = IntentProfile()
        repeat(5) {
            IntentEngineCore.recordLaunch(p, "a.b",
                "Social", ctx(IntentTimeBucket.MORNING,
                    at = now + it * 60_000L))
        }
        IntentEngineCore.recordIgnore(p, "a.b",
            IntentTimeBucket.MORNING, now + 10 * 60_000L)
        // 20 days on (context half-life 18d) the
        // weight 1.6 has decayed below the
        // suppression line: the app is back, but
        // still scored below its no-ignore twin.
        val later = ctx(IntentTimeBucket.MORNING,
            at = now + 20 * dayMs)
        val withIgnore = IntentEngineCore.rank(
            listOf(cand("a.b")), p, later)
        assertEquals(1, withIgnore.size)
        val twin = IntentProfile()
        repeat(5) {
            IntentEngineCore.recordLaunch(twin, "a.b",
                "Social", ctx(IntentTimeBucket.MORNING,
                    at = now + it * 60_000L))
        }
        val without = IntentEngineCore.rank(
            listOf(cand("a.b")), twin, later)
        assertTrue(withIgnore[0].score <
            without[0].score)
    }

    @Test fun ignoreSurvivesEncodeAndForgetsWithApp() {
        val p = IntentProfile()
        IntentEngineCore.recordIgnore(p, "a.b",
            IntentTimeBucket.MORNING, now)
        p.counts["h|9"] = 12
        val decoded = IntentEngineCore.decode(
            IntentEngineCore.encode(p))
        assertEquals(
            p.contextNegativeApps["morning|a.b"]?.value,
            decoded.contextNegativeApps["morning|a.b"]
                ?.value)
        assertEquals(12, decoded.counts["h|9"])
        // Pruning never drops the rhythm counts.
        IntentEngineCore.prune(decoded, now)
        assertEquals(12, decoded.counts["h|9"])
        // Forgetting the app forgets its ignores.
        IntentEngineCore.forgetApp(decoded, "a.b")
        assertTrue(decoded.contextNegativeApps
            .isEmpty())
    }

    // ---- morning briefing ----

    @Test fun briefingWindowFollowsDayStart() {
        assertTrue(inBriefingWindow(5, 5))
        assertTrue(inBriefingWindow(7, 5))
        assertFalse(inBriefingWindow(8, 5))
        assertFalse(inBriefingWindow(4, 5))
        // Shift worker: day starts 17:00.
        assertTrue(inBriefingWindow(17, 17))
        assertTrue(inBriefingWindow(19, 17))
        assertFalse(inBriefingWindow(20, 17))
        // Wrap past midnight.
        assertTrue(inBriefingWindow(0, 23))
        assertTrue(inBriefingWindow(1, 23))
        assertFalse(inBriefingWindow(2, 23))
    }

    @Test fun briefingDayKeyIsTheUsersDay() {
        val utc = ZoneId.of("UTC")
        // 02:00 with a 05:00 day-start still
        // belongs to the day that began yesterday.
        val at0200 = java.time.Instant.parse(
            "2026-12-25T02:00:00Z").toEpochMilli()
        assertEquals("2026-12-24",
            briefingDayKey(at0200, 5, utc))
        val at0600 = java.time.Instant.parse(
            "2026-12-25T06:00:00Z").toEpochMilli()
        assertEquals("2026-12-25",
            briefingDayKey(at0600, 5, utc))
        // Shift worker, day-start 17:00: 10:00 is
        // still yesterday's shift day; 18:00 is
        // today's.
        val at1000 = java.time.Instant.parse(
            "2026-12-25T10:00:00Z").toEpochMilli()
        assertEquals("2026-12-24",
            briefingDayKey(at1000, 17, utc))
        val at1800 = java.time.Instant.parse(
            "2026-12-25T18:00:00Z").toEpochMilli()
        assertEquals("2026-12-25",
            briefingDayKey(at1800, 17, utc))
    }

    @Test fun briefingEligibilityGate() {
        val today = "2026-12-25"
        assertTrue(morningBriefingEligible(
            inWindow = true, shownDay = "2026-12-24",
            dismissedDay = null, todayKey = today,
            hasContent = true))
        assertFalse(morningBriefingEligible(
            inWindow = false, shownDay = null,
            dismissedDay = null, todayKey = today,
            hasContent = true))
        // Once per day: shown or dismissed today
        // both close the gate.
        assertFalse(morningBriefingEligible(
            inWindow = true, shownDay = today,
            dismissedDay = null, todayKey = today,
            hasContent = true))
        assertFalse(morningBriefingEligible(
            inWindow = true, shownDay = null,
            dismissedDay = today, todayKey = today,
            hasContent = true))
        // No honest content, no card.
        assertFalse(morningBriefingEligible(
            inWindow = true, shownDay = null,
            dismissedDay = null, todayKey = today,
            hasContent = false))
    }

    @Test fun briefingProducerIsRealAndPlanned() {
        assertTrue(capsuleCardTypeHasProducer(
            CapsuleCardType.MORNING_BRIEFING))
        // An eligible briefing (0.85) leads a
        // lukewarm app pick and yields to a
        // stronger one; below its floor it is
        // omitted entirely, like every type.
        assertEquals(listOf(
            CapsuleCardType.MORNING_BRIEFING,
            CapsuleCardType.FOR_NOW),
            capsuleCardPlan(listOf(
                CapsuleCardCandidate(
                    CapsuleCardType.FOR_NOW, 0.3),
                CapsuleCardCandidate(
                    CapsuleCardType.MORNING_BRIEFING,
                    BRIEFING_RELEVANCE))))
        assertTrue(capsuleCardPlan(listOf(
            CapsuleCardCandidate(
                CapsuleCardType.MORNING_BRIEFING, 0.4)))
            .isEmpty())
    }

    // ---- pill relevance floor (v148 consistency) ----

    @Test fun pillUsesTheStacksRelevanceFloor() {
        // A zero-visit browsing pick would be
        // gated OUT of the expanded stack — it
        // must not raise the pill either (the
        // v193 handover's flagged inconsistency).
        assertFalse(capsulePillShown(
            hasAppPick = false, browsingVisits = 0))
        assertTrue(capsulePillShown(
            hasAppPick = false, browsingVisits = 1))
        assertTrue(capsulePillShown(
            hasAppPick = false, browsingVisits = 10))
        assertFalse(capsulePillShown(
            hasAppPick = false, browsingVisits = null))
        // A real app pick raises it as before.
        assertTrue(capsulePillShown(
            hasAppPick = true, browsingVisits = null))
        assertTrue(capsulePillShown(
            hasAppPick = true, browsingVisits = 0))
    }

    // ---- batched writes ----

    @Test fun profileFlushDueRespectsTheWindow() {
        assertFalse(IntentEngineCore.profileFlushDue(
            dirty = true, nowMs = 29_999L,
            lastFlushMs = 0L, windowMs = 30_000L))
        assertTrue(IntentEngineCore.profileFlushDue(
            dirty = true, nowMs = 30_000L,
            lastFlushMs = 0L, windowMs = 30_000L))
        assertFalse(IntentEngineCore.profileFlushDue(
            dirty = false, nowMs = 9_999_999L,
            lastFlushMs = 0L, windowMs = 30_000L))
    }
}
