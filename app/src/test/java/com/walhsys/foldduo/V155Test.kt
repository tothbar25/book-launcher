package com.walhsys.foldduo
import com.walhsys.bookcore.sync.BROWSER_PACKAGE
import com.walhsys.bookcore.sync.ECOSYSTEM_APPS
import com.walhsys.bookcore.sync.LOCKER_PACKAGE
import com.walhsys.bookcore.sync.ecosystemSiblings
import com.walhsys.bookcore.sync.pairingCode
import com.walhsys.bookcore.sync.parsePairingCode
import com.walhsys.bookcore.sync.syncB64
import com.walhsys.bookcore.sync.syncConnectingLabel
import com.walhsys.bookcore.sync.verifyEcosystemAppAny

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v155: Sync page as detailed as the browser,
 *  genuine-app verification fixed, export/import
 *  moved into Sync. */
class V155Test {
    @Test fun anyPresentedCertMatchesPin() {
        val browser = ECOSYSTEM_APPS.first {
            it.packageName == BROWSER_PACKAGE }
        // Genuine install presenting rotation history:
        // pinned cert is not first — still verified.
        assertNotNull(verifyEcosystemAppAny(
            BROWSER_PACKAGE,
            listOf("00".repeat(32), browser.certSha256)))
        assertNotNull(verifyEcosystemAppAny(
            BROWSER_PACKAGE,
            listOf(browser.certSha256.uppercase())))
        // Impostor: no presented cert matches.
        assertNull(verifyEcosystemAppAny(
            BROWSER_PACKAGE, listOf("00".repeat(32))))
        assertNull(verifyEcosystemAppAny(
            "com.example.impostor",
            listOf(browser.certSha256)))
    }
    @Test fun lockerRecognisedPresenceOnly() {
        val locker = ECOSYSTEM_APPS.first {
            it.packageName == LOCKER_PACKAGE }
        // v157: Vault is a full sync peer now.
        assertTrue(locker.syncService)
        assertNotNull(verifyEcosystemAppAny(
            LOCKER_PACKAGE, listOf(locker.certSha256)))
        assertTrue(ecosystemSiblings(LAUNCHER_PACKAGE)
            .any { it.packageName == LOCKER_PACKAGE })
    }
    @Test fun connectingLabelIsCalm() {
        val label = syncConnectingLabel("Boo(k) Browser")
        assertTrue(label.contains("recognised"))
        assertFalse(label.contains("could not be verified"))
        assertFalse(label.contains("ignored"))
    }
    @Test fun pairingCodeRoundTripsForAddDevice() {
        // Add-a-device QR/code uses the shared
        // protocol pairing code; check-words exist.
        fun pub(): String {
            val g = java.security.KeyPairGenerator
                .getInstance("EC")
            g.initialize(java.security.spec
                .ECGenParameterSpec("secp256r1"))
            return syncB64(g.generateKeyPair()
                .public.encoded)
        }
        val id = SyncIdentity("Test phone", pub(), pub())
        val parsed = parsePairingCode(pairingCode(id))
        assertNotNull(parsed)
        assertEquals(id.fingerprint, parsed!!.fingerprint)
        assertTrue(id.fingerprintWords.isNotBlank())
        assertNotNull(QrCode.encode(pairingCode(id)))
    }
    @Test fun syncLeafKeywordsCoverMovedItems() {
        // v156: sync + your data keywords live on
        // the Intent Engine leaf, no duplicates.
        val leaf = settingsLeaf("privacy", "intent")!!
        for (kw in listOf("export", "import", "qr",
                "devices", "vault", "sync", "data"))
            assertTrue(kw, kw in leaf.keywords)
        assertEquals(null,
            settingsLeaf("privacy", "sync"))
        assertEquals(null,
            settingsLeaf("privacy", "data"))
    }
}
