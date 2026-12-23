package com.walhsys.foldduo

import java.security.Signature

/**
 * Signed update log + gossip anti-entropy (v0.5.0).
 *
 * Every paired device is a full replica and a server/host.
 * Each change is an update signed by its origin device,
 * hash-chained to that device's previous update with a
 * monotonic sequence number — like a blockchain in that
 * one narrow sense. There is no mining, no coins and no
 * global consensus: your devices trust each other because
 * you paired them, and signatures prove which device each
 * update came from. Strangers cannot join or forge.
 *
 * Any two devices meeting (LAN direct, home host, relay
 * mailbox, file package) exchange have-vectors and the
 * signed updates the other is missing, verify signature +
 * hash + chain before merging, and forward updates that
 * originated on third devices — so A->B->C propagates
 * without A and C ever meeting. Merge is deterministic:
 * last-writer-wins per record by (timestamp, origin
 * device id), tombstones for delete/forget, revocation
 * records reject a revoked device's later updates.
 * Private-tab data never enters the log (filterSyncRecords
 * runs on generation and on receipt).
 */

data class SyncUpdate(
    val originDeviceId: String,
    val originFingerprint: String,
    val signPublicKeyB64: String,
    val agreePublicKeyB64: String,
    val seq: Long,
    val prevHash: String,
    val timestamp: Long,
    val record: SyncRecord,
    val hash: String,
    val signatureB64: String
) {
    fun canonical(): String = listOf(
        "BOOKUPDATE/1", originDeviceId, originFingerprint,
        seq.toString(), prevHash, timestamp.toString(),
        serialiseRecordForLog(
            record.copy(originDeviceId = originDeviceId))
    ).joinToString("\n")

    fun computeHash(): String =
        syncSha256Hex(canonical().toByteArray(Charsets.UTF_8))

    fun verify(): Boolean {
        if (hash != computeHash()) return false
        // Origin id must derive from the claimed keys.
        val identity = SyncIdentity("", signPublicKeyB64,
            agreePublicKeyB64)
        if (identity.deviceId != originDeviceId ||
            identity.fingerprint != originFingerprint)
            return false
        return try {
            val v = Signature.getInstance("SHA256withECDSA")
            v.initVerify(ecPublicKey(syncUnb64(signPublicKeyB64)))
            v.update(canonical().toByteArray(Charsets.UTF_8))
            v.verify(syncUnb64(signatureB64))
        } catch (e: Exception) { false }
    }
}

fun createSyncUpdate(
    identity: SyncIdentity,
    sign: (ByteArray) -> ByteArray,
    seq: Long,
    prevHash: String,
    timestamp: Long,
    record: SyncRecord
): SyncUpdate {
    val unsigned = SyncUpdate(
        originDeviceId = identity.deviceId,
        originFingerprint = identity.fingerprint,
        signPublicKeyB64 = identity.signPublicKeyB64,
        agreePublicKeyB64 = identity.agreePublicKeyB64,
        seq = seq, prevHash = prevHash, timestamp = timestamp,
        record = record.copy(originDeviceId = identity.deviceId),
        hash = "", signatureB64 = "")
    val hash = unsigned.computeHash()
    val sig = sign(unsigned.canonical()
        .toByteArray(Charsets.UTF_8))
    return unsigned.copy(hash = hash, signatureB64 = syncB64(sig))
}

/** What a device has: per origin, highest seq seen, head
 *  hash at that seq, seqs compacted away (superseded), and
 *  any gaps below the maximum still missing. */
data class HaveVector(
    val maxSeq: Map<String, Long> = emptyMap(),
    val headHash: Map<String, String> = emptyMap(),
    val compactedThrough: Map<String, Long> = emptyMap(),
    val missing: Map<String, Set<Long>> = emptyMap()
) {
    fun has(origin: String, seq: Long): Boolean {
        if (seq <= (compactedThrough[origin] ?: 0L)) return true
        if (seq > (maxSeq[origin] ?: 0L)) return false
        return seq !in (missing[origin] ?: emptySet())
    }

    fun serialise(): String {
        val origins = (maxSeq.keys + compactedThrough.keys)
            .distinct().sorted()
        return origins.joinToString(";") { o ->
            listOf(o, (maxSeq[o] ?: 0L).toString(),
                headHash[o] ?: "",
                (compactedThrough[o] ?: 0L).toString(),
                (missing[o] ?: emptySet()).sorted()
                    .joinToString(",")
            ).joinToString(":")
        }
    }

    companion object {
        fun parse(s: String): HaveVector {
            if (s.isBlank()) return HaveVector()
            val maxSeq = mutableMapOf<String, Long>()
            val head = mutableMapOf<String, String>()
            val compacted = mutableMapOf<String, Long>()
            val missing = mutableMapOf<String, Set<Long>>()
            for (part in s.split(";")) {
                val p = part.split(":")
                if (p.size < 5) continue
                maxSeq[p[0]] = p[1].toLongOrNull() ?: 0L
                if (p[2].isNotBlank()) head[p[0]] = p[2]
                compacted[p[0]] = p[3].toLongOrNull() ?: 0L
                if (p[4].isNotBlank()) missing[p[0]] =
                    p[4].split(",")
                        .mapNotNull { it.toLongOrNull() }.toSet()
            }
            return HaveVector(maxSeq, head, compacted, missing)
        }
    }
}

data class Revocation(val deviceId: String,
                      val fingerprint: String,
                      val revokedAt: Long,
                      val revokedByDeviceId: String)

const val SYNC_REVOCATION_CATEGORY = "revocation"
const val SYNC_LOG_MAX_UPDATES = 5000

class SyncLog(
    updates: List<SyncUpdate> = emptyList(),
    compactedThrough: Map<String, Long> = emptyMap()
) {
    private val byKey = LinkedHashMap<Pair<String, Long>,
        SyncUpdate>()
    private val compacted = compactedThrough.toMutableMap()
    val forkedOrigins = mutableSetOf<String>()

    init {
        for (u in updates) byKey[u.originDeviceId to u.seq] = u
    }

    fun updates(): List<SyncUpdate> = byKey.values
        .sortedWith(compareBy({ it.originDeviceId }, { it.seq }))

    fun size(): Int = byKey.size

    fun head(origin: String): SyncUpdate? = byKey.values
        .filter { it.originDeviceId == origin }
        .maxByOrNull { it.seq }

    fun nextSeq(origin: String): Long =
        maxOf(head(origin)?.seq ?: 0L,
            compacted[origin] ?: 0L) + 1

    fun haveVector(): HaveVector {
        val origins = (byKey.keys.map { it.first } +
            compacted.keys).distinct()
        val maxSeq = mutableMapOf<String, Long>()
        val headHash = mutableMapOf<String, String>()
        val missing = mutableMapOf<String, Set<Long>>()
        for (o in origins) {
            val seqs = byKey.keys.filter { it.first == o }
                .map { it.second }.toSet()
            val max = maxOf(seqs.maxOrNull() ?: 0L,
                compacted[o] ?: 0L)
            maxSeq[o] = max
            head(o)?.let { headHash[o] = it.hash }
            val gaps = (1..max).filter { seq ->
                seq > (compacted[o] ?: 0L) && seq !in seqs
            }.toSet()
            if (gaps.isNotEmpty()) missing[o] = gaps
        }
        return HaveVector(maxSeq, headHash,
            compacted.toMap(), missing)
    }

    fun revocations(): Map<String, Revocation> {
        val out = mutableMapOf<String, Revocation>()
        for (u in updates()) {
            if (u.record.category == SYNC_REVOCATION_CATEGORY) {
                val target = u.record.id
                val at = u.record.fields["revokedAt"]
                    ?.toLongOrNull() ?: u.timestamp
                val existing = out[target]
                if (existing == null || at < existing.revokedAt) {
                    out[target] = Revocation(target,
                        u.record.fields["fingerprint"] ?: "",
                        at, u.originDeviceId)
                }
            }
        }
        return out
    }

    private fun isRevokedAfter(u: SyncUpdate,
                               revocations: Map<String,
                                   Revocation>): Boolean {
        if (u.record.category == SYNC_REVOCATION_CATEGORY)
            return false
        val rev = revocations[u.originDeviceId] ?: return false
        return u.timestamp > rev.revokedAt
    }

    data class IngestReport(
        val accepted: Int = 0, val alreadyHad: Int = 0,
        val rejectedTampered: Int = 0,
        val rejectedRevoked: Int = 0,
        val rejectedFork: Int = 0,
        val rejectedCategory: Int = 0,
        val gaps: Int = 0
    )

    /**
     * Verify and store updates from a peer. Signature, hash
     * and origin-key binding are always checked. Chain gaps
     * are tracked in the have-vector and filled by later
     * gossip; a verified update still merges (its signature
     * proves origin) and the chain link is checked when the
     * predecessor is present. A second, different update
     * with the same origin+seq is a fork and is rejected.
     */
    fun ingest(incoming: List<SyncUpdate>,
               enabledCategories: Set<String>): IngestReport {
        var accepted = 0; var already = 0; var tampered = 0
        var revoked = 0; var fork = 0; var category = 0
        // Revocations in this batch apply to the batch too.
        val batchRevocations = SyncLog(
            updates() + incoming.filter {
                it.record.category == SYNC_REVOCATION_CATEGORY &&
                    it.verify()
            }).revocations()
        for (u in incoming.sortedWith(
                compareBy({ it.originDeviceId }, { it.seq }))) {
            if (!u.verify()) { tampered++; continue }
            val cat = u.record.category
            // Local categories respect toggles; foreign
            // namespaces verify + store-and-forward without
            // ever applying locally.
            if (cat != SYNC_REVOCATION_CATEGORY &&
                !isForeignSyncCategory(cat) &&
                cat !in enabledCategories) {
                category++; continue
            }
            if (cat != SYNC_REVOCATION_CATEGORY &&
                filterSyncRecords(listOf(u.record)).isEmpty()) {
                tampered++; continue
            }
            if (isRevokedAfter(u, batchRevocations)) {
                revoked++; continue
            }
            val key = u.originDeviceId to u.seq
            val existing = byKey[key]
            if (existing != null) {
                if (existing.hash == u.hash) already++
                else {
                    fork++; forkedOrigins.add(u.originDeviceId)
                }
                continue
            }
            // Chain link check when predecessor is known.
            val prev = byKey[u.originDeviceId to (u.seq - 1)]
            if (prev != null && u.prevHash != prev.hash) {
                fork++; forkedOrigins.add(u.originDeviceId)
                continue
            }
            if (u.seq == 1L && u.prevHash.isNotEmpty() &&
                u.prevHash != GENESIS_HASH) {
                tampered++; continue
            }
            byKey[key] = u
            accepted++
        }
        val gaps = haveVector().missing.values
            .sumOf { it.size }
        return IngestReport(accepted, already, tampered,
            revoked, fork, category, gaps)
    }

    /** Updates the peer is missing, per its have-vector.
     *  Includes third-device updates (store-and-forward),
     *  excludes revoked-after updates. */
    fun missingFor(peerHave: HaveVector): List<SyncUpdate> {
        val revocations = revocations()
        return updates().filter { u ->
            !peerHave.has(u.originDeviceId, u.seq) &&
                !isRevokedAfter(u, revocations)
        }
    }

    /** Current state: deterministic LWW per record by
     *  (record timestamp, origin device id). Revocation
     *  records are not state. */
    fun stateRecords(): List<SyncRecord> {
        val revocations = revocations()
        val best = mutableMapOf<Pair<String, String>,
            SyncUpdate>()
        for (u in updates()) {
            if (u.record.category == SYNC_REVOCATION_CATEGORY)
                continue
            if (isRevokedAfter(u, revocations)) continue
            val key = u.record.category to u.record.id
            val cur = best[key]
            if (cur == null ||
                compareRecordWriters(u, cur) > 0) best[key] = u
        }
        return best.values.map { it.record }
    }

    /** Bound the log: keep the latest update per record,
     *  all revocations, and per-origin heads; superseded
     *  seqs become compactedThrough in the have-vector. */
    fun compacted(maxUpdates: Int = SYNC_LOG_MAX_UPDATES):
            SyncLog {
        if (byKey.size <= maxUpdates) return this
        val keep = mutableSetOf<Pair<String, Long>>()
        val latest = mutableMapOf<Pair<String, String>,
            SyncUpdate>()
        for (u in updates()) {
            if (u.record.category == SYNC_REVOCATION_CATEGORY) {
                keep.add(u.originDeviceId to u.seq)
                continue
            }
            val key = u.record.category to u.record.id
            val cur = latest[key]
            if (cur == null || compareRecordWriters(u, cur) > 0)
                latest[key] = u
        }
        latest.values.forEach {
            keep.add(it.originDeviceId to it.seq) }
        val origins = byKey.keys.map { it.first }.distinct()
        for (o in origins) head(o)?.let {
            keep.add(o to it.seq) }
        val newCompacted = compacted.toMutableMap()
        for (o in origins) {
            val dropped = byKey.keys
                .filter { it.first == o && it !in keep }
                .map { it.second }
            if (dropped.isNotEmpty()) {
                // Only claim contiguous compaction from the
                // bottom; gaps above stay honest gaps.
                var through = newCompacted[o] ?: 0L
                val keptSeqs = keep.filter { it.first == o }
                    .map { it.second }.toSet()
                while (through + 1 <= (head(o)?.seq ?: 0L) &&
                    (through + 1) !in keptSeqs) through++
                newCompacted[o] = through
            }
        }
        return SyncLog(updates().filter {
            (it.originDeviceId to it.seq) in keep },
            newCompacted)
    }

    fun compactedThrough(): Map<String, Long> =
        compacted.toMap()

    companion object {
        const val GENESIS_HASH = "genesis"
    }
}

fun compareRecordWriters(a: SyncUpdate, b: SyncUpdate): Int {
    val byTime = a.record.updatedAt.compareTo(b.record.updatedAt)
    if (byTime != 0) return byTime
    return a.originDeviceId.compareTo(b.originDeviceId)
}

// ---- Log serialisation (package payload) -------------------

fun serialiseSyncUpdate(u: SyncUpdate): String = listOf(
    u.originDeviceId, u.originFingerprint,
    u.signPublicKeyB64, u.agreePublicKeyB64,
    u.seq.toString(), u.prevHash, u.timestamp.toString(),
    syncB64(serialiseRecordForLog(u.record)
        .toByteArray(Charsets.UTF_8)),
    u.hash, u.signatureB64
).joinToString(" ")

fun parseSyncUpdate(line: String): SyncUpdate? = try {
    val p = line.split(" ")
    if (p.size != 10) null else {
        val record = parseSyncRecords(
            String(syncUnb64(p[7]), Charsets.UTF_8))
            ?.firstOrNull()
        // Revocation records are not sync categories; parse
        // them through the same record line format manually.
        val rec = record ?: parseRevocationRecord(p[7])
        if (rec == null) null else SyncUpdate(
            p[0], p[1], p[2], p[3], p[4].toLong(), p[5],
            p[6].toLong(), rec, p[8], p[9])
    }
} catch (e: Exception) { null }

private fun parseRevocationRecord(b64Line: String): SyncRecord? {
    // serialiseSyncRecords drops unknown categories, so
    // revocations are serialised with a dedicated line:
    // revocation <syncB64 id> <time> 0 <syncB64 k>=<syncB64 v> ...
    val text = String(syncUnb64(b64Line), Charsets.UTF_8)
    if (!text.startsWith("revocation ")) return null
    val p = text.split(" ")
    if (p.size < 4) return null
    val fields = p.drop(4).filter { it.isNotBlank() }
        .associate {
            val kv = it.split("=", limit = 2)
            String(syncUnb64Url(kv[0]), Charsets.UTF_8) to
                String(syncUnb64Url(kv[1]), Charsets.UTF_8)
        }
    return SyncRecord(SYNC_REVOCATION_CATEGORY,
        String(syncUnb64Url(p[1]), Charsets.UTF_8),
        p[2].toLong(), false, fields)
}

fun serialiseRecordForLog(r: SyncRecord): String =
    if (r.category == SYNC_REVOCATION_CATEGORY) {
        val fields = r.fields.entries.sortedBy { it.key }
            .joinToString(" ") {
                syncB64Url(it.key.toByteArray(Charsets.UTF_8)) +
                    "=" + syncB64Url(
                        it.value.toByteArray(Charsets.UTF_8))
            }
        listOf("revocation",
            syncB64Url(r.id.toByteArray(Charsets.UTF_8)),
            r.updatedAt.toString(), "0", fields)
            .joinToString(" ")
    } else serialiseSyncRecords(listOf(r))

/** Package payload v2: have-vector + signed updates. */
fun serialiseSyncPayload(updates: List<SyncUpdate>,
                         have: HaveVector): String =
    buildString {
        append("BOOKLOG/1\n")
        append("have=").append(have.serialise()).append("\n")
        for (u in updates) {
            // Re-serialise record via log-safe path.
            val fixed = u.copy(record = u.record)
            append(serialiseSyncUpdateWithRecord(fixed))
                .append("\n")
        }
    }

private fun serialiseSyncUpdateWithRecord(u: SyncUpdate):
        String = listOf(
    u.originDeviceId, u.originFingerprint,
    u.signPublicKeyB64, u.agreePublicKeyB64,
    u.seq.toString(), u.prevHash, u.timestamp.toString(),
    syncB64(serialiseRecordForLog(u.record)
        .toByteArray(Charsets.UTF_8)),
    u.hash, u.signatureB64
).joinToString(" ")

data class SyncPayload(val updates: List<SyncUpdate>,
                       val have: HaveVector)

fun parseSyncPayload(text: String): SyncPayload? {
    val lines = text.lines().filter { it.isNotBlank() }
    if (lines.firstOrNull() != "BOOKLOG/1") return null
    var have = HaveVector()
    val updates = mutableListOf<SyncUpdate>()
    for (line in lines.drop(1)) {
        if (line.startsWith("have=")) {
            have = HaveVector.parse(line.removePrefix("have="))
        } else {
            parseSyncUpdate(line)?.let { updates.add(it) }
        }
    }
    return SyncPayload(updates, have)
}
