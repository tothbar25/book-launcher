package com.walhsys.foldduo

import java.io.File
import java.nio.file.Files
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v237 — the performance & battery build
 *  (governing audit: audits/launcher-perf-
 *  battery-audit-2026-12-31.md). Five
 *  sections, each pinned here:
 *  S-PERF-1 DiagLog moves to a single
 *  background writer queue (items 1–7, 17):
 *  no line the old path kept is lost, the
 *  order is preserved, the cap holds, and
 *  the crash path forces a flush.
 *  S-PERF-2 the vault watch's Idle branch
 *  suspends on state instead of polling at
 *  700 ms (items 8–9); the 700 ms cadence
 *  survives only in Query.
 *  S-PERF-3 sync discovery caches verified
 *  signing certs keyed by (package,
 *  versionCode) (items 10–12): a cert is
 *  never served for a version that was not
 *  itself verified.
 *  S-PERF-4 the geofence reconcile skips
 *  the election probe on empty plans and
 *  dedupes identical cycles (items 13–15).
 *  S-PERF-5 one shared minute ticker,
 *  lifecycle-gated (items 16–17): the
 *  minute phase is the settled one.
 *  S-SHORTCUTS (folded at sealing, HQ
 *  commission 31 Dec 01:50): app shortcuts
 *  handled generically — the pure menu
 *  model behind AppMenu's shortcut rows
 *  (items 19–24).
 *  Item 18 is the build pin. */
class V237Test {

    private fun mainRoot(): File {
        val a = File("app/src/main/java/" +
            "com/walhsys/foldduo")
        if (a.isDirectory) return a
        return File(System.getProperty("user.home") +
            "/workspace/fold-duo-v202/app/src/main/" +
            "java/com/walhsys/foldduo")
    }

    private fun src(name: String): String =
        File(mainRoot(), name).readText()

    private fun tempDiagFile(): File {
        val dir = Files.createTempDirectory(
            "v237-diag").toFile()
        return File(dir, "diag-log.txt")
    }

    // ---------- S-PERF-1: DiagLog ----------

    /** (1) The queue preserves order: lines
     *  enqueued in order land in the file in
     *  the same order after a drain. */
    @Test fun diagLogCorePreservesOrder() {
        val f = tempDiagFile()
        val core = DiagLogCore(f)
        val lines = (1..20).map { "line-$it" }
        lines.forEach { core.enqueue(it) }
        core.flush()
        assertEquals(lines, f.readLines())
        assertEquals(0, core.pending())
    }

    /** (2) THE INSTRUMENT PIN (commission):
     *  the v236 geofence reconcile lines —
     *  entry, per-place add, done — emitted
     *  through the new writer land in the
     *  file in exactly the order they were
     *  logged. The instruments are
     *  load-bearing; this is the path the
     *  geofence conviction rode on. */
    @Test fun diagLogEmitsReconcileLinesInOrder() {
        val f = tempDiagFile()
        val core = DiagLogCore(f)
        // The exact lines reconcile() logs, in
        // its order: entry, per-place add,
        // done (the builders are the v236
        // instruments, unchanged).
        core.enqueue(placeCardReconcileDiagLine(
            desired = 1, adds = 1, removes = 0,
            backend = PlaceCardBackend.FRAMEWORK,
            lmPresent = true))
        core.enqueue(placeCardAddDiagLine(
            "place-tesco-poole", true, null))
        core.enqueue(placeCardReconcileDoneDiagLine(
            ok = true, persisted = 1,
            desired = 1, error = null))
        core.flush()
        val got = f.readLines()
        assertEquals(3, got.size)
        assertTrue(got[0].startsWith(
            "placecard-reconcile desired=1"))
        assertTrue(got[1].contains(
            "placecard-add ok " +
                "id=place-tesco-poole"))
        assertTrue(got[2].startsWith(
            "placecard-reconcile-done ok=true"))
    }

    /** (3) The cap holds exactly as the old
     *  path's: after a drain the file holds
     *  the newest MAX_LINES lines. */
    @Test fun diagLogCoreCapsAtNewest200() {
        val f = tempDiagFile()
        val core = DiagLogCore(f)
        for (i in 1..250) core.enqueue("n-$i")
        core.flush()
        val got = f.readLines()
        assertEquals(DiagLogCore.MAX_LINES,
            got.size)
        assertEquals("n-51", got.first())
        assertEquals("n-250", got.last())
    }

    /** (4) Concurrent producers (the caller
     *  threads): every line lands, and each
     *  producer's own lines stay in that
     *  producer's order — the per-tag order
     *  the old synchronous path guaranteed,
     *  kept by the single FIFO queue. */
    @Test fun diagLogCoreConcurrentProducers() {
        val f = tempDiagFile()
        val core = DiagLogCore(f)
        val producers = 4
        val perProducer = 40
        val threads = (0 until producers).map { p ->
            Thread {
                for (i in 1..perProducer)
                    core.enqueue("p$p-$i")
            }
        }
        threads.forEach { it.start() }
        threads.forEach { it.join() }
        core.flush()
        val got = f.readLines()
        assertEquals(producers * perProducer,
            got.size)
        for (p in 0 until producers) {
            val mine = got.filter {
                it.startsWith("p$p-") }
            assertEquals(
                (1..perProducer).map { "p$p-$it" },
                mine)
        }
    }

    /** (5) The writer-thread path drains
     *  without any caller flushing: lines
     *  appear in the file once the writer
     *  steps (this is what the daemon
     *  "book-diag-writer" thread runs). */
    @Test fun diagLogWriterDrainsQueue() {
        val f = tempDiagFile()
        val core = DiagLogCore(f)
        // writerStep() blocks until a line is
        // queued, then drains — the daemon
        // writer thread's whole loop.
        val writer = Thread {
            while (true) {
                try { core.writerStep() }
                catch (e: Throwable) { break }
            }
        }
        writer.isDaemon = true
        writer.start()
        core.enqueue("via-writer-1")
        core.enqueue("via-writer-2")
        val deadline = System.currentTimeMillis() +
            5_000
        var got: List<String> = emptyList()
        while (System.currentTimeMillis() <
            deadline) {
            if (f.exists()) {
                got = f.readLines()
                if (got.size == 2) break
            }
            Thread.sleep(20)
        }
        assertEquals(listOf("via-writer-1",
            "via-writer-2"), got)
    }

    /** (6) flushBounded — the crash path's
     *  contract: it returns true once the
     *  queue is on disk, so CrashGuard's
     *  bounded flush cannot lose the lines
     *  a dying process just logged. */
    @Test fun diagLogFlushBoundedDrains() {
        val f = tempDiagFile()
        val core = DiagLogCore(f)
        core.enqueue("crash-1")
        core.enqueue("crash-2")
        assertTrue(core.flushBounded(2_000))
        assertEquals(0, core.pending())
        assertEquals(listOf("crash-1", "crash-2"),
            f.readLines())
    }

    /** (7) Multi-process honesty: the trim
     *  re-reads the file before rewriting,
     *  so lines another process appended
     *  since this core's last drain are
     *  merged into the cap instead of being
     *  clobbered — the property the old
     *  read-modify-write path had. */
    @Test fun diagLogTrimMergesForeignAppends() {
        val f = tempDiagFile()
        val core = DiagLogCore(f)
        for (i in 1..190) core.enqueue("own-$i")
        core.flush()
        // A second process appends directly.
        f.appendText((1..30).joinToString("\n",
            postfix = "\n") { "foreign-$it" })
        for (i in 191..200) core.enqueue("own-$i")
        core.flush()
        // One more drain: the core's count now
        // crosses the cap, the trim re-reads
        // the real file and keeps the newest
        // 200 — foreign lines inside that
        // window survive.
        core.enqueue("own-201")
        core.flush()
        val got = f.readLines()
        assertEquals(DiagLogCore.MAX_LINES,
            got.size)
        assertEquals("own-201", got.last())
        assertTrue(got.contains("foreign-30"))
        assertTrue(got.contains("foreign-1"))
    }

    // ---------- S-PERF-2: vault watch ----------

    /** (8) The Idle wake tuple: the loop
     *  sleeps until one of exactly these
     *  inputs changes — screen state, a
     *  capsule target existing, the Vault in
     *  front. Changing any one of them is a
     *  wake; changing nothing is not. */
    @Test fun vaultWatchInputsAreTheWakeTuple() {
        val base = vaultWatchInputs(
            screenInteractive = true,
            capsuleShown = false,
            suppressionActive = false)
        assertEquals(base, vaultWatchInputs(
            true, false, false))
        assertTrue(base != vaultWatchInputs(
            false, false, false))
        assertTrue(base != vaultWatchInputs(
            true, true, false))
        assertTrue(base != vaultWatchInputs(
            true, false, true))
        // And the decision over the tuple is
        // the settled v202 one: screen on,
        // nothing shown, no suppression is
        // the Idle state the suspension
        // serves; screen off waits; a shown
        // capsule or an active suppression
        // queries.
        assertEquals(VaultWatchTick.Idle,
            vaultWatchTick(base.screenInteractive,
                base.capsuleShown,
                base.suppressionActive))
        assertEquals(VaultWatchTick.WaitScreenOff,
            vaultWatchTick(false, false, false))
        assertEquals(VaultWatchTick.Query,
            vaultWatchTick(true, true, false))
        assertEquals(VaultWatchTick.Query,
            vaultWatchTick(true, false, true))
    }

    /** (9) SOURCE PIN: the loop's Idle
     *  branch suspends on the combined
     *  state flow, and the 700 ms cadence
     *  exists exactly once in the file —
     *  inside the Query branch. */
    @Test fun vaultWatchLoopSuspendsInIdle() {
        val o = src("IslandOverlay.kt")
        val loop = o.substring(
            o.indexOf("private suspend fun " +
                "vaultWatchLoop()"),
            o.indexOf("private fun " +
                "latestForegroundPackage()"))
        assertTrue(loop.contains(
            "VaultWatchTick.Idle ->"))
        assertTrue(loop.contains(
            "snapshotFlow {"))
        assertTrue(loop.contains(
            "vaultWatchInputs("))
        assertTrue(loop.contains(
            ".first { it != entry }"))
        assertEquals(1,
            o.split("delay(700L)").size - 1)
        assertTrue(loop.contains(
            "VaultWatchTick.Query ->"))
    }

    // ---------- S-PERF-3: cert cache ----------

    /** (10) THE SECURITY PIN: a cached cert
     *  is served ONLY for the exact
     *  (package, versionCode) that was
     *  verified. A version change — an
     *  update, a downgrade, a different
     *  signer at the same package — is a
     *  miss, and discovery re-verifies. */
    @Test fun certCacheServesOnlyVerifiedVersion() {
        val cache = certCacheWithVerified(
            emptyMap(), "com.example.sib", 7L,
            listOf("AA:BB"), verified = true)
        assertEquals(listOf("AA:BB"),
            certCacheLookup(cache,
                "com.example.sib", 7L))
        // Same package, different version:
        // never served.
        assertNull(certCacheLookup(cache,
            "com.example.sib", 8L))
        assertNull(certCacheLookup(cache,
            "com.example.sib", 6L))
        // Different package, same version:
        // never served.
        assertNull(certCacheLookup(cache,
            "com.example.other", 7L))
    }

    /** (11) The cache writes ONLY on a
     *  successful verification, and a failed
     *  verification EVICTS the package's
     *  entry — a sibling that stops
     *  verifying never keeps being served.
     *  Plus the persisted form round-trips
     *  and drops malformed lines. */
    @Test fun certCacheWritesOnlyOnVerification() {
        val seeded = certCacheWithVerified(
            emptyMap(), "com.example.sib", 7L,
            listOf("AA:BB"), verified = true)
        // A failed verification evicts.
        val evicted = certCacheWithVerified(
            seeded, "com.example.sib", 8L,
            emptyList(), verified = false)
        assertNull(certCacheLookup(evicted,
            "com.example.sib", 7L))
        assertNull(certCacheLookup(evicted,
            "com.example.sib", 8L))
        // Round-trip through the persisted
        // form.
        val two = certCacheWithVerified(seeded,
            "com.example.two", 3L,
            listOf("CC:DD", "EE:FF"),
            verified = true)
        val back = parseCertCache(
            serialiseCertCache(two))
        assertEquals(two, back)
        // Malformed lines are dropped, never
        // parsed into trust.
        assertTrue(parseCertCache(
            "garbage\nno-version|x|AA\n" +
                "pkg|notanum|AA").isEmpty())
    }

    /** (12) SOURCE PIN: discovery consults
     *  the cache and writes it only through
     *  the verified gate, while the live
     *  PROVE path still fetches the claimed
     *  app's certs fresh (the handshake's
     *  trust never comes from the cache). */
    @Test fun certCacheDiscoveryShape() {
        val s = src("SyncLauncher.kt")
        assertTrue(s.contains(
            "certCacheLookup(cache,"))
        assertTrue(s.contains(
            "certCacheWithVerified("))
        assertTrue(s.contains(
            "installedCertsSha256(ctx, claimed)"))
        // The store carries the cache as a
        // device-class field, backed up as
        // such (Backup.kt's device list).
        assertTrue(s.contains(
            "var certCache: String"))
        assertTrue(src("Backup.kt").contains(
            "\"syncCertCache\""))
    }

    // ---------- S-PERF-4: reconcile ----------

    /** (13) The election probe runs only
     *  when the plan would register
     *  something: an empty plan never pays
     *  the reflective Play-services probe. */
    @Test fun electionProbeOnlyForNonEmptyPlans() {
        assertFalse(placeCardElectionProbeNeeded(0))
        assertTrue(placeCardElectionProbeNeeded(1))
        assertTrue(placeCardElectionProbeNeeded(5))
    }

    /** (14) The dedupe signature covers
     *  every input the cycle's outcome
     *  depends on: equal inputs sign equal
     *  (regardless of set order), and
     *  flipping any input signs different —
     *  so a real change inside the window
     *  still runs the full cycle. */
    @Test fun reconcileSignatureCoversEveryInput() {
        val a = placeCardReconcileSignature(
            enabled = true, fineGranted = true,
            desiredIds = setOf("b", "a"),
            registeredIds = setOf("a"))
        assertEquals(a, placeCardReconcileSignature(
            true, true, setOf("a", "b"),
            setOf("a")))
        assertTrue(a != placeCardReconcileSignature(
            false, true, setOf("a", "b"),
            setOf("a")))
        assertTrue(a != placeCardReconcileSignature(
            true, false, setOf("a", "b"),
            setOf("a")))
        assertTrue(a != placeCardReconcileSignature(
            true, true, setOf("a"),
            setOf("a")))
        assertTrue(a != placeCardReconcileSignature(
            true, true, setOf("a", "b"),
            setOf("a", "b")))
    }

    /** (15) SOURCE PIN: reconcile gates the
     *  probe on the helper and arms the
     *  dedupe only after a completed cycle;
     *  a failure clears the signature so the
     *  next trigger retries in full. */
    @Test fun reconcileSkipsProbeAndDedupes() {
        val g = src("PlaceCardGeofence.kt")
        assertTrue(g.contains(
            "placeCardElectionProbeNeeded("))
        assertTrue(g.contains(
            "gmsPresentAndAvailable(ctx)"))
        assertTrue(g.contains("lastCycleSignature"))
        assertTrue(g.contains(
            "DEDUPE_WINDOW_MS"))
    }

    // ---------- S-PERF-5: minute ticker ----------

    /** (16) The shared ticker's phase is
     *  the settled one both old loops used:
     *  the tick lands 50 ms after the
     *  wall-clock minute boundary, so a
     *  clock reading it shows the new minute
     *  as it starts. */
    @Test fun minuteTickPhaseIsTheSettledOne() {
        assertEquals(60_050L,
            MinuteClock.msUntilNextTick(0L))
        assertEquals(30_050L,
            MinuteClock.msUntilNextTick(30_000L))
        assertEquals(51L,
            MinuteClock.msUntilNextTick(59_999L))
        assertEquals(60_050L,
            MinuteClock.msUntilNextTick(60_000L))
        assertEquals(0L, MinuteClock.minuteOf(0L))
        assertEquals(0L,
            MinuteClock.minuteOf(59_999L))
        assertEquals(1L,
            MinuteClock.minuteOf(60_000L))
        assertEquals(2L,
            MinuteClock.minuteOf(120_000L))
    }

    /** (17) SOURCE PIN: neither clock runs
     *  a private minute loop any more; both
     *  consume the shared ticker, which has
     *  exactly one loop. */
    @Test fun clocksRideTheSharedTicker() {
        val main = src("MainActivity.kt")
        assertFalse(main.contains(
            "while (true) { now = Date()"))
        assertTrue(main.contains(
            "rememberMinuteTick()"))
        val glance = src("Glance.kt")
        assertFalse(glance.contains(
            "60_000L - now % 60_000L"))
        assertTrue(glance.contains(
            "rememberMinuteTick()"))
        val clock = src("MinuteClock.kt")
        assertEquals(1,
            clock.split("while (true)").size - 1)
        assertTrue(clock.contains(
            "LifecycleEventObserver"))
    }

    /** (17b) SOURCE PIN: DiagLog's public
     *  log() enqueues — no caller thread
     *  touches the file — and the crash
     *  path forces the bounded flush. */
    @Test fun diagLogCallersNeverTouchTheFile() {
        val d = src("DiagLog.kt")
        assertTrue(d.contains("book-diag-writer"))
        assertTrue(d.contains(".enqueue("))
        assertTrue(d.contains(
            "fun flushBounded("))
        assertTrue(src("CrashGuard.kt").contains(
            "DiagLog.flushBounded(context)"))
    }

    // ---------- S-SHORTCUTS ----------

    /** A fixture app entry's published
     *  shortcuts: one fictional browser,
     *  every kind the platform API returns. */
    private fun fixtureShortcut(
            id: String, label: String, rank: Int,
            userKey: Int = 0,
            dynamic: Boolean = false,
            pinned: Boolean = false,
            manifest: Boolean = false,
            enabled: Boolean = true) =
        AppShortcutEntry(
            packageName = "com.example.browser",
            id = id, userKey = userKey,
            shortLabel = label, longLabel = null,
            rank = rank, dynamic = dynamic,
            pinned = pinned, manifest = manifest,
            enabled = enabled)

    /** (19) Shortcut list → menu rows: all
     *  three kinds (dynamic, manifest,
     *  pinned) surface through the one
     *  model, in the publisher's rank
     *  order, capped at the menu's four. */
    @Test fun shortcutRowsCoverAllKindsInRankOrder() {
        val rows = appShortcutMenuRows(listOf(
            fixtureShortcut("pinned-1", "Pinned",
                rank = 3, pinned = true),
            fixtureShortcut("dyn-1", "New tab",
                rank = 0, dynamic = true),
            fixtureShortcut("man-1", "Private tab",
                rank = 1, manifest = true),
            fixtureShortcut("dyn-2", "Bookmarks",
                rank = 2, dynamic = true),
            fixtureShortcut("man-2", "History",
                rank = 4, manifest = true)))
        assertEquals(APP_SHORTCUT_MENU_CAP,
            rows.size)
        assertEquals(listOf("New tab",
            "Private tab", "Bookmarks", "Pinned"),
            rows.map { it.shortLabel })
        assertTrue(rows.any { it.dynamic })
        assertTrue(rows.any { it.manifest })
        assertTrue(rows.any { it.pinned })
    }

    /** (20) No dead rows: a disabled
     *  shortcut never becomes a menu row —
     *  its tap could only throw. And equal
     *  ranks order deterministically
     *  (label, then id), so the menu is
     *  stable between opens. */
    @Test fun shortcutRowsDropDisabledAndOrderStably() {
        val rows = appShortcutMenuRows(listOf(
            fixtureShortcut("off", "Removed",
                rank = 0, enabled = false),
            fixtureShortcut("b", "Beta",
                rank = 1, dynamic = true),
            fixtureShortcut("a", "Alpha",
                rank = 1, dynamic = true),
            fixtureShortcut("c", "Alpha",
                rank = 1, manifest = true)))
        assertEquals(listOf("a", "c", "b"),
            rows.map { it.id })
        assertTrue(rows.none { !it.enabled })
    }

    /** (21) Menu rows → launch request: the
     *  request carries the exact (package,
     *  id, user) triple of the row, so the
     *  launch resolves to the shortcut the
     *  row showed — including in a work
     *  profile, whose same-id shortcut is a
     *  DIFFERENT request, never flattened
     *  into the personal profile's. */
    @Test fun shortcutLaunchRequestKeepsUserKey() {
        val personal = fixtureShortcut("new-tab",
            "New tab", rank = 0, userKey = 0,
            dynamic = true)
        val work = fixtureShortcut("new-tab",
            "New tab", rank = 0, userKey = 10,
            dynamic = true)
        val p = shortcutLaunchRequest(personal)
        val w = shortcutLaunchRequest(work)
        assertEquals("com.example.browser",
            p.packageName)
        assertEquals("new-tab", p.shortcutId)
        assertEquals(0, p.userKey)
        assertEquals(10, w.userKey)
        assertTrue(p != w)
        assertTrue(appShortcutGroupKey(
            p.packageName, p.userKey) !=
            appShortcutGroupKey(
                w.packageName, w.userKey))
    }

    /** (22) An app with no published
     *  shortcuts gets no rows (the menu
     *  block stays hidden, as before), and
     *  an all-disabled list is likewise
     *  empty. */
    @Test fun shortcutRowsEmptyWhenNothingToShow() {
        assertTrue(appShortcutMenuRows(
            emptyList()).isEmpty())
        assertTrue(appShortcutMenuRows(listOf(
            fixtureShortcut("x", "Gone", rank = 0,
                enabled = false))).isEmpty())
    }

    /** (23) SOURCE PIN: the adapter reads
     *  all three kinds through the platform
     *  API behind the host permission, and
     *  the launch goes through the checked
     *  launcher — nothing app-specific is
     *  named anywhere in the shortcut path. */
    @Test fun shortcutAdapterShape() {
        val a = src("AppShortcuts.kt")
        assertTrue(a.contains("FLAG_MATCH_DYNAMIC"))
        assertTrue(a.contains("FLAG_MATCH_MANIFEST"))
        assertTrue(a.contains("FLAG_MATCH_PINNED"))
        assertTrue(a.contains(
            "hasShortcutHostPermission()"))
        assertTrue(a.contains(
            "la.startShortcut(info, null, null)"))
        assertFalse(a.contains("bookbrowser"))
        assertFalse(a.contains("walhsys.book"))
    }

    /** (24) SOURCE PIN: AppMenu consumes
     *  the model — rows from
     *  appShortcutMenuRows, the per-(package,
     *  user) memo key, the launch through
     *  launchShortcutInfo, and the honest
     *  failure toast; the old inline query
     *  and the swallowed catch are gone. */
    @Test fun appMenuConsumesShortcutModel() {
        val m = src("MainActivity.kt")
        val menu = m.substring(
            m.indexOf("fun AppMenu("),
            m.indexOf("fun AppMenu(") + 12_000)
        assertTrue(menu.contains(
            "appShortcutMenuRows("))
        assertTrue(menu.contains(
            "remember(app.packageName, app.user)"))
        assertTrue(menu.contains(
            "launchShortcutInfo(context, info)"))
        assertTrue(menu.contains(
            "Couldn't open that shortcut"))
        assertFalse(menu.contains(
            "getShortcuts("))
        assertFalse(menu.contains(
            "la?.startShortcut"))
    }

    // ---------- build pin ----------

    /** (18) The standing build pin.
     *  v238: renamed from versionIs237 — same
     *  current-build pin, same precedent,
     *  disclosed in the v238 HANDOVER.
     *  v240: renamed from versionIs239 — same
     *  precedent, disclosed in the v240 HANDOVER.
     *  v243: renamed from versionIs242 — same
     *  precedent, disclosed in the v243 HANDOVER. */
    @Test fun versionIs243() {
        assertEquals(249, CURRENT_VERSION_CODE)
        assertEquals("0.243.0",
            changelogEntries.first().version)
        assertEquals(249,
            changelogEntries.first().code)
    }
}
