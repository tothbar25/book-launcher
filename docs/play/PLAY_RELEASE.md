# Boo(k) Launcher — Google Play release pack (v128)

Everything that can be prepared in-repo is prepared. What remains
is account-only work in Play Console / GitHub settings, listed at
the bottom with exact steps. Prepared 20 Dec 2026 for
`com.walhsys.foldduo` 0.128.0 (versionCode 134).

## Done in-repo

- [x] Signed AAB: `out/book-launcher-v128.aab` (bundleRelease,
  same pinned key as the APK — see signing note below).
- [x] Signed APK for sideload/GitHub: `out/book-launcher-v128.apk`,
  direct update over v127 (same package/cert, versionCode 134).
- [x] targetSdk 36, compileSdk 36, minSdk 31. 64-bit: no native
  libraries at all (pure Kotlin/Compose), so 64-bit requirement
  is met by construction.
- [x] Release build: non-debuggable, R8 minify/optimise
  (no obfuscation), resource shrink.
- [x] Play Billing Library 9.2.1 (current major; meets the
  Billing 7+ requirement for new submissions).
- [x] Privacy policy: `PRIVACY_POLICY.md`,
  `docs/privacy-policy.md`, hosted-ready
  `docs/privacy-policy.html`. In-app summary in
  Settings → Privacy & learning → Your data (no external link
  shipped until the URL is live and verified).
- [x] Declarations pack: `declarations.md` (exact Console answers
  per sensitive permission), `data-safety.md`,
  `content-rating.md`, `app-access.md` (reviewer instructions),
  `store-listing.md` (EN + HU), `release-notes.md` (EN + HU).
- [x] Listing assets: `assets/icon-512.png` (512×512),
  `assets/feature-graphic-1024x500.png` (1024×500), both from the
  existing ghost/book icon artwork.
- [x] Permission audit: every remaining permission justified in
  `declarations.md`; broad media access kept because Boo(k)
  Search genuinely searches device files (optional, runtime).
  No precise/background location, SMS, call log, device admin,
  exact alarms, all-files access, advertising ID or accounts.
- [x] Exported components reviewed: HOME/LAUNCHER entries,
  Search and Settings activities (own actions), accessibility
  service (BIND_ACCESSIBILITY_SERVICE), notification listener
  (not exported), overlay services (not exported).
- [x] `usesCleartextTraffic=false`; backup disabled
  (`allowBackup=false`) + data-extraction rules exclude all.
- [x] Diagnostics fully removed (UI, log producers, persisted
  log purged on update) — nothing diagnostic to declare.

## Signing note (important)

The AAB/APK are signed with the project's pinned key — the same
key every sideloaded build since v54 uses, which is why updates
install over each other. For Play: enrol in **Play App Signing**
and register this same key as the **upload key** when creating
the app (Console → Setup → App integrity → Play App Signing →
"Use a different key" / upload-key registration, or let Play
generate the app signing key and upload this key's certificate
as the upload key). Play then re-signs with its app signing key
for store installs. Consequence to accept knowingly: the Play
build's signing certificate will differ from the sideloaded
build's, so a Play install cannot update a sideloaded install
(or vice versa) without uninstalling first. That is normal for
Play App Signing; the alternative (opting out / using this key
as the app signing key) is only possible for apps created
before Aug 2021, so it is not available here.

## Account-only blockers — exact actions for Barney

1. **Play Console developer account** (if not already): create,
   pay the one-time fee, complete identity verification.
2. **Create the app**: Play Console → Create app → name
   "Boo(k) Launcher", default language English (UK or US), type
   App, Free. Package is fixed by the first AAB upload:
   `com.walhsys.foldduo`.
3. **Host the privacy policy**: GitHub repo
   `tothbar25/book-launcher` → Settings → Pages → Source:
   "Deploy from a branch", branch `main`, folder `/docs`, Save.
   The policy will then be live at
   `https://tothbar25.github.io/book-launcher/privacy-policy.html`
   (not live until this is done — verified 20 Dec 2026: Pages
   returns 404). Open it once to confirm, then paste that URL
   into Play Console → App content → Privacy policy, and add the
   developer contact email to `PRIVACY_POLICY.md` +
   `docs/privacy-policy.html` (marked in the text) and to the
   Console listing contact details. Only after the URL is live
   should a later build add an in-app link to it.
4. **Upload the AAB** to a testing track first (Internal testing
   recommended): `out/book-launcher-v128.aab`. Enrol in Play App
   Signing and register the pinned key as upload key (above).
5. **App content declarations**: paste answers from
   `declarations.md` (app visibility/QUERY_ALL_PACKAGES,
   REQUEST_DELETE_PACKAGES, usage access, overlay,
   notification listener, accessibility, foreground service
   special use, photo/video), `data-safety.md`,
   `content-rating.md`, target audience (18+ / not directed at
   children — see content-rating.md), ads declaration (no ads),
   app access (`app-access.md` reviewer instructions; no login).
6. **Store listing**: paste from `store-listing.md` (EN + HU),
   upload `assets/icon-512.png` and
   `assets/feature-graphic-1024x500.png`, add phone screenshots
   (device action — plan in store-listing.md; minimum 2,
   1080×1920-ish portrait from the Fold cover screen or a slab
   phone, plus optional inner-screen/tablet shots).
7. **Coffee in-app products**: Play Console → Monetize →
   Products → In-app products → create four one-time consumables
   with exact IDs `coffee_1`, `coffee_3`, `coffee_5`, `coffee_10`
   priced £1/£3/£5/£10, activate them; complete the merchant/
   payments profile; add licence testers under Settings →
   Licence testing. Until then the coffee screen cannot charge
   (it says so in-app rather than pretending).
8. **Testing track → production**: add testers, run internal
   testing, then promote; note the personal-account
   closed-testing requirement (12 testers / 14 days) if it
   applies to the account, and complete the production-access
   questionnaire.
9. **Release notes**: paste from `release-notes.md` (EN + HU).

Nothing else in-repo blocks submission.
