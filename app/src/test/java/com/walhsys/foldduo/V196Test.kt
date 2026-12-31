package com.walhsys.foldduo

import org.junit.Assert.*
import org.junit.Test
import com.walhsys.bookcore.search.DescribeCandidate
import com.walhsys.bookcore.search.describeSearchApps as coreDescribeSearchApps

/**
 * v196 (Step 5.1): the Launcher adopts the shared core
 * (intent-core + search-rank). These tests pin the
 * ADOPTION, not the engine's behaviour — behaviour is
 * pinned by IntentEngineTest / V146 / V147 / V192 / V194
 * (unchanged, running against the core through the
 * aliases) and by the frozen golden vectors in
 * shared-core/kotlin/vectors/.
 */
class V196Test {

    @Test fun engineTypesAreTheCoreTypes() {
        assertEquals("com.walhsys.bookcore.intent",
            IntentProfile::class.java.packageName)
        assertEquals("com.walhsys.bookcore.intent",
            IntentEngineCore::class.java.packageName)
        assertEquals("com.walhsys.bookcore.intent",
            IntentRanking::class.java.packageName)
        assertEquals("com.walhsys.bookcore.search",
            DescribeConcept::class.java.packageName)
    }

    @Test fun coreVersionRecorded() {
        // v215: reconciled to the canonical core —
        // BookCore.VERSION was bumped 0.1.0 -> 0.2.0
        // by the Learning Foundation (adopted by the
        // Browser in v0.9.42, Step 5.2). The Launcher
        // compiles the same canonical sources; this
        // assertion now records 0.2.0. Disclosed in
        // the v215 HANDOVER (baseline 13 -> 12).
        // v219: the canonical core's VERSION moved
        // 0.2.0 -> 0.3.0 with the Route B /
        // shared-core work the Launcher compiles
        // (same recorded-value reconciliation as
        // v215's, disclosed in the v219 HANDOVER).
        // v222: 0.3.0 -> 0.4.0 with Engine's Step
        // 5.3 Brick B; same reconciliation,
        // disclosed in the v222 HANDOVER.
        // v223: 0.4.0 -> 0.6.0 after v222 sealed
        // (0.5.0 = Q2 ReleaseState brick, 0.6.0 =
        // Step 5.4 Brick C); same reconciliation,
        // disclosed in the v223 HANDOVER.
        // v224: 0.6.0 -> 0.6.1, the Brick C
        // amendment (log-path canonical form);
        // same reconciliation, disclosed in the
        // v224 HANDOVER.
        // v225 (final): 0.6.1 -> 0.8.0 — the
        // tree advanced past the commissioned
        // 0.7.2 mid-build (0.8.0 = additive
        // token-parity brick, frozen outputs
        // unchanged, md5-verified from this
        // side; see the v225 HANDOVER). The
        // 0.7.2 content is what the bump was
        // commissioned for: 0.7.0 Brick C
        // rotation, 0.7.1 rotation-scan guard,
        // 0.7.2 lineage-resolved fold); same
        // reconciliation, disclosed in the
        // v225 HANDOVER.
        // v226 S2-core: 0.8.0 -> 0.9.0 — the
        // tree advanced again mid-build (0.9.0
        // = the Bridge-Expiry brick: pure
        // decision surfaces in profile-sync,
        // no ingest/fold/verify or persisted-
        // format change; every vector output
        // file md5-identical to the brick's
        // own baseline from this side); same
        // reconciliation, disclosed in the
        // v226 HANDOVER.
        assertEquals("0.20.0",
            com.walhsys.bookcore.BookCore.VERSION)
        assertEquals(IntentEngineCore.PROFILE_FORMAT,
            com.walhsys.bookcore.BookCore.INTENT_PROFILE_FORMAT)
    }

    /** The profile format did NOT change in the move:
     *  same header, same round-trip. A v195 profile on
     *  disk decodes under the core identically (the
     *  golden vectors freeze the exact bytes). */
    @Test fun profileFormatUnchanged() {
        val now = 1_800_000_000_000L
        val p = IntentProfile()
        IntentEngineCore.recordLaunch(p, "com.a", "Tools",
            IntentContext(IntentSurface.SLAB,
                IntentTimeBucket.MORNING, false,
                nowMs = now, hourOfDay = 9))
        val enc = IntentEngineCore.encode(p)
        assertTrue(enc.startsWith("book-intent\t1\t"))
        assertEquals(enc, IntentEngineCore.encode(
            IntentEngineCore.decode(enc)))
    }

    /** One home for the category names: the app's
     *  Categories.all IS the core's list now. */
    @Test fun categoryNamesSingleHome() {
        assertEquals(
            com.walhsys.bookcore.intent.IntentCategories.all,
            Categories.all)
        assertEquals(12, Categories.all.size)
        assertEquals("Social", Categories.all.first())
    }

    /** The whole v146 concept table moved, intact. */
    @Test fun conceptTableMovedIntact() {
        assertEquals(31, describeConcepts.size)
        assertEquals("photos", describeConcepts.first().id)
        assertEquals("accessibility",
            describeConcepts.last().id)
    }

    private val user: android.os.UserHandle by lazy {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val unsafe = unsafeClass.getDeclaredField("theUnsafe")
            .apply { isAccessible = true }.get(null)
        unsafeClass
            .getMethod("allocateInstance", Class::class.java)
            .invoke(unsafe, android.os.UserHandle::class.java)
            as android.os.UserHandle
    }

    private fun app(label: String, pkg: String,
                    cat: String) = AppEntry(
        label, pkg, "$pkg.Main", user, cat, null)

    /** The AppEntry adapter returns the same matches,
     *  same order, same scores as calling the core
     *  directly — and hands back THIS app's entries. */
    @Test fun describeAdapterMatchesCore() {
        val apps = listOf(
            app("Gallery", "com.test.gallery", "Photography"),
            app("Messages", "com.test.messages",
                "Communication"),
            app("Clock", "com.test.clock", "Productivity"))
        val viaAdapter = describeSearchApps(
            apps, "edit my photos")
        val viaCore = coreDescribeSearchApps(
            apps.map { DescribeCandidate(
                it.packageName, it.label, it.category) },
            "edit my photos")
        assertEquals(viaCore.size, viaAdapter.size)
        assertEquals("Gallery", viaAdapter.first().app.label)
        assertEquals(viaCore.first().score,
            viaAdapter.first().score)
        assertEquals(viaCore.first().concept.id,
            viaAdapter.first().concept.id)
        assertSame(apps[0], viaAdapter.first().app)
    }
}
