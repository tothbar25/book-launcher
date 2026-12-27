package com.walhsys.foldduo

import com.walhsys.bookcore.sync.filterSyncRecords
import com.walhsys.bookcore.sync.syncB64Url
import com.walhsys.bookcore.sync.syncSha256Hex

/**
 * v222 (Commission 2, Steps 2–3): the Launcher's
 * profile-sync ADAPTER SHIM. The in-tree copies of
 * the sync stack (SyncCore.kt, SyncLogCore.kt,
 * SyncAutoCore.kt — 2,243 lines) are DELETED; the
 * production merge / log / envelope / auto-join
 * paths ARE the shared profile-sync core
 * (com.walhsys.bookcore.sync, BookCore 0.3.0),
 * compiled into this app from
 * ecosystem/shared-core/kotlin/profile-sync. The
 * typealiases below keep the app's own type names
 * resolving to the core's types, so the adoption is
 * a wiring change at each call site (explicit core
 * imports for functions and constants), not a
 * rename of the app's vocabulary. The three-legged
 * proof (unmodified vector harness, Step-0 golden
 * fixtures, deletion) is recorded in the v222
 * HANDOVER, Block A.
 */

typealias SyncCategory =
    com.walhsys.bookcore.sync.SyncCategory
typealias SyncRecord =
    com.walhsys.bookcore.sync.SyncRecord
typealias SyncMergeReport =
    com.walhsys.bookcore.sync.SyncMergeReport
typealias SyncIdentity =
    com.walhsys.bookcore.sync.SyncIdentity
typealias SyncRecipientDevice =
    com.walhsys.bookcore.sync.SyncRecipientDevice
typealias SyncEnvelopeHeader =
    com.walhsys.bookcore.sync.SyncEnvelopeHeader
typealias SyncOpenResult =
    com.walhsys.bookcore.sync.SyncOpenResult
typealias BrowsingSuggestion =
    com.walhsys.bookcore.sync.BrowsingSuggestion
typealias LauncherSuggestion =
    com.walhsys.bookcore.sync.LauncherSuggestion
typealias SyncUpdate =
    com.walhsys.bookcore.sync.SyncUpdate
typealias HaveVector =
    com.walhsys.bookcore.sync.HaveVector
typealias Revocation =
    com.walhsys.bookcore.sync.Revocation
typealias SyncLog =
    com.walhsys.bookcore.sync.SyncLog
typealias SyncPayload =
    com.walhsys.bookcore.sync.SyncPayload
typealias EcosystemApp =
    com.walhsys.bookcore.sync.EcosystemApp
typealias AutoJoinDecision =
    com.walhsys.bookcore.sync.AutoJoinDecision
typealias EpochFreshness =
    com.walhsys.bookcore.sync.EpochFreshness

/** Publish-trigger policy, adapter-side by design
 *  (plan §A3): the content hash the Launcher's
 *  publish gate compares — a hash over the
 *  time-free content of the record set (category,
 *  id, tombstone flag, field values; NOT updatedAt),
 *  so two publishes of unchanged state hash
 *  identically and the dedupe gate can fire. Moved
 *  verbatim from the deleted SyncCore.kt; it feeds
 *  the core's filter, so its output is unchanged. */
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

/** v222 Step 5: the local char-cap publish planner
 *  that stood here temporarily through Step 3 is
 *  DELETED. PublishCore's parcel-byte planner
 *  (planChunks / parcelBytes / PARCEL_BUDGET_BYTES)
 *  is canonical — Brick A R4: Binder bills bytes,
 *  and the old 400,000-char cap parcels to
 *  ~800,000 bytes, the shape the Vault's v0.5.17
 *  crash trace convicted. The publish path in
 *  SyncLauncher.kt plans and measures with the
 *  core's functions only. */
