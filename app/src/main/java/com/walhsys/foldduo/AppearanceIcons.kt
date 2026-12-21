package com.walhsys.foldduo

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * v54 Appearance -> icons (Barney): original / Material You themed
 * icons / third-party icon packs, the Material You colour-scheme
 * menu (system dynamic or seed palette, light/dark/system), and
 * the Material You notification-dot colour that follows it.
 * Separate file so SettingsScreen stays under the dex register
 * limit. Defaults unchanged: original icons, system palette.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IconStyleSettings(prefs: Prefs) {
    val theme = LocalDuoTheme.current
    val context = LocalContext.current
    Spacer(Modifier.height(14.dp))
    VisualChoice("Icon style",
        listOf("original" to "Original",
            "materialyou" to "Material You",
            "pack" to "Icon pack"),
        prefs.iconStyle, columns = 3,
        preview = { IconStylePreview(it) }) {
        prefs.updateIconStyle(it) }
    // v58 (Barney): icon shapes, visual preview cards.
    VisualChoice("Icon shape", iconShapeOptions,
        prefs.iconShape, columns = 3,
        preview = { IconShapePreview(it) }) {
        prefs.updateIconShape(it) }
    if (prefs.iconStyle != "original") {
        // v55 (Barney): chosen icons on home pages only, or the
        // whole launcher.
        VisualChoice("Use chosen icons",
            listOf("home" to "Home pages only",
                "whole" to "Whole launcher"),
            prefs.iconScope, columns = 2,
            preview = { ScopePreview(it) }) {
            prefs.updateIconScope(it) }
        Text(if (prefs.iconScope == "home")
            tr("Library, search and suggestions keep originals.")
            else tr("Chosen icons everywhere."),
            color = theme.onSheet.copy(alpha = .68f), fontSize = 12.sp)
    }
    Text(when (prefs.iconStyle) {
        "materialyou" -> tr("Apps without a themed layer keep their original icon.")
        "pack" -> tr("Apps the pack does not cover keep their original icon.")
        else -> ""
    }, color = theme.onSheet.copy(alpha = .68f), fontSize = 12.sp)

    if (prefs.iconStyle == "pack") {
        var packs by remember {
            mutableStateOf<List<IconPackInfo>?>(null) }
        LaunchedEffect(Unit) {
            packs = withContext(Dispatchers.IO) {
                discoverIconPacks(context) }
        }
        Spacer(Modifier.height(10.dp))
        Text(tr("Icon pack"), color = theme.onSheet, fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold)
        when {
            packs == null -> Text(tr("Looking for installed icon packs…"),
                color = theme.onSheet.copy(alpha = .68f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp))
            packs!!.isEmpty() -> Text(
                tr("No icon packs found."),
                color = theme.onSheet.copy(alpha = .68f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp))
            else -> packs!!.forEach { pack ->
                val selected = prefs.iconPackPackage == pack.packageName
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected)
                            theme.accent.copy(alpha = .18f)
                            else theme.chipBg)
                        .border(if (selected) 1.5.dp else 1.dp,
                            if (selected) theme.accent else theme.border,
                            RoundedCornerShape(18.dp))
                        .clickable {
                            Haptics.toggle()
                            prefs.updateIconPackPackage(pack.packageName)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .a11ySelectable(pack.label, selected) {
                            Haptics.toggle()
                            prefs.updateIconPackPackage(
                                pack.packageName) }) {
                    if (pack.icon != null) Image(pack.icon, pack.label,
                        Modifier.size(36.dp)
                            .clip(currentIconShape()))
                    else Box(Modifier.size(36.dp)
                        .clip(currentIconShape())
                        .background(theme.iconBg),
                        contentAlignment = Alignment.Center) {
                        Text(pack.label.take(1), color = theme.onSheet,
                            fontWeight = FontWeight.Bold) }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(pack.label, color = theme.onSheet,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold)
                        Text(pack.packageName,
                            color = theme.onSheet.copy(alpha = .6f),
                            fontSize = 11.sp)
                    }
                    if (selected) DuoGlyph("check", theme.accent, 20.dp)
                }
            }
        }
        if (prefs.iconPackPackage.isNotBlank() &&
            packs?.none { it.packageName == prefs.iconPackPackage } == true)
            Text(tr("Selected pack is no longer installed — original icons are showing until you pick another."),
                color = theme.link, fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp))
    }

    Spacer(Modifier.height(14.dp))
    Text(tr("Material You colour scheme"), color = theme.onSheet,
        fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 10.dp)) {
        materialYouPalettes.forEach { (id, label, seed) ->
            val selected = prefs.materialYouPalette == id
            Surface(shape = RoundedCornerShape(50),
                color = if (selected) theme.accent.copy(alpha = .22f)
                    else theme.chipBg,
                modifier = Modifier
                    .border(if (selected) 1.5.dp else 1.dp,
                        if (selected) theme.accent else theme.border,
                        RoundedCornerShape(50))
                    .clickable {
                        if (!selected) Haptics.toggle()
                        prefs.updateMaterialYouPalette(id)
                    }
                    .a11ySelectable(tr(label), selected) {
                        if (!selected) Haptics.toggle()
                        prefs.updateMaterialYouPalette(id) }) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(
                        horizontal = 12.dp, vertical = 8.dp)) {
                    Box(Modifier.size(18.dp).clip(CircleShape)
                        .then(if (seed != null)
                            Modifier.background(Color(seed))
                        else Modifier.background(Brush.linearGradient(
                            listOf(Color(0xFF7C8CFF),
                                Color(0xFF00C2A8),
                                Color(0xFFFF5B8D)))))
                        .border(1.dp, theme.border, CircleShape))
                    Spacer(Modifier.width(8.dp))
                    Text(tr(label), color = theme.onSheet, fontSize = 13.sp,
                        fontWeight = if (selected)
                            FontWeight.SemiBold else FontWeight.Normal)
                }
            }
        }
    }
    SegmentedChoice("Material You appearance",
        listOf("system" to "System",
            "light" to "Light", "dark" to "Dark"),
        prefs.materialYouMode) { prefs.updateMaterialYouMode(it) }
}

/** Sample icon in a shape, for the shape picker. */
@Composable
fun IconShapePreview(shapeId: String) {
    val theme = LocalDuoTheme.current
    Box(Modifier.size(44.dp).clip(iconShapeOf(shapeId))
        .background(Brush.linearGradient(listOf(
            Color(0xFF5B6CFF), Color(0xFF00C2A8)))),
        contentAlignment = Alignment.Center) {
        Text("B", color = Color.White, fontSize = 20.sp,
            fontWeight = FontWeight.Bold)
    }
}
