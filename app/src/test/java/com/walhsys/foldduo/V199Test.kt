package com.walhsys.foldduo

import org.junit.Assert.*
import org.junit.Test

/**
 * v199: overlay sheet re-architecture + smooth
 * home retract + anchor-aware stack cap +
 * WhatsApp transient filter / min-dwell +
 * Vault-foreground capsule hide.
 *
 * A pins the window-model decision: Expanded
 * (the machine's applied kind) is the one sheet
 * state, and the touch proxy parks for exactly
 * that span — minimised/pancake/hidden keep the
 * exact-rect pair.
 * B pins the home-retract transform gate: the
 * transform runs only while the morph target
 * is still expanded and both contents' settled
 * sizes are known.
 * C pins the height cap against the REAL stack
 * top: the column's bottom (top + cap) never
 * crosses the surface's reserved bottom edge,
 * for any anchor the recorder can produce
 * (16..140dp), on side and bottom docks alike.
 * D pins the transient-check signature
 * (WhatsApp packages + the exact phrase only;
 * real messages, other apps, media and calls
 * never match) and the dwell decisions (plain
 * notifications only; live activities exempt;
 * the dwell is anchored to postTime and a
 * missing post time never pends).
 * E pins the Vault suppression predicate and
 * the visibility gate's fourth input (default
 * false keeps every pre-v199 reading).
 */
class V199Test {

    // ---- A: sheet window model ----

    @Test fun sheetOnlyForExpandedKind() {
        assertTrue(capsuleWindowIsSheet(
            CapsuleWindowKind.Expanded))
        assertFalse(capsuleWindowIsSheet(
            CapsuleWindowKind.Mini))
        assertFalse(capsuleWindowIsSheet(
            CapsuleWindowKind.Pancake))
        assertFalse(capsuleWindowIsSheet(
            CapsuleWindowKind.Hidden))
    }

    @Test fun proxyParksExactlyWithTheSheet() {
        // v203 (divergence audit Q2) superseded
        // this pin's original form (parking was
        // sheet-only in v199; v203 parked the
        // proxy in every kind). v205 (Step 4)
        // completes the line: the proxy window
        // exists ONLY for the reply-typing
        // span, so the sheet span — and every
        // other span — is proxy-free by
        // construction, and the parking
        // predicate is deleted. What survives
        // of the v199 rule is the sheet itself:
        // sheet = the Expanded kind only
        // (sheetOnlyForExpandedKind above).
        // The lifecycle is Android-bound and
        // pinned by source in V203Test.
        var dir = java.io.File(
            "src/main/java/com/walhsys/foldduo")
        if (!dir.isDirectory) dir = java.io.File(
            "app/src/main/java/com/walhsys/foldduo")
        val overlay = java.io.File(dir,
            "IslandOverlay.kt").readText()
        assertFalse(overlay.contains(
            "fun capsuleProxy" + "Parked("))
    }

    @Test fun sheetSpanIsTheAppliedExpandedSpan() {
        // v205 (Step 3): RE-POINTED at the
        // window applier (the machine is
        // deleted). The APPLIED latch's sheet
        // span IS the sheet's lifetime: growth
        // applies the sheet in the flip beat, a
        // shrink is held until the accepted
        // settle AND the landing — so the sheet
        // grows once before the motion and
        // shrinks once after it, with no
        // placement step between.
        fun key(kind: CapsuleWindowKind) =
            CapsuleGeometryKey(kind,
                kind == CapsuleWindowKind.Expanded,
                false, 92f, 100, 400, 800, false,
                false)
        val a = CapsuleWindowApplier()
        val mini = a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh")
        assertNotNull(mini)
        assertFalse(mini!!.key.sheet)
        assertFalse(capsuleWindowIsSheet(
            a.applied))
        val grown = a.onTarget(key(
            CapsuleWindowKind.Expanded), "refresh")
        assertNotNull(grown)
        assertTrue(grown!!.key.sheet)
        assertTrue(capsuleWindowIsSheet(
            a.applied))
        // Retract: target minimised, applied
        // held at Expanded — the sheet is
        // still up for the whole retract.
        assertNull(a.onTarget(key(
            CapsuleWindowKind.Mini), "refresh"))
        assertTrue(capsuleWindowIsSheet(
            a.applied))
        // The accepted Morph settle alone is
        // not the shrink any more (v203 gate,
        // in the applier): the landing is.
        assertNull(a.onDriverSettled(
            CapsuleSettleSource.Morph))
        assertTrue(capsuleWindowIsSheet(
            a.applied))
        val shrunk = a.onLandingFramePresented()
        assertNotNull(shrunk)
        assertFalse(shrunk!!.key.sheet)
        assertFalse(capsuleWindowIsSheet(
            a.applied))
    }

    // ---- B: retract transform gate ----
    // v202: the gate was renamed when the
    // intercept became shared (it is no longer
    // home-only); the cases are unchanged.

    @Test fun retractTransformGate() {
        assertTrue(capsuleRetractUsesTransform(
            morphTargetExpanded = true,
            miniSizeKnown = true,
            expSizeKnown = true))
        // Target already handed to the morph:
        // the morph owns the retract.
        assertFalse(capsuleRetractUsesTransform(
            morphTargetExpanded = false,
            miniSizeKnown = true,
            expSizeKnown = true))
        // A composition born expanded has no
        // minimised measurement: legacy morph.
        assertFalse(capsuleRetractUsesTransform(
            morphTargetExpanded = true,
            miniSizeKnown = false,
            expSizeKnown = true))
        assertFalse(capsuleRetractUsesTransform(
            morphTargetExpanded = true,
            miniSizeKnown = true,
            expSizeKnown = false))
    }

    @Test fun homeRetractScaleMatchesOverlayArithmetic() {
        // The retract reads its scale from
        // the v190 overlay function verbatim:
        // at progress 0 the expanded content sits
        // at exactly the pill's bounds, at 1 it
        // is natural size, anchored corner fixed.
        assertEquals(0.5f, capsuleOverlayTransformScale(
            100, 200, 0f), 0.001f)
        assertEquals(1f, capsuleOverlayTransformScale(
            100, 200, 1f), 0.001f)
        assertEquals(0.75f, capsuleOverlayTransformScale(
            100, 200, 0.5f), 0.001f)
    }

    // ---- C: anchor-aware stack cap ----

    @Test fun stackCapRespectsTheRealAnchor() {
        // Side dock (reserve 8): every recordable
        // anchor keeps top + cap <= height - 8.
        for (top in listOf(16f, 72f, 110f, 140f)) {
            val cap = capsuleExpandedMaxHeightDp(
                "right", 1000, top)
            assertTrue("top=$top cap=$cap",
                top + cap <= 1000f - 8f + 0.001f)
        }
        // Bottom dock (reserve 118).
        for (top in listOf(16f, 72f, 140f)) {
            val cap = capsuleExpandedMaxHeightDp(
                "bottom", 1000, top)
            assertTrue("top=$top cap=$cap",
                top + cap <= 1000f - 118f + 0.001f)
        }
    }

    @Test fun stackCapShrinksByTheAnchorDifference() {
        // The pre-v199 fixed 72dp guess vs a real
        // 140dp anchor: the cap must give back
        // exactly the 68dp the guess overshot —
        // that overshoot is what ran the stack
        // off the screen's bottom.
        val guessed = capsuleExpandedMaxHeightDp(
            "right", 1000, 72f)
        val real = capsuleExpandedMaxHeightDp(
            "right", 1000, 140f)
        assertEquals(68f, guessed - real, 0.001f)
        // And the floor still protects tiny
        // surfaces from a negative cap.
        assertEquals(160f, capsuleExpandedMaxHeightDp(
            "bottom", 300, 140f), 0.001f)
    }

    // ---- D: WhatsApp filter + min-dwell ----

    @Test fun whatsappCheckNotificationMatches() {
        assertTrue(capsuleIsTransientCheckNotification(
            "com.whatsapp", "WhatsApp",
            "Checking for new messages",
            isMedia = false, isCall = false))
        // Phrase in the title matches too, any case.
        assertTrue(capsuleIsTransientCheckNotification(
            "com.whatsapp.w4b",
            "CHECKING FOR NEW MESSAGES", "",
            isMedia = false, isCall = false))
    }

    @Test fun realWhatsappMessagesNeverMatch() {
        assertFalse(capsuleIsTransientCheckNotification(
            "com.whatsapp", "Izzy",
            "are you still coming at 7?",
            isMedia = false, isCall = false))
        // Another app using the same words is not
        // WhatsApp — the package gate holds.
        assertFalse(capsuleIsTransientCheckNotification(
            "com.example.mail", "Mail",
            "Checking for new messages",
            isMedia = false, isCall = false))
        // Media/call events are never this class.
        assertFalse(capsuleIsTransientCheckNotification(
            "com.whatsapp", "WhatsApp",
            "Checking for new messages",
            isMedia = true, isCall = false))
        assertFalse(capsuleIsTransientCheckNotification(
            "com.whatsapp", "WhatsApp",
            "Checking for new messages",
            isMedia = false, isCall = true))
    }

    @Test fun dwellAppliesToPlainNotificationsOnly() {
        assertTrue(capsuleDwellApplies(
            ongoing = false, isCall = false,
            isMedia = false))
        // Live activities are exempt — a ringing
        // call or live media never waits out a
        // debounce.
        assertFalse(capsuleDwellApplies(
            ongoing = true, isCall = false,
            isMedia = false))
        assertFalse(capsuleDwellApplies(
            ongoing = false, isCall = true,
            isMedia = false))
        assertFalse(capsuleDwellApplies(
            ongoing = false, isCall = false,
            isMedia = true))
    }

    @Test fun dwellPendingIsAnchoredToPostTime() {
        val post = 1_000_000L
        assertTrue(capsuleDwellPending(post, post))
        assertTrue(capsuleDwellPending(
            post, post + 999L))
        // At the dwell boundary it has survived:
        // presence is earned.
        assertFalse(capsuleDwellPending(
            post, post +
                CAPSULE_NOTIFICATION_DWELL_MS))
        assertFalse(capsuleDwellPending(
            post, post + 60_000L))
        // No post time (synthetic events) never
        // pends.
        assertFalse(capsuleDwellPending(0L, post))
        assertEquals(post +
            CAPSULE_NOTIFICATION_DWELL_MS,
            capsuleDwellDeadlineMs(post))
    }

    // ---- E: Vault foreground ----

    @Test fun vaultPackageSuppresses() {
        assertTrue(capsuleForegroundSuppresses(
            "com.walhsys.intentlocker"))
        assertFalse(capsuleForegroundSuppresses(
            "com.walhsys.foldduo"))
        assertFalse(capsuleForegroundSuppresses(
            "com.whatsapp"))
        assertFalse(capsuleForegroundSuppresses(null))
        assertFalse(capsuleForegroundSuppresses(""))
    }

    @Test fun visibilityGateVaultInput() {
        // Vault up: hidden at any live phase.
        assertFalse(capsuleOverlayVisible(
            1, false, false, vaultForeground = true))
        assertFalse(capsuleOverlayVisible(
            2, false, false, vaultForeground = true))
        // Vault away: the pre-v199 readings stand.
        assertTrue(capsuleOverlayVisible(
            1, false, false, vaultForeground = false))
        assertTrue(capsuleOverlayVisible(
            2, false, false, vaultForeground = false))
        assertFalse(capsuleOverlayVisible(
            0, false, false, vaultForeground = false))
        // The default keeps the 3-arg call sites
        // (and V169/V170 pins) reading as before.
        assertTrue(capsuleOverlayVisible(1, false, false))
        assertFalse(capsuleOverlayVisible(1, true, false))
    }
}
