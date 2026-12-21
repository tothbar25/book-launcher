# Boo(k) Launcher — Privacy Policy

Last updated: 21 December 2026. Applies to Boo(k) Launcher
(`com.walhsys.foldduo`), including Boo(k) Search and Boo(k) Settings.

Contact: tothbar25@gmail.com, or through the project's public issue
tracker at https://github.com/tothbar25/book-launcher/issues — the
Google Play listing shows the same developer contact email.

## Summary

Boo(k) Launcher is a home-screen launcher. It has **no account, no
ads, no analytics and no tracking SDKs**. Personal data it can
access — your apps, notifications, contacts, files, calendar,
coarse location, usage habits and learned interests — is processed
**on your device only** and is never uploaded to us or sold. We
operate no servers that receive your personal data. There is no
diagnostics log: Boo(k) keeps no record of window geometry,
permission state or weather lookups.

## Intent Engine

Boo(k)'s Intent Engine ranks dock smart fill, Suggested apps and
search results on your device. It stores only bounded, decayed
aggregate weights derived from app launches, app order, time of day,
weekday/weekend, recency and which screen/surface you are using.
Habits for slab, cover and inner screens are kept separate. It does
not store search text, notification text, calendar titles, precise
location, page content or a raw event log. There is no account, no
analytics upload and no cross-device sync in this version. You can
pause it, turn it off, forget individual apps, allow suppressed apps
again, or reset it in Settings → Privacy & learning → Intent Engine.
Its profile is excluded from backup, device transfer and Boo(k)
settings export/import.

## Data processed on your device

Only with the permission or setting named, each explained in the
setup wizard before it is requested, each skippable and revocable
in Android Settings:

- **Installed apps** (`QUERY_ALL_PACKAGES`, launcher core
  function): app names/icons are listed, categorised and launched.
  If you choose a third-party icon pack, its icon mapping
  (appfilter) and icon images are read on-device to theme icons;
  nothing is uploaded. Long-press Uninstall
  (`REQUEST_DELETE_PACKAGES`) only opens Android's own uninstall
  confirmation for the app you chose; Boo(k) never uninstalls
  anything silently.
- **App usage** (Usage Access / `PACKAGE_USAGE_STATS`, optional):
  ranks recent/suggested apps and, if learning is on, suggests
  Discover topics. Usage history never leaves the device.
- **Notifications** (notification listener, optional): shown in
  the Live Capsule and as icon dots, with inline reply and media
  controls acting through Android's notification APIs.
  Notification titles + app name may suggest Discover topics if
  that learning toggle is on; message bodies are never used for
  learning, and messaging/mail/social apps are excluded.
- **Display over other apps** (`SYSTEM_ALERT_WINDOW`, optional):
  draws the Live Capsule and the optional taskbar over other apps
  when you enable them. A foreground service
  (`FOREGROUND_SERVICE_SPECIAL_USE`) keeps those user-enabled
  overlays alive; it does nothing else.
- **Accessibility** ("Boo(k) gestures", optional): performs only
  pull-down notification shade / quick-settings and double-tap-to-
  lock global actions, and notes which app is in the foreground
  (package name only) so the taskbar handle can match its
  lightness. It cannot read screen content
  (`canRetrieveWindowContent=false`) and collects no data.
- **Contacts** (`READ_CONTACTS`, optional) and **files/media**
  (`READ_MEDIA_IMAGES`/`VIDEO`/`AUDIO`, `READ_EXTERNAL_STORAGE`
  on Android 12 and below, optional): searched locally in Boo(k)
  Search. Results never leave the device.
- **Calendar** (`READ_CALENDAR`, optional): next event under the
  home clock; upcoming event-title keywords may suggest topics
  if that toggle is on. Titles themselves are not stored.
- **Coarse location** (`ACCESS_COARSE_LOCATION`, optional):
  weather line and, if that toggle is on, your town/area name as
  a local topic. Coordinates are never stored; no precise
  location, no background location, no tracking.
- **Microphone** (`RECORD_AUDIO`, optional): only while you use
  voice search.
- **Biometric / PIN** (`USE_BIOMETRIC`): unlocks the hidden-apps
  vault and locked apps. The PIN is stored only as a hash on the
  device; biometric data never reaches Boo(k).
- **Wallpaper, vibration** (`SET_WALLPAPER`, `VIBRATE`): setting
  your chosen wallpaper and haptic feedback.
- **Purchases** (optional): "Buy the dev a coffee" in
  Settings → About & access is charged through Google Play
  Billing. Google processes the payment; Boo(k) receives only
  the purchase state/token needed to acknowledge and consume the
  coffee, stores no card details, and sends no purchase data to
  us.
- **Learning**: device-learning toggles are **on by default** and
  can be turned off in the setup wizard (before any
  outside-launcher learning runs) or in Settings → Privacy &
  learning. Sources: app usage, notification titles, Boo(k)
  searches (the query itself is not stored), installed apps,
  calendar-title keywords, coarse-location town name, plus
  in-launcher habits (opens, reading dwell, time of day). Every
  learned interest is labelled with its source and removable;
  reset is in Settings → Privacy & learning. Nothing learned
  leaves the device.

Preferences, layout and learned interests are stored in the app's
private storage. Backup is disabled (`allowBackup=false`) and
data-extraction rules exclude everything from cloud backup and
device-to-device transfer. Uninstalling deletes all of it.

**Export / import (your choice)**: Settings → Privacy & learning
→ Your data can export your settings, layout and categories to a
file you pick with Android's file picker (for example Google
Drive, OneDrive or this phone), and import such a file back.
Boo(k) has no account and never sees your cloud credentials; the
file is entirely under your control. The export never contains
your hidden-apps PIN, anything learned, or your search history.

## Data sent over the network

Only requests you trigger or enable, to the named third parties
under their own policies; we receive none of it. Cleartext (HTTP)
traffic is disabled; all requests are HTTPS.

- **Discover / Entertainment feeds**: public RSS feeds (news
  sources for your chosen country edition, Reddit, YouTube)
  fetched over HTTPS. Feed providers see your IP address and the
  feed requested, as with any feed reader.
- **Custom RSS feeds**: feed URLs you add are stored on your
  device and fetched directly from that feed's server.
- **Weather**: coarse coordinates sent to Open-Meteo
  (`api.open-meteo.com`) to fetch the forecast, if location is
  allowed and weather is on. Tapping the weather line opens your
  local forecast directly from those coordinates: in the UK a
  Met Office forecast link containing a geohash of the
  coordinates rounded to about 100 m; elsewhere an AccuWeather
  location search with coordinates rounded to about 1 km.
- **Search**: queries and suggestion requests go to the web
  search provider you choose (Google by default; Bing,
  DuckDuckGo, Brave Search, Ecosia, Yahoo, Startpage or Qwant);
  voice-search audio is processed by your device's
  speech-recognition service (typically Google) when you use it.
  Recent searches are stored on-device only.
- **Article / weather / search links** open in the respective
  app or browser when tapped.

No other network traffic. No advertising ID, no analytics, no
crash-reporting upload.

## Children

Boo(k) is a general-audience launcher, not directed at children,
and collects no personal data from anyone.

## Changes

Material changes will be published at the policy URL and noted in
the app's release notes before they take effect.
