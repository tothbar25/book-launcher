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

