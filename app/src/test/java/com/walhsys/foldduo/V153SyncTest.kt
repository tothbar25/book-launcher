package com.walhsys.foldduo
import com.walhsys.bookcore.sync.BROWSER_PACKAGE
import com.walhsys.bookcore.sync.browsingSuggestionsFromRecords
import com.walhsys.bookcore.sync.createSyncUpdate
import com.walhsys.bookcore.sync.decryptSyncPackage
import com.walhsys.bookcore.sync.ecosystemSiblings
import com.walhsys.bookcore.sync.encryptSyncPayload
import com.walhsys.bookcore.sync.generateSoftwareIdentity
import com.walhsys.bookcore.sync.serialiseSyncPayload
import com.walhsys.bookcore.sync.softwareAgree
import com.walhsys.bookcore.sync.softwareSign
import com.walhsys.bookcore.sync.verifyEcosystemApp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v153 sync core + battery precision. */
class V153SyncTest {

    @Test fun ecosystemPins() {
        assertEquals("Boo(k) Browser",
            verifyEcosystemApp(BROWSER_PACKAGE,
                "2136e57dae239644028ab98ead402345c800ce53699884b8b06d3a218a6deb70")
                ?.displayName)
        assertNull(verifyEcosystemApp(BROWSER_PACKAGE,
            "00".repeat(32)))
        assertNull(verifyEcosystemApp(
            "com.example.impostor",
            "2136e57dae239644028ab98ead402345c800ce53699884b8b06d3a218a6deb70"))
        assertEquals(4,
            ecosystemSiblings(LAUNCHER_PACKAGE).size)
    }

    @Test fun browsingSuggestionsFiltered() {
        fun rec(host: String, visits: Int) = SyncRecord(
            SyncCategory.BROWSER_SUGGESTIONS.id, host,
            1000L, fields = mapOf("host" to host,
                "title" to host, "reason" to "Often",
                "visits" to visits.toString()))
        val out = browsingSuggestionsFromRecords(
            listOf(rec("a.example", 3),
                rec("b.example", 9),
                rec("bad/host", 99)),
            suppressedHosts = setOf("a.example"))
        assertEquals(listOf("b.example"),
            out.map { it.host })
    }

    @Test fun envelopeRoundTrip() {
        val (sender, senderKeys, _) =
            generateSoftwareIdentity("Launcher")
        val (recipient, _, recipientKeys) =
            generateSoftwareIdentity("Browser")
        val record = SyncRecord(
            SyncCategory.LAUNCHER_SUGGESTIONS.id,
            "com.example.app", 1234L,
            fields = mapOf("label" to "App",
                "package" to "com.example.app",
                "reason" to "Often"))
        val update = createSyncUpdate(sender,
            softwareSign(senderKeys.private), 1,
            "genesis", 1234L, record)
        assertTrue(update.verify())
        val text = encryptSyncPayload(
            serialiseSyncPayload(listOf(update),
                SyncLog(listOf(update)).haveVector()),
            listOf(SyncCategory.LAUNCHER_SUGGESTIONS.id),
            sender,
            sign = softwareSign(senderKeys.private),
            deviceRecipients = listOf(recipient),
            recoveryKeyNormalised = null,
            createdAt = 2000L)
        val opened = decryptSyncPackage(text,
            recipient.fingerprint,
            softwareAgree(recipientKeys.private), null)
        assertTrue(opened is
            com.walhsys.bookcore.sync
                .SyncOpenResult.Ok)
        val ok = opened as
            com.walhsys.bookcore.sync
                .SyncOpenResult.Ok
        assertEquals(sender.fingerprint,
            ok.header.sender.fingerprint)
        assertEquals(1, ok.updates.size)
        assertEquals("com.example.app",
            ok.updates.first().record.id)
    }

    @Test fun batteryPrecision() {
        assertEquals("battery",
            describeDeepSettings("check on my battery")
                .first().setting.id)
        assertEquals("battery-saver",
            describeDeepSettings("turn on power saving")
                .first().setting.id)
        val battery = androidDeepSettings
            .first { it.id == "battery" }
        assertEquals(
            android.content.Intent
                .ACTION_POWER_USAGE_SUMMARY,
            battery.androidAction)
    }
}
