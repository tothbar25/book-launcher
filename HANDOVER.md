# Boo(k) Launcher handover - v230 (0.230.0 / 236)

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

