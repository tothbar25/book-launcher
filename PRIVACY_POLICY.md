# Boo(k) Launcher — Privacy Policy (draft)

Last updated: 18 December 2026. Applies to Boo(k) Launcher
(`com.walhsys.foldduo`), Boo(k) Search and Boo(k) Settings.

> Draft for the Google Play listing. Before publishing, host this
> exact text at a public URL, put that URL in the Play Console
> privacy-policy field and in the app (Settings → Privacy & learning →
> Your data), and add a contact email below.

Contact: [add developer contact email before publishing]

## Summary

Boo(k) Launcher is a home-screen launcher. It has **no account, no
ads, no analytics and no tracking SDKs**. Personal data it can
access — your apps, notifications, contacts, files, calendar,
location, usage habits and learned interests — is processed **on
your device only** and is never uploaded to us or sold. We operate
no servers that receive your personal data.

## Data processed on your device

Only with the permission or setting named, each explained in the
setup wizard before it is requested, each skippable and revocable
in Android Settings:

- **Installed apps** (launcher core function): app names/icons are
  listed, categorised and launched. If you choose a third-party
  icon pack, its icon mapping (appfilter) and icon images are read
  on-device to theme icons; nothing is uploaded. App-usage history (Usage
  Access, optional) ranks recents/suggestions and, if learning is
  on, suggests Discover topics. Long-press Uninstall
  (REQUEST_DELETE_PACKAGES) only opens Android's own
  uninstall confirmation for the app you chose; Boo(k)
  never uninstalls anything silently.
- **Notifications** (optional): shown in the Live Capsule and as
  icon dots. Notification titles + app name may suggest Discover
  topics if that learning toggle is on; message bodies are never
  used for learning, and messaging/mail/social apps are excluded.
- **Contacts and files** (optional): searched locally in Boo(k)
  Search. Results never leave the device.
- **Calendar** (optional): next event under the home clock;
  upcoming event-title keywords may suggest topics if that toggle
  is on. Titles themselves are not stored.
- **Coarse location** (optional): weather line and, if that toggle
  is on, your town/area name as a local topic. Coordinates are
  never stored; no precise location, no tracking.
- **Microphone** (optional): only while you use voice search.
- **Accessibility (Boo(k) gestures)** (optional): performs only
  pull-down shade/quick-settings and double-tap-to-lock global
  actions. It cannot read screen content and collects no data.
- **Display over other apps** (optional): draws the Live Capsule
  over other apps when you enable it.
- **Purchases** (optional): "Buy the dev a coffee" in
  Settings → About & access → Buy the dev a coffee is charged
  through Google Play Billing. Google processes the payment;
  Boo(k) receives only the purchase state/token needed to
  acknowledge and consume the coffee, stores no card details,
  and sends no purchase data to us.
- **Learning**: device-learning toggles are **on by default** and
  can be turned off in the setup wizard (before any outside-
  launcher learning runs) or in Settings → Privacy & learning. Sources:
  app usage, notification titles, Boo(k) searches (query itself
  not stored), installed apps, calendar-title keywords, coarse
  location town name, plus in-launcher habits (opens, reading
  dwell, time of day). Every learned interest is labelled with
  its source and removable; reset is in Settings → Privacy & learning. Nothing learned leaves the device.

Preferences, layout and learned interests are stored in the app's
private storage and are **excluded from cloud backup and
device-to-device transfer**. Uninstalling deletes them.

## Data sent over the network

Only requests you trigger or enable, to the named third parties
under their own policies; we receive none of it:

- **Discover/Entertainment feeds**: public RSS/embed feeds (news
  sources, Reddit, YouTube) fetched over HTTPS. Feed providers
  see your IP address and the feed requested, as with any feed
  reader.
- **Weather**: coarse coordinates sent to Open-Meteo to fetch the
  forecast, if location is allowed and weather is on. Tapping the
  weather line opens your local forecast directly from those
  coordinates: in the UK a Met Office forecast link containing a
  geohash of the coordinates rounded to about 100m; elsewhere an
  AccuWeather location search with coordinates rounded to about
  1km. No town-name or location-ID lookup services are used.
- **Search**: queries and suggestion requests go to the web
  search provider you choose (Google by default; Bing,
  DuckDuckGo, Brave Search, Ecosia, Yahoo, Startpage or
  Qwant); voice search audio is processed by your device's
  speech-recognition service (typically Google) when you
  use it. Recent searches are stored on-device only.
- **Custom RSS feeds**: feed URLs you add are stored on your
  device and fetched directly from that feed's server.
- **Locked apps / language**: your locked-app list, PIN hash
  and language choice are stored on your device only and
  never leave it.
- **Weather / article links**: open in the respective app or
  browser when tapped; the weather link includes the rounded
  coordinates/geohash above so it lands on your local forecast.

No other network traffic. Cleartext (HTTP) traffic is disabled.

## Children

Boo(k) is a general-audience launcher, not directed at children,
and collects no personal data from anyone.

## Changes

Material changes will be published at the policy URL and noted in
the app's release notes before they take effect.
