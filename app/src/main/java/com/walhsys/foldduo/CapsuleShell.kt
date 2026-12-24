package com.walhsys.foldduo

import android.graphics.drawable.GradientDrawable
import android.view.View
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/** v178 (Barney: redo styling from scratch or
 *  find another way): another way. The capsule
 *  background is no longer painted by Compose
 *  alone - it is a native Android View with an
 *  opaque GradientDrawable background (alpha
 *  255, literal ARGB), the bottom layer of
 *  every capsule surface. Whatever Compose
 *  layer/theme path let the app underneath
 *  bleed through, a native view background
 *  does not go through it. Compose solid stays
 *  underneath as a belt. Animation, scroll,
 *  pancake and sync are untouched. */
val CAPSULE_SHELL_DARK = Color(0xFF0B0B0E)
val CAPSULE_SHELL_LIGHT = Color(0xFFF7F7F9)

/** Native background ARGB literals: alpha byte
 *  FF, no theme value anywhere. */
const val CAPSULE_NATIVE_BG_DARK_ARGB = 0xFF0B0B0E.toInt()
const val CAPSULE_NATIVE_BG_LIGHT_ARGB = 0xFFF7F7F9.toInt()

fun capsuleShellColor(theme: DuoTheme): Color =
    if (theme.onIsland.red + theme.onIsland.green +
            theme.onIsland.blue > 1.5f)
        CAPSULE_SHELL_DARK else CAPSULE_SHELL_LIGHT

fun capsuleNativeBgArgb(theme: DuoTheme): Int =
    if (theme.onIsland.red + theme.onIsland.green +
            theme.onIsland.blue > 1.5f)
        CAPSULE_NATIVE_BG_DARK_ARGB
    else CAPSULE_NATIVE_BG_LIGHT_ARGB

@Composable
fun CapsuleSolidSurface(
        shape: Shape = RoundedCornerShape(24.dp),
        borderColor: Color? = null,
        borderWidth: Dp = 1.dp,
        cornerRadiusDp: Float = 24f,
        modifier: Modifier = Modifier,
        content: @Composable () -> Unit) {
    val theme = LocalDuoTheme.current
    val solid = capsuleShellColor(theme)
    val argb = capsuleNativeBgArgb(theme)
    val radiusPx = cornerRadiusDp *
        LocalDensity.current.density
    var m = modifier.background(solid, shape)
    if (borderColor != null)
        m = m.border(borderWidth, borderColor, shape)
    Box(m) {
        // Native solid background: opaque drawable,
        // view alpha 1, never clickable/focusable,
        // so gestures/content touches untouched.
        AndroidView(
            factory = { ctx ->
                View(ctx).apply {
                    alpha = 1f
                    isClickable = false
                    isFocusable = false
                    importantForAccessibility =
                        View.IMPORTANT_FOR_ACCESSIBILITY_NO
                    background = GradientDrawable().apply {
                        setColor(argb)
                        cornerRadius = radiusPx
                        this.alpha = 255
                    }
                }
            },
            update = { v ->
                v.alpha = 1f
                val d = v.background as? GradientDrawable
                    ?: GradientDrawable().also {
                        v.background = it }
                d.setColor(argb)
                d.cornerRadius = radiusPx
                d.alpha = 255
            },
            modifier = Modifier.matchParentSize())
        content()
    }
}
