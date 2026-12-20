# Boo(k) Launcher (v59)

Formerly Fold Duo / Foldio / Orbit. Package id stays
`com.walhsys.foldduo` so data, default-home role and the Good
Lock search binding survive every rename.

Android launcher for Galaxy Z Fold 8 (not Ultra) / One UI 9, inspired by the iPhone Duo
concept but styled to sit comfortably in One UI. Written fresh in Kotlin + Jetpack Compose.
Prior art exists (Folio, DuoLauncher) — no code was copied from them.

## v59 changes (from Barney's v58 feedback, 18 Dec 2026)
Direct update over v58 (same package, versionCode 65,
pinned signing key, cert identical to v58). Fixes:
automatic-dock mode cards with confirm + toast;
translation coverage completed for launcher chrome
(527 keys x 19 languages, localised clock/Discover
chrome); "Ask every time" lock wording; Library/settings
scroll-fade strength + bottom padding; scaled-widget
centre pivot; widget-drag remove pill/ghost offset;
Discover settings empty pages (nesting root cause);
capsule retract-once guard for live reposts; new
adaptive ghost+book launcher icon with monochrome
variant; page-edit frame dock gap consistent
inner/outer; icon shapes now visibly reshape icons
(artwork fills the mask, squircle unchanged).
APK: `out/book-launcher-v59.apk`, SHA256
`c3721de8f68a0b8ba3bda62bbfe3b48370481b9dbcbeae1fe39c537791e417a3`,
36,100,639 bytes. Verified: assembleDebug +
compileDebugUnitTestKotlin BUILD SUCCESSFUL, 48/48 unit
tests, aapt2 65/0.59.0 HOME/SEARCH/Settings/Safe,
permissions identical to v58, app dex max 230
registers. Device behaviour unproven until Barney tests.

## v10 changes (from Barnabas's v9 screenshots, 16 Dec 2026)
Library search-while-typing kept as-is (he liked it). Changes:
1. **Book-style App Library loads again.** Root cause: the book strip was
   a Row whose children total far more than the screen, and Compose
   measures later Row children against the REMAINING width — the
   full-width Library at the end (and any page past the first two halves)
   was measured 0dp wide, hence the blank wallpaper page. Pages are now
   absolutely positioned in a Box, each measured at true half/full width.
2. **Widget resize no longer triggers pull gestures.**
   InteractionGuard.widgetResizing is set for the whole resize mode; the
   home pull-gesture detector and book-strip drag check it on touch-down
   (parent detectors see Initial-pass touches before handles consume).
3. **Library search genuinely fused + overlaying (third iteration).** On
   the Library page only, there is no separate round button and no
   reserved cutout: the dock system-search pill itself (G + magnifier,
   same corner as other pages) morphs width/height/corner into the
   library search bar floating over the tiles, and back on Close. Search
   state is hoisted to HomeScreen; AppLibraryPage renders no button/bar
   and its content has no cutout band (tiles run under the bar; grid
   bottom content padding lets the last row scroll clear). While typing,
   bar floats above keyboard and results stay above the bar (v9 layout).
   Other pages keep the normal search dots.
4. **Settings/edit sheet on-theme + colour schemes.** Material colour
   scheme is now derived from the launcher scheme, so dialogs, buttons
   and switches match (no purple). Schemes (persisted, edit menu +
   settings): Duo Dark (current style, default), AMOLED Black,
   One UI Light, Duo Blue. Applied to sheets/dialogs, search overlay,
   settings, island, dock and search tints; wallpaper/home text unchanged.
5. **Inner portrait is not book style.** Book spreads only on the inner
   screen in landscape; inner portrait uses single pages + bottom dock.
   Cover unchanged.

APK: `out/fold-duo-launcher-v10.apk` (versionCode 10, 0.10.0), debug-signed,
installs over v9. SHA256
`fc8ef84a97341990095710e89683e69306da87345cdea0e2b805767abc755518`.
Verified: assembleDebug + compileDebugUnitTestKotlin BUILD SUCCESSFUL;
aapt2 versionCode 10/0.10.0, HOME/DEFAULT/LAUNCHER in merged manifest;
CategoryTest 2 tests pass via JUnit directly.

Still unproven without device: book Library full-screen load + strip feel
after the absolute-positioning change, fused pill morph position vs the
real dock corner on cover/inner (side and bottom dock), widget resize
with gestures suppressed, colour schemes (especially One UI Light over
his wallpaper), inner portrait/landscape rotation re-landing. Island
in-launcher only; no drag-reorder of pins/widgets yet.

## v9 changes (from Barnabas's v8 screenshots, 16 Dec 2026)
Widgets work (At a Glance placed). Changes:
1. **Widget resize by hand.** Long-press a widget for inline resize mode:
   border + right/bottom/corner drag handles, live snap-to-grid preview
   (size chip shows cols×rows), widget relayouts during the drag
   (updateAppWidgetOptions at preview size), commit on release, Remove/Done
   bar. Narrower/Wider button dialog gone.
2. **No edit sheet behind widget UI.** Resize is inline (no dialog), opening
   it closes the edit menu, and home long-press is now 620ms vs widget
   450ms so the edit sheet cannot win the race (that was the screenshot).
3. **Book-view Library scroll no longer triggers pull-up.** Home gestures
   now gate on the page actually touched (touched half's logical page),
   not "any user page visible". Library/Discover touches go entirely to
   their scrollable content.
4. **Book scroll continuous.** Book mode is one horizontal strip (custom
   drag + snap, rubber-band ends, fling projection), not a pager of
   spreads: during a transition the same page visibly slides from the
   right half to the left half. Vertical-dominant drags release untouched.
5. **Book halves exactly 50/50.** Divider at screen centre; dock rail
   overlays. The dock-side content inset travels with each page (full rail
   inset as right half, shrinking as it slides left).
6. **Home grid size option.** Edit menu + settings: Auto / 4×5 / 5×6 /
   6×7 / 4×6 (columns×rows, persisted). Columns drive pinned icon size;
   rows set pinned-row height; widgets snap to the same columns.
7. **Library search overlays.** Floating translucent bar morphs out of the
   round button over the tiles — no reserved cutout row. Edge-to-edge +
   adjustResize so IME insets are single-source: bar floats directly above
   the keyboard and the results area shrinks above it (list no longer
   pushed off the top).
8. **System search restyled to theme.** Translucent near-black card, white
   border, custom DuoChip pills (white selected) for tabs/categories/
   settings, themed text field — matches edit sheet/library, no more
   blue-grey Material. ChoiceRow chips themed everywhere too.
9. **Book final position = full-screen Library.** The Library is a
   full-width page at the end of the strip; the last snap pulls it up
   whole instead of last-page + Library half.

APK: `out/fold-duo-launcher-v9.apk` (versionCode 9, 0.9.0), debug-signed,
installs over v8. SHA256
`641aa502d2ee3547954e02c49146d7a2db25bbac83bbba0dd34d9e7ff39e229f`.
Verified: assembleDebug + compileDebugUnitTestKotlin BUILD SUCCESSFUL;
aapt2 versionCode 9/0.9.0, HOME/DEFAULT/LAUNCHER in merged manifest;
CategoryTest 2 tests pass via JUnit directly.

Still unproven without device: widget handle drag feel vs page scroll,
book strip drag/snap feel and all-pages-composed performance, library
search bar/results position with keyboard on One UI 9, grid presets on
cover vs inner, full-screen Library transition. Island in-launcher only;
no drag-reorder of pins/widgets yet (resize handles only).

## v8 changes (from Barnabas's v7 screenshots, 16 Dec 2026)
Wallpaper look kept. Fixes:
1. **Dock-search gap middle ground** (v6 too little, v7 too far):
   bottomReserve 128dp, dock bias -0.35.
2. **Island no longer overlaps dock.** Expanded island animates the dock
   down (+92dp) and shrinks it slightly (0.93x), returning on collapse —
   the method he liked. No overlap ever.
3. **Library search true morph + keyboard fix.** One container anchored
   bottom-end (dock search-dot corner, bounds captured) animates width/
   corner from the round 52dp button to the full bottom bar and back.
   IME inset applied to the bar only (v7 imePadding on the whole column
   shoved the bar to the top, cut off). Results show count, labels always,
   centred empty state; same searchApps() as overlay.
4. **Discover over wallpaper.** Native feed background transparent (was
   solid dark panel); wallpaper extends behind whole page, cards
   translucent dark over it.
5. **Book mode sliding-window spreads.** Discover+Page1, Page1+Page2,
   Page2+Page3, ... Library in final spread; each swipe advances one
   page, previous right page becomes left. Not Discover stuck left,
   not disjoint pairs.
6. **Widgets bind flow completed (root cause of the toast).** Screenshot:
   "Android refused to bind that widget (bind permission)". Full standard
   flow now: own widget picker (installedProviders, searchable, icons)
   so provider is known exactly -> allocateAppWidgetId ->
   bindAppWidgetIdIfAllowed(id, provider, OPTIONS) -> if not allowed,
   ACTION_APPWIDGET_BIND for result with EXTRA_APPWIDGET_ID + PROVIDER +
   PROVIDER_PROFILE + OPTIONS -> configure activity if present -> place.
   Pending id/page/provider persisted across recreation. System picker
   kept as fallback in the picker sheet, using the same bind step.

APK: `out/fold-duo-launcher-v8.apk` (versionCode 8, 0.8.0), debug-signed,
installs over v7. SHA256
`664a960441bfb28373a1a49f34b318de197e95a24065d253b830b00e857aa898`.
Verified: assembleDebug + compileDebugUnitTestKotlin BUILD SUCCESSFUL;
aapt2 versionCode 8/0.8.0, HOME/DEFAULT/LAUNCHER in merged manifest;
CategoryTest 2 tests pass via JUnit directly.

Still unproven without device: widget bind permission dialog acceptance
on One UI 9 (tap Allow/Create), island/dock animation feel, search morph
+ keyboard position, sliding-spread paging feel, Discover-over-wallpaper
readability. Island in-launcher only; no drag-reorder/resize handles.

## v7 changes (from Barnabas's v6 screenshots, 16 Dec 2026)
1. **Rail spacing rebalanced.** Dock biased up towards the island (smaller
   island→dock gap), larger reserve above the search pill (bigger
   dock→search gap). Rail reserve is now fixed — v6 changed layout when the
   island expanded, making the dock flicker/vanish briefly after swiping or
   going home; dock/rail also have explicit zIndex + stable keys.
2. **Book mode paging fixed.** Discover left half is fixed OUTSIDE the pager;
   only the right half (user pages + App Library) swipes. v6 put a copy of
   Discover inside every page, so paging scrolled it.
3. **Island tap fixed.** Samsung capture etc. often have a null/non-sendable
   contentIntent and no launch intent, so tap silently did nothing. Now:
   contentIntent → launch package → notification shade → visible toast.
   Never a silent no-op; card collapses after tap.
4. **Inner portrait:** Discover/content runs to the bottom edge, bottom dock
   overlays it translucently (page dots/search bar sit above the dock).
5. **Search pop-up style + unified search.** Overlay is now a floating
   rounded pop-up card inset from the edges (his screenshot style), scale/
   fade in. One `searchApps()` for Library + overlay (v6 filters differed;
   a stale category chip could silently empty overlay results — typing now
   searches all apps). In the Library, search visually extends/morphs from
   the round magnifier button at bottom-right into the full bottom bar.
6. **Widgets hardened.** Pending widget id/page persisted (Samsung picker/
   bind + fold changes can recreate the launcher, wiping v6's in-memory
   pending id); picker-returned id read back; provider-info lookup retried;
   explicit min/max widget options passed; every failure stage now toasts
   visibly + logs under tag `FoldDuo` instead of cancelling silently.
7. **Android wallpaper.** System wallpaper behind home (FLAG_SHOW_WALLPAPER
   + transparent window) with a readability scrim; toggle in edit menu +
   settings (off = dark gradient). On by default.
8. **Hint texts removed** from home/empty pages and search.
9. **Back/home blink fixed.** Back never finishes/recreates the launcher:
   closes app menu → search → edit menu → Library category/search →
   settings, otherwise swallowed on home. Home intent (onNewIntent) does
   nothing. App list/icons cached across recreation, invalidated only on
   package added/removed/replaced.
10. **Pin-to-page fixed + explicit choice.** Root cause of "only page 2":
    pinning silently targeted the last-visited user page (after Add page
    that's page 2; pinning from the Library kept that stale target) with no
    way to choose. Pin menu now offers Page 1/2/… (current marked), and
    Move offers every page.

APK: `out/fold-duo-launcher-v7.apk` (versionCode 7, 0.7.0), debug-signed,
installs over v6. SHA256
`758dbca8620f050f8d6060eef86ea2d4527c1c83e923335e86496d5c39acb3b0`.
Verified: assembleDebug + compileDebugUnitTestKotlin BUILD SUCCESSFUL;
aapt2 confirms versionCode 7/0.7.0 and HOME/DEFAULT/LAUNCHER; CategoryTest
2 tests pass run directly with JUnit.

Still unproven without the device: widget picker/bind on One UI 9 (now with
visible failure toasts to diagnose), island tap-through for Samsung capture,
wallpaper + scrim readability, book-mode right-half Library width, search
morph feel, dock stability, back-gesture behaviour.

## v6 changes (from Barnabas's v5 screenshots, 16 Dec 2026)
He likes the Google search overlay and the App Library now. Changes:
1. **Device search redone to Google-tab standard.** Icon grid instead of the
   long alphabetical list; empty query shows Suggested (recents + dock),
   category chips and settings shortcuts (Wi-Fi/Bluetooth/Display/Battery/
   Apps/Notifications/Wallpaper/Accessibility, deep-linked); typing filters
   with ranked results (starts-with first). Long-press pins to home.
2. **Island redesigned.** Minimised: compact horizontal capsule hugging the
   top-right corner, app icon + live dot only. Expanded: compact card
   anchored to the corner (icon, app name, title, text, chevron), sized to
   content — no giant black box — and the dock rail reserves extra top
   space while expanded so it never overlaps the dock. Tap still opens the
   triggering app/live activity; auto-collapse after 5s; long-press toggles.
3. **App Library search bar at the bottom** (above page dots, keyboard-aware).
   Tiles unchanged.
4. **Search buttons bigger:** 42dp (was 30dp), still integrated in the side bar.
5. **Pinnable apps.** Long-press any app (Library, search, dock, home) →
   Pin to home (current page) / Unpin / Move to previous/next page. Pinned
   apps persist per page; tap launches.
6. **Pages + widgets like One UI.** Multiple user home pages between
   Discover (left) and App Library (right), page dots throughout.
   Press-and-hold edit menu: Add widget (system widget picker → bind →
   configure flow via AppWidgetHost), Add page (max 8), Remove this page
   (empty pages only). Widgets persist (id + page + size); long-press a
   widget to resize (width in 1-4 columns, height in 1-4 rows, via menu
   buttons — no drag-resize handles yet) or remove. Book mode: left half
   Discover/categories, right half the current user page.
7. **Gemini swipe-up fix.** ACTION_ASSIST resolved to the Google app on his
   device, so Gemini is now launched directly (com.google.android.apps.bard
   launch intent, then package-targeted assist, then voice command /
   untargeted assist, web last).

APK: `out/fold-duo-launcher-v6.apk` (versionCode 6, 0.6.0), debug-signed,
installs over v5. SHA256
`30e36b8da469c608786f447fdb3719ad8a10ceba4a925a10dab746661902b2ba`.
Verified: assembleDebug + compileDebugUnitTestKotlin BUILD SUCCESSFUL;
aapt2 confirms versionCode 6/0.6.0 and HOME/DEFAULT/LAUNCHER in the merged
manifest; CategoryTest 2 tests pass run directly with JUnit.

Still unproven without the device: widget picker/bind/configure flow on
One UI 9 (Samsung's picker and bind permission behaviour), widget sizing
and long-press vs widget-internal taps, page/pin feel, island proportions
minimised/expanded on both screens, device-search grid feel, Gemini app
launch. Honest limits: no drag-to-reorder pins/widgets, no drag-resize
handles (menu buttons instead), widgets stack in placement order above
pinned apps rather than free grid placement, island still in-launcher only.

## v5 changes (from Barnabas's v4 screenshots, 16 Dec 2026)
Outer-screen App Library was "perfect" — cover layout unchanged. Fixes:
1. **Inner App Library tiles no longer oversized.** Columns now come from
   width / ~168dp target tile (the outer-screen tile size): cover stays 2,
   inner portrait ~4, inner landscape ~5-6, instead of 3 huge tiles.
2. **Discover de-messed.** The embedded Google News/homepage WebView scrolled
   sluggishly, so the default source is now a **native news feed**
   (`DiscoverFeed.kt`): Google News top stories (GB) via public RSS as
   native cards in a LazyColumn — smooth scroll, tap opens the story.
   Honest label in-app: "Top stories · not personalised Discover", because
   Google allows no third-party embedding of the real personalised feed.
   Settings source choice: Native news feed (default) / Google homepage /
   Google News web / Google app hand-off (real Discover). Web sources got a
   hardware layer + cache mode. Title-bar chrome removed: full-bleed feed,
   small floating refresh + "Google app" buttons top-left (clear of the
   island corner), feed inset by the rail width so dock/search dots never
   overlap it. RSS verified reachable from the build VM (16 Dec 2026).
3. **Dock: exactly up to 2 recents, bigger icons** (54dp, was 46dp with up
   to 4 recents). Favourites + divider + 2 recents.
4. **Island moved to the top-right corner** (iPhone Duo style), vertical
   capsule expanding leftwards/downwards, tap still opens the triggering
   app. The side rail reserves the island zone at the top and the search
   zone at the bottom; the dock centres between them, overlapping neither.
5. **Search is an overlay sheet**, not a page: dim scrim over home, One UI
   finder style, Device/Google tabs, autofocus, dismiss by tap outside,
   swipe down on the sheet, Close, or back. Google mode submits to Google
   search; device mode searches apps/categories/settings as before. Search
   dots and search gestures open the overlay.

APK: `out/fold-duo-launcher-v5.apk` (versionCode 5, 0.5.0), debug-signed,
installs over v4. SHA256
`b2029975d67d04cb17eac2ef36eaafb036c7bfec4df1e4d2fa7f37868e0bea71`.
Verified: assembleDebug BUILD SUCCESSFUL; aapt2 confirms versionCode 5/0.5.0
and HOME/DEFAULT/LAUNCHER in the merged manifest; CategoryTest 2 tests pass
(compiled via Gradle, run directly with JUnit); Google News RSS reachable.

Still unproven without the device: inner library tile size feel, native feed
scroll/image loading on One UI 9, island position vs status bar/dock on both
screens, overlay search keyboard/dismiss feel, dock fit with bigger icons in
inner landscape. Island still in-launcher only.

## v4 changes (from Barnabas's screenshots, 16 Dec 2026 — it IS default home now)
1. **Gestures fixed.** Pull-down was opening launcher settings: v3's fallback
   when the accessibility service was off was `onSettings()`. That fallback is
   gone — a swipe now shows a one-time in-launcher prompt with an
   "Enable in Accessibility" button, then a brief toast. A swipe never opens
   launcher settings. Also one unified gesture detector (Initial pass,
   direction lock: movement past touch slop cancels long-press, vertical-
   dominant drag past 72dp fires once and consumes, horizontal left to the
   pager) replacing the competing tap/drag detectors. Gestures act on the
   Home page only (Library/Discover scroll normally), never from the dock
   rail/bottom-dock strip, and not over Discover's half in book mode.
   Pull-down left 70% = notifications, right 30% = quick settings, via
   accessibility global actions as before. Edit menu now shows an
   enable-gestures button when the service is off.
2. **App Library proportions redone, iOS-style.** Square tiles, 2x2 LARGE
   icons filling the tile: top 3 launch directly, 4th cell is a mini cluster
   opening the category. Category name below the tile, no app counts, no
   giant empty cards. Columns adapt to width (2 cover / 3 inner portrait /
   4 inner landscape); expanded/search grids adapt too.
3. **Categorisation overhauled.** Explicit package/label rules now run before
   `ApplicationInfo.category` (Chrome/Edge declare CATEGORY_SOCIAL — they
   were in Social; half the store declares PRODUCTIVITY — 78 apps including
   Argos/Amex). Browsers -> Tools. New Shopping and Food & Drink categories,
   much wider brand/keyword lists for Finance/Travel/Health/Media/Tools.
4. **Discover 404 fixed.** `google.com/discover` is app-only and 404s on the
   web (verified by curl with mobile UA: /discover 404, google.com/ 200,
   news.google.com/foryou 200 via sign-in redirect). The page now embeds the
   mobile Google homepage (Discover cards when signed in) by default, with a
   settings choice: Google homepage feed / Google News For You / Google app
   hand-off. Footer clutter removed; subtle refresh + Google app buttons.
5. **Polish.** Search dots smaller (30dp) inside a translucent pill matching
   the dock. Dock icons compact (46dp) with capacity maths from screen
   height/width so favourites + at least 2 recents fit the short inner-
   landscape height instead of overflowing (recents were invisible).
   Island tap-through now records recents too.

APK: `out/fold-duo-launcher-v4.apk` (versionCode 4, 0.4.0), debug-signed,
installs over v3. Verified: assembleDebug BUILD SUCCESSFUL; aapt2 confirms
versionCode 4/0.4.0 and HOME/DEFAULT/LAUNCHER categories in the merged
manifest; CategoryTest 2 tests pass run directly with JUnit (incl. Chrome/
Edge -> Tools, Argos -> Shopping, Amex -> Finance, Uber Eats -> Food &
Drink). Discover URLs verified by curl (above).

Still unproven without the device: gesture feel/conflicts on real hardware
(pager, dock icons, WebView), whether the accessibility prompt flow reads
well, App Library tile proportions on cover vs inner, categorisation of his
full app list, Google homepage/News feed sign-in inside the WebView on
One UI 9, dock+recents fit in inner landscape. Island still in-launcher only.

## v3 changes (from Barnabas's device test, 16 Dec 2026)
1. **Default-home button fixed properly.** v2's `requestHomeRole()` added
   `FLAG_ACTIVITY_NEW_TASK` and used plain `startActivity` — Android silently
   cancels role requests launched that way, so the button did nothing. v3
   launches `RoleManager.createRequestRoleIntent(ROLE_HOME)` via
   `ActivityResultLauncher` from the Activity (no NEW_TASK), handles the
   result, re-checks `isRoleHeld` on resume, and shows the outcome in the
   edit menu/settings instead of failing silently. Settings also shows
   diagnostics (role available/held, current default-home package) and a
   "Home settings" button opening `ACTION_HOME_SETTINGS` directly.
   Manual route on One UI 9: Settings → Apps → Default apps → Home app →
   Fold Duo. If Fold Duo is missing there, check it isn't disabled under
   Settings → Apps, and note sideloaded apps sometimes need "Allow restricted
   settings" (app info ⋮ menu) before some permissions stick.
2. **Side dock centred vertically**, favourites separated by a divider from
   **recent apps** (up to 4 in the side rail, 3 in the bottom dock; at least
   2 shown whenever 2+ recents exist). Recents come from UsageStatsManager
   foreground events if the user grants Usage Access (settings section added),
   otherwise from apps launched within Fold Duo, tracked locally.
3. **Pull-down like One UI:** with swipe-down set to notifications, starting
   the pull on the left 70% opens notifications, right 30% opens quick
   settings (accessibility global actions, as before).
4. **Clean home screen by default:** clock only, no app grid. Apps live in
   the App Library page.
5. **App Library is the right-hand page** (swipe left from home), iOS-style,
   with page-indicator dots. The library button is gone. Swipe-up (drawer
   setting) also goes to the Library page. Book mode keeps its two-page
   spread inside the Home page, Library still the next page.
6. **Google Discover solved as far as Google allows:** Discover is the
   left-hand page (swipe right from home; in book mode it's the spread's left
   half). It embeds `google.com/discover` in a WebView with persistent
   cookies, so once signed in the personalised feed renders in-page; article
   links open in the browser/Google app, Discover/sign-in stay in-page, and
   there's a Refresh + "Google app ›" button. Honest limit: Google offers no
   public API to embed Discover in third-party launchers and sometimes
   blocks sign-in inside embedded WebViews ("browser or app may not be
   secure"). We use a Chrome mobile user-agent without the WebView marker,
   which usually avoids that block, but it is not guaranteed — if Google
   blocks sign-in on the device, "Google app ›" is the always-works route.
   Cookies from signing in via a Custom Tab/browser do not carry into the
   WebView, so sign-in has to happen in the page itself.

APK: `out/fold-duo-launcher-v3.apk` (versionCode 3, 0.3.0), debug-signed,
installs over v2. Merged manifest verified with aapt2 (HOME on MainActivity,
LAUNCHER on alias, INTERNET + PACKAGE_USAGE_STATS declared).

## v2 changes (from Barnabas's real-device test, 16 Dec 2026)
1. **Default-home recognition fixed.** MVP had no application icon and one activity
   combining HOME+LAUNCHER, which some OEM home pickers (incl. One UI) fail to list.
   v2 adds a proper adaptive icon, splits HOME (`.MainActivity`) from LAUNCHER
   (`.LauncherAlias` activity-alias), and the press-and-hold edit menu + settings show
   a "Set as default home app" button using RoleManager `ROLE_HOME` when not held.
   Manual route on One UI 9: Settings → Apps → Default apps → Home app → Fold Duo.
   Merged-manifest verified with aapt2: HOME category on MainActivity, LAUNCHER on
   the alias, application icon present.
2. **Side dock on the cover/outer screen too** (and inner landscape). Bottom dock
   only on inner-screen portrait. Left/right toggle still applies.
3. **Settings hidden in press-and-hold editing menu.** Long-press empty home area →
   edit menu with layout/dock/island/label toggles, set-default-home, and "All
   settings". No visible settings button on the home screen.
4. **Dynamic Island on the side**, Duo-style: vertical capsule hugging the dock-side
   edge, auto-expands briefly, long-press expands/collapses, **tap opens the app /
   live activity that posted it** (notification `contentIntent`, package-launch
   fallback). Ongoing media/call/navigation notifications included; group summaries
   and silent ongoing noise filtered. Still in-launcher only (no overlay yet).
5. **Search as dots in the side bar**: Google search (G dot) and device search
   (⌕ dot) sit in the bottom corner of the side rail, not bars; tap expands into
   search. In inner-portrait bottom-dock mode the dots sit beside the dock.
6. **App menu = App Library style**: search at top, large auto-categorised cluster
   tiles with 2×2 mini icons and counts, tap a tile to expand the category.

APK: `out/fold-duo-launcher-v2.apk` (versionCode 2, 0.2.0), debug-signed.
Install over the MVP (same signing key/package) or fresh; then set as default home
via the edit-menu button or Settings → Apps → Default apps → Home app.

## Features (MVP, still present)
- Real home launcher (HOME intent), app grid with icons/labels, tap to launch,
  long-press for app info / uninstall.
- Adaptive layouts:
  - Cover screen: single page + side dock (v2).
  - Inner portrait: full-screen grid + bottom dock.
  - Inner landscape: side dock (left/right toggle, default right).
  - Book mode (settings toggle): two-page spread — left page clock/categories
    (or Discover), right page apps — vs full-screen One UI-style grid.
- Dock: auto-detected favourites (phone, messages, browser, gallery, camera),
  translucent rounded One UI-style surface, squircle icon tiles.
- Auto-categorised app drawer (Social, Media, Games, Productivity, Finance, Travel,
  Health, Tools, System, Other) using ApplicationInfo.category + package heuristics,
  with category filter chips.
- Dynamic Island-style pop-ups: vertical side island (v2, see above). Toggleable.
  Shows inside the launcher; overlaying other apps is a roadmap step.
- Search dots (v2): **Google search** and **device search** as dots in the side-bar
  bottom corner (beside the dock in inner portrait).
- Gestures (settings):
  - Swipe down: notifications (default) / quick settings / device search.
  - Swipe up: app drawer (default) / Gemini / device search.
  - Double tap: lock device (default) / device search / notifications / nothing.
  - Shade/quick-settings expansion and double-tap lock use an AccessibilityService
    global actions (GLOBAL_ACTION_NOTIFICATIONS / QUICK_SETTINGS / LOCK_SCREEN).
    Android gives third-party launchers no other route. The service does not read
    screen content (canRetrieveWindowContent=false). Accessibility lock is used
    instead of device admin because device-admin locking often forces PIN entry on
    next unlock, while accessibility lock keeps fingerprint/face unlock working.
    If the service is not enabled, a swipe shows a one-time enable prompt (v4) — never launcher settings.
  - Gemini via ACTION_ASSIST / voice-command intent, falling back to the Gemini app/web.
- Settings: book/full layout, Discover left page, dock side, island on/off,
  icon labels, gesture actions, default-home and permission onboarding.

## Google Discover — honest limits
There is no public API for embedding the Google Discover feed inside a third-party
launcher (the minus-one screen integration is restricted to approved partners).
This MVP therefore does **not** fake a feed: the "Left page: Google Discover" option
shows a Discover page whose button opens the Google app's Discover feed via intent
(`https://www.google.com/discover` targeted at the Google app, with fallbacks).
In full-screen mode it appears as a Discover card above the grid.

## Install
1. Copy `out/fold-duo-launcher-v12.apk` to the phone and open it (allow install from
   that source when Android asks). This is a debug-signed APK for sideloading/testing.
2. Press Home and choose **Fold Duo**, or Settings → Apps → Default apps → Home app →
   Fold Duo, or press-and-hold the home screen → "Set as default home app" in the edit menu.
3. Optional: in Fold Duo settings, grant **notification access** for island pop-ups
   and enable the **Fold Duo gestures** accessibility service for swipe-down shade /
   double-tap lock. Both are explained in-app; nothing leaves the device.

## Known limitations
- Island has no media controls yet; the optional overlay over other apps
  (v12, default off) needs the display-over-apps permission and shows a
  quiet ongoing notification while on.
- Device search covers apps/categories/settings shortcuts only (no contacts/files yet).
- No icon packs or folders yet.
- Discover is a native news feed (Google News editions + publisher RSS),
  not Google's personalised Discover, which has no public API (see above).
- Built and unit-tested in a VM without a device/emulator: layout on real Fold
  hardware, gesture feel, and One UI 9 quirks are unproven until tested on the phone.

## Roadmap
Media sessions in the island; folders; contacts/files search with
permissions; icon shape/pack support; fold-posture awareness
(half-open); release signing + Play/internal track.

## Building
On a normal machine: `./gradlew :app:assembleDebug` (JDK 17, Android SDK 35).
In the build VM used for this MVP, Java network egress and localhost daemon sockets
were blocked by the proxy/sandbox, so the build used: in-process Gradle + Kotlin
(`org.gradle.daemon=false`, `kotlin.compiler.execution.strategy=in-process`),
dependencies pre-fetched into `toolchain/local-maven` by `toolchain/resolve_maven.py`,
and `./build.sh -I toolchain/local-repo.init.gradle.kts :app:assembleDebug`.
Unit test (`CategoryTest`) passes when run directly with JUnit; Gradle's test
executor could not start in that VM (socket restriction), not a test failure.

## v11 (16 Dec 2026) — out/fold-duo-launcher-v11.apk
versionCode 11 / 0.11.0, SHA256 b902bdf59b4994305c69c07b64937ba8922b69c2c42f82c64d18f0cb72cc8f94.
Install over v10 (same signing); settings/pins/widgets carry over.

- Library search keyboard: tiles shrink above the fused search bar +
  keyboard, side rail and bottom dock ride up clear of the keyboard.
- Widget-edit stuck-guard bug fixed (root cause: dispose read the new
  false value and never cleared the guard) + watchdog timeouts + reset
  on home intent/page change.
- Customisable dock: picker + long-press add/remove/reorder, max 5,
  fewer icons = bigger icons/smaller dock, 2 recents after divider.
- Dock side is a labelled Left/Right segmented choice.
- Colour scheme applies launcher-wide; Material You dynamic colour added.
- iOS-like page edit mode: jiggle, remove badges, drag reorder within a
  page and past the edge to the next/previous page, Settings/Add/Widget/
  Done toolbar, page add/remove. (Dragging straight from Library/search
  onto a page is NOT implemented — use Add or the app menu to pin.)
- Settings/edit sheets restyled as grouped cards.
- Island: tap/long-press rebuilt (explicit gesture detector, z-order,
  press feedback); silent/low-importance/group-summary notifications
  never show; dock-island spacing fine-tuned.
- Page indicator: low-profile pill, counts user pages only, hidden on
  Discover/Library.
- Left page mode: News feed / Widgets-only / Off.
- Discover: multi-select sources by category (Top/UK/World/Tech/Sport/
  Business) AND country (UK/US/Ireland/Hungary/Germany/France/
  International; default = device locale country). Google News country
  editions (hl/gl/ceid) are the backbone; native publisher RSS where
  published (BBC, Guardian, Sky, Independent, Telegraph, Channel 4,
  Al Jazeera, Euronews, France 24, TechCrunch, The Verge (Atom), Ars,
  BBC Sport, Sky Sports, FT, NPR, NYT, CNN, RTÉ, Telex, Index.hu,
  444.hu, Tagesschau, DW, Le Monde). Reuters/AP/ITV have no public RSS —
  via Google News search, labelled. Feed verification: Reuters/AP via
  Google verified live from the build VM 16 Dec 2026 (HTTP 200); most
  direct fetches are proxy-blocked from the VM, so on-device loading is
  the proof for each native feed. A dead source never blanks the feed.
- Personalisation, on-device only: learns from article taps + dwell
  (return after 10s–10min), source/topic affinity, explicit interests
  (add free-text, suggestions, pin/boost/block), hide source/topic from
  card long-press, "For you" ranking = affinity + recency. Settings →
  Discover interests lists auto-detected interests with strength bars,
  remove/block/boost, custom interests, hidden sources, reset. Nothing
  leaves the phone; no account, no tracking upload.
- AI assistant gesture: choose System default / Gemini / ChatGPT /
  Copilot / Perplexity / Bixby (installed ones detected). Overlay first
  where Android allows: only the system default assistant can reliably
  show its overlay (ACTION_ASSIST); a launcher cannot force another
  app's overlay, so non-default choices try targeted assist then open
  full-screen. Gesture renamed "AI assistant".
- Clock extras (toggles in settings → Layout): weather under the clock
  (Open-Meteo, no key, coarse location, tap opens weather app) and
  at-a-glance info (next calendar event via CalendarContract, battery,
  next alarm). Google At a Glance data itself is not a public API —
  this is the equivalent from public sources.
- Page-edit gesture setting: Long-press / Pinch / Both. Pinch-in is
  two-finger only and consumes only once clear, so paging is unaffected.
- Wallpaper chooser (settings → Appearance): system wallpaper picker,
  pick image from gallery (centre-cropped to screen aspect; keep the
  subject centred), 8 bundled gradients, apply Home only or Home+lock,
  existing system-wallpaper on/off toggle kept.

Unproven until on-device test: island tap/long-press feel, drag reorder
+ edge page move, keyboard/dock overlap on both screens, pinch edit,
weather/calendar permission flows, wallpaper apply, each native RSS
feed loading on the phone, AI overlay vs full-screen per assistant.


## v12 (16 Dec 2026) — out/fold-duo-launcher-v12.apk
versionCode 12 / 0.12.0, SHA256 2fc719ff023ad423496ad6328f746649743a8605b3c86cbb3cd6e4d801e2754f.
Install over v11 (same signing); settings/pins/widgets carry over.
From Barnabas's v11 screenshots and feedback:

1. Discover page has a news-settings button (gear, top row) opening
   Settings -> Discover & news (sources/countries/interests).
2. Dock smart fill (Settings -> Dock, on by default): with fewer than 5
   pinned, empty slots fill with most-used apps by habit — usage-stats
   foreground time + recency where granted, Fold Duo launch counts, and
   a same-time-of-day boost. On-device only. Off = smaller dock, bigger
   icons. Dragging a smart-filled icon pins the shown set in that order.
3. App Library search hides the dock entirely (side rail and bottom
   dock, both screens, all orientations) while search/keyboard is open;
   it returns on close. The fused search pill stays.
4. Island follows the dock side: dock left -> island top-left, dock
   right -> top-right (bottom dock keeps top-right). Gesture exclusion
   zone mirrors too.
5. Clock weather/battery/alarm/calendar icons are styled vector glyphs
   in the launcher design language (new Icons.kt DuoGlyph set, also used
   across settings/search/discover) — no emoji anywhere in the UI.
6. Book page indicator fixed: it now tracks the last user page in the
   spread (the page just turned to) instead of the first, which made
   Discover+Page1 and Page1+Page2 look identical. Still low-profile,
   user pages only, hidden on full Discover/Library.
7. Settings -> Dynamic Island -> "Send test notification" fires a sample
   island pop-up on the home screen; tap and long-press are testable.
8. Drag-and-drop fixed. Root cause: the icon's own long-press handler
   opened the popup menu on every long press, so dragging never started.
   Icons now own tap + drag-after-long-press: long-press and move drags
   (pinned reorder, drag past edge to next/previous page, dock reorder
   along the dock axis); release without moving opens the menu (or, if
   edit mode was just entered, stays in edit mode).
9. Settings opens straight to full screen (opaque, edge-to-edge); the
   page-edit Settings button goes there directly, no sheet/dialog first.
10. Google search tab styled like the Google search widget: white pill,
    multicolour G, microphone (voice search) and Lens buttons,
    suggestion row. Device search keeps the themed finder style.
11. Settings reorganised like One UI / Android Settings: searchable
    category list (Appearance, Layout & home screen, Dock, Gestures,
    Discover & news, Dynamic Island, Search, AI assistant, Wallpaper,
    About & access), each opening its own sub-page. Back goes
    sub-page -> categories -> home.
12. Fold Duo Search is system-wide: exported SearchActivity labelled
    "Fold Duo Search" (own app entry + icon), intent action
    com.walhsys.foldduo.action.SEARCH, static App Shortcut
    (res/xml/shortcuts.xml) and a dynamic shortcut. Good Lock setup:
    Good Lock -> One Hand Operation+ -> pick a side gesture -> Apps ->
    "Fold Duo Search". It is also on the Fold Duo icon long-press menu.
13. Pull-up AI overlay fixed: v11's plain ACTION_ASSIST landed in the
    Google app. v12 uses Activity.showAssist() to show the default
    assistant's session (Gemini overlay) when the chosen assistant is
    the system default (including Gemini-via-Google-app), then
    Gemini-specific fallbacks (Samsung AI-assist gateway, bard-targeted
    assist, Gemini app/web) — never the plain Google app.
14. Optional island overlay over other apps (Settings -> Dynamic
    Island -> "Show over other apps", default OFF): foreground service
    with a floating capsule in the dock-side top corner, expands on
    notification, auto-collapses after 5s (non-ongoing capsule fades
    after a further 15s), tap opens the app, long-press expands/
    collapses, silent notifications filtered as before, touches outside
    the capsule pass through. Hides while Fold Duo is foreground so the
    in-launcher island takes over. Needs display-over-apps permission
    (in-app flow + status) and shows a quiet ongoing notification.
15. Book centre divider is optional (Settings -> Layout, on by default)
    with styles: Soft spine fold (default), Hairline, Dotted, Accent,
    Thicker — with a live miniature-spread preview in settings.
16. Professional polish pass: one design-token/icon set, consistent
    radii/spacing/typography, 48dp touch targets, empty/loading states,
    truncation, animation timing, no alpha/debug/placeholder wording,
    unreachable edit sheet removed.

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD SUCCESSFUL;
aapt2 versionCode 12/0.12.0; merged manifest has HOME/LAUNCHER,
exported SearchActivity + com.walhsys.foldduo.action.SEARCH +
android.app.shortcuts meta-data, SYSTEM_ALERT_WINDOW and
IslandOverlayService; CategoryTest 2 tests pass via JUnit directly.

Unproven until on-device test: drag feel (pinned + dock), island side/
test/overlay over other apps + permission flow, dock hiding with the
keyboard on both screens, smart-fill quality, settings category
navigation/search, Google widget styling + mic/Lens, Good Lock picker
showing Fold Duo Search, Gemini overlay via showAssist on Barnabas's
One UI/Gemini version, book divider styles over his wallpaper.

## v13 (16 Dec 2026) — out/fold-duo-launcher-v13.apk

SHA256: c5287baf694e32cbcd266a63c4204092ffc47d50574670c51c7625d3cf98807d
(versionCode 13 / 0.13.0, debug-signed, installs over v12.)

From Barnabas's v12 screenshots + follow-ups. Gemini overlay confirmed
working in v12 and untouched.

1. Orientation/page: the logical page is persisted and restored across
   rotating/folding (book on/off re-lands on the same page, not page 1)
   and process restart. Cover screen is portrait-only; inner is free.
   Inner/cover detection now uses smallestScreenWidthDp.
2. Fold Duo Search (Good Lock/shortcut) is now a real overlay: a
   translucent SearchActivity in its own task draws the search sheet
   over the current app; dismissing returns to that app. It no longer
   just opens the launcher.
3. Google search matches his original widget: translucent dark pill,
   multicolour G, white mic/Lens (light scheme: white pill).
4. Clock alarm bug fixed: nextAlarmClock also fires for calendar/
   reminder "alarm clocks" (the phantom Mon 08:00). Only genuine clock
   apps (Samsung/Google/AOSP Clock etc.), future, within a week, are
   shown, labelled "Alarm …".
5. System search is a bottom-anchored sheet that grows out of the
   search pill (transform origin at the dock corner); results above,
   search field + mode chips at the bottom.
6. App Library category opens with tile press-scale + expanding
   scale/fade into the category grid; title crossfades.
7. Discover header is clean ("For you"); the on-device ranking
   explanation lives in Settings -> Discover & news / Interests.
8. Widget editing overhaul: smooth animated resize between snap
   points, accent handles, snap-grid preview, drag body to reorder,
   drag sideways to move page, drag up into a remove drop zone,
   placeholder outline while dragging.
9. Settings like Samsung system: two panes on the inner screen
   (categories left, detail right, selected highlighted), single pane
   on cover; coloured category icons, one grouped card with dividers,
   search pinned at the bottom of the category pane.
10. Dock drag ghost is drawn at root level and follows the finger
    everywhere (no more half-cut/disappearing icon); placeholder slot,
    accent dock outline as drop target, dropping well away cancels and
    restores.
11. Dock position Left / Right / Bottom (Settings -> Dock) on cover
    and inner landscape; inner portrait stays bottom. Island and
    search follow the dock.
12. Island model: up to 2 minimised capsules side by side; tap
    minimised extends that notification; tap extended opens the
    app/action; swipe sideways when extended pages between
    notifications with dot indicators; long-press extended collapses,
    long-press minimised dismisses (ongoing stays). Same in the
    overlay island. New notifications still pop extended ~5s.
13. Fade-out gradient masks at scroll edges (Library tiles/category/
    search results, Discover feed, search overlay list, settings
    panes) — no sharp-cut tiles above the search bar.
14. Back audit: Library/Discover back returns to the previous home
    page (animated); Library search/category close first; edit mode,
    widget resize, settings sub-pages and search overlay each handle
    back; predictive-back callback enabled in the manifest.
15. Design rule — search at the bottom everywhere: settings search,
    widget picker, app picker (dock/add-apps), interests add field,
    search overlay. Home/Library fused search unchanged.

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD SUCCESSFUL;
aapt2 versionCode 13/0.13.0, SearchActivity exported with own
taskAffinity; CategoryTest 2 tests pass via JUnit directly.

Honest limits / unproven until on-device: Good Lock overlay behaviour
over arbitrary apps, cover portrait lock across fold/unfold, page
restore feel in book mode, island paging/swipe vs tap conflicts,
widget drag thresholds, two-pane settings proportions, fade masks
over his wallpaper, back-handler priority on One UI gesture nav.
Predictive back is opted in but Compose BackHandler gives an animated
page turn rather than a true predictive preview.


## v14 (16 Dec 2026) — out/fold-duo-launcher-v14.apk

SHA256: 7da5d9b14f982eecdec8cb0fdd8a5a03ddb653e178673a0ad2f53d9573e79d05
(versionCode 14 / 0.14.0, 25.5 MB, debug-signed, installs over v13.
Duo Search from Good Lock and the Gemini overlay confirmed working in
v13 and kept.)

From Barnabas's v13 screenshots (8344..8366) + same-evening follow-ups:

1. **Dock size 1–5** (Settings -> Dock): the number is the TOTAL
   favourites shown including smart fill (e.g. 4 = 4 icons even with
   autofill). Dropping/pinning an app onto the dock auto-extends the
   size to fit it, max 5. Dragging an app off the dock (or Remove from
   dock in its menu) shrinks the size by one, min 1, so smart fill does
   not sneak a replacement in. Unpinning in the dock picker keeps the
   size, leaving the slot for smart fill.
2. **App Library**: no fade at the top any more (bottom fade kept).
   Cover screen tiles scaled down with more side padding; dock no
   longer overlays the search buttons there. **Suggested** smart
   folder is the first tile — same tile look with an accent ring and
   sparkle badge — habit-ranked (usage + launches + time of day),
   opens like a category.
3. **System search** now uses the same expanding fused-pill bar as App
   Library search: bottom-anchored, morphs from the search-button
   corner, content (suggested/categories/results) above it fading
   behind the bar. Suggested is one row by default with a chevron to
   expand the full grid (easy to revert). Keyboard bounds fixed: the
   sheet detects when adjustResize already shrank the window (the IME
   inset was being double-counted, pushing the top frame off-screen on
   the cover screen), hard-caps inside the screen including the status
   bar, and the content shrinks/scrolls. Google G is now the original
   Google app icon when present, corrected arcs only as fallback.
4. **Page edit frame**: the page shrinks into a rounded frame with the
   edit toolbars in the bands around it — the page itself is never
   overlaid. New **Auto arrange** button tidies icons/widgets into
   reading order (widgets first, sizes kept), filling gaps.
5. **Drag and drop everywhere, ghost never disappears**: root-level
   ghost persists across page transitions. Page<->page, page->dock,
   dock->page, App Library->page (drag to the left edge to turn to your
   page, drop on the grid) and App Library->dock (auto-extend, max 5).
   Dock recents can be dragged too; dropping one back on the dock pins
   it. No-move long-press still opens the app menu.
6. **Free grid placement**: icons sit in exact grid cells (persisted
   col/row), gaps allowed, no forced flow or subgrids. Widgets occupy
   cells; dropping on an occupied icon swaps, dropping on a widget
   lands in the nearest free cell. Edit mode shows cell guides.
7. **App menu restyled**: modern translucent card, app header with
   category/pinned status, real app shortcuts (when Fold Duo is the
   default launcher), grouped actions with glyph badges, pin/move page
   chips. Includes **Hide app**.
8. **Hidden apps**: long-press -> Hide app removes it from library,
   search, Suggested, dock (pinned/smart/recents), home pages and
   pickers — not an uninstall; pins are kept so unhiding restores it
   in place. Settings -> Hidden apps (optional button in the page
   editor, off by default). First open asks to protect the list: PIN
   (4–6 digits, stored only as a salted SHA-256 hash, 5 wrong tries =
   30s lockout) and/or fingerprint/face via the framework
   BiometricPrompt (device credential allowed), or explicitly no lock.
   Unlock lasts only while the screen is open; home gesture relocks.
9. **Bottom dock** matches the inner-screen layout Barnabas likes on
   both screens: dock centred, search pill on the side, icons scale
   to fit instead of stretching.
10. **Widget editing hard-gated**: pull/pinch/page gestures check the
    widget-editing and icon-dragging guards at touch-down AND
    mid-gesture (the touch that long-pressed the widget was already
    being tracked by the home detector — that was the bug). Pager
    scrolling also disabled while editing/dragging.
11. **Widget picker** categorised by app (expandable sections, search
    at the bottom) with real widget previews
    (loadPreviewImage/previewImage; providers that ship none fall back
    to their icon).
12. **Island tap fixed**: the extended island had two competing
    pointer detectors (tap + horizontal drag) swallowing taps — now
    one detector (tap minimised = extend, tap extended = open,
    swipe = page between, long-press = collapse/dismiss). Opens use
    plain PendingIntent.send() (the fill-in variant silently no-ops
    for some notifications), with launch-package/shade fallbacks. The
    test notification now opens Island settings when tapped, so a
    working tap is visible.
13. **App-open animations**: icon press squash + scale-up launch
    transition from the icon's exact window bounds
    (ActivityOptions.makeScaleUpAnimation + LauncherApps sourceBounds)
    on home pages, dock, library and search. Bounds captured during
    layout, so no tap-path cost.
14. **Home gesture** inside the launcher now closes settings,
    interests, hidden apps, search, app menu, dock picker, island,
    page edit, library search and widget picker, and returns to the
    main home page. (Search/share/island-settings intents still go
    where they should.)
15. **Duo Darker** colour scheme + **element darkness slider**
    (Appearance): subtly darkens dock, library tiles, search and
    island on top of any scheme, capped well short of AMOLED.
16. **Home clock toggle** (Layout, default on): off = clean first
    page, grid moves up. Weather and at-a-glance remain sub-toggles;
    nothing forced, Pixel-style.
17. **News interests from outside the launcher, privacy-first and
    opt-in (both off by default)**: Android's sandbox means Fold Duo
    cannot read searches/content inside other apps — stated plainly
    in the UI, and no accessibility screen-reading, ever. What is
    legitimately available: (a) usage-stats app affinity -> topics
    (heavy BBC Sport use -> Sport), (b) notification TITLES + app name
    from the island listener — message bodies never read, messaging/
    mail/social excluded, (c) share-to-"Teach Fold Duo an interest"
    from any app's share menu. Every learned interest shows its source
    in Discover interests and is removable/boostable; explicit
    added/blocked choices always win.
18. **Performance**: usage-stats queries (smart fill, dock recents)
    moved off the main thread (they ran synchronously in composition
    on every resume); icon jiggle animation only exists in edit mode
    (was dozens of infinite animations always running); clock ticks
    per minute, not per second; book strip only composes pages near
    the current offset (was every page + Discover + Library always);
    widget options no longer pushed on every recomposition; library
    grouping remembered; Discover images cached (24 MB LRU) and
    downsampled instead of re-downloaded full-size while scrolling.

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD SUCCESSFUL;
aapt2 versionCode 14 / 0.14.0, HOME + LAUNCHER categories present,
SearchActivity exported with the Good Lock SEARCH action, share
SEND intent present, USE_BIOMETRIC declared; CategoryTest 2 tests
pass via JUnit directly.

Honest limits / unproven until on-device:
- **Free-placement migration**: v13 pins/widgets have no coordinates;
  on first open each page migrates them to the first free cells in
  their old order (widgets first). That preserves order but may not
  exactly reproduce the v13 visual layout — Auto arrange or dragging
  fixes any oddities. One coordinate set is shared across cover/inner
  and grid presets (no separate layouts yet): shrinking columns clamps
  positions and items can visually overlap until moved/auto-arranged.
- Library drag-to-page turns the page when the ghost reaches the left
  22% of the screen; feel under the finger is unproven. Dragging from
  library search results clears the search so the keyboard does not
  block the drop.
- Island tap, biometric/PIN unlock, share-to-teach, notification-title
  learning, app-open transition (One UI may substitute its own; the
  return animation is the system's), search sheet bounds on the cover
  screen, and the performance changes (targeted at known hot spots,
  no on-device profiling/FPS claim) all need Barnabas's device test.
- Widget previews depend on provider support; app shortcuts need Fold
  Duo as default launcher. Suggested one-row search is a taste call,
  easy to revert.


## v15 (16–17 Dec 2026) — out/fold-duo-launcher-v15.apk

From Barnabas's v14 screenshots (8369–8381, 8385, 8387) plus follow-ups.
SHA256 `eebc14a2d5c455e4c6f8532869153115a86ae029365b33abd1c0e5d3f6ad3cf2`,
24,139,619 bytes, versionCode 15 / 0.15.0, debug-signed, installs over v14.

1. **Canonical page geometry** (grid tidiness + page consistency, all
   ratios): one logical page defined in cell-width units, fitted
   uniformly (single scale factor, centred) on every surface — cover,
   inner portrait/landscape, book and full-screen. Same header band on
   every user page (clock drawn on page 1 only), cell aspect 1.24
   everywhere, icon/label/clock/widget proportions all scale from the
   same metrics. "Auto" grid is now canonical 4x6 on every screen.
   Old placements are normalised (out-of-range/duplicate/under-widget
   pins re-homed to nearest free cells). Edit guides are drawn from the
   real cell geometry (alternating fills, accent borders, hover cell
   highlighted), the edit frame reserves the dock rail so grid/guides
   never sit under dock/search, and labels get scaled type with a
   reserved height + ellipsis (no chopped names).
2. **Folders on pages and dock**: drag an icon onto another icon (near
   its centre) to create/add/merge a folder; edge drops still swap.
   2x2 mini-icon tile, tap opens an App-Library-style expanding grid
   with rename field, remove badges (app returns to the current page),
   dissolve, and drag-out (removed from the folder only if the drop
   lands). A folder dissolving to one app becomes that app in the same
   slot. Persisted; folders appear in dock/Add-apps pickers; new/merged
   folders open straight away so they can be named.
3. **Root drag session** (Library drag fix): the ghost/tracker live at
   the root and consume the gesture once a drag starts, so turning
   from the App Library to the home page no longer cancels the icon's
   detector and makes it vanish. Dock highlights/scales while the
   ghost is over it; hover cell is highlighted on pages.
4. **Widget-edit hard gate, root-caused**: every WidgetView used to run
   `updateWidgetEditing(false)` on first composition, so another widget
   composing cleared the gate mid-edit. The guard is now owner-counted
   by widget id; resize body/handles consume touches in the Initial
   pass; home/pinch detectors re-check the gate at fire time and
   mid-gesture. (The accessibility service never detected home pull
   gestures — it only performs global actions.)
5. **Island touch, root-caused**: the 480ms long-press fired while the
   finger was still down and ate deliberate taps. Now 650ms long-press,
   tap on release, bigger minimised touch target, press feedback, and
   **swipe towards the screen edge minimises** (swipe away pages /
   expands). Overlay island consumes the whole gesture with the same
   model. Model otherwise unchanged (max 2 minimised, tap extends, tap
   extended opens, silent notifications filtered).
6. **Search/Library polish**: Suggested sparkle badge no longer clipped
   (top content padding); unnecessary bottom fades removed everywhere
   (also drops the offscreen mask layers); fused Library search bar
   bottom no longer chopped (64dp bar, IME not double-counted);
   search-pill position consistent between Library and home; Google /
   system search chips and buttons are solid/high-contrast instead of
   near-invisible translucent.
7. **Google voice search fixed**: v14 sent an invalid language model
   and a guessed action, both silently failing. Now in-app
   SpeechRecognizer (RECORD_AUDIO requested at mic tap, listening
   state, partial results fill the query, final result submits, error
   toasts), with a correct RecognizerIntent fallback. Lens unchanged.
8. **Hide-apps discoverability**: menu item "Hide app…" with an
   explanatory subtitle, "Hidden apps" always in the page-editor
   toolbar, settings hint, and a how-to tip card on the Hidden apps
   screen. PIN setup/unlock rides above the keyboard (imePadding +
   scrollable).
9. **Settings as its own activity/task**: `SettingsActivity`, own
   taskAffinity `com.walhsys.foldduo.settings`, `excludeFromRecents=
   false`, label/icon "Fold Duo Settings" (gear icon), singleTask.
   Root back moves the task to the back so it stays in Recents; Home
   gesture goes home with Settings a Recents card away; deep links
   (Discover, Island) land on the right section. All activities share
   one process-wide `PrefsStore`, so changes apply live to the
   launcher. Interests/Hidden/dock picker live inside the settings
   task; test-island brings home forward then fires; open-search is
   the overlay over settings. Two-pane settings now has ONE back
   button (category pane; detail pane title only) — screenshot 8385.
10. **Settings clarifications**: clock off animated-collapses the
    weather/at-a-glance toggles (stored values kept); wallpaper
    chooser defaults to Home screen only (existing stored choice
    unchanged); dock size sits under the smart-fill toggle labelled
    "Total icons incl. smart fill".
11. **Widget previews** (screenshot 8387): root causes were
    `loadPreviewImage` silently falling back to the app icon and
    previews being squashed square. Now: `previewLayout` (API 31+)
    inflated in the provider's package context and rendered at cell
    size; else the declared `previewImage` only (guarded, aspect
    preserved); else a generated fallback card — small icon + name +
    "cols×rows cells · min W×H dp" on a dotted cell grid. An icon is
    never giant or stretched.
12. **Performance pass**: exact-size icon decode (72dp target, 32MB
    LRU, parallel load, invalidated on package change), `@Stable`/
    `@Immutable` params, remembered theme/pages/pins, deferred
    shortcut/receiver/smart-fill/recents/Suggested work off the first
    frame, pager prefetch (`beyondViewportPageCount = 1`), feed images
    decoded at card-width buckets, jank animations removed (per-icon
    jiggle, dock/island content-size, library AnimatedContent,
    page-edit animated insets, widget animated size, all fading-edge
    masks), more opaque surfaces (less overdraw; no wallpaper blur
    layer exists — system wallpaper + one scrim), profileinstaller +
    hand-written baseline profile (baseline-profile-ish, not
    device-generated).

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD SUCCESSFUL;
aapt2 versionCode 15 / 0.15.0, HOME category on MainActivity,
SearchActivity + SEARCH action, SettingsActivity exported with
taskAffinity `com.walhsys.foldduo.settings`, excludeFromRecents=false,
label "Fold Duo Settings", RECORD_AUDIO declared; CategoryTest 2 tests
pass via JUnit directly.

Honest limits / unproven until on-device:
- Everything visual/touch: canonical ratios on cover/inner/book,
  grid-guide alignment, Suggested badge, search bar/pill positions,
  labels, dock hover feedback, folder create/rename/drag-out/merge/
  persistence, Library drag across the page turn, island tap/
  long-press/swipe-to-edge (test + real notifications, overlay too),
  Google voice permission/listening, chip contrast (surfaces are
  visibly more opaque now), PIN keyboard, widget-edit gating,
  performance feel. No on-device profiling/FPS claim.
- Settings task behaviour (Recents card, home<->settings switching,
  live-apply, deep links) and widget previewLayout rendering depend
  on One UI/provider behaviour and need the device test; some
  providers' preview layouts may fail to inflate and fall through to
  the generated card, by design.
- One coordinate set is still shared across surfaces/grid presets;
  shrinking columns can clamp/overlap until moved/auto-arranged.
  Wallpaper default change only affects installs without a stored
  target. Baseline profile is hand-written, not benchmark-verified.


## v15.1 (17 Dec 2026) — out/fold-duo-launcher-v15.1.apk — HOTFIX

Barney: v15 "opens, completely freezes, does not react to anything
whatsoever, but it loads the home screen visually."
SHA256 `19660f244fabb6e590534ba232bcd60db7a389806dd526571ce31672c35f3a2e`,
26,114,855 bytes (incremental-packaging alignment padding; contents
are v15-sized), versionCode 16 / 0.15.1, debug-signed, installs over v15.

1. **Freeze root cause**: v15's root drag tracker was a full-screen
   `Box` sibling with `zIndex(59f)` and a `pointerInput`. A Box with
   pointerInput is hit-testable, and topmost it won EVERY hit test —
   home rendered, but no touch ever reached anything underneath.
   Fix: the tracker is now `Modifier.dragTrackerInput()` on the root
   container (an ancestor of everything), observing in the Initial
   pass and consuming only while a drag session is active. Drag
   behaviour (ghost survives Library->home, release resolves drop)
   is unchanged. Watchdog: sessions older than 30s are dropped
   instead of eating input; home intent / onStart clear any session.
   Audited other full-screen overlays: folder/search/menu are
   intentional and only composed when open; the fused library search
   Box has no pointerInput/clickable of its own.
2. **Notification dots** (Settings -> Appearance, default **red
   dot**): Off / Red dot / Dot with number (count pill, 99+ cap) /
   App-icon colour (dominant saturated colour sampled from the icon,
   cached per package, red fallback). On dock, home-page, App
   Library, search and folder icons (folders show the members'
   total; colour style uses the busiest member's icon). Counts are
   maintained by the island notification listener from the active
   notification list (group summaries, ongoing and badge-opted-out
   channels excluded; a notification's own `number` counts), so
   dots need the same notification access as the island and update
   live on post/remove/ranking change.
3. Status-bar hiding was briefly added and then **removed at
   Barney's say-so** before shipping — no status-bar code in this
   build (grep-verified).

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 16 / 0.15.1, HOME category and
NotificationListenerService present; apksigner verify OK;
CategoryTest 2 tests pass via JUnit directly.

Honest limits: freeze fix is root-caused in code but unproven until
Barney installs it (first test: tap an icon, swipe pages, pull
down, long-press drag from Library). Dot counts depend on One UI
listener behaviour and each app's badge settings; dominant-colour
quality per icon is a device eyeball test.


## v16 (17 Dec 2026) — out/fold-duo-launcher-v16.apk

From Barney's v15.1 screenshots (8393–8410, last ones iPhone Duo
reference) + setup-wizard and haptics follow-ups.
SHA256 `aa60fd51a235268a26926d7676b2015e306086ae5a8ddf98c5c50a4e532d17ea`,
26,328,099 bytes, versionCode 17 / 0.16.0, debug-signed, installs
over v15.1.

1. **Chopped text fixed, root-caused**: icon labels put
   `.height(lineBox)` BEFORE `.padding(top=…)`, so the padding was
   carved out of the reserved line box and descenders were clipped
   (App Library + pages + folders). Padding first, taller line box
   now; category/search labels got explicit line heights too. The
   clock header band is sized to the lines actually shown
   (clock/weather/at-a-glance), so the battery line is no longer
   clipped by the grid; clock extras have explicit line heights
   and ellipsis.
2. **Rounded grid guides**: edit-mode cells are inset rounded
   rects echoing the icon squircle, hover cell highlighted.
3. **Translucent Duo Dark is the default again**: v15's more-opaque
   surfaces made the dock/Library look near-black without Barney
   choosing it. Duo Dark surfaces are translucent again (dock/tiles/
   icon wells/search/island), element darkness defaults to 0, and a
   one-time migration resets scheme+darkness to Duo Dark/0 unless
   an explicit choice is recorded (choosing a scheme or moving the
   slider records one from v16 on; a pre-v16 explicit Duo Darker
   choice would need re-selecting once, as no record existed).
4. **Duo proportions, bigger icons**: canonical page refitted to
   Barney's iPhone Duo reference — slimmer page padding, tighter
   cell aspect (1.18), icon fraction 0.72 → 0.82 of the cell, cell
   capped so inner portrait does not balloon. Same ratios on
   cover/inner/book/full; the page fills its viewport. Library grid
   icons 62dp, search icons 54dp, dock icons up a size.
5. **Icon menu on a longer press, while held**: pickup/drag starts
   at the normal long-press; holding still ~380ms longer opens the
   menu immediately (ghost cancelled, release suppressed so it
   cannot launch). Moving before that drags as before. Page, dock,
   Library grid, category tiles and folders.
6. **Add-apps stray line fixed**: the picker stacked subtitle +
   430dp list + search field past the dialog height and the search
   outline drew across the last row. Fixed-height column, list
   takes the slack.
7. **Split screen**: MainActivity/Settings are resizeableActivity,
   the cover portrait lock never fights multi-window, and in
   multi-window the WINDOW is the surface — single pages (no book
   spread), bottom dock in narrow windows, metrics fit the actual
   window. Settings two-pane only when the window is wide enough.
8. **Notification dots: shade + non-silent only**: counts come
   from active notifications (dismissed = gone, removed key
   excluded immediately) and silent notifications never badge —
   ranking/channel importance LOW/MIN/NONE, suspended, legacy
   priority LOW/MIN, group summaries, ongoing and badge-opted-out
   channels all excluded.
9. **First-start setup wizard** (`SetupWizard.kt`, 13 steps):
   welcome → set default home (RoleManager via the host activity)
   → each permission explained with Skip (notification access
   island/dots, accessibility gestures/lock, usage stats
   recents/smart fill, display over apps island optional, coarse
   location weather optional, calendar optional, microphone voice
   optional; statuses refresh on return, granting location/
   calendar turns the matching clock extra on) → main choices
   (dock side/size/smart fill, book/full, Discover on/off, clock +
   extras, colour scheme, notification dots, swipe search) →
   finish summary. Progress bar, Back/Skip/Continue. Fresh
   installs (no stored prefs) get it automatically; existing
   users are marked done and never forced — it is offered and
   re-runnable from Settings → About & access → Run setup wizard,
   showing current settings without resetting anything.
10. **Haptic feedback** (`Haptics.kt`): long-press pickup, drag
    hover cell/dock tick (throttled, on target change), drop
    success double-tap, page snap tick (throttled), edit-mode
    enter, toggle/chip, island expand, folder open, search open,
    error/blocked double buzz (rejected drop, dock full).
    Settings → Gestures: on/off + Light/Medium/Strong intensity
    (amplitude + duration scaled, amplitude control where the
    device supports it). Always respects Android's system
    touch-haptics setting. Normal VIBRATE permission added.

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 17/0.16.0, HOME category,
resizeableActivity=true on Main/Settings, VIBRATE declared;
apksigner verify OK; CategoryTest 2/2 pass via JUnit directly.

Honest limits / unproven until on-device: Duo icon size feel on
each surface, longer-press menu timing vs drag start, split-screen
behaviour on One UI (whether Samsung lets the home app sit in a
split pane, and half-window layout), wizard permission flows
(especially accessibility restricted-settings and RoleManager on
One UI), haptic strength/feel per pattern and intensity, dot
filtering against One UI's silent section, translucent dock
readability over Barney's wallpaper.


## v17 (17 Dec 2026) — out/foldio-launcher-v17.apk — REBRAND: Foldio Launcher

From Barney's v16 screenshots (8414–8422 + 8371 reference) and
follow-ups. SHA256
`0473477730e21052bc21658be28f4f7406f5aed9abab9d366590377a5ecfe13d`,
26,421,474 bytes, versionCode 18 / 0.17.0, debug-signed, installs
over v16 (package id `com.walhsys.foldduo` and SEARCH action kept,
so data, default-home role and Good Lock binding survive).

**Rebrand:** launcher is **Foldio Launcher**, system-wide search is
**Global Search** (app entry, static + dynamic shortcuts, settings,
wizard; Good Lock label updates, action unchanged). App Library and
Discover names stay. New adaptive icon: open foldable, two gradient
panels, bright crease, island pill, dock dots, indigo-teal
background. Settings/Island/gestures labels, colour-scheme names
(Foldio Dark/Darker/Blue), share target ("Teach Foldio an
interest") and About updated. Setup wizard refreshed to 14 steps:
Foldio welcome (+ split-screen note), dots explained in the
notification step, new "Global Search, folders & feel" step
(Good Lock setup, folders, long/longer-press, dots rule, haptics
toggle + intensity), summary rows for dots/haptics/Global Search.

1. **Search pill locked in place:** fixed 54×104 / 104×54 footprint
   and the same pale border on home and Library; bottom-dock pill
   bottom-aligned (it was centred against the taller dock, which
   shifted it vs the fused Library pill).
2. **Reference look restored:** default Foldio Dark dock/Library
   surfaces genuinely translucent again with pale borders
   (8371), category tiles always bordered.
3. **Folder view like a Library category:** translucent tile
   surface, plain title, name edit only on long-pressing the name,
   bigger icons, scale/fade open animation.
4. **Discover padding:** side inset scales with pane width
   (slight in book halves, proper margin full-screen).
5. **Widget edit bar in a screen-anchored bottom frame** (Popup),
   never clipped by widget/grid bounds; Done is the accent pill.
6. **Page edit:** slimmer frame bands = bigger preview; top bar
   + Apps / + Widget / Auto arrange / Done, bottom bar page
   management + Settings/Dock/Hidden (reachable); icons really
   jiggle (animated, edit mode only, phase-offset).
7. **Category/folder open animation** (scale + fade).
8. **Library scroll:** locked when every tile fits (bottom padding
   trimmed so it no longer manufactures scroll); top fade appears
   only once the top row has scrolled out of bounds.
9. **Tap outside the grid closes page editing** (ancestor observer,
   Initial pass, never consumes — cannot repeat the v15 freeze).
10. **Long-press clock → clock settings** (Layout section).
11. **Fluid layer transitions:** folder/category/search morphs,
    page-edit slide, Settings/Global Search activity fades.
12. **Long-press = move, longer press = menu** (unchanged timing,
    verified in code: pickup at long-press, menu after ~380ms more
    held still; wizard now teaches it).
13. **Consistency/reachability:** search bottom everywhere, pale
    borders on dock/search/tiles/folder, accent Done pills in both
    edit frames, Global Search naming throughout settings/gestures.
14. **Global Search suggestions** use the same habit ranking
    (smartDockFill: usage + launches + time of day) as smart dock
    fill and Library Suggested.
15. **Home icons a little bigger** within Duo proportions
    (0.82 → 0.88 cell widths, labels intact).

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 package/versionCode 18/0.17.0, HOME category,
labels Foldio Launcher / Global Search / Foldio Settings, SEARCH
action kept; apksigner verify OK; CategoryTest 2/2 via JUnit.

Honest limits / unproven until on-device: pill pixel-match on both
screens, translucent readability over Barney's wallpaper, folder
long-press-name discoverability, Discover padding feel in book vs
full, widget Popup bar position vs dock/search pill, tap-outside
vs toolbar/dock taps, jiggle cost in edit mode, icon size feel,
wizard new step, Good Lock relabelling of the existing gesture.


## v18 (17 Dec 2026) — out/foldio-launcher-v18.apk

SHA256: fc3db9dce7cba01af4000f3fad90512243a66ea849efce49d1ff8d2b893baa25
(24,322,178 bytes, versionCode 19 / 0.18.0, debug-signed, installs
over v17; package id and SEARCH action kept.)

From Barney's v17 screenshots (8425–8441):

1. **Icon names cut off again — fixed.** With 0.88-cell icons the
   icon + column padding + label exceeded the 1.18 cell height and
   the fixed label height clipped descenders. Column padding is
   horizontal-only now, label top padding trimmed, and labels have
   no fixed height (line-height only) in AppIcon, FolderIcon and
   category tiles — names render whole on every surface.
2. **Folder view like the Suggested category:** title above a
   compact translucent tile (max 460dp, columns = members up to 4),
   icons + labels inside, name edit still long-press only,
   dissolve/count below the tile. No wide banner.
3. **Page-edit buttons never overlap the preview and never
   scroll:** frame bands enlarged (top 84dp, bottom 132dp side-dock
   / 196dp bottom-dock) so both bars sit wholly in the bands;
   bottom bar is two compact rows (page/+Page/Remove, then
   Settings/Dock/Hidden apps) with search-pill space reserved on
   the dock side — Hidden apps no longer clips.
4. **App Library fades restored:** a real alpha fade mask
   (scrollEdgeFade, DstIn) on the tile grid and on category/search
   grids — top fade only once scrolled out of bounds, bottom fade
   only when tiles actually run into the search-bar zone / below
   the viewport, never when the last row fits with space to spare.
   No sharp cut-offs, no black gradient overlay.
5. **Discover outer screen:** less side padding there
   (6–12dp page inset + 8dp feed padding, was 16 + 14); inner/book
   padding unchanged.

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 19/0.18.0, label Foldio Launcher,
Global Search launchable, HOME category present; apksigner
verify OK; CategoryTest 2/2 via JUnit directly.

Honest limits / unproven until on-device: label fit at his font
scale on cover vs inner, folder tile width with 2 vs many apps,
edit-bar fit on cover portrait, fade-mask cost/look over his
wallpaper (offscreen layer per grid), Discover outer padding feel.


## v19 (17 Dec 2026) — out/foldio-launcher-v19.apk

SHA256: bf69243cbf38deabb3be8b06ba5390bb90badca1cd80d023b46e9831ac94fc47
(24,354,946 bytes, versionCode 20 / 0.19.0, debug-signed, installs
over v18; package id and SEARCH action kept.)

From Barney's v18 screenshots (8481–8485):

1. **Opened folder = no background, replaces the page.** No scrim,
   no card/tile: title, "‹ Back" and a plain icon grid over the
   wallpaper beside the dock, exactly mimicking an opened App
   Library category (same insets, columns, icon size, animation).
   HomeScreen hides the page underneath while a folder is open.
   Name edit still long-press only; drag-out and dissolve kept.
2. **Search Suggested random 2nd row fixed.** Root cause: column
   maths differed — Suggested took (width/82)=5 apps into a grid
   that fits (content/92)=4, wrapping 4+1. One shared column count
   now, passed into the grid; one row, chevron expands.
3. **Predictive search, all aspects.** App ranking: exact/prefix,
   word-prefix, multi-word, substring, initials ("fb"), category,
   package, typo-tolerant edit distance ("mesenger"), subsequence.
   Settings shortcuts and category chips fuzzy-match and appear as
   predictions while typing. Web predictions as you type (Google
   suggest endpoint, debounced, offline-safe) in Google mode and as
   chips in device mode. Recent searches (on-device, clearable)
   shown when empty and saved on submit/launch.
4. **Page-edit grid big again.** v18's fat frame bands (84+132dp)
   shrank it; slim edge bands now (58+86dp side-dock), so the grid
   is bigger than v17/v18 while buttons still never overlay it.
5. **Live dock insertion slot.** Dragging over the dock makes space
   at the exact landing position (animated accent slot + haptic on
   slot change); dropping inserts there (page/library/recents too,
   not just append). Slot hides over an icon centre, where the drop
   makes a folder instead.
6. **Island tap + vertical cards.** Minimised tap extends (detector
   now keyed on expanded/events — the stale closure ate taps);
   extended cards scroll UP/DOWN between notifications (up = next,
   down = previous, down on first minimises), sideways only towards
   the edge to minimise. Same in the overlay island. Bigger
   minimised tap target, ↕ indicator.
7. **Page-editor buttons at the edges.** Search pill hidden while
   editing and its space reused; top/bottom bars full-width at the
   screen edges, slim rows, Done pushed right. Grid not shrunk.
8. **Global Search + boring-parts colour refresh.** Default Foldio
   Dark accent is now indigo (#7C8CFF) with a teal secondary;
   search sheet has a gradient wash + gradient border, device
   search bar gradient border, chips everywhere carry tasteful
   per-label tints (categories, settings, recents, mode chips),
   device search dot is accent-coloured, edit bars gradient-tinted,
   dialogs/sheets deep indigo instead of flat grey. Dock/Library
   translucent reference look unchanged.

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 20/0.19.0, label Foldio Launcher,
Global Search launchable, HOME category present; apksigner verify
OK; CategoryTest 2/2 via JUnit directly.

Honest limits / unproven until on-device: folder-as-page in book
mode and bottom-dock insets, web suggestion endpoint reachability
on his network, predictive ranking feel, dock slot animation with
smart-fill/recents present, island tap/vertical swipe vs shade
gesture, edit-bar fit on cover, gradient/tint taste over his
wallpaper.


## v20 (17 Dec 2026) — out/foldio-launcher-v20.apk

SHA256: c8b2555b0e997279339d216337f57000033c6425c67627f7cfea08ea912bc544
(26,510,898 bytes, versionCode 21 / 0.20.0, debug-signed, installs
over v19; package id and SEARCH action kept.)

From Barney's v19 screenshots (8488, 8490):

1. **Hidden apps moved to the App Library** — "Hidden" pill (eye-off
   glyph) beside the App Library title; removed from the page editor.
   Page number removed from the edit bar. Text buttons replaced with
   small intuitive icon buttons (glyph in a circle + tiny label,
   content descriptions set): Apps / Widget / Arrange / Done on top,
   Add page / Remove / Settings / Dock in ONE bottom row. New glyphs
   in Icons.kt: apps, widget, arrange, pagePlus, pageMinus. Bottom
   edit band shrinks (86->76dp side dock, 176->162dp bottom dock).
   Settings -> Hidden apps hint updated to point at the Library.
2. **Folder no longer overlaps page-edit bars** — edit bars hide
   while a folder is open; closing the folder returns to editing.
3. **Dock icon backgrounds separated** — 6dp spaced arrangement in
   both orientations (they were fused into one slab); divider
   padding compensated.
4. **Multicoloured AI gradient, no purple** — aiGradient() cyan ->
   teal -> green -> amber -> coral on the selected "Search device"
   button, suggestion/recent/web chips, search sheet + device bar
   borders, Done button and the device-search dot. Purple removed
   from the chip tint palette and the gradient wash.
5. **Longer-press menu while held — root-caused and fixed.** The
   v16-v19 per-icon timer summed every move event's distance; a
   still finger emits dozens of 1-2px jitter events, blowing the
   28px cumulative budget inside the 380ms window, so the menu only
   appeared on release. The timer now lives centrally in
   IconDragGhost (main-looper, survives source unmounting on
   Library/folder surfaces) and measures NET displacement from
   pickup (<48px; jitter cancels). Page icons pass a distinct
   longer-press handler so the menu opens even when the pickup
   entered edit mode; release-no-move behaviour unchanged. Tap
   suppression after the menu reads IconDragGhost.menuFiredAt.

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 21/0.20.0, label Foldio Launcher,
Global Search launchable, HOME category + SEARCH action present;
apksigner verify OK; CategoryTest 2/2 via JUnit directly.

Honest limits / unproven until on-device: longer-press timing feel
(380ms after pickup) and net-displacement threshold with a real
finger, edit icon-button intuitiveness at cover width, dock height
with the new spacing at 5+2 icons, AI gradient taste, Hidden pill
discoverability in the Library.


## v21 (17 Dec 2026) — out/foldio-launcher-v21.apk

SHA256: e60ca8f52fae225e9f53614c1fe98ac4b815889ea95084bbbe656a76773b722f
(24,352,635 bytes, versionCode 22 / 0.21.0, debug-signed, installs
over v20; package id and SEARCH action kept.)

From Barney's v20 screenshot (8495) + follow-ups (8497):

1. **v20 multicolour reverted.** Global Search is back to the v19
   indigo -> teal scheme (sheet/bar borders, selected mode button,
   suggestion chips, Done button, chip tint palette, gradient wash).
   The device-search dot in the pill is plain dark grey again, as it
   was before the colour experiments.
2. **Edit bars no longer touch the grid.** The frame bands exactly
   matched the bar heights; there is now a real gap top (80dp),
   bottom (92dp side-dock / 178dp bottom-dock) and sides (14dp).
3. **Home icons bigger again**: icon 0.88 -> 0.94 cell widths
   (0.98 without labels), cell aspect 1.18 -> 1.26 and slimmer page
   padding so labels still fit; cell cap 94 -> 100dp.
4. **Folder drag-out-and-back fixed.** Dragging an app out of a
   folder and dropping it back onto that folder returned Placed,
   whose handler then removed it from the folder — the icon
   vanished. The drag session now carries its origin folder; a drop
   anywhere on that folder's cell (page or dock) returns
   KeptInFolder (stays a member, folder reopens), and a cancelled
   drop reopens the folder instead of leaving the app looking gone.
5. **Capsule tap fixed.** The detector was keyed on
   (expanded, event keys), so an auto-collapse or ranking update
   mid-press restarted it and ate the tap; it now runs once and
   reads live values via rememberUpdatedState. Tap tolerance
   widened from touchSlop*2 (~12dp, rejected normal finger drift)
   to 26dp.
6. **Renamed: Dynamic Island -> Live Capsule** everywhere
   user-visible (settings category/card, wizard, test
   notification, overlay notification/channel, service label,
   dots/haptics wording). Internal code/pref keys unchanged;
   settings search still matches "island".
7. **Minimalist launcher icon**: flat deep-navy background, two
   plain panels (white + teal) with a crease gap — no gradients,
   dots or pill.
8. **Wizard step persisted** in prefs: becoming the home app
   relaunches the launcher and used to refresh the wizard to
   step 1; it now resumes at the step he was on (reset on finish).
9. **First-run routing**: the package has two LAUNCHER entries
   (Foldio + Global Search), so the installer's Open could land in
   Global Search on a fresh install. SearchActivity now hands over
   to the launcher wizard until setup is done, and a pending search
   request never opens over the wizard.
10. **Capsule alignment** (8497): same distance from the screen
    edge as the search pill — 19dp with a side dock (92dp rail,
    54dp pill centred), 8dp with a bottom dock; overlay capsule
    offset matched (19dp). Capsule/dock/search share one column.
11. **Hidden apps button subtle**: the labelled pill is gone; just
    a small dim eye-off glyph (36dp touch target, content
    description kept) at the end of the App Library title row.
    Toast/settings hint wording updated to point at the eye icon.

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 22/0.21.0, labels Foldio Launcher /
Global Search / Foldio Settings / Foldio Live Capsule, HOME +
LAUNCHER + SEARCH action present; apksigner verify OK (v2);
CategoryTest 2/2 via JUnit directly.

Honest limits / unproven until on-device: capsule tap feel and
alignment on both screens, folder drag-back onto dock vs page,
bigger-icon label fit at his font scale, wizard resume across the
home-role relaunch, installer-Open routing on a truly fresh
install, minimalist icon taste, Hidden eye glyph discoverability.

## v22 (17 Dec 2026) — out/foldio-launcher-v22.apk

SHA256: 3488dffcdb42824e708dc11451d00de212086c516d1b061a22e8a56ce2126e30
(versionCode 23 / 0.22.0, 24,352,635 bytes, debug-signed, installs
over v21 — package id + SEARCH action kept, data/default-home/
Good Lock binding survive.)

From Barney's v21 screenshots (8500..8511):

1. **Hidden-apps eye glyph removed** — "ridiculous", over the line.
   No visible button at all now: long-press the App Library title
   opens Hidden apps (discoverable, nothing on show), plus
   Settings -> Hidden apps. Toast/settings wording updated.
2. **Live Capsule centre-aligned + press/dismiss fixed.** v21
   aligned the capsule's EDGE with the search pill's edge, but the
   capsule is wider than the pill, so its centre sat off the dock
   centre and looked wrong. It now lives in a rail-width box (92dp
   side dock; 120dp bottom dock = search pill + edge padding) and
   centres itself in it when minimised; expanded it anchors to the
   edge and grows inwards (unbounded measure, no squash). Overlay
   capsule offset matched (15dp). Press: the gesture detector now
   runs in the Initial pass and claims its touches before any
   home-screen detector. Dismiss: swipe a minimised capsule
   towards the edge dismisses it (before it just re-minimised an
   already-minimised capsule — undismissable), and long-press
   dismiss works for ongoing notifications too (the notification
   stays in the shade; the capsule goes away). Same in the
   overlay capsule. Tap minimised extends, tap extended opens,
   swipe up/down scrolls cards, swipe edge when expanded
   minimises — unchanged.
3. **Inner App Library fades behind the bottom dock.** The tile
   grid and category/search grids now force a deep (110dp) bottom
   alpha fade when the bottom dock overlays the library, instead
   of tiles being sharp-cut behind the dock.
4. **Folder icon square again.** With only 2 members the single
   row of mini cells stretched to the full tile height (tall
   elongated cells). The folder tile is now always a 2x2 grid of
   square cells; empty slots stay empty.
5. **Page-editor Settings button pushed to the dock side** of the
   bottom bar, like Done on the top bar (mirrors for a left dock).
6. **Capsule no longer covers Done**: page-edit state is reported
   up to the root and the capsule hides while editing.
7. **Add page jumps to the new page; editor scrolls.** Root cause
   of the jump failing: goToUserPage read the composed
   logicalPages list, which right after Add page is still the OLD
   list — indexOf(newPage) was -1 and it jumped to page 1. Index
   is now computed from first principles (page + Discover offset),
   with a one-frame delay so book-strip snap maths sees the new
   page. The pager and book strip now scroll between pages while
   editing, just like the pages themselves (still gated while
   dragging an icon / editing a widget).
8. **Pin menu "(current)" removed.** Edge wasn't pinned yet the
   chip said "Page 1 (current)" and showed selected — "current"
   only meant the page being viewed. Pin chips now show no
   selected/current state for an unpinned app; a pinned app's
   header still states its page accurately.

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 23/0.22.0, labels Foldio Launcher /
Global Search, HOME + SEARCH action present; apksigner verify
OK; CategoryTest 2/2 via JUnit directly.

Honest limits / unproven until on-device: capsule centre
alignment and tap/dismiss feel on both screens (expanded card
unbounded-measure anchoring especially), long-press-title
discoverability for Hidden apps, library fade depth behind the
bottom dock, editor scrolling vs icon-drag thresholds, add-page
jump in book mode.

## v23 (17 Dec 2026) — out/foldio-launcher-v23.apk
Barney screenshots 8507..8528 + follow-ups. versionCode 24 / 0.23.0,
26,728,439 bytes, SHA256
`beabd19f3694b7bfca564abba82ad21f8179e44241ad0c0704c47fea1f130b62`.
Installs over v22 keeping data/default-home/Good Lock binding.
1. Bottom dock no longer overlaps App Library: tile/category/search
   grids reserve the full bottom inset (last row scrolls clear),
   fade behind dock kept.
2. Folder tile square: 1-2 members = one centred row of square
   cells (was 2x2 with empty bottom half = elongated look). Extra
   page top/bottom padding (0.08/0.06 -> 0.22 cells) per Barney's
   suggestion — tile was already square; padding gives air and
   slightly smaller icons on height-fit surfaces.
3. No clock on a page = no header gap held; grid reclaims it.
4. Default grid 4x5 (Auto). Existing Auto users move to 4x5;
   row-6 pins re-home via ensurePlaced.
5. Dock removal no longer shrinks dockSize — smart fill tops back
   up to chosen size (default 5); manual reduce in Settings;
   drag-drop add unchanged.
6. Suggested (smart-fill) dock apps carry a small accent sparkle
   marker (Pixel-style). Suggestions recalculate on every launcher
   trigger (resume/unlock + HOME) in dock, Library Suggested and
   Global Search via SuggestionRefresh tick.
7. Page-edit Settings button is now a gradient pill like Done.
8. Book centre divider OFF by default (one-time migration turns it
   off for existing installs; toggling afterwards sticks). Setup
   wizard prompts for it only when book style is on.
9. Live Capsule tap-to-open ROOT CAUSE: notification contentIntent
   is another app's PendingIntent; Android 14/15 BAL restrictions
   silently block plain send() from a third party (no exception),
   and the capsule dismissed itself as if it worked. Now sent with
   ActivityOptions MODE_BACKGROUND_ACTIVITY_START_ALLOWED opt-in
   (API 34+), package-launch fallback on failure. Same fix in the
   overlay capsule. NEEDS on-device confirmation.
10. Page-edit scrolling ignores Discover/Library (pager bounces
    back; book strip clamped to user-page spreads).
11. Drag icon to very screen edge + 500ms dwell = page auto-turns
    under ghost, repeats while held. Dock-source drags and centre
    inside dock rect excluded, so dock aiming is unaffected.
12. Social Discovery left page: News / Social / News+Social /
    Widgets / Off (Settings + wizard). Reddit subreddits + YouTube
    channels via public RSS/Atom (user-entered in Settings;
    YouTube needs UC channel ID/feed URL, @handles ignored).
    Meta (FB/IG/Threads), X, TikTok: honest in-app note — no API
    allows personal-feed fetching into a launcher — plus open-app
    cards. No credential collection, no fake login.
Plus follow-ups: category grid row spacing 20dp; book-scroll perf
(graphicsLayer translation + derivedState visibility/quantised rail
inset — strip no longer recomposes every frame); clock battery
only <=20% or 100%; calendar line tap opens calendar app; clock
styles (Classic thin/Bold/Rounded/Mono/Analogue mini/Minimal)
with live preview in Settings + wizard; Hidden apps category at
very end of App Library (blank placeholder icons, tap = PIN/
biometric vault; toggle in Settings -> Hidden apps); swipe-down
options One UI split 70/30, Split 50/50, Notifications only,
Quick settings only, Global Search (Settings + wizard); weather
tap deep-links BBC Weather to known lat/lon (app, then search URL,
then generic weather intent with coords); Discover refresh icon
is now a centred vector glyph (was off-centre text glyph), header
glyphs audited; search button subtle indigo/teal tint #2A4258.
Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 24/0.23.0, HOME + Global Search
SEARCH action in merged manifest; apksigner verify OK;
CategoryTest 2/2 via JUnit directly. NOT proven on-device:
capsule tap opening apps, edge auto-turn feel, book smoothness,
Social feed fetching, BBC deep link, all visual items.

## v24 (17 Dec 2026) — out/foldio-launcher-v24.apk
Barney screenshots 8531..8545. versionCode 25 / 0.24.0,
24,516,475 bytes, SHA256
`e5ee587fc2c95e21ded84f69dff1101c4c27f2d9e2b7c575182d17e3dda037f2`.
Installs over v23 keeping data/default-home/Good Lock binding.
1. Dock-size numbers in equal round frames (48dp circles,
   selected filled) in wizard + Settings -> Dock.
2. Expanded Live Capsule stops before the dock rail (100dp
   reserve, width capped to screen minus rail); dock no longer
   shifts/shrinks for it. Minimised stays centred on the
   dock/search column.
3. Expanded capsule tap ROOT CAUSES (two): (a) the capsule lived
   in a 92dp rail-width box and the expanded card overflowed
   it — most of the card was outside the hit-test bounds, so
   taps never reached the detector; container is now full-width
   and the card positions itself inside it. (b) BAL can still
   silently swallow the contentIntent send; openIslandEvent now
   verifies by outcome — if Foldio is still foreground 1.2s
   after sending, it launches the package directly (toast if
   that fails). Overlay capsule shares the package fallback on
   send failure. NEEDS on-device confirmation.
4. Global/Google search bars morph from the search pill like
   Library search: start at pill footprint (54x104 side /
   104x54 bottom) with the originating dot inside, grow to the
   full bar; the pill is hidden while search is open
   (searchOverlayOpen) so no buttons sit in the background.
5. Dock notification dot no longer cut by the dock frame:
   dock internal padding 6 -> 10dp (Surface clips to shape),
   so dot/sparkle overhang stays inside the frame.
6. Suggested dock icon: purple AI sparkle + slight purple
   frame (FoldioAiPurple #7C5CFF) like the Suggested category
   ring. Purple back ONLY on the Global Search button (and
   its morph/search glyph); Library search keeps indigo/teal.
7. Folder tile matched to normal icons: 0.94x square tile,
   same column padding as AppIcon (was full-size bordered
   tile + wider padding, read as taller).
8. Clock side padding matches icon grid inset. Home/added
   page bottom padding identical now the clock is in-grid.
9. Clock occupies grid space: whole top rows on page 1
   (1 row, or 2 with weather/glance), reserved in all
   placement paths (drop/ensurePlaced/auto-arrange/widget
   move) — icons under it from the old layout re-home below.
   Page edit draws + labels the footprint ("Clock · 4x2").
   NOTE: page 1 now has 3-4 usable icon rows of 5; pins that
   were in the top rows move down on first launch.
Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 25/0.24.0, HOME + Global Search
SEARCH action, Foldio labels; apksigner verify OK;
CategoryTest 2/2 via JUnit directly. NOT proven on-device:
capsule expanded tap opening apps, morph feel, clock-in-grid
layout/re-homing, all visual items.

## v25 (17 Dec 2026) — out/foldio-launcher-v25.apk
Barney: remove Social Discovery. versionCode 26 / 0.25.0,
24,532,859 bytes, SHA256
`ec663da6e01874514e970b6b04ce740e2ac79f466dde273bb0f168cb47f2a592`.
Installs over v24 keeping data/default-home/Good Lock binding.
1. Social Discovery gone entirely: no Meta (Facebook/Instagram/
   Threads), X or TikTok open-app cards, no fake login. Left page
   is now News / Entertainment / News + Entertainment (Combined) /
   Widgets / Off. Stored v23/v24 "social" mode migrates to
   "entertainment"; saved subreddits/channels survive (storage
   keys unchanged).
2. Entertainment = Reddit + YouTube only, matched to the SAME
   interests as the news feed so it is never blank: explicit
   interests -> outside-launcher interests -> learned topic
   affinity -> defaults. Subreddits per interest topic (capped 8
   interest feeds), Reddit search feeds for custom free-text
   interests (e.g. a place or club), starter YouTube channels per
   topic (capped 6; MKBHD/TED/Veritasium/Kurzgesagt/3Blue1Brown/
   FORMULA 1 IDs verified via web search 17 Dec 2026, BBC News/
   Sky News/The Verge/Netflix from widely cited IDs — card always
   shows the channel name parsed from the feed itself, so a stale
   ID cannot mislabel). User-added subreddits/channels come first
   and rank +8. Cards labelled Reddit · r/sub / YouTube · channel;
   long-press hide/more/less-topic menu shared with News.
3. Wizard prompts Reddit and/or YouTube toggles (both on by
   default) when Entertainment or Combined is chosen; same
   toggles + optional own subreddits/channels in Settings ->
   Discover & news. Both off = explicit empty-state message.
4. Combined mix: randomised positions, news first (first card
   always news), starts news-heavy at ~35% Entertainment (prior
   13:7). Habit learning per card type: open = +1, dwell
   10s-10min = +1 more; share clamped 15-75%, quantised to 5%
   steps so it does not reshuffle under the finger; refresh
   re-randomises (seed = refresh + day). Header shows current
   mix %; Settings shows it too with a Reset-the-mix button;
   resetting personalisation also resets the mix.
Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 26/0.25.0, HOME + Global Search
SEARCH action, Foldio labels; apksigner verify OK; CategoryTest
2/2 via JUnit directly. NOT proven on-device: Reddit/YouTube
interest feeds actually returning (Reddit RSS can rate-limit;
build VM egress proxy-blocked), starter channel ID correctness
beyond the verified six, combined mix feel/learning rate.

## v26 (17 Dec 2026) — out/foldio-launcher-v26.apk
Barney screenshots 8552..8565 + follow-ups. versionCode 27 / 0.26.0,
27,007,807 bytes, SHA256
`8cabf2135264d1f72f2e5cfcd019bd30696fa753649d9ba528cff552109c386d`.
Installs over v25 keeping data/default-home/Good Lock binding
(package id + SEARCH action unchanged).
**NAME CHOICE FOR BARNEY'S APPROVAL: Orbit Launcher** (universal,
not foldable-only; "Duo Launcher" taken-ish). App/settings/search
labels renamed Orbit Launcher / Orbit Settings / Orbit Search,
Live Capsule kept; new minimalist universal icon (orbit ring +
satellite). Internal keys/package unchanged so nothing resets.
1. Suggested purple: dock suggested frame/sparkle + search button
   now use theme accent (#7C8CFF in Orbit Dark), literally the App
   Library Suggested ring colour in every scheme.
2. Weather BBC 404 fixed: BBC Weather URLs take a numeric location
   ID, not coordinates (old lat,lon URL 404'd). Position is
   reverse-geocoded and resolved via BBC's locator service, ID
   cached; tap opens bbc.co.uk/weather/<id> (BBC app first, then
   browser, then weather app, then BBC Weather home). Never a
   coordinate URL again. Locator endpoint/key unproven on-device.
3. Canonical page size: user pages always reserve the dock rail on
   the dock side whichever book half they are on (was travelling
   with the page, so size changed paired with Discover vs Page 2);
   pages bottom-anchored so bottom padding is consistent.
4. Icons smaller: cell cap 100dp -> 82dp, icon fraction 0.94 ->
   0.78 with labels (0.82 without), label size up slightly.
5. Capsule: expanded edge aligns with the search-pill edge in the
   dock column and grows inward (was floating 100dp short of the
   rail). Tap path made identical to the working overlay (Main
   pass, consume whole gesture, tap on up, event read fresh);
   open launches the package directly first, notification
   contentIntent (BAL opt-in) only as fallback — opens the app,
   not the deep link. Diagnostic toast on every tap naming the
   path ("Capsule: opening X (direct)"); no toast = tap never fired.
6. Overlay capsule is now the identical SideIsland composable
   hosted in a ComposeView overlay window (old hand-rolled View
   clone deleted): same look/behaviour, stays minimised until
   dismissed (no 15s fade). Extend/minimise animated (corner
   50<->24dp + size, 280ms). Multiple notifications: VERTICAL
   indicator dots with chevrons matching up/down card scroll.
7. Pull-to-refresh at the top of Discover/Entertainment/Combined
   (Material3 PullToRefreshBox; home pull-down already excludes
   Discover/Library touches, so it refreshes, not the shade).
   Refresh button fixed for Entertainment/Combined too.
8. Universal polish: slab (non-foldable) detection (hinge sensor /
   smallest width >=600dp / model hints); book mode, divider and
   inner/outer settings + wizard steps hidden on slabs. Layouts
   stay relative across ratios (Pixel Fold, Fold Ultra etc.).
9. Media live activities take precedence: TRANSPORT/MediaStyle/
   media-session notifications sort first in the capsule; expanded
   shows title/artist, live progress bar + times and prev/play-
   pause/next (MediaSession controller, notification actions as
   fallback), minimised shows play/pause state. YouTube playing =
   media controls, not a notification card. Control taps are
   guarded so they do not also open the app.
10. Orbit Search searches everywhere, predictively: apps,
    categories, settings, contacts (READ_CONTACTS) and files
    (MediaStore documents/images/video/audio; READ_MEDIA_* on
    Android 13+, no broad storage access). Permission prompts in
    wizard (new step), Settings -> Search, and inline in results.
    On-device only. Files scope = whatever MediaStore indexes.
11. Customise dock window includes the icon-count option (round
    frames 1-5, same picker as Settings/wizard).
12. App Library sorts: apps inside categories A-Z / Recent /
    Most used; categories themselves Manual (drag-drop reorder
    via Reorder mode, live swap) / A-Z / Recent (newest app in
    category) / Most used (total launches). Suggested pinned
    first, Hidden pinned last, neither draggable. Recent uses
    usage-stats foreground order + Orbit launches; most used uses
    Orbit launch counts; unknowns fall back to A-Z.
Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 27/0.26.0, label Orbit Launcher,
launchable Orbit Search, HOME/DEFAULT + SEARCH action in merged
manifest, contacts/media permissions present; apksigner verify
OK (debug cert); CategoryTest 2/2 via JUnit directly.
NOT proven on-device (all visual/touch): capsule tap toast/path,
overlay Compose hosting, BBC locator resolution, icon size/page
consistency, pull-to-refresh feel, media controls/progress with
YouTube, contacts/files search results + permission flow, slab
detection, category drag reorder + sorts.

## v27 (17 Dec 2026) — out/orbit-launcher-v27.apk
Barney screenshots 8572..8580 + follow-ups. versionCode 28 / 0.27.0,
27,165,179 bytes, SHA256
`4c72f1d8b27c2a119888deb964712b63af75240dd12cefb438ea26ca503c3ca9`.
Installs over v26 keeping data/default-home/Good Lock binding.
1. Explanatory comments removed everywhere except Settings:
   Discover/Entertainment subtitle (incl. the Combined mix line),
   folder hint, reorder hint, widgets-page comment, Discover-app
   comment, Customise-dock/Add-apps picker subtitles and the
   dock-icons explanation. Titles, labels, empty/error states stay.
2. Top padding: page top pad 0.22 -> 0.06 cells and the page is
   top-anchored (6dp) instead of bottom-anchored, elevating the
   clock/page to dock level. Follow-up: bottom pad 0.22 -> 0.38
   cells, balanced against the reduced top.
3. Sorting behind a Sort button beside the App Library title
   (always-on chip rows ate too much space); scrollable chip rows
   fade at both edges (new horizontal scroll-edge fade);
   "Categories" label no longer wraps.
4. Recently installed sort for apps in categories AND categories
   themselves (firstInstallTime, newest first).
5. Unhighlighted search mode button more opaque (chip tint alpha
   .24 -> .42 dark / .16 -> .28 light; AI gradient .16 -> .30).
6. Dock icon-count selected frame forced circular (aspectRatio 1
   on the 48dp picker circles, so a squeezed row cannot oval them).
7. Overlay capsule fixed: the WRAP_CONTENT overlay window +
   animateContentSize resized the window every animation frame —
   slow/awkward, never fully extended, pointer cancelled mid-tap
   (click broken). The window is now sized ONCE to the expanded
   bounds (380x280dp max) on expand and shrunk back after the
   minimise animation; Compose animates inside it (280 -> 200ms).
   Launcher capsule is the same component/tap path, unaffected by
   window sizing.
Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 28/0.27.0, Orbit Launcher / Orbit
Search labels; apksigner verify OK; CategoryTest 2/2 via JUnit.
NOT proven on-device: page top/bottom balance, Sort menu feel,
recently-installed ordering, chip opacity, dock-count circles,
overlay capsule animation/tap/card-scroll.

## v28 (17 Dec 2026) — out/orbit-launcher-v28.apk
Barney screenshots 8587..8598. versionCode 29 / 0.28.0,
24,696,907 bytes, SHA256
`772ff2e1d2c0d022c545f4decfee1a68baa51213f3b34af1a3da46a559c44939`.
Installs over v27 keeping data/default-home/Good Lock binding.
1. Inner-portrait dock back at the BOTTOM. Root cause: v27's
   "top-anchor the page" change flipped the bottom dock's Box
   align to TopCenter instead of the page's — hence dock at the
   top AND clock/icons still too low on the outer screen.
2. Clock/icons top aligned EXACTLY with the dock top frame on
   all screens: DockBar records its measured frame top
   (DockFrame, skipped while hover-scaled/dragging), HomeScreen
   passes it as the page top inset, page is top-anchored there,
   top pad cells 0.06 -> 0, clock footprint has no top padding.
   Bottom-dock screens use the same canonical side-dock top
   (rail reserves + bias over dock extent) so the level is
   consistent everywhere. Edit mode keeps its frame bands.
3. Sort ribbon fades only where actually scrolled/scrollable:
   ScrollState-driven — fits = shown whole, no fade; start
   fades only after scrolling away, end only while more sits
   beyond it. Both chip rows.
4. LIVE CAPSULE CLEAN-SHEET REBUILD. One state machine in
   IslandState shared by launcher + overlay (identical
   component); UI is a pure rendering, so app switch / fold /
   overlay show-hide cannot pop or extend it. Old failure
   structure: expanded/index in `remember` reset on every
   fresh composition and LaunchedEffect(firstKey) auto-expanded
   (random pop on app switch, dismissal, media repost); two
   competing auto-collapse timers; hand-rolled detector
   fighting media buttons + resize animations. New transitions
   are exhaustive (see Island.kt): genuinely new key expands
   + 5s auto-minimise; updates to an existing key never change
   mode/selection; tap minimised (up to 2, each its own
   capsule) extends user-held; tap expanded minimises first
   then opens (direct package launch, contentIntent BAL
   fallback, shade fallback; toast only on failure);
   long-press expanded minimises, minimised dismisses
   (suppressed until the notification leaves the shade, so
   reposts cannot resurrect it); swipe to dock edge
   minimises/dismisses; swipe up/down scrolls cards animated
   with vertical dots, down on first minimises. Plain
   combinedClickable + one detectDragGestures (48dp, fires
   once); media buttons are clickable children and win their
   taps. Animated mode transform (AnimatedContent +
   animateContentSize), media/live priority + controls +
   progress and silent filtering kept. Minimised centred on
   the dock/search column; expanded edge aligned with the
   search pill edge, grows inward, never over the dock.
Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 29/0.28.0, Orbit Launcher /
Orbit Search labels, HOME + SEARCH action; apksigner verify
OK; CategoryTest 2/2 via JUnit directly.
NOT proven on-device: dock bottom inner portrait, clock/dock
top alignment exactness on cover/inner/book (measured, but
first frame uses the estimate), sort ribbon fade behaviour,
and the whole capsule spec — tap extend/open, long-press,
edge swipe, card scroll, media controls, overlay identical,
no pop/extend on app switch.

## v29 (17 Dec 2026) — out/orbit-launcher-v29.apk
Barney screenshots 8605..8627. versionCode 30 / 0.29.0,
24,746,059 bytes, SHA256
`fcafd25dfe2e342f8535267d90697f203c04f21122df983a74bbc131ca37024b`.
Installs over v28 keeping data/default-home/Good Lock binding.
1. Capsule deep link: notification contentIntent FIRST with
   BAL opt-in (Messenger opens the conversation, not just the
   app — v26 direct-package-first traded that away). If Orbit
   is still foreground 1.2s after the send (BAL swallowed it),
   fall back to direct package launch; overlay trusts the
   contentIntent (no double-open). Notification actions are
   first-class buttons (Answer/Decline/Hang up/Mute/Reply...),
   sent with BAL opt-in.
2. Call live activity: CATEGORY_CALL (incl. incoming, exempt
   from silent filtering) sorts before media/notifications,
   minimised capsule shows the live elapsed timer, expanded
   shows "Call · mm:ss" + the call's own action buttons.
3. Default minimised pop-up only (Barney): new notifications
   no longer auto-extend. Opt-in "Auto-extend new pop-ups" in
   Settings -> Live Capsule + setup wizard, with honest
   guidance to turn Android's own floating notifications off
   manually (Orbit cannot disable system banners for other
   apps). Minimised dismiss fixed: swipe ANY direction past
   26dp or long-press dismisses the capsule only — the
   notification stays in the shade (suppressed until it
   leaves, so reposts cannot resurrect it).
4. Overlay auto-hide: over other apps the capsule disappears
   ~6s after popping up (~2.5s after a minimise); expanded-
   by-user and ongoing calls stay. In the launcher it stays
   until dismissed.
5. Second-capsule empty bug: two minis need ~132dp, the rail
   box was 92dp, second was clipped to a sliver. Pair gets
   full width anchored inward, dock-side capsule centred on
   the dock/search column; single stays centred.
6. Extended anchored, not middle: full-width box aligned to
   the dock edge, grows inward (overlay window is wider than
   the card; card sat at window start = mid-screen). One
   spring size animation; removed the AnimatedContent scale
   fighting animateContentSize (clunky). Card scroll/dots kept.
7. Discover fade: News + Entertainment lists fade top (once
   scrolled) and bottom (more below), like the Library.
   Home/back scrolls Discover to top; leaving the Library by
   any route (home/back/page turn) resets it to the category
   list start, never an opened category.
8. Icons/clock further up: icons top-aligned in their tall
   cells (centring left ~20dp dead space above row 1), page
   top = measured dock frame top. That level is FROZEN as the
   initial start point per surface — shrinking the dock no
   longer moves clock/icons down (a taller dock may raise it).
9. Page-edit preview grid centred in the edit frame.
10. Search colours: Library search button = Sort button tint;
    Global<->Library change is a 450ms animated colour
    transition (one animated colour in HomeScreen feeds both
    pills, which swap composition).
11. Reddit without presets: www.reddit.com RSS 403s generic
    clients, so every Reddit source silently returned empty
    (YouTube only). Descriptive app UA + retry chain
    www -> old.reddit.com -> www?limit=25, failures logged.
    Reddit/YouTube now interleave 1:1 in Entertainment
    (ranked within each) so fresh uploads cannot bury Reddit.
12. Learning maximised, all opt-in + privacy-labelled +
    removable, toggles in wizard AND Settings -> Discover
    interests: existing usage / notification titles / shares /
    dwell / opens+mix habits / time-of-day, PLUS Orbit search
    topics (query never stored), installed apps, calendar
    event-title keywords (titles never stored), coarse
    location town name (coordinates never stored). No screen
    reading / message bodies / browser history, ever.
Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 30/0.29.0, Orbit Launcher /
Orbit Search labels, HOME + SEARCH action; apksigner verify
OK; CategoryTest 2/2 via JUnit directly.
NOT proven on-device: conversation deep link (BAL outcome
check is the safety net), call timer/actions on a real call,
minimised dismiss gesture feel, overlay auto-hide timing,
pair-of-capsules layout, expanded anchoring in overlay,
animation smoothness, Discover fade/reset, icon/clock level
vs dock frame on cover/inner/book, edit-grid centring,
search colour transition, Reddit actually loading on his
connection (fetch chain + interleave are in; VM egress cannot
prove Reddit's response), new learning sources producing
sensible topics.

## v30.1 hotfix (17 Dec 2026) — out/orbit-launcher-v30.1.apk
URGENT: v30 crash-looped on Barney's phone ("keeps stopping",
won't open). versionCode 32 / 0.30.1, 24,746,055 bytes,
SHA256 `d35dc2f688c198e42456b39b45c40471b9c425e4185d7670b3e6eb881767c9b9`.
Installs over v30 keeping data/default-home/Good Lock binding.
No stack trace available, so every v30 launch-path change was
hardened defensively:
1. Reddit embed fallback: HTML read capped at 1.5MB (was whole
   multi-MB page per source, in parallel, plus a full-copy
   replace() — prime OOM suspect, Discover composes at launch
   in book mode); timestamps parsed without the copy and
   seconds converted to ms.
2. Usage-transition scan bounded (20k events, sequence trimmed)
   and guarded with catch Throwable (was unbounded 7-day scan
   on every resume).
3. Feed fetch callers catch Throwable, not just Exception.
4. pageMetrics: zero/NaN/infinite viewport can no longer yield
   NaN dp sizes (Compose throws on those).
Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 32/0.30.1, Orbit labels;
apksigner OK; CategoryTest 2/2 via JUnit.
NOT proven on-device: that this stops the crash — needs
Barney's install. If it still crashes, next step is his
crash log / reverting v30 layout changes wholesale.

## v30 (17 Dec 2026) — out/orbit-launcher-v30.apk
Barney screenshots 8636..8650 + follow-up. versionCode 31 / 0.30.0,
24,746,055 bytes, SHA256
`c5ec139aca8faa8df67be42f268de93e995e5997f9b26fd2f5b886cf2d3b89dd`.
Installs over v29 keeping data/default-home/Good Lock binding.
1. Device ML/AI data, honestly: Android's system app-prediction
   ML (AppPredictionManager) is NOT in the public SDK (verified
   against android.jar) and standby buckets for other apps are
   likewise not public. What IS exposed with usage access is
   now used in smart fill/Suggested/search ranking: the
   foreground-event SEQUENCE — Orbit learns "after X you
   usually open Y" transitions and boosts Y when X was last
   used. On-device only.
2. Edit grid centred in the frame on all screens: root cause
   was double rail reservation — the edit frame already
   excludes the dock rail, and pages reserved it AGAIN inside,
   pushing grids off-centre (book + pager). Edit bottom
   reserve raised so frame/toolbar clear the bottom dock.
3. Icon tops at ONE fixed height (34dp below status bar) on
   every screen/style — no longer follows the dock frame top,
   which moved with dock size/screen. Inner portrait wasted
   space: cell width/height now fit their own axis, spacing
   fills the wide screen, icon size stays capped (<=66dp).
4. Bottom search pill vertically centred on the dock height
   (was bottom-aligned).
5. Reddit still absent — decisive fix: Reddit RSS now
   404/403s unauthenticated clients outright (verified
   17 Dec 2026 from the build VM: www/api .rss = 404 shell,
   old.reddit = login redirect, .json = 403). Fallback parses
   the public embed page (embed.reddit.com/r/<sub>, verified
   serving real posts with titles/timestamps, no login).
   Also Atom colon-timezone dates (+00:00) now parse —
   Reddit/YouTube items previously ranked as a day old.
   Interleave 1:1 kept; failures/success logged.
6. Icon longer-press menu delay 380ms -> 800ms (too quick).
Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 31/0.30.0, Orbit labels, HOME +
SEARCH action; apksigner OK; CategoryTest 2/2 via JUnit.
NOT proven on-device: edit-grid centring book/inner portrait,
icon-top level + inner-portrait spacing feel, search-pill
centring, Reddit embed fallback on his connection (verified
from VM), transition prediction quality, longer-press feel.

## v30.2 revert hotfix (17 Dec 2026) — out/orbit-launcher-v30.2.apk
URGENT: v30.1 still crash-looped on Barney's phone. versionCode
33 / 0.30.2, 24,746,059 bytes (same size as v29), SHA256
`545a48548bf6c464ce26f08f0d0a3f4ae49903be890d8a67f866401bb5ffe8fd`.
Installs over v30.1 keeping data/default-home/Good Lock binding.
ALL v30 launch-path/layout changes reverted to v29 behaviour:
1. Apps.kt: v30 usage-event transition prediction scan removed
   entirely (smart fill back to v29 scoring).
2. HomeData.kt pageMetrics: v30 per-axis cell sizing + v30.1
   viewport hardening removed; v29 uniform fit restored (one
   scale, min of width/height fit, 82dp cell cap, icon 0.78/0.82).
3. MainActivity.kt: v30 fixed 34dp page-top inset removed; v29
   measured dock-frame top minus status bar restored exactly
   (verified against the v29 APK dex: canonical estimate from
   dock extent, rail reserves 72+124, 0.325 bias, frozen
   minimum keyed on screenHeightDp). Edit bottom reserve
   200 -> 178dp (v29). Book dynStart/dynEnd and pager padding
   reserve the rail again in edit mode (v29 double reservation).
4. DiscoverFeed.kt: Reddit embed fallback removed entirely
   (no embed fetch at launch or ever; v29 RSS retry chain only,
   so Reddit may again be absent — launcher opening wins).
   v30 Atom colon-timezone date normalisation also reverted.
Kept (safe, non-launch-path): longer-press menu delay 800ms,
bottom search pill vertically centred on the dock (alignment
only), feed fetchers catching Throwable (v30.1 guard).
Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 33/0.30.2, Orbit Launcher /
Orbit Search labels, HOME + SEARCH action; apksigner verify
OK (v2); CategoryTest 2/2 via JUnit directly.
NOT proven on-device: that this stops the crash — needs
Barney's install. If it still loops, the cause is not v30 code
(data/state or environment) and next step is his crash log.

## v31 (17 Dec 2026) — out/orbit-launcher-v31.apk
Careful incremental from working v30.2 (Barney screenshots
8659..8671). versionCode 34 / 0.31.0, 24,762,443 bytes,
SHA256 `c3b5945b73c35a2e103d477b9a18b36c1a375cf286e33427c6a8b065ec0268e2`.
Installs over v30.2 keeping data/default-home/Good Lock binding.
No launch-path heavy work; new code lazy/guarded (Throwable).
1. Reddit without setup: one RSS attempt then public embed
   fallback per subreddit, LAZY (700ms delayed Entertainment
   load, cancelled on leaving), SEQUENTIAL max 6 subs, read
   capped 768KB, max 8 posts each, failures empty. Parser
   verified from VM against embed.reddit.com/r/technology
   (24 post anchors in capped page). NOT v30's parallel
   multi-MB launch fetch.
2. Layouts (metrics only, grid dims/placements unchanged so
   rotation cannot re-home pins): inner landscape full-screen
   = tablet layout (cell cap 118dp, aspect 1.08, icons capped
   72dp, uses tablet width); inner portrait + book landscape
   = book pages scaled up (cap 96, aspect 1.18); inner
   portrait + full-screen landscape = rotated/rearranged
   (cap 96, aspect 1.32).
3. Edit grid centred H+V in frame: frame already reserves
   rail/toolbar, so inner double rail reservation removed in
   edit (book + pager), bottom reserve removed in edit, page
   bottom pad 0 in edit so grid itself centres.
4. Inner-portrait Library search pill aligned with SearchDots
   (centred on bottom-dock height: collapsed bottom pad 25dp,
   morphing to 14dp expanded); colour transition starts on
   pager targetPage, matching book-mode drag timing.
5. Icons/clock higher + uniform: ONE fixed 14dp top inset
   below status bar on all screens/pages (was measured
   dock-top estimate, far too low on inner portrait).
6. First-open routing: fresh-install detection now uses
   firstInstallTime == lastUpdateTime (prefs could be written
   by island/listener before first open, marking wizard done
   and landing first open in Search); SearchActivity first
   ever MAIN open redirects to launcher/wizard. SEARCH action
   (Good Lock shortcut) unaffected after that.
Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 34/0.31.0, Orbit Launcher /
Orbit Search labels, HOME + SEARCH action; apksigner verify
OK (v2); CategoryTest 2/2 via JUnit directly.
NOT proven on-device: Reddit embed on his connection, tablet/
portrait layout feel, edit centring exactness, search pill
alignment/colour timing, icon top level, first-open routing
(needs fresh install or cleared data to prove).

## v31.1 crash hotfix + crash guard (17 Dec 2026) — out/orbit-launcher-v31.1.apk
URGENT: v31 crash-looped again on Barney's phone. versionCode
35 / 0.31.1, 24,778,843 bytes, SHA256
`46b7362d7159f5acde892dc441effb39789c09a8174790b267a2f29a8fdad4ba`.
Installs over v31 keeping data/default-home/Good Lock binding.
1. REVERTED to v30.2 working behaviour: v31 layout metrics
   (tablet/portrait caps/aspects, layoutStyle plumbing,
   pageMetrics extra params — canonical 82dp/1.26 page again),
   fixed 14dp top inset (measured DockFrame top minus status
   bar restored; bottom-dock canonical top, rail reserves
   72+124, 0.325 bias, frozen minimum per screen height),
   edit centring (book dynStart/dynEnd + pager padding reserve
   the rail in edit again, bottom reserve back in edit),
   pager-targetPage search colour timing, fused Library pill
   25dp bottom alignment (back to 14dp).
2. KEPT (lazy/guarded, not launch-path): Reddit lazy embed
   fallback, first-open routing (firstInstallTime detection +
   SearchActivity first-open redirect).
3. NEW CrashGuard (CrashGuard.kt + OrbitApplication in the
   manifest): uncaught exceptions write the full stack trace
   to filesDir/crash/last-crash.txt, store a short summary in
   prefs (commit, process is dying), arm safe mode, then
   delegate to the previous handler (process still dies
   normally). Next MainActivity launch shows a toast + minimal
   safe-mode screen (no Prefs/HomeScreen/feeds) with the stack
   summary, Share crash log, and Try normal launch (disarms,
   recreates; a fresh crash re-arms with an updated log).
   No more guessing: if it crashes again, Barney can share
   the actual stack trace from the safe screen.
Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; aapt2 versionCode 35/0.31.1, Orbit Launcher /
Orbit Search labels, HOME + SEARCH action, OrbitApplication
in manifest; apksigner verify OK; CategoryTest 2/2 via JUnit.
NOT proven on-device: that the revert stops the crash, and
the safe-mode flow (needs a real crash to prove end to end).


## v32 (17 Dec 2026) — out/book-launcher-v32.apk

Barney: v31.1 still crash-looped (safe-mode toast, then "keeps
stopping"); audit the whole app, polish release-ready, rename
to boo(k) launcher with a ghost/book icon.

Crash fix (conservative, back to the v30.2 working path):
1. Reddit embed fallback REMOVED; RSS-only retry chain restored
   (Reddit may return nothing unauthenticated — a launcher that
   opens wins). Lazy/sequential Entertainment fetch kept.
2. First-open routing reverted: freshInstall = empty prefs
   (v30.2); SearchActivity only hands over while the wizard is
   pending. No firstInstallTime detection, no search redirect.
3. Safe mode is now VERSION-SCOPED: safe mode armed by an older
   build (including v31.1) does not trap v32 — it opens normally.
4. Safe mode guards EVERY entry point, not just MainActivity:
   overlay service stops itself (no sticky restart behind the
   safe screen), notification listener returns early and its
   callbacks catch Throwable (one malformed notification cannot
   crash-loop on rebind), Search/Settings redirect to the safe
   screen, widget host not started in safe mode.
5. Swallowed startForeground failure now stopSelf()s instead of
   being killed by Android with no crash log (a prime suspect
   for the toast-then-stopping loop).
6. Safe screen gains "Disable Discover + overlay, then launch".
7. Hardening: loadApps icon failures cannot crash launch,
   news-image reads capped at 2MB, feed effects catch Throwable
   (rethrowing cancellation), WebView renderer crash handled,
   occupiedCells zero-grid safe, orientation lock after super.

Rebrand: Boo(k) Launcher / Boo(k) Search / Boo(k) Settings
labels, ghost-over-open-book adaptive icon (white ghost, navy
eyes, teal cheeks, indigo book, deep-navy background). Package
id and SEARCH action unchanged.

Whole-app audit fixes (three read-only audits: crash path,
capsule/dock/library/folders/widgets/gestures, Discover/search/
wizard/settings/ratios):
- Long-press edit gate braces: "pinch only" and the icon-pickup
  guard actually gate page edit now (was a statement-grouping bug).
- Capsule: minimised swipe callbacks cannot dismiss the wrong
  event after reorder (key + rememberUpdatedState); selected
  capsule always among the two shown; new events do not steal
  selection while expanded; notification removal is package+id
  (ids are per-package); overlay only stays for ongoing calls;
  "Send" action no longer coloured danger-red.
- Dock drop index now matches the live insertion slot.
- Home reset closes open folder and minimises the capsule.
- Library category reorder drag no longer restarts after one
  step; offset maths uses floorDiv/floorMod.
- Suggested frame/badge use fixed purple in every theme.
- Folder membership is single: adding to a folder removes the
  app from other folders.
- Search: category filter applies while typing; web suggestions
  only in Google mode (device search stays on-device).
- Privacy copy scoped honestly (personalisation on-device;
  feeds fetch from their services; custom-interest searches go
  to Reddit). CNN source https. Entertainment cache is
  key-checked, both-off shows an empty state, blocked topics no
  longer generate sources, learned topics refresh sources.
- Slab phones are no longer forced portrait (cover lock only
  on foldable/large devices). Clock respects system 12/24h.
- Wizard scroll resets per step; Settings detail scroll resets
  per section; settings search finds Reddit/YouTube/contacts/
  files/learning/privacy. Wizard last-step resume clamp fixed
  (0-14, was 0-13). WebView host check tightened.
- New LogicTest: canonicalGrid, pageMetrics finite-viewport,
  occupiedCells, mixCombined, interleaveEntertainment.

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; 7/7 unit tests via JUnit (CategoryTest + LogicTest);
aapt2 versionCode 36 / 0.32.0, Boo(k) Launcher + Boo(k) Search
labels, HOME + SEARCH action present; apksigner verify OK
(v2); 24,779,131 bytes; SHA256
42f0d9b8dbcb6a360f5849c54e4b63bbee26474be318b53a16ae4deea97da699.
NOT proven on-device: that v32 opens (the key test — safe mode
armed by v31.1 must not trap it), capsule deep-link/call/media,
overlay auto-hide, Reddit (RSS may still be blocked), edit-grid
centring and inner-portrait/landscape layouts (v30.2 behaviour,
unchanged), slab behaviour. If it still crashes, the safe
screen's summary + timestamp and Share crash log identify it.

## v32.1 (17 Dec 2026) — out/book-launcher-v32.1.apk

Barney: v32 still would not open — only the safe-mode toast,
no safe screen. "Clearly it was not the editing and layout so
implement them please... ghost more minimalist."
versionCode 37 / 0.32.1, 24,779,135 bytes, debug-signed,
installs over v32 (package id + SEARCH action kept — data,
default-home and Good Lock binding survive).
SHA256 `17b9b99fb978f6ceec25a724995f33f9a113da2bf971ece1d7bb27c8e24d35eb`.

Crash/safe-mode rebuild:
1. NEW SafeActivity: separate minimal plain-Views activity,
   opaque Theme.BookSafe, NO Compose, NO Prefs, no feeds.
   Buttons: Try normal launch / Share crash log / Disable
   Discover + overlay then launch / Reset settings then
   launch. (The Compose safe screen sat on the transparent
   wallpaper window and never visibly opened.)
2. MainActivity.onCreate fully guarded: any Throwable records
   the crash, arms safe mode, opens SafeActivity, finishes.
   Safe-armed launch goes straight to SafeActivity; Search/
   Settings redirect there too.
3. Crash state moved to its own "book_crash" prefs file (was
   shared "foldduo" settings file — if those prefs were the
   corruption, safe mode read/armed through the broken file).
   Legacy keys migrated once. Version-scoped arming kept:
   v32-armed safe mode does not trap v32.1; a v32.1 crash
   arms for v32.1 and the NEXT launch shows SafeActivity.
4. Prefs corruption tolerance (PrefsGuard): sanitize removes
   only wrong-typed/out-of-range known keys (defaults apply)
   after quarantining a copy of foldduo.xml to
   files/quarantine/; PrefsStore construction failure
   quarantines the whole file and starts from defaults.
   Safe-mode Reset does the same deliberately + wizard.
5. First-open wizard: fresh = firstInstallTime ==
   lastUpdateTime (guarded, empty-prefs fallback) or the
   reset force flag; Search hands over to wizard while
   pending. Existing installs never forced in.

Layout (19:01 feedback, implemented safely — metrics only,
grid dims/placements unchanged so rotation cannot re-home
pins; all values finite/clamped, unit-tested):
- PageLayoutStyle: Canonical / Tablet (inner landscape
  full-screen, cell cap 118dp, aspect 1.08, icon cap 72) /
  PortraitBook (inner portrait + book landscape, cap 96,
  aspect 1.18) / PortraitFull (inner portrait + full-screen
  landscape rotated/rearranged, cap 96, aspect 1.32).
- Icons/clock higher + uniform: ONE fixed 14dp top inset
  below status bar on all screens/pages (measured dock-top
  estimate removed).
- Edit grid centred H+V in frame: no double rail reservation
  in edit (book dynStart/dynEnd + pager padding), edit top
  pad 76dp + bottom reserve 84dp side-dock / 190dp bottom-
  dock so the frame clears toolbars AND the bottom dock.
- Inner-portrait Library search pill centred on bottom-dock
  height (collapsed bottom 25dp morphing to 14dp expanded);
  search colour transition starts on pager targetPage
  (book-drag timing), Library colour = Sort tint (v29).
- Reddit lazy guarded: RSS retry chain, then public embed
  fallback (sequential max 6 subs, 700ms delayed, 768KB
  read cap, max 8 posts, Throwable -> empty). No setup
  needed; never on launch path.
- Minimalist ghost icon: white silhouette, two eyes, single
  indigo open-book shape + spine line. No cheeks/mouth.

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; 8/8 unit tests via JUnit (CategoryTest +
LogicTest incl. layoutStylesFiniteAndCapped); aapt2
versionCode 37/0.32.1, Boo(k) labels, HOME + SEARCH +
SafeActivity in manifest; apksigner verify OK (v2).
NOT proven on-device: that v32.1 opens on Barney's phone
(key test), safe screen if it crashes again, tablet/
portrait layout feel, edit centring exactness, search pill
alignment/colour timing, Reddit embed on his connection,
first-open wizard (needs fresh install/cleared data).

## v33 (17 Dec 2026) — out/book-launcher-v33.apk

Barney screenshots 8685/8687 + weather-tap follow-up.
versionCode 38 / 0.33.0, 24,811,903 bytes, debug-signed,
installs over v32.1 (package id + SEARCH action kept — data,
default-home role and Good Lock binding survive).
SHA256 `9622451f3fb5b4329c5d3abc748639b87e04eac677ddab2f8dd168e6cebabecd`.

1. Wizard: Live Capsule auto-extend is now visually separated
   from the learning toggles — its own headed NOTIFICATIONS
   card, then a LEARNING heading before the learn toggles.
2. App Library + Discover fade at their edges and NEVER go
   behind the dock: both content viewports now end above the
   bottom dock/search pill (Library column bottom =
   bottomInsetDp; Discover feed padded by bottomInsetDp)
   instead of scrolling underneath it with a 110dp fade.
   Tile/category/search grids fade top (scrolled) and bottom
   (more below) within that dock-free viewport.
3. Icon grid top lowered to the same line as the "App
   Library" title (page top inset 14 -> 16dp, matching the
   Library title's 16dp top padding).
4. TWO independent layout systems (HomeLayoutSystem):
   - Canonical: outer screen + book-style halves + inner
     portrait with book landscape share the exact same grid
     (grid-size setting) and placements; inner portrait
     metrics adjusted for the huge screen (PortraitBook cap
     110dp / aspect 1.12 / icon cap 80).
   - Full inner (book OFF): inner landscape is an independent
     8x6 tablet layout; inner portrait is the rotated 6x8
     counterpart. Placements stored separately
     (pinnedAppsFullLandscape/Portrait,
     placedWidgetsFullLandscape/Portrait), seeded on first
     use from canonical spread across 8x6, portrait seeded by
     transposing landscape. pinnedApps/placedWidgets in Prefs
     always mean the ACTIVE system, chosen in the root before
     HomeScreen composes, so pin/drag/edit/ensurePlaced only
     ever touch the on-screen layout. Folder dissolve/merge,
     page removal and widget removal apply to every system so
     no dead folder pin is left behind. Page count shared.
     Settings copy explains both systems.
5. Clock weather tap -> BBC Weather location, not main page.
   Root cause: the v26 locator query carried
   filter=international, excluding UK places, so no location
   ID ever resolved and the tap fell through to the main
   page. Now the locator call as the weather site makes it
   (api_key + stack + s + a=true, no filter), every geocoder
   place name tried, ID persisted (bbcWeatherLocationId),
   resolved on weather-cache hits and again at tap time if
   missing. BBC Weather package corrected to
   bbc.mobile.weather (was uk.co.bbc.weather, nonexistent).

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; 10/10 unit tests via JUnit directly (CategoryTest
+ LogicTest incl. layoutSystemsAndGrids and
seedAndTransposeFullLayout; a BBC-parse test was dropped —
org.json is a stub in android.jar). aapt2: 38/0.33.0,
Boo(k) Launcher/Search labels, HOME + SEARCH + SafeActivity;
apksigner verify OK.
NOT proven on-device: full-inner 8x6/6x8 feel and seeding,
canonical portrait scale, Library/Discover dock clearance
and fades, grid/title alignment, wizard card, BBC location
deep link on his connection/app.

## v34 (17 Dec 2026) — out/book-launcher-v34.apk

Barney screenshots 8699/8701/8703 + icon follow-up.
versionCode 39 / 0.34.0, 24,812,631 bytes, debug-signed,
installs over v33 (package id + SEARCH action kept — data,
default-home role and Good Lock binding survive).
SHA256 `918f7f9806d5a1d80e903a591404437dd28f0050fa65715e8857ebcab2b4edc5`.

1. BBC Weather 404 again. URL format itself verified
   (bbc.co.uk/weather/<numericId>, e.g. London 2643743);
   the resolved ID was unvalidated and persisted, so a bad
   ID 404'd forever. Direct curl to BBC is proxy-blocked
   from the build VM (403 tunnel), so format was verified
   via web sources, not live curl. Fix: locator candidates
   (numeric only, nearest first, missing coordinates no
   longer fake zero distance) are each validated against
   BBC's weather broker
   (weather-broker-cdn.api.bbci.co.uk/en/forecast/
   aggregated/<id> must serve forecasts) before use;
   every geocoder place name (incl. postcode district)
   and up to 6 candidates per place are tried. New prefs
   key bbcWeatherLocationIdV34 — the v33 unvalidated ID is
   ignored/removed; cached IDs are revalidated. No
   validated ID = weather-app/BBC-home fallback, never a
   guessed URL.
2. Library category height vs dock: inner now uses the
   OUTER proportions Barney likes — same 148dp target tile
   width (was 168 inner), same 26dp side padding (was 16
   inner), same 20sp title (was 24 inner) on every screen.
   Columns derive from width only (libraryTileColumns).
3. Icon grid top aligned to the App Library category
   FRAME top, not the title: LIBRARY_FRAME_TOP_DP = 76
   (16 column pad + 38 fixed title/Sort row + 12 gap +
   10 grid top padding); page top inset uses it.
4. Icon: minimalist open book (indigo cover, pale pages)
   BEHIND a minimalist white ghost, modern/fresh, flat.

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; 11/11 unit tests via JUnit directly (incl. new
libraryProportionsOuterEverywhere); aapt2 39/0.34.0;
apksigner verify OK.
NOT proven on-device: BBC validated ID resolving on his
connection (broker validation is the safety net), inner
Library proportions vs dock, grid/frame-top alignment,
new icon look.

## v35 (17 Dec 2026) — out/book-launcher-v35.apk

Barney screenshots 8706..8722. versionCode 40 / 0.35.0,
24,828,315 bytes, debug-signed, installs over v34 (package
id + SEARCH action kept — data, default-home and Good Lock
binding survive).
SHA256 `2f53bc079b2f8a648f4dca41a8c9a5d622cb096da886ecdec3c358a64bd6e06b`.

1. Outer/inner alignment MATCHES, outer version wins: every
   PageLayoutStyle now uses the outer canonical proportions
   (cell cap 82dp, aspect 1.26, icon cap 66dp) — inner
   Tablet/PortraitBook/PortraitFull no longer scale icons
   up. Library tile grid width capped at outer 148dp tiles
   and centred, so wider inner columns don't stretch
   category tiles taller than outer.
2. Global (Boo(k)) search hides the dock while active, like
   Library search (side rail and bottom dock). Landscape
   search bar is FULL LENGTH (680dp cap is portrait-only).
3. App Library sort menu resets to the Sort button (and
   reorder off) when leaving the Library (home/back reset).
4. Live Capsule over other apps: option DEFAULT ON (new
   prefs key islandOverlayV35, so existing installs get the
   new default; explicit Settings/wizard choice respected).
   Toggle added to the wizard NOTIFICATIONS card; wizard
   permission step copy updated. Overlay linger 6s -> 12s
   (6s after minimise). Notification listener now starts
   the overlay service on post if it isn't running (it was
   only started from the launcher root — a killed service
   meant no pop-up over other apps). Still needs
   display-over-apps permission to draw.
   Capsule morph: AnimatedContent crossfade + scale from
   the dock-side corner between small and extended bubble
   (both ways) over the spring size animation; appearing
   animation scales up from the dock-side top corner in
   the user-chosen state (minimised or auto-extended).
5. Two notifications SHARE one minimised bubble with
   smaller (22dp) icons; tap icon extends that event,
   long-press icon / swipe bubble dismisses capsule only.
   Extended scroll dots moved to the side OPPOSITE the
   screen edge, not under the card.
6. Icon: minimalist FOLD (indigo/teal panels, centre
   crease) behind the minimalist white ghost.

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; 11/11 unit tests via JUnit directly (incl.
updated layoutStylesFiniteAndCapped asserting all styles
metrically identical to canonical); aapt2 40/0.35.0,
Boo(k) Launcher/Search labels; apksigner verify OK (v2).
NOT proven on-device: inner alignment feel vs outer,
landscape full-length search, sort reset, capsule overlay
pop-up/linger/morph/appear, shared bubble tap targets,
dots side, new icon look.

## v36 (17 Dec 2026) — out/book-launcher-v36.apk

Barney screenshots 8979/8981/8983. versionCode 41 / 0.36.0,
24,844,763 bytes, debug-signed, installs over v35 (package
id + SEARCH action kept — data, default-home role and Good
Lock binding survive).
SHA256 `4641d4821488b5a11a4696bc16c7507490297fc853464e06523b13db6fb3285a`.

1. Sort button centred in its frame: DuoChip labels now
   exactly centred both ways (contentAlignment Center,
   textAlign Center, lineHeight pinned to font size,
   includeFontPadding=false) — font padding had sat "Sort"
   off-centre in the pill.
2. Logo: ghost a little bigger and centred horizontally AND
   vertically (bounds x31.5-76.5, y23.5-84.5, centre 54,54
   in the 108 viewport).
3. v35 icon-related changes REVERTED to v34 (capsule/search/
   sort-reset kept): layout styles back to v34 (Tablet
   118dp/1.08/icon 72, PortraitBook 110/1.12/80,
   PortraitFull 96/1.32/72; canonical outer 82/1.26/66
   unchanged), Library tile grid fills the width again (v35
   148dp cap + centring removed), and the logo is the v34
   minimalist open book behind the ghost (v35 fold gone),
   with item 2's bigger centred ghost.
4. Discover scrolled down: floating up-arrow (bottom-end,
   inside the dock-free viewport) scrolls back to top;
   back gesture on Discover scrolls to top first and only
   returns home when already at the top. Works for native
   news, Entertainment/Combined and web sources (shared
   DiscoverReset.scrolled/topTick; flag cleared on leaving
   Discover so back can never trap on other pages).
5. Bottom-dock outer proportions: edit grid was tiny
   because vertical space was reserved THREE times — edit
   frame (80 top / 178 bottom for toolbars+dock) plus page
   padding inside it (76 top / 190 bottom). Page edit
   reserves are now 0 (frame alone clears toolbars/dock),
   so the grid fills the edit frame at proper proportions
   on bottom-dock and side-dock alike.

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; 11/11 unit tests via JUnit directly (incl.
updated layoutStylesFiniteAndCapped asserting v34 style
values); aapt2 41/0.36.0, Boo(k) Launcher/Search labels,
HOME category; apksigner verify OK (v2).
NOT proven on-device: Sort centring feel, logo look,
v34 proportions back on inner, Discover arrow/back
behaviour, edit grid size with bottom dock on outer.

## Google Play compliance (standing rule, from v37)

Every build must stay Play compliant — full checklist in
`PLAY_COMPLIANCE.md`, policy draft in `PRIVACY_POLICY.md`.
Summary: target/compile API 36; every sensitive permission
disclosed in the wizard before request and skippable;
accessibility justification (global actions only, no screen
content) in wizard, service description and Settings privacy
card; data-safety position = no developer collection/sharing,
on-device only, HTTPS only, prefs excluded from backup/
transfer; declarations needed at submission for QUERY_ALL_
PACKAGES (launcher), usage access, overlay, notification
listener, accessibility, FGS special use, photo/video search.
Open before submission: host privacy policy at a public URL
+ contact email, store listing/rating/app-access notes,
release signing. Any new permission/endpoint/SDK in a future
build updates PLAY_COMPLIANCE.md + PRIVACY_POLICY.md +
disclosures in the same build.

## v37 (17 Dec 2026) — out/book-launcher-v37.apk

Barney screenshots 8990/8992/8988/8986 + follow-ups same
evening. versionCode 42 / 0.37.0, 24,845,888 bytes,
debug-signed, installs over v36 (package id + SEARCH action
kept). Inner layouts untouched.
1. Outer grid + App Library category frame align with the
   top of the FULL (5-icon) side dock, like inner
   (outerDockTopInsetDp, deterministic full-dock geometry,
   anchored so fewer dock icons do not move it). Inner and
   bottom-dock lines unchanged.
2. Bottom dock (where it is a choice: outer, inner
   landscape) gets its own independent 5x5 layout set
   (own pinned/widget stores, seeded scaled from canonical).
   Inner portrait always-bottom layouts explicitly NOT
   switched.
3. Page edit: grid centred H and V (shift compensates page
   bottom pad/header asymmetry); toolbars fade/appear only,
   no slide-in from top.
4. App icon: v35 fold background (indigo/teal panels +
   crease) behind the v36 bigger centred ghost.
5. Defaults: device-learning toggles ON by default (turn
   off in wizard/Settings; stored explicit choices kept);
   book style ON by default.
6. Minimised capsule: blue dot removed, app logo centred
   (call timer/media state kept).
7. Play compliance (see section above): target/compile
   API 36, cleartext off, backup/transfer exclusions,
   privacy card in Settings, accessibility copy, learning
   gated until wizard disclosure completed, PRIVACY_
   POLICY.md + PLAY_COMPLIANCE.md in repo.

Verified: assembleDebug + compileDebugUnitTestKotlin BUILD
SUCCESSFUL; 12/12 unit tests via JUnit directly (incl. new
outerDockTopAlignsFullDock + BottomDock 5x5 seeding);
aapt2 42/0.37.0, compile/target 36, Boo(k) Launcher/Search/
Settings labels, HOME + SEARCH action, dataExtractionRules;
apksigner verify OK (debug cert). SHA256
`cc14d55d31fd583f32d29827daf00317229185286634b852d70512dbb13f37ef`.
NOT proven on-device: outer alignment vs real dock, bottom-
dock 5x5 seeding/feel, edit centring, toolbar fade, icon,
learning/book defaults on clean install, capsule logo,
target-36 behaviour on One UI 9.

## v38 (17 Dec 2026) — out/book-launcher-v38.apk

Barney screenshot 9021 + BBC Weather still 404. versionCode
43 / 0.38.0, 24,862,272 bytes, debug-signed, installs over
v37 (package id + SEARCH action kept). Inner layouts
untouched.
1. Overlay capsule no longer disappears: when its pop-up
   window ends over another app (12s new / 6s after
   minimise; expanded and ongoing calls stay full) it
   slides/squashes into a thin edge pancake — 10dp visual
   sliver (thinner than the screenshot mistake he liked)
   in a 26dp tap strip, selected app icon peeking from
   the edge, dock-side edge, content description for
   accessibility. Tap springs it back out to the minimised
   capsule and restarts the window; long-press dismisses
   capsule only. New notification un-pancakes. Returning
   to Boo(k) clears the pancake, refreshes the window and
   the in-launcher capsule springs out from the edge
   (summonScale in SideIsland). Phase logic is pure
   (overlayCapsulePhase, unit-tested); window fixed-size
   during squash/spring then shrinks to resting strip so
   transparent area never blocks the app underneath.
2. BBC Weather debugged properly, ID route REMOVED after
   three 404s (v26/v33/v34): locator IDs are not reliably
   weather-page IDs, broker validation did not prove the
   page/app route, and the build VM cannot reach BBC
   (proxy 403 on bbc.co.uk, locator and broker alike) to
   verify any ID live — every shipped ID was effectively
   guessed. No more guessed IDs. Weather tap now opens
   the BBC Weather app directly (bbc.mobile.weather,
   verified package; the app knows his saved/current
   location), then APP_WEATHER category, other weather
   apps, then bbc.co.uk/weather home. Locator/broker
   calls and cached-ID prefs deleted/purged; tap is
   instant again (no resolve delay).
3. Play compliance (standing rule): no new permission
   (manifest permissions identical to v37, diffed), no
   new endpoint — two BBC endpoints REMOVED, so Boo(k)
   sends BBC nothing; PLAY_COMPLIANCE.md updated,
   PRIVACY_POLICY.md already accurate ("BBC Weather links
   open in the app/browser"). Target/compile API 36,
   About version 0.38.0.

Verified: assembleDebug + compileDebugUnitTestKotlin
BUILD SUCCESSFUL; 13/13 unit tests via JUnit directly
(incl. new overlayCapsulePancakesInsteadOfVanishing);
aapt2 43/0.38.0, compile/target 36, HOME + SEARCH action
+ SafeActivity; apksigner verify OK. SHA256
`313f6f965c24e926631939e5c5b7715541f894128ef070356599928ff1a23ed7`.
NOT proven on-device: pancake look/tap strip/spring-out
feel, return-to-launcher animation, BBC Weather app
landing on his forecast (needs his phone; if BBC app is
absent it falls back as above).

## v38.1 (17 Dec 2026) — out/book-launcher-v38.1.apk

URGENT crash fix (Barney screenshot 9028): safe mode showed
VerifyError — verifier rejected MainActivityKt.HomeScreen.
Dex scan root cause: HomeScreen was 15,004 code units with
306 registers (23 params = 30 input registers); ART
registers are 8-bit addressed in many instructions, so a
>255-register method is verifier-hostile. It had been
304-311 registers since at least v32.1, which is very
likely behind the earlier intermittent crash-loops too
(same method, marginal verifier/AOT behaviour) — the
layout/Reddit changes blamed then were probably innocent.
Disable-Discover/reset could not help: the class itself
failed verification before any of that ran.

Fix: HomeScreen split into smaller composables/files,
behaviour unchanged — HomeDrop.kt (icon-drop resolution),
HomeWidgetFlow.kt (widget pick/bind/configure),
HomeGestures.kt (tap-outside/pull/pinch detectors),
HomePages.kt (book strip + pager + dock rails + fused
search, one HomePagesDeps holder), HomeEditToolbars.kt,
HomeScreenArgs.kt (23 params -> one holder, unused
island/home-role params dropped). HomeScreen is now
~500 lines, 175 registers / 7,958 code units. Whole-app
dex scan: NO method over 218 registers (next largest:
CategoryTile lambda 218, SetupWizard 208, FolderIcon
205 — watch these before they grow past ~240).

Naming tidy (package id com.walhsys.foldduo KEPT, so
data/default-home/Good Lock survive): Theme.FoldDuo ->
Theme.Book, OrbitApplication -> BookApplication,
rootProject FoldDuoLauncher -> BookLauncher,
foldioTint/Gradient/AiPurple -> book*, orbitFrame ->
bookFrame. Kept deliberately: prefs file/keys
("foldduo", orbitSafeMode*, foldio_search), task
affinities and the SEARCH/SETTINGS action strings
(Good Lock binding), historical comments/README.

Play compliance (standing rule): no new permission
(aapt2 permissions diff vs v38 identical), no new
endpoint, target/compile API 36, About 0.38.1.
PLAY_COMPLIANCE.md updated; PRIVACY_POLICY.md unchanged
(still accurate).

Verified: assembleDebug + compileDebugUnitTestKotlin
BUILD SUCCESSFUL; 13/13 unit tests via JUnit directly;
dex register scan as above; aapt2 44/0.38.1, package
com.walhsys.foldduo, compile/target 36; apksigner
verify OK. SHA256
`a0db38088151f5c4a01a0f77816580773a31c6a843e7a1905ab774cd76832ee1`,
24,878,652 bytes, debug-signed, installs over v38.
NOT proven on-device: that it opens past safe mode on
Barney's phone (the whole point — needs his test), and
no behaviour regression from the split (pages/dock/
gestures/widgets/edit toolbars all moved verbatim).

## v39 (17 Dec 2026) — out/book-launcher-v39.apk

Barney screenshots 9039/9035/9037. versionCode 45 / 0.39.0,
24,895,040 bytes, debug-signed, installs over v38.1 (package
id + SEARCH action kept). SHA256
`e29ce063039f254e80636cfd6cb2a9ff89b710e439757ea74dbe58ebbf09e06c`.
Hoped last release before his girlfriend tests on a Pixel
10 Pro Fold.

1. BBC Weather location, real fix (no oscillation): v38
   landed on the UK summary (screenshot 9039 — BBC app not
   installed, fell through to the home page). Researched:
   BBC Weather page IDs ARE GeoNames IDs (London 2643743;
   Poole bbc.co.uk/weather/2640101, both from published
   sources), and Open-Meteo geocoding (already our weather
   provider, no key) returns GeoNames IDs. Now: coarse
   location reverse-geocoded ON-DEVICE to town+country,
   town name to Open-Meteo geocoding, exact-name populated
   place nearest the coordinates (pickBbcPlace, tested),
   cached, resolved alongside the forecast so the tap is
   instant. Tap opens bbc.co.uk/weather/<id> — BBC Weather
   app via app-link if installed, else browser at that
   exact location page. Never home page, never guessed ID.
   Fallbacks only if no town resolved yet.
2. Outer grid too low: v37 fed Configuration.screenHeightDp
   (includes status/nav bars) into outerDockTopInsetDp,
   over-estimating the rail area and pushing grid+Library
   ~26dp below the full dock top. Now measured content-box
   height (onSizeChanged after status/nav padding; first
   frame config minus bars) — exactly the box the rail
   sits in, so grid/Library frame align with the measured
   full-dock top. Inner untouched.
3. Bottom dock + book: inner portrait mirrors the 5x5
   bottom-dock set, inheriting outer icons/placements (one
   shared store; portrait-book metrics to fill the screen).
   Callers now pass the dock CHOICE, not the forced
   portrait position, so side-dock choice keeps canonical
   portrait and book-off keeps rotated 6x8.
4. Capsule: no flash on screen switch — overlay refreshes
   immediately on launcher onStart/onStop (was 400ms tick
   gap), no appearing animation when it was already
   displayed on the launcher, in-launcher spring-out only
   when returning from the pancake. Stays shorter: 6s
   pop-up (was 12s), 3s after minimise (was 6s), 4s grace
   after leaving the launcher, and the window no longer
   keeps extending while on the launcher. Pancake opening
   vibration fixed: one critically-damped motion (was
   underdamped spring + slide + scale + fade oscillating).
   Pancake shows grip dots only, no app icon (Barney).

Play compliance (standing rule): no new permission
(aapt2 diff vs v38.1 identical); one new endpoint
(geocoding-api.open-meteo.com, town name only) disclosed
in PRIVACY_POLICY.md + PLAY_COMPLIANCE.md in this build;
target/compile API 36; About 0.39.0.

Verified: assembleDebug + compileDebugUnitTestKotlin
BUILD SUCCESSFUL; 14/14 unit tests via JUnit directly
(incl. bottom-dock/book portrait mirror + BBC place pick);
dex register scan: no Boo(k) method over 218 registers
(HomeScreen 178); aapt2 45/0.39.0, target 36; apksigner
verify OK.
NOT proven on-device: BBC location page landing (needs
his phone; Poole should resolve to 2640101), outer grid
vs real dock top, inner-portrait 5x5 mirror feel, capsule
seamless crossing / shorter linger / pancake animation,
Pixel 10 Pro Fold behaviour.


## v40 (17 Dec 2026) — out/book-launcher-v40.apk

Barney screenshots 9042/9044/9046 + 9048 follow-up ("Yayyy it
is amazing, I love it!"). versionCode 46 / 0.40.0,
24,895,036 bytes, debug-signed, installs over v39 (package
id + SEARCH action kept). SHA256
`141cf3c07d8a279846174ea15c894f63bb336790113295108df516d6245818ee`.

1. Discover bottom dock + book: the book strip hard-coded
   Discover's bottom inset to 28dp even with the bottom
   dock, so cards ran under it (9042). Now
   discoverBottomInsetDp: 118dp bottom dock (viewport ends
   above dock/search pill, matching the Library), 28dp
   side dock; native/Entertainment feeds get a longer 72dp
   bottom edge fade inside that viewport, so cards fade
   away before reaching the dock and never overlap it.
2. Dock position (Left/Right/Bottom segmented, same as
   Settings) added to the Customise dock quick menu
   (9044), with the inner-portrait note.
3. Capsule centred between the bottom of the status bar
   and the top of the dock (9046, side dock): measured
   DockFrame top when it matches the current surface
   (surface dims now recorded, stale fold measurements
   rejected), deterministic full-dock geometry fallback,
   capsuleTopOffsetDp pure + tested. Launcher and overlay
   use identical maths, so it does not move on app switch.
   Bottom dock keeps the 8dp top anchor.
4. Animation vibration (pancake AND capsule): no springs
   anywhere in the capsule path and only one transform at
   a time. Morph/pancake = crossfade + one 280ms size tween
   (SizeTransform), appear = fade+scale same tween, return
   from pancake = horizontal unsquash tween only (coupled
   scaleY/translation removed), animateContentSize tween
   (was underdamped spring under a scale morph — two
   transforms fighting). Overlay transition content is
   top-aligned (centre alignment bobbed the shorter
   capsule down/up), window shrink after the tween.
5. Capsule disappeared for a second launcher -> app:
   crossing moved from onStop (fires after the launcher
   window is already gone) to onPause/onResume, with
   no-appear + grace window set at the crossing itself;
   overlay service is started even while Boo(k) is
   foreground (notification listener no longer waits until
   he leaves) and its window stays VISIBLE at 1px while
   hidden, so showing is a content/size change, not a
   window show. Multi-window keeps onStop crossing (the
   launcher is still visible there).
6. Pancake look (9048): like Samsung's sidebar handle —
   translucent fill (islandBg at 45% alpha) with a pale
   1.5dp frame, grip dots showing through. Size unchanged
   (10x56dp in 26x60dp tap strip — "size perfect, keep").

Play compliance (standing rule): no new permission
(aapt2 permissions diff vs v39 identical), no new
endpoint/SDK, target/compile API 36, About 0.40.0.
PLAY_COMPLIANCE.md updated; PRIVACY_POLICY.md unchanged
(still accurate).

Verified: assembleDebug + compileDebugUnitTestKotlin
BUILD SUCCESSFUL; 16/16 unit tests via JUnit directly
(incl. capsule centring + Discover inset); dex register
scan (parsed all dexes): no Boo(k) method over 218
registers (CategoryTile lambda 218, HomeScreen 178 —
unchanged); aapt2 46/0.40.0, compile/target 36;
apksigner verify OK.
NOT proven on-device: Discover fade/dock clearance in
book + bottom dock, dock-position quick menu feel,
capsule centred height vs the real dock on both screens,
pancake/capsule animation smoothness, seamless crossing
to an app, sidebar-handle pancake look over light apps.


## v41 (17 Dec 2026) — out/book-launcher-v41.apk

Barney screenshots 9051/9053 + follow-up. versionCode
47 / 0.41.0, 24,911,420 bytes, debug-signed, installs
over v40 (package id + SEARCH action kept). SHA256
`4bce3ec42cb1188e9965edf55c3c63dcfb4cfa8519299b98f5395da9e3e2e9e3`.

1. Pancake frameless (9051/9053): the v40 pale 1.5dp
   frame is gone — Barney's Samsung sidebar handle has
   no frame either, so the pancake blends in more.
   Translucent fill (islandBg 45% alpha) + grip dots
   only; size unchanged (10x56dp in 26x60dp tap strip).
2. Bottom dock capsule centred on the search-button
   gap, any orientation: the horizontal search pill is
   104dp (6 pad + 42 G + 8 gap + 42 search + 6 pad)
   sitting 8dp from the right edge, so the gap centre
   is nominally 60dp from that edge. SearchDots now
   MEASURES the pill centre on screen (SearchPillFrame,
   surface dims recorded like DockFrame so stale fold/
   orientation measurements are rejected) and the
   minimised capsule's rail box is twice that offset,
   so the centred bubble sits exactly on the gap —
   launcher and overlay read the same measurement, so
   crossing to an app does not move it. Expanded card's
   right edge aligns with the pill's right edge
   (measured gap centre - 52dp half-pill, nominal 8dp).
   Pure geometry in Island.kt, unit-tested.
3. Capsule pancakes on the App Library (follow-up: it
   covers the Sort button): on the Library page
   (target timing, like the search colour transition)
   the minimised capsule squashes to the same edge
   pancake as the overlay, same one-tween animation,
   uncovering Sort. Tap the pancake to summon the full
   minimised capsule; expanded and ongoing calls stay
   full; expanding then minimising, or leaving and
   returning to the Library, resets the summon so the
   Library always starts uncovered. Long-press pancake
   dismisses the capsule only. LauncherCapsule wrapper
   extracted so HomeScreen/LauncherRoot stay lean.

Play compliance (standing rule): no new permission
(aapt2 permissions diff vs v40 identical), no new
endpoint/SDK, target/compile API 36, About 0.41.0.
PLAY_COMPLIANCE.md updated; PRIVACY_POLICY.md
unchanged (still accurate).

Verified: assembleDebug + compileDebugUnitTestKotlin
BUILD SUCCESSFUL; 18/18 unit tests via JUnit directly
(incl. search-gap centring + Library pancake); dex
register scan (parsed all dexes): no Boo(k) method
over 218 registers (CategoryTile lambda 218,
HomeScreen 178, LauncherCapsule 57 — unchanged max);
aapt2 47/0.41.0, compile/target 36, HOME + SEARCH +
SafeActivity present; apksigner verify OK (v2).
NOT proven on-device: pancake blend over light apps,
capsule centre vs the real search-button gap in
bottom-dock portrait/landscape (launcher + overlay),
Library pancake uncovering Sort + summon feel.

## v42 (17 Dec 2026) — out/book-launcher-v42.apk

Barney screenshots 9056/9058/9060. versionCode
48 / 0.42.0, 24,911,420 bytes, debug-signed, installs
over v41 (package id + SEARCH action kept). SHA256
`e67fff4a8f71f0e3352cad4fdd75d2e3748001fcaba0ffd7b0a07a2fa6db7685`.

1. Library pancake on the WRONG side (9056: pancake on
   the left, Sort/search on the right) — root-caused:
   LauncherCapsule's container Box defaulted to
   TopStart and AnimatedContent wraps its content, so
   the 26dp pancake sat left while the full-width
   capsule aligned itself right. Container now anchors
   to the capsule side and AnimatedContent is
   fillMaxWidth, so both states share the same edge.
2. Capsule not centred on the search-button gap
   (9058): the pill geometry is fixed by our own
   layout (104dp pill, 8dp end padding), so the gap
   centre is deterministically 60dp from the right
   edge of the box the capsule anchors in. The v41
   measured value only added drift (recorded on a
   different surface / during fold or IME transitions,
   then trusted when dims happened to match). A
   measurement is now honoured only within 2dp of the
   layout maths; anything further out is stale.
3. Clock event line shows the calendar DATE (9060
   context: "Christmas Eve · Thu 00:00" -> "Christmas
   Eve · Thu 24 Dec 00:00"). Pure glanceEventText,
   unit-tested.
4. BBC Weather not on location (9060: UK summary) —
   rethought end to end. The v39-v41 chain had three
   silent single points of failure, any one falling
   through to the BBC home page: (a) the deprecated
   synchronous Geocoder was the ONLY town source and
   throws/returns null where its backend is absent;
   (b) a fresh cached forecast returned before BBC
   resolution ran; (c) the tap handler only consulted
   the saved id when it had no coordinates. v42:
   Geocoder first, BigDataCloud reverse-geocode
   fallback (coordinates rounded to ~1km; verified
   live from the build VM 17 Dec 2026: Poole/GB);
   town -> GeoNames id via Open-Meteo geocoding
   (verified live: Poole -> 2640101, pop. 151500),
   preferring a substantial town (>=10k) over a
   same-name hamlet whose id BBC redirects to the UK
   summary; cached forecast no longer skips
   resolution; tap always falls back to the saved id
   (v42 keys, v39 cache migrated); failures logged
   (town only) instead of silently opening home.
5. Capsule stayed too long over apps before
   pancaking: pop-up window 6s -> 3.5s, after
   minimise 3s -> 2s, leave-launcher grace 4s -> 2.5s.

Play compliance (standing rule): no new permission
(aapt2 permissions diff vs v41 identical); one new
endpoint (api.bigdatacloud.net reverse-geocode,
coordinates rounded to ~1km, only when on-device
town lookup fails) disclosed in PRIVACY_POLICY.md +
PLAY_COMPLIANCE.md in this build; target/compile
API 36, About 0.42.0.

Verified: assembleDebug + compileDebugUnitTestKotlin
BUILD SUCCESSFUL; 21/21 unit tests via JUnit directly
(LogicTest 19 incl. linger/date/hamlet-vs-town,
CategoryTest 2); dex register scan (parsed all
dexes): no Boo(k) method over 218 registers
(CategoryTile lambda 218, HomeScreen 178 —
unchanged max); aapt2 48/0.42.0, compile/target 36;
apksigner verify OK. BBC chain endpoints verified
live from the build VM (BigDataCloud Poole/GB,
Open-Meteo Poole -> 2640101).
NOT proven on-device: pancake side on the Library,
capsule centre vs the real gap, BBC landing on his
Poole forecast, shorter linger feel.

## v43 (17 Dec 2026) — out/book-launcher-v43.apk

Barney screenshots 9065/9067/9063 + follow-up (AccuWeather
allowed instead of BBC if easier). versionCode 49 / 0.43.0,
24,927,804 bytes, debug-signed, installs over v42 (package
id + SEARCH action kept). SHA256
`64998343a114fbfa94f1f3db9695cab3fdadfa491fb9d864010aaed7247cef7e`.

1. Bottom-dock capsule = exact right-dock location
   (Barney: "just place the capsule on bottom dock mode as
   you do when the dock is on the right side, exact same
   location"). The v41/v42 search-button-gap centring is
   deleted (functions, SearchPillFrame measurement in
   SearchDots): minimised bubble centres in the fixed 92dp
   rail anchored to the right edge, expanded card pads
   19dp, and capsuleTopOffsetDp has no dock-position
   branch — bottom dock gets the right-dock centred Y
   (measured dock top, else full-dock geometry) in
   launcher and overlay alike. Left dock still mirrors.
2. Pancake animation repeated 2x — investigated, three
   stacked causes, all removed so ONE animation plays
   once: (a) SideIsland's animateContentSize nested inside
   the AnimatedContent SizeTransform (two size animations
   fighting/sequencing) — animateContentSize deleted;
   (b) SideIsland replayed its appearing scale/fade when
   recomposed after the pancake (Library + overlay
   summon/new-while-pancaked), on top of the pancake
   transition — appear is now suppressed whenever the
   pancake transition is the animation (LauncherCapsule
   suppressAppear, overlay suppressAppear, summon/post
   clear overlayAppearAnimated); (c) pager target flips
   could toggle libraryForeground back/forth during a
   swipe, replaying the Library transition —
   LauncherCapsule coalesces flips inside one 350ms
   animation window, only the settled state plays. The
   Library pancake animation itself plays (outer
   AnimatedContent, unchanged timing).
3. Timing (Barney): 2s full capsule ONLY when it opens
   while already over another app (new pop-up / pancake
   summon / after minimise there: OVERLAY_SHOW_MS and
   AFTER_MINIMISE both 2000). Posted/minimised on the
   launcher it gets no overlay window, and if the capsule
   was already live and an app opens it pancakes
   IMMEDIATELY (OVERLAY_LEAVE_LAUNCHER_MS = 0; onPause
   zeroes the window; overlay service shows full for one
   70ms beat so the single squash plays over the app
   transition, then rests as the pancake). Expanded and
   ongoing calls still stay full.
4. Weather tap redone from scratch (WeatherLink.kt; the
   whole BBC chain deleted from Glance.kt). Every BBC
   attempt depended on coords -> town -> lookup API ->
   GeoNames/BBC id -> page, any silent failure landing on
   the UK summary. Now one deterministic step from the
   coarse coordinates already fetched: UK = Met Office
   forecast by geohash (weather.metoffice.gov.uk/
   forecast/<geohash8>; verified live from the build VM:
   Poole gcn8dbsp redirects to the Poole forecast),
   elsewhere = AccuWeather search-locations by rounded
   coordinates (app-link first if installed). Coordinates
   rounded before leaving the phone (geohash of 3dp /
   2dp ~1km), only in the tapped link. Diagnostic:
   every tap logs town/provider/link id (BooKWeather)
   and Settings -> Home -> Weather shows "Last tap
   resolved: <town> · <provider> · <id>"; town is
   best-effort decoration, never gates the link.

Play compliance (standing rule): no new permission
(aapt2 permissions diff vs v42 identical); two endpoints
REMOVED (geocoding-api.open-meteo.com,
api.bigdatacloud.net); weather links built on-device,
disclosed in PRIVACY_POLICY.md + PLAY_COMPLIANCE.md in
this build; target/compile API 36, About 0.43.0.

Verified: assembleDebug + compileDebugUnitTestKotlin
BUILD SUCCESSFUL; 19/19 unit tests via JUnit directly
(LogicTest 17 incl. geohash/weather-link/timing/rail,
CategoryTest 2); dex register scan (parsed all dexes):
no Boo(k) method over 218 registers (CategoryTile lambda
218, HomeScreen 178 — unchanged); aapt2 49/0.43.0,
compile/target 36, HOME + SEARCH + SafeActivity present;
apksigner verify OK (v2). Met Office geohash redirect
verified live from the build VM; AccuWeather search URL
format from published sources (site bot-walls the VM).
NOT proven on-device: bottom-dock capsule vs right-dock
position, single pancake animation on Library/overlay,
immediate pancake on app-open, 2s overlay pop-up,
weather tap landing on his Poole forecast + Settings
diagnostic line.

## v44 (18 Dec 2026) — out/book-launcher-v44.apk

Barney video: capsule full on launcher, app opens ->
pancake top right, then capsule reappears full briefly
-> pancake again; return to launcher full. Plus:
animation needed on the App Library transition.
versionCode 50 / 0.44.0, 24,927,804 bytes,
debug-signed, installs over v43 (package id + SEARCH
action kept). SHA256
`163cd2559e04890a3fb4ecf2effa63b7ef6eaf201f8f926f4e92d79b8002b849`.

1. Crossing repeat fixed. v43 showed the full overlay
   capsule for one 70ms beat on leaving so the squash
   played over the app transition; a brief foreground
   flip or a notification repost landing as "new"
   during the app launch could then re-trigger the
   full capsule after the pancake (his video). Now
   leaving pancakes IMMEDIATELY and only (no beat),
   and a 2.5s crossing guard
   (overlayReFullSuppressed, unit-tested) stops any
   computed full phase un-pancaking the overlay in
   that window. User summon (tap pancake, sets phase
   directly), expanded and ongoing calls exempt;
   genuine pop-ups after the window show for 2s as
   before.
2. Library transition animation. v42 gave the
   LauncherCapsule AnimatedContent the full width, so
   its size never changed between capsule (92dp rail
   centred in a full-width box) and pancake (26dp at
   the edge) — the SizeTransform had nothing to
   animate and it snapped. AnimatedContent now wraps
   content anchored to the capsule edge and
   SideIsland is width-capped to the rail minimised
   (380dp expanded), so the container really
   animates 92dp -> 26dp: visible squash into the
   edge on entering the Library, spring back out on
   leaving/summon. One tween, no springs (v40 rule).

Play compliance (standing rule): UI/animation only.
No new permission (aapt2 permissions diff vs v43
identical), no new endpoint/SDK, target/compile
API 36, About 0.44.0; PLAY_COMPLIANCE.md updated,
privacy policy unchanged and still accurate.

Verified: assembleDebug + compileDebugUnitTestKotlin
BUILD SUCCESSFUL; 20/20 unit tests via JUnit directly
(LogicTest 18 incl. crossing guard, CategoryTest 2);
dex register scan (parsed all dexes): no Boo(k)
method over 218 registers (CategoryTile lambda 218,
HomeScreen 178 — unchanged); aapt2 50/0.44.0,
compile/target 36, Boo(k) Launcher/Search labels;
apksigner verify OK (v2).
NOT proven on-device: single pancake on app-open
with no full repeat, Library squash/spring
animation feel, expanded/minimise morph with the
new width cap.

## v45 (18 Dec 2026) — out/book-launcher-v45.apk

Barney video: entering the App Library the capsule
appeared over Sort then pancaked with no visible
animation; double animation clearly — fix it
everywhere, not just the Library. Plus: clock tap
opens the clock app, display closest alarm if set.
versionCode 51 / 0.45.0, debug-signed, installs over
v44 (package id + SEARCH action kept). SHA256
`f75d48d17e59532b322d084ccff3ee7b15ba2db5cb9752ddc8c767db6b8fc78e`.

1. ONE capsule<->pancake animation everywhere.
   CapsulePancakeTransition (IslandOverlay.kt) is now
   shared by the in-launcher capsule and the overlay:
   a single Animatable progress interpolates width,
   height, scaleX and alpha for both layers (both stay
   composed), so there is no AnimatedContent
   crossfade+SizeTransform stacked with SideIsland's
   appearing animation. A mid-flight state flip
   retargets the same Animatable from its current
   value — it cannot restart or play twice. Expanded
   snaps progress to 0 so the inner expand/minimise
   morph is the only motion then; the return-to-
   launcher summon scale no longer stacks on the
   Library squash. No springs (v40 rule).
2. Library timing: the v43 350ms coalescing delay
   (which held the full capsule over Sort, then
   snapped) is deleted. The pancake target drives the
   squash immediately when the Library is targeted,
   so Sort is uncovered as the Library arrives and
   the squash is visible entering it.
3. Clock tap opens the clock app (Samsung/Google/
   AOSP launch intent, ACTION_SHOW_ALARMS fallback;
   home clock only, not previews; long-press still
   clock settings). Closest alarm displayed under
   the clock whenever one is set (nextAlarmClock,
   v13 genuine-clock-app phantom guard kept, no
   within-a-week cap), refreshed every minute,
   independent of the at-a-glance toggle; tapping
   the alarm line also opens the clock app.

Play compliance (standing rule): UI/animation/clock
only. No new permission (aapt2 permissions diff vs
v44 identical), no new endpoint/SDK, target/compile
API 36, About 0.45.0; PLAY_COMPLIANCE.md updated,
privacy policy unchanged and still accurate.

Verified: assembleDebug + compileDebugUnitTestKotlin
BUILD SUCCESSFUL; 21/21 unit tests via JUnit directly
(LogicTest 19 incl. alarm line, CategoryTest 2);
dex register scan: no Boo(k) method over 218
registers (CategoryTile lambda 218, unchanged);
aapt2 51/0.45.0, compile/target 36; apksigner
verify OK.
NOT proven on-device: single visible squash entering
the Library with Sort uncovered, no double animation
on overlay/Library/summon crossings, clock tap
landing in his clock app, closest-alarm line.

## v46 (18 Dec 2026) — out/book-launcher-v46.apk

Barney video: capsule animation works properly in the
App Library but glitches in other apps; retract after
2s even in the Library after opening, and after opening
over other apps; grid size settings flexible instead of
presets, available in page edit.
versionCode 52 / 0.46.0, 24,960,572 bytes, debug-signed,
installs over v45 (package id + SEARCH action kept).
SHA256
`c6f7f483e4309efda6fa56e4e1c3a9051b8d500c4e9f59ecef88544064ffb699`.

1. Overlay glitch root-caused — why Library was smooth
   and other apps were not: in the launcher the parent
   Box right-aligns the shrinking transition Box; in
   the overlay it sat top-start inside a wider fixed
   window, then the window shrank right-anchored, so
   the pancake jumped sideways at the end (and the
   window resized at both ends of the animation).
   Now the transition is edge-anchored inside a FIXED
   92x60dp window shared by minimised/pancake/hidden
   (hidden = FLAG_NOT_TOUCHABLE, never blocks the app);
   only expanding grows the window.
2. Retract exactly 2s after opening everywhere: overlay
   schedules the refresh at the deadline (was up to
   400ms late on the tick) for new pop-ups, pancake
   summon and minimise over other apps; on the Library,
   a summoned capsule — or one minimised after being
   expanded there — retracts to the pancake after 2s.
   Expanded and ongoing calls stay full.
3. Flexible grid size: column (3-10) and row (3-9)
   sliders replace the presets in Settings (canonical
   layout). Each independent layout (bottom dock,
   full-inner landscape/portrait) keeps its own stored
   size, defaulting to the old fixed grids, adjustable
   from the new Grid button/panel in page edit, which
   edits whichever layout is on screen with live reflow.

Play compliance (standing rule): UI/animation/settings
only. No new permission (aapt2 permissions diff vs v45
identical), no new endpoint/SDK, target/compile API 36,
About 0.46.0; PLAY_COMPLIANCE.md updated, privacy policy
unchanged and still accurate.

Verified: assembleDebug + compileDebugUnitTestKotlin
BUILD SUCCESSFUL; 21/21 unit tests via JUnit directly
(incl. flexible per-system grids); dex register scan:
no Boo(k) method over 218 registers (CategoryTile
lambda 218, unchanged ceiling); aapt2 52/0.46.0,
compile/target 36; apksigner verify OK (v2).
NOT proven on-device: overlay squash smoothness over
other apps, exact 2s retraction feel in Library/overlay,
grid sliders/panel feel and live reflow per layout.

## v47 (18 Dec 2026) — out/book-launcher-v47.apk

Barney: Pixel 10 Pro Fold (girlfriend's, Boo(k) Darker)
screenshots 9096/9097 + three videos — orientation
inverted on the inner screen, widget placed over the
clock, widget editor clunky/fighting gestures, search
bars not full length / disappearing, button colours off
versus the normal dark scheme. Fix all, keep the Z Fold 8
working, audit the media for other glitches.
versionCode 53 / 0.47.0, 27,761,012 bytes, debug-signed,
installs over v46 (package id + SEARCH action kept).
SHA256
`5ab410ab05a60fd36380854ee7ec2c8f3ed084dc1fa2c8bcb203aaa24d200978`.

1. Orientation root cause: the Pixel inner display is
   near-square and slightly TALLER than wide in natural
   book posture, so Android reports portrait there and
   landscape when rotated sideways — exactly inverted
   versus the Z Fold (wider than tall naturally). Book
   posture is now read from display rotation (natural =
   hinge vertical = book spread + side dock; rotated =
   single pages + bottom dock) on genuine foldables
   only (hinge sensor / foldable model), in the launcher
   and the capsule overlay. Z Fold unchanged: natural
   was already landscape. Tablets/slabs/multi-window
   keep the configuration reading. Pure helper
   effectiveInnerLandscape, unit-tested for both phones.
2. Widget over clock: unplaced items rendered at 0,0
   (coerced from -1) when placement failed; clock
   footprint was one row without weather/glance but the
   v45 alarm line can spill past it; resize was
   unvalidated; auto-arrange fell back to 0,0; a
   displaced occupant on a full page stayed stacked.
   Now: clock always reserves two rows; unplaced items
   are not drawn; ensurePlaced clamps size to the grid
   and overflows to the next page with space, adding a
   new page if needed; pin/drop/move/resize/auto-arrange
   all overflow to a new page instead of overlapping
   (eight-page cap: item stays unplaced/invisible or
   keeps its old size, never overlaps); new widgets are
   sized from the provider's target cells, not always
   4x2.
3. Widget editor: handle/body drag used local position,
   which moves with the resizing/moving widget and fed
   back into the gesture — the fighting in the videos.
   Drag now accumulates positionChange; handles are
   bigger; preview width is exact cells (the old
   container fraction drew the wrong width for any
   widget not spanning the grid). Tailored size list in
   the edit bar: tappable size chips from the provider's
   target/min/max/resize-mode, clamped to grid and rows
   below the clock (widgetSizeOptions, unit-tested);
   tapping commits through the validated resize. Edit
   bar raised clear of the bottom dock/search pill.
4. Search: 680dp portrait cap removed — global/device/
   Google bars full length on every surface (Pixel bar
   started well in from the left, screenshot 9096);
   placeholder clipping fixed (padding/line height).
   Library search disappearing above the Pixel keyboard
   (9097): IME padding now covers whatever part of the
   keyboard the window did not shrink for (adjustResize,
   edge-to-edge and partial-shrink split keyboard;
   librarySearchBottomPadDp, unit-tested), using the IME
   animation target too, with a stronger bar border.
   Widget picker dialog is full width (was narrow/off to
   one side on Pixel inner, search bar included).
5. Button colours uniform: DuoChip no longer uses the
   per-label rainbow tint or the ai gradient — every
   chip is theme chipBg+border unselected,
   chipSelectedBg/Fg selected, matching the normal dark
   scheme in Darker too. Google mode chip tint removed;
   Library search dot matches the Sort/chip colour.
   Purple stays only on Boo(k) Search + Suggested.
6. Other glitches from the media: capsule sat over the
   search card (9096) — it now pancakes while global or
   Library search is open, like the Library; search-dot
   glyph was white-on-white in Darker (accent is white)
   — glyph contrast now follows dot luminance; widget
   added toast shortened (was truncated).

Play compliance (standing rule): UI/layout only. No new
permission (aapt2 permissions diff vs v46 identical), no
new endpoint/SDK, target/compile API 36, About 0.47.0;
PLAY_COMPLIANCE.md updated, privacy policy unchanged and
still accurate.

Verified: assembleDebug + compileDebugUnitTestKotlin
BUILD SUCCESSFUL; 22/22 unit tests via JUnit directly
(incl. Pixel/Z Fold posture, widget size list, search
width/IME maths); dex register scan across all dexes:
no Boo(k) method over 218 registers (CategoryTile
lambda 218, unchanged ceiling; HomeScreen 180); aapt2
53/0.47.0, compile/target 36; apksigner verify OK.
NOT proven on-device: Pixel book posture/dock/search/
widget behaviour needs the Pixel test; Z Fold needs
Barney's quick confirmation that nothing moved.

## v48 (18 Dec 2026) — out/book-launcher-v48.apk

Barney: "Put the colours back from v46 on buttons,
uniformity I meant through out the colour schemes, also
have you seen that the page edit overlapped the icon grid
on the pixel? Make the widgets only editable in page edit
mode, in that mode ignore the widget click so it doesn't
accidentally open the corresponding app. When widget or
icon had to be added to next page, jump to that page.
When icon being dragged in app library jump to the
nearest page with it. App library categories should be in
general drag and drop ready without trigger reorder in
sort menu and therefore that reorder button is not needed
there anymore. Manual should be renamed custom"
versionCode 54 / 0.48.0, 24,993,344 bytes, debug-signed,
installs over v47 (package id + SEARCH action kept).
225f9e14d602d0629d796df92a2620f10fdd474f208ca0d023f5fcebe21960b9256 `225f9e14d602d0629d796df92a2620f10fdd474f208ca0d023f5fcebe21960b9`.

1. Button colours: v46 per-label tinted chips and the
   AI/accent gradient are back (DuoChip, Google mode
   chip blue tint, page-edit icon buttons, widget size
   chips, Library search dot = Sort tint). The same
   tint/alpha/border/white text in EVERY colour scheme
   — no theme branch — so Darker and normal dark match;
   v47's flat theme chips are gone. Purple stays only
   on Boo(k) Search + Suggested markers.
2. Page-edit overlap on Pixel: the top edit bar added
   statusBarsPadding on top of the home root's, pushing
   it down over the edit frame/grid (worst with the
   Pixel's taller status area). Removed; edit bars are
   a fixed 64dp, icon buttons fixed 58dp with no font
   padding, frame reserves match (82 top; 92 side-dock /
   186 bottom-dock bottom), grid panel clears the bar.
3. Widgets editable only in page edit: long-press
   outside page edit now only enters page edit (release
   eaten so it cannot click through); inside page edit
   a tap/long-press overlay eats widget clicks — they
   never open the widget's app — and opens widget
   editing instead. Leaving page edit closes widget
   editing and clears the interaction guard.
4. Added to next page -> jump there: overflow placement
   (pin/drop displaced occupant, add-apps, add-widget,
   resize, move, auto-arrange, ensurePlaced) signals
   source->target; the home screen jumps when the
   source page is visible (never for startup migration
   or background neighbouring-page tidy).
5. Library icon drag jumps to the nearest page: the
   last user page (adjacent to the Library), at 35% of
   screen width, instead of the page the user came from.
6. Categories drag-and-drop generally: Reorder button
   and mode removed. Long-press a category name or its
   mini-cluster and drag to reorder any time; app icons
   still drag apps and taps still open. Dragging
   switches category order to Custom automatically.
   "Manual" renamed "Custom" (stored id unchanged).
   About version corrected to 0.48.0 (v47 still said
   0.46.0 in About).

Play compliance (standing rule): UI/gesture only. No new
permission (aapt2 permissions diff vs v47 identical), no
new endpoint/SDK, target/compile API 36, About 0.48.0;
PLAY_COMPLIANCE.md updated, privacy policy unchanged and
still accurate.

Verified: assembleDebug + compileDebugUnitTestKotlin
BUILD SUCCESSFUL; 25/25 unit tests via JUnit directly
(incl. nearest-page, overflow-jump and category-target
logic); dex register scan across all dexes: no Boo(k) method over 218 registers (CategoryTile lambda 218, unchanged ceiling; HomeScreen 180);
aapt2 54/0.48.0, compile/target 36; apksigner verify OK.
NOT proven on-device: Pixel page-edit frame, widget
edit gating/click-ignore, overflow jump, Library drag
nearest page, category long-press drag, and button
colours in Darker vs normal dark need the Pixel + Z
Fold tests.

## v49 (18 Dec 2026) — out/book-launcher-v49.apk

Barney video: "Widget edit completely broken I can't
trigger editing whatsoever but always accidentally
opening the app. Page edit toolbars are almost out of
bounds, top one is covered by statusbar." Follow-up:
bottom toolbar too low.
versionCode 55 / 0.49.0, 25,009,724 bytes, debug-signed,
installs over v48 (package id + SEARCH action kept).
SHA256
`13c49dcd1564a55e274bb81e1580589f5faaba330df1cc216ec43230401f4615`.

1. Widget edit root cause: v48's page-edit overlay used
   detectTapGestures, which does not consume the DOWN
   event. The AppWidgetHostView is an interop
   AndroidView — its RemoteViews children receive the
   native touch stream regardless of a Compose sibling
   consuming only the UP, so the widget click opened
   its app every time. Fix is two locks: (a) new
   BookWidgetHost/BookWidgetHostView (WidgetHost.kt)
   intercepts natively — in page-edit/resize mode
   onInterceptTouchEvent returns true on DOWN so
   RemoteViews children never see the stream; outside
   page edit a 450ms long-press timer in the host view
   enters page edit and intercepts the release, so the
   child gets ACTION_CANCEL instead of a click (normal
   taps still open the app). (b) The page-edit overlay
   is now a manual Initial-pass detector consuming
   every change, tap or long-press opens widget
   editing, with a visible accent border + "Edit" pill
   so the affordance is obvious. The old Compose
   long-press observer is only the loading-placeholder
   fallback now (the host owns it when loaded).
2. Toolbars in bounds: HomeEditToolbars is a SIBLING of
   the home root Box, not a child, so it never
   inherited the root's status/nav padding — v48
   removed its own padding on that wrong assumption,
   putting the top bar under the status bar and the
   bottom bar on the nav gesture area. The toolbar
   layer now applies statusBarsPadding +
   navigationBarsPadding once; top bar 10dp below the
   status inset, bottom bar raised to 14dp above the
   nav inset (side dock; bottom-dock reserve kept),
   10dp side margins, grid panel and edit-frame
   reserves re-matched (editTop 86).

Play compliance (standing rule): UI/gesture only. No
new permission (aapt2 permissions diff vs v48
identical), no new endpoint/SDK, target/compile API
36, About 0.49.0; PLAY_COMPLIANCE.md updated, privacy
policy unchanged and still accurate.

Verified: assembleDebug + compileDebugUnitTestKotlin
BUILD SUCCESSFUL; 25/25 unit tests via JUnit directly;
dex register scan across all dexes: no Boo(k) method
over 218 registers (CategoryTile lambda 218, unchanged
ceiling; HomeScreen 180, WidgetView 154); aapt2
55/0.49.0, compile/target 36, HOME + Boo(k) Search +
SafeActivity present; apksigner verify OK (v2).
NOT proven on-device: widget tap/long-press editing in
page edit without opening the app, long-press outside
page edit entering edit without click-through, and
toolbar bounds on Z Fold + Pixel need Barney's test.

## v50 (18 Dec 2026) — out/book-launcher-v50.apk

Barney video: widget Edit pill tap did nothing; App
Library category drag/custom reorder did not work.
versionCode 56 / 0.50.0, 25,009,724 bytes, debug-signed,
installs over v49 (package id + SEARCH action kept).
SHA256
`4f7c334a7a7277a5702084db5fc01470fbc75d35d8c0c5cbc9169548a908f4fe`.

1. Widget Edit root cause: openWidgetEdit() called
   onResizeMode, which HomePages wired to
   onPageEditChange(false). Since v48 widget editing lives
   INSIDE page edit, exiting page edit triggered
   LaunchedEffect(editMode) to close widget editing
   immediately — tap appeared to do nothing. The four
   HomePages callbacks are now no-ops (page edit stays on
   while the widget edit bar/handles show; Done returns to
   page edit, leaving page edit still closes widget edit).
2. Category drag root cause: v48's hand-rolled
   Initial-pass full-tile overlay never consumed DOWN and
   raced grid/pager/tile detectors. Replaced with two
   shaped drag zones (mini-cluster quadrant + category
   name strip) using detectDragGesturesAfterLongPress —
   the same proven pattern as app-icon drag in the tile —
   plus detectTapGestures so taps still open the category.
   App icons still drag apps; dragging switches order to
   Custom; reorder maths/persistence unchanged.

Play compliance (standing rule): UI/gesture only. No new
permission (aapt2 permissions diff vs v49 identical), no
new endpoint/SDK, target/compile API 36, About 0.50.0;
PLAY_COMPLIANCE.md updated, privacy policy unchanged and
still accurate.

Verified: assembleDebug + compileDebugUnitTestKotlin
BUILD SUCCESSFUL; 25/25 unit tests via JUnit directly;
dex register scan across all dexes: no Boo(k) method
over 218 registers (CategoryTile lambda 218 unchanged
ceiling, HomeScreen 180, WidgetView 154); aapt2
56/0.50.0, compile/target 36; apksigner verify OK (v2).
NOT proven on-device: Edit pill opening widget editing
and category long-press drag reorder need Barney's test.

## v51 (18 Dec 2026) — out/book-launcher-v51.apk

Barney: "Page edit done button unresponsive. Widget
edit works but I don't see the point to keep the drag
lines and drag dot if they are disabled anymore because
we went with presets. On discovery have the news +
entertainment as default."
versionCode 57 / 0.51.0, 24,993,340 bytes, debug-signed,
installs over v50 (package id + SEARCH action kept).
SHA256
`b21f193524456abd90a3811e6b984781227a049a40cd28a9cd5ab643b1e876d9`.

1. Done unresponsive root cause: the capsule overlay
   window starts HIDDEN (phase 0) but was created
   touchable, and refresh() only called setPhase() on a
   phase CHANGE. A service that started while the
   launcher was foreground stayed phase 0 forever, so an
   invisible touchable 92x60dp window sat at the
   top-right exactly over the page-edit Done button,
   eating its taps. The window now starts
   FLAG_NOT_TOUCHABLE, refresh() always calls setPhase(),
   and setPhase() re-syncs touch flags/size even when
   the phase is unchanged (window only touched when
   something actually differs).
2. Widget drag lines/dot removed: edge/corner drag
   handles and the snap-grid lines are gone; size is set
   from the preset size chips in the widget edit bar.
   Dragging the widget body still moves it.
3. Discover defaults to News + Entertainment
   ("combined") for fresh installs / never-chosen
   installs (defaultLeftPageMode, unit-tested). A stored
   choice always wins; an explicitly stored old "off"
   stays off; "social" still migrates to
   "entertainment". Wizard copy updated.

Play compliance (standing rule): UI/defaults only. No
new permission (aapt2 permissions diff vs v50
identical), no new endpoint/SDK, target/compile API 36,
About 0.51.0; PLAY_COMPLIANCE.md updated, privacy
policy unchanged and still accurate.

Verified: assembleDebug + compileDebugUnitTestKotlin
BUILD SUCCESSFUL; 26/26 unit tests via JUnit directly
(incl. new Discover-default test); dex register scan
across all dexes: no Boo(k) method over 218 registers
(CategoryTile lambda 218 unchanged ceiling); aapt2
57/0.51.0, compile/target 36, HOME + Boo(k) Search +
SafeActivity present; apksigner verify OK (v2).
NOT proven on-device: Done tap in page edit (incl.
after widget editing), widget edit bar without handles,
and Discover default on a clean install need Barney's
test.

## v52 (18 Dec 2026) — out/book-launcher-v52.apk

Barney (video): "Widget edit works on home page but not
on page 2." Tapping the page-2 widget's Edit pill exited
page edit entirely instead of opening widget editing.
versionCode 58 / 0.52.0, 24,993,344 bytes, debug-signed,
installs over v51 (package id + SEARCH action kept).
SHA256
`b044e3eb5c36111cc577ff78a1566ab71bbfe78e510671844dcec44c84d16bbb`.

Root cause: coordinate-space mismatch in the
tap-outside-grid-to-exit-page-edit observer
(homeEditTapOutside). Its tap positions are LOCAL to the
status/nav-padded home box, but DropZones grid bounds are
ROOT coordinates (positionInRoot). Comparing them directly
shifted every tap up by the status-bar height. The page-2
widget sits in the top row, so its Edit pill read as
above/outside the grid and the same tap that should open
widget editing closed page edit (which closes widget
editing). The home-page widget sits lower, still inside
the shifted bounds, so it worked there — page index was
a red herring; row height was the difference.

Fix: the observer records its own root offset
(onGloballyPositioned) and converts taps to root
coordinates before comparing (editTapInsideGrid,
unit-tested with the top-row/status-offset case). It now
also accepts ANY composed page grid containing the tap
(currentUserPage can lag a pager swipe; book mode shows
two grids; an off-screen page's bounds never contain an
on-screen tap), and never exits while widget editing is
active.

Play compliance (standing rule): UI/gesture only. No new
permission (aapt2 permissions diff vs v51 identical),
no new endpoint/SDK, target/compile API 36, About
0.52.0; PLAY_COMPLIANCE.md updated, privacy policy
unchanged and still accurate.

Verified: assembleDebug + compileDebugUnitTestKotlin
BUILD SUCCESSFUL; 27/27 unit tests via JUnit directly
(incl. new editTapInsideGrid top-row test); dex register
scan across all dexes: no Boo(k) method over 218
registers (CategoryTile lambda 218 unchanged ceiling,
HomeScreen 179); aapt2 58/0.52.0, compile/target 36,
HOME + Boo(k) Search + SafeActivity present; apksigner
verify OK (v2).
NOT proven on-device: page-2 top-row widget Edit pill
opening widget editing, and tap-outside-grid still
exiting page edit, need Barney's test.

## v53 (18 Dec 2026) — out/book-launcher-v53.apk

Barney (screenshot 9111, widget size chips row sharp-cut
at the right edge): "All scolls like this should fade
before gets out of bounds, obviously the beginning of
the list should not be faded until it scolls out of
bounds."
versionCode 59 / 0.53.0, 25,009,724 bytes, debug-signed,
installs over v52 (package id + SEARCH action kept).
SHA256
`552161f6186698471e69452cfccb8f9308125f3137e664acd62ec0e66effc609`.

New shared ScrollFade.kt replaces the old boolean
scrollEdgeFade helpers. Fade strength ramps with the
distance scrolled past each edge (edgeFadeStrength,
unit-tested): zero at the beginning/end, full once past
the fade width — so the first item is never faded until
it has scrolled out of bounds, and the last item stops
fading once fully in. Distances are read in the draw
pass (scroll invalidates drawing only, no recomposition)
and no offscreen layer is used while both strengths are
zero. ScrollState end distance is 0 before first layout
(maxValue = Int.MAX_VALUE) and whenever content fits.

Audit — every scroll container now fades:
- Horizontal chip rows: widget size presets (9111),
  pin/move page rows, Library sort rows, search recent/
  categories/settings rows, ChoiceRow (all Settings
  option rows), hidden-apps actions row.
- Vertical columns: setup wizard, app info, search
  results, Settings list + detail pane, hidden-apps
  unlock.
- Lazy lists/grids: Discover news + entertainment
  (72dp bottom fade kept), App Library categories,
  opened category/search AppGrid, folder grid, widget
  picker, app picker, hidden apps, Discover interests.
- Discover WebView (web sources): top fade ramps with
  scrollY, bottom fade while canScrollVertically(1).
Not faded, deliberately: home HorizontalPager / book
strip (page transitions, not lists — edge fades would
break page sliding) and single-line text fields.

Play compliance (standing rule): UI only. No new
permission (aapt2 diff vs v52 identical), no new
endpoint/SDK, target/compile API 36, About 0.53.0;
PLAY_COMPLIANCE.md updated, privacy policy unchanged
and still accurate.

Verified: assembleDebug + compileDebugUnitTestKotlin
BUILD SUCCESSFUL; 28/28 unit tests via JUnit directly
(incl. new edgeFadeStrength test); dex register scan
across all dexes — no Boo(k) method over 218 registers
(CategoryTile lambda 218 unchanged ceiling); aapt2
59/0.53.0, compile/target 36, HOME + Boo(k) Search +
SafeActivity present; apksigner verify OK (v2).
NOT proven on-device: fade feel on the widget size
chips row and across lists on Z Fold + Pixel needs
Barney's test.

## v54 (18 Dec 2026) — out/book-launcher-v54.apk

Barney (screenshot 9150, page edit outer screen, Clock
4x2 + Gallery minus badge): (1) "If there is only one
capsule left it can not be cancelled." (2) "I would like
to be able to move the widgets in the grid like I do
with the apps." (3) "Add icon options to use material
you icons as well as a menu to set the material you
colours schemes and if you can then a let them use
third party icon packs." (4) "off center issue with the
minus buttons in page edit." Plus: "material you
notification dot colour please".
versionCode 60 / 0.54.0, 25,091,784 bytes, debug-signed.
SHA256
`806c43e984570e2102fb2e0e272b83cf2c19040f55f8631c2b00cb6b6766f6c9`.

SIGNING WARNING: the debug certificate differs from
v53 (b0421d87... vs v53 c878e770...; it also rotated
v49->v50). The previous debug keystore was not in the
workspace/environment, so this build generated a new
one; v54 will NOT install over v53 (signature
mismatch) — uninstall first (launcher data/default
home reset) unless the old key is recovered. The key
is now persisted at signing/debug.keystore and wired
in app/build.gradle.kts so it stays stable from v54.

1. Capsule cancel ROOT CAUSE: capsuleSwipe's
pointerInput captured its lambdas from the composition
that created it; the minimised bubble's dismiss closed
over the FIRST event, so after dismissing down to one
capsule every swipe re-dismissed the already-gone
event. Detector now keyed on the event key. Also:
expanded card gets an explicit cancel (x) button, and
swiping up past the last card cancels it (single card:
first swipe up). Capsule-only dismissal, notification
stays in shade. Cancelling the last clears pancake/
pop-up window/pending return so no touch-eating
overlay remains.
2. Widget drag like apps: page-edit long-press +
drag moves hosted widgets with the exact landing span
lit on the page (accent lands, red blocked -> returns
to origin, never disappears/duplicates); sideways
past the edge moves page as before; tap/Edit pill and
size presets unchanged; resize-mode body drag uses the
same exact landing. The built-in Clock is now a
movable full-width 2-row block (page + row persisted,
default page 1 top as before), dragged the same way.
3. Icon options (Settings -> Appearance, wizard
refreshed, all opt-in, defaults unchanged): Original /
Material You themed icons (monochrome layer tinted
with the chosen palette; apps without one keep their
original icon, said in Settings) / third-party icon
packs (ADW/GO/Nova intent discovery, appfilter.xml
component->drawable + scale/iconback/iconupon/
iconmask, original fallback, parsed once/cached,
malformed packs fall back). Applied at icon load, so
home/dock/folders/Library/search/ghost all match.
Material You colour-scheme menu: System (wallpaper)
or seed palettes (Indigo/Teal/Purple/Pink/Blue/Green/
Orange/Red/Mono) + Follow system/Light/Dark; drives
themed icons, the Material You dot, and launcher
surfaces when Colour scheme = Material You. v46
button-colour uniformity untouched.
4. Minus badges: Text glyph replaced with a drawn,
geometrically centred minus in a shared RemoveBadge
(apps + folders; 28dp touch target, same 22dp circle
and corner overlap).
+ Notification dots: new Material You dot style;
choosing Material You icons switches dots to it
(changeable). Still non-silent shade notifications
only.

Play compliance (standing rule): no new permission
(aapt2 permissions diff vs v53 identical; icon-pack
discovery uses existing QUERY_ALL_PACKAGES launcher
declaration + minimal <queries> theme intents), no
new endpoint/SDK, target/compile API 36, About
0.54.0; PLAY_COMPLIANCE.md + PRIVACY_POLICY.md
updated, wizard refreshed.

Verified: clean assembleDebug +
compileDebugUnitTestKotlin BUILD SUCCESSFUL; 32/32
unit tests via JUnit directly (incl. new widget span,
appfilter parsing, Material You tones/mode, last-
capsule cancel); dex register scan across all dexes:
no Boo(k) method over 218 registers (CategoryTile
lambda and UserPageContent lambda tied at 218);
aapt2 60/0.54.0, compile/target 36, HOME + Boo(k)
Search + SafeActivity present; apksigner verify OK
(v2), cert differs from v53 (see warning above).
NOT proven on-device: everything visual/touch —
capsule cancel paths, widget/clock drag feel and
landing highlight, themed icons, a real icon pack,
palette/dot colours, minus centring — on Z Fold +
Pixel needs Barney's test.

## v55 (0.55.0, versionCode 61)
`out/book-launcher-v55.apk`, 37,917,184 bytes,
SHA256 e6665e2d4e9cc3bba2be17eaa1d9d9027d0c70554e6529e4b690e4be4aaf9257.
Installs over v54 (same pinned signing key, cert
b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc).
Root causes fixed: widget drag (450ms hold expectation +
local-coordinate delta collapse -> direct drag, root
coordinates), page edit on swipe (page travels with finger
so child long-press saw a stationary touch -> page-swipe
guard + suppression tail; detector keys no longer restart
mid-swipe), doubled transition text (transparent pages
overdrawing -> clipped to page half), tiny Material You
glyphs (safe-zone inset applied twice -> 112% clipped).
Icon scope Home pages only / Whole launcher. Material3
1.4.0 (BOM 2025.09.01, Kotlin 2.2.20); Expressive theme
API is internal in stable 1.4.0, so expressive shapes/
type/springs are manual tokens. Liquid Glass Light/Dark/
follow-system (window blur + translucent specular
surfaces, no true per-surface refraction). Hidden apps
back returns to App Library. Settings reworked into
nested submenus with deep-link paths and stripped
explanatory text:
Appearance > Theme & Liquid Glass / Icons /
Notification dots / Wallpaper; Home screen > Layout &
pages / Clock & glance / Dock; App Library > Hidden
apps / Categories & sorting; Discover > Left page /
Countries & sources / Interests & feed source; Live
Capsule > Pop-ups / Over other apps / Access & test;
Gestures & haptics > Gestures / Haptic feedback;
Search & assistant > Boo(k) Search / AI assistant;
Privacy & learning > Learning & interests / Your data;
About & access > Default home app / Permissions &
access / Buy the dev a coffee / Setup wizard / Version.
Buy the dev a coffee: Play Billing 9.2.1, consumables
coffee_1/coffee_3/coffee_5/coffee_10, custom whole
pounds as a combination of fixed products; honest
unavailable state until Play Console products exist.
Wizard refreshed (icon scope, Liquid Glass, new names).
36 unit tests pass (manual JUnit run; Gradle test worker
NPEs in this environment). Dex scan max 230 registers.

## v56 (0.56.0, versionCode 62)
`out/book-launcher-v56.apk`, 31,026,851 bytes,
SHA256 e5a7b0f53cb37d612b54921339d54196f8b1f1ac980b0d6654682657d0d60744.
Installs over v55 (same pinned signing key, cert
b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc,
verified identical by apksigner). Permissions identical
to v55 (aapt2 diff empty). Barney's v55 verdict: features
all working; three changes requested.

Frosted Glass replaces Liquid Glass (he disliked the
glossy look): matte diffuse wash, fine low-contrast
border, no specular sheen, more opaque/desaturated
surfaces for contrast over bright/dark wallpapers, same
window-blur fallback. Scheme ids unchanged
(glass/glasslight/glassdark) so a v55 Liquid selection
carries over as the matching Frosted variant. Settings
menu point is now just Appearance > Theme; wizard,
search keywords and deep-link labels updated.

Theme chooser is visual: Boo(k) schemes as preview cards
(mini launcher mock in each scheme's real colours, two
per row), Material You as one card with palette colour
circles + System/Light/Dark segmented control, Frosted
Glass as one card over a sample backdrop + System/Light/
Dark segmented control. Tap applies immediately, check
badge + accent border on the selection.

Whole Settings made visual the same way (VisualSettings
kit): layout Book/Full-screen diagrams, divider previews,
dock position/size mini-layouts, element-darkness % +
live surface strip, notification-dot samples, icon
style/scope samples, Discover left-page/source mocks,
gesture direction diagrams, haptic strength bars + test
tap, capsule state previews, grid live preview (also in
page-edit Grid panel), AI assistant cards; segmented
controls for 2-3 exclusive options; toggles show On/Off.
No setting dropped, defaults unchanged, nested submenus/
deep-links/search exact, wizard uses the same choosers.

Widget cross-page drag now works exactly like icons.
Root cause in v55: widget drag was page-local (clipped
to the book half, origin page could unmount in the
pager, cross-page only via a >42% release fling), while
icons use a root ghost + 30dp edge zone + 500ms dwell
page turn. v56: hosted widgets and the Clock block use
a root-level drag session (WidgetDragState) with the
same edge/dwell/repeat timing, root ghost (label + span,
accent = lands, red = blocked) visible across page
turns, landing span lit on the destination page, drop
persists, blocked/cancelled drop returns to origin
page+cell, no silent page creation, multi-page both
directions, widgets page steps onto page 1. Tap still
opens Edit/size chips; resize-mode drag-up remove kept.

Intuitive-UX audit of every menu: page-edit Grid button
shows selected state while its panel is open, Remove
page is red/danger, selected chips carry a check (Sort,
search modes, widget size, hidden-apps lock), Hide app
subtitle trimmed, coffee prices are equal-width cards.
Left alone as already intuitive: app long-press menu,
widget picker preview cards, folder open/edit, capsule
actions, hidden-apps vault, Discover menus, permission
prompts, dock customise.

38 unit tests pass (36 + widget edge-target/landing;
manual JUnit run, Gradle test worker still fails in this
environment). Dex scan max 230 registers
(CategoryTile lambda), under the ART 255 limit.
Unproven until on-device: widget cross-page feel and
landing geometry during page turns (book/full, outer/
inner, Pixel), frosted contrast over real wallpapers,
visual chooser layout on outer/inner/Pixel.

## v57 (18 December 2026)

Update-install safety verified FIRST (Barney): pinned
signing/debug.keystore wired in app/build.gradle.kts;
v54/v55/v56 certs identical, v57 cert verified identical
to v56 (b0421d87...), versionCode 63 / 0.57.0, installs
over v56 as an update. SHA256
6dd329d7631f4536ef5b3450fa4e312d17a1e9e231f9d07acd638e17cafadb6a.

- Element darkness: button-like Dock/Search word pills
  replaced with a labelled Preview (mini dock with icon
  dots + mini search pill) darkening live with the slider.
- Notification number badge centred (lineHeight pinned,
  font padding dropped) in dock/pages/Library/folders and
  the dot-style chooser preview.
- Clear recents in global/device search: Recent header +
  Clear, same place/style as Google mode; clears the
  on-device recent list only.
- Setup wizard simpler for non-technical users (his
  girlfriend's feedback): 15 -> 10 steps, permissions
  grouped into 3 plain-language benefit-card screens
  (Pop-up notifications / Gestures & recent apps / Nice
  extras), Skip for now + Skip setup, essential home step
  separated, visual summary cards with Change jumps.
  Learning toggles default on/off-able, book + capsule
  overlay defaults kept, coffee not in wizard, existing
  users not forced through on update.
- Widget custom scale-up 100/125/150/200% in widget edit:
  provider told its native size, view scaled up centred
  in a grown footprint (1x2 at 200% fills 2x4), validated
  placement like resize, persisted per widget (7-field
  format, old entries = 100%). Size chips are native.
- Hidden-apps back gesture root cause: HomeScreen
  unmounts while the vault is open; on return its
  LaunchedEffect(HomeResetRequest.counter) re-fired with
  the stale counter from an earlier home press and
  goToUserPage(0) overrode the Library return. Fixed with
  a handled-counter guard + explicit vault BackHandler:
  back gesture/button/close all land in the App Library,
  next back goes home; home press while vault open still
  resets home.

40 unit tests pass (manual JUnit; Gradle test worker
still fails in this environment). Dex scan max 230
registers (CategoryTile lambda), under ART 255.
Permissions identical to v56; Play compliance updated,
privacy policy unchanged. Unproven until on-device:
scaled widget touch/rendering, wizard flow on Pixel,
hidden-apps back in book/full outer/inner.

## v58 (0.58.0, versionCode 64)
Direct update over v57: same package, pinned signing key,
cert identical (verified apksigner), data/layout/default
home/wizard state preserved, existing users not re-run
through wizard, defaults unchanged (System language,
Google search, squircle, nothing locked).
- Upscaled widgets centred in footprint (centre pivot,
  native size to provider), edit/scale panel window-anchored
  in bounds, Done reachable.
- Book style: drag icon/folder/widget/Clock directly onto
  the other visible page's grid (landing highlight there,
  no edge-dwell needed); edge-dwell remains for non-visible
  pages; blocked returns to origin.
- Settings search stays above keyboard (IME padding,
  clear button); generic Settings entry resets to root
  (search/focus cleared), deep links still targeted.
- Call/live capsule retracts to pancake after 2s in overlay
  and launcher/Library (ringing call exempt until answered;
  tap pancake re-extends, interaction resets the 2s).
- Language: Appearance > Language, System default or
  custom, 20 languages, searchable native names, core-UI
  dictionary (111 keys x 19 translations), Arabic RTL,
  home-clock date localised; long-tail strings fall back
  to English. Wizard language step early (11 steps) +
  summary card.
- Discover: 75 country editions (searchable multi-select,
  defaults preserved) + custom RSS (URL validate, preview
  title/headlines, name, News/Entertainment, enable/
  disable, reorder, remove; bad feed does not break
  Discover; cleartext stays disabled so http feeds fail).
- Icon shapes: Squircle (default), Circle, Rounded square,
  Square, Teardrop, Hexagon, Octagon, Diamond, Flower —
  Appearance > Icons + wizard, everywhere icons render,
  cache key includes shape.
- Capsule close button at action-row edge distance;
  double-tap Lock padlock pictogram (eye-off kept for
  hidden apps only).
- Per-app lock: long-press Lock/Unlock app + Privacy &
  learning > Locked apps; same PIN/biometric as hidden
  apps, guided PIN setup, padlock badge bottom-end,
  grace until-screen-off/1-min/every-time, relock on
  screen off, wrong-PIN backoff. Boo(k)-only enforcement
  (stated in UI).
- Search providers: Search & assistant > Boo(k) Search +
  wizard; Google default unchanged, Bing, DuckDuckGo,
  Brave Search, Ecosia, Yahoo, Startpage, Qwant; button/
  bar restyled in provider colours (names/colours only, no
  logos); suggestions for Google/Bing/DuckDuckGo/Brave,
  graceful fallback for the rest; recents shared.
46 unit tests pass (manual JUnit). App dex max 230
registers (CategoryTile lambda, same as v57; a Material3
library method is 268 in both v57 and v58). Permissions
identical to v57 (aapt2 diff). Privacy policy updated.
Unproven until on-device: everything visual/interactive
above, esp. Duolingo 200% centring/touch, book drag both
directions, call pancake + ringing, Arabic RTL, custom
RSS fetch, app-lock enforcement paths, provider submit.
