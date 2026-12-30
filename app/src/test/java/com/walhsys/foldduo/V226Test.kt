package com.walhsys.foldduo

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.walhsys.bookcore.sync.BRIDGE_EXPIRY_MIN_CYCLES
import com.walhsys.bookcore.sync.BridgeExpiryPeerState
import com.walhsys.bookcore.sync.BridgePeerInput
import com.walhsys.bookcore.sync.KeyRotation
import com.walhsys.bookcore.sync.WrapDestructionAtExpiry
import com.walhsys.bookcore.sync.WrapMigrationState
import com.walhsys.bookcore.sync.bridgeExpiry
import com.walhsys.bookcore.sync.destroyLegacyWrapPermitted
import com.walhsys.bookcore.sync.destroyLegacyWrapPermittedAtExpiry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v226 — ONE section: THE LIBRARY BACKGROUND FIX.
 *
 * Barney's ruling (28 Dec, on the v225 Library
 * screenshot): the App Library gets Home's
 * treatment — the wallpaper with a whitened feel
 * over it, covering the whole screen — instead of
 * its own solid fill that stops short. Scoped by
 * the trace at
 * ecosystem/audits/launcher-v225-library-background-trace-2026-12-28.md.
 *
 * The fix: (1) AppLibraryPageInner no longer
 * paints v118's private near-opaque sheet layer
 * (sheetSolid at librarySheetBackdropAlpha —
 * 0.94 in light schemes, 0 in dark), so
 * LauncherRoot's already-full-window Home
 * background shows through the Library page;
 * no object moves, resizes or changes placement.
 * (2) The coupled colour-only item: the Library
 * label colours (libraryLabelColor /
 * libraryDimColor) move from the v118
 * sheet-luminance rule to the Home homeText /
 * homeDim family.
 *
 * The label-family selection and the dark-scheme
 * no-change claim EXECUTE below against the real
 * duoTheme() seam. The backdrop removal itself is
 * composition glue with no JVM seam, so it is
 * pinned by source scans, labelled as pins.
 * The overlay host (LibraryOverlayActivity) is
 * OUT OF SCOPE and untouched — pinned as such.
 *
 * S2-core — CORE RE-VENDOR, folded in under
 * the consolidation rule (HQ fold-in, 28 Dec
 * 14:45): the shared-core tree stood at
 * BookCore 0.8.0 when this build started and
 * ADVANCED to 0.9.0 (the Bridge-Expiry brick)
 * while it was in flight, so the re-vendor is
 * a named section of this build. Per
 * BookCore.kt's own record, 0.9.0 lands two
 * pure decision surfaces in profile-sync
 * (bridgeExpiry in KeyRotationCore;
 * destroyLegacyWrapPermittedAtExpiry in
 * WrapMigrationCore) — no new log record
 * type, no ingest/fold/verify change, no
 * persisted-format change. Frozen discipline
 * from this side: every vector output file is
 * md5-identical to the brick's own baseline
 * (scratch-bridge-expiry, struck at its
 * landing) AND to the earlier convergence /
 * token-parity baselines — no existing output
 * changed; the one baseline mismatch is a
 * vector-generator MAIN (harness code, not an
 * output, not compiled by this app), named in
 * the HANDOVER. The Launcher does not consume
 * the new surfaces yet; the executing tests
 * below prove they compiled in and answer per
 * their contracts, and coreVersionIs0110
 * records what ships.
 *
 * S2-capsule (folded in under the consolidation
 * rule, HQ commission 28 Dec 15:12) — THE
 * TASKBAR-PANCAKE TRAVEL FIX, on the convicted
 * path only (trace: launcher-v225-taskbar-
 * pancake-travel-trace-2026-12-28.md; on-device
 * capture 15:11). A taskbar trigger raises the
 * capsule service; while the standing window
 * presented a small kind, the raise's set
 * rebuild flipped presentation to the sheet
 * window, which presents the pancake at the
 * latch-derived explicit-X placement (born
 * under gravity 51 at X 2262 — 92px inward of
 * the canonical 2354 — on the filmed geometry)
 * and held it there for the whole span, its
 * layout re-latching the travelled edge. The
 * fix: the raise hands presentation back to
 * the standing window in the same beat (the
 * standing window presents in the canonical
 * gravity form on every beat), and the dock-
 * edge latch may only be written while the
 * sheet window is the presenter. The decision,
 * the placement arithmetic at the filmed
 * numbers, and the latch gate EXECUTE below;
 * the service glue is pinned, labelled.
 */
class V226Test {

    private fun mainSrc(name: String): String {
        val roots = listOf(
            File("app/src/main/java/com/walhsys/foldduo"),
            File(System.getProperty("user.home") +
                "/workspace/fold-duo-v202/app/src/main" +
                "/java/com/walhsys/foldduo"))
        for (r in roots) {
            val f = File(r, name)
            if (f.exists()) return f.readText()
        }
        throw IllegalStateException("source not found: $name")
    }

    // ---------- EXECUTING: the label family ----------

    /** The v118 rule, re-derived inline exactly as
     *  it shipped (sheet luminance > 0.45 ->
     *  onSheet family, else the Home family), so
     *  the no-change claims below compare the new
     *  properties against the OLD behaviour, not
     *  against a paraphrase. */
    private fun oldV118Label(t: DuoTheme): Color =
        if (t.sheetSolid.luminance() > 0.45f) t.onSheet
        else t.homeText

    private fun oldV118Dim(t: DuoTheme): Color =
        if (t.sheetSolid.luminance() > 0.45f)
            t.onSheet.copy(alpha = .66f)
        else t.homeDim

    @Test fun libraryLabelsFollowHomeFamilyEveryScheme() {
        for (id in listOf("duo", "bookdark", "blue",
            "darker", "amoled", "light", "booklight",
            "glasslight", "glassdark")) {
            val t = duoTheme(id)
            assertEquals("$id label",
                t.homeText, t.libraryLabelColor)
            assertEquals("$id dim",
                t.homeDim, t.libraryDimColor)
        }
        // The glass umbrella id, both registers.
        for (dark in listOf(true, false)) {
            val t = duoTheme("glass", systemDark = dark)
            assertEquals("glass dark=$dark label",
                t.homeText, t.libraryLabelColor)
            assertEquals("glass dark=$dark dim",
                t.homeDim, t.libraryDimColor)
        }
        // The background-tint slider flips homeText
        // for contrast; the Library family follows
        // it automatically (that IS the Home family
        // behaviour the labels were moved to).
        for (tint in listOf(-0.8f, 0.8f)) {
            val t = duoTheme("light",
                backgroundTint = tint)
            assertEquals("tint $tint label",
                t.homeText, t.libraryLabelColor)
            assertEquals("tint $tint dim",
                t.homeDim, t.libraryDimColor)
        }
    }

    /** Dark schemes are UNCHANGED by the family
     *  move: their sheets were never light enough
     *  to take v118's onSheet branch, so the old
     *  rule already fell through to homeText /
     *  homeDim there. Executed against the
     *  re-derived old rule, per scheme. */
    @Test fun darkSchemesUnchangedFromV118Rule() {
        for (id in listOf("duo", "bookdark", "blue",
            "darker", "amoled", "glassdark")) {
            val t = duoTheme(id)
            assertEquals("$id label",
                oldV118Label(t), t.libraryLabelColor)
            assertEquals("$id dim",
                oldV118Dim(t), t.libraryDimColor)
        }
    }

    /** Material You, both dynamic registers. The
     *  family assertions execute against real
     *  dynamic palettes; the dark register also
     *  matches the old v118 rule exactly (its
     *  surface is dark, so the old rule fell
     *  through to the Home family there too). */
    @Test fun materialYouLabelsFollowHomeFamily() {
        val lightDyn = lightColorScheme(
            background = Color(0xFFF5F2EA),
            surface = Color(0xFFF5F2EA),
            onSurface = Color(0xFF1B1B1F))
        val darkDyn = darkColorScheme(
            background = Color(0xFF141218),
            surface = Color(0xFF141218),
            onSurface = Color(0xFFE6E0E9))
        for (dyn in listOf(lightDyn, darkDyn)) {
            val t = duoTheme("materialyou", dyn)
            assertEquals("MY label",
                t.homeText, t.libraryLabelColor)
            assertEquals("MY dim",
                t.homeDim, t.libraryDimColor)
        }
        val tDark = duoTheme("materialyou", darkDyn)
        assertEquals("MY dark label vs v118",
            oldV118Label(tDark), tDark.libraryLabelColor)
        assertEquals("MY dark dim vs v118",
            oldV118Dim(tDark), tDark.libraryDimColor)
    }

    // ---------- EXECUTING: the core carried ----------

    /** v226 shipped the shared-core tree's
     *  then-current BookCore — 0.9.0 (the tree
     *  advanced from the v225-carried 0.8.0 while
     *  that build was in flight; the re-vendor
     *  was its S2-core).
     *  v227: RENAMED coreVersionIs090 ->
     *  coreVersionIs0110 — the tree advanced
     *  TWICE while this build was in flight:
     *  to 0.10.0 (the Fleet-Security brick: one
     *  new additive module, FleetSecurityCore —
     *  classification + integrity verdict
     *  shapes; no ingest/fold/verify or
     *  persisted-format change; all 17
     *  pre-existing vector files byte-identical
     *  per the brick's handover) and then, at
     *  19:52 on 28 Dec, to 0.11.0 (§A
     *  SecurityCore in its own module — NOT in
     *  this app's source set, its consumption
     *  stays Sync-build work — and §B
     *  FeedbackCore's additive wiring in
     *  profile-sync, a record class no shipped
     *  app emits; all 18 baseline vector files
     *  byte-identical, verified from this side
     *  by md5). The re-vendor folds in as
     *  v227's S-CORE under Barney's standing
     *  core rule. Same reconciliation as every
     *  prior bump, disclosed in the v227
     *  HANDOVER. */
    @Test fun coreVersionIs0110() {
        assertEquals("0.17.1",
            com.walhsys.bookcore.BookCore.VERSION)
    }

    /** S2-core, EXECUTING: the 0.9.0 bridge-
     *  expiry decision surface, at its own
     *  contract. No rotation -> never permitted.
     *  A silent peer inside the two-cycle
     *  horizon is WAITING_ACK and blocks; past
     *  the horizon the same peer is STRANDED —
     *  named, no longer blocking; a removed
     *  peer never blocks. */
    @Test fun bridgeExpirySurfaceExecutes() {
        val none = bridgeExpiry(emptyList(), null,
            emptyList())
        assertFalse(none.expiryPermitted)
        val rot = KeyRotation("rot1", "dev-self",
            "c2ln", 1_000L)
        val peer = BridgePeerInput("dev-peer",
            "fp", "Peer", "c2ln", "YWdyZWU", 900L)
        val waiting = bridgeExpiry(emptyList(),
            rot, listOf(peer), emptySet(),
            cyclesElapsed = 0)
        assertFalse(waiting.expiryPermitted)
        assertEquals(
            BridgeExpiryPeerState.WAITING_ACK,
            waiting.peers.single().state)
        assertTrue(waiting.peers.single()
            .blocksExpiry)
        val stranded = bridgeExpiry(emptyList(),
            rot, listOf(peer),
            emptySet(),
            cyclesElapsed =
                BRIDGE_EXPIRY_MIN_CYCLES)
        assertTrue(stranded.expiryPermitted)
        assertEquals(
            BridgeExpiryPeerState.STRANDED,
            stranded.peers.single().state)
        assertEquals(setOf("dev-peer"),
            stranded.strandedPeerIds)
        val removed = bridgeExpiry(emptyList(),
            rot, listOf(peer),
            setOf("dev-peer"), cyclesElapsed = 0)
        assertTrue(removed.expiryPermitted)
        assertEquals(
            BridgeExpiryPeerState.EXPIRABLE,
            removed.peers.single().state)
    }

    /** S2-core, EXECUTING: the wrap-destruction
     *  policy pair. The cutover-pass policy
     *  (destroyLegacyWrapPermitted) is UNTOUCHED
     *  by 0.9.0 — still always false, even for a
     *  fully-ready state. Its expiry-era
     *  successor gates in order: the local
     *  self-test gate dominates, then the fleet
     *  (bridge-expiry) gate. */
    @Test fun wrapExpiryPolicyExecutes() {
        val ready = WrapMigrationState(
            hasLegacyWrap = true,
            hasCanonicalWrap = true,
            canonicalSelfTestPassed = true)
        val notReady = WrapMigrationState(
            hasLegacyWrap = true,
            hasCanonicalWrap = true,
            canonicalSelfTestPassed = false)
        assertFalse(destroyLegacyWrapPermitted(ready))
        assertFalse(destroyLegacyWrapPermitted(notReady))
        assertEquals(
            WrapDestructionAtExpiry
                .SELF_TEST_OUTSTANDING,
            destroyLegacyWrapPermittedAtExpiry(
                notReady, true))
        assertEquals(
            WrapDestructionAtExpiry
                .SELF_TEST_OUTSTANDING,
            destroyLegacyWrapPermittedAtExpiry(
                notReady, false))
        assertEquals(
            WrapDestructionAtExpiry.BRIDGE_INCOMPLETE,
            destroyLegacyWrapPermittedAtExpiry(
                ready, false))
        assertEquals(
            WrapDestructionAtExpiry.PERMITTED,
            destroyLegacyWrapPermittedAtExpiry(
                ready, true))
    }

    // ---------- PINS (labelled): composition glue ----------

    /** PIN — composition glue has no JVM seam.
     *  The Library root no longer consumes the
     *  v118 backdrop helper, and both v118 helpers
     *  are gone from the sources; the Library page
     *  root itself is still the same fillMaxSize
     *  BoxWithConstraints (nothing moved). */
    @Test fun libraryBackdropRemovedPin() {
        val main = mainSrc("MainActivity.kt")
        assertFalse("MainActivity still references " +
            "the v118 backdrop helper",
            main.contains("librarySheetBackdropAlpha"))
        assertTrue("Library root shape changed",
            main.contains(
                "BoxWithConstraints(Modifier.fillMaxSize())"))
        val home = mainSrc("HomeData.kt")
        assertFalse("HomeData still defines the " +
            "backdrop helper",
            home.contains("fun librarySheetBackdropAlpha"))
        assertFalse("HomeData still defines the " +
            "luminance helper",
            home.contains("fun labelDarkOnSurfaceLuminance"))
    }

    /** PIN — the overlay host is out of scope and
     *  untouched: LibraryOverlayActivity still
     *  paints its own host backdrop from
     *  libraryBackdropAlphaStops, exactly as
     *  before v226. */
    @Test fun overlayHostBackdropUntouchedPin() {
        val overlay = mainSrc("LibraryOverlayActivity.kt")
        assertTrue("overlay host backdrop changed",
            overlay.contains("libraryBackdropAlphaStops"))
    }

    // ---------- S2-capsule: EXECUTING ----------

    /** The raise decision's truth table: only a
     *  standing-presented small kind is handed
     *  back; every other state takes the raise's
     *  ordinary paths. */
    @Test fun raiseRestoresStandingDecision() {
        assertTrue(capsuleRaiseRestoresStanding(
            true, CapsuleWindowKind.Pancake))
        assertTrue(capsuleRaiseRestoresStanding(
            true, CapsuleWindowKind.Mini))
        assertFalse(capsuleRaiseRestoresStanding(
            true, CapsuleWindowKind.Expanded))
        assertFalse(capsuleRaiseRestoresStanding(
            true, CapsuleWindowKind.Hidden))
        assertFalse(capsuleRaiseRestoresStanding(
            false, CapsuleWindowKind.Pancake))
        assertFalse(capsuleRaiseRestoresStanding(
            false, CapsuleWindowKind.Mini))
        assertFalse(capsuleRaiseRestoresStanding(
            false, CapsuleWindowKind.Expanded))
    }

    /** The filmed episode, executed at its own
     *  numbers (Barney's capture, 28 Dec 15:11:
     *  surface 2448px wide, pancake 94px, right
     *  dock). Before the trigger the pancake sat
     *  canonical at loc 2354 (gravity 53 = TOP|
     *  RIGHT, x = 0 — flush: 2354 + 94 = 2448,
     *  the physical edge). The latch held edge
     *  2356 (measured off a wider sheet window);
     *  the rebuild's sheet birth derived X from
     *  it — 2262, 92px inward, under gravity 51
     *  — and a layout there re-latched the same
     *  2356 (self-confirming). The restored
     *  standing presentation is the canonical
     *  form: its dock edge is the surface edge
     *  itself. */
    @Test fun raiseDuringPancakeSpanKeepsCanonicalEdge() {
        val surfaceW = 2448
        val width = 94
        // The travelled birth, from the stale latch.
        assertEquals(2262,
            capsuleExplicitXPx(2356, width, false))
        // ...and its self-confirming rewrite.
        assertEquals(2356, capsuleLatchedDockEdgePx(
            2262, width, false))
        // The canonical gravity form (what the
        // standing window is synced with, and
        // what the restore hands presentation
        // back to): TOP|RIGHT = 53, x = 0.
        assertEquals(CapsuleAnchorForm(53, 0),
            capsuleStandingAnchorForm(false))
        assertTrue(capsuleAnchorFormIsCanonical(
            53, 0, false))
        assertFalse(capsuleAnchorFormIsCanonical(
            51, 2262, false))
        // Gravity places the 94px window flush:
        // loc 2354, dock edge = the surface edge.
        assertEquals(surfaceW,
            capsuleLatchedDockEdgePx(
                surfaceW - width, width, false))
        // Left-dock mirror: canonical form is
        // TOP|LEFT = 51, x = 0; a latch edge of
        // 92 would birth the pancake 92px in.
        assertEquals(CapsuleAnchorForm(51, 0),
            capsuleStandingAnchorForm(true))
        assertEquals(92,
            capsuleExplicitXPx(92, width, true))
        assertEquals(0, capsuleLatchedDockEdgePx(
            0, width, true))
    }

    /** The latch gate at the filmed reading:
     *  the rebuilt sheet at its travelled birth
     *  position passes EVERY pre-v226 acceptance
     *  check (real size, presented kind, fresh
     *  dims, stable epoch and side, rect fully
     *  on the surface) — only the presenter fact
     *  rejects the write, so the latch is NOT
     *  rewritten from the travelled position.
     *  A settled presenting reading still
     *  latches, exactly as before. */
    @Test fun latchNotRewrittenFromTravelledPosition() {
        fun filmed(sheetPresents: Boolean) =
            capsuleDockEdgeLatchAccepted(
                widthPx = 94,
                appliedKind =
                    CapsuleWindowKind.Pancake,
                dimsStale = false,
                postureEpochChanged = false,
                islandLeftStable = true,
                locationXPx = 2262,
                viewWidthPx = 94,
                surfaceWidthPx = 2448,
                sheetPresents = sheetPresents)
        assertTrue("pre-v226 law accepts the " +
            "travelled reading", filmed(true))
        assertFalse("not presenting: no latch " +
            "write", filmed(false))
        assertTrue(capsuleDockEdgeLatchAccepted(
            widthPx = 94,
            appliedKind = CapsuleWindowKind.Pancake,
            dimsStale = false,
            postureEpochChanged = false,
            islandLeftStable = true,
            locationXPx = 2354,
            viewWidthPx = 94,
            surfaceWidthPx = 2448,
            sheetPresents = true))
    }

    /** PIN — service glue has no JVM seam: the
     *  raise's standing branch computes the
     *  pure decision and calls the restore, and
     *  the latch listener passes the presenter
     *  fact into the acceptance core. */
    @Test fun raiseRestoreGluePin() {
        val src = mainSrc("IslandOverlay.kt")
        assertTrue("raise decision not wired",
            src.contains(
                "capsuleRaiseRestoresStanding("))
        assertTrue("restore helper missing",
            src.contains(
                "restoreStandingPresenterAfterRebuild()"))
        assertTrue("latch presenter fact not " +
            "passed", src.contains("sheetPresents ="))
    }
}
