package com.walhsys.foldduo

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.dp

/** v147 Brick M1 (Motion & Visual Engine,
 *  workspace/ecosystem/motion-engine/):
 *  shared motion tokens + MotionPolicy folded
 *  into the launcher, invisible by design —
 *  every value below is the value the launcher
 *  already used (duration ladder 180/220/260/
 *  320/340, Expressive springs, Duo radii), so
 *  this build is screenshot-identical beyond
 *  the capsule anchor fix. Source of truth:
 *  motion-engine/tokens/motion-tokens.json,
 *  generated BookMotionTokens.kt; keep in sync
 *  by regenerating, never hand-tweaking one
 *  product. Later bricks migrate objects onto
 *  the MotionMachine one surface at a time. */
object BookMotionTokens {
    fun <T> effects(): SpringSpec<T> =
        spring(dampingRatio = 1.0f, stiffness = 1600f)
    fun <T> gesture(): SpringSpec<T> =
        spring(dampingRatio = 0.85f, stiffness = 300f)
    fun <T> spatial(): SpringSpec<T> =
        spring(dampingRatio = 0.8f, stiffness = 380f)
    fun <T> spatialGentle(): SpringSpec<T> =
        spring(dampingRatio = 0.9f, stiffness = 260f)
    fun <T> spatialSnappy(): SpringSpec<T> =
        spring(dampingRatio = 0.75f, stiffness = 520f)
    const val DURATION_FADEIN = 220
    const val DURATION_FADEOUT = 180
    const val DURATION_FAST = 180
    const val DURATION_MED = 260
    const val DURATION_REDUCEDMOTIONMAX = 120
    const val DURATION_SHEET = 320
    const val DURATION_SLOW = 340
    val radiusCard = 24.dp
    val radiusChip = 50.dp
    val radiusIcon = 16.dp
    val radiusSheet = 28.dp
    val radiusTile = 26.dp
}

/** v147 M1: the one motion policy every
 *  animated object consults (SPEC §7).
 *  Reduced motion = system animator scale off
 *  (the existing a11y collapse, now named);
 *  durations collapse to instant exactly as
 *  before — no behaviour change this brick.
 *  Reduce-transparency token values are the
 *  browser's existing over-content alphas,
 *  promoted to shared tokens for later bricks. */
object MotionPolicy {
    fun reducedMotion(animatorScale: Float): Boolean =
        animatorScale <= 0f

    /** Tween duration honouring reduced motion.
     *  Compose already multiplies by a non-zero
     *  animator scale, so only the off case
     *  collapses — identical to the previous
     *  a11yAnimationDurationMs behaviour. Pure. */
    fun durationMs(normalMs: Int,
                   animatorScale: Float): Int =
        if (reducedMotion(animatorScale)) 0
        else normalMs

    const val GLASS_ALPHA_OVER_CONTENT_DARK = 0.97f
    const val GLASS_ALPHA_OVER_CONTENT_LIGHT = 0.98f
}

/** v147 Brick M3 (HQ urgent): overlay capsule
 *  on the Motion Engine one-driver state
 *  machine. Home capsule is the untouched
 *  reference (MIGRATION rule 2: never migrate
 *  launcher + overlay in one build) — its
 *  composables, 260ms clipped morph and 300ms
 *  squash tween render identically in the
 *  overlay. What changes is OWNERSHIP: this
 *  machine is the one driver of overlay
 *  capsule state. Every transition, dwell and
 *  window-geometry shrink is decided here;
 *  no Handler/postDelayed timer owns a
 *  transition any more (the 760ms morph-hold
 *  safety timer, retract timer, deadline tick,
 *  raise retry and calibration retries are
 *  deleted). A dwell wakeup may only ASK the
 *  machine; a stale epoch no-ops, so a
 *  transition can never play twice or fire
 *  after an interrupt/reverse. No springs or
 *  overshoot in the capsule path (Barney v40
 *  vibration rule + v147 anchor proof): the
 *  machine sequences the exact home tweens. */
enum class CapsuleMotionState(val rank: Int) {
    Hidden(0), Pancake(1), Minimised(2), Expanded(3)
}

fun capsuleMotionState(phase: Int,
                       expanded: Boolean):
        CapsuleMotionState = when {
    phase == 0 -> CapsuleMotionState.Hidden
    phase == 2 -> CapsuleMotionState.Pancake
    expanded -> CapsuleMotionState.Expanded
    else -> CapsuleMotionState.Minimised
}

/** Which home-stack driver reported completion.
 *  v188 (M3 audit §7.5): exactly ONE source owns
 *  each segment — the driver whose animation
 *  lands the capsule in that state:
 *  pancake lands on the squash; minimised lands
 *  on the inner morph (expanded->minimised is
 *  the morph's segment; pancake->minimised is a
 *  growth, applied in the flip beat, so it needs
 *  no settle at all); expanded lands on the
 *  unsquash when it grows out of the pancake.
 *  A report from the non-owner is a full no-op
 *  in the host (no window sync, no measured-
 *  height apply, no queued raise): pre-v188
 *  Minimised/Expanded accepted BOTH reporters,
 *  so one retract ran the settle side effects
 *  twice — the duplicated retraction. A
 *  morph-end report during a sequenced
 *  expanded->pancake can likewise never shrink
 *  the window before the squash has run. Pure. */
enum class CapsuleSettleSource { Morph, Squash }

fun capsuleSettleAccepted(
        state: CapsuleMotionState,
        source: CapsuleSettleSource): Boolean =
    when (state) {
        CapsuleMotionState.Pancake ->
            source == CapsuleSettleSource.Squash
        CapsuleMotionState.Minimised ->
            source == CapsuleSettleSource.Morph
        CapsuleMotionState.Expanded ->
            source == CapsuleSettleSource.Squash
        CapsuleMotionState.Hidden -> false
    }

class CapsuleMotionMachine(
        initial: CapsuleMotionState =
            CapsuleMotionState.Hidden) {
    var state: CapsuleMotionState = initial
        private set
    /** Window geometry currently on screen.
     *  Growth applies immediately; a shrink is
     *  held at the larger geometry until the
     *  machine accepts the settle report, then
     *  applied exactly once — no timer. */
    var applied: CapsuleMotionState = initial
        private set
    var epoch: Long = 0L; private set
    private var dwellDeadlineMs: Long? = null
    private var dwellTarget: CapsuleMotionState? =
        null
    private var dwellEpoch: Long = 0L

    val transitioning: Boolean get() =
        applied != state
    val dwellPending: Boolean get() =
        dwellDeadlineMs != null

    /** One transition. Retargeting to the
     *  current state is a no-op (no double
     *  play by construction); a real change
     *  increments epoch, cancelling every
     *  dwell/callback armed before it.
     *  Returns true if a transition started. */
    fun goTo(next: CapsuleMotionState): Boolean {
        if (next == state) return false
        state = next
        epoch++
        dwellDeadlineMs = null
        dwellTarget = null
        dwellEpoch++
        if (next == CapsuleMotionState.Hidden ||
                next.rank >= applied.rank)
            applied = next
        return true
    }

    /** Arm the dwell inside the machine (e.g.
     *  minimised -> pancake after the settled
     *  dwell, expanded -> minimised at the
     *  auto-minimise deadline). Returns the
     *  epoch token a wakeup must present;
     *  re-arming or any goTo invalidates older
     *  tokens. Same deadline+target re-arm is
     *  a no-op returning the live token, so
     *  refresh storms cannot postpone dwell. */
    fun armDwell(deadlineMs: Long,
                 target: CapsuleMotionState): Long {
        if (dwellDeadlineMs == deadlineMs &&
                dwellTarget == target)
            return dwellEpoch
        dwellDeadlineMs = deadlineMs
        dwellTarget = target
        return ++dwellEpoch
    }

    fun clearDwell() {
        if (dwellDeadlineMs == null) return
        dwellDeadlineMs = null
        dwellTarget = null
        dwellEpoch++
    }

    /** A wakeup asks; the machine decides.
     *  Stale token or early wakeup: no-op.
     *  Due: the machine itself transitions and
     *  returns the new state. */
    fun dwellDue(token: Long,
                 nowMs: Long): CapsuleMotionState? {
        if (token != dwellEpoch) return null
        val deadline = dwellDeadlineMs ?: return null
        if (nowMs < deadline) return null
        val target = dwellTarget ?: return null
        dwellDeadlineMs = null
        dwellTarget = null
        dwellEpoch++
        goTo(target)
        return target
    }

    /** Driver completion report. Accepted only
     *  for the current segment (see
     *  capsuleSettleAccepted); applies the held
     *  window shrink exactly once. Returns
     *  true if the applied geometry changed. */
    fun settle(source: CapsuleSettleSource): Boolean {
        if (!capsuleSettleAccepted(state, source))
            return false
        if (applied == state) return false
        applied = state
        return true
    }

    /** Epoch-guarded callback (raise-above-
     *  taskbar pending work etc.): runs only
     *  if no transition happened since arming. */
    fun after(epochAtArm: Long,
              block: () -> Unit): Boolean {
        if (epochAtArm != epoch) return false
        block(); return true
    }
}

/** v203 (capsule-overlay-divergence audit Q1):
 *  the sheet-shrink landing gate. The Morph
 *  settle that shrinks the overlay's sheet
 *  window may not be decided by the retract
 *  Animatable's isRunning falling edge alone:
 *  isRunning is bookkeeping, not presentation
 *  — it flips in the animation coroutine the
 *  beat animateTo returns, before the final
 *  squash frames are PRESENTED in sheet
 *  geometry, so a shrink keyed to it lands in
 *  the same beat and the still-scaled stack
 *  flashes for one frame inside the small
 *  window (Barney's detached thumbnail, A/B
 *  video 17:11) while the squash's tail is
 *  never drawn. Home cannot fail this way —
 *  its window never moves, so every frame
 *  presents in the geometry it started in.
 *  The gate therefore holds the shrink until
 *  BOTH signals have arrived, in either
 *  order: the driver-completion report AND
 *  a presented frame of the minimised branch
 *  laid out in the sheet (the host posts a
 *  frame callback off the branch's own
 *  layout report; the callback runs only
 *  after that frame has been presented).
 *  Shrink on the landing, not on the flag.
 *  Pure; the host consumes via reset() once
 *  the settle is applied, and resets on any
 *  new transition so a stale signal can
 *  never release a later shrink. */
class CapsuleLandingGate {
    private var driverCompleted = false
    private var landingFramePresented = false

    /** The Morph driver reported completion
     *  (the isRunning falling edge). Returns
     *  true iff the sheet shrink may be
     *  applied in this beat — only when the
     *  landing frame has already presented;
     *  false holds the settle for it. */
    fun onDriverCompleted(): Boolean {
        driverCompleted = true
        return landingFramePresented
    }

    /** A frame presenting the laid-out
     *  minimised branch has been shown.
     *  Returns true iff a settle is being
     *  held and must now be applied. */
    fun onLandingFramePresented(): Boolean {
        landingFramePresented = true
        return driverCompleted
    }

    /** A settle was consumed, or a new
     *  transition started: both signals
     *  belong to one landing only. */
    fun reset() {
        driverCompleted = false
        landingFramePresented = false
    }

    /** A driver completion is waiting for
     *  its landing frame. */
    val holding: Boolean
        get() = driverCompleted &&
            !landingFramePresented
}
