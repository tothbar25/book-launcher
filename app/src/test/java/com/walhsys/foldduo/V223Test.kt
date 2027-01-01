package com.walhsys.foldduo

import com.walhsys.bookcore.ReleaseStates
import com.walhsys.bookcore.ShelfAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * v223: S1 (the zero-query Likely shelf returns
 * INSIDE the search sheet's scroll column —
 * Barney's ruling 27 Dec 23:32, reversing v219
 * T1-D's D1 placement only) and S2 (the cross-promo
 * pass: Settings shelf, one-time setup step,
 * tutorial section — all consuming the shared
 * ReleaseState config, no local table).
 *
 * Executing tests run the real seams: the S-GATES
 * gate functions (the HANDOVER's gate statement is
 * that they are UNCHANGED — so their truth tables
 * are re-executed here), the cross-promo row
 * builders over the core's ReleaseStates, and the
 * backup classification of the new pref key.
 * Composition placement (shelf inside the column,
 * wizard step wiring) has no JVM seam and is
 * pinned by source scans LABELLED AS PINS.
 */
class V223Test {

    private fun mainSrc(name: String): String {
        for (p in listOf("src/main/java/com/walhsys/foldduo",
            "app/src/main/java/com/walhsys/foldduo")) {
            val f = File(p, name)
            if (f.isFile) return f.readText()
        }
        error("main source $name not found")
    }

    // ---------- S1: gates execute unchanged ----------

    @Test fun s1DockGateStillBoundToPublishedBounds() {
        val dock = GateRectF(0f, 100f, 200f, 160f)
        assertTrue(dockGateHit(50f, 120f, dock, false))
        // Outside the published bounds the strip
        // fallback does NOT widen the gate (the
        // S-GATES conviction).
        assertFalse(dockGateHit(50f, 300f, dock, true))
        // Before first layout the fallback stands.
        assertTrue(dockGateHit(50f, 300f, null, true))
        assertFalse(dockGateHit(50f, 300f, null, false))
    }

    @Test fun s1WidgetGateStillExemptsTapOnlyShelf() {
        val bounds = mapOf(7 to GateRectF(0f, 0f, 100f, 100f),
            9 to GateRectF(200f, 0f, 300f, 100f))
        // The exempt (tap-only) widget never gates.
        assertFalse(widgetGateHit(50f, 50f, bounds, setOf(7)))
        // A native hosted widget still gates.
        assertTrue(widgetGateHit(250f, 50f, bounds, setOf(7)))
        // Outside every widget: no gate.
        assertFalse(widgetGateHit(500f, 500f, bounds, setOf(7)))
    }

    @Test fun s1PullDownGateAttributionUnchanged() {
        assertEquals(PullGate.EDIT, pullDownGate(
            true, false, false, false, false, false, 1))
        assertEquals(PullGate.MULTI, pullDownGate(
            false, false, true, false, false, false, 1))
        assertEquals(PullGate.WIDGET, pullDownGate(
            false, false, false, true, false, false, 1))
        assertEquals(PullGate.ISLAND, pullDownGate(
            false, false, false, false, true, false, 1))
        assertEquals(PullGate.DOCK, pullDownGate(
            false, false, false, false, false, true, 1))
        assertEquals(PullGate.PAGE, pullDownGate(
            false, false, false, false, false, false, null))
        assertNull(pullDownGate(
            false, false, false, false, false, false, 3))
        assertEquals("gate-dock", gateStatsId(PullGate.DOCK))
    }

    // ---------- S1: placement PIN ----------

    /** PIN (labelled): composition glue has no JVM
     *  seam — this scan pins that the "Likely right
     *  now" shelf call sits INSIDE the sheet's
     *  scroll column (after the column opens, before
     *  the Suggested branch) and exists exactly
     *  once. The executing acceptance is Barney's
     *  device check: the shelf scrolls away with
     *  the content. */
    @Test fun s1ShelfInsideScrollColumnPin() {
        val src = mainSrc("MainActivity.kt")
        val shelf = src.indexOf("\"Likely right now\"")
        assertTrue(shelf > 0)
        assertEquals(shelf, src.lastIndexOf("\"Likely right now\""))
        val column = src.lastIndexOf(
            "Column(Modifier.heightIn(max = contentMaxDp)", shelf)
        assertTrue(column > 0 && column < shelf)
        val suggested = src.indexOf(
            "// Suggested: ONE row by default", shelf)
        assertTrue(suggested > shelf)
    }

    // ---------- S2: rows derive from the shared table ----------

    @Test fun s2ShelfRowsOrderHostOmitted() {
        val rows = crossPromoShelfRows(emptySet())
        // v231 re-oracle (S-CORE fold, BookCore
        // 0.14.0): the ReleaseStates roster gains
        // the Mail row (Engine's deliberate
        // releasestate re-freeze, specced in
        // DATA-PACKS-HANDOVER) — the shelf is the
        // shared table minus the host, so mail
        // joins the rows after messenger.
        assertEquals(listOf("browser", "vault", "keyboard",
            "wallet", "messenger", "mail"),
            rows.map { it.entry.id })
        val forward = crossPromoForwardRows(emptySet())
        assertEquals(listOf("extension", "walhsys"),
            forward.map { it.entry.id })
        // Shelf + forward, in order, IS the shared
        // table minus the host — no local table.
        assertEquals(
            ReleaseStates.ALL.map { it.id }
                .filter { it != CROSS_PROMO_HOST_ID },
            (rows + forward).map { it.entry.id })
    }

    @Test fun s2ActionsDerivedFromState() {
        val none = crossPromoShelfRows(emptySet())
            .associateBy { it.entry.id }
        // On Play, not installed → the Play path.
        assertEquals(ShelfAction.GET_ON_PLAY, none["browser"]!!.action)
        assertEquals("https://play.google.com/store/apps/details" +
            "?id=com.walhsys.bookbrowser", none["browser"]!!.entry.playUrl)
        assertEquals(ShelfAction.GET_ON_PLAY, none["vault"]!!.action)
        // Not on Play → Coming soon, no store link.
        assertEquals(ShelfAction.COMING_SOON, none["keyboard"]!!.action)
        assertNull(none["keyboard"]!!.entry.playUrl)
        assertEquals(ShelfAction.COMING_SOON, none["wallet"]!!.action)
        assertEquals(ShelfAction.COMING_SOON, none["messenger"]!!.action)
        // Installed → Open.
        val withBrowser = crossPromoShelfRows(
            setOf("com.walhsys.bookbrowser")).associateBy { it.entry.id }
        assertEquals(ShelfAction.OPEN, withBrowser["browser"]!!.action)
        // A sideloaded test build of a not-on-Play
        // app does NOT become Open (the brick's
        // resolve rule — its honest state stands).
        val withKeyboard = crossPromoShelfRows(
            setOf("com.walhsys.bookkeyboard")).associateBy { it.entry.id }
        assertEquals(ShelfAction.COMING_SOON,
            withKeyboard["keyboard"]!!.action)
        // Forward entries: plain states, never links.
        val forward = crossPromoForwardRows(
            setOf("com.walhsys.bookbrowser"))
            .associateBy { it.entry.id }
        assertEquals(ShelfAction.PLANNED, forward["extension"]!!.action)
        assertEquals(ShelfAction.IN_THE_WORKS, forward["walhsys"]!!.action)
        assertNull(forward["extension"]!!.entry.playUrl)
        assertNull(forward["walhsys"]!!.entry.playUrl)
    }

    @Test fun s2ActionLabelsExact() {
        assertEquals("Open", crossPromoActionLabel(ShelfAction.OPEN))
        assertEquals("Get it on Google Play",
            crossPromoActionLabel(ShelfAction.GET_ON_PLAY))
        assertEquals("Coming soon",
            crossPromoActionLabel(ShelfAction.COMING_SOON))
        assertEquals("Planned", crossPromoActionLabel(ShelfAction.PLANNED))
        assertEquals("In the works",
            crossPromoActionLabel(ShelfAction.IN_THE_WORKS))
    }

    @Test fun s2SetupRowsSuppressAdvantageByState() {
        val setup = crossPromoSetupRows(emptySet())
            .associateBy { it.entry.id }
        // v231 re-oracle (S-CORE fold, BookCore
        // 0.14.0): the setup rows are the same
        // roster minus the host — the Mail row
        // joins them, as on the shelf.
        assertEquals(listOf("browser", "vault", "keyboard",
            "wallet", "messenger", "mail"),
            crossPromoSetupRows(emptySet()).map { it.entry.id })
        assertNotNull(setup["browser"]!!.advantage)
        assertNotNull(setup["vault"]!!.advantage)
        // §5.5: the not-yet-released siblings show
        // their one-liner ONLY on setup cards.
        assertNull(setup["keyboard"]!!.advantage)
        assertNull(setup["wallet"]!!.advantage)
        assertNull(setup["messenger"]!!.advantage)
        // The shelf keeps their lines (future-framed
        // / honestly-stated, as the spec permits).
        val shelf = crossPromoShelfRows(emptySet())
            .associateBy { it.entry.id }
        assertNotNull(shelf["keyboard"]!!.advantage)
        assertNotNull(shelf["wallet"]!!.advantage)
        assertNotNull(shelf["messenger"]!!.advantage)
    }

    @Test fun s2DeckCopySpots() {
        assertEquals("Every Boo(k) app is complete on its own. " +
            "Nothing here is required, and nothing switches " +
            "on by itself — you add an app when you want " +
            "what it does.", CROSS_PROMO_FOOTER)
        assertTrue(CROSS_PROMO_EXPLAINER.contains(
            "Messenger is separate by design"))
        assertTrue(CROSS_PROMO_INTRO_SETUP.startsWith(
            "Boo(k) is a family of apps that work as one"))
        // walhsys is lowercase everywhere (core's
        // own display name, Barney's rule).
        val walhsys = crossPromoForwardRows(emptySet())
            .first { it.entry.id == "walhsys" }
        assertEquals("walhsys", walhsys.entry.displayName)
        val messenger = crossPromoShelfRows(emptySet())
            .first { it.entry.id == "messenger" }
        assertTrue(messenger.advantage!!.contains("carried sealed"))
    }

    // ---------- S2: shown-once key + wizard shape ----------

    @Test fun s2CrossPromoKeyIsDeviceClassified() {
        assertTrue(BACKUP_DEVICE_KEYS.contains(
            "crossPromoStepShownV223"))
        assertFalse(BACKUP_EXPORT_KEYS.containsKey(
            "crossPromoStepShownV223"))
        assertNotNull(classifyBackupKey("crossPromoStepShownV223"))
    }

    @Test fun s2WizardShape() {
        assertEquals(5, WIZARD_TOTAL_STEPS)
        assertEquals(3, WIZARD_PROMO_STEP)
        assertTrue(WIZARD_PROMO_STEP < WIZARD_TOTAL_STEPS - 1)
    }

    /** PIN (labelled): the wizard/tutorial wiring
     *  is composition glue — this scan pins that
     *  the promo step renders the deck, the skip
     *  label switches to the spec's "Not now" on
     *  it, and the tutorial opens the section
     *  outside its step flow. */
    @Test fun s2SurfaceWiringPins() {
        val wizard = mainSrc("SetupWizard.kt")
        assertTrue(wizard.contains("CrossPromoSetupStep()"))
        assertTrue(wizard.contains("WIZARD_PROMO_STEP) \"Not now\""))
        assertTrue(wizard.contains("markCrossPromoStepShown()"))
        val tutorial = mainSrc("Tutorial.kt")
        assertTrue(tutorial.contains("CrossPromoTutorialSection()"))
        assertTrue(tutorial.contains("showTogether"))
        val main = mainSrc("MainActivity.kt")
        assertTrue(main.contains("sub == \"moreapps\""))
        assertTrue(main.contains("CrossPromoShelf()"))
    }

    // ---------- version ----------

    // v224: RENAMED + RE-ORACLED from versionIs223
    // (disclosed in the v224 HANDOVER): this test
    // pins the CURRENT build's version code and
    // changelog head, not v223's features, so the
    // pin moves with the build — 230 / 0.224.0.
    // v225: renamed from versionIs224 — this
    // test pins the CURRENT build's version code
    // and changelog head, not v223's/v224's
    // features, so the pin moves with the build
    // (the v224 precedent), disclosed in the
    // v225 HANDOVER.
    // v226: renamed from versionIs225 — same
    // current-build pin, same precedent,
    // disclosed in the v226 HANDOVER.
    // v228: renamed from versionIs227 — same
    // current-build pin, same precedent,
    // disclosed in the v228 HANDOVER.
    // v229: renamed from versionIs228 — same
    // current-build pin, same precedent,
    // disclosed in the v229 HANDOVER.
    // v230: renamed from versionIs229 — same
    // current-build pin, same precedent,
    // disclosed in the v230 HANDOVER.
    // v231: renamed from versionIs230 — same
    // current-build pin, same precedent,
    // disclosed in the v231 HANDOVER.
    // v233: renamed from versionIs232 — same
    // current-build pin, same precedent,
    // disclosed in the v233 HANDOVER.
    // v234: renamed from versionIs233 — same
    // current-build pin, same precedent,
    // disclosed in the v234 HANDOVER.
    // v235: renamed from versionIs234 — same
    // current-build pin, same precedent,
    // disclosed in the v235 HANDOVER.
    // v237: renamed from versionIs236 — same
    // current-build pin, same precedent,
    // disclosed in the v237 HANDOVER.
    // v238: renamed from versionIs237 — same
    // current-build pin, same precedent,
    // disclosed in the v238 HANDOVER.
    // v239: renamed from versionIs238 — same
    // precedent, disclosed in the v239 HANDOVER.
    // v240: renamed from versionIs239 — same
    // precedent, disclosed in the v240 HANDOVER.
    // v243: renamed from versionIs242 — same
    // precedent, disclosed in the v243 HANDOVER.
    @Test fun versionIs243() {
        assertEquals(249, CURRENT_VERSION_CODE)
        assertEquals("0.243.0", changelogEntries.first().version)
        assertEquals(249, changelogEntries.first().code)
    }
}
