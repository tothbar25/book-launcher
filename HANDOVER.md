# Boo(k) Launcher handover - v198 (0.198.0 / 204)

Swipe-out repair on both surfaces + the
minimised capsule opening to its card stack,
from Barney's v196 device reports (25 Dec
morning). Items 1–3 built; Item 4 reported
with evidence (no mechanism in code — see
below); Item 5 dropped at Barney's direction
(11:35) in favour of the v199 overlay window
re-architecture, with its frame evidence
preserved below for that brief. DEVICE-
UNPROVEN. No Play push. Direct install-over
v197 (signer b0421d87…25abc, identical).

## Item 1 - overlay swipe-out: displacement,
not velocity

capsuleSwipe (MainActivity.kt) rode
detectDragGestures; its main-pass slop /
consumption bookkeeping dropped slow drags —
over the overlay the events arrive forwarded
through the touch proxy, and inside the
expanded stack the scrollable column competes
for the same moves — so only a deliberate
FAST swipe registered (Barney: "works
sometimes but only with a very deliberate
fast swipe"). Replaced with a raw
awaitEachGesture detector (the proven
pancake-drag pattern): TOTAL displacement
from the finger-down point decides via the
new pure capsuleSwipeDecision(dxDp, dyDp,
islandLeft, thresholdDp) in Island.kt — the
function takes no velocity input, so a slow
drag past the threshold fires identically to
a flick. Discipline preserved: nothing is
consumed before the swipe fires (taps and
long-press stay combinedClickable's); a move
arriving already consumed aborts the
detector (scroll-wins inside the expanded
stack — settled rule); after firing, the
gesture tail is consumed. Thresholds
unchanged (26dp mini call sites / 40dp
default, 14dp expanded).

## Item 2 - home swipe-out: two vetoes, one
new flag

Mechanism proven in code. swipeOutToPancake
sets userPancaked and calls minimise(
explicitPancake = true), but on home the
pancake is gated by capsuleHomePancakedAll,
whose v169 home term is `!homeProper &&
userPancaked && …` — userPancaked is vetoed
on home BY DESIGN (it targets stale flags
carried home from over-app swipes; that
protection stays). Second veto: the overlay
service's refresh() force-clears
userPancaked whenever home-proper (v165
anti-stale clear), in the same beat the
swipe sets it. Fix: new IslandState.
homeSwipePancaked, armed ONLY by
swipeOutToPancake when onHomeProper() was
true at the swipe (set after minimise(), in
the swipe beat, so neither minimise's
guards nor the refresh clear can race it);
the refresh clear never touches it. Gate
amended: (homeProper && homeSwipePancaked)
|| (!homeProper && (userPancaked ||
library/live terms)) — new parameter
defaults false, so every pre-v198 test call
site compiles unchanged. Cleared beside
every IslandState userPancaked clear (undo,
summon, call seed, ringing→answered, new
event, after-removal, expandIntentCapsule)
and in LauncherCapsule's onSummon. A stale
flag carried home still cannot pancake the
home capsule (V198Test pins both sides).

## Item 3 - minimised capsule opens to cards

The tap already routed to mode=Expanded on
both surfaces; the real defect was in the
footer: CapsuleIntentCard returned the WHOLE
footer early when the app pick was dismissed
(pre-v193 semantics), so a dismissed For now
pick emptied the expanded stack even when
Continue browsing / Morning briefing
qualified — while the pill face could still
show the browsing pick. Fix: new pure
capsuleCardCandidates(appPickConfidence,
appPickDismissed, browsingVisits,
briefingEligible) beside capsuleCardPlan in
IntentUi.kt; the footer builds candidates
through it and dismissal suppresses only
FOR_NOW. Pill face unchanged; home and
overlay share the footer, so the behaviour
is identical everywhere.

## Item 4 - overlay card overlap on v197:
evidence, no code change (by design)

Barney's v197 video (e5054ef7…, overlay over
My Files, ~18.5–24s) was frame-read at
1/2/8/12fps (frames in workspace/ecosystem/
v198-frames*, v198-frames-hi/, v198-frames-
all/). Findings: the expanded stack (Samsung
Capture live card, Muse "Download complete"
card, Facebook Continue-browsing card,
Boo(k) Browser For now card) stacks with a
consistent ~10dp gap in every frame; NO
card-on-card overlap and no covered
notification text found in the segment; the
grey circles on card borders are the
recording's touch indicators. Code fact:
the overlay has NO separate per-card windows
— one visual ComposeView hosts the identical
CapsuleRoot → CapsuleExpandedBubbles Column
as home (IslandOverlay.kt); the only other
window is the transparent touch proxy, which
draws nothing. So there is no overlay-only
stacking mechanism for v197's Column fix to
have missed. One real anomaly: at ~20s the
whole stack makes a single discrete ~60px
relayout jump when the live Samsung card's
height changes (one-beat reflow, not a
smooth scroll) — a candidate for the v199
window work, not a stacking overlap. Timing
note: the recording clock reads 11:27 and
book-launcher-v197.apk was downloaded at
11:23 (visible in-frame), so the video may
predate the v197 install; the clean stacking
the frames show is consistent with v197's
Column fix already being in effect. If the
overlap recurs on v198, a fresh video on
v198 is the next evidence step.

## Item 5 - DROPPED (Barney, 25 Dec 11:35):
evidence kept for the v199 brief

No Item 5 code was written; nothing to
revert. Frame evidence (12fps extraction,
workspace/ecosystem/v198-frames-retract2/):
after the v190 transform lands (miniaturised
stack correctly dock-anchored at top-right),
the pill appears displaced — measured with
visual grounding at x≈475–704px on the
1080px-wide surface (its home is ≈840–
1065px) — then migrates right in at least
two steps (≈741–965px, then ≈840–1065px)
over ~0.35s, reading as flight + settle
bounce. Mechanism, from the layout code:
the transform itself is in-window and
anchored correctly, but AFTER it lands the
settle re-places the window from scratch —
syncWindowParams recomputes placement per
sync (gravity TOP|dock-side branch OR the
explicit-X branch from latchedDockEdgePx),
and the latch itself is re-captured from
the window's new location on every layout
(IslandOverlay.kt layout listener). So one
retract can produce up to three window
placements (held expanded placement → settle
placement → re-pin after re-latch), and any
disagreement between the latched edge and
the mini window's real landing edge (the
width-dependent Samsung gravity inset the
v150/v151 comments document) shows up as a
horizontal flight. This is precisely what
the v199 full-screen sheet window model
replaces; do not patch the small-window
placement further.

## Preserves / regression gate

v197 Column stack + switch-row padding;
v190 transform motion + solid contract;
home morph path otherwise untouched;
pancake squash; taskbar window untouched;
v187 categories; v196 core adoption (no
shared-core edits). Build: assembleRelease +
bundlePlayRelease + compileReleaseUnitTest-
Kotlin all green (first full-pipeline attempt
was SIGTERM-killed by the runtime at ~36min
AFTER both artifacts were produced; the test
compile was then run standalone, 84s).
Tests: manual JUnitCore, full suite 655 run
/ 16 failures — the 15 documented pre-
existing-or-harness failures from v197
(LogicTest M22; V129/V160/V176/V179
classpath artefacts; V136Export; V163–V170
superseded-design pins; versionIs183/184/
185 stale pins) plus V137SafetyTest, which
fails ONLY under this run's kitchen-sink
classpath (a Gradle-instrumented stdlib jar
from the transforms cache shadows readText)
and PASSES with a clean stdlib first — with
V198Test and all gate suites (V187, V190–
V196, IntentEngine, V146/V147, V153Sync):
124 tests, OK. New V198Test: 14 tests, all
passing (displacement decision incl.
threshold boundary + both docks + vertical
dominance; gate: stale veto kept, home swipe
passes, over-app unchanged, expanded/call/
summon still win; candidates: dismissal
scopes to FOR_NOW, relevance order, zero-
visit earns no card). DEVICE-UNPROVEN.

## Artifacts

- out/book-launcher-v198.apk (6,734,425 B)
  sha256 32623c18cb92de22a0e7e1d250d5867
  df1478132218ae02fba3e069624dacb97
- out/book-launcher-v198.aab (6,933,317 B)
  sha256 ca94a185de3d408f04a931392631351
  e3e9028620b2659644515748ccfb9f557
- aapt: com.walhsys.foldduo vc 204 /
  0.198.0; signer SHA-256 b0421d87…25abc
  identical to v197. Morning test plan §32.

---

# Boo(k) Launcher handover - v197 (0.197.0 / 203)

Two device-reported fixes from Barney's v196
testing on the morning of 25 Dec: (1) the
overlay capsule's "visible double animation",
which frame analysis proved to be the v193
multi-type footer cards overlapping in their
Box, and (2) settings switch-row subtitles
wrapping flush into the On/Off label.
DEVICE-UNPROVEN. No Play push. Direct
install-over v196.

## Item 1 - overlay capsule double animation:
frame evidence + proven mechanism

Video: workspace/user/media_library/video/00/
007ce955517194cc3ab8f80d8314951d253a6d9675
04366c90d4ef07af8146cf.mp4 (overlay capsule
over the Files app; 60fps extraction, frame
diffs at 30fps over the capsule zone).

Measured timeline: home pill 0-2.9s; Files app
opens ~2.97s; overlay pill over Files ~4.5s;
EXPAND 5.37-5.63s; stack rests expanded;
RETRACT 7.67-7.85s; back to home ~12.4s.

- The transform itself is ONE motion: the
  expanded stack's bottom edge follows a
  single smooth ease-out scale curve over
  ~217ms (derived scale 0.125 @5.363s -> 1.0
  @5.580s). No window-resize jump, no second
  driver, no settle re-layout found in the
  frames or the code (CapsuleOverlayTransform
  Content is a single Animatable; the window
  is at final geometry from the flip beat).
- The second visible element: a DOUBLED card
  outline at the bottom of the stack. At rest
  (t=6.2s, full-res frame) the last card
  (For now - Boo(k) Browser) has a second,
  complete rounded-rect outline of the same
  width and left/right edges extending ~55px
  below it, both bottom corners visible.
  Mid-flight the same ghost outline travels
  with the stack - the doubled moving edge is
  what reads as a double animation. Barney's
  follow-up report matches: the For now cards
  overlap instead of stacking.
- Proven mechanism (code): CapsuleIntentCard
  (IntentUi.kt) emits the v193 card plan -
  FOR_NOW (CapsuleForNowAppCard) and
  CONTINUE_BROWSING (BrowsingForNowCard) -
  as BARE SIBLINGS. Its only call site passes
  it as footerContent into
  CapsuleExpandedBubbles, which places the
  footer in a plain Box. Box siblings share
  one TopStart origin, so with two live card
  types the cards compose ON TOP of each
  other: the front card shows its text, the
  taller card behind peeks out below as a
  ghost outline. One live type = no overlap,
  which is why it only showed with real
  For now + browsing data present.
- Fix (Launcher-side only, IntentUi.kt):
  the plan loop now emits inside a Column
  (fillMaxWidth, spacedBy
  CAPSULE_BUBBLE_GAP_DP = 10dp, the bubble
  stack's own rhythm), so each card type
  stacks in its own place. The footer is
  shared home/overlay code, so both surfaces
  get the fix; the v190 overlay transform,
  the window geometry and the scroll column
  are untouched.

## Item 2 - settings switch-row overlap

Barney's screenshot (Intent Network page,
v195): the "Connect Boo(k) apps automatically"
subtitle wraps to "...each other - no" flush
against the bold "On" label ("noOn"), because
SettingSwitch's text column had NO end
padding - a wrapped line ending at the column
edge butts directly into the state label,
which is vertically centred onto the
subtitle's first line on a 3-line row.
Fix (MainActivity.kt, the shared
SettingSwitch component used by every
settings switch row): the text column is now
Column(Modifier.weight(1f).padding(end =
12.dp)), reserving a clear 12dp zone before
the On/Off label + switch in EVERY row using
the component (Intent Engine, Intent Network,
capsule, dock, Library, App Lock, Gesture
statistics, etc.). The one other raw-Switch
row (DiscoverFeed custom feeds) uses
single-line ellipsised texts and no state
label - the collision pattern cannot occur
there; left unchanged.

## Hard preserves - verified in this diff

- Home capsule path byte-untouched (no diff
  in Island.kt / IslandOverlay.kt /
  CapsuleShell.kt; the transform, pancake
  squash and taskbar window are not in the
  diff at all).
- Solid contract unchanged: no window-param
  or flag change; v165/M15 scroll, v187
  categories, Connected - live untouched.
- Shared-core sources NOT edited (the cause
  was Launcher-side, in IntentUi.kt).
- Package com.walhsys.foldduo; signing cert
  b0421d87...25abc identical to v196
  (apksigner verified on the built APK);
  install-over.

## Build / tests

```
GRADLE_USER_HOME="$PWD/.gradle-home" ./build.sh \
  -I toolchain/local-repo.init.gradle.kts \
  :app:assembleRelease :app:bundlePlayRelease \
  :app:compileReleaseUnitTestKotlin \
  -x lintVitalAnalyzeRelease \
  -x lintVitalReportRelease -x lintVitalRelease \
  --offline
```
BUILD SUCCESSFUL (lint excluded - not in the
offline cache, pre-existing). First attempt
was SIGTERM-killed by the runtime at ~18min;
the resumed run completed.

Tests: manual JUnitCore (Gradle test executor
NPEs in this environment - pre-existing), full
suite: 641 run, 15 failures, ALL pre-existing
or harness-classpath artefacts, none caused
by this diff:
- LogicTest.noUntranslatedTrKeysV60 - the
  documented pre-existing M22 failure.
- V146Test.versionAtLeast146 FAILED before
  the CURRENT_VERSION_CODE bump (202 vs 203)
  and PASSES now - the bump is required by
  the repo convention and is in this build.
- Classpath artefacts of the manual harness
  (tests never reach their assertions):
  V129Test (NoClassDefFound kotlinx.
  coroutines), V160Test (org.json Stub! from
  android.jar), V176Test + V179Test stale
  (NoClassDefFound androidx.lifecycle).
- Stale pins from superseded builds:
  versionIs183/184/185 (one-build pins of
  CURRENT_VERSION_CODE), V163Test (pins the
  v163 NOT_TOUCHABLE window design replaced
  by the v180 exact-rect contract), V164Test
  x2, V166Test, V168Test, V170Test (constants
  superseded by the v178-v180 solid rework),
  V136ExportTest (flags pref keys added by
  v194/v180, unclassified in Backup.kt -
  pre-existing at v196; this diff adds no
  pref keys).
- All capsule/sync/intent gate suites green:
  V190-V196, IntentEngineTest, V146/V147,
  V153SyncTest, V187Test, V192/V194/V195.
Vector suites: the v196 core golden vectors
are a shared-core harness (ecosystem/shared-
core/kotlin/vectors/run-vectors.sh); no core
or engine code changed in this build, so the
vectors are unaffected by construction.

## Artifacts

- out/book-launcher-v197.apk (6,734,425 B)
  sha256 c84121df23a82b24bf9724d976729aa006
  4c3612b0f0189044ed4da08ed3fb66
- out/book-launcher-v197.aab (6,931,107 B)
  sha256 035fae8b986415c6aa5c2dce283386381f
  2f327d7fc28eaf49ec43528f4886bf
- aapt2: com.walhsys.foldduo vc 203 /
  0.197.0; signer SHA-256 b0421d87...25abc
  identical to v196.
- NOT pushed to Play. Direct install-over
  v196. Rollback: reinstall the v196 APK
  (same signing, no data-format change).

## Morning test for Barney

1. Overlay capsule over any app: expand and
   retract - one clean motion, no doubled
   card edge at the bottom of the stack.
2. With a For now pick AND a Continue
   browsing suggestion both live: the two
   cards stack one under the other with a
   normal gap; no overlap, no ghost outline,
   at rest, mid-motion and while scrolling
   the expanded capsule.
3. Settings > Privacy & learning > Intent
   Engine > Intent Network: the "Connect
   Boo(k) apps automatically" subtitle wraps
   with a clear gap before "On" - no "noOn".
   Spot-check any other long-subtitle switch
   row (e.g. Intent Engine page).
