package com.walhsys.foldduo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.SpringSpec
import kotlin.math.cos
import kotlin.math.sin

/**
 * v12 design language — one set of tokens and one vector icon set for the
 * whole launcher (dock, island, search, library, discover, settings, edit
 * mode, clock extras). No emoji anywhere in the UI: every glyph is drawn
 * in the same 1.8dp round-cap stroke style, tinted from the colour scheme.
 */
/** v56 Frosted Glass (Barney disliked v55's glossy liquid
 *  look): matte, softly diffuse light over the translucent
 *  fill and a fine, quiet border — no specular sheen, no
 *  bright top edge. No-op outside the glass schemes. Scheme
 *  ids stay glass/glasslight/glassdark so a v55 selection
 *  carries straight over. */
fun Modifier.frostedGlass(theme: DuoTheme, radiusDp: Float): Modifier =
    if (!theme.glass) this else this.drawWithContent {
        drawContent()
        val r = radiusDp * density
        // Diffuse matte wash: gentle, even, top slightly lighter.
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color.White.copy(
                        alpha = if (theme.glassLight) .10f else .07f),
                    Color.White.copy(alpha = .02f),
                    Color.Black.copy(alpha = .03f))),
            cornerRadius = CornerRadius(r, r))
        // Fine border, low contrast.
        drawRoundRect(
            color = if (theme.glassLight)
                // v227 (S-CONTRAST, M-HAIRLINE):
                // the glasslight fine border aligns
                // with the border token's move to
                // the §4 floor (.10 -> .20).
                Color.Black.copy(alpha = .20f)
                else Color.White.copy(alpha = .16f),
            topLeft = Offset(0.5f, 0.5f),
            size = Size(size.width - 1f, size.height - 1f),
            cornerRadius = CornerRadius(r, r),
            style = Stroke(width = 1f * density))
    }

/** v56 Frosted Glass backdrop: ask the system compositor to
 *  blur what is behind this window (the wallpaper for the
 *  launcher). Android 12+; where the OEM ignores it, the
 *  matte translucent surfaces still read as frosted. */
fun applyFrostedWindowBlur(window: android.view.Window, glass: Boolean) {
    try {
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            if (glass) {
                window.addFlags(
                    android.view.WindowManager.LayoutParams
                        .FLAG_BLUR_BEHIND)
                window.attributes = window.attributes.apply {
                    blurBehindRadius = 90 }
                window.setBackgroundBlurRadius(90)
            } else {
                window.clearFlags(
                    android.view.WindowManager.LayoutParams
                        .FLAG_BLUR_BEHIND)
                window.setBackgroundBlurRadius(0)
            }
        }
    } catch (e: Exception) { }
}

/** v55 Material You Expressive design language. The library was
 *  upgraded to Compose BOM 2025.09.01 / Material3 1.4.0, but in
 *  that stable release MaterialExpressiveTheme/MotionScheme are
 *  still INTERNAL (verified: compile error "it is internal in
 *  file"), so the Expressive tokens are applied manually:
 *  larger expressive shape scale, emphasized typography, and
 *  expressive spring motion (spatial = bouncy, effects =
 *  critically damped) for capsule/edit/page transitions.
 *  Settled colours/defaults untouched. */
fun expressiveShapes(): Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp))

fun expressiveTypography(): Typography {
    // v229 (drawing spec §2.4, the L7 tranche):
    // the token type scale, applied per role —
    // display 40/700 ls-0.5, headline 28/700
    // ls-0.3, title 20/600 ls-0.1, body 16/400,
    // bodySmall 14/400, label 13/600 ls+0.1,
    // caption 12/400 ls+0.1, micro 11/500 ls+0.2.
    // Line heights from the token table.
    fun st(size: Int, weight: Int, ls: Float,
           line: Int) = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight(weight),
        fontSize = size.sp, lineHeight = line.sp,
        letterSpacing = ls.sp)
    val display = st(40, 700, -0.5f, 44)
    val headline = st(28, 700, -0.3f, 34)
    val title = st(20, 600, -0.1f, 26)
    val body = st(16, 400, 0f, 24)
    val bodySmall = st(14, 400, 0f, 20)
    val label = st(13, 600, 0.1f, 18)
    val caption = st(12, 400, 0.1f, 16)
    val micro = st(11, 500, 0.2f, 14)
    return Typography(
        displayLarge = display, displayMedium = display,
        displaySmall = display,
        headlineLarge = headline, headlineMedium = headline,
        headlineSmall = headline,
        titleLarge = title, titleMedium = title,
        titleSmall = title,
        bodyLarge = body, bodyMedium = body,
        bodySmall = bodySmall,
        labelLarge = label, labelMedium = label,
        labelSmall = micro)
}

// v229 (drawing spec §14): the token motion set
// for settings/menu surfaces (capsule and home
// motion are settled contracts and keep their own
// values). Curves: standard (0.2,0,0,1),
// emphasized (0.05,0.7,0.1,1), exit (0.3,0,1,1).
val DuoStandardEasing = CubicBezierEasing(0.2f, 0f, 0f, 1f)
val DuoEmphasizedEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
val DuoExitEasing = CubicBezierEasing(0.3f, 0f, 1f, 1f)
object DuoMotion {
    const val FAST = 120
    const val STANDARD = 200
    const val EMPHASIZED = 320
    const val SLOW = 480
}

/** Expressive spatial spring (movement/size): slight bounce. */
fun <T> expressiveSpatial(damping: Float = 0.8f): SpringSpec<T> =
    spring(dampingRatio = damping, stiffness = 380f)
/** Expressive effects spring (colour/alpha): no bounce. */
fun <T> expressiveEffects(): SpringSpec<T> = spring(
    dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 1600f)

object DuoTokens {
    val screenPad = 16.dp
    val cardRadius = 20.dp // v229 (drawing spec §2.1): card tier 20 (was 24)
    val sheetRadius = 28.dp
    val tileRadius = 26.dp
    val iconRadius = 16.dp
    val chipRadius = 50.dp
    val animFast = 120 // v229 (§14 token set)
    val animMed = 200 // v229 (§14 token set)
    val animSlow = 320 // v229 (§14 token set)
    val touchTarget = 48.dp
}

/** Stroke glyphs. [kind]: gear, sun, cloud, partly, fog, drizzle, rain,
 *  snow, storm, battery, alarm, calendar, search, mic, lens, plus, check,
 *  chevron, dock, layout, gesture, news, island, ai, wallpaper, about,
 *  refresh, close, star. Battery takes [level] 0..100. */
@Composable
fun DuoGlyph(kind: String, color: Color, size: Dp = 20.dp,
             modifier: Modifier = Modifier, level: Int = 100) {
    Canvas(modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        val u = w / 24f // design on a 24 grid
        val stroke = Stroke(width = 1.8f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(color, Offset(x1 * u, y1 * u), Offset(x2 * u, y2 * u),
                strokeWidth = 1.8f * u, cap = StrokeCap.Round)
        fun circle(cx: Float, cy: Float, r: Float, fill: Boolean = false) =
            if (fill) drawCircle(color, r * u, Offset(cx * u, cy * u))
            else drawCircle(color, r * u, Offset(cx * u, cy * u), style = stroke)
        fun cloud(cx: Float = 12f, cy: Float = 13f, s: Float = 1f) {
            val p = Path().apply {
                moveTo((cx - 6.5f * s) * u, (cy + 3.5f * s) * u)
                cubicTo((cx - 7.5f * s) * u, (cy + 0.5f * s) * u,
                    (cx - 5.5f * s) * u, (cy - 1.5f * s) * u,
                    (cx - 3.2f * s) * u, (cy - 1.8f * s) * u)
                cubicTo((cx - 2.4f * s) * u, (cy - 4.6f * s) * u,
                    (cx + 1.8f * s) * u, (cy - 5.6f * s) * u,
                    (cx + 3.6f * s) * u, (cy - 3.4f * s) * u)
                cubicTo((cx + 6.2f * s) * u, (cy - 3.2f * s) * u,
                    (cx + 7.6f * s) * u, (cy + 0.4f * s) * u,
                    (cx + 6.6f * s) * u, (cy + 3.5f * s) * u)
                close()
            }
            drawPath(p, color, style = stroke)
        }
        fun sun(cx: Float, cy: Float, r: Float) {
            circle(cx, cy, r)
            for (i in 0 until 8) {
                val a = i * Math.PI / 4
                line(cx + (r + 1.6f) * cos(a).toFloat(), cy + (r + 1.6f) * sin(a).toFloat(),
                     cx + (r + 3.2f) * cos(a).toFloat(), cy + (r + 3.2f) * sin(a).toFloat())
            }
        }
        when (kind) {
            "gear" -> {
                circle(12f, 12f, 3.2f)
                for (i in 0 until 8) {
                    val a = i * Math.PI / 4
                    line(12f + 5.6f * cos(a).toFloat(), 12f + 5.6f * sin(a).toFloat(),
                         12f + 8.2f * cos(a).toFloat(), 12f + 8.2f * sin(a).toFloat())
                }
            }
            "folder" -> {
                val p = Path().apply {
                    moveTo(3.5f * u, 7f * u); lineTo(9.5f * u, 7f * u)
                    lineTo(11.5f * u, 9.5f * u); lineTo(20.5f * u, 9.5f * u)
                    lineTo(20.5f * u, 18.5f * u); lineTo(3.5f * u, 18.5f * u); close()
                }
                drawPath(p, color, style = stroke)
            }
            "sun" -> sun(12f, 12f, 4.2f)
            "cloud" -> cloud()
            "partly" -> { sun(8.5f, 8.5f, 3f); cloud(13.5f, 15f, 0.82f) }
            "fog" -> { cloud(12f, 10f, 0.9f); line(6f, 18.5f, 18f, 18.5f); line(8f, 21.5f, 16f, 21.5f) }
            "drizzle" -> { cloud(12f, 10f, 0.92f)
                listOf(8f, 12f, 16f).forEach { circle(it, 19.5f, 0.9f, fill = true) } }
            "rain" -> { cloud(12f, 10f, 0.92f)
                listOf(8f, 12f, 16f).forEach { line(it + 0.8f, 17.5f, it - 0.8f, 21f) } }
            "snow" -> { cloud(12f, 10f, 0.92f)
                listOf(8f, 12f, 16f).forEach { x ->
                    line(x - 1.4f, 19.5f, x + 1.4f, 19.5f); line(x, 18.1f, x, 20.9f) } }
            "storm" -> { cloud(12f, 9.5f, 0.92f)
                val p = Path().apply {
                    moveTo(13f * u, 15.5f * u); lineTo(10.4f * u, 19.6f * u)
                    lineTo(12.6f * u, 19.6f * u); lineTo(11f * u, 23f * u)
                }
                drawPath(p, color, style = stroke) }
            "battery" -> {
                drawRoundRect(color, Offset(3f * u, 8f * u), Size(15f * u, 8.5f * u),
                    CornerRadius(2.4f * u, 2.4f * u), style = stroke)
                line(20.8f, 10.6f, 20.8f, 13.9f)
                val fillW = 11.4f * level.coerceIn(0, 100) / 100f
                if (fillW > 0.4f) drawRoundRect(color, Offset(4.8f * u, 9.8f * u),
                    Size(fillW * u, 4.9f * u), CornerRadius(1.2f * u, 1.2f * u))
            }
            "alarm" -> {
                circle(12f, 13.5f, 6.8f)
                line(12f, 13.5f, 12f, 9.8f); line(12f, 13.5f, 15f, 15f)
                line(5.2f, 4.6f, 3.4f, 2.8f); line(18.8f, 4.6f, 20.6f, 2.8f)
            }
            "calendar" -> {
                drawRoundRect(color, Offset(4f * u, 5.5f * u), Size(16f * u, 15f * u),
                    CornerRadius(2.6f * u, 2.6f * u), style = stroke)
                line(4f, 10f, 20f, 10f); line(8f, 3.4f, 8f, 7.4f); line(16f, 3.4f, 16f, 7.4f)
                circle(12f, 15.2f, 1.1f, fill = true)
            }
            "search" -> { circle(10.8f, 10.8f, 6.4f); line(15.6f, 15.6f, 20.6f, 20.6f) }
            "mic" -> {
                drawRoundRect(color, Offset(9.2f * u, 3f * u), Size(5.6f * u, 10.5f * u),
                    CornerRadius(2.8f * u, 2.8f * u), style = stroke)
                val p = Path().apply {
                    moveTo(5.6f * u, 11.5f * u)
                    cubicTo(5.6f * u, 16.4f * u, 18.4f * u, 16.4f * u, 18.4f * u, 11.5f * u)
                }
                drawPath(p, color, style = stroke)
                line(12f, 16.8f, 12f, 20.6f); line(8.6f, 20.6f, 15.4f, 20.6f)
            }
            "lens" -> {
                drawRoundRect(color, Offset(4f * u, 4f * u), Size(16f * u, 16f * u),
                    CornerRadius(4.5f * u, 4.5f * u), style = stroke)
                circle(12f, 12f, 3.6f); circle(17.4f, 6.6f, 1f, fill = true)
            }
            "plus" -> { line(12f, 5f, 12f, 19f); line(5f, 12f, 19f, 12f) }
            // v54: geometrically centred minus for edit badges
            // (the Text "−" glyph sat off-centre in its circle:
            // font line box + baseline, Barney's screenshot).
            "minus" -> { line(5.5f, 12f, 18.5f, 12f) }
            "check" -> {
                val p = Path().apply {
                    moveTo(4.5f * u, 12.6f * u); lineTo(9.6f * u, 17.6f * u); lineTo(19.5f * u, 6.4f * u)
                }
                drawPath(p, color, style = stroke)
            }
            "chevron" -> {
                val p = Path().apply {
                    moveTo(9f * u, 5f * u); lineTo(16f * u, 12f * u); lineTo(9f * u, 19f * u)
                }
                drawPath(p, color, style = stroke)
            }
            "chevronDown" -> {
                val p = Path().apply {
                    moveTo(5f * u, 9f * u); lineTo(12f * u, 16f * u); lineTo(19f * u, 9f * u)
                }
                drawPath(p, color, style = stroke)
            }
            "chevronUp" -> {
                val p = Path().apply {
                    moveTo(5f * u, 15f * u); lineTo(12f * u, 8f * u); lineTo(19f * u, 15f * u)
                }
                drawPath(p, color, style = stroke)
            }
            "back" -> {
                val p = Path().apply {
                    moveTo(15f * u, 5f * u); lineTo(8f * u, 12f * u); lineTo(15f * u, 19f * u)
                }
                drawPath(p, color, style = stroke)
            }
            "close" -> { line(6f, 6f, 18f, 18f); line(18f, 6f, 6f, 18f) }
            "refresh" -> {
                val p = Path().apply {
                    moveTo(19.4f * u, 12.5f * u)
                    cubicTo(19.4f * u, 16.7f * u, 16.1f * u, 19.9f * u, 12f * u, 19.9f * u)
                    cubicTo(7.9f * u, 19.9f * u, 4.6f * u, 16.7f * u, 4.6f * u, 12.5f * u)
                    cubicTo(4.6f * u, 8.3f * u, 7.9f * u, 5.1f * u, 12f * u, 5.1f * u)
                    cubicTo(14.6f * u, 5.1f * u, 16.9f * u, 6.4f * u, 18.2f * u, 8.3f * u)
                }
                drawPath(p, color, style = stroke)
                val ah = Path().apply {
                    moveTo(18.6f * u, 4.1f * u); lineTo(18.4f * u, 8.7f * u); lineTo(13.9f * u, 8.1f * u)
                }
                drawPath(ah, color, style = stroke)
            }
            "dock" -> {
                drawRoundRect(color, Offset(14.5f * u, 3.5f * u), Size(6f * u, 17f * u),
                    CornerRadius(3f * u, 3f * u), style = stroke)
                listOf(7.5f, 12f, 16.5f).forEach { circle(17.5f, it, 1.15f, fill = true) }
                line(3.5f, 7f, 10f, 7f); line(3.5f, 12f, 10f, 12f); line(3.5f, 17f, 8f, 17f)
            }
            "layout" -> {
                drawRoundRect(color, Offset(4f * u, 4f * u), Size(7f * u, 7f * u),
                    CornerRadius(2f * u, 2f * u), style = stroke)
                drawRoundRect(color, Offset(13f * u, 4f * u), Size(7f * u, 7f * u),
                    CornerRadius(2f * u, 2f * u), style = stroke)
                drawRoundRect(color, Offset(4f * u, 13f * u), Size(7f * u, 7f * u),
                    CornerRadius(2f * u, 2f * u), style = stroke)
                drawRoundRect(color, Offset(13f * u, 13f * u), Size(7f * u, 7f * u),
                    CornerRadius(2f * u, 2f * u), style = stroke)
            }
            "gesture" -> {
                line(12f, 3.5f, 12f, 14f)
                val p = Path().apply {
                    moveTo(6.5f * u, 9f * u); lineTo(12f * u, 14.5f * u); lineTo(17.5f * u, 9f * u)
                }
                drawPath(p, color, style = stroke)
                line(5f, 19.5f, 19f, 19.5f)
            }
            "news" -> {
                drawRoundRect(color, Offset(3.5f * u, 5f * u), Size(14f * u, 14.5f * u),
                    CornerRadius(2.4f * u, 2.4f * u), style = stroke)
                line(17.5f, 9f, 20.5f, 9f); line(20.5f, 9f, 20.5f, 17.5f)
                line(6.8f, 9.2f, 14.2f, 9.2f); line(6.8f, 13f, 14.2f, 13f); line(6.8f, 16.6f, 11.5f, 16.6f)
            }
            "island" -> {
                drawRoundRect(color, Offset(8.5f * u, 3.5f * u), Size(12f * u, 6.5f * u),
                    CornerRadius(3.25f * u, 3.25f * u), style = stroke)
                circle(17.6f, 6.75f, 1.15f, fill = true)
                line(3.5f, 15f, 14f, 15f); line(3.5f, 19.5f, 10f, 19.5f)
            }
            "ai" -> {
                val p = Path().apply {
                    moveTo(12f * u, 3.5f * u)
                    cubicTo(13.2f * u, 8.2f * u, 15.8f * u, 10.8f * u, 20.5f * u, 12f * u)
                    cubicTo(15.8f * u, 13.2f * u, 13.2f * u, 15.8f * u, 12f * u, 20.5f * u)
                    cubicTo(10.8f * u, 15.8f * u, 8.2f * u, 13.2f * u, 3.5f * u, 12f * u)
                    cubicTo(8.2f * u, 10.8f * u, 10.8f * u, 8.2f * u, 12f * u, 3.5f * u)
                    close()
                }
                drawPath(p, color, style = stroke)
            }
            "wallpaper" -> {
                drawRoundRect(color, Offset(4f * u, 4f * u), Size(16f * u, 16f * u),
                    CornerRadius(3f * u, 3f * u), style = stroke)
                circle(9f, 9.5f, 1.7f)
                val p = Path().apply {
                    moveTo(4.5f * u, 18.5f * u); lineTo(10f * u, 13f * u)
                    lineTo(13.8f * u, 16.4f * u); lineTo(16.2f * u, 14.2f * u)
                    lineTo(19.5f * u, 18.5f * u)
                }
                drawPath(p, color, style = stroke)
            }
            "appearance" -> {
                circle(12f, 12f, 8.2f)
                drawArc(color, -90f, 180f, useCenter = true,
                    topLeft = Offset(3.8f * u, 3.8f * u), size = Size(16.4f * u, 16.4f * u))
            }
            "about" -> {
                circle(12f, 12f, 8.6f); circle(12f, 8.2f, 1.15f, fill = true)
                line(12f, 11.4f, 12f, 16.6f)
            }
            "lock" -> {
                // Padlock: shackle + body + keyhole.
                val p = Path().apply {
                    moveTo(7.5f * u, 10.5f * u)
                    lineTo(7.5f * u, 7.5f * u)
                    cubicTo(7.5f * u, 4.6f * u, 16.5f * u,
                        4.6f * u, 16.5f * u, 7.5f * u)
                    lineTo(16.5f * u, 10.5f * u)
                }
                drawPath(p, color, style = stroke)
                drawRoundRect(color, Offset(4.5f * u, 10.5f * u),
                    Size(15f * u, 10f * u),
                    CornerRadius(2.6f * u, 2.6f * u), style = stroke)
                circle(12f, 15f, 1.5f, fill = true)
                line(12f, 16f, 12f, 18f)
            }
            "eye", "eyeOff" -> {
                val p = Path()
                p.moveTo(2.5f * u, 12f * u)
                p.quadraticBezierTo(12f * u, 4.5f * u, 21.5f * u, 12f * u)
                p.quadraticBezierTo(12f * u, 19.5f * u, 2.5f * u, 12f * u)
                p.close()
                drawPath(p, color, style = stroke)
                circle(12f, 12f, 3.2f)
                if (kind == "eyeOff") line(4f, 20f, 20f, 4f)
            }
            "sparkle" -> {
                // Four-point sparkle (Suggested tile badge).
                val p = Path()
                p.moveTo(12f * u, 2.5f * u)
                p.quadraticBezierTo(13.6f * u, 10.4f * u, 21.5f * u, 12f * u)
                p.quadraticBezierTo(13.6f * u, 13.6f * u, 12f * u, 21.5f * u)
                p.quadraticBezierTo(10.4f * u, 13.6f * u, 2.5f * u, 12f * u)
                p.quadraticBezierTo(10.4f * u, 10.4f * u, 12f * u, 2.5f * u)
                p.close()
                drawPath(p, color)
            }
            "star" -> {
                val p = Path()
                for (i in 0 until 10) {
                    val r = if (i % 2 == 0) 8.6f else 3.7f
                    val a = -Math.PI / 2 + i * Math.PI / 5
                    val x = (12f + r * cos(a).toFloat()) * u
                    val y = (12f + r * sin(a).toFloat()) * u
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close(); drawPath(p, color, style = stroke)
            }
            "apps" -> { // 2x2 grid + plus badge (add apps)
                listOf(4f to 4f, 13f to 4f, 4f to 13f).forEach { (x, y) ->
                    drawRoundRect(color, Offset(x * u, y * u), Size(7f * u, 7f * u),
                        CornerRadius(2f * u, 2f * u), style = stroke) }
                line(16.5f, 13.5f, 16.5f, 20f); line(13.5f, 16.75f, 19.5f, 16.75f)
            }
            "widget" -> { // big card + small card + plus (add widget)
                drawRoundRect(color, Offset(3.5f * u, 4f * u), Size(11f * u, 16f * u),
                    CornerRadius(2.6f * u, 2.6f * u), style = stroke)
                line(6.5f, 8.5f, 11.5f, 8.5f); line(6.5f, 12f, 11.5f, 12f)
                drawRoundRect(color, Offset(16.5f * u, 4f * u), Size(4.5f * u, 7f * u),
                    CornerRadius(1.8f * u, 1.8f * u), style = stroke)
                line(18.75f, 14.5f, 18.75f, 20f); line(16f, 17.25f, 21.5f, 17.25f)
            }
            "arrange" -> { // tidy rows with arrow (auto arrange)
                line(4f, 6f, 15f, 6f); line(4f, 12f, 11f, 12f); line(4f, 18f, 13f, 18f)
                val p = Path().apply {
                    moveTo(16f * u, 9f * u); lineTo(20.5f * u, 13.5f * u)
                    lineTo(16f * u, 18f * u) }
                drawPath(p, color, style = stroke)
            }
            "pagePlus" -> {
                drawRoundRect(color, Offset(5f * u, 3.5f * u), Size(14f * u, 17f * u),
                    CornerRadius(2.6f * u, 2.6f * u), style = stroke)
                line(12f, 8.5f, 12f, 15.5f); line(8.5f, 12f, 15.5f, 12f)
            }
            "pageMinus" -> {
                drawRoundRect(color, Offset(5f * u, 3.5f * u), Size(14f * u, 17f * u),
                    CornerRadius(2.6f * u, 2.6f * u), style = stroke)
                line(8.5f, 12f, 15.5f, 12f)
            }
            else -> circle(12f, 12f, 7f)
        }
    }
}
