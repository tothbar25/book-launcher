package com.walhsys.foldduo

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Toast

/**
 * v82 (Barney: split still not working, only window
 * mode). v81's trampoline had three faults Samsung
 * could each refuse on:
 * 1. Theme.Translucent — a translucent activity is
 *    not a resizeable split pane; the system will
 *    not hold it in multi-window, so the adjacent
 *    launch had no pane to pair with and the target
 *    opened full screen. Now opaque (manifest),
 *    plain dark surface for the brief moment shown.
 * 2. It launched the target from onCreate, before
 *    this window was resumed/focused — adjacent is
 *    relative to the calling activity's window, so
 *    launch from onResume once we are the foreground
 *    full-screen activity (docs: 12L+ full-screen
 *    activity launching adjacent enters split).
 * 3. Hand-back used NEW_TASK|REORDER_TO_FRONT,
 *    which brings the previous app's whole task to
 *    the front and collapses any split. Now the
 *    previous app is launched INTO this task/pane
 *    (flags stripped, no NEW_TASK), then we finish,
 *    leaving previous app + target split.
 * Also: MULTIPLE_TASK restored on the target (its
 * own task in the other pane), excludeFromRecents
 * dropped (split stages live in recents), Samsung
 * multiwindow support declared in the manifest.
 * setLaunchWindowingMode is @TestApi/hidden — not
 * used (Play safety). If the OEM still refuses,
 * target opens full screen and we say so plainly
 * instead of silently pretending; Pop-up window
 * remains the working route.
 */
class SplitTrampolineActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private var launched = false
    private var handedBack = false
    private var handBackLaunched = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val v = View(this)
        v.setBackgroundColor(Color.rgb(16, 16, 22))
        setContentView(v)
    }

    override fun onResume() {
        super.onResume()
        if (launched) return
        launched = true
        val pkg = intent.getStringExtra(EXTRA_PKG)
        val cls = intent.getStringExtra(EXTRA_CLASS)
        if (pkg == null || cls == null) { finish(); return }
        // Post so this window is fully the foreground
        // full-screen activity before adjacent launch.
        OverlayDiagnostics.log(this, "split",
            "trampoline resume target=$pkg/$cls " +
            "foreground=" +
            intent.getStringExtra(EXTRA_FOREGROUND) +
            " multiWindow=$isInMultiWindowMode")
        window.decorView.post {
            val target = Intent(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(ComponentName(pkg, cls))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_MULTIPLE_TASK or
                    Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT)
            try { startActivity(target) }
            catch (e: Exception) {
                OverlayDiagnostics.log(this, "split",
                    "target launch failed: $e")
                finish(); return@post }
            OverlayDiagnostics.log(this, "split",
                "adjacent launch sent")
            handler.postDelayed({ handBack() }, 600)
            handler.postDelayed({ handBack() }, 1300)
            handler.postDelayed({ handBack() }, 2200)
            handler.postDelayed({ giveUp() }, 3500)
        }
    }

    override fun onMultiWindowModeChanged(
            isInMultiWindowMode: Boolean) {
        super.onMultiWindowModeChanged(isInMultiWindowMode)
        OverlayDiagnostics.log(this, "split",
            "multiWindowModeChanged=$isInMultiWindowMode")
        if (isInMultiWindowMode)
            handler.postDelayed({ handBack() }, 250)
    }

    private fun handBack() {
        if (handedBack || isFinishing) return
        if (!isInMultiWindowMode) return
        handedBack = true
        val foregroundPkg =
            intent.getStringExtra(EXTRA_FOREGROUND)
        // v119 (Barney: split collapses / never
        // triggers visually): two collapse causes.
        // (1) Without usage access the foreground
        // package is unknown, hand-back launched
        // nothing and finish() removed the only
        // occupant of this pane, collapsing split.
        // Fall back to Boo(k) home in this pane so
        // split is visible and an app can be picked.
        // (2) finish() 250ms after launching the
        // hand-back app raced its resume; finishing
        // the task root before it covered us also
        // collapsed the pane. Now finish only from
        // onStop, once the hand-back app actually
        // covers this activity.
        val back = if (foregroundPkg != null &&
            foregroundPkg != packageName)
            packageManager
                .getLaunchIntentForPackage(foregroundPkg)
            else Intent(this, MainActivity::class.java)
        OverlayDiagnostics.log(this, "split",
            "handBack foreground=$foregroundPkg " +
            "launch=${back?.component}")
        if (back != null) {
            back.flags = Intent.FLAG_ACTIVITY_NO_ANIMATION
            try { startActivity(back)
                handBackLaunched = true }
            catch (e: Exception) {
                OverlayDiagnostics.log(this, "split",
                    "handBack launch failed: $e") }
        }
        // Safety: if onStop never comes (hand-back
        // app already resumed in pane), finish late
        // rather than holding the pane forever.
        handler.postDelayed({
            if (!isFinishing && handBackLaunched) {
                OverlayDiagnostics.log(this, "split",
                    "finish (late safety)")
                finish() } }, 4000)
    }

    override fun onStop() {
        super.onStop()
        if (handBackLaunched && !isFinishing) {
            OverlayDiagnostics.log(this, "split",
                "covered by hand-back app, finishing")
            finish()
        }
    }

    private fun giveUp() {
        if (isFinishing) return
        OverlayDiagnostics.log(this, "split",
            "giveUp check multiWindow=" +
            "$isInMultiWindowMode handedBack=$handedBack")
        if (isInMultiWindowMode) {
            // In split: never finish as sole pane
            // occupant. Hand back (or stay visible).
            if (!handedBack) handBack()
            return
        }
        if (!handedBack) {
            // OEM refused the split (target is full
            // screen). Say so plainly; Pop-up window
            // is the route that works on this device.
            try { Toast.makeText(this,
                tr("Split screen is not available right now"),
                Toast.LENGTH_LONG).show() }
            catch (e: Exception) { }
        }
        finish()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    companion object {
        const val EXTRA_PKG = "split_pkg"
        const val EXTRA_CLASS = "split_class"
        const val EXTRA_FOREGROUND = "split_foreground"
    }
}
