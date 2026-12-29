package com.walhsys.foldduo

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * v56 (Barney): intuitive Theme chooser — preview cards
 * showing a mini launcher in each scheme's actual colours,
 * tap applies immediately (Settings/wizard preview live),
 * selected card obvious. Grouped Boo(k) / Material You
 * (palette circles + appearance segmented) / Frosted Glass
 * (System/Light/Dark segmented, one card not three).
 * Scheme ids unchanged: glass* selections from v55 carry
 * over as Frosted Glass.
 */

@Composable
private fun ThemePreviewMock(preview: DuoTheme, frosted: Boolean) {
    // Frosted previews sit over a sample colourful backdrop so
    // the matte translucency is visible in the card itself.
    // v69: every preview sits over the same sample
    // wallpaper with the scheme's REAL scrim gradient
    // over it, so Light (white wash) vs Light Clear
    // (true wallpaper colours) is visible in the card.
    val backdrop = Brush.linearGradient(listOf(
        Color(0xFF3A5F8A), Color(0xFF7A4A6E), Color(0xFF2E6E5E)))
    Box(Modifier.fillMaxWidth().height(86.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(backdrop)
        .border(1.dp, preview.border, RoundedCornerShape(14.dp))) {
        Box(Modifier.matchParentSize().background(
            Brush.verticalGradient(listOf(preview.scrimTop,
                preview.scrimMid, preview.scrimBottom))))
        Box(Modifier.matchParentSize().padding(8.dp)) {
        Column(Modifier.fillMaxWidth()) {
            // Sheet card with text lines.
            Column(Modifier.fillMaxWidth(.72f)
                .clip(RoundedCornerShape(9.dp))
                .background(preview.sheet)
                .border(1.dp, preview.border,
                    RoundedCornerShape(9.dp))
                .then(Modifier.frostedGlass(preview, 9f))
                .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(Modifier.fillMaxWidth(.8f).height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(preview.onSheet.copy(alpha = .85f)))
                Box(Modifier.fillMaxWidth(.55f).height(4.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(preview.onSheet.copy(alpha = .5f)))
            }
            Spacer(Modifier.height(7.dp))
            // Icon tiles, one with a notification dot.
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                repeat(3) { i ->
                    Box {
                        Box(Modifier.size(22.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (i == 0) preview.accent
                                else preview.iconBg)
                            .border(1.dp, preview.border,
                                RoundedCornerShape(7.dp)),
                            contentAlignment = Alignment.Center) {
                            DuoGlyph(listOf("apps", "search",
                                "news")[i],
                                if (i == 0) preview.onAccent
                                else preview.homeText, 12.dp)
                        }
                        if (i == 1) Box(Modifier
                            .align(Alignment.TopEnd).size(8.dp)
                            .clip(CircleShape)
                            .background(preview.materialYouDot)
                            .border(1.dp, preview.sheetSolid,
                                CircleShape))
                    }
                }
            }
        }
        // Dock pill, right side.
        Column(Modifier.align(Alignment.CenterEnd)
            .clip(RoundedCornerShape(50))
            .background(preview.dockBg)
            .border(1.dp, preview.border, RoundedCornerShape(50))
            .then(Modifier.frostedGlass(preview, 50f))
            .padding(vertical = 6.dp, horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(3) {
                Box(Modifier.size(10.dp).clip(CircleShape)
                    .background(preview.accent.copy(alpha = .9f)))
            }
        }
        // Search pill, bottom.
        Row(Modifier.align(Alignment.BottomStart)
            .clip(RoundedCornerShape(50))
            .background(preview.searchBarBg)
            .border(1.dp, preview.border, RoundedCornerShape(50))
            .then(Modifier.frostedGlass(preview, 50f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            DuoGlyph("search", preview.onSheet, 10.dp)
            Box(Modifier.width(26.dp).height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(preview.onSheet.copy(alpha = .55f)))
        }
        }
    }
}

@Composable
private fun ThemeCard(label: String, preview: DuoTheme,
                      frosted: Boolean, selected: Boolean,
                      modifier: Modifier = Modifier,
                      onPick: () -> Unit) {
    val theme = LocalDuoTheme.current
    // v229 (drawing spec §10.1): the card fill
    // is the PREVIEWED scheme's own sheetSolid
    // with a 1dp border in that scheme's border
    // role; the selected ring is 2dp in the
    // CURRENT scheme's accent (the check badge
    // at top-right is unchanged).
    Column(modifier
        .clip(RoundedCornerShape(18.dp))
        .background(preview.sheetSolid)
        .border(if (selected) 2.dp else 1.dp,
            if (selected) theme.accent else preview.border,
            RoundedCornerShape(18.dp))
        .clickable { if (!selected) Haptics.toggle(); onPick() }
        .padding(8.dp)
        .a11ySelectable(tr(label), selected) {
            if (!selected) Haptics.toggle(); onPick() }) {
        Box {
            ThemePreviewMock(preview, frosted)
            if (selected) Box(Modifier.align(Alignment.TopEnd)
                .padding(4.dp).size(22.dp).clip(CircleShape)
                .background(theme.accent),
                contentAlignment = Alignment.Center) {
                DuoGlyph("check", theme.onAccent, 13.dp)
            }
        }
        // v229 (§10.1): the name sits beneath
        // the preview at 14/600 in the PREVIEWED
        // scheme's own onSheet.
        Text(tr(label),
            fontSize = 14.sp, maxLines = 1,
            overflow = androidx.compose.ui.text.style
                .TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.SemiBold,
            color = preview.onSheet,
            modifier = Modifier.fillMaxWidth().padding(top = 7.dp))
    }
}

/** Preview theme for Material You from the chosen palette. */
private fun materialYouPreview(prefs: Prefs,
                               systemDark: Boolean): DuoTheme {
    val dark = when (prefs.materialYouMode) {
        "light" -> false; "dark" -> true; else -> systemDark }
    val seed = materialYouSeed(prefs.materialYouPalette)
        ?: 0xFF5B6CFF.toInt()
    val t = materialYouTones(seed, dark)
    fun c(argb: Int) = Color(argb)
    return duoTheme("duo").copy(
        sheet = c(t.surface).copy(alpha = .96f),
        sheetSolid = c(t.surface), onSheet = c(t.onSurface),
        accent = c(t.primary), onAccent = c(t.onPrimary),
        link = c(t.primary),
        dockBg = c(t.primaryContainer).copy(alpha = .9f),
        islandBg = c(t.surfaceContainerHigh),
        onIsland = c(t.onSurface),
        searchBarBg = c(t.surface),
        chipBg = c(t.surfaceContainerHigh),
        chipSelectedBg = c(t.primary),
        chipSelectedFg = c(t.onPrimary),
        border = c(t.outline).copy(alpha = .45f),
        gradientTop = c(t.surfaceContainer),
        gradientBottom = c(t.background),
        isLight = !dark,
        homeText = c(t.onSurface),
        homeDim = c(t.onSurface).copy(alpha = .68f),
        tileBg = c(t.primaryContainer).copy(alpha = .85f),
        tileCellBg = c(t.surface),
        iconBg = c(t.primaryContainer),
        materialYouDot = c(t.primary))
}

@Composable
fun ThemeChooser(prefs: Prefs) {
    val systemDark = isSystemInDarkTheme()
    val scheme = prefs.colourScheme
    val frostedSelected = scheme.startsWith("glass")
    val frostedVariant = when (scheme) {
        "glasslight" -> "light"
        "glassdark" -> "dark"
        else -> "system" }
    fun pickFrosted(variant: String) =
        prefs.updateColourScheme(when (variant) {
            "light" -> "glasslight"
            "dark" -> "glassdark"
            else -> "glass" })

    SettingsGroupTitle("Boo(k)")
    // v215 (theme parity, merged union): SIX cards —
    // the Boo(k) scheme (the Browser's book palette)
    // joins Dark/Darker/Blue/AMOLED/Light; nothing
    // dropped. Fresh installs default to Dark (duo).
    val bookSchemes = listOf(
        "book" to "Boo(k)", "duo" to "Dark",
        "darker" to "Darker", "blue" to "Blue",
        "amoled" to "AMOLED", "light" to "Light")
    bookSchemes.chunked(2).forEach { row ->
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            row.forEach { (id, label) ->
                ThemeCard(label,
                    duoTheme(id, systemDark = systemDark,
                        backgroundTint = prefs.backgroundTint, themeMode = prefs.themeMode, reduceTransparency = prefs.reduceTransparency),
                    frosted = false, selected = scheme == id,
                    modifier = Modifier.weight(1f)) {
                    prefs.updateColourScheme(id) }
            }
            if (row.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    // v215: the Boo(k) scheme's own Appearance control
    // (System/Light/Dark), as in the Browser — shown
    // under the Boo(k) group while Boo(k) is selected;
    // it drives only the book scheme's dark/light.
    if (scheme == "book") {
        Text(tr("Appearance"), color = LocalDuoTheme.current
                .onSheet.copy(alpha = .68f), fontSize = 12.sp,
            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp))
        SegmentedChoice(null,
            listOf("system" to "System", "light" to "Light",
                "dark" to "Dark"),
            prefs.themeMode) { prefs.updateThemeMode(it) }
        Spacer(Modifier.height(8.dp))
    }

    SettingsGroupTitle("Material You")
    ThemeCard("Material You",
        materialYouPreview(prefs, systemDark).let {
            if (prefs.backgroundTint != null)
                applyBackgroundTint(it, prefs.backgroundTint!!)
            else it },
        frosted = false, selected = scheme == "materialyou",
        modifier = Modifier.fillMaxWidth()) {
        prefs.updateColourScheme("materialyou") }
    // Palette circles: tapping one applies Material You.
    // v70: FlowRow — 10 circles in one SpaceBetween row
    // overflowed slab widths and squeezed labels.
    androidx.compose.foundation.layout.FlowRow(
        Modifier.fillMaxWidth().padding(top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        materialYouPalettes.forEach { (id, label, seed) ->
            val sel = prefs.materialYouPalette == id
            Column(horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.width(46.dp).clickable {
                    Haptics.toggle()
                    prefs.updateMaterialYouPalette(id)
                    prefs.updateColourScheme("materialyou") }
                    .a11ySelectable(tr(label), sel) {
                        Haptics.toggle()
                        prefs.updateMaterialYouPalette(id)
                        prefs.updateColourScheme("materialyou") }) {
                Box(Modifier.size(36.dp).clip(CircleShape) // v229 (§10.2): palette circles are 36dp
                    .then(if (seed != null)
                        Modifier.background(Color(seed))
                    else Modifier.background(Brush.linearGradient(
                        listOf(Color(0xFF7C8CFF),
                            Color(0xFF00C2A8),
                            Color(0xFFFF5B8D)))))
                    .border(if (sel) 2.dp else 1.dp,
                        if (sel) LocalDuoTheme.current.accent
                        else LocalDuoTheme.current.border,
                        CircleShape),
                    contentAlignment = Alignment.Center) {
                    if (sel) DuoGlyph("check", Color.White, 14.dp)
                }
                Text(tr(label.removePrefix("Boo(k) ")
                        .removeSuffix(" (wallpaper)")),
                    fontSize = 9.sp, maxLines = 1,
                    overflow = androidx.compose.ui.text.style
                        .TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    color = LocalDuoTheme.current.onSheet
                        .copy(alpha = .75f),
                    modifier = Modifier.padding(top = 3.dp))
            }
        }
    }
    SegmentedChoice(null,
        listOf("system" to "System", "light" to "Light",
            "dark" to "Dark"),
        prefs.materialYouMode) { prefs.updateMaterialYouMode(it) }

    SettingsGroupTitle("Frosted Glass")
    ThemeCard("Frosted Glass",
        duoTheme(when (frostedVariant) {
            "light" -> "glasslight"
            "dark" -> "glassdark"
            else -> "glass" }, systemDark = systemDark,
            backgroundTint = prefs.backgroundTint, themeMode = prefs.themeMode, reduceTransparency = prefs.reduceTransparency),
        frosted = true, selected = frostedSelected,
        modifier = Modifier.fillMaxWidth()) {
        pickFrosted(frostedVariant) }
    SegmentedChoice(null,
        listOf("system" to "System", "light" to "Light",
            "dark" to "Dark"),
        frostedVariant) { pickFrosted(it) }
    // v215 (audit E2, canonical wording): the Frosted
    // Glass explanatory line, identical in every app.
    Text(tr("Sheets stay near-opaque under Frosted Glass so text never bleeds through the page."),
        color = LocalDuoTheme.current.onSheet.copy(alpha = .65f),
        fontSize = 12.sp,
        modifier = Modifier.padding(top = 6.dp))

    BackgroundTintSlider(prefs, systemDark)
}

/**
 * v70 (Barney): "give a slider to set the background tint
 * to white or black but keep in mind the text not to blend
 * in on it." One slider white <-> clear (centre detent)
 * <-> black over the wallpaper, live preview strip with
 * sample clock text in the auto-contrast colour, applies
 * live to the whole launcher. Until first moved it sits
 * at the current scheme's designed wash strength and
 * nothing changes; Reset returns to scheme default.
 */
@Composable
fun BackgroundTintSlider(prefs: Prefs, systemDark: Boolean) {
    val theme = LocalDuoTheme.current
    val schemeTheme = duoTheme(prefs.colourScheme,
        systemDark = systemDark)
    val value = prefs.backgroundTint
        ?: defaultBackgroundTint(schemeTheme)
    val preview = applyBackgroundTint(schemeTheme, value)
    SettingsGroupTitle("Background tint")
    // Live preview: sample wallpaper + tint + sample text.
    Box(Modifier.fillMaxWidth().height(74.dp)
        .clip(RoundedCornerShape(16.dp))
        .background(Brush.linearGradient(listOf(
            Color(0xFF3A5F8A), Color(0xFF7A4A6E),
            Color(0xFF2E6E5E))))
        .border(1.dp, theme.border, RoundedCornerShape(16.dp))) {
        Box(Modifier.matchParentSize().background(
            Brush.verticalGradient(listOf(preview.scrimTop,
                preview.scrimMid, preview.scrimBottom))))
        Column(Modifier.matchParentSize()
            .padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text("11:29", color = preview.homeText,
                fontSize = 24.sp, fontWeight = FontWeight.Light,
                style = homeTextStyle(preview))
            Text(tr("App Library"),
                color = preview.homeDim, fontSize = 12.sp,
                style = homeTextStyle(preview))
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 6.dp)) {
        Text(tr(when {
                value < -0.02f -> "White"
                value > 0.02f -> "Black"
                else -> "No tint" }) +
            if (kotlin.math.abs(value) >= 0.02f)
                " ${(kotlin.math.abs(value) * 100).toInt()}%"
            else "",
            color = theme.onSheet, fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f))
        if (prefs.backgroundTint != null)
            androidx.compose.material3.TextButton(
                onClick = { prefs.updateBackgroundTint(null) }) {
                Text(tr("Reset"), color = theme.link) }
    }
    DuoSlider(
        value = value,
        onValueChange = { v ->
            // Centre detent: snap to clear near 0.
            prefs.updateBackgroundTint(
                if (kotlin.math.abs(v) < 0.04f) 0f else v) },
        valueRange = -1f..1f,
        modifier = Modifier.fillMaxWidth())
    Row(Modifier.fillMaxWidth()) {
        Text(tr("White"), color = theme.onSheet.copy(alpha = .65f),
            fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(tr("No tint"), color = theme.onSheet.copy(alpha = .65f),
            fontSize = 12.sp, textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f))
        Text(tr("Black"), color = theme.onSheet.copy(alpha = .65f),
            fontSize = 12.sp, textAlign = TextAlign.End,
            modifier = Modifier.weight(1f))
    }
}
