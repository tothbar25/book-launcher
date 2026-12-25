# Play Console declarations — exact answers (v133)

App: Boo(k) Launcher, `com.walhsys.foldduo`. It is a home-screen
launcher; every sensitive access below is optional, explained in
the setup wizard before request, skippable, and revocable. The
core launcher (home, dock, App Library) works with none granted.

## App visibility — QUERY_ALL_PACKAGES
- Eligible use case: **Launcher** (device search / app management
  also apply).
- Why: Boo(k) is the home app. It must list, categorise, search
  and launch every installed app, show app shortcuts, detect
  newly installed apps, and read user-chosen third-party icon
  packs. No narrower `<queries>` set can enumerate a user's apps
  for a launcher. Package data never leaves the device.

## REQUEST_DELETE_PACKAGES
- Use: long-press an app → Uninstall. Opens Android's own
  `ACTION_DELETE` confirmation for exactly the app the user
  chose; the system always shows confirmation, nothing is
  deleted silently. Core launcher app-management function.

## Usage access — PACKAGE_USAGE_STATS
- Why: recent/suggested apps in the dock and For now widget, Intent Engine ranking,
  and optional on-device learning for Discover topics. Granted
  by the user in Special app access; without it recents fall
  back to apps launched from Boo(k). On-device only.

## Display over other apps — SYSTEM_ALERT_WINDOW
- Why: the Live Capsule (notification/media/call capsule) and
  the optional taskbar draw over other apps, only when the user
  enables them in the wizard/Settings. User-facing overlay,
  dismissible, retracts to an edge pancake. No ads, no
  clickjacking surface: invisible windows are non-touchable.

## Notification listener
- Why: Live Capsule cards (with inline reply/media/call
  controls via notification actions) and notification dots on
  icons. Notification content is displayed on-device only;
  titles may suggest Discover topics only if that learning
  toggle is on (messaging/mail/social excluded, bodies never
  used). Nothing is uploaded.

## Accessibility service — "Boo(k) gestures"
- Why: swipe-down for notification shade / quick settings and
  double-tap-to-lock, via global actions only. Also notes the
  foreground app's package name (window-state events) so the
  taskbar handle matches the app's lightness.
- `canRetrieveWindowContent=false`: it cannot read screen
  content, text, or passwords. No data collection. Prominent
  in-app disclosure in the setup wizard and Settings privacy
  summary; service description string states the same.

## Foreground service — special use
- Two services, both user-enabled overlays:
  `IslandOverlayService` ("Live Capsule notification capsule
  overlay, user-enabled") and `TaskbarOverlayService`
  ("Optional taskbar overlay with dock and recent apps,
  user-enabled"). Subtype property set in the manifest for
  both. They run only while the corresponding overlay is on.

## Photo/video permissions — READ_MEDIA_IMAGES/VIDEO/AUDIO
(+ READ_EXTERNAL_STORAGE, maxSdk 32)
- Why broad access: Boo(k) Search is a device-wide search;
  searching the user's photos, videos, audio and documents by
  name is a core, user-initiated feature of the search screen.
  Optional runtime permission, prompted only for search;
  results are shown locally and never uploaded. A photo-picker
  flow cannot provide name search across the device library.
  If review requires it, the fallback is to scope search to
  documents only — but the declaration position is broad access
  for core search functionality.

## Other runtime permissions (no declaration form, for reference)
- READ_CONTACTS: contact results in Boo(k) Search, local only.
- READ_CALENDAR: next-event glance; optional title-keyword
  learning (titles not stored).
- ACCESS_COARSE_LOCATION: weather + optional town topic. No
  precise/background location.
- RECORD_AUDIO: voice search only while speaking.
- USE_BIOMETRIC, VIBRATE, SET_WALLPAPER, INTERNET, BILLING
  (Support Boo(k) tips via Play Billing): normal/install-time.
