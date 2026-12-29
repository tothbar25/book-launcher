package com.walhsys.foldduo

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * v73/v74 (Barney): optional tutorial. v74 upgrade:
 * sections with a contents list (jump to any topic),
 * visual mock illustrations per step, step-by-step
 * "how" instructions (incl. Move to category — Dávid
 * did not know apps can be recategorised), Skip step /
 * Skip section / Skip all on every step, and resume
 * where you left off when reopened. Skippable,
 * replayable from Settings -> About & access ->
 * Tutorial, offered at wizard end. Never forced.
 */
private data class TutorialStep(val section: String,
                                val glyph: String,
                                val mock: String,
                                val title: String,
                                val body: String)

private val tutorialSteps = listOf(
    TutorialStep("Getting around", "layout", "pages", "Your pages",
        "Swipe sideways: Discover on the left, home pages in the middle, App Library on the right. On a foldable, book style shows two pages at once."),
    TutorialStep("Getting around", "dock", "dock", "The dock",
        "Favourite and recent apps stay in the dock. Long-press an app to add or remove it, and pick the dock side in Settings.\n\nRecent apps in the dock can be turned off: Settings, Home screen, Dock, Recent apps in dock.\n\nWith the Taskbar on, a faint handle at the screen edge summons the dock over other apps: side dock — tap it or swipe it inwards; bottom dock — tap it or swipe up from it (it sits above the navigation bar, so the edge home gesture is untouched)."),
    TutorialStep("Getting around", "search", "search", "Search",
        "Tap the search button to find apps, contacts and files, or search the web with your chosen provider. You do not need the exact name: describe what you are looking for — \"edit my photos\", \"message someone\", \"wake me up\" — and Boo(k) shows the best matches with the reason, plus matching settings and categories. It learns which app you pick for each kind of need, on this phone only; your words themselves are never stored. The dock hides while searching and returns when you close it."),
    TutorialStep("Getting around", "ai", "search", "Intent Engine",
        "Boo(k) learns which apps you are likely to want from app order, time of day and which screen you are using. Cover and inner screens learn separately.\n\nOpen an app menu and choose Why this? to see the reason, say Not now, or stop suggesting it. Pause, reset and suggestion strength live in Settings, Privacy & learning, Intent Engine. Everything learned stays on this phone."),
    TutorialStep("Live Capsule", "island", "capsule", "Live Capsule",
        "Notifications pop up as a capsule. Tap to expand, tap the header to open, and use its buttons to reply or end a call. It shrinks to the screen edge after three seconds — tap the edge to bring it back."),
    TutorialStep("Live Capsule", "ai", "capsuleIntent", "Capsule suggestions",
        "When the capsule is expanded, one For now suggestion can appear under your notifications — an app Boo(k) thinks you will want next. Tap it to open the app, tap Why this? for the reason, or dismiss it with the cross. It never expands the capsule by itself, and you can turn it off in Settings, Privacy & learning, Intent Engine."),
    TutorialStep("Live Capsule", "island", "actions", "Capsule buttons",
        "Expanded capsule buttons act without opening the app:\n\n1. Reply opens a text field inside the capsule — type and Send.\n2. End call and Decline work straight from the capsule.\n3. Mark as read clears the capsule.\n4. The cross dismisses the capsule and the notification from the shade (ongoing calls and media stay)."),
    TutorialStep("Organising", "arrange", "edit", "Page edit",
        "Long-press empty space to edit a page: drag apps, folders, widgets and the clock, add pages and change the grid. A widget's Edit pill resizes and scales it up."),
    TutorialStep("Organising", "arrange", "widget", "Widgets",
        "In page edit, tap a widget to open its editing panel:\n\n1. Pick Width and Height chips, one cell at a time — a widget can shrink as well as grow.\n2. Scale makes the same widget smaller or bigger — 50%, 75%, 125%, 150% or 200% — without changing its layout.\n3. Drag the widget to move it, even onto the other book page.\n\nWidgets keep their own look — a frameless widget stays frameless — and keep their physical size on dense grids."),
    TutorialStep("Organising", "apps", "category", "Move apps between categories",
        "Apps are grouped into categories automatically — and you can change any of them:\n\n1. In the App Library, long-press the app.\n2. Choose Move to category.\n3. Pick the category it belongs in.\n\nChoose Automatic in the same list to undo and let Boo(k) file it again."),
    TutorialStep("Organising", "apps", "custom", "Your own categories",
        "Long-press empty space in the App Library for Library edit:\n\n1. Drag categories to reorder them.\n2. Tap the + tile at the end to add your own category — name it, icon and colour are optional.\n3. Tap a custom category to rename it, or its minus badge to delete it. Its apps return to their automatic category."),
    TutorialStep("Organising", "lock", "hidden", "Hidden and locked apps",
        "Long-press the App Library title to open hidden apps. Any app can also be locked with your PIN or fingerprint from its long-press menu."),
    TutorialStep("Make it yours", "gesture", "gesture", "Gestures",
        "Double-tap empty space to lock the screen. Swipe up and down can open search, notifications or your AI assistant — choose in Settings under Gestures & haptics."),
    TutorialStep("Make it yours", "ai", "ai", "AI assistant",
        "Boo(k) detects the assistants installed on your phone. Pick one in Settings under Search & assistant, then open it with a gesture or the search button."),
    TutorialStep("Make it yours", "gear", "tint", "Themes and background tint",
        "Settings, Appearance, Theme: pick a colour scheme, then drag the Background tint slider — white wash one way, clear wallpaper in the middle, black tint the other way. Text stays readable automatically."),
    TutorialStep("Make it yours", "gear", "settings", "Make it yours",
        "Themes, background tint, icon shapes and packs, language and much more live in Settings. Long-press empty space and tap Settings, or search for a setting by name."))

@Composable
fun TutorialScreen(onClose: () -> Unit) {
    val theme = LocalDuoTheme.current
    val context = LocalContext.current
    val sp = remember { context.getSharedPreferences(
        "foldduo", android.content.Context.MODE_PRIVATE) }
    val total = tutorialSteps.size
    var step by remember { mutableIntStateOf(
        sp.getInt("tutorialStep", 0).coerceIn(0, total - 1)) }
    // v76 (Barney): reopening the tutorial always
    // lands on the contents/main page; the saved step
    // is highlighted there with a Resume button.
    var showContents by remember { mutableStateOf(true) }
    // v223 (S2): the tutorial's cross-promo section
    // (spec §2b) — a contents entry of its own,
    // outside the step flow: the step counter,
    // progress and saved step stay the tutorial's.
    var showTogether by remember { mutableStateOf(false) }
    fun saveStep(s: Int) {
        step = s
        sp.edit().putInt("tutorialStep", s).apply()
    }
    fun finish() {
        sp.edit().putInt("tutorialStep", 0).apply()
        onClose()
    }
    fun skipSection() {
        val section = tutorialSteps[step].section
        val next = tutorialSteps.indexOfFirst {
            it.section != section &&
                tutorialSteps.indexOf(it) > step }
        if (next < 0) finish() else saveStep(next)
    }
    BackHandler {
        when {
            showTogether -> showTogether = false
            showContents -> onClose()
            step > 0 -> saveStep(step - 1)
            else -> onClose()
        }
    }
    Box(Modifier.fillMaxSize().background(theme.sheetSolid)
        .statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("Tutorial"), color = theme.onSheet,
                    fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                if (!showContents || showTogether) TextButton(
                    onClick = { showTogether = false; showContents = true }) {
                    Text(tr("Contents"),
                        color = theme.onSheet.copy(alpha = .8f)) }
                Text("${step + 1} / $total",
                    color = theme.onSheet.copy(alpha = .6f),
                    fontSize = 13.sp)
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(theme.onSheet.copy(alpha = .14f))) {
                Box(Modifier.fillMaxWidth((step + 1f) / total)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(theme.accent))
            }
            if (showTogether) {
                // v223 (S2): the "Works better
                // together" deck (spec §2b) — the
                // full sibling shelf incl. the
                // forward group and the explainer.
                val togetherScroll = rememberScrollState()
                Column(Modifier.weight(1f)
                    .verticalScrollEdgeFade(togetherScroll)
                    .verticalScroll(togetherScroll)) {
                    Spacer(Modifier.height(16.dp))
                    Text(tr("Works better together"),
                        color = theme.onSheet,
                        fontSize = 24.sp, lineHeight = 30.sp,
                        fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    CrossPromoTutorialSection()
                    Spacer(Modifier.height(16.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement =
                        Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = { showTogether = false }) {
                        Text(tr("Contents"),
                            color = theme.onSheet.copy(alpha = .8f)) }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { finish() },
                        shape = RoundedCornerShape(50)) {
                        Text(tr("Finish")) }
                }
            } else if (showContents) {
                val contentsScroll = rememberScrollState()
                Column(Modifier.weight(1f)
                    .verticalScrollEdgeFade(contentsScroll)
                    .verticalScroll(contentsScroll)) {
                    Spacer(Modifier.height(16.dp))
                    var lastSection = ""
                    tutorialSteps.forEachIndexed { i, s ->
                        if (s.section != lastSection) {
                            lastSection = s.section
                            Text(tr(s.section),
                                color = theme.accent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .padding(top = 14.dp, bottom = 6.dp))
                        }
                        Row(Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (i == step && step > 0)
                                theme.accent.copy(alpha = .28f)
                                else if (i == step) theme.chipBg
                                else theme.onSheet
                                    .copy(alpha = .05f))
                            .then(if (i == step && step > 0)
                                Modifier.border(1.5.dp,
                                    theme.accent,
                                    RoundedCornerShape(20.dp))
                                else Modifier)
                            .clickable {
                                saveStep(i); showContents = false }
                            .padding(horizontal = 14.dp,
                                vertical = 12.dp)
                            .a11ySelectable(
                                a11yJoinDescription(listOf(
                                    tr(s.section), tr(s.title),
                                    "${i + 1}")),
                                i == step) {
                                saveStep(i)
                                showContents = false },
                            verticalAlignment =
                                Alignment.CenterVertically) {
                            DuoGlyph(s.glyph, theme.onSheet, 22.dp)
                            Spacer(Modifier.width(12.dp))
                            Text(tr(s.title), color = theme.onSheet,
                                fontSize = 16.sp)
                            Spacer(Modifier.weight(1f))
                            if (i == step && step > 0) Text(
                                tr("Resume"),
                                color = theme.accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(8.dp))
                            Text("${i + 1}",
                                color = theme.onSheet
                                    .copy(alpha = .5f),
                                fontSize = 13.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    // v223 (S2): the cross-promo
                    // contents entry (spec §2b) —
                    // opens the "Works better
                    // together" deck; not a step.
                    Text(tr("Works better together"),
                        color = theme.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .padding(top = 14.dp, bottom = 6.dp))
                    Row(Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(theme.onSheet
                            .copy(alpha = .05f))
                        .clickable { showTogether = true }
                        .padding(horizontal = 14.dp,
                            vertical = 12.dp),
                        verticalAlignment =
                            Alignment.CenterVertically) {
                        DuoGlyph("apps", theme.onSheet, 22.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(tr("Works better together"),
                            color = theme.onSheet,
                            fontSize = 16.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement =
                        Arrangement.spacedBy(10.dp)) {
                    TextButton(onClick = { finish() }) {
                        Text(tr("Skip all"),
                            color = theme.onSheet.copy(alpha = .8f)) }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { showContents = false },
                        shape = RoundedCornerShape(50)) {
                        Text(tr(if (step > 0) "Resume"
                                else "Start tutorial")) }
                }
            } else {
                val current = tutorialSteps[step]
                val stepScroll = rememberScrollState(step)
                Column(Modifier.weight(1f)
                    .verticalScrollEdgeFade(stepScroll)
                    .verticalScroll(stepScroll)) {
                    Spacer(Modifier.height(16.dp))
                    Text(tr(current.section), color = theme.accent,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    TutorialMock(current.mock)
                    Spacer(Modifier.height(20.dp))
                    Text(tr(current.title), color = theme.onSheet,
                        fontSize = 28.sp, lineHeight = 34.sp,
                        fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    Text(tr(current.body),
                        color = theme.onSheet.copy(alpha = .78f),
                        fontSize = 16.sp, lineHeight = 24.sp)
                    Spacer(Modifier.height(16.dp))
                }
                // v75 (Barney: Next pill squeezed to
                // vertical letters): nav in two rows —
                // Back/Next proper pills on top, skips
                // below; labels never squeeze/wrap
                // mid-word in any language.
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement =
                        Arrangement.spacedBy(10.dp)) {
                    if (step > 0) OutlinedButton(
                        onClick = { saveStep(step - 1) },
                        shape = RoundedCornerShape(50)) {
                        Text(tr("Back"), color = theme.onSheet,
                            maxLines = 1) }
                    Spacer(Modifier.weight(1f))
                    Button(onClick = {
                        if (step >= total - 1) finish()
                        else saveStep(step + 1)
                    }, shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .widthIn(min = 110.dp)) {
                        Text(tr(if (step >= total - 1) "Finish"
                                else "Next"), maxLines = 1) }
                }
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement =
                        Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = {
                        if (step >= total - 1) finish()
                        else saveStep(step + 1) }) {
                        Text(tr("Skip step"), maxLines = 1,
                            color = theme.onSheet.copy(alpha = .8f)) }
                    TextButton(onClick = { skipSection() }) {
                        Text(tr("Skip section"), maxLines = 1,
                            color = theme.onSheet.copy(alpha = .8f)) }
                    TextButton(onClick = {
                        showContents = true }) {
                        Text(tr("Contents"), maxLines = 1,
                            color = theme.onSheet.copy(alpha = .8f)) }
                    TextButton(onClick = { finish() }) {
                        Text(tr("Skip all"), maxLines = 1,
                            color = theme.onSheet.copy(alpha = .8f)) }
                }
            }
        }
    }
}

/** Mini phone mock illustration per step: the gesture
 *  and the element it acts on, highlighted. */
@Composable
private fun TutorialMock(kind: String) {
    val theme = LocalDuoTheme.current
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.width(170.dp).height(255.dp)
            .clip(RoundedCornerShape(28.dp))
            .background(theme.chipBg)
            .border(1.dp, theme.border, RoundedCornerShape(28.dp))
            .padding(14.dp)) {
            Column(Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Status bar dots.
                Row(horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()) {
                    repeat(3) {
                        Box(Modifier.size(7.dp)
                            .clip(CircleShape)
                            .background(theme.onSheet
                                .copy(alpha = .45f)))
                        Spacer(Modifier.width(5.dp))
                    }
                }
                when (kind) {
                    "pages" -> {
                        Row(Modifier.weight(1f),
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp)) {
                            MockPage(theme.accent.copy(alpha = .35f),
                                Modifier.weight(1f))
                            MockPage(theme.accent,
                                Modifier.weight(1.4f))
                            MockPage(theme.accent.copy(alpha = .35f),
                                Modifier.weight(1f))
                        }
                        MockLabel("◀  ▶")
                    }
                    "capsule", "actions" -> {
                        Surface(shape = RoundedCornerShape(50),
                            color = theme.accent,
                            modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(
                                horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment =
                                    Alignment.CenterVertically) {
                                DuoGlyph("island", theme.onAccent, 20.dp)
                                Spacer(Modifier.width(8.dp))
                                Box(Modifier.weight(1f).height(9.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(theme.onAccent
                                        .copy(alpha = .65f)))
                            }
                        }
                        if (kind == "actions") Row(
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp)) {
                            MockChip(tr("Reply"))
                            MockChip(tr("End call"))
                        }
                        MockGrid()
                    }
                    "search" -> {
                        MockGrid()
                        Spacer(Modifier.weight(1f))
                        Surface(shape = RoundedCornerShape(50),
                            color = theme.accent,
                            modifier = Modifier.fillMaxWidth()) {
                            Row(Modifier.padding(
                                horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment =
                                    Alignment.CenterVertically) {
                                DuoGlyph("search", theme.onAccent, 20.dp)
                                Spacer(Modifier.width(8.dp))
                                Box(Modifier.weight(1f).height(9.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(theme.onAccent
                                        .copy(alpha = .65f)))
                            }
                        }
                    }
                    "category", "custom", "hidden" -> {
                        Row(horizontalArrangement =
                            Arrangement.spacedBy(8.dp)) {
                            MockTile(highlight = kind == "category",
                                Modifier.weight(1f))
                            MockTile(highlight = false,
                                Modifier.weight(1f))
                        }
                        Row(horizontalArrangement =
                            Arrangement.spacedBy(8.dp)) {
                            MockTile(highlight = false,
                                Modifier.weight(1f))
                            if (kind == "custom") Box(
                                Modifier.weight(1f).aspectRatio(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .border(2.dp, theme.accent,
                                        RoundedCornerShape(20.dp)),
                                contentAlignment = Alignment.Center) {
                                Text("+", color = theme.accent,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold)
                            } else MockTile(
                                highlight = kind == "hidden",
                                Modifier.weight(1f))
                        }
                        MockLabel(when (kind) {
                            "category" ->
                                tr("Move to category")
                            "custom" -> tr("Add category")
                            else -> tr("App Library")
                        })
                    }
                    "widget", "edit" -> {
                        Box(Modifier.fillMaxWidth()
                            .height(if (kind == "widget") 110.dp
                                    else 80.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(theme.accent
                                .copy(alpha = .3f))
                            .border(2.dp, theme.accent,
                                RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center) {
                            DuoGlyph("arrange", theme.onSheet, 34.dp)
                        }
                        if (kind == "widget") Row(
                            horizontalArrangement =
                                Arrangement.spacedBy(6.dp)) {
                            MockChip("100%"); MockChip("150%")
                            MockChip("200%")
                        }
                        MockGrid()
                    }
                    "tint" -> {
                        Row(Modifier.weight(1f),
                            horizontalArrangement =
                                Arrangement.spacedBy(8.dp)) {
                            MockPage(theme.onSheet, Modifier.weight(1f))
                            MockPage(theme.accent, Modifier.weight(1f))
                            MockPage(theme.sheetSolid,
                                Modifier.weight(1f))
                        }
                        Box(Modifier.fillMaxWidth().height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(theme.onSheet
                                .copy(alpha = .25f))) {
                            Box(Modifier.fillMaxWidth(.5f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(theme.accent))
                        }
                        MockLabel(tr("Background tint"))
                    }
                    else -> {
                        MockGrid()
                        Spacer(Modifier.weight(1f))
                        // Dock / gesture bar.
                        // v229 (§11.2): tutorial
                        // surfaces converge to the
                        // card tier (20).
                        Surface(shape = RoundedCornerShape(20.dp),
                            color = theme.accent.copy(alpha = .3f),
                            modifier = Modifier.fillMaxWidth()
                                .border(1.dp, theme.accent,
                                    RoundedCornerShape(20.dp))) {
                            Row(Modifier.padding(10.dp),
                                horizontalArrangement =
                                    Arrangement.SpaceEvenly) {
                                repeat(4) {
                                    Box(Modifier.size(30.dp)
                                        .clip(CircleShape)
                                        .background(theme.accent))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MockPage(color: androidx.compose.ui.graphics.Color,
                     modifier: Modifier) {
    Box(modifier.fillMaxHeight()
        .clip(RoundedCornerShape(16.dp)).background(color))
}

@Composable
private fun MockTile(highlight: Boolean, modifier: Modifier) {
    val theme = LocalDuoTheme.current
    Box(modifier.aspectRatio(1f)
        .clip(RoundedCornerShape(20.dp))
        .background(theme.onSheet.copy(alpha = .12f))
        .then(if (highlight) Modifier.border(2.dp,
            theme.accent, RoundedCornerShape(20.dp))
            else Modifier)
        .padding(10.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            repeat(2) {
                Row(horizontalArrangement =
                    Arrangement.spacedBy(7.dp)) {
                    repeat(2) {
                        Box(Modifier.size(26.dp)
                            .clip(CircleShape)
                            .background(if (highlight)
                                theme.accent else theme.onSheet
                                .copy(alpha = .5f)))
                    }
                }
            }
        }
    }
}

@Composable
private fun MockGrid() {
    val theme = LocalDuoTheme.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(2) {
            Row(horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()) {
                repeat(4) {
                    Box(Modifier.size(32.dp).clip(CircleShape)
                        .background(theme.onSheet.copy(alpha = .35f)))
                }
            }
        }
    }
}

@Composable
private fun MockChip(label: String) {
    val theme = LocalDuoTheme.current
    Surface(shape = RoundedCornerShape(50), color = theme.chipBg,
        modifier = Modifier.border(1.dp, theme.accent,
            RoundedCornerShape(50))) {
        Text(label, color = theme.onSheet, fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 12.dp,
                vertical = 6.dp))
    }
}

@Composable
private fun MockLabel(label: String) {
    val theme = LocalDuoTheme.current
    Text(label, color = theme.onSheet.copy(alpha = .75f),
        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.fillMaxWidth(),
        textAlign = androidx.compose.ui.text.style.TextAlign.Center)
}
