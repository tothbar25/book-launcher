package com.walhsys.foldduo

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import org.xmlpull.v1.XmlPullParser
import java.io.InputStream

/**
 * v54 icon styles (Barney): original / Material You themed icons /
 * third-party icon packs, plus a Material You colour-scheme menu
 * (system dynamic palette or a seed palette, light/dark/system).
 *
 * Everything is opt-in: the default stays the original icons and the
 * Boo(k) Dark scheme. Themed icons use the app's monochrome adaptive
 * layer (Android 13+) tinted with the chosen palette; apps without a
 * monochrome layer keep their original icon (said plainly in
 * Settings). Icon packs are discovered through the standard
 * ADW/GO/Nova theme intents and their appfilter.xml is parsed
 * (component -> drawable, plus scale/iconback/iconupon/iconmask for
 * apps the pack does not cover). Malformed packs fall back to the
 * original icon, never a crash, and parsing happens once per pack on
 * the icon-loading IO threads.
 */

/** Seed palettes for the Material You scheme menu. "system" = the
 *  wallpaper-derived dynamic palette (seed null). */
val materialYouPalettes: List<Triple<String, String, Int?>> = listOf(
    Triple("system", "System (wallpaper)", null),
    Triple("indigo", "Boo(k) Indigo", 0xFF5B6CFF.toInt()),
    Triple("teal", "Teal", 0xFF00A896.toInt()),
    Triple("purple", "Purple", 0xFF8E5BFF.toInt()),
    Triple("pink", "Pink", 0xFFFF5B8D.toInt()),
    Triple("blue", "Blue", 0xFF2F7CFF.toInt()),
    Triple("green", "Green", 0xFF3FA34D.toInt()),
    Triple("orange", "Orange", 0xFFFF8A3D.toInt()),
    Triple("red", "Red", 0xFFE5484D.toInt()),
    Triple("mono", "Mono", 0xFF8A8A92.toInt()))

fun materialYouSeed(paletteId: String): Int? =
    materialYouPalettes.firstOrNull { it.first == paletteId }?.third

/** ARGB with HSV adjusted: keep hue, scale saturation, set value.
 *  Pure maths (no android.graphics.Color) so it is unit-testable. */
fun toneArgb(argb: Int, saturationScale: Float, value: Float): Int {
    val r = ((argb shr 16) and 0xFF) / 255f
    val g = ((argb shr 8) and 0xFF) / 255f
    val b = (argb and 0xFF) / 255f
    val max = maxOf(r, g, b); val min = minOf(r, g, b)
    val delta = max - min
    var hue = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * ((b - r) / delta + 2f)
        else -> 60f * ((r - g) / delta + 4f)
    }
    if (hue < 0f) hue += 360f
    val sat = if (max == 0f) 0f else delta / max
    val s2 = (sat * saturationScale).coerceIn(0f, 1f)
    val v2 = value.coerceIn(0f, 1f)
    val c = v2 * s2
    val x = c * (1f - kotlin.math.abs((hue / 60f) % 2f - 1f))
    val m = v2 - c
    val (rr, gg, bb) = when {
        hue < 60f -> Triple(c, x, 0f)
        hue < 120f -> Triple(x, c, 0f)
        hue < 180f -> Triple(0f, c, x)
        hue < 240f -> Triple(0f, x, c)
        hue < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    fun ch(v: Float) = ((v + m) * 255f).toInt().coerceIn(0, 255)
    return (0xFF shl 24) or (ch(rr) shl 16) or (ch(gg) shl 8) or ch(bb)
}

/** Tonal roles derived from a seed, Material You style. Pure. */
data class MaterialYouTones(
    val primary: Int, val onPrimary: Int,
    val primaryContainer: Int, val onPrimaryContainer: Int,
    val surface: Int, val onSurface: Int,
    val surfaceContainer: Int, val surfaceContainerHigh: Int,
    val background: Int, val outline: Int, val dark: Boolean)

fun materialYouTones(seed: Int, dark: Boolean): MaterialYouTones =
    if (dark) MaterialYouTones(
        primary = toneArgb(seed, 0.55f, 0.92f),
        onPrimary = toneArgb(seed, 0.85f, 0.22f),
        primaryContainer = toneArgb(seed, 0.70f, 0.36f),
        onPrimaryContainer = toneArgb(seed, 0.45f, 0.95f),
        surface = toneArgb(seed, 0.28f, 0.10f),
        onSurface = toneArgb(seed, 0.10f, 0.92f),
        surfaceContainer = toneArgb(seed, 0.32f, 0.16f),
        surfaceContainerHigh = toneArgb(seed, 0.36f, 0.22f),
        background = toneArgb(seed, 0.30f, 0.07f),
        outline = toneArgb(seed, 0.30f, 0.55f), dark = true)
    else MaterialYouTones(
        primary = toneArgb(seed, 0.95f, 0.72f),
        onPrimary = 0xFFFFFFFF.toInt(),
        primaryContainer = toneArgb(seed, 0.38f, 0.95f),
        onPrimaryContainer = toneArgb(seed, 0.90f, 0.28f),
        surface = toneArgb(seed, 0.10f, 0.99f),
        onSurface = toneArgb(seed, 0.35f, 0.14f),
        surfaceContainer = toneArgb(seed, 0.16f, 0.95f),
        surfaceContainerHigh = toneArgb(seed, 0.22f, 0.91f),
        background = toneArgb(seed, 0.12f, 0.98f),
        outline = toneArgb(seed, 0.30f, 0.55f), dark = false)

/** Compose ColorScheme for a seed palette (launcher surfaces). */
fun seedColorScheme(seed: Int, dark: Boolean): ColorScheme {
    val t = materialYouTones(seed, dark)
    fun c(argb: Int) = Color(argb)
    return if (dark) darkColorScheme(
        primary = c(t.primary), onPrimary = c(t.onPrimary),
        primaryContainer = c(t.primaryContainer),
        onPrimaryContainer = c(t.onPrimaryContainer),
        secondary = c(t.primary), onSecondary = c(t.onPrimary),
        surface = c(t.surface), onSurface = c(t.onSurface),
        surfaceVariant = c(t.surfaceContainer),
        onSurfaceVariant = c(t.onSurface).copy(alpha = .72f),
        surfaceContainer = c(t.surfaceContainer),
        surfaceContainerHigh = c(t.surfaceContainerHigh),
        background = c(t.background), onBackground = c(t.onSurface),
        outline = c(t.outline))
    else lightColorScheme(
        primary = c(t.primary), onPrimary = c(t.onPrimary),
        primaryContainer = c(t.primaryContainer),
        onPrimaryContainer = c(t.onPrimaryContainer),
        secondary = c(t.primary), onSecondary = c(t.onPrimary),
        surface = c(t.surface), onSurface = c(t.onSurface),
        surfaceVariant = c(t.surfaceContainer),
        onSurfaceVariant = c(t.onSurface).copy(alpha = .72f),
        surfaceContainer = c(t.surfaceContainer),
        surfaceContainerHigh = c(t.surfaceContainerHigh),
        background = c(t.background), onBackground = c(t.onSurface),
        outline = c(t.outline))
}

/** Effective dark for the Material You scheme: mode system/light/dark. */
fun materialYouDark(mode: String, systemDark: Boolean): Boolean =
    when (mode) { "dark" -> true; "light" -> false; else -> systemDark }

/** System dynamic tones from the platform palette (API 31+), for
 *  themed-icon/dot colours outside Compose. */
fun systemMaterialYouTones(context: Context, dark: Boolean): MaterialYouTones {
    fun col(id: Int) = try { context.getColor(id) } catch (e: Exception) { 0 }
    // android.R.color.system_accent1_* / system_neutral1_*
    val a = { tone: Int -> col(
        context.resources.getIdentifier(
            "system_accent1_$tone", "color", "android")) }
    val n = { tone: Int -> col(
        context.resources.getIdentifier(
            "system_neutral1_$tone", "color", "android")) }
    val primary = if (dark) a(200) else a(600)
    if (primary == 0) return materialYouTones(0xFF5B6CFF.toInt(), dark)
    return if (dark) MaterialYouTones(
        primary = primary, onPrimary = a(800),
        primaryContainer = a(700), onPrimaryContainer = a(100),
        surface = n(900), onSurface = n(100),
        surfaceContainer = n(800), surfaceContainerHigh = n(700),
        background = n(900), outline = n(400), dark = true)
    else MaterialYouTones(
        primary = primary, onPrimary = 0xFFFFFFFF.toInt(),
        primaryContainer = a(100), onPrimaryContainer = a(900),
        surface = n(50), onSurface = n(900),
        surfaceContainer = n(100), surfaceContainerHigh = n(200),
        background = n(50), outline = n(400), dark = false)
}

/** What loadApps needs, read from the shared prefs file so every
 *  activity (home/settings/search) renders icons the same way. */
data class IconStyleConfig(
    val style: String = "original",       // original|materialyou|pack
    val packPackage: String = "",
    val palette: String = "system",
    val mode: String = "system",
    // v55 (Barney): "whole" = chosen icons everywhere (v54
    // behaviour, default); "home" = chosen icons on home pages,
    // dock and page folders only — App Library, search and
    // suggestions keep the original icons.
    val scope: String = "whole",
    val shape: String = "squircle") {
    /** Cache-key fragment: any change re-decodes icons. */
    val signature: String get() =
        "$style|$packPackage|$palette|$mode|$scope|$shape"
}

/** v55 icon scope, provided at every activity root from Prefs. */
val LocalIconScope = compositionLocalOf { "whole" }
/** Which surface is rendering: "home" (pages/dock/folders) is the
 *  only surface that keeps chosen icons in home-only scope;
 *  "library"/"search" fall back to originals there. */
val LocalIconSurface = compositionLocalOf { "home" }

/** Pure scope decision (unit-tested): home-only scope keeps
 *  originals on non-home surfaces. */
fun <T> scopedIcon(scope: String, surface: String,
                   styled: T?, original: T?): T? =
    if (scope == "home" && surface != "home")
        original ?: styled else styled

fun AppEntry.displayIcon(scope: String,
                         surface: String): ImageBitmap? =
    scopedIcon(scope, surface, icon, originalIcon)

@Composable
fun displayIconOf(app: AppEntry): ImageBitmap? =
    app.displayIcon(LocalIconScope.current,
        LocalIconSurface.current)

fun iconStyleConfig(context: Context): IconStyleConfig {
    val sp = context.getSharedPreferences("foldduo", Context.MODE_PRIVATE)
    return IconStyleConfig(
        style = sp.getString("iconStyleV54", "original") ?: "original",
        packPackage = sp.getString("iconPackPackageV54", "") ?: "",
        palette = sp.getString("materialYouPaletteV54", "system") ?: "system",
        mode = sp.getString("materialYouModeV54", "system") ?: "system",
        scope = sp.getString("iconScopeV55", "whole") ?: "whole",
        shape = sp.getString("iconShapeV58", "squircle") ?: "squircle")
}

fun systemDark(context: Context): Boolean =
    (context.resources.configuration.uiMode and
        Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES

/** Tones for themed icons / dots under [config]. */
fun iconTones(context: Context, config: IconStyleConfig): MaterialYouTones {
    val dark = materialYouDark(config.mode, systemDark(context))
    val seed = materialYouSeed(config.palette)
    return if (seed != null) materialYouTones(seed, dark)
        else systemMaterialYouTones(context, dark)
}

/**
 * Material You themed icon: monochrome layer tinted
 * onPrimaryContainer on a primaryContainer squircle. Null when the
 * app ships no monochrome layer (caller keeps the original icon).
 */
fun themedIconBitmap(icon: Drawable?, tones: MaterialYouTones,
                     sizePx: Int,
                     shapeId: String = "squircle"): Bitmap? {
    if (Build.VERSION.SDK_INT < 33) return null
    val mono = (icon as? AdaptiveIconDrawable)?.monochrome ?: return null
    return try {
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = tones.primaryContainer }
        // v59: non-squircle shapes clip at render time, so
        // the themed background must be full-bleed or the
        // shape corners would show transparent gaps.
        val r = if (shapeId == "squircle") sizePx * 0.29f else 0f
        canvas.drawRoundRect(RectF(0f, 0f, sizePx.toFloat(),
            sizePx.toFloat()), r, r, paint)
        // v55 ROOT CAUSE (Barney: glyphs comically small, frame
        // normal): the monochrome layer already carries the
        // adaptive-icon safe-zone padding inside its own bounds
        // (glyph ~45% of the layer), and v54 inset it a further
        // 20% per side — the safe zone applied twice, glyph
        // ~28% of the frame. The layer is now drawn slightly
        // LARGER than the frame (112%) and clipped to the
        // squircle, putting the glyph at system themed-icon
        // proportion (~52% of the frame).
        val clip = android.graphics.Path().apply {
            addRoundRect(RectF(0f, 0f, sizePx.toFloat(),
                sizePx.toFloat()),
                if (r == 0f) 0f else r, if (r == 0f) 0f else r,
                android.graphics.Path.Direction.CW) }
        canvas.clipPath(clip)
        // v60: shaped tiles display the bitmap at full
        // tile size (squircle at 86%), so the mono layer
        // shrinks by the same 0.86 to keep the glyph at
        // its squircle proportion inside the shape.
        val inset = if (shapeId == "squircle")
            (-sizePx * 0.06f).toInt()
            else (sizePx * 0.018f).toInt()
        val layer = mono.mutate()
        layer.setTint(tones.onPrimaryContainer)
        layer.setBounds(inset, inset, sizePx - inset, sizePx - inset)
        layer.draw(canvas)
        bmp
    } catch (e: Exception) { null }
}

// ---- Third-party icon packs ----

data class IconPackInfo(val packageName: String, val label: String,
                        val icon: ImageBitmap?)

/** Standard icon-pack discovery intents (ADW / GO / Nova / Apex). */
// Lazy: top-level Intent construction would run at class init
// (and break plain-JVM unit tests of the pure helpers above).
private val iconPackIntents by lazy { listOf(
    Intent("org.adw.launcher.THEMES")
        .addCategory("org.adw.launcher.theme"),
    Intent("com.gau.go.launcherex.theme"),
    Intent("com.novalauncher.THEME"),
    Intent(Intent.ACTION_MAIN).addCategory("org.adw.launcher.theme"),
    Intent("org.adw.launcher.icons.ACTION_PICK_ICON")) }

/** Installed icon packs, label-sorted. IO thread only. */
fun discoverIconPacks(context: Context): List<IconPackInfo> {
    val pm = context.packageManager
    val found = LinkedHashMap<String, IconPackInfo>()
    for (intent in iconPackIntents) {
        val resolved = try {
            pm.queryIntentActivities(intent, 0)
        } catch (e: Exception) { emptyList() }
        for (ri in resolved) {
            val pkg = ri.activityInfo?.packageName ?: continue
            if (pkg == context.packageName || pkg in found) continue
            // A real pack must carry an appfilter; theme-only
            // packages without one cannot theme icons.
            if (!hasAppFilter(context, pkg)) continue
            val label = try {
                ri.loadLabel(pm)?.toString()
                    ?: pm.getApplicationLabel(
                        pm.getApplicationInfo(pkg, 0)).toString()
            } catch (e: Exception) { pkg }
            val icon = try {
                drawableToBitmap(pm.getApplicationIcon(pkg), 96)
                    ?.asImageBitmap()
            } catch (e: Exception) { null }
            found[pkg] = IconPackInfo(pkg, label, icon)
        }
    }
    return found.values.sortedBy { it.label.lowercase() }
}

private fun hasAppFilter(context: Context, pkg: String): Boolean {
    return try {
        val res = context.packageManager.getResourcesForApplication(pkg)
        if (res.getIdentifier("appfilter", "xml", pkg) != 0) true
        else try {
            res.assets.open("appfilter.xml").close(); true
        } catch (e: Exception) { false }
    } catch (e: Exception) { false }
}

/** Parsed appfilter.xml. */
class IconPack(
    val packageName: String,
    val componentToDrawable: Map<String, String>,
    val scale: Float = 1f,
    val backs: List<String> = emptyList(),
    val upons: List<String> = emptyList(),
    val mask: String? = null)

/** "ComponentInfo{com.pkg/com.pkg.Activity}" -> "com.pkg/com.pkg.Activity".
 *  Also accepts a bare "com.pkg/com.pkg.Activity". Pure, tested. */
fun parseAppFilterComponent(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    var s = raw.trim()
    if (s.startsWith("ComponentInfo{") && s.endsWith("}"))
        s = s.substring("ComponentInfo{".length, s.length - 1)
    val slash = s.indexOf('/')
    if (slash <= 0 || slash == s.length - 1) return null
    val pkg = s.substring(0, slash)
    var cls = s.substring(slash + 1)
    if (cls.startsWith(".")) cls = pkg + cls
    if (pkg.isBlank() || cls.isBlank()) return null
    return "$pkg/$cls"
}

private object IconPackCache {
    private val cache = HashMap<String, IconPack?>()
    @Synchronized fun get(pkg: String): IconPack?? =
        if (pkg in cache) cache[pkg] else null
    @Synchronized fun put(pkg: String, pack: IconPack?) {
        cache[pkg] = pack }
    @Synchronized fun clear() { cache.clear() }
}

fun clearIconPackCache() = IconPackCache.clear()

/** Load + parse a pack once (cached). IO thread only; null on any
 *  failure so icons fall back to originals. */
fun loadIconPack(context: Context, pkg: String): IconPack? {
    if (pkg.isBlank()) return null
    IconPackCache.get(pkg)?.let { return it }
    val pack = try { parseIconPack(context, pkg) }
        catch (e: Throwable) { null }
    IconPackCache.put(pkg, pack)
    return pack
}

private fun parseIconPack(context: Context, pkg: String): IconPack? {
    val res = context.packageManager.getResourcesForApplication(pkg)
    val map = HashMap<String, String>()
    var scale = 1f
    val backs = mutableListOf<String>()
    val upons = mutableListOf<String>()
    var mask: String? = null
    fun consume(parser: XmlPullParser) {
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                when (parser.name?.lowercase()) {
                    "item" -> {
                        val comp = parseAppFilterComponent(
                            parser.getAttributeValue(null, "component"))
                        val drawable = parser.getAttributeValue(
                            null, "drawable")
                        if (comp != null && !drawable.isNullOrBlank())
                            map[comp] = drawable
                    }
                    "scale" -> parser.getAttributeValue(null, "factor")
                        ?.toFloatOrNull()?.let {
                            scale = it.coerceIn(0.3f, 1.5f) }
                    "iconback" -> for (i in 1..9)
                        parser.getAttributeValue(null, "img$i")
                            ?.takeIf { it.isNotBlank() }?.let { backs += it }
                    "iconupon" -> for (i in 1..9)
                        parser.getAttributeValue(null, "img$i")
                            ?.takeIf { it.isNotBlank() }?.let { upons += it }
                    "iconmask" -> mask = parser.getAttributeValue(
                        null, "img1")?.takeIf { it.isNotBlank() }
                }
            }
            event = parser.next()
        }
    }
    val xmlId = res.getIdentifier("appfilter", "xml", pkg)
    if (xmlId != 0) {
        res.getXml(xmlId).use { consume(it) }
    } else {
        val stream: InputStream = res.assets.open("appfilter.xml")
        stream.use { input ->
            val parser = android.util.Xml.newPullParser()
            parser.setInput(input, null)
            consume(parser)
        }
    }
    if (map.isEmpty() && backs.isEmpty() && mask == null) return null
    return IconPack(pkg, map, scale, backs, upons, mask)
}

private fun packDrawable(context: Context, pack: IconPack,
                         name: String): Drawable? {
    return try {
        val res = context.packageManager
            .getResourcesForApplication(pack.packageName)
        val id = res.getIdentifier(name, "drawable", pack.packageName)
            .takeIf { it != 0 }
            ?: res.getIdentifier(name, "mipmap", pack.packageName)
        if (id == 0) null
        else res.getDrawable(id, null)
    } catch (e: Exception) { null }
}

/**
 * Icon-pack bitmap for one component. Direct drawable when the pack
 * covers the app; otherwise the original icon composed with the
 * pack's iconback/iconmask/iconupon + scale when it defines them;
 * null = keep the original icon untouched.
 */
fun iconPackBitmap(context: Context, pack: IconPack,
                   component: ComponentName, original: Drawable?,
                   sizePx: Int): Bitmap? {
    val key = "${component.packageName}/${component.className}"
    val drawableName = pack.componentToDrawable[key]
        ?: pack.componentToDrawable[component.packageName + "/" +
            component.shortClassName]
    if (drawableName != null) {
        val d = packDrawable(context, pack, drawableName)
        if (d != null) return drawableToBitmap(d, sizePx)
    }
    if (original == null ||
        (pack.backs.isEmpty() && pack.mask == null &&
            pack.upons.isEmpty())) return null
    return try {
        val bmp = Bitmap.createBitmap(sizePx, sizePx,
            Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        // Deterministic back/upon choice per app (packs rotate them).
        val pick = (key.hashCode() and Int.MAX_VALUE)
        pack.backs.getOrNull(
            if (pack.backs.isEmpty()) -1 else pick % pack.backs.size)
            ?.let { name ->
                packDrawable(context, pack, name)?.let { d ->
                    d.setBounds(0, 0, sizePx, sizePx); d.draw(canvas) } }
        val scaled = (sizePx * pack.scale).toInt().coerceIn(8, sizePx)
        val inset = (sizePx - scaled) / 2
        val maskName = pack.mask
        if (maskName != null) {
            val maskBmp = packDrawable(context, pack, maskName)
                ?.let { drawableToBitmap(it, sizePx) }
            if (maskBmp != null) {
                val layer = canvas.saveLayer(null, null)
                original.setBounds(inset, inset,
                    inset + scaled, inset + scaled)
                original.draw(canvas)
                // Mask alpha cuts the icon to the pack's shape:
                // keep icon only where the mask is opaque.
                val paint = Paint().apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
                canvas.drawBitmap(maskBmp, 0f, 0f, paint)
                canvas.restoreToCount(layer)
            } else {
                original.setBounds(inset, inset,
                    inset + scaled, inset + scaled)
                original.draw(canvas)
            }
        } else {
            original.setBounds(inset, inset,
                inset + scaled, inset + scaled)
            original.draw(canvas)
        }
        pack.upons.getOrNull(
            if (pack.upons.isEmpty()) -1 else pick % pack.upons.size)
            ?.let { name ->
                packDrawable(context, pack, name)?.let { d ->
                    d.setBounds(0, 0, sizePx, sizePx); d.draw(canvas) } }
        bmp
    } catch (e: Exception) { null }
}

/** The Material You scheme in force: seed palette if chosen, else
 *  the system dynamic (wallpaper) palette, light/dark per mode. */
fun resolveMaterialYouScheme(context: Context, palette: String,
                             mode: String): ColorScheme {
    val dark = materialYouDark(mode, systemDark(context))
    materialYouSeed(palette)?.let { return seedColorScheme(it, dark) }
    return if (Build.VERSION.SDK_INT >= 31)
        if (dark) dynamicDarkColorScheme(context)
        else dynamicLightColorScheme(context)
    else seedColorScheme(0xFF5B6CFF.toInt(), dark)
}

/** v58 (Barney): icon shapes. Squircle is the current look
 *  and stays the default — existing users see no change.
 *  Shape is a render-time clip, so it works identically with
 *  Original, Material You and icon-pack icons, in both
 *  icon-scope modes, everywhere icons render. */
val iconShapeOptions: List<Pair<String, String>> = listOf(
    "squircle" to "Squircle",
    "circle" to "Circle",
    "rounded" to "Rounded square",
    "square" to "Square",
    "teardrop" to "Teardrop",
    "hexagon" to "Hexagon",
    "octagon" to "Octagon",
    "diamond" to "Diamond",
    "flower" to "Flower")

val LocalIconShape = compositionLocalOf { "squircle" }

/** Pure polygon points (unit square) for tests/previews. */
fun iconShapePolygon(shapeId: String): List<Pair<Float, Float>> =
    when (shapeId) {
        "hexagon" -> listOf(0.25f to 0f, 0.75f to 0f, 1f to 0.5f,
            0.75f to 1f, 0.25f to 1f, 0f to 0.5f)
        "octagon" -> listOf(0.3f to 0f, 0.7f to 0f, 1f to 0.3f,
            1f to 0.7f, 0.7f to 1f, 0.3f to 1f, 0f to 0.7f,
            0f to 0.3f)
        "diamond" -> listOf(0.5f to 0f, 1f to 0.5f,
            0.5f to 1f, 0f to 0.5f)
        else -> emptyList()
    }

/** v72 (Dávid: icon edge cut ~1px side/top, circle
 *  shape): a shape tangent to the bitmap bounds
 *  (circle top/sides, squircle flat edges) loses its
 *  outermost anti-aliased pixel row to bounds
 *  rounding at fractional dp->px sizes, reading as a
 *  flat 1px cut. Inset every mask by a hair over
 *  1px so the full edge renders inside the tile;
 *  glyph proportion is unchanged (bitmap untouched,
 *  mask only). Pure for tests. */
fun iconShapeInsetPx(sizePx: Float): Float =
    (sizePx * 0.01f).coerceIn(1.25f, 2.5f)

fun iconShapeOf(shapeId: String):
        androidx.compose.ui.graphics.Shape =
    androidx.compose.foundation.shape.GenericShape { size, _ ->
        val w = size.width; val h = size.height
        val ins = iconShapeInsetPx(minOf(w, h))
        fun roundRect(rx: Float, ry: Float = rx) {
            addRoundRect(androidx.compose.ui.geometry.RoundRect(
                ins, ins, w - ins, h - ins,
                androidx.compose.ui.geometry.CornerRadius(
                    (w - 2 * ins) * rx, (h - 2 * ins) * ry)))
        }
        when (shapeId) {
            "circle" -> addOval(androidx.compose.ui.geometry
                .Rect(ins, ins, w - ins, h - ins))
            "rounded" -> roundRect(0.18f)
            "square" -> roundRect(0.04f)
            "teardrop" -> addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    ins, ins, w - ins, h - ins,
                    topLeftCornerRadius = androidx.compose.ui
                        .geometry.CornerRadius(w * 0.5f, h * 0.5f),
                    topRightCornerRadius = androidx.compose.ui
                        .geometry.CornerRadius(w * 0.5f, h * 0.5f),
                    bottomRightCornerRadius = androidx.compose.ui
                        .geometry.CornerRadius(w * 0.08f, h * 0.08f),
                    bottomLeftCornerRadius = androidx.compose.ui
                        .geometry.CornerRadius(w * 0.5f, h * 0.5f)))
            "hexagon", "octagon", "diamond" -> {
                val pts = iconShapePolygon(shapeId)
                // Slight inset so the shape reads at icon size
                // and badges keep their corner room.
                val inset = if (shapeId == "diamond") 0.02f
                    else 0.01f
                pts.forEachIndexed { i, (x, y) ->
                    val px = (inset + x * (1f - 2 * inset)) * w
                    val py = (inset + y * (1f - 2 * inset)) * h
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            "flower" -> {
                // 8-scallop flower: polar radius modulation.
                val steps = 128
                for (i in 0..steps) {
                    val t = i.toFloat() / steps *
                        (2.0 * Math.PI)
                    // v72: 0.99 factor = same ~1px safe
                    // inset as the other shapes.
                    val r = (0.455f + 0.04f *
                        kotlin.math.cos(8.0 * t).toFloat()) *
                        0.99f
                    val px = (0.5f + r *
                        kotlin.math.cos(t).toFloat()) * w
                    val py = (0.5f + r *
                        kotlin.math.sin(t).toFloat()) * h
                    if (i == 0) moveTo(px, py) else lineTo(px, py)
                }
                close()
            }
            else -> roundRect(0.29f) // squircle (current look)
        }
    }

/** Current icon shape from the composition. */
@Composable
fun currentIconShape(): androidx.compose.ui.graphics.Shape =
    iconShapeOf(LocalIconShape.current)

/** v60 (Barney: v59 shapes "look bad completely"):
 *  v59 scaled the flattened bitmap 1.18x, cropping
 *  glyphs at the mask edge. Shapes are now rendered
 *  from the adaptive layers, the way the system does:
 *  the BACKGROUND layer fills the whole tile (so the
 *  chosen shape's silhouette is the icon's own
 *  background, no halo, no tile edge), and the
 *  FOREGROUND glyph is drawn at 86% of the tile —
 *  exactly its squircle proportion, centred, never
 *  cropped by circle/teardrop/hexagon/diamond/flower.
 *  Legacy (non-adaptive) icons sit at the same 86% on
 *  a fill sampled from their own edge colours.
 *  Squircle returns the plain bitmap, pixel-unchanged.
 *  Pure inset fraction for tests. */
fun iconGlyphInsetFraction(shapeId: String): Float =
    if (shapeId == "squircle") 0f else 0.07f

/** v115 (Barney: Work square in dock/Library, correct
 *  squircle in search): the icon BITMAP itself must be
 *  clipped to the chosen shape on every surface, not
 *  just the tile behind it. Legacy full-bleed square
 *  artwork (Work) showed square corners inside the
 *  squircle tile wherever the Image was unclipped,
 *  while search clipped the Image and looked right.
 *  Squircle keeps its settled 86% glyph size inside
 *  the tile; other shapes fill the tile. Pure. */
fun iconImageSizeFraction(shapeId: String): Float =
    if (shapeId == "squircle") 0.86f else 1f

/** v115: one widget frame for native widgets, the
 *  built-in Suggested widget and the loading card:
 *  same corner radius and same hairline border, so
 *  Suggested no longer carries a border the Weekend
 *  (native) widget lacks. Pure spec for tests. */
const val WIDGET_FRAME_RADIUS_DP = 22f
const val WIDGET_FRAME_BORDER_DP = 1f
fun widgetFrameRadiusDp(scale: Float): Float =
    WIDGET_FRAME_RADIUS_DP * scale.coerceAtLeast(0.1f)

/** v117 (partner Brave widget): a 22dp radius on
 *  a one-row (~46dp) widget is a full pill curve
 *  that crops edge content (the Brave logo sat
 *  half under the curve). Cap the frame radius
 *  at a third of the footprint height; taller
 *  widgets keep the full squircle radius. Pure. */
fun widgetFrameRadiusForHeightDp(scale: Float,
                                 heightDp: Float): Float =
    minOf(widgetFrameRadiusDp(scale),
        (heightDp.coerceAtLeast(0f) / 3f)
            .coerceAtLeast(4f))

/** Dominant opaque colour from a bitmap's border ring,
 *  for legacy-icon shape fill. Null when fully
 *  transparent. */
fun dominantEdgeColour(bmp: Bitmap): Int? {
    val counts = HashMap<Int, Int>()
    val step = maxOf(1, bmp.width / 24)
    fun sample(x: Int, y: Int) {
        val c = bmp.getPixel(x, y)
        if ((c ushr 24) < 200) return
        // Quantise to 4 bits/channel so near-identical
        // edge colours vote together.
        val q = (0xFF shl 24) or (c and 0xF0F0F0)
        counts[q] = (counts[q] ?: 0) + 1
    }
    for (x in 0 until bmp.width step step) {
        sample(x, 0); sample(x, bmp.height - 1)
        sample(x, bmp.height / 8); sample(x, bmp.height * 7 / 8)
    }
    for (y in 0 until bmp.height step step) {
        sample(0, y); sample(bmp.width - 1, y)
        sample(bmp.width / 8, y); sample(bmp.width * 7 / 8, y)
    }
    return counts.maxByOrNull { it.value }?.key
}

/** Shape-ready bitmap from any icon drawable. The
 *  render-time Compose clip (currentIconShape) cuts
 *  the silhouette; this bitmap guarantees the
 *  background fills that silhouette and the glyph
 *  keeps its squircle size/position inside it. */
fun shapedIconBitmap(d: Drawable?, sizePx: Int,
                     shapeId: String): Bitmap? {
    if (d == null) return null
    if (shapeId == "squircle") return drawableToBitmap(d, sizePx)
    return try {
        val out = Bitmap.createBitmap(sizePx, sizePx,
            Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val inset = (sizePx *
            iconGlyphInsetFraction(shapeId)).toInt()
        if (d is AdaptiveIconDrawable) {
            // Background fills the tile; foreground at
            // squircle proportion, centred.
            d.background?.let { bg ->
                val b = bg.mutate()
                b.setBounds(0, 0, sizePx, sizePx); b.draw(canvas) }
            d.foreground?.let { fg ->
                val f = fg.mutate()
                f.setBounds(inset, inset,
                    sizePx - inset, sizePx - inset)
                f.draw(canvas) }
            if (d.background == null && d.foreground == null)
                return drawableToBitmap(d, sizePx)
        } else {
            val flat = drawableToBitmap(d, sizePx)
                ?: return null
            val fill = dominantEdgeColour(flat)
            if (fill != null) canvas.drawColor(fill)
            canvas.drawBitmap(flat, null,
                RectF(inset.toFloat(), inset.toFloat(),
                    (sizePx - inset).toFloat(),
                    (sizePx - inset).toFloat()),
                Paint(Paint.ANTI_ALIAS_FLAG or
                    Paint.FILTER_BITMAP_FLAG))
        }
        out
    } catch (e: Exception) { drawableToBitmap(d, sizePx) }
}

/** Shape-ready version of an already-flattened bitmap
 *  (icon-pack artwork): dominant-colour fill to the
 *  tile edge, artwork at squircle proportion. */
fun shapedBitmapFill(bmp: Bitmap?, shapeId: String): Bitmap? {
    if (bmp == null || shapeId == "squircle") return bmp
    return try {
        val out = Bitmap.createBitmap(bmp.width, bmp.height,
            Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        dominantEdgeColour(bmp)?.let { canvas.drawColor(it) }
        val insetX = bmp.width *
            iconGlyphInsetFraction(shapeId)
        val insetY = bmp.height *
            iconGlyphInsetFraction(shapeId)
        canvas.drawBitmap(bmp, null,
            RectF(insetX, insetY,
                bmp.width - insetX, bmp.height - insetY),
            Paint(Paint.ANTI_ALIAS_FLAG or
                Paint.FILTER_BITMAP_FLAG))
        out
    } catch (e: Exception) { bmp }
}
