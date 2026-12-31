package com.walhsys.foldduo

import android.content.Context
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.UserHandle

/** v237 (S-SHORTCUTS): app shortcuts,
 *  handled GENERICALLY. Any app's
 *  published shortcuts — dynamic, manifest
 *  or pinned, read through the platform
 *  LauncherApps API, nothing app-specific
 *  anywhere in this file — surface as
 *  rows at the top of the app's long-press
 *  menu (AppMenu) and launch from there.
 *
 *  The shape is a pure menu model plus a
 *  thin platform adapter, so the path the
 *  commission gates on (shortcut list →
 *  menu rows → launch request) executes
 *  in JVM tests against fixture entries:
 *
 *  - [AppShortcutEntry] is the pure form
 *    of one published shortcut. The user
 *    key is the tree's own per-user
 *    discriminator (UserHandle.hashCode(),
 *    as in Apps.kt's inventory keys): a
 *    package's personal-profile and
 *    work-profile shortcuts are keyed
 *    apart and never flattened together.
 *  - [appShortcutMenuRows] decides which
 *    entries become menu rows: enabled
 *    only (a disabled shortcut's row could
 *    only ever be a dead row), in the
 *    publisher's rank order with a
 *    deterministic label/id tie-break,
 *    capped at the menu's settled four.
 *  - [shortcutLaunchRequest] is what a
 *    row tap carries: package, shortcut
 *    id and user key — the launch is
 *    resolved against exactly that triple.
 *
 *  The adapter ([queryAppShortcuts],
 *  [shortcutEntryOf], [launchShortcutInfo])
 *  is the only Android-bound part. A
 *  launch the platform refuses returns
 *  false and the menu says so (a toast,
 *  the family's way — the pop-up row does
 *  the same); pre-v237 the exception was
 *  swallowed and the row simply died. */
data class AppShortcutEntry(
    val packageName: String,
    val id: String,
    val userKey: Int,
    val shortLabel: String,
    val longLabel: String?,
    val rank: Int,
    val dynamic: Boolean,
    val pinned: Boolean,
    val manifest: Boolean,
    val enabled: Boolean)

/** The long-press menu's shortcut cap —
 *  the settled shape (four rows above the
 *  management rows). */
const val APP_SHORTCUT_MENU_CAP = 4

/** The rows the menu shows for one app
 *  instance (one package under one user):
 *  enabled shortcuts only, publisher rank
 *  first, label then id as the
 *  deterministic tie-break, capped at
 *  [APP_SHORTCUT_MENU_CAP]. Pure. */
fun appShortcutMenuRows(
        shortcuts: List<AppShortcutEntry>):
        List<AppShortcutEntry> =
    shortcuts.filter { it.enabled }
        .sortedWith(compareBy<AppShortcutEntry> {
            it.rank }
            .thenBy { it.shortLabel.lowercase() }
            .thenBy { it.id })
        .take(APP_SHORTCUT_MENU_CAP)

/** What a shortcut row's tap launches:
 *  the (package, id, user) triple, so a
 *  work-profile row can never resolve to
 *  the personal profile's shortcut of the
 *  same id. Pure. */
data class ShortcutLaunchRequest(
    val packageName: String,
    val shortcutId: String,
    val userKey: Int)

fun shortcutLaunchRequest(
        entry: AppShortcutEntry):
        ShortcutLaunchRequest =
    ShortcutLaunchRequest(entry.packageName,
        entry.id, entry.userKey)

/** The grouping key for one app instance's
 *  shortcuts: package + user. Two profiles
 *  of one package key apart. Pure. */
fun appShortcutGroupKey(packageName: String,
                        userKey: Int): String =
    "$packageName/$userKey"

// ---- platform adapter (Android-bound) ----

/** ShortcutInfo → the pure entry. The
 *  label falls back to the id, as the
 *  pre-v237 rows did. */
fun shortcutEntryOf(info: ShortcutInfo):
        AppShortcutEntry = AppShortcutEntry(
    packageName = info.`package`,
    id = info.id,
    userKey = info.userHandle.hashCode(),
    shortLabel = info.shortLabel?.toString()
        ?: info.id,
    longLabel = info.longLabel?.toString(),
    rank = info.rank,
    dynamic = info.isDynamic,
    pinned = info.isPinned,
    manifest = info.isDeclaredInManifest,
    enabled = info.isEnabled)

/** Read one app instance's published
 *  shortcuts through the platform API —
 *  dynamic, manifest and pinned in one
 *  query, for exactly this user. Only a
 *  default launcher may query (the host
 *  permission); every failure reads as
 *  "no shortcuts", as before. */
fun queryAppShortcuts(context: Context,
                      packageName: String,
                      user: UserHandle):
        List<ShortcutInfo> = try {
    val la = context.getSystemService(
        LauncherApps::class.java)
    if (la == null ||
        !la.hasShortcutHostPermission())
        emptyList()
    else la.getShortcuts(
        LauncherApps.ShortcutQuery()
            .setPackage(packageName)
            .setQueryFlags(
                LauncherApps.ShortcutQuery
                    .FLAG_MATCH_DYNAMIC or
                LauncherApps.ShortcutQuery
                    .FLAG_MATCH_MANIFEST or
                LauncherApps.ShortcutQuery
                    .FLAG_MATCH_PINNED),
        user) ?: emptyList()
} catch (e: Exception) { emptyList() }

/** Launch one shortcut. True when the
 *  platform accepted it; false when it
 *  refused (disabled since the query, the
 *  app gone, the profile locked…) — the
 *  caller surfaces the failure instead of
 *  swallowing it. The ShortcutInfo carries
 *  its own user handle, so the launch
 *  lands in the profile the row came
 *  from. */
fun launchShortcutInfo(context: Context,
                       info: ShortcutInfo):
        Boolean = try {
    val la = context.getSystemService(
        LauncherApps::class.java)
        ?: return false
    la.startShortcut(info, null, null)
    true
} catch (e: Exception) { false }
