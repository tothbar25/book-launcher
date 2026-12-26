package com.walhsys.foldduo

/**
 * v215 (Addendum S) — shared search-provider default,
 * adopting the Browser v0.9.43 landed definition
 * VERBATIM (Barney, 26 Dec 16:59): "Can the browser
 * copy the chosen search provider from the launcher
 * if it's already existent or the other way around?
 * But not sticking the user to that just as a
 * default."
 *
 * The rule, pure and testable:
 *  - A sibling Boo(k) app's published provider fills
 *    this app's choice ONLY when this app has no
 *    explicit choice of its own. It is a default,
 *    never a lock: an explicit pick in this app is
 *    never overwritten by a sibling's, and picking
 *    locally afterwards sticks (and is itself
 *    published for siblings to adopt the same way).
 *  - Only ids in this app's own provider list are
 *    adoptable. Anything unknown is IGNORED — not
 *    errored, and not coerced through the
 *    unknown->default mapping (an unknown id is not
 *    evidence the sibling chose our default).
 *  - Adopting the provider already in use is a no-op
 *    (no state churn, no provenance rewrite).
 *
 * Own-fleet sync (the user's other devices running
 * THIS app) is a different channel: a synced choice
 * there is the user's own deliberate choice and
 * applies as explicit — this policy governs the
 * SIBLING channel (same-device auto-app packages)
 * only. The Launcher's sibling channel is the
 * auto-app package (SyncLauncher.consumeSyncFromApp);
 * the record is category "browser.settings", id
 * "portable-settings", field "searchProviderId" —
 * the exact shared key the Browser section reads.
 */

/** The provider id to adopt from a sibling's
 *  published settings, or null to keep the current
 *  one. [incomingRaw] is the sibling's raw field
 *  value, unvalidated. */
fun adoptProvider(currentId: String,
                  userSet: Boolean,
                  incomingRaw: String?,
                  knownIds: Set<String>): String? {
    if (userSet) return null
    val incoming = incomingRaw?.trim()
        ?.takeIf { it.isNotEmpty() } ?: return null
    if (incoming !in knownIds) return null
    if (incoming == currentId) return null
    return incoming
}

/** Display name for a sibling package, for the
 *  Settings provenance line. Unknown siblings are
 *  still Boo(k) family (only pinned-cert apps can
 *  join), so the fallback is honest and generic. */
fun siblingAppDisplayName(packageName: String): String =
    when (packageName) {
        "com.walhsys.foldduo" -> "Boo(k) Launcher"
        "com.walhsys.intentlocker" -> "Intent Vault"
        "com.walhsys.bookbrowser" -> "Boo(k) Browser"
        else -> "another Boo(k) app"
    }

/** The one plain line Settings > Search shows about
 *  where the current default came from. Empty when
 *  the choice is the app's own (nothing to explain). */
fun providerProvenanceLine(adoptedFrom: String,
                           providerName: String): String =
    if (adoptedFrom.isBlank()) ""
    else "Default from $adoptedFrom — change it " +
        "here anytime and your choice sticks."
