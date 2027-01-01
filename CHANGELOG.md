# Boo(k) Launcher changelog

Standing process (Barney, 19 Dec 2026): every version
adds an entry here AND in Changelog.kt (Settings
history only — no What's new pop-up from v77),
bumps CURRENT_VERSION_CODE.

## 0.243.0 (249)

Two sections, both from Barney's 1B ruling (1 Jan 21:38)
on the website-dismissal audit. The audit convicted the
dismissal itself innocent — a website dismissal writes a
per-HOST veto only (✕ / Not now = a seven-day not-now;
Don't suggest this = a fleet-signed don't-suggest) — and
convicted two things around it: a vetoed host had NO
allow-again surface and no code path removed a local
suppressedHosts entry (per-host ≈ permanent from this
app, unlike packages), and a dismissal that emptied the
one-deep browsing pool read as the whole website surface
dying. **S-HOST-ALLOW-AGAIN:** the Settings "Not
suggested" list gains the websites — every host in the
one suppression set (browsingSuppressedHosts: local
don't-suggest ∪ in-window local not-now ∪ the fleet
fold's suppressed HOST subjects), which is now the single
function both the capsule filter and the list read, so
the two cannot drift. Each host row carries Allow again,
mirroring the package rows: browsingAllowAgain clears
BOTH local sets (hostSetsAfterAllowAgain) AND authors
the HOST ALLOW_AGAIN act into the fleet (superseding the
veto under the core gate — a fleet-only veto is lifted by
the act alone), then refreshes the pick in the same beat.
Timed vetoes are listed exactly while in force — parity
with the package list, whose timed entries show with
Allow again to lift one early; an expired not-now leaves
the filter and the list at the same instant.
**S-POOL-HONESTY:** when a browsing dismissal (either
form) leaves the candidate pool empty, the card says so
at the dismissal beat — "That was the only site Boo(k)
had to offer." — on the dismissed card's own surface
(the footer plan keeps Continue browsing a candidate
while the notice stands, at the fixed
BROWSING_NOTICE_RELEVANCE; the ✕ clears it, and any
refresh landing a live pick retires it — a successor
replacing the card is the information, and no line
fires). The trigger is the pure predicate
browsingPoolEmptyAfterDismissal over the post-dismissal
suppression set, computed at the tap. No other behaviour
changes: dismissal scope stays per-host, no class pause
(1C was not ruled), the FORGET mapping stays null as
settled. No new permissions.

## 0.242.0 (248)

One section, one defect. **S-PANCAKE-TARGET (the pancake
would not answer Barney's tap, on v240 and v241 alike):**
v240's ruling-1B gate tested exactly the visible sliver's
rectangle — 8×40dp, strip-local x in [28, 36] on a right
island, y in [16, 56]. Faithful to the drawing and humanly
untappable: a finger's reported centroid lands inward of
the aim point at a bezel-flush target, so real sliver taps
centred outside the 8dp band and the press was silently
discarded, in both hosts (the detector is shared).
Rig-measured on the Fold class (1812×2176 @360, sliver
centre (1803, 298)px): centre tap summons on v240/v241;
−6dp inward is dead on v240/v241 but summoned on v239;
−12dp dead; the measured boundary brackets the coded 28dp
edge. Effective summon area had fallen from 2592dp² (v239,
the whole strip) to 320dp². v241's observer change is
cleared for this fault — v240 is equally dead — and
Barney's Library chips are fine on v241; this build does
not touch that fix. The fix keeps the gate and redefines
its tested target as the sliver PLUS a named, bounded
margin, expressed as constants independent of the sliver
constants: PANCAKE_TAP_REACH_DP = 20dp from the screen
edge (12dp of inward margin) and PANCAKE_TAP_TARGET_
HEIGHT_DP = 56dp centred on the sliver (8dp above and
below). The margin is a deliberate, bounded exception to
"nothing invisible consumes", sized by the chips
constraint — Sort's nearest point is 26dp from the edge,
so the 20dp reach keeps exactly 6dp of clearance and the
target can never reach the Library chips. V242Test pins
the target as literals stated in the test itself (the
v240 test failed as a guard because gate and test derived
from the same sliver constants and ratified each other);
V240Test's gate tests are re-oracled to the new target
with the change disclosed in its header. The strip box,
the sliver, the squash and the gestures are unchanged;
no new pref keys, no new tr() strings, no new permissions.

## 0.241.0 (247)

One section, one defect. **S-CAPSULE-OBSERVER (the Library
header-band fault, Barney on v240):** with the capsule shown, the
App Library's Edit and Sort chips were dead in the launcher host
in every morph state (pancaked, minimised, summoned); the taskbar
host worked — v240's 1B strip fix was real but was not this cause.
Rig conviction on the built v240 (placecard AVD, 1 Jan): the
in-window island container kills the whole header band, reversibly
(island off → chips live). Bisection inside the container (observer
detached / CapsuleRoot root wraps width / children skipped /
EdgePancake skipped) convicted **CapsuleSurface's touch-stream
observer** — the Initial-pass `pointerInput` on the surface root
Box (CapsuleSurface.kt), whose bounds follow CapsuleRoot: full
window width × the capsule band in every non-expanded state. An
instrumented run in the fault configuration logged the observer
seeing the Edit tap's down at the chip's exact coordinates
(555,383) while the chip's stock `clickable` never fired: a
"never consumes" observer is not pointer-transparent in practice —
its gesture coroutine holding the Initial pass over the band
starves the Main-pass clickables beneath it. The observer's only
product purpose is feeding `onTouchStreamActive`, which the
in-window host's callback ignores by contract
(`onTouchStreamActive = { }`); the overlay hosts consume it for
their MotionEngine and their windows are capsule-sized, which is
why the fault never appeared there. The fix, under ruling 1B
generalised (the container's non-content area must not hold
touches): CapsuleSurface gains `hostConsumesTouchStream`
(default true); the observer attaches only when the pure gate
`capsuleObserverParticipates(hostConsumes, suspendTouch)` allows;
the in-window host passes false, so in that host the surface
contributes no hit-test node outside the capsule's own content.
CapsuleRoot's layout, the expanded tap-outside catcher
(expanded-only, separately gated, acquitted), the squash, the
summon and every settled capsule behaviour are untouched; the
overlay hosts keep the observer byte-for-byte. V241Test executes
the gate's truth table (incl. the recorded fault configuration)
and pins the wiring by source. Disclosed re-oracles: the six
standing version pins (V223/V229/V234/V235/V236/V237
`versionIs240` → `versionIs241`, 246 → 247, same precedent) and
V222Test.blockDGatePins pin 3, which now pins the observer's
attach gate in its generalised form (suspendTouch still detaches
it in every host — the property the pin protects; V241Test
executes the truth table). Suite of record (JUnitCore harness
from the laptop clone root): 1214 run / 12 failures = the named
baseline verbatim, zero new; both message-bearing baseline
failures read — LogicTest's untranslated list contains none of
this build's strings (v241 adds no tr() strings) and V136's
unclassified list is exactly the baseline six keys (v241 adds no
pref keys). **Rig A/B on the BUILT v241 (placecard, island ON,
real notification events seeded): Library Edit → "✓ Done" with
the capsule pancaked AND minimised, Sort opens the ribbon, the
sliver summon works, the taskbar-host Library's Edit works, and
the expanded capsule still expands, answers its own content and
retracts on tap-outside.** No new strings (changelog text aside),
no new pref keys, no new permissions.

## 0.240.0 (246)

One section, one defect. **S-PANCAKE-STRIP (Barney's ruling 1B):**
with the capsule pancaked over the App Library, Edit and Sort could
not be pressed (Barney, on-device, v239). Convicted by audit with
bounds evidence: `EdgePancake`'s touch strip is 36×72dp while the
visible sliver is 8×40dp — the v81 shortening shrank the sliver,
never the strip — and the strip's `pointerInput` consumed every
press in Initial pass, so the invisible pad around the sliver
(28dp wider, 16dp above and below) ate taps meant for the page
beneath, covering Sort's dock-side end and the chips' lower band.
The fix is 1B, not 1A: the strip box, layout and squash motion are
untouched; the detector now consults the pure gate
`pancakeConsumesPress` on the down position and consumes ONLY a
press that begins on the sliver's own bounds — every other press
in the strip is left unconsumed and falls through to the page.
The settled gestures (tap / inward swipe summon, long-press
choice) run exactly as before, starting on the sliver. V240Test
executes the gate over the strip's whole area (the consuming
region must equal the sliver rectangle derived from the settled
constants), the audit's overlap arithmetic as the regression case
(the strip still overlaps the header row by ~28dp on the inner
bottom-dock surface — it simply consumes nothing there now), the
chips' convicted coordinates, and a source pin that the shipped
detector consults the gate before its first consume. Disclosed
re-oracles: the six standing version pins (V223/V229/V234/V235/
V236/V237 `versionIs239` → `versionIs240`, 245 → 246, same
precedent). No new strings, no new pref keys, no new permissions.

## 0.239.0 (245)

Two sections. **S-WEATHER-CARD (U5, lead):** the For now weather card,
escape-hatched out of v238, lands as a first-class footer type
(`CapsuleCardType.WEATHER`, appended so the existing types' ordinals —
the plan's tie-break — never move). The plan admits it only while
`WeatherForNowState.candidateOn` holds: the v238 adapter toggle is ON
and the card is not ✕-dismissed for the process (the dismissal is
in-memory, the `dismissedPkg` shape; the standing control stays the
Settings toggle). Off = no candidate, so no card — and the probe never
consults the fetch plan, so no fetch. The probe beat
(`CapsuleIntentProbe`) refreshes the state beside the other producers:
store read, and (on + place chosen) the core-plan consult that is the
card's one fetch driver, under the plan's own cadence and failure
floor. The body is the pure `weatherCardModel`'s verdict, in the
family's card shape (CapsuleSolidSurface, sparkle header, purple
border): OUTLOOK renders the core outlook for the chosen place with
the attribution line directly under it; NO_PLACE is the honest empty
state ("No place chosen — choose one in Settings › Intent Engine, and
the forecast will show here."); NO_FORECAST (place chosen, nothing
servable — never fetched, failed, or aged past the core's 24h serving
limit) says so in words. No fabricated outlook exists in any state.
V239Test executes the gate, the plan (one WEATHER, at the fixed
WEATHER_RELEVANCE 0.6, ordered under a place trigger's 1.0 and over a
0.3 app pick), and the model's three states. **S-GLANCE-MIGRATION
(folded — it integrated cleanly, no escape hatch needed):** the legacy
glance weather (Glance.kt, v23–v194) is on WeatherCore now — the
core's cell door is the only route from a fix to a request (precise
coordinates are rounded at the door and never stored, never sent), the
request is the core's pinned `weatherForecastRequest` (its URL shape
and User-Agent), the parse is the core's fail-closed
`parseWeatherForecast`, and the rendered line derives from the core
observation (`glanceWeatherInfoFromObservation`: the family's
`weatherConditionLabel` vocabulary — the legacy table's "Clear", which
collided with the dictionary's verb, is gone — plus a class-keyed
glyph map). The cache is the core's form (raw response + cell +
fetched-at in `weather_cache`, re-parsed fail-closed on load via the
adapter's `weatherCacheFromParts`); the legacy store (baked
glyph/label/temp + the precise `weatherLat`/`weatherLon` pair) is
deleted on sight by the migrated load, never rounded-and-kept. What
stays the glance's own: its `showWeather` toggle, its coarse-permission
flow, its cadence (30-min freshness, 60s failure backoff, bounded
retry, tap-to-retry) — presentation policy, not engine. The morning
briefing's weather line rides the same derivation (it always read the
glance cache). Key registry: +3 DEVICE (`weatherCoreJson`,
`weatherCoreCell`, `weatherCoreFetchedAt` — DEVICE 93→96, KNOWN
242→245, V136ExportTest re-oracled; the six legacy keys stay
classified because the cleanup still names them). Disclosed
re-oracles: the six standing versionCode pins (V223/V229/V234/V235/
V236/V237 `versionIs238` → `versionIs239`, 244 → 245, incl. the
changelog-head version/code asserts in four of them). Suite of record:
**1203 run / 12 failures = the named baseline verbatim, ZERO new**
(1203 = 1193 + V239Test's 10, all passing; both message-bearing
baseline failures read at seal — LogicTest's untranslated list contains
none of this build's strings, V136's unclassified list is exactly the
baseline six). **Lint disclosure:** `lintVitalAnalyzeRelease` (and its
PlayRelease sibling) were EXCLUDED from the seal build — lint crashes
inside its own analysis ("Unexpected failure during lint analysis …
Found class org.jetbrains.kotlin.analysis.api.resolution
.KaCallableMemberCall, but interface was expected — this is a bug in
lint or one of the libraries it depends on") on Accessibility.kt, a
file this build does not touch, deterministically, across three runs
and a daemon restart. The compile and suite gates are green; the lost
check is lint's fatal-error pass only, named here rather than hidden.
APK `book-launcher-v239.apk` (7,292,157 B) SHA-256
`a7a383e92e8ef11a4488675927f96a2aafd32b0c85d14a43f924f8e267586df8`, signer
= the pin `b0421d87…25abc`, vc245/0.239.0 (aapt2 + apksigner). AAB via
route 3: laptop-unsigned (7,449,045 B, `d4ca35b9…f75192`), VM
jarsigner-signed `book-launcher-v239-play.aab` (7,468,453 B) SHA-256
`8dd19c63bf9bebda4372425022f5f7cc919f64141ffcdc18a5cb841c2a1ea850`,
fingerprint printed from the signed file `7E:04:7E:DA…0B:46` — exact.
Installs straight over v238. DEVICE-UNPROVEN: the weather card's rig
render + the glance line's on-rig read (the exercise is written out in
the HANDOVER for the HQ-coordinated AVD slot, alongside v238's owed
leg), and Barney's verdict on both surfaces.

## 0.238.0 (244)

Three sections. **S-GEO-REMOVE (lead):** v237's geofence removals threw on
Android S+ — the reconcile remove branch (and `unregisterAll`, same
construction) built the lookup PendingIntent with `FLAG_NO_CREATE` alone,
and the S+ mutability requirement applies to the creation call itself,
NO_CREATE lookups included. The rig convicted it (desired=0, removes=4,
ok=false, persisted stayed 4). Both remove sites and the registration now
build through pure helpers (`placeCardTriggerRequestCode`,
`placeCardRegistrationFlags`, `placeCardRemovalFlags` =
NO_CREATE|MUTABLE); the identity argument (extras are not identity —
Intent.filterEquals; matching creation mutability retrieves the same
record, FLAG_IMMUTABLE risks a null the code would read as "removed") is
in the file header and the HANDOVER. V238Test executes the constructions
and source-pins the helper usage. The rig leg (revoke fine → removes
succeed → dumpsys clear → persisted 0) is OUTSTANDING — the placecard AVD
was live under another session at seal; the exercise is written out in
the HANDOVER for the HQ-coordinated slot. **S-CORE-0200:** BookCore
0.19.0 + 0.20.0 adopted as one section, verified by my own measurement
against `scratch-0200-final-md5.txt` (27/27 vector files, dist SHA-256
`a8aa7345…f97`, VERSION "0.20.0", weather-vectors 191 lines / 183
outputs); the weather module joins the app source sets; TEN core-version
pins re-oracled to 0.20.0 (the commission named two) plus the six
standing versionCode pins to 244. **S-WEATHER-ADAPTER (folded):** the
Launcher hosts WeatherCore — disclosure rendered in Settings › Intent
Engine › For now & learning from the core's pinned lines, toggle
`weatherEnabled` default OFF (the core's contract pair, pinned in
V238Test), named-place route offered before the device-location route
(coarse permission in context, last-known only, core-rounded), the
attribution line under the outlook, plan-driven fetch (read-at-use, no
scheduling), cache re-parsed fail-closed on read, all ten new keys
classified DEVICE (DEVICE 83→93, KNOWN 232→242), wipe reachability in
both wipe paths. U5 (the For now weather card) leads v239 — named, not
dropped; the legacy glance weather is untouched and its migration onto
WeatherCore is named outstanding. Suite of record: **1193 run / 12
failures = the named baseline verbatim, ZERO new** (V238Test's 13 all
passing; **V157Test.pairingCodeRoundTripUnchanged passed** — this suite
is its repeated-run exercise; both message-bearing baseline failures
verified unchanged in kind). APK `book-launcher-v238.apk` (7,275,773 B)
SHA-256 `e5bb1dc5d0eebf9f8e1c8a845aa9b685720d0c132223f3404f0cd4583eee2cfc`,
signer = the pin `b0421d87…25abc`, vc244/0.238.0. AAB via route 3:
laptop-unsigned (7,437,171 B, `f3218651…f657`), VM jarsigner-signed
`book-launcher-v238-play.aab` (7,456,569 B) SHA-256
`f4ba3d40c7fe6d8a851f92e1419a2f580ee6ae05a0ae613c41e824c5da56fe4e`,
fingerprint printed from the signed file `7E:04:7E:DA…0B:46` — exact.
Installs straight over v237. DEVICE-UNPROVEN: the geo-remove rig leg +
adapter rig proof (slot owed), Barney's verdict on the adapter surface
and the standing at-Tesco arrival proof.

## 0.237.0 (243)

The performance & battery build, from the fleet audit of 31 December
(`audits/launcher-perf-battery-audit-2026-12-31.md`). Five convicted
costs removed; no behaviour change anywhere — the capsule, the clocks,
the sync trust and the place-card instruments all work exactly as
before, they just stop paying for work nobody sees. The audit's
headline stands: on the 30 December battery screen the Launcher was
already the most proportionate Boo(k) app (2.7% for 34 minutes of
screen time); this build removes the costs the code still carried.

- **S-PERF-1 — the diagnostics log no longer does file I/O on the
  caller's thread.** All 48 `DiagLog.log` call sites used to open the
  log file, append one line and read the WHOLE file back (rewriting it
  on trim) synchronously — including ~15 lines inside the 180 ms
  cold-birth window, several on the main thread. `DiagLog` now enqueues
  onto a single background writer (`DiagLogCore`: one FIFO queue, one
  daemon thread, amortised trim that re-reads before rewriting so a
  second process's appends merge instead of being clobbered). Order is
  preserved globally — stronger than the old per-tag order — and the
  200-line cap is unchanged. No line the old path kept can be lost:
  `recent()` flushes before reading (the settings card keeps its
  synchronous guarantee), and the crash path is explicit —
  `CrashGuard.record` ends with a bounded synchronous flush
  (`flushBounded`, 1.5 s) so a dying process still lands its lines.
  V237Test executes the writer against real files: order, the cap,
  concurrent producers, the writer-thread drain, the bounded flush,
  the foreign-append merge, and the v236 geofence reconcile lines
  (entry → add → done) landing in order through the new plumbing.
- **S-PERF-2 — the capsule's Vault watch stops polling while idle.**
  `vaultWatchLoop` woke every 700 ms whenever the screen was on —
  ~5,140 wakeups an hour — even with no capsule shown, just to
  re-decide "nothing to do". The Idle branch now suspends on a
  snapshot flow of exactly the inputs the decision reads (screen
  state, a capsule target existing, the Vault in front) and wakes only
  when one of them changes: zero periodic wakeups while idle. The
  700 ms cadence survives ONLY in the Query state (the foreground-app
  question genuinely needs polling), in its pre-v237 shape, and the
  screen-off branch is untouched (the v202 fix). The capsule's visible
  behaviour is unchanged; the watch decision itself
  (`vaultWatchTick`) is not modified.
- **S-PERF-3 — sync discovery stops re-hashing every sibling's
  certificate on every kick.** Discovery kicks arrive at every fleet
  process start, and each one fetched and SHA-256-hashed all six
  siblings' signing certificates. Discovery now keeps a
  version-keyed cache: the verified certs are served only for the
  exact (package, versionCode) they were verified for — the same pass
  already fetched each sibling's PackageInfo, so the key costs one
  plain `getPackageInfo` per sibling while versions are unchanged.
  A changed version always re-verifies; a failed verification evicts
  the entry; the live PROVE/handshake path never reads the cache (it
  still fetches the claimed app's certs fresh). One new device-class
  preference (`syncCertCache`, classified in backup export like the
  rest of the sync state). Residual, stated plainly: an entry is
  keyed by versionCode, so a same-versionCode reinstall under a
  different signer would be served the old certs at DISCOVERY level
  only — discovery gates probes and the headline; actual trust still
  requires the live signed ECDH handshake, which re-checks certs
  fresh. Pinned by V237Test items 10–12.
- **S-PERF-4 — one reconcile per cold birth, and no election probe on
  empty plans.** The rig measured the before: two no-op reconciles in
  one birth (1 ms and 2 ms) plus a third in the sibling process, each
  also paying the reflective Play-services election probe even when
  the plan was empty. Two fixes: the probe now runs only when the
  plan would actually register something
  (`placeCardElectionProbeNeeded`), keeping the v232 rule (probe at
  registration time, never cached) for non-empty plans; and a
  completed cycle's input signature is remembered for 30 s, so an
  identical trigger inside the window re-publishes the capability and
  returns without platform work. A failed cycle clears the signature —
  the next trigger retries in full. The dedupe is in-memory and
  per-process, stated plainly: a fresh process's first cycle always
  runs in full. After-numbers: the probe skip and the dedupe are
  pinned by executed pure tests (V237Test items 13–15); the rig
  re-measurement of the birth sequence is named outstanding in the
  HANDOVER (the emulator's geofence evaluator gap from v236 is
  unchanged; the birth reconcile lines themselves are DiagLog output
  and the after-state is readable from them on the next rig pass).
- **S-PERF-5 — one shared minute ticker.** The home clock (per
  composed instance: home, left panel, wizard and settings previews)
  and the glance's alarm tick each ran their own minute-aligned loop,
  and none was lifecycle-gated — they ticked and recomposed while the
  activity was stopped. Both now ride `MinuteClock`: one ticker loop
  per process publishing the current minute, collected STARTED-gated
  via the tree's lifecycle-observer idiom, so a stopped activity recomposes nothing
  and a resumed one replays the current minute at once. The phase is
  the settled one both loops used (minute boundary + 50 ms), pinned
  by V237Test item 16 — the clocks still change on the minute.
- **S-SHORTCUTS (folded at sealing — HQ commission 31 Dec 01:50,
  under the build-consolidation rule): app shortcuts handled
  generically.** The long-press menu has shown shortcut rows since
  v14, but the query lived inline in the composable, the rows were
  the raw platform list (disabled shortcuts included — a row that
  could only fail), a refused launch was swallowed by an empty
  catch, and the memo was keyed on the package alone. Now:
  `AppShortcuts.kt` carries a pure menu model
  (`AppShortcutEntry` → `appShortcutMenuRows` →
  `ShortcutLaunchRequest`) plus a thin platform adapter. Rows are
  enabled-only, in publisher rank order with a deterministic
  tie-break, capped at the settled four; the query (LauncherApps,
  dynamic + manifest + pinned in one pass, behind the host
  permission) and the launch are the adapter's; the launch returns
  a verdict and the menu toasts "Couldn't open that shortcut" when
  the platform refuses — the family's way, matching the pop-up row.
  Everything is keyed per (package, user): the memo takes
  `app.user`, entries carry the tree's `UserHandle.hashCode()` user
  key, and a work-profile row's launch request can never resolve to
  the personal profile's same-id shortcut. Nothing app-specific
  exists in the path — any app's published shortcuts surface the
  same way (pinned by V237Test item 23's negative pin). The
  AppLockGate flow is untouched (a locked app's shortcut still
  waits for unlock via `pendingShortcut`). Gate: V237Test items
  19–24 execute the model path against a fixture app entry. The
  rig leg — long-press a shortcut-publishing app (the Browser,
  once its "New tab" / "Private tab" build exists on the Browser
  line) on the AVD and launch from the menu — is named OUTSTANDING
  in the HANDOVER; it depends on the Browser department's build
  and is coordinated through HQ.
- Out of scope, per the audit: the hinge-angle listener (observed,
  minor; phone data decides) and the derived-home snapshot `commit()`
  (accepted cost, deliberate v220 ruling) are untouched. BookCore
  stays 0.18.1 — frozen vectors re-verified byte-identical at seal.
  One disclosed test re-oracle beyond the version pins:
  `V136ExportTest`'s preference-key counts move DEVICE 82→83 /
  KNOWN 231→232 for the new `syncCertCache` key (the classification
  test itself stays in the named baseline, its message unchanged).

## 0.236.0 (242)

**Place cards: no more silent failures.** The
registration trace
(`ecosystem/audits/launcher-placecard-geofence-registration-trace-2026-12-30.md`)
convicted the v233 fault: `PlaceCardGeofence.
reconcile`'s per-add catch swallowed every
failure with zero logging in the file, the
registered set persisted all-or-nothing on one
ok flag, and the capability's registration leg
read a volatile in-memory flag the publish
heartbeat kept re-publishing as fresh — a dead
registration presented fully green ("Showing"
+ Location "On") on the rig and, by the same
code, on Barney's phone. S1 (this build,
ships regardless): reconcile logs its plan,
every add/remove outcome (failures NAMED —
exception class + message) via DiagLog; each
success persists immediately; the cycle's
outcome is persisted in the store
(`placeCardReconcileOutcome`); the capability
derives its registration leg from the
persisted sets at publish time, with the four
legs logged on change; the trigger receiver
logs arrivals and faults; and the Place cards
page gains a plain-words "not live" state when
places are saved but registration is not live.
S2 (rig, same build cycle): the instrument
named the exception verbatim on its first
reconcile — `java.lang.IllegalArgumentException:
pending intent must be mutable`, on every add.
Not the trace's leading candidate (a
service-side SecurityException): the geofence
path refuses an IMMUTABLE PendingIntent
because the platform must fill in the
proximity-entering extra when the alert
fires, and v232's trigger intent was created
FLAG_IMMUTABLE. S3 (the fix the name
dictates): the trigger PendingIntent is
FLAG_MUTABLE (explicit component, non-exported
receiver, the platform the only sender), and
the removal lookups take FLAG_NO_CREATE
alone. The GMS adapter was NOT shipped — the
framework path was never blocked by the
platform, so the adapter isn't needed; the
header's named stop is corrected on the
record in the file. Full record: HANDOVER
v236.

## 0.235.0 (241)

**The pin build.** S-GHOST — the ghost-mouth
queue record
(`ecosystem/audits/launcher-ghost-mouth-removal-queued-2026-12-30.md`)
was inventoried by path-data grep before any
edit, and the inventory is the finding: the
only ghost-bearing artefacts in the shipped
tree are the two launcher ICON files — the
named, ruled divergence (the icon stands, not
changed, silently or otherwise; the
monochrome layer is Barney's approved Variant
C). Every in-app surface carries no ghost at
all (no capsule ghost mark, no "ghost"
DuoGlyph kind, empty states ship the island
glyph). There is no in-app mouth to remove;
v235 instead PINS the inventoried state in
V235Test (the mouth-arc signatures may occur
only in the two icon files; both icon files
still carry their smile, unaltered). No
behavioural change; JVM-pinned — the rig leg
is not-applicable to a no-change section and
is named outstanding in HANDOVER.md.
**S-CORE — BookCore 0.18.1** (Registry
Amendment) re-vendored under the standing
rule: AutoCore's Wallet row flips to
syncService = true (the Wallet hosts the full
sync server half since its v0.1.23; the flag
now tells the truth and advertises the
Launcher-initiated direction; the Keyboard
row stays false). All 27 frozen vector files
md5-identical to Engine's 0.18.1 baseline;
the amendment's one behaviour-visible change
(the Wallet flag) forces one disclosed
re-oracle (V157Test's registry pin, split by
row) plus the standing core/version pin
re-oracles. Full record in HANDOVER.md.

## 0.234.0 (240)

**Izzy's two traced fixes** (trace:
`ecosystem/audits/launcher-izzy-my-contrast-gap-trace-2026-12-29.md`).
S1 — Material You DARK contrast: the card role
(`tileBg`) leaves the primaryContainer family in
the dark register only — it now steps from
`surfaceContainerHigh` at the same .82 alpha, so
card↔plate and dock↔card become role steps
instead of alpha steps of one colour (device
measured 4 and 3 against the §13.4 dark floor of
16). Plate and dock keep primaryContainer; MY
light and every fixed scheme are byte-identical.
The missing MY-dark adjacency assertions are
added in V234Test and proven per seed on
render boards. S2 — the taskbar-overlay
Library's bottom seam closes flush: the window
exclusion is now band − 6 (the dock slack: band
top 110 vs dock surface top 104), the retract
handle returns to its v111 2dp seat, the content
reserve follows (38dp), and the content box no
longer applies `navigationBarsPadding()` for
the bottom dock (the band already carries the
pad — it was counted twice; side docks keep
it). Device proof is owed on Izzy's phone.
S3 (folded) — PlaceCard step-2 disclosure
strengthened to Google's template sentence
shape (collects location data to enable place
cards even when the app is closed or not in
use), keeping the on-device-only facts; copy
only. **S-CORE — BookCore 0.18.0** re-vendored
under the standing rule (SettingsSync brick;
all 25 pre-existing frozen vector files
md5-identical to Engine's 0.18.0 baseline, the
new settingssync file additive; seven core pins
re-oracled; no SettingsSync consumption in this
build). Full record in HANDOVER.md.

## 0.233.0 (239)

**One merge law adopted — the v231 STOP lifts.** Concept
Forget / Allow-again (Settings › Intent Engine › Learned
interests) now author FeedbackCore CONCEPT records through
the v231 seam, with the core's hashed subject
(`conceptFeedbackSubject` — never a raw concept id). The
merged profile is constructed by the core's
`mergedConceptProfile` over the unified fold (authored
CONCEPT acts + the legacy tier converted from snapshot
fields at first-appearance timestamps), and the search
gate's concept leg reads the unified fold through
`feedbackGateForConcept`. The old direct
`ConceptMerge.merge` profile read is deleted; publishing
is unchanged (`z:`/`u:` still emitted and parsed — they
are the legacy tier's evidence). Full record in
HANDOVER.md.

**S-CORE — BookCore 0.17.1.** The 0.16.0 One Merge Law
content adopted as specified in the adoption prep
(gate re-verification addendum in
`ecosystem/audits/launcher-0160-adoption-prep-2026-12-29.md`);
0.17.0 Registry Completion and the 0.17.1 extraction
regeneration folded under the standing rule — neither
touches the adoption's surfaces. Core pins in tests
re-oracled 0.17.0 → 0.17.1, disclosed in HANDOVER.md.

**Privacy wording (HQ-settled).** Two lines corrected to the
whole truth — Line 1 (Intent Engine header): "No account, no
analytics, no server — your learning stays yours, synced
encrypted between your own devices only." Line 2 (About):
"Privacy: personalisation is calculated on your devices and
stored only on them. No account, no tracking, no server — if
sync is on, it travels encrypted between your own devices
and nowhere else; the only other network traffic is fetching
the RSS feeds you chose." HU translated; the other languages
fall back to the new English rather than keep stating the
old locality claim (the v231 precedent). Reversible on
Barney's word.

## 0.232.0 (238)

**Place cards — the WALLET_MOMENT capsule type gets its
first producer.** When the user has been inside a saved
place's radius for 60 continuous seconds, the Wallet card
bound to that place appears in the capsule, resolved by
BookCore 0.15.0's PlaceCard rule and gated by the
FeedbackCore fold on the PLACE_CARD kind.

**S-CORE — BookCore 0.15.0 surface adopted** (PlaceCard
module, PLACE_CARD FeedbackSubjectKind, `cardDisplayName`
on the binding). The shared tree's BookCore.VERSION
already reads 0.16.0 (phase 2 in flight in the tree); the
0.16.0 app-side adoption trigger had NOT landed at seal
(no 0.16.0 handover file, no conceptmergelaw vectors), so
the adoption is NOT folded — PlaceCard ships alone, per
the commission. Frozen vectors: all 24 files in Engine's
post-0.15.0 baseline md5-verified from this side, zero
deviations; against the pre-0.15 baseline the only
difference is the named FB.kindWires re-freeze plus
additive pins. Core pins in tests re-oracled 0.14.0 →
0.16.0 (the tree's current VERSION), disclosed in
HANDOVER.md.

**S1 — consumption + capability signal.**
`PlaceCardLauncher.kt`: bindings merge at the existing
sync consume point beside feedback (fold-winner merge,
tombstones kept, category-filtered), ride `pullStateLog`
as themselves, and resolve through core's
`resolvePlaceCardForPlace` — the app adds no pick of its
own. The capability signal publishes exactly {publisher
id, capable boolean, published-at} via a new pin-gated
`SyncProvider.call` method (`place-card-capability`,
v228 verified-sibling pattern; publish-before-serve so a
revocation is never served stale); device-local, never
synced, DEVICE-classified for backup. Capable requires
the master switch ON + FINE + BACKGROUND + registration
live (Q6: foreground-only is not "registration live" —
the Wallet fires instead).

**S2 — geofence election.** Framework proximity alerts
are the shipped universal backend (no GMS dependency; the
app stays fully functional GMS-free). The GMS adapter is
a NAMED STOP: the election seam, detection predicate and
degrade law ship and are executed in tests, but the GMS
registration adapter itself is not shipped — driving the
Geofencing client reflectively could not be verified in
this environment, and wiring it unverified on the
registration path was judged not clean under the
commission's escape hatch. Radius: 100 m floor applied at
the registration boundary (the record is never
rewritten), ~150 m default. No polling, ever.
Registrations reconcile from the fold on consume, on
process start, on BOOT_COMPLETED and from Settings.

**S3 — the capsule card.** First producer for
WALLET_MOMENT, feeding `capsuleCardPlan` unchanged (one
card per type; §74 capsule untouched). Dwell 60 s
continuous; early exit resets; 3 h staleness cap. Tap
fires the Wallet's own contract — `bookwallet://card/
{cardRef}`, consumed from Dept: Intent Wallet's
placecard-tap-contract.md (implemented by Wallet
v0.1.12) — records usage, never dismisses. ✕ = Not now
(NOT_NOW +4 h). Long-press menu, verbatim and in order:
"Open card" · "Not now" ("Hide for this visit") ·
"Don't show this card here" (DONT_SUGGEST on the binding
via the PLACE_CARD kind through v231's `authorFeedback`
seam) · "Why this card?" (explains, authors nothing). No
place-wide or global menu entry. Card line:
`cardDisplayName` when present, else "Loyalty card — tap
to open". Named deviation: the menu renders inline (the
capsule's established expansion pattern — the card also
runs in the overlay window, where a dialog cannot), not
as the spec's §8 sheet; entries, order, copy and acts are
verbatim.

**S4 — Settings.** Settings › Live Capsule › Place cards
(the spec's "Pop-ups & capsule behaviour" group is the
shipped taxonomy's "Live Capsule" top): §9.6 explainer
verbatim; master switch (default ON; off unregisters
everything and publishes capable=false); honest Location
row with the two-step flow (FINE in-context, then
BACKGROUND via system settings); the active backend
NAMED in the honesty copy (framework copy states plainly
that a card can arrive a few minutes late); Saved places
list with "Show again" (ALLOW_AGAIN) on suppressed rows.
No "geofence"/"radius"/"dwell" in any user-facing string.
Empty state uses the island glyph (the DuoGlyph set has
no ghost glyph) — named in HANDOVER.md.

**S5 — feedback gate.** The PLACE_CARD fold suppresses
the candidate per binding; the dismissal round trip
(author → fold → suppressed; allow-again lifts) is
executed in V232Test, including the forged-act and
reversed-arrival cases.

**New permissions:** ACCESS_FINE_LOCATION,
ACCESS_BACKGROUND_LOCATION, RECEIVE_BOOT_COMPLETED —
all asked in context from the Place cards page, never
cold. Location never leaves the phone, is never stored
and is never synced.

## 0.231.0 (237)

**FeedbackCore adoption — Barney's 28 December law executed
in full: "We need obviously all user feedback to go back and
forth not just pushing our learned data on to the user."**
v230 closed the search consumption bypass and landed the
fold; v231 makes the Launcher an AUTHOR of FeedbackCore
records on every surface the 28 December audit named, and
consumes the fold at the three non-search surfaces the
audit's asymmetry ran through. The founding case is closed
from both sides: a "Don't suggest this" on a website now
travels the fleet as a signed record and is honoured by the
browsing filter that consumes the (always-travelling) visit
data — and fifty more visits cannot resurrect it, because
the gate reads no weight.

**S1 — authoring.** One new seam, `authorFeedback`
(FeedbackLauncher.kt): the act is built into a core
FeedbackCore record, appended to this device's signed sync
chain (the chain keeps the full history; the store merge
keeps the fold winner per item), written through into the
local feedback store immediately, and gossiped best-effort
to paired siblings on the standing revoke-parcel shape;
while sync is paused the act is still authored and held
locally, and travels via pull/publish when sync runs.
Wired surfaces: (i) the For now browsing card —
`browsingFeedback` authors HOST don't-suggest / not-now
(+7 days, the standing window) beside its local writes;
(ii) app-suggestion acts — authored once at the
`IntentStore.feedback` seam every surface funnels through
(the Why-this? dialog, the capsule ✕, the capsule "Not
now"), so the dismissal's NOT_NOW (+7 days) record rides
the exact tap that also records the soft local decay,
which stays local (it is per-suggestion-bucket learning;
the record is the user's word, the weight is learning);
(iii) hidden apps — hide authors PACKAGE hide, unhide
authors allow-again (subject = the package; the fold's
package namespace is package-keyed, and a hide is a
statement about the app — the local hidden-apps set stays
the per-device PIN-vault list, unchanged); (iv) Library
category acts — `setCategoryOverride` authors a category
correction (subject = the appKey the override system
itself keys on) or allow-again when cleared; a custom
category rename re-authors the correction under the new
name per migrated app; a delete and the uninstall cleanup
author allow-again per dropped key, so the fold cannot
resurrect a dead correction after a reinstall.
**STOPPED, named:** learned-interests concept acts
(Forget / Allow again on concepts) author NO FeedbackCore
records in v231. The audit found they already travel
inside the concept-weights record, honoured as a hard
gate in the core — but the two vehicles merge by
different laws (the concept record unions `dontSuggest`
across the newest snapshot per origin; FeedbackCore is
per-item last-writer-wins across origins), so the same
act recorded on both roads can diverge: an "Allow again"
on one device would lift the fold ban while another
device's older concept snapshot still bans the topic,
and the search gate reads both. The commission's stop
condition is met; the concept acts keep travelling the
weights road exactly as today. Brick request to Engine:
one merge law for concept explicit state, after which
the Launcher authors them on the feedback road too.
FORGET (erase learned data for an app) authors nothing
either — it is not a gate act and the contract has no
act for it; mapping it to don't-suggest would change
what the user asked for.

**S2 — consumption at the non-search surfaces.** The
fold gates, ahead of any learned weight, unioned with
this device's local acts exactly as v230's search gate
does: (i) `browsingSuggestions()` reads
`suppressedSubjects(fold, HOST)` into its filter — the
core's founding consumer shape; (ii) `IntentStore`'s
package gate unions the fold's PACKAGE suppressions, so
a fleet-authored don't-suggest or hide stops the app
being suggested here even with no local act, while a
local dismissal's decaying weight remains in addition;
(iii) the Library's applied category overrides are the
local map folded with the core's per-item winners
(`categoryOverridesWithFold`: a fold correction sets, a
fold allow-again removes; pre-v231 local corrections —
which predate any fold act by construction — stand until
a fleet act speaks). Pull serving carries the real
signed feedback updates inside the state log
(`pullStateLog`), so a recovering peer's `planPull`
fold verifies and serves the winners — the store's
updates ride as themselves, never as record shells.
The precedence everywhere is the core's pattern
generalised: the feedback set is a GATE ahead of
learned weights; only a newer explicit act lifts it.

**S3 — proof + hygiene (V231Test, 14 tests).** Executed:
the surface mappings (incl. FORGET → no record) and
every authored record shape through the core's strict
parse; the full round trip — acts authored with a
software identity, merged into a second member's store,
folded, and honoured at the browsing filter (the
founding case), the package gate set and the Library's
applied overrides; last-writer-wins by authored-at with
arrival order reversed; not-now expiry at +1d/+8d;
forged correction and hide updates (wrong key) and a
subject-tampered update folding to nothing — v230's
forgery proof extended to the new surfaces; pull serving
the fold winners (the allow-again, not the superseded
ban) and the served lines folding back to the same
state; the store's serialise/parse round trip. Hygiene:
NO new pref keys (authored acts persist into v230's
feedback store — DEVICE-classified, never exported, as
before); the level-3 wipe clears the local copies via
the fleet-security clearer on both level-3 paths, and
the wipe's learned branch still clears the host sets
S1 writes (source-pinned). The search panel's press
gate + DiagLog instruments are untouched (re-pinned).

**Wording.** The Why-this? dialog's sentence "Feedback
is stored only on this phone and changes future
ranking." was the audit's named falsehood; it now reads
"Feedback is shared across your Boo(k) apps and
devices, and changes future ranking." (EN + HU; the
other 17 languages fall back to the new English until
translated — the old translations stated the falsehood
and were blanked rather than left lying). Flagged and
reviewed, deliberately unchanged: the Intent Engine
header's "Everything stays on this phone. No account,
no analytics upload." and the About privacy line — both
speak of accounts and uploads (no server exists; fleet
sync is encrypted between the user's own apps and
devices) and neither describes feedback as local-only;
both predate this build and already coexisted with
synced concept weights. Rewriting the general privacy
copy is a wording decision for Barney/HQ, not a
correctness fix in this build.

**S-CORE fold — BookCore 0.14.0 (fold-if-safe).** The
tree stood at 0.13.0 as commissioned; 0.14.0 landed in
the shared tree meanwhile (ConnectionShareCore — an
additive surface in the security-core module, consumed
by NO Launcher code in this build — and the
ReleaseStates Mail row, Engine's deliberate releasestate
re-freeze). Folded as its own section under Barney's
17:45 rule: the safety test passed (frozen vectors
md5-verified from this side, 23/23 against the brick's
baseline; the fold lands as this named section; the
suite stands at the named baseline with zero new
failures). User-visible consequence, intended: the
"More Boo(k) apps" shelf gains the Boo(k) Mail row
(COMING_SOON, no Play URL). Disclosed re-oracles: the
seven core-version pins 0.13.0 → 0.14.0 (V196Test,
V215Test, V224Test, V225Test, V226Test, V227Test,
V228Test); V223Test's shelf-rows and setup-rows
expectations gain "mail"; the two current-build
version pins move to 237 / 0.231.0 (V223Test,
V229Test).

Sideload-only: Play stays put until Barney's verdict.

## 0.230.0 (236)
- SLICE 2 — INTENT SEARCH COMPLETED, AUDIT-FIRST (commission: close what slice 2 actually still owed after v227's disclosure that re-rank wiring and settings hosting + persistence already shipped live in v216). S1 CONFORMANCE AUDIT, line by line against the Intent Search department's slice definitions: re-rank wiring = the module's OWN ProfileIntentScorer over LearningStore.mergedProfile, with the app delegate filling conceptIds via the shared ContentClassifier — exactly the app-layer wiring the module's HANDOVER §4 prescribes (NOT a local shape); suppression active (Don't suggest on any concept withholds absolutely, Not now on all concepts withholds until expiry — executed at the seam). Settings hosting + persistence = FULL: the module's own copy rendered verbatim (DEFAULT_PANEL_LINE / PENDING_SEAT_LINE / OPT_IN_LINE / QWANT_UNVERIFIED_LINE / OPT_IN_WARNING) plus the master switch and per-engine opt-in toggles, persisted (intentSearchOptInsV216, backup-classified) and honoured by the engine call. Fallback = the user's chosen provider only (explicit, else the Addendum S adopted value); no choice anywhere = NO fallback row, never a dead tap. Private/device mode never calls the engine (zero fetches; the module's hard gate is executed). TWO GAPS CONVICTED and closed in S3; the third seat re-probed in S2.
- S2 — THIRD-SEAT RE-PROBE (PROBE-2 method, build environment, the exact request shapes the app uses: adapter-built Qwant requests + the adapter-pattern Mojeek GET, desktop PROBE_USER_AGENT, the Step-1 query set). QWANT: HTTP 403 with the exact Step-1 body {"status":"error","data":{"error_code":50}} on all three queries — the adapter's capture-verified Blocked path, again. MOJEEK: no HTTP response of any kind (curl exit 52, empty reply) on all three queries, the homepage, www + bare domain, curl + Python — the Probe-2 egress-drop replicated exactly. NEITHER ENGINE QUALIFIES: the seat stays PENDING (PendingThirdSeat untouched; panel stays the capture-verified duo). Stated plainly, as Probe 2 stated it: this environment's egress is a datacentre/proxy IP and Mojeek's failure mode is an IP-level drop — the probe does NOT prove Mojeek would refuse a phone; the seat remains held for a true on-device capture under Decision 4.
- S3a — COOLDOWN PERSISTENCE (gap G1: slice 1's honesty condition 2 assigned persistence to slice 2; the shipped wiring kept cooldowns per-process, so a blocked engine could be re-queried sooner after a restart). The core tracker gains ONE additive API (restoreCooldownUntil — a past deadline is a no-op, a restore never shortens a longer live deadline; the tracker stays the single writer of "cooling down"). The app persists the tracker's deadlines in the new syncSearchCooldowns pref ("engineId=untilMs" pairs) after each search settles and restores them once per process before the first fan-out. Disclosed re-oracle: V227Test.sliceOneCooldownsResetWithTheProcess is rewritten to the slice-2 truth (the tracker alone still resets — persistence is the app's restore step, executed in V230Test). The new pref key is DEVICE-classified in BACKUP_DEVICE_KEYS (never exported).
- S3b — THE SEARCH SUPPRESSION PATH NOW HONOURS THE FLEET FEEDBACK RECORD (gap G2: FeedbackCore, BookCore 0.11.0 §B, existed as a record class but the Launcher neither authored nor consumed it — web search withheld only on the concept-weights vehicle, so an explicit act arriving in the canonical FeedbackCore form was invisible to search). Consume-side, scoped to search: verified explicit-feedback updates from consumed packages are persisted beside the v228 evidence store (new syncFeedbackUpdates pref, DEVICE-classified, bounded at 512 items, one fold-winner per item under the core's own writer order) and folded by the core's feedbackState (which re-verifies every update — a tampered stored line never reaches the fold). The search scorer now runs the explicit gate BEFORE the learned profile: HOST acts (Don't suggest / Hide withhold; an in-window Not now withholds; an expired Not now or a newer Allow again lifts — the core's feedbackGate decides) and CONCEPT acts (Don't suggest on ANY concept withholds absolutely; Not now on ALL withholds), unioned with this device's local host sets (the For-now card's own Don't suggest / Not now — the user's word honoured whichever vehicle carries it). The profile gate inside ProfileIntentScorer still runs for everything the explicit gate passes: unioned, never alternatives. Withheld results keep surfacing in the existing "Withheld by your Intent Engine choices" count. NAMED STOP: authoring FeedbackCore records from the Launcher's own surfaces (For-now cards, Why-this? dialog, Learned interests, Library corrections) and consuming the fold at non-search surfaces is NOT in this build — that is the Launcher-wide FeedbackCore adoption queued as its own section on 28 Dec; the fold accessor (fleetFeedbackState) lands here for it to build on.
- PLUMBING — versionCode 236 / 0.230.0, CURRENT_VERSION_CODE 236; NO new permissions; the search panel's press gate and DiagLog instruments are untouched — no MainActivity panel code changed (the section file gained two store calls around the fan-out; the scorer gained the gate). The intent-search module gains the one additive cooldown API (Dept: Intent Search notified via the HANDOVER — their module suite is untouched and still passes 56/0; the API is executed from this side in V230Test).
- S-CORE — BookCore 0.12.0 → 0.13.0 FOLDED IN under Barney's standing fold-if-safe rule (the core landed mid-build: DataPacksCore, DATA-PACKS-HANDOVER, 29 Dec). Safety evidence from this side: the brick is a new additive surface (a dedicated "data-packs" category outside the frozen enum, the key-rotation/feedback precedent; no Launcher code consumes DataPacksCore in this build); every pre-existing frozen vector output is md5-identical to Engine's 0.13.0 baseline (scratch-0130-baseline-md5.txt, 22/22 OK — the fold's STOP condition checked, not triggered); the seven standing core-version pins (V196/V215/V224/V225/V226/V227/V228) re-oracled 0.12.0 → 0.13.0, value only, disclosed here. v230 ships BookCore 0.13.0. Disclosed re-oracles beyond the core pins: V136ExportTest backup counts 73→75 DEVICE / 222→224 KNOWN (+2 v230 keys); V227Test cooldown test rewritten (above); V223Test.versionIs229 → versionIs230 and V229Test.versionIs229 → versionIs230 (the standing current-build pin precedent). Sideload-only: NOT pushed to Play — Barney's push word gates it. Direct install-over v229.

## 0.229.0 (235)
- THE DRAWING-SPEC REBUILD (single source: launcher-drawing-spec-2026-12-28.md; the spec supersedes the v225 finish-only refresher scope wherever they conflict — Barney's ruling 28 Dec 20:09; the v225 stopped remainder — the L7 type-scale tranche, L8 group rhythm, L10 settle, L11 padding, LW-2 wizard sizes — folds into this build per §19). FINISH ONLY: no option removed, merged, demoted, hidden or defaulted-off (Guard 6); no object moved or re-placed (Guard 7); the search panel's press gate and instruments are untouched; the capsule is §4 REFERENCE — untouched, solid black, taskbar window untouched.
- SCHEMES (§13): the Boo(k) scheme takes the C-L1 DRAWN values from the board of record (scheme-launcher-book.webp) in both registers — book-dark sheet 201B42 @ .82, sheetSolid 201B42, onSheet F2F3FA, accent A2A8FF, link C0C4FF, dockBg 3B3464 @ .55, searchBarBg 2C2653 @ .80, chipBg 38336B @ .65, chipSelected A2A8FF/16182B, border white @ .30, field 1A1533 -> 0D0B1F, tiles 292049/342C5E, iconBg 2B2452, scrims 14112E @ .42/.24/.52; book-light sheet F4F5FF @ .94, sheetSolid EFF1FF, onSheet 171A2B, accent/link 474ED1, dockBg F2F3FF @ .92, chipBg DCDEFA, chipSelected 474ED1/white, border 171A2B @ .20, field E8EBFF -> D3D7F7, scrims white @ .40/.22/.48. Glass alphas stand exactly as shipped and as §13.2 pins them (sheet .78 glassdark / .82 glasslight, sheetSolid .94/.96, dock .72). NAMED SPEC-INTERNAL CONFLICT: §13.1's unmarked blue and glasslight rows carry the PRE-delta values (blue sheet/sheetSolid 0E1626, glasslight sheet F4F4F6 / bg DEE1E7), while §13.4 states the re-targeted rows (book, blue, glassdark surface, book-light, glasslight bg) ARE the delta addendum §1.3 values — and the table's blue (0E1626) fails §13.4's own adjacent-pair surface floor against duo. Reading: §13.4 + the device-passed v225 delta govern — blue and glasslight KEEP the delta values (blue 0A1C38/04102A incl. its scrim stops; glasslight F4F6F9/E2E8F0), disclosed here and in the HANDOVER. The book pair floor: §13.4 judges floors on sheetSolid and excludes gradient fields (backdrops) — the surface leg binds and clears (201B42 vs duo, MCD >= 16, executed); the drawn field stops (1A1533 -> 0D0B1F) are the board's, not a floor surface (V225Test's informational bg leg re-oracled to the drawn separation, noted inline).
- COMPONENTS (§9.4, C-L2): the family switch replaces the stock Material switch everywhere (SettingSwitch rows + the Discover custom-feed toggle — the last stock Switch in the app): track 48x28dp pill, OFF = chipBg track / muted thumb, ON = the family brand gradient (135deg, #5B63E6 -> #159C88, §1.5 — new brandGradient(); accentGradient() stays scheme-resolved), thumb 20dp white inset 4dp, 200ms standard-curve animation. VISUAL ONLY: the On/Off text label and the merged Role.Switch row semantics (v136/v197) are byte-identical. The family slider (DuoSlider) replaces all six stock Slider call sites: track 4dp pill, filled portion = brand gradient, thumb 20dp sheetSolid + 1dp border outline + level-1 shadow; ranges, steps, defaults, previews and the call sites' own trailing value labels unchanged. SegmentedChoice: track pill 999 (was 28), padding 4dp (was 3 — the v225 freeze stop superseded by the spec), selected label 13/600 chipSelectedFg, unselected 13/500 muted.
- SETTINGS SURFACES (§9.1-9.3): SettingsCard fill chipBg -> sheetSolid, group rhythm = token 24dp gap (12dp per side), card padding 16; header well -> rounded square 40dp radius 12 in the iconBg role, glyph 20dp (light register: the scheme's deep accent tone). Category pane + DetailPane headers 24sp -> token title 20/600 ls -0.1, subtitles 13 -> 14 (bodySmall). Category list surface -> sheetSolid; category wells -> rounded square 40dp r12 filled by the §9.3 tint treatment (dark: category tint blended 82% toward sheetSolid, glyph = tint full strength; light: tint @ .14 over the card fill, glyph = deep tone) — the saturated solid circles of §17 line 28 are gone from the category pane, the submenu list, the search results and the Intent Engine children list alike; user-created LIBRARY categories keep their user-chosen colours (§7.4 boundary held). Row padding 14 -> 16 horizontal; row titles 16/400, subtitles 14/400; chevrons 20dp; dividers keep the scheme-aware hairline; the settings search field fill -> searchBarBg role. SettingsGroupTitle -> token label (13/600 ls +0.1).
- THEME SURFACES (§10): scheme grid gap 8 -> 12dp; ThemeCard fill = the PREVIEWED scheme's own sheetSolid with 1dp of that scheme's border (selected ring stays 2dp in the current scheme's accent + the 22dp check badge); card name 14/600 in the previewed scheme's onSheet (was the current theme's, fit-shrunk 13). Material You palette circles 30 -> 36dp, selected ring 2.5 -> 2dp. Frosted Glass card + variant segmented + the canonical E2 line unchanged; background-tint and element-darkness sliders ride DuoSlider.
- SEARCH (§6): the sheet scrim is the scheme's scrim-role stops (scrimTop/Mid/Bottom) composited over the field — the morph-tied alpha curve kept exactly (each stop's alpha x morph; GUARD held); the sheet border 1.5dp @ .55 -> 1dp accentGradient() at full strength (C-L3's named exception — scheme-resolved, NOT the brand gradient); the device-mode bar border -> 1dp border role. HELD, named: the bars' settled heights (in-sheet 58dp, Library 64dp) are device-proven (v72) and stand over the §6.4 52dp token; the §6.4 button constant (O40 #2A2C33) has no corresponding control in the shipped bars (submission is the IME action and row taps; the dock dots are dock geometry under Guard 7) — both named for HQ in the HANDOVER. Sheet morph + Library search morph take the §14 emphasized token (320ms, emphasized curve; was 340).
- HOME / DIALOGS / WIZARD / TUTORIAL (§3.1, §8, §11): the page-edit frames (book + full-screen) go from 1.5dp full-accent @ .65 (the §17 line 7 fault form) to 1dp at the border role. Every custom dialog surface converges to the §8 treatment (sheetSolid, radius 28): the widget picker, the app menu (was the translucent sheet @ 30dp) and both user-category dialogs. Wizard step titles -> token headline (28/700 ls -0.3 lh 34; was 27 SemiBold), body -> token body (16/400 lh 24; was 15). Tutorial mock surface 24 -> card tier 20.
- TOKENS (§2/§14): DuoTokens.cardRadius 24 -> 20 (the token now matches the shipped tier), anim tokens 180/260/340 -> the §14 set 120/200/320 (+ DuoMotion FAST/STANDARD/EMPHASIZED/SLOW 120/200/320/480 and the three token curves as DuoStandardEasing/DuoEmphasizedEasing/DuoExitEasing); expressiveTypography() IS the §2.4 token type scale per role (display 40/700 ls-0.5, headline 28/700 ls-0.3, title 20/600 ls-0.1, body 16/400, bodySmall 14/400, label 13/600 ls+0.1, caption 12/400 ls+0.1, micro 11/500 ls+0.2 — the L7 tranche); squircle corner ratio 0.29 -> the token 0.28 (IconStyles, both sites; artwork fraction 0.86 unchanged).
- SUPPORT/SHELF (§12): the word "coffee" appears in no user-facing string (grep-verified; the coffee_* product IDs are plumbing); the cross-promo shelf's PLANNED / IN THE WORKS states now carry the disabled pill form like every other state (was bare text).
- INSETS CONTRACT (HQ standing rule 28 Dec 20:46 — verified per surface, table in the HANDOVER): MainActivity, SettingsActivity, SearchActivity and LibraryOverlayActivity all run edge-to-edge; the Settings path consumes insets at the SettingsScreen root (statusBars + navigationBars + imePadding before the panes render — the v227 item-12 question answered structurally; Barney's device eye is the D-evidence), the wizard and tutorial pad their own roots, the Library overlay pads its root, SearchActivity's sheet self-caps inside the screen via its status/IME maths, SafeActivity is not edge-to-edge by design (opaque system bars, fixed-padding content), and the capsule/taskbar overlay windows read system insets directly (§4 REFERENCE untouched).
- CORE: BookCore stays 0.11.0 — core 0.12.0 (ExtractionCore) has NOT landed as a versioned core (Engine's tree carries extraction sources and 0.12.0 scratch logs, but BookCore.VERSION still reads 0.11.0 and no landing handover exists), so the fold-if-safe rule does not trigger; named here per the commission — it leads the next build if it lands. Frozen vector outputs untouched (no core change). Disclosed re-oracles: V225Test (7 pins — see the file) and V227Test (C5 bookdark pin), each noted inline; V223Test.versionIs228 RENAMED versionIs229 per the standing current-build-pin precedent (to confirm at seal). No new permissions, no new pref keys, no persisted-format changes. Sideload-only: NOT pushed to Play — Barney's push word gates it. Direct install-over v228.

## 0.228.0 (234)
- S-SYNC — RENDEZVOUSCORE ADOPTION (the Vault v0.5.30 pattern, re-implemented in Kotlin against the same core; RENDEZVOUS-HANDOVER). New RendezvousLauncher.kt: a pure adapter over com.walhsys.bookcore.rendezvous (window index/cadence, tag/seal derivation, BoardPost build — buildPointer + signRendezvousBoardItem with the PAIR SECRET, not the tag seed, the exact bug the Vault's adoption tests caught and V228Test pins here too — verify-before-open, candidate factories, dial targets, BEP 5 bencode codec) plus a platform transport (minimal BEP 5/BEP 44 UDP DHT client: bootstrap routers, find_node/get/put; the hole-punch TCP dial to the peer's fleet host port 47821). Pair secrets come from the existing ECDH agree path (keystoreAgree against the peer's pinned agree key); peers are pairedDevices with source == "paired" only; discovered endpoints merge into the new syncPeerEndpoints pref in the Vault's exact shape ("fingerprint=host:port" entries, ';'-joined). The round hooks into kickSameDeviceSync after the join, gated on sync on + auto on, best-effort, every failure swallowed, status line in the new syncRendezvousStatus pref, per-peer last-posted window in syncRendezvousPosted. Window decision, named: the Launcher has no window-minutes setting, so the round runs on the core default (30 min) — the same epoch-aligned windows sync already agrees from the clock. The §10 mailbox is UNTOUCHED, no existing transport changed, nothing here touches the sync log — no frozen sync output moved (md5-verified from this side against scratch-0110-baseline-md5.txt). HONEST LIMIT: no live DHT traffic was exercised from the build environment; DHT behaviour and hole-punch rates are device questions.
- S-NOTICE — FLEET-SECURITY SURFACING (the family-standard section; classification is the core's classifyFleetSecurity, consumed via BookCore 0.11.0; surfacing mirrors the Vault's FleetNotice.java). New FleetSecurityLauncher.kt. THE EVIDENCE STORE: this app persists record stores, not an update log, so the classifier's input is supplied honestly by a new bounded syncFleetEvidence pref — verified updates from consumeSyncFromApp (hooked at its verify() filter) persisted via the core's own serialiseSyncUpdate/parseSyncUpdate, pruned to ALL rotation-record updates plus the newest update per origin, hard cap 256 (merge executed in V228Test, incl. the cap with a rotation surviving it). Local-only: never served (pullStateLog unchanged), never exported. CLASSIFICATION runs end-to-end on that evidence path in V228Test: quiet fleet silent, a stranger's verified update -> one NOTICE, a known peer's agree key under a new sign key with no rotation record -> the one WARNING, and the same change WITH the peer's signed rotation record -> silence (explained). SURFACING on the Sync page's existing "Your devices" section: warnings first, then notices, in the Vault's plain-words lines (device named by its pairing name, else its fingerprint — never a bare id); rendering marks notices seen (syncFleetNoticeSeen) — they stay listed as fleet history and never re-announce; the warning stands while the unexplained state persists; the existing step-up-gated Revoke button already sits beside each paired device. INTEGRITY: a platform probe (su paths, root-manager packages, Build.TAGS, verified-boot/bootloader system properties) reports signal NAMES only into the core's deviceIntegrityVerdict; the canonical DEVICE_INTEGRITY_DETAIL_* wording renders verbatim as a quiet line for this device; the epoch surfacing rule is the Vault's integrityNoticeDue copied exactly (surface once on first detection and once per state change, dismissible, NEVER blocks/degrades/locks). Wipe: both level-3 paths (own wipe + received epoch) clear the evidence/seen/endpoints/status/posted/integrity keys via clearFleetSecurityState. All six new book_sync keys are classified in BACKUP_DEVICE_KEYS (never exported).
- S-CORE-CONSUME — SECURITYCORE §A CONSUMPTION + CALLER-CHECK F1/F3 (audit launcher-caller-check-audit-2026-12-28.md; standard caller-check-standard-2026-12-28.md). The security-core module joins the app source set (with rendezvous, which BookCrypto delegates to). SyncServerCore.verifiedCaller is reimplemented as a thin platform adapter (verifySyncCaller) over the core's verifyFamilyCaller(LAUNCHER_PACKAGE, CallerClaim(...)): the adapter gathers platform facts only (claimed package, Binder UID, the UID's packages, the claimed package's owner UID as the visibility-fallback input, the installed certs); the decision is the core's. Input parity with the hand-rolled logic was verified case-by-case and the core decision is executed across its whole truth table in V228Test (OWN_PACKAGE first — even with the family cert; UNKNOWN_PACKAGE; NAME_ONLY; UID_BINDING_MISSING; NO_CERT_PRESENTED; CERT_MISMATCH; FAMILY_CERT_MATCH via the package list AND via the owner-UID fallback). Untrusted callers still get SYNC_REASON_CERT_MISMATCH on the wire (frozen interop vocabulary); the core's specific reason stays internal. Ping and pullRefusal route through the same decision (ping's self-presence policy kept explicit app-side; ONE deliberate, core-mandated tightening, named: a self-pull is now refused under OWN_PACKAGE — the old pullRefusal would have served this app's own package; no in-family consumer calls it, outbound pulls target siblings only). CUSTODY SURFACE: consumed by reference — keyCustodyPolicy()/canonicalAliases() name the contract the Launcher's keystore code already follows (book-sync-sign-v1 / book-sync-agree-v1 are this app's declared LEGACY_BOOK aliases in the bricks; the canonical v2 aliases are the bricks' reservation, and no custody behaviour changes in this build — a consolidation contract, named as such, not force-fit). F3: hello() reordered verify -> housekeeping (ensureLinkVersionReset) -> paused gate -> proceed; prove() verify -> paused gate -> pending. An unverified caller now gets CERT_MISMATCH regardless of pause state (the one-bit PAUSED-vs-MISMATCH leak is closed); a verified caller while paused still gets PAUSED. Ordering pinned on source in V228Test (binder order has no JVM seam — labelled pins). F1: SyncAppReceiver.onReceive gains the core door as step 1, after the safe-mode gate (receiverDoorDecision over a ReceiverDoorInput built from shape facts + the header's CLAIM: payload present/bytes, header parses via the core's parseSyncHeader, claimed sender fingerprint in autoAppPeers, adapter-side in-memory per-sender attempt counting over DOOR_RATE_WINDOW_MS). DROP_SILENTLY returns with no thread, no parse beyond the header, no state or status touch — only the deduped internal reject log records the door reason, which the core contract expressly permits; DEFER_VERIFY continues into the existing flow unchanged (consumeSyncFromApp re-verifies everything; the door is admission, not trust). WAKE is not a shape this receiver serves — wake-only broadcasts return silently before the door, exactly as before; named, not wired. The door decision itself is executed on fabricated inputs in V228Test (every drop reason + DEFER_VERIFY + the WAKE pair).
- PLUMBING — versionCode 234 / 0.228.0, CURRENT_VERSION_CODE 234; two srcDirs added on the established pattern (rendezvous, security-core); NO new permissions (INTERNET already present); the search panel's press gate and instruments are untouched — no panel code changed. Disclosed re-oracle: V223Test.versionIs227 RENAMED versionIs228 (the current-build pin, per the standing precedent). Core pin stays BookCore 0.11.0 — consumed, not moved.

## 0.227.0 (233)
- S-SEARCH — INTENT SEARCH SLICE 1, AS FOUND AND AS COMPLETED (HQ commission 28 Dec 17:35, Barney: "I rather test a user facing feature earlier then the background features we can't see or test yet"; slice boundary confirmed in writing by Dept: Intent Search). The commission scoped slice 1 as a fresh integration; in this tree the integration ALREADY LANDED in v216 (Intent Search Step 2) — the module sits in the app source set, HttpEngineTransport runs on the core's desktop PROBE_USER_AGENT, IntentSearchSection streams merged results inside the search panel's provider mode (the one SearchOverlay composable serves the home sheet and SearchActivity alike), the fallback reads the Launcher's existing provider choice (explicit, else the Addendum S adopted sibling value — no choice anywhere means NO fallback URL and no fallback row, never a dead tap), and Settings › Intent Engine renders the module's own DEFAULT_PANEL_LINE + PENDING_SEAT_LINE. This build's work: (a) the module's own suite re-run at adoption, BEFORE any wiring was touched — 56 passed / 0 failed (the module's run-tests.sh, from the tree this build compiles); (b) V227Test's executing pins re-proving the slice-1 contract against the shipped wiring (default panel = the capture-verified DuckDuckGo + Bing duo; the third seat a first-class PENDING state — Mojeek NO_CAPTURE, Qwant SUCCESS_UNVERIFIED, neither in the panel; fallback null without a chosen provider; cooldowns per-instance over an injected clock — a fresh tracker knows no block, i.e. cooldowns reset on process death, honesty condition 2 executed, and no cooldown key exists in the backup/safety-net lists). DIVERGENCES, disclosed not harmonised: (1) SCORER — the slice spec runs NoIntentScorer with withholding inert; v216 shipped the Launcher's ProfileIntentScorer LIVE (consensus re-ranked by the user's own Intent Engine profile; Don't suggest / Not now withholding active), pinned by V216Test. It is NOT switched off: removing a working user-facing behaviour to meet a thinner spec would break Guard 6's spirit and Barney's no-silent-regression rule. Nothing in this build claims slice-1 inertness — the re-rank is live and has been since v216. (2) SETTINGS — the spec's thin item is read-only; the shipped surface renders the same module copy AND carries the enable + opt-in switches with persistence (v216). No option removed. (3) PRIVATE MODE — the Launcher has no private mode (PredictiveAdapter, of record); the landed form is stronger than wiring a flag: the fan-out runs ONLY in the panel's provider mode, device mode never calls the engine (zero fetches), and the module's privateMode hard gate is executed by V216Test. Slice 2's remaining content is thereby reduced to the on-device re-probe that fills the third seat. The panel's press gate and instruments are untouched by this section — no panel code changed at all.
- S-CONTRAST — LIGHT LAYER SEPARATION, per Design's study as written (launcher-light-contrast-study-2026-12-28.md; assertions C1–C8 lifted verbatim into V227Test). M-HAIRLINE: the border token in light and glasslight rises to the delta addendum §4 floor — onSheet 1C1C1E @ .20 (was Black @ .14 / .12) — and the frostedGlass fine border's glasslight stroke aligns (.10 → .20); every theme.border consumer (dock, search pill, cards, chips) takes the token move together; MY light already ships outline @ .45, unchanged. M-PLATE: in light-register schemes the RGB of tileCellBg and iconBg is blended 10% toward the scheme's onSheet/onSurface inside duoTheme() (alphas unchanged, applied before element darkness so the darkness slider keeps its full proportional effect — Guard 6): light's plates land at E8E8E8, a white icon now sits at MCD ≥ 20 from its plate (was 0); MY light derives per-palette from its own onSurface, so the floor holds by construction. M-SHADOW: CategoryTile, HiddenCategoryTile and FolderIcon take tokens elevation level 2 in the light register only (a 6dp shadow with ambient/spot colours = the level-2 colour 0D0F1A @ .06/.10 — tokens.json elevation.levels.2: blur 12 / offsetY 4 — carried as Modifier.shadow: this build's material3 Surface has no shadow-colour parameters, a fact the first compile proved, so the Surfaces' own elevation stays 0 and each surface carries exactly one, coloured, shadow); the main dock takes the same tier (6dp + colour; hover 12dp and frameless 0 as shipped), and the Library pill takes the level-2 colour with its elevation (its 10dp already exceeds the tier — the value is kept, now carried by the modifier). Dark register: tiles keep 0, dock keeps 4dp default-colour, and C5 pins duo/darker/blue/amoled/glassdark/bookdark tileBg/tileCellBg/iconBg/border byte-for-byte. M-FIELD: the overlay Library's backdrop stops take a dedicated overlay-host-local field colour (overlayLibraryFieldColor) — light F7F7F8 → EEF1F6 (the scheme's own gradientTop), glasslight F4F6F9 → E2E8F0 (delta addendum §1.3 glasslight bg) — sheetSolid itself does NOT move (it is shared with settings sheets and dialogs); the sheet stays solid and opaque, tone only, geometry and alpha stops untouched; MY light takes no field step (the study could not guarantee one from its dynamic roles); in-app Library takes no field step at all (the v226 wash is the field there — separation is carried by card + plate, per the study §0.3). One computed-value note: the study's glasslight plate figure (E1E1E3) was computed from the pre-v225 tileCellBg base it read; against the shipped F4F6F9 base the same 10% rule lands DEE0E3 @ .80 — white ↔ plate MCD 29, the floor cleared with margin; the rule is the spec, and C2–C4 execute it. RENDER-PROOF GATE (HQ 18:26): see the HANDOVER — headless renders of the affected stacks per scheme were produced from the compiled theme code and are reported there; they are colour-stack renders, not device screenshots, and Barney's device pass remains the verdict.
- CORE — BookCore 0.9.0 → 0.11.0 re-vendor (FOLDED IN under Barney's standing core rule: the tree advanced TWICE while this build was in flight). First step, 0.10.0 — the Fleet-Security brick: one new additive module (FleetSecurityCore in profile-sync — classifyFleetSecurity: silence for routine rotation, one calm NOTICE for a new device, the one WARNING class for an unexplained key change; plus the device-integrity verdict shape with its canonical wording carried in the core). Pure classification: no ingest/fold/verify change, no persisted-format change, no new artefact form. Frozen discipline (the fold's STOP condition — not triggered): the brick's handover records all 17 pre-existing vector files byte-identical to its post-0.9.0 baseline and its full regression ALL PASSED; from this side the app suite executes the compiled core, and V227Test executes both new surfaces at their contracts (healthy-fleet silence; new-device NOTICE; unexplained-change WARNING; the integrity truth table + the canonical compromised wording verbatim). The Launcher does not surface the events yet — that is S-NOTICE, the Sync build's commissioned section; this fold is the re-vendor + contract proof, the v226 S2-core shape. Disclosed re-oracles: core pins 0.9.0 → 0.11.0 (V196Test; V215Test/V224Test/V225Test/V226Test coreVersionIs090 RENAMED coreVersionIs0110 — value only, no behaviour assertion altered; V227Test pins the shipped version too). Second step, 0.11.0 (landed 28 Dec 19:52, mid-seal): §A SecurityCore lands in its own security-core module — NOT in this app's source set, so NOT consumed here; its consumption plus the caller-check F1/F3 fixes stay Sync-build work under HQ consolidation. §B FeedbackCore lands in profile-sync (compiled by this app): a dedicated "explicit-feedback" record class with its own fold and a precedence gate — additive wiring only (parse fallback, ingest exemption, stateRecords exclusion, selectUpdates carriage, planPull serving); no shipped app emits such records, so the class is inert in this build. Frozen discipline for the second step, verified from this side: all 18 pre-existing vector output files are md5-identical to the 0.11.0 baseline (scratch-0110-baseline-md5.txt) — the fold's STOP condition was checked and not triggered for either step.
- S-BACKFIX — SETTINGS BACK-NAV BREACH, FOLDED IN (audit launcher-settings-back-nav-audit-2026-12-28.md; HQ rulings 28 Dec 20:08). The audit found the Settings ladder conformant except one locus: WipeSettings' stage state (pick → auth → confirm → done) was invisible to the back ladder — at "auth" and at level-3 "confirm", Android Back abandoned the whole leaf, discarding level/choices/PIN, instead of stepping stage → "pick" as the flow's own Cancel buttons do. Fix: a BackHandler inside WipeSettings, enabled exactly at those stages, stepping to "pick" with the Cancel buttons' field clearing (pin/wipeText emptied, error cleared; level and ticked choices kept). The transitions were extracted pure into SettingsTree.kt (wipeBackStepsToPick / wipeStageAfterBack) so the exact path executes on the JVM — V227Test drives auth → back → pick and confirm → back → pick, and pins pick/done as not intercepted. SAME-CLASS, SAME SECTION (HQ ruling): HiddenAppsScreen's settingPin sub-state gets the same pattern — Back closes the PIN setup first (hiddenAppsBackTarget: "closePinSetup" before "exitScreen"), clearing as its own Cancel does. TWO-PANE PINNED AS DESIGNED (HQ ruling): the ladder's section-level step now delegates to the extracted sectionBackSteps, whose doc and V227Test's truth table name the two-pane (section, no-leaf) fall-through to exit as DELIBERATE — the home list is co-visible, there is no hidden level to step to; no behaviour change there. The audit's other observations (settings-search query on the home pane) were not in the rulings and are untouched.
- SUITE: see HANDOVER for the sealed count against the named 12-failure baseline. No new permissions, no new pref keys, no persisted-format changes. Sideload-only: NOT pushed to Play — Barney's verdict gates it. Direct install-over v226.

## 0.226.0 (232)
- S1 — THE LIBRARY WEARS THE WALLPAPER (Barney's ruling: Home's treatment for the Library; trace launcher-v225-library-background-trace-2026-12-28.md). AppLibraryPageInner's root no longer paints v118's private sheet layer (theme.sheetSolid at alpha 0.94 in light schemes): LauncherRoot's full-window Home background — the wallpaper with its whitened wash, already spanning the status/nav bands and the dock rail — is the Library's background now, edge to edge. Nothing moved, resized or re-placed (layout freeze held). The coupled colour-only half of v118 moves with it: libraryLabelColor / libraryDimColor are homeText / homeDim (the Home family) instead of the old sheet-luminance branch; both v118 helpers are deleted. Dark schemes provably unchanged — V226Test re-derives the old rule inline and shows it already fell through to homeText/homeDim for every dark scheme and for dark Material You; glass levels and Material You are executed across the scheme set, tint-slider legs included. The overlay host (LibraryOverlayActivity) keeps its own opaque backdrop — a separate host decision, untouched by design. Disclosed re-oracle: V118Test.lightLibraryContrastAuto loses its five assertions on the two deleted helpers (its handle-palette assertion stands; the removal is recorded in the test). The original v118 case — labels readable over a dark wallpaper in a light scheme — is named as a device check in Barney's acceptance.
- S2-capsule — THE TASKBAR-PANCAKE TRAVEL FIX (folded in under the consolidation rule; HQ commission 28 Dec 15:12; trace launcher-v225-taskbar-pancake-travel-trace-2026-12-28.md + Barney's 15:11 capture: canonical 94×189 @ 2354,108 gravity 53 → rebuild births gravity 51 at 2262, 92px inward → latch rewrites to the travelled spot). On the convicted path only, inside the capsule service's raise response: when the standing window was presenting a small kind, raiseAboveTaskbar now hands presentation back to it in the same beat (pure decision capsuleRaiseRestoresStanding; restoreStandingPresenterAfterRebuild syncs the standing window in the canonical gravity form while still hidden and lets applyTarget name it the presenter — the rebuilt sheet window never presents a small kind at the travelled placement, and the rebuild keeps only its z-order purpose; the deferred-raise path runs the same function), and capsuleDockEdgeLatchAccepted gains the presenter fact (sheetPresents): the dock-edge latch can only be written while the sheet window IS the presenter, so a travelled rebuild placement can never re-latch. Scope held: the taskbar window, the home capsule, the morph and §74 untouched; solid black, no transparency; the rebuild's other two callers (restart/stale) deliberately keep the v213 shape — named in the HANDOVER. Executed in V226Test at the capture's own numbers (explicit X 2262 from latch 2356; the self-confirming re-latch; canonical forms (53,0)/(51,0); the latch gate rejecting exactly the filmed travelled reading on the presenter fact alone). Mechanical: V207Test's latch helper gains a sheet=true parameter (no outcome changed). Disclosed re-oracle: V204Test's syncWindowParams( call-site count 9 → 10, recorded in the test as a v226 supersession in the v213/v214 form — the restore syncs through the same single choke point, and the protected invariant (exactly one wm.updateViewLayout in the file) is untouched and still asserted.
- S2-core — CORE RE-VENDOR: BookCore 0.8.0 → 0.9.0 (FOLDED IN — Barney via HQ, 28 Dec 17:45: "If anything shipping currently with a core which is older than what has just come out in the meantime fold it in if it is safe to do so"). The tree stood at 0.8.0 when this build started and advanced to 0.9.0 in flight (the Bridge-Expiry brick): bridgeExpiry (per-peer EXPIRABLE / WAITING-ACK / STRANDED eligibility; the two-cycle arm an explicit caller input) in KeyRotationCore and destroyLegacyWrapPermittedAtExpiry in WrapMigrationCore, beside the untouched destroyLegacyWrapPermitted (≡ false). Pure decision functions: no new log record type, no ingest/fold/verify change, no persisted-format change. Frozen discipline (the fold's STOP condition — not triggered): every vector output file is md5-identical to the brick's own baseline AND to the earlier convergence (10:33) and token-parity (11:26) baselines; nothing re-frozen. Named honestly: the bridge-expiry baseline's one mismatch is mains/KeyRotationVectorMain.kt — a vector-generator main, not an output and not compiled by this app; Engine's baseline-check.log for the brick is empty, and no full local run-vectors.sh re-run was attempted under fleet contention — the section rests on the md5 byte-identity plus the app suite executing the compiled core (the v225 method, stated in the same terms). The Launcher does not consume the new surfaces yet; V226Test executes both at their contracts (null rotation; WAITING_ACK blocking at cycle 0; STRANDED + permitted at BRIDGE_EXPIRY_MIN_CYCLES; removed peer EXPIRABLE; the successor verdicts in gate order SELF_TEST_OUTSTANDING → BRIDGE_INCOMPLETE → PERMITTED). Disclosed re-oracles: core pins 0.8.0 → 0.9.0 (V196Test.coreVersionRecorded; V215Test.coreVersionIs080 RENAMED coreVersionIs090; V224Test.coreVersionIs080 RENAMED coreVersionIs090; V225Test.coreVersionIs080 RENAMED coreVersionIs090 — behaviour assertions untouched everywhere).
- SUITE: 1001 run / 12 failures = the named baseline verbatim, zero new (989 at v225 + V226Test's 12: 6 S1, 4 S2-capsule, 2 S2-core). No new permissions, no new pref keys, no persisted-format changes. Sideload-only: NOT pushed to Play — Barney's verdict gates it. Direct install-over v225.

## 0.225.0 (231)
- S1 — CORE RE-VENDOR: BookCore 0.6.1 → 0.8.0, landing the commissioned 0.7.2 content on the way. The shared tree advanced past the commissioned target while this build was in flight (0.7.0 Brick C rotation surface + RendezvousCore, 0.7.1 the rotation-scan guard, 0.7.2 the lineage-resolved fold, 0.8.0 the additive token-parity brick — DesignTokens data/API only, per BookCore.kt's own version record); the Launcher compiles the shared core from source, so the build lands the tree's current version, disclosed here and in the HANDOVER rather than silently. Frozen-vector discipline verified from this side: all 15 pre-existing vector files byte-identical against the pre-convergence-amendment md5 baseline (the vectors directory grew additively: lineage-vectors.txt, designtokens-vectors.txt and the rendezvous set are new files); Engine's own final check log for the convergence amendment ends ALL VECTOR CHECKS PASSED. A full local run-vectors.sh re-run from this side was attempted twice and abandoned under fleet-wide VM contention (named honestly in the HANDOVER). What 0.7.2 changes for THIS app: the Launcher's replica folds Vault logs, and the fold now resolves writer contests by verified rotation lineage (LineageCore.WriterLineage over the log's rotation chain — pre- and post-rotation identities are ONE writer; the post-rotation copy wins a tie on the same updatedAt; a post-rotation tombstone wins the tie) instead of the legacy deviceId string order, which on one side of the coin flip crowned the older copy forever and made a peer re-send the same set on every sync. Without a rotation link in the log the legacy string rule applies byte-identically (the two-arg compareRecordWriter is untouched), and compaction preserves the lineage (compacted() re-derives it from the retained rotation). The 0.7.1 guard: rotation lookups check the record category BEFORE any crypto work, so whole-log scans no longer re-verify every signature just to find rotations. Executed in V225Test against the compiled core: branch-A fixture (legacy deviceId string-greater than the canonical one, generated by looping identity generation until the ordering holds) — without the link the string rule still crowns the legacy copy; with the link the canonical (post-rotation) copy wins through SyncLog.stateRecords(); a post-rotation tombstone wins the tie; the lineage survives compacted(1); latestRotation over a whole mixed log returns the rotation (the guard's path). No app sync code changes; no persisted-format change; no wire change. Disclosed re-oracles: the core-version pins move 0.6.1 → 0.8.0 (V196Test.coreVersionRecorded assertion; V215Test.coreVersionIs061 RENAMED coreVersionIs080; V224Test.coreVersionIs061 RENAMED coreVersionIs080 — the 0.6.1 behaviour pins in V224Test unchanged) and V223Test.versionIs224 RENAMED versionIs225 (that test pins the CURRENT build, per the v223/v224 precedent; asserts 231 / 0.225.0).
- S2 — THE DESIGN REFRESHER, LAUNCHER SECTIONS (finish only; sources: menu-design-refresher-scoping-2026-12-28.md §5 + §2 as corrected by refresher-scheme-addendum-2026-12-28.md C1–C8, plus the full-ui-finish-audit Launcher items). Landed across the FULL scheme set (dark, light, glass/glasslight/glassdark, Material You expressive), never dark/light only. L1 soft depth: M3 shadowElevation on settings cards, category cards, the gear placeholder card, the Intent Engine children card and the wizard cards (tier raised to 3.dp by S2-delta §4, below). L2 radius convergence: settings/wizard cards 24dp → 20dp (the family card radius; DuoTokens.cardRadius has no usages and was left; home/dock/capsule radii untouched — reference surfaces, out of scope). L3 per C1: the frostedGlass wash added to SettingsCard and the two wizard cards (PermissionCard, capsule-intro card) at the converged 20f radius — under glass schemes the wash is the depth story; under Material You there is deliberately no L3 (C1: no glass in MY) and L1's border+shadow carries it. L4 per C4: the SETTINGS category wells (SettingsCard 30dp circle, CategoryPane 40dp circle) leave their saturated per-category solids + white glyphs for the theme's own tile role — theme.iconBg fill, 1dp theme.border ring, theme.onSheet glyph — in every scheme (MY: the palette's container role; glass: the translucent role + glass border). The addendum's boundary held: user-created LIBRARY categories keep their user-chosen colours — L4 was NOT extended to them. L5 in its GUARD form: SettingSwitch takes themed colours ONLY (SwitchDefaults: accent track/onAccent thumb when on; chipBg track, onSheet@.6 thumb, border when off) — the On/Off text and the merged Role.Switch semantics are byte-identical. L6: the family sliders (four in MainActivity, one in ThemeChooser) take SliderDefaults colours from the theme roles; ranges, steps, defaults and live previews untouched. L9 per the F6 scheme spec: the category-list divider is theme.border under glass and Material You, onSheet@.08 elsewhere; the 68dp inset is unchanged. L11 cosmetic remainder: the segmented control's track takes theme.chipBg and the selected fill animates via animateColorAsState with the family's expressive effects. LD-1: every stock or partially-themed AlertDialog now carries the one themed finish (containerColor = sheetSolid, onSheet content colours, 28dp shape) — MainActivity (battery, remove-page, gesture prompt, reset-dock), Backup (pending/import), IntentUi (reset Intent Engine, revoke device, Why-this), LibraryEdit (delete category), SafetyNet (three), UserCategories (delete category), Wipe (wipe-now); AppLock and DiscoverFeed dialogs were already fully themed and are untouched; dialog content, buttons and order unchanged everywhere; under glass the container is sheetSolid (.94/.96) per the addendum's LD-1 rule. LT-1: tutorial contents rows and the "Works better together" row 16dp → 20dp, TutorialMock frame 30dp/2dp → 28dp/1dp (the mock illustrations' internal 16dp clips are drawings, not surfaces — left). LL-1: Library tiles 14dp → 16dp clips (two sites). LS-1: the search sheet scrim is now the scheme's ambient gradient (gradientTop → gradientBottom) at the SAME .45 alpha curve — the morph timing and alpha law are untouched (GUARD). STOPPED under the layout-freeze guard ("all objects stay the same place" — spacing, size and type size are layout), each applied-then-reverted or never built, named here and in the HANDOVER: L7's applied form (settings title 24sp → 20sp + letterSpacing) REVERTED to the shipped 24sp verbatim, and the broader token type-scale migration deferred as a named tranche; L8's 24dp group rhythm (SettingsCard vertical padding 6dp → 12dp) REVERTED to the shipped 6dp; L10's in-content 320ms settle (a fade+slide transition moves content) NOT BUILT — the Settings window transition stays 0 (source-verified: SettingsActivity overrideActivityTransition(…, 0, 0)); L11's track padding component (3dp → 4dp + the segDp formula) REVERTED; LW-2's wizard type sizes REVERTED verbatim (StepHeader 27sp SemiBold, body 15sp — LW-1's radius/shadow/wash shipped). C5 partial, named: shadows land as M3 platform surface shadows at the token tier; the light-register navy-tinted shadow colour values are not separately implemented (platform shadow is the approximation), and the glass ordering (border + wash first, shadow second) holds by construction. GUARD 6 verified on everything shipped: no customisation option removed, merged, demoted, hidden or defaulted-off; switch/slider ranges, steps, defaults and previews untouched; the scheme set and palette set whole. Section screenshots including a glass variant and a Material You seed could not be produced in this environment (no emulator/device here) — Barney's device pass is the evidence, stated plainly.
- S2-delta — THE RE-TARGETED SCHEME DELTAS, FOLDED IN (refresher-delta-addendum-2026-12-28.md; Barney's ruling "make scheme differences clearly visible"). §1.3 value re-targets in duoThemeBase, values only: bookdark bg 0D0F1A → 14112E / surface 171A2B → 201B42; blue bg 070D18 → 04102A / surface 0E1626 → 0A1C38; glassdark's surface role adopts the family's one glassdark surface RGB 26282E (was the Browser variant tone 23252B; alpha .94 pinned); book-light bg F6F7FB → E8EBFF / surface FFFFFF → EFF1FF; glasslight bg → E2E8F0 / surface F7F7F9 → F4F6F9. Role mapping for this app (named): the surface role is DuoTheme.sheetSolid; the bg role is gradientBottom (the field's bottom stop — the Launcher's bg is a gradient field, and §1.4's recorded deviation excludes fields from the flat bg floor; book/blue also move islandBg and the scrim stops to the new bg and tileCellBg to the new surface; variant roles such as dockBg/chipBg 1F2338 do NOT move — they are not pair-floor surfaces). Duo unchanged (the reference); AMOLED unchanged (its identity is pure black). All glass alphas pinned unchanged (§2 — the .78 sheet is the family's named exception, already shipped here). §3.4: no Material You derivation change for the Launcher (materialYouTones + the platform dynamic path already satisfy §3.2; System resolves on device). C8: the brand gradient (#5B63E6 → #159C88) is untouched — no gradient was recoloured; LS-1 uses the scheme's ambient stops, not the brand gradient. §4 finish-delta floor: settings/menu cards now sit at shadowElevation 3.dp (token elevation level 2 — the floor's Launcher carrier); the dialog tier's floor is carried by the M3 dialog platform elevation + sheetSolid fill against the dimmed backdrop, named as the fallback rather than claimed as the token value. §5 assertions executed in V225Test in the §1.4-sanctioned Launcher form: pair floors on sheetSolid/gradientBottom (book vs duo 20/26 computed, blue vs duo 17/22, every adjacent dark pair ≥ 16/≥ 12, exact pins for all five re-targeted rows), glass alpha bytes pinned (199/240/184 glassdark, 209/245 glasslight), onSheet contrast ≥ 4.5:1 against surface and field for every re-targeted scheme, and the Material You seed floors executed over the app's own palette table (9 seed palettes + the seedless "system": every seed pair's primary MCD ≥ 20 and max(surface, primaryContainer) MCD ≥ 11, both registers). The muted-leg of assertion 13 is NOT asserted from the JVM: the Launcher carries muted text as alpha roles whose effective contrast is backdrop-dependent — device-side, named here. One consequential re-oracle, disclosed: V215Test.bookSchemeResolves pinned bookdark sheetSolid 0xFF171A2B and book-light sheetSolid White — both are exactly the values §1.3 re-targets; the pin now records 0xFF201B42 / 0xFFEFF1FF with the change in its comment, and the new values are pinned executably by V225Test.
- S3 — IZZY'S LIBRARY-GRID TAP CASE: RE-AUDITED, NO PATCH (trace-first, per the commission). Against v224 code: SearchAppGrid cells are essentially unchanged since v218/v219 (plain combinedClickable, dismiss-then-launch) except v220 S3's press witnesses (the non-consuming Initial-pass down-observer and the Final-pass claim witness via GridPressTrace), which Izzy's current Play build (v222) carries. Host separation, from code: in the MainActivity host the search sheet composes only when screen == Screen.Home, and v222 Block D's exclusion gate is the identical condition — so the convicted capsule-diversion mechanism is excluded on the grid too whenever the home sheet is open; in the SearchActivity host no capsule surface exists anywhere in the composition, so the mechanism never existed there (LibraryOverlayActivity's search entry delegates to SearchActivity). The drifting-hold case stays convicted-as-designed (scroll-ancestor claim at offset 0); the clean dead-centre tap stays ambiguous at the film's resolution, and IF Izzy's filmed session was the MainActivity host it is explained by the same mechanism v222 fixed (the positional rhyme: first/topmost cell, the same y-band as the home-sheet deaths). No new mechanism convicts on current code, so NO patch ships for S3 — per the commission's rule. The evidence path is named for any recurrence on v222+: a diagnostics share separates it — search-grid-down present/absent divides arrival from non-arrival, search-grid-cancel names a scroll claim.
- SUITE: 989 run / 12 failures = the named baseline verbatim, zero new (973 at v224 + V225Test's 16). V225Test: 6 S1 executing tests, 5 S2 source-scan pins (labelled pins — composition glue has no JVM seam), 5 S2-delta executing tests. No new permissions, no new pref keys, no persisted-format changes. Sideload-only: NOT pushed to Play — Barney's verdict gates it. Direct install-over v224.

## 0.224.0 (230)
- CORE RE-VENDOR FIX — BookCore 0.6.0 → 0.6.1 (the Brick C amendment, Engine's BRICK-C-AMENDMENT-HANDOVER.md, 28 Dec 2026). ONE named section, one change, in the shared core's LOG path only: serialiseRecordForLog now writes the SHIPPED Vault form — it no longer routes through filterSyncRecords, and a record with an empty field set gets no trailing separator. The defect it closes, at this app's own seam: the broadcast receiver's consumeSyncFromApp keeps only opened.updates.filter { it.verify() } (SyncLauncher.kt:2585), and under 0.6.0 the core's canonical() re-hashed Vault-authored updates over a DIFFERENT record than the Vault signed (fields filtered out / re-cased, a trailing separator on fieldless records), so verify() failed and the records silently never entered the merge set — concretely the Vault's Intent Profile tombstone was lost, and the Launcher could not store-and-forward it. Under 0.6.1 the core's canonical equals the shipped canonical byte-for-byte, so Vault tombstones (and any Vault update carrying non-allowlist fields) verify, merge and forward. NO other behaviour change: filtering stays exactly where it was — mergeSyncRecords, the records-package receive path, encryptSyncPackage's explicit pre-filter, SyncLog.ingest's admission check — and serialiseSyncRecords (the records-package serialiser) is deliberately untouched; V224Test pins BOTH sides (shipped-signed tombstone + profile tombstone + non-allowlist update survive the receiver's exact filter expression and a store-and-forward payload round trip; the records-package form still filters). The updates in the tests are signed over the shipped canonical via a verbatim transliteration of the Vault's shipped serialiser (the same oracle as Engine's logform vectors), not via the core's own writer. Verification per the amendment handover: the shared-core vector suites (frozen sync 184 unchanged, logform 35 new, all others) and the full app suite against the named 12-failure baseline. Disclosed re-oracles: the two core-version pins move 0.6.0 → 0.6.1 (V196Test.coreVersionRecorded assertion; V215Test.coreVersionIs060 RENAMED coreVersionIs061) — recorded-value reconciliations of exactly the kind v215/v219/v222/v223 disclosed — and V223Test.versionIs223 RENAMED versionIs224 (that test pins the CURRENT build's version code and changelog head, not v223's features, so the pin moves with the build to 230 / 0.224.0). No other pin touched. No app code changes; no new permissions; no persisted format changes — install-over carries everything. NOT pushed to Play (Barney's verdict gates it). Barney's acceptance: a fleet sync sanity check (a Vault-side tombstone in a Launcher-applied category now merges/forwards instead of vanishing) plus no regressions in the v223 surfaces (shelf-in-column scroll, cross-promo shelf, top-row first taps).

## 0.223.0 (229)
- S1 — THE LIKELY SHELF SCROLLS WITH THE PANEL AGAIN (Barney's ruling, 27 Dec 23:32). The zero-query "Likely right now" shelf is the search sheet's scroll column's first content once more; the whole panel scrolls as one surface. This reverses v219 T1-D's D1 only (the defensive lift out of the column during the dead-tap hunt): the convicted mechanism was the in-activity capsule surface's hit-test diversion (v222 Block D, device-proven by Barney's v222 pass), never the column. KEPT from T1-D: D2's press-arrival lines (the v220 S1d synchronous sheet/row-down + press-cancel witnesses ride along in the moved call, byte-identical) and D3's zero-query episode in the acceptance tests. Placement-only change: maxRows (wholePredictionRowsThatFit) and the typed section (whole-rows-or-none, fade geometry, press gate) are untouched, as are all sheet-era instruments (activity-down, capsule-surface bounds; the bounds line's sheet-era definition unchanged). PULL GATES, re-examined as commissioned: no gate change was needed and none was made — the search sheet has no pull detector (homePullGestures hangs on the home pages Box in MainActivity, and the sheet is a LauncherRoot sibling composed ABOVE it, so sheet touches never traverse it); a vertical drag on the shelf is claimed by the column's own scroll, exactly like a drag on the typed section, and a scroll-claimed row press ends in the same press-cancel witness as typed-section drags. The v219 S-GATES home gates (dock-zone gate against the published dock bounds, native-scrollable-widget gating, the HOME For-now shelf's pull exemption) are untouched — they govern the home surface, not this sheet, and the search Likely shelf was never the surface that exemption described. Tests: V223Test executes the S-GATES gate truth tables unchanged and pins the shelf's in-column placement (labelled pin — composition glue has no JVM seam). Device acceptance: shelf scrolls away with the content, panel scrolls as one; top-row first taps still land; shelf drags scroll, never pull.
- S2 — THE CROSS-PROMO PASS (shelf + setup step + tutorial), consuming the shared ReleaseState config (core brick, RELEASE-STATE-HANDOVER). New file CrossPromo.kt: NO local release table and NO local state/action mapping — every row's state, action and Play URL are derived by the core's ReleaseStates.resolve from the one shared table, so a state/action mismatch is impossible by construction. Surfaces per the spec (cross-promo-setup-tutorial-spec-2026-12-27.md §7): (1) Settings › About & access › "More Boo(k) apps" (new leaf after Support) — shelf intro, deck rows (real icon when the sibling is installed, name tile otherwise), the "Promised & planned" forward group (Extension "Planned", walhsys "In the works", plain disabled text, never buttons), the collective-brain explainer behind its footer link, and the honest footer; (2) the setup wizard gains the §2a cross-promo step at index 3 of 5, after the capsule intro — shown ONCE (Prefs.crossPromoStepShownV223, marked when the step displays; the skip decision is captured at each wizard session's start, so within the run that first shows it, Back/forward move through it normally, and every later run skips it in both directions, a persisted step parked on it landing on the summary), skippable in one tap via the nav row's "Not now", never re-shown uninvited; the flag is classified as a device key in Backup.kt (never exported; V136ExportTest's classified counts move 66→67 DEVICE / 215→216 KNOWN, disclosed); (3) the tutorial gains a "Works better together" contents entry opening the §2b section (intro, full deck incl. forward group, explainer in full, footer) — outside the step flow, so the step counter/progress/saved step are untouched. Actions follow the spec's state-derived law exactly: installed → Open (real launch intent); on Play + not installed → "Get it on Google Play" linking the sibling's Play listing; in testing / coming later → "Coming soon", disabled, no store link. Deck copy is spec §5 verbatim (English; the spec's §8 scopes the Hungarian deck translation as a separate later pass — the short chrome strings around the deck DO carry Hungarian). Setup cards for Keyboard/Wallet/Messenger show the one-liner only (their advantage lines are barred from setup cards by §5.5, enforced by state in the row builder, not by an id list). Messenger is never part of the sync story (§4.7). Reading note: the spec's §7 names the shelf, the setup step and the tutorial element for the Launcher; the tutorial element is realised as a contents-opened section rather than numbered steps, keeping the tutorial's settled 14-step flow intact — flagged here per the commission.
- CORE-VERSION PINS RE-ORACLED (disclosed, recorded-value reconciliation — the v215/v219/v222 pattern): the shared core's BookCore.VERSION moved 0.4.0 → 0.6.0 after v222 sealed (0.5.0 = Q2 ReleaseState brick, 0.6.0 = Engine's Step 5.4 Brick C). The pristine v222 tree against today's core reproduces the baseline as 952 run / 14 failures = the named 12 PLUS V196Test.coreVersionRecorded and V215Test.coreVersionIs040. Both pins now record 0.6.0 (V215Test's renamed coreVersionIs060), with the move chain in their comments. No other pin was touched.
- WIZARD SHAPE PIN RE-ORACLED (disclosed): V195Test.wizardIsFourSteps pinned the v195 slim wizard's 4 steps; S2 deliberately makes it 5 (the cross-promo step at index 3). The test is renamed wizardIsFiveSteps and pins 5 + WIZARD_PROMO_STEP = 3, with the change recorded in its comment. No assertion was weakened — the pin follows the commissioned shape.
- Sideload-only: NOT pushed to Play — Barney's verdict gates it. Direct install-over v222. No new permissions.

## 0.222.0 (228)
- BLOCK D — THE TOP-ROW FIX (Barney's direct order via HQ, 27 Dec 20:00: "Fix it." — shipped on the LEAD CANDIDATE ahead of the arithmetic conviction; his device verdict is the conviction test). Sheet-era hit-test exclusion for the in-activity capsule surface: while searchMode != null && screen == Screen.Home, the surface does not participate in hit-testing. Mechanism: CapsuleSurface/CapsuleRoot gain suspendTouch: Boolean = false (the codebase's v209/v212 optional-param idiom); when true, the surface root Box's non-consuming Initial-pass touch-stream observer is NOT attached and CapsuleRoot's expanded-state tap-outside catcher is NOT composed — the two full-surface pointer attachments. SideIsland's own content clickables keep their bounds (they cover only the capsule's own content). Layout, drawing and the layout callbacks are untouched. THE INVARIANT: when the gate is false the composition is structurally identical to v221's; the ONLY call site that ever passes true is the home host's LauncherCapsule, gated on exactly (searchMode != null && screen == Screen.Home); the overlay host never passes it. The surface's home-host touch callbacks are no-ops by design, so the exclusion takes nothing the user can feel except the diverted downs it was swallowing. Gate pinned by source scans labelled as pins (V222Test.blockDGatePins — composition-level glue has no JVM seam; the executing test is Barney's device acceptance: fresh panel, FIRST tap on the top row, across several opens; his nine-tap sweep; a typed list's head first tap. If first taps land from tap #1, candidate 1 was the mechanism and the fix is device-proven; if the head still dies, candidate 1 falls and the residue path — the LauncherRoot root-Box non-consuming down-observer — is the named next step).
- BLOCK C — THE BOUNDS LINE (INSTRUMENTATION, not a fix — the fix's verification instrument). The home host's capsule layout callback (the onGloballyPositioned on CapsuleSurface's capsuleWrapperModifier in LauncherCapsule) now records the surface's BOTTOM (positionInRoot().y + size.height) alongside the existing top into CapsuleSurfaceFrame (in-memory holder, DockFrame idiom; shown=false when the capsule branch leaves composition, via LauncherCapsule's DisposableEffect). `capsule-surface shown=<…> top=<…> bottom=<…>` (pure builder capsuleSurfaceLine in DiagLog.kt) is emitted at sheet open (LaunchedEffect(searchMode, screen) beside the search-open haptics effect) and paired with each sheet-era activity-down from MainActivity.dispatchTouchEvent, gated on the holder's sheetOpen flag — deliberately NOT in the shared logActivityDown glue, so SearchActivity never emits it. Coordinates are window coordinates, directly comparable to activity-down. The exclusion does NOT silence the recording: the callback is layout-only and runs identically under suspendTouch; under exclusion the holder keeps reporting the surface's laid-out bounds exactly as before (the surface is still composed and laid out — only its pointer participation is gated). Acceptance is one paste's arithmetic (dead y vs recorded bottom) — device-only, stated in those words.
- BLOCK A — COMMISSION 2: THE SHARED PROFILE-SYNC CORE ADOPTION (plan launcher-v222-adoption-plan-2026-12-27.md, five steps). The Launcher's in-tree sync implementation (SyncCore.kt 1,209 lines, SyncLogCore.kt 487, SyncAutoCore.kt 547, the wire section of LearningCore.kt) is DELETED and replaced by the shared profile-sync core (com.walhsys.bookcore.sync, compiled from ../../ecosystem/shared-core/kotlin/profile-sync as a fourth source root); what remains app-side is the adapter: SyncAliases.kt (typealiases + syncRecordsContentHash) and the Android shells. Step 0: census + golden fixtures captured from v221 code (harness/fixtures/v222/) + dex/register headroom proven BEFORE any deletion (worst case both implementations present: single classes.dex, max 199 registers — identical profile to v220/v221). Step 1 WireCore: concept wire format adopted; callers re-pointed. Step 2 CategoryCore: enablement = CategoryCore.enabled over the app's three-toggle user-set derivation; canonical defaults flip HISTORY / INTENT (shared.intent.concepts) / BROWSER_SUGGESTIONS to ON with explicit user choices winning both directions (flip table executed against the Step-0 fixture); store-and-forward relay semantics preserved for the four sealed namespaces via isStoreForwardOnlyCategory. Step 3 Merge/Log/Envelope/Auto: core files proven byte-verbatim ports (package aside) for Log/Auto; merge path IS the core. Step 4 EpochCore per the disposition table — freshness and consent are ADOPTIONS (classifyEpochLanding's pairedAt input and epochAction replace the local two-input forms; the originator exemption stays the app's own branch ahead of the consent branch, exactly as production composes it). Named deltas, all fixture-pinned: the pairedAt separating case (pairedAt > epochAt ≥ lastContact → STALE, was FRESH); epoch parse strictness (no wipe- prefix requirement, no L1=={learned} rule; everything⇔level-3, unknown tokens and at≠updatedAt still refused); Intent Profile namespaces move SETTINGS→LEARNED in the WipeCat table; time-scope rule 2 (a non-tombstone row stamped 0 now SURVIVES); sealed-record filtering (shared.cards/shared.identities keep {v,ct,wraps} through the filter where v221's string fallback stripped them). The WipeEvent/PendingWipeEpoch fork, resolved BY FIXTURE: NOT byte-equal — the persisted storage codecs stay app-side, only decisions moved; UNDO_WARNING is verbatim-equal and adopted (UNDO_NO_COPY / UNDO_NO_VERIFIER stay app-side, flagged — no core counterparts with the same words). ESCAPE HATCH invoked for one function: LearningCore.rebasedSnapshot is KEPT — it decays weights via half-lives and keeps the learnedWipeEpochAt floor; the core's rebaseSnapshotForRestore only re-stamps (no decay, no floor; the floor is load-bearing against re-wipe by the same epoch). Step 5 PublishCore + provider pull: the char-cap planner is replaced by the core's parcel-byte planner (R4 — publishes chunk earlier: the old 400,000-char guard ≈ 800,000 parcel bytes vs the 450,000-byte budget); the broadcast gate stamp is written ONLY after the full broadcast completes, by the broadcast route alone (per-route stamp rule); an oversized single record travels alone and is REPORTED in the status line where the old planner refused the whole publish. SyncProvider gains sync-pull and wipe-epoch methods (closes G3/D5): pullStateLog serves the documented state view; refusal = code 0 + SYNC_REASON_CERT_MISMATCH unless the claimed caller is the calling package AND the cert pin verifies; paused → SYNC_REASON_PAUSED. Honesty note: the Launcher cannot re-serve the wire-form Intent Profile record (it decrypts and re-encrypts at rest under its own Keystore key) — the profile stays Vault-owned/Vault-served. Migration: no persisted format changes; install-over carries book_sync untouched. Proof is three-legged: the unmodified vector harness (sync-core 184/184, profilesync 210, wire differential 28/28 — ALL VECTOR CHECKS PASSED), the Step-0 fixtures executed against the post-cutover build (V222Test), and the in-tree copies deleted (deletion scan in V222Test).
- BLOCK B1 — CANDIDATE-CAP INCLUSION. PredictiveAdapter: exact-name apps BYPASS the 120-app candidate cap (the cap is not raised; per-keystroke latency shape unchanged). exactCapBypassCandidates compares folded full labels (PredictiveSearch.foldedTokens — the tier brick's one normal form) against the typed query and joins the candidate list for that keystroke only, constructed identically to catalogued candidates (shared appPredictiveCandidate). Executed: a 216-app catalogue with the exact app at usage rank 216 — outside the cap, scored and surfaced; a near-name at the same rank is not bypassed; an in-cap exact app is not duplicated.
- BLOCK B2 — PLAY STORE SEARCH ROW (activated at the gate, tier brick landed). In the typed branch's Apps section, directly under the Apps header and above the grid (its one actionable row beside "No apps match" when the grid is empty): label Search Play Store for "<name>" (query as typed), sub-line Google Play · not on this phone, bag glyph in the standard 38dp tile. Trigger is the core predicate ONLY — StoreTrigger.evaluate(query, FULL installed labels, surface describe verdict) via playStoreRowVisible; no host-local logic. The full list is threaded into SearchOverlay as allApps from both hosts (hidden apps included — they are installed). Link: market://search?q=<name>&c=apps with the Play web search as fallback (submitGoogle's try-chain idiom) — the SEARCH form only; the direct-listing variant stays dropped (Barney, 27 Dec 17:49). Tap = store navigation, no concept fold; saving the query follows the grid rows' RecentSearches pattern. ST17 SHIPS CORRECTED: the HQ-ruled grid reading (a single-char query whose char starts an installed label's first token suppresses) is the predicate in the shipped core — Engine landed the clause 27 Dec 20:48 and re-froze the vectors (storetrigger 19/19 incl. the ST18 scope guard: single-char with no initial match still fires); both hold in V222Test against the shipped artefact.
- BLOCK B3 — TIER HOST SURFACES (activated at the gate). (a) Predictive panel: no host re-sort — the adapter renders core order, tier 0 is inside predict() (pin + the adversarial battery executed: {play games, google, settings, games, work, mail} with pins/interest/uses set against the exact app, exact app at index 0 every time). (b) Suppression-before-tier executed: a dontSuggest/notNow exact app is absent from predict() output entirely — suppression lands inside the core before the tier can crown. (c) The grid's accent half: predictiveScore folds label+query through the core's foldAccentsCore (identity on ASCII — unaccented scores bit-identical); one change covers Apps grid, Library page and Library overlay (shared function); "cafe" typed / "Café" installed → exact class 0, executed. (d) Best Matches under the guarantee via Artefact 1b: the Launcher's describeSearchApps was already a thin adapter over the core's, so tier 0 arrived by consumption; executed through the adapter — the audit's mail case (Mail over Gmail at equal describe score) and adapter suppression of an exact app.
- SUITE: 952 run / 12 failures = the named v221 baseline verbatim, zero new (V222Test's 22 tests + the fixture-capture's inert test are the +23 over v221's 929). DISCLOSED RE-ORACLES: V216Test.epochFreshnessRules/epochConsentRules (rewritten onto the core functions at their original expected values, plus the originator-exemption composition); V218Test.packageTextLengthMatchesEnvelopeMath + chunkPlannerGroupsWholeUpdatesInCap (re-oracled to PublishCore — incl. the two deliberate changes: oversized singles travel alone and are reported instead of refusing the plan; an empty publish plans as one empty group) and pinPublishDecidesCapBeforeCommit (planChunks name + the stamp-after-broadcast pin); V156Test.epochRoundTripsAndValidates (L1 parse delta) + tombstonesPerNamespace (canonical namespace set); V159Test.profileWipesWithSettingsNotLearned RENAMED profileWipesWithLearnedNotSettings with flipped assertions (the canonical delta itself); V215Test.coreVersionIs030 RENAMED coreVersionIs040 and V196Test.coreVersionRecorded (BookCore.VERSION 0.3.0 → 0.4.0 with Engine's Brick B — the recorded-value reconciliation pattern of v215/v219). Fourteen older test files gained core-package imports for the adopted functions (no assertion changes in them). Two new tr() keys (the Play row's label stem + sub-line), HU translated, other languages fall back to English (the Support Boo(k) precedent); noUntranslatedTrKeysV60 remains a baseline failure by name, unchanged in kind. No new permissions, no new pref keys (lastPublishHash semantics narrowed to the broadcast route only — same key). NOT pushed to Play — Barney's hold covers the line until the top-row fix ships and is verdicted (v218 remains the live Play build). Installs straight over v221.

## 0.221.0 (227)
- S1 THE ACTIVITY-LEVEL DISPATCH INSTRUMENT (INSTRUMENTATION ONLY — NOT A FIX, and not labelled one anywhere in this build's record). The top-row conviction (audits/launcher-v220-acceptance-reading-2026-12-27.md, addendum): downs addressed to the TOP row of the search sheet's current list, in either branch (the zero-query Likely shelf and the typed predictive section alike), can fail to enter the sheet's dispatch at all — no search-sheet-down, branch (a) separated on device in two v220 sessions — while downs to every lower row in the same panel instance enter and resolve; the state clears after a run of dead taps on that row. Barney's own live check named the shape: "only top result in any scenario typed or not". The mechanism sits ABOVE the sheet root, outside the inspectable code, and every witness the app carried lived at or below that root — so this build adds the first witness upstream of it: BOTH hosts (MainActivity and SearchActivity) override dispatchTouchEvent to append ONE DiagLog line per down — `activity-down host=<main|search> x=<px> y=<px> t=<eventTime>` — written synchronously at Activity dispatch, before the view hierarchy sees the down, via the shared logActivityDown glue (ACTION_DOWN and ACTION_POINTER_DOWN, the landing pointer's coordinates; observation only — the override returns super's result untouched and never consumes). Coordinates are WINDOW coordinates (MotionEvent.getX/getY at Activity dispatch — the space dispatchTouchEvent works in), NOT raw screen coordinates; t is the event's own eventTime on the monotonic boot clock. The separation table, verbatim: activity line present + sheet line absent ⇒ the down died inside the activity's view dispatch before the Compose root; both absent ⇒ it never reached the activity window (system / another window / IME window). The top-row mechanism REMAINS UNCONVICTED; this build exists to separate it, and the fix ships when the mechanism convicts — not before. NOTHING else rides in v221 (the exact-name commission stays separate; no folds). NOT pushed to Play — v220's hold covers the line (v218 remains the live Play build) until the top-row fix ships. No new permissions, no new tr() keys, no new pref keys; the new strings are a DiagLog line and this changelog entry (EN+HU).

## 0.220.0 (226)
- THE PRESS PATH, REBUILT ON THE CONVICTION (traces audits/launcher-v219-search-dead-taps-trace-2026-12-27.md — the systematic investigation: bisect at Barney's anchor (the last clean build is v214; v215 put predictive search in the panel, v216's Intent Search stands on the same side), whole press path audited end to end — and audits/launcher-v220-conviction-trace-2026-12-27.md — the conviction from Barney's scripted paste: pointer delivery to the predictive rows failed PANEL-WIDE during a settled window, 17:53:00–17:53:04, across concept + completion rows, on a static panel; the residual sub-link — (a) window/dispatch non-delivery vs (b) Press emitted but the collector never processed it — is NOT separated by that paste, and nothing in this build pretends otherwise). S1a POINTER-COUPLED HOLD (addresses the LANDINGS RACE — the investigation's architectural conviction): v219's F1 gate was FED by the per-row interaction collector, so a press was protected from a mid-press landing only if that separately-scheduled coroutine processed the Press before the landing's offer ran — press safety as a race, not an invariant. The rows now carry NON-CONSUMING pointer observers: the down-observer (Initial pass) calls PredictionListGate.pointerDown DURING the down's own dispatch, and the release observer (Final pass — after the same Up event's click machinery has resolved the press by identity) calls pointerUp, which drains the deferred list. The gate's hold is a set of live pointer ids; the collector no longer feeds it at all. A press then completes against the list the user saw and touched, by construction, not by scheduling luck. S1b FIRST-OPEN TWO-STEP CLOSURE (addresses the first-open exposure): the first emission in BOTH hosts could land in two steps (SearchActivity seeded AppCache.apps ?: emptyList() and the generation reload landed the real list inside the panel's first seconds; the MainActivity host's resume-refresh can land after the panel opens). SearchActivity now seeds from the persisted derived-home snapshot (DerivedHomeStore.loadSeedApps — the L2 read LauncherRoot got in v219), so its first presented list is the settled one; and the gate opens under an OPEN GRACE in both hosts: the first emission bypasses the holds (it IS the first presented list), landings after it are held until the grace ends (first application + one frame), and the heal step cannot displace a press in flight per S1a. S1c WHOLE ROWS OR NONE (EXPOSURE CLOSURE, honestly labelled): the predictive section's visible cap is row-quantised — wholePredictionRowsThatFit(contentMaxDp) caps the rendered rows at both call sites (54dp row + 22dp heading, the ghosting trace's measures); a row that cannot fit whole is not rendered (it is this emission's lowest-ranked; the panel list scrolls), and the scroll column's trailing room is now the full 54dp fade zone (was 10dp since v72), so the last live row can always be scrolled entirely above the fade — the fade never has to overlap a live row's press bounds at the end position. The conviction trace ACQUITTED the clipped geometry as the 17:53 window's cause (dead taps also landed on the full, unclipped Games row); this closes the exposure, it is NOT that window's fix. S1d SYNCHRONOUS POINTER-LEVEL INSTRUMENTATION (the convicted link's repair path): a non-consuming down-observer on the predictive rows (search-row-down kind/x/y, row-local px) AND one at the sheet root (search-sheet-down x/y, root-local px), both written DURING pointer dispatch itself (Initial pass), not via a collector coroutine; plus search-press-cancel for PressInteraction.Cancel — the collector's silent path in v219, which ended the gate and logged nothing. One reproduced dead-tap session now separates the fork by construction: sheet+row lines absent = the down never reached the sheet; sheet present + row absent = it died inside the composition's dispatch; arrival+cancel pairs = the press path itself. v219's collector-fed search-press-arrive line is superseded by the row-down witness on the call sites (its builder remains as the v219 record). ACCEPTANCE for the convicted link is a device paste (or paired-lines-on-every-tap as positive proof) — this build ships the instrument + the invariant fixes and claims for the 17:53-class window only what the evidence supports: the delivery link is INSTRUMENTED, not claimed fixed. VERIFICATION SHAPE, stated plainly: the harness is JVM JUnitCore with NO compose-test runtime (unchanged); V220Test executes the production hold seam through the investigation's three episodes at seam level (settled-window, mid-press landing, first-open grace), the row-cap contract, and the observability assertion over the line builders (every press state ends in exactly one terminal line shape; the three S1d line shapes are pairwise distinguishable). What remains DEVICE-ONLY: the dispatch-level synchrony itself (that the observers truly run inside dispatch on Barney's phone) and the 17:53 link's verdict — the acceptance paste named in HANDOVER.md.
- SNAPSHOT SOFT-SPOT CLOSURE (S2; ruled by HQ under delegation 27 Dec 14:50; trace audits/launcher-v219-snapshot-first-birth-trace-2026-12-27.md). The v219 snapshot saves were apply()-async inside silent catches: a write issued in a dying process's final seconds could be lost before the flush, leaving no trace, and the LauncherRoot seed read was SILENT (the trace had to infer the snapshot's absence from witnesses around it). Now: saveApps and saveCapsule use commit() — on disk before the call returns (the apps snapshot is the seed the whole home opens from; the capsule seed was the trace's concrete final-seconds example); saveShelf/saveFeed keep apply(); EVERY save leaves a snapshot-save line (component + count), and the LauncherRoot seed read leaves snapshot-seed n=<size> exactly when a seed read happens (cold AppCache — every fresh process). Executing tests (V220Test S2): the line builders' shapes; the commit() wiring is Android-bound (SharedPreferences) and pinned structurally, labelled as a pin.
- SEARCHAPPGRID INSTRUMENTATION (S3; ruled by HQ under delegation 27 Dec 17:30; trace audits/launcher-izzy-library-grid-dead-taps-trace-2026-12-27.md). Explicitly NOT a fix and NOT part of the predictive conviction: in v218/v219 the SearchAppGrid cells emitted NO DiagLog line on press, click, cancel or long-click, so C1 (Izzy's clean, stationary, dead-centre tap with every in-code consumer acquitted) could not be spoken to by any paste from any phone. The cells now carry the SAME synchronous pointer-level pattern as S1d (not collector-based): a non-consuming Initial-pass down-observer logs search-grid-down (cell index + cell-local position) during dispatch, and a Final-pass observer reports the press's claim — a move arriving already consumed while the press is down (the scroll ancestor taking the drag, which cancels the cell's press silently with zero visible creep at offset 0) logs search-grid-cancel exactly once per press, via the pure GridPressTrace state machine. Executing tests (V220Test S3): the state machine (claim fires once, clean press leaves arrival only, no-down no-claim, re-arm per press) and the line shapes. What it buys: C1-class taps on Izzy's surface become diagnosable from a paste — arrival present + no click = death inside the cell's handling; arrival absent for a filmed tap = window/delivery convicted there too.
- CURRENT_VERSION_CODE 225 -> 226. Full suite (manual JUnitCore): counts in HANDOVER.md. Cert b0421d87...25abc (verified on the shipped artefacts at build time — see HANDOVER). Installs straight over v219. DEVICE-UNPROVEN — Barney's tests (the scripted search session with a diagnostics share; the long-absence home return with the seed/save lines present; a Search-device grid session leaving arrival lines) are the acceptance pass. NOT pushed to Play.

## 0.219.0 (225)
- RELOAD AFTER ABSENCE / HOME RELOAD, EVERY CONVICTED PATH (traces audits/launcher-reload-after-absence-trace-2026-12-27.md + audits/launcher-v218-home-reload-trace-2026-12-27.md; two device captures convict background death in kind for the overlay stack — birth clusters at 11:49 and 13:08:56 after idle gaps, empty-first derive, no loop — and Barney's clarification convicts the HOME surface as the one he sees). L1: a persisted derived-home snapshot (new DerivedHome.kt — pure escaped codecs + DerivedHomeStore in its own "foldduo_derived" prefs): app-list metadata written on every AppCache.store, the last For now shelf (packages + order + reason) written when the ranking lands, the last Discover feed (key + fetchedAt + items) written on every landed fetch and restored into FeedCache once per process. L2: LauncherRoot seeds its app list SYNCHRONOUSLY — warm AppCache first (as SearchActivity already did; LauncherRoot seeded emptyList() at the old :3524 and composed an app-less home on every recreation), then the persisted snapshot — healed by the existing fingerprint check. L3: a disk icon cache (IconDiskCache, files/iconcache) keyed by package + package version + the full style key; loadApps warms the memory Lru from files before paying a package decode, and writes decoded icons through. L4: the capsule's last derivation (keys + content fields) is persisted on every listener seed and seeded into IslandState before the overlay windows are born (IslandState.seedPersistedDerivation — fills only an EMPTY state), reconciled on listener connect; a cold birth's first derive now reads the real set. L5: trim handlers — BookApplication and MainActivity both override onTrimMemory through the pure iconTrimAction policy (halve the 32 MB icon Lru at RUNNING_LOW+, empty at COMPLETE; the disk cache is untouched). L6: three DiagLog lines — process-birth (pid + Process.getStartUptimeMillis() token, first in BookApplication.onCreate), home-create (saved, proc token, AppCache size or -1, feed cold|warm), home-first-apps (n + ms since onCreate at the first non-empty assignment) — one future paste separates whole-process death, service-only restart and activity-only recreation. S7 RECORD (per HQ's evidence note): Barney confirms Samsung's per-app battery setting is ALREADY Unrestricted for the Launcher and both convicted deaths happened anyway — the app-level Samsung setting is ACQUITTED as the killer at its current setting; S7(A)'s remaining value is the Doze-whitelist exemption (S-BATT below, a different switch), and the real weight sits on L1-L4 + L5, exactly as scoped.
- PREDICTED-ROW TAPS DROPPED ON DEVICE, FIXED AT THE PRESS (trace audits/launcher-v218-concept-tap-drop-trace-2026-12-27.md, CONVICTED mechanism class: mid-press list landings). F1: a pure PredictionListGate sits between the async pipeline and the visible list — while any prediction-row press is in progress, a landed list is DEFERRED and applied only when the press resolves (section press hooks: PressInteraction.Press begins, the click path ends after identity resolution, PressInteraction.Cancel ends a scroll-claimed press), so the pressed row can neither be disposed (fell out of topK) nor displaced (re-sort) mid-press; resolvePredictionPress's honest cancel returns to meaning "already gone when pressed". F2: one DiagLog line per press outcome (search-press kind/outcome/effect/occurred — never the query, §8), emitted by the handler for resolved picks and by the section for identity cancels. F3: submitGoogle now returns whether an activity actually started, and the ExecuteSearch branch's occurred IS that result — the §7 count/fold gate on executions that visibly happened (v218 set occurred unconditionally while submitGoogle swallowed failures). VERIFICATION SHAPE, stated plainly: the trace's reproducing test is a Compose UI test (down/hold/swap/up against the real composition); this tree's harness is JVM JUnitCore with NO compose-test runtime, and none is added in this build — V219Test executes the production gate seam (deferral, latest-wins, exactly-once hand-back) and the outcome-line builder on the JVM. What remains DEVICE-ONLY: the pointer-level proof that a mid-press landing no longer cancels a press on Barney's phone (the F2 line + a filmed session is the interim device proof, per the trace §5/§7).
- T1-D — THE ZERO-QUERY DELTA (trace audits/launcher-zeroquery-row-taps-trace-2026-12-27.md). A new device film (zero-query "Likely right now" taps dropped for ~4s on a pixel-constant list, then one lands) ACQUITS T1's F1 mechanism for that case on three grounds (no churn source, keyed rows survive same-content reassignment by construction, failure/success boundary temporal not spatial) and acquits the handler, the scrim, the sheet shield, the edge fade and both capsule artefacts with positive evidence. The last in-code suspect is the shelf's position as FIRST CHILD of the panel's verticalScroll column — the only ancestor with silent press-cancel power (EXPOSURE convicted, mechanism NOT; failed contacts show slop-scale travel, the successful one is stationary). D1: the zero-query Likely section now renders OUTSIDE/ABOVE the scroll column — the scroll region starts beneath it — removing that ancestor from these rows' press path; the typed branch's layout and everything below keep their scroll behaviour. D2: F2 gains the ARRIVAL line — PressInteraction.Press (already collected for the gate) now logs search-press-arrive kind=<kind> at both section call sites, distinct from the outcome line, so one diagnostics share separates arrival+cancelled+assignment-in-flight (F1's class) from arrival+cancelled on a frozen list (ancestor claim) from no-arrival-despite-filmed-taps (window-level). D3: T1's acceptance proof gains the zero-query episode (below). HONEST STATUS, per the trace: D1 removes a convicted EXPOSURE, not a convicted mechanism; D2's arrival lines are the instrument that closes the case on device (with the trace's deciding capture: search-predict len=0 lines inside the tap window + the arrival/outcome pairs).
- HOME SWIPE GATES SHRUNK TO WHAT THEY PROTECT (S-GATES; trace audits/launcher-home-swipe-touchdown-consumers-trace-2026-12-27.md, both suspects CONVICTED as detector gates, not child consumption). (a) inDockZone no longer tests the full 92dp rail / 110dp bottom strip: the gate hits only inside the dock's ACTUAL published bounds (DropZones.dockBounds, root-converted like widget bounds); the strip test survives only as the fallback before the dock's first layout publishes bounds. Empty rail above/below the dock pulls again; the dock surface stays gated (tap + long-press-drag protection unmoved). (b) The widget gate splits by kind: DropZones.widgetPullExempt — the tap-only built-in Suggested (For now) shelf publishes its bounds PULL-EXEMPT, so a down starting on the shelf reaches the pull detector (its taps still resolve as taps; the pull fires only past the 72dp threshold); native hosted widgets stay gated exactly as v135 set them. (c) A gate-skipped down now RECORDS a GestureStats outcome (gate-dock / gate-widget / gate-island / gate-page / gate-edit / gate-multi, BLOCKED) before the continue — it used to record nothing, which is why this class needed film forensics. Gate decisions are extracted pure (pullDownGate / dockGateHit / widgetGateHit / gateStatsId in HomeGestures.kt) and JVM-tested in V219Test (rail-above-dock fires, on-dock doesn't, pre-layout fallback, shelf exempt, native gated, every gate has a stats id). Device acceptance (named in the HANDOVER): the four-start capture — empty rail fires, dock surface doesn't, shelf fires, native scrollable widget scrolls without firing.
- EXECUTED TERM: ROUTE B ADOPTED (trace audits/launcher-v218-concept-executed-term-trace-2026-12-27.md; Barney's ruling 27 Dec 13:08: "A but just until B is ready to implement"; Engine dept declared Route B ready during this build, ROUTE-B-HANDOVER). NO Route A code ships — the label-execution interim was superseded before ever reaching a device. conceptSearchText resolves the concept's record in the shared vocabulary and executes its curated searchPhrase (fallback: displayName lowercased, then the row label); the pre-B chain (first word of a matching-vocabulary list, which executed "game" for "Gaming news" and diverged from the label for 31 of 51 concepts) is deleted, not kept as a fallback. conceptDisplayName's ID-string derivation RETIRES: labels come from the record's displayName ("Wi-Fi", "Science & space", "Phone calls"). The three V218Test pins that oracled the old chain are re-oracled to Route B (games executes "games"; gaming-news executes "gaming news"; title "Games → games"). Executing test (V219Test T2-B): the golden-table test — for EVERY record in both vocabulary tables (51), executed term == its searchPhrase, display name == its displayName, pick effect and row title follow.
- SEARCH GHOSTING + LIKELY LAST-ROW CUT (trace audits/launcher-v218-search-ghosting-trace-2026-12-27.md). 1a: predictions are TAGGED with their producing query (TaggedPredictions) and the panel's branch follows the TAG (predictiveBranchQuery) — it flips only when the first emission for the new query lands, so a heading never sits over another query's rows (the v217 async stale-state window, ~150-250 ms per keystroke). 1b: the search panel paints theme.sheetSolid (the opaque sibling that already existed for every scheme) instead of theme.sheet (alpha .78-.97 in every scheme — the designed translucency the v175 capsule fix already convicted); bookGradient still composites over it as the tint. The LIBRARY sheet (same shape) is IN and gets the same colour. CUT: scrollEndDistancePx now DISTINGUISHES "fits" (measured, max <= 0 — still 0, never fades) from "not yet measured" (Int.MAX_VALUE); the search surface arms the end fade until measured (armEndFadeUntilMeasured, parameterised — every other surface keeps the settled default) and its bottom fade zone is 54 dp (>= one 54 dp prediction row, vs the 36 dp default that read as a cut).
- BATTERY EXEMPTION SURFACE (S-BATT, Barney via HQ 27 Dec 13:16, ruled shape). The Doze-whitelist exemption (REQUEST_IGNORE_BATTERY_OPTIMIZATIONS; the manifest gains that one permission): (i) a ONE-TIME prompt on the home screen — shown exactly once by the pure batteryPromptDecision policy (unasked + unexempt), dismissal and decision both persist the asked flag, never repeated, never during the first-run wizard; (ii) a persistent Settings row (About & access > Battery exemption) carrying the same action with the live state (batteryRowStateText) — grant from the row any time, or open the system battery-optimisation settings when already exempt. Executing tests (V219Test S-BATT): the policy over all four asked/exempt combinations + the row state text; the Android-bound intent/prefs plumbing is construction-pinned by the policy's call sites.
- CURRENT_VERSION_CODE 224 -> 225. Full suite (manual JUnitCore): counts in HANDOVER.md. Cert b0421d87...25abc (verified on the shipped artefacts at build time — see HANDOVER). Installs straight over v218. DEVICE-UNPROVEN — Barney's tests (leave Boo(k) in another app for a long while, come home: the home must open populated, not re-derive in the open; type in search and tap a concept row mid-typing: the press must land on the pressed row; tap Gaming news: the search must be for gaming news) are the acceptance pass. NOT pushed to Play.

## 0.218.0 (224)
- POST-CLOSE TOUCH BLOCK, FIXED (trace audits/launcher-capsule-postclose-touch-block-trace-2026-12-27.md, CONVICTED). Barney's corrected report: "that is Gboard and the capsule blocking taps even after closing the expanded ones until it collapses to pancake". The film: card expanded over the Muse app, closed via its X, then ~4s of visible key taps reached nothing — touches landed again exactly when the capsule collapsed to pancake. The trace convicted the full-screen SHEET window itself (not a touch region — that mechanism no longer exists): after the close, the landing handoff (executeLandingHandoff) armed the sheet's retirement on the shared present-before-remove core but carried NO frame-beat fallback, the only one of the three handoffs without one; the incoming Mini branch's witness is a change-event on a branch the landing beat does not change (permanent rect, diff-gated sync, already laid out), so the presented signal was never provoked, and the only other release was the flush inside the NEXT geometry command — the Mini→Pancake command at dwell expiry. The sheet therefore stood VISIBLE, full-screen and touchable for the entire Mini dwell, consuming every touch outside the pill rect. v218: executeLandingHandoff gains the siblings' insurance — a two-frame-beat fallback on the incoming standing window (postOnAnimation x2 -> completeHandoff("framebeat") if the core is still armed for that pair), with the beat decision in the new pure CapsuleLandingFrameBeat seam (MotionEngine.kt). The presented signal remains the normal path; the core's arm/disarm ordering still guarantees exactly-once. Invariant established: when the Mini dwell begins, the sheet is already retired. No change to the dwell, the route table, the presenters, or any window's geometry; the §73/§74 settle machinery is otherwise untouched. Executing tests (V218Test S1): the trace's scripted episode over the production route + core + seam (fake warm-branch witness reporting once pre-arm, never post-arm: route = LandingHandoff, beat 1 leaves the core armed, beat 2 retires at "framebeat", the Pancake latch's flush then finds nothing armed); the regression row (post-arm witness wins at "presented", fallback no-ops); the foreign-pair row (beats for another pair never touch the core); plus a labelled structural pin on the executor segment (verified to fail on the v217 source at f22db88, whose landing segment contains no postOnAnimation at all).
- SHARED SEARCH CORE: GUARDED REVERSE-PREFIX ADOPTED (Dept: Intent Engine & Rust Core ruling, 26 Dec 00:29). The Launcher compiles the shared-core search-rank sources directly, and v218 adopts PredictiveSearch AS AMENDED in that tree — no fork, no local edit of matching behaviour. The amendment guards wordQuality's reverse-prefix (stemming-lite) branch: Q_PREFIX only when word.length >= 3 AND word.length * 2 >= token.length. This closes the filmed "xbo" -> "X" row (a one-letter app label earning a prefix-grade match for every token starting with x), and the ruling's other fragments ("go" -> "google", "app" -> "application"), while every genuine stem (photos -> Photo, facebook -> Face, training -> Train) still matches at Q_PREFIX; a guarded-out pair falls through to the typo check like any other non-match. Executing tests (V218Test S2) run the production core's predict on the filmed row and the stems; the core's golden vectors (predictive-vectors.txt incl. the new P11–P14) are re-run by the shared-core run-vectors.sh check and reported in HANDOVER.md.
- CHUNKED SIBLING PUBLISH + APPEND ORDER (sync diversion/stranding audit 2026-12-26, §6 item 2 — the Launcher row of the stranding family). v217's publish had the fleet's cap with NO fallback and one wart: publishSyncToBrowser appended to the signed log BEFORE the 400,000-char cap check (appendSyncUpdates at the old :1962, cap check at :1973), so a stuck publish grew its own log on every trigger, and an over-cap package simply never sent. v218: (1) the chain append is split — buildSyncUpdates signs updates chained to the current head WITHOUT committing, commitSyncUpdates persists the chain state only while the head is unchanged (appendSyncUpdates keeps its build+commit atomicity for the revoke/wipe callers); the publish path builds speculatively, tries the single package exactly as before, and only a sendable outcome (whole, or chunked) is committed — an unsendable publish appends nothing and stamps nothing. (2) The chunked route, in the fleet's principle: planSyncPublishChunks (pure, SyncCore.kt) groups WHOLE updates into ordinary packages whose exact modelled text length (fixed envelope measured from a real encryption + base64 of payload+GCM tag, planned against cap - 256 margin) fits the cap; every group's real text is verified <= cap before anything is committed or sent; chunks broadcast in order to every auto peer under one chain commit, and the content-hash gate stamps only after the broadcast route completes. A single update too large for any package refuses the plan (records are never split — the audit's addendum shows no Launcher record type can reach the cap alone; the case is refused, never forced). Executing tests (V218Test S3): the length model and the planner (one group / split at an update boundary / single-oversize refusal / empty set), plus a labelled pin on the publish segment's build -> plan -> commit -> broadcast ordering (and the absence of appendSyncUpdates from it).
- THROWABLE COVERAGE (vault-unlock crash trace 2026-12-26, candidate 2 — insurance). The frames the trace named as Exception-only or uncovered now catch Throwable: SyncAppReceiver.onReceive's MAIN-THREAD frame (the ~800 KB extra's unmarshal, the safe-mode gate, goAsync — previously no catch at all around them; the worker thread was already Throwable-caught in v216); SyncAppService.onTransact (outer catch + the nonce-echo and reply-repair catches); SyncProvider.call's hello and prove branches (Exception -> Throwable) and its ping branch (previously caught NOTHING — now wrapped, answering code 0 + no-answer reason per the v162 shared contract). An Error on any of these frames now drops the exchange with the contract's plain answer instead of dying uncaught on a main or binder thread. These frames are Android-bound (Parcel/Bundle/provider plumbing) and cannot execute in the JVM harness; coverage is by construction, pinned structurally in V218Test S4, and stated as such in HANDOVER.md.
- PREDICTED ROWS: NO DEAD TAPS + HONEST REASONS (dead-taps trace audits/launcher-v217-predicted-rows-dead-taps-trace-2026-12-27.md; folded as its own section under the consolidation rule). Convicted in v217's onPredictionPick: the concept: branch rewrote the query to the concept's first vocabulary word and the compl: branch rewrote it to the completion word — when that string already WAS the query, the tap was a literal no-op, yet noteAccepted() and the §7 explicit-pick fold had already run at handler entry, teaching the engine and inflating the scoreboard with choices never perceived; two rows could also render one label ("Games") with opposite behaviour, and reason lines stacked up to three phrases in enum order, double-naming one match and truncating mid-word. v218, Launcher-side pieces: (1) CONCEPT TAP = SEARCH EXECUTION (decision (a), RULED by Barney 27 Dec 10:12 — the trace's recommendation): a concept pick now fires the overlay's existing search-submit path (submitGoogle) with the concept's canonical text (conceptSearchText — the same vocabulary chain the old branch used), so the tap does the thing the row names, including at the previously dead canonical-word-equals-query case; completions stay QUERY REWRITE (decision (a)'s other half). (2) Predictability: rows are titled by predictionRowTitle — a concept row reads "<Label> → <search text>", a completion row shows the exact query text it completes to, destinations keep their labels — so no two simultaneous rows share a label with different behaviour. (3) Honest learning: the pick effect is decided first by the pure predictionPickEffect (Navigate / ExecuteSearch / RewriteQuery / NoEffect), and noteAccepted() + foldExplicitPick run only under the occurred gate after the branch; a completion equal to the query is a NoEffect and counts nothing. (4) Reason lines render ONE phrase — the first reason the core emits (predictiveReasonText) — never a stack. Per HQ's ruling on decision (b) (27 Dec 10:11), the completion-equality exclusion at emission and the reason ORDERING belong to the SHARED CORE, not to this adapter: no local exclusion or priority table is built here. The amended core SHIPPED during this build (Engine dept's PREDICTIVE-REASONS-HANDOVER, 27 Dec) and v218 ADOPTS IT AS SHIPPED — the same core version S2 adopts, one core in the build: reasons are emitted strongest-first in contribution order with same-match mutual exclusion (the adapter contract is render reasons[0] only, which the first-phrase rendering here implements), and a completion whose label equals the typed query is excluded at emission (destinations and concepts untouched). The handler's NoEffect floor stays as defence in depth. Engine's follow-up — completions that are a proper prefix of the query (the backwards-rewrite case, "Game" offered at "gameplay") excluded at emission under the same rule — landed at 11:10, before this adoption froze, and is adopted with the same core (the core's P20 scenario; executed in V218Test S5). Engine froze the P20 scenario at 11:25 with exactly the values this adoption had verified independently (compl.gameplayvideos,app.game / 3.0,2.4), and the shared vector check stands green at 57 predictive outputs. Decision (b) is complete in both halves — no core piece is outstanding. Executing tests (V218Test S5): the production pick decision over the filmed cases (concept executes at "game", "gameplay" and ""; completion rewrites unless equal; destinations navigate), the duplicate-label titles, the single-phrase reason line, the adopted core executed at query "game" (equality completion absent from emission, "Gameplay" present, the concept row's reasons exactly [EXACT]), plus a labelled pin on the handler's gating order.
- GLANCE CLOCK: THE DATE OPENS THE CALENDAR (Barney via HQ, 27 Dec 10:44 — folded as its own section). Named first, per the section's terms: what the date portion did on tap BEFORE this build — nothing of its own: the whole clock block (time and date together) was a single tap target, so a tap on the date opened the CLOCK app (v45 behaviour), with long-press opening clock settings. v218: the date text (both renderings — the classic column and the analogue side column; the minimal style shows no date and is unchanged) is its own tap target: it fires the standard calendar VIEW intent on the calendar contract's time URI for the tap moment (glanceCalendarIntentSpec — pure, executed in tests; openCalendarAtDate in Glance.kt), landing the system/default calendar on the current date. No calendar app installed: the opener resolves first and returns without starting anything, and a failed start is caught — the target is simply inert, no crash. The TIME portion keeps its exact current behaviour (the container's tap still opens the clock app; the date target carries the same long-press to clock settings, so settings remain reachable from the whole block), and Settings/wizard previews stay decorative (no date target when prefs == null). One new accessibility label ("Open calendar app") with translations added alongside "Open clock app". Tests (V218Test S6): the intent spec executed (action + dated URI); labelled pins for the wiring (both date texts carry the target, no time text does, the container still routes to the clock app) and for the no-calendar no-op structure.
- CURRENT_VERSION_CODE 223 -> 224. Full suite (manual JUnitCore): counts in HANDOVER.md. Cert b0421d87…25abc (verified on the shipped artefacts at build time — see HANDOVER). Installs straight over v217. DEVICE-UNPROVEN — Barney's test (expand a card over an app, close it, type immediately: taps must land during the Mini dwell, not at pancake) is the acceptance pass. NOT pushed to Play.

## 0.217.0 (223)
- PREDICTIVE SEARCH KEYSTROKE WORKLOAD (lag/touch trace audits/launcher-v216-predictive-lag-touch-trace-2026-12-26.md §1). Every keystroke in Boo(k) Search recomposed the whole sheet and, synchronously on the main thread, re-ran launcherPredict — inside which LearningStore.mergedProfile re-enumerated SharedPreferences, re-parsed every stored remote snapshot string and re-ran a full ConceptMerge — plus the core's whole-catalogue scoring and two more full app-set scans (searchApps' internal describe pass and the Best-matches pass), none of it debounced, while web suggestions (250 ms, IO) and contacts/files (200 ms, IO) had been engineered properly all along. v217: the merged profile is computed ONCE per content state — new pure MergedProfileCache keys the parse+merge on a content fingerprint (the own snapshot's stamp-free content key + the raw stored remote texts) and LearningStore routes every read through it, so a typing session parses each stored snapshot once and merges once, and the first read after learning actually lands recomputes exactly once (decay stays exact: the core's weights are stamped at merge time and read at the consumer's own clock). Predictions now compute asynchronously, latest-wins, on Dispatchers.Default behind a 120 ms debounce for typed queries (zero-query skips the debounce so the surface opens populated); a superseded pass is cancelled and its result never lands. The describe scan runs ONCE per keystroke in the overlay: describeFull is computed once per (apps, query, boosts) state and shared by the ranked list (via searchApps' new optional describedScores — the Library and in-page filter, which pass nothing, keep the original internal computation) and by Best matches (its top 4); below q >= 3 nothing changes. The two un-memoised inline filters the trace named (category matches, settings shortcuts) are now remember-memoised on exactly the state they depend on.
- ROW IDENTITY (trace §2 R1). Prediction rows were unkeyed positional children of a plain Column and the list is replaced wholesale per keystroke, so a press dispatched to the node at the touch position fired whichever row's closure occupied that node at release — a re-sort between finger-down and finger-up picked a different prediction, and a disposed node cancelled the press. Rows are now keyed by candidateId (the node and its press travel with the prediction through a re-sort) and resolve the press BY IDENTITY at release (resolvePredictionPress): the pressed prediction is the one picked, or the press is honestly cancelled when that prediction itself is gone — never redirected to a neighbour. R2 (scroll-slop cancellation) was re-checked against the S1 timings: it is an amplifier fed by main-thread jank, not an independent defect — with the workload off the main thread the press durations that stretched across dropped frames shrink with it; no separate scroll change is made, and the rows stay in the settled scrollable column.
- SEARCH MEASURABILITY (trace §1, DiagLog). The search path emitted no diagnostics at all — every DiagLog site was a capsule witness, so the lag was unmeasurable from the device's own log. Every executed predictive pass now leaves ONE line (search-predict: query LENGTH, merged-profile ms, core predict ms — durations measured around the real work via timedPredictPass; the query itself is never logged, §8). A healthy typing session reads as profileMs collapsing to ~0 after the first keystroke; a profileMs that stays fat per line re-convicts the cache on the device.
- THE TWO FILMED ROWS, NAMED (trace §4): the "food" duplicate reason lines are the reason renderer working as designed (reason text is a function of reason codes + the first matched concept only, so two different candidates matching the same concept render identical lines), and the "xbo" → "X" row is the shared core's reverse-prefix rule (a one-letter app label word earns a prefix-grade match for any token starting with that letter). Neither is changed in this build; the second is flagged to Dept: Intent Engine & Rust Core as their design question.
- CURRENT_VERSION_CODE 222 -> 223. Full suite (manual JUnitCore): counts in HANDOVER.md. Cert b0421d87…25abc (verified on the shipped artefacts at build time — see HANDOVER). Installs straight over v216. DEVICE-UNPROVEN — Barney's filmed typing session is the acceptance pass. NOT pushed to Play.

## 0.216.0 (222)
- THE REFRESH LOOP, FIXED AT ITS GEARS (trace audits/launcher-v215-refresh-loop-trace-2026-12-26.md). v215's same-device sync could never settle: every publish stamped fresh updatedAt times into its records BEFORE the dedupe hash was taken over the stamped serialisation, so the hash never repeated and the gate never fired; every consume was answered by a publish (no fixed point), and LearningStore's snapshot guard compared the same ever-fresh stamps, so every delivery replaced the snapshot and churned the ranking. v216: the publish gate compares a CONTENT hash (syncRecordsContentHash — category/id/tombstone/fields, never the stamps; the wire serialisation is unchanged); applyRemoteSnapshot decides by content key (identical re-delivery is a no-op, genuinely newer different content still wins); consume answers with a publish ONLY when it changed something; provider adoption is a no-op when unchanged. Reproduction first, per the executing-test rule: a scratch suite against the v215 tree failed 3/3 (hash stability, exchange convergence, snapshot guard); V216Test carries the fixed counterparts. Safe mode can now BREAK a sync loop: the process-start kick (BookApplication.onCreate) and SyncAppReceiver both route through the one syncWorkAllowed gate (safeModeArmed), and the sync threads catch Throwable so an Error in the sync workload drops the cycle instead of killing the process. CrashGuard keeps a bounded crash-time ring; the safe screen shows crashes in the last hour (trace §6 item 5). The exact throwing line was NOT convicted — the on-device crash record was never received, and the JVM reproduction convicts the feeder loop, not a throw site; the four Error-escape candidates are hardened (sync thread roots + the ranking path's fleet-weights calls), stated plainly in the HANDOVER rather than claimed as a conviction.
- INTENT SEARCH (Step 2, Launcher; the module consumed as shipped from shared-core intent-search, no fork). In the Search overlay's provider mode, a fan-out section asks DuckDuckGo + Bing together (Option C / Decision 4: the duo is the default panel), sponsored results are stripped inside the adapters, the consensus merge + Intent re-rank (results classified on-device, scored by the fleet concept profile) stream in as engines answer, and the header shows the module's own "N of M engines answered" line. The third seat stays PendingThirdSeat — Mojeek/Qwant fill it only on on-device re-probe evidence at verdict time, which this build does NOT claim. Qwant is an opt-in (Settings → Intent Engine → Intent Search) with its SUCCESS_UNVERIFIED status shown in the module's own words; Ecosia/Brave/Yahoo opt-ins report "no adapter yet" plainly in the tally. Fallback is the user's chosen provider only (Addendum S choice) — no choice, no fallback, no Google default. Device mode never fans out: zero fetches. The Launcher flavour: on-device results stay primary; the web list is consensus + Intent.
- §15 WIPE-EPOCH ADOPTION (sync-protocol §15 incl. the 26 Dec freshness amendment). Recording and application are split: every received epoch is recorded unconditionally (the guard), but application is gated — freshness per origin (per-origin last-successful-contact in the sync store; FRESH only when the epoch postdates it; guard 0 / no contact / predating pairing = STALE), STALE epochs and level-3 epochs from other apps defer to the user's decision in Privacy & wipe (nothing deleted), an epoch applies at most once, declined stays declined, undone never re-applies, and the rule-6 status record (WipeEvent lines in the sync store) is written BEFORE any deletion. Application is TIME-SCOPED (rule 2): the Intent profile and the concept ledger drop only rows stamped at or before the epoch (IntentStore.applyLearnedEpoch / LearningStore.applyLearnedEpoch over the core's applyWipeEpoch), stored records are filtered per-record, the Intent Profile ciphertext is scoped by its LWW stamp, and unstamped stores (suppression lists, gesture counts) are treated as post-epoch and kept. Settings are never reset by a received epoch (rule 7 — no epoch-scoped settings store is held; explicit choices are untouchable). The user's OWN wipe (executeWipe) is unchanged in shape and now also books itself applied + recorded.
- UNDO (rule 10). Privacy & wipe offers undo for applied learned wipes: the module copy carries Barney's warning verbatim ("Undo is only possible while another of your Boo(k) apps still holds a copy. Once the wipe has gone through your whole fleet, it's final.") plus "Last copy: <time>, held by <app>" — the newest surviving copy of this app's own concept-weights record, observed when a sibling serves our own origin back (recordUndoCopy). Authorisation is the fleet recovery key ONLY (typed key -> normalise -> recoveryKeyId compared with the recovery id recorded from verified package headers; PIN/biometric/unlock explicitly insufficient, the Vault need not be open). No verifier or no copy = the honest unavailable text, never a hidden button. A performed undo restores the learned profile re-based over the epoch floor (post-epoch learning survives), marks the epoch undone fleet-wide via the signed undo-<epochId> record in shared.wipe, and peers record it and never apply that epoch again.
- ANCHOR (S6 of v215): status statement only — no change to the settled §73/§74 capsule machinery, the home capsule, or the S6 anchor form; the device verdict is owed and folds into §76.
- FLAGGED FOLLOW-UP (not built): the Browser-side publish-idempotence mirror — the Browser's publish path needs the same content-hash treatment; it belongs to the Browser's all-features build.
- Tests: V216Test (21 cases) — publish content-hash stability/content-sensitivity, exchange convergence, snapshot content key + replace rules, safe-mode gate structural pins (V163 pattern), Intent Search panel/fallback/private-gate/fan-out/cooldown/scorer, §15 freshness/consent/scoping/round-trips, undo record/key/warning/rebase. New Prefs keys (intentSearchEnabledV216, intentSearchOptInsV216) classified in Backup + RESET_DEFAULTS + the SEARCH reset unit. Installs straight over v215.

## 0.213.0 (219)
- THE COLLAPSE, FOURTH EXECUTOR — THE STANDING WINDOW (Barney's choice at HQ, 26 Dec 15:40, after §72 FAILED on v212: "Still jump like v210"). The three executors before this one share a single act: something is CREATED or RESIZED at the landing beat. v210's rebuild birthed a window at the beat (vanish = removeView of the only presenting surface before its replacement presented; drop-in = the re-birth's first frames). v211's in-place shrink resized the full-screen window at the beat (the platform frame-animates the resize; the pill leaves the presented slice — vanish + a longer gap + a slide, the worst film of the three). v212's C2 deferred the removal past the replacement's first presented frame — and the device verdict is that the jump persists like v210. v213 removes the act from the beat: a second overlay window (the STANDING window) is born ONCE when the overlay starts and kept alive, warm and composed for the overlay's lifetime, serving the small kinds (Mini and Pancake). The Expanded -> Mini landing is a HANDOFF between the two windows that already exist: the standing window is taken to the plan's Mini rect by a params sync WHILE STILL HIDDEN (an invisible window's move/resize presents nothing; its size has tracked the plan at rest all along, so the sync is normally a no-op) and SHOWN at the anchor; only then does the sheet window RETIRE — hidden, not removed: it stays alive for the next expansion. No birth, no resize, no removal at the landing beat; the standing window's pill coincides with the sheet's landed pill rect by construction (same published plan, same pinned-edge machinery, the v212 (a) measured edge armed for the beat), so the overlap is invisible by construction. Show-before-retire, exactly once, through the SAME pure core as C2 — CapsulePresentBeforeRemove is REUSED for its second consumer, deliberately: one core owns the temporal contract (a retirement owed to a future beat, issued by the presented signal or by a flush, never twice), and the one flush (flushPendingRetirements) completes whichever retirement is armed.
- THE ROUTE (new pure core, MotionEngine.kt): capsuleWindowRoute(previousKey, newKey, standingAlive, standingPresents) decides every command's executor from the previous latch's ACTUAL presenter and the new latch's INTENDED presenter (capsuleWindowPresenterFor: Expanded -> Sheet, Mini/Pancake -> Standing, Hidden -> None). LandingHandoff (sheet -> standing), ExpansionHandoff (standing -> sheet), StandingSync (inside the standing span), ShowStanding (Hidden -> small kind), RetireStanding (small kind -> Hidden) — and SheetPath for everything else, which falls through to the v212 executor body VERBATIM (capsuleGeometryNeedsRebuild, the rebuild executor, C2's deferral, the in-place sync — untouched). The fallback is structural, not a mode: if the standing window was never born (its birth failed at overlay start — a DiagLog line says so) or the sheet window is the one presenting the small kinds (after a window-set rebuild, which re-births the sheet window at the applied geometry as pre-v213), every journey of that span routes to the SheetPath and the build behaves as v212 until a landing hands the small kinds over.
- THE EXPANSION is not reworked: its composition path is byte-for-byte the pre-v213 one (the flip flips the sheet window's surface inputs; the morph runs in that window's own continuing composition — the same composition that ran the previous squash, kept warm through the small-kind span composing the minimised branch while retired). Only its window PRESENTATION changes hands, by the reverse handoff: the sheet window is synced to the sheet geometry while hidden and shown; the standing window retires on the sheet's presented signal (branch witness + frame beat), with one asymmetry, stated: a two-frame-beat fallback (at=framebeat) completes the expansion handoff if the branch witness has not fired — the incoming branch lives inside a running morph, the one witness whose firing the tree cannot promise, and a standing window left up would sit over the growing card. The witness line records which trigger completed each handoff.
- PANCAKE IS THE STANDING WINDOW'S (the journey map's one open choice, decided and justified): Mini <-> Pancake is the capsule's most frequent small journey, both kinds are the small capsule at the same anchor, and the pancake transition is an in-composition motion — one window serving both keeps that motion continuous exactly as home's single composition does. Its window step is a small -> small resize executed in place on the standing window at the squash's settle beat — NOT at a landing beat; the convicted classes are the full-screen -> small resize (v211) and births at settle beats (v207 S1), and the alternatives (a third window, a rebuild, a handoff per pancake) would put a birth or a handoff on the journey the user performs most. Badge-width flips at rest (miniW 123.68 <-> 113.12) and anchor/undo steps at a small kind are the same in-place sync on the standing window, via the same plan derivation — at-rest updates, never at a beat that matters. Hidden journeys: the standing window retires (a plain hide) from its kinds and is positioned-while-hidden then shown into them; the sheet window's Hidden journeys keep the pre-v213 in-place sync. Posture/configuration changes re-derive through the applier as before (a fold at Mini is a StandingSync on the standing window; the window set's own rebuilds — stale-window rebuild, the taskbar raise — rebuild the standing window with the set, the only births it ever gets after overlay start).
- TWO SURFACES, ONE DRIVER: both windows compose CapsuleSurface permanently, so the host's surface callbacks are VIEW-ATTRIBUTED from this build (onSurfaceDriverSettled / onSurfaceTouchStream): only the presenting window's surface (or a handoff participant's, during the overlap) may feed the applier — the retired window's surface is idle by construction, and the gate closes the one channel by which a hidden composition could release a shrink on the wrong window's evidence. The standing surface's onLandingFrame is a NO-OP: the v203 landing gate is fed only by the sheet window's surface, where the branch layout in sheet geometry happens (the standing branch is laid out permanently and must never complete it). Touch streams are tracked by source window: a stream's CLOSE is accepted from its opener even after it stops presenting (a swallowed close would wedge the applier's gate), and a window-set rebuild forwards the close for a stream whose surface it disposes. The touch proxy stays the sheet window's reply span only (syncProxyPresence removes it if it ever outlives its span into a standing span). The witness store is per-window from this build: a capsule-witness line's content rect is the frame window's own last branch report, so the two windows' reports can never be confused — §73's log check can attribute a vanish, a slide or a step to the window that did it.
- BATTERY, stated plainly: the standing window is a permanent small composition. While it is hidden it DRAWS NOTHING (a GONE window has no presented frames) and nothing in it polls or ticks — it recomposes only on the state changes that already drive every overlay beat. While the capsule rests at a small kind, the sheet window's surface is retired with it; the fleet's idle cost is the one small composition that is presenting, the same order as v212's single window. If any future change makes the standing window redraw while idle, that is a defect, not a footnote.
- Tests (executing rule): V213Test (15 cases) — the presenter table BY EXECUTION; the route table BY EXECUTION over every journey shape (the landing and expansion handoffs, the standing-internal journeys, the show/retire shapes, and every fallback shape routing to the SheetPath); two scripted EPISODES threading the route with the host's presenter bookkeeping (a full standing episode; a no-standing-window episode that is SheetPath throughout); the V205-style applier journeys with the route asserted ON their commands (the collapse's one shrink command -> LandingHandoff, or SheetPath with no standing window; the flip-beat growth from a standing Mini -> ExpansionHandoff); the standing placement derivation executed over synthetic sheet rects (the standing Mini's dock edge coincides with the sheet's measured edge at every width, both docks); the shared core serving both consumers in sequence (C2's cycle, then the handoff's, exactly once each). LABELLED STRUCTURAL PINS (host = Service, surfaces = composables): the standing window is born in onCreate / rebuilt in rebuildWindows / removed in onDestroy and NEVER in executeGeometry; the landing handoff arms the shared core and contains no removeView/disposeComposition; the expansion carries the framebeat fallback; the standing surface's onLandingFrame is the no-op; and the v212 fallback survives intact beneath the route (rebuildWindowForGeometry still arms the core for C2; executeGeometry still consults capsuleGeometryNeedsRebuild on the SheetPath). NO prior test's assertions change: capsuleGeometryNeedsRebuild and CapsulePresentBeforeRemove are untouched, so V207/V211/V212 stand as written. Full suite counts in HANDOVER.md. Installs straight over v212. DEVICE-UNPROVEN — §73 is the acceptance test (the collapse film: no vanish, no gap, NO DROP-IN — the pill present and stationary in every frame; the witness-line check; regression spots: expansion tap, pill-body tap, Pancake journeys both directions, badge-change width at rest, anchor steps).

## 0.212.0 (218)
- THE COLLAPSE, THIRD EXECUTOR (capsule-v211-sidejump trace 2026-12-26, answering Barney 26 Dec 14:15 on v211: "This has the old side jump animation" — §71 FAILED). The trace read the full v211 log against the film and convicted by elimination: C1 IS LIVE (the landing lines read `execute via=landing` → `apply via=landing 1248x1972@0,0 -> 325x194@0,132` — the in-place apply at the exact Mini rect, no birth line; rail single-valued, target == applied, y = 132 constant), and the film IS the landing journey — the window survives, and the vanish + ~45-frame gap + up-left reappearance sliding right-and-down into place are the PLATFORM's presentation of the in-place full-screen→small resize on this Samsung: the platform frame-animates window resizes (the project's own v207 S1 finding), the presented object is a full-screen buffer whose only visible object is the pill, and under the resize remap the pill leaves the presented slice. Every in-tree animation and the params timing were refuted for the film; the geometry layer was innocent in v210 AND v211 — the executor choice only selects which presentation artefact the journey shows (v210 rebuild: vanish + drop; v211 in-place: vanish + longer gap + slide). The in-place premise has had its device trial on this journey and produced the worst film of the three. NO further in-place variant is built.
- C2 — PRESENT-BEFORE-REMOVE REBUILD (the trace's Q5 recommendation, held in reserve by v211 and now built). The Expanded -> Mini shrink routes to the rebuild executor again: capsuleGeometryNeedsRebuild's settle-class vias (settle / landing / touch-end) return TRUE for the kind change once more, and the v211 carve-out is deleted with its falsification recorded in the function's KDoc. What is new is the removal order, for this journey only: rebuildWindowForGeometry (new deferRemovalUntilPresented input) births the new Mini window and does NOT dispose or remove the old sheet window in the birth beat — the sheet stays up, still presenting the landed pill, until the new window's presented signal arrives. The deferral decision is a NEW pure core, CapsulePresentBeforeRemove (arm / onPresented / flush: the removal issues only after the signal, never before, exactly once), executed by V212Test. "Presented" is defined precisely: the new window's minimised branch has been LAID OUT (the branch Box's onGloballyPositioned fires with a non-empty size in the window's own first composition — the existing layout hook gains a witness consumer, overlay only; home passes none and is byte-identical) AND one frame beat has run on that window afterwards (View.postOnAnimation, the v203 idiom), at which point the host issues the deferred removal (completePendingRemoval). STATED LIMIT: postOnAnimation proves a frame traversal ran on that window after the branch laid out; it is not a SurfaceFlinger commit receipt — no API in the tree proves the frame reached the screen, so a residual frame or two of gap is possible in principle; the §72 film is the judge. Safety: executeGeometry, rebuildWindows and onDestroy all flush a pending removal first, and a stale arm is flushed before a new one — the old window can never outlive the next geometry beat. Settle ownership and the landing gate are untouched; same-kind settle rebuilds keep the immediate-removal executor; no other journey changes.
- KNOWN OPEN RISK, stated in advance: C2 does NOT kill the re-birth's drop-in (the v210 film's pill appearing slightly high, then dropping/settling into place over ~5 frames — a first-frames property of the re-birth per the collapse trace). C2 changes WHEN the old window leaves, not how the new window is born. If the drop returns in the §72 film, the C1-vs-C2 choice is Barney's, on films — it is named as §72's watch-item, not buried.
- (a) EDGE-TRUE MINI GEOMETRY (companion; retires the params defect, claims nothing about the vanish/slide). The v211 log proved the GRAVITY branch fires at landing (`@0,132 gravity 53` — the dock-edge latch is not in force at the landing shrink on device), and the tree's own v151 record says Samsung's gravity inset is width-dependent, so a gravity-placed shrink's rest position need not equal its landed position. For this journey only, executeGeometry measures the OUTGOING sheet window in the landing beat (getLocationOnScreen + width — the reading v183 trusted) and the C2 birth consumes that measured edge through exactRectParams' new pinned-edge input, which takes precedence over the latch: the Mini is placed by EXPLICIT X (capsuleExplicitXPx, gravity TOP|LEFT), its right edge on the sheet's measured right edge, whatever the Mini's width. The derivation is the tree's own pure edge function, executed by V212Test against synthetic sheet rects (right-edge preservation across Mini widths, both docks, offset sheets). The measured override is armed only for the journey's beat and cleared in a finally — no other apply can consume it.
- WITNESS LINE (the trace's instrumentation ask: the geometry log was structurally blind to this fault class — every line recorded the window's OUTER BOX, nothing recorded where the pill's CONTENT sits inside it). NEW pure DiagLog formatter capsuleContentWitnessDiagLine, emitted at every geometry apply (both executors) and at the minimised branch's layout: `capsule-witness at=<trigger> content=<W>x<H>@<X>,<Y>|absent window=<W>x<H>@<X>,<Y> sheet=<bool> state=none|shown=<bool>,morph=<expanded|minimised>,landed=<bool>,layer=<bool>,appear=<bool>` — content is the branch's ON-SCREEN rect (position-in-window + the reporting window's getLocationOnScreen + size), window is the reporting window's own frame rect, state is the surface's presentation state at that beat. Reading it: a vanish = window present + content absent; a slide = content moving inside a static frame; a params step = content offset constant inside a moved frame. The formatter is executed byte-for-byte by V212Test.
- Tests (executing rule): V212Test (12 cases) — the routing table BY EXECUTION flips back for this journey ((Expanded -> Mini x {settle, landing, touch-end}) true again; refresh false; same-kind settle rebuilds true; replying/Hidden/raise/rebuild false), and the V205Test-style applier journey executed in both release orders asserts the shrink command routes to REBUILD; the CapsulePresentBeforeRemove core executed (no arm -> nothing; signal -> exactly once, later flush/signal no-ops; flush-first -> exactly once; re-arm = fresh cycle); the (a) edge derivation executed over synthetic sheet rects; the witness formatter executed byte-for-byte (present-rect and absent/none lines). LABELLED STRUCTURAL PINS (host = Service, branch = composable — the v208–v211 precedent): the deferral arm/stash/return ordering inside rebuildWindowForGeometry, the witness function's identity check + postOnAnimation + core call, the measured-edge arming and its precedence read. PIN MAINTENANCE, disclosed: V211Test's three routing assertions and both journey routing assertions flip back to the rebuild values with the v212 supersession recorded inline (its file header carries the supersession paragraph), and V207Test's rebuildDecisionSettleAndLandingRebuild + executorRoutingOverAFullCycle flip back likewise ("landing:rebuild"). Full suite: 805 run / 12 failures = the v211 baseline set, name for name; ZERO new failures. The expected post-fix log signature: `execute via=landing` -> `birth via=geometry` (the new window at the Mini rect, the apply carrying gravity 51 with the edge-true explicit X, NOT gravity 53) -> `capsule-witness at=branch` from the NEW window with a PRESENT content rect -> `capsule-witness at=presented` (the old window's removal) — the content rect continuous across the beat. Installs straight over v211. DEVICE-UNPROVEN — §72 is the acceptance test.

## 0.211.0 (217)
- THE COLLAPSE FIX (capsule-collapse-vanish trace 2026-12-26, answering Barney's slowed v210 clip of the overlay collapse, and his 13:40 re-attribution: the v210 tap/expansion was fine — the "jump" he had been reporting IS the collapse journey). The clip, frame-measured: the expanded stack squashes smoothly for ~43 frames, then in ONE frame the entire squashed stack vanishes, the capsule is absent ~3-4 frames, and the mini re-appears above its rest place and drops/settles into it over ~5 frames. The trace convicted the executor, not the motion: the shared retract squash runs in the full-screen sheet window (the home motion, shared code), and the landing gate + Morph settle release the shrink only after the minimised branch has landed — but the shrink itself executed through the v207 REBUILD executor: buildWindow births a brand-new window at the exact Mini rect and rebuildWindowForGeometry removes the sheet window — the only surface presenting pixels — in the same host beat, before the new window has presented a single frame. The vanish is the removeView; the absent frames are the fresh composition's first-frame latency; the drop-in is a first-frames property of the re-birth (both in-composition candidates — appear replay, raised birth anchor — refuted in code; home, which never re-births, has no drop). The kind path never passes through Hidden; the presentation passes through nothing, which is worse.
- C1 (the whole build): capsuleGeometryNeedsRebuild's settle-class vias (settle / landing / touch-end) now return FALSE for the Expanded -> Mini kind change, so executeGeometry shrinks the surviving sheet window IN PLACE via syncWindowParams to the exact Mini rect. The composition that ran the squash — whose minimised branch has already landed at the pill's bounds — simply becomes the Mini window's content: no birth, no removal, no gap, nothing for a drop to attach to. Why in-place is safe here when v207 S1 convicted in-place geometry changes as platform-frame-animated slides: the convicted cases moved the pill's own rect; here the pill's screen rect is INVARIANT across the resize by the v199 A design (in the sheet it sits on the anchor line — padding = anchor, window y = 0; at the Mini rect, padding = slack, window y = anchor - slack), so the resize discards only transparent area around an unmoving pill. Settle ownership and the landing gate are untouched — the shrink still waits for morph + landing; only its executor changes. Same-kind settle rebuilds (anchor steps, miniW steps at Mini, the Pancake settle) KEEP the rebuild executor — they are not this journey and are not re-litigated. Every other routing in the table is exactly v210's. C2 (present-before-remove rebuild) is scoped in the trace and held in RESERVE — built only if C1 smears on device.
- F2 (the expansion-side fusion from capsule-jump-presentation-2026-12-26.md) is EXPLICITLY EXCLUDED: the trace's Q4 shows the two paths share no function, beat or state, and Barney's re-attribution cleared the expansion. It remains scoped and waiting in its own trace if the expansion ever earns a device verdict.
- Tests (executing rule): V211Test (6 cases) pins the routing table BY EXECUTION — (Expanded -> Mini x {settle, landing, touch-end}) false post-fix; (Expanded -> Mini x refresh) false unchanged; same-kind settle rebuilds (Mini anchor step, Mini miniW step, Pancake settle) true preserved; the reverse kind change on a settle beat true unchanged; replying and Hidden false unchanged; raise/rebuild false — and executes the V205Test-style applier journey (grow in the flip beat, shrink held through the wrong settle, Morph settle, landing frame -> exactly one command) plus the presented-first settle-released variant, asserting the executor routing ON each journey's one shrink command. PIN MAINTENANCE, disclosed: V207Test's rebuildDecisionSettleAndLandingRebuild flips its three Expanded -> Mini assertions to the post-C1 values and executorRoutingOverAFullCycle's expectation becomes "landing:in-place" — the property those pins guarded (the routing table) is the thing C1 deliberately changes; both files now state the new routing with the reason recorded inline. Full suite: 793 run / 12 failures = the re-measured v210 baseline set, name for name; ZERO new failures. The expected post-fix log signature: the collapse's via=landing/settle execute line is followed by ONE in-place apply line (overlayGeometryDiagLine, sheet dims -> exact Mini rect), NO birth line via=geometry, rail/plan continuous, target == applied at Mini — a post-fix birth line on this journey means C1 did not take effect. Installs straight over v210.

## 0.210.0 (216)
- THE TAP-TIME STEP FIX (capsule-v209-jump trace 2026-12-26, answering Barney 26 Dec 11:10 on v209: "Still see a jump" — §65 FAILED on motion; his cut clip of the tap moment, measured at 30fps with pixel diffs, isolated it: the pill's outer box is identical in every frame (x 781-1062, y 144-243), the window never moves, and in ONE frame at the tap nearly the whole pill INTERIOR re-lays out — icons re-space, the "+5" gains its disc. The step is IN THE MINI, AT TAP TIME, before the sheet morph.) The trace convicted the latency asymmetry in code: v209 unified the mini's WIDTH onto the host's published plan but deliberately left the branch deriving WHAT it renders (shown pair + counts via capsuleCanonicalOrder over selectedKey/lastLiveKey/lastNormalKey, MainActivity.kt mini branch) LIVE from IslandState — and the tap itself writes exactly those keys (tapMinimised, Island.kt), with ZERO beats of latency, while the morph starts only after the asynchronous host beat (notifyChanged -> scope.launch -> refresh -> applyTarget -> recomposition -> LaunchedEffect -> morphTarget). At least one presented frame therefore shows the at-rest mini wearing the post-tap arrangement before the morph's first frame exists. Home is immune because it reads mode==Expanded in composition: writes + expanded land in one recomposition and the new arrangement's first drawn frame is the morph's first frame. It is a latency/consumption-timing fault, NOT a driver fault — the morph driver, specs and home are untouched. Three sections (S1-S3) plus Addendum A; the trace is explicit that S1 without S2 leaves the Q3 republication armed behind the tap beat, so they ship together or not at all.
- S1 — Publish the content with the geometry. CapsuleMiniPlan gains shownKeys (the shown events' keys, in render order) from the same snapshot its width already comes from. The host's derivation is extracted as the pure capsuleMiniPlanForEvents(events, selectedKey, lastLiveKey, lastNormalKey, fontScale, screenWidthDp) (Island.kt) — canonical order, shown pair, exact badge counts, timer text, shown keys — and IslandOverlay.deriveMiniPlan() now only reads live state into its arguments and delegates. The publication becomes the pure CapsuleMiniPlanPublication core (publish per applyTarget beat; current() derives once only when no beat has published yet); publishMiniPlan()/currentMiniPlan() delegate to it, so the executing tests drive the host's own publish/consume timing. The overlay mini branch renders WHAT from the consumed plan exactly as it already renders HOW WIDE: the plan's keys resolve against the live event list (icons and the call timer stay the current objects; only the selection and counts are the plan's), with the live derivation as fallback for the frame where a plan's keys no longer resolve (its events dismissed inside the beat — the next beat republishes). Republication still happens only in refresh beats — the same beat that flips overlayTarget — restoring home's fusion: the tap's writes cannot reach the branch before the flip beat, whose composition engages the morph. At-rest traffic updates still reach the mini in their own refresh beat exactly as today (guarded by an executing test against over-freezing). Home passes no plan and its path is byte-identical in effect — the home path is not touched.
- S2 — Latch at morph start. NEW pure CapsuleMiniOutgoingLatch (Island.kt): driven from the morph transition's own edges in SideIsland (LaunchedEffect on targetState/isRunning, overlay-only in effect — it is fed and read only when a host plan is present). While an expansion flight runs, the FIRST plan captured for the flight is held for the mini branch — the SizeTransform's initial-size (outgoing) content — so a mid-morph republication (badge/selection change crossing the ~260ms window) cannot re-render or re-measure the outgoing branch or re-base the running size animation (the trace's Q3 hazard: v209's absorb stopped the WINDOW reacting but never gated the publication or the branch). The latch releases at morph settle (and on a mid-flight flip back to minimised, where the mini becomes the incoming branch and must converge on the current plan); the settled state consumes the then-current plan. The incoming (expanded) branch still renders live state, as it should.
- S3 — Witness completeness. overlayMiniWidthDerivationDiagLine gains keys=[...] (the plan's shown keys) beside the existing shown/total and badge counts — closing the "which app" naming gap both the v208 and v209 traces hit. In executeGeometry the line now also fires on a CONTENT-only step (shown keys changed under an unchanged width — the same-width swap the v209 trace §5 named) beside an execute, tracked against the last witnessed keys; logging only, the geometry path untouched. Absorbed steps that execute nothing still log nothing (the v209 S2b signal is unchanged). Overlay-only, read from the published plan only.
- S4 — Tests (V210Test, 10 cases). EXECUTING (the pure cores the host/branch actually delegate to): the plan carries the shown content (keys/counts/totals over the trace's tap fixture — two notifications from app A, one from app B; pre-tap selection on a1 derives [a1,b1]/[2,1]; the tap-style write derives [b1,a1]/[1,2], the pair-swap step as a pure derivation; the snapshot function agrees with capsuleMiniPlanFor over the same inputs; the empty-events intent plan carries no keys); (a) the convicted invariant — publish the pre-tap plan, land the tap's writes between beats, and the consumed content does NOT move (current() with a throwing derive proves no re-derivation over a publication) until the refresh beat republishes, when it moves whole; (c) the over-freezing guard — traffic (a third A notification) updates the consumed counts in its own beat, not before; the publication's first-birth derive-once shape; (b) the latch — mid-flight republication leaves the consumed plan at the flight's first capture (a repeated in-flight call cannot replace it), settle releases and the settled state consumes the then-current plan, a mid-flight flip to minimised releases, a born-expanded composition never latches; the S3 line names the keys. STRUCTURAL PINS, LABELLED AS PINS (host = Service, branch = composable; the v208/v209 precedent): the host derives through capsuleMiniPlanForEvents and delegates its store to the publication core (the bare publishedMiniPlan field is gone); the branch feeds the latch from the transition's edges, reads consumed(it), and renders SharedMiniBubble(branchShown, counts = branchCounts); home's LauncherCapsule passes no plan. Two V209Test pin literals follow the consumption point (hostMiniPlan?.layout / ?.bubbleWidthDp -> consumedMiniPlan?...) — the property they guard (the branch consumes the plan when present) is unchanged; recorded in HANDOVER.md. The wiring's executing test is the device pass (§69).
- ADDENDUM A — The pill body takes the tap (capsule-mini-touchregion trace 2026-12-26 §5 S1, Barney 26 Dec 11:23: taps land only exactly on the icons). CONVICTED by the trace: SharedMiniBubble's black surface had NO tap handler at all — the only targets were the per-event icon rows (~26x26dp each); the padding bands, the inter-icon gaps and the "+N" overflow text (a bare Text) were dead — about 33% of Barney's current pill live, identically on home and overlay (the same shared component). Fix: a container-level combinedClickable on the bubble surface (MainActivity.kt SharedMiniBubble) with onClick = IslandState.tapMinimised(first.key) — the displayed event's key, the same key capsuleSwipe already uses as its eventKey. NO container long-press (long-press keeps its per-event dismiss meaning on the rows). Per-icon meanings are preserved by nested-clickable hit order: a tap on an icon row still hits that row's own handler (expand selecting that event; long-press dismisses it); the container catches everything else inside the black shape. Pairing with capsuleSwipe is the rows' own pairing one level up (the swipe detector consumes nothing before a swipe fires; drag slop cancels clickables) — swipe-to-pancake untouched. A11y per the trace's guidance: the container gets no role and no label of its own and the rows' labelled buttons are untouched (flagged in HANDOVER.md). No visual layout, geometry, plan or morph code changes. Tests: a LABELLED structural pin in V210Test (pinPillBodyTapTarget — the surface segment carries the container clickable with first.key and no onLongClick); tapMinimised itself is already covered by V105CapsuleTest/V202ItemTTest and is not duplicated. Device acceptance folded into §69.
- CURRENT_VERSION_CODE 215 -> 216. Full suite (manual JUnitCore): counts in HANDOVER.md (Gates). Cert b0421d87…25abc (verified on the shipped artefacts at build time — see HANDOVER). Installs straight over v209. DEVICE-UNPROVEN — §69 is the acceptance test (film tapping the pill over any app: the pill's interior must NOT step before the morph's first frame — no re-spacing, no disc appearing at tap time; the first visible change IS the expansion; expansion/retract otherwise as v209; a notification landing mid-expansion must cause no clip-edge correction; and tapping the pill's BODY — between the icons, on the padding, on the +N overflow — expands the capsule, on home and overlay alike).

## 0.209.0 (215)
- THE EXPANSION JUMP FIX (capsule-expand-jump trace 2026-12-26, answering Barney 26 Dec 06:52 on v208: "Still has that jump"; the slide device-confirmed FIXED by v208). The trace exonerated the window side twice (code + the §63 paste: target == applied throughout, no birth inside the flip beat) and convicted the minimised width: miniW was derived independently at multiple call sites from live state (host latch IslandOverlay.kt geometryKey, host composition parameter, the composition's OWN derivation inside SideIsland's mini branch), the morph measures its start size from the composition's re-derivation, and the value was unstable at the source — a shown app's notification count crossing 1<->2 toggles its count badge in the width maths, worth exactly 10.56dp at fontScale 1.08 (the log's 113.12 <-> 123.68, decomposed to the digit in the trace §2.2). When derivation #3 landed on the other stable value, the reveal started 10.56dp too narrow with its clip's left edge displaced right, and the tween corrected — the filmed jump. Four sections; HOME FROZEN throughout (S1 adds an optional input home does not pass; home's in-composition derivation, squash and morph are byte-identical in behaviour, pinned in V209Test).
- S1 — One derivation, one owner. NEW pure CapsuleMiniPlan (Island.kt): the whole output of one derivation — the MiniCapsuleLayout (container width + showOverflow/showBadges), the bubble width judged with the layout's own drop decisions, and the derivation's inputs recorded for the witness. NEW pure capsuleMiniPlanFor(snapshot) computes it (wrapping the settled miniCapsuleLayout/miniBubbleWidthDp maths, not forking it). The host's deriveMiniPlan() reads live state into the snapshot ONCE (canonical order, shown pair, exact badge counts via miniShownBadgeCounts, live timer text, the service configuration's fontScale, actualSurfaceDp cap — the two latent divergences the trace named, LocalDensity fontScale and the physical-surface cap inside the composition, close by construction); publishMiniPlan() stores it in the publishedMiniPlan field and geometryKey calls it once per applyTarget beat. Every overlay consumer reads the publication: the latch (geometryKey), exactRectParams, applyCapsuleExclusion, and the composition — CapsuleSurface/CapsuleRoot/SideIsland gain the optional hostMiniPlan parameter (default null; home passes nothing) and SideIsland's mini branch takes railDp, showOverflow/showBadges and the wide-judging bubble width from the plan when present, deriving only WHAT it renders (shown events/counts) live. The bare-width miniContainerDp() is DELETED (its four call sites converted). Acceptance: at the flip, the morph's start size and the window's latch are the same number because they are the same object.
- S2 — Stability + absorb for miniW (MotionEngine.kt). NEW pure capsuleMiniWidthOnlyDiff + capsuleStabilityClassDiff (the v207 scalar class OR miniW-only; a change in both is in neither — a real event) + capsuleKindConsumesMiniWidth (capsuleExactWindowDimsDp reads miniWidthDp for Mini ONLY — Pancake fixed 36dp, Expanded the expanded width, Hidden 1x1). (a) The applier's stability counter and its tryApply gate now key on the stability class: a miniW-only step at Mini waits for its second consecutive identical derivation exactly as a scalar step does (the config-change bypass covers it too); kind changes in the same beat derive fresh and are never delayed (the gate lives in the same-kind branch, as v207's did). (b) ABSORB: in onTarget, a miniW-only step at a non-consuming kind (Pancake/Expanded/Hidden) advances the applier's applied latch with NO window operation — pre-v209 each at-rest badge flap rebuilt the Pancake window with identical params (the log's 06:52:15 / 06:53:43 / 06:54:03 births), and at Expanded it re-birthed the sheet mid-episode (the trace's hazard S-H). Absorb asks no stability first (the two-sighting rule protects window operations; where none can result the latch tracks the derivation, and a kind change always derives fresh, so an absorbed flap can never reach a window) and never fires under a touch stream: a latch held by a stream flushes whole at stream end (the v205 contract). One scoped exception in the gate, documented at the site: a miniW-only latch held by a touch stream flushes at touch-end on one sighting (V205Test's repost-storm case pins that flush with a miniW-carrying latch); scalar-only keeps the v207 gate at every via, touch-end included. Applier beats otherwise unchanged.
- S3 — Witnesses (DiagLog.kt + hosts). NEW pure overlayMiniWidthDerivationDiagLine(plan): executeGeometry writes it beside the v208 execute line whenever an executed command's miniW differs from the last executed latch's — the plan's full input set (shown/total, badge counts, call/media, timer text, fontScale) and outputs, so the next width step in a log is attributable on its face (the v208 log recorded the widths but never their inputs; the badge term was convicted by arithmetic after the fact). NEW pure capsuleMiniBranchRailDiagLine(rail, planWidth, target): SideIsland's mini branch logs it at each morph transition start (target flip), overlay only (it logs only when a host plan is present) — the rail the branch consumed beside the plan's published width, the pair the trace §4 could not settle for the jump frame. Neither witness derives, decides or rides the geometry path.
- S4 — Tests (V209Test, 16 cases). EXECUTING: the badge-arithmetic fixtures (the trace's two logged states as inputs — fontScale 1.08, shown 2, total 3, badges [1,1] -> container 113.12 / bubble 101.12; [2,1] -> 123.68 / 111.68; delta exactly 10.56); single-derivation agreement (the plan is a pure function of one snapshot — two calls agree, latch and branch projections are fields of the same returned object, the plan wraps miniCapsuleLayout/miniBubbleWidthDp rather than forking them, a badge flip between snapshots moves the plan whole); the predicate shapes; applier behaviour (A->B->A at Mini issues nothing, A->B->B issues exactly one at the second B — which also pins Mini NON-ABSORB; a kind change carrying a fresh width is never delayed by a pending width sighting; the config bypass covers miniW; absorb at Pancake/Expanded/Hidden issues nothing ever and the latch's advance is proven behaviourally by a scalar probe measured against the absorbed latch; the retract after an absorb still waits for its settle; both touch-end carve-outs). STRUCTURAL PINS, LABELLED AS PINS (the host is a Service and the branch a composable — neither executes in this harness, the v208 precedent): miniContainerDp is deleted, geometryKey publishes, exactRectParams/applyCapsuleExclusion read the publication, the surface call passes the one read as both width and plan, home's LauncherCapsule passes no plan, the branch consumes it when present. The wiring's executing test is the device pass (§65).
- CURRENT_VERSION_CODE 214 -> 215. Full suite (manual JUnitCore): counts in HANDOVER.md (Gates). Cert b0421d87…25abc (verified on the shipped APK at build time — see HANDOVER). Installs straight over v208. DEVICE-UNPROVEN — §65 is the acceptance test (the §63 side-by-side repeated: dwell -> pancake ONE squash, no slide, NO JUMP; the expansion over My Files repeated several times, watching for any first-frame offset; the shared DiagLog shows the derivation inputs on width steps, the branch rail lines agreeing with the plan, and NO pancake rebuilds on width-only flaps).

## 0.208.0 (214)
- THE SLIDE-DOWN FIX (capsule-slide-down trace 2026-12-26, answering Barney 26 Dec 06:12 on v207: "It is much much much better, the capsule now does not fly but it still just very quickly slides down from the top in place"; flying device-confirmed FIXED by v207). Two sections; HOME FROZEN throughout (home's capsule is a composable in the activity window — no window params exist for it, so this build cannot and does not touch home behaviour; pinned in V208Test).
- S1 — windowAnimations = 0 in the two birth params constructors (trace §1, CONVICTED). v207 S1 made every settle/landing a window BIRTH (rebuild-instead-of-resize), and every birth funnels through buildWindow -> visualWindowParams -> exactly two LayoutParams constructors — sheetWindowParams (the Expanded sheet) and exactRectParams (every other kind; visualWindowParams AND touchProxyParams both derive from it). Neither set windowAnimations, so the platform's default enter animation played on every born window; on a top-anchored (gravity TOP|dock-side) window that presents as a quick slide DOWN, in place, with no horizontal travel — Barney's sentence word for word. Every app-side motion at a settle birth is provably suppressed (suppressAppear at rebuild births; the squash/morph drivers have already settled when the executor fires), so the window's own animation was the only channel left. The fix mirrors Taskbar.kt's v106 zero exactly ("no window animation on add/remove either, so the dock never squashes or slides when the Library opens beside it" — the same TYPE_APPLICATION_OVERLAY window type, device-proven) with the lesson recorded at both sites. NOT touched, per the trace §1.7: syncWindowParams (a relayout never consumes the field — adding it to the copy list would be dead weight), the applier, the geometry executors, the squash/morph specs. TESTS: the params constructors are Android-framework constructions on a Service — the harness's stub android.jar throws RuntimeException("Stub!") from the LayoutParams constructor itself (probed on this build: a scratch JVM test constructing a real LayoutParams fails in ViewGroup$LayoutParams.<init>), so no JVM test can execute the constructors; per the trace §1.7 the honest executing test is the DEVICE PASS (§63), backed here by structural pins in V208Test (labelled as pins, the v207 S6 precedent): both constructors set the field, every birth via (build / raise / rebuild / geometry) routes through buildWindow -> visualWindowParams -> the two constructors, touchProxyParams delegates to exactRectParams, syncWindowParams does NOT carry the field, and Island.kt / MainActivity.kt contain no windowAnimations (home has no window to animate).
- S2 — the execute line (trace §2.3 settling evidence, folded). NEW pure overlayGeometryExecuteDiagLine + capsuleGeometryKeyDelta (DiagLog.kt): executeGeometry now writes ONE line for EVERY executed applier command, BEFORE the executor branch, so rebuild-executed commands are recorded too — pre-v208 only the in-place branch left an apply line (inside syncWindowParams), and a rebuild command's only trace was its birth line, which carries no key: two distinct commands read as one desynced command in the §59 log (a birth 7.3 s after "its" apply; a born width disagreeing with an earlier apply line). The line carries via + the old->new key delta (only the fields that differ, in latch order; "first" for a host's first command; "none" when the latch is unchanged) + phase + the visual view's visibility in the same beat (the trace §3 settling evidence for the Hidden->Mini->Hidden tail: phase/visibility were not in the log). NO behaviour change — the line is written before the branch and feeds no decision. V208Test executes the builder: the delta names each latch field alone and combined, first/none renderings, phase + visibility on the line.
- CURRENT_VERSION_CODE 213 -> 214. Full suite (manual JUnitCore): counts in HANDOVER.md (Gates). Cert b0421d87…25abc (verified on the shipped APK at build time — see HANDOVER). Installs straight over v207. DEVICE-UNPROVEN — §63 is the acceptance test (§59's side-by-side repeated: dwell -> pancake must now read as ONE squash with NO slide; summon over an app; the shared DiagLog shows the new execute lines with their key deltas).

## 0.207.0 (213)
- THE FLYING CAPSULE + DOUBLE BOUNCE BUILD (capsule-flying-bounce trace 2026-12-26, answering Barney 26 Dec 01:05: "My annoyance is the flying capsule and the double bounce on the pancake"; §54's geometry log had already exonerated the geometry layer — every apply landed at sanctioned beats with target == applied — and the trace convicted the PRESENTATION layer below it). Sections S1–S6 + folded addendum S7, each with executing tests in V207Test (22 cases); HOME FROZEN throughout (home's squash, no-op settle and window behaviour byte-identical; source-pinned in V207Test).
- S1 — Rebuild-instead-of-resize (trace §1.1/§2.2). The platform frame-animates every in-place updateViewLayout geometry change into a slide/squash: at the settle it chained a SECOND squash-shaped motion after the in-window squash tween (the double bounce — home runs the identical squash with a no-op settle and a window that never moves: one motion, the gold baseline), and at driver-less anchor/side/surface steps it read as the capsule FLYING. The Taskbar already knew this (Taskbar.kt:207-213) and rebuilds its window fresh; the capsule host never adopted it. NEW pure capsuleGeometryNeedsRebuild(oldKey, newKey, via) routes the EXECUTION of each applier command — the applier's decisions and beats are untouched: REBUILD for driver-earned arrivals (settle / landing / touch-end flush — the composition already presents the final state, so the window must arrive there, not travel) and for same-kind latch steps (anchor, side, surface, mini-width, undo — no driver will ever cover them); IN-PLACE for flip-beat kind changes (the morph / reverse squash / appear plays inside the grown window and covers the growth — a window born in that beat would compose the target state directly and the driver would never run), for same-kind sheet-span flips (the sheet's own in-window presentation, v199/v204), for anything touching the reply span (the visual window is the IME target there), for via raise/rebuild (never two births in one beat) and for Hidden (nothing presented). Host: executeGeometry tracks lastExecutedKey (every applier command funnels through it) and NEW rebuildWindowForGeometry builds the window fresh at the applier's applied geometry (buildWindow births there; new-before-old removal, the raiseAboveTaskbar order; NO alpha-hide — at the beats served, both windows present the identical settled state) with suppressAppear set; a failed birth restores the live windows and falls back to the in-place sync, so a command is never dropped. V207Test executes the decision matrix (every kind pair × via class × latch change) and the routing over a real applier expand→retract cycle (grow in-place, landing rebuild).
- S2 — Latch acceptance as a pure core (trace §1.3). The layout listener latched whatever getLocationOnScreen returned on EVERY layout of a real-size window — no transition guard — so during a fold/rotate a transient placement latched as the dock edge and explicit-X mode pinned the pancake to the wrong edge, self-confirming, until a config callback or hide/crossing cycle broke the loop (the §54 log's ~2s left-edge parking). NEW pure capsuleDockEdgeLatchAccepted(widthPx, appliedKind, dimsStale, postureEpochChanged, islandLeftStable, locationXPx, viewWidthPx, surfaceWidthPx): rejects a non-presented kind (Hidden), stale dims, an advanced posture epoch, a side reading that disagrees with the previous layout's, and any rect not fully on the current surface. The listener feeds it the applier's applied kind, the stale flag, and seen-witnesses (latchSeenPostureEpoch / latchSeenIslandLeft, updated on every reading of the visual view, accepted or not); a rejected write changes nothing (gravity placement — the v150-proven fallback — until a settled layout accepts). Lifecycle fix in the same wiring: windowDimsStale was consumed ONLY inside fixedWindowDimsPx (the sheet path), so on the exact-rect kinds it could outlive its transition and starve the guard; NEW relatchDimsIfStale consumes it after a window birth and after an in-place application — the two moments the window provably sits on the current surface (the v151 promise, kept on all paths now).
- S3 — Stability hysteresis (trace §1.3). The scalar latch inputs (anchorPx, surfaceWDp/HDp, islandLeft) were re-read on every refresh with no stability requirement, so a one-beat transient reading applied as a window jump, then applied back. NEW pure capsuleScalarOnlyDiff + an applier counter: a same-kind change differing ONLY in scalars applies at the SECOND consecutive derivation of the identical latch (a flap's second derivation is the settled latch == applied: nothing is ever issued); noteConfigurationChange (wired from the service's onConfigurationChanged) bypasses the counter for the next command — a real surface change is evidence, not a flap. Kind/sheet/reply/undo changes are not scalars and keep the v205 beats byte-identical (V207Test pins the v205 grow/settle sequence unchanged, the flap sequence issuing zero commands, and the real step applying exactly once at its second derivation).
- S4 — Crossing guard extended to phase 0 (trace §1.2). The v44 guard rewrote only a computed phase 1; the phase-0 branch of overlayCapsulePhase still read raw launcherForeground, so inside the guard window a foreground-true refresh derived Hidden while the level-triggered derivation a beat later derived Pancake — the §54 log's apply-then-hide 34–47ms later (the crossing flicker). overlayCapsulePhase / overlayCapsuleTarget gain a LAST, defaulted crossingGuardActive parameter: while the guard (overlayReFullSuppressed over leaveLauncherAtMs) is active, the hide is suppressed and the derivation falls through to Pancake (the crossing already zeroed showUntilMs); the window's own visibility gate still GONEs the view over home, so a genuine quick return home shows nothing — only the geometry no longer collapses and re-grows. refresh() computes the guard once and feeds both the derivation and the unchanged phase-1 block. !hasEvents still hides at once. V207Test executes the filmed sequence (edge-cross → foreground-true refresh → Pancake, never Hidden) and the guard-expired home hide.
- S5 — Dwell witness, INSTRUMENTATION ONLY (trace §2.3). The §54 log's ~70s Mini dwell stays UNCONVICTED — IslandState legitimately re-writes overlayShowUntilMs from pop-up paths, so a busy shade can hold Mini in 3s steps leaving no geometry trace. CapsuleDwellArbiter.arm() now records a DwellArmReport (ARMED / REPLACED / UNCHANGED + deadline + target) WITHOUT changing its signature, return or behaviour; the host's armDwell logs capsuleDwellArmDiagLine on ARMED/REPLACED (source: autoMinimise for the Expanded dwell, overlayShowUntil otherwise). IslandState's replacement sites hold no Context, so replacements surface as REPLACED reports at the next refresh's armDwell — the same evidence, one beat later. V207Test executes the arbiter sequence (arm → unchanged re-arm → REPLACED → due exactly once) — the replacement, not a re-arm, is what a fresh deadline produces.
- S6 — DiagLog completeness (trace §3). overlayGeometryDiagLine gains gravity, islandLeft, latchedEdgePx, stale, postureEpoch (V204Test's call re-pointed; its contains() assertions stand). NEW overlayGeometryBirthDiagLine: buildWindow logs every birth (via build / raise / rebuild / geometry) with the params it was born with — births never passed through the logged apply path, yet a birth's params become the next apply's "from" (the §54 phantom 1878,6). NEW capsuleLatchDiagLine on ACCEPTED latch writes only (rejections leave no line — their absence after a transition is the signal). syncWindowParams' silent catch now logs an "overlay-geometry updateViewLayout FAILED via=… error=…" line (the catch stays; the silence goes — a failed update left the params object holding values the window never took, the other phantom-position channel).
- S7 — ADDENDUM, folded per the consolidation rule (evidence: audits/taskbar-library-alignment-2026-12-25.md; integrated cleanly, no escape hatch needed). Finding A: the rail window's band and the composition's frame pad derived the recorded home frame under two different predicates (window: EXACT screen-dims match; composition: tolerant dockSurfaceMatches) — a within-tolerance-not-exact recording sized the band from the system-bar fallback while the composition padded from the recording, and the platform clipped the dock icons' tops in a straight line at the Library sheet's edge. NEW pure taskbarRecordedFramePadDp is now THE decision both consumers take (bottomFramePadDp delegates; the composition's recorded branch already reads the same predicate + values); V207Test pins the audit's case (within-tolerance-not-exact → recorded pad → band contains the composition frame). Finding C: libraryRetractBottomInsetDp("bottom") 80dp → 46dp (38 + LIBRARY_FRAME_GAP_DP) — the reserve now matches the retract handle pill's real seat (bottom pad 10 + height 28 = top at 38) plus the frame gap, instead of clearing a 56dp touch strip whose upper part is transparent: ~34dp of dead sheet between grid and handle removed on every open; side docks unchanged (34). The MainActivity fitted-tile formula reads the same bottomInsetDp parameter and follows automatically. Deliberate re-points with tombstones: V112Test (80 → 46) and V105LibraryTest (the > 56 premise → == 46).
- CURRENT_VERSION_CODE 212 -> 213. Full suite (manual JUnitCore): counts in HANDOVER.md (Gates). Cert b0421d87…25abc (verified on the shipped APK at build time — see HANDOVER). Installs straight over v206. DEVICE-UNPROVEN — §59 is the acceptance test (§50-style side-by-side: dwell → pancake reads as ONE squash; summon over WhatsApp/My Files; fold posture change with no cross-screen flight and no wrong-edge parking; crossing flicker check; dwell witness lines present in the shared log).

## 0.206.0 (212)
- ONE surgical addition (Barney 25 Dec 23:52–23:54: "Where is diagnostics?" — the v205 geometry log existed but had no door: the old Settings diagnostics page was removed in v125 and the only share path was the safe-mode screen's "Share crash log", which appears only after a crash; then "get to work again we need it to be done perfectly"). Settings › About & access gains a "Share diagnostics" leaf (after Version): one explanatory line + a button that shares the DiagLog tail through the standard Android chooser. The shared text is composed by NEW pure diagnosticsShareText (DiagLog.kt) in the SAME shape as the safe screen's share — intro standing in for the crash report, then "\n\n--- Diagnostics (v204) ---\n" + DiagLog.recent, "(no entries)" when blank. The tap handler is never-throw, per DiagLog's own contract (diagnostics must not be able to take the host down). Tree/search parity: the leaf in SettingsTree.kt (glyph "about", plain-sentence subtitle), resolveSettingsPath("diagnostics"), one settingsControlIndex entry; the five new tr() strings carry HU + the full dictionary columns like every other row. NOTHING else changes: HOME FROZEN, capsule/overlay code untouched (no Island.kt / IslandOverlay.kt / MotionEngine.kt / CapsuleSurface.kt edits), and the on-device log is NOT cleared or reset — v206 installs over v205 and the 25 Dec ~23:49 geometry entries persist in filesDir as the §54 evidence. Tests: V206Test (7 cases) executes the shipped composition (verbatim tail, blank-tail "(no entries)") and the tree/path/index wiring, plus source pins for the Android-bound chooser path and a no-log-clearing pin. ONE deliberate test surgery: V125Test's diagnosticsLeafRemoved is re-pointed (renamed diagnosticsLeafRemovedInV125RestoredShareOnlyInV206, tombstone in place) — v125's removal stood until this build restored a narrow share-only leaf at Barney's explicit direction; the method now pins the restored state. Full suite 729 run / 12 failures = the v205 baseline set exactly, zero new. CURRENT_VERSION_CODE 211 -> 212. Cert b0421d87…25abc verified on the shipped APK (identical to v205); direct install-over v205. DEVICE-UNPROVEN — §54 is the acceptance test (share the log; the 23:49 entries decide the app-layer vs below-app-layer fork).

## 0.205.0 (211)
- THE OVERLAY REWRITE (Barney 19:44: "Don't patch, rewrite it right — sample the launcher"; all six steps in one build, sectioned; design: workspace/ecosystem/capsule-overlay-rewrite-design-2026-12-25.md). The diagnosis the design proved: the composition was ALREADY shared since v148 (one CapsuleRoot, one SideIsland, one morph, one retract intercept, one footer) — every overlay fault lived in the overlay HOST's parallel driver stack (a stored phase shadow, the CapsuleMotionMachine, a ~200-line refresh() re-derivation, a settle protocol, a ~1,000-line geometry stack, a permanent touch-proxy window). The rewrite deletes the parallel stack and drives the shared surface through one host contract. HOME IS FROZEN at every step (its call site gains only the wrapper, with the no-op outputs it always had); the notification data path is untouched at every step. Six sections, one commit each, each with its own executing tests in V205Test (plus re-pointed suites named per section). DEVICE-UNPROVEN — §50 is the acceptance test (build-stamp confirmation FIRST, then the 9-step side-by-side with the geometry-log reading).
- Step 0 — name the surface. NEW CapsuleSurface (CapsuleSurface.kt): the one shared capsule surface behind the host contract (design §2.2). It wraps CapsuleRoot (byte-identical) and owns the settle conversion both hosts hand-rolled at their call sites — Squash passes through from CapsuleRoot's onSettled; the Morph settle is derived once, inside the surface, from the morph-running falling edge — plus a NON-CONSUMING Initial-pass pointer observer feeding the new onTouchStreamActive output (sees every down/up, consumes nothing; the stream the surface receives is bit-identical). Home and the overlay service both compose CapsuleSurface; the service's morphWasRunning bookkeeping is deleted (it lives in the surface's remember now). CapsuleRoot has exactly ONE call site in the tree (inside the surface), pinned structurally in V205Test.
- Step 1 — kill the phase shadow. The overlay host kept THREE stored shadows of IslandState.mode (the phase int + two composition mirrors); now it stores ONE: overlayTarget (CapsuleWindowKind), derived by the pure overlayCapsuleTarget / capsuleWindowKindForPhase (Island.kt, composed over the untouched overlayCapsulePhase policy core). The composition reads the target directly; the legacy phase Int survives only as a computed getter (capsuleKindLegacyPhase) for the Int consumers (exclusion rects, dwell arm, outside-touch rule) — computed on the spot, never stored, round-trip pinned. V205Test: derivation semantics over the policy grid + round-trip + shadow-gone pins.
- Step 2 — extract the window applier. NEW CapsuleWindowApplier (MotionEngine.kt): the host's ONLY path to window geometry. Geometry is a pure function of the host latch (CapsuleGeometryKey: target kind + sheet span + replying + the scalar readings the params builders consume — mini width, anchor, surface, undo, dock side — computed and consumed in the same beat). Rules: growth applies in the flip beat (window full-size BEFORE the morph's first frame); a shrink is held for its owning settle (capsuleSettleAcceptedForKind — the v188 ownership table re-homed onto kinds); the Expanded→Mini shrink additionally waits for the LANDING (the v203 CapsuleLandingGate, moved inside the applier and promoted to its defining rule); NO application while a touch stream is active — a demanded application is held and flushed at stream end only if earned (this closes the Part B flap channel: a notification repost re-deriving geometry mid-drag can no longer reach updateViewLayout under the finger); one accepted settle per episode, target change resets settle + gate (v188/v203 guards re-homed). setPhase is DELETED; applyTarget is the funnel (visibility/anchor/exclusion/dwell stay host duties, run every call as before); executeGeometry is the only syncWindowParams caller — wm.updateViewLayout occurs exactly once in the host. DiagLog extended per the design: EVERY applier application is now logged with its beat (via = refresh/summon/crossing/settle/landing/touch-end/raise/rebuild) as the parity checker. The machine remains this step for dwell only. V205Test applier sequence tests execute the real applier: exactly two applications per expand→retract cycle; a 50-beat repost storm during an active touch stream issues ZERO commands and flushes once at stream end; an unearned shrink never flushes; ownership; reply-span same-kind applies; episode reset. V204Test Section 2 re-pointed at the new line format + single-path pins.
- Step 3 — delete the machine. CapsuleMotionMachine, CapsuleMotionState, capsuleMotionState and the state-based capsuleSettleAccepted are DELETED — after their duties were re-homed (design §5): settle ownership → Step 2's table; the landing gate → inside the applier (Step 2); dwell → NEW CapsuleDwellArbiter, the machine's dwell half verbatim (same deadline+target re-arm returns the LIVE token so refreshes cannot postpone the dwell — v161; a real target change invalidates tokens from applyTarget; due fires exactly once). CapsuleSettleSource survives as the surface's settle vocabulary. armMachineDwell → armDwell(target). Tests re-pointed (intercept cases untouched): V188Test (ownership matrix on kinds + applier segments), V147Test one-driver script (applier + arbiter), V160Test (no-double-play/interrupt/reverse on the applier; dwell stale-epoch on the arbiter), V199Test sheet-span (the applied latch IS the sheet lifetime), V203Test's two machine cases (the REAL retract intercept still drives to completion; the applier holds/releases — resetClosesAStaleHold unchanged, the gate class survives inside the applier). V205Test: arbiter re-arm/invalidation pins + a structural pin that no main source declares or instantiates the machine.
- Step 4 — the touch proxy is reply-span only. The proxy window existed for the service's whole life (parked 1x1 since v203); now it exists ONLY while a reply is being typed: buildProxyWindow factors the v163/v110 listener unchanged, buildWindow creates it only when a window is born mid-reply, and NEW syncProxyPresence (called on every refresh — the onCreate reply collector routes every replyEditing flip through refresh) creates/removes it on the span's edges. Outside the span there is no proxy window at all; the touchable visual window takes every touch natively (the v203 arrangement, completed). touchProxyParams loses its parked branch (the span's params are the exact rect); capsuleProxyParked is deleted with the always-on proxy it described. All proxy consumers were already null-safe. Tests: V203Test's proxy case and V199Test's sheet-parking case re-pointed (predicate gone + lifecycle pins); V205Test step-4 pin. Honest limit: the window add/remove is Android-bound and does NOT execute in the harness — it is pinned by source; the executing stream proofs remain V203Test's tracker cases. Named behaviour note: creating the window at the reply span's start is the raise/rebuild pattern this host already uses mid-episode.
- Step 5 — bury the geometry stack. DELETED, each verified at zero production callers, tombstones in place: CapsuleWindowGeometry + capsuleWindowGeometryInitial/Step/RearmHold (the v142–v145 window driver), capsuleCalibrationAllowed, CAPSULE_WINDOW_HOLD_MS + capsuleWindowHoldActive, the duplicate capsuleWindowKind, capsuleOverlayWindowXPx + capsuleOverlayAnchorEdgePx (v147 explicit-X; gravity since v150), capsuleOverlayRootOffsetXPx, capsuleTouchableRectDp + capsuleRegionFieldName + capsuleFallbackWindowDimsDp (the v151/v152 reflective-region model), capsuleFixedRootWidthDp + capsuleFixedRootOffsetDp (v181/v185 fixed-strip root), CAPSULE_VISUAL_WINDOW_WIDTH_DP + capsuleVisualWindowWidthPx (v174 strip), capsuleProxyExpandedHeightDp (Island.kt). KEPT (live): capsuleExactWindowDimsDp, capsuleDisplaySizePx, capsulePhysicalSurfaceDp, capsuleOverlayGravity/DockEdgePx, capsuleLatchedDockEdgePx, capsuleExplicitXPx, capsuleVisualWindowSizePx + capsuleFixedWindowSizePx, the flags functions, capsuleForwardOffsetPx, capsuleOutsideTouchRetracts, capsuleWindowIsSheet, capsuleShowExpanded, capsuleWindowXPx (test-pinned arithmetic, named survivor). Test surgery mirrors the v202 Item G precedent: V144Test.kt deleted whole (its subject was the driver); dead-subject methods removed from V140/V142/V143/V145/V147/V149/V151/V152/V153/V156/V157/V165/V174/V181/V182/V185 with tombstone notes (live cases in those files stand); V141/V150 lost only their dead assertions, methods kept on live subjects. V205Test step-5 pin: no buried declaration exists in any main source + the survivors are present.
- Step 6 — close the stale-window gap. refresh() — the render-driving beat, every IslandState change — now checks windowsStale FIRST, before any target/geometry work, and rebuilds the windows in place (rebuildWindows) when the persisted built stamp differs from the installed build. Pre-v205 the check ran only inside onStartCommand / refreshNow's intent choice, so a surviving service that received no start command rendered the old build indefinitely — the stale pre-v204 window that poisoned the v204 overlay verdict (its two-For-now-cards segment). rebuildWindows persists the fresh stamp inside buildWindow, so the tooth fires once; its own closing refresh re-checks clean. V205Test step-6: the capsuleWindowsStale matrix (executed, pinned since v176/v179) + the placement pin (the rebuild itself is Android-bound).
- CURRENT_VERSION_CODE 210 -> 211. Full suite (manual JUnitCore): counts in HANDOVER.md (Gates). Installs straight over v204. DEVICE-UNPROVEN.

## 0.204.0 (210)
- Section 1 — the For now footer is ONE card (capsule-fornow-scroll diagnosis Part A, convicted; Barney 18:41–18:44). The notification card's internal scroll-through is a discrete cycle: groups from capsuleBubbleGroups, one displayed event per bubble via capsuleGroupDisplayed, dots via CapsuleDots when the group has 2+, vertical swipe advancing via the looping capsuleSwipeTarget. The For now footer had none of that: CapsuleIntentCard rendered the v193 plan as a static Column of separate cards, and its swipe tracker — a v164 copy of a normal bubble's callbacks, added only to stop fall-through to tap-outside — fired swipeCardInGroup on the NORMAL notification group (vertical) or swipeOutToPancake (horizontal-dominant). The stack's scroll protection is local-displacement cancellation: while the column scrolls, the card's surface moves with the finger and the tracker sees ≈0 displacement; at the scroll limit the surface stops, displacement accumulates 1:1, and the tracker fires. The footer is the column's LAST element, so it is the card most often dragged at the limit — Barney's drag scrolled the remaining range ("try to scroll"), hit maxValue, and the residual crossed 14dp into a wrong-group cycle or the literal retract. Fix, reusing the notification mechanism rather than copying it: the plan (capsuleCardPlan over capsuleCardCandidates, registry rules untouched — producer-backed only, per-type floors, one-per-type, strongest-first) is the footer's group. New pure capsulePlanDisplayed resolves the displayed type with capsuleGroupDisplayed's fallback pattern (selection if still planned, else the plan's first type) and capsulePlanSwipeTarget advances it via capsuleSwipeTarget; CapsuleIntentState gains selectedType and swipeType(dir) with swipeCardInGroup's bookkeeping (hold expansion, clear auto-minimise, note live interaction, haptic; one-type plan no-ops like a lone bubble). CapsuleIntentCard renders ONE footer surface — only the selected type's existing card body (CapsuleForNowAppCard / BrowsingForNowCard / MorningBriefingCard unchanged inside) — with CapsuleDots composed beside it when the plan has 2+ types, mirroring CapsuleBubbleCard's placement (dock-opposite side; CapsuleDots is now shared, no longer MainActivity-private). The footerModifier's onVertical now calls swipeType; Edge/Away stay swipeOutToPancake, identical to the bubbles. Plan size 0: SideIsland passes a null footer (the bubbles' own null pattern for an empty group), so no empty purple shell and no invisible swipe target remains — pre-v204 an empty plan still composed a footer Box carrying the tracker. Plan size 1: lone card, no dots, vertical swipe no-op. Side effect, intended: the morning briefing's shown-marking (its card composes = shown) now happens only when the briefing is the displayed type, i.e. actually seen. V204Test (Section 1 group) composes the REAL CapsuleSwipeTracker, the REAL plan builders and the REAL swipeType over live state behind the modifier's own action mapping: a limit-residual vertical stream cycles the footer's own type and can never reach the pancake; a horizontal-dominant stream still pancakes (bubble parity); plan sizes 0/1/2 and the displayed-fallback resolve as specified. What does NOT execute in the harness: the Compose layout itself — the plan/selection state the composition reads is what the assertions read. DEVICE-UNPROVEN — §49 is the acceptance test.
- Section 2 — overlay geometry diagnostic, INSTRUMENTATION ONLY (diagnosis Part B: the overlay's composition, touch stream and window diffing are proven identical to home; the one extra moving part is the machine/setPhase geometry driver re-deriving applied geometry on every IslandState change, including notification reposts during an expanded episode over a live app — a mid-drag applied-geometry flap would shrink the sheet under the finger and kill every in-card drag, matching Barney's 18:45 report; honestly labelled UNPROVEN). No overlay behaviour changes in this section. syncWindowParams gains an optional via tag, passed only by the two VISUAL-window call sites ("settle", "setPhase"; the proxy syncs pass none): when a call actually APPLIES a change (past the v163 diff gate) while IslandState.mode is Expanded, one DiagLog entry records old -> new geometry plus the trigger context at the site (via, machine state/applied, overlay phase). The launcher had no diagnostics log to land this in (its v125 removal took the SharedPreferences ring; only the crash log remained), so v204 adds a minimal DiagLog: append-only, capped at 200 lines, in files/diag/diag-log.txt, never throws, mirrored to logcat (tag BookDiag); the safe screen's Share crash log now appends the diag tail so the §49 pass can be read off the device. One device pass over an app with a live notification in the stack convicts or clears the suspect; if it convicts, the fix shape is the landing-gate pattern (hold applied-geometry changes while a touch stream is active in the sheet) in a later, separately-reported build — deliberately NOT folded in here. V204Test (Section 2 group) pins the line's content and the gating (applied-only, visual-only, Expanded-only) by source. DEVICE-UNPROVEN.
- CURRENT_VERSION_CODE 209 -> 210. Full suite (manual JUnitCore): counts in HANDOVER.md (Gates). Installs straight over v203. DEVICE-UNPROVEN.

## 0.203.0 (209)
- Retract landing (divergence audit Q1) — the overlay retract still collapse-and-cut in v202 (Barney's A/B video 17:11: home squashes into the pill; overlay = full stack → one frame of a small detached thumbnail floating at the top, NOT at the pill → gone, ~200ms). Mechanism: the sheet window's shrink was triggered by the retract Animatable's isRunning falling edge (MainActivity running report → IslandOverlay.onMorphRunningChange → onDriverSettled → machine.settle) and applied synchronously via syncWindowParams. isRunning is bookkeeping, not presentation — the window shrank in the same beat the animation completed, before the final squash frames were presented in sheet geometry; the still-scaled stack flashed once inside the small window (the thumbnail) and the tail was never drawn. Fix: the Morph settle that shrinks the sheet is gated on the LANDING, not the flag. New pure CapsuleLandingGate (MotionEngine.kt): the settle applies only when BOTH halves have arrived — the driver completion AND a presented frame of the minimised branch — in either order. The presented-frame signal is real: SideIsland's minimised branch reports its layout through CapsuleRoot's new onMinimisedBranchLaidOut (fired from the same onSizeChanged that feeds the retract's size recorder; during an intercept retract that branch is composed only at the landing flip, so the report is the landing's own), and the service turns it into a presented frame via View.postOnAnimation on the sheet root (runs on the next frame's animation beat, so the frame carrying the layout has been presented). onDriverSettled holds the settle (returns before machine.settle) until the gate releases; the held settle re-enters from the presented-frame callback and applies unchanged; setPhase resets the gate whenever a real transition starts, so no stale half-signal can release a later settle early. Home untouched (its window never shrinks; the callback defaults to a no-op there). Expand untouched. Named edges: the RetractMorph fallback (born-expanded, no sizes) — its minimised branch genuinely lays out and presents before its driver completes, so the gate releases in the presented-first order; a retract first requested mid-pancake-squash, fresh-composition cuts (raiseAboveTaskbar/rebuildWindows) and the reply-typing exact-rect exception are as v202 left them. V203Test (Retract group) drives the REAL CapsuleRetractIntercept under a BroadcastFrameClock (the V202Test pattern) composed with the REAL CapsuleMotionMachine and the REAL gate in the service's own sequence: driver complete + no presented frame → applied stays Expanded (no shrink); presented frame → settle applies → Minimised. Plus the reverse-order and reset cases. What does NOT execute in the harness: the Android window application itself (syncWindowParams/updateViewLayout) — the machine's applied state is the geometry source those calls consume, and it is what the tests read. DEVICE-UNPROVEN — the A/B (§48) is the acceptance test.
- Swipe proxy (divergence audit Q2) — overlay swipe-out barely fired in v202 (Barney 17:14: works on the launcher, barely on the overlay). Mechanism: minimised/pancake touches on the overlay were re-dispatched as COPIES through the touch proxy (IslandOverlay's forwarding listener); the visual view's inner consumers (the pill's combinedClickable rows) read the copy in the main pass before the surface-level detector, leaving slow moves already consumed — and the v198 detector aborts outright on a consumed move, so slow ordinary swipes died before the 26dp threshold and only deliberate fast ones (first unconsumed move already past it) survived. Fix per the audit's smallest change: capsuleProxyParked now parks the proxy in EVERY kind (it was sheet-only), so the visual window — already touchable with FLAG_WATCH_OUTSIDE_TOUCH and exact-rect in the non-sheet kinds — takes the minimised/pancake stream natively, the identical stream home's detector receives and the same arrangement the expanded sheet already used. The reply-typing exception is preserved exactly (touchProxyParams still un-parks the proxy for that span; the forwarding/pancake-fallback listener now serves only it — the composition's native pancake handling, the home path, covers the pancake, as it does at home where no proxy exists). Outside taps still arrive at the visual window as ACTION_OUTSIDE via its own flag, which is all the proxy's retract branch ever re-implemented; the expanded tap-outside remains the composition's catcher. Supporting changes: (1) the detector's gesture bookkeeping is extracted verbatim into the pure CapsuleSwipeTracker (Island.kt) and Modifier.capsuleSwipe is now a thin pointer adapter over it — same check order, same consumption points — so the logic the tests execute is the logic that runs; (2) touchProxyParams is split: the exact-rect computation is now exactRectParams, and visualWindowParams derives the VISUAL window's size from it (pre-v203 the derivation read touchProxyParams and was safe only because parking was sheet-only — with parking everywhere it would have inherited the parked 1x1); (3) setPhase mirrors the system-gesture exclusion onto the VISUAL view whenever the proxy is parked for the applied kind (expanded used the real anchor already; minimised/pancake now get the exact-rect slack anchor) — the touches moved windows, so the v109 pilfer protection moves with them. DELIBERATE PIN UPDATE: V199Test.proxyParksExactlyWithTheSheet asserted parked == sheet-only; v203 supersedes that rule — the test now pins the surviving half (the sheet span still parks) and V203Test pins the new predicate. V203Test (Swipe group) feeds the REAL tracker both stream shapes: a native-stream slow swipe (unconsumed 8/16/24/30dp steps) fires Edge past 26dp; the proxied shape (first move consumed) aborts and never fires — the pre-fix fault reproduced against the production decision logic; plus the parked-for-every-kind predicate pin, the fired-tail inertness pin, and scroll-wins preserved at the expanded 14dp threshold. DEVICE-UNPROVEN (§48).
- Stack cap inputs (divergence audit Q3) — v202 Item G's measured pair is DELETED. Barney's claim (ii) at 17:23 was refuted as stated (the For now card was never in a separate container — it is the footer inside the same capped, scrolling column as the bubbles, Island.kt, on both surfaces); what wasn't copied was the cap's INPUTS: Item G fed capsuleExpandedMaxHeightDp a measured pair whose height was the latched WINDOW's root height, and the latch can exceed the display in use (it keeps its previous value across surface changes; the window code itself calls an oversized window harmless because gravity anchoring tolerates it — true for anchoring, fatal for a height cap). An inflated cap means the stack "fits", the column's scroll never enables (maxValue == 0), and the bottom cards — the For now cards, by stack order — sit off-display with no scroll to reach them (Barney's 17:20 screenshot). Fix: CapsuleRoot passes the HOST pair straight through again (overlay: the service's physicalSurfaceDp real display size + recorded anchor — the v200 inputs; home: the activity's, unchanged) and the measured-pair substitution, its state and its onGloballyPositioned recorders are removed; capsuleMeasuredStackGeometry + CAPSULE_MEASURED_ROOT_MIN_DP are deleted from IslandOverlay.kt with a do-not-reintroduce note. The column, the cap formula and the scroll rule were always shared and are untouched. V202ItemGTest (4 tests pinning the deleted chooser) is deleted with the mechanism; V203Test (Stack group) runs the REAL cap function: display 800dp / top 100dp, a 750dp stack exceeds the host-pair cap (692 side / 582 bottom — scroll enables, the column's own content-minus-cap comparison) but not the latched-900 pair (792 / 682 — the v202 fault reproduced numerically), and source pins fail the build if the chooser, the constant or the measured state names return. DEVICE-UNPROVEN (§48).
- CURRENT_VERSION_CODE 208 -> 209. Full suite (manual JUnitCore): counts in HANDOVER.md (Gates). Installs straight over v202. DEVICE-UNPROVEN.

## 0.202.0 (208)
- Retract driver — the overlay capsule retract is now the HOME retract, as one shared implementation (differential audit H1: v200's "same code path" held only for expand — home retract since v199-B was an intercept that holds the morph target at expanded and squashes the fully-composed stack into the pill via a graphicsLayer, flipping the target only at landing, while every gate of it was home-only, so the overlay fell through to the raw AnimatedContent morph the v190 investigation frame-proved renders hold -> cut). The intercept is extracted into CapsuleRetractIntercept + rememberCapsuleRetractIntercept (IslandOverlay.kt): one Animatable, one pair of passively recorded sizes, one landing rule (target held until progress completes; a mid-flight reversal can never flip it early; a born-expanded retract without sizes falls back to the morph, as home did). SideIsland's entire home-only state block is deleted — both surfaces run the same updateTransition on the intercept's morph target, the same layer, the same landing swap, and the morph running-report now includes the intercept's progress on both surfaces, so the overlay's sheet shrink provably waits out the squash. Expand is untouched on both surfaces. The old gate is renamed capsuleRetractUsesTransform — there is no home-only gate left. H6 also fixed: the pancake transition's showExpanded freeze can no longer flip a live retract back to expanded (new pure capsuleShowExpanded: a running inner transition toward retracted delivers its live target; the designed direct-squash freeze and the expand-in-flight freeze are unchanged). Edge routes deliberately left and named in HANDOVER: a retract first requested mid-pancake-squash still waits for the squash (delayed, never frozen); fresh-composition cuts (raiseAboveTaskbar/rebuildWindows); the reply-typing exact-rect exception; notification-arrival mid-morph reflow. REGRESSION PIN: V202Test fails the build if any home-only retract state name reappears in any main source file, and drives the real intercept under a test frame clock (hold-until-complete, reversal safety, born-expanded fallback). Preserves: v199 sheet model, tap-outside, scroll-wins, WhatsApp filter + dwell, Vault hide, v198 swipes, v197 stack, home expand byte-identical, solid black, taskbar window untouched, no version labels. DEVICE-UNPROVEN — Barney's A/B recording (§44) is the acceptance test.
- Item G — stack geometry: the expanded overlay stack could still run off the bottom edge (Barney's screenshots 14:49: lowest For now card cut mid-body, no internal scroll). The cap formula was right but its overlay inputs mixed coordinate spaces — the PHYSICAL display height against the RECORDED anchor (written by the home composition, possibly another display/posture/density) as the stack top, so the cap could overshoot the sheet's real visible height. CapsuleRoot now measures its own geometry and, on the overlay only, feeds the cap the measured sheet height and the stack's top within the root (pure capsuleMeasuredStackGeometry: measured pair wins when the root is at least 200dp tall, host pair is the fallback for the first frame / stale small-window readings). Home untouched — measured but never fed back. Named limit: the anchor still positions the stack; a stale anchor can misplace its top but can no longer push its bottom off screen. V202ItemGTest proves an over-tall (900dp) stack binds and scrolls at anchor extremes and that the stale host pair overshoots it by 225dp where the measured pair binds.
- Item T — tap routing: with ONLY For now content and no notifications, tapping the minimised capsule opened the app instead of expanding (Barney 14:51). Cause: the For-now-only pill renders the pick as a drag-managed AppIcon whose own tap launches the app and consumes the tap before the pill's expand click; with a notification present the minimised branch renders the expanding bubble instead, which is why v198 Item 3 looked fixed. AppIcon gains onTapOverride (default null — every existing caller unchanged) behind one activateIcon() decision used by all three tap paths; the pill passes expand as its override. Pure rule capsuleMiniTapExpands: the minimised tap expands whenever events OR For now candidates exist. V202ItemTTest pins For-now-only (pick/browsing/briefing), notification-only, mixed, and the empty case.
- Item B — battery (launcher-battery audit + addendum): (1) the taskbar overlay poll loop (400ms shown/IME, 1200ms otherwise, usage query at most once per 2s) had NO screen-state check and polled all night — it now gates on the shared IslandState.screenInteractive (fed by ScreenState's SCREEN_ON/OFF receiver, seeded from PowerManager) via the pure taskbarPollGate: not-live = Stop (unchanged), screen-off = PauseScreenOff (no repost, no query), awake = Run (tick byte-identical); a service screen receiver parks the loop the moment the screen goes off and restarts it via ensureImePolling on screen-on, and ensureImePolling itself refuses to start while the screen is off. Zero behaviour change while awake. (2) The v199-E Vault-foreground watch (700ms, the overlay service's whole life) had the same missing gate: pure vaultWatchTick parks it on the screen-state flow while off (no timer, no query, no wakeup; resumes on screen-on), Idle keeps the cheap awake tick, Query is the unchanged v199-E reading. (3) Notification listener — verified: ranking-only events DID trigger a full shade re-parse (the v103 reconcile re-parsed every active notification on any ranking update). The reconcile is now scoped by fingerprint — effective importance (min of ranking and channel) + suspension are the only ranking inputs to a row's capsule visibility — via pure capsuleRankingChangedKeys: only changed/new rows re-parse (same 250ms debounce; a full seed subsumes pending rows); no baseline yet = every key, the old full reconcile, so nothing v103 protected is lost; badge counts still refresh on every update. V202ItemBTest (7 tests): both gate matrices, the changed-keys scoping, and the wiring pins.
- Item W — widget host clipping (Izzy, Pixel Fold, Play v139: photo-strip thumbnails cut top/bottom, a picture widget cropped at its box; audit proved the host byte-identical v139 -> HEAD, so no shipped build fixed it): the host's distort layer is REMOVED. Until now WidgetView told the provider a divided "native" size (footprint ÷ per-widget scale) as min=max, and BookWidgetHostView re-measured the RemoteViews child EXACTLY at that size and scaled it to fill the footprint — content composed for one box, stretched or sliced into another. Now the provider is told the FOOTPRINT itself (widgetFootprintDp's reported pair equals the footprint at every scale), the host view is the footprint, and AppWidgetHostView measures/lays the child out natively — no scale factor other than 1.0 is ever applied. Fold/rotation re-layout works by re-telling the provider the new footprint (the existing size-key options push), never by scaling. The rounded-corner clip stays (design feature). widgetTouchToNative is deleted with the mechanism it modelled. NAMED CONSEQUENCE: the per-widget scale slider's transform zoom is retired for hosted widgets — there is no honest native way to render a composition bigger in the same box without the transform that caused the slicing; scalePct stays in the data, the stored layouts and the picker, still drives the built-in Suggested widget, and a span-coupled real-size version is queued, not dropped. V202ItemWTest (5 tests) pins reported == footprint with an implied child scale of exactly 1.0 across spans/surfaces/scales; three baseline pins that encoded the old division (LogicTest footprint matrix + centred-composition, V103Test) were updated deliberately and one (widgetTouchMappingScaledV73) deleted with its helper.
- Item E — Widgets-page edit trap, small fixes (edit-model audit D1 + D5): the book-strip page-edit clamp keyed on the left SLOT being occupied while its three sibling rules keyed on page TYPE — with a Widgets left page, dragging a widget to page 1 stranded the edit session (the [Widgets, page 1] spread became unreachable until edit was abandoned; a blocked drop would have returned her, success stranded). The clamp now uses the shared type-keyed bookEditMinIndex at both sites (release + drag): Discover still excluded as designed, the Widgets page stays in the editor. And ensurePlaced's overflow walk no longer steps from the Widgets page (-2) to the Library's code (-1, no grid — a widget homed there rendered nowhere): the pure overflowNextPage advances in pager order and never returns -1. V202ItemETest (6 tests).
- Item U — Widgets-page edit unification (audit §4): (3) the page-edit exclusion rule is consolidated into ONE named predicate, leftSlotIsWidgetsPage — the pager bounce, edit-entry turn, edit frame, book clamp, Discover visibility gate, -2 content selection and the toolbar Widget target all route through it, pinned by a test that fails if any of the three UI files open-codes the mode comparison again. (1) Drag INTO the Widgets page: edge-dwell from page 1 can now turn into it (widgetEdgeTarget yields -2 in widgets mode), and the visible-page set for drag targeting (dragVisiblePages) includes the on-screen Widgets page, so a book-mode drag over it lands on it; every consumer of that set was checked (post-drop navigation for icons/clock now agrees the page is visible). Icons already land on it by direct drag (grid hit-testing); the icon EDGE-TURN into it is the one named sub-piece deferred to v203 — the icon session has no live page field and its edge-turn is a different mechanism. (2) The edit context can BE the Widgets page (editContextPage): while it is being edited, the toolbar's Arrange arranges IT (not a stale user page), the Apps dialog adds to it, the Widget button targets it, and Add/Remove page are disabled rather than silently aimed at a user page. V202ItemUTest (7 tests).
- Micro — Settings subtitle (Barney 25 Dec): "Foldable launcher, Duo-style" -> "Launcher for foldables — and every other phone" (HU: "Launcher összecsukható telefonokra — és minden más telefonra"; the string's other 18 locales re-translated to match). Sweep of every UI string found no other Duo/Fold Duo remnant: left deliberately are CHANGELOG.md's v139-audit entry (historical reference), docs/NAMING.md (the naming rule itself), internal code identifiers (DuoGlyph, LocalDuoTheme — not UI text), and the package/namespace, which stays by the settled rule.
- CURRENT_VERSION_CODE 207 -> 208. Full suite (manual JUnitCore): counts in HANDOVER.md (Gates). Installs straight over v201. DEVICE-UNPROVEN.
## 0.201.0 (207)
- Settings dedupe ONLY (Barney, flagged 25 Dec 12:50 and again 14:18 with screenshots): "Support Boo(k)" appeared TWICE in Settings — as a standalone card on the Settings home (the v195 blueprint-L11 footer row) and as a leaf inside About & access. The standalone Settings-home card is removed; Support Boo(k) now lives ONLY inside About & access (canonical IA, matching Intent Vault), still opens the same SupportBook page, and settings search still resolves "support" to about/support (pinned by V195Test, unchanged). The About & access subtitle still names it. NOTHING else changes — no capsule, motion, overlay, sync or any other code touched (a differential capsule-motion audit is running separately; this build deliberately cannot contaminate it). DEVICE-UNPROVEN (§41).

## 0.200.0 (206)
- The overlay capsule transition is now the HOME morph itself (Barney's v199 video, frame-analysed in HANDOVER: expand = hold on the pill, then the full-size stack slides in from the right as pure horizontal translation; retract = exactly two intermediate frames then a cut at ~3/4 of the scale range, the pill landing from the OTHER window). Root cause, structural: home's pill and stack are one composition in one window animated by a layout SizeTransform; the overlay ran a DIFFERENT driver (v190's CapsuleOverlayTransformContent graphicsLayer scale) shuttling between two windows — the pill it scaled toward was a measurement, not the pill. No tuning of that driver could make it the home motion. Per Barney's 13:21 design: while ANY capsule animation is in flight, the pill is composed INSIDE the sheet at its screen position and the transition is SideIsland's morph AnimatedContent — literally the home code path (identical driver, duration, easing, rects). The small exact-rect window is used ONLY at rest; the sheet->small swap happens on the morph's settled frame, and the frames are identical BY CONSTRUCTION: the composition never restarts (same ComposeView, same morph state), and the pill's top is the anchor in both geometries (sheet: window y=0 + anchor top-padding; small: window y = anchor - 14dp slack + the same 14dp top padding — the two constants are one value, pinned by V200Test), with both windows gravity-anchored to the same dock edge. Small->sheet on summon already happened before the first animated frame (v199 model, unchanged). CapsuleOverlayTransformContent is DELETED (definition + only call site); its pure arithmetic capsuleOverlayTransformScale survives for the v199-B HOME retract layer, which lives inside the home composition where it belongs. The morph running-report collect is no longer home-gated, so the overlay machine's Morph settle, the pancake sequencing and the sheet->small swap key off the morph's real edges on both surfaces. NAMED PLATFORM CONSTRAINT: no API lets an overlay composition read the visible height of its own window as clipped by the physical screen — a window larger than the display simply extends past it; the physical display size is the only surface truth available to the service (see the stack-cap fix).
- Stack cap now reads the PHYSICAL display (the v199 video's second fault: the Boo(k) Browser card clipped mid-body at the bottom edge in every settled frame, nothing scrolling). The scroll column and its cap formula were shared and correct; v199 C fixed the cap's topDp input but NOT its screenHeightDp input on the overlay path: the overlay host passed actualSurfaceDp(), sourced from the service-context WindowManager's currentWindowMetrics — the project's own v150 finding is that those metrics can describe the larger inner surface while the capsule is on the cover. With the side-dock reserve at 8dp, cap = inner height - anchor - 8 exceeded the stack's natural height, scroll never engaged (maxValue 0) and the physical screen clipped the column. Fix: the overlay host now hands CapsuleRoot physicalSurfaceDp() — the DisplayManager default display's real size converted to dp, chosen over the metrics fallback by the new pure capsulePhysicalSurfaceDp; window sizing/anchoring stays on the v150-proven gravity/latch path (an oversized sheet window is harmless once the composition caps the stack to the physical screen, the stack being top-anchored). Cap formula unchanged and identical in both hosts: cap = physicalHeight - stackTop - reserve. V200Test pins the counterfactual: the same over-tall stack binds under the physical height and does not bind under the inner height.
- Preserves: the v199 sheet window model itself (grow-once before the first animated frame / shrink-after the accepted settle, tap-outside consumed as collapse, scroll-inside wins, reply-typing keeps the exact rect), WhatsApp transient filter + 1000ms min-dwell, Vault-foreground hide, v198 displacement swipes + homeSwipePancaked, v197 Column stack + switch padding, v199-B home retract, home expand byte-identical, capsule solid black, taskbar window untouched, no version labels. New V200Test (5 tests). DEVICE-UNPROVEN — the architecture changed as specified; whether the motion now reads as the home motion is Barney's device verdict (§40).

## 0.199.0 (205)
- A — overlay sheet re-architecture (Barney's settled design, 25 Dec 11:35). The expanded overlay is now a full-screen invisible SHEET window that exists only while expanded: the window grows ONCE in the expand flip beat (while the content still reads as a pill, before the transform's first frame) and shrinks back ONCE at the accepted settle, after the retract completes — the CapsuleMotionMachine's applied geometry already held Expanded through the retract, so the sheet's lifetime is exactly the applied-Expanded span and no other resize exists. Inside it, the shared CapsuleRoot runs the v190 transform in-window exactly as before (same driver, duration, easing; content complete on the first frame). Minimised/pancake keep the existing exact-rect window pair. The v198 Item 5 mechanism class (settle re-placement per sync, latch re-capture from the new location, width-dependent Samsung gravity inset) is gone BY CONSTRUCTION: placement never changes during an expanded episode, so there is nothing left to fly or bounce. Taps on the transparent area are consumed by the root's tap-outside catcher as a collapse and NEVER fall through to the app beneath while expanded (Barney: that cost is a feature); scroll inside the stack still wins (the catcher is the v165 true-tap detector behind the stack). The touch proxy parks hidden (1x1 NOT_TOUCHABLE) for exactly the sheet's span — the sheet takes every touch itself, so no second window's settle can ever be seen; the expanded edge-strip gesture exclusion moves to the visual window at the real anchor. One honest exception: while REPLY-TYPING the visual window keeps the pre-v199 exact rect (the keyboard lives outside the card and the sheet would cover it; the catcher is already disabled while replying, so the span behaves exactly as v198's reply span).
- B — smooth HOME retract (Barney 25 Dec 11:43: home expanded cards "retracts will need a smooth animation pretty please not just disappear"). The home morph's hold→cut retract is intercepted by the pancake technique: the morph target is held at expanded while ONE Animatable (260ms FastOutSlowIn — the morph's own driver values) scales the natural-size expanded content down into the pill's measured bounds via capsuleOverlayTransformScale (the v190 arithmetic verbatim, origin on the dock-edge top corner). At landing the morph target flips with an INSTANT spec (1ms, no swap delay) and the layer reads identity from the flipped target in the same frame — the pill is composed once, at exactly the bounds the scaled stack ended in: no cut, no gap, no slide. HOME EXPAND IS BYTE-IDENTICAL (the layer is identity unless a retract is live; the spec's non-landing path is unchanged). Sizes are recorded passively (onSizeChanged on the morph's own content branches) and read only inside the layer lambda — nothing sizes a layout or window from them, so the v189 loop cannot recur. A composition born expanded (no minimised measurement yet) falls back to the legacy morph for that one retract (pure gate capsuleHomeRetractUsesTransform). The running report is now morph OR retract-transform, so pancake sequencing waits out both.
- C — capped scrollable stack, anchor-aware (shade model). CapsuleExpandedBubbles already capped at capsuleExpandedMaxHeightDp + internal overflow-only scroll (M15), but every host let it default its top to a fixed 72dp guess: with a recorded anchor up to 140dp the stack's bottom could run past the screen edge by up to ~68dp. The real stack top is now threaded host → CapsuleRoot → SideIsland → the bubbles (home: status-bar inset + capsuleTopDp; overlay: the recorded anchor line, identical in sheet and exact-rect geometry), so the cap is screenHeight − realTop − reserve on both surfaces identically and a taller-than-screen stack caps and scrolls internally instead of running off. On the v198-noted ~60px whole-stack relayout jump when a live card changes height: the sheet removes the window half of that class entirely (the expanded window never resizes during an episode now), and the cap no longer depends on a guessed top that could disagree with the recorded anchor; a card growing still reflows the cards BELOW it inside the fixed frame — that is what a shade does — but the stack's top and frame cannot move. No other layout change.
- D — WhatsApp transient filter + general min-dwell (Barney 25 Dec 11:50). (1) WhatsApp's "checking for new messages" class NEVER surfaces in the capsule: pure capsuleIsTransientCheckNotification (WhatsApp / WhatsApp Business packages + the exact phrase in title or text, case-insensitive; media/call events can never match; a real message — sender title + message text — cannot match), applied in post() AND postSeeded() so the 250ms shade seed cannot smuggle it in. (2) General min-dwell 1000ms (CAPSULE_NOTIFICATION_DWELL_MS): a plain notification is held in IslandState's pending map (deadline = its own postTime + dwell — reposts/seeds refresh the held copy, never restart the clock) and earns a presence only by surviving; removal inside the dwell (removeByKey / reconcileWithShade) drops it silently. Promotion re-enters post(), so a survivor gets the full new-arrival treatment exactly once, at promotion time. Live activities (calls, media, ongoing live categories) are EXEMPT — a ringing call never waits out a debounce (pure capsuleDwellApplies); synthetic events (no postTime) never pend.
- E — capsule steps aside for Intent Vault (Barney's security thread; pairs with Vault v0.5.8+'s hideOverlayWindows). The overlay service watches the foreground package via usage stats (700ms poll, only while the capsule is up or the suppression is active) and hides BOTH overlay windows + stops composing for exactly the Vault's span in front (capsuleOverlayVisible gains a fourth input, default false — every pre-v199 reading stands). Visibility only: phase/machine state is untouched, so leaving the Vault restores the capsule exactly as it was. Without the usage-access grant the query returns nothing and the watch is a silent no-op.
- Preserves: v198 swipe work (displacement detector, homeSwipePancaked) untouched; v197 Column stack + switch padding; v193 registry/gating; v187 categories; v196 core adoption (no shared-core edits); capsule solid black; taskbar window untouched; no version labels; home expand byte-identical. Motion Engine contract: window bounds/touch region per capsule state are pinned by the pure model (sheet ⇔ applied Expanded; proxy parked ⇔ sheet; exclusion strip on the touch-taking window in every state) in V199Test. New V199Test (13 tests). DEVICE-UNPROVEN.

## 0.198.0 (204)
- Item 1 — overlay swipe-out was velocity-gated in practice (Barney on v196: works only with a very deliberate FAST swipe). capsuleSwipe (MainActivity.kt) rode detectDragGestures, whose main-pass slop/consumption bookkeeping drops slow drags — over the overlay its events arrive forwarded through the touch proxy, and inside the expanded stack the scrollable column competes for the same moves. Replaced with a raw awaitEachGesture detector (the proven pancake-drag pattern): total displacement from the finger-down point decides via the new pure capsuleSwipeDecision (Island.kt) — no velocity input exists, so a slow drag past the threshold fires identically to a flick. Discipline preserved: nothing consumed before the swipe fires (taps/long-press stay combinedClickable's); a move arriving already consumed aborts the detector (scroll-wins inside the expanded stack, settled rule); after firing, the gesture tail is consumed. Same thresholds (26dp mini default at call sites / 40dp default, CAPSULE_EXPANDED_SWIPE_THRESHOLD_DP 14dp expanded).
- Item 2 — home swipe-out never fired (Barney on v196). Mechanism proven in code, two vetoes on the same flag: (a) capsuleHomePancakedAll's v169 home term is `!homeProper && userPancaked && …` — userPancaked is vetoed on home BY DESIGN (stale flags carried home from over-app swipes); (b) the overlay service's refresh() force-clears userPancaked whenever home-proper (v165 anti-stale clear), in the same beat the swipe sets it. Fix: new IslandState.homeSwipePancaked, armed ONLY by swipeOutToPancake when onHomeProper() was true at the swipe (set after minimise(), in the swipe beat), never touched by the overlay refresh clear; gate amended to `(homeProper && homeSwipePancaked) || (!homeProper && (userPancaked || library/live terms))` — the new param defaults false so every pre-v198 test call site compiles unchanged. Cleared beside every IslandState userPancaked clear (undo, summon, call seed, ringing→answered, new event, after-removal, expandIntentCapsule) and in LauncherCapsule's onSummon. Home morph path otherwise untouched.
- Item 3 — minimised capsule opens to cards (Barney: "when only For now is there it would be nice if it opens to cards now that we have multiple type in there"). The tap already routed to mode=Expanded on both surfaces; the real defect: CapsuleIntentCard returned the WHOLE footer early when the app pick was dismissed, so a dismissed For now pick emptied the expanded stack even when Continue browsing / Morning briefing qualified (the pill face can still show the browsing pick). Fix: new pure capsuleCardCandidates(appPickConfidence, appPickDismissed, browsingVisits, briefingEligible) beside capsuleCardPlan; the footer builds through it — dismissal suppresses only FOR_NOW. Pill face unchanged; home and overlay share the footer, so the behaviour is identical everywhere.
- Item 4 — overlay card overlap on v197 (Barney video e5054ef7…): REPORTED SEPARATELY, no code change. Frame analysis at 1/2/8fps (frames in workspace/ecosystem/v198-frames*) shows the expanded stack stacking with consistent ~10dp gaps and no card-on-card overlap in the specified segment; the overlay has NO separate per-card windows in code — one visual ComposeView hosts the identical CapsuleRoot → CapsuleExpandedBubbles Column as home, so there is no overlay-only stacking mechanism to fix. One anomaly: a discrete ~60px relayout jump of the whole stack at ~20s when the live Samsung card changed height (single-beat reflow). The video may also predate the v197 install (recording clock 11:27; v197 APK downloaded 11:23 in-frame). Detail in HANDOVER.md.
- Item 5 — overlay retract extra motions (shrink → horizontal flight → bounce): DROPPED from v198 at Barney's direction (25 Dec 11:35) — superseded by the v199 overlay window re-architecture (full-screen sheet window while expanded). Frame evidence + mechanism notes are recorded in HANDOVER.md for the v199 brief; no Item 5 code was written, so there is nothing to revert.
- Preserves: v197 Column stack + switch-row padding; v190 transform motion + solid contract; home morph path; pancake squash; taskbar window untouched; v187 categories; v196 core adoption (no shared-core edits). New V198Test (13 tests). DEVICE-UNPROVEN.

## 0.197.0 (203)
- Item 1 — overlay capsule "double animation" (Barney's v196 device video, frame-analysed at 60fps): the overlay transform itself measures as ONE smooth ease-out scale curve (~217ms) with no window-resize jump or second driver; the doubled image was the v193 footer. CapsuleIntentCard emitted the card plan (For now + Continue browsing) as bare siblings into the footer's plain Box in CapsuleExpandedBubbles, so with two live card types the cards composed on top of each other at one TopStart origin — the taller card's border peeked ~55px below the front card as a ghost outline that travelled with the motion (and read as overlapped For now cards at rest and mid-scroll). Fix: the plan now emits inside a Column (fillMaxWidth, spacedBy CAPSULE_BUBBLE_GAP_DP 10dp — the bubble stack's rhythm); shared home/overlay footer code, so both surfaces fixed. Transform, window geometry, scroll column, home path, pancake and taskbar window untouched; shared-core sources not edited (cause was Launcher-side).
- Item 2 — settings switch-row overlap (Barney's Intent Network screenshot): SettingSwitch's text column had no end padding, so a wrapped subtitle could end flush at the column edge and butt into the vertically-centred On/Off label ("…each other — noOn pairing"). Fix in the shared component: Column(Modifier.weight(1f).padding(end = 12.dp)) — every settings switch row now reserves a clear 12dp zone before the label + switch. DiscoverFeed's raw-Switch row (single-line ellipsised texts, no state label) cannot collide this way and is unchanged.
- CURRENT_VERSION_CODE 202 → 203 (V146Test.versionAtLeast146 caught the mismatch during this build's test run and passes with the bump). Full manual-JUnitCore suite: 641 run, 15 failures — all pre-existing or manual-harness classpath artefacts (documented in HANDOVER.md), none from this diff; capsule/sync/intent gate suites green. DEVICE-UNPROVEN.

## 0.196.0 (202)
- Step 5.1 — Launcher adopts the shared core (Step 5.0 froze the vectors + landed the core tree; extraction plan: workspace/ecosystem/shared-core/EXTRACTION-PLAN.md §3). WHAT MOVED: IntentEngine.kt (961 lines, the v132 engine with the v192 counts/reasons, v194 shift-aware buckets + soft context negatives + batched-write decision) is DELETED from this repo; the engine now compiles into the app from its single home at ecosystem/shared-core/kotlin/intent-core (package com.walhsys.bookcore.intent) via a Gradle source set in app/build.gradle.kts. DescribeSearch.kt's concept layer (DescribeConcept, the 31-concept table, tokenizer, matching, candidate ranking) likewise moved to shared-core search-rank; DescribeSearch.kt is now the Launcher adapter: one-line forwarders under the historical names, describeSearchApps mapping AppEntry <-> the core's DescribeCandidate (per-package queues preserve multi-profile entry identity), DescribeLearning (storage stays an adapter concern), and the Launcher's own deep-settings catalogue + ranker (per-app catalogues stay per-app; they rank through the core's concept layer). Call sites compile unchanged through CoreAliases.kt typealiases — there is exactly ONE engine implementation now, and it is the core's. Categories.all delegates to the core's IntentCategories (the name set's single home); categorise() heuristics stay Launcher-side. CrashGuard crash reports now record the core version ("Core: 0.1.0", plan §1.2). NO SYNC CHANGE in this step (per plan): SyncCore/SyncLogCore/SyncAutoCore, the wire format and the log format are byte-untouched; no default changed (sync category defaults are a Step 5.4 concern; the shared-brain default is NOT pulled forward). PROFILE FORMAT UNCHANGED (format 1): a v195 profile decodes identically under the core — the move is proven, not asserted: Step 5.0 froze golden vectors from the v195 sources (intent 276 outputs: seed/record/rank across surfaces+buckets+sensitivities, decay, feedback, ignores, prune, topic weights, encode/decode round-trip + corruption cases, bucket tables, shift learning, flush decisions; search 55 outputs: tokens/concepts/settings-ids/edit-distance/category matches/scoring incl. learned/boost/suppressed variants — incl. a Hungarian query freezing today's tokenizer limit as a visible contract; sync 184 outputs frozen as the contract for the future 5.4 profile-sync port: LWW merge, signed hash-chain ingest/fork/tamper/revocation, have-vectors, envelope round-trips + exact failure reasons, deterministic crypto, the one status vocabulary). Vector harness: ecosystem/shared-core/kotlin/vectors/run-vectors.sh (originals are read from git @ 1948856, so the freeze stays reproducible after this deletion). Core mode reproduces intent 276/276 and search 55/55 exactly. GAINS ALREADY LIVE come along with the port (they landed Launcher-side in Steps 2c/2e and are now the core's, for Browser 5.2 / Vault 5.3 to inherit): batched profile writes (E-E1), weekday/weekend reason code (W-S1), shift-aware buckets (U4). R8 note: the core source is NOT in this repo and NOT published with it — a fresh clone of the launcher alone will not build v196+ until the core tree sits beside it at ../../ecosystem (documented in build.gradle.kts). Package id, signing cert and install-over identity untouched by construction. V196Test added (6 tests: core type identity, core version, profile format, category single-home, concept table intact, adapter == core). DEVICE-UNPROVEN.
- DEVICE-UNPROVEN. Morning tests in HANDOVER.md + morning-test-plan-2026-12-25.md.

## 0.195.0 (201)
- Launcher menu step (menu-IA blueprint Part 4, Launcher side) + slim first-run (UX audit §13). (1) Intent Engine menu: the v156 welded leaf (IntentEngineSettings + whole SyncSettings + prose "Your data" + SafetyNetSettings on one scroll) is split into the canonical five children under Settings › Privacy & learning › Intent Engine, in blueprint order — For now & learning / Intent Network / Intent Profile / Your data / Privacy & wipe — via a third navigation level (intentPage) with one-step Back at every level (child → menu → leaf → top). Rehoming map (old place → new place) is in HANDOVER.md; every control kept, none removed: IntentEngineSettings → For now & learning, joined by the outside-launcher learning entry (InterestsScreen button) so learning has ONE home; the old "Learning & interests" leaf is now a labelled jump page. SyncSettings → Intent Network, restructured: status card with the one-vocabulary headline (new pure intentNetworkHeadline: Connected · live / Connecting… / Couldn't verify / Paused / No devices yet) + plain reason line always shown (the old "could not be verified" suppression is gone), master switch "Intent Network on this device" (was "Sync") as the FIRST control, auto-connect switch renamed "Connect Boo(k) apps automatically" (was the second "Intent Network on this device"), "Sync now" → "Update now", "Last sync" → "Last updated", sections Status & devices → apps → devices → add a device → What the network shares → Backup & recovery (was "Export / import"); per-sibling link outcomes are computed once and read by both headline and apps list (same pure siblingLinkStatus values — no engine change). The Intent Profile block moved out of SyncSettings into its own IntentProfileSettings composable on the Intent Profile child (receive switch with "On by default." stated, masked fields, step-up reveal/copy — behaviour unchanged). Your data child = the two prose paragraphs + SafetyNetSettings (Changed from default → reset → undo snapshots) + a labelled jump row to Backup & recovery (export/import keeps ONE home, in Intent Network). Privacy & wipe child = plain summary + jump rows to the Wipe leaf and Locked apps leaf (both keep their own pages; the child states the "one Boo(k) PIN" sentence). Deep links: privacy/sync → Intent Engine › Intent Network child, privacy/data → Your data child (intentPageForRequest); all other legacy paths resolve as before. Phantom pointers fixed (L1): page-delete dialog and grid panel now say "Settings › Intent Engine › Your data". "Suggestion strength" → "Learning strength" (blueprint glossary). (2) Settings home pattern: all 9 top categories and 26 leaves now carry icon + ONE plain sentence (keyword lists stay hidden in the keywords field); settings search indexes CONTROLS (new settingsControlIndex, 51 entries: label + keywords → leaf; results show "Category › Leaf" and land on the leaf — scroll-to-highlight is NOT implemented, noted honestly) including the audit's unfindables (Background tint, Taskbar handle, hinge, Undo, RSS, Reset dock); no-match state offers "Browse all settings". Support Boo(k) footer row on the Settings root (L11). Coffee cleanup (L10): the two dead I18n strings deleted, "coffee" removed from Support search keywords and the "coffee" deep link (resolveSettingsPath("coffee") no longer resolves; "support" still does); CoffeeSupport renamed SupportBook; Play product IDs coffee_1/3/5/10 kept as legacy identifiers with a comment (never displayed). (3) Slim wizard: 11 steps → 4 (WIZARD_TOTAL_STEPS): Welcome / The permissions that matter (home app + notification access + overlay, each with why, reusing the v57 cards/copy) / Meet the Live Capsule (intro + auto-extend + over-other-apps toggles) / You're set up (summary cards jump back to step 1; tutorial offered). Removed steps' controls all live in Settings (dock, layout, appearance, gestures, extras, learning); persisted wizard step coerced to 0..3, and setup-complete state is untouched, so existing installs never re-see the wizard. Dead wizard machinery removed (runtime-permission launchers, PermissionStep, accessibility/usage/location/calendar/mic probes). I18n: +76 keys with HU (all new chrome, subtitles, wizard copy); other languages fall back to English as before. Zero engine diff: IntentEngine/IntentStore/SyncCore/Island/IslandOverlay/Taskbar/CapsuleShell untouched — ranking, learning, sync semantics, capsule v190 transform + solid contract, pancake, v187 categories, Connected · live, no-dock-while-searching all structural. V195Test added. DEVICE-UNPROVEN.
- DEVICE-UNPROVEN. Morning tests in HANDOVER.md + morning-test-plan-2026-12-25.md.

## 0.194.0 (200)
- Step 2e — Intent upgrades, Launcher side (feature build). (1) Shift-aware time model (full-intent-engine audit W-S4/U4): the engine's four time buckets used to be fixed clock boundaries (5–11/12–16/17–22/night) for everyone. The profile now also keeps an aggregate per-hour launch distribution (counts key "h|<hour>", no package in the key — the user's rhythm, never one app's habits; recorded per launch, seeded from the real system launch-hours the v132 seed already read). IntentEngineCore.learnedDayStartHour finds the first hour after the longest quiet stretch (quiet = at most half the average hourly count, stretch >= 3h, deterministic tie-breaks) and dayStartShift blends the applied boundary shift in with data volume: 0 below 40 counted launches (cold start = the fixed buckets, exactly as before), linear to full at 160. IntentStore.contextNow assigns buckets via IntentTimeBucket.forHourShifted(hour, shift); bucket KEYS never change, only which bucket a clock hour lands in, so timeApps weights/counts stay comparable. Historical weights keep the bucket they were recorded under — the model adapts going forward, it does not rewrite history. Contract for the Step 5 unification (also in docs/INTENT_ENGINE.md): bucket assignment is (hour, dayStartShift) with the IntentEngineCore constants; the Browser's divergent fixed boundaries (12–17/18–23) must adopt the same function when the cores unify. Activation condition, stated plainly: ranking changes ONLY for a user whose counted launches reach 40+ with a learnable rhythm, and only in the TIME term/bucket assignment; V194Test pins that hour counts alone change no score and that shift 0 reproduces forHour for all 24 hours. (2) Morning briefing card (audit U7; the MORNING_BRIEFING producer registered in v193): CapsuleIntentProbe computes eligibility on the same beat as the For now pick — inside the morning window (first 3 hours from the user's day-start, learned or 05:00), not shown and not dismissed on the current USER-day (briefingDayKey: the calendar date of now minus day-start, so a shift worker's briefing day is their shift day), and with real content. Content is only what the launcher already legitimately holds: the day's likely apps (the probe's top-3 relevant rankings) plus the weather glance state when the glance has one (read-only from the persisted glance cache; never fetches, never asks a permission). NO calendar, no new data source. The card composes at BRIEFING_RELEVANCE 0.85 in the v193 plan (floor 0.5); composing it marks the user-day shown (at most once per day), the ✕ marks it dismissed for the day. (3) Ignore-teaches-something (audit W-S6): dismissing a For now pick (the card ✕, its "Not now", and the feedback dialog's "Not now") now also calls IntentStore.recordIgnore, which records a SOFT per-context negative (IntentProfile.contextNegativeApps, keyed "<bucket>|<pkg>", serialised tag i, pruned/forgotten with the other context maps). While its decayed weight (context half-life 18d, the same decay as the positive time weights) is >= 1.0 — one dismissal weighs 1.6, so roughly 12 days — the app is not suggested in that bucket at all; below the line it is demoted by ln(w+1)×16×cw and fades. Other buckets are untouched, it is never dontSuggest, and explicit feedback (Not now's 7-day surface suppression, Don't suggest) is unchanged. With no context negatives recorded, the new rank term is exactly 0.0 and the filter never fires — v192 scores byte-identical (pinned by V194Test recomputation-style comparisons). (4) Batched profile writes (audit E-E1): IntentStore.recordLaunch no longer encodes the whole profile (up to 180 KB) on every launch. Launches mark the profile dirty; the writer thread flushes at most once per 30 s (IntentEngineCore.profileFlushDue) plus one scheduled flush so an idle process still persists. Explicit user actions (feedback, recordIgnore, reset, the one-time seed) still write immediately. HONEST LIMIT: a hard process kill inside a batch window can lose that window's launch signals (<= 30 s); everything older is on disk. (5) Pill consistency fix (flagged in the v193 handover): CapsuleIntentState.shown routed the browsing side through the raw pick's presence, so a zero-visit browsing record — whose card v193 gates OUT of the expanded stack — could still raise the v148 intent-only minimised pill. The pill now applies the same floor via the pure capsulePillShown (app pick as before; browsing only at capsuleBrowsingRelevance >= the CONTINUE_BROWSING floor). Privacy contract unchanged: on-device only, no new permissions/endpoints/telemetry; the hour distribution and context negatives live in the same excluded-from-backup profile. Zero diff: Island.kt / IslandOverlay.kt / MainActivity.kt / Taskbar.kt / SyncCore.kt (v190 transform + solid contract, pancake, home capsule path structural), DiscoverFeed.kt (v192 ordering), ProfileSecurity.kt (v191). V194Test added (14 tests); V193Test updated for the registry change (MORNING_BRIEFING has a producer now; WALLET_MOMENT remains the only producer-less type).
- DEVICE-UNPROVEN. Morning tests in HANDOVER.md + morning-test-plan-2026-12-25.md.

## 0.193.0 (199)
- Step 2d — capsule multiple Intent card types + relevance gating (feature build). The expanded capsule footer is now a PLAN over a card-type registry (CapsuleCardType in IntentUi.kt) instead of a fixed pair of cards: candidates are built only from real state, each type renders at most once, cards order by current relevance (strongest first, registry order breaks ties), and a type whose relevance is below its floor is OMITTED ENTIRELY — no empty placeholder, no "nothing here" card (Barney's Clubcard-only-in-Tesco rule). Live producers today: FOR_NOW (the Intent-ranked app pick, relevance = the ranking's confidence; its floor 0.25 mirrors the capsuleIntentRelevant confidence gate, so no previously-shown app card can vanish) and CONTINUE_BROWSING (the top Boo(k) Browser suggestion, relevance now derived from the Browser's real visit counts — visits/10 saturating at 1.0, floor 0.1 — so a record with zero real visits no longer earns a card; previously any synced record rendered). Both cards keep their bodies and their Why this? (incl. the v192 magnitudes) byte-identical; only their order can now swap when browsing relevance beats the app pick's confidence. Registered but producer-less, NEVER rendering in this build (no fake content): WALLET_MOMENT (Intent Wallet brick plugs its ticket/loyalty moment surfacing into this stack) and MORNING_BRIEFING (producer lands in Step 2e). The plan only decides WHICH cards compose inside the existing scrollable column (M15) — no layout, window sizing or morph changes, so the v190 overlay transform and the v189 no-measured-loop rule are structurally untouched; Island.kt / IslandOverlay.kt / MainActivity.kt / Taskbar.kt / SyncCore.kt zero diff. Minimised pill logic (v148) untouched. Privacy contract unchanged: on-device only, no new permissions/endpoints/telemetry. V193Test added (9 tests).
- DEVICE-UNPROVEN. Morning tests in HANDOVER.md + morning-test-plan-2026-12-25.md.

## 0.192.0 (198)
- Step 2c — Discovery-by-Intent + deeper Why this? (feature build, after the 2b fix batch). (1) Discover ranked by Intent: the Intent Engine's learned profile is aggregated into per-topic weights (IntentEngineCore.topicWeights — each app's decayed global weight flows into the topics that app implies via the existing conservative topicsForApp map, normalised so the strongest topic is 1.0, apps below 0.5 decayed weight contribute nothing). IntentStore caches the weights on every rankApps pass (same profile snapshot the ranking used); NativeNewsFeed and EntertainmentFeed (incl. Combined) read the cache and pass it to rankNews, which adds +5.0 per matched topic — under explicit interests (+6/unit) and article affinity, and with an empty map the ordering is exactly the pre-v192 ordering (graceful degradation, pinned by test). Settled Discover design untouched: left page, News + Entertainment default, NO Social Discovery, H10 settled-visibility fetch gate untouched. (2) Why this? deepened per full-intent-engine audit W-S1/W-S2. The engine now keeps REAL launch counts beside the decayed weights (IntentProfile.counts, keyed g/s/t/d/x mirroring the weight maps; recorded per launch, seeded from the real system counts, serialised as tag-C lines — old profiles decode with empty counts and degrade to plain lines; counts prune and forget with their weights). W-S1: the weekday/weekend term is a first-class reason part (IntentReason.DAY, same ln(day+1)×5×cw value it always added — scores are byte-identical, pinned by a recomputation test) with the same <0.35 demotion guard as TIME/SURFACE; because a 5× part can almost never out-score FREQUENT's 17×, a DISTINCTIVE day pattern (>=1.0 weight, >=3× the other day-type, >=60% of the app's counted launches; a total 100% pattern categorically) also takes the secondary slot. W-S2: IntentRanking now carries facts (real count/total/last-launch per reason) plus the next-strongest contributing signal (>=3 points and >=45% of the winner, demotion-resolved, never for NEW); reasonText renders primary + magnitude + secondary + magnitude, e.g. "Often used in the morning · 12 of 23 launches at this time · Also: often used on weekends · 9 of 23 launches on weekends". Magnitudes are stated only when the counts support them (share facts need total >= 4 and count >= 2; FREQUENT needs >= 3; TRANSITION >= 2) — never estimated from weights, never "of your last N" (counts are learned totals since the profile/seed). New strings EN + HU ({n}/{t} token templates replaced after tr() so translations order numbers naturally). Privacy contract unchanged: on-device only, no new permissions/endpoints/telemetry, profile + counts still excluded from export/backup (same PROFILE_KEY, backupKeyAllowed unchanged). Capsule solid contract + v190 overlay transform (IslandOverlay.kt zero diff), pancake, v165/M15 scroll, v187 categories, v191 High batch (SyncCore/ProfileSecurity zero diff), Connected · live, no-dock-while-searching, home capsule path and taskbar window untouched. V192Test added (12 tests).
- DEVICE-UNPROVEN. Morning tests in HANDOVER.md + morning-test-plan-2026-12-25.md.

## 0.191.0 (197)
- Step 2b — full-launcher-audit HIGH batch (fixes only; every cause verified in code before fixing). H13 sync chain race: publish/revoke/wipe-epoch each did an unlocked read-modify-write of logSeq/logHead with apply() setters — concurrent appends could reuse a seq and fork the signed chain. Now ONE process-wide locked transaction (`appendSyncUpdates` + `BookSyncStore.commitChainState`, commit() not apply()); all three call sites route through it. H12 sync field filter default-deny: BOOKMARKS/HISTORY/INTENT/EXTENSIONS and all foreign categories previously fell to `else -> true`; now per-category allowlists (bookmarks/history {url,title}, media {url,title,host,kind,positionSec,durationSec}, shared.passwords {v,ct,wraps}), structural checks for the data-keyed categories (extension ids -> names; intent concept-hash -> integer count), empty set for unknown categories — shells/tombstones still forward, fields do not. H11 hidden-apps PIN: single salted SHA-256 round replaced by PBKDF2-HMAC-SHA256 at SYNC_PBKDF2_ITERATIONS (600k), stored self-describing as `pbkdf2$600000$…`; legacy verifiers still verify and migrate in place on the next successful unlock (same salt, same PIN). H2 page-edit tap-outside band: was hard-coded 72/110dp while the bottom-dock edit bar spans 108–172dp, so toolbar taps also fired closePageEdit(); bands now the real HomePages edit reserves (86 top; 92 side-dock / 186 bottom-dock bottom), keyed on sideDock. H3: moveWidgetExact/moveClockExact coerced page −2 to 0 — the addWidget −2 special case now applies to both. H4: layout activation ran during composition (mutating state + prefs mid-drag could flip the store under a drop's save); it now runs in LaunchedEffect(layoutSystem) and waits out any in-flight drag/widget edit, so a drop's reads+saves stay under its start layout. H5 "mes" ranking: unbounded usage sat above exact score within the /100 band (usage-dependent order); now exact score, then usage capped at 50 as tie-break among IDENTICAL scores only, then label, then package — deterministic. (LogicTest's v62 usage-order assert updated to the new contract; V191Test pins usage-invariance.) H6: searchBoosts cache key used apps.size — an install+uninstall swap at the same size reused stale boosts; key now hashes the sorted package names. H7: the PACKAGE_FULLY_REMOVED receiver rewrote categoryOverridesV63 directly and Prefs' next save resurrected the entry from its stale in-memory map; cleanup now routes through the shared Prefs instance (PrefsStore.get + dropCategoryOverridesForPackage). H8: Intent profile serialisation wrote dontSuggest LAST and take()d the string, so truncation lost suppression first and could cut a line in half; suppression/feedback sections (z, p, negativeApps) now encode FIRST and truncation is whole-line only. H9: weather glance while(true) polling (30s/60s network+location forever when weather could never be fresh) is bounded to 3 retries, then stops until tap/permission/resume. H10: Discover fetched on the pager pre-composition path (NativeNewsFeed immediately, EntertainmentFeed after a 700ms guess, WebView sources in factory/update); all three now gate on DiscoverVisibility — Discover as the settled on-screen page, published by HomeScreen — with pull-to-refresh exempt. Capsule solid contract + v190 overlay transform, pancake, v165/M15 scroll, v187 categories, Connected · live, no-dock-while-searching, home capsule path and taskbar window untouched. V191Test added (10 tests: filter allowlists/structural/denied, encode suppression survival + whole-line, search usage-invariance, boosts key material).
- DEVICE-UNPROVEN. Morning tests in HANDOVER.md.

## 0.190.0 (196)
- Overlay capsule expand/retract REBUILT structurally (investigation workspace/ecosystem/audits/v190-investigation-2026-12-25.md, frame-measured at 12–30fps across both v189 videos + the v188 reference): the shared morph (swapDelay hold + 1ms scale + SizeTransform) renders HOLD → CUT on every surface — outgoing pixel count constant at full size until a single-frame swap, incoming complete within 1–2 frames after a ~150ms dead gap. Overlay-only additions: ~320ms with NO capsule visible after the retract cut, then the pill lands with a ~40px positional settle slide. Fix (OVERLAY ONLY; home morph byte-untouched, adoption is Barney's morning decision): CapsuleMorphTransition is no longer used over apps. CapsuleOverlayTransformContent (IslandOverlay.kt) composes the SAME content branches at natural size and drives ONE Animatable (260ms FastOutSlowIn, CAPSULE_MORPH_TWEEN_MS) through a graphicsLayer scale anchored at the dock-edge top corner (origin 0/1, 0 — the anchor corner never moves, so no translation term exists). Expand: expanded content composed from the flip-beat frame, scaled to the pill's measured bounds, growing continuously — content complete inside every frame, no dead gap. Retract: the stack scales down into exactly the pill's bounds; the minimised content composes only when the transform lands, at the same anchored corner, so the pill is at its resting position whether the settle window-shrink lands in the same frame or the next — the gap and the slide are impossible by construction, not retuned. One driver, one running report (Animatable.isRunning edges feed the same onMorphRunningChange the morph fed, so pancake sequencing and the machine's single-owner settle are unchanged); window resizes remain only at machine flip/settle beats, never mid-flight; a mid-flight flip retargets the same Animatable. Scale ratios use the two contents' measured sizes read ONLY inside the layer lambda — a graphicsLayer transform never feeds layout or window sizing, so the v189 measured-height loop cannot recur. Pure scale arithmetic pinned in V190Test.
- Swipe-to-pancake: NOT changed, deliberately. The rebuild replaces the overlay settle/window path, but the gesture path itself (capsuleSwipe inputs, proxy forwarding, exclusion rects) is untouched by v188/v189 diffs and by this build, and the investigation found no proven mechanism. Code-path analysis: the rebuild removes the post-retract unsettled state the investigation flagged as the only behavioural suspect in the regression window (settle now lands the pill at rest in the same beat the transform completes), so a swipe that failed ONLY after a retract cycle may work now — a swipe dead on a FRESH summon cannot be affected by this build. The morning discriminating test stands: fresh summon → immediate swipe, vs swipe after an expand/retract cycle.
- Solid touchable exact-rect overlay (v180 contract), v165 scroll intention, M15 scroll, v187 categories, Connected · live, no-dock-while-searching, home capsule + taskbar untouched. V190Test added.

## 0.189.0 (195)
- Overlay capsule staged reveal FIXED (Barney video, frame-proven): over Amazon the expanded For now card revealed in stages — header ~1.95s, title ~2.07s, reason line ~5.4s, Why this? ~10s — and the card bottom crept ~7.5dp per ~0.9s for ~11s before stopping at natural height. Cause: the v184–v188 measured-height loop. The expanded window was sized from measuredExpandedCardDp, fed by the wrapper's onSizeChanged; the scrollable bubbles column measures at most the current window height, so the measurement was window-constrained, and each deferred consumption (setPhase/settle beats, arriving at the ~1s notification-refresh cadence) re-derived the window as slack + measured + slack, ratcheting ~+10dp per beat. Home has no loop: full-surface root, natural measure, one 260ms clipped SizeTransform (reference video: complete content inside the interpolating clip, expansion done ≤0.3s). Fix (overlay host only): the loop is DELETED — measured/pending fields, the onSizeChanged recorder and both consumption sites gone; the expanded window always takes the home max cap (capsuleExpandedMaxHeightDp + slacks), the column self-caps and scrolls internally on overflow (M15), and the window never resizes during an expanded episode. Resizes remain only at machine flip beats (grow on expand, one shrink at retract settle).
- NOT in this build (reported, not guessed): the retract captured in the same video (13.72s→13.78s) is a one-frame disappearance of the whole window with no pill — the by-design instant hide when the launcher foregrounds (capsuleOverlayVisible → GONE), not a tap-outside/auto-minimise morph; no morph-retract defect is proven by either video, so no speculative retract change was made. Home retract smoothness (Barney: could be smoother) is a shared-composable question left for a separate decision — home untouched.
- NOT in this build: minimal→pancake edge swipe. Code audit proves the detector is wired on both mini pills (capsuleSwipe, any direction ≥26dp → swipeOutToPancake) and the state path is correct end-to-end, but the on-device delivery failure is NOT proven (candidates: system edge-gesture pilfering despite exclusion rects, or overlay proxy MOVE forwarding). Reported separately with a discriminating device test; no speculative change bundled.
- Solid touchable exact-rect overlay (v180 contract), v165 scroll intention, M15 scroll, v187 categories, home capsule + taskbar untouched. V189Test added.

## 0.188.0 (194)
- Overlay capsule motion M3 completed (audit-driven, Barney videos 22:51 choppy opening + duplicated retraction): the growth gate is DELETED — visual state = machine state, flipped in the same setPhase beat as the one window resize per transition (no layout-listener flip, no 180ms postDelayed fallback, no local token outside the machine epoch). Measured card height is kept for the session (no reset per settle), consumed at the next flip beat, so opens land at real height with no settle shrink. The onSizeChanged immediate-apply branch (mid-morph resize race) is deleted — the callback records a candidate only. Settle is single-owner per segment (capsuleSettleAccepted: Minimised=Morph, Expanded/Pancake=Squash) and the accepted settle syncs window params synchronously in the morph-end beat — retract is one act. Dead gate helpers removed (capsuleVisualFlipImmediate/capsuleGrowthFlipReady/capsuleGrowthGateApplies).
- Expanded capsule column scroll restored (full audit M15): enabled only when content overflows (maxValue > 0) — lower cards/footer reachable again; when everything fits the vertical card swipe keeps sole ownership (v165 theft cannot recur).
- Solid touchable exact-rect overlay (v180 contract), home capsule, taskbar, category persistence (v187), scroll-intention (v165), pancake, Connected · live untouched. V188Test added; gate-helper tests in V162/V181/V182/V183 removed with the helpers.

## 0.187.0 (193)
- Category stays where dragged (Barney video 22:46, Categories already Custom, tile snapped back on drop): order was written only on drop and LaunchedEffect(libraryEdit,cats) could overwrite editOrder with derived order after drop. Now pickup forces Custom seeded with displayed order (no jump), every re-slot persists live, cancel keeps/persists visible reorder, sync effect seeds only on entering edit.

## 0.186.0 (192)
- Overlay capsule visible again: v185 fixed-width root removed (reported size coerced to exact window, content outside it). Root fills exact solid touchable window (v180/v183), v184 swap-delay + settled-measure animation fixes kept.
- Category drag copies page edit: fixed grid origin/pitch snapshot at pickup, target from ghost centre cell, never animating tile centres.

## 0.185.0 (191)
- Overlay capsule exact home animation
  geometry (Barney: v184 not fixed, copy exact
  home animations). Animation composables
  already shared; host differed: home root
  fixed full-surface width every state,
  overlay root filled exact window (36/92/359)
  so resizes changed layout constraints
  mid-morph/squash + at settle shrink.
  Fix: overlay CapsuleRoot requiredWidth
  fixed expanded-container width, wrapper Box
  dock-edge aligns it inside exact solid
  window (capsuleFixedRootOffsetDp); inward
  part clipped in mini/pancake, resizes only
  change clipping, never layout - home copy.
  v181 fixed width without wrapper placed
  root top-left, capsule outside exact window
  (gone); alignment is the missing half.
- Solid touchable overlay, category drag,
  scroll, pancake, Connected untouched.
  V185Test added.

## 0.184.0 (190)
- Capsule opening + retract causes audited in
  code (Barney v183 video over Amazon: solid
  overlay present, retract glitch, choppy card
  opening). (1) Retract: swapDelayMs computed
  but dead - both transitionSpec branches
  Enter/Exit None, cards swapped to pill frame
  one. Now incoming scale 0 / outgoing scale 1
  held for the delay, 1ms swap at morph end,
  no alpha (solid kept). (2) Opening:
  onSizeChanged refreshed/resized exact window
  on every measured height step mid-morph.
  Now candidate recorded during morph, applied
  once at settle; window opens at max cap.
- Solid touchable overlay, category container
  drag, scroll, pancake, Connected untouched.

## 0.183.0 (189)
- Overlay capsule back (Barney: v182 overlay
  STILL missing, video + screenshots) +
  category drag reorder fix (Barney video
  21:01: category does not move where he
  wants it, placeholder flips back, order
  unchanged).
- Overlay: v181/v182 common delta vs
  visible+solid v180 was fixed-strip root
  (requiredWidth 359dp inside 36dp exact
  window) + growth gate. Both removed: root
  fills exact window exactly as v180, growth
  gate only while overlay already visible
  (capsuleGrowthGateApplies). Animation edge
  shift fixed by latching dock edge from
  window's real on-screen location
  (getLocationOnScreen, capsuleLatchedDock
  EdgePx) then explicit X pins measured edge
  every width - never display-width maths.
  Latch cleared on configuration change.
  Solid touchable window kept.
- Category drag: per-tile gesture derived
  finger root from dragged tile's own coords;
  reorder re-slotting jumped its origin a
  cell while events/coords caught up on
  different beats, ghost centre snapped back,
  target flipped back. Rework: one gesture
  on non-moving grid container
  (categoryContainerEditGesture), hit-test
  category from tileBounds at down, finger
  root from container localToRoot stable
  whole drag. Tap/scroll/pickup/badge rules
  identical. Per-tile gesture removed from
  tile (a11y button kept).
- Scroll/pancake/Connected untouched.
  V183Test added, V182Test version relaxed.

## 0.182.0 (188)
- Overlay capsule restored (Barney: v181 overlay
  gone). Cause: v181 explicit TOP|LEFT x from
  currentBoundsPx() - service WindowManager
  metrics describe inner surface on cover
  (proven v147/v149/v150), both windows landed
  off-screen. Fix: proven gravity dock-edge
  anchoring TOP|dock-side x=0
  (capsuleOverlayGravity), no display-width
  maths. v181 fixed-strip root + growth gate
  (animation) and touchable exact window
  (solid) kept. Scroll/pancake/Connected
  untouched. Version label removed
  (Barney: his word proves the build).

## 0.181.0 (187)
- Capsule solid kept, previous animation
  restored (Barney video: v180 solid, open +
  two retract glitches back, absent in v179).
  Cause: v180 exact-rect touchable visual
  window resized CapsuleRoot layout constraints
  around morph/squash (v158-v162 failure) and
  gravity edge inset varied with exact width
  (v150/v151 settle shift); growth flip posted
  one frame could beat async resize. Fix:
  CapsuleRoot fixed strip layout (expanded
  container width x surface height, dock-edge
  aligned) inside exact solid window - resizes
  only clip, never recompose geometry; both
  windows explicit X TOP|LEFT
  (capsuleWindowXPx) pinning dock edge at every
  width; growth flip gated on layout reaching
  applied target size (180ms fallback wakeup).
  Touchable solid alpha, proxy/outside taps/
  scroll/pancake/Connected untouched. Label
  v181.

## 0.180.0 (186)
- Capsule solid, real cause (Barney: it worked
  before; regression diff v153 vs now): Android
  caps a FLAG_NOT_TOUCHABLE
  TYPE_APPLICATION_OVERLAY window's drawn alpha
  at maximum obscuring opacity for touch (0.8)
  regardless of requested alpha. v153 expanded
  window was touchable (solid); v163 split made
  visual NOT_TOUCHABLE, so every solid fill
  v166-v179 rendered at 0.8 - v179 screenshot
  measures exactly 0.80 with label proving the
  solid build. Fix: visual window touchable
  again, exact capsule rect (machine applied
  geometry, same as proxy), constant slack top
  padding, growth flip posted after resize
  (v162 sequencing). Proxy/outside taps/scroll/
  pancake/animation/Connected untouched.

## 0.179.0 (185)
- Whole capsule overlay code audited file by
  file (Barney: scan and audit all code
  connected to the capsule overlay, find the
  issue): no alpha driver remains in capsule,
  window or theme - 0.88 was pre-v175 theme
  islandBg, gone since v175; shell literal FF,
  window alpha 1/blur 0/dim 0. Real hole:
  stale-overlay check compared a const against
  itself (tautology) and nothing proved which
  build rendered a screenshot. Fix: persisted
  built-version stamp vs PackageManager
  installed version (rebuild on mismatch),
  restart via foreground service, tiny
  "Boo(k) v179" build proof under expanded
  capsule. Animation/scroll/pancake/Connected
  untouched.

## 0.178.0 (184)
- Capsule background redone another way
  (Barney: redo styling from scratch or find
  another way): native Android View with
  opaque GradientDrawable (alpha 255, literal
  ARGB) as bottom layer of every
  CapsuleSolidSurface; Compose solid stays
  underneath as belt. Pill radius 999dp.
  Animation/scroll/pancake/Connected untouched.

## 0.177.0 (183)
- Overlay capsule copies home capsule exactly
  (Barney: don't patch it, copy the style of
  the launcher one): same shared CapsuleRoot /
  SideIsland / CapsuleSolidSurface home and
  overlay; shell painted plain home way — one
  solid Modifier.background(literal, shape),
  no drawBehind triple-paint stack; overlay
  ComposeView LAYER_TYPE_NONE (home activity
  default), removing v174 LAYER_TYPE_HARDWARE,
  the last overlay-only rendering difference.
  Solid literal unchanged, animation/scroll/
  pancake/Connected untouched.

## 0.176.0 (182)
- Capsule SOLID, no alpha/transparency/nothing
  (Barney) + overlay force-restart on update:
  CapsuleShell paints one opaque literal
  (0xFF0B0B0E / 0xFFF7F7F9 by text polarity),
  reads NO theme colour at all. Suspected root
  of bleed surviving every solid fix: overlay
  service/process outliving install-over update,
  windows still composed by previous build.
  CapsuleUpdateReceiver (MY_PACKAGE_REPLACED,
  exported=false) -> restartAfterUpdate:
  running overlay rebuilds both windows fresh
  (ACTION_RESTART/rebuildWindows, dispose old,
  suppress appear); not running + enabled ->
  start fresh. Backstops: builtVersionCode stamp
  checked in onStartCommand and refreshNow
  (stale -> ACTION_RESTART). Animation/scroll/
  pancake/Connected untouched.

## 0.175.0 (181)
- Capsule SOLID background, theme transparency
  overridden (Barney: make it solid background):
  every scheme's islandBg is translucent by
  design (duo/glasslight .88, glassdark .82) —
  the .88 measured in screenshots. duoTheme now
  forces islandBg alpha exactly 1 for every
  scheme, background tint and element-darkness
  setting; CapsuleShell paints that solid colour
  (copy alpha=1 belt). Other surfaces keep
  designed translucency. Animation/scroll/
  pancake/Connected untouched.

## 0.174.0 (180)
- Capsule opacity WINDOW root (Barney screenshot
  pixels: card alpha ~0.88 exactly, fill FF, all
  layer alphas 1): full-display NOT_TOUCHABLE
  overlay window alpha-capped by platform/Samsung.
  Visual window now fixed capsule-container-width
  strip (359dp, full height, dock-edge gravity,
  never state-resized), alpha 1, TRANSLUCENT
  format (OPAQUE would black the surround),
  FLAG_HARDWARE_ACCELERATED + ComposeView
  LAYER_TYPE_HARDWARE. Shell fill painted 3x
  (0.88^3 -> >0.998 if any fill multiplication).
  Animation/scroll/pancake/Connected untouched.

## 0.173.0 (179)
- Capsule REWORKED FROM SCRATCH (Barney): new
  CapsuleShell.kt CapsuleSolidSurface — one plain
  Box, drawRect opaque literal, clip shape. No
  Material Surface, theme colour, backing Box,
  tonal/shadow, or morph fade (fadeIn/fadeOut
  removed from capsule morph). Bubbles, For now
  cards, mini pills, Undo pill all use it.
  Animation/scroll/pancake/Connected untouched.

## 0.172.0 (178)
- Capsule opacity FINAL: hardcoded solid card
  Color(0xFF101014) dark / 0xFFF7F7F9 light by
  text polarity, NO theme surface/islandBg;
  FLAG_BLUR_BEHIND + FLAG_DIM_BEHIND explicitly
  cleared both overlay windows, blur radius 0,
  dim 0; capsule shadowElevation 0; squash
  layer alpha 1 whenever not pancaked (residual
  progress cannot dim settled card). Undo pill
  hardcoded too. Scroll/pancake/animation/
  Connected untouched.

## 0.171.0 (177)
- Capsule opacity hard solid: card colour built
  Color(r,g,b,alpha=1) explicit; hard solid
  backing Box (matchParentSize) behind expanded
  bubbles; solid background on mini pills;
  alpha pinned 1 on pancake graphicsLayer
  settled, appear graphicsLayer, morph fade
  initial/target (was 0), window/view already 1.
  No settled layer can multiply card <1.

## 0.170.0 (176)
- Capsule opacity ACTUAL root: card colour was
  already alpha FF (v168), window/view alpha 1
  (v167), pancake graphicsLayer alpha 1 at rest.
  Remaining translucency drivers were layer
  alphas AROUND the card: AnimatedVisibility
  appear fadeIn (initialAlpha 0.3, restartable
  on visibility toggles) + fadeOut exit, and
  Material3 tonal-elevation overlay lightening
  every capsule Surface. Both removed: appear
  scale-only, exit instant, tonalElevation 0 on
  expanded/For now/browsing/mini surfaces,
  capsuleCardColor explicit 0xFF ARGB. Pancake
  home gate (v169) kept. Scroll/animation shape/
  Connected untouched.

## 0.169.0 (175)
- Pancake never home + solid capsule, root:
  ONE gate capsuleHomePancakedAll — home proper
  overrides user/Library/search/live inputs;
  overlay windows GONE (not empty-composed) on
  launcher/Settings/phase 0 via
  capsuleOverlayVisible; refresh() no longer
  force-shows root; userPancaked cleared on home
  proper even intent-only. Card alpha FF kept.
  Scroll/animation/Connected untouched.

## 0.168.0 (174)
- Capsule card solid opaque, no bleed (Barney:
  still transparent on overlay). Actual theme
  islandBg alpha: duo .88, glassdark .82,
  glasslight .88, others .96-.97. capsuleCardColor
  now explicit Color(r,g,b,alpha=1f) FF, plus solid
  background backing layer on expanded bubbles and
  For now cards. Scroll/pancake/animation/sync
  untouched.

## 0.167.0 (173)
- Overlay capsule truly opaque (Barney: overlay
  still too transparent / less transparent please).
  Named window contract: alpha=1, blurBehind=0,
  dim=0 on visual + touch-proxy windows, ComposeView
  alpha pinned 1, syncWindowParams compares/copies
  alpha+blur+dim+format so stale params cannot
  reintroduce translucency. Format stays TRANSLUCENT
  only around capsule; card alpha=1 from v166.
  Scroll/pancake/animation/sync untouched.

## 0.166.0 (172)
- Capsule card fully opaque (Barney: v165 scrolling
  works, pancake gone, card still too transparent).
  One capsuleCardColor alpha=1 for expanded bubbles,
  For now cards, minimised pills, Undo pill; frosted
  wash removed from minimised pills (theme islandBg
  is .82-.97 in glass/other schemes, pills used it
  raw). Scroll/pancake/animation/sync untouched.

## 0.165.0 (171)
- Scroll wins true-tap only, no pancake home,
  Intent Network naming, menu/comment audit.

## 0.164.0 (170)
- Capsule scroll intention + dots fit (Barney:
  v163 connected/animation spot on; card barely
  detects scrolling, reads as tap-outside retract;
  many dots stretch card). Expanded swipe threshold
  40->24dp, For now footer gets same swipe (no
  fall-through to catcher), dots windowed max 7
  around selected. Animation/windows/sync untouched.

## 0.163.0 (169)
- Overlay capsule clean combine (Barney: expanded
  chopped + minimal->pancake retract glitch STILL,
  perfect until v157, v158 touch fix broke it).
  Visual: fixed full-display window again
  (v151-v157), CapsuleRoot inside exactly like
  home (anchor top padding, dock-edge alignment),
  FLAG_NOT_TOUCHABLE in every state, size/gravity
  never change with capsule state (re-latch only
  fold/rotate) — nothing resizes/clips under the
  morph/squash. Touch: separate transparent proxy
  window exactly the visible capsule rect (v162
  exact dims, machine applied geometry, gravity
  TOP|dock-side, y=anchor-slack) forwarding the
  whole stream into CapsuleRoot at the same
  physical pixels (offset from both windows' real
  on-screen locations, cached per gesture);
  pancake fallback + ACTION_OUTSIDE retract
  unchanged (reply typing exempt). Middle taps
  pass by construction; no reflective touchable
  region anywhere (not honoured on his Samsung).
  Dead reflective-region/fallback/pending-flip
  code deleted. Home capsule/taskbar untouched.
- Sync Keystore audit: sign/agree identity +
  profile AES keys explicitly non-auth-bound
  (setUserAuthenticationRequired(false),
  setInvalidatedByBiometricEnrollment(false)) —
  biometric enrolment/lockscreen change cannot
  permanently invalidate them. Dead/corrupt entry
  (missing/wrong-type cert/entry, or
  InvalidKeyException incl. permanently-
  invalidated/user-not-authenticated, or
  UnrecoverableKeyException on probe/use) now
  safely regenerates once + retries, publish hash
  resets on identity change; other faults never
  delete a key. Dead profile key: blob+stamp
  cleared so the Vault record re-applies.
- Installs over v162; no permission/endpoint/
  default/gesture change. No Play push.

## 0.162.0 (168)
- Overlay capsule = exact home capsule code/
  animation (shared CapsuleRoot, unchanged),
  hosted so nothing resizes under it. Root
  causes in v158-v161 exact-window scheme:
  (1) growth race — mode/phase flip recomposed
  expanded/minimised inside the still-small
  window, async WM resize landed mid-morph
  (chopped/glitched expanded + summon);
  (2) expanded card height measured DURING the
  expand morph (machine.transitioning is false
  on growth), window height chased the morph;
  (3) card/pill flush at window top, 10dp
  shadow + pancake strip (-14dp) clipped;
  (4) dock edge via gravity until a layout
  latch landed — width-dependent Samsung inset
  moved the edge at settle (pancake retract
  jump); (5) anchor Y dp-truncated.
  Fix, one scheme: visual state sequenced
  after window growth lands (layout listener,
  2-frame fallback), shrink flips immediately
  and shrinks at settle as before; measure
  only settled expanded (never morph/squash);
  constant 14dp top slack/padding + 10dp
  expanded bottom slack (shadow inside window,
  content on home anchor line); explicit
  TOP|LEFT physical X from current bounds in
  every state, no latch/gravity; exact anchor
  px Y. Settled widths = v158 exact visible
  capsule (middle taps pass); For now mini
  stays icon-sized (92dp rail).
- Communicator no-answer: contract verified
  identical in all three apps (authorities
  com.walhsys.{foldduo,bookbrowser,
  intentlocker}.provider, sync-hello/sync-prove/
  ping, extras, cert pins, service/receiver
  class names) — no-answer means IPC never
  reaches sibling code (stopped/deep-sleep/
  cold process), and v161's fire-and-forget
  wake + fixed 700ms sleep could neither prove
  delivery nor wait out a cold start. Now:
  ordered-broadcast wake with delivery proof
  (1.5s), provider ping-poll until answered
  (4s, retry wake+2.5s), authority-form
  provider call, binder bind=false + exception
  message detail, and the reject detail carries
  stopped=/wake=/ping= facts. Launcher
  provider ping + unknown methods always
  answer code+reason (never silence).
- Installs over v161; no permission/endpoint/
  default/gesture change. No Play push.

## 0.161.0 (167)
- Minimised For now capsule is icon-sized, same
  as a notification (Barney): one 22dp app icon
  (browsing-only: sparkle alone) in the same
  pill, centred in the 92dp rail on the dock
  column. Label/sparkle row gone; purple
  suggested border stays; name/host in the
  expanded card + accessibility label.
  CAPSULE_INTENT_MINI_WIDTH_DP = rail width, so
  home container and overlay window agree.
- Capsule overlay covering search fixed at the
  root: the intent-only dwell re-armed itself
  at expiry (the wakeup refresh ran with phase
  still minimised), so the For now pill never
  pancaked over other apps. Dwell now arms only
  on the phase-0 crossing; at expiry it
  pancakes like a notification.
- Communicator no-answer fixed at the root:
  after an install-over update a sibling app
  stays in Android's stopped state until
  launched, and provider/binder probes cannot
  start a stopped app — genuine apps answered
  with silence. The probe now wakes the sibling
  first (explicit broadcast including stopped
  packages; receiver ignores wake-only), waits,
  then handshakes, with a longer second retry.
  Handshake servers always answer code+reason
  (provider + binder exceptions included), and
  the advanced reject log carries the exact
  failure detail beside the reason code.
- Installs over v160; no permission/endpoint/
  default/gesture change.

## 0.160.0 (166)
- Launcher icon back to the previous version
  (v158 ghost/book foreground + monochrome,
  restored exactly; the v159 function-first
  icon is gone).
- Intent Profile sync unified on the canonical
  contract shared by all three apps: category
  shared.intent.profile, id "intent-profile",
  fields exactly {v:"1", ct, wraps} ciphertext
  only. ct = Vault serialisation ("1
  b64url(name) b64url(homeAddress)
  b64url(workAddress) b64url(phone)
  b64url(email) updatedAt") AES-256-GCM
  pwEncrypt format, AAD
  shared.intent.profile/intent-profile; wraps
  tried with the launcher sync agree Keystore
  key (HKDF/AAD book-pw-sync-wrap/1, as
  passwords). Legacy receive only:
  shared.profile/intent-profile (its own AAD)
  and the v159 plaintext-field id "profile"
  (migration, never published). Filter keeps
  ciphertext fields only (legacy plaintext
  survives the receive filter to be consumed
  once, never store-and-forwarded); wipe covers
  both categories. LWW/tombstone as before, with
  the tombstone stamp now kept so older records
  cannot resurrect a cleared profile; a refused/
  undecryptable record does not advance the
  stamp. Encrypted at rest as before (Vault
  serialisation inside the Keystore blob; v159
  blob still loads). Values never logged.
- Capsule overlay clean rework (Barney video:
  expanded glitch + minimal->pancake retract
  glitch returned). Root cause: v158's exact
  window left three geometry drivers changing
  at different beats around the home-identical
  morph — (1) per-state window width placed by
  dock-edge gravity, whose Samsung edge inset
  is width-dependent, so every settle shrink
  moved the dock edge; (2) internal top padding
  flipping anchor<->0 against window Y
  0<->anchor, synchronised only by hope with
  the async WindowManager resize (one
  mismatched frame jumps the pill by the whole
  anchor); (3) window alpha flipping with
  expanded. Reworked, not patched: one geometry
  scheme owned by the CapsuleMotionMachine's
  applied state alone — window Y = anchor and
  top padding constant 0 in every state,
  explicit fixed dock-edge X latched once per
  surface from the attached window's display
  (width changes grow/shrink inward only),
  constant alpha, measured card height sizes
  only the bottom edge and is forgotten once
  settled non-expanded. v158 touch bounds
  preserved exactly (same widths/heights at
  the same anchor, tap-through elsewhere,
  tap-outside retracts); home capsule/taskbar
  untouched. State-machine tests: sequence
  expanded->minimal->pancake->summon->expanded
  both dock sides/orientations with dock-edge
  invariant, no double-play, interrupt/reverse,
  dwell stale-epoch no-op.
- Communicator one-truth status (Barney
  screenshots 05:08: Browser live / Launcher
  couldn't verify / Vault connecting for the
  same reality): Connected · live only after a
  mutual verified exchange (HELLO -> challenge
  -> PROVE verified -> signed ACK
  BOOKAUTO1-ACK verified by the initiator; both
  sides record joined + lastVerifiedAt). Ping
  alone is never live; a stale join record alone
  is Connecting. Opening Sync runs a fresh
  foreground probe to both siblings, bypassing
  join backoff and re-probing joined peers,
  status updates in place. Couldn't verify only
  after a fresh probe failure (15 min) or a
  just-checked cert mismatch, with plain reason
  code (proof-failed/cert-mismatch/paused/
  timeout/no-answer, also in the reject log);
  stale failures expire and reset on success
  and on app update. Root-cause fixes vs
  Browser/Vault (exact contract:
  intent-locker/docs/one-truth-communicator-
  contract.md): (1) server caller check gains
  the getPackageUid==callingUid fallback both
  siblings already had (binder HELLOs could be
  refused "unverified" when getPackagesForUid
  is visibility-filtered); (2) one route per
  attempt — provider first, binder only when
  the provider never answered (double
  provider+binder HELLOs fed the pending race);
  one fresh retry on proof-failed/timeout/
  no-answer only, never paused/cert-mismatch;
  (3) pending is exact-nonce: an unknown echoed
  nonce answers timeout and touches nothing
  (latest-pending fallback cascaded
  proof-failed, rejected foldduo), stale
  pendings pruned; status rendering never
  logs; headline live only when every
  installed sibling is live. Bare code 1 from
  older
  siblings still accepted; a present ACK that
  fails is proof-failed, never live.
- V159Test profile tests updated to the new
  contract; V160Test decrypt/legacy/tombstone +
  one-truth status/handshake ACK with software
  keys. No Play push.

## 0.159.0 (165)
- Communicator status clear per sibling: Connected
  · live / Connecting… / Couldn't verify (+ plain
  refusal reason) / Paused / not installed, from
  persisted handshake outcome (siblingLink) +
  cert/joined facts. Pure siblingLinkStatus.
- Intent Profile data category shared.intent.profile
  (id "profile", fields name/homeAddress/
  workAddress/phone/email allowlist in filter):
  receive from verified auto peer, LWW + tombstone
  clear, stored AES-256-GCM Keystore-encrypted,
  masked in Sync > What syncs, reveal/copy only
  after fresh step-up, toggle off crypto-shreds.
  intentProfileSuggestions() for autofill surfaces
  (explicit tap only, never auto-submit/learned).
  Wipes with synced-settings/everything epochs.
  Launcher never publishes/edits the profile.
- Stolen-device revoke: signed revocation record
  (protocol §6 wire format) per paired device,
  step-up gated, pairing removed, gossiped to auto
  peers; incoming revocations persisted forever,
  revoked-origin updates after revokedAt rejected
  in consume (wipe/revocation always travel).
- Master-key step-up spec/UI hooks:
  docs/MASTER_KEY_STEP_UP.md; StepUpAction policy
  (fresh every time, zero grace), shared
  promptStepUpAuth (wipe delegates to it). Honest
  limit: master key lives in Intent Vault; the
  launcher gates its own sensitive actions only.
- Function-first icon: ghost + dock pill + home
  dot (foreground + monochrome), safe-zone kept.
  Preview out/book-icon-v159-preview.png.
- v158 capsule fix / home baseline untouched.
  HU strings. V159Test. No Play push.

## 0.158.0 (164)
- PRIORITY: overlay window is exactly the visible
  capsule (pancake 36x72, mini pill, expanded card
  column measured, hidden 1x1). Fixed full-display
  window + reflective touchable region removed from
  touch path — not honoured on Barney's device,
  middle taps blocked. Pass-through by construction.
- Sync status Connected · live / Connecting…;
  Intent Vault naming everywhere.

## 0.157.0 (163)
- Coordinated communicator (URGENT, browser
  rejecting launcher identity): identity
  investigation — pairingCode/parse identical
  launcher vs browser (byte-for-byte modulo
  helper names), syncEnabled/auto defaults ON
  both apps, launcher manifest already had
  <queries> + QUERY_ALL_PACKAGES. Remaining
  refusal roots: (1) getPackagesForUid /
  getPackageInfo package-visibility filtering
  on the sibling side, (2) per-package single
  pending challenge clobbered by concurrent
  HELLOs from the same genuine sibling.
  Fix: shared provider contract all Boo(k)
  apps — authorities <package>.provider,
  call sync-hello/sync-prove/ping, extras
  claimedPackage/pairingCode/nonce/proof ->
  code/reason/pairingCode/proof/nonce;
  getCallingPackage is system-supplied and
  visibility-proof; cert pin (any presented)
  + signed challenge unchanged. Client tries
  provider first, bound SYNC_SERVICE fallback
  for older siblings. Server core shared by
  service+provider; pending keyed
  claimed|nonce, PROVE echoes nonce (old
  clients fall back to latest slot).
  <queries> now packages + provider
  authorities for both siblings. Registry:
  all 3 apps syncService=true (Vault full
  peer) + providerAuthority. Publish + wipe
  broadcast to every auto peer, not browser
  only.
- Capsule touch hogging: expanded region
  bounded to card geometry (surface width
  via capsuleExpandedGeometry + inset,
  anchor + expanded max height + 72dp slack)
  instead of 359dp x full-height column.
  Tap-outside retract unchanged; home
  capsule/taskbar untouched.
- Gesture data hooks: opt-in (default OFF)
  on-device aggregate counts only
  (fired/blocked/cancelled per gesture id;
  no positions/timings/apps), Settings >
  Gestures summary worst-blocked first +
  reset, describe-it keywords, cleared by
  Wipe. Hooks: swipe down/up fired+blocked,
  double-tap, long-press edit, pinch edit.
- Queued audit, nothing parked: sync
  settings/Intent home (v156), Support tip
  (v155/156), wipe (v156), describe-it deep
  settings (v147+156), browsing For now
  (v153), M1 tokens (v147), expanded width
  (v147, touch bound above), tap-outside
  (v153/156) verified present; gesture
  hooks + communicator were the gaps.
- HU strings. V157Test. Play pack updated.

## 0.156.0 (162)
- Settings taxonomy (HQ): Sync + Your data move
  into the Intent Engine menu — Privacy &
  learning leaves are now Wipe my data (first),
  Intent Engine (suggestions, then Sync, then
  Your data sections on one page), Learning &
  interests, Locked apps. No duplicate leaves;
  privacy/sync, privacy/data, sync, data deep
  links resolve to privacy/intent pointers;
  keywords merged onto the Intent leaf so
  settings search + describe-it still find sync,
  export/import, devices, QR, vault, data.
- Wipe my data (Barney spec + sync-protocol
  §15): 3 levels — forget learned; wipe synced
  data per category (passwords/2FA plainly
  labelled, never in level 1); wipe everything
  + revoke pairings + destroy sync keys +
  fresh identity. Flow: pick -> plain summary +
  export offer -> fresh stored-PIN or strong
  biometric/device-credential confirmation
  (even if unlocked; neither enrolled = setup
  route, never unauthenticated) -> level 3
  types WIPE, levels 1-2 confirm dialog.
  Cancel/fail wipes nothing, choices kept.
- Epoch propagation: signed shared.wipe epoch
  record {v,epoch,categories,at,level} +
  per-namespace tombstones, published to
  same-device Boo(k) apps overriding sync pause
  for the wipe only; consume is epoch-first
  with stale-package guard (pre-wipe records
  rejected, new data lands). Epochs kept
  forever in book_sync (device-only in Backup).
  Launcher wipes what it holds (learned profile,
  describe-it counts, suggestion records,
  suppressed hosts); other categories wipe in
  the holding app on epoch arrival, status
  stated plainly. Honest limits in UI (own
  export files, offline device).
- Discoverability: first Privacy row, line on
  Intent page Your data section, describe-it
  "wipe my data / delete everything / forget
  me" -> privacy/wipe. HU strings. V156Test.
  Play pack updated.
- Handshake spam (HQ screenshot, browser
  rejecting launcher identity repeatedly):
  join backoff per sibling (1m/5m/15m/1h cap,
  persisted, explicit Sync now forces),
  reject-log dedupe (browser mirror). Cert
  check already any-presented-cert (v155).
- Capsule touch region (HQ video, Muse app
  hogged): expanded region shrunk from whole
  window to visible card column only;
  tap-outside retracts via ACTION_OUTSIDE and
  the tap reaches the app underneath.
  Minimised/pancake/hidden regions already
  pill/strip/empty; taskbar trigger audited
  NOT_TOUCH_MODAL strip only.
- Refusal codes (protocol amendment 23 Dec):
  server paused/unverified/bad-identity/
  proof-failed, client plain status, explicit
  component bind + BIND_IMPORTANT (browser
  v0.9.4 mirror).
- Support page: duplicate Support headings
  removed (card title only), tip buttons
  single-line, £10 no longer wraps/clips.

## 0.155.0 (161)
- Sync page as detailed as browser (Barney
  23 Dec 17:33 screenshot): status + last sync +
  Sync now, Boo(k) apps on this device incl.
  Intent Locker (cert-pinned registry, presence
  only), Your devices, Add a device QR/code +
  check-words + paste-to-trust (shared protocol
  pairingCode, QrCode encoder ported), What
  syncs toggles (browsing in / launcher out,
  gated in publish/consume).
- Verification fix: warning "could not be
  verified" for genuine browser. Causes: racing
  joins overwrote single pending challenge;
  only first presented cert checked. Fix:
  join lock + retry, per-package pending map,
  all signers + rotation history vs pin,
  impostors still rejected, calm connecting
  status, stale warning suppressed.
- Settings review: export/import moved Your
  data -> Sync, pointer left, keywords moved,
  no duplicates. Support wording: Support
  Boo(k), voluntary tip buttons (£1 tip etc),
  no features locked ever, zero user-facing
  coffee wording (Play products/merchant still
  Console blocker). HU strings. V155Test.
  Play pack updated.

## 0.154.0 (160)
- Dead Settings menus (Barney videos 23 Dec
  16:16): Pop-ups + Intent Engine first rows
  dead, lower rows worked. Root cause:
  SettingsActivity never set a foreground
  flag; MainActivity.onStop cleared
  launcherForeground, so overlay capsule +
  taskbar trigger floated over Settings and
  touch strip/region ate first-row taps.
  Fix: IslandState.settingsForeground set in
  SettingsActivity onResume/onPause (+
  notifyChanged), folded into overlay phase/
  touchable rect/composition and taskbar
  suppression. Every tree leaf audited vs
  DetailPane renderers (all covered);
  detail pane opaque, direct switch, no
  crossfade text overlap.
- Obvious Sync settings: Privacy & learning
  > Sync leaf (Your devices, Browser auto-
  recognised, pause/off, add-device QR
  parked honestly). Buried Intent Engine
  toggle replaced with pointer. HU strings.
  V154Test. Play pack updated.

## 0.153.0 (159)
- Overlay tap-outside retract (Barney 23 Dec
  14:50: extended capsule does not retract
  to minimal on outside click). Catcher/
  guard home-proven; taps never reached it.
  (1) Region mode: setPhase forced internal-
  insets recompute via updateViewLayout with
  IDENTICAL params — a WM/ViewRootImpl no-op,
  so dispatch expanding touchable region to
  full window may never run; region stayed
  pill-sized expanded, outside taps passed
  to app. Fix: window alpha encodes expanded
  (capsuleWindowAlpha 0.999/1.0) in
  windowParams + setPhase compare/assign, so
  expand/minimise flip is a real params
  change forcing insets dispatch; geometry/
  size/gravity untouched, no resize/flight.
  (2) Fallback constant-width column cannot
  see outside taps: FLAG_WATCH_OUTSIDE_TOUCH
  added, root listener ACTION_OUTSIDE ->
  capsuleOutsideTouchRetracts(phase,expanded,
  replyEditing) -> tapOutsideExpanded()
  (reply exempt; inside column catcher full
  height already). After retract region/
  strip pill-sized, taps reach app. V153Test
  alpha/guard/region/version. Play pack
  updated.

## 0.152.0 (158)
- HOTFIX v151 crash (Barney, Android 17
  SM-F971B, 23 Dec 14:00): reflective
  OnComputeInternalInsets proxy read public
  `touchableRegion` field by exact name;
  Android 17 renamed/removed it,
  NoSuchFieldException escaped proxy
  uncaught (UndeclaredThrowableException)
  and crashed launcher. Fix: install-time
  probe discovers Region field by name
  variants/type (capsuleRegionFieldName)
  + setTouchableInsets setter/int field,
  walking hierarchy, setAccessible;
  callback fully catch-Throwable guarded,
  region rect set before declaring
  TOUCHABLE_INSETS_REGION, failure marks
  broken + posts refresh, never throws
  through traversal. Fallback reworked:
  constant expanded-container WIDTH all
  states + strip height mini/pancake, full
  expanded, 1dp hidden
  (capsuleFallbackWindowDimsDp) — gravity
  inset cannot move, v150 flight cannot
  return; per-state-width fallback deleted.
  Fixed-window animation otherwise
  unchanged. V152Test discovery/fallback/
  version. Play pack updated.

## 0.151.0 (157)
- Capsule fixed-size window (Barney 23 Dec
  13:02 + two videos: launcher perfect,
  overlay Amazon glitched again). Frame-dense:
  expanded card same frame both videos
  (left ~255px, right ~1035px/1080); home
  pill rests inset; overlay pill lands
  flush/cut only after window shrinks to
  mini width, pancake vanish/reappear on
  36dp shrink — gravity inset is width-
  dependent. Fix combines proven parts:
  v150 gravity TOP|dockside x=0 + window
  size FIXED at expanded full-display
  geometry in ALL states, latched per
  surface (re-latch only on configuration
  change); CapsuleRoot fills it like home.
  Touch: supported OnComputeInternalInsets
  TOUCHABLE_INSETS_REGION = capsule area
  per state (full expanded catcher, pill
  mini, 36dp strip pancake, empty hidden,
  Undo union); setPhase forces insets
  recompute on rect change with identical
  geometry. Exclusion rects edge-anchored
  in fixed window. V151Test latch/region/
  exclusion/version. Play pack updated.

## 0.150.0 (156)
- Capsule placement rework (Barney video
  23 Dec 12:27: home capsule correct; over
  Amazon only mid-edge taskbar sliver, no
  pancake — v149 did not land). Service-context
  currentWindowMetrics still describe inner
  surface on cover, so explicit TOP|LEFT x
  again placed mini/pancake off cover edge.
  Fix: NO display-width placement maths.
  Window gravity-anchored TOP|RIGHT/TOP|LEFT
  x=0 (taskbar-trigger placement, visible in
  same video); shared CapsuleRoot fills window,
  edge-anchored content like home; requiredWidth
  + compensating offset + appliedKind recompose
  removed. Stale larger expanded window harmless
  (dock edge flush, excess inward off-screen).
  Carbon-copy animation/Motion Engine/weather/
  For now pill preserved. V150Test gravity,
  dock-edge invariance, pancake=trigger
  visibility, version. Play pack updated.

## 0.149.0 (155)
- Capsule placement fix (Barney video: no
  pancake over Amazon; notification capsule
  mid-screen cut in half). Root cause:
  capsule window sized/placed from
  maximumWindowMetrics (largest display/
  orientation — inner while on cover,
  landscape on portrait slab) with v147
  explicit TOP|LEFT x + v148 root offset:
  mini/pancake x beyond cover width
  (invisible), expanded inner-width window
  offset cover-width root right (mid-screen,
  clipped). Fix: currentWindowMetrics bounds
  of display in use as ONE source for
  expanded size, window x, surface dp and
  root width/offset (exact px/density, no
  rounded dp); maximum bounds never used for
  capsule. Carbon-copy CapsuleRoot/animation,
  weather, For now pill preserved. V149Test
  real widths cover 1080/inner 1768/slab
  both orientations, both dock sides.
  Play pack updated.

## 0.148.0 (154)
- Overlay capsule carbon copy (Barney: retract
  glitch exactly as v147; direction: rework
  whole overlay capsule animation to carbon
  copy of launcher). Alignment audit exact
  values: morph AnimatedContent contentAlignment
  TopStart/TopEnd (since v101, not Compose centre
  default), outer morph Box TopStart/TopEnd,
  PancakeTransition container TopStart/TopEnd,
  expanded Column Start/End, squash/appear
  transformOrigin dock-edge. Only centre left:
  settled pill/sliver centring inside fixed
  rails, identical both surfaces, never a morph
  driver. Structural difference was ROOT width:
  home full-surface every state, overlay window
  width per state coercing/re-anchoring internal
  containers on resize racing morph. Fix: ONE
  shared CapsuleRoot (same dimensions/alignment/
  padding/order/drivers) composed by home and
  overlay; overlay host requiredWidth(surface) +
  compensating offset (capsuleRootOffsetXDp,
  appliedKind compose state) so root internal
  geometry = home geometry at any window width,
  window only clips invisible inward area.
  Explicit align on AnimatedContent + pancake
  layers. Motion Engine one driver, describe-it,
  For now preserved. Play pack updated.
- For now capsule with zero notifications:
  shared CapsuleIntentState pick probed home +
  overlay, minimised sparkle pill tap-expands
  to card, dwell/pancake rules unchanged,
  never auto-expands, toggle/pause/evidence
  gates unchanged (capsuleIntentOnlyShown
  tested).
- Weather infinite loading after phone update +
  cache clear: memory-only cache lost last
  weather/coords, last-known location empty,
  fetch null with no retry scheduled. Fix:
  persisted stale weather/coords shown at once,
  timed getCurrentLocation (fused/network/
  passive, 8s) backing up last-known, HTTP
  8s + status check, 60s failure backoff with
  scheduled 30/60s retry while composed,
  tap-to-retry state (weatherUiState, tested),
  permission rechecked on resume. New string
  translated x19.

## 0.147.0 (153)
- Capsule overlay anchor geometry (Barney:
  animations not fixed, exactly as v146 —
  repeated failure, geometry proved not
  tweaked). Frame-by-frame: home root Box is
  fixed full-width TopEnd/TopStart, container
  dock-side edge = root edge in every state.
  Overlay window width changes per state
  (full expanded / mini / 36dp pancake) and
  was placed gravity TOP|RIGHT x=0, so its
  anchor edge was width-dependent system
  placement (full flush, small inset) — the
  flight at morph landing and bounce at the
  settled shrink. Fix: explicit TOP|LEFT + x
  via capsuleOverlayWindowXPx, anchor edge
  invariant at every width both dock sides
  (unit-tested); window fixed during
  morph/squash, one settled shrink removing
  only inward invisible area. Settled
  calibration Y-move and small-window
  blur-behind step removed; overlay container
  single Box identical to LauncherCapsule
  root; SideIsland sized from actual surface
  dims, not service configuration.
  Describe-it search / For now card preserved.
- Brick M1 (Motion & Visual Engine): shared
  BookMotionTokens + MotionPolicy folded in,
  values identical to existing ladder/springs/
  radii, capsule morph duration and a11y
  collapse now read from them. Invisible,
  screenshot-identical, no behaviour change.
- Deep settings describe-it: Android Settings
  intents (Brightness/Display, Wi-Fi,
  Bluetooth, Accessibility, Sound, Battery,
  Notifications, Apps, Security, Wallpaper,
  Location, Language, Date & time) plus every
  Boo(k) settings leaf indexed; explained best
  match first ("screen brighter" ->
  Brightness), category-only app matches
  filtered down.
- Brick M3 (HQ urgent): overlay capsule on
  CapsuleMotionMachine (MotionEngine.kt) —
  one driver for state/epoch/dwell/applied
  window geometry; all postDelayed transition
  timers deleted (morph-hold safety, retract,
  deadline tick, raise retry, calibration);
  dwell wakeup epoch-guarded, settle accepted
  only from the owning segment (squash for
  pancake, morph for minimised), shrink once
  on settle, pending raise on settle. Home
  capsule untouched reference, identical
  260ms morph / 300ms squash, no springs.
- Expanded width tidy: container 380 -> 359dp
  (card max 340 + inset 19 exact, 21dp stale
  slack removed); For now card unchanged,
  settled position/width identical.
- Intent everywhere: describe-it Best matches
  and plain search described band now take
  IntentStore.searchBoosts (tie-break band
  only) and honour suppressedPackages.

## 0.146.0 (152)
- Capsule overlay timing (Barney videos 22 Dec
  23:00, overlay vs launcher): launcher retract
  perfect — expanded morphs once to minimised
  and stays. Overlay landed minimised then
  almost immediately pancaked, reading as a
  double animation. Root cause timing, not the
  shared stack: automatic live retract set
  overlayPancaked with the mode flip (v59/v104
  straight-to-pancake), and plain minimise
  armed the dwell deadline at the flip so the
  260ms morph ate into it. Fix:
  capsuleMinimisedDwellDeadlineMs = flip +
  morph + full dwell; minimise() gains
  explicitPancake — only swipe/long-press
  pancakes immediately, automatic retract and
  tap-outside land minimised and dwell, then
  one squash at the deadline. Library summoned
  dwell likewise measured from landing.
  Ringing stays full, home proper arms no
  deadline, shared capsule stack / For now
  card / rotation / taskbar untouched.
- Pancake bounce (Barney correction): sliver
  scaleX growth removed — it grew leftwards
  while the capsule squashed rightwards, then
  the window shrink landed it, bouncing back
  once. Sliver fades in at final edge geometry,
  same right edge expanded/minimised/pancake,
  one morph + later one squash, no spring/
  overshoot anywhere in the path.
- Describe-it search (Barney: go with it in
  v146): natural-language intent search in
  device search + Library ranking — describe
  the need ("edit my photos", "connect my
  headphones", "wake me up"), concept table
  maps everyday words/use-case phrases to app
  labels/categories/packages, settings
  shortcuts and category chips, typo tolerant,
  Best matches explained, For now/web provider
  surfaces unchanged beside it. Learning stores
  concept->chosen package counts only, capped,
  same consent, cleared on Intent reset, never
  the raw query, no telemetry/permission.
  Tutorial + Intent settings examples.
  Cross-reference: browser describe-it parity
  named as its own next brick, concept table
  is the shared source to port.
- For now capsule card layout (Barney
  screenshot): reason wraps in full (was
  clipped "Usually after My"), header/close
  and Why this? on their own rows, icon/text
  aligned, surface/radius/frosted glass
  matching the notification bubbles with the
  Suggested purple border + sparkle header
  (was borderless), same margin/width
  as the notification stack. Same
  launcher/overlay.
- Preserved: no dock while search, built-in
  status bar, swipe only pancakes, no split
  screen, direct install-over, defaults/
  visuals/Intent unchanged, no new
  permission/endpoint/telemetry.

## 0.145.0 (151)
- Capsule: Barney explicit instruction — "Just
  copy from the launcher's capsule animation
  those are good." The v144 one-progress overlay
  axis (OverlayCapsuleMorph, capsuleOverlay*
  geometry, overlayProgress branch in SideIsland
  with home drivers switched off, half-unit
  appear offset) is DELETED. Overlay now hosts
  the identical home stack: CapsulePancakeTransition
  (one squash Animatable 300ms, both layers)
  wrapping SideIsland (AnimatedVisibility appear
  280ms, summonScale armed only on home return
  via homeSurface, morphTransition
  updateTransition + AnimatedContent clipped
  SizeTransform 260ms, swap end/start, no
  crossfade), same IslandState, same widthIn cap,
  capsuleAppearAnimated shared arming. Window
  fixed during morph, one shrink on driver
  completion (morph falling edge / squash
  onSettled), squash re-arms hold from real
  start, 760ms safety only. Refresh/raise/
  calibration/rotation replay nothing (same
  composition, suppressAppear on raise, surface
  tick recomposes side/anchor only).
- Rotation with taskbar out (Barney video
  22 Dec 21:00): portrait bottom dock -> landscape
  side dock/search/handle misplaced + ghost rail
  -> portrait bottom dock overlaying list then
  retracting to handle. Root cause: full shown
  window explicit portrait px never rebuilt
  (only composition dockPos flipped), rail key
  dockPos/band without surface bounds, trigger
  resized in place via updateViewLayout
  (frame-animated ghost), Library activity
  recreated on rotation (slide replay, stale
  exclusion), auto-hide expiring mid-rotation.
  Fix: geometry keys incl. surface bounds for
  full/rail/trigger windows; key change rebuilds
  fresh (old alpha-0 first, exactly one copy,
  slide settled at rest, trigger centred on
  dock); slide-out settles cleanly on rotation,
  submenu closes, auto-hide restarts; Library
  configChanges + onConfigurationChanged
  re-applies window exclusion, slide/scroll
  preserved; capsule surface tick.
- Expanded height (Barney screenshot 22 Dec:
  YT Music card compressed, Muse card thin
  strip): v144 container imposed estimated/
  measured endpoint height on the two-bubble
  column, coercing bubble two. Home stack has
  no such constraint (full-screen overlay
  window, width cap only); shared
  CapsuleExpandedBubbles now also scrolls
  internally when both bubbles exceed max
  height (enabled only on overflow, swipe-cycle
  untouched when it fits) — full-height cards,
  home and overlay identical.
- Intent Engine in capsule: one For now/
  Continue smart card under notification bubbles
  in expanded capsule (shared SideIsland, home +
  overlay identical, inside scrollable column).
  Existing IntentStore ranking/feedback/settings
  reused; evidence threshold (reason != NEW,
  evidence >= 2, confidence >= .25), Finance/
  Health/locked/hidden/in-capsule excluded,
  notifications primary, no auto-expand, no
  minimised indicator/clutter, inline Why this?/
  Not now/Don't suggest (overlay-safe, no
  dialog), tap opens via launchApp. New
  intentCapsuleEnabled toggle (Settings Intent
  Engine, Backup LANGUAGE_LEARNING; profile
  still excluded export/backup), tutorial step,
  new strings x19. Dock/Library/search surfaces
  unchanged (already Intent-ranked).
- Preserved: no dock while search, built-in
  status bar, capsule swipe only pancakes, no
  split screen, direct install-over, v142 exact
  home geometry, v140 edge slide, Dávid slab
  height, defaults/visuals/Intent unchanged, no
  new permission/endpoint/telemetry.

- Parked as the next named brick (not in v145, to avoid destabilising the capsule/rotation fixes): natural-language intent search — describe what you are looking for across apps/actions/settings/categories/For now/web provider, with synonyms/use-case phrases, typo tolerance, explained matches and on-device learning from the chosen result, no raw-query telemetry; browser search parity to be cross-checked when that brick is built.

## 0.144.0 (150)
- Capsule overlay CLEAN REWORK, fourth failure
  (Barney video 22 Dec): extended cards retract,
  then the minimised pill animates again
  separately — two animations. Root cause: two
  sequenced drivers over other apps —
  SideIsland's AnimatedContent + SizeTransform
  morph (260ms, delayed fade swap) THEN
  CapsulePancakeTransition's squash Animatable
  (300ms), sequenced by morphRunning/
  onSquashStart; with the pop-up deadline
  already expired the pill landed and
  immediately animated again into the pancake.
  Stacked: AnimatedVisibility appear fade/scale,
  summonScale, container flip on morph end,
  window shrink, calibration, raise retries.
- Overlay capsule is now ONE animation: a
  single progress Animatable on one axis
  (0 expanded, 1 minimised, 2 pancake) drives
  container width/height, corner radius,
  content alpha, swap thresholds (exactly one
  content composed, never co-drawn), pancake
  squash scaleX and centre translation
  (capsuleOverlayGeometryAt, pure/tested).
  Auto/tap-outside/swipe/summon/interrupt/
  reverse only retarget the same Animatable
  from its current value; expanded->pancake is
  one 600ms tween through minimised geometry,
  no dwell, no second play. No AnimatedContent/
  SizeTransform/crossfade/nested animate*AsState
  in the overlay morph; appear is the same
  progress starting a half-unit out.
- Window fixed during the morph, exactly one
  shrink when the progress completes
  (morphSettled for mini and pancake; 760ms
  safety hold only, longer than the longest
  tween). Endpoints frozen during a morph
  (measured expanded height applies once
  settled), anchored settled edge both dock
  sides, canonical icon order unchanged.
- Home capsule path unchanged (proven):
  CapsulePancakeTransition + SideIsland morph
  untouched; SideIsland parameterised with
  overlayProgress so the overlay renders the
  same content branches with its drivers off.
  Swipe only pancakes, ringing stays full, home
  never auto-pancake, Undo/dismiss unchanged,
  capsule above taskbar/Library, v142 taskbar
  exact geometry + v140 slide, Dávid height,
  no dock while search, built-in status bar,
  no split screen, defaults/Intent unchanged.

## 0.143.0 (149)
- Capsule retract double animation, third failure
  (Barney video 22 Dec over Files, v142):
  extended->minimised in the overlay showed the
  minimised pill already at the top while the
  expanded cards still showed below fading —
  duplicate pills/icons, double action. Root
  cause traced frame-by-frame through every
  driver: the AnimatedContent crossfade v126
  reintroduced / v140 delayed (fadeIn 60ms
  delay + 200ms, fadeOut 200ms) co-drew the
  incoming pill at its final corner with the
  outgoing cards inside shrinking clipped
  bounds that stay taller than the pill for
  most of the 260ms morph. v125 had removed
  exactly this; the comment still said "no
  crossfade" while the code faded. Removed for
  good (CAPSULE_MORPH_CROSSFADE=false): one
  clipped size morph, content swaps once —
  expand at morph start (cards revealed by
  growing bounds, proven home path), retract
  at morph end (cards opaque in shrinking
  bounds, pill only at final bounds, same
  anchored corner, canonical icon order).
- Overlay-only second settle steps removed:
  containerExpanded 320ms timer flip replaced
  by derivation from the real morph
  (updateTransition isRunning reported up;
  container releases in the morph-end frame);
  overlay window shrink now happens on the
  morph falling edge (morphSettled step), not
  the 340ms hold timer 80ms later; calibration
  once per settled kind+surface per session
  (repeat retracts never move Y again);
  raiseAboveTaskbar hides the old window
  before adding the fresh one (old+new drew
  two capsules in the same frame); pancake
  progress same-target recompositions
  (refresh/raise/calibration) never restart.
- Direct expanded->pancake (swipe-out, live
  retract) ran inner morph + squash together:
  expanded content now freezes through the
  squash (visualExpanded), squash sequences
  after an interrupted morph and re-arms the
  window hold from its real start
  (extendHold), expand sequences after an
  unsquash. Swipe only pancakes, pancake
  visible/tappable, capsule above
  taskbar/Library, v142 taskbar exact
  geometry/slide, no dock while search,
  built-in status bar, no split screen,
  defaults/Intent unchanged.

## 0.142.0 (148)
- Capsule overlay clean rework + taskbar exact
  height (Barney 22 Dec 18:02/18:03: same
  retract animation bugs ONLY in overlay over
  other apps, home okay — second failure, stop
  patching shared morph theories; taskbar now
  LOWER than dock, home dock top ~13% vs overlay
  Files ~18% in his screenshots, search unmoved).
  Overlay root cause vs launcher: home is one
  persistent composition in a fixed edge-to-edge
  root with constant top padding; the overlay had
  THREE racing window-geometry drivers —
  onExpandedChange resize/postDelayed-shrink
  (also fired on first composition and every
  fresh raiseAboveTaskbar window), setPhase
  size/Y/flags re-sync whose hold arming depended
  on observing expanded before the flip
  (lastExpandedForHold stale if refresh first saw
  minimised), and refresh() Y re-anchor plus
  calibration retries moving Y every 40ms
  including mid-morph. Expanded also carried the
  anchor as internal padding at Y=0 while
  minimised/pancake carried it as window Y with
  no padding, so shrink/grow needed a Compose
  padding flip and a WindowManager resize in the
  same frame — impossible; the losing frame
  jumped by the anchor or clipped in the 60dp
  mini window. Overlay also lacked home's
  widthIn(max=expanded container) cap.
  Rework: ONE pure geometry state machine
  (CapsuleWindowGeometry) stepped only from
  setPhase; onExpandedChange no longer touches
  the window, refresh no longer re-anchors,
  calibration settled-only and only on settled
  geometry change. Window top always physical
  top, anchor constant internal padding like
  home, height carries anchor (anchor+60 mini,
  anchor+72 pancake, full expanded); growth
  immediate, every shrink (expanded->mini,
  mini->pancake, expanded->pancake, auto/
  tap-outside/swipe, interrupt/reverse to a
  smaller visual) holds larger geometry until
  morph end then one shrink; fresh windows built
  at current applied geometry, raise above
  taskbar deferred until morph settles so a fresh
  composition never snaps progress/container;
  animateAppear never over pancake morph;
  exclusion rects anchor-offset, edge-strip only
  while full-display hold. Tap-outside catcher,
  reply keyboard focus, Undo pill sizing,
  capsule-above-taskbar, ringing-full,
  home-never-auto-pancake, swipe-only-pancakes
  preserved.
- Taskbar root cause: measured dock centre is
  PHYSICAL (positionInRoot in status/nav-padded
  home root, status pad included) but the v140
  solver treated it as frame-relative and the
  caller added the frame top pad again — status
  pad double-counted, dock pushed down by exactly
  that pad while bottom-anchored search stayed
  (matches screenshots); v140 test encoded the
  wrong frame. Also: posture inset in padding but
  omitted from bias maths, padded height from
  first-composition rootSize (0 -> fallback bias
  then jump mid-slide), width-only centre match
  vs exact-W+H frame/trigger match. Fix: one
  shared explicit frame (taskbarFrameOriginDp:
  origin = window offset + pads = recorded
  status/nav, frame height = physical - origins,
  identical to home padded box); solver subtracts
  origin, travel uses frame height + full reserve
  (search + posture); frame height from physical
  bounds deterministically; one surface predicate
  (dockSurfaceMatches, exact/near same-shape,
  never swapped) for frame, dock copy and trigger;
  trigger bias-delta travel from frame height and
  unmeasured fallback centre converted to physical
  (was one status pad high). Regression tests with
  Fold-like and slab-like numbers prove centre,
  top and search bottom equal home, clamped or
  full-display window alike. V140 dock slide final
  position unchanged in intent, now exact.
- No dock while search active, status bar, no
  split screen, defaults/Intent/visuals unchanged.
  No new permission/endpoint/telemetry.

## 0.141.0 (147)
- Capsule retract audit (Barney video 22 Dec
  16:56, extended Samsung Capture + Muse):
  icons swapped order extended->minimised, pill
  jumped, minimised->pancake compressed to a
  tiny grey blob and vanished with no handle.
  Root causes, all paths (auto 3s, tap-outside,
  swipe-out, interrupt/reverse):
  1. Minimised order was selected-event-first
     (three duplicate copies) while expanded is
     live-top/normal-below — selecting the normal
     card flipped the icons mid-morph and could
     change the shown set/bubble width. One
     canonical order now (capsuleCanonicalOrder:
     live displayed, normal displayed, rest in
     group order) feeds bubble, launcher
     container and overlay window; selection
     changes only a slot's card, never slot order.
  2. v140 squared pancake alphas + scaleX to
     0.28 dipped visibility below the settled
     handle (incoming 0.075 effective at mid-
     morph) — blob, then apparent vanish. Curves
     now overlap with no dip (handle full by
     p=0.55, capsule opaque to 0.45, gone by
     0.9, squash stops at half width); settled
     handle geometry/alpha unchanged.
  3. Pancake window lifted 12dp the instant the
     phase flipped (pill jumped up) while home
     had no lift (sliver rested 14dp low). Sliver
     centre now sits on the bubble centre inside
     the container, window top = anchor for
     minimised and pancake alike, home=overlay.
     Capsule zone bottom follows the window
     (anchor+72) so the taskbar trigger clears it.
  4. Direct expanded->pancake (swipe-out, auto
     live retract) was excluded from the v140
     window hold, collapsing full-screen->36dp
     frame one; hold now covers every shrink
     path, growth/interrupt stays immediate.
     Container width interpolates with the same
     progress from expanded or minimised geometry;
     expand mid-unsquash retargets the progress
     instead of snapping it.
- Swipe still only pancakes, ringing stays full,
  ongoing-call/home-never-auto-pancakes, Undo
  pill, capsule-above-taskbar, taskbar slide and
  exact dock height unchanged. No new
  permission/endpoint/telemetry, no visual/
  default/gesture/Intent change.

## 0.140.0 (146)
- Taskbar dock slides out from its edge instead
  of popping up (Barney video 22 Dec, over Muse).
  Root cause: slide Animatable initial was read
  at first composition, which runs on attach
  AFTER updateShown flipped shown=true, so it
  started at rest (0f) every summon. Initial now
  captured in buildWindow before the flip;
  Library/menu window swaps while shown still
  start at rest (no re-slide). One Animatable,
  FastOutSlowIn, graphicsLayer translation inside
  the fixed full-display window, final geometry
  unchanged, interrupt reverses from current
  value. Submenu double-translation removed
  (root already carries the slide).
- Capsule morph polish (Barney video over
  Amazon): extended->minimised and
  minimised->pancake (and reverse) one smooth
  morph. Root cause: refresh()/setPhase()
  re-synced overlay window size/Y from the
  flipped state immediately, defeating the
  delayed shrink — window shrank/jumped frame
  one, crushing the v128 container hold. Window
  now holds expanded/mini geometry 340ms until
  morph ends, then settles; growth immediate.
  Crossfade 200ms + 60ms incoming delay inside
  clipped SizeTransform bounds; pancake alpha
  curves squared so states never ghost together.
  Swipe still only pancakes, Undo/dismiss,
  capsule-above-taskbar unchanged.
- Taskbar dock exact-copy geometry (David slab
  screenshots: dock opened ~8% higher over
  Chrome than set on home): trigger anchored to
  measured home dock centre since v123, dock
  copy re-derived from bias in a differently
  measured container and drifted. Copy now
  anchors to the same measured centre
  (taskbarDockBiasForMeasuredCentre, same-
  surface width guard, bias-delta travel as
  trigger); slide final frame = home geometry.
- No new permission/endpoint/telemetry, no
  visual/default/gesture/Intent change.

## 0.139.0 (145)
- Brick 1.4 internal naming cleanup (22 Dec 2026),
  audit-first. Every Fold Duo/Foldio/foldduo
  occurrence classified in docs/NAMING.md.
- Verdict: the code namespace stays
  com.walhsys.foldduo. It is not merely internal:
  manifest component class names are stored by
  Android for the notification listener and
  accessibility service bindings, and external
  tools (Good Lock, One Hand Operation+) can bind
  the Search/Settings components and actions.
  Renaming would silently disable the Live
  Capsule listener and gesture service until
  re-enabled. Cosmetic benefit, real regression:
  parked permanently, documented.
- Cleaned where safe: stale Fold Duo/Duo comments
  (baseline profile header, widget log comment,
  shortcut/settings icon comments). No class, file
  or identifier carried the old name; user-visible
  strings were already Boo(k) throughout.
- Must-stay identifiers unchanged: applicationId,
  component names, intent actions, task affinities,
  shortcut id/target, "foldduo" prefs file and keys,
  baseline profile class rules, Discover user-agent.
- No behaviour, visual, default, gesture, capsule
  or Intent Engine change. No new permission/
  endpoint/telemetry.

## 0.138.0 (144)
- Brick 1.2 fold posture, audit must-fix 10
  (21 Dec 2026).
- AndroidX Window not in offline cache: platform
  hinge-angle sensor + display rotation instead,
  estimated centred 24dp hinge band, disclosed.
  Flex panel cannot be detected; half-opened
  tabletop posture is the proxy, copy says so.
- Tabletop: dock/search/taskbar trigger + shown
  bar/capsule anchor/Undo pill stay out of hinge
  and Flex lower half. Book half-open: centred
  bottom dock/handle shift into one half, hinge-
  start page drag needs 72dp pickup. Posture
  debounced 250ms; change cancels in-flight edge
  gestures (epoch-keyed detectors), book strip
  snaps back, never fires on release.
- Settings Dock & taskbar > Fold posture:
  Avoid hinge/Flex (default) / Keep positions,
  foldables only; export/reset/changed covered.
  Flat/cover/slab strict no-op.
- No new permission/endpoint/telemetry.

## 0.137.0 (143)
- Brick 1.2 customisation safety net, audit
  must-fix 7 (21 Dec 2026).
- Per-section reset: 15 reset units partition the
  103 exportable keys exactly once (finer than the
  8 import sections, so Clock reset never touches
  Theme); reset removes only the unit's keys so
  getters fall back to their own defaults.
  RESET_DEFAULTS mirrors getter defaults,
  source-scan test fails on drift. Confirm shows
  changed count; PIN/learned/geometry/device never
  touched; widgets stay on layout reset.
- Changed-from-default view in Your data: count +
  grouped list, tap jumps to the leaf, Reset all
  changed with keep-layout choice (learned/PIN
  always kept).
- Named undo snapshots (max 8, local file, never
  exported, backup off): before section/global
  reset, page delete (now confirmed) and grid
  shrink/rescale (slider steps share one snapshot).
  Layout snapshots carry placedWidgets locally for
  exact widget restore. Reset/restore restarts the
  process like import; pending Undo pill on home
  for 10 minutes; snapshots listed in Your data.
  Import Undo unchanged.
- 27 new strings x19 languages. No new permission/
  endpoint/telemetry; defaults/visuals/gestures/
  capsule/taskbar/Intent/accessibility/export
  allowlist unchanged.
- Global reset shipped in the safe form above
  (keep-layout choice, learned always kept,
  snapshot Undo); presets/search-to-control/
  fold-posture/naming cleanup not in this brick.

## 0.136.0 (142)
- Brick 1.2 accessibility + export-hardening
  must-fixes 6 and 8 (audit 21 Dec 2026).
- Accessibility semantics only, no visual/default
  change: taskbar trigger and capsule pancake/mini/
  expanded are labelled Role.Button nodes with state
  and custom actions (summon, Library, hide, minimise,
  minimise-to-edge, dismiss, undo, next/previous);
  non-gesture home/Library edit and move actions for
  pinned apps/folders, widgets, dock favourites and
  categories; app/folder/search/clock/dock/settings/
  wizard labels, roles, selected/toggle state; dead
  full-screen TalkBack stops cleared; 48dp targets
  where geometry allows. System animations-off makes
  capsule/taskbar/Library motion instant, jiggle off.
- Export allowlist: every foldduo pref key classified
  EXPORT/LEARNED/SECRET/GEOMETRY/DEVICE (153 known:
  103/15/4/13/18), source-scan test fails on a new
  unclassified pref. Unknown/crafted keys refused
  both ways; PIN, learned Intent, search history,
  geometry, tokens never travel. Format stays 1.
- Selective import: 8 sections with counts and
  checkboxes, unselected sections untouched, Undo
  restores all; plaintext warning in export/import
  UI; widget placeholder manifest (provider/layout/
  page/position/size, never appWidgetId) guides
  manual re-add. Old v130-v135 exports still import.
- Undo pill clipping fix (Barney screenshot): pill
  text single-line; overlay window grows inward to
  label/font/surface-aware width+height while Undo
  is live, bubble/pancake edge anchor unchanged.
- Tests: V136ExportTest (10), V136AccessibilityTest
  (9), V136Test; V130Test updated for allowlist.

## 0.135.0 (141)
- Brick 1.2 gesture-safety must-fixes 1-5 (audit
  21 Dec 2026). Pure decisions in `GestureSafety.kt`,
  unit-tested in `V135Test`.
- Pull reserved zones: status-bar guard, mandatory
  bottom system-gesture zone (real insets), assistant
  corners, multi-finger rejection, widget-start
  respect (visible widget bounds registry; scrollable
  widgets scroll without also firing pull). Blocked
  pulls do not consume. Off added for swipe down,
  swipe up and page-edit gesture; defaults unchanged.
- Capsule exclusion: expanded full-display window no
  longer requests whole-window system-gesture
  exclusion; only the 36x72dp edge handle strip at the
  anchor, per-edge ledger capped at Android's honoured
  200dp, cleared hidden/replying. Taskbar trigger
  exclusion ledger-capped too. v114 window flags and
  capsule visuals/animation untouched.
- Taskbar trigger unified to one gesture owner
  (tap + swipe + continuous Library stage + reverse
  hysteresis in a single awaitEachGesture), replacing
  the two competing pointerInputs.
- Edge-panel / One Hand Operation+ conflict helper
  (Settings > Dock & taskbar > Taskbar): handle edge
  (dock/left/right/bottom), move along edge, tap-only,
  opacity, size, reset. Defaults exactly the settled
  handle; summoned taskbar still opens at the dock.
  Per-screen off remains Taskbar screens.
- Pancake long-press remap (Settings > Gestures &
  haptics): Dismiss (default, unchanged) now with
  8s Undo pill in-launcher and over apps, Keep
  minimised, or Nothing. Dismissal capsule-only;
  shade notification stays, so undo is honest.
- New prefs travel in settings export/import; PIN,
  learned data and measured geometry still excluded.
  19-language strings for new UI. No new permission,
  endpoint, telemetry, visual or Intent change.
- Not in v135 (later bricks): TalkBack overhaul,
  per-leaf reset/undo snapshots, export allowlist,
  fold-posture/Flex, internal naming cleanup.

## 0.134.0 (140)
- Crash fix (Dávid's Android 12/13 slab): notification
  actions in the Live Capsule called the Android 14
  ActivityOptions BAL opt-in unguarded, throwing
  NoSuchMethodError into safe mode. The opt-in now
  applies only on API 34+ (pure `capsuleBalOptIn`
  decision, unit-tested); older versions send plain,
  and an OEM framework missing the method falls back
  to a plain send instead of crashing the home app.
- API audit for minSdk 31: other API 34 foreground-
  service types already guarded; blur APIs are API 31;
  predictive-back types are not referenced directly;
  package-manager/receiver/photo-picker paths use
  pre-33 overloads or AndroidX contracts.

## 0.133.0 (139)
- Intent Engine hardening after independent review: reset no
  longer reseeds from old launch counts; queued launches recheck
  pause/off/reset; suppression honoured in filler/recents;
  dock refreshes on Intent changes; For now widget long-press
  is page edit only (Why this? in app menu/Settings); hidden
  apps excluded from usage-interest labels; Library Most used
  restored to launch counts; reasons hidden while paused/off;
  PrefsGuard covers Intent keys; search boosts cached.

## 0.132.0 (138)
- Intent Engine foundation: pure deterministic core
  (`IntentEngine.kt`) + Android adapter (`IntentStore.kt`)
  + controls/feedback UI (`IntentUi.kt`). Decayed aggregate
  profile; global preferences separate from slab/cover/
  inner-portrait/inner-book/inner-full surface habits;
  time bucket, weekday/weekend, previous-app transitions,
  recency, category affinity, confidence and reason codes.
- Integrated into dock smart fill, For now widget,
  App Library For now and search ordering. Pinned dock
  apps never move; hidden apps remain excluded; cold start
  seeds once from existing aggregate launch counts/hours
  only within consent. Usage-stats scores now require
  consent + learnFromUsage toggle.
- Feedback: long-press suggested app -> Why this
  suggestion? -> Not now (this surface, 7 days),
  Don't suggest this, Allow again. Settings > Privacy &
  learning > Intent Engine: master switch, pause 7 days,
  reasons toggle, Gentle/Balanced/Strong, learned patterns
  with Forget, not-suggested list, separate reset.
- Privacy: no new permission, endpoint, account, telemetry
  or sync. Profile stores only bounded decayed weights;
  no search/notification/calendar text or precise location.
  Excluded from backup/device transfer and settings
  export/import (crafted imports dropped, tested).
- Architecture: core has no Android/UI/network types and
  versioned serialisation so it can later be extracted to
  a shared Rust crate for browser/WalhSys. Rust native code
  deliberately not added in v132; decision and KMP
  comparison in docs/INTENT_ENGINE.md.
- Wizard disclosure, tutorial step, EN/HU changelog,
  19-language strings, Play pack updated. Direct update
  over v131, same sideload certificate; Play AAB via
  bundlePlayRelease/upload key.

## 0.131.0 (137)
- Proper Play signing: Play rejected the debug-signed
  AAB, so a dedicated upload keystore was created
  (signing/upload.keystore, alias book-upload, RSA
  4096, valid to 8 May 2054, cert SHA-256
  7e:04:7e:da:af:eb:32:10:6c:d3:b9:d3:eb:23:28:1a:b9:b0:97:ec:5d:f2:70:7c:1e:1c:71:e3:83:14:0b:46;
  password only in gitignored signing/release.properties,
  chmod 600, never committed). New playRelease build
  type (initWith release, matchingFallbacks release)
  signs bundlePlayRelease with the upload key.
- Sideload APK unchanged channel: release build type
  still signed with the pinned debug key, direct
  update over v130. Play cert differs from sideload
  cert, so a Play-signed install cannot update a
  sideloaded install (or vice versa) without
  uninstalling first; export settings (v130) before
  switching.
- No code/feature/permission/default change beyond
  version + changelog EN+HU (Settings only). Play
  pack updated to v131.

## 0.130.0 (136)
- Export/import custom settings (Settings > Privacy
  & learning > Your data): SAF CreateDocument/
  OpenDocument, so the file can live in Google
  Drive, OneDrive or local storage via Android's
  own picker — no account, OAuth secret, cloud SDK
  or new permission. Typed JSON (format 1) of the
  exportable subset of the foldduo prefs: settings,
  layout/pages/folders/dock/grids, categories +
  overrides, hidden/locked lists, hand-picked
  Discover sources/interests.
- Never exported (and dropped if crafted into a
  file): hidden PIN salt/hash/fails/lockout, learned
  data (launch counts/hours, recents, affinities,
  interest inbox, mix scores), search history
  (separate file), device geometry (capsule/dock
  frames), pending widget binds, placed widgets
  (appWidgetIds are per-device; re-add by hand).
- Import validates app/format/size/key+string caps,
  confirms, saves current settings internally for
  Undo last import, replaces only the exportable
  subset (PIN/learned/geometry on this phone kept),
  synchronous commit, process restart to re-read.
- 12 new strings x19 languages. Signed AAB + Play
  pack updated.

## 0.129.0 (135)
- Taskbar rail background full height beside Library:
  root cause was the shown/rail overlay window
  missing the v114 full-display combo
  (FLAG_LAYOUT_NO_LIMITS + cutout ALWAYS) — explicit
  maximum-bounds height from v121 was clamped to the
  inset frame, so the backdrop ended short. Shown/
  rail windows now get IN_SCREEN|NO_LIMITS +
  fitInsetsTypes=0 + cutout ALWAYS (same as Library/
  capsule); backdrop anchored TopStart/TopEnd (side)
  / BottomCenter (band), fillMaxHeight/Width. Dock
  pill requiredSize pin, icon size, search position
  untouched; winOffset/frameInsets compensation
  keeps dock on exact home pixels. Trigger window
  geometry unchanged.
- App Library starts at top after update, by
  construction: tile/category/search/folder grids
  and sort ribbons now use non-saveable
  remember{ LazyGridState() } / ScrollState(0)
  (rememberLibraryGridState/ScrollState). v128
  scrollToItem(0) raced the saveable restore +
  async inventory (ran on empty grid, restored
  index anchored when items landed). Nothing is
  saved/restored now; in-session scrolling and
  LibraryReset leave-to-top unchanged; category
  change also resets top.
- Capsule animation, visuals, defaults untouched.
- Play pack/AAB updated to v129.

## 0.128.0 (134)
- Revert to v125 code/visuals exactly (v126/v127 dock
  icon shrink and other changes gone), then only:
- Taskbar dock background stretch beside Library:
  taskbar copy requiredSize()d to exact home extent
  (taskbarDockExtentDp), icon size unchanged.
- Capsule retract: container holds expanded geometry
  through the 260ms morph (was crushing to mini
  width/44dp height on frame one), widthIn cap held,
  one clipped crossfade inside the morph.
- App Library starts at top after update: saveable
  grid state restored pre-update scroll; first
  composition scrolls to item 0 (tile + category grids).
- Play pack/AAB updated to v128.

## 0.125.0 (131)
- Capsule expand ghosting fixed (Barney videos, Changelog
  screen, Samsung Capture live+normal): root cause three
  stacked animations — AnimatedContent crossfade 180ms
  (both states co-drawn translucent) + SizeTransform
  260ms clip=false (expanded cards drawn full-size
  outside still-small animated bounds, overlapping
  title/text) + per-bubble animateContentSize. Now ONE
  clipped size morph anchored top dock-side corner, no
  fade, no nested size anim (CAPSULE_MORPH_* constants,
  V125Test). Overlay window geometry/raise, two-bubble
  live-top/normal-bottom, +N/timer, swipe-pancake, X
  dismiss, ringing/ongoing-call rules untouched.
- Diagnostics removed entirely: Settings > About
  Diagnostics leaf + Version overlay-diagnostics card +
  HOME-role diagnostic line + weather-tap diagnostic;
  OverlayDiagnostics log object and all producers
  (capsule/taskbar/Library/widget) deleted, persisted
  overlay_diag ring + weatherLinkDiagnosticV43 purged
  on update; full-display geometry moved to
  FullDisplayWindow.kt. Orphan strings removed x19,
  "Home role" subtitle translated x19.
- Play-ready pack: signed AAB (bundleRelease, pinned
  key), complete privacy policy (PRIVACY_POLICY.md +
  docs/privacy-policy.md/.html, hosted-ready for GitHub
  Pages /docs — not yet enabled), docs/play/ declarations,
  data-safety, content-rating, app-access, store listing
  EN+HU, release notes EN+HU, icon 512 + feature graphic
  1024x500 assets. In-app privacy summary expanded
  (Your data; no external link until URL live).
  allowBackup=false (was true with all-excluding rules).
  No permission change expected (verify aapt2 diff).

## 0.124.0 (130)
- Performance/battery pass, no feature/default/visual
  change. Ships release build type: non-debuggable,
  R8 minify+optimise (dontobfuscate), shrinkResources,
  signed pinned key (installs over v123). Was debuggable
  debug build.
- Capsule: shade seed coalesced 250ms, postSeeded
  unchanged dedupe (call PI silent refresh kept),
  brand colour cached per package, inbox prefs only
  if changed, diagnostics consecutive-duplicate collapse.
- Recents incremental usage-events merge (since last
  query, 5s overlap) instead of 7-day rescan per
  resume/summon; taskbar refreshAppsIfStale +
  single-flight load; IME poll 400ms shown/keyboard,
  1.2s hidden; fingerprint throttle 5min when clean
  (callbacks instant); Discover/weather failure
  backoff 5min (pull-refresh forces); RecentApps one
  prefs edit; accessibility IME package cached 60s.

## 0.123.0 (129)
- Trigger handle always vertically middle of dock
  (Barney; David: dock down, trigger way too far
  down). Root cause: trigger delta used full rail
  travel, BiasAlignment dock travel is rail minus
  dock height (~2x overshoot). Measured dock
  centre/height/bias recorded on home (persisted),
  trigger centred exactly there, bias changes
  applied with true travel; taskbar copy bias now
  per-surface clamped like home. Supersedes v121
  screen-centre anchor. Capsule-zone clearance and
  bottom clamp still apply at extremes.
- Trigger handle lightness follows foreground app:
  light/white app (Google screenshot) -> light
  handle dark dots like light system mode, dark
  app -> dark handle. Foreground package from
  existing accessibility window-state events (no
  content, canRetrieveWindowContent=false, no
  screenshot capability added) or usage-stats
  fallback on existing IME tick; lightness from
  app declared theme windowBackground/
  colorBackground luminance, cached. In-app theme
  toggles disagreeing with declared theme can
  mismatch; mid tones unknown -> theme palette.

## 0.122.0 (128)
- Split screen removed (Barney video: selected app
  Edge never opened, wrong app Muse handed back
  full screen). Public APIs cannot force Samsung
  split reliably; trampoline activity, menu entries
  (taskbar + dock), drag split zones and diagnostics
  card deleted. Pop-up window kept everywhere:
  menus + taskbar drag up.

## 0.121.0 (127)
- Dock-height drag smooth: v119 pointerInput keyed
  on bias restarted detector every event; handle
  aligned full-height vs dock padded rail (different
  rates). One stable vertical detector, root travel
  from drag-start, transient bias, handle in same
  padded geometry centred on dock, snap on release
  (0.05 steps, magnet to default), prefs commit once.
- Taskbar rail explicit maximum-bounds size:
  MATCH_PARENT inset frame shifted/shortened
  background when dock moved; rail full height.
- Taller phones bigger range proportional
  (sideDockBiasLimit 0.85<=760dp to 0.97>=1040dp);
  padded rail + maxExtent fit guarantee no
  capsule/search overlap, never off screen.
- Reset trigger anchor: v119 centred trigger on
  biased dock centre (way up after reset vs previous
  centred anchor). Trigger = screen centre + dock
  centre delta from default; reset exact pre-v119.

## 0.120.0 (126)
- Slab portrait lock (David: launcher rotated
  landscape on slab): root cause old lock required
  isFoldableOrLarge(), slab left UNSPECIFIED.
  Policy by current display smallestScreenWidthDp
  (rotation-invariant, maker-independent): <600dp
  slab/cover portrait (home/Settings/safe), >=600
  inner foldable/tablet free incl. landscape,
  multi-window never forced. Flip inner slab-sized
  stays portrait. Search/Library overlay freezes
  entry orientation <600 (portrait from home,
  matches landscape app underneath).
- Diagnostics: smallestWidthDp/genuineFoldable/
  orientation decision line.
- Leaving App Library resets scroll to top for
  next open (tiles + category grid; pager kept
  grid composed so scroll survived page turn).
- Taskbar/Library state machine lock: one phase
  Hidden/Taskbar/Library replaces shown+libraryOpen
  booleans; updateShown(false) never told Library
  activity to close, swipe-out orphaned it with
  taskbar off. hideAll closes Library same
  transition; retractLibrary = back/return only.
- Widget edit: single-panel composition gate
  (editingWidgetId owner only, Weekend/Suggested
  stacking), aligned Width/Height/Scale chip rows,
  v119 hand-slide sizing handles removed,
  Suggested Width/Height rows like native widgets
  (suggestedAxisOptions).
- Dock menu Reset position & height button
  (right + SIDE_DOCK_BIAS_DEFAULT), new string x19.
- Page-edit Dock menu: "All dock settings" button
  deep-links Settings home/dock (in place when
  already in Settings). New string x19.

## 0.119.0 (125)
- Granular widget resize (David weather sides waste
  space, only 10x5/10x9; partner contents too big
  cannot shrink): editor Width/Height rows every
  cell, explicit resize floor 60% target not
  provider minimum (placement floor unchanged).
- Drag handles right/bottom/corner, snap cells,
  live preview, commit on release; chips fallback.
- Scale down 50/75% alongside 125/150/200; native
  span stored (10-field persistence) so 100%
  restores exact span; parse clamp 8->12 cols.
- Split collapse: hand-back fallback Boo(k) home
  in pane, finish only onStop covered, never
  finish sole pane occupant, split log lines.
- Diagnostics About submenu: permissions/capsule/
  taskbar/widgets/split/overlay cards, live state
  + persisted log; widget/taskbar log producers.
- Menu orphan: clear submenu on taskbar hide/show.
- Library title fits narrow slab (padding/font).
- Widget panel bottom FlowRow, no mid-word breaks.
- Side dock height bias (default -0.35 settled):
  drag rail in page edit + Dock settings slider
  preview; taskbar copy/trigger/Library handle
  follow; search/capsule/indicator/edit panels
  keep anchors (reserves prevent overlap).
- Strings: Width/Height/Scale/Diagnostics/
  Permissions + tutorial x19.

## 0.118.0 (124)
- Frameless widgets stay frameless (David circled
  v115 hairline on weather widget): native/
  Suggested/loading border at rest removed;
  Suggested own surface only; edit/resize accent
  outlines unchanged. WIDGET_FRAME_BORDER_DP=0.
- Dense-grid widget sizing (David 10x9, 7x5
  weather clipped): pageMetrics clamped columns
  to 8 while canonicalGrid allows 10, inflating
  cells, grid box and widget footprint beyond
  page; provider told larger than visible host.
  Metrics honour 3..10 columns; provider options
  exact footprint (existing updateAppWidgetSize).
- Dense-grid placement physical size (David 10x6,
  widget too big, not big originally):
  densityScaledSpan ceil(n*70/cell) inflated 2x2
  (110dp) to 4x4 slots (~141x178dp). Now
  round((70n-30)/cell) -> 3x2; provider min/max
  dp->cells nearest (widgetCellsForDp), ceil
  re-inflated past target. Placed widgets keep
  span; size options now offer true target.
- Bottom taskbar handle tap+swipe both summon
  (handle above gesture bar since v117;
  swipe-up from handle ours, edge swipe stays
  system home). Settings/showcase/tutorial
  text updated, 3 new strings x19 translations (incl. tutorial frameless/dense-grid note).
- Light-scheme Library contrast (dark wallpaper:
  black labels, white tiles, dark handle):
  libraryLabelColor follows sheetSolid luminance,
  light Library gets 0.94 sheet backdrop, handle
  follows Boo(k) scheme not system. Dark schemes
  unchanged.

## 0.117.0 (123)
- Brave widget squashed/cropped, tiny icons
  (partner screenshot): placement shrank a 4x1
  search widget to fit the page and used raw
  target cells on dense grids, so it rendered
  its compact icon row under a pill-curve frame
  clip. Placement now density-scales the target
  span by the real estimated cell size
  (pageMetrics), provider dp minimums divide by
  that cell size, and options floor at 75% of
  target width (widgetPlacementSizes) —
  overflow to a new page instead of squash.
  Resize options never below provider minimum
  (widgetSizeOptions axis ignored its lo bound:
  target/2, target-1). Frame radius capped at
  footprint height/3 (one-row pill curve cropped
  the Brave logo). Existing squashed widget:
  resize wider in page edit / re-add.
- Taskbar Library handle both ways (Barney):
  only taskbar open, swipe handle inward opens
  Library, swipe back toward dock edge closes
  taskbar (taskbarHandleSwipeAction, same
  direction-locked thresholds).
- Bottom taskbar handle above the gesture
  navigation bar like button nav (Barney):
  taskbarBottomTriggerOffsetDp now offsets by
  nav-bar height in both modes; pill corners
  fully rounded (no longer edge-peeking). Tap
  summon + system home gesture unchanged.

## 0.116.0 (122)
- Capsule above the taskbar (Barney video:
  capsule peeked through the taskbar; it should
  be above it as a layer): capsule, taskbar and
  Library rail are all TYPE_APPLICATION_OVERLAY,
  so z-order is add order and later taskbar
  windows sat above the capsule. After every
  taskbar window add (trigger, shown bar, rail)
  the capsule service now recreates its window
  with a FRESH ComposeView above it, then
  disposes + removes the old view — never the
  v112 same-view re-add whose disposed
  composition left the pancake touch-dead.
  State lives in IslandState; setPhase re-syncs
  size/flags/Y, so v114 alignment is untouched.
  Capsule tappable over taskbar/Library;
  Library/search activities already below
  overlay windows. Raise logged to overlay
  diagnostics. No new strings.
- Expanded capsule scroll loops (Barney):
  next past the bottom card wraps to the top,
  previous past the top wraps to the bottom,
  in both bubbles (live/normal each wrap
  within their own group). Single card no-op;
  swipe still never minimises/dismisses.

## 0.115.0 (121)
- Icon masking unified (Barney: Work square in
  dock/Library, correct squircle in search): the
  icon bitmap itself is now clipped to the chosen
  shape in AppIcon (dock/taskbar/home/Library
  category/search via the shared renderer),
  folder mini icons, Library large tile cells,
  app picker, assistant picker, icon-pack list
  and minimised capsule — search already clipped
  and was the reference. Legacy full-bleed square
  artwork showed square corners inside the
  squircle tile wherever the Image was unclipped.
  Squircle glyph size settled 86% unchanged
  (iconImageSizeFraction).
- Widget border unified (Barney: Suggested had a
  border, Weekend native widget none): one shared
  frame on the WidgetView outer box — 22dp radius
  (widgetFrameRadiusDp) + 1dp theme.border hairline
  for native, Suggested and loading widgets;
  Suggested's own surface border removed. Resize/
  edit accent outlines unchanged.

## 0.114.0 (120)
- Barney 0/2 in v113 (expanded capsule still
  110px low, Library sheet still not under nav):
  MATCH_PARENT was the inset parent frame on
  Samsung. Expanded capsule window now explicit
  maximum-bounds pixels, TYPE_APPLICATION_OVERLAY,
  fitInsetsTypes=0, LAYOUT_IN_SCREEN|NO_LIMITS,
  gravity TOP, synced every setPhase/expand (not
  preserved params). Library activity window:
  same flags + fitInsetsTypes=0 + cutout ALWAYS
  + explicit maximum height + gravity TOP.
- On-device diagnostics: bounded persisted log
  (frame loc, params, current/max bounds,
  calibration attempts) in Settings > About &
  access > Version. Geometry only, local only.

## 0.113.0 (119)
- Capsule calibration actually runs (Barney v112
  pixel-measured 1248x1736: home expanded top
  67px, overlay 177px, still exactly one 110px
  status bar low): v112 size guard demanded
  expanded height >= bounds-4dp, impossible for
  the status/nav-inset MATCH_PARENT frame, and
  the single view.post ran pre-layout with no
  retry — calibration silently never corrected.
  Size-ready now accepts the inset big window
  (over half surface), retries bounded until
  layout settles, re-measures after correction.
- Library sheet under nav bar (Barney: taskbar
  background goes under navigation bar, Library
  doesn't): window sized from maximumWindowMetrics
  (full display) instead of currentWindowMetrics
  (excludes nav bar). Content keeps
  navigationBarsPadding; only sheet extends.

## 0.112.0 (118)
- Capsule summon root-cause fix: capsule window
  is NEVER remove/re-added above taskbar windows
  (raiseWindow/ACTION_RAISE deleted — that left a
  visible-but-touch-dead ComposeView after the
  taskbar triggered once). Ownership rule: shown
  taskbar/Library rail sits above the capsule
  while up (summon not required then); hiding
  removes its window entirely and the untouched
  capsule is topmost/tappable again. Side trigger
  strip shifts clear of the pancake zone in
  short landscape surfaces (centred overlap ate
  pancake taps); bottom trigger never overlapped.
- Capsule placement closed-loop self-calibration
  (no more offset guessing): after layout per
  phase, root getLocationOnScreen() is measured
  against the intended physical target (expanded
  window top 0 + internal anchor padding,
  minimised anchor, pancake anchor-12dp) and
  params.y corrected by target-measured, max 2
  attempts per phase entry, total clamp +/-200px,
  stop within 2px. Per phase+surface; minimised/
  pancake seed each other. Pancake touch box now
  fully inside its transition box (36dp).
- Bottom Library black band fixed: Library
  window excludes the dock band only and its
  opaque backdrop covers the 8dp frame-gap strip
  (excluding the gap showed the app); content
  inset +8dp and handle pad +8dp keep exact v111
  positions and the 8dp visual frame gap.
  Rail/band backdrop now paints the sheet scrim
  so side rail and bottom band match the sheet
  with no divider seam.

## 0.111.0 (117)
- Capsule overlay restored: 110px was a clamp
  floor, not frame offset. Window Y never
  negative (expanded 0 + internal anchor
  padding, minimised/pancake anchor), NO_LIMITS
  kept so Y=0 is physical top. No clipped
  expanded, no disappeared minimised/pancake.

## 0.110.0 (116)
- Expanded capsule anchor locked: overlay window
  FLAG_LAYOUT_NO_LIMITS so negative-Y compensation
  lands (was clamped one status bar / 110px lower
  over apps than home); guarded frame-offset
  measurement (no clamped runaway), minimised/
  pancake same measured anchor, minimise shrink
  now compensates too.
- Pancake summon rework: one gesture owner
  (tap/inward swipe/long-press), root window
  touch fallback, exclusion rect on layout.
- Bottom taskbar Library: sheet excludes band +
  8dp home frame gap, search pill frame no longer
  touches Library frame.

## 0.109.0 (115)
- Capsule numbers: inner row vertical padding
  removed so timer/count share +N height
  constraints/optical centre exactly.
- Pancake summon: touch window 36x72dp centred
  on anchor (was 24x48), tap/swipe extends.
- Player X gentle: pause, wait paused, one
  terminal shade-X equivalent, one gated
  fallback; no barrage/global MEDIA_STOP/
  pause-after-stop corrupting reopened session.

## 0.108.0 (114)
- Taskbar Library header/grid steady every open:
  capsule pancakes beside taskbar Library (like
  home Library), no header inset shrinking title
  ("App Li...") or grid (2<->3 columns). Slide
  320/300ms.
- Capsule pancake summon over apps fixed: invisible
  capsule layer no longer composed at pancake rest
  eating taps; tap AND inward swipe extend;
  deliberate summon overrides crossing guard and
  stays out beside Library during its window.
- Reversible continuous gesture: overswipe opens
  Library, swipe back same gesture retracts to
  taskbar, further back hides (trigger stays
  touchable while Library open; hysteresis).
- No SystemUI notifications in capsule at all
  (com.android.systemui filtered incl.
  MediaOngoingActivity / "1 more notification").
- Dismissing capsule card stays at same index:
  next card slides in (previous if last), per
  bubble remembered card too; no jump to first.
- Capsule timer aligns to +N exactly (identical
  plain-text rendering, no box/offset); +N untouched.
- Taskbar submenu closes easily: tap outside,
  Back, or swipe toward dock edge closes submenu
  and bar together; Library handle pill no longer
  lingers during slide-out.
- Widget edit panel: only one at a time (Weekend +
  Suggested panels stacked overlapping); opening
  one closes the other, tap outside dismisses.
- Player X while PiP playing: suppression holds
  for grace when playback never stopped, capsule
  does not resurrect seconds later. PiP itself
  still cannot be closed directly (Android limit).

## 0.107.0 (113)
- Expanded capsule hugs dock side again (19dp
  edge inset aligning minimised capsule; v105
  92dp rail margin floated it mid-screen).
- Library slide: opaque sheet at every slide
  fraction (no Recent-files show-through, no
  lone retract pill), header capsule inset
  latched per session (no squeeze/jump),
  leave() try/finally, taskbar swap windows
  start at rest (no dock re-slide on Library
  open/return), Library handle never renders
  in rail window, physical LEFT/RIGHT gravity.
- Capsule raised above taskbar shown windows
  (remove/re-add, lifecycle composition) so
  pill is not clipped/eaten under rail backdrop.
- Player X: shade cancel repeated at
  0/700/1800/3500ms after pause/stop (when
  clearable), no STATE_STOPPED gate, semantic
  STOP + custom-action ID matching, BAL-opt-in
  sends, transport stop last. Honest limit:
  no API closes another app's PiP directly.

## 0.106.0 (112)
- Bottom taskbar squash fixed (oval icons,
  clipped search pill in Library / on return):
  fixed 118dp band could not contain 110dp
  dock band + bottom frame pad, Compose
  coerced dock/pill. Rail/band is now its own
  never-resized window (full-screen and rail
  swap add/remove, v98 rule restored), bottom
  band = 110dp + frame pad, Library exclusion
  published to match exactly. Library handle
  gap widened clear of the dock frame.
- Expanded capsule anchor: overlay frame sat
  one status bar below physical top despite
  fitInsets=0 (bubbles lower over YouTube
  than home). Frame offset now measured
  (locY-paramsY) and window Y compensated
  (expanded Y=-offset); both bubbles land on
  home pixels, minimised/pancake too.
- Player X stronger: player's own close/stop
  notification action + session-targeted
  MEDIA_STOP + close custom actions, repeated
  at 0.7s/1.8s while session lives. No API
  closes another app's PiP directly; a player
  ignoring its own close routes can still
  leave a paused PiP.
- Side Library retract handle 32x112, centred
  exactly between screen edge and category
  grid (was tiny, hugging the grid).

## 0.105.0 (111)
- Expanded capsule: live actions and normal
  notifications in two separate bubbles (live top,
  normal bottom), each own card/dots/X/swipe group.
- Capsule numbers: +N back to exact pre-v104
  centred rendering, timer aligned to it; minimised
  capsule widens for hour timer/counts, +N never
  wraps (width counted badges + h:mm:ss).
- Home proper never auto-pancakes: expanded idle
  and ongoing call stay minimised bubble at home;
  pancake 3s over apps/Library, swipe-out, ringing
  full. Expanded bubbles clear dock rail/X.
- Library overlay readable: strong scheme sheet
  gradient fading in gradually with slide (taskbar
  alone exact dock copy, no extra bg); rail backdrop
  fades in sync only while Library opens.
- Dead Library X/handle root cause: full-screen
  overlay taskbar window above Library activity ate
  taps; shown window shrinks to rail/band while
  Library open, trigger non-touchable then.
- Library swipe-forward less sensitive (deliberate
  continued swipe), Back hides taskbar, retract
  handle relocated clear of header/capsule.
- Suggested widget bottom-row labels fit outer
  portrait and all sizes/orientations.

## 0.104.0 (110)
- Library overlay design matches home: wallpaper +
  theme scrim (or scheme gradient), no solid sheet
  slab; duplicate in-Library search pill removed,
  taskbar search buttons are the entry.
- Library back handle + taskbar Library handle: one
  awaitEachGesture owns tap+swipe (two competing
  detectors left back handle dead); wider strip,
  chip further from edge, gesture exclusion kept.
- Continuous swipe: trigger detector stays composed
  across summon, trigger window stays touchable
  (alpha 0) while shown; taskbarSwipeStage summon
  then Library at 72dp inward in same gesture.
  Tap summons only. Bottom+gesture-nav unchanged.
- Ongoing call pancakes after 3s home + overlay
  (capsuleCallStaysFull = ringing only; supersedes
  v69 never-pancake). Bubble+timer 3s, tap summons.
- Configure button only for real widgets with a
  launchable provider configure activity; built-in
  Clock/Suggested never (widgetConfigureOffered).
- Suggested direct drag: fallback long-press
  observer off in edit mode (info==null fired edit
  panel mid-drag), no clickable children in edit.
- Folder centre-drop restored: folderCentreDrop
  shared by drop + preview; centre = occupant stays
  as folder target (no dodge), edge = push/swap.

## 0.103.0 (109)
- Taskbar + Library overlay redesign: taskbar stays
  visible/touchable alongside (Library window excludes
  dock rail), slide in/out from taskbar side, handle
  floating pill fully off dock frame, X in Library
  header right of Edit/Sort, opposite handle/Back ->
  taskbar, X/launch closes all.
- Suggested vanish root cause: remove armed by
  relative -260px upward drag; now absolute fixed
  top pill strip only (widgetDropDecision), blocked
  drop returns home; strip snap-back on drag claim
  (no Discover peek in edit).
- Push preview: one planner (planPush) for preview +
  drop; widget->widget, clock pushable/pushes,
  vacated-space reuse, pushed items glide live.
- Capsule anchor clean rework: physical-px home top
  keyed by window-metrics bounds px, shared by all
  capsule types/states; no density/status/dp terms.
- Player X: session stop + deleteIntent + MEDIA_STOP
  + pause floor; no API to close another app's PiP.
- Trigger touch = handle strip only (bottom 76x20,
  side 20x96; Messenger field unblocked); trigger
  window never resizes show/hide (fade, no slide);
  handles/pancake follow system scheme, dark exact.
- Layout inheritance both ways: empty layout seeds
  from populated (inheritLayout, nearest fit, spill
  page, folders/clock), set-up layouts untouched.
- Category/Suggested tile empty mini-cluster slot
  invisible (was black square, Dávid slab).
- Capsule shade inclusion by visibility: LOW
  importance + childless group summary in, MIN/NONE/
  suspended out; ranking update re-seeds. Swipe-out
  pancakes, never dismisses (call -> bubble).
- Widget Configure button in edit panel when
  provider has configure activity (new string
  "Configure", 19 languages); refresh on result.
- Alarm glance: NEXT_ALARM_CLOCK_CHANGED broadcast +
  resume refresh; creator check accepts empty/clock
  packages (Samsung alarm was filtered out).
- Widget span options scale with grid density
  (target/Suggested/proportional steps/full page).
- Grid change rescales spans/positions physical;
  edit pill glyph in tiny cells; chip row insets,
  Scale label fixed; toolbar tiers; capsule centre
  on dock when narrow, wide edge inset 7dp.
- Changelog EN+HU.

## 0.102.0 (108)
- Push dragging (Barney): widget/clock drop onto icons
  pushes blockers to nearest free cells same page
  (planIconPush); icon onto widget pushes widget to
  nearest fitting rect (planWidgetPush); only pushed
  objects move, no reflow; ghost landing accent when
  pushable; cancel home when nowhere to push.
- Icon/widget row alignment: icon cell top inset =
  widget pad (6% cell).
- Taskbar Library handle (Barney superseded whole-bar
  swipe): visible inner-edge handle tap/swipe opens
  Library overlay; opposite handle bigger/in-bounds/
  gesture-exclusion, Back -> taskbar, X closes;
  insets/pill anchor fixed; submenu shortcuts divider.
- Capsule placement root-cause + anchor exact surface;
  media X closes whole player (stop + dismiss, no
  re-seed).
- Pancake touch window 44x60 -> 24x48dp, hidden
  1x1 non-touchable (Barney GitHub video).
- Squircle forced all widgets; Corners option/strings
  removed (Original/Squircle kept for icon shapes).
- Edit panel dismisses on drag (Suggested = native),
  clamps beside effective dock.
- Add widget: largest offered size fitting current
  page first (Suggested/native), new page only if
  none fits.

## 0.101.0 (107)
- Squircle widget corners (Barney 09:25 Weekend
  time square widget): per-widget opt-in toggle in
  widget edit panel (Corners Original/Squircle,
  default Original), persisted as 8th widget field,
  applied all layout stores, clip = edit outline
  shape/radius (Compose clip + native outline clip),
  clicks/scale preserved.
- Empty pages disappear on page-edit close (Done/
  tap-outside/Back/home reset): removeEmptyPages,
  clock page occupied, min one page, landing page
  remapped; removePage now shifts clockPage too.
- Suggested apps widget (Barney): built-in Boo(k)
  widget first in picker, negative ids, same
  smartDockFill ranking as Library Suggested,
  tap launches, sizes 2x1..6x3, scale/squircle/
  drag/edit like widgets, refresh on resume tick.
- Capsule closing curve (Barney video 09:34):
  AnimatedContent centre alignment + spatial spring
  arced the shrinking card; morph now anchored top
  dock-side corner, one 260ms tween, no overshoot.
- New string "Corners" in all 19 languages.

## 0.100.0 (106)
- Vertical light line through taskbar middle
  (Barney 01:16 Amazon inner landscape; not the
  divider). Measured: ~24dp wide translucent dark
  column (alpha ~.18, sharp 1px edges) above icons,
  full dock height, search pill uniform, both
  screens. Elimination/parity fix: trigger window
  alpha 0 while bar shown (no resize, v98 squash
  stays fixed), TaskbarDock shadowElevation 0
  (shadow silhouette through translucent dockBg),
  slide graphicsLayer only while sliding, frosted
  wash parity with home DockBar, taskbar dividers
  use DOCK_DIVIDER_ALPHA.
- Taskbar search buttons jumped home (Barney
  video 01:25): they launched MainActivity with
  no search request. Now open translucent
  SearchActivity overlay directly in tapped mode
  (search_mode extra, onNewIntent for singleTask),
  separate/fused, side/bottom; dismiss returns
  to current app. Shortcut/no-extra = device.
- Divider restored: DOCK_DIVIDER_ALPHA .16 -> .35
  (Barney: set back as it was).
- No new strings (changelog EN+HU only).

## 0.99.0 (105)
- Expanded capsule still not matching home
  (Barney 01:06 outer screenshots, same measure
  as v97: home card top 60px, My Files 169px,
  left/right already matching). v97 fitInsets
  changed nothing: status bar was never double-
  counted. Home WindowInsets.statusBars reads 0
  (no status bar in screenshots), home top =
  capsuleTopOffsetDp alone ~20dp; overlay added
  status_bar_height resource ~36dp. Clean rework
  per oscillation rule: record exact home capsule
  card top per surface (Prefs capsuleFrame*,
  LauncherCapsule onGloballyPositioned) and anchor
  overlay Y/expanded padding to it
  (capsuleOverlayTopDp, fallback old maths until
  home shown once per surface). Minimised/pancake
  match home too.
- Light line middle of taskbar over Amazon =
  pinned/recents divider (DockBar), onSheet .35
  glowing over light apps through translucent
  surface. DOCK_DIVIDER_ALPHA .16 everywhere
  (side/bottom, recents+fused dividers).
- No new strings (changelog EN+HU only).

## 0.98.0 (104)
- Taskbar closing animation silly (Barney video
  20 Dec 00:55, Amazon outer screen): frame
  extraction shows bar squashing horizontally
  against right edge, icons narrowing, on close
  AND open — not a clean slide. Root cause: one
  overlay window resized trigger strip <->
  full-screen on every summon/dismiss; Android/
  Samsung animates overlay frame change by
  scaling surface anchored at gravity edge, on
  top of slide offset. Fix: two windows, neither
  resizes in transition — trigger strip stays
  strip-sized (handle hidden, non-touchable while
  shown), shown bar own full-screen window added
  before slide-in, removed after slide-out
  (TASKBAR_SLIDE_MS 280 + 60 removal delay);
  slide via graphicsLayer translation (draw-only)
  instead of layout offset. Side + bottom.
  IME/launcher close immediate, no slide.
  No new strings.

## 0.97.0 (103)
- Expanded capsule over apps still one status
  bar lower than home (Barney outer screenshots
  20 Dec 00:49; measured card top home 60px vs
  My Files 169px, density ~3 = ~36dp). Root
  cause: capsule overlay window never set
  fitInsetsTypes, so Android inset its frame
  below status bar and v96 internal padding
  (status+capsuleTopOffsetDp) double-counted
  status bar; minimised window Y did too.
  Fix: fitInsetsTypes=0 on capsule overlay
  (CAPSULE_OVERLAY_FIT_INSETS_TYPES, as taskbar
  since v79) — physical coordinates, status
  counted once, exact home pixels expanded +
  minimised/pancake. No new strings.

## 0.96.0 (102)
- Expanded capsule over other apps sat higher/
  tighter top-right than home (Barney screenshots
  Drive vs home; home placement is right). Root
  cause: expanding grows overlay window to
  MATCH_PARENT for tap-outside, Android clamps a
  full-height window Y to screen top, losing
  status+capsuleTopOffsetDp anchor. Fix: window
  Y=0 while expanded, offset carried as internal
  top padding (capsuleExpandedOverlayTopDp /
  capsuleOverlayWindowYDp, windowFullScreen state
  spans minimise morph so no jump either way);
  expanded edge inset extracted to shared
  CAPSULE_EXPANDED_EDGE_INSET_DP=19 used by
  shared SideIsland card launcher+overlay.
  Minimised/pancake unchanged. No new strings.

## 0.95.0 (101)
- Taskbar follows actual dock placement
  (Barney: inner portrait dock permanently
  bottom, taskbar came from side). Root cause:
  TaskbarOverlayService read raw chosen
  prefs.dockPosition; launcher forces bottom
  on inner portrait. New shared
  effectiveDockPosition(chosen, inner,
  landscape) used by launcher, capsule,
  taskbar trigger/slide/bar, settings note,
  showcase and search origin; service surface
  state refreshed on configuration change so
  fold/rotate moves trigger/bar live. No new
  strings (existing trigger explanations now
  resolved per surface).

## 0.94.0 (100)
- Dock recents did not match system recents
  (Barney screenshots: Settings/Browser shown,
  actual My Files/Settings/Muse/Messenger).
  Root causes: usage recents capped at 10
  before pinned/non-launchable filtering;
  over-fetched smart-fill pool (+8, never
  shown) passed as favourites blocking
  recents; stale local launches appended as
  filler. Fix: timestamped usage events +
  usage-stats fill over-fetched to 60, local
  launches timestamped and merged by time,
  filter before cap, only pinned excluded
  up front (dedupe still skips shown
  suggested, no duplicates), recents effect
  no longer waits on smart-fill/delay.
  Without Usage Access recents remain
  Boo(k)-launches only (platform limit,
  stated in changelog). No new strings.

## 0.93.0 (99)
- No dock duplicates (Barney): pinned > suggested
  > recents priority in dedupeDockApps; pinned
  never suggested/recent, suggested never recent,
  folder members + pinned-unshown blocked, stale
  async lists guarded at display, candidates
  over-fetched so skipped duplicates refill from
  next on list. Taskbar copy same.
- Uninstall did nothing (Barney): ACTION_DELETE
  without REQUEST_DELETE_PACKAGES is silently
  refused, catch swallowed it. Permission added
  (Play declaration: launcher app management,
  system confirmation), system/other-profile
  apps route to App info, failure toasts instead
  of silence. Inventory refresh already
  event-driven (v62 watcher). 1 new string x19.
- Dock recents stale (Barney): 60s usage cache +
  recents effect not keyed on resume. Now keyed
  on dockTick (every home resume) + local launches,
  usage query forced on resume/taskbar summon.
  Event-driven, no polling.

## 0.92.0 (98)
- Nested clickable cards separated from outer
  frame (Barney): Customise/Reset dock cards
  used same chipBg as SettingsCard + section,
  2dp bottom inset. New nestedCardBg/
  nestedSectionBg surfaces (chipBg lifted
  toward onSheet), stronger border, open
  DockSettingsSection bottom inset 14dp.
  Applied to VisualChoice, SegmentedChoice,
  ThemeCard too. No new strings.

## 0.91.0 (97)
- Bottom taskbar button-nav trigger above nav bar
  (Barney: swipe would not engage inside nav bar
  system window); gesture nav edge tap unchanged.
- Automatic dock -> one-time Reset dock button
  (materialises picks, confirmation; legacy null
  automatic migrates to fixed list same apps).
  Dock Behaviour expanded by default (too hidden).
- Keyboard hides pop-ups in other apps: ours.
  v86 probe FLAG_ALT_FOCUSABLE_IM+NOT_FOCUSABLE
  requested IME-target, stealing keyboard insets
  from foreground app. Probe deleted; keyboard
  state from WindowMetrics IME inset sampled
  (gesture-time + 400ms tick while trigger live),
  nav inset subtracted. No Boo(k) window is an
  IME target. 7 new strings x19 languages.

## 0.90.0 (96)
- Taskbar summoning automatic (Barney): summon
  selector + swipe-only toggle removed. Side:
  tap AND swipe always. Bottom: gesture nav =
  tap handle, button nav = swipe up; nav mode
  detected (navigation_mode + config fallback,
  ContentObserver live change). Settings note,
  showcase and tutorial explain the trigger for
  this phone. Keyboard zero-trigger unchanged.
  8 new strings x19 languages.

## 0.89.0 (95)
- Menus reordered general->specific (Barney:
  screens select after swipe toggle illogical):
  Taskbar on/off > screens > summon > swipe rule;
  dock size > fill > frameless; capsule access >
  test; hidden entry/security > Open; search
  provider/permissions > Open; tree leaf order
  (sources>interests, access>overlay,
  learning>locked, wizard>tutorial); wizard
  gestures out of Appearance into Gestures step,
  summary in step order.
- Wording audit in context: "Off = gradient" etc
  rewritten, stale taskbar handle text, duplicate
  wallpaper switch/search title removed, Version
  leaf showed hardcoded 0.74.0 -> real version.
  16 new strings x19 languages.
- Pop-up window gated like bubble: freeform
  feature or Samsung only; hidden in dock/taskbar
  menus + drag hint elsewhere (drag up = split).

## 0.88.0 (94)
- Dock/taskbar STILL different (Barney screenshots,
  taskbar ~25dp lower, pill at physical edge):
  v87 padded by full WindowMetrics insets,
  double-counting overlay window placement.
  Launcher records exact frame (status/nav pads +
  screen size in prefs); taskbar measures own
  window location/gap on screen, pads remainder
  only (taskbarPadsDp). Side+bottom, all screens.
- Taskbar screens choice both/inner/outer for
  foldables (Settings Dock>Taskbar + wizard,
  hidden slab, default both unchanged).
- Menu review: shared SettingSectionTitle,
  Taskbar settings use DockSettingsSection like
  rest, filler comments removed.

## 0.87.0 (93)
- Side taskbar slightly lower than dock (Barney):
  ROOT CAUSE launcher rail frame is padded by
  status+nav bars; shown taskbar overlay is full
  physical height (fitInsetsTypes=0), so copied
  rail geometry (72 top / search reserve / -0.35
  bias) resolved in a taller frame. Fix: shown
  taskbar pads content by the same system bars
  (window metrics, ignoring visibility), pure
  taskbarFrameDp tested. Bottom band audited —
  same frame lifts it to launcher pixels too.
  Trigger window unchanged (edge handle).
- Dock position order Left/Bottom/Right in
  Customise dock, Settings and wizard (Barney).
- Extended capsule swipe up/down scrolls cards
  only; ends/single card = no-op, minimise-on-
  swipe-down and dismiss-on-swipe-up removed
  (Barney). Pure capsuleSwipeTarget tested.

## 0.86.0 (92)
- Taskbar trigger over Messenger send button
  (Barney, v85 still reacted): ROOT CAUSE v85
  probe lacked FLAG_ALT_FOCUSABLE_IM — Android
  never dispatches IME insets to a
  FLAG_NOT_FOCUSABLE overlay without it (not the
  IME target), listener never fired, imeVisible
  stayed false, trigger strip stayed touchable.
  Fix: probe gets FLAG_ALT_FOCUSABLE_IM (official
  overlay pattern, no input focus taken) + second
  independent signal: probe fitted to IME inset
  shrinks ~keyboard height, tracked via layout
  changes vs baseline (re-baselined on config
  change). Either signal -> trigger 1x1
  non-touchable (zero trigger area while IME
  open), applied synchronously not posted.
  Pure merge helper taskbarImeFromSignals tested.

## 0.85.0 (91)
- Taskbar over keyboard (Barney video, Messenger):
  root cause v79 fitInsetsTypes=0 on taskbar
  window — fitted to no insets, never told IME
  opened (non-focusable overlay isn't IME target),
  imeVisible stayed false, trigger live over keys.
  Fix: invisible 1px full-height probe window
  fitted only to IME inset (ADJUST_RESIZE),
  event-driven; onImeVisibleChanged dismisses shown bar
  immediately (menu/hint cleared, no slide over
  keys), trigger 1x1 non-touchable while IME open,
  updateShown(true) guarded. All dock positions.
  Capsule untouched. Floating keyboard (no IME
  inset) remains a platform blind spot.
- Search panel chips order = dock pill order
  (David): provider first, Search device second
  (was reversed).

## 0.84.0 (90)
- Wide capsule edge: v83 centring maths used a
  width estimate that over-counted "+1" text
  (20 vs ~14dp rendered) and a paper 7dp dock
  inset (rendered dock surface icon*1.10+20 =
  ~79.4dp in 92 rail, inset ~6.3dp), leaving
  ~10dp. Wide bubbles now anchor actual edge
  at 6dp inset directly (launcher + overlay,
  same SideIsland); narrow unchanged.
- Grid size (David slab): Settings always edited
  Canonical while bottom dock runs BottomDock
  system (5x5), so 8x8 did nothing on home.
  Settings now edits prefs.activeLayout (system
  on screen); page edit already did. Items
  clamp/reflow via ensurePlaced.
- Narrow capsule clipped at edge: outer/overlay
  container maths used raw events while bubble
  dedupes per app (v77); unified deduped metrics
  + container floor 92dp rail, narrow centres
  with proper inset, neither clipped.
- Taskbar trigger touch midpoint of v82/v83:
  side 29x185, bottom 165x34dp.

## 0.83.0 (89)
- Minimised capsule as wide/wider than dock
  (78dp surface) edge inset = dock's: 10dp -> 7dp;
  narrower keeps centred inset (refinement).
- Tap outside extended capsule retracts to
  minimised (launcher catcher + full-screen
  expanded overlay window, blur-behind off while
  full-screen); reply typing exempt, call bubble
  rule retained via minimise().
- Taskbar trigger touch window shrunk (Barney:
  interfered with chat send button): side
  36x220 -> 22x150dp, bottom 190x40 -> 140x28dp.
  Visible handle unchanged, tap/swipe summon and
  IME hide unchanged.

## 0.82.0 (88)
- Split deep rework: v81 trampoline faults —
  translucent theme (cannot hold split pane),
  launch from onCreate before resumed, hand-back
  NEW_TASK|REORDER collapsing split, missing
  MULTIPLE_TASK, excludeFromRecents. Now opaque
  resizeable trampoline, launch adjacent+multiple
  from onResume post, hand-back into same task/pane
  (flags stripped), Samsung multiwindow meta-data +
  uses-library required=false. Refusal toast (existing
  translated string). setLaunchWindowingMode is
  @TestApi/hidden — deliberately not used.
- Capsule pancake visibility = taskbar trigger:
  width 10->8dp, fill alpha .45->.30, dots .75->.40
  (shared constants, test-guarded).

## 0.81.0 (87)
- Split screen root cause: LAUNCH_ADJACENT is
  relative to the calling ACTIVITY window; fired
  from overlay service (v74-v80) no window to split
  with -> full screen. Now transparent
  SplitTrampolineActivity foreground window launches
  target adjacent (12L fullscreen->split), then
  hands its pane back to previously-front app
  (usage-events capture, force-fresh) and finishes.
  OEM refusal = full screen as before. Public APIs.
- Capsule pancake shorter: 56->40dp sliver,
  60->48dp tap strip; taskbar handle matches
  (side 56->40, bottom width 56->44).
- Option taskbarSideSwipeOnly (default ON, Barney):
  only side-dock taskbar swipe-out summon; bottom
  tap-only, swipe-up summon disabled there.
  Settings > Dock > Taskbar switch, 19 languages.

## 0.80.0 (86)
- Taskbar long-press menu: opaque sheetSolid surface,
  buttons stacked vertically anchored beside dock /
  above bottom dock (chipBg alpha ~.62 horizontal
  chips were fairly invisible over app text).
- Split screen root cause: implicit launcher intent
  (RESET_TASK_IF_NEEDED) + taskbar hid before launch
  -> Samsung treated as task switch, LAUNCH_ADJACENT
  ignored. Now explicit component ACTION_MAIN/
  LAUNCHER, NEW_TASK|MULTIPLE_TASK|LAUNCH_ADJACENT,
  launched before hiding taskbar (menu + drag).

## 0.79.0 (85)
- Taskbar handle at least as invisible as capsule
  pancake: slimmer (side 8x56, bottom 56x7), fill
  alpha .72->.30, border removed, faint grip dots.
- Bottom handle at physical screen edge:
  fitInsetsTypes=0 (default systemBars inset floated
  it above gesture bar); shown taskbar dock now on
  exact launcher pixels too.
- Fused search half-disappearing fixed: icon sizing
  never reserved fused section inside dock (side
  column overflowed ~93dp, Surface clipped magnifier).
  fusedSearchExtraDp reserved in DockBar + taskbar;
  side/bottom fused reserve outside dock now margin
  only (fused lives inside surface).

## 0.78.0 (84)
- Taskbar slide-in fixed (Animatable from own edge;
  animateFloatAsState started at target, window jump
  read as corner entry); swipe back hides.
- Taskbar pancake handle peeking from edge per dock
  side/bottom; bottom summon reachable; hides with IME.
- Taskbar icon drag/long-press fixed (AppIcon own
  detectors ate gestures; overlay owns them; shown
  window full-screen so drags keep delivering).
- Bubble menu entry only Pixel + Android 17+ (SDK 37).
- Library/fused/hidden dock jump fixed (band content
  top-aligned when pill absent; now bottom-anchored).
- Fused search side dock vertical; reserve updated.
- Long-press search buttons: Search options pop-up
  (style + provider) home/Library/fused/taskbar.
- Frameless dock & search option (default off,
  taskbar copy follows).
- Settings reordered most-used first; filler
  comments stripped.
- Taskbar quick toggle in page-edit menu (synced
  Settings, showcase first enable).
- Dock settings nested sections: Position & apps /
  Behaviour / Search buttons / Taskbar.

## 0.77.0 (83)
- Search pill: App Library form (full 54x104,
  circular buttons) at home position (bottom 6dp)
  everywhere; home band was squeezing pill to 98dp,
  Library pill sat at 14dp.
- Search-button styles (David): Separate / Fused
  with dock (separator, inside dock surface) /
  Hidden (gesture search). Settings Dock + wizard;
  taskbar copy follows style; fused magnifier opens
  Library search on Library page.
- Taskbar slides in from dock edge, swipe back
  toward edge hides (bottom too); bottom summon
  flick threshold lowered.
- First-enable showcase: phone mock with trigger
  zone highlighted on dock side.
- What's new pop-up removed; changelog in
  Settings only.
- Minimised capsule: one icon per app with count
  badge (no duplicate same-app icons).

## 0.76.0 (82)
- Bottom dock band fixed geometry: same placement
  home/Library/Discover/category (lower Library
  placement), search pill lowered to share centre,
  page indicator clear above dock.
- Taskbar trigger only in system nav/gesture area
  on dock's side (bottom strip / side edge strip),
  hides while IME open, never covers keyboard/content.
- Trigger invisible (touch strip only), one-time
  showcase pop-up on first enable.
- Capsule seeds all shade notifications except
  silent; X dismisses only that one; cap 24.
- Media capsule live play/pause state (minimised
  glyph was inverted), app-colour button.
- Summoned taskbar 100% visual copy dock+search
  (smart fill, recents setting, folders, icon size).

## 0.75.0 (81)
- Tutorial nav two rows (Next proper pill).
- Bottom dock thicker/bigger icons, centred with
  search pill; recents yield to thickness.
- Capsule media play/pause glyph drawn geometry,
  vertically centred minimised + expanded (was text
  glyph, font padding put it off centre).

## 0.74.0 (80)
- Optional Taskbar overlay (default off): dock apps +
  recents over other apps, handle above nav bar and
  inset from back-gesture edges, tap/swipe/both summon.
- Search buttons vertical even with bottom dock; dock
  uses freed width.
- Upscaled widget visual crop fixed (native-size
  measure before scaling).
- Tutorial rebuilt: sections, contents, skip
  step/section/all, resume, mock illustrations,
  Move to category taught explicitly.
- Extended capsule 2s -> 3s; media play glyph centred.
- In-app changelog starts here.

## 0.73.0 (79)
Tutorial, upscaled widget whole-area taps, wizard re-run.
## 0.72.0 (78)
Slab search, dock icon clip, search pill anchor, icon
1px clip, widget clipping.
## 0.71.0 (77)
Dock recents toggle, side-dock grid squash, pinned first.
## 0.70.0 (76)
Background tint slider, label audit, dynamic assistants.
- Taskbar drag up-left/up/up-right split, up pop-up;
  long-press dock/taskbar Open/Split/Pop-up/Bubble-note.
- Capsule X dismisses shade notification too.

## v165 (0.165.0 / 171)
Scroll wins (true-tap-only tap-outside, no nested column scroll, proxy grows to visual card), no pancake on home proper, opaque expanded card, dots max 5 fit content, Sync renamed Intent Network, menus/comments trimmed. v163 animation/Connected preserved.
