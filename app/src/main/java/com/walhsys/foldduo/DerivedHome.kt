package com.walhsys.foldduo

import android.content.Context
import android.os.Process
import android.os.UserHandle

/**
 * v219 (reload traces, L1/L4): the persisted DERIVED-HOME
 * snapshot. Everything the user ARRANGED was already
 * persisted (HomeData); everything the app DERIVED — the
 * app list, the For now shelf, the Discover feed, the
 * capsule's last derivation — was memory-only, so a cold
 * return re-derived it in the open and the home visibly
 * reloaded even though no user data was ever lost.
 *
 * This file is the one on-disk record for those
 * derivations: written whenever a derivation lands, read
 * as the SEED of the next composition/birth, and healed
 * by the existing fingerprint/TTL/reconcile machinery.
 * The codecs are pure (field-escaped, tab/newline
 * framed) so the round-trips execute in the JVM suite.
 */

private fun escField(s: String): String = s
    .replace("%", "%25").replace("\t", "%09")
    .replace("\n", "%0A").replace("\r", "%0D")

private fun unescField(s: String): String = s
    .replace("%0D", "\r").replace("%0A", "\n")
    .replace("%09", "\t").replace("%25", "%")

private fun encodeRecords(records: List<List<String>>): String =
    records.joinToString("\n") { rec ->
        rec.joinToString("\t") { escField(it) } }

private fun decodeRecords(text: String): List<List<String>> =
    if (text.isBlank()) emptyList()
    else text.split("\n").filter { it.isNotEmpty() }
        .map { line -> line.split("\t").map { unescField(it) } }

/** App-list metadata — everything an [AppEntry] needs
 *  except its icon pixels (those are the disk icon
 *  cache's job, L3) and its [UserHandle] (re-matched
 *  against the live profiles by hash at seed time). */
data class AppMeta(
    val label: String, val pkg: String, val cls: String,
    val userHash: Int, val category: String,
    val autoCategory: String, val installedAt: Long)

fun encodeAppMetas(metas: List<AppMeta>): String =
    encodeRecords(metas.map { listOf(it.label, it.pkg,
        it.cls, it.userHash.toString(), it.category,
        it.autoCategory, it.installedAt.toString()) })

fun decodeAppMetas(text: String): List<AppMeta> =
    decodeRecords(text).mapNotNull { f ->
        if (f.size < 7) null else AppMeta(
            f[0], f[1], f[2], f[3].toIntOrNull() ?: 0,
            f[4], f[5], f[6].toLongOrNull() ?: 0L) }

/** The last computed For now shelf: packages in order,
 *  the top reason (nullable), and when it was computed. */
data class ShelfSnapshot(val packages: List<String>,
                         val reason: String?,
                         val atMs: Long)

fun encodeShelf(s: ShelfSnapshot): String =
    encodeRecords(listOf(
        listOf("at", s.atMs.toString(),
            "reason", s.reason ?: "") +
        s.packages))

fun decodeShelf(text: String): ShelfSnapshot? {
    val rec = decodeRecords(text).firstOrNull()
        ?: return null
    if (rec.size < 4 || rec[0] != "at") return null
    return ShelfSnapshot(
        packages = rec.drop(4),
        reason = rec[3].ifEmpty { null },
        atMs = rec[1].toLongOrNull() ?: 0L)
}

/** The last Discover feed: cache key, fetch time, and
 *  the items themselves (stale-then-refresh under the
 *  existing 30-minute TTL). */
data class FeedSnapshot(val key: String,
                        val fetchedAt: Long,
                        val items: List<NewsItem>)

fun encodeFeed(s: FeedSnapshot): String {
    val head = listOf(listOf("key", s.key,
        "at", s.fetchedAt.toString()))
    val rows = s.items.map { listOf(it.title, it.link,
        it.source, it.sourceId, it.category,
        it.published, it.publishedAt.toString(),
        it.imageUrl ?: "", it.topics.joinToString("|"),
        it.kind) }
    return encodeRecords(head + rows)
}

fun decodeFeed(text: String): FeedSnapshot? {
    val recs = decodeRecords(text)
    val head = recs.firstOrNull() ?: return null
    if (head.size < 4 || head[0] != "key") return null
    val items = recs.drop(1).mapNotNull { f ->
        if (f.size < 10) null else NewsItem(
            title = f[0], link = f[1], source = f[2],
            sourceId = f[3], category = f[4],
            published = f[5],
            publishedAt = f[6].toLongOrNull() ?: 0L,
            imageUrl = f[7].ifEmpty { null },
            topics = if (f[8].isEmpty()) emptyList()
                else f[8].split("|"),
            kind = f[9].ifEmpty { "news" })
    }
    return FeedSnapshot(head[1],
        head[3].toLongOrNull() ?: 0L, items)
}

/** One capsule event as persisted for L4: the fields a
 *  cold birth needs to derive the REAL set first.
 *  Icons and PendingIntents are not persisted — a
 *  seeded event's tap falls back to launching the
 *  package (IslandEvent's documented fallback), and
 *  the listener's seed replaces seeded events with
 *  the live ones on connect. */
data class CapsuleRecord(
    val key: String, val pkg: String, val id: Int,
    val appLabel: String, val title: String,
    val text: String, val ongoing: Boolean,
    val isMedia: Boolean, val isCall: Boolean,
    val postTimeMs: Long)

fun encodeCapsule(records: List<CapsuleRecord>): String =
    encodeRecords(records.map { listOf(it.key, it.pkg,
        it.id.toString(), it.appLabel, it.title,
        it.text, if (it.ongoing) "1" else "0",
        if (it.isMedia) "1" else "0",
        if (it.isCall) "1" else "0",
        it.postTimeMs.toString()) })

fun decodeCapsule(text: String): List<CapsuleRecord> =
    decodeRecords(text).mapNotNull { f ->
        if (f.size < 10) null else CapsuleRecord(
            f[0], f[1], f[2].toIntOrNull() ?: 0,
            f[3], f[4], f[5], f[6] == "1",
            f[7] == "1", f[8] == "1",
            f[9].toLongOrNull() ?: 0L) }

fun capsuleRecordOf(e: IslandEvent): CapsuleRecord =
    CapsuleRecord(e.key, e.pkg, e.id, e.appLabel,
        e.title, e.text, e.ongoing, e.isMedia,
        e.isCall, e.postTimeMs)

fun capsuleEventOf(r: CapsuleRecord): IslandEvent =
    IslandEvent(id = r.id, appLabel = r.appLabel,
        title = r.title, text = r.text, pkg = r.pkg,
        ongoing = r.ongoing, key = r.key,
        isMedia = r.isMedia, isCall = r.isCall,
        postTimeMs = r.postTimeMs)

/** The SharedPreferences home of the snapshot. Kept
 *  OUT of the main "foldduo" prefs: this is derived
 *  cache, never user data, and clearing it must only
 *  ever cost one cold derivation. */
object DerivedHomeStore {
    private const val PREFS = "foldduo_derived"
    private const val K_APPS = "derivedAppsV219"
    private const val K_SHELF = "derivedShelfV219"
    private const val K_FEED = "derivedFeedV219"
    private const val K_CAPSULE = "capsuleDerivationV219"

    private fun prefs(c: Context) =
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun saveApps(c: Context, apps: List<AppEntry>) {
        // v220 (S2, snapshot soft-spot closure —
        // ruled by HQ 27 Dec 14:50): commit(),
        // not apply(). The v219 saves were all
        // apply()-async: a write issued in a
        // dying process's final seconds could be
        // lost before QueuedWork flushed, leaving
        // no trace (the first-birth trace's one
        // soft spot). The apps snapshot is the
        // seed the whole home opens from — it is
        // now on disk before this call returns.
        // The save also LEAVES A LINE: a save
        // that happened must be provable from a
        // diagnostics share.
        try { prefs(c).edit().putString(K_APPS,
            encodeAppMetas(apps.map { AppMeta(it.label,
                it.packageName, it.className,
                it.user.hashCode(), it.category,
                it.autoCategory, it.installedAt) }))
            .commit()
            DiagLog.log(c, snapshotSaveLine("apps",
                apps.size)) } catch (e: Throwable) { }
    }

    fun loadAppMetas(c: Context): List<AppMeta> = try {
        decodeAppMetas(prefs(c)
            .getString(K_APPS, "") ?: "")
    } catch (e: Throwable) { emptyList() }

    /** Seed entries from persisted metadata: real
     *  [AppEntry]s with no icon pixels (the heal pass
     *  replaces them wholesale; the disk icon cache
     *  makes that pass cheap). UserHandles are matched
     *  against the live profiles by hash, falling back
     *  to the current user. */
    fun loadSeedApps(c: Context): List<AppEntry> {
        val metas = loadAppMetas(c)
        if (metas.isEmpty()) return emptyList()
        val profiles = try {
            c.getSystemService(
                android.content.pm.LauncherApps::class.java)
                ?.profiles ?: emptyList()
        } catch (e: Throwable) { emptyList() }
        val mine = Process.myUserHandle()
        return metas.map { m ->
            val user = profiles.firstOrNull {
                it.hashCode() == m.userHash } ?: mine
            AppEntry(m.label, m.pkg, m.cls, user,
                m.category, null, m.installedAt, null,
                autoCategory = m.autoCategory)
        }
    }

    fun saveShelf(c: Context, packages: List<String>,
                  reason: String?) {
        try { prefs(c).edit().putString(K_SHELF,
            encodeShelf(ShelfSnapshot(packages, reason,
                System.currentTimeMillis()))).apply()
            DiagLog.log(c, snapshotSaveLine("shelf",
                packages.size))
        } catch (e: Throwable) { }
    }

    /** The persisted shelf resolved against a live
     *  app list: packages that no longer exist drop
     *  out, order preserved. */
    fun loadShelfApps(c: Context,
            apps: List<AppEntry>): List<AppEntry> {
        val snap = loadShelf(c) ?: return emptyList()
        return snap.packages.mapNotNull { pkg ->
            apps.firstOrNull { it.packageName == pkg } }
    }

    fun loadShelf(c: Context): ShelfSnapshot? = try {
        decodeShelf(prefs(c)
            .getString(K_SHELF, "") ?: "")
    } catch (e: Throwable) { null }

    fun saveFeed(c: Context, s: FeedSnapshot) {
        try { prefs(c).edit().putString(K_FEED,
            encodeFeed(s)).apply()
            DiagLog.log(c, snapshotSaveLine("feed",
                s.items.size))
        } catch (e: Throwable) { }
    }

    fun loadFeed(c: Context): FeedSnapshot? = try {
        decodeFeed(prefs(c)
            .getString(K_FEED, "") ?: "")
    } catch (e: Throwable) { null }

    fun saveCapsule(c: Context,
                    events: List<IslandEvent>) {
        // v220 (S2): commit(), like the apps
        // save — the capsule seed was the
        // first-birth trace's concrete example
        // of a write plausibly issued in a
        // dying process's final seconds (the
        // 14:43:18 refresh behind the 14:43:21
        // death) and lost unflushed.
        try { prefs(c).edit().putString(K_CAPSULE,
            encodeCapsule(events.take(24)
                .map { capsuleRecordOf(it) })).commit()
            DiagLog.log(c, snapshotSaveLine("capsule",
                events.take(24).size))
        } catch (e: Throwable) { }
    }

    fun loadCapsule(c: Context): List<CapsuleRecord> =
        try { decodeCapsule(prefs(c)
            .getString(K_CAPSULE, "") ?: "")
        } catch (e: Throwable) { emptyList() }
}

/** v220 (S2): the snapshot SAVE line — component
 *  and count only, never content (§8). Every
 *  DerivedHomeStore save leaves one, so a save
 *  that happened is provable from a diagnostics
 *  share (in v219 a lost apply() flush left no
 *  trace and could not even be missed). */
fun snapshotSaveLine(component: String,
                     count: Int): String =
    "snapshot-save what=" + component +
    " n=" + count

/** v220 (S2): the SEED-SIZE line — logged at the
 *  LauncherRoot seed read with the size of the
 *  persisted app snapshot it seeded from (0 =
 *  nothing persisted). The v219 seed read was
 *  SILENT: the first-birth trace had to infer
 *  the snapshot's absence from witnesses around
 *  it. It never is again. Count only (§8). */
fun snapshotSeedLine(count: Int): String =
    "snapshot-seed n=" + count

/** v219 (L6): home-create timing marks, shared between
 *  MainActivity.onCreate (writer) and the LauncherRoot
 *  first-populated witness (reader). */
object HomeCreateMark {
    @Volatile var startMs: Long = 0L
    @Volatile var firstAppsLogged: Boolean = false
}
