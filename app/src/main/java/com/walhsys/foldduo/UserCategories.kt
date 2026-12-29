package com.walhsys.foldduo

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import java.util.Base64

/**
 * v63 (Barney): user category overrides + custom categories.
 *
 * Identity model: a category is its display name. Built-ins
 * are [Categories.all]; custom categories are user-named and
 * stored with a glyph + colour. An override maps an app key
 * (package/class, see appKey) to a category name and wins
 * over the automatic categorisation in [Categories]. The
 * effective category is baked into AppEntry.category at load
 * time (loadApps reads the overrides), so the Library,
 * search chips, settings and menus all agree without each
 * surface re-deriving it. Renaming a custom category
 * migrates overrides + drag order; deleting one drops its
 * overrides so its apps fall back to automatic.
 */
/**
 * v65 (Barney): icon and colour are OPTIONAL, never
 * enforced. glyph "" = no icon (tile shows the app
 * cluster like a built-in, no badge by the label);
 * colour -1 = no colour (theme default label). Existing
 * v63/v64 categories keep their chosen glyph/colour and
 * can be cleared back to None in the editor.
 */
data class CustomCategory(
    val name: String,
    val glyph: String = "",
    val colour: Int = -1
)

/** Glyphs offered in the custom-category editor (DuoGlyph kinds). */
val customCategoryGlyphs = listOf(
    "folder", "star", "sparkle", "layout", "apps",
    "news", "calendar", "lock", "widget", "ai")

/** Colour choices, same family as the chip palette. */
val customCategoryColours = listOf(
    Color(0xFF7C8CFF), Color(0xFF00C2A8), Color(0xFF9B7CFF),
    Color(0xFF4DA3FF), Color(0xFFFF5B8D), Color(0xFFFFB454),
    Color(0xFF2FB9E8), Color(0xFF66BB6A))

/** Chosen colour, or null when the user picked None. */
fun customCategoryColourOrNull(c: CustomCategory): Color? =
    if (c.colour < 0) null
    else customCategoryColours[c.colour.mod(customCategoryColours.size)]

private val reservedCategoryNames = setOf(
    "suggested", "hidden apps", "automatic", "apps",
    "settings", "search", "categories", "all categories")

/**
 * Pure validation for a new/renamed custom category name.
 * Returns the trimmed name, or null when invalid: blank,
 * over 24 chars, contains a comma/newline (the drag-order
 * encoding is comma-joined), or collides case-insensitively
 * with a built-in, an existing custom category (other than
 * [renamingFrom] itself) or a reserved chrome label.
 */
fun validCustomCategoryName(
    raw: String,
    existingCustom: List<CustomCategory>,
    renamingFrom: String? = null
): String? {
    val name = raw.trim()
    if (name.isEmpty() || name.length > 24) return null
    if (name.any { it == ',' || it == '\n' || it == '\t' }) return null
    val lower = name.lowercase()
    if (lower in reservedCategoryNames) return null
    if (Categories.all.any { it.lowercase() == lower }) return null
    if (existingCustom.any {
            it.name.lowercase() == lower && it.name != renamingFrom
        }) return null
    return name
}

// ---- persistence encoding (pure, unit-tested) ----
// Custom categories: one per line, glyph \t colour \t
// base64url(name). Overrides: one per line,
// base64url(appKey) \t base64url(categoryName). Base64 so
// user names/keys can contain any punctuation safely.

private fun b64(s: String): String =
    Base64.getUrlEncoder().withoutPadding()
        .encodeToString(s.toByteArray(Charsets.UTF_8))

private fun unb64(s: String): String? = try {
    String(Base64.getUrlDecoder().decode(s), Charsets.UTF_8)
} catch (e: Exception) { null }

fun encodeCustomCategories(list: List<CustomCategory>): String =
    list.joinToString("\n") {
        "${it.glyph}\t${it.colour}\t${b64(it.name)}"
    }

fun decodeCustomCategories(raw: String?): List<CustomCategory> =
    (raw ?: "").split("\n").mapNotNull { line ->
        val parts = line.split("\t")
        if (parts.size != 3) return@mapNotNull null
        val name = unb64(parts[2])?.takeIf { it.isNotBlank() }
            ?: return@mapNotNull null
        CustomCategory(
            name,
            parts[0].takeIf { it in customCategoryGlyphs } ?: "",
            parts[1].toIntOrNull() ?: -1)
    }.distinctBy { it.name.lowercase() }

fun encodeCategoryOverrides(map: Map<String, String>): String =
    map.entries.joinToString("\n") { "${b64(it.key)}\t${b64(it.value)}" }

fun decodeCategoryOverrides(raw: String?): Map<String, String> =
    (raw ?: "").split("\n").mapNotNull { line ->
        val parts = line.split("\t")
        if (parts.size != 2) return@mapNotNull null
        val key = unb64(parts[0])?.takeIf { it.isNotBlank() }
            ?: return@mapNotNull null
        val cat = unb64(parts[1])?.takeIf { it.isNotBlank() }
            ?: return@mapNotNull null
        key to cat
    }.toMap()

/** Read overrides straight from prefs (loadApps path). */
fun categoryOverridesFromPrefs(context: Context): Map<String, String> =
    decodeCategoryOverrides(
        context.getSharedPreferences("foldduo", Context.MODE_PRIVATE)
            .getString("categoryOverridesV63", ""))

/**
 * v231 (S2): the overrides the Library actually
 * applies — the local map unioned with the fleet
 * fold's category corrections. The fold's act in
 * force decides for its item: a CATEGORY_CORRECTION
 * sets the override, an ALLOW_AGAIN lifts it; an
 * item the fold has never spoken about keeps its
 * local entry. That IS last-writer-wins across the
 * union: since v231 every local act writes through
 * to the fold in the same beat (Prefs.setCategory-
 * Override and its rename/delete/uninstall
 * siblings), a local entry with no fold act can
 * only be a pre-v231 act — older than any fold act
 * by construction — and this device's own newer
 * acts are IN the fold, so the fold's winner is
 * never older than the local word it overrides.
 * Manual override still wins over the automatic
 * categoriser and persists — the settled rule; the
 * fold only decides WHICH manual override stands.
 * Pure over (local map, folded state); executed by
 * V231Test.
 */
fun categoryOverridesWithFold(
        local: Map<String, String>,
        state: List<com.walhsys.bookcore.sync
            .ExplicitFeedback>):
        Map<String, String> {
    val out = local.toMutableMap()
    for (act in state) {
        if (act.subjectKind !=
                com.walhsys.bookcore.sync
                    .FeedbackSubjectKind.PACKAGE)
            continue
        when (act.action) {
            com.walhsys.bookcore.sync.FeedbackAction
                .CATEGORY_CORRECTION ->
                act.correctedCategory?.let {
                    out[act.subject] = it }
            com.walhsys.bookcore.sync.FeedbackAction
                .ALLOW_AGAIN -> out.remove(act.subject)
            else -> { }
        }
    }
    return out
}

/** The applied overrides, read live: local prefs
 *  unioned with the fleet fold (see
 *  [categoryOverridesWithFold]). A fold fault
 *  degrades to the local map alone — the Library
 *  never fails to open over a sync store. */
fun effectiveCategoryOverrides(
        context: Context): Map<String, String> {
    val local = categoryOverridesFromPrefs(context)
    val state = try {
        fleetFeedbackStateCached(BookSyncStore(context))
    } catch (e: Throwable) { emptyList() }
    if (state.isEmpty()) return local
    return categoryOverridesWithFold(local, state)
}

/** Built-in glyph per category, for picker/settings rows. */
fun builtinCategoryGlyph(category: String): String = when (category) {
    "Social" -> "apps"; "Media" -> "news"; "Games" -> "sparkle"
    "Shopping" -> "folder"; "Food & Drink" -> "star"
    "Finance" -> "lock"; "Travel" -> "layout"; "Health" -> "ai"
    "Productivity" -> "calendar"; "Tools" -> "widget"
    "System" -> "gear"; else -> "folder"
}

// ---- UI ----

@Composable
private fun CategoryRow(
    glyph: String?, colour: Color?, label: String,
    subtitle: String? = null, selected: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    val theme = LocalDuoTheme.current
    Row(verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) theme.accent.copy(alpha = .16f)
                        else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp)
            // v136: non-merged (trailing delete keeps
            // its own stop); selected state announced.
            .a11yButton(
                label = a11yJoinDescription(
                    listOf(label, subtitle)),
                selected = selected) {
                onClick() }) {
        val rowColour = colour ?: theme.accent
        Surface(shape = CircleShape,
            color = rowColour.copy(alpha = .22f),
            modifier = Modifier.size(36.dp)) {
            Box(contentAlignment = Alignment.Center) {
                // No icon chosen: category initial, so the
                // row never implies an enforced glyph.
                if (glyph.isNullOrEmpty()) Text(
                    label.take(1).uppercase(),
                    color = rowColour, fontSize = 15.sp,
                    fontWeight = FontWeight.Bold)
                else DuoGlyph(glyph, rowColour, 18.dp)
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = theme.onSheet, fontSize = 15.sp,
                modifier = Modifier.a11yClear(),
                fontWeight = if (selected) FontWeight.SemiBold
                             else FontWeight.Normal,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle,
                color = theme.onSheet.copy(alpha = .6f), fontSize = 12.sp,
                modifier = Modifier.a11yClear(),
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (selected) DuoGlyph("check", theme.accent, 18.dp)
        trailing?.invoke()
    }
}

/**
 * "Move to category" picker: Automatic (with the automatic
 * category named), every built-in, every custom category,
 * and "+ New category" which creates one and moves the app
 * straight into it. Current effective category is checked.
 */
@Composable
fun MoveToCategoryDialog(app: AppEntry, prefs: Prefs,
                         onDismiss: () -> Unit) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var creating by remember { mutableStateOf(false) }
    val override = prefs.categoryOverrides[appKey(app)]
    val autoName = app.autoCategory.ifBlank { app.category }
    fun done(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        onDismiss()
    }
    if (creating) {
        CustomCategoryEditorDialog(
            prefs = prefs, existing = null,
            onDismiss = { creating = false },
            onSaved = { created ->
                prefs.setCategoryOverride(app, created.name)
                creating = false
                done(app.label + " → " + created.name)
            })
        return
    }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = theme.sheetSolid, // v229 (§8 dialog tier)
            shadowElevation = 18.dp,
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)
                .border(1.dp, theme.border, RoundedCornerShape(28.dp))) {
            Column(Modifier.padding(18.dp)
                .verticalScrollWithEdgeFade()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val icon = app.displayIcon(
                        LocalIconScope.current, "library")
                    if (icon != null) Image(icon, null,
                        Modifier.size(44.dp).clip(currentIconShape()))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr("Move to category"),
                            color = theme.onSheet, fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold)
                        Text(app.label,
                            color = theme.onSheet.copy(alpha = .6f),
                            fontSize = 13.sp, maxLines = 1,
                            overflow = TextOverflow.Ellipsis)
                    }
                    Box(Modifier.width(48.dp).height(34.dp)
                        .clickable { onDismiss() }
                        .a11yMergedButton(tr("Close")) {
                            onDismiss() },
                        contentAlignment = Alignment.CenterEnd) {
                        Surface(shape = CircleShape, color = theme.chipBg,
                            modifier = Modifier.size(34.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                DuoGlyph("close",
                                    theme.onSheet.copy(alpha = .8f), 16.dp)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                CategoryRow("refresh", theme.accent, tr("Automatic"),
                    subtitle = tr(autoName),
                    selected = override == null) {
                    prefs.setCategoryOverride(app, null)
                    done(app.label + " → " + tr(autoName))
                }
                Categories.all.forEach { cat ->
                    CategoryRow(builtinCategoryGlyph(cat), bookTint(cat),
                        tr(cat), selected = override == cat) {
                        prefs.setCategoryOverride(app, cat)
                        done(app.label + " → " + tr(cat))
                    }
                }
                prefs.customCategories.forEach { custom ->
                    CategoryRow(custom.glyph.ifEmpty { null },
                        customCategoryColourOrNull(custom), custom.name,
                        selected = override == custom.name) {
                        prefs.setCategoryOverride(app, custom.name)
                        done(app.label + " → " + custom.name)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(1.dp)
                    .background(theme.onSheet.copy(alpha = .10f)))
                Spacer(Modifier.height(6.dp))
                CategoryRow("pagePlus", theme.accent,
                    tr("New category")) { creating = true }
            }
        }
    }
}

/** "None" option circle (diagonal slash) for the optional
 *  icon/colour pickers — v65: neither is enforced. */
@Composable
private fun NoneOptionCircle(selected: Boolean, size: androidx.compose.ui.unit.Dp,
                             onClick: () -> Unit) {
    val theme = LocalDuoTheme.current
    Surface(shape = CircleShape,
        color = if (selected) theme.accent.copy(alpha = .20f)
                else theme.chipBg,
        modifier = Modifier.size(size)
            .border(if (selected) 2.dp else 1.dp,
                if (selected) theme.accent else theme.border,
                CircleShape)
            .clickable { onClick() }
            .a11ySelectable(tr("None"), selected) {
                onClick() }) {
        Box(contentAlignment = Alignment.Center) {
            Box(Modifier.width(size * 0.55f).height(2.dp)
                .rotate(-45f)
                .background(if (selected) theme.accent
                            else theme.onSheet.copy(alpha = .55f),
                    RoundedCornerShape(50)))
        }
    }
}

/** Create / edit a custom category: name, optional icon,
 *  optional colour (both default None for new categories). */
@Composable
fun CustomCategoryEditorDialog(
    prefs: Prefs, existing: CustomCategory?,
    onDismiss: () -> Unit, onSaved: (CustomCategory) -> Unit
) {
    val theme = LocalDuoTheme.current
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var glyph by remember {
        mutableStateOf(existing?.glyph?.ifEmpty { null }) }
    var colour by remember {
        mutableStateOf(existing?.colour?.takeIf { it >= 0 }) }
    var error by remember { mutableStateOf<String?>(null) }
    val chosenColour = colour?.let {
        customCategoryColours[it.mod(customCategoryColours.size)] }
    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(28.dp), color = theme.sheetSolid, // v229 (§8 dialog tier)
            shadowElevation = 18.dp,
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp)
                .border(1.dp, theme.border, RoundedCornerShape(28.dp))) {
            Column(Modifier.padding(18.dp)
                .verticalScrollWithEdgeFade()) {
                Text(tr(if (existing == null) "New category"
                        else "Edit category"),
                    color = theme.onSheet, fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                // Live preview exactly as the Library tile
                // label will read: badge only when an icon is
                // chosen, label tinted only when a colour is.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (glyph != null) {
                        val badgeColour = chosenColour ?: theme.accent
                        Surface(shape = CircleShape,
                            color = badgeColour.copy(alpha = .22f),
                            modifier = Modifier.size(40.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                DuoGlyph(glyph!!, badgeColour, 20.dp)
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                    }
                    Text(name.trim().ifBlank { tr("Category name") },
                        color = chosenColour ?: theme.onSheet,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text(tr("Category name")) },
                    singleLine = true,
                    isError = error != null,
                    modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!,
                    color = Color(0xFFFF9D97), fontSize = 13.sp,
                    modifier = Modifier.padding(top = 6.dp))
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Icon"),
                        color = theme.onSheet.copy(alpha = .7f),
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(8.dp))
                    Text(if (glyph == null) tr("None") else "",
                        color = theme.accent, fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
                // None first, then glyphs; fixed-size circles
                // in wrapped rows so nothing is squeezed.
                (listOf<String?>(null) + customCategoryGlyphs)
                    .chunked(6).forEach { rowGlyphs ->
                    Row(horizontalArrangement =
                            Arrangement.spacedBy(7.dp),
                        modifier = Modifier.padding(bottom = 7.dp)) {
                        rowGlyphs.forEach { g ->
                            if (g == null) NoneOptionCircle(
                                glyph == null, 42.dp) { glyph = null }
                            else {
                                val sel = glyph == g
                                Surface(shape = CircleShape,
                                    color = if (sel)
                                        theme.accent.copy(alpha = .20f)
                                        else theme.chipBg,
                                    modifier = Modifier.size(42.dp)
                                        .border(if (sel) 2.dp else 1.dp,
                                            if (sel) theme.accent
                                            else theme.border, CircleShape)
                                        .clickable { glyph = g }
                                        .a11ySelectable(
                                            tr("Icon") + " " + g,
                                            sel) { glyph = g }) {
                                    Box(contentAlignment =
                                            Alignment.Center) {
                                        DuoGlyph(g,
                                            if (sel) theme.accent
                                            else theme.onSheet, 20.dp)
                                    }
                                }
                            }
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("Colour"),
                        color = theme.onSheet.copy(alpha = .7f),
                        fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.width(8.dp))
                    Text(if (colour == null) tr("None") else "",
                        color = theme.accent, fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(8.dp))
                // v65 root cause of the pill-shaped last
                // swatch: 8x36dp + spacing overflowed the
                // dialog width and Row squeezed the last
                // child. Wrapped rows of equal circles now.
                (listOf<Int?>(null) +
                    customCategoryColours.indices.toList())
                    .chunked(5).forEach { rowColours ->
                    Row(horizontalArrangement =
                            Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 8.dp)) {
                        rowColours.forEach { i ->
                            if (i == null) NoneOptionCircle(
                                colour == null, 40.dp) { colour = null }
                            else {
                                val c = customCategoryColours[i]
                                val sel = colour == i
                                Box(Modifier.size(40.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(if (sel) 3.dp else 1.dp,
                                        if (sel) theme.onSheet
                                        else theme.border, CircleShape)
                                    .clickable { colour = i }
                                    .a11ySelectable(
                                        tr("Colour") + " ${i + 1}",
                                        sel) { colour = i },
                                    contentAlignment =
                                        Alignment.Center) {
                                    if (sel) DuoGlyph("check",
                                        Color.White, 16.dp)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDismiss) {
                        Text(tr("Cancel"), color = theme.onSheet) }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        val valid = validCustomCategoryName(
                            name, prefs.customCategories,
                            renamingFrom = existing?.name)
                        if (valid == null) {
                            error = if (name.isBlank())
                                tr("Enter a category name.")
                            else tr("That name is already used.")
                        } else {
                            val saved = CustomCategory(
                                valid, glyph ?: "", colour ?: -1)
                            if (existing == null)
                                prefs.addCustomCategory(saved)
                            else prefs.updateCustomCategory(
                                existing.name, saved)
                            onSaved(saved)
                        }
                    }, shape = RoundedCornerShape(50)) {
                        Text(tr("Save")) }
                }
            }
        }
    }
}

/**
 * Settings > App Library > Categories & sorting section:
 * custom categories (add / edit / delete) and the list of
 * apps the user has moved, each tappable to move again or
 * back to Automatic.
 */
@Composable
fun CategoriesSettingsSection(prefs: Prefs) {
    val context = LocalContext.current
    val theme = LocalDuoTheme.current
    var editing by remember { mutableStateOf<CustomCategory?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<CustomCategory?>(null) }
    var movingApp by remember { mutableStateOf<AppEntry?>(null) }
    // Overrides list needs app labels/icons; follow the same
    // inventory generation every other surface observes.
    var apps by remember {
        mutableStateOf<List<AppEntry>>(AppCache.apps ?: emptyList()) }
    LaunchedEffect(AppCache.generation) {
        apps = kotlinx.coroutines.withContext(
            kotlinx.coroutines.Dispatchers.IO) {
            refreshAppsIfStale(context) }
    }
    val moved = remember(apps, prefs.categoryOverrides) {
        apps.filter { appKey(it) in prefs.categoryOverrides }
            .sortedBy { it.label.lowercase() } }

    Spacer(Modifier.height(14.dp))
    Text(tr("Your categories"), color = theme.onSheet,
        fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    if (prefs.customCategories.isEmpty()) Text(
        tr("No custom categories yet."),
        color = theme.onSheet.copy(alpha = .65f), fontSize = 13.sp,
        modifier = Modifier.padding(vertical = 6.dp))
    prefs.customCategories.forEach { custom ->
        val count = apps.count { it.category == custom.name }
        CategoryRow(custom.glyph.ifEmpty { null },
            customCategoryColourOrNull(custom),
            custom.name,
            subtitle = "$count " + tr("apps"),
            trailing = {
                Surface(shape = CircleShape, color = theme.chipBg,
                    modifier = Modifier.size(32.dp)
                        .clickable { deleting = custom }
                        .a11yMergedButton(
                            tr("Delete category") + " " +
                                custom.name) {
                            deleting = custom }) {
                    Box(contentAlignment = Alignment.Center) {
                        DuoGlyph("close", Color(0xFFFF9D97), 14.dp)
                    }
                }
            }) { editing = custom }
    }
    Spacer(Modifier.height(6.dp))
    OutlinedButton(onClick = { creating = true },
        shape = RoundedCornerShape(50)) {
        Text(tr("Add category"), color = theme.onSheet) }
    Text(tr("Built-in categories can't be deleted."),
        color = theme.onSheet.copy(alpha = .6f), fontSize = 12.sp,
        modifier = Modifier.padding(top = 8.dp))

    Spacer(Modifier.height(16.dp))
    Text(tr("Moved apps"), color = theme.onSheet,
        fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
    if (moved.isEmpty()) Text(
        tr("No apps moved yet. Long-press an app and choose Move to category."),
        color = theme.onSheet.copy(alpha = .65f), fontSize = 13.sp,
        modifier = Modifier.padding(vertical = 6.dp))
    moved.forEach { app ->
        Row(verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { movingApp = app }
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .a11yMergedButton(a11yJoinDescription(listOf(
                    app.label, tr("Move to category")))) {
                    movingApp = app }) {
            val icon = app.displayIcon(LocalIconScope.current, "library")
            if (icon != null) Image(icon, null,
                Modifier.size(38.dp).clip(currentIconShape()))
            else Box(Modifier.size(38.dp).clip(currentIconShape())
                .background(theme.iconBg),
                contentAlignment = Alignment.Center) {
                Text(app.label.take(1), color = theme.onSheet,
                    fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(app.label, color = theme.onSheet, fontSize = 15.sp,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text((prefs.categoryOverrides[appKey(app)]?.let {
                        if (it in Categories.all) tr(it) else it
                    } ?: "") + "  ·  " + tr("Automatic") + ": " +
                    tr(app.autoCategory.ifBlank { app.category }),
                    color = theme.onSheet.copy(alpha = .6f),
                    fontSize = 12.sp, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            }
            DuoGlyph("chevron", theme.onSheet.copy(alpha = .5f), 16.dp)
        }
    }

    if (creating) CustomCategoryEditorDialog(prefs, null,
        onDismiss = { creating = false },
        onSaved = { creating = false })
    editing?.let { custom ->
        CustomCategoryEditorDialog(prefs, custom,
            onDismiss = { editing = null },
            onSaved = { editing = null })
    }
    deleting?.let { custom ->
        AlertDialog(onDismissRequest = { deleting = null },
        containerColor = LocalDuoTheme.current.sheetSolid,
        titleContentColor = LocalDuoTheme.current.onSheet,
        textContentColor = LocalDuoTheme.current.onSheet,
        shape = RoundedCornerShape(28.dp),
            title = { Text(tr("Delete category")) },
            text = { Text(custom.name + "\n" +
                tr("Apps in it go back to their automatic category.")) },
            confirmButton = {
                TextButton(onClick = {
                    prefs.deleteCustomCategory(custom.name)
                    deleting = null
                }) { Text(tr("Delete"), color = Color(0xFFFF9D97)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) {
                    Text(tr("Cancel")) }
            })
    }
    movingApp?.let { app ->
        MoveToCategoryDialog(app, prefs) { movingApp = null }
    }
}
