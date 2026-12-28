# Building Boo(k) Launcher on Barney's laptop (BT1995M) — the repeatable route

Trial-proven 28 Dec 2026 against the pushed v225 commit `e234647` (branch `v202`).
Result: **BUILD SUCCESSFUL in 5m 20s** (warm caches) vs ~3h for the same build on
the VM; APK signer verified identical to the VM's v225 artefact (the pin).
One-time setup from bare clone to first build: ~10 minutes.

Machine: BT1995M, Windows 11 Pro, Intel Core Ultra 9 185H (22 logical), 31.5 GB
RAM, user `toth2`. Everything below is per-user — no admin, nothing system-wide.

## Connection (from the VM)

```
ssh -F /home/hatch/.ssh/config laptop <cmd>     # -F is REQUIRED; scp same form
```

- Default remote shell is cmd.exe. Git is not on cmd's PATH — call PortableGit
  binaries by full path, or run Git Bash:
  `C:\Users\toth2\PortableGit\bin\bash.exe -lc "..."`.
- **SSH quirk that cost the trial the most time:** the proxy drops the SSH
  session after ~30 s without output (`client_loop: send disconnect: Broken
  pipe`). Detached/nohup/`start`-launched Git Bash children do **not** survive
  reliably. What works: launch the long job in the FOREGROUND of an SSH session
  with its output redirected to a log file on the laptop; the session drops, the
  process keeps running server-side; poll the log with fresh short SSH calls.
  (cmd-spawned processes like curl and .bat files do survive the drop.)

## Layout — the one non-obvious rule

`app/build.gradle.kts` adds core source dirs as
`../../ecosystem/shared-core/kotlin/<module>/src/main/kotlin`. Gradle resolves
relative srcDirs against the **app project dir** (`…\book-launcher\app`), so the
shared core must sit at:

```
C:\Users\toth2\workspace\book-launcher\        <- the clone (this repo)
C:\Users\toth2\workspace\ecosystem\shared-core\kotlin\   <- the core tree
```

i.e. mirror the VM's `~/workspace/<tree>` + `~/workspace/ecosystem` shape, one
level under a `workspace` folder in the user home. Clone directly into the home
dir (`C:\Users\toth2\book-launcher`) and the core lands one level too high —
the build then fails with hundreds of `Unresolved reference 'bookcore'` errors
(trial run 1 did exactly this; the fix was moving the core, nothing else).

In git, `toolchain` and `signing` at the repo root are **symlinks** to VM paths;
on Windows they check out as small text files. Delete both files and create
real directories in their place (the clone is expected to be dirty in exactly
this way on Windows):

```
toolchain\jdk-17.0.21.1+2\     Temurin JDK 17 (Windows zip)
toolchain\gradle-8.14.3\       Gradle 8.14.3 distribution
toolchain\android-sdk\         Android SDK (see below)
signing\debug.keystore         the sideload pin keystore (copied from the VM)
```

## One-time setup (exact steps, all verified)

1. **PortableGit** (already installed): extract the PortableGit 64-bit
   self-extracting archive to `C:\Users\toth2\PortableGit`. Git 2.56.1.
2. **Clone**: `git clone https://github.com/tothbar25/book-launcher` into
   `C:\Users\toth2\workspace\`, checkout the target commit (v225 = `e234647`
   on branch `v202`; `main` is an older state — do not build it).
3. **JDK**: download the Temurin 17 Windows x64 zip
   (`https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse`)
   — the archive's top folder is literally `jdk-17.0.21.1+2`, the exact name
   `build.sh` expects; move it to `toolchain\jdk-17.0.21.1+2`.
   Verified: `OpenJDK Runtime Environment Temurin-17.0.21.1+2` — same version
   string as the VM's JDK.
4. **Gradle**: `gradle-8.14.3-bin.zip` from services.gradle.org → move the
   extracted `gradle-8.14.3` folder to `toolchain\gradle-8.14.3`.
5. **Android SDK**: `commandlinetools-win-11076708_latest.zip` from
   dl.google.com → move the extracted `cmdline-tools` folder to
   `toolchain\android-sdk\cmdline-tools\latest`. Then, with JAVA_HOME set to
   the toolchain JDK, install:
   `platforms;android-36`, `build-tools;35.0.0`, `platform-tools`.
   Two sdkmanager traps, both hit in the trial:
   - Feeding license answers through a cmd **pipe** starves the prompt (the
     run ends with "Skipping following packages as the license is not
     accepted"). Feed stdin from a **file** instead: generate a file of `y`
     lines and redirect it into both the `--licenses` run and the install run.
   - From another .bat file, invoke sdkmanager.bat with **`call`** — without
     it, control never returns to your script.
6. **Signing**: copy ONLY the sideload keystore from the VM:
   `scp -F /home/hatch/.ssh/config ~/workspace/fold-duo-launcher/signing/debug.keystore laptop:C:/Users/toth2/workspace/book-launcher/signing/debug.keystore`
   (SHA-256 of the keystore file: `8f3d17650ae41dded11b13985b722cdaad2c13a10d960ab218cd7147dddd6d9b`).
   The Play upload keystore and `release.properties` stay OFF the laptop by
   design — the laptop builds the sideload/GitHub channel only, and a
   `bundlePlayRelease` there would (correctly) come out unsigned.
7. **Shared core**: pipe the core tree over the same SSH channel:
   `tar -cf - -C ~/workspace/ecosystem/shared-core kotlin | ssh -F /home/hatch/.ssh/config laptop "tar -xf - -C C:/Users/toth2/workspace/ecosystem/shared-core"`
   (create `C:\Users\toth2\workspace\ecosystem\shared-core` first).
   ⚠ The core is a living tree: v225 was built against core **0.8.0**; the tree
   tar-piped in the trial already read **0.10.0**. The app compiled and
   assembled fine against it, but the core-version pin tests
   (`coreVersionIs080` etc.) fail on the mismatch — for an exact-baseline run,
   sync the core at the version the target commit was built against.

Downloads for steps 3–5 total ~480 MB and took ~100 s on the laptop's own
connection (curl.exe). Extraction with Windows' built-in `tar.exe` is fast;
avoid PowerShell `Expand-Archive` for the JDK zip.

## The build (Git Bash, mirrors build.sh exactly)

`build.sh` is a bash script and its semantics translate 1:1 — same env, same
Gradle invocation, same `--max-workers=1`, same capped `GRADLE_OPTS` (kept
identical for the trial so the timing compares like with like; raising workers
is obvious future headroom on a 22-thread machine). One addition:
`-x lintVitalAnalyzeRelease`, the VM line's standing practice (lint is not
part of this environment's gate).

```bash
cd /c/Users/toth2/workspace/book-launcher
export JAVA_HOME="C:/Users/toth2/workspace/book-launcher/toolchain/jdk-17.0.21.1+2"
export ANDROID_HOME="C:/Users/toth2/workspace/book-launcher/toolchain/android-sdk"
export GRADLE_OPTS="-XX:MaxMetaspaceSize=512m -Xms256m -Xmx1536m -Dfile.encoding=UTF-8"
toolchain/gradle-8.14.3/bin/gradle --max-workers=1 :app:assembleRelease -x lintVitalAnalyzeRelease
```

Differences from the VM build, all deliberate:

- **Dependencies resolve online** (google()/mavenCentral() as declared in
  `settings.gradle.kts`). Do NOT pass the VM's
  `-I toolchain/local-repo.init.gradle.kts` offline-mirror init script — that
  mirror is a VM-only adaptation.
- Run it via the foreground-SSH + log-file pattern above
  (a wrapper .bat that calls bash with output to `C:\Users\toth2\build.log`).

Output: `app\build\outputs\apk\release\app-release.apk`.
Pull it back: `scp -F /home/hatch/.ssh/config laptop:C:/Users/toth2/workspace/book-launcher/app/build/outputs/apk/release/app-release.apk .`

Unit tests run the ordinary Gradle way here — `:app:testReleaseUnitTest` —
the Gradle test executor works on this machine (it dies on the VM, which is
why the VM suite runs through a direct JUnitCore harness instead).

## Trial results (v225 commit, 28 Dec 2026)

- Run 1 (cold caches, incl. all dependency downloads): 4m 01s, failed at
  `compileReleaseKotlin` — the shared-core layout mistake above, since fixed.
- Run 2 (warm): **BUILD SUCCESSFUL in 5m 20s.** APK 7,095,405 bytes.
- Verification vs the VM's v225 artefact
  (`book-launcher-v225.apk`, 7,095,401 B, SHA-256 `4b2a92f5…e61`):
  - **Signer: IDENTICAL** — apksigner cert SHA-256
    `b0421d8782db3a18c90b2b90ed657c576c070662a61ce9ed6bd0f718adf25abc`
    (the pin), SHA-1 and MD5 also identical. The laptop APK installs over any
    v54+ build exactly like a VM-built one.
  - Package `com.walhsys.foldduo`, versionCode 231, versionName 0.225.0. ✓
  - File hash differs (expected): laptop SHA-256 `8d6b81ff…664`. Of 149 zip
    entries, 144 are byte-identical (name + CRC) to the VM artefact. The 5
    that differ: `classes.dex` and `assets/dexopt/baseline.prof` (R8/dex
    output is not byte-deterministic across environments),
    `META-INF/version-control-info.textproto` (embeds VCS state — the Windows
    clone is dirty by design, see the symlink note), and the two
    `META-INF/services/kotlinx.coroutines.*` descriptors (generated text;
    consistent with the +4 byte total size difference).
- Unit tests (`:app:testReleaseUnitTest`, 55 s wall including test compile):
  **989 run** — the v225 total exactly — **957 passed, 32 failed**. The 12
  named VM baseline failures reproduce name-for-name. The other 20 are
  environmental, none in product code: 4 core-version pins (fed core 0.10.0,
  expected 0.8.0 — see the warning in step 7), 15 source-scan tests whose
  file discovery reported `source not found` in the Windows layout, and
  `V222Test.step0PackageParsesVerifiesDecrypts` (signature-check fixture, in
  the same core-version knock-on family).

## Standing workflow (proposal, from the trial)

- The **VM stays the source of truth**: code is written and pushed there;
  the laptop only ever builds pushed commits (or tar-synced trees for repos
  without a GitHub remote — only the Launcher has one today).
- Per build wave: VM pushes → laptop `git pull` + core tar-sync at the
  matching core version → laptop builds with the recipe above → APK pulled
  back to the VM's `out/` folder → VM verifies hash + signer before anything
  is handed to Barney. Verification stays on the VM so the delivery gate
  doesn't move.
- The laptop setup (PortableGit, toolchain, SDK, keystore, core) persists
  between waves; a wave's marginal cost is pull + sync + ~5 min build.
