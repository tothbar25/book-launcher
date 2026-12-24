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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * v55 settings rework (Barney): nested submenus instead of
 * long one-page scrolls. One topic per screen:
 *
 * Appearance
 *   Theme / Icons / Notification dots / Wallpaper
 * Home screen
 *   Layout & pages / Clock & glance / Dock
 * App Library
 *   Hidden apps / Categories & sorting
 * Discover
 *   Left page / Countries & sources / Interests & feed source
 * Live Capsule
 *   Pop-ups / Over other apps / Access & test
 * Gestures & haptics
 *   Gestures / Haptic feedback
 * Search & assistant
 *   Boo(k) Search / AI assistant
 * Privacy & learning
 *   Wipe my data / Intent Engine (suggestions,
 *   sync and your data) / Learning & interests /
 *   Locked apps
 * About & access
 *   Default home app / Permissions & access /
 *   Support Boo(k) / Setup wizard / Version
 *
 * Deep links use "top/leaf" paths (e.g. "home/clock");
 * legacy single-section ids still resolve.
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
        "Layout, clock, dock",
        "home layout book grid pages labels clock weather glance dock pinned smart fill recents",
        listOf(
            SettingsLeaf("layout", "layout", "Layout & pages",
                "Book style, grid, labels",
                "book layout grid columns rows pages labels divider"),
            SettingsLeaf("dock", "dock", "Dock",
                "Position, apps, taskbar",
                "dock side left right bottom pinned smart fill recents size"),
            SettingsLeaf("clock", "alarm", "Clock & glance",
                "Clock style, weather, at a glance",
                "clock weather glance calendar battery alarm"))),
    SettingsTop("appearance", "appearance", "Appearance",
        "Theme, icons, dots, wallpaper",
        "colour color scheme theme frosted glass material you dark light icons icon pack dots badge wallpaper background",
        listOf(
            SettingsLeaf("theme", "appearance", "Theme",
                "Colour scheme, Material You, darkness",
                "colour color scheme theme frosted glass material you palette dark light element darkness"),
            SettingsLeaf("wallpaper", "wallpaper", "Wallpaper",
                "Picker, photos, gradients",
                "wallpaper background photo gradient lock screen"),
            SettingsLeaf("icons", "apps", "Icons",
                "Style, scope, icon pack",
                "icons material you themed icon pack scope home pages whole launcher"),
            SettingsLeaf("dots", "sparkle", "Notification dots",
                "Badge style on icons",
                "notification dots badge number colour silent"),
            SettingsLeaf("language", "search", "Language",
                "System or custom language",
                "language locale translate magyar deutsch francais espanol arabic rtl"))),
    SettingsTop("library", "apps", "App Library",
        "Hidden apps, categories, sorting",
        "app library categories sort custom hidden hide apps pin fingerprint",
        listOf(
            SettingsLeaf("sorting", "arrange", "Categories & sorting",
                "Custom categories, order",
                "categories sort sorting custom alphabetical recent most used"),
            SettingsLeaf("hidden", "eyeOff", "Hidden apps",
                "Vault, PIN, fingerprint",
                "hidden hide apps vault pin fingerprint biometric lock"))),
    SettingsTop("discover", "news", "Discover",
        "Left page, sources, interests",
        "discover news entertainment reddit youtube sources countries interests feed",
        listOf(
            SettingsLeaf("left", "news", "Left page",
                "News, Entertainment, mix",
                "left page news entertainment reddit youtube subreddits channels combined mix"),
            SettingsLeaf("sources", "news", "Countries & sources",
                "Countries and news sources",
                "countries news sources bbc sky feed"),
            SettingsLeaf("interests", "sparkle", "Interests & feed source",
                "Personalisation and source",
                "interests personalisation learning feed source google discover"))),
    SettingsTop("island", "island", "Live Capsule",
        "Pop-ups, overlay, access",
        "live capsule island notification pop-up overlay test access silent",
        listOf(
            SettingsLeaf("behaviour", "island", "Pop-ups",
                "On/off and auto-extend",
                "live capsule pop-ups auto extend minimise dismiss"),
            SettingsLeaf("access", "check", "Access & test",
                "Notification access, test",
                "notification access test permission connected"),
            SettingsLeaf("overlay", "island", "Over other apps",
                "Floating capsule permission",
                "overlay other apps display over permission floating"))),
    SettingsTop("search", "search", "Search & assistant",
        "Boo(k) Search and AI assistant",
        "search finder google contacts files good lock ai assistant gemini",
        listOf(
            SettingsLeaf("search", "search", "Boo(k) Search",
                "Contacts, files, Good Lock",
                "search contacts files good lock shortcut google"),
            SettingsLeaf("assistant", "ai", "AI assistant",
                "Gemini and other assistants",
                "ai assistant gemini chatgpt copilot bixby overlay"))),
    SettingsTop("gestures", "gesture", "Gestures & haptics",
        "Swipes, double tap, feedback",
        "gestures swipe double tap page edit pinch lock haptics vibration",
        listOf(
            SettingsLeaf("gestures", "gesture", "Gestures",
                "Page edit, swipes, double tap",
                "gesture swipe down up double tap lock pinch long press page edit notifications quick settings gesture statistics stats blocked failing"),
            SettingsLeaf("haptics", "sparkle", "Haptic feedback",
                "Ticks and intensity",
                "haptic feedback vibration intensity ticks"))),
    // v156 (HQ taxonomy): sync and your data belong
    // to the Intent Engine menu — one page, sections
    // for suggestions, Sync and Your data, no
    // duplicate leaves. Wipe my data sits first
    // (Barney: let users know, never buried).
    SettingsTop("privacy", "lock", "Privacy & learning",
        "Wipe, Intent Engine, learning",
        "privacy learning interests personalisation data permissions tracking wipe delete forget sync devices",
        listOf(
            SettingsLeaf("wipe", "lock", "Wipe my data",
                "Forget or wipe everywhere",
                "wipe my data delete everything forget me erase remove learned synced passwords start again"),
            SettingsLeaf("intent", "ai", "Intent Engine",
                "Suggestions, sync and your data",
                "intent engine suggestions reasons habits context pause reset forget analytics sync devices browser locker vault pairing qr import export transfer your devices add device what syncs data types sync now last sync your data privacy account ads backup restore drive onedrive settings file"),
            SettingsLeaf("learning", "sparkle", "Learning & interests",
                "What Boo(k) learns from",
                "learning interests personalisation usage notifications search installed calendar location"),
            SettingsLeaf("locked", "lock", "Locked apps",
                "PIN / fingerprint to open",
                "lock apps pin fingerprint biometric protect"))),
    SettingsTop("about", "about", "About & access",
        "Default home, permissions, wizard",
        "about default home permissions access setup wizard version",
        listOf(
            SettingsLeaf("default", "about", "Default home app",
                "Home role",
                "default home app role launcher"),
            SettingsLeaf("access", "check", "Permissions & access",
                "Usage and notification access",
                "permissions usage access notification access recents"),
            SettingsLeaf("wizard", "refresh", "Setup wizard",
                "Re-run first-start setup",
                "setup wizard first start rerun"),
            SettingsLeaf("tutorial", "sparkle", "Tutorial",
                "Learn Boo(k) features",
                "tutorial learn help guide features how to"),
            SettingsLeaf("changelog", "sparkle", "Changelog",
                "What's new in each version",
                "changelog whats new version update history"),
            SettingsLeaf("support", "star", "Support Boo(k)",
                "Voluntary tip via Google Play",
                "coffee support donate tip buy dev google play payment"),
            SettingsLeaf("version", "about", "Version",
                "About Boo(k) Launcher",
                "version about launcher"))))

fun settingsTop(id: String?): SettingsTop? =
    settingsTree.firstOrNull { it.id == id }
fun settingsLeaf(top: String?, leaf: String?): SettingsLeaf? =
    settingsTop(top)?.leaves?.firstOrNull { it.id == leaf }

/** Resolve a deep-link request to (top, leaf?). Legacy
 *  single ids from before the rework still land correctly. */
fun resolveSettingsPath(request: String?): Pair<String?, String?> {
    if (request.isNullOrBlank() || request == "root")
        return null to null
    if ('/' in request) {
        val top = request.substringBefore('/')
        val leaf = request.substringAfter('/')
        // v156 pointers: Sync and Your data moved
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
        "coffee", "support" -> "about" to "support"
        "about" -> "about" to null
        else -> if (settingsTop(request) != null)
            request to null else null to null
    }
}

/** Short submenu list for one top category. */
@Composable
fun SettingsSubmenuList(top: SettingsTop, onPick: (String) -> Unit) {
    val theme = LocalDuoTheme.current
    Surface(shape = RoundedCornerShape(24.dp), color = theme.chipBg,
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            .border(1.dp, theme.border, RoundedCornerShape(24.dp))
            .frostedGlass(theme, 24f)) {
        Column {
            top.leaves.forEachIndexed { idx, leaf ->
                if (idx > 0) Box(Modifier.fillMaxWidth()
                    .padding(start = 68.dp).height(1.dp)
                    .background(theme.border))
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .clickable { onPick(leaf.id) }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .a11yMergedButton(a11yJoinDescription(
                            listOf(tr(leaf.title),
                                tr(leaf.subtitle)))) {
                            onPick(leaf.id) }) {
                    Surface(shape = CircleShape,
                        color = settingsCategoryColour(top.id),
                        modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            DuoGlyph(leaf.glyph, Color.White, 21.dp)
                        }
                    }
                    Spacer(Modifier.size(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr(leaf.title), color = theme.onSheet,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold)
                        Text(tr(leaf.subtitle),
                            color = theme.onSheet.copy(alpha = .65f),
                            fontSize = 13.sp)
                    }
                    DuoGlyph("chevron",
                        theme.onSheet.copy(alpha = .45f), 19.dp)
                }
            }
        }
    }
}

/** Settings search: exact leaf results across the tree. */
@Composable
fun SettingsSearchResults(query: String,
                          onPick: (String, String) -> Unit) {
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
    if (matches.isEmpty()) {
        Column(Modifier.fillMaxWidth().padding(vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            DuoGlyph("search", theme.onSheet.copy(alpha = .45f), 34.dp)
            Spacer(Modifier.height(10.dp))
            Text(tr("No settings match") + " \u201c${query.trim()}\u201d",
                color = theme.onSheet.copy(alpha = .7f), fontSize = 15.sp)
        }
        return
    }
    Surface(shape = RoundedCornerShape(24.dp), color = theme.chipBg,
        modifier = Modifier.fillMaxWidth()
            .border(1.dp, theme.border, RoundedCornerShape(24.dp))
            .frostedGlass(theme, 24f)) {
        Column {
            matches.forEachIndexed { idx, (top, leaf) ->
                if (idx > 0) Box(Modifier.fillMaxWidth()
                    .padding(start = 68.dp).height(1.dp)
                    .background(theme.border))
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .clickable { onPick(top.id, leaf.id) }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                        .a11yMergedButton(a11yJoinDescription(
                            listOf(tr(leaf.title),
                                tr(top.title) + " \u203a " +
                                    tr(leaf.subtitle)))) {
                            onPick(top.id, leaf.id) }) {
                    Surface(shape = CircleShape,
                        color = settingsCategoryColour(top.id),
                        modifier = Modifier.size(40.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            DuoGlyph(leaf.glyph, Color.White, 21.dp)
                        }
                    }
                    Spacer(Modifier.size(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr(leaf.title), color = theme.onSheet,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold)
                        Text(tr(top.title) + " \u203a " + tr(leaf.subtitle),
                            color = theme.onSheet.copy(alpha = .65f),
                            fontSize = 13.sp)
                    }
                    DuoGlyph("chevron",
                        theme.onSheet.copy(alpha = .45f), 19.dp)
                }
            }
        }
    }
}
