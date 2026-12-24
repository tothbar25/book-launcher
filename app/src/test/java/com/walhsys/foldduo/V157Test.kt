package com.walhsys.foldduo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** v157 coordinated communicator + queued items. */
class V157Test {

    @Test fun registryAllThreeSyncServiceAndProvider() {
        assertEquals(3, ECOSYSTEM_APPS.size)
        assertTrue(ECOSYSTEM_APPS.all { it.syncService })
        assertEquals(
            listOf("com.walhsys.foldduo.provider",
                "com.walhsys.bookbrowser.provider",
                "com.walhsys.intentlocker.provider"),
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
        assertEquals(null,
            parsePairingCode(code.dropLast(1) + "0"))
    }

    @Test fun expandedTouchRegionBounded() {
        // Narrow cover surface: region is card width,
        // not 359dp container; height bounded, not
        // full display.
        val r = capsuleTouchableRectDp(1, true, false,
            windowWidthDp = 360f, windowHeightDp = 800f,
            anchorTopDp = 60f, miniWidthDp = 92f,
            expandedWidthDp = 300f,
            expandedHeightDp = 400f)
        assertEquals(60f, r.left, 0.01f)
        assertEquals(360f, r.right, 0.01f)
        assertEquals(60f, r.top, 0.01f)
        assertEquals(460f, r.bottom, 0.01f)
        val l = capsuleTouchableRectDp(1, true, true,
            windowWidthDp = 360f, windowHeightDp = 800f,
            anchorTopDp = 60f, miniWidthDp = 92f,
            expandedWidthDp = 300f,
            expandedHeightDp = 400f)
        assertEquals(0f, l.left, 0.01f)
        assertEquals(300f, l.right, 0.01f)
        assertEquals(460f, l.bottom, 0.01f)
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
