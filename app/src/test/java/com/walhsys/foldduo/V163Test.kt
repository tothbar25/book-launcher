package com.walhsys.foldduo

import android.view.WindowManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.InvalidKeyException
import java.security.UnrecoverableKeyException

/** v163 (Barney: expanded chopped +
 *  minimal->pancake retract glitch still,
 *  perfect until v157, v158 touch fix broke
 *  it): full-display NOT_TOUCHABLE visual
 *  window (home CapsuleRoot, never resizes)
 *  + exact-capsule touch proxy forwarding
 *  taps; sync keys non-auth-bound with safe
 *  regeneration. */
class V163Test {
    @Test fun visualWindowNeverTouchable() {
        for (replying in listOf(false, true)) {
            val f = capsuleVisualWindowFlags(replying)
            assertTrue(f and WindowManager
                .LayoutParams.FLAG_NOT_TOUCHABLE != 0)
            assertTrue(f and WindowManager
                .LayoutParams.FLAG_NOT_TOUCH_MODAL != 0)
            // Layout-in-screen/no-limits kept.
            assertTrue(f and 0x100 != 0)
            assertTrue(f and 0x200 != 0)
        }
        // Focus only while reply-typing (IME).
        assertTrue(capsuleVisualWindowFlags(false) and
            WindowManager.LayoutParams
                .FLAG_NOT_FOCUSABLE != 0)
        assertEquals(0, capsuleVisualWindowFlags(true) and
            WindowManager.LayoutParams
                .FLAG_NOT_FOCUSABLE)
    }

    @Test fun touchProxyFlagsPerPhase() {
        for (phase in listOf(1, 2)) {
            val f = capsuleTouchProxyFlags(phase)
            assertEquals(0, f and WindowManager
                .LayoutParams.FLAG_NOT_TOUCHABLE)
            assertTrue(f and WindowManager
                .LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH != 0)
            assertTrue(f and WindowManager
                .LayoutParams.FLAG_NOT_FOCUSABLE != 0)
            assertTrue(f and WindowManager
                .LayoutParams.FLAG_NOT_TOUCH_MODAL != 0)
        }
        assertTrue(capsuleTouchProxyFlags(0) and
            WindowManager.LayoutParams
                .FLAG_NOT_TOUCHABLE != 0)
    }

    @Test fun visualSizeInvariantAllStates() {
        // Latched full-display size in every
        // state; only a surface change re-latches.
        assertEquals(1080 to 2400,
            capsuleVisualWindowSizePx(1080, 2400,
                0, 0, true))
        assertEquals(1080 to 2400,
            capsuleVisualWindowSizePx(900, 2000,
                1080, 2400, false))
        assertEquals(900 to 2000,
            capsuleVisualWindowSizePx(900, 2000,
                1080, 2400, true))
    }

    @Test fun touchRectExactCapsuleMiddlePasses() {
        fun dims(kind: CapsuleWindowKind) =
            capsuleExactWindowDimsDp(kind, 14f, 92f,
                359f, 300f, 700f, 0f, 0f, 411f, 900f)
        // Settled proxy = visible capsule only;
        // nothing reaches the middle settled
        // except the expanded card column itself.
        assertEquals(36f,
            dims(CapsuleWindowKind.Pancake).first,
            0.01f)
        assertEquals(92f,
            dims(CapsuleWindowKind.Mini).first,
            0.01f)
        assertTrue(dims(CapsuleWindowKind.Mini)
            .first < 411f / 2)
        assertTrue(dims(CapsuleWindowKind.Pancake)
            .first < 411f / 2)
        assertEquals(Triple(1f, 1f, 0f),
            dims(CapsuleWindowKind.Hidden))
        // Expanded proxy height = slack + measured
        // card + bottom slack, never full height:
        // taps below the card pass + retract.
        assertEquals(14f + 300f + 10f,
            dims(CapsuleWindowKind.Expanded).second,
            0.01f)
    }

    @Test fun forwardOffsetSamePhysicalPixel() {
        // Right dock, oversized visual window
        // hanging off the left (stale inner size
        // on cover): proxy at x=800, visual at
        // x=-200 -> forwarded x = local + 1000.
        assertEquals(1000 to 90,
            capsuleForwardOffsetPx(800, 90, -200, 0))
        // Left dock, both at physical left.
        assertEquals(0 to 90,
            capsuleForwardOffsetPx(0, 90, 0, 0))
        // Identical origins: identity.
        assertEquals(0 to 0,
            capsuleForwardOffsetPx(10, 20, 10, 20))
    }

    @Test fun outsideTapRetractsExpandedOnly() {
        assertTrue(capsuleOutsideTouchRetracts(
            1, true, false))
        assertFalse(capsuleOutsideTouchRetracts(
            1, true, true)) // reply typing exempt
        assertFalse(capsuleOutsideTouchRetracts(
            1, false, false))
        assertFalse(capsuleOutsideTouchRetracts(
            2, true, false))
        assertFalse(capsuleOutsideTouchRetracts(
            0, true, false))
    }

    @Test fun syncKeyRecoveryOnlyDeadKeys() {
        assertTrue(syncKeyFailureRecoverable(
            InvalidKeyException("invalidated")))
        assertTrue(syncKeyFailureRecoverable(
            UnrecoverableKeyException("gone")))
        assertTrue(syncKeyFailureRecoverable(
            RuntimeException("wrap",
                InvalidKeyException("cause"))))
        // Transient/other faults never delete a
        // possibly-live identity.
        assertFalse(syncKeyFailureRecoverable(
            RuntimeException("provider down")))
        assertFalse(syncKeyFailureRecoverable(
            IllegalStateException("missing")))
        assertFalse(syncKeyFailureRecoverable(
            java.security.NoSuchAlgorithmException()))
    }

    @Test fun versionBumped() {
        assertTrue(CURRENT_VERSION_CODE >= 169)
        assertTrue(changelogEntries.any {
            it.code == 169 && it.version == "0.163.0" })
    }
}
