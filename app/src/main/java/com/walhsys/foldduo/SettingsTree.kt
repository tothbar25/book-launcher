package com.walhsys.foldduo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Settings tree (v195, menu-IA blueprint): nested
 * submenus, one topic per screen. Every category and
 * leaf carries an icon and ONE plain sentence saying
 * what lives there; keyword lists are a hidden search
 * field, never the displayed subtitle.
 *
 * Home screen · Appearance · App Library · Discover ·
 * Live Capsule · Search & assistant · Gestures &
 * haptics · Privacy & learning · About & access.
 *
 * Privacy & learning › Intent Engine is itself a menu
 * of five children in canonical order (blueprint
 * Part 4): For now & learning / Intent Network /
 * Intent Profile / Your data / Privacy & wipe — see
 * [intentEngineChildren]. Wipe my data also keeps
 * its own first leaf under Privacy & learning.
 *
 * Deep links use "top/leaf" paths (e.g. "home/clock");
 * legacy single-section ids still resolve, and the
 * old privacy/sync and privacy/data pointers land on
 * the Intent Engine menu (their pages live on as its
 * Intent Network / Your data children — see
 * [intentPageForRequest]).
 */
data class SettingsLeaf(
    val id: String, val glyph: String, val title: String,
    val subtitle: String, val keywords: String)
data class SettingsTop(
    val id: String, val glyph: String, val title: String,
    val subtitle: String, val keywords: String,
    val leaves: List<SettingsLeaf>)

val settingsTree: List<SettingsTop> = listOf(
    SettingsTop("home", "layout", "Home screen",
        "How your home pages, clock and dock are set up.",
        "home layout book grid pages labels clock weather glance dock pinned smart fill recents",
        listOf(
            SettingsLeaf("layout", "layout", "Layout & pages",
                "Book style, grid size and app labels.",
                "book layout grid columns rows pages labels divider"),
            SettingsLeaf("dock", "dock", "Dock",
                "Where the dock sits, its apps and the taskbar.",
                "dock side left right bottom pinned smart fill recents size"),
            SettingsLeaf("clock", "alarm", "Clock & glance",
                "Clock style, weather and at-a-glance info.",
                "clock weather glance calendar battery alarm"))),
    SettingsTop("appearance", "appearance", "Appearance",
        "Theme, icons, dots and wallpaper — how Boo(k) looks.",
        "colour color scheme theme frosted glass material you dark light icons icon pack dots badge wallpaper background",
        listOf(
            SettingsLeaf("theme", "appearance", "Theme",
                "Colour scheme, Material You and element darkness.",
                "colour color scheme theme frosted glass material you palette dark light element darkness"),
            SettingsLeaf("wallpaper", "wallpaper", "Wallpaper",
                "Pick a photo or gradient for your pages.",
                "wallpaper background photo gradient lock screen"),
            SettingsLeaf("icons", "apps", "Icons",
                "Icon style, icon packs and where they apply.",
                "icons material you themed icon pack scope home pages whole launcher"),
            SettingsLeaf("dots", "sparkle", "Notification dots",
                "How notification badges appear on icons.",
                "notification dots badge number colour silent"),
            SettingsLeaf("language", "search", "Language",
                "Use the system language or pick another.",
                "language locale translate magyar deutsch francais espanol arabic rtl"))),
    SettingsTop("library", "apps", "App Library",
        "Your apps on the right page: categories, sorting and hidden apps.",
        "app library categories sort custom hidden hide apps pin fingerprint",
        listOf(
            SettingsLeaf("sorting", "arrange", "Categories & sorting",
                "Your categories, their order and app sorting.",
                "categories sort sorting custom alphabetical recent most used"),
            SettingsLeaf("hidden", "eyeOff", "Hidden apps",
                "Apps kept out of sight, behind your Boo(k) PIN.",
                "hidden hide apps vault pin fingerprint biometric lock"))),
    SettingsTop("discover", "news", "Discover",
        "The left page: news, entertainment and what it learns from.",
        "discover news entertainment reddit youtube sources countries interests feed",
        listOf(
            SettingsLeaf("left", "news", "Left page",
                "What the left page shows: News, Entertainment or both.",
                "left page news entertainment reddit youtube subreddits channels combined mix"),
            SettingsLeaf("sources", "news", "Countries & sources",
                "Countries and the news sources the feed uses.",
                "countries news sources bbc sky feed"),
            SettingsLeaf("interests", "sparkle", "Interests & feed source",
                "What Discover learns from, and the feed source.",
                "interests personalisation learning feed source google discover"))),
    SettingsTop("island", "island", "Live Capsule",
        "The pop-up capsule: when it appears and what it may show.",
        "live capsule island notification pop-up overlay test access silent",
        listOf(
            SettingsLeaf("behaviour", "island", "Pop-ups",
                "When pop-ups appear, extend and tuck away.",
                "live capsule pop-ups auto extend minimise dismiss"),
            SettingsLeaf("placecards", "island", "Place cards",
                "A card appears when you're at its place",
                "place cards loyalty wallet tesco location till shop saved places capsule"),
            SettingsLeaf("access", "check", "Access & test",
                "Notification access and a capsule test.",
                "notification access test permission connected"),
            SettingsLeaf("overlay", "island", "Over other apps",
                "Let the capsule float over other apps.",
                "overlay other apps display over permission floating"))),
    SettingsTop("search", "search", "Search & assistant",
        "Finding apps, people and files, and your AI assistant.",
        "search finder google contacts files good lock ai assistant gemini",
        listOf(
            SettingsLeaf("search", "search", "Boo(k) Search",
                "What Boo(k) Search finds: contacts, files, shortcuts.",
                "search contacts files good lock shortcut google"),
            SettingsLeaf("assistant", "ai", "AI assistant",
                "Which AI assistant opens, and how.",
                "ai assistant gemini chatgpt copilot bixby overlay"))),
    SettingsTop("gestures", "gesture", "Gestures & haptics",
        "Swipes, double-tap and how taps feel.",
        "gestures swipe double tap page edit pinch lock haptics vibration",
        listOf(
            SettingsLeaf("gestures", "gesture", "Gestures",
                "Swipe actions, double-tap and page edit.",
                "gesture swipe down up double tap lock pinch long press page edit notifications quick settings gesture statistics stats blocked failing"),
            SettingsLeaf("haptics", "sparkle", "Haptic feedback",
                "Vibration ticks and their strength.",
                "haptic feedback vibration intensity ticks"))),
    // Privacy & learning: Wipe first (never buried),
    // then the Intent Engine menu, then the learning
    // jump leaf (learning's one home is Intent Engine
    // › For now & learning — blueprint L3), then
    // Locked apps.
    SettingsTop("privacy", "lock", "Privacy & learning",
        "Wipe your data, the Intent Engine, learning and locked apps.",
        "privacy learning interests personalisation data permissions tracking wipe delete forget sync devices",
        listOf(
            SettingsLeaf("wipe", "lock", "Wipe my data",
                "Forget learning, wipe synced data, or wipe everything.",
                "wipe my data delete everything forget me erase remove learned synced passwords start again"),
            SettingsLeaf("intent", "ai", "Intent Engine",
                "For now & learning, Intent Network, profile, your data and wipe.",
                "intent engine suggestions reasons habits context pause reset forget analytics sync devices browser locker vault pairing qr import export transfer your devices add device what syncs data types sync now last sync your data privacy account ads backup restore drive onedrive settings file"),
            SettingsLeaf("learning", "sparkle", "Learning & interests",
                "Now inside Intent Engine › For now & learning.",
                "learning interests personalisation usage notifications search installed calendar location"),
            SettingsLeaf("locked", "lock", "Locked apps",
                "Apps that ask for your PIN or fingerprint to open.",
                "lock apps pin fingerprint biometric protect"))),
    SettingsTop("about", "about", "About & access",
        "Default home app, permissions, Support Boo(k) and version.",
        "about default home permissions access setup wizard version",
        listOf(
            SettingsLeaf("default", "about", "Default home app",
                "Make Boo(k) the home app Android opens.",
                "default home app role launcher"),
            SettingsLeaf("access", "check", "Permissions & access",
                "Usage access and notification access.",
                "permissions usage access notification access recents"),
            SettingsLeaf("battery", "check", "Battery exemption",
                "Stop Android's battery saver from stopping Boo(k) in the background.",
                "battery exemption optimisation doze background reload unrestricted"),
            SettingsLeaf("wizard", "refresh", "Setup wizard",
                "Run the short first-start setup again.",
                "setup wizard first start rerun"),
            SettingsLeaf("tutorial", "sparkle", "Tutorial",
                "A guided tour of Boo(k) features.",
                "tutorial learn help guide features how to"),
            SettingsLeaf("changelog", "sparkle", "Changelog",
                "What changed in each version.",
                "changelog whats new version update history"),
            SettingsLeaf("support", "star", "Support Boo(k)",
                "Voluntary tips via Google Play — every feature stays free.",
                "support donate tip buy dev google play payment"),
            SettingsLeaf("moreapps", "apps", "More Boo(k) apps",
                "The rest of the family — open installed ones, get the others on Google Play.",
                "more book apps family siblings browser vault keyboard wallet messenger ecosystem"),
            SettingsLeaf("version", "about", "Version",
                "Which version of Boo(k) this is.",
                "version about launcher"),
            SettingsLeaf("diagnostics", "about", "Share diagnostics",
                "Share the diagnostics log recorded on this phone.",
                "diagnostics share log capsule window geometry"))))

fun settingsTop(id: String?): SettingsTop? =
    settingsTree.firstOrNull { it.id == id }
fun settingsLeaf(top: String?, leaf: String?): SettingsLeaf? =
    settingsTop(top)?.leaves?.firstOrNull { it.id == leaf }

/** The five Intent Engine children, canonical order
 *  (blueprint Part 4.2): id, glyph, title, subtitle.
 *  Rendered by the Intent Engine leaf in
 *  MainActivity's SettingsScreen. */
data class IntentChild(
    val id: String, val glyph: String, val title: String,
    val subtitle: String)

val intentEngineChildren: List<IntentChild> = listOf(
    IntentChild("learning", "sparkle", "For now & learning",
        "What For now is, learning strength, what Intent knows."),
    IntentChild("network", "ai", "Intent Network",
        "Status, your devices, what the network shares, backup."),
    IntentChild("profile", "about", "Intent Profile",
        "Your name and addresses for form autofill, from Intent Vault."),
    IntentChild("data", "check", "Your data",
        "Changed from default, export and undo snapshots."),
    IntentChild("wipe", "lock", "Privacy & wipe",
        "Security, and wiping your data."))

fun intentChild(id: String?): IntentChild? =
    intentEngineChildren.firstOrNull { it.id == id }

/** v227 (S-BACKFIX — settings back-nav audit
 *  2026-12-28): the stage-level back transitions,
 *  extracted pure so the exact paths are
 *  JVM-testable (the audit could only static-trace
 *  them while they lived as inline lambdas). The
 *  composable handlers delegate to these.
 *
 *  The wipe flow's stages: Android Back at "auth"
 *  or "confirm" steps back to "pick" — the same
 *  landing as the flow's own Cancel buttons —
 *  instead of abandoning the whole leaf. At
 *  "pick" and at the terminal "done", Back is
 *  not the wipe flow's to take. */
fun wipeBackStepsToPick(stage: String): Boolean =
    stage == "auth" || stage == "confirm"

fun wipeStageAfterBack(stage: String): String =
    if (wipeBackStepsToPick(stage)) "pick" else stage

/** v227 (S-BACKFIX): the Settings ladder's
 *  section-level step. Single-pane only — in
 *  TWO-PANE the settings home list is co-visible
 *  beside the section, so there is no hidden
 *  level to step back to and Back falls through
 *  to the root exit. That is DELIBERATE,
 *  ruled conformant by design (HQ, 28 Dec
 *  20:08) — do not "fix" it into a step. */
fun sectionBackSteps(section: String?, sub: String?,
        twoPane: Boolean): Boolean =
    sub == null && section != null && !twoPane

/** v227 (S-BACKFIX): Hidden apps PIN setup is a
 *  sub-state of its screen: Back closes the
 *  PIN-setup state first ("closePinSetup"); only
 *  with it closed does Back leave the screen
 *  ("exitScreen") — the same one-line pattern as
 *  the wipe stages, per the audit's same-class
 *  ruling. */
fun hiddenAppsBackTarget(settingPin: Boolean): String =
    if (settingPin) "closePinSetup" else "exitScreen"

/** Which Intent Engine child a settings request names,
 *  if any. The old Sync / Your data pages live on as
 *  the network / data children. */
fun intentPageForRequest(request: String?): String? =
    when (request) {
        "privacy/sync", "sync" -> "network"
        "privacy/data", "data" -> "data"
        else -> null
    }

/** Resolve a deep-link request to (top, leaf?). Legacy
 *  single ids from before the rework still land correctly. */
fun resolveSettingsPath(request: String?): Pair<String?, String?> {
    if (request.isNullOrBlank() || request == "root")
        return null to null
    if ('/' in request) {
        val top = request.substringBefore('/')
        val leaf = request.substringAfter('/')
        // v156 pointers, kept: Sync and Your data moved
        // into the Intent Engine page.
        if (top == "privacy" && leaf in
                listOf("sync", "data"))
            return "privacy" to "intent"
        return if (settingsLeaf(top, leaf) != null)
            top to leaf
        else if (settingsTop(top) != null) top to null
        else null to null
    }
    return when (request) {
        "appearance" -> "appearance" to null
        "layout" -> "home" to "layout"
        "dock" -> "home" to "dock"
        "clock" -> "home" to "clock"
        "gestures" -> "gestures" to null
        "discover" -> "discover" to null
        "island" -> "island" to null
        "search" -> "search" to "search"
        "hidden" -> "library" to "hidden"
        "ai" -> "search" to "assistant"
        "wallpaper" -> "appearance" to "wallpaper"
        "language" -> "appearance" to "language"
        "privacy" -> "privacy" to null
        "intent" -> "privacy" to "intent"
        "sync", "data" -> "privacy" to "intent"
        "wipe" -> "privacy" to "wipe"
        "locked" -> "privacy" to "locked"
        "support" -> "about" to "support"
        "moreapps", "family" -> "about" to "moreapps"
        "diagnostics" -> "about" to "diagnostics"
        "about" -> "about" to null
        else -> if (settingsTop(request) != null)
            request to null else null to null
    }
}

/** Control-level search index (blueprint L6): every
 *  entry names one real control and the leaf it lives
 *  on. Settings search matches the label and keywords,
 *  shows "Category › Leaf" and lands on the leaf. */
data class SettingsControl(
    val top: String, val leaf: String, val label: String,
    val keywords: String)

val settingsControlIndex: List<SettingsControl> = listOf(
    // Home screen
    SettingsControl("home", "layout", "Grid size",
        "grid columns rows cells layout"),
    SettingsControl("home", "layout", "Book centre divider",
        "book divider spine hinge fold"),
    SettingsControl("home", "layout", "Show app labels",
        "labels names text under icons"),
    SettingsControl("home", "dock", "Dock position",
        "dock side left right bottom position"),
    SettingsControl("home", "dock", "Smart fill",
        "dock smart fill suggestions recents"),
    SettingsControl("home", "dock", "Reset dock",
        "reset dock restore default pinned"),
    SettingsControl("home", "dock", "Taskbar handle",
        "taskbar handle edge summon over other apps"),
    SettingsControl("home", "clock", "Home clock",
        "clock time date first page"),
    SettingsControl("home", "clock", "Weather under the clock",
        "weather forecast location clock"),
    SettingsControl("home", "clock", "At a glance",
        "glance next event calendar battery alarm"),
    // Appearance
    SettingsControl("appearance", "theme", "Colour scheme",
        "colour color scheme palette theme"),
    SettingsControl("appearance", "theme", "Background tint",
        "background tint element darkness dark light"),
    SettingsControl("appearance", "theme", "Frosted glass",
        "frosted glass blur theme"),
    SettingsControl("appearance", "theme", "Material You",
        "material you dynamic colour wallpaper colours"),
    SettingsControl("appearance", "wallpaper", "Wallpaper",
        "wallpaper background photo gradient"),
    SettingsControl("appearance", "icons", "Icon pack",
        "icon pack style shape scope"),
    SettingsControl("appearance", "dots", "Notification dots",
        "dots badge number colour silent"),
    SettingsControl("appearance", "language", "Language",
        "language locale magyar hungarian"),
    // App Library
    SettingsControl("library", "sorting", "Category order",
        "categories order custom sort alphabetical recent most used"),
    SettingsControl("library", "hidden", "Hidden apps PIN",
        "hidden apps pin fingerprint vault boo(k) pin"),
    // Discover
    SettingsControl("discover", "left", "Left page",
        "left page news entertainment widgets off"),
    SettingsControl("discover", "sources", "News sources",
        "sources rss feeds countries bbc sky"),
    SettingsControl("discover", "interests", "Interests",
        "interests feed source google discover personalisation"),
    // Live Capsule
    SettingsControl("island", "behaviour", "Capsule auto-extend",
        "capsule auto extend pop-ups minimise"),
    SettingsControl("island", "access", "Notification access",
        "notification access capsule test connected"),
    SettingsControl("island", "overlay", "Display over other apps",
        "overlay display over other apps floating permission"),
    // Search & assistant
    SettingsControl("search", "search", "Search contacts and files",
        "search contacts files good lock shortcut"),
    SettingsControl("search", "assistant", "AI assistant",
        "ai assistant gemini bixby overlay"),
    // Gestures & haptics
    SettingsControl("gestures", "gestures", "Swipe down action",
        "swipe down notifications quick settings gesture"),
    SettingsControl("gestures", "gestures", "Double tap to lock",
        "double tap lock gesture"),
    SettingsControl("gestures", "haptics", "Haptic intensity",
        "haptic vibration intensity ticks"),
    // Privacy & learning — Intent Engine children
    SettingsControl("privacy", "intent", "Learning strength",
        "learning strength suggestion strength gentle balanced strong"),
    SettingsControl("privacy", "intent", "Pause learning",
        "pause learning resume intent engine"),
    SettingsControl("privacy", "intent", "Reset Intent Engine",
        "reset intent engine forget patterns"),
    SettingsControl("privacy", "intent", "Don't suggest",
        "don't suggest allow again not suggested"),
    SettingsControl("privacy", "intent", "Update now",
        "update now sync now intent network check"),
    SettingsControl("privacy", "intent", "Intent Network on this device",
        "intent network sync on this device master switch"),
    SettingsControl("privacy", "intent", "Check-words",
        "check-words pairing fingerprint words device"),
    SettingsControl("privacy", "intent", "Revoke a device",
        "revoke device stolen lost paired"),
    SettingsControl("privacy", "intent", "Intent Profile",
        "intent profile autofill name address phone email"),
    SettingsControl("privacy", "intent", "Changed from default",
        "changed from default settings differ reset"),
    SettingsControl("privacy", "intent", "Undo snapshots",
        "undo snapshots restore snapshot reset"),
    SettingsControl("privacy", "intent", "Export settings",
        "export settings backup file import"),
    SettingsControl("privacy", "intent", "Import settings",
        "import settings restore backup file"),
    SettingsControl("privacy", "wipe", "Wipe everything",
        "wipe everything type wipe start again"),
    SettingsControl("privacy", "wipe", "Forget what Intent learned",
        "forget learned wipe learning level 1"),
    SettingsControl("privacy", "locked", "Locked apps PIN",
        "locked apps pin fingerprint boo(k) pin"),
    // About & access
    SettingsControl("about", "default", "Default home app",
        "default home app role"),
    SettingsControl("about", "access", "Usage access",
        "usage access recents permission"),
    SettingsControl("about", "battery", "Battery exemption",
        "battery exemption optimisation doze background reload"),
    SettingsControl("about", "wizard", "Setup wizard",
        "setup wizard first start rerun"),
    SettingsControl("about", "support", "Support Boo(k)",
        "support tip donate google play"),
    SettingsControl("about", "moreapps", "More Boo(k) apps",
        "more book apps family siblings browser vault keyboard wallet messenger ecosystem"),
    SettingsControl("about", "version", "Version",
        "version about build"),
    SettingsControl("about", "diagnostics", "Share diagnostics",
        "diagnostics share log capsule window"))

/** Short submenu list for one top category. */
@Composable
fun SettingsSubmenuList(top: SettingsTop, onPick: (String) -> Unit) {
    val theme = LocalDuoTheme.current
    // v229 (drawing spec §9.1): card tier 20,
    // fill = sheetSolid, token group rhythm.
    Surface(shape = RoundedCornerShape(20.dp), color = theme.sheetSolid,
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
            .border(1.dp, theme.border, RoundedCornerShape(20.dp))
            .frostedGlass(theme, 20f)) {
        Column {
            top.leaves.forEachIndexed { idx, leaf ->
                if (idx > 0) Box(Modifier.fillMaxWidth()
                    .padding(start = 68.dp).height(1.dp)
                    .background(if (theme.glass) theme.border
                        else theme.onSheet.copy(alpha = .08f)))
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .clickable { onPick(leaf.id) }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .a11yMergedButton(a11yJoinDescription(
                            listOf(tr(leaf.title),
                                tr(leaf.subtitle)))) {
                            onPick(leaf.id) }) {
                    // v229 (§9.3): rounded-square
                    // well, category tint treatment.
                    Surface(shape = RoundedCornerShape(12.dp),
                        color = settingsCategoryWellFill(
                            settingsCategoryColour(top.id),
                            theme.sheetSolid, theme.isLight),
                        modifier = Modifier.size(40.dp)
                            .border(1.dp, theme.border,
                                RoundedCornerShape(12.dp))) {
                        Box(contentAlignment = Alignment.Center) {
                            DuoGlyph(leaf.glyph,
                                settingsCategoryWellGlyph(
                                    settingsCategoryColour(top.id),
                                    theme.isLight), 20.dp)
                        }
                    }
                    Spacer(Modifier.size(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr(leaf.title), color = theme.onSheet,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal)
                        Text(tr(leaf.subtitle),
                            color = theme.onSheet.copy(alpha = .65f),
                            fontSize = 13.sp)
                    }
                    DuoGlyph("chevron",
                        theme.onSheet.copy(alpha = .45f), 20.dp)
                }
            }
        }
    }
}

/** Settings search: leaf results plus control-level
 *  results (blueprint L6) across the tree. A control
 *  result shows "Category › Leaf" and lands on the
 *  leaf that owns the control. */
@Composable
fun SettingsSearchResults(query: String,
                          onPick: (String, String) -> Unit,
                          onBrowseAll: () -> Unit = {}) {
    val theme = LocalDuoTheme.current
    val q = query.trim().lowercase()
    val matches = settingsTree.flatMap { top ->
        top.leaves.filter { leaf ->
            leaf.title.lowercase().contains(q) ||
                tr(leaf.title).lowercase().contains(q) ||
                tr(top.title).lowercase().contains(q) ||
                leaf.subtitle.lowercase().contains(q) ||
                leaf.keywords.contains(q) ||
                top.title.lowercase().contains(q)
        }.map { top to it }
    }
    val controlMatches = settingsControlIndex.filter { c ->
        c.label.lowercase().contains(q) ||
            tr(c.label).lowercase().contains(q) ||
            c.keywords.contains(q)
    }
    if (matches.isEmpty() && controlMatches.isEmpty()) {
        Column(Modifier.fillMaxWidth().padding(vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            DuoGlyph("search", theme.onSheet.copy(alpha = .45f), 34.dp)
            Spacer(Modifier.height(10.dp))
            Text(tr("No settings match") + " \u201c${query.trim()}\u201d",
                color = theme.onSheet.copy(alpha = .7f), fontSize = 15.sp)
            TextButton(onClick = onBrowseAll) {
                Text(tr("Browse all settings"), color = theme.link,
                    fontSize = 14.sp)
            }
        }
        return
    }
    // v229 (drawing spec §9.1): card tier 20,
    // fill = sheetSolid.
    Surface(shape = RoundedCornerShape(20.dp), color = theme.sheetSolid,
        modifier = Modifier.fillMaxWidth()
            .border(1.dp, theme.border, RoundedCornerShape(20.dp))
            .frostedGlass(theme, 20f)) {
        Column {
            var rowIdx = 0
            matches.forEach { (top, leaf) ->
                if (rowIdx > 0) Box(Modifier.fillMaxWidth()
                    .padding(start = 68.dp).height(1.dp)
                    .background(if (theme.glass) theme.border
                        else theme.onSheet.copy(alpha = .08f)))
                rowIdx++
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .clickable { onPick(top.id, leaf.id) }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .a11yMergedButton(a11yJoinDescription(
                            listOf(tr(leaf.title),
                                tr(top.title) + " \u203a " +
                                    tr(leaf.subtitle)))) {
                            onPick(top.id, leaf.id) }) {
                    // v229 (§9.3): rounded-square
                    // well, category tint treatment.
                    Surface(shape = RoundedCornerShape(12.dp),
                        color = settingsCategoryWellFill(
                            settingsCategoryColour(top.id),
                            theme.sheetSolid, theme.isLight),
                        modifier = Modifier.size(40.dp)
                            .border(1.dp, theme.border,
                                RoundedCornerShape(12.dp))) {
                        Box(contentAlignment = Alignment.Center) {
                            DuoGlyph(leaf.glyph,
                                settingsCategoryWellGlyph(
                                    settingsCategoryColour(top.id),
                                    theme.isLight), 20.dp)
                        }
                    }
                    Spacer(Modifier.size(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr(leaf.title), color = theme.onSheet,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal)
                        Text(tr(top.title) + " \u203a " + tr(leaf.subtitle),
                            color = theme.onSheet.copy(alpha = .65f),
                            fontSize = 13.sp)
                    }
                    DuoGlyph("chevron",
                        theme.onSheet.copy(alpha = .45f), 20.dp)
                }
            }
            controlMatches.forEach { control ->
                val top = settingsTop(control.top) ?: return@forEach
                val leaf = settingsLeaf(control.top, control.leaf)
                    ?: return@forEach
                if (rowIdx > 0) Box(Modifier.fillMaxWidth()
                    .padding(start = 68.dp).height(1.dp)
                    .background(if (theme.glass) theme.border
                        else theme.onSheet.copy(alpha = .08f)))
                rowIdx++
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .clickable { onPick(control.top, control.leaf) }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .a11yMergedButton(a11yJoinDescription(
                            listOf(tr(control.label),
                                tr(top.title) + " \u203a " +
                                    tr(leaf.title)))) {
                            onPick(control.top, control.leaf) }) {
                    // v229 (§9.3): rounded-square
                    // well, category tint treatment.
                    Surface(shape = RoundedCornerShape(12.dp),
                        color = settingsCategoryWellFill(
                            settingsCategoryColour(control.top),
                            theme.sheetSolid, theme.isLight),
                        modifier = Modifier.size(40.dp)
                            .border(1.dp, theme.border,
                                RoundedCornerShape(12.dp))) {
                        Box(contentAlignment = Alignment.Center) {
                            DuoGlyph(leaf.glyph,
                                settingsCategoryWellGlyph(
                                    settingsCategoryColour(control.top),
                                    theme.isLight), 20.dp)
                        }
                    }
                    Spacer(Modifier.size(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr(control.label), color = theme.onSheet,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Normal)
                        Text(tr(top.title) + " \u203a " + tr(leaf.title),
                            color = theme.onSheet.copy(alpha = .65f),
                            fontSize = 13.sp)
                    }
                    DuoGlyph("chevron",
                        theme.onSheet.copy(alpha = .45f), 20.dp)
                }
            }
        }
    }
}
