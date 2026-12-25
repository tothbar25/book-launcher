# Boo(k) naming audit — Brick 1.4 (v139, 22 Dec 2026)

Boo(k) was called Fold Duo / Foldio / Orbit before
17 Dec 2026. Barney approved cleaning internal names
"if and when it is safe to do so". This is the audit
of every remaining occurrence and the verdict.

## Already clean before v139

- User-visible strings, app label, Settings, wizard,
  tutorial, changelog chrome: Boo(k) throughout.
  No user ever sees the old name.
- Gradle root project: `BookLauncher`.
- Theme: `Theme.Book`. Log tag: `Boo(k)`.
- No class, file or identifier contains FoldDuo or
  Foldio. "Duo" survives only in internal design-system
  identifiers (~450 references) — internal code only,
  never user-facing (feature names like FoldPosture are
  about foldables, not the old product name).

## Must stay forever — externally bound identifiers

These look internal but are stored or referenced
outside the app. Changing any of them breaks real
users silently:

- `applicationId` / package ID `com.walhsys.foldduo`
  — install-over updates, Play identity, data,
  default-home role.
- Code namespace `com.walhsys.foldduo` and therefore
  every manifest component class name
  (`MainActivity`, `SearchActivity`,
  `SettingsActivity`, `LibraryOverlayActivity`,
  `SafeActivity`, `LauncherAlias`, `BookApplication`,
  `IslandNotificationService`,
  `IslandOverlayService`, `TaskbarOverlayService`,
  `GestureAccessibilityService`). Android stores the
  notification-listener and accessibility-service
  bindings as component names; renaming the classes
  would disable the Live Capsule listener and the
  gesture service on every existing phone until the
  user re-enabled them in system Settings. External
  tools (Good Lock, One Hand Operation+, automation
  apps) can also bind these components directly.
  A shim/dual-declaration migration was considered
  and rejected: permanent complexity and duplicate
  component risk for a purely cosmetic gain.
  **Verdict: namespace rename parked permanently.**
- Intent actions
  `com.walhsys.foldduo.action.SEARCH` / `.SETTINGS` /
  `.CAPSULE_REFRESH` / `.CAPSULE_RAISE` — documented
  to users and bindable by other apps.
- Task affinities `com.walhsys.foldduo.library` /
  `.search` / `.settings` — task identity in Recents.
- Static shortcut `fold_duo_search`, its target
  package and target class — pinned shortcuts and
  gesture bindings reference them.
- SharedPreferences file name `foldduo` and every
  key in it — all user settings/layout/learned data.
- Baseline profile class rules — must match the real
  class names above.
- Discover user-agent `android:com.walhsys.foldduo:…`
  — external endpoint identity (Reddit API rules).
- CrashGuard's own-package stack-frame prefix check.

## Cleaned in v139 (safe)

- Stale comments only: baseline-profile header,
  widget log comment, settings/search icon comments
  ("Fold Duo" / "Duo-dark" → Boo(k)).

## Historical — left accurate

- CHANGELOG.md and in-app changelog entries for old
  versions, privacy policy and Play declarations
  naming the package ID, git history, and the
  project folder name on the maintainer's disk
  (`fold-duo-launcher`, not shipped).
