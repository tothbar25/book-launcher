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

    /* v202 Item W (widget-host audit, Izzy's
     * clipped widgets): the v73/v74 DISTORT LAYER
     * IS REMOVED from this view — contentScale,
     * nativeWidthPx/nativeHeightPx, the EXACTLY
     * re-measure of the RemoteViews child at a
     * divided "native" size, and the scale-to-fill
     * transform about the top-start pivot. The
     * provider is now told the footprint itself
     * (widgetFootprintDp's reported pair) and this
     * view IS the footprint, so AppWidgetHostView
     * measures and lays its child out natively at
     * exactly the size the provider composed for:
     * no scale factor other than 1.0 is ever
     * applied to the child, and nothing is sliced
     * beyond what the provider itself draws for
     * that size. The rounded-corner clip (Compose
     * squircle + clipToOutline in WidgetView) is
     * a design feature and stays. Posture changes
     * re-layout by re-telling the provider the new
     * footprint (WidgetView's size-key options
     * push), never by scaling. Do not rebuild a
     * transform here — that is the regression this
     * build removes. */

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
    // bounds — the child then lays its own content out
    // natively across the full footprint it was told.
    // (Provider-internal fixed layouts can still
    // letterbox inside their own root; nothing a host
    // can do beyond giving it the full bounds.)
    // v202 Item W: NO transform is applied here any
    // more, and the v74 onMeasure/onLayout overrides
    // (EXACTLY re-measure + native re-layout) are
    // deleted — AppWidgetHostView's own measure/layout
    // runs, at the footprint, untouched.
    override fun onViewAdded(child: android.view.View) {
        super.onViewAdded(child)
        child.layoutParams = android.widget.FrameLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.MATCH_PARENT)
    }

    override fun onDetachedFromWindow() {
        cancelLongTimer()
        super.onDetachedFromWindow()
    }

    companion object {
        const val LONG_PRESS_MS = 450L
    }
}
