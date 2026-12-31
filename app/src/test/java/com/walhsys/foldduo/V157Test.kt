package com.walhsys.foldduo
import com.walhsys.bookcore.sync.ECOSYSTEM_APPS
import com.walhsys.bookcore.sync.SYNC_EXTRA_CLAIMED
import com.walhsys.bookcore.sync.SYNC_EXTRA_NONCE
import com.walhsys.bookcore.sync.SYNC_EXTRA_PAIRING
import com.walhsys.bookcore.sync.SYNC_EXTRA_PROOF
import com.walhsys.bookcore.sync.SYNC_PROVIDER_HELLO
import com.walhsys.bookcore.sync.SYNC_PROVIDER_PING
import com.walhsys.bookcore.sync.SYNC_PROVIDER_PROVE
import com.walhsys.bookcore.sync.generateSoftwareIdentity
import com.walhsys.bookcore.sync.pairingCode
import com.walhsys.bookcore.sync.parsePairingCode
import com.walhsys.bookcore.sync.syncPendingKey

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v157 coordinated communicator + queued items. */
class V157Test {
    // v205 Step 5: expandedTouchRegionBounded removed with
    // the buried geometry stack (its subject
    // functions are deleted; see the tombstone
    // in IslandOverlay.kt). Live cases stand.


    @Test fun registryAllThreeSyncServiceAndProvider() {
        // v232 seal re-oracle (disclosed): core
        // 0.17.0's Registry Completion added the
        // Keyboard and Wallet rows — recognition
        // rows, syncService = false honestly (they
        // host no sync service/provider). The
        // original three remain full peers.
        // v235 disclosed re-oracle: core 0.18.1
        // (Registry Amendment) flips the WALLET
        // row to syncService = true — the Wallet
        // hosts the full sync server half since
        // its own v0.1.23, so the flag now tells
        // the truth and the Launcher-initiated
        // direction is advertised. The Keyboard
        // row stays false. The drop(3).none pin
        // therefore splits by row, below.
        assertEquals(5, ECOSYSTEM_APPS.size)
        assertTrue(ECOSYSTEM_APPS.take(3)
            .all { it.syncService })
        assertTrue(!ECOSYSTEM_APPS[3].syncService)
        assertTrue(ECOSYSTEM_APPS[4].syncService)
        assertEquals(
            listOf("com.walhsys.foldduo.provider",
                "com.walhsys.bookbrowser.provider",
                "com.walhsys.intentlocker.provider",
                "com.walhsys.bookkeyboard.provider",
                "com.walhsys.bookwallet.provider"),
            ECOSYSTEM_APPS.map { it.providerAuthority })
        // Pins exactly as shared contract 23 Dec.
        assertEquals(
            "b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc",
            ECOSYSTEM_APPS[0].certSha256)
        assertEquals(
            "2136e57dae239644028ab98ead402345c800ce53699884b8b06d3a218a6deb70",
            ECOSYSTEM_APPS[1].certSha256)
        assertEquals(
            "983702908e7ac0d248ee0d1e199b938b4022a6644e81b903a14a8f934946bccc",
            ECOSYSTEM_APPS[2].certSha256)
        // 0.17.0 completion rows, certs as
        // cross-checked in the core's own record.
        assertEquals(
            "39fa5abc56a32dc8358bfd988b3132c62e27206fbbd9dfbcf49592c11e77aa20",
            ECOSYSTEM_APPS[3].certSha256)
        assertEquals(
            "ca692918010402315b76ed773a0703db7bd7f6e103461e5b66d850c01a75387a",
            ECOSYSTEM_APPS[4].certSha256)
    }

    @Test fun providerContractConstants() {
        assertEquals("sync-hello", SYNC_PROVIDER_HELLO)
        assertEquals("sync-prove", SYNC_PROVIDER_PROVE)
        assertEquals("ping", SYNC_PROVIDER_PING)
        assertEquals("claimedPackage", SYNC_EXTRA_CLAIMED)
        assertEquals("pairingCode", SYNC_EXTRA_PAIRING)
        assertEquals("nonce", SYNC_EXTRA_NONCE)
        assertEquals("proof", SYNC_EXTRA_PROOF)
    }

    @Test fun pendingKeyPerPackageAndNonce() {
        // Concurrent HELLOs from same sibling must not
        // share a slot (the refusal race).
        val a = syncPendingKey("com.walhsys.bookbrowser",
            "nonce-a")
        val b = syncPendingKey("com.walhsys.bookbrowser",
            "nonce-b")
        assertTrue(a != b)
        assertTrue(a.startsWith(
            "com.walhsys.bookbrowser|"))
    }

    @Test fun pairingCodeRoundTripUnchanged() {
        // Format identical to browser SyncCore: a
        // generated identity round-trips, tampering
        // is refused.
        val id = generateSoftwareIdentity("Boo(k) Launcher").first
        val code = pairingCode(id)
        assertTrue(code.startsWith("BOOKPAIR1."))
        val parsed = parsePairingCode(code)
        assertEquals(id.signPublicKeyB64,
            parsed!!.signPublicKeyB64)
        assertEquals(id.agreePublicKeyB64,
            parsed.agreePublicKeyB64)
        // Tamper a BODY character, never the check:
        // replacing the check's last hex digit with
        // "0" is a no-op whenever the genuine check
        // already ends in "0" (1 run in 16 — the
        // measured flake, 4 failures in 24 runs).
        // Swapping a mid-body char for a different
        // base64url char changes the hashed input
        // on every run, so the check must refuse
        // the tampered code every run.
        val bodyEnd = code.lastIndexOf('.')
        val mid = (code.indexOf('.') + 1 + bodyEnd) / 2
        val swap = if (code[mid] == 'A') "B" else "A"
        val tampered = code.substring(0, mid) + swap +
            code.substring(mid + 1)
        assertTrue(tampered != code)
        assertEquals(null, parsePairingCode(tampered))
    }

    
    @Test fun gestureStatsAggregateOnly() {
        var stats = emptyMap<String, GestureCount>()
        stats = recordGestureCount(stats, "swipe-up",
            GestureOutcome.FIRED)
        stats = recordGestureCount(stats, "swipe-up",
            GestureOutcome.BLOCKED)
        stats = recordGestureCount(stats, "swipe-up",
            GestureOutcome.BLOCKED)
        stats = recordGestureCount(stats, "pinch-edit",
            GestureOutcome.FIRED)
        val round = parseGestureStats(
            serialiseGestureStats(stats))
        assertEquals(stats, round)
        val summary = gestureStatsSummary(round)
        // Worst blocked-rate first.
        assertTrue(summary.first()
            .startsWith("swipe-up: 1 fired, 2 blocked"))
        // Bad ids never recorded.
        assertEquals(stats, recordGestureCount(stats,
            "a|b", GestureOutcome.FIRED))
    }

    @Test fun describeFindsGestureStatistics() {
        val hits = describeDeepSettings(
            "gesture statistics blocked")
        assertTrue(hits.any {
            it.setting.route == "gestures/gestures" })
    }

    @Test fun version() {
        // >= pattern like every other version test;
        // the exact pin broke on the next bump.
        assertTrue(CURRENT_VERSION_CODE >= 163)
        assertTrue(changelogEntries.any {
            it.version == "0.157.0" && it.code == 163 })
    }
}
