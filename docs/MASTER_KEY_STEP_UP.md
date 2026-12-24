# Master key + step-up — launcher spec (v159)

Barney, 24 Dec 2026: stolen-device security and a
master key for viewing any data.

## Where the master key lives

The master key lives in **Intent Vault**. It wraps
the vault's data keys (PIN-derived + biometric
wraps, recovery key). The launcher holds **no**
master key and cannot unlock Vault passwords, 2FA
or notes — by design. What the launcher holds is
its own sync identity keys and the encrypted Intent
Profile copy, both in the Android Keystore.

## Step-up rule (all Boo(k) apps)

Sensitive actions need a **fresh** strong-biometric
or device-credential confirmation **every time**,
even when the app is already open. Freshness window
is zero — no "recently confirmed" grace period.
Cancel or failure changes nothing.

Launcher actions gated this way
(`StepUpAction` in `ProfileSecurity.kt`):

| Action | Where |
|---|---|
| Reveal/copy Intent Profile values | Settings > Privacy & learning > Intent Engine > Sync > What syncs |
| Revoke a paired (stolen/lost) device | Sync > Your devices |
| Wipe my data | Settings > Privacy & learning > Wipe my data |
| Export secrets (future) | — |

Plain summary first, then the prompt, then the
action. The prompt is the shared
`promptStepUpAuth()`; wipe delegates to it.

## Stolen-device revoke

Revoking a paired device writes a signed
`revocation` record (sync-protocol §6: target device
id, fingerprint, revokedAt), removes the pairing
here, and gossips the revocation to Boo(k) apps on
this device. Everywhere it reaches, that device's
later sync updates are rejected; pre-revocation data
stays; the revoked identity cannot rejoin (re-pairing
is a new identity). A device that never reconnects
keeps its local copy until it does — uninstall +
clear data removes it there. Revocations are kept
forever as the rejection guard, including through
wipe level 3.

## Honest limits

- Step-up proves the person holding **this** phone
  right now; it does not reach into a stolen phone.
  Revoke + wipe epochs are the stolen-device tools.
- The Intent Profile copy here is encrypted at rest
  (Keystore AES-256-GCM) and masked until step-up,
  but a person who can pass this phone's biometric /
  device credential can view it. That is the same
  trust level as the phone itself.
- User-saved export/backup files cannot be recalled.
