# Boo(k) Launcher handover — v157 (0.157.0 / 163)

Direct update over v156, same package
`com.walhsys.foldduo`, same pinned sideload cert
`b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc`.
AAB is Play-upload-key signed (bundlePlayRelease).
**No Play push** — artifacts in `out/` only.
Home capsule/taskbar baseline untouched.

## Why identity was refused (investigation)

- pairingCode/parsePairingCode: identical launcher
  vs browser (BOOKPAIR1 format, byte-for-byte
  modulo helper names). Not the cause.
- syncEnabled / autoEnabled defaults: ON in both
  launcher (`book_sync` prefs, default true) and
  browser (BrowserStore defaults true). Not the
  cause unless Barney toggled one off (then the
  refusal reason is `paused`, shown calmly).
- Launcher manifest already had `<queries>` for
  both siblings + QUERY_ALL_PACKAGES. The
  browser/Vault side is where Android 11+
  package-visibility filtering can make
  `getPackagesForUid()` / `getPackageInfo()` fail
  to name/see the launcher → `unverified`.
- Second root, in our own code: pending challenge
  was one slot per package. Concurrent HELLOs from
  the same genuine sibling (start kick + Sync
  settings; both apps joining each other) clobbered
  it: first PROVE checked against second nonce,
  slot removal killed the second → repeated
  refusal of a genuine app.

## Coordinated communicator (shared contract)

All three Boo(k) apps, registry `syncService=true`
for every app (Vault is a full peer now):

| App | Package | Provider authority | Cert SHA-256 |
|---|---|---|---|
| Launcher | com.walhsys.foldduo | com.walhsys.foldduo.provider | b0421d87…25abc |
| Browser | com.walhsys.bookbrowser | com.walhsys.bookbrowser.provider | 2136e57d…eb70 |
| Intent Vault | com.walhsys.intentlocker | com.walhsys.intentlocker.provider | 98370290…bccc |

- Bound service: action
  `com.walhsys.ecosystem.SYNC_SERVICE`, class
  `<package>.SyncAppService`, TX_HELLO=1 /
  TX_PROVE=2 (unchanged wire format; PROVE now
  appends the server nonce, old servers ignore it).
- Provider: `call("sync-hello"|"sync-prove"|"ping")`,
  extras `claimedPackage`, `pairingCode`, `nonce`,
  `proof` → reply `code`, `reason`, `pairingCode`,
  `proof`, `nonce`. Ping: presence/capabilities
  only, verified siblings only.
- Client tries provider first (system-supplied
  `getCallingPackage()` is visibility-proof),
  falls back to bound service when the sibling
  doesn't answer the provider contract (null / no
  `code`). Refusal reasons unchanged:
  paused/unverified/bad-identity/proof-failed.
- Server core shared by service + provider;
  pending keyed `claimed|nonce`, old clients
  without nonce echo use latest slot.
- Manifest `<queries>`: both sibling packages +
  both sibling provider authorities.
- Publish + wipe-epoch broadcast go to every
  auto-recognised peer package, not browser only.

Browser/Vault mirrors needed for full effect:
provider with same methods/extras, `<queries>`
for both siblings + authorities, Vault
`SyncAppService` + SYNC receiver, pending keyed
by nonce. Launcher works against older siblings
via service fallback meanwhile.

## Other queued items (nothing parked)

- Capsule overlay hogging touch: expanded region
  bounded to card geometry (surface width via
  capsuleExpandedGeometry + inset; anchor +
  expanded max height + 72dp slack), not
  359dp × full-height. Tap-outside retract
  unchanged (ACTION_OUTSIDE). Home untouched.
- Gesture data hooks: opt-in, default OFF,
  on-device aggregate counts only
  (fired/blocked/cancelled per gesture id; no
  positions/timings/apps), Settings → Gestures
  summary (worst blocked first) + reset,
  describe-it finds it, cleared by Wipe.
- Verified already shipped, not reworked:
  sync settings reorder / Intent Engine home
  (v156), Support Boo(k) tip (v155/156), wipe
  (v156), describe-it deep settings (v147/156),
  browsing suggestions For now (v153), M1 motion
  tokens (v147), expanded capsule width (v147),
  tap-outside retract (v153/156).

## Build

```
GRADLE_USER_HOME="$PWD/.gradle-home" ./build.sh \
  -I toolchain/local-repo.init.gradle.kts \
  :app:testReleaseUnitTest :app:assembleRelease \
  :app:bundlePlayRelease --offline
```

(The `-I` local-maven init script is required
offline; without it the AGP plugin cannot resolve.)

Artifacts:
- `out/book-launcher-v157.apk` (6,570,509 B)
  sha256 0c6c6e3fee652e535344fb50d83249af834b28a6b731dbc14854883ba4d4e5e7
  cert b0421d87…25abc, identical to v156
  (apksigner verified), versionCode 163.
- `out/book-launcher-v157.aab` (6,812,374 B)
  sha256 3d52bd9b54fc8f9d53d17e6e418e647efb5f2f81083c67ae20d71513b88dd96b
  (Play upload key).
Tests: 449 unit tests run manually via JUnitCore
(Gradle test executor NPEs in this environment,
pre-existing); 447 pass, 2 fail on manual
classpath Compose version mix
(createSnapshotMutableIntState NoSuchMethodError,
V129/V138, unrelated). V157Test 8/8. Device proof still needed: install
over v156 with updated Browser + Vault, confirm
Sync page shows both siblings "syncing
automatically" with no refusal log lines, expanded
capsule taps beside/below card reach the app and
retract, gesture stats count when opted in.
