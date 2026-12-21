# Boo(k) Launcher — Google Play compliance checklist

Standing rule (Barney, 17 Dec 2026): **every build** must stay
Google Play compliant. Before delivering any build, re-check this
list; if a change touches permissions, data use, network calls or
target API, update this file, `PRIVACY_POLICY.md`, the wizard
disclosures and the in-app Privacy & permissions card in the same
build.

## Target API

- [x] `targetSdk 36`, `compileSdk 36` (v37). Play requires target
  API 36 for new apps/updates from 31 Aug 2026. Toolchain note:
  API 36 platform installed under `toolchain/android-sdk`;
  `android.suppressUnsupportedCompileSdk=36` in gradle.properties
  because AGP 8.7.3 predates API 36 — upgrade AGP when the local
  Maven cache allows, then drop the suppression.
- [ ] Re-check Play target-API deadline every August; bump within
  the same release cycle.

## Permissions & declarations (Play Console)

Each permission is requested only after an in-wizard prominent
disclosure explaining purpose, is skippable, and the feature
degrades gracefully without it.

| Permission | Purpose | Play declaration |
|---|---|---|
| QUERY_ALL_PACKAGES | Launcher core: list/categorise/launch apps, device search; v54 also discovers/reads user-chosen third-party icon packs (standard ADW/GO/Nova theme intents declared in `<queries>`) | App visibility declaration — eligible use case: launcher |
| REQUEST_DELETE_PACKAGES | Long-press Uninstall (v93): ACTION_DELETE with system confirmation always shown | Sensitive-permission declaration — launcher app management; core launcher function, no silent deletion |
| PACKAGE_USAGE_STATS | Recents, smart dock fill, For now ranking, usage learning | Usage-access declaration |
| SYSTEM_ALERT_WINDOW | Live Capsule over other apps (user-enabled) | Overlay declaration — user-facing capsule |
| Notification listener | Live Capsule + icon dots | Notification-listener declaration |
| Accessibility service | Pull-down shade/QS + double-tap lock global actions only; `canRetrieveWindowContent=false` | Accessibility declaration + in-app prominent disclosure (wizard 'Gestures & recent apps' card, Settings privacy card, service description string) |
| FOREGROUND_SERVICE + SPECIAL_USE | Capsule overlay service, subtype property set | FGS special-use declaration |
| READ_CONTACTS | Boo(k) Search contacts (optional) | Runtime permission, core search feature |
| READ_MEDIA_IMAGES/VIDEO/AUDIO (+READ_EXTERNAL_STORAGE ≤32) | Boo(k) Search files (optional) | Photo/video permissions policy: broad access for device-wide file search; justify in declaration, offer limited access if Play requires |
| READ_CALENDAR | At-a-glance next event + optional title-keyword learning | Runtime permission |
| ACCESS_COARSE_LOCATION | Weather + optional town-name topic | Runtime permission; no precise/background location |
| RECORD_AUDIO | Voice search only while speaking | Runtime permission |
| USE_BIOMETRIC, VIBRATE, SET_WALLPAPER, INTERNET | Hidden-apps unlock, haptics, wallpaper chooser, feeds/weather/search | Normal/install-time |

Not used (keep it that way without a new disclosure + declaration):
precise/background location, SMS/call log, device admin, exact
alarms, all-files access, advertising ID, accounts, payments.

## Data safety form (Play Console answers)

- Data collected/shared by developer: **none** — no servers, no
  analytics/ads SDKs, no account.
- On-device processing only: apps, notifications, contacts,
  files, calendar, coarse location, usage, learned interests.
- Third-party requests at user direction (feeds, Open-Meteo
  weather, Google search/voice) disclosed in the privacy policy.
  v43: weather tap opens the local forecast directly from
  coarse coordinates (Met Office geohash link in the UK,
  AccuWeather coordinate search elsewhere, coordinates rounded
  before they leave the phone, only in the tapped link). The
  v39-v42 Open-Meteo geocoding and BigDataCloud endpoints are
  REMOVED. Answer the data-safety "shared" questions
  consistently with the policy text at submission time.
- Data encrypted in transit: HTTPS only;
  `usesCleartextTraffic=false`.
- Deletion: uninstall deletes all app data; learned interests
  removable/resettable in-app; prefs excluded from cloud backup
  and device transfer (`data_extraction_rules.xml`).
- Privacy policy URL: policy complete (v125:
  `PRIVACY_POLICY.md`, `docs/privacy-policy.md`,
  hosted-ready `docs/privacy-policy.html`). Enable GitHub
  Pages (main, /docs) to publish at
  https://tothbar25.github.io/book-launcher/privacy-policy.html
  — **not yet enabled (404 verified 20 Dec 2026)**; add
  contact email, paste URL in Console, and only then add
  an in-app link. Exact steps: docs/play/PLAY_RELEASE.md.

## In-app disclosures

- [x] Setup wizard (v57): sensitive permissions grouped into
  three plain-language benefit-card screens (pop-ups /
  gestures & recents / nice extras), each card explained and
  skippable, Android prompts one at a time, deferrable to
  first use / Settings. Visual summary with Change jumps.
- [x] Device-learning toggles default ON, shown with turn-off
  switches in the wizard; **no outside-launcher learning runs
  until the wizard is completed** (`Prefs.learningConsented`,
  notification-listener gate). Settings copy matches.
- [x] Settings → About & access → Privacy & permissions card.
- [x] Accessibility justification in wizard, service description
  string and privacy card: global actions only, no screen
  content, no data collection.
- [x] Store listing pack in repo (v125, docs/play/): listing
  EN+HU, icon 512, feature graphic 1024x500, content-rating
  answers, target audience, app-access reviewer instructions,
  declarations, data safety, release notes, signed AAB.
- [ ] Account-only: Play Console app creation, Play App
  Signing enrolment (pinned key as upload key), Pages
  hosting + contact email, declaration submission, phone
  screenshots (device), coffee products/merchant, testing
  track. Exact steps: docs/play/PLAY_RELEASE.md.

## Every-build checks

1. Manifest diff: any new permission/service → disclosure +
   declaration row above + privacy-policy update.
2. No new network endpoint without a privacy-policy line.
3. No analytics/ads/tracking SDKs.
4. About version string matches versionName.
5. This checklist + README compliance section still accurate.

- v42: no new permission; one new endpoint
  (api.bigdatacloud.net reverse-geocode, coordinates rounded
  to ~1km, only when on-device town lookup fails) disclosed
  in the privacy policy in the same build. BBC Weather town
  resolution reworked; capsule/pancake/clock fixes only
  otherwise.
- v39: no new permission; one new endpoint
  (geocoding-api.open-meteo.com, town name only) disclosed
  above + privacy policy updated in the same build.
- v38.1: crash-fix refactor only (HomeScreen split for
  VerifyError) + internal renames to Boo(k) naming.
  No new permission (aapt2 diff vs v38 identical), no
  new endpoint/SDK, package id unchanged. Privacy
  policy unchanged and still accurate.
- v40: UI/animation only (Discover dock inset, dock-position
  quick menu, capsule centring/animation/crossing, pancake
  look). No new permission (aapt2 diff vs v39 identical),
  no new endpoint/SDK, target API 36, About 0.40.0.
- v41: UI only (frameless pancake, bottom-dock capsule
  centred on measured search-button gap, capsule
  pancakes on App Library). No new permission (aapt2
  diff vs v40 identical), no new endpoint/SDK, target
  API 36, About 0.41.0.
- v43: no new permission; two endpoints REMOVED
  (geocoding-api.open-meteo.com, api.bigdatacloud.net);
  weather tap now opens Met Office (UK geohash) /
  AccuWeather (coordinate search) links built on-device.
  Privacy policy + this checklist updated in the same
  build. Capsule placement/animation/timing only
  otherwise. Target API 36, About 0.43.0.
- v44: UI/animation only (capsule crossing repeat fix,
  Library pancake transition animation). No new
  permission, no new endpoint/SDK, target API 36,
  About 0.46.0. Privacy policy unchanged and still
  accurate.

- v45: animation/clock only; no new permission/endpoint/SDK; About 0.46.0.
- v46: capsule animation/retraction + grid-size sliders only; no new permission/endpoint/SDK; About 0.46.0.
- v47: Pixel layout/widget/search/colour fixes only; no new permission (aapt2 diff vs v46 identical), no new endpoint/SDK; target API 36, About 0.47.0. Privacy policy unchanged and still accurate.
- v48: button colours/page-edit frame/widget edit gating/overflow jump/Library drag/category drag/Custom rename only; no new permission (aapt2 diff vs v47 identical), no new endpoint/SDK; target API 36, About 0.48.0. Privacy policy unchanged and still accurate.
- v49: widget touch interception/page-edit toolbar insets only; no new permission (aapt2 diff vs v48 identical), no new endpoint/SDK; target API 36, About 0.49.0. Privacy policy unchanged and still accurate.
- v50: widget-edit/category-drag gesture fixes only; no new permission (aapt2 diff vs v49 identical), no new endpoint/SDK, target API 36, About 0.50.0. Privacy policy unchanged and still accurate.
- v51: overlay touch-flag/Done fix, widget drag handles removed, Discover News + Entertainment default only; no new permission (aapt2 diff vs v50 identical), no new endpoint/SDK, target API 36, About 0.51.0. Privacy policy unchanged and still accurate.
- v52: widget-edit tap-outside coordinate fix only; no new permission (aapt2 diff vs v51 identical), no new endpoint/SDK, target API 36, About 0.52.0. Privacy policy unchanged and still accurate.
- v53: scroll edge fades only (shared ScrollFade.kt, all
  scroll containers); no new permission (aapt2 diff vs
  v52 identical), no new endpoint/SDK, target API 36,
  About 0.53.0. Privacy policy unchanged and still
  accurate.
- v54: capsule cancel, widget/clock drag, Material You themed
  icons + palette menu, third-party icon packs, Material You
  notification dot, centred minus badges. No new permission
  (icon-pack discovery uses the existing QUERY_ALL_PACKAGES
  launcher declaration plus minimal `<queries>` theme intents),
  no new endpoint/SDK, target API 36, About 0.54.0. Privacy
  policy updated (icon-pack reading on-device); wizard refreshed
  (icon style/palette/dot choices).

- v55: widget-drag/page-swipe root-cause fixes, Material You
  glyph size, icon scope, Liquid Glass, manual Expressive
  tokens on Material3 1.4.0 (BOM 2025.09.01, Kotlin 2.2.20;
  MaterialExpressiveTheme/MotionScheme are internal in stable
  1.4.0), hidden-apps back to Library, settings rework into
  nested submenus with deep-link paths, and Buy the dev a
  coffee via Google Play Billing Library 9.2.1 (one-time
  consumables coffee_1/coffee_3/coffee_5/coffee_10; custom
  whole-pound amounts are a combination of those fixed
  products, one Play payment at a time). New permission:
  com.android.vending.BILLING (from the Billing library).
  No external payment links. No other new endpoint/SDK.
  Target API 36, About 0.55.0. Privacy policy updated
  (purchases). Wizard refreshed (icon scope, Liquid Glass,
  new settings names); no coffee prompt in wizard.
  Play Console setup still required before coffee can charge:
  merchant profile, create the four one-time products with
  the exact IDs/prices above, upload to internal/closed
  testing, add licence testers.

- v56: Frosted Glass replaces Liquid Glass (visual only,
  same scheme ids), Appearance > Theme rename, visual
  Theme chooser + visual Settings/wizard choosers,
  widget/Clock cross-page drag like icons, menu audit
  tweaks (selected/danger states, check chips, coffee
  price cards). No new permission (aapt2 diff vs v55
  identical), no new endpoint/SDK, target API 36, About
  0.56.0. Privacy policy unchanged and still accurate
  (no data-handling change). Wizard refreshed (same
  visual choosers, Frosted Glass names).

- v57: element-darkness preview mock (was button-like
  Dock/Search pills), notification number badge centred,
  Clear recents in device/global search (same Recent/Clear
  as Google mode, on-device list only), setup wizard
  simplified for non-technical users (15 -> 10 steps,
  permissions grouped into 3 plain-language card screens,
  Skip for now / Skip setup, visual summary cards with
  Change jumps; learning toggles still default on and
  off-able, coffee still not in wizard), widget custom
  scale-up 100/125/150/200% (host told native size, view
  scaled; footprint grows, e.g. 1x2 at 200% fills 2x4),
  hidden-apps back-gesture root cause fixed (stale
  HomeReset counter re-fired on HomeScreen remount and
  overrode the Library return; handled-counter guard +
  explicit vault BackHandler). Signing verified before
  build: signing/debug.keystore pinned in
  app/build.gradle.kts, v54/v55/v56 certs identical.
  No new permission/endpoint/SDK; privacy policy
  unchanged and still accurate. Target API 36.

- v58: upscaled-widget centring + edit panel in bounds,
  book-style drag onto the other visible page, Settings
  search above keyboard, generic Settings entry resets to
  root (deep links preserved), call/live capsule 2s
  pancake (ringing exempt), language setting
  (Appearance > Language, System default, 20 languages,
  core-UI dictionary, Arabic RTL), Discover 75 country
  editions + custom RSS (user URLs stored on-device,
  fetched directly, HTTPS; cleartext stays disabled so
  http feeds will not load), 9 icon shapes, capsule close
  at action-row edge distance, padlock pictogram fix,
  per-app lock (Privacy & learning > Locked apps, same
  PIN/biometric as hidden apps, Boo(k)-only enforcement,
  list on-device), search providers (Google default,
  Bing/DuckDuckGo/Brave/Ecosia/Yahoo/Startpage/Qwant;
  names + colour cues only, no logos/endorsement;
  queries/suggestions to chosen provider). No new
  permission expected (verify aapt2 diff vs v57), no new
  SDK. Privacy policy updated (custom feeds, locked
  list, provider search). Wizard refreshed: language
  step early (11 steps), icon shape, search provider,
  summary cards; existing users default System language
  / Google / squircle / nothing locked and are not
  forced through the wizard. Direct-update gate: same
  package, versionCode 64 > v57 63, pinned
  signing/debug.keystore, cert must match v57.

- v59: automatic-dock mode cards + confirm/toast,
  translation coverage completed for launcher chrome
  (527 dictionary keys x 19 languages; headlines/app
  names stay source language), "Ask every time" lock
  wording, Library/settings scroll-fade strength fix +
  bottom padding, scaled-widget centre pivot fix,
  widget-drag remove-pill/ghost-offset fixes, Discover
  settings empty-page root cause fixed (sources/interests
  were nested under the left-page branch), capsule
  retract-once guard (live reposts within 20s are updates,
  not new arrivals; live retract goes straight to
  pancake), new adaptive launcher icon (ghost + open
  book, monochrome themed variant), page-edit frame
  dock-side gap consistent inner/outer (panel inset only,
  dock unchanged). No new permission, endpoint or SDK;
  privacy policy unchanged and still accurate. Wizard
  text fully translated; existing users not forced
  through it. Direct-update gate: same package,
  versionCode 65 > v58 64, pinned signing/debug.keystore,
  cert must match v58 (verified before delivery).
  Icon-shape artwork fill: non-squircle shapes scale
  icon artwork past the mask edge (bitmap-level) so the
  shape visibly reshapes icons on every surface;
  squircle default unchanged. No data change.

- v61: page-edit toolbar labels centred/shrink-to-fit
  in all languages (hu "Add page" -> "Új oldal");
  landscape page-edit toolbars end clear of the dock
  (outer portrait unchanged); book pages use layout
  offset so drag ghost/landing/footprint share root
  geometry; App Library not composed in page edit and
  edit area clipped; widget RemoteViews child fills
  host bounds, provider size options re-pushed at
  0.1dp precision on every layout change (fold/
  orientation/book-full/grid/scale); page-edit widget/
  clock pointer-down claims the gesture so horizontal
  drags are not stolen by page scroll; minimised
  multi-capsule shifted inward for a 10dp edge inset
  (overlay window 132dp minimised, hidden still
  NOT_TOUCHABLE). Battery (background): overlay
  service no longer polls every 400ms — event-driven
  refresh + deadline-only tick, idle = no wakeups;
  notification badge scan debounced/coalesced 300ms,
  label/icon cached per package+shape, no-op reposts
  skipped; media/call tick 1s; weather coarse
  last-known only (no GPS provider), 30-min cache,
  single in-flight fetch; calendar glance cached
  5 min, minute-aligned tick; Discover/Entertainment
  cache TTL 30 min (pull refresh forces); learning
  scans throttled to 6-hourly; usage-stats queries
  cached (recents 60s, smart-fill 15 min). No wake
  locks, no WorkManager, no exact alarms, no new
  permission/endpoint/SDK; foreground-service use
  unchanged (specialUse, user-enabled overlay only);
  Doze/App Standby respected (no polling to defeat
  them). Privacy policy unchanged and still accurate.
  Direct-update gate: same package, versionCode 67 >
  v60 66, pinned signing/debug.keystore, cert must
  match v60 (verified before delivery).

- v62: app-inventory freshness — LauncherApps.Callback +
  package broadcast receiver (install/remove/replace/change,
  all profiles) mark the app list dirty and every surface
  (library, search, settings) reloads; cheap fingerprint
  check on resume/home press catches missed callbacks.
  Event-driven only, no polling (v61 battery rules kept);
  no new permission (QUERY_ALL_PACKAGES already declared
  for the launcher core function), no new endpoint/SDK.
  Library search fixes: measured IME shrink for the search
  bar/results (bar no longer clipped behind keyboard),
  stable usage-aware ranking, results scroll reset per
  query, dock stays visible during library search.
  Privacy policy unchanged and still accurate.
  Direct-update gate: same package, versionCode 68 >
  v61 67, pinned signing/debug.keystore, cert must
  match v61 (verified before delivery).

- v63: user category overrides + custom categories
  (long-press > Move to category; Settings > App Library >
  Categories & sorting manages custom categories and moved
  apps). Override/custom-category data (app component keys,
  user-typed category names, icon/colour choices) stored
  on-device only in app preferences; never transmitted.
  Auto-categorisation remains deterministic on-device
  rules (package/label keywords + ApplicationInfo.category
  fallback); no network, no ML, no new permission (aapt2
  permissions diff vs v62 identical), no new endpoint/SDK.
  Dock now hidden while any search bar is active (reverts
  v62 dock-during-library-search). Privacy policy
  unchanged and still accurate (on-device app list +
  categorisation already covered). Direct-update gate:
  same package, versionCode 69 > v62 68, pinned
  signing/debug.keystore, cert identical to v62
  (b0421d87... verified before delivery).

- v64: App Library edit mode (long-press/pinch or Edit
  chip; category reorder drag, add/remove/rename custom
  categories, sort, Done — mirroring page edit). Category
  drag now exists only in edit mode; order persists once
  on drop to the same on-device preferences as v63. No
  new permission (aapt2 permissions diff vs v63
  identical), no new endpoint/SDK, no new data collected
  or transmitted; privacy policy unchanged and still
  accurate. Direct-update gate: same package, versionCode
  70 > v63 69, pinned signing/debug.keystore, cert
  identical to v63 (b0421d87... verified before delivery).

- v65: custom-category icon/colour now optional (None
  default; existing choices kept, clearable); Library
  edit bottom toolbar removed (Sort stays outside edit,
  Add via + tile last in grid, Done chip remains);
  category drag/scroll gesture rework in edit mode.
  No new permission (aapt2 permissions diff vs v64
  identical), no new endpoint/SDK/data; category data
  remains on-device preferences only; privacy policy
  unchanged and still accurate. Direct-update gate:
  same package, versionCode 71 > v64 70, pinned
  signing/debug.keystore, cert identical to v64
  (b0421d87... verified before delivery).

- v66: Library-edit category drag root-coordinate fix
  (ghost from absolute root finger position + pickup
  offset; edge auto-scroll re-slots; opaque same-size
  ghost). No new permission (aapt2 permissions diff vs
  v65 identical), no new endpoint/SDK/data; category
  order remains on-device preferences only; privacy
  policy unchanged and still accurate. Direct-update
  gate: same package, versionCode 72 > v65 71, pinned
  signing/debug.keystore, cert identical to v65
  (b0421d87... verified before delivery).

- v67: Library-edit category-drag visual polish only
  (opaque lifted ghost tile/label pill, subtle landing
  placeholder, uniform grid dim while dragging, neighbour
  glide easing). Reorder logic/drop persistence unchanged.
  No new permission (aapt2 permissions diff vs v66
  identical), no new endpoint/SDK/data; category order
  remains on-device preferences only; privacy policy
  unchanged and still accurate. Direct-update gate: same
  package, versionCode 73 > v66 72, pinned
  signing/debug.keystore, cert identical to v66
  (b0421d87... verified before delivery).

- v68: Live Capsule action buttons fixed (End call /
  Answer / Decline / Reply / Mark read / media): buttons
  are no longer children of the card tap-to-open area,
  actions dispatch their own notification PendingIntent
  only (BAL opt-in only for activity PendingIntents),
  Reply uses inline RemoteInput. No new permission, no
  new endpoint/SDK/data; notification content/actions
  remain on-device via the existing notification-access
  grant; privacy policy unchanged and still accurate.
  Direct-update gate: same package, versionCode 74 >
  v67 73, pinned signing/debug.keystore, cert identical
  to v67 (b0421d87... verified before delivery).

- v69: ongoing-call capsule stays the minimised bubble
  (no edge pancake during a call, launcher or overlay);
  End call minimises pending verification instead of
  dismissing a possibly-live call; Light Clear and
  Frosted Glass Light Clear themes (no white scrim over
  wallpaper); narrow/slab page-edit toolbar compaction.
  No new permission, no new endpoint/SDK/data; privacy
  policy unchanged and still accurate. Direct-update
  gate: same package, versionCode 75 > v68 74, pinned
  signing/debug.keystore, cert identical to v68
  (b0421d87... verified before delivery).

- v70: label-fit audit (option cards/segmented/chips no
  longer break mid-word in any language; 4-across cards
  drop to 2x2 on narrow panes); background tint slider
  (white <-> clear <-> black over the wallpaper, replacing
  v69 Light Clear variants, migrated to tint 0; home text
  auto-contrast + shadow in the clear zone); stuck
  test-notification capsule fixed (synthetic test expires,
  capsule state reconciles with the shade, no orphan icon);
  AI assistant list detected from installed voice services/
  assist handlers/known AI apps (Gemini direct-selection
  fixed, refreshes on install/uninstall, two intent
  <queries> added, no new permission).
  No new permission, no new endpoint/SDK/data; tint is an
  on-device preference; privacy policy unchanged and still
  accurate. Direct-update gate: same package, versionCode
  76 > v69 75, pinned signing/debug.keystore, cert
  identical to v69 (b0421d87... verified before delivery).

- v71: "Recent apps in dock" toggle (Settings > Home
  screen > Dock + wizard dock step; on by default,
  unchanged; off = dock-set apps only, no recents
  query run); dock slot priority fixed (pinned/dock-set
  apps always first, recents only fill leftover slots
  while icons stay readable — slab bottom dock no
  longer hides pinned apps behind recents); side-dock
  app-grid geometry fixed (category/search/folder grids
  derive columns/icon/label from actual width instead
  of a fixed 62dp icon in ~43dp cells).
  No new permission, no new endpoint/SDK/data; the
  toggle is an on-device preference; privacy policy
  unchanged and still accurate. Direct-update gate:
  same package, versionCode 77 > v70 76, pinned
  signing/debug.keystore, cert identical to v70
  (b0421d87... verified before delivery).

- v72: slab search layout fixes (device/provider
  search bar no longer squashed by the overlay column
  cap — panel is the flexible child, chrome reserve
  corrected, IME/nav padding no longer double-counted;
  Categories/Settings chip rows wrap instead of
  clipping; provider panel scrolls); dock icon fit
  corrected for AppIcon intrinsic padding (last dock
  icon no longer clipped); Library search pill anchored
  to the actual dock height so search buttons do not
  jump between home and App Library; icon shape masks
  inset ~1px so edges are not tangent-clipped; widget
  host no longer rounded-clips provider content and
  reports exact size options.
  No new permission, no new endpoint/SDK/data; privacy
  policy unchanged and still accurate. Direct-update
  gate: same package, versionCode 78 > v71 77, pinned
  signing/debug.keystore, cert identical to v71
  (b0421d87... verified before delivery).

- v73: upscaled-widget touch fix (host view occupies
  the full scaled footprint, native RemoteViews child
  scaled inside it so touches inverse-map across the
  whole footprint); optional tutorial (Settings >
  About & access > Tutorial, offered at wizard end,
  skippable/replayable, never forced); setup wizard
  re-run from Settings restarts at step 1 with choices
  prefilled. No new permission, no new endpoint/SDK/
  data; privacy policy unchanged and still accurate.
  Direct-update gate: same package, versionCode 79 >
  v72 78, pinned signing/debug.keystore, cert
  identical to v72 (b0421d87... verified before
  delivery).

- v74: upscaled-widget visual fix (RemoteViews child
  measured at native size before scaling, so the scaled
  composition fills the footprint symmetrically instead
  of cropping; v73 whole-footprint touch mapping kept);
  widget scale panel clamped clear of the side dock.
  No new permission, no new endpoint/SDK/data; privacy
  policy unchanged and still accurate. Direct-update
  gate: same package, versionCode 80 > v73 79, pinned
  signing/debug.keystore, cert identical to v73
  (b0421d87... verified before delivery).
  v74 also: tutorial upgraded (sections/contents/
  skip step-section-all/resume, mock illustrations,
  Move to category taught explicitly); search buttons
  stay vertical with bottom dock, dock uses freed width.
  v74 also: optional Taskbar overlay (default off,
  user-enabled, same display-over-apps permission and
  special-use FGS declaration family as the capsule;
  handle above nav bar, no accessibility use).

## v74 final additions
- Taskbar drag-to-split/pop-up (taskbar only) and
  long-press Open/Split/Pop-up menu (dock + taskbar)
  via public LAUNCH_ADJACENT + setLaunchBounds only.
  No app-pair/bubble forcing: bubbles are
  notification-only; UI states this.
- Capsule X cancels shade notification via existing
  NotificationListenerService (already declared);
  ongoing non-dismissible fallback capsule-only.
- Changelog in-app; no new data/permissions.

- v75: capsule media glyph drawn/centred only.
  No new permission/endpoint/SDK/data; privacy
  policy unchanged. Direct-update gate: same
  package, versionCode 81 > v74 80, pinned keystore,
  cert identical to v74 (verified before delivery).

- v76: dock band geometry + taskbar trigger confined
  to nav/gesture strip, IME-hidden, exact dock copy.
  No new permission/endpoint/SDK/data; same overlay
  permission, no accessibility use. Privacy policy
  unchanged. Direct-update gate: same package,
  versionCode 82 > v75 81, pinned keystore, cert
  identical to v75 (verified before delivery).

- v77: search pill geometry/style options, taskbar
  slide/swipe-hide + visual showcase, What's new
  pop-up removed (Settings changelog only).
  No new permission/endpoint/SDK/data; privacy
  policy unchanged. Direct-update gate: same
  package, versionCode 83 > v76 82, pinned keystore,
  cert identical to v76 (verified before delivery).

- v78: taskbar slide/handle/drag fixes, bubble menu
  gated to Pixel Android 17+, dock band alignment,
  fused side search vertical, search-options pop-up,
  dock settings sections, taskbar page-edit toggle,
  frameless dock/search option, settings reorder.
  No new permission/endpoint/SDK/data; same overlay
  permission, no accessibility use. Privacy policy
  unchanged. Direct-update gate: same package,
  versionCode 84 > v77 83, pinned keystore, cert
  identical to v77 (verified before delivery).

- v79: taskbar handle visibility/edge placement,
  fused search dock fit. No new
  permission/endpoint/SDK/data; same overlay
  permission, no accessibility use. Privacy policy
  unchanged. Direct-update gate: same package,
  versionCode 85 > v78 84, pinned keystore, cert
  identical to v78 (verified before delivery).

- v81: split-screen trampoline activity (exported=false, no new permission/endpoint/data; usage-events foreground capture already-declared PACKAGE_USAGE_STATS, on-device only); shorter pancake; taskbar side-swipe-only option. Permissions unchanged.
- v80: taskbar long-press menu opaque vertical stack;
  split-screen adjacent launch explicit component.
  No new permission/endpoint/SDK/data; public
  FLAG_ACTIVITY_LAUNCH_ADJACENT only, no hidden API.
  Privacy policy unchanged. Direct-update gate: same
  package, versionCode 86 > v79 85, pinned keystore,
  cert identical to v79 (verified before delivery).

- v82: split trampoline opaque/onResume/same-pane
  hand-back; Samsung multiwindow meta-data +
  uses-library (required=false, no new permission);
  pancake alpha matched to taskbar handle. No new
  permission/endpoint/SDK/data; no hidden API
  (setLaunchWindowingMode @TestApi not used).
  Privacy policy unchanged.

- v83: wide-capsule edge inset 10->7dp (dock's);
  taskbar trigger touch window shrunk side
  36x220->22x150, bottom 190x40->140x28. No new
  permission/endpoint/SDK/data, no new UI strings.
  Privacy policy unchanged. Direct-update gate:
  same package, versionCode 89 > v82 88, pinned
  keystore, cert identical to v82 (verified
  before delivery).

- v84: wide capsule actual-edge anchoring at dock
  inset; Settings grid controls edit active layout
  system (bottom-dock slab fix); taskbar trigger
  touch midpoint side 29x185 / bottom 165x34.
  No new permission/endpoint/SDK/data, no new UI
  strings. Privacy policy unchanged. Direct-update
  gate: same package, versionCode 90 > v83 89,
  pinned keystore, cert identical to v83
  (verified before delivery).

- v85: taskbar IME probe window (invisible 1px
  overlay fitted to IME inset only; no input
  content read, no new permission — existing
  overlay permission); taskbar hides while
  keyboard open; search chips order matched to
  dock pill. No new permission/endpoint/SDK/data,
  no new UI strings. Privacy policy unchanged.
  Direct-update gate: same package, versionCode
  91 > v84 90, pinned keystore, cert identical
  to v84 (verified before delivery).

- v86: taskbar IME probe gains
  FLAG_ALT_FOCUSABLE_IM + height-shrink fallback
  signal so keyboard detection actually fires;
  trigger zero-area while IME open. No new
  permission/endpoint/SDK/data, no new UI
  strings, no input content read. Privacy policy
  unchanged. Direct-update gate: same package,
  versionCode 92 > v85 91, pinned keystore, cert
  identical to v85 (verified before delivery).

- v87: shown taskbar content padded by system
  bars to match launcher frame (window metrics
  read only). No new permission/endpoint/SDK/
  data, no new UI strings. Privacy policy
  unchanged. Direct-update gate: same package,
  versionCode 93 > v86 92, pinned keystore, cert
  identical to v86 (verified before delivery).

- v88: recorded dock frame in local prefs +
  taskbar screens pref; window location measured
  on-device only. No new permission/endpoint/SDK/
  data collection. Privacy policy unchanged.
  Direct-update gate: same package, versionCode
  94 > v87 93, pinned keystore, cert identical
  to v87 (verified before delivery).

- v89: menu reorder + wording only. No new
  permission/endpoint/SDK/data. Privacy policy
  unchanged. Direct-update gate: same package,
  versionCode 95 > v88 94, pinned keystore, cert
  identical to v88 (verified before delivery).

- v90 (0.90.0/96): taskbar summon automatic by navigation mode (reads navigation_mode secure setting, no new permission); summon selector/swipe-only toggle removed. No new permission/endpoint/SDK/data.

- v91 (0.91.0/97): IME probe overlay window
  REMOVED (it requested IME-target status via
  FLAG_ALT_FOCUSABLE_IM and could take keyboard
  insets from foreground apps); keyboard state
  sampled from WindowMetrics only, no input
  content read. Bottom button-nav trigger moved
  above nav bar. Automatic dock becomes one-time
  reset (local prefs). No new permission/
  endpoint/SDK/data. Privacy policy unchanged.
  Direct-update gate: same package, versionCode
  97 > v90 96, pinned keystore, cert identical
  to v90 (verified before delivery).

- v92 (0.92.0/98): nested-card surface/spacing
  polish only. No new permission/endpoint/SDK/
  data. Privacy policy unchanged. Direct-update
  gate: same package, versionCode 98 > v91 97,
  pinned keystore, cert identical to v91
  (verified before delivery).

- v93 (0.93.0/99): dock dedupe logic; NEW
  permission REQUEST_DELETE_PACKAGES for
  long-press Uninstall (was silently refused
  without it) — Play declaration: launcher app
  management, Android system confirmation always
  shown, no silent uninstall. No new endpoint/
  SDK/data. Privacy policy
  unchanged. Direct-update gate: same package,
  versionCode 99 > v92 98, pinned keystore, cert
  identical to v92 (verified before delivery).

- v94 (0.94.0/100): dock recents ordering fix
  (timestamped usage events + usage-stats fill
  under already-declared PACKAGE_USAGE_STATS,
  on-device only; local launch timestamps in
  existing prefs). No new permission/endpoint/
  SDK/data. Privacy policy unchanged.
  Direct-update gate: same package,
  versionCode 100 > v93 99, pinned keystore,
  cert identical to v93 (verified before
  delivery).

- v95 (0.95.0/101): taskbar follows actual
  dock placement per screen/orientation
  (inner portrait bottom). No new permission/
  endpoint/SDK/data. Privacy policy unchanged.
  Direct-update gate: same package,
  versionCode 101 > v94 100, pinned keystore,
  cert identical to v94 (verified before
  delivery).

- v96 (0.96.0/102): expanded capsule overlay
  placement matches home (internal top padding in
  full-screen overlay window). No new permission/
  endpoint/SDK/data. Privacy policy unchanged.
  Direct-update gate: same package,
  versionCode 102 > v95 101, pinned keystore,
  cert identical to v95 (verified before
  delivery).

- v97 (0.97.0/103): capsule overlay window
  fitInsetsTypes=0 so expanded/minimised
  placement matches home pixels. No new
  permission/endpoint/SDK/data. Privacy policy
  unchanged. Direct-update gate: same package,
  versionCode 103 > v96 102, pinned keystore,
  cert identical to v96 (verified before
  delivery).

- v98 (0.98.0/104): taskbar open/close slide
  rework (two non-resizing overlay windows).
  No new permission/endpoint/SDK/data. Privacy
  policy unchanged. Direct-update gate: same
  package, versionCode 104 > v97 103, pinned
  keystore, cert identical to v97 (verified
  before delivery).

- v99 (0.99.0/105): capsule overlay anchored to
  recorded home card top; dock divider softened.
  No new permission/endpoint/SDK/data (capsule
  frame top in existing prefs). Privacy policy
  unchanged. Direct-update gate: same package,
  versionCode 105 > v98 104, pinned keystore,
  cert identical to v98 (verified before
  delivery).

- v100 (0.100.0/106): taskbar seam elimination
  (trigger window invisible while shown, dock
  shadow removed, slide layer at rest dropped),
  divider alpha restored. No new permission/
  endpoint/SDK/data. Privacy policy unchanged.
  Direct-update gate: same package, versionCode
  106 > v99 105, pinned keystore, cert identical
  to v99 (verified before delivery).

- v101 (0.101.0/107): per-widget squircle clip
  option, empty-page cleanup on edit close. No new
  permission/endpoint/SDK/data (widget flag in
  existing prefs). Privacy policy unchanged.
  Direct-update gate: same package, versionCode
  107 > v100 106, pinned keystore, cert identical
  to v100 (verified before delivery).

## v102 (0.102.0, versionCode 108)
No new permission/endpoint/SDK/data. Gesture-exclusion
rects and media-session stop/dismiss use existing
overlay/notification access. Privacy policy unchanged.
Direct-update gate: same package, versionCode 108 >
v101 107, pinned keystore, cert identical to v101
(verified before delivery).

## v103 (0.103.0, versionCode 109)
No new permission/endpoint/SDK/data. Media deleteIntent
send + MEDIA_STOP dispatch use existing notification/
media-session access; layout inheritance and capsule
anchor are on-device prefs only. Privacy policy
unchanged. Direct-update gate: same package,
versionCode 109 > v102 108, pinned keystore, cert
identical to v102 (verified before delivery).

## v104 (0.104.0, versionCode 110)
No new permission/endpoint/SDK/data. Library overlay
wallpaper flag, handle gestures, continuous swipe,
call-capsule pancake timing, Configure gating,
For now drag, folder centre-drop are on-device
behaviour only. Privacy policy unchanged.
Direct-update gate: same package, versionCode 110 >
v103 109, pinned keystore, cert identical to v103
(verified before delivery).

## v105 (0.105.0, versionCode 111)
No new permission/endpoint/SDK/data. Capsule bubbles,
Library overlay backdrop/window geometry, back-key
handling, swipe thresholds and For now label sizing
are on-device behaviour only. Privacy policy unchanged.
Direct-update gate: same package, versionCode 111 >
v104 110, pinned keystore, cert identical to v104
(verified before delivery).

## v106 (0.106.0, versionCode 112)
No new permission/endpoint/SDK/data. Taskbar
overlay window geometry only (separate rail
window, exact bottom band height). Privacy
policy unchanged.
Direct-update gate: same package, versionCode 112 >
v105 111, pinned keystore, cert identical to v105
(verified before delivery).

## v107 (0.107.0, versionCode 113)
No new permission/endpoint/SDK/data. Capsule
geometry, Library/taskbar overlay window
z-order/animation, media-close routing are
on-device behaviour only. Privacy unchanged.
Direct-update gate: same package, versionCode
113 > v106 112, pinned keystore, cert identical
to v106 (verified before delivery).

## v108 (0.108.0, versionCode 114)
No new permission/endpoint/SDK/data. Capsule
filtering/selection, pancake gesture, taskbar
trigger touchability and Library retract are
on-device behaviour only. Privacy unchanged.
Direct-update gate: same package, versionCode
114 > v107 113, pinned keystore, cert identical
to v107 (verified before delivery).

- v109 (0.109.0/115): no new permission/endpoint/SDK/data; capsule alignment/pancake touch/player close only.

- v110 (0.110.0/116): no new permission/endpoint/SDK/data; capsule overlay window flag/geometry and Library exclusion only. Direct update over v109, cert identical (verified before delivery).

- v111 (0.111.0/117): no new permission/endpoint/SDK/data; capsule overlay geometry only. Direct update over v110, cert identical (verified before delivery).

- v112 (0.112.0/118): no new permission/endpoint/SDK/data; capsule/taskbar/Library overlay window ownership, self-calibration geometry and backdrop painting only. No new user-visible strings (changelog EN+HU only, Settings history). Direct update over v111, cert identical (verified before delivery).

- v113 (0.113.0/119): no new permission/endpoint/SDK/data; capsule calibration geometry and Library window sizing only. No new user-visible strings (changelog EN+HU only, Settings history). Direct update over v112, cert identical (verified before delivery).

- v114 (0.114.0/120): no new permission/endpoint/SDK/data; explicit full-display overlay/Library window sizing + local-only overlay diagnostics in Settings (window geometry, bounded, never leaves device). New strings translated (Overlay diagnostics, all 19; empty-state HU + English fallback). Direct update over v113, cert identical (verified before delivery).

- v115 (0.115.0/121): no new permission/endpoint/SDK/data; icon-shape clipping and widget frame border only. No new user-visible strings (changelog EN+HU only, Settings history). Direct update over v114, cert identical (verified before delivery).

- v116 (0.116.0/122): no new permission/endpoint/SDK/data; capsule/taskbar overlay window layer order only (fresh-view recreation above taskbar windows). No new user-visible strings (changelog EN+HU only, Settings history). Direct update over v115, cert identical (verified before delivery).

- v117 (0.117.0/123): no new permission/endpoint/SDK/data; widget placement/resize sizing, widget frame radius, taskbar handle gesture/trigger offset only. No new user-visible strings (changelog EN+HU only, Settings history). Direct update over v116, cert identical (verified before delivery).

- v118 (0.118.0/124): no new permission/endpoint/SDK/data; widget border/grid metrics, bottom taskbar handle tap+swipe summon only. Three new user-visible strings, translated in all 19 languages; changelog EN+HU, Settings history. Direct update over v117, cert identical (verified before delivery).

- v119 (0.119.0/125): no new permission/endpoint/SDK/data; widget resize/scale UI only. Play blockers unchanged (privacy URL, release signing/AAB, declarations, listing/rating, coffee merchant).

- v120 (0.120.0/126): no new permission/endpoint/SDK/data; activity orientation policy (slab/cover portrait, inner free), Library scroll reset, Dock settings deep link, taskbar/Library state lock, widget edit panel/handles, dock reset button. Two new user-visible strings ("All dock settings", "Reset position & height", translated x19; changelog EN+HU, Settings history). Direct update over v119, cert identical (verified before delivery). Play blockers unchanged (privacy URL, release signing/AAB, declarations, listing/rating, coffee merchant).

- v121 (0.121.0/127): no new permission/endpoint/SDK/data; dock-height drag gesture and taskbar trigger anchor geometry only. No new user-visible strings (changelog EN+HU, Settings history). Direct update over v120, cert identical (verified before delivery). Play blockers unchanged (privacy URL, release signing/AAB, declarations, listing/rating, coffee merchant).

- v122 (0.122.0/128): no new permission/endpoint/SDK/data; split-screen feature removed (trampoline activity deleted), pop-up window kept. One replacement user-visible string ("Pop-up window is not available right now", translated x19; changelog EN+HU, Settings history). Direct update over v121, cert identical (verified before delivery). Play blockers unchanged (privacy URL, release signing/AAB, declarations, listing/rating, coffee merchant).

- v123 (0.123.0/129): no new permission/endpoint/SDK/data. Accessibility service now records foreground package name from already-subscribed window-state events (no window content, canRetrieveWindowContent=false, no screenshot capability) solely to match trigger-handle lightness to the app underneath, resolved from that app's declared theme background; usage-stats fallback reuses existing grant. Package name stays on device, not logged (diagnostics log only light/dark verdict + trigger geometry). No new user-visible strings (changelog EN+HU, Settings history). Direct update over v122, cert identical (verified before delivery). Play blockers unchanged (privacy URL, release signing/AAB, declarations, listing/rating/data-safety, coffee merchant).

- v124 (0.124.0/130): no new permission/endpoint/SDK/data; performance/battery only. Now ships release build type (non-debuggable, R8 minify/optimise without obfuscation, resource shrink) signed with pinned key for direct update; Play release signing/AAB still a blocker. No new user-visible strings (changelog EN+HU, Settings history). Direct update over v123, cert identical (verified before delivery). Play blockers unchanged (privacy URL, release signing/AAB, declarations, listing/rating/data-safety, coffee merchant).

- v125 (0.125.0/131): capsule expand morph single clipped
  animation (ghosting fix); diagnostics removed entirely
  (Settings UI, log producers, persisted log purged);
  Play pack prepared (signed AAB bundleRelease pinned key,
  privacy policy complete + hosted-ready HTML, docs/play/
  declarations/data-safety/rating/app-access/listing EN+HU/
  release notes, icon/feature-graphic assets); in-app
  privacy summary expanded, no unverified external link;
  allowBackup=false. No new permission/endpoint/SDK/data.
  Direct update over v124, cert identical (verified before
  delivery). Remaining Play blockers are account-only:
  Console app + Play App Signing upload-key enrolment,
  GitHub Pages enable + contact email + Console URL paste,
  declaration/data-safety/rating submission, listing upload
  + device screenshots, coffee merchant/products, testing
  track. See docs/play/PLAY_RELEASE.md.

- v128 (0.128.0/134): revert to v125 code/visuals, then
  taskbar dock exact-size pin, capsule retract container
  hold, Library scroll-to-top on first composition.
  No new permission/endpoint/SDK/data/strings. Signed
  AAB + Play pack updated. Direct update over v127,
  cert identical (verified before delivery). Remaining
  Play blockers account-only (see docs/play/PLAY_RELEASE.md).

- v129 (0.129.0/135): taskbar shown/rail overlay
  windows gain the v114 full-display flag combo
  (LAYOUT_NO_LIMITS + cutout ALWAYS) so the rail
  background runs full display height/width beside
  the Library; Library grids/ribbons use
  non-saveable scroll state (no scroll position
  saved or restored). No new permission/endpoint/
  SDK/data/strings. Signed AAB + Play pack updated.
  Direct update over v128, cert identical (verified
  before delivery). Remaining Play blockers
  account-only (see docs/play/PLAY_RELEASE.md).

- v130 (0.130.0/136): export/import settings via
  Storage Access Framework document picker only
  (user-chosen Drive/OneDrive/local file). No new
  permission/endpoint/SDK/account; no OAuth, no
  cloud token. Export excludes PIN material,
  learned data, search history, device geometry
  and widget ids; import validates and drops
  excluded keys. Data-safety answers unchanged
  (user-initiated file the user controls). Signed
  AAB + Play pack updated. Direct update over v129,
  cert identical (verified before delivery).
  Remaining Play blockers account-only.

- v131 (0.131.0/137): signing-only release. Play
  rejected the debug-signed AAB, so a dedicated
  upload keystore (signing/upload.keystore, alias
  book-upload, RSA 4096/SHA256withRSA, valid
  21 Dec 2026 - 8 May 2054, cert SHA-256
  7e:04:7e:da:af:eb:32:10:6c:d3:b9:d3:eb:23:28:1a:b9:b0:97:ec:5d:f2:70:7c:1e:1c:71:e3:83:14:0b:46)
  signs the new playRelease build type
  (initWith release); bundlePlayRelease is the Play
  AAB. Password stored only in gitignored
  signing/release.properties (chmod 600), never
  committed or printed; keystore gitignored too.
  Sideload release APK still uses the pinned debug
  key and updates directly over v130. Play cert
  differs from sideload cert: Play-signed installs
  cannot update sideloaded installs (or vice versa)
  without uninstalling; export settings first.
  No new permission/endpoint/SDK/data; changelog
  EN+HU Settings-only. Remaining Play blockers
  account-only (upload this AAB, enrol Play App
  Signing with this upload key, closed test,
  coffee merchant/products).

## v132 Intent Engine

- No new permission, endpoint, account, telemetry, SDK or
  native library. Pure Kotlin deterministic core; Rust
  extraction documented in `docs/INTENT_ENGINE.md`, not
  shipped as native code in v132.
- Learned profile: bounded decayed aggregate weights only;
  no search/notification/calendar text or precise location.
  Excluded from backup/device transfer and settings
  export/import; crafted import keys dropped by denylist.
- Usage-stats scores for ranking require wizard consent +
  learnFromUsage toggle. Wizard, tutorial, Settings
  Privacy & learning > Intent Engine, privacy policy
  copies, data-safety/declarations/app-access/store
  listing/release notes updated in same build.
- Cross-device shared-brain sync does not exist in v132
  and must not be claimed. Adding it later requires new
  consent, privacy/data-safety/declaration review.
