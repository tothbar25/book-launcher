package com.walhsys.foldduo

import android.content.Context
import android.view.MotionEvent
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** v204 (Section 2): a minimal on-device
 *  diagnostics log for the launcher. The
 *  Browser has carried one since its diag
 *  builds; the launcher's own was removed
 *  in v125 (a SharedPreferences ring, purged
 *  at startup), leaving only the crash log —
 *  so an instrumentation line like the
 *  overlay geometry entry below had nowhere
 *  to land. This is deliberately tiny:
 *  append-only lines in files/diag/, capped,
 *  never throws, no UI of its own (the safe
 *  screen's Share includes the tail). It
 *  exists to answer ONE question per entry
 *  on Barney's device, not as a general
 *  logging framework. */
/** v237 (S-PERF-1, perf audit 4-A — the
 *  audit's largest single conviction): the
 *  writer core, pure java.io so the JVM suite
 *  executes it end to end. Pre-v237 EVERY
 *  DiagLog.log call paid, on the caller's
 *  thread (the main thread included): open +
 *  append + a readLines() of the WHOLE file +
 *  a conditional full rewrite — a single cold
 *  birth emitted ~15 lines inside 180 ms, each
 *  one a read-the-whole-file flash operation
 *  interleaved with start-up work, and
 *  instrumented overlay paths logged
 *  mid-gesture the same way.
 *
 *  The core inverts who pays: log() only
 *  enqueues (a lock, an add, a signal); ONE
 *  background writer drains the queue in
 *  FIFO order — a single queue, so the
 *  file's order is the enqueue order,
 *  globally, which is stronger than the
 *  per-tag ordering the instruments rely on.
 *  The trim (keep the newest MAX_LINES) runs
 *  on the writer, at most once per drain
 *  batch that crosses the cap, and re-reads
 *  the file before rewriting so lines another
 *  process appended since this core started
 *  are merged, never clobbered — the
 *  pre-v237 path re-read+rewrote on EVERY
 *  line from EVERY process, so this is
 *  strictly safer than what it replaces.
 *  Contents, cap and format are unchanged:
 *  after any drain the file holds exactly
 *  the newest MAX_LINES lines, as before.
 *
 *  [flush] drains synchronously on the
 *  caller's thread (recent() uses it, so a
 *  line logged a breath before a Share is
 *  in the file the share reads — the old
 *  synchronous path's guarantee).
 *  [flushBounded] is the crash path's door:
 *  it takes the drain lock only if it frees
 *  within the timeout, so a dying process
 *  can force its queued lines onto disk
 *  without ever hanging on a stuck writer. */
class DiagLogCore(private val target: File) {
    companion object {
        const val MAX_LINES = 200
    }

    private val lock =
        java.util.concurrent.locks.ReentrantLock()
    private val notEmpty = lock.newCondition()
    private val queue = ArrayDeque<String>()
    /** Lines believed in the file; -1 until
     *  the first drain counts them. Guarded
     *  by [lock]. */
    private var knownCount = -1

    /** Enqueue one fully-formatted line.
     *  Never does I/O, never throws. */
    fun enqueue(line: String) {
        try {
            lock.lock()
            try {
                queue.addLast(line)
                notEmpty.signal()
            } finally { lock.unlock() }
        } catch (e: Throwable) { }
    }

    /** Lines waiting to be written. */
    fun pending(): Int {
        lock.lock()
        try { return queue.size }
        finally { lock.unlock() }
    }

    /** Append every queued line to the file
     *  (FIFO), then trim to the newest
     *  MAX_LINES if the cap is crossed.
     *  Caller holds [lock]. Returns the
     *  number of lines appended. */
    private fun drainLocked(): Int {
        if (queue.isEmpty()) return 0
        if (knownCount < 0) {
            knownCount = try {
                if (target.exists())
                    target.readLines().size else 0
            } catch (e: Throwable) { 0 }
        }
        val batch = queue.toList()
        queue.clear()
        target.parentFile?.mkdirs()
        target.appendText(batch.joinToString(
            "\n", postfix = "\n"))
        knownCount += batch.size
        if (knownCount > MAX_LINES) {
            // Re-read before rewriting: another
            // process may have appended since
            // this core's count was taken; the
            // newest MAX_LINES of the FILE as it
            // stands is the trim, so nothing a
            // sibling process wrote is lost here.
            val lines = target.readLines()
            if (lines.size > MAX_LINES) {
                target.writeText(lines.takeLast(
                    MAX_LINES).joinToString(
                    "\n", postfix = "\n"))
                knownCount = MAX_LINES
            } else knownCount = lines.size
        }
        return batch.size
    }

    /** One writer-thread step: block until a
     *  line is queued, then drain. I/O
     *  failures are swallowed (diagnostics
     *  must not kill their own writer); the
     *  batch is already dequeued, matching
     *  the old path's best-effort append. */
    fun writerStep() {
        lock.lock()
        try {
            while (queue.isEmpty())
                notEmpty.await()
            try { drainLocked() }
            catch (e: Throwable) { }
        } catch (e: InterruptedException) {
            // Daemon writer: an interrupt just
            // re-enters the loop at the caller.
        } finally { lock.unlock() }
    }

    /** Drain synchronously on the caller's
     *  thread. Returns lines appended. */
    fun flush(): Int {
        lock.lock()
        try { return drainLocked() }
        finally { lock.unlock() }
    }

    /** The crash path's drain: like [flush],
     *  but never waits longer than
     *  [timeoutMs] for the drain lock — a
     *  process on its way out must not hang
     *  behind a stuck writer. True when the
     *  queue is empty afterwards (drained
     *  here, or already drained by the
     *  writer). */
    fun flushBounded(timeoutMs: Long): Boolean {
        val got = try {
            lock.tryLock(timeoutMs,
                java.util.concurrent.TimeUnit
                    .MILLISECONDS)
        } catch (e: InterruptedException) { false }
        if (!got) return false
        try {
            try { drainLocked() }
            catch (e: Throwable) { }
            return queue.isEmpty()
        } finally { lock.unlock() }
    }
}

object DiagLog {
    private const val DIR = "diag"
    private const val NAME = "diag-log.txt"

    @Volatile private var core: DiagLogCore? = null

    private fun file(context: Context): File =
        File(File(context.filesDir, DIR)
            .apply { mkdirs() }, NAME)

    /** The process's one writer core,
     *  created (with its daemon writer
     *  thread) on first use. The file is
     *  resolved from the application context,
     *  so every caller in the process drains
     *  into the same queue. */
    private fun core(context: Context): DiagLogCore {
        core?.let { return it }
        synchronized(this) {
            core?.let { return it }
            val created = DiagLogCore(
                file(context.applicationContext))
            val writer = Thread {
                while (true) {
                    try { created.writerStep() }
                    catch (e: Throwable) { }
                }
            }
            writer.name = "book-diag-writer"
            writer.isDaemon = true
            writer.start()
            core = created
            return created
        }
    }

    /** Append one line (timestamped). Never
     *  throws — diagnostics must not be able
     *  to break the surface they observe.
     *  v237 (S-PERF-1): the line is ENQUEUED,
     *  not written — the background writer
     *  (see DiagLogCore) owns the file I/O
     *  now, so no caller thread, the main
     *  thread included, ever pays flash I/O
     *  for a diagnostics line. The logcat
     *  mirror stays synchronous, as before. */
    fun log(context: Context, line: String) {
        try {
            val stamp = SimpleDateFormat(
                "yyyy-MM-dd HH:mm:ss.SSS",
                Locale.UK).format(Date())
            core(context).enqueue("[$stamp] $line")
        } catch (e: Throwable) { }
        try {
            android.util.Log.i("BookDiag", line)
        } catch (e: Throwable) { }
    }

    /** Drain the queue onto disk NOW, on the
     *  caller's thread. Used by [recent] so a
     *  share reads what was just logged. */
    fun flush(context: Context) {
        try { core(context).flush() }
        catch (e: Throwable) { }
    }

    /** v237 (S-PERF-1): the crash path's
     *  flush — CrashGuard calls this before
     *  the process dies, so every diagnostics
     *  line queued up to the crash is on disk
     *  beside the crash record (the geofence
     *  conviction of v236 rode on exactly
     *  these lines surviving). Bounded: if
     *  the writer cannot be reached within
     *  [timeoutMs] the call returns instead
     *  of hanging a dying process. */
    fun flushBounded(context: Context,
                     timeoutMs: Long = 1500L):
            Boolean = try {
        core(context).flushBounded(timeoutMs)
    } catch (e: Throwable) { false }

    /** The log's current contents ("" when
     *  nothing has been recorded). Flushes
     *  first: the pre-v237 path wrote
     *  synchronously, so a reader always saw
     *  every line logged before it — that
     *  guarantee is kept. */
    fun recent(context: Context): String = try {
        flush(context)
        file(context).takeIf { it.exists() }
            ?.readText() ?: ""
    } catch (e: Throwable) { "" }
}

/** v206: the Settings › About & access ›
 *  Share diagnostics text — the SAME
 *  composition the safe screen's Share crash
 *  log uses (a heading plus the log tail),
 *  with a plain-language intro standing in
 *  for the crash report. Until v206 the log
 *  could only leave the phone via that safe
 *  screen, which appears only after a crash,
 *  so the v205 geometry evidence had no
 *  door. Pure: the caller passes the intro
 *  (already translated) and the tail from
 *  [DiagLog.recent]. The log itself is never
 *  cleared or reset by sharing. */
fun diagnosticsShareText(
        intro: String, logTail: String): String =
    intro + "\n\n--- Diagnostics (v204) ---\n" +
        logTail.ifBlank { "(no entries)" }

/** v217 (S3, lag/touch trace §1): ONE timing
 *  line per EXECUTED predictive pass — the
 *  search path emitted no DiagLog lines at all
 *  before this, so the per-keystroke workload
 *  the trace convicted in code was unmeasurable
 *  from the device's own diagnostics. The line
 *  carries the merged-profile duration and the
 *  core predict duration of the pass, in ms,
 *  plus the query LENGTH — never the query
 *  itself (§8: raw queries are never stored,
 *  logged or synced, and a timing line is a
 *  log). With S1's cache, a typing session
 *  should show profileMs collapsing to ~0
 *  after the first keystroke; a profileMs that
 *  stays fat per line re-convicts the cache on
 *  the device, which is what the line is for.
 *  Pure, tested. */
fun searchPredictDiagLine(
        queryLength: Int,
        profileMs: Long,
        predictMs: Long): String =
    "search-predict" +
        " len=$queryLength" +
        " profileMs=$profileMs" +
        " predictMs=$predictMs"

/** v204 (Section 2): ONE diagnostics line for
 *  an overlay window-geometry change that
 *  syncWindowParams actually APPLIED while
 *  the capsule mode was Expanded — the
 *  geometry-flap suspect of the
 *  capsule-fornow-scroll diagnosis (Part B).
 *  v205 (Step 2): the line is RESHAPED for
 *  the window applier — it now records EVERY
 *  geometry application the applier commands
 *  (any mode), because the applier is the
 *  parity checker for the rewrite: a correct
 *  overlay shows applications ONLY at the
 *  sanctioned beats (the via field names the
 *  beat: a flip-beat target change, a settle,
 *  a landing, a touch-end flush), never
 *  mid-episode and never during a touch
 *  stream. Old -> new geometry plus the
 *  applier context: its target, the kind
 *  being applied and the sheet span. Pure,
 *  tested.
 *  v207 (S6, capsule-flying-bounce trace §3):
 *  the §54 log could not account for every
 *  position it recorded — it carried neither
 *  the placement mode nor the latch that fed
 *  it, so the wrong-edge parking and the
 *  phantom from-position were undecidable
 *  retroactively. The line now also records
 *  the NEW params' gravity, the latch's side
 *  (islandLeft), the latched dock edge the
 *  explicit-X mode consumed, whether the
 *  fixed window dims were stale at the apply,
 *  and the fold-posture epoch — the fields
 *  the parity checker was missing. */
fun overlayGeometryDiagLine(
        via: String,
        oldWidth: Int, oldHeight: Int,
        oldX: Int, oldY: Int,
        newWidth: Int, newHeight: Int,
        newX: Int, newY: Int,
        target: String,
        applied: String,
        sheet: Boolean,
        gravity: Int,
        islandLeft: Boolean,
        latchedEdgePx: Int,
        stale: Boolean,
        postureEpoch: Int): String =
    "overlay-geometry apply" +
        " via=$via" +
        " ${oldWidth}x${oldHeight}@$oldX,$oldY" +
        " -> ${newWidth}x${newHeight}@$newX,$newY" +
        " target=$target applied=$applied" +
        " sheet=$sheet" +
        " gravity=$gravity" +
        " left=$islandLeft" +
        " edge=$latchedEdgePx" +
        " stale=$stale" +
        " posture=$postureEpoch"

/** v207 (S6): ONE diagnostics line for a
 *  capsule window BIRTH — buildWindow's
 *  addView. Births never passed through the
 *  logged syncWindowParams path, yet a birth's
 *  params become the next apply line's "from"
 *  (the §54 phantom from-position, 1878,6):
 *  the log could not account for a position
 *  no apply had ever written. Every birth now
 *  records the params it was born with and
 *  which path built it (via: build = service
 *  birth, raise = raiseAboveTaskbar, rebuild
 *  = rebuildWindows, geometry = the v207 S1
 *  executor's rebuild-instead-of-resize).
 *  Pure, tested. */
fun overlayGeometryBirthDiagLine(
        via: String,
        width: Int, height: Int,
        x: Int, y: Int,
        gravity: Int,
        applied: String): String =
    "overlay-geometry birth" +
        " via=$via" +
        " ${width}x${height}@$x,$y" +
        " gravity=$gravity" +
        " applied=$applied"

/** v208 (S2, capsule-slide-down trace §2.3):
 *  the old -> new delta of two geometry
 *  latches, naming ONLY the fields that
 *  differ, in latch-declaration order
 *  ("kind:Expanded->Mini,anchor:100->132"),
 *  or "none" when the latches agree. The
 *  field that earned a command is the whole
 *  content of the delta — that is what the
 *  execute line below exists to expose.
 *  Pure, tested. */
fun capsuleGeometryKeyDelta(
        oldKey: CapsuleGeometryKey,
        newKey: CapsuleGeometryKey): String {
    val parts = mutableListOf<String>()
    if (oldKey.kind != newKey.kind)
        parts += "kind:${oldKey.kind}->" +
            "${newKey.kind}"
    if (oldKey.sheet != newKey.sheet)
        parts += "sheet:${oldKey.sheet}->" +
            "${newKey.sheet}"
    if (oldKey.replying != newKey.replying)
        parts += "replying:${oldKey.replying}" +
            "->${newKey.replying}"
    if (oldKey.miniWidthDp != newKey.miniWidthDp)
        parts += "miniW:${oldKey.miniWidthDp}" +
            "->${newKey.miniWidthDp}"
    if (oldKey.anchorPx != newKey.anchorPx)
        parts += "anchor:${oldKey.anchorPx}" +
            "->${newKey.anchorPx}"
    if (oldKey.surfaceWDp != newKey.surfaceWDp)
        parts += "surfW:${oldKey.surfaceWDp}" +
            "->${newKey.surfaceWDp}"
    if (oldKey.surfaceHDp != newKey.surfaceHDp)
        parts += "surfH:${oldKey.surfaceHDp}" +
            "->${newKey.surfaceHDp}"
    if (oldKey.undoActive != newKey.undoActive)
        parts += "undo:${oldKey.undoActive}" +
            "->${newKey.undoActive}"
    if (oldKey.islandLeft != newKey.islandLeft)
        parts += "left:${oldKey.islandLeft}" +
            "->${newKey.islandLeft}"
    return if (parts.isEmpty()) "none"
        else parts.joinToString(",")
}

/** v208 (S2, capsule-slide-down trace
 *  §2.2-§2.3 + §3): ONE diagnostics line for
 *  an EXECUTED applier command, written by
 *  executeGeometry for BOTH executors. The
 *  rebuild branch wrote no apply line
 *  pre-v208 (only the in-place branch's
 *  syncWindowParams logged), so a rebuild
 *  command was invisible in the apply stream
 *  and two distinct commands read as one
 *  desynced command in the §59 log — a birth
 *  7.3 s after "its" apply, a born size
 *  disagreeing with an earlier apply. The
 *  line carries the beat (via), the old ->
 *  new key delta ("first" for the first
 *  command a host executes), the overlay
 *  phase and the visual view's visibility in
 *  the same beat — the phase/visibility pair
 *  being the trace §3 settling evidence for
 *  the Hidden->Mini->Hidden tail. It records
 *  the command's EXECUTION, never a decision
 *  to change anything: no behaviour change.
 *  Pure, tested. */
fun overlayGeometryExecuteDiagLine(
        via: String,
        oldKey: CapsuleGeometryKey?,
        newKey: CapsuleGeometryKey,
        phase: Int,
        visible: Boolean): String =
    "overlay-geometry execute" +
        " via=$via" +
        " delta=" +
            (if (oldKey == null) "first"
             else capsuleGeometryKeyDelta(
                 oldKey, newKey)) +
        " phase=$phase" +
        " visible=$visible"

/** v209 (S3, capsule-expand-jump trace §4/§6):
 *  ONE diagnostics line for the mini-width
 *  DERIVATION whose plan an executed command
 *  carries — the witness the v208 log lacked:
 *  it recorded the two widths (113.12 <->
 *  123.68) but never the inputs that produced
 *  them, so the badge term had to be convicted
 *  by arithmetic after the fact. The line names
 *  the plan's whole input set (shown/total,
 *  badge counts, call/media, timer text, font
 *  scale — and since v210 S3 the shown KEYS)
 *  and its two outputs (container width,
 *  the drop decisions), so the next width step
 *  in a log is attributable on its face. The
 *  host writes it beside the execute line when
 *  an executed command's miniW differs from
 *  the last executed latch's; it reads the
 *  published plan only — it never derives and
 *  never rides the geometry path. Pure,
 *  tested. */
fun overlayMiniWidthDerivationDiagLine(
        plan: CapsuleMiniPlan): String =
    "overlay-miniwidth derive" +
        " miniW=${plan.layout.containerWidthDp}" +
        " bubble=${plan.bubbleWidthDp}" +
        " shown=${plan.shownCount}" +
        " total=${plan.totalCount}" +
        " badges=" + plan.badgeCounts.joinToString(
            ",", "[", "]") +
        // v210 (S3): the shown KEYS — v209's
        // line named the counts but never
        // WHICH apps, the naming gap both the
        // v208 and v209 traces hit; since the
        // plan carries the content (S1), a
        // displayed flip is attributable on
        // the face of this line.
        " keys=" + plan.shownKeys.joinToString(
            ",", "[", "]") +
        " call=${plan.hasCall}" +
        " media=${plan.hasMedia}" +
        " timer=${plan.timerText ?: "-"}" +
        " fontScale=${plan.fontScale}" +
        " overflow=${plan.layout.showOverflow}" +
        " badgesShown=${plan.layout.showBadges}"

/** v209 (S3): ONE diagnostics line for the
 *  mini branch's CONSUMED rail width at a
 *  morph transition start — the composition-
 *  side half of the witness pair. The v208
 *  trace could settle the window half of the
 *  jump frame from the paste but not the
 *  composition's own start size: no line
 *  recorded the width derivation #3 (the
 *  branch's own) measured. Post-v209 the
 *  branch consumes the host's published plan;
 *  this line records the rail the branch
 *  actually laid out with AND the plan's
 *  published container width in the same
 *  breath — agreement is checkable from the
 *  log, and a future recording that still
 *  shows a jump while the two agree re-opens
 *  the trace with the morph itself as the
 *  remaining suspect (the trace's own terms).
 *  Written only on the overlay (the branch
 *  logs only when a host plan is present);
 *  home's composition is untouched by it.
 *  Pure, tested. */
fun capsuleMiniBranchRailDiagLine(
        railDp: Float,
        planWidthDp: Float,
        targetExpanded: Boolean): String =
    "capsule-mini-rail" +
        " rail=$railDp" +
        " plan=$planWidthDp" +
        " target=" + (if (targetExpanded)
            "expanded" else "minimised")

/** v207 (S5): ONE diagnostics line for a
 *  dwell arm or replacement — the witness the
 *  §54 log lacked for its ~70s Mini dwell.
 *  deadline is epoch ms (the DiagLog line
 *  itself carries the dated timestamp, so a
 *  dwell's true length and its re-arm steps
 *  are both readable); source names which
 *  deadline fed the arm (the Expanded dwell's
 *  autoMinimise deadline, or the overlay
 *  show-until deadline). Pure, tested. */
fun capsuleDwellArmDiagLine(
        outcome: DwellArmOutcome,
        deadlineMs: Long,
        target: String,
        source: String): String =
    "capsule-dwell" +
        (if (outcome == DwellArmOutcome.REPLACED)
            " replace" else " arm") +
        " deadline=$deadlineMs" +
        " target=$target" +
        " source=$source"

/** v207 (S6): ONE diagnostics line for an
 *  ACCEPTED dock-edge latch write (the v207
 *  S2 acceptance core governs the write; a
 *  rejected write leaves no line — its
 *  absence after a transition, read against
 *  the birth lines, is the signal). Records
 *  the latched edge, the side, and the raw
 *  on-screen location it was measured from,
 *  so a wrong-edge parking can be traced to
 *  the exact layout that fed it. Pure,
 *  tested. */
fun capsuleLatchDiagLine(
        edgePx: Int,
        islandLeft: Boolean,
        locationXPx: Int,
        locationYPx: Int): String =
    "capsule-latch write" +
        " edge=$edgePx" +
        " left=$islandLeft" +
        " loc=$locationXPx,$locationYPx"

/** v221 (S1, top-row conviction —
 *  launcher-v220-acceptance-reading-2026-12-27
 *  addendum): ONE diagnostics line for a DOWN
 *  as the ACTIVITY first sees it — written
 *  synchronously from
 *  Activity.dispatchTouchEvent, before the
 *  view hierarchy (and so before the Compose
 *  root and the sheet's own observers) sees
 *  the down. Every pre-v221 witness lives at
 *  or below the search sheet's root
 *  (search-sheet-down, search-row-down); the
 *  convicted top-row failure — downs to the
 *  sheet's top row failing to enter the
 *  sheet's dispatch at all, in either branch,
 *  clearing after a run of dead taps — sits
 *  ABOVE that root, outside the inspectable
 *  code, so this line is the first witness
 *  upstream of it. The pair separates the
 *  remaining segment: activity line present +
 *  sheet line absent ⇒ the down died inside
 *  the activity's view dispatch before the
 *  Compose root; both absent ⇒ it never
 *  reached the activity window (system /
 *  another window / IME window).
 *  INSTRUMENTATION ONLY — this line observes
 *  dispatch; it fixes nothing, and the
 *  top-row mechanism remains unconvicted.
 *  Coordinates are WINDOW coordinates
 *  (MotionEvent.getX/getY at Activity
 *  dispatch — the space dispatchTouchEvent
 *  itself works in), NOT raw screen
 *  coordinates; t is the event's own
 *  eventTime (ms on the monotonic boot clock;
 *  the DiagLog line's dated stamp rides
 *  beside it in the log). host is "main" or
 *  "search" — which activity window received
 *  the down. Host and position only — never
 *  content (§8). Pure, tested. */
fun activityDownLine(
        host: String,
        x: Int, y: Int,
        eventTimeMs: Long): String =
    "activity-down host=" + host +
        " x=" + x + " y=" + y +
        " t=" + eventTimeMs

/** v222 (Block C — INSTRUMENTATION, not a fix):
 *  ONE line recording the in-activity capsule
 *  surface's laid-out bounds, in the SAME window
 *  coordinates activity-down uses, so a dead
 *  tap's y can be compared against the surface's
 *  bottom by simple arithmetic on one paste:
 *  dead y inside [top, bottom] with the sheet's
 *  own lines absent points at the surface's
 *  hit-test bounds; dead y below bottom acquits
 *  them. Emitted at sheet open (from the home
 *  host's LaunchedEffect(searchMode)) and paired
 *  with each sheet-era activity-down (from
 *  MainActivity.dispatchTouchEvent, gated on
 *  CapsuleSurfaceFrame.sheetOpen — deliberately
 *  NOT in the shared logActivityDown glue, so
 *  SearchActivity never emits it). shown=false
 *  means the capsule branch is not composed (or
 *  has not laid out yet); top/bottom are then
 *  the last recorded values and must not be
 *  read as live bounds. Pure, tested. */
fun capsuleSurfaceLine(
        shown: Boolean,
        top: Int, bottom: Int): String =
    "capsule-surface shown=" + shown +
        " top=" + top + " bottom=" + bottom

/** v221 (S1): the dispatchTouchEvent GLUE for
 *  [activityDownLine], shared by both hosts so
 *  their overrides stay one line each and
 *  cannot drift apart. Logs ACTION_DOWN and
 *  ACTION_POINTER_DOWN (with the LANDING
 *  pointer's coordinates, via actionIndex);
 *  every other action is silent. OBSERVATION
 *  ONLY: it never consumes, never alters the
 *  event, and never throws — DiagLog.log
 *  already swallows its own failures and the
 *  guard here covers the MotionEvent reads;
 *  the caller returns super's result
 *  untouched. Android-bound glue: pinned
 *  structurally in V221Test, labelled a pin;
 *  the line SHAPE it emits is what executes
 *  (activityDownLine above). */
fun logActivityDown(context: Context,
        host: String, ev: MotionEvent) {
    try {
        if (ev.actionMasked ==
                MotionEvent.ACTION_DOWN ||
            ev.actionMasked ==
                MotionEvent.ACTION_POINTER_DOWN) {
            val i = ev.actionIndex
            DiagLog.log(context, activityDownLine(
                host, ev.getX(i).toInt(),
                ev.getY(i).toInt(), ev.eventTime))
        }
    } catch (e: Throwable) { }
}

/** v212 (capsule-v211-sidejump trace Q5):
 *  ONE content-witness line — the witness
 *  the geometry log structurally lacked.
 *  Every pre-v212 geometry line records the
 *  window's OUTER BOX (x, width, gravity);
 *  nothing recorded where the pill's
 *  CONTENT sits inside the window, so a
 *  content-side vanish or slide inside a
 *  correctly-placed window could neither be
 *  confirmed nor cleared from the log (the
 *  v211 film needed a film at all for
 *  exactly this reason). This line records,
 *  in one breath: the minimised branch's
 *  ON-SCREEN rect (content — the last
 *  branch layout report, converted by the
 *  host from the reporting window's
 *  on-screen location + the branch's
 *  window-coordinate rect; "absent" when no
 *  branch report exists yet), the current
 *  window's own frame rect beside it, the
 *  sheet flag, and the surface's
 *  presentation state from that same
 *  report (shown / morph target / landed /
 *  layer engaged / appear armed; "none"
 *  before the first report). Written by
 *  the overlay host at every geometry
 *  apply (at=apply), at the minimised
 *  branch's layout (at=branch), and at the
 *  C2 removal beats (at=presented /
 *  at=flush). The three fault classes this
 *  project has confused for each other now
 *  read apart on the face of the line: a
 *  vanish = window present, content
 *  absent/stale while the frame stands; a
 *  slide = content rect moving while the
 *  window frame is static; a params step =
 *  content offset constant inside a moved
 *  frame. Pure, tested. */
fun capsuleContentWitnessDiagLine(
        trigger: String,
        contentX: Int?, contentY: Int?,
        contentW: Int?, contentH: Int?,
        windowX: Int, windowY: Int,
        windowW: Int, windowH: Int,
        sheet: Boolean,
        witness: CapsuleBranchWitness?): String =
    "capsule-witness" +
        " at=$trigger" +
        " content=" +
            (if (contentX == null ||
                    contentY == null ||
                    contentW == null ||
                    contentH == null) "absent"
             else "${contentW}x${contentH}" +
                 "@$contentX,$contentY") +
        " window=${windowW}x${windowH}" +
            "@$windowX,$windowY" +
        " sheet=$sheet" +
        " state=" +
            (if (witness == null) "none"
             else "shown=${witness.shown}" +
                 ",morph=" +
                     (if (witness.morphTarget)
                         "expanded" else "minimised") +
                 ",landed=${witness.landed}" +
                 ",layer=${witness.layerEngaged}" +
                 ",appear=${witness.appearArmed}")
