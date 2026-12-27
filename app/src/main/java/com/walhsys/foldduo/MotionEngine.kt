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
    /** v215 (theme parity): the app-level Reduce
     *  motion switch (Accessibility, default OFF).
     *  Set from Prefs at startup and on toggle; when
     *  ON, every duration that consults this policy
     *  collapses exactly as with system animations
     *  off. Default false = settled behaviour. */
    @Volatile var appReducedMotion: Boolean = false

    fun reducedMotion(animatorScale: Float): Boolean =
        appReducedMotion || animatorScale <= 0f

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

/** v205 Step 3: CapsuleMotionMachine is
 *  DELETED, with CapsuleMotionState,
 *  capsuleMotionState and the state-based
 *  capsuleSettleAccepted. Its duties were
 *  re-homed BEFORE the deletion, per the
 *  rewrite design §5: the settle-ownership
 *  table lives in capsuleSettleAcceptedForKind
 *  (Step 2), geometry ownership in
 *  CapsuleWindowApplier (Step 2), the landing
 *  gate inside the applier (Step 2), and the
 *  dwell arm/token bookkeeping in
 *  CapsuleDwellArbiter (below, this step).
 *  The historical race guards it absorbed —
 *  v188's double-settle, v161's dwell
 *  re-arm, v44's crossing — are pinned by
 *  the re-pointed V147/V160/V188/V199/V203
 *  cases and the V205 applier/arbiter tests.
 *  CapsuleSettleSource survives: it is the
 *  surface's settle vocabulary. */

/** Which home-stack driver reported completion.
 *  v188 (M3 audit §7.5): exactly ONE source owns
 *  each segment — the driver whose animation
 *  lands the capsule in that state (the
 *  ownership table itself lives in
 *  capsuleSettleAcceptedForKind since v205).
 *  A report from the non-owner is a full no-op
 *  in the host. This enum is the surface's
 *  settle vocabulary (CapsuleSurface's
 *  onDriverSettled output) and survives the
 *  machine's deletion. */
enum class CapsuleSettleSource { Morph, Squash }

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

    /** Both halves of the landing have
     *  arrived. v205: the window applier
     *  reads this when a held shrink is
     *  re-evaluated (e.g. at touch-stream
     *  end) without consuming a signal. */
    val isComplete: Boolean
        get() = driverCompleted &&
            landingFramePresented
}

/** v205 Step 2 (capsule-overlay rewrite design
 *  §2.2/§3 step 2): the settle-ownership table
 *  over window KINDS — capsuleSettleAccepted's
 *  rule, re-homed from the motion machine's
 *  states onto the applier's kinds (the ranks
 *  and the table are identical; v188's rule
 *  survives the machine). Pure. */
fun capsuleSettleAcceptedForKind(
        target: CapsuleWindowKind,
        source: CapsuleSettleSource): Boolean =
    when (target) {
        CapsuleWindowKind.Pancake ->
            source == CapsuleSettleSource.Squash
        CapsuleWindowKind.Mini ->
            source == CapsuleSettleSource.Morph
        CapsuleWindowKind.Expanded ->
            source == CapsuleSettleSource.Squash
        CapsuleWindowKind.Hidden -> false
    }

/** v205 Step 2: the host latch — EVERY input
 *  the overlay window geometry is a function
 *  of, as one value: the target kind, its
 *  sheet span and reply state, and the scalar
 *  readings the exact-rect builder consumes
 *  (mini width, anchor, surface, undo width,
 *  dock side). The applier compares latches;
 *  the host computes the latch and builds the
 *  window params from the same readings in
 *  the same beat, so the two cannot diverge.
 *  Pure data. */
data class CapsuleGeometryKey(
    val kind: CapsuleWindowKind,
    val sheet: Boolean,
    val replying: Boolean,
    val miniWidthDp: Float,
    val anchorPx: Int,
    val surfaceWDp: Int,
    val surfaceHDp: Int,
    val undoActive: Boolean,
    val islandLeft: Boolean)

/** v205 Step 2: one sanctioned geometry
 *  application: apply this latch's geometry
 *  now. [via] names the beat that earned it
 *  (refresh / summon / crossing / settle /
 *  landing / touch-end / reply / raise /
 *  rebuild) and is what the geometry DiagLog
 *  records — the parity checker of §50. */
data class CapsuleGeometryCommand(
    val key: CapsuleGeometryKey,
    val via: String)

/** v207 S3 (capsule-flying-bounce trace §1.3):
 *  two latches differ ONLY in the scalar
 *  readings that feed derivation — the anchor
 *  snap, the surface size, the dock side —
 *  while kind, sheet span, reply state, mini
 *  width and undo state all agree, AND at
 *  least one scalar actually differs. The
 *  scalar readings are re-read on every
 *  refresh with no stability requirement
 *  pre-v207, so a one-beat transient reading
 *  (a fold mid-flip, a taskbar-raise race)
 *  applied immediately as a window jump and
 *  applied back a beat later. The applier's
 *  hysteresis (two consecutive identical
 *  derivations) keys on exactly this shape;
 *  anything else — a kind change, a sheet or
 *  reply-span change, an undo-width change —
 *  is a real event with its own beat and is
 *  never delayed by the counter. Pure. */
fun capsuleScalarOnlyDiff(
        a: CapsuleGeometryKey,
        b: CapsuleGeometryKey): Boolean {
    if (a.kind != b.kind ||
            a.sheet != b.sheet ||
            a.replying != b.replying ||
            a.miniWidthDp != b.miniWidthDp ||
            a.undoActive != b.undoActive)
        return false
    return a.anchorPx != b.anchorPx ||
        a.surfaceWDp != b.surfaceWDp ||
        a.surfaceHDp != b.surfaceHDp ||
        a.islandLeft != b.islandLeft
}

/** v209 (capsule-expand-jump trace §2.3.2/§6
 *  S2): two latches differ ONLY in the mini
 *  width. Pre-v209 capsuleScalarOnlyDiff
 *  excluded miniW by design ("a real event
 *  with its own beat"), so the one latch field
 *  sourced from OTHER APPS' notification
 *  traffic — a shown app's count crossing
 *  1<->2 toggles its badge in the width maths,
 *  worth 10.56dp at fontScale 1.08 — executed
 *  on ONE sighting: at rest over Pancake the
 *  log shows it rebuilding the window at
 *  06:52:15 / 06:53:43 / 06:54:03 with no
 *  touch in between. A miniW-only change now
 *  joins the stability class (this predicate
 *  is its membership test) — with the absorb
 *  rule below carving out the kinds whose
 *  windows never read the field. Pure. */
fun capsuleMiniWidthOnlyDiff(
        a: CapsuleGeometryKey,
        b: CapsuleGeometryKey): Boolean {
    if (a.kind != b.kind ||
            a.sheet != b.sheet ||
            a.replying != b.replying ||
            a.anchorPx != b.anchorPx ||
            a.surfaceWDp != b.surfaceWDp ||
            a.surfaceHDp != b.surfaceHDp ||
            a.undoActive != b.undoActive ||
            a.islandLeft != b.islandLeft)
        return false
    return a.miniWidthDp != b.miniWidthDp
}

/** v209: the applier's stability class — the
 *  v207 scalar readings OR a miniW-only step.
 *  A change differing in BOTH (or in anything
 *  else) is in neither class: a real event
 *  with its own beat, never delayed. Pure. */
fun capsuleStabilityClassDiff(
        a: CapsuleGeometryKey,
        b: CapsuleGeometryKey): Boolean =
    capsuleScalarOnlyDiff(a, b) ||
        capsuleMiniWidthOnlyDiff(a, b)

/** v209 (trace §2.5): does this kind's window
 *  geometry consume the latch's mini width?
 *  capsuleExactWindowDimsDp reads miniWidthDp
 *  for Mini ONLY — Pancake is a fixed 36dp,
 *  Expanded takes the expanded width, Hidden
 *  is 1x1. A miniW-only change at a
 *  non-consuming kind therefore has NO window
 *  operation to earn: pre-v209 it executed a
 *  rebuild birth of a window with identical
 *  params (at Expanded, a fresh composition
 *  mid-episode — the trace's hazard S-H). The
 *  applier absorbs such changes into the
 *  latch instead (see onTarget). Pure. */
fun capsuleKindConsumesMiniWidth(
        kind: CapsuleWindowKind): Boolean =
    kind == CapsuleWindowKind.Mini

/** v205 Step 2: THE window applier — the
 *  overlay host's only path to window
 *  geometry. Geometry is a pure function of
 *  the host latch (CapsuleGeometryKey); the
 *  applier decides WHEN a latch may be
 *  applied, and its rules are the design's:
 *
 *  - GROWTH (target kind rank >= applied, or
 *    leaving Hidden, or Hidden itself)
 *    applies in the flip beat — the window is
 *    full-size BEFORE the morph's first
 *    frame.
 *  - A SHRINK is held at the larger geometry
 *    until the owning driver settles
 *    (capsuleSettleAcceptedForKind — the
 *    v188 ownership table, re-homed); the
 *    Expanded -> Mini shrink additionally
 *    waits for the LANDING (the v203 gate,
 *    promoted to this applier's defining
 *    rule: driver completion AND a presented
 *    frame of the minimised branch, either
 *    order).
 *  - NO application while a touch stream is
 *    active on the surface — a demanded
 *    application is held and flushed when
 *    the stream ends, if it is earned by
 *    then. This is the rule that closes the
 *    geometry-flap channel (diagnosis Part
 *    B): a notification repost re-deriving
 *    geometry mid-drag can no longer reach
 *    the window under the user's finger.
 *  - A same-kind latch change (sheet span,
 *    reply state, a scalar input) applies
 *    in its own beat — it is not a motion
 *    settle and no settle will ever come
 *    for it.
 *  - One accepted settle per episode: a
 *    duplicate settle report for the same
 *    target is a no-op (v188's duplicated
 *    retraction cannot recur), and a target
 *    change resets the settle and the
 *    landing gate, so no stale signal can
 *    release a later shrink early (v203's
 *    reset rule, re-homed).
 *
 *  The applier owns no window and no timer:
 *  it returns a CapsuleGeometryCommand and
 *  the host executes it. Pure and tested
 *  (V205Test's applier sequence tests). */
class CapsuleWindowApplier {
    var target: CapsuleWindowKind =
        CapsuleWindowKind.Hidden
        private set
    var applied: CapsuleWindowKind =
        CapsuleWindowKind.Hidden
        private set
    private var appliedKey: CapsuleGeometryKey? =
        null
    private var wantKey: CapsuleGeometryKey? =
        null
    private var settleIn = false
    private var touchStreamActive = false
    private val landingGate = CapsuleLandingGate()
    // v207 S3: scalar stability hysteresis
    // (see capsuleScalarOnlyDiff). A same-kind
    // latch that differs from the applied one
    // ONLY in the scalar readings must be
    // derived identically twice in a row
    // before it may apply — a one-beat flap
    // re-derives the settled latch (== applied)
    // and is forgotten. noteConfigurationChange
    // bypasses the counter for the next issued
    // command: a real surface change is
    // evidence, not a flap.
    // v209 (S2): the counter and the gate now
    // key on the STABILITY class
    // (capsuleStabilityClassDiff — scalars or
    // miniW-only), and onTarget absorbs a
    // miniW-only step at the kinds whose
    // windows never read the width before it
    // can reach this counter's gate at all.
    // The fields keep their scalar-era names:
    // they hold the one stability counter.
    private var pendingScalarKey:
        CapsuleGeometryKey? = null
    private var pendingScalarSightings = 0
    private var scalarConfigBypass = false

    /** A motion segment is still owed its
     *  settle (the host defers a window
     *  raise on this, as it did on the
     *  machine's reading). */
    val transitioning: Boolean
        get() = applied != target

    /** The host's configuration change: the
     *  next derivation is the new surface, not
     *  a flap — bypass the scalar stability
     *  counter for the next issued command and
     *  forget any pending flap. */
    fun noteConfigurationChange() {
        scalarConfigBypass = true
        pendingScalarKey = null
        pendingScalarSightings = 0
    }

    /** The host's derivation produced this
     *  latch. Returns the command when the
     *  latch may be applied in this beat. */
    fun onTarget(key: CapsuleGeometryKey,
                 via: String):
            CapsuleGeometryCommand? {
        if (key.kind != target) {
            target = key.kind
            settleIn = false
            landingGate.reset()
        }
        wantKey = key
        // v207 S3: count consecutive identical
        // scalar-only derivations (the flap
        // filter's memory). A derivation equal
        // to the applied latch, or differing in
        // anything but scalars, clears it.
        // v209 (S2a): the counted class is the
        // STABILITY class — a miniW-only step
        // counts too (capsuleStabilityClassDiff).
        val appliedNow = appliedKey
        if (appliedNow != null &&
                capsuleStabilityClassDiff(
                    appliedNow, key)) {
            if (key == pendingScalarKey)
                pendingScalarSightings++
            else {
                pendingScalarKey = key
                pendingScalarSightings = 1
            }
        } else {
            pendingScalarKey = null
            pendingScalarSightings = 0
        }
        // v209 (S2b, trace §2.5/§6): ABSORB a
        // miniW-only change whose kind's window
        // never reads miniW (Pancake / Expanded
        // / Hidden): the latch advances, NO
        // window operation is issued — the
        // pre-v209 rebuild birth carried
        // identical params, and at Expanded it
        // re-birthed the sheet mid-episode
        // (hazard S-H). Stability is not asked
        // first: the two-sighting rule exists
        // to protect window operations, and
        // where none can result the latch
        // simply tracks the derivation — a
        // kind change always derives fresh, so
        // an absorbed flap can never reach a
        // window. Never while a touch stream
        // is active: a latch held by the
        // stream flushes whole at stream end
        // (the v205 contract, pinned by
        // V205Test's repost-storm case). At
        // Mini the width is real geometry:
        // no absorb — the stability class
        // above governs it.
        if (!touchStreamActive &&
                appliedNow != null &&
                key.kind == appliedNow.kind &&
                capsuleMiniWidthOnlyDiff(
                    appliedNow, key) &&
                !capsuleKindConsumesMiniWidth(
                    key.kind)) {
            appliedKey = key
            return null
        }
        return tryApply(via)
    }

    /** A home-stack driver reported
     *  completion (the surface's
     *  onDriverSettled output). Unaccepted
     *  and duplicate reports are full
     *  no-ops (v188). */
    fun onDriverSettled(
            source: CapsuleSettleSource):
            CapsuleGeometryCommand? {
        if (!capsuleSettleAcceptedForKind(
                target, source)) return null
        if (settleIn) return null
        settleIn = true
        if (source == CapsuleSettleSource.Morph &&
                applied == CapsuleWindowKind
                    .Expanded &&
                target == CapsuleWindowKind.Mini)
            landingGate.onDriverCompleted()
        return tryApply("settle")
    }

    /** A presented frame of the minimised
     *  branch (the surface's onLandingFrame
     *  output, presented via the host's
     *  frame callback). Releases a held
     *  Morph settle when the gate completes. */
    fun onLandingFramePresented():
            CapsuleGeometryCommand? {
        if (!landingGate
                .onLandingFramePresented())
            return null
        if (!settleIn) return null
        return tryApply("landing")
    }

    /** The surface's touch stream started or
     *  ended (its onTouchStreamActive
     *  output). While a stream is active NO
     *  command is issued; at its end, an
     *  earned held application flushes. */
    fun onTouchStreamActive(active: Boolean):
            CapsuleGeometryCommand? {
        touchStreamActive = active
        if (active) return null
        return tryApply("touch-end")
    }

    private fun tryApply(via: String):
            CapsuleGeometryCommand? {
        val want = wantKey ?: return null
        if (want == appliedKey) return null
        if (touchStreamActive) return null
        if (want.kind != applied) {
            val growth = want.kind ==
                    CapsuleWindowKind.Hidden ||
                want.kind.rank >= applied.rank
            if (!growth) {
                if (!settleIn) return null
                if (applied ==
                        CapsuleWindowKind.Expanded &&
                    want.kind ==
                        CapsuleWindowKind.Mini &&
                    !landingGate.isComplete)
                    return null
            }
        } else {
            // v207 S3: a same-kind scalar-only
            // change waits for its second
            // consecutive derivation (a real
            // surface change bypasses via
            // noteConfigurationChange). Every
            // other same-kind change (sheet,
            // reply span, undo) keeps its v205
            // own-beat application.
            // v209 (S2a): the gate's class is
            // the stability class — a miniW-only
            // step at Mini (the one kind whose
            // window consumes the width) waits
            // for its second consecutive
            // derivation exactly as a scalar
            // step does. ONE exception, scoped
            // to the miniW shape: a miniW-only
            // latch HELD by a touch stream
            // flushes whole at stream end (via
            // touch-end) — the v205 contract
            // ("the current latch flushes as
            // exactly one command", pinned with
            // a miniW-carrying latch by
            // V205Test's repost-storm case); the
            // gate governs derivations arriving
            // in their own beat, not the release
            // of held state. Scalar-only keeps
            // the v207 gate at every via,
            // touch-end included.
            val appliedNow = appliedKey
            if (appliedNow != null &&
                    capsuleStabilityClassDiff(
                        appliedNow, want)) {
                val heldFlush = via == "touch-end" &&
                    capsuleMiniWidthOnlyDiff(
                        appliedNow, want)
                val stable = scalarConfigBypass ||
                    heldFlush ||
                    (pendingScalarKey == want &&
                        pendingScalarSightings >= 2)
                if (!stable) return null
            }
        }
        applied = want.kind
        appliedKey = want
        if (scalarConfigBypass)
            scalarConfigBypass = false
        return CapsuleGeometryCommand(want, via)
    }
}

/** v207 S1 (capsule-flying-bounce trace §1.1/
 *  §2.2): HOW an applier command is executed —
 *  the decision the executor consumes, pure.
 *  The trace convicted the presentation, not
 *  the geometry: every in-place updateViewLayout
 *  geometry change is frame-animated by the
 *  platform into a slide/squash (the project's
 *  own Taskbar record, Taskbar.kt:207-213 —
 *  whose fix, rebuild the window fresh at the
 *  new geometry, the capsule host never
 *  adopted). On the overlay the settle therefore
 *  presented TWO squash-shaped motions (the
 *  in-window squash tween, then the platform's
 *  rendering of the window shrink) where home —
 *  identical squash, no-op settle, a window that
 *  never moves — presents one. And any anchor /
 *  side / surface step with no driver motion of
 *  its own read as the capsule FLYING.
 *
 *  REBUILD (the window is born fresh at the new
 *  geometry, old removed after — the
 *  raiseAboveTaskbar order) when the change has
 *  no driver cover:
 *  - a driver-earned application (via settle /
 *    landing / a touch-end flush of an earned
 *    settle): the composition already presents
 *    the final state, so the window must ARRIVE
 *    there, not travel there;
 *  - a same-kind latch change (anchor step, side
 *    flip, surface change, mini-width or undo
 *    span): no settle will ever come for it and
 *    no driver plays over it.
 *
 *  IN-PLACE (the v206 executor) when a driver
 *  owns the beat or nothing is presented:
 *  - a flip-beat kind change (refresh / summon /
 *    crossing): the morph, the reverse squash or
 *    the appear plays INSIDE the grown window in
 *    the same beat and covers the growth — a
 *    window born in that beat would compose the
 *    target state directly and the driver would
 *    never run (the raise path's own deferral
 *    rule, applied to geometry);
 *  - the reply-typing span's transitions either
 *    way: the visual window is the IME target
 *    there, and a birth mid-span would drop the
 *    keyboard connection;
 *  - a same-kind sheet-span flip on a flip
 *    beat: the sheet's own in-window
 *    presentation covers its span change (the
 *    v199/v204 sheet behaviour, shipped and
 *    accepted) — only a driver-earned arrival
 *    (settle / landing / touch-end) rebuilds
 *    regardless of the sheet bit;
 *  - a change to Hidden: nothing is presented,
 *    so nothing can travel;
 *  - v212 C2: the Expanded -> Mini shrink on a
 *    settle-class beat (the overlay collapse's
 *    landing) REBUILDS again — v211's C1
 *    in-place carve-out for this one command is
 *    SUPERSEDED. C1 was log-proven live and its
 *    premise (the pill's screen rect invariant
 *    across the resize, so nothing travels) was
 *    falsified on device by Barney's v211 film
 *    (capsule-v211-sidejump trace): the vanish
 *    persisted with a LONGER gap, plus a slide
 *    v210 never had — the platform's
 *    presentation of an in-place full-screen ->
 *    small resize, whose remapped object is the
 *    whole buffer, not the pill (the v207 S1
 *    class, in its most exposed form). The
 *    rebuild returns for this journey, with its
 *    own v210 fault (removeView before the
 *    replacement presented) answered by the
 *    executor's present-before-remove deferral
 *    (CapsulePresentBeforeRemove, below): the
 *    sheet stays up until the new window's
 *    first frame has presented. Same-kind
 *    settle rebuilds are unchanged;
 *  - via raise / rebuild: the window was just
 *    born at the applied geometry in this same
 *    beat — the executor never births twice in
 *    one beat.
 *  The applier's decisions and beats are
 *  untouched by this function; it only routes
 *  the execution of a command already issued. */
fun capsuleGeometryNeedsRebuild(
        oldKey: CapsuleGeometryKey,
        newKey: CapsuleGeometryKey,
        via: String): Boolean {
    if (oldKey == newKey) return false
    if (oldKey.replying || newKey.replying)
        return false
    if (via == "raise" || via == "rebuild")
        return false
    if (via == "settle" || via == "landing" ||
            via == "touch-end") {
        // v212 C2 (capsule-v211-sidejump
        // trace Q5): the Expanded -> Mini
        // shrink routes to the REBUILD
        // executor again — v211's C1
        // carve-out here (this one command
        // returning false) is superseded.
        // C1 executed exactly as designed
        // (log-proven: apply via=landing,
        // no birth line), and the device
        // film falsified its premise: the
        // in-place full-screen -> small
        // resize is presented by the
        // platform as a vanish, a gap LONGER
        // than the rebuild's, and a slide —
        // the remapped object is the whole
        // full-screen buffer whose only
        // visible object is the pill, so the
        // pill leaves the presented slice
        // (the v207 S1 finding, which C1
        // re-exposed on exactly one beat).
        // The rebuild's own fault (v210:
        // the sheet removed before the
        // replacement presented) is answered
        // in the executor, not here: the
        // host defers the old window's
        // removal until the new window's
        // first frame has presented
        // (CapsulePresentBeforeRemove). The
        // routing table is otherwise exactly
        // v211's: same-kind settle rebuilds
        // (anchor steps, the Pancake settle)
        // rebuild, as they always have.
        return true
    }
    if (oldKey.kind != newKey.kind) return false
    if (newKey.kind == CapsuleWindowKind.Hidden)
        return false
    if (oldKey.sheet != newKey.sheet) return false
    return true
}

/** v212 C2: the present-before-remove
 *  decision — the temporal half of the
 *  rebuild executor's deferral for the
 *  Expanded -> Mini journey, pure. The host
 *  arms it at the C2 birth (the new Mini
 *  window born, the old sheet still up and
 *  presenting the landed pill); the removal
 *  of the old window may be issued by
 *  EXACTLY ONE beat afterwards:
 *  - onPresented(): the new window's
 *    presented signal (its minimised branch
 *    laid out + the frame beat that presents
 *    that layout, the v203 idiom the host
 *    wires) — the normal path; or
 *  - flush(): a superseding beat (a new
 *    geometry command, a window rebuild, the
 *    service's teardown) that cannot leave
 *    a second capsule window standing.
 *  Whichever fires first issues the removal
 *  and disarms; every later call is a
 *  no-op, and a presented signal that
 *  arrives before any arm issues nothing.
 *  The host owns the view identity checks
 *  (the signal must come from the armed
 *  pair's NEW window, with a non-empty
 *  branch rect); this core owns only the
 *  ordering — removal never before the
 *  presented signal on the normal path,
 *  never twice. */
class CapsulePresentBeforeRemove {
    private var armed = false
    private var issued = false

    val isArmed: Boolean
        get() = armed

    /** A C2 birth: a new window stands in
     *  front of an old one whose removal is
     *  now owed to a future beat. Re-arming
     *  starts a fresh cycle. */
    fun arm() {
        armed = true
        issued = false
    }

    /** The new window's presented signal.
     *  Returns true for the ONE call that
     *  may issue the removal. */
    fun onPresented(): Boolean {
        if (!armed || issued) return false
        issued = true
        armed = false
        return true
    }

    /** A superseding beat / teardown.
     *  Returns true for the ONE call that
     *  must issue the removal now (armed and
     *  not already issued by the presented
     *  signal). */
    fun flush(): Boolean {
        if (!armed || issued) return false
        issued = true
        armed = false
        return true
    }
}

/** v218: the LANDING handoff's frame-beat
 *  fallback decision, pure — the insurance
 *  the post-close touch-block trace
 *  (launcher-capsule-postclose-touch-block-
 *  trace-2026-12-27) convicted the landing
 *  of lacking. Its two siblings (Small and
 *  Expansion handoffs) already carried a
 *  two-frame-beat fallback because the
 *  incoming branch's witness "cannot be
 *  promised"; the landing depended on the
 *  same unpromised witness — the incoming
 *  standing window's branch is laid out
 *  permanently and the landing beat changes
 *  neither its position nor its size, so its
 *  change-event witness may never re-fire —
 *  and when it did not, the full-screen
 *  touchable SHEET window stood over the
 *  app for the whole Mini dwell, eating
 *  every touch, until the Pancake command's
 *  flush released it.
 *  The host posts frame beats on the
 *  incoming standing window and feeds each
 *  one here: the beat completes the handoff
 *  through the shared core (onPresented —
 *  the core still owns exactly-once) only
 *  at the SECOND beat, and only while the
 *  core is still armed for THIS pair
 *  (pairMatches = the host's identity check
 *  on its armed presented view). A presented
 *  signal that lands first disarms the
 *  core, and every later beat is a no-op;
 *  a beat for a different pair never
 *  touches the core at all. */
class CapsuleLandingFrameBeat {
    private var beats = 0

    /** One frame beat ran on the incoming
     *  window. Returns true for the ONE beat
     *  that completes the handoff (the host
     *  then issues the retirement at
     *  "framebeat"). */
    fun onBeat(core: CapsulePresentBeforeRemove,
               pairMatches: Boolean): Boolean {
        if (!pairMatches || !core.isArmed)
            return false
        beats++
        return beats >= 2 && core.onPresented()
    }
}

/** v213: WHICH window presents a geometry
 *  kind — the standing-window design's
 *  presenter table, pure. The overlay host
 *  owns TWO windows from this build on:
 *  the SHEET window (the pre-v213 root —
 *  the full-screen sheet span and every
 *  state it has ever served) and the
 *  STANDING window (born once at overlay
 *  start, kept alive and composed for the
 *  overlay's lifetime, serving the small
 *  capsule kinds). Expanded is the sheet
 *  window's, by the v199 A design; Mini
 *  and Pancake are the standing window's;
 *  Hidden is presented by neither. The
 *  host's fallback (the standing window
 *  unavailable) is expressed by the
 *  ROUTE below, not by this table: this
 *  function states the design's intent,
 *  the route states what this command
 *  does about it.
 *  v214 (capsule-v213-pancake-bounce
 *  trace): the standing window is TWO
 *  windows from this build on — one per
 *  small kind (StandingMini /
 *  StandingPancake), each born with the
 *  window set and kept warm. v213 served
 *  both small kinds from ONE window, so
 *  the Mini -> Pancake settle resized
 *  that window in place (325x194 ->
 *  94x189 in one updateViewLayout at the
 *  settle beat) and the platform's
 *  frame-animated presentation of the
 *  resize replayed a second squash of
 *  the settled sliver — the pancake
 *  bounce §73 filmed. With a window per
 *  kind, no window is ever resized at a
 *  settle beat: the settle is a handoff
 *  (see SmallHandoff in the route). */
enum class CapsuleWindowPresenter {
    Sheet, StandingMini, StandingPancake,
    None }

/** v213: the presenter of [kind] in the
 *  standing-window design (see the enum).
 *  Pure.
 *  v214: Mini and Pancake have their OWN
 *  standing windows (see the enum). */
fun capsuleWindowPresenterFor(
        kind: CapsuleWindowKind):
        CapsuleWindowPresenter = when (kind) {
    CapsuleWindowKind.Expanded ->
        CapsuleWindowPresenter.Sheet
    CapsuleWindowKind.Mini ->
        CapsuleWindowPresenter.StandingMini
    CapsuleWindowKind.Pancake ->
        CapsuleWindowPresenter
            .StandingPancake
    CapsuleWindowKind.Hidden ->
        CapsuleWindowPresenter.None
}

/** v213: HOW one applier command is
 *  executed across the two windows — the
 *  journey routing the host consumes,
 *  pure. Decided from the PREVIOUS
 *  executed latch's ACTUAL presenter and
 *  the new latch's INTENDED presenter:
 *  - SheetPath: the pre-v213 executor
 *    path on the sheet window, verbatim
 *    (capsuleGeometryNeedsRebuild routes
 *    between its rebuild and in-place
 *    executors). Every journey the
 *    standing window cannot serve —
 *    because it was never born, or
 *    because it is not the window
 *    presenting the previous kind — takes
 *    this path, so the v212 behaviour
 *    (C2 included) survives intact as
 *    the fallback, journey for journey.
 *  - StandingSync: the command stays
 *    inside ONE standing window (a
 *    same-kind step: a badge / anchor /
 *    undo step at a small kind) — an
 *    in-place params sync on that
 *    window. No birth, no rebuild: a
 *    standing window is never reborn by
 *    geometry. (v213 also routed the
 *    Mini <-> Pancake size step here;
 *    v214 moved that step to
 *    SmallHandoff — the in-place resize
 *    it executed at the squash's settle
 *    beat is the convicted pancake
 *    bounce, see the trace.)
 *  - SmallHandoff (v214): the command
 *    crosses between the two standing
 *    windows (Mini -> Pancake at the
 *    squash's settle beat, Pancake ->
 *    Mini at the unsquash's flip beat):
 *    the incoming kind's standing
 *    window — already at its exact
 *    rect, already presenting the
 *    settled state, because both
 *    surfaces run the same drivers
 *    from the same target flip — is
 *    SHOWN, and the outgoing window
 *    retires on its presented signal
 *    through the same
 *    CapsulePresentBeforeRemove core
 *    (the host adds the expansion's
 *    two-frame-beat fallback for this
 *    pair: the Pancake window's
 *    minimised branch is not composed
 *    at rest p=1, so its branch
 *    witness cannot be promised).
 *    NO window is born, resized or
 *    removed at the beat — the settle
 *    executes no updateViewLayout on
 *    the presenting window at all,
 *    which is the whole point: the
 *    platform has no resize to
 *    frame-animate.
 *  - LandingHandoff: the sheet window
 *    presents the previous kind, the
 *    standing window takes the new one
 *    (Expanded -> Mini, Expanded ->
 *    Pancake): the standing window is
 *    handed the span ONLY at a landing
 *    (the previous kind is Expanded).
 *    A fallback span's small-kind
 *    journeys (a sheet window presenting
 *    Mini -> Pancake, a badge step at a
 *    sheet-presented Mini) stay on the
 *    sheet window's SheetPath until the
 *    next landing hands the span over —
 *    a mid-span swap would replace the
 *    pancake's in-composition squash
 *    with a window swap for no landing
 *    reason. (V213Test caught the
 *    un-gated table handing Mini ->
 *    Pancake over mid-span; the gate is
 *    this build's own test doing its
 *    job.) The standing window is
 *    positioned at the new kind's exact
 *    rect while still hidden and SHOWN;
 *    the sheet window retires (hidden)
 *    only on the standing window's
 *    presented signal, through the
 *    CapsulePresentBeforeRemove core —
 *    REUSED for this second consumer,
 *    deliberately: the temporal contract
 *    (a retirement owed to a future beat,
 *    issued exactly once, by the signal
 *    or by a flush) is identical to
 *    C2's, and one core owns it.
 *  - ExpansionHandoff: the standing
 *    window presents the previous kind,
 *    the sheet window takes the new one
 *    (Mini/Pancake -> Expanded): the
 *    sheet window is synced to the sheet
 *    geometry while still hidden and
 *    SHOWN; the standing window retires
 *    on the sheet's presented signal
 *    (the same core; the host adds a
 *    two-frame-beat fallback for this
 *    direction only — the incoming
 *    branch is inside a running morph,
 *    the one witness whose firing the
 *    tree cannot promise).
 *  - RetireStanding: the standing
 *    window presents the previous kind
 *    and the new kind is Hidden: the
 *    standing window simply hides. (A
 *    sheet window presenting into
 *    Hidden keeps the SheetPath — the
 *    pre-v213 in-place Hidden sync,
 *    whose content gate closes in the
 *    same beat.)
 *  - ShowStanding: nothing presented
 *    the previous kind and the standing
 *    window takes the new one (Hidden
 *    -> Mini/Pancake): the standing
 *    window is positioned while hidden
 *    and shown; the appear is the
 *    composition's own, as before. */
enum class CapsuleWindowRoute {
    SheetPath, StandingSync, LandingHandoff,
    ExpansionHandoff, RetireStanding,
    ShowStanding,
    // v214: Mini <-> Pancake crosses
    // between the two standing windows.
    SmallHandoff }

/** v213: the route for one command.
 *  [standingAlive] — the standing windows
 *  exist (born at overlay start and not
 *  since destroyed); it decides the new
 *  kind's INTENDED presenter (a small
 *  kind intends its standing window only
 *  if the set is alive). [standingPresents]
 *  — the standing set is the window set
 *  actually presenting the small kinds
 *  right now; it decides the PREVIOUS
 *  kind's ACTUAL presenter (after a
 *  fallback landing the sheet window
 *  presents Mini, and the journeys that
 *  follow are its SheetPath until a
 *  landing hands the small kinds over).
 *  Pure; executed by V213Test over the
 *  full table and over scripted episodes
 *  (v214: V214Test executes the split
 *  table; V213Test's small-kind rows are
 *  superseded inline there). */
fun capsuleWindowRoute(
        previousKey: CapsuleGeometryKey?,
        newKey: CapsuleGeometryKey,
        standingAlive: Boolean,
        standingPresents: Boolean):
        CapsuleWindowRoute {
    fun presenter(kind: CapsuleWindowKind,
            smallIsStanding: Boolean):
            CapsuleWindowPresenter =
        when (kind) {
            CapsuleWindowKind.Expanded ->
                CapsuleWindowPresenter.Sheet
            CapsuleWindowKind.Mini ->
                if (smallIsStanding)
                    CapsuleWindowPresenter
                        .StandingMini
                else CapsuleWindowPresenter
                    .Sheet
            CapsuleWindowKind.Pancake ->
                if (smallIsStanding)
                    CapsuleWindowPresenter
                        .StandingPancake
                else CapsuleWindowPresenter
                    .Sheet
            CapsuleWindowKind.Hidden ->
                CapsuleWindowPresenter.None
        }
    fun CapsuleWindowPresenter.isStanding():
            Boolean =
        this == CapsuleWindowPresenter
            .StandingMini ||
        this == CapsuleWindowPresenter
            .StandingPancake
    val from = if (previousKey == null)
        CapsuleWindowPresenter.None
    else presenter(previousKey.kind,
        standingPresents)
    val to = presenter(newKey.kind,
        standingAlive)
    return when {
        from == to && from.isStanding() ->
            CapsuleWindowRoute.StandingSync
        from.isStanding() && to.isStanding() ->
            CapsuleWindowRoute.SmallHandoff
        from == CapsuleWindowPresenter.Sheet &&
            to.isStanding() &&
            previousKey?.kind ==
                CapsuleWindowKind.Expanded ->
            CapsuleWindowRoute.LandingHandoff
        from.isStanding() &&
            to == CapsuleWindowPresenter.Sheet ->
            CapsuleWindowRoute.ExpansionHandoff
        from.isStanding() &&
            to == CapsuleWindowPresenter.None ->
            CapsuleWindowRoute.RetireStanding
        from == CapsuleWindowPresenter.None &&
            to.isStanding() ->
            CapsuleWindowRoute.ShowStanding
        else -> CapsuleWindowRoute.SheetPath
    }
}

/** v212: ONE minimised-branch layout
 *  report, as read INSIDE the surface's
 *  composition at the branch's own layout
 *  (SideIsland, via onGloballyPositioned) —
 *  the payload of the content witness line
 *  (capsuleContentWitnessDiagLine) and of
 *  the C2 presented signal. The rect is the
 *  branch's LAYOUT rect in WINDOW
 *  coordinates (positionInWindow + size —
 *  a graphicsLayer transform never feeds
 *  it); the host adds the reporting
 *  window's on-screen location to place it
 *  on the display. The state fields are
 *  the surface's presentation state at the
 *  report: shown (capsuleShown — the
 *  appear driver's visibility input),
 *  morphTarget / landed / layerEngaged
 *  (the shared retract intercept's own
 *  readings), appearArmed (the appear
 *  driver's arming for this composition —
 *  animateAppear as the host resolved it;
 *  armed = a scaleIn enter replays on
 *  show, not armed = EnterTransition.None).
 *  Plain data; the composition builds it,
 *  the host consumes it. */
data class CapsuleBranchWitness(
    val windowX: Int,
    val windowY: Int,
    val width: Int,
    val height: Int,
    val shown: Boolean,
    val morphTarget: Boolean,
    val landed: Boolean,
    val layerEngaged: Boolean,
    val appearArmed: Boolean)

/** v205 Step 3: the dwell arbiter — the
 *  motion machine's dwell half, re-homed
 *  before the machine's deletion. A dwell is
 *  a deadline + the kind it will ask for; a
 *  wakeup presents its token and the arbiter
 *  decides. The rules are the machine's own:
 *  - re-arming the SAME deadline+target
 *    returns the LIVE token, so a refresh
 *    storm cannot postpone the dwell (v161:
 *    the For now pill sat over other apps
 *    forever because every wakeup re-armed);
 *  - a target change invalidates every armed
 *    token (the host calls invalidate() from
 *    its target funnel, as the machine's
 *    goTo invalidated on a real transition),
 *    so a stale wakeup can never fire after
 *    an interrupt/reverse;
 *  - due() fires exactly once and only at
 *    or after the deadline.
 *  The arbiter owns no transition: due()
 *  returns the kind and the host refreshes
 *  (the derivation re-reads the deadline
 *  state and lands the capsule where it
 *  belongs). Pure. */
/** v207 S5: what an arm() call DID — the dwell
 *  witness's vocabulary. The ~70s Mini dwell
 *  in the §54 log could not be convicted or
 *  cleared because the arbiter's arms were
 *  invisible: a deadline replaced by a fresh
 *  IslandState write (a busy shade re-arming
 *  in 3s steps) and a deadline simply held
 *  look identical from outside. Pure data. */
enum class DwellArmOutcome {
    ARMED, REPLACED, UNCHANGED }

/** v207 S5: one arm() call's report — the
 *  outcome plus the deadline and target it
 *  settled on. The host turns a non-UNCHANGED
 *  report into a DiagLog line; dwell
 *  BEHAVIOUR is untouched by the witness. */
data class DwellArmReport(
    val outcome: DwellArmOutcome,
    val deadlineMs: Long,
    val target: CapsuleWindowKind)

class CapsuleDwellArbiter {
    private var deadlineMs: Long? = null
    private var target: CapsuleWindowKind? =
        null
    private var epoch: Long = 0L

    /** v207 S5: the last arm() call's report
     *  (null until the first arm). Read by the
     *  host for the dwell witness line. */
    var lastArmReport: DwellArmReport? = null
        private set

    val pending: Boolean
        get() = deadlineMs != null

    /** Arm (or re-arm) the dwell. Returns the
     *  token a wakeup must present. */
    fun arm(deadlineMs: Long,
            target: CapsuleWindowKind): Long {
        if (this.deadlineMs == deadlineMs &&
                this.target == target) {
            lastArmReport = DwellArmReport(
                DwellArmOutcome.UNCHANGED,
                deadlineMs, target)
            return epoch
        }
        lastArmReport = DwellArmReport(
            if (this.deadlineMs == null)
                DwellArmOutcome.ARMED
            else DwellArmOutcome.REPLACED,
            deadlineMs, target)
        this.deadlineMs = deadlineMs
        this.target = target
        return ++epoch
    }

    /** Disarm (the host's no-dwell cases:
     *  undo up, a ringing call, wrong target). */
    fun clear() {
        if (deadlineMs == null) return
        deadlineMs = null
        target = null
        epoch++
    }

    /** A real target change happened: every
     *  armed token is stale. */
    fun invalidate() {
        deadlineMs = null
        target = null
        epoch++
    }

    /** A wakeup asks; the arbiter decides.
     *  Stale token or early wakeup: null.
     *  Due: the armed kind, exactly once. */
    fun due(token: Long,
            nowMs: Long): CapsuleWindowKind? {
        if (token != epoch) return null
        val deadline = deadlineMs ?: return null
        if (nowMs < deadline) return null
        val armed = target ?: return null
        deadlineMs = null
        target = null
        epoch++
        return armed
    }
}
