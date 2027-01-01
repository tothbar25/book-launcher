# Boo(k) Launcher handover - v243 (0.243.0 / 249)

## v243 — S-HOST-ALLOW-AGAIN + S-POOL-HONESTY: WEBSITES GET ALLOW AGAIN; THE EMPTY POOL SAYS SO

**✅ SEALED — laptop + VM route 3, 1 Jan**
(laptop window extended by Barney to
2 Jan 23:00; build on the laptop clone
from the VM tree at the v242 tip
`f274929`; AAB signed on the VM via
route 3, below). Baseline v242 tip
`f274929`; build commits `e254521` +
`42720bb` (the V231Test re-pin, disclosed
in its message) on `v202`, pushed. TWO
commissioned sections, both halves of
Barney's 1B ruling (1 Jan 21:38) on the
website-dismissal audit. Both gates ran
before seal — the JVM gate and the rig
gate on the built v243 (below).

### THE AUDIT VERDICT 1B RESTS ON

The 1 Jan audit CONVICTED no over-broad
scope: a browsing dismissal was always
per-host (✕ / "Not now" = a 7-day NOT_NOW
on that host; "Don't suggest this" = a
permanent DONT_SUGGEST on that host,
fleet-signed). The defects were exactly
two: (1) hosts had NO allow-again
surface — the Settings "Not suggested"
list carried packages only, and nothing
but a data wipe lifted a host veto;
(2) when a dismissal emptied the
candidate pool, the capsule said
nothing — the card simply never came
back, which reads as a class mute.
Barney's silence since 31 Dec was an
empty pool, not a class block. 1C (a
time-boxed class pause) was NOT ruled
and is not built; the FORGET→null
mapping stays as settled.

### S-HOST-ALLOW-AGAIN

`browsingSuppressedHosts` is now the ONE
suppression set — local don't-suggest +
in-window local not-now + the fleet
fold's suppressed HOST subjects — read
by both the capsule filter
(`browsingSuggestions`) and the new
Settings "Not suggested" website rows,
so list and filter cannot drift. Each
host row carries Allow again:
`browsingAllowAgain` clears BOTH local
sets (pure `hostSetsAfterAllowAgain`)
AND authors the HOST ALLOW_AGAIN act
into the fleet (superseding the veto
under the core gate; a fleet-only veto
lifts on the act alone), then refreshes
the pick in the same beat. Timed vetoes
are listed exactly while in force
(parity with the package list's timed
entries).

### S-POOL-HONESTY

A dismissal that leaves the pool empty
now says so at the dismissal beat —
"That was the only site Boo(k) had to
offer." — on the dismissed card's own
surface: `browsingFeedback` computes the
pure predicate
`browsingPoolEmptyAfterDismissal` over
the post-dismissal set and assigns
`BrowsingForNowState.poolEmptyNotice`
after the refresh; the footer plan keeps
Continue browsing a candidate while the
notice stands (fixed
BROWSING_NOTICE_RELEVANCE 0.5, no
invented score); the notice's own ✕
clears it, and any refresh landing a
live pick retires it — a successor
replacing the card is the information,
and no line fires.

### JVM GATE

V243Test executes both sections' gates
(act shape + local clears; eligibility
restored locally and via the fold incl.
an early-lifted not-now; the pool
predicate iff-empty for both dismissal
forms; list == suppression set; the plan
seam; source pins for the Android-bound
wiring). **Suite of record: 1231 run /
12 failures = the named baseline
verbatim, ZERO new** (JUnitCore harness
via RunAll over the Gradle-compiled
debug classes on the laptop clone,
classes compiled from the `42720bb` tip;
re-run at sealing by the sealing
session — the builder's first attempt
ran 1231/13 with exactly one new
failure, the V231Test.consumptionWiring
pin, re-oracled in `42720bb` with the
disclosure in its commit message).

### RIG GATE (on the built v243, placecard AVD, 1 Jan)

Seeded two browser records
(alpha.example visits 9, beta.example
visits 3) in book_sync's
syncBrowserRecords; all three legs
driven from screenshots (uiautomator
dumps collapse the capsule stack — the
builder's scripted legs aborted at
stage 0 on exactly that and were not
used):

1. **PASS** — Alpha dismissed via Why
   this? → "Don't suggest this" (fleet
   record host:alpha.example /
   dont-suggest verified in the feedback
   store); the expanded stack then
   showed Beta as the browsing pick; NO
   honesty line (a next candidate
   existed).
2. **PASS** — Beta dismissed the same
   way (record host:beta.example /
   dont-suggest verified by store diff);
   the pool emptied and the notice
   rendered in the card's place,
   verbatim: "That was the only site
   Boo(k) had to offer."; its ✕ cleared
   it — the next expansion showed only
   the two Android System notification
   cards.
3. **PASS** — Settings › Intent Engine ›
   For now & learning › Not suggested
   listed BOTH vetoed hosts with Allow
   again (alongside the package rows);
   Allow again on beta.example removed
   it from the list (alpha.example
   remained), authored the fleet act
   (host:beta.example / allow-again /
   kind=host), and Beta's card returned
   as the capsule's browsing pick on the
   next expansion.

Disclosed rig incident: one mis-paged
sheet tap during leg 2 also vetoed the
Clock app (package:com.google.android.
deskclock / dont-suggest) — visible in
the store during the legs, wiped with
everything else by the restore below;
it incidentally confirmed the app-card
path drops a vetoed card from the
stack. After the legs: the seed was
cleared and the AVD restored from the
pre-session shared_prefs snapshot
(/data/local/tmp/rig243-prefs-backup) —
book_sync verified seed-free and
feedback-free after a cold relaunch,
the expanded capsule showing only the
two system notification cards; one
safe-mode crash (Compose snapshot
IllegalStateException at AppIcon)
occurred on a force-stop relaunch
during the restore and recovered via
the app's own "Try normal launch";
recorded on the rig only, not on any
leg path. AVD left as found: v243
installed, Boo(k) HOME, slab defaults.

### S-FORCE-THEME — NOT INTEGRATED (escape hatch invoked)

Barney's Material You force-theme
commission (ruled 1C renders-first
1 Jan 21:59, then A+B 22:02: silhouette
force-tint by default, themed-container
fallback where the silhouette would
merge, as the user option "Force
Material You for unthemed icons",
applied everywhere Boo(k) draws icons)
did NOT integrate into v243. Per the
build-consolidation rule's escape hatch
it is stated here explicitly rather
than forced: v243 was already built and
staged when the ruling landed, and the
icon work touches every icon surface —
it stands QUEUED FOR v244 as its own
section. The approved renders are on
record (main worktree):
design-renders/material-you-force-A-silhouette.png
and
design-renders/material-you-force-B-container.png
(composited on Barney's own home
screenshot; prep findings with them:
single solid glyphs survive
silhouetting, colour-identity icons and
tiny folder minis do not — hence the
A+B split).

### ARTEFACTS

**APK: `book-launcher-v243.apk`,
7,292,157 B, SHA-256
`92a35b6853eb2501593a136e7377c820d5949e4ecd10df0d76c47b6742527ce4`
— signer verified on the VM = the
pinned sideload cert `b0421d87…25abc`
(apksigner); vc249 / 0.243.0 (aapt).**
**AAB — route 3:** `:app:bundlePlayRelease`
on the laptop, UNSIGNED (unsigned bundle
7,459,119 B, SHA-256
`8868818b1b1fba14f3ce10b89db7594dc73bbb9c3e3f96b553483aa09acff8dd`);
the VM signed it with the real upload
key via `jarsigner` (passwords via
environment only, never printed; the
keystore never left the VM). **Signed
AAB: `book-launcher-v243-play.aab`,
7,478,539 B, SHA-256
`2cbab29f4d1d34c025f906b059364abd0fa9023915c770775bc0f3c39316811f`;
signer fingerprint printed from the
signed file (`keytool -printcert
-jarfile`) =
`7E:04:7E:DA:AF:EB:32:10:6C:D3:B9:D3:EB:23:28:1A:B9:B0:97:EC:5D:F2:70:7C:1E:1C:71:E3:83:14:0B:46`
— the upload key, exact; `jarsigner
-verify`: jar verified.** GitHub release
`v243` carries the APK + the signed AAB.
Play submission is Release's, under the
publish-all rule. Laptop: Gradle daemons
stopped at seal; **laptop work complete**
for this line.

DEVICE VERDICT STILL OUTSTANDING:
Barney's phone — dismiss a website with
"Don't suggest this", allow it again in
Settings › Intent Engine › Not
suggested, and see the honesty line when
the last candidate goes, on v243.

## v242 — S-PANCAKE-TARGET: THE SLIVER GETS A FENCED MARGIN

**✅ SEALED — laptop + VM route 3, 1 Jan**
(Barney's re-granted laptop window to
1 Jan 23:00; suite, assemble and unsigned
bundle on the laptop clone — file-synced
from the VM tree at the v241 tip `8aef8a0`,
core untouched at 0.20.0; AAB signed on
the VM via route 3, below). Baseline v241
tip `8aef8a0`; build commits `7286271` +
`4cb2f4e` (the seventh-pin re-oracle) on
`v202`, pushed. ONE commissioned section:
S-PANCAKE-TARGET — the pancake that would
not answer Barney's tap. **Both gates ran
before seal, the rig gate on the built
v242 in the Fold class (below).**

### THE CONVICTION (from the repro pass, not re-litigated here)

v240's ruling-1B gate `pancakeConsumesPress`
(HomeData.kt) tested exactly the visible
sliver's rectangle — 8×40dp, strip-local
x ∈ [28, 36] on a right island, y ∈
[16, 56]. Faithful to the drawing and
humanly untappable: a finger's reported
centroid lands inward of the aim point at
a bezel-flush target, so Barney's real
sliver taps centred outside the 8dp band,
the gate returned false, and the press
was silently discarded — in both hosts
(the detector is shared). Rig-measured
(Fold class 1812×2176 @360, sliver centre
(1803, 298)px): centre tap summons on
v240/v241; −6dp inward DEAD on v240/v241
but summoned on v239; −12dp dead; the
measured boundary (between strip-local
26.2 and 30.2) brackets the coded 28dp
edge. Effective summon area fell from
2592dp² (v239, the whole strip) to
320dp² (the sliver alone). v241's
observer change is cleared for this
fault — v240 is equally dead — and
Barney's Library chips are fine on v241.

### THE FIX

Keep the gate and the Library protection;
redefine the tested target as the sliver
PLUS a named, bounded margin, expressed
as constants INDEPENDENT of the sliver
constants (not derived from
PANCAKE_WIDTH_DP / PANCAKE_HEIGHT_DP —
the v240 test failed as a guard because
gate and test derived from the same
source and ratified each other):

- `PANCAKE_TAP_REACH_DP = 20f` — a press
  counts if it begins within 20dp of the
  screen edge (12dp of inward margin
  beyond the 8dp sliver).
- `PANCAKE_TAP_TARGET_HEIGHT_DP = 56f` —
  the target's vertical extent, centred
  on the sliver (8dp above and below
  its 40dp).
- New pure helpers `pancakeTapTargetLeftDp`
  / `pancakeTapTargetTopDp`; the gate's
  body is written against the target
  constants only.

The margin is a DELIBERATE, BOUNDED
EXCEPTION to "nothing invisible
consumes" (ruling 1B): an invisible pad
consumes again — this much and no more.
Its size is set by the chips constraint,
not by comfort: Sort's nearest point is
26dp from the screen edge (v240 audit;
re-grounded on this build's rig run at
26.2dp), so the 20dp reach keeps exactly
6dp of clearance — asserted
arithmetically in V242Test. Summon area
is now 20 × 56 = 1120dp². The strip box,
the sliver, the squash, the gestures and
the EdgePancake consultation are
unchanged; the v241 observer fix is
untouched.

### JVM GATE (commission gate a)

V242Test (6 tests, all passing): the
target constants as literals; the gate
executed exhaustively over the strip
against the intended target stated as
literals in the test (right island
x ∈ [16, 36), left x ∈ [0, 20),
y ∈ [8, 64)); boundary points just
inside/outside every edge, both islands;
the rig-measured summon points as JVM
twins (centre, −6dp, −12dp, +6dp below
the sliver's bottom — all consumed);
the chips-clearance arithmetic (reach
20 < Sort-nearest 26, clearance exactly
6dp, and Sort's nearest coordinate
executed across the target's whole
height — never consumed); and a source
pin that the shipped gate body uses the
target constants and does NOT reference
the sliver constants. V240Test's gate
tests (2), (4), (5) re-oracled to the
new target, with the failure mode
disclosed in its header — its expected
region is now derived from literals, not
from the production constants.

**Suite of record: 1220 run / 12
failures = the named baseline verbatim,
ZERO new** (JUnitCore harness via RunAll
from the laptop clone root over the
Gradle-compiled debug classes; 1220 =
v241's 1214 + V242Test's 6). The 12:
LogicTest.noUntranslatedTrKeysV60,
V136ExportTest
.sourceScanFindsNoUnclassifiedPrefKey,
V160Test.pairedDeviceLastVerifiedRoundTrip,
V163Test.visualWindowNeverTouchable,
V164Test.dotsWindowed, V164Test
.thresholdAndVersion, V166Test
.capsuleFullyOpaque, V168Test
.solidOpaqueEveryTheme, V170Test
.solidArgbEveryTheme, V177Test
.versionIs183, V178Test.versionIs184,
V179Test.versionIs185. Both
message-bearing failures read at seal:
LogicTest's untranslated list is the
standing set and contains NONE of this
build's strings (v242 adds no tr()
strings); V136's unclassified list is
exactly the baseline six keys
(batteryPromptAskedV219,
briefingDismissedDay, briefingShownDay,
capsuleBuiltVersionCode, categories,
slice) — v242 adds no pref keys.

DISCLOSED RE-ORACLES: the six standing
version pins (V223/V229/V234/V235/V236/
V237 `versionIs241` → `versionIs242`,
247 → 248) — and a SEVENTH the first
suite pass caught: V241Test
.chipsAreStockClickables carried its own
247 / 0.241.0 asserts outside the six
standing files. First of-record attempt
ran 1220 / 13 with exactly that one new
failure; the pin was re-oracled
(commit `4cb2f4e`, comment in the test)
and the of-record run above is the
result. The suite did its job; the miss
is recorded, not smoothed.

### RIG GATE (commission gate b) — RAN ON THE BUILT v242, ALL LEGS GREEN

placecard AVD (emulator-5554), the
sealed-candidate APK (SHA-256 below)
installed over v241; Fold class set for
the exercise (`wm size 1812x2176`,
`wm density 360` → 805×967dp, 2.25
px/dp); notification listener granted
(it remained from the conviction),
Boo(k) holding the HOME role, real
events live (capsule pill with 3 events
on Home). Every coordinate grounded
from the current screenshot before it
was tapped (sliver centre grounded at
(1803, 298)px — the conviction's own
figure; the Library chips grounded from
the UI dump: Edit [1484,154][1608,237],
Sort [1622,154][1753,237] — Sort's right
edge 59px = 26.2dp from the edge,
re-confirming the audit's 26dp):

Pancake legs (capsule pancaked on Home;
each tap followed by a screenshot
state-diff and visual grounding of the
returned pill):
- sliver centre (1803, 298): SUMMONS.
- −6dp inward (1789, 298): SUMMONS —
  dead on v240/v241, alive here.
- −12dp inward (1776, 298): SUMMONS.
- +6dp below the sliver's bottom edge
  (1803, 357): SUMMONS.

Library legs (launcher host, capsule
pancaked over the App Library — the
'Live Capsule' strip node present in
every dump, its band [1718,218][1812,380]
overlapping the chips' lower band):
- Tap at Sort's nearest coordinate
  (1753, 227 — 26dp from the edge, inside
  the strip's band): does NOT summon;
  the capsule stays pancaked and the
  Library is untouched by it (the press
  falls to the page).
- Sort tap at overlap height (1687, 227
  — Sort's centre-x, inside the strip
  band): the sort ribbon opens (Apps
  ✓ A–Z / Recent / Most used / Recently
  installed; Categories) — the tap
  reached the chip through the strip.
- Edit centre tap (1546, 195): edit
  mode — "✓ Done" and the reorder hint
  in the UI dump.

Rig state restored afterwards: edit
mode exited, `wm size/density reset`
(slab 1080×2400 @420 as found), app left
on Home, v242 installed. Evidence on
the laptop under `C:\Users\toth2\
rig242\` (t0–t11 screenshots + UI
dumps). One sequencing note, mine not
the build's: a BACK keyevent mid-run
exited the Library to Home once; the
Edit leg was re-run cleanly from a
fresh Library open — recorded here so
the evidence folder reads honestly.

### LINT

The seal build used the standing
exclusion set (-x lintVitalAnalyzeRelease
-x lintVitalReportRelease -x
lintVitalRelease) — the v239 disclosure
carried: lint crashes inside its own
analysis on an untouched file,
deterministic. Disclosed, not new.

### ARTEFACTS

**Sideload APK: `book-launcher-v242.apk`,
7,292,157 B, SHA-256
`4b7068d17fb5f0b97de210da92a172af7f0a7408107db24dd36662f473edada4`
— signer verified on the VM after
pull-back = the pinned sideload cert
`b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc`
(apksigner); vc248 / 0.242.0 (aapt).**
**AAB — route 3:** `:app:bundlePlayRelease`
on the laptop, UNSIGNED (unsigned bundle
7,451,646 B, SHA-256
`93cfc87ebf64885dc581da5ee4e7c02f9624aa3f308756054a57b72069944465`);
the VM signed it with the real upload
key via `jarsigner` (passwords via
environment only, never printed; the
keystore never left the VM). **Signed
AAB: `book-launcher-v242-play.aab`,
7,471,069 B, SHA-256
`bc8a5a2a0c0cec1bba447664f927831e7b714fd8c04b564d563e57f639262555`;
signer fingerprint printed from the
signed file (`keytool -printcert
-jarfile`) =
`7E:04:7E:DA:AF:EB:32:10:6C:D3:B9:D3:EB:23:28:1A:B9:B0:97:EC:5D:F2:70:7C:1E:1C:71:E3:83:14:0B:46`
— the upload key, exact; `jarsigner
-verify`: jar verified.** GitHub release
`v242` carries the APK + the signed AAB.
Play submission is Release's, under the
publish-all rule. Laptop: Gradle daemons
stopped at seal; **laptop work complete**
for this line (the running emulators
were left exactly as found — placecard's
size/density overrides were reset after
the rig gate; its notification-listener
grant for Boo(k) remains — rig fixture
state, as left by the conviction).
DEVICE VERDICT STILL OUTSTANDING:
Barney's phone — the pancake summon by
a real finger, and Edit/Sort with the
capsule pancaked, on v242. The rig gate
above is the emulator exercise of the
same paths, not a substitute for his
verdict.

### OWED RIG LEGS — STATUS

- v238 geofence-removal leg and the
  v238/v239 weather legs: NOT run in
  this session and NOT touched by this
  build — they remain outstanding,
  named, at the head of the rig queue,
  exactly as the v241 HANDOVER left
  them. Nothing in v242 touches those
  paths.
- S-ICON-CRASH: untouched, per the
  commission (its known trigger —
  install-over while Home is live — is
  noted, not this build's).

# Boo(k) Launcher handover - v241 (0.241.0 / 247)

## v241 — S-CAPSULE-OBSERVER: THE CAPSULE'S WATCHER HELD THE LIBRARY'S TAPS

**✅ SEALED — laptop + VM route 3, 1 Jan**
(Barney's re-granted laptop window to
1 Jan 23:00; suite, assemble and unsigned
bundle on the laptop clone — file-synced
from the VM tree at the v240 tip `452980b`,
core untouched at 0.20.0; AAB signed on
the VM via route 3, below). Baseline v240
tip `452980b`. ONE commissioned section:
S-CAPSULE-OBSERVER — the Library
header-band fault Barney reported on
v240 (Edit/Sort dead in the launcher host
with the capsule shown, in every morph
state; the taskbar host worked). **The
rig gate RAN this time, on the built
v241, before seal (below) — v240's
outstanding tap-map is subsumed by it.**

### THE BISECTION — THE CONVICTED NODE

The v240-era rig exercise had already
convicted the in-window island container
(MainActivity: composed only under
`prefs.islandOn && screen==Home &&
!pageEditing`) and acquitted the visible
capsule body, the EdgePancake strip, the
expanded catcher, the drag tracker, the
home gesture layers, FusedLibrarySearch
and every overlay window. This build's
work bisected INSIDE the container, on
the rig (placecard AVD, built v240, then
a bisect build of the same tree), in the
true fault configuration — island ON,
real notification events seeded (the
rig's notification-listener grant had to
be made first: without it no events, no
capsule, and the chips deceptively
"work"; an early arm run read exactly
that false-clean state and was discarded)
— capsule pancaked on the Library:

- arm 0 (all live): Edit tap DEAD.
- arm 3 (EdgePancake skipped): DEAD —
  the strip acquitted dynamically too.
- arm 1 (surface observer detached via
  suspendTouch): CURED ("✓ Done").
- arm 2 (CapsuleRoot children skipped,
  observer live but its bounds shrunk to
  the top padding): CURED.
- arm 6 (CapsuleRoot root wraps width —
  the observer's bounds shrink to the
  capsule's own width): CURED.

Instrumented run (DiagLog probes in
DuoChip's clickable and in the observer):
the observer logged the Edit tap's down
at the chip's exact coordinates
(x=555.0, y=383.0) and **no chip click
ever fired**. CONVICTED NODE: **the
CapsuleSurface touch-stream observer —
the `pointerInput` at CapsuleSurface.kt
(the surface root Box, ~line 166ff),
an Initial-pass `awaitEachGesture`
observer whose bounds follow CapsuleRoot:
full window width × the capsule band in
every non-expanded state.** It never
calls consume(); it starves the chips
anyway — its gesture coroutine holding
the Initial pass over the band means the
stock `clickable`'s Main-pass press
detector beneath it never completes.
That is why the death was band-scoped,
host-specific (the taskbar host composes
no island surface), island-on-specific,
and capsule-shown-specific (no capsule →
CapsuleRoot not composed → the observer
box is empty). The v222 comment's claim
("the observer never consumed anything,
so removing it changes nothing the user
can feel") was falsified by this
evidence and is corrected in the code.

### THE FIX (ruling 1B generalised)

The observer exists only to feed
`onTouchStreamActive`. The in-window
host's callback is a no-op by contract
(MainActivity LauncherCapsule:
`onTouchStreamActive = { }` — "no
geometry applier listens for touches");
the two overlay hosts consume the
stream (their MotionEngine gates on it,
IslandOverlay.kt onSurfaceTouchStream)
and their windows are capsule-sized —
which is why the fault never appeared
there. v241:

- CapsuleSurface.kt: new pure gate
  `capsuleObserverParticipates(
  hostConsumesTouchStream, suspendTouch)`
  = `hostConsumesTouchStream &&
  !suspendTouch`, with the conviction
  written into its doc; new param
  `hostConsumesTouchStream: Boolean =
  true`; the root Box attaches the
  observer only when the gate allows.
- MainActivity.kt: the in-window host
  passes `hostConsumesTouchStream =
  false` — in that host the surface now
  contributes NO hit-test node outside
  the capsule's own content.
- Untouched: CapsuleRoot's layout and
  sizing, the observer body itself
  (byte-identical where it runs), the
  expanded tap-outside catcher
  (expanded-only, separately gated),
  the squash, the summon, EdgePancake,
  DuoChip. No new pref keys, no new
  tr() strings, no new permissions.

### JVM GATE (commission gate a)

V241Test (5 tests): the gate's truth
table EXECUTED, including the recorded
fault configuration (home host, touch
live → observer must not participate)
and the overlay configuration (consuming
host, touch live → observer runs); the
v222 sheet-era detachment preserved in
both host kinds; source pins for the
wiring (surface gates on the gate; home
passes false; neither overlay call site
passes false; the observer body and the
catcher gate byte-identical). Disclosed
re-oracles: the six standing version
pins (V223/V229/V234/V235/V236/V237
`versionIs240` → `versionIs241`,
246 → 247) and V222Test.blockDGatePins
pin 3 (the observer's attach gate in
its generalised form; the protected
property — suspendTouch detaches the
observer in every host — is unchanged
and is now also executed by V241Test).

### SUITE OF RECORD

**1214 run / 12 failures = the named
baseline verbatim, ZERO new** (JUnitCore
harness via RunAll from the laptop clone
root over the Gradle-compiled debug
classes; 1214 = v240's 1209 + V241Test's
5, all passing). The 12: LogicTest
.noUntranslatedTrKeysV60, V136ExportTest
.sourceScanFindsNoUnclassifiedPrefKey,
V160Test.pairedDeviceLastVerifiedRoundTrip,
V163Test.visualWindowNeverTouchable,
V164Test.dotsWindowed, V164Test
.thresholdAndVersion, V166Test
.capsuleFullyOpaque, V168Test
.solidOpaqueEveryTheme, V170Test
.solidArgbEveryTheme, V177Test.versionIs183,
V178Test.versionIs184, V179Test
.versionIs185. Both message-bearing
failures read at seal: LogicTest's
untranslated list is the standing set
and contains NONE of this build's
strings (v241 adds no tr() strings);
V136's unclassified list is exactly the
baseline six keys (batteryPromptAskedV219,
briefingDismissedDay, briefingShownDay,
capsuleBuiltVersionCode, categories,
slice) — v241 adds no pref keys.
Environment note: the Gradle test
executor remains unusable for the suite
(its working directory breaks the
source scans, and on this VM the plugin
repositories do not resolve); the
JUnitCore harness is the suite of
record, as at v240. One harness trap
re-confirmed: the harness classpath's
runtime classes jar
(bundleDebugClassesToRuntimeJar) must
be rebuilt explicitly after a source
sync — a stale jar silently runs the
previous build's classes (it produced
seven phantom version failures on the
first pass here; all cleared once the
jar was rebuilt, before the of-record
run above).

### RIG GATE (commission gate b) — RAN ON THE BUILT v241

placecard AVD (emulator-5554), the
sealed-candidate APK (SHA-256 below)
installed over the bisect build, island
ON (default), real events seeded (the
capsule pill live on Home, 3 events).
In the launcher host, App Library:

- capsule PANCAKED: Edit centre tap →
  edit mode ("✓ Done" in the UI dump);
  Done tap exits cleanly.
- Sort tap → the sort ribbon opens
  (Apps ✓ A–Z / Recent / Most used;
  Categories ✓ Custom / A–Z / Recent —
  screenshot `v241-sort2.png` on the
  laptop).
- Sliver summon: tap on the pancake
  sliver → the capsule returns
  minimised on the Library.
- capsule MINIMISED: Edit centre tap →
  "✓ Done" again.
- Taskbar host (LibraryOverlayActivity):
  Edit centre tap → "✓ Done" (unchanged,
  as before the fault).
- Settled behaviours: the capsule
  expands on Home (stack renders, its
  own content answers — the For now
  card's "Why this?" expanded), and a
  tap outside the expanded stack
  retracts it to minimised (the
  acquitted catcher, byte-untouched).

Rig evidence on the laptop under
`C:\Users\toth2\v241-*.png` /
`v241-*.xml` and the bisect/diag
artefacts `b241-*` (incl. the DiagLog
extract `b241-diag-log.txt` carrying
the "B241 observer down x=555.0
y=383.0" line).

### OWED RIG LEGS — STATUS

- v240 tap-map: SUBSUMED by this
  build's rig A/B (same exercise,
  stronger: both morph states plus the
  summon and the taskbar host). Closed.
- v238 geofence-removal leg and the
  v238/v239 weather legs: NOT run in
  this session — the v241 conviction
  and seal took the rig time (the
  fault configuration itself needed
  the listener grant and two bisect
  builds). They remain outstanding,
  named, and are the rig queue's head
  for the next session; nothing in
  v241 touches those paths.

### LINT

The seal build used the standing
exclusion set (-x lintVitalAnalyzeRelease
-x lintVitalReportRelease -x
lintVitalRelease) — the v239 disclosure
carried: lint crashes inside its own
analysis on an untouched file,
deterministic. Disclosed, not new.

### ARTEFACTS

**Sideload APK: `book-launcher-v241.apk`,
7,292,157 B, SHA-256
`cc46e78e19b90a0c6f75f37506ad43fc92bba3be56d22d6906c7be11232cdbc2`
— signer verified on the VM after
pull-back = the pinned sideload cert
`b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc`
(apksigner); vc247 / 0.241.0 (aapt).**
**AAB — route 3:** `:app:bundlePlayRelease`
on the laptop, UNSIGNED (unsigned bundle
7,450,827 B, SHA-256
`04bec9b82e048141f443fa888ed55e5a9822ed5bd82bfa59b95c40102f58999f`);
the VM signed it with the real upload
key via `jarsigner` (passwords via
environment only, never printed; the
keystore never left the VM). **Signed
AAB: `book-launcher-v241-play.aab`,
7,470,246 B, SHA-256
`fed411c173c8472f2994bce79f7a19b1901a114fb1a130d8a66d66ea53cb9a9c`;
signer fingerprint printed from the
signed file (`keytool -printcert
-jarfile`) =
`7E:04:7E:DA:AF:EB:32:10:6C:D3:B9:D3:EB:23:28:1A:B9:B0:97:EC:5D:F2:70:7C:1E:1C:71:E3:83:14:0B:46`
— the upload key, exact; `jarsigner
-verify`: jar verified.** GitHub release
`v241` carries the APK + the signed AAB.
Play submission is Release's, under the
publish-all rule. Laptop: Gradle daemons
stopped at seal; **laptop work complete**
for this line (the running emulators
were left exactly as found — they belong
to other sessions; placecard's clock was
set to 03:30 during the conviction and
its notification-listener grant for
Boo(k) remains — rig fixture state,
noted for the next session). DEVICE
VERDICT STILL OUTSTANDING: Barney's
phone — Edit/Sort on the Library with
the capsule shown, on v241. That is
the proof this line still needs; the
rig A/B above is the emulator exercise
of the same path, not a substitute for
his verdict.

# Boo(k) Launcher handover - v240 (0.240.0 / 246)

## v240 — S-PANCAKE-STRIP: NOTHING INVISIBLE MAY CONSUME A TAP

**✅ SEALED — laptop + VM route 3, 1 Jan**
(Barney's re-granted laptop window to
1 Jan 23:00; suite, assemble and unsigned
bundle on the laptop clone — file-synced
from the VM tree at the v239 tip `3115c4c`,
core untouched at 0.20.0; AAB signed on
the VM via route 3, below). Baseline v239
tip `3115c4c`; v240 build commit `b7d17fb`
on `v202`, pushed. ONE commissioned
section: S-PANCAKE-STRIP (Barney's ruling
1B, on the department's recommendation,
1 Jan 02:05). **Named outstanding, not
smoothed over: this build's RIG GATE — the
tap-map — did NOT run. The AVD slot is
HQ-coordinated (the v238 and v239 rig legs
queue in the same slot family) and no slot
was had before seal; the exact exercise is
written out below. The JVM gate executes
the real gate function over the strip's
whole area and the audit's convicted
coordinates; Barney's phone verdict on
Edit/Sort under a pancaked capsule is the
device proof the fix then still needs.**

### S-PANCAKE-STRIP — THE INVISIBLE PAD (ruling 1B)

The defect, convicted by audit with bounds
evidence: `EdgePancake`'s touch strip is
36×72dp (`PANCAKE_TAP_HEIGHT_DP` = 72) while
the visible sliver is 8×40dp
(`PANCAKE_WIDTH_DP` × `PANCAKE_HEIGHT_DP`) —
the v81 shortening shrank the sliver, never
the strip. The strip's `pointerInput`
consumed every press in Initial pass, so
the invisible pad around the sliver (28dp
wider, 16dp above and below) ate taps meant
for the page beneath: on the Library it
covered Sort's dock-side end and the chips'
lower band, and Edit/Sort read as dead on
Barney's phone with the capsule pancaked
(v239).

THE FIX (1B exactly — 1A, shrinking the
whole strip, was NOT taken): the strip box,
the layout, the exclusion rects and the
squash motion are all untouched. HomeData
gains the pure geometry — `PANCAKE_STRIP_
WIDTH_DP` (36, now the named constant the
transition and EdgePancake both size from),
`pancakeSliverLeftDp` / `pancakeSliverTopDp`
(the sliver's seat: edge-aligned, centred)
— and the pure gate `pancakeConsumesPress
(xDp, yDp, islandLeft)`, true exactly on the
sliver's own bounds. EdgePancake's ONE
gesture owner consults the gate on the DOWN
position (strip-box dp) and returns out of
the gesture WITHOUT consuming when the
press begins off the sliver: the press
falls through to the page untouched. From
an on-sliver press, the settled gestures
run exactly as before — tap / inward swipe
summon, long-press choice — and the
minimal↔pancake squash (Barney's gold
baseline) is not touched in any particular:
same sliver, same motion, same feel. The
TalkBack button semantics are unchanged
(semantics never carried touch area).

V240Test (6 tests, all passing) EXECUTES
the gate, not just the source: (1) the
fault's dimensions on record (36×72 strip,
8×40 sliver, 28dp + 32dp of invisible pad);
(2) an exhaustive half-dp grid over the
whole strip box, both islands — the gate
admits a press exactly on the sliver
rectangle derived independently from the
settled constants, so the consuming region
cannot silently drift from the visible
sliver in either direction ever again;
(3) the audit's overlap arithmetic as the
regression case — `capsuleTopOffsetDp
(null, 804f)` = 40.8, strip band
[26.8, 98.8] vs header row [16, 54],
overlap ≥ 25dp, and overlap > 0 for every
legal capsule top ≤ 58 (the strip still
overlaps the row; it consumes nothing
there now); (4) the chips' convicted
coordinates are NOT consumed (Sort's
in-strip tap point at strip-local (5, 8),
the side pad at chip height, the pads
above/below the sliver, left-island
mirrors); (5) on-sliver presses ARE
consumed and the settled gesture chain
still resolves (tap → Summon, inward
swipe → Summon, long-press → Dismiss);
(6) a source pin: EdgePancake consults
`pancakeConsumesPress` before its first
`down.consume()`, with the fall-through
early return between them, and sizes its
box from the named constant.

### THE RIG GATE — TAP-MAP, OUTSTANDING (exact exercise)

On the placecard AVD (built v240/vc246),
in the HQ-coordinated slot alongside the
v238/v239 legs: bottom-dock layout; put
the capsule into the pancaked-on-Library
state (a live notification event or a For
now pick showing, Library open — the gate
at MainActivity.kt:4676–4690 pancakes it);
screenshot and record the sliver's pixel
bounds. Grid of `adb shell input tap`
points over the header row: x at 10dp
steps from the dock-side edge (10…160dp
from the edge, converted via `wm density`),
y at the chips' vertical centre and
±10dp; after each tap read the UI dump —
Sort success = the sort ribbon appears,
Edit success = the chip becomes "Done";
reset between taps. PASS signature (the
conviction signature reversed): EVERY
grid point reaches the chips — no dead
zone anywhere in the old strip's footprint
— and a tap on the sliver itself still
summons the capsule. Until this runs, the
fix is JVM-proven only, and is reported
that way.

### SUITE OF RECORD

**1209 run / 12 failures = the named
baseline verbatim, ZERO new** (JUnitCore
harness via RunAll from the laptop clone
root over the Gradle-compiled debug
classes; 1209 = v239's 1203 + V240Test's
6, all passing). The 12: LogicTest
.noUntranslatedTrKeysV60, V136ExportTest
.sourceScanFindsNoUnclassifiedPrefKey,
V160Test.pairedDeviceLastVerifiedRoundTrip,
V163Test.visualWindowNeverTouchable,
V164Test.dotsWindowed, V164Test
.thresholdAndVersion, V166Test
.capsuleFullyOpaque, V168Test
.solidOpaqueEveryTheme, V170Test
.solidArgbEveryTheme, V177Test.versionIs183,
V178Test.versionIs184, V179Test
.versionIs185. Both message-bearing
failures read at seal: LogicTest's
untranslated list is the standing set
(IntentUi/MainActivity/ThemeChooser
strings from earlier versions) and
contains NONE of this build's — v240 adds
no tr() strings at all; V136's
unclassified list is exactly the baseline
six keys (batteryPromptAskedV219,
briefingDismissedDay, briefingShownDay,
capsuleBuiltVersionCode, categories,
slice) — v240 adds no pref keys.
Disclosed re-oracles: the six standing
version pins (V223/V229/V234/V235/V236/
V237 `versionIs239` → `versionIs240`,
245 → 246, same precedent). Search press
gate + DiagLog instruments untouched and
pinned as before. S-ICON-CRASH: untouched,
per standing commission.

### LINT — THE v239 DISCLOSURE, CARRIED

Stated plainly: `:app:assembleRelease`
ran with the standing exclusion
`-x lintVitalAnalyzeRelease` (the VM
line's long-standing practice, and the
task whose lint-internal crash v239
disclosed); `lintVitalRelease` itself and
its report task RAN in the graph and
passed. The `:app:bundlePlayRelease`
graph scheduled no lint analyze task at
all, so `lintVitalAnalyzePlayRelease`
neither ran nor needed excluding. The
v239 crash (lint's own analysis dying on
an untouched file) therefore did not
recur in this seal — because the analyze
tasks were not in either graph, NOT
because lint was fixed; restoring the
analyze pass remains a toolchain/lint
reconciliation, as v239 named it.

### ARTEFACTS

**APK:** `book-launcher-v240.apk`
(7,292,157 B) SHA-256
`d7de765da4908e7d2c7910512ef66e9d4b0b9d6e5e0da63b3d91b6cf5eaf7d2d`
— signer verified on the VM after
pull-back = the pinned sideload cert
`b0421d87…25abc` (apksigner); vc246 /
0.240.0 (aapt2).
**AAB — route 3:** `:app:bundlePlayRelease`
on the laptop, UNSIGNED (unsigned bundle
7,450,105 B, SHA-256
`a5d4a5079950cb148ebb423645b266f341d420e9fa6a7e97fe509f9f41a9fe3a`);
the VM signed it with the real upload
key via `jarsigner` (passwords via
environment only, never printed; the
keystore never left the VM). **Signed
AAB: `book-launcher-v240-play.aab`,
7,469,531 B, SHA-256
`6bb82e1251f6d07ac63a36bacf931028113ad7ff146e28190b8bb7aaafe7a77f`;
signer fingerprint printed from the
signed file (`keytool -printcert
-jarfile`) =
`7E:04:7E:DA:AF:EB:32:10:6C:D3:B9:D3:EB:23:28:1A:B9:B0:97:EC:5D:F2:70:7C:1E:1C:71:E3:83:14:0B:46`
— the upload key, exact; `jarsigner
-verify`: jar verified.** GitHub release
`v240` carries the APK + the signed AAB.
Play submission is Release's, under the
publish-all rule. Laptop: Gradle daemons
stopped at seal (`gradle --stop` in the
build script); **laptop work complete**
for this line (the running emulators were
left exactly as found — they belong to
other sessions; the tap-map above and
the v238/v239 rig legs all await the
HQ-coordinated slot).

# Boo(k) Launcher handover - v239 (0.239.0 / 245)

## v239 — THE WEATHER CARD (U5) · ONE WEATHER ENGINE (GLANCE MIGRATED)

**✅ SEALED — laptop + VM route 3, 1 Jan**
(Barney's re-granted laptop window to
1 Jan 23:00; suite, assemble and unsigned
bundle on the laptop clone — file-synced
from the VM tree at the v238 tip `62bd4f3`,
core untouched at 0.20.0; AAB signed on
the VM via route 3, below). Baseline v238
tip `62bd4f3`; v239 commit `8f509d5`
on `v202`, pushed. Two commissioned sections:
S-WEATHER-CARD (U5, lead) and
S-GLANCE-MIGRATION (folded under the
escape hatch — it integrated cleanly, so
the hatch was not needed and no part of
it leads v240). **Named outstanding, not
smoothed over: the rig/render legs for
both sections did NOT run — the placecard
AVD is under other sessions on this
window and AVD contention is
HQ-coordinated; the exact exercises are
written out below for the coordinated
slot, where they ride alongside v238's
still-owed leg (which this build does
not cancel). The JVM gates for both
sections are green and execute the real
paths (plan, model, derivation, source
pins); Barney's phone verdict on the
card and the migrated glance line is the
device proof they then still need.**

### S-WEATHER-CARD (U5) — THE FORECAST JOINS FOR NOW (lead)

The v238 adapter's outlook is now a card
in the For now footer, a first-class type
in the plan registry: `CapsuleCardType
.WEATHER`, appended after MORNING_BRIEFING
so every existing type keeps its ordinal
(the plan's deterministic tie-break never
moves under the existing cards).

THE TERMS (the commission's, exactly):
the card renders only under the adapter's
own terms. `capsuleCardCandidates` gains
a defaulted `weatherOn` input fed by
`WeatherForNowState.candidateOn` =
`weatherCardCandidateOn(enabled, hidden)`:
the v238 toggle as the probe last saw it,
minus the card's ✕. Toggle OFF → no
candidate → no card, and the probe never
consults the fetch plan → no fetch,
structurally, the same shape as the
adapter itself. The ✕ is an in-memory,
process-lifetime dismissal (the
`CapsuleIntentState.dismissedPkg` shape)
— it authors no feedback record and no
persisted veto; the standing control is
the Settings toggle, and the card says
nothing that pretends otherwise.

THE STATE: `WeatherForNowState`
(WeatherAdapter.kt) is probed by
`CapsuleIntentProbe` on the same beat as
the other producers (the
MorningBriefingState shape): the probe
keys now include `prefs.weatherEnabled`;
the refresh reads the adapter store and,
only when the toggle is on AND a place
is chosen, consults the core plan via
`weatherConsultAndFetch` — read-at-use at
the capsule's surface, the plan's own
cadence (3h interval, failure floor,
first-use-of-day) governing whether a
fetch actually happens, exactly as on
the settings page. The intent-engine-off
branch of the probe clears the state with
the others. An in-flight guard keeps the
two probe hosts (home + overlay) from
consulting concurrently.

THE BODY: `WeatherForNowCard` in
WeatherAdapter.kt, in the family's card
shape — CapsuleSolidSurface (§74 shell,
solid, no transparency), RoundedCorner
Shape(24.dp), BookAiPurple 1.5dp border,
sparkle header "For now · Weather", ✕ —
rendering the pure `weatherCardModel`'s
verdict and nothing else:

- OUTLOOK: the place line (the chosen
  name, or "This device's location"),
  condition + temperature, feels-like and
  the day's range, the precip window when
  the core derives one, the fetched-at
  line with its stale marker, and
  `WEATHER_ATTRIBUTION_LINE` directly
  under the outlook — the same-build
  attribution rule, met where the data
  shows, as on the settings surface.
- NO_PLACE (weather on, neither route
  taken): "No place chosen — choose one
  in Settings › Intent Engine, and the
  forecast will show here." The honest
  empty state; the model populates NO
  weather field in this state, so no
  outlook can be rendered from it by
  mistake.
- NO_FORECAST (place chosen, nothing
  servable — never fetched, failed, or
  aged past the core's 24h serving limit;
  `weatherOutlook`'s null is the verdict):
  the place line + "No forecast yet — it
  is fetched while the capsule is open,
  and a failed fetch never retries in a
  loop."

Numbers and the condition CLASS cross
the model boundary; text is formatted
and translated at render (the v60
lesson). Both new strings carry HU.
Relevance: the fixed `WEATHER_RELEVANCE`
0.6 with floor 0.5 — a standing opt-in's
gate number, not a score (the
BRIEFING_RELEVANCE shape): under a place
trigger's hard 1.0 and the briefing's
0.85, over a merely-likely app pick.

NOT in this section, named: the
minimised intent pill is unchanged —
weather alone does not raise the pill
(it has no pill face; the card appears
whenever the capsule is expanded, like
the footer's other types in the stack).
The fuller U5 sketch in the v238
handover (weather composed over the
calendar / "heading out" fact) remains
a sketch, not a silent promise: this
build lands the commissioned card —
the outlook, under the adapter's terms.

TESTS (V239Test, executing): the gate's
four combinations; the plan with the
toggle off (WEATHER absent whatever else
is live) and on (exactly one WEATHER at
0.6, ordered WALLET_MOMENT > WEATHER >
FOR_NOW against a 1.0 trigger and a 0.3
pick); the model in all three states
from V238Test's fixture forecast (named
place "Poole, United Kingdom", CLOUD,
9.0°/7.0°, no precip window claimed at
10%, fetched-at carried, not stale);
the aged-cache NO_FORECAST at +25h;
source pins (the card's gates, the
attribution render, the footer branch,
the plan's candidateOn feed).

RIG LEG — OUTSTANDING (the exercise,
for the coordinated slot): install v239
over the rig's v238; in Settings ›
Intent Engine turn weather ON and choose
"Poole" by name; expand the capsule: the
footer cycles to the Weather card
(dots/swipe) showing the outlook with
the attribution line under it; ✕ hides
it for the process; toggle weather OFF
in Settings → the card is gone from the
plan. Clear the place (Change → leave
unset) with the toggle on → the card
shows the NO_PLACE words and no outlook.
Barney's phone: the same, plus the
device-location route and HU rendering.

### S-GLANCE-MIGRATION — ONE WEATHER ENGINE (folded, clean)

The legacy glance weather (Glance.kt,
v23–v194: its own hand-built Open-Meteo
URL carrying PRECISE coordinates, a
private WMO→label table, a JSONObject
parse, a baked glyph/label/temp cache)
now runs on WeatherCore, and the legacy
fetch path is REMOVED, not dual-run:

- THE DOOR: a fix reaches a request only
  through the core's `weatherCell` —
  rounded to the 0.1° cell at the door,
  never stored, never sent. With no fix,
  the fallback place is the cached
  forecast's own cell (the pre-v239
  fallback read the persisted precise
  pair; that store no longer exists).
- THE REQUEST: the core's pinned
  `weatherForecastRequest(cell)` — its
  URL shape and its User-Agent
  ("BookIntent"; the glance's own
  "BooKLauncher/0.12 (Android)" is gone).
- THE PARSE: the core's fail-closed
  `parseWeatherForecast` — a refused
  response is a failed fetch (the 60s
  backoff), never a partial line.
- THE LINE: `glanceWeatherInfoFrom
  Observation(obs)` derives the glance's
  WeatherInfo from the SAME observation
  the adapter serves: temp = the
  observation's current temperature,
  rounded as the glance always rounded;
  label = the family's
  `weatherConditionLabel` vocabulary;
  glyph = `glanceWeatherGlyph`, the
  glance's DuoGlyph names keyed by the
  core's classes. The legacy table is
  deleted — and with it its "Clear"
  label, which collided with the
  dictionary's clear/delete verb (the
  v238 note said the glance's table was
  not the adapter's to fix; the
  migration is the fixing occasion —
  the clock line now reads "Clear sky",
  the family's words).
- THE CACHE: the core's form — the raw
  response + its cell text + fetched-at
  (`weatherCoreJson` / `weatherCoreCell`
  / `weatherCoreFetchedAt` in the same
  `weather_cache` prefs), re-parsed
  fail-closed on every load through the
  adapter's `weatherCacheFromParts`. The
  migrated load DELETES the legacy keys
  on sight (baked glyph/label/temp +
  the precise `weatherLat`/`weatherLon`
  floats): deleted, not rounded-and-kept,
  and the baked line is dropped rather
  than shown as core weather it never
  was — the next fetch re-derives
  everything through the core. The
  weather tap's link now builds from the
  cell centre (WeatherCache.latitude/
  longitude hold tenths/10.0, the only
  coordinates the object holds).
- WHAT STAYS THE GLANCE'S OWN: the
  `showWeather` toggle, the coarse-
  permission flow (incl. the v148
  last-known → timed-current ladder and
  the bounded retry loop), and the
  cadence — 30-min freshness, 60s
  failure backoff, tap-to-retry. That is
  presentation policy, not engine; the
  core plan remains the ADAPTER source's
  policy (its toggle, its place), and
  this section does not merge the two
  toggles or the two places. The morning
  briefing's weather line rides the same
  derivation unchanged (it always read
  the glance cache via
  `glanceWeatherInfo`).

KEYS: +3 DEVICE (DEVICE 93→96, KNOWN
242→245; V136ExportTest re-oracled with
the trail). The six legacy keys STAY
classified — the migrated load still
names them to delete them, and the V136
source scan reads `.remove("…")` /
`.contains("…")` literals; their
unclassified list at seal is still
exactly the baseline six (verified
below).

TESTS (V239Test, executing): parity —
from the fixture forecast, the glance
info's temp equals the adapter
outlook's rounded current temperature
and its label equals
`weatherConditionLabel(outlook
.currentCondition)` ("Cloudy", glyph
"cloud", temp 9); the glyph map for all
seven classes; source pins (the core
request/parse/door present; the
hand-built forecast URL, the JSONObject
import + parse, the private table, and
the precise-coordinate putFloat writes
all absent).

RIG LEG — OUTSTANDING (same slot): on
the rig's v238 glance (legacy store
present), install v239 over it: the
legacy keys are gone from
`weather_cache` after first load; the
clock line re-derives through the core
on its next fetch and reads the
family's label; with the adapter's
place set to the same cell, the glance
line and the Settings outlook agree.

### DISCLOSED RE-ORACLES

The six standing versionCode pins
(V223/V229/V234/V235/V236/V237
`versionIs238` → `versionIs239`, 244 →
245) — including the changelog-head
version/code asserts four of them carry
("0.238.0" → "0.239.0", 244 → 245),
which the first suite pass caught still
pointing at v238 (the pins did their
job; the re-oracle now covers both
asserts in each file). V136ExportTest
counts for the glance keys (above).

### LINT DISCLOSURE

`lintVitalAnalyzeRelease` and
`lintVitalAnalyzePlayRelease` were
EXCLUDED from the seal build
(`-x lintVitalAnalyzeRelease
-x lintVitalAnalyzePlayRelease`).
lintVital crashes inside lint's own
analysis — "Unexpected failure during
lint analysis of Accessibility.kt (this
is a bug in lint or one of the
libraries it depends on) … Found class
org.jetbrains.kotlin.analysis.api
.resolution.KaCallableMemberCall, but
interface was expected" — on a file
this build does not touch,
deterministically across three runs
including one after a full daemon
restart. v238's seal did not hit it
(its analysis was evidently still
cached); v239's source changes forced
the re-analysis that trips the lint/
Kotlin-analysis binary mismatch in
this toolchain. The lost check is
lint's fatal-error pass only; the
compile (debug + release + unit-test)
and the suite of record are green.
Named here, not hidden: if HQ wants
the pass back before submission, the
route is a toolchain/lint version
reconciliation, not a code change in
this build.

### SUITE OF RECORD

**1203 run / 12 failures = the named
baseline verbatim, ZERO new** (JUnitCore
harness from the laptop clone root over
the Gradle-compiled debug classes;
1203 = v238's 1193 + V239Test's 10, all
passing). The 12: LogicTest
.noUntranslatedTrKeysV60,
V136ExportTest
.sourceScanFindsNoUnclassifiedPrefKey,
V160Test.pairedDeviceLastVerifiedRoundTrip,
V163Test.visualWindowNeverTouchable,
V164Test.dotsWindowed,
V164Test.thresholdAndVersion,
V166Test.capsuleFullyOpaque,
V168Test.solidOpaqueEveryTheme,
V170Test.solidArgbEveryTheme,
V177Test.versionIs183,
V178Test.versionIs184,
V179Test.versionIs185. Both
message-bearing failures read at seal:
LogicTest's untranslated list contains
NONE of this build's new strings (the
two card strings carry HU; the glance
labels reuse existing keys); V136's
unclassified list is exactly the
baseline six keys (none of them the
glance's — the new core-form keys are
classified, the legacy six stay
classified). ENVIRONMENT NOTE for the
next builder: after an scp file-sync
into the laptop clone, run
`:app:bundleDebugClassesToRuntimeJar`
explicitly before the harness — the
harness classpath reads the runtime
classes JAR, and neither compileDebug
Kotlin nor assembleDebug refreshes it
(the first v239 suite pass linked
against the v238 jar and failed 24
tests with NoSuchMethodError before
the cause was read; the jar is a
test-graph task). Also: Gradle inlines
CURRENT_VERSION_CODE into test classes
at compile time — after a version bump,
delete `app/build/tmp/kotlin-classes/
debugUnitTest` and recompile the test
source set whole, or the pin tests keep
the old constant.

### ARTEFACTS

**APK:** `book-launcher-v239.apk`
(7,292,157 B) SHA-256
`a7a383e92e8ef11a4488675927f96a2aafd32b0c85d14a43f924f8e267586df8` — signer
verified on the VM after pull-back =
the pinned sideload cert
`b0421d87…25abc` (apksigner); vc245 /
0.239.0 (aapt2).
**AAB — route 3:** `:app:bundlePlayRelease`
on the laptop, UNSIGNED (unsigned bundle
7,449,045 B, SHA-256
`d4ca35b98a4a65bf9e6b3c5b35d1b5c9c3afba227f6aec867f71720722f75192`);
the VM signed it with the real upload
key via `jarsigner` (passwords via
environment only, never printed; the
keystore never left the VM). **Signed
AAB: `book-launcher-v239-play.aab`,
7,468,453 B, SHA-256
`8dd19c63bf9bebda4372425022f5f7cc919f64141ffcdc18a5cb841c2a1ea850`;
signer fingerprint printed from the
signed file:
`7E:04:7E:DA:AF:EB:32:10:6C:D3:B9:D3:EB:23:28:1A:B9:B0:97:EC:5D:F2:70:7C:1E:1C:71:E3:83:14:0B:46`
— the upload key, exact.**
GitHub release `v239` carries the APK +
the signed AAB. Play submission is
Release's, under the publish-all rule.
S-ICON-CRASH: untouched, per standing
commission (audit unconvicted; no change
ships for it). Laptop: Gradle daemons
stopped at seal; **laptop work complete**
for this line (the running emulators
were left exactly as found — they belong
to other sessions; the v238 rig leg and
this build's two rig legs all await the
HQ-coordinated slot).

# Boo(k) Launcher handover - v238 (0.238.0 / 244)

## v238 — GEO-REMOVE FIXED AT THE CONSTRUCTION · CORE 0.20.0 · THE WEATHER ADAPTER

**✅ SEALED — laptop + VM route 3, 31 Dec**
(Barney's laptop window; suite, assemble
and unsigned bundle on the laptop clone —
pulled to commit `69491fc`, core tar-synced
at 0.20.0; AAB signed on the VM via
route 3, below). Baseline v237 tip
`f7e7e35`; v238 commit `69491fc` on `v202`,
pushed. Three commissioned sections:
S-GEO-REMOVE (lead), S-CORE-0200,
S-WEATHER-ADAPTER (folded — it integrated
cleanly). **One leg is OUTSTANDING, named
here rather than smoothed over: the
S-GEO-REMOVE rig exercise (and the weather
adapter's rig proof with it) did NOT run —
the placecard AVD was live under another
session when this build sealed, and the
slot is HQ-coordinated; the exact exercise
is written out in the S-GEO-REMOVE section
for the next slot. The JVM gate for the
fix (executing construction/identity tests)
is green; the platform-behaviour leg stays
owed, and the at-Tesco arrival proof on
Barney's phone remains the device verdict
it always was (arrival is rig-unverifiable
by platform construction — registration
and removal are not).**

### S-GEO-REMOVE — THE REMOVAL THAT THREW (lead)

The v237 combined rig session convicted it:
with desired=0 against 4 persisted place
cards, every geofence REMOVAL threw
`IllegalArgumentException` (the S-PERF-4
reconcile lines showed removes=4,
adds/removes ok=false, and the persisted
set stayed 4). Root cause, read from the
code: the reconcile remove branch built
its lookup PendingIntent with
`FLAG_NO_CREATE` ALONE. On Android S+ the
mutability requirement applies to the
creation call itself, NO_CREATE lookups
included — a lookup carrying neither
FLAG_MUTABLE nor FLAG_IMMUTABLE throws
before it can find anything. So on S+
every remove threw, the catch logged the
failure, and the persisted set never
followed desired to 0 — while the UI had
already told the user the place was gone.
`unregisterAll` carried the identical
construction (same conviction by code;
not separately exercised on the rig).

THE FIX: both remove sites — and the
registration — now build through pure
helpers in PlaceCardGeofence.kt:
`placeCardTriggerRequestCode(recordId)` =
`recordId.hashCode()` (the derivation the
shipped registrations already used, so
alerts registered by earlier builds are
found by this build's removes),
`placeCardRegistrationFlags()` =
`FLAG_UPDATE_CURRENT | FLAG_MUTABLE` (the
v236 construction, unchanged), and
`placeCardRemovalFlags()` =
`FLAG_NO_CREATE | FLAG_MUTABLE`. The
misleading v236 comment ("identity is
flag-independent — the lookup takes
FLAG_NO_CREATE alone") is corrected in
place; it was true of identity and false
of the call.

THE IDENTITY ARGUMENT (why FLAG_MUTABLE,
not FLAG_IMMUTABLE): registration's intent
= explicit component
`PlaceCardTriggerReceiver`, action
`ACTION_TRIGGER`, requestCode
`recordId.hashCode()`, flags
`FLAG_UPDATE_CURRENT | FLAG_MUTABLE`. The
remove lookup matches on
component/action/requestCode; its intent
differs from the registration's only by
the absent `placeId` extra, and extras
are not part of identity
(`Intent.filterEquals`: component /
action / data / type / categories +
requestCode). Matching the creation
mutability retrieves the same record
under both identity theories. An
immutable lookup risks a null result
under the second theory — and the remove
code treats null as "removed", which
would silently drop the id from the
persisted set while the platform alert
stays live: the exact silent-failure
shape this fix exists to kill.
FLAG_NO_CREATE stays, so an absent alert
mints nothing; UPDATE_CURRENT /
CANCEL_CURRENT stay off the remove side,
so the lookup can never rewrite or
cancel-and-recreate the record it is
looking for.

TESTS (V238Test, executing): the removal
flags carry NO_CREATE; UPDATE_CURRENT and
CANCEL_CURRENT are absent from them; the
mutability bit of the removal flags
equals the registration construction's
(and is MUTABLE); the requestCode
derivation is the one helper on both
sides; and a source pin proves both
remove sites + triggerIntent build
through the helpers, with no inline
NO_CREATE call or inline hashCode
derivation surviving anywhere in the
file.

RIG LEG — OUTSTANDING (the exercise, for
the coordinated slot): install v238 over
the rig's v237; seed/open Place cards
with the seeded places persisted
(desired=4); revoke the fine-location
permission (`pm revoke
com.walhsys.foldduo
android.permission.ACCESS_FINE_LOCATION`)
so desired drops to 0; drive a reconcile
(Launcher cold start); the verdict lines:
DiagLog `placecard-reconcile` shows
removes succeeding with ok=true,
`dumpsys location` shows the
geofence alerts gone, and the persisted
set reads 0. The weather adapter's rig
proof rides the same slot (below).

### S-CORE-0200 — BOOKCORE 0.19.0 + 0.20.0, ADOPTED AS ONE

Verified by MY measurement against the
final freeze record
(`shared-core/scratch-0200-final-md5.txt`),
not by Engine's handover: all 27 vector
files md5-match the record (27 OK, 0
mismatches — the set includes the new
`weather-vectors.txt`, 191 lines, 183
expected outputs); the dist jar SHA-256
is `a8aa734591ad6f9678427ea8be20ef30942babae4cce18d261da1c349f6abf97`
on both `kotlin/dist/bookcore.jar` and
`dist-archive/bookcore-0.20.0.jar`,
matching the record; `BookCore.VERSION`
reads `"0.20.0"`. The weather module joins
the app's source sets as the seventh
module (app/build.gradle.kts) — the app
now compiles WeatherCore from source like
every other brick.

DISCLOSED RE-ORACLES: the core-version
pins were TEN, not the two the commission
named — every standing `BookCore.VERSION
== "0.18.1"` assert moved to `"0.20.0"`
(V196Test, V215Test, V224Test, V225Test,
V226Test, V227Test, V228Test, V234Test,
V235Test; the renamed ones renamed
honestly to `coreVersionIs0200`).
Historical "0.18.1" strings remaining in
test files are comments recording what
those builds shipped — kept deliberately.
The six standing versionCode pins
(V223/V229/V234/V235/V236/V237
`versionIs237` → `versionIs238`, 243 →
244) re-oracled by the standing
precedent. V136ExportTest counts
re-oracled for S-WEATHER-ADAPTER's keys
(below).

### S-WEATHER-ADAPTER — WEATHERCORE GETS ITS HOST (folded)

The Launcher is WeatherCore's host app;
the adapter (new file WeatherAdapter.kt)
lands the four commissioned obligations
in the family's settled shapes:

- **Disclosure**: rendered in Settings ›
  Intent Engine › "For now & learning",
  directly under IntentEngineSettings —
  the core's pinned lines
  (WEATHER_DISCLOSURE_OFF_LINE +
  WEATHER_DISCLOSURE_FETCH_LINE, each
  translated separately so the dictionary
  keys stay exact; HU filled for every
  new string in this section). While off,
  the full drafted line renders; while
  on, the fetch facts that now apply.
- **Toggle**: `Prefs.weatherEnabled`
  (key `"weatherEnabled"` = the core's
  WEATHER_ENABLED_KEY, default `false` =
  WEATHER_SOURCE_DEFAULT_ENABLED — the
  literal pair is pinned against the core
  constants by V238Test). OFF is a hard
  term: with the toggle off, no plan can
  request a fetch, structurally.
- **Place routes, in the core's order**:
  (a) the NAMED PLACE first — a text field
  + the core's pinned geocoding request;
  the match comes back already rounded to
  a 0.1° cell inside the core's parse.
  (b) DEVICE LOCATION second, as a further
  separate ask inside the same flow —
  coarse permission requested in context
  at that moment (the manifest already
  carries it for PlaceCard), last-known
  position only, rounded through the
  core's `weatherCell` door before it is
  stored or sent. The two routes are
  never bundled, and weather's coarse ask
  is never PlaceCard's fine ask.
- **Attribution**: `WEATHER_ATTRIBUTION_LINE`
  ("Weather data by Open-Meteo.com")
  renders directly under the outlook —
  the only surface this build displays
  weather data on, so the same-build
  attribution rule is met where the data
  shows.
- The fetch itself is the core's plan,
  consulted at surface-build time
  (read-at-use — no scheduling exists):
  `planWeatherFetch` decides, the adapter
  executes a Fetch over HttpURLConnection
  with the core's pinned User-Agent, and
  every attempt's outcome is recorded for
  the plan's failure floor. The cache
  (own SharedPreferences file
  `weather_core`) stores the raw response
  + its cell + fetch time and re-parses
  through the core's fail-closed parser
  on every read — a tampered or
  wrong-cell cache reads as no cache
  (pinned by V238Test, incl. a
  body-tamper case in the V157 shape).
- **Backup/sync classification**: all ten
  new keys (the toggle + the adapter
  store's nine) are DEVICE in Backup.kt —
  the forecast is device-local derived
  context with no sync record form, and
  the opt-in follows the syncPlaceCardEnabled
  precedent. Counts: DEVICE 83→93, KNOWN
  232→242 (V136ExportTest re-oracled; its
  baseline failure message verified at
  seal — still exactly the baseline six
  keys, none of them new).
- **Wipe reachability** (§7 item 5): the
  cached forecast + attempt state clear
  with the learned category in
  `applyWipeLocally`; the received-epoch
  path clears a cache only when it was
  fetched at or before the epoch's stamp;
  level 3 clears the adapter's whole
  store, the place included, in both
  paths. The place and the toggle are
  the user's own choices and survive a
  learning wipe.

NAMED SCOPE CALLS (the consolidation
escape hatch, used openly): **U5 — the
For now weather card — is NOT in this
build.** The commissioned adapter
obligations (disclosure, attribution,
route order, toggle) are landed and
testable; the card composes weather over
the calendar / PlaceCard "heading out"
fact inside the capsule surface, which
is this line's most regression-sensitive
surface, and it leads v239 instead. The
outlook this adapter derives is U5's
input. **The legacy glance weather**
(Glance.kt, v23–v194: its own Open-Meteo
fetch for the home clock line, precise
coordinates, its own cache) is NOT the
W1 surface and is untouched by this
adapter; migrating it onto WeatherCore
(one provider, one rounding door) is
named outstanding, not silently left.

DEVICE/RIG PROOF OF THE ADAPTER —
OUTSTANDING with the S-GEO-REMOVE leg:
in the same AVD slot, open Settings ›
Intent Engine › For now & learning:
disclosure + toggle OFF render; turn on;
choose "Poole" by name (no permission
asked); the outlook renders with the
attribution line under it; Change →
device route asks the coarse permission
in context and resolves. Barney's phone
verdict is the device proof it then
still needs (fetch under both routes,
HU rendering).

### SUITE OF RECORD

**1193 run / 12 failures = the named
baseline verbatim, ZERO new** (JUnitCore
harness from the laptop clone root over
the Gradle-compiled debug classes; 1193
= v237's 1180 + V238Test's 13, all
passing). The 12: LogicTest
.noUntranslatedTrKeysV60,
V136ExportTest
.sourceScanFindsNoUnclassifiedPrefKey,
V160Test.pairedDeviceLastVerifiedRoundTrip,
V163Test.visualWindowNeverTouchable,
V164Test.dotsWindowed,
V164Test.thresholdAndVersion,
V166Test.capsuleFullyOpaque,
V168Test.solidOpaqueEveryTheme,
V170Test.solidArgbEveryTheme,
V177Test.versionIs183,
V178Test.versionIs184,
V179Test.versionIs185. Both
message-bearing failures read at seal:
LogicTest's untranslated list contains
NONE of this build's new strings (all
carry HU); V136's unclassified list is
exactly the baseline six keys.
**V157Test.pairingCodeRoundTripUnchanged
PASSED in this run** — this suite is the
repeated-run exercise of Engine's
body-tamper fix (committed here as
`f7e7e35`); the old check-digit tamper's
1/16 no-op is gone by construction and
the test is green in the full suite.
ENVIRONMENT NOTE for the next builder:
the laptop clone's git config now pins
`core.autocrlf=false` + `core.eol=lf` —
this run's first harness pass showed 18
failures because the clone's worktree
had been refreshed to CRLF, and six
source-scan pins (plus the V222 fixture
signature) read `\n`-sensitive content;
with LF restored the same classes pass.
The Gradle test executor is NOT the
suite of record on Windows (its working
directory breaks the source scans); the
JUnitCore harness from the clone root
is.

### ARTEFACTS

**APK:** `book-launcher-v238.apk`
(7,275,773 B) SHA-256
`e5bb1dc5d0eebf9f8e1c8a845aa9b685720d0c132223f3404f0cd4583eee2cfc`
— signer verified on the VM after
pull-back = the pinned sideload cert
`b0421d87…25abc`; vc244 / 0.238.0
(aapt2).
**AAB — route 3:** `:app:bundlePlayRelease`
on the laptop, UNSIGNED (unsigned bundle
7,437,171 B, SHA-256
`f321865121d30e580820ae5ad8e525b8a7d05bc107bf707ce61313d0b12af657`);
the VM signed it with the real upload
key via `jarsigner` (passwords via
environment only, never printed; the
keystore never left the VM). **Signed
AAB: `book-launcher-v238-play.aab`,
7,456,569 B, SHA-256
`f4ba3d40c7fe6d8a851f92e1419a2f580ee6ae05a0ae613c41e824c5da56fe4e`;
signer fingerprint printed from the
signed file:
`7E:04:7E:DA:AF:EB:32:10:6C:D3:B9:D3:EB:23:28:1A:B9:B0:97:EC:5D:F2:70:7C:1E:1C:71:E3:83:14:0B:46`
— the upload key, exact.**
GitHub release `v238` carries the APK +
the signed AAB. Play submission is
Release's, under the publish-all rule.
S-ICON-CRASH: untouched, per commission
(audit unconvicted; no change ships for
it). Laptop: Gradle daemons stopped at
seal; **laptop work complete** for this
line (the running placecard emulator was
left exactly as found — it belongs to
another session).

## v237 — PERFORMANCE & BATTERY: THE QUIET COSTS, REMOVED (+ S-SHORTCUTS, FOLDED)

**✅ SEALED — laptop + VM route 3, 31 Dec**
(Barney's laptop window to his closing
notice; all laptop phases closed inside it,
daemons stopped). Code checkpoints:
`0d4e057` (S-PERF-1), `7286f86` (S-PERF-2),
`03d4a7d` (S-PERF-3), `8d2b2b2` (S-PERF-4),
`1e7cfe7` (S-PERF-5), `97aa561` (S-PERF-5
lifecycle-idiom fix), `42764b1` (V237Test
signature corrections), `e065750`
(S-SHORTCUTS fold). Suite + assemble +
unsigned bundle ON THE LAPTOP (the whole
tree tar-synced byte-exact from the VM —
md5-verified on DiagLog.kt /
SyncLauncher.kt / build.gradle.kts; the
laptop clone's git HEAD stays at its older
checkpoint by design — pull was blocked by
the tar-synced tree, so the sync route was
used, never a reset); AAB signed on the VM
via route 3 (below). Baseline v236 tip
`f4873c1`. Governing audit:
`~/workspace/ecosystem/audits/launcher-perf-battery-audit-2026-12-31.md`.
The audit's headline stands: on Barney's
30 Dec battery screen the Launcher was
already the most proportionate Boo(k) app
(2.7% / 34 min = 0.079 %/screen-minute);
this build removes the five costs the
audit still convicted. No behaviour
change in the five perf sections.

**Core state, stated precisely:** BookCore
stays **0.18.1**. Frozen vectors verified
`md5sum -c` = **27/27 OK** against the
0.18.1 FINAL freeze record
(`scratch-0181/final-md5.txt`). (The older
`scratch-0181-baseline-md5.txt` reads 26/27
— it predates the freeze's securitycore
regeneration at 21:18 on 30 Dec and is
superseded by the final record; the
difference is the freeze's own doing, not
drift.) **Sighting, reported to HQ:** a
`scratch-0190-baseline-md5.txt` appeared
in the core tree at 01:10 during this
build — Engine has begun a 0.19.0 brick
and captured its pre-change baseline
(27/27 identical to the current tree;
VERSION still "0.18.1"; no core source
changed). The stop condition ("if the
tree advanced") is NOT triggered — nothing
has landed; the 0.19.0 fold belongs to a
later build under the standing rule.

### S-PERF-1 — DiagLog: NO FILE I/O ON THE CALLER'S THREAD

BEFORE (audit 4-A, code-derived): all 48
`DiagLog.log` call sites did
open + append + FULL `readLines()` +
conditional rewrite synchronously on the
caller's thread, ~15 of them inside the
180 ms cold-birth window, several on the
main thread. AFTER: `DiagLog.log` only
enqueues (plus the unchanged logcat
mirror). `DiagLogCore` (pure,
JVM-executed): one FIFO queue, one daemon
writer thread ("book-diag-writer"),
amortised trim — the file is re-read
before a trim rewrite, so another
process's appends merge into the cap
instead of being clobbered (the old
read-modify-write property, kept). Order
is preserved GLOBALLY (the old path
guaranteed per-tag order; the single
queue is strictly stronger). The 200-line
cap is unchanged. No line the old path
kept can be lost: `recent()` flushes
before reading (the settings card's
synchronous guarantee survives), and the
crash path is explicit —
`CrashGuard.record` ends with
`DiagLog.flushBounded(context)` (1.5 s
bound) after its prefs commit, so a dying
process lands its queued lines without
being able to hang on them. V237Test
items 1–7 + 17b execute the writer
against real files: FIFO order, the cap,
4 concurrent producers × 40 lines with
per-producer order intact, the
writer-thread drain, the bounded flush,
the foreign-append merge — and item 2 is
the commission's instrument pin: the v236
geofence reconcile lines (entry → add →
done, built by the unchanged v236 line
builders) land in the file in exact order
through the new plumbing.

### S-PERF-2 — vaultWatchLoop: THE IDLE BRANCH SUSPENDS

BEFORE (audit 2-A): the 700 ms loop woke
~5,140×/hour while the screen was on with
nothing shown, re-deciding "nothing to
do". AFTER: **zero periodic wakeups in
Idle.** The loop reads its entry inputs
once per iteration (`vaultWatchInputs` —
screen state, a capsule target existing,
the Vault in front: exactly the inputs
`vaultWatchTick` reads) and the Idle
branch suspends on a `snapshotFlow` of
that tuple until it changes. The Query
branch keeps the 700 ms cadence in its
pre-v237 shape (delay, re-decide, query
only if still Query — the foreground-app
question genuinely needs polling), and
WaitScreenOff is untouched (the v202
fix). `vaultWatchTick` itself is
unmodified; V237Test items 8–9 pin the
wake tuple, the tick truth table over it,
and the loop's source shape (exactly one
`delay(700L)` in the file — inside Query).

### S-PERF-3 — SYNC DISCOVERY: VERSION-KEYED CERT CACHE

BEFORE (audit 3-A): every discovery kick
(kicks arrive at every fleet process
start) fetched and SHA-256-hashed all 6
siblings' signing certs. AFTER: while a
sibling's version is unchanged, discovery
pays one plain `getPackageInfo` per
sibling plus a cache read — the certs
come from the cache. The cache serves
ONLY an exact (package, versionCode)
match against an entry written by a
successful verification; a version change
re-verifies; a failed verification EVICTS
the entry; the live PROVE/handshake path
never reads the cache (it still fetches
the claimed app's certs fresh — source-
pinned). New device-class preference
`syncCertCache` (BookSyncStore field,
classified in Backup.kt's device list).
RESIDUAL RISK, stated plainly: entries
are keyed by versionCode, so an uninstall
+ same-versionCode reinstall under a
different signer would be served the old
certs at DISCOVERY level only — discovery
gates probes and the headline; actual
trust still requires the live signed ECDH
handshake (`recordAutoAppPeer`), which
re-checks certs fresh. This is the
audit's accepted shape. V237Test items
10–12 execute the pures, including the
security pin: a cert is never served for
a (package, version) that was not itself
verified. DISCLOSED RE-ORACLE:
`V136ExportTest` key-count pins move
DEVICE 82→83 / KNOWN 231→232 for the new
key (comment trail extended); the
classification test stays in the named
baseline and its failure message was
verified on the laptop to still read
exactly the baseline six keys
(`syncCertCache` is classified, so it
does not appear).

### S-PERF-4 — RECONCILE: ONE PER BIRTH, NO PROBE ON EMPTY PLANS

BEFORE (audit 1-A/4-B, rig-measured): two
no-op reconciles in one cold birth
(1 ms and 2 ms) plus a third in the
sibling process, each also paying the
reflective Play-services election probe
even when the plan was empty. AFTER:
(a) the probe runs only when the plan
would register something
(`placeCardElectionProbeNeeded(adds > 0)`)
— the v232 rule (probe at registration
time, never cached) is unchanged for
non-empty plans; (b) a completed cycle's
input signature
(`placeCardReconcileSignature`: switch,
fine permission, desired ids, registered
ids) is remembered for 30 s — an identical
trigger inside the window re-publishes
the capability and returns with no
platform work; a FAILED cycle clears the
signature, so the next trigger retries in
full. Honesty note: the dedupe is
in-memory and per-process — a fresh
process's first cycle always runs in
full, so the audit's "third reconcile in
the second process" (that process's own
birth) is not deduped and is not claimed
to be. AFTER-NUMBERS: the probe skip and
the signature dedupe are executed by
V237Test items 13–15 (pures) + item 15's
source pins. The RIG re-measurement of
the birth sequence is named OUTSTANDING:
no AVD slot was coordinated for this
build, and the after-state is directly
readable from the DiagLog birth lines on
the next rig pass (one full cycle's
lines, the duplicate trigger producing
none). Nothing here is claimed
rig-verified.

### S-PERF-5 — ONE SHARED MINUTE TICKER

BEFORE (audit 2-B): two independent
minute-aligned loops — ClockWidget (per
composed instance: home, left panel,
wizard and settings previews) and
ClockExtras' alarm tick — none
lifecycle-gated, all ticking and
recomposing while the activity was
stopped, up to ~1,440 wakeups/day per
loop in a resident process. AFTER: one
ticker per process (`MinuteClock`:
single loop, the settled boundary + 50 ms
phase both old loops used), publishing
the current minute on a StateFlow;
consumers collect it STARTED-gated via
the tree's own DisposableEffect +
LifecycleEventObserver idiom (the
Glance.kt shape) — a stopped activity
recomposes nothing, a resumed one
replays the current minute at once.
(First compile named the constraint:
`repeatOnLifecycle` is not on this tree's
classpath — lifecycle-runtime-ktx is not
a dependency — so the tree's existing
idiom carries the gate instead of a new
dependency; commit `97aa561`.) Minute
accuracy is unchanged and pinned:
V237Test item 16 executes the phase
boundaries; item 17 pins that neither
clock keeps a private loop and the
ticker has exactly one.

### S-SHORTCUTS — FOLDED AT SEALING (HQ commission 31 Dec 01:50)

**Decision: FOLDED into v237.** Reason:
the build had not sealed (suite green,
bundle unsigned, no HANDOVER written),
the menu's shortcut block had no
existing test pins, and the section
touches no perf-section code — it
integrates as its own section with its
own tests, per the consolidation rule.
What already existed (since v14): the
long-press menu queried LauncherApps
inline (dynamic + manifest + pinned, per
`app.user`) and rendered up to four raw
rows. What was wrong, against the
commission: the rows included DISABLED
shortcuts (a row that could only fail);
a refused launch vanished into an empty
catch (dead row, no signal); the query
memo was keyed on the package alone.
Now: `AppShortcuts.kt` — a pure menu
model (`AppShortcutEntry` →
`appShortcutMenuRows` →
`ShortcutLaunchRequest`) plus a thin
platform adapter. Rows are enabled-only,
publisher rank order with a deterministic
label/id tie-break, capped at the settled
four; everything is keyed per (package,
user) — the memo takes `app.user`,
entries carry the tree's
`UserHandle.hashCode()` user key, and a
launch request is the (package, id, user)
triple, so a work-profile row can never
resolve to the personal profile's same-id
shortcut. The launch returns a verdict;
a refusal toasts "Couldn't open that
shortcut" (EN + HU in the dictionary;
the family's way — the pop-up row does
the same). The AppLockGate flow is
untouched (a locked app's shortcut still
waits for unlock via `pendingShortcut`).
NOTHING app-specific exists in the path
(V237Test item 23 negative-pins it): any
app's published shortcuts surface the
same way, against the platform API
alone — the Browser's "New tab" /
"Private tab" publishing is the Browser
line's parallel commission and this
section does not depend on it. GATE:
V237Test items 19–24 execute the model
path (shortcut list → menu rows → launch
request) against a fixture app entry.
**RIG LEG: OUTSTANDING** — long-press a
shortcut-publishing app on the AVD and
launch from the menu; it becomes
executable when the Browser department's
publishing build exists, coordinated
through HQ. Not claimed here.

### SUITE + THE V157 FLAKE, ON THE RECORD

**Suite of record: 1180 run / 12 failures
= the named baseline verbatim, ZERO new**
(JUnitCore harness from the laptop clone
root over the Gradle-compiled debug
classes; 1180 = v236's 1155 + V237Test's
25 items — 19 perf + 6 shortcuts — all
passing; the 12 failure headers diffed
against the v236 list — identical, and
the V136 message verified unchanged, see
S-PERF-3). **One disclosure:** the FIRST
full run of this build showed a 13th
failure, `V157Test.pairingCodeRoundTripUnchanged`,
which is a PRE-EXISTING PROBABILISTIC
FLAKE in a BookCore test, unrelated to
any v237 change (the pairing code lives
in BookCore's SyncCore, untouched; the
test dates to v157). Mechanism, read from
the source: the pairing code's check is
the first 6 hex chars of the body's
SHA-256; the test tampers by replacing
the code's LAST character (the check's
last hex digit) with "0" and requires
rejection — when the genuine check
already ends in "0" (probability 1/16)
the "tampered" code is identical to the
real one and parses. Measured on the
laptop: the test failed 4 of 24 isolated
runs, always at the tamper assertion
(V157Test.kt:109), and passed the suite
of record. The fix belongs to the core
owner (tamper a body character, or retry
with a fresh identity when the check
ends in "0"); it is flagged for Engine
via HQ and deliberately NOT folded here —
v237 touches no core code and does not
re-oracle another department's test.

**Disclosed re-oracles in this build:**
the five standing version pins
(V223/V229/V234/V235/V236 `versionIs236`
→ `versionIs237`, 242 → 243, same
precedent) and the V136ExportTest counts
(S-PERF-3). V177/V178/V179 stay untouched
as baseline failures.

**APK:** `book-launcher-v237.apk`
(7,226,621 B) SHA-256
`795383dd39a3f0f744d865190c775ee2d2fb28d7af5bc7f244de9fcddf1d9992`
— signer verified on the VM after
pull-back = the pinned sideload cert
`b0421d87…25abc`; vc243 / 0.237.0
(aapt2); the new shortcut code verified
present in the dex.
**AAB — LANDED via route 3:**
`:app:bundlePlayRelease` ran ON THE
LAPTOP against this tree, UNSIGNED
(unsigned bundle 7,397,284 B, SHA-256
`42f6732c3c89283d24d686a653181df26f51265f48ed50b4859086fa853565a3`);
the VM signed it with the real upload key
via `jarsigner` (passwords read from
`release.properties` into environment
variables inside the signing script only,
never printed; the keystore never left
the VM). **Signed AAB:
`book-launcher-v237-play.aab`, 7,416,703 B,
SHA-256
`7857d008a42dae66ab0d9acc84a7911da03b568d11c344fb5ba93902719fc1ea`;
signer fingerprint printed from the
signed file (`keytool -printcert
-jarfile`) =
`7E:04:7E:DA:AF:EB:32:10:6C:D3:B9:D3:EB:23:28:1A:B9:B0:97:EC:5D:F2:70:7C:1E:1C:71:E3:83:14:0B:46`
— the upload key, exact match;
`jarsigner -verify`: jar verified.**
GitHub release v237 carries APK + AAB.
**Frozen vectors, from this side:**
`md5sum -c` against Engine's 0.18.1 final
freeze (`scratch-0181/final-md5.txt`):
**27/27 OK** — core stays 0.18.1; this
build touches no vector.

**Outstanding after v237 (named, not
hidden):** S-PERF-4's rig after-numbers
(readable from DiagLog birth lines on the
next rig pass); S-SHORTCUTS' rig leg
(awaits the Browser publishing build,
via HQ); the audit §6 phone-only list
(real batterystats day, Doze behaviour,
on-device cold-start TotalTime, real-GPU
framestats, overnight capsule drain,
fleet kick rate, hinge verdict) — all
still phone-data questions, none claimed
here. Device verdicts for v237 itself:
Barney's phone is the judge, as always.

---

# Boo(k) Launcher handover - v236 (0.236.0 / 242)

## v236 — THE REGISTRATION FIX: THE EXCEPTION HAD A NAME, AND IT WASN'T THE ONE WE EXPECTED

**✅ SEALED — laptop + VM route 3, 30 Dec
late evening** (Barney's laptop window
extended at 22:42 until his closing notice;
all laptop phases closed inside it, daemons
stopped). Code checkpoints: `a2681e1` (S1
instrument + honest state), `589ff68` (Backup
classification follow-on), `33f6026` (disclosed
count re-oracle), `1f466cc` (S3 the fix).
Suite + assemble + unsigned bundle ON THE
LAPTOP (app/src + app/build.gradle.kts
tar-synced byte-exact from the VM —
md5-verified; core untouched at 0.18.1);
AAB signed on the VM via route 3 (below).
Baseline v235 tip `7e4e8c5`. Governing trace:
`~/workspace/ecosystem/audits/launcher-placecard-geofence-registration-trace-2026-12-30.md`.
The trace's leading candidate for the per-add
failure (service-side SecurityException from
`addProximityAlert` on API 36) was REFUTED by
this build's own instrumented rig run — S2
names the real exception verbatim; S3 fixes
that cause, and the trace's named stop (the
GMS Geofencing adapter) was NOT shipped,
because the framework path was never
platform-blocked. Recorded on the record,
not worked around.

### S1 — INSTRUMENT + HONEST STATE (ships regardless)

`PlaceCardGeofence.reconcile` carried ZERO
logging while every failure vanished into a
bare catch — the observability defect is now
closed. DiagLog (tag `BookDiag`) at reconcile
entry (desired/adds/removes plan + backend),
per-add outcome (success, or FAILED with the
exception's class AND message), and a closing
line (ok / persisted / desired / error). The
all-or-nothing persistence gate is gone: each
successful add persists IMMEDIATELY, so one
bad add can no longer zero out the good ones.
The reconcile outcome is itself persisted
(`BookSyncStore.placeCardReconcileOutcome`,
`atMs|ok|registered|desired|error`; classified
DEVICE in `Backup.kt` beside its v232 siblings
— per-device operational state, never
exported; the V136ExportTest key-count pins
moved 81→82 DEVICE / 230→231 KNOWN as a
disclosed re-oracle, `33f6026`). The volatile
`lastRegistrationOk` poisoning dies: the
capability's registration leg is DERIVED at
publish time from the persisted registered
set vs the desired set (`placeCardRegistrationLive`),
and the four capability legs are DiagLog'd on
change. The receiver logs its trigger/fault
lines; `unregisterAll` logs its outcome. The
Place cards settings page can now say so in
plain words when registration is not live
(EN + HU) — a dead registration can never
render green again. V236Test (11) executes
the pure neighbours (persisted-set parsing,
registration-live derivation, outcome
round-trip, diag-line builders) and pins the
source shapes (per-add persistence, publisher
derivation, the settings page's not-live
state, the S3 flag shape, version 236).

### S2 — NAME THE EXCEPTION (rig, this build's cycle)

The S1-instrumented build went on the
placecard AVD (BT1995M) over the v233 data
state the Wallet acceptance run left (both
signed bindings folded, registered set
empty, signal `capable=0`). First reconcile
of the fresh process, verbatim from logcat
(tag `BookDiag`, 30 Dec 22:28):

- `placecard-reconcile desired=2 adds=2 removes=0 backend=FRAMEWORK lm=true`
- `placecard-add FAILED id=wmyagb3m20:a012ee02-4c26-4bf1-8e46-dcd01f18c886 ex=java.lang.IllegalArgumentException: pending intent must be mutable` (the second binding failed identically)
- `placecard-reconcile-done ok=false persisted=0 desired=2 error=java.lang.IllegalArgumentException: pending intent must be mutable`

Corroborated through a second channel: the
persisted outcome pref read
`1798669735219|0|0|2|java.lang.IllegalArgumentException: pending intent must be mutable`.

**The name is `java.lang.IllegalArgumentException:
pending intent must be mutable`.** v232's
`triggerIntent` built the geofence trigger
PendingIntent `FLAG_UPDATE_CURRENT or
FLAG_IMMUTABLE`; the platform must WRITE
the proximity-entering extra onto that
intent when an alert fires, so the
framework refuses an immutable one — every
add since v232 threw into the logging-free
catch, the persisted set stayed empty, and
the heartbeat kept re-publishing the
volatile flag's false as a fresh `capable=0`.
Not a permission failure, not the API 36
service behaviour the trace suspected: a
one-flag client bug, invisible for four
builds because nothing logged it.

### S3 — THE FIX, per the named exception

`triggerIntent` now takes
`FLAG_UPDATE_CURRENT or FLAG_MUTABLE` (the
intent keeps its explicit component and its
receiver stays non-exported — the platform
is the only sender, and mutability is
scoped to the platform's fill-in). Both
removal lookups (reconcile + unregisterAll)
take `FLAG_NO_CREATE` alone — PendingIntent
identity is flag-independent, and a lookup
must never mint. The header's NAMED STOP is
corrected on the record: the GMS
Geofencing adapter was NOT shipped — the
framework backend was never blocked, so
the adapter is unneeded; forcing it would
have been the guesswork shape this build
exists to end. Changelog EN+HU and the
Play release notes carry the fix in plain
words ("Android has to be able to write on
the alert's slip when you arrive, and
Boo(k) had handed it over sealed").

### THE RIG GATE — REGISTRATION PROVEN; ARRIVAL NAMED, NOT PASSED

On the sealed build, placecard AVD, 30 Dec
22:48 (guest clock) and re-confirmed after
a cold reboot: reconcile lands —
`placecard-reconcile-done ok=true persisted=2 desired=2`,
the persisted outcome reads `|1|2|2|`, the
registered set holds both binding ids, and
the capability line logs all four legs true
with the published signal at
`com.walhsys.foldduo|1|…` — **capable=1.
The registration leg is RIG-PROVEN.**

The arrival leg (geo fix inside the radius
→ ENTER fires → dwell → the card surfaces)
is **NOT proven, and the gate is not
passed on it.** The discriminator this
build carried (the Wallet sweep's B11/B12
never ran; this run was the only one)
convicts the rig image, not the app:
`dumpsys location` on this guest shows
**`Geofence Manager: service: unregistered`**
and holds NO geofence registrations for
this app — on this API 36 image the
proximity requests route to a geofence
service that nothing has registered (on a
real phone, Play services registers it), so
there is no evaluator to fire ENTER here.
The client call is accepted (no throw —
the app-side contract the fix governs is
met), but the system side cannot be
exercised on this image. The guest's GPS
plumbing compounded it (console `geo fix`
alone never landed; a valid NMEA sentence
primed gps+fused to the Tesco Poole fix,
which then stuck against later fixes) —
recorded as rig behaviour, not app
behaviour. **Remaining fault, named: the
rig image's unregistered Geofence Manager
service. The at-the-shop arrival on
Barney's phone is DEVICE-VERDICT
OUTSTANDING** — it is the first real test
of ENTER, and nothing in this section
claims it early. The steps 4–5 declaration
supplement film stays unfilmable until an
arrival fires end-to-end somewhere real.

**Suite at sealing: 1155 run / 12 failures =
the named baseline verbatim, ZERO new**
(JUnitCore harness from the laptop clone
root over the Gradle-compiled debug
classes; 1155 = v235's 1144 + V236Test's
11, all passing; the 12 failure headers
diffed against the v235 list — identical).
**APK:** `book-launcher-v236.apk`
(7,210,237 B) SHA-256
`12a97ce4c37565c4b65c14ead0393f6800c3788c877bf3c8448fb3e3ece1c3ce`
— signer verified on the VM after pull-back
= the pinned sideload cert `b0421d87…25abc`;
vc242 / 0.236.0 (aapt2).
**AAB — LANDED via route 3:**
`:app:bundlePlayRelease` ran ON THE LAPTOP
against this tree, UNSIGNED (the laptop
holds no release.properties, by design); the
unsigned bundle (7,387,317 B, SHA-256
`0bf57dce045423f7e90d89283d2d2869b7d05fc282288d6765a9b084d5b3fc9e`)
came back to the VM; the VM signed it with
the real upload key via `jarsigner`
(passwords read from `release.properties`
into environment variables inside the
signing script only, never printed; the
keystore never left the VM). **Signed AAB:
`book-launcher-v236-play.aab`, 7,406,714 B,
SHA-256
`6cdf22feec122940baceb1491f4c1298917974744aeef47a0e1be1e4f82cac7c`;
signer fingerprint printed from the signed
file (`keytool -printcert -jarfile`) =
`7E:04:7E:DA:AF:EB:32:10:6C:D3:B9:D3:EB:23:28:1A:B9:B0:97:EC:5D:F2:70:7C:1E:1C:71:E3:83:14:0B:46`
— the upload key, exact match;
`jarsigner -verify`: jar verified;
BundleConfig + BUNDLE-METADATA + base/dex
present.** GitHub release v236 carries
APK + AAB.
**Frozen vectors, from this side:**
`md5sum -c` against Engine's 0.18.1 baseline
(`scratch-0181-baseline-md5.txt`): **27/27
OK** — core stays 0.18.1; this build
touches no vector.

# Boo(k) Launcher handover - v235 (0.235.0 / 241)

## v235 — THE PIN BUILD: BookCore 0.18.1 (REGISTRY AMENDMENT) + THE GHOST INVENTORY PINNED

**✅ SEALED — laptop + VM route 3, 30 Dec
evening** (inside Barney's extended laptop
window; all laptop phases closed before
23:30, daemons stopped). Code checkpoints:
`393689b` (sections), `59fe8db` (S-A11Y fold),
`50cd883` (S-GHOST pin scoping). Suite +
assemble + unsigned bundle ON THE LAPTOP
(clone at the pushed commits; app/src +
harness + app/build.gradle.kts tar-synced
byte-exact from the VM — md5-verified; core
tar-synced at 0.18.1); AAB signed on the VM
via route 3 (below). Baseline v234 tip
`976ff55`. This build was reshaped by its own
inventory stop: the ghost-mouth section's
premise did not survive its inventory (S-GHOST
below), and the core had advanced past the
commission's assumption (S-CORE below). Both
are recorded on the record, not worked around.

### S-CORE — BookCore 0.18.1 re-vendor (fold-if-safe)

Engine's 0.18.1 is the Registry Amendment
(30 Dec): AutoCore's Wallet row flips
`syncService` false → true. At 0.17.0 false
was honest (no services, zero providers); as
of Intent Wallet v0.1.23 (sealed 30 Dec) the
Wallet hosts the full sync server half the
flag advertises — provider serve handlers
(ping / sync-hello / sync-prove / sync-pull /
wipe-epoch) at its PlaceProvider authority
behind the core's pin-gate, plus the exported
SyncAppService and SyncAppReceiver. Engine
verified the claim against the sealed Wallet
APK (SHA-256 `4c602e85…dec032`) and the
v0.1.23 HANDOVER's manifest-delta section
before flipping anything. The Keyboard row
stays false. The flag now advertises the
Launcher-initiated direction; the
Wallet→Launcher leg already ran
Wallet-initiated, so nothing depended on the
flip to work.

**Safety test, from this side (fold-if-safe):**
`md5sum -c` against Engine's 0.18.1 baseline
(`scratch-0181-baseline-md5.txt`, run from
`kotlin/vectors`): **27/27 OK** — every
pre-existing frozen vector file is
md5-identical to the 0.18.0 baseline (the
0.18.1 baseline additionally lists the
settingssync file v234 already recorded,
md5 unchanged, and the frozen-vault README);
the one deliberate re-freeze is the
securitycore roster pins rendering the
Wallet flag, which is the amendment itself.
The flip is present in the tree exactly as
Engine's record describes (`AutoCore.kt`,
Wallet row `syncService = true` with the
amendment comment; Keyboard row false).
**Behaviour-visible side effect, disclosed:**
the registry flag is consumed by this app's
own sync walk (`SyncLauncher`: rows with
`syncService = false` are skipped), so the
Launcher will now also initiate toward the
Wallet — the amendment's named purpose. No
Launcher code changes: the consumer already
handles the direction generically, and the
Wallet hosts the server half. That change
forces exactly **one disclosed re-oracle**
(V157Test, below). The eight standing
core-version pins re-oracled 0.18.0 → 0.18.1
(V196/V215/V224/V225/V226/V227/V228 value
only; V234Test's pin in value and name,
`coreVersionIs0180` → `coreVersionIs0181`),
and V235Test carries the build's own
executed pins (`coreVersionIs0181`,
`walletRowSyncServiceTrueKeyboardStaysFalse`).

### S-GHOST — the inventory, pinned (no behavioural change; JVM-pinned)

Governing record:
`ecosystem/audits/launcher-ghost-mouth-removal-queued-2026-12-30.md`
(Barney, 30 Dec 09:45: the canonical Set K
ghost has NO mouth; any IN-APP ghost surface
carrying the smile queues its removal; the
LAUNCHER ICON is the one named, ruled
divergence — NOT changed, silently or
otherwise). The commission's §1 inventory was
executed in full, by path-data grep over
`app/src/main`, not filenames:

**Every ghost-bearing artefact in the shipped
tree: exactly two files, both carrying a
mouth — and both are the launcher ICON
artwork, the named ruled divergence:**

| # | Surface | Mouth in shipped path data? | Status |
|---|---|---|---|
| 1 | `res/drawable/ic_launcher_foreground.xml` (adaptive-icon foreground) | **YES** — smile path `M49.5,53.5c1.4,1.7 3,2.5 4.5,2.5s3.1,-0.8 4.5,-2.5`, stroke `#1E2440` 2.3, plus cheeks/highlights/sparkle (Set I body) | **OUT OF SCOPE** — the ruled divergence |
| 2 | `res/drawable/ic_launcher_monochrome.xml` (the adaptive icon's Material You monochrome layer) | **YES** — the smile as an evenOdd knockout band subpath (starts `M48.50,54.33…`), Barney-approved "Variant C" (26 Dec) | **Part of the same icon artwork** — the divergence covers the Launcher app icon artwork; `V215Test.monochromeIconIsVariantC` pins this file as shipped |

**Every in-app ghost surface named by the
commission/audit — NONE draws a ghost at all,
so none carries a mouth:**

| In-app surface | What actually ships there | Evidence |
|---|---|---|
| Capsule ghost | No ghost mark — the capsule carries no ghost | `Island.kt`/`CapsuleSurface.kt`/`CapsuleShell.kt`: no ghost drawing; every `Canvas` in the tree accounted for |
| DuoGlyph ghost | **Does not exist** — no `"ghost"` kind in the `DuoGlyph` when-set | `Icons.kt` kinds run gear…pageMinus; named twice before (v232 S4, v229 checklist) |
| Empty states (incl. Place cards "No places yet") | `island` DuoGlyph | v232 HANDOVER S4 naming stands in shipped code |
| Settings headers / §9.2 welcome card | Gear glyph, not a ghost | v229 HANDOVER named-stop, stands |
| Sync / About marks | `about` DuoGlyph (i-in-circle); no ghost | `Icons.kt` `"about"` branch |
| Working ghost / any other in-app mark | None found | Exhaustive greps: no `mouth`/`smile`/`ghost` path data outside the two icon files (re-verified by this build's V235Test, below) |

Corroboration: the family ghost standard
(`ecosystem/design-system/ghost-standard-2026-12-29.md`)
independently records the Launcher in-app
mark as "spec only — no shipped mark found in
the Launcher source", and the v233 rig sweep
likewise found no in-app ghost.

**What this means, plainly: there is no
in-app mouth to remove.** The only mouths in
the tree are inside the icon artwork Barney
ruled untouchable; removing the monochrome
smile anyway would breach the audit's
explicit "NOT changed, silently or otherwise"
and his 26 Dec Variant C approval — so
neither icon file is touched (source md5s
identical to the v234 tip, below). The queue
record's premise — that in-app surfaces
carried the smile — is **corrected on the
record here**: it was Design's reading
carried into a queue entry, and the shipped
tree never contained the surfaces it named.

**What ships instead (the pin):** V235Test
asserts at source level, over all of
`app/src/main`:
- the mouth-arc signatures (foreground smile
  path start `M49.5,53.5`, monochrome band
  start `48.50,54.33`, the ghost-body
  signature `M54,29c-11.6,0`) occur **only**
  in the two named icon files, tree-wide over
  `app/src/main` — and each signature still
  occurs somewhere (the pin cannot silently
  pass on an empty inventory); the token
  `smile` is pinned over `res/` only: it is
  an artwork marker (the foreground's
  `<!-- smile -->` comment, the monochrome's
  knockout note), and the first seal run
  (1144/13) showed the unscoped token
  catching this build's own changelog prose
  — the pin was scoped to its honest subject
  rather than the user-facing prose being
  bent to suit the test;
- no `"ghost"` DuoGlyph kind exists
  (with the shipped `island`/`gear`/`about`
  kinds asserted present, so the test
  provably reads the set);
- both icon files still contain their smile
  (the divergence pinned as **unaltered**,
  not silently edited).
**Render evidence:** JVM/AWT renders of the
tree's only ghost surfaces (the two icon
vectors), before (baseline `976ff55`) vs
after (this tree), drawn by a pure-JDK
renderer filed with its output at
`ecosystem/design-system/refresher-renders/v235/`
(`V235IconRenders.java`, 4 boards +
`boards-v235-values.txt`): source md5s
identical before/after (foreground
`08ab303a…`, monochrome `19f85da4…`), and
**pixel-diff 0** on both surfaces — the
"everything else identical" claim is
executed, not asserted.

**Honesty class (Barney's 20:25 rule):**
this section is **no behavioural change;
JVM-pinned**. The rig leg is
**not-applicable/outstanding**: there is no
changed path for the rig to exercise, and
this handover does **not** claim rig
verification for it. S-CORE's flag flip is
exercised by the suite's executed registry
pins; its on-device leg (a Launcher-initiated
sync walk to a Wallet hosting v0.1.23) is a
two-app device path whose full verdict
remains **device verdict outstanding** —
nothing in this build upgrades it.

### S-A11Y — FOLDED, then REFUTED on its own evidence (no app code change)

Folded per the consolidation rule from the
Launcher rig sweep (30 Dec 21:31), finding
F-1: the Place cards STEP-2 disclosure text
"renders verbatim on screen but is ABSENT
from the accessibility tree" on v233
(evidence cited: `pc-step2b.xml`). The fold
was investigated BEFORE any edit, and the
finding does not survive its own evidence:

1. **The two call sites are identical.**
   Step 1 and step 2 in
   `PlaceCardSettings.kt` are both plain
   material3 `Text(tr(...))` with the same
   colour/size/lineHeight/padding — no
   semantics modifier exists anywhere in the
   file. There is no step-2-specific
   exposure path to fix.
2. **The first dump caught the block
   uncomposed.** `pc-step2.xml` (32 nodes)
   contains NEITHER the step-2 text NOR its
   "Open settings" button — the honesty line
   sits directly under the Location row. The
   whole conditional block was not in the
   tree yet at that snapshot (a capture-
   timing artefact across the permission
   flow's state beat).
3. **The cited re-dump carries the text.**
   `pc-step2b.xml` (36 nodes) — the very
   file F-1 cites — parsed with a real XML
   parser contains exactly one node with the
   COMPLETE step-2 disclosure text, verbatim,
   at the disclosure's bounds. (Why a quick
   scan misses it: the dump writer
   single-quotes that `text` attribute
   because the value contains double quotes —
   `"Allow all the time"` — so a
   `text="..."` grep reads the node as
   empty. The same trap caught this build's
   first evidence pass; the parser verdict
   is the one that stands.)

**Disposition: NOT A DEFECT in the app.**
No semantics change was made — forcing one
onto an identical call site would be a
guesswork patch for a non-defect, against
the standing rule. What ships is the gate's
named fallback with real guard value:
`V235Test.placeCardDisclosureStepsExposeTextIdentically`
pins at source level that both disclosure
call sites keep the identical plain-Text
exposure shape and that neither grows a
semantics-suppressing modifier
(`clearAndSetSemantics`, `invisibleToUser`,
`.semantics`, `mergeDescendants`) — the
parity F-1 claimed was broken, pinned so it
cannot silently break later. The sweep's
finding should be corrected at its source;
the discriminating re-check, if anyone wants
a third data point, is a fresh dump on the
sealed v235 with the step-2 block visibly
open, read with a real XML parser.

### Disclosed re-oracles (test-side only)

- **V157Test.registryAllThreeSyncServiceAndProvider**
  — core 0.18.1's Wallet flip breaks the
  `drop(3).none { it.syncService }` pin by
  design; re-oracled split by row (Keyboard
  false, Wallet true) with the amendment
  named in the comment. The test's historical
  name stands (it was already stale after
  0.17.0's registry completion).
- **Core pins** — the eight 0.18.0 → 0.18.1
  pins (S-CORE above).
- **Version pins** — V223Test.versionIs234 →
  versionIs235, V229Test.versionIs234 →
  versionIs235 (incl. its build.gradle.kts /
  CURRENT_VERSION_CODE source pins),
  V234Test.versionIs234 → versionIs235 (the
  standing current-build pin precedent).

### Seal record

**Suite at sealing: 1144 run / 12 failures =
the named baseline verbatim, ZERO new**
(JUnitCore harness from the laptop clone root
over the Gradle-compiled debug classes;
1144 = v234's 1137 + V235Test's 7, all
passing; the 12 failure headers diffed
against the v234 list — identical. The two
message-bearing baseline failures'
subjects — I18n keys, pref keys — are
untouched by this build's diff, which
contains no I18n or pref-key change.)
**APK:** `book-launcher-v235.apk`
(7,210,241 B) SHA-256
`12aa0a78296b70fa2c20f5d65462b8071641ab3e1bfa21069f8c1d49255710d6`
— signer verified on the VM after pull-back
= the pinned sideload cert `b0421d87…25abc`;
vc241 / 0.235.0 (aapt2).
**AAB — LANDED via route 3:**
`:app:bundlePlayRelease` ran ON THE LAPTOP
against this tree, UNSIGNED (the laptop
holds no release.properties, by design); the
unsigned bundle (7,382,308 B, SHA-256
`5e21c1fd7c02f6cd3876f3127d4cb328ee2a96b1dd6f69ba1d4cbd912894667a`)
came back to the VM; the VM signed it with
the real upload key via `jarsigner`
(passwords read from `release.properties`
into environment variables inside the
signing script only, never printed; the
keystore never left the VM). **Signed AAB:
`book-launcher-v235-play.aab`, 7,401,734 B,
SHA-256
`4748b2d7f6361a0266761298a99388a98ee9604dd142c2a9acfa2bef59128c3d`;
signer fingerprint printed from the signed
file (`keytool -printcert -jarfile`) =
`7E:04:7E:DA:AF:EB:32:10:6C:D3:B9:D3:EB:23:28:1A:B9:B0:97:EC:5D:F2:70:7C:1E:1C:71:E3:83:14:0B:46`
— the upload key, exact match;
`jarsigner -verify`: jar verified;
BundleConfig + BUNDLE-METADATA + base/dex
present.** GitHub release v235 carries
APK + AAB.
**Frozen vectors, from this side:**
`md5sum -c` against Engine's 0.18.1 baseline
(`scratch-0181-baseline-md5.txt`): **27/27
OK** (S-CORE above).

**Seal incidents, plainly:** the first full
suite run read **1144/13** — the one extra
failure was this build's own new S-GHOST
pin: its unscoped `smile` token caught the
v235 changelog entry's prose in
`Changelog.kt` (the baseline file had zero
occurrences; both were this build's words).
The pin was scoped to its honest subject
(the token over `res/`, the path-data
signatures tree-wide) in `50cd883` rather
than the user-facing prose being bent to
suit the test; the re-run read 1144/12.
No other incidents: the laptop phases ran
in the foreground-with-log pattern, the
byte-exact syncs md5-verified both ways,
and no idle Gradle daemons remain on the
laptop at seal (**laptop work complete**).

### Acceptance (Barney / Izzy)

1. Nothing user-visible changes in this
   build: it is a core-truth amendment and
   two pins. Install-over should be a
   non-event; the version reads 0.235.0 in
   Settings › About and the changelog shows
   the new entry.
2. Fleet sanity: same-device sync unchanged
   in behaviour; the registry now also lets
   the Launcher initiate toward a Wallet on
   v0.1.23+ — a two-app device path whose
   verdict is outstanding (S-CORE above),
   not claimed here.
3. The icon is byte-identical to v234's —
   if it ever looks different, that is a
   finding against this handover's record.

# Boo(k) Launcher handover - v234 (0.234.0 / 240)

## v234 — IZZY'S TWO TRACED FIXES (MY-DARK CONTRAST + OVERLAY LIBRARY SEAM) + PLACECARD DISCLOSURE (FOLDED) + BookCore 0.18.0

**✅ SEALED — laptop + VM route 3, 30 Dec evening**
(Barney's laptop window extended to midnight at
20:06; all laptop phases ran inside it). Governing
trace for S1+S2:
`ecosystem/audits/launcher-izzy-my-contrast-gap-trace-2026-12-29.md`
(Izzy's Pixel 10 Pro Fold, Play build, Material You
expressive dark). Code checkpoints: `68c5e93`
(sections), `298b1ee` + `d5a399d` (the two V222
re-oracles below). Suite + assemble + unsigned
bundle ON THE LAPTOP (clone at the pushed commits;
app/src + harness tar-synced byte-exact from the
VM — see Seal incidents for why that mattered;
core tar-synced at 0.18.0); AAB signed on the VM
via route 3 (below).
**Suite at sealing: 1137 run / 12 failures = the
named baseline verbatim, ZERO new** (JUnitCore
harness from the clone root over the
Gradle-compiled release classes; 1137 = v233's
1125 + V234Test's 12, all passing; the 12:
LogicTest.noUntranslatedTrKeysV60 — its message
read at seal: no v234 string in the list (the new
S3 sentence carries an I18n entry, HU filled) —
V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey
— its message read at seal: exactly the baseline
six keys, v234 adds no pref keys —
V160Test.pairedDeviceLastVerifiedRoundTrip,
V163Test.visualWindowNeverTouchable,
V164Test.dotsWindowed, V164Test.thresholdAndVersion,
V166Test.capsuleFullyOpaque,
V168Test.solidOpaqueEveryTheme,
V170Test.solidArgbEveryTheme, V177Test.versionIs183,
V178Test.versionIs184, V179Test.versionIs185).
**APK:** `book-launcher-v234.apk` (7,210,237 B)
SHA-256
`a66057c6ac9fb5aec7496d5c8312353ce7ed55bea403b567da840a31ed4bd1f0`
— signer verified on the VM after pull-back = the
pinned sideload cert `b0421d87…25abc`; vc240 /
0.234.0 (aapt2).
**AAB — LANDED via route 3:** `:app:bundlePlayRelease`
(PlayRelease lintVital exclusions) ran ON THE
LAPTOP against this tree, UNSIGNED (the laptop
holds no release.properties, by design; no dummy
key, no signature-strip step); the unsigned bundle
(7,381,486 B, SHA-256
`678c5574fc93224fb53e4635610a80afa35ebef6e0956c8efd41ed9e2460080a`)
came back to the VM; the VM signed it with the real
upload key via `jarsigner` (passwords read from
`release.properties` into environment variables
inside the signing script only, never printed; the
keystore never left the VM). **Signed AAB:
`book-launcher-v234-play.aab`, 7,400,906 B, SHA-256
`96af2490fad31eee1bff38f90c682f160eb3f5232b52fedd0ab7f146df8ca784`;
signer fingerprint printed from the signed file
(`keytool -printcert -jarfile`) =
`7E:04:7E:DA:AF:EB:32:10:6C:D3:B9:D3:EB:23:28:1A:B9:B0:97:EC:5D:F2:70:7C:1E:1C:71:E3:83:14:0B:46`
— the upload key, exact match; `jarsigner -verify`:
jar verified; BundleConfig + BUNDLE-METADATA +
base/dex present.** GitHub release v234 carries
APK + AAB.
**Frozen vectors, from this side:** `md5sum -c`
against Engine's 0.18.0 baseline
(`scratch-0180-baseline-md5.txt`): **25/25 OK**;
the new `settingssync-vectors.txt` is additive
(md5 `a973362342fcd78f75e824bf05abd543`, matching
Engine's handover).
**RIG STATUS (Barney's rule, 30 Dec 20:25 — a fix
is not verified on JVM evidence alone while the
rig is available):** S1 and S2 are both
**device verdict outstanding**. Their rig legs run
in tonight's sweep stream on this sealed build
(S1: MY-dark board photographed on the AVD against
the v233 before-board; S2: the strip measured on
the AVD). Nothing in this handover claims either
fix verified; the JVM + render evidence below is
what it is. Neither section is rig-unverifiable —
both paths run on the AVD; Izzy's phone remains
the final verdict for both.

### S1 — Material You DARK contrast (trace Finding 2)

One role change, inside the MY branch of
`duoThemeBase` ONLY (`MainActivity.kt`): in the
dark register, `tileBg` (the category card) now
derives from `dynamic.surfaceContainerHigh` at
the same .82 alpha instead of
`dynamic.primaryContainer` @ .82. The plate
(`iconBg`, PC @ .72), the icon bitmap's own PC
ground with its onPrimaryContainer glyph (M3's
designed pair — not the defect), and the dock
(PC @ .88, the M3 dock idiom) are untouched; the
LIGHT register's mapping is byte-identical
(V234Test.myLightUnchanged pins the PC @ .82
card and the v227 M-PLATE plate blend); every
fixed scheme is byte-identical (spot pins in
V234Test, full pin set stands in V227Test C5).
Guard 6: no option removed or re-meaned — the
MY structure (dynamic roles, per-seed) is
unchanged; one role's source family moved in
one register.
**The missing assertions now exist**
(V234Test.myDarkAdjacencyFloorsPerSeed): MY-dark
card↔plate (both the bitmap ground and the
iconBg role composited through the cell),
dock↔card and field↔card at the §13.4 dark floor
(MCD ≥ 16), executed per palette over five
representative M3 dark palettes (the baseline
scheme + green/blue/warm/grey seed families;
the green row's surface and primaryContainer
are Izzy's measured device colours verbatim).
**Render proof (the gate):** headless JVM/AWT
colour-stack boards drawn from the compiled
app's own `duoTheme()` values, one per palette,
filed with driver source at
`ecosystem/design-system/refresher-renders/v234/`
(`V234RenderBoards.kt`, 5 boards +
`boards-v234-values.txt`). Computed separations
(before, from the trace, on Izzy's colours:
card↔plate 4, dock↔card 3, floor 16):

| palette | field↔card | card↔plate (bitmap) | card↔plate (role) | dock↔card |
|---|---|---|---|---|
| baseline | 20 | 95 | 64 | 81 |
| green (Izzy) | 20 | 46 | 28 | 38 |
| blue | 20 | 71 | 46 | 60 |
| warm | 20 | 79 | 52 | 67 |
| grey | 21 | 51 | 32 | 42 |

Every asserted pair clears the floor on every
palette. Boards are colour stacks, NOT device
screenshots; the rig photograph (tonight's
sweep) and Izzy's phone are the visual verdict.

### S2 — Overlay Library ↔ dock seam (trace Finding 1)

Geometry inside `LibraryOverlayActivity` /
`Taskbar` / `Island` only; the capsule, the
home pager and the in-app Library are untouched
(its 14dp seam is a different, lesser term —
out of scope per the trace). Term by term
(bottom dock; band = ceil(110 + framePad)):

| term | before | after |
|---|---|---|
| Band slack (band top 110 vs dock surface top 104 = 12 + 92) | 6dp of band painted dark above the dock surface | **0** — new `LIBRARY_DOCK_SLACK_DP = 6`, derived from the HomeData constants and pinned against them in V234Test; `libraryBottomExclusionDp(band) = band − 6`, so the Library window's bottom edge lands EXACTLY on the dock surface's top edge |
| Retract handle seat (`libraryRetractHandleBottomPadDp(false)`) | 10dp (2 + the v112 window-extension inset) above the window's bottom edge | **2dp** — the v111 seat, now measured from an edge that sits on the dock surface itself |
| Navigation double-count | content box applied `.navigationBarsPadding()` inside a window whose band already carries the bottom frame pad — grid + handle floated up by the delivered inset (~6dp on Izzy's phone) | **0 for the bottom dock** — the pad now applies only when `sideDock` (whose window runs the full display height and needs it); the status-bars pad is unchanged |
| Content reserve (`libraryRetractBottomInsetDp("bottom")`) | 46dp (seat-top 38 + 8 frame gap) | **38dp** — the same v207 arithmetic on the new seat (2 + 28 pill = 30, + the 8dp frame gap, which survives as the visual frame gap inside the window) |
| Fallback exclusion (`LIBRARY_BOTTOM_BAND_DP`) | 126 | **120** (the same fallback in exclusion form) |

Total photographed seam ≈22dp (16 + nav term)
→ **2dp designed minimum** (the v111 handle
seat). The v112 question is answered in the
code comment at `libraryBottomExclusionDp`:
the black app strip v112 convicted cannot
reappear, because there is no longer any band
segment between the window and the dock surface
for the app underneath to show through — the
dock surface fills everything below the
window's edge. Side-dock geometry is untouched
(handle pad 0, reserve 34, side insets as
shipped). Executing proof: V234Test's
`dockSlackIsDerivedFromTheDockConstants`,
`overlayStackSitsFlushOnTheDock` (the full
stack re-derived at three frame pads: window
bottom == dock top, seam == 2),
`contentReserveFollowsTheNewSeat`,
`navPadAppliesToSideDocksOnly` (source pin) —
plus the re-oracled geometry pins below.
**Device proof OWED:** Izzy's phone (and the
rig measurement in tonight's sweep) — in both
nav modes, per the trace. Not claimed here.

### S3 — FOLDED: PlaceCard disclosure strengthening

Copy only (audit:
`launcher-placecard-disclosure-strengthening-queued-2026-12-30.md`).
The step-2 text in `PlaceCardSettings.kt` now
reads: "One more step: Boo(k) collects location
data to enable place cards to appear even when
the app is closed or not in use. Your location
is checked on this phone only — it is never
stored, never synced and never leaves this
phone. Android asks for this in Settings —
choose \"Allow all the time\" for Boo(k)." —
Google's template sentence shape carried
explicitly, the shipped honest facts kept, the
Settings instruction kept. HU translated truly;
the other languages' entry for this string was
already blank-to-English and stays so. No
behaviour, flow or permission change.
Source-pin test:
V234Test.placeCardStepTwoCarriesTheStrengthenedSentence
(the strengthened sentence is the shipped
step-2 text; the old sentence is gone).

### S-CORE — BookCore 0.18.0 re-vendor (fold-if-safe)

Safety test, from this side: Engine's
SETTINGSSYNC-HANDOVER records the brick as
purely additive (dedicated `app-settings`
category outside the frozen enum; LogCore /
PublishCore carriage wiring; WipeCat SETTINGS
namespaces gain `app-settings`); every
pre-existing frozen vector file is
md5-identical to the 0.18.0 baseline (25/25
verified above); the full suite stands at the
named baseline with zero new failures after the
two disclosed V222 re-oracles the brick's one
behaviour-visible change forces (below). The
seven standing core-version pins re-oracled
0.17.1 → 0.18.0 (V196/V215/V224/V225/V226/
V227/V228), value only. **No SettingsSync
consumption in this build** — the Launcher's
schema declaration, authoring and restore offer
are Engine's per-app adoption sections (AC-1/2/3)
and are NOT folded here; this section is the
re-vendor only, on the v227–v233 precedent.

### Disclosed re-oracles (test-side only, except as noted)

- **V222Test.step4Section15Matrix (×2)** — core
  0.18.0's WipeCat addition moves the §15
  settings matrix and the wipe-guard string by
  exactly one namespace (`app-settings`,
  guard-stamped 2000). Engine's handover
  believed the addition "pinned by no suite";
  this matrix is the pin. Commits `298b1ee`,
  `d5a399d`.
- **Geometry pins** — V110Test.libraryGapAboveSearchPill
  (exclusion 110/134 → 104/128), V112Test
  .libraryBackdropCoversGapStrip (134 → 128;
  reserve 46 → 38; handle seat 10 → 2),
  V207Test.libraryReserveMatchesThePillSeat
  (seat 10 → 2; reserve 46 → 38), V105LibraryTest
  .retractHandleClearsHeaderAndTiles (reserve
  46 → 38). Each carries a v234 RE-ORACLE
  comment naming S2 as the deliberate change.
- **Version pins** — V223Test.versionIs233 →
  versionIs234, V229Test.versionIs233 →
  versionIs234 (the standing current-build pin
  precedent).
- **Core pins** — the seven 0.17.1 → 0.18.0
  pins (S-CORE above).

### Seal incidents, plainly

- The laptop's Gradle test-executor run read
  **1137/43**: the 12 baseline + 31
  working-directory failures (the Gradle test
  JVM does not run from the clone root, so the
  source-scan tests cannot find their roots —
  the v225 trial's environmental family). The
  suite of record is the JUnitCore harness run
  from the clone root (the v233 route), which
  reads 1137/12. A workingDir init script was
  tried first and did not move the test JVM's
  directory; the harness route was used instead.
- The harness's first run read **1137/14**: the
  two V222 extras. step0's envelope failure was
  environmental — the laptop clone's
  `harness/fixtures` had been CRLF-converted by
  git checkout (every fixture md5 differed);
  tar-syncing `harness/` byte-exact from the VM
  fixed it. step4 was the genuine 0.18.0
  re-oracle above (two assertions, fixed in
  two passes — the guard string only surfaces
  after the matrix assertion passes).
- The render-board driver took four attempts
  to stand up on the laptop (embeddable-compiler
  classpath assembly: stdlib, reflect 2.0.21,
  coroutines, then a reduced classes.jar
  classpath when the full test classpath
  overflowed the Windows command line; the
  Android unit-test classpath has no java.awt,
  as the v229 driver notes — the driver is
  compiled standalone and run on a plain JVM).
  The boards and values above are from the
  completed run.
- One nohup-launched test run died silently
  with its SSH session (the LAPTOP-BUILD lesson,
  re-learned): all long laptop phases were run
  in the foreground-with-log pattern after that.
- No idle Gradle daemons at seal (laptop +
  VM); the laptop clone carries one uncommitted
  artefact by design (none — the driver lives
  in the design-system folder, not the clone;
  a temporary copy placed in the clone's test
  tree for one compile attempt was removed).

### Acceptance (Barney / Izzy)

1. **Izzy, Material You dark (S1):** open the
   App Library over an app — category cards,
   the icon plates inside them and the dock
   must read as three separate surfaces, on her
   green seed and after a wallpaper change.
2. **Izzy, the seam (S2):** the dark strip
   between the Library's retract handle and the
   dock should be gone (2dp seat remains by
   design) — in gesture navigation AND in
   3-button navigation if she can switch.
3. Place cards settings: the Location step-2
   text shows the new wording; the permission
   flow is unchanged.
4. Fleet sanity: same-device sync unchanged
   under core 0.18.0.
5. Rig legs (tonight's sweep): S1 AVD board
   vs the v233 before-board; S2 strip measured
   on the AVD — reported by the sweep, not here.

# Boo(k) Launcher handover - v233 (0.233.0 / 239)

## v233 — ONE MERGE LAW ADOPTED (BookCore 0.16.0 content, core 0.17.1) + PRIVACY WORDING

**✅ SEALED — laptop + VM split, 30 Dec morning** (Barney:
"Continue with building"; laptop window granted to 21:00 with
the Launcher's first claim). Code and the gate re-verification
were yesterday's work (29 Dec: the adoption written into the
tree uncommitted; the §5 checklist re-verified against the
landed 0.17.x core — addendum in
`ecosystem/audits/launcher-0160-adoption-prep-2026-12-29.md`,
GATE PASSED). Today's seal: completeness audit against the
prep (below), V233Test written to the prep's §2 plan, the
privacy-wording fold-in applied, then compile + targeted +
full suite + assembleRelease ON THE LAPTOP (clone toolchain
verified intact; tree + core tar-synced from the VM, file
lists identical 236/236 app/src files; git pull only, never
reset --hard; the Play upload keystore never left the VM),
and the AAB landed post-seal via route 3 (laptop bundle,
VM jarsigner signing — the upload key never left the VM);
see the AAB paragraph below.
**Suite at sealing: 1125 run / 12 failures = the named
baseline verbatim, ZERO new** (the line's JUnitCore harness
from the clone root; 1125 = v232's 1114 + V233Test's 11, all
passing; the 12: LogicTest.noUntranslatedTrKeysV60 — its
message read at seal: no v233 string in the list (both new
privacy strings carry I18n entries) —
V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey, exactly
the baseline six keys, V160Test.pairedDeviceLastVerifiedRoundTrip,
V163Test.visualWindowNeverTouchable, V164Test.dotsWindowed,
V164Test.thresholdAndVersion, V166Test.capsuleFullyOpaque,
V168Test.solidOpaqueEveryTheme, V170Test.solidArgbEveryTheme,
V177Test.versionIs183, V178Test.versionIs184,
V179Test.versionIs185).
**APK:** `book-launcher-v233.apk` (7,210,237 B) SHA-256
`502750c6ff6f967d8e381a4be292ec87848463d9d7a5d3cac01edad8c80de88c`
— signer verified on the VM after pull-back = the pinned
sideload cert `b0421d87…25abc`; vc239 / 0.233.0 (aapt2).
**AAB — LANDED via route 3 (30 Dec, post-seal amend; this
paragraph supersedes the pending disposition recorded at
seal time):** the Play bundle did not land in the seal
itself. Four VM attempts on 30 Dec: two OOM-killed inside
compilePlayReleaseKotlin under fleet-wide memory pressure
(the cell's 6GB shared limit; the fleet's post-restart
rebuild wave held load at 12–28 for hours), one killed by a
VM service restart mid-compile, and the fourth — launched
with the laptop's compiled playRelease outputs synced into
the tree (the laptop compiled the variant in 1m 31s) —
found the task not up-to-date across the path change and
re-entered the compile. A fifth VM retry (fired 12:09)
survived compilePlayReleaseKotlin and died OOM-killed
inside minifyPlayReleaseWithR8 — the sixth VM bundle
failure across v232/v233; the binding constraint is VM
RAM, not CPU. HQ then directed **route 3**, which moves
neither the key nor the fleet: (1) `:app:bundlePlayRelease`
(PlayRelease lintVital exclusions) ran ON THE LAPTOP
(BT1995M) against this exact tree — the clone's app tree
was md5-verified identical to the VM tree at `a21fc31`
(240/240 files) with its synced core at **0.17.1**, the
version this seal shipped — producing the bundle UNSIGNED
(the laptop holds no `release.properties`, by design; no
dummy key was needed and no signature-strip step arose);
(2) the unsigned bundle (7,378,827 B, SHA-256
`5480c012fbe9bb3e17fd5837b67c54fd2fcb6d4c1b2da02f4a9bdb052dda0e7f`)
came back to the VM; (3) the VM signed it with the real
upload key via `jarsigner` (an AAB is JAR-signed — the
same mechanism Gradle uses under the hood), the passwords
read from `release.properties` into environment variables
inside the signing script only, never printed; the
keystore never left the VM. **Signed AAB:
`book-launcher-v233-play.aab`, 7,398,244 B, SHA-256
`1e6649cc11b4e409bbd3f23d3910fa5d7847ebcb2bb441edfa268c87cd3474ad`;
signer fingerprint printed from the signed file
(`keytool -printcert -jarfile`) =
`7E:04:7E:DA:AF:EB:32:10:6C:D3:B9:D3:EB:23:28:1A:B9:B0:97:EC:5D:F2:70:7C:1E:1C:71:E3:83:14:0B:46`
— the upload key, exact match; `jarsigner -verify`: jar
verified (self-signed/no-timestamp warnings are the upload
key's normal shape); bundle manifest reads
com.walhsys.foldduo / 0.233.0; base/dex +
BUNDLE-METADATA present.** The AAB has joined GitHub
release v233 alongside the APK. Release takes it under
Barney's explicit authorisation (30 Dec 12:13, "V233
accepted push") and the standing no-verdict publishing
order.
**Frozen vectors, from this side:** `md5sum -c` against
Engine's 0.17.1 baseline (`scratch-0171-baseline-md5.txt`):
25/26 OK — the sole deviation is `extraction-vectors.txt`,
the post-baseline 0.17.1 extraction regeneration named in
the prep's gate addendum. No other deviation.

### S1 — Authoring (§1a of the prep; route (a) as recommended)

`LearningStore.setDontSuggest` — the only concept-explicit
authoring seam — keeps its local ledger write FIRST and
unchanged (the user's word stands on this device no matter
what sync does; the local snapshot keeps carrying the state
as legacy-tier evidence), then authors the fleet act through
the v231 seam: `authorFeedback(CONCEPT,
conceptFeedbackSubject(conceptId), DONT_SUGGEST /
ALLOW_AGAIN)`. Subject from the core (a HASH, never a raw
concept id); the record is built by the seam's existing
`authoredFeedbackRecord` — route (a); route (b) (reworking
the chain append) was not needed: V233Test's equivalence pin
executes the seam-built record against
`buildConceptFeedbackUpdate`'s output field-for-field.
Concept Not-now authoring: no Launcher surface authors it
(pre-existing; out of scope, as the prep states).

### S2 — The gate switch (§1b; the old read path DELETED)

Site 1 (profile): `MergedProfileCache.merged` now constructs
through the core's `mergedConceptProfile` over the unified
fold; the direct `ConceptMerge.merge` profile read is
DELETED (the one deliberate exception stands, as the prep
named it: `restoreUndoneCopy`'s own-origin weights rebase,
which is not a profile read). The cache fingerprint extends
by the persisted feedback-updates text — without it a newly
landed ALLOW_AGAIN would not invalidate the cached profile
(the defect re-forming inside the new law); the unified fold
recomputes only on fingerprint change (V233Test §2.7
executes both directions). `LearningStore.mergedProfile`
passes the store's feedback text in; no new storage, no new
pref keys.
Site 2 (search gate): `searchSuppression`'s concept leg now
calls `feedbackGateForConcept` (hashing inside) over the
COMBINED state `searchFeedbackState` builds — the plain
fold's non-CONCEPT acts (the HOST leg, unchanged) plus the
unified fold's concept winners — assembled in
`launcherIntentScorer` from the snapshot list
`LearningStore.profileSnapshots` exposes (the cache's own
parse; nobody re-parses), memoised on content change in the
FeedbackStateMemo pattern. Publishing is UNCHANGED: `z:`/`u:`
keep being emitted and parsed — they are the legacy tier's
evidence (prep §1c).

### S3 — Privacy wording (HQ-settled fold-in; its own section)

Settled by HQ on the verbatim text under Barney's 29 Dec
21:52 instruction ("make recommendations and run those");
exact strings, before → after:
- Line 1 — Intent Engine header (IntentUi.kt:109):
  "Everything stays on this phone. No account, no analytics
  upload." → "No account, no analytics, no server — your
  learning stays yours, synced encrypted between your own
  devices only."
- Line 2 — About privacy line (MainActivity.kt:19767):
  "Privacy: personalisation is calculated and stored only
  on this phone. No account, no tracking, nothing is
  uploaded — the only network traffic is fetching the RSS
  feeds you chose." → "Privacy: personalisation is
  calculated on your devices and stored only on them. No
  account, no tracking, no server — if sync is on, it
  travels encrypted between your own devices and nowhere
  else; the only other network traffic is fetching the RSS
  feeds you chose."
Grounds (HQ's): the old locality claims are false under
default-on fleet sync; the true claims (no account, no
analytics, no tracking, no server) are kept. HU translated
truly for both; the other languages' entries for these two
strings are blanked to the new English rather than left
stating the old claim (the v231 falsehood-correction
precedent). Reversible on Barney's word.

### S-CORE — BookCore 0.17.1

The tree compiles the core from source; v233 ships 0.17.1
(the 0.16.0 One Merge Law content included unchanged —
ConceptMergeLaw.kt byte-untouched since its phase-1
landing; 0.17.0 Registry Completion and the 0.17.1
extraction regeneration folded under the standing rule,
neither touches the adoption's surfaces). The seven
standing core-version pins re-oracled 0.17.0 → 0.17.1,
disclosed below.

### Proof — V233Test (11 tests, all executing)

The prep's §2 plan, item for item: (1) THE ACCEPTANCE TEST
— the v231 divergence case in both directions, through the
app's own MergedProfileCache and the production combined
gate state (an ALLOW_AGAIN newer than a legacy ban's first
appearance lifts it in the profile AND at the gate; an
older one does not), plus the republication variant
executed at the app level: the store's v216 content gate
(`remoteSnapshotReplaces`) refuses the identical-content
republication, so the stored evidence keeps its
first-appearance stamp. (2) Authoring shape + the route-(a)
equivalence pin + no-raw-subject scan + the seam called
exactly once. (3) LWW arrival-independence, both directions.
(4) The real-before-synthetic exact tie. (5) Legacy-only
equivalence with the old ConceptMerge profile (same
dontSuggest set, same effectiveWeight for every concept at
four instants, incl. the dontSuggest-shadowed not-now).
(6) Forgery folds to nothing (wrong key, forged lift
against a real legacy ban, tampered subject) through the
profile. (7) Gate specifics (legacy ban, not-now window and
release, authored ban with no weights anywhere, unknown
hash inert). (8) Cache invalidation on a feedback-text
change, mergeCount pinned. (9) Wipe semantics as designed:
authored acts cleared, legacy tier from surviving snapshots
still applies. Plus the adoption wiring pins.
Targeted neighbours at seal: V233Test 11/11, V231Test 14/14,
V227Test 23/23 (48 run / 0 failures).

### Disclosed re-oracles (test-side only; no product code)

- V231Test's stop-pin flip (the prep's named re-oracle):
  `authoringWiring` now asserts LearningStore DOES author
  via the seam with `conceptFeedbackSubject(conceptId)`.
- V230Test's concept-leg fixtures re-authored through
  `buildConceptFeedbackUpdate`, its gate state assembled as
  the production combined state (assertions unchanged); and
  at seal, `feedbackGateWiring`'s bridge pin re-oracled
  from `fleetFeedbackStateCached(syncStore)` to
  `searchFeedbackState(syncStore,` — the wiring it guards
  is the thing v233 changed.
- V229Test.versionIs232 → versionIs233 (239 / 0.233.0) —
  the standing current-build pin precedent; V223Test's
  carrier pin renamed the same way by the build.
- The seven core-version pins 0.17.0 → 0.17.1 (V196, V215,
  V217, V223, V224, V225, V226, V227, V228 families).

### Seal incidents, plainly

- The VM bundle storm (30 Dec): two bundle attempts
  OOM-killed inside compilePlayReleaseKotlin, one
  compile-only attempt killed by a VM service restart, and
  one wedged attempt I killed myself after 15 minutes with
  no daemon and no tasks (a thread dump later showed the
  relaunched equivalent was in fact crawling through
  build-logic compilation at ~7% CPU share — the kill was
  premature, harmless, and is recorded as mine). The
  laptop-compile hedge (compile on BT1995M, sync app/build,
  bundle on the VM) failed on Gradle's path sensitivity:
  the synced outputs were accepted for the resource tasks
  but compilePlayReleaseKotlin re-executed. Full account in
  the AAB paragraph above.
- The first laptop suite attempt read the STALE runtime
  jar (the line's known trap): four V233Test failures, all
  attributable to it (the pre-v233 MergedProfileCache /
  searchSuppression in `bundleDebugClassesToRuntimeJar`'s
  jar). Refreshed `:app:bundleDebugClassesToRuntimeJar`,
  re-ran — targeted 48/0.
- The first full-suite run read 1125/14: the named 12 plus
  the two missed re-oracles above (V229Test.versionIs232,
  V230Test.feedbackGateWiring). Both fixed as disclosed
  re-oracles; the sealing run then read 1125/12.
- My own acceptance-test fixture was corrected once: the
  first republication variant modelled a re-stamping
  publisher, which the shipped v216 content gate makes
  impossible; the variant now executes the gate itself
  (see Proof). No product code changed for any of these.

### Barney's acceptance script (v233)

1. **The two-device concept check (the headline):** on one
   phone, Settings › Intent Engine › Learned interests ›
   Forget a topic. On the other phone, confirm the topic is
   vetoed there too (search/predictive treat it as banned).
   Then Allow again on the SECOND phone — and confirm the
   FIRST phone lifts the ban (its Learned interests and its
   search agree), without touching the first phone's own
   Forget state again. The newer word wins, both ways.
2. Same-device sanity: Forget a topic, watch it leave the
   suggestions; Allow again, watch it return. No restart
   needed at any point (the cache invalidation is the
   mechanism — a stale verdict after either act is the
   failure shape).
3. Privacy wording: Settings › Intent Engine header reads
   "No account, no analytics, no server — your learning
   stays yours, synced encrypted between your own devices
   only."; the About privacy line reads as in S3 above.
4. Regression sweep: search top-row first taps, the shelf
   scroll, the capsule, PlaceCard settings — untouched by
   this build; anything off there is a new report, not a
   known cost.
Honest limit: the two-device check (item 1) is the device
proof; everything above it in this section is code- and
test-verified only. A pre-0.16.0 sibling (an un-updated
Browser) does not honour an ALLOW_AGAIN until it adopts —
the prep's R4 asymmetry, inherent, resolving per device as
each app adopts.

---

## v232 — PLACECARD CAPSULE SECTION: the WALLET_MOMENT type gets its first producer

**✅ SEALED — ON BARNEY'S LAPTOP (BT1995M), 29 Dec evening, under
HQ's laptop-seal commission.** The environment block recorded
below was real; Barney granted a laptop window (until 21:00) and
the seal ran there, where Gradle is local and unaffected. The
laptop toolchain (wiped by the 28 Dec reset incident) was restored
from the `dl` cache per LAPTOP-BUILD.md (~10 min: JDK
Temurin-17.0.21.1+2, Gradle 8.14.3, SDK platform 36 +
build-tools 35.0.0; sideload keystore re-copied from the VM and
hash-verified `8f3d1765…`; the Play upload keystore and
release.properties NEVER went to the laptop, per the standing
rule). Tree + core were tar-synced from the VM (the source of
truth); file lists verified identical (235/235 app/src files).
**Suite at sealing: 1114 run / 12 failures = the named baseline
verbatim, ZERO new** (the line's JUnitCore harness, run from the
clone root on the laptop — the same instrument as every VM seal;
the 12: LogicTest.noUntranslatedTrKeysV60,
V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey — its message
read at seal: exactly the baseline six keys, no v232 key —
V160Test.pairedDeviceLastVerifiedRoundTrip,
V163Test.visualWindowNeverTouchable, V164Test.dotsWindowed,
V164Test.thresholdAndVersion, V166Test.capsuleFullyOpaque,
V168Test.solidOpaqueEveryTheme, V170Test.solidArgbEveryTheme,
V177Test.versionIs183, V178Test.versionIs184,
V179Test.versionIs185). 1114 = v231's 1085 + V232Test's 29 (the
builder's "27" undercounted its own class; the class carries 29
tests, all passing). **APK:** `book-launcher-v232.apk`
(7,193,853 B) SHA-256
`75ea01bef9ef858e40b3668822f1cb87af23f67ab4df8f19b6d11302dfc0a513`
— laptop-side and VM-side hashes identical after pull-back;
signer verification is the department's VM-side step.
**AAB — named disposition:** `bundlePlayRelease` does NOT run on
the laptop (upload key never leaves the VM); the Play bundle is
**pending on the VM once Barney's other_tcp switch lands** (his
15:05 choice; the flip had not taken effect at seal time). The
GitHub release v232 carries the APK; the AAB joins it when the VM
bundle lands.
**AAB — route-3 outcome (30 Dec, post-seal amend):** route 3
(laptop bundle + VM jarsigner signing — the route that landed
v233's AAB the same day) was assessed for v232 and **STOPPED on
core provenance**: v232 sealed against **BookCore 0.17.0**, and
that source tree no longer exists anywhere reachable — the VM's
shared-core now reads **0.18.0**, the laptop's synced core reads
**0.17.1**, `scratch-0170/` preserves only logs and the frozen
vector-output md5s (26 files), the core tree is not a git
repository, and a workspace-wide search found no other core
copy. The 0.17.0 → 0.17.1 delta is real code (the
ExtractionCore `CodeExtractor` stack-overflow rewrite,
EXTRACTION-STACKOVERFLOW-HANDOVER.md), so bundling `ffc0cde`
against 0.17.1 or 0.18.0 would produce an AAB whose core
differs from the sealed v232 APK — a different artefact under
v232's name. The named path back, for HQ/Engine to judge: if
Engine re-derives a verified 0.17.0 tree (their 0.17.1 phase-2
method re-derived byte-identical edits from the record once
already) and it checks against the frozen 0.17.0 baseline
(`scratch-0170-baseline-md5.txt`), route 3 applies to v232
unchanged. Until then the v232 AAB stays owed; Barney's push
authorisation (29 Dec 17:39) stands recorded against it.
**AAB — LANDED via route 3 (30 Dec, post-seal amend; this
paragraph supersedes the "stays owed" disposition above):**
Engine re-derived the BookCore **0.17.0** source tree
(`~/workspace/ecosystem/shared-core-rederived-0170/`,
copy-derived; the live 0.18.0 tree untouched; archived jar at
`shared-core/dist-archive/bookcore-0.17.0.jar`) and it
verifies against the frozen 0.17.0 baseline — the named path
back, taken. Execution, the v233 route unchanged: (1) the
laptop clone (BT1995M) was brought to `ffc0cde` by git
checkout of the commit (the tar-synced content paths restored
to HEAD first, the untracked later-version files removed;
never `reset --hard`; the toolchain/signing real directories
untouched) — versionCode 238 / versionName 0.232.0 confirmed
in the clone; (2) the clone's core was replaced with the
re-derived 0.17.0 tree (`kotlin/` deleted and re-synced;
laptop-side `BookCore.VERSION` reads 0.17.0; the synced tree
md5-verified byte-identical to the VM's re-derived tree,
202/202 files); (3) `:app:bundlePlayRelease` (PlayRelease
lintVital exclusions) ran on the laptop — BUILD SUCCESSFUL
in 4m 26s — producing the bundle UNSIGNED (`keytool`: "Not a
signed jar file"; the laptop holds no `release.properties`,
by design); (4) the unsigned bundle (7,371,899 B, SHA-256
`4b95d088e1adc0874e2cfa9567d12a05d9a38311bb61bb9097f582d6763b93d9`)
came back to the VM; (5) the VM signed it with the real
upload key via `jarsigner`, the passwords read from
`release.properties` into environment variables inside the
signing script only, never printed; the keystore never left
the VM. **Signed AAB: `book-launcher-v232-play.aab`,
7,391,320 B, SHA-256
`a3d71a1b325ce18910e13ca2229b6fb9093170b014701930df3670dfc64f980d`;
signer fingerprint printed from the signed file
(`keytool -printcert -jarfile`) =
`7E:04:7E:DA:AF:EB:32:10:6C:D3:B9:D3:EB:23:28:1A:B9:B0:97:EC:5D:F2:70:7C:1E:1C:71:E3:83:14:0B:46`
— the upload key, exact match; `jarsigner -verify`: jar
verified (self-signed warning is the upload key's normal
shape); zip integrity OK; bundle manifest reads
com.walhsys.foldduo / 0.232.0; base/dex + BUNDLE-METADATA
present.** The AAB has joined GitHub release v232 alongside
the APK. Release takes it under Barney's authorisation
(29 Dec 17:39, "Launcher push please"). The laptop clone was
restored afterwards (v202 tip; core re-synced from the VM's
live 0.18.0 tree), leaving BT1995M fleet-current and clear.
**Seal-time fixes and re-oracles, all disclosed (none hidden):**
(1) IntentUi.kt — the PlaceCard long-press menu's three
trailing-lambda `MenuRow` calls could not compile (`act` is not
the last parameter; `rawSubtitle` is) — the lambdas moved inside
the parentheses; calls, order and acts unchanged. This was the
v232 code's first-ever compile (the VM seal never ran).
(2) V232Test.panelInstrumentsUntouched pinned the wrong files —
the instruments live in PredictiveAdapter.kt / DiagLog.kt
("activity-down host="), exactly as V230Test pins them; the pin
was corrected to the real files, instruments untouched.
(3) Core advanced past the builder's seal-check: 0.16.0 landed,
then **0.17.0 (Registry Completion)** — folded at seal under the
standing fold-if-safe rule. Re-oracles: the seven core-version
pins 0.16.0 → 0.17.0 (V196/V215/V224/V225/V226/V227/V228);
V153SyncTest sibling count 2 → 4 and V157Test's registry block
(3 → 5 rows; the original three remain full sync peers, the
Keyboard/Wallet completion rows are recognition-only,
syncService = false; provider list + cert pins extended with the
core's cross-checked values); V136ExportTest counts 75 → 81 and
224 → 230 (v232's own six classified place-card keys — the
builder classified them but missed both count pins).
(4) V193Test — WALLET_MOMENT got its first producer in this very
build, superseding two v193 pins exactly as v194 superseded
MORNING_BRIEFING's: registryProducersAreOnlyRealSources now
asserts the producer exists, and producerlessTypesNeverRender
inverts (a 1.0 WALLET_MOMENT candidate renders; all four types
now have real producers; the gate itself is unchanged).
(5) V231Test.consumptionWiring re-pinned: v232's pullStateLog
appends the place-card updates after the feedback updates, so
the needle's closing `))` became `) +` — the feedback leg is
byte-identical, the expression continues.
Frozen vectors vs Engine's 0.17.0 baseline
(`scratch-0170-baseline-md5.txt`): **25/26 OK**; the one
deviation is `securitycore-vectors.txt` — a deliberate,
additive re-freeze (106 → 122 lines) named in
REGISTRY-COMPLETION-HANDOVER.md itself; the baseline file
predates it. Core shipped in the sealed tree: **BookCore
0.17.0**. The 0.16.0 ADOPTION was not folded into v232 (Q10:
it proceeds as its own build, v233).

**⚠ SEAL BLOCKED — ENVIRONMENT (named plainly, 29 Dec ~13:50;
historical — superseded by the seal record above).** All
code, tests, changelog and docs for v232 are written and sit in this
tree (uncommitted, on top of v231 `61e8656`). The Gradle phases
(compile, suite, assemble, bundle) could NOT be run by the builder
subagent: since the VM restart at ~13:16, every Gradle invocation
fails with "Could not receive a message from the daemon". Root cause
convicted by direct experiment, not inferred: **TCP connections
originated by Java processes from this subagent's sessions are
intercepted by the runtime's network policy and answered with a
denial payload** ("Other TCP connections is turned off for this
assistant. To allow it, ask the user to open Muse settings ->
Permissions -> Direct network protocols and switch other_tcp from
Deny to Ask."). Proven three ways: (1) a Java client connecting to a
Java server on 127.0.0.1 received the denial text instead of the
server's payload, and the server never saw a connection; (2) the
same test with Python on both ends passed untouched; (3) renaming
the java binary and re-parenting it under Python changed nothing —
the policy keys on the Java process. The Gradle client↔daemon link
is a Java TCP connection, so the daemon starts, writes its greeting,
is never contacted, and is removed from its own registry ~10 s
later (daemon logs 4114/4590/5490/6051/6937 all show the identical
signature). **To finish the seal:** either the other_tcp setting is
switched to Ask/Allow, or an agent whose sessions are not under this
policy runs the four Gradle phases. Everything below the per-section
verdicts is written and ready; the suite result, artefact hashes and
the AAB's printed signer fingerprint are the only missing pieces,
and the acceptance script is complete. Load/memory contention from
parallel department builds was present throughout but was NOT the
cause (the failure reproduced at load 2.4 with 2 GB free, and with a
trivial `gradle help` in /tmp).

**Commissioned state of the code (all in-tree):** versionCode 238 /
0.232.0 (build.gradle.kts, Changelog.kt CURRENT_VERSION_CODE + top
entry EN+HU, CHANGELOG.md, docs/play/release-notes.md +
data-safety.md v232 addendum). New files: PlaceCardLauncher.kt,
PlaceCardGeofence.kt, PlaceCardSettings.kt, V232Test.kt. Edited:
SyncLauncher.kt (store keys, consume point, pullStateLog,
SyncProvider capability method), IntentUi.kt (producer + card),
SettingsTree.kt (leaf), MainActivity.kt (settings branch + start
reconcile), IslandOverlay.kt (publish on service start),
FleetSecurityLauncher.kt (wipe clearer), Backup.kt (six DEVICE
keys), I18n.kt (30 entries, HU filled), AndroidManifest.xml (FINE +
BACKGROUND location, RECEIVE_BOOT_COMPLETED, trigger receiver).

### S-CORE — BookCore 0.15.0 surface: verdict SHIPPED (code)

PlaceCard module + PLACE_CARD FeedbackSubjectKind + `cardDisplayName`
consumed exactly as frozen in PLACECARD-HANDOVER.md. Frozen vectors
md5-verified from this side against Engine's post-0.15.0 baseline
(`scratch-0160-baseline-md5.txt`, 24 files): **24/24 OK, zero
deviations** — re-verified twice during the build window, including
after the core tree settled. Against the pre-0.15 baseline the only
difference is the named FB.kindWires re-freeze plus additive pins,
as commissioned. Disclosed re-oracle: the shared tree's
`BookCore.VERSION` already reads **0.16.0** (phase 2 in flight in
the tree; the app compiles core from source, so pinning "0.15.0"
was impossible without reverting core, which is not allowed) — the
seven core pins moved 0.14.0 → 0.16.0 (V196Test, V215Test,
V224Test, V225Test, V226Test, V227Test, V228Test). **0.16.0 fold
outcome (at the builder's seal-check): NOT LANDED** — there was
still no 0.16.0 handover file and no `conceptmergelaw-vectors.txt`
in the tree, so per the commission the app-side adoption was not
folded and PlaceCard ships alone. **Seal-time update (laptop
seal, 29 Dec evening):** 0.16.0 has since landed
(CONCEPT-MERGE-LAW-HANDOVER.md + conceptmergelaw-vectors.txt in
the tree) and 0.17.0 (Registry Completion) on top of it; the
sealed tree compiles **0.17.0** and the seal's re-oracles (see
the seal record at the top of this section) carry the pins to
it. The adoption itself still ships as its own build (v233),
per Q10 — it is not folded into v232.

### S1 — consumption + capability signal: verdict SHIPPED (code)

`PlaceCardLauncher.kt`: bindings merge at the existing sync consume
point beside feedback (fold-winner merge mirroring
`mergeFeedbackUpdates`, tombstones kept, category-filtered), ride
`pullStateLog` as themselves, resolve through core's
`resolvePlaceCardForPlace` (usage → authored-at → deterministic;
the app adds no pick of its own). The capability signal publishes
exactly {publisher, capable, publishedAt} via the new pin-gated
`SyncProvider.call` method `place-card-capability` (v228
verified-sibling pattern; unverified callers get code 0 +
SYNC_REASON_CERT_MISMATCH and no data; **publish-before-serve** so a
revocation observed since the last publish event is never served
stale). Device-local, never synced, DEVICE-classified for backup.
Publish events: consume, process start (MainActivity), capsule
service start, BOOT_COMPLETED, every reconcile, master-switch off
(writes capable=false via unregisterAll). **Q6 answer, named:**
capable requires master ON + FINE + BACKGROUND + registration live —
foreground-only is NOT "registration live" (a foreground-only
registration cannot fire while the user is elsewhere, so the Wallet
fires instead; the no-double-surface bias governs the ambiguous
moment only).

### S2 — geofence election: verdict SHIPPED (framework) / GMS leg STOPPED, named

Framework proximity alerts are the shipped universal backend — no
GMS dependency added; the app stays fully functional GMS-free.
Registrations derive from the fold (`geofenceRegistrations`),
reconcile idempotently (plan = set difference), clamp radius at the
100 m floor at the registration boundary (the record is never
rewritten; ~150 m default stands in core's guidance constants). No
polling, ever. **GMS leg — NAMED STOP:** the election seam, the
detection predicate (reflection over the Geofencing client +
GoogleApiAvailability, zero compile dependency) and the degrade law
(GMS only when elected && adapter-ready && not failed, else
framework — never zero backends) all ship and are executed in
V232Test items 21–22; the GMS registration ADAPTER itself is not
shipped, because driving the Geofencing client reflectively could
not be verified in this environment and wiring it unverified on the
registration path was judged not clean under the commission's
escape hatch. Consequence, honest: `activeBackend` is FRAMEWORK in
every election state in this build, and the settings honesty copy
names it.

### S3 — the capsule card: verdict SHIPPED (code)

First producer for WALLET_MOMENT, feeding `capsuleCardPlan`
unchanged (one card per type; relevance 1.0 while a trigger is
LIVE; §74 capsule and taskbar files untouched in shape). Dwell 60 s
continuous presence; early exit resets to zero; card lives while
the trigger is live; 3 h staleness cap. **Q3 tap contract as
shipped — consumed from the Wallet, not assumed:** the tap fires
`bookwallet://card/{cardRef}` (scheme "bookwallet", host "card",
one URL-escaped path segment carrying the cardRef exactly as in the
binding, nothing else), per Dept: Intent Wallet's contract note
`~/workspace/ecosystem/departments/intent-wallet/placecard-tap-contract.md`
(receiving end governs; implemented by Wallet v0.1.12: lock-first
with route continuation, suppressed bindings still open, no state
written on receipt). The tap records usage locally first and never
dismisses. ✕ = Not now (NOT_NOW_UNTIL +4 h, authored through
v231's `authorFeedback` seam). Long-press menu, verbatim and in
order: "Open card" / "Not now" ("Hide for this visit") / "Don't
show this card here" (DONT_SUGGEST on the binding via the
PLACE_CARD kind) / "Why this card?" (explains, authors nothing). No
place-wide or global entry. Card line: `cardDisplayName` when
present, else "Loyalty card — tap to open". **Named deviation:**
the menu renders INLINE (the capsule's established expansion
pattern — the card also runs in the overlay window, where a dialog
cannot), not as the spec's §8 sheet; entries, order, copy and acts
are verbatim.

### S4 — Settings: verdict SHIPPED (code)

Settings › Live Capsule › Place cards (the spec's "Pop-ups &
capsule behaviour" group is the shipped taxonomy's "Live Capsule"
top — the leaf joins it there, with the spec's group-row subtitle
"A card appears when you're at its place"). §9.6 explainer
verbatim; master switch (default ON; off unregisters everything +
publishes capable=false); honest Location row with the two-step
flow (FINE asked in context with its explainer; BACKGROUND via the
system settings page with its explainer; states re-read on
resume); the active backend NAMED in the honesty copy (framework:
"…can arrive a few minutes late"); Saved places list with "Show
again" (ALLOW_AGAIN) on suppressed rows. No "geofence"/"radius"/
"dwell" in any user-facing string (pinned in tests). Empty state
uses the island glyph — **named:** the DuoGlyph set has no ghost
glyph. Settings back-nav conformance: the leaf rides the existing
island SettingsCard branch, so the family ladder applies unchanged.

### S5 — feedback gate: verdict SHIPPED (code)

The PLACE_CARD fold gates the candidate per binding (gate wins
before relevance; a gated binding yields no candidate and no second
pick). V232Test executes the dismissal round trip (author → merge
into a second member's store → fold → suppressed), the
allow-again lift incl. reversed arrival, not-now expiry at the
boundary, and the forged/tampered act folding to nothing.

### Drawing-spec checklist lines 49–54 — line-by-line accounting

- **49 [D] dwell:** the dwell rule is implemented as a pure phase
  function and executed in tests (DWELLING at 30 s, LIVE at 61 s,
  exit clears the standing place's trigger only). The on-device
  leg (arrive, wait, card) is device-owed — see the acceptance
  script, item 1. NOT claimed as device-proven.
- **50 [D] staleness:** 3 h cap implemented and phase-executed in
  tests (STALE at 3 h + 1 s; candidate omitted, rest of plan
  unchanged). Device leg owed. NOT claimed as device-proven.
- **51 [R+D] dismissal weights:** implemented exactly — tap =
  open + usage, never dismissal; ✕/swipe-equivalent + menu
  Not now = NOT_NOW_UNTIL +4 h; Don't show = DONT_SUGGEST; the
  two named faults are absent by construction (no tap-dismiss
  path exists; no place-wide/"stop all" menu entry exists) and
  the menu contents are order-pinned in V232Test. [R] leg
  executed; [D] leg device-owed.
- **52 [R] long-press menu:** entries, order, subtitles and acts
  verbatim from §6.6/§9.3, order-pinned in tests; "Why this
  card?" authors and dismisses nothing (code path has no
  authoring call). The §8-sheet presentation is the named S3
  deviation (inline expansion instead); copy and acts are the
  spec's.
- **53 [R] §9.6 settings:** page built to the spec's letter
  (explainer, switch form, Location row states, Saved places,
  Show again); the forbidden-words fault is ABSENT and pinned
  (the honesty-copy test scans for geofence/radius/dwell; the
  page's rendered strings carry none).
- **54 [D] cross-surface parity:** one gate, one fold — the
  Launcher reads the same PLACE_CARD fold the Wallet reads, and
  the capability signal is the election's published half. The
  two-device/two-app leg is device-owed (acceptance script item
  6). NOT claimed as device-proven.

### Test gate — EXECUTED AT THE LAPTOP SEAL

V232Test.kt is written to the prep's named plan: 29 tests covering
items 1–24 (resolution passthrough, no-binding cases, tombstone,
gate acts + boundaries + forgery, plan integration + scoping,
round trip + local-first, signal shape/freshness/never-synced,
registration mirror + idempotence, capability truth table, backend
election + degrade law, honesty copy, radius clamp) plus the Q3
URI form, the card-line fallbacks, the store merge round trip, the
spec-surface pins and the standing panel-instrument pin (corrected
at seal to the instruments' real files — see the seal record).
**Full suite at sealing: 1114 run / 12 failures = the named
baseline verbatim, ZERO new** (JUnitCore harness from the clone
root, the line's sealing instrument; V232Test 29/29 passing in
its targeted run and in the full run). A diagnostic Gradle-executor
run on the laptop read 1114 / 54 before the harness run: the 42
extras were individually attributed — the Windows
working-directory source-scan family (the trial's documented
environmental set, resolved by the harness's repo-root cwd) plus
the pin set the seal then re-oracled with disclosure (above).
Core pins re-oracled as disclosed in S-CORE and the seal record;
current-build pins moved to 238 / 0.232.0 (V223Test.versionIs232,
V229Test.versionIs232).

**Barney's acceptance script (v232)** — headed by the feature's
acceptance gate, device-owed:
1. **At Tesco (the acceptance gate):** with a place saved on your
   Tesco card in the Wallet and Place cards ON here, arrive and
   stay a minute — the card appears in the capsule with the card's
   name; tap it: the Wallet opens on the card's code, ready to
   scan. Walk past the shop front instead: no card.
2. Leave within the first minute, come back: the minute starts
   again — no card until a full minute has passed.
3. ✕ on the card: it hides and stays hidden for four hours at that
   place. Long-press → "Don't show this card here": it never
   appears at that place again until you tap "Show again" for it
   under Settings › Live Capsule › Place cards.
4. Long-press → "Why this card?": it explains, and nothing is
   hidden or changed by reading it.
5. Settings › Live Capsule › Place cards: turn the switch off —
   no card at the next place, and the Wallet's own notification
   takes over there instead (the two never double up). Turn it
   back on: the capsule leads again.
6. Cross-surface parity: dismiss the card here ("Don't show this
   card here"), then check the Wallet at the same place — its
   unprompted surfacing is suppressed too; tapping the card in
   the Wallet still opens it (dismissal governs surfacing, never
   an explicit tap).
7. Fresh-install honesty: deny the location prompts — the Place
   cards page says plainly what is missing, nothing crashes, and
   the Wallet still surfaces on its own.
8. The rest of the capsule is unchanged: For now, Continue
   browsing and Morning briefing behave exactly as in v231; the
   place card appears only while you're at a saved place.

---

# Boo(k) Launcher handover - v231 (0.231.0 / 237)

## v231 — FEEDBACKCORE ADOPTION: the Launcher authors the fleet's explicit-feedback records and honours the fold at every surface

**Delivered:** vc237 / 0.231.0, direct install-over v230. NOT pushed to Play — Barney's explicit push word gates it. APK `book-launcher-v231.apk` (7,160,937 B) SHA-256 `e2c036578857e5de93b875030ec21d35a9a2881647cbada9c366d812de343408`; AAB `book-launcher-v231-play.aab` (7,202,537 B) SHA-256 `cc9027af8169e6d0956256ba13434189f48e9fd0f24273d881df94d48384de1f`; signer cert SHA-256 `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc` = the pinned sideload cert, verified first-hand on the shipped file (apksigner); badging com.walhsys.foldduo vc237/0.231.0 (aapt2). **Suite at sealing: 1085 run / 12 failures = the named baseline verbatim, ZERO new** (LogicTest.noUntranslatedTrKeysV60, V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey, V160Test.pairedDeviceLastVerifiedRoundTrip, V163Test.visualWindowNeverTouchable, V164Test.dotsWindowed, V164Test.thresholdAndVersion, V166Test.capsuleFullyOpaque, V168Test.solidOpaqueEveryTheme, V170Test.solidArgbEveryTheme, V177Test.versionIs183, V178Test.versionIs184, V179Test.versionIs185). 1085 = v230's 1071 + V231Test's 14 (all passing). Both message-bearing baseline failures were read at seal: LogicTest's untranslated list does NOT contain the new feedback sentence (its HU is filled) and matches the pre-existing set; V136's unclassified list is the baseline's own six keys — v231 adds NO pref keys, by design. Frozen vectors md5-verified from this side against the 0.14.0 baseline: 23/23 OK. Core shipped: **BookCore 0.14.0** (folded, S-CORE below).

**The law executed (Barney, 28 Dec 19:06):** "We need obviously all user feedback to go back and forth not just pushing our learned data on to the user." v230 consumed the fold on the search path and landed the store; v231 makes the Launcher an AUTHOR on every surface the 28 Dec trace named, and consumes the fold at the three non-search surfaces. The founding asymmetry is closed from both sides.

### S1 — AUTHORING: verdict SHIPPED (one sub-item STOPPED, named; one act class out of contract, named)

One seam, `authorFeedback` (FeedbackLauncher.kt): the act becomes a core FeedbackCore record, is appended to this device's signed sync chain (the chain keeps the full history), is written through into the local feedback store at once (so this device's own fold honours it immediately), and is gossiped best-effort to paired siblings on the standing revoke-parcel shape. While sync is paused the act is still authored and held locally — it travels via pull-serving and the next publish. The local act always lands FIRST; a sync fault can never break the surface (the seam swallows throwables after the local write).

**Authoring surface inventory (each surface: record authored?):**

| Surface | Authored? | Record |
|---|---|---|
| For now "Continue browsing" — "Don't suggest this" | YES | HOST / DONT_SUGGEST |
| For now "Continue browsing" — "Not now" (✕ and menu) | YES | HOST / NOT_NOW_UNTIL (+7 days, the standing window) |
| App "Don't suggest" (Why-this? dialog) | YES | PACKAGE / DONT_SUGGEST |
| App dismissals (dialog, capsule ✕, capsule "Not now") | YES | PACKAGE / NOT_NOW_UNTIL (+7 days), authored once at the `IntentStore.feedback` seam every dismissal path funnels through; the per-bucket soft decay stays local learning, in addition |
| Hide app | YES | PACKAGE / HIDE (subject = package name) |
| Unhide app | YES | PACKAGE / ALLOW_AGAIN |
| Library category override set | YES | PACKAGE / CATEGORY_CORRECTION (subject = the appKey the override system keys on; corrected category carried) |
| Library category override cleared | YES | PACKAGE / ALLOW_AGAIN (same appKey) |
| Custom category rename | YES | fresh CATEGORY_CORRECTION under the new name, per migrated app |
| Custom category delete / uninstall cleanup | YES | ALLOW_AGAIN per dropped key (the fold cannot resurrect a dead correction) |
| Learned-interests concept Forget / Allow again | **NO — STOPPED** | see below |
| IntentFeedback FORGET (erase an app's learned data) | NO — not a gate act | the contract has no act for erasure; mapping it to don't-suggest would change what the user asked |

**STOPPED sub-item — concept acts, with the convicted reasoning.** The audit found concept Forget/Allow-again already travel inside the concept-weights record, honoured as a hard gate in the core. The commission allowed dual authoring ONLY if the two representations are "the same act seen once". They are not: the concept record merges by unioning `dontSuggest` across the NEWEST SNAPSHOT PER ORIGIN, while FeedbackCore merges PER-ITEM last-writer-wins ACROSS ORIGINS. Divergence, user-visible: device A forgets topic X (both vehicles ban), device B taps "Allow again" — the fold lifts the ban fleet-wide, but A's concept snapshot still carries it, the merged profile still bans X, and the search gate reads both — the user's newer word does NOT win. Authoring both would create exactly the disagreement the law exists to prevent. Per the commission's stop condition, concept acts author NO FeedbackCore records in v231; they keep travelling the weights road exactly as today (pinned in V231Test: LearningStore contains no authoring call). **Brick request to Engine: one merge law for concept explicit state** (per-item LWW inside the concept vehicle, or concept acts moving to the feedback vehicle wholesale) — after which the Launcher authors them on the feedback road too.

**HIDE / Library boundary, named for HQ:** the fold's HIDE gates app SUGGESTIONS fleet-wide (S2). It does not rewrite another device's hidden-apps VAULT list — that list is the per-device PIN-gated surface, and v231 does not silently expand a suggestion-gate act into a cross-device vault operation. If HQ wants hide itself to travel as a vault act, that is a separate ruling.

### S2 — CONSUMPTION AT NON-SEARCH SURFACES: verdict SHIPPED

The fold gates ahead of any learned weight, unioned with this device's local acts exactly as v230's search gate does:
- **Browsing suggestions** (`browsingSuggestions()`): the host filter now unions `suppressedSubjects(fold, HOST)` — the core's founding consumer shape. A don't-suggest authored by the Browser (or any fleet app) is honoured here; fifty visits do not resurrect a vetoed host (executed).
- **App suggestions** (`IntentStore.suppressedPackages()`): unioned with the fold's PACKAGE suppressions — a fleet-authored don't-suggest or hide stops the app being suggested here with no local act; a local dismissal's decaying weight remains IN ADDITION (the record is the user's word, the weight is learning; the word wins on conflict).
- **Library**: the applied overrides are the local map folded with the core's per-item winners (`categoryOverridesWithFold` — a fold correction sets, a fold allow-again removes; pre-v231 local corrections predate any fold act by construction and stand until a fleet act speaks). Manual override still wins and persists — the settled rule, now fleet-wide.
- **Pull serving**: `pullStateLog` now carries the store's real signed feedback updates as themselves, so `planPull`'s fold verifies and serves the WINNERS to a recovering peer (executed: the allow-again is served, the superseded ban is not).

### S3 — ROUND-TRIP PROOF + FLEET HYGIENE: verdict SHIPPED

V231Test (14 tests, all passing) executes: the surface mappings incl. FORGET → no record; every authored record shape through the core's strict parse; the full round trip (author with a software identity → merge into a second member's store → fold → honoured at the browsing filter, the package gate set, and the Library's applied overrides); LWW by authored-at with arrival order reversed; not-now expiry at +1d/+8d; forged correction and hide updates (wrong key) and a subject-tampered update folding to nothing — v230's forgery proof extended to the new surfaces; pull serving the fold winners, parsed back the way a recovering peer parses them; the store's serialise/parse round trip. Hygiene: NO new pref keys (authored acts persist into v230's `syncFeedbackUpdates` store — DEVICE-classified, never exported, unchanged); the level-3 wipe clears the local copies via the fleet-security clearer on both level-3 paths, and the wipe's learned branch still clears the host sets S1 writes (all source-pinned). The search panel's press gate + DiagLog instruments are untouched (re-pinned).

### Wording inventory

- **FIXED:** the Why-this? dialog's "Feedback is stored only on this phone and changes future ranking." — the audit's named falsehood — now reads "Feedback is shared across your Boo(k) apps and devices, and changes future ranking." EN at the call site + HU in the dictionary (the other 17 language slots were blanked rather than left stating the falsehood; they fall back to the new English, the standing pattern for new strings).
- **FLAGGED, reviewed, deliberately unchanged:** the Intent Engine header "Everything stays on this phone. No account, no analytics upload." and the About privacy line ("personalisation is calculated and stored only on this phone… nothing is uploaded"). Both speak of accounts and uploads — no server exists; fleet sync is encrypted between the user's own apps and devices — and neither describes FEEDBACK as local-only; both predate this build and already coexisted with synced concept weights. Rewriting the general privacy copy is a wording decision for Barney/HQ, named here rather than silently passed over or silently rewritten.

### S-CORE fold — BookCore 0.14.0 (fold-if-safe, Barney's 17:45 rule)

The tree stood at 0.13.0 as commissioned; 0.14.0 landed in the shared tree meanwhile (ConnectionShareCore — additive, in the security-core module the Launcher already srcDir-consumes; NOT consumed by Launcher code in this build — plus the ReleaseStates Mail row, Engine's deliberate releasestate re-freeze). Safety test passed: frozen vectors md5-verified 23/23 from this side; the fold lands as this named section; the suite stands at the named baseline with zero new failures. User-visible consequence, intended family behaviour: the "More Boo(k) apps" shelf and setup rows gain the Boo(k) Mail row (COMING_SOON, no Play URL). Disclosed re-oracles: seven core-version pins 0.13.0 → 0.14.0 (V196Test, V215Test, V224Test, V225Test, V226Test, V227Test, V228Test); V223Test shelf-rows and setup-rows expectations gain "mail"; the two current-build version pins move to 237 / 0.231.0 (V223Test.versionIs231, V229Test.versionIs231).

**Build accounting, plainly.** Sealed on the VM (no laptop window was granted for this build; none requested). Load checked before every heavy phase (0.5–3.3 throughout; never a queue wait). Two compile incidents, both mine, both fixed before sealing: the first main compile failed on two missing core imports in the new authoring seam (`parcelBytes`/`PARCEL_BUDGET_BYTES`); the first run of the new pull test failed on my own test's wrong assumption about the plan's wire shape (plan lines are record lines; winners are served as records — the test now parses them the way a recovering peer does, and the production code was never at fault). One test re-oracle beyond the core fold: none. Targeted classes were run during the build (159 run, then 58 run, all green after the two fixes); the full suite ran ONCE at sealing (1085/12, above). Assemble+bundle 32m 10s under cross-agent VM contention. Idle Gradle daemons stopped at seal. Changelog EN+HU (Changelog.kt + CHANGELOG.md) and docs/play updated. Capsule and taskbar files are absent from the diff — §74 untouched.

**Barney's acceptance script (v231):**
1. On the For now "Continue browsing" card: tap "Don't suggest this" on a website. It disappears — and it is now a fleet act, not a local note (the Launcher-side proof is in DiagLog-free terms: the act is in this device's fold immediately; the Browser honours it when ITS FeedbackCore consumption lands — that leg is the Browser department's, and until then the honest claim is: authored, travelling, and honoured by every Launcher surface).
2. Hide an app from the Library/App info: it stops being suggested anywhere in the Launcher. Unhide: suggestions may return.
3. Set a Library category correction (long-press an app → set category): it applies and persists as before — now also authored to the fleet.
4. In the Why-this? dialog on a suggestion: the second line now says feedback is SHARED across your Boo(k) apps and devices (it used to say "stored only on this phone").
5. "Allow again" where you previously said don't-suggest: the ban lifts.
6. Regression sweep: search panel taps (top row, Likely shelf, typed results) exactly as v230; sync with the Browser as on v230; the "More Boo(k) apps" shelf now includes Boo(k) Mail (Coming soon).
7. What is NOT provable from the Launcher alone today: the Browser honouring a Launcher-authored veto on ITS surfaces (its adoption is its own build), and any second-device behaviour (single-device fleet here proves authoring + local fold + pull serving in tests, not a live two-device run).

## v230 — SLICE 2: Intent Search completed audit-first; cooldowns persist; the search gate honours the fleet feedback record

**Delivered:** vc236 / 0.230.0, direct install-over v229. NOT pushed to Play — Barney's explicit push word gates it. APK `book-launcher-v230.apk` (7,160,937 B) SHA-256 `39f5ebd50176b280a4dbd5d6bd2b65a7ebbc00faf1e35dc2b412f41f305e5ec4`; AAB `book-launcher-v230-play.aab` (7,196,267 B) SHA-256 `210276a1af7c4e778494d2c6f0f7432ae332523999edea943d33beccd208a859`, jarsigner-verified; signer cert SHA-256 `b0421d87…25abc` = the pinned sideload cert, verified on the shipped file (apksigner); badging com.walhsys.foldduo vc236/0.230.0 (aapt2). **Suite at sealing: 1071 run / 12 failures = the named baseline verbatim, ZERO new** (LogicTest.noUntranslatedTrKeysV60, V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey, V160Test.pairedDeviceLastVerifiedRoundTrip, V163Test.visualWindowNeverTouchable, V164Test.dotsWindowed, V164Test.thresholdAndVersion, V166Test.capsuleFullyOpaque, V168Test.solidOpaqueEveryTheme, V170Test.solidArgbEveryTheme, V177Test.versionIs183, V178Test.versionIs184, V179Test.versionIs185). 1071 = v229's 1060 + V230Test's 11 (all passing). The V136 failure's message was read: it lists six pre-existing unclassified keys from v219 and earlier — neither v230 key appears; the failure is the baseline's own, unchanged.

**Shape of the build (per the commission): AUDIT FIRST, then build only what is genuinely missing.** v227 disclosed that slice 2's items (i) re-rank wiring and (ii) settings hosting + persistence already shipped live in v216; this build re-proved that claim line by line (S1), re-probed the third seat (S2), and closed exactly the two gaps the audit convicted (S3). Nothing already working was rewritten.

### S1 — Slice-2 conformance audit (in-build; every "already shipped" claim held to the same proof standard as a new feature)

| Slice-2 line | Verdict | Proof |
|---|---|---|
| Re-rank wiring | SHIPPED (v216), module's own contract — NOT a local shape | The bridge composes the module's `ProfileIntentScorer` over `LearningStore.mergedProfile`, the app delegate filling `conceptIds` via the shared `ContentClassifier` — exactly the app-layer wiring the module HANDOVER §4 prescribes ("until an app wires that, the profile scorer honestly does nothing" — this app wires it). Executed in V230Test: boost + reason for a carried concept; Don't suggest withholds absolutely; Not now on ALL concepts withholds; one-of-two does not; expired Not now releases; the reranker REPORTS withheld results (the section renders the count). |
| Settings hosting + persistence | SHIPPED (v216), FULL — beyond the slice-1 read-only item | Module copy rendered verbatim (DEFAULT_PANEL_LINE / PENDING_SEAT_LINE / OPT_IN_LINE / QWANT_UNVERIFIED_LINE / OPT_IN_WARNING) + master switch + per-engine opt-in toggles, persisted (`intentSearchOptInsV216`, backup-classified) and honoured: the bridge hands the persisted set to `IntentSearchSettings`, whose panel composition is executed in V230Test (opt-in joins at the panel end; a non-opt-in id — Mojeek — can never join through the set). |
| Fallback (honesty condition 1) | HOLDS | Executed in V216Test/V227Test and unchanged: the bridge reads the Launcher's existing provider choice (explicit, else the Addendum S adopted sibling value); no choice anywhere → NO fallback URL → no fallback row — never a dead tap, no hardwired default. |
| Private mode (honesty condition 3) | HOLDS, stronger than a flag | The fan-out runs ONLY in the Search overlay's provider mode (the section's single call site sits under the provider-mode branch in MainActivity); device mode never calls the engine — zero fetches. The module's own privateMode hard gate is executed by V216Test. |
| Cooldown persistence (honesty condition 2) | **GAP — was still in-memory. Closed in S3a.** | At audit, the tracker lived in the process-wide runtime object and nothing persisted its deadlines (V227Test pinned exactly that as the slice-1 truth). A blocked engine could be re-queried sooner after a restart — the degradation slice 1 disclosed and slice 2 was assigned to remove. |
| Suppression (Don't suggest / Not now) | **GAP — the search path bypassed the FeedbackCore fold. Closed in S3b.** | Suppression operated ONLY through the merged concept profile (the concept-weights vehicle). FeedbackCore (BookCore 0.11.0 §B) — the fleet's canonical explicit-feedback class since 28 Dec — was neither authored nor consumed anywhere in the Launcher (zero references at audit): an explicit act arriving in FeedbackCore form was invisible to search, and no score-based path could see it. Per Barney's explicit-feedback law (28 Dec 19:06) and this build's hard rule, that is a convicted bypass. |

### S2 — The third-seat re-probe + adoption verdict

Method (PROBE-2, from the build environment, the exact request shapes the app uses): Qwant through its shipped adapter's own request (api.qwant.com/v3/search/web, desktop PROBE_USER_AGENT, Accept: application/json); Mojeek as the plain adapter-pattern GET an adapter would make (www.mojeek.com/search, same UA — no adapter exists); the Step-1 query set ("poole dorset weather", "buy running shoes", "car insurance quotes"). Fetches ran via curl through the build environment's egress (the JDK's HttpURLConnection cannot tunnel this environment's proxy — a build-environment quirk, not an app-shape difference; the app on a phone uses no proxy, and Probes 1–2 used the same curl route). The Qwant captures were additionally parsed through the shipped adapter in-module.

- **Qwant — REFUSED, again.** HTTP 403 on all three queries, body byte-identical to the Step-1 capture: `{"status":"error","data":{"error_code":50}}` (43 bytes). The shipped adapter parses the fresh capture as Blocked — the capture-verified path (executed in V230Test against the fresh body). Success parsing remains unverified because no successful response has ever been seen.
- **Mojeek — UNREACHABLE, again.** No HTTP response of any kind: curl exit 52 ("Empty reply from server") on all three queries, on the homepage, on www and bare domains, and via Python urllib ("Remote end closed connection without response") — the Probe-2 result replicated point for point. No page was received, so no markup, ad labelling or block behaviour is observable, and no adapter can be written from evidence.
- **VERDICT: NEITHER ENGINE QUALIFIES. The third seat stays PENDING** — `PendingThirdSeat` untouched, the default panel stays the capture-verified DuckDuckGo + Bing duo, and the Settings copy continues to state the seat is held (pinned in V230Test). The standing caveat, stated as plainly as Probe 2 stated it: this environment's egress is a datacentre/proxy IP and Mojeek's failure mode is an IP-level drop of exactly that class of source — this probe does NOT prove Mojeek would refuse a phone on a residential/mobile IP. The seat remains held for a true on-device capture under Decision 4; nothing was promoted on build-environment evidence.

### S3a — Cooldown persistence (gap G1, closed)

- Core (intent-search module): ONE additive API — `CooldownTracker.restoreCooldownUntil(engineId, untilMs)`: a deadline in the past is a no-op; a restore never shortens a longer live deadline; the tracker stays the single writer of what "cooling down" means. No existing behaviour changed; the module's own suite is untouched and still passes 56/0 (re-run at this build's start, before any change). FOR DEPT: INTENT SEARCH: the API is executed from this side in V230Test; it wants a line in the module's own test main at their next touch — named here so it isn't a silent core edit.
- App: the runtime persists the tracker's live deadlines after each search settles and restores them once per process before the first fan-out (IntentSearchSection, around the existing engine call — two store calls; no panel code). Store: new `syncSearchCooldowns` pref ("engineId=untilMs" pairs, ';'-joined — the peer-endpoints shape), DEVICE-classified in BACKUP_DEVICE_KEYS (never exported). Snapshot/restore are pure functions over the tracker, executed end-to-end in V230Test (block recorded in one instance → snapshot → serialise → parse → restore into a fresh tracker → deadline honoured to the millisecond; expiry respected; the store cannot resurrect an expired deadline).
- Disclosed re-oracle: V227Test.sliceOneCooldownsResetWithTheProcess rewritten to the slice-2 truth (the tracker alone still resets — persistence is the app's restore step; its v227 source pins asserting NO cooldown key exists are inverted, with the reason stated in the test).

### S3b — The search suppression path honours the fleet feedback record (gap G2, closed on the consume side)

- New `FeedbackLauncher.kt`. Verified explicit-feedback updates from consumed packages are persisted at the same consume point as v228's fleet evidence (hooked at consumeSyncFromApp's verify() filter): new `syncFeedbackUpdates` pref, DEVICE-classified, bounded — the merge keeps ONE update per item (the fold winner under the core's own writer order: authored-at, origin, hash), hard cap 512, non-feedback updates refused. The merge is pure and executed in V230Test (newest act wins regardless of arrival order; Allow again elects over an older Don't suggest through the serialise/parse round trip).
- The fold is the core's `feedbackState` over the persisted updates — which re-verifies every update, so a forged or tampered stored line never reaches the gate (executed: an update signed by the wrong key folds to nothing).
- The gate (pure `searchSuppression`, executed in V230Test): evaluated in `launcherIntentScorer` BEFORE the learned profile. HOST acts — Don't suggest/Hide withhold as DONT_SUGGEST; an in-window Not now withholds as NOT_NOW; an expired Not now or a newer Allow again lifts (the core's `feedbackGate` decides every case); host comparison is normalised (case, one leading "www."). CONCEPT acts — Don't suggest on ANY of the result's concepts withholds absolutely; Not now on ALL withholds — the reranker's own convention. This device's local host sets (the For-now card's Don't suggest / Not now) are unioned in: the user's word honoured whichever vehicle carries it. The profile gate inside ProfileIntentScorer still runs for everything the explicit gate passes — unioned, never alternatives; learned weights are not an input to the gate, so no score can resurrect a vetoed result (the FeedbackCore precedence contract). Withheld results keep surfacing in the existing "Withheld by your Intent Engine choices" count — reported, never silent.
- The fold is memoised on the persisted text (the scorer is built per query change; the fold's verifies run only when a consumed package actually changes the store).
- A level-3 wipe clears both new local copies (via clearFleetSecurityState, both level-3 paths).
- **NAMED STOP (not built, with reasons):** authoring FeedbackCore records from the Launcher's own feedback surfaces (For-now cards, the Why-this? dialog, Learned interests, Library category corrections) and consuming the fold at non-search surfaces (the For-now card filter, the Browser's authoring check is the Browser's own section). That is the Launcher-wide FeedbackCore adoption the 28 Dec placement queued as its own section — a multi-surface build in its own right, outside this build's slice-2 scope. This build closes the search path's bypass, as commissioned; the fold accessor (`fleetFeedbackState`) lands here for that section to build on. Until that section lands, the gate fires on acts authored by fleet apps that DO emit FeedbackCore records, plus this device's local host word — stated plainly so nobody reads the gate as the full adoption.

### Plumbing / discipline

- versionCode 236 / 0.230.0; CURRENT_VERSION_CODE 236; changelog EN+HU (Changelog.kt + CHANGELOG.md); docs/play release notes updated. NO new permissions. No persisted-format changes beyond the two new DEVICE-classified prefs.
- The search panel's press gate and DiagLog instruments are UNTOUCHED — no MainActivity panel code changed; V230Test pins the instrument lines (search-press-arrive / search-press / search-press-cancel / activity-down) in place.
- Core: **BookCore 0.13.0 ships** — S-CORE FOLD: the core landed mid-build (DataPacksCore, DATA-PACKS-HANDOVER, 29 Dec) and Barney's fold-if-safe rule was applied as its own named section. Safety evidence from this side: the brick is a new additive surface (DataPacksCore in profile-sync; a dedicated "data-packs" category outside the frozen 15-category enum, the key-rotation/feedback precedent; LogCore/PublishCore wiring in the same pattern); no Launcher code consumes DataPacksCore in this build; every pre-existing frozen vector output is md5-identical to Engine's 0.13.0 baseline (scratch-0130-baseline-md5.txt — **22/22 OK**, verified from this side; the fold's STOP condition was checked and not triggered). The seven standing core-version pins (V196/V215/V224/V225/V226/V227/V228) re-oracled 0.12.0 → 0.13.0, value only, disclosed here. (The intent-search cooldown API in S3a is this build's own additive module change, separately disclosed there — it is not part of the 0.13.0 brick.)
- Disclosed re-oracles: V136ExportTest backup counts 73→75 DEVICE / 222→224 KNOWN (+2 v230 keys, comment updated); V223Test.versionIs229 → versionIs230 and V229Test.versionIs229 → versionIs230 (the standing current-build pin precedent); V227Test cooldown test (S3a above); the seven core pins (S-CORE above).
- Build accounting: sealed on the VM (no laptop window was open; none requested). Load checked before every heavy phase (never above ~2.7). Compile 12m 57s (first full pass; a 4m 18s incremental recompile after the core-pin re-oracles); assembleRelease + bundleRelease 19m 5s (lintVital excluded — the known offline-cache toolchain defect); full suite once at sealing (28.8s via the JUnitCore harness). Two environment incidents, disclosed: (1) a **service restart at ~04:41 UTC** killed the first compile mid-run and the runtime's egress-proxy credentials rotated with it — Gradle's stored proxy password in the user-home gradle.properties was refreshed from the live environment before building resumed (no credential value appears in this record); (2) builds in this tree require the offline-mirror init script (`-I toolchain/local-repo.init.gradle.kts --offline`) — the first post-restart attempts without it failed plugin resolution against the network repositories, which is how the requirement was re-established. Gradle daemons stopped at seal (`org.gradle.daemon=false` is set in this tree regardless). Frozen vector outputs: md5-verified from this side against Engine's 0.13.0 baseline (22/22 OK — see S-CORE); the intent-search module suite re-run twice in this build (at baseline and after the additive API): 56/0 both times.
- Sideload-only: NOT pushed to Play. Direct install-over v229.

### Barney's acceptance script

1. Search (provider mode): run a few web searches — results stream in as before, the "N of M engines answered" line behaves as before, and a thin panel still offers your chosen provider (and only yours).
2. Cooldowns: if an engine shows as blocked/dropped out, force-stop Boo(k) and search again — the blocked engine should stay dropped for its cool-down instead of being re-asked immediately. (Needs an engine to actually block; DuckDuckGo's intermittent challenges are the usual trigger — if nothing blocks, this check stays open, not failed.)
3. The veto: on any Boo(k) app that can say it, say "Don't suggest this" about a website; then web-search here for something that site would answer — it should not appear, and the "Withheld by your Intent Engine choices" count should show it was held back, not lost. (Full cross-app proof waits on a fleet app authoring FeedbackCore records — the Browser's section; on this phone today, the For-now card's own Don't suggest on a website is the act to test with.)
4. Regression sweep: predictive rows, concept rows and app rows in the panel tap first-time as on v229 (no panel code changed — this is the standing guard); Settings › Intent Engine still shows the Intent Search switches and the held-third-seat wording.
5. Fleet sanity: suggestions/settings still flow between Launcher and Browser as on v229 (the consume path gained one persistence hook beside v228's — nothing else in it moved).

---

# Boo(k) Launcher handover - v229 (0.229.0 / 235)

## v229 — THE DRAWING-SPEC REBUILD: the launcher-drawing-spec landed across every surface and scheme; S-CORE fold BookCore 0.12.0

**Commission shape.** HQ commission 28 Dec 20:24, baseline v228 as shipped (43274fa). The single source is `~/workspace/ecosystem/design-system/launcher-drawing-spec-2026-12-28.md`; the spec supersedes the finish-only refresher scope wherever the two conflict (Barney, 28 Dec 20:09), and the v225 refresher remainder (the L7 type-scale tranche and its stopped siblings) folds into this build — it does not ship separately. Commissioned under Barney's "Continue building without my verdicts" (28 Dec 23:27); versionCode 235 / 0.229.0, direct install-over v228, package `com.walhsys.foldduo`, pinned certs. **DEVICE-UNPROVEN — Barney's acceptance is scripted at the end of this record. NOT pushed to Play** (his explicit push word gates it).

**Suite.** Full suite at sealing, run twice. First run: 1060 run / 13 failures — the named 12 plus V157Test.pairingCodeRoundTripUnchanged, which passes in isolation and passed in the repeat run; recorded as a one-off flake in the first post-restart JVM, not a regression (no v229 change touches the pairing path). **Sealing run: 1060 run / 12 failures = the named baseline verbatim, ZERO new** (LogicTest.noUntranslatedTrKeysV60, V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey, V160Test.pairedDeviceLastVerifiedRoundTrip, V163Test.visualWindowNeverTouchable, V164Test.dotsWindowed, V164Test.thresholdAndVersion, V166Test.capsuleFullyOpaque, V168Test.solidOpaqueEveryTheme, V170Test.solidArgbEveryTheme, V177Test.versionIs183, V178Test.versionIs184, V179Test.versionIs185). 1060 = v228's 1040 + V229Test's 20 (all passing). Disclosed re-oracles beyond the core pins: V225Test (settings-card rhythm/fill, switch guard form, scrim-role strings, segmented form, book gradient pins + the §13.4 bg-floor reading), V227Test C5 bookdark drawn values, V223Test version pin renamed to the current build per standing precedent. One main-source visibility change, named: `duoThemeBase` went private -> internal so V229Test can pin the drawn book-light table directly (duoTheme()'s output for light schemes passes through the v227 plate blend by design).

**Artefacts (hashes read from the shipped files, verified first-hand on the VM).** APK `book-launcher-v229.apk`, 7,144,553 B, SHA-256 `1f74d14a8f93266895f89a8ee958bd14f9561c0198bbb3e6d3f04be37600c8ff`, signer = the pinned sideload cert `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc` (apksigner-verified). AAB `book-launcher-v229-play.aab`, 7,327,985 B, SHA-256 `8073995fdd333ecd05c5fd39f0f3c79b83c9db67e11455f698d2219241cda418`, upload cert SHA-256 `7e:04:7e:da:...:0b:46` (SHA-1 2F:05:63...), bundled on the VM — the upload key never left it. aapt2 badging: com.walhsys.foldduo, versionCode 235, versionName 0.229.0.

**Build accounting, plainly.** Sealed on the VM (laptop window closed, all-clear already given). Two VM/runtime restarts hit this build: the first (during the earlier implementation session) wiped the /tmp HANDOVER draft's predecessor notes and the first render harness — reconstructed; the second (~03:07, mid test-compile) wiped /tmp again (test classpath + the rewritten render driver source); the classpath was restored from the in-tree copy (`harness/testtaskcp.txt`) and the driver rewritten from its design and re-run. The render route is the v227 pattern with one environment difference: the Android unit-test classpath has no java.awt, so the driver is a standalone JVM program compiled with the mirror's embeddable Kotlin compiler 2.2.20 against the app's compiled runtime classes and run on the toolchain JDK (its output path used user.home, which is /root under this shell — the boards were copied into the filed location and verified there). The first assemble attempt failed on `lintVitalAnalyzeRelease` — the known toolchain defect; the seal used the standing exclusion set (-x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease), as in prior builds. Assemble+bundle took 46m 35s under cross-agent VM contention (another line's core vector generation shared the VM); uptime was checked before heavy phases and idle Gradle daemons were stopped at seal. Changelog EN+HU (Changelog.kt + CHANGELOG.md) and docs/play updated. Capsule and taskbar files are absent from the diff — §4 REFERENCE untouched.


Evidence: R = v229 boards (colour-stack renders from compiled duoTheme() values, refresher-renders/v229/ + driver source); X = executing test (V229Test / standing tests); P = source pin (labelled); D = device-only, NOT claimed; HELD = not implemented, named.

**Roles & fields**
1. [R] All colours resolve from §13.1/§13.3 — X: book tables pinned role-for-role (both registers); blue/glasslight HELD at delta values under the §13.4 reading (conflict named in the build record); no section-local hex introduced (the only new hex literals are the §1.5 brand pair and the §13.1a drawn book values themselves).
2. [R+D] Fields are gradients, never flat — R: boards draw gradientTop→Bottom fields per scheme; shipped behaviour unchanged. D confirms on device.
3. [D] Field↔card separation on device screenshots — device-only, not claimed. (Computed separations stand in V225Test's §5-form assertions, unbroken.)

**Geometry**
4. [R] Radius tiers — P per surface: sheet 28 ✓, card/group 20 ✓ (SettingsCard, category list, submenu/search surfaces, wizard cards, DuoTokens.cardRadius corrected 24→20), dock 26 ✓ shipped, tile 26 ✓ shipped, small 16 ✓, theme card 18 ✓, well 12 ✓ (new), pill 999 ✓ (segmented + switch + slider track). Faults absent: settings cards at 24 (SettingsTree surfaces were 24 → 20), tutorial scatter (mock 24 → 20).
5. [R+D] Squircle check point — the ratio is now the token 0.28 (X: both IconStyles sites + artwork fraction 0.86). The check-point measurement itself (0.41×ry at dx=0.05w) is render/device geometry — D leg not claimed from the JVM.
6. [R] Icon geometry pins — X: ratio 0.28, fraction 0.86 (V229Test + V227Test C8); dot Ø8 in palette primary — shipped, untouched.

**Home**
7. [R+D] Book-spread frame 1dp at border-role alpha — P: both page-edit frames (book + full-screen) 1.5dp accent@.65 → 1dp theme.border; the fault form is absent (pinned). NOTE: the shipped tree draws no separate spread sheet surface; the only 1.5dp full-accent frames in home code were the edit frames — the §17 fault form verbatim. D confirms.
8. [R] Empty page = field alone — shipped, untouched.

**Capsule — REFERENCE**
9. [D] Capsule shell opaque in every scheme — UNTOUCHED by this build (no capsule code changed); device-only line, stands as shipped (§74/v218 verdicts).
10. [D] Capsule geometry/motion — UNTOUCHED; device verdict only.

**Dock**
11. [R+D] Dock 26/dockBg/gap/padding/margin — shipped values, untouched; no dock while search active — settled, untouched. Boards draw the dock stack per scheme (R leg).
12. [D] Dock shadow register split — shipped v227 form stands (C5/C7 pins unbroken); device confirms.

**Search & For Now**
13. [R+D] Scrim = scrim-role stops, alpha follows morph — P: scrimTop/Mid/Bottom, each stop's alpha × morph (the flat-black fault absent; the LS-1 gradient-stop form superseded per §6.2). R leg: boards print the scrim values per scheme. D confirms over real wallpaper.
14. [R] Sheet border 1dp accentGradient() — P (C-L3 exception); other sheets/dialogs 1dp border-role — P (dialog borders as shipped/themed).
15. [R] Search bar 52 / button Ø40 #2A2C33 — HELD IN PART, named: bar border → 1dp border role (device-mode bar) landed; the settled heights (in-sheet 58dp, Library 64dp) are device-proven (v72: text-field min height; smaller chopped the field) and stand over the 52dp token; the Ø40 constant has no corresponding control in the shipped bars (submission = IME action + row taps; the dock dots are dock geometry under Guard 7). For HQ's ruling.
16. [R] For Now cards/chips + empty/no-results forms — shipped values already conform (chipBg + hairline + level-1; clock-only empty; one centred muted line); untouched.

**Library (C1–C8)**
17. [R] C1 hairlines — X: V227Test C1 unbroken (light/glasslight border @ .20 = 1C1C1E; MY ≥ .40).
18. [R+D] C2/C3 plates — X: V227Test C2/C3 unbroken (plate rule untouched; book-light's plate is the §7.3 blend of its drawn tile roles — boards show it).
19. [R] C4 overlay field — X: V227Test C4 unbroken (field function untouched; booklight field = its sheetSolid per the shipped rule).
20. [R] C5 shadow tier + dark pin — X: V227Test C5 unbroken as re-oracled for bookdark only (the C5 dark-pin list in §17 does not include bookdark — duo/darker/blue/amoled/glassdark byte-identical, asserted).
21. [R] C6 slider integrity — X: V227Test C6 unbroken (theme maths untouched; the tint/darkness sliders' rendering changed, their value paths did not).
22. [R] C7 frameless — X: V227Test C7 unbroken (dock code untouched).
23. [R] C8 geometry pins — X: V227Test C8 unbroken.
24. [R+D] Library tiles 26 + user categories keep user colours — untouched by this build (§7.4/C-L5 held: the §9.3 well treatment is Settings-only; no Library colour code changed).

**Settings**
25. [R] Cards tier 20 + hairline + level-1 + group gap 24 + screen padding 16/24 — P: SettingsCard (sheetSolid, 12dp vertical = 24 gap, padding 16), category/submenu/search surfaces at tier 20; the 12dp-rhythm fault absent. (Screen padding: panes pad 16 horizontal as shipped; detail column 16.)
26. [D] Window transition 0 — P: SettingsActivity override (0,0) untouched (V225Test pin unbroken). In-content settle 320ms emphasized — NOT REINTRODUCED: the v154 direct switch (device-settled against text ghosting) stands; the spec's §14 settle and v154 are in tension and the device-settled behaviour was kept — NAMED for HQ.
27. [R] Header title 20/600 ls −0.1 + search pill at pane bottom, placeholder "Search settings" — P (both panes' headers; search placement untouched, Guard 7; field fill → searchBarBg).
28. [R+D] Category wells — X: well maths executed (dark blend 82% → sheetSolid; light tint @ .14 over card fill; glyph full/deep tone); P: rounded square 40/r12 on all four list surfaces; the 14 saturated solid circles ABSENT (pinned absent). R leg: boards draw the well per scheme. D confirms.
29. [R] Rows ≥56 / padding 16×12 / chevrons 20dp muted — P: row padding 16×12 on category/submenu/search/intent rows; titles 16/400, subtitles 14/400; chevrons 20dp (were 19). Row min-height: rows carry 40dp wells + 12dp vertical padding = 64dp ≥ 56 by construction.
30. [R] Switch — X/P + R: DuoSwitchVisual (48×28, thumb Ø20 inset 4, ON = brand gradient 135°, OFF = chipBg/muted thumb, 200ms standard curve); On/Off label + merged semantics byte-identical (guard pins in V229Test + V225Test re-oracle); stock M3 switch ABSENT app-wide (Discover toggle converted — the last one).
31. [R] Sliders — P + R: DuoSlider (4dp pill track, brand-gradient fill, Ø20 sheetSolid thumb + 1dp border + level-1 shadow); all six stock call sites converted; default M3 slider styling ABSENT at those sites.
32. [R] Segmented — P: pill 999 on chipBg, padding 4dp, selected chipSelectedBg, labels 13/600 / 13/500 muted (fit-shrink for long translations retained).
33. [R] Disabled pair + focus ring — PARTIAL: disabled states ride the M3 defaults on family buttons as shipped (no change made); the focus ring is the platform's as shipped. No §9.5-specific implementation was added — NAMED, not claimed.

**Appearance › Theme**
34. [R] Six cards tier 18, per-scheme previews, name 14/600, ring 2dp + 22dp badge, default duo, live apply — P: card fill = previewed sheetSolid, border = previewed border (selected: 2dp current accent), name in previewed onSheet 14/600; grid gap 12. Default duo + live apply shipped/untouched.
35. [R] MY: one card + 10 circles Ø36 canonical order + segmented; preview from chosen palette — P: circles 30→36, ring 2dp; palette table/order untouched; preview builder untouched (B9 fault absent as shipped).
36. [R] Frosted Glass: one card + variant segmented + E2 verbatim — P: line pinned verbatim in V229Test; no level slider exists (none added).
37. [R] Tint + darkness sliders — P: both on DuoSlider (§9.4 form); detent ±0.04, preview strip, Reset, defaults — logic untouched.
38. [R] Book Appearance segmented only under book; accessibility trio default off; no Page text size — shipped/untouched (trio renders through the family switch now, visual only).

**Wizard, tutorial, dialogs, support**
39. [R] Wizard — P: cards tier 20 (as shipped), title 28/700 ls −0.3 lh 34, body 16/400 lh 24 (were 27 SemiBold / 15).
40. [R] Tutorial — P: surfaces card 20 / sheet 28 as shipped (LT-1 stood); the one 24dp mock surface → 20. (The mocks' internal clips are drawings, per the v225 record.)
41. [R+D] Dialogs — P: every AlertDialog themed (LD-1, V225Test pin unbroken); custom Dialog surfaces converged (widget picker 30→28 sheetSolid; app menu translucent sheet@30 → sheetSolid@28; user-category dialogs ×2 same). Content/buttons/order unchanged.
42. [R] Support — P/X: no user-facing "coffee" (V229Test scans the billing file's Text literals; app-wide grep clean outside categorisation keywords + a code comment); £1/£3/£5/£10 + custom on the §9.1 card as shipped.
43. [R] Shelf — P: rows carry sibling icons + ReleaseStates actions (v223, untouched); PLANNED/IN THE WORKS text → disabled pill (the text-only fault absent for those states).

**Schemes & motion**
44. [R] All schemes render every surface — R: 11 boards (duo, darker, blue, amoled, light, bookdark, booklight, glassdark, glasslight, MY light, MY dark) + the computed values table; separations/text floors X (V225Test §5-form + V229Test book contrasts, all ≥ 4.5). MY seeds: the 10-palette table is a device-side set; boards render MY from the platform schemes (the v227 method) — seed-pair floors X over materialYouTones (V225Test, unbroken).
45. [R] Glass alphas pinned — X: sheet .78/.82, sheetSolid .94/.96, dock .72 asserted (V225Test bytes + V229Test); blur = shipped frostedGlass/applyFrostedWindowBlur (radius 90) untouched; Reduce Transparency = shipped duoTheme() alpha-raise path untouched (radii unchanged by this build).
46. [R] MY floors + brand gradient under every seed + System resolution path — X: seed floors (V225Test, unbroken); brandGradient() is scheme-independent by construction (fixed pair, no theme input — pinned); System resolution = shipped dynamic path, untouched.
47. [R+D] Motion — PARTIAL, named: token durations/curves defined (DuoMotion + easings, X); search sheet + Library search morphs 340 → 320 emphasized (P); settings settle NOT reintroduced (line 26); Reduce Motion pref exists (v215) but is not consumed by the token surfaces — an open leg, NOT claimed. Nothing toggles visibility instantly outside Reduce Motion in the changed surfaces.
48. [R+D] Guards — Guard 6: no option/default/pref key changed (diff-verified; V136 classification untouched — no new pref keys); Guard 7: no placement changed except the spec's own finish geometry (segmented padding, card rhythm, well shape, ThemeCard fill); capsule drawing values byte-identical (no capsule file touched — git diff at seal lists the touched files).

## Insets per-surface table
| Surface | Window | Insets consumption | Verdict |
| MainActivity (Home/Library/Search sheet) | edge-to-edge, wallpaper | selective consumption (status-bar reads + root paddings; sheet self-caps via status/IME maths) | PASS (structure) / device |
| SettingsActivity → SettingsScreen | edge-to-edge | root Box: statusBarsPadding + navigationBarsPadding + imePadding before the panes render | PASS (structure) — v227 item 12 answered structurally; device eye is the D evidence |
| SetupWizard | in MainActivity | root statusBarsPadding + navigationBarsPadding | PASS |
| Tutorial | in MainActivity | root statusBarsPadding + navigationBarsPadding | PASS |
| Interests / HiddenApps | in MainActivity | roots pad statusBars + ime + navigationBars | PASS |
| LibraryOverlayActivity | edge-to-edge (geometry per the 14:58 ruling, untouched) | root statusBarsPadding + navigationBarsPadding | PASS |
| SearchActivity | edge-to-edge, dim behind | SearchOverlay column self-caps (statusTop + navBottom + effective IME) | PASS |
| SafeActivity | NOT edge-to-edge (opaque system bars by design) | fixed-padding content; window never draws under bars | PASS by construction |
| Capsule overlay | window | §4 REFERENCE; reads status-bar height; untouched | REFERENCE |
| Taskbar windows | window | reads IME/navigationBars insets directly; untouched | PASS (unchanged) |
| Dialogs | platform policy | centred; window fits system windows | PASS |

## Core — S-CORE fold: BookCore 0.11.0 -> 0.12.0 (ExtractionCore)
At build start the shared tree still read 0.11.0 (extraction sources + scratch logs only, no landing handover). Mid-build the core landed as a versioned 0.12.0 (BookCore.VERSION = "0.12.0") and Barney's fold-if-safe rule was applied as its own named section. Safety evidence from this side: every pre-existing frozen vector output md5-identical to Engine's 0.12.0 baseline file (scratch-0120-baseline-md5.txt, 20/20 OK; the one new file, extraction-vectors.txt, is additive); the brick is additive decision surface for this app (no Launcher code consumes ExtractionCore in this build); the seven standing core-version pins (V196/V215/V224/V225/V226/V227/V228) re-oracled 0.11.0 -> 0.12.0 and disclosed here, on the v227 mid-seal fold precedent; the full suite at the named baseline with zero new failures (below). Engine's own EXTRACTION handover file had not yet landed at seal time — the fold's verification is from-this-side (md5 + suite), stated plainly. **v229 ships BookCore 0.12.0.**

## Named stops / held items (complete list)
- §6.4 bar height 52 + Ø40 button constant — HELD (device-proven heights stand; no such control exists) — line 15.
- §14 in-content settings settle — NOT reintroduced (v154 device-settled direct switch) — lines 26/47.
- Reduce Motion consumption by token surfaces — open leg, not claimed — line 47.
- §9.5 focus-ring implementation — as shipped, not separately implemented — line 33.
- §13.1 blue/glasslight rows — delta values govern under §13.4 (spec-internal conflict) — line 1.
- §9.2 welcome-card ghost clause — shipped mark is the gear glyph; no ghost glyph exists in the DuoGlyph set; not an outline ghost — line 29 note.
- Book bg pair floor — §13.4 excludes gradient fields; surface leg binds and clears — V225Test note.

## Acceptance script (Barney)
1. Install over v228. Settings: every switch is the new pill — gradient when on, grey when off; the On/Off words unchanged.
2. Sliders (Appearance › background tint; element darkness; dock height; grid size in page edit): gradient fill, white round thumb.
3. Settings home: category icons are calm tinted squares now, not bright circles; cards lighter; headings smaller/tighter.
4. Appearance › Theme: Boo(k) is redrawn (deep indigo, periwinkle); scheme cards show their own colours with names under them; Material You circles bigger.
5. Library: YOUR custom category colours unchanged; tiles/wash as v226/v227.
6. Search: opens with a theme-coloured dim; sheet has a fine gradient border; first-tap behaviour unchanged (instruments untouched) — tap the top result typed and untyped.
7. Home page-edit frame: thin grey line instead of the accent frame.
8. Long-press an app → menu is a solid card; widget picker + category dialogs match.
9. Setup wizard (About › rerun) + tutorial: new headline/body sizes.
10. Settings pages: nothing hides under the status bar, wizard included (insets check).
11. Sync sanity: fleet sync + suggestions behave as v228 (core folded to 0.12.0 — additive ExtractionCore; nothing user-facing changes).

---

