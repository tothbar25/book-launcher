package com.walhsys.foldduo

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.ViewConfiguration
import kotlin.math.hypot

/**
 * v49 (Barney video): widget edit was completely broken —
 * tapping a widget in page-edit mode opened the widget's
 * app instead of editing, every time.
 *
 * Root cause: the v48 Compose overlay used
 * detectTapGestures, which does not consume the DOWN
 * event in the Initial pass. The AppWidgetHostView is an
 * interop AndroidView: its RemoteViews children receive
 * the native touch stream regardless of a Compose sibling
 * that only consumes the UP, so the widget click fired.
 *
 * Reliable interception has to happen in the host view
 * itself, in the native dispatch chain:
 *  - [BookWidgetHostView.interceptAll] (page-edit or
 *    widget-resize mode): onInterceptTouchEvent returns
 *    true on DOWN, so RemoteViews children never see the
 *    stream at all and no click can fire. The Compose
 *    overlay above handles tap/long-press -> edit.
 *  - Outside page edit, a 450ms long-press timer runs in
 *    onInterceptTouchEvent; when it fires the callback
 *    enters page edit and the eventual UP is intercepted,
 *    so the child gets ACTION_CANCEL instead of a click.
 *    A normal tap is untouched and still opens the app.
 */
class BookWidgetHost(context: Context, hostId: Int) :
    AppWidgetHost(context, hostId) {
    override fun onCreateView(context: Context, appWidgetId: Int,
                              appWidget: AppWidgetProviderInfo?): AppWidgetHostView =
        BookWidgetHostView(context)
}

class BookWidgetHostView(context: Context) : AppWidgetHostView(context) {
    /** True in page-edit / widget-resize mode: swallow
     *  every touch before RemoteViews children see it. */
    var interceptAll: Boolean = false

    /** Fired once when a long-press lands outside page
     *  edit (enter page edit); the release is then
     *  intercepted so it cannot click through. */
    var onLongPress: (() -> Unit)? = null

    /** v73 (Barney video): upscaled widget was only
     *  clickable on its original-size region. The host
     *  view now occupies the FULL scaled footprint and
     *  the RemoteViews child is laid out at native size
     *  then scaled up inside it (pivot top-start).
     *  ViewGroup dispatch inverse-maps touches through
     *  the child transform, so every point of the
     *  scaled footprint hits the right RemoteViews
     *  target at 100/125/150/200%. The old Compose
     *  graphicsLayer scaled only the drawing — interop
     *  hit-testing stayed at the native layout bounds. */
    var contentScale: Float = 1f
        set(value) { if (field != value) { field = value; requestLayout() } }
    /** Native (unscaled) content size in px; 0 = fill. */
    var nativeWidthPx: Int = 0
        set(value) { if (field != value) { field = value; requestLayout() } }
    var nativeHeightPx: Int = 0
        set(value) { if (field != value) { field = value; requestLayout() } }

    private val handler = Handler(Looper.getMainLooper())
    private var downX = 0f
    private var downY = 0f
    private var downWindowX = 0
    private var downWindowY = 0
    private var longFired = false
    private val longRunnable = Runnable {
        // v55 ROOT CAUSE (random page edit while swiping to the
        // App Library): during a book swipe this view travels
        // WITH the finger, so local ev.x/ev.y stay put and the
        // slop check in onInterceptTouchEvent never cancels the
        // timer. Check the two things that cannot lie: the
        // page-swipe guard, and this view's WINDOW position
        // having moved since the down.
        val loc = IntArray(2); getLocationOnScreen(loc)
        val slop = ViewConfiguration.get(context).scaledTouchSlop
        if (InteractionGuard.longPressSuppressed() ||
            hypot((loc[0] - downWindowX).toFloat(),
                (loc[1] - downWindowY).toFloat()) > slop) {
            longFired = false
            return@Runnable
        }
        longFired = true
        onLongPress?.invoke()
    }

    private fun cancelLongTimer() = handler.removeCallbacks(longRunnable)

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        if (interceptAll) {
            cancelLongTimer()
            return true
        }
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                longFired = false
                downX = ev.x; downY = ev.y
                val loc = IntArray(2); getLocationOnScreen(loc)
                downWindowX = loc[0]; downWindowY = loc[1]
                cancelLongTimer()
                handler.postDelayed(longRunnable, LONG_PRESS_MS)
            }
            MotionEvent.ACTION_MOVE -> {
                val slop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
                if (!longFired &&
                    hypot(ev.x - downX, ev.y - downY) > slop) cancelLongTimer()
            }
            MotionEvent.ACTION_POINTER_DOWN -> cancelLongTimer()
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                cancelLongTimer()
                // Long-press already fired: intercept the
                // release so the widget child is cancelled
                // instead of clicked.
                if (longFired) return true
            }
        }
        return super.onInterceptTouchEvent(ev)
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (interceptAll || longFired) {
            if (ev.actionMasked == MotionEvent.ACTION_UP ||
                ev.actionMasked == MotionEvent.ACTION_CANCEL) longFired = false
            return true
        }
        return super.onTouchEvent(ev)
    }

    // v61 (Barney: Duolingo widget purple top ~60%,
    // black empty bottom inside its frame): RemoteViews
    // roots often arrive wrap-content height, so the
    // provider content letterboxes inside the host.
    // Force the RemoteViews child to fill the host
    // bounds — content = footprint at any span/scale.
    // (Provider-internal fixed layouts can still
    // letterbox inside their own root; nothing a host
    // can do beyond giving it the full bounds.)
    override fun onViewAdded(child: android.view.View) {
        super.onViewAdded(child)
        child.layoutParams = android.widget.FrameLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.MATCH_PARENT)
        applyContentTransform(child)
    }

    private fun applyContentTransform(child: android.view.View) {
        child.pivotX = 0f
        child.pivotY = 0f
        child.scaleX = contentScale
        child.scaleY = contentScale
    }

    // v74 (Barney video): scaled content cropped/off-
    // centre — at 200% only the right half of the
    // composition showed, text cut at the right edge.
    // Root cause: the child was MEASURED at the full
    // footprint (MATCH_PARENT), then merely re-laid-out
    // at native size in onLayout. Layout without measure
    // keeps the child's internal positions from the
    // footprint-size measure, so scaling about the
    // top-start pivot pushed the composition's centre
    // to the footprint's right/bottom edge and cropped
    // the rest. The child must be measured at native
    // size too, so its internal layout is the native
    // composition and scaling fills the footprint
    // symmetrically — same picture as 100%, bigger.
    override fun onMeasure(widthMeasureSpec: Int,
                           heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val cw = if (nativeWidthPx > 0) nativeWidthPx
            else measuredWidth
        val ch = if (nativeHeightPx > 0) nativeHeightPx
            else measuredHeight
        for (i in 0 until childCount) {
            getChildAt(i).measure(
                MeasureSpec.makeMeasureSpec(cw,
                    MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(ch,
                    MeasureSpec.EXACTLY))
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int,
                          right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            // v73: child at native size, scaled to fill
            // the footprint (see contentScale). At 100%
            // native == host size, plain fill as before.
            val cw = if (nativeWidthPx > 0) nativeWidthPx else width
            val ch = if (nativeHeightPx > 0) nativeHeightPx else height
            if (child.width != cw || child.height != ch ||
                child.left != 0 || child.top != 0)
                child.layout(0, 0, cw, ch)
            applyContentTransform(child)
        }
    }

    override fun onDetachedFromWindow() {
        cancelLongTimer()
        super.onDetachedFromWindow()
    }

    companion object {
        const val LONG_PRESS_MS = 450L
    }
}
