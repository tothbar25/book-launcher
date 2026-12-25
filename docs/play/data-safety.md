# Data safety form — exact answers (v133)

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
  for optional Support Boo(k) tips. Answer the "shared" questions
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
