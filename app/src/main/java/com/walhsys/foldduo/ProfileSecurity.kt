package com.walhsys.foldduo

import com.walhsys.bookcore.sync.SYNC_REVOCATION_CATEGORY
import com.walhsys.bookcore.sync.aesGcmDecrypt
import com.walhsys.bookcore.sync.hkdfSha256
import com.walhsys.bookcore.sync.parseSyncRecords
import com.walhsys.bookcore.sync.syncB64
import com.walhsys.bookcore.sync.syncB64Url
import com.walhsys.bookcore.sync.syncUnb64
import com.walhsys.bookcore.sync.syncUnb64Url

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

/**
 * v159 Intent Profile + stolen-device / master-key
 * step-up hooks (Barney 23-24 Dec: Intent Profile in
 * Vault for form autofill; stolen-device security and
 * a master key for viewing any data).
 *
 * Intent Profile: the profile is owned/edited in
 * Intent Vault and travels as ONE sync record under
 * the canonical contract shared by all three apps
 * (v160): category shared.intent.profile, id
 * "intent-profile", fields exactly {v:"1", ct,
 * wraps} — ciphertext only, never plaintext field
 * values. ct is the Vault serialisation
 * "1 b64url(name) b64url(homeAddress)
 * b64url(workAddress) b64url(phone) b64url(email)
 * updatedAt" under AES-256-GCM (pwEncrypt format,
 * AAD "shared.intent.profile/intent-profile");
 * wraps carries that key wrapped per recipient
 * (ephemeral ECDH + HKDF/AAD "book-pw-sync-wrap/1",
 * same as shared.passwords). Legacy receive only:
 * category shared.profile / id "intent-profile"
 * (AAD "shared.profile/intent-profile") and the old
 * v159 plaintext-field record (canonical category,
 * id "profile") for migration — the launcher never
 * publishes a profile, plaintext or otherwise.
 * At rest here it is encrypted again with an
 * Android Keystore AES-256-GCM key, so the profile
 * values never sit in plaintext preferences, never
 * enter backup/export, Intent learning, search
 * learning or logs. The launcher only RECEIVES the
 * profile (Vault edits it); revealing or copying a
 * value in Settings needs a fresh step-up (below).
 * Autofill surfaces ask intentProfileSuggestions()
 * and fill only on an explicit user tap — never
 * auto-submit, never silently.
 *
 * Master-key step-up: the master key itself lives in
 * Intent Vault. The launcher holds no master key and
 * cannot unlock Vault data; what it can do is gate
 * its own sensitive actions (revealing profile
 * values, revoking a stolen device, wipe) behind a
 * FRESH strong-biometric / device-credential prompt
 * every time, even when the app is already open.
 * Freshness window is zero: no "recently confirmed"
 * grace period for these actions. Cancel/fail does
 * nothing. Spec: docs/MASTER_KEY_STEP_UP.md.
 */

const val INTENT_PROFILE_CATEGORY =
    "shared.intent.profile"
const val INTENT_PROFILE_ID = "intent-profile"

/** Legacy receive-only forms (v160 migration):
 *  encrypted under the old category, and the v159
 *  plaintext-field record id. Never published. */
const val INTENT_PROFILE_LEGACY_CATEGORY =
    "shared.profile"
const val INTENT_PROFILE_LEGACY_ID = "profile"

/** Canonical ciphertext-only record fields. */
val INTENT_PROFILE_SYNC_FIELDS = setOf("v", "ct", "wraps")

/** Plaintext profile fields (inside ct, and in the
 *  legacy migration record only). */
val INTENT_PROFILE_FIELDS = listOf(
    "name", "homeAddress", "workAddress",
    "phone", "email")

/** True for every Intent Profile record form this
 *  app consumes: canonical, legacy-category
 *  encrypted, and legacy plaintext migration. */
fun isIntentProfileRecord(record: SyncRecord): Boolean =
    (record.category == INTENT_PROFILE_CATEGORY &&
        (record.id == INTENT_PROFILE_ID ||
            record.id == INTENT_PROFILE_LEGACY_ID)) ||
        (record.category ==
            INTENT_PROFILE_LEGACY_CATEGORY &&
            record.id == INTENT_PROFILE_ID)

private fun isLegacyPlaintextProfileRecord(
        record: SyncRecord): Boolean =
    record.category == INTENT_PROFILE_CATEGORY &&
        record.id == INTENT_PROFILE_LEGACY_ID

data class AutofillProfile(
    val name: String = "",
    val homeAddress: String = "",
    val workAddress: String = "",
    val phone: String = "",
    val email: String = "",
    val updatedAt: Long = 0L
) {
    fun valueOf(field: String): String = when (field) {
        "name" -> name
        "homeAddress" -> homeAddress
        "workAddress" -> workAddress
        "phone" -> phone
        "email" -> email
        else -> ""
    }
    val presentFields: List<String> get() =
        INTENT_PROFILE_FIELDS.filter {
            valueOf(it).isNotBlank() }
    val isEmpty: Boolean get() = presentFields.isEmpty()
}

fun intentProfileFieldLabel(field: String): String =
    when (field) {
        "name" -> "Name"
        "homeAddress" -> "Home address"
        "workAddress" -> "Work address"
        "phone" -> "Phone"
        "email" -> "Email"
        else -> field
    }

private fun cleanProfileValue(raw: String): String? {
    val v = raw.trim()
    if (v.length > 300) return null
    if (v.any { it.code < 32 && it != '\n' }) return null
    return v
}

private fun validatedProfile(
        values: List<String>,
        updatedAt: Long): AutofillProfile? {
    if (values.size != INTENT_PROFILE_FIELDS.size)
        return null
    val clean = values.map {
        cleanProfileValue(it) ?: return null }
    return AutofillProfile(
        name = clean[0], homeAddress = clean[1],
        workAddress = clean[2], phone = clean[3],
        email = clean[4], updatedAt = updatedAt)
}

/** Vault plaintext serialisation (inside ct, and
 *  inside the encrypted-at-rest blob):
 *  "1 b64url-nopad(name) b64url(homeAddress)
 *  b64url(workAddress) b64url(phone) b64url(email)
 *  updatedAt", space-joined. An empty field encodes
 *  to an empty token, so consecutive spaces are
 *  significant and preserved when parsing. Pure. */
fun serialiseIntentProfilePlain(
        profile: AutofillProfile): String =
    (listOf("1") + INTENT_PROFILE_FIELDS.map {
        syncB64Url(profile.valueOf(it)
            .toByteArray(Charsets.UTF_8)) } +
        profile.updatedAt.toString())
        .joinToString(" ")

/** Parse + validate the Vault serialisation.
 *  Oversized/control-char values or any shape error
 *  refuse the whole profile — never half-applied.
 *  Pure; never logs values. */
fun parseIntentProfilePlain(
        text: String): AutofillProfile? = try {
    val p = text.trim().split(" ")
    if (p.size != 7 || p[0] != "1") null
    else {
        val updatedAt = p[6].toLongOrNull()
        if (updatedAt == null || updatedAt < 0) null
        else validatedProfile(p.subList(1, 6).map {
            String(syncUnb64Url(it), Charsets.UTF_8)
        }, updatedAt)
    }
} catch (e: Exception) { null }

/** pwDecrypt (browser PasswordsCore / Vault
 *  PasswordSync format): blob is
 *  b64url-nopad(nonce12) "." b64url-nopad(ct+tag),
 *  AES-256-GCM, AAD as given. Throws on wrong key
 *  or tampering; callers catch and refuse. */
fun intentProfilePwDecrypt(key: ByteArray,
        blob: String, aad: String): ByteArray {
    require(key.size == 32)
    val p = blob.trim().split(".")
    require(p.size == 2)
    return aesGcmDecrypt(key, syncUnb64Url(p[0]),
        syncUnb64Url(p[1]),
        aad.toByteArray(Charsets.UTF_8))
}

private const val PROFILE_WRAP_INFO =
    "book-pw-sync-wrap/1"

/** Unwrap the profile sync key from one wrap
 *  ("ephemeralAgreePubB64~blob", ephemeral pub is
 *  standard Base64 X.509 as in PasswordsCore /
 *  PasswordSync). [agree] is the launcher sync
 *  Keystore agree key on Android, software in
 *  tests. Null on any failure. */
private fun unwrapIntentProfileKey(wrap: String,
        agree: (ByteArray) -> ByteArray): ByteArray? =
    try {
        val p = wrap.split("~", limit = 2)
        require(p.size == 2)
        val ephemeral = try { syncUnb64(p[0]) }
            catch (e: Exception) { syncUnb64Url(p[0]) }
        val secret = agree(ephemeral)
        try {
            val wrapKey = hkdfSha256(secret,
                ByteArray(0),
                PROFILE_WRAP_INFO
                    .toByteArray(Charsets.UTF_8))
            try {
                intentProfilePwDecrypt(wrapKey, p[1],
                    PROFILE_WRAP_INFO)
                    .also { require(it.size == 32) }
            } finally { wrapKey.fill(0) }
        } finally { secret.fill(0) }
    } catch (e: Exception) { null }

/** wraps field: "deviceId=wrap;deviceId=wrap".
 *  A wrap itself may contain '=' (Base64 padding),
 *  so only the first '=' splits device from wrap. */
fun parseIntentProfileWraps(
        field: String): Map<String, String> =
    field.split(";").filter { it.contains('=') }
        .associate {
            it.substringBefore('=') to
                it.substringAfter('=') }

/** Decrypt a canonical or legacy-category profile
 *  record. Fields must be exactly {v:"1", ct,
 *  wraps}; AAD is "<category>/intent-profile", so
 *  the legacy category decrypts under its own AAD.
 *  Wraps are tried own-device first, then every
 *  other wrap (only the wrap made for this app's
 *  agree key can open). Null when no wrap opens,
 *  the ciphertext was tampered with, or the
 *  plaintext fails validation. The record stamp is
 *  the LWW stamp; the inner updatedAt is validated
 *  but does not override it. Never logs values. */
private fun decryptIntentProfileRecord(
        record: SyncRecord, ownDeviceId: String,
        agree: (ByteArray) -> ByteArray):
        AutofillProfile? {
    if (record.fields.keys !=
            INTENT_PROFILE_SYNC_FIELDS ||
            record.fields["v"] != "1") return null
    val ct = record.fields["ct"] ?: return null
    val wrapsField = record.fields["wraps"]
        ?: return null
    // Bounded work on untrusted sizes: a profile is
    // five short fields, so ct/wraps stay small.
    if (ct.length > 8192 || wrapsField.length > 16384)
        return null
    val wraps = parseIntentProfileWraps(wrapsField)
    if (wraps.isEmpty() || wraps.size > 32) return null
    val ordered = listOfNotNull(wraps[ownDeviceId]) +
        wraps.filterKeys { it != ownDeviceId }.values
    val aad = "${record.category}/$INTENT_PROFILE_ID"
    for (wrap in ordered) {
        val syncKey = unwrapIntentProfileKey(wrap, agree)
            ?: continue
        try {
            val plain = String(intentProfilePwDecrypt(
                syncKey, ct, aad), Charsets.UTF_8)
            val profile = parseIntentProfilePlain(plain)
                ?: return null
            return profile.copy(
                updatedAt = record.updatedAt)
        } catch (e: Exception) {
            // Wrong wrap / tampered: try the next.
        } finally { syncKey.fill(0) }
    }
    return null
}

/** Legacy v159 plaintext-field record (migration
 *  receive only; never published). Unknown fields
 *  or invalid values refuse the whole record. */
fun intentProfileFromLegacyRecord(
        record: SyncRecord): AutofillProfile? {
    if (!isLegacyPlaintextProfileRecord(record) ||
            record.deleted) return null
    if (record.fields.keys.any {
            it !in INTENT_PROFILE_FIELDS }) return null
    return validatedProfile(INTENT_PROFILE_FIELDS.map {
        record.fields[it] ?: "" }, record.updatedAt)
}

/** Validate + convert any consumed profile record
 *  form to a profile. Tombstones and invalid /
 *  undecryptable records return null; the caller
 *  distinguishes tombstones via record.deleted.
 *  [agree] is keystoreAgree on Android. Pure apart
 *  from the agree call; never logs values. */
fun intentProfileFromRecord(record: SyncRecord,
        ownDeviceId: String = "",
        agree: (ByteArray) -> ByteArray =
            { throw IllegalStateException("no agree") }):
        AutofillProfile? {
    if (!isIntentProfileRecord(record) ||
            record.deleted) return null
    return if (isLegacyPlaintextProfileRecord(record))
        intentProfileFromLegacyRecord(record)
    else decryptIntentProfileRecord(record,
        ownDeviceId, agree)
}

/** Stored profile + its LWW stamp. The stamp is
 *  kept even when the profile is cleared by a
 *  tombstone, so an older record can never
 *  resurrect it. */
data class IntentProfileState(
    val profile: AutofillProfile? = null,
    val updatedAt: Long = 0L)

/** Last-writer-wins apply over every consumed
 *  form. A newer tombstone clears (stamp kept);
 *  an older/equal record never overwrites; a newer
 *  record that fails validation/decryption changes
 *  nothing and does not advance the stamp, so a
 *  re-send wrapped for this app can still land.
 *  Pure apart from the agree call. */
fun applyIntentProfileRecord(
        current: IntentProfileState,
        record: SyncRecord,
        ownDeviceId: String = "",
        agree: (ByteArray) -> ByteArray =
            { throw IllegalStateException("no agree") }):
        IntentProfileState {
    if (!isIntentProfileRecord(record))
        return current
    if (record.updatedAt <= current.updatedAt)
        return current
    if (record.deleted)
        return IntentProfileState(null,
            record.updatedAt)
    val profile = intentProfileFromRecord(record,
        ownDeviceId, agree) ?: return current
    return IntentProfileState(
        profile.takeUnless { it.isEmpty },
        record.updatedAt)
}

data class ProfileSuggestion(
    val field: String,
    val label: String,
    val value: String)

private val PROFILE_FIELD_WORDS = mapOf(
    "name" to setOf("name", "full", "first",
        "surname", "lastname"),
    "homeAddress" to setOf("home", "address",
        "street", "postcode", "zip", "city", "town"),
    "workAddress" to setOf("work", "office",
        "address", "street", "postcode", "zip"),
    "phone" to setOf("phone", "mobile", "tel",
        "telephone", "number", "contact"),
    "email" to setOf("email", "mail", "e-mail"))

/** Autofill suggestions for a form/search query.
 *  Empty query = every present field (the autofill
 *  list). A query matches field words ("home",
 *  "phone"...) or a value substring. Values are
 *  returned only to the calling surface for an
 *  explicit tap-to-fill; nothing is logged or
 *  learned from them. Pure. */
fun intentProfileSuggestions(
        profile: AutofillProfile?,
        query: String): List<ProfileSuggestion> {
    if (profile == null || profile.isEmpty)
        return emptyList()
    val q = query.trim().lowercase()
    return profile.presentFields.filter { field ->
        q.isBlank() ||
            PROFILE_FIELD_WORDS[field]
                ?.any { it.startsWith(q) ||
                    q.startsWith(it) } == true ||
            profile.valueOf(field).lowercase()
                .contains(q)
    }.map { field ->
        ProfileSuggestion(field,
            intentProfileFieldLabel(field),
            profile.valueOf(field))
    }
}

/** Masked preview for Settings before step-up:
 *  shape only, never the value. Pure. */
fun maskProfileValue(field: String,
                     value: String): String {
    if (value.isBlank()) return ""
    return when (field) {
        "email" -> {
            val at = value.indexOf('@')
            if (at > 0) value.first() + "•••" +
                value.substring(at) else "•••"
        }
        "phone" -> "•••" + value.filter {
            it.isDigit() }.takeLast(2)
        else -> value.first() + "•••"
    }
}

// ---- Encrypted-at-rest profile store ----------------

private const val PROFILE_KEY_ALIAS =
    "book_intent_profile_key"

private fun generateProfileKey():
        javax.crypto.SecretKey {
    val gen = KeyGenerator.getInstance(
        KeyProperties.KEY_ALGORITHM_AES,
        "AndroidKeyStore")
    gen.init(KeyGenParameterSpec.Builder(
        PROFILE_KEY_ALIAS,
        KeyProperties.PURPOSE_ENCRYPT or
            KeyProperties.PURPOSE_DECRYPT)
        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
        .setEncryptionPaddings(
            KeyProperties.ENCRYPTION_PADDING_NONE)
        .setKeySize(256)
        // v163 audit: explicitly non-auth-bound,
        // like the sync identity keys — biometric
        // enrolment/lockscreen change cannot
        // permanently invalidate it. Reveal stays
        // step-up-gated in the UI, not by the key.
        .setUserAuthenticationRequired(false)
        .setInvalidatedByBiometricEnrollment(false)
        .build())
    return gen.generateKey()
}

/** Profile at-rest key + whether it was just
 *  regenerated because the old entry was dead
 *  (missing/wrong type, or init throws a
 *  recoverable invalid-key failure — see
 *  syncKeyFailureRecoverable). A regenerated
 *  key cannot open the old ciphertext; callers
 *  treat that blob as gone and the profile
 *  re-syncs encrypted from Vault. Never throws
 *  for a dead entry; other faults rethrow. */
private fun profileKey():
        Pair<javax.crypto.SecretKey, Boolean> {
    val ks = KeyStore.getInstance("AndroidKeyStore")
        .apply { load(null) }
    val existing = (ks.getEntry(PROFILE_KEY_ALIAS,
        null) as? KeyStore.SecretKeyEntry)?.secretKey
    if (existing != null) {
        try {
            Cipher.getInstance("AES/GCM/NoPadding")
                .init(Cipher.ENCRYPT_MODE, existing)
            return existing to false
        } catch (e: Exception) {
            if (!syncKeyFailureRecoverable(e))
                throw e
        }
    }
    try {
        if (ks.containsAlias(PROFILE_KEY_ALIAS))
            ks.deleteEntry(PROFILE_KEY_ALIAS)
    } catch (e: Exception) { }
    return generateProfileKey() to true
}

/** Encrypt + store the profile state (ciphertext
 *  cleared when no profile, LWW stamp always kept
 *  so a tombstone cannot be undone by an older
 *  record). The blob plaintext is the Vault
 *  serialisation; it never touches preferences
 *  unencrypted. */
fun storeIntentProfile(store: BookSyncStore,
                       state: IntentProfileState) {
    val profile = state.profile
    if (profile == null || profile.isEmpty) {
        store.profileCipher = ""
        store.profileUpdatedAt = state.updatedAt
        return
    }
    val plain = serialiseIntentProfilePlain(profile)
    val cipher = Cipher.getInstance(
        "AES/GCM/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE,
        profileKey().first)
    val ct = cipher.doFinal(
        plain.toByteArray(Charsets.UTF_8))
    store.profileCipher = syncB64(cipher.iv) + "." +
        syncB64(ct)
    store.profileUpdatedAt =
        maxOf(state.updatedAt, profile.updatedAt)
}

/** Decrypt the stored profile. Any failure (key
 *  gone, tampered ciphertext) reads as no profile —
 *  never a crash, never partial values. */
fun loadIntentProfile(
        store: BookSyncStore): AutofillProfile? {
    val blob = store.profileCipher
    if (blob.isBlank()) return null
    // v163: dead at-rest key regenerated — the
    // old blob is unreadable forever. Clear it
    // and its stamp so the same Vault record can
    // re-apply on next sync (a cleared profile
    // has no blob, so no tombstone can resurrect
    // through this path).
    val (key, regenerated) = try { profileKey() }
        catch (e: Exception) { return null }
    if (regenerated) {
        store.profileCipher = ""
        store.profileUpdatedAt = 0L
        return null
    }
    return try {
        val parts = blob.split(".", limit = 2)
        if (parts.size != 2) return null
        val cipher = Cipher.getInstance(
            "AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key,
            GCMParameterSpec(128, syncUnb64(parts[0])))
        val plain = String(cipher.doFinal(
            syncUnb64(parts[1])), Charsets.UTF_8)
        // v160 blob: Vault serialisation. Backward
        // compatible with the v159 blob, whose
        // plaintext was a serialised legacy
        // plaintext-field record.
        parseIntentProfilePlain(plain)
            ?: parseSyncRecords(plain)?.firstOrNull()
                ?.let {
                    intentProfileFromLegacyRecord(it) }
    } catch (e: Exception) { null }
}

/** Stored profile + LWW stamp (stamp survives a
 *  tombstone clear; see IntentProfileState). */
fun loadIntentProfileState(
        store: BookSyncStore): IntentProfileState {
    val profile = loadIntentProfile(store)
    return IntentProfileState(profile,
        maxOf(store.profileUpdatedAt,
            profile?.updatedAt ?: 0L))
}

/** Crypto-shred the stored profile: ciphertext and
 *  its Keystore key both go (wipe / toggle off). */
fun clearIntentProfile(store: BookSyncStore) {
    store.profileCipher = ""
    store.profileUpdatedAt = 0L
    try {
        val ks = KeyStore.getInstance("AndroidKeyStore")
            .apply { load(null) }
        if (ks.containsAlias(PROFILE_KEY_ALIAS))
            ks.deleteEntry(PROFILE_KEY_ALIAS)
    } catch (e: Exception) { }
}

// ---- Master-key step-up policy + prompt -------------

enum class StepUpAction {
    REVEAL_PROFILE, REVOKE_DEVICE, WIPE,
    EXPORT_SECRETS
}

/** Every sensitive action needs a fresh step-up,
 *  every time — no grace window, even unlocked. */
fun stepUpRequired(action: StepUpAction): Boolean =
    true

const val STEP_UP_FRESHNESS_MS = 0L

/** Fresh strong-biometric / device-credential
 *  prompt for a sensitive action. Cancel/fail calls
 *  onError (or nothing on user cancel) and the
 *  caller must change nothing. */
fun promptStepUpAuth(context: Context,
                     title: String,
                     subtitle: String,
                     onSuccess: () -> Unit,
                     onError: (String) -> Unit) {
    try {
        val activity = context as? android.app.Activity
            ?: run {
                onError(tr(
                    "Biometrics unavailable here."))
                return }
        val executor = androidx.core.content
            .ContextCompat.getMainExecutor(context)
        val prompt = android.hardware.biometrics
            .BiometricPrompt.Builder(activity)
            .setTitle(tr(title))
            .setSubtitle(tr(subtitle))
            .apply {
                if (android.os.Build.VERSION.SDK_INT >= 30)
                    setAllowedAuthenticators(
                        android.hardware.biometrics
                            .BiometricManager.Authenticators
                            .BIOMETRIC_STRONG or
                        android.hardware.biometrics
                            .BiometricManager.Authenticators
                            .DEVICE_CREDENTIAL)
                else @Suppress("DEPRECATION")
                    setDeviceCredentialAllowed(true)
            }
            .build()
        prompt.authenticate(
            android.os.CancellationSignal(), executor,
            object : android.hardware.biometrics
                .BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(
                    result: android.hardware.biometrics
                        .BiometricPrompt
                        .AuthenticationResult?) {
                    onSuccess()
                }
                override fun onAuthenticationError(
                    errorCode: Int,
                    errString: CharSequence?) {
                    if (errorCode != 10 && errorCode != 13)
                        onError(errString?.toString()
                            ?: tr(
                            "Biometric unlock failed."))
                }
            })
    } catch (e: Exception) {
        onError(tr("Biometric unlock failed."))
    }
}

// ---- Stolen-device revocation ------------------------

/** Signed revocation record for a paired device
 *  (sync-protocol §6, browser-compatible wire
 *  format: category "revocation", id = target
 *  device id, fields fingerprint + revokedAt). */
fun revocationRecord(target: SyncIdentity,
                     at: Long): SyncRecord =
    SyncRecord(SYNC_REVOCATION_CATEGORY,
        target.deviceId, at,
        fields = mapOf(
            "fingerprint" to target.fingerprint,
            "revokedAt" to at.toString()))

/** Revocations from records, earliest per target
 *  wins (a later re-revoke never un-revokes or
 *  moves the cut-off). Pure. */
fun revocationsFromRecords(
        records: List<SyncRecord>,
        revokedByDeviceId: String = ""):
        Map<String, Revocation> {
    val out = mutableMapOf<String, Revocation>()
    for (r in records) {
        if (r.category != SYNC_REVOCATION_CATEGORY ||
                r.deleted) continue
        val at = r.fields["revokedAt"]?.toLongOrNull()
            ?: r.updatedAt
        val existing = out[r.id]
        if (existing == null || at < existing.revokedAt)
            out[r.id] = Revocation(r.id,
                r.fields["fingerprint"] ?: "", at,
                revokedByDeviceId)
    }
    return out
}

/** Protocol §6: updates from a revoked origin after
 *  revokedAt are rejected; revocation and wipe
 *  records themselves always travel. Pure. */
fun revocationRejects(originDeviceId: String,
                      timestamp: Long,
                      category: String,
                      revocations:
                          Map<String, Revocation>):
        Boolean {
    if (category == SYNC_REVOCATION_CATEGORY ||
            category == SyncCategory.WIPE.id)
        return false
    val rev = revocations[originDeviceId] ?: return false
    return timestamp > rev.revokedAt
}

fun isDeviceRevoked(identity: SyncIdentity,
                    revocations:
                        Map<String, Revocation>):
        Boolean = revocations.containsKey(
            identity.deviceId) ||
        revocations.values.any {
            it.fingerprint.isNotBlank() &&
                it.fingerprint == identity.fingerprint }
