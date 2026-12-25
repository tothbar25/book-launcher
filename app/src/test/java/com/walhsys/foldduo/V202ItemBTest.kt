package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** v202 ITEM B (separately reported): battery,
 *  from the launcher-battery audit + addendum.
 *
 *  (1) Taskbar poll gate: the overlay poll loop
 *  (400ms shown/IME, 1200ms otherwise, usage
 *  query <=1x/2s) had NO screen-state check —
 *  it polled all night. taskbarPollGate parks
 *  it while the screen is off; the service's
 *  SCREEN_ON receiver restarts it through
 *  ensureImePolling. Zero behaviour change
 *  while awake: live+awake = Run, not-live =
 *  Stop (the pre-v202 exit).
 *  (2) Vault watch gate: the v199-E watch ran
 *  the overlay service's whole life at 700ms
 *  with the same missing gate. vaultWatchTick
 *  parks it on the screen-state flow while off
 *  (no timer, no query), Idle keeps the cheap
 *  awake tick, Query is the unchanged v199-E
 *  reading.
 *  (3) Ranking trim: VERIFIED in the audit of
 *  the code — ranking-only events DID trigger
 *  a full shade re-parse (onNotificationRanking
 *  Update -> scheduleSeedFromShade -> every
 *  active notification re-parsed, coalesced to
 *  250ms). The only ranking inputs to a row's
 *  capsule visibility are effective importance
 *  and suspension, so the reconcile is now
 *  scoped by capsuleRankingChangedKeys to the
 *  rows whose fingerprint changed.
 */
class V202ItemBTest {

    private fun src(name: String): String {
        val rel = "src/main/java/com/walhsys/" +
            "foldduo/$name"
        val a = File(rel)
        if (a.exists()) return a.readText()
        return File("app/$rel").readText()
    }

    // ---------- (1) taskbar poll gate ----------

    @Test fun taskbarPollGateMatrix() {
        assertEquals(TaskbarPollGate.Run,
            taskbarPollGate(live = true,
                screenInteractive = true))
        assertEquals(TaskbarPollGate.Stop,
            taskbarPollGate(live = false,
                screenInteractive = true))
        // Screen off parks even a live bar —
        // and a dead bar stays stopped either way.
        assertEquals(TaskbarPollGate.PauseScreenOff,
            taskbarPollGate(live = true,
                screenInteractive = false))
        assertEquals(TaskbarPollGate.Stop,
            taskbarPollGate(live = false,
                screenInteractive = false))
    }

    @Test fun taskbarPollIsGatedAndResumed() {
        val t = src("Taskbar.kt")
        // The loop consults the gate with the
        // shared screen state.
        assertTrue(t.contains(
            "taskbarPollGate(live,"))
        assertTrue(t.contains(
            "IslandState.screenInteractive"))
        // ensureImePolling never restarts while
        // the screen is off.
        val ensure = t.substring(
            t.indexOf("private fun ensureImePolling()"),
            t.indexOf("private val screenReceiver"))
        assertTrue(ensure.contains(
            "!IslandState.screenInteractive.value"))
        // The service owns a screen receiver:
        // registered on create, unregistered on
        // destroy, SCREEN_ON restarts the loop.
        assertTrue(t.contains(
            "registerReceiver(screenReceiver"))
        assertTrue(t.contains(
            "unregisterReceiver(screenReceiver)"))
        val recvStart = t.indexOf(
            "private val screenReceiver")
        val recv = t.substring(recvStart,
            minOf(recvStart + 3000, t.length))
        assertTrue(recv.contains(
            "Intent.ACTION_SCREEN_ON"))
        assertTrue(recv.contains(
            "ensureImePolling()"))
        assertTrue(recv.contains(
            "Intent.ACTION_SCREEN_OFF"))
        // The shared screen-state feed is
        // registered by this service too.
        assertTrue(t.contains(
            "ScreenState.ensureRegistered(this)"))
    }

    // ---------- (2) vault watch gate ----------

    @Test fun vaultWatchTickMatrix() {
        // Screen off wins over everything.
        assertEquals(VaultWatchTick.WaitScreenOff,
            vaultWatchTick(false,
                capsuleShown = true,
                suppressionActive = true))
        assertEquals(VaultWatchTick.WaitScreenOff,
            vaultWatchTick(false,
                capsuleShown = false,
                suppressionActive = false))
        // Awake + nothing to watch: cheap tick.
        assertEquals(VaultWatchTick.Idle,
            vaultWatchTick(true,
                capsuleShown = false,
                suppressionActive = false))
        // Awake + capsule shown or Vault up: the
        // v199-E query, unchanged.
        assertEquals(VaultWatchTick.Query,
            vaultWatchTick(true,
                capsuleShown = true,
                suppressionActive = false))
        assertEquals(VaultWatchTick.Query,
            vaultWatchTick(true,
                capsuleShown = false,
                suppressionActive = true))
    }

    @Test fun vaultWatchIsGatedOnScreenState() {
        val o = src("IslandOverlay.kt")
        assertTrue(o.contains("vaultWatchTick("))
        assertTrue(o.contains(
            "ScreenState.ensureRegistered(this)"))
        // The off branch waits on the state
        // itself — no timer wakeup while off.
        val loop = o.substring(
            o.indexOf("private suspend fun " +
                "vaultWatchLoop()"),
            o.indexOf("private fun " +
                "latestForegroundPackage()"))
        assertTrue(loop.contains(
            "VaultWatchTick.WaitScreenOff"))
        assertTrue(loop.contains(".first { it }"))
    }

    // ---------- (3) ranking trim ----------

    @Test fun rankingChangedKeysScopeTheReparse() {
        val base = mapOf(
            "a" to (3 to false),
            "b" to (4 to false),
            "c" to (2 to true))
        // Pure churn (same fingerprints): nothing
        // re-parses.
        assertTrue(capsuleRankingChangedKeys(
            base, base).isEmpty())
        assertTrue(capsuleRankingChangedKeys(
            base, base.toMap()).isEmpty())
        // One importance change: that row only.
        assertEquals(setOf("b"),
            capsuleRankingChangedKeys(base,
                base + ("b" to (1 to false))))
        // One suspension flip: that row only.
        assertEquals(setOf("c"),
            capsuleRankingChangedKeys(base,
                base + ("c" to (2 to false))))
        // A new key joins the re-parse; a
        // vanished key does not (removals are
        // onNotificationRemoved's job).
        assertEquals(setOf("d"),
            capsuleRankingChangedKeys(base,
                base + ("d" to (3 to false))))
        assertTrue(capsuleRankingChangedKeys(base,
            base - "a").isEmpty())
        // No baseline: every current key — the
        // old full reconcile, preserved.
        assertEquals(base.keys,
            capsuleRankingChangedKeys(
                emptyMap(), base))
    }

    @Test fun rankingUpdateNoLongerSeedsTheWholeShade() {
        val i = src("Island.kt")
        val upd = i.substring(
            i.indexOf("override fun " +
                "onNotificationRankingUpdate"),
            i.indexOf("private fun " +
                "refreshBadgeCounts("))
        assertFalse(upd.contains(
            "scheduleSeedFromShade()"))
        assertTrue(upd.contains(
            "capsuleRankingChangedKeys("))
        assertTrue(upd.contains(
            "scheduleSeedRows(changed)"))
        // The row seed plumbing exists and the
        // full seed still subsumes pending rows.
        assertTrue(i.contains(
            "private fun scheduleSeedRows("))
        assertTrue(i.contains("seedFullPending"))
    }

    @Test fun screenStateFeedExists() {
        val i = src("Island.kt")
        assertTrue(i.contains(
            "object ScreenState"))
        assertTrue(i.contains(
            "val screenInteractive = " +
                "mutableStateOf(true)"))
        assertTrue(i.contains(
            "Intent.ACTION_SCREEN_ON"))
        assertTrue(i.contains(
            "Intent.ACTION_SCREEN_OFF"))
    }
}
