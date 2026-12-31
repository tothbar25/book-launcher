package com.walhsys.foldduo

import android.app.Notification
import android.app.ActivityOptions
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import android.app.PendingIntent
import android.app.RemoteInput
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.asImageBitmap

data class IslandEvent(
    val id: Int,
    val appLabel: String,
    val title: String,
    val text: String,
    val pkg: String,
    // Tap target: the notification's own contentIntent (opens the app / live
    // activity that triggered it). Null only if the posting app supplied none;
    // the UI then falls back to launching the package.
    val contentIntent: PendingIntent? = null,
    val ongoing: Boolean = false,
    val icon: ImageBitmap? = null,
    val key: String = "",
    // v26 live activity / media (Barney: YouTube playing shows
    // media controls/progress in the capsule, not a plain
    // notification card; live activities take precedence).
    val isMedia: Boolean = false,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val positionAtElapsedMs: Long = 0L,
    val mediaControls: MediaControls? = null,
    /** v76: app brand colour (ARGB) for the coloured
     *  media button; 0 = none/grey, use theme accent. */
    val appColour: Int = 0,
    // v29 call live activity + notification actions (Answer /
    // Decline / Hang up / Mute, Reply, Mark read...). Actions are
    // the notification's own PendingIntents, sent with BAL opt-in.
    val isCall: Boolean = false,
    /** v58: incoming ringing call (answer/decline present) —
     *  stays full until answered/declined; ongoing calls
     *  follow the normal 2s pancake rule. */
    val callRinging: Boolean = false,
    val callStartedAtMs: Long = 0L,
    val actions: List<CapsuleAction> = emptyList(),
    /** v102: StatusBarNotification.postTime of the shade
     *  notification behind this event (0 = synthetic/
     *  unknown). The media X records it so the same
     *  stopped notification cannot re-seed the capsule,
     *  while a genuinely newer post can. */
    val postTimeMs: Long = 0L
) {
    fun callElapsedMs(): Long =
        if (callStartedAtMs > 0L)
            (System.currentTimeMillis() - callStartedAtMs)
                .coerceAtLeast(0L) else 0L
    /** Live position, extrapolated while playing. */
    fun livePositionMs(): Long {
        if (durationMs <= 0) return positionMs
        val pos = if (isPlaying && positionAtElapsedMs > 0)
            positionMs + ((SystemClock.elapsedRealtime() -
                positionAtElapsedMs) * playbackSpeed).toLong()
            else positionMs
        return pos.coerceIn(0L, durationMs)
    }
    fun progressFraction(): Float =
        if (durationMs > 0) (livePositionMs().toFloat() / durationMs)
            .coerceIn(0f, 1f) else 0f
}

class CapsuleAction(val label: String, val intent: PendingIntent?,
                    val semanticAction: Int = 0,
                    // v68: RemoteInputs were dropped, so tapping
                    // Reply sent the bare PendingIntent and the
                    // app opened its reply screen instead of
                    // replying inline (Barney: action buttons
                    // "just open the app itself").
                    val remoteInputs: Array<RemoteInput>? = null) {
    // Identity for the post() update dedupe: PendingIntents
    // are recreated on every repost, so compare what the
    // user sees, not the PI object.
    override fun equals(other: Any?): Boolean =
        other is CapsuleAction && label == other.label &&
            semanticAction == other.semanticAction &&
            (remoteInputs == null) == (other.remoteInputs == null)
    override fun hashCode(): Int =
        31 * label.hashCode() + semanticAction
}

/** v68 (Barney: capsule buttons like End call just open
 *  the app): what a notification action IS, from its
 *  semantic action first (reliable), label words second.
 *  Pure for tests. Semantic values are
 *  Notification.Action.SEMANTIC_ACTION_*. */
enum class CapsuleActionKind { EndCall, Answer, Reply, Dismissive, Generic }
fun capsuleActionKind(label: String, semanticAction: Int,
                      hasRemoteInput: Boolean): CapsuleActionKind {
    if (hasRemoteInput ||
        semanticAction == Notification.Action.SEMANTIC_ACTION_REPLY)
        return CapsuleActionKind.Reply
    when (semanticAction) {
        Notification.Action.SEMANTIC_ACTION_MARK_AS_READ,
        Notification.Action.SEMANTIC_ACTION_DELETE,
        Notification.Action.SEMANTIC_ACTION_ARCHIVE ->
            return CapsuleActionKind.Dismissive
    }
    val t = label.trim().lowercase()
    val endWords = setOf("end call", "hang up", "decline",
        "reject", "hívás vége", "elutasítás", "ablehnen",
        "auflegen", "refuser", "raccrocher", "rechazar",
        "colgar", "rifiuta", "riattacca")
    if (t in endWords || "end call" in t || "hang up" in t)
        return CapsuleActionKind.EndCall
    val answerWords = setOf("answer", "accept", "fogadás",
        "annehmen", "répondre", "responder", "rispondi")
    if (t in answerWords) return CapsuleActionKind.Answer
    val dismissWords = setOf("mark as read", "mark read",
        "archive", "delete", "olvasottnak jelölés",
        "archiválás", "törlés")
    if (t in dismissWords) return CapsuleActionKind.Dismissive
    if (t == "reply" || t == "válasz")
        return CapsuleActionKind.Reply
    return CapsuleActionKind.Generic
}

/** Capsule state after an action fires successfully.
 *  Pure for tests. */
enum class CapsuleAfterAction { DismissCapsule, Minimise, Stay }
fun capsuleAfterAction(kind: CapsuleActionKind): CapsuleAfterAction =
    when (kind) {
        CapsuleActionKind.Dismissive ->
            CapsuleAfterAction.DismissCapsule
        // v69 (Barney video: Hang up tapped, capsule
        // vanished, status-bar call timer kept counting):
        // sending the PendingIntent does not prove the
        // call ended — BAL can swallow it silently, and
        // dismiss() then hid a live call. End call
        // minimises to the bubble and performAction
        // verifies: the call notification leaving the
        // shade is what clears the capsule; if it is
        // still there seconds later, say so and stay.
        CapsuleActionKind.EndCall -> CapsuleAfterAction.Minimise
        // Answered: call UI may come forward; capsule
        // minimises so returning never finds it expanded.
        CapsuleActionKind.Answer -> CapsuleAfterAction.Minimise
        CapsuleActionKind.Reply,
        CapsuleActionKind.Generic -> CapsuleAfterAction.Stay
    }

/** Media transport: MediaSession controller preferred (state +
 *  controls), notification action PendingIntents as fallback. */
class MediaControls(
    val controller: MediaController?,
    val prevIntent: PendingIntent?,
    val playPauseIntent: PendingIntent?,
    val nextIntent: PendingIntent?,
    // v103: the notification's own deleteIntent (the
    // player's "notification dismissed" route, which
    // many players wire to stop playback + end PiP)
    // and a context for the MEDIA_STOP key dispatch.
    val deleteIntent: PendingIntent? = null,
    val appContext: Context? = null,
    // v106: the player's own close/stop
    // notification action (shade media X) —
    // the route that actually ends YouTube PiP.
    val closeIntent: PendingIntent? = null
) {
    private fun send(pi: PendingIntent?): Boolean =
        // v107: BAL opt-in send (plain pi.send() is
        // silently swallowed by One UI for some
        // routes, as Hang up was in v68).
        if (appContext != null)
            sendCapsulePendingIntent(appContext, pi)
        else try {
            if (pi == null) false
            else { pi.send(); true }
        } catch (e: Exception) { false }
    fun previous() { try { controller?.transportControls?.skipToPrevious()
        ?: send(prevIntent) } catch (e: Exception) { send(prevIntent) } }
    fun next() { try { controller?.transportControls?.skipToNext()
        ?: send(nextIntent) } catch (e: Exception) { send(nextIntent) } }
    /** v102 (Barney): X on the player capsule closes
     *  the WHOLE player, not just pause. v101 called
     *  stop() and then pause() as a floor — pause after
     *  stop can move the session back to a paused state
     *  the player reposts as a live media notification,
     *  resurrecting the capsule. Controller path is now
     *  stop() ONLY. The notification-action toggle is
     *  kept solely for sessions with no controller at
     *  all (no stop route exists there), and only while
     *  playing so it can never start playback. */
    private val closeStarted =
        java.util.concurrent.atomic.AtomicBoolean(false)
    private fun sendPlain(pi: PendingIntent?): Boolean = try {
        if (pi == null) false else { pi.send(); true }
    } catch (e: Exception) { false }
    /** v109 (Barney: PiP closes now but YouTube
     *  reopens black): v107 barrage fired every
     *  route 4x incl global MEDIA_STOP and
     *  pause-after-stop, late rounds hitting a
     *  reopened session. Gentle: pause, wait
     *  paused, ONE terminal shade-X equivalent,
     *  one observation-gated fallback only. */
    fun stop(playing: Boolean,
             cancelShade: () -> Boolean = { false },
             stillInShade: () -> Boolean = { false }) {
        if (!closeStarted.compareAndSet(false, true)) return
        val handler = android.os.Handler(
            android.os.Looper.getMainLooper())
        val terminalFired =
            java.util.concurrent.atomic.AtomicBoolean(false)
        val sessionGone =
            java.util.concurrent.atomic.AtomicBoolean(false)
        var callback: android.media.session
            .MediaController.Callback? = null
        fun cleanup() {
            callback?.let { try {
                controller?.unregisterCallback(it)
            } catch (e: Exception) { } }
            callback = null
        }
        fun fireTerminal() {
            if (!terminalFired.compareAndSet(false, true)) return
            cleanup()
            val usedClose = closeIntent != null
            val cancelled = when {
                usedClose -> { sendPlain(closeIntent); false }
                else -> try { cancelShade() }
                    catch (e: Exception) { false }
            }
            if (!usedClose && !cancelled)
                sendPlain(deleteIntent)
            handler.postDelayed({
                if (!sessionGone.get() &&
                    try { stillInShade() }
                    catch (e: Exception) { false }) {
                    if (usedClose)
                        try { cancelShade() }
                        catch (e: Exception) { }
                    else if (cancelled)
                        sendPlain(deleteIntent)
                }
            }, 1200L)
        }
        if (playing) {
            if (controller != null) try {
                controller.transportControls.pause()
            } catch (e: Exception) { }
            else send(playPauseIntent)
            val cb = object : android.media.session
                .MediaController.Callback() {
                override fun onPlaybackStateChanged(
                        state: android.media.session
                            .PlaybackState?) {
                    if (state?.state == android.media
                            .session.PlaybackState
                            .STATE_PAUSED ||
                        state?.state == android.media
                            .session.PlaybackState
                            .STATE_STOPPED) fireTerminal()
                }
                override fun onSessionDestroyed() {
                    sessionGone.set(true)
                    if (terminalFired
                            .compareAndSet(false, true))
                        cleanup()
                }
            }
            callback = cb
            try { controller?.registerCallback(cb, handler) }
            catch (e: Exception) { }
            handler.postDelayed({ fireTerminal() }, 800L)
        } else handler.postDelayed({ fireTerminal() }, 200L)
    }
    fun playPause(playing: Boolean) {
        try {
            val tc = controller?.transportControls
            if (tc != null) { if (playing) tc.pause() else tc.play() }
            else send(playPauseIntent)
        } catch (e: Exception) { send(playPauseIntent) }
    }
}

/**
 * v23 capsule tap-to-open ROOT CAUSE fix (Barney: "Island is still
 * not opening the corresponding app up on pressing it!!!").
 *
 * The tap detector was firing all along. The failure was the send:
 * a notification's contentIntent is a PendingIntent CREATED BY THE
 * POSTING APP, and since Android 14/15 background-activity-launch
 * (BAL) restrictions silently block a third party (Boo(k)) sending
 * it unless the sender explicitly opts in with
 * ActivityOptions.setPendingIntentBackgroundActivityStartMode(
 * MODE_BACKGROUND_ACTIVITY_START_ALLOWED). Plain pi.send() does
 * NOT throw when BAL blocks it — it just does nothing, and the old
 * code assumed success and dismissed the capsule, so the tap
 * looked dead. Now: opt in on API 34+, and if the send throws (or
 * there is no contentIntent) fall back to launching the package.
 * Returns true if something was dispatched.
 */
fun launchIslandPackage(context: Context, ev: IslandEvent): Boolean = try {
    val launch = context.packageManager
        .getLaunchIntentForPackage(ev.pkg)
        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or
            Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    if (launch != null) { context.startActivity(launch); true }
    else false
} catch (e: Exception) {
    Log.w("Boo(k)", "capsule package launch failed", e); false
}

/** v134: the BAL opt-in API exists only on Android 14+
 *  (API 34). minSdk is 31, and Dávid's Android 12/13 slab
 *  crash-looped into safe mode when a notification action
 *  called it unguarded (NoSuchMethodError — an Error, so
 *  catch (Exception) never saw it). Pure decision so the
 *  SDK boundary is unit-tested. */
internal fun capsuleBalOptIn(sdkInt: Int, isActivity: Boolean,
                             forceBalOptIn: Boolean): Boolean =
    sdkInt >= 34 && (isActivity || forceBalOptIn)

/** Send another app's PendingIntent with the Android 14/15 BAL
 *  opt-in, without which One UI silently swallows it. */
fun sendCapsulePendingIntent(context: Context, pi: PendingIntent?): Boolean {
    if (pi == null) return false
    return try {
        if (capsuleBalOptIn(Build.VERSION.SDK_INT,
                isActivity = true, forceBalOptIn = false)) {
            try {
                val opts = ActivityOptions.makeBasic()
                opts.setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                pi.send(context, 0, null, null, null, null,
                    opts.toBundle())
            } catch (e: LinkageError) {
                // OEM framework missing the API 34 method:
                // a plain send is the pre-14 behaviour and
                // beats crashing the home app.
                Log.w("Boo(k)", "BAL opt-in unavailable, plain send", e)
                pi.send()
            }
        } else pi.send()
        true
    } catch (e: Exception) {
        Log.w("Boo(k)", "capsule PendingIntent failed", e); false
    }
}

/** v68: fire a notification ACTION exactly. Only an
 *  activity PendingIntent gets the BAL opt-in (it is the
 *  only kind that can start an activity, e.g. a Reply
 *  screen with no RemoteInput); broadcast/service actions
 *  (End call, Decline, Mark read, media) are sent plain,
 *  so nothing can turn them into an app launch. A reply
 *  carries its RemoteInput results in the fill-in intent.
 *  Returns false on a cancelled/stale PendingIntent so
 *  the caller can say so instead of opening the app. */
fun sendCapsuleAction(context: Context, action: CapsuleAction,
                      replyText: String? = null,
                      forceBalOptIn: Boolean = false): Boolean {
    val pi = action.intent ?: return false
    return try {
        val fillIn = if (replyText != null &&
                !action.remoteInputs.isNullOrEmpty()) {
            val intent = Intent()
            val results = Bundle()
            action.remoteInputs.forEach {
                results.putCharSequence(it.resultKey, replyText) }
            RemoteInput.addResultsToIntent(
                action.remoteInputs, intent, results)
            intent
        } else null
        // v69: call actions (Hang up/Decline/Answer) get
        // the opt-in whatever the PI kind — Samsung
        // Phone's Hang up sent plain from the capsule
        // did not end the call (Barney video), the same
        // silent BAL swallow as contentIntents. The
        // opt-in cannot turn a broadcast into a launch
        // by itself; it only stops Android blocking
        // whatever the receiver legitimately does.
        if (capsuleBalOptIn(Build.VERSION.SDK_INT,
                pi.isActivity, forceBalOptIn)) {
            try {
                val opts = ActivityOptions.makeBasic()
                opts.setPendingIntentBackgroundActivityStartMode(
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                pi.send(context, 0, fillIn, null, null, null,
                    opts.toBundle())
            } catch (e: LinkageError) {
                Log.w("Boo(k)", "BAL opt-in unavailable, plain send", e)
                pi.send(context, 0, fillIn, null, null)
            }
        } else pi.send(context, 0, fillIn, null, null)
        true
    } catch (e: Exception) {
        Log.w("Boo(k)", "capsule action failed label=${action.label}", e)
        false
    }
}

fun openIslandEvent(context: Context, ev: IslandEvent): Boolean {
    // v29 (Barney: capsule opens the app but not the conversation):
    // the notification's OWN contentIntent goes FIRST again, with
    // the BAL opt-in, so Messenger/WhatsApp open the exact thread
    // (v26's direct-package-first traded the deep link away).
    // BAL can still swallow a send silently, so when Boo(k) was
    // foreground we verify the outcome: if Boo(k) is STILL
    // foreground 1.2s later, nothing opened and we fall back to
    // the direct package launch. In overlay mode the tap comes
    // from over another app and the contentIntent is trusted
    // (that path demonstrably worked), avoiding a double-open.
    val pi = ev.contentIntent
    if (pi != null && sendCapsulePendingIntent(context, pi)) {
        Log.i("Boo(k)", "capsule open contentIntent pkg=${ev.pkg}")
        if (IslandState.launcherForeground.value) {
            val appCtx = context.applicationContext
            Handler(Looper.getMainLooper()).postDelayed({
                if (IslandState.launcherForeground.value) {
                    Log.w("Boo(k)",
                        "capsule contentIntent swallowed, direct launch pkg=${ev.pkg}")
                    launchIslandPackage(appCtx, ev)
                }
            }, 1200L)
        }
        return true
    }
    if (launchIslandPackage(context, ev)) {
        Log.i("Boo(k)", "capsule open direct pkg=${ev.pkg}")
        return true
    }
    Log.w("Boo(k)", "capsule open FAILED pkg=${ev.pkg} pi=${pi != null}")
    Toast.makeText(context,
        tr("Capsule: couldn't open") + " ${ev.appLabel} (${ev.pkg})",
        Toast.LENGTH_LONG).show()
    return false
}

/** v28 Live Capsule CLEAN-SHEET rebuild (Barney: "rework the
 *  whole thing under the hood as a clean sheet — it pops up
 *  randomly, extends when I switch to another app, and still
 *  does not work").
 *
 *  Why the old one misbehaved, structurally:
 *  - expanded/index lived in `remember` inside the composable, so
 *    EVERY fresh composition (returning to the launcher, overlay
 *    window showing, fold/rotate) reset them, and a
 *    LaunchedEffect(firstEventKey) then auto-expanded — the
 *    random pop/extend on app switch.
 *  - That same effect re-fired whenever the first event changed
 *    (dismissal, media repost, ranking), expanding unasked.
 *  - Two competing auto-collapse timers (5s + 8s).
 *  - One hand-rolled pointer detector fighting media-button
 *    clicks and animateContentSize resizes mid-gesture.
 *
 *  Clean sheet: ONE state machine here, shared by the launcher
 *  capsule and the overlay capsule (identical component). The UI
 *  is a pure rendering of this state; composing/disposing it
 *  (app switch, fold, overlay show/hide) changes nothing.
 *
 *  Transitions, exhaustively:
 *  - genuinely NEW notification key -> Expanded(selected=new),
 *    auto-minimise after 5s. Updates to an existing key (media
 *    progress, reposts) update in place and NEVER change mode
 *    or selection.
 *  - tap minimised capsule -> Expanded(selected=that), user-held
 *    (no auto-minimise timer).
 *  - tap expanded card -> minimise first, then open the app;
 *    non-ongoing event is dismissed, ongoing stays minimised.
 *  - long-press expanded -> minimise. Long-press minimised ->
 *    dismiss that event (suppressed until the notification is
 *    actually removed, so reposts cannot resurrect it).
 *  - swipe towards the dock edge: expanded -> minimise,
 *    minimised -> dismiss.
 *  - swipe up/down on expanded card: next/previous card
 *    only; at either end it does nothing (v87).
 *  - selected event removed: select the first remaining; if it
 *    was only auto-expanded, minimise; empty -> Minimised.
 *  Media/live activities sort before notifications (v26, kept);
 *  silent filtering lives in the listener (kept). */
enum class CapsuleMode { Minimised, Expanded }

/** v38 overlay phase: 0 hidden, 1 full capsule, 2 edge pancake.
 *  Over other apps the capsule no longer vanishes when its
 *  pop-up window ends (Barney) — it squashes to a thin pancake
 *  on the screen edge until tapped or he returns to Boo(k).
 *  Expanded and RINGING calls always stay full;
 *  an ongoing call pancakes after its 3s window
 *  (v104). Pure for tests. */
/** v70: capsule keys with no shade backing (orphans). */
fun orphanCapsuleKeys(eventKeys: List<String>,
                      activeKeys: Set<String>): Set<String> =
    eventKeys.filter { it != "test" && it !in activeKeys }
        .toSet()

/** v161 (Barney: capsule overlay top covering
 *  search): the intent-only (For now) minimised
 *  dwell may be armed ONLY on the crossing into
 *  the overlay (phase 0 hidden -> minimised).
 *  Before, refresh() re-armed it whenever the
 *  deadline had passed while the phase was still
 *  minimised — and the dwell wakeup itself calls
 *  refresh() at expiry, so the deadline extended
 *  itself forever and the For now pill never
 *  pancaked, sitting over other apps' top bars
 *  (search included) indefinitely. Pure. */
fun capsuleIntentDwellArm(intentOnly: Boolean,
                          hasEvents: Boolean,
                          foreground: Boolean,
                          expanded: Boolean,
                          overlayPancaked: Boolean,
                          userPancaked: Boolean,
                          overlayPhase: Int,
                          showUntilMs: Long,
                          nowMs: Long): Boolean =
    intentOnly && !hasEvents && !foreground &&
        !expanded && !overlayPancaked &&
        !userPancaked && overlayPhase == 0 &&
        showUntilMs <= nowMs

fun overlayCapsulePhase(hasEvents: Boolean, launcherForeground: Boolean,
                        expanded: Boolean, callActive: Boolean,
                        nowMs: Long, showUntilMs: Long,
                        libraryForeground: Boolean = false,
                        crossingGuardActive: Boolean = false): Int = when {
    // v207 S4 (capsule-flying-bounce trace §1.2):
    // the v44 crossing guard rewrote the phase-1
    // crossing target (below, in the host) but the
    // phase-0 branch here still read the raw
    // launcherForeground: during the guard window
    // after a crossing (leaveLauncherAtMs fresh,
    // the crossing already zeroed showUntilMs), a
    // refresh that still read foreground-true
    // derived phase 0 (Hidden) while the level-
    // triggered phase derivation read it false a
    // beat later and derived Pancake — the §54
    // log's apply-then-hide 34-47ms later, i.e.
    // the visible crossing flicker. While the
    // guard is active the hide is suppressed the
    // same way: the derivation falls through to
    // the pancake branch (showUntilMs was zeroed
    // by the crossing, so nowMs >= showUntilMs
    // holds), and the window's own visibility
    // gate still GONEs the view over home — a
    // genuine quick return home shows nothing,
    // only the geometry no longer collapses and
    // re-grows. !hasEvents still hides at once:
    // no events means no capsule anywhere.
    !hasEvents || (launcherForeground &&
            !crossingGuardActive) -> 0
    expanded || callActive -> 1
    // v108 (Barney videos: capsule crowded the
    // taskbar Library header, title truncated to
    // "App Li...", grid reflowed 2<->3 columns
    // between opens depending on capsule state):
    // the taskbar Library is a Library surface, so
    // the capsule pancakes there like the home
    // Library (v41) instead of the header/grid
    // reserving space for it. Tap pancake summons.
    libraryForeground && nowMs >= showUntilMs -> 2
    nowMs < showUntilMs -> 1
    else -> 2
}

/** v205 Step 1 (capsule-overlay rewrite design
 *  §3 step 1): phase + mode-expanded -> the
 *  window TARGET kind — the ONE representation
 *  of IslandState.mode the overlay host stores
 *  and consumes. Phase 1 with the mode expanded
 *  is the Expanded window; phase 1 minimised
 *  is Mini. Pure. */
fun capsuleWindowKindForPhase(phase: Int,
        expanded: Boolean): CapsuleWindowKind = when {
    phase == 0 -> CapsuleWindowKind.Hidden
    phase == 2 -> CapsuleWindowKind.Pancake
    expanded -> CapsuleWindowKind.Expanded
    else -> CapsuleWindowKind.Mini
}

/** v205 Step 1: THE overlay target derivation —
 *  the policy core above, mapped onto the
 *  window kind in one pure step. The overlay
 *  host's refresh derives its target through
 *  exactly this composition (its post-guard
 *  phase goes through capsuleWindowKindForPhase
 *  with the same expanded reading). Pure. */
fun overlayCapsuleTarget(hasEvents: Boolean,
        launcherForeground: Boolean,
        expanded: Boolean, callActive: Boolean,
        nowMs: Long, showUntilMs: Long,
        libraryForeground: Boolean = false,
        crossingGuardActive: Boolean = false):
        CapsuleWindowKind =
    capsuleWindowKindForPhase(
        overlayCapsulePhase(hasEvents,
            launcherForeground, expanded, callActive,
            nowMs, showUntilMs, libraryForeground,
            crossingGuardActive),
        expanded)

/** v205 Step 1: the legacy Int reading of a
 *  target kind, for the consumers that still
 *  take a phase Int (exclusion rects, the
 *  dwell arm, the outside-touch rule). Computed
 *  from the kind on the spot — never stored, so
 *  it can never shadow or drift from the
 *  target. Round-trips with
 *  capsuleWindowKindForPhase. Pure. */
fun capsuleKindLegacyPhase(
        kind: CapsuleWindowKind): Int = when (kind) {
    CapsuleWindowKind.Hidden -> 0
    CapsuleWindowKind.Pancake -> 2
    CapsuleWindowKind.Mini,
    CapsuleWindowKind.Expanded -> 1
}

/** v104 (Barney 20 Dec: "Ongoing call still keeps the
 *  capsule minimal instead of going back to pancake in
 *  3s on overlay" — supersedes v69's never-pancake):
 *  only a RINGING call stays full. An ongoing call
 *  follows the normal live-activity rule over apps
 *  and on Library/search (v105: on home proper the
 *  bubble simply stays): minimised bubble (icon +
 *  live mm:ss) for 3s, then edge pancake; tap the
 *  pancake for the bubble again, tap that to extend
 *  (timer in both), idle 3s pancakes again; swipe-out
 *  pancakes at once. Pure. */
fun capsuleCallStaysFull(isCall: Boolean,
                         callRinging: Boolean): Boolean =
    isCall && callRinging

/** Home call site (MainActivity) passes only isCall,
 *  so resolve ringing against the live capsule state:
 *  true iff a ringing call is currently in the
 *  capsule. An ongoing call alone returns false, so
 *  the home pancake paths treat it like media. */
fun capsuleCallActive(isCall: Boolean): Boolean =
    isCall && IslandState.events.value.any {
        capsuleCallStaysFull(it.isCall, it.callRinging) }

/** v58 (Barney): live activities (ongoing call/media/timer/
 *  navigation/progress) retract to the pancake after 2s like
 *  everything else — only a RINGING call stays full. Pure. */
fun isLiveActivity(ongoing: Boolean, isCall: Boolean,
                   isMedia: Boolean): Boolean =
    ongoing || isCall || isMedia
fun callIsRinging(actionLabels: List<String>,
                  semanticActions: List<Int>,
                  callTypeExtra: Int): Boolean {
    if (callTypeExtra == 1) return true // CallStyle incoming
    // (Android has no ANSWER/DECLINE semantic actions.)
    val answerWords = setOf("answer", "accept", "decline",
        "reject", "fogadás", "elutasítás", "annehmen",
        "ablehnen", "répondre", "refuser", "responder",
        "rechazar", "rispondi", "rifiuta")
    return actionLabels.any {
        it.trim().lowercase() in answerWords }
}

/** v43 (Barney): the full capsule shows for 3s ONLY when
 *  it opens while already over another app (new pop-up,
 *  pancake summon, or after a minimise there). If the
 *  capsule was already live on the launcher and an app
 *  opens, it pancakes IMMEDIATELY — no grace window. */
const val OVERLAY_SHOW_MS = 3000L // v74: 2s -> 3s (Barney)
const val OVERLAY_AFTER_MINIMISE_MS = 3000L
const val OVERLAY_LEAVE_LAUNCHER_MS = 0L

/** v44 (Barney, video): leaving the launcher pancakes
 *  IMMEDIATELY (no full-capsule beat over the app), and
 *  for this guard window afterwards nothing may bring
 *  the full capsule back over the app — a brief
 *  foreground flip during the app transition, or a
 *  notification repost landing as "new", previously
 *  re-showed it full briefly before pancaking again
 *  (the repeat in his video). User summon (tap on the
 *  pancake), expanded and ringing calls are exempt:
 *  summon sets the phase directly, never via refresh.
 *  Pure for tests. */
const val OVERLAY_CROSSING_GUARD_MS = 2500L

fun overlayReFullSuppressed(nowMs: Long,
                            leaveLauncherAtMs: Long,
                            expanded: Boolean,
                            callActive: Boolean): Boolean =
    leaveLauncherAtMs > 0L && !expanded && !callActive &&
        nowMs - leaveLauncherAtMs in
            0L until OVERLAY_CROSSING_GUARD_MS

/** Minimised capsule height: 22dp icon + 2dp row padding,
 *  inside 9dp bubble padding top and bottom. */
const val CAPSULE_MINI_HEIGHT_DP = 44f

/** v40 (Barney: capsule went slightly too high — centre it
 *  between the top of the dock and the bottom of the status
 *  bar). Returns the capsule's top offset BELOW the status
 *  bar. v43 (Barney): bottom-dock mode places the capsule
 *  in the EXACT same location as right-dock mode, so this
 *  maths no longer branches on dock position at all — the
 *  measured (right-)dock top when known, else the
 *  deterministic full-dock geometry. Launcher and overlay
 *  call this with the same inputs, so the capsule sits at
 *  the identical height on both sides of an app switch and
 *  in every dock mode. Pure for tests. */
fun capsuleTopOffsetDp(dockTopBelowStatusDp: Float?,
                       contentHeightDp: Float): Float {
    val dockTop = dockTopBelowStatusDp
        ?.takeIf { it.isFinite() && it > CAPSULE_MINI_HEIGHT_DP }
        ?: outerDockTopInsetDp(contentHeightDp)
    return ((dockTop - CAPSULE_MINI_HEIGHT_DP) / 2f)
        .coerceIn(8f, 72f)
}

/** v40 (Barney): Discover with the bottom dock in book style
 *  must fade away BEFORE reaching the dock and never overlap
 *  it. The feed viewport therefore ends above the bottom
 *  dock/search pill (118dp, matching the App Library), and
 *  the feed's bottom edge fade runs inside that viewport.
 *  Side dock keeps the small reserve (dock is on the side).
 *  Pure for tests. */
fun discoverBottomInsetDp(sideDock: Boolean): Int =
    if (sideDock) 28 else 118

/** v43 (Barney): bottom-dock capsule = right-dock capsule,
 *  exact same location. The minimised bubble centres in
 *  this fixed rail box anchored to the right edge (left
 *  dock mirrors it), whatever the dock position. The v41
 *  search-button-gap centring is gone. */
const val CAPSULE_RAIL_WIDTH_DP = 92f

/** v96 (Barney screenshots 20 Dec: expanded capsule
 *  over Drive sat higher/tighter top-right than on
 *  the home screen, whose placement is the right
 *  one): expanded card edge inset from the dock-side
 *  screen edge. One constant, used by the shared
 *  SideIsland card in launcher AND overlay, so the
 *  horizontal placement cannot drift. */
const val CAPSULE_EXPANDED_EDGE_INSET_DP = 19f

/** v96: expanded overlay top placement. On the home
 *  screen the expanded card top = status bar +
 *  capsuleTopOffsetDp (statusBarsPadding + padding).
 *  Over other apps the overlay window used to carry
 *  that offset in its window Y, but expanding grows
 *  the window to MATCH_PARENT height for tap-outside,
 *  and a full-height window cannot keep a Y offset —
 *  Android clamps it to the screen top, so the card
 *  jumped up and cropped against the top edge. The
 *  offset now lives INSIDE the full-screen window as
 *  top padding (window Y = 0 while expanded), giving
 *  the identical card top as home on every surface.
 *  Minimised/pancake keep the window-Y anchor
 *  unchanged. Pure for tests. */
fun capsuleExpandedOverlayTopDp(statusBarDp: Float,
                                capsuleTopDp: Float): Float =
    (statusBarDp.coerceAtLeast(0f) +
        capsuleTopDp.coerceAtLeast(0f))

/** v96: overlay window Y by state — 0 while expanded
 *  (full-screen window, offset is internal padding,
 *  see above), the centred capsule anchor otherwise. */
fun capsuleOverlayWindowYDp(expanded: Boolean,
                            capsuleWindowYDp: Float): Float =
    if (expanded) 0f else capsuleWindowYDp

/** v106 (Barney outer screenshots: expanded
 *  bubbles over YouTube sat exactly one status
 *  bar lower than home, again): the recorded
 *  anchor px and internal padding were right,
 *  but the overlay WINDOW FRAME itself sits
 *  below the status bar on Samsung despite
 *  fitInsetsTypes=0 — measured home top ~52px
 *  vs in-app ~140px, the difference being the
 *  status-bar height. Guessing insets caused
 *  every oscillation v96-v105; measure instead:
 *  the overlay reads its window's actual
 *  on-screen top, frameOffsetPx = locY - paramsY
 *  (invariant under Y changes), and compensates
 *  window Y by it. Expanded: Y = -offset, so
 *  the full-screen frame top is the physical
 *  screen top and internal anchor padding lands
 *  the bubbles (both) on the home pixels.
 *  Minimised/pancake: Y = anchor - offset, same
 *  physical top. Self-correcting on any OEM
 *  inset behaviour; offset 0 where fitInsets
 *  is honoured. Pure, tested. */
fun capsuleOverlayWindowYPx(expanded: Boolean,
                            anchorPx: Int,
                            frameOffsetPx: Int): Int =
    // v111 (Barney 15:39/15:40: expanded clipped
    // above the top, then capsule gone in overlay):
    // the 110px was a CLAMP FLOOR, not a frame
    // offset. Without NO_LIMITS, Y=0/-110 both
    // clamped frame to status-bar bottom (110);
    // locY-paramsY read that floor as an offset.
    // With NO_LIMITS honoured, Y=-110 moved frame
    // to -110 (double shift, clipped) and
    // minimised Y=anchor-110 put the whole
    // window above the screen (disappeared).
    // Safe window: Y NEVER negative. Expanded
    // Y=0 + internal anchor padding; minimised/
    // pancake Y=anchor. frameOffsetPx ignored.
    if (expanded) 0 else anchorPx.coerceAtLeast(0)

/** v112 (Barney furious, v105-v111 oscillation:
 *  expanded bubbles over Downloads top ~156px vs
 *  home ~46px on 1248x1736 — exactly one status
 *  bar — while v111 already set Y=0 + NO_LIMITS +
 *  fitInsetsTypes=0 + internal padding=anchor):
 *  STOP guessing whether the frame is inset or
 *  the anchor includes the status bar. Closed-loop
 *  self-calibration: after the window is added /
 *  laid out for a phase, measure the root view's
 *  getLocationOnScreen() top against the intended
 *  physical target top and adjust params.y by
 *  (target - measured). At most two corrections
 *  per phase entry, total correction clamped to
 *  +/-200px, stop when within 2px — it can never
 *  run away, and a clamped frame simply stops
 *  after two tries at a still-visible position.
 *  Correction is per phase + surface bounds
 *  (expanded full-screen frame behaviour can
 *  differ from the small minimised/pancake
 *  window; those two seed each other). Minimised,
 *  pancake and expanded all share the one home
 *  anchor; only the window-top target differs.
 *  Pure, tested. */
const val CAPSULE_CALIBRATION_MAX_PX = 200
const val CAPSULE_CALIBRATION_TOLERANCE_PX = 2
const val CAPSULE_CALIBRATION_MAX_ATTEMPTS = 2

/** Intended physical window-top for a phase.
 *  v142 clean rework (Barney 22 Dec: same retract
 *  bugs ONLY in the overlay, home fine — second
 *  failure, stop patching): the overlay window
 *  top is the physical screen top in EVERY phase
 *  and the home anchor is constant internal top
 *  padding, exactly like home (edge-to-edge root
 *  + status/top padding that never flips).
 *  Before, expanded was Y=0+padding while
 *  minimised/pancake were Y=anchor+no padding,
 *  and the padding flip (Compose) and window
 *  resize/Y move (WindowManager) are inherently
 *  asynchronous — one frame always rendered with
 *  the wrong combination: bubble jumped by the
 *  anchor or clipped inside the 60dp mini
 *  window. Window height now carries the anchor
 *  (anchor+60 mini, anchor+72 pancake, full
 *  expanded) and shrinking/growing the window at
 *  morph end cannot move edge/top-anchored
 *  content. Phase 0 hidden is never calibrated
 *  (1x1 non-touchable). Pure. */
fun capsuleWindowTargetTopPx(expanded: Boolean,
                             phase: Int,
                             anchorPx: Int): Int = 0

/** Next total correction, or null to stop
 *  (already on target, attempts exhausted, or
 *  the clamp leaves nothing more to give). */
fun capsuleCalibrationCorrectionPx(targetTopPx: Int,
                                   measuredTopPx: Int,
                                   currentCorrectionPx: Int,
                                   attemptsUsed: Int): Int? {
    if (attemptsUsed >=
            CAPSULE_CALIBRATION_MAX_ATTEMPTS)
        return null
    val delta = targetTopPx - measuredTopPx
    if (kotlin.math.abs(delta) <=
            CAPSULE_CALIBRATION_TOLERANCE_PX)
        return null
    val next = (currentCorrectionPx + delta)
        .coerceIn(-CAPSULE_CALIBRATION_MAX_PX,
            CAPSULE_CALIBRATION_MAX_PX)
    return if (next == currentCorrectionPx) null
        else next
}

fun capsuleCalibratedYPx(targetTopPx: Int,
                         correctionPx: Int): Int =
    targetTopPx + correctionPx.coerceIn(
        -CAPSULE_CALIBRATION_MAX_PX,
        CAPSULE_CALIBRATION_MAX_PX)

/** v113 (Barney v112 screenshots, pixel-measured
 *  1248x1736: home expanded bubble top 67px,
 *  overlay 177px — still exactly one 110px status
 *  bar low, calibration never corrected): the v112
 *  size guard demanded the expanded window measure
 *  bounds-4dp tall, but the whole point is the
 *  Samsung frame is inset by the status bar (and
 *  nav), so a MATCH_PARENT window measures ~170px
 *  short of bounds and the guard rejected every
 *  measurement. The single view.post also ran
 *  before relayout (old mini size) with no retry.
 *  Ready now means: expanded window is plainly the
 *  big window (over half the surface each way —
 *  inset full-screen passes, mini/pancake never
 *  do); mini/pancake at their exact window height.
 *  Pure, tested. */
fun capsuleCalibrationSizeReady(expanded: Boolean,
                                phase: Int,
                                viewWPx: Int,
                                viewHPx: Int,
                                boundsWPx: Int,
                                boundsHPx: Int,
                                miniWPx: Int,
                                pancakeWPx: Int,
                                pancakeHPx: Int,
                                miniHPx: Int): Boolean =
    when {
        expanded -> viewWPx > boundsWPx / 2 &&
            viewHPx > boundsHPx / 2
        phase == 2 -> viewWPx == pancakeWPx &&
            viewHPx == pancakeHPx
        else -> viewHPx == miniHPx &&
            viewWPx >= miniWPx }

/** v113: Library overlay window size from the
 *  MAXIMUM window bounds (full display, under the
 *  status/nav bars), not currentWindowMetrics
 *  bounds, which exclude the nav bar — Barney:
 *  taskbar background goes under the navigation
 *  bar but the Library sheet stopped above it,
 *  leaving a black strip. Side dock: full height,
 *  width minus rail. Bottom: full width, height
 *  minus the dock band (band already includes the
 *  nav pad). Content keeps its own
 *  navigationBarsPadding on side docks only —
 *  v234 (S2): for the bottom dock the band
 *  already carries the bottom pad, so the
 *  content box no longer pads by the nav inset
 *  a second time; only the sheet background
 *  extends. Pure, tested. */
fun libraryOverlayWindowSizePx(dockPos: String,
                               maxWPx: Int,
                               maxHPx: Int,
                               railPx: Int,
                               bottomBandPx: Int):
        Pair<Int, Int> = when (dockPos) {
    "right", "left" ->
        (maxWPx - railPx).coerceAtLeast(1) to maxHPx
    else -> maxWPx to
        (maxHPx - bottomBandPx).coerceAtLeast(1) }

/** v116 layer order (Barney video: capsule
 *  peeked through the taskbar; it should be
 *  above it as a layer): capsule, taskbar and
 *  Library rail are all TYPE_APPLICATION_OVERLAY,
 *  so z-order is add order — taskbar windows
 *  added later sat above the capsule. The
 *  capsule is now raised above every taskbar
 *  window add by recreating its window with a
 *  FRESH ComposeView (add new, dispose+remove
 *  old). The v112 dead raise re-added the SAME
 *  view, whose composition had been disposed
 *  on detach — visible but touch-dead. A fresh
 *  view composes alive; all capsule state lives
 *  in IslandState, so nothing resets. Library /
 *  search are activities, already below overlay
 *  windows. Pure, tested. */
fun capsuleSummonAvailable(taskbarShown: Boolean,
                           libraryOpen: Boolean): Boolean =
    true

/** v116: raise the capsule only when a taskbar
 *  window was actually added (that is the only
 *  event that can put a same-layer window above
 *  it) and the capsule overlay is enabled —
 *  never start the capsule service for a user
 *  who turned it off. Pure, tested. */
fun capsuleRaiseNeeded(taskbarWindowAdded: Boolean,
                       islandOverlay: Boolean,
                       islandOn: Boolean): Boolean =
    taskbarWindowAdded && islandOverlay && islandOn

/** v112: capsule zone bottom (dp from screen
 *  top) the side taskbar trigger must clear:
 *  pancake window bottom = anchor (v141, no
 *  lift) + 72dp height. Anchor is the recorded
 *  home top
 *  (clamped as in the overlay); fallback before
 *  home is shown is status bar + max home offset. */
fun capsuleZoneBottomDp(anchorDp: Int): Int =
    anchorDp.coerceIn(16, 140) + 72

/** v110 (Barney outer screenshots 15:19, expanded
 *  bubbles over Downloads exactly 110px — one
 *  status bar at density ~3 — lower than home,
 *  again): v106 compensated with a NEGATIVE
 *  window Y, but the overlay window lacked
 *  FLAG_LAYOUT_NO_LIMITS, so Android clamped the
 *  frame to the status-bar inset and the
 *  compensation never landed. The flag is now set
 *  (IslandOverlay), so negative Y is honoured and
 *  the one measured anchor lands on the home
 *  pixels in every state. Measurement guard:
 *  only accept a frame-offset reading taken at a
 *  non-negative params Y — at negative Y a clamped
 *  frame would read locY-paramsY inflated by the
 *  clamp and run away on every refresh. Pure. */
/** v110 pancake gesture, ONE owner: tap or inward
 *  swipe summons, long-press dismisses. Pure. */
enum class PancakeGesture { None, Summon, Dismiss, Minimise }
fun pancakeGestureAction(dxDp: Float, dyDp: Float,
                         durationMs: Long,
                         islandLeft: Boolean,
                         released: Boolean,
                         longPressChoice: String = "dismiss"):
        PancakeGesture {
    val inward = if (islandLeft) dxDp else -dxDp
    if (inward > 12f) return PancakeGesture.Summon
    if (!released) return PancakeGesture.None
    if (durationMs >= 500L &&
        kotlin.math.abs(dxDp) < 12f &&
        kotlin.math.abs(dyDp) < 12f)
        return pancakeLongPressAction(longPressChoice)
    if (kotlin.math.abs(dxDp) < 16f &&
        kotlin.math.abs(dyDp) < 16f)
        return PancakeGesture.Summon
    return PancakeGesture.None
}

/** v198: capsule swipe-out recognition as a pure
 *  DISPLACEMENT decision — the pancake drag's
 *  pattern (pancakeGestureAction above), not
 *  detectDragGestures. Barney (v196 device):
 *  swipe-out on the overlay worked only with a
 *  very deliberate FAST swipe. The old detector
 *  waited out the touch slop inside
 *  detectDragGestures and accumulated dragAmount
 *  only AFTER slop, so the pre-slop travel never
 *  counted toward the threshold, and a slow drag
 *  sat in the slop-arbitration zone — where a
 *  competing detector consuming the pointer
 *  (the pill's own clickable children, the
 *  expanded column's scrollable) silently
 *  cancels the drag — for many events; a fast
 *  flick crossed slop + threshold inside one
 *  event batch and survived. This decision
 *  measures TOTAL displacement from the finger-
 *  down point: every pixel counts from the
 *  first move, at any speed. Dominant axis wins;
 *  vertical = card cycle on the expanded
 *  bubbles, pancake on the minimised pill (the
 *  call sites' lambdas decide, as before).
 *  Pure, tested. */
enum class CapsuleSwipeAction {
    None, Edge, Away, VerticalUp, VerticalDown }

fun capsuleSwipeDecision(dxDp: Float, dyDp: Float,
                         islandLeft: Boolean,
                         thresholdDp: Float):
        CapsuleSwipeAction {
    val adx = kotlin.math.abs(dxDp)
    val ady = kotlin.math.abs(dyDp)
    if (maxOf(adx, ady) <= thresholdDp)
        return CapsuleSwipeAction.None
    if (ady >= adx)
        return if (dyDp < 0f)
            CapsuleSwipeAction.VerticalUp
        else CapsuleSwipeAction.VerticalDown
    val towardsEdge = if (islandLeft) dxDp < 0f
        else dxDp > 0f
    return if (towardsEdge) CapsuleSwipeAction.Edge
        else CapsuleSwipeAction.Away
}

/** v203: the capsuleSwipe detector's gesture
 *  bookkeeping, extracted pure from the
 *  modifier's loop (MainActivity.capsuleSwipe
 *  is now a thin pointer adapter over this
 *  tracker, so the logic that decides a
 *  swipe is the logic the tests execute).
 *  The rules are the v198 loop's, unchanged:
 *  total displacement from the finger-down
 *  point decides via capsuleSwipeDecision;
 *  a move that arrives ALREADY CONSUMED
 *  before the swipe fires aborts the gesture
 *  outright (the expanded stack's scroll won
 *  — scroll-wins is a settled rule); after
 *  firing, no move can fire or abort again
 *  (the modifier consumes the tail). The
 *  abort rule is exactly why the stream
 *  matters (divergence audit Q2): in a
 *  stream re-dispatched as copies through
 *  the overlay's touch proxy, the visual
 *  view's inner consumers leave early moves
 *  consumed, so a slow ordinary swipe
 *  aborted before its threshold — the same
 *  tracker over the native stream home
 *  receives fires it. Pure. */
class CapsuleSwipeTracker(
        private val islandLeft: Boolean,
        private val thresholdDp: Float) {
    var fired = false; private set
    var aborted = false; private set

    /** One move: [dxDp]/[dyDp] are the total
     *  displacement from the down point,
     *  [consumed] is whether this change
     *  arrived already consumed. Returns the
     *  action to fire, or null (keep waiting,
     *  the gesture died, or it already
     *  fired). */
    fun onMove(dxDp: Float, dyDp: Float,
               consumed: Boolean):
            CapsuleSwipeAction? {
        if (fired || aborted) return null
        if (consumed) {
            aborted = true
            return null
        }
        val action = capsuleSwipeDecision(
            dxDp, dyDp, islandLeft, thresholdDp)
        if (action == CapsuleSwipeAction.None)
            return null
        fired = true
        return action
    }
}

fun capsuleFrameOffsetAccepted(locYPx: Int,
                               paramsYPx: Int,
                               currentPx: Int): Int {
    if (paramsYPx < 0) return currentPx
    val off = locYPx - paramsYPx
    return if (off in -200..600) off else currentPx
}

/** v106: is this media notification action the
 *  player's own close/stop route (the shade
 *  media-controls X, which ends PiP)? Pure. */
fun mediaCloseActionTitle(title: String): Boolean {
    val t = title.lowercase()
    return listOf("close", "stop", "dismiss",
        "exit", "bezár", "leállít", "kilép")
        .any { it in t }
}

/** v107: semantic action first (SEMANTIC_ACTION_STOP
 *  = 15; blank/icon-only/localised titles), title
 *  fallback. Pure. */
fun mediaCloseAction(title: String,
                     semanticAction: Int): Boolean =
    semanticAction == 15 ||
        mediaCloseActionTitle(title)

/** v107: custom session action match on stable ID
 *  as well as display name. Pure. */
fun mediaCloseCustomAction(id: String?,
                           name: String?): Boolean =
    mediaCloseActionTitle(id ?: "") ||
        mediaCloseActionTitle(name ?: "")

/** v107: repeat close rounds always fire (the
 *  paused/stopped state is exactly when the shade
 *  cancel becomes honourable); only a destroyed
 *  session stops them. Pure. */
fun mediaCloseRepeatFires(sessionDestroyed: Boolean):
        Boolean = !sessionDestroyed

/** v97 (Barney screenshots 20 Dec 00:49, outer
 *  screen: expanded capsule over My Files still sat
 *  ~36dp — one status bar — LOWER than home): the
 *  capsule overlay window never opted out of system
 *  window insets, so Android inset its frame below
 *  the status bar and v96's internal status-bar
 *  padding counted the status bar a second time
 *  (minimised window Y double-counted it too).
 *  fitInsetsTypes = 0 (as the taskbar has had since
 *  v79) makes window Y/height physical-screen
 *  coordinates, so status + capsuleTopOffsetDp is
 *  the exact home card top. Pure for tests. */
const val CAPSULE_OVERLAY_FIT_INSETS_TYPES = 0

/** v99 (Barney 01:06 outer screenshots, same
 *  measurement as v97: card top home y=60px vs
 *  over My Files y=169px, density ~3): v97's
 *  fitInsetsTypes=0 changed nothing, because the
 *  status bar was never double-counted — on home
 *  WindowInsets.statusBars reads 0 (no status bar
 *  in his screenshots), so the home card top is
 *  capsuleTopOffsetDp alone (~20dp), while the
 *  overlay added the status_bar_height RESOURCE
 *  (~36dp) on top. Guessing the status term from
 *  either side oscillates; anchor to the measured
 *  home card top instead, recorded per surface
 *  like the v88 taskbar frame. Fallback is the
 *  old status+offset maths until home is shown
 *  once on that surface. Pure for tests. */
fun capsuleOverlayTopDp(recordedTopDp: Float,
                        recordedWDp: Int, recordedHDp: Int,
                        screenWDp: Int, screenHDp: Int,
                        fallbackDp: Float): Float =
    if (recordedTopDp.isFinite() &&
        recordedTopDp in 0f..200f &&
        recordedWDp == screenWDp &&
        recordedHDp == screenHDp)
        recordedTopDp
    else fallbackDp.coerceAtLeast(0f)

/** v101 (Barney 09:47: expanded media over YouTube
 *  lower than home again): v99 kept ONE recorded
 *  frame, overwritten by whichever surface (inner/
 *  outer) showed home last — on the other surface
 *  the exact-match failed and the status-resource
 *  fallback sat it one status bar lower. Record
 *  per surface.
 *
 *  v102 (Barney inner-landscape screenshots: home
 *  card top near the screen top, over YouTube ~one
 *  status bar lower — the fourth oscillation):
 *  v101's lookup returned the FIRST recorded entry
 *  whenever the exact dims missed ("any recorded
 *  home top beats the status guess"). Entries are
 *  insertion-ordered, so on inner landscape a miss
 *  applied the inner-PORTRAIT top — and portrait's
 *  taller content height centres the capsule lower
 *  (capsuleTopOffsetDp), which is exactly the
 *  reported drop. A miss is easy: home records the
 *  ACTIVITY's Configuration dims while the overlay
 *  looked up the SERVICE's, and the two need not
 *  agree to the dp (inset basis / rounding), quite
 *  apart from a service configuration lagging a
 *  rotation. The overlay now keys by the actual
 *  window metrics (IslandOverlay), and this lookup
 *  is orientation-aware so a wrong-orientation top
 *  can never be applied again:
 *  - exact dims win, whatever order entries are in;
 *  - else the NEAREST entry of the same dims shape
 *    (landscape-shaped / portrait-shaped / square —
 *    shape, not posture label, so the Pixel inner
 *    display whose natural dims are portrait-shaped
 *    stays consistent between record and lookup)
 *    within CAPSULE_FRAME_NEAR_DP total dimension
 *    distance — absorbs activity-vs-service basis
 *    and px->dp rounding differences;
 *  - swapped dims (the other orientation of the same
 *    display) and far surfaces are NEVER used:
 *    -1 tells the caller to use its fallback maths
 *    for the actual surface instead. Pure. */
const val CAPSULE_FRAME_NEAR_DP = 96
fun capsuleFrameTopFor(frames: String, screenWDp: Int,
                       screenHDp: Int): Float {
    if (screenWDp <= 0 || screenHDp <= 0) return -1f
    val shape = screenWDp.compareTo(screenHDp)
    var bestTop = -1f
    var bestDist = Int.MAX_VALUE
    frames.split(';').forEach { entry ->
        val parts = entry.split(':')
        if (parts.size == 2) {
            val dims = parts[0].split('x')
            val top = parts[1].toFloatOrNull()
            val w = dims.getOrNull(0)?.toIntOrNull()
            val h = dims.getOrNull(1)?.toIntOrNull()
            if (w != null && h != null && w > 0 && h > 0 &&
                top != null && top.isFinite() &&
                top in 0f..200f) {
                if (w == screenWDp && h == screenHDp)
                    return top
                if (w.compareTo(h) == shape) {
                    val dist = kotlin.math.abs(w - screenWDp) +
                        kotlin.math.abs(h - screenHDp)
                    if (dist <= CAPSULE_FRAME_NEAR_DP &&
                        dist < bestDist) {
                        bestDist = dist; bestTop = top } } } } }
    return bestTop }
fun capsuleFramesWith(frames: String, top: Float,
                      w: Int, h: Int): String {
    val kept = frames.split(';').filter { entry ->
        entry.isNotBlank() &&
            !entry.startsWith("${w}x${h}:") }
    return (kept + "${w}x${h}:$top").joinToString(";") }

/** v103 (Barney: Muse "Download complete" expanded
 *  over YouTube sat ~110px lower than home, home top
 *  y~60px — the fifth capsule-placement oscillation,
 *  so clean rework, no more patching): ONE shared
 *  anchor source, in PHYSICAL PIXELS, keyed by the
 *  physical window-metrics bounds in pixels on BOTH
 *  sides. Root causes of the oscillation, all removed:
 *  (1) home recorded keyed by activity Configuration
 *  dp while the overlay looked up by service
 *  window-metrics dp — different inset basis AND, on
 *  a foldable, possibly a different display density
 *  in the service resources, so the exact surface
 *  missed and a fallback applied; (2) the fallback
 *  added the status_bar_height RESOURCE on top of
 *  the home offset, while home's statusBars inset
 *  reads 0 in his screenshots — one status bar too
 *  low, every time the record missed; (3) dp
 *  conversions on both sides rounded differently.
 *  Now: home records its card top in px against its
 *  window-metrics bounds px; the overlay reads the
 *  same bounds px and places window Y / expanded
 *  padding at that exact px. No density, no status
 *  term, no dp anywhere in the anchor. Exact bounds
 *  win; nearest same-shape bounds within tolerance
 *  (rotation/fold rounding) next; swapped dims (the
 *  other orientation) and far surfaces NEVER apply.
 *  Fallback before home is shown once on a surface:
 *  the home offset formula alone (status inset 0,
 *  as home reads it), converted once. Pure, tested. */
const val CAPSULE_ANCHOR_NEAR_PX = 320
fun capsuleAnchorTopPx(framesPx: String, boundsWPx: Int,
                       boundsHPx: Int): Int {
    if (boundsWPx <= 0 || boundsHPx <= 0) return -1
    val shape = boundsWPx.compareTo(boundsHPx)
    var bestTop = -1
    var bestDist = Int.MAX_VALUE
    framesPx.split(';').forEach { entry ->
        val parts = entry.split(':')
        if (parts.size == 2) {
            val dims = parts[0].split('x')
            val top = parts[1].toIntOrNull()
            val w = dims.getOrNull(0)?.toIntOrNull()
            val h = dims.getOrNull(1)?.toIntOrNull()
            if (w != null && h != null && w > 0 && h > 0 &&
                top != null && top in 0..800) {
                if (w == boundsWPx && h == boundsHPx)
                    return top
                if (w.compareTo(h) == shape) {
                    val dist = kotlin.math.abs(w - boundsWPx) +
                        kotlin.math.abs(h - boundsHPx)
                    if (dist <= CAPSULE_ANCHOR_NEAR_PX &&
                        dist < bestDist) {
                        bestDist = dist; bestTop = top } } } } }
    return bestTop }
fun capsuleAnchorsWith(framesPx: String, topPx: Int,
                       wPx: Int, hPx: Int): String {
    val kept = framesPx.split(';').filter { entry ->
        entry.isNotBlank() &&
            !entry.startsWith("${wPx}x${hPx}:") }
    return (kept + "${wPx}x${hPx}:$topPx").joinToString(";") }

/** v102 (Barney: X on the player capsule must close
 *  the WHOLE player): one deliberate media X, by
 *  notification key. postTimeMs is the dismissed
 *  notification's post time; dismissedAtMs is when
 *  he tapped X. */
data class MediaDismissal(val postTimeMs: Long,
                          val dismissedAtMs: Long,
                          val wasPlaying: Boolean = false)
/** Stop/cancel churn window: a player reposting its
 *  stopped/paused notification with a fresh post
 *  time inside this long after X is the same player
 *  being closed, not a new one. */
const val MEDIA_DISMISS_RESEED_GRACE_MS = 30_000L
/** v102: may this media event re-enter the capsule
 *  after a deliberate X on the same key? v101 relied
 *  on dismissedKeys, but removeByKey/reconcile clear
 *  that the moment the shade removal lands — and
 *  onNotificationRemoved then re-seeds from the
 *  shade, so a player reposting its stopped state
 *  (same key) brought the capsule straight back.
 *  Rules: playback running again is genuinely new
 *  (never suppressed, caller clears the record);
 *  the same notification (post time not newer than
 *  the dismissed one) stays suppressed however long
 *  the shade keeps it; a newer post time inside the
 *  churn grace is still the closing player; a newer
 *  post time after the grace is a genuinely new
 *  notification (caller clears). Pure. */
fun mediaReseedSuppressed(dismissal: MediaDismissal?,
                          eventPostTimeMs: Long,
                          eventPlaying: Boolean,
                          nowMs: Long): Boolean {
    if (dismissal == null) return false
    // v108 (Barney video: X while YouTube PiP was
    // PLAYING, stop refused, capsule resurrected
    // seconds later because "playing again" cleared
    // the suppression — playback never stopped).
    // Playing is only genuinely new when it was not
    // already playing at the X. If it was, the same
    // player stays suppressed for the churn grace;
    // after that a still-playing PiP honestly
    // re-enters (its X can be tried again).
    if (eventPlaying && !dismissal.wasPlaying) return false
    if (eventPlaying && dismissal.wasPlaying)
        return nowMs <= dismissal.dismissedAtMs +
            MEDIA_DISMISS_RESEED_GRACE_MS
    if (eventPostTimeMs <= dismissal.postTimeMs) return true
    return nowMs <= dismissal.dismissedAtMs +
        MEDIA_DISMISS_RESEED_GRACE_MS
}

/** v103 (Barney video: Amazon "Dispatched" in the
 *  shade, badge 2, grouped — capsule showed only
 *  Samsung Capture): capsule inclusion is defined by
 *  SHADE VISIBILITY as Android reports it.
 *  - IMPORTANCE_LOW is silent (no sound) but VISIBLE
 *    in the shade: include (Amazon dispatch channel).
 *  - IMPORTANCE_MIN is the minimised/silent section,
 *    NONE is not shown at all: exclude — truly
 *    silent/minimised system entries stay out.
 *  - Legacy priority LOW visible: include; MIN: out.
 *  - Group summary: children represent the group;
 *    a summary with NO children in the active list
 *    IS the visible shade entry: include it.
 *  - Suspended: out. Live activities: always in.
 *  Notification dots keep their stricter non-silent
 *  rule separately. Pure, tested. */
/** v108 (Barney video): Samsung SystemUI posts a
 *  media ongoing-activity group summary whose
 *  title is the raw internal name
 *  "MediaOngoingActivity" / "1 more notification".
 *  It duplicates the player's own live capsule
 *  (YouTube) as a normal notification with a raw
 *  internal label. Exclude that summary only;
 *  genuine SystemUI notifications stay. Pure. */
fun capsuleIsSystemMediaSummary(pkg: String,
                                title: String,
                                text: String): Boolean =
    capsuleExcludedPackage(pkg)

/** v108 (Barney): no SystemUI notifications in the
 *  capsule at all — incl. the "1 more
 *  notification" / MediaOngoingActivity summary.
 *  Pure. */
fun capsuleExcludedPackage(pkg: String): Boolean =
    pkg == "com.android.systemui"

/** v108 (Barney): dismissing a capsule card must
 *  not jump back to the beginning of the list.
 *  Selection lands on the next surviving card at
 *  the same index (the one that slides into the
 *  dismissed card's place), or the previous card
 *  when the dismissed one was last. Pure. */
fun capsuleKeyAfterRemoval(beforeKeys: List<String>,
                           survivingKeys: Set<String>,
                           selectedKey: String?): String? {
    if (selectedKey == null) return null
    if (selectedKey in survivingKeys) return selectedKey
    val idx = beforeKeys.indexOf(selectedKey)
    if (idx < 0) return beforeKeys.firstOrNull {
        it in survivingKeys }
    for (i in idx + 1 until beforeKeys.size)
        if (beforeKeys[i] in survivingKeys)
            return beforeKeys[i]
    for (i in idx - 1 downTo 0)
        if (beforeKeys[i] in survivingKeys)
            return beforeKeys[i]
    return null
}

fun capsuleIncludesNotification(
        importance: Int, priority: Int,
        isGroupSummary: Boolean,
        hasGroupChildren: Boolean,
        isSuspended: Boolean,
        isLive: Boolean): Boolean {
    if (isSuspended) return false
    if (isGroupSummary && hasGroupChildren) return false
    if (isLive) return true
    if (importance <=
        android.app.NotificationManager.IMPORTANCE_MIN)
        return false
    @Suppress("DEPRECATION")
    if (priority <= android.app.Notification.PRIORITY_MIN)
        return false
    return true
}

/** v199 (Barney 25 Dec 11:50): WhatsApp's random
 *  "checking for new messages" pop-ups flash in
 *  the capsule for a second, then go. Two layers:
 *  (1) this signature filter — WhatsApp's
 *  transient check notification NEVER earns a
 *  capsule presence, however long it lingers;
 *  (2) the general min-dwell below, so no app
 *  can flicker the capsule with a notification
 *  that vanishes inside the dwell. Real WhatsApp
 *  messages are untouched: they carry a sender
 *  title and message text, never this text. The
 *  match is the exact check phrase in the title
 *  or text, case-insensitive, WhatsApp packages
 *  only — no other app's wording can trip it.
 *  Media/call events are never this notification
 *  (guarded by the caller-visible flags). Pure. */
val CAPSULE_WHATSAPP_PACKAGES =
    setOf("com.whatsapp", "com.whatsapp.w4b")
const val CAPSULE_CHECK_PHRASE =
    "checking for new messages"
fun capsuleIsTransientCheckNotification(
        pkg: String, title: String, text: String,
        isMedia: Boolean, isCall: Boolean): Boolean {
    if (isMedia || isCall) return false
    if (pkg !in CAPSULE_WHATSAPP_PACKAGES)
        return false
    return title.lowercase()
        .contains(CAPSULE_CHECK_PHRASE) ||
        text.lowercase()
            .contains(CAPSULE_CHECK_PHRASE)
}

/** v199: the min-dwell (ms) a plain notification
 *  must survive before it earns a capsule
 *  presence — Barney's "~a second". Live
 *  activities (calls, media, ongoing live
 *  categories) are exempt: a ringing phone must
 *  not wait out a debounce. Pure decisions
 *  below; IslandState owns the pending map and
 *  the promotion beat. */
const val CAPSULE_NOTIFICATION_DWELL_MS = 1000L
fun capsuleDwellApplies(ongoing: Boolean,
                        isCall: Boolean,
                        isMedia: Boolean): Boolean =
    !isLiveActivity(ongoing, isCall, isMedia)
/** Still inside the dwell at [nowMs]. A missing
 *  post time (synthetic events) is never pending
 *  — it has no shade life to prove. Pure. */
fun capsuleDwellPending(postTimeMs: Long,
                        nowMs: Long,
                        dwellMs: Long =
                            CAPSULE_NOTIFICATION_DWELL_MS):
        Boolean =
    postTimeMs > 0L &&
        nowMs - postTimeMs in 0L until dwellMs
fun capsuleDwellDeadlineMs(postTimeMs: Long,
        dwellMs: Long =
            CAPSULE_NOTIFICATION_DWELL_MS): Long =
    postTimeMs + dwellMs

/** v99 softened this to .16 thinking the divider
 *  was Barney's light line; v100 (Barney): that
 *  line is vertical, not the divider — set the
 *  divider back as it was. */
const val DOCK_DIVIDER_ALPHA = 0.35f

/** v83 (Barney screenshot): a WIDE minimised capsule
 *  may sit as close to the screen edge as the dock.
 *  The side-dock surface (58dp icon + 20dp padding
 *  = 78dp) centres in the same 92dp rail, so its
 *  edge inset is (92-78)/2 = 7dp on paper, but the
 *  rendered dock surface is icon*1.10+20dp padding
 *  (7 icons at 54dp = 79.4dp, inset ~6.3dp) and the
 *  bubble width estimate over-counted "+1" text
 *  (20dp vs ~14dp rendered), so centring maths left
 *  a ~10dp inset in Barney's v83 screenshot. v84:
 *  wide bubbles anchor their actual edge at this
 *  inset directly — no estimate in the result. */
const val CAPSULE_WIDE_EDGE_INSET_DP = 6f
/** Dock surface width the rule compares against:
 *  58dp icon + 20dp padding. Narrower capsules
 *  keep their existing centred inset (Barney
 *  refinement); as-wide-or-wider get exactly the
 *  dock's 7dp. */
const val DOCK_SURFACE_WIDTH_DP = 78f

/** v61 (Barney: 2 apps + "+" flush against the screen
 *  edge): minimised bubble width estimate. The bubble is
 *  centred in the 92dp rail anchored at the edge, so a
 *  bubble wider than the rail (2 icons + overflow, call
 *  timer) drew past the edge. Estimate from the same
 *  metrics SharedMiniBubble uses. Pure, tested. */
/** v75 (Barney: play triangle still off centre
 *  VERTICALLY in minimised capsule): media glyphs are
 *  DRAWN geometry, never text. The old minimised glyph
 *  was a Text "\u25b6"/"\u2016" — font ascent/descent
 *  padding puts the ink off the row centre and no
 *  padding nudge fixes it across fonts. Vertices in a
 *  24x24 box: play triangle spans y 5..19 (centre 12 =
 *  box centre), pause bars y 5..19, both symmetric
 *  about the horizontal midline. Pure, tested. */
fun mediaPlayTriangle24(): List<Pair<Float, Float>> =
    listOf(8f to 5f, 19f to 12f, 8f to 19f)
fun mediaPauseBars24(): List<FloatArray> = listOf(
    floatArrayOf(6f, 5f, 4f, 14f),
    floatArrayOf(14f, 5f, 4f, 14f))

/** v77 (Barney): minimised capsule shows ONE icon
 *  per app — two Clock notifications must not show
 *  the Clock icon twice. Distinct packages in
 *  order, with their notification counts (badge).
 *  Expanded still lists every notification. Pure. */
fun miniCapsuleApps(pkgs: List<String>):
        List<Pair<String, Int>> {
    val counts = linkedMapOf<String, Int>()
    pkgs.forEach { counts[it] = (counts[it] ?: 0) + 1 }
    return counts.entries.map { it.key to it.value }
}

/** v105 (Barney outer screenshot: timer 1:08:12,
 *  red icon count 2, "+2" wrapped onto two lines at
 *  the edge): the width estimate counted NEITHER
 *  the per-app count badge (~9dp rendered) NOR an
 *  hour-long timer (allowance assumed mm:ss), so
 *  the container came up ~8dp short of the actual
 *  bubble and the last item (+N, at the dock edge)
 *  was squeezed into wrapping. The estimate now
 *  counts everything SharedMiniBubble renders —
 *  badge counts, the actual timer text (h:mm:ss
 *  included), overflow digits — at a generous
 *  per-character allowance (11sp SemiBold digits
 *  render ~6.1dp, colons ~3.1dp) scaled by
 *  fontScale, so the container always fits the
 *  bubble and the bubble grows inward from its
 *  dock-edge anchor instead of wrapping. Defaults
 *  keep the old callers safe: no timer text passed
 *  assumes h:mm:ss, and miniCapsuleContainerForApps
 *  derives badge counts from the package list.
 *  Pure, tested. */
const val CAPSULE_MINI_CHAR_DP = 7f
const val CAPSULE_MINI_COLON_DP = 4f

/** Rendered-width allowance for minimised-bubble
 *  text ("+12", "1:08:12", a count badge). */
fun miniTextWidthDp(text: String,
                    fontScale: Float = 1f): Float =
    text.sumOf { if (it == ':')
        CAPSULE_MINI_COLON_DP.toDouble()
        else CAPSULE_MINI_CHAR_DP.toDouble() }
        .toFloat() * fontScale.coerceAtLeast(0.5f)

/** Call timer text as SharedMiniBubble shows it
 *  (m:ss, h:mm:ss past an hour). Pure. */
fun capsuleMiniTimerText(elapsedMs: Long): String {
    val totalSec = (elapsedMs / 1000).coerceAtLeast(0)
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val sec = totalSec % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, sec)
        else "%d:%02d".format(m, sec)
}

/** Badge counts for the two shown apps, same rule
 *  SharedMiniBubble renders by: a count only when
 *  the app has >1 notification and is not the
 *  call/media item (those show timer/glyph). */
fun miniShownBadgeCounts(shown: List<IslandEvent>,
        appCounts: List<Pair<String, Int>>): List<Int> =
    shown.map { ev ->
        val n = appCounts.firstOrNull {
            it.first == ev.pkg }?.second ?: 1
        if (n > 1 && !ev.isCall && !ev.isMedia) n else 1
    }

fun miniBubbleWidthDp(shownCount: Int, total: Int,
                      hasCall: Boolean, hasMedia: Boolean,
                      badgeCounts: List<Int> = emptyList(),
                      timerText: String? = null,
                      fontScale: Float = 1f,
                      showOverflow: Boolean = true,
                      showBadges: Boolean = true): Float {
    val overflow = showOverflow && total > 2
    var w = 20f + shownCount * 26f // padding + icon+pad
    val items = shownCount + if (overflow) 1 else 0
    if (items > 1) w += 7f * (items - 1) // spacing
    if (overflow) w += miniTextWidthDp(
        "+${total - 2}", fontScale)
    if (showBadges) badgeCounts.take(shownCount)
        .filter { it > 1 }.forEach {
            w += 3f + miniTextWidthDp(
                it.toString(), fontScale) }
    if (hasCall) w += 4f + maxOf(
        // Floor keeps the settled mm:ss width; an
        // hour timer (passed, or assumed when the
        // caller passes no text) widens past it.
        38f * fontScale.coerceAtLeast(0.5f),
        miniTextWidthDp(timerText ?: "0:00:00",
            fontScale))
    // Independent: call timer on one shown item and
    // media glyph on the other both take width.
    if (hasMedia) w += 16f // spacer + play/pause glyph
    return w
}

/** v69: container the minimised bubble centres in.
 *  The rail alone (92dp) CLIPPED a 2-icon + call-timer
 *  bubble — Barney's video shows the timer as just
 *  "0". Widening the container by twice the edge
 *  shift keeps the bubble centred in it with exactly
 *  the dock's 7dp edge inset, and fitting bubbles keep the
 *  plain 92dp rail centred on the dock column. Pure. */
/** v84: as-wide-or-wider-than-dock bubble (the
 *  edge-anchoring rule's threshold). Pure. */
/** v103 (Barney inner-landscape screenshot):
 *  minimised bubble narrower than the dock
 *  (<78dp: icon-only/single-icon narrow) centres
 *  ON the dock centre (offset 0). Messenger+timer
 *  (~88dp) is above the threshold and keeps its
 *  exact current edge-anchored position. Pure. */
fun miniBubbleCentreOffsetDp(shownCount: Int,
        total: Int, hasCall: Boolean,
        hasMedia: Boolean,
        badgeCounts: List<Int> = emptyList(),
        timerText: String? = null,
        fontScale: Float = 1f): Float {
    val w = miniBubbleWidthDp(shownCount, total,
        hasCall, hasMedia, badgeCounts, timerText,
        fontScale)
    return if (w < DOCK_SURFACE_WIDTH_DP) 0f
        else (w - DOCK_SURFACE_WIDTH_DP) / 2f
}

fun miniCapsuleIsWide(shownCount: Int, total: Int,
                      hasCall: Boolean,
                      hasMedia: Boolean,
                      badgeCounts: List<Int> = emptyList(),
                      timerText: String? = null,
                      fontScale: Float = 1f): Boolean =
    miniBubbleWidthDp(shownCount, total, hasCall,
        hasMedia, badgeCounts, timerText,
        fontScale) >= DOCK_SURFACE_WIDTH_DP

fun miniCapsuleContainerWidthDp(shownCount: Int, total: Int,
                                hasCall: Boolean,
                                hasMedia: Boolean,
                                badgeCounts: List<Int> =
                                    emptyList(),
                                timerText: String? = null,
                                fontScale: Float = 1f,
                                showOverflow: Boolean = true,
                                showBadges: Boolean = true):
        Float =
    // v84: never narrower than the 92dp rail — a
    // narrow bubble centres in the full rail with
    // its proper inset, never clipped at the edge
    // (Barney screenshot: Messenger icon half off
    // screen when container maths shrank/mismatched).
    maxOf(CAPSULE_RAIL_WIDTH_DP,
        CAPSULE_RAIL_WIDTH_DP + 2f * miniBubbleEdgeShiftDp(
            shownCount, total, hasCall, hasMedia,
            badgeCounts, timerText, fontScale,
            showOverflow, showBadges))

/** v84 ROOT CAUSE (narrow capsule clipped at edge):
 *  outer/overlay container maths used raw events
 *  (take 2, total = event count) while the bubble
 *  itself dedupes to one icon per app (v77) — the
 *  two widths disagreed and the transition/window
 *  could clip the rendered bubble. One deduped
 *  metrics source for launcher, overlay and bubble:
 *  shown = first 2 distinct apps, total = distinct
 *  app count. Pure. */
fun miniCapsuleContainerForApps(orderedPkgs: List<String>,
                                shownHasCall: Boolean,
                                shownHasMedia: Boolean,
                                badgeCounts: List<Int>? = null,
                                timerText: String? = null,
                                fontScale: Float = 1f,
                                screenWidthDp: Int = 0): Float {
    val apps = miniCapsuleApps(orderedPkgs)
    // v105: badge counts derived from the package
    // list when the caller does not pass the exact
    // shown-item counts — an uncounted badge was
    // half the "+2 wraps" bug. (Derived counts may
    // over-count a call/media app's badge, which
    // only adds slack; exact counts come from
    // miniShownBadgeCounts.)
    val badges = badgeCounts ?: apps.take(2).map {
        it.second }
    return miniCapsuleLayout(
        minOf(2, apps.size), apps.size,
        shownHasCall, shownHasMedia, badges,
        timerText, fontScale, screenWidthDp)
        .containerWidthDp
}

/** v105 narrow-screen plan: the container grows
 *  inward from the dock-edge anchor to fit the
 *  whole bubble, capped so it never crosses the
 *  screen. If the full bubble cannot fit the cap,
 *  the overflow "+N" is dropped first, then the
 *  count badges — icons and the call timer are
 *  never dropped and text never wraps (the
 *  CapsuleMini* texts are single-line no-wrap;
 *  only a pathological <~140dp-wide surface could
 *  still clip). screenWidthDp 0 = uncapped (the
 *  settled behaviour on every real surface: the
 *  widest realistic bubble is ~175dp). Pure. */
data class MiniCapsuleLayout(
    val containerWidthDp: Float,
    val showOverflow: Boolean,
    val showBadges: Boolean)

fun miniCapsuleLayout(shownCount: Int, total: Int,
                      hasCall: Boolean, hasMedia: Boolean,
                      badgeCounts: List<Int> = emptyList(),
                      timerText: String? = null,
                      fontScale: Float = 1f,
                      screenWidthDp: Int = 0):
        MiniCapsuleLayout {
    val cap = if (screenWidthDp > 0)
        screenWidthDp - 2f * CAPSULE_WIDE_EDGE_INSET_DP
        else Float.MAX_VALUE
    for ((overflow, badges) in listOf(
            true to true, false to true,
            false to false)) {
        val w = miniCapsuleContainerWidthDp(
            shownCount, total, hasCall, hasMedia,
            badgeCounts, timerText, fontScale,
            overflow, badges)
        if (w <= cap) return MiniCapsuleLayout(
            w, overflow, badges)
    }
    return MiniCapsuleLayout(cap, false, false)
}

/** v209 (capsule-expand-jump trace §2.4/§6 S1):
 *  THE mini plan — one derivation's whole output:
 *  the layout (container width + the overflow/
 *  badge drop decisions), the bubble width the
 *  layout was judged on, and the derivation's
 *  inputs, recorded so the DiagLog witness can
 *  name them. Pre-v209 the width was a bare
 *  Float re-derived independently at every
 *  consumer (host latch, host composition
 *  parameter, the composition's own derivation
 *  inside SideIsland) from live state at
 *  different instants — the morph's start size
 *  came from the composition's re-derivation
 *  while the window and the log carried the
 *  host's, and a shown app's notification count
 *  crossing 1<->2 between the two readings moved
 *  the start size by exactly one badge width
 *  (10.56dp at fontScale 1.08): the filmed
 *  expansion jump. The overlay host now derives
 *  this plan ONCE per beat and publishes it;
 *  every overlay consumer reads the published
 *  object, so the latch and the morph start are
 *  the same number because they are the same
 *  value. Home does not consume the plan — it
 *  keeps its in-composition derivation. Pure
 *  data.
 *  v210 (S1, capsule-v209-jump trace Q0/Q0c):
 *  the plan now also carries WHAT the mini
 *  renders — the shown events' keys, in
 *  order — not only how wide it renders.
 *  v209 unified the width onto this plan but
 *  left the branch deriving the shown set
 *  live from IslandState, and the tap's own
 *  writes (tapMinimised: selectedKey +
 *  group-selection keys) reach that live
 *  derivation with ZERO beats of latency
 *  while the morph starts only after the
 *  host's asynchronous refresh beat — so the
 *  at-rest pill presented the post-tap
 *  arrangement for at least one frame before
 *  the morph's first frame existed: the
 *  filmed tap-time step. The keys ride the
 *  same snapshot the width already came
 *  from, so content and geometry publish in
 *  the same beat — the beat that flips the
 *  window — restoring home's fusion (home
 *  reads the mode in the same composition
 *  pass as the content change). The branch
 *  resolves the keys against the live event
 *  list, so icons and the call timer stay
 *  the current objects; the SELECTION (which
 *  events, in which order) and the counts
 *  are the plan's. */
data class CapsuleMiniPlan(
    val layout: MiniCapsuleLayout,
    val bubbleWidthDp: Float,
    val shownCount: Int,
    val totalCount: Int,
    val badgeCounts: List<Int>,
    val hasCall: Boolean,
    val hasMedia: Boolean,
    val timerText: String?,
    val fontScale: Float,
    /** v210 (S1): the shown events' keys, in
     *  render order — the plan's content,
     *  published with its geometry. */
    val shownKeys: List<String> = emptyList())

/** v209: the ONE mini derivation, as a pure
 *  function of one input snapshot. The host
 *  reads live state into these inputs once per
 *  beat and every consumer projects from the
 *  returned plan; two calls over the same
 *  snapshot agree by construction, and a badge
 *  flip BETWEEN snapshots moves the plan whole
 *  (the S4 agreement tests pin both). The
 *  bubble width is judged with the layout's
 *  own drop decisions, exactly as the
 *  composition's wide test judged it. Pure,
 *  tested. */
fun capsuleMiniPlanFor(
        shownCount: Int, totalCount: Int,
        hasCall: Boolean, hasMedia: Boolean,
        badgeCounts: List<Int> = emptyList(),
        timerText: String? = null,
        fontScale: Float = 1f,
        screenWidthDp: Int = 0,
        shownKeys: List<String> = emptyList()):
        CapsuleMiniPlan {
    val layout = miniCapsuleLayout(
        shownCount, totalCount, hasCall, hasMedia,
        badgeCounts, timerText, fontScale,
        screenWidthDp)
    val bubbleW = miniBubbleWidthDp(
        shownCount, totalCount, hasCall, hasMedia,
        badgeCounts, timerText, fontScale,
        showOverflow = layout.showOverflow,
        showBadges = layout.showBadges)
    return CapsuleMiniPlan(
        layout = layout,
        bubbleWidthDp = bubbleW,
        shownCount = shownCount,
        totalCount = totalCount,
        badgeCounts = badgeCounts,
        hasCall = hasCall,
        hasMedia = hasMedia,
        timerText = timerText,
        fontScale = fontScale,
        shownKeys = shownKeys)
}

/** v210 (S1): the ONE mini derivation over an
 *  event snapshot — the pure core the overlay
 *  host's deriveMiniPlan() delegates to. The
 *  host reads live state (events + the three
 *  selection keys + fontScale + surface cap)
 *  into these arguments ONCE per beat; this
 *  function decides the shown pair by the one
 *  canonical order, their exact badge counts,
 *  the timer text and — since v210 — the
 *  shown KEYS, and wraps them in the plan.
 *  Extracted from the host so the executing
 *  tests can drive the exact derivation the
 *  host runs, over the exact tap-style writes
 *  that convicted v209: two calls over the
 *  same snapshot agree by construction, and
 *  a selection write BETWEEN snapshots moves
 *  the derived content whole — the property
 *  the publication (below) then times.
 *  Pure (the call timer text reads the wall
 *  clock through the event, as the host's
 *  derivation always has). */
fun capsuleMiniPlanForEvents(
        events: List<IslandEvent>,
        selectedKey: String?,
        lastLiveKey: String?,
        lastNormalKey: String?,
        fontScale: Float,
        screenWidthDp: Int): CapsuleMiniPlan {
    // v148: intent-only pill plan (no events).
    if (events.isEmpty())
        return CapsuleMiniPlan(
            layout = MiniCapsuleLayout(
                CAPSULE_INTENT_MINI_WIDTH_DP,
                showOverflow = false,
                showBadges = false),
            bubbleWidthDp =
                CAPSULE_INTENT_MINI_WIDTH_DP,
            shownCount = 0, totalCount = 0,
            badgeCounts = emptyList(),
            hasCall = false, hasMedia = false,
            timerText = null,
            fontScale = fontScale,
            shownKeys = emptyList())
    // v141: one canonical order — window,
    // container, bubble and (v210) the rendered
    // content all come from the same two slots.
    val ordered = capsuleCanonicalOrder(events,
        selectedKey, lastLiveKey, lastNormalKey)
    val appCounts = miniCapsuleApps(
        ordered.map { it.pkg })
    val shown = appCounts.take(2).map { (pkg, _) ->
        ordered.first { it.pkg == pkg } }
    return capsuleMiniPlanFor(
        shownCount = shown.size,
        totalCount = appCounts.size,
        hasCall = shown.any { it.isCall },
        hasMedia = shown.any { it.isMedia },
        badgeCounts = miniShownBadgeCounts(
            shown, appCounts),
        timerText = shown.firstOrNull { it.isCall }
            ?.let { capsuleMiniTimerText(
                it.callElapsedMs()) },
        fontScale = fontScale,
        screenWidthDp = screenWidthDp,
        shownKeys = shown.map { it.key })
}

/** v210 (S1): the mini plan PUBLICATION —
 *  the timing half of the fix, as a pure
 *  core the overlay host owns and delegates
 *  to. Beats publish (publishMiniPlan, once
 *  per applyTarget beat); consumers read
 *  the last published value (current). A
 *  state write BETWEEN beats — the tap's
 *  selection writes above all — changes
 *  NOTHING any consumer can see until the
 *  next beat republishes: that is the whole
 *  contract (the morph starts from the pill
 *  exactly as displayed at tap time; the
 *  tap's own effects first become visible
 *  in the flip beat, whose composition
 *  engages the morph). Ordinary traffic
 *  republishes in its own beat exactly as
 *  before, so the at-rest mini still tracks
 *  genuine notification changes — the fix
 *  changes WHEN tap-caused writes become
 *  visible, never WHETHER traffic updates.
 *  current() derives + publishes only when
 *  no beat has published yet (the first
 *  window birth can precede the first
 *  applyTarget on some raise paths); it
 *  never re-derives over an existing
 *  publication. Plain value, main-thread
 *  confined like the host's other beat
 *  state. Pure, tested. */
class CapsuleMiniPlanPublication {
    var published: CapsuleMiniPlan? = null
        private set

    fun publish(plan: CapsuleMiniPlan):
            CapsuleMiniPlan {
        published = plan
        return plan
    }

    fun current(
            derive: () -> CapsuleMiniPlan):
            CapsuleMiniPlan =
        published ?: publish(derive())
}

/** v210 (S2, capsule-v209-jump trace Q3):
 *  the OUTGOING-branch latch — the same hole
 *  as the tap beat, one beat later, closed
 *  in the composition. While an expansion
 *  morph is in flight, the mini branch is
 *  the SizeTransform's initial-size content:
 *  if a republication lands mid-flight
 *  (a badge or selection change crossing
 *  the ~260ms window — the input flickers
 *  on a seconds timescale), an unlatched
 *  branch re-renders and re-measures, the
 *  running size animation re-bases, and the
 *  clip's travelling edge corrects in one
 *  step. The latch freezes the plan the
 *  outgoing branch consumes at morph start
 *  for the flight's duration; the settled
 *  state consumes the then-current plan.
 *  Policy: running + target-expanded holds
 *  the FIRST plan captured for the flight
 *  (later calls during the same flight
 *  never replace it); any other state —
 *  settled, or the target flipped back to
 *  minimised mid-flight (the mini becomes
 *  the INCOMING branch, which must converge
 *  on the current plan) — releases. Pure,
 *  tested; the composition drives it from
 *  the morph transition's own edges and
 *  reads consumed() inside the branch. */
class CapsuleMiniOutgoingLatch {
    private var latched: CapsuleMiniPlan? = null

    val isLatched: Boolean
        get() = latched != null

    fun onTransitionState(
            targetExpanded: Boolean,
            running: Boolean,
            current: CapsuleMiniPlan) {
        latched = when {
            running && targetExpanded ->
                latched ?: current
            else -> null
        }
    }

    /** The plan the mini branch consumes
     *  right now: the latched plan while a
     *  flight holds it, else the current
     *  (published) plan. */
    fun consumed(current: CapsuleMiniPlan):
            CapsuleMiniPlan = latched ?: current
}

/** Inward shift so a wider-than-rail bubble keeps the
 *  dock's 7dp edge inset (v83, was 10dp); fitting
 *  bubbles stay centred on the dock column (shift 0).
 *  Pure, tested. */
fun miniBubbleEdgeShiftDp(shownCount: Int, total: Int,
                          hasCall: Boolean, hasMedia: Boolean,
                          badgeCounts: List<Int> = emptyList(),
                          timerText: String? = null,
                          fontScale: Float = 1f,
                          showOverflow: Boolean = true,
                          showBadges: Boolean = true): Float {
    val w = miniBubbleWidthDp(shownCount, total, hasCall,
        hasMedia, badgeCounts, timerText, fontScale,
        showOverflow, showBadges)
    // v83 refinement: only as-wide-or-wider-than-dock
    // capsules take the dock inset; narrower keep
    // the existing centred inset (shift 0).
    return if (w < DOCK_SURFACE_WIDTH_DP) 0f
        else (w - CAPSULE_RAIL_WIDTH_DP) / 2f +
            CAPSULE_WIDE_EDGE_INSET_DP
}

/** v76: is this ARGB a real colour (not grey/black/
 *  white)? Grey buttons stay grey (Barney). Pure. */
fun isBrandColour(argb: Int): Boolean {
    if (argb == 0) return false
    val r = (argb shr 16) and 0xFF
    val g = (argb shr 8) and 0xFF
    val b = argb and 0xFF
    val max = maxOf(r, g, b); val min = minOf(r, g, b)
    return max > 40 && (max - min) > 48
}

/** v76: dominant saturated colour from icon pixels,
 *  0 when the icon is essentially grey. Pure. */
fun brandColourFromPixels(pixels: IntArray): Int {
    var rSum = 0L; var gSum = 0L; var bSum = 0L; var n = 0
    for (px in pixels) {
        val a = (px ushr 24) and 0xFF
        if (a < 200) continue
        if (!isBrandColour(px)) continue
        rSum += (px shr 16) and 0xFF
        gSum += (px shr 8) and 0xFF
        bSum += px and 0xFF; n++
    }
    if (n < 12) return 0
    return (0xFF shl 24) or
        ((rSum / n).toInt() shl 16) or
        ((gSum / n).toInt() shl 8) or (bSum / n).toInt()
}

/** v83 pure guard: tap-outside minimises only an
 *  expanded capsule, never while reply-typing. */
fun capsuleTapOutsideMinimises(expanded: Boolean,
                               replyEditing: Boolean): Boolean =
    expanded && !replyEditing

/** v105 (Barney 20 Dec): expanded capsule with BOTH a
 *  live action (call/media/ongoing live activity) and
 *  normal notifications shows TWO separate bubbles —
 *  live on top, normal below, with a gap — instead of
 *  one card list the user swipes through mixing both.
 *  Each bubble displays one card (its own dots, its own
 *  X, its own actions/reply/media/call controls via
 *  the existing card body) and vertical swipe cycles
 *  only within that bubble's group. Minimised bubble
 *  is unchanged. Pure partition/selection for tests. */
fun capsuleIsLive(ev: IslandEvent): Boolean =
    isLiveActivity(ev.ongoing, ev.isCall, ev.isMedia)

fun capsuleBubbleGroups(events: List<IslandEvent>):
        Pair<List<IslandEvent>, List<IslandEvent>> =
    events.partition { capsuleIsLive(it) }

/** Card a bubble displays: the global selection when
 *  it belongs to this group, else the last card the
 *  user selected in this group (so swiping the normal
 *  bubble, then tapping the call icon, does not reset
 *  the normal bubble to its first card), else first. */
fun capsuleGroupDisplayed(group: List<IslandEvent>,
                          selectedKey: String?,
                          lastGroupKey: String?):
        IslandEvent? =
    group.firstOrNull { it.key == selectedKey }
        ?: group.firstOrNull { it.key == lastGroupKey }
        ?: group.firstOrNull()

fun capsuleGroupIndex(group: List<IslandEvent>,
                      displayed: IslandEvent?): Int =
    if (displayed == null) 0 else group.indexOfFirst {
        it.key == displayed.key }.coerceAtLeast(0)

/** v141 (Barney video 22 Dec: extended two-card
 *  capsule retracts and the minimised icons swap
 *  places — Samsung Capture / Muse flip — and the
 *  pill jumps): ONE canonical ordering for every
 *  capsule state. Expanded shows live bubble on
 *  top, normal below, each displaying its group's
 *  card; minimised/pancake must read the same
 *  order left-to-right. The old minimised order
 *  put the globally selected event first (three
 *  duplicate copies: launcher container, bubble,
 *  overlay window), so selecting/tapping the
 *  normal card — or a new normal notification
 *  stealing selection — flipped the icons against
 *  the expanded top-to-bottom order during the
 *  morph, and the shown set (hence bubble width)
 *  could differ from the two displayed cards.
 *  Canonical: live displayed, then normal
 *  displayed, then the rest in group order
 *  (live group, then normal group, events order
 *  inside each). Selection changes only which
 *  card a slot shows, never the slot order.
 *  Pure. */
fun capsuleCanonicalOrder(events: List<IslandEvent>,
                          selectedKey: String?,
                          lastLiveKey: String?,
                          lastNormalKey: String?):
        List<IslandEvent> {
    val (live, normal) = capsuleBubbleGroups(events)
    val displayed = listOfNotNull(
        capsuleGroupDisplayed(live, selectedKey,
            lastLiveKey),
        capsuleGroupDisplayed(normal, selectedKey,
            lastNormalKey))
    val shownKeys = displayed.map { it.key }.toSet()
    return displayed + (live + normal).filter {
        it.key !in shownKeys }
}

/** v164: expanded-card swipe fires at 24dp (was
 *  40) so a short scroll intention cycles the
 *  card instead of reading as a tap outside. */
const val CAPSULE_EXPANDED_SWIPE_THRESHOLD_DP = 14f
/** v164: dots never size the card. At most this
 *  many render, windowed around the selected
 *  card; chevrons show more above/below. Pure. */
const val CAPSULE_DOTS_MAX_VISIBLE = 5
fun capsuleDotsWindow(count: Int, selected: Int,
        maxVisible: Int = CAPSULE_DOTS_MAX_VISIBLE):
        IntRange {
    if (count <= 0) return IntRange.EMPTY
    val size = minOf(count, maxVisible.coerceAtLeast(1))
    val sel = selected.coerceIn(0, count - 1)
    val start = (sel - size / 2).coerceIn(0, count - size)
    return start until start + size
}
fun capsuleDotsHeightDp(count: Int): Float =
    if (count <= 1) 0f else 14f +
        minOf(count, CAPSULE_DOTS_MAX_VISIBLE) * 10f

/** v165: tap-outside retracts ONLY a true tap
 *  (short, near-stationary). Any scroll/drag
 *  intention wins and never retracts. Pure. */
fun capsuleTapOutsideIsTrueTap(moveDp: Float,
        durationMs: Long): Boolean =
    moveDp <= 10f && durationMs <= 400L

/** v165: no pancake on launcher home proper —
 *  overlay pancake state must not show there;
 *  minimised pill stays. Pure. */
fun capsuleHomePancaked(userPancaked: Boolean,
        homeProper: Boolean, expanded: Boolean,
        callActive: Boolean,
        summoned: Boolean): Boolean =
    userPancaked && !homeProper && !expanded &&
        !callActive && !summoned

/** v169 ROOT (Barney: pancake back on home again):
 *  ONE gate for every home pancake input. Home
 *  proper overrides ALL of them — user swipe,
 *  Library/search flag, live-activity deadline —
 *  so no stale flag or deadline can pancake the
 *  capsule on home proper. Library/search are not
 *  home proper, so their settled pancake stays.
 *  Pure.
 *  v198 AMENDMENT (Barney, v196 device: swipe-out
 *  "does not work at all on the launcher"): the
 *  v169 veto also killed the EXPLICIT swipe
 *  performed on home proper itself — the gesture
 *  fired, swipeOutToPancake set userPancaked, and
 *  this gate ignored it there, breaking the
 *  settled v103/v105 rule that an explicit
 *  swipe-out pancakes on home too (only AUTOMATIC
 *  pancakes are banned on home proper). The veto
 *  was aimed at STALE state — a userPancaked flag
 *  carried home from a swipe over another app —
 *  so v198 separates the two: homeSwipePancaked
 *  is armed ONLY by a swipe whose onHomeProper()
 *  was true in the swipe beat itself, and on
 *  home proper it alone passes this gate. The
 *  stale-flag veto is unchanged. */
fun capsuleHomePancakedAll(homeProper: Boolean,
        userPancaked: Boolean,
        libraryOrSearch: Boolean,
        hasEvents: Boolean, hasLive: Boolean,
        expanded: Boolean, callActive: Boolean,
        summoned: Boolean, nowMs: Long,
        liveShowUntilMs: Long,
        homeSwipePancaked: Boolean = false):
        Boolean =
    !expanded && !callActive && !summoned &&
        ((homeProper && homeSwipePancaked) ||
            (!homeProper && (userPancaked ||
                (hasEvents && libraryOrSearch) ||
                (hasLive && liveShowUntilMs > 0L &&
                    nowMs >= liveShowUntilMs))))

/** v169 ROOT: overlay windows exist only over
 *  other apps. Phase 0, launcher foreground or
 *  Settings foreground => windows GONE, never
 *  merely empty-composed. Pure.
 *  v199: Intent Vault foreground hides them too
 *  (Barney's security thread: our capsule steps
 *  aside while the Vault is in front, Vault's
 *  own hideOverlayWindows is its half). Default
 *  false keeps every pre-v199 call site/test
 *  reading exactly as before. */
fun capsuleOverlayVisible(phase: Int,
        launcherForeground: Boolean,
        settingsForeground: Boolean,
        vaultForeground: Boolean = false): Boolean =
    phase != 0 && !launcherForeground &&
        !settingsForeground && !vaultForeground

/** v199: the one package the capsule overlay
 *  steps aside for — Intent Vault. Pure. */
const val CAPSULE_VAULT_PACKAGE =
    "com.walhsys.intentlocker"
fun capsuleForegroundSuppresses(
        foregroundPkg: String?): Boolean =
    foregroundPkg == CAPSULE_VAULT_PACKAGE

/** v202 Item B (battery audit S2): one
 *  vault-watch tick's decision, pure.
 *  WaitScreenOff — the screen is off: no
 *  usage-stats query, no refresh; the loop
 *  suspends on the screen state itself and
 *  resumes on screen-on. Idle — screen on,
 *  nothing shown and the Vault not up: the
 *  pre-v202 cheap tick (two state reads).
 *  Query — screen on and the capsule is
 *  shown or suppression is active: the
 *  v199-E query, unchanged. */
enum class VaultWatchTick {
    WaitScreenOff, Idle, Query }

fun vaultWatchTick(screenInteractive: Boolean,
                   capsuleShown: Boolean,
                   suppressionActive: Boolean):
        VaultWatchTick = when {
    !screenInteractive ->
        VaultWatchTick.WaitScreenOff
    !capsuleShown && !suppressionActive ->
        VaultWatchTick.Idle
    else -> VaultWatchTick.Query
}

/** v237 (S-PERF-2, perf audit 2-A): the
 *  vault watch's three tick inputs as ONE
 *  comparable value. Pre-v237 the loop's
 *  Idle branch re-read these every 700 ms
 *  for the service's whole life — ~5,140
 *  wakeups/hour while the screen was on
 *  with nothing shown, to learn that
 *  nothing had changed. The loop now
 *  SUSPENDS on a snapshot flow of this
 *  tuple and wakes only when the tuple
 *  itself changes, so the tuple IS the
 *  wake condition: any input the tick
 *  reads must be a field here, or the
 *  loop could sleep through its change.
 *  Pure. */
data class VaultWatchInputs(
    val screenInteractive: Boolean,
    val capsuleShown: Boolean,
    val suppressionActive: Boolean)

fun vaultWatchInputs(screenInteractive: Boolean,
                     capsuleShown: Boolean,
                     suppressionActive: Boolean):
        VaultWatchInputs = VaultWatchInputs(
    screenInteractive, capsuleShown,
    suppressionActive)

// v205 Step 5: capsuleProxyExpandedHeightDp
// DELETED (the v165 proxy-covers-card sizing;
// the proxy has been the exact rect since v163
// and is reply-span only since v205 Step 4).

/** Gap between the live and normal expanded bubbles. */
const val CAPSULE_BUBBLE_GAP_DP = 10f

/** v105 (Barney screenshot, inner landscape, dock
 *  right): the expanded card's dock-side edge sat
 *  19dp from the screen edge, so a tall card (call)
 *  covered the dock rail and its X sat over dock
 *  icons. Side dock: the card edge now clears the
 *  whole 92dp dock rail (dock surface is 78dp wide
 *  at ~7dp inset, inner edge ~85dp; 92dp leaves a
 *  7dp clear gap), on BOTH dock sides, home and
 *  overlay alike so the anchor cannot jump crossing
 *  surfaces. Bottom dock: no side rail to clear, so
 *  the settled 19dp edge inset and width formula
 *  stay, and the column instead reserves 118dp at
 *  the bottom (dock/search pill, as Discover does)
 *  so a tall two-bubble column never reaches it.
 *  Pure for tests. */
data class CapsuleExpandedGeometry(
    val dockSideMarginDp: Float,
    val minWidthDp: Float,
    val maxWidthDp: Float,
    val bottomReserveDp: Float)

fun capsuleExpandedGeometry(dockPosition: String,
                            screenWidthDp: Int):
        CapsuleExpandedGeometry =
    if (dockPosition == "left" ||
            dockPosition == "right") {
        // v107 (Barney: expanded capsule sat in the
        // middle horizontally): v105 held the card a
        // full 92dp rail off the edge; at ~470dp
        // effective width that spans most of the
        // screen. Right edge now aligns with the
        // minimised capsule's edge inset (19dp);
        // dock taps are already blocked by the
        // tap-outside catcher while expanded.
        val maxW = minOf(340f, screenWidthDp -
            2 * CAPSULE_EXPANDED_EDGE_INSET_DP)
            .coerceAtLeast(160f)
        CapsuleExpandedGeometry(
            dockSideMarginDp =
                CAPSULE_EXPANDED_EDGE_INSET_DP,
            minWidthDp = minOf(220f, maxW),
            maxWidthDp = maxW,
            bottomReserveDp = 8f)
    } else {
        val maxW = (screenWidthDp - 50)
            .coerceIn(220, 340).toFloat()
        CapsuleExpandedGeometry(
            dockSideMarginDp =
                CAPSULE_EXPANDED_EDGE_INSET_DP,
            minWidthDp = 220f,
            maxWidthDp = maxW,
            bottomReserveDp = 118f)
    }

/** Expanded container width the caller must allow:
 *  card max (340) + edge inset (19) exactly.
 *  v147 tidy (For now card good, only expanded
 *  width): the old 380dp carried 21dp invisible
 *  slack on the inward side — stale from the
 *  v105 92dp dock-rail margin that v107
 *  replaced with the 19dp inset. Card position
 *  and width are unchanged (anchored edge +
 *  inset), settled screenshots identical; the
 *  morph container simply ends where the card
 *  stack ends, home and overlay alike. */
const val CAPSULE_EXPANDED_CONTAINER_WIDTH_DP =
    340f + CAPSULE_EXPANDED_EDGE_INSET_DP

fun capsuleExpandedMaxHeightDp(dockPosition: String,
                               screenHeightDp: Int,
                               topDp: Float = 72f): Float {
    val reserve = capsuleExpandedGeometry(
        dockPosition, 0).bottomReserveDp
    return (screenHeightDp - topDp - reserve)
        .coerceAtLeast(160f)
}

/** v105 (Barney: capsule auto-pancakes even on the
 *  HOME screen — it shouldn't): home proper means
 *  the launcher foreground with neither the Library
 *  nor search over it. There the minimised bubble
 *  simply stays; auto-pancake is only over other
 *  apps (overlay window) and on Library/search
 *  (libraryCapsulePancaked). This supersedes the
 *  home half of v104's ongoing-call pancake; over
 *  apps an ongoing call still pancakes after 3s
 *  and a ringing call still stays full. An EXPLICIT
 *  swipe-out still pancakes on home too (settled
 *  v103: swipe only pancakes, never dismisses) —
 *  only the automatic retract is removed. Pure. */
fun capsuleOnHomeProper(launcherForeground: Boolean,
                        libraryForeground: Boolean,
                        searchForeground: Boolean): Boolean =
    launcherForeground && !libraryForeground &&
        !searchForeground

/** v105 minimised numbers (Barney: pre-v104 the +1
 *  was perfectly centred and the call timer was
 *  off; v104 put BOTH on a no-font-padding +
 *  baseline-aligned style and now +2 and the timer
 *  both look high). The +N therefore goes back to
 *  its exact pre-v104 rendering — plain 11sp
 *  SemiBold Text, no style, no baseline modifier,
 *  centred by the bubble row — and ONLY the timer
 *  is adjusted to match its optical centre: same
 *  plain text metrics, centred in an icon-height
 *  (22dp) box, nudged down by this offset. One
 *  constant to tune from Barney's screenshot. */
// v108 (Barney screenshot: +3 perfect, timer
// 3:29 off): timer now renders IDENTICALLY to
// +N — plain text, no box, no offset — so its
// optical centre is the +N centre by construction.
const val CAPSULE_MINI_TIMER_Y_OFFSET_DP = 0f

/** Exact pre-v104 +N overflow text. Do not add a
 *  TextStyle/baseline modifier here (that is what
 *  moved it in v104). v105: single-line no-wrap —
 *  "+2" wrapped onto two lines when the container
 *  came up short (width maths now counts the
 *  badge + hour timer; this is the belt to that
 *  braces, and on a capped narrow screen the
 *  overflow is dropped via show=false instead of
 *  wrapping, see miniCapsuleLayout). */
@Composable
fun CapsuleMiniOverflowText(totalApps: Int,
                            show: Boolean = true) {
    if (show && totalApps > 2) Text(tr("+${totalApps - 2}"),
        color = LocalDuoTheme.current.onIsland
            .copy(alpha = .8f),
        fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
        maxLines = 1, softWrap = false,
        modifier = Modifier.a11yClear())
}

/** Per-app count badge, same plain row-centred
 *  rendering as +N (single line, no wrap; dropped
 *  only after the overflow on capped narrow
 *  screens). Caller adds the 3dp spacer, as
 *  SharedMiniBubble does today. */
@Composable
fun CapsuleMiniCountText(count: Int,
                         show: Boolean = true) {
    if (show && count > 1) Text(count.toString(),
        color = LocalDuoTheme.current.onIsland
            .copy(alpha = .85f),
        fontSize = 11.sp, fontWeight = FontWeight.Bold,
        maxLines = 1, softWrap = false,
        modifier = Modifier.a11yClear())
}

/** Call timer aligned to the +N optical centre
 *  (see CAPSULE_MINI_TIMER_Y_OFFSET_DP). Plain
 *  pre-v104 text metrics; the caller keeps reading
 *  its per-second tick so this recomposes.
 *  Single-line no-wrap (h:mm:ss must widen the
 *  bubble, never wrap/clip). */
@Composable
fun CapsuleMiniTimerText(text: String) {
    // v108: exact +N rendering (see above). Do not
    // add a box/offset/style here.
    Text(text,
        color = LocalDuoTheme.current.onIsland,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1, softWrap = false,
        modifier = Modifier.a11yClear())
}

/** v125 (Barney videos 20 Dec, Changelog screen,
 *  Samsung Capture live + normal bubbles): expand
 *  ghosted — both cards translucent, full-size,
 *  overlapping the Changelog title/text while they
 *  grew. Root cause: THREE stacked animations.
 *  AnimatedContent crossfaded minimised<->expanded
 *  (fade 180ms, both states composed at once) while
 *  its SizeTransform (260ms, clip=false) interpolated
 *  the container from mini-pill to two-bubble column
 *  size, so the expanded cards drew at full size
 *  OUTSIDE the still-small animated bounds; each
 *  bubble then ran its own animateContentSize on
 *  top. Fix: ONE animation only — no crossfade
 *  (neither state is ever translucent or co-drawn),
 *  size morph CLIPPED to its animated bounds
 *  anchored at the top dock-side corner, and no
 *  nested per-bubble size animation. The overlay
 *  window still resizes once up front (fixed window,
 *  content animates inside it). Pure constants so
 *  the regression is unit-tested. */
const val CAPSULE_MORPH_CLIP = true
/** v143 (Barney video 22 Dec over Files, third
 *  failure of the same overlay symptom): the
 *  crossfade v126 reintroduced and v140 delayed
 *  is the duplicate in his frames — during
 *  extended->minimised the incoming minimised
 *  pill fades in at its final top corner while
 *  the outgoing expanded cards are still drawn
 *  below it fading out inside the shrinking
 *  bounds: two pills/icons, two actions. The
 *  v125 fix said no crossfade; v126/v140 brought
 *  it back as "inside the clipped bounds", but
 *  clipped bounds are still taller than the pill
 *  for most of the morph, so both contents show.
 *  Removed for good: ONE driver, the clipped
 *  size morph. Content swaps exactly once —
 *  expanding, the cards swap in at morph start
 *  and are revealed by the growing clipped
 *  bounds (the proven home path); retracting,
 *  the cards stay fully opaque inside the
 *  shrinking clipped bounds and the pill swaps
 *  in only at morph end, at the same anchored
 *  corner. Neither state is ever translucent
 *  or co-drawn. Pure, unit-tested. */
const val CAPSULE_MORPH_CROSSFADE = false
const val CAPSULE_MORPH_TWEEN_MS =
    BookMotionTokens.DURATION_MED
const val CAPSULE_BUBBLE_NESTED_SIZE_ANIM = false

/** v146 (Barney videos 22 Dec 23:00, overlay vs
 *  launcher): the launcher retract is perfect —
 *  expanded morphs once to minimised and stays.
 *  Over other apps the same retract landed on the
 *  minimised pill and almost immediately squashed
 *  to the pancake, reading as a double animation.
 *  Root cause was timing, not the shared stack:
 *  the automatic live retract pancaked in the
 *  same beat it minimised (overlayPancaked set
 *  with the mode flip), and plain minimise armed
 *  its dwell deadline at the flip, so the morph
 *  itself ate into the dwell. The minimised
 *  dwell now starts when the morph LANDS: one
 *  morph, a full settled dwell, then one squash.
 *  Only an explicit swipe/long-press pancakes
 *  immediately. Pure. */
fun capsuleMinimisedDwellDeadlineMs(nowMs: Long,
        morphMs: Int = CAPSULE_MORPH_TWEEN_MS,
        dwellMs: Long = OVERLAY_AFTER_MINIMISE_MS): Long =
    nowMs + morphMs + dwellMs

/** Delay before the incoming content becomes
 *  visible (and the outgoing leaves): retract
 *  swaps at morph end, expand at morph start.
 *  Pure. */
fun capsuleMorphContentSwapDelayMs(
        initialExpanded: Boolean,
        targetExpanded: Boolean,
        morphMs: Int = CAPSULE_MORPH_TWEEN_MS): Int =
    if (initialExpanded && !targetExpanded)
        morphMs else 0

/** v184 (Barney video over Amazon, v183):
 *  retract glitch + choppy opening, causes
 *  audited in code, not guessed:
 *  (1) RETRACT: swapDelayMs was computed in
 *  SideIsland but BOTH transitionSpec branches
 *  returned Enter/Exit None - the delay was
 *  dead code, so cards swapped to the pill on
 *  frame one and the size morph then animated
 *  an already-swapped pill (cards vanish, pill
 *  jumps). The delay must actually hold the
 *  outgoing cards opaque inside the shrinking
 *  clipped bounds and keep the incoming pill
 *  un-drawn until morph end - with NO alpha
 *  (solid contract): incoming scale 0 during
 *  the delay, outgoing scale 1 until removal.
 *  (2) CHOPPY OPENING: overlay onSizeChanged
 *  refreshed (window resize) on every measured
 *  height step DURING the morph, so the exact
 *  window resized in steps under the morph.
 *  (v189 supersedes the settled-apply rule:
 *  no measured height is applied at all now.)
 *  Pure helpers, unit-tested. */
fun capsuleMorphIncomingInitialScale(
        swapDelayMs: Int): Float =
    if (swapDelayMs > 0) 0f else 1f
fun capsuleMorphOutgoingTargetScale(
        swapDelayMs: Int): Float =
    if (swapDelayMs > 0) 1f else 0f
// v189: capsuleMeasuredHeightApplies is
// DELETED with the measured-height window
// loop it gated — no measured height is
// applied anywhere any more, settled or not
// (see IslandOverlay v189 note). Its V184
// test went with it, per the v188 precedent
// for dead gate helpers.

/** v145 (Barney, explicit: "Just copy from the
 *  launcher's capsule animation those are good"):
 *  the v144 one-progress overlay axis is REMOVED.
 *  It was an overlay-only invention diverging from
 *  home — its own container width/height/radius/
 *  alpha/squash geometry, content swaps at axis
 *  midpoints and a half-unit appear offset — and
 *  retracts still double-played over other apps.
 *  The overlay now hosts the IDENTICAL home stack,
 *  same composables, same drivers, same state:
 *  CapsulePancakeTransition (one squash Animatable,
 *  300ms tween, both layers, edge-anchored) wrapping
 *  SideIsland (AnimatedVisibility appear fade/scale,
 *  summonScale Animatable armed only on home return,
 *  morphTransition updateTransition + AnimatedContent
 *  clipped SizeTransform 260ms, swap at morph end on
 *  retract / start on expand, no crossfade). There
 *  is no overlayProgress branch and no second
 *  implementation to drift. The only overlay-only
 *  piece left is window management (fixed window
 *  during the morph, one shrink after it settles),
 *  which never animates content. Pure helpers for
 *  that sequencing are below / in IslandOverlay. */
/** v148 (Barney: overlay retract glitch exactly
 *  as v147; direction: carbon-copy the launcher
 *  capsule). Alignment audit, exact values:
 *  morph AnimatedContent contentAlignment
 *  TopStart/TopEnd (since v101, NOT the Compose
 *  centre default), outer morph Box TopStart/
 *  TopEnd, PancakeTransition container TopStart/
 *  TopEnd, expanded Column horizontalAlignment
 *  Start/End, squash/appear transformOrigin
 *  dock-edge (0f/1f, 0.5f / 0.08f/0.92f, 0.1f).
 *  The only centre alignments left are settled
 *  centring inside fixed-width rails (minimised
 *  pill centred on the dock column in its rail,
 *  pancake sliver centred in its 36dp strip) —
 *  identical home/overlay, never a morph driver:
 *  content swaps at morph end/start, so no
 *  centred content is placed during size
 *  interpolation. The structural difference was
 *  the ROOT: home root is full-surface width in
 *  every state; overlay root was the window
 *  width (full/mini/36dp), so every internal
 *  container was coerced/re-anchored whenever
 *  the window resized, racing the morph. Fix:
 *  ONE shared CapsuleRoot (MainActivity.kt) for
 *  both surfaces; the overlay host gives it
 *  requiredWidth(surface) + this compensating
 *  offset, so its internal geometry is the
 *  home geometry at ANY window width and the
 *  window only clips invisible inward area.
 *  Pure, unit-tested both dock sides. */
fun capsuleRootOffsetXDp(surfaceWidthDp: Float,
                         windowWidthDp: Float,
                         islandLeft: Boolean): Float =
    if (islandLeft) 0f
    else windowWidthDp - surfaceWidthDp

/** Dock-side edge of the shared capsule root in
 *  display coordinates: invariant across window
 *  widths (expanded/mini/pancake/intermediate)
 *  and morph progress. Pure. */
fun capsuleRootAnchorEdgeDp(surfaceWidthDp: Float,
                            windowWidthDp: Float,
                            islandLeft: Boolean): Float {
    val windowX = if (islandLeft) 0f
        else surfaceWidthDp - windowWidthDp
    val rootX = windowX + capsuleRootOffsetXDp(
        surfaceWidthDp, windowWidthDp, islandLeft)
    return if (islandLeft) rootX
        else rootX + surfaceWidthDp
}

/** X of dock-edge-anchored morph content inside
 *  the shared root at any interpolated width:
 *  the anchor edge never moves with progress.
 *  Pure. */
fun capsuleMorphContentXDp(rootWidthDp: Float,
                           contentWidthDp: Float,
                           islandLeft: Boolean): Float =
    if (islandLeft) 0f
    else rootWidthDp - contentWidthDp

/** Appear driver arming, shared reading: home
 *  animates appear unless pancaked; overlay only
 *  for a genuine new pop-up (never crossing from
 *  the launcher, never on raise/refresh/rotation,
 *  never into the pancake). Pure. */
fun capsuleAppearAnimated(homeSurface: Boolean,
                          pancaked: Boolean,
                          overlayAppear: Boolean,
                          suppressAppear: Boolean): Boolean =
    if (homeSurface) !pancaked
    else overlayAppear && !suppressAppear && !pancaked

/** v166 (Barney: scrolling + pancake fixed, card
 *  still too transparent): EVERY capsule surface —
 *  expanded bubbles, For now cards, minimised pills,
 *  Undo pill — is fully opaque. Theme islandBg is
 *  translucent in glass/other schemes (.82-.97) and
 *  the minimised pills still used it raw plus the
 *  frosted wash, so content bled through. One
 *  colour, alpha exactly 1, no frosted wash on
 *  capsule surfaces. Scroll/pancake/animation/sync
 *  untouched. Pure. */
const val CAPSULE_CARD_ALPHA = 1f
/** v168: explicit solid ARGB (alpha FF), not a copy
 *  of a translucent theme colour — default islandBg
 *  is .88, glass .82, and Barney still saw bleed. */
/** v172 FINAL: hardcoded solid card, NO theme
 *  surface at all. Theme islandBg/sheet/dockBg
 *  are translucent (.46-.97) and every attempt
 *  to copy-and-realpha them still left Barney
 *  seeing bleed, so the capsule background is
 *  now a literal opaque ARGB constant chosen
 *  only by text polarity (light text -> solid
 *  dark card, dark text -> solid light card).
 *  Nothing theme-derived can multiply it. */
val CAPSULE_CARD_DARK = Color(0xFF101014)
val CAPSULE_CARD_LIGHT = Color(0xFFF7F7F9)
fun capsuleCardColor(theme: DuoTheme): Color =
    if (theme.onIsland.red + theme.onIsland.green +
            theme.onIsland.blue > 1.5f)
        CAPSULE_CARD_DARK else CAPSULE_CARD_LIGHT
/** v171 (Barney: bleed STILL clear in screenshot):
 *  hard solid backing Box behind every capsule
 *  card, alpha pinned 1 on every layer around it
 *  (pancake graphicsLayer, appear graphicsLayer,
 *  morph fade initial/target, window, view).
 *  No layer in the settled capsule can multiply
 *  the card below alpha 1. Pure constants. */
const val CAPSULE_LAYER_ALPHA = 1f
const val CAPSULE_MORPH_FADE_ALPHA = 1f
const val CAPSULE_SOLID_BACKING = true
/** v170 (Barney: still bleed despite FF): the card
 *  colour was already alpha FF, so the remaining
 *  translucency drivers were LAYER alphas around
 *  it — the appear fadeIn/fadeOut (AnimatedVisibility
 *  initialAlpha 0.3, restartable on visibility
 *  toggles) and Material3 tonal-elevation overlay
 *  lightening the surface. Both removed: appear is
 *  scale-only, exit is instant, capsule surfaces
 *  tonalElevation 0. No settled-state alpha driver
 *  remains except the pancake squash curve itself
 *  (alpha exactly 1 at rest, p=0). Pure. */
const val CAPSULE_APPEAR_FADE = false
const val CAPSULE_SURFACE_TONAL_ELEVATION_DP = 0f

/** v105 expanded bubbles shell: live bubble on top,
 *  normal bubble below, visually separate rounded
 *  surfaces with a gap, each clearing the dock rail
 *  (capsuleExpandedGeometry). Content slots are the
 *  existing card-body rows (dots + card) from
 *  SideIsland; per-bubble swipe modifiers are passed
 *  in by the caller (capsuleSwipe lives with
 *  SideIsland): vertical = swipeCardInGroup for that
 *  bubble, edge/away = swipeOutToPancake. Tap-outside
 *  needs nothing new — the existing full-screen
 *  catcher sits behind this column, so a tap in the
 *  gap (or anywhere outside both bubbles) retracts
 *  to minimised, reply-typing exempt as before.
 *  Each card keeps its own X/actions/reply/media/
 *  call controls inside its slot. */
@Composable
fun CapsuleExpandedBubbles(
        islandLeft: Boolean,
        dockPosition: String,
        screenWidthDp: Int,
        screenHeightDp: Int,
        topDp: Float = 72f,
        liveModifier: Modifier = Modifier,
        normalModifier: Modifier = Modifier,
        liveContent: (@Composable () -> Unit)? = null,
        normalContent: (@Composable () -> Unit)? = null,
        // v145: optional footer (Intent smart card)
        // inside the same scrollable column, after
        // the notification bubbles.
        footerContent: (@Composable () -> Unit)? = null,
        footerModifier: Modifier = Modifier) {
    val theme = LocalDuoTheme.current
    val geo = capsuleExpandedGeometry(
        dockPosition, screenWidthDp)
    // v145 (Barney screenshot 22 Dec: expanded
    // overlay capsule squashed vertically, YouTube
    // Music card compressed, Muse card clipped to
    // a thin strip): the v144 overlay container
    // imposed its estimated/measured endpoint
    // height on this column, coercing the second
    // bubble. The home stack (now shared verbatim
    // with the overlay) imposes no such height —
    // and this shared column now also scrolls
    // internally when both bubbles together exceed
    // the max height, so every card always renders
    // at full natural height on BOTH surfaces,
    // never squashed or clipped. Scroll enables
    // only when content actually overflows, so
    // the vertical swipe-to-cycle gesture is
    // untouched whenever everything fits.
    val expandedScroll = rememberScrollState()
    Column(
        verticalArrangement = Arrangement.spacedBy(
            CAPSULE_BUBBLE_GAP_DP.dp),
        horizontalAlignment = if (islandLeft)
            Alignment.Start else Alignment.End,
        modifier = Modifier.fillMaxWidth()
            .heightIn(max =
            capsuleExpandedMaxHeightDp(dockPosition,
                screenHeightDp, topDp).dp)
            // v188 (full audit M15): scroll
            // RESTORED, overflow-only — the v145
            // rule above that v165 overrode. The
            // scroll enables exactly when the
            // content overflows the cap
            // (maxValue > 0), so lower cards and
            // the footer are reachable instead of
            // clipped forever; whenever everything
            // fits, maxValue == 0, the scroll is
            // disabled and the vertical card swipe
            // keeps sole ownership of vertical
            // drags — the v165 gesture theft
            // cannot recur.
            .verticalScroll(expandedScroll,
                enabled = expandedScroll.maxValue > 0)) {
        listOf(liveContent to liveModifier,
            normalContent to normalModifier)
            .forEach { (content, bubbleModifier) ->
                if (content != null) Box(
                    Modifier.padding(
                        start = if (islandLeft)
                            geo.dockSideMarginDp.dp else 0.dp,
                        end = if (!islandLeft)
                            geo.dockSideMarginDp.dp else 0.dp)
                        .widthIn(min = geo.minWidthDp.dp,
                            max = geo.maxWidthDp.dp)) {
                    CapsuleSolidSurface(
                    shape = RoundedCornerShape(24.dp),
                    borderColor = theme.border,
                    modifier = Modifier.fillMaxWidth()
                        .then(bubbleModifier)) {
                    Box(Modifier.padding(12.dp)) {
                        content() }
                    }
                }
            }
        if (footerContent != null) Box(
            // v146: footer shares the notification
            // bubbles' exact margin/width so the
            // For now card lines up as one stack
            // (dock overlay accepted, Barney).
            Modifier.padding(
                start = if (islandLeft)
                    geo.dockSideMarginDp.dp else 0.dp,
                end = if (!islandLeft)
                    geo.dockSideMarginDp.dp else 0.dp)
                .widthIn(min = geo.minWidthDp.dp,
                    max = geo.maxWidthDp.dp)
                .then(footerModifier)) {
            footerContent() }
    }
}

object IslandState {
    /** v202 Item B (battery audit S1/S2):
     *  screen interactivity, fed by the
     *  ACTION_SCREEN_ON/OFF receiver ScreenState
     *  registers (seeded from PowerManager).
     *  The overlay poll loops gate on this:
     *  while the screen is off they neither
     *  repost nor query. Defaults true (awake)
     *  — if no service ever registers the
     *  receiver, every loop behaves exactly as
     *  before. */
    val screenInteractive = mutableStateOf(true)
    val events = mutableStateOf<List<IslandEvent>>(emptyList())
    val current = mutableStateOf<IslandEvent?>(null)
    val mode = mutableStateOf(CapsuleMode.Minimised)
    val selectedKey = mutableStateOf<String?>(null)
    /** v135: pancake long-press dismiss is capsule-
     *  only (shade untouched), so it is undoable for
     *  a few seconds. The event object is kept here;
     *  undo re-inserts it and clears suppression. */
    val undoDismissEvent = mutableStateOf<IslandEvent?>(null)
    val undoDismissUntilMs = mutableStateOf(0L)
    fun undoDismissActive(nowMs: Long): Boolean =
        undoDismissEvent.value != null &&
            nowMs < undoDismissUntilMs.value
    fun clearUndoDismiss() {
        undoDismissEvent.value = null
        undoDismissUntilMs.value = 0L
        // v142: overlay window was widened for the
        // pill; notify so the geometry driver shrinks
        // it back instead of leaving an invisible
        // wide window eating taps until next refresh.
        notifyChanged() }
    fun undoPancakeDismiss(): Boolean {
        val event = undoDismissEvent.value ?: return false
        clearUndoDismiss()
        dismissedKeys.remove(event.key)
        if (events.value.none { it.key == event.key })
            events.value = events.value + event
        selectedKey.value = event.key
        noteGroupSelection(event)
        mode.value = CapsuleMode.Minimised
        userPancaked.value = false
        homeSwipePancaked.value = false
        overlayPancaked.value = false
        overlayShowUntilMs.value =
            System.currentTimeMillis() + OVERLAY_SHOW_MS
        launcherLiveShowUntilMs.value =
            liveShowUntilMs(System.currentTimeMillis())
        syncCurrent()
        notifyChanged()
        return true
    }
    /** v105: last card selected in each expanded
     *  bubble group (live / normal), so each bubble
     *  keeps its place while the other is used. */
    val lastLiveKey = mutableStateOf<String?>(null)
    val lastNormalKey = mutableStateOf<String?>(null)
    fun noteGroupSelection(ev: IslandEvent) {
        if (capsuleIsLive(ev)) lastLiveKey.value = ev.key
        else lastNormalKey.value = ev.key
    }
    /** v105: home proper (not Library/search, not
     *  over another app) never auto-pancakes. */
    fun onHomeProper(): Boolean = capsuleOnHomeProper(
        launcherForeground.value,
        libraryForeground.value, searchForeground.value)
    /** Live-activity bubble deadline for the launcher
     *  surface: 0 = no deadline = bubble stays (home
     *  proper, v105). Library/search and the overlay
     *  keep their 3s window to the pancake. */
    private fun liveShowUntilMs(nowMs: Long): Long =
        if (onHomeProper()) 0L
        else nowMs + OVERLAY_SHOW_MS
    /** True when the user expanded it (tap) — no auto-minimise. */
    val expandedByUser = mutableStateOf(false)
    /** Epoch ms at which an auto-expanded capsule minimises. */
    val autoMinimiseAtMs = mutableStateOf(0L)
    /** Keys the user dismissed; reposts stay suppressed until the
     *  notification itself is removed (removeByKey clears). */
    private val dismissedKeys = mutableSetOf<String>()
    /** v102: deliberate media X by notification key.
     *  Unlike dismissedKeys this SURVIVES the shade
     *  removal (removeByKey/reconcile must not clear
     *  it) — clearing on removal is what let the
     *  stopped player re-seed. Cleared only by
     *  playback starting again or a genuinely newer
     *  post after the churn grace (mediaSuppressed /
     *  updateMediaPlaying). Calls never enter it. */
    private val dismissedMedia =
        mutableMapOf<String, MediaDismissal>()
    /** v102: filter for post/postSeeded. True = keep
     *  this media event out of the capsule. A churn
     *  repost with a newer post time inside the grace
     *  is adopted into the record, so later seeds of
     *  that same stopped notification stay suppressed
     *  by post time, not just by the grace clock
     *  (which stays anchored to the X tap). When the
     *  event is genuinely new / playing again, the
     *  record and the plain dismissedKeys entry both
     *  clear, or dismissedKeys would keep blocking a
     *  player whose cancel was refused. */
    private fun mediaSuppressed(event: IslandEvent): Boolean {
        if (!event.isMedia || event.isCall) return false
        val record = dismissedMedia[event.key] ?: return false
        if (!mediaReseedSuppressed(record, event.postTimeMs,
                event.isPlaying, System.currentTimeMillis())) {
            dismissedMedia.remove(event.key)
            dismissedKeys.remove(event.key)
            return false }
        if (event.postTimeMs > record.postTimeMs)
            dismissedMedia[event.key] =
                record.copy(postTimeMs = event.postTimeMs)
        return true
    }
    /** v59: identity -> removal time, for repost guard. */
    private val recentlyRemovedAt = mutableMapOf<String, Long>()
    private fun identityOf(e: IslandEvent) =
        e.key.ifBlank { e.pkg + "/" + e.id }
    /** v29 (Barney): new notifications pop up MINIMISED only by
     *  default; auto-extend is opt-in (Settings / wizard). Set
     *  from Prefs; default false even before Prefs loads. */
    val autoExpand = mutableStateOf(false)
    /** v29 overlay: epoch ms until which the OVERLAY capsule
     *  shows minimised. Over other apps it disappears shortly
     *  after popping up (Barney); in the launcher it stays until
     *  dismissed. Expanded-by-user and ringing calls stay;
     *  ongoing calls pancake when the window ends (v104). */
    val overlayShowUntilMs = mutableStateOf(0L)
    /** v58: in-launcher live-activity full window
     *  (3s; 0 = no deadline, bubble stays — home
     *  proper since v105). */
    val launcherLiveShowUntilMs = mutableStateOf(0L)
    fun noteLiveInteraction() {
        val now = System.currentTimeMillis()
        // v105: interaction on home proper must not
        // arm an auto-pancake deadline there.
        launcherLiveShowUntilMs.value = liveShowUntilMs(now)
        if (mode.value == CapsuleMode.Expanded) {
            val ev = selectedEvent()
            if (ev != null && isLiveActivity(ev.ongoing,
                    ev.isCall, ev.isMedia) && !ev.callRinging)
                autoMinimiseAtMs.value = now + OVERLAY_SHOW_MS
        }
    }
    /** v38: true while the OVERLAY capsule is squashed to its
     *  thin edge pancake. Cleared by a new notification, a tap
     *  on the pancake, or returning to the launcher. */
    val overlayPancaked = mutableStateOf(false)
    // v103: swipe-out pancakes (never dismisses) —
    // home pancake flag for plain notifications too.
    val userPancaked = mutableStateOf(false)
    /** v198: an EXPLICIT swipe-out performed
     *  while home-proper. v169's gate vetoes
     *  userPancaked on home (it targets stale
     *  flags carried home from over-app
     *  swipes), which also vetoed the genuine
     *  on-home swipe — home swipe-out never
     *  fired. This flag is armed ONLY by
     *  swipeOutToPancake when home-proper is
     *  true in the swipe beat (after its
     *  minimise), and the overlay service's
     *  home-proper refresh clear never touches
     *  it, so a stale over-app pancake still
     *  cannot leak home while the deliberate
     *  on-home swipe always lands. Cleared
     *  beside every userPancaked clear. */
    val homeSwipePancaked = mutableStateOf(false)
    /** v39: set when returning to Boo(k) from the pancake,
     *  so the in-launcher spring-out only plays then — if the
     *  capsule was already full over the other app (or on the
     *  launcher), switching screens is not a visible change. */
    val pancakeReturnPending = mutableStateOf(false)
    /** v39: a genuinely new pop-up over another app may play
     *  the appearing animation; a capsule that was already
     *  displayed on the launcher must cross to the overlay
     *  seamlessly, with no flash/re-appear. */
    val overlayAppearAnimated = mutableStateOf(false)
    /** v61 battery: overlay service registers here and
     *  refreshes event-driven instead of polling every
     *  400ms forever. Called after every state mutation
     *  that can change the overlay phase. */
    var onChanged: (() -> Unit)? = null
    fun notifyChanged() { try { onChanged?.invoke() } catch (e: Exception) { } }

    /** v219 (L4): seed a cold birth from the
     *  persisted last derivation — the overlay's
     *  first derive then reads the REAL notification
     *  set (keys + content), not empty, and the
     *  listener's reconcile/seed on connect replaces
     *  or removes seeded events with the live truth.
     *  Only ever fills an EMPTY state: a warm
     *  process's live events are never overwritten
     *  by a stale snapshot. */
    fun seedPersistedDerivation(
            records: List<CapsuleRecord>): Boolean {
        if (records.isEmpty()) return false
        if (events.value.isNotEmpty()) return false
        events.value = records.map { capsuleEventOf(it) }
        if (selectedKey.value == null)
            selectedKey.value = records.first().key
        syncCurrent()
        notifyChanged()
        return true
    }

    /** Tap on the pancake: spring back out to the minimised
     *  capsule and restart the pop-up window before it
     *  squashes again. */
    fun summonOverlay() {
        // v148: intent-only capsule (zero
        // notifications, relevant For now pick)
        // summons exactly like a notification one.
        // v43: the pancake->capsule AnimatedContent is the
        // ONE animation; SideIsland must not replay its
        // appearing scale/fade on top (the 2x repeat).
        overlayAppearAnimated.value = false
        overlayPancaked.value = false
        userPancaked.value = false
        homeSwipePancaked.value = false
        overlayShowUntilMs.value =
            System.currentTimeMillis() + OVERLAY_SHOW_MS
        launcherLiveShowUntilMs.value =
            overlayShowUntilMs.value
        Haptics.islandExpand()
        notifyChanged()
    }

    fun selectedEvent(): IslandEvent? =
        events.value.firstOrNull { it.key == selectedKey.value }
            ?: events.value.firstOrNull()

    private fun syncCurrent() {
        current.value = selectedEvent()
    }

    /** v12: synthetic test event from Settings -> Live Capsule.
     *  v70 (Dávid via Barney): the test capsule could orphan —
     *  it has no shade notification, so no removal callback
     *  ever clears it; tapped/opened without X-ing, a small
     *  untappable icon stayed forever. Re-sending now resets
     *  capsule state fresh, and an ignored test expires. */
    fun postTest(packageName: String, contentIntent: android.app.PendingIntent?) {
        dismissedKeys.remove("test")
        events.value = events.value.filter { it.key != "test" }
        mode.value = CapsuleMode.Minimised
        expandedByUser.value = false
        autoMinimiseAtMs.value = 0L
        overlayPancaked.value = false
        pancakeReturnPending.value = false
        post(IslandEvent(
            id = -999, appLabel = "Boo(k)", pkg = packageName,
            title = tr("Live Capsule test"),
            text = tr("Tap the minimised capsule to extend it, tap again to open. Swipe up or down when extended to scroll between notification cards. Long-press collapses, or dismisses when minimised."),
            ongoing = false, contentIntent = contentIntent, key = "test"))
        // Synthetic event, no shade backing: expire it if
        // ignored (one extension while user-expanded).
        val handler = Handler(Looper.getMainLooper())
        fun expire(extended: Boolean) {
            handler.postDelayed({
                val ev = events.value.firstOrNull { it.key == "test" }
                if (ev != null) {
                    if (!extended && expandedByUser.value &&
                        selectedKey.value == "test" &&
                        mode.value == CapsuleMode.Expanded)
                        expire(true)
                    else removeByKey("test", -999, packageName)
                }
            }, 60_000L)
        }
        expire(false)
    }

    /** v76 (Barney): live playback state from the
     *  MediaSession callback — pausing in YouTube does
     *  not repost the notification, so the capsule kept
     *  showing pause. Update in place, no mode change.
     *  Returns true when this cleared a v102 media-X
     *  suppression (playback started again after X) —
     *  the listener then re-seeds from the shade so
     *  the capsule can come back for the new playback.
     *  The dismissed event itself is already gone from
     *  the list, so this runs before the index check. */
    fun updateMediaPlaying(key: String, playing: Boolean,
                           positionMs: Long, speed: Float): Boolean {
        var clearedDismissal = false
        // v108: a playing callback from a player that
        // was ALREADY playing at the X (stop refused,
        // PiP kept playing) must not clear the
        // suppression — only a paused->playing start
        // after the X is genuinely new playback.
        val dismissal = dismissedMedia[key]
        if (playing && dismissal != null &&
                !dismissal.wasPlaying &&
                dismissedMedia.remove(key) != null) {
            dismissedKeys.remove(key)
            clearedDismissal = true }
        val idx = events.value.indexOfFirst { it.key == key }
        if (idx < 0) return clearedDismissal
        val old = events.value[idx]
        if (old.isPlaying == playing) return clearedDismissal
        events.value = events.value.toMutableList().also {
            it[idx] = old.copy(isPlaying = playing,
                positionMs = positionMs.coerceAtLeast(0L),
                playbackSpeed = if (speed > 0f) speed else 1f,
                positionAtElapsedMs =
                    SystemClock.elapsedRealtime()) }
        syncCurrent()
        notifyChanged()
        return clearedDismissal
    }

    /** v70: reconcile capsule events with the shade.
     *  A notification tapped/auto-cancelled while the
     *  listener was disconnected never delivered its
     *  removal, orphaning its capsule icon. Active shade
     *  keys are authoritative; the synthetic test event
     *  (no shade entry) is exempt and expires itself. */
    fun reconcileWithShade(activeKeys: Set<String>) {
        // v199 D2: held (dwelling) events whose
        // notification already left the shade are
        // dropped before they can promote.
        pendingDwell.entries.removeAll {
            it.key != "test" && it.key !in activeKeys }
        val orphans = orphanCapsuleKeys(
            events.value.map { it.key }, activeKeys)
        // v102: a media event the user X-closed must
        // not survive a reconcile either (e.g. it was
        // re-added by a seed racing the X), and the
        // media-X record itself is NOT cleared here —
        // clearing dismissal state on shade removal is
        // what let the stopped player re-seed in v101.
        val suppressed = events.value.filter {
            it.isMedia && !it.isCall && !it.isPlaying &&
                it.key in dismissedMedia }.map { it.key }.toSet()
        if (orphans.isEmpty() && suppressed.isEmpty()) return
        val before = events.value
        events.value = events.value.filter {
            it.key !in orphans && it.key !in suppressed }
        orphans.forEach { dismissedKeys.remove(it) }
        afterRemoval(before)
        notifyChanged()
    }

    /** v199 D2: plain notifications held by the
     *  min-dwell (see capsuleDwellApplies). Keyed
     *  by notification key; the dwell deadline is
     *  the event's own postTime + dwell, so
     *  reposts/seeds refresh the held copy without
     *  ever restarting the clock. A removal
     *  (removeByKey / reconcile) drops the held
     *  copy silently — it never had a presence.
     *  Promotion re-enters through post(), whose
     *  dwell gate passes by then, so a promoted
     *  event gets the full new-arrival treatment
     *  (selection, show window, appear) exactly
     *  once, at promotion time. */
    private val pendingDwell =
        mutableMapOf<String, IslandEvent>()
    // Lazy: IslandState must stay initialisable
    // without a Looper (unit harness, listener
    // rebind paths); the handler binds the main
    // looper explicitly whenever first used.
    private val dwellHandler by lazy {
        Handler(Looper.getMainLooper()) }
    private val dwellRunnable =
        Runnable { promoteDueDwell() }
    private fun pendForDwell(event: IslandEvent) {
        pendingDwell[event.key] = event
        scheduleDwellPromotion()
    }
    private fun scheduleDwellPromotion() {
        dwellHandler.removeCallbacks(dwellRunnable)
        val next = pendingDwell.values.minOfOrNull {
            capsuleDwellDeadlineMs(it.postTimeMs) }
            ?: return
        dwellHandler.postDelayed(dwellRunnable,
            (next - System.currentTimeMillis())
                .coerceIn(0L,
                    CAPSULE_NOTIFICATION_DWELL_MS))
    }
    private fun promoteDueDwell() {
        val now = System.currentTimeMillis()
        val due = pendingDwell.values.filter {
            !capsuleDwellPending(it.postTimeMs, now) }
        if (due.isEmpty()) {
            if (pendingDwell.isNotEmpty())
                scheduleDwellPromotion()
            return }
        due.forEach { pendingDwell.remove(it.key) }
        due.forEach { ev ->
            // Re-checked at the gate: dismissed or
            // media-suppressed while held stays out.
            if (ev.key !in dismissedKeys &&
                !mediaSuppressed(ev))
                post(ev) }
        if (pendingDwell.isNotEmpty())
            scheduleDwellPromotion()
    }

    /** v76 (Barney): seed from the shade — capsule
     *  contains ALL current shade notifications except
     *  silent ones. Insert/update without stealing
     *  selection or changing mode. */
    fun postSeeded(event: IslandEvent) {
        if (capsuleExcludedPackage(event.pkg)) return
        // v199 D1: the shade seed must not smuggle
        // WhatsApp's transient check in either.
        if (capsuleIsTransientCheckNotification(
                event.pkg, event.title, event.text,
                event.isMedia, event.isCall)) {
            pendingDwell.remove(event.key); return }
        // v102: X-closed player stays out of seeds
        // until genuinely new playback/post (see
        // mediaReseedSuppressed); checked before
        // dismissedKeys so a playing-again event can
        // clear both records.
        if (mediaSuppressed(event)) return
        if (event.key in dismissedKeys) return
        // v199 D2: a seed of a still-dwelling event
        // refreshes the held copy only.
        if (pendingDwell.containsKey(event.key) &&
                events.value.none {
                    it.key == event.key }) {
            pendingDwell[event.key] = event; return }
        val existing = events.value.indexOfFirst {
            it.key == event.key }
        // v124 battery: shade re-seeds replace + notify
        // per item even when nothing displayable
        // changed (media/progress repost = N overlay
        // refreshes). Same dedupe as post(), incl. the
        // silent call PendingIntent refresh.
        if (existing >= 0) {
            val old = events.value[existing]
            if (old.title == event.title &&
                old.text == event.text &&
                old.isPlaying == event.isPlaying &&
                old.callRinging == event.callRinging &&
                old.durationMs == event.durationMs &&
                old.ongoing == event.ongoing &&
                old.actions == event.actions) {
                if (event.isCall) {
                    events.value = events.value
                        .toMutableList()
                        .also { it[existing] = event }
                    syncCurrent()
                }
                return
            }
        }
        // v199 D2: a fresh seed inside its dwell
        // is held, exactly like a fresh post — the
        // seed cadence (250ms) would otherwise
        // defeat the dwell every time.
        if (existing < 0 && capsuleDwellApplies(
                event.ongoing, event.isCall,
                event.isMedia) &&
            capsuleDwellPending(event.postTimeMs,
                System.currentTimeMillis())) {
            pendForDwell(event); return }
        events.value = if (existing >= 0)
            events.value.toMutableList()
                .also { it[existing] = event }
            else (events.value + event)
                .sortedByDescending {
                    (if (it.isCall) 2 else 0) +
                        (if (it.isMedia) 1 else 0) }
                .take(24)
        if (selectedKey.value == null)
            selectedKey.value = events.value.firstOrNull()?.key
        // v104: a seeded ongoing call that is new to the
        // capsule (listener start/reconnect mid-call)
        // gets the same 3s minimised-bubble window as a
        // posted one, home and overlay, then pancakes.
        // Re-seeds of a call already in the capsule
        // (existing >= 0) never reset the timer, so a
        // pancaked call stays pancaked.
        if (existing < 0 && event.isCall &&
                !event.callRinging) {
            val until = System.currentTimeMillis() +
                OVERLAY_SHOW_MS
            // v105: seeded mid-call on home proper the
            // bubble (with timer) simply stays; the 3s
            // pancake window is overlay/Library only.
            launcherLiveShowUntilMs.value =
                if (onHomeProper()) 0L else until
            if (!launcherForeground.value)
                overlayShowUntilMs.value = until
            overlayPancaked.value = false
            userPancaked.value = false
            homeSwipePancaked.value = false
        }
        syncCurrent()
        notifyChanged()
    }

    fun post(event: IslandEvent) {
        if (capsuleExcludedPackage(event.pkg)) return
        // v199 D1: WhatsApp's transient check
        // notification never surfaces (Barney).
        if (capsuleIsTransientCheckNotification(
                event.pkg, event.title, event.text,
                event.isMedia, event.isCall)) {
            pendingDwell.remove(event.key); return }
        // v199 D2: a repost of a still-dwelling
        // event refreshes the held copy only —
        // the dwell clock stays anchored to the
        // original postTime.
        if (pendingDwell.containsKey(event.key) &&
                events.value.none {
                    it.key == event.key }) {
            pendingDwell[event.key] = event; return }
        if (mediaSuppressed(event)) return
        if (event.key in dismissedKeys) return
        val existing = events.value.indexOfFirst { it.key == event.key }
        if (existing >= 0) {
            // Update in place: no mode/selection change, ever.
            val old = events.value[existing]
            // v61 battery: progress/download/media reposts
            // with nothing displayable changed must not
            // churn state (recomposition storm in launcher
            // + overlay). Position extrapolates from the
            // stored anchor while playing, so skipping a
            // position-only update is invisible.
            if (old.title == event.title && old.text == event.text &&
                old.isPlaying == event.isPlaying &&
                old.callRinging == event.callRinging &&
                old.durationMs == event.durationMs &&
                old.ongoing == event.ongoing &&
                old.actions == event.actions) {
                // v69: a call notification reposts every
                // second (chronometer) and the dialer may
                // replace its action PendingIntents;
                // actions compare equal by label, so the
                // dedupe kept the FIRST Hang up PI forever
                // — a stale/cancelled PI sends without
                // error and does nothing. Refresh the
                // stored call event silently (1/s during a
                // call, when the timer recomposes anyway).
                if (event.isCall) {
                    events.value = events.value.toMutableList()
                        .also { it[existing] = event }
                    syncCurrent()
                }
                return
            }
            events.value = events.value.toMutableList()
                .also { it[existing] = event }.take(24)
            // v58: ringing -> answered/ongoing starts the 2s
            // retract window (media progress reposts don't).
            if (old.callRinging && !event.callRinging &&
                isLiveActivity(event.ongoing, event.isCall,
                    event.isMedia)) {
                val until = System.currentTimeMillis() +
                    OVERLAY_SHOW_MS
                // v105: answered on home proper, the
                // bubble stays (no home auto-pancake).
                launcherLiveShowUntilMs.value =
                    if (onHomeProper()) 0L else until
                // v104: answered = new call state — the
                // 3s bubble shows even if the ringing
                // capsule had been swiped to pancake.
                userPancaked.value = false
                homeSwipePancaked.value = false
                if (!launcherForeground.value) {
                    overlayShowUntilMs.value = until
                    overlayPancaked.value = false
                }
                if (mode.value == CapsuleMode.Expanded)
                    autoMinimiseAtMs.value = until
            }
            syncCurrent()
            notifyChanged()
            return
        }
        // v59 repost guard: live activity removed+reposted
        // by its app while ticking = update in place. No
        // re-expand, no selection steal, no window reset,
        // pancake stays pancaked — retract plays once.
        val liveEvent = isLiveActivity(event.ongoing,
            event.isCall, event.isMedia) && !event.callRinging
        if (capsuleRepostIsUpdate(
                recentlyRemovedAt[identityOf(event)] ?: 0L,
                System.currentTimeMillis(), liveEvent)) {
            events.value = (listOf(event) + events.value.filter {
                identityOf(it) != identityOf(event) })
                .sortedByDescending {
                    (if (it.isCall) 2 else 0) +
                        (if (it.isMedia) 1 else 0) }.take(24)
            if (selectedKey.value == null)
                selectedKey.value = event.key
            syncCurrent()
            notifyChanged()
            return
        }
        // v199 D2: a plain notification must
        // survive the min-dwell before it earns a
        // capsule presence (Barney: pop-ups that
        // vanish in ~a second must never show).
        // Held here; promotion re-enters post()
        // once the dwell has passed.
        if (capsuleDwellApplies(event.ongoing,
                event.isCall, event.isMedia) &&
            capsuleDwellPending(event.postTimeMs,
                System.currentTimeMillis())) {
            pendForDwell(event); return }
        // Genuinely new: media/live first, newest first within group.
        val rest = events.value.filter {
            !(it.pkg == event.pkg && it.id == event.id) }
        // Priority: calls, then media/live, then notifications.
        events.value = (listOf(event) + rest)
            .sortedByDescending {
                (if (it.isCall) 2 else 0) + (if (it.isMedia) 1 else 0)
            }.take(24)
        if (!expandedByUser.value) selectedKey.value = event.key
        // v29: minimised pop-up only unless auto-extend is on.
        // Never steal an expansion the user is holding.
        if (autoExpand.value && !expandedByUser.value) {
            mode.value = CapsuleMode.Expanded
            expandedByUser.value = false
            autoMinimiseAtMs.value =
                System.currentTimeMillis() +
                    if (isLiveActivity(event.ongoing,
                            event.isCall, event.isMedia) &&
                        !event.callRinging)
                        OVERLAY_SHOW_MS else 5000L
        } else if (!expandedByUser.value) {
            mode.value = CapsuleMode.Minimised
            autoMinimiseAtMs.value = 0L
        }
        // v43: 2s full capsule only when it opens while
        // already over another app. Posted on the launcher
        // it gets NO overlay window — leaving for an app
        // pancakes it immediately.
        val wasPancaked = overlayPancaked.value
        overlayShowUntilMs.value =
            if (launcherForeground.value) 0L
            else System.currentTimeMillis() + OVERLAY_SHOW_MS
        overlayPancaked.value = false
        userPancaked.value = false
        homeSwipePancaked.value = false
        if (isLiveActivity(event.ongoing, event.isCall,
                event.isMedia) && !event.callRinging)
            launcherLiveShowUntilMs.value =
                liveShowUntilMs(System.currentTimeMillis())
        // Appearing animation only for a fresh pop-up over
        // another app. If it was resting as the pancake,
        // the pancake->capsule transition is the one
        // animation (no second scale/fade on top).
        overlayAppearAnimated.value =
            !launcherForeground.value && !wasPancaked
        Haptics.islandExpand()
        syncCurrent()
        notifyChanged()
    }

    private fun afterRemoval(
            before: List<IslandEvent> = events.value) {
        if (events.value.isEmpty()) {
            mode.value = CapsuleMode.Minimised
            selectedKey.value = null
            expandedByUser.value = false
            autoMinimiseAtMs.value = 0L
            overlayPancaked.value = false
            userPancaked.value = false
            homeSwipePancaked.value = false
            // v54: cancelling the LAST capsule leaves nothing
            // behind — no pancake, no pop-up window, no pending
            // return animation, so the overlay goes fully
            // touch-transparent (v51 dead-Done must not return).
            overlayShowUntilMs.value = 0L
            pancakeReturnPending.value = false
            overlayAppearAnimated.value = false
        } else if (events.value.none { it.key == selectedKey.value }) {
            // v108: stay at the same index — next
            // card slides in, never jump to first.
            selectedKey.value = capsuleKeyAfterRemoval(
                before.map { it.key },
                events.value.map { it.key }.toSet(),
                selectedKey.value)
                ?: events.value.first().key
            if (mode.value == CapsuleMode.Expanded &&
                !expandedByUser.value) minimise()
        }
        // v108: each bubble's remembered card also
        // stays at its index after a dismissal.
        if (events.value.isNotEmpty()) {
            val (liveBefore, normalBefore) =
                capsuleBubbleGroups(before)
            val surviving = events.value.map { it.key }.toSet()
            if (lastLiveKey.value != null &&
                    lastLiveKey.value !in surviving)
                lastLiveKey.value = capsuleKeyAfterRemoval(
                    liveBefore.map { it.key }, surviving,
                    lastLiveKey.value)
            if (lastNormalKey.value != null &&
                    lastNormalKey.value !in surviving)
                lastNormalKey.value = capsuleKeyAfterRemoval(
                    normalBefore.map { it.key }, surviving,
                    lastNormalKey.value)
        }
        syncCurrent()
    }

    /** User dismissal: gone from the capsule and suppressed until
     *  the notification itself leaves the shade. */
    fun dismiss(event: IslandEvent, cancelShade: Boolean = false,
                undoable: Boolean = false) {
        // v74 (Barney): deliberate X also dismisses the
        // shade notification. Ongoing call/media are
        // non-dismissible: capsule-only fallback.
        // v76: X dismisses ONLY this notification.
        // Ongoing media (paused YouTube) is dismissible
        // in the shade, so try; calls stay capsule-only.
        // Other capsule notifications remain untouched.
        // v102 (Barney): X on the player capsule
        // closes the WHOLE player — record the
        // suppression FIRST (stop/cancel churn reposts
        // must already be filtered), stop() only (no
        // pause after it, see MediaControls.stop),
        // then cancel the shade notification via the
        // listener. Ongoing media may refuse the
        // cancel; the capsule still clears and the
        // suppression keeps it from re-seeding until
        // playback starts again or a genuinely newer
        // post arrives after the churn grace. Calls
        // are untouched: no stop, no cancel, no
        // media suppression.
        if (cancelShade && event.isMedia && !event.isCall) {
            if (event.key.isNotEmpty()) {
                dismissedMedia[event.key] = MediaDismissal(
                    postTimeMs = event.postTimeMs,
                    dismissedAtMs = System.currentTimeMillis(),
                    wasPlaying = event.isPlaying)
                while (dismissedMedia.size > 24)
                    dismissedMedia.remove(
                        dismissedMedia.keys.first()) }
            event.mediaControls?.stop(event.isPlaying,
                cancelShade = { event.key.isNotEmpty() &&
                    IslandNotificationService
                        .cancelShade(event.key) },
                stillInShade = { event.key.isNotEmpty() &&
                    IslandNotificationService
                        .isInShade(event.key) }) }
        if (cancelShade && !event.isCall &&
            !event.isMedia && event.key.isNotEmpty())
            IslandNotificationService.cancelShade(event.key)
        dismissedKeys += event.key
        // v135: only capsule-only dismissal is
        // undoable — a shade-cancelled notification
        // cannot be brought back by Android.
        if (undoable && !cancelShade) {
            undoDismissEvent.value = event
            undoDismissUntilMs.value =
                System.currentTimeMillis() + 8000L
        }
        val before = events.value
        events.value = events.value.filter { it.key != event.key }
        afterRemoval(before)
        notifyChanged()
    }

    fun removeByKey(key: String?, id: Int, pkg: String? = null) {
        // v199 D2: a still-dwelling event removed
        // inside its dwell is dropped silently —
        // it never had a capsule presence.
        if (key != null) pendingDwell.remove(key)
        else pendingDwell.entries.removeAll {
            it.value.id == id &&
                (pkg == null || it.value.pkg == pkg) }
        // v59: remember live removals for the repost guard.
        events.value.filter {
            if (key != null) it.key == key
            else it.id == id && (pkg == null || it.pkg == pkg)
        }.forEach {
            if (isLiveActivity(it.ongoing, it.isCall, it.isMedia))
                recentlyRemovedAt[identityOf(it)] =
                    System.currentTimeMillis() }
        if (recentlyRemovedAt.size > 24) {
            val cutoff = System.currentTimeMillis() -
                LIVE_REPOST_UPDATE_MS
            recentlyRemovedAt.entries.removeAll {
                it.value < cutoff } }
        if (key != null) dismissedKeys.remove(key)
        // v102: dismissedMedia deliberately NOT
        // cleared here — the shade removal landing is
        // exactly when the stopped player may repost
        // and re-seed (seedFromShade runs right after
        // this in the listener).
        // IDs are only unique within a package.
        val before = events.value
        events.value = events.value.filter {
            if (key != null) it.key != key
            else !(it.id == id && (pkg == null || it.pkg == pkg)) }
        afterRemoval(before)
        notifyChanged()
    }

    fun tapMinimised(key: String) {
        overlayPancaked.value = false
        selectedKey.value = key
        events.value.firstOrNull { it.key == key }
            ?.let { noteGroupSelection(it) }
        mode.value = CapsuleMode.Expanded
        expandedByUser.value = true
        // v58: expanded live activity retracts after 3s
        // (interaction resets it); plain notifications keep
        // the settled user-held expansion.
        val ev = events.value.firstOrNull { it.key == key }
        autoMinimiseAtMs.value =
            if (ev != null && isLiveActivity(ev.ongoing,
                    ev.isCall, ev.isMedia) && !ev.callRinging)
                System.currentTimeMillis() + OVERLAY_SHOW_MS
            else 0L
        launcherLiveShowUntilMs.value =
            liveShowUntilMs(System.currentTimeMillis())
        Haptics.islandExpand()
        syncCurrent()
        notifyChanged()
    }

    /** v83 (Barney): tap outside the EXTENDED capsule
     *  retracts to minimised (launcher + overlay).
     *  Reply typing exempt; minimise() then gives the
     *  bubble its 3s before the pancake (v104 calls
     *  included; ringing stays full). */
    /** v103 (Barney, superseding swipe-dismiss):
     *  swiping the capsule out — any direction,
     *  expanded or minimised, home or overlay — just
     *  pancakes it. Never dismisses from capsule or
     *  shade. X still dismisses (media X closes the
     *  player). v104: ongoing call pancakes too;
     *  only a ringing call stays full. v105: this
     *  EXPLICIT swipe still pancakes on home proper
     *  too (userPancaked) — only automatic retract
     *  no longer pancakes there. Tap restores. */
    fun swipeOutToPancake() {
        val wasHomeProper = onHomeProper()
        userPancaked.value = events.value.none {
            capsuleCallStaysFull(it.isCall, it.callRinging) }
        minimise(liveRetract = true,
            explicitPancake = true)
        // v198: arm the home-swipe flag in the
        // swipe beat itself, after minimise —
        // the gate's v169 home veto and the
        // overlay refresh's home-proper clear
        // both target userPancaked alone, so
        // this flag carries the explicit
        // on-home swipe through them.
        if (wasHomeProper && userPancaked.value)
            homeSwipePancaked.value = true
    }

    /** v148: tap on the minimised For now pill
     *  (zero notifications) expands to the card.
     *  User-held: no auto-minimise, never
     *  auto-expands by itself. */
    fun expandIntentCapsule() {
        overlayPancaked.value = false
        userPancaked.value = false
        homeSwipePancaked.value = false
        mode.value = CapsuleMode.Expanded
        expandedByUser.value = true
        autoMinimiseAtMs.value = 0L
        Haptics.islandExpand()
        syncCurrent()
        notifyChanged()
    }

    fun tapOutsideExpanded() {
        if (capsuleTapOutsideMinimises(
                mode.value == CapsuleMode.Expanded,
                replyEditing.value)) minimise()
    }

    fun minimise(liveRetract: Boolean = false,
                 explicitPancake: Boolean = false) {
        mode.value = CapsuleMode.Minimised
        expandedByUser.value = false
        autoMinimiseAtMs.value = 0L
        val nowMs = System.currentTimeMillis()
        // v146: an EXPLICIT swipe/long-press still
        // pancakes immediately (one squash from
        // wherever it is; ringing stays full). The
        // AUTOMATIC live retract no longer does:
        // v59/v104 set overlayPancaked in the same
        // beat as the mode flip, so over other apps
        // the morph landed on the minimised pill
        // and the squash chained straight after it
        // — Barney's overlay video, against the
        // perfect launcher retract that lands and
        // stays. Automatic retract now lands on
        // the minimised bubble exactly like home,
        // dwells a full settled period measured
        // from the morph landing (not the flip),
        // and only then squashes once to the
        // pancake. Home proper arms no deadline at
        // all (v105: the bubble stays).
        if (explicitPancake && events.value.none {
                capsuleCallStaysFull(it.isCall,
                    it.callRinging) }) {
            overlayPancaked.value =
                !launcherForeground.value
            overlayShowUntilMs.value = 0L
            launcherLiveShowUntilMs.value =
                if (onHomeProper()) 0L
                else nowMs - 1L
            notifyChanged()
            return
        }
        overlayPancaked.value = false
        // Dwell deadline from the morph landing:
        // flip + morph + full dwell. On the
        // launcher no overlay window (leaving
        // pancakes immediately, v44).
        val dwellUntilMs =
            capsuleMinimisedDwellDeadlineMs(nowMs)
        overlayShowUntilMs.value =
            if (launcherForeground.value) 0L
            else dwellUntilMs
        launcherLiveShowUntilMs.value =
            if (onHomeProper()) 0L else dwellUntilMs
        notifyChanged()
    }

    /** dir: +1 = swipe up (next card), -1 = swipe
     *  down (previous). v87: scrolling only, never
     *  minimise/dismiss. v116 (Barney): loops —
     *  bottom next wraps to top, top previous
     *  wraps to bottom; one card does nothing. */
    fun swipeCard(dir: Int) {
        if (mode.value != CapsuleMode.Expanded) return
        val list = events.value
        val idx = list.indexOfFirst { it.key == selectedKey.value }
            .coerceAtLeast(0)
        val next = capsuleSwipeTarget(idx, list.size, dir)
            ?: return
        selectedKey.value = list[next].key
        noteGroupSelection(list[next])
        expandedByUser.value = true
        autoMinimiseAtMs.value = 0L
        noteLiveInteraction()
        Haptics.hover()
        syncCurrent()
    }

    /** v105: vertical swipe inside ONE expanded
     *  bubble cycles only that bubble's group (live
     *  top / normal bottom). v116 (Barney): each
     *  bubble loops within its own group — bottom
     *  next wraps to its top, top previous wraps
     *  to its bottom. Selection, user-held
     *  expansion and live-interaction timing follow
     *  swipeCard exactly. */
    fun swipeCardInGroup(dir: Int, liveGroup: Boolean) {
        if (mode.value != CapsuleMode.Expanded) return
        val (live, normal) = capsuleBubbleGroups(
            events.value)
        val group = if (liveGroup) live else normal
        val displayed = capsuleGroupDisplayed(group,
            selectedKey.value,
            if (liveGroup) lastLiveKey.value
            else lastNormalKey.value) ?: return
        val idx = capsuleGroupIndex(group, displayed)
        val next = capsuleSwipeTarget(idx, group.size, dir)
            ?: return
        selectedKey.value = group[next].key
        noteGroupSelection(group[next])
        expandedByUser.value = true
        autoMinimiseAtMs.value = 0L
        noteLiveInteraction()
        Haptics.hover()
        syncCurrent()
    }

    fun autoMinimiseIfDue() {
        val ev = selectedEvent()
        val liveRetract = ev != null &&
            isLiveActivity(ev.ongoing, ev.isCall, ev.isMedia) &&
            !ev.callRinging
        if (mode.value == CapsuleMode.Expanded &&
            !replyEditing.value &&
            (!expandedByUser.value || liveRetract) &&
            autoMinimiseAtMs.value > 0L &&
            System.currentTimeMillis() >= autoMinimiseAtMs.value)
            minimise(liveRetract = liveRetract)
    }

    /** Tap on the expanded card: minimise FIRST (so returning to
     *  the launcher never finds it expanded), then open.
     *  v105: openEvent takes the tapped bubble's own
     *  event — with two bubbles the tapped card is
     *  not necessarily the global selection, and
     *  opening the other bubble's app would be wrong. */
    fun openSelected(context: Context) {
        val ev = selectedEvent() ?: return
        openEvent(context, ev)
    }

    fun openEvent(context: Context, ev: IslandEvent) {
        selectedKey.value = ev.key
        noteGroupSelection(ev)
        // v58: locked app — unlock first, capsule stays.
        if (AppLockGate.isLockedPackage(context, ev.pkg) &&
            AppLockGate.lockedKeys(context).any {
                it.startsWith(ev.pkg + "/") }) {
            val key = AppLockGate.lockedKeys(context)
                .first { it.startsWith(ev.pkg + "/") }
            val grace = context.getSharedPreferences(
                "foldduo", Context.MODE_PRIVATE)
                .getString("appLockGraceV58", "screenoff")
            if (grace == "every" ||
                !AppLockGate.isUnlockedFor(key)) {
                minimise()
                AppLockGate.pendingCapsule = ev
                return
            }
        }
        minimise()
        RecentApps.record(context, ev.pkg)
        if (!ev.ongoing) dismiss(ev)
        var handled = openIslandEvent(context, ev)
        if (!handled) handled =
            GestureAccessibilityService.expandNotifications()
        if (!handled) Toast.makeText(context,
            tr("Couldn't open") + " ${ev.appLabel} " + tr("from the Live Capsule — pull down for notifications."),
            Toast.LENGTH_LONG).show()
    }

    /** v68: inline reply field open in the expanded
     *  capsule. The overlay window drops FLAG_NOT_FOCUSABLE
     *  while true so the keyboard can actually type into
     *  it over other apps; auto-minimise waits too. */
    val replyEditing = mutableStateOf(false)
    fun setReplyEditing(editing: Boolean) {
        if (replyEditing.value != editing) {
            replyEditing.value = editing
            notifyChanged()
        }
    }

    /** v68: a capsule action button was tapped. Fires the
     *  notification's own action PendingIntent and ONLY
     *  that — never openSelected. State follows the
     *  action kind; a stale/cancelled PendingIntent is
     *  reported, not papered over by opening the app. */
    fun performAction(context: Context, ev: IslandEvent,
                      action: CapsuleAction,
                      replyText: String? = null): Boolean {
        val kind = capsuleActionKind(action.label,
            action.semanticAction,
            !action.remoteInputs.isNullOrEmpty())
        noteLiveInteraction()
        val sent = sendCapsuleAction(context, action, replyText,
            forceBalOptIn = kind == CapsuleActionKind.EndCall ||
                kind == CapsuleActionKind.Answer)
        if (!sent) {
            Toast.makeText(context,
                tr("Couldn't run that action") +
                    " (${action.label})",
                Toast.LENGTH_LONG).show()
            return false
        }
        Log.i("Boo(k)", "capsule action label=${action.label} kind=$kind pkg=${ev.pkg}")
        if (kind == CapsuleActionKind.EndCall) {
            // v69 verification: if the call notification
            // is still live seconds later the action did
            // not end the call — say so; the capsule
            // (bubble, then pancake per v104 — tap to
            // summon) stays for a retry or a tap into
            // the dialer. If it ended, removal
            // already cleared the capsule and this no-ops.
            val appCtx = context.applicationContext
            val key = ev.key
            Handler(Looper.getMainLooper()).postDelayed({
                if (events.value.any { it.key == key && it.isCall }) {
                    Log.w("Boo(k)",
                        "capsule End call did not end call pkg=${ev.pkg}")
                    Toast.makeText(appCtx,
                        tr("Couldn't run that action") +
                            " (${action.label})",
                        Toast.LENGTH_LONG).show()
                    notifyChanged()
                }
            }, 4000L)
        }
        when (capsuleAfterAction(kind)) {
            CapsuleAfterAction.DismissCapsule -> dismiss(ev)
            CapsuleAfterAction.Minimise -> minimise()
            CapsuleAfterAction.Stay -> notifyChanged()
        }
        return true
    }

    val connected = mutableStateOf(false)
    /** True while Boo(k) is foreground: overlay island hides, the
     *  in-launcher island takes over (no duplicates). */
    val launcherForeground = mutableStateOf(false)
    /** v154 (Barney videos 23 Dec): true while Boo(k)
     *  Settings is foreground. Settings is a separate
     *  activity, so MainActivity.onStop cleared
     *  launcherForeground and the overlay capsule +
     *  taskbar trigger floated over Settings, eating
     *  first-row menu taps (Pop-ups, Intent Engine
     *  dead; lower rows worked). Overlay surfaces
     *  hide while Settings is up, exactly like home. */
    val settingsForeground = mutableStateOf(false)
    /** v199 (Barney's security thread): true while
     *  Intent Vault is the foreground app. The
     *  overlay service's usage-stats watch sets
     *  it; the overlay windows hide for exactly
     *  that span (capsuleOverlayVisible) and the
     *  capsule returns when the user leaves the
     *  Vault. Visibility only — none of the
     *  launcher-foreground bookkeeping (pancake
     *  returns, show windows) keys off it. */
    val vaultForeground = mutableStateOf(false)
    /** v41 (Barney): true while the App Library is the
     *  current/targeted page — the minimised capsule
     *  pancakes to the screen edge there so it does not
     *  cover the Sort button. Set by HomeScreen. */
    val libraryForeground = mutableStateOf(false)
    /** v47: true while search (global or Library) is open
     *  — the capsule pancakes there too instead of sitting
     *  over the search card (Pixel screenshot 9096). */
    val searchForeground = mutableStateOf(false)
}

/** v41 (Barney): capsule pancakes on the App Library —
 *  the minimised bubble sits over the Sort button in the
 *  Library title row. On the Library it squashes to the
 *  edge pancake (tap summons it full); expanded and
 *  ringing calls stay full, and leaving the Library
 *  brings the full capsule back. Pure for tests. */
fun libraryCapsulePancaked(hasEvents: Boolean,
                           libraryForeground: Boolean,
                           expanded: Boolean,
                           callActive: Boolean,
                           summoned: Boolean): Boolean =
    hasEvents && libraryForeground && !expanded &&
        !callActive && !summoned

/** v58/v104: in-launcher live-activity pancake — full
 *  for the 3s window after appearing/answering/
 *  summoning (ongoing call included), then edge.
 *  callActive here means ringing (capsuleCallActive).
 *  v105: homeProper (launcher home, no Library/
 *  search over it) NEVER auto-pancakes — the bubble
 *  stays. Library/search keep the window pancake
 *  (and libraryCapsulePancaked besides); over apps
 *  the overlay phase owns the pancake. Callers on
 *  the launcher surface must pass homeProper =
 *  capsuleOnHomeProper(...) for the surface they
 *  are rendering; the default preserves the
 *  window-expiry maths for the other surfaces. */
fun launcherLivePancaked(hasLive: Boolean, callActive: Boolean,
                         expanded: Boolean, nowMs: Long,
                         showUntilMs: Long,
                         homeProper: Boolean = false): Boolean =
    !homeProper && hasLive && !callActive && !expanded &&
        showUntilMs > 0L && nowMs >= showUntilMs

/** v59 (Barney video: retract animation played twice /
 *  capsule bounced extended<->pancake with call + clock
 *  alarm + screen recording live): timer/recording/alarm
 *  notifications are REMOVED and REPOSTED by their apps
 *  as they tick, so post() treated each tick as a brand
 *  new arrival — re-expanding (auto-extend), stealing
 *  selection and resetting the 2s window, alternating
 *  cards. A live activity reposting shortly after
 *  removal is an UPDATE, not a new arrival. Pure. */
const val LIVE_REPOST_UPDATE_MS = 20_000L
fun capsuleRepostIsUpdate(removedAtMs: Long, nowMs: Long,
                          live: Boolean): Boolean =
    live && removedAtMs > 0L &&
        nowMs - removedAtMs in 0L..LIVE_REPOST_UPDATE_MS

/** v15.1 notification-dot counts: package -> badge count, maintained
 *  by the island listener from the ACTIVE notification list. Compose
 *  state, so icons badge/unbadge live. Empty until notification
 *  access is granted and the listener connects. */
object NotificationDots {
    val counts = mutableStateOf<Map<String, Int>>(emptyMap())
    fun update(next: Map<String, Int>) {
        if (counts.value != next) counts.value = next
    }
}

/** v202 Item B: the screen-state feed for
 *  IslandState.screenInteractive. Registered
 *  once (application context) by whichever
 *  overlay service starts first; the
 *  ACTION_SCREEN_ON/OFF broadcasts are the
 *  only wakeups the gated poll loops take
 *  while the screen is off. Seeded from
 *  PowerManager so a service started while
 *  the screen is off begins gated. */
object ScreenState {
    private var registered = false
    fun ensureRegistered(context: Context) {
        if (registered) return
        registered = true
        IslandState.screenInteractive.value =
            interactiveNow(context)
        try {
            context.applicationContext
                .registerReceiver(
                    object : BroadcastReceiver() {
                        override fun onReceive(
                                c: Context?,
                                i: Intent?) {
                            when (i?.action) {
                                Intent.ACTION_SCREEN_ON ->
                                    IslandState
                                        .screenInteractive
                                        .value = true
                                Intent.ACTION_SCREEN_OFF ->
                                    IslandState
                                        .screenInteractive
                                        .value = false
                            }
                        }
                    }, IntentFilter().apply {
                        addAction(
                            Intent.ACTION_SCREEN_ON)
                        addAction(
                            Intent.ACTION_SCREEN_OFF) })
        } catch (e: Exception) { }
    }

    fun interactiveNow(context: Context): Boolean =
        try {
            context.getSystemService(
                android.os.PowerManager::class.java)
                ?.isInteractive ?: true
        } catch (e: Exception) { true }
}

/** v202 Item B (battery audit S4): which
 *  shade rows a RANKING update must re-parse.
 *  A ranking update used to schedule a full
 *  shade re-parse (v103's reconcile), but the
 *  only ranking-supplied inputs to a row's
 *  capsule visibility are its effective
 *  importance (ranking importance, lowered
 *  by its channel's) and its suspension —
 *  the fingerprint below. Reordering, people
 *  and rank churn touch neither. Returns the
 *  keys whose fingerprint changed (or that
 *  are new); a key that vanished is the
 *  removal path's business, never this one's.
 *  An empty [previous] (no baseline yet)
 *  returns every current key — the old full
 *  reconcile, so the first ranking update
 *  after connect loses nothing. Pure. */
fun capsuleRankingChangedKeys(
        previous: Map<String, Pair<Int, Boolean>>,
        current: Map<String, Pair<Int, Boolean>>):
        Set<String> {
    if (previous.isEmpty()) return current.keys
    val out = mutableSetOf<String>()
    for ((key, fp) in current)
        if (previous[key] != fp) out += key
    return out
}

class IslandNotificationService : NotificationListenerService() {
    companion object {
        @Volatile var instance: IslandNotificationService? = null
        fun cancelShade(key: String): Boolean = try {
            val i = instance
            if (i == null) false
            else { i.cancelNotification(key); true }
        } catch (e: Exception) { false }
        fun isInShade(key: String): Boolean = try {
            instance?.activeNotifications
                ?.any { it.key == key } == true
        } catch (e: Exception) { false }
    }
    private val labelIconCache =
        mutableMapOf<String, Pair<String, ImageBitmap?>>()
    // v76: live MediaSession callbacks by notification
    // key, so play/pause state updates without a repost.
    private val brandColourCache =
        mutableMapOf<String, Int>()
    private val mediaCallbacks = mutableMapOf<String,
        Pair<MediaController, MediaController.Callback>>()
    override fun onListenerConnected() {
        // v32: safe mode must not be bypassed by system-bound
        // services restarting after a crash.
        if (CrashGuard.safeModeArmed(this)) return
        instance = this
        IslandState.connected.value = true
        // v70: clear capsules orphaned while disconnected.
        try { IslandState.reconcileWithShade(
            (activeNotifications ?: emptyArray())
                .map { it.key }.toSet()) } catch (e: Exception) { }
        refreshBadgeCounts()
        seedFromShade()
    }

    /** v76 (Barney): capsule contains ALL current
     *  shade notifications except silent ones. Seed on
     *  connect and reconcile after post/remove. */
    // v124 battery: post/remove/ranking/media events
    // each re-parsed the WHOLE shade. Coalesce to one
    // seed per 250ms (latest state wins, removal
    // itself stays immediate in removeByKey).
    private val seedHandler =
        Handler(Looper.getMainLooper())
    // v202 Item B: a pending seed is either
    // FULL (post/remove/connect — the v124
    // coalesce, unchanged) or a ROW SET
    // (ranking updates — only the rows whose
    // ranking fingerprint changed). A full
    // seed subsumes any pending rows.
    private var seedFullPending = false
    private val seedRowsPending =
        mutableSetOf<String>()
    private val seedRunnable = Runnable {
        val full = seedFullPending
        val rows = seedRowsPending.toSet()
        seedFullPending = false
        seedRowsPending.clear()
        seedFromShade(if (full) null else rows)
    }
    private fun scheduleSeedFromShade() {
        seedFullPending = true
        seedHandler.removeCallbacks(seedRunnable)
        seedHandler.postDelayed(seedRunnable, 250L)
    }
    private fun scheduleSeedRows(keys: Set<String>) {
        if (keys.isEmpty()) return
        seedRowsPending += keys
        seedHandler.removeCallbacks(seedRunnable)
        seedHandler.postDelayed(seedRunnable, 250L)
    }
    private fun seedFromShade(
            onlyKeys: Set<String>? = null) {
        try {
            (activeNotifications ?: emptyArray()).forEach {
                if (onlyKeys != null &&
                    it.key !in onlyKeys)
                    return@forEach
                try { onNotificationPostedInner(it, seed = true) }
                catch (e: Throwable) { }
            }
        } catch (e: Throwable) { }
        // The fingerprint baseline tracks every
        // seed, so a later ranking update diffs
        // against the state the capsule was
        // actually built from.
        rankingFingerprints = rankingFingerprintMap()
        // v219 (L4): every landed seed is the next
        // cold birth's derivation.
        DerivedHomeStore.saveCapsule(this,
            IslandState.events.value)
    }
    // v202 Item B: the last ranking fingerprint
    // per shade key — (effective importance,
    // suspended), computed exactly as the
    // parse computes them in
    // onNotificationPostedInner.
    private var rankingFingerprints:
        Map<String, Pair<Int, Boolean>> = emptyMap()
    private fun rankingFingerprintMap(
            map: RankingMap? = null):
            Map<String, Pair<Int, Boolean>> {
        val out = mutableMapOf<
            String, Pair<Int, Boolean>>()
        try {
            val ranking = Ranking()
            val rm = map ?: currentRanking
            for (sbn in activeNotifications
                ?: emptyArray()) {
                var importance = Int.MAX_VALUE
                var suspended = false
                if (rm?.getRanking(sbn.key,
                        ranking) == true) {
                    importance = minOf(importance,
                        ranking.importance)
                    ranking.channel?.let {
                        importance = minOf(
                            importance, it.importance) }
                    suspended = ranking.isSuspended
                }
                out[sbn.key] = importance to suspended
            }
        } catch (e: Exception) { }
        return out
    }
    override fun onListenerDisconnected() {
        instance = null
        IslandState.connected.value = false
        NotificationDots.update(emptyMap())
    }
    override fun onNotificationRankingUpdate(rankingMap: RankingMap?) {
        if (CrashGuard.safeModeArmed(this)) return
        refreshBadgeCounts()
        // v103: importance/group changes can make a
        // shade entry capsule-visible (or not) without
        // a repost — reconcile from the shade.
        // v202 Item B (battery audit S4): the
        // reconcile is now scoped to the rows
        // whose ranking fingerprint actually
        // changed. A ranking update used to
        // re-parse the WHOLE shade (coalesced,
        // but complete) on every ordering /
        // people / rank churn — yet the only
        // ranking-supplied inputs to a row's
        // visibility are its effective
        // importance and suspension
        // (capsuleIncludesNotification), so
        // churn that touches neither re-parses
        // nothing. No baseline yet -> every key
        // (capsuleRankingChangedKeys), i.e. the
        // old full reconcile, so nothing the
        // v103 fix protected is lost.
        val current = rankingFingerprintMap(rankingMap)
        val changed = capsuleRankingChangedKeys(
            rankingFingerprints, current)
        rankingFingerprints = current
        if (changed.isNotEmpty())
            scheduleSeedRows(changed)
    }

    /** Recompute dot counts from ACTIVE notifications only — i.e.
     *  notifications still in the shade; dismissed ones are gone
     *  from the active list (and onNotificationRemoved excludes the
     *  key immediately). v16: SILENT notifications never badge —
     *  ranking/channel importance LOW or below (Android's silent
     *  section), importance NONE (not shown in the shade at all),
     *  suspended notifications and legacy priority LOW/MIN are all
     *  excluded. Also excluded: Boo(k) itself, group summaries
     *  (children carry the count), ongoing notifications
     *  (media/calls/progress are not badges) and channels that
     *  opted out of badges. A notification's own `number`
     *  (e.g. "5 unread") counts when it is larger than 1. */
    // v61 battery: badge recompute is a full active-
    // notification scan with ranking/channel checks.
    // Media/progress/download reposts + ranking updates
    // fired it many times a second. Coalesce to at most
    // one scan per 300ms, latest include/exclude wins;
    // dots still update effectively instantly.
    private val badgeHandler = Handler(Looper.getMainLooper())
    private var pendingInclude: StatusBarNotification? = null
    private var pendingExclude: String? = null
    private val badgeRunnable = Runnable {
        val inc = pendingInclude; val exc = pendingExclude
        pendingInclude = null; pendingExclude = null
        refreshBadgeCountsNow(inc, exc)
    }
    private fun refreshBadgeCounts(include: StatusBarNotification? = null,
                                   excludeKey: String? = null) {
        if (include != null) pendingInclude = include
        if (excludeKey != null) pendingExclude = excludeKey
        badgeHandler.removeCallbacks(badgeRunnable)
        badgeHandler.postDelayed(badgeRunnable, 300L)
    }

    private fun refreshBadgeCountsNow(include: StatusBarNotification? = null,
                                   excludeKey: String? = null) {
        try {
            val active = (activeNotifications ?: emptyArray()).toMutableList()
            if (include != null && active.none { it.key == include.key })
                active += include
            // v70: shade is authoritative — drop orphan
            // capsules (tapped/auto-cancelled/snoozed while
            // a removal was missed).
            IslandState.reconcileWithShade(active
                .map { it.key }
                .filter { it != excludeKey }.toSet())
            val next = mutableMapOf<String, Int>()
            for (item in active) {
                if (excludeKey != null && item.key == excludeKey) continue
                val n = item.notification ?: continue
                if (item.packageName == packageName) continue
                if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) continue
                if (item.isOngoing) continue
                @Suppress("DEPRECATION")
                if (n.priority <= Notification.PRIORITY_LOW) continue
                try {
                    val ranking = Ranking()
                    if (currentRanking?.getRanking(item.key, ranking) == true) {
                        if (ranking.channel?.canShowBadge() == false) continue
                        if (ranking.isSuspended) continue
                        // Silent = importance LOW/MIN/NONE in the
                        // ranking or on the channel itself.
                        val importance = minOf(ranking.importance,
                            ranking.channel?.importance ?: Int.MAX_VALUE)
                        if (importance <= NotificationManager.IMPORTANCE_LOW)
                            continue
                    }
                } catch (e: Exception) { }
                val add = maxOf(1, n.number)
                next[item.packageName] =
                    minOf(99, (next[item.packageName] ?: 0) + add)
            }
            NotificationDots.update(next)
        } catch (e: Exception) { }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // v32: one malformed notification must never crash-loop
        // the home app on every listener rebind.
        try { onNotificationPostedInner(sbn); scheduleSeedFromShade() }
        catch (e: Throwable) { Log.w("Boo(k)", "notification parse failed", e) }
    }
    private fun onNotificationPostedInner(
        sbn: StatusBarNotification?, seed: Boolean = false) {
        if (sbn == null) return
        if (CrashGuard.safeModeArmed(this)) return
        // Dots first (non-silent shade notifications only, see
        // refreshBadgeCounts), before the island filtering.
        if (!seed) refreshBadgeCounts(include = sbn)
        val n = sbn.notification ?: return
        // Ongoing notifications only for live-activity-like categories (media,
        // calls, navigation); silent ongoing system noise is ignored.
        val liveCats = setOf(Notification.CATEGORY_TRANSPORT, Notification.CATEGORY_CALL,
            Notification.CATEGORY_NAVIGATION, Notification.CATEGORY_PROGRESS)
        val isGroupSummary =
            n.flags and Notification.FLAG_GROUP_SUMMARY != 0
        // v103: summary alone in the active list IS
        // the visible entry (Amazon group); with
        // children present they represent it.
        val hasGroupChildren = isGroupSummary && try {
            (activeNotifications ?: emptyArray()).any {
                it.key != sbn.key &&
                    it.groupKey == sbn.groupKey &&
                    it.notification.flags and
                        Notification.FLAG_GROUP_SUMMARY == 0 }
        } catch (e: Exception) { false }
        if (!seed) learnFromNotificationTitle(sbn, n)
        // v11: never show SILENT notifications in the island. Silent =
        // ranking/channel importance MIN or LOW, or legacy priority low/min.
        // Exempt only ongoing live activities (media/calls/navigation/
        // progress), which Android itself posts at low importance but which
        // are exactly what an island is for.
        val isLive = (sbn.isOngoing ||
            n.category == Notification.CATEGORY_CALL) &&
            n.category in liveCats
        // v76: seeding includes ongoing shade entries;
        // the silent check below still excludes silent.
        if (sbn.isOngoing && !isLive && !seed) return
        // v103: shade-visibility inclusion (see
        // capsuleIncludesNotification) — LOW-importance
        // visible entries (Amazon) are in, MIN/NONE
        // minimised/silent stay out.
        var importance = Int.MAX_VALUE
        var suspended = false
        try {
            val ranking = Ranking()
            if (currentRanking?.getRanking(sbn.key, ranking) == true) {
                importance = minOf(importance, ranking.importance)
                ranking.channel?.let { importance = minOf(importance, it.importance) }
                suspended = ranking.isSuspended
            }
        } catch (e: Exception) { }
        @Suppress("DEPRECATION")
        if (!capsuleIncludesNotification(importance,
                n.priority, isGroupSummary,
                hasGroupChildren, suspended, isLive))
            return
        // v108: SystemUI media summary duplicates the
        // player's live capsule with a raw label.
        run {
            val ex = n.extras
            val t0 = ex.getCharSequence(
                Notification.EXTRA_TITLE)?.toString() ?: ""
            val x0 = (ex.getCharSequence(
                Notification.EXTRA_BIG_TEXT)
                ?: ex.getCharSequence(
                    Notification.EXTRA_TEXT))
                ?.toString() ?: ""
            if (capsuleIsSystemMediaSummary(
                    sbn.packageName, t0, x0)) return
        }
        val extras = n.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = (extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_TEXT))?.toString() ?: ""
        if (title.isBlank() && text.isBlank() &&
            n.category != Notification.CATEGORY_TRANSPORT &&
            !extras.containsKey(Notification.EXTRA_MEDIA_SESSION)) return
        // v61 battery: label + shaped 144px icon were
        // regenerated on EVERY post (media/progress
        // reposts included). Cache per package+shape.
        val shape = iconStyleConfig(this).shape
        val cacheKey = sbn.packageName + "|" + shape
        val cached = labelIconCache[cacheKey]
        val label = cached?.first ?: try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        } catch (e: Exception) { sbn.packageName }
        val icon = cached?.second ?: try { shapedIconBitmap(packageManager.getApplicationIcon(sbn.packageName), 144, shape)?.asImageBitmap() }
                   catch (e: Exception) { null }
        if (cached == null) {
            if (labelIconCache.size > 64) labelIconCache.clear()
            labelIconCache[cacheKey] = label to icon
        }
        // v26 media live activity: TRANSPORT category, a media
        // session token, or MediaStyle template. Parse session
        // state/metadata for controls + progress; fall back to
        // the notification's own action PendingIntents.
        @Suppress("DEPRECATION")
        val sessionToken = try {
            extras.getParcelable<MediaSession.Token>(
                Notification.EXTRA_MEDIA_SESSION)
        } catch (e: Exception) { null }
        val template = extras.getString(Notification.EXTRA_TEMPLATE) ?: ""
        val isMedia = n.category == Notification.CATEGORY_TRANSPORT ||
            sessionToken != null || template.contains("MediaStyle")
        var mediaTitle = title
        var mediaText = text
        var isPlaying = false
        var positionMs = 0L
        var durationMs = 0L
        var speed = 1f
        var controller: MediaController? = null
        if (isMedia && sessionToken != null) {
            try {
                controller = MediaController(this, sessionToken)
                val md = controller.metadata
                md?.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() }?.let { mediaTitle = it }
                (md?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?: md?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST))
                    ?.takeIf { it.isNotBlank() }?.let { mediaText = it }
                durationMs = md?.getLong(
                    MediaMetadata.METADATA_KEY_DURATION) ?: 0L
                val ps = controller.playbackState
                if (ps != null) {
                    isPlaying = ps.state == PlaybackState.STATE_PLAYING ||
                        ps.state == PlaybackState.STATE_BUFFERING
                    positionMs = ps.position.coerceAtLeast(0L)
                    speed = if (ps.playbackSpeed > 0f) ps.playbackSpeed else 1f
                }
            } catch (e: Exception) { controller = null }
        }
        if (isMedia && durationMs <= 0L) {
            // Progress extras fallback (some players only post these).
            val max = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
            val prog = extras.getInt(Notification.EXTRA_PROGRESS, 0)
            if (max > 0) { durationMs = max.toLong(); positionMs = prog.toLong() }
        }
        val controls = if (!isMedia) null else {
            var prev: PendingIntent? = null
            var playPause: PendingIntent? = null
            var next: PendingIntent? = null
            var close: PendingIntent? = null
            n.actions?.forEach { action ->
                val t = action.title?.toString()?.lowercase() ?: ""
                when {
                    mediaCloseAction(t,
                        action.semanticAction) -> {
                        if (close == null)
                            close = action.actionIntent }
                    "previous" in t || "prev" in t || "rewind" in t ->
                        prev = action.actionIntent
                    "next" in t || "forward" in t -> next = action.actionIntent
                    "play" in t || "pause" in t -> {
                        playPause = action.actionIntent
                        if (controller == null) isPlaying = "pause" in t
                    }
                }
            }
            MediaControls(controller, prev, playPause, next,
                deleteIntent = n.deleteIntent,
                appContext = applicationContext,
                closeIntent = close)
        }
        if (isMedia && controller != null) {
            val key = sbn.key ?: ""
            if (key.isNotBlank() &&
                mediaCallbacks[key]?.first !== controller) {
                mediaCallbacks.remove(key)?.let { (c, cb) ->
                    try { c.unregisterCallback(cb) }
                    catch (e: Exception) { } }
                val cb = object : MediaController.Callback() {
                    override fun onPlaybackStateChanged(
                        state: PlaybackState?) {
                        if (state == null) return
                        // v102: playback starting again
                        // after a media X clears the
                        // suppression; re-seed so the
                        // capsule returns for the new
                        // playback even if the player does
                        // not repost its notification.
                        if (IslandState.updateMediaPlaying(key,
                            state.state ==
                                PlaybackState.STATE_PLAYING ||
                            state.state ==
                                PlaybackState.STATE_BUFFERING,
                            state.position,
                            state.playbackSpeed))
                            scheduleSeedFromShade()
                    }
                    override fun onSessionDestroyed() {
                        mediaCallbacks.remove(key)
                    }
                }
                try {
                    controller.registerCallback(cb)
                    mediaCallbacks[key] = controller to cb
                } catch (e: Exception) { }
            }
        }
        // v76: coloured media button mimics app colour.
        // v124: icon-render + pixel scan cached per
        // package (was per seed parse).
        val brandColour = if (!isMedia) 0
            else if (isBrandColour(n.color)) n.color
            else brandColourCache[sbn.packageName] ?: try {
                val bmp = shapedIconBitmap(
                    packageManager.getApplicationIcon(
                        sbn.packageName), 48, shape)
                if (bmp == null) 0 else {
                    val px = IntArray(bmp.width * bmp.height)
                    bmp.getPixels(px, 0, bmp.width, 0, 0,
                        bmp.width, bmp.height)
                    brandColourFromPixels(px)
                }
            } catch (e: Exception) { 0 }
                .also { brandColourCache[sbn.packageName] = it }
        val islandEvent = IslandEvent(
            sbn.id, label, mediaTitle, mediaText, sbn.packageName,
            n.contentIntent, sbn.isOngoing, icon, sbn.key ?: "",
            isMedia = isMedia, isPlaying = isPlaying,
            positionMs = positionMs, durationMs = durationMs,
            playbackSpeed = speed,
            positionAtElapsedMs = SystemClock.elapsedRealtime(),
            mediaControls = controls,
            appColour = brandColour,
            isCall = n.category == Notification.CATEGORY_CALL,
            callRinging = n.category ==
                Notification.CATEGORY_CALL && callIsRinging(
                    n.actions?.mapNotNull {
                        it.title?.toString() } ?: emptyList(),
                    n.actions?.map { it.semanticAction }
                        ?: emptyList(),
                    extras.getInt("android.callType", 0)),
            callStartedAtMs = if (n.category ==
                Notification.CATEGORY_CALL) {
                val w = n.`when`
                if (w > 0L && w <= System.currentTimeMillis()) w
                else System.currentTimeMillis()
            } else 0L,
            // Notification actions (call controls first-class);
            // media transport already has its own controls.
            actions = if (isMedia) emptyList() else
                (n.actions?.mapNotNull { a ->
                    val t = a.title?.toString()?.trim()
                    if (t.isNullOrBlank() || a.actionIntent == null)
                        null else CapsuleAction(t, a.actionIntent,
                            a.semanticAction,
                            a.remoteInputs?.takeIf { it.isNotEmpty() })
                } ?: emptyList()).take(3),
            // v102: media-X re-seed suppression key.
            postTimeMs = sbn.postTime)
        if (seed) IslandState.postSeeded(islandEvent)
        else IslandState.post(islandEvent)
        // v35: make sure the overlay service is actually
        // running when a notification lands over another app
        // (it was only started from the launcher root, so if
        // it had been killed the capsule never popped up).
        // v40: start it even while Boo(k) is foreground, so
        // the overlay window already exists (hidden, 1px)
        // before he leaves for another app — starting it at
        // the moment of leaving was part of the capsule
        // vanishing for a second on the switch (Barney).
        try {
            val sp = getSharedPreferences("foldduo", MODE_PRIVATE)
            if (sp.getBoolean("islandOverlayV35", true) &&
                sp.getBoolean("islandOn", true) &&
                android.provider.Settings.canDrawOverlays(this))
                IslandOverlayService.start(this)
        } catch (e: Throwable) { }
    }
    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        try { onNotificationRemovedInner(sbn) }
        catch (e: Throwable) { Log.w("Boo(k)", "notification remove failed", e) }
    }
    private fun onNotificationRemovedInner(sbn: StatusBarNotification?) {
        if (sbn != null) {
            mediaCallbacks.remove(sbn.key)?.let { (c, cb) ->
                try { c.unregisterCallback(cb) }
                catch (e: Exception) { } }
            IslandState.removeByKey(sbn.key, sbn.id, sbn.packageName)
            refreshBadgeCounts(excludeKey = sbn.key)
            scheduleSeedFromShade()
        }
    }

    /**
     * v14 opt-in interest learning from notifications. OFF by default
     * (Settings -> Discover interests). Privacy rules, hard-coded:
     *  - only the app name + notification TITLE are looked at;
     *    EXTRA_TEXT / message bodies are NEVER read here;
     *  - messaging, mail, call and social apps are excluded entirely;
     *  - only topic keywords are stored (on-device), with the source
     *    app labelled, and every learned interest is removable.
     */
    private fun learnFromNotificationTitle(sbn: StatusBarNotification, n: Notification) {
        try {
            val sp = getSharedPreferences("foldduo", MODE_PRIVATE)
            if (!sp.getBoolean("setupWizardDone", true)) return // v37 disclosure gate
            if (!sp.getBoolean("learnFromNotifications", true)) return
            val pkg = sbn.packageName.lowercase()
            val excludedCats = setOf(Notification.CATEGORY_MESSAGE,
                Notification.CATEGORY_EMAIL, Notification.CATEGORY_CALL,
                Notification.CATEGORY_SOCIAL, Notification.CATEGORY_ALARM,
                Notification.CATEGORY_REMINDER, Notification.CATEGORY_EVENT)
            if (n.category in excludedCats) return
            val excludedPkgs = listOf("whatsapp", "messenger", "instagram",
                "telegram", "signal", "gmail", "outlook", "messaging", "discord",
                "slack", "teams", "snapchat", "tiktok", "facebook", "dialer",
                "calendar", "clock")
            if (excludedPkgs.any { pkg.contains(it) }) return
            if (pkg == packageName) return
            val title = n.extras.getCharSequence(Notification.EXTRA_TITLE)
                ?.toString() ?: return
            if (title.isBlank()) return
            val label = try {
                packageManager.getApplicationLabel(
                    packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
            } catch (e: Exception) { sbn.packageName }
            val topics = (topicsForText(title) +
                topicsForApp(sbn.packageName, label, "")).distinct()
            if (topics.isEmpty()) return
            val inbox = (sp.getStringSet("outsideInterestInbox", emptySet())
                ?: emptySet()).toMutableSet()
            val before = inbox.size
            topics.forEach { inbox += "$it|Notifications · $label" }
            // v124: no prefs write when nothing learned.
            if (inbox.size != before)
                sp.edit().putStringSet("outsideInterestInbox", inbox).apply()
        } catch (e: Exception) { }
    }
}
