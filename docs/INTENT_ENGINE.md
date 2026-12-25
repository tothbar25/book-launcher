# Boo(k) Intent Engine

Status: v132 foundation. On-device only. No account, endpoint,
telemetry, advertising identifier or cross-device sync exists yet.

## Product rule

Stable interface, contextual intelligence. The engine changes
ranking and explanations; it does not move pinned apps, rearrange
the user's layout, or introduce a new gesture language. Boo(k),
the future browser and WalhSys should share this model and design
language while learning different habits on different devices and
surfaces.

## Layers

1. **Global user layer** — broad app/category affinity and explicit
   feedback that is intended to apply everywhere (`Don't suggest`).
2. **Device/surface layer** — cover, slab, inner portrait, inner
   book and inner full-screen habits are separate. Desktop behaviour
   must never be assumed to apply on a phone, and cover-screen
   behaviour must not overwrite inner-screen behaviour.
3. **Task layer** — in Boo(k) v132 this is represented by
   category affinity and app-to-app transitions. The future browser
   adds explicit research/booking/work tasks above the same profile;
   task continuity may sync later, device routines still may not be
   flattened.
4. **Moment layer** — time bucket, weekday/weekend, previous app
   within a short transition window, recency and (only with consent
   and the app-usage toggle) aggregate usage scores.

The deterministic core is `IntentEngine.kt`: signal recording,
decayed aggregate profile, ranking, confidence, reason codes,
feedback/suppression, seeding, pruning and versioned serialisation.
It has no Android, Compose, network, account or UI dependency.
`IntentStore.kt` is the Android adapter: consent/toggles, surface
detection, SharedPreferences storage, usage-score input and reason
text. UI lives in `IntentUi.kt` plus existing dock/Library/search/
widget surfaces.

## Data minimisation

Stored: decayed weights keyed by package/category/surface/time/
transition, last launch timestamps for suggested apps, feedback and
suppression expiry. Bounded maps, decay and pruning keep the profile
small.

Not stored by the Intent Engine: search text, notification titles or
bodies, calendar titles, precise location, page content, contacts,
files, raw event history or anything read inside another app.
Existing Discover interest learning remains separate and keeps its
own toggles and reset.

The profile is excluded from Android backup, device transfer and
Boo(k) settings export/import. Explicit choices (enabled, reasons,
sensitivity) may travel in a settings export; learned data and pause
state may not.

## Time model (v194, Step 2e)

The four time buckets (night/morning/afternoon/evening) are a
CONTEXT ASSIGNMENT, not a property of the clock. Assignment is
`IntentTimeBucket.forHourShifted(hour, dayStartShift)`:

- The fixed boundaries (morning from 05:00) are the cold start:
  shift 0 reproduces them exactly.
- `IntentEngineCore.dayStartShift` learns the user's day-start
  from the profile's aggregate per-hour launch counts ("h|<hour>",
  no package in the key): the first hour after the longest quiet
  stretch (>= 3 hours at most half the average hourly count).
  Below 40 counted launches nothing is learned; the applied shift
  blends linearly and is fully applied at 160.
- Bucket KEYS never change; only the hour→bucket mapping rotates.
  Weights recorded earlier keep the bucket they were recorded
  under — the model adapts going forward.

CONTRACT for the shared-core unification (Step 5): every app must
assign buckets with this same function and these same constants
(LEARN_MIN_TOTAL 40, LEARN_FULL_TOTAL 160, quiet = half the
average, minimum stretch 3h). The Browser's hand-rolled fixed
boundaries (afternoon 12–17, evening 18–23) DIVERGE from this and
must be replaced at unification, or the shared brain's timeApps
keys will mean different things in different apps.

Also v194: dismissals record soft per-context negatives
(IntentProfile.contextNegativeApps — demote/suppress in one
bucket only, decaying with the context half-life, never a ban),
and the morning briefing's day is the USER-day (the calendar
date of now minus the day-start hour), not the calendar day.

## Future shared brain

The intended ecosystem model is one user profile with separate
device habit layers, synchronised only through end-to-end encrypted
blobs whose keys stay on the user's devices. That is a future
product and compliance change, not a hidden v132 feature. Before it
ships it needs pairing/recovery design, merge semantics, privacy
policy and Play data-safety updates, and explicit user consent.

Merge design constraints for that future work:

- Global explicit feedback needs tombstones so `Don't suggest` and
  `Allow again` converge instead of resurrecting each other.
- Decayed counters need device-scoped contributions or another
  merge-safe representation; naively adding two decayed totals would
  double-count after every sync.
- Surface habits remain namespaced by device class/surface and are
  never flattened into one routine.
- Profile format is versioned (`book-intent`, format 1) and decoders
  must reject or quarantine unknown/corrupt data rather than crash.

## Rust decision

This follows `~/workspace/ecosystem/architecture-decision.md`:
native UI shells (Kotlin/Compose for Boo(k) on Android), one shared
Boo(k) design system, and one Rust core for deterministic intent,
sync, crypto, search and blocking when extraction is safe.

Rust is a strong candidate for the shared deterministic core, but
v132 does **not** add a native Rust library to Boo(k).

Why not now:

- Boo(k) is a launcher: a native crash or ABI/loading problem can
  become a home-screen crash loop. Perfection and direct-update
  reliability matter more than using Rust for its own sake.
- A Play-ready native core needs reproducible builds for every ABI,
  16 KB page-size alignment checks, symbol/strip policy, signing and
  bundle verification, size/battery measurement and a maintained
  JNI/UniFFI boundary. None of that improves v132 ranking quality.
- The current core is small, pure and unit-tested. Extracting it
  later is straightforward if the boundary stays clean.

Extraction path when browser/WalhSys work makes sharing real:

1. Freeze golden test vectors from the Kotlin core: profile decode,
   record, decay, feedback, prune and ranking outputs.
2. Create a Rust crate with the same value types and a narrow API:
   `decode`, `encode`, `record_launch`, `apply_feedback`, `rank`,
   `prune`, later `merge` and crypto/sync envelope functions.
3. Decide float determinism explicitly. Either keep IEEE-754 `f64`
   with canonical ordering and tolerance-based golden tests, or move
   scoring to fixed-point integers before extraction. Do not let each
   platform drift silently.
4. Use UniFFI or a hand-written, audited JNI/C ABI. Keep Android UI,
   permissions, usage-stats access and lifecycle in Kotlin/Compose.
5. Ship only after ABI, alignment, size, startup, battery and
   crash-safety verification on slab, cover and inner surfaces.

## Kotlin Multiplatform comparison

Kotlin Multiplatform would share the current core with Android and
desktop JVM/WalhSys tooling with less native-boundary risk, and it
keeps one language for the launcher team. Its weak points are the
future browser/WalhSys native surfaces: iOS/macOS/Windows/Linux
packaging still needs platform shells, and a KMP core is less natural
as a small embeddable library inside a Chromium-based browser or a
Rust/C++ system component.

Rust is the better long-term shared-core candidate if the browser and
WalhSys become real native products, because one crate can serve
Android, desktop and browser-adjacent code with explicit memory and
concurrency control. KMP is the lower-risk path if the ecosystem
stays Kotlin-first. The v132 boundary deliberately keeps both doors
open: pure deterministic logic, versioned serialisation, no Android
types in the core, and platform adapters outside it.

## Smart-first design (v132 audit)

Barney's direction: Boo(k) should be more intuitive, modern,
beautiful, immersive and smart-first, and the ecosystem design
language should be built from Boo(k). v132 deliberately does not
redesign settled v125 visuals. The safe, coherent smart-first
changes in this build are behavioural:

- intelligence moves into existing surfaces (dock fill, For now,
  Library For now, search ordering) instead of adding a new
  "AI" screen or moving pinned apps;
- every suggestion can explain itself in one quiet line, and
  long-press feedback (Not now / Don't suggest / Why this?) is
  discoverable without new gestures;
- controls live in the existing nested Privacy & learning tree
  with pause/strength/reasons/reset as options, never forced;
- cover/inner/slab habits stay separate, so the interface is
  stable while the ranking is contextual.

Larger visual proposals (new motion language, immersive ambient
states, capsule-as-intent-surface, cross-device continuity UI)
belong to the ecosystem design-language workstream, to be audited
against device screenshots before they touch the launcher. The
settled rules remain: built-in status bar, no dock while search
is active, capsule behaviour, dock icon caps, no split screen.

## Gesture and customisation pass (v132)

- No new edge, swipe or system-gesture surface is added. Android
  edge-back/predictive-back, home, recents, shade/quick settings,
  assistant and keyboard gestures are untouched in gesture-nav and
  3-button modes, on cover/inner/slab, portrait and landscape.
- The only new gesture is long-press on a For now widget app,
  matching the existing long-press app-menu pattern. Tap still
  launches; page-edit overlay still blocks taps/long-presses so
  widget drag/resize cannot collide with feedback.
- App-menu "Why this?" is a normal menu row; dialogs dismiss with
  back/outside tap like existing Boo(k) dialogs.
- Customisable/disableable: Intent Engine master switch, pause
  7 days, suggestion strength (Gentle/Balanced/Strong), show
  reasons, per-app Not now / Don't suggest / Allow again /
  Forget, full reset, existing dock smart-fill toggle, and the
  existing learn-from toggles/consent. Safe defaults: on with
  Balanced strength only after wizard consent; pinned apps never
  move; low confidence falls back to recency/frequency.
- Explicit choices export with settings; learned profile,
  feedback suppressions and pause state never export/import.
- Naming: "For now" is the smart shelf/widget (internal category
  id stays "Suggested" so existing layouts/data are unchanged),
  "Why this?" is the explanation entry, "Continue" is reserved
  for future task/cross-device continuity surfaces (not in v132).
