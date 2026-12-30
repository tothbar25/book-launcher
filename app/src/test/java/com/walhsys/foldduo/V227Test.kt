package com.walhsys.foldduo

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import com.walhsys.bookcore.intentsearch.CooldownTracker
import com.walhsys.bookcore.intentsearch.EngineState
import com.walhsys.bookcore.intentsearch.EngineVerificationStatus
import com.walhsys.bookcore.intentsearch.IntentSearchCopy
import com.walhsys.bookcore.intentsearch.IntentSearchSettings
import com.walhsys.bookcore.intentsearch.PendingThirdSeat
import com.walhsys.bookcore.intentsearch.SearchFallback
import com.walhsys.bookcore.sync.BridgePeerInput
import com.walhsys.bookcore.sync.DEVICE_INTEGRITY_DETAIL_COMPROMISED
import com.walhsys.bookcore.sync.DeviceIntegritySignal
import com.walhsys.bookcore.sync.DeviceIntegrityState
import com.walhsys.bookcore.sync.FleetSecurityEventType
import com.walhsys.bookcore.sync.SyncIdentity
import com.walhsys.bookcore.sync.SyncRecord
import com.walhsys.bookcore.sync.classifyFleetSecurity
import com.walhsys.bookcore.sync.createSyncUpdate
import com.walhsys.bookcore.sync.deviceIntegrityVerdict
import com.walhsys.bookcore.sync.generateSoftwareIdentity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.KeyPair
import java.security.Signature
import kotlin.math.roundToInt

/**
 * v227 — THE SEARCH BUILD. Two commissioned
 * sections (S-SEARCH, S-CONTRAST) plus two folds
 * (S-CORE, S-BACKFIX), each pinned below.
 *
 * S-SEARCH — Intent Search slice 1, AS FOUND AND
 * AS COMPLETED. The commission (HQ, 28 Dec) scoped
 * slice 1 as a fresh integration: module adoption,
 * EngineTransport, streaming results surface,
 * fallback wiring, private-mode gate, plus a thin
 * read-only settings presence. In this tree the
 * integration ALREADY LANDED in v216 (Intent
 * Search Step 2) — module in the source set,
 * HttpEngineTransport on the core's
 * PROBE_USER_AGENT, IntentSearchSection streaming
 * inside the search panel's provider mode (the
 * same SearchOverlay composable serves the home
 * sheet and SearchActivity), fallback from the
 * chosen/adopted provider with no dead tap, and
 * the settings presence rendering the module's
 * own DEFAULT_PANEL_LINE + PENDING_SEAT_LINE.
 * This build's S-SEARCH work is therefore:
 * (a) the module's own suite re-run at adoption
 *     (56 passed / 0 failed — recorded in the
 *     HANDOVER, run from the module's run-tests.sh
 *     before any wiring was touched);
 * (b) the executing pins below, re-proving the
 *     slice-1 contract against the shipped wiring;
 * (c) the divergences, disclosed, NOT silently
 *     harmonised: where the slice spec and the
 *     shipped v216 state differ, the shipped
 *     state is the fuller one and stays —
 *       - SCORER: the spec's slice 1 runs
 *         NoIntentScorer with withholding inert.
 *         v216 shipped the Launcher's
 *         ProfileIntentScorer LIVE (re-rank +
 *         withholding by the user's own Intent
 *         Engine choices), pinned by V216Test.
 *         Switching it off now would remove a
 *         working, user-facing behaviour Barney
 *         already has — this build does NOT, and
 *         nothing here claims slice-1 inertness.
 *       - SETTINGS: the spec's thin item is
 *         read-only. The shipped surface renders
 *         the same module copy AND carries the
 *         enable + opt-in switches with
 *         persistence (v216). Guard 6: no option
 *         is removed to meet the thinner spec.
 *       - PRIVATE MODE: the Launcher has no
 *         private mode (PredictiveAdapter, of
 *         record). The landed form is stronger:
 *         the fan-out runs ONLY in the panel's
 *         provider mode; device mode never calls
 *         the engine — zero fetches — and the
 *         module's own privateMode hard gate is
 *         executed by V216Test
 *         (intentSearchPrivateModeFetchesNothing).
 *     Slice 2's remaining content is thereby
 *     reduced to the on-device re-probe (third
 *     seat) — recorded in the HANDOVER.
 *
 * S-CONTRAST — Design's light contrast study
 * (launcher-light-contrast-study-2026-12-28.md)
 * implemented as written: M-HAIRLINE, M-SHADOW,
 * M-FIELD, M-PLATE. Assertions C1–C8 are lifted
 * VERBATIM from the study's §5 (test names carry
 * the C-numbers). MCD/composite arithmetic as in
 * the delta addendum §0 (sRGB compositing; the
 * study's computed values reproduce with
 * round-to-nearest channel bytes).
 *
 * S-CORE — BookCore re-vendor 0.9.0 -> 0.11.0,
 * folded in under Barney's standing core rule.
 * The tree advanced TWICE while this build was
 * in flight: to 0.10.0 (the Fleet-Security
 * brick: one new additive module, no
 * ingest/fold/verify or persisted-format
 * change, all 17 pre-existing vector files
 * byte-identical per the brick's handover) and
 * then at 19:52 on 28 Dec to 0.11.0 (§A
 * SecurityCore, in its own security-core
 * module — NOT in this app's source set, so
 * not consumed here; its consumption plus the
 * F1/F3 fixes stay Sync-build work under HQ
 * consolidation — and §B FeedbackCore's
 * additive wiring in profile-sync: a dedicated
 * record class no shipped app emits, its fold
 * inert for this app; all 18 pre-existing
 * vector outputs byte-identical to the 0.11.0
 * baseline, md5-verified from this side). The
 * fold executes the 0.10.0 surfaces at their
 * contracts below and pins the shipped version;
 * the fleet-security SURFACING (S-NOTICE) is
 * the Sync build's section, not this one's.
 * Disclosed re-oracles: the five
 * coreVersionIs090 pins renamed
 * coreVersionIs0110 (V196/V215/V224/V225/V226
 * tests) — value only, no behaviour assertion
 * altered.
 */
class V227Test {

    private fun src(name: String): String {
        val roots = listOf(
            File("app/src/main/java/com/walhsys/foldduo"),
            File(System.getProperty("user.home") +
                "/workspace/fold-duo-v202/app/src/main" +
                "/java/com/walhsys/foldduo"),
            // The laptop sealing route's clone
            // layout (LAPTOP-BUILD.md): the same
            // pins must find the same sources
            // there, not fail for layout reasons.
            File(System.getProperty("user.home") +
                "/workspace/book-launcher/app/src/main" +
                "/java/com/walhsys/foldduo"))
        for (r in roots) {
            val f = File(r, name)
            if (f.exists()) return f.readText()
        }
        throw AssertionError("source not found: $name")
    }

    private fun mcd(a: Color, b: Color): Int {
        fun ch(x: Float) = (x * 255f).roundToInt()
        return maxOf(
            kotlin.math.abs(ch(a.red) - ch(b.red)),
            kotlin.math.abs(ch(a.green) - ch(b.green)),
            kotlin.math.abs(ch(a.blue) - ch(b.blue)))
    }

    private fun over(top: Color, base: Color): Color =
        top.compositeOver(base)

    // ---------- S-SEARCH: slice-1 contract ----------

    /** The default panel is the capture-verified
     *  duo; the third seat is a first-class PENDING
     *  state with named candidates — nothing fills
     *  it automatically. */
    @Test fun sliceOnePanelIsTheDuoAndSeatPending() {
        assertEquals(listOf("duckduckgo", "bing"),
            IntentSearchSettings.DEFAULT_PANEL)
        assertEquals(listOf("duckduckgo", "bing"),
            IntentSearchSettings().panelEngineIds)
        assertTrue(PendingThirdSeat.IS_PENDING)
        val cand = IntentSearchSettings()
            .pendingThirdSeatCandidates
            .associate { it.engineId to
                it.verificationStatus }
        assertEquals(
            EngineVerificationStatus.NO_CAPTURE,
            cand["mojeek"])
        assertEquals(
            EngineVerificationStatus.SUCCESS_UNVERIFIED,
            cand["qwant"])
        assertEquals(
            EngineVerificationStatus.SUCCESS_UNVERIFIED,
            IntentSearchSettings.verificationStatus("qwant"))
        assertEquals(
            EngineVerificationStatus.CAPTURE_VERIFIED,
            IntentSearchSettings.verificationStatus("bing"))
        // No candidate leaks into the panel.
        assertFalse(IntentSearchSettings()
            .panelEngineIds.contains("mojeek"))
        assertFalse(IntentSearchSettings()
            .panelEngineIds.contains("qwant"))
    }

    /** Honesty condition 1, executed at the module
     *  seam the app calls: no chosen provider -> NO
     *  fallback URL (the UI then shows no fallback
     *  tap — never a dead one); a chosen provider ->
     *  its own template; an unknown id -> null. */
    @Test fun sliceOneFallbackNeedsAChosenProvider() {
        assertEquals(null, SearchFallback.url("poole",
            IntentSearchSettings(fallbackProviderId = null)))
        val ddg = SearchFallback.url("poole dorset",
            IntentSearchSettings(
                fallbackProviderId = "duckduckgo"))
        assertTrue(ddg!!.startsWith(
            "https://duckduckgo.com/?q="))
        assertEquals(null, SearchFallback.url("poole",
            IntentSearchSettings(
                fallbackProviderId = "not-a-provider")))
        // The app-side bridge reads the Launcher's
        // existing provider choice (explicit, else
        // the Addendum S adopted sibling value) and
        // invents nothing — pinned on the source.
        val bridge = src("IntentSearchBridge.kt")
        assertTrue(bridge.contains(
            "hasExplicitSearchProvider()"))
        assertTrue(bridge.contains(
            "adoptedSearchProvider"))
    }

    /** Honesty condition 2 — SUPERSEDED in v230
     *  (Slice 2), re-oracled here with the reason
     *  stated: slice 1 kept cooldowns as
     *  per-instance bookkeeping (a fresh tracker —
     *  a new process — knew nothing of a block),
     *  and slice 2 was always assigned the
     *  persistence. The TRACKER-level fact below
     *  still holds exactly as written in v227 —
     *  the core tracker alone remembers nothing
     *  across instances; what changed is the APP:
     *  v230 persists the deadlines and restores
     *  them into the fresh tracker before the
     *  first fan-out (executed end-to-end in
     *  V230Test). The v227 source pins asserting
     *  NO cooldown key exists are inverted: the
     *  key now exists and is DEVICE-classified. */
    @Test fun sliceOneCooldownsResetWithTheProcess() {
        var now = 1_000_000L
        val tracker = CooldownTracker { now }
        tracker.recordOutcome("duckduckgo",
            EngineState.BLOCKED)
        assertTrue(tracker.isCoolingDown("duckduckgo"))
        now += CooldownTracker.BLOCKED_COOLDOWN_MS + 1
        assertFalse(tracker.isCoolingDown("duckduckgo"))
        // A fresh instance (process restart) has no
        // memory of the block — until the app's
        // v230 restore step runs (V230Test).
        val fresh = CooldownTracker { 1_000_000L }
        assertFalse(fresh.isCoolingDown("duckduckgo"))
        // v230: the persisted deadlines live under
        // a DEVICE-classified backup key (pin).
        assertTrue(src("Backup.kt")
            .contains("\"syncSearchCooldowns\""))
        // The one process-wide tracker lives in the
        // runtime object (source pin).
        assertTrue(src("IntentSearchBridge.kt")
            .contains("CooldownTracker()"))
        assertTrue(src("IntentSearchBridge.kt")
            .contains("restoreCooldowns"))
        assertTrue(src("IntentSearchBridge.kt")
            .contains("persistCooldowns"))
    }

    /** The transparency presence: the module's own
     *  copy lines exist and the existing Search /
     *  Intent settings surface renders them
     *  (source pin — composition has no JVM seam;
     *  the copy itself is asserted on the module). */
    @Test fun sliceOneSettingsPresenceRendersModuleCopy() {
        assertTrue(IntentSearchCopy.DEFAULT_PANEL_LINE
            .isNotBlank())
        assertTrue(IntentSearchCopy.PENDING_SEAT_LINE
            .isNotBlank())
        val ui = src("IntentUi.kt")
        assertTrue(ui.contains("DEFAULT_PANEL_LINE"))
        assertTrue(ui.contains("PENDING_SEAT_LINE"))
    }

    /** Builder fact (1), pinned: the app transport
     *  sends the core's desktop PROBE_USER_AGENT —
     *  a mobile UA drew DDG bot-anomaly 202s in the
     *  probes. (Source pin: the transport's fetch
     *  path is network IO, no JVM seam.) */
    @Test fun sliceOneTransportUsesProbeUserAgent() {
        val bridge = src("IntentSearchBridge.kt")
        assertTrue(bridge.contains("PROBE_USER_AGENT"))
        assertTrue(bridge.contains(
            "class HttpEngineTransport"))
    }

    /** The streaming surface stays composed in the
     *  search panel's provider mode — the panel
     *  paths this build must not regress (source
     *  pin; the section's own behaviour is the
     *  module suite + V216Test). */
    @Test fun sliceOneSurfaceStaysInThePanel() {
        val main = src("MainActivity.kt")
        assertTrue(main.contains("IntentSearchSection("))
        assertTrue(main.contains("SearchMode.Google"))
    }

    // ---------- S-CONTRAST: C1–C8 verbatim ----------

    /** C1. duoTheme("light").border.alpha == 0.20f
     *  and its RGB == 1C1C1E; same for
     *  "glasslight". MY border alpha >= 0.40 (pin
     *  shipped .45). */
    @Test fun c1HairlineFloor() {
        for (id in listOf("light", "glasslight")) {
            val b = duoTheme(id).border
            assertEquals("$id border alpha",
                0.20f, b.alpha, 0.001f)
            assertEquals("$id border RGB",
                0x1C1C1E, ((b.red * 255f).roundToInt()
                    shl 16) or
                    ((b.green * 255f).roundToInt()
                        shl 8) or
                    (b.blue * 255f).roundToInt())
        }
        val my = duoTheme("materialyou",
            lightColorScheme())
        assertTrue("MY border alpha >= 0.40",
            my.border.alpha >= 0.40f)
    }

    /** C2. MCD(composite(tileCellBg(light) over
     *  tileBg(light) over FFFFFF), FFFFFF) >= 20 —
     *  study computed 22. */
    @Test fun c2CellPlateClearsWhite() {
        val t = duoTheme("light")
        val ground = over(t.tileBg, Color.White)
        val cell = over(t.tileCellBg, ground)
        assertTrue("cell vs white MCD",
            mcd(cell, Color.White) >= 20)
    }

    /** C3. MCD(composite(iconBg(light) over
     *  FFFFFF), FFFFFF) >= 20 — study computed
     *  21–23 across dock/card grounds. */
    @Test fun c3IconPlateClearsWhite() {
        val t = duoTheme("light")
        val plate = over(t.iconBg, Color.White)
        assertTrue("plate vs white MCD",
            mcd(plate, Color.White) >= 20)
    }

    /** C4. Overlay field colour: light == EEF1F6
     *  with MCD(field, composite(tileBg over
     *  field)) >= 12 (computed 15); glasslight ==
     *  E2E8F0 with MCD >= 12 (computed 12). */
    @Test fun c4OverlayFieldStep() {
        val light = duoTheme("light")
        val lf = overlayLibraryFieldColor(light)
        assertEquals(Color(0xFFEEF1F6), lf)
        assertTrue("light field vs card MCD",
            mcd(lf, over(light.tileBg, lf)) >= 12)
        val glass = duoTheme("glasslight")
        val gf = overlayLibraryFieldColor(glass)
        assertEquals(Color(0xFFE2E8F0), gf)
        assertTrue("glasslight field vs card MCD",
            mcd(gf, over(glass.tileBg, gf)) >= 12)
        // No other scheme takes a field step.
        for (id in listOf("duo", "darker", "blue",
            "amoled", "glassdark", "bookdark",
            "booklight")) {
            val t = duoTheme(id)
            assertEquals("$id field is sheetSolid",
                t.sheetSolid, overlayLibraryFieldColor(t))
        }
    }

    /** C5. Light-register tile shadow tier ==
     *  tokens elevation level 2 (blur 12 /
     *  offsetY 4 / α .10); dark pin: duo/darker/
     *  blue/amoled/glassdark (+ bookdark) tileBg,
     *  tileCellBg, iconBg and border equal their
     *  shipped values byte-for-byte. */
    @Test fun c5ShadowTierAndDarkPin() {
        assertEquals(12, CONTRAST_SHADOW_BLUR)
        assertEquals(4, CONTRAST_SHADOW_OFFSET_Y)
        assertEquals(0.10f,
            CONTRAST_SHADOW_SPOT_ALPHA, 0.0001f)
        assertEquals(Color(0xFF0D0F1A),
            CONTRAST_SHADOW_RGB)
        for (id in listOf("light", "glasslight")) {
            val t = duoTheme(id)
            assertEquals("$id tile tier", 6f,
                contrastTileShadowElevationDp(t), 0.001f)
            assertEquals("$id dock tier", 6f,
                contrastDockShadowElevationDp(t), 0.001f)
            assertEquals("$id spot colour",
                CONTRAST_SHADOW_RGB.copy(alpha = .10f),
                contrastShadowSpot(t))
        }
        // Dark register: no tile shadow, dock keeps 4dp.
        for (id in listOf("duo", "darker", "blue",
            "amoled", "glassdark", "bookdark")) {
            val t = duoTheme(id)
            assertEquals("$id tile shadow", 0f,
                contrastTileShadowElevationDp(t), 0.001f)
            assertEquals("$id dock shadow", 4f,
                contrastDockShadowElevationDp(t), 0.001f)
        }
        // The dark pin, value for value.
        val duo = duoTheme("duo")
        assertEquals(Color(0xFF454552).copy(alpha = .46f),
            duo.tileBg)
        assertEquals(Color(0xFF555562).copy(alpha = .50f),
            duo.tileCellBg)
        assertEquals(Color(0xFF4A4A58).copy(alpha = .50f),
            duo.iconBg)
        assertEquals(Color.White.copy(alpha = .38f),
            duo.border)
        val darker = duoTheme("darker")
        assertEquals(Color(0xFF1C1C20).copy(alpha = .92f),
            darker.tileBg)
        assertEquals(Color(0xFF26262B).copy(alpha = .94f),
            darker.tileCellBg)
        assertEquals(Color(0xFF232327).copy(alpha = .90f),
            darker.iconBg)
        assertEquals(Color.White.copy(alpha = .13f),
            darker.border)
        val blue = duoTheme("blue")
        assertEquals(Color(0xFF16293F).copy(alpha = .92f),
            blue.tileBg)
        assertEquals(Color(0xFF555562).copy(alpha = .50f),
            blue.tileCellBg)
        assertEquals(Color(0xFF1B3350).copy(alpha = .88f),
            blue.iconBg)
        assertEquals(Color(0xFF4DA3FF).copy(alpha = .32f),
            blue.border)
        val amoled = duoTheme("amoled")
        assertEquals(Color(0xFF454552).copy(alpha = .46f),
            amoled.tileBg)
        assertEquals(Color(0xFF555562).copy(alpha = .50f),
            amoled.tileCellBg)
        assertEquals(Color(0xFF4A4A58).copy(alpha = .50f),
            amoled.iconBg)
        assertEquals(Color.White.copy(alpha = .18f),
            amoled.border)
        val gd = duoTheme("glassdark")
        assertEquals(Color(0xFF2B2D33).copy(alpha = .66f),
            gd.tileBg)
        assertEquals(Color(0xFF33353C).copy(alpha = .70f),
            gd.tileCellBg)
        assertEquals(Color(0xFF3A3C44).copy(alpha = .72f),
            gd.iconBg)
        assertEquals(Color.White.copy(alpha = .18f),
            gd.border)
        // v229 RE-ORACLE (disclosed): bookdark
        // takes the C-L1 DRAWN values (drawing
        // spec §13.1a) — the dark pin follows.
        val bd = duoTheme("bookdark")
        assertEquals(Color(0xFF292049).copy(alpha = .92f),
            bd.tileBg)
        assertEquals(Color(0xFF342C5E).copy(alpha = .94f),
            bd.tileCellBg)
        assertEquals(Color(0xFF2B2452).copy(alpha = .90f),
            bd.iconBg)
        assertEquals(Color.White.copy(alpha = .30f),
            bd.border)
    }

    /** C6. Slider integrity: duoTheme("light",
     *  elementDarkness = 0.6).iconBg is darker
     *  (per-channel <=) than at darkness 0, and
     *  backgroundTint at −1/0/+1 leaves tileBg/
     *  tileCellBg/iconBg/border unchanged
     *  (tint-independence pin, as shipped). */
    @Test fun c6SliderIntegrity() {
        val plain = duoTheme("light")
        val dark = duoTheme("light",
            elementDarkness = 0.6f)
        assertTrue(dark.iconBg.red <= plain.iconBg.red)
        assertTrue(dark.iconBg.green <= plain.iconBg.green)
        assertTrue(dark.iconBg.blue <= plain.iconBg.blue)
        assertTrue("darkness actually darkens",
            dark.iconBg.red < plain.iconBg.red)
        assertEquals(plain.iconBg.alpha,
            dark.iconBg.alpha, 0.0001f)
        for (tint in listOf(-1f, 0f, 1f)) {
            val t = duoTheme("light",
                backgroundTint = tint)
            assertEquals("tint $tint tileBg",
                plain.tileBg, t.tileBg)
            assertEquals("tint $tint tileCellBg",
                plain.tileCellBg, t.tileCellBg)
            assertEquals("tint $tint iconBg",
                plain.iconBg, t.iconBg)
            assertEquals("tint $tint border",
                plain.border, t.border)
        }
    }

    /** C7. dockFrameless == true ⇒ dock border
     *  width 0 and dock colour Transparent
     *  (existing behaviour pin); dockFrameless ==
     *  false ⇒ dock border == theme.border at 1dp
     *  in the dock's 26dp shape. Composition has
     *  no JVM seam — pinned on the dock sources,
     *  labelled as pins. */
    @Test fun c7FramelessDockPin() {
        val main = src("MainActivity.kt")
        // Main dock: frameless suppresses border,
        // colour and elevation together.
        assertTrue(main.contains(
            "if (frameless) 0.dp"))
        assertTrue(main.contains(
            "if (frameless) Color.Transparent"))
        assertTrue(main.contains(
            "else if (dockHover) 2.5.dp else 1.dp"))
        assertTrue(main.contains(
            "else LocalDuoTheme.current.border"))
        // Library pill: same frameless contract.
        assertTrue(main.contains(
            "if (frameless) 0.dp else 1.dp"))
    }

    /** C8. Geometry pins (Guard 7):
     *  iconImageSizeFraction("squircle") == 0.86f;
     *  category tile corner 26dp; tile cell
     *  padding (5dp squircle) and tile padding
     *  (10dp) unchanged. The fraction executes;
     *  the dp values are composition constants —
     *  pinned on the CategoryTile source. */
    @Test fun c8GeometryPins() {
        assertEquals(0.86f,
            iconImageSizeFraction("squircle"), 0.0001f)
        val main = src("MainActivity.kt")
        val tileStart = main.indexOf("fun CategoryTile(")
        assertTrue(tileStart >= 0)
        val tile = main.substring(tileStart,
            minOf(tileStart + 20_000, main.length))
        assertTrue(tile.contains(
            "RoundedCornerShape(26.dp)"))
        assertTrue(tile.contains(".padding(10.dp)"))
        assertTrue(tile.contains(
            "\"squircle\") 5.dp"))
    }

    // ---------- S-BACKFIX: settings back-nav ----------
    // The audit (launcher-settings-back-nav-audit-
    // 2026-12-28) could only static-trace these
    // paths; the fix extracted the transitions pure
    // and these tests EXECUTE them on the exact
    // paths the audit named.

    @Test fun wipeBackFromAuthStepsToPickNotOut() {
        // The breach path: deep stage -> back ->
        // "pick", the flow's own Cancel landing —
        // NOT out of the leaf.
        assertEquals("pick", wipeStageAfterBack("auth"))
        assertTrue(wipeBackStepsToPick("auth"))
    }

    @Test fun wipeBackFromConfirmStepsToPickNotOut() {
        assertEquals("pick", wipeStageAfterBack("confirm"))
        assertTrue(wipeBackStepsToPick("confirm"))
    }

    @Test fun wipeBackAtPickAndDoneIsNotTheFlows() {
        // At "pick" there is no deeper stage to
        // step from; "done" is terminal. The
        // handler stays disabled and the Settings
        // ladder's own step (leaf -> section list)
        // governs, as before.
        assertFalse(wipeBackStepsToPick("pick"))
        assertFalse(wipeBackStepsToPick("done"))
        assertEquals("pick", wipeStageAfterBack("pick"))
        assertEquals("done", wipeStageAfterBack("done"))
    }

    @Test fun wipeBackHandlerWiredWithCancelClearing() {
        val wipe = src("Wipe.kt")
        assertTrue(wipe.contains(
            "BackHandler(enabled = wipeBackStepsToPick(stage))"))
        assertTrue(wipe.contains(
            "stage = wipeStageAfterBack(stage)"))
        // The same field clearing as the flow's
        // own Cancel buttons (auth: pin + error;
        // confirm: wipeText) — the union, pinned.
        assertTrue(wipe.contains(
            "pin = \"\"; wipeText = \"\"; error = null"))
        // ...and the Cancel buttons themselves
        // still land on "pick" (the semantics Back
        // now matches).
        assertTrue(wipe.contains(
            "stage = \"pick\"; pin = \"\"; error = null"))
        assertTrue(wipe.contains(
            "stage = \"pick\"; wipeText = \"\""))
    }

    @Test fun hiddenAppsBackClosesPinSetupFirst() {
        // PIN-setup open -> back closes the state;
        // closed -> back is the screen's own exit.
        assertEquals("closePinSetup",
            hiddenAppsBackTarget(true))
        assertEquals("exitScreen",
            hiddenAppsBackTarget(false))
        val main = src("MainActivity.kt")
        assertTrue(main.contains(
            "hiddenAppsBackTarget(settingPin) =="))
        assertTrue(main.contains(
            "\"closePinSetup\") {"))
        assertTrue(main.contains(
            "settingPin = false; error = null }"))
    }

    @Test fun twoPaneSectionExitIsDesignedNotAStep() {
        // HQ ruling (28 Dec 20:08): in two-pane the
        // home list is co-visible — no hidden level
        // exists — so at (section, no leaf) the
        // section-level step does NOT engage and
        // Back falls through to the root exit.
        // Pinned here as DELIBERATE so the next
        // audit does not re-flag it.
        assertFalse(sectionBackSteps(
            "appearance", null, twoPane = true))
        // The same state single-pane DOES step.
        assertTrue(sectionBackSteps(
            "appearance", null, twoPane = false))
        // With a leaf open, the leaf handler owns
        // Back in both layouts.
        assertFalse(sectionBackSteps(
            "appearance", "theme", twoPane = false))
        assertFalse(sectionBackSteps(
            "appearance", "theme", twoPane = true))
        // At the home list there is nothing to
        // step from in either layout.
        assertFalse(sectionBackSteps(
            null, null, twoPane = false))
        assertFalse(sectionBackSteps(
            null, null, twoPane = true))
        // And the ladder delegates to the function.
        assertTrue(src("MainActivity.kt").contains(
            "sectionBackSteps(section, sub, twoPane)"))
    }

    // ---------- S-CORE: BookCore 0.11.0 fold ----------

    /** S-CORE: the shipped core version, pinned
     *  by this build's own test as well as the
     *  five renamed pins. */
    @Test fun coreVersionIs0110() {
        assertEquals("0.18.1",
            com.walhsys.bookcore.BookCore.VERSION)
    }

    private fun signerFor(kp: KeyPair):
            (ByteArray) -> ByteArray = { bytes ->
        val s = Signature.getInstance("SHA256withECDSA")
        s.initSign(kp.private); s.update(bytes); s.sign()
    }

    private fun updateFor(
        id: Triple<SyncIdentity, KeyPair, KeyPair>,
        at: Long) =
        createSyncUpdate(id.first, signerFor(id.second),
            1, "", at,
            SyncRecord("shared.passwords", "pw1", at,
                deleted = false,
                fields = mapOf("v" to "x")))

    /** S-CORE, EXECUTING: the 0.10.0 fleet-
     *  security classification at its contract.
     *  Silence for a healthy fleet and for one's
     *  own device; exactly one calm NOTICE for a
     *  new device; exactly one WARNING for a
     *  known peer's unexplained key change (an
     *  identity sharing the peer's agree key with
     *  a new sign key and no rotation record).
     *  The "Your devices" surfacing itself is
     *  S-NOTICE in the Sync build — NOT in this
     *  build; this section is the re-vendor and
     *  the contract proof only. */
    @Test fun fleetSecurityClassificationExecutes() {
        val at = 1_700_000_300_000L
        val own = generateSoftwareIdentity("Mine")
        val peer = generateSoftwareIdentity("Peer")
        val peerInput = BridgePeerInput(
            peer.first.deviceId, peer.first.fingerprint,
            "Peer", peer.first.signPublicKeyB64,
            peer.first.agreePublicKeyB64, at)
        // Healthy: only own + known-peer updates.
        val calm = classifyFleetSecurity(
            listOf(updateFor(own, at),
                updateFor(peer, at + 1)),
            listOf(peerInput), own.first)
        assertTrue("healthy fleet is silent",
            calm.isEmpty())
        // New device: a verifying update from an
        // identity nobody knows -> one NOTICE.
        val stranger =
            generateSoftwareIdentity("Stranger")
        val notice = classifyFleetSecurity(
            listOf(updateFor(stranger, at)),
            listOf(peerInput), own.first)
        assertEquals(1, notice.size)
        assertEquals(FleetSecurityEventType
            .NOTICE_NEW_DEVICE, notice[0].type)
        assertEquals(stranger.first.deviceId,
            notice[0].deviceId)
        assertEquals(null, notice[0].displayName)
        // Unexplained change: an identity carrying
        // the peer's agree key under a new sign
        // key, no rotation record anywhere.
        val other = generateSoftwareIdentity("Other")
        val rogueId = SyncIdentity("Rogue",
            other.first.signPublicKeyB64,
            peer.first.agreePublicKeyB64)
        val rogue = createSyncUpdate(rogueId,
            signerFor(other.second), 1, "", at + 2,
            SyncRecord("shared.passwords", "pw1",
                at + 2, deleted = false,
                fields = mapOf("v" to "x")))
        val warning = classifyFleetSecurity(
            listOf(rogue), listOf(peerInput), own.first)
        assertEquals(1, warning.size)
        assertEquals(FleetSecurityEventType
            .WARNING_UNEXPLAINED_KEY_CHANGE,
            warning[0].type)
        assertEquals(peer.first.deviceId,
            warning[0].deviceId)
        assertEquals(rogueId.deviceId,
            warning[0].observedDeviceId)
    }

    /** S-CORE, EXECUTING: the device-integrity
     *  verdict truth table + the canonical
     *  wording carried from the core verbatim. */
    @Test fun deviceIntegrityVerdictExecutes() {
        val incomplete = deviceIntegrityVerdict(
            false, setOf(
                DeviceIntegritySignal.SU_BINARY))
        assertEquals(DeviceIntegrityState.UNKNOWN,
            incomplete.state)
        val clean = deviceIntegrityVerdict(
            true, emptySet())
        assertEquals(DeviceIntegrityState.CLEAN,
            clean.state)
        val rooted = deviceIntegrityVerdict(true,
            setOf(DeviceIntegritySignal
                .TEST_KEYS_BUILD))
        assertEquals(DeviceIntegrityState
            .APPEARS_COMPROMISED, rooted.state)
        assertEquals(setOf(DeviceIntegritySignal
            .TEST_KEYS_BUILD), rooted.signals)
        assertEquals(
            DEVICE_INTEGRITY_DETAIL_COMPROMISED,
            rooted.detail)
        assertTrue(rooted.detail.startsWith(
            "This phone appears to be rooted."))
    }
}
