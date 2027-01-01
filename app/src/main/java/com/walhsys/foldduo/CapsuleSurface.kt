package com.walhsys.foldduo

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput

/**
 * v205 Step 0 (capsule-overlay rewrite design,
 * 2026-12-25, §2): THE one capsule surface.
 *
 * Design §1.1: the composition was already shared
 * since v148 — one CapsuleRoot, composed by the
 * home activity and by the overlay service. What
 * was NOT shared was the host contract around it:
 * each host re-implemented the settle bookkeeping
 * (the morph-running falling edge -> the Morph
 * settle source) in its own call-site lambdas, and
 * the overlay host grew a parallel driver stack
 * (phase shadow, motion machine, geometry stack)
 * around its copy. This wrapper names the surface
 * and fixes the contract both hosts consume:
 *
 * INPUTS (host -> surface): the presentation state
 * the host derives from IslandState (expanded,
 * pancaked, geometry inputs, modifiers) — plain
 * values, recomputed by the host's derivation.
 *
 * OUTPUTS (surface -> host):
 * - onDriverSettled(source): a motion driver
 *   finished. The Squash settle is CapsuleRoot's
 *   own onSettled, passed straight through. The
 *   Morph settle is derived HERE, once, from the
 *   morph-running falling edge — the conversion
 *   both hosts used to hand-roll at their call
 *   sites (home passed no-ops; the overlay wired
 *   its machine). One conversion, one place.
 * - onLandingFrame: the morph's minimised branch
 *   reported a layout inside the root (CapsuleRoot
 *   .onMinimisedBranchLaidOut, passed through).
 *   The overlay host turns it into the presented-
 *   frame signal its sheet shrink waits for
 *   (v203 landing rule); home leaves it a no-op.
 * - onMinimisedBranchWitness (v212, OPTIONAL —
 *   null at home): the minimised branch's layout
 *   report WITH its rect and the surface's
 *   presentation state (CapsuleBranchWitness,
 *   passed through from CapsuleRoot). The
 *   overlay host consumes it for the content
 *   witness line and for the C2
 *   present-before-remove presented signal.
 *   Home passes nothing: its composition is
 *   unchanged, byte for byte.
 * - onTouchStreamActive(active): a touch stream
 *   is live on the surface. Fed by a NON-CONSUMING
 *   Initial-pass pointer observer on the wrapper:
 *   it sees every down/up before the children do
 *   and never consumes, so the stream the surface
 *   itself receives is bit-identical to the one
 *   CapsuleRoot received unwrapped. The overlay
 *   host's window applier (Step 2) consumes this:
 *   no window geometry may be applied while a
 *   touch stream is active. Home passes a no-op.
 *
 * CapsuleRoot itself is untouched by this step:
 * same parameters, same composition, same motion.
 * Home behaviour is frozen — home's outputs are
 * the no-ops it effectively had, and the wrapper
 * adds no layout (a wrap-content Box around a
 * root that sizes itself exactly as before).
 */
/**
 * v241: whether the surface root's touch-stream
 * observer participates in hit-testing at all.
 *
 * The observer (an Initial-pass pointerInput on
 * this surface's root Box, sizing itself to
 * CapsuleRoot — full window width in every
 * non-expanded state) exists to feed
 * onTouchStreamActive. Rig-convicted on the
 * built v240 (placecard AVD, 1 Jan): with the
 * observer attached, a tap on the App Library's
 * Edit chip — inside the observer's bounds, far
 * outside any capsule content — reached the
 * window and the observer's own log line, but
 * the chip's stock clickable NEVER fired; with
 * the observer detached (or its bounds shrunk
 * off the chips) the same tap entered edit mode.
 * A non-consuming observer is not pointer-
 * transparent in practice: its gesture coroutine
 * holding the Initial pass over the band starves
 * the Main-pass clickables beneath it.
 *
 * Ruling 1B generalised: the container's
 * non-content area must not consume — or hold —
 * touches. A host that does not consume the
 * touch-stream report (the in-window host's
 * callback is a no-op by contract) must not
 * attach the observer at all; hosts that do
 * consume it (the overlay windows, whose
 * MotionEngine gates on the stream) keep it,
 * over windows sized to the capsule itself.
 * suspendTouch (the v222 sheet-era exclusion)
 * still detaches it in every host.
 */
fun capsuleObserverParticipates(
        hostConsumesTouchStream: Boolean,
        suspendTouch: Boolean): Boolean =
    hostConsumesTouchStream && !suspendTouch

@Composable
fun CapsuleSurface(
        prefs: Prefs,
        islandLeft: Boolean,
        expanded: Boolean,
        pancaked: Boolean,
        miniWidthDp: Float,
        topPaddingDp: Float,
        animateAppear: Boolean,
        homeSurface: Boolean,
        onSummon: () -> Unit,
        onExpandedChange: (Boolean) -> Unit = {},
        onSquashStart: () -> Unit = {},
        onDriverSettled: (CapsuleSettleSource) -> Unit,
        onLandingFrame: () -> Unit,
        // v212: the minimised branch's witness
        // report (rect + presentation state).
        // Optional: only the overlay host
        // consumes it; home passes null and
        // the branch's modifier chain is then
        // exactly the pre-v212 one.
        onMinimisedBranchWitness:
            ((CapsuleBranchWitness) -> Unit)? = null,
        onTouchStreamActive: (Boolean) -> Unit,
        surfaceWidthDp: Int? = null,
        surfaceHeightDp: Int? = null,
        stackTopDp: Float? = null,
        // v209 (S1, capsule-expand-jump trace
        // §6): the host-derived mini plan, when
        // the host HAS one derivation to publish
        // (the overlay). Forwarded untouched to
        // CapsuleRoot -> SideIsland, whose mini
        // branch consumes it instead of
        // re-deriving the width from live state
        // at composition time. Home passes
        // nothing (null): its branch keeps its
        // in-composition derivation, byte-for-
        // byte the pre-v209 behaviour.
        hostMiniPlan: CapsuleMiniPlan? = null,
        rootModifier: Modifier = Modifier,
        capsuleWrapperModifier: Modifier = Modifier,
        // v222 (Block D): sheet-era hit-test
        // exclusion. While true, this surface does
        // not participate in hit-testing: the root
        // touch-stream observer below is not
        // attached and CapsuleRoot's expanded-state
        // tap-outside catcher is not composed.
        // Layout, drawing and the layout callbacks
        // (including the host's onGloballyPositioned
        // bounds recording) are untouched — only
        // pointer participation is gated. When
        // false, the composition is structurally
        // identical to v221's (the codebase's
        // v209/v212 optional-param idiom). Only the
        // home host ever passes true, and only
        // while its search sheet is open over Home.
        suspendTouch: Boolean = false,
        // v241: whether this host consumes the
        // touch-stream report. Default true (the
        // overlay hosts' MotionEngine does). The
        // in-window host passes false — its
        // callback is a no-op — and the surface
        // then attaches NO observer, so nothing
        // of this surface sits in the hit path of
        // the content beneath it (the Library
        // header-band fault; see
        // capsuleObserverParticipates).
        hostConsumesTouchStream: Boolean = true) {
    // The morph-running falling edge -> the Morph
    // settle, derived once here (see the header).
    // Composition-local: a rebuilt window starts a
    // fresh composition and a fresh edge reading;
    // the host re-drives its settle state from its
    // derivation after any rebuild, as it did when
    // the bookkeeping lived in its own lambdas.
    var morphWasRunning by remember {
        mutableStateOf(false) }
    var touchStreamActive by remember {
        mutableStateOf(false) }
    fun reportTouchStream(active: Boolean) {
        if (touchStreamActive != active) {
            touchStreamActive = active
            onTouchStreamActive(active)
        }
    }
    // v222 (Block D): under suspendTouch the root
    // Box carries NO pointerInput at all — the
    // observer is not attached, so this surface
    // contributes no node to the hit test during
    // the sheet era. v241: the same detachment
    // now applies in EVERY state of a host that
    // does not consume the touch-stream report
    // (capsuleObserverParticipates) — the v222
    // reasoning ("the observer never consumed
    // anything, so removing it changes nothing")
    // was falsified on the rig for the in-window
    // host: attached over its full-width bounds
    // it starved the Library chips' clickables
    // beneath it (see the function's doc). In a
    // consuming host with touch live the modifier
    // is exactly v221's.
    Box(if (!capsuleObserverParticipates(
            hostConsumesTouchStream, suspendTouch))
        Modifier else
        Modifier.pointerInput(Unit) {
        awaitEachGesture {
            // Initial pass, requireUnconsumed =
            // false, never consumes: observes the
            // stream, changes nothing in it.
            awaitFirstDown(requireUnconsumed = false,
                pass = PointerEventPass.Initial)
            reportTouchStream(true)
            try {
                // Hold until every pointer is up;
                // a cancelled gesture exits through
                // the finally with the same report.
                var allUp = false
                while (!allUp) {
                    val event = awaitPointerEvent(
                        PointerEventPass.Initial)
                    allUp = event.changes.all {
                        !it.pressed }
                }
            } finally {
                reportTouchStream(false)
            }
        }
    }) {
        CapsuleRoot(prefs,
            islandLeft = islandLeft,
            expanded = expanded,
            pancaked = pancaked,
            miniWidthDp = miniWidthDp,
            topPaddingDp = topPaddingDp,
            animateAppear = animateAppear,
            homeSurface = homeSurface,
            onSummon = onSummon,
            onExpandedChange = onExpandedChange,
            onSquashStart = onSquashStart,
            onSettled = {
                onDriverSettled(
                    CapsuleSettleSource.Squash) },
            onMorphRunningChange = { running ->
                if (morphWasRunning && !running)
                    onDriverSettled(
                        CapsuleSettleSource.Morph)
                morphWasRunning = running },
            onMinimisedBranchLaidOut = onLandingFrame,
            onMinimisedBranchWitness =
                onMinimisedBranchWitness,
            surfaceWidthDp = surfaceWidthDp,
            surfaceHeightDp = surfaceHeightDp,
            stackTopDp = stackTopDp,
            hostMiniPlan = hostMiniPlan,
            rootModifier = rootModifier,
            capsuleWrapperModifier =
                capsuleWrapperModifier,
            suspendTouch = suspendTouch)
    }
}
