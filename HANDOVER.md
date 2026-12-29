# Boo(k) Launcher handover - v228 (0.228.0 / 234)

## v228 — THE SYNC BUILD: S-SYNC RendezvousCore adoption, S-NOTICE fleet-security surfacing, S-CORE-CONSUME SecurityCore §A + caller-check F1/F3

**Commission shape.** HQ commission 28 Dec 22:14, the next build in the settled sequence after v227: S-SYNC (Rendezvous adoption — the Vault .30 pattern), S-NOTICE (fleet-security surfacing on core 0.11.0), and SecurityCore §A consumption + the caller-check F1/F3 fixes (the door work v227's HANDOVER left to this build). versionCode 234 / 0.228.0, direct install-over v227, package `com.walhsys.foldduo`, pinned certs. **DEVICE-UNPROVEN — Barney's acceptance is scripted at the end of this record. NOT pushed to Play** (his verdict on THIS build gates its push; his v227 verdict gates v227's only).

**Authority + sealing route, accounted plainly.** A first builder stopped at a system execution-risk gate on this repo and wrote no code; Barney's explicit go-ahead (28 Dec 22:22, this department's chat: "Go a head you can use the laptop to build it until 11pm") cleared the content and granted a laptop window to 23:00. The build was written on the VM, committed (`1cd2442`) and pushed, and the laptop clone was synced to it — **but no laptop build phase ever ran, and the seal is entirely a VM seal**, for two reasons stated plainly. First, the builder's own error: the clone sync used `git reset --hard`, which restored the repo's tracked `toolchain`/`signing` symlink stubs over the clone's real toolchain directories, destroying the laptop-side JDK/Gradle/SDK setup inside that clone (the setup itself survives untouched in the sibling `workspace\fold-duo-launcher` tree and the downloads are cached in `C:\Users\toth2\dl`; LAPTOP-BUILD.md's one-time setup restores the clone in ~10 min). `git pull` (fast-forward) is the correct sync for that clone; the hard reset was not needed and will not be used again. Second, Barney's direct instruction (28 Dec 23:02, after extending the window at 22:57 "until sync build finished"): **"Transfer the work then please to VM."** Laptop work stopped at once; the laptop was verified clear (no Java/Gradle processes, no build ever started there, nothing mid-transfer, nothing the VM needs held only there — the VM tree is the source of truth), and **laptop work complete** was reported to HQ for Barney's safe-to-turn-off all-clear. Sealing then ran on the VM under build-queue discipline (uptime checked before heavy phases; the full suite once, at sealing; idle Gradle daemons stopped at seal). Timings and the test split are in the suite/artefacts section below.

### S-SYNC — RendezvousCore adoption (the Vault .30 pattern)

**Shape.** New file `RendezvousLauncher.kt`, two halves mirroring the Vault's v0.5.30 adoption (its `Rendezvous.java` + `RendezvousTransport.java`, re-implemented in Kotlin against the same core — no byte that matters is forked): `RendezvousAdapter` (pure) and `RendezvousTransport` (sockets only). Finding only, no sync authority by construction: a pointer earns a connection ATTEMPT; the existing signature-challenge mutual auth decides whether anything flows. The §10 mailbox is untouched, no existing transport changed, nothing here touches the sync log.

**The adapter.** Window index/cadence over the core's own window functions; tag/seal derivation delegated to the core; `BoardPost` build = `buildPointer` + `signRendezvousBoardItem` **with the pair secret, not the tag seed** — the exact bug the Vault's adoption tests caught, pinned here by execution (V228Test signs the same input with the seed and shows the tag rejecting it); verify-before-open via `verifyRendezvousBoardItem`; `openPosted` returns the core's verified pointer or null, never partial data; candidate factories (IP literals -> ipv4/ipv6, names -> hostname, junk -> null) and dial targets in the Vault's shapes; the BEP 5 bencode codec ported with them.

**The transport.** A minimal mainline DHT (BEP 5) client carrying BEP 44 mutable items (bootstrap routers, find_node/get/put, compact-node unpacking, token flow), and the hole-punch dial: an outbound TCP connect to the peer's candidate (host port 47821, the §9/§10 device sync server port). Pair secrets derive from the existing ECDH agree path (`keystoreAgree` against the peer's pinned agree key). Peers are `pairedDevices` with `source == "paired"` only — same-device auto-app peers are found by the same-device machinery, not a pointer board. Discovered endpoints merge into the new `syncPeerEndpoints` store pref in the Vault's exact shape (`fingerprint=host:port`, `;`-joined). POST is gated by `postDue` against a per-peer last-posted window persisted in `syncRendezvousPosted` — window cadence, NO faster, the adoption rule. The round hooks into `kickSameDeviceSync` after the join, gated on sync on + auto on, best-effort with every failure swallowed, and stores its plain status line in `syncRendezvousStatus` when there is anything to report.

**Window decision, named.** The Launcher has no window-minutes setting (the Browser carries the user-facing one), so the round runs on the core default — `RENDEZVOUS_DEFAULT_WINDOW_MINUTES`, 30 minutes — the same epoch-aligned windows sync already agrees from the clock alone.

**Frozen discipline.** Nothing in this section touches the sync log, the mailbox or any transport: **no frozen sync output moved** — verified from this side, every vector output file md5-identical to the 0.11.0 baseline (`scratch-0110-baseline-md5.txt`), re-run at sealing. The escape hatch was not needed.

**Executing (V228Test, 6).** Derivations pinned against the core itself (tag seed/tag/seal key byte-equal both ways, window change changes the tag); the `postDue` truth table; a full build/open round trip with software identities (board item verifies under the tag; the seed-signed item is rejected — the pair-secret pin; open succeeds for the expected poster with candidates intact and dial targets rendered; open refuses a different expected poster and a tampered value); the bencode round trip on a KRPC-shaped map; the candidate factory; and a labelled wiring pin (the round sits after the join in `kickSameDeviceSync`; the transport's paired-only filter and ECDH path).

**Honest limit.** No live DHT traffic was exercised from the build environment (inherited from the core handover): real-world DHT behaviour, bootstrap reachability and NAT hole-punch rates are device questions. Barney's acceptance script carries the device check.

### S-NOTICE — fleet-security surfacing on core 0.11.0

**Shape.** New file `FleetSecurityLauncher.kt`. The classification is the core's (`classifyFleetSecurity`, FleetSecurityCore via 0.11.0 — executed at its contract in v227; here it is consumed and surfaced); the surfacing model mirrors the Vault's `FleetNotice.java` rule for rule.

**The evidence store — the honest input.** The classifier eats verified updates; this app persists record stores, not an update log. The section therefore keeps a bounded local evidence store (`syncFleetEvidence`): `consumeSyncFromApp` now hands every update that passed its existing `verify()` filter to `recordFleetEvidence`, which persists them via the core's own `serialiseSyncUpdate`/`parseSyncUpdate`, pruned to **all rotation-record updates** (the lineage evidence that keeps explained rotations silent) **plus the newest update per origin**, hard cap 256 — when the cap binds, oldest non-rotation updates go first, then oldest rotations. The merge is pure and executed in V228Test, including the cap with a rotation surviving it and the serialise/parse round trip. The store is local-only: never served (`pullStateLog` unchanged), never exported (classified in `BACKUP_DEVICE_KEYS`), cleared by a level-3 wipe.

**Classification on the evidence path, executed.** V228Test runs the classifier end-to-end through the store's own serialised form: own + known-peer updates -> silence; a stranger's verified update -> exactly one NOTICE (name attached from the pairing record where the core's is null); a known peer's agree key under a new sign key with no rotation record -> exactly one WARNING naming the peer and the observed identity; the same change **with** the peer's signed rotation record -> silence (explained rotations stay silent, the brick's whole point).

**Surfacing.** Inside the Sync page's existing "Your devices" section — no new surface, nothing moved: the standing integrity line for this device first, then the classified entries, **warnings first**, in the Vault's plain-words lines verbatim (a device is named by the name learned at pairing, else by its check-words fingerprint — never a bare id alone). Rendering the surface marks notices seen (`syncFleetNoticeSeen`, stable event keys: kind + concerned device + observed identity): a seen notice stays listed as fleet history while the device is paired and never re-announces; the warning class is never dismissible into silence while the unexplained state persists — it stands until the classification stops emitting it. The per-device revoke path is the section's existing step-up-gated Revoke button, already beside every paired-device entry — unchanged.

**Integrity.** The platform probe (su paths, root-manager packages, `Build.TAGS`, verified-boot/bootloader system properties via reflection) reports signal NAMES only into the core's `deviceIntegrityVerdict`; the canonical `DEVICE_INTEGRITY_DETAIL_*` wording renders verbatim as the quiet line. The epoch surfacing rule is the Vault's `integrityNoticeDue` copied exactly: the notice is due on first detection and once per state change (the bookkeeping in `syncFleetIntegrity` bumps an epoch on every state change, away-and-back counts), a dismissal holds for the rest of that state, and the verdict **never blocks, degrades or locks anything** — it warns plainly and the user's freedom stays intact. The due truth table and the epoch advance are executed in V228Test.

**Wipe.** Both level-3 paths in `Wipe.kt` (own wipe `applyWipeLocally`, received epoch `applyWipeEpochScoped`) now call `clearFleetSecurityState` — evidence, seen-tracking, discovered endpoints, rendezvous status + posted-window memory, and the integrity bookkeeping all clear with the pairings. Pinned on source in V228Test (both call sites).

### S-CORE-CONSUME — SecurityCore §A consumption + caller-check F1/F3

**Consumption.** The `security-core` module joins the app source set (with `rendezvous`, which its BookCrypto surface delegates to for Ed25519). `SyncServerCore.verifiedCaller` is reimplemented as a thin platform adapter — `verifySyncCaller` — over the core's `verifyFamilyCaller(LAUNCHER_PACKAGE, CallerClaim(...))`: the adapter gathers platform facts only (the claimed package; the system-supplied calling UID; the packages that UID owns; the claimed package's owner UID, computed lazily exactly where the old code computed it, as the core's Android-11+ visibility-fallback input; and the claimed package's INSTALLED certificates via the existing `installedCertsSha256`). The decision — self refused first, registry, UID binding, certificate pin — is the core's, one implementation for the family. **Input parity** with the hand-rolled logic was verified case-by-case (blank/self -> null; binding via the UID's package list OR owner-UID equality; no certs -> null; any presented cert matching the pin -> the app), and the core decision is **executed across its whole truth table** in V228Test: OWN_PACKAGE (even presenting the family's own cert), UNKNOWN_PACKAGE, NAME_ONLY, UID_BINDING_MISSING, NO_CERT_PRESENTED, CERT_MISMATCH, and FAMILY_CERT_MATCH by both binding routes. On the wire nothing changes: an untrusted caller still answers `SYNC_REASON_CERT_MISMATCH` (the frozen interop vocabulary); the core's specific reason is recorded only in the internal reject log where the old code logged. `serveSyncPull`/`serveWipeEpoch`'s shared `pullRefusal` and the provider **ping** route through the same decision (ping's self-presence policy kept explicit app-side, as before). **One deliberate, core-mandated tightening, named:** a SELF pull is now refused (OWN_PACKAGE) — the old `pullRefusal`'s bare `verifyEcosystemAppAny` would have served this app's own package. No in-family consumer calls it: outbound pulls target siblings only.

**Custody surface — consumed by reference, named as such.** `keyCustodyPolicy()`/`canonicalAliases()` are the contract this app's keystore code already follows: the Launcher's `book-sync-sign-v1`/`book-sync-agree-v1` aliases ARE the bricks' declared `LEGACY_BOOK_ALIASES`, the canonical `book-sync-*-v2` set is the bricks' reservation, rotation is sign-only and the agree key does not rotate in this scheme. No custody behaviour changes in this build and nothing was force-fit — the surface is a consolidation contract, and this section records the Launcher as standing on the legacy-book side of it, exactly as the bricks describe.

**F3 — the one-bit leak, closed.** `hello()` is reordered to **verify -> housekeeping (`ensureLinkVersionReset`) -> paused gate -> proceed**; `prove()` to **verify -> paused gate -> pending**. An unverified caller now receives CERT_MISMATCH regardless of pause state; a verified caller while paused still receives PAUSED (and prove's PAUSED reject-log line is kept). The ordering is pinned on source in V228Test — labelled pins: binder call order has no JVM seam, and the pin states exactly what it proves.

**F1 — the receiver door.** `SyncAppReceiver.onReceive` gains the core door as step 1, after the existing safe-mode gate: `receiverDoorDecision(ReceiverDoorInput(PACKAGE, payloadPresent, payloadBytes = pkg.length, headerParses = parseSyncHeader(pkg) != null, claimedSenderKnown = the header's sender fingerprint is in autoAppPeers, attemptsInWindow))` — payloadBytes is the armoured string's length (ASCII armour: chars == bytes, the Vault audit's own measure). Attempt counting is adapter-side, in-memory, per claimed sender over the core's `DOOR_RATE_WINDOW_MS` (the limit is core policy; only the bookkeeping lives here, bounded and self-pruning). **DROP_SILENTLY** returns with no thread spawned, no parse beyond the envelope header, no state and **no status-string touch** — only the deduped internal reject log records the door's machine reason, which the core contract expressly permits (it is not a surface). **DEFER_VERIFY** falls through to the existing flow byte-for-byte: `goAsync` + `consumeSyncFromApp`, which re-verifies everything itself — the door is admission, never trust. **WAKE is not a shape this receiver serves** — it has never run a wake handling; wake-only broadcasts return silently BEFORE the door, exactly as before v228. Named, not wired. The door decision itself is executed on fabricated inputs in V228Test (no-payload, oversized, malformed x2, unknown sender, rate-limited, the DEFER_VERIFY, and the WAKE pair); the wiring order (wake return -> door -> goAsync) is pinned on source, labelled.

### Plumbing, suite, artefacts

- versionCode 234 / 0.228.0; `CURRENT_VERSION_CODE` 234; changelog EN+HU (Changelog.kt + CHANGELOG.md); `docs/play/release-notes.md` updated. Two srcDirs added on the established pattern (`rendezvous`, `security-core`). **No new permissions** (INTERNET was already present). The search panel's press gate and instruments are untouched — no panel code changed in this build.
- **Disclosed re-oracles (2):** `V223Test.versionIs227` RENAMED `versionIs228` (the current-build pin — 234 / 0.228.0 — per the standing precedent recorded in that test); and `V136ExportTest.everyKnownKeyIsClassified` count pins moved 67 -> 73 (`BACKUP_DEVICE_KEYS`) and 216 -> 222 (`BACKUP_KNOWN_KEYS`) — the six new v228 keys ARE classified (all in `BACKUP_DEVICE_KEYS`, never exported); only the pinned counts moved, with the increment recorded in the test's own comment. No behaviour assertion altered anywhere. Core pin stays BookCore **0.11.0** — consumed, not moved; no newer core landed during the build, so no fold was due.
- **Test-code corrections during sealing (V228Test, disclosed):** the first V228Test run was 16 run / 2 failed — both failures were errors in the test code, not product code: (1) the bencode round-trip asserted a String where bencode correctly decodes byte strings as ByteArray — fixed to compare via `String(...)`; (2) the pair-secret pin's first form had the wrong premise (signing directly with the tag seed via `ed25519Sign` legitimately verifies — the tag IS that seed's public key); the pin now exercises the Vault bug's exact shape — the seed passed AS the pair-secret argument to `signRendezvousBoardItem`, which double-derives — and asserts the tag rejects it. After the corrections: 16/16 green.
- **Frozen vectors:** all 18 vector output files md5-identical to the 0.11.0 baseline (`md5sum -c ~/workspace/ecosystem/shared-core/scratch-0110-baseline-md5.txt` run in `kotlin/vectors` — 18 OK, 0 failed; re-verified at sealing). Nothing re-frozen.
- **Suite:** **1040 run / 12 failures = the named v227 baseline verbatim, ZERO new** — run once at sealing on the final tree (`fa39304`) via JUnitCore over the release classes on the VM (the Gradle test executor does not run on this VM; the standing harness route). V228Test 16/16 green. The 12: LogicTest.noUntranslatedTrKeysV60, V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey, V160Test.pairedDeviceLastVerifiedRoundTrip, V163Test.visualWindowNeverTouchable, V164Test.dotsWindowed, V164Test.thresholdAndVersion, V166Test.capsuleFullyOpaque, V168Test.solidOpaqueEveryTheme, V170Test.solidArgbEveryTheme, V177Test.versionIs183, V178Test.versionIs184, V179Test.versionIs185.
- **Artefacts:** APK `book-launcher-v228.apk` — 7,160,937 B, SHA-256 `bedaa298e7a8831bc6c110f4f135ed0ce0d242b53f3fa491080edac9627c3aa4`; signer verified on the VM = the pinned sideload cert `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc`; package `com.walhsys.foldduo`, vc234 / 0.228.0 (aapt2 badging). AAB `book-launcher-v228-play.aab` — 7,349,237 B, SHA-256 `52468dc4e978d50e02c4722ff5d12806a34d1b9cad9e83554b21cdf1db0fcf93`; `jarsigner -verify` = jar verified (upload key; standard self-signed notices only). Both in `~/workspace/fold-duo-launcher/out/`.
- **Laptop timings / test split:** NO laptop phases ran (Barney's 23:02 transfer instruction; see the sealing-route paragraph above) — every compile, test and artefact is a VM product. VM timings, stated plainly because the night was rough: first full test compile 21m 49s; two incremental test compiles 9m 36s and 12m 33s (load 6–14, fleet-wide contention); each full-suite JUnitCore run ~80s; `assembleRelease` 1h 27m; `bundlePlayRelease` first attempt killed at ~28m by a VM service restart, re-run completed in 35m 26s. (A VM restart also wiped the /tmp HANDOVER draft; this record was reconstructed from the builder's working notes — the same recovery the v227 record needed.) Idle Gradle daemons stopped at seal.

### Barney's acceptance script (v228)

S-SYNC (rendezvous):
1. With a second paired device (e.g. Izzy's phone) on a DIFFERENT network than this phone (or Wi-Fi off on one of them), open the Launcher and give sync a few minutes: the devices should still find each other and sync (the rendezvous status line under Settings › Intent Engine › Sync reports posted/found counts when it does). Finding nothing on a hostile NAT is a known best-effort limit, not a break — home-network sync must work exactly as before either way.
2. Same-network sanity: same-device apps (Browser/Vault) still join and sync as before; nothing about the same-device flow changed.

S-NOTICE (fleet security):
3. Settings › Intent Engine › Sync › "Your devices": a quiet line about THIS phone's integrity stands under "This device" (on an unrooted phone it reads that no signs were found). If a phone in the fleet is rooted, its line says it *appears* to be rooted — and everything still works.
4. Pair a new device (or re-pair one): exactly one calm "joined your devices" note appears on this surface; leaving and returning does not re-announce it; the Revoke button sits beside the device as before.
5. (Only if it ever happens for real) a device whose key changed without a signed record shows the warning wording and it stays until the device is removed/re-paired or the state resolves.

S-CORE-CONSUME (doors):
6. Same-device sync between Launcher, Browser and Vault works exactly as before (joins, publishes, pulls) — the caller check is the same decision, now shared; nothing on the wire changed.
7. Pause sync (Settings › Intent Engine › Sync off) and let a sibling try: it still hears "paused"; nothing else about the fleet changes.

Wipe:
8. (Optional, destructive — skip unless you want it) a level-3 wipe also clears the fleet-security evidence/notices and rendezvous state on this device.

# Boo(k) Launcher handover - v227 (0.227.0 / 233)

## v227 — THE SEARCH BUILD: S-SEARCH Intent Search slice 1 (as found, completed and proven), S-CONTRAST the light contrast study as written, S-CORE the BookCore 0.11.0 re-vendor (folded in), S-BACKFIX the settings back-nav breach (folded in)

**Commission shape.** HQ commission 28 Dec 17:35 on Barney's ruling ("I rather test a user facing feature earlier then the background features we can't see or test yet"): the next build after v226 is the Search build — Intent Search slice 1 per the boundary confirmed in writing by Dept: Intent Search (module adoption + EngineTransport + streaming results surface + fallback wiring + private-mode gate + the thin read-only settings presence pulled across from slice 2), with S-CONTRAST riding in the same build per the accepted grouping (HQ 17:35–17:36; the study's surfaces are disjoint from the panel). S-CORE folded in during the build under Barney's standing core rule (the tree advanced 0.9.0 → 0.10.0 → 0.11.0 in flight; fold verdict in its section). S-BACKFIX folded in at 20:08 under the consolidation rule (the settings back-nav audit landed mid-build; HQ's rulings placed it here — verdict in its section). versionCode 233 / 0.227.0, direct install-over v226, package `com.walhsys.foldduo`, pinned certs. **DEVICE-UNPROVEN — Barney's acceptance is scripted at the end of this record. NOT pushed to Play** (his verdict gates it).

**Interruption + sealing route, accounted plainly.** This build was interrupted mid-flight by a VM restart (28 Dec ~19:05); the working tree survived intact and unsealed. On resumption the builder inventoried the tree against the commission BEFORE redoing anything: all code edits (S-CONTRAST theme/surface changes, the vc233 bump, changelogs, the core-pin re-oracles, V227Test) were present as written; nothing had been compiled, no artefact existed, no commit had been made. Verified-done BEFORE the interruption: the S-CONTRAST + S-CORE code, V227Test, both changelogs, the release notes, and the module-suite evidence (below). Done AFTER resuming: the targeted compile + targeted tests on the VM, the render boards, and the sealing itself — which ran on Barney's laptop under his 19:18 instruction ("Use the laptop as speed up") inside his 19:22 window (all laptop work complete by 22:00): tree committed + pushed first, core tar-synced to the laptop at the exact version this build ships (0.11.0), release assemble + full suite on the laptop, artefacts pulled back and verified on the VM. The AAB was bundled on the VM — the Play upload keystore never leaves the VM by the laptop route's own design (LAPTOP-BUILD.md); the laptop builds the sideload channel only. Timings and the test-family split are in the suite/artefacts section below. (A second service restart during sealing wiped this record's /tmp draft; the record was reconstructed from the session's own working notes before delivery — the facts below are as executed, and the suite/artefact figures are read from the shipped files and the laptop's own result files.)

### S-SEARCH — Intent Search slice 1: as found, completed, proven

**The headline, stated before anything else: slice 1 as scoped was already in the tree.** The commission scoped a fresh integration; the integration landed in **v216** (Intent Search Step 2, the sequential step the module's own handover foresaw) and has shipped in every build since. In this tree today: the intent-search module is in the app source set (`app/build.gradle.kts`, v216 comment, consumed as shipped from its single home — no fork); `HttpEngineTransport` (IntentSearchBridge.kt) runs on the core's desktop `PROBE_USER_AGENT`; `IntentSearchSection` streams the merged list inside the search panel's provider mode via the core's `onMerged` (the one `SearchOverlay` composable serves the home sheet and SearchActivity alike, so both hosts carry it), with the module's own tally line ("N of M engines answered") as its header when settled; the fallback reads the Launcher's existing provider choice (explicit choice, else the Addendum S adopted sibling value) into `fallbackProviderId` — no choice anywhere means the module returns NO fallback URL and the section shows NO fallback row, never a dead tap; and Settings › Intent Engine renders the module's own copy — `DEFAULT_PANEL_LINE` + `PENDING_SEAT_LINE` — the transparency presence the slice pulled across from slice 2, present since v216.

**What this build did.** (a) **The module suite re-run at adoption, before any wiring was touched** (the commission's first step): `run-tests.sh` from the module in the tree this build compiles — **56 passed, 0 failed**, reproducing the module handover's count exactly. (b) **Executing pins against the shipped wiring** (V227Test, 6): the default panel is the capture-verified duo (DuckDuckGo + Bing) and the third seat is a first-class PENDING state (candidates Mojeek/NO_CAPTURE and Qwant/SUCCESS_UNVERIFIED readable from the model; neither is in the panel); the fallback contract at the module seam the app calls (null without a chosen provider, the chosen provider's own template with one, null for an unknown id) plus source pins that the bridge reads the existing choice and invents nothing; the settings presence (module copy asserted on the module; its rendering pinned on IntentUi.kt); the transport's PROBE_USER_AGENT (labelled source pin — the fetch path is network IO with no JVM seam); the section's composition in the panel's provider mode (labelled source pin; the section's behaviour is the module suite + V216Test). (c) **Cooldown honesty, executed** (honesty condition 2): cooldowns are per-instance bookkeeping over an injected clock — V227Test proves a fresh tracker knows nothing of a block recorded in another instance, i.e. **cooldowns reset on process death**, exactly as the in-app changelog states; the one process-wide tracker lives in `IntentSearchRuntime`, and no cooldown key exists in the backup/safety-net lists (labelled source pins).

**Divergences from the slice spec — disclosed, not harmonised.** Where the spec and the shipped v216 state differ, the shipped state is the fuller one and stays; regressing it to meet the thinner spec would remove behaviour Barney already has, against Guard 6's spirit and the no-silent-regression rule. (1) **Scorer:** the spec's slice 1 runs `NoIntentScorer` with withholding inert. v216 shipped the Launcher's `ProfileIntentScorer` LIVE — consensus order re-ranked by the user's own Intent Engine profile, Don't suggest / Not now withholding active — pinned by V216Test (`intentScorerBoostsClassifiedResults` and siblings) and unchanged here. **Nothing in this build, its changelog or this record claims slice-1 inertness or that this build introduces personalisation: the re-rank predates the slice ruling and simply continues.** (2) **Settings:** the spec's thin item is read-only; the shipped surface renders the same module copy AND carries the enable switch + per-engine opt-in switches with persistence (v216). No option was removed. (3) **Private mode:** the Launcher has no private mode (PredictiveAdapter, of record), so there is no privacy flag to wire into the parameter; the landed form is stronger — the fan-out runs ONLY in the panel's provider mode and device mode never calls the engine at all (zero fetches), while the module's own `privateMode` hard gate is executed by V216Test (`intentSearchPrivateModeFetchesNothing`: the transport is called zero times). **Consequence for slice 2, recorded:** its remaining content is the on-device re-probe that fills the third seat (Mojeek/Qwant capture from Barney's phone) — the re-rank wiring and the full settings hosting it also named are already landed (v216). **Panel safety:** this section changed NO panel code — the press gate, the instruments and the settled panel behaviours are byte-identical to v226; the panel paths are re-proven by V216Test/V219Test/V220Test in the suite below. Builder fact (2) stands as the module's own position: the adapters' sponsored-strip rules are fixture-pinned and have never met a real served ad — if Barney's device pass surfaces one that survives, that is a module bug to send back to Dept: Intent Search with the capture, not to patch around in the app.

### S-CONTRAST — The light contrast study, as written

Implements `~/workspace/ecosystem/design-system/launcher-light-contrast-study-2026-12-28.md` exactly: M-HAIRLINE, M-SHADOW, M-FIELD, M-PLATE; assertions **C1–C8 lifted verbatim** into V227Test (test names carry the C-numbers); dark register pinned unchanged; Guards 6 and 7 cleared as the study cleared them.

**M-HAIRLINE.** The `border` token in `light` and `glasslight` rises to the delta addendum §4 floor: onSheet `1C1C1E` @ **.20** (was Black @ .14 / .12) in `duoThemeBase`; the `frostedGlass` fine border's glasslight stroke aligns (.10 → .20, Icons.kt). One token move — dock, search pill, cards and chips take it together, as the token exists for. MY light's outline @ .45 already clears the floor and does not move; dark border values are pinned byte-for-byte in C5.

**M-PLATE.** One rule in `duoTheme()`: for light-register schemes (`isLight` — light, glasslight, booklight, and a light Material You palette), the RGB of `tileCellBg` and `iconBg` is blended **10% toward the scheme's onSheet/onSurface** (`plateBlend`), alphas unchanged, applied BEFORE the element-darkness step so the darkness slider keeps its full proportional effect on the new values (Guard 6, executed in C6). Light's plates land at E8E8E8: a white icon now sits at MCD 22–23 from its cell/plate (was 0–1). MY light derives from its own palette's onSurface, so the ≥ 20 floor holds per-palette by construction (the study's §3 table, executed in C2/C3 for `light`). One computed-value note, stated plainly: the study's glasslight cell figure (E1E1E3) was computed from the pre-v225 tileCellBg base the study read; against the shipped F4F6F9 base the same 10% rule lands DEE0E3 @ .80 — white ↔ plate MCD 29 there, the floor cleared with margin. The rule is the spec; C2–C4 execute the rule against the shipped bases.

**M-SHADOW.** Tokens elevation **level 2** (tokens.json `elevation.levels.2`: blur 12 / offsetY 4 / shadow 0D0F1A @ .10 + .06), expressed as the study's Compose translation — a 6dp shadow with ambient/spot colours set to the level-2 colour — via the pure spec (`CONTRAST_SHADOW_*`, `contrastTileShadowElevationDp`, `contrastDockShadowElevationDp`, `contrastShadowSpot/Ambient`) so the tier is executable in C5. Mechanism note, stated plainly: this build's material3 version's `Surface` has NO shadow-colour parameters (the first compile proved it), so the spec rides as `Modifier.shadow` at each surface and the Surfaces' own elevation stays 0 — one shadow per surface, coloured as specified; FolderIcon's frame Box takes the same tier the same way. Applied: CategoryTile and HiddenCategoryTile (were no shadow at all); the main dock in the light register (6dp + colour; hover 12dp and frameless 0 exactly as shipped — under `dockFrameless` the border/shadow additions stay off, the plate still applies, per the study §1); the Library pill takes the level-2 COLOUR with its elevation (its 10dp already exceeds the tier — the value is kept, now carried by the modifier). **Light register only:** dark tiles keep no shadow, the dark dock keeps its shipped 4dp with default colours.

**M-FIELD.** The overlay Library's backdrop stops now take `overlayLibraryFieldColor(theme)` — an overlay-host-local field colour, NOT a `sheetSolid` re-target (sheetSolid is shared with settings sheets and dialogs and does not move): `light` F7F7F8 → **EEF1F6** (the light scheme's own gradientTop token), `glasslight` F4F6F9 → **E2E8F0** (delta addendum §1.3 glasslight bg). The sheet stays solid and opaque — tone only; the alpha stops, the slide geometry and every window parameter are untouched (Barney's 14:58 overlay ruling as Design read it: approach frozen, tone in scope under this commission). MY light takes NO field step (the study could not guarantee one from its dynamic roles — stated there, honoured here; C4 pins every other scheme's field == its sheetSolid). In-app Library takes no field step either, per the study §0.3: the v226 wallpaper wash is the field there, and separation is carried by the card + plate carriers. Field↔card MCD after the step: 15 (light), 12 (glasslight) — executed in C4.

**Guard 6/7.** No option removed, merged, demoted, hidden or defaulted-off (the scheme set and palette set stay whole; the plate is behind whatever artwork the icon-style/pack/shape options resolve, inside the existing shape clip; the tint slider's surface-independence is pinned in C6; frameless keeps meaning no frame). Layout freeze: nothing moved, resized or reordered — the plate is the backing box AppIcon already draws, the tile cell is the existing cell box, borders draw inside existing Surface bounds, shadow paints outside bounds without changing any object's size or position; geometry pins execute in C8 (icon fraction 0.86 executed; the 26dp corner / 10dp tile padding / 5dp squircle cell padding pinned on the CategoryTile source, labelled as pins).

**DESIGN-PROOF GATE (HQ 18:26) — the render evidence, and exactly what it is.** This build environment has no emulator or device (the v225 S2 limitation), so the section's proof was produced as **headless colour-stack renders drawn by a JVM/AWT driver from the compiled app's own `duoTheme()` values** — the real theme code resolving the real roles, composited in sRGB and drawn as the study's stacks (field → card → cell/plate → white icon; wallpaper → dock → plate → white icon), BEFORE (v226's shipped values, reconstructed) and AFTER, for `light` (incl. the white-wallpaper worst case), `glasslight`, Material You light (M3 baseline palette) and a `duo` dark control. The boards are in `~/workspace/ecosystem/design-system/refresher-renders/v227/` (contrast-v227-*.png, 8 boards) with the driver source beside them (V227RenderBoardsTest.kt — a standalone JVM driver, not a shipped test; it was compiled outside the Android test source set because java.awt does not exist on the Android compile classpath). The driver's computed table, from the compiled code: light AFTER white↔cell MCD 22, white↔plate 23, field↔card 15 (BEFORE: 0 / 0 / 7); glasslight AFTER 30 / 24 / 12 (BEFORE: 11 / 2 / 4); MY light AFTER 30 / 47 / 21 (BEFORE: 2 / 0 / 21) — every floor in C2–C4 met by the shipped values, and the dark control drawn from the pinned dark register. What they prove: the layer separations exist at the computed values in the app's own theme resolution — the treatment is visible, not asserted. What they are NOT: Compose/device screenshots; One UI rendering, OLED near-white behaviour and the glass window blur can move the effective result (the study's own §6 limit). **Barney's device pass remains the verdict**, scripted below per scheme.

**S-CONTRAST tests (V227Test, 8 = C1–C8).** Executing: C1 (border alpha/RGB for light + glasslight; MY ≥ .40 against a real lightColorScheme), C2 (cell-over-card-over-white MCD ≥ 20), C3 (plate-over-white MCD ≥ 20), C4 (field colours exact + field↔card MCD ≥ 12; all other schemes' field == sheetSolid), C5 (tier constants + per-register elevations + the dark pin value-for-value across duo/darker/blue/amoled/glassdark/bookdark), C6 (darkness slider darkens the new plate per-channel with alpha preserved; tint at −1/0/+1 leaves tileBg/tileCellBg/iconBg/border unchanged). Pins, labelled: C7 (frameless dock contract on the dock sources — composition has no JVM seam), C8's dp constants (the fraction itself executes).

### S-BACKFIX — the settings back-nav breach (FOLDED IN; audit 28 Dec 20:07, HQ rulings 20:08)

**Placement verdict: FOLDED.** The family back-nav audit (`~/workspace/ecosystem/audits/launcher-settings-back-nav-audit-2026-12-28.md`) found the Launcher's Settings ladder CONFORMANT except one locus: `WipeSettings`' stage state (`pick → auth → confirm → done`) was invisible to the back ladder — at `auth` and at level-3 `confirm`, Android Back abandoned the whole leaf, discarding the level, the ticked choices and the entered PIN, instead of stepping stage → "pick" as the flow's own Cancel buttons do. It integrated cleanly at this build's code stage (three small surfaces, disjoint from every other section) and did not threaten the laptop window, so under the consolidation rule it folds here rather than leading the Sync build.

**The fix, as ruled.** (1) **Wipe stages:** a `BackHandler` inside `WipeSettings`, enabled exactly at `auth`/`confirm`, stepping stage → "pick" with the same field clearing its Cancel buttons perform (the union of the two: `pin = ""`, `wipeText = ""`, `error = null`; the level and ticked choices are KEPT — cancel semantics verbatim). Composed inside the page, it wins over the ladder's leaf handler while enabled. Levels 1–2 `confirm` is an AlertDialog whose dismiss already lands on "pick", and `done` is terminal — neither is intercepted. (2) **Pure extraction — the audit's testability gap, closed:** the audit's evidence was a static trace because the transitions existed only as inline lambdas; they now live as pure functions in SettingsTree.kt (`wipeBackStepsToPick` / `wipeStageAfterBack`) and the handler delegates to them. V227Test EXECUTES the exact paths (auth → back → pick; confirm → back → pick — not out; pick/done not intercepted) plus labelled source pins for the handler wiring and its Cancel clearing. (3) **HiddenApps PIN setup — same class, same section (HQ ruling):** `HiddenAppsScreen`'s `settingPin` sub-state gets the same pattern via the extracted `hiddenAppsBackTarget` ("closePinSetup" before "exitScreen") — Back closes the PIN setup first, clearing as its own Cancel does (`settingPin = false; error = null`), composed after the screen's unconditional handler so it wins while enabled. Executed + pinned in V227Test. (4) **Two-pane pinned as DESIGNED (HQ ruling):** the ladder's section-level step now delegates to the extracted `sectionBackSteps(section, sub, twoPane)` — the identical condition, factored out — whose doc-comment and V227Test's truth table name the two-pane (section, no-leaf) fall-through to the root exit as DELIBERATE: the home list is co-visible, so there is no hidden level to step back to. No behaviour change there; the pin exists so the next audit does not re-flag it. The audit's remaining observation (Back not clearing a typed settings-search query on the home pane) was not in the rulings and is untouched. **Device note:** the back behaviour itself is composable dispatch — code + executing tests prove the transition logic and the wiring; Barney's acceptance below carries the two device checks.

### S-CORE — Core re-vendor: BookCore 0.9.0 → 0.11.0 (FOLDED IN, two landings)

**Fold verdict: FOLDED — safe at this build's stage, on the evidence below, for BOTH landings.** The tree stood at 0.9.0 when this build started (v226 shipped it) and advanced to **0.10.0** while the build was in flight (the Fleet-Security brick, `FLEET-SECURITY-HANDOVER.md`), and then to **0.11.0** at 19:52 on 28 Dec, mid-seal (its two named sections are recorded in BookCore's own version doc). As in v226, the Launcher compiles the shared core from the live tree (srcDirs), so the honest choice was to carry the re-vendor as a named, disciplined section — sealing on a stale pin against a newer-compiled tree would have been the dishonest outcome. **What 0.10.0 is:** ONE new module file, `FleetSecurityCore.kt` in profile-sync — `classifyFleetSecurity` (fleet-event classification: silence for routine rotation, one calm NOTICE_NEW_DEVICE for a new device, the single WARNING_UNEXPLAINED_KEY_CHANGE class for an unexplained key change, all evidence-only over the lineage the fold already trusts) and the device-integrity verdict (`deviceIntegrityVerdict` + the canonical wording constants, carried in the core so no app paraphrases them). **Classification only: no ingest/fold/verify change, no persistence, no persisted-format change, no new artefact form.** **What 0.11.0 is, for THIS app:** §A SecurityCore lands in its own `security-core` module, which is **not in this app's source set** — v227 does not consume it; the Launcher's SecurityCore consumption and the caller-check F1/F3 fixes remain Sync-build work under HQ consolidation, exactly as the Messenger gate checklist recorded. §B FeedbackCore lands in profile-sync, which this app DOES compile: a dedicated "explicit-feedback" record class with its own last-writer-wins fold and a precedence gate ahead of learned weights, wired additively (parse fallback, ingest exemption, stateRecords exclusion, selectUpdates carriage, planPull serving) — no shipped app emits explicit-feedback records, so the class is compiled and inert in this build; nothing about existing categories' behaviour changes.

**Frozen discipline (the fold's STOP condition — not triggered, checked for both landings).** Verified FROM THIS SIDE: all 17 pre-existing vector files are md5-identical to the fleet-security brick's own baseline (`scratch-fleet-security-baseline-md5.txt`, struck on the post-0.9.0 tree before the brick's Phase 2 edits) — `md5sum -c` passes on every file (classifier, describetier, designtokens, intent, itemrank, keyrotation, learning, lineage, logform, predictive, profilesync, releasestate, rendezvous, search, storetrigger, sync, vocabulary); and after the 0.11.0 landing, all 18 files of ITS baseline (`scratch-0110-baseline-md5.txt` — the 17 plus fleetsecurity) are likewise md5-identical — `md5sum -c` re-run from this side at 20:57 on 28 Dec, every file OK. The bricks' own new suites (fleetsecurity-vectors.txt, 66 lines; securitycore-vectors.txt; feedback-vectors.txt) and their full regressions are Engine-side records; the app suite below additionally executes the compiled core throughout (the v222–v226 sync tests all run against the 0.11.0-compiled sources). **App-side shape:** no app code changes and NO surfacing — the "Your devices" surface, the new-device notice and the integrity notice are S-NOTICE, commissioned for the Sync build; this section is the re-vendor + contract proof, exactly the v226 S2-core shape. **Executing (V227Test, 3):** `coreVersionIs0110` (the shipped version, pinned by this build's own test), `fleetSecurityClassificationExecutes` (healthy fleet silent incl. own-identity suppression; a verifying stranger → exactly one NOTICE with null displayName; an identity carrying a known peer's agree key under a new sign key with no rotation record → exactly one WARNING naming the peer and the observed identity) and `deviceIntegrityVerdictExecutes` (incomplete probe → UNKNOWN whatever was passed; completed + no signals → CLEAN; completed + a signal → APPEARS_COMPROMISED carrying the observed set and the core's canonical compromised wording verbatim). **Disclosed re-oracles:** the core-version pins move 0.9.0 → 0.11.0 — V196Test.coreVersionRecorded (assertion value), V215Test/V224Test/V225Test/V226Test coreVersionIs090 RENAMED coreVersionIs0110 (V226Test's carries the two-landing fold note). No behaviour assertion was altered anywhere.

### Suite, artefacts, verification

**Suite — sealed on the laptop (Gradle test executor), split accounted plainly.** Laptop `:app:testReleaseUnitTest` (48s): **1024 run, 31 failed**. The 31 = **the named 12-failure baseline VERBATIM** (LogicTest.noUntranslatedTrKeysV60, V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey, V160Test.pairedDeviceLastVerifiedRoundTrip, V163Test.visualWindowNeverTouchable, V164Test.dotsWindowed, V164Test.thresholdAndVersion, V166Test.capsuleFullyOpaque, V168Test.solidOpaqueEveryTheme, V170Test.solidArgbEveryTheme, V177Test.versionIs183, V178Test.versionIs184, V179Test.versionIs185) **+ 19 environmental failures**, every one a source-scan pin in an older test class whose file discovery does not resolve in the Windows layout (V205Test.proxyExistsOnlyForTheReplySpan; V209Test.pinHomePassesNoPlan; V212Test ×2; V213Test ×3; V215Test.monochromeIconIsVariantC; V216Test.syncEntryPointsConsultSafeModeGate; V217Test.searchPathWiringPins; V222Test.step0PackageParsesVerifiesDecrypts; V225Test ×5 S2 pins; V226Test ×3 pins) — the trial's known family (LAPTOP-BUILD.md), expected and pre-accounted in the resumption brief. **VM confirmation (the brief's prescribed remedy):** those exact classes re-run on the VM via the JUnitCore harness against the final tree — V205/V209/V212/V213/V215/V216/V217/V222/V225/V226 + V227Test: **180 run, 0 failures**. V227Test itself passed IN FULL on the laptop (its `src()` carries the laptop root, added for exactly this) — S-SEARCH, C1–C8, S-BACKFIX and S-CORE all green in both environments. **Effective suite verdict: 1024 run / 12 failures = the named baseline verbatim, ZERO new** (1001 at v226 + V227Test's 23). The core-version pins pass on the laptop because the core was synced at the shipped version (0.11.0) — the trial's mismatch family did not recur. Where each family ran: executing/behaviour tests — laptop (full suite) AND VM (targeted); source-scan pins — authoritative run on the VM, environmental failures on the laptop named above.

**Artefacts.** Commit `edb5608` on branch `v202` (pushed; this HANDOVER lands as a follow-up docs commit on the same branch — stated plainly, the code commit is the sealed tree). **APK** (laptop-assembled, 4m 23s): `~/workspace/fold-duo-launcher/out/book-launcher-v227.apk` — 7,111,789 bytes, SHA-256 `93e2ff5c8b6eeb6f42f4ae7c4a7c4d5ab87dc7753d752b04f7c6d6791d01e7a4`; signer verified ON THE VM: cert SHA-256 `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc` = the sideload pin; package `com.walhsys.foldduo`, versionCode 233, versionName 0.227.0, minSdk 31 — direct install-over v226. **AAB** (bundled on the VM, upload key — the keystore never leaves the VM): `~/workspace/fold-duo-launcher/out/book-launcher-v227-play.aab` — 7,304,164 bytes, SHA-256 `f544e21aceef834337563b146c0765c1d88b95e8b82f68e7a3237cfec062df99`; `jarsigner -verify` passes. GitHub release v227 carries both files. **Laptop timings:** assemble 4m 23s, suite 48s (both 28 Dec, inside the window; all laptop work closed at 21:02 — artefacts and test results pulled, nothing left running). No new permissions, no new pref keys, no persisted-format changes. Sideload-only: NOT pushed to Play — Barney's verdict gates it.

### Barney's acceptance

**S-SEARCH (the search panel — provider mode):**
1. Open search on Home, switch to the provider (Google) mode, type a query of 3+ letters: web results stream in from DuckDuckGo + Bing together; when it settles the header reads "N of 2 engines answered" (sometimes honestly "1 of 2" — an engine can challenge us, and its cooling-off is by design).
2. If the panel comes back thin, a one-tap row offers your chosen provider for the same query. If you have never chosen a provider anywhere, there is NO fallback row — check there is no dead button.
3. Settings › Intent Engine: the Intent Search block states which engines are on by default and that a third seat is pending; the enable + opt-in switches work as before (Qwant carries its "success not verified" wording).
4. Panel safety: predictive rows, concept taps, exact-name app on top, the store row and first-tap behaviour are all as v226 — nothing about the panel's touch should feel different.

**S-CONTRAST (light schemes — the device verdict the study owes):**
5. In the `light` scheme: the dock over your wallpaper — white icons (Gmail, Muse) should now read as tiles on a soft grey plate, not glyphs in white; the dock itself has a visible edge.
6. App Library, `light`, both hosts (in-app page AND the pop-up overlay over another app): category cards read as surfaces with an edge and a soft shadow; white icons inside the cards read on their plates. In-app, your wallpaper wash is unchanged underneath.
7. Same two checks in `glasslight`, and one Material You light palette of your choosing.
8. Any dark scheme: everything should look EXACTLY as v226 — the dark values are pinned; report any difference as a defect.
9. If you use them: the dock's frameless mode still shows no frame at all, and the element-darkness slider still darkens the dock/tiles/search proportionally.

**S-BACKFIX (settings back behaviour):**
10. Settings › Privacy › Wipe my data: pick a level, continue to the identity check, then press Android Back — you should land back on the choices screen with your level and choices intact (before this build, Back left the page entirely and discarded them). Same check from the level-3 "type WIPE" step: Back returns to the choices screen.
11. Hidden apps: start setting a PIN, then press Back — the PIN setup closes and you stay on the hidden-apps screen; Back once more leaves as before.

**One observation to convict or clear (HQ ruling, 28 Dec 20:12):**
12. **Settings screens' top edge under the status bar: check whether the top of the Settings pages clears the status bar by their page design, or whether anything collides/draws under it.** Background, stated honestly: the Settings shell runs edge-to-edge with no WindowInsets consumption in the Settings path — that is the structural fact, but no blind fix is commissioned for an unconvicted visual; your eyes on this build convict or clear it. (If it ever needs the structural fix, it is already placed: the drawing-spec rebuild will carry an explicit insets contract as a named spec line.)

**S-CORE:** nothing to test directly — no surface changes. A fleet sync sanity check (a Vault change reaching the Launcher) is enough; the classification surfaces arrive with the Sync build's S-NOTICE.
# Boo(k) Launcher handover - v226 (0.226.0 / 232)

## v226 — THREE sections: S1 the Library background fix, S2-capsule the taskbar-pancake travel fix (folded in), S2-core the BookCore 0.9.0 re-vendor (folded in)

**Commission shape.** S1 commissioned by HQ (28 Dec) on the trace at `~/workspace/ecosystem/audits/launcher-v225-library-background-trace-2026-12-28.md` (read in full first, per the commission). Two further sections were folded in under the consolidation rule while the build was in flight: S2-capsule (HQ, 28 Dec 15:12, on the on-device conviction of the taskbar-pancake travel) and S2-core (HQ fold-ins, 28 Dec 14:45 and 17:45 — Barney: "If anything shipping currently with a core which is older than what has just come out in the meantime fold it in if it is safe to do so"). **Fold verdicts: S2-capsule FOLDED (integrated cleanly on the convicted path); S2-core FOLDED (safe at this build's stage — see its section for the discipline evidence). The shipped build carries BookCore 0.9.0, the newest core.** versionCode 232 / 0.226.0, direct install-over v225, package `com.walhsys.foldduo`, pinned certs. **DEVICE-UNPROVEN — Barney's acceptance is scripted at the end of this record. NOT pushed to Play** (his verdict gates it).

### S1 — The Library background fix (Barney's ruling: Home's treatment for the Library)

Scoped exactly by the trace. **(1) The backdrop is deleted.** `AppLibraryPageInner`'s root no longer paints v118's private layer (`theme.sheetSolid` at `librarySheetBackdropAlpha` — 0.94 in light schemes, 0 in dark): the root is the same `BoxWithConstraints(Modifier.fillMaxSize())` with the same children, insets, content padding, grid, dock and search geometry — nothing moved, resized or re-placed (layout freeze held in full). `LauncherRoot`'s full-window Home background (transparent window, `FLAG_SHOW_WALLPAPER`, the resolved scrim/wash gradient — or the scheme gradient when wallpaper is off) is now the Library's background too, so the wash covers the whole window: status/nav bands and the dock rail included, because the root layer already spans them. **(2) The coupled colour-only item.** `libraryLabelColor` / `libraryDimColor` no longer key to `sheetSolid` luminance (the other half of v118); they ARE `homeText` / `homeDim` — the Home family, which already accounts for scheme and the background-tint slider. Both v118 helpers (`librarySheetBackdropAlpha`, `labelDarkOnSurfaceLuminance`) are deleted with the backdrop; HomeData.kt carries the recorded history in their place. **Dark schemes: no change** — executed, not asserted: V226Test re-derives the old v118 rule inline and proves it already fell through to homeText/homeDim for every dark scheme (duo, bookdark, blue, darker, AMOLED, glassdark) and for dark Material You, so the family move resolves identically there; glass levels and light/dark Material You are executed in the family tests across the whole scheme set, tint-slider legs included. **Out of scope, untouched:** the overlay host (`LibraryOverlayActivity`) and its own opaque backdrop — a separate host decision, exactly as the trace separated it; the capsule, home and dock (reference surfaces) untouched.

**S1 tests (V226Test, 6).** Executing: `libraryLabelsFollowHomeFamilyEveryScheme` (label/dim == homeText/homeDim for all nine named schemes + the glass umbrella in both registers + both tint directions), `darkSchemesUnchangedFromV118Rule` (the re-derived old rule vs the new properties, per dark scheme), `materialYouLabelsFollowHomeFamily` (real light/dark dynamic palettes; the dark register also matches the old rule exactly). Pins, labelled: `libraryBackdropRemovedPin` (no `librarySheetBackdropAlpha` reference in MainActivity.kt; neither helper defined in HomeData.kt; the Library root's fillMaxSize shape intact), `overlayHostBackdropUntouchedPin` (the overlay still paints from `libraryBackdropAlphaStops`). **Disclosed re-oracle:** V118Test.lightLibraryContrastAuto loses its five assertions on the two deleted helpers (the functions no longer exist); its handle-palette assertion stands, and the removal is recorded in the test's own comment. **Device check owed (named in the acceptance below):** the original v118 case — labels readable over a DARK wallpaper in a light scheme — is now Home's own case (same wash, same text family Home uses) and is device-side evidence, not something a JVM test can settle.

### S2-capsule — The taskbar-pancake travel fix (FOLDED IN; convicted path only)

**The conviction (trace `launcher-v225-taskbar-pancake-travel-trace-2026-12-28.md` + Barney's 15:11 capture).** A taskbar window add ends in `IslandOverlayService.raiseNow` → `raiseAboveTaskbar()`. While the standing window presented the pancake, the raise took the standing-presenting branch's `rebuildWindows()`, which flips `standingPresents` to false (the v213 shape: "the small kinds are the sheet window's until the next landing") — so the rebuilt SHEET window presented the pancake at its own placement derivation: the pinned-edge branch, explicit X from the dock-edge latch. The capture discriminates exactly as the trace predicted: before the trigger the pancake sat canonical (94×189 @ 2354,108, gravity 53, latch populated at edge 2356); the rebuild birthed it under **gravity 51 at 2262 — 92px inward** (capsuleExplicitXPx(2356, 94) = 2262); the sheet's layout then re-latched edge 2356 from location 2262 (self-confirming), so the travelled spot was held for the whole span; the Launcher round trip restored 2354 via Hidden → Pancake = ShowStanding. The latch's 2356 was itself measured off a wider sheet window whose gravity placement inset it — the width-dependent inset the v150/v151 record names.

**The fix (inside the capsule service's raise response + presenter bookkeeping, as commissioned; nothing else).** (a) **Hand-back:** when the standing window was presenting a small kind, the raise now restores it in the same beat — the pure decision `capsuleRaiseRestoresStanding(standingPresentsBefore, appliedKind)` is computed before the rebuild, and after `rebuildWindows()` the new `restoreStandingPresenterAfterRebuild()` syncs the standing window with `standingWindowParams` (the canonical gravity form: `capsuleStandingAnchorForm` — gravity TOP|dock-side, x = 0) while it is still hidden, sets `standingPresents = true`, and lets `applyTarget`'s visibility sync name it the presenter (sheet GONE, standing VISIBLE) in the same synchronous beat — so the rebuilt sheet window never presents a small kind at the travelled placement, and the rebuild keeps only its z-order purpose. The deferred-raise path (pendingRaise at a settle) runs the same function and is covered by the same fix. A missing standing window leaves the sheet presenting (the pre-v226 shape — never worse). (b) **The latch gate:** `capsuleDockEdgeLatchAccepted` gains the presenter fact (`sheetPresents`, appended parameter): a layout may write the dock-edge latch only while the sheet window IS the presenter; the listener passes `appliedPresenter() == Sheet`. A GONE sheet sitting at a rebuild's travelled birth placement can therefore never rewrite the latch from that position — the travelled rewrite is closed structurally, not by timing. **Scope held:** the taskbar window untouched (settled rule); the home capsule untouched (reference surface); the minimal↔pancake morph and §74 untouched; solid black, no transparency, as always. The rebuild's OTHER two callers (ACTION_RESTART / stale-windows) deliberately keep the v213 shape — the commission scoped the fix to the raise response, and those paths re-derive through refresh and the crossing machinery; named here so the boundary is explicit, not silent.

**S2-capsule tests.** Executing (V226Test, 4): the decision truth table (only a standing-presented Mini/Pancake restores); the filmed arithmetic at the capture's own numbers (explicit X from latch 2356 = 2262; the self-confirming re-latch 2262 → 2356; the canonical form (53, 0) for a right dock and (51, 0) for a left dock; gravity-flush dock edge = the surface edge 2448; the left-dock mirror); the latch gate at the filmed reading (the travelled reading passes EVERY pre-v226 acceptance check with sheetPresents = true and is rejected with sheetPresents = false — the presenter fact is the only rejector — while a settled presenting reading still latches). Pin, labelled: `raiseRestoreGluePin` (the decision is wired in the raise branch, the restore helper exists, the listener passes `sheetPresents =`). **Mechanical call-site update (not a re-oracle):** V207Test's `latch(...)` helper gains a `sheet: Boolean = true` parameter for the extended core signature — every assertion in that file was written for a presenting sheet, so no expected outcome changes. **Disclosed re-oracle:** V204Test.overlayInstrumentationIsGatedAndVisualOnly's `syncWindowParams(` call-site count 9 → 10, recorded in the test as a v226 SUPERSESSION in the v213/v214 precedent's own form: the restore syncs the standing window while hidden through the SAME single choke point, and the invariant the pin protects — exactly ONE `wm.updateViewLayout` in the file — is untouched and still asserted immediately above the count.

### S2-core — Core re-vendor: BookCore 0.8.0 → 0.9.0 (FOLDED IN)

**Fold verdict: FOLDED — safe at this build's stage, on the evidence below.** The tree stood at 0.8.0 when this build started (verified by reading BookCore.kt at the build's start, per the 14:45 fold-in's check) and advanced to **0.9.0** while the build was in flight (the Bridge-Expiry brick, landed 16:56 per HQ's 17:45 note). Because the Launcher compiles the shared core from the live tree (srcDirs), the choice was never whether the bits would be compiled — it was whether the section could be carried honestly: named, disciplined, and proven. It could, so it is a named section here rather than a silent ride-along; the alternative (sealing on a stale pin against a 0.9.0-compiled tree) would have been the dishonest outcome. **What 0.9.0 is** (BookCore.kt's own version record): the §4.3 bridge-expiry decision surfaces land in profile-sync — `bridgeExpiry` (per-peer EXPIRABLE / WAITING-ACK / STRANDED eligibility from the log's ack state, the two-release-cycle arm an explicit caller input) in KeyRotationCore, and `destroyLegacyWrapPermittedAtExpiry` (the expiry-era successor verdict) in WrapMigrationCore, beside the untouched `destroyLegacyWrapPermitted` (≡ false, the cutover-pass policy). Pure decision functions: **no new log record type, no ingest/fold/verify change, no persisted-format change.**

**Frozen-vector discipline (the fold's STOP condition — not triggered).** From this side: EVERY vector output file is md5-identical to the bridge-expiry brick's own baseline (`scratch-bridge-expiry/baseline-md5.txt`, struck at its landing) — and, independently, to the earlier convergence baseline (10:33) and the token-parity baseline (11:26): `keyrotation-vectors.txt` is byte-identical across all three snapshots and the current file (md5 `60a92969…`), and the full convergence-baseline check passes on all 15 files it covers. **No existing output moved; nothing was re-frozen.** Two honest qualifications: (1) the bridge-expiry baseline shows ONE mismatch — `mains/KeyRotationVectorMain.kt`, a vector-GENERATOR main (harness code): not a vector output, and not compiled by this app; every output it generates is byte-identical, so the discrepancy cannot reach the shipped build, and it is named here rather than smoothed over. (2) Engine's `baseline-check.log` for the brick is empty (0 bytes), and a full local `run-vectors.sh check` re-run was not attempted under fleet-wide VM contention — this section's from-this-side proof is the md5 byte-identity above plus the app suite executing the compiled core's consumed surfaces (the v222/v224/v225 sync tests all run against the 0.9.0-compiled sources in the suite below), the same method v225's S1 rested on, stated in the same terms.

**App-side shape.** No app code changes: the Launcher does not consume the two new surfaces yet (adoption is a later build's choice, as DesignTokens was in 0.8.0); the re-vendor is the compiled tree + the version pins + proof at the seam. **Executing (V226Test, 2):** `bridgeExpirySurfaceExecutes` (null rotation → not permitted; a silent peer at cycle 0 is WAITING_ACK and blocks; at BRIDGE_EXPIRY_MIN_CYCLES the same peer is STRANDED and expiry is permitted, the peer named in strandedPeerIds; a removed peer is EXPIRABLE and never blocks) and `wrapExpiryPolicyExecutes` (the cutover policy still ≡ false even for a fully-ready state; the successor verdicts in gate order — SELF_TEST_OUTSTANDING dominates, then BRIDGE_INCOMPLETE, then PERMITTED). **Disclosed re-oracles:** the core-version pins move 0.8.0 → 0.9.0 — V196Test.coreVersionRecorded (assertion + chain comment extended), V215Test.coreVersionIs080 RENAMED coreVersionIs090, V224Test.coreVersionIs080 RENAMED coreVersionIs090 (its 0.6.1 behaviour pins unchanged and executing below against 0.9.0), V225Test.coreVersionIs080 RENAMED coreVersionIs090 (its 0.7.2 executing tests unchanged). No behaviour assertion was altered anywhere.

### Suite, artefacts, verification

- **App suite: 1001 run / 12 failures = the named baseline verbatim, name for name, ZERO new.** 1001 = 989 (v225) + 12 (V226Test: 6 S1, 4 S2-capsule, 2 S2-core). The named 12: LogicTest.noUntranslatedTrKeysV60, V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey, V160Test.pairedDeviceLastVerifiedRoundTrip, V163Test.visualWindowNeverTouchable, V164Test.dotsWindowed, V164Test.thresholdAndVersion, V166Test.capsuleFullyOpaque, V168Test.solidOpaqueEveryTheme, V170Test.solidArgbEveryTheme, V177Test.versionIs183, V178Test.versionIs184, V179Test.versionIs185. The suite ran ONCE at sealing (per the build-queue standing rule, 28 Dec 18:05; the in-flight assemble/bundle phase was exempt and finished end-to-end; load was falling by then — 1-min average 2.88 at 18:06 after a contended day).
- **Sideload APK:** `~/workspace/fold-duo-launcher/out/book-launcher-v226.apk` — 7,095,401 B, SHA-256 `ab5ef01f231de34442334a9c8912134d927d4ab240bdf8ebcb44e4665bce93ba` (verified by reading the shipped file), signer cert = the pin `b0421d87…25abc`, badging package `com.walhsys.foldduo` versionCode 232 versionName 0.226.0, single classes.dex; the compiled core string in the dex reads 0.9.0 (S2-core carried in the artefact itself, not just the sources).
- **Play AAB (for the record — NOT submitted):** `~/workspace/fold-duo-launcher/out/book-launcher-v226-play.aab` — 7,291,389 B, SHA-256 `d682c5bb8ef8c5b432db695a2d1e53a5845ee87ffe9745c4748989823db00702` (verified by reading the shipped file), upload cert `7e:04:7e:da:…:0b:46` — the Play upload key, as required for the Closed Alpha channel.
- Changelog EN+HU (Changelog.kt + CHANGELOG.md) and docs/play release-notes updated to v226 (all three sections in both languages). Committed and pushed to `v202`; GitHub release v226 carries the APK + AAB.
- **Build notes (environment, stated plainly):** this build ran through repeated fleet-wide VM contention, two service restarts and two killed release attempts (the first was killed before the capsule fold and discarded; the second was sigtermed ~17 minutes in and re-run end-to-end — no artefact was produced by an interrupted run; the shipped artefacts come from the one uninterrupted final run). One spurious test run is recorded for honesty: after a restart wiped /tmp, the suite was run once against the STALE harness classpath copy and produced 7 environmental failures (NoClassDefFoundError on Compose runtime classes); the classpath was regenerated via the dumpTestTaskCp task, the harness copy refreshed (21,894 B vs the stale 17,624 B), and every one of those tests passes on the correct classpath — the failures were the harness copy's staleness, never the code's. Compile warnings: none new (the V226Test nullable-receiver warning is the same pattern V225Test carries).

**Acceptance (device, Barney's).** (1) **Library background (S1):** in a light scheme, the Library shows the wallpaper through the whitened wash, edge to edge — including under the dock area and in the status/navigation bands; labels readable, INCLUDING the v118 case: light scheme over a **dark wallpaper**. Check a glass-light scheme and one Material You seed the same way, and with the background-tint slider moved. Dark schemes: the Library should look exactly as before. (2) **Capsule travel (S2-capsule):** over another app, let the capsule pancake; trigger the taskbar (summon the bar / Library rail) — the pancake stays at its anchored edge, no inward jump; trigger it again during the same span — still anchored; expand and re-pancake if you like, then trigger again. The home capsule is untouched, as always. (3) **Regressions:** the Likely shelf scrolls inside the search panel as one surface; top-row first taps land from the first tap; the v225 settings finish and scheme separations unregressed; a fleet sync sanity check (the core is 0.9.0 now — additive decision surfaces only, no behaviour change expected anywhere).

# Boo(k) Launcher handover - v225 (0.225.0 / 231)

## v225 — THREE sections: S1 core re-vendor (landed as BookCore 0.8.0), S2 the design refresher + S2-delta, S3 Izzy's Library-grid trace (no patch)

**Commission shape.** HQ commission 28 Dec 11:25, three separately-reported sections, plus five binding steers folded in during the build (scheme addendum, Guard 6 customisation, the scheme addendum document C1–C8, the layout-freeze guard, the cosmetics-only umbrella, and the delta addendum). versionCode 231 / 0.225.0, direct install-over v224, package `com.walhsys.foldduo`, pinned certs. **DEVICE-UNPROVEN — Barney's acceptance is scripted at the end of this record. NOT pushed to Play** (his verdict gates it; Play stays on v222). No escape hatch was needed for any section: S1's commissioned content is in, S2-delta folded in cleanly as a named sub-section, S3 concluded no-patch by its own rule.

### S1 — Core re-vendor: commissioned 0.7.2, landed 0.8.0 (tree advanced mid-build — disclosed)

The Launcher compiles the shared core from the live shared-core tree (srcDirs). At this build's start the tree stood at BookCore 0.7.2 (0.7.0 Brick C rotation surface, 0.7.1 the rotation-scan guard — category checked BEFORE any crypto in `verifiedRotation`/`rotationAckFromUpdate`, 0.7.2 the Convergence Amendment's lineage-resolved fold: `LineageCore.WriterLineage`, `LogCore.stateRecords()`/`compacted()` resolving writer contests by verified rotation lineage position with the legacy deviceId string rule as fallback; the two-arg `compareRecordWriters` byte-identical). While the build was in flight the tree advanced to **0.8.0** — the token-parity brick (DesignTokens data/API in intent-core, additive only, "frozen output unchanged, no persisted-format change" per BookCore.kt's own version record). The build therefore lands 0.8.0. This is reported, not absorbed silently: the 0.7.2 content the commission named is present and is what S1's executing tests exercise (below); 0.8.0 adds nothing behavioural for this app (the Launcher does not consume DesignTokens yet — adoption is a later build's choice).

**Frozen-vector discipline (the commission's STOP condition — not triggered).** From this side: `md5sum -c scratch-convergence/baseline-md5.txt` over the vectors directory — **all 15 pre-existing vector files byte-identical** to the pre-amendment baseline; `lineage-vectors.txt` and `designtokens-vectors.txt` are new additive files (22 files total now). Engine's own convergence final check log ends ALL VECTOR CHECKS PASSED (lineage 39 reproduced). **Honest limitation:** a full local `run-vectors.sh check` re-run from this side was started twice and abandoned under fleet-wide VM contention (~30 min without completing; processes killed to free CPU for the app build) — the core-side proof is Engine's executed check plus this side's md5 byte-identity verification, NOT a completed local re-run. No existing output changed; nothing was re-frozen.

**S1 executing tests (V225Test, 6, all passing).** `coreVersionIs080` (pin, see re-oracles). Branch-A fixture — legacy deviceId string-greater than the canonical (post-rotation) deviceId, generated by looping `generateSoftwareIdentity` until the ordering holds; rotation via `buildRotationUpdate`; competing records via `createSyncUpdate` (category shared.passwords, id pw1, one updatedAt): `foldWithoutLinkKeepsStringRule` (no rotation record in the log → the legacy string rule still crowns the legacy copy — the fallback is byte-identical behaviour); `foldWithLinkCrownsCanonicalOnBranchA` (WriterLineage positions 0/1, sameLineage true; through `SyncLog.stateRecords()` the canonical copy wins); `postRotationTombstoneWinsTheTie`; `lineageSurvivesCompaction` (`compacted(1)` keeps the verdict); `wholeLogScanFindsRotation` (0.7.1 guard path: `latestRotation` over a whole mixed log).

**Disclosed re-oracles (S1).** V196Test.coreVersionRecorded assertion 0.6.1 → 0.8.0 (chain comment extended through 0.7.2 → 0.8.0); V215Test.coreVersionIs061 RENAMED coreVersionIs080; V224Test.coreVersionIs061 RENAMED coreVersionIs080 (its 0.6.1 behaviour pins unchanged); V223Test.versionIs224 RENAMED versionIs225 (current-build pin, per the v223/v224 precedent; asserts 231 / "0.225.0" / 231).

### S2 — The design refresher, Launcher sections (finish only)

Sources: menu-design-refresher-scoping-2026-12-28.md §5 + §2, AS CORRECTED by refresher-scheme-addendum-2026-12-28.md (C1–C8 override), plus the full-ui-finish-audit-2026-12-28.md Launcher items. Landed across the FULL scheme set (dark, light, glass/glasslight/glassdark at their levels, Material You expressive). Files touched: MainActivity.kt, ThemeChooser.kt, VisualSettings.kt, SetupWizard.kt, Tutorial.kt, LibraryOverlayActivity.kt, Backup.kt, IntentUi.kt, LibraryEdit.kt, SafetyNet.kt, UserCategories.kt, Wipe.kt.

- **L1** soft depth — `shadowElevation` added to SettingsCard, the category card, the gear placeholder card, the Intent Engine children card (MainActivity.kt) and the wizard cards (SetupWizard.kt); tier raised 1.dp → 3.dp by S2-delta §4 (below).
- **L2** radius convergence — settings/wizard cards 24dp → 20dp (SettingsCard shape+border, category card shape+border+frostedGlass radius 24f → 20f, gear card, intent children card; wizard PermissionCard + capsule-intro card; SummaryCard was already 20 and gained shadow only). `DuoTokens.cardRadius` untouched (no usages). Home/dock/capsule radii untouched — reference surfaces, out of scope.
- **L3 (per C1)** — `.frostedGlass(theme, 20f)` added to SettingsCard and the two wizard cards. The modifier no-ops outside glass schemes; under Material You there is no L3 by design (C1) — L1's border+shadow is the whole depth story there.
- **L4 (per C4)** — SETTINGS category wells (SettingsCard 30dp circle, CategoryPane 40dp circle): saturated `settingsCategoryColour` solids + white glyphs → `theme.iconBg` fill + 1dp `theme.border` ring + `theme.onSheet` glyph — the theme's own role in every scheme. `settingsCategoryColour` itself left in place. **Boundary held:** NOT extended to user-created Library categories (user-chosen colour) — any such proposal is a conflict for HQ, not made here.
- **L5 (GUARD form)** — SettingSwitch colours ONLY via `SwitchDefaults.colors(...)` (accent/onAccent checked; chipBg track, onSheet@.6 thumb, border unchecked). On/Off text and merged Role.Switch semantics byte-identical.
- **L6** — family slider colours (`SliderDefaults.colors`, accent thumb/track, border inactive) at the four MainActivity sliders and ThemeChooser's BackgroundTintSlider. Ranges/steps/defaults untouched.
- **L9 (per F6)** — category-list divider: `theme.border` under glass schemes and Material You, `onSheet@.08` elsewhere; 68dp inset kept.
- **L11 (cosmetic remainder)** — segmented control track `nestedCardBg` → `theme.chipBg`; selected fill animated via `animateColorAsState(..., expressiveEffects())`. Padding component stopped (below).
- **LD-1** — the one themed dialog finish (containerColor = sheetSolid, onSheet title/text colours, 28dp shape) applied to every plain/partial AlertDialog: MainActivity battery (3661), remove-page (9577), gesture prompt (9638, shape only — already coloured), reset-dock (17144); Backup pending/import; IntentUi ×3 (reset Intent Engine, revoke device, Why-this); LibraryEdit delete-category; SafetyNet ×3; UserCategories delete-category; Wipe wipe-now. AppLock.kt:196 and DiscoverFeed.kt:882 were already fully themed — untouched. Content/buttons/order unchanged everywhere. Under glass the container is sheetSolid (.94/.96) per the addendum's LD-1 rule.
- **LT-1** — Tutorial contents rows 16dp → 20dp (clip + accent border), "Works better together" row 16 → 20, TutorialMock frame 30dp/2dp → 28dp/1dp. MockPage/MockTile internal 16dp clips left (mock illustrations' internals, not surfaces).
- **LL-1** — LibraryOverlayActivity tile clips 14dp → 16dp (two sites).
- **LS-1** — search scrim (MainActivity.kt:14941): flat black @ .45·morph → `Brush.verticalGradient(gradientTop, gradientBottom)` at the same .45·morph alpha. Alpha curve/timing unchanged (GUARD).

**STOPPED under the layout-freeze guard** ("Functionally all apps need to stay the same and all objects need to stay the same place" — spacing, size and type size are layout; each item applied-then-reverted or never built, reported here per the guard, never resolved by moving/resizing):
- **L7 STOPPED.** The applied form (settings screen title 24sp → 20sp + letterSpacing −0.1) was REVERTED to the shipped 24sp verbatim. The broader L7 (full token type-scale migration + Roboto Flex plumbing) is deferred as a named tranche for a future commission.
- **L8 STOPPED.** The 24dp group rhythm is spacing = layout: SettingsCard vertical padding 6dp → 12dp was applied and REVERTED to the shipped 6dp.
- **L10 STOPPED / NOT BUILT.** The in-content 320ms settle on section changes (fade+slide) moves content. The Settings window transition stays 0 — source-verified (SettingsActivity.kt:73–76 `overrideActivityTransition(..., 0, 0)`), and pinned in V225Test.
- **L11 padding component STOPPED.** Track padding 3dp → 4dp (and the segDp formula −6f → −8f) applied then REVERTED (3dp, −6f). The cosmetic remainder (chipBg track + animated fill) shipped.
- **LW-2 STOPPED.** Wizard type sizes reverted verbatim (StepHeader title 27sp/SemiBold/33 lineHeight, body 15sp/22, "Meet the family" title 27sp SemiBold). LW-1 (radius/shadow/wash) shipped.

**C5 partial (named).** Shadows land as M3 platform surface shadows at the token tier; the light-register navy-tinted shadow colour values are not separately implemented — platform shadow is the approximation. Glass ordering (border + wash first, shadow second) honoured by construction.

**Guard 6 check (customisation).** Nothing shipped removes, merges, demotes, hides or defaults-off any user-facing option; switch/slider ranges, steps, defaults and live previews untouched; scheme set and palette set whole. **Screenshots:** the addendum asked for section screenshots incl. one glass variant + one Material You seed — this environment has no emulator or device, so none could be produced; Barney's device pass is the evidence. Stated plainly rather than papered over.

### S2-delta — FOLDED IN (refresher-delta-addendum-2026-12-28.md; Barney: "Make scheme differences clearly visible")

Folded in as this named sub-section under the consolidation rule — values-only, same files, no clean-integration problem arose. §1.3 re-targets in `duoThemeBase` (MainActivity.kt): **bookdark** bg 0D0F1A → **14112E**, surface 171A2B → **201B42**; **blue** bg 070D18 → **04102A**, surface 0E1626 → **0A1C38**; **glassdark** surface role adopts RGB **26282E** (was the Browser variant tone 23252B; sheet already 26282E; alpha .94 pinned); **book-light** bg F6F7FB → **E8EBFF**, surface FFFFFF → **EFF1FF**; **glasslight** bg → **E2E8F0**, surface F7F7F9 → **F4F6F9**. Role mapping for this app (named, per §1.4): surface role = `sheetSolid`; bg role = `gradientBottom` (the field's bottom stop — the Launcher bg is a gradient field and §1.4's recorded deviation excludes the field from the flat bg floor; book/blue also move islandBg + scrim stops to the new bg and tileCellBg to the new surface; variant roles — dockBg/chipBg 1F2338 etc. — do NOT move). Duo unchanged (the reference scheme); AMOLED unchanged (pure black is its identity). All glass alphas pinned unchanged (§2; the .78 sheet is the family's named exception, already shipped here). §3.4: no Material You derivation change for the Launcher (`materialYouTones` + platform dynamic already satisfy §3.2; System resolves on device). C8: the brand gradient (#5B63E6 → #159C88) untouched — no gradient recoloured; LS-1 uses scheme ambient stops. §4 finish-delta floor: settings/menu cards at `shadowElevation = 3.dp` (token elevation level 2) — the floor's Launcher carrier; the dialog tier is carried by the M3 dialog platform elevation + sheetSolid fill against the dimmed backdrop, named as the fallback rather than claimed as the token value.

**§5 assertions executed in V225Test (5 tests)** in the §1.4-sanctioned Launcher form: pair floors on sheetSolid/gradientBottom (book vs duo MCD 20/26, blue vs duo 17/22; every adjacent dark pair ≥ 16 surface / ≥ 12 bg); exact pins (bookdark 201B42/14112E, blue 0A1C38/04102A, booklight EFF1FF/E8EBFF, glasslight surface RGB F4F6F9 + field E2E8F0); glass alpha bytes pinned (glassdark sheet 199, sheetSolid 240, dockBg 184; glasslight sheet 209, sheetSolid 245 — Compose quantises alpha to a byte; 240/255 is the addendum's own "240 (.94)"); onSheet contrast ≥ 4.5:1 vs sheetSolid and vs gradientBottom for all nine schemes; Material You seed floors over the app's own palette table (9 seed palettes + seedless "system": every pair primary MCD ≥ 20, max(surface, primaryContainer) MCD ≥ 11, dark and light). **Assertion 13's muted leg NOT asserted from the JVM:** the Launcher carries muted text as alpha roles whose effective contrast is backdrop-dependent — device-side check, owed in Barney's pass below.

**Disclosed re-oracle (S2-delta).** V215Test.bookSchemeResolves pinned bookdark sheetSolid 0xFF171A2B and book-light sheetSolid White — precisely the values §1.3 re-targets. The pin now records 0xFF201B42 / 0xFFEFF1FF with the change in its comment; the new values are pinned executably by V225Test. (First full-suite run read 989/13 with this as the only new failure; re-oracled before delivery — final suite below.)

### S3 — Izzy's Library-grid tap case: TRACE FIRST — no conviction, NO patch

Re-audited against v224 code by the standing method. **Grid cells:** `SearchAppGrid` cells are essentially unchanged since v218/v219 (plain `combinedClickable`, dismiss-then-launch lambda) except v220 S3's instrumentation — the non-consuming Initial-pass down-observer (`search-grid-down i=<idx> x y`, cell-local px) and the Final-pass claim witness (`search-grid-cancel`) via `GridPressTrace` (SearchGridTrace.kt). Izzy's current Play build (v222) carries these lines. **Host separation, from code:** (a) MainActivity host — `Screen` has only Home/HiddenApps; the search sheet composes only when `screen == Screen.Home` (AnimatedVisibility, MainActivity.kt:4160) and Block D's gate (lines 4154–55) is the identical condition, so the convicted capsule-diversion mechanism is excluded on the grid too whenever the MainActivity sheet is open. (b) SearchActivity host — composes `SearchOverlay` with NO capsule surface anywhere in its composition (no CapsuleSurface/LauncherCapsule in SearchActivity.kt), so the mechanism never existed there. LibraryOverlayActivity's search entry delegates to SearchActivity. **Candidates:** C3 (drifting hold) remains convicted-as-designed (scroll-ancestor claim at offset 0). C2 remains ambiguous at the film's resolution. C1: IF Izzy's filmed session was the MainActivity host, it is explained by the same convicted mechanism v222 fixed (positional rhyme: first/topmost cell, same y-band as Barney's home-sheet deaths); IF the SearchActivity host, it remains unexplained by any in-code mechanism. **No new mechanism convicts on current code → NO patch for S3**, per the commission's rule. **Named evidence path:** on v222+ a recurrence is decidable from a diagnostics share — `search-grid-down` present/absent separates arrival from non-arrival; `search-grid-cancel` separates a scroll claim.

### Suite, artefacts, verification

- **App suite: 989 run / 12 failures = the named baseline verbatim, name for name, ZERO new.** 989 = 973 (v224) + 16 (V225Test: 6 S1 executing, 5 S2 source-scan pins — labelled pins, composition glue has no JVM seam — 5 S2-delta executing). The named 12: LogicTest.noUntranslatedTrKeysV60, V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey, V160Test.pairedDeviceLastVerifiedRoundTrip, V163Test.visualWindowNeverTouchable, V164Test.dotsWindowed, V164Test.thresholdAndVersion, V166Test.capsuleFullyOpaque, V168Test.solidOpaqueEveryTheme, V170Test.solidArgbEveryTheme, V177Test.versionIs183, V178Test.versionIs184, V179Test.versionIs185.
- **Sideload APK:** `~/workspace/fold-duo-launcher/out/book-launcher-v225.apk` — 7,095,401 B, SHA-256 `4b2a92f553ed48a7ebc80ef1cb7b728e2456fe1e8767e1ec911c471321c1c1d3`. Pin-signed: apksigner verifies signer SHA-256 `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc` (the pin), verified on the shipped file; package `com.walhsys.foldduo`, vc231 / 0.225.0 (aapt2 badging); single classes.dex; assembleRelease + R8 clean (lintVital excluded — the environment's standing practice, lint crashes here).
- **Play AAB (for the record — NOT submitted):** `~/workspace/fold-duo-launcher/out/book-launcher-v225-play.aab` — 7,288,662 B, SHA-256 `82cf1b2cdb2f9be765f042ddded082eef6ccc78f598ee4a89c68ec0212ee7d39`, bundlePlayRelease, signed with the upload key (cert SHA-256 7E:04:7E:DA:AF:EB:32:10:6C:D3:B9:D3:EB:23:28:1A:B9:B0:97:EC:5D:F2:70:7C:1E:1C:71:E3:83:14:0B:46, keytool-verified on the shipped file); single classes.dex in base/dex.
- Changelog EN+HU (Changelog.kt + CHANGELOG.md) and docs/play release-notes updated to v225. Committed and pushed to `v202`; GitHub release v225 carries the APK + AAB.
- **Build note (environment, stated plainly):** this build ran through repeated fleet-wide VM contention and two runtime restarts (which wiped /tmp twice — the test classpath now also lives at harness/testtaskcp.txt, and the suite runner at harness/runner/). Compiles were re-run clean after each restart; no artefact was produced by an interrupted run.

**Acceptance (device, Barney's).** (1) Fleet sync sanity after a Vault rotation: rotate/refresh a Boo(k) app's signing key if one is due, then sync — records from before and after the rotation merge as one writer; a deletion made after a rotation stays deleted on this device; no peer re-sends the same set on every sync. (2) Scheme-visibility pass (the delta addendum's own owed device check): switch through EVERY scheme — duo, bookdark, blue, darker, AMOLED, light, book-light, glass, glasslight, glassdark, and Material You with two or three different seeds — the schemes should now be tellable apart at a glance, glass steps visible, and muted/secondary text still readable in each (the assertion-13 muted leg is device-side). (3) Settings finish pass in dark, light, glassdark and one Material You seed: cards at the family radius with the soft shadow, category wells in the scheme's own tile colour, switches/sliders in the accent, every dialog in the one themed finish; nothing moved, nothing resized, no option missing. (4) Regressions: top-row first taps in search still land from the first tap; the Likely shelf scrolls inside the panel as one surface; the Library grid taps land (and if Izzy's case ever recurs on v222+, a diagnostics share now names where the tap stopped).

# Boo(k) Launcher handover - v224 (0.224.0 / 230)

## v224 — CORE RE-VENDOR FIX: BookCore 0.6.1 (the Brick C amendment)

**Commission shape.** ONE named section, commissioned by HQ (28 Dec): re-vendor the amended shared-core sources (BookCore 0.6.1) per Engine's amendment handover (`~/workspace/ecosystem/shared-core/BRICK-C-AMENDMENT-HANDOVER.md`, read in full and followed exactly). The Launcher compiles the profile-sync sources directly from the shared-core tree (`app/build.gradle.kts` srcDirs), so the re-vendor is: compile the amended sources (BookCore.VERSION 0.6.0 → 0.6.1; `serialiseRecordForLog` rewritten in LogCore.kt), carry the version pins, and prove the fix at this app's own seam. **No app code changes; no other behaviour change is in scope, and none was made** — the only main-source edits are the version bump and the changelog (Changelog.kt entry + CURRENT_VERSION_CODE 229 → 230). Install-over v223. **DEVICE-UNPROVEN — Barney's acceptance is scripted at the end of this record. NOT pushed to Play** (his verdict gates it; the upload-signed Play AAB is built and verified below for the record only). No escape hatch invoked — the single section integrated cleanly.

**The defect it closes (Engine's finding, from code — amendment handover §8).** The broadcast receiver's `consumeSyncFromApp` keeps only `opened.updates.filter { it.verify() }` (SyncLauncher.kt:2585). Under core 0.6.0, `SyncUpdate.canonical()` computed its record line through a writer that (1) routed through `filterSyncRecords` and (2) emitted a trailing separator for an empty field set — so a Vault-authored update signed over the SHIPPED canonical (every fieldless tombstone; any record carrying a non-allowlist field) hashed differently under the core and failed verify(); its records silently never entered the merge set. Concretely lost: Vault tombstones in Launcher-applied categories — the Intent Profile tombstone (`IntentProfile.tombstone`, shared.intent.profile) — and store-and-forward of those deletions. Under 0.6.1 the core's canonical equals the shipped canonical byte-for-byte, so those updates verify, merge and forward.

**What the amendment changed (core side, per its handover §1/§9).** `serialiseRecordForLog` is now a single unfiltered line writer in the shipped form (head alone when fields is empty; otherwise head + fields, sorted, b64url). Filtering is UNMOVED and UNWEAKENED where it belongs: `mergeSyncRecords`, `openSyncPackage`'s records path, `encryptSyncPackage`'s explicit pre-filter, `SyncLog.ingest`'s admission check. `serialiseSyncRecords` (the records-package serialiser) is deliberately untouched — its filtered form is part of the frozen sync contract. No other core file changed besides BookCore.kt's VERSION and the additive logform vector suite. **No other observable behaviour change rides with this re-vendor**: the amendment's own §4 regression table and this build's vector re-run (below) cover the whole frozen surface, and the app suite is baseline-identical.

**Verification.**
- **Vector suites (the amendment handover's own instructions, §3/§4):** full `run-vectors.sh check` re-run against the amended tree from this side — **ALL VECTOR CHECKS PASSED**: intent-original/intent-core 276/276, sync-original 184, **sync-core (frozen 184 vs amended core) 184 — UNCHANGED, no re-freeze**, profilesync 210, wire differential 28, search 55/55, learning 47, classifier 52, predictive 74, vocabulary 109, storetrigger 19, describetier 14, itemrank 51, releasestate 31, keyrotation 81, **logform (new) 35**. (An independent concurrent run of the same script — Engine's pin-verify — reached the identical verdict; its log sits at `~/workspace/ecosystem/shared-core/pin-verify-vectors.log`.)
- **App suite: 973 run / 12 failures = the named baseline verbatim, name for name, ZERO new.** 973 = 965 (v223) + 8 (V224Test, all passing). The named 12: LogicTest.noUntranslatedTrKeysV60, V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey, V160Test.pairedDeviceLastVerifiedRoundTrip, V163Test.visualWindowNeverTouchable, V164Test.dotsWindowed, V164Test.thresholdAndVersion, V166Test.capsuleFullyOpaque, V168Test.solidOpaqueEveryTheme, V170Test.solidArgbEveryTheme, V177Test.versionIs183, V178Test.versionIs184, V179Test.versionIs185.
- **V224Test (8 tests, all executing, no pins):** the fix executed at this app's own seam. Updates are built and ECDSA-signed over the SHIPPED canonical via a verbatim transliteration of the Vault's shipped `SyncLog.Record.serialise()` (the same non-self-referential oracle as Engine's logform vectors), then run through the receiver's exact filter expression. (1) the fieldless tombstone line IS the shipped line — `shared.passwords cHcx 3000 1`, the frozen fixture's literal, no trailing separator; (2) a non-allowlist-fields record serialises whole in the log path; (3) a Vault-signed password tombstone survives the receiver filter (canonical byte-equal to the shipped canonical first); (4) a Vault-signed Intent Profile tombstone (this app's own INTENT_PROFILE_CATEGORY / INTENT_PROFILE_ID, fieldless, deleted) survives the same filter — the §8 casualty itself; (5) a Vault-signed non-allowlist update survives; (6) store-and-forward: the tombstone update survives a serialiseSyncPayload → parseSyncPayload round trip byte-identical, still verifying, its record segment still the shipped line; (7) the OTHER side of the ruling — filterSyncRecords and serialiseSyncRecords STILL filter (the records-package form is deliberately untouched); (8) BookCore.VERSION == "0.6.1".
- **Disclosed re-oracles (no silent re-pinning):** (1) V196Test.coreVersionRecorded — assertion 0.6.0 → 0.6.1, chain comment extended. (2) V215Test.coreVersionIs060 RENAMED coreVersionIs061 — same recorded-value reconciliation as v215/v219/v222/v223. (3) V223Test.versionIs223 RENAMED versionIs224 — that test pins the CURRENT build's version code and changelog head (230 / "0.224.0" / 230), not v223's features, so the pin moves with the build; caught by the first suite run (973/13) and re-oracled before delivery, which is why the final suite reads 973/12.
- **Build note (environment, stated plainly):** the first assemble run died at `lintVitalAnalyzeRelease` — a lint-internal crash (`IncompatibleClassChangeError` inside `NonNullableMutableLiveDataDetector`), a toolchain defect, not a code finding; the shipped artefacts were built with the lintVital tasks excluded (the line's standing practice — lint is not part of this environment's gate). A VM/service restart mid-build then killed the first run's debug/test compile only; the release APK and Play AAB below were already complete and verified before it, and the test compile was re-run clean afterwards (BUILD SUCCESSFUL). No artefact was rebuilt or altered by the restart.

### Artefacts & verification

- **Sideload APK:** `~/workspace/fold-duo-launcher/out/book-launcher-v224.apk` — 7,079,017 B, SHA-256 `a970dedc4e819db443b65bc873c89b04642ab770284e4b27b83f72677579d906`. Pin-signed (release config): apksigner verifies signer SHA-256 `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc` (the pin) — IDENTICAL to v223's cert, verified on the shipped file before delivery; install-over v223 with data kept, package `com.walhsys.foldduo`, vc230 / 0.224.0 (aapt2 badging). Single classes.dex; assembleRelease + R8 clean (lintVital excluded, see the build note). Dex register profile identical to v223 by the same dexdump measurement: max 199 registers.
- **Play AAB (for the record — NOT submitted):** `~/workspace/fold-duo-launcher/out/book-launcher-v224-play.aab` — 7,275,719 B, SHA-256 `f9105e8dad0421b36f5ef691f89b80a6dc3fa4cc44e8a4d6907a20e30705a45e`, built by bundlePlayRelease and verified signed with the upload key (cert SHA-256 7E:04:7E:DA…0B:46).
- **Suite:** 973 run / 12 failures = the named baseline verbatim (statement above). Changelog EN+HU (Changelog.kt + CHANGELOG.md) and docs/play release-notes updated to v224. Committed and pushed to `v202`; GitHub release v224 carries the APK + AAB.

**Acceptance (device, Barney's).** (1) Fleet sync sanity: in Vault, delete an Intent Profile entry (or another item whose tombstone rides a Launcher-applied category); on the Launcher, that deletion now merges instead of vanishing — the profile entry is gone here too, and the Launcher can forward the deletion onward. (2) No regressions in the v223 surfaces: the Likely shelf scrolls inside the search panel as one surface; the cross-promo shelf (Settings › About & access › More Boo(k) apps) renders and its buttons behave; top-row first taps in search still land from the first tap.

---

## v223 — the Likely shelf scrolls with the panel again, and the cross-promo pass (shelf + setup step + tutorial)

**Commission shape.** Commissioned by HQ (27 Dec 23:34ff) under Barney's standing instruction for this build ("start building as soon as every part is ready for it" — both sections' inputs were ready: the shelf ruling banked 23:32, the ReleaseState config landed and verified 22:27). Two sections: **S1** (the zero-query "Likely right now" shelf returns INSIDE the search sheet's scroll column — Barney's design ruling 27 Dec 23:32, reversing v219 T1-D's D1 placement only, D2/D3 kept, pull gates re-examined as commissioned) and **S2** (the Launcher cross-promo pass — Settings shelf, one-time setup-wizard step, tutorial section — consuming the shared ReleaseState config from the core, NO local table). Install-over v222. **DEVICE-UNPROVEN — Barney's acceptance is scripted at the end of this record. NOT pushed to Play** (his verdict gates it; v222 remains the live Play build; the upload-signed Play AAB is built and verified below for the record only). No escape hatch invoked: both sections integrated cleanly.

**Baseline statement (the suite, honestly).** The pristine v222 tree (fad8399) against TODAY's shared core reproduces as **952 run / 14 failures = the named 12 PLUS two core-version pins** (V196Test.coreVersionRecorded, V215Test.coreVersionIs040): the core's BookCore.VERSION moved 0.4.0 → 0.6.0 after v222 sealed (0.5.0 = Q2 ReleaseState brick, 0.6.0 = Engine's Step 5.4 Brick C) — pre-existing drift, not caused by this build, reproduced BEFORE any v223 edit. After v223: **965 run / 12 failures — the named 12, identical name for name, ZERO new.** 965 = 952 + 13 (V223Test's 13 tests, all passing). **Disclosed re-oracles (no silent re-pinning):** (1) V215Test.coreVersionIs040 RENAMED coreVersionIs060 and V196Test.coreVersionRecorded — both now record BookCore.VERSION 0.6.0, the recorded-value reconciliation pattern of v215/v219/v222, with the 0.4.0 → 0.5.0 → 0.6.0 chain in their comments. (2) V136ExportTest.everyKnownKeyIsClassified counts 66 → 67 DEVICE / 215 → 216 KNOWN — the one new pref key (crossPromoStepShownV223) classified as a DEVICE key in Backup.kt, with the file's "+1 v223" comment convention. (3) V195Test.wizardIsFourSteps RENAMED wizardIsFiveSteps — the pin follows S2's commissioned wizard shape (5 steps, promo at index 3); no assertion weakened. Eight new short chrome tr() keys (shelf/leaf/action labels), HU translated, other languages fall back to English (the v222 precedent); the deck copy itself is English-only per the spec's §8 scoping (HU deck translation is the spec's own named later pass), carried as plain constants rather than tr() keys, so the LogicTest baseline failure is unchanged in name AND in its missing-key set. One new pref key (above); no new permissions.

---

### S1 — the Likely shelf returns inside the scroll column (Barney's ruling, 27 Dec 23:32)

**What ships.** In SearchOverlayInner (MainActivity.kt) the zero-query `PredictivePredictionsSection("Likely right now", …)` call — with its v220 S1d synchronous witnesses (row-down, press-cancel, press-outcome) byte-identical — moves from above the sheet's scroll Column to INSIDE it as its first child, ahead of the Suggested branch, in the zero-query branch only. The whole panel scrolls as one surface again. This reverses v219 T1-D's **D1 only**: **D2 kept** (the press-arrival lines at both call sites — the shelf call carries them unchanged; the typed call untouched) and **D3 kept** (the zero-query episode stands in the acceptance tests). `maxRows = wholePredictionRowsThatFit(contentMaxDp)` is unchanged — only placement changed. Everything else about v220/v222 search behaviour is preserved wholesale: whole-rows-or-none + the fade geometry for the typed section, the press gate, and the sheet-era instruments (activity-down, sheet/row-down, capsule-surface bounds — all keep logging; the bounds line's sheet-era definition is unchanged; the v222 Block D exclusion is untouched).

**Why the reversal is clean.** D1 lifted the shelf out of the column defensively while the dead-tap mechanism was unconvicted (the verticalScroll ancestor was the one element in the rows' press path with silent press-cancel power — exposure convicted, mechanism not). The mechanism was since convicted elsewhere: the in-activity capsule surface's hit-test diversion, excluded in v222 Block D and DEVICE-PROVEN by Barney's v222 pass ("V222 is a success, works as intended", 27 Dec 23:16). The column was never the mechanism, so returning the shelf to it reopens nothing.

**Pull gates — re-examined, as commissioned; no gate change was needed and none was made.** The facts: `homePullGestures` is attached to the HOME pages Box (MainActivity.kt), and the search sheet is composed in LauncherRoot as a sibling ABOVE that Box — sheet touches never traverse the home pull detector, in either shelf placement. Inside the sheet there is no pull detector at all: a vertical drag on the shelf is claimed by the column's own verticalScroll, exactly like a drag on the typed section, and a scroll-claimed row press ends in the same `search-press-cancel` witness typed-section drags produce. The v219 S-GATES gates therefore have nothing to re-decide for this surface: the dock-zone gate (against the published dock bounds), the native-scrollable-widget gating, and the home Suggested shelf's PULL-EXEMPT status all govern the HOME surface and are untouched — the exemption never described the search shelf (a different surface that merely shares the "shelf" name); it described the home For-now widget, whose behaviour is unchanged. Stated as the HANDOVER owes: **over the search shelf region, a vertical drag scrolls the panel; no pull gesture can fire from it, because no pull detector sits above the sheet; the For-now pull still fires only from the home surface under its S-GATES rules.** V223Test re-executes the S-GATES truth tables (dockGateHit / widgetGateHit / pullDownGate / gateStatsId) to prove the gates this statement describes are byte-for-byte the v219 ones in behaviour.

**Tests.** Executing: the S-GATES gate truth tables above (V223Test.s1DockGateStillBoundToPublishedBounds / s1WidgetGateStillExemptsTapOnlyShelf / s1PullDownGateAttributionUnchanged). PIN (labelled): V223Test.s1ShelfInsideScrollColumnPin — a source scan pinning the shelf call inside the column (after the column opens, before the Suggested branch, exactly once); composition glue has no JVM seam, and the executing acceptance is Barney's device check below.

**Acceptance (device).** Open search (zero query): the "Likely right now" shelf scrolls away with the content and the full panel scrolls as one surface — no pinned header. Top-row first taps still land (the v222 fix unregressed), typed and zero-query. A vertical drag starting on the shelf scrolls the panel; it never triggers a home pull gesture.

### S2 — the cross-promo pass (shelf + setup step + tutorial), consuming the shared ReleaseState config

**What ships.** New file `CrossPromo.kt`. **No local release table and no local state/action mapping exist in it**: rows are built from `ReleaseStates.ALL` (the core's one shared table, compiled from the shared core as before), each row's action is `ReleaseStates.resolve(entry, installed)` (the brick's installed-aware resolution), and each Play URL is the entry's derived `playUrl`. A state/action mismatch is impossible by construction, as the brick designed it. Deck copy is the spec's §5 verbatim (see the reading notes for the two places the brick/spec wording differs and which governed). Surfaces, per the spec (cross-promo-setup-tutorial-spec-2026-12-27.md):

1. **The shelf** — Settings › About & access › **"More Boo(k) apps"** (new leaf after Support Boo(k), in the tree, the control index and the deep-link map): §5.4 intro, the deck (Browser, Vault, Keyboard, Wallet, Messenger — host omitted, fixed sibling order), real launcher icons for installed siblings (name tiles otherwise), the **"Promised & planned"** forward group (Extension, walhsys — plain disabled text, never buttons, no links), the §5.2 explainer behind its footer link (the spec links it from the shelf rather than printing it in full), and the §5.6 footer.
2. **The setup step** (§2a) — the wizard is 5 steps; the cross-promo step sits at index 3, after the capsule intro and before the "You're set up" summary: §5.1 intro, the released siblings' cards (Browser, Vault — with their advantage lines), the §5.2 explainer once under those cards, then Keyboard/Wallet/Messenger with **one-liners only** (their advantage lines are barred from setup cards by §5.5 — enforced in the row builder BY STATE, not by a hand-kept id list), and the §5.6 footer. **Shown once**: the new pref `crossPromoStepShownV223` (Prefs, marked the moment the step displays; classified DEVICE in Backup.kt — never exported, so a restore can neither resurrect nor pre-consume the showing). The skip decision is captured at each wizard session's start (`promoAlreadyShown`), so within the run that first shows the step, Back/forward move through it normally, while every later run skips it in both directions (stepForward/stepBack step over it) and a persisted step parked on it lands on the summary. Skippable in one tap: the nav row's skip on this step is the spec's **"Not now"**. No forward entries on setup cards, ever.
3. **The tutorial section** (§2b) — the tutorial gains a **"Works better together"** contents entry opening its own section screen: §5.3 intro, the full deck including the forward group, the §5.2 explainer in full, and the §5.6 footer. It lives OUTSIDE the step flow — `tutorialSteps` is untouched, so the step counter, progress and saved step are exactly as before.

**Action law, followed exactly** (spec §4): installed → **Open** (the sibling's real launch intent); on Play + not installed → **"Get it on Google Play"**, linking that sibling's Play listing (the brick's derived URL); in testing / coming later → **"Coming soon"**, disabled, no store link — including when a test build happens to be installed (the brick's resolve ignores `installed` for not-on-Play states, and V223Test executes that case). Tonight's table, consumed from the brick (not re-typed here): Launcher/Browser/Vault ON_PLAY_CLOSED_ALPHA; Keyboard/Wallet IN_TESTING_NOT_ON_PLAY; Messenger COMING_LATER_NOT_BUILT; Extension FORWARD_PLANNED; walhsys FORWARD_PROMISE. **Messenger is never part of the sync story** (§4.7): its card carries its own-network line only, and the explainer names Messenger as separate by design, in the spec's own words. No popups, banners, badges or nagging anywhere; nothing is switched on by any of these surfaces.

**Reading notes (where my reading could differ — the spec/brick governed).** (a) The spec's §7 names the Launcher's surfaces as the shelf, the setup step and "the tutorial element"; the tutorial element is realised as a contents-opened section rather than new numbered steps, keeping the tutorial's settled step flow intact — flagged per the commission. (b) The brick's table names the extension "Intent Network Browser Extension" where spec §5.5's deck header says "Boo(k) Extension": rows render the BRICK's displayName (the shared truth the commission told me to consume), while the deck copy (one-liner + forward line) is §5.5's, keyed by the brick's stable id. (c) The spec gives the Browser/Vault advantage lines per surface without distinguishing the Launcher's shelf from its setup card; both surfaces render the designated line (§5.5 (1) for each), consistently. (d) The §2a "Why this?" affordance is realised as the explainer block under the trio cards (§5.2's own placement note), not as per-card links.

**Tests.** Executing (V223Test): shelf row order + host omission + rows ≡ shared table minus host; the full action matrix (GET_ON_PLAY with the exact derived Play URL, OPEN when installed, COMING_SOON preserved for an installed not-on-Play test build, forward entries PLANNED/IN_THE_WORKS with null URLs); the five action labels verbatim; setup-row advantage suppression by state (and its absence on the shelf); deck-copy spot-verbatim checks (footer, explainer's Messenger line, walhsys lowercase from the core); the new key's DEVICE classification (and its absence from the export set); wizard shape (5 steps, promo at 3). PINS (labelled): the surface wiring scan (wizard renders the deck + "Not now" switch + shown-marking; tutorial opens the section; Settings hosts the shelf).

**Acceptance (device).** Settings › About & access › More Boo(k) apps: Browser/Vault show "Get it on Google Play" (or Open, where installed) and the buttons work; Keyboard/Wallet/Messenger show disabled "Coming soon"; Extension reads "Planned" and walhsys "In the works" as plain text under "Promised & planned". Setup wizard (re-run from Settings): after the capsule step, "Meet the family" appears ONCE — "Not now" skips it; finish, re-run the wizard: the step is gone (summary follows the capsule step directly). Tutorial › Contents › "Works better together": the full deck + explainer render; the tutorial's own steps/counter are unchanged.

### Artefacts & verification

- **Sideload APK:** `~/workspace/fold-duo-launcher/out/book-launcher-v223.apk` — 7,079,017 B, SHA-256 `ba65b23dfc3df61dc95d436a2946bc314e41ac3d50623c9ad42ffd82359da8a4`. Pin-signed (release config): apksigner verifies signer SHA-256 `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc` (the pin) — IDENTICAL to v222's cert, verified on the shipped file before delivery; install-over v222 with data kept, package `com.walhsys.foldduo`, vc229 / 0.223.0 (aapt2 badging). Single classes.dex; assembleRelease + R8 clean. Dex register profile identical to v222 by the same dexdump measurement: max 199 registers (the pre-existing I18n chunk initialiser).
- **Play AAB (for the record — NOT submitted):** `~/workspace/fold-duo-launcher/out/book-launcher-v223-play.aab` — 7,274,687 B, SHA-256 `2a6eecf2b6f8a467653c8081e34b2de9baeaa85fe1db178980b6137b5b5378e0`, built by bundlePlayRelease and verified signed with the upload key (cert SHA-256 7E:04:7E:DA…0B:46). An earlier bundleRelease output (pin-signed, wrong channel) was discarded and replaced — the shipped AAB is the playRelease one.
- **Suite:** 965 run / 12 failures = the named baseline verbatim (statement above). Changelog EN+HU (Changelog.kt + CHANGELOG.md) and docs/play release-notes updated to v223. Committed and pushed to `v202`; GitHub release v223 carries the APK + AAB.

---

## v222 — the top-row fix (on Barney's direct order), the shared profile-sync core adoption, and the exact-name guarantee

**Commission shape.** Commissioned by HQ (27 Dec, plan `~/workspace/ecosystem/audits/launcher-v222-adoption-plan-2026-12-27.md`, accepted as written 19:59) with three steers folded in during the build: **Block D activated** (27 Dec 20:00, Barney's direct order via HQ: "Fix it." — the top-row fix is NOT conviction-gated); **Artefact 1b confirmed in scope** (Best Matches IS under the exact-name guarantee); **gate open** (27 Dec 20:35 — the tier brick landed, Blocks B2/B3 activated and folded in as their own sections); **ST17 closed** (27 Dec 21:27 — the corrected StoreTrigger predicate is final and ships in this build). Sections: Block A (Commission 2, profile-sync core adoption, Steps 0–5), Block B1 (candidate-cap inclusion), Block B2 (Play Store search row), Block B3 (tier host surfaces), Block C (the bounds line — INSTRUMENTATION), Block D (THE FIX). Install-over v221. **DEVICE-UNPROVEN — Barney's acceptance is scripted at the end of this record. NOT pushed to Play** (his hold covers the line until the top-row fix ships and is verdicted; v218 remains the live Play build; the upload-signed Play AAB is built and verified below for the record only).

**Baseline statement (the suite, honestly).** v221's baseline: **929 run / the named 12 failures** (LogicTest.noUntranslatedTrKeysV60, V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey, V160Test.pairedDeviceLastVerifiedRoundTrip, V163Test.visualWindowNeverTouchable, V164Test.dotsWindowed, V164Test.thresholdAndVersion, V166Test.capsuleFullyOpaque, V168Test.solidOpaqueEveryTheme, V170Test.solidArgbEveryTheme, V177Test.versionIs183, V178Test.versionIs184, V179Test.versionIs185 — reproduced on the pristine v221 tree before any edit). After v222: **952 run / 12 failures — the named 12, identical name for name, ZERO new.** 952 = 929 + 23 (V222Test's 22 tests + the fixture-capture's single inert test, both new files in this build; every v221 test still runs, every failure is a named baseline failure, and all 22 V222Test tests pass). **Disclosed re-oracles (no silent re-pinning):** (1) V216Test.epochFreshnessRules / epochConsentRules — rewritten during Step 4 to execute their ORIGINAL expected values against the core functions (classifyEpochLanding with pairedAt = 0; epochAction composed with the app-side originator exemption, exactly as production composes it). (2) V218Test.packageTextLengthMatchesEnvelopeMath + chunkPlannerGroupsWholeUpdatesInCap — re-oracled to PublishCore (estimatePackageChars / planChunks / oversizedChunkGroups), including the adoption's two deliberate behaviour changes (oversized singles travel alone and are reported instead of refusing the plan; an empty publish plans as one empty group). (3) V218Test.pinPublishDecidesCapBeforeCommit — planChunks replaces the retired planner's name; a stamp-after-broadcast assertion added. (4) V156Test.epochRoundTripsAndValidates — the L1 parse delta (below). (5) V156Test.tombstonesPerNamespace — the canonical namespace set. (6) V159Test.profileWipesWithSettingsNotLearned RENAMED profileWipesWithLearnedNotSettings with its assertions flipped — the canonical namespace delta itself. (7) V215Test.coreVersionIs030 RENAMED coreVersionIs040 and V196Test.coreVersionRecorded — BookCore.VERSION moved 0.3.0 → 0.4.0 with Engine's Step 5.3 Brick B landing in the compiled tree (the recorded-value reconciliation pattern of v215/v219). Fourteen older test files gained `com.walhsys.bookcore.sync` imports for the adopted functions — no assertion changes in them. Two new tr() keys (Play row label stem + sub-line), HU translated, other languages fall back to English (the "Support Boo(k)" precedent); the LogicTest baseline failure is unchanged in name and kind. No new pref keys; no new permissions.

---

### Block D — THE FIX (Barney's direct order; ships on the lead candidate, ahead of the arithmetic conviction)

**What ships.** Sheet-era hit-test exclusion for the in-activity capsule surface: while `searchMode != null && screen == Screen.Home`, the surface does not participate in hit-testing. Mechanism chosen: `CapsuleSurface` and `CapsuleRoot` gain `suspendTouch: Boolean = false` (the codebase's v209/v212 optional-param idiom). When true: (a) the surface root Box's pointerInput — the awaitEachGesture touch-stream observer (Initial pass, non-consuming by design) — is NOT attached; (b) CapsuleRoot's expanded-state tap-outside catcher (`expanded && !replyEditing && !suspendTouch`) is NOT composed. Those are precisely the surface's two full-surface pointer attachments; SideIsland's own content clickables keep their bounds (they cover only the capsule's own content). The one call site that ever passes true is the home host's `LauncherCapsule`, gated on exactly `searchMode != null && screen == Screen.Home`; the overlay host (IslandOverlay.kt) never passes it.

**THE INVARIANT, stated plainly.** Outside search, NOTHING changes: when the gate is false, the composition is structurally identical to v221's — same modifier chains, same composition. The surface's home-host touch callbacks are no-ops by design, so the exclusion takes nothing the user can feel except the diverted downs it was swallowing. Layout, drawing and the layout callbacks are untouched by the gate.

**Honesty, as ordered.** This fix ships on the LEAD CANDIDATE (candidate 1: the in-activity capsule surface's hit-testable bounds divert the top-row downs; the morph re-lays out that surface and clears the state — Barney's 19:36 live finding that pancake→minimal unlocks the top result is what put it in front) at Barney's direct order, AHEAD of the arithmetic conviction. **His device verdict is the conviction test.** The gate is composition-level Android glue and has no JVM-executable seam: it is pinned structurally (V222Test.blockDGatePins — the one gate at the one call site, both defaults false, both gated attachments, overlay host untouched), and those are PINS, labelled as pins. The executing test is the device acceptance below.

**Acceptance (device, scripted from Barney's own sessions).** Fresh panel, FIRST tap on the top row, across several opens; his nine-tap sweep; a typed list's head first tap. If first taps land from tap #1, candidate 1 was the mechanism and the fix is device-proven; if the head still dies, candidate 1 falls and the residue path (the LauncherRoot root-Box non-consuming Initial-pass down-observer, §C4 of the plan) is the named next step — it is NOT folded here speculatively.

### Block C — the bounds line (INSTRUMENTATION, not a fix — Block D's verification instrument)

The home host's capsule layout callback (the `onGloballyPositioned` on CapsuleSurface's `capsuleWrapperModifier` inside LauncherCapsule — the callback that already recorded the anchor top) now also records the surface's BOTTOM (`positionInRoot().y + size.height`) into `CapsuleSurfaceFrame`, an in-memory holder in the DockFrame idiom (composition-written, dispatch-read; `shown=false` when the capsule branch leaves composition, via a DisposableEffect in LauncherCapsule). The line `capsule-surface shown=<…> top=<…> bottom=<…>` (pure builder `capsuleSurfaceLine` in DiagLog.kt beside `activityDownLine`, executed in V222Test.blockCLineBuilder) is emitted at sheet open (a `LaunchedEffect(searchMode, screen)` beside the search-open haptics effect, which also maintains the holder's sheetOpen flag) and paired with each sheet-era activity-down from `MainActivity.dispatchTouchEvent`, gated on that flag — deliberately NOT in the shared `logActivityDown` glue, so SearchActivity never emits it (pinned). Coordinates are window coordinates, directly comparable to `activity-down`. **Interaction with Block D, stated precisely:** the exclusion does NOT silence the bounds recording — the callback is layout-only and runs identically under suspendTouch; under exclusion the surface is still composed and laid out, so the holder keeps reporting its laid-out bounds during the sheet era exactly as scoped. **Acceptance is one paste's arithmetic (dead y vs recorded bottom) — device-only, in those words.**

### Block A — Commission 2: the shared profile-sync core adoption (Steps 0–5)

**Step 0 — census, wiring, headroom, fixtures.** Census taken over the local sync surface (SyncCore.kt 1,209 lines, SyncLogCore.kt 487, SyncAutoCore.kt 547, SyncLauncher.kt 2,714, Wipe.kt 1,156, the LearningCore wire section, LearningStore, ProfileSecurity) against the core's 9 files / 3,957 lines. Build wiring: `app/build.gradle.kts` sourceSets gains the profile-sync module as a fourth source root. **Dex/register headroom PASSED before any deletion:** assembleRelease with BOTH implementations present (the worst case) produced a single classes.dex with max 199 registers (the pre-existing I18n chunk initialiser), app logic ≤191 — identical profile to v220/v221; the shipped v222 dex re-measures the same (below). **Golden fixtures captured from v221 code** (V222FixtureCaptureTest, guarded by `-Dv222.capture=1`, inert in suite runs; archived at `harness/fixtures/v222/`): package payload/envelope/meta (with recorded throwaway keys, labelled test-only), the filter/merge corpus, the wire round-trip, the planner behaviour record, the §15 matrix, the persisted forms, the category table. **Fork outcome, proven by fixture: WipeEvent is NOT byte-equal** — local `WipeEvent.serialise()` orders (epochId, originLabel, categories, **level**, epochAtMs, landedAtMs, freshness, **free-text outcome**); core `WipeEpochEvent.encode()` orders (epochId, originName, categories, **epochAt, landedAt, freshness, action-enum, level**). Per the plan's rule the persisted storage codec therefore STAYS app-side and only decisions move; `PendingWipeEpoch` likewise stays the persisted store form. **UNDO_WARNING is verbatim-equal (fixture-proven) and is adopted**; UNDO_NO_COPY and UNDO_NO_VERIFIER stay app-side, FLAGGED (the core's UNDO_UNAVAILABLE_LINE covers a related state in different words — swapping would silently change Barney's standing copy — and UNDO_NO_VERIFIER has no core counterpart).

**Step 1 — WireCore.** The local wire section of LearningCore.kt (conceptHash, weightField, conceptSyncFields, snapshotFromConceptFields, knownConceptIds) is deleted; callers re-pointed to the core (LearningStore, SyncLauncher, IntentSearchBridge, tests). The core additionally skips the `origin` field key explicitly in snapshotFromConceptFields — behaviourally equivalent; the wire fixture executes byte-identical post-cutover (V222Test.step1WireFixtureByteEqual).

**Step 2 — CategoryCore.** Enablement is `CategoryCore.enabled(id, userSet)`; the host's user-set derives from its three toggles (shareLauncherSuggestions / receiveBrowsingSuggestions / receiveIntentProfile — the pure form `syncCategoryUserSet(share, receive, profile)` is test-executed). **Migration, exactly per the plan:** no persisted format changes; install-over carries `book_sync` untouched; canonical defaults flip HISTORY / INTENT / BROWSER_SUGGESTIONS to ON via `CategoryCore.enabled`, explicit user OFFs win in both directions — pinned by executing the Step-0 categories fixture (V222Test.step2CategoryFlipTable). Proven by grep before the change: v221 read `SyncCategory.defaultOn` NOWHERE — enablement was always toggle-driven, so the flip is inert at old call sites and lands only through the new derivation. **Store-and-forward preservation:** the canonical table reclassifies shared.passwords/cards/identities/media from foreign (v221) to known; v221 RELAYED foreign records onward. `STORE_FORWARD_ONLY_CATEGORY_IDS` + `isStoreForwardOnlyCategory` keep those four relaying (and never locally applied), preserving v221 relay semantics exactly; bookmarks/history were already known-and-dropped in v221 and stay dropped. **One intended filter delta (fixture-pinned):** v221's string-fallback stripped shared.cards / shared.identities record fields to EMPTY on the way through; the core keeps the sealed fields {v, ct, wraps} — relay copies now travel whole (V222Test.step0FilterCorpusWithNamedDeltas asserts exactly those two records differ, everything else byte-identical).

**Step 3 — Merge/Log/Envelope/Auto.** SyncCore.kt, SyncLogCore.kt, SyncAutoCore.kt DELETED. Verified by diff before deletion: the core's LogCore.kt and AutoCore.kt are byte-verbatim ports of the local files (package aside) — AutoCore is 547 lines in both, including the sibling-link tail. What remains app-side is the adapter file SyncAliases.kt: typealiases (SyncCategory, SyncRecord, SyncMergeReport, SyncIdentity, SyncRecipientDevice, SyncEnvelopeHeader, SyncOpenResult, BrowsingSuggestion, LauncherSuggestion, SyncUpdate, HaveVector, Revocation, SyncLog, SyncPayload, EcosystemApp, AutoJoinDecision, EpochFreshness) + `syncRecordsContentHash` relocated verbatim (adapter-side per plan §A3). The 184 vectors execute **three-legged**: (i) the unmodified harness is green (final run below); (ii) the Step-0 fixtures execute against the post-cutover build (package parse/verify/decrypt with the recorded keys, payload re-serialisation byte-equal; the merge corpus byte-equal including the report line); (iii) the in-tree copies are deleted — the production merge path IS the core, and V222Test.step3InTreeCopiesDeleted scans that no main source defines the adopted functions any more. (Kotlin limitation met as predicted: nested classifiers through typealiases don't resolve — SyncOpenResult.Ok/.Failed are fully qualified at the two SyncLauncher sites.)

**Step 4 — EpochCore, per the disposition table.** Wipe.kt keeps the app-side `WipeEpoch` working type; conversions to/from the core epoch preserve the byte form (categories in WIPE_CATEGORY_TOKENS order, "everything" last). `wipeEpochRecord` → core `toRecord()`; `parseWipeEpoch` → core `wipeEpochFromRecord`; `wipeNamespacesFor` → core WipeCat mapping; `wipeTombstones` → core (namespaces sorted — cosmetic); `wipeGuardByNamespace` → `guardNamespaces(guardFromEpochs(…))`; `wipeRejectsRecord` → `wipeStaleGuardRejects`; `timeScopedRecords` → core `rowSurvivesEpoch` with the tombstone carve-out kept as execution glue; `wipeUndoRecord` → `makeUndoRecord` (byte-identical, fixture-proven); `parseWipeUndo` → `undoEpochIdFromRecord`; `undoKeyVerifies` → core `masterKeyVerified(recoveryKeyId(normaliseRecoveryKey(…)))`. The local EpochFreshness enum, epochFreshness and epochNeedsConsent are DELETED. **Freshness and consent are ADOPTIONS:** the landing path (consumeSyncFromApp) now classifies with `classifyEpochLanding(epoch.at, priorContact, senderPairedAt)` — senderPairedAt read from the parsed paired-devices store — and decides with `epochAction(freshness, level, isOriginator, alreadyApplied, undone, recordOnlyChannel = false, alreadyPending = pending-store membership)`. recordOnlyChannel=false is DISCLOSED: this channel applies fresh epochs and has since v156/v216; wiring true would defer everything. The when-chain's undone/applied/originated branches stay ahead of the consent branch (distinct rule-6 wordings preserved); **declined stays an adapter-side persisted-state gate** (no core input exists for it; its event wording is unchanged); the consent branch condition is `landingAction == EpochAction.DEFER_CONSENT`. **Named deltas, all executed against the §15 fixture in V222Test.step4Section15Matrix:** the pairedAt separating case (pairedAt > epochAt ≥ lastContact: local FRESH → core STALE); parse strictness (core does NOT require the `wipe-` id prefix and does NOT require L1 == {learned} exactly, and trims category tokens — v221 nulls for parse.l1-extra and parse.no-prefix become parses; the level↔everything rule, unknown-token refusal and at == updatedAt are unchanged); the namespace mapping (Intent Profile namespaces move SETTINGS → LEARNED — a learned epoch now covers the profile, a settings epoch no longer does; guard stamps follow); time-scope rule 2 (a non-tombstone row with updatedAt == 0 now SURVIVES — v221 deleted it; fixture timescoped kept `after,tomb,other`, post-cutover keeps `zero,after,tomb,other`). **ESCAPE HATCH invoked for one function, as the plan allows:** local `rebasedSnapshot` (LearningCore.kt, used only by LearningStore.restoreUndoneCopy) is KEPT — it DECAYS weights via half-lives AND keeps the `learnedWipeEpochAt` floor; the core's `rebaseSnapshotForRestore` only re-stamps (no decay, no floor; the floor is load-bearing against re-wipe by the same epoch). `restorePermitted`/`newestCopy` have no real Launcher call site (the only restore is the rule-10 master-key undo in performUndo) — adopted-surface-unused, noted here rather than wired fictitiously. Persisted forms execute byte-equal post-cutover (V222Test.step4PersistedFormsByteEqual: the epoch blob parses and re-serialises identically; pending/event forms round-trip through the app-side codecs that stayed).

**Step 5 — PublishCore + provider pull (closes G3; D5 closed by implementing).** `publishSyncToBrowser`: gate → `broadcastDue(store.lastPublishHash, hash)`; single-shot when `parcelBytes(fullText) <= PARCEL_BUDGET_BYTES` (450,000); else `planChunks(updateChars, fixedChars)` computed in chars from the payload lines; each group's real text is measured; a multi-update group still over budget is split to singletons by the shell; oversized singles travel alone and are REPORTED in the status line ("(N oversized record(s) sent alone over the size budget.)") — the named behaviour delta from the old planner's whole-publish refusal. `store.lastPublishHash` is stamped ONLY after the full broadcast completes (per-route stamp rule; no other route writes it). The other char guards converted to the parcel measure (revokePairedDevice, publishWipeUndo, publishWipeEpoch). **Consequence (R4, intended, disclosed):** 400,000 chars ≈ 800,000 parcel bytes, so publishes chunk earlier than before. **Provider pull methods added** to SyncProvider.call: `sync-pull` → serveSyncPull, `wipe-epoch` → serveWipeEpoch (consts SYNC_PROVIDER_PULL / SYNC_PROVIDER_WIPE_EPOCH); the advertised capabilities string gains both. `pullStateLog` builds the documented **state view** (held browser + foreign records + wipe epochs + revocations + freshly rebuilt own records — launcher suggestions gated on shareLauncherSuggestions, concept weights on learning consent, portable settings when explicit — wrapped as SyncUpdate shells; a planner input only, never serialised as updates). The refusal gate: claimed == callingPackage AND the cert pin verifies, else code 0 + SYNC_REASON_CERT_MISMATCH; paused → SYNC_REASON_PAUSED. sync-pull serves slices of planPull's lines with the served categories named; retiredEpochIds = the undone-epochs set. wipe-epoch serves the newest non-retired epoch's record + wipeStatus. **Intent Profile honesty:** the Launcher does NOT retain the wire-form profile record (it decrypts and re-encrypts at rest under its own Keystore key — its state is (profile, updatedAt) only), so it cannot re-serve the Vault's record; the profile stays Vault-owned / Vault-served. support-tip stays a fleet-wide capability token (the Vault advertises it identically with no call() branch; it is not a method name). No sibling consumes sync-pull yet — the pull-C client work is the siblings' commissions; G3's closure is that the Launcher SERVES. Pull completeness executes in V222Test.step5PullServesStateAndRetiredEpochs (requested category + always-travel revocation served; a retired wipe epoch is never served, an unretired one is); the provider contract is pinned (V222Test.step5ProviderContractPin — PIN, labelled: the provider runs only on device).

### Block B1 — candidate-cap inclusion

`PredictiveAdapter.kt`: `exactCapBypassCandidates(apps, counts, pinnedPackages, query, base)` returns the apps NOT in the base candidate list whose folded full label equals the folded query (the core's `PredictiveSearch.foldedTokens` — the tier brick's one normal form), constructed identically to catalogued candidates (the construction was factored into `appPredictiveCandidate`, shared by both paths). The 120-app cap is NOT raised — the bypass joins the candidate list for that keystroke only, at the predict call site in the overlay's per-keystroke effect (counts/pinned hoisted into their own remembers so the effect passes the same inputs the catalogue was built with). B1 asserts INCLUSION; the tier (B3) asserts CROWNING — kept separate as the audit ruled. Executed (V222Test.blockB1ExactAppOutsideCapSurfaces): a 216-app catalogue, the exact app at usage rank 216 — outside the cap, bypassed, scored, surfaced by predict(); a near-name ("Zebra Two") at the same rank is not bypassed and does not surface; an in-cap exact app is not duplicated.

### Block B2 — the Play Store search row (activated at the gate; ships the CORRECTED predicate)

Placement: inside the typed branch's **Apps section**, directly under the "Apps" header, above the grid; when the grid is empty it is that section's one actionable row alongside "No apps match". Panel order unchanged (predictions → Best Matches → Apps [Play row → grid] → Contacts → Files). Label `Search Play Store for "<name>"` (query as typed; the label stem is a tr() key, HU translated), sub-line `Google Play · not on this phone`; a Canvas-drawn bag glyph in the standard 38dp tile (the codebase has no material icons; the row mirrors the Best Matches row shape). Link: `market://search?q=<name>&c=apps` via ACTION_VIEW with `https://play.google.com/store/search?q=<name>&c=apps` as fallback, in submitGoogle's try-chain style — the SEARCH form only; the direct-listing variant stays dropped (Barney, 27 Dec 17:49). Trigger = `StoreTrigger.evaluate(query, FULL installed labels, describeConceptsFor(query).isNotEmpty())` via `playStoreRowVisible` — no host-local logic; the full list is threaded into SearchOverlay as the new `allApps` parameter from BOTH hosts (MainActivity's home sheet and SearchActivity — hidden apps included: they are installed). Tap = store navigation, **no concept fold**; saving the query to RecentSearches follows the grid rows' pattern. **ST17 — which predicate shipped, stated exactly:** the CORRECTED predicate. Engine landed the HQ-ruled grid-semantics clause in StoreTrigger on 27 Dec 20:48 (a one-character query whose char starts an installed label's first token, accent-folded, is a suppressing strong match) and HQ closed it as final on 27 Dec 21:27 with the vectors re-frozen (storetrigger 19 outputs — ST17.singleCharGap = false, plus the ST18 scope guard: single-char with no installed initial match still fires). This build compiles the core sources in-tree, so the shipped artefact carries the corrected predicate; V222Test.blockB2TriggerBattery executes ST17 and ST18 against the shipped code, plus the audit battery {spotify → row, edit my photos → none, games (uninstalled) → none, monopoly go → row}, installed-exact and accent-folded-exact suppression, and the blank / 5+-token guards. The link test asserts the emitted URI is the search form with the typed name and never a details form.

### Block B3 — tier host surfaces (activated at the gate)

(a) **Predictive panel — no host re-sort:** the adapter renders core order; tier 0 is inside predict(). Pinned (blockB3PanelRendersCoreOrderPin — PIN, labelled) and executed by the battery. (b) **Suppression-before-tier, executed:** a dontSuggest exact app and a notNow exact app are ABSENT from predict() output entirely (blockB3SuppressionBeforeTier) — suppression lands inside the core before the tier can crown, through the same core entry the host calls. (c) **The grid's accent half:** `predictiveScore` (MainActivity.kt) folds label and query through the core's `foldAccentsCore` (identity on ASCII — every unaccented score bit-identical; the splitter now sees folded letters). `searchApps`/`predictiveScore` are shared by the Apps grid, the Library page and the Library overlay, so one change covers all three. Executed: "cafe" typed, "Café" installed → exact class 0 (blockB3GridAccentHalf, with unaccented regression pins). (d) **Best Matches under the guarantee via Artefact 1b — already landed by consumption:** the Launcher's `describeSearchApps` was already a thin adapter over the core's `coreDescribeSearchApps`, so tier 0 arrived with the brick; host work was verification + battery. Executed through the adapter (blockB3BestMatchesTier): the audit's mail case (exact "Mail" first, over "Gmail") and an adapter-suppressed exact app never surfacing. **Acceptance battery (the 17:51 ruling), executed** (blockB3AdversarialBattery): {play games, google, settings, games, work, mail} with pins, interest (DecayedWeight 50 on the rival's concept) and uses (100,000 vs 0) all set AGAINST the exact app — the exact app is index 0 in predict() output for all six.

### Held / not in this build

Nothing from the commission is held: B2/B3 activated at the gate and shipped (above). The candidate-2 instrument (LauncherRoot root-Box down-observer) is NOT built — it is Block D's named residue path, only if the device acceptance convicts candidate 1's exclusion insufficient. Intent Search integration, Addendum T, theme parity L4 and the monochrome icon variant remain queued for later builds, untouched.

**Vector harness (final run, this tree).** `run-vectors.sh check`: intent-original 276, intent-core 276, **sync-original 184, sync-core 184, profilesync 210, wire differential 28** — all OK; search-original 55, search-core 55, learning 47, classifier 52, predictive 74, vocabulary 109 (1 declared divergence), **storetrigger 19, describetier 14**, itemrank 51 — **ALL VECTOR CHECKS PASSED.**

**Signing.** Two channels, as since v215: **sideload APK = the pin** — apksigner verifies signer SHA-256 `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc` (SHA1 85:F2:4F:72…) on the shipped file, IDENTICAL to v221's cert; **Play AAB = the upload key** — keytool verifies signer SHA1 `2F:05:63:FF:69:6A:9C:B6:AA:BE:F0:FD:B0:A9:83:6F:E4:FA:C4:69` (SHA256 7E:04:7E:DA…0B:46) on the shipped file. Package `com.walhsys.foldduo`, vc228 / 0.222.0 (aapt2 badging on the APK). Single classes.dex; dex register profile unchanged (largest = the pre-existing I18n chunk initialiser at 199, app logic ≤ 191, dexdump-measured on the shipped dex); the shipped dex carries the new strings (`capsule-surface shown=`, `Search Play Store for`, strings-verified on the shipped APK).

**Artefacts.**
- **Sideload APK:** `~/workspace/fold-duo-launcher/out/book-launcher-v222.apk` — 7,046,249 B, SHA-256 `cbe78c22520f00c04b3795602f4f2d6128eb953fd28df785e2aebffb7a3413d4`. Pin-signed; installs over v221 with data kept.
- **Play AAB:** `~/workspace/fold-duo-launcher/out/book-launcher-v222-play.aab` — 7,246,013 B, SHA-256 `11ed68b79eed9e570e75807206fda7c2a06bc66979efaad5140ff84256a3d635`. Built ONLY from `bundlePlayRelease`; upload-key signed. **NOT pushed.**
- Artefact builds ran with the lint-vital tasks excluded (pre-existing environment breakage, unchanged from v213–v221).

**Acceptance (device — Barney).** (1) **Block D, the headline:** fresh search panel, FIRST tap on the top row — several opens; the nine-tap sweep; a typed list's head, first tap. First taps landing from tap #1 = candidate 1 convicted and the fix device-proven. If the head still dies: one Diagnostics share from that session — the paste now carries `capsule-surface shown/top/bottom` beside every sheet-era `activity-down`, and the arithmetic (dead y vs recorded bottom) either convicts the surface's bounds or acquits them and opens the residue path. (2) **Exact names:** type an installed app's exact name (one you rarely open) — it is the top row in predictions, Best Matches and the grid; type "cafe" if any Café-style accented app exists; type "spotify" (uninstalled) — the Play Store row appears under the Apps header and opens the store's search for "spotify"; type "mail" with Gmail installed — the exact Mail app (if installed) wins, and no Play row appears for an installed exact name. (3) **Sync sanity:** the fleet still syncs (the adoption is wire-identical); a large publish chunks without stranding. Snapshot-survival-across-death remains UNTESTED (no genuine death captured yet) — carried as an open item, not claimed.

---

# Boo(k) Launcher handover - v221 (0.221.0 / 227)

## v221 — one witness above the sheet: the Activity-level dispatch instrument (INSTRUMENTATION ONLY — not a fix, and not labelled one)

**Commission shape.** Commissioned by HQ (27 Dec 19:07) under Barney's delegation and his 18:51 hold ruling, on the v220 acceptance reading's addendum (`~/workspace/ecosystem/audits/launcher-v220-acceptance-reading-2026-12-27.md`). ONE SECTION ONLY, kept clean for attribution: **S1**, the Activity-level dispatch instrument. Nothing else rides in v221 — the exact-name ranking commission stays separate (its core artefacts sit after Brick B in the Engine's order and do not exist yet), and there are no folds. Install-over v220. **DEVICE-UNPROVEN — Barney's acceptance session is named at the end of this record. NOT pushed to Play** (Barney's 18:51 ruling: v220 is HELD until the top-row fix, v220 stays sideload-only, v218 remains the live Play build — and that hold covers this line; the upload-signed Play AAB is built and verified below for the record only).

**What the instrument hunts (the convicted behaviour, in the addendum's terms).** Downs addressed to the top row of the search sheet's current list, in either branch (the zero-query Likely shelf and the typed predictive section alike), can fail to enter the sheet's dispatch at all — no `search-sheet-down`, branch (a) separated on device in two v220 sessions — while downs to every lower row in the same panel instance enter and resolve; the state clears after a run of dead taps on that row. Barney's own live check named the shape: "only top result in any scenario typed or not". The mechanism sits ABOVE the sheet root, outside the inspectable code; every witness the app carried lived at or below the sheet root.

**Baseline statement (the suite, honestly).** v220's baseline: **926 run / 12 failures** (LogicTest.noUntranslatedTrKeysV60, V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey, V160Test.pairedDeviceLastVerifiedRoundTrip, V163Test.visualWindowNeverTouchable, V164Test.dotsWindowed, V164Test.thresholdAndVersion, V166Test.capsuleFullyOpaque, V168Test.solidOpaqueEveryTheme, V170Test.solidArgbEveryTheme, V177Test.versionIs183, V178Test.versionIs184, V179Test.versionIs185) — reproduced on the pristine v220 tree BEFORE any v221 edit. After v221: **929 run / 12 failures — the named 12, identical name for name, ZERO new.** 929 = 926 + V221Test's 3 (all passing). NO pin was re-oracled in this build: v221 adds no tr() literals (the new line is a DiagLog line, never UI text; the changelog entry carries literal EN+HU strings) and no pref keys, so the LogicTest and V136 failure sets are untouched in content as well as in name. Suite run on the manual JUnitCore harness (Gradle test executor broken in this environment, pre-existing), with `:app:bundleDebugClassesToRuntimeJar` refreshed after the main-source edits, per the standing harness notes. Build invocation: `GRADLE_USER_HOME="$PWD/.gradle-home" ./build.sh -I toolchain/local-repo.init.gradle.kts --offline <tasks>` (the first compile attempt in this session ran without the init script and failed on plugin resolution — environment, not code; re-run with the recorded invocation).

**Signing.** Two channels, as since v215: **sideload APK = the pin** — apksigner verifies signer SHA-256 `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc` (SHA1 85:F2:4F:72…) on the shipped file, IDENTICAL to v220's cert; **Play AAB = the upload key** — keytool verifies signer SHA1 `2F:05:63:FF:69:6A:9C:B6:AA:BE:F0:FD:B0:A9:83:6F:E4:FA:C4:69` (SHA256 7E:04:7E:DA…0B:46) on the shipped file. Package `com.walhsys.foldduo`, vc227 / 0.221.0 (aapt2 badging on the APK). Single classes.dex; the shipped dex carries the instrument's line string (`activity-down host=` present, strings-verified on the shipped APK).

**Artefacts.**
- **Sideload APK:** `~/workspace/fold-duo-launcher/out/book-launcher-v221.apk` — 7,029,865 B, SHA-256 `500c3ab45b7259875681bcea568dd6076f064827aa038b8163a1461cb10b2a05`. Pin-signed; installs over v220 with data kept.
- **Play AAB:** `~/workspace/fold-duo-launcher/out/book-launcher-v221-play.aab` — 7,219,885 B, SHA-256 `90fbe1184347508881f61db6d605bbb921595e1efe9dd1f912bb058be7e00263`. Built ONLY from `bundlePlayRelease`; upload-key signed. **NOT pushed.**
- Artefact builds ran with the lint-vital tasks excluded (pre-existing environment breakage, unchanged from v213–v220).

---

## Section S1 — the Activity-level dispatch instrument (INSTRUMENTATION, NOT A FIX)

**Status, stated in the commission's terms: the top-row mechanism remains UNCONVICTED, and this build exists to separate it. Nothing in this section is a fix and nothing here is labelled one.** v220's witnesses (`search-sheet-down` at the sheet root, `search-row-down` at the row) separated branch (a) — the dead downs never reached the sheet — but both witnesses live at or below the sheet root, so the segment ABOVE it (the activity's own view dispatch, and the window boundary above that) was unobservable. This instrument is the smallest one that separates that segment, exactly as the addendum scoped it.

**The instrument.** Both hosts — `MainActivity` and `SearchActivity` — override `dispatchTouchEvent`: on every event they call the shared glue `logActivityDown(this, "main"|"search", ev)` (DiagLog.kt) and return `super.dispatchTouchEvent(ev)` untouched. The glue logs ACTION_DOWN and ACTION_POINTER_DOWN (the landing pointer's coordinates, via `actionIndex`); every other action is silent. The line, written synchronously at Activity dispatch — before the view hierarchy sees the down — via the pure builder `activityDownLine`:

`activity-down host=<main|search> x=<px> y=<px> t=<eventTime>`

Coordinates are **window coordinates** — `MotionEvent.getX/getY` at Activity dispatch, the space `dispatchTouchEvent` itself works in — NOT raw screen coordinates; that is stated here because the sheet's `search-sheet-down` coordinates are root-local, and the two pairs are comparable only via the sheet's known position in the window. `t` is the event's own `eventTime` (ms, monotonic boot clock); the DiagLog line's dated stamp rides beside it in the log. Host and position only — never content (§8). **Observation only, by construction: the override never consumes, never alters the event, and cannot throw into dispatch** (DiagLog.log swallows its own failures; the glue's MotionEvent reads are guarded; the super call's result is returned as-is).

**Its separation table (verbatim, as commissioned):** activity line present + sheet line absent ⇒ the down died inside the activity's view dispatch before the Compose root; both absent ⇒ it never reached the activity window (system / another window / IME window).

**Tests (V221Test, 3).** The line builder EXECUTES: exact shapes for both hosts (including the zero case), and pairwise-distinguishable prefixes alongside the v220 sheet/row/cancel lines, with no kind or content fields. The glue and the two overrides are Android-bound (MotionEvent, Activity dispatch — no Android runtime in this harness) and are pinned structurally in `activityDownWiringPins` — the glue's action gate, actionIndex read and DiagLog emission, and each host's override calling it with its own host token and returning super's result — **labelled as a pin, not an execution. What remains DEVICE-ONLY, in those words: the dispatch-level synchrony itself — that the line is truly written at Activity dispatch on Barney's phone, ahead of the sheet's witnesses — and the separation itself are not executable in this JVM harness; the acceptance session below is their proof.**

## Barney's acceptance session (device — this build is DEVICE-UNPROVEN until it runs)

**The session.** Install v221 over v220. Open search, tap the TOP row until it dies (or doesn't), tap row #2, then Share diagnostics promptly (the ring holds 200 lines). Read the paste against the separation table: a dead top-row tap WITH a paired `activity-down` line at its coordinates but NO `search-sheet-down` ⇒ the down died inside the activity's view dispatch before the Compose root; a dead top-row tap with NO `activity-down` either ⇒ it never reached the activity window (system / another window / IME window) — the paste either shows paired activity lines on the dead taps or names the window above the activity as the segment. Row #2's tap should show the full healthy chain (`activity-down` → `search-sheet-down` → `search-row-down` → `search-press … outcome=resolved`), which is also the positive proof the instrument itself is live on device. Either host serves (the in-launcher sheet or the standalone Boo(k) Search — the line's host token says which window received the down).

**Not in this build** (unchanged queue): the top-row FIX (ships when the mechanism convicts — not before, per the 18:51 ruling), the exact-name ranking commission (Engine Brick B artefacts first), Intent Search integration, §15 wipe-epoch adoption + master-key Undo wipe, Addendum S/T remainders, theme parity L4. **Untouched per commission:** everything else — no folds, no drive-by fixes; the §73/§74 capsule settle machinery, the v220 press path, and the home capsule baseline are byte-identical in behaviour.

# Boo(k) Launcher handover - v220 (0.220.0 / 226)

## v220 — the press path rebuilt on the conviction: a pointer-coupled hold, a settled first list, whole rows only, and every press leaving its witness

**Commission shape.** Commissioned by HQ on the dead-taps investigation (`~/workspace/ecosystem/audits/launcher-v219-search-dead-taps-trace-2026-12-27.md` — the systematic record: bisect at Barney's anchor, the last clean build v214, v215's predictive section the regression boundary, v219's gate convicted as an architectural defect) and the conviction trace (`~/workspace/ecosystem/audits/launcher-v220-conviction-trace-2026-12-27.md` — from Barney's scripted paste: pointer delivery to the predictive rows failed panel-wide during a settled window, 17:53:00–17:53:04, across concept + completion rows; the residual sub-link (a) window/dispatch non-delivery vs (b) Press emitted but collector never processed is NOT separated by that evidence, and no section below pretends otherwise). Three sections: **S1** the press path (four sub-items, each labelled by the link it addresses), **S2** the snapshot soft-spot closure (ruled by HQ under delegation, 27 Dec 14:50), **S3** SearchAppGrid instrumentation (ruled by HQ under delegation, 27 Dec 17:30). Every section carries its own executing tests; the escape hatch was live per sub-item and was NOT needed — every sub-item integrated. Install-over v219. **DEVICE-UNPROVEN — Barney's acceptance tests are named at the end of this record. NOT pushed to Play** (his verdict gates it; the upload-signed Play AAB is built and verified below).

**Baseline statement (the suite, honestly).** v219's baseline: **914 run / 12 failures** (LogicTest.noUntranslatedTrKeysV60, V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey, V160Test.pairedDeviceLastVerifiedRoundTrip, V163Test.visualWindowNeverTouchable, V164Test.dotsWindowed, V164Test.thresholdAndVersion, V166Test.capsuleFullyOpaque, V168Test.solidOpaqueEveryTheme, V170Test.solidArgbEveryTheme, V177Test.versionIs183, V178Test.versionIs184, V179Test.versionIs185). After v220: **926 run / 12 failures — the named 12, identical name for name, ZERO new.** 926 = 914 + V220Test's 12 (all passing). NO pin was re-oracled in this build: V219Test's gate tests drive PredictionListGate's legacy beginPress/endPress pair, which the extended gate keeps with identical semantics (the synthetic-id member of the same pointer set), so they pass unmodified; v220 adds no tr() literals (every new string is a DiagLog line, never UI text) and no pref keys, so the LogicTest and V136 failure sets are untouched in content as well as in name. Suite run on the manual JUnitCore harness (Gradle test executor broken in this environment, pre-existing), with `:app:bundleDebugClassesToRuntimeJar` refreshed after the main-source edits, per the standing harness notes.

**Signing.** Two channels, as since v215: **sideload APK = the pin** — apksigner verifies signer SHA-256 `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc` (SHA1 85:F2:4F:72…) on the shipped file, IDENTICAL to v219's cert; **Play AAB = the upload key** — keytool verifies signer SHA1 `2F:05:63:FF:69:6A:9C:B6:AA:BE:F0:FD:B0:A9:83:6F:E4:FA:C4:69` (SHA256 7E:04:7E:DA…0B:46). Package `com.walhsys.foldduo`, vc226 / 0.220.0 (aapt2 badging on the APK). Single classes.dex; dex register profile unchanged (largest = the pre-existing I18n chunk initialiser at 199, app logic ≤ 191, dexdump-measured on the shipped dex).

**Artefacts.**
- **Sideload APK:** `~/workspace/fold-duo-launcher/out/book-launcher-v220.apk` — 7,029,865 B, SHA-256 `076e77243e0a86f077c6095cd761c8a0f183d5bdea9fcb8192f1f20fc393052e`. Pin-signed; installs over v219 with data kept.
- **Play AAB:** `~/workspace/fold-duo-launcher/out/book-launcher-v220-play.aab` — 7,217,958 B, SHA-256 `b02c5387adf05cba8fecb6ec3868c5f5d35aedb4a60f47f2af90979baff85b57`. Built ONLY from `bundlePlayRelease`; upload-key signed. **NOT pushed.**
- Artefact builds ran with the lint-vital tasks excluded (pre-existing environment breakage, unchanged from v213–v219).

---

## Section S1 — the press path (lead)

### S1a — pointer-coupled hold (addresses the LANDINGS RACE — the investigation's architectural conviction)

**What was convicted.** v219's F1 gate was fed by the per-row interaction collector: a press was protected from a mid-press landing only if that separately-scheduled coroutine had processed the `PressInteraction.Press` before the landing's `offer()` ran. Press safety was a race, not an invariant (investigation §2/§5, conviction 2).

**The fix.** The hold is now a function of pointer state itself. Each predictive row carries two NON-CONSUMING pointer observers (PredictiveSection.kt): a down-observer in the **Initial pass** that calls `PredictionListGate.pointerDown(pointerId)` — and writes the S1d row-down line — synchronously during the down's own dispatch, before any landing can interleave on the main thread; and a release observer in the **Final pass** (after the same Up event's Main-pass click machinery has resolved the press by identity) that calls `pointerUp`, which drains the deferred list. `PredictionListGate`'s hold is now a set of live pointer ids (multi-pointer correct: the first of two releases cannot drain while the second press stands; an unknown id settles nothing). The collector NO LONGER feeds the gate at all — its one remaining job is the Cancel report (S1d). The click lambda no longer settles the gate; settlement is the release observer's, behind the identity resolution it must not precede. Nothing consumes a pointer change in either observer: the clickable sees every press exactly as before.

**Tests (V220Test S1a).** The investigation's episodes executed against the production seams (gate + `resolvePredictionPress`): (1) **settled-window** — the frozen "gami" list, ten spaced taps on the completion row, each resolving the pressed prediction, nothing draining; (2) **mid-press landing** — down on a concept row, a re-sorted list offered mid-press is deferred by the pointer hold itself, the release-time resolution picks the pressed prediction from the pre-landing list, and the Final-pass settle drains the deferred list exactly once; (3) **two-pointer hold** — first release does not drain while the second press stands. **What remains DEVICE-ONLY, in those words: the dispatch-level synchrony itself — that the observers truly run inside pointer dispatch on Barney's phone — is not executable in this JVM harness (no compose-test runtime exists in this tree, unchanged); the seam the observers call is what executes here, and the device proof is the acceptance session in S1d.**

### S1b — first-open two-step closure (addresses the FIRST-OPEN exposure)

**What was convicted.** The panel's first emission could land in two steps in both hosts (investigation §3): SearchActivity seeded `AppCache.apps ?: emptyList()` and its `LaunchedEffect(AppCache.generation)` reload landed the real list inside the panel's first seconds — a first emission computed over an empty catalogue, then wholesale replacement; the MainActivity host's ON_RESUME refresh can land after the panel opens with the same effect when a reload is owed.

**The fix.** (i) SearchActivity now seeds `AppCache.apps ?: DerivedHomeStore.loadSeedApps(...) ?: emptyList()` — the same persisted-snapshot read LauncherRoot got in v219 (L2) — so its first presented list is the settled, real one; the generation reload heals it, and a heal landing mid-press is held by S1a. (ii) Both hosts: the gate opens under an **open grace** — `beginGrace()` at first composition; the first emission BYPASSES the holds in `applyPredictionLanding` (it IS the first presented list), and every landing after it is held until the grace ends (first application + one frame via `withFrameMillis`, then `endGrace()` drains). The grace and the press hold share the gate's one pending slot: a deferred list drains only when both are clear, so a press settling during grace cannot drain early and a landing during a press cannot slip past the grace's end.

**Tests (V220Test S1b).** The **first-open episode** executed at seam level (grace defers the second landing; a press settling during grace does not drain; endGrace drains exactly once). The first-landing bypass and the SearchActivity seed are composition wiring — pinned structurally in `firstOpenWiringPins`, labelled as a pin, not an execution.

### S1c — whole rows or none (EXPOSURE CLOSURE, honestly labelled)

**Status, in the conviction trace's own terms.** The clipped-row geometry was **ACQUITTED** as the 17:53 window's cause (§Q2: the dead taps were not confined to the half-cut completion row — the full, unclipped Games row produced no arrival either). This sub-item closes the exposure the trace named separately; **it is not that window's fix and is not presented as one.**

**The change.** The predictive section's visible cap is row-quantised: the pure `wholePredictionRowsThatFit(availableDp)` (54dp row + 22dp heading — the ghosting trace's measures) caps the rendered rows at both call sites via the section's new `maxRows` parameter; a row that cannot fit whole is not rendered (it is the emission's lowest-ranked; the panel list scrolls for the rest of the panel's content). And the scroll column's trailing room is now the full 54dp fade zone (was 10dp since v72): the last live row can always be scrolled entirely above the end fade, so the fade never has to overlap a live row's press bounds at the end position.

**Tests (V220Test S1c).** The cap contract over the boundary values (heading alone fits none; heading + exactly one row; the filmed panel's three-whole-rows shape; never negative).

### S1d — synchronous pointer-level instrumentation (the CONVICTED LINK's repair path)

**What the conviction left open.** Pointer delivery to the predictive rows failed panel-wide in the 17:53 window; the paste could not separate (a) the down never reached the row's gesture detector from (b) the Press was emitted but the collector never processed it — because v219's arrival line was itself collector-emitted. **No fix is claimed for that link in this build.** What ships is the instrument that separates it by construction, as part of the fix section (conviction trace §Q4), plus the invariant fixes on the links the evidence did convict (S1a/S1b) and the exposure closure (S1c).

**The instrument.** (i) The rows' Initial-pass down-observer (S1a) writes `search-row-down kind=<kind> x=<px> y=<px>` (row-local coordinates) DURING dispatch itself. (ii) A matching non-consuming observer at the sheet root (the SearchOverlayInner root container, both hosts — they share the composable) writes `search-sheet-down x=<px> y=<px>` (root-local coordinates) in the same pass. (iii) `PressInteraction.Cancel` — the collector's silent path in v219, which ended the gate and logged nothing — now writes `search-press-cancel kind=<kind>` via the section's new `onPressCancelInteraction` hook. Every press in the instrumented path now has exactly one arrival shape and exactly one terminal shape (outcome or cancel). One reproduced dead-tap session separates the fork: sheet + row lines absent ⇒ the down never reached the sheet; sheet present + row absent ⇒ it died inside the composition's dispatch; arrival + cancel ⇒ the press path itself. v219's collector-fed `search-press-arrive` line is superseded by the row-down witness on both call sites (its builder remains in the code as the v219 record; V219Test's pins on it pass unmodified).

**Tests (V220Test S1d).** The observability assertion: the three new line shapes are exact, pairwise distinguishable by prefix alongside the v219 outcome/arrival shapes, and carry kind + position only — never a query, never a candidate id (§8). **Acceptance for the convicted link is a DEVICE PASTE (or paired-lines-on-every-tap as positive proof) — stated here so no one reads this section as a fix claim for the 17:53 class.**

## Section S2 — snapshot soft-spot closure (ruled)

Trace: `launcher-v219-snapshot-first-birth-trace-2026-12-27.md`. Ruled by HQ under delegation (27 Dec 14:50): close the soft spot pre-emptively rather than on a B verdict.

- **commit()**: `DerivedHomeStore.saveApps` and `saveCapsule` now `.commit()` — on disk before the call returns. The apps snapshot is the seed the whole home opens from; the capsule save was the trace's concrete example of a write plausibly issued in a dying process's final seconds (the 14:43:18 refresh behind the 14:43:21 death) and lost unflushed under apply(). Shelf/feed saves keep apply() — the ruling's floor was the apps snapshot, and these two are not seed-critical in the same way; stated plainly.
- **Lines**: every save now leaves `snapshot-save what=<apps|shelf|feed|capsule> n=<count>` (component + count only, §8), and the LauncherRoot seed read leaves `snapshot-seed n=<size>` exactly when a seed read happens (cold AppCache — every fresh process), with the persisted count it found. The seed read is never silent again: the next first-birth paste shows the save lines of the dying process and the seed size of the newborn one, side by side.

**Tests (V220Test S2).** The line builders' shapes execute; the commit() wiring is SharedPreferences plumbing (Android-bound, cannot execute in this harness) and is pinned structurally in `snapshotCommitAndLinePins` — labelled as a pin, not an execution.

## Section S3 — SearchAppGrid instrumentation (ruled; NOT a fix)

Trace: `launcher-izzy-library-grid-dead-taps-trace-2026-12-27.md`. Ruled by HQ under delegation (27 Dec 17:30). **Framed exactly as ruled: this section is instrumentation only — it is NOT a fix, and it is NOT part of the predictive conviction.** In v218/v219 the SearchAppGrid cells emitted no DiagLog line on press, click, cancel or long-click, so C1 — Izzy's clean, stationary, dead-centre tap with every in-code consumer acquitted — could not be spoken to by any diagnostics paste from any phone.

- Each cell now carries the SAME synchronous pointer-level pattern as S1d (not collector-based): a non-consuming Initial-pass down-observer writes `search-grid-down i=<cell index> x=<px> y=<px>` (cell-local position; index, never a package name, §8) during dispatch, and a Final-pass observer reports the press's claim: a move arriving already consumed while the press is down — the scroll ancestor taking the drag past slop, which cancels the cell's press silently with zero visible creep at offset 0 (the film's C3 shape) — writes `search-grid-cancel i=<index>` exactly once per press, via the pure `GridPressTrace` state machine (new SearchGridTrace.kt). A clean press leaves its arrival line only.
- What it buys: C1-class taps on Izzy's surface become diagnosable from a paste — arrival present with no click ⇒ death inside the cell's gesture handling; arrival absent for a filmed tap ⇒ window/delivery convicted on this surface too. Nothing about the grid's press behaviour itself is changed.

**Tests (V220Test S3).** The state machine executes (no down → no claim; clean press → no claim; claimed press → exactly one report; a new press re-arms) and the line shapes (index + position only).

## Barney's acceptance tests (device — this build is DEVICE-UNPROVEN until these pass)

1. **The scripted session (S1 — the convicted link's acceptance).** Open search and AT ONCE tap Likely row #1; then type "gami" and tap the "gaming" completion row through any dead spell; then Share diagnostics PROMPTLY (the ring holds 200 lines). Every tap must show its lines — `search-sheet-down` + `search-row-down` at the tap, then a terminal `search-press` outcome or `search-press-cancel` — or the lines name the link: sheet+row absent = the down never reached the sheet; sheet present + row absent = it died inside the composition's dispatch; arrival + cancel = the press path itself. If no dead tap recurs, the paired lines on every tap are the positive proof. Also on this session: the first tap on Likely row #1 must launch it (first-open), and the first "gami" completion tap must rewrite to "gaming" (settled window).
2. **Long absence → home (S2).** Use other apps for a good while, then go home: home must open POPULATED at first frame, feed=warm once a fetch has landed, capsule's first derive showing content. The paste must now also carry `snapshot-save` lines from before the death and a `snapshot-seed n=<size>` from the rebirth — the seed read is never silent again.
3. **The grid session (S3).** A Search-device grid session (Izzy's surface): taps on grid apps leave `search-grid-down` arrival lines, and a press claimed by scrolling leaves `search-grid-cancel`. (Izzy's own phone gains this when a build she installs carries it — her current Play build predates the instrument, as the trace states.)

**Not in this build** (unchanged queue): Intent Search integration (next Launcher build's section 1), §15 wipe-epoch adoption + master-key Undo wipe, Addendum S/T remainders, theme parity L4. **Untouched per commission:** §73/§74 capsule settle machinery, v218 S1's landing fallback, the settled fade behaviour of other surfaces, the home capsule baseline.
# Boo(k) Launcher handover - v219 (0.219.0 / 225)

## v219 — coming home no longer looks like a reload, predicted rows keep their promises, and the home swipe gates shrink to what they protect

**Commission shape.** Commissioned by HQ 27 Dec 13:15 on Barney's "Go ahead" (13:02) and "Can't we fix all possibilities?" (13:15), with three folded addenda under the build-consolidation rule, each separately reported below: **S-BATT** (13:16, battery exemption surface + the S7 evidence note), **T2-B** (13:31, Route B adoption REPLACING the commissioned Route A interim), **S-GATES** (13:54, home swipe touch-down gates), and **T1-D** (14:13, the zero-query delta inside T1). Every section carries its own executing tests; the escape hatch was live per section and was NOT needed — every section integrated. Install-over v218. **DEVICE-UNPROVEN — Barney's acceptance tests are named at the end of this record. NOT pushed to Play** (his verdict gates it; the upload-signed Play AAB is built and verified below).

**Baseline statement (the suite, honestly).** v218's baseline: **895 run / 12 failures** (LogicTest.noUntranslatedTrKeysV60, V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey, V160Test.pairedDeviceLastVerifiedRoundTrip, V163Test.visualWindowNeverTouchable, V164Test.dotsWindowed, V164Test.thresholdAndVersion, V166Test.capsuleFullyOpaque, V168Test.solidOpaqueEveryTheme, V170Test.solidArgbEveryTheme, V177Test.versionIs183, V178Test.versionIs184, V179Test.versionIs185). After v219: **914 run / 12 failures — the named 12, identical name for name, ZERO new.** 914 = 895 + V219Test's 20 − 1 net (V215Test.coreVersionIs020 renamed coreVersionIs030, count-neutral). Three pins were re-oracled during the build, each disclosed where it happened: (i) the three V218Test executed-term pins, re-oracled TWICE — first to Route A when that was the ruling, then to Route B when the addendum superseded it before shipping (Section T2-B); (ii) V217Test.searchPathWiringPins' resolvePredictionPress literal — the call sits one indent level deeper after T1's click-path tail grew; the wiring it pins (identity resolution at release) is unchanged (Section T1); (iii) V196Test.coreVersionRecorded + V215Test.coreVersionIs020→030 — the canonical shared core's BookCore.VERSION moved 0.2.0 → 0.3.0 in the sources this build compiles (Route B / shared-core work); both pins record the compiled canonical value, the same recorded-value reconciliation v215's HANDOVER disclosed for 0.1.0 → 0.2.0. v219 adds new tr() literals (battery prompt/row, S-GATES needs none); untranslated keys fall back to English via tr() — LogicTest.noUntranslatedTrKeysV60 was already a named baseline failure and remains exactly that one failure. One new pref key (`batteryPromptAskedV219`, S-BATT) and one new derived-cache prefs file (`foldduo_derived`, L1) — V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey likewise remains a baseline failure by name. Suite run on the manual JUnitCore harness (Gradle test executor broken in this environment, pre-existing), with `:app:bundleDebugClassesToRuntimeJar` refreshed after main-source edits and the harness classpath regenerated, per the standing harness notes.

**Signing.** Two channels, as since v215: **sideload APK = the pin** — apksigner verifies signer SHA-256 `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc` (SHA1 85:F2:4F:72…) on the shipped file, IDENTICAL to v218's cert; **Play AAB = the upload key** — keytool verifies signer SHA1 `2F:05:63:FF:69:6A:9C:B6:AA:BE:F0:FD:B0:A9:83:6F:E4:FA:C4:69` (SHA256 7E:04:7E:DA…0B:46). Package `com.walhsys.foldduo`, vc225 / 0.219.0 (aapt2 badging on the APK). Single classes.dex; dex register profile unchanged (largest = the pre-existing I18n chunk initialiser at 199, app logic ≤ 191, dexdump-measured on the shipped dex).

**Artefacts.**
- **Sideload APK:** `~/workspace/fold-duo-launcher/out/book-launcher-v219.apk` — 7,013,481 B, SHA-256 `1cc0763d016db223069603ce3e9566b9c932cd8e2a10b7b228509224587f3e61`. Pin-signed; installs over v218 with data kept.
- **Play AAB:** `~/workspace/fold-duo-launcher/out/book-launcher-v219-play.aab` — 7,206,939 B, SHA-256 `86133545d0a6e425ad00856d3d1440f152e6003026f5dfac0f7b0f7bd8da2cc8`. Built ONLY from `bundlePlayRelease`; upload-key signed. **NOT pushed.**
- Artefact builds ran with the lint-vital tasks excluded (pre-existing offline environment breakage, unchanged from v213–v218). R8 emitted its standing kotlin-metadata warnings (present in prior builds).

---

## Lead brick — the reload, every convicted path (L1–L6)

Traces: `launcher-reload-after-absence-trace-2026-12-27.md` + `launcher-v218-home-reload-trace-2026-12-27.md`. Two device captures convicted background death in kind for the overlay stack (birth clusters 27 Dec 11:49 after a ~37 s gap and 13:08:56 after a ~4m15s gap; empty-first derive; no loop), and Barney's clarification (13:11) fixed the symptom's address: "I see reload when I go back home, not on the overlay."

- **L1 — persisted derived-HOME snapshot.** New `DerivedHome.kt`: pure escaped codecs (AppMeta, ShelfSnapshot, FeedSnapshot, CapsuleRecord) + `DerivedHomeStore` in its own prefs file `foldduo_derived` (derived cache, never user data). App-list metadata persists via `AppCache.store()`; the For now shelf persists on every landed recompute; the Discover feed persists on fetch and restores once per process. Every surface seeds synchronously at first composition and is healed by the existing fingerprint/recompute paths.
- **L2 — seeded apps.** `LauncherRoot` now seeds `AppCache.apps ?: DerivedHomeStore.loadSeedApps(context) ?: emptyList()` — the warm-cache read SearchActivity already had; the home previously seeded `emptyList()` unconditionally (MainActivity.kt:3524 in the v218 tree). Seed entries are real AppEntrys with no icon pixels (UserHandles matched to live profiles by hash); the heal pass replaces them wholesale.
- **L3 — disk icon cache.** `IconDiskCache` (files/iconcache, keyed package+version+style): `loadApps` warms the memory Lru from disk before any package decode and writes decoded icons through, so a cold start's remaining visible cost — per-icon decode — is a file read.
- **L4 — capsule persisted derivation.** `IslandState.seedPersistedDerivation(records)` fills only empty state; the overlay service seeds from `DerivedHomeStore.loadCapsule` BEFORE window birth, and the listener's seed path persists each new derivation (removals covered by the scheduled re-seed). A cold birth derives the real last notification set first, reconciling on listener connect — not empty-first.
- **L5 — trim handlers.** Pure `iconTrimAction(level)` (≥ COMPLETE(80) → empty the cache; ≥ RUNNING_LOW(10) → halve it; else nothing) + `applyIconTrim`, wired from both `MainActivity.onTrimMemory` and `BookApplication.onTrimMemory`. The 32 MB icon LruCache is the named target, as traced.
- **L6 — instrumentation.** Three DiagLog lines: `process-birth pid=… startUptimeMs=…` first in BookApplication.onCreate (with the `ProcessBirth` token); `home-create saved=… proc=<token> apps=<size|-1> feed=<cold|warm>` in MainActivity.onCreate; `home-first-apps n=… afterMs=…` at the first non-empty apps assignment. The next reload, if there is one, says which kind it was (whole-process vs service-only — the open sub-question this instrumentation exists to close).

**Tests (V219Test L-block).** Codec round-trips for all four record types (including escaped-delimiter payloads and empty-input nulls); `loadSeedApps` profile matching is Android-bound and covered by construction; the trim policy over the platform levels (one oracle correction during the build: the test first asserted RUNNING_LOW = 40 from memory — the platform constant is 10 and the production code references the constant, so the TEST was corrected, not the code).

**The S7 narrative (evidence note, Barney via HQ 13:16).** Samsung's per-app battery setting is ALREADY Unrestricted for the Launcher, and both convicted deaths (11:49, 13:08:56) happened anyway — **that setting is ACQUITTED** as the killer at its current setting. S7(A)'s remaining value is the Doze-whitelist exemption (S-BATT below — a DIFFERENT switch from Samsung's per-app usage setting). The real weight of this fix sits on the invisibility layers L1–L4 plus the trim handlers L5: if the process still dies in the background, the death no longer shows.

## Section T1 — tap-drop: F1 press gate, F2 outcome lines, F3 honest submit

Trace: `launcher-v218-concept-tap-drop-trace-2026-12-27.md` (taps never reached the handler; convicted mechanism class = mid-press list landings — disposal/displacement from the async pipeline).

- **F1.** `PredictionListGate` (PredictiveAdapter.kt): while any row press is in progress, pipeline landings are DEFERRED (latest-wins) and handed back exactly once when the press ends. The section reports Press → gate begins; the click path resolves identity, picks/cancels, then ends the press; PressInteraction.Cancel (scroll-claimed press) also ends it — the gate cannot stick. `resolvePredictionPress`'s honest cancel returns to meaning "already gone when pressed".
- **F2.** One DiagLog line per press outcome via the pure `pressOutcomeLine` (kind token, resolved/cancelled, effect, occurred — never the query, never the id, §8), emitted by the handler for resolved picks and by the section for identity cancels.
- **F3.** `submitGoogle` now returns whether an activity actually started; ExecuteSearch's `occurred` IS that result — the §7 acceptance count/fold gate on executions that visibly happened (v218 set `occurred` unconditionally while submitGoogle swallowed failures).

**CARRIED NOTE (verification shape, as commissioned).** The trace's reproducing test is a Compose UI test (down/hold/swap/up against the real composition); this tree's harness is JVM JUnitCore with NO compose-test runtime, and none was added in this build. What shipped instead: V219Test executes the production gate seam on the JVM (deferral during press, latest-wins, exactly-once hand-back, no-press pass-through) and the outcome-line builder. **What remains DEVICE-ONLY: the pointer-level proof that a mid-press landing no longer cancels a press on Barney's phone — the interim device proof is the F2 line plus a filmed session, per the trace §5/§7.**

**Tests (V219Test T1).** Gate deferral/latest-wins/exactly-once; outcome-line shape for resolved and cancelled presses.

## Section T1-D — the zero-query delta (addendum 14:13, inside T1)

Trace: `launcher-zeroquery-row-taps-trace-2026-12-27.md`. A new device film (zero-query "Likely right now" taps dropped for ~4 s on a pixel-constant list, then one lands) **ACQUITS T1's F1 mechanism for that case** on three independent grounds (no churn source in evidence; keyed rows survive same-content reassignment by construction; the failure/success boundary is temporal, not spatial), and acquits the handler, the scrim, the sheet shield, the edge fade and both capsule artefacts with positive evidence. **T1 as scoped was NOT SUFFICIENT for this case.** The delta, all three parts integrated:

- **D1.** The zero-query Likely section now renders OUTSIDE and ABOVE the panel's `verticalScroll` column — the scroll region starts beneath it. The shelf was the column's first child; that scrollable ancestor is the only element in these rows' press path with silent press-cancel power. The typed branch's layout and everything below the shelf keep their scroll behaviour.
- **D2.** F2 gains the ARRIVAL line: the `PressInteraction.Press` the section already collects for the gate now logs `search-press-arrive kind=<kind>` (pure `pressArrivalLine`, both section call sites), distinct from the outcome line. One diagnostics share now separates: arrival + cancelled + an assignment in flight (F1's class) / arrival + cancelled on a frozen list (ancestor claim — D1's class) / no arrival despite filmed taps (window-level delivery).
- **D3.** T1's acceptance proof gains the zero-query episode, named in the acceptance tests below.

**HONEST STATUS, in the trace's own terms: D1 removes a convicted EXPOSURE — the mechanism itself is NOT convicted** (the film is consistent with a scrollable claim — slop-scale travel on failed contacts, a stationary successful contact — but shows no content creep). D2's arrival lines are the instrument that closes the case on device, together with the trace's deciding capture: the `search-predict len=0` lines inside a reproduced tap window plus the arrival/outcome pairs.

**Tests (V219Test T1-D).** The arrival line's shape and its distinctness from the outcome line. D1 is a composition change; its proof is the device episode (D3), not a JVM test — stated plainly.

## Section T2-B — executed term: Route B ADOPTED (replaces T2 / Route A)

Trace: `launcher-v218-concept-executed-term-trace-2026-12-27.md`; Engine record: `~/workspace/ecosystem/shared-core/ROUTE-B-HANDOVER.md`. Barney's ruling (13:08): "A but just until B is ready to implement". The Engine dept declared Route B ready DURING this build (13:31 addendum) — **so NO Route A code ships: the label-execution interim was superseded before ever reaching a device.** Fold verdict: **INTEGRATED.**

- `conceptSearchText(p)` resolves the concept's record — `describeConcepts` first, then `ContentTopics.byId` — and returns its curated `searchPhrase` (fallback: the record's `displayName` lowercased, only then the row label). The pre-B chain (first word of a matching-vocabulary list — "Gaming news" → "game", 31 of 51 concepts divergent, five settings concepts all → "settings") is deleted, not kept as a fallback.
- `conceptDisplayName(id)`'s ID-string derivation RETIRES: labels come from the record's `displayName` via the same lookup (`conceptRecord`). The derivation survives only as the fallback for an id with no record (none exists in the shipped vocabulary). Label fixes now live: call → "Phone calls", wifi → "Wi-Fi", science-space → "Science & space", health-fitness → "Health & fitness", books-reading → "Books & reading". Sole declared divergence in the golden table: social → displayName "Social", searchPhrase "social media".
- The three V218Test pins re-oracled to Route B: `conceptSearchText(games) == "games"`; gaming-news → `ExecuteSearch("gaming news")`; row title `"Games → games"`.

**Tests (V219Test T2-B — the golden-table test).** For EVERY record in both vocabulary tables (51 ids, ≥ 40 asserted): executed term == that record's `searchPhrase`, `conceptDisplayName(id)` == its `displayName`, the pick effect executes the phrase, and the row title promises it. The filmed case is pinned by name (gaming-news → "gaming news"). Note on the core's own runner: the handover's standalone `run-vocabulary.sh` is NOT present in this tree (its `VocabularyVectorMain.kt` is); the vocabulary contract is exercised here against the compiled core sources by the golden-table test, and the core's frozen vector files were not touched by this build. The known core caveat stands as the Engine dept recorded it (full `run-vectors.sh check` currently dies in Brick A's mid-flight profile-sync module; the five suites verified green before/after Route B via subset replica are listed in ROUTE-B-HANDOVER §6) — it is not Route B's and not this build's doing.

## Section T3 — ghosting and the cut row

Trace: `launcher-v218-search-ghosting-trace-2026-12-27.md`.

- **1a — tagged prediction state.** Predictions are held as `TaggedPredictions(query, items)`; the branch follows `predictiveBranchQuery(predictions)` — it flips only when the first emission FOR THE NEW QUERY lands, so a heading never sits over another query's rows during the debounce + compute window. The contract is a pure seam and JVM-tested.
- **1b — opacity.** The search panel AND the Library sheet (same shape, same fix, ruled IN) paint `theme.sheetSolid` instead of the translucent `theme.sheet` — exactly two call-site replacements, mirroring the v175 capsule override. Other surfaces' `theme.sheet` uses are untouched.
- **Cut.** `scrollEndDistancePx(maxValue, value, armUntilMeasured)` is pure and extracted: an unmeasured-but-overflowing list (maxValue still at its sentinel) arms the end fade instead of returning 0. This surface's bottom fade zone is parameterised to 54 dp (≥ one row); `verticalScrollWithEdgeFade`'s new parameters default to the settled behaviour, so no other surface's fade was silently re-defaulted.

**Tests (V219Test T3).** The tagged-branch contract (branch follows the tag, not the in-flight query) and the end-distance contract (sentinel-armed, fits → 0, measured remaining).

## Section S-BATT — battery exemption surface (addendum 13:16, ruled shape)

- **Manifest:** `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` added — the one new permission in this build.
- **(i) One-time prompt.** On the home screen, shown exactly once by the pure `batteryPromptDecision(asked, exempt)`: SHOW only when unasked + unexempt; dismissal AND decision both persist the asked flag (`batteryPromptAskedV219`), so it never repeats; it never appears during the first-run wizard (`setupWizardPending` suppresses it).
- **(ii) Settings row.** Settings → About & access → Battery exemption, carrying the same action with live state text (pure `batteryRowStateText(exempt)`): grant from the row at any time, or open the system battery-optimisation settings when already exempt. The request intent falls back to the settings list when the direct intent is unavailable.
- This is Android's Doze whitelist — a different switch from Samsung's per-app setting (see the S7 narrative in the lead brick). This section gates nothing else in the build.

**Tests (V219Test S-BATT).** The decision policy over all four asked/exempt combinations and the row state text for both states. The Android-bound intent/prefs plumbing is construction-pinned by the policy's call sites — stated plainly, as with v218 S4's Android-bound frames.

## Section S-GATES — home swipe touch-down gates (addendum 13:54)

Trace: `launcher-home-swipe-touchdown-consumers-trace-2026-12-27.md`. The film's dropped swipes died at the detector's own touch-down gates, NOT by child consumption (the detector observes in the Initial pass, upstream of every child; no Main-pass child can starve it). Two gates were drawn wider than the behaviour they protect, and a gate-skipped down recorded nothing. Fold verdict: **INTEGRATED** (all three parts).

- **(a) Rail exclusion shrunk to the dock.** `inDockZone` no longer tests the full 92 dp rail strip / 110 dp bottom strip: the gate hits only inside the dock's ACTUAL published bounds (`DropZones.dockBounds`, root-converted exactly like the widget-bounds test). Empty rail above/below the dock pulls again; the dock surface itself stays gated, so tap and long-press-drag keep their protection where they actually live. The strip test survives ONLY as the fallback for "dock bounds not yet published" (before the dock's first layout).
- **(b) Widget gate split by kind.** `DropZones.widgetPullExempt`: the tap-only built-in Suggested (For now) shelf publishes its bounds PULL-EXEMPT — a down starting on the shelf reaches the pull detector (its taps still resolve as taps; the pull fires only past the 72 dp threshold). Native hosted widgets stay gated exactly as v135 set them — they own their touches and may scroll. The exempt flag is published/cleared with the bounds (visible-page publication, off-screen removal, disposal).
- **(c) Observability.** A gate-skipped down now RECORDS a GestureStats outcome before the `continue`: `gate-dock` / `gate-widget` / `gate-island` / `gate-page` / `gate-edit` / `gate-multi`, outcome BLOCKED (the stats hook's existing opt-in aggregate shape, extended in coverage, not in form). This class is diagnosable from the device next time instead of needing film forensics.
- Gate decisions are extracted pure (`pullDownGate` / `dockGateHit` / `widgetGateHit` / `gateStatsId`, HomeGestures.kt) — the detector calls exactly these.

**Tests (V219Test S-GATES, pure-function, per the trace).** Rail-above-dock fires (bounds miss despite the strip fallback being true); on-dock doesn't; pre-layout fallback stands; shelf bounds exempt; native widget gated; every gate maps to a distinct stats id. Pass-ordering/interop dispatch is Compose/AndroidView runtime behaviour the JVM harness cannot reproduce — the device proof is the four-start capture named in the acceptance tests.

## Barney's acceptance tests (device — this build is DEVICE-UNPROVEN until these pass)

1. **Reload (lead brick).** Use other apps for a good while (an hour+, ideally past a memory-pressure moment), then go home: home must open POPULATED — apps, For now shelf, Discover feed and capsule contents present from the first frame, no empty-then-fill. If anything still reloads, share Diagnostics: the `process-birth` / `home-create` / `home-first-apps` lines now say which kind it was.
2. **Typed tap (T1).** Type in search and tap a concept row WHILE results are still landing: the press must land on the row pressed. 
3. **Zero-query episode (T1-D / D3).** Open search, DON'T type, and tap Likely row #1 as the FIRST tap: it must launch immediately. If a dead tap ever recurs here, share Diagnostics — the arrival/outcome line pair names the segment.
4. **Executed term (T2-B).** Tap the "Gaming news" row: it must search **"gaming news"** (not "game"). Spot-check a renamed row (Wi-Fi, Phone calls) — the row's title promises the phrase its tap searches.
5. **Ghosting/cut (T3).** Start typing: no old list under the new heading, not for a beat; the search panel is fully opaque (home clock does not show through); the Likely/Predicted list's last row fades instead of being cut.
6. **Battery (S-BATT).** The exemption prompt appears EXACTLY ONCE (dismiss it — it must never return; the Settings → About & access → Battery exemption row must still offer the action and show the live state).
7. **Swipe gates (S-GATES) — the four-start capture.** Swipe up starting (i) on EMPTY RAIL beside/above the dock → pull fires; (ii) ON the dock surface → pull does NOT fire; (iii) ACROSS the For now shelf → pull fires; (iv) on a native scrollable widget → the widget scrolls and the pull does NOT fire.

**Not in this build** (unchanged queue): Intent Search integration (next Launcher build's section 1), §15 wipe-epoch adoption + master-key Undo wipe, Addendum S/T remainders, theme parity L4. **Untouched per commission:** §73/§74 capsule settle machinery, v218 S1's landing fallback, the settled fade behaviour of other surfaces, the home capsule baseline.

---

# Boo(k) Launcher handover - v218 (0.218.0 / 224)

## v218 — the post-close touch block, the amended search core, sync chunking, Throwable coverage, honest predicted rows, and a calendar date

**Commission shape.** Lead section from the post-close touch-block trace (`~/workspace/ecosystem/audits/launcher-capsule-postclose-touch-block-trace-2026-12-27.md`), plus four folded sections under the build-consolidation rule, each separately reported with its own executing tests: S2 (guarded reverse-prefix core adoption), S3 (chunked sibling publish + append order, from the sync diversion/stranding audit), S4 (Throwable coverage, from the v216 Vault-unlock crash trace candidate 2), S5 (predicted rows: no dead taps + honest reasons, from the v217 predicted-rows trace, with decision (a) RULED by Barney — concept tap = search execution — and decision (b) RULED by HQ — the shared core owns the completion exclusions and reason ordering), and S6 (Barney via HQ: the glance clock's date opens the calendar). A seventh fold question (S7, reload-after-absence) was judged at artefact stage and is CARRIED, per half, below — nothing forced. **Core version shipped: ONE unified shared core** — `PredictiveSearch.kt` as shipped in the shared-core tree at 27 Dec 11:10 (guarded reverse-prefix + contribution-order reasons with same-match mutual exclusion + the unified degenerate-completion rule: equality AND proper-prefix, one startsWith check), adopted identically by S2 and S5; no fork, no local edit of matching behaviour. Install-over v217. **DEVICE-UNPROVEN — Barney's test is the acceptance pass: expand a card over an app, close it, type immediately — taps must land during the Mini dwell, not at pancake. NOT pushed to Play** (his verdict gates it; the upload-signed Play AAB is built and verified below).

**Baseline statement (the suite, honestly).** v217's baseline: **873 run / 12 failures** (LogicTest.noUntranslatedTrKeysV60, V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey, V160Test.pairedDeviceLastVerifiedRoundTrip, V163Test.visualWindowNeverTouchable, V164Test.dotsWindowed, V164Test.thresholdAndVersion, V166Test.capsuleFullyOpaque, V168Test.solidOpaqueEveryTheme, V170Test.solidArgbEveryTheme, V177Test.versionIs183, V178Test.versionIs184, V179Test.versionIs185). After v218: **895 run / 12 failures — the named 12, identical name for name, ZERO new.** 895 = 873 + V218Test's 22 (all passing). v218 adds ONE tr() literal ("Open calendar app", S6) WITH its translations added beside "Open clock app" in I18n.kt, and no new pref keys. Suite run on the manual JUnitCore harness (Gradle test executor broken in this environment, pre-existing), with `:app:bundleDebugClassesToRuntimeJar` refreshed after main-source edits and the harness classpath regenerated, per the standing harness notes.

**Shared-core vectors (S2/S5 gate).** `run-vectors.sh check` re-run against the adopted core: every family reproduces its frozen outputs — intent 276 ×2, sync 184, search 55 ×2, learning 47, classifier 52, **predictive 57/57** (37 at the reverse-prefix freeze, +17 from the reasons change's P15–P19, +3 from the proper-prefix P20). During the build, P20's freeze briefly lagged its code (check reported its 3 outputs computed-but-not-frozen); the computed values were verified independently here against the scenario's stated expectations (ids `compl.gameplayvideos,app.game`, scores 3.0/2.4), and Engine froze them at 11:25 with exactly those values — the final check is fully green, canary OK per Engine's handover.

**Signing.** Two channels, as since v215: **sideload APK = the pin** — apksigner verifies signer SHA-256 `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc` (SHA1 85:F2:4F:72…) on the shipped file, IDENTICAL to v217's cert; **Play AAB = the upload key** — keytool verifies signer SHA1 `2F:05:63:FF:69:6A:9C:B6:AA:BE:F0:FD:B0:A9:83:6F:E4:FA:C4:69` (SHA256 7E:04:7E:DA…0B:46). Package `com.walhsys.foldduo`, vc224 / 0.218.0 (aapt2 badging on the APK; merged manifest on the AAB). Single classes.dex; dex register profile unchanged (largest = the pre-existing I18n chunk initialiser at 199, app logic ≤ 191, dexdump-measured on the shipped dex).

**Artefacts.**
- **Sideload APK:** `~/workspace/fold-duo-launcher/out/book-launcher-v218.apk` — 6,980,661 B, SHA-256 `b9ebfad18a0af4f595e8d6759fdf5698b971838c4129a449cd2c81ed6f40e32a`. Pin-signed; installs over v217 with data kept.
- **Play AAB:** `~/workspace/fold-duo-launcher/out/book-launcher-v218-play.aab` — 7,179,915 B, SHA-256 `deb9a0949bb1199cd058ea053788123605be9422fab13bdb5c2efaa622b47d70`. Built ONLY from `bundlePlayRelease`; upload-key signed. **NOT pushed.**
- Build note: the first `bundlePlayRelease` run was lost to a runtime restart mid-build (no output produced; the stale v217 AAB in the outputs folder was identified as such and NOT shipped); the bundle was re-run incrementally to a clean BUILD SUCCESSFUL and the shipped AAB is from that run, hash- and signer-verified after the fact. Artefact builds ran with the lint-vital tasks excluded (pre-existing environment breakage, unchanged from v213–v217).

---

## Section 1 — S1 (LEAD): landing-handoff insurance

**What was convicted (trace).** After the X close (Expanded→Mini), `executeLandingHandoff` armed the full-screen sheet's retirement on `CapsulePresentBeforeRemove` with NO frame-beat fallback — the only one of the three handoffs without one (SmallHandoff and ExpansionHandoff both carry one). The incoming Mini branch's `onGloballyPositioned` witness provokes no fresh report (permanent rect, diff-gated sync), so the presented signal never fired and the sheet stood visible, full-screen and touchable for the whole Mini dwell, consuming every touch outside the pill rect, until the Pancake command's `flushPendingRetirements` released it. Barney's film: ~4 s of Gboard taps reaching nothing after a close, touches landing exactly at pancake.

**The fix, exactly the trace's shape.** New pure seam `CapsuleLandingFrameBeat` (MotionEngine.kt): `onBeat(core, pairMatches)` returns true only at beat ≥ 2 via `core.onPresented()`, and only when the pair matches and the core is armed. `executeLandingHandoff` now posts a self-reposting `postOnAnimation` runnable on the incoming standing window that completes `completeHandoff("framebeat")` through the seam. The presented signal remains the normal path; the core's arm/disarm ordering still guarantees exactly-once. Invariant established: when the Mini dwell begins, the sheet is already retired. No change to the dwell, the route table, the presenters, or any window geometry; §73/§74 settle machinery otherwise untouched.

**Tests (V218Test S1, 3 executing + 1 pin).** The trace's scripted episode over the production route + core + seam: fake warm-branch witness (reports once pre-arm, never post-arm) → Expanded→Mini latch routes `LandingHandoff` → beat 1 leaves the core armed → beat 2 retires at "framebeat" → the Pancake latch's flush finds nothing armed. Regression row: a post-arm witness wins at "presented" and the fallback no-ops. Foreign-pair row: beats for another pair never touch the core. Plus a labelled structural pin on the executor segment. **Verified against the v217 source (f22db88): v217's landing segment contains 0 `postOnAnimation` and no "framebeat" — the pin and episode fail on v217, as required.**

## Section 2 — S2: reverse-prefix core adoption

**What changed.** Nothing locally: the Launcher compiles the shared-core search-rank sources directly, and v218 adopts `PredictiveSearch` AS SHIPPED — the guarded reverse-prefix (Q_PREFIX only when `word.length >= 3 && word.length * 2 >= token.length`; `STEM_MIN_WORD = 3`) is in the adopted file, header citing the 00:29 ruling and vectors P11–P14. This closes the filmed "xbo"→"X" row and the ruling's "go"→"google" / "app"→"application" fragments; genuine stems (photos→Photo, facebook→Face, training→Train) still match at PREFIX grade. No fork, no local edit of matching behaviour.

**Tests (V218Test S2, 2 executing).** The production core's `predict` on the filmed row and the ruling's fragments (all empty) and on the genuine stems (PREFIX present). Plus the full shared-core vector re-run reported in the header (predictive family then at 37 outputs; the family grew to 57 with S5's core, same adopted file).

## Section 3 — S3: chunked sibling publish + append order

**What was convicted (diversion/stranding audit §3a/§6 item 2).** v217's `publishSyncToBrowser` appended to the signed log BEFORE the 400,000-char cap check, so a stuck publish grew its own log on every trigger; and the cap had no fallback — an over-cap package simply never sent.

**The fix.** SyncCore.kt gains the pure length model and planner: `syncPackageTextLength(payloadBytes, envelopeChars)` (envelope + 4·⌈(payloadBytes+16)/3⌉), `SYNC_CHUNK_PLAN_MARGIN_CHARS = 256`, and `planSyncPublishChunks(...)` (greedy whole-update groups planned against cap − margin; null when one update alone cannot fit; records are never split). SyncLauncher.kt: the chain append is split into `buildSyncUpdates` (signs, does NOT commit) + `commitSyncUpdates` (commits only while the store head is unchanged; empty chain trivially commits); `appendSyncUpdates` keeps build+commit atomicity under the reentrant lock for the revoke/wipe callers. The publish path now: content-hash gate unchanged → build speculatively → serialise + encrypt the full payload → if it fits, the single package exactly as before; else plan chunks from the real payload's per-line bytes (null plan → return, nothing appended or stamped) → encrypt and verify every group ≤ cap (any failure aborts, nothing committed) → one chain commit → broadcast every text to all auto peers → stamp the gate only after the route completes.

**Tests (V218Test S3, 2 executing + 1 pin).** The length model against the envelope math; the planner (one group / split at an update boundary / single-oversize refusal / empty set); a labelled pin on the publish segment's build → plan → commit → broadcast ordering and the absence of `appendSyncUpdates` from it. (The pin's first form assumed a single linear order; the shipped body branches single/chunked, each committing after its own sendable outcome is known — the pin was corrected to assert exactly that, per-branch, and the correction is recorded here rather than hidden.)

## Section 4 — S4: Throwable coverage

**What changed (vault-unlock crash trace candidate 2 — insurance).** The named frames now catch Throwable, not Exception only: `SyncAppReceiver.onReceive`'s main-thread frame (the extra's unmarshal, the safe-mode gate, goAsync — previously uncaught as a frame; the pending result is finished in the catch); `SyncAppService.onTransact` (outer catch, the nonce-echo catch, and the reply-repair catch); `SyncProvider.call`'s hello/prove branches, and its ping branch — previously catching NOTHING — now wrapped, answering code 0 + `SYNC_REASON_NO_ANSWER` per the shared contract.

**Tests (V218Test S4, 3 pins — stated honestly).** These frames are Android-bound (Parcel / Bundle / provider plumbing) and cannot execute in the JVM harness; coverage is by construction and pinned structurally: onTransact's catches are Throwable-wide with no Exception-only catch left in the frame; `call` carries ≥ 3 Throwable catches and no Exception catch; the receiver's main frame carries the unmarshal inside a Throwable catch. This section claims construction-level assurance, not an executed reproduction — the trace's candidate was itself an insurance item, not a convicted throw site.

## Section 5 — S5: predicted rows — no dead taps + honest reasons

**What was convicted (dead-taps trace).** `onPredictionPick` rewrote the query for concept and completion picks; when the rewrite string equalled the current query the tap was a literal no-op — yet `noteAccepted()` and the §7 explicit-pick fold had already run at handler entry, polluting the scoreboard and folding EXPLICIT learning for choices never perceived. Duplicate labels with opposite behaviour rendered side by side ("Games" × 2). Reason lines stacked up to three phrases in enum order, double-naming one match, truncated mid-word.

**Decision (a) — RULED by Barney (27 Dec 10:12, the trace's recommendation): concept tap = SEARCH EXECUTION.** A concept pick now fires the overlay's existing search-submit path (`submitGoogle`) with the concept's canonical text (`conceptSearchText` — the same vocabulary chain the old branch used: describe-it target words → Content Topics keywords → label). It fires identically when the text equals the current query — that equality was the dead tap. Completions stay QUERY REWRITE.

**Decision (b) — RULED by HQ: the core owns it, and the core SHIPPED.** The adopted core (see header) emits reasons strongest-first in contribution order with same-match mutual exclusion, and excludes degenerate completions at emission under one unified rule (a COMPLETION is emitted only if it strictly extends the typed query — equality and proper-prefix in one startsWith check, destinations/concepts untouched). NO local exclusion and NO local priority table were built. The adapter contract is render `reasons[0]` only, which is what the renderer now does.

**Launcher-side pieces.** (1) The pick effect is decided first by the pure `predictionPickEffect` (Navigate / ExecuteSearch / RewriteQuery / NoEffect); the handler executes exactly that. (2) Predictability: rows are titled by `predictionRowTitle` — a concept row reads "<Label> → <search text>", a completion row shows the exact query text it completes to, destinations keep their labels — no two simultaneous rows share a label with different behaviour. (3) Honest learning: `noteAccepted()` + `foldExplicitPick` run BELOW the branch, under an `occurred` gate; a completion equal to the query (should the pre-adoption core ever emit one) is a NoEffect and counts nothing — the floor stays as defence in depth. (4) `predictiveReasonText` renders ONE phrase — the core's first emitted reason.

**Tests (V218Test S5, 5 executing + 1 pin).** The pick decision over the filmed cases (concept executes at query "game", "gameplay" and ""; completion rewrites unless equal; destinations navigate); the duplicate-label titles ("Games → game" vs "games"); the single-phrase reason line over the filmed stacking case; the adopted core executed at "game" (equality completion absent from emission, "Gameplay" present, concept row's reasons lead with EXACT and carry no same-match CONCEPT) and at "gameplay" (proper-prefix completion excluded, extending completion + same-label destination emit); a labelled pin on the handler's gating order (decision before branch, count + fold inside the occurred gate, concept branch routed through submitGoogle).

## Section 6 — S6: glance clock date opens the calendar

**Barney's request (via HQ, 27 Dec 10:44), and what the date did before — named, per the section's terms:** the whole clock block (time + date together) was ONE tap target, so a tap on the date opened the CLOCK app (v45 behaviour); the date had no behaviour of its own. Long-press anywhere opened clock settings.

**The fix.** The date text — both renderings (the classic column and the analogue side column; the minimal style shows no date and is unchanged) — is now its own tap target firing the standard calendar VIEW intent on the calendar contract's time URI for the tap moment (`glanceCalendarIntentSpec`, pure; `openCalendarAtDate` in Glance.kt), landing the system/default calendar on the current date. No calendar app installed: the opener resolves first and returns without starting anything, and a failed start is caught — the target is simply inert, no crash. The TIME portion keeps its exact behaviour (the container's tap still opens the clock app); the date target carries the same long-press to clock settings, so settings stay reachable from the whole block; Settings/wizard previews (prefs == null) stay decorative. One new accessibility label, "Open calendar app", with translations added beside "Open clock app".

**Tests (V218Test S6, 1 executing + 2 pins).** The intent spec executed (VIEW action + dated URI for a fixed instant). Labelled pins: both date texts carry the target and no time text does, the container still routes to the clock app, previews carry no target; the opener resolves before starting and catches failure (the no-calendar no-op structure — the opener itself is Android-bound and cannot execute in the harness).

## Section 7 — S7: reload-after-absence — CARRIED (escape hatch, per half)

Judged at artefact stage, under HQ's expedite instruction, against the trace (`launcher-reload-after-absence-trace-2026-12-27.md`) and HQ's conviction update (path (a) in kind: the overlay stack was destroyed while backgrounded and cold-born on return; the empty-first derive is the visible blink; the return path itself is acquitted). **Nothing in S7 is integrated in v218.** Per half:

- **(A) Battery-exemption half — CARRIED.** By the fold question's own definition it does not integrate cleanly: it involves a permission (REQUEST_IGNORE_BATTERY_OPTIMIZATIONS) and a user-facing surface, which need design judgement (when to ask, what to say, what Settings shows) beyond a mechanical change. It is a product decision for Barney/HQ, not a builder's fold.
- **(A) Trim handlers — CARRIED.** Mechanical in isolation (onTrimMemory/onLowMemory shedding, the 32 MB icon LruCache the named target), and recorded here as feasible — but not clean AT THIS STAGE: the build was at artefact stage with all gates green under an explicit expedite order, and the handlers defend memory pressure without touching the convicted visible defect (the empty-first derive). Landing them would have cost a full recompile + suite + artefact cycle to buy insurance adjacent to, not on, the convicted path. They belong with (B) in one trace-driven build where their effect can be device-judged together.
- **(B) Rebirth-invisible (capsule content persistence) — CARRIED, and named the lead brick of the next Launcher build.** Persisting the last capsule derivation (notification keys + counts) so a cold birth derives the real set first, reconciling on listener connect, changes the capsule's derivation/publication path — the highest-regression area in this codebase's history — and deserves its own build with the executing-test treatment and a device pass, not a late fold into an expedited six-section build. The same persist-last-computed pattern applies to the Discover feed and the For now shelf (trace §3); whether they ride the same mechanism is for that build to judge with the inventory in hand.

**S7 is the named first slot of the next Launcher build.** v218's S1–S6 are unaffected by the carry: no S7 code, permission or surface is present in this build.

---

# Boo(k) Launcher handover - v217 (0.217.0 / 223)

## v217 — predictive search: the keystroke workload, row identity, and measurability

**Commission shape.** From the lag/touch trace (`~/workspace/ecosystem/audits/launcher-v216-predictive-lag-touch-trace-2026-12-26.md`), which convicted the v216 predictive surface in code: per-keystroke synchronous main-thread work (profile re-parse + full merge, whole-catalogue scoring, two duplicate app-set scans, none debounced) and unkeyed prediction rows whose identity could move under the finger. Three sections, each separately reported with its own executing tests. The IME/Keyboard half of the trace is out of scope and stays open pending Barney's keys/rows answer. The settled capsule machinery (§73/§74), the v216 crash-fix sections and Addendum S/T/L4 work are untouched. Install-over v216. **DEVICE-UNPROVEN — Barney's filmed typing session is the acceptance pass. NOT pushed to Play** (his verdict gates it; the upload-signed Play AAB is built and verified below).

**Baseline statement (the suite, honestly).** v216's baseline: **869 run / 12 failures** (LogicTest.noUntranslatedTrKeysV60, V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey, V160Test.pairedDeviceLastVerifiedRoundTrip, V163Test.visualWindowNeverTouchable, V164Test.dotsWindowed, V164Test.thresholdAndVersion, V166Test.capsuleFullyOpaque, V168Test.solidOpaqueEveryTheme, V170Test.solidArgbEveryTheme, V177Test.versionIs183, V178Test.versionIs184, V179Test.versionIs185). After v217: **873 run / 12 failures — the named 12, identical name for name, ZERO new.** 873 = 869 + V217Test's 4 (all passing). The V136 failure was audited at its message, not just its name: the unclassified set is still ONLY the 3 pre-existing keys (IntentStore briefingDismissedDay / briefingShownDay, IslandOverlay capsuleBuiltVersionCode) — v217 adds no pref keys. v217 also adds no tr() literals (the timing line is diagnostics, not UI text), so the LogicTest untranslated set is untouched. Suite run on the manual JUnitCore harness (Gradle test executor broken in this environment, pre-existing); the harness classpath was regenerated via `harness/cp2.init.gradle.kts` after /tmp was wiped, and `:app:bundleDebugClassesToRuntimeJar` was refreshed after the main-source edits, per the v216 harness note — the first V217Test run failed 3/4 on the STALE runtime jar (NoSuchMethodError / NoClassDefFoundError for the new seams) and passes 4/4 against the refreshed jar; that stale-jar failure is recorded here so it is not mistaken for a code failure.

---

## Section 1 — S1: the keystroke workload

**What was convicted (trace §1).** (i) `launcherPredict` called `LearningStore.mergedProfile` on every keystroke, and `mergedProfile` re-enumerated SharedPreferences, re-parsed EVERY stored remote snapshot string and ran a full `ConceptMerge.merge`, under lock, on the main thread, per character typed — although the profile cannot change mid-typing-session. (ii) The core's whole-catalogue `PredictiveSearch.predict` ran synchronously inside `SearchOverlayInner`'s composition per keystroke. (iii) Two further full app-set scans per keystroke (`searchApps`' internal describe pass + the Best-matches `describeSearchApps`), plus two un-memoised inline filters (category matches computed inline per recomposition; the settings-shortcuts filter likewise). Web suggestions (250 ms, IO) and contacts/files (200 ms, IO) were engineered properly; the predictive path had no debounce and no background dispatcher anywhere.

**The fix, in three parts.**

- **Profile computed once per content state.** New pure seam `MergedProfileCache` (LearningCore.kt): it keys the parse+merge on a CONTENT fingerprint — the own snapshot's stamp-free content key (`snapshotContentKey`, the v216 canonical form) + the raw stored remote snapshot texts. While the fingerprint holds, `merged()` returns the cached profile: no enumeration-driven re-parse, no merge. `LearningStore.mergedProfile` now reads the raw remote TEXTS (no parsing) and routes through the cache, so EVERY consumer (predictive, rankApps, Discover weights) gets the same once-per-content behaviour, and the first read after anything actually changes — own learning folds, a remote snapshot lands / is scoped / is removed — recomputes exactly once, because the fingerprint is content, not a dirty flag someone must remember to set. Decay stays exact across the cache: the core stamps merged weights at merge time and every consumer reads them through `effectiveWeight`/`score` at its own clock, and exponential decay composes (decaying a total to T0 then T1 equals decaying it straight to T1); notNow/dontSuggest are evaluated at read time by the core, never baked in. The old `remoteSnapshotsLocked` (the per-read parse path) is deleted.
- **Predictive computation off the main thread — the choice, named.** ASYNC LATEST-WINS, in the same spirit as the engineered paths: the overlay now holds `predictions` as state and computes them in a `LaunchedEffect(query, predictiveCatalogue, tick)` behind a **120 ms debounce for typed queries** and `withContext(Dispatchers.Default)`. Why these values: the debounce is shorter than the web (250 ms) / contacts (200 ms) paths because this list is the primary surface and must feel attached to the keys; Default rather than IO because the work is CPU-bound scoring, not IO. Zero-query ("Likely right now") skips the debounce so the surface opens populated. LaunchedEffect restarts per keystroke, so a superseded pass is cancelled and its result is never assigned — only the latest query's list ever lands. (The composition still recomposes per keystroke — the field must — but the work it triggers is now a state read, not the computation.)
- **Duplicate scans memoised/shared.** The describe scan now runs ONCE per keystroke in the overlay: `describeFull` is computed once per (apps, q, searchUsage, tick) state and shared by both consumers — the ranked list receives its scores through `searchApps`' new optional `describedScores` parameter, and Best matches render `describeFull.take(4)`. Two deliberate, bounded semantics alignments inside the OVERLAY only, stated plainly: the ranked list's describe component now includes the learned-choice lifts and honours Don't-suggest suppression (previously the internal scan used neither, while Best matches used both — the two halves of one screen disagreed); the Library and the in-page filter pass no `describedScores` and keep the original internal computation byte-for-byte. Below q ≥ 3 nothing changes anywhere (the shared scan exists exactly in the range the Best-matches pass exists; shorter queries keep the internal scan). The trace's two inline filters are now `remember`-memoised on exactly the state they depend on: category matches on (apps, q), settings shortcuts on (q, describeIds).

**Tests (V217Test S1, 1 executing case + pins).** `profileParsedOncePerTypingSession` executes the production cache with the real parser and the real core merge: a simulated 8-keystroke session (clock advancing, inputs constant) parses each stored snapshot exactly once and merges exactly once, every keystroke returning the SAME profile instance, whose content is the real merged profile (own + both remote concepts present at positive weight); a changed remote snapshot landing costs exactly one recompute (parse 2→4, merge 1→2) and settles; own learning landing costs exactly one more (merge 3). The Android-bound wiring (store routing, composition shape) is pinned structurally in `searchPathWiringPins`.

## Section 2 — S2: row identity

**What was convicted (trace §2 R1).** Prediction rows were unkeyed `forEach` children of a plain Column; the list is replaced wholesale per keystroke; Compose dispatches a press to the node at the touch position and `clickable` fires whichever row's closure occupies that node at release — so a re-sort between finger-down and finger-up picked a DIFFERENT prediction than the one pressed, and a node disposed mid-press cancelled the tap. Both read on film as "not registering touch".

**The fix.** Rows are now wrapped in `key(p.candidateId)`: a row's node — and its in-flight press — travels WITH its prediction through a re-sort instead of being recycled by position. And the row's click resolves BY IDENTITY at release through the pure production function `resolvePredictionPress(pressedCandidateId, currentList)`: it returns the prediction whose candidateId was pressed, looked up in the list as it stands at release, or null when that prediction is no longer in the list — in which case the press is honestly cancelled, never redirected to whichever row slid into its place.

**Scroll-slop amplifier (R2), re-checked as commissioned.** R2 is rows living inside the vertically scrollable results column: a press that drifts past touch slop, or stretches across dropped frames, is claimed by the scrollable. Against S1's new timings the finding is: R2 is an AMPLIFIER fed by §1's jank, not an independent defect — the mechanism that stretched presses across dropped frames was the per-keystroke main-thread workload, which S1 removes (profile ~0 after the first keystroke, computation off-thread). There is no separate scroll change in this build: the rows stay in the settled scrollable column (moving them out would break the settled search layout to treat a symptom), and a deliberate over-slop drag SHOULD still scroll — that is the column working. If Barney's device still shows slop-cancelled taps with the workload gone, the S3 timing lines plus a re-film separate what remains.

**Tests (V217Test S2, 1 executing case + pins).** `rowIdentityStableAcrossResort` executes the production resolver on the filmed scenario: press app:b in [a, b, c]; the list re-sorts mid-press to [c, a, b] (app:a now occupies the pressed position) — the resolver returns app:b itself (assertSame), NOT the positional occupant; with app:b removed, it returns null (the honest cancel); against the unchanged list it returns the pressed row. The keying + release-resolution wiring is pinned in `searchPathWiringPins`.

## Section 3 — S3: measurability

**What was missing (trace §1).** The search path emitted NO DiagLog lines at all — every DiagLog site was a capsule witness — so the convicted workload was unmeasurable from the device's own diagnostics.

**The fix.** Every EXECUTED predictive pass now emits exactly one line, `search-predict len=<query length> profileMs=<ms> predictMs=<ms>`, written by `launcherPredict` through the pure timed seam `timedPredictPass` (PredictiveAdapter.kt): the two durations are measured around the REAL work (the store's mergedProfile call and the core's predict call) with an injectable clock, and the line is built by the pure formatter `searchPredictDiagLine` (DiagLog.kt). Privacy holds: the line carries the query LENGTH only — never the query (§8: raw queries are never stored, logged or synced, and a timing line is a log). Reading a healthy session in the log: profileMs collapses to ~0 after the first keystroke of a session (the S1 cache serving); a profileMs that stays fat line after line re-convicts the cache on the device, and predictMs prices the core's catalogue pass per keystroke — the search path never flies unmeasured again. One honest bound: DiagLog's ring is 200 lines shared with the capsule witnesses, so a long typing session rotates capsule lines out faster than before; the line exists per executed pass (debounce-skipped keystrokes run no pass and leave no line, which is the truthful shape of the workload).

**Tests (V217Test S3, 1 executing case).** `timingLineCarriesRealDurations` runs the production `timedPredictPass` with a scripted clock (profile half 5 ms, predict half 7 ms): the emitted line is asserted exactly: `search-predict len=7 profileMs=5 predictMs=7`; the pass returns the predict half's list untouched (assertSame) and hands it the very profile the profile half produced; the formatter is also asserted directly. The DiagLog sink itself is Android file IO and is not JVM-executed — the seam's emit callback is what production wires to `DiagLog.log`, pinned by inspection of `launcherPredict`.

## The two filmed rows — named, not changed (trace §4)

- **"food" — two rows, identical reason lines, different icons: reason-renderer BY DESIGN.** Reason text (`predictiveReasonText`, PredictiveAdapter.kt) is a function of a prediction's reason codes + its FIRST matched concept only; two genuinely different candidates (e.g. an app destination and a concept candidate) whose reason codes agree and whose first matched concept is the same render byte-identical reason lines, while their icons differ because the icon follows candidate kind. There is no dedupe defect and no duplicate row; nothing changed.
- **"xbo" → a row reading just "X": the core's REVERSE-PREFIX rule.** `PredictiveSearch.wordQuality` returns Q_PREFIX when `token.startsWith(word)` for tokens of length ≥ 2, so an installed app whose label is the one-letter word "x" earns a prefix-grade text match for "xbo" (and for any token starting with x). The Launcher's older ranker has no such branch. **Flagged to Dept: Intent Engine & Rust Core as their design question** (a minimum word length on the reverse-prefix branch is the obvious candidate, but it is the core's call, shared with the Browser). Core matching behaviour is NOT changed in this build, per commission.

## Artefacts & signing

- **Sideload APK:** `~/workspace/fold-duo-launcher/out/book-launcher-v217.apk` — 6,964,277 B, SHA-256 `ea98091f29a6e84b90c626034e17e41eb0a6004615e6731ecd887a70dd88871c`. Pin-signed (release config): apksigner verifies signer SHA-256 `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc` (the pin, SHA1 85:F2:4F:72…) — IDENTICAL to v216's cert, verified on the shipped file before delivery; install-over v216 with data kept, package `com.walhsys.foldduo`, vc223 / 0.217.0 (aapt2 badging). Single classes.dex (no multidex split); assembleRelease + R8 clean. Dex register profile identical to v216 by the same dexdump measurement: the largest method overall is the pre-existing I18n chunk-25 initialiser at 199 registers (v217 adds no tr() strings, so no new chunk), and the largest app-logic methods remain at 191, as recorded for v216.
- **Play AAB:** `~/workspace/fold-duo-launcher/out/book-launcher-v217-play.aab` — 7,171,579 B, SHA-256 `b4dcaf919b6d8fb4c443021bc03308d674d974ef23b701f523ad3cf43deda720`. Built ONLY from `bundlePlayRelease`; keytool verifies signer SHA1 `2F:05:63:FF:69:6A:9C:B6:AA:BE:F0:FD:B0:A9:83:6F:E4:FA:C4:69` (Play's registered upload key; SHA256 7E:04:7E:DA…0B:46, the same cert). **NOT pushed** — Barney's device verdict gates the push, per the standing Play rule.
- Acceptance: Barney's filmed typing session in Boo(k) Search (the §76-style pass for this surface): typing feels attached to the keys; tapping a prediction mid-typing opens the pressed one; the Diagnostics share (Settings › About & access › Share diagnostics, or the safe screen after any crash) shows `search-predict` lines with profileMs ~0 after each session's first line.

## Hygiene notes

- Changelog EN+HU in Changelog.kt (CURRENT_VERSION_CODE = 223) and a full 0.217.0 entry in CHANGELOG.md; `docs/play/release-notes.md` refreshed to v217 (EN+HU). The rest of the docs/play pack (PLAY_RELEASE.md and friends) still carries its v157-era snapshot header — a pre-existing lapse, flagged here rather than silently backfilled, as with the CHANGELOG.md gap in v216.
- No new permissions, no new pref keys, no new tr() strings, no settings/default changes. No capsule, sync, wipe or Intent Search code touched beyond the search-path sections above (LearningStore's mergedProfile internals are the S1 seam; its storage format and every other function are unchanged).
- Build environment: lint-vital tasks excluded for artefact builds (pre-existing offline-cache breakage, as since v213); the first compile invocation in this session was lost to a runtime restart with no recorded outcome and was simply re-run — artefacts above are from the successful runs, hash- and signer-verified after the fact. Build invocation: `GRADLE_USER_HOME="$PWD/.gradle-home" ./build.sh -I toolchain/local-repo.init.gradle.kts --offline <tasks>`.

---
# Boo(k) Launcher handover - v216 (0.216.0 / 222)

## v216 — the crash-loop fix (lead), Intent Search, §15 wipe freshness/consent, rule-10 undo

**Commission shape.** Barney's phone was crash-looping in safe mode on v215; this build is the way out, commissioned in the Launcher dept chat 26 Dec 21:13 ("Fix it please in the new build with the rest of the features") and cleared explicitly at HQ 21:18 after the first commissioned builder was stopped by a system execution-risk flag before touching code. Sections per the consolidation rule, each separately reported with its own executing tests. Install-over v215 (safe mode was armed by v215's version code, so v216 gets a normal launch on upgrade — the loop ends by installing). **DEVICE-UNPROVEN — §76 of the morning test plan is the acceptance pass. NOT pushed to Play** (Barney's verdict gates it; the upload-signed Play AAB is built and verified below).

**Baseline statement (the suite, honestly).** v215's named baseline: **848 run / 12 failures** (LogicTest.noUntranslatedTrKeysV60, V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey, V160Test.pairedDeviceLastVerifiedRoundTrip, V163Test.visualWindowNeverTouchable, V164Test.dotsWindowed, V164Test.thresholdAndVersion, V166Test.capsuleFullyOpaque, V168Test.solidOpaqueEveryTheme, V170Test.solidArgbEveryTheme, V177Test.versionIs183, V178Test.versionIs184, V179Test.versionIs185). After v216: **869 run / 12 failures — the named 12, identical name for name, ZERO new.** 869 = 848 + V216Test's 21 (all passing). The two still-failing scans were audited at their failure messages, not just their names: the V136 source scan's unclassified set is back to ONLY the 3 pre-existing keys (IntentStore briefingDismissedDay / briefingShownDay, IslandOverlay capsuleBuiltVersionCode) — all 13 v216 pref keys are classified; the LogicTest untranslated set contains only v215-era strings — every v216 tr() literal carries a Hungarian entry (chunk 25). Two hard-coded checkpoint counts were updated for the deliberate schema growth, each with a v216 comment, in the established pattern: V136ExportTest (export 110 → 112, device 55 → 66, known 202 → 215) and V137SafetyTest (reset-unit partition 110 → 112); the invariants those counts guard (every key classified, units partition export keys exactly once, RESET_DEFAULTS == getter defaults) execute and PASS over the new keys. Suite run on the manual JUnitCore harness; the harness itself was rebuilt into `harness/` in this tree after /tmp was wiped mid-build (the runtime classes jar needs `:app:bundleDebugClassesToRuntimeJar` refreshed after main-source edits — recorded in harness/run-suite.sh usage).

**Reproduction first (the executing-test rule).** Before any fix, a scratch suite (ReproV216Test) was written against ONLY v215 APIs, asserting the behaviour the sync layer must have, compiled against the untouched v215 tree and run: **3 run / 3 failures** — (1) the publish dedupe hash differs for identical content stamped a minute apart; (2) the modelled fleet exchange (publish → consume → answer-publish ×6, content unchanged) publishes 6 times, never converging; (3) LearningStore's snapshot guard treats a content-identical re-delivery as new (its generatedAtMs comparison never skips). The scratch file was deleted once the evidence was recorded; V216Test carries the fixed counterparts, all passing.

---

## Section 1 — LEAD: the v215 refresh/crash loop

**What is convicted (by execution, above): the feeder loop, in three gears.** (a) Publish non-idempotence: `publishSyncToBrowser` stamped fresh `updatedAt` values into every record (SyncLauncher.kt: launcherSuggestionRecords' own clock + the two v215 extras) and hashed the STAMPED serialisation, so the dedupe gate at the old line 1784 could never fire. (b) Consume non-convergence: `consumeSyncFromApp` answered EVERY verified package with a publish, so two healthy apps could keep each other publishing forever with zero content change. (c) Snapshot churn: `LearningStore.applyRemoteSnapshot`'s guard compared `generatedAtMs`, which the wire re-stamps on every delivery — every delivery replaced the snapshot and invalidated the ranking inputs (rankApps / Discover / For now recomputed per cycle — the "tiles differ, card blank-repopulates" symptoms). A fourth, smaller gear: `Prefs.adoptSearchProvider` rewrote prefs + observable state on every consume carrying a provider record, even when the adoption was unchanged.

**What is NOT convicted: the exact throwing line.** The trace's four Error-escape candidates could not be executed to a conviction on the JVM (the sync workload's throwing paths run through Android Keystore / Compose, which the harness cannot execute), and Barney's on-device crash record (safe-mode summary / Share crash log) has still not been received — including in the 26 Dec 22:00 evidence drop, whose capsule diagnostics log (21:46:23–21:59:53, after the loop stopped on its own ~21:26) corroborates the post-loop steady state (normal capsule life, content present throughout, the S6 anchor form holding — see Section 5) and shows one unexplained rebuild cluster at 21:46:30.384–21:46:32.106 that this log alone does not explain. This section therefore does NOT claim a throw-site fix. It removes the convicted abnormal workload that times the metronome, gates the workload out of safe mode, and hardens the candidates' blast radius — labelled as hardening, not conviction:

- **Publish idempotence restored.** New pure core `syncRecordsContentHash` (SyncCore.kt): the gate now compares category / id / tombstone / fields (sorted, values base64'd), never the stamps. The wire serialisation is unchanged — `updatedAt` still travels; only the comparison is content-derived. (The first publish after upgrade fires once, because v215's stored hash is old-style; then the gate holds.)
- **Consume converges.** `applyRemoteSnapshot` decides by content: new `snapshotContentKey` (canonical encoding with all timestamps normalised away) + `remoteSnapshotReplaces` — identical content is ALWAYS a no-op; genuinely different content still loses to a newer-or-equal stored snapshot; the function returns whether anything changed. Consume tracks change explicitly (suggestions/foreign stores compared before/after, profile store, snapshot replace, provider adoption) and answer-publishes ONLY when something changed. `adoptSearchProvider` is a no-op (returns false) when id + provenance are unchanged.
- **Safe mode can break a sync loop.** One gate, `syncWorkAllowed` (= !CrashGuard.safeModeArmed), consulted by all three sync entry points: the process-start kick in `BookApplication.onCreate`, `kickSameDeviceSync` itself, and `SyncAppReceiver.onReceive` — matching the existing listener/overlay/taskbar gates. v215 kicked unconditionally on every process start, which is why safe mode changed nothing.
- **Hardening (labelled).** The sync thread roots (receiver + kick) now catch `Throwable`, not just `Exception`: an Error in the sync workload drops that cycle instead of killing the process and re-arming the loop. The same widening covers the learning calls on the ranking path (recordLaunch's fold, rankApps' and topicWeights' mergedWeights — candidate 4's surface), degrading to the local ranking on failure.
- **Tripwire (trace §6 item 5).** CrashGuard records a bounded ring of crash times (`orbitCrashTimes`, last 50) in the same commit that arms safe mode; the safe screen shows "Crashes in the last hour: N · Total recorded: M" — a loop now shows up as a number, not a metronome.

**Tests (V216Test S1, 6 cases, all passing):** publishContentHashStableAcrossClock, publishContentHashChangesWithContent, exchangeConvergesWithContentHash (the repro's model: 1 publish in 6 rounds), snapshotContentKeyIgnoresStamps, remoteSnapshotReplacesRules, syncEntryPointsConsultSafeModeGate (structural pin in the V163 pattern — the gate itself is Android-bound; it also pins that consume no longer calls applyWipeLocally).

**FLAGGED FOLLOW-UP (not built, per commission): the Browser-side publish-idempotence mirror.** The Browser's publish path needs the same content-hash treatment; it belongs to the Browser's all-features build, whose §15 section is already queued there.

## Section 2 — Intent Search integration (Step 2, Launcher)

**Consumed as shipped, no fork.** `app/build.gradle.kts` adds `../../ecosystem/shared-core/kotlin/intent-search/src/main/kotlin` to the main sourceSet (the pattern intent-core/search-rank already use). App-side work only, in two new files:

- **`IntentSearchBridge.kt`** — `HttpEngineTransport` (HttpURLConnection GET to the engine's own endpoint, probe UA when the adapter sets none, 6s timeouts, 512KB body cap); `IntentSearchRuntime` (the ONE process-wide engine + CooldownTracker, per the core's state model); `launcherIntentScorer` — each MergedResult is classified on-device (ContentClassifier over title + snippet; the text never leaves the phone) and scored by the module's own `ProfileIntentScorer` over `LearningStore.mergedProfile`, with concept display names as reason labels; unlabelled results get no boost and no suppression.
- **`IntentSearchSection.kt`** — the streaming section inside the Search overlay's PROVIDER mode (kept out of the giant overlay composable, the v215 predictive-section precedent): debounced 600ms, streams the core's `onMerged` lists as engines settle, then shows the report's own header line ("N of M engines answered"), per-result host/snippet/Why-this?, the withheld count when the Intent re-rank withheld results, and — only when the report is thin AND a provider was chosen — the `SearchFallback` one-tap row naming that provider. Result tap = ACTION_VIEW of the result URL. **Private-mode zero-fetch gate:** the fan-out exists only in provider mode; device mode never calls the engine (the core's own privateMode hard gate is pinned by the module's suite and by V216Test below).
- **Panel per Option C of record (Decision 4):** default = DuckDuckGo + Bing only; Qwant opt-in with its SUCCESS_UNVERIFIED status visible in the model and rendered in Settings in the module's own words; PendingThirdSeat first-class (the settings surface renders PENDING_SEAT_LINE; the seat is NOT in the panel). Settings hosting: Settings → Intent Engine → Intent Search, rendering `IntentSearchCopy` lines verbatim (DEFAULT_PANEL_LINE, PENDING_SEAT_LINE, OPT_IN_LINE, QWANT_UNVERIFIED_LINE under Qwant's switch, OPT_IN_WARNING whenever any opt-in is on). Ecosia/Brave/Yahoo opt-ins carry "No adapter for this engine yet in this build." and report FAILED plainly in the tally, exactly as the core does. **Fallback:** `IntentSearchSettings.fallbackProviderId` = the Addendum S choice (explicit, else adopted) — no choice anywhere → null → NO fallback row; no Google default is invented anywhere in the integration.
- **Launcher flavour (Decision 3), stated honestly:** on-device results (apps/contacts/files/predictive) remain the overlay's primary surface — apps/actions weighted higher by construction; the web list itself is the module's consensus + Intent re-rank, unmodified.
- **The on-device Mojeek/Qwant re-probe is device-side at verdict time (§76) — NOT claimed here.** Nothing in this build promotes either candidate; the seat stays pending.

**Tests (V216Test S2, 6 cases):** intentSearchDefaultPanelIsTheDuo (panel composition, verification statuses, pending seat, copy lines), intentSearchFallbackNeedsAChosenProvider (null without a choice; chosen provider's URL; thin thresholds), intentSearchPrivateModeFetchesNothing (counting transport: 0 fetches, private report, private header line), intentSearchFanOutMergesAndReports (real fan-out/merge/rerank over fake adapters: canonical-URL dedupe, consensus winner, "2 of 2 engines answered"), intentSearchBlockedEngineCoolsDown (BLOCKED then SKIPPED_COOLDOWN), intentScorerBoostsClassifiedResults (the ProfileIntentScorer seam: boost + plain reason for a classified result, silence for an unclassified one). New Prefs keys intentSearchEnabledV216 / intentSearchOptInsV216 classified EXPORT (GESTURES_CAPSULE_SEARCH), in the SEARCH reset unit, RESET_DEFAULTS mirroring the getters (on / empty set).

## Section 3 — §15 wipe-epoch adoption

**The split.** Consume no longer applies received epochs wholesale (v215: `recordWipeEpoch` + `applyWipeLocally` unconditionally — the Launcher's EXPOSED-ON-TRIGGER finding in the fleet exposure audit). Recording and application are now separate acts in `consumeSyncFromApp`:

- **Recording is unconditional** (the guard record in `storedWipeEpochs` still rejects pre-epoch records via the existing `wipeRejectsRecord`).
- **Per-origin last contact** is kept in the sync store (`syncLastContactByOrigin`, deviceId|ms lines, monotonic, bounded): freshness is judged against the contact BEFORE the current package, then the contact is recorded. **Freshness (rule 3):** FRESH only when a contact exists and `epoch.at >= lastContact`; guard 0 / no contact / predating the pairing = STALE (pure core `epochFreshness`, pinned).
- **Consent (rules 4–5, pure core `epochNeedsConsent`):** a STALE epoch defers; a level-3 epoch from another app always defers (it takes effect only after unlock + confirmation — the Privacy & wipe Apply button for L3 routes through the existing step-up prompt); our own originated epoch never defers (confirmed at creation). Deferred epochs land in `syncPendingWipeEpochs` and render in Privacy & wipe with Apply / Decline; declining books the id declined (recorded only, forever, unless a NEW epoch supersedes it).
- **At most once / never again:** applied ids, declined ids and undone ids are persisted sets; re-delivery of any of them is recorded only. An epoch whose sender IS this device (our own, echoed back) is booked applied and never re-applied.
- **Status record before deletion (rule 6):** every epoch event appends a `WipeEvent` line (origin, categories, level, epoch time, landed time, freshness, outcome) to `syncWipeEvents` BEFORE any deletion it describes; the record lives in the sync store, outside every wiped store, and renders as "Wipe history" in Privacy & wipe.
- **Time-scoped application (rule 2)** — `applyWipeEpochScoped` (Wipe.kt): the learned category goes through `IntentStore.applyLearnedEpoch` (pure core `profileScopedToAfter`: DecayedWeight rows stamped ≤ epoch.at dropped; counts scoped by their package's lastLaunchAt; signalCount re-derived; unstamped notNowUntil/dontSuggest treated as post-epoch and kept) and `LearningStore.applyLearnedEpoch` (the core ledger's own `applyWipeEpoch` on the own ledger; remote snapshots scoped per origin via restore → epoch → re-snapshot, emptied snapshots removed; the aggregate scoreboard is unstamped → kept). Stored browser.suggestions / foreign records are filtered per-record (`timeScopedRecords`: in-namespace, non-tombstone, stamped ≤ epoch.at → deleted; tombstones and post-epoch rows survive). The Intent Profile ciphertext is scoped by its single LWW stamp (cleared only when stamped ≤ epoch.at). Suppression lists and gesture counts carry no creation stamps → kept (rule-2 treatment, stated). Level 3's identity effects (pairings revoked, keys destroyed, fresh identity) ride along ONLY on the confirmed path.
- **Settings (rule 7):** a received epoch never touches settings here — the Launcher holds no epoch-scoped settings store, and the adopted provider default is likewise left alone, so an explicit post-epoch choice is untouchable by construction.
- **Guard initialisation (rule 8):** with no prior contact an origin's epochs are STALE → deferred, never retro-applied; the guard still initialises from the recording.
- **Own wipe unchanged in shape:** `executeWipe` still publishes then applies wholesale locally (the user's own confirmed wipe), and now also books itself applied + writes its WipeEvent, so an echo is recorded only. An explicit wipe still overrides a sync pause for the wipe only (epoch handling ignores `paused`, as before).

**Tests (V216Test S3, 5 cases):** epochFreshnessRules (all five rule-3 cases), epochConsentRules (fresh L1/L2 apply; stale defers; remote L3 defers; own never), timeScopedRecordsDropsOnlyPreEpochRows, profileScopedToAfterDropsPreEpochRows (incl. counts scoping, signalCount re-derivation, unstamped rows kept), wipeEventAndPendingRoundTrips (both serialisations round-trip; garbage parses to null). The Android-bound consume wiring itself is pinned structurally in S1's gate test (no wholesale applyWipeLocally call remains in SyncLauncher.kt).

## Section 4 — Undo (rule 10)

- **Verification is recovery-key ONLY.** Undo verifies a typed key by `normaliseRecoveryKey` → `recoveryKeyId` compared against the fleet recovery id this app records from VERIFIED package headers (`opened.header.recoveryId`, written to `syncFleetRecoveryId` only after the sender's keys matched exactly). The key itself never lands on this device; PIN / biometric / device unlock are explicitly insufficient (nothing weaker is consulted anywhere in the path), and the Vault need not be open. No verifier recorded → the surface states UNDO_NO_VERIFIER in words; there is no lesser path.
- **The signed record.** `wipeUndoRecord` builds the `shared.wipe` record id `undo-<epochId>` with fields {v=1, epoch, at} (stamps consistent, validated by `parseWipeUndo`); `publishWipeUndo` sends it through the same signed-package machinery as an epoch. Peers consuming it book the epoch undone, drop any pending entry for it, and never apply that epoch again.
- **The copy registry.** When a verified package serves back a concept-weights record whose origin is OUR OWN sync device id, a sibling is holding a copy of our profile: `recordUndoCopy` keeps the newest such record (by its generation stamp) + holder label + landed time. The offered state requires a copy stamped at or before the epoch (`copy.updatedAt <= epoch.at`).
- **The offered state carries Barney's warning in substance verbatim** — the `UNDO_WARNING` constant is the spec sentence word for word (pinned by exact-equality test) — plus "Last copy: <plain local time>, held by <app>" (the newest surviving copy; the restore consumes that copy). **The unavailable state is honest, never hidden:** an applied learned wipe with no surviving copy shows UNDO_NO_COPY; with no verifier, UNDO_NO_VERIFIER. If no learned wipe has applied, there is nothing to undo and no section.
- **The restore.** `performUndo` → `LearningStore.restoreUndoneCopy`: the copy's fields are recovered against the local vocabulary, re-based to now over the epoch floor (`rebasedSnapshot` — weights decayed to the restore time and re-stamped there, epoch floor kept, so the epoch itself can never drop the restore again), merged with the CURRENT post-epoch ledger via ConceptMerge (post-epoch learning survives the undo), and adopted. Scope: learned/profile only. The epoch is booked undone and the undo is announced to the fleet.
- **Founding-case note:** the Launcher's own learned profile survived the 26 Dec incident intact, so this app's Undo is fleet infrastructure rather than a self-rescue; the Browser's rule-9 restore from that surviving copy is the Browser build's section, as commissioned.

**Tests (V216Test S4, 4 cases):** undoRecordRoundTripsAndValidates (round-trip + four tampered forms rejected), undoKeyVerifiesOnlyTheRecoveryKey (real generated key verifies incl. formatting variants; a different key, a PIN-shaped string, and missing/blank verifiers all refuse), undoCopyCarriesBarneysWarningVerbatim (exact-string pin + both unavailable texts present), rebasedCopySurvivesItsOwnEpoch (restore → applyWipeEpoch(floor) → the restored weight survives, executed through the real restore path).

## Section 5 — Capsule anchor: status statement only

No change. S6 landed in v215 (the standing windows canonicalised to the one gravity form); the settled §73/§74 machinery, the home capsule and the S6 anchor form are untouched in this build, and the device verdict is owed — it folds into §76. For the record, the 26 Dec 22:00 device evidence (capsule diagnostics 21:46:23–21:59:53) is consistent with the canonical form holding in the post-loop stretch: standing births read gravity=53 with x=0 throughout, no gravity=51/explicit-X flip appears, content is present throughout, and the Expanded→Mini landing at 21:46:26 executes with landed beats and a presented signal. That is corroboration from a diagnostics log, not a verdict — the verdict is Barney's, in §76.

## Artefacts & signing

- **Sideload APK:** `~/workspace/fold-duo-launcher/out/book-launcher-v216.apk` — 6,964,277 B, SHA-256 `db4260ea5a27ce44a7ac7c4c0ad5ffb1a88851488eb761a7b61bf574685eb44a`. Pin-signed (release config): apksigner verifies signer SHA-256 `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc` (the pin, SHA1 85:F2:4F:72…) — install-over v215 with data kept, package `com.walhsys.foldduo`, vc222 / 0.216.0. Single classes.dex (no multidex split); assembleRelease + R8 clean.
- **Play AAB:** `~/workspace/fold-duo-launcher/out/book-launcher-v216-play.aab` — 7,171,331 B, SHA-256 `d2deb3a5e290b7fd32354b8f20a09b8e843f8ab0ae9ee5fb368052bb84056f9b`. Built ONLY from `bundlePlayRelease`; keytool verifies signer SHA1 `2F:05:63:FF:69:6A:9C:B6:AA:BE:F0:FD:B0:A9:83:6F:E4:FA:C4:69` (Play's registered upload key; SHA256 7E:04:7E:DA…0B:46, the same cert). **NOT pushed** — Barney's §76 verdict gates the push, per the standing Play rule.
- §76 of `~/workspace/ecosystem/morning-test-plan-2026-12-25.md` is the acceptance pass: crash-loop checks first (a minute of normal use with no rebirth cycle in the witness log and a non-climbing crash count; safe mode able to break a sync loop; consume convergence), then Intent Search (incl. the device-side Mojeek/Qwant re-probe at verdict time), §15, Undo, and §75's folded-in v215 checks.

## Hygiene notes

- CHANGELOG.md had lapsed: its newest entry was 0.213.0 (v214/v215 recorded in Changelog.kt only). The 0.216.0 entry is added here in the standing format; the v214/v215 gap in the .md is pre-existing and flagged rather than silently backfilled. Changelog.kt carries the 0.216.0 entry EN+HU and CURRENT_VERSION_CODE = 222; build.gradle.kts is vc222 / 0.216.0.
- All new user-facing tr() strings carry Hungarian translations (I18n chunk 25); the module's Intent Search copy is rendered verbatim from the module (canonical English, as the Browser will render it).
- Lint-vital tasks remain excluded for artefact builds (pre-existing crash on pristine code); no lint settings changed.

---
# Boo(k) Launcher handover - v215 (0.215.0 / 221)

## v215 — the Launcher with all its features: §6 learning checkpoint, Addendum S, Addendum T, theme parity, variant C icon, and the capsule-anchor fix

**Commission shape.** Barney's method (HQ, 26 Dec 19:07–19:09): the APPS go one by one, each app WITH ALL its features — the Launcher first, complete. This build therefore carries every queued Launcher feature, each as its own separately-reported section below with its own executing tests, per the build-consolidation rule. Two addenda were folded mid-flight under the same rule (Sections 6 and 7 — one fixed, one escape-hatched, each stated plainly). Install-over v214. **DEVICE-UNPROVEN — §75 of the morning test plan is the acceptance pass. NOT pushed to Play** (Barney's device verdict gates the push; the upload-signed Play AAB is built and verified below).

**Baseline statement (the suite, honestly).** The v214 baseline was re-measured on the untouched tree before this build's edits: **828 run / 13 failures** — the named 12 (LogicTest.noUntranslatedTrKeysV60, V136ExportTest.sourceScanFindsNoUnclassifiedPrefKey, V160Test.pairedDeviceLastVerifiedRoundTrip, V163Test.visualWindowNeverTouchable, V164Test.dotsWindowed, V164Test.thresholdAndVersion, V166Test.capsuleFullyOpaque, V168Test.solidOpaqueEveryTheme, V170Test.solidArgbEveryTheme, V177Test.versionIs183, V178Test.versionIs184, V179Test.versionIs185) plus V196Test.coreVersionRecorded (stale since BookCore.VERSION went 0.1.0 → 0.2.0 in the Browser's 5.2 adoption). After v215: **848 run / 12 failures — the named 12, identical name for name, zero new; coreVersionRecorded reconciled to PASS** (its assertion now reads "0.2.0", the reconciliation disclosed in the test itself). 848 = 828 + V215Test's 20. Within the still-failing V136 source scan, the unclassified set is now ONLY the 3 pre-existing keys (IntentStore briefingDismissedDay / briefingShownDay, IslandOverlay capsuleBuiltVersionCode) — all 13 v215 pref keys are classified (see Section 4's hygiene note). Two hard-coded checkpoint counts in V136ExportTest / V137SafetyTest were updated for the deliberate schema growth (export keys 105 → 110, learned 15 → 19, device 51 → 55, known 189 → 202, reset-unit partition 105 → 110), each carrying a v215 comment; the invariants those counts guard (every key classified, units partition export keys exactly once, source getter defaults == RESET_DEFAULTS) execute and PASS. Suite run on the manual JUnitCore harness (the Gradle test executor is broken in this environment — v214's proven note applies unchanged).

---

## Section 1 — §6 learning checkpoint: core 0.2.0, publishing, consumption, predictive search (§8)

**Adoption.** The tree's shared-core copy already carried BookCore.VERSION "0.2.0" (the Browser's Step 5.2 adoption); the Launcher's learning files were reconciled against the canonical sources in `shared-core/kotlin/` — Contributions / ConceptMerge / DecayedWeight / ContentTopics / PredictiveSearch are the shared implementations, no fork. V196Test.coreVersionRecorded reconciled as above.

**The bridge discovery.** The Launcher's Discover ranking consumes `topicsForApp`, which returns NEWS LABELS ("Sport", "Football", "Money"…), NOT describe-it concept IDs. The bridge lives in the new `LearningCore.kt`: `CONCEPT_NEWS_LABELS` adopted verbatim from the Browser + its mechanical inverse `NEWS_LABEL_CONCEPTS` + `newsWeightsFromConcepts` (verbatim) + `conceptsForApp(pkg, label, category)` (an app's labels inverted to concept IDs, unioned with describe-it concepts for the label). The wire adapter (concept-hash serialisation: SHA-256 first-16-hex keys, weight×1000 ints, `n:`/`z:`/`u:` field prefixes, the inverse-fold restore) is adopted verbatim from the Browser's v0.9.42 file, sourceApp restamped — a THIN serialisation with no merge logic, explicitly flagged for replacement by the Step 5.4 canonical adapter, exactly as the Browser flagged its own.

**Publishing.** New `LearningStore` (own prefs file `book_learning`, all access lock-guarded, own contribution origin persisted): `IntentStore.recordLaunch` folds each launch into the ledger at PASSIVE (delta 0.25, confidence 0.8) inside the existing writer block, under the same active/generation gates — folded aggregate weights, never stored as events. Explicit search picks fold at EXPLICIT; suggestion dismissals fold NEGATIVE. The own snapshot is published as an INTENT-category record (id `concept-weights`) inside the existing launcher-suggestions sync package. NEVER-list honoured: only aggregate concept weights travel — no raw text, no page content, no URLs, no event logs.

**Consumption (not store-and-forward).** Verified INTENT `concept-weights` records from sibling apps are restored per-origin (newest snapshot per origin wins; the restore is the shared inverse-fold; wipe-epoch stale guard in the core) and merged through ConceptMerge into one fleet profile. The merged profile actually moves Launcher surfaces: (a) For now / Continue / search suggested ranking — `IntentStore.rankApps` takes `max(callerScore, min(30, fleetBoost × 3))` where fleetBoost sums the merged weights of the candidate's concepts; (b) Discover topic weights — unioned by max with the local news weights; (c) predictive search (below). Why this? surfaces the real merged weights ("Learned interests", below).

**Predictive search (§8).** The shared PredictiveSearch core AS SHIPPED — perf fix included, no fork — behind `PredictiveAdapter` (candidates: apps as destinations with their concepts, deep settings, vocabulary concepts and completions, the Browser's catalogue shape). One ranked list in the Boo(k) Search overlay: **"Likely right now"** (zero-query, inside the search UI only — capsule and For now surfaces untouched) and **"Predicted for you"** above Best matches when typing. Privacy contract executed in tests: the typed prefix never leaves the device (the core is pure and local; no transport exists for it), raw queries are never stored or synced — only a CHOSEN prediction's `matchedConceptIds` fold, at EXPLICIT; dontSuggest is absolute and notNow windowed (core semantics); private context never reaches the core. Off switch under Settings → Intent Engine → "Predictive search" (default on), with the acceptance/dismissal scoreboard rendered beneath it — counters held on-device only, never synced. Wipe L1 covers all of it: `IntentStore.reset()` (the Wipe L1 route and the Reset button) also calls `LearningStore.forgetAll` — fresh wipe-epoch ledger, remote snapshots and scoreboard cleared. **"Learned interests (all Boo(k) apps)"** in Intent Engine settings shows the top merged concepts with their real weights, each with Forget (dontSuggest) / Allow again — the user sees, corrects and erases the profile there.

**§6 row evidence.** Learned: aggregate concept weights from app launches, explicit search picks and dismissals (own device) + sibling concept-weight snapshots (fleet, incl. the Browser's). Helped: For now / Continue / search ranking, Discover weighting, predictive lists. Acceptance vs dismissal: on-device scoreboard counters only (shown/dismissed/accepted), never telemetry. Battery/latency: event-driven folds on existing writer paths — no polling, no new wake locks; prediction runs per keystroke over ≤ ~460 candidates on the shared core (the perf-fixed core measured worst-case ~1.6 ms median on the build VM; the on-device judge is Barney's use — no latency claim is made from VM numbers). Sees/corrects/erases: the Intent Engine settings sections above; wipe L1.

**Known bounds, disclosed.** (1) Concept-weights publishing rides the existing suggestions sync package and its toggles: it is included when learning is consented, and the package itself still early-returns when "share launcher suggestions" is off — the record follows the package's existing transport discipline rather than inventing a second channel. (2) The Library's in-page filter search keeps the pre-v215 `searchApps` ranking; predictions live on the Boo(k) Search overlay surface (the §8 surface), and the Library filter is a filter, not a search surface. Both bounds are stated here rather than left for Barney to find.

**Tests (V215Test, Section 1 cases, all passing).** coreVersionIs020; wireFormRoundTrip (fields survive the real `filterSyncRecords` categories check with dontSuggest/notNow intact); restoreRoundTrip (the inverse-fold restore reproduces the snapshot's weights decayed to snapshot time — judged the way ConceptMerge reads them — incl. the passive-only flag); ledgerFoldCapsAndMerge (PASSIVE ceiling 0.5 exact, merge ≥ strongest origin and ≤ the sum, dontSuggest hard-bans in the merged view); conceptsBridge (the news-label ↔ concept-ID bridge both directions); predictiveGateAndTracker; predictiveInterestAndColdStart (cold profile = pure prefix behaviour, empty; warm profile = INTEREST reason fires; matchedConceptIds carries the TEXT-matched concepts — the only part learning consumes — proven via a vocabulary text match).

---

## Section 2 — Addendum S: the search-provider shared default

The Browser v0.9.43 landed definition adopted **verbatim**: `ProviderAdoptionCore.kt` is the Browser's file (package line changed, nothing else) — no explicit choice → adopt the sibling's published choice as the default; an explicit choice is NEVER overwritten; it is a default, never a lock; Settings shows the provenance line. Launcher wiring: `Prefs.searchProvider` now initialises explicit-choice ?: adopted ?: "google", with `hasExplicitSearchProvider()` reading `searchProviderV58` presence (the v58 marker, unchanged); adoption is stored under `adoptedSearchProviderV215` / `…FromV215` and only ever refreshes the effective provider while no explicit choice exists; choosing a provider in Settings stamps `searchProviderPublishedAtV215`. Publishing: the existing sync package gains a SETTINGS-category record (id `portable-settings`, ONLY the `searchProviderId` field, included ONLY when an explicit choice exists) on the same publish beats; consuming, the first portable-settings record in a verified package is run through `adoptProvider` and stored via `adoptSearchProvider` with the sibling's display name. The provenance line ("Default from Boo(k) Browser — change it here anytime and your choice sticks.") renders in Search provider settings only while no explicit choice exists. **Tests:** explicitChoiceNeverOverwritten, noChoiceAdoptsSiblingDefault, publishedRecordsPassFilter (both v215 records survive the real publish filter with fields intact).

## Section 3 — Addendum T: new page on icon drop (as amended 26 Dec 17:02)

Two pure cores in `HomeDrop.kt`, one decision point: `dropTailDecision(edgeDir, fromPage, pageCount, emptySpread, canAddPage)` — empty-spread + can-add → NEW_PAGE first; an edge toward an existing page → ADJACENT; a forward edge past the last page + can-add → NEW_PAGE; otherwise CANCEL — and `dropOnEmptySpread(bookMode, pageCount, grids, center)` — book-mode only, ≥ 3 pages, odd page count, exactly one registered grid, drop centre beyond that grid's horizontal span and within its vertical span ± 0.35 cell. `handleHomeIconDrop`'s tail is rewired to the single decision for BOTH the edge path and the in-grid path; the NEW_PAGE action mirrors the widgets' existing behaviour exactly (`overflowPage()` — which itself enforces the 8-page cap — then pin/detach-then-pin + `goToUserPage`). **Won't-fit → new page is UNIVERSAL**: the decision takes no orientation or layout-style input, so no orientation or style can exempt it. **Empty-space pull → new page stays book-mode only**, per the amendment. **Tests:** dropTailMatrix (the full decision table incl. the cap and the non-book empty spread), emptySpreadGeometry (book-mode geometry: last-page grid, beyond-span, odd/even counts, multi-grid refusal), gridDropUnaffected (in-grid drops keep ADJACENT/CANCEL semantics — the settled path untouched).

## Section 4 — Theme parity, Launcher items (merged union; the 26 Dec audit governs)

**The Boo(k) card lands.** `duoTheme` gained `themeMode` + `reduceTransparency`; "book" resolves through the mode (system → follow the system, light → booklight, dark → bookdark) into two new `duoThemeBase` branches carrying the Browser's exact palette (dark: bg/sheet #171A2B at α.97, onSheet #E0E3FF, accent #A2A8FF, onAccent #16182B, chipSelected #2D338A, gradient #141828 → #0D0F1A; light: white sheet at α.94, onSheet #1B1E2E, accent #474ED1, chip #EEF0F7). The chooser's scheme list is now the canonical SIX in canonical order — **Boo(k) first**, then Dark (duo), Darker, Blue, AMOLED, Light — nothing dropped; the Appearance SegmentedChoice (System / Light / Dark) renders only when Boo(k) is selected. Fresh installs still default to Dark (duo) — the `colourScheme` default is unchanged; existing installs keep their scheme. All nine `duoTheme` call sites pass the new prefs and key on them.

**Accessibility switches (Browser parity, all default off).** Large text: a `largeTextDensity` composable (fontScale × 1.2) provided as LocalDensity at the four activity roots (Main, Settings, Search, Library overlay). Reduce motion: `MotionPolicy.appReducedMotion`, OR'd into the settled `reducedMotion()` and kept live by the prefs updater (the system animator-duration signal still rules alongside). Reduce transparency: sheet / dock / search-bar / chip / tile alphas raised to ≥ 0.97 in the derived theme BEFORE the background tint composes; the capsule's islandBg is NOT touched by it — the settled v175 rule (the island forces α = 1 downstream) stands, and `settledSchemesUnchanged` pins island α == 1 in duo AND book. **Page text size** is named openly in the theme leaf: it lives in the Browser for web pages; the Launcher follows the system font size and Large text — no fake equivalent was built. **L1:** the dead `colourSchemeOptions` list is deleted. **L2/L3:** "Dock & search darkness" is renamed **"Element darkness"** with its explainer line ("How dark the dock, search bar and sheets are, over your wallpaper."). **E2:** the Frosted Glass card carries the canonical line verbatim: "Sheets stay near-opaque under Frosted Glass so text never bleeds through the page."

**Named non-application.** The Large-text density is NOT applied inside the overlay services' compositions (IslandOverlay, Taskbar): the settled capsule/taskbar surfaces keep their rendering exactly as §73/§74 judged it. Disclosed here rather than silently partial.

**Backup/reset hygiene (the part that keeps old tests honest).** The build's 13 new pref keys are classified in Backup.kt (theme four + predictive switch → EXPORT under APPEARANCE / LANGUAGE_LEARNING; learning snapshot + scoreboard → LEARNED; origin id + adopted-provider pair + publish stamp → DEVICE), added to the THEME and LANGUAGE_LEARNING reset units, and given RESET_DEFAULTS equal to their source getter defaults — V136/V137's classification, partition and defaults scans execute over them and pass (the two count checkpoints were updated, see the baseline statement). The search-provider state's first getter keeps its "google" literal for the same scan; the adoption layering sits in the `contains` branch beside it.

**Tests:** bookSchemeResolves (book dark/light/system resolution + the Appearance values), settledSchemesUnchanged (duo sheetSolid #1B1E2E, sheet α 0.82, island α exactly 1 in duo and book — the settled surfaces did not move), reduceTransparencyRaisesAlphas (≥ 0.96 readback — Compose stores alpha at 8-bit precision, so a 0.97 request reads 247/255; the floor is asserted at the storage precision, stated in the test).

## Section 5 — Monochrome icon: variant C ships

The build tree still carried the OLD monochrome silhouette (no evenOdd knockouts). Variant C — eyes + smile + book spine split, Barney-approved 26 Dec 18:48 via Dept: Intent Vault — was copied verbatim from the `fold-duo-launcher` tree into `app/src/main/res/drawable/ic_launcher_monochrome.xml` (3 evenOdd paths; eyes subpath and spine marker verified in the shipped file). No behaviour change. **Test:** monochromeIconIsVariantC executes against the shipped resource (the artwork's execution path in this harness; the render itself was verified by Dept: Intent Vault at approval).

## Section 6 — Capsule anchor addendum (folded 26 Dec 19:37–19:40): CONVICTED + FIXED

**The film and the log.** Barney on v214 (HQ, 19:37 video + 19:39 witness log + 19:40 follow-up): over foreground apps, after ordinary expand → collapse cycles, the minimised capsule ends up displaced at the top-right instead of its dock-edge anchor, "jumps back to the wrong one", and the displaced state persisted through ordinary use until a force-stop + cache clear reset it. §74's settle verdict is NOT in question — the morphs in the log are clean; this is the anchor the small windows live at AFTER the journey. Full trace: `audits/capsule-v215-anchor-representation-trace-2026-12-26.md`.

**The conviction.** The log's fingerprints: every normal apply reads gravity=53; the landing at 19:38:17.856 reads `gravity=51` with x flipping 0 → 1007 — the standing Mini was re-anchored mid-landing into the OTHER representation (TOP|LEFT + explicit X); the sheet's content left the screen inside that same landing beat (content @1356,−277); later refresh beats flipped the params back to gravity=53/x=0 while the witness kept reporting the windows at the flipped anchor's rects — the record oscillated between two representations and the capsule ended up wherever the last one said. Code facts: there is ONE derivation entry (`standingWindowParams`) and ONE writer (`syncWindowParams`) for the standing windows — the divergence was INSIDE the derivation: `standingWindowParams` delegated its anchor to `exactRectParams`, whose pinned-edge branch produces gravity-51/explicit-X whenever an edge source is available and gravity-53/x=0 when none is. The edge is available on exactly the beats that matter — the landing beat always arms the one-beat measured edge; the latch is intermittently available otherwise (months of gravity=53 logs; cleared on configuration changes) — so the standing windows' representation was a function of per-beat edge-source availability, and a flipped form could persist because each later sync compared against params written in whichever form the last divergent beat left (the force-stop reset fits: the divergence lived in the windows' live params / in-memory latch state, not in any derivation).

**The fix.** ONE anchor representation for the standing windows, owned by the one derivation: `capsuleStandingAnchorForm(islandLeft)` = (gravity TOP|dock-side, x = 0) — the v150 gravity form every non-landing beat already used, whose dock edge is the physical display edge for every window width (the v150 record; this episode's witness agrees — gravity-form applies put the small windows' right edges at 1248, the display edge). `standingWindowParams` now overrides gravity + x with that form on EVERY beat — birth, landing, small handoff, sync, show — whatever edge source `exactRectParams` used. The sheet and touch-proxy paths keep `exactRectParams` untouched, measured-edge pinning included; the §73/§74 handoff machinery (sync-while-hidden, present-before-remove, the settle's timing) is untouched — only the anchor representation inside the standing windows' derived params changed. Self-correcting by construction: a window left in the explicit-X form differs from the next derived want in gravity and x, so the next standing sync APPLIES and returns it to the canonical form — no process restart, no cache clear. Witness note: `appliedRectOf` returns a rect only for explicit-X params, so standing applies now witness through the per-window branch stores (as every gravity beat already did).

**Tests.** standingAnchorFormBothDocks + anchorEpisodeSelfCorrects (V215Test): the canonical form for both docks; the filmed flipped tuple (gravity 51, x=1007, right dock) is NOT canonical under the predicate the derivation enforces while the canonical tuple is — i.e. a refresh beat after a flipped landing must apply, not no-op; landing/refresh/small-handoff derivations are one function of the dock side only (no edge input exists to diverge on). The capsule regression classes (V207/V213/V214 route and geometry tests) run green in the full suite — the settle machinery's behaviour is unchanged. **Residual risk, named:** on a device whose gravity inset for small widths is non-zero (the v150/v151 record puts inset variation at dp scale), the gravity-anchored small windows sit inset from the display edge by that inset, where the explicit-X form pinned the measured edge exactly. On Barney's device the witness shows the inset is 0 at these widths (right edges at 1248 in both forms). His §75 film of the filmed journey is the judge; the check is appended to §75 (standing applies should now read gravity=53 on EVERY beat, via=landing included).

## Section 7 — Intent Search integration: ESCAPE HATCH TAKEN

Fold requested by HQ 26 Dec 19:57; Step 1 (the shared-core module `com.walhsys.bookcore.intentsearch`) landed 20:09 (45/45 module tests), and the panel correction + confirmation followed (20:15 / 20:19): Barney chose option C — **default panel = DuckDuckGo + Bing only; the third seat is HELD PENDING as a first-class state** (Mojeek: no capture, no adapter, not opt-in-able; Qwant: adapter exists, success UNVERIFIED, opt-in only with its status visible; Ecosia out entirely). The module code now ships that shape (56/56 tests, Decision 4 addendum in its HANDOVER). Judged at this build's stage — every other section complete, suite green, version bumped — the Launcher integration does **not** fold cleanly and is **not forced**, for three stated reasons: (1) the Launcher side is a build section of its own — a real network `EngineTransport` (the core ships no I/O), a streaming web-results surface in the Search overlay with the "N of M engines answered" header, `ContentClassifier` wiring to fill `MergedResult.conceptIds` (without it the Intent re-rank seam honestly does nothing), settings hosting for the panel/pending-seat model, the Launcher ranking flavour (apps/actions weighted higher, Decision 3), and the named **on-device re-probe task** (fetch Mojeek and Qwant from Barney's phone, capture real fixtures, verify parser + ad-labelling from the captures; the seat goes to whichever engine actually answers, or stays empty); (2) the module's on-device behaviour is entirely unproven (its HANDOVER §4 — DDG challenges intermittently even from the VM), and folding it in would mix an unproven network surface into the same build Barney must verdict for the capsule-anchor fix and the learning layer, muddying attribution; (3) v215's sections are complete and green — the escape keeps each verdict clean. Per the fold terms, **the Intent Search Launcher integration (duo + pending seat, re-probe included) is the FIRST section of the next Launcher build, before the Launcher is declared complete.** Nothing of the module was copied or changed by this build.

## Signing

Two channels, as restored by commit f569812 (the v214 correction): **APK = pin (sideload only)** — apksigner-verified, SHA-256 `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc` (SHA-1 `85f24f722ba9fd945336b4a91f87819c5d5bf2ff`), the cert every sideload build since v54 carries, so the APK installs over v214. **Play AAB = the true upload key** — `bundlePlayRelease`, keytool-verified SHA1 `2F:05:63:FF:69:6A:9C:B6:AA:BE:F0:FD:B0:A9:83:6F:E4:FA:C4:69` (SHA-256 `7E:04:7E:DA:AF:EB:32:10:6C:D3:B9:D3:EB:23:28:1A:B9:B0:97:EC:5D:F2:70:7C:1E:1C:71:E3:83:14:0B:46`) — the key Play expects; upload-ready when Barney's verdict gates the push. The `bundleRelease` AAB is pin-signed like the APK and is NOT upload-ready; it is kept for parity with prior builds' records.

## Build notes (environment, proven — not v215 changes)

The Gradle test executor and `:app:lintVitalAnalyzeRelease` are broken in this environment (both proven pre-existing in v213/v214 by execution on pristine tips): the suite ran on the manual JUnitCore harness, and the artefacts were built with the two lint-vital tasks excluded (`-x lintVitalAnalyzeRelease -x lintVitalReportRelease`); no lint setting changed. Build invocation: `./build.sh -I toolchain/local-repo.init.gradle.kts --offline <tasks>`. Artefact builds are slow on this VM (assembleRelease ≈ 11 min, the two bundles ≈ 12 min); one combined artefact run was SIGTERM'd by the environment at ~7.5 min and the builds were re-run split, incrementally — the artefacts below are from the successful runs, hash- and signer-verified after the fact.

## Artefacts

vc221 / 0.215.0 (version bumped in `app/build.gradle.kts`; changelog EN + HU in `Changelog.kt`). Install-over v214.
- APK `out/book-launcher-v215.apk` — 6,898,741 B, SHA-256 `7f9340dd509fbf8c52978974919feaeb401fac98eb9e524779a653313758aa3c`, pin-signed (verified above).
- Play AAB `out/book-launcher-v215-play.aab` — 7,086,434 B, SHA-256 `348b709b8819c6ff8c6d6115e0e0cacd4be0f3078a84be5461e938e46af2211b`, upload-key-signed (verified above).
- Release AAB `out/book-launcher-v215.aab` — 6,946,849 B, SHA-256 `37a634856aab386211a7219e1b61131fa26d3abd508b458b9c66a40ec6bffc45`, pin-signed (not upload-ready, by design).

**DEVICE-UNPROVEN — §75 of the morning test plan is the acceptance pass (capsule regression first, then the anchor journey, predictive search, fleet learning, the shared search default, new-page drops, theme parity, the themed icon). NOT pushed to Play.**
# Boo(k) Launcher handover - v214 (0.214.0 / 220)

## v214 — the pancake bounce: the settle executes no window operation — Pancake has its own standing window

**The conviction (Phase 1 trace, audits/capsule-v213-pancake-bounce-2026-12-26.md).** §73 FAILED on the pancake bounce only (Barney, HQ, 26 Dec 17:50: "Look at the pancake this time, we reintroduced the pancake bouncing animation bug" — the Mini landing itself was NOT flagged: no vanish, no gap, no drop-in). The trace convicted the settle path from his DiagLog (17:47–17:49) and the code: in v213 ONE standing window served both small kinds, so the Mini → Pancake step routed StandingSync — `syncStandingWindow` → `syncWindowParams`, an in-place `updateViewLayout` resize (325x194 → 94x189) on the PRESENTING window in the squash's settle beat, the ONLY window operation in the whole journey, time-aligned with all three filmed settles (17:47:45.869, 17:48:06.897, 17:49:20.888). The platform frame-animates a presented window resize — convicted twice in this tree's own record on this phone (v207 S1's KDoc: an in-place resize is what the platform "frame-animates as a second slide/squash — the double bounce at the settle"; v211's film). The bounce's second component is therefore the resize's PRESENTATION: a replayed squash/slide of the already-settled sliver after the in-composition squash finished — squash, then squash again. The drawn sliver's rect is identical in both frames (by the TopEnd construction, [1154,1248] screen in each), so a correct presentation would have been invisible; no in-tree mover exists at that beat. Suspects cleared in the trace: (a) plan-vs-measured edge mismatch — Mini params (923+325) and Pancake params (1154+94) pin the SAME latched edge (1248) in params space, and the witness content rect is the capsule branch's transform-blind LAYOUT rect (a different layer from the drawn EdgePancake sliver) carrying a constant ~+48px rightward bias vs the frame in both morphs and directions (at Mini rest and expansion end it reads exactly on the window edge) — unexplained-but-bounded, not a per-beat step, and a step alone has no return motion; (b) differently-derived Pancake rect — same `exactRectParams` pinned-edge machinery, cleared; (c) appear/settle animation replay — `applyTarget` arms suppressAppear for Pancake targets, EdgePancake has no enter animation (alpha/scale are pure functions of squash progress, p=1 at rest), the squash Animatable's LaunchedEffect guard prevents re-runs — cleared. Not established: the platform presentation's exact per-frame trajectory (vendor internals) and the +48 bias's root cause.

**The fix — one standing window per small kind; the crossing becomes a handoff.** Pancake gets its OWN standing window (`pancakeRoot`), born with the window set (onCreate, rebuildWindows, the taskbar raise — the same beats as `miniRoot`), kept warm and composed for the overlay's lifetime; `buildStandingWindow(kind)` is the one builder behind `buildMiniWindow()`/`buildPancakeWindow()` (identical surface content; only the birth rect — now each window's OWN kind's rect — and the assigned field differ). The presenter enum splits: `Standing` → `StandingMini` / `StandingPancake` (`capsuleWindowPresenterFor`: Mini → StandingMini, Pancake → StandingPancake). The pure route (`capsuleWindowRoute`) gains **SmallHandoff**: same standing window → StandingSync (same-kind steps only, now); StandingMini ↔ StandingPancake → SmallHandoff; Sheet → standing with previous kind Expanded → LandingHandoff; standing → Sheet → ExpansionHandoff; standing → None → RetireStanding; None → standing → ShowStanding; else SheetPath. The standing set counts as alive only when BOTH windows were born — a half-born set serves nothing and every small-kind journey takes the SheetPath (the v213 fallback discipline, widened to the pair; the SheetPath executor body, C2 included, is untouched). `executeSmallHandoff`: the incoming kind's window is synced to the command's exact rect WHILE HIDDEN (normally a no-op — its size tracked the plan at rest; an invisible sync presents nothing), SHOWN, and the outgoing window retires on the incoming window's presented signal through the SAME shared `CapsulePresentBeforeRemove` core — plus the expansion's two-frame-beat fallback, because the Pancake window's minimised branch is not composed at rest p=1 in the reading the v213 witness supported, so its branch witness cannot be promised in both directions (the witness line records which trigger completed each small handoff). Both standing surfaces run the same squash drivers from the same target flip, so the frame the incoming window presents is the settled state at the exact rect — the sliver/pill the outgoing window is showing in the same frame, at the same screen rect by the pinned-edge construction. The settle's TIMING is untouched (the command still arrives at the squash's settle beat; Pancake → Mini still at the unsquash's flip beat) — only the window operation at the beat changed: **no birth, no resize, no removal at the beat, and no `updateViewLayout` on the presenting window anywhere in the journey.** Everything else routes by kind now: the landing handoff's incoming is the command kind's window (an Expanded → Pancake landing hands the span to the pancake window directly); the expansion retires the PREVIOUS kind's window; retire/show/sync pick their window by kind; `applyTarget`'s visibility sync drives three windows; the gesture exclusion posts to the presenting standing window; `completeHandoff`'s bookkeeping is now ONE assignment (`standingPresents = incoming is one of the standing pair`) — v213's two conditional writes would have set the flag and then cleared it again in the same beat on a standing → standing handoff. The Mini landing handoff, the expansion composition path, the morph, the home surface and the taskbar window are untouched.

**The two witness caveats, dispositioned.** (1) The `at=apply` one-beat lag: `emitContentWitness` read the frame's live location/size in the same beat as `updateViewLayout`, before the relayout traversal — so it printed the PRE-apply frame (every v213 settle line reported the old window, 325@923). FIXED: an apply line now carries the rect the apply SET when the apply wrote explicit-X params (gravity TOP|LEFT — the standing routes' normal case on this device, via `appliedRectOf`), on all four standing executors (landing, small handoff, standing sync, show); lines without an apply keep the measured reading. (2) visible=false vs shown=true: the execute line's `visible` read the SHEET window's `root.visibility` (GONE throughout a standing span) while `shown` is the surface's capsuleShown. FIXED: the route is now computed BEFORE the execute line, and the line reads the visibility of the window presenting the command's PREVIOUS kind. The witness store is per-window across THREE stores from this build (sheet / mini / pancake).

**Journey-map delta vs v213** (everything not listed is exactly v213): Mini → Pancake (settle) and Pancake → Mini (flip) — StandingSync in-place resize → **SmallHandoff** between the two standing windows. Same-kind steps at a small kind — StandingSync, on that kind's own window. Expanded → Pancake landing — lands on the pancake window (was: the single standing window). Hidden → Pancake show — shows the pancake window.

**Tests (the executing rule).** Full suite (manual JUnitCore harness — the Gradle test executor is broken in this environment, see Build notes): **828 run / 13 failures — the named baseline set, identical name for name, zero new** (the 12: LogicTest noUntranslatedTrKeysV60, V136ExportTest sourceScanFindsNoUnclassifiedPrefKey, V160Test pairedDeviceLastVerifiedRoundTrip, V163Test visualWindowNeverTouchable, V164Test dotsWindowed + thresholdAndVersion, V166Test capsuleFullyOpaque, V168Test solidOpaqueEveryTheme, V170Test solidArgbEveryTheme, V177Test versionIs183, V178Test versionIs184, V179Test versionIs185; the 13th is V196Test.coreVersionRecorded, the shared-core VERSION staleness the v213 HANDOVER already named — NOT a v214 regression; this build does not touch that test's subject). 828 = the v213 baseline's 819 + V214Test's 9. **V214Test (9 cases, all passing):** the split route table executed (Mini ↔ Pancake standing-presented → SmallHandoff; same-kind steps → StandingSync; Expanded → Mini/Pancake → LandingHandoff; Pancake/Mini → Expanded → ExpansionHandoff; small → Hidden → RetireStanding; Hidden → Pancake/Mini → ShowStanding; standingAlive=false → SheetPath; sheet-presented span → SheetPath); a scripted standing episode across both windows threading the host's bookkeeping; and THE SETTLE GEOMETRY executed — the commission's test: through the very pure functions the host's params derivation composes (`capsuleExactWindowDimsDp` + `capsuleExplicitXPx` over one latched edge, the host's dp→px mirror — ceil the dp, then the density multiply, truncated — at the §73 device's density 2.625, which reproduces the filmed numbers exactly: 36dp → 94, 72dp → 189, 74dp → 194, 124dp → 325), for BOTH docks × the §73 plan widths {101.62, 113.12, 123.68}dp, the Pancake window's derived rect pins the same dock edge as the Mini window's AND equals the sliver rect inside the Mini window at p=1 (at the widest plan, the filmed 325@923 and 94@1154 fall out); plus the settle heights from the same derivation (194 / 189, as filmed); plus two LABELLED structural pins (the crossing routes to executeSmallHandoff, whose segment arms the shared core, carries the framebeat fallback and contains no removeView/disposeComposition; the pancake window is born in onCreate/rebuildWindows/onDestroy and never in executeGeometry). SUPERSESSIONS, disclosed inline where they live, per precedent: V213Test's presenter rows (Standing → StandingMini/StandingPancake), its Mini ↔ Pancake route rows (StandingSync → SmallHandoff) and its scripted-episode expectations; V204Test's `syncWindowParams(` call-site count 8 → 9 (the small handoff syncs the incoming window while hidden through the SAME single choke point — the protected discipline, exactly one `wm.updateViewLayout` in the file, is unchanged and still pinned).

**Residual risks — named honestly.** (1) The presented signal is the same evidence class as every handoff in this tree (branch witness + frame beats), NOT a SurfaceFlinger commit receipt; an un-hidden window's first-presented-frame latency remains a platform property. The structural claim is that the settle now contains NO presented window operation at all — the class of act convicted at v207 S1, v211 and now v213 is absent from the beat, not merely reordered. (2) The small handoff's framebeat fallback may complete a crossing a beat before the branch witness would have; the witness line records which trigger ran, so §74's log can convict it if the film shows a step. (3) The fleet now carries TWO standing compositions beside the sheet's (the presenting one; the other idle-composing its minimised branch on state changes only; a GONE window draws nothing and nothing polls or ticks — the v213 battery statement applies per window). (4) The +48px witness bias (content layout rect vs frame) is unchanged and still unexplained; §74's signature is therefore defined on window/apply agreement, not absolute content position. The film is the judge of all four.

**Expected §74 log signature of a correct settle:** `execute via=settle` (Mini → Pancake, its visible field now reading the MINI window's visibility — true) → the PANCAKE window's apply line at the pancake rect (gravity 51, explicit x pinning the same dock edge the Mini window's rect pinned; window 94x189 at that edge) → `capsule-witness at=presented` or `at=framebeat` (the small handoff's completion) — and NO apply line on the journey resizing the presenting window (the Mini window's applies stop at its own rect; the 325→94 step on one window is GONE from the stream). The incoming window's apply-carried rect and the outgoing content's final rect agree at the swap beat (same edge, same width). A Pancake → Mini summon reads the same shape in reverse (the mini window's apply, the pancake window's retirement).

**Build notes (environment, proven — not v214 changes).** (a) The Gradle test executor fails in this environment (`SuiteTestClassProcessor` resultProcessor NPE, no results written) even for a pre-existing test class alone; the suite was therefore run on the manual JUnitCore harness (the tree's standing substitute — full Gradle test runtime classpath, project-root working directory), which is how the 828/13 above was measured. (b) `:app:lintVitalAnalyzeRelease` crashes in this environment (lint's own "this is a bug in lint" Kotlin-analysis failure analysing Accessibility.kt) — proven PRE-EXISTING by execution: the pristine v213 tip (commit a78cbb0, none of this build's changes) fails the identical task identically in a scratch worktree. The v214 artefacts were therefore built with the two lint-vital tasks excluded (`-x lintVitalAnalyzeRelease -x lintVitalReportRelease`); no lint setting in the build files was changed, and the R8/signed outputs are otherwise the standard release outputs. If lint is healthy again in the building environment, a plain `bundleRelease` should be re-run before any Play upload — the code delta is lint-neutral (no new LiveData, no API changes).

**Artefacts.** vc220 / 0.214.0 (output-metadata verified). Pinned cert `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc` verified on BOTH shipped artefacts (apksigner on the APK, keytool on the AAB) — and, new in this build, on the bundlePlayRelease AAB too (see the signing section below). Install-over v213. APK `out/book-launcher-v214.apk` — 6,832,729 B, SHA-256 `0ad43019ebd156ae969cd7e841872587cf7c836903c5095439c188af1fa135c2`. AAB `out/book-launcher-v214.aab` — 6,870,554 B, SHA-256 `32aa3cb4c4d5702566a985680b93a64d387d3aacb85329bb67feb28b51ac417b` (the bundleRelease output, as every shipped AAB). **DEVICE-UNPROVEN — §74 of the morning test plan is the acceptance pass. NOT pushed to Play.**

---

## v214 Addendum — AAB signing reconciliation (Dept: Release addendum, folded under the consolidation rule; separately reported)

**The question, as Release verified it:** Play's registered upload key for com.walhsys.foldduo IS the pin (`b0421d87…25abc`) — proven by acceptance history (Play accepted and published the pin-signed AABs v131–v139; Play only accepts the registered upload key). The v213 HANDOVER flagged that this worktree's `:app:bundlePlayRelease` signed with `signing/upload.keystore` (cert `7E:04:7E:DA…`) — the wrong line.

**The fix:** in `app/build.gradle.kts`, the `playRelease` build type no longer overrides the signing config it inherits from `release`: the `upload`-config override (and its release.properties gate) is removed, so bundlePlayRelease signs EXACTLY like bundleRelease — the pinned keystore via the `debug` signing config. The stale comment block claiming the Play certificate differs from the sideload certificate is replaced with the reconciliation note. The `upload` signing config definition is left in place, now wired to no build type, and the comment above it stands as the historical record of why it exists.

**Verified BY EXECUTION, before/after:** BEFORE — the pre-existing bundlePlayRelease AAB from the v213 build still in this worktree's outputs, keytool-printed: `7E:04:7E:DA:AF:EB:32:10:6C:D3:B9:D3:EB:23:28:1A:B9:B0:97:EC:5D:F2:70:7C:1E:1C:71:E3:83:14:0B:46` (the upload key, as flagged). AFTER — the v214 `:app:bundlePlayRelease` AAB, keytool-printed: `B0:42:1D:87:82:DB:3A:18:C9:0B:2B:90:ED:65:7C:57:6C:07:06:62:A6:1C:E9:ED:6B:D0:F7:18:AD:F2:5A:BC` — the pin, identical to the bundleRelease AAB's and the APK's certificates in this build. Release's interim rule (uploads use bundleRelease-profile AABs only) can be retired: both bundle tasks now produce pin-signed AABs. The SHIPPED v214 AAB remains the bundleRelease output, for continuity with every previous shipment.

---

## v214 Folded Addendum — pancake travel during a video call (ESCAPE HATCH INVOKED — trace written, no fix built; item stays queued)

Folded under the consolidation rule (Barney, 26 Dec 18:26, via Dept: Boo(k) Launcher): on v213, during a video call (Amazon app, call PiP floating), the pancake was seen almost entirely off the right edge (shot 1) and parked displaced at the top-right over the host app's search bar (shot 2). Treated as a possible v213 regression; traced first, per the addendum's terms. Full trace: `~/workspace/ecosystem/audits/capsule-v213-call-pancake-travel-2026-12-26.md`.

**Outcome: the trace does not convict, and the escape hatch is invoked explicitly — NO fix for this item is in the v214 code, and nothing was forced.** What the audit established: no code path recomputes the standing window's rect from call/PiP state (a call enters only as target flips and mini-plan changes through the ordinary machinery); no accumulation mechanism exists (every x derivation is absolute from edge + width; `syncWindowParams` assigns absolutely); the dock-edge latch cannot record an off-surface edge as written (its acceptance requires the sheet's measured rect to lie fully on the current surface), and its known bias (a value accepted from the sheet's gravity placement at sheet width, Samsung's width-dependent inset) displaces a standing window LEFT/inward, not right; the measured one-beat edge arms only on landing beats, never on call paths. The two remaining suspects are named, not convicted: (i) gravity-branch travel while the latch is cleared — the window re-placed at a width-dependent inset as call content changes its width — which needs the latch at −1 during the call and an inset magnitude beyond the dp-scale on record; (ii) content-side placement inside an unmoved window (the layer the §73 witness already showed disagreeing with the frame by ~+48px on this device). Deciding between them needs the one artefact that does not exist yet: a DiagLog from a call episode. The v214 witness changes make that log decisive in one reading (apply lines record latch, gravity and the SET rect; three per-window witness stores), and §74 carries a watch line asking for exactly that capture. **The item stays queued for the next Launcher build, alongside Addenda S and T and item L4, exactly as Dept: Boo(k) Launcher originally queued it.**

---

## v213 — the standing window: the landing beat creates nothing, resizes nothing, removes nothing

**Why a fourth executor.** §72 FAILED on v212 (Barney, HQ, 26 Dec 15:39: "Still jump like v210 but if this is the best I can live with it although I don't like it" — resignation, not a pass; v212 was not pushed to Play). The three executors tried share one act: something is created or resized AT the landing beat. v210's rebuild birthed a window at the beat (vanish + drop-in). v211's in-place shrink resized the full-screen window at the beat (vanish + longer gap + side slide — the platform frame-animates the resize; the worst film). v212's C2 deferred the old window's removal past the new window's first presented frame — and the jump persisted like v210. The home capsule, the gold standard, never changes windows at all: one window, one composition, its settle/landing contract outputs are no-ops. Barney chose the untried approach at HQ (26 Dec 15:40): remove creation and resizing from the landing beat entirely.

**The design — two permanent windows, fixed roles.** The overlay now keeps TWO windows for its whole lifetime. The SHEET window (`root`, the pre-v213 window) serves Expanded and everything it served before except the small kinds. The STANDING window (`miniRoot`) serves Mini and Pancake. It is born ONCE per window-set generation — at overlay start (`onCreate`), and again only inside `rebuildWindows` and the taskbar raise, the beats that already rebuild the set — and is never born, destroyed or resized during a landing. It stays alive, warm and composed, presenting the minimised branch. The Expanded→Mini landing is a HANDOFF between the two windows that already exist (beat sequence below); the sheet window runs the shared retract squash exactly as today, and at the landing beat the standing window is already the right size (its rect has tracked the plan at rest all along) and already shows the pill.

**One interpretation, stated plainly: "the sheet window is disposed" at the landing is implemented as RETIRED — hidden (GONE), not `removeView`.** The literal reading (remove the sheet window at the landing) forces a sheet REBIRTH at the next expansion flip, and a fresh composition initialises at morphTarget=true, which would snap the card open and break the expansion Barney has twice confirmed is fine ("tap was fine", §69 revised verdict). Retirement keeps the sheet window's composition alive and warm — it goes on composing the minimised branch while retired, which is also what makes the expansion's morph continuous. The v212 executor remains intact underneath as the fallback (below), so if Barney rules the literal reading is what he wants, nothing in this build blocks returning to it.

**The journey map** (every journey that lands on Mini, leaves it, or moves inside it; the route is decided by the pure core `capsuleWindowRoute` in MotionEngine.kt from the previous latch's ACTUAL presenter and the new latch's INTENDED presenter):

| Journey | Route | What happens |
|---|---|---|
| Expanded → Mini / Pancake | LandingHandoff | The landing (below). The ONLY beat that hands the small kinds to the standing window — the gate is the previous kind being Expanded (see Tests: V213Test caught the un-gated table handing a fallback span's Mini→Pancake over mid-span; the gate is the fix, and a fallback span's small journeys stay on the sheet until the next landing) |
| Mini / Pancake → Expanded | ExpansionHandoff | The reverse handoff (below). The expansion's composition path is byte-for-byte the pre-v213 one; only which window is on screen changes hands |
| Mini ↔ Pancake, badge-width flips, anchor/undo steps at a small kind | StandingSync | An in-place params sync on the standing window through the same single choke point (`syncWindowParams`) |
| Small kind → Hidden | RetireStanding | The standing window simply hides |
| Hidden → small kind | ShowStanding | The standing window is positioned while hidden, then shown; the appear is the composition's own, as before |
| Everything else — including EVERY journey of a span where the sheet window presents the small kinds (no standing window, or a window-set rebuild re-birthed the sheet at the applied geometry) | SheetPath | Falls through to the v212 executor body VERBATIM: `capsuleGeometryNeedsRebuild`, the rebuild executor, C2's deferral, the in-place sync — untouched |

**PANCAKE IS SERVED BY THE STANDING WINDOW — the map's one open choice, decided and justified.** Mini↔Pancake is the capsule's most frequent small journey; both kinds are the small capsule at the same anchor; the pancake transition is an in-composition motion. One window serving both keeps that motion continuous, exactly as home's single composition does. The standing window's Mini↔Pancake size step is a small→small resize executed in place at the squash's settle beat — NOT at a landing beat. The convicted classes are the full-screen→small resize at a settle beat (v211) and births at settle beats (v207 S1); the alternatives (a third window, a rebuild, a handoff per pancake) would put a birth or a handoff on the journey the user performs most.

**The landing beat, in order.** (1) The standing window is synced to the command's exact Mini rect WHILE STILL HIDDEN — an invisible window's params move presents nothing, and because its size has tracked the plan at rest, the sync is normally a no-op; the sync consumes the v212 (a) measured dock edge armed for the beat (the outgoing sheet window's own `getLocationOnScreen` right edge), so the standing pill's rect coincides with the sheet's landed pill rect by construction — same published plan, same pinned-edge machinery. (2) The standing window is SHOWN (VISIBLE). (3) The shared core is armed: the sheet window's retirement is owed to the standing window's presented signal — its own minimised-branch witness (non-empty on-screen rect) plus one `postOnAnimation` frame beat, the SAME signal definition as C2. There is deliberately NO framebeat fallback in this direction (parity with C2); a superseding geometry beat flushes the retirement (the safety net). (4) On the signal, `completeHandoff` hides the sheet window and flips `sheetActive`. Until that beat, `sheetActive` stays true, so the sheet's composition keeps its anchor padding through the overlap — the two pills coincide, so the overlap is invisible by construction. Nothing is born, nothing is resized, nothing is removed in the beat.

**The expansion beat, in order.** The sheet window is synced to the sheet geometry while hidden and shown; `sheetActive` flips immediately (the sheet surface must lay out in sheet geometry for the morph); the standing window retires on the sheet's presented signal — with ONE asymmetry, stated: a two-frame-beat fallback (witness trigger `at=framebeat`) completes the expansion handoff if the branch witness has not fired, because the incoming branch lives inside a running morph and its witness firing cannot be promised; a standing window left up would sit over the growing card. The witness line records which trigger completed each handoff.

**The shared core is REUSED, deliberately.** `CapsulePresentBeforeRemove` (v212's pure core: arm / onPresented / flush, exactly-once) serves both consumers — C2's deferred removal on the SheetPath and v213's handoffs. One core owns the temporal contract; one unified flush (`flushPendingRetirements`, at every geometry entry point, `rebuildWindows`, `onDestroy`, the geometry rebuild) completes whichever retirement is armed. Host bookkeeping is one boolean, `standingPresents`: set by the landing handoff, cleared by the expansion handoff, a window-set rebuild, and `onDestroy`.

**Two surfaces, one driver.** Both windows compose `CapsuleSurface` permanently, so the host's surface callbacks are VIEW-ATTRIBUTED from this build (`onSurfaceDriverSettled(view, source)` / `onSurfaceTouchStream(view, active)`): only the presenting window's surface — or a handoff participant's, during the overlap — may feed the applier (`surfaceMayDrive`). The standing surface's `onLandingFrame` is a NO-OP: the v203 landing gate is fed only by the sheet window's surface (the standing branch is laid out permanently and must never complete it). Touch streams are tracked by source window; a stream's CLOSE is accepted from its opener even after it stops presenting (a swallowed close would wedge the applier's gate), and a window-set rebuild/raise forwards a synthetic close for a stream whose surface it disposes. The touch proxy remains the sheet window's reply span only — while the standing window presents, `syncProxyPresence` removes any proxy and builds none. The witness store is PER-WINDOW from this build: a `capsule-witness` line's content rect is the frame window's own last branch report, so §73's log check can attribute a vanish, a slide or a step to the window that did it. The taskbar window and the home surface are untouched (home byte-identical).

**Lifecycle edges.** Standing birth failure at overlay start is NON-fatal: a DiagLog line ("capsule-standing birth failed at overlay start — SheetPath fallback") and every journey routes SheetPath — the build behaves as v212. `raiseAboveTaskbar` with the standing window presenting rebuilds the whole set (both windows re-added above the taskbar, in order); otherwise it raises the sheet window and re-adds the standing window above it (a failed re-add keeps the old standing window). `rebuildWindows` flushes retirements, rebuilds the standing window with the set (also the retry point for a failed standing birth; a failed rebirth keeps the old one), and clears `standingPresents` — the fresh sheet window is born at the applied geometry and presents it, the pre-v213 shape, until the next landing hands the span over. `onDestroy` flushes, disposes and removes both windows. A pending handoff can never leave a ghost pill: every entry point flushes deterministically, and the flush completes the retirement immediately.

**Battery, stated plainly.** The standing window is a permanent small composition. While hidden it DRAWS NOTHING (a GONE window presents no frames) and nothing in it polls or ticks — no timers, no loops; it recomposes only on the state changes that already drive every overlay beat. While the capsule rests at a small kind, the sheet window's surface is retired with it: the honest cost is that TWO compositions exist (the standing one presenting; the sheet one idle-composing its minimised branch on state changes only), where v212 had one. CPU at idle is nil in both; the memory cost is one small composition. If any future change makes either window redraw while idle, that is a defect, not a footnote.

**Tests (the executing rule).** Full suite (manual JUnitCore, the standing harness): **819 run / 13 failures**. The 12-failure baseline set is IDENTICAL, name for name (LogicTest noUntranslatedTrKeysV60, V136ExportTest sourceScanFindsNoUnclassifiedPrefKey, V160Test pairedDeviceLastVerifiedRoundTrip, V163Test visualWindowNeverTouchable, V164Test dotsWindowed + thresholdAndVersion, V166Test capsuleFullyOpaque, V168Test solidOpaqueEveryTheme, V170Test solidArgbEveryTheme, V177Test versionIs183, V178Test versionIs184, V179Test versionIs185). The 13th is NAMED, not hidden: **V196Test.coreVersionRecorded is NOT a v213 regression** — it asserts `BookCore.VERSION == "0.1.0"` and the shared core now reports "0.2.0": the Learning Foundation (Engine dept, 26 Dec 15:29) bumped the core version in `~/workspace/ecosystem/shared-core` (the Launcher compiles those sources directly), after the v212 baseline was measured. It belongs to the Engine dept / Step 5.2 to reconcile (their handover flagged the VERSION decision as passing to 5.2); v213 does not touch it. Two baseline-artefact failures from the pre-build re-measurement (V146Test versionAtLeast146, stale const inlining; V157Test pairingCodeRoundTripUnchanged, the documented in-suite classpath artefact) PASS in this run. **Zero failures attributable to v213.** V213Test (14 cases, all passing): the presenter table by execution; the route table by execution over every journey shape (landing/expansion handoffs, standing-internal journeys, show/retire, every fallback shape → SheetPath); two scripted episodes threading the route with the host's presenter bookkeeping (a full standing episode; a no-standing-window episode that is SheetPath throughout); the V205-style applier journeys with the route asserted ON their commands (the collapse's shrink command → LandingHandoff; SheetPath when no standing window; the flip-beat growth from a standing Mini → ExpansionHandoff); the standing placement derivation executed over synthetic sheet rects (the standing Mini's dock edge coincides with the sheet's measured edge at every width, both docks, via `capsuleLatchedDockEdgePx`/`capsuleExplicitXPx`); the shared core serving both consumers in sequence, exactly once each; three LABELLED structural pins (the standing window is born in onCreate/rebuildWindows/onDestroy and never in executeGeometry; the landing handoff arms the core and contains no removeView/disposeComposition; the standing surface's onLandingFrame no-op + the C2 fallback's pins intact beneath the route). **The suite caught a real bug in this build's own core:** the first route table handed a fallback span's Mini→Pancake to the standing window mid-span (a window swap replacing the pancake's in-composition squash); V213Test failed on it, the route now gates LandingHandoff on the previous kind being Expanded, and the gate is recorded in the core's KDoc. PIN SUPERSESSION, disclosed: V204Test's `syncWindowParams(` call-site count 3 → 8, recorded inline in V204Test — v213's standing-window applies are additional call sites through the SAME single choke point (the protected discipline — exactly one `wm.updateViewLayout` in the file, inside `syncWindowParams` — is unchanged and still pinned). No other prior test's assertions change: `capsuleGeometryNeedsRebuild` and `CapsulePresentBeforeRemove` are untouched, so V207/V211/V212 stand as written.

**Residual risks — what the tests cannot see, named honestly.** (1) The presented signal is the same evidence class as C2's (branch laid out + one frame beat), NOT a SurfaceFlinger commit receipt; no API in the tree proves a frame reached the screen. v213's structural claim is stronger than v212's — there is no re-birth whose first frame could be withheld — but an un-hidden window's first-presented-frame latency remains a platform property, and if the platform withholds it, a short gap remains possible in principle. (2) The Mini→Pancake small→small resize on the standing window is in-place by design (justified above); if the platform frame-animates even that step, the pancake journey — not the landing — would show it. (3) The expansion's framebeat fallback may complete an expansion handoff a beat before the branch witness would have; the witness line records which trigger ran, so §73's log can convict it if the film shows a step. (4) At Mini rest the fleet carries a second live composition (above). The film is the judge of all four.

**Expected §73 log signature of a correct landing:** `execute via=landing` → the standing window's apply line at the Mini rect carrying the edge-true explicit X (gravity 51, explicit x — NOT gravity 53) → `capsule-witness at=apply` framed on the standing window (window = the Mini rect) with a PRESENT content rect → `capsule-witness at=presented` (the sheet window's retirement) — the content rect CONTINUOUS across the beat, never `absent`, never stepping sideways inside a static frame; and NO `birth via=geometry` line anywhere in the journey (the standing window's only birth line is `birth via=standing`, at overlay start / window-set rebuilds — never at a landing). An expansion reads: `execute via=refresh` (Expanded) → the sheet window shown → `capsule-witness at=presented` or `at=framebeat`.

**Artefacts.** vc219 / 0.213.0 (output-metadata verified). Pinned cert `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc` verified on BOTH artefacts (apksigner on the APK, keytool on the AAB). Install-over v212. APK `out/book-launcher-v213.apk` — 6,832,729 B, SHA-256 `5fc6b7945ec5e15306a840d411e06381b88f15c69176ecbe9fb023807cec27d0`. AAB `out/book-launcher-v213.aab` — 6,866,106 B, SHA-256 `c4e1fb742f887ca6c1d3a6fefe1d60753e339a691cec58a0c691a1eed6c445a0`. **AAB SIGNING NOTE, flagged for Dept: Release — pre-existing, not v213's doing, not silently worked around:** the shipped AAB is the `:app:bundleRelease` output, as v212's shipped AAB was (its size/cert profile matches that task's output, and its cert is the pin). This worktree's `:app:bundlePlayRelease` signs with `signing/upload.keystore` (alias book-upload), whose certificate is `7E:04:7E:DA:AF:EB:32:10:6C:D3:B9:D3:EB:23:28:1A:B9:B0:97:EC:5D:F2:70:7C:1E:1C:71:E3:83:14:0B:46` — which matches NO shipped AAB (v210–v213 all carry the pin). If Play's registered upload certificate for this app is the pin, a bundlePlayRelease-signed upload would be rejected; if it is 7E04…, the shipped bundleRelease AABs could not have been uploaded as-is. The keystores and release.properties are byte-identical between the worktree and the main project (md5-checked), so the discrepancy is in the task/config line, not the key material. v213 does not resolve it (changing upload signing is out of this build's scope and v213 is not being pushed); it is named here so the Release dept resolves it before the next Play push. **DEVICE-UNPROVEN — §73 of the morning test plan is the acceptance pass. NOT pushed to Play.**

---

## v213 Addendum S — search provider as a shared default (ESCAPE HATCH INVOKED — not integrated; queued for the next Launcher build)

Fold offered under Barney's build-consolidation rule (Barney, Dept: Browser, 26 Dec 16:59: "Can the browser copy the chosen search provider from the launcher if it's already existent or the other way around? But not sticking the user to that just as a default."). The Launcher mirror side: consume a sibling-published provider as the default when the Launcher has no explicit choice of its own; publish an explicit Launcher choice for siblings to adopt likewise; never overwrite an explicit choice.

**Decision: the escape hatch is invoked, explicitly, per the rule — this section is NOT in the v213 code, and the item stays queued for the next Launcher build.** Reasons, in order of weight:

1. **The one-key/protocol precondition has not landed.** The addendum requires the Launcher side to use the exact shared-settings key/protocol the Browser v0.9.43 section defines, coordinated via the sync protocol doc. As of this build, `workspace/ecosystem/sync-protocol.md` contains NO search-provider definition (checked: the category table has `browser.settings` as a browser-owned allowlist and `launcher.*` marked future; no shared settings key, no provider field). The Browser build defining it is still in flight in its own department. Defining a competing key unilaterally from this build — the addendum's sanctioned alternative — only avoids divergence if the Browser side has not already fixed its definition in code, which cannot be verified from here; guessing wrong ships exactly the two-key split the addendum forbids.
2. **It does not integrate cleanly at this stage.** A correct Launcher side is not a prefs tweak: it needs a new sync category in the Launcher's `SyncCategory` table (a `shared.*` settings category), privacy-filter acceptance for it in the merge path (sync-protocol §7), publish plumbing on `updateSearchProvider`, and consume plumbing in the sync apply path with explicit-choice tracking (local key `searchProviderV58` present ⇒ explicit; sibling value applied as the effective default WITHOUT being written as an explicit choice). That is surgery on the settled, device-confirmed sync stack — the fleet's most sensitive machinery — inside a build whose primary verdict (§73) is a capsule motion claim that must stay attributable. The consolidation rule exists to avoid sequential builds, not to couple unrelated verdicts; its own escape hatch covers exactly this case.
3. **Nothing is lost by the queue.** The Browser side cannot complete its half until its definition lands either; the pair lands coherently in the next Launcher build against the landed protocol.

**The design the next build starts from (decided here, so it does not need re-deciding):** category under `shared.*` per the Browser's landed definition, adopted VERBATIM (key, record id, field names) from sync-protocol.md once the Browser section lands — HQ/Browser to land it there, not in either app's code alone. Launcher consume rule: effective provider = explicit local choice if `searchProviderV58` is present in prefs, else the newest sibling-published value, else "google". Launcher publish rule: `updateSearchProvider` (the explicit-choice write) also publishes the shared record; adopting a sibling default never writes `searchProviderV58`. Executing tests queued with it, per the addendum: explicit choice never overwritten by a sibling publish; no-choice adopts the sibling default; an explicit Launcher choice publishes the exact shared key/value the Browser section reads.

---

## v213 Addendum T — new page on empty-space pull (book mode) / won't-fit (all orientations and styles) (ESCAPE HATCH INVOKED — not integrated; queued for the next Launcher build)

Fold offered under the consolidation rule (Barney via Dept: Browser, 26 Dec 17:01–17:02): in book mode, dragging/pulling an icon onto empty space opens a new page for it, matching the widgets' existing behaviour; and (amendment, superseding the original scope) the won't-fit → new-page rule applies in EVERY orientation and layout style, while the empty-space pull stays book-mode-only. This implements Barney's standing layout rule (20 Dec 2026): layouts inherit icons/widgets placed as close as possible to the original, adding a new page if they do not fit.

**Decision: the escape hatch is invoked, explicitly — this section is NOT in the v213 code, and the behaviour stays queued for the next Launcher build, as its own section.** Reasons:

1. **It lives in the home drag/layout engine** (`MainActivity.kt`'s icon drag/drop placement and page-overflow logic) — the home surface family this build is under a standing order not to disturb (the home capsule is the gold standard and is byte-identical in v213; home layout regressions are this project's historically most expensive class). Folding a drag-behaviour change into the same artefact as the standing-window verdict would make any home-side regression in Barney's §73 session unattributable between the two changes — the exact failure the consolidation rule's "separately-reported sections with their own tests" mitigates but cannot eliminate when both changes ship in one binary to one device session.
2. **The amendment widened it mid-flight** (won't-fit universal across orientations/styles, not book-mode-only). A universal won't-fit rule touches the placement logic for cover/inner × portrait/landscape × every layout style — a broader change than the one originally offered, identified AFTER the v213 code was complete and its rebuild under way. Folding it would have meant new layout code + a fresh full rebuild + suite cycle against an untested cross-product of orientations, for a behaviour with no device verdict yet anywhere.
3. **The route is named, per the addendum:** next Launcher build, its own section, matching the widgets' existing new-page behaviour rather than inventing a parallel one, with the executing tests the amendment specifies: drop on empty space in book mode → new page created with the icon on it; icon does not fit the existing page → new page, exercised across orientations/styles (not book mode only); a drop that fits behaves exactly as today (non-regression). HQ to confirm this route to Dept: Boo(k) Launcher from this section.

---

# Boo(k) Launcher handover - v212 (0.212.0 / 218)

## v212 — C2: present-before-remove rebuild for the Expanded→Mini landing (the vanish is a platform presentation of the in-place resize; the in-place premise has had its device trial)

**Conviction.** v211's C1 is log-proven LIVE and its premise is falsified on device. The 14:15:15 / 14:16:13 / 14:16:15 landing lines read `execute via=landing` → `apply via=landing 1248x1972@0,0 -> 325x194@0,132` — the in-place apply, the exact Mini rect, no birth line; rail single-valued (123.68 / 113.12), target == applied, y = 132 constant. And the film of that same journey shows the squashed stack vanishing in ONE frame, ~45 frames of nothing, then the mini reappearing up-and-left and sliding right-and-down into place over ~50 frames. The side-jump trace (`audits/capsule-v211-sidejump-2026-12-26.md`) convicted by elimination: the vanish + gap + slide are the PLATFORM's presentation of the in-place full-screen→small resize on this Samsung — the platform frame-animates window resizes (this project's own v207 S1 finding), the presented object is a full-screen buffer whose only visible object is the pill, and under the resize remap the pill leaves the presented slice. The geometry layer was innocent in v210 AND v211; what differed was only which presentation artefact the chosen executor showed (v210 rebuild: vanish + drop; v211 in-place: vanish + longer gap + slide). The in-place premise has had its device trial on this journey and produced the worst film of the three executors. v212 does NOT build another in-place variant.

**C2 — present-before-remove rebuild (this build's fix).** The Expanded→Mini shrink (settle / landing / touch-end vias) routes to the REBUILD executor again — `capsuleGeometryNeedsRebuild` returns true for the kind change, exactly as pre-v211; the v211 carve-out is deleted and its falsification recorded in the function's KDoc. What is new is the removal order inside `rebuildWindowForGeometry` for this journey only (`deferRemovalUntilPresented`): the new Mini window is born (at the edge-true rect, below), and the OLD sheet window is NOT disposed or removed in the birth beat. It stays up, still presenting the landed pill, until the new window's presented signal arrives; only then are the old view + touch view disposed and removed (`completePendingRemoval`). The deferral decision is a pure core, `CapsulePresentBeforeRemove` (arm / onPresented / flush — the removal issues only after the signal, never before, exactly once), executed by V212Test. Safety: every geometry entry point flushes a pending removal first (`executeGeometry`, `rebuildWindows`, `onDestroy`), and a stale arm is flushed before a new one — the old window can never outlive the next geometry beat. Settle ownership and the landing gate are untouched; same-kind settle rebuilds keep the immediate-removal executor; no other journey changes.

**"Presented" — the definition, and its limit.** The signal is: the new window's minimised branch has been LAID OUT (the branch Box's `onGloballyPositioned` fires with a non-empty size, in the window's own first composition) AND one frame beat has run on that window afterwards (`View.postOnAnimation`, the v203 idiom) — at which point the host issues the deferred removal. Stated limit, honestly: this is the closest honest signal the tree offers. `postOnAnimation` proves a frame traversal ran on that window after the branch laid out; it is NOT a SurfaceFlinger commit receipt — no API in the tree proves the frame reached the screen. If the platform still withholds the new window's first presented frame beyond that beat, a residual gap of a frame or two is possible in principle; the film (§72) is the judge.

**KNOWN OPEN RISK (stated, not hidden): C2 does not kill the re-birth's drop-in.** The v210 film's landed pill appeared slightly high and dropped/settled into place over ~5 frames; the collapse trace attributed that to the re-birth itself (a new composition's first frames), and C2 changes WHEN the old window leaves, not how the new window is born. If the drop returns in the §72 film, the C1-vs-C2 choice is Barney's, on films: v211 (in-place: vanish + gap + slide) vs v212 (rebuild: no vanish/gap, possible drop-in).

**(a) Edge-true Mini geometry (companion; retires the params defect, claims nothing about the vanish/slide).** The v211 log proved the GRAVITY branch fires at landing (`@0,132 gravity 53` — the dock-edge latch is not in force at the landing shrink on device), and the tree's own v151 record says Samsung's gravity inset is width-dependent, so a gravity-placed shrink's rest position need not equal its landed position. For this journey only, `executeGeometry` now measures the OUTGOING sheet window in the landing beat (`getLocationOnScreen` + width — the reading v183 trusted) and the C2 birth consumes that measured edge through `exactRectParams`' new pinned-edge input, which takes precedence over the latch: the Mini is placed by EXPLICIT X (`capsuleExplicitXPx`, gravity TOP|LEFT), its right edge on the sheet's measured right edge, whatever the Mini's width. The derivation is a pure function of the sheet rect, executed by V212Test against synthetic sheet rects (right-edge preservation across Mini widths 200–720, right and left docks, offset sheets).

**Witness line.** New DiagLog line, emitted at every geometry apply (both executors) and at the minimised branch's layout (the branch Box now carries an `onGloballyPositioned` witness in the overlay only; home passes no consumer and is byte-identical):

```
capsule-witness at=<trigger> content=<W>x<H>@<X>,<Y>|absent window=<W>x<H>@<X>,<Y> sheet=<true|false> state=none|shown=<bool>,morph=<expanded|minimised>,landed=<bool>,layer=<bool>,appear=<bool>
```

`content` is the minimised branch's ON-SCREEN rect (branch position-in-window + the reporting window's `getLocationOnScreen` + branch size); `window` is the reporting window's own frame rect; `state` is the surface's presentation state at that beat (capsuleShown, morph target/landed/layerEngaged, appear-armed). Reading it, per the trace: a vanish reads as window present + `content=absent`; a slide as the content rect moving while the window frame is static; a params step as the content offset constant inside a moved frame. The formatter is pure (`capsuleContentWitnessDiagLine`) and executed byte-for-byte by V212Test.

**Expected log signature of a correct C2 landing:** `execute via=landing` → `birth via=geometry` (new window at the Mini rect; the apply/witness lines carry gravity 51 with the edge-true explicit X, not gravity 53) → `capsule-witness at=branch` from the NEW window with a PRESENT content rect → `capsule-witness at=presented` (the old window's removal) — the content rect continuous across the beat, never `absent` between the squash and the landed pill.

**Tests.** Full suite (manual JUnitCore, the standing harness): **805 run / 12 failures** — the v211 baseline (793 run / 12 failures, re-measured name-for-name on the untouched v211 tree before editing) plus V212Test's 12 new cases, with the failure set IDENTICAL to the baseline, name for name: LogicTest noUntranslatedTrKeysV60, V136ExportTest sourceScanFindsNoUnclassifiedPrefKey, V160Test pairedDeviceLastVerifiedRoundTrip, V163Test visualWindowNeverTouchable, V164Test dotsWindowed + thresholdAndVersion, V166Test capsuleFullyOpaque, V168Test solidOpaqueEveryTheme, V170Test solidArgbEveryTheme, V177Test versionIs183, V178Test versionIs184, V179Test versionIs185. **Zero new failures.** V212Test (12 cases): the routing table executed (Expanded→Mini × {settle, landing, touch-end} → rebuild true again; refresh → false; same-kind settle rebuilds → true; replying/Hidden/raise/rebuild → false); the applier journey executed in both release orders with the routing asserted ON the shrink command (== rebuild); the CapsulePresentBeforeRemove core executed (no arm → nothing issues; arm → presented issues exactly once, later flush/signal no-ops; arm → flush issues exactly once, later signal no-op; re-arm starts a fresh cycle); the (a) edge derivation executed over synthetic sheet rects (right dock: sheet 0/1080 → edge 1080 preserved at Mini widths 200/282/325/400/720; offset sheet 100/900 → edge 1000 preserved; left dock: edge 36 placed exactly at every width); the witness formatter executed byte-for-byte (present-rect and absent/none lines); two LABELLED structural pins (the deferral arm/stash/deferred-return ordering in rebuildWindowForGeometry; the witness function's identity check + postOnAnimation + core call; the measured-edge arming in executeGeometry and its precedence read in exactRectParams) — labelled pins because the host is a Service and the branch a composable and neither executes in this harness (the v208–v211 precedent). PIN MAINTENANCE, disclosed: V211Test's three routing assertions and both journey routing assertions flipped back to the rebuild values, each with the v212 supersession recorded inline and a supersession paragraph in the file header; V207Test's rebuildDecisionSettleAndLandingRebuild (three assertions) and executorRoutingOverAFullCycle ("landing:rebuild") flipped back likewise. One pin of my own needed a correction during the build: V212Test's presented-signal pin first asserted the joined literal `presentBeforeRemove.onPresented()`, which the source line-breaks — the pin now checks the two tokens; the wiring itself was never in doubt.

**Artefacts.** vc218 / 0.212.0 (aapt-verified on the APK). Pinned cert `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc` verified on BOTH artefacts (apksigner on the APK, keytool on the AAB). Install-over v211. APK `out/book-launcher-v212.apk` — 6,816,345 B, SHA-256 `505ee2a48d33568bdcf5653dc7ebefceecdeda9b092d9d8e536859968c59bfd4`. AAB `out/book-launcher-v212.aab` — 6,857,371 B, SHA-256 `708bcae6d9563cb6667ac22206f01a67cb2ed9df7f073cf7533668ede4a392e2`. **DEVICE-UNPROVEN — §72 of the morning test plan is the acceptance pass. NOT pushed to Play.**

---

# Boo(k) Launcher handover - v211 (0.211.0 / 217)

THE COLLAPSE FIX (C1 ONLY). Barney's
slowed v210 clip (26 Dec 13:36, HQ
frame-measured at 60fps) filmed the
overlay COLLAPSE — the expanded stack
over Amazon — and his re-attribution
(13:40) named it the defect: the v210
tap/expansion was fine; the "jump" he
had been reporting IS this journey.
The clip: the stack squashes smoothly
for ~43 frames — then in ONE frame the
entire squashed stack vanishes (24,807
changed px, exactly the stack's
footprint), the capsule is absent ~3-4
frames, and the mini re-appears ABOVE
its rest place and drops/settles into
it over ~5 frames, coming to rest with
icons + counts + a bare "+5". Home's
retract squashes the card into the pill
in place — no vanish, no re-birth, no
drop. The trace (audits/capsule-
collapse-vanish-2026-12-26.md) convicted
the executor, not the motion, and this
build is its Q6 scope verbatim: C1 only.
F2 (the expansion-side fusion from the
presentation trace) is EXPLICITLY
EXCLUDED — the trace's Q4 shows the two
paths share no function, beat or state,
and Barney cleared the expansion. C2
(present-before-remove rebuild) is the
trace's RESERVE fallback and is NOT
built; it ships only if C1 smears on
device. Commits: the C1 code/tests
commit, the version/changelog commit,
this HANDOVER.

## THE CONVICTION (one paragraph)

The overlay collapse runs the shared
retract squash inside the full-screen
sheet window — the same motion home
runs — and the applier holds the shrink
until the Morph settle is in AND the
landing gate completes (the minimised
branch laid out in the sheet, a frame
presented). At that beat, executeGeometry
routed the shrink through the v207
REBUILD executor: buildWindow births a
new window at the exact Mini rect and
wm.removeView(old) kills the sheet — the
only surface presenting pixels — in the
same host beat, before the new window
has presented a single frame. The
vanish is the removeView; the absent
frames are the fresh composition's
first-frame latency; the drop-in is a
first-frames property of the re-birth
(both in-composition candidates —
appear replay, raised birth anchor —
refuted in code; home never re-births
and has no drop). The kind path never
passes through Hidden; the presentation
passes through nothing, which is worse.

## SECTION C1 — The shrink executes
## in place

capsuleGeometryNeedsRebuild
(MotionEngine.kt): the settle-class
vias (settle / landing / touch-end) now
return FALSE for the Expanded -> Mini
kind change, so executeGeometry falls
through to syncWindowParams with the
exact Mini rect on the SURVIVING sheet
window. The composition that ran the
squash — whose minimised branch has
already landed at the pill's bounds —
simply becomes the Mini window's
content: no birth, no removal, no gap,
nothing for a drop to attach to.
Settle ownership and the landing gate
are UNTOUCHED — the shrink still waits
for morph + landing; only its executor
changes. Why in-place is safe here when
v207 S1 convicted in-place geometry
changes as platform-frame-animated
slides: the convicted cases moved the
pill's own rect; here the pill's screen
rect is INVARIANT across the resize by
the v199 A design (in the sheet it sits
on the anchor line — padding = anchor,
window y = 0; at the Mini rect, padding
= slack, window y = anchor - slack), so
the resize discards only transparent
area around an unmoving pill. The
residual risk — the platform smearing
the old buffer for a frame during the
resize — is named in the trace,
device-judged in §71, and is the
trigger for C2 if it appears. BLAST
RADIUS: same-kind settle rebuilds
(anchor steps, miniW steps at Mini, the
Pancake settle) KEEP the rebuild
executor — the carve-out matches the
Expanded -> Mini kind change only, and
every other routing in the table is
exactly v210's (refresh kind changes,
replying, Hidden, raise/rebuild all
unchanged; the reverse kind change on
a settle beat still returns true). The
applier, the gate, the morph, the
squash, the landing spec, the sheet and
home are untouched. Diff surface: the
one branch in capsuleGeometryNeedsRebuild
plus its KDoc bullet.

VERDICT: shipped. The routing table and
the journey are pinned by execution
(below); the presented frame stream is
device-judged (§71), as motion always
is here.

## TESTS (executing rule)

V211Test (NEW, 6 cases, all passing)
executes the pure routing function
across its table: (Expanded -> Mini x
{settle, landing, touch-end}) -> false
post-fix (all three returned true
pre-v211 — the rebuild routing itself);
(Expanded -> Mini x refresh) -> false
unchanged; same-kind settle rebuilds
-> true preserved (Mini anchor step via
settle, Mini miniW step via landing,
Pancake anchor step via settle and via
touch-end); the reverse kind change
(Mini -> Expanded via settle) -> true
unchanged (the carve-out is
one-directional); replying -> false and
Hidden -> false unchanged; raise /
rebuild -> false. The applier journey
is executed V205Test-style: grow in the
flip beat, the shrink held through the
wrong settle (Squash) and the Morph
settle alone, the landing frame
releasing EXACTLY ONE command — with
the executor-routing assertion ON that
command (capsuleGeometryNeedsRebuild
(grown, cmd.key, cmd.via) == false);
and the presented-first variant, where
the Morph settle releases the shrink
via=settle, carries the same assertion.
PIN MAINTENANCE, disclosed: V207Test's
rebuildDecisionSettleAndLandingRebuild
flips its three Expanded -> Mini
assertions to the post-C1 values (the
same-kind settle assertion is
unmodified) and executorRoutingOverA
FullCycle's expectation becomes
"landing:in-place" — the property those
pins guarded (the routing table) is the
thing C1 deliberately changes; both
spots record the supersession inline.
No other existing test was touched.

## EXPECTED LOG SIGNATURE (fixed
## collapse)

The via=landing (or via=settle) execute
line for Expanded -> Mini is followed
by ONE in-place apply line
(overlayGeometryDiagLine via
syncWindowParams) showing the sheet
dims -> the exact Mini rect in one
application; NO birth line via=geometry
(overlayGeometryBirthDiagLine) anywhere
on the journey; rail/plan lines
continuous; target == applied at Mini
with no window event between the
landing and rest. A post-fix birth line
via=geometry on this journey means C1
did not take effect — checkable from
the log alone, before any clip (§71).

## Gates

- Full suite (manual JUnitCore — the
  Gradle test executor NPEs in this
  environment, the standing practice):
  793 run / 12 failures. Count
  reconciles: 787 (v210 tree, re-measured
  on this harness pre-build, name-for-
  name the v210 baseline set) + 6 new
  V211Test cases = 793. ZERO new
  failures, ZERO regressions: the 12
  names are exactly the baseline set —
  LogicTest noUntranslatedTrKeysV60,
  V136ExportTest sourceScanFindsNo
  UnclassifiedPrefKey, V160Test
  pairedDeviceLastVerifiedRoundTrip,
  V163Test visualWindowNeverTouchable,
  V164Test dotsWindowed +
  thresholdAndVersion, V166Test
  capsuleFullyOpaque, V168Test
  solidOpaqueEveryTheme, V170Test
  solidArgbEveryTheme, V177Test
  versionIs183, V178Test versionIs184,
  V179Test versionIs185.
- Cert verified on BOTH shipped
  artefacts: b0421d87…25abc (apksigner on
  the APK, keytool on the AAB),
  identical to v210; aapt badging
  confirms versionCode 217 / 0.211.0;
  direct install-over v210. The shipped
  AAB is the bundleRelease artefact
  (pinned key), per the v209/v210
  practice; the bundlePlayRelease
  artefact (upload key 7E04…7C1E, for
  Play) was also built and sits in
  app/build/outputs/bundle/playRelease/.
- APK: book-launcher-v211.apk, 6,799,961 B,
  SHA-256 d17eda52…4176d0.
  AAB: book-launcher-v211.aab, 6,851,434 B,
  SHA-256 48d381ce…40f437.
  (~/workspace/fold-duo-launcher/out/)
- Release built with the lint-vital
  exclusions (-x lintVitalAnalyzeRelease
  -x lintVitalReportRelease -x
  lintVitalRelease), following the
  standing practice: the lint analyser
  itself crashes on this toolchain (AGP
  8.7.3 lint vs the Kotlin 2.2.20
  analysis API); lint vital does not
  alter artefact content. Recorded here
  the same way.
- Not pushed to Play. DEVICE-UNPROVEN —
  §71 is the acceptance pass.

---

# Boo(k) Launcher handover - v210 (0.210.0 / 216)

THE TAP-TIME STEP FIX + ADDENDUM A (the
pill body takes the tap). Barney's device
verdict on v209 (26 Dec 11:10, §65): "Still
see a jump" — §65 FAILED on motion, no Play
push. His cut clip of the exact tap moment
(11:11, HQ-measured at 30fps with pixel
diffs) isolated it: frames static until
the touch ripple lands, the pill's OUTER
box identical in every frame (x 781-1062,
y 144-243, 282x100), the window never
moves — and in ONE frame (~67ms after the
press) nearly the whole pill INTERIOR
re-lays out: icons re-space across the
pill, the "+5" gains a filled grey disc.
The sheet expansion is not even in the
cut. The trace (audits/capsule-v209-jump-
2026-12-26.md) convicted it in code,
without the log: v209 unified the mini's
WIDTH onto the host's published plan but
deliberately left the branch deriving
WHAT it renders (shown pair + counts via
capsuleCanonicalOrder over selectedKey /
lastLiveKey / lastNormalKey, MainActivity
mini branch) LIVE from IslandState — and
the tap itself writes exactly those keys
(tapMinimised, Island.kt:3507-3531), with
ZERO beats of latency, while the morph
starts only after the asynchronous host
beat (onChanged -> scope.launch ->
refresh -> applyTarget -> recomposition
-> LaunchedEffect -> morphTarget). At
least one presented frame therefore shows
the at-rest mini wearing the post-tap
arrangement before the morph's first
frame exists. Home is immune: it reads
mode==Expanded in composition, so the
writes and the expanded flag land in ONE
recomposition and the new arrangement's
first drawn frame is the morph's first
frame. A latency/consumption-timing
fault, NOT a driver fault — the morph
driver, specs and home are untouched.
Sections S1-S3 ship TOGETHER (the trace
is explicit: patching only the tap beat
leaves the Q3 republication armed behind
it), plus Addendum A folded in under the
build-consolidation rule with its own
section and verdict below. Commits: the
S1-S3 + Addendum A code/tests commit, the
version/changelog commit, this HANDOVER.

## SECTION S1 — Publish the content with
## the geometry

CapsuleMiniPlan (Island.kt) gains
shownKeys: the shown events' keys, in
render order, derived from the same
snapshot the width already comes from.
The host's derivation is extracted as the
pure capsuleMiniPlanForEvents(events,
selectedKey, lastLiveKey, lastNormalKey,
fontScale, screenWidthDp) — canonical
order, shown pair, exact badge counts
(miniShownBadgeCounts), timer text, shown
keys, wrapping capsuleMiniPlanFor as
before — and IslandOverlay.deriveMiniPlan
now only reads live state into its
arguments and delegates. The publication
becomes the pure core
CapsuleMiniPlanPublication (Island.kt):
publish()
per applyTarget beat; current() derives +
publishes only when no beat has published
yet (the first-birth shape, unchanged);
the bare publishedMiniPlan field is
DELETED and publishMiniPlan() /
currentMiniPlan() delegate to the core,
so the executing tests drive the host's
own publish/consume timing. The overlay
mini branch (SideIsland) renders WHAT
from the consumed plan exactly as it
already renders HOW WIDE: the plan's
keys resolve against the live event list
(so the rendered objects — icons, the
call timer — stay current; only the
SELECTION and the counts are the plan's),
and SharedMiniBubble receives branchShown
/ branchTotal / branchCounts. Fallback,
recorded plainly: when a plan's keys no
longer resolve (its events were dismissed
inside the beat), that frame renders the
live derivation and the next beat
republishes — the tap contract is not
affected (a dismissal is traffic, and
the events it would render are gone).
Republication happens only in refresh
beats — the same beat that flips
overlayTarget — restoring home's fusion.
At-rest traffic still updates the mini in
its own refresh beat exactly as today
(guarded by the executing test (c)
below): the change is WHEN tap-caused
writes become visible, not WHETHER
traffic updates. Home passes no plan;
its path is not touched and stays
byte-identical in effect (pinned).

VERDICT: shipped. The consumed content
can no longer move between beats — test
(a) executes the convicted invariant
against the host's own publication core.

## SECTION S2 — Latch at morph start

NEW pure CapsuleMiniOutgoingLatch
(Island.kt). SideIsland remembers one
instance and drives it from the morph
transition's own edges (LaunchedEffect
on morphTransition.targetState /
isRunning, fed only when a host plan is
present — overlay-only in effect); the
branch consumes consumedMiniPlan =
latch.consumed(hostMiniPlan) for its
layout, wide judgement and content.
Policy (the core owns it): running +
target-expanded holds the FIRST plan
captured for the flight (repeated
in-flight calls never replace it); any
other state — settle, or a mid-flight
flip back to minimised (the mini becomes
the incoming branch and must converge on
the current plan) — releases. A
mid-morph republication therefore cannot
re-render or re-measure the outgoing
branch (the SizeTransform's initial-size
content), closing the trace's Q3 hazard
(v209's absorb stopped the WINDOW
reacting; the publication and the branch
were never gated). The latch releases at
morph settle; the settled state consumes
the then-current plan. The incoming
(expanded) branch still renders live
state, as it should. The morph driver,
its specs and the home path are
untouched.

VERDICT: shipped. Test (b) executes the
mid-flight republication against the
latch core the composition delegates to.

## SECTION S3 — Witness completeness

overlayMiniWidthDerivationDiagLine
(DiagLog.kt) gains keys=[...] — the
plan's shown keys beside the existing
shown/total and badge counts — closing
the "which app" naming gap both the
v208 and v209 traces hit. In
executeGeometry the line now ALSO fires
on a content-only step: an execute whose
published plan's shownKeys differ from
the keys the last derive line carried
(tracked in the host's lastDeriveWitness
Keys field) leaves the same line even
when miniW did not move — the same-width
swap the v209 trace §5 named. Logging
only; the geometry path is untouched.
HONEST LIMIT, unchanged from v209:
absorbed steps that execute nothing
still log nothing — the witness rides
executes, by design, and their absence
at Pancake/Expanded/Hidden remains the
S2b signal. Overlay-only, read from the
published plan only; the builder is
executed by the S3 test.

VERDICT: shipped.

## ADDENDUM A — The pill body takes the
## tap (separate verdict)

Barney, 26 Dec 11:23: taps on the
minimised pill register only exactly on
the icons. Trace audits/capsule-mini-
touchregion-2026-12-26.md CONVICTED:
SharedMiniBubble's black surface had NO
tap handler at all — the only targets
were the per-event icon rows (~26x26dp
each); the padding bands, the inter-icon
gaps and the "+N" overflow text (a bare
Text) were dead — ~33% of Barney's
current pill (2 shown, one badge, "+5")
live, identically on home and overlay
(the same shared component). The overlay
window was REFUTED as a constraint
(exact-rect touchable since v203); the
pancake was REFUTED as sharing the flaw
(its whole strip is one live target).
INTEGRATED CLEANLY at this build's stage
— it touches only SharedMiniBubble's
surface modifier, no S1-S3 code.
Fix, per the trace §5 S1: a container-
level combinedClickable on the bubble
surface (MainActivity.kt, after
capsuleSwipe in the same modifier chain)
with onClick = IslandState.tapMinimised
(first.key) — the displayed event's key,
the same key capsuleSwipe already uses
as its eventKey. NO container long-press:
long-press keeps its per-event dismiss
meaning on the rows. Per-icon meanings
are preserved by nested-clickable hit
order: a tap on an icon row still hits
that row's own handler (expand selecting
that event; long-press dismisses it);
the container catches only what no child
claimed. The pairing with capsuleSwipe
is the rows' own pairing one level up
(the swipe detector consumes nothing
before a swipe fires; drag slop cancels
clickables) — swipe-to-pancake
untouched. No visual layout, geometry,
plan or morph code changes. A11Y,
flagged per the trace's guidance: the
container carries NO role and NO label
of its own, and the rows' labelled
buttons are untouched — it is a touch
target, not a competing TalkBack stop;
its plain onClick semantics carries no
description. If the device a11y pass
shows a competing stop, the named
follow-up is a pointerInput tap detector
instead — not needed for the touch fix
itself. Tests: a LABELLED structural pin
in V210Test (pinPillBodyTapTarget — the
surface segment carries the container
clickable with first.key and no
onLongClick); hit coverage is composable
wiring and cannot execute in this
harness (the standing precedent).
tapMinimised itself is already covered
by V105CapsuleTest / V202ItemTTest and
is not duplicated. Device acceptance is
folded into §69 as its own line.

VERDICT (Addendum A): shipped; pin
green; device-unproven like the rest of
this build — §69 carries its acceptance.

## Tests — honest labelling

V210Test: 10 cases, all passing.
EXECUTING (the pure cores the host and
branch actually delegate to):
planCarriesShownContent (the trace's tap
fixture as a pure derivation — 2x app A
+ 1x app B; pre-tap selection derives
shownKeys [a1,b1] / badges [2,1]; the
tap-style write derives [b1,a1] / [1,2],
the pair-swap step itself; snapshot
agreement with capsuleMiniPlanFor; the
empty-events intent plan carries no
keys); (a) tapWriteBetweenBeatsDoesNot
StepContent — publish the pre-tap plan,
land the tap's writes between beats,
consumed content does NOT move (current
with a throwing derive proves no
re-derivation over a publication) until
the refresh beat republishes, when it
moves whole — the exact invariant v209
violated; (c) trafficRepublicationStill
Updates — a third A notification updates
the consumed counts in its own beat, not
before (the over-freezing guard);
publicationFirstBirthDerivesOnce;
(b) midMorphRepublicationCannotRebase
Outgoing + latchReleaseEdges — the
flight's first capture holds against a
mid-flight republication and a repeated
in-flight call, settle releases and the
settled state consumes the then-current
plan, a mid-flight flip to minimised
releases, a born-expanded composition
never latches; derivationWitnessNames
ShownKeys (S3's builder, executed).
STRUCTURAL PINS, LABELLED AS PINS (the
host is a Service and the branch a
composable — neither executes in this
harness, the v208/v209 precedent):
pinHostDerivesAndDelegates (deriveMini
Plan IS capsuleMiniPlanForEvents;
publish/current delegate to the
publication core; the bare field is
gone), pinBranchConsumesLatchedPlan
Content (the latch is fed from the
transition's edges, consumed(it) is
read, the bubble renders branchShown /
branchCounts; home's LauncherCapsule
passes no plan), pinPillBodyTapTarget
(Addendum A, above). The wiring's
executing test is the device pass (§69).
PIN MAINTENANCE, disclosed: two V209Test
pin literals follow the branch's
consumption point (hostMiniPlan?.layout
/ hostMiniPlan?.bubbleWidthDp ->
consumedMiniPlan?... in pinHomePassesNo
Plan) — the property they guard (the
branch consumes the plan when present)
is unchanged, and V209Test's S3 witness
assertions pass unmodified (the keys
segment is additive). No other existing
test was touched.

## Gates

- Full suite (manual JUnitCore): 787 run
  / 12 failures. Count reconciles: 777
  (v209 tree, re-measured on this harness
  before any v210 edit) + 10 new V210Test
  cases = 787. ZERO new failures, ZERO
  regressions: the 12 names are exactly
  the baseline set re-measured pre-build
  — LogicTest noUntranslatedTrKeysV60,
  V136ExportTest sourceScanFindsNo
  UnclassifiedPrefKey, V160Test
  pairedDeviceLastVerifiedRoundTrip,
  V163Test visualWindowNeverTouchable,
  V164Test dotsWindowed +
  thresholdAndVersion, V166Test
  capsuleFullyOpaque, V168Test
  solidOpaqueEveryTheme, V170Test
  solidArgbEveryTheme, V177Test
  versionIs183, V178Test versionIs184,
  V179Test versionIs185. BASELINE NOTE,
  stated plainly: the v209 HANDOVER
  recorded 777/11 because in that run
  V160Test pairedDeviceLastVerifiedRound
  Trip PASSED (its HANDOVER documents the
  classpath artefact — the local-maven
  org.json jar resolving ahead of the
  android.jar stub). On this harness,
  pre-build and post-build runs agree at
  12 with V160 failing its documented
  artefact way; the v210 diff touches no
  sync/crypto code, and no baseline name
  changed in either direction versus the
  pre-build re-measurement.
- Cert verified on BOTH shipped
  artefacts: b0421d87…25abc (apksigner on
  the APK, keytool on the AAB), identical
  to v209; aapt badging confirms
  versionCode 216 / 0.210.0; direct
  install-over v209.
- APK: book-launcher-v210.apk, 6,799,961 B,
  SHA-256 df6c4eeb…47ba8.
  AAB: book-launcher-v210.aab, 6,850,097 B,
  SHA-256 2c50bb4a…52506.
  (~/workspace/fold-duo-launcher/out/)
- Release built with the lint-vital
  exclusions (-x lintVitalAnalyzeRelease
  -x lintVitalReportRelease -x
  lintVitalRelease), following the
  v207/v208/v209 practice: the lint
  analyser itself crashes on this
  toolchain (AGP 8.7.3 lint vs the Kotlin
  2.2.20 analysis API); lint vital does
  not alter artefact content. Recorded
  here the same way.
- Not pushed to Play. DEVICE-UNPROVEN —
  §69 is the acceptance pass.

---

# Boo(k) Launcher handover - v209 (0.209.0 / 215)

THE EXPANSION JUMP FIX. Barney's device
verdict on v208 (26 Dec 06:52, §63): the
slide is gone, "still has that jump" — one
frame shows the expanded stack at a wider,
right-shifted geometry, the next frame
(~200ms later) shows it settled. The trace
(audits/capsule-expand-jump-2026-12-26.md)
exonerated the window side twice — in code
(the flip beat applies the sheet in one
in-place step, before any expanded frame
can compose) and in the §63 paste (target
== applied throughout, no birth inside the
flip beat) — and convicted the minimised
width: miniW was derived independently at
multiple call sites from live state, the
morph measures its start size from the
composition's OWN re-derivation, and the
value was unstable at the source. A shown
app's notification count crossing 1<->2
toggles its count badge in the width
maths, worth exactly 10.56dp at fontScale
1.08 — the exact delta in the log (113.12
<-> 123.68, decomposed to the digit in
trace §2.2). When the composition's
derivation landed on the other stable
value, the reveal started 10.56dp too
narrow with its clip's left edge displaced
right, and the tween corrected: the jump.
The same unstable source produced the
at-rest symptom (miniW flips executing
rebuild births of the Pancake window,
whose width is a fixed 36dp that never
reads miniW) and armed hazard S-H (a
mid-episode miniW execute re-birthing the
sheet). Four sections, S1–S4 = the trace's
§6 scope. HOME IS FROZEN: S1 adds an
optional input home does not pass; home's
in-composition derivation, squash and
morph are untouched. The gold squash/morph
specs, the applier beats and the taskbar
window are untouched. Commits: f9611c3
(S1–S4), 09f827d (version / changelog),
this HANDOVER.

## SECTION S1 — One derivation, one owner

NEW pure CapsuleMiniPlan (Island.kt): one
derivation's whole output — the
MiniCapsuleLayout (container width +
showOverflow/showBadges), the bubble width
judged with the layout's own drop
decisions, and the derivation's inputs
recorded for the S3 witness. NEW pure
capsuleMiniPlanFor(snapshot) computes it,
wrapping the settled miniCapsuleLayout /
miniBubbleWidthDp maths rather than
forking it. The host's deriveMiniPlan()
reads live state into the snapshot ONCE —
canonical order, the shown pair, exact
badge counts (miniShownBadgeCounts), the
live timer text, the service
configuration's fontScale, the
actualSurfaceDp cap — closing the trace's
two latent divergences (the composition's
LocalDensity fontScale and physical-surface
cap) by construction. publishMiniPlan()
stores the plan in the publishedMiniPlan
field; geometryKey calls it once per
applyTarget beat, before the applier sees
the latch. Every overlay consumer reads
the publication: the latch (geometryKey),
exactRectParams, applyCapsuleExclusion,
and the composition — CapsuleSurface /
CapsuleRoot / SideIsland gain the optional
hostMiniPlan parameter (default null; home
passes nothing) and SideIsland's mini
branch takes railDp, the drop decisions
and the wide-judging bubble width from
the plan when present, deriving only WHAT
it renders (shown events / counts) live.
The bare-width miniContainerDp() is
DELETED; its four call sites converted.
One build-time note: the CapsuleRoot ->
SideIsland call passes hostMiniPlan BEFORE
stackTopDp so the v203 pin text
("stackTopDp = stackTopDp)") survives —
named-argument order is not behaviour,
and the pin's intent (the host pair passed
straight through) is unchanged.

VERDICT: shipped. At the flip, the morph's
start size and the window's latch are the
same number because they are the same
object.

## SECTION S2 — Stability + absorb

MotionEngine.kt. NEW pure predicates:
capsuleMiniWidthOnlyDiff (only miniW
differs), capsuleStabilityClassDiff (the
v207 scalar class OR miniW-only; a change
in both is in neither — a real event),
capsuleKindConsumesMiniWidth (Mini only —
capsuleExactWindowDimsDp reads miniWidthDp
for Mini alone; Pancake is a fixed 36dp,
Expanded the expanded width, Hidden 1x1).

(a) STABILITY: the applier's counter and
its tryApply gate now key on the stability
class. A miniW-only step at Mini waits for
its second consecutive identical
derivation, exactly as a scalar step does;
the noteConfigurationChange bypass covers
it; kind changes in the same beat derive
fresh and are never delayed (the gate
stays in the same-kind branch, as v207's
did). ONE scoped exception, recorded at
the site: a miniW-only latch HELD by a
touch stream flushes at touch-end on one
sighting — the v205 contract ("the
current latch flushes as exactly one
command", pinned with a miniW-carrying
latch by V205Test's repost-storm case);
the gate governs derivations arriving in
their own beat, not the release of held
state. Scalar-only keeps the v207 gate at
every via, touch-end included.

(b) ABSORB: in onTarget, a miniW-only step
at a non-consuming kind (Pancake /
Expanded / Hidden) advances the applier's
applied latch with NO window operation.
Pre-v209 each at-rest badge flap rebuilt
the Pancake window with identical params
(the log's 06:52:15 / 06:53:43 / 06:54:03
births), and at Expanded it re-birthed the
sheet mid-episode (hazard S-H — closed:
no miniW step can birth the sheet now).
Absorb asks no stability first — the
two-sighting rule exists to protect
window operations, and where none can
result the latch simply tracks the
derivation; a kind change always derives
fresh, so an absorbed flap can never
reach a window. Absorb never fires under
a touch stream (the v205 flush owns held
latches). At Mini the width is real
geometry: no absorb — the stability class
governs it. The host's lastExecutedKey
deliberately does NOT advance on absorb
(no command executed); the next executed
command's delta line therefore reports
the width step it carries, which is the
accurate record.

VERDICT: shipped; applier beats otherwise
unchanged.

## SECTION S3 — The witnesses

NEW pure overlayMiniWidthDerivationDiagLine
(DiagLog.kt): executeGeometry writes it
beside the v208 execute line whenever an
executed command's miniW differs from the
last executed latch's — the plan's full
input set (shown/total, badge counts,
call/media, timer text, fontScale) plus
its outputs, so the next width step in a
log is attributable on its face (the v208
log recorded the widths but never their
inputs; the badge term was convicted by
arithmetic after the fact). NEW pure
capsuleMiniBranchRailDiagLine: SideIsland's
mini branch logs it at each morph
transition start (target flip) — the rail
the branch consumed beside the plan's
published width. It logs ONLY when a host
plan is present (overlay); home's
composition stays silent and unchanged.
Neither witness derives, decides, or rides
the geometry path.

VERDICT: shipped; instrumentation only,
no behaviour change in either line.

## SECTION S4 — Tests (V209Test, 16 cases)

EXECUTING (pure cores + the real applier):
- badgeArithmeticFixtures: the trace's
  two logged states as inputs (fontScale
  1.08, shown 2, total 3; badges [1,1] ->
  container 113.12 / bubble 101.12;
  [2,1] -> 123.68 / 111.68; delta exactly
  10.56) — the plan reproduces both logged
  widths to the digit.
- singleDerivationAgreement: the plan is
  a pure function of one snapshot (two
  calls agree); latch and branch
  projections are fields of the SAME
  returned object; the plan wraps
  miniCapsuleLayout / miniBubbleWidthDp
  rather than forking them; a badge flip
  between snapshots moves the plan whole
  (container and bubble together).
- Predicate shapes for all three S2
  predicates.
- Applier behaviour: A->B->A at Mini
  issues nothing and A->B->B exactly one
  command at the second B (this also pins
  Mini NON-ABSORB — an absorbed B could
  never issue); a kind change carrying a
  fresh width is never delayed by a
  pending width sighting; the config
  bypass covers miniW; absorb at Pancake /
  Expanded / Hidden issues nothing ever,
  with the latch's advance proven
  behaviourally (a scalar probe measured
  against the ABSORBED latch is held to
  its second sighting — against the old
  latch it would have issued at once);
  the retract after an absorb still waits
  for its settle; both touch-end
  carve-outs (miniW flushes whole, scalar
  keeps the v207 gate).
- Both S3 line builders execute (shapes +
  the agreement pair rendering).

STRUCTURAL PINS, LABELLED AS PINS in the
test file (the v208 precedent — the host
is a Service and the branch a composable;
neither can execute in this harness):
miniContainerDp is deleted; geometryKey
publishes; exactRectParams and
applyCapsuleExclusion read the
publication; the surface call passes the
one read as both width and plan; home's
LauncherCapsule passes no plan; the
branch consumes the plan when present.
The wiring's executing test is the device
pass (§65).

VERDICT: shipped; 16 cases, all passing.

## Gates

- Full suite (manual JUnitCore): 777 run
  / 11 failures. Count reconciles: 761
  (v208) + 16 new V209Test cases = 777.
  ZERO new failures: the 11 are the v208
  baseline set MINUS V160Test
  pairedDeviceLastVerifiedRoundTrip, which
  PASSES under this run's harness
  classpath (the local-maven org.json jar
  resolves ahead of the android.jar stub;
  the older HANDOVER record documents that
  baseline failure as itself a classpath
  artefact — "org.json Stub! from
  android.jar" — so the delta is the
  artefact resolving the other way, not a
  product change; the diff touches no
  sync/crypto code). The remaining 11,
  exactly the baseline names: LogicTest
  noUntranslatedTrKeysV60, V136ExportTest
  sourceScanFindsNoUnclassifiedPrefKey,
  V163Test visualWindowNeverTouchable,
  V164Test dotsWindowed +
  thresholdAndVersion, V166Test
  capsuleFullyOpaque, V168Test
  solidOpaqueEveryTheme, V170Test
  solidArgbEveryTheme, V177Test
  versionIs183, V178Test versionIs184,
  V179Test versionIs185. The suite was run
  against the final shipped tree (version
  bump included). One mid-build catch,
  recorded: the first run showed
  V203Test measuredPairSubstitutionIsDeleted
  failing because the new hostMiniPlan
  argument had displaced the pin's literal
  "stackTopDp = stackTopDp)" text at the
  CapsuleRoot -> SideIsland call; the
  argument order was restored (see S1) and
  the pin passes again.
- Cert verified on the shipped APK:
  b0421d87…25abc (apksigner), identical
  to v208; aapt badging confirms
  versionCode 215 / 0.209.0; direct
  install-over v208.
- APK: book-launcher-v209.apk, 6,799,961 B,
  SHA-256 05a61410…630819.
  AAB: book-launcher-v209.aab, 6,846,308 B,
  SHA-256 2781843c…f015173.
  (~/workspace/fold-duo-launcher/out/)
- Release built with the lint-vital
  exclusions (-x lintVitalAnalyzeRelease
  -x lintVitalReportRelease -x
  lintVitalRelease), following the
  v207/v208 practice: the lint analyser
  itself crashes on this toolchain (AGP
  8.7.3 lint vs the Kotlin 2.2.20 analysis
  API); lint vital does not alter artefact
  content. Recorded here the same way.
- Not pushed to Play. DEVICE-UNPROVEN —
  §65 is the acceptance pass.

---

# Boo(k) Launcher handover - v208 (0.208.0 / 214)

THE SLIDE-DOWN FIX. Barney's device verdict
on v207 (26 Dec 06:12): "It is much much
much better, the capsule now does not fly
but it still just very quickly slides down
from the top in place." Flying stays
device-confirmed FIXED — this build answers
only the residual. The trace
(audits/capsule-slide-down-2026-12-26.md)
convicted the platform's default window
ENTER ANIMATION (suspect 1): v207 S1 made
every settle/landing a window BIRTH, and
the capsule's birth params never set
windowAnimations, so each fresh window
played the default enter animation — on a
top-anchored (gravity TOP|dock-side) window
that presents as a quick slide DOWN, in
place, with no horizontal travel: Barney's
sentence word for word. Every app-side
motion at a settle birth is provably
suppressed (suppressAppear at rebuild
births; the squash/morph drivers have
already settled when the executor fires),
so the window's own animation was the only
channel left. S1 zeroes the field in the
two constructors every birth derives from;
S2 is the trace's suspect-2 settling
evidence, folded as instrumentation.
HOME IS FROZEN by construction — the home
capsule is a composable in the activity
window, no LayoutParams exist for it, and
this build touches no home code (pinned in
V208Test). The applier, the geometry
executors, the squash/morph specs and
syncWindowParams are untouched. Commits:
190add3 (S1+S2), eea807f (version /
changelog), this HANDOVER.

## SECTION S1 — windowAnimations = 0 in
## both birth params constructors

IslandOverlay.kt: exactRectParams and
sheetWindowParams now set
`windowAnimations = 0` inside their apply
blocks, with the lesson recorded at each
site (the v208 note in exactRectParams
names the trace, Barney's sentence and the
Taskbar's v106 record; the sheet's note
cross-references it). Every visual-window
birth — vias build / raise / rebuild /
geometry — funnels through buildWindow ->
visualWindowParams, which returns
sheetWindowParams (Expanded sheet) or
params derived from exactRectParams;
touchProxyParams also delegates to
exactRectParams, so the reply-span proxy
is covered by the same line. One rule: no
capsule-host window animates on
add/remove. The Taskbar pattern is
mirrored exactly (Taskbar.kt: `params
.windowAnimations = 0` under its v106
comment: "no window animation on
add/remove either, so the dock never
squashes or slides when the Library opens
beside it" — the same
TYPE_APPLICATION_OVERLAY window type,
device-proven). NOT touched, per trace
§1.7: syncWindowParams (a relayout never
consumes the field; adding it to the copy
list would be dead weight — pinned),
the applier, executeGeometry's branch
logic, rebuildWindowForGeometry, the
squash/morph specs.

VERDICT: code-complete; the feel is
device-unproven until §63. If the slide
vanishes with this change and nothing
else changed, suspect 1 is device-proven;
if it persists, the trace's named fallback
is the new-before-old overlap itself.

TESTS (honest shape, per trace §1.7): the
constructors are Android-framework
constructions on a Service and CANNOT
execute in this JVM harness — probed on
this build: a scratch test constructing a
real WindowManager.LayoutParams fails
with RuntimeException("Stub!") from
ViewGroup$LayoutParams.<init> in the stub
android.jar (the probe was deleted after
recording this). So S1 carries structural
pins, LABELLED AS PINS (the v207 S6
precedent), in V208Test: both constructor
bodies set the field; exactly two
`windowAnimations = 0` sites exist in the
host; syncWindowParams does not carry the
field; all four birth vias call
buildWindow, buildWindow births via
visualWindowParams + addView,
visualWindowParams reaches both
constructors, touchProxyParams delegates
to exactRectParams; Island.kt and
MainActivity.kt contain no
windowAnimations (home has no window to
animate). The executing test for S1 is
the §63 device pass.

## SECTION S2 — the execute line
## (INSTRUMENTATION ONLY)

NEW pure overlayGeometryExecuteDiagLine +
capsuleGeometryKeyDelta (DiagLog.kt).
executeGeometry writes ONE line for EVERY
executed applier command, BEFORE the
executor branch, so rebuild-executed
commands are recorded too. Pre-v208 only
the in-place branch left an apply line
(inside syncWindowParams); a rebuild
command's only trace was its birth line,
which carries no key — so two distinct
commands read as one desynced command in
the §59 log (the birth 7.3 s after "its"
apply, 06:11; the born width 325 vs the
applied 299, 06:06 — trace §2.2). The line
carries via, the old -> new key delta
(only the fields that differ, in latch
declaration order; "first" for a host's
first command; "none" for an unchanged
latch), the overlay phase and the visual
view's visibility in the same beat — the
phase/visibility pair being the trace §3
settling evidence for the
Hidden->Mini->Hidden tail (suspect 3 was
REFUTED as the slide's cause; its narrow
invisibility point was still open for
want of exactly these two fields). NO
behaviour change: the line is written
before the branch and feeds no decision.
V208Test EXECUTES the builders: the delta
names each latch field alone and all
combined in order, the kind+sheet settle
delta, first/none renderings, phase +
visibility on the line; plus a labelled
source pin that the line is written
before the branch in executeGeometry.

VERDICT: shipped; with a §63 log shared
back, fact (a)'s earning field and fact
(b)'s channel read off directly.

## Gates

- Full suite (manual JUnitCore): 761 run
  / 12 failures = the v207 baseline set
  EXACTLY (LogicTest
  noUntranslatedTrKeysV60, V136ExportTest
  sourceScanFindsNoUnclassifiedPrefKey,
  V160Test pairedDeviceLastVerified
  RoundTrip, V163Test
  visualWindowNeverTouchable, V164Test
  dotsWindowed + thresholdAndVersion,
  V166Test capsuleFullyOpaque, V168Test
  solidOpaqueEveryTheme, V170Test
  solidArgbEveryTheme, V177Test
  versionIs183, V178Test versionIs184,
  V179Test versionIs185). ZERO new
  failures. Count reconciles: 751 + 10
  new V208Test cases = 761.
- Cert verified on the shipped APK:
  b0421d87…25abc (apksigner), identical
  to v207; aapt badging confirms
  versionCode 214 / 0.208.0; direct
  install-over v207.
- APK: book-launcher-v208.apk, 6,783,577 B,
  SHA-256 f6bde9b8…758a.
- AAB: book-launcher-v208.aab, 6,980,618 B,
  SHA-256 7919368d…5ba3.
- Changelog EN+HU in Changelog.kt +
  CHANGELOG.md; device pass §63 appended
  to the morning test plan (§62 does not
  exist in the file — reserved by a
  stopped build, never written, not
  renumbered into).
- Build note (environment, not code): the
  release build ran with
  -x lintVitalAnalyzeRelease
  -x lintVitalReportRelease
  -x lintVitalRelease, following v207's
  recorded practice — the lint analyser
  itself crashes on this toolchain (AGP
  8.7.3 lint vs Kotlin 2.2.20 analysis
  API). Lint vital does not alter artefact
  content; the exclusion is on the record,
  as in v207.
- NOT pushed to Play.

---

# Boo(k) Launcher handover - v207 (0.207.0 / 213)

THE FLYING CAPSULE + DOUBLE BOUNCE BUILD.
Barney's named annoyance (26 Dec 01:05):
"the flying capsule and the double bounce
on the pancake." The §54 geometry log had
already exonerated the geometry layer
(every apply at sanctioned beats, target
== applied); the trace
(audits/capsule-flying-bounce-2026-12-26.md)
convicted the PRESENTATION layer below it:
every in-place updateViewLayout geometry
change is frame-animated by the platform
into a slide/squash — a second squash
chained after the in-window squash at the
settle (the double bounce; home runs the
identical squash with a no-op settle and a
window that never moves — one motion, the
gold baseline), and visible travel at
driver-less anchor steps (the flying). The
Taskbar already knew (Taskbar.kt:207-213)
and rebuilds its window fresh; the capsule
host never adopted it. Sections S1–S6
answer the trace; S7 is a folded addendum
per the consolidation rule (evidence:
audits/taskbar-library-alignment-2026-12-25
.md). HOME IS FROZEN throughout — home's
squash, no-op settle and window behaviour
are byte-identical (source-pinned in
V207Test). The applier's decisions and
beats do not change anywhere; the squash /
morph specs are untouched. Commits:
ea08838 (S1–S6), 140c962 (S7), 354e2fc
(version/changelog/re-point).

## SECTION S1 — rebuild-instead-of-resize

NEW pure capsuleGeometryNeedsRebuild
(oldKey, newKey, via) (MotionEngine.kt)
routes the EXECUTION of each applier
command: REBUILD (window born fresh at the
new geometry, old removed after — the
raiseAboveTaskbar order) for driver-earned
arrivals (via settle / landing / touch-
end: the composition already presents the
final state, so the window must ARRIVE
there) and for same-kind latch steps
(anchor, side, surface, mini-width, undo —
no driver will ever cover them). IN-PLACE
(the v206 executor) for flip-beat kind
changes (the morph / reverse squash /
appear plays inside the grown window and
covers the growth — a window born in that
beat would compose the target state
directly and the driver would never run),
same-kind sheet-span flips (the sheet's
own in-window presentation, v199/v204),
anything touching the reply span (the
visual window is the IME target), via
raise/rebuild (never two births in one
beat), and Hidden (nothing presented).
Host (IslandOverlay.kt): executeGeometry
tracks lastExecutedKey (every applier
command funnels through it — applyTarget,
onDriverSettled, the landing callback,
the touch-stream callback) and NEW
rebuildWindowForGeometry builds fresh via
buildWindow("geometry") with
suppressAppear set and NO alpha-hide (at
the beats served, both windows present
the identical settled state); a failed
birth restores the live windows and falls
back to the in-place sync — a command is
never dropped. sheetActive is set before
any rebuild (the fresh composition reads
it). Tests (V207Test): the full decision
matrix + the routing over a real applier
expand→retract cycle (grow in-place,
landing rebuild).
VERDICT (S1): DONE — the settle/anchor
execution is rebuild-routed behind the
pure decision; applier, beats and home
untouched.

## SECTION S2 — latch acceptance (pure)

The layout listener latched whatever
getLocationOnScreen returned on EVERY
layout of a real-size window — no
transition guard — so a fold/rotate
transient latched as the dock edge and
explicit-X mode pinned the pancake to the
wrong edge, self-confirming (the §54
log's ~2s left-edge parking). NEW pure
capsuleDockEdgeLatchAccepted (widthPx,
appliedKind, dimsStale, postureEpoch-
Changed, islandLeftStable, locationXPx,
viewWidthPx, surfaceWidthPx): rejects
Hidden, stale dims, an advanced posture
epoch, a side reading that disagrees with
the previous layout's, and any rect not
fully on the current surface. The
listener feeds the applier's applied
kind, the stale flag and seen-witnesses
(latchSeenPostureEpoch / latchSeen-
IslandLeft, updated on every reading,
accepted or not); a rejected write
changes nothing (gravity placement, the
v150 fallback, until a settled layout
accepts). Lifecycle fix in the same
wiring: windowDimsStale was consumed ONLY
inside fixedWindowDimsPx (the sheet
path), so on the exact-rect kinds it
could outlive its transition and starve
the guard; NEW relatchDimsIfStale
consumes it after a window birth and
after an in-place application — the two
moments the window provably sits on the
current surface. Tests: the acceptance
matrix incl. the filmed sequence
(stale-dims reading rejected, epoch-
changed reading rejected, settled reading
accepted).
VERDICT (S2): DONE — the latch can no
longer accept a mid-transition value.

## SECTION S3 — scalar stability hysteresis

The scalar latch inputs (anchorPx,
surfaceWDp/HDp, islandLeft) were re-read
on every refresh with no stability
requirement, so a one-beat transient
applied as a window jump, then back. NEW
pure capsuleScalarOnlyDiff + an applier
counter: a same-kind change differing
ONLY in scalars applies at the SECOND
consecutive derivation of the identical
latch (a flap's second derivation is the
settled latch == applied: nothing is ever
issued for it). noteConfigurationChange
(wired from the service's
onConfigurationChanged) bypasses the
counter for the next issued command — a
real surface change is evidence, not a
flap. Kind/sheet/reply/undo changes are
not scalars and keep the v205 beats.
Tests: flap sequence issues ZERO
commands; a real step applies exactly
once at its second derivation; the
config-change bypass applies at once;
the v205 grow/settle beat sequence is
byte-identical.
VERDICT (S3): DONE — one-beat scalar
flaps can no longer reach the window.

## SECTION S4 — crossing guard at phase 0

The v44 guard rewrote only a computed
phase 1; overlayCapsulePhase's phase-0
branch still read raw launcherForeground,
so inside the guard window a foreground-
true refresh derived Hidden while the
level-triggered derivation a beat later
derived Pancake — the §54 log's apply-
then-hide 34–47ms later (the crossing
flicker). overlayCapsulePhase /
overlayCapsuleTarget gain a LAST,
defaulted crossingGuardActive parameter:
while overlayReFullSuppressed holds over
leaveLauncherAtMs, the hide is suppressed
and the derivation falls through to
Pancake (the crossing already zeroed
showUntilMs); the window's own visibility
gate still GONEs the view over home, so a
genuine quick return home shows nothing —
only the geometry no longer collapses and
re-grows. refresh() computes the guard
once and feeds both the derivation and
the unchanged phase-1 block. !hasEvents
still hides at once. Tests: the filmed
sequence (foreground-true refresh inside
the guard derives Pancake, never Hidden)
and the guard-expired home hide.
VERDICT (S4): DONE — the crossing branch
can no longer hide against the guard.

## SECTION S5 — dwell witness (INSTRUMENTATION ONLY)

The §54 ~70s Mini dwell stays UNCONVICTED
— IslandState legitimately re-writes
overlayShowUntilMs from pop-up paths, so
a busy shade can hold Mini in 3s steps
leaving no geometry trace. NO dwell
behaviour changes in this section.
CapsuleDwellArbiter.arm() now records a
DwellArmReport (ARMED / REPLACED /
UNCHANGED + deadline + target) WITHOUT
changing its signature, return or
behaviour; armDwell logs
capsuleDwellArmDiagLine on ARMED/REPLACED
(source autoMinimise for the Expanded
dwell, overlayShowUntil otherwise).
IslandState's replacement sites hold no
Context, so a replacement surfaces as a
REPLACED report at the next refresh's
armDwell — the same evidence, one beat
later; this reading is stated here so the
§59 log is read correctly. Tests: the
arbiter sequence (arm → unchanged re-arm
→ REPLACED → due exactly once) and the
line shape.
VERDICT (S5): DONE — instrumentation
only; the dwell is exactly v206's.

## SECTION S6 — DiagLog completeness

overlayGeometryDiagLine gains gravity,
islandLeft, latchedEdgePx, stale,
postureEpoch (V204Test's call re-pointed;
its contains() assertions stand). NEW
overlayGeometryBirthDiagLine: buildWindow
logs every birth (via build / raise /
rebuild / geometry) with the params it
was born with — births never passed
through the logged apply path, yet a
birth's params become the next apply's
"from" (the §54 phantom 1878,6). NEW
capsuleLatchDiagLine on ACCEPTED latch
writes only (rejections leave no line —
their absence after a transition is the
signal). syncWindowParams' silent catch
now logs an "overlay-geometry
updateViewLayout FAILED via=… error=…"
line (the catch stays; the silence goes
— a failed update left the params object
holding values the window never took,
the other phantom-position channel).
Tests: line-shape pins for all three
lines + source pins (FAILED line present,
birth/latch logging wired, executor
overlay-only).
VERDICT (S6): DONE — the §59 log can
account for every position it records.

## SECTION S7 — ADDENDUM (folded): taskbar–Library alignment

Evidence: audits/taskbar-library-
alignment-2026-12-25.md. Integrated
cleanly at this build's stage — the
escape hatch was NOT needed.
Finding A: the rail window's band and
the composition's frame pad derived the
recorded home frame under two predicates
(window: EXACT screen-dims match;
composition: tolerant dockSurfaceMatches),
so a within-tolerance-not-exact recording
sized the band from the system-bar
fallback while the composition padded
from the recording — the platform clipped
the dock icons' tops in a straight line
at the Library sheet's edge. NEW pure
taskbarRecordedFramePadDp is now THE
decision both consumers take
(bottomFramePadDp delegates to it; the
composition's recorded branch already
reads the same predicate + values). Test
pins the audit's case: within-tolerance-
not-exact → recorded pad → band contains
the composition frame.
Finding C: libraryRetractBottomInsetDp
("bottom") 80dp → 46dp (38 +
LIBRARY_FRAME_GAP_DP) — the reserve now
matches the retract handle pill's real
seat (bottom pad 10 + height 28 = top at
38) plus the frame gap, instead of
clearing a 56dp touch strip whose upper
part is transparent: ~34dp of dead sheet
between grid and handle removed on every
open. Side docks unchanged (34). The
MainActivity fitted-tile formula reads
the same bottomInsetDp parameter and
follows automatically. Deliberate
re-points with tombstones: V112Test
(80 → 46) and V105LibraryTest (the
"> 56" premise → == 46).
VERDICT (S7): DONE — one pad decision;
the Library reserve matches the pill's
seat.

## Gates

- Full suite (manual JUnitCore): 751 run
  / 12 failures = the v206 baseline set
  EXACTLY (LogicTest
  noUntranslatedTrKeysV60, V136ExportTest
  sourceScanFindsNoUnclassifiedPrefKey,
  V160Test pairedDeviceLastVerified
  RoundTrip, V163Test
  visualWindowNeverTouchable, V164Test
  dotsWindowed + thresholdAndVersion,
  V166Test capsuleFullyOpaque, V168Test
  solidOpaqueEveryTheme, V170Test
  solidArgbEveryTheme, V177Test
  versionIs183, V178Test versionIs184,
  V179Test versionIs185). ZERO new
  failures. Count reconciles: 729 + 22
  new V207Test cases = 751 (the
  re-pointed V105/V112 methods still run).
- Cert verified on the shipped APK:
  b0421d87…25abc (apksigner), identical
  to v206; aapt badging confirms
  versionCode 213 / 0.207.0; direct
  install-over v206.
- APK: book-launcher-v207.apk, 6,783,577 B,
  SHA-256 32795466…a0.
- AAB: book-launcher-v207.aab, 6,978,607 B,
  SHA-256 4b65621a…a92.
- Changelog EN+HU in Changelog.kt +
  CHANGELOG.md; device pass §59 appended
  to the morning test plan.
- Build note (environment, not code): the
  release build ran with
  -x lintVitalAnalyzeRelease. The lint
  analyzer itself crashes on this
  toolchain (AGP 8.7.3's lint vs the
  project's Kotlin 2.2.20 analysis API —
  "Found class KaCallableMemberCall, but
  interface was expected" while analysing
  Accessibility.kt, a file v207 does not
  touch); the lint-gradle artifact tree
  was fetched into toolchain/local-maven
  to get it that far. Lint vital does not
  alter artefact content; the exclusion is
  recorded here rather than hidden.
- DEVICE-UNPROVEN — §59 is the acceptance
  test (§50-style side-by-side: dwell →
  pancake reads as ONE squash; summon over
  WhatsApp/My Files; fold posture change
  with no cross-screen flight and no
  wrong-edge parking; crossing flicker
  check; dwell witness lines present in
  the shared log). Not pushed to Play.

---
# Boo(k) Launcher handover - v206 (0.206.0 / 212)

ONE SURGICAL ADDITION: Settings › About &
access › Share diagnostics. Barney's
direction (25 Dec 23:52–23:54): "Where is
diagnostics?" — the v205 geometry log
(DiagLog, files/diag/diag-log.txt) existed
and was recording, but had no door: the
old Settings diagnostics page was removed
in v125, and the only share path was the
safe-mode screen's "Share crash log",
which appears only after a crash. Then:
"Clear the cache if you need but get to
work again we need it to be done
perfectly." No cache clearing proved
necessary; the build ran clean on the
existing state (one incremental recompile
after the test surgery below).

WHAT WAS BUILT (the whole build):
- SettingsTree.kt: NEW leaf
  ("diagnostics", glyph "about", title
  "Share diagnostics", plain-sentence
  subtitle "Share the diagnostics log
  recorded on this phone.") after Version
  in About & access; resolveSettingsPath
  gains "diagnostics" -> about/diagnostics;
  settingsControlIndex gains the matching
  search entry. Tree/search parity with
  every other row.
- MainActivity.kt (SettingsScreen): the
  leaf renders a SettingsCard in the
  section's own pattern — one plain-
  language line (what the log is, that it
  stays on the phone) + a Share button.
  The tap builds the standard ACTION_SEND
  chooser with subject "Boo(k) Launcher
  diagnostics" and the text from
  diagnosticsShareText. The whole handler
  is wrapped in catch (Throwable) — the
  never-throw discipline of DiagLog's own
  contract; diagnostics cannot take
  Settings down.
- DiagLog.kt: NEW pure
  diagnosticsShareText(intro, logTail) —
  the SAME composition the safe screen
  already uses (SafeActivity): intro in
  place of the crash report, then
  "\n\n--- Diagnostics (v204) ---\n", then
  the tail verbatim, "(no entries)" when
  blank. Sharing READS the log; nothing
  clears or resets it.
- I18n.kt: the five new tr() strings
  (leaf title/subtitle, card line, share
  subject, share intro) with HU + the
  full 19-column dictionary rows, like
  every other settings row.
- Version: build.gradle.kts 211 -> 212 /
  0.205.0 -> 0.206.0; Changelog.kt
  CURRENT_VERSION_CODE 212 + the v206
  entry (EN+HU) at the top; CHANGELOG.md
  prepended.

HARD LIMITS, and how each was kept:
(a) HOME FROZEN and capsule/overlay
    UNTOUCHED — the diff names no
    Island.kt, IslandOverlay.kt,
    MotionEngine.kt, CapsuleSurface.kt,
    CapsuleShell.kt or Island-state file;
    the capsule code is byte-identical
    to v205.
(b) The on-device DiagLog is NOT cleared
    or reset anywhere in this build
    (pinned by V206Test
    buildDoesNotClearTheLog): v206
    installs over v205, filesDir
    persists, and the 25 Dec ~23:49
    geometry entries remain on the
    phone as the §54 evidence.
(c) Nothing else changes: no other
    settings leaf, control, default or
    string was edited.

TESTS (V206Test, 7 cases, all executing):
- diagnosticsShareText executed: intro +
  heading + tail VERBATIM (a two-line
  23:49-style fixture); blank and
  whitespace-only tails read
  "(no entries)".
- The shipped tree executed:
  settingsLeaf("about","diagnostics")
  resolves with the right title/glyph and
  a non-blank subtitle;
  resolveSettingsPath("diagnostics") =
  about/diagnostics; the search index
  carries the entry.
- Source pins for the Android-bound part
  (the chooser cannot execute in the
  harness): the Settings block composes
  via diagnosticsShareText +
  DiagLog.recent, uses ACTION_SEND +
  createChooser, and is Throwable-
  guarded; no main source deletes the
  diag file or names it outside
  DiagLog.kt.

ONE DELIBERATE TEST SURGERY: V125Test's
diagnosticsLeafRemoved pinned v125's
removal of the diagnostics leaf. v206
supersedes that removal at Barney's
explicit direction, so the method is
RE-POINTED (renamed
diagnosticsLeafRemovedInV125Restored
ShareOnlyInV206, tombstone comment in
place, per the v205 Step 5 surgery
precedent): it now pins the restored
share-only leaf + the surviving
version/default leaves. Nothing of the
old v125-era diagnostics UI returns —
no log viewer, no ring, no settings of
its own; the leaf only shares the tail.

GATES:
- Full suite (manual JUnitCore, the
  established harness): 729 run / 12
  failures — the failure SET is
  byte-for-byte the v205 baseline 12
  (LogicTest noUntranslatedTrKeysV60,
  V136ExportTest
  sourceScanFindsNoUnclassifiedPrefKey,
  V160Test pairedDeviceLastVerified
  RoundTrip, V163Test
  visualWindowNeverTouchable, V164Test
  dotsWindowed + thresholdAndVersion,
  V166Test capsuleFullyOpaque, V168Test
  solidOpaqueEveryTheme, V170Test
  solidArgbEveryTheme, V177Test
  versionIs183, V178Test versionIs184,
  V179Test versionIs185). ZERO new
  failures. Count reconciles: 722 +
  7 new V206Test cases = 729 (the
  re-pointed V125 method still runs,
  under its new name).
- Cert verified on the shipped APK:
  b0421d87…25abc (apksigner), identical
  to v205; aapt badging confirms
  versionCode 212 / 0.206.0; direct
  install-over v205.
- APK: book-launcher-v206.apk, 6,783,577 B,
  SHA-256 49b51eba…b3b3.
- AAB: book-launcher-v206.aab, 6,971,299 B,
  SHA-256 fb1b1fbd…f40d.
- Changelog EN+HU in Changelog.kt +
  CHANGELOG.md; test plan §54 added to
  the morning test plan (it fills the
  §54 gap between §53 and §55).
- DEVICE-UNPROVEN — §54 is the acceptance
  test: install over v205, share the log
  from the new row, and the 25 Dec ~23:49
  entries decide the fork (sanctioned
  beats only ⇒ below the app layer; an
  unsanctioned application during a
  retract ⇒ that beat is the fix target).

---

# Boo(k) Launcher handover - v205 (0.205.0 / 211)

THE OVERLAY REWRITE — all six migration
steps of the rewrite design
(workspace/ecosystem/capsule-overlay-
rewrite-design-2026-12-25.md) in ONE build,
each step its own section below with its
own executing tests and its own verdict
line, per Barney's authorisation (25 Dec
19:58: "All six steps in one build,
sectioned"; directive 19:44: "Don't patch,
rewrite it right — sample the launcher").

The design's proven premise: the capsule
COMPOSITION was already shared since v148
(one CapsuleRoot, one SideIsland, one
morph, one shared retract intercept, one
footer). Every overlay fault lived in the
overlay HOST's parallel driver stack — a
stored phase shadow, the
CapsuleMotionMachine, a ~200-line
refresh() re-derivation, a settle protocol,
a ~1,000-line geometry stack and a
permanent touch-proxy window. The rewrite
deletes the parallel stack; the overlay
host now drives the SAME surface home
drives, through one contract.

NON-NEGOTIABLES, and how each was kept:
(a) HOME FROZEN — home's only change is
composing the Step 0 wrapper with the
no-op outputs it always effectively had;
no home behaviour code was touched at any
step (CapsuleRoot/SideIsland byte-identical;
the retract intercept, footer and data
path untouched).
(b) The notification data path is untouched
at every step — no Island.kt data code, no
listener, no state writes changed; refresh's
policy inputs/outputs are the same values,
only their consumer changed.
(c) The historical race guards were
re-homed and test-pinned BEFORE the
machine was deleted: v188's settle
ownership → capsuleSettleAcceptedForKind +
the applier (Step 2, pinned there and in
the re-pointed V188Test); v161's dwell
re-arm → CapsuleDwellArbiter (Step 3,
pinned in V147/V160/V205); v44's crossing
guard → untouched in refresh's derivation
(it was never the machine's; it feeds the
target, as before — the guard's inputs and
its phase arithmetic are byte-identical).
(d) The SHEET MODEL STAYS (v199 design):
full-screen sheet only while expanded,
grow before the morph, shrink after the
retract lands, tap-outside consumed as a
collapse. What changed is WHO drives it:
the applier, under the landing rule.

Base: v204 tip (7837503) on branch v202.
Six step commits (bcd1722, c172129,
e55eac2, d0bcfb7, 69a9151, c8cca56,
4e18119) + this documentation commit.
DEVICE-UNPROVEN. Barney's device pass
(morning test plan §50) is the acceptance
test; nothing below claims a device
behaviour is proven.

## SECTION 0 — name the surface

NEW CapsuleSurface (CapsuleSurface.kt) is
the one capsule surface behind the host
contract (design §2.2). It wraps
CapsuleRoot (untouched) and owns the
settle conversion both hosts used to
hand-roll at their call sites: the Squash
settle passes through from CapsuleRoot's
onSettled; the Morph settle is derived
ONCE, inside the surface, from the
morph-running falling edge. It also feeds
the new onTouchStreamActive output from a
NON-CONSUMING Initial-pass pointer
observer (sees every down/up before the
children, consumes nothing — the stream
the surface itself receives is
bit-identical to the unwrapped one).
Outputs: onDriverSettled(source),
onLandingFrame, onTouchStreamActive.
Home composes it with no-op outputs; the
overlay service composes it with its real
ones; the service's own morphWasRunning
bookkeeping field is deleted.
Tests (V205Test, executing): structural
pins — both hosts compose CapsuleSurface;
CapsuleRoot(prefs, occurs EXACTLY ONCE in
the whole main tree (inside the surface);
the settle conversion + the Initial-pass
observer live in the surface; the service
no longer carries the edge bookkeeping.
What does NOT execute: the Compose layout
itself (no harness can); the conversion
logic the tests pin is source-level, the
surface's runtime behaviour is §50's to
prove.
VERDICT (Step 0): DONE — compiles, pins
green, home frozen. Device-unproven.

## SECTION 1 — kill the phase shadow

The host stored THREE shadows of
IslandState.mode (the phase int + two
composition mirrors). It now stores ONE:
overlayTarget: CapsuleWindowKind, derived
by the pure overlayCapsuleTarget /
capsuleWindowKindForPhase (Island.kt),
composed over the untouched
overlayCapsulePhase policy core. The
composition reads the target directly
(expanded = target is Expanded, pancaked
= target is Pancake, shown = target is
not Hidden). The legacy phase Int survives
only as a computed getter
(capsuleKindLegacyPhase) for the consumers
that still take an Int (exclusion rects,
the dwell arm, the outside-touch rule) —
computed on the spot, never stored.
setPhase still drove the machine in this
step; only the representation changed.
Tests (V205Test, executing the real
functions): the derivation's semantics
across the policy grid (hidden / mini /
expanded / ringing / show-window /
library / pancake); the phase↔kind
round-trip for every phase; the composed
derivation equals the phase derivation
mapped (one derivation, not two);
source pins that the mirrors and the
stored phase are gone.
VERDICT (Step 1): DONE — one
representation, derivation pinned.
Device-unproven.

## SECTION 2 — extract the window applier

NEW CapsuleWindowApplier (MotionEngine.kt)
is the host's ONLY path to window
geometry. Geometry is a pure function of
the host latch (CapsuleGeometryKey: target
kind + sheet span + replying + mini width,
anchor, surface dims, undo state, dock
side — computed from the same readings the
params builders consume, in the same
beat). The applier's rules are the
design's:
- GROWTH applies in the flip beat (the
  window is full-size BEFORE the morph's
  first frame).
- A SHRINK is held at the larger geometry
  until the owning driver settles
  (capsuleSettleAcceptedForKind — the v188
  ownership table re-homed onto kinds).
- The Expanded→Mini shrink additionally
  waits for the LANDING: driver completion
  AND a presented frame of the minimised
  branch, either order (the v203
  CapsuleLandingGate, moved inside the
  applier — the landing gate promoted to
  the applier's defining rule).
- NO application while a touch stream is
  active: a demanded application is held
  and flushed at stream end ONLY if earned
  by then. This is the rule that closes
  the geometry-flap channel (diagnosis
  Part B): a notification repost
  re-deriving the latch mid-drag can no
  longer reach the window under the
  finger — reposts/policy updates reach
  the applier as latch inputs, never
  updateViewLayout directly.
- One accepted settle per episode; a
  target change resets the settle and the
  gate (the v188/v203 guards, re-homed).
- A same-kind latch change (sheet span,
  reply state, a scalar input) applies in
  its own beat — no settle exists for it.
setPhase is DELETED. applyTarget is the
funnel (it still runs visibility, the
anchor recompose, both exclusion posts
and the dwell arm on every call, as the
old funnel did); executeGeometry is the
only syncWindowParams caller —
wm.updateViewLayout occurs exactly once
in the host (pinned). DiagLog extended
per the design: EVERY applier application
is logged with its beat (via = refresh /
summon / crossing / settle / landing /
touch-end / raise / rebuild), the parity
checker §50 reads. The machine survived
this step for dwell only.
Tests (V205Test, executing the REAL
applier): exactly two applications per
expand→retract cycle (grow in the flip
beat via=refresh, shrink via=landing,
nothing between however prodded); the
presented-first signal order releases at
the settle; a 50-beat repost storm during
an active touch stream issues ZERO
commands and flushes exactly once at
stream end with the current latch; an
unearned shrink never flushes at touch
end; pancake shrink is the Squash's
alone, duplicates no-op; the reply span
(same kind, sheet down/up) applies in its
own beat; a mid-retract target change
resets settle+gate so stale signals can
never release a later shrink. V204Test
Section 2 re-pointed at the new line
format + the single-window-path pins.
What does NOT execute: updateViewLayout
itself (Android-bound) — the applier's
commands are what the host applies, and
they are what the tests read.
VERDICT (Step 2): DONE — one path, two
beats, touch-hold pinned. Device-unproven.

## SECTION 3 — delete CapsuleMotionMachine

Deleted: CapsuleMotionMachine,
CapsuleMotionState, capsuleMotionState,
the state-based capsuleSettleAccepted.
Their duties were re-homed BEFORE the
deletion (design §5): settle ownership →
Step 2's kind table; the landing gate →
inside the applier (Step 2); dwell → NEW
CapsuleDwellArbiter (this step), the
machine's dwell half verbatim: the same
deadline+target re-arm returns the LIVE
token (v161 — refresh storms cannot
postpone the dwell); a real target change
invalidates tokens (from applyTarget, as
goTo once did); due() fires exactly once
and only at/after the deadline; the host
refreshes on a due (the derivation lands
the capsule). CapsuleSettleSource
survives — it is the surface's settle
vocabulary. armMachineDwell became
armDwell(target) on the arbiter.
Tests re-pointed (the intercept cases are
UNTOUCHED): V188Test (ownership matrix on
kinds; applier segments incl. the landing
completion), V147Test's one-driver script
(now the applier + arbiter driven as the
host drives them), V160Test
(no-double-play/interrupt/reverse on the
applier; dwell stale-epoch on the
arbiter), V199Test's sheet-span case (the
APPLIED latch is the sheet's lifetime),
V203Test's two machine cases (the REAL
retract intercept still drives to
completion under the test clock; the
applier holds/releases — and
resetClosesAStaleHold stands unchanged:
the gate class survives, inside the
applier). V205Test adds the arbiter pins
(re-arm/invalidation/clear) and the
structural pin: no main source declares
or instantiates the machine, its enum, or
the state-based mappings.
VERDICT (Step 3): DONE — machine deleted,
guards pinned on their new homes first.
Device-unproven.

## SECTION 4 — the touch proxy is
## reply-span only

The proxy window existed for the
service's whole life (parked at 1×1
since v203). Now it exists ONLY while a
reply is being typed. buildProxyWindow
factors the v163/v110 listener VERBATIM
(forwarding, ACTION_OUTSIDE retract,
pancake fallback); buildWindow creates
the proxy only when a window is born
mid-reply; NEW syncProxyPresence —
called on every refresh, and the onCreate
reply collector routes every replyEditing
flip through refresh — creates it when a
reply starts and removes it when the
reply ends. touchProxyParams loses its
parked branch (for the span, the params
are the exact rect); capsuleProxyParked
is deleted with the always-on proxy it
described. Every proxy consumer was
already null-safe (applyTarget,
executeGeometry, raise/rebuild, onDestroy).
Named behaviour note: creating the window
at the span's start is the same mid-
episode window creation raiseAboveTaskbar
and rebuildWindows already perform.
Tests: V203Test's proxy case re-pointed
(predicate gone; lifecycle pinned by
source; the tracker stream cases it
protected are untouched and still
execute), V199Test's sheet-parking case
re-pointed, V205Test step-4 pin (params
carry no parked branch; birth is
reply-gated). What does NOT execute: the
window add/remove itself (Android-bound)
— pinned by source, stated plainly.
VERDICT (Step 4): DONE — proxy reduced
to the reply span. Device-unproven.

## SECTION 5 — bury the geometry stack

DELETED, each verified at zero production
callers first, tombstones in place:
CapsuleWindowGeometry +
capsuleWindowGeometryInitial/Step/
RearmHold (the v142–v145 window driver),
capsuleCalibrationAllowed,
CAPSULE_WINDOW_HOLD_MS +
capsuleWindowHoldActive, the duplicate
capsuleWindowKind, capsuleOverlayWindowXPx
+ capsuleOverlayAnchorEdgePx (v147
explicit-X; gravity anchoring since
v150), capsuleOverlayRootOffsetXPx,
capsuleTouchableRectDp +
capsuleRegionFieldName +
capsuleFallbackWindowDimsDp (the v151/v152
reflective-region model),
capsuleFixedRootWidthDp +
capsuleFixedRootOffsetDp (v181/v185
fixed-strip root), CAPSULE_VISUAL_WINDOW_
WIDTH_DP + capsuleVisualWindowWidthPx
(v174 strip), capsuleProxyExpandedHeightDp
(Island.kt). KEPT (live): the exact-rect
dims, display/physical surface readings,
gravity + dock-edge + latched-edge +
explicit-X, visual-window size + the
fixed-size latch, the flags functions,
forward offset, outside-touch rule,
capsuleWindowIsSheet, capsuleShowExpanded,
and capsuleWindowXPx (test-pinned
arithmetic — a named survivor, not a
driver). One consolidation found on the
way: capsuleWindowKind duplicated Step 1's
capsuleWindowKindForPhase exactly; it is
deleted, the Island.kt derivation is the
one.
Test surgery mirrors the v202 Item G
precedent (a mechanism and its pins are
deleted together, with notes): V144Test.kt
deleted whole (its subject was the
driver); dead-subject methods removed
from V140/V142/V143/V145/V147/V149/V151/
V152/V153/V156/V157/V165/V174/V181/V182/
V185, each with a tombstone note (the
live cases in those files stand);
V141/V150 lost only their dead assertions
and keep their methods on live subjects.
Count effect, reconciled in Gates.
V205Test step-5 pin: no buried declaration
exists in any main source; the survivors
are present.
VERDICT (Step 5): DONE — no second
geometry driver remains to be mistaken
for the path. Device-unproven.

## SECTION 6 — close the stale-window gap

refresh() — the render-driving beat,
every IslandState change — now checks
windowsStale FIRST, before any target or
geometry work, and rebuilds the windows
in place (rebuildWindows) when the
persisted built stamp differs from the
installed build. Pre-v205 the check ran
only inside onStartCommand and
refreshNow's intent choice: a surviving
service that received no start command
rendered the old build indefinitely —
exactly the stale pre-v204 window whose
two-For-now-cards segment poisoned the
v204 overlay verdict. buildWindow
persists the fresh stamp, so the tooth
fires once per update; rebuildWindows'
own closing refresh re-checks clean.
Tests (V205Test): the capsuleWindowsStale
matrix executes (pinned since v176/v179);
the placement is source-pinned (the check
precedes proxy/target work inside
refresh). The rebuild itself is
Android-bound and does not execute here.
VERDICT (Step 6): DONE — a surviving
window from an older build can no longer
silently render; §50 step 1 proves it on
device. Device-unproven.

## Gates

- Full suite (manual JUnitCore, the
  established harness): 722 run / 12
  failures — the failure SET is byte-for-
  byte the v204 baseline 12 (LogicTest
  noUntranslatedTrKeysV60, V136ExportTest
  sourceScanFindsNoUnclassifiedPrefKey,
  V160Test pairedDeviceLastVerifiedRoundTrip,
  V163Test visualWindowNeverTouchable,
  V164Test dotsWindowed + thresholdAndVersion,
  V166Test capsuleFullyOpaque, V168Test
  solidOpaqueEveryTheme, V170Test
  solidArgbEveryTheme, V177Test versionIs183,
  V178Test versionIs184, V179Test
  versionIs185). ZERO new failures.
  Count reconciliation: 731 (v204) − 28
  removed dead-subject cases (Step 5:
  V140×1, V142×3, V143×2, V144×2, V145×2,
  V147×4, V149×4, V151×1, V152×2, V153×1,
  V156×1, V157×1, V165×1, V174×1, V181×1,
  V182×1, V185×1) + 19 new V205Test cases
  = 722.
- Per-step targeted suites were run green
  (baseline-only failures) at every step
  commit before the next step began.
- Cert: b0421d87…25abc (apksigner,
  verified on the shipped APK) — the key
  pinned since v54; direct install-over
  v204. versionCode 211 / versionName
  0.205.0 (aapt badging, verified).
- APK: book-launcher-v205.apk, 6,767,193
  bytes, SHA-256
  1df423465cd29f173b4d7cdacdbab045e2eb1
  eeb459787fad3084903868b813e.
- AAB: book-launcher-v205.aab, 6,967,912
  bytes, SHA-256
  2a22aaf99c34c76f3dafa475a4527d4ce5f656
  9f875b06ec8509fcd961fec3d2.
- Changelog EN+HU (Changelog.kt +
  CHANGELOG.md); CURRENT_VERSION_CODE
  210 → 211.
- Acceptance: morning test plan §50 —
  build-stamp confirmation FIRST (the
  Step 6 tooth makes a stale overlay
  impossible to mistake), then the
  design's 9-step side-by-side with the
  geometry-log reading (applications only
  at sanctioned beats). If a device pass
  still fails with a CLEAN geometry log,
  the design's own §5 verdict applies:
  the fault is below the app layer and no
  further code should be written from
  this design alone.
- DEVICE-UNPROVEN.

# Boo(k) Launcher handover - v204 (0.204.0 / 210)

Two separately-reported sections, per
Barney's authorisation (25 Dec 18:51):
SECTION 1 is the convicted Part A fix (the
For now footer becomes ONE card on the
notification bubbles' own group mechanism);
SECTION 2 is overlay INSTRUMENTATION ONLY
— a DiagLog entry that convicts or clears
the Part B geometry-flap suspect. No
overlay behaviour changes in Section 2,
and no Part B "fix" is folded in: the
diagnosis (capsule-fornow-scroll-2026-12-25)
is explicit that the suspect is unproven,
and folding an unconvicted change in
would repeat the pattern the diagnosis
exists to stop. Base: v203 tip (8f64ed9)
on the v202 branch. DEVICE-UNPROVEN.
Barney's device checks (morning test plan
§49) are the acceptance tests, one per
section; this build does NOT claim either
section's device behaviour is proven.

## SECTION 1 — the For now footer is ONE
## card: the plan is its group

Diagnosis (Part A, convicted): the expanded
stack's scroll protection is
local-displacement cancellation — while
the column scrolls, a card's surface moves
with the finger, so its swipe tracker sees
≈0 local displacement and never fires; at
the column's scroll limit the surface
stops, displacement accumulates 1:1, and
the tracker fires mid-drag. Whatever a
card's tracker does at the limit is what
the user gets instead of scroll. A
notification bubble's fire is its own
group's cycle (intended). The For now
footer was the only card whose tracker
had nothing of its own: its callbacks were
a v164 copy of a normal bubble's (added
only to stop fall-through to tap-outside)
— onVertical cycled the NORMAL
notification group, onEdge/onAway were
swipeOutToPancake — and the footer itself
rendered the v193 plan as a static Column
of separate cards. The footer is the
column's LAST element, so it is the card
most often dragged at the limit: Barney's
18:41 drag scrolled the remaining range,
hit maxValue, and the residual crossed
14dp into a wrong-group cycle or the
literal retract.

Fix (the diagnosis's smallest restructure;
reuse, not copy):
- The plan is the group. capsuleFooterPlan
  (new, IntentUi.kt) is the ONE builder of
  capsuleCardPlan(capsuleCardCandidates(...))
  from live state — the composable renders
  from it and the swipe cycles over it, so
  the two can never disagree. The registry
  rules are untouched: producer-backed
  types only, per-type floors (below-floor
  types omitted entirely), at most one per
  type, strongest-first.
- Selection. CapsuleIntentState gains
  selectedType (beside the other capsule
  selection state) and swipeType(dir),
  which advances it via the new pure
  capsulePlanSwipeTarget — capsuleSwipeTarget
  (HomeData.kt, the bubbles' own looping
  target) over the plan — with
  swipeCardInGroup's bookkeeping (hold the
  expansion, clear the auto-minimise, note
  the live interaction, haptic; expanded
  mode only). The displayed type resolves
  via the new pure capsulePlanDisplayed —
  capsuleGroupDisplayed's fallback pattern:
  the selection when still planned, else
  the plan's first type.
- One surface. CapsuleIntentCard renders
  ONE footer surface showing only the
  selected type's existing card body
  (CapsuleForNowAppCard / BrowsingForNowCard
  / MorningBriefingCard, bodies unchanged),
  in a Row mirroring CapsuleBubbleCard:
  CapsuleDots(plan.size, indexOf(displayed))
  composed beside it ONLY when plan.size > 1,
  on the dock-opposite side (CapsuleDots is
  now shared — no longer MainActivity-private).
- Wiring. The footerModifier's onVertical
  now calls CapsuleIntentState.swipeType;
  onEdge/onAway stay swipeOutToPancake —
  identical to the notification bubbles,
  the settled gesture language. The column,
  the cap, the tracker, the thresholds and
  every notification path are untouched.
- Plan sizes. ≥2: one card, dots, vertical
  swipe cycles types (loops). 1: lone card,
  no dots, vertical swipe no-ops
  (capsuleSwipeTarget returns null at
  count 1) — a lone notification bubble's
  exact behaviour. 0: SideIsland passes a
  NULL footer (the bubbles' own pattern —
  liveContent/normalContent are null when
  their group has no displayed event), so
  no empty purple shell renders and no
  invisible swipe target remains in the
  column; pre-v204 an empty plan still
  composed a footer Box carrying the
  tracker. CapsuleIntentCard also returns
  early on an empty plan, as before.
- Named side effect (intended): the
  morning briefing's shown-marking happens
  in its card's composition (composing IS
  the showing); under the one-card shape
  the briefing composes only when it is
  the DISPLAYED type — i.e. when it is
  actually on screen — where pre-v204 it
  composed (and marked shown) whenever it
  was anywhere in the stack.

Guarantee (structural, per the diagnosis):
while the column has scroll range, nothing
can fire on the footer exactly as for the
bubbles; at the limit, Vertical can only
cycle the For now card's own types, and no
vertical scroll can reach a retract path
through the footer again. The only retract
left on the card is Edge/Away — the
deliberate horizontal swipe-out the
notification cards also carry.

Executing tests (V204Test, Section 1
group, 7 tests): the REAL
CapsuleSwipeTracker (threshold
CAPSULE_EXPANDED_SWIPE_THRESHOLD_DP) wired
through the modifier's own action mapping
(Edge/Away → pancake counter; Vertical →
the REAL CapsuleIntentState.swipeType over
live state, the V104 state-driving
pattern), the REAL plan builders and the
REAL target: (a) plan sizes 0/1/2 resolve
from live state (incl. the v198 rule — a
dismissed pick suppresses only FOR_NOW);
(b) the displayed fallback (selection
present / selection left the plan / none /
empty plan); (c) swipeTarget loops both
ways and no-ops at size 1 / empty / dir 0;
(d) THE FAULT STREAM: a limit-residual
pure-vertical drag fires VerticalUp,
cycles the footer's own type
(browsing -> app pick, then loops), and
the pancake counter stays 0 across
repeated cycles both directions — a
vertical stream cannot reach
swipeOutToPancake through the new wiring;
(e) a horizontal-dominant stream still
fires Edge and pancakes (bubble parity),
selection untouched; (f) a one-type
footer's vertical fire changes nothing;
(g) source pins: the footer block calls
swipeType and no longer names
swipeCardInGroup; the dots gate on
plan.size > 1. What does NOT execute in
the harness: the Compose layout itself
(which card body draws) — the
plan/selection state the composition
reads is what the assertions read.

## SECTION 2 — overlay geometry DiagLog
## (instrumentation, NOT a fix)

Diagnosis (Part B): the overlay composes
the identical CapsuleRoot, takes a native
touch stream while expanded (proxy parked
in every kind since v203), and its window
syncs are diff-gated — all proven. The one
extra moving part home lacks is the
machine/setPhase geometry driver standing
between IslandState.mode and the sheet
window, re-derived by refresh() on EVERY
IslandState change — including the
notification reposts that arrive during an
expanded episode over a live app (Barney
18:45: on the overlay even the notification
cards' internal scroll-through fails).
Leading suspect, honestly labelled
UNPROVEN: an applied-geometry flap
mid-drag — one refresh re-deriving a
non-Expanded applied state would make
syncWindowParams actually differ, the
sheet would shrink under the finger, and
the drag would die for notification and
For now cards alike.

What shipped (evidence-gathering only):
- syncWindowParams gains an optional
  diagVia tag, passed ONLY by the two
  visual-window call sites ("settle" from
  onDriverSettled, "setPhase" from
  setPhase). The proxy window's syncs pass
  none and are never logged. When a tagged
  call gets PAST the v163 diff gate — i.e.
  it will actually apply a change — while
  IslandState.mode == Expanded, one entry
  is written BEFORE the params mutate:
  overlayGeometryDiagLine (pure, DiagLog.kt)
  records old -> new width/height/x/y plus
  the trigger context available at the
  site (via, machine state/applied,
  overlayPhase). No condition, threshold,
  geometry or timing anywhere in the
  overlay changes; the log call itself is
  wrapped so it can never throw into the
  sync path.
- The launcher had no diagnostics log to
  land this in: v125 removed the old one
  (a SharedPreferences ring, purged at
  startup) leaving only the crash log.
  v204 adds a minimal DiagLog (new file):
  append-only lines in
  files/diag/diag-log.txt, capped at the
  newest 200 lines, never throws, mirrored
  to logcat under the tag BookDiag. The
  safe screen's "Share crash log" now
  appends the diag tail, so the §49 pass
  can be read off the device. This is
  instrumentation plumbing, named as such
  — it is not a diagnostics feature and
  it surfaces nothing in Settings.
- Reading the §49 result: NO entry after
  an expanded pass over a live app clears
  the geometry-flap suspect (the sheet
  never resized while Expanded — the hunt
  moves to the diagnosis's suspect 2, the
  pointerInput(eventKey) detector restart).
  An entry CONVICTS it, and the fix shape
  is already named by the diagnosis: the
  landing-gate pattern applied to the
  expanded episode — hold applied-geometry
  changes while a touch stream is active
  in the sheet — in a later,
  separately-reported build. It is
  deliberately NOT in this one.

Executing tests (V204Test, Section 2
group, 2 tests): the pure line carries the
whole record (prefix, via, old -> new
geometry, machine states, phase); source
pins hold the gating (tag defaults null,
exactly two tagged call sites, the
Expanded check and the DiagLog write
inside syncWindowParams). What does NOT
execute: the Android window application
itself — by design; the entry exists so
the DEVICE records it.

## Gates

- Build: BUILD SUCCESSFUL (offline,
  local-repo init script, lintVital
  excluded — pre-existing, not in the
  offline cache). Tasks: assembleRelease,
  bundlePlayRelease,
  compileReleaseUnitTestKotlin.
- Suite (manual JUnitCore; the Gradle
  test executor NPEs in this environment,
  pre-existing): 731 run / 12 failures —
  the failure set is IDENTICAL to the
  v203 baseline's 12 (LogicTest
  noUntranslatedTrKeysV60; V136Export
  sourceScan; V160
  pairedDeviceLastVerifiedRoundTrip;
  V163 visualWindowNeverTouchable;
  V164 x2; V166 capsuleFullyOpaque;
  V168; V170; V177/V178/V179 stale version
  pins), zero new. Run-count delta vs
  v203's 722 is exactly +9 (V204Test),
  nothing deleted. V204Test standalone:
  OK (9 tests).
- Artefact proof: aapt badging reads
  versionCode 210 / versionName 0.204.0
  on the shipped APK; its dex carries the
  Section 2 literals ("overlay-geometry
  applied while Expanded", the BookDiag
  tag, the diag-log filename) and the
  capsulePlanDisplayed symbol (method
  names such as swipeType are R8-renamed
  in the release dex, as in prior builds).
- Signing cert b0421d87...25abc verified
  via apksigner on the shipped APK —
  identical to v203; direct install-over.
- APK book-launcher-v204.apk 6,767,193 B
  SHA-256 37df3716...1d31; AAB
  book-launcher-v204.aab 6,960,271 B
  SHA-256 22312d7d...9f40. Artefacts in
  the main repo's out/ (fold-duo-launcher).
- Changelog: in-app entry EN + HU at the
  top of changelogEntries; CHANGELOG.md
  entry above v203's; CURRENT_VERSION_CODE
  209 -> 210 and app/build.gradle.kts
  versionCode/versionName bumped to match
  (both, per the v203 catch).
- Branch: v204 is committed on the v202
  branch in the fold-duo-v202 worktree, on
  top of 8f64ed9; nothing else merged in.
  DEVICE-UNPROVEN — §49 is the acceptance
  test, one check per section.

# Boo(k) Launcher handover - v203 (0.203.0 / 209)

Three separately-reported sections — the
three diagnosed capsule divergences from
the capsule-overlay-divergence audit
(25 Dec), one per audit question, each with
its own executing tests so verdicts stay
attributable: RETRACT (Q1, the landing),
SWIPE (Q2, the proxy), STACK (Q3, the cap
inputs). Nothing else is in this build:
no icon edge-turn (the v202 named
deferral stays deferred), nothing
undiagnosed, nothing outside the capsule.
Base: the v202 branch tip (b2339ab).
DEVICE-UNPROVEN. Barney's device checks
(morning test plan §48) are the acceptance
tests, one per section; this build does
NOT claim any of the three is fixed.

## RETRACT — the sheet shrink waits for
## the landing, not the flag

Diagnosis (audit Q1, confirmed): v202 made
the retract DRIVER one shared
implementation, but the overlay's shrink
decision still hung off the driver's
isRunning falling edge (MainActivity
running report → IslandOverlay
.onMorphRunningChange → onDriverSettled →
machine.settle) and applied synchronously
via syncWindowParams. isRunning is
bookkeeping, not presentation: the window
shrank in the same beat the animation
completed, before the final squash frames
were presented in sheet geometry — the
still-scaled stack flashed once inside the
small window (the detached thumbnail in
Barney's A/B video, ~24.5s) and the tail
was never drawn. Home cannot fail this
way: its window never moves.

Fix: new pure CapsuleLandingGate
(MotionEngine.kt). The Morph settle that
shrinks the sheet now needs BOTH halves,
in either order: (1) the driver completed
(the falling edge, as before), and (2) a
PRESENTED frame of the minimised branch.
The presented signal is real, not a timer:
SideIsland's minimised branch reports its
layout through CapsuleRoot's new
onMinimisedBranchLaidOut callback (fired
from the same onSizeChanged that feeds
the retract's size recorder — during an
intercept retract that branch is composed
only at the landing flip, so the report
IS the landing), and the service converts
it with View.postOnAnimation on the sheet
root: the callback runs on the next
frame's animation beat, so the frame
carrying that layout has been presented
by the time it fires. onDriverSettled
returns BEFORE machine.settle while the
gate holds; the held settle re-enters
from the presented-frame callback and
applies through the unchanged path below.
setPhase resets the gate whenever
machine.goTo starts a real transition, so
no stale half-signal can release a later
settle early; a Morph settle that applies
also resets it. Home path untouched (the
callback defaults to a no-op; home's
window never shrinks). Expand untouched.

Named edges, deliberately as they were:
the RetractMorph fallback (born-expanded,
no recorded sizes) — its minimised branch
genuinely lays out and presents before
its driver completes, so the gate
releases in the presented-first order
(pinned by test); a retract first
requested mid-pancake-squash; the
fresh-composition cuts
(raiseAboveTaskbar/rebuildWindows); the
reply-typing exact-rect exception;
notification-arrival mid-morph reflow.

Executing tests (V203Test, Retract group,
3 tests): the REAL CapsuleRetractIntercept
driven to completion under a
BroadcastFrameClock (the V202Test
pattern), composed with the REAL
CapsuleMotionMachine and the REAL gate in
the service's own sequence —
goTo(Minimised) holds applied at Expanded;
driver completion alone (gate
.onDriverCompleted) returns false and
applied is STILL Expanded (the window
does not shrink); the presented frame
(gate.onLandingFramePresented) returns
true; machine.settle(Morph) then applies
→ Minimised. Plus the reverse signal
order and the reset case. What does NOT
execute: the Android window application
itself (syncWindowParams /
updateViewLayout) — the machine's applied
state is the geometry source those calls
consume, and it is what the tests read.

## SWIPE — the proxy parks in every kind;
## the detector gets the native stream

Diagnosis (audit Q2, confirmed): overlay
minimised/pancake touches were
re-dispatched as copies through the touch
proxy (IslandOverlay's forwarding
listener); the visual view's inner
consumers (the pill's combinedClickable
rows) read the copy in the main pass
before the surface-level detector, leaving
slow moves already consumed — and the
v198 detector aborts outright on a
consumed move (MainActivity, scroll-wins
discipline). Slow ordinary swipe-outs
died before the 26dp threshold; only
deliberate fast ones survived. Home's
detector receives the native stream and
fires at any speed.

Fix (the audit's smallest change):
capsuleProxyParked now returns true for
EVERY CapsuleWindowKind — it was
sheet-only (v199). The visual window is
already touchable with
FLAG_WATCH_OUTSIDE_TOUCH and exact-rect
in the non-sheet kinds, so it takes the
minimised/pancake stream natively,
exactly as the sheet already did when
expanded and exactly as home does. The
reply-typing exception is preserved
verbatim: touchProxyParams still
un-parks the proxy for that span, and
the forwarding / v110 pancake-fallback
listener now serves only it (the
composition's native pancake handling —
the home path — covers the pancake, as
it does at home where no proxy exists).
Outside taps still reach the visual
window as ACTION_OUTSIDE via its own
flag — all the proxy's retract branch
ever re-implemented by hand; the
expanded tap-outside remains the
composition's catcher, untouched.

Supporting changes, each forced by the
fix: (1) the detector's gesture
bookkeeping is extracted VERBATIM into
the pure CapsuleSwipeTracker (Island.kt,
beside capsuleSwipeDecision) and
Modifier.capsuleSwipe is now a thin
pointer adapter over it — same check
order, same consumption points, callbacks
unchanged — so the tested logic is the
shipped logic. (2) touchProxyParams is
split: the exact-rect computation is now
exactRectParams, and visualWindowParams
derives the VISUAL window's size from it
— pre-v203 that derivation read
touchProxyParams and was safe only
because parking was sheet-only; with
parking everywhere it would have
inherited the parked 1x1 and collapsed
the visual window. All other
touchProxyParams callers are the proxy's
own params, where parking is intended.
(3) setPhase mirrors the system-gesture
exclusion rects onto the VISUAL view
whenever the proxy is parked for the
applied kind (expanded already used the
real anchor; minimised/pancake now get
the exact-rect slack anchor) — the
touches moved windows, so the v109
gesture-pilfer protection moves with
them; for Hidden the rect computation
returns an empty list, as it did on the
proxy.

DELIBERATE PIN UPDATE (called out per
the v202 precedent): V199Test
.proxyParksExactlyWithTheSheet asserted
parked == sheet-only — that WAS the v199
rule and v203 supersedes it. The test now
pins the surviving half (the Expanded
sheet span still parks) with the
supersession recorded in its comment;
V203Test pins the new predicate.

Executing tests (V203Test, Swipe group,
5 tests): the REAL CapsuleSwipeTracker
fed (i) a native-stream slow swipe —
unconsumed steps 8/16/24/30dp — fires
Edge past the 26dp minimised threshold;
(ii) the proxied-stream shape — the same
steps with the first move consumed —
aborts on that move and never fires: the
pre-fix fault reproduced against the
production decision logic, and the
post-fix stream is shape (i) by the
predicate pin (capsuleProxyParked true
for every kind; capsuleWindowIsSheet
unchanged, Expanded only). Plus: the
fired tail is inert (no re-fire, a
consumed tail move cannot retro-abort),
and scroll-wins still aborts at the
expanded 14dp threshold (the settled
rule, unchanged semantics).

## STACK — the cap is fed the host pair
## again; Item G's measured pair deleted

Diagnosis (audit Q3): Barney's claim that
the For now cards live in a separate
container is REFUTED in code — the card
is the footer inside the same capped,
scrolling column as the notification
bubbles (Island.kt), on both surfaces.
What was not copied was the cap's INPUTS:
v202 Item G fed capsuleExpandedMaxHeightDp
a measured pair whose height was the
latched WINDOW's root height. The latch
can exceed the display in use (it keeps
its previous value across surface
changes; the window code itself calls an
oversized window harmless because
gravity anchoring tolerates it — true
for anchoring, fatal for a height cap).
The inflated cap meant the stack
"fitted", the column's scroll never
enabled (maxValue == 0), and the bottom
cards — the For now cards, by stack
order — sat off-display with no scroll
to reach them (Barney's 17:20 screenshot).

Fix: CapsuleRoot passes the host pair
straight through to SideIsland again —
overlay: the service's physicalSurfaceDp
(the real display size) + the recorded
anchor, i.e. the v200 inputs; home: the
activity's pair, as it always was. The
measured-pair substitution is deleted
whole: the sheetRootHeightPx /
sheetRootTopPx / sheetStackTopPx state,
both onGloballyPositioned recorders that
existed only for it, the
effectiveSurfaceHeightDp /
effectiveStackTopDp computation, and
capsuleMeasuredStackGeometry +
CAPSULE_MEASURED_ROOT_MIN_DP in
IslandOverlay.kt (replaced by a
do-not-reintroduce note at the deletion
site). The column, the cap formula and
the scroll rule were always shared and
are untouched.

Tests: V202ItemGTest (4 tests pinning the
deleted chooser) is DELETED with the
mechanism. V203Test (Stack group,
2 tests) runs the REAL
capsuleExpandedMaxHeightDp: display
800dp, stack top 100dp — a 750dp stack
exceeds the host-pair cap (692dp side
dock / 582dp bottom) so the column's own
comparison (content − cap > 0, the
maxValue > 0 that enables its scroll)
fires, but does NOT exceed the
latched-900 pair (792 / 682), where the
same comparison stays 0 — the v202 fault
reproduced numerically, the fix shown
against the production function. Plus
source pins: the chooser definition, the
constant and the measured-state names
must not return to either source file,
and CapsuleRoot must pass the host pair
by name.

## Gates

- Build: BUILD SUCCESSFUL (offline,
  local-repo init script, lintVital
  excluded — pre-existing, not in the
  offline cache). Tasks: assembleRelease,
  bundlePlayRelease,
  compileReleaseUnitTestKotlin.
- Suite (manual JUnitCore; the Gradle
  test executor NPEs in this environment,
  pre-existing): 722 run / 12 failures —
  the failure set is BYTE-IDENTICAL to
  the v202 baseline's 12 (LogicTest
  noUntranslatedTrKeysV60 M22; V136Export
  sourceScan; V160
  pairedDeviceLastVerifiedRoundTrip;
  V163 visualWindowNeverTouchable;
  V164 ×2; V166 capsuleFullyOpaque;
  V168; V170; V177/V178/V179 stale version
  pins), zero new. Run-count delta vs
  v202's 716 is exactly the test delta:
  −4 (V202ItemGTest deleted with its
  mechanism) +10 (V203Test) = 722.
  V203Test standalone: OK (10 tests).
- Artefact proof: the shipped APK's dex
  contains CapsuleLandingGate +
  CapsuleSwipeTracker and does NOT
  contain capsuleMeasuredStackGeometry;
  manifest reads versionCode 209 /
  versionName 0.203.0 (an intermediate
  package briefly carried v202's version
  fields from build.gradle.kts — caught
  by the badging check, bumped, rebuilt
  and re-verified before delivery).
- Signing cert b0421d87…25abc verified
  via apksigner on the shipped APK —
  identical to v202; direct install-over.
- APK book-launcher-v203.apk 6,750,809 B
  SHA-256 accf3038…7cbd7; AAB
  book-launcher-v203.aab 6,953,916 B
  SHA-256 80e7fb7a…33b.
- Changelog: in-app entry EN + HU at the
  top of changelogEntries; CHANGELOG.md
  entry above v202's; CURRENT_VERSION_CODE
  208 → 209 and build.gradle.kts
  versionCode/versionName bumped to
  match.
- Branch: v203 is committed on the v202
  branch in the fold-duo-v202 worktree,
  on top of b2339ab; nothing else merged
  in. DEVICE-UNPROVEN — §48 is the
  acceptance test, one check per section.

# Boo(k) Launcher handover - v202 (0.202.0 / 208)

Eight separately-reported sections: the
RETRACT DRIVER (the build's core), ITEM G
(stack geometry), ITEM T (tap routing),
ITEM B (battery), ITEM W (widget host),
ITEM E (edit trap, small fixes), ITEM U
(edit unification) and a NAMING
micro-item — the last seven folded in per
the build-consolidation rule (Barney,
25 Dec), each with its own tests so
verdicts stay attributable.
DEVICE-UNPROVEN. Barney's A/B recording
(morning test plan §44) is the acceptance
test for the driver; this build does NOT
claim the animation is fixed.

## RETRACT DRIVER — the overlay retract IS
## the home retract now, as shared code

Diagnosis (capsule-motion differential
audit, 25 Dec): v200's "same code path"
held only for EXPAND. Home retract since
v199-B was an intercept — a LaunchedEffect
held homeMorphTarget at expanded and
animated homeRetractProgress, a
graphicsLayer squash of the fully-composed
stack into the pill, flipping the morph
target only at landing. Every one of those
gates was home-only: on the overlay the
morph target flipped immediately and the
raw AnimatedContent morph ran — the morph
the v190 investigation frame-proved renders
hold -> cut. The overlay's retract had
never once been the motion Barney compares
it against. That is the strongest
explanation for "exactly the same" across
three architectures (audit H1).

The fix is structural, not a port: the
intercept is extracted into ONE shared
implementation and the home-only state is
DELETED.

- IslandOverlay.kt: CapsuleRetractIntercept
  — the driver. It owns the progress
  Animatable, the passively recorded
  mini/expanded sizes, the held morph
  target, the landed flag, and the layer
  arithmetic (the surviving
  capsuleOverlayTransformScale). Its pure
  decision, capsuleRetractDecision:
  expand -> reset; retract with both sizes
  known -> RetractTransform (target held at
  expanded until progress COMPLETES, then
  landed + target flips — a mid-flight
  reversal cancels inside animateTo, so the
  target can never flip early); retract
  without sizes -> RetractMorph (the
  pre-v199 born-expanded fallback, now
  shared too). rememberCapsuleRetract
  Intercept(expanded, animatorScale) is the
  single composable entry point; its
  duration goes through the same
  a11yAnimationDurationMs policy home used.
- MainActivity.kt SideIsland: the entire
  home-only block (homeMiniSize, homeExpSize,
  homeRetractProgress, homeRetractActive,
  homeRetractLanded, homeMorphTarget and the
  homeSurface-branched effect) is gone. Both
  surfaces now run updateTransition on
  retract.morphTarget, one graphicsLayer
  reading retract.layerEngaged /
  layerScaleX / layerScaleY, one landingSwap
  rule, one pair of size recorders calling
  retract.recordSize. The morph's reported
  "running" is now morphTransition.isRunning
  || retract.progress.isRunning on BOTH
  surfaces — the overlay machine's sheet
  shrink therefore provably waits out the
  retract squash (v199/v200 only ever saw
  the morph's own running flag there).
  The old surface gate capsuleHomeRetract
  UsesTransform is renamed
  capsuleRetractUsesTransform — there is no
  home-only gate left to name.
- Expand is UNTOUCHED on both surfaces:
  the intercept's expand branch only resets
  state and snaps progress to identity; the
  morph's expand spec, swap timing and
  content are byte-identical to v200.
- The v200 deletion note is extended in
  code: no surface-specific retract driver
  of ANY kind may be rebuilt — the v198
  overlay transform driver stayed deleted,
  and the prohibition now covers
  re-implementing the intercept per surface.

H6 (audit §1 route 2) — the pancake freeze:
CapsulePancakeTransition's showExpanded
could freeze at its pre-squash value while
the pancake squash was in flight. If a
RETRACT was the transition underneath, the
freeze delivered "expanded" against the
retract's own target and could flip it back
and cancel it. New pure rule
capsuleShowExpanded (IslandOverlay.kt),
driven by a deliveredExpanded state in the
transition: while pancaked, an inner
transition still RUNNING toward retracted
delivers the live target (expanded=false),
so the retract completes and the existing
squash gate then squashes the pill; with
nothing inner running, the designed
direct-squash freeze (delivered value) is
unchanged; an expand in flight keeps the
freeze byte-identical — expand untouched.

Edge routes deliberately LEFT (named per
the brief):
1. A retract first REQUESTED while a
   pancake squash is already in flight
   still waits for that squash to settle
   (the v143 one-driver-at-a-time gate).
   Delayed, never frozen — no retract is
   in flight for the freeze to cancel.
2. Fresh-composition cuts (audit §1.1:
   raiseAboveTaskbar / rebuildWindows are
   born at target with no transition) —
   untouched.
3. The reply-typing exact-rect exception
   (audit §1.4) — untouched; the intercept
   lives inside SideIsland, so the sheet
   model and its IME exception stand.
4. Notification-arrival mid-morph reflow
   (audit §1.3) — untouched.

REGRESSION PIN (the "never again"
requirement): V202Test.homeOnlyRetractState
IsGone scans EVERY main source file and
fails the build if any of the six home-only
state names — or the old gate name —
reappears; sharedInterceptExistsAndIs
DrivenOnce pins the intercept's existence,
its freedom from any "homeSurface" branch,
and its single call site in SideIsland.
State tests drive the REAL intercept under
a BroadcastFrameClock: retract holds the
morph target at expanded with the layer
engaged until progress completes, then
flips + lands; a cancelled (reversed)
retract never flips the target; a
born-expanded retract without sizes falls
back to the morph. V202Test: 7 tests.

Preserved (byte-level where claimed):
v199 sheet model (full-screen window only
while expanded, grow-once/shrink-after,
tap-outside consumed as collapse, scroll
wins over tap-outside, reply-typing
exact-rect exception), the anchor/padding
identity from v200, WhatsApp transient
filter + 1000ms dwell (v199 D), Vault
foreground hide (v199 E), v198 displacement
swipes, v197 stack composition, home expand
byte-identical, capsule solid black, the
taskbar window untouched, no version
labels.

## ITEM G — the expanded stack binds to
## the sheet's measured height

Barney's screenshots (25 Dec 14:49): on the
overlay the lowest For now card is cut
mid-body with no internal scroll; home is
fine. Code audit of the cap: the card
column IS capped and scrollable
(CapsuleExpandedBubbles) by
capsuleExpandedMaxHeightDp(dockPosition,
surfaceHeightDp, stackTopDp) — but the
overlay host fed it the PHYSICAL display
height and the RECORDED anchor as the top:
two numbers from different coordinate
spaces (the anchor is recorded by the home
composition, possibly another display,
posture or density — audit §3/H4), so the
cap could overshoot the sheet's real
visible height while looking plausible.

Fix: CapsuleRoot now measures its own
geometry (root box + capsule wrapper
onGloballyPositioned). On the overlay
(!homeSurface) the height/top pair fed to
SideIsland is chosen by the pure
capsuleMeasuredStackGeometry: the measured
pair (sheet height; stack top WITHIN the
root, same coordinate space, always fresh)
wins whenever the root measured at least
200dp tall; otherwise the host pair stands
(first expanded frame before layout lands,
stale small-window readings). Home is
untouched — the measurement is recorded
there but never fed back; home geometry is
device-proven and stays exactly as it was.

Named limit: the anchor still POSITIONS
the stack (window y / sheet padding). Item
G fixes the CAP, so a stale anchor can
misplace the stack's top but can no longer
push its bottom off screen; anchor
freshness itself (audit H4) is unchanged.

Proof (V202ItemGTest, 4 tests): the
measured pair wins on the sheet; the host
pair is only the fallback (missing
measurement, stale 118dp small-window
reading); an over-tall stack (900dp of
cards) binds and scrolls at anchor
extremes (tops 16/140/300dp, bottom and
side docks, 800dp sheet) with its bottom
never past the sheet's bottom; and the
stale host pair (915dp height, 72dp top)
is shown to overshoot the same stack by
225dp where the measured pair binds.

## ITEM T — minimised tap always expands
## when For now cards exist

Barney (25 Dec 14:51): with ONLY For now
content and no notifications, tapping the
minimised capsule opened the app instead
of expanding to the For now cards. Root
cause, proven from code: the For-now-only
minimised pill (CapsuleIntentMiniPill)
renders the pick as a drag-managed
AppIcon, whose own detectTapGestures onTap
launches the app — and the child consumes
the tap before the pill surface's
expand-on-click ever sees it. With a
notification present the minimised branch
renders SharedMiniBubble (tap expands),
which is why v198 Item 3 looked fixed; the
browsing-only pill (no AppIcon) already
expanded.

Fix: AppIcon gains onTapOverride (default
null — every existing caller launches
exactly as before) and ONE activateIcon()
decision used by all three tap paths
(drag-managed detector, plain
combinedClickable, TalkBack action):
edit mode -> long-press behaviour; override
-> the override; otherwise launch.
CapsuleIntentMiniPill passes the expand as
its override. The routing rule is the pure
capsuleMiniTapExpands(hasEvents,
intentCandidateCount) = hasEvents ||
candidates > 0, beside capsuleCard
Candidates in IntentUi.kt.

Proof (V202ItemTTest, 6 tests): the rule
over the REAL capsuleCardCandidates —
For-now-only expands in all three forms
(app pick, browsing, briefing) with
hasEvents = false; notification-only
expands; mixed expands; a dismissed pick
(candidates empty, no events) never
expands. Source pins: the override exists,
launchFromIcon survives only as the single
activateIcon fallback, and the pill passes
the expand override.

## ITEM B — battery: screen-off gates and
## the ranking trim (audit + addendum)

(1) Taskbar poll (audit S1 — Dávid's live
suspect; the taskbar overlay is enabled on
his phone): the imePoll loop reposted
forever (400ms shown/IME, 1200ms
otherwise, usage query <=1x/2s) with NO
screen-state check. Now: shared screen
state IslandState.screenInteractive, fed
by object ScreenState (Island.kt —
registered once on the application
context by either overlay service, seeded
from PowerManager.isInteractive). The pure
taskbarPollGate(live, screenInteractive):
not live -> Stop (the pre-v202 exit);
screen off -> PauseScreenOff (no repost,
no query); live + awake -> Run (the tick
proceeds byte-identically). ensureIme
Polling never restarts while off, and the
taskbar service owns a screen receiver:
SCREEN_OFF parks the loop immediately
(callbacks removed), SCREEN_ON restarts it
through ensureImePolling. Zero behaviour
change while awake.
(2) Vault watch (audit S2): the v199-E
loop ran the overlay service's whole life
at 700ms with the same missing gate. The
pure vaultWatchTick(screenInteractive,
capsuleShown, suppressionActive):
WaitScreenOff — the loop suspends on the
screen-state flow itself (snapshotFlow
.first { it }): no timer, no query, no
wakeup while off, resuming the moment
SCREEN_ON flips the state; Idle — the
pre-v202 cheap tick; Query — the v199-E
usage-stats query, unchanged. While the
screen is on, every pre-v202 reading
stands.
(3) Notification listener (audit S4):
VERIFIED — ranking-only events DID trigger
a full shade re-parse: onNotification
RankingUpdate called scheduleSeedFrom
Shade (the v103 reconcile), and
seedFromShade re-ran the parse over EVERY
active notification (coalesced to 250ms,
but complete). The trim: the only
ranking-supplied inputs to a row's capsule
visibility are its effective importance
(min of ranking and channel) and its
suspension — the fingerprint
rankingFingerprintMap computes in exactly
the parse's own arithmetic.
capsuleRankingChangedKeys(previous,
current) returns the rows whose
fingerprint changed (or are new); an empty
previous returns every key — the old full
reconcile, so the first update after
connect loses nothing the v103 fix
protected. Vanished keys are excluded
(removals are onNotificationRemoved's
job). The listener seeds only the changed
rows (scheduleSeedRows, same 250ms
debounce; a pending full seed subsumes
rows), and every seed refreshes the
fingerprint baseline. Badge counts still
refresh on every ranking update, as
before.
Proof (V202ItemBTest, 7 tests): both gate
matrices; the changed-keys scoping (pure
churn -> empty, one importance change ->
that row only, suspension flip -> that row
only, new key in, vanished key out, no
baseline -> all keys); source pins that
the poll consults the gate, ensureIme
Polling refuses a dark screen, the
receiver is registered/unregistered and
restarts the loop on SCREEN_ON, the vault
loop waits on the state flow, and the
ranking update no longer calls the full
seed.
NOT gated, per the audit's own ranking:
S3 (two foreground services) is inherent
to the overlay design; S4's per-seed
re-parse of POSTED/REMOVED rows is the
unchanged v124 coalesced path.

## ITEM W — widget host: the distort layer
## is removed (Izzy's clipped widgets)

Evidence: audits/widget-host-izzy-2026-
12-25.md — Izzy (Pixel Fold, Play v139):
hosted widgets sliced at their bounds
(photo-strip thumbnails cut top/bottom, a
picture widget cropped at the box). The
host was BYTE-IDENTICAL v139 -> HEAD, so
no existing build fixed it. Mechanism
(audit §1/§3): WidgetView reported a
divided "native" size (footprint /
per-widget scale) to the provider as
min=max; BookWidgetHostView then
re-measured the RemoteViews child EXACTLY
at that native size and scaled it to FILL
the footprint (v73/v74), with a double
hard clip on top. Providers composing for
the size they were told were stretched or
sliced into a different box.

Fix (HQ's direction, implemented as
specified):
- HomeData.widgetFootprintDp: the second
  pair is now the size REPORTED to the
  provider, and it equals the footprint at
  every scale (was footprint/scale). The
  footprint maths itself is unchanged.
- WidgetHost.BookWidgetHostView: the
  distort layer is DELETED — contentScale,
  nativeWidthPx/nativeHeightPx,
  applyContentTransform, the onMeasure
  EXACTLY re-measure and the onLayout
  native re-layout are all gone;
  AppWidgetHostView's own measure/layout
  runs at the footprint. onViewAdded's
  MATCH_PARENT fill stays (the child gets
  the full bounds to lay out in — native
  layout, not a transform). Touch
  interception (page-edit lock, long-press)
  untouched.
- MainActivity.WidgetView: the provider
  options + updateAppWidgetSize now report
  the FOOTPRINT (fractional SizeF, as
  before), min=max as before — the size
  composed for is the size of the box,
  exact by construction (v72's rule). The
  host-view scale setters are gone. The
  size-key options push is unchanged, and
  it IS the posture mechanism now: a fold /
  rotation re-tells the provider the new
  footprint instead of faking it by
  scaling. The rounded-corner clip
  (Compose squircle + clipToOutline) is a
  design feature and stays.
- widgetTouchToNative (v73's pure touch
  mapping for the scaled child) is deleted
  with the mechanism it modelled; touches
  land in the RemoteViews' own coordinates
  natively over the whole footprint.

NAMED CONSEQUENCE (not silent): the
per-widget scale slider's transform zoom
is retired by this fix. There is no
honest native way to render a provider's
composition bigger inside the same box
without a transform — and the transform
is the slicing mechanism. scalePct stays
in PlacedWidget, in stored layouts and in
the picker UI untouched, and it still
drives the built-in Suggested widget's
own Compose content; for HOSTED widgets
it no longer changes rendering in this
build. The honest future form of the
feature is a real size change (span-
coupled re-layout), which is QUEUED, not
dropped — HQ to schedule.

First render (evidence addendum, Izzy's
videos, 25 Dec 16:03): a freshly placed
Beats widget rendered as a BLACK BOX with
only the white 'b' logo — the picker's
preview showed the full widget. Verified
in the flow: at bind time the provider
gets only generic options (widgetOptions:
its own declared defaults, 110–360 x
40–320), so its first RemoteViews are
composed for the wrong box; the real size
was only pushed later by WidgetView's
update block — and under the old host the
wrong-box composition was then
re-measured, scaled and clipped, which is
how everything but the centred logo
landed outside the visible region. Two
placement-time pushes close that path:
(1) HomeWidgetFlow.commitPendingWidget,
right after prefs.addWidget lands the
final span, pushes the footprint options
for the id (pure widgetPlacement
OptionsDp over the same pageMetrics the
placement used) — before the home screen
ever composes the widget; the push is
also the update request the framework
offers (it fires the provider's
onAppWidgetOptionsChanged, so the widget
re-composes for its real box).
(2) WidgetView's factory pushes the same
footprint BEFORE widgetHost.createView,
so a re-created view (posture change,
process restart) never starts from the
bind-time size either; the existing
update-block push then keeps it
fractionally exact. Honest limit: a
provider that composes ONLY in onUpdate
and ignores options changes entirely
cannot be forced by any host API — stock
launchers have the same limit; such a
widget would still start from its
bind-time composition, but it now lands
in a host that lays it out natively at
the reported size instead of scaling and
clipping it.

Surfaces (Barney's clarification,
25 Dec 16:12, as corrected): the Widgets
page is one page of the home pager (page
-2), not a separate entity and not
Discover. Verified in code: there is
exactly ONE WidgetView call site
(MainActivity.kt, the shared page
composable) and every pager page —
page 1, the Widgets page, all other home
pages — renders its placed widgets
through it, with that page's own cell
metrics passed in; BookWidgetHostView is
the only host view. There is no second
sizing path for the fix to miss, so Item
W holds on both surfaces by construction.
Izzy's evidence comes from the Widgets
page, so §44 still asks for the check
there explicitly (and the queued
placement item inherits the same
both-surfaces requirement).

Placement-bounds note for HQ's separate
edit-mode item (Izzy video 2: drag/resize
overlaps and ghost positions — NOT chased
here, per the brief): Item W does not
change the footprint maths — the
footprint formula, span occupation
(occupiedCells) and placement fitting are
byte-identical; only the size REPORTED to
the provider changed (footprint/scale ->
footprint) plus the host-view internals.
One interaction worth knowing: under the
old host a scaled widget's CONTENT could
visually overflow its span (transform
about the footprint), which can make
neighbouring widgets look overlapped in
edit mode even when their spans are
disjoint; from v202 the drawn content is
always inside the span, so any remaining
edit-mode overlap is purely placement /
drag-ghost logic, not sizing.

Proof (V202ItemWTest, 7 tests): footprint
maths unchanged; reported == footprint
for spans x surfaces x scales 50..200
with the implied child scale factor
exactly 1.0 (the pin); source pins that
the distort layer is gone from the host
view, WidgetView reports the footprint
and keeps clipToOutline, and
widgetTouchToNative is deleted; the
placement-options maths (== the
footprint, min 1) and the two
before-first-draw push orderings
(commit: addWidget before
updateAppWidgetOptions; factory: options
before createView).
Baseline pins updated deliberately (the
old contract, called out): LogicTest
.widgetFootprintMatrix and
.widgetScaledCompositionCentredV74
(renamed widgetReportedEqualsFootprint
V202) and V103Test.widgetNativeDpEquals
Footprint now assert reported ==
footprint; LogicTest.widgetTouchMapping
ScaledV73 deleted with its helper.

## ITEM E — the Widgets-page edit trap,
## small fixes (edit-model audit D1 + D5)

D1: the book-strip edit clamp keyed on
SLOT occupancy (hasDiscoverPage = the left
slot holds anything) while its three
sibling implementations of the v23 rule
keyed on page TYPE — so with a Widgets
left page, after a successful drag to
page 1, snap 0 (the [Widgets, page 1]
spread) was clamped away for the rest of
the edit session (a blocked drop, which
navigates back programmatically, returned
her; success stranded). Fix: the clamp's
decision is now the pure bookEditMinIndex
(HomePages.kt) — pageEdit && slot occupied
&& NOT the Widgets page && >= 2 user pages
— used by BOTH clamp sites (release
target + drag clamp) so they cannot
disagree. Discover in the slot: unchanged.
D5: ensurePlaced's overflow walk advanced
target + 1, so a widget overflowing a
full Widgets page walked -2 -> -1 — the
App Library's code, which has no grid —
and was homed there, rendering nowhere.
The walk now advances via the pure
overflowNextPage (HomeData.kt): pager
order (-2 -> 0 -> 1 -> ...), never -1,
null at exhaustion (the caller falls back
to overflowPage(), which only ever
returns a real user page). Both walk
sites (widgets + pinned icons) use it.
Proof (V202ItemETest, 6 tests): the clamp
matrix (widgets -> 0 at any page count;
Discover variants -> 1; preconditions
unchanged), both-sites wiring, the walk
sequence from -2 visiting only real
pages, and the ensurePlaced wiring.

## ITEM U — Widgets-page edit unification
## (audit §4; Barney: "Do as it's
## necessary to work")

(3) RULE CONSOLIDATION. The v23 exclusion
rule's implementations now all route
through ONE named predicate,
leftSlotIsWidgetsPage (HomeData.kt):
the pager settle-bounce (MainActivity),
the edit-entry turn (HomePages), the edit
frame's discoverLeft (HomePages), the
book-strip clamp (via bookEditMinIndex,
Item E), the Discover visibility gate
(MainActivity's discoverSettledVisible —
same type question), the -2 content
selection in both strip branches
(HomePage vs DiscoverPage), the book
strip's Discover paddings, and the
toolbar's Widget target (via the edit
context, editContextPage). A test pins
that MainActivity.kt, HomePages.kt and
HomeEditToolbars.kt contain no direct
leftPageMode ==/!= "widgets" comparison
any more — the predicate's definition in
HomeData.kt is the only one. Deliberately
NOT consumers: Settings' own mode-value
dispatch (the mode picker list and its
preview in VisualSettings) — it compares
the setting's value to render its own
UI, not to decide anything about page
-2; listed here so the sweep is honest.
(1) DRAG INTO THE WIDGETS PAGE (D3).
widgetEdgeTarget gains the left-slot
type: a leftward edge-dwell from page 0
now yields -2 when the left slot holds
the Widgets page (and nothing exists
left of the slot); without a Widgets
page, every pre-v202 result is
unchanged. DropZones.visiblePages is
now built by the pure dragVisiblePages:
user pages always, -2 only in widgets
mode, the Library never. Its consumers
were checked one by one: the book-mode
visible-hit retarget in
updateWidgetLanding can now land a drag
on the on-screen Widgets page (the fix's
point); the post-drop navigation checks
in HomeDrop (icon drops) and the clock
drop/cancel path now correctly treat an
on-screen Widgets page as visible
instead of navigating away from it;
HomeDrop's screen-edge icon drop only
ever computes user-page adjacents and is
unaffected. The drop itself was already
-2-safe (moveWidgetExact/moveClockExact
gained their -2 cases at v191, audit D2).
ICONS: an icon dragged directly over the
on-screen Widgets page in book mode
already lands there (DropZones.gridAt
hit-tests registered grids with no
visibility filter — unchanged), and the
post-drop checks now agree it is visible.
The icon EDGE-TURN into -2 is the one
sub-piece NOT in this build: the icon
session has no live page field (it
resolves landings from the ghost position
at drop time) and its edge-turn derives
from currentUserPage (>= 0) — a different
mechanism from the widget session's, so
the brief's shared-path condition does
not hold. It is named here as v203
material, not silently dropped: icons
follow the widget rule the day their
edge-turn is session-based.
(2) EDIT CONTEXT CAN BE -2 (D4). The
pure editContextPage (HomeData.kt): in
an edit session with the Widgets page on
screen (the same visibility test the
Widget button already used), the context
is -2; otherwise the current user page.
HomeScreen computes editPage from it and
the toolbar acts on it: Arrange
auto-arranges the Widgets page while it
is being edited (Prefs.autoArrange is
page-generic and was verified to carry
no >= 0 coercion; its overflow goes
through overflowPage(), never -1); the
Apps dialog adds to editPage; the Widget
button targets editPage (same outcomes
as its old open-coded rule); and
Add page / Remove page are DISABLED
while the context is -2 — user-page
management never silently targets a user
page during a Widgets-page edit. Exit is
unchanged: Done closes the session
(closePageEdit prunes empty user pages
and lands on the current user page, as
after any edit).
NOT in this build (HQ's to schedule):
the MEDIUM pieces beyond the brief's
three — none; the brief's three are all
here. The icon edge-turn (above) and
the D6 header/add-entry parity (a
product decision) remain open.
Proof (V202ItemUTest, 7 tests): the
predicate matrix + the no-open-coded-
comparison pin across the three UI
files; the edge-target matrix (into -2,
blocked cases, all pre-existing moves
unchanged); dragVisiblePages (widgets
in, Discover/Library out); the
edit-context matrix; toolbar wiring
pins (Arrange on editPage, page buttons
gated, dialog on editPage).

## MICRO — Settings subtitle + Duo sweep
## (Barney 25 Dec 15:57)

- CHANGED: the Settings header subtitle
  "Foldable launcher, Duo-style" ->
  "Launcher for foldables — and every
  other phone" (MainActivity tr key +
  I18n entry; HU "Launcher összecsukható
  telefonokra — és minden más telefonra";
  the entry's other 18 languages were
  re-translated to the new wording too,
  so no locale keeps the Duo line).
- SWEPT, nothing else found: every string
  literal in the main sources, strings.xml
  and the manifest labels are Boo(k)
  already. FOUND AND LEFT, with reasons:
  CHANGELOG.md's two "Fold Duo" mentions
  sit inside the v139 naming-audit entry
  itself (deliberate historical reference);
  docs/NAMING.md documents the naming rule
  (excluded by the brief); the code
  identifiers DuoGlyph / LocalDuoTheme are
  internal names, not UI strings (and the
  namespace they belong to stays by the
  settled rule); the package name and code
  namespace com.walhsys.foldduo stay, per
  the same rule.

## Gates

- Build: assembleRelease + bundlePlay
  Release + compileReleaseUnitTestKotlin,
  offline with the local-repo init script,
  lintVital excluded (not in the offline
  cache — pre-existing, same as v197-v201).
- Suite (manual JUnitCore — the Gradle test
  executor NPEs in this environment,
  pre-existing): 716 run / 12 failures =
  EXACTLY v200's baseline 12 (LogicTest
  noUntranslatedTrKeysV60 M22; V136Export
  sourceScan; V160 pairedDeviceLast
  VerifiedRoundTrip; V163 visualWindow
  NeverTouchable; V164 x2; V166 capsule
  FullyOpaque; V168; V170; V177/V178/V179
  stale version pins). ZERO new failures.
  New tests: 716 - 673 = 43 (V202Test 7,
  V202ItemGTest 4, V202ItemTTest 6,
  V202ItemBTest 7, V202ItemWTest 7,
  V202ItemETest 6, V202ItemUTest 7, minus
  the 1 deleted widgetTouchMappingScaled
  V73), all passing. V199Test's gate pin
  updated for the rename
  (capsuleRetractUsesTransform).
- Cert b0421d87...25abc (apksigner on the
  shipped APK), direct install-over v201.
- Changelog EN + HU in-app; CHANGELOG.md
  entry above the v201 one (this build was
  rebased onto v201/c0e564c before shipping,
  so v201's Settings dedupe is included and
  the duplicate Support card stays gone).
- Morning test plan §44: the A/B protocol
  (audit) + Item G/T/B device checks.

DEVICE-UNPROVEN — Barney's A/B recording
(§44) is the acceptance test.

---

# Boo(k) Launcher handover - v201 (0.201.0 / 207)

Micro-build, ONE change only: the duplicate
Support Boo(k) card is gone from the Settings
home. Barney flagged it twice (25 Dec 12:50
and again 14:18, screenshots both times):
"Support Boo(k)" appeared as a standalone
card on the Settings home AND as a leaf
inside About & access. The dedupe was queued
for the post-v199 build but v200 was
motion-only, so it never landed until now.

THE CHANGE: the v195 blueprint-L11 footer
block in MainActivity's SettingsScreen (the
standalone Surface card under the categories
list, 44 lines) is deleted. NOTHING else in
MainActivity changes. Support Boo(k) remains
exactly where it canonically lives: the
"support" leaf of About & access in
SettingsTree (subtitle "Voluntary tips via
Google Play - every feature stays free."),
rendering the same SupportBook page via
SettingsCard("about", "Support Boo(k)"), and
settings search still resolves "support" to
about/support (SettingsControl index entry
kept; V195Test pins both, unchanged and
green). The About & access category subtitle
still names Support Boo(k) - it is still
true, it lives there. Version bump only
otherwise: CURRENT_VERSION_CODE 207,
versionName 0.201.0, changelog entry EN+HU
(Changelog.kt + CHANGELOG.md).

EXPLICITLY UNTOUCHED: every capsule, motion
and overlay file and code path - no Island*,
no Capsule*, no Taskbar, no sync code. A
differential capsule-motion audit is running
separately (v200 was device-rejected on
overlay motion); this build deliberately
cannot contaminate it - the MainActivity
deletion is inside SettingsScreen's
categories branch and shares no state with
the capsule.

GATES: Build assembleRelease +
bundlePlayRelease + compileReleaseUnitTest
Kotlin, offline with the local-repo init
script, lintVital excluded (pre-existing
offline-cache gap, same as v197-v200). BUILD
SUCCESSFUL. Full suite (manual JUnitCore,
clean stdlib 2.2.20 first, local-maven +
modules-2 + transforms classpath,
android.jar last): 673 run / 13 failures -
12 are EXACTLY v200's documented baseline
(LogicTest.noUntranslatedTrKeysV60;
V136Export sourceScan; V160
pairedDeviceLastVerifiedRoundTrip; V163
visualWindowNeverTouchable; V164 x2; V166
capsuleFullyOpaque; V168; V170; V177/V178/
V179 versionIs183/184/185). The 13th,
V157Test.pairingCodeRoundTripUnchanged,
passes 8/8 standalone on the identical
classpath and the diff cannot reach it (no
sync/crypto code touched): a full-JVM
kitchen-sink classpath artefact of the same
class as v198's documented V137 note, NOT a
regression from this change. Gate spot-check
(V195 + V198 + V199 + V200 + IntentEngine):
51 tests OK. Cert b0421d87...25abc verified
identical to v200 (apksigner) - direct
install-over. DEVICE-UNPROVEN (test plan
section 41).

Artefacts: out/book-launcher-v201.apk
(6,750,809 bytes, SHA-256 4c9dfb1091fa7fe2
b6a6815ec420f181b7b1629efcafbdb8bcb5ff537
a2da368) + out/book-launcher-v201.aab
(6,942,106 bytes, SHA-256 13d6b01d07a030cd
9ba9f9210b92b152086ae7a1fe87e124e41085829
e738e94).

---

# Boo(k) Launcher handover - v200 (0.200.0 / 206)

Overlay transition becomes the home morph
itself (Barney's 13:21 architecture) + stack
cap fed the physical surface. v199 is
DEVICE-REJECTED on overlay motion + stack
scroll; this section's diagnosis was written
from Barney's video BEFORE any v200 code.

## FRAME-VERIFIED DIAGNOSIS (evidence first)

Source: Barney's screen recording of v199
(1080x1708, 8.62s, overlay capsule over the
Muse app). Frames extracted at 24fps around
the expand (2.4-3.6s) and the retract
(4.2-5.4s) into workspace/ecosystem/
v200-frames/ (expand/ e_001-e_029, retract/
r_001-r_029, overview/ at 4fps). Landmarks
measured programmatically (the Samsung
Capture card's red icon, settled width 92
recording-px; the stack's left edge) and
confirmed on full-res frame reads. All px
below are recording px (ratios and travels
are scale-free).

Settled expanded state (e_017-e_029,
r_001-r_016): stack left edge x=270, top
card's icon at x=294..385 (w=92); four cards
(Samsung Capture, Messenger, Facebook
For now, Boo(k) Browser For now). The
Boo(k) card is clipped mid-body at the
display's bottom edge in EVERY settled
frame - its bottom border never enters the
frame, and nothing scrolls (item b).

EXPAND (e_001-e_016):
- Pill alone until e_011 (2.82s).
- e_012 (2.86s): the stack is ALREADY FULL
  SIZE - icon w=85..92 against the settled
  92, every card at natural height and
  natural text size - but translated ~+210px
  right: stack left edge ~481 against the
  settled 270, so the cards' right side runs
  off the display's right edge (the top
  card's X is cut at the edge). The
  minimised pill is simultaneously visible
  BEHIND the stack's top-left: the pill's
  own window is still drawing it.
- e_013 -> e_016 (2.90-3.02s): left edge
  379 -> 304 -> 276 -> 270 while the icon
  width stays constant (85, 92, 92, 93): a
  pure horizontal translation of the
  UNSCALED stack, ~210px over ~160ms,
  easing out into place.
- No frame shows the stack squashed toward
  the pill's bounds - the v190 transform's
  signature (at progress 0 the stack would
  sit at scaleX ~0.43 / scaleY ~0.07 of
  natural, a thin sliver at the anchor
  corner). The transform's grow-out-of-the-
  pill phase never reaches the screen; what
  reaches it measures as a slide.
- Verdict: TWO-STEP expand - hold on the
  pill, then the full-size stack slides in
  from the right. Not the home morph's
  single in-place motion (clipped
  SizeTransform growing the layout bounds
  out of the pill's rect, content complete
  inside every frame).

RETRACT (r_001-r_019):
- Stack static r_001-r_016 (to 4.83s).
- r_017 (4.87s): stack shifted +42px right,
  icon 336..423 at w=88 (~full width). With
  the transform's top-right origin this is
  scale ~0.94: the first ~6% of the scale
  range already spends ~40px of left-edge
  travel, because the stack's far edge sits
  ~750px from the origin - a corner-anchored
  scale of a wide stack READS as a slide.
- r_018 (4.91s): stack width ~610 against
  the settled ~775 (scale ~0.79), top edge
  pulled up toward the pill's line: the
  stack is converging on the pill's CORNER,
  not squashing into the pill's rect in
  place (the pill is ~330x110; at scale
  0.79 the stack is still ~610x1180, and
  its on-screen centre travels right the
  whole way). HQ's read confirmed: card
  text is cut at the right edge in this
  span - the stack is partially off-screen.
- r_019 (4.95s): stack gone, pill at rest.
  The retract renders exactly TWO
  intermediate frames (~80ms of the nominal
  260ms tween, progress reaching only
  ~0.7-0.75 of the scale range) and then
  CUTS to the pill.
- Verdict: brief scale toward the pill's
  screen corner (reads as a rightward
  slide + clip) + hard cut at ~3/4. The
  pill that lands is the OTHER window's
  content - the pill never left its own
  window (visible behind the stack in
  e_012 and r_018 alike).

CODE COMPARISON (why this is structural):
- HOME (the gold baseline): pill and stack
  are ONE composition in ONE window.
  SideIsland's morphTransition
  .AnimatedContent swaps the two contents
  of the SAME capsuleContent lambda under
  a clipped SizeTransform (260ms
  FastOutSlowIn): the LAYOUT bounds
  interpolate in place, anchored
  TopEnd/TopStart; expand swaps content at
  morph start, retract at morph end
  (capsuleMorphContentSwapDelayMs), so the
  pill appears only at the final bounds.
  There is no translation term anywhere in
  the morph and no window boundary is
  crossed mid-flight.
- v199 HOME RETRACT driver: a graphicsLayer
  scale (capsuleOverlayTransformScale)
  over the morph's natural-size expanded
  content, gated to finish BEFORE the morph
  target flips, landing through an instant
  1ms morph swap. It works on home
  precisely because it never leaves the
  home composition/window - the pill it
  lands on is the morph's own minimised
  content in the same window. It is NOT
  evidence the same arithmetic works
  across a window handoff.
- OVERLAY (v190/v199): a DIFFERENT driver -
  CapsuleOverlayTransformContent
  (IslandOverlay.kt): an Animatable scaling
  a graphicsLayer between two sizes
  measured inside the overlay composition
  (miniSize/expSize), while the pill at
  rest lives in the small exact-rect
  window and the stack in the sheet
  window. setPhase syncs window params and
  only then flips visualExpanded;
  onDriverSettled shrinks the window in
  the beat the driver reports completion.
  The two contents this transform
  interpolates between are never
  co-present in one composition at one
  anchor the way home's are: the pill it
  scales TOWARD is a measurement
  (miniSize), not the pill itself. The
  frames show the consequences at both
  ends - the expand's early tween is
  consumed before the first presented
  stack frame (the first presented frame
  is already full-size and off-anchor),
  and the retract's late tween is
  abandoned at the settle/window handoff,
  the pill popping in from the other
  window. Same hold->cut family the v190
  investigation proved for the pre-v190
  overlay; v190 changed the arithmetic,
  not the architecture. No duration,
  easing or origin tuning of this driver
  can make it the home motion: the home
  motion is a layout animation inside one
  composition, this is a layer scale
  shuttling between two windows.
- This supersedes the scale-math reading
  of the v200 brief's item (a): Barney's
  13:21 requirement (next section) makes
  the overlay transition the home morph
  itself, not a better-matched scale.

## BARNEY'S ARCHITECTURE (13:21) - v200

"We have a full page now, does it not make
it possible to have exact copy of launcher
capsule animation?" - yes, under this
construction, which v200 implements:

- While ANY capsule animation is in flight
  (expand or retract), the pill is a layout
  element INSIDE the sheet composition at
  its screen position, and the whole
  transition is the home composition's own
  morph - literally the home code path:
  SideIsland's morphTransition
  .AnimatedContent over capsuleContent,
  identical driver, identical rects. The
  overlay-only CapsuleOverlayTransform
  Content is deleted; there is no second
  transition path left to drift.
- The small exact-rect window is used ONLY
  at rest (minimised/pancake, no animation
  running). Small -> sheet happens in
  setPhase BEFORE visualExpanded flips
  (the window sync already precedes the
  visual flip there), so the sheet is up
  before the first animated frame.
  Sheet -> small happens in
  onDriverSettled on the settle beat, when
  the morph has landed.
- Why the swap frames are identical (same
  pixels, so the handoff is invisible):
  the composition never restarts - it is
  the same ComposeView and the same
  morph state across the swap; only the
  window params and the root's topPadding
  input change, and they cancel exactly.
  Vertical: sheet - window y = 0, top
  padding = the recorded anchor, so the
  pill's top = anchor. Small window -
  window y = anchor - 14dp slack
  (capsuleExactWindowDimsDp) and top
  padding = the same 14dp
  (CAPSULE_OVERLAY_TOP_PADDING_DP =
  CAPSULE_OVERLAY_TOP_SLACK_DP), so the
  pill's top = anchor again, by the shared
  constants. Horizontal: both windows are
  gravity-anchored to the dock edge
  (TOP|RIGHT/LEFT, x = 0 - the v150-proven
  placement) and CapsuleRoot aligns the
  capsule to that same edge inside, so the
  pill's dock-edge inset is the same
  constant in both geometries. At the
  swap beat the morph is settled on the
  minimised content, so the frame before
  the swap and the first frame after it
  render the same pill at the same rect.
- The morph's running report (SideIsland's
  snapshotFlow over morphTransition
  .isRunning) now reports on the overlay
  too - it previously reported only on
  home, the overlay hearing its transform
  instead. The machine's Morph settle, the
  pancake sequencing and the window shrink
  all key off that one report on both
  surfaces now, exactly as home.
- The v199-B home retract layer stays
  home-only by its existing gates
  (homeRetractActive can only be set on
  the homeSurface path), so the overlay
  morph is the plain morph - no scale
  layer anywhere in the overlay path.
- Pancake/minimised rest paths, the sheet
  window model itself (grow-once /
  shrink-after, tap-outside consumed,
  scroll-wins), the WhatsApp filter +
  dwell, the Vault-foreground hide, the
  v198 swipes, the v197 stack, the solid
  black contract and the taskbar window
  are untouched.

## STACK CAP (item b) - the other input

- The scroll column exists and is shared:
  CapsuleExpandedBubbles caps its Column
  at heightIn(max = capsuleExpandedMax
  HeightDp(dockPosition, screenHeightDp,
  topDp)) and enables verticalScroll
  exactly when the content overflows the
  cap (scroll.maxValue > 0).
- v199 C fixed the topDp input (both hosts
  pass the real anchor). It did not fix
  the screenHeightDp input on the overlay
  path: the overlay host passed
  actualSurfaceDp(), whose source is the
  SERVICE-context WindowManager's
  currentWindowMetrics (currentBoundsPx).
  This project's own v150 finding,
  recorded in IslandOverlay.kt, is that a
  service-context WindowManager's metrics
  are NOT the display in use on this
  foldable - they describe the larger
  inner surface while the capsule sits on
  the cover. With a side dock the bottom
  reserve is only 8dp, so cap = wrong
  (inner) height - anchor - 8 exceeds the
  stack's natural height: maxValue = 0,
  scroll never enables, the column lays
  out into the oversized sheet window and
  the physical screen clips it - exactly
  the settled frames (Boo(k) card cut
  mid-body at the display's bottom edge).
  Home is unaffected: its host reads the
  activity Configuration of the real
  surface.
- v200 fix: the overlay host takes the
  surface dims it hands CapsuleRoot
  (surfaceWidthDp/surfaceHeightDp - the
  cap's inputs) from the PHYSICAL display
  (DisplayManager default display real
  size) via the pure capsulePhysical
  SurfaceDp chooser, falling back to
  actualSurfaceDp() when the read is
  unavailable. Window sizing itself stays
  on the v150-proven gravity/latch path:
  an oversized sheet window is harmless
  once the composition caps the stack to
  the physical screen, because the stack
  is top-anchored and the cap - not the
  window - now bounds it. The cap formula
  is unchanged: cap = physicalHeight -
  stackTop - reserve, so the scroll
  region is exactly the space between the
  stack's top and the screen's bottom
  (minus the reserve) in BOTH hosts.
- PLATFORM CONSTRAINT, named rather than
  approximated: there is no API by which
  an overlay composition can read the
  visible height of its own window as
  clipped by the physical screen - a
  window larger than the display simply
  extends past it. The physical display
  size is the only surface truth
  available to the service, so the cap is
  keyed to it; if a future device reports
  a real size that disagrees with the
  panel in use, the fallback ordering
  (physical first, service metrics
  second) is the seam to revisit.

## GATES / RESULTS

Build: assembleRelease + bundlePlayRelease
+ compileReleaseUnitTestKotlin, offline
with the local-repo init script, lintVital
excluded (not in the offline cache -
pre-existing, same as v197-v199). BUILD
SUCCESSFUL.

Full suite (manual JUnitCore, clean stdlib
2.2.20 first, local-maven + transforms +
modules-2 classpath, android.jar last):
673 run / 12 failures - EXACTLY v199's 12,
every one inside v198's documented
16-baseline (LogicTest.noUntranslatedTr
KeysV60 M22; V136Export sourceScan;
V160 pairedDeviceLastVerifiedRoundTrip;
V163 visualWindowNeverTouchable; V164 x2;
V166 capsuleFullyOpaque; V168; V170 -
superseded-design pins; V177/V178/V179
versionIs183/184/185 stale pins). ZERO new
failures. Test count 668 -> 673 is exactly
V200Test's 5. Gate suites (V187-V196,
V198, V199, V200, IntentEngine, V146/V147,
V153Sync): 144 tests OK. V200Test: 5/5
(driver-gone source scan incl. the
home-arithmetic survival pin; morph report
ungated; swap-identity across anchors
16-140dp; physical-surface chooser;
over-tall stack binds on the physical
height and does not bind on the inner
height - the v199 fault as counterfactual).

Artefacts: out/book-launcher-v200.apk
(6,750,809 bytes, SHA-256 46cc216665029eb6
435ffe80e100b812da69ffa44a069812c20cfeb
73843e32e) + out/book-launcher-v200.aab
(6,731,968 bytes, SHA-256 e3340d72e2294912
6c7e79fd5d15c363729513e8c0dcf5c94b212cdca
37e8b4c). aapt2 badging: versionCode 206,
versionName 0.200.0, package
com.walhsys.foldduo. apksigner: signer
SHA-256 b0421d8782db3a18c90b2b90ed657c
576c070662a61ce9ed6bd0f718adf25abc -
identical to v199, direct install-over.
Changelog EN + HU (Changelog.kt top entry
+ CHANGELOG.md). Morning test plan S40.

DEVICE-UNPROVEN. This build claims only
what the frame analysis + code prove
changed: the overlay transition is now
the home morph code path in one
composition, and the cap is fed the
physical surface. Whether the animation
now reads as the home animation is
Barney's device verdict, not this file's.

# Boo(k) Launcher handover - v199 (0.199.0 / 205)

Overlay sheet re-architecture + smooth home
retract + capped scrollable stack + WhatsApp
filter + Vault-foreground capsule hide, from
Barney's settled design (25 Dec 11:35-11:50 +
the 11:57-12:02 security thread). All five
items built. DEVICE-UNPROVEN. No Play push.
Direct install-over v198 (signer
b0421d87...25abc, identical).

## Item A - overlay sheet (replaces the
window dance)

The expanded overlay now lives in ONE
full-screen window; minimised/pancake keep
the existing small exact-rect window
(v180-proven path, byte-identical params).

- Pure gate: capsuleWindowIsSheet(kind) =
  (kind == Expanded), beside
  capsuleOverlayTransformScale in
  IslandOverlay.kt; capsuleProxyParked(kind)
  is the same span. V199Test drives a real
  CapsuleMotionMachine Minimised -> Expanded
  -> retract-hold -> Morph settle and pins
  the sheet span to the APPLIED Expanded
  span exactly.
- The service mirrors the applied span in a
  sheetActive state: syncSheetActive() runs
  in setPhase right after machine.goTo and
  in onDriverSettled right after
  machine.settle, so the composition flag
  flips in the same beat as the window sync.
  visualWindowParams: sheet branch first
  (kind Expanded && !replyEditing) ->
  sheetWindowParams (full-display latch dims,
  gravity TOP|dock-side, x=0, y=0, same
  capsuleVisualWindowFlags / alpha / blur /
  dim constants); otherwise the exact
  pre-v199 path. touchProxyParams: parked
  branch first (same span) -> 1x1,
  NOT_TOUCHABLE, x=0, y=0; otherwise the
  exact v198 proxy.
- Consequence by construction: during an
  expanded episode the visual window is
  never re-placed. The v198 Item-5 mechanism
  (settle re-placing the window per sync +
  latch re-capture + Samsung gravity inset =
  shrink, flight, bounce) has no mechanism
  left: growth happens once, in the beat the
  phase flips to Expanded (the capsule still
  reads as the pill); the single shrink back
  happens at the accepted settle, after the
  in-window retract has landed.
- Expand/retract run as in-window layout:
  the overlay composes the same CapsuleRoot
  as home; with the sheet up, topPaddingDp
  and the new stackTopDp both come from the
  recorded anchor (capsuleAnchorPx), so the
  stack's physical top is the anchor line in
  both geometries, and the morph/pancake
  drivers are the shared ones.
- Tap-outside: CapsuleRoot's existing
  expanded-state catcher (v165 true-tap
  detector behind the stack) now covers the
  whole screen because the window does;
  taps are consumed as a collapse and never
  reach the app beneath while expanded
  (Barney, settled: a feature). Scroll
  inside the stack still wins (the catcher
  sits behind the stack; the v198
  consumed-move abort is untouched).
- Reply-typing exception (documented in
  code + CHANGELOG): while IslandState.
  replyEditing is true the visual window
  keeps the pre-v199 exact rect - the IME
  lives outside the card and the sheet
  would cover it; the catcher is already
  disabled while replying. A snapshotFlow
  collector on replyEditing refreshes the
  service so the sheet steps down/up on
  reply flips. While the sheet is up, the
  expanded edge-strip gesture exclusion is
  applied to the VISUAL view at the real
  anchor (applyCapsuleExclusion gained an
  optional anchorTopDp; the proxy path is
  unchanged).

## Item B - smooth home retract

Home expand is byte-identical. The retract
now interpolates via the pancake transform:

- SideIsland records both morph sizes
  passively (homeMiniSize / homeExpSize via
  onSizeChanged wrappers around the morph's
  own content branches; read ONLY inside the
  layer lambda - nothing sizes layout or
  window from them, the v189 rule).
- updateTransition now targets a
  homeMorphTarget state on home (overlay
  still targets `expanded` directly). A
  LaunchedEffect(expanded) driver: expand /
  reversal cancels any retract, snaps
  homeRetractProgress to 1 and sets the
  target true (the morph owns the expand
  exactly as before). Collapse with
  capsuleHomeRetractUsesTransform (target
  still expanded, both sizes known) animates
  the progress 1 -> 0 with the morph's own
  driver values (tween
  CAPSULE_MORPH_TWEEN_MS = 260ms,
  FastOutSlowInEasing), then sets
  homeRetractLanded and flips the target
  false; the landing swap uses an instant
  transitionSpec branch (swapDelay 0, size
  tween 1ms) so the minimised content does
  not double-animate. The transform layer is
  a graphicsLayer gated on homeRetractActive
  && homeMorphTarget applying
  capsuleOverlayTransformScale(mini, exp,
  progress) with the dock-edge top
  TransformOrigin - the same arithmetic as
  the overlay pancake. A cleanup effect
  clears landed/active once the landing swap
  settles; the running report now includes
  homeRetractProgress.isRunning so pancake
  sequencing waits out the retract too.
- Fallback: a composition born expanded
  (sizes unknown) flips the target directly
  - the legacy morph cut for that one
  retract. Honest limit, recorded here.

## Item C - capped stack from the real
anchor

CapsuleExpandedBubbles already capped at
capsuleExpandedMaxHeightDp(dock, screenH,
topDp) with overflow-only internal scroll
since M15 - the defect was every host
passing the fixed 72dp default while the
recorded anchor runs 16-140dp, overshooting
the screen bottom by up to ~68dp.
CapsuleRoot gained stackTopDp; Launcher
Capsule passes statusBars inset +
capsuleTopDp; the overlay passes the
recorded anchor (sheet and non-sheet
alike). V199Test pins the arithmetic,
including cap(72) - cap(140) = 68dp at
1000dp height, side dock, 160dp floor.
The ~60px whole-stack jump: with the sheet,
the window never resizes during an episode
and the cap no longer comes from a guessed
top. Honest limit: a card growing still
reflows cards BELOW it inside the fixed
frame (what a shade does); the stack's top
and frame cannot move. No speculative
in-composition pin was shipped.

## Item D - WhatsApp filter + min-dwell

Island.kt, at the IslandState.post /
postSeeded gates (before any surface can
see an event):

- capsuleIsTransientCheckNotification(pkg,
  title, text, isMedia, isCall): packages
  com.whatsapp / com.whatsapp.w4b + the
  exact phrase "checking for new messages"
  (case-insensitive, title or text). Media
  and call events can never match. Real
  WhatsApp messages never match (V199Test
  pins both directions). A match also drops
  any dwell-pending copy of the key.
- General dwell: CAPSULE_NOTIFICATION_
  DWELL_MS = 1000. capsuleDwellApplies =
  NOT isLiveActivity (calls / media / live
  exempt - a ringing phone never waits);
  capsuleDwellPending anchors to the
  event's own postTime (postTime <= 0 never
  pends - synthetic/test events unaffected).
  A genuinely new event is held in
  pendingDwell (never in events, so no
  surface sees it); reposts refresh the
  held copy without restarting the clock.
  scheduleDwellPromotion arms one runnable
  at the earliest deadline; promotion
  re-enters post(), whose gate passes by
  then, so a survivor gets the full
  new-arrival treatment exactly once.
  removeByKey and reconcileWithShade drop
  pending copies - a notification gone
  inside the dwell never surfaces.
- Harness note: the dwell Handler is LAZY.
  The first compile initialised it at
  IslandState class-init, which broke every
  IslandState-touching JVM test (Stub!
  Looper) - 69 failures; lazy init restored
  the baseline exactly. On device the
  handler binds the main looper on first
  use, from listener/main-thread paths.

## Item E - Vault foreground

- IslandState.vaultForeground (visibility
  only - none of the launcher-foreground
  bookkeeping keys off it);
  capsuleOverlayVisible gained a 4th input
  defaulting false, so every pre-v199 call
  site and test reads as before;
  capsuleForegroundSuppresses(pkg) pins
  com.walhsys.intentlocker.
- The overlay service polls only while it
  could matter (overlayPhase != 0 ||
  vaultForeground): vaultWatchLoop every
  700ms reads latestForegroundPackage() =
  the last MOVE_TO_FOREGROUND package in
  UsageStatsManager.queryEvents(now-15s,
  now), try/caught. On a suppression change
  it flips the state and refreshes; the
  composition gate (!vaultForeground) and
  both setPhase visibility calls honour it,
  so the capsule steps aside over Vault and
  returns on leaving.
- Degradation, honest: without the
  usage-access grant queryEvents returns
  nothing and the feature is a silent no-op
  (same posture as the service's other
  usage-stats reads). No new permission is
  requested.

## Preserves (gate)

v198 swipe work (capsuleSwipeDecision,
homeSwipePancaked) untouched; v197 Column
stack + SettingSwitch padding untouched;
v193 registry/gating untouched; v187
categories untouched; v196 shared core
untouched; capsule solid black; taskbar
window untouched (no Taskbar.kt changes);
no version labels; home expand unchanged.

## Tests

Full suite (manual JUnitCore, clean stdlib
first, local-maven classpath): 668 run /
12 failures - every one inside v198's
documented 16-baseline (LogicTest M22;
V136Export; V160; V163 / V164 x2 / V166 /
V168 / V170 superseded-design pins;
versionIs183 / 184 / 185 stale pins). Zero
new failures. (V129 and V137Safety pass on
this classpath - they were harness
artefacts at v198.) Gate suites (V187,
V188-V196, V198, V199, IntentEngine,
V146/V147, V153Sync): 139 tests OK.
V199Test: 13/13 (sheet span incl. a real
machine drive; home-retract transform gate
+ scale arithmetic; stack-cap arithmetic
incl. the 68dp overshoot pin; WhatsApp
match / real-message non-match; dwell
applicability + postTime anchoring; Vault
package + visibility gate).

## Artifacts

- out/book-launcher-v199.apk - 6,750,809 B
  SHA-256 9298b781ef97f9ca5e5b00def26c0ee67
  fa602bbfa366cfd0b2a2c3e77330aab
- out/book-launcher-v199.aab - 6,948,530 B
  SHA-256 09160a3e7e48821946d6ab0562eab9eb
  7a94861b5cca8270f07bff7d0db07030
- aapt: com.walhsys.foldduo, vc 205,
  0.199.0; signer b0421d87...25abc identical
  to v196-v198 - direct install-over.
- Lint excluded (not in the offline cache -
  pre-existing).

DEVICE-UNPROVEN: the sheet's real behaviour
(full-screen touchable window over other
apps, tap consumption, Samsung gravity),
the home retract's feel, the dwell timing
against real WhatsApp behaviour, and the
Vault watch loop's usage-stats latency all
need Barney's device. Morning test plan
section 39 (section 38 was taken by the
Browser v0.9.28 entry).

---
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

---

## v214 SIGNING CORRECTION (26 Dec 2026, HQ corrective task after Play rejection) — the v214 signing addendum's conclusion was WRONG for Play and is replaced by this section

**What happened.** The v214 bundlePlayRelease AAB (pin-signed under the v214 "reconciliation") was uploaded to Play and REJECTED verbatim: *"Your app bundle is expected to be signed with the certificate with fingerprint SHA1: 2F:05:63:FF:69:6A:9C:B6:AA:BE:F0:FD:B0:A9:83:6F:E4:FA:C4:69 but the certificate used to sign the app bundle that you uploaded has fingerprint SHA1: 85:F2:4F:72:2B:A9:FD:94:53:36:B4:A9:1F:87:81:9C:5D:5B:F2:FF"*. The rejected draft was discarded; nothing live broke (v139 remains the live Closed Alpha build).

**The root cause — one certificate, two hash algorithms, mistaken for two keys.** The "true upload keystore" was never missing and is not a third keystore. `signing/upload.keystore` (alias `book-upload`) IS Play's registered upload key: its certificate prints **SHA1 2F:05:63:FF:69:6A:9C:B6:AA:BE:F0:FD:B0:A9:83:6F:E4:FA:C4:69** — exactly the fingerprint Play expects — and **SHA256 7E:04:7E:DA:AF:EB:32:10:6C:D3:B9:D3:EB:23:28:1A:B9:B0:97:EC:5D:F2:70:7C:1E:1C:71:E3:83:14:0B:46**. The `7E:04:7E:DA…` value flagged since v213's HANDOVER as a mismatching keystore cert is the upload certificate's **SHA-256**, while Play states its expectation as a **SHA1** — the same certificate compared across algorithms. The acceptance-history inference behind the reconciliation was also wrong: the shipped Play AABs were never pin-signed. Verified by execution on the artefacts: `out/book-launcher-v131.aab` and `out/book-launcher-v139.aab` are both signed SHA1 2F:05:63:FF… / SHA256 7E:04:7E:DA… (the upload key); the pin-signed AABs of v210–v213 were bundleRelease outputs that were never uploaded, which is how the false inference survived. Search record (no third keystore exists): every `*.keystore`/`*.jks`/`*.p12`/`*.pkcs12` under `/home/hatch` was enumerated — the only Launcher keystores are `signing/debug.keystore` (the pin: SHA1 85:F2:4F:72…, SHA256 B0:42:1D:87…25abc) and `signing/upload.keystore` (above); both worktrees' copies are byte-identical (md5-verified).

**The two-channel truth (durable).** release/sideload artefacts sign with the PIN (`signing/debug.keystore`, SHA1 85:F2:4F:72…) — correct for sideload only, rejected by Play. Play bundles sign with the UPLOAD key (`signing/upload.keystore`, SHA1 2F:05:63:FF…) — Play only. The channels are never unified.

**The config fix** (commit `f569812` on branch `v202`, `app/build.gradle.kts`): the `playRelease` build type once again overrides its inherited signing with the `upload` config (gated on `signing/release.properties`, else unsigned — the exact pre-v214 wiring), and the v214 reconciliation comment block is replaced with a two-channel note recording both keys with BOTH fingerprints each, plus a fingerprint note at the `upload` signing config. The `release` build type is untouched and still pin-signed.

**The rebuilt v214 Play AAB.** Built `:app:bundlePlayRelease` from a scratch worktree at commit `f569812` (v214 content + this signing fix only; versionCode 220 / versionName 0.214.0 unchanged — verified in the built bundle manifest), with the same lint-vital exclusions as the v214 build (the pre-existing environment lint crash). Output copied to `out/book-launcher-v214-play.aab` — **7,010,141 B, SHA-256 `ee726c30c8e3d07733c1fe80b12fa20f794e5697ffbb4916087a152dc62b7f7e`, signer SHA1 2F:05:63:FF:69:6A:9C:B6:AA:BE:F0:FD:B0:A9:83:6F:E4:FA:C4:69 (keytool-verified on the final file)** — the fingerprint Play expects. The pre-existing pin-signed bundleRelease AAB remains `out/book-launcher-v214.aab` (6,870,554 B, SHA-256 `32aa3cb4c4d5702566a985680b93a64d387d3aacb85329bb67feb28b51ac417b`, signer = the pin) — do NOT upload that one to Play. The v214 sideload APK is untouched (SHA-256 `0ad43019ebd156ae969cd7e841872587cf7c836903c5095439c188af1fa135c2`, apksigner-verified pin: SHA-256 b0421d87…25abc / SHA-1 85f24f72…).

**Coordination note.** This correction (commit `f569812` + this addendum) landed on branch `v202` while the v215 build is in flight in the same tree: the v215 builder inherits the corrected signing config — its Play AAB must come from `bundlePlayRelease` (upload key), its sideload APK from `release`/`assembleRelease` (pin), as before v214.
