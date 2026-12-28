package com.walhsys.foldduo
import com.walhsys.bookcore.sync.filterSyncRecords

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.walhsys.bookcore.intent.Contribution
import com.walhsys.bookcore.intent.ContributionBrain
import com.walhsys.bookcore.intent.ContributionEvidence
import com.walhsys.bookcore.intent.ContributionLedger
import com.walhsys.bookcore.intent.ContributionSnapshot
import com.walhsys.bookcore.intent.DecayedWeight
import com.walhsys.bookcore.intent.ConceptMerge
import com.walhsys.bookcore.intent.IntentSensitivity
import com.walhsys.bookcore.sync.conceptHash
import com.walhsys.bookcore.sync.conceptSyncFields
import com.walhsys.bookcore.sync.knownConceptIds
import com.walhsys.bookcore.sync.snapshotFromConceptFields
import com.walhsys.bookcore.search.PredictionKind
import com.walhsys.bookcore.search.PredictiveCandidate
import com.walhsys.bookcore.search.PredictiveContext
import com.walhsys.bookcore.search.PredictiveReason
import com.walhsys.bookcore.search.PredictiveSearch
import com.walhsys.bookcore.intent.IntentSurface
import com.walhsys.bookcore.intent.IntentTimeBucket
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v215 — the Launcher WITH ALL ITS FEATURES, one
 *  build. Executing tests per HANDOVER section:
 *  S1 §6 learning checkpoint (core adoption, wire
 *  form, fold/merge, restore, predictive core),
 *  S2 Addendum S (provider shared default — the
 *  three designed tests), S3 Addendum T (drop-tail
 *  decision + empty-spread geometry), S4 theme
 *  parity (book scheme, reduce transparency, reduce
 *  motion), S5 monochrome icon variant C (the
 *  shipped resource file read back — the artwork's
 *  execution path in this harness; the render itself
 *  was verified by Dept: Intent Vault at approval).
 */
class V215Test {

    private val t0 = 1_767_000_000_000L

    private fun contribution(id: String,
                             evidence: ContributionEvidence,
                             delta: Double, origin: String,
                             atMs: Long = t0) = Contribution(
        conceptId = id, brain = ContributionBrain.PERSONAL,
        evidence = evidence, confidence = 1.0, delta = delta,
        sourceApp = "LAUNCHER", originDevice = origin,
        atMs = atMs)

    // ---------- S1: §6 learning checkpoint ----------

    // v219: renamed from coreVersionIs020 — the
    // canonical core's VERSION is 0.3.0 in the
    // sources this build compiles (Route B /
    // shared-core work); the pin records the
    // compiled value, as it did at 0.2.0.
    // v222: renamed again — the canonical core
    // moved to 0.4.0 with Engine's Step 5.3
    // Brick B (item-rank facade), which this
    // build's tree compiles; same recorded-value
    // reconciliation, disclosed in the v222
    // HANDOVER.
    // v223: renamed again — the canonical core
    // moved 0.4.0 -> 0.5.0 (Q2 ReleaseState
    // brick) -> 0.6.0 (Step 5.4 Brick C) after
    // v222 sealed; same recorded-value
    // reconciliation, disclosed in the v223
    // HANDOVER.
    // v224: renamed again — the canonical core
    // moved 0.6.0 -> 0.6.1 with the Brick C
    // amendment (the log-path canonical form
    // now matches the shipped Vault form);
    // same recorded-value reconciliation,
    // disclosed in the v224 HANDOVER.
    // v225: renamed again — the canonical core
    // moved 0.6.1 -> 0.8.0 in v225 (via the
    // commissioned 0.7.2: 0.7.0 Brick C
    // rotation surface, 0.7.1 the rotation-scan
    // guard, 0.7.2 the lineage-resolved fold);
    // same recorded-value reconciliation,
    // disclosed in the v225 HANDOVER.
    // v226: renamed again — the tree advanced
    // to 0.9.0 mid-build (the Bridge-Expiry
    // brick: additive pure decision surfaces,
    // no behaviour change to anything this
    // app consumes); same reconciliation,
    // disclosed in the v226 HANDOVER (S2-core).
    @Test fun coreVersionIs0110() {
        assertEquals("0.11.0",
            com.walhsys.bookcore.BookCore.VERSION)
    }

    /** The wire form the Browser ships, adopted
     *  verbatim: a snapshot encoded to fields and
     *  recovered against the vocabulary round-trips;
     *  an unknown hash is dropped, never stored. */
    @Test fun wireFormRoundTrip() {
        val snap = ContributionSnapshot(
            originDevice = "dev-a",
            brain = ContributionBrain.PERSONAL,
            generatedAtMs = t0,
            positive = mapOf(
                "football" to DecayedWeight(2.5, t0),
                "rail-travel" to DecayedWeight(0.25, t0)),
            negative = mapOf(
                "music" to DecayedWeight(0.5, t0)),
            dontSuggest = setOf("games"),
            notNowUntil = mapOf("news" to t0 + 60_000L))
        val fields = conceptSyncFields(snap).toMutableMap()
        // A hash naming nothing in the vocabulary.
        fields["0123456789abcdef"] = "9000"
        val back = snapshotFromConceptFields(
            "dev-a", fields, t0, knownConceptIds())
        assertEquals(2.5, back.positive["football"]!!.value,
            0.001)
        assertEquals(0.25,
            back.positive["rail-travel"]!!.value, 0.001)
        assertEquals(0.5, back.negative["music"]!!.value,
            0.001)
        assertEquals(setOf("games"), back.dontSuggest)
        assertEquals(t0 + 60_000L, back.notNowUntil["news"])
        assertEquals(2, back.positive.size)
        // The hash itself is stable and opaque.
        assertEquals(16, conceptHash("football").length)
        assertEquals(conceptHash("football"),
            conceptHash("football"))
    }

    /** Fold semantics through the core ledger:
     *  PASSIVE-only evidence clamps at the ceiling;
     *  merging two origins lifts the weight; an
     *  explicit dontSuggest hard-bans it. */
    @Test fun ledgerFoldCapsAndMerge() {
        val own = ContributionLedger("dev-a")
        repeat(3) {
            own.fold(contribution("football",
                ContributionEvidence.PASSIVE, 0.25, "dev-a"),
                IntentSensitivity.BALANCED)
        }
        val ownSnap = own.snapshot(
            ContributionBrain.PERSONAL, t0)
        assertEquals(0.5,
            ownSnap.positive["football"]!!.value, 0.001)

        val other = ContributionLedger("dev-b")
        other.fold(contribution("football",
            ContributionEvidence.EXPLICIT, 1.5, "dev-b"),
            IntentSensitivity.BALANCED)
        val otherSnap = other.snapshot(
            ContributionBrain.PERSONAL, t0)
        val merged = ConceptMerge.merge(
            ContributionBrain.PERSONAL,
            listOf(ownSnap, otherSnap), t0)
        val w = merged.effectiveWeight("football", t0)
        assertTrue("merged $w must be at least the " +
            "strongest origin", w >= 1.49)
        assertTrue("merged $w must not exceed the sum",
            w <= 2.01)

        val banned = ConceptMerge.merge(
            ContributionBrain.PERSONAL,
            listOf(ownSnap, otherSnap.copy(
                dontSuggest = setOf("football"))), t0)
        assertEquals(0.0,
            banned.effectiveWeight("football", t0), 0.0)
    }

    /** The ledger restore the store persists through:
     *  snapshot -> restore -> snapshot keeps weights
     *  (the Browser's adapter algorithm, adopted). */
    @Test fun restoreRoundTrip() {
        val snap = ContributionSnapshot(
            originDevice = "dev-a",
            brain = ContributionBrain.PERSONAL,
            generatedAtMs = t0,
            positive = mapOf(
                "football" to DecayedWeight(3.0, t0),
                "music" to DecayedWeight(0.4, t0)),
            negative = mapOf(
                "games" to DecayedWeight(0.8, t0)),
            passiveOnly = setOf("music"),
            dontSuggest = setOf("news"))
        val restored = restoreLedgerFromSnapshot(snap)
            .snapshot(ContributionBrain.PERSONAL, t0)
        // Snapshot weights are carried verbatim at
        // their stamps (merge decays them); the
        // round-trip equality is therefore judged
        // decayed to the snapshot time, the way
        // ConceptMerge reads them.
        assertEquals(3.0, restored
            .positive["football"]!!.at(t0, 35.0), 0.15)
        assertEquals(0.4, restored
            .positive["music"]!!.at(t0, 35.0), 0.05)
        assertEquals(0.8, restored
            .negative["games"]!!.at(t0, 45.0), 0.08)
        assertEquals(setOf("news"), restored.dontSuggest)
        assertTrue("music stays passive-only",
            "music" in restored.passiveOnly)
    }

    /** The app <-> vocabulary bridge: a football app
     *  maps to the football concept; merged concept
     *  weights translate to Discover news labels,
     *  normalised. */
    @Test fun conceptsBridge() {
        val concepts = conceptsForApp(
            "com.fotmob.android", "FotMob", "Sports")
        assertTrue("football in $concepts",
            "football" in concepts)
        val labels = newsWeightsFromConcepts(mapOf(
            "football" to 2.0, "rail-travel" to 1.0))
        assertEquals(1.0, labels["Football"]!!, 0.001)
        assertEquals(1.0, labels["Sport"]!!, 0.001)
        assertEquals(0.5, labels["Travel"]!!, 0.001)
        assertTrue(newsWeightsFromConcepts(emptyMap())
            .isEmpty())
    }

    /** §8 through the shipped core: with a fleet
     *  profile carrying football interest, the
     *  football-linked candidate carries the INTEREST
     *  reason; on a cold (empty) profile the same
     *  prefix yields text reasons only — the frozen
     *  cold-start contract. */
    @Test fun predictiveInterestAndColdStart() {
        val candidate = PredictiveCandidate(
            id = "app:com.fotmob.android",
            label = "Live Scores",
            kind = PredictionKind.DESTINATION,
            conceptIds = setOf("football"),
            uses = 3, lastUsedAtMs = t0,
            matchWords = "live scores fotmob")
        val ctx = PredictiveContext(
            surface = IntentSurface.SLAB,
            timeBucket = IntentTimeBucket.MORNING,
            weekend = false, nowMs = t0)
        val ledger = ContributionLedger("dev-a")
        ledger.fold(contribution("football",
            ContributionEvidence.EXPLICIT, 2.0, "dev-a"),
            IntentSensitivity.BALANCED)
        val profile = ConceptMerge.merge(
            ContributionBrain.PERSONAL,
            listOf(ledger.snapshot(
                ContributionBrain.PERSONAL, t0)), t0)
        val warm = PredictiveSearch.predict("live",
            listOf(candidate), profile, ctx)
        assertEquals(1, warm.size)
        assertTrue("INTEREST in ${warm[0].reasons}",
            PredictiveReason.INTEREST in warm[0].reasons)
        // matchedConceptIds carries the concepts the
        // typed TEXT matched (the only part learning
        // may consume): "foot" text-matches the
        // football vocabulary through the candidate's
        // concept link.
        val textMatched = PredictiveSearch.predict(
            "foot", listOf(candidate.copy(
                matchWords = "live scores football")),
            profile, ctx)
        assertEquals(1, textMatched.size)
        assertTrue("football matched",
            "football" in
                textMatched[0].matchedConceptIds)

        val cold = ConceptMerge.merge(
            ContributionBrain.PERSONAL, emptyList(), t0)
        val coldOut = PredictiveSearch.predict("live",
            listOf(candidate), cold, ctx)
        assertEquals(1, coldOut.size)
        assertFalse(PredictiveReason.INTEREST in
            coldOut[0].reasons)
    }

    @Test fun predictiveGateAndTracker() {
        assertTrue(predictiveAllowed(true, true, false))
        assertFalse(predictiveAllowed(false, true, false))
        assertFalse(predictiveAllowed(true, false, false))
        assertFalse(predictiveAllowed(true, true, true))
        val tracker = PredictiveSessionTracker()
        tracker.noteShown(listOf("a", "b"))
        tracker.noteShown(listOf("a", "c"))
        assertEquals(3L, tracker.shownTotal)
        assertEquals(3L, tracker.endSession())
        tracker.reset()
        tracker.noteShown(listOf("a"))
        tracker.noteAccepted()
        assertEquals(0L, tracker.endSession())
        assertEquals(1L, tracker.acceptedTotal)
        assertEquals("No predictions shown yet.",
            predictiveScoreboardText(0, 0, 0))
        assertTrue(predictiveScoreboardText(9, 4, 5)
            .contains("9 shown"))
    }

    // ---------- S2: Addendum S ----------

    private val knownProviders = setOf("google", "bing",
        "duckduckgo", "brave", "ecosia", "yahoo",
        "startpage", "qwant")

    /** Designed test 1: an explicit choice is NEVER
     *  overwritten by a sibling publish. */
    @Test fun explicitChoiceNeverOverwritten() {
        for (incoming in knownProviders + "unknown-x") {
            assertNull(adoptProvider("google",
                userSet = true, incomingRaw = incoming,
                knownIds = knownProviders))
        }
    }

    /** Designed test 2: no explicit choice adopts the
     *  sibling default; unknown ids are ignored (not
     *  coerced), blanks ignored, same-id is a no-op. */
    @Test fun noChoiceAdoptsSiblingDefault() {
        assertEquals("duckduckgo", adoptProvider("google",
            userSet = false, incomingRaw = "duckduckgo",
            knownIds = knownProviders))
        assertNull(adoptProvider("google", userSet = false,
            incomingRaw = "not-a-provider",
            knownIds = knownProviders))
        assertNull(adoptProvider("google", userSet = false,
            incomingRaw = "  ", knownIds = knownProviders))
        assertNull(adoptProvider("google", userSet = false,
            incomingRaw = null, knownIds = knownProviders))
        assertNull(adoptProvider("bing", userSet = false,
            incomingRaw = "bing", knownIds = knownProviders))
        // Provenance: named sibling shows, own choice
        // (blank provenance) does not.
        assertEquals(
            "Default from Boo(k) Browser — change it " +
                "here anytime and your choice sticks.",
            providerProvenanceLine("Boo(k) Browser",
                "DuckDuckGo"))
        assertEquals("", providerProvenanceLine("",
            "Google"))
        assertEquals("Boo(k) Launcher",
            siblingAppDisplayName("com.walhsys.foldduo"))
    }

    /** Designed test 3: the exact records the
     *  Launcher publishes pass the sync filter with
     *  their fields intact — the portable-settings
     *  record carrying searchProviderId (the shared
     *  key the Browser reads), and the concept-weights
     *  record carrying hash fields. */
    @Test fun publishedRecordsPassFilter() {
        val provider = SyncRecord(
            SyncCategory.SETTINGS.id, "portable-settings",
            t0, fields = mapOf(
                "searchProviderId" to "duckduckgo"))
        val filtered = filterSyncRecords(listOf(provider))
        assertEquals(1, filtered.size)
        assertEquals("duckduckgo",
            filtered[0].fields["searchProviderId"])

        val snap = ContributionSnapshot(
            originDevice = "dev-a",
            brain = ContributionBrain.PERSONAL,
            generatedAtMs = t0,
            positive = mapOf(
                "football" to DecayedWeight(2.5, t0)),
            negative = emptyMap())
        val concepts = SyncRecord(
            SyncCategory.INTENT.id, "concept-weights", t0,
            fields = conceptSyncFields(snap))
        val filtered2 = filterSyncRecords(listOf(concepts))
        assertEquals(1, filtered2.size)
        assertEquals(conceptSyncFields(snap),
            filtered2[0].fields)
    }

    // ---------- S3: Addendum T ----------

    @Test fun dropTailMatrix() {
        // Settled: edge towards an existing page.
        assertEquals(DropTail.ADJACENT, dropTailDecision(
            1, 0, 3, emptySpread = false,
            canAddPage = true))
        assertEquals(DropTail.ADJACENT, dropTailDecision(
            -1, 2, 3, emptySpread = false,
            canAddPage = true))
        // Book-mode empty spread -> new page.
        assertEquals(DropTail.NEW_PAGE, dropTailDecision(
            0, 2, 3, emptySpread = true,
            canAddPage = true))
        // Won't-fit past the last page -> new page,
        // in any style (emptySpread false here).
        assertEquals(DropTail.NEW_PAGE, dropTailDecision(
            1, 2, 3, emptySpread = false,
            canAddPage = true))
        // At the widgets' 8-page cap both new-page
        // routes cancel, exactly like a full page.
        assertEquals(DropTail.CANCEL, dropTailDecision(
            0, 7, 8, emptySpread = true,
            canAddPage = false))
        assertEquals(DropTail.CANCEL, dropTailDecision(
            1, 7, 8, emptySpread = false,
            canAddPage = false))
        // Middle drop and first-page left edge cancel.
        assertEquals(DropTail.CANCEL, dropTailDecision(
            0, 1, 3, emptySpread = false,
            canAddPage = true))
        assertEquals(DropTail.CANCEL, dropTailDecision(
            -1, 0, 3, emptySpread = false,
            canAddPage = true))
    }

    @Test fun emptySpreadGeometry() {
        val grid = DropZones.GridGeom(
            page = 4, left = 0f, top = 100f,
            cellW = 100f, cellH = 100f,
            columns = 4, rows = 5)
        // Trailing half of the last (5th) page's
        // spread: beyond the grid, within its span.
        assertTrue(dropOnEmptySpread(true, 5,
            listOf(grid), Offset(600f, 300f)))
        // Inside the grid is a grid drop, not this.
        assertFalse(dropOnEmptySpread(true, 5,
            listOf(grid), Offset(200f, 300f)))
        // Even page count: the last spread is full.
        assertFalse(dropOnEmptySpread(true, 4,
            listOf(grid), Offset(600f, 300f)))
        // Not book mode: no empty spread exists.
        assertFalse(dropOnEmptySpread(false, 5,
            listOf(grid), Offset(600f, 300f)))
        // Two grids registered: a real spread.
        assertFalse(dropOnEmptySpread(true, 5,
            listOf(grid, grid.copy(page = 3,
                left = 500f)), Offset(600f, 300f)))
        // Vertically outside the page's span.
        assertFalse(dropOnEmptySpread(true, 5,
            listOf(grid), Offset(600f, 5000f)))
    }

    /** Fits-drop non-regression: grid resolution is
     *  untouched — a point inside a registered grid
     *  still resolves to that grid and cell. */
    @Test fun gridDropUnaffected() {
        val grid = DropZones.GridGeom(
            page = 0, left = 0f, top = 0f,
            cellW = 100f, cellH = 100f,
            columns = 4, rows = 5)
        DropZones.grids[0] = grid
        try {
            val hit = DropZones.gridAt(Offset(150f, 250f))
            assertNotNull(hit)
            assertEquals(0, hit!!.first.page)
            assertEquals(1 to 2, hit.second)
            assertNull(DropZones.gridAt(
                Offset(5000f, 5000f)))
        } finally {
            DropZones.grids.remove(0)
        }
    }

    // ---------- S4: theme parity ----------

    @Test fun bookSchemeResolves() {
        // v225 (S2-delta) re-oracle, disclosed in
        // the HANDOVER: the delta addendum
        // re-targeted bookdark's surface to
        // 0xFF201B42 and book-light's to
        // 0xFFEFF1FF (they were 0xFF171A2B and
        // White — near-duplicates of duo/light).
        // The new values are pinned executably
        // in V225Test's delta assertions
        val dark = duoTheme("book", themeMode = "dark")
        assertEquals(Color(0xFF201B42), dark.sheetSolid)
        assertEquals(Color(0xFFA2A8FF), dark.accent)
        assertFalse(dark.isLight)
        val light = duoTheme("book", themeMode = "light")
        assertTrue(light.isLight)
        assertEquals(Color(0xFFEFF1FF),
            light.sheetSolid)
        assertEquals(Color(0xFF474ED1), light.accent)
        // System follows the system flag.
        assertEquals(Color(0xFF201B42),
            duoTheme("book", themeMode = "system",
                systemDark = true).sheetSolid)
        assertEquals(Color(0xFFEFF1FF),
            duoTheme("book", themeMode = "system",
                systemDark = false).sheetSolid)
    }

    /** Settled schemes are byte-identical when the
     *  new switches are off (their defaults). */
    @Test fun settledSchemesUnchanged() {
        val duo = duoTheme("duo")
        assertEquals(Color(0xFF1B1E2E), duo.sheetSolid)
        assertEquals(0.82f, duo.sheet.alpha, 0.001f)
        // The capsule rule (v175) still holds in
        // every mode: island alpha exactly 1.
        assertEquals(1f, duo.islandBg.alpha, 0.0f)
        assertEquals(1f, duoTheme("book",
            themeMode = "dark").islandBg.alpha, 0.0f)
    }

    @Test fun reduceTransparencyRaisesAlphas() {
        val t = duoTheme("duo", reduceTransparency = true)
        // Compose Color alpha is stored at 8-bit
        // precision: a 0.97 request reads back as
        // 247/255 = 0.9686 — the floor is asserted
        // at 0.96 for that reason alone.
        assertTrue(t.sheet.alpha >= 0.96f)
        assertTrue(t.dockBg.alpha >= 0.96f)
        assertTrue(t.searchBarBg.alpha >= 0.96f)
        assertTrue(t.chipBg.alpha >= 0.96f)
        assertEquals(1f, t.islandBg.alpha, 0.0f)
    }

    @Test fun reduceMotionPolicy() {
        assertEquals(300, MotionPolicy.durationMs(300, 1f))
        try {
            MotionPolicy.appReducedMotion = true
            assertTrue(MotionPolicy.reducedMotion(1f))
            assertEquals(0,
                MotionPolicy.durationMs(300, 1f))
        } finally {
            MotionPolicy.appReducedMotion = false
        }
        assertEquals(300, MotionPolicy.durationMs(300, 1f))
    }

    // ---------- S6: capsule anchor (addendum) ----------

    /** The standing windows' canonical anchor form:
     *  gravity at the dock edge, x = 0, for BOTH
     *  docks — the v150 form every non-landing beat
     *  already used. */
    @Test fun standingAnchorFormBothDocks() {
        assertEquals(CapsuleAnchorForm(
            android.view.Gravity.TOP or
                android.view.Gravity.RIGHT, 0),
            capsuleStandingAnchorForm(false))
        assertEquals(CapsuleAnchorForm(
            android.view.Gravity.TOP or
                android.view.Gravity.LEFT, 0),
            capsuleStandingAnchorForm(true))
    }

    /** The filmed episode, executed at the
     *  derivation level: the 19:38 landing wrote
     *  the standing Mini as gravity 51 / x=1007
     *  (TOP|LEFT + explicit X) while refresh beats
     *  derived gravity 53 / x=0. After the fix the
     *  landing beat and every later beat derive
     *  the SAME form (the derivation takes no edge
     *  input at all), and a window left in the
     *  filmed flipped form is NOT canonical — so
     *  the next standing sync's want differs from
     *  it in gravity and x and the sync applies,
     *  returning the window to the canonical form
     *  with no process restart. */
    @Test fun anchorEpisodeSelfCorrects() {
        val landing = capsuleStandingAnchorForm(false)
        val refresh = capsuleStandingAnchorForm(false)
        val smallHandoff = capsuleStandingAnchorForm(false)
        assertEquals(landing, refresh)
        assertEquals(landing, smallHandoff)
        // The filmed flipped tuple (gravity 51,
        // x=1007, right dock) is not canonical...
        assertFalse(capsuleAnchorFormIsCanonical(
            android.view.Gravity.TOP or
                android.view.Gravity.LEFT, 1007,
            islandLeft = false))
        // ...and the canonical tuple is.
        assertTrue(capsuleAnchorFormIsCanonical(
            landing.gravity, landing.x,
            islandLeft = false))
        // Left dock mirrors: the flipped form there
        // is equally non-canonical.
        assertFalse(capsuleAnchorFormIsCanonical(
            android.view.Gravity.TOP or
                android.view.Gravity.LEFT, 1007,
            islandLeft = true))
        assertTrue(capsuleAnchorFormIsCanonical(
            android.view.Gravity.TOP or
                android.view.Gravity.LEFT, 0,
            islandLeft = true))
    }

    // ---------- S5: monochrome icon ----------

    /** Variant C ships in THIS tree: eyes + smile +
     *  book spine split as evenOdd holes in the
     *  monochrome vector. (Render verified at
     *  approval by Dept: Intent Vault; this reads the
     *  shipped resource back.) */
    @Test fun monochromeIconIsVariantC() {
        val xml = File("app/src/main/res/drawable/" +
            "ic_launcher_monochrome.xml").readText()
        assertTrue(xml.contains("evenOdd"))
        assertTrue("eyes knocked out",
            xml.contains("43.4,47.5"))
        assertTrue("spine split present",
            xml.contains("52.85,70.4"))
    }
}
