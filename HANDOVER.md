# Boo(k) Launcher handover - v196 (0.196.0 / 202)

Step 5.1: the Launcher adopts the shared core
(checkpoints 5.0 + 5.1 of ecosystem/shared-core/
EXTRACTION-PLAN.md). The Intent ranking core and
the describe-it concept layer now compile from
ecosystem/shared-core/kotlin (BookCore 0.1.0)
instead of living in this repo. Behaviour is
unchanged by construction: golden vectors were
frozen from the v195 code BEFORE the move and
the core copy reproduces them exactly (5.0), and
every app-side test that pinned the old code
passes against the core-backed build (5.1).
Sync is NOT touched by this step — the profile-
sync vectors (184 outputs) are frozen in 5.0 as
the contract for the 5.4 consolidation, and the
sync defaults flip also stays at 5.4 per plan.

## What changed

1. Core created (5.0, ecosystem/shared-core/
kotlin/, NOT part of this repo): intent-core
(IntentCore.kt — verbatim port of the v195
IntentEngine.kt logic, package com.walhsys.
bookcore.intent; IntentCategories.kt — the 12
category names, core-owned) and search-rank
(SearchRank.kt — DescribeConcept, ConceptPack,
EnglishConceptPack with the 31-concept EN table
and stop words verbatim, candidate-based
describeSearchApps returning DescribeMatchCore
over caller-supplied DescribeCandidate).
BookCore: VERSION 0.1.0, INTENT_PROFILE_FORMAT 1.
2. IntentEngine.kt DELETED from this repo.
CoreAliases.kt (new) typealiases the core types
into com.walhsys.foldduo (IntentProfile,
Suggestion, RankedSuggestion, IntentReason,
Slot, Surface, IntentSignals, IntentSettings,
CategoryDef, DescribeConcept, EnglishConceptPack),
so no call site changed. Zero remaining
references to the deleted file.
3. DescribeSearch.kt is now the app adapter:
DescribeMatch stays app-side (carries AppEntry),
the adapter maps entries to core candidates
(one per (package, profile) queue head, so
multi-profile entries keep their identity) and
core results back to DescribeMatch; the deep-
settings catalogue + ranker stay app-side and
rank through the core matcher; DescribeLearning
storage unchanged. Kept sections are byte-
identical to v195 (verified by diff).
4. Apps.kt: Categories.all delegates to the
core's IntentCategories.all (single home for the
names); the categorise() heuristics stay here.
CrashGuard: the crash report gains a
"Core: 0.1.0" line (plan §1.2 diagnostics rule).
5. app/build.gradle.kts sourceSets: the two core
module source dirs are compiled into the app.
A fresh clone of THIS repo alone no longer
builds v196+ — the core tree is required
(R8 note in the plan; core source lives outside
the published launcher repo from this version).

## Preserves (per item)

- Golden vectors (ecosystem/shared-core/kotlin/
  vectors/, harness run-vectors.sh, originals
  read from git @ 1948856): intent-original 276
  + intent-core 276, search-original 55 +
  search-core 55, sync-original 184 —
  ALL VECTOR CHECKS PASSED. The freeze predates
  the move; the core was never edited to fit.
- Intent profile format version stays 1 — an
  existing v195 profile loads in v196 unchanged;
  NO data migration, NO data rollback on revert.
- Sync: zero code diff (wire format, log format,
  signed hash chain, categories, defaults all
  untouched; defaults flip remains 5.4).
- Capsule solid contract + v190 motion, home
  capsule, taskbar window, category persistence
  (v187), Connected · live, back-rule, no-dock-
  while-searching: zero diff in this build
  (V190/V191/V193 suites green, below).
- Package id, signing cert (b0421d87…25abc,
  verified identical to v195), install-over.

## Tests (manual JUnitCore, fresh
classes first; Gradle test executor NPEs in
this environment — pre-existing)

- V196Test 6/6: the compiled app classes ARE the
  core classes (type identity through the
  aliases), BookCore 0.1.0 + profile format 1,
  category single-home, 31-concept core table,
  adapter == core direct call incl. per-entry
  identity for multi-profile packages.
- IntentEngineTest 10/10, V146Test 7/7,
  V147Test 14/14, V153SyncTest 4/4, V192Test
  12/12, V194Test 15/15, V195Test 9/9 — the
  suites that pinned the in-repo engine pass
  unchanged against the core-backed build.
- V190Test 5/5, V191Test 10/10, V193Test 9/9.
- LogicTest 100 run, 1 failure = the pre-
  existing M22 (noUntranslatedTrKeysV60,
  IntentUi.kt key, present since v195; this
  diff adds zero tr() calls). No new failures.
- Full release build SUCCESS (assembleRelease +
  bundlePlayRelease + unit-test compile),
  19m40s offline, lint excluded (not in the
  offline cache — pre-existing).

## Artifacts

- out/book-launcher-v196.apk (6,718,041 B)
  sha256 1d2004c42745dddb2466f3b61b25b80a4971
  923a725d2a3b44c69038928af3df
- out/book-launcher-v196.aab (6,928,806 B)
  sha256 2ac4ab77cb43a49413bef2a75183b45035ad
  45c810d5d16cb185ee9539503d66
- aapt2: com.walhsys.foldduo vc 202 / 0.196.0;
  signer SHA-256 b0421d87…25abc identical v195.
- NOT pushed to Play. Direct install-over v195.
- Rollback: reinstall the v195 APK over v196
  (same signing, profile format unchanged) —
  no data rollback needed. In-repo rollback:
  revert this commit; the core tree is additive
  and untouched by the revert.

## Morning test script (observable)

v196 should be indistinguishable from v195 in
use — that IS the test. (1) Install over v195:
no setup loss, For now suggestions identical in
content and order to before, "Why this?" lines
show the same reasons with magnitudes. (2)
Describe-it: "edit my photos", "screen brighter"
— same results as v195 (deep setting still
offered). (3) Search boosts still reorder by
learned Intent. (4) Intent Engine menu: the five
children from v195, Connected · live in Intent
Network. (5) Library categories unchanged,
drag/sort still persists (v187). (6) Capsule
over an app: expand + retract as in the v190
test — untouched here, must not regress.
Device-unproven until Barney's device says so.

# Boo(k) Launcher handover - v195 (0.195.0 / 201)

Launcher menu step: menu-IA blueprint (Launcher
side) + slim first-run. Sources: audits/
menu-ia-audit-2026-12-25.md Part 4 + Launcher
delta list (L1, L2, L3, L6, L7-version note, L10,
L11); audits/ux-sections/launcher.md §13 (wizard).
Barney's 00:32 go-ahead covers menu + UX findings.

## What changed

1. Canonical Intent Engine menu (blueprint 4.2).
The v156 welded leaf (IntentEngineSettings +
whole SyncSettings + prose "Your data" +
SafetyNetSettings on ONE scroll) is now a menu of
the five canonical children, in exact order:
1 For now & learning · 2 Intent Network ·
3 Intent Profile · 4 Your data · 5 Privacy & wipe.
Implemented as a third navigation level inside
SettingsScreen (intentPage state, saveable;
intentEngineChildren in SettingsTree.kt). Back
steps one level at a time at EVERY level
(child → Intent menu → Privacy submenu → top
list), header back button and system Back agree,
header shows the child title + full path.
Deep links: privacy/sync and "sync" land on the
Intent Network child, privacy/data and "data" on
the Your data child (intentPageForRequest); all
other legacy paths resolve exactly as in v194
(V154/V156/LogicTest pins green).

CONTROL-REHOMING MAP (old place → new place;
rehoming ≠ removal — every control below is
functional in its new home, same prefs/store
flags, zero engine-semantics change):
- IntentEngineSettings (engine switch, Pause/
  Resume, For now in capsule, Describe-it, Show
  suggestion reasons, strength chips, Learned
  patterns + Forget, Not suggested + Allow again,
  Reset Intent Engine) → Intent Engine › For now
  & learning. Strength label renamed per glossary:
  "Suggestion strength" → "Learning strength".
  The stale line "Intent Network and your data
  are below." is deleted (it pointed at the weld).
- Learning-sources entry (InterestsScreen button,
  ex Privacy › Learning & interests leaf) →
  For now & learning, "Learn from outside the
  launcher" section. The old leaf is now a
  labelled JUMP page (button → the child), so the
  deep link/search result still lands somewhere
  real. Learning now has ONE home (L3). The
  wizard's duplicate learning step is gone with
  the slim wizard (below).
- SyncSettings → Intent Engine › Intent Network,
  restructured to blueprint order: intro →
  "Status & devices": status card (NEW pure
  intentNetworkHeadline — Connected · live /
  Connecting… / Couldn't verify / Paused /
  No devices yet — over the plain reason line,
  which is now ALWAYS shown; v194 suppressed it
  when it contained "could not be verified") →
  "Last updated:" (was "Last sync:") → master
  switch FIRST: "Intent Network on this device"
  (was "Sync"; same store.syncEnabled) → second
  switch "Connect Boo(k) apps automatically"
  (was the other "Intent Network on this
  device"; same store.autoEnabled) → "Update
  now" button (was "Sync now"; same action) →
  Boo(k) apps on this device (per-sibling
  outcomes now computed ONCE into SiblingLinkRow
  and read by both the headline and the list —
  same pure siblingLinkStatus inputs/outputs) →
  Your devices (+ revoke, unchanged) → Add a
  device (QR/code/check-words, unchanged) →
  "What the Network shares" (browsing + app
  suggestion switches unchanged; profile switch
  moved out, a one-line pointer left) →
  "Backup & recovery" (was "Export / import";
  same BackupSettings). Paired-device line:
  "last sync" → "last updated".
- Intent Profile block (receive switch, masked
  fields, step-up View/Copy/Hide) → its OWN page,
  Intent Engine › Intent Profile, new composable
  IntentProfileSettings (extracted verbatim;
  own BookSyncStore/state). Switch subtitle now
  begins "On by default." (the store default is
  true — B18 pattern). Explainer added: Vault
  holds it, the launcher only receives an
  encrypted copy, never edits/shares.
- "Your data" prose + SafetyNetSettings
  (Changed from default → Reset all changed →
  Undo snapshots) → Intent Engine › Your data,
  same order; export/import is signposted with a
  labelled jump row to Intent Network › Backup
  & recovery (ONE home for the settings file).
- Privacy & wipe child: NEW jump page — plain
  summary of the staged wipe + "Open Wipe my
  data" (→ the unchanged privacy/wipe leaf) +
  the one-Boo(k)-PIN sentence (L9 wording:
  "the same PIN for Hidden and Locked apps") +
  "Open Locked apps" (→ the unchanged locked
  leaf). Wipe itself was NOT moved or altered.
- NOT rehomed: nothing. No control failed to
  rehome. (Intent Profile EDITING stays in
  Intent Vault by design — the Launcher has
  always been receive-only; unchanged.)

2. Settings home pattern + control-level search
(blueprint 4.3, L6). All 9 top categories and 26
leaves now show icon + ONE plain sentence
(subtitles rewritten; keyword lists remain the
hidden keywords field). Settings search indexes
CONTROLS: new settingsControlIndex (51 entries,
label + keywords → owning leaf) merged into
SettingsSearchResults after leaf results,
rendered "Category › Leaf", tap lands on the
leaf. The audit's unfindables are covered:
Background tint, Taskbar handle, hinge, Undo
(snapshots), RSS, Reset dock + all Intent
controls (Learning strength, Update now,
Check-words, Revoke, Changed from default…).
No-match state offers "Browse all settings".
HONEST LIMIT: results land on the owning LEAF;
scroll-to/highlight of the exact control is not
implemented (the detail pane has no per-control
anchors) — blueprint asks for it, it is a
follow-up, not silently claimed here.
Support footer row (L11): a quiet Support
Boo(k) row under the category list on the
Settings root → About › Support; the About
category sentence now names Support too.
Version leaf (L7): left as-is — it already
shows name + version only, matching the About
pattern's "nothing else technical".

3. Coffee cleanup (L10, blueprint 4.1). Deleted
the two dead I18n strings ("Buy the dev a
coffee", "Thank you — coffee received." — no
call sites), removed "coffee" from the Support
leaf's search keywords and the "coffee" deep
link (resolveSettingsPath("coffee") → null;
"support" still resolves; LogicTest
settingsTreePathsV55 updated to the new
expectation — the ONE deliberate deep-link
break, mandated by the blueprint). CoffeeSupport
renamed SupportBook. Play product IDs
coffee_1/3/5/10 KEPT (legacy Console
identifiers, never displayed; comment added).
Remaining "coffee" in source: those IDs, an
app-category brand keyword ("costa coffee") and
a Discover topic keyword — none user-facing
Support wording.

4. Phantom pointers (L1). Page-delete dialog
and grid panel now say "undo in Settings ›
Intent Engine › Your data" — a place that now
exists. (Wipe.kt/Backup.kt comments updated by
virtue of pointing at real pages; their user
strings already named Wipe my data, which
exists.)

5. Slim first-run (UX §13). Wizard 11 → 4 steps
(WIZARD_TOTAL_STEPS): 0 Welcome (unchanged
copy) · 1 The permissions that matter (home app
block + notification-access card + overlay
card, reusing the v57 cards/copy verbatim) ·
2 Meet the Live Capsule (new intro copy + the
auto-extend and over-other-apps toggles from
old step 7's NOTIFICATIONS card) · 3 You're set
up (SummaryCards for Home app + Pop-ups, both
Change-jumping to step 1; Tutorial offered).
Removed steps' controls ALL live in Settings
already (language, dock, layout/Discover/clock,
appearance, gestures/haptics, search provider,
extras, learning) — verified leaf by leaf
against the tree; extras permissions ask at
first use as before. Skip shows on steps 1–2.
Persisted setupWizardStep is coerced to 0..3,
and the setup-complete flag is untouched, so
EXISTING INSTALLS NEVER RE-TRIGGER the wizard.
Dead machinery removed: runtime-permission
launchers + pendingRuntimePermission,
PermissionStep, the a11y/usage/location/
calendar/mic probes (notificationAccessGranted
kept — steps 1/3 use it).

6. I18n: +76 keys, all with HU (new chrome,
all new subtitles, wizard copy, headline
"No devices yet", "last updated"); other
languages fall back to English, the standing
pattern. LogicTest noUntranslatedTrKeysV60
still fails on ONE pre-existing key
("Everything stays on this phone. No account,
no analytics upload." — audit M22; v194 had 2
keys listed, this diff adds ZERO new ones and
one old key disappeared with the weld text).

## Preserves (per item)
- Capsule v190 transform + solid contract,
  pancake: Island.kt / IslandOverlay.kt /
  CapsuleShell.kt ZERO diff vs 0572610.
- v191–v194 work: IntentEngine.kt /
  IntentStore.kt / DiscoverFeed.kt ZERO diff;
  SyncAutoCore.kt purely ADDITIVE (+20 lines,
  the headline fn; intentSyncStatusLabel and
  siblingLinkStatus byte-identical). Intent
  ranking/learning semantics untouched — this
  build moves UI only. SyncSettings still
  drives the same BookSyncStore flags.
- v187 categories, Connected · live (the
  per-app labels + headline derive from the
  same v160 outcomes), no-dock-while-searching,
  taskbar window: Taskbar.kt ZERO diff; no
  dock/search code touched.
- Package/cert: com.walhsys.foldduo, cert
  b0421d87…25abc identical to v194 — direct
  install-over, data kept.
- Deep links/bookmarks: every pre-v195 path
  resolves as before EXCEPT "coffee" (blueprint-
  mandated removal, above). Saved Settings state
  (section/sub) still resolves — leaf ids are
  unchanged; the intent leaf opens at its menu.
- KNOWN MINOR: the detail pane's scroll state
  is keyed per leaf, not per Intent child, so
  switching children mid-scroll keeps the
  offset. Not fixed here; noted, not hidden.

## Tests (manual JUnitCore, fresh
kotlin-classes first, Gradle test classpath)
V195Test 9/9 (children order, legacy→child
mapping, deep-link set incl. coffee removal,
control-index integrity + audit unfindables,
headline vocabulary — all five words,
WIZARD_TOTAL_STEPS == 4, subtitle presence).
Regression: V194Test 15/15, V193Test 9/9,
V192Test 12/12, V191Test 10/10, V190Test 5/5,
V189Test 3/3, V188Test 6/6, V156Test 12/12,
V154Test 4/4, V153SyncTest 4/4,
IntentEngineTest 10/10. LogicTest 100 run,
1 failure = noUntranslatedTrKeysV60
PRE-EXISTING (see §6). Build: assembleRelease
+ bundlePlayRelease + test compile, offline,
lint excluded (not in offline cache), 18m10s.
DEVICE-UNPROVEN.

## Artifacts
- out/book-launcher-v195.apk (6,718,041 B)
  sha256 2aec408be3dae3bfa441c049003b95f8b971e414fb9a889b38493844d550eb2f
- out/book-launcher-v195.aab (6,923,053 B)
  sha256 835e906809686949e2975b0691fee1171f9e17957c1375f1941c35e0235d2d4f
vc201/0.195.0 aapt2, cert b0421d87...25abc
(identical to v194 — direct install-over).
No Play push.

## Morning test script (observable)
1. Settings › Privacy & learning › Intent
   Engine: a five-row menu in this order —
   For now & learning, Intent Network, Intent
   Profile, Your data, Privacy & wipe. Back from
   any child returns to THIS menu (not out of
   Settings); Back again returns to Privacy.
2. For now & learning: pause/strength/learned
   patterns all work as before; strength is
   labelled "Learning strength"; the
   outside-launcher learning button is at the
   bottom. Privacy › Learning & interests now
   shows one button into this same page.
3. Intent Network: headline reads one of
   Connected · live / Connecting… / Couldn't
   verify / Paused / No devices yet with the
   reason line under it; first switch is
   "Intent Network on this device"; button says
   "Update now" and works; Browser/Vault rows
   show their live status as before.
4. Intent Profile: switch on (default), masked
   fields if a profile has arrived; View asks
   you to confirm it is you, then reveals.
5. Your data: Changed from default list +
   snapshots as before. Delete a home page:
   the dialog now points at "Settings › Intent
   Engine › Your data".
6. Settings search: "undo", "rss", "reset
   dock", "taskbar", "background tint" each
   return a control result naming its page;
   a nonsense query offers "Browse all
   settings". "coffee" finds nothing.
7. Settings root: Support Boo(k) row sits
   under the category list and opens Support.
8. Wizard (fresh install or Settings › About
   › Setup wizard): exactly 4 steps — Welcome,
   permissions, capsule, done; "Step N of 4".
   Your existing install must NOT have shown
   it uninvited after updating.

# Boo(k) Launcher handover - v194 (0.194.0 / 200)

Step 2e (feature build, after 2d): Intent
upgrades, Launcher side. Sources: queue
Step 2e; full-intent-engine audit W-S4 (rigid
time model), W-S6 (no negative-context
learning), E-E1 (full re-encode per launch),
U4 (shift-aware time), U7 (morning briefing).
Preserves: Island.kt / IslandOverlay.kt /
MainActivity.kt / Taskbar.kt / SyncCore.kt /
DiscoverFeed.kt / ProfileSecurity.kt ZERO
diff — v190 overlay transform + solid
contract, pancake squash, v191 fixes, v192
Discovery ordering + Why-this scores (pinned
below), v193 card plan/gating (one registry
change: MORNING_BRIEFING has a producer now),
v187 categories, Connected · live,
no-dock-while-searching, home capsule path,
taskbar window, package/cert all structural.
Changed: IntentEngine.kt, IntentStore.kt,
IntentUi.kt, Glance.kt (+11-line read-only
weather accessor), I18n.kt (+2 keys EN+HU),
docs/INTENT_ENGINE.md (time-model contract).

What changed:
1. Shift-aware time model. The profile now
   keeps an aggregate per-hour launch
   distribution (counts "h|<hour>" — NO
   package in the key; recorded per launch,
   seeded from the real system launch-hours).
   learnedDayStartHour: first hour after the
   longest quiet stretch (quiet <= half the
   average hourly count, stretch >= 3h).
   dayStartShift blends: 0 below 40 counted
   launches (fixed buckets, exactly as
   before), linear to full at 160, nothing
   learned from a rhythm-less (24h-active)
   distribution. contextNow assigns buckets
   via forHourShifted(hour, shift); bucket
   KEYS never move, historical weights keep
   their recorded bucket. ACTIVATION, plainly:
   ranking changes only for a user with 40+
   counted launches AND a learnable rhythm,
   and only in bucket assignment / the TIME
   term. Contract for Step 5 documented in
   docs/INTENT_ENGINE.md + code: the Browser's
   divergent fixed boundaries (12-17/18-23)
   must adopt this function + constants at
   unification.
2. Morning briefing (MORNING_BRIEFING
   producer). Probe-gated: inside the morning
   window (first 3h from the day-start,
   learned or 05:00), not shown/dismissed on
   the current USER-day (briefingDayKey =
   date of now minus day-start — a shift
   worker's day is their shift day), and real
   content only: the day's likely apps (probe
   top-3 relevant) + the weather glance state
   when the glance has one (read-only from
   its persisted cache; no fetch, no new
   permission). NO calendar, NO new data
   source. Plan relevance 0.85 (floor 0.5);
   composing the card marks the day shown
   (max once/day); the x-mark marks it
   dismissed for the day.
3. Ignore-teaches-something. The For now
   card's x-mark, its "Not now", and the
   feedback dialog's "Not now" now also call
   IntentStore.recordIgnore -> a SOFT
   per-context negative (contextNegativeApps,
   "<bucket>|<pkg>", tag i, pruned/forgotten
   with the context maps). Weight >= 1.0 (one
   dismissal = 1.6, ~12 days at the 18d
   context half-life) = not suggested in that
   bucket; below, demoted ln(w+1)x16xcw.
   Never dontSuggest; other buckets
   untouched; explicit feedback unchanged.
   With no ignores recorded the new term is
   exactly 0.0 — v192 scores byte-identical
   (V194Test pins: hour counts change no
   score; other-bucket ignores change no
   score; shift 0 == forHour for 24 hours).
4. Batched profile writes. recordLaunch no
   longer encodes the whole profile per
   launch: dirty-marking + flush at most
   once per 30s on the writer thread + one
   scheduled flush. Feedback / recordIgnore /
   reset / seed still write immediately.
   HONEST LIMIT: a hard process kill inside
   a window can lose <= 30s of launch
   signals; everything older is on disk.
5. Pill consistency (v193 handover flag):
   CapsuleIntentState.shown now routes the
   browsing side through capsulePillShown —
   the SAME floor as the expanded stack. A
   zero-visit browsing pick no longer raises
   the intent-only minimised pill.

Tests: manual JUnitCore (fresh
kotlin-classes first, Gradle test classpath):
V194Test 15/15, V193Test 9/9 (updated for
the registry change), V192Test 12/12,
V191Test 10/10, V190Test 5/5, V189Test 3/3,
V188Test 6/6, IntentEngineTest 10/10,
V153SyncTest 4/4; LogicTest 100 run, 1
failure = noUntranslatedTrKeysV60, the
PRE-EXISTING audit-M22 failure (same 2 old
keys; both v194 keys carry HU). Build:
assembleRelease + bundlePlayRelease + test
compile, offline, lint excluded (not in
offline cache), 18m48s. DEVICE-UNPROVEN.

Artifacts:
- out/book-launcher-v194.apk (6,701,657 B)
  sha256 4b859898b566fb328ec7603b0d8c4d1bd8aa0ade9c822e2c861e985eb931a5c6
- out/book-launcher-v194.aab (6,908,835 B)
  sha256 a83274e8502dfd53c62d3caea8fdacaf29020e89adf8c946459d4ac9a3fec554
vc200/0.194.0 aapt2, cert b0421d87...25abc
(identical to v193 — direct install-over).
No Play push.

Morning test script (observable):
1. Morning briefing: on the first capsule
   expansion inside your morning window,
   a "Morning briefing" card appears (your
   likely apps, weather line if the glance
   has one). It does NOT reappear on later
   expansions the same day; x-mark dismisses
   it for the day. Note: it needs relevant
   picks to exist (same evidence bar as
   For now) and your learned day-start —
   on a fresh profile the window is
   05:00-08:00.
2. Dismissal lesson: dismiss a For now pick
   with x-mark in one time of day; it should
   stop being suggested in that time of day
   for days, while still being suggestible
   at other times. "Don't suggest" still
   removes it everywhere, as before.
3. Shift-aware time (slow-burn): only
   observable once 40+ launches are counted
   and your rhythm is learnable — Why this?
   time reasons then follow YOUR day-start.
   Nothing should change before that.
4. Pill: a Continue browsing suggestion for
   a site with no real visits must not raise
   the minimised capsule pill on its own
   any more.
5. Preserves: capsule solid + v190 motion,
   pancake, category drag, Discover order
   and Why this? numbers as v192/v193,
   Connected · live.

# Boo(k) Launcher handover - v193 (0.193.0 / 199)

Step 2d (feature build, after 2c): capsule
multiple Intent card types + relevance gating.
Sources: queue Step 2d, Barney's 24 Dec spec
(max one card per type, scrollable stack,
irrelevant types omitted entirely — Clubcard
only in Tesco), intent-engine audit capsule
sections (U6/U7 producers stay future bricks).
Capsule solid contract + v190 overlay
transform (IslandOverlay.kt / Island.kt zero
diff), pancake squash, v191 fixes (SyncCore.kt
zero diff), v192 Discovery/Why-this
(IntentEngine.kt / IntentStore.kt /
DiscoverFeed.kt zero diff), v187 categories,
Connected · live, no-dock-while-searching,
home capsule path (MainActivity.kt zero diff)
and taskbar window (Taskbar.kt zero diff) all
untouched. Only IntentUi.kt changed in main
sources (+ version/changelog files).

What changed:
- Card-type registry (IntentUi.kt):
  CapsuleCardType { FOR_NOW, CONTINUE_BROWSING,
  WALLET_MOMENT, MORNING_BRIEFING } with
  capsuleCardTypeHasProducer / Threshold /
  capsuleBrowsingRelevance / capsuleCardPlan
  (all pure, V193Test-pinned). A type renders
  only with a real producer TODAY: FOR_NOW
  (Intent-ranked app pick) and
  CONTINUE_BROWSING (top Boo(k) Browser
  suggestion) are real; WALLET_MOMENT is
  registered for the Intent Wallet brick's
  moment surfacing and MORNING_BRIEFING for
  Step 2e's briefing producer — both have NO
  producer, NEVER render, and no content is
  invented for them.
- Relevance gating: capsuleCardPlan keeps a
  candidate only at/above its type floor
  (FOR_NOW 0.25 = the ranking confidence,
  mirroring capsuleIntentRelevant's floor, so
  no previously-shown app card can vanish;
  CONTINUE_BROWSING 0.1 against a relevance
  derived from the Browser's REAL visit
  counts, visits/10 saturating at 1.0).
  Consequence, deliberate per spec: a synced
  browsing record with zero visits no longer
  earns a card (pre-v193 any record rendered).
  Weak/absent type = omitted entirely, no
  placeholder.
- Max one per type (strongest candidate wins)
  and ordering by relevance, strongest first,
  registry order breaks ties. Consequence:
  when browsing relevance beats the app
  pick's confidence, Continue browsing now
  renders ABOVE the For now app card (order
  was fixed app-first before v193).
- CapsuleIntentCard is now the plan dispatch;
  the app card body was extracted unchanged
  into CapsuleForNowAppCard (v145–v192 body,
  incl. v192 deeper Why this?) and
  BrowsingForNowCard is untouched. The
  dismissed-pick footer suppression is kept
  exactly. The plan only decides WHICH cards
  compose inside the existing scrollable
  column (M15) — no layout, window sizing or
  morph code touched, so the v190 transform
  and the v189 no-measured-loop rule hold by
  construction. Minimised pill logic (v148,
  CapsuleIntentState.shown) untouched: note a
  zero-visit browsing pick can still raise
  the intent-only pill while the expanded
  stack now omits its card as too weak —
  pill behaviour is settled v148 scope, the
  gate governs the expanded stack.
- Privacy contract unchanged: on-device only,
  no new permissions/endpoints/telemetry; the
  browsing relevance uses counts the Browser
  already publishes in its suggestion records.

Tests: manual JUnitCore (Gradle test
classpath, fresh kotlin-classes dirs
prepended): V193Test 9/9, V192Test 12/12,
V191Test 10/10, V190Test 5/5, V189Test 3/3,
V188Test 6/6, IntentEngineTest 10/10,
V153SyncTest 4/4; combined with LogicTest:
159 run, 1 failure = noUntranslatedTrKeysV60,
the PRE-EXISTING audit-M22 failure (same 2
old keys; this diff adds zero tr() calls).
Build: assembleRelease + bundlePlayRelease +
test compile, offline, lint excluded (not in
offline cache). DEVICE-UNPROVEN.

Build note: the first assemble in this run
packaged the stale bundleReleaseClasses jar
(byte-identical to v192 — caught by aapt2
badging showing vc198) and was rebuilt;
final artifacts below are verified vc199.

Artifacts:
- out/book-launcher-v193.apk (6,685,273 B)
  sha256 9a5f671811d3ef2dc6ec3b157439a8a52337077d172547b2c6b292f00e3f8b23
- out/book-launcher-v193.aab (6,895,891 B)
  sha256 00fe6272cd9bebe2ec93f15f6988c9cc3a1fee8e7744fe1eceff598f27756a4f
vc199/0.193.0 aapt2, cert b0421d87...25abc
(identical to v192 — direct install-over).

Morning test script (observable):
1. Two card types, one stack: with a For now
   app suggestion AND a Continue browsing
   suggestion both live, expand the capsule
   (home and over another app): both cards
   appear in the one scrollable stack, each
   once, each with its Why this?, and the
   stack scrolls as before (M15).
2. Order by relevance: the card with the
   stronger current signal sits on top. A
   heavily-visited browsing site (10+ visits)
   should outrank a lukewarm app pick; a
   strong app pick should outrank a
   barely-visited site.
3. Gating: a browsing suggestion for a site
   with no real visits behind it must NOT
   appear at all — no empty card, no
   placeholder. Likewise with no relevant
   app pick, no For now card (as before).
4. No ghost types: there must be NO Wallet
   or morning-briefing card anywhere — those
   types are registered in code only and show
   nothing until their apps/producers exist.
5. Regressions: capsule still solid black,
   expand/retract motion unchanged (v190),
   pancake swipe unchanged, category drag
   still lands and stays, Discover order and
   Why this? numbers unchanged from v192.

---

# Boo(k) Launcher handover - v192 (0.192.0 / 198)

Step 2c (feature build, after the 2b fix
batch): Discovery-by-Intent + deeper Why this?.
Sources: queue Step 2c, full-intent-engine
audit W-S1/W-S2, full-launcher audit Discover
section. Capsule solid contract + v190 overlay
transform (IslandOverlay.kt / Island.kt zero
diff), pancake, v165/M15 scroll, v187
categories, v191 High batch (SyncCore.kt /
ProfileSecurity.kt zero diff), Connected ·
live, no-dock-while-searching, home capsule
path and taskbar window (Taskbar.kt zero diff)
all untouched.

What changed:
- Discover-by-Intent: IntentEngineCore
  .topicWeights() aggregates the learned
  profile into per-topic weights (decayed
  global app weight -> topicsForApp topics,
  normalised, strongest = 1.0, apps < 0.5
  decayed weight contribute nothing).
  IntentStore caches them on every rankApps
  pass (same snapshot as the ranking) and
  exposes intentTopicWeights() — empty when
  the engine is off/paused/unconsented.
  NativeNewsFeed + EntertainmentFeed (incl.
  Combined) read the cache (remember keys:
  SuggestionRefresh.tick + refreshKey) and
  pass it to rankNews, which adds +5.0 per
  matched topic — under explicit interests
  and article affinity. Empty map = EXACTLY
  the pre-v192 ordering (degradation contract,
  test-pinned). Settled Discover design
  preserved: left page, News + Entertainment
  default, no Social Discovery, H10 gate
  untouched. Entertainment SOURCE selection
  (entertainmentTopics) deliberately NOT
  changed — ranking only, this build.
- Why this? magnitudes (W-S2): the profile
  now keeps REAL launch counts beside the
  weights (IntentProfile.counts, keys g/s/t/d/x
  mirroring the weight maps). Recorded per
  launch, seeded from the real system counts,
  serialised as tag-C lines (pre-v192 profiles
  decode with empty counts -> plain lines),
  pruned/forgotten with their weights.
  IntentRanking carries facts (count/total/
  lastLaunch) for the primary reason + the
  next-strongest signal (>= 3 pts, >= 45% of
  the winner, demotion-resolved, never for
  NEW). reasonText renders e.g. "Often used
  in the morning · 12 of 23 launches at this
  time · Also: often used on weekends · 9 of
  23 launches on weekends". Facts are stated
  only when counts support them (share: total
  >= 4 and count >= 2; FREQUENT >= 3;
  TRANSITION >= 2); counts are learned totals
  since profile/seed — never "of your last N",
  never estimated from weights.
- Weekday/weekend reason (W-S1): IntentReason
  .DAY is a first-class parts entry with the
  SAME value the day term always added
  (ln(day+1)*5*cw) — scores byte-identical,
  pinned by a recomputation test — plus the
  usual < 0.35 demotion guard. Because 5x can
  almost never out-score FREQUENT's 17x, a
  DISTINCTIVE day pattern (weight >= 1.0,
  >= 3x the other day-type, >= 60% of counted
  launches; a 100% pattern categorically)
  takes the secondary slot.
- New UI strings EN + HU ({n}/{t} token
  templates, replaced after tr()).
- Privacy contract unchanged: on-device only,
  no new permissions/endpoints/telemetry;
  counts live inside the same profile string,
  still excluded from export/backup.

Tests: manual JUnitCore (Gradle test
classpath, fresh kotlin-classes dirs
prepended — the bundleReleaseClasses jar on
that classpath is stale): V192Test 12/12,
IntentEngineTest 10/10, V191Test 10/10,
V188Test 6/6, V189Test 3/3, V190Test 5/5;
LogicTest 100 run, 1 failure =
noUntranslatedTrKeysV60, the PRE-EXISTING
audit-M22 failure (2 old keys; zero new keys
from this diff). Build: assembleRelease +
bundlePlayRelease + test compile, offline,
lint excluded (not in offline cache).
DEVICE-UNPROVEN.

Artifacts:
- out/book-launcher-v192.apk (6,668,889 B)
  sha256 fc52012086d8bf79e1eeed19d9b9749b385af7863ada95f4bdc47b6bee5a71f1
- out/book-launcher-v192.aab (6,892,453 B)
  sha256 5813c1f8a2f9d5b4c44a3fdd1cc9ed9bc4b45c3c92d3e78ec9be75c4aa5efd34
vc198/0.192.0 aapt2, cert b0421d87...25abc
(identical to v191 — direct install-over).

Morning test script (observable):
1. Why this? with numbers: open the capsule /
   For now, long-press a suggested app (or tap
   Why this?). The reason should now carry
   real numbers, e.g. "Often used in the
   morning · 12 of 23 launches at this time",
   and often a second signal ("Also: ...").
   Numbers must match how you actually use
   the app — if a number looks invented, it
   is a bug; counts are your real launches
   since the engine started learning (or the
   one-time seed from system counts).
2. Weekend pattern: an app you mostly open
   on Sat/Sun should, at the weekend, name
   the weekend in its reason ("Often used on
   weekends" or "Also: often used on
   weekends · N of M launches on weekends").
   A weekday-only app must never claim a
   weekend pattern, and vice versa.
3. Thin-data honesty: a rarely used app's
   reason stays a plain line with NO numbers
   (facts need >= 4 total launches). "Still
   learning your habits" still appears for
   new apps, with no second signal.
4. Discover by Intent: swipe to Discover.
   Stories matching your heavy apps' topics
   (e.g. football if you live in a football
   app, money if banking) should sit higher
   than before; your explicit interests and
   the sources you open still outrank the
   Intent boost. News, Entertainment and
   Combined modes all count.
5. Discover unchanged shape: left page,
   News + Entertainment only (no social),
   nothing loads until you land on Discover,
   pull-to-refresh still works.
6. Spot-check preserves: capsule solid +
   v190 motion, expanded scroll, category
   drag, pancake, search "mes" order,
   hidden-apps PIN unlock.

Previous handover (v191) follows.

# Boo(k) Launcher handover - v191 (0.191.0 / 197)

Step 2b: the full-launcher audit's HIGH batch
(H2–H13; H1 was closed by the v187 commit).
Fixes only, no features. Every mechanism was
verified in code before fixing; all twelve
findings checked out as specified. Capsule
solid contract + v190 overlay transform,
pancake squash, v165/M15 scroll, v187
categories, Connected · live, no-dock-while-
searching, home capsule path and the taskbar
window are untouched (zero diff in Island.kt /
IslandOverlay.kt / Taskbar.kt).

What changed, per finding (detail in
CHANGELOG.md 0.191.0):
- H13 sync chain: one locked append transaction
  (appendSyncUpdates + commitChainState with
  commit()); publish/revoke/wipe all route
  through it. No more unlocked seq/head
  read-modify-write.
- H12 sync filter default-deny: per-category
  field allowlists; structural checks for
  extensions (id->name) and intent concepts
  (hash->integer count); unknown categories
  forward as shells with NO fields.
- H11 hidden-apps PIN: PBKDF2-HMAC-SHA256 600k,
  stored as pbkdf2$600000$…; a legacy SHA-256
  verifier still unlocks and migrates itself
  on that successful unlock. NOTE: PBKDF2 at
  600k makes the unlock tap take a few hundred
  ms longer than the old instant hash — that
  is the audit's prescribed cost of the KDF.
- H2 edit tap-outside bands = real edit
  reserves (86 top; 92/186 bottom).
- H3 widget/clock exact moves keep page -2.
- H4 layout activation moved into
  LaunchedEffect and waits out any drag, so a
  fold mid-drag can't flip the store under a
  drop's save.
- H5 search ranking deterministic: exact
  score, bounded usage tie-break among
  identical scores only, then label/package.
- H6 searchBoosts key hashes sorted package
  names (was apps.size).
- H7 uninstall override cleanup routes
  through the shared Prefs instance.
- H8 Intent encode: suppression/feedback
  first; whole-line truncation only.
- H9 weather retries bounded to 3, then the
  glance waits for a tap.
- H10 Discover fetches/loads only when it is
  the settled page (DiscoverVisibility);
  pull-to-refresh exempt.

Tests: V191Test (10) added; LogicTest's v62
usage-order assert updated to the H5 contract.
Manual JUnitCore (fresh classes first):
V191Test 10/10, IntentEngineTest 10/10,
V153SyncTest 4/4, V188Test 6/6, V189Test 3/3,
V190Test 5/5; LogicTest 100 run, 1 failure =
noUntranslatedTrKeysV60, the PRE-EXISTING
audit-M22 failure (this diff adds zero tr()
calls). Build: assembleRelease +
bundlePlayRelease + test compile, offline,
lint excluded (not in offline cache).
DEVICE-UNPROVEN.

Artifacts:
- out/book-launcher-v191.apk (6,668,889 B)
  sha256 7cf5789fbe127db740ae9334d6f3144d52efc7da4f0b8dc196e07299a0cbc4e9
- out/book-launcher-v191.aab (6,883,926 B)
  sha256 f85fd9fd2b3490de70918392c82586e53735c389717b2d796826cfb5756680eb
vc197/0.191.0 aapt2, cert b0421d87...25abc
(identical to v190 — direct install-over).

Morning test script (per fix, observable):
1. Hidden apps: unlock with your existing PIN
   — must still work (and is silently migrated
   to PBKDF2). Wrong PIN x5 still locks out.
2. Search "mes": order is the same on every
   keystroke and does not change with use —
   score order now (short exact prefixes win).
3. Page edit (bottom dock): tap Add page /
   Remove / Grid / Dock / Taskbar — edit mode
   must STAY open (previously these taps also
   closed it and pruned empty pages).
4. Widgets page (left, widgets mode): drag a
   widget to a new cell — it must stay on that
   page, not jump to the first home page.
5. Fold/rotate DURING an icon/widget drag:
   the drop must land in the layout you
   started the drag in.
6. Discover: cold-start the launcher and sit
   on Home — no Discover loading should
   happen until you swipe to it; once there,
   the feed/WebView loads normally;
   pull-to-refresh still forces a reload.
7. Weather: with no network, the glance
   gives up after a few tries and shows the
   tap-to-retry state instead of spinning
   forever.
8. Sync spot-check (Connected · live): open
   sync in the Browser/Vault — suggestions
   still arrive (the chain transaction and
   the default-deny filter must not break
   the live path). Uninstall any app that has
   a custom Library category: its override
   must NOT come back afterwards.
9. Spot-check preserves: capsule solid +
   v190 motion, expanded scroll, category
   drag, pancake.

Previous handover (v190) follows.

# Boo(k) Launcher handover - v190 (0.190.0 / 196)

Structural overlay motion rebuild, authorised
by the v190 investigation (workspace/ecosystem/
audits/v190-investigation-2026-12-25.md) and
Barney's overnight go-ahead. OVERLAY ONLY:
home capsule + taskbar byte-untouched (git
diff names MainActivity.kt only for the
homeSurface branch + report guard; the home
morph block is verbatim).

The morph (swapDelay + 1ms scale + SizeTransform)
is frame-proven to render hold->cut everywhere.
The overlay expand/retract now runs on the
pancake's technique: CapsuleOverlayTransform-
Content (IslandOverlay.kt) — natural-size
content, ONE Animatable (260ms FastOutSlowIn)
driving a graphicsLayer scale anchored at the
dock-edge top corner; window follows the
machine's applied geometry only (grow in the
flip beat, one shrink at the accepted settle,
never mid-flight). The two overlay-only
defects are impossible by construction: the
pill composes at the exact bounds/corner the
scaled stack lands in (no ~320ms gap), at its
resting position in both window sizes (no
~40px settle slide). v189's fixed-height win
preserved: sizes feed ONLY the layer lambda,
never layout/window (no measured-height loop
can recur). Squash (minimised<->pancake)
untouched — gold baseline.

SWIPE: gestures deliberately untouched (no
proven mechanism; see CHANGELOG.md 0.190.0).
Morning discriminating test stands: fresh
summon -> immediate swipe vs swipe after an
expand/retract cycle. Code-path note: the
rebuild removes the post-retract unsettled
state (the investigation's only suspect in
the regression window), so post-retract
swipes may work now; fresh-summon swipes
cannot be affected by this build either way.

DEVICE-UNPROVEN. Morning test script:
1. Over an app, tap the pill: stack grows
   continuously out of the pill (no dead
   beat, no cut), complete content throughout.
2. Tap outside: stack shrinks continuously
   back into the pill; pill present the whole
   time, lands exactly at rest (no gap, no
   sideways settle slide).
3. Swipe fresh: summon (tap pancake), then
   IMMEDIATELY swipe the pill to pancake.
4. Swipe post-retract: expand, retract, THEN
   swipe. Report 3 vs 4 separately.
5. Spot-check preserves: solid black card,
   expanded scroll, Library category drag,
   Connected · live.

Previous handover (v189) follows.

# Boo(k) Launcher handover - v189 (0.189.0 / 195)

Barney video (v188 over Amazon): expanded
overlay card revealed in STAGES (header ->
title -> reason -> Why this?) over ~11s.
Frame-proven cause: the v184-v188 measured-
height window loop (window sized from content
measured under the current window; each ~1s
refresh ratcheted it ~+10dp). Fix is overlay
host ONLY: the loop is deleted, the expanded
window always takes the home max cap, content
renders at natural height from the morph's
first frame, and the window never resizes
during an expanded episode. Home capsule +
taskbar untouched. Retract-cut and minimal
edge-swipe items: investigated, NOT proven
from the videos/code - reported separately,
no speculative changes (see CHANGELOG.md
0.189.0). Previous handover (v188) follows.

# Boo(k) Launcher handover - v188 (0.188.0 / 194)

Barney videos 22:51: capsule opening choppy,
retraction duplicated. Build = capsule motion
audit section 7 plan executed exactly (M3 completed)
+ full audit M15. Overlay host/driver ONLY;
home capsule + taskbar untouched.

1. Growth gate DELETED (IslandOverlay.kt):
   pendingVisual* fields, layout-listener flip
   and the 180ms postDelayed fallback (token
   was a local counter, not the machine epoch)
   are gone. visualPhase/visualExpanded flip in
   the same setPhase beat as the window syncs -
   visual state = machine state, one resize per
   transition, in the flip beat. Dead helpers
   capsuleVisualFlipImmediate /
   capsuleGrowthFlipReady /
   capsuleGrowthGateApplies deleted with it.
2. measuredExpandedCardDp KEPT for the
   session (the per-settle reset is deleted,
   incl. the L8 brace leak): opens land at the
   card's real height, no settle shrink.
   Candidates recorded during a morph are
   consumed at the next transition's flip beat;
   at settle only while already settled
   expanded (content height changed with no
   transition). First-ever open may
   settle-learn once (audit's exception).
3. onSizeChanged immediate-apply branch
   DELETED (mid-morph resize race: guards
   lagged a frame, machine not "transitioning"
   during growth). Callback records a candidate
   only. morphRunningNow/squashRunningNow
   fields went with it.
4. Settle is single-owner per segment
   (MotionEngine.capsuleSettleAccepted):
   Minimised=Morph, Expanded=Squash,
   Pancake=Squash, Hidden=none. A non-owner
   report is a full host no-op (no window sync,
   no height apply, no queued raise). The
   accepted settle syncs window params
   SYNCHRONOUSLY in the morph-end beat (was
   scope.launch { refresh() } a frame later) -
   retract is one act.
5. M15: expanded capsule column scroll
   restored overflow-only (enabled =
   expandedScroll.maxValue > 0, the v145
   rule): overflow content reachable; when
   everything fits the vertical card swipe
   keeps sole ownership (v165 theft cannot
   recur). Island.kt, one modifier.

PRESERVED (regression gate, checked in code):
v180 solid contract - capsuleVisualWindowFlags
has NO FLAG_NOT_TOUCHABLE (count identical
pre/post diff), alpha pinned 1f, exact-rect
touchable windows, no version label in the
capsule path; v165 scroll-intention (Island.kt
swipe/tap-outside logic untouched); v187
category persistence (LibraryEdit/MainActivity
untouched); pancake rules + dwell machine
untouched; Connected · live untouched;
no-dock-while-searching untouched; home
CapsuleRoot/SideIsland/MainActivity capsule
code paths untouched (zero diff).

Tests: build successful offline 19m19s (lint
excluded, offline cache), unit-test compile
ok. Manual JUnitCore (fresh classes first -
the bundleReleaseClassesToRuntimeJar jar is
stale in this tree, pre-existing): targeted
capsule sets 24/24 + 39/39 OK incl. V188Test
5/5 (settle ownership matrix, retract settles
once on Morph only, pancake on Squash only,
growth applies in flip beat, same-state goTo
no-op). Full suite 573 run, 12 failures ALL
pre-existing on v187 (verified vs diff):
V177/V178/V179 exact-version asserts (fail at
any code != their own), V163Test asserts the
pre-v180 NOT_TOUCHABLE design (superseded by
the v180 contract; V181-V187 assert the
opposite and pass), V164Test x2 stale
constants (dots 0..6, threshold 24), V166/
V168/V170 pre-v175 theme alphas (0.88),
LogicTest untranslated tr keys (audit M22),
V136ExportTest unclassified pref key
capsuleBuiltVersionCode (v176), V160Test
org.json not-mocked classpath failure.
out/book-launcher-v188.apk 6,652,505 B sha256
d63af1a03928f23e99605cfb8799d982dd46a3f10f8c81e38c82b640ed37a09e
out/book-launcher-v188.aab 6,871,996 B sha256
aaeb31bd60e16a030214f164c918b4c3d297989f9f9062129bab9ac05173e14d
vc194/0.188.0 aapt2, cert b0421d87...25abc
identical v187 (apksigner) - install-over.
No Play push.
Device-unproven: install v188, open capsule
over another app - one smooth opening at real
height, single retract with no duplicate
settle, expanded cards scroll fully when they
overflow, solid no bleed.

---
# Boo(k) Launcher handover - v185 (0.185.0 / 191)

Barney: v184 not fixed, copy exact home
capsule animations to overlay. Audit: animation
composables already shared (CapsuleRoot/
SideIsland/PancakeTransition); host differed -
home root fixed full-surface width every state,
overlay root filled exact window (36/92/359dp)
so window resizes changed layout constraints
mid-morph/squash and at settle shrink.
Fix: overlay CapsuleRoot requiredWidth fixed
expanded-container width, wrapper Box dock-edge
aligns it inside exact solid window
(capsuleFixedRootOffsetDp); inward part clipped
mini/pancake, resizes only change clipping,
never layout - home-identical geometry.
v181 fixed width without wrapper sat top-left,
capsule outside exact window (gone); alignment
is missing half. Solid touchable overlay,
category drag, scroll, pancake, Connected
untouched. V185Test added, V184 version relaxed.
Build offline successful 18m33s, lint excluded,
unit-test compile ok.
out/book-launcher-v185.apk 6,652,505 B sha256
9c620575fc1d1df6cd08c9cb4cef7a6dd441edbd6613ea450f85fa930e34a776
out/book-launcher-v185.aab 6,870,553 B sha256
4d6076911bc08d36d0229ba415255bc659a6a0c47253de1c5d032655848688b4
vc191/0.185.0 aapt2, cert b0421d87...25abc
identical v184 (apksigner) - install-over.
Device-unproven: install v185, overlay present
over other app, solid, open + both retracts
smooth like home, category drag lands.
NOTE: v158-v185 uncommitted on v157 HEAD.

---
# Boo(k) Launcher handover - v184 (0.184.0 / 190)

Barney v183 video over Amazon: overlay solid
present, retract glitch, choppy card opening.
Audit causes (code, not guessed):
(1) Retract: swapDelayMs dead code - both
transitionSpec branches Enter/Exit None, cards
swapped to pill frame one. Fix: incoming
scale 0 / outgoing scale 1 held for delay,
1ms swap at morph end, no alpha (solid).
(2) Opening: onSizeChanged refreshed/resized
exact window every measured height step
mid-morph. Fix: candidate recorded during
morph, applied once at settle; opens max cap.
Solid touchable overlay + category container
drag (v183) untouched. V184Test added.
Build offline successful 18m34s, lint excluded,
unit-test compile ok.
out/book-launcher-v184.apk 6,636,121 B sha256
1206af1df9f09652002be2a8d8da5f7d7aae3845bce8e512ee4db5c969c5a015
out/book-launcher-v184.aab 6,868,864 B sha256
e55311ac73908dc39b428b27d06a893abc3a54b98f16c75f6bd4e33a39e0d973
vc190/0.184.0 aapt2, cert b0421d87...25abc
identical v183 (apksigner). Device-unproven:
install v184, open over Amazon/other app -
smooth opening, retract cards shrink to pill
with no vanish/jump, solid, category drag.
NOTE: v158-v184 uncommitted on v157 HEAD.

---
# Boo(k) Launcher handover - v183 (0.183.0 / 189)

Barney: v182 overlay STILL missing (video +
screenshots, home capsule present, nothing
over My Files); category drag does not move
where he wants it (video 21:01, placeholder
flips back, order unchanged).
Overlay: v181/v182 common delta vs
visible+solid v180 = fixed-strip root
(requiredWidth 359dp in 36dp exact window)
+ growth gate. Both removed: root fills
exact window exactly as v180, growth gate
only while overlay already visible.
Animation edge pinned by latching dock edge
from window's real on-screen location
(getLocationOnScreen) then explicit X every
width; latch cleared on config change.
Solid touchable kept.
Category: per-tile gesture measured finger
from moving tile coords; re-slot jumped
origin a cell, ghost snapped back, target
flipped back. Rework: container-owned
gesture (categoryContainerEditGesture),
hit-test tileBounds at down, container
localToRoot stable whole drag.
Build offline successful 18m11s (first run
compile fail trailing-lambda Box, fixed),
lint excluded, unit-test compile ok.
out/book-launcher-v183.apk 6,636,121 B sha256
eabc71b70c625aab23fe13ea22166501188f85d1ff64b169a0cb3b2b3983d85a
out/book-launcher-v183.aab 6,868,036 B sha256
ba1756e790e1ac3af7fd080e33603ef9493a57318937d7790df109c84cfd0541
vc189/0.183.0 aapt2, cert b0421d87...25abc
identical v182 apksigner - direct install-over.
Device-unproven. No Play push.
NOTE: v158-v183 uncommitted on v157 HEAD.

---

# Boo(k) Launcher handover - v182 (0.182.0 / 188)

Barney: v181 overlay capsule gone; version
label under capsule removed (his word proves
the build). Cause: v181 explicit TOP|LEFT x
from currentBoundsPx() - service WindowManager
metrics describe inner surface on cover, both
windows off-screen. Fix: proven gravity
dock-edge anchoring TOP|dock-side x=0
(capsuleOverlayGravity), no display-width
maths. v181 fixed-strip root + growth gate
(animation) and touchable exact window
(solid) kept. Scroll/pancake/Connected
untouched. No version label (dex verified
absent). Build offline successful 18m33s,
lint excluded, unit-test compile ok.
out/book-launcher-v182.apk 6,636,121 B sha256
29f80b77b715f7608d56efe1babfd217209f5cd67aa105523f8975901f15f388
out/book-launcher-v182.aab 6,867,925 B sha256
923c643d522a10d27f1ca0964c44a101776d227006422cc2cd8e856dda50a0e8
vc188/0.182.0 aapt2, cert b0421d87...25abc
identical v181 apksigner - direct install-over.
Device-unproven. No Play push.
NOTE: v158-v182 uncommitted on v157 HEAD.

---

# Boo(k) Launcher handover - v181 (0.181.0 / 187)

Barney video: v180 solid confirmed, but open
animation + two retract animations glitched -
regressions fixed 3x before, absent in v179.
Cause: v180 exact-rect touchable visual window
(solid alpha) resized CapsuleRoot layout
constraints around morph/squash (v158-v162
failure), gravity edge inset varied with exact
width (v150/v151 settle shift), growth flip
posted one frame could beat async resize.
Fix v181: CapsuleRoot fixed strip layout
(expanded container width x surface height,
dock-edge aligned Box) inside exact solid
window - resizes only clip, never recompose
geometry (v179 animation geometry, v180
solid); both windows explicit X TOP|LEFT
(capsuleWindowXPx) pinning dock edge every
width; growth flip gated on layout reaching
applied target size (listener, 180ms fallback
wakeup). Touchable solid/proxy/outside taps/
scroll/pancake/Connected untouched. Label
v181. Device test: install v181 FIRST, open +
both retracts over Downloads - solid, no
glitch, label Boo(k) v181. No Play push.
Build offline successful 18m29s, lint
excluded, unit-test compile ok, V181+V180
tests 7/7 manual JUnitCore.
out/book-launcher-v181.apk 6,636,121 B sha256
375ee082644dbc9ce874573beefd41773c4f2c0096077311989b2b9f82a97735
out/book-launcher-v181.aab 6,867,798 B sha256
bf34cf19babe2b8a1f7a8132dd48708188b91020ed3c448e48b2c8391ba2925c
NOTE: v158-v181 uncommitted on v157 HEAD.

---

# Boo(k) Launcher handover - v180 (0.180.0 / 186)

Barney: it worked before. Regression diff
v153 vs now FOUND IT: Android caps a
FLAG_NOT_TOUCHABLE TYPE_APPLICATION_OVERLAY
window's drawn alpha at maximum obscuring
opacity for touch (0.8) regardless of requested
alpha. v153 expanded window touchable = solid;
v163 split visual NOT_TOUCHABLE = every solid
fill v166-v179 rendered 0.8. v179 screenshot
measures exactly 0.80 (card 9,9,11 = solid
0x0B0B0E at 0.8 over black; bleed text 58)
with v179 label proving solid build rendered.
Fix v180: visual window touchable again
(WATCH_OUTSIDE, no NOT_TOUCHABLE), exact
capsule rect = machine applied geometry same
as proxy, constant slack top padding (window
Y carries anchor), growth flip posted after
resize (v162 sequencing). Proxy forwards taps,
outside taps pass + retract. Scroll/pancake/
animation/Connected untouched. Label v180.
Device test: install v180 FIRST, expand over
Downloads - label Boo(k) v180, card solid no
bleed, outside tap reaches app + retracts,
scroll/animation unchanged. No Play push.
Build offline successful 18m17s, lint excluded,
unit-test compile ok (V180Test added).
out/book-launcher-v180.apk 6,636,121 B sha256
dbae50b657eb3739ef962374844c86de7ae4527fed59717e5e86ddb9e0845bba
out/book-launcher-v180.aab 6,865,098 B sha256
c6d39c2eafdb100578b5a37eb289685918da30e60e6d6fec2513a34253c09504
NOTE: v158-v180 uncommitted on v157 HEAD.

---

# Boo(k) Launcher handover - v179 (0.179.0 / 185)

Barney: audit whole capsule overlay code.
3 parallel auditors (window/service, Compose
UI, theme/settings) + own trace. Verdict: NO
alpha driver remains in capsule/window/theme
at v178 - shell literal FF + native alpha255,
window alpha1/blur0/dim0, layer alphas 1,
islandBg forced alpha1 since v175. Measured
0.88 = pre-v175 duo/glasslight islandBg
(MainActivity:2937/2909) exactly. v178 APK
dex verified containing CapsuleShell/0.178.0.
Real defect: v176 stale check tautological
(const vs itself), no on-screen build proof -
12 versions fell into that hole.
Fix v179: persisted capsuleBuiltVersionCode
stamp vs PackageManager installed version,
rebuild on mismatch; restart via foreground
service; tiny "Boo(k) v179" proof label under
expanded capsule (remove once solid confirmed).
V176Test updated, V179Test added, unit-test
compile ok. Animation/scroll/pancake/Connected
untouched. Direct over v178, vc185/0.179.0
aapt2, cert b0421d87...25abc = v178 apksigner.
out/book-launcher-v179.apk 6,636,121 B sha256
37b60efa2d350591f4782588277560c69ee831ba6182c1f50c2e35822f93a844
out/book-launcher-v179.aab 6,864,020 B sha256
3a421b58dff091f4e4dc3b79a64223a9d09eee57bce107ba38d682155ef5faf0
Build offline successful, lint excluded.
Device test: install v179 FIRST, expand capsule
over Downloads - label must read Boo(k) v179
and card solid, no bleed. No Play push.
NOTE: v158-v179 all uncommitted on v157 HEAD.

---

# Boo(k) Launcher handover - v178 (0.178.0 / 184)

Barney: redo styling from scratch or find
another way, bleed STILL v177, 11 versions.
Another way: capsule background is a native
Android View (AndroidView) with opaque
GradientDrawable (alpha 255, literal ARGB
0xFF0B0B0E / 0xFFF7F7F9) as bottom layer of
every CapsuleSolidSurface; Compose solid
background stays underneath as belt. Native
view alpha 1, not clickable/focusable. Pill
cornerRadiusDp 999, cards 24. Animation/
scroll/pancake/Connected untouched.
Direct over v177, vc184/0.178.0 aapt2, cert
b0421d87...25abc apksigner (same as v177).
out/book-launcher-v178.apk 6,636,121 B sha256
dd04dd09ebdf6b08c3a82f33cd847a7f3f21f9a22e0b4a1c850767b7fdd60922
out/book-launcher-v178.aab 6,863,706 B sha256
2da77509ebd9ebf22227f220c9c40bb4b7103654a6aec92132561f95a29a0b80
Build offline successful 18m16s, lint excluded,
unit-test compile ok (V178Test added, not run).
Device-unproven: install v178 FIRST, then expand
capsule over Downloads - solid, no bleed. Note:
v177 screenshot 18:30 showed v177.apk timestamped
18:30 in Downloads = download just finished,
capsule in that frame may predate install.
No Play push.

---

# Boo(k) Launcher handover — v177 (0.177.0 / 183)

Barney: don't patch it, copy the style of the
launcher one. Overlay capsule = home capsule
exactly: same shared CapsuleRoot/SideIsland/
CapsuleSolidSurface both surfaces (already one
code path); shell now painted plain home way —
one solid Modifier.background(literal, shape),
drawBehind triple-paint stack removed; overlay
ComposeView LAYER_TYPE_NONE = home activity
default, v174 LAYER_TYPE_HARDWARE removed (last
overlay-only rendering difference). Solid
literal 0xFF0B0B0E/0xFFF7F7F9 unchanged.
Animation/scroll/pancake/Connected untouched.
Direct over v176, vc183/0.177.0 aapt2, cert
identical v176 (b0421d87...25abc apksigner).
out/book-launcher-v177.apk 6,636,121 B sha256
b554f90dd817028ea68e4208c74dd557bc09ac3b22c7328d31e130322ab76721
out/book-launcher-v177.aab 6,862,033 B sha256
3f34a4acc50cfee5505a6ce7d5513ac52ef2de7860d7e7e7553283765b2245cd
Build offline successful 18m14s, lint excluded,
unit-test compile ok (V177Test added, not run).
Device-unproven: install v177 FIRST, then expand
capsule over Downloads — solid, no bleed. Note:
v176 screenshot showed "Download complete
book-launcher-v176.apk" in capsule = pre-install
frame, capsule then was v175. No Play push.

---

# Boo(k) Launcher handover — v176 (0.176.0 / 182)

Barney: solid background, no alpha, no
transparency, nothing. CapsuleShell paints one
opaque literal (0xFF0B0B0E / 0xFFF7F7F9 by text
polarity), reads NO theme colour at all.
Root suspect for bleed surviving v166-v175:
overlay service/process outliving install-over
update, windows still composed by previous
build. Fix: CapsuleUpdateReceiver
(MY_PACKAGE_REPLACED, exported=false, verified
in APK manifest) -> restartAfterUpdate: running
overlay force-rebuilds both windows fresh
(ACTION_RESTART/rebuildWindows: dispose old
composition, remove old windows, build new,
suppress appear, setPhase+refresh); not running
+ enabled -> start fresh. Backstops:
builtVersionCode stamp vs CURRENT_VERSION_CODE
checked in onStartCommand and refreshNow
(stale -> ACTION_RESTART). Animation/scroll/
pancake/Connected untouched. Direct over v175,
vc182 aapt2, cert identical v175 (b0421d87...).
out/book-launcher-v176.apk 6,636,121 B sha256
e43cd03137c137955350543939b22c2970641b5e2ea31d39000c039344ff3175
out/book-launcher-v176.aab 6,862,150 B sha256
2c58104f2233773211f785ec9f50424f960a64741133e1052a4376e48c1e6ce5
Build offline successful 18m11s, lint excluded,
unit-test compile ok (V176Test added, not run).
Device-unproven: install v176, expand capsule
over Downloads — solid, no bleed. Note: if
screenshot still shows v176.apk in Downloads
list, that frame may predate install finishing.
No Play push.

---

# Boo(k) Launcher handover — v175 (0.175.0 / 181)

Barney: make it solid background. Theme
transparency overridden for capsule: every
scheme islandBg translucent by design (duo/
glasslight .88 = measured bleed, glassdark .82).
duoTheme forces islandBg alpha exactly 1 every
scheme/tint/element-darkness; CapsuleShell
paints theme.islandBg.copy(alpha=1). Other
surfaces keep designed translucency.
Animation/scroll/pancake/Connected untouched.
Direct over v174, vc181 aapt2, cert identical.
out/book-launcher-v175.apk 6,636,045 B sha256
00c3184c7e7063d0238322cbdd8ff109cc0f4ea95a934f0638068aae270a5f90
out/book-launcher-v175.aab 6,860,065 B sha256
74cb740fa94660cb9e5ce708842d5c3e24cda07de4cb05fd4eb5c78621328bc1
Build offline successful 17m12s, lint excluded,
V175Test added (not run — compile via build).
Device-unproven: install v175 THEN expand over
Downloads, no bleed. No Play push.

---

# Boo(k) Launcher handover — v174 (0.174.0 / 180)

Barney: bleed STILL v173, pissed off, 6 versions.
Screenshot pixel measure: card alpha ~0.88 exactly
(bleed white text 40/255 over card 11), fill literal
FF, every layer alpha 1 in code. Root suspect =
WINDOW: full-display NOT_TOUCHABLE overlay alpha-
capped by platform/Samsung compositor.
Fix: visual window NO LONGER full-display — fixed
capsule-container-width strip 359dp, full height,
dock-edge gravity, never state-resized (morph inside
fixed geometry like home), alpha 1, TRANSLUCENT
format (OPAQUE would black surround),
FLAG_HARDWARE_ACCELERATED both windows, ComposeView
LAYER_TYPE_HARDWARE, shell solid fill painted 3x.
Animation/scroll/pancake/Connected untouched.
Direct over v173, vc180 aapt2.
out/book-launcher-v174.apk 6,636,045 B sha256
6eaf905b0886386c6cda10d9711e7cdd74a46cf8aa78668e0cbde19a7f775e3b
out/book-launcher-v174.aab 6,859,366 B sha256
8af999953f5167c42690bdd1f5d603e30c499a3636d784398a7855399790f288
Build offline successful 18m54s, lint excluded,
unit-test compile ok (V174Test added).
Device-unproven: install v174 THEN expand capsule
over Downloads — no bleed, morph/scroll/pancake/
Connected unchanged. No Play push.

---

# Boo(k) Launcher handover — v173 (0.173.0 / 179)

Barney: REWORK IT FROM SCRATCH, bleed v172.
New CapsuleShell.kt: CapsuleSolidSurface, ONE
plain Box drawRect opaque literal 0xFF0B0B0E /
0xFFF7F7F9 clipped to shape. No Material
Surface, theme colour, backing Box, tonal/
shadow wash, capsule morph fade removed
(Enter/Exit None, size transform only).
Bubbles, For now/browsing cards, mini pills,
Undo pill all use shell. Animation/scroll/
pancake/Connected untouched. Direct over v172.
out/book-launcher-v173.apk 6,619,661 B sha256
3c23f2b2337631f24dee7cc9619ca211085765e88cf9b3c46192d974ea0f4810
out/book-launcher-v173.aab 6,858,784 B sha256
3269984a9ad49df4f2ae41cbfbba1346cabe4990c0d496ad0e688b0d4acb40be
Build offline successful, lint excluded,
unit-test compile ok. Device-unproven.
No Play push.

---

# Boo(k) Launcher handover — v172 (0.172.0 / 178)

Barney: bleed STILL v171 screenshot.
FINAL: capsule background hardcoded solid
0xFF101014 dark / 0xFFF7F7F9 light by text
polarity, NO theme surface/islandBg at all;
FLAG_BLUR_BEHIND + FLAG_DIM_BEHIND explicitly
cleared both overlay windows (radius 0, dim 0);
capsule shadowElevation 0; squash layer alpha
1 whenever not pancaked. Undo pill hardcoded.
Direct over v171, cert identical
b0421d87...25abc, vc178 aapt2.
out/book-launcher-v172.apk 6,619,665 B sha256
2a309ebfa91d8b1ba19059163f4714ab9376bdede1c0b7e3d90afb46ea303f74
out/book-launcher-v172.aab 6,856,042 B sha256
8e666da95972b2963b299822f8392c09d8b31d7ac561d2596d63ffef79027786
Build offline successful, lint excluded.
Tests V172+V171 6/6 manual JUnitCore.
Device-unproven: settled card no bleed after
INSTALLING v172 (screenshots so far showed
download-complete card = pre-install build),
scroll/pancake/animation/Connected unchanged.
No Play push.

---

# Boo(k) Launcher handover — v171 (0.171.0 / 177)

Barney: bleed STILL clear v170 screenshot.
Audit: card alpha FF proven by test every
theme, window/view alpha 1, pancake layer 1
at rest — remaining possible drivers were
morph fade initial/target alpha 0 and any
unpinned layer. v171: capsuleCardColor =
Color(r,g,b,alpha=1) explicit; HARD solid
backing Box matchParentSize behind expanded
bubbles; solid background mini pills; alpha
pinned 1 pancake settled + appear
graphicsLayer + morph fade initial/target.
Direct over v170, cert identical
b0421d87...25abc, vc177 aapt2.
out/book-launcher-v171.apk 6,619,661 B sha256
ee2f6eb54f234cc77bcb6ef7c979916e13bef1fa913ca2cb1718c0397b59a615
out/book-launcher-v171.aab 6,855,054 B sha256
92b5d9692851367bddee78b374cb4317ede601b5a23716429baa44125335a55d
Build offline proven, lint excluded.
Tests V171+V170 7/7 manual JUnitCore.
Device-unproven: settled card no bleed after
installing v171, scroll/pancake/animation/
Connected unchanged. No Play push.

---

# Boo(k) Launcher handover — v170 (0.170.0 / 176)

Barney: still bleed despite FF, only give version
if actually fixed. Audit: card FF, window/view
alpha 1, pancake layer alpha 1 at rest — so bleed
drivers were LAYER alphas around card:
AnimatedVisibility fadeIn (initialAlpha 0.3,
restartable) + fadeOut, M3 tonal overlay.
v170 removes both: appear scale-only, exit
instant, tonalElevation 0 all capsule surfaces,
explicit 0xFF ARGB. Pancake home gate kept.
Direct over v169, cert identical b0421d87...25abc
(apksigner both), vc176 aapt2.
out/book-launcher-v170.apk 6,619,661 B sha256
4ba43af7d460409a52d77712d674ef53bf1aefe132057091248220b8a03268b4
out/book-launcher-v170.aab 6,853,176 B sha256
50a72736f48702c5e8713ceb0adbf504bfca6ecd8f4437d58ba5ac1202ea1d96
Build offline proven route, lint excluded.
Tests V170+V169 8/8 manual JUnitCore.
Device-unproven: no bleed settled, no pancake
home, scroll/animation/Connected unchanged.
No Play push.

---

# Boo(k) Launcher handover — v169 (0.169.0 / 175)

Barney: pancake back on home, card still
transparent. ROOT: home pancake had three OR
inputs (user/Library/live) fed by stale flags;
overlay windows stayed VISIBLE with empty
composition on launcher. Now ONE gate
capsuleHomePancakedAll (home proper overrides
all inputs; Library/search pancake kept) and
capsuleOverlayVisible => overlay visual+proxy
GONE on launcher/Settings/phase 0; refresh()
no longer force-shows root; userPancaked
cleared on home proper even intent-only.
Card solid alpha FF (v168) kept, every capsule
surface audited: no islandBg/dockBg raw use.
Scroll/animation/Connected untouched.
Direct over v168, cert identical
b0421d87...25abc (apksigner both), vc175 aapt2.
out/book-launcher-v169.apk 6,619,661 B sha256
4857b0621ec3ebc7ec531bb27e1dd2eaabd92277b3bb9e9949c13fc854eb7c20
out/book-launcher-v169.aab 6,853,189 B sha256
fb0e4258d27f78ad2aee81108dd2afbd0b859b4ee32ae194c3d2bf89b6666d9f
Build offline proven route, lint excluded.
Tests: V169 4/4, V165+V163 pass; V168 2/3
(1 pre-existing tolerance assert .88 vs
.8784, unrelated). Device-unproven: no pancake
home, no bleed, scroll/animation/Connected.
No Play push.

---

# Boo(k) Launcher handover — v168 (0.168.0 / 174)

Barney: overlay capsule still transparent.
Actual islandBg alpha duo .88/glass .82-.88.
capsuleCardColor explicit solid FF alpha +
solid background backing on expanded bubbles
and For now cards. Preserve scroll/pancake/
animation/Connected. Direct over v167, cert
identical b0421d87...25abc, vc174 aapt2.
out/book-launcher-v168.apk 6,619,661 B sha256
7606af740c7add6339f080ba806eb69137ed66d772a0fe1881a289ed70ff93d8
out/book-launcher-v168.aab 6,852,431 B sha256
8b2b92856af962e303355ced7d6c1f19053a8331ac0c1589a832662d1beabd3a
Build offline successful, lint excluded.
Device-unproven: no bleed home/overlay.
No Play push. Next app one-by-one: Browser.

---
# Boo(k) Launcher handover — v167 (0.167.0 / 173)

Barney: overlay still too transparent, less
transparent please. Surgical only: named overlay
window contract alpha=1, blurBehind=0, dim=0 on
visual + touch-proxy windows, ComposeView alpha
pinned 1, syncWindowParams compares/copies
alpha+blur+dim+format (stale params cannot
reintroduce translucency). Format TRANSLUCENT
only around capsule; card alpha=1 from v166.
Scroll/pancake/animation/sync untouched.
Direct over v166, cert identical
b0421d87...25abc, vc173 aapt2.
out/book-launcher-v167.apk 6,619,661 B sha256
a13cf8bf8d34f8744d18504e4552bfa8b232cb2ad48461e557119ea1d88dfa2f
out/book-launcher-v167.aab 6,852,128 B sha256
8a18c34a78966d42336d8f92a7fa0f5bbab76bb93573c3d9a4d770fcb9dede2c
Build offline proven, lint excluded.
V167+V166+V165+V163 tests 18/18 manual JUnitCore.
Device-unproven: overlay card/pills truly opaque,
scroll/pancake/animation/Connected unchanged.
No Play push. Next app one-by-one: Browser.

---
# Boo(k) Launcher handover — v166 (0.166.0 / 172)

Barney device-proved v165: scrolling works,
pancake gone, card still too transparent.
Surgical only: one capsuleCardColor alpha=1
(expanded bubbles, For now cards, minimised
pills, Undo pill), frosted wash removed from
minimised pills (they used translucent islandBg
raw .82-.97 + wash). Scroll/pancake/animation/
sync untouched. Direct over v165, cert identical
b0421d87...25abc, vc172 aapt2.
out/book-launcher-v166.apk 6,619,661 B sha256
4154c1d34bf614e123d8931a29e99d5f9d616ac85e966f552d1f2608de536ffd
out/book-launcher-v166.aab 6,851,528 B sha256
2598031f7b68f430f8229cdc00c1a7a3dbfdc77ea86b29e58dc8be71f1c16bb9
Build offline proven, lint excluded.
V166+V165+V163 tests 15/15 manual JUnitCore.
Device-unproven: card/pills fully opaque,
scroll/pancake/animation/Connected unchanged.
No Play push. Next app one-by-one: Browser.

---
# Boo(k) Launcher handover — v165 (0.165.0 / 171)

Barney: v164 scroll still retracts as tap-outside,
permanent pancake on launcher, card translucent/
dots too big, menus/comments audit one-by-one,
sync = Intent Network. v163 animation/Connected
preserved (IslandOverlay visual/morph + sync
transport untouched; proxy measure grow only).
Fixes: tap-outside catcher detectTapGestures
true-tap only, expanded swipe threshold 14dp,
nested column verticalScroll disabled (stole
swipe), overlay proxy grows to whole visual card
even mid-morph (shrink settled), no pancake on
home proper (capsuleHomePancaked + clear
userPancaked), expanded bubbles/For now cards
opaque alpha=1 no frosted, dots max 5 fit,
Intent Network naming (menus/status/switches/
status labels, HU), trimmed duplicate comments
in Intent/Sync/Your data. Direct over v164,
cert identical b0421d87...25abc, vc171 aapt2.
out/book-launcher-v165.apk 6,619,661 B sha256
c85e03e9dcd78bce90a3fefd1224a52b8cd003028c113aab0b3c635c925596db
out/book-launcher-v165.aab 6,851,199 B sha256
07578fa34ebedbd48317384cbccb2932f970d8e1cfb973cae0287bb22dee84c1
Build offline proven, lint excluded. V165Test 4/4
+ V163Test 8/8 manual JUnitCore. Device-unproven:
scroll cycles not retract (home+overlay), true
tap outside retracts, no pancake home, opaque/
fit card, Intent Network labels, Connected live.
No Play push. Next app one-by-one: Browser audit.

---
# Boo(k) Launcher handover — v164 (0.164.0 / 170)

Barney device-proved v163: all Connected · live,
capsule cards visible, no animation bug. Two faults:
scroll intention barely detected (read as tap-outside
retract) + many dots stretched card. Surgical only:
expanded swipe threshold 40->24dp, For now footer
gets same capsuleSwipe (was fall-through to catcher),
dots windowed max 7 around selected (capsuleDotsWindow)
so card fits content. IslandOverlay/sync/animation
untouched this build. Direct over v163, cert identical
b0421d87...25abc (apksigner), versionCode 170 aapt2.
out/book-launcher-v164.apk 6,619,661 B sha256
2dbdc2d8b43c661d57d6510573b9acefb42148f80761102dac61dc4fa15714e2
out/book-launcher-v164.aab 6,849,409 B sha256
6a0cb07068f1f18e207cdcdfd964c5f9da2cfa2d0a57b880f63f7bb0ec41a191
Build offline proven route, lint excluded. V164Test 2/2
+ V163Test 8/8 manual JUnitCore. Device-unproven:
short scroll cycles, footer scroll no retract, dots
card height, tap-outside still retracts, animation/
Connected unchanged. No Play push.

---
# Boo(k) Launcher handover — v163 (0.163.0 / 169)

Direct update over v162, same pinned cert
b0421d87...25abc (apksigner verified = v162).
out/book-launcher-v163.apk 6,619,661 B sha256
767edd74255928e580b289760088aef1b7781d6a0b06cfa95b324c63759321c1
out/book-launcher-v163.aab 6,848,237 B sha256
99fdd9cedfd5d93b7fbcf35c19c63e6f5ee2d94ca41e797719bd55e9a2bcff11
No Play push. Lint excluded (offline cache).
Tests manual JUnitCore 501/503; 2 failures are
manual-classpath only (V129 coroutines jar,
V160 org.json stub, same as v162); V163Test 8/8.

## What shipped in v163
- Overlay capsule NEW APPROACH (expanded chopped
  + minimal->pancake retract glitch v158-v162,
  perfect until v157): split windows. VISUAL =
  fixed full-display transparent window,
  FLAG_NOT_TOUCHABLE every state, CapsuleRoot
  inside exactly like home (anchor top padding,
  dock-edge alignment), size/gravity never change
  with capsule state (re-latch only fold/rotate)
  — NO window resize during animation at all.
  TOUCH = separate transparent proxy window
  exactly the visible capsule rect (v162 exact
  dims, machine applied geometry, gravity
  TOP|dock-side, y=anchor-slack) forwarding the
  whole stream into CapsuleRoot at same physical
  pixels (offset from both windows' real
  on-screen locations, cached per gesture);
  pancake fallback + ACTION_OUTSIDE retract
  (reply typing exempt). Middle taps pass by
  construction; no reflective touchableRegion
  (not honoured on his Samsung). For now
  minimised icon-sized 92dp rail unchanged.
  Home capsule/taskbar untouched, no dock while
  search active, previous ghost/book icon.
- Keystore audit: sync sign/agree identity +
  profile AES keys explicitly non-auth-bound
  (setUserAuthenticationRequired(false),
  setInvalidatedByBiometricEnrollment(false));
  background signing cannot hit auth-bound
  InvalidKeyException. Dead/corrupt entry
  (InvalidKeyException/UnrecoverableKeyException
  on probe/use) safely regenerates once + retries,
  publish hash resets; other faults never delete.
- Device-unproven: capsule expanded/mini/
  pancake/summon both dock sides/orientations,
  tap-through middle, tap-outside retract,
  reply typing, Connected live.

---

# Boo(k) Launcher handover — v162 (0.162.0 / 168)

Direct update over v161, same pinned cert
b0421d87...25abc (apksigner verified = v161).
out/book-launcher-v162.apk 6,603,277 B sha256
e82684de7ed623aa23d3a34afc9ba2d1c3341cf1b5a66ffc5ba38764ba96e26e
out/book-launcher-v162.aab 6,845,537 B sha256
1328a9fad3fa428e0001282ce7c0091e46671eba38a9c7277dc290b39e21b996
No Play push. Lint excluded (offline cache).
Build note: prior Gradle build ran ~29 min
(CPU-active, aapt2) — that was the stall;
monitored to completion, no duplicate build.
Tests: V162Test 6/6 manual JUnitCore;
V157/V158/V161 + V160 (except 1 manual-
classpath org.json stub failure in
pairedDeviceLastVerifiedRoundTrip, unrelated)
41 run. Gradle test executor fails pre-existing.

## What shipped in v162
- Overlay = exact home CapsuleRoot animation,
  hosted so window never resizes/clips under
  it: growth visual flips only after window
  size lands, shrink immediate, settled-only
  card measure, constant 14dp top slack
  (expanded chopped/shadow/strip fixed),
  explicit TOP|LEFT physical X every state
  (pancake retract edge jump fixed), exact
  anchor px. Settled widths v158 exact
  visible capsule (touch pass-through middle),
  For now mini icon-sized 92dp rail.
- Communicator no-answer: ordered wake with
  delivery proof, ping-poll, authority-form
  provider, binder detail, stopped/wake/ping
  reject detail. Servers always answer.
- Device-unproven: capsule expanded/mini/
  pancake/summon both dock sides/orientations,
  tap-through, Connected live all three.

---

# Boo(k) Launcher handover — v162 (0.162.0 / 168)

Direct update over v161, same pinned cert
b0421d87...25abc (apksigner verified = v161).
out/book-launcher-v162.apk 6,603,277 B sha256
e82684de7ed623aa23d3a34afc9ba2d1c3341cf1b5a66ffc5ba38764ba96e26e
out/book-launcher-v162.aab 6,845,537 B sha256
1328a9fad3fa428e0001282ce7c0091e46671eba38a9c7277dc290b39e21b996
No Play push. Lint excluded (offline cache).
Tests manual JUnitCore 493/495; 2 failures are
manual-classpath only (V129 coroutines jar,
V160 org.json stub), V162Test 6/6.

## What shipped in v162
- Overlay = exact home CapsuleRoot animation,
  host sequenced so nothing resizes/clips under
  it: growth resizes window first, visual flips
  when size lands (layout listener, 2-frame
  fallback); shrink flips now, shrinks at settle.
  Card measured only settled-expanded (was
  mid-morph: transitioning=false on growth).
  Constant 14dp top slack/padding + 10dp
  expanded bottom slack (shadow/strip inside
  window, content on home anchor line); explicit
  TOP|LEFT physical X from current bounds every
  state (no gravity latch/inset jump); exact
  anchor px Y. Settled widths = v158 exact
  visible capsule, middle taps pass; For now
  mini icon-sized 92dp rail unchanged.
- Communicator: contract verified identical in
  all three apps (authorities/methods/extras/
  cert pins/class names) — no-answer = IPC never
  reaches sibling code. Wake now ordered
  broadcast with delivery proof (1.5s) +
  provider ping-poll (4s, retry wake+2.5s),
  authority-form provider call, exact detail
  stopped=/wake=/ping= + bind=false/exception
  message in reject log. Launcher provider
  ping/unknown methods always answer code+reason.
- Device-unproven: capsule expand/minimise/
  pancake/summon over apps both dock sides,
  cover/inner/slab, tap-through middle,
  Connected live all three apps (or exact
  stopped/wake/ping detail if still refused).

---

# Boo(k) Launcher handover — v161 (0.161.0 / 167)

Direct update over v160, same pinned cert
b0421d87...25abc (apksigner verified).
out/book-launcher-v161.apk 6,603,277 B sha256
eabc0dfeb6e70999db93ed41d718d0110249eec4a3d3d901371966a6b229edda
out/book-launcher-v161.aab 6,841,272 B sha256
e6b11bf46d5e33c62c41a927568d47585e7d808e5b91578f97993fdd14c82a89
No Play push. Lint excluded (offline cache).
Tests manual JUnitCore 488/489; 1 failure is
manual-classpath NoClassDefFoundError
(ScatterMapKt) in V129Test.libraryGridStartsAtTop,
unrelated; V161Test+V161IntentDwellTest 3/3.

## What shipped in v161
- For now minimised capsule icon-sized (92dp
  rail, 46dp single-icon pill, no label).
- Capsule covering search root fix: intent
  dwell re-armed itself at expiry (wakeup
  refresh, phase still 1) so pill never
  pancaked. capsuleIntentDwellArm arms only
  phase-0 crossing; expiry pancakes.
- Communicator no-answer root fix: stopped
  sibling after install-over update cannot
  answer provider/binder. Probe wakes sibling
  (explicit receiver broadcast +
  FLAG_INCLUDE_STOPPED_PACKAGES), 700ms,
  handshake, retry wake+1500ms. Servers always
  answer code+reason; reject log detail.
- Device-unproven: Connected live all three
  apps, For now pancake over search/top bars,
  tap-through, keyboard on Wi-Fi.

---

# Boo(k) Launcher handover — v160 (0.160.0 / 166)

Direct update over v159, same package
`com.walhsys.foldduo`, same pinned sideload cert
`b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc`
(apksigner verified identical to v159 APK).
AAB is Play-upload-key signed (bundlePlayRelease).
**No Play push** — artifacts in `out/` only.
Home capsule/taskbar baseline untouched
(MainActivity.kt, Taskbar.kt, Island.kt diff vs
HEAD empty).

## What shipped in v160

- **Icon back to previous** (Barney): foreground +
  monochrome restored exactly from git HEAD
  (v157/v158 ghost/book); `git diff` for both
  files empty, verified.
- **Intent Profile canonical unify**: category
  `shared.intent.profile`, id `intent-profile`,
  fields exactly {v:"1", ct, wraps} ciphertext
  only; Vault serialisation inside AES-256-GCM
  pwEncrypt ct, AAD
  `shared.intent.profile/intent-profile`; wraps
  tried with launcher sync agree Keystore key
  (HKDF/AAD `book-pw-sync-wrap/1`). Legacy receive
  only: `shared.profile/intent-profile` (own AAD)
  + v159 plaintext id `profile` migration, never
  published/store-and-forwarded. LWW/tombstone
  stamp kept (cleared stays cleared); refused
  record does not advance stamp; encrypted at
  rest, v159 blob still loads; values never logged.
- **Communicator one-truth** (exact Vault v0.4.4
  contract, intent-locker/docs/one-truth-
  communicator-contract.md): live only after
  HELLO -> challenge -> PROVE verified -> signed
  ACK `BOOKAUTO1-ACK|nonceB|server|initiator`
  verified by initiator; both record joined +
  lastVerifiedAt. Bare code 1 from older sibling
  accepted; present-but-invalid ACK =
  proof-failed, records nothing. Ping/recognised/
  stale join never live (legacy joined without
  lastVerifiedAt = Connecting). Opening Sync
  foreground-probes both siblings incl. joined,
  bypassing backoff, rows update in place.
  Couldn't verify only fresh failure (15 min) or
  just-checked cert mismatch, plain reason code
  (proof-failed/cert-mismatch/paused/timeout/
  no-answer) in UI + reject log
  `rejected: <pkg> (<code>)`. Exact-nonce pending
  (unknown echo = timeout, touches nothing), one
  route per attempt (provider first, binder only
  if provider never answered), one fresh retry
  proof-failed/timeout/no-answer only, status
  render never logs, success/update resets
  backoff/failures/reject lines (joined +
  lastVerifiedAt kept), headline live only when
  every installed sibling live. Launcher server
  caller check gained the Browser/Vault UID
  fallback (genuine binder HELLOs were refusable).
- **Capsule overlay clean rework** (Barney video:
  expanded + minimal->pancake glitches returned).
  Root cause: v158 exact window left three
  geometry drivers at different beats — per-state
  width via dock-edge gravity (Samsung inset is
  width-dependent, settle shrink moved the edge),
  top-padding flip anchor<->0 against window Y
  0<->anchor racing the async resize, alpha flip.
  Reworked in IslandOverlay.kt only: one geometry
  scheme owned by CapsuleMotionMachine applied
  state — window Y = anchor, top padding constant
  0 every state, explicit fixed dock-edge X
  latched once per surface from the attached
  window's display (gravity only until first
  layout / fold-rotate beat), constant alpha,
  measured card height bottom-edge only and
  forgotten once settled non-expanded. v158 touch
  bounds preserved exactly; tap-through +
  tap-outside retract unchanged; no timer drivers
  (postDelayed absent from capsule path).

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
(Lint excluded: lint-gradle not in offline cache.
Gradle test executor NPEs pre-existing — full
suite run manually via JUnitCore with compose/
json jars on classpath.)

Artifacts:
- `out/book-launcher-v160.apk` (6,603,277 B)
  sha256 e49c07ab42915defdd6e6bfd16aa1d3a97689d2999f6ec7cbdb71467c316dd61
  cert b0421d87…25abc = v159, versionCode 166,
  versionName 0.160.0 (aapt2 verified).
- `out/book-launcher-v160.aab` (6,842,344 B)
  sha256 a00ae31fe288e64b1915eebde399d2466cac3ee40ef11b7f41eabcf39da10336
  (Play upload key).
Tests: **486 unit tests manual JUnitCore, all
pass** (68 classes; V160Test 18 incl. profile
decrypt/legacy/tombstone, one-truth matrix/ACK/
pending/headline, capsule sequence both dock
sides/orientations, no-double-play/interrupt/
reverse, dwell stale-epoch, exact touch bounds).

## Regression matrix (v160)

Pass: full unit suite 486/486; cert = v159; icon
diff-empty vs HEAD; home capsule/taskbar/Island
diff-empty vs HEAD; v158 touch bounds exact
(test-pinned); no dock-with-search / back-one-
submenu / menu rows (existing tests in suite);
no status-bar hiding (no code); no split screen
(no code); Support Boo(k) tip renders no coffee
wording (product IDs/I18n stale keys internal
only); no Intent Locker user-facing (old
changelog history only); sync server never
autostarts (provider/binder on demand only);
one-truth ACK contract vs Vault doc (tests);
profile decrypt/legacy/tombstone (software-key
tests); dex: BOOKAUTO1-ACK + shared.intent.profile
present, capsuleWindowAlpha absent.

## Limits / device proof still needed

- NOT device-proven: install over v159; previous
  icon on home/drawer; Sync opening probe shows
  Browser + Vault Connected · live both (or fresh
  Couldn't verify + reason); profile end-to-end
  once Vault/Browser publish canonical record;
  capsule expanded/minimal->pancake/summon both
  dock sides, cover/inner/slab, portrait/landscape;
  tap-through elsewhere + tap-outside retract;
  first-layout dock-edge latch (gravity until
  then) and fold/rotate re-latch.
- Browser live-from-ping is Browser-side, not
  fixed here. Do not push to Play until
  communicator is device-proven live and Barney
  says okay.

---

# Boo(k) Launcher handover — v159 (0.159.0 / 165)

Direct update over v158, same package
`com.walhsys.foldduo`, same pinned sideload cert
`b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc`
(apksigner verified identical to v158).
AAB is Play-upload-key signed (bundlePlayRelease).
**No Play push** — artifacts in `out/` only.
v158 capsule fix + home baseline untouched
(IslandOverlay.kt not modified in v159).

## What shipped

- **Communicator status per sibling** (Sync page):
  Connected · live / Connecting… / Couldn't verify
  (+ plain refusal reason) / Paused / not installed.
  Derived from installed + pinned-cert verified +
  joined + sync on/off + persisted handshake outcome
  (`syncSiblingLink` lines pkg|outcome|reason|at,
  recorded on join/refusal/bind-failure/cert
  mismatch) + join backoff failures. Pure
  `siblingLinkStatus` in SyncAutoCore.kt.
- **Intent Profile** (`shared.intent.profile`, id
  `profile`, fields name/homeAddress/workAddress/
  phone/email allowlisted in filterSyncRecords):
  received in consumeSyncFromApp from a verified
  auto peer, LWW + tombstone-clear, stored
  AES-256-GCM Keystore-encrypted (ProfileSecurity.kt,
  class AutofillProfile — IntentProfile name is the
  learned profile), masked in Sync > What syncs,
  reveal/copy only after fresh step-up, toggle
  (default on) off crypto-shreds. Launcher never
  publishes/edits it; Vault owns editing.
  `intentProfileSuggestions(profile, query)` is the
  autofill hook (explicit tap only). Wipes with
  synced-settings/everything epochs, not level 1.
  New pref keys classified never-export in Backup.kt.
  Provider ping capabilities += intent-profile,
  revocation.
- **Stolen-device revoke**: per paired device in
  Sync > Your devices, plain summary + fresh
  step-up, signed `revocation` record (protocol §6
  wire format), pairing removed, gossiped to auto
  peers. Incoming revocations persisted forever
  (`syncRevokedRecords`, serialiseRecordForLog
  shape), revoked-origin updates after revokedAt
  rejected in consume; wipe/revocation always travel
  even while paused. Profile has its own toggle —
  browsing-suggestions switch no longer gates it.
- **Master-key step-up**: docs/MASTER_KEY_STEP_UP.md.
  Master key lives in Intent Vault; launcher holds
  none and cannot unlock Vault data. Its sensitive
  actions (reveal profile, revoke device, wipe)
  share `promptStepUpAuth` — fresh strong biometric
  / device credential every time, zero grace
  (StepUpAction policy). Wipe delegates to it.
- **Function-first icon**: ghost + dock pill + teal
  home dot (foreground + monochrome, safe zone
  kept). Preview out/book-icon-v159-preview.png.

## Build / tests

```
GRADLE_USER_HOME="$PWD/.gradle-home" ./build.sh \
  -I toolchain/local-repo.init.gradle.kts \
  :app:assembleRelease :app:bundlePlayRelease \
  -x lintVitalAnalyzeRelease \
  -x lintVitalReportRelease -x lintVitalRelease \
  --offline
```
(Lint excluded: lint-gradle not in offline cache.
Gradle test executor NPEs in this environment,
pre-existing — tests run manually via JUnitCore.)

Artifacts:
- `out/book-launcher-v159.apk` (6,586,897 B)
  sha256 0d60b7ae93747457121cf20862dd42e84d6440d9c1066a9383875bb757e5ef0b
  cert b0421d87…25abc, versionCode 165.
- `out/book-launcher-v159.aab` (6,830,004 B)
  sha256 a76ff6ec29f3fb27216be8293eabbedbb64681ef9dbbb47a4d929eb65f7e9d3d
  (Play upload key).
Tests: 468 unit tests manual JUnitCore, all pass
(V159Test 12/12; V129 needs collection-jvm on the
manual classpath). Stale exact version pins in
V156/V157 tests moved to the >= pattern; V136 key
counts updated for the new classified keys.

## Limits / device proof still needed

- Not device-proven: install over v158, confirm
  Sync page shows Browser + Intent Vault each as
  Connected · live (or Couldn't verify + reason if
  the handshake still fails — that is now visible
  instead of silent), capsule taps still pass
  through, new icon on home/app drawer.
- Intent Profile end-to-end needs Vault/Browser to
  publish `shared.intent.profile` records; until a
  sibling sends one, the launcher correctly shows
  "No Intent Profile received yet". Autofill
  suggestions hook exists; no form surface in the
  launcher fills yet beyond tap-to-copy in Sync.
- Revoke gossip reaches same-device siblings;
  cross-device propagation rides the next sync
  package to paired devices (no LAN/relay yet).
- Step-up uses device credential/biometric; no
  Boo(k)-PIN fallback in the shared prompt (wipe
  UI keeps its own PIN path around it).

## v186 (192) 24 Dec 2026
- v185 overlay invisible cause: fixed-width root reported size coerced to exact window, dock-edge content outside window. Removed wrapper/requiredWidth; root fills exact solid touchable window (v180/v183 visible+solid), v184 swap-delay/settled-measure kept. Do not retry fixed-strip root (v181/v182/v185).
- Category drag copies page edit: fixed grid origin/pitch snapshot at pickup, categoryGridTargetIndex from ghost centre, edge-scroll origin compensation; never animating tile centres.
- APK out/book-launcher-v186.apk 6,652,505 B sha256 67306d4386f5c4ae5a3ad6c4b49a0fd6dfa69bfca181ce4272973c4092b8096b cert b0421d87…25abc identical v185. AAB alongside. Build successful 19m10s offline, lint excluded, unit-test compile ok. Device-unproven.

## v187 (193) 24 Dec 2026
- Category not staying (Barney video 22:46/22:48, drag much nicer): Categories already on Custom in video, so not a user sort choice - the order was written ONLY on drop, and LaunchedEffect(libraryEdit, cats) could overwrite editOrder with the derived order after drop; a pointer cancel also reverted editOrder to cats.
- Fix: pickup forces Custom (categoryOrderSort=manual) seeded with displayCatsNow (no grid jump); every re-slot in checkCategoryReorder persists live via updateCategoryOrder + manual; onDragCancel keeps+persists the visible reorder instead of reverting; sync LaunchedEffect now keys on libraryEdit only (seeds on entering edit); displayCats via pure categoryDisplayOrder (LibraryEdit.kt), V187Test 2/2 manual JUnitCore.
- Capsule/scroll/pancake/Connected untouched. APK out/book-launcher-v187.apk 6,652,505 B sha256 b3e245698bdabe935aefbb3bd46be0aee408c697c82a71842e3ee81e4dc3c24a cert b0421d87…25abc identical v186. AAB out/book-launcher-v187.aab 6,873,687 B sha256 072d8f219abb70abaa98030ed56d79e32585402cdf2cad92bd0321b0650b1ea2. Build successful 11m43s offline (first attempt SIGTERM-killed at 12m, rerun completed), lint excluded, unit-test compile ok. Device-unproven.
