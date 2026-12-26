package com.walhsys.foldduo

import android.content.Context
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription

/**
 * v136 (audit must-fix 6): accessibility alternatives.
 *
 * Semantics-only layer: labelled Role.Button nodes with
 * onClick / custom actions for every gesture-only surface
 * (taskbar trigger, capsule pancake/mini/expanded, edit and
 * reorder), plus selected/state semantics on the shared
 * controls. No visual, default or gesture change: the
 * pointer detectors keep their single owners (v135), and
 * these modifiers only describe the same actions to
 * TalkBack / Switch Access / Voice Access.
 *
 * Reduced motion: there is no Boo(k) reduced-motion
 * setting and v136 adds none. Compose already scales
 * animation durations by the system animator duration
 * scale; [a11yAnimationDurationMs] additionally collapses
 * the capsule/taskbar tweens to instant when the user has
 * animations off (scale 0), and edit jiggle is suppressed
 * in that case.
 */

/** One labelled custom accessibility action. */
typealias A11yAction = Pair<String, () -> Unit>

/**
 * Labelled button semantics for a gesture-owned element
 * (pointerInput tap/drag/long-press, no clickable).
 * TalkBack double-tap fires [onClick]; [customActions]
 * appear in the TalkBack actions menu. Children keep
 * their own nodes (mergeDescendants = false) so nested
 * controls (remove badge, media buttons) stay reachable;
 * callers clear purely decorative child text/icons.
 */
fun Modifier.a11yButton(
    label: String,
    stateDescription: String? = null,
    selected: Boolean? = null,
    onClickLabel: String? = null,
    onLongClickLabel: String? = null,
    customActions: List<A11yAction> = emptyList(),
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = this.semantics {
    contentDescription = label
    role = Role.Button
    if (stateDescription != null)
        this.stateDescription = stateDescription
    if (selected != null) this.selected = selected
    onClick(label = onClickLabel) { onClick(); true }
    if (onLongClick != null)
        onLongClick(label = onLongClickLabel) {
            onLongClick(); true }
    if (customActions.isNotEmpty())
        this.customActions = customActions.map { (name, act) ->
            CustomAccessibilityAction(name) { act(); true } }
}

/**
 * Merged labelled button for rows/cards whose children
 * are only text/glyphs: one TalkBack stop reading the
 * label (and state), double-tap fires [onClick]. Apply
 * AFTER clickable/combinedClickable so the labelled
 * onClick replaces the unlabelled one on the same node.
 */
fun Modifier.a11yMergedButton(
    label: String,
    stateDescription: String? = null,
    selected: Boolean? = null,
    onClickLabel: String? = null,
    onLongClickLabel: String? = null,
    customActions: List<A11yAction> = emptyList(),
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = this.semantics(mergeDescendants = true) {
    contentDescription = label
    role = Role.Button
    if (stateDescription != null)
        this.stateDescription = stateDescription
    if (selected != null) this.selected = selected
    onClick(label = onClickLabel) { onClick(); true }
    if (onLongClick != null)
        onLongClick(label = onLongClickLabel) {
            onLongClick(); true }
    if (customActions.isNotEmpty())
        this.customActions = customActions.map { (name, act) ->
            CustomAccessibilityAction(name) { act(); true } }
}

/**
 * Single-choice option semantics (segmented control,
 * visual-choice card, language/theme row): merged node,
 * RadioButton role, selected state announced.
 */
fun Modifier.a11ySelectable(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
): Modifier = this.semantics(mergeDescendants = true) {
    contentDescription = label
    role = Role.RadioButton
    this.selected = selected
    onClick { onClick(); true }
}

/** Decorative / dead tap-catcher: no TalkBack stop. */
fun Modifier.a11yClear(): Modifier = this.clearAndSetSemantics { }

/** Join description parts, skipping blanks. Pure. */
fun a11yJoinDescription(parts: List<String?>): String =
    parts.filter { !it.isNullOrBlank() }
        .joinToString(", ")

/** "3 notifications" from translated singular/plural. Pure. */
fun a11yCountDescription(count: Int, singular: String,
                         plural: String): String =
    "$count " + if (count == 1) singular else plural

/** "2 of 5" position from the translated word for of. Pure. */
fun a11yPositionDescription(index: Int, count: Int,
                            ofWord: String): String =
    if (count <= 0) "" else "${index + 1} $ofWord $count"

/** Reorder directions offered as custom actions. */
enum class A11yMove { Earlier, Later, Left, Right, Up, Down }

/** Earlier/later moves valid at [index] of [count]. Pure. */
fun a11yMoveActions(index: Int, count: Int): List<A11yMove> =
    buildList {
        if (index > 0) add(A11yMove.Earlier)
        if (index in 0 until count - 1) add(A11yMove.Later)
    }

/** Grid moves valid at ([col], [row]) in cols x rows. Pure. */
fun a11yGridMoveActions(col: Int, row: Int, cols: Int,
                        rows: Int): List<A11yMove> = buildList {
    if (col > 0) add(A11yMove.Left)
    if (col in 0 until cols - 1) add(A11yMove.Right)
    if (row > 0) add(A11yMove.Up)
    if (row in 0 until rows - 1) add(A11yMove.Down)
}

/** [list] with the item at [index] moved by [delta]
 *  (clamped); unchanged when the move is impossible. Pure. */
fun <T> a11yMovedList(list: List<T>, index: Int,
                      delta: Int): List<T> {
    if (index !in list.indices) return list
    val target = (index + delta).coerceIn(list.indices)
    if (target == index) return list
    return list.toMutableList().also {
        val item = it.removeAt(index)
        it.add(target, item)
    }
}

/** Capsule states TalkBack distinguishes. */
enum class CapsuleA11yState { Pancake, Minimised, Expanded }

/** Capsule actions offered per state (see below). */
enum class CapsuleA11yAction {
    Show, Expand, OpenApp, Minimise, Pancake,
    DismissCapsule, DismissNotification, UndoDismiss,
    NextNotification, PreviousNotification
}

/**
 * Custom actions for one capsule state. Pure.
 * - Pancake: Show is the double-tap; the long-press
 *   remap choice is mirrored as a custom action (dismiss
 *   capsule-only, or keep minimised; Off offers neither,
 *   exactly like the gesture).
 * - Minimised: expand (double-tap), open app, pancake
 *   (the swipe-out equivalent — never dismisses), and
 *   capsule-only dismiss (the long-press equivalent).
 * - Expanded: open app (double-tap), minimise, pancake,
 *   dismiss notification (the X — shade too), and
 *   next/previous card when the group has more than one
 *   (the vertical-swipe equivalent, looping).
 * Undo is its own pill node, not a capsule action.
 */
fun capsuleA11yActions(
    state: CapsuleA11yState,
    groupSize: Int = 1,
    pancakeLongPressChoice: String = "dismiss"
): List<CapsuleA11yAction> = when (state) {
    CapsuleA11yState.Pancake -> buildList {
        add(CapsuleA11yAction.Show)
        when (pancakeLongPressChoice) {
            "minimise" -> add(CapsuleA11yAction.Pancake)
            "none", "off" -> Unit
            else -> add(CapsuleA11yAction.DismissCapsule)
        }
    }
    CapsuleA11yState.Minimised -> listOf(
        CapsuleA11yAction.Expand,
        CapsuleA11yAction.OpenApp,
        CapsuleA11yAction.Pancake,
        CapsuleA11yAction.DismissCapsule)
    CapsuleA11yState.Expanded -> buildList {
        add(CapsuleA11yAction.OpenApp)
        add(CapsuleA11yAction.Minimise)
        add(CapsuleA11yAction.Pancake)
        add(CapsuleA11yAction.DismissNotification)
        if (groupSize > 1) {
            add(CapsuleA11yAction.NextNotification)
            add(CapsuleA11yAction.PreviousNotification)
        }
    }
}

/** Taskbar trigger / shown-bar actions. */
enum class TaskbarA11yAction {
    ShowTaskbar, OpenLibrary, HideTaskbar
}

/**
 * Trigger actions by bar visibility. Pure. While the bar
 * is shown the trigger node is cleared entirely (no
 * invisible TalkBack trap over the app); Hide lives on
 * the Library handle and the dock instead.
 */
fun taskbarTriggerA11yActions(shown: Boolean):
        List<TaskbarA11yAction> =
    if (shown) listOf(TaskbarA11yAction.HideTaskbar,
        TaskbarA11yAction.OpenLibrary)
    else listOf(TaskbarA11yAction.ShowTaskbar,
        TaskbarA11yAction.OpenLibrary)

/**
 * Tween duration honouring animations-off. Pure.
 * Compose already multiplies by a non-zero animator
 * duration scale, so only the off case (scale <= 0)
 * collapses to instant here — halving again would
 * double-apply the user's scale.
 */
fun a11yAnimationDurationMs(normalMs: Int,
                            animatorScale: Float): Int =
    MotionPolicy.durationMs(normalMs, animatorScale)

/** System animator duration scale (1 = normal, 0 = off). */
fun animatorDurationScale(context: Context): Float = try {
    Settings.Global.getFloat(context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
} catch (e: Exception) { 1f }

@Composable
fun rememberAnimatorDurationScale(): Float {
    val context = LocalContext.current
    return remember(context) { animatorDurationScale(context) }
}

/** True when the user turned system animations off. */
@Composable
fun rememberAnimationsOff(): Boolean =
    rememberAnimatorDurationScale() <= 0f

/** Heading semantics for screen/section titles. */
fun Modifier.a11yHeading(label: String): Modifier =
    this.semantics {
        contentDescription = label
        heading()
    }

/**
 * Target cell for a one-cell pinned-icon move, or null
 * when the move leaves the grid. Occupancy (swap with a
 * pinned neighbour, blocked by clock/widget) is decided
 * by the caller against the live layout. Pure.
 */
fun pinnedCellMoveTarget(col: Int, row: Int,
                         dCol: Int, dRow: Int,
                         cols: Int, rows: Int):
        Pair<Int, Int>? {
    val target = (col + dCol) to (row + dRow)
    return target.takeIf {
        it.first in 0 until cols && it.second in 0 until rows }
}

/** v215 (theme parity): Large text (Accessibility,
 *  default OFF) scales the font scale by 1.2 at the
 *  activity content roots. OFF returns the ambient
 *  density untouched — byte-identical layout. */
@Composable
fun largeTextDensity(largeText: Boolean):
        androidx.compose.ui.unit.Density {
    val base = androidx.compose.ui.platform
        .LocalDensity.current
    return remember(base, largeText) {
        if (largeText) androidx.compose.ui.unit.Density(
            base.density, base.fontScale * 1.2f)
        else base
    }
}
