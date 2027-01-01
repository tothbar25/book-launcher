package com.walhsys.foldduo
import com.walhsys.bookcore.sync.UNDO_WARNING

import com.walhsys.bookcore.intent.ContributionBrain
import com.walhsys.bookcore.intent.DecayedWeight
import com.walhsys.bookcore.intent.IntentSurface
import com.walhsys.bookcore.intent.IntentTimeBucket
import com.walhsys.bookcore.intent.MergedConceptProfile
import com.walhsys.bookcore.search.PredictionKind
import com.walhsys.bookcore.search.PredictiveCandidate
import com.walhsys.bookcore.search.PredictiveContext
import com.walhsys.bookcore.search.PredictiveSearch
import com.walhsys.bookcore.search.StoreTrigger
import com.walhsys.bookcore.sync.CategoryCore
import com.walhsys.bookcore.sync.EpochAction
import com.walhsys.bookcore.sync.EpochFreshness
import com.walhsys.bookcore.sync.PullRequest
import com.walhsys.bookcore.sync.SyncLog
import com.walhsys.bookcore.sync.SyncOpenResult
import com.walhsys.bookcore.sync.broadcastDue
import com.walhsys.bookcore.sync.classifyEpochLanding
import com.walhsys.bookcore.sync.decryptSyncPackage
import com.walhsys.bookcore.sync.epochAction
import com.walhsys.bookcore.sync.filterSyncRecords
import com.walhsys.bookcore.sync.mergeSyncRecords
import com.walhsys.bookcore.sync.oversizedChunkGroups
import com.walhsys.bookcore.sync.parcelBytes
import com.walhsys.bookcore.sync.parseSyncPayload
import com.walhsys.bookcore.sync.parseSyncRecords
import com.walhsys.bookcore.sync.planChunks
import com.walhsys.bookcore.sync.planPull
import com.walhsys.bookcore.sync.serialiseSyncRecords
import com.walhsys.bookcore.sync.softwareAgree
import com.walhsys.bookcore.sync.syncUnb64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.KeyFactory
import java.security.interfaces.ECPrivateKey
import java.security.spec.PKCS8EncodedKeySpec

/**
 * v222 verification — per-section, matching the
 * HANDOVER's section labels.
 *
 * Block A executes the Step-0 golden fixtures
 * (harness/fixtures/v222, captured from v221 code
 * on 27 Dec 2026) against the post-cutover build:
 * the adapter-fidelity leg of the adoption proof.
 * Every place the core's canonical behaviour
 * differs from the v221 record ON PURPOSE is
 * asserted as a NAMED DELTA with the plan rule
 * that intends it — never silently re-baselined.
 * Blocks B1/B2/B3 execute the tier brick through
 * the host's own call paths; Block C executes its
 * line builder; Block D's composition gate is
 * pinned by source scans LABELLED AS PINS (the
 * gate is composition-level Android glue and has
 * no JVM-executable seam — the HANDOVER says so).
 */
class V222Test {

    // ---- shared helpers ---------------------------

    private fun fixture(name: String): String {
        for (p in listOf("harness/fixtures/v222",
            "app/harness/fixtures/v222",
            "../harness/fixtures/v222")) {
            val f = File(p, name)
            if (f.isFile) return f.readText()
        }
        error("fixture $name not found")
    }

    private fun mainSrc(name: String): String {
        for (p in listOf("src/main/java/com/walhsys/foldduo",
            "app/src/main/java/com/walhsys/foldduo")) {
            val f = File(p, name)
            if (f.isFile) return f.readText()
        }
        error("main source $name not found")
    }

    private fun mainSrcFile(name: String): File? {
        for (p in listOf("src/main/java/com/walhsys/foldduo",
            "app/src/main/java/com/walhsys/foldduo")) {
            val f = File(p, name)
            if (f.isFile) return f
        }
        return null
    }

    /** The capture format: category|id|updatedAt|
     *  deleted|k=v,k=v (values carry no commas in
     *  the corpus). */
    private fun rawRecord(line: String): SyncRecord {
        val parts = line.split("|")
        val fields = if (parts[4].isEmpty())
            emptyMap()
        else parts[4].split(",").associate {
            val i = it.indexOf('=')
            it.substring(0, i) to it.substring(i + 1) }
        return SyncRecord(parts[0], parts[1],
            parts[2].toLong(), parts[3] == "1", fields)
    }

    private fun section(text: String, head: String):
            List<String> {
        val lines = text.lines()
        val start = lines.indexOf(head)
        require(start >= 0) { "section $head missing" }
        val out = mutableListOf<String>()
        for (i in start + 1 until lines.size) {
            if (lines[i].startsWith("== ")) break
            if (lines[i].isNotEmpty()) out += lines[i]
        }
        return out
    }

    private fun kv(text: String): Map<String, String> =
        text.lines().filter { it.contains('=') }
            .associate {
                val i = it.indexOf('=')
                it.substring(0, i) to it.substring(i + 1) }

    private val user: android.os.UserHandle by lazy {
        val unsafeClass = Class.forName("sun.misc.Unsafe")
        val unsafe = unsafeClass
            .getDeclaredField("theUnsafe")
            .apply { isAccessible = true }.get(null)
        unsafeClass
            .getMethod("allocateInstance", Class::class.java)
            .invoke(unsafe, android.os.UserHandle::class.java)
            as android.os.UserHandle
    }

    private fun app(label: String, pkg: String,
                    category: String = "Other") =
        AppEntry(label, pkg, "Main", user, category, null)

    // ---- Block A, Step 0/1: the package fixture --

    @Test fun step0PackageParsesVerifiesDecrypts() {
        val payload = fixture("package-payload.txt")
        val envelope = fixture("package-envelope.txt")
        val meta = kv(fixture("package-meta.txt"))
        val parsed = parseSyncPayload(payload)
        assertTrue("payload parses", parsed != null)
        val updates = parsed!!.updates
        assertEquals(4, updates.size)
        // The records inside equal the capture's
        // record list, field for field. (records=
        // is the meta file's last key and spans
        // one line per record.)
        val metaLines = fixture("package-meta.txt")
            .lines()
        val recStart = metaLines.indexOfFirst {
            it.startsWith("records=") }
        val expected = metaLines.drop(recStart)
            .mapIndexed { i, l ->
                if (i == 0) l.removePrefix("records=")
                else l }
            .filter { it.isNotEmpty() }
            .map { rawRecord(it) }
        val actual = updates.map { it.record }
        assertEquals(expected.map { it.category to it.id },
            actual.map { it.category to it.id })
        for ((e, a) in expected.zip(actual)) {
            assertEquals(e.fields, a.fields)
            assertEquals(e.updatedAt, a.updatedAt)
            assertEquals(e.deleted, a.deleted)
        }
        // The have-vector round-trips.
        assertEquals(meta.getValue("have"),
            SyncLog(updates).haveVector().serialise())
        // The envelope opens with the recipient's
        // recorded (throwaway, fixture-only) key and
        // yields the payload byte for byte — the
        // signature check inside decryptSyncPackage
        // is the verification leg.
        val priv = KeyFactory.getInstance("EC")
            .generatePrivate(PKCS8EncodedKeySpec(
                syncUnb64(meta.getValue(
                    "recipientAgreePriv"))))
            as ECPrivateKey
        val opened = decryptSyncPackage(envelope,
            meta.getValue("recipientFingerprint"),
            softwareAgree(priv), null)
        assertTrue("envelope opens: $opened",
            opened is SyncOpenResult.Ok)
        assertEquals(payload.trim(),
            (opened as SyncOpenResult.Ok).payloadText
                .trim())
    }

    // ---- Block A, Step 3: filter / merge corpus --

    @Test fun step0FilterCorpusWithNamedDeltas() {
        val text = fixture("filter-merge.txt")
        val corpus = section(text, "== corpus ==")
            .map { rawRecord(it) }
        val expectedLines = section(text, "== filtered ==")
        val actual = serialiseSyncRecords(
            filterSyncRecords(corpus)).lines()
            .filter { it.isNotEmpty() }
        assertEquals("same record set, same order",
            expectedLines.map { it.split(" ")[1] },
            actual.map { it.split(" ")[1] })
        // NAMED DELTA (plan §A2/§A3, canonical
        // category table): v221's string-fallback
        // stripped shared.cards / shared.identities
        // to EMPTY field sets; the core keeps the
        // sealed payload fields {v, ct, wraps} —
        // the relay copies other apps' sealed
        // records whole. Every other record must be
        // byte-identical to the v221 record.
        val deltaIds = setOf("Y2FyZC0x", "aWQtMQ")
        for ((e, a) in expectedLines.zip(actual)) {
            if (e.split(" ")[1] in deltaIds) {
                assertNotEquals(e, a)
                assertTrue("sealed fields kept: $a",
                    a.contains("Y3Q=") &&
                        a.contains("dg=") &&
                        a.contains("d3JhcHM="))
            } else assertEquals(e, a)
        }
    }

    @Test fun step0MergeCorpusByteEqual() {
        val text = fixture("filter-merge.txt")
        val local = section(text, "== merge-local ==")
            .map { rawRecord(it) }
        val incoming = section(text,
            "== merge-incoming ==").map { rawRecord(it) }
        val (merged, report) = mergeSyncRecords(
            local, incoming,
            setOf("browser.bookmarks",
                "browser.history"),
            now = 100000L)
        assertEquals(section(text, "== merged =="),
            serialiseSyncRecords(merged).lines()
                .filter { it.isNotEmpty() })
        assertEquals(section(text, "== report ==")
            .single(), report.plain())
    }

    // ---- Block A, Step 1: the wire fixture --------

    @Test fun step1WireFixtureByteEqual() {
        val text = fixture("wire.txt")
        val ids = text.lines().first()
            .removePrefix("ids=").split(",")
        val (a, b, c) = Triple(ids[0], ids[1], ids[2])
        val snap = com.walhsys.bookcore.intent
            .ContributionSnapshot(
                originDevice = "dev-fixture",
                brain = ContributionBrain.PERSONAL,
                generatedAtMs = 1700000000000L,
                positive = mapOf(
                    a to DecayedWeight(1.2345,
                        1699999900000L),
                    b to DecayedWeight(0.0009,
                        1699999900000L)),
                negative = mapOf(
                    c to DecayedWeight(2.5,
                        1699999900000L)),
                dontSuggest = setOf(b),
                notNowUntil = mapOf(
                    c to 1700001000000L))
        val fields = com.walhsys.bookcore.sync
            .conceptSyncFields(snap)
        val expectedFields = section(text,
            "== fields ==").associate {
                val i = it.indexOf('=')
                it.substring(0, i) to it.substring(i + 1) }
        assertEquals(expectedFields, fields)
        val back = com.walhsys.bookcore.sync
            .snapshotFromConceptFields("dev-remote",
                fields + mapOf(
                    "origin" to "dev-other",
                    "deadbeefdeadbeef" to "999"),
                1700000050000L,
                com.walhsys.bookcore.sync
                    .knownConceptIds())
        val rt = section(text, "== roundtrip ==")
        fun rtVal(k: String) = rt.first {
            it.startsWith("$k=") }.substring(k.length + 1)
        assertEquals(rtVal("origin"), back.originDevice)
        assertEquals(rtVal("brain"), back.brain.name)
        assertEquals(rtVal("generated").toLong(),
            back.generatedAtMs)
        val pos = rt.filter { it.startsWith("pos ") }
            .associate {
                val kvv = it.substring(4)
                val i = kvv.indexOf('=')
                kvv.substring(0, i) to
                    kvv.substring(i + 1) }
        assertEquals(pos.size, back.positive.size)
        for ((id, v) in pos) {
            val w = back.positive.getValue(id)
            val at = v.substringAfter('@').toLong()
            assertEquals(at, w.updatedAtMs)
            assertEquals(v.substringBefore('@')
                .toDouble(), w.value, 0.0001)
        }
        assertEquals(rtVal("dont"),
            back.dontSuggest.sorted().joinToString(","))
        assertEquals(rtVal("notnow"),
            back.notNowUntil.entries.sortedBy { it.key }
                .joinToString(",") {
                    "${it.key}=${it.value}" })
    }

    // ---- Block A, Step 2: the flip table ----------

    @Test fun step2CategoryFlipTable() {
        val rows = fixture("categories.txt").lines()
            .filter { it.isNotEmpty() }.map {
                val p = it.split("|")
                Triple(p[0], p[1].toBoolean(), p[2]) }
        // The three canonical flips (plan migration
        // rule): HISTORY, INTENT (shared.intent.
        // concepts) and BROWSER_SUGGESTIONS were
        // default-OFF in the v221 enum and are
        // canonical ON in the core. Every other
        // default is unchanged.
        val flips = setOf("browser.history",
            "shared.intent.concepts",
            "browser.suggestions")
        for ((id, v221Default, _) in rows) {
            val canonical = CategoryCore.defaultOn(id)
            if (id in flips) {
                assertFalse("$id was OFF in v221",
                    v221Default)
                assertTrue("$id is canonical ON",
                    canonical)
            } else assertEquals(
                "$id default unchanged",
                v221Default, canonical)
        }
        // Explicit user choices win in BOTH
        // directions over the canonical default.
        assertFalse(CategoryCore.enabled(
            "browser.bookmarks",
            mapOf("browser.bookmarks" to false)))
        assertTrue(CategoryCore.enabled(
            "browser.history",
            mapOf("browser.history" to true)))
        // The host's user-set derivation covers
        // exactly the three toggles the app owns,
        // and the flipped categories follow the
        // canonical default through it.
        val userSet = syncCategoryUserSet(
            shareLauncher = false,
            receiveBrowsing = true,
            receiveProfile = true)
        assertEquals(setOf(
            SyncCategory.LAUNCHER_SUGGESTIONS.id,
            SyncCategory.BROWSER_SUGGESTIONS.id,
            SyncCategory.INTENT_PROFILE.id),
            userSet.keys)
        assertFalse(CategoryCore.enabled(
            SyncCategory.LAUNCHER_SUGGESTIONS.id,
            userSet))
        assertTrue(CategoryCore.enabled(
            "browser.history", userSet))
        // Always-travel: wipe + revocation ride
        // every payload regardless of toggles.
        assertTrue(CategoryCore.alwaysTravelIds
            .containsAll(setOf("shared.wipe",
                "revocation")))
    }

    // ---- Block A, Step 3: deletion proof ----------

    @Test fun step3InTreeCopiesDeleted() {
        for (gone in listOf("SyncCore.kt",
            "SyncLogCore.kt", "SyncAutoCore.kt"))
            assertTrue("$gone deleted",
                mainSrcFile(gone) == null)
        // No main source DEFINES the adopted core
        // functions any more — the production path
        // IS the core (third leg of the proof).
        val dir = mainSrcFile("SyncAliases.kt")
        assertTrue("adapter file present", dir != null)
        val names = listOf("fun mergeSyncRecords(",
            "fun filterSyncRecords(",
            "fun createSyncUpdate(",
            "fun encryptSyncPayload(",
            "fun decryptSyncPackage(",
            "fun classifyEpochLanding(",
            "fun epochAction(",
            "fun planChunks(",
            "fun broadcastDue(")
        val srcDir = dir!!.parentFile
        val offenders = mutableListOf<String>()
        for (f in srcDir.listFiles()!!) {
            if (!f.name.endsWith(".kt")) continue
            val body = f.readText()
            for (n in names)
                if (body.contains(n))
                    offenders += "${f.name}: $n"
        }
        assertEquals("no local definitions remain",
            emptyList<String>(), offenders)
        // The adapter carries the typealiases the
        // app code compiles against.
        val aliases = mainSrc("SyncAliases.kt")
        for (t in listOf("SyncRecord", "SyncLog",
            "SyncCategory", "SyncUpdate",
            "EpochFreshness"))
            assertTrue("typealias $t",
                aliases.contains("typealias $t ="))
    }

    // ---- Block A, Step 4: the §15 matrix ----------

    private fun coreFreshness(epochAt: Long,
            lastContact: Long?): EpochFreshness =
        classifyEpochLanding(epochAt,
            lastContact ?: 0L, 0L)

    private fun coreNeedsConsent(level: Int,
            freshness: EpochFreshness,
            originated: Boolean): Boolean =
        // Composed as production composes it: the
        // originator exemption is the app's own
        // branch ahead of the consent branch.
        !originated && epochAction(freshness, level,
            isOriginator = originated,
            alreadyApplied = false, undone = false,
            recordOnlyChannel = false) ==
            EpochAction.DEFER_CONSENT

    @Test fun step4Section15Matrix() {
        val fx = kv(fixture("section15.txt"))
        // Freshness: the five v221 outcomes hold
        // under the core's three-input form with
        // pairedAt = 0 (the separating pairedAt
        // case is pinned separately below).
        assertEquals(fx["fresh.2000.null"],
            coreFreshness(2000L, null).name)
        assertEquals(fx["fresh.2000.1000"],
            coreFreshness(2000L, 1000L).name)
        assertEquals(fx["fresh.2000.3000"],
            coreFreshness(2000L, 3000L).name)
        assertEquals(fx["fresh.2000.0"],
            coreFreshness(2000L, 0L).name)
        assertEquals(fx["fresh.2000.2000"],
            coreFreshness(2000L, 2000L).name)
        // The separating case (NAMED DELTA, plan
        // §A Step 4): paired AFTER the epoch but
        // spoken to since — v221's two-input form
        // said FRESH; the core says STALE (an epoch
        // predating the pairing cannot be trusted
        // as fresh from this sender).
        assertEquals(EpochFreshness.STALE,
            classifyEpochLanding(2000L, 3000L, 2500L))
        // Consent: the five v221 outcomes hold.
        assertEquals(fx["consent.l1.fresh.remote"]
            .toBoolean(), coreNeedsConsent(1,
            EpochFreshness.FRESH, false))
        assertEquals(fx["consent.l1.stale.remote"]
            .toBoolean(), coreNeedsConsent(1,
            EpochFreshness.STALE, false))
        assertEquals(fx["consent.l3.fresh.remote"]
            .toBoolean(), coreNeedsConsent(3,
            EpochFreshness.FRESH, false))
        assertEquals(fx["consent.l3.stale.origin"]
            .toBoolean(), coreNeedsConsent(3,
            EpochFreshness.STALE, true))
        assertEquals(fx["consent.l2.fresh.origin"]
            .toBoolean(), coreNeedsConsent(2,
            EpochFreshness.FRESH, true))
        // Parse battery (through the app wrapper,
        // which IS the core parse now).
        fun rec(id: String, cats: String, at: Long,
                level: Int, upd: Long = at) =
            SyncRecord(SyncCategory.WIPE.id, id, upd,
                fields = mapOf(
                    "v" to "1", "epoch" to id,
                    "categories" to cats,
                    "at" to at.toString(),
                    "level" to level.toString()))
        // The fixture records nulls as the string
        // "null" (the capture wrote toString()).
        fun parsed(r: SyncRecord): String =
            parseWipeEpoch(r)?.let {
                "${it.id}|${it.categories.sorted()}" +
                    "|${it.at}|${it.level}" } ?: "null"
        assertEquals(fx["parse.l1"], parsed(
            rec("wipe-1000-aa", "learned", 1000L, 1)))
        assertEquals(fx["parse.l2"], parsed(
            rec("wipe-1000-bb",
                "learned,settings,bookmarks",
                1000L, 2)))
        assertEquals(fx["parse.l3"], parsed(
            rec("wipe-1000-cc",
                "learned,bookmarks,history,tabs," +
                    "settings,media,passwords,twofa," +
                    "notes,everything", 1000L, 3)))
        // NAMED DELTA: v221 refused an L1 epoch
        // naming any second category (its local
        // L1 == {learned} rule); the fleet-wide
        // core parse accepts it — level still
        // bounds what an L1 epoch may name via
        // the app's own epoch construction, and a
        // received epoch is applied by category
        // either way.
        assertEquals("wipe-1000-dd|" +
            "[bookmarks, learned]|1000|1",
            parsed(rec("wipe-1000-dd",
                "learned,bookmarks", 1000L, 1)))
        assertEquals(fx["parse.l2-everything"],
            parsed(rec("wipe-1000-ee",
                "learned,everything", 1000L, 2)))
        assertEquals(fx["parse.l3-noeverything"],
            parsed(rec("wipe-1000-ff",
                "learned,bookmarks,history,tabs," +
                    "settings,media,passwords,twofa," +
                    "notes", 1000L, 3)))
        assertEquals(fx["parse.unknown-token"],
            parsed(rec("wipe-1000-gg",
                "learned,cloud", 1000L, 2)))
        assertEquals(fx["parse.at-mismatch"],
            parsed(rec("wipe-1000-hh", "learned",
                1000L, 1, upd = 999L)))
        // NAMED DELTA: v221 required the "wipe-"
        // id prefix; the core requires only that
        // the epoch field equals the record id.
        assertEquals("epoch-1000-ii|[learned]|1000|1",
            parsed(rec("epoch-1000-ii", "learned",
                1000L, 1)))
        // Namespaces (through the app wrapper over
        // the core WipeCat table).
        val l1 = newWipeEpoch(1, emptySet(), 1000L,
            "aa01")
        val settings = newWipeEpoch(2,
            setOf("settings"), 2000L, "bb02")
        // NAMED DELTA: the Intent Profile
        // namespaces moved from the SETTINGS token
        // (v221's local table) to LEARNED
        // (canonical) — a learned epoch now covers
        // the profile; a settings epoch no longer
        // does.
        assertEquals(
            "browser.suggestions," +
                "launcher.suggestions," +
                "shared.intent.concepts," +
                "shared.intent.profile,shared.profile",
            wipeNamespacesFor(l1.categories).sorted()
                .joinToString(","))
        // v234 RE-ORACLE (deliberate, S-CORE):
        // core 0.18.0 (SettingsSync) appends the
        // dedicated "app-settings" namespace to
        // WipeCat.SETTINGS — the settings epoch
        // now covers it too. The brick's handover
        // believed this pinned by no suite; this
        // matrix is the pin, and it moves exactly
        // by that one namespace.
        assertEquals(
            "app-settings,browser.discover," +
                "browser.extensions," +
                "browser.settings",
            wipeNamespacesFor(settings.categories)
                .sorted().joinToString(","))
        // Tombstones: same set as v221 plus the
        // two profile namespaces (the delta above);
        // the core returns them sorted (v221's
        // order was insertion order — cosmetic).
        val tombs = wipeTombstones(l1)
        assertEquals(
            setOf("shared.intent.concepts",
                "browser.suggestions",
                "launcher.suggestions",
                "shared.intent.profile",
                "shared.profile"),
            tombs.map { it.category }.toSet())
        assertTrue(tombs.all { it.deleted &&
            it.id == "wipe:wipe-1000-aa01" })
        // Guard: same values, with the profile
        // namespaces now stamped by the LEARNED
        // epoch (1000), not the settings one.
        // v234 RE-ORACLE (deliberate, S-CORE):
        // app-settings joins the settings epoch's
        // guard at 2000 (the same 0.18.0 addition
        // as the matrix above).
        assertEquals(
            "app-settings=2000," +
                "browser.discover=2000," +
                "browser.extensions=2000," +
                "browser.settings=2000," +
                "browser.suggestions=1000," +
                "launcher.suggestions=1000," +
                "shared.intent.concepts=1000," +
                "shared.intent.profile=1000," +
                "shared.profile=1000",
            wipeGuardByNamespace(listOf(l1, settings))
                .entries.sortedBy { it.key }
                .joinToString(",") {
                    "${it.key}=${it.value}" })
        // Stale-guard rejects: unchanged.
        val guardEpochs = listOf(l1)
        assertEquals(fx["rejects.old-suggestion"]
            .toBoolean(), wipeRejectsRecord(
            SyncRecord("browser.suggestions", "h",
                500L), guardEpochs))
        assertEquals(fx["rejects.new-suggestion"]
            .toBoolean(), wipeRejectsRecord(
            SyncRecord("browser.suggestions", "h",
                1500L), guardEpochs))
        assertEquals(fx["rejects.tombstone"]
            .toBoolean(), wipeRejectsRecord(
            SyncRecord("browser.suggestions", "h",
                500L, deleted = true), guardEpochs))
        assertEquals(fx["rejects.wipe-record"]
            .toBoolean(), wipeRejectsRecord(
            SyncRecord("shared.wipe", "wipe-1",
                500L), guardEpochs))
        assertEquals(fx["rejects.other-ns"]
            .toBoolean(), wipeRejectsRecord(
            SyncRecord("browser.bookmarks", "b",
                500L), guardEpochs))
        // Time scope — NAMED DELTA (rule 2): a
        // non-tombstone row stamped 0 (never
        // stamped) SURVIVES under the core; v221
        // deleted it. Zero means "no stamp", not
        // "before the epoch".
        val rows = listOf(
            SyncRecord("browser.suggestions",
                "zero", 0L),
            SyncRecord("browser.suggestions",
                "at", 1000L),
            SyncRecord("browser.suggestions",
                "after", 1500L),
            SyncRecord("browser.suggestions",
                "tomb", 500L, deleted = true),
            SyncRecord("browser.bookmarks",
                "other", 500L))
        assertEquals("zero,after,tomb,other",
            timeScopedRecords(rows,
                setOf("browser.suggestions"), 1000L)
                .joinToString(",") { it.id })
        assertEquals("after,tomb,other",
            fx["timescoped"])
        // Undo record: byte-identical form.
        val undo = wipeUndoRecord("wipe-1000-aa",
            5000L)
        assertEquals(fx["undo.serialised"],
            serialiseSyncRecords(listOf(undo)))
        assertEquals(fx["undo.parse"],
            parseWipeUndo(undo))
        assertEquals(fx["undo.parse-mismatch"],
            parseWipeUndo(undo.copy(
                updatedAt = 4999L)) ?: "null")
        // The fork, resolved BY FIXTURE: the local
        // persisted event form and the core wire
        // form are NOT byte-equal — the storage
        // codec stays app-side (this build), only
        // decisions moved.
        assertNotEquals(fx["event.local"],
            fx["event.core"])
        val ev = WipeEvent("wipe-1000-aa",
            "Boo(k) Browser",
            setOf("settings", "learned"), 2,
            1000L, 2000L, EpochFreshness.STALE,
            "waiting for your decision in " +
                "Privacy & wipe")
        assertEquals(fx["event.local"], ev.serialise())
        assertEquals(fx["event.local.parse"],
            WipeEvent.parse(ev.serialise())?.let {
                "${it.epochId}|${it.originLabel}|" +
                    "${it.categories.sorted()}|" +
                    "${it.level}|${it.epochAtMs}|" +
                    "${it.landedAtMs}|${it.freshness}|" +
                    it.outcome })
        // UNDO_WARNING adopted: local == core,
        // verbatim (fixture-proven).
        assertEquals(fx["undo.warning.core"],
            com.walhsys.bookcore.sync.UNDO_WARNING)
        assertEquals(fx["undo.warning.local"],
            UNDO_WARNING)
    }

    @Test fun step4PersistedFormsByteEqual() {
        val text = fixture("persisted.txt")
        val blob = section(text, "== wipeEpochs ==")
            .joinToString("\n")
        val parsedLines = (parseSyncRecords(blob)
            ?: emptyList())
            .mapNotNull { parseWipeEpoch(it) }
            .map { "${it.id}|" +
                "${it.categories.sorted()}|" +
                "${it.at}|${it.level}" }
        assertEquals(section(text, "== parsed =="),
            parsedLines)
        // The epoch blob re-serialises byte-equal
        // through the core-backed record path.
        val epochs = (parseSyncRecords(blob)
            ?: emptyList()).mapNotNull {
            parseWipeEpoch(it) }
        assertEquals(blob, serialiseSyncRecords(
            epochs.map { wipeEpochRecord(it) }))
        // Pending + events: app-side persisted
        // forms round-trip byte-equal (the fork
        // outcome — these codecs did NOT move).
        for (line in section(text, "== pending =="))
            assertEquals(line, PendingWipeEpoch
                .parse(line)?.serialise())
        for (line in section(text, "== events =="))
            assertEquals(line, WipeEvent
                .parse(line)?.serialise())
        val pendingParsed = section(text,
            "== pending-parsed ==")
        section(text, "== pending ==").forEachIndexed {
                i, line ->
            val back = PendingWipeEpoch.parse(line)
            assertEquals(pendingParsed[i],
                "${back?.epoch?.id}|" +
                    "${back?.originLabel}|" +
                    "${back?.epoch?.categories
                        ?.sorted()}|" +
                    "${back?.epoch?.level}|" +
                    "${back?.epoch?.at}|" +
                    "${back?.landedAtMs}|" +
                    "${back?.freshness}")
        }
    }

    // ---- Block A, Step 5: planner + pull ----------

    @Test fun step5PublishCoreOnItsOwnTerms() {
        // planner.txt is the retired char-planner's
        // behaviour record (plan §A3) — PublishCore
        // is asserted on ITS terms here, not by
        // comparison to it. parcelBytes is the
        // Binder measure: ~2 bytes per UTF-16 char
        // plus the fixed overhead allowance.
        assertEquals(2_048L, parcelBytes(""))
        assertEquals(2_050L, parcelBytes("a"))
        assertEquals(2_050L, parcelBytes("é"))
        assertEquals(2_054L, parcelBytes("abc"))
        // Coverage + order: every index in exactly
        // one group, order preserved.
        val sizes = IntArray(300) { 5000 }
        val groups = planChunks(sizes, 2000)
        assertEquals((0 until 300).toList(),
            groups.flatten())
        assertTrue(groups.size > 1)
        // A single oversized update travels alone
        // and is REPORTED, never dropped.
        val over = planChunks(
            intArrayOf(500_000, 100, 100), 2000)
        assertEquals(listOf(0), over.first())
        assertEquals(listOf(0),
            oversizedChunkGroups(
                intArrayOf(500_000, 100, 100), 2000))
        // The empty publish plans as one empty
        // group (the have-only package).
        assertEquals(listOf(emptyList<Int>()),
            planChunks(IntArray(0), 500))
        // The gate: due iff the hash differs.
        assertTrue(broadcastDue(null, "h"))
        assertTrue(broadcastDue("a", "b"))
        assertFalse(broadcastDue("h", "h"))
    }

    @Test fun step5PullServesStateAndRetiredEpochs() {
        val payload = fixture("package-payload.txt")
        val updates = parseSyncPayload(payload)!!
            .updates
        val log = SyncLog(updates)
        // A pull for one category serves it PLUS
        // the always-travel categories (the
        // fixture log's revocation record rides).
        val plan = planPull(log, PullRequest(
            "com.walhsys.bookbrowser",
            setOf("launcher.suggestions")))
        assertTrue(plan.categoriesServed.contains(
            "launcher.suggestions"))
        assertTrue(plan.categoriesServed.contains(
            "revocation"))
        assertFalse(plan.categoriesServed.contains(
            "browser.suggestions"))
        assertTrue(plan.lines.isNotEmpty())
        // A retired wipe epoch is never served.
        // (The shell reuses a fixture update's
        // envelope fields with the wipe record
        // swapped in — planPull works on the log's
        // state view, not on signatures.)
        val wipe = wipeEpochRecord(newWipeEpoch(1,
            emptySet(), 1700000000000L, "a1b2c3"))
        val shell = updates.first().copy(
            seq = 99L, prevHash = "prev",
            record = wipe, hash = "wipehash")
        val log2 = SyncLog(updates + shell)
        val plan2 = planPull(log2, PullRequest(
            "com.walhsys.bookbrowser",
            CategoryCore.allIds),
            retiredEpochIds = setOf(wipe.id))
        assertFalse("retired epoch not served",
            plan2.lines.any {
                it.startsWith("shared.wipe") })
        val plan3 = planPull(log2, PullRequest(
            "com.walhsys.bookbrowser",
            CategoryCore.allIds))
        assertTrue("unretired epoch served",
            plan3.lines.any {
                it.startsWith("shared.wipe") })
    }

    @Test fun step5ProviderContractPin() {
        // PIN (composition/Android glue — the
        // provider runs only on device): the two
        // pull methods exist, are dispatched, and
        // are advertised.
        val src = mainSrc("SyncLauncher.kt")
        assertTrue(src.contains(
            "const val SYNC_PROVIDER_PULL = " +
                "\"sync-pull\""))
        assertTrue(src.contains(
            "SYNC_PROVIDER_PULL -> try"))
        assertTrue(src.contains(
            "serveSyncPull(ctx, caller, extras)"))
        assertTrue(src.contains(
            "SYNC_PROVIDER_WIPE_EPOCH -> try"))
        assertTrue(src.contains(
            "serveWipeEpoch(ctx, caller, extras)"))
        // The advertised capabilities (a
        // concatenated literal in the ping reply).
        assertTrue(src.contains(
            "\"sync-pull,wipe-epoch,\""))
    }

    // ---- Block B1: candidate-cap inclusion --------

    private fun predictCtx() = PredictiveContext(
        surface = IntentSurface.INNER_BOOK,
        timeBucket = IntentTimeBucket.AFTERNOON,
        weekend = false, nowMs = 1700000000000L)

    private fun emptyProfile() = MergedConceptProfile(
        brain = ContributionBrain.PERSONAL,
        mergedAtMs = 1700000000000L,
        positive = emptyMap(), negative = emptyMap())

    @Test fun blockB1ExactAppOutsideCapSurfaces() {
        // A 216-app catalogue (Barney's real count
        // at the audit): 215 fillers with heavy use
        // plus the exact app, never used, ranked
        // below the 120-app candidate cap.
        val fillers = (1..215).map { i ->
            app("Filler %03d".format(i),
                "com.filler.%03d".format(i)) }
        val counts = fillers.associate {
            it.packageName to
                (100_000 - it.packageName
                    .substringAfterLast('.').toInt())
        } + ("com.zebra" to 0)
        val zebra = app("Zebra", "com.zebra")
        val zebraTwo = app("Zebra Two", "com.zebra2")
        val apps = fillers + zebra + zebraTwo
        val base = predictiveCandidates(apps, counts,
            emptySet(), deepSettings = emptyList())
        val baseApps = base.filter {
            it.id.startsWith("app:") }
        assertEquals(120, baseApps.size)
        assertFalse("exact app is outside the cap",
            baseApps.any {
                it.id == "app:com.zebra" })
        // The bypass returns exactly the exact app
        // — not the near-name at the same rank.
        val bypass = exactCapBypassCandidates(apps,
            counts, emptySet(), "zebra", base)
        assertEquals(listOf("app:com.zebra"),
            bypass.map { it.id })
        // Scored and surfaced: with the bypass
        // joined, predict() returns the exact app
        // (B1's claim is inclusion; the crowning
        // itself is B3's tier, asserted there).
        val predictions = PredictiveSearch.predict(
            "zebra", base + bypass, emptyProfile(),
            predictCtx(), topK = 6)
        assertTrue(predictions.any {
            it.candidateId == "app:com.zebra" })
        assertFalse(predictions.any {
            it.candidateId == "app:com.zebra2" })
        // An app already inside the cap is not
        // duplicated by the bypass.
        assertTrue(exactCapBypassCandidates(apps,
            counts, emptySet(), "filler 001", base)
            .isEmpty())
    }

    // ---- Block B3: tier host surfaces -------------

    private fun candidate(id: String, label: String,
            concepts: Set<String>, uses: Int,
            pinned: Boolean) = PredictiveCandidate(
        id = id, label = label,
        kind = PredictionKind.DESTINATION,
        conceptIds = concepts, uses = uses,
        pinned = pinned,
        matchWords = label + " " +
            id.substringAfterLast('.'))

    @Test fun blockB3AdversarialBattery() {
        // The 17:51 ruling's battery: pins,
        // interest and uses all set AGAINST the
        // exact app; the exact app must still be
        // index 0 (tier 0, inside predict()).
        val cases = listOf(
            Triple("play games", "Play Games",
                "Play Store"),
            Triple("google", "Google",
                "Google Maps"),
            Triple("settings", "Settings",
                "Settings Backup"),
            Triple("games", "Games",
                "Games Launcher"),
            Triple("work", "Work", "Work Profile"),
            Triple("mail", "Mail", "Gmail"))
        for ((query, exact, rival) in cases) {
            val exactC = candidate("app:com.exact",
                exact, setOf("c-exact"), uses = 0,
                pinned = false)
            val rivalC = candidate("app:com.rival",
                rival, setOf("c-rival"),
                uses = 100_000, pinned = true)
            val profile = MergedConceptProfile(
                brain = ContributionBrain.PERSONAL,
                mergedAtMs = 1700000000000L,
                positive = mapOf("c-rival" to
                    DecayedWeight(50.0,
                        1700000000000L)),
                negative = emptyMap())
            val out = PredictiveSearch.predict(query,
                listOf(rivalC, exactC), profile,
                predictCtx(), topK = 6)
            assertTrue("$query: predictions exist",
                out.isNotEmpty())
            assertEquals("$query: exact app is " +
                "index 0", "app:com.exact",
                out.first().candidateId)
        }
    }

    @Test fun blockB3SuppressionBeforeTier() {
        // A suppressed exact app must NOT be
        // crowned: suppression is applied inside
        // predict() before the tier can promote
        // (the brick's T2 property, executed here
        // through the same core entry the host
        // calls).
        val exactC = candidate("app:com.exact",
            "Mail", setOf("c-mail"), uses = 500,
            pinned = true)
        val other = candidate("app:com.other",
            "Gmail", setOf("c-gmail"), uses = 900,
            pinned = true)
        val suppressed = MergedConceptProfile(
            brain = ContributionBrain.PERSONAL,
            mergedAtMs = 1700000000000L,
            positive = emptyMap(),
            negative = emptyMap(),
            dontSuggest = setOf("c-mail"))
        val out = PredictiveSearch.predict("mail",
            listOf(exactC, other), suppressed,
            predictCtx(), topK = 6)
        assertFalse("dontSuggest exact app absent",
            out.any {
                it.candidateId == "app:com.exact" })
        val notNow = MergedConceptProfile(
            brain = ContributionBrain.PERSONAL,
            mergedAtMs = 1700000000000L,
            positive = emptyMap(),
            negative = emptyMap(),
            notNowUntil = mapOf(
                "c-mail" to 1700001000000L))
        val out2 = PredictiveSearch.predict("mail",
            listOf(exactC, other), notNow,
            predictCtx(), topK = 6)
        assertFalse("notNow exact app absent",
            out2.any {
                it.candidateId == "app:com.exact" })
    }

    @Test fun blockB3GridAccentHalf() {
        // "cafe" typed, "Café" installed -> the
        // exact class (score 0) through the folded
        // compare in predictiveScore.
        assertEquals(0, predictiveScore(
            app("Café", "com.cafe"), "cafe"))
        assertEquals(0, predictiveScore(
            app("Cafe", "com.cafe2"), "cafe"))
        // Unaccented behaviour is bit-identical:
        // the pre-v222 classes on plain labels.
        assertEquals(0, predictiveScore(
            app("Mail", "com.mail"), "mail"))
        assertEquals(200 + "gmail".indexOf("mail"),
            predictiveScore(
                app("Gmail", "com.gmail"), "mail"))
        assertEquals(Int.MAX_VALUE, predictiveScore(
            app("Zebra", "com.zebra"), "mail"))
    }

    @Test fun blockB3BestMatchesTier() {
        // Artefact 1b through the host adapter
        // (describeSearchApps over the core): the
        // audit's mail case — exact "Mail" beats
        // "Gmail" at the same describe score.
        val apps = listOf(
            app("Gmail", "com.test.gmail",
                "Communication"),
            app("Mail", "com.test.mail",
                "Communication"))
        val out = describeSearchApps(apps, "mail")
        assertTrue(out.isNotEmpty())
        assertEquals("com.test.mail",
            out.first().app.packageName)
        // A suppressed exact app never surfaces
        // (the adapter's suppression set is
        // applied before the tier's promotion).
        val out2 = describeSearchApps(apps, "mail",
            suppressed = setOf("com.test.mail"))
        assertFalse(out2.any {
            it.app.packageName == "com.test.mail" })
    }

    @Test fun blockB3PanelRendersCoreOrderPin() {
        // PIN: the typed branch renders the
        // prediction list in the order predict()
        // returned it — no host re-sort exists to
        // undo the tier. (The list is rendered by
        // index from `predictions.items`; the
        // acceptance order is asserted executably
        // in the battery above.)
        val src = mainSrc("MainActivity.kt")
        assertTrue(src.contains(
            "predictions.items"))
        assertFalse("no re-sort of predictions",
            src.contains("predictions.items.sorted") ||
                src.contains(
                    "predictions.items.sortedBy"))
    }

    // ---- Block B2: the Play Store search row ------

    @Test fun blockB2TriggerBattery() {
        val labels = listOf("Camera", "Clock",
            "Gmail", "Maps", "Settings")
        // Audit battery.
        assertTrue("spotify -> row",
            playStoreRowVisible("spotify", labels))
        assertFalse("edit my photos -> describe " +
            "hit suppresses",
            playStoreRowVisible(
                "edit my photos", labels))
        assertFalse("games (uninstalled) -> none",
            playStoreRowVisible("games", labels))
        assertTrue("monopoly go -> row",
            playStoreRowVisible(
                "monopoly go", labels))
        // Installed exact suppresses.
        assertFalse(playStoreRowVisible("spotify",
            labels + "Spotify"))
        // Accent-folded exact suppresses.
        assertFalse(playStoreRowVisible("cafe",
            labels + "Café"))
        // ST17 (HQ-ruled, corrected predicate —
        // shipped in this build): a single-char
        // query whose char starts an installed
        // label's first token suppresses.
        assertFalse("ST17: x + Xbox suppresses",
            playStoreRowVisible("x",
                listOf("Xbox", "Camera")))
        assertFalse(StoreTrigger.evaluate("x",
            listOf("Xbox"), hasDescribeHit = false))
        // ST18 (the scope guard): single-char with
        // NO installed initial match still fires.
        assertTrue("ST18: x + Camera/Clock/Gmail " +
            "fires", playStoreRowVisible("x",
            listOf("Camera", "Clock", "Gmail")))
        assertTrue(StoreTrigger.evaluate("x",
            listOf("Camera", "Clock", "Gmail"),
            hasDescribeHit = false))
        // Shape guards: blank and 5+ tokens never
        // fire.
        assertFalse(playStoreRowVisible(
            "   ", labels))
        assertFalse(playStoreRowVisible(
            "one two three four five", labels))
    }

    @Test fun blockB2LinksAreSearchForm() {
        assertEquals(
            "market://search?q=Monopoly+Go&c=apps",
            playStoreSearchLink("Monopoly Go"))
        assertEquals(
            "https://play.google.com/store/" +
                "search?q=Monopoly+Go&c=apps",
            playStoreWebSearchLink("Monopoly Go"))
        // Never a details/package form (the
        // direct-listing variant stays dropped).
        assertFalse(playStoreSearchLink("Spotify")
            .contains("details"))
        assertFalse(playStoreWebSearchLink(
            "Spotify").contains("details"))
    }

    // ---- Block C: the bounds line -----------------

    @Test fun blockCLineBuilder() {
        assertEquals(
            "capsule-surface shown=true " +
                "top=100 bottom=260",
            capsuleSurfaceLine(true, 100, 260))
        assertEquals(
            "capsule-surface shown=false " +
                "top=0 bottom=0",
            capsuleSurfaceLine(false, 0, 0))
    }

    @Test fun blockCWiringPins() {
        // PINS (composition/dispatch glue — the
        // arithmetic itself is device-only, as
        // the HANDOVER states): the holder, the
        // bottom recording, the sheet-open emission
        // and the per-down pairing all exist, and
        // SearchActivity never emits the line.
        val main = mainSrc("MainActivity.kt")
        assertTrue(main.contains(
            "object CapsuleSurfaceFrame"))
        assertTrue(main.contains(
            "CapsuleSurfaceFrame.bottomPx ="))
        assertTrue(main.contains(
            "CapsuleSurfaceFrame.sheetOpen = " +
                "sheetEra"))
        assertTrue(main.contains(
            "if (CapsuleSurfaceFrame.sheetOpen &&"))
        assertFalse(mainSrc("SearchActivity.kt")
            .contains("capsuleSurfaceLine"))
    }

    // ---- Block D: the sheet-era exclusion ---------

    @Test fun blockDGatePins() {
        // PINS, labelled as pins (the gate is
        // composition-level: no JVM seam executes
        // it; Barney's device acceptance is the
        // executing test — HANDOVER Block D).
        // 1. The ONE gate at the one call site.
        val main = mainSrc("MainActivity.kt")
        assertTrue(main.contains(
            "suspendTouch = searchMode != null &&"))
        assertTrue(main.contains(
            "screen == Screen.Home)"))
        // 2. The default is false everywhere the
        // parameter is declared (v221 identity
        // when the gate is off).
        assertTrue(main.contains(
            "suspendTouch: Boolean = false"))
        assertTrue(mainSrc("CapsuleSurface.kt")
            .contains(
                "suspendTouch: Boolean = false"))
        // 3. The two gated attachments: the root
        // observer is not attached, the expanded
        // catcher is not composed.
        // v241 re-oracle: the observer's attach
        // gate is now the pure
        // capsuleObserverParticipates gate
        // (hostConsumesTouchStream &&
        // !suspendTouch) — suspendTouch still
        // detaches it in every host, which is
        // the property this pin protects;
        // V241Test executes the truth table.
        val surface = mainSrc("CapsuleSurface.kt")
        assertTrue(surface.contains(
            "Box(if (!capsuleObserverParticipates("))
        assertTrue(surface.contains(
            "hostConsumesTouchStream, suspendTouch))"))
        assertTrue(surface.contains(
            "suspendTouch = suspendTouch)"))
        assertTrue(main.contains("!suspendTouch)"))
        // 4. The overlay host never passes the
        // flag (its CapsuleSurface calls keep the
        // default): only the home host's
        // LauncherCapsule forwards it.
        assertFalse(mainSrc("IslandOverlay.kt")
            .contains("suspendTouch"))
    }
}

