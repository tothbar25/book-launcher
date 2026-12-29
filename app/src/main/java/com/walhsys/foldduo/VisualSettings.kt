package com.walhsys.foldduo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * v56 (Barney): the whole Settings, intuitive the same way as
 * the Theme chooser — every choice shows what it does.
 * Preview cards with a clear selected state, segmented
 * controls for 2-3 options, toggles stay toggles. Tap applies
 * immediately. Shared by Settings and the setup wizard.
 */

/**
 * v70 (Barney screenshot): "Homepage" broke mid-word
 * ("Homepag/e") in the 4-across Discover-source cards, and
 * he asked for similar issues to be checked everywhere.
 * Shared rule for every option card / segmented control /
 * chip: a label never breaks mid-word — it wraps at a word
 * boundary, shrinks its font to fit its longest word (or
 * the whole label when single-line), and ellipsises only
 * as a last resort. Pure so the maths is unit-tested
 * against the longest translations.
 */
fun fitLabelFontSp(label: String, availDp: Float,
                   baseSp: Float, minSp: Float = 7.5f,
                   singleLine: Boolean = false): Float {
    val words = label.split(Regex("\\s+")).filter { it.isNotEmpty() }
    val measure = if (singleLine) label else
        (words.maxByOrNull { it.length } ?: label)
    if (measure.isEmpty() || availDp <= 0f) return baseSp
    // CJK glyphs are full-width; Latin/Cyrillic/Arabic/
    // Devanagari average ~0.56em at semibold.
    val factor = if (measure.any { it.code in 0x2E80..0x9FFF ||
            it.code in 0xAC00..0xD7AF }) 1.0f else 0.56f
    val fit = availDp / (measure.length * factor)
    return fit.coerceIn(minSp, baseSp)
}

/** v70: 4-across cards on a slab/narrow pane leave ~76dp
 *  per card — too narrow for real labels in any language.
 *  Drop to a 2x2 grid until each card is at least 88dp;
 *  wider panes (inner screen) keep 4 across. */
fun visualChoiceColumns(requested: Int, widthDp: Float): Int {
    val cols = requested.coerceAtLeast(1)
    if (cols < 4) return cols
    val card = (widthDp - (cols - 1) * 8f) / cols
    return if (card < 88f) 2 else cols
}

@Composable
fun SettingsGroupTitle(title: String) {
    // v229 (drawing spec §2.4): group titles take
    // the token label role (13/600, ls +0.1).
    Text(tr(title), color = LocalDuoTheme.current.onSheet,
        fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp,
        modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))
}

/** Segmented control: 2-3 mutually exclusive options, full
 *  width, selected segment filled. */
@Composable
fun SegmentedChoice(title: String?,
                    options: List<Pair<String, String>>,
                    selected: String,
                    onPick: (String) -> Unit) {
    val theme = LocalDuoTheme.current
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        if (title != null) Text(tr(title), color = theme.onSheet,
            fontSize = 16.sp, modifier = Modifier.padding(bottom = 8.dp))
        // v70: long translations ("Jusqu'à l'extinction de
        // l'écran", "Kérdezzen minden alkalommal") ellipsised
        // or broke mid-word at fixed size. Labels now wrap
        // at word boundaries over two lines, shrink to fit
        // their longest word, and segments share one height.
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val segDp = (maxWidth.value - 6f -
                (options.size - 1) * 3f) / options.size
            // v225 (S2/L11, cosmetic remainder):
            // the track is the scheme's chipBg
            // (addendum L11 — under glass it is
            // translucent and inherits the card's
            // glass material; the selected pill,
            // chipSelectedBg, is the opaque
            // element in every scheme) and the
            // selected fill animates on the
            // effects spring.
            // v229 (drawing spec §9.4): the track
            // is the full pill (999) with 4dp track
            // padding — the drawing spec supersedes
            // the v225 layout-freeze stop on this
            // line (Barney's ruling, 28 Dec 20:09).
            Row(Modifier.fillMaxWidth()
                .height(IntrinsicSize.Min)
                .clip(RoundedCornerShape(999.dp))
                .background(theme.chipBg)
                .border(1.dp, theme.border,
                    RoundedCornerShape(999.dp))
                .padding(4.dp),
                horizontalArrangement =
                    Arrangement.spacedBy(3.dp)) {
                options.forEach { (value, label) ->
                    val sel = selected == value
                    val shown = tr(label)
                    val segFill by androidx.compose.animation
                        .animateColorAsState(
                            if (sel) theme.chipSelectedBg
                                else Color.Transparent,
                            expressiveEffects(),
                            label = "segFill")
                    Box(Modifier.weight(1f).fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(segFill)
                        .clickable {
                            if (!sel) Haptics.toggle()
                            onPick(value) }
                        .padding(vertical = 9.dp,
                            horizontal = 6.dp)
                        .a11ySelectable(
                            a11yJoinDescription(listOf(
                                title?.let { tr(it) }, shown)),
                            sel) {
                            if (!sel) Haptics.toggle()
                            onPick(value) },
                        contentAlignment = Alignment.Center) {
                        Text(shown,
                            fontSize = fitLabelFontSp(shown,
                                segDp - 12f,
                                if (options.size > 3) 12f
                                else 13f, minSp = 9.5f).sp,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text
                                .style.TextOverflow.Ellipsis,
                            // v229 (§9.4): selected
                            // label 13/600 in the
                            // chipSelectedFg role,
                            // unselected 13/500 in
                            // the muted role (the
                            // fit-to-width shrink
                            // above still applies
                            // for long translations).
                            fontWeight = if (sel)
                                FontWeight.SemiBold
                                else FontWeight.Medium,
                            color = if (sel)
                                theme.chipSelectedFg
                                else theme.onSheet
                                    .copy(alpha = .72f),
                            textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

/** Visual choice cards: each option previews the result,
 *  selected card gets accent border + check badge. */
@Composable
fun VisualChoice(title: String?,
                 options: List<Pair<String, String>>,
                 selected: String,
                 columns: Int = 3,
                 preview: @Composable (String) -> Unit,
                 onPick: (String) -> Unit) {
    val theme = LocalDuoTheme.current
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        if (title != null) Text(tr(title), color = theme.onSheet,
            fontSize = 16.sp, modifier = Modifier.padding(bottom = 8.dp))
        // v70 (Barney): 4-across on slab broke "Homepage"
        // mid-word. Narrow panes get a 2x2 grid, and every
        // label shrinks to fit its longest word so no
        // language breaks mid-word ("Benachrichtigungen",
        // "Schnelleinstellungen", "Bibliotecă…").
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val cols = visualChoiceColumns(columns,
                maxWidth.value)
            val cardDp = (maxWidth.value - (cols - 1) * 8f) / cols
            Column {
                options.chunked(cols).forEach { row ->
                    Row(Modifier.fillMaxWidth()
                        .padding(bottom = 8.dp),
                        horizontalArrangement =
                            Arrangement.spacedBy(8.dp)) {
                        row.forEach { (value, label) ->
                            val sel = selected == value
                            val shown = tr(label)
                            Column(Modifier.weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (sel)
                                    theme.accent.copy(alpha = .16f)
                                    else theme.nestedCardBg)
                                .border(if (sel) 2.dp else 1.dp,
                                    if (sel) theme.accent
                                    else theme.border,
                                    RoundedCornerShape(18.dp))
                                .clickable {
                                    if (!sel) Haptics.toggle()
                                    onPick(value) }
                                .padding(8.dp)
                                .a11ySelectable(
                                    a11yJoinDescription(listOf(
                                        title?.let { tr(it) },
                                        shown)), sel) {
                                    if (!sel) Haptics.toggle()
                                    onPick(value) },
                                horizontalAlignment =
                                    Alignment.CenterHorizontally) {
                                Box(Modifier.fillMaxWidth()
                                    .height(62.dp),
                                    contentAlignment =
                                        Alignment.Center) {
                                    preview(value)
                                    if (sel) Box(Modifier
                                        .align(Alignment.TopEnd)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(theme.accent)
                                        // Ring so the badge
                                        // reads as an overlay,
                                        // never merged into a
                                        // wide preview mock.
                                        .border(1.5.dp,
                                            theme.sheetSolid,
                                            CircleShape),
                                        contentAlignment =
                                            Alignment.Center) {
                                        DuoGlyph("check",
                                            theme.onAccent, 12.dp)
                                    }
                                }
                                Text(shown,
                                    fontSize = fitLabelFontSp(
                                        shown, cardDp - 16f,
                                        12f).sp,
                                    maxLines = 2,
                                    overflow = androidx.compose
                                        .ui.text.style
                                        .TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    fontWeight = if (sel)
                                        FontWeight.SemiBold
                                        else FontWeight.Normal,
                                    color = theme.onSheet,
                                    modifier = Modifier
                                        .padding(top = 6.dp))
                            }
                        }
                        repeat(cols - row.size) {
                            Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

/** Mini phone frame used by the layout/dock/left-page mocks. */
@Composable
fun MiniPhone(widthDp: Int = 46, heightDp: Int = 62,
              content: @Composable BoxScope.() -> Unit) {
    val theme = LocalDuoTheme.current
    Box(Modifier.size(widthDp.dp, heightDp.dp)
        .clip(RoundedCornerShape(9.dp))
        .background(Brush.verticalGradient(listOf(
            theme.gradientTop, theme.gradientBottom)))
        .border(1.dp, theme.border, RoundedCornerShape(9.dp))) {
        content()
    }
}

@Composable
private fun MiniTiles(cols: Int, rows: Int, tint: Color,
                      modifier: Modifier = Modifier) {
    Column(modifier.padding(4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(cols) {
                    Box(Modifier.size(7.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(tint.copy(alpha = .75f)))
                }
            }
        }
    }
}

/** Dock position/size mock: pill on the chosen side with
 *  [size] dots. */
@Composable
fun DockPreview(position: String, size: Int = 5) {
    val theme = LocalDuoTheme.current
    MiniPhone {
        MiniTiles(3, 4, theme.homeText,
            Modifier.align(Alignment.Center))
        val pill = @Composable {
            val vertical = position != "bottom"
            if (vertical) Column(
                Modifier.clip(RoundedCornerShape(50))
                    .background(theme.dockBg)
                    .border(1.dp, theme.border, RoundedCornerShape(50))
                    .padding(vertical = 4.dp, horizontal = 3.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(size.coerceIn(1, 5)) {
                    Box(Modifier.size(6.dp).clip(CircleShape)
                        .background(theme.accent)) }
            } else Row(
                Modifier.clip(RoundedCornerShape(50))
                    .background(theme.dockBg)
                    .border(1.dp, theme.border, RoundedCornerShape(50))
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(size.coerceIn(1, 5)) {
                    Box(Modifier.size(6.dp).clip(CircleShape)
                        .background(theme.accent)) }
            }
        }
        Box(Modifier.fillMaxSize().padding(3.dp),
            contentAlignment = when (position) {
                "left" -> Alignment.CenterStart
                "bottom" -> Alignment.BottomCenter
                else -> Alignment.CenterEnd }) { pill() }
    }
}

/** Book (two halves) vs full-screen page mock. */
@Composable
fun LayoutPreview(book: Boolean) {
    val theme = LocalDuoTheme.current
    MiniPhone(widthDp = 74) {
        if (book) Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxHeight()
                .border(0.5.dp, theme.border)) {
                MiniTiles(2, 4, theme.homeText,
                    Modifier.align(Alignment.Center)) }
            Box(Modifier.weight(1f).fillMaxHeight()
                .border(0.5.dp, theme.border)) {
                MiniTiles(2, 4, theme.accent,
                    Modifier.align(Alignment.Center)) }
        } else MiniTiles(4, 4, theme.homeText,
            Modifier.align(Alignment.Center))
    }
}

/** Divider style mock: miniature spread, real divider. */
@Composable
fun DividerPreview(style: String) {
    val theme = LocalDuoTheme.current
    MiniPhone(widthDp = 74) {
        Row(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxHeight())
            Box(Modifier.weight(1f).fillMaxHeight())
        }
        BookDivider(style,
            Modifier.align(Alignment.TopCenter).fillMaxHeight())
        Text(tr("Aa"), color = theme.homeDim, fontSize = 10.sp,
            modifier = Modifier.align(Alignment.CenterStart)
                .padding(start = 8.dp))
        Text(tr("Bb"), color = theme.homeDim, fontSize = 10.sp,
            modifier = Modifier.align(Alignment.CenterEnd)
                .padding(end = 8.dp))
    }
}

/** Notification-dot mock: sample icon with the chosen badge. */
@Composable
fun DotPreview(style: String) {
    val theme = LocalDuoTheme.current
    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(38.dp).clip(RoundedCornerShape(11.dp))
            .background(Brush.linearGradient(listOf(
                Color(0xFF4DA3FF), Color(0xFF7C8CFF)))),
            contentAlignment = Alignment.Center) {
            DuoGlyph("apps", Color.White, 20.dp)
        }
        when (style) {
            "off" -> {}
            "number" -> Box(Modifier.align(Alignment.TopEnd)
                .size(17.dp).clip(CircleShape)
                .background(Color(0xFFE5484D)),
                contentAlignment = Alignment.Center) {
                // v57: centred like the real badge (no font padding).
                Text("3", color = Color.White, fontSize = 10.sp,
                    lineHeight = 10.sp, fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    style = androidx.compose.ui.text.TextStyle(
                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(
                            includeFontPadding = false))) }
            "colour" -> Box(Modifier.align(Alignment.TopEnd)
                .size(13.dp).clip(CircleShape)
                .background(Brush.linearGradient(listOf(
                    Color(0xFFFF5B8D), Color(0xFFFFB454))))
                .border(1.5.dp, theme.sheetSolid, CircleShape))
            "materialyou" -> Box(Modifier.align(Alignment.TopEnd)
                .size(13.dp).clip(CircleShape)
                .background(theme.materialYouDot)
                .border(1.5.dp, theme.sheetSolid, CircleShape))
            else -> Box(Modifier.align(Alignment.TopEnd)
                .size(13.dp).clip(CircleShape)
                .background(Color(0xFFE5484D))
                .border(1.5.dp, theme.sheetSolid, CircleShape))
        }
    }
}

/** Icon-style mock: original colour / Material You tinted /
 *  icon-pack shapes. */
@Composable
fun IconStylePreview(style: String) {
    val theme = LocalDuoTheme.current
    // v70: was 3x30dp+spacing = 100dp, wider than a slab
    // 3-across card's inner width — outer icons clipped.
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        val glyphs = listOf("apps", "search", "news")
        glyphs.forEachIndexed { i, glyph ->
            val bg = when (style) {
                "materialyou" -> theme.materialYouDot
                    .copy(alpha = .30f)
                "pack" -> listOf(Color(0xFF2E2A4F),
                    Color(0xFF123B33), Color(0xFF4F2A2A))[i]
                else -> listOf(Color(0xFF4DA3FF),
                    Color(0xFFFF5B8D), Color(0xFF66BB6A))[i]
            }
            val shape = if (style == "pack" && i == 1)
                CircleShape else RoundedCornerShape(9.dp)
            Box(Modifier.size(24.dp).clip(shape).background(bg),
                contentAlignment = Alignment.Center) {
                DuoGlyph(glyph,
                    if (style == "materialyou")
                        theme.materialYouDot else Color.White, 13.dp)
            }
        }
    }
}

/** Icon-scope mock: home page vs App Library panels. */
@Composable
fun ScopePreview(scope: String) {
    val theme = LocalDuoTheme.current
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        listOf("Home", "Library").forEach { panel ->
            val chosen = scope == "whole" || panel == "Home"
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(30.dp, 42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(theme.tileBg)
                    .border(1.dp, theme.border,
                        RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center) {
                    Box(Modifier.size(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (chosen)
                            theme.materialYouDot.copy(alpha = .35f)
                            else Color(0xFF4DA3FF)),
                        contentAlignment = Alignment.Center) {
                        DuoGlyph("apps",
                            if (chosen) theme.materialYouDot
                            else Color.White, 12.dp)
                    }
                }
                Text(tr(panel),
                    fontSize = fitLabelFontSp(tr(panel), 34f,
                        9f, minSp = 7f, singleLine = true).sp,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style
                        .TextOverflow.Ellipsis,
                    color = theme.onSheet.copy(alpha = .7f))
            }
        }
    }
}

/** Discover left-page mock. */
@Composable
fun LeftPagePreview(mode: String) {
    val theme = LocalDuoTheme.current
    MiniPhone {
        when (mode) {
            "off" -> MiniTiles(3, 4, theme.homeText,
                Modifier.align(Alignment.Center))
            "widgets" -> Column(Modifier.fillMaxSize().padding(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.fillMaxWidth().height(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(theme.tileBg))
                Box(Modifier.fillMaxWidth().height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(theme.tileCellBg))
            }
            else -> Column(Modifier.fillMaxSize().padding(5.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (mode != "entertainment") repeat(3) {
                    Column {
                        Box(Modifier.fillMaxWidth().height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(theme.homeText
                                .copy(alpha = .8f)))
                        Box(Modifier.fillMaxWidth(.7f).height(3.dp)
                            .padding(top = 2.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(theme.homeDim))
                    }
                }
                if (mode != "news") Box(
                    Modifier.fillMaxWidth().height(18.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFE5484D)
                            .copy(alpha = .85f)),
                    contentAlignment = Alignment.Center) {
                    Text("▶", color = Color.White, fontSize = 9.sp) }
            }
        }
    }
}

/** Gesture mock: direction arrow + result glyph. */
@Composable
fun GesturePreview(direction: String, glyph: String) {
    val theme = LocalDuoTheme.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(Modifier.size(30.dp, 34.dp)) {
            val cx = size.width / 2
            val up = direction == "up"
            val y1 = if (up) size.height - 4f else 4f
            val y2 = if (up) 8f else size.height - 8f
            drawLine(theme.accent, Offset(cx, y1), Offset(cx, y2),
                strokeWidth = 5f, cap = StrokeCap.Round)
            val dir = if (up) 1f else -1f
            drawLine(theme.accent, Offset(cx, y2),
                Offset(cx - 9f, y2 + 11f * dir),
                strokeWidth = 5f, cap = StrokeCap.Round)
            drawLine(theme.accent, Offset(cx, y2),
                Offset(cx + 9f, y2 + 11f * dir),
                strokeWidth = 5f, cap = StrokeCap.Round)
        }
        DuoGlyph(glyph, theme.onSheet.copy(alpha = .8f), 16.dp)
    }
}

/** Capsule mock: minimised pill / expanded card / pancake. */
@Composable
fun CapsulePreview(kind: String) {
    val theme = LocalDuoTheme.current
    MiniPhone {
        Box(Modifier.fillMaxSize().padding(4.dp),
            contentAlignment = Alignment.TopEnd) {
            when (kind) {
                "expanded" -> Column(
                    Modifier.width(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(theme.islandBg)
                        .border(1.dp, theme.border,
                            RoundedCornerShape(10.dp))
                        .padding(5.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.size(9.dp).clip(CircleShape)
                        .background(theme.accent))
                    Box(Modifier.fillMaxWidth().height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(theme.onIsland.copy(alpha = .8f)))
                    Box(Modifier.fillMaxWidth(.7f).height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(theme.onIsland.copy(alpha = .5f)))
                }
                "pancake" -> Box(Modifier.width(7.dp).height(26.dp)
                    .clip(RoundedCornerShape(50))
                    .background(theme.islandBg)
                    .border(1.dp, theme.border,
                        RoundedCornerShape(50)))
                else -> Row(
                    Modifier.clip(RoundedCornerShape(50))
                        .background(theme.islandBg)
                        .border(1.dp, theme.border,
                            RoundedCornerShape(50))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape)
                        .background(theme.accent))
                    Box(Modifier.width(12.dp).height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(theme.onIsland.copy(alpha = .8f)))
                }
            }
        }
    }
}

/** Haptic intensity mock: strength bars. */
@Composable
fun HapticPreview(intensity: String) {
    val theme = LocalDuoTheme.current
    val filled = when (intensity) {
        "light" -> 1; "strong" -> 3; else -> 2 }
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.Bottom) {
        (1..3).forEach { i ->
            Box(Modifier.width(9.dp).height((10 + i * 9).dp)
                .clip(RoundedCornerShape(3.dp))
                .background(if (i <= filled) theme.accent
                    else theme.onSheet.copy(alpha = .18f)))
        }
    }
}

/** Live grid preview for the grid-size sliders. */
@Composable
fun GridPreview(cols: Int, rows: Int) {
    val theme = LocalDuoTheme.current
    Box(Modifier.fillMaxWidth().height(120.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(Brush.verticalGradient(listOf(
            theme.gradientTop, theme.gradientBottom)))
        .border(1.dp, theme.border, RoundedCornerShape(16.dp))
        .padding(10.dp)) {
        Column(Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(rows.coerceIn(1, 9)) {
                Row(Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(cols.coerceIn(1, 10)) {
                        Box(Modifier.weight(1f).fillMaxHeight()
                            .clip(RoundedCornerShape(5.dp))
                            .background(theme.iconBg)
                            .border(0.5.dp, theme.border,
                                RoundedCornerShape(5.dp)))
                    }
                }
            }
        }
    }
}

/** v58 (Barney): language picker — System first, then a
 *  searchable list, native name primary, flag secondary,
 *  obvious selected state. Tap applies instantly. */
@Composable
fun LanguageSettings(prefs: Prefs, compact: Boolean = false) {
    val theme = LocalDuoTheme.current
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    val shown = languageOptions.filter {
        q.isEmpty() || it.nativeName.lowercase().contains(q) ||
            it.englishName.lowercase().contains(q) ||
            it.tag.contains(q) }
    Column(Modifier.fillMaxWidth()) {
        // System language card (default).
        val systemSel = prefs.languageChoice == "system"
        Surface(shape = RoundedCornerShape(18.dp),
            color = if (systemSel) theme.accent.copy(alpha = .16f)
                else theme.chipBg,
            modifier = Modifier.fillMaxWidth()
                .border(if (systemSel) 2.dp else 1.dp,
                    if (systemSel) theme.accent else theme.border,
                    RoundedCornerShape(18.dp))
                .clickable {
                    prefs.updateLanguageChoice("system")
                    Haptics.toggle() }
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .a11ySelectable(tr("System language"),
                    systemSel) {
                    prefs.updateLanguageChoice("system")
                    Haptics.toggle() }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🌐", fontSize = 20.sp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("System language"),
                        color = theme.onSheet, fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold)
                    Text(languageOptions.firstOrNull {
                            it.tag == java.util.Locale.getDefault()
                                .language.lowercase() }
                            ?.nativeName
                        ?: (java.util.Locale.getDefault()
                            .getDisplayLanguage(
                                java.util.Locale.getDefault()) +
                            " · " + tr("not supported yet — English")),
                        color = theme.onSheet.copy(alpha = .65f),
                        fontSize = 13.sp)
                }
                if (systemSel) DuoGlyph("check", theme.accent, 20.dp)
            }
        }
        Spacer(Modifier.height(10.dp))
        androidx.compose.material3.OutlinedTextField(
            value = query, onValueChange = { query = it },
            placeholder = { Text(tr("Search languages"),
                color = theme.onSheet.copy(alpha = .55f)) },
            leadingIcon = { DuoGlyph("search",
                theme.onSheet.copy(alpha = .7f), 19.dp) },
            shape = RoundedCornerShape(50), singleLine = true,
            modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Column(Modifier.fillMaxWidth()
            .height(if (compact) 300.dp else 420.dp)
            .verticalScrollWithEdgeFade()) {
            shown.forEach { opt ->
                val sel = prefs.languageChoice == opt.tag
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (sel)
                            theme.accent.copy(alpha = .16f)
                            else Color.Transparent)
                        .clickable {
                            prefs.updateLanguageChoice(opt.tag)
                            Haptics.toggle() }
                        .padding(horizontal = 12.dp,
                            vertical = 10.dp)
                        .a11ySelectable(
                            opt.nativeName + ", " +
                                opt.englishName, sel) {
                            prefs.updateLanguageChoice(opt.tag)
                            Haptics.toggle() }) {
                    Text(opt.flag, fontSize = 20.sp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(opt.nativeName, color = theme.onSheet,
                            fontSize = 16.sp,
                            fontWeight = if (sel)
                                FontWeight.SemiBold
                                else FontWeight.Normal)
                        Text(opt.englishName,
                            color = theme.onSheet.copy(alpha = .6f),
                            fontSize = 12.sp)
                    }
                    if (sel) DuoGlyph("check", theme.accent, 20.dp)
                }
            }
        }
    }
}
