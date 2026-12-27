package com.walhsys.foldduo

import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Boo(k) Sync foundation (v0.5.0) — pure core, unit-tested.
 *
 * Accountless pairing: each device holds two EC P-256 keypairs
 * (one to sign, one to agree keys; private halves never leave
 * the Android Keystore — see Sync.kt). Devices exchange public
 * keys by QR / pairing code and confirm the fingerprint words
 * on both screens before trusting each other.
 *
 * A sync package is a versioned text envelope, encrypted to
 * each paired device (ephemeral ECDH + HKDF-SHA256 wrapping a
 * random content key) and/or to the recovery key
 * (PBKDF2-HMAC-SHA256, 600k iterations — Argon2id and
 * XChaCha20-Poly1305 are not in the Android platform, so the
 * platform-strong choices are used and named plainly).
 * Payload encryption is AES-256-GCM; the whole envelope is
 * signed by the sender, so a package cannot pretend to come
 * from a paired device. Wrong key or any tampering fails
 * plainly. The server runs on the user's own devices
 * (v0.5.1, Barney: "Server should run on device"): every
 * paired device serves its mailbox + gossip exchange while
 * sync is on. An internet relay is only an optional
 * fallback and would only ever store this encrypted
 * envelope under a random id.
 *
 * Merge is local, last-writer-wins per record, with tombstones
 * for deletes/forget (bounded: 180 days, 500 entries).
 * Private-tab data, passwords, cookies and raw learned
 * queries are never records here — see filterSyncRecords.
 */

/**
 * Namespaced categories (shared ecosystem schema, see
 * ~/workspace/ecosystem/sync-protocol.md): browser.* is
 * this app, shared.* is the shared Intent brain,
 * launcher.* is consumed from the launcher. Foreign
 * namespaces verify + store-and-forward without applying.
 */
fun isWebUrl(url: String): Boolean =
    url.startsWith("https://") || url.startsWith("http://")

enum class SyncCategory(val id: String, val label: String,
                        val defaultOn: Boolean) {
    BOOKMARKS("browser.bookmarks", "Bookmarks", true),
    HISTORY("browser.history", "History", false),
    SETTINGS("browser.settings", "Settings", true),
    INTENT("shared.intent.concepts", "Intent concepts", false),
    EXTENSIONS("browser.extensions", "Extension list", true),
    DISCOVER("browser.discover",
        "Discover & weather place", true),
    BROWSER_SUGGESTIONS("browser.suggestions",
        "Share For now with launcher", false),
    LAUNCHER_SUGGESTIONS("launcher.suggestions",
        "Launcher suggestions in Discover", true),
    // v156 wipe epoch (sync-protocol §15): always
    // travels, never scoped out by toggles/pause.
    WIPE("shared.wipe", "Wipe my data", true),
    // v160 Intent Profile (Vault-owned, launcher
    // receives), canonical contract all apps:
    // category shared.intent.profile, id
    // "intent-profile", fields exactly
    // {v:"1", ct, wraps} ciphertext only (see
    // ProfileSecurity.kt; legacy shared.profile
    // encrypted + v159 plaintext id "profile" are
    // receive-only migration forms). Encrypted at
    // rest, step-up to reveal, never published here.
    INTENT_PROFILE("shared.intent.profile",
        "Intent Profile", true)
}

val SYNC_NAMESPACE_RE = Regex(
    "^(browser|launcher|shared|keyboard|walhsys)" +
        "(\\.[a-z][a-z0-9-]*)+$")

fun isForeignSyncCategory(category: String): Boolean =
    SYNC_NAMESPACE_RE.matches(category) &&
        syncCategoryOf(category) == null

fun syncCategoryOf(id: String): SyncCategory? =
    SyncCategory.entries.firstOrNull { it.id == id }

data class SyncRecord(
    val category: String,
    val id: String,
    val updatedAt: Long,
    val deleted: Boolean = false,
    val fields: Map<String, String> = emptyMap(),
    // Origin device id: deterministic tiebreak for
    // concurrent edits at the same timestamp.
    val originDeviceId: String = ""
)

data class SyncMergeReport(
    val added: Int = 0, val updated: Int = 0,
    val kept: Int = 0, val deleted: Int = 0,
    val skipped: Int = 0
) {
    fun plain(): String =
        "$added added, $updated updated, $kept kept as-is, " +
            "$deleted deleted" +
            if (skipped > 0) ", $skipped skipped (switched off here)"
            else ""
}

const val SYNC_TOMBSTONE_MAX_AGE_MS = 180L * 24 * 3600 * 1000
const val SYNC_TOMBSTONE_MAX = 500
const val SYNC_PBKDF2_ITERATIONS = 600_000
const val SYNC_FORMAT_VERSION = 1

/** Portable settings allowlist. Anything not named here —
 *  device geometry, capsule/book/dock habits, PIN material,
 *  learned data — never travels. */
val SYNC_SETTINGS_KEYS = setOf(
    "searchProviderId", "colourScheme", "materialYouPalette",
    "materialYouMode", "themeMode", "intentStrength",
    "largeText", "reduceMotion", "reduceTransparency",
    "etpLevel", "etpCustom", "etpCategories", "cookieLevel",
    "httpsMode", "fingerprintProtection", "textScale",
    "homepage", "restoreTabs", "translateOffers",
    "translateTarget", "voiceSearch", "externalLinks")

val SYNC_DISCOVER_KEYS = setOf(
    "discoverWeather", "discoverContinue", "discoverForNow",
    "discoverBookmarks", "discoverRecent", "discoverExtensions",
    "weatherPlace")   // place name only, never coords/cache

private val SYNC_FORBIDDEN_FIELD = Regex(
    "(?i)password|passwd|secret|token|cookie|credential|" +
        "private|latitude|longitude|weatherLat|weatherLon|" +
        "weatherTemp|weatherGlyph|weatherLabel|weatherFetched")

/** v191 (audit H12): per-category field allowlists,
 *  DEFAULT-DENY. Before this, BOOKMARKS / HISTORY /
 *  INTENT / EXTENSIONS and every foreign category
 *  fell through to `else -> true`, so any field the
 *  forbidden-name regex didn't happen to match
 *  (apiKey, authHeader, note, raw payloads) travelled
 *  and was store-and-forwarded to siblings. Shapes
 *  are the sync-protocol contracts:
 *  bookmarks/history = {url, title}; media =
 *  {url, title, host, kind, positionSec, durationSec};
 *  passwords = ciphertext {v, ct, wraps} only. */
val SYNC_BOOKMARK_FIELDS = setOf("url", "title")
val SYNC_HISTORY_FIELDS = setOf("url", "title")
val SYNC_MEDIA_FIELDS = setOf("url", "title", "host",
    "kind", "positionSec", "durationSec")
val SYNC_PASSWORD_FIELDS = setOf("v", "ct", "wraps")

/** Extensions records carry ONE record (id
 *  "extensions") whose field KEYS are the extension
 *  ids themselves (id -> display name), so a name
 *  allowlist cannot apply; the structural rule is:
 *  key must look like an extension id and both key
 *  and value stay bounded. Anything else is dropped. */
private val SYNC_EXTENSION_ID = Regex(
    "^[A-Za-z0-9._@{}+\\-]{1,200}$")

fun syncExtensionFieldAllowed(key: String,
                              value: String): Boolean =
    SYNC_EXTENSION_ID.matches(key) && value.length <= 200

/** Intent-concepts records carry concept-hash ->
 *  count entries: keys are data (hashes), values
 *  must be plain integer counts. A non-numeric
 *  value means the field is not a concept count
 *  and does not travel. */
fun syncIntentFieldAllowed(key: String,
                           value: String): Boolean =
    key.length in 1..256 && value.length <= 20 &&
        value.toLongOrNull() != null

/** Field gate for one record. Returns the allowed
 *  key set, or null when the category's fields are
 *  data-keyed (extensions / intent concepts) and the
 *  per-entry structural checks apply instead.
 *  Unknown categories — known or foreign — get the
 *  EMPTY set: default-deny. New categories join by
 *  adding their contract here, never by falling
 *  through. */
fun syncAllowedFields(category: String,
                      cat: SyncCategory?): Set<String>? =
    when (cat) {
        SyncCategory.SETTINGS -> SYNC_SETTINGS_KEYS
        SyncCategory.DISCOVER -> SYNC_DISCOVER_KEYS
        SyncCategory.BROWSER_SUGGESTIONS ->
            setOf("host", "title", "reason", "visits")
        SyncCategory.LAUNCHER_SUGGESTIONS ->
            setOf("label", "package", "reason")
        SyncCategory.WIPE ->
            setOf("v", "epoch", "categories", "at", "level")
        SyncCategory.BOOKMARKS -> SYNC_BOOKMARK_FIELDS
        SyncCategory.HISTORY -> SYNC_HISTORY_FIELDS
        SyncCategory.EXTENSIONS,
        SyncCategory.INTENT -> null
        else -> when (category) {
            // Foreign categories with a documented
            // wire contract (sync-protocol §13/§14).
            "browser.media" -> SYNC_MEDIA_FIELDS
            "shared.passwords" -> SYNC_PASSWORD_FIELDS
            else -> emptySet()
        }
    }

/** Last line of defence before anything leaves the device,
 *  and again on import: unknown categories, private or
 *  secret-shaped fields, non-web bookmark/history URLs and
 *  non-allowlisted settings/discover keys are dropped. */
fun filterSyncRecords(records: List<SyncRecord>): List<SyncRecord> =
    records.mapNotNull { r ->
        val cat = syncCategoryOf(r.category)
        if (cat == null && !isForeignSyncCategory(r.category))
            return@mapNotNull null
        if (r.id.isBlank() || r.id.length > 512) return@mapNotNull null
        val fields = r.fields.filterKeys { k ->
            !SYNC_FORBIDDEN_FIELD.containsMatchIn(k) && when {
                // v160 profile contract: ciphertext
                // fields only, in both the canonical
                // and the legacy category. The one
                // exception is the v159 plaintext
                // migration record (id "profile"),
                // whose plain fields survive this
                // receive filter so it can be consumed
                // once — it is never published or
                // store-and-forwarded (see consume /
                // foreign handling in SyncLauncher).
                r.category == INTENT_PROFILE_CATEGORY &&
                    r.id == INTENT_PROFILE_LEGACY_ID ->
                    k in INTENT_PROFILE_FIELDS
                r.category == INTENT_PROFILE_CATEGORY ||
                    r.category ==
                        INTENT_PROFILE_LEGACY_CATEGORY ->
                    k in INTENT_PROFILE_SYNC_FIELDS
                // v191 (audit H12): default-deny. Data-
                // keyed categories (extensions, intent
                // concepts) pass the per-entry
                // structural check; everything else
                // must be on its category's allowlist.
                cat == SyncCategory.EXTENSIONS ->
                    syncExtensionFieldAllowed(k,
                        r.fields.getValue(k))
                cat == SyncCategory.INTENT ->
                    syncIntentFieldAllowed(k,
                        r.fields.getValue(k))
                else -> {
                    val allowed = syncAllowedFields(
                        r.category, cat)
                    allowed != null && k in allowed
                }
            }
        }
        if (!r.deleted && (cat == SyncCategory.BOOKMARKS ||
                cat == SyncCategory.HISTORY)) {
            val url = fields["url"] ?: return@mapNotNull null
            if (!isWebUrl(url)) return@mapNotNull null
        }
        r.copy(fields = fields)
    }

/** Last-writer-wins merge. Equal timestamps keep local, so
 *  re-importing the same package changes nothing. */
fun mergeSyncRecords(
    local: List<SyncRecord>,
    incoming: List<SyncRecord>,
    enabled: Set<String>,
    now: Long
): Pair<List<SyncRecord>, SyncMergeReport> {
    val out = LinkedHashMap<Pair<String, String>, SyncRecord>()
    for (r in filterSyncRecords(local)) out[r.category to r.id] = r
    var added = 0; var updated = 0; var kept = 0
    var deleted = 0; var skipped = 0
    for (r in filterSyncRecords(incoming)) {
        if (r.category !in enabled) { skipped++; continue }
        val key = r.category to r.id
        val cur = out[key]
        when {
            cur == null -> {
                out[key] = r
                if (r.deleted) kept++ else added++
            }
            r.updatedAt > cur.updatedAt ||
                (r.updatedAt == cur.updatedAt &&
                    r.originDeviceId > cur.originDeviceId &&
                    r.fields != cur.fields) -> {
                out[key] = r
                if (r.deleted && !cur.deleted) deleted++
                else if (!r.deleted) updated++ else kept++
            }
            else -> kept++
        }
    }
    return pruneSyncTombstones(out.values.toList(), now) to
        SyncMergeReport(added, updated, kept, deleted, skipped)
}

fun pruneSyncTombstones(records: List<SyncRecord>,
                        now: Long): List<SyncRecord> {
    val live = records.filter { !it.deleted }
    val tombs = records.filter {
        it.deleted && now - it.updatedAt <= SYNC_TOMBSTONE_MAX_AGE_MS
    }.sortedByDescending { it.updatedAt }
        .take(SYNC_TOMBSTONE_MAX)
    return live + tombs
}

/** Intent concepts: shared brain, separate habits. Each
 *  device contributes its own concept counts; the total is
 *  the sum across devices. Re-importing a device's newer
 *  contribution replaces its old one (never double-counts),
 *  and local learning since the last import is preserved. */
fun mergeIntentContributions(
    currentTotal: Map<String, Int>,
    contributions: Map<String, Map<String, Int>>,
    senderDeviceId: String,
    senderOwnCounts: Map<String, Int>
): Pair<Map<String, Int>, Map<String, Map<String, Int>>> {
    val old = contributions[senderDeviceId] ?: emptyMap()
    val total = currentTotal.toMutableMap()
    for ((k, v) in old) {
        val left = (total[k] ?: 0) - v
        if (left > 0) total[k] = left else total.remove(k)
    }
    val clean = senderOwnCounts.filterValues { it > 0 }
    for ((k, v) in clean) total[k] = (total[k] ?: 0) + v
    val next = contributions.toMutableMap()
    if (clean.isEmpty()) next.remove(senderDeviceId)
    else next[senderDeviceId] = clean
    return total to next
}

/** This device's own concept counts: total minus what other
 *  devices contributed, so exports never re-export theirs. */
fun ownIntentCounts(
    total: Map<String, Int>,
    contributions: Map<String, Map<String, Int>>
): Map<String, Int> {
    val own = total.toMutableMap()
    for (c in contributions.values) for ((k, v) in c) {
        val left = (own[k] ?: 0) - v
        if (left > 0) own[k] = left else own.remove(k)
    }
    return own.filterValues { it > 0 }
}

// ---- Identity, fingerprint, pairing code -------------------

data class SyncIdentity(
    val deviceName: String,
    val signPublicKeyB64: String,
    val agreePublicKeyB64: String
) {
    val fingerprint: String get() = syncFingerprint(
        signPublicKeyB64, agreePublicKeyB64)
    val deviceId: String get() = fingerprint.replace("-", "")
        .lowercase().take(16)
    val fingerprintWords: String get() =
        syncFingerprintWords(signPublicKeyB64, agreePublicKeyB64)
}

fun syncSha256Hex(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes)
        .joinToString("") { "%02x".format(it) }

fun syncB64(bytes: ByteArray): String =
    java.util.Base64.getEncoder().encodeToString(bytes)

fun syncUnb64(s: String): ByteArray =
    java.util.Base64.getDecoder().decode(s.trim())

fun syncB64Url(bytes: ByteArray): String =
    java.util.Base64.getUrlEncoder().withoutPadding()
        .encodeToString(bytes)

fun syncUnb64Url(s: String): ByteArray =
    java.util.Base64.getUrlDecoder().decode(s.trim())

private fun identityHash(signPubB64: String,
                         agreePubB64: String): ByteArray =
    MessageDigest.getInstance("SHA-256").digest(
        syncUnb64(signPubB64) + syncUnb64(agreePubB64))

/** Short fingerprint: 4 groups of 4 hex, e.g. 9F3A-… */
fun syncFingerprint(signPubB64: String,
                    agreePubB64: String): String =
    identityHash(signPubB64, agreePubB64).take(8)
        .joinToString("") { "%02X".format(it) }
        .chunked(4).joinToString("-")

private val FINGERPRINT_WORDS = listOf(
    "amber", "anchor", "apple", "arrow", "aspen", "atlas",
    "basil", "beacon", "birch", "breeze", "bridge", "brook",
    "cabin", "candle", "canyon", "cedar", "cliff", "cloud",
    "cobalt", "comet", "copper", "coral", "crane", "creek",
    "dawn", "delta", "desert", "dune", "eagle", "echo",
    "ember", "falcon", "fern", "fjord", "flame", "flint",
    "forest", "frost", "garden", "glacier", "harbour", "hazel",
    "heron", "hill", "indigo", "island", "ivory", "jade",
    "juniper", "lagoon", "lake", "lantern", "larch", "leaf",
    "lighthouse", "linden", "magnet", "maple", "marble", "meadow",
    "mesa", "mist", "moon", "moss", "north", "oak")

/** Fingerprint in plain words (no emoji), to compare aloud
 *  or by eye on both screens before trusting a device. */
fun syncFingerprintWords(signPubB64: String,
                         agreePubB64: String): String {
    val h = identityHash(signPubB64, agreePubB64)
    // 8 words x 6 bits from the first 6 hash bytes.
    var bits = 0L
    for (i in 0 until 6) bits = (bits shl 8) or
        (h[i].toLong() and 0xff)
    return (0 until 8).joinToString(" ") { i ->
        FINGERPRINT_WORDS[((bits shr (42 - i * 6)) and 63).toInt()]
    }
}

/** Pairing code carrying the public keys. Long by necessity
 *  (no server to look them up); QR is the easy route, and a
 *  system camera scan can copy the text to paste here. */
fun pairingCode(identity: SyncIdentity): String {
    val payload = listOf(
        syncB64(identity.deviceName.toByteArray(Charsets.UTF_8)),
        identity.signPublicKeyB64,
        identity.agreePublicKeyB64).joinToString("\n")
    val body = syncB64Url(payload.toByteArray(Charsets.UTF_8))
    val check = syncSha256Hex(body.toByteArray(Charsets.UTF_8))
        .take(6)
    return "BOOKPAIR1.$body.$check"
}

fun parsePairingCode(code: String): SyncIdentity? = try {
    val parts = code.trim().split(".")
    if (parts.size != 3 || parts[0] != "BOOKPAIR1") null
    else if (syncSha256Hex(parts[1].toByteArray(Charsets.UTF_8))
            .take(6) != parts[2].lowercase()) null
    else {
        val lines = String(syncUnb64Url(parts[1]), Charsets.UTF_8)
            .split("\n")
        if (lines.size != 3) null else {
            // Keys must parse as EC public keys.
            ecPublicKey(syncUnb64(lines[1])); ecPublicKey(syncUnb64(lines[2]))
            SyncIdentity(
                String(syncUnb64(lines[0]), Charsets.UTF_8)
                    .take(60).ifBlank { "Paired device" },
                lines[1], lines[2])
        }
    }
} catch (e: Exception) { null }

// ---- Recovery key ------------------------------------------

private const val CROCKFORD =
    "0123456789ABCDEFGHJKMNPQRSTVWXYZ"

/** 150-bit recovery key, grouped, with a 2-char checksum so
 *  a typing slip is caught plainly instead of failing crypto. */
fun generateRecoveryKey(random: SecureRandom = SecureRandom()):
        String {
    val body = buildString {
        repeat(30) { append(CROCKFORD[random.nextInt(32)]) }
    }
    val check = recoveryChecksum(body)
    return ("BOOK" + body + check).chunked(4)
        .joinToString("-")
}

private fun recoveryChecksum(body: String): String {
    val h = MessageDigest.getInstance("SHA-256")
        .digest(body.toByteArray(Charsets.UTF_8))
    return "" + CROCKFORD[h[0].toInt() and 31] +
        CROCKFORD[h[1].toInt() and 31]
}

/** Normalised form used for the KDF, or null if the key is
 *  malformed / checksum fails. Accepts dashes, spaces,
 *  lower case, and O/I/L look-alikes. */
fun normaliseRecoveryKey(input: String): String? {
    var s = input.uppercase()
        .replace(Regex("[^0-9A-Z]"), "")
    if (s.startsWith("BOOK")) s = s.removePrefix("BOOK")
    s = s.replace('O', '0').replace('I', '1')
        .replace('L', '1')
    if (s.length != 32 || s.any { it !in CROCKFORD }) return null
    if (recoveryChecksum(s.take(30)) != s.takeLast(2)) return null
    return s
}

fun recoveryKeyId(normalised: String): String =
    syncSha256Hex(normalised.toByteArray(Charsets.UTF_8)).take(16)

// ---- Crypto primitives -------------------------------------

fun ecPublicKey(x509: ByteArray): PublicKey =
    KeyFactory.getInstance("EC")
        .generatePublic(X509EncodedKeySpec(x509))

/** Software keypairs (tests; Android uses the Keystore). */
fun generateSoftwareIdentity(name: String):
        Triple<SyncIdentity, KeyPair, KeyPair> {
    fun pair(): KeyPair = KeyPairGenerator.getInstance("EC")
        .apply { initialize(ECGenParameterSpec("secp256r1")) }
        .generateKeyPair()
    val sign = pair(); val agree = pair()
    return Triple(SyncIdentity(name,
        syncB64(sign.public.encoded), syncB64(agree.public.encoded)),
        sign, agree)
}

fun ecdh(privateKey: PrivateKey, publicKey: PublicKey): ByteArray {
    val ka = KeyAgreement.getInstance("ECDH")
    ka.init(privateKey); ka.doPhase(publicKey, true)
    return ka.generateSecret()
}

fun hkdfSha256(ikm: ByteArray, salt: ByteArray,
               info: ByteArray, length: Int = 32): ByteArray {
    fun hmac(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }
    val prk = hmac(if (salt.isEmpty()) ByteArray(32) else salt, ikm)
    var out = ByteArray(0); var t = ByteArray(0); var i = 1
    while (out.size < length) {
        t = hmac(prk, t + info + byteArrayOf(i.toByte()))
        out += t; i++
    }
    return out.copyOf(length)
}

fun pbkdf2Sha256(password: String, salt: ByteArray,
                 iterations: Int): ByteArray =
    SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        .generateSecret(PBEKeySpec(password.toCharArray(),
            salt, iterations, 256)).encoded

fun aesGcmEncrypt(key: ByteArray, nonce: ByteArray,
                  plaintext: ByteArray, aad: ByteArray): ByteArray {
    val c = Cipher.getInstance("AES/GCM/NoPadding")
    c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"),
        GCMParameterSpec(128, nonce))
    c.updateAAD(aad)
    return c.doFinal(plaintext)
}

fun aesGcmDecrypt(key: ByteArray, nonce: ByteArray,
                  ciphertext: ByteArray, aad: ByteArray): ByteArray {
    val c = Cipher.getInstance("AES/GCM/NoPadding")
    c.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"),
        GCMParameterSpec(128, nonce))
    c.updateAAD(aad)
    return c.doFinal(ciphertext)
}

// ---- Package payload + envelope ----------------------------

fun serialiseSyncRecords(records: List<SyncRecord>): String =
    filterSyncRecords(records).joinToString("\n") { r ->
        val fields = r.fields.entries.sortedBy { it.key }
            .joinToString(" ") {
                syncB64Url(it.key.toByteArray(Charsets.UTF_8)) +
                    "=" + syncB64Url(
                        it.value.toByteArray(Charsets.UTF_8))
            }
        listOf(r.category,
            syncB64Url(r.id.toByteArray(Charsets.UTF_8)),
            r.updatedAt.toString(), if (r.deleted) "1" else "0",
            fields).joinToString(" ")
    }

/** v216 (crash-loop fix — trace
 *  audits/launcher-v215-refresh-loop-trace-2026-12-26.md
 *  §3/§6): the publish dedupe hash over record CONTENT
 *  only — category, id, tombstone flag and fields, never
 *  the per-publish updatedAt stamps. v215 hashed
 *  [serialiseSyncRecords] output (which carries
 *  updatedAt) while every publish stamped fresh times
 *  into its records first, so the dedupe gate could
 *  never fire: every consume was answered by a publish,
 *  forever, with no fixed point. Two publishes of
 *  unchanged state now hash identically. (The wire
 *  serialisation above is unchanged — updatedAt still
 *  travels; only the gate's comparison is
 *  content-derived.) */
fun syncRecordsContentHash(records: List<SyncRecord>):
        String {
    val sb = StringBuilder()
    val sorted = filterSyncRecords(records)
        .sortedWith(compareBy({ it.category }, { it.id }))
    for (r in sorted) {
        sb.append(r.category).append('|')
            .append(r.id).append('|')
            .append(if (r.deleted) "1" else "0")
            .append('|')
        for ((k, v) in r.fields.entries.sortedBy { it.key })
            sb.append(k).append('=')
                .append(syncB64Url(
                    v.toByteArray(Charsets.UTF_8)))
                .append(' ')
        sb.append('\n')
    }
    return syncSha256Hex(
        sb.toString().toByteArray(Charsets.UTF_8))
}

/** v218 (sync diversion/stranding audit,
 *  2026-12-26, §6 item 2): the chunked
 *  publish route's planning, pure. The
 *  fleet's shape (the Vault's v0.5.16 fix):
 *  when one signed package would exceed
 *  the transport cap, the publish splits
 *  into several ordinary packages, each
 *  carrying a GROUP OF WHOLE UPDATES —
 *  records are never split — broadcast in
 *  order to every peer, with the publish
 *  gate stamped only by the completed
 *  broadcast route.
 *  Length model, exact for this envelope:
 *  a package's text is a fixed header (the
 *  envelope: sender, recipients, nonce and
 *  signature lines — [envelopeChars],
 *  measured by the host from a real
 *  encryption of the same sender /
 *  recipients / categories) plus the
 *  base64 of the AES-GCM ciphertext, whose
 *  byte length is the payload's UTF-8
 *  length + the 16-byte GCM tag, base64
 *  being 4 chars per 3 bytes rounded up
 *  (syncB64 never wraps). A group's
 *  payload is [payloadFixedBytes] (the
 *  BOOKLOG header + have-vector line —
 *  the host passes the FULL set's fixed
 *  part, which over-estimates any group's:
 *  a subgroup's have line is never longer)
 *  plus the sum of its updates' serialised
 *  line lengths. Planning runs against
 *  cap − [SYNC_CHUNK_PLAN_MARGIN_CHARS]
 *  so the one inexact input (an ECDSA
 *  signature's DER length wobbles by a
 *  few chars between encryptions) can
 *  never push a planned group over the
 *  real cap; the host still verifies every
 *  group's real text before anything is
 *  committed or sent. */

/** Safety margin under the cap for chunk
 *  planning (see above). */
const val SYNC_CHUNK_PLAN_MARGIN_CHARS = 256

/** The exact text length of a package
 *  whose payload is [payloadBytes] UTF-8
 *  bytes under an envelope of
 *  [envelopeChars] chars. */
fun syncPackageTextLength(payloadBytes: Int,
                          envelopeChars: Int): Int =
    envelopeChars +
        4 * ((payloadBytes + 16 + 2) / 3)

/** Plan an over-cap publish as groups of
 *  whole updates: returns the update
 *  indices of each group, in order, every
 *  group's package within the cap — or
 *  null when ONE update alone cannot fit
 *  in any package (records are never
 *  split; the audit's addendum shows no
 *  Launcher record type can reach that —
 *  the case is refused, never forced). */
fun planSyncPublishChunks(
        updatePayloadBytes: List<Int>,
        payloadFixedBytes: Int,
        envelopeChars: Int,
        capChars: Int): List<List<Int>>? {
    val planCap = capChars -
        SYNC_CHUNK_PLAN_MARGIN_CHARS
    fun fits(payloadBytes: Int): Boolean =
        syncPackageTextLength(payloadBytes,
            envelopeChars) <= planCap
    val groups = mutableListOf<List<Int>>()
    var current = mutableListOf<Int>()
    var currentPayload = payloadFixedBytes
    for ((index, lineBytes) in
            updatePayloadBytes.withIndex()) {
        if (!fits(payloadFixedBytes + lineBytes))
            return null
        if (current.isNotEmpty() &&
                !fits(currentPayload + lineBytes)) {
            groups += current
            current = mutableListOf()
            currentPayload = payloadFixedBytes
        }
        current += index
        currentPayload += lineBytes
    }
    if (current.isNotEmpty()) groups += current
    return groups
}

fun parseSyncRecords(text: String): List<SyncRecord>? = try {
    if (text.isBlank()) emptyList() else text.lines()
        .filter { it.isNotBlank() }.map { line ->
            val p = line.split(" ")
            require(p.size >= 4)
            val fields = p.drop(4).filter { it.isNotBlank() }
                .associate {
                    val kv = it.split("=", limit = 2)
                    String(syncUnb64Url(kv[0]), Charsets.UTF_8) to
                        String(syncUnb64Url(kv[1]), Charsets.UTF_8)
                }
            SyncRecord(p[0],
                String(syncUnb64Url(p[1]), Charsets.UTF_8),
                p[2].toLong(), p[3] == "1", fields)
        }
} catch (e: Exception) { null }

data class SyncRecipientDevice(val identity: SyncIdentity)

data class SyncEnvelopeHeader(
    val createdAt: Long,
    val sender: SyncIdentity,
    val categories: List<String>,
    val deviceRecipientFingerprints: List<String>,
    val hasRecoveryRecipient: Boolean,
    val recoveryId: String?
)

sealed class SyncOpenResult {
    data class Ok(val header: SyncEnvelopeHeader,
                  val records: List<SyncRecord>,
                  val viaRecovery: Boolean,
                  val payloadText: String = "",
                  val updates: List<SyncUpdate> = emptyList(),
                  val have: HaveVector = HaveVector())
        : SyncOpenResult()
    data class Failed(val plainReason: String) : SyncOpenResult()
}

/**
 * Encrypt records into a signed text envelope.
 * [sign] signs with this device's signing private key
 * (Keystore on Android, software in tests).
 * At least one recipient (paired device or recovery) needed.
 */
fun encryptSyncPackage(
    records: List<SyncRecord>,
    sender: SyncIdentity,
    sign: (ByteArray) -> ByteArray,
    deviceRecipients: List<SyncIdentity>,
    recoveryKeyNormalised: String?,
    createdAt: Long,
    pbkdf2Iterations: Int = SYNC_PBKDF2_ITERATIONS,
    random: SecureRandom = SecureRandom()
): String {
    require(deviceRecipients.isNotEmpty() ||
        recoveryKeyNormalised != null) {
        "No recipient: pair a device or set a recovery key first"
    }
    val clean = filterSyncRecords(records)
    return encryptSyncPayload(
        serialiseSyncRecords(clean),
        clean.map { it.category }.distinct().sorted(),
        sender, sign, deviceRecipients, recoveryKeyNormalised,
        createdAt, pbkdf2Iterations, random)
}

/** Encrypt an arbitrary sync payload (update-log gossip). */
fun encryptSyncPayload(
    payloadText: String,
    categoriesIn: List<String>,
    sender: SyncIdentity,
    sign: (ByteArray) -> ByteArray,
    deviceRecipients: List<SyncIdentity>,
    recoveryKeyNormalised: String?,
    createdAt: Long,
    pbkdf2Iterations: Int = SYNC_PBKDF2_ITERATIONS,
    random: java.security.SecureRandom =
        java.security.SecureRandom()
): String {
    require(deviceRecipients.isNotEmpty() ||
        recoveryKeyNormalised != null) {
        "No recipient: pair a device or set a recovery key first"
    }
    val categories = categoriesIn.distinct().sorted()
    val contentKey = ByteArray(32).also { random.nextBytes(it) }
    val header = StringBuilder()
    header.append("BOOKSYNC/$SYNC_FORMAT_VERSION\n")
    header.append("created=$createdAt\n")
    header.append("senderName=" +
        syncB64(sender.deviceName.toByteArray(Charsets.UTF_8)) + "\n")
    header.append("senderSignKey=${sender.signPublicKeyB64}\n")
    header.append("senderAgreeKey=${sender.agreePublicKeyB64}\n")
    header.append("categories=${categories.joinToString(",")}\n")
    val aadBase = "BOOKSYNC/$SYNC_FORMAT_VERSION|" +
        "${sender.fingerprint}|$createdAt|" +
        categories.joinToString(",")
    for (rcpt in deviceRecipients) {
        val eph = KeyPairGenerator.getInstance("EC").apply {
            initialize(ECGenParameterSpec("secp256r1"))
        }.generateKeyPair()
        val shared = ecdh(eph.private,
            ecPublicKey(syncUnb64(rcpt.agreePublicKeyB64)))
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val kek = hkdfSha256(shared, salt,
            "book-sync-wrap|${rcpt.fingerprint}"
                .toByteArray(Charsets.UTF_8))
        val wrapNonce = ByteArray(12).also { random.nextBytes(it) }
        val wrapped = aesGcmEncrypt(kek, wrapNonce, contentKey,
            "$aadBase|device|${rcpt.fingerprint}"
                .toByteArray(Charsets.UTF_8))
        header.append("recipient=device:${rcpt.fingerprint}:" +
            "${syncB64(eph.public.encoded)}:${syncB64(salt)}:" +
            "${syncB64(wrapNonce)}:${syncB64(wrapped)}\n")
    }
    if (recoveryKeyNormalised != null) {
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val kek = pbkdf2Sha256(recoveryKeyNormalised, salt,
            pbkdf2Iterations)
        val wrapNonce = ByteArray(12).also { random.nextBytes(it) }
        val rid = recoveryKeyId(recoveryKeyNormalised)
        val wrapped = aesGcmEncrypt(kek, wrapNonce, contentKey,
            "$aadBase|recovery|$rid".toByteArray(Charsets.UTF_8))
        header.append("recipient=recovery:$rid:" +
            "$pbkdf2Iterations:${syncB64(salt)}:" +
            "${syncB64(wrapNonce)}:${syncB64(wrapped)}\n")
    }
    val nonce = ByteArray(12).also { random.nextBytes(it) }
    val ciphertext = aesGcmEncrypt(contentKey, nonce,
        payloadText.toByteArray(Charsets.UTF_8),
        aadBase.toByteArray(Charsets.UTF_8))
    header.append("nonce=${syncB64(nonce)}\n")
    header.append("ciphertext=${syncB64(ciphertext)}\n")
    val unsigned = header.toString()
    val sig = sign(unsigned.toByteArray(Charsets.UTF_8))
    return unsigned + "signature=${syncB64(sig)}\n"
}

fun parseSyncHeader(text: String): SyncEnvelopeHeader? {
    val map = envelopeLines(text) ?: return null
    return try {
        val sender = SyncIdentity(
            String(syncUnb64(map["senderName"] ?: return null),
                Charsets.UTF_8),
            map["senderSignKey"] ?: return null,
            map["senderAgreeKey"] ?: return null)
        ecPublicKey(syncUnb64(sender.signPublicKeyB64))
        ecPublicKey(syncUnb64(sender.agreePublicKeyB64))
        val rcpts = recipientLines(text)
        SyncEnvelopeHeader(
            createdAt = (map["created"] ?: return null).toLong(),
            sender = sender,
            categories = (map["categories"] ?: "")
                .split(",").filter { it.isNotBlank() },
            deviceRecipientFingerprints = rcpts
                .filter { it.startsWith("device:") }
                .map { it.split(":")[1] },
            hasRecoveryRecipient = rcpts
                .any { it.startsWith("recovery:") },
            recoveryId = rcpts
                .firstOrNull { it.startsWith("recovery:") }
                ?.split(":")?.getOrNull(1))
    } catch (e: Exception) { null }
}

private fun envelopeLines(text: String): Map<String, String>? {
    val lines = text.trim().lines()
    if (lines.firstOrNull() != "BOOKSYNC/$SYNC_FORMAT_VERSION")
        return null
    val map = mutableMapOf<String, String>()
    for (line in lines.drop(1)) {
        val eq = line.indexOf('=')
        if (eq > 0) map[line.substring(0, eq)] =
            line.substring(eq + 1)
    }
    return map
}

private fun recipientLines(text: String): List<String> =
    text.trim().lines()
        .filter { it.startsWith("recipient=") }
        .map { it.removePrefix("recipient=") }

/**
 * Verify + decrypt. [agree] runs ECDH with this device's
 * agreement private key (Keystore on Android). Exactly one
 * of device agreement / recovery key needs to succeed;
 * every failure is a plain reason, never partial data.
 */
fun decryptSyncPackage(
    text: String,
    ownFingerprint: String,
    agree: ((ByteArray) -> ByteArray)?,
    recoveryKeyNormalised: String?
): SyncOpenResult {
    val trimmed = text.trim()
    if (trimmed.length > 8_000_000) return SyncOpenResult.Failed(
        "That sync file is too large to be a Boo(k) package.")
    val header = parseSyncHeader(trimmed)
        ?: return SyncOpenResult.Failed(
            "That file isn't a Boo(k) sync package " +
                "(or it's a newer format this version " +
                "doesn't understand).")
    val map = envelopeLines(trimmed)!!
    // Signature covers everything before the signature line.
    val sigIdx = trimmed.lastIndexOf("\nsignature=")
    if (sigIdx < 0) return SyncOpenResult.Failed(
        "That package has no signature, so it can't be trusted.")
    val unsigned = trimmed.substring(0, sigIdx + 1)
    val sigOk = try {
        val v = Signature.getInstance("SHA256withECDSA")
        v.initVerify(ecPublicKey(
            syncUnb64(header.sender.signPublicKeyB64)))
        v.update(unsigned.toByteArray(Charsets.UTF_8))
        v.verify(syncUnb64(map["signature"] ?: ""))
    } catch (e: Exception) { false }
    if (!sigOk) return SyncOpenResult.Failed(
        "That package failed its signature check — it may " +
            "have been changed or damaged. Nothing was imported.")
    val aadBase = "BOOKSYNC/$SYNC_FORMAT_VERSION|" +
        "${header.sender.fingerprint}|${header.createdAt}|" +
        header.categories.joinToString(",")
    var contentKey: ByteArray? = null
    var viaRecovery = false
    for (rcpt in recipientLines(trimmed)) {
        val p = rcpt.split(":")
        try {
            if (p[0] == "device" && p[1] == ownFingerprint &&
                    agree != null && p.size == 6) {
                val shared = agree(syncUnb64(p[2]))
                val kek = hkdfSha256(shared, syncUnb64(p[3]),
                    "book-sync-wrap|$ownFingerprint"
                        .toByteArray(Charsets.UTF_8))
                contentKey = aesGcmDecrypt(kek, syncUnb64(p[4]),
                    syncUnb64(p[5]),
                    "$aadBase|device|$ownFingerprint"
                        .toByteArray(Charsets.UTF_8))
                break
            }
            if (p[0] == "recovery" &&
                    recoveryKeyNormalised != null && p.size == 6) {
                val iterations = p[2].toInt()
                if (iterations !in 10_000..2_000_000) continue
                val kek = pbkdf2Sha256(recoveryKeyNormalised,
                    syncUnb64(p[3]), iterations)
                contentKey = aesGcmDecrypt(kek, syncUnb64(p[4]),
                    syncUnb64(p[5]),
                    "$aadBase|recovery|${p[1]}"
                        .toByteArray(Charsets.UTF_8))
                viaRecovery = true
                break
            }
        } catch (e: Exception) {
            // Wrong key for this recipient slot: try the next,
            // then fail plainly below. Never partial data.
        }
    }
    val key = contentKey ?: return SyncOpenResult.Failed(
        when {
            recoveryKeyNormalised != null ->
                "That recovery key doesn't open this package. " +
                    "Check it and try again — nothing was imported."
            header.hasRecoveryRecipient &&
                ownFingerprint !in
                    header.deviceRecipientFingerprints ->
                "This package wasn't made for this device. " +
                    "Enter the recovery key it was made with, " +
                    "or pair this device and export again."
            else ->
                "This package wasn't made for this device, " +
                    "so it can't be opened here. Pair this " +
                    "device first, then export again."
        })
    val plain = try {
        aesGcmDecrypt(key, syncUnb64(map["nonce"] ?: ""),
            syncUnb64(map["ciphertext"] ?: ""),
            aadBase.toByteArray(Charsets.UTF_8))
    } catch (e: Exception) {
        return SyncOpenResult.Failed(
            "That package is damaged or was changed — " +
                "nothing was imported.")
    }
    val payloadText = String(plain, Charsets.UTF_8)
    val logPayload = parseSyncPayload(payloadText)
    if (logPayload != null) {
        return SyncOpenResult.Ok(header, emptyList(),
            viaRecovery, payloadText, logPayload.updates,
            logPayload.have)
    }
    val records = parseSyncRecords(payloadText)
        ?: return SyncOpenResult.Failed(
            "That package opened but its contents are " +
                "unreadable — nothing was imported.")
    return SyncOpenResult.Ok(header,
        filterSyncRecords(records), viaRecovery, payloadText)
}

fun softwareSign(privateKey: PrivateKey): (ByteArray) -> ByteArray =
    { data ->
        Signature.getInstance("SHA256withECDSA").apply {
            initSign(privateKey); update(data)
        }.sign()
    }

fun softwareAgree(privateKey: PrivateKey):
        (ByteArray) -> ByteArray =
    { ephPub -> ecdh(privateKey, ecPublicKey(ephPub)) }

/** v153 launcher side: browsing For now suggestions
 *  consumed from browser.suggestions records.
 *  Host/title/reason/visits only — the browser never
 *  publishes private data, raw searches or full URLs,
 *  and filterSyncRecords has already run on receipt.
 *  Suppressed hosts (Not now / Don't suggest here)
 *  are filtered by the caller. Pure. */
data class BrowsingSuggestion(val host: String,
                              val title: String,
                              val reason: String,
                              val visits: Int,
                              val updatedAt: Long)

fun browsingSuggestionsFromRecords(
    records: List<SyncRecord>,
    suppressedHosts: Set<String> = emptySet()
): List<BrowsingSuggestion> = records
    .filter { it.category ==
        SyncCategory.BROWSER_SUGGESTIONS.id &&
        !it.deleted }
    .mapNotNull { r ->
        val host = r.fields["host"]?.takeIf {
            it.isNotBlank() &&
                !it.contains('/') &&
                !it.contains(' ') }
            ?: return@mapNotNull null
        if (host in suppressedHosts) return@mapNotNull null
        BrowsingSuggestion(
            host.take(120),
            (r.fields["title"] ?: host).take(120),
            (r.fields["reason"] ?: "").take(160),
            r.fields["visits"]?.toIntOrNull() ?: 0,
            r.updatedAt)
    }
    .sortedWith(compareByDescending<BrowsingSuggestion> {
        it.visits }.thenByDescending { it.updatedAt })
    .take(6)

data class LauncherSuggestion(val label: String,
                              val packageName: String,
                              val reason: String)

/** Launcher app suggestions consumed into Discover.
 *  Gracefully empty when launcher sync is absent. */
fun launcherSuggestionsFromRecords(
    records: List<SyncRecord>
): List<LauncherSuggestion> = records
    .filter { it.category ==
        SyncCategory.LAUNCHER_SUGGESTIONS.id && !it.deleted }
    .mapNotNull { r ->
        val label = r.fields["label"]?.takeIf {
            it.isNotBlank() } ?: return@mapNotNull null
        val pkg = r.fields["package"]?.takeIf {
            it.matches(Regex("[a-zA-Z0-9_.]+")) }
            ?: return@mapNotNull null
        LauncherSuggestion(label.take(80), pkg,
            (r.fields["reason"] ?: "").take(160))
    }.take(6)

// ---- On-device server model (v0.5.1) -----------------------
// Barney: "Server should run on device." Every paired device
// IS a sync server by default whenever sync is on — the
// mailbox/gossip server is not an optional home-host extra.
// Android background limits are stated plainly: without the
// always-on foreground service, the server runs while the
// app is open and during background-sync job windows, and
// Android may pause it in between. A relay/VPS is only an
// optional fallback, never required.

/** The device server runs whenever sync is on and at least
 *  one device is paired (nothing to serve/advertise before
 *  pairing — no fingerprint broadcast to the LAN). */
fun syncServerShouldRun(syncEnabled: Boolean,
                        pairedCount: Int): Boolean =
    syncEnabled && pairedCount > 0

/** v0.5.0 -> v0.5.1 master-switch migration. Fresh installs
 *  and unpaired installs default ON (server ready, silent
 *  until paired). An existing paired install keeps the
 *  user's v0.5.0 choice: on if any route was on, off if
 *  they had every route off. */
fun migrateSyncEnabled(hasStoredValue: Boolean,
                       storedValue: Boolean,
                       pairedCount: Int,
                       lanEnabled: Boolean,
                       hostEnabled: Boolean,
                       relayEnabled: Boolean): Boolean =
    if (hasStoredValue) storedValue
    else pairedCount == 0 || lanEnabled || hostEnabled ||
        relayEnabled

/** Plain server status for Settings > Sync. Exactly one of
 *  running / paused by Android / off / ready-to-pair. */
fun syncServerStatusLabel(syncEnabled: Boolean,
                          pairedCount: Int,
                          running: Boolean,
                          alwaysOn: Boolean,
                          port: Int,
                          lastError: String): String = when {
    !syncEnabled ->
        "Server off — sync is off on this device. " +
            "Paired devices can't sync here until you " +
            "turn sync back on."
    pairedCount == 0 ->
        "Server ready — pair a device and this device " +
            "starts serving sync automatically. Nothing " +
            "is advertised on your network before that."
    running && alwaysOn ->
        "Server running on this device, always-on " +
            "(port $port). Paired devices can sync " +
            "here any time on this network."
    running ->
        "Server running on this device (port $port). " +
            "Paired devices on this network can sync " +
            "here now."
    else ->
        "Server paused by Android — it runs while " +
            "Boo(k) is open and during background sync, " +
            "and Android may pause it in between. " +
            "Turn on Always-on host below to keep it " +
            "running (shows a notification)." +
            if (lastError.isNotBlank())
                " Last error: $lastError" else ""
}

// ---- Shared sync schedule / rendezvous windows (v0.5.1) ----
// Barney: periodic auto-sync on BOTH sides so devices know
// exactly when to send/receive; the server need not be
// always on. Paired devices agree the same clock-aligned
// windows (epoch-aligned, timezone-independent): at each
// window both wake (server + client), exchange what's
// missing, then sleep. A missed window catches up at the
// next one (or sooner on app open / on-change nudge).

val SYNC_WINDOW_OPTIONS_MINUTES = listOf(15, 30, 60, 360)
const val SYNC_WINDOW_LENGTH_MS = 3 * 60_000L

fun syncWindowIntervalMs(minutes: Int): Long =
    minutes.coerceIn(5, 24 * 60) * 60_000L

/** Start of the window containing [now] (aligned clock). */
fun syncWindowStart(now: Long, minutes: Int): Long {
    val interval = syncWindowIntervalMs(minutes)
    return now - Math.floorMod(now, interval)
}

/** Next rendezvous both paired devices compute identically. */
fun nextSyncWindowStart(now: Long, minutes: Int): Long =
    syncWindowStart(now, minutes) +
        syncWindowIntervalMs(minutes)

fun isInSyncWindow(now: Long, minutes: Int): Boolean =
    now - syncWindowStart(now, minutes) <
        SYNC_WINDOW_LENGTH_MS

/** A whole window passed with no successful sync since
 *  before it: catch up now rather than waiting again. */
fun missedSyncWindow(lastSyncAt: Long, now: Long,
                     minutes: Int): Boolean =
    lastSyncAt > 0 &&
        lastSyncAt < syncWindowStart(now, minutes) &&
        !isInSyncWindow(now, minutes)

/** Status at a glance, plain words only (no jargon in UI):
 *  Synced / Waiting / Paused / Problem / Add a device. */
fun syncGlanceStatus(syncEnabled: Boolean,
                     pairedCount: Int,
                     lastSyncAt: Long,
                     lastStatus: String,
                     serverRunning: Boolean): String = when {
    !syncEnabled -> "Paused — sync is off on this device"
    pairedCount == 0 ->
        "Add a device to start syncing"
    "fail" in lastStatus.lowercase() ||
        lastStatus.contains("couldn't", ignoreCase = true) ||
        "refused" in lastStatus.lowercase() ->
        "Problem — $lastStatus"
    lastSyncAt <= 0 ->
        "Waiting — first sync at the next window, " +
            "or tap Sync now"
    serverRunning ->
        "Synced — this device is serving your " +
            "paired devices now"
    else -> "Synced — devices wake together at each " +
        "sync window"
}
