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
