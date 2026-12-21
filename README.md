# Boo(k) Launcher 👻

A native Android launcher for foldables and slab phones, inspired by the
book-style two-page layout and styled to sit comfortably in One UI.

Built and tested on the Galaxy Z Fold 8 and Pixel 10 Pro Fold, with
slab-phone support throughout.

## Highlights

- **Book-style pages** — sliding page pairs on the inner screen, with a
  full-screen layout option; clean home screen, categorised App Library
  on the right page, Discover (news + entertainment) on the left
- **Live Capsule** — minimised notification/media/call capsule that
  retracts to an edge pancake over other apps, with inline reply and
  media controls
- **Dock + taskbar** — side or bottom dock with pinned, suggested and
  recent apps (never duplicated), plus an optional taskbar over other
  apps that mimics the dock exactly and swipes out into the App Library
- **App Library** — automatic categories with manual override and custom
  categories, hidden-apps vault, per-app lock, app shortcuts
- **Widgets & folders** — drag-and-drop page edit, widget scaling,
  squircle widget corners, For now apps widget
- **Intent Engine** — on-device, context-aware ranking for dock smart
  fill, For now and search; cover/slab/inner habits learn separately,
  with reasons, Not now / Don't suggest feedback, pause and reset
- **Search** — predictive device search at the bottom everywhere, choice
  of web search provider, detected AI assistants list
- **Customisation** — themes including Frosted Glass, Material You icons
  and icon packs, icon shapes, background tint, 20 languages
- Setup wizard and optional tutorial; changelog in Settings

## Install

Grab the latest APK from [Releases](../../releases) and install it over
any previous sideloaded version — updates keep your layout and
settings. (A future Google Play install is signed differently and
cannot update a sideloaded copy without uninstalling first; export
your settings in Boo(k) before switching.) Set
Boo(k) as your default home app when prompted.

## Build

Kotlin + Jetpack Compose, minSdk 31, targetSdk 36.

```
./gradlew assembleRelease       # sideload APK (pinned key if present,
                                # direct update over previous sideloads)
./gradlew bundlePlayRelease     # Play AAB (dedicated upload key in
                                # signing/, gitignored; unsigned if absent)
```

Play submission pack (declarations, data safety, listing,
assets, account-only steps): [docs/play/PLAY_RELEASE.md](docs/play/PLAY_RELEASE.md).

## Privacy

Boo(k) works on-device: app categories, suggestions and learning never
leave your phone. See [PRIVACY_POLICY.md](PRIVACY_POLICY.md)
(hosted-ready HTML: [docs/privacy-policy.html](docs/privacy-policy.html)).

## Changelog

See [CHANGELOG.md](CHANGELOG.md).
