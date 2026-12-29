# Data safety form — exact answers (v133; v232 addendum below)

- **v232 addendum (Place cards):** the app now also declares
  ACCESS_FINE_LOCATION, ACCESS_BACKGROUND_LOCATION and
  RECEIVE_BOOT_COMPLETED. Precise location is processed
  **on-device only** — it is compared against places the user
  saved on their own Wallet cards and is never stored, never
  synced, never transmitted and never shared; it does not
  change the "No data collected, no data shared" answers.
  Both location permissions are optional and requested in
  context from Settings › Live Capsule › Place cards; the
  feature degrades honestly without them. The Play Console
  permissions declaration for background location is Release's
  console-side step at submission.

- Does your app collect or share any of the required user data
  types? **No data collected, no data shared** by the developer:
  no servers, no account, no analytics/ads SDKs.
- Data processed on-device only (not "collected" per Play's
  definition, as it never leaves the device): installed apps,
  app usage, notifications, contacts, files/media names,
  calendar, coarse location, learned interests, Intent Engine aggregate weights/feedback, layout/prefs. No cross-device Intent Engine sync in v133.
- User-initiated third-party requests (disclosed in the privacy
  policy; the developer receives none of it): Discover RSS
  feeds, Open-Meteo weather (coarse coordinates), the user's
  chosen web search provider (queries/suggestions), voice
  search via the device speech service, Google Play Billing
  for optional coffee tips. Answer the "shared" questions
  consistently: these are transfers the user directs to third
  parties for the feature they invoked; if the form's wording
  at submission time requires listing them, list: approximate
  location (weather), search queries (search provider) — both
  "shared, not collected, user-initiated, optional".
- Is all user data encrypted in transit? **Yes** — HTTPS only,
  cleartext disabled.
- Data deletion: uninstall deletes all app data; learned
  interests are individually removable and resettable in-app;
  backup is disabled and everything is excluded from cloud
  backup/device transfer. No account, so no account-deletion
  flow.
- Privacy policy URL: see PLAY_RELEASE.md step 3 (host first,
  then paste). Contact email: the developer email in Console.
