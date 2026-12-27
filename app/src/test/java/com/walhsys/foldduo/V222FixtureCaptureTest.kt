package com.walhsys.foldduo
import com.walhsys.bookcore.sync.SYNC_REVOCATION_CATEGORY
import com.walhsys.bookcore.sync.UNDO_WARNING

import com.walhsys.bookcore.intent.ContributionBrain
import com.walhsys.bookcore.intent.ContributionSnapshot
import com.walhsys.bookcore.intent.DecayedWeight
import com.walhsys.bookcore.sync.conceptSyncFields
import com.walhsys.bookcore.sync.createSyncUpdate
import com.walhsys.bookcore.sync.encryptSyncPayload
import com.walhsys.bookcore.sync.filterSyncRecords
import com.walhsys.bookcore.sync.generateSoftwareIdentity
import com.walhsys.bookcore.sync.knownConceptIds
import com.walhsys.bookcore.sync.mergeSyncRecords
import com.walhsys.bookcore.sync.parseSyncRecords
import com.walhsys.bookcore.sync.serialiseSyncPayload
import com.walhsys.bookcore.sync.serialiseSyncRecords
import com.walhsys.bookcore.sync.snapshotFromConceptFields
import com.walhsys.bookcore.sync.softwareSign
import com.walhsys.bookcore.sync.syncB64
import org.junit.Test
import java.io.File

/**
 * v222 Step 0 — GOLDEN FIXTURE CAPTURE (v221 code).
 *
 * This class is NOT an assertion suite: run once,
 * before the Commission-2 cutover, with
 * -Dv222.capture=1, it records the v221 sync
 * implementation's outputs over fixed inputs into
 * harness/fixtures/v222/. V222Test then executes
 * the SAME inputs against the post-cutover
 * (profile-sync core) code and compares — the
 * adapter-fidelity leg of the adoption proof
 * (plan §A4.1 leg 2). Without the property the
 * single test returns immediately, so the file is
 * inert in every later suite run. The fixtures are
 * committed; never regenerate them from post-
 * cutover code (that would re-baseline the proof).
 */
class V222FixtureCaptureTest {

    private fun fixtureDir(): File {
        for (p in listOf("harness/fixtures/v222",
            "app/harness/fixtures/v222",
            "../harness/fixtures/v222")) {
            val d = File(p)
            if (d.parentFile?.isDirectory == true ||
                File(p.split("/").first()).isDirectory) {
                d.mkdirs()
                if (d.isDirectory) return d
            }
        }
        error("no fixture dir resolvable")
    }

    private fun write(name: String, text: String) {
        File(fixtureDir(), name).writeText(text)
    }

    /** Raw record line for fixture INPUTS (the
     *  production serialiser filters, so inputs are
     *  recorded in this plain shape and re-parsed by
     *  both the capture and the verification). */
    private fun rawLine(r: SyncRecord): String {
        val f = r.fields.entries.sortedBy { it.key }
            .joinToString(",") { "${it.key}=${it.value}" }
        return listOf(r.category, r.id,
            r.updatedAt.toString(),
            if (r.deleted) "1" else "0", f)
            .joinToString("|")
    }

    @Test fun capture() {
        if (System.getProperty("v222.capture") != "1")
            return
        capturePackage()
        captureFilterMerge()
        captureWire()
        capturePlanner()
        captureSection15()
        capturePersisted()
        captureCategories()
    }

    // ---- (a) a built sync package ----------------

    private fun capturePackage() {
        val (sender, senderKeys, _) =
            generateSoftwareIdentity("Launcher Fixture")
        val (recipient, _, recipientKeys) =
            generateSoftwareIdentity("Browser Fixture")
        val records = listOf(
            SyncRecord(
                SyncCategory.LAUNCHER_SUGGESTIONS.id,
                "com.example.alpha", 1700000001000L,
                fields = mapOf(
                    "label" to "Alpha",
                    "package" to "com.example.alpha",
                    "reason" to "Often")),
            SyncRecord(
                SyncCategory.BROWSER_SUGGESTIONS.id,
                "news.example", 1700000002000L,
                fields = mapOf(
                    "host" to "news.example",
                    "title" to "News",
                    "reason" to "Often",
                    "visits" to "7")),
            SyncRecord(
                SyncCategory.INTENT.id,
                "concept-weights", 1700000003000L,
                fields = mapOf(
                    "0123456789abcdef" to "500",
                    "n:fedcba9876543210" to "250",
                    "z:0011223344556677" to "1")),
            SyncRecord(SYNC_REVOCATION_CATEGORY,
                "deadbeefdeadbeef", 1700000004000L,
                fields = mapOf(
                    "revokedAt" to "1700000004000",
                    "fingerprint" to
                        "DEAD-BEEF-DEAD-BEEF")))
        var prev = "genesis"
        val updates = records.mapIndexed { i, r ->
            createSyncUpdate(sender,
                softwareSign(senderKeys.private),
                (i + 1).toLong(), prev,
                1700000010000L + i, r)
                .also { prev = it.hash }
        }
        val log = SyncLog(updates)
        val payload = serialiseSyncPayload(updates,
            log.haveVector())
        val envelope = encryptSyncPayload(payload,
            listOf(
                SyncCategory.LAUNCHER_SUGGESTIONS.id,
                SyncCategory.BROWSER_SUGGESTIONS.id,
                SyncCategory.INTENT.id,
                SYNC_REVOCATION_CATEGORY),
            sender,
            sign = softwareSign(senderKeys.private),
            deviceRecipients = listOf(recipient),
            recoveryKeyNormalised = null,
            createdAt = 1700000020000L)
        write("package-payload.txt", payload)
        write("package-envelope.txt", envelope)
        write("package-meta.txt", buildString {
            append("senderSignPub=")
                .append(sender.signPublicKeyB64).append("\n")
            append("senderAgreePub=")
                .append(sender.agreePublicKeyB64).append("\n")
            append("recipientSignPub=")
                .append(recipient.signPublicKeyB64).append("\n")
            append("recipientAgreePub=")
                .append(recipient.agreePublicKeyB64)
                .append("\n")
            append("recipientAgreePriv=")
                .append(syncB64(
                    recipientKeys.private.encoded))
                .append("\n")
            append("recipientFingerprint=")
                .append(recipient.fingerprint).append("\n")
            append("have=")
                .append(log.haveVector().serialise())
                .append("\n")
            append("records=")
                .append(records.joinToString("\n") {
                    rawLine(it) }).append("\n")
        })
    }

    // ---- (b) filter / merge corpus ---------------

    private fun corpus(): List<SyncRecord> = listOf(
        SyncRecord("browser.bookmarks", "bm-web",
            1000L, fields = mapOf(
                "url" to "https://example.com/a",
                "title" to "A")),
        SyncRecord("browser.bookmarks", "bm-file",
            1000L, fields = mapOf(
                "url" to "file:///etc/passwd",
                "title" to "F")),
        SyncRecord("browser.bookmarks", "bm-secret",
            1000L, fields = mapOf(
                "url" to "https://example.com/b",
                "title" to "B",
                "password" to "hunter2")),
        SyncRecord("browser.history", "hist-1",
            1000L, fields = mapOf(
                "url" to "https://example.com/h",
                "title" to "H")),
        SyncRecord("browser.settings", "settings",
            1000L, fields = mapOf(
                "searchProviderId" to "google",
                "deviceGeometry" to "fold",
                "homepage" to "https://example.com")),
        SyncRecord("browser.discover", "discover",
            1000L, fields = mapOf(
                "weatherPlace" to "Poole",
                "weatherLat" to "50.7")),
        SyncRecord("launcher.suggestions", "com.ex.a",
            1000L, fields = mapOf(
                "label" to "A", "package" to "com.ex.a",
                "reason" to "Often",
                "apiKey" to "zzz")),
        SyncRecord("browser.suggestions", "host.ex",
            1000L, fields = mapOf(
                "host" to "host.ex", "title" to "T",
                "reason" to "Often", "visits" to "3")),
        SyncRecord("shared.intent.concepts",
            "concept-weights", 1000L,
            fields = mapOf(
                "0123456789abcdef" to "500",
                "not-a-count" to "abc")),
        SyncRecord("browser.extensions",
            "extensions", 1000L,
            fields = mapOf(
                "ext@one" to "One",
                "bad key!" to "Nope")),
        SyncRecord("browser.media", "media-1",
            1000L, fields = mapOf(
                "url" to "https://example.com/v",
                "title" to "V", "host" to "example.com",
                "kind" to "video",
                "positionSec" to "42",
                "durationSec" to "100",
                "note" to "dropme")),
        SyncRecord("shared.passwords", "pw-1",
            1000L, fields = mapOf(
                "v" to "1", "ct" to "CIPHER",
                "wraps" to "WRAP",
                "host" to "leak.example")),
        SyncRecord("shared.cards", "card-1",
            1000L, fields = mapOf(
                "v" to "1", "ct" to "CIPHER",
                "wraps" to "WRAP")),
        SyncRecord("shared.identities", "id-1",
            1000L, fields = mapOf(
                "v" to "1", "ct" to "CIPHER",
                "wraps" to "WRAP")),
        SyncRecord("shared.intent.profile",
            "intent-profile", 1000L,
            fields = mapOf(
                "v" to "1", "ct" to "CIPHER",
                "wraps" to "WRAP",
                "name" to "Plain")),
        SyncRecord("shared.intent.profile",
            "profile", 1000L,
            fields = mapOf(
                "name" to "Legacy",
                "email" to "a@example.com",
                "ssn" to "drop")),
        SyncRecord("shared.profile",
            "intent-profile", 1000L,
            fields = mapOf(
                "v" to "1", "ct" to "OLDCIPHER",
                "wraps" to "WRAP", "extra" to "x")),
        SyncRecord("keyboard.suggestions", "kb-1",
            1000L, fields = mapOf(
                "host" to "kb.example")),
        SyncRecord("foo.bar", "nope", 1000L,
            fields = mapOf("x" to "y")),
        SyncRecord("shared.wipe", "wipe-1000-aa",
            1000L, fields = mapOf(
                "v" to "1", "epoch" to "wipe-1000-aa",
                "categories" to "learned",
                "at" to "1000", "level" to "1")),
        SyncRecord("browser.bookmarks", "bm-gone",
            900L, deleted = true))

    private fun captureFilterMerge() {
        val c = corpus()
        val filtered = filterSyncRecords(c)
        val local = listOf(
            SyncRecord("browser.bookmarks", "bm-web",
                500L, fields = mapOf(
                    "url" to "https://example.com/old",
                    "title" to "Old")),
            SyncRecord("browser.history", "hist-1",
                2000L, fields = mapOf(
                    "url" to "https://example.com/h2",
                    "title" to "H2")))
        val incoming = listOf(
            SyncRecord("browser.bookmarks", "bm-web",
                1500L, fields = mapOf(
                    "url" to "https://example.com/new",
                    "title" to "New")),
            SyncRecord("browser.history", "hist-1",
                1500L, fields = mapOf(
                    "url" to "https://example.com/hx",
                    "title" to "HX")),
            SyncRecord("browser.bookmarks", "bm-new",
                1500L, fields = mapOf(
                    "url" to "https://example.com/n",
                    "title" to "N")),
            SyncRecord("browser.settings",
                "settings", 1500L, fields = mapOf(
                    "searchProviderId" to "ddg")))
        val (merged, report) = mergeSyncRecords(
            local, incoming,
            setOf("browser.bookmarks",
                "browser.history"),
            now = 100000L)
        write("filter-merge.txt", buildString {
            append("== corpus ==\n")
            c.forEach { append(rawLine(it)).append("\n") }
            append("== filtered ==\n")
            append(serialiseSyncRecords(filtered))
            append("\n== merge-local ==\n")
            local.forEach { append(rawLine(it)).append("\n") }
            append("== merge-incoming ==\n")
            incoming.forEach {
                append(rawLine(it)).append("\n") }
            append("== merged ==\n")
            append(serialiseSyncRecords(merged))
            append("\n== report ==\n")
            append(report.plain()).append("\n")
        })
    }

    // ---- (c) wire adapter -------------------------

    private fun captureWire() {
        val ids = knownConceptIds().sorted()
        val a = ids[0]; val b = ids[1]; val cId = ids[2]
        val snap = ContributionSnapshot(
            originDevice = "dev-fixture",
            brain = ContributionBrain.PERSONAL,
            generatedAtMs = 1700000000000L,
            positive = mapOf(
                a to DecayedWeight(1.2345, 1699999900000L),
                b to DecayedWeight(0.0009, 1699999900000L)),
            negative = mapOf(
                cId to DecayedWeight(2.5, 1699999900000L)),
            dontSuggest = setOf(b),
            notNowUntil = mapOf(cId to 1700001000000L))
        val fields = conceptSyncFields(snap)
        val withOrigin = fields + mapOf(
            "origin" to "dev-other",
            "deadbeefdeadbeef" to "999")
        val back = snapshotFromConceptFields(
            "dev-remote", withOrigin, 1700000050000L,
            knownConceptIds())
        write("wire.txt", buildString {
            append("ids=").append(listOf(a, b, cId)
                .joinToString(",")).append("\n")
            append("== fields ==\n")
            fields.entries.sortedBy { it.key }.forEach {
                append(it.key).append("=")
                    .append(it.value).append("\n") }
            append("== roundtrip ==\n")
            append("origin=").append(back.originDevice)
                .append("\n")
            append("brain=").append(back.brain.name)
                .append("\n")
            append("generated=").append(back.generatedAtMs)
                .append("\n")
            back.positive.entries.sortedBy { it.key }
                .forEach {
                    append("pos ").append(it.key)
                        .append("=").append(it.value.value)
                        .append("@")
                        .append(it.value.updatedAtMs)
                        .append("\n") }
            back.negative.entries.sortedBy { it.key }
                .forEach {
                    append("neg ").append(it.key)
                        .append("=").append(it.value.value)
                        .append("@")
                        .append(it.value.updatedAtMs)
                        .append("\n") }
            append("dont=").append(
                back.dontSuggest.sorted()
                    .joinToString(",")).append("\n")
            append("notnow=").append(
                back.notNowUntil.entries
                    .sortedBy { it.key }
                    .joinToString(",") {
                        "${it.key}=${it.value}" })
                .append("\n")
        })
    }

    // ---- (d) the old char planner -----------------

    private fun capturePlanner() {
        // RETIRED at the v222 cutover: the old
        // char-cap planner (planSyncPublishChunks)
        // was deleted with SyncAutoCore and has no
        // core namesake — PublishCore replaces it
        // (plan §A3). planner.txt stays in the
        // fixture archive as the v221 behaviour
        // record; V222Test asserts PublishCore on
        // its own terms and never re-derives this
        // file. (The capture as a whole stays
        // guarded off — see the class header.)
    }

    // ---- (e) §15 scenarios (v221 outcomes) --------

    /** FROZEN v221 formulas (epochFreshness /
     *  epochNeedsConsent as they stood in Wipe.kt
     *  at v221), inlined at the v222 cutover ONLY
     *  so this file still compiles: the fixtures
     *  under harness/fixtures/v222 were captured
     *  from the real v221 functions on 27 Dec 2026,
     *  before any deletion. Re-running the capture
     *  after v222 would record these replicas'
     *  outputs, not v221's — the capture stays
     *  guarded off (see the class header). */
    private fun v221EpochFreshness(epochAtMs: Long,
            lastContactAtMs: Long?): EpochFreshness =
        if (lastContactAtMs != null &&
            lastContactAtMs > 0L &&
            epochAtMs >= lastContactAtMs)
            EpochFreshness.FRESH
        else EpochFreshness.STALE

    private fun v221EpochNeedsConsent(
            epoch: WipeEpoch,
            freshness: EpochFreshness,
            originatedHere: Boolean): Boolean {
        if (originatedHere) return false
        if (freshness == EpochFreshness.STALE)
            return true
        if (epoch.level >= 3) return true
        return false
    }

    private fun captureSection15() {
        val sb = StringBuilder()
        fun line(k: String, v: Any?) {
            sb.append(k).append("=")
                .append(v.toString()).append("\n")
        }
        // freshness (rule 3, local 2-input form)
        line("fresh.2000.null", v221EpochFreshness(2000L, null))
        line("fresh.2000.1000", v221EpochFreshness(2000L, 1000L))
        line("fresh.2000.3000", v221EpochFreshness(2000L, 3000L))
        line("fresh.2000.0", v221EpochFreshness(2000L, 0L))
        line("fresh.2000.2000", v221EpochFreshness(2000L, 2000L))
        // consent (rules 4-5, local form)
        fun ep(level: Int) = WipeEpoch("wipe-1-x",
            setOf("learned"), 1000L, level)
        line("consent.l1.fresh.remote",
            v221EpochNeedsConsent(ep(1),
                EpochFreshness.FRESH, false))
        line("consent.l1.stale.remote",
            v221EpochNeedsConsent(ep(1),
                EpochFreshness.STALE, false))
        line("consent.l3.fresh.remote",
            v221EpochNeedsConsent(ep(3),
                EpochFreshness.FRESH, false))
        line("consent.l3.stale.origin",
            v221EpochNeedsConsent(ep(3),
                EpochFreshness.STALE, true))
        line("consent.l2.fresh.origin",
            v221EpochNeedsConsent(ep(2),
                EpochFreshness.FRESH, true))
        // epoch record parse battery
        fun rec(id: String, cats: String, at: Long,
                level: Int, upd: Long = at) =
            SyncRecord(SyncCategory.WIPE.id, id, upd,
                fields = mapOf(
                    "v" to "1", "epoch" to id,
                    "categories" to cats,
                    "at" to at.toString(),
                    "level" to level.toString()))
        fun parse(k: String, r: SyncRecord) {
            val e = parseWipeEpoch(r)
            line("parse.$k", e?.let {
                "${it.id}|${it.categories.sorted()}" +
                    "|${it.at}|${it.level}" })
        }
        parse("l1", rec("wipe-1000-aa", "learned",
            1000L, 1))
        parse("l2", rec("wipe-1000-bb",
            "learned,settings,bookmarks", 1000L, 2))
        parse("l3", rec("wipe-1000-cc",
            "learned,bookmarks,history,tabs," +
                "settings,media,passwords,twofa," +
                "notes,everything", 1000L, 3))
        parse("l1-extra", rec("wipe-1000-dd",
            "learned,bookmarks", 1000L, 1))
        parse("l2-everything", rec("wipe-1000-ee",
            "learned,everything", 1000L, 2))
        parse("l3-noeverything", rec("wipe-1000-ff",
            "learned,bookmarks,history,tabs," +
                "settings,media,passwords,twofa,notes",
            1000L, 3))
        parse("unknown-token", rec("wipe-1000-gg",
            "learned,cloud", 1000L, 2))
        parse("at-mismatch", rec("wipe-1000-hh",
            "learned", 1000L, 1, upd = 999L))
        parse("no-prefix", rec("epoch-1000-ii",
            "learned", 1000L, 1))
        // namespaces / tombstones / guard
        val l1 = newWipeEpoch(1, emptySet(), 1000L,
            "aa01")
        val settings = newWipeEpoch(2,
            setOf("settings"), 2000L, "bb02")
        line("ns.l1", wipeNamespacesFor(l1.categories)
            .sorted().joinToString(","))
        line("ns.settings", wipeNamespacesFor(
            settings.categories).sorted()
            .joinToString(","))
        line("tombstones.l1", wipeTombstones(l1)
            .joinToString(",") {
                "${it.category}:${it.id}:${it.deleted}" })
        line("guard", wipeGuardByNamespace(
            listOf(l1, settings)).entries
            .sortedBy { it.key }.joinToString(",") {
                "${it.key}=${it.value}" })
        // stale guard
        val guardEpochs = listOf(l1)
        fun rejects(k: String, r: SyncRecord) =
            line("rejects.$k",
                wipeRejectsRecord(r, guardEpochs))
        rejects("old-suggestion", SyncRecord(
            "browser.suggestions", "h", 500L))
        rejects("new-suggestion", SyncRecord(
            "browser.suggestions", "h", 1500L))
        rejects("tombstone", SyncRecord(
            "browser.suggestions", "h", 500L,
            deleted = true))
        rejects("wipe-record", SyncRecord(
            "shared.wipe", "wipe-1", 500L))
        rejects("other-ns", SyncRecord(
            "browser.bookmarks", "b", 500L))
        // time scope (rule 2, local filter)
        val rows = listOf(
            SyncRecord("browser.suggestions", "zero",
                0L),
            SyncRecord("browser.suggestions", "at",
                1000L),
            SyncRecord("browser.suggestions", "after",
                1500L),
            SyncRecord("browser.suggestions", "tomb",
                500L, deleted = true),
            SyncRecord("browser.bookmarks", "other",
                500L))
        line("timescoped", timeScopedRecords(rows,
            setOf("browser.suggestions"), 1000L)
            .joinToString(",") { it.id })
        // undo record round-trip + strictness
        val undo = wipeUndoRecord("wipe-1000-aa", 5000L)
        line("undo.serialised",
            serialiseSyncRecords(listOf(undo)))
        line("undo.parse", parseWipeUndo(undo))
        line("undo.parse-mismatch", parseWipeUndo(
            undo.copy(updatedAt = 4999L)))
        // the persisted event form + the core form
        // (the §A5 fork, resolved by this fixture)
        val ev = WipeEvent("wipe-1000-aa",
            "Boo(k) Browser", setOf("settings", "learned"),
            2, 1000L, 2000L, EpochFreshness.STALE,
            "waiting for your decision in Privacy & wipe")
        line("event.local", ev.serialise())
        line("event.local.parse",
            WipeEvent.parse(ev.serialise())?.let {
                "${it.epochId}|${it.originLabel}|" +
                    "${it.categories.sorted()}|" +
                    "${it.level}|${it.epochAtMs}|" +
                    "${it.landedAtMs}|${it.freshness}|" +
                    it.outcome })
        val coreEv =
            com.walhsys.bookcore.sync.WipeEpochEvent(
                "wipe-1000-aa", "Boo(k) Browser",
                listOf("learned", "settings"),
                1000L, 2000L,
                com.walhsys.bookcore.sync
                    .EpochFreshness.STALE,
                com.walhsys.bookcore.sync
                    .EpochAction.DEFER_CONSENT, 2)
        line("event.core", coreEv.encode())
        line("undo.warning.local", UNDO_WARNING)
        line("undo.warning.core",
            com.walhsys.bookcore.sync.UNDO_WARNING)
        write("section15.txt", sb.toString())
    }

    // ---- (f) persisted forms ----------------------

    private fun capturePersisted() {
        val e1 = newWipeEpoch(1, emptySet(),
            1700000000000L, "a1b2c3")
        val e2 = newWipeEpoch(2,
            setOf("learned", "settings", "bookmarks"),
            1700000100000L, "d4e5f6")
        val e3 = newWipeEpoch(3, emptySet(),
            1700000200000L, "0789ab")
        val blob = serialiseSyncRecords(listOf(
            wipeEpochRecord(e1), wipeEpochRecord(e2),
            wipeEpochRecord(e3)))
        val p1 = PendingWipeEpoch(e2, "Boo(k) Browser",
            1700000300000L, EpochFreshness.STALE)
        val p2 = PendingWipeEpoch(e1, "Intent Vault",
            1700000400000L, EpochFreshness.FRESH)
        val v1 = WipeEvent(e3.id, "This device",
            e3.categories, 3, e3.at, e3.at,
            EpochFreshness.FRESH,
            "applied — your wipe on this device")
        val v2 = WipeEvent(e2.id, "Boo(k) Browser",
            e2.categories, 2, e2.at, 1700000300000L,
            EpochFreshness.STALE,
            "waiting for your decision in Privacy & wipe")
        write("persisted.txt", buildString {
            append("== wipeEpochs ==\n")
            append(blob).append("\n")
            append("== parsed ==\n")
            (parseSyncRecords(blob) ?: emptyList())
                .mapNotNull { parseWipeEpoch(it) }
                .forEach {
                    append("${it.id}|" +
                        "${it.categories.sorted()}|" +
                        "${it.at}|${it.level}\n")
                }
            append("== pending ==\n")
            append(p1.serialise()).append("\n")
            append(p2.serialise()).append("\n")
            append("== pending-parsed ==\n")
            listOf(p1, p2).forEach {
                val back = PendingWipeEpoch.parse(
                    it.serialise())
                append("${back?.epoch?.id}|" +
                    "${back?.originLabel}|" +
                    "${back?.epoch?.categories?.sorted()}|" +
                    "${back?.epoch?.level}|" +
                    "${back?.epoch?.at}|" +
                    "${back?.landedAtMs}|" +
                    "${back?.freshness}\n")
            }
            append("== events ==\n")
            append(v1.serialise()).append("\n")
            append(v2.serialise()).append("\n")
            append("== events-parsed ==\n")
            listOf(v1, v2).forEach {
                val back = WipeEvent.parse(it.serialise())
                append("${back?.epochId}|" +
                    "${back?.originLabel}|" +
                    "${back?.categories?.sorted()}|" +
                    "${back?.level}|" +
                    "${back?.epochAtMs}|" +
                    "${back?.landedAtMs}|" +
                    "${back?.freshness}|" +
                    "${back?.outcome}\n")
            }
        })
    }

    // ---- (g) category defaults (v221 enum) --------

    private fun captureCategories() {
        write("categories.txt", buildString {
            for (c in SyncCategory.entries)
                append("${c.id}|${c.defaultOn}|" +
                    "${c.label}\n")
        })
    }
}
